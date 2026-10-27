package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.SetInput
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class SetDeletedMessageTest {

    private fun payload(setNumber: Int) = SetUndoPayload(
        date = LocalDate.of(2026, 10, 28),
        deletedSet = SetInput(
            id = 7L,
            plannedExerciseId = 101L,
            setNumber = setNumber,
            weight = 100.0,
            reps = 8,
            volume = 800.0,
            estimated1RM = 127.0
        ),
        originalOrder = listOf(7L)
    )

    private fun exercise(id: Long, name: String) = ExerciseWithSets(
        clientId = "ex_$id",
        exercise = PlannedExercise(
            id = id,
            exerciseId = 1L,
            workoutId = 10L,
            order = 0,
            targetSets = 3,
            targetReps = 8,
            targetWeight = 100.0
        ),
        template = Exercise(id = 1L, name = name, isCustom = false),
        sets = persistentListOf()
    )

    @Test
    fun `navngiver oevlse og saetnummer`() {
        assertEquals(
            "Squat · set 2 deleted",
            setDeletedMessage(payload(2), listOf(exercise(101L, "Squat")))
        )
    }

    @Test
    fun `falder tilbage til saetnummer naar oevlsen ikke er i cachen`() {
        assertEquals("Set 2 deleted", setDeletedMessage(payload(2), emptyList()))
    }
}
