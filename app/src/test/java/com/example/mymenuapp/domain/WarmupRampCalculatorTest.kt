package com.example.mymenuapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WarmupRampCalculatorTest {

    @Test
    fun `barbell working weight produces strictly increasing ramp starting with empty bar`() {
        val steps = WarmupRampCalculator.calculateRamp(
            workingWeightKg = 100.0,
            barWeightKg = 20.0,
            incrementKg = 2.5
        )

        assertEquals(4, steps.size)
        assertEquals(listOf(20.0, 50.0, 70.0, 85.0), steps.map { it.weightKg })
        assertEquals(listOf(10, 5, 3, 2), steps.map { it.reps })
        assertTrue(steps.all { it.weightKg < 100.0 })
        assertEquals(emptyList<Double>(), steps.first().plates.perSideKg)
        assertEquals(listOf(15.0), steps[1].plates.perSideKg)
    }

    @Test
    fun `zero base weight for dumbbell or machine starts at 40 percent`() {
        val steps = WarmupRampCalculator.calculateRamp(
            workingWeightKg = 40.0,
            barWeightKg = 0.0,
            incrementKg = 2.5
        )

        assertTrue(steps.size in 3..4)
        assertEquals(listOf(15.0, 20.0, 27.5, 35.0), steps.map { it.weightKg })
        assertTrue(steps.zipWithNext().all { (a, b) -> a.weightKg < b.weightKg })
    }

    @Test
    fun `duplicate rounded weights are deduplicated and weights never reach working weight`() {
        val steps = WarmupRampCalculator.calculateRamp(
            workingWeightKg = 25.0,
            barWeightKg = 20.0,
            incrementKg = 2.5
        )

        assertEquals(listOf(20.0, 22.5), steps.map { it.weightKg })
        assertEquals(listOf(1, 2), steps.map { it.stepNumber })
    }

    @Test
    fun `working weight at or below bar weight yields empty ramp`() {
        assertEquals(emptyList<WarmupStep>(), WarmupRampCalculator.calculateRamp(20.0, barWeightKg = 20.0))
        assertEquals(emptyList<WarmupStep>(), WarmupRampCalculator.calculateRamp(0.0, barWeightKg = 20.0))
        assertEquals(emptyList<WarmupStep>(), WarmupRampCalculator.calculateRamp(Double.NaN, barWeightKg = 20.0))
    }
}
