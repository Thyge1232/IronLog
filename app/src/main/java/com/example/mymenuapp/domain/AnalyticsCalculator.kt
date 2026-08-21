package com.example.mymenuapp.domain

import com.example.mymenuapp.ui.screens.training.log.ExerciseWithSets

object AnalyticsCalculator {
    // #17: e1RM from a high-rep top set is noise, so both the e1RM-delta report (hero + list)
    // and *block* PR counting are gated on this ceiling — a rep-out is not a record. Only
    // `prsBroken`, which comes from `ExerciseWithSets.isPrInSession` and is decided elsewhere,
    // is ungated. The comment here previously claimed PR counting as a whole was ungated, which
    // was true of one of the two and not the other. The constant lives on OneRMCalculator so the
    // analytics comparisons are held to the same bar — see the note there.
    private const val E1RM_RELIABLE_REP_CEILING = OneRMCalculator.E1RM_RELIABLE_REP_CEILING

    // `checkFatigue` and its `FatigueStatus` were removed 2026-08-14 (PR-06's sibling, PR-01).
    // They compared the session's best e1RM against the ALL-TIME best and called anything more
    // than 7% below it CRITICAL — which is every accumulation session of every lift that is not
    // being tested that day, so the verdict was "critical" as a steady state. Nothing ever read
    // it: the value rode on `ExerciseWithSets.fatigueStatus` through four assignment sites and
    // zero composables. Fatigue on a lift is `FormGapCalculator`'s, which measures recent form
    // against the lifter's own recent baseline rather than against their record.

