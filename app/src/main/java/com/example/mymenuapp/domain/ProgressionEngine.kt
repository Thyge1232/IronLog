package com.example.mymenuapp.domain

import kotlin.math.floor

data class TopSetData(
    val weight: Double,
    val reps: Int,
    val rpe: Float
)

data class NextSessionTarget(
    val weight: Double,
    val reps: Int,
    val rpe: Float,
)

data class BackoffSet(
    val weight: Double,
    val reps: Int,
    val rpe: Float
)

object ProgressionEngine {

    data class BackoffMetrics(val weight: Double, val reps: Int, val rpe: Float)

    /**
     * Whether this strategy makes a session generate back-off sets at all.
     *
     * Both halves of the condition matter: a percentage of zero produces a back-off at zero weight,
     * and a count of zero produces none. The program builder's block configs use both — the
     * Intensification block drops from one back-off in week 2 to none in week 3 by zeroing both.
     */
    fun producesBackoffs(strategy: ProgressionStrategy?): Boolean =
        strategy is ProgressionStrategy.RpeAuto &&
                strategy.backoffPercentage > 0f &&
                strategy.backoffSetCount > 0

    /**
     * Total hard sets a slot produces — the figure volume is counted in.
     *
     * A back-off slot does not use [targetSets]: LoggingRepository generates exactly one top set
     * and appends the back-offs from the strategy.
     */
    fun generatedSetCount(strategy: ProgressionStrategy?, targetSets: Int): Int =
        if (producesBackoffs(strategy)) {
            1 + (strategy as ProgressionStrategy.RpeAuto).backoffSetCount
        } else {
            targetSets
        }

    /**
     * Sets performed at the slot's stated weight, reps and RPE — the figure the builder's Sets
     * column means, which is NOT [generatedSetCount].
     *
     * The row is a top-set specification: its Kg, Reps and RPE cells describe one prescription.
     * A back-off runs at a percentage of that weight and a lower RPE, so it is not covered by
     * those numbers. Putting the total in the Sets cell would make the whole row read as
     * "2 × 3 × 137.5 @ 8.5" when only the first set is anything like that. The back-offs are
     * carried by the strategy label instead, and volume counts them via [generatedSetCount].
     */
    fun topSetCount(strategy: ProgressionStrategy?, targetSets: Int): Int =
        if (producesBackoffs(strategy)) 1 else targetSets

    /**
     * Applies the block's volume multiplier to a slot the block does not otherwise control.
     *
     * A back-off slot already follows the block through WeekConfig.backoffSets, so only slots
     * without back-offs are scaled here — scaling both would move the same sets twice.
     *
     * Without this the multiplier moved the target and nothing else: the program delivered the
     * same work every week while the goal swung from 1.50x to 0.40x. Accumulation merely read as
     * a shortfall, but Peak read as a large overshoot, which is worse — a taper whose volume does
     * not come down is not a taper, and the lifter reaches the test carrying the fatigue it was
     * supposed to shed.
     *
     * The floor of one set is deliberate: reducing an exercise is the block's business, removing
     * one the lifter chose to program is not.
     */
    fun scaleAccessorySets(programmedSets: Int, volumeMultiplier: Float): Int {
        if (programmedSets <= 0) return 0
        return Math.round(programmedSets * volumeMultiplier).coerceAtLeast(1)
    }

    /**
     * Whether the block already governs this slot's volume through its back-off count, and the
     * multiplier must therefore keep its hands off.
     *
     * Read from the preset, not from whether back-offs exist right now. Intensification week 3,
     * every Peak week and Deload all set backoffSets to zero, so the live back-off count cannot
     * tell a deadlift from a lateral raise in precisely the four weeks where the difference
     * decides whether the taper happens. The preset survives those weeks: updatePeriodization
     * rewrites the strategy JSON and the RPE, never the preset.
     *
     * A slot saved before the preset column existed has none, so the old inference stands in.
     */
    /**
     * The RPE a back-off is programmed at, given the top set's.
     *
     * Floored at the hard-set threshold, not at a literal 7: a back-off is real work and must
     * count towards volume targets. Exposed because the session summary has to know what a
     * back-off was *supposed* to feel like — measuring it against the top set's target instead
     * reported the lifter as under plan for following the plan.
     */
    fun backoffRpe(topRpe: Float): Float =
        (topRpe - 2.0f).coerceAtLeast(HardSetConstants.RPE_THRESHOLD)

