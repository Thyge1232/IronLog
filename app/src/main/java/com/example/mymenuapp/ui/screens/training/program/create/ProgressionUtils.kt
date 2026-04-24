// File: com/example/mymenuapp/ui/screens/training/program/create/ProgressionUtils.kt
package com.example.mymenuapp.ui.screens.training.program.create

import android.util.Log
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionStrategy
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

enum class ProgressionPreset {
    BLOCK_DEFAULT, HIT_STANDARD, STRAIGHT_SETS, NONE, CUSTOM
}

// ✅ Fælles Json‑encoder med polymorphic support, encodeDefaults og robust parsing
internal val progressionJsonEncoder = Json {
    encodeDefaults = true
    ignoreUnknownKeys = true   // 🆕 Tolerer ekstra felter som "type" ved parsing
    isLenient = true           // 🆕 Gør parseren mere robust
    serializersModule = SerializersModule {
        polymorphic(ProgressionStrategy::class) {
            subclass(ProgressionStrategy.RpeAuto::class, ProgressionStrategy.RpeAuto.serializer())
            subclass(ProgressionStrategy.Linear::class, ProgressionStrategy.Linear.serializer())
        }
    }
}

fun createBlockDefaultJson(repsString: String, blockType: BlockType): String {
    val strategy = ProgressionStrategy.RpeAuto(
        targetRpe = blockType.baseRpe,
        targetReps = repsString.toIntOrNull() ?: 8, // Bevarer brugerens rep-valg
        backoffPercentage = blockType.backoffPercent,
        backoffSetCount = blockType.backoffSets,
        smallestIncrementKg = 2.5f
    )
    return progressionJsonEncoder.encodeToString<ProgressionStrategy>(strategy)
}

/**
 * Udleder hvilket preset der svarer til en given JSON‑streng.
 */
fun jsonToPreset(json: String?): ProgressionPreset {
    if (json.isNullOrEmpty()) return ProgressionPreset.NONE
    val strategy = try {
        progressionJsonEncoder.decodeFromString<ProgressionStrategy>(json)
    } catch (e: Exception) {
        // Prøv direkte RpeAuto for legacy JSON
        return try {
            val rpeAuto = progressionJsonEncoder.decodeFromString<ProgressionStrategy.RpeAuto>(json)
            when {
                rpeAuto.targetRpe == 9.0f && rpeAuto.backoffPercentage == 0.85f && rpeAuto.backoffSetCount == 2 ->
                    ProgressionPreset.HIT_STANDARD
                rpeAuto.backoffSetCount == 0 ->
                    ProgressionPreset.STRAIGHT_SETS
                else -> ProgressionPreset.CUSTOM
            }
        } catch (e2: Exception) {
            ProgressionPreset.CUSTOM
        }
    }

    return when (strategy) {
        is ProgressionStrategy.RpeAuto -> {
            when {
                strategy.targetRpe == 9.0f && strategy.backoffPercentage == 0.85f && strategy.backoffSetCount == 2 ->
                    ProgressionPreset.HIT_STANDARD
                strategy.backoffSetCount == 0 ->
                    ProgressionPreset.STRAIGHT_SETS
                else -> ProgressionPreset.CUSTOM
            }
        }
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
    val json = progressionJsonEncoder.encodeToString<ProgressionStrategy>(strategy)
    Log.d("IronLog", "createHitStandardJson: $json")
    return json
}

fun createStraightSetsJson(slot: ExerciseSlotDraft): String {
    val strategy = ProgressionStrategy.RpeAuto(
        targetRpe = 8.0f,
        targetReps = slot.reps.toIntOrNull() ?: 8,
        backoffPercentage = 0.0f,
        backoffSetCount = 0,
        smallestIncrementKg = 2.5f
    )
    val json = progressionJsonEncoder.encodeToString<ProgressionStrategy>(strategy)
    Log.d("IronLog", "createStraightSetsJson: $json")
    return json
}

/**
 * Bygger en kort opsummering af strategien til visning i UI.
 */
fun buildSummaryText(strategy: ProgressionStrategy.RpeAuto): String {
    return if (strategy.backoffSetCount == 0 || strategy.backoffPercentage <= 0f) {
        "⚡ RPE ${strategy.targetRpe} · Straight Sets"
    } else {
        val backoffPercent = ((1 - strategy.backoffPercentage) * 100).toInt()
        "⚡ RPE ${strategy.targetRpe} · ${strategy.backoffSetCount}×${strategy.targetReps} @ -$backoffPercent%"
    }
}