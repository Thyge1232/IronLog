package com.example.mymenuapp.data.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "program_templates")
data class ProgramTemplate(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val isDraft: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val isActive: Boolean = false,
    val currentWeek: Int = 1,  // NY: Trænings-uge, IKKE kalender-uge

    // NYE FELTER (nullable, så eksisterende rækker forbliver upåvirkede)
    val blockType: String? = null,          // "Accumulation", "Intensification", "Peak", "Deload"
    val mesoName: String? = null,           // "Meso 1 – Hypertrophy"
    val progressionScheme: String? = null   // "Linear", "Double Progression", "RPE-based"
)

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
    indices = [Index("workoutDayId")]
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
    @ColumnInfo(name = "progression_preset")   // ← tilføj dette
    val progressionPreset: String? = null

)