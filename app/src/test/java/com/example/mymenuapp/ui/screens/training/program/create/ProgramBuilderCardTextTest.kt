package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.domain.ProgressionEngine
import java.util.Locale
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

        assertEquals("3 × 10 @8 · 26 kg", prescriptionText(slot, backoffCount = null))
    }

    @Test
    fun `back-off strategy reads as one top set plus back-offs`() {
        val slot = ExerciseSlotDraft(
            exerciseId = 1L,
            sets = "3",
            reps = "5",
            rpe = "7.5",
            weight = "100"
        )

        assertEquals("1 × 5 + 2 back-off @7.5 · 100 kg", prescriptionText(slot, backoffCount = 2))
    }

    @Test
    fun `the locked sets cell shows the same back-off text as the card`() {
        val slot = ExerciseSlotDraft(
            exerciseId = 1L,
            sets = "3",
            reps = "5",
            rpe = "7.5",
            weight = "100"
        )

        assertEquals("1 × 5 + 2 back-off", backoffSetsText(slot.reps, backoffCount = 2))
    }

    @Test
    fun `a single back-off keeps the same wording as the card`() {
        val slot = ExerciseSlotDraft(
            exerciseId = 1L,
            sets = "1",
            reps = "5",
            rpe = "8.5",
            weight = "130"
        )

        assertEquals("1 × 5 + 1 back-off @8.5 · 130 kg", prescriptionText(slot, backoffCount = 1))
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

        assertEquals("3 × 8 @8", prescriptionText(slot, backoffCount = null))
    }

    @Test
    fun `a stored one-decimal RPE renders as the same rule`() {
        val slot = ExerciseSlotDraft(
            exerciseId = 1L,
            sets = "3",
            reps = "5",
            rpe = "8.0",
            weight = ""
        )

        assertEquals("3 × 5 @8", prescriptionText(slot, backoffCount = null))
    }

    @Test
    fun `a blank RPE leaves the at-sign out`() {
        val slot = ExerciseSlotDraft(
            exerciseId = 1L,
            sets = "3",
            reps = "8",
            rpe = "",
            weight = ""
        )

        assertEquals("3 × 8", prescriptionText(slot, backoffCount = null))
    }

    @Test
    fun `the progression sheet names the weight increment`() {
        assertEquals("Increment +2.5 kg", incrementLabel(2.5f))
        assertEquals("Increment +5 kg", incrementLabel(5f))
    }

    @Test
    fun `the back-off percent line floors to one decimal before the weight step`() {
        assertEquals(
            "85% → 87.1, rounded down",
            backoffPercentLine(topWeight = 102.5, percentage = 0.85f)
        )
        // Beregnet kg vises med én decimal (regel 29), også når trinnet rammer et helt tal.
        assertEquals(
            "80% → 82.0, rounded down",
            backoffPercentLine(topWeight = 102.5, percentage = 0.8f)
        )
    }

    @Test
    fun `the shared back-off line drops the redundant zero but keeps a real decimal`() {
        val originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("da-DK"))
        try {
            val whole = ProgressionEngine.BackoffMetrics(weight = 85.0, reps = 6, rpe = 7.0f)
            val fractional = ProgressionEngine.BackoffMetrics(weight = 87.1, reps = 6, rpe = 7.0f)

            assertEquals("2 × 6 @7 · 85 kg", logBackoffLine(whole, count = 2))
            assertEquals("2 × 6 @7 · 87.1 kg", logBackoffLine(fractional, count = 2))
        } finally {
            Locale.setDefault(originalLocale)
        }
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
}
