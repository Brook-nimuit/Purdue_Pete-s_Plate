package com.brooknimuit.purduepetesplate.data

import android.content.Context
import com.brooknimuit.purduepetesplate.BuildConfig
import com.brooknimuit.purduepetesplate.domain.AuthPolicy
import com.brooknimuit.purduepetesplate.domain.TimeOverride
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID

data class HomeState(
    val period: MenuPeriodEntity? = null,
    val items: List<MenuItemEntity> = emptyList(),
    val logs: List<MealLogEntity> = emptyList(),
    val profile: LocalProfileEntity? = null,
    val loading: Boolean = false,
    val message: String = ""
)

class AppRepository(context: Context) {
    private val database = AppDatabase.create(context)
    private val dao = database.dao()
    val preferences = DevicePreferences(context)
    private val timePreferences = context.getSharedPreferences(
        TimeOverride.PREFERENCE_NAME,
        Context.MODE_PRIVATE
    )

    init {
        val configuredAt = timePreferences.getLong(
            TimeOverride.CONFIGURED_AT_KEY,
            0L
        )
        val configuredValue = timePreferences.getString(
            TimeOverride.PREFERENCE_KEY,
            null
        )
        if (BuildConfig.DEBUG && configuredAt == 0L && configuredValue.isNullOrBlank()) {
            timePreferences.edit()
                .putString(
                    TimeOverride.PREFERENCE_KEY,
                    TimeOverride.DEBUG_TEST_START
                )
                .putLong(
                    TimeOverride.CONFIGURED_AT_KEY,
                    System.currentTimeMillis()
                )
                .apply()
        }
    }

    private val service: SupabaseMenuService? = createService()
    private val authService: SupabaseAuthService? = createAuthService()
    private var authSession: AuthSession? = null

    val logsToday: Flow<List<MealLogEntity>> =
        dao.logsFor(purdueNow().toLocalDate().toString())

    suspend fun profile(): LocalProfileEntity? = dao.profile()

    suspend fun createProfile(lastName: String, dobIso: String): LocalProfileEntity {
        val api = authService ?: throw IllegalStateException("Supabase is not configured")
        val key = BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim()
        val credentials = AuthPolicy.syntheticCredentials(lastName, dobIso)
        api.signup(
            apiKey = key,
            authorization = "Bearer $key",
            request = AuthRequest(credentials.email, credentials.password)
        )
        val session = api.token(
            apiKey = key,
            authorization = "Bearer $key",
            request = AuthRequest(credentials.email, credentials.password)
        )
        val userId = session.user?.id ?: throw IllegalStateException("Missing authenticated user")
        val accessToken = session.accessToken ?: throw IllegalStateException("Missing access token")
        authSession = AuthSession(accessToken, userId)
        val profile = LocalProfileEntity(
            lastName = lastName.trim(),
            dobIso = dobIso,
            onboardingComplete = false
        )
        saveRemoteProfile(api, key, userId, accessToken, profile)
        dao.saveProfile(profile)
        return profile
    }

    suspend fun saveProfile(profile: LocalProfileEntity): LocalProfileEntity {
        val saved = profile.copy(id = 1)
        dao.saveProfile(saved)
        authSession?.let { session ->
            authService?.let { api ->
                saveRemoteProfile(
                    api,
                    BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim(),
                    session.userId,
                    session.accessToken,
                    saved
                )
            }
        }
        return saved
    }

