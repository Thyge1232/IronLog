package com.example.mymenuapp.domain

import java.time.LocalDate

/** How closely executed sets landed on the RPE they were programmed at. */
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
                if (kotlin.math.abs(signed) < AnalyticsCalculator.RPE_ON_PLAN_BAND) onTarget++
            }
        }
        // Denominator is the RATED sets: counting unrated sets against the percentage caps a
        // lifter who logs RPE on half their work at 50%, however perfectly they hit target.
        return RpeAdherence(
            percent = if (devSamples > 0) (onTarget * 100) / devSamples else 0,
            onTarget = onTarget,
            rated = devSamples,
            total = samples.size,
            avgDeviation = if (devSamples > 0) (sumDev / devSamples).toFloat() else null
        )
    }
}
