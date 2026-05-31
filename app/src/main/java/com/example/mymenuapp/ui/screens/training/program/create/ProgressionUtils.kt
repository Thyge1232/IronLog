package com.example.mymenuapp.ui.screens.training.program.create

import android.util.Log
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionStrategy
import kotlinx.serialization.json.Json

enum class ProgressionPreset {
    BLOCK_DEFAULT,
    HIT_STANDARD,
    STRAIGHT_SETS,
    NONE,
    CUSTOM
}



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

fun jsonToPreset(
    jsonParser: Json,
    json: String?,
    blockType: BlockType,
    weekInBlock: Int
): ProgressionPreset {
    if (json.isNullOrEmpty()) return ProgressionPreset.NONE

    val strategy = try {
        jsonParser.decodeFromString<ProgressionStrategy>(json)
    } catch (e: Exception) {
        runCatching {
            jsonParser.decodeFromString<ProgressionStrategy.RpeAuto>(json)
        }.getOrNull() ?: return ProgressionPreset.CUSTOM
    }

    return when (strategy) {
        is ProgressionStrategy.RpeAuto -> classifyRpeAuto(strategy, blockType, weekInBlock)
    }
}

fun createBlockDefaultJsonForWeek(json: Json, reps: String, blockType: BlockType, weekInBlock: Int, increment: Float = 2.5f): String {
    val config = blockType.weekConfig(weekInBlock)
    val strategy = ProgressionStrategy.RpeAuto(
        targetReps = reps.toIntOrNull() ?: 8,
        targetRpe = config.baseRpe,
        backoffPercentage = config.backoffPercent,
        backoffSetCount = config.backoffSets,
        smallestIncrementKg = increment // 🆕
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
        .also { Log.d("IronLog", "createHitStandardJson: $it") }
}

fun createStraightSetsJson(json: Json, slot: ExerciseSlotDraft): String {
    val strategy = ProgressionStrategy.RpeAuto(
        targetRpe = 8.0f,
        targetReps = slot.reps.toIntOrNull() ?: 8,
        backoffPercentage = 0.0f,
        backoffSetCount = 0,
        smallestIncrementKg = slot.preferredIncrementKg
    )
    return json.encodeToString(ProgressionStrategy.serializer(), strategy)
        .also { Log.d("IronLog", "createStraightSetsJson: $it") }
}

