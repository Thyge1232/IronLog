package com.example.ironlog.ui.screens.training.log

import com.example.ironlog.data.local.ExerciseDao
import com.example.ironlog.data.models.MuscleGroup
import java.time.LocalDate

// The echo compares with the last session's weight, so the copy must not promise an all-time best.
internal const val WEIGHT_ECHO_WARNING = "Over 2× last session — check"

internal fun weightEchoWarning(input: ActiveInputTarget): String? =
    WEIGHT_ECHO_WARNING.takeIf { input.type == AdjustType.WEIGHT && input.weightEcho }

// What the picker's \"Add\" writes: adding to a running session keeps order and targets.
internal enum class PickerWrite { SWAP, ADD_TO_WORKOUT, NEW_SESSION }

internal fun pickerWrite(swapping: Boolean, addingToWorkout: Boolean): PickerWrite = when {
    swapping -> PickerWrite.SWAP
    addingToWorkout -> PickerWrite.ADD_TO_WORKOUT
    else -> PickerWrite.NEW_SESSION
}

// Names the exercise in the undo snackbar; without a name it uses the neutral text.
internal fun exerciseDeletedMessage(name: String?): String =
    name?.takeIf { it.isNotBlank() }?.let { "$it deleted" } ?: "Exercise deleted"

// Past days with at least one logged set and a session that was never finished.
internal fun partialDates(pageCache: Map<LocalDate, WorkoutPageState>, today: LocalDate): Set<LocalDate> =
    pageCache.filter { (date, page) ->
        date.isBefore(today) && page.workout?.isCompleted == false &&
            page.exercises.any { ex -> ex.sets.any { it.isCompleted } }
    }.keys

// Undo snackbar after a swap; the new exercise's name once the page is reloaded.
internal fun swapUndoMessage(payload: SwapUndoPayload, exercises: List<ExerciseWithSets>): String {
    val name = exercises
        .firstOrNull { it.exercise.id == payload.newPlannedExerciseId }
        ?.template?.name
        ?.takeIf { it.isNotBlank() }
    return if (name == null) "Exercise swapped" else "Swapped to $name"
}

// Id of the saved exercise in the picker's list, found by name; with duplicates the newest (highest id) wins.
internal fun pickerIdForSavedName(
    results: Map<MuscleGroup, List<ExerciseDao.ExerciseWithMeta>>,
    name: String
): Long? = results.values.flatten()
    .filter { it.exercise.name.equals(name, ignoreCase = true) }
    .maxByOrNull { it.exercise.id }?.exercise?.id

// One set is not identifiable without its exercise and set number.
internal fun setDeletedMessage(payload: SetUndoPayload, exercises: List<ExerciseWithSets>): String {
    val name = exercises
        .firstOrNull { it.exercise.id == payload.deletedSet.plannedExerciseId }
        ?.template?.name
        ?.takeIf { it.isNotBlank() }
    val setNumber = payload.deletedSet.setNumber
    return if (name == null) "Set $setNumber deleted" else "$name · set $setNumber deleted"
}
