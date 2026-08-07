package com.example.mymenuapp.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PlateCalculatorTest {

    @Test
    fun `target equal to barbell weight yields no plates`() {
        val result = PlateCalculator.calculate(targetWeight = 20.0, barbellWeight = 20.0)

        assertEquals(emptyList<Double>(), result.platesPerSide)
        assertEquals(20.0, result.totalWeight, 0.0)
        assertEquals(0.0, result.remainder, 0.0)
    }

    @Test
    fun `target below barbell weight yields no plates and a negative remainder`() {
        val result = PlateCalculator.calculate(targetWeight = 15.0, barbellWeight = 20.0)

        assertEquals(emptyList<Double>(), result.platesPerSide)
        assertEquals(20.0, result.totalWeight, 0.0)
        assertEquals(-5.0, result.remainder, 0.0)
    }

    @Test
    fun `100kg on a 20kg bar distributes 25 and 15 per side`() {
        val result = PlateCalculator.calculate(targetWeight = 100.0, barbellWeight = 20.0)

        assertEquals(listOf(25.0, 15.0), result.platesPerSide)
        assertEquals(100.0, result.totalWeight, 0.0)
        assertEquals(0.0, result.remainder, 0.0)
    }

    @Test
    fun `an unachievable target reports the leftover in remainder instead of rounding`() {
        // 40.15kg per side isn't exactly reachable with the standard plate set;
        // the calculator should fill as close as possible and expose the gap.
        val result = PlateCalculator.calculate(targetWeight = 100.3, barbellWeight = 20.0)

        assertEquals(listOf(25.0, 15.0), result.platesPerSide)
        assertEquals(100.0, result.totalWeight, 0.0)
        assertEquals(0.3, result.remainder, 0.001)
    }

    @Test
    fun `small increments use the smallest plates only`() {
        val result = PlateCalculator.calculate(targetWeight = 22.5, barbellWeight = 20.0)

        assertEquals(listOf(1.25), result.platesPerSide)
        assertEquals(22.5, result.totalWeight, 0.0)
        assertEquals(0.0, result.remainder, 0.0)
    }
}
