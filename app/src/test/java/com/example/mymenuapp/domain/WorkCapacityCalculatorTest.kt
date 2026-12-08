package com.example.mymenuapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WorkCapacityCalculatorTest {

    @Test
    fun calculate_withValidSession_computesDensity() {
        val result = WorkCapacityCalculator.calculate(
            tonnage = 24_500.0,
            durationMinutes = 55
        )

        assertNotNull(result)
        assertEquals(445.4545, result!!.densityKgPerMin, 0.01)
        assertNull(result.previousDensityKgPerMin)
        assertNull(result.deltaKgPerMin)
        assertNull(result.deltaPercent)
    }

    @Test
    fun calculate_withPreviousSession_computesDeltas() {
        val result = WorkCapacityCalculator.calculate(
            tonnage = 24_500.0,
            durationMinutes = 55,
            previousTonnage = 22_000.0,
            previousDurationMinutes = 65
        )

        assertNotNull(result)
        assertEquals(445.4545, result!!.densityKgPerMin, 0.01)
        assertEquals(338.4615, result.previousDensityKgPerMin!!, 0.01)
        assertEquals(106.993, result.deltaKgPerMin!!, 0.01)
        assertEquals(32, result.deltaPercent)
    }

    @Test
    fun calculate_withZeroOrNegativeDuration_returnsNull() {
        assertNull(WorkCapacityCalculator.calculate(tonnage = 10_000.0, durationMinutes = 0))
        assertNull(WorkCapacityCalculator.calculate(tonnage = 10_000.0, durationMinutes = -5))
    }

    @Test
    fun calculate_withZeroOrNegativeTonnage_returnsNull() {
        assertNull(WorkCapacityCalculator.calculate(tonnage = 0.0, durationMinutes = 45))
        assertNull(WorkCapacityCalculator.calculate(tonnage = -100.0, durationMinutes = 45))
    }

    @Test
    fun calculate_withInvalidPreviousSession_hasNullDeltas() {
        val result = WorkCapacityCalculator.calculate(
            tonnage = 10_000.0,
            durationMinutes = 50,
            previousTonnage = 0.0,
            previousDurationMinutes = 0
        )
        assertNotNull(result)
        assertNull(result!!.previousDensityKgPerMin)
        assertNull(result.deltaKgPerMin)
        assertNull(result.deltaPercent)
    }

    @Test
    fun calculate_withNonFiniteTonnage_handlesGracefully() {
        assertNull(WorkCapacityCalculator.calculate(tonnage = Double.NaN, durationMinutes = 45))
        assertNull(WorkCapacityCalculator.calculate(tonnage = Double.POSITIVE_INFINITY, durationMinutes = 45))

        val withInfPrev = WorkCapacityCalculator.calculate(
            tonnage = 10_000.0,
            durationMinutes = 50,
            previousTonnage = Double.POSITIVE_INFINITY,
            previousDurationMinutes = 50
        )
        assertNotNull(withInfPrev)
        assertNull(withInfPrev!!.previousDensityKgPerMin)
        assertNull(withInfPrev.deltaKgPerMin)
        assertNull(withInfPrev.deltaPercent)
    }
}
