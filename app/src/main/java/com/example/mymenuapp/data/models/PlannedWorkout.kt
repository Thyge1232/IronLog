package com.example.mymenuapp.data.models

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.mymenuapp.data.backup.LocalDateSerializer
import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
@Immutable
@Entity(
    tableName = "planned_workouts",
    indices = [
        Index(value = ["scheduledDate", "isCompleted"], name = "idx_pw_date_completed"),
        Index(value = ["dayId", "isCompleted", "scheduledDate"], name = "idx_pw_day_completed_date"),
        Index(value = ["programId", "isCompleted", "scheduledDate"], name = "idx_pw_program_completed_date")
    ]
)
data class PlannedWorkout(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @Serializable(with = LocalDateSerializer::class) val scheduledDate: LocalDate,
    val programId: Long,
    val dayId: Long,
    val dayType: String?,
    val isCompleted: Boolean = false,
    val sleepQuality: Int? = null,
    val lifeStress: Int? = null,
    val sessionFatigueRating: Float? = null,
    // AC6: Lifter's weight on the day in kg; trend input over months.
    val bodyweightKg: Double? = null,
    // Pakke B: immutable snapshot of session context at finish time (migration 32->33).
    val durationMinutes: Long? = null,
    val blockType: String? = null,
    val weekInBlock: Int? = null,
    val sessionStartedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
