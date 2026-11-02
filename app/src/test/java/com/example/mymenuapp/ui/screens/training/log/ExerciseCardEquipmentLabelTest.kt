package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.models.EquipmentType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExerciseCardEquipmentLabelTest {

    // UI-005: én brand-regel for kort og vælger — mærket erstatter ordet "Machine" og intet andet.
    @Test
    fun `a branded machine names the brand alone`() {
        assertEquals("Hammer Strength", equipmentLabel(EquipmentType.MACHINE, "HAMMER_STRENGTH"))
    }

    @Test
    fun `an unbranded machine keeps its name`() {
        assertEquals("Machine", equipmentLabel(EquipmentType.MACHINE, " "))
    }

    @Test
    fun `cable drops the brand`() {
        assertEquals("Cable", equipmentLabel(EquipmentType.CABLE, "Matrix"))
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
