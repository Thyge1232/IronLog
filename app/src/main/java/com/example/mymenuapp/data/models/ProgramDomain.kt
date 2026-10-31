package com.example.mymenuapp.data.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.mymenuapp.domain.BlockType
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "program_templates")
data class ProgramTemplate(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isActive: Boolean = false,
    val isDraft: Boolean = true,
    val blockType: String = BlockType.ACCUMULATION.name,
    val currentWeek: Int = 1,
    val weekInBlock: Int = 1,
    val progressionScheme: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "auto_sync_targets", defaultValue = "0")
    val autoSyncTargets: Boolean = false,
    // -1 = auto (antag 7-dages uge). Ellers eksplicitte rest-days pr. rotation.
    @ColumnInfo(name = "rest_days_per_rotation", defaultValue = "-1")
    val restDaysPerRotation: Int = -1,
)
@Serializable
@Entity(
    tableName = "workout_day_templates",
    foreignKeys = [
        ForeignKey(
            entity = ProgramTemplate::class,
            parentColumns = ["id"],
            childColumns = ["programId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("programId")]
)
data class WorkoutDayTemplate(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val programId: Long,
    val name: String,
    val orderIndex: Int,
    val isRestDay: Boolean = false
)

@Serializable
@Entity(
    tableName = "exercise_slots",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutDayTemplate::class,
            parentColumns = ["id"],
            childColumns = ["workoutDayId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("workoutDayId"), Index("exerciseId")]
)
data class ExerciseSlot(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val workoutDayId: Long,
    val exerciseId: Long,
    val orderIndex: Int,
    val targetSets: Int = 3,
    val targetReps: Int = 8,
    val targetWeight: Double? = null,
    val targetRpe: Float? = 8.0f,
    val notes: String? = null,
    val progressionStrategyJson: String? = null,
    @ColumnInfo(name = "progression_preset")
    val progressionPreset: String? = null,
    val previousTargetWeight: Double? = null
)
