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

    fun calculateNextSessionTarget(
        strategy: ProgressionStrategy.RpeAuto,
        lastTopSet: TopSetData?,
        failureStreak: Int = 0,
        volumeMultiplier: Double = 1.0  // Beholdes i signaturen for backwards compat, bruges ikke
    ): NextSessionTarget {
        val targetWeight = calculateTargetWeight(strategy, lastTopSet, failureStreak)
        return NextSessionTarget(weight = targetWeight, reps = strategy.targetReps, rpe = strategy.targetRpe)
    }

    private fun computeBackoffCount(
        strategy: ProgressionStrategy.RpeAuto,
        @Suppress("UNUSED_PARAMETER") volumeMultiplier: Double,
        maxTotalSets: Int
    ): Int {
        if (maxTotalSets < 2) return 0 // Guard mod coerceIn(1, 0) crash
        return strategy.backoffSetCount.coerceIn(
            if (strategy.backoffSetCount > 0) 1 else 0,
            maxTotalSets - 1
        )
    }

    fun calculatePreviewBackoffs(
        topWeight: Double,
        topRpe: Float,
        strategy: ProgressionStrategy.RpeAuto,
        volumeMultiplier: Double = 1.0,
        maxTotalSets: Int = 20,
        isCustomStrategy: Boolean = false
    ): List<BackoffMetrics> {
        if (topWeight <= 0.0 || strategy.backoffSetCount <= 0 || strategy.backoffPercentage <= 0f)
            return emptyList()

        if (maxTotalSets < 2) return emptyList() // Guard mod custom logic crash
        val safePercentage = strategy.backoffPercentage.coerceIn(0.0f, 1.0f)
        val adjustedCount = if (isCustomStrategy) {
            strategy.backoffSetCount.coerceIn(1, maxTotalSets - 1)
        } else {
            computeBackoffCount(strategy, volumeMultiplier, maxTotalSets)
        }
        val backoffWeight = floorToIncrement(topWeight * safePercentage, strategy.smallestIncrementKg)
        // Floored at the hard-set threshold, not at a literal 7. A back-off is real work and
        // must count towards volume targets; writing the same number in two places meant that
        // raising the threshold would have silently stopped every back-off from counting, with
        // nothing to catch it.
        val backoffRpe = (topRpe - 2.0f).coerceAtLeast(HardSetConstants.RPE_THRESHOLD)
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