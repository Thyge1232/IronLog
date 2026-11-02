package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.domain.RotationSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class S01bLogicTest {

    @Test
    fun `two digit rpe without a dot reads as tenths`() {
        assertEquals(6.5f, parseRpeInput("65", 8f))
        assertEquals(10f, parseRpeInput("10", 8f))
        assertEquals(7.5f, parseRpeInput("7.5", null))
    }

    @Test
    fun `rpe off the grid keeps the current value`() {
        assertEquals(8f, parseRpeInput("7.3", 8f))
        assertEquals(8f, parseRpeInput("0", 8f))
        assertEquals(8f, parseRpeInput("11", 8f))
        assertNull(parseRpeInput("100", null))
        assertEquals(8f, parseRpeInput("", 8f))
    }

    @Test
    fun `weight above 500 kg is refused and the old weight kept`() {
        assertEquals(100.0, parseWeightInput("1000", 100.0), 1e-9)
        assertEquals(500.0, parseWeightInput("500", 100.0), 1e-9)
        assertEquals(100.0, parseWeightInput("500.5", 100.0), 1e-9)
    }

    @Test
    fun `weight far above history is accepted but flagged, never blocked`() {
        // New exercise with small history: 20 kg -> 45 kg is legitimate.
        assertEquals(45.0, parseWeightInput("45", 20.0), 1e-9)
        assertTrue(weightNeedsEcho("45", 20.0))
        assertFalse(weightNeedsEcho("40", 20.0))
        assertFalse(weightNeedsEcho("190", 100.0))
        assertTrue(weightNeedsEcho("250", 100.0))
    }

    @Test
    fun `no history means no 2x echo`() {
        assertFalse(weightNeedsEcho("300", 0.0))
        assertEquals(300.0, parseWeightInput("300", 100.0), 1e-9)
    }

    @Test
    fun `the numpad warns only for a typed weight over twice the last session`() {
        val weight = ActiveInputTarget(
            exerciseId = 1L,
            setId = 2L,
            type = AdjustType.WEIGHT,
            currentValue = "250",
            weightEcho = true
        )

        assertEquals(WEIGHT_ECHO_WARNING, weightEchoWarning(weight))
        assertNull(weightEchoWarning(weight.copy(weightEcho = false)))
        assertNull(weightEchoWarning(weight.copy(type = AdjustType.REPS)))
    }

    // LOGIC-025: the reference is the last session, never an all-time best, so the copy must say so.
    @Test
    fun `the echo warning names the last session`() {
        assertEquals("Over 2× last session — check", WEIGHT_ECHO_WARNING)
    }

    @Test
    fun `weight direction compares with the start weight`() {
        assertEquals(WeightDirection.UP, weightDirection(100.0, 102.5))
        assertEquals(WeightDirection.DOWN, weightDirection(100.0, 97.5))
        assertEquals(WeightDirection.SAME, weightDirection(100.0, 100.0))
        assertEquals(WeightDirection.SAME, weightDirection(null, 100.0))
    }

    @Test
    fun `open session joins the rotation sessions once`() {
        val today = LocalDate.of(2026, 10, 29)
        val days = listOf(WorkoutDayTemplate(id = 7L, programId = 1L, name = "A", orderIndex = 0))
        val done = listOf(RotationSession(today.minusDays(2), 2))
        val withOpen = withOpenSession(done, today to 7L, days)
        assertEquals(listOf(today.minusDays(2), today), withOpen.map { it.date })
        assertEquals(withOpen, withOpenSession(withOpen, today to 7L, days))
        assertEquals(done, withOpenSession(done, null, days))
        assertEquals(done, withOpenSession(done, today to 99L, days))
    }
}
