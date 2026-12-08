package com.example.mymenuapp.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PlateCalculatorTest {

    @Test
    fun `100 kg gives 20 and 20 per side`() {
        val breakdown = PlateCalculator.calculate(100.0)

        assertEquals(listOf(20.0, 20.0), breakdown.perSideKg)
        assertEquals(0.0, breakdown.remainderPerSideKg, 1e-9)
    }

    @Test
    fun `62_5 kg gives 20 and 1_25 per side`() {
        val breakdown = PlateCalculator.calculate(62.5)

        assertEquals(listOf(20.0, 1.25), breakdown.perSideKg)
        assertEquals(0.0, breakdown.remainderPerSideKg, 1e-9)
    }

    @Test
    fun `bar weight gives no plates`() {
        val breakdown = PlateCalculator.calculate(20.0)

        assertEquals(emptyList<Double>(), breakdown.perSideKg)
        assertEquals(0.0, breakdown.remainderPerSideKg, 1e-9)
    }

    @Test
    fun `101 kg leaves half a kilo per side`() {
        val breakdown = PlateCalculator.calculate(101.0)

        assertEquals(listOf(20.0, 20.0), breakdown.perSideKg)
        assertEquals(0.5, breakdown.remainderPerSideKg, 1e-9)
    }

    @Test
    fun `140 kg gives three 20s per side`() {
        val breakdown = PlateCalculator.calculate(140.0)

        assertEquals(listOf(20.0, 20.0, 20.0), breakdown.perSideKg)
        assertEquals(0.0, breakdown.remainderPerSideKg, 1e-9)
    }

    @Test
    fun `remainder is rounded so it prints without binary noise`() {
        val breakdown = PlateCalculator.calculate(82.3)

        assertEquals(listOf(20.0, 10.0), breakdown.perSideKg)
        assertEquals(1.15, breakdown.remainderPerSideKg, 0.0)
    }

    @Test
    fun `machine starting weight subtracts base before splitting per side`() {
        val breakdown = PlateCalculator.calculate(totalKg = 130.0, baseWeightKg = 50.0)

        assertEquals(listOf(20.0, 20.0), breakdown.perSideKg)
        assertEquals(0.0, breakdown.remainderPerSideKg, 1e-9)
    }

    @Test
    fun `non-finite, negative base, or excessive total weight yields empty breakdown`() {
        listOf(
            PlateCalculator.calculate(Double.NaN),
            PlateCalculator.calculate(Double.POSITIVE_INFINITY),
            PlateCalculator.calculate(100.0, baseWeightKg = Double.NaN),
            PlateCalculator.calculate(100.0, baseWeightKg = -5.0),
            PlateCalculator.calculate(2000.5)
        ).forEach { breakdown ->
            assertEquals(emptyList<Double>(), breakdown.perSideKg)
            assertEquals(0.0, breakdown.remainderPerSideKg, 0.0)
        }
    }
}
