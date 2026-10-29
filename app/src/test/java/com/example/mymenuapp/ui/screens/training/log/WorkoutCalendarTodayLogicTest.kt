package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.models.MuscleGroup
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class WorkoutCalendarTodayLogicTest {

    private val today = LocalDate.of(2026, 10, 29)
    private val yesterday = today.minusDays(1)

    private fun page(date: LocalDate, logged: Boolean, completed: Boolean = false) = testPage(
        date = date,
        isCompleted = completed,
        exercises = listOf(
            testExercise(sets = listOf(testSet(id = 1L, isCompleted = logged)))
        )
    )

    @Test
    fun `a deleted exercise is named in the undo message`() {
        assertEquals("Bench Press deleted", exerciseDeletedMessage("Bench Press"))
        assertEquals("Exercise deleted", exerciseDeletedMessage(null))
        assertEquals("Exercise deleted", exerciseDeletedMessage(" "))
    }

    @Test
    fun `only past unfinished days with a logged set are partial`() {
        val cache = mapOf(
            yesterday to page(yesterday, logged = true),
            today.minusDays(2) to page(today.minusDays(2), logged = false),
            today.minusDays(3) to page(today.minusDays(3), logged = true, completed = true),
            today to page(today, logged = true)
        )

        assertEquals(setOf(yesterday), partialDates(cache, today))
    }

    @Test
    fun `the muscle bar is one line of name and sets done over target`() {
        val line = rotationVolumeLine(
            listOf(
                MuscleVolume(MuscleGroup.CHEST, hardSetsDone = 2, weeklyTarget = 8),
                MuscleVolume(MuscleGroup.TRICEPS, hardSetsDone = 4, weeklyTarget = 4)
            )
        )

        assertEquals("Chest 2/8 · Triceps 4/4", line)
    }
}