    suspend fun authenticate(lastName: String, dobIso: String): Boolean {
        val api = authService ?: return false
        val key = BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim()
        val credentials = AuthPolicy.syntheticCredentials(lastName, dobIso)
        return try {
            val session = api.token(
                apiKey = key,
                authorization = "Bearer $key",
                request = AuthRequest(credentials.email, credentials.password)
            )
            val accessToken = session.accessToken ?: return false
            val userId = session.user?.id ?: return false
            val remote = api.profile(
                apiKey = key,
                authorization = "Bearer $accessToken",
                idFilter = "eq.$userId"
            ).firstOrNull() ?: return false
            val profile = remote.toLocalProfile()
            if (!AuthPolicy.credentialsMatch(profile, lastName, dobIso)) return false
            authSession = AuthSession(accessToken, userId)
            dao.saveProfile(profile)
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun refreshMenu(date: String): HomeState {
        val remote = service ?: return cachedState(date)
        val activePeriod = activePeriodType(purdueNow().toLocalTime())
        if (activePeriod == "closed") {
            return HomeState(profile = dao.profile(), message = "Tower Dining is closed.")
        }
        return try {
            val periods = remote.periods(
                apiKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY,
                authorization = "Bearer ${BuildConfig.SUPABASE_PUBLISHABLE_KEY}",
                dateFilter = "eq.$date",
                periodFilter = "eq.$activePeriod"
            )
            val period = periods.firstOrNull()
                ?: return cachedState(date, "No published menu for today.")
            val items = remote.items(
                apiKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY,
                authorization = "Bearer ${BuildConfig.SUPABASE_PUBLISHABLE_KEY}",
                periodFilter = "eq.${period.id}"
            )
            dao.clearPeriods()
            dao.clearItems()
            val periodEntity = MenuPeriodEntity(
                id = period.id,
                menuDate = period.menuDate,
                periodType = period.periodType,
                status = period.status,
                fetchedAtEpochMillis = System.currentTimeMillis()
            )
            dao.savePeriods(listOf(periodEntity))
            dao.saveItems(items.map {
                MenuItemEntity(
                    id = it.id,
                    periodId = it.periodId,
                    name = it.name,
                    portion = it.portion,
                    calories = it.calories,
                    protein = it.protein,
                    carbs = it.carbs,
                    fat = it.fat,
                    sortOrder = it.sortOrder
                )
            })
            cachedState(date)
        } catch (_: Exception) {
            cachedState(date, "Offline: showing cached menu.")
        }
    }

    suspend fun cachedState(
        date: String,
        message: String = ""
    ): HomeState {
        val period = dao.periodFor(date)
        val items = period?.let { dao.itemsFor(it.id) }.orEmpty()
        return HomeState(
            period = period,
            items = items,
            profile = dao.profile(),
            message = message
        )
    }

    suspend fun logItem(item: MenuItemEntity, servings: Double = 1.0) {
        val now = purdueNow()
        val safeServings = servings.coerceIn(0.25, 10.0)
        val id = UUID.randomUUID().toString()
        dao.addLog(
            MealLogEntity(
                id = id,
                logDate = now.toLocalDate().toString(),
                mealType = activePeriodType(now.toLocalTime()),
                itemId = item.id,
                itemName = item.name,
                calories = item.calories * safeServings,
                protein = item.protein * safeServings,
                carbs = item.carbs * safeServings,
                fat = item.fat * safeServings,
                servings = safeServings,
                loggedAtEpochMillis = System.currentTimeMillis()
            )
        )
        dao.enqueueSync(SyncOutboxEntity(logId = id, operation = "insert"))
    }

    suspend fun deleteLog(id: String) {
        dao.deleteLog(id)
        dao.removeSync(id)
    }

    suspend fun retryPendingSync(): Int {
        val pending = dao.pendingSync()
        pending.forEach { entry ->
            // Local account auth has no production identity, so remote writes are intentionally
            // deferred. The durable outbox and idempotent log id make a future secure sync safe.
            dao.retrySync(
                entry.logId,
                System.currentTimeMillis() + (60_000L * (entry.attempts + 1)),
                "Waiting for secure identity sync"
            )
        }
        return pending.size
    }

    companion object {
        val PURDUE_ZONE: ZoneId = ZoneId.of("America/Indiana/Indianapolis")

        private data class AuthSession(
            val accessToken: String,
            val userId: String
        )

        fun activePeriodType(time: LocalTime): String = when {
            time.isBefore(LocalTime.of(7, 0)) -> "closed"
            time.isBefore(LocalTime.of(11, 0)) -> "breakfast"
            time.isBefore(LocalTime.of(16, 0)) -> "lunch"
            else -> "dinner"
        }

        private fun createService(): SupabaseMenuService? {
            val url = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
            val key = BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim()
            if (url.isEmpty() || key.isEmpty()) return null
            val moshi = Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()
            return Retrofit.Builder()
                .baseUrl("$url/")
                .client(OkHttpClient.Builder().build())
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(SupabaseMenuService::class.java)
        }

        private fun createAuthService(): SupabaseAuthService? {
            val url = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
            val key = BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim()
            if (url.isEmpty() || key.isEmpty()) return null
            val moshi = Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()
            return Retrofit.Builder()
                .baseUrl("$url/")
                .client(OkHttpClient.Builder().build())
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(SupabaseAuthService::class.java)
        }
    }

    private suspend fun saveRemoteProfile(
        api: SupabaseAuthService,
        key: String,
        userId: String,
        accessToken: String,
        profile: LocalProfileEntity
    ) {
        api.upsertProfile(
            apiKey = key,
            authorization = "Bearer $accessToken",
            idFilter = "eq.$userId",
            profile = RemoteProfileUpsert(
                id = userId,
                lastName = profile.lastName.trim(),
                dobIso = profile.dobIso.trim(),
                onboardingComplete = profile.onboardingComplete,
                weightLbs = profile.weightLbs,
                heightIn = profile.heightIn,
                age = profile.age,
                goal = profile.goal,
                mealsPerDay = profile.mealsPerDay,
                activityFactor = profile.activityFactor,
                calorieAdjustment = profile.calorieAdjustment,
                targetCalories = profile.targetCalories,
                targetProtein = profile.targetProtein,
                targetCarbs = profile.targetCarbs,
                targetFat = profile.targetFat
            )
        )
    }

    private fun RemoteProfile.toLocalProfile(): LocalProfileEntity =
        LocalProfileEntity(
            id = 1,
            lastName = lastName.orEmpty(),
            dobIso = dobIso.orEmpty(),
            onboardingComplete = onboardingComplete ?: false,
            weightLbs = weightLbs ?: 160.0,
            heightIn = heightIn ?: 68.0,
            age = age ?: 25,
            goal = goal ?: "maintain",
            mealsPerDay = mealsPerDay ?: 3,
            activityFactor = activityFactor ?: 1.375,
            calorieAdjustment = calorieAdjustment ?: 0.0,
            targetCalories = targetCalories ?: 2200.0,
            targetProtein = targetProtein ?: 140.0,
            targetCarbs = targetCarbs ?: 250.0,
            targetFat = targetFat ?: 70.0
        )

    fun purdueNow(): ZonedDateTime {
        val realNow = ZonedDateTime.now(PURDUE_ZONE)
        val configuredValue = timePreferences.getString(TimeOverride.PREFERENCE_KEY, null)
        val configuredAtMillis = timePreferences.getLong(
            TimeOverride.CONFIGURED_AT_KEY,
            0
        )
        val storedValue = timePreferences.getString(TimeOverride.CONFIGURED_VALUE_KEY, null)
        val realMillis = System.currentTimeMillis()
        val activeAtMillis = if (configuredValue != storedValue) {
            timePreferences.edit()
                .putString(TimeOverride.CONFIGURED_VALUE_KEY, configuredValue)
                .putLong(TimeOverride.CONFIGURED_AT_KEY, realMillis)
                .apply()
            realMillis
        } else if (configuredAtMillis == 0L) {
            timePreferences.edit()
                .putLong(TimeOverride.CONFIGURED_AT_KEY, realMillis)
                .apply()
            realMillis
        } else {
            configuredAtMillis
        }

        return TimeOverride.selectRealOrSimulated(
            configuredValue,
            realNow,
            activeAtMillis,
            realMillis
        ).withZoneSameInstant(PURDUE_ZONE)
    }
}
