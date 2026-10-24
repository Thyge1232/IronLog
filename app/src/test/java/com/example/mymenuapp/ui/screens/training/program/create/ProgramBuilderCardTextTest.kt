package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.data.models.MuscleGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProgramBuilderCardTextTest {

    @Test
    fun `straight sets read as sets reps rpe and load`() {
        val slot = ExerciseSlotDraft(
            exerciseId = 1L,
            sets = "3",
            reps = "10",
            rpe = "8",
            weight = "26"
        )

        assertEquals("3 × 10 @ 8 · 26 kg", prescriptionText(slot, backoffCount = null))
    }

    @Test
    fun `back-off strategy reads as top set plus back-offs`() {
        val slot = ExerciseSlotDraft(
            exerciseId = 1L,
            sets = "1",
            reps = "5",
            rpe = "7.5",
            weight = "100"
        )

        assertEquals("1 + 2 @ 7.5 · 100 kg", prescriptionText(slot, backoffCount = 2))
    }

    @Test
    fun `empty weight leaves the load out`() {
        val slot = ExerciseSlotDraft(
            exerciseId = 1L,
            sets = "3",
            reps = "8",
            rpe = "8",
            weight = ""
        )

        assertEquals("3 × 8 @ 8", prescriptionText(slot, backoffCount = null))
    }

    @Test
    fun `brand is shown only for machine and cable`() {
        val machine = ExerciseSlotDraft(
            exerciseId = 1L,
            equipment = "MACHINE",
            brand = "Hammer Strength"
        )
        assertEquals("Machine · Hammer Strength", equipmentText(machine))

        val barbell = ExerciseSlotDraft(
            exerciseId = 1L,
            equipment = "BARBELL",
            brand = "Eleiko"
        )
        assertEquals("Barbell", equipmentText(barbell))

        assertNull(equipmentText(ExerciseSlotDraft(exerciseId = 1L)))
    }

    @Test
    fun `primary muscles join with a middle dot`() {
        val slot = ExerciseSlotDraft(
            exerciseId = 1L,
            primaryMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS)
        )

        assertEquals("Chest · Triceps", muscleText(slot))
        assertNull(muscleText(ExerciseSlotDraft(exerciseId = 1L)))
    }
}
