package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.ProgressionStrategy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class ExerciseCardRulesTest {

    private fun set(number: Int, weight: Double, reps: Int) = SetInput(
        id = number.toLong(),
        plannedExerciseId = 101L,
        setNumber = number,
        weight = weight,
        reps = reps,
        isCompleted = true,
        volume = weight * reps,
        estimated1RM = weight
    )

    private val backoff = ProgressionStrategy.RpeAuto(
        targetReps = 6,
        targetRpe = 8f,
        backoffPercentage = 0.85f,
        backoffSetCount = 2,
        smallestIncrementKg = 2.5f
    )

    @Test
    fun `last line names the top set and counts the back-offs`() {
        val history = listOf(set(1, 100.0, 6), set(2, 85.0, 6), set(3, 85.0, 6))

        assertEquals("Last 100 kg × 6 (+2 back-offs)", lastSessionLine(history, backoff))
    }

    @Test
    fun `last line without back-offs counts plain sets`() {
        val history = listOf(set(1, 100.0, 6), set(2, 100.0, 5))

        assertEquals("Last 100 kg × 6 (+1 set)", lastSessionLine(history, null))
    }

    @Test
    fun `last line is empty without history`() {
        assertNull(lastSessionLine(emptyList(), backoff))
    }

    // Regel 28: alle tal er Locale.US, også når telefonen står på dansk.
    @Test
    fun `last line keeps the English decimal point under a Danish locale`() {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("da-DK"))
            assertEquals("Last 102.5 kg × 6", lastSessionLine(listOf(set(1, 102.5, 6)), null))
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun `back-off label names the logged top set`() {
        val sets = listOf(set(1, 100.0, 8), set(2, 85.0, 8))

        assertEquals(
            SetRoleLabel("Back-off", "set 2 · 85% of 100 kg"),
            setRoleLabel(2, backoff, topSetWeightKg(sets, suggestedWeight = null))
        )
    }

    @Test
    fun `top-set weight falls back to the suggested load`() {
        assertEquals(100.0, topSetWeightKg(emptyList(), suggestedWeight = 100.0)!!, 0.0)
        assertEquals(100.0, topSetWeightKg(listOf(set(1, 0.0, 8)), suggestedWeight = 100.0)!!, 0.0)
        assertNull(topSetWeightKg(emptyList(), suggestedWeight = 0.0))
    }

    @Test
    fun `plate line reads total per side before the plates`() {
        assertEquals("40 kg/side: 2 x 20", plateLineText(100.0, 20.0))
        assertEquals("60 kg/side: 3 x 20", plateLineText(140.0, 20.0))
        assertEquals("20 kg/side: 20", plateLineText(60.0, 20.0))
    }

    @Test
    fun `plate line follows the edited set weight`() {
        val sets = listOf(set(1, 100.0, 6), set(2, 105.0, 5))

        assertEquals(105.0, plateWeightForLine(100.0, 105.0, sets)!!, 0.0)
        assertEquals("42.5 kg/side: 2 x 20 + 2.5", plateLineText(105.0, 20.0))
    }

    @Test
    fun `plate line waits for a weight above the bar`() {
        assertNull(plateLineText(20.0, 20.0))
        assertNull(plateLineText(null, 20.0))
    }

    @Test
    fun `delete body names today's logged sets and keeps earlier sessions`() {
        assertEquals(
            "Removes Bench Press and its 1 logged set from this workout. Earlier sessions are kept.",
            deleteExerciseDialogBody("Bench Press", 1)
        )
        assertEquals(
            "Removes Bench Press and its 3 logged sets from this workout. Earlier sessions are kept.",
            deleteExerciseDialogBody("Bench Press", 3)
        )
    }
}
