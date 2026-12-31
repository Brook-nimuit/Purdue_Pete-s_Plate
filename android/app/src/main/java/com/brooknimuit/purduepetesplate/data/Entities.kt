package com.brooknimuit.purduepetesplate.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "local_profiles")
data class LocalProfileEntity(
    @PrimaryKey val id: Int = 1,
    val lastName: String,
    val dobIso: String,
    val onboardingComplete: Boolean = false,
    val weightLbs: Double = 160.0,
    val heightIn: Double = 68.0,
    val age: Int = 25,
    val goal: String = "maintain",
    val mealsPerDay: Int = 3,
    val activityFactor: Double = 1.375,
    val calorieAdjustment: Double = 0.0,
    val targetCalories: Double = 2200.0,
    val targetProtein: Double = 140.0,
    val targetCarbs: Double = 250.0,
    val targetFat: Double = 70.0
)

@Entity(tableName = "menu_periods")
data class MenuPeriodEntity(
    @PrimaryKey val id: String,
    val menuDate: String,
    val periodType: String,
    val status: String,
    val fetchedAtEpochMillis: Long
)

@Entity(tableName = "menu_items")
data class MenuItemEntity(
    @PrimaryKey val id: String,
    val periodId: String,
    val name: String,
    val portion: String?,
    val calories: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val sortOrder: Int
)

@Entity(tableName = "meal_logs")
data class MealLogEntity(
    @PrimaryKey val id: String,
    val logDate: String,
    val mealType: String,
    val itemId: String,
    val itemName: String,
    val calories: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val servings: Double = 1.0,
    val syncState: String = "pending",
    val loggedAtEpochMillis: Long
)

@Entity(tableName = "sync_outbox")
data class SyncOutboxEntity(
    @PrimaryKey val logId: String,
    val operation: String,
    val attempts: Int = 0,
    val nextAttemptEpochMillis: Long = 0,
    val lastError: String = ""
)
