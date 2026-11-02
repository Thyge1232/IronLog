package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.models.EquipmentType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExerciseCardEquipmentLabelTest {

    // UI-005: én brand-regel for kort og vælger — kun mærket på en maskine erstatter ordet.
    @Test
    fun `a branded machine names the brand alone`() {
        assertEquals("Hammer Strength", equipmentLabel(EquipmentType.MACHINE, "HAMMER_STRENGTH"))
    }

    @Test
    fun `an unbranded machine keeps its name`() {
        assertEquals("Machine", equipmentLabel(EquipmentType.MACHINE, " "))
    }

    // MB-01: reglen gælder kun MACHINE — en anden udstyrstype beholder både ord og mærke.
    @Test
    fun `cable keeps its brand`() {
        assertEquals("Cable · Matrix", equipmentLabel(EquipmentType.CABLE, "Matrix"))
    }

    @Test
    fun `barbell keeps its brand`() {
        assertEquals("Barbell · Rogue", equipmentLabel(EquipmentType.BARBELL, "Rogue"))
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
