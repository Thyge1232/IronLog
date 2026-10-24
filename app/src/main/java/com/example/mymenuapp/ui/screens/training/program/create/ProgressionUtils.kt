package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import kotlinx.serialization.json.Json

private const val RPE_TOLERANCE = 0.01f

private fun classifyRpeAuto(
    strategy: ProgressionStrategy.RpeAuto,
    blockType: BlockType,
    weekInBlock: Int
): ProgressionPreset {
    val config = blockType.weekConfig(weekInBlock)
    val isBlockDefault = kotlin.math.abs(strategy.targetRpe - config.baseRpe) < RPE_TOLERANCE &&
            kotlin.math.abs(strategy.backoffPercentage - config.backoffPercent) < RPE_TOLERANCE &&
            strategy.backoffSetCount == config.backoffSets

    return when {
        isBlockDefault -> ProgressionPreset.BLOCK_DEFAULT

        kotlin.math.abs(strategy.targetRpe - 9.0f) < RPE_TOLERANCE &&
                kotlin.math.abs(strategy.backoffPercentage - 0.85f) < RPE_TOLERANCE &&
                strategy.backoffSetCount == 2 -> ProgressionPreset.HIT_STANDARD

        strategy.backoffSetCount == 0 -> ProgressionPreset.STRAIGHT_SETS

        else -> ProgressionPreset.CUSTOM
    }
}

// Stored column first; inference only when it is absent. The column survives block changes,
// the JSON does not (rule 24).
fun resolveProgressionPreset(
    jsonParser: Json,
    storedPreset: String?,
    strategyJson: String?,
    blockType: BlockType,
    weekInBlock: Int
): ProgressionPreset =
    storedPreset?.takeIf { it.isNotBlank() }
        ?.let { stored -> runCatching { ProgressionPreset.valueOf(stored) }.getOrNull() }
        ?: jsonToPreset(jsonParser, strategyJson, blockType, weekInBlock)

fun jsonToPreset(
    jsonParser: Json,
    json: String?,
    blockType: BlockType,
    weekInBlock: Int
): ProgressionPreset {
    if (json.isNullOrEmpty()) return ProgressionPreset.HIT_STANDARD
    val strategy = try {
        jsonParser.decodeFromString<ProgressionStrategy>(json)
    } catch (e: Exception) {
        runCatching {
            jsonParser.decodeFromString<ProgressionStrategy.RpeAuto>(json)
        }.getOrNull() ?: return ProgressionPreset.CUSTOM
    }
    return when (strategy) {
        is ProgressionStrategy.RpeAuto -> classifyRpeAuto(strategy, blockType, weekInBlock)
        is ProgressionStrategy.DoubleProgression -> ProgressionPreset.DOUBLE_PROGRESSION
    }
}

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

fun createHitStandardJson(json: Json, slot: ExerciseSlotDraft): String {
    val strategy = ProgressionStrategy.RpeAuto(
        targetRpe = 9.0f,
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

internal fun ProgressionPreset.tagLabel(): String = when (this) {
    ProgressionPreset.BLOCK_DEFAULT -> "Block default"
    ProgressionPreset.HIT_STANDARD -> "HIT"
    ProgressionPreset.STRAIGHT_SETS -> "Straight sets"
    ProgressionPreset.NONE -> "Manual"
    ProgressionPreset.CUSTOM -> "Custom"
    ProgressionPreset.DOUBLE_PROGRESSION -> "Double progression"
}

