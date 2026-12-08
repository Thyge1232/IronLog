package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import kotlinx.serialization.json.Json

fun createBlockDefaultJsonForWeek(json: Json, reps: String, blockType: BlockType, weekInBlock: Int, increment: Float = 2.5f): String {
    val config = blockType.weekConfig(weekInBlock)
    val strategy = ProgressionStrategy.RpeAuto(
        targetReps = reps.toIntOrNull() ?: 8,
        targetRpe = config.baseRpe,
        backoffPercentage = config.backoffPercent,
        backoffSetCount = config.backoffSets,
        smallestIncrementKg = increment
    )
    return json.encodeToString(ProgressionStrategy.serializer(), strategy)
}

fun createHitStandardJson(
    json: Json,
    slot: ExerciseSlotDraft,
    targetRpe: Float = slot.rpe.toFloatOrNull() ?: 9.0f
): String {
    val strategy = ProgressionStrategy.RpeAuto(
        targetRpe = targetRpe,
        targetReps = slot.reps.toIntOrNull() ?: 8,
        backoffPercentage = 0.85f,
        backoffSetCount = 2,
        smallestIncrementKg = slot.preferredIncrementKg
    )
    return json.encodeToString(ProgressionStrategy.serializer(), strategy)
}

fun createStraightSetsJson(json: Json, slot: ExerciseSlotDraft): String {
    val strategy = ProgressionStrategy.RpeAuto(
        targetRpe = slot.rpe.toFloatOrNull() ?: 8.0f,
        targetReps = slot.reps.toIntOrNull() ?: 8,
        backoffPercentage = 0.0f,
        backoffSetCount = 0,
        smallestIncrementKg = slot.preferredIncrementKg
    )
    return json.encodeToString(ProgressionStrategy.serializer(), strategy)
}

fun createDoubleProgressionJson(
    json: Json,
    minReps: Int,
    maxReps: Int,
    rpe: Float,
    increment: Float
): String {
    val strategy = ProgressionStrategy.DoubleProgression(
        minReps = minReps,
        maxReps = maxReps,
        targetRpe = rpe,
        smallestIncrementKg = increment
    )
    return json.encodeToString(ProgressionStrategy.serializer(), strategy)
}

/** #97: navnet lover ikke længere ét sæt til failure; strategien er et top-sæt ved RPE 9 med back-offs (R9:UX-020). */
internal fun ProgressionPreset.tagLabel(): String = when (this) {
    ProgressionPreset.BLOCK_DEFAULT -> "Block sync"
    ProgressionPreset.HIT_STANDARD -> "Heavy top set"
    ProgressionPreset.STRAIGHT_SETS -> "Straight sets"
    ProgressionPreset.NONE -> "Manual"
    ProgressionPreset.CUSTOM -> "Custom"
    ProgressionPreset.DOUBLE_PROGRESSION -> "Double progression"
}


/** The picker shows four choices (#94.3, #97); the enum and stored names keep all six. */
internal val PICKER_PRESETS = listOf(
    ProgressionPreset.BLOCK_DEFAULT,
    ProgressionPreset.STRAIGHT_SETS,
    ProgressionPreset.NONE,
    ProgressionPreset.CUSTOM,
)

/** HIT and Double progression are shortcuts inside Custom, not choices of their own (#97). */
internal val CUSTOM_SHORTCUT_PRESETS = listOf(ProgressionPreset.HIT_STANDARD, ProgressionPreset.DOUBLE_PROGRESSION)

/** Which of the four picker rows a stored preset lights up. */
internal fun ProgressionPreset.pickerChoice(): ProgressionPreset =
    if (this in CUSTOM_SHORTCUT_PRESETS) ProgressionPreset.CUSTOM else this
