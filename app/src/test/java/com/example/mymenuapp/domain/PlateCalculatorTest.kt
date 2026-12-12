package com.example.mymenuapp.domain

import com.example.mymenuapp.data.models.EquipmentType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    @Test
    fun `availablePlates toggles 25kg and 1_25kg discs cleanly`() {
        assertEquals(
            listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25),
            PlateCalculator.availablePlates(include25Kg = true, include125Kg = true)
        )
        assertEquals(
            listOf(20.0, 15.0, 10.0, 5.0, 2.5),
            PlateCalculator.availablePlates(include25Kg = false, include125Kg = false)
        )
    }

    @Test
    fun `barWeightFor uses startingWeight on barbell or falls back to 20kg`() {
        assertEquals(20.0, PlateCalculator.barWeightFor(EquipmentType.BARBELL, null)!!, 1e-9)
        assertEquals(20.0, PlateCalculator.barWeightFor(EquipmentType.BARBELL, 0f)!!, 1e-9)
        assertEquals(15.0, PlateCalculator.barWeightFor(EquipmentType.BARBELL, 15f)!!, 1e-9)
        assertEquals(35.0, PlateCalculator.barWeightFor(EquipmentType.MACHINE, 35f)!!, 1e-9)
        assertNull(PlateCalculator.barWeightFor(EquipmentType.MACHINE, null))
        assertNull(PlateCalculator.barWeightFor(EquipmentType.DUMBBELL, 10f))
    }

    @Test
    fun `calculate respects custom available plate inventory`() {
        val noSmallPlates = PlateCalculator.availablePlates(include25Kg = true, include125Kg = false)
        val breakdown = PlateCalculator.calculate(totalKg = 72.5, baseWeightKg = 20.0, availablePlatesKg = noSmallPlates)
        assertEquals(listOf(25.0), breakdown.perSideKg)
        assertEquals(1.25, breakdown.remainderPerSideKg, 1e-9)
    }
}
