package com.brooknimuit.purduepetesplate.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveProfile(profile: LocalProfileEntity)

    @Query("SELECT * FROM local_profiles WHERE id = 1")
    suspend fun profile(): LocalProfileEntity?

    @Query("DELETE FROM local_profiles")
    suspend fun clearProfile()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePeriods(periods: List<MenuPeriodEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveItems(items: List<MenuItemEntity>)

    @Query("DELETE FROM menu_periods")
    suspend fun clearPeriods()

    @Query("DELETE FROM menu_items")
    suspend fun clearItems()

    @Query("SELECT * FROM menu_periods WHERE menuDate = :date ORDER BY fetchedAtEpochMillis DESC LIMIT 1")
    suspend fun periodFor(date: String): MenuPeriodEntity?

    @Query("SELECT * FROM menu_items WHERE periodId = :periodId ORDER BY sortOrder")
    suspend fun itemsFor(periodId: String): List<MenuItemEntity>

    @Query("SELECT * FROM meal_logs WHERE logDate = :date")
    fun logsFor(date: String): Flow<List<MealLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addLog(log: MealLogEntity)

    @Query("DELETE FROM meal_logs WHERE id = :id")
    suspend fun deleteLog(id: String)
}

@Database(
    entities = [
        LocalProfileEntity::class,
        MenuPeriodEntity::class,
        MenuItemEntity::class,
        MealLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): AppDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "purdue_plate.db").build()
    }
}
