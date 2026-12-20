package com.example.ironlog.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.ironlog.domain.volume.EffectiveWeeklyTarget
import com.example.ironlog.domain.volume.RotationFactor
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "muscle_group_targets")
data class MuscleGroupTarget(
    @PrimaryKey val muscleGroup: String,
    val weeklyTarget: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

// Weekly hard sets per muscle averaged over a full block cycle, using strength rather than hypertrophy volumes scaled by BlockType multipliers averaging 1.0.
fun getDefaultTarget(muscle: MuscleGroup): Int = when (muscle) {
    MuscleGroup.BACK -> 10
    MuscleGroup.CHEST, MuscleGroup.QUADS, MuscleGroup.HAMSTRINGS, MuscleGroup.SHOULDERS -> 8
    MuscleGroup.GLUTES, MuscleGroup.BICEPS, MuscleGroup.TRICEPS -> 6
    MuscleGroup.CALVES, MuscleGroup.CORE -> 5
}

// What this week asks for: baseline (default when null) scaled by the block multiplier (1.0 when null), clamped to 2..36 to keep Peak fractional targets visible.
fun computeEffectiveTarget(
    muscle: MuscleGroup,
    baseline: Int?,
    volumeMultiplier: Float?,
    rotationFactor: Float = RotationFactor.AUTO
): Int =
    EffectiveWeeklyTarget.effective(
        rawBaseline = baseline,
        defaultBaseline = getDefaultTarget(muscle),
        volumeMultiplier = volumeMultiplier ?: 1.0f,
        rotationFactor = rotationFactor
    ).target

fun computeEffectiveTarget(
    muscle: MuscleGroup,
    baseline: Int?,
    volumeMultiplier: Float?,
    rotationDays: Int
): Int = computeEffectiveTarget(
    muscle = muscle,
    baseline = baseline,
    volumeMultiplier = volumeMultiplier,
    rotationFactor = RotationFactor.of(rotationDays)
)
