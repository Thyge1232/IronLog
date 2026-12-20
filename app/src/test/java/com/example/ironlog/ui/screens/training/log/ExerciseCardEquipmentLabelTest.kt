package com.example.ironlog.ui.screens.training.log

import com.example.ironlog.data.models.EquipmentType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExerciseCardEquipmentLabelTest {

    // One brand rule: only a brand on a machine replaces the word.
    @Test
    fun `a branded machine names the brand alone`() {
        assertEquals("Hammer Strength", equipmentLabel(EquipmentType.MACHINE, "HAMMER_STRENGTH"))
    }

    @Test
    fun `an unbranded machine keeps its name`() {
        assertEquals("Machine", equipmentLabel(EquipmentType.MACHINE, " "))
    }

    // The rule applies only to MACHINE; other equipment types keep both word and brand.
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
