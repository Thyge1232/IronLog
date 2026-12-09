package com.example.mymenuapp.domain

import com.example.mymenuapp.ui.screens.training.log.ExerciseWithSets

object AnalyticsCalculator {
    /** Ét bånd for "på plan": rapportens RPE-flise og andelen af sæt bruger begge denne grænse. */
    const val RPE_ON_PLAN_BAND = 0.25f

    // #17: e1RM comparisons are gated on OneRMCalculator's reliable range; `prsBroken` comes
    // from ExerciseWithSets.isPrInSession and stays ungated.

    data class SessionSummary(
        val durationMinutes: Long,
        val totalTonnage: Double,
        val rpeCompliancePercent: Int,
        val prsBroken: Int,
        val topLiftName: String?,
        val topLiftDelta: Double?,
        val totalCompletedSets: Int = 0,
        val hasRpeData: Boolean = false,
        val previousSessionTonnage: Double? = null,
        /** Null when the previous session predates the column (MIGRATION_32_33); not "zero". */
        val previousSessionDurationMinutes: Long? = null,
        val durationDeltaMinutes: Long? = null,
        val avgSignedRpeDeviation: Float? = null,
        val liftDeltas: List<LiftDelta> = emptyList(),
        val volumeDeltaKg: Double? = null,       // Pakke B: vs. previous same-day
        val sessionStartedAt: Long? = null,
        val blockPRsBroken: Int = 0,
        val topBlockLiftName: String?,
        val topBlockLiftDelta: Double?,
        val blockLiftDeltas: List<LiftDelta> = emptyList(),
        val densityKgPerMin: Double? = null,
        val previousDensityKgPerMin: Double? = null,
        val densityDeltaKgPerMin: Double? = null,
        val densityDeltaPercent: Int? = null,
        val workingSets: Int? = null,
        val completedExercises: Int = 0,
        val lastBodyweightKg: Double? = null
    )


    data class LiftDelta(
        val name: String,
        val deltaKg: Double,
        val bestWeight: Double? = null,
        val bestReps: Int? = null,
        val bestE1rm: Double? = null
    )

