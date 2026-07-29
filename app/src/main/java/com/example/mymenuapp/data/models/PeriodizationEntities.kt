package com.example.mymenuapp.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.mymenuapp.data.backup.LocalDateSerializer
import kotlinx.serialization.Serializable
import java.time.LocalDate
@Serializable
@Entity(tableName = "deload_suggestions")
data class DeloadSuggestion(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @Serializable(with = LocalDateSerializer::class) val dateSuggested: LocalDate,   // ✅
    val status: DeloadStatus,
    val reason: String
)
@Serializable
enum class DeloadStatus {
    PENDING, ACCEPTED, IGNORED
}
@Serializable
@Entity(tableName = "deload_modifiers")
data class DeloadModifier(
    @PrimaryKey val muscleGroup: String,
    val volumeFactor: Float,
    @Serializable(with = LocalDateSerializer::class) val expiresAt: LocalDate        // ✅
)
@Serializable
@Entity(tableName = "rpe_trend", primaryKeys = ["date", "exerciseId"])
data class RpeTrend(
    @Serializable(with = LocalDateSerializer::class) val date: LocalDate,            // ✅
    val exerciseId: Long,
    val avgRpe: Float,
    val volumeLoad: Float
)