package com.brooknimuit.purduepetesplate.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "local_profiles")
data class LocalProfileEntity(
    @PrimaryKey val id: Int = 1,
    val lastName: String,
    val dobIso: String,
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
    val loggedAtEpochMillis: Long
)
