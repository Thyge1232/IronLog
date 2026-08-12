package com.example.mymenuapp.domain

import java.time.LocalDate

/**
 * How closely executed sets landed on the RPE they were programmed at.
 *
 * Moved out of `AiReportEngine`, which had declared itself "SSOT for RPE adherence" while living
 * in `ui/screens/analytics/`. That was true of the arithmetic and false of the definition: both
 * of its callers assembled their own samples, and both assembled them differently from
 * `AnalyticsCalculator`. Sharing a function that takes already-resolved pairs shares nothing that
 * matters — the disagreement was entirely in how the pairs were built.
 */
data class RpeAdherence(
    /** On-target share of the sets that CARRY an RPE — an execution figure. */
    val percent: Int,
    val onTarget: Int,
    /** Sets with an RPE. The denominator behind [percent]. */
    val rated: Int,
    /** All completed sets, rated or not. */
    val total: Int,
    val avgDeviation: Float?
)

/**
 * The same figure over a window and over the equally long window before it.
 *
 * [previous] is null when nothing was logged before the window — "+0 pp" reads as "unchanged"
 * when it means "there is nothing to compare against", which is the mistake
 * `AnalyticsKpiData.hasPreviousBaseline` exists to stop the KPI tiles making.
 */
data class RpeAdherenceTrend(
    val current: RpeAdherence?,
    val previous: RpeAdherence?
) {
    val deltaPercentagePoints: Int?
        get() {
            val now = current?.takeIf { it.rated > 0 } ?: return null
            val before = previous?.takeIf { it.rated > 0 } ?: return null
            return now.percent - before.percent
        }
}

/** One completed set: what it was programmed at, what it actually felt like, and when. */
data class RpeSample(
    val date: LocalDate,
    val actualRpe: Float?,
    val targetRpe: Float
)

object RpeAdherenceCalculator {

    /** samples = (actualRpe, targetRpe) per completed set. null = no sets at all. */
    fun compute(samples: List<Pair<Float?, Float>>): RpeAdherence? {
        if (samples.isEmpty()) return null
        var onTarget = 0
        var sumDev = 0.0
        var devSamples = 0
        samples.forEach { (actual, target) ->
            actual?.let { rpe ->
                val signed = rpe - target
                sumDev += signed
                devSamples++
                if (kotlin.math.abs(signed) < 0.001f) onTarget++
            }
        }
        // Denominator is the RATED sets, not every set. Counting unrated sets against the
        // percentage capped a lifter who logs RPE on half their work at 50% adherence however
        // perfectly they hit target — and the prompt reported that to the model as poor
        // execution rather than as partial logging. Coverage is reported separately.
        return RpeAdherence(
            percent = if (devSamples > 0) (onTarget * 100) / devSamples else 0,
            onTarget = onTarget,
            rated = devSamples,
            total = samples.size,
            avgDeviation = if (devSamples > 0) (sumDev / devSamples).toFloat() else null
        )
    }

    /**
     * Splits one fetch into the two windows the screen compares.
     *
     * One query covering both windows rather than two queries: the boundary then cannot be
     * computed two different ways, which is the failure mode the whole of B7/B8 kept turning up.
     *
     * The previous window is `[currentStart - windowDays, currentStart)` — half-open at the top,
     * so the day the current window begins belongs to exactly one of them.
     */
    fun trend(
        samples: List<RpeSample>,
        currentStart: LocalDate,
        today: LocalDate
    ): RpeAdherenceTrend {
        val windowDays = java.time.temporal.ChronoUnit.DAYS.between(currentStart, today)
            .coerceAtLeast(0L)
        val previousStart = currentStart.minusDays(windowDays + 1)

        val current = mutableListOf<Pair<Float?, Float>>()
        val previous = mutableListOf<Pair<Float?, Float>>()
        samples.forEach { sample ->
            when {
                sample.date >= currentStart && sample.date <= today ->
                    current += sample.actualRpe to sample.targetRpe
                sample.date >= previousStart && sample.date < currentStart ->
                    previous += sample.actualRpe to sample.targetRpe
            }
        }
        return RpeAdherenceTrend(compute(current), compute(previous))
    }
}