    fun isMainLift(preset: ProgressionPreset?, strategy: ProgressionStrategy?): Boolean =
        when (preset) {
            null -> producesBackoffs(strategy)
            ProgressionPreset.STRAIGHT_SETS, ProgressionPreset.NONE -> false
            else -> true
        }

    fun calculateNextSessionTarget(
        strategy: ProgressionStrategy.RpeAuto,
        lastTopSet: TopSetData?,
        failureStreak: Int = 0
    ): NextSessionTarget {
        val targetWeight = calculateTargetWeight(strategy, lastTopSet, failureStreak)
        return NextSessionTarget(weight = targetWeight, reps = strategy.targetReps, rpe = strategy.targetRpe)
    }

    fun calculatePreviewBackoffs(
        topWeight: Double,
        topRpe: Float,
        strategy: ProgressionStrategy.RpeAuto,
        maxTotalSets: Int = 20
    ): List<BackoffMetrics> {
        if (topWeight <= 0.0 || strategy.backoffSetCount <= 0 || strategy.backoffPercentage <= 0f)
            return emptyList()

        if (maxTotalSets < 2) return emptyList() // Guard mod coerceIn(1, 0) crash
        val safePercentage = strategy.backoffPercentage.coerceIn(0.0f, 1.0f)
        // There used to be a separate branch here for custom strategies, and a computeBackoffCount
        // helper for the rest. They could only ever differ at backoffSetCount == 0, which the
        // early return above has already excluded — so four call sites were passing an
        // isCustomStrategy flag that decided nothing, alongside a volumeMultiplier the helper
        // suppressed as unused.
        val adjustedCount = strategy.backoffSetCount.coerceIn(1, maxTotalSets - 1)
        val backoffWeight = floorToIncrement(topWeight * safePercentage, strategy.smallestIncrementKg)
        // Floored at the hard-set threshold, not at a literal 7. A back-off is real work and
        // must count towards volume targets; writing the same number in two places meant that
        // raising the threshold would have silently stopped every back-off from counting, with
        // nothing to catch it.
        val backoffRpe = backoffRpe(topRpe)
        return (0 until adjustedCount).map {
            BackoffMetrics(weight = backoffWeight, reps = strategy.targetReps, rpe = backoffRpe)
        }
    }

    private fun calculateTargetWeight(
        strategy: ProgressionStrategy.RpeAuto,
        lastTopSet: TopSetData?,
        failureStreak: Int
    ): Double {
        if (lastTopSet == null) return 0.0
        val (weight, reps, rpe) = lastTopSet

        val underTargetReps = reps < strategy.targetReps
        val overTargetEffort = rpe > strategy.targetRpe + 0.25f
        val hitTargetRpeOrLower = rpe <= strategy.targetRpe
        val hitTargetReps = reps >= strategy.targetReps

        val rawWeight = when {
            underTargetReps && overTargetEffort -> {
                if (failureStreak >= 1) {
                    weight - strategy.smallestIncrementKg.toDouble()
                } else {
                    weight
                }
            }

            hitTargetReps && hitTargetRpeOrLower -> {
                weight + strategy.smallestIncrementKg.toDouble()
            }


            hitTargetReps && overTargetEffort -> {
                weight
            }

            else -> weight
        }

        return floorToIncrement(
            rawWeight.coerceAtLeast(strategy.smallestIncrementKg.toDouble()),
            strategy.smallestIncrementKg
        )
    }


    fun floorToIncrement(value: Double, increment: Float): Double {
        if (increment <= 0f) return value
        val inc = increment.toDouble()
        return floor((value + 1e-9) / inc) * inc
    }
}