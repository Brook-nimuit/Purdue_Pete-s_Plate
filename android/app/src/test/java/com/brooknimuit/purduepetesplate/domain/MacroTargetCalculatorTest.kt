package com.brooknimuit.purduepetesplate.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MacroTargetCalculatorTest {
    @Test
    fun goalChangesCaloriesAndMacroTargets() {
        val maintain = MacroTargetCalculator.calculate(160.0, 68.0, 25, "maintain")
        val cut = MacroTargetCalculator.calculate(160.0, 68.0, 25, "cut")
        val bulk = MacroTargetCalculator.calculate(160.0, 68.0, 25, "bulk")

        assertTrue(cut.calories < maintain.calories)
        assertTrue(bulk.calories > maintain.calories)
        assertEquals(128.0, maintain.protein, 0.0)
        assertEquals(144.0, cut.protein, 0.0)
        assertEquals(160.0, bulk.protein, 0.0)
    }

    @Test
    fun macroTargetsRemainBalanced() {
        val targets = MacroTargetCalculator.calculate(160.0, 68.0, 25, "maintain")
        val calculatedCalories =
            targets.protein * 4.0 + targets.carbs * 4.0 + targets.fat * 9.0

        assertTrue(targets.calories > 0.0)
        assertTrue(targets.protein > 0.0)
        assertTrue(targets.carbs > 0.0)
        assertTrue(targets.fat > 0.0)
        assertTrue(calculatedCalories in (targets.calories - 20.0)..(targets.calories + 20.0))
    }
}
