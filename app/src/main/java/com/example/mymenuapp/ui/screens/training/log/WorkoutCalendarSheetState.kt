package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import java.time.LocalDate

/** Arkets mål og øvelsesarkets tilstand; felterne ligger i `rememberSaveable` (rotation). */
@Stable
internal class WorkoutCalendarSheetState(
    private val copyTargetState: MutableState<Long?>,
    private val templateTargetState: MutableState<Long?>,
    private val exerciseTargetState: MutableState<Long?>,
    private val swapIdState: MutableState<Long?>,
    private val addingState: MutableState<Boolean>
) {
    var copyTargetEpochDay by copyTargetState

    var templateTargetEpochDay by templateTargetState

    var exerciseTargetEpochDay by exerciseTargetState

    var swappingPlannedExerciseId by swapIdState

    var addingToWorkout by addingState

    val copyTargetDate: LocalDate? get() = copyTargetEpochDay?.let(LocalDate::ofEpochDay)

    val templateTargetDate: LocalDate? get() = templateTargetEpochDay?.let(LocalDate::ofEpochDay)

    val exerciseTargetDate: LocalDate? get() = exerciseTargetEpochDay?.let(LocalDate::ofEpochDay)

    fun startExerciseSheet(date: LocalDate, swapId: Long?, adding: Boolean) {
        exerciseTargetEpochDay = date.toEpochDay()
        swappingPlannedExerciseId = swapId
        addingToWorkout = adding
    }

    fun clearExerciseSheet() {
        swappingPlannedExerciseId = null
        addingToWorkout = false
    }
}

@Composable
internal fun rememberWorkoutCalendarSheetState(): WorkoutCalendarSheetState {
    val copyTargetState = rememberSaveable { mutableStateOf<Long?>(null) }
    val templateTargetState = rememberSaveable { mutableStateOf<Long?>(null) }
    val exerciseTargetState = rememberSaveable { mutableStateOf<Long?>(null) }
    val swapIdState = rememberSaveable { mutableStateOf<Long?>(null) }
    val addingState = rememberSaveable { mutableStateOf(false) }
    return remember(copyTargetState, templateTargetState, exerciseTargetState, swapIdState, addingState) {
        WorkoutCalendarSheetState(
            copyTargetState = copyTargetState,
            templateTargetState = templateTargetState,
            exerciseTargetState = exerciseTargetState,
            swapIdState = swapIdState,
            addingState = addingState
        )
    }
}
