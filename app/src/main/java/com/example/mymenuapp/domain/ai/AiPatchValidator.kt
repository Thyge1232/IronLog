package com.example.mymenuapp.domain.ai

import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.data.models.displayName
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionStrategyParser
import java.util.Locale

object AiPatchValidator {

    private val WEIGHT_RANGE = 0.5..500.0
    private val REPS_RANGE = 1..100
    private val RPE_RANGE = 1f..10f
    private val SETS_RANGE = 1..20
    private const val WEIGHT_EPSILON = 1e-9
    private const val RPE_EPSILON = 1e-4f
    private val NON_ALPHANUMERIC_REGEX = Regex("[^\\p{L}\\p{Nd}]")

    data class ValidationContext(
        val activeProgram: ProgramTemplate?,
        val dayTemplates: List<WorkoutDayTemplate>,
        val exerciseSlots: List<ExerciseSlot>,
        val exercises: List<Exercise>,
        // dayId + exerciseId -> the newest completed plan for that day
        val latestPlannedByDay: Map<Pair<Long, Long>, PlannedExercise> = emptyMap()
    )

    fun validate(patchRaw: AiPatchRaw, context: ValidationContext): ValidatedAiPatch {
        val validatedActions = mutableListOf<ValidatedAiAction>()
        val unresolvableErrors = mutableListOf<String>()

        val exerciseByDisplayName = context.exercises.associateBy { normalizeName(it.displayName()) }
        val dayTemplates = context.dayTemplates

        patchRaw.actions.forEachIndexed { index, rawAction ->
            val actionId = "action_$index"
            when (rawAction.type.uppercase(Locale.US)) {
                "ADJUST_TARGET" -> {
                    targetRangeError(rawAction)?.let {
                        unresolvableErrors.add(it)
                        return@forEachIndexed
                    }
                    val exName = rawAction.exercise ?: rawAction.currentExercise
                    if (exName.isNullOrBlank()) {
                        unresolvableErrors.add("ADJUST_TARGET missing exercise name.")
                        return@forEachIndexed
                    }

                    val exercise = findExercise(exName, exerciseByDisplayName)
                    if (exercise == null) {
                        unresolvableErrors.add("Could not find exercise '$exName' in exercise library.")
                        return@forEachIndexed
                    }

                    val requestedDay = rawAction.day?.takeIf { it.isNotBlank() }
                    if (requestedDay == null) {
                        unresolvableErrors.add(
                            "ADJUST_TARGET for '$exName' has no \"day\": a target belongs to one day's " +
                                "program slot, and without it every day that trains the exercise would be rewritten."
                        )
                        return@forEachIndexed
                    }
                    val day = findDay(requestedDay, dayTemplates)
                    if (day == null) {
                        unresolvableErrors.add("Could not find day '$requestedDay' for ADJUST_TARGET.")
                        return@forEachIndexed
                    }
                    val slot = context.exerciseSlots.firstOrNull {
                        it.workoutDayId == day.id && it.exerciseId == exercise.id
                    }
                    if (slot == null) {
                        unresolvableErrors.add("Could not find program slot for '${exercise.displayName()}' on '${day.name}'.")
                        return@forEachIndexed
                    }

                    if (rawAction.targetWeightKg == null && rawAction.targetReps == null && rawAction.targetRpe == null) {
                        unresolvableErrors.add(
                            "ADJUST_TARGET for '${exercise.displayName()}' on '${day.name}' specifies no targets: " +
                                "weight, reps, and RPE are all null."
                        )
                        return@forEachIndexed
                    }

                    // Before = what Today shows: a complete computed target wins over the slot's
                    // stored prescription (buildTargetDisplay, WorkoutPageBuilders.kt:78).
                    val planned = context.latestPlannedByDay[day.id to exercise.id]
                    val current = currentTarget(planned, slot)
                    if (rawAction.changesNothing(current)) {
                        unresolvableErrors.add(
                            "ADJUST_TARGET for '${exercise.displayName()}' on '${day.name}' changes nothing: " +
                                "the values already match Today's target."
                        )
                        return@forEachIndexed
                    }
                    validatedActions.add(
                        ValidatedAiAction.AdjustTarget(
                            id = actionId,
                            slotId = slot.id,
                            dayId = slot.workoutDayId,
                            dayName = day.name,
                            exerciseId = exercise.id,
                            exerciseName = exercise.displayName(),
                            currentTargetWeight = current.weight,
                            newTargetWeight = rawAction.targetWeightKg,
                            currentTargetReps = current.reps,
                            newTargetReps = rawAction.targetReps,
                            currentTargetRpe = current.rpe,
                            newTargetRpe = rawAction.targetRpe,
                            reason = rawAction.reason
                        )
                    )
                }

                "ADJUST_SETS" -> {
                    val newSets = rawAction.targetSets
                    if (newSets == null) {
                        unresolvableErrors.add("ADJUST_SETS missing targetSets.")
                        return@forEachIndexed
                    }
                    if (newSets !in SETS_RANGE) {
                        unresolvableErrors.add("ADJUST_SETS targetSets $newSets is outside ${SETS_RANGE.first}..${SETS_RANGE.last}.")
                        return@forEachIndexed
                    }
                    val exName = rawAction.exercise ?: rawAction.currentExercise
                    if (exName.isNullOrBlank()) {
                        unresolvableErrors.add("ADJUST_SETS missing exercise name.")
                        return@forEachIndexed
                    }

                    val exercise = findExercise(exName, exerciseByDisplayName)
                    if (exercise == null) {
                        unresolvableErrors.add("Could not find exercise '$exName' for ADJUST_SETS.")
                        return@forEachIndexed
                    }

                    val requestedDay = rawAction.day?.takeIf { it.isNotBlank() }
                    if (requestedDay == null) {
                        unresolvableErrors.add("ADJUST_SETS requires a day name.")
                        return@forEachIndexed
                    }
                    val day = findDay(requestedDay, dayTemplates)
                    if (day == null) {
                        unresolvableErrors.add("Could not find day '$requestedDay' for ADJUST_SETS.")
                        return@forEachIndexed
                    }
                    val slot = context.exerciseSlots.firstOrNull {
                        it.workoutDayId == day.id && it.exerciseId == exercise.id
                    }

                    if (slot == null) {
                        unresolvableErrors.add("Could not find program slot for '${exercise.displayName()}' on '${day.name}'.")
                        return@forEachIndexed
                    }

                    if (setsAreLocked(slot)) {
                        unresolvableErrors.add(
                            "ADJUST_SETS blocked for '${exercise.displayName()}' on '${day.name}': sets are locked by the back-off strategy."
                        )
                        return@forEachIndexed
                    }
                    if (newSets == slot.targetSets) {
                        unresolvableErrors.add(
                            "ADJUST_SETS for '${exercise.displayName()}' on '${day.name}' changes nothing: " +
                                "the slot already prescribes $newSets sets."
                        )
                        return@forEachIndexed
                    }

                    validatedActions.add(
                        ValidatedAiAction.AdjustSets(
                            id = actionId,
                            slotId = slot.id,
                            dayId = slot.workoutDayId,
                            dayName = day.name,
                            exerciseId = exercise.id,
                            exerciseName = exercise.displayName(),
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

                    val currentEx = findExercise(currName, exerciseByDisplayName)
                    val replEx = findExercise(replName, exerciseByDisplayName)

                    if (currentEx == null) {
                        unresolvableErrors.add("Could not find current exercise '$currName' in library.")
                        return@forEachIndexed
                    }
                    if (replEx == null) {
                        unresolvableErrors.add("Could not find replacement exercise '$replName' in library.")
                        return@forEachIndexed
                    }
                    if (currentEx.id == replEx.id) {
                        unresolvableErrors.add(
                            "SWAP_EXERCISE for '${currentEx.displayName()}' names the same exercise as current and replacement."
                        )
                        return@forEachIndexed
                    }

                    val requestedDay = rawAction.day?.takeIf { it.isNotBlank() }
                    if (requestedDay == null) {
                        unresolvableErrors.add("SWAP_EXERCISE requires a day name.")
                        return@forEachIndexed
                    }
                    val day = findDay(requestedDay, dayTemplates)
                    if (day == null) {
                        unresolvableErrors.add("Could not find day '$requestedDay' for SWAP_EXERCISE.")
                        return@forEachIndexed
                    }
                    val slot = context.exerciseSlots.firstOrNull {
                        it.workoutDayId == day.id && it.exerciseId == currentEx.id
                    }

                    if (slot == null) {
                        unresolvableErrors.add("Could not find slot for '${currentEx.displayName()}' on '${day.name}'.")
                        return@forEachIndexed
                    }

                    validatedActions.add(
                        ValidatedAiAction.SwapExercise(
                            id = actionId,
                            slotId = slot.id,
                            dayId = slot.workoutDayId,
                            dayName = day.name,
                            currentExerciseId = currentEx.id,
                            currentExerciseName = currentEx.displayName(),
                            replacementExerciseId = replEx.id,
                            replacementExerciseName = replEx.displayName(),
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
            summary = patchRaw.summary ?: "AI Program Adjustments",
            actions = validatedActions,
            unresolvableErrors = unresolvableErrors
        )
    }

    /** The "before" triple: Today's complete next-session target wins, else the stored plan. Half a
     *  triple is not a number any screen shows. */
    private data class CurrentTarget(val weight: Double?, val reps: Int?, val rpe: Float?)

    /** A field the AI did not send is not a change; every sent field must match the current target. */
    private fun AiActionRaw.changesNothing(current: CurrentTarget): Boolean {
        val sameWeight = targetWeightKg?.let { new ->
            current.weight?.let { kotlin.math.abs(new - it) < WEIGHT_EPSILON } ?: false
        } ?: true
        val sameReps = targetReps?.let { new -> new == current.reps } ?: true
        val sameRpe = targetRpe?.let { new ->
            current.rpe?.let { kotlin.math.abs(new - it) < RPE_EPSILON } ?: false
        } ?: true
        return sameWeight && sameReps && sameRpe
    }

    private fun currentTarget(planned: PlannedExercise?, slot: ExerciseSlot): CurrentTarget {
        if (planned != null) {
            val nextWeight = planned.nextSessionTargetWeight
            if (nextWeight != null && nextWeight > 0.0 &&
                planned.nextSessionTargetReps != null && planned.nextSessionTargetRpe != null
            ) {
                return CurrentTarget(nextWeight, planned.nextSessionTargetReps, planned.nextSessionTargetRpe)
            }
        }
        return CurrentTarget(
            weight = planned?.targetWeight ?: slot.targetWeight,
            reps = planned?.targetReps ?: slot.targetReps,
            rpe = planned?.targetRpe ?: slot.targetRpe
        )
    }

    private fun targetRangeError(action: AiActionRaw): String? {
        action.targetWeightKg
            ?.takeIf { it !in WEIGHT_RANGE }
            ?.let { return "ADJUST_TARGET targetWeightKg $it is outside ${WEIGHT_RANGE.start}..${WEIGHT_RANGE.endInclusive}." }
        action.targetReps
            ?.takeIf { it !in REPS_RANGE }
            ?.let { return "ADJUST_TARGET targetReps $it is outside ${REPS_RANGE.first}..${REPS_RANGE.last}." }
        action.targetRpe
            ?.takeIf { it !in RPE_RANGE }
            ?.let { return "ADJUST_TARGET targetRpe $it is outside ${RPE_RANGE.start}..${RPE_RANGE.endInclusive}." }
        return null
    }

    private fun findExercise(query: String, byDisplayName: Map<String, Exercise>): Exercise? =
        byDisplayName[normalizeName(query)]

    private fun findDay(query: String, days: List<WorkoutDayTemplate>): WorkoutDayTemplate? {
        val norm = normalizeName(query)
        return days.firstOrNull { normalizeName(it.name) == norm }
    }

    /** Et slot med back-offs genererer sine sæt fra strategien; targetSets er derfor ikke AI'ens at skrive. */
    private fun setsAreLocked(slot: ExerciseSlot): Boolean =
        ProgressionEngine.producesBackoffs(
            ProgressionStrategyParser.parseOrNull(slot.progressionStrategyJson)
        )

    private fun normalizeName(str: String): String =
        str.lowercase(Locale.US).replace(NON_ALPHANUMERIC_REGEX, "").trim()
}
