package com.example.mymenuapp.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SetMetricsCalculatorTest {

    @Test
    fun `volume multiplies weight by reps`() {
        assertEquals(500.0, SetMetricsCalculator.volume(weight = 100.0, reps = 5), 0.0)
    }

    @Test
    fun `volume is zero for non-positive weight or reps`() {
        assertEquals(0.0, SetMetricsCalculator.volume(weight = 0.0, reps = 5), 0.0)
        assertEquals(0.0, SetMetricsCalculator.volume(weight = -10.0, reps = 5), 0.0)
        assertEquals(0.0, SetMetricsCalculator.volume(weight = 100.0, reps = 0), 0.0)
    }

    @Test
    fun `estimatedOneRM delegates to OneRMCalculator`() {
        // Same RPE-9-single case as OneRMCalculatorTest: 97.22 / 0.9722 == 100.0 exactly.
        val result = SetMetricsCalculator.estimatedOneRM(weight = 97.22, reps = 1, rpe = 9f)
        assertEquals(100.0, result, 0.001)
    }

    @Test
    fun `calculate combines volume and estimated 1RM for the same set`() {
        // reps=5, rpe=null is a hard set at @8 (HardSetConstants.DEFAULT_RPE): effectiveReps=7,
        // denom=0.8332. 88.88 / 0.8332 == 106.673.
        val metrics = SetMetricsCalculator.calculate(weight = 88.88, reps = 5, rpe = null)

        assertEquals(444.4, metrics.volume, 0.001)
        assertEquals(106.673, metrics.estimated1RM, 0.001)
    }
}
