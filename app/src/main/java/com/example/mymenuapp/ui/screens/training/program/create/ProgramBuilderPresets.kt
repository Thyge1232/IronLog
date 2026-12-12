package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.domain.PostPeakStraightSetReset
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.WeekConfig
import com.example.mymenuapp.domain.applyWeekConfig
import com.example.mymenuapp.ui.components.formatWeightInput
import java.util.Locale
import kotlin.math.abs
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json

// ─── PRESETS / PERIODIZATION ────────────────────────────────────────────
internal class ProgramBuilderPresets(
    private val uiState: MutableStateFlow<ProgramBuilderUiState>,
    private val json: Json,
    private val host: ProgramBuilderEditHost,
    private val postPeakDropPct: () -> Int = { 10 },
) {
    private fun hasSlot(dayId: Long, slotId: Long): Boolean =
        uiState.value.days.any { day -> day.id == dayId && day.exercises.any { it.id == slotId } }

    fun applyPreset(dayId: Long, slotId: Long, preset: ProgressionPreset) {
        if (!hasSlot(dayId, slotId)) return
        host.pushUndo()
        var removedStrategy = false
        host.updateExerciseSlot(dayId, slotId) { slot ->
            removedStrategy = preset == ProgressionPreset.NONE && slot.progressionStrategyJson != null
            val currentBlock = uiState.value.blockType
            val (newJson, newRpe) = when (preset) {
                ProgressionPreset.BLOCK_DEFAULT -> {
                    val currentWeekInBlock = uiState.value.weekInBlock
                    val rpe = String.format(
                        Locale.US, "%.1f",
                        currentBlock.weekConfig(currentWeekInBlock).baseRpe
                    )
                    createBlockDefaultJsonForWeek(
                        json, slot.reps, currentBlock, currentWeekInBlock, slot.preferredIncrementKg
                    ) to rpe
                }
                ProgressionPreset.HIT_STANDARD -> {
                    val rpe = String.format(Locale.US, "%.1f", 9.0f)
                    createHitStandardJson(json, slot, targetRpe = 9.0f) to rpe
                }
                ProgressionPreset.STRAIGHT_SETS -> {
                    val rpe = slot.rpe.ifEmpty { "8.0" }
                    createStraightSetsJson(json, slot) to rpe
                }
                ProgressionPreset.DOUBLE_PROGRESSION -> {
                    val current = parseStrategy(json, slot.progressionStrategyJson)
                        as? ProgressionStrategy.DoubleProgression
                    val minReps = slot.reps.toIntOrNull() ?: current?.minReps ?: 8
                    val rpe = slot.rpe.ifEmpty { "8.0" }
                    createDoubleProgressionJson(
                        json,
                        minReps,
                        maxOf(current?.maxReps ?: minReps + 4, minReps),
                        slot.rpe.toFloatOrNull() ?: current?.targetRpe ?: 8.0f,
                        current?.smallestIncrementKg ?: slot.preferredIncrementKg
                    ) to rpe
                }
                ProgressionPreset.NONE   -> null to slot.rpe
                ProgressionPreset.CUSTOM -> slot.progressionStrategyJson to slot.rpe
            }
            slot.copy(
                progressionPreset = preset,
                progressionStrategyJson = newJson,
                rpe = newRpe
            ).withSetsFromStrategy(json, slot.progressionStrategyJson)
        }
        host.finalizeUndo()   // re-picking the active preset must not leave an empty undo step
        if (removedStrategy) host.notify("Progression removed", withUndo = true)
    }

    fun setDoubleProgressionRange(dayId: Long, slotId: Long, minReps: Int, maxReps: Int) {
        if (minReps < 1 || maxReps > 30 || minReps > maxReps) return
        if (!hasSlot(dayId, slotId)) return
        host.pushUndo()
        host.updateExerciseSlot(dayId, slotId) { slot ->
            val current =
                parseStrategy(json, slot.progressionStrategyJson) as? ProgressionStrategy.DoubleProgression
            slot.copy(
                reps = minReps.toString(),
                progressionPreset = ProgressionPreset.DOUBLE_PROGRESSION,
                progressionStrategyJson = createDoubleProgressionJson(
                    json,
                    minReps,
                    maxReps,
                    slot.rpe.toFloatOrNull() ?: current?.targetRpe ?: 8.0f,
                    current?.smallestIncrementKg ?: slot.preferredIncrementKg
                )
            )
        }
    }

    fun updatePeriodization(
        blockType: BlockType,
        progressionScheme: String,
        weekInBlock: Int
    ) {
        applyPeriodization(blockType, progressionScheme, weekInBlock, advance = false)
    }

    fun advancePeriodization() {
        val state = uiState.value
        val nextWeek = state.weekInBlock + 1
        val rollsOver = nextWeek > state.blockType.maxWeeks
        val nextBlock = if (rollsOver) state.blockType.nextBlock() else state.blockType
        applyPeriodization(
            blockType = nextBlock,
            progressionScheme = state.progressionScheme,
            weekInBlock = if (rollsOver) 1 else nextWeek,
            advance = true
        )
    }

    private fun applyPeriodization(
        blockType: BlockType,
        progressionScheme: String,
        weekInBlock: Int,
        advance: Boolean
    ) {
        // pushUndo makes week and block changes undoable.
        host.pushUndo()
        val safeWeekInBlock = weekInBlock.coerceIn(1, blockType.maxWeeks)
        val dropPct = postPeakDropPct()
        var straightSetDropCount = 0
        uiState.update { state ->
            straightSetDropCount = 0
            val config = blockType.weekConfig(safeWeekInBlock)
            val applyReset = PostPeakStraightSetReset.shouldApplyPostPeakReset(
                previousBlock = state.blockType,
                newBlock = blockType,
                dropPct = dropPct
            )
            val updatedDays = state.days.map { day ->
                day.copy(exercises = day.exercises.map { slot ->
                    when {
                        slot.progressionPreset == ProgressionPreset.BLOCK_DEFAULT -> {
                            val newJson = createBlockDefaultJsonForWeek(
                                json, slot.reps, blockType, safeWeekInBlock, slot.preferredIncrementKg
                            )
                            slot.copy(
                                rpe = "%.1f".format(Locale.US, config.baseRpe),
                                progressionStrategyJson = newJson
                            ).withSetsFromStrategy(json, slot.progressionStrategyJson)
                        }
                        applyReset && PostPeakStraightSetReset.isAffectedPreset(slot.progressionPreset) -> {
                            val oldWeight = slot.weight.trim().toDoubleOrNull()
                            val newWeight = PostPeakStraightSetReset.resetWeightForStraightSet(
                                targetWeight = oldWeight,
                                incrementKg = slot.preferredIncrementKg.toDouble(),
                                dropPct = dropPct
                            )
                            if (oldWeight != null && newWeight != null && abs(newWeight - oldWeight) >= 1e-9) {
                                straightSetDropCount++
                                slot.copy(weight = formatWeightInput(newWeight))
                            } else slot
                        }
                        else -> slot
                    }
                }.toImmutableList())
            }.toImmutableList()
            state.copy(
                blockType = blockType,
                progressionScheme = progressionScheme,
                isDirty = true,
                days = updatedDays,
                weekInBlock = safeWeekInBlock,
                currentWeek = if (advance) state.currentWeek + 1 else state.currentWeek
            )
        }
        host.triggerAutoSave()
        val label = "${blockType.displayName} · week $safeWeekInBlock"
        val baseMessage = if (advance) "Advanced to $label" else "Moved to $label"
        val message = if (straightSetDropCount > 0) {
            "$baseMessage · Straight sets −${dropPct}%"
        } else {
            baseMessage
        }
        host.notify(message, withUndo = true)
    }

    fun applyCustomStrategy(
        dayId: Long, slotId: Long,
        json: String, rpe: String, reps: String, increment: Float
    ) {
        if (!hasSlot(dayId, slotId)) return
        host.pushUndo()
        host.updateExerciseSlot(dayId, slotId) { slot ->
            slot.copy(
                progressionStrategyJson = json,
                rpe = rpe,
                reps = reps,
                progressionPreset = ProgressionPreset.CUSTOM,
                preferredIncrementKg = increment
            ).withSetsFromStrategy(this.json, slot.progressionStrategyJson)
        }
    }
}

