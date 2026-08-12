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
    indices = [Index(value = ["scheduledDate", "isCompleted"], name = "idx_pw_date_completed")]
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
    /**
     * AC6: what the lifter weighed on the day, in kg. Null means they did not say — which is
     * not the same as zero, and is the common case.
     *
     * Recorded per session rather than per day because the survey is the only moment the app
     * already has their attention. It is the *worst* moment to weigh accurately — after
     * training, variably fed and hydrated — so it is a trend input, not a measurement: relative
     * strength over months, not a number to compare between two Tuesdays.
     */
    val bodyweightKg: Double? = null,
    // Pakke B: immutable snapshot of session context at finish time, so block-PRs and
    // historical reports survive later program advances / deletes. All nullable -> old
    // rows = NULL = "unknown". Written atomically with isCompleted (see migration 32->33).
    val durationMinutes: Long? = null,
    val blockType: String? = null,
    val weekInBlock: Int? = null,
    val sessionStartedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)