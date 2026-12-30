package com.brooknimuit.purduepetesplate.data

import android.content.Context
import com.brooknimuit.purduepetesplate.BuildConfig
import com.brooknimuit.purduepetesplate.domain.AuthPolicy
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

    private val service: SupabaseMenuService? = createService()

    val logsToday: Flow<List<MealLogEntity>> =
        dao.logsFor(LocalDate.now(PURDUE_ZONE).toString())

    suspend fun profile(): LocalProfileEntity? = dao.profile()

    suspend fun createProfile(lastName: String, dobIso: String): LocalProfileEntity {
        val profile = LocalProfileEntity(
            lastName = lastName.trim(),
            dobIso = dobIso
        )
        dao.saveProfile(profile)
        return profile
    }

    suspend fun authenticate(lastName: String, dobIso: String): Boolean {
        val profile = dao.profile() ?: return false
        return AuthPolicy.lastNameMatches(profile.lastName, lastName) &&
            profile.dobIso == dobIso
    }

    suspend fun refreshMenu(date: String): HomeState {
        val remote = service ?: return cachedState(date)
        val activePeriod = activePeriodType(
            ZonedDateTime.now(PURDUE_ZONE).toLocalTime()
        )
        if (activePeriod == "closed") {
            return cachedState(date, "Tower Dining is closed.")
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

    suspend fun logItem(item: MenuItemEntity) {
        val now = ZonedDateTime.now(PURDUE_ZONE)
        dao.addLog(
            MealLogEntity(
                id = UUID.randomUUID().toString(),
                logDate = now.toLocalDate().toString(),
                mealType = activePeriodType(now.toLocalTime()),
                itemId = item.id,
                itemName = item.name,
                calories = item.calories,
                protein = item.protein,
                carbs = item.carbs,
                fat = item.fat,
                loggedAtEpochMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteLog(id: String) = dao.deleteLog(id)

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
}
