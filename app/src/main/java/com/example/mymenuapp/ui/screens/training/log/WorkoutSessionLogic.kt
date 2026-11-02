package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.models.computeEffectiveTarget as computeMuscleGroupTarget
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.domain.LoggedSetData
import com.example.mymenuapp.domain.OneRMCalculator
import com.example.mymenuapp.domain.PrCalculator
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.SetMetricsCalculator
import kotlinx.collections.immutable.toImmutableList

/** Wrapper over `computeEffectiveTarget` in `data/models/MuscleGroupTarget.kt` for a `ProgramPeriodization`. */
internal fun computeEffectiveTarget(
    muscle: MuscleGroup,
    periodization: ProgramPeriodization?,
    baselineFromDb: Int?,
    rotationDays: Int = 7
): Int = computeMuscleGroupTarget(
    muscle = muscle,
    baseline = baselineFromDb,
    volumeMultiplier = periodization?.weekConfig?.volumeMultiplier,
    rotationDays = rotationDays
)

/** Session best e1RM over the working sets: below 40 % of the day's heaviest counts as a warm-up. */
internal fun sessionBestE1Rm(sets: List<SetInput>): Double {
    val completed = sets.filter { it.isCompleted }
    val sessionMaxKg = completed.maxOfOrNull { it.weight } ?: 0.0
    return completed
        .filter {
            !HardSetConstants.isWarmup(it.weight, sessionMaxKg) &&
                OneRMCalculator.isReliableSet(it.weight, it.reps)
        }
        .maxOfOrNull { OneRMCalculator.estimate1RM(it.weight, it.reps, it.rpe) } ?: 0.0
}

/** LX1: first set still to be logged, as a non-revealing target. Unlike [findNextTarget] it does not
 *  skip earlier sets; auto-generated back-off sets count. */
internal fun firstIncompleteTargetOf(page: WorkoutPageState): FocusTarget? {
    for (exercise in page.exercises) {
        val set = exercise.sets.firstOrNull { !it.isCompleted } ?: continue
        return FocusTarget(exercise.exercise.id, set.setNumber, reveal = false)
    }
    return null
}

/** LX10: does this target still name a set on [page] that has not been logged? */
internal fun FocusTarget.stillOpenOn(page: WorkoutPageState): Boolean =
    page.exercises
        .firstOrNull { it.exercise.id == exerciseId }
        ?.sets
        ?.any { it.setNumber == setNumber && !it.isCompleted } == true

/** Muscles the day has planned or logged sets for; a seeded baseline alone is a target, not work. */
internal fun musclesWithDayVolume(page: WorkoutPageState): Set<MuscleGroup> =
    page.exercises
        .filter { ex -> ex.sets.isNotEmpty() }
        .flatMap { ex -> ex.template?.primaryMuscles?.ifEmpty { listOf(MuscleGroup.CORE) }.orEmpty() }
        .toSet()

internal fun findNextTarget(
    page: WorkoutPageState, currentExId: Long, currentSetId: Long
): FocusTarget? {
    val exercises = page.exercises
    val exIndex = exercises.indexOfFirst { it.exercise.id == currentExId }
    if (exIndex == -1) return null
    val currentEx = exercises[exIndex]
    val currentSetIndex = currentEx.sets.indexOfFirst { it.id == currentSetId }
    if (currentSetIndex != -1) {
        for (i in currentSetIndex + 1 until currentEx.sets.size) {
            if (!currentEx.sets[i].isCompleted) return FocusTarget(
                currentExId, currentEx.sets[i].setNumber
            )
        }
    }
    for (i in exIndex + 1 until exercises.size) {
        val nextEx = exercises[i]
        val firstIncomplete = nextEx.sets.firstOrNull { !it.isCompleted }
        if (firstIncomplete != null) return FocusTarget(
            nextEx.exercise.id, firstIncomplete.setNumber
        )
    }
    return null
}

/** @param now stamped onto the set's `updatedAt`, mirroring `WorkoutDao.updateCompleted`; the session
 *    summary reads the object. Injected to keep this pure. */
