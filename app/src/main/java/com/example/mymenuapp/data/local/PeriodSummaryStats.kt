package com.example.mymenuapp.data.local

/**
 * The three period figures anything actually reads.
 *
 * It used to carry eight. `avgVolumePerSet`, `avgWorking1RM`, `totalSets` and `avgRpe` were
 * selected by both period-summary queries on every comparison and read by nobody, and `peak1RM`
 * became dead when peaks moved to AnalyticsRepository.peak1RMInRange — which recomputes e1RM from
 * raw sets rather than reading the stored column this aggregate was built on.
 */
data class PeriodSummaryStats(
    val workoutCount: Int,
    val totalVolume: Double,
    val highIntensitySets: Int
) {
    companion object {
        fun zero() = PeriodSummaryStats(0, 0.0, 0)
    }
}
