package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.OneRMCalculator
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatWeight
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import java.util.Locale

/**
 * The pure parts of building a workout page.
 *
 * These four were private methods on `WorkoutSessionViewModel` and none of them touched the
 * ViewModel: no `_state`, no repository, no coroutine. They were untestable purely by address —
 * reaching them meant standing up a ViewModel with nine mocks and a populated page cache, which
 * is precisely the wall AC5 describes.
 *
 * Top-level and `internal` rather than methods on the loader, because the ViewModel calls three
 * of them too (from `toggleSetCompleted`, `finishWorkout` and the optimistic set update). Hanging
 * them off the loader would have made the ViewModel reach through a data-loading dependency to
 * format a string.
 */

/**
 * The line under an exercise's name that says what it is asking for next.
 *
 * A stored next-session target wins over the strategy's plan, because progression has already
 * decided a concrete number and repeating the generic plan beside it would be the same
 * information twice — [nextWeight] of zero does not count as decided.
 */
internal fun buildTargetDisplay(
    nextWeight: Double?,
    nextReps: Int?,
    nextRpe: Float?,
    prescribedWeight: Double? = null,
    strategy: ProgressionStrategy?,
    periodization: ProgramPeriodization?
): String? {
    val isDeload = periodization?.blockType == BlockType.DELOAD
    val prefix = if (isDeload) "Deload " else "→ "   // K8: kolon fjernet → matcher strategy-grenen
    if (nextWeight != null && nextWeight > 0 && nextReps != null && nextRpe != null) {
        return "$prefix${formatWeight(nextWeight)}×$nextReps @${formatRpe(nextRpe)}" // K8: SSOT formatters
    }
    if (strategy is ProgressionStrategy.RpeAuto) {
        val backoffStr = if (strategy.backoffSetCount > 0) String.format(
            Locale.US, " + %d×%.0f%%×%d", strategy.backoffSetCount, strategy.backoffPercentage * 100, strategy.targetReps
        ) else ""
        // With the anchor known, the same weight×reps @rpe triple as the branch above — the two
        // lines describe the same kind of thing and printing it two ways invites reading them as
        // two different numbers. Without it, "reps" has to spell out what the bare figure is.
        val plan = prescribedWeight?.takeIf { it > 0.0 }
            ?.let { "${formatWeight(it)}×${strategy.targetReps} @${formatRpe(strategy.targetRpe)}" }
            ?: "${strategy.targetReps} reps @ ${formatRpe(strategy.targetRpe)}"
        return "${if (isDeload) "Deload " else ""}Plan: $plan$backoffStr"
    }
    return null
}

/**
 * Bends a stored RPE strategy to the week the lifter is actually in.
 *
 * Only [ProgressionPreset.BLOCK_DEFAULT] is bent. `CUSTOM` means the lifter said what they
 * wanted and the block must not overrule it; a named non-default preset is likewise a deliberate
 * choice. That distinction is the reason the preset is stored at all — see CLAUDE.md rule 24,
 * where keying this off "does this slot produce back-offs" was correct only by coincidence.
 */
internal fun adjustStrategyForBlock(
    strategy: ProgressionStrategy.RpeAuto,
    periodization: ProgramPeriodization?,
    preset: ProgressionPreset
): ProgressionStrategy.RpeAuto {
    if (periodization == null || preset == ProgressionPreset.CUSTOM) return strategy
    if (preset != ProgressionPreset.BLOCK_DEFAULT) return strategy
    val config = periodization.weekConfig
    return strategy.copy(
        targetRpe = config.baseRpe,
        backoffSetCount = config.backoffSets,
        backoffPercentage = config.backoffPercent
    )
}

/**
 * The greyed-out back-off rows shown under a top set before any of them is logged.
 *
 * The ids are negative and derived — `-(plannedExerciseId * 1_000_000 + setNumber)` — so the same
 * preview row keeps the same id no matter how many times the page is rebuilt. A random temp id
 * would make Compose treat every recomposition as a new row, and would make the "did this preview
 * already get persisted" check unanswerable. Every caller must go through here for that reason;
 * two id schemes for one row is how a back-off gets written to the database twice.
 */
internal fun buildPreviewSetInputs(
    metrics: List<ProgressionEngine.BackoffMetrics>,
    plannedExerciseId: Long,
    startingSetNumber: Int
): ImmutableList<SetInput> = metrics.mapIndexed { index, m ->
    val setNumber = startingSetNumber + index
    SetInput(
        id = -(kotlin.math.abs(plannedExerciseId) * 1_000_000L + setNumber),
        plannedExerciseId = plannedExerciseId,
        setNumber = setNumber,
        weight = m.weight,
        reps = m.reps,
        rpe = m.rpe,
        isAutoGenerated = true,
        isCompleted = false,
        volume = 0.0,
        estimated1RM = 0.0
    )
}.toImmutableList()

/**
 * What to put on the bar, from the better of "last time" and "best ever".
 *
 * Returns null rather than zero when there is no history: a suggestion of 0 kg is a statement,
 * and an empty field is the honest one for an exercise never performed.
 *
 * Floored to the exercise's increment, never rounded — rounding up suggests a load the lifter
 * cannot make with the plates they own.
 */
internal fun calculateLoadSuggestion(
    planned: PlannedExercise,
    history: List<SetInput>,
    historicalBest1RM: Double,
    parsedStrategy: ProgressionStrategy? = null
): Double? {
    val lastBestSet = history.maxByOrNull { it.estimated1RM }
    val lastE1RM = lastBestSet?.estimated1RM?.takeIf { it > 0.0 } ?: 0.0
    val baselineE1RM = maxOf(lastE1RM, historicalBest1RM)
    if (baselineE1RM <= 0.0) return null
    val targetReps = if (planned.targetReps > 0) planned.targetReps else 8
    val targetRpe = planned.targetRpe ?: 8.0f
    val increment =
        (parsedStrategy as? ProgressionStrategy.RpeAuto)?.smallestIncrementKg ?: 2.5f
    val suggestedRaw = OneRMCalculator.estimateLoad(baselineE1RM, targetReps, targetRpe)
    return ProgressionEngine.floorToIncrement(suggestedRaw, increment)
}
