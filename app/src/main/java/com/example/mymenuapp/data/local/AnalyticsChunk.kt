// app/src/main/java/com/example/mymenuapp/data/local/AnalyticsChunk.kt
package com.example.mymenuapp.data.local

import androidx.room.Ignore
import java.time.LocalDate

data class AnalyticsChunk(
    val periodStartDate: LocalDate,
    val workoutCount: Int,
    val totalSets: Int,
    val totalVolume: Double,
    val avgRpe: Double?,
    val avgWorkingSet1RM: Double?
) {
    // Not returned by any @Query — set programmatically after construction.
    // @Ignore on a non-constructor field tells Room to skip it during POJO mapping.
    @Ignore
    var periodLabel: String? = null
}