    fun calculateSessionSummary(
        exercises: List<ExerciseWithSets>,
        startTimeMillis: Long,
        nowMillis: Long,
        blockPRs: Map<Long, Double> = emptyMap(),
        previousSessionTonnage: Double? = null,
        previousSessionDurationMinutes: Long? = null
    ): SessionSummary {
        var firstLoggedAt: Long? = null
        var lastLoggedAt: Long? = null
        var totalTonnage = 0.0
        var compliantSets = 0
        var totalCompletedSets = 0
        var prCount = 0
        var sumSignedRpeDev = 0.0
        var rpeDeviationSamples = 0
        val liftDeltasAcc = mutableListOf<LiftDelta>()
        var hasComparable = false
        var anyComparableName: String? = null
        var bestPositiveDelta = Double.NEGATIVE_INFINITY
        var bestPositiveName: String? = null
        var closestNegativeDelta = Double.NEGATIVE_INFINITY
        var closestNegativeName: String? = null
        var blockPrCount = 0
        val blockLiftDeltasAcc = mutableListOf<LiftDelta>()
        var bestBlockDelta = Double.NEGATIVE_INFINITY
        var bestBlockName: String? = null
        var closestBlockDelta = Double.NEGATIVE_INFINITY
        var closestBlockName: String? = null
        var anyBlockComparable = false
        var workingSetsCount = 0
        var completedExercisesCount = 0

        exercises.forEach { item ->
            val completedSets = item.sets.filter { it.isCompleted }
            if (completedSets.isNotEmpty()) completedExercisesCount++
            totalCompletedSets += completedSets.size
            val exMax = completedSets.maxOfOrNull { it.weight } ?: 0.0

            val targetRpe = ProgressionStrategyParser.targetRpe(item.progressionStrategy)
                ?: item.exercise.targetRpe
                ?: 8.0f

            var sessionMaxE1RM = 0.0
            var sessionBestWeight: Double? = null
            var sessionBestReps: Int? = null

            completedSets.forEach { set ->
                if (set.updatedAt > 0L && (firstLoggedAt == null || set.updatedAt < firstLoggedAt!!)) {
                    firstLoggedAt = set.updatedAt
                }
                if (set.updatedAt > 0L && (lastLoggedAt == null || set.updatedAt > lastLoggedAt!!)) {
                    lastLoggedAt = set.updatedAt
                }
                totalTonnage += set.volume

                val isWarmup = HardSetConstants.isWarmup(set.weight, exMax)
                if (!isWarmup) workingSetsCount++

                if (set.rpe != null && !isWarmup) {
                    val expectedRpe = ProgressionEngine.targetRpeForSet(
                        strategy = item.progressionStrategy,
                        topSetTargetRpe = targetRpe,
                        setNumber = set.setNumber
                    )
                    val signed = set.rpe - expectedRpe
                    sumSignedRpeDev += signed
                    rpeDeviationSamples++
                    if (kotlin.math.abs(signed) < RPE_ON_PLAN_BAND) compliantSets++
                }

                if (!isWarmup && OneRMCalculator.isReliableSet(set.weight, set.reps)) {
                    val e1rm = OneRMCalculator.estimate1RM(set.weight, set.reps, set.rpe)
                    if (e1rm > sessionMaxE1RM) {
                        sessionMaxE1RM = e1rm
                        sessionBestWeight = set.weight
                        sessionBestReps = set.reps
                    }
                }
            }

            if (item.isPrInSession) prCount++

            if (sessionMaxE1RM > 0.0 && item.historicalBest1RM > 0.0) {
                hasComparable = true
                val delta = sessionMaxE1RM - item.historicalBest1RM
                val name = item.template?.name
                if (anyComparableName == null) anyComparableName = name
                if (delta >= 0.0 && delta > bestPositiveDelta) {
                    bestPositiveDelta = delta; bestPositiveName = name
                }
                if (delta < 0.0 && delta > closestNegativeDelta) {
                    closestNegativeDelta = delta; closestNegativeName = name
                }
                liftDeltasAcc.add(
                    LiftDelta(
                        name = name ?: "Exercise",
                        deltaKg = delta,
                        bestWeight = sessionBestWeight,
                        bestReps = sessionBestReps,
                        bestE1rm = sessionMaxE1RM
                    )
                )
            }

            val blockBest = blockPRs[item.exercise.exerciseId]
            if (blockBest != null && blockBest > 0.0 && sessionMaxE1RM > 0.0) {
                anyBlockComparable = true
                val delta = sessionMaxE1RM - blockBest
                val name = item.template?.name ?: "Exercise"
                val isBlockPr = PrCalculator.isNewPr(sessionMaxE1RM, blockBest)
                if (isBlockPr) blockPrCount++
                if (delta >= 0.0 && delta > bestBlockDelta) {
                    bestBlockDelta = delta; bestBlockName = name
                }
                if (delta < 0.0 && delta > closestBlockDelta) {
                    closestBlockDelta = delta; closestBlockName = name
                }
                blockLiftDeltasAcc.add(
                    LiftDelta(
                        name = name,
                        deltaKg = delta,
                        bestWeight = sessionBestWeight,
                        bestReps = sessionBestReps,
                        bestE1rm = sessionMaxE1RM
                    )
                )
            }
        }

        val startAnchor = when {
            startTimeMillis > 0L -> startTimeMillis
            firstLoggedAt != null -> firstLoggedAt
            else -> 0L
        }

        // Ends at the last set logged, not at "now". The summary can be opened long after the
        // final set — or simply left on screen — and anchoring to the clock counted that idle
        // time as training. Falls back to the caller's clock only when nothing carries a timestamp.
        val endAnchor = lastLoggedAt?.takeIf { it >= startAnchor } ?: nowMillis

        val durationMinutes = if (startAnchor <= 0L) {
            0L
        } else {
            maxOf(1L, (endAnchor - startAnchor) / 60_000)
        }

        // Only sets carrying an RPE belong in a ratio about RPE; a different denominator made
        // this percentage and avgSignedRpeDeviation describe different populations.
        val compliancePercent =
            if (rpeDeviationSamples > 0) (compliantSets * 100) / rpeDeviationSamples else 0
        val avgSignedRpeDeviation =
            if (rpeDeviationSamples > 0) (sumSignedRpeDev / rpeDeviationSamples).toFloat() else null
        val volumeDeltaKg =
            previousSessionTonnage?.takeIf { it > 0.0 }?.let { totalTonnage - it }
        // Only when this session produced a duration of its own; comparing against a session with
        // no clock would print a delta equal to the whole session.
        val durationDeltaMinutes = previousSessionDurationMinutes
            ?.takeIf { it > 0L && durationMinutes > 0L }
            ?.let { durationMinutes - it }

        val topLiftName: String?
        val topLiftDelta: Double?
        when {
            !hasComparable -> { topLiftName = null; topLiftDelta = null }
            bestPositiveDelta >= 0.0 -> { topLiftName = bestPositiveName; topLiftDelta = bestPositiveDelta }
            closestNegativeDelta < 0.0 -> { topLiftName = closestNegativeName; topLiftDelta = closestNegativeDelta }
            else -> { topLiftName = anyComparableName; topLiftDelta = 0.0 }
        }

        val topBlockLiftName: String?
        val topBlockLiftDelta: Double?
        when {
            !anyBlockComparable -> { topBlockLiftName = null; topBlockLiftDelta = null }
            bestBlockDelta >= 0.0 -> { topBlockLiftName = bestBlockName; topBlockLiftDelta = bestBlockDelta }
            closestBlockDelta < 0.0 -> { topBlockLiftName = closestBlockName; topBlockLiftDelta = closestBlockDelta }
            else -> { topBlockLiftName = blockLiftDeltasAcc.firstOrNull()?.name; topBlockLiftDelta = 0.0 }
        }

        val workCapacity = WorkCapacityCalculator.calculate(
            tonnage = totalTonnage,
            durationMinutes = durationMinutes,
            previousTonnage = previousSessionTonnage,
            previousDurationMinutes = previousSessionDurationMinutes
        )

        return SessionSummary(
            durationMinutes = durationMinutes,
            totalTonnage = totalTonnage,
            rpeCompliancePercent = compliancePercent,
            prsBroken = prCount,
            topLiftName = topLiftName,
            topLiftDelta = topLiftDelta,
            totalCompletedSets = totalCompletedSets,
            hasRpeData = rpeDeviationSamples > 0,
            avgSignedRpeDeviation = avgSignedRpeDeviation,
            liftDeltas = liftDeltasAcc,
            previousSessionTonnage = previousSessionTonnage,
            previousSessionDurationMinutes = previousSessionDurationMinutes,
            durationDeltaMinutes = durationDeltaMinutes,
            volumeDeltaKg = volumeDeltaKg,
            sessionStartedAt = startAnchor.takeIf { it > 0L },
            blockPRsBroken = blockPrCount,
            topBlockLiftName = topBlockLiftName,
            topBlockLiftDelta = topBlockLiftDelta,
            blockLiftDeltas = blockLiftDeltasAcc,
            densityKgPerMin = workCapacity?.densityKgPerMin,
            previousDensityKgPerMin = workCapacity?.previousDensityKgPerMin,
            densityDeltaKgPerMin = workCapacity?.deltaKgPerMin,
            densityDeltaPercent = workCapacity?.deltaPercent,
            workingSets = workingSetsCount,
            completedExercises = completedExercisesCount
        )
    }
}