    // domain/AnalyticsCalculator.kt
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
        /**
         * Minutes the previous session on this program day took. Null when that session predates
         * the column existing (MIGRATION_32_33, no backfill) — "no comparison", not "zero".
         */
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
        val densityDeltaPercent: Int? = null
    )


    data class LiftDelta(val name: String, val deltaKg: Double)

    fun calculateSessionSummary(
        exercises: List<ExerciseWithSets>,
        startTimeMillis: Long,
        blockPRs: Map<Long, Double> = emptyMap(),
        previousSessionTonnage: Double? = null,
        previousSessionDurationMinutes: Long? = null
    ): SessionSummary {
        var firstLoggedAt: Long? = null
        var lastLoggedAt: Long? = null
        var totalTonnage = 0.0
        var compliantSets = 0
        var totalCompletedManualSets = 0
        var totalCompletedSets = 0
        var prCount = 0
        var sumSignedRpeDev = 0.0
        var rpeDeviationSamples = 0
        val liftDeltasAcc = mutableListOf<LiftDelta>()
        var hasComparable = false
        var anyComparableName: String? = null
        var bestPositiveDelta = Double.NEGATIVE_INFINITY
        var bestPositiveName: String? = null
        var worstNegativeDelta = Double.POSITIVE_INFINITY
        var worstNegativeName: String? = null
        var blockPrCount = 0
        val blockLiftDeltasAcc = mutableListOf<LiftDelta>()
        var bestBlockDelta = Double.NEGATIVE_INFINITY
        var bestBlockName: String? = null
        var worstBlockDelta = Double.POSITIVE_INFINITY
        var worstBlockName: String? = null
        var anyBlockComparable = false

        exercises.forEach { item ->
            val completedSets = item.sets.filter { it.isCompleted }
            totalCompletedSets += completedSets.size

            val targetRpe = (item.progressionStrategy as? ProgressionStrategy.RpeAuto)?.targetRpe
                ?: item.exercise.targetRpe
                ?: 8.0f

            // The set-level target rule moved to ProgressionEngine.targetRpeForSet: it was written
            // out here, in AiReportEngine and in the CSV export, and the three had drifted apart.

            var sessionMaxE1RM = 0.0
            var topSetReps = 0

            completedSets.forEach { set ->
                if (set.updatedAt > 0L && (firstLoggedAt == null || set.updatedAt < firstLoggedAt!!)) {
                    firstLoggedAt = set.updatedAt
                }
                if (set.updatedAt > 0L && (lastLoggedAt == null || set.updatedAt > lastLoggedAt!!)) {
                    lastLoggedAt = set.updatedAt
                }
                totalTonnage += set.volume

                totalCompletedManualSets++
                // No `isAutoGenerated` gate. It used to exclude performed back-offs from RPE
                // adherence, which measured the wrong population twice over: the back-offs are
                // the sets most likely to *miss* their target, and `expectedRpe` right below
                // already computes a separate target for them — dead code for exactly the sets
                // it was written for. A lifter who overshot every back-off read 100% compliant.
                //
                // Note this is the same flag B7 removed from the hard-set count, and for the
                // same reason: it does not mean "the app made this up", it means "the app drew
                // this row first". An untouched preview is excluded by isCompleted, which is
                // what was actually wanted. Owner's call, 2026-08-12.
                if (set.rpe != null) {
                    val expectedRpe = ProgressionEngine.targetRpeForSet(
                        strategy = item.progressionStrategy,
                        topSetTargetRpe = targetRpe,
                        setNumber = set.setNumber
                    )
                    val signed = set.rpe - expectedRpe
                    sumSignedRpeDev += signed
                    rpeDeviationSamples++
                    if (kotlin.math.abs(signed) < 0.001f) compliantSets++
                }

                if (set.estimated1RM > sessionMaxE1RM) {
                    sessionMaxE1RM = set.estimated1RM
                    topSetReps = set.reps
                }
            }

            if (item.isPrInSession) prCount++

            val e1RMReliable = topSetReps in 1..E1RM_RELIABLE_REP_CEILING
            if (sessionMaxE1RM > 0.0 && item.historicalBest1RM > 0.0 && e1RMReliable) {
                hasComparable = true
                val delta = sessionMaxE1RM - item.historicalBest1RM
                val name = item.template?.name
                if (anyComparableName == null) anyComparableName = name
                if (delta > 0.0 && delta > bestPositiveDelta) {
                    bestPositiveDelta = delta; bestPositiveName = name
                }
                if (delta < 0.0 && delta < worstNegativeDelta) {
                    worstNegativeDelta = delta; worstNegativeName = name
                }
                liftDeltasAcc.add(LiftDelta(name ?: "Exercise", delta))
            }

            val blockBest = blockPRs[item.exercise.exerciseId]
            if (blockBest != null && blockBest > 0.0 && sessionMaxE1RM > 0.0 && e1RMReliable) {
                anyBlockComparable = true
                val delta = sessionMaxE1RM - blockBest
                val name = item.template?.name ?: "Exercise"
                if (delta > 0.0) blockPrCount++
                if (delta > 0.0 && delta > bestBlockDelta) {
                    bestBlockDelta = delta; bestBlockName = name
                }
                if (delta < 0.0 && delta < worstBlockDelta) {
                    worstBlockDelta = delta; worstBlockName = name
                }
                blockLiftDeltasAcc.add(LiftDelta(name, delta))
            }
        }

        val startAnchor = when {
            startTimeMillis > 0L -> startTimeMillis
            firstLoggedAt != null -> firstLoggedAt
            else -> 0L
        }

        // Ends at the last set logged, not at "now". The summary can be opened long after the
        // final set — or simply left on screen — and anchoring to the clock counted that idle
        // time as training. Falls back to now only when nothing carries a timestamp.
        val endAnchor = lastLoggedAt?.takeIf { it >= startAnchor } ?: System.currentTimeMillis()

        val durationMinutes = if (startAnchor <= 0L) {
            0L
        } else {
            maxOf(1L, (endAnchor - startAnchor) / 60_000)
        }

        // Only sets carrying an RPE belong in a ratio about RPE. The denominator used to be every
        // manual completed set, which put unmeasurable sets in it and left this percentage and
        // avgSignedRpeDeviation below averaging over different populations — the same session
        // could read "33% exact" and "0.0 vs plan" at once.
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
            bestPositiveDelta > 0.0 -> { topLiftName = bestPositiveName; topLiftDelta = bestPositiveDelta }
            worstNegativeDelta < 0.0 -> { topLiftName = worstNegativeName; topLiftDelta = worstNegativeDelta }
            else -> { topLiftName = anyComparableName; topLiftDelta = 0.0 }
        }

        val topBlockLiftName: String?
        val topBlockLiftDelta: Double?
        when {
            !anyBlockComparable -> { topBlockLiftName = null; topBlockLiftDelta = null }
            bestBlockDelta > 0.0 -> { topBlockLiftName = bestBlockName; topBlockLiftDelta = bestBlockDelta }
            worstBlockDelta < 0.0 -> { topBlockLiftName = worstBlockName; topBlockLiftDelta = worstBlockDelta }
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
            densityDeltaPercent = workCapacity?.deltaPercent
        )
    }
}