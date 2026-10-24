package com.example.mymenuapp.domain.ai

import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate

object AiPatchValidator {

    data class ValidationContext(
        val activeProgram: ProgramTemplate?,
        val dayTemplates: List<WorkoutDayTemplate>,
        val exerciseSlots: List<ExerciseSlot>,
        val exercises: List<Exercise>,
        val latestPlannedExercises: Map<Long, PlannedExercise>, // exerciseId -> latest PlannedExercise
        val latestPlannedByDay: Map<Pair<Long, Long>, PlannedExercise> = emptyMap() // dayId + exerciseId -> latest
    )

    fun validate(patchRaw: AiPatchRaw, context: ValidationContext): ValidatedAiPatch {
        val validatedActions = mutableListOf<ValidatedAiAction>()
        val unresolvableErrors = mutableListOf<String>()

        val exerciseByName = context.exercises.associateBy { normalizeName(it.name) }
        val dayTemplates = context.dayTemplates

        patchRaw.actions.forEachIndexed { index, rawAction ->
            val actionId = "action_$index"
            when (rawAction.type.uppercase()) {
                "ADJUST_TARGET" -> {
                    val exName = rawAction.exercise ?: rawAction.currentExercise
                    if (exName.isNullOrBlank()) {
                        unresolvableErrors.add("ADJUST_TARGET missing exercise name.")
                        return@forEachIndexed
                    }

                    val exercise = findExercise(exName, exerciseByName, context.exercises)
                    if (exercise == null) {
                        unresolvableErrors.add("Could not find exercise '$exName' in exercise library.")
                        return@forEachIndexed
                    }

                    val requestedDay = rawAction.day?.takeIf { it.isNotBlank() }
                    val day = requestedDay?.let { findDay(it, dayTemplates) }
                    if (requestedDay != null && day == null) {
                        unresolvableErrors.add("Could not find day '$requestedDay' for ADJUST_TARGET.")
                        return@forEachIndexed
                    }
                    val slot = day?.let { resolvedDay ->
                        context.exerciseSlots.firstOrNull {
                            it.workoutDayId == resolvedDay.id && it.exerciseId == exercise.id
                        }
                    }
                    if (day != null && slot == null) {
                        unresolvableErrors.add("Could not find program slot for '${exercise.name}' on '${day.name}'.")
                        return@forEachIndexed
                    }

                    val currentPlanned = if (day != null) {
                        context.latestPlannedByDay[day.id to exercise.id]
                    } else {
                        context.latestPlannedExercises[exercise.id]
                    }
                    validatedActions.add(
                        ValidatedAiAction.AdjustTarget(
                            id = actionId,
                            slotId = slot?.id,
                            dayId = slot?.workoutDayId,
                            exerciseId = exercise.id,
                            exerciseName = exercise.name,
                            currentTargetWeight = currentPlanned?.targetWeight,
                            newTargetWeight = rawAction.targetWeightKg,
                            currentTargetReps = currentPlanned?.targetReps,
                            newTargetReps = rawAction.targetReps,
                            currentTargetRpe = currentPlanned?.targetRpe,
                            newTargetRpe = rawAction.targetRpe,
                            reason = rawAction.reason
                        )
                    )
                }

                "ADJUST_SETS" -> {
                    val exName = rawAction.exercise ?: rawAction.currentExercise
                    if (exName.isNullOrBlank()) {
                        unresolvableErrors.add("ADJUST_SETS missing exercise name.")
                        return@forEachIndexed
                    }

                    val exercise = findExercise(exName, exerciseByName, context.exercises)
                    if (exercise == null) {
                        unresolvableErrors.add("Could not find exercise '$exName' for ADJUST_SETS.")
                        return@forEachIndexed
                    }

                    val day = findDay(rawAction.day, dayTemplates)
                    if (!rawAction.day.isNullOrBlank() && day == null) {
                        unresolvableErrors.add("Could not find day '${rawAction.day}' for ADJUST_SETS.")
                        return@forEachIndexed
                    }
                    val slot = if (day != null) {
                        context.exerciseSlots.firstOrNull { it.workoutDayId == day.id && it.exerciseId == exercise.id }
                    } else {
                        context.exerciseSlots.firstOrNull { it.exerciseId == exercise.id }
                    }

                    if (slot == null) {
                        unresolvableErrors.add("Could not find program slot for '${exercise.name}' in active program.")
                        return@forEachIndexed
                    }

                    val resolvedDayName = day?.name ?: dayTemplates.firstOrNull { it.id == slot.workoutDayId }?.name ?: "Program Day"
                    val newSets = rawAction.targetSets ?: 3

                    validatedActions.add(
                        ValidatedAiAction.AdjustSets(
                            id = actionId,
                            slotId = slot.id,
                            dayId = slot.workoutDayId,
                            dayName = resolvedDayName,
                            exerciseId = exercise.id,
                            exerciseName = exercise.name,
                            currentSets = slot.targetSets,
                            newSets = newSets,
                            reason = rawAction.reason
                        )
                    )
                }

                "SWAP_EXERCISE" -> {
                    val currName = rawAction.currentExercise ?: rawAction.exercise
                    val replName = rawAction.replacementExercise
                    if (currName.isNullOrBlank() || replName.isNullOrBlank()) {
                        unresolvableErrors.add("SWAP_EXERCISE requires both currentExercise and replacementExercise.")
                        return@forEachIndexed
                    }

                    val currentEx = findExercise(currName, exerciseByName, context.exercises)
                    val replEx = findExercise(replName, exerciseByName, context.exercises)

                    if (currentEx == null) {
                        unresolvableErrors.add("Could not find current exercise '$currName' in library.")
                        return@forEachIndexed
                    }
                    if (replEx == null) {
                        unresolvableErrors.add("Could not find replacement exercise '$replName' in library.")
                        return@forEachIndexed
                    }

                    val day = findDay(rawAction.day, dayTemplates)
                    if (!rawAction.day.isNullOrBlank() && day == null) {
                        unresolvableErrors.add("Could not find day '${rawAction.day}' for SWAP_EXERCISE.")
                        return@forEachIndexed
                    }
                    val slot = if (day != null) {
                        context.exerciseSlots.firstOrNull { it.workoutDayId == day.id && it.exerciseId == currentEx.id }
                    } else {
                        context.exerciseSlots.firstOrNull { it.exerciseId == currentEx.id }
                    }

                    if (slot == null) {
                        unresolvableErrors.add("Could not find slot for '${currentEx.name}' in program.")
                        return@forEachIndexed
                    }

                    val resolvedDayName = day?.name ?: dayTemplates.firstOrNull { it.id == slot.workoutDayId }?.name ?: "Program Day"

                    validatedActions.add(
                        ValidatedAiAction.SwapExercise(
                            id = actionId,
                            slotId = slot.id,
                            dayId = slot.workoutDayId,
                            dayName = resolvedDayName,
                            currentExerciseId = currentEx.id,
                            currentExerciseName = currentEx.name,
                            replacementExerciseId = replEx.id,
                            replacementExerciseName = replEx.name,
                            reason = rawAction.reason
                        )
                    )
                }

                else -> {
                    unresolvableErrors.add("Unknown action type '${rawAction.type}'.")
                }
            }
        }

        return ValidatedAiPatch(
            summary = patchRaw.summary ?: "AI Program Justeringer",
            actions = validatedActions,
            unresolvableErrors = unresolvableErrors
        )
    }

    private fun findExercise(query: String, normalizedMap: Map<String, Exercise>, all: List<Exercise>): Exercise? {
        val norm = normalizeName(query)
        normalizedMap[norm]?.let { return it }

        // Fuzzy fallback: check contains
        return all.firstOrNull {
            val exNorm = normalizeName(it.name)
            exNorm.contains(norm) || norm.contains(exNorm)
        }
    }

    private fun findDay(query: String?, days: List<WorkoutDayTemplate>): WorkoutDayTemplate? {
        if (query.isNullOrBlank()) return days.firstOrNull()
        return findDayOrNull(query, days)
    }

    private fun findDayOrNull(query: String, days: List<WorkoutDayTemplate>): WorkoutDayTemplate? {
        val norm = normalizeName(query)
        return days.firstOrNull {
            val dNorm = normalizeName(it.name)
            dNorm == norm || dNorm.contains(norm) || norm.contains(dNorm)
        }
    }

    private fun normalizeName(str: String): String =
        str.lowercase().replace(Regex("[^a-z0-9]"), "").trim()
}
