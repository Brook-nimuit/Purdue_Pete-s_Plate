package com.brooknimuit.purduepetesplate.domain

import kotlin.math.roundToInt

data class MacroTargets(
    val calories: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double
)

object MacroTargetCalculator {
    fun calculate(
        weightLbs: Double,
        heightIn: Double,
        age: Int,
        goal: String,
        activityFactor: Double = 1.375
    ): MacroTargets {
        val safeWeight = weightLbs.coerceAtLeast(1.0)
        val safeHeight = heightIn.coerceAtLeast(1.0)
        val safeAge = age.coerceIn(1, 120)
        val normalizedGoal = goal.trim().lowercase()
        val goalCaloriesFactor = when (normalizedGoal) {
            "cut" -> 0.85
            "bulk" -> 1.10
            else -> 1.0
        }
        val estimatedBmr = 10.0 * safeWeight * 0.453592 +
            6.25 * safeHeight * 2.54 -
            5.0 * safeAge -
            78.0
        val calories = (estimatedBmr * activityFactor * goalCaloriesFactor)
            .coerceAtLeast(1200.0)
            .roundToInt()
            .toDouble()
        val protein = (safeWeight * when (normalizedGoal) {
            "cut" -> 0.9
            "bulk" -> 1.0
            else -> 0.8
        }).roundToInt().toDouble()
        val fat = (calories * 0.25 / 9.0).roundToInt().toDouble()
        val carbs = ((calories - protein * 4.0 - fat * 9.0) / 4.0)
            .coerceAtLeast(0.0)
            .roundToInt()
            .toDouble()
        return MacroTargets(calories, protein, carbs, fat)
    }
}
