package com.example.mymenuapp.data.local

import java.time.LocalDate

data class AnalyticsChunk(
    val periodLabel: String?,
    val periodStartDate: LocalDate,
    val workoutCount: Int,
    val totalSets: Int,
    val totalVolume: Double,        // sum of persisted SetInput.volume (currently weight * reps)
    // totalTonnage fjernet. Hvis rå tonnage (altid weight*reps) er nødvendig i fremtiden, beregn den direkte fra sets.
    val avgRpe: Double?,
    val avgWorkingSet1RM: Double?
)