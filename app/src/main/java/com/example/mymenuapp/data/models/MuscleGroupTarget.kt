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

/**
 * Weekly hard sets a muscle should average across a full block cycle.
 *
 * These are strength-training numbers, not hypertrophy ones. The 12-20 weekly sets that reviews
 * converge on is a hypertrophy recommendation; this app periodises in Accumulation /
 * Intensification / Peak blocks around heavy top sets and percentage back-offs, where 6-10 hard
 * sets per muscle is the working range and intensity carries the adaptation. The previous values
 * were the hypertrophy figures, which made every honest strength program read as a shortfall.
 *
 * "Average" is load-bearing: BlockType's multipliers scale this number and are pinned to average
 * 1.0 across a cycle, so whatever is written here is what the lifter is actually asked for over
 * time — not a ceiling and not a single week's goal.
 */
fun getDefaultTarget(muscle: MuscleGroup): Int = when (muscle) {
    MuscleGroup.BACK -> 10
    MuscleGroup.CHEST, MuscleGroup.QUADS, MuscleGroup.HAMSTRINGS, MuscleGroup.SHOULDERS -> 8
    MuscleGroup.GLUTES, MuscleGroup.BICEPS, MuscleGroup.TRICEPS -> 6
    MuscleGroup.CALVES, MuscleGroup.CORE -> 5
    MuscleGroup.FOREARMS -> 4
}
