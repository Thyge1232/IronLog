package com.example.mymenuapp.data.local

data class PeriodSummaryStats(
    val workoutCount: Int,
    val totalSets: Int,
    val totalVolume: Double,
    val avgVolumePerSet: Double?,
    val peak1RM: Double?,
    val avgWorking1RM: Double?,
    val avgRpe: Double?,
    val highIntensitySets: Int
) {
    companion object {
        fun zero() = PeriodSummaryStats(0, 0, 0.0, 0.0, null, null, null, 0)
    }
}