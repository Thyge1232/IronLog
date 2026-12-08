package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.testutil.workoutJoinRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** The CSV may only name real exercises; a LEFT JOIN row without one is not a row. */
class AiExportCsvTest {

    @Test
    fun `a completed workout without planned exercises writes no csv row`() {
        val row = workoutJoinRow(workoutId = 7L, date = LocalDate.of(2026, 3, 10))

        val lines = listOf(row).mapNotNull { buildCsvLine(it, emptyMap(), emptyMap()) }

        assertTrue(lines.isEmpty())
    }

    @Test
    fun `no csv line can name a phantom exercise`() {
        val row = workoutJoinRow(workoutId = 7L)

        assertNull(buildCsvLine(row, mapOf(0L to "Ghost"), emptyMap()))
    }

    @Test
    fun `an empty workout next to a real one keeps the real csv row`() {
        val empty = workoutJoinRow(workoutId = 7L, date = LocalDate.of(2026, 3, 10))
        val real = workoutJoinRow(
            workoutId = 8L,
            date = LocalDate.of(2026, 3, 11),
            exerciseId = 21L,
            baseExerciseId = 3L
        )

        val lines = listOf(empty, real)
            .mapNotNull { buildCsvLine(it, mapOf(3L to "Bench Press"), emptyMap()) }

        assertEquals(1, lines.size)
        assertTrue(lines.single().startsWith("2026-03-11,Bench Press,"))
    }

    @Test
    fun `a planned exercise without logged sets writes no csv row`() {
        val noSet = workoutJoinRow(
            workoutId = 9L,
            date = LocalDate.of(2026, 3, 12),
            exerciseId = 22L,
            baseExerciseId = 3L
        ).copy(setId = null, setNumber = null, weight = null, reps = null)

        assertNull(buildCsvLine(noSet, mapOf(3L to "Bench Press"), emptyMap()))
    }

    // K3:SEC-02
    @Test
    fun `a formula character at the start of a field is neutralised`() {
        assertEquals("'=2+2", escapeCsv("=2+2"))
        assertEquals("'+1", escapeCsv("+1"))
        assertEquals("'-1", escapeCsv("-1"))
        assertEquals("'@SUM(A1)", escapeCsv("@SUM(A1)"))
    }

    // K3:SEC-02
    @Test
    fun `a carriage return cannot break the csv row`() {
        assertEquals("\"Squat\nPress\"", escapeCsv("Squat\rPress"))
        assertEquals("\"Squat\nPress\"", escapeCsv("Squat\r\nPress"))
    }

    // K3:SEC-02
    @Test
    fun `a formula character inside a name is not changed`() {
        assertEquals("Bench Press", escapeCsv("Bench Press"))
        assertEquals("1=1", escapeCsv("1=1"))
    }
}
