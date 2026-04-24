package com.example.mymenuapp.data.local

import java.time.LocalDate

data class AnalyticsChunk(
    val periodLabel: String?,
    val periodStartDate: LocalDate,
    val workoutCount: Int,
    val totalSets: Int,
    val totalVolume: Double,
    val totalTonnage: Double,
    val avgRpe: Double?,
    val avgWorkingSet1RM: Double?
)