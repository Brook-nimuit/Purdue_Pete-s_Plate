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

    val logsToday: Flow<List<MealLogEntity>> =
        dao.logsFor(purdueNow().toLocalDate().toString())

    suspend fun profile(): LocalProfileEntity? = dao.profile()

    suspend fun createProfile(lastName: String, dobIso: String): LocalProfileEntity {
        val profile = LocalProfileEntity(
            lastName = lastName.trim(),
            dobIso = dobIso,
            onboardingComplete = false
        )
        dao.saveProfile(profile)
        return profile
    }

    suspend fun saveProfile(profile: LocalProfileEntity): LocalProfileEntity {
        dao.saveProfile(profile.copy(id = 1))
        return profile.copy(id = 1)
    }

    suspend fun authenticate(lastName: String, dobIso: String): Boolean {
        val profile = dao.profile() ?: return false
        return AuthPolicy.credentialsMatch(profile, lastName, dobIso)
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
    }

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
