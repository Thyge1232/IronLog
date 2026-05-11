package com.example.mymenuapp.ui.screens.training.program.create

import android.util.Log
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionStrategy
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class ProgressionPreset {
    HIT_STANDARD, STRAIGHT_SETS, NONE, CUSTOM, BLOCK_DEFAULT
}



private const val RPE_TOLERANCE = 0.01f

private fun classifyRpeAuto(strategy: ProgressionStrategy.RpeAuto): ProgressionPreset {
    return when {
        kotlin.math.abs(strategy.targetRpe - 9.0f) < RPE_TOLERANCE &&
                strategy.backoffPercentage == 0.85f &&
                strategy.backoffSetCount == 2 -> ProgressionPreset.HIT_STANDARD
        strategy.backoffSetCount == 0 -> ProgressionPreset.STRAIGHT_SETS
        else -> ProgressionPreset.CUSTOM
    }
}

fun createBlockDefaultJson(json: Json, repsString: String, blockType: BlockType): String {
    val strategy = ProgressionStrategy.RpeAuto(
        targetRpe = blockType.baseRpe,
        targetReps = repsString.toIntOrNull() ?: 8,
        backoffPercentage = blockType.backoffPercent,
        backoffSetCount = blockType.backoffSets,
        smallestIncrementKg = 2.5f
    )
    return json.encodeToString<ProgressionStrategy>(strategy)
}

fun jsonToPreset(jsonParser: Json, json: String?): ProgressionPreset {
    if (json.isNullOrEmpty()) return ProgressionPreset.NONE

    val strategy = try {
        jsonParser.decodeFromString<ProgressionStrategy>(json)
    } catch (e: Exception) {
        runCatching {
            jsonParser.decodeFromString<ProgressionStrategy.RpeAuto>(json)
        }.getOrNull() ?: return ProgressionPreset.CUSTOM
    }

    return when (strategy) {
        is ProgressionStrategy.RpeAuto -> classifyRpeAuto(strategy)
    }
}

fun createHitStandardJson(json: Json, slot: ExerciseSlotDraft): String {
    val strategy = ProgressionStrategy.RpeAuto(
        targetRpe = 9.0f,
        targetReps = slot.reps.toIntOrNull() ?: 8,
        backoffPercentage = 0.85f,
        backoffSetCount = 2,
        smallestIncrementKg = 2.5f
    )
    return json.encodeToString<ProgressionStrategy>(strategy).also {
        Log.d("IronLog", "createHitStandardJson: $it")
    }
}

fun createStraightSetsJson(json: Json, slot: ExerciseSlotDraft): String {
    val strategy = ProgressionStrategy.RpeAuto(
        targetRpe = 8.0f,
        targetReps = slot.reps.toIntOrNull() ?: 8,
        backoffPercentage = 0.0f,
        backoffSetCount = 0,
        smallestIncrementKg = 2.5f
    )
    return json.encodeToString<ProgressionStrategy>(strategy).also {
        Log.d("IronLog", "createStraightSetsJson: $it")
    }
}

fun buildSummaryText(strategy: ProgressionStrategy.RpeAuto): String {
    return if (strategy.backoffSetCount == 0 || strategy.backoffPercentage <= 0f) {
        "⚡ RPE ${strategy.targetRpe} · Straight Sets"
    } else {
        val backoffPercent = ((1 - strategy.backoffPercentage) * 100).toInt()
        "⚡ RPE ${strategy.targetRpe} · ${strategy.backoffSetCount}×${strategy.targetReps} @ -$backoffPercent%"
    }
}