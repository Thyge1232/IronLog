package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.models.MuscleGroup
import java.time.LocalDate

/** A2/LOGIC-025: the echo compares with the last session's weight, so the copy must not promise an all-time best. */
internal const val WEIGHT_ECHO_WARNING = "Over 2× last session — check"

internal fun weightEchoWarning(input: ActiveInputTarget): String? =
    WEIGHT_ECHO_WARNING.takeIf { input.type == AdjustType.WEIGHT && input.weightEcho }

/** Hvad vælgerens "Add" skriver: tilføj til kørende pas bevarer rækkefølge og mål (R3:LOGIC-001b). */
internal enum class PickerWrite { SWAP, ADD_TO_WORKOUT, NEW_SESSION }

internal fun pickerWrite(swapping: Boolean, addingToWorkout: Boolean): PickerWrite = when {
    swapping -> PickerWrite.SWAP
    addingToWorkout -> PickerWrite.ADD_TO_WORKOUT
    else -> PickerWrite.NEW_SESSION
}

/** Navngiver øvelsen i fortryd-snackbaren; uden navn står den neutrale tekst. */
internal fun exerciseDeletedMessage(name: String?): String =
    name?.takeIf { it.isNotBlank() }?.let { "$it deleted" } ?: "Exercise deleted"

/** Forløbne dage med mindst ét logget sæt og et pas, der aldrig blev afsluttet. */
internal fun partialDates(pageCache: Map<LocalDate, WorkoutPageState>, today: LocalDate): Set<LocalDate> =
    pageCache.filter { (date, page) ->
        date.isBefore(today) && page.workout?.isCompleted == false &&
            page.exercises.any { ex -> ex.sets.any { it.isCompleted } }
    }.keys

/** Fortryd-snackbaren efter et bytte; navnet på den nye øvelse, når siden er genindlæst. */
internal fun swapUndoMessage(payload: SwapUndoPayload, exercises: List<ExerciseWithSets>): String {
    val name = exercises
        .firstOrNull { it.exercise.id == payload.newPlannedExerciseId }
        ?.template?.name
        ?.takeIf { it.isNotBlank() }
    return if (name == null) "Exercise swapped" else "Swapped to $name"
}

/** Id på den gemte øvelse i vælgerens liste, fundet på navn (IL-133); ved flere med samme navn vælges den nyeste (højeste id). */
internal fun pickerIdForSavedName(
    results: Map<MuscleGroup, List<ExerciseDao.ExerciseWithMeta>>,
    name: String
): Long? = results.values.flatten()
    .filter { it.exercise.name.equals(name, ignoreCase = true) }
    .maxByOrNull { it.exercise.id }?.exercise?.id

/** §3-B2f: one set is not identifiable without its exercise and set number. */
internal fun setDeletedMessage(payload: SetUndoPayload, exercises: List<ExerciseWithSets>): String {
    val name = exercises
        .firstOrNull { it.exercise.id == payload.deletedSet.plannedExerciseId }
        ?.template?.name
        ?.takeIf { it.isNotBlank() }
    val setNumber = payload.deletedSet.setNumber
    return if (name == null) "Set $setNumber deleted" else "$name · set $setNumber deleted"
}
