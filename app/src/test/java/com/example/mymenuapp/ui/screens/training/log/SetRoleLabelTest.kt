package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.ui.screens.training.program.create.tagLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SetRoleLabelTest {

    private val backoff = ProgressionStrategy.RpeAuto(
        targetReps = 8,
        targetRpe = 7.5f,
        backoffPercentage = 0.85f,
        backoffSetCount = 2,
        smallestIncrementKg = 2.5f
    )

    @Test
    fun `the first set is the top set`() {
        assertEquals(SetRoleLabel("Top set", "set 1"), setRoleLabel(1, backoff))
    }

    @Test
    fun `every later set is a back-off at the strategy percentage`() {
        assertEquals(SetRoleLabel("Back-off", "set 2 · 85%"), setRoleLabel(2, backoff))
        assertEquals(SetRoleLabel("Back-off", "set 3 · 85%"), setRoleLabel(3, backoff))
    }

    @Test
    fun `the back-off names the top set its percentage is taken from`() {
        // "85%" alone left the figure floating: 85% of what? (LOGIC-024)
        assertEquals(
            SetRoleLabel("Back-off", "set 2 · 85% of 100 kg"),
            setRoleLabel(2, backoff, topWeightKg = 100.0)
        )
        assertEquals("set 2 · 90% of 102.5 kg", setRoleLabel(2, backoff.copy(backoffPercentage = 0.9f), 102.5)!!.subtitle)
    }

    @Test
    fun `an unknown top-set weight leaves the percentage unqualified`() {
        assertEquals("set 2 · 85%", setRoleLabel(2, backoff, topWeightKg = null)!!.subtitle)
        assertEquals("set 2 · 85%", setRoleLabel(2, backoff, topWeightKg = 0.0)!!.subtitle)
    }

    @Test
    fun `the top set is never qualified with its own weight`() {
        assertEquals(SetRoleLabel("Top set", "set 1"), setRoleLabel(1, backoff, topWeightKg = 100.0))
    }

    @Test
    fun `no back-offs leaves the set number unlabelled`() {
        assertNull(setRoleLabel(1, backoff.copy(backoffSetCount = 0)))
        assertNull(setRoleLabel(2, backoff.copy(backoffSetCount = 0)))
        assertNull(setRoleLabel(2, null))
    }

    @Test
    fun `the percentage is a whole number in the English number system`() {
        val ninety = backoff.copy(backoffPercentage = 0.9f)
        assertEquals("set 2 · 90%", setRoleLabel(2, ninety)!!.subtitle)
    }

    @Test
    fun `the target suffix names the count and the percentage`() {
        assertEquals("· then 2 back-offs at 85%", backoffTargetSuffix(backoff))
        assertNull(backoffTargetSuffix(backoff.copy(backoffSetCount = 0)))
        assertNull(backoffTargetSuffix(null))
    }

    @Test
    fun `one label per preset`() {
        assertEquals("Block sync", ProgressionPreset.BLOCK_DEFAULT.tagLabel())
        assertEquals("Heavy top set", ProgressionPreset.HIT_STANDARD.tagLabel())
        assertEquals("Straight sets", ProgressionPreset.STRAIGHT_SETS.tagLabel())
        assertEquals("Manual", ProgressionPreset.NONE.tagLabel())
        assertEquals("Custom", ProgressionPreset.CUSTOM.tagLabel())
        assertEquals("Double progression", ProgressionPreset.DOUBLE_PROGRESSION.tagLabel())
    }
}
