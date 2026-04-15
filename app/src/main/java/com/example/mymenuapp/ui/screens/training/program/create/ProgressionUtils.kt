// File: com/example/mymenuapp/ui/screens/training/program/create/ProgressionUtils.kt
package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.domain.ProgressionStrategy
import kotlinx.serialization.json.Json

enum class ProgressionPreset {
    INHERIT, HIT_STANDARD, STRAIGHT_SETS, NONE, CUSTOM
}

fun jsonToPreset(json: String?): ProgressionPreset {
    if (json.isNullOrEmpty()) return ProgressionPreset.NONE
    val strategy = try {
        Json.decodeFromString(ProgressionStrategy.RpeAuto.serializer(), json)
    } catch (e: Exception) {
        return ProgressionPreset.CUSTOM
    }
    return when {
        strategy.targetRpe == 9.0f && strategy.backoffPercentage == 0.85f && strategy.backoffSetCount == 2 ->
            ProgressionPreset.HIT_STANDARD
        strategy.backoffSetCount == 0 ->
            ProgressionPreset.STRAIGHT_SETS
        else -> ProgressionPreset.CUSTOM
    }
}

fun createHitStandardJson(slot: ExerciseSlotDraft): String {
    val strategy = ProgressionStrategy.RpeAuto(
        targetRpe = 9.0f,
        targetReps = slot.reps.toIntOrNull() ?: 8,
        backoffPercentage = 0.85f,
        backoffSetCount = 2,
        smallestIncrementKg = 2.5f
    )
    return Json.encodeToString(ProgressionStrategy.RpeAuto.serializer(), strategy)
}

fun createStraightSetsJson(slot: ExerciseSlotDraft): String {
    val strategy = ProgressionStrategy.RpeAuto(
        targetRpe = 8.0f,
        targetReps = slot.reps.toIntOrNull() ?: 8,
        backoffPercentage = 0.0f,
        backoffSetCount = 0,
        smallestIncrementKg = 2.5f
    )
    return Json.encodeToString(ProgressionStrategy.RpeAuto.serializer(), strategy)
}

fun buildSummaryText(strategy: ProgressionStrategy.RpeAuto): String {
    return if (strategy.backoffSetCount == 0 || strategy.backoffPercentage <= 0f) {
        "⚡ RPE ${strategy.targetRpe} · Straight Sets"
    } else {
        val backoffPercent = ((1 - strategy.backoffPercentage) * 100).toInt()
        "⚡ RPE ${strategy.targetRpe} · ${strategy.backoffSetCount}x${strategy.targetReps} @ -$backoffPercent%"
    }
}