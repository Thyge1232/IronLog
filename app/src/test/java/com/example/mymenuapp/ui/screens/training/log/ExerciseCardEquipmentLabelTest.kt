package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.models.EquipmentType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExerciseCardEquipmentLabelTest {

    @Test
    fun `machine keeps its brand`() {
        assertEquals("Machine · Hammer Strength", equipmentLabel(EquipmentType.MACHINE, "Hammer Strength"))
    }

    @Test
    fun `cable keeps its brand`() {
        assertEquals("Cable · Matrix", equipmentLabel(EquipmentType.CABLE, "Matrix"))
    }

    @Test
    fun `barbell drops the brand`() {
        assertEquals("Barbell", equipmentLabel(EquipmentType.BARBELL, "Rogue"))
    }

    @Test
    fun `dumbbell without a brand`() {
        assertEquals("Dumbbell", equipmentLabel(EquipmentType.DUMBBELL, " "))
    }

    @Test
    fun `no equipment yields no tag`() {
        assertNull(equipmentLabel(null, "Matrix"))
    }
}
