package com.example.ironlog.ui.screens.training.log

import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

// Rotation with an open sheet: the target and the exercise sheet's input mode must survive restoration.
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class WorkoutCalendarSheetStateRestoreTest {

    @get:Rule
    val compose = createComposeRule()

    private fun restored(change: (WorkoutCalendarSheetState) -> Unit): WorkoutCalendarSheetState {
        val tester = StateRestorationTester(compose)
        lateinit var state: WorkoutCalendarSheetState
        tester.setContent { state = rememberWorkoutCalendarSheetState() }
        compose.runOnIdle { change(state) }
        tester.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        return state
    }

    @Test
    fun `open copy sheet keeps its target date`() {
        val day = LocalDate.of(2026, 10, 27)

        val state = restored { it.copyTargetEpochDay = day.toEpochDay() }

        assertEquals(day.toEpochDay(), state.copyTargetEpochDay)
        assertEquals(day, state.copyTargetDate)
    }

    @Test
    fun `open template sheet keeps its target date`() {
        val day = LocalDate.of(2026, 10, 26)

        val state = restored { it.templateTargetEpochDay = day.toEpochDay() }

        assertEquals(day, state.templateTargetDate)
    }

    @Test
    fun `open swap sheet keeps date and swap mode`() {
        val day = LocalDate.of(2026, 10, 28)

        val state = restored { it.startExerciseSheet(day, swapId = 42L, adding = false) }

        assertEquals(day, state.exerciseTargetDate)
        assertEquals(42L, state.swappingPlannedExerciseId)
        assertEquals(
            PickerWrite.SWAP,
            pickerWrite(swapping = state.swappingPlannedExerciseId != null, addingToWorkout = state.addingToWorkout)
        )
    }

    @Test
    fun `open add sheet keeps date and add mode`() {
        val day = LocalDate.of(2026, 10, 29)

        val state = restored { it.startExerciseSheet(day, swapId = null, adding = true) }

        assertEquals(day, state.exerciseTargetDate)
        assertEquals(
            PickerWrite.ADD_TO_WORKOUT,
            pickerWrite(swapping = state.swappingPlannedExerciseId != null, addingToWorkout = state.addingToWorkout)
        )
    }

    @Test
    fun `open build sheet keeps new-session mode`() {
        val day = LocalDate.of(2026, 10, 30)

        val state = restored { it.startExerciseSheet(day, swapId = null, adding = false) }

        assertEquals(day, state.exerciseTargetDate)
        assertEquals(
            PickerWrite.NEW_SESSION,
            pickerWrite(swapping = state.swappingPlannedExerciseId != null, addingToWorkout = state.addingToWorkout)
        )
    }

    @Test
    fun `a cleared target stays empty`() {
        val state = restored { it.copyTargetEpochDay = null }

        assertNull(state.copyTargetDate)
    }
}
