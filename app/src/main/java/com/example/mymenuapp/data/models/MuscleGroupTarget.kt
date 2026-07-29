package com.example.mymenuapp.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "muscle_group_targets")
data class MuscleGroupTarget(
    @PrimaryKey val muscleGroup: String,
    val weeklyTarget: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

fun getDefaultTarget(muscle: MuscleGroup): Int = when (muscle) {
    MuscleGroup.BACK, MuscleGroup.QUADS -> 14
    MuscleGroup.CHEST, MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES -> 12
    MuscleGroup.SHOULDERS -> 10
    MuscleGroup.BICEPS, MuscleGroup.TRICEPS, MuscleGroup.CALVES, MuscleGroup.CORE -> 8
    MuscleGroup.FOREARMS -> 6
}
