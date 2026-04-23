// data/models/MuscleGroupTarget.kt
package com.example.mymenuapp.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "muscle_group_targets")
data class MuscleGroupTarget(
    @PrimaryKey val muscleGroup: String,
    val weeklyTarget: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

fun getDefaultTarget(muscle: MuscleGroup): Int = when (muscle) {
    MuscleGroup.BACK, MuscleGroup.QUADS -> 16
    MuscleGroup.CHEST, MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES -> 14
    MuscleGroup.SHOULDERS -> 12
    MuscleGroup.BICEPS, MuscleGroup.TRICEPS, MuscleGroup.CALVES -> 8
    MuscleGroup.CORE -> 6
    MuscleGroup.FOREARMS -> 12
}