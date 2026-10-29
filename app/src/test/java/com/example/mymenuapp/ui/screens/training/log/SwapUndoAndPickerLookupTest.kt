package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class SwapUndoAndPickerLookupTest {

    private val payload = SwapUndoPayload(
        date = LocalDate.of(2026, 10, 29),
        originalPlannedExerciseId = 1L,
        newPlannedExerciseId = 2L,
        removedSets = emptyList(),
        originalTargetSets = 3
    )

    private fun planned(id: Long, name: String) = ExerciseWithSets(
        clientId = "ex_$id",
        exercise = PlannedExercise(
            id = id, exerciseId = 9L, workoutId = 10L, order = 0,
            targetSets = 3, targetReps = 8, targetWeight = 100.0
        ),
        template = Exercise(id = 9L, name = name, isCustom = false),
        sets = persistentListOf()
    )

    @Test
    fun `swap snackbar names the new exercise once the page has reloaded`() {
        assertEquals("Swapped to Row", swapUndoMessage(payload, listOf(planned(2L, "Row"))))
    }

    @Test
    fun `swap snackbar falls back to a neutral text before the reload`() {
        assertEquals("Exercise swapped", swapUndoMessage(payload, listOf(planned(1L, "Squat"))))
    }

    private fun meta(id: Long, name: String) =
        ExerciseDao.ExerciseWithMeta(Exercise(id = id, name = name, isCustom = true), null, null)

    @Test
    fun `saved exercise is found by name in any muscle group, ignoring case`() {
        val results = mapOf(
            MuscleGroup.CHEST to listOf(meta(1L, "Bench")),
            MuscleGroup.BACK to listOf(meta(2L, "Cable Row"))
        )
        assertEquals(2L, pickerIdForSavedName(results, "cable row"))
        assertNull(pickerIdForSavedName(results, "Unknown"))
    }

    @Test
    fun `same name twice picks the newest exercise`() {
        val results = mapOf(
            MuscleGroup.CHEST to listOf(meta(5L, "Press"), meta(9L, "Press")),
            MuscleGroup.BACK to listOf(meta(7L, "press"))
        )
        assertEquals(9L, pickerIdForSavedName(results, "Press"))
    }
}
