package com.example.mymenuapp.domain

import kotlin.math.roundToInt

/**
 * WorkCapacityCalculator computes training density (work capacity: tonnage per minute)
 * and compares it against previous baseline sessions.
 */
object WorkCapacityCalculator {

    data class DensityResult(
        val densityKgPerMin: Double,
        val previousDensityKgPerMin: Double? = null,
        val deltaKgPerMin: Double? = null,
        val deltaPercent: Int? = null
    )

    /**
     * Calculates training density (tonnage per minute) and comparison to the previous same-day session.
     *
     * @param tonnage Total volume/tonnage in KG for completed sets.
     * @param durationMinutes Total workout duration in minutes.
     * @param previousTonnage Previous session tonnage in KG.
     * @param previousDurationMinutes Previous session duration in minutes.
     * @return DensityResult if duration is at least 1 minute and tonnage > 0, else null.
     */
    fun calculate(
        tonnage: Double,
        durationMinutes: Long,
        previousTonnage: Double? = null,
        previousDurationMinutes: Long? = null
    ): DensityResult? {
        if (durationMinutes < 1L || tonnage <= 0.0) return null

        val density = tonnage / durationMinutes.toDouble()

        val prevDensity = if (previousDurationMinutes != null && previousDurationMinutes >= 1L && previousTonnage != null && previousTonnage > 0.0) {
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