/** Den gemte JSON er kun et snapshot af den aktive uge, så blok-default læses fra ugen. */
internal fun isBackoffSlot(json: Json, slot: ExerciseSlotDraft, config: WeekConfig): Boolean =
    ProgressionEngine.producesBackoffs(slot.effectiveStrategy(json, config))

private fun ExerciseSlotDraft.effectiveStrategy(json: Json, config: WeekConfig): ProgressionStrategy? {
    val strategy = parseStrategy(json, progressionStrategyJson)
    return if (progressionPreset == ProgressionPreset.BLOCK_DEFAULT) {
        strategy?.applyWeekConfig(config)
    } else strategy
}

/** Back-offs hold the top set at one; the stepper's total therefore edits their count. */
internal fun ExerciseSlotDraft.withBackoffCount(
    json: Json,
    totalSets: Int,
    config: WeekConfig
): ExerciseSlotDraft {
    val detachingBlock = progressionPreset == ProgressionPreset.BLOCK_DEFAULT
    val strategy = effectiveStrategy(json, config) as? ProgressionStrategy.RpeAuto
        ?: return copy(sets = totalSets.toString())
    // Under tærsklen tæller topsættet ikke, så det samlede tal ER back-off-antallet (G2-port).
    val topCounts =
        ProgressionEngine.prescribedTopRpe(strategy, strategy.targetRpe) >= HardSetConstants.RPE_THRESHOLD
    val backoffs = (totalSets - if (topCounts) 1 else 0).coerceAtLeast(0)
    return copy(
        sets = if (backoffs > 0) "1" else totalSets.toString(),
        progressionPreset = ProgressionPreset.CUSTOM,
        rpe = if (detachingBlock) "%.1f".format(Locale.US, strategy.targetRpe) else rpe,
        progressionStrategyJson = json.encodeToString(
            ProgressionStrategy.serializer(),
            strategy.copy(backoffSetCount = backoffs)
        )
    )
}
