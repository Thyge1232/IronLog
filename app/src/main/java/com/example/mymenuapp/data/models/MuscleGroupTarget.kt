package com.example.mymenuapp.data.models

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.mymenuapp.domain.volume.EffectiveWeeklyTarget
import com.example.mymenuapp.domain.volume.RotationFactor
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

/**
 * What this week actually asks for: the lifter's baseline scaled by the block's multiplier.
 *
 * Lifted out of `WorkoutSessionViewModel` when the settings screen was going to need the same
 * number (AC3/AC4). It now has five callers (AiExportViewModel, AnalyticsViewModel,
 * MuscleTargetEditorSheet, ProgramBuilderViewModel, WorkoutSessionViewModel) — the rule being
 * applied (a missing baseline is not a baseline of zero; a light week still asks for something)
 * is training logic, it has tests, and putting it back inside a 3,600-line ViewModel would take
 * the tests with it. Rule 12's yearly-axis bug is still the warning worth keeping in view:
 * one number computed twice, agreeing until it quietly does not.
 *
 * A null [baseline] means the lifter has never saved a target for this muscle, which is not the
 * same as a target of zero; [getDefaultTarget] answers for them. A null [volumeMultiplier] means
 * no active block, so the baseline stands unscaled.
 *
 * The 2..36 clamp is the editor's own range. It matters most at the bottom: Peak weeks multiply
 * by as little as 0.45, and a muscle with a baseline of 4 would otherwise be asked for 2 sets in
 * one week and 1.8 — displayed as 2 — in another, with the difference invisible.
 *
 * D1: kroppen er DELEGERET til EffectiveWeeklyTarget (domænets ende-til-ende-funktion), med
 * RotationFactor.AUTO som rotationsfaktor. Auto er præcis 1.00f (RotationFactor-AC1), så x*1.00f
 * er IEEE 754-eksakt — delegationen er byte-identisk med den gamle formel (T8-påstanden).
 */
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