internal fun computeToggleMutationFor(
    page: WorkoutPageState,
    setId: Long,
    isCompleted: Boolean,
    activeFocusTarget: FocusTarget?,
    now: Long = System.currentTimeMillis(),
    findNextTarget: (WorkoutPageState, Long, Long) -> FocusTarget?
): ToggleMutation {
    val exIndex = page.exercises.indexOfFirst { ex -> ex.sets.any { it.id == setId } }
    if (exIndex == -1) return ToggleMutation(
        page.exercises,
        page.totalVolume,
        activeFocusTarget,
        false,
        emptyList(),
        emptyList(),
        false,
        false
    )
    val exercise = page.exercises[exIndex]
    val set = exercise.sets.first { it.id == setId }
    val isTopSet = set.setNumber == 1
    // The row shows suggestedWeight as a placeholder while set.weight is 0.0; log that number.
    val loggedWeight = set.weight.takeIf { it > 0.0 } ?: exercise.suggestedWeight ?: 0.0
    // 0 kg is a real load for bodyweight and for a custom lift with no equipment set; on any other
    // equipment it is an unfilled row, not a logged set.
    val equipment = exercise.template?.equipment
    if (isCompleted && loggedWeight <= 0.0 && equipment != null && equipment != EquipmentType.BODYWEIGHT) {
        return ToggleMutation(
            page.exercises, page.totalVolume, activeFocusTarget,
            false, emptyList(), emptyList(), false, false, rejectedZeroWeight = true
        )
    }
    val hasCompletedAuto = exercise.sets.any { it.isAutoGenerated && it.isCompleted }
    val isFirstComplete =
        isCompleted && page.exercises.flatMap { it.sets }.none { it.isCompleted }
    val backoffsToPersist = mutableListOf<SetInput>()
    val backoffsToRemove = mutableListOf<Long>()
    var didUndoSet1 = false
    val newExercises = page.exercises.toMutableList()

    fun refreshMeta(ex: ExerciseWithSets): ExerciseWithSets {
        // Same validity rule as the stored record, or a 15-rep e1RM would claim a PR (#78).
        val sessionBest = sessionBestE1Rm(ex.sets)
        return ex.copy(
            isPrInSession = PrCalculator.isNewPr(sessionBest, ex.historicalBest1RM)
        )
    }

    if (isCompleted) {
        if (isTopSet) {
            val strategy = exercise.progressionStrategy as? ProgressionStrategy.RpeAuto
            if (strategy != null && strategy.backoffSetCount > 0) {
                // A performed back-off is logged work; only previews may be replaced.
                val staleAuto = exercise.sets.filter { it.isAutoGenerated && !it.isCompleted }
                backoffsToRemove.addAll(staleAuto.map { it.id })
                if (!hasCompletedAuto) {
                    val allMetrics = ProgressionEngine.calculatePreviewBackoffs(
                        loggedWeight,
                        strategy.targetRpe,
                        strategy,
                    )
                    val manualFollowUps = exercise.sets.count { !it.isAutoGenerated && it.setNumber > 1 }
                    val metrics = allMetrics.drop(manualFollowUps)
                    val maxManualSet =
                        exercise.sets.filter { !it.isAutoGenerated }.maxOfOrNull { it.setNumber }
                            ?: 1

                    backoffsToPersist.addAll(
                        buildPreviewSetInputs(
                            metrics, exercise.exercise.id, maxManualSet + 1
                        )
                    )
                }
            }
        }

        val toggledSets = exercise.sets.map { s ->
            if (s.id == setId) {
                val metrics = SetMetricsCalculator.calculate(loggedWeight, s.reps, s.rpe)
                s.copy(
                    isCompleted = true,
                    weight = loggedWeight,
                    volume = metrics.volume,
                    estimated1RM = metrics.estimated1RM,
                    // Same value the DB row gets. Without it the summary's end anchor is the
                    // timestamp from the last PAGE LOAD, not from the last set logged.
                    updatedAt = now
                )
            } else s
        }

        val finalSets =
            if (isTopSet) {
                (toggledSets.filter { !it.isAutoGenerated || it.isCompleted } + backoffsToPersist)
                    .toImmutableList()
            } else toggledSets.toImmutableList()
        newExercises[exIndex] = refreshMeta(exercise.copy(sets = finalSets))
        val updatedPage = page.copy(exercises = newExercises.toImmutableList())
        val focusTarget = findNextTarget(updatedPage, exercise.exercise.id, setId)
        val newVolume =
            newExercises.sumOf { ex -> ex.sets.filter { it.isCompleted }.sumOf { it.volume } }
        // Auto-generated back-offs are planned sets too: closing the session before they are
        // logged (survey mid-exercise) is the bug this rule pins.
        val sessionSets = newExercises.flatMap { it.sets }
        val allDone = sessionSets.isNotEmpty() && sessionSets.all { it.isCompleted }
        return ToggleMutation(
            newExercises.toImmutableList(),
            newVolume,
            focusTarget,
            isFirstComplete,
            backoffsToPersist,
            backoffsToRemove,
            false,
            allDone
        )
    } else {
        if (isTopSet) {
            // Undo drops the previews it created; a back-off already performed is logged work.
            val oldAuto = exercise.sets.filter { it.isAutoGenerated && !it.isCompleted }
            backoffsToRemove.addAll(oldAuto.map { it.id })

            val cleanedSets = exercise.sets
                .filter { !it.isAutoGenerated || it.isCompleted }
                .map { s -> if (s.id == setId) s.copy(isCompleted = false, updatedAt = now) else s }

            newExercises[exIndex] =
                refreshMeta(exercise.copy(sets = cleanedSets.toImmutableList()))
            didUndoSet1 = true
        } else {
            val updatedSets =
                exercise.sets.map { s ->
                    if (s.id == setId) s.copy(isCompleted = false, updatedAt = now) else s
                }.toImmutableList()
            newExercises[exIndex] = refreshMeta(exercise.copy(sets = updatedSets))
        }
        val newVolume =
            newExercises.sumOf { ex -> ex.sets.filter { it.isCompleted }.sumOf { it.volume } }
        return ToggleMutation(
            newExercises.toImmutableList(),
            newVolume,
            null,
            false,
            emptyList(),
            backoffsToRemove,
            didUndoSet1,
            false
        )
    }
}

/** True when every planned set, back-offs included, is logged. The bar offers "Finish workout" on it;
 *  nothing finishes the session by itself (#92a). */
internal val WorkoutPageState.allSetsLogged: Boolean
    get() = exercises.flatMap { it.sets }.let { sets -> sets.isNotEmpty() && sets.all { it.isCompleted } }

/** The engine only raises weight when every working set is at the top of the range with an RPE at or
 *  under target. A top-of-range set with no RPE is what held the number, so the card must say so. */
internal fun isDoubleProgressionRpeMissing(
    strategy: ProgressionStrategy.DoubleProgression,
    sets: List<LoggedSetData>
): Boolean {
    val working = sets.filter { it.isCompleted && !it.isAutoGenerated }
    return working.isNotEmpty() && working.all { it.reps >= strategy.maxReps } &&
        working.any { it.rpe == null }
}
