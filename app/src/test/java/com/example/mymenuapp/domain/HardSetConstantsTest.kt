package com.example.mymenuapp.domain

import com.example.mymenuapp.data.models.SetInput
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HardSetConstantsTest {

    @Test
    fun `an incomplete set is never a hard set regardless of RPE`() {
        assertFalse(HardSetConstants.isHardSet(rpe = 10f, isCompleted = false))
    }

    @Test
    fun `a completed set with no RPE defaults to hard`() {
        // Missing RPE defaults to 8.0f, which is above the 7f threshold.
        assertTrue(HardSetConstants.isHardSet(rpe = null, isCompleted = true))
    }

    @Test
    fun `a completed set exactly at the threshold counts as hard`() {
        assertTrue(HardSetConstants.isHardSet(rpe = 7f, isCompleted = true))
    }

    @Test
    fun `a completed set below the threshold is not hard`() {
        assertFalse(HardSetConstants.isHardSet(rpe = 6.5f, isCompleted = true))
    }

    @Test
    fun `the SetInput overload matches the same threshold logic`() {
        val hardSet = testSet(rpe = 8f, isCompleted = true)
        val easySet = testSet(rpe = 5f, isCompleted = true)

        assertTrue(HardSetConstants.isHardSet(hardSet))
        assertFalse(HardSetConstants.isHardSet(easySet))
    }

    private fun testSet(rpe: Float?, isCompleted: Boolean) = SetInput(
        plannedExerciseId = 1L,
        setNumber = 1,
        reps = 5,
        rpe = rpe,
        weight = 100.0,
        isCompleted = isCompleted,
        volume = 500.0,
        estimated1RM = 120.0
    )
}
