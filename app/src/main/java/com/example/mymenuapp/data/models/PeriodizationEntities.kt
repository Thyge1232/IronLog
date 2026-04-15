// File: com/example/mymenuapp/data/models/PeriodizationEntities.kt
package com.example.mymenuapp.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "deload_suggestions")
data class DeloadSuggestion(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateSuggested: LocalDate,
    val status: DeloadStatus,
    val reason: String
)

enum class DeloadStatus {
    PENDING, ACCEPTED, IGNORED
}

@Entity(tableName = "deload_modifiers")
data class DeloadModifier(
    @PrimaryKey val muscleGroup: String,
    val volumeFactor: Float,
    val expiresAt: LocalDate
)

@Entity(tableName = "rpe_trend", primaryKeys = ["date", "exerciseId"])
data class RpeTrend(
    val date: LocalDate,
    val exerciseId: Long,
    val avgRpe: Float,
    val volumeLoad: Float
)