package com.example.mymenuapp.ui.screens.training.program.create

import android.util.Log
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.ProgressionPreset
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

/**
 * A slot's preset: the stored column first, [jsonToPreset] only when it is absent.
 *
 * The preset decides whether a slot's target RPE and back-off count get rewritten by the block —
 * `adjustStrategyForBlock` only touches BLOCK_DEFAULT. So it decides which numbers the lifter is
 * judged against, and it has to be the same answer everywhere or the screen and the progression
 * engine end up describing different sessions.
 *
 * It was not. The program builder already resolved it this way, but the log screen derived it
 * from [jsonToPreset] alone for display, and the finish path read the stored column with a
 * BLOCK_DEFAULT fallback — three answers to one question. The gap that matters: a slot stored as
 * BLOCK_DEFAULT whose strategy JSON has not been rewritten for the current week classifies as
 * CUSTOM, so the screen showed the JSON's own RPE while the engine judged against the block's.
 * With Accumulation wk1 JSON (RPE 7.0) live in Intensification wk2 (RPE 8.5), the lifter reads
 * @7, hits 7.0, and is measured against 8.5. The reverse direction penalises instead.
 *
 * Inference is kept only as the fallback, because the column is nullable and rows written before
 * it existed have nothing else. But it is a guess about a slot's intent made from numbers a block
 * change is free to rewrite; the column survives those weeks. CLAUDE.md rule 24.
 */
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
    if (json.isNullOrEmpty()) return ProgressionPreset.HIT_STANDARD  // ✅ Konsistent med ExerciseSlotDraft default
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
}

fun createStraightSetsJson(json: Json, slot: ExerciseSlotDraft): String {
    val strategy = ProgressionStrategy.RpeAuto(
        targetRpe = slot.rpe.toFloatOrNull() ?: 8.0f, // Anvender dynamisk RPE fra cellen
        targetReps = slot.reps.toIntOrNull() ?: 8,
        backoffPercentage = 0.0f,
        backoffSetCount = 0,
        smallestIncrementKg = slot.preferredIncrementKg
    )
    return json.encodeToString(ProgressionStrategy.serializer(), strategy)
}

