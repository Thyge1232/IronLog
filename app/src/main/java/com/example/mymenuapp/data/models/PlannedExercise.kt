// File: com/example/mymenuapp/data/models/PlannedExercise.kt

package com.example.mymenuapp.data.models

import androidx.compose.runtime.Immutable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Immutable
@Entity(
    tableName = "planned_exercises",
    indices = [
        Index(value = ["workoutId"]),
        Index(value = ["exerciseId"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = PlannedWorkout::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class PlannedExercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val exerciseId: Long,
    val workoutId: Long,
    val order: Int,
    val targetSets: Int,
    val targetReps: Int,
    val targetWeight: Double? = null,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0") val isDeleted: Boolean = false,
    @ColumnInfo(name = "consecutive_failures", defaultValue = "0")
    val consecutiveFailures: Int = 0,

    @ColumnInfo(name = "progression_preset", defaultValue = "BLOCK_DEFAULT")
    val progressionPreset: String? = null,

    // Progression & periodization
    val progressionStrategyJson: String? = null,
    val targetRpe: Float? = null,

    @Deprecated("Use progressionStrategyJson instead", level = DeprecationLevel.WARNING)
    val backoffPercentage: Float? = null,

    @Deprecated("Use progressionStrategyJson instead", level = DeprecationLevel.WARNING)
    val backoffSetCount: Int? = 2,

    val nextSessionTargetWeight: Double? = null,
    val nextSessionTargetReps: Int? = null,
    val nextSessionTargetRpe: Float? = null,
)