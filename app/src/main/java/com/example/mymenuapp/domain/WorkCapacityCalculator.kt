package com.example.mymenuapp.domain

import kotlin.math.roundToInt

/** Computes training density (tonnage per minute) and compares against the prior same-day session. */
object WorkCapacityCalculator {

    data class DensityResult(
        val densityKgPerMin: Double,
        val previousDensityKgPerMin: Double? = null,
        val deltaKgPerMin: Double? = null,
        val deltaPercent: Int? = null
    )

    /** Returns density and deltas when duration >= 1 min and tonnage > 0, else null. */
    fun calculate(
        tonnage: Double,
        durationMinutes: Long,
        previousTonnage: Double? = null,
        previousDurationMinutes: Long? = null
    ): DensityResult? {
        if (!tonnage.isFinite() || durationMinutes < 1L || tonnage <= 0.0) return null

        val density = tonnage / durationMinutes.toDouble()

        val prevDensity = if (previousDurationMinutes != null && previousDurationMinutes >= 1L &&
            previousTonnage != null && previousTonnage.isFinite() && previousTonnage > 0.0
        ) {
            previousTonnage / previousDurationMinutes.toDouble()
        } else null

        val deltaKg = prevDensity?.let { density - it }
        val deltaPct = prevDensity?.let {
            if (it > 0.0) {
                ((density / it - 1.0) * 100.0).roundToInt()
            } else null
        }

        return DensityResult(
            densityKgPerMin = density,
            previousDensityKgPerMin = prevDensity,
            deltaKgPerMin = deltaKg,
            deltaPercent = deltaPct
        )
    }
}
