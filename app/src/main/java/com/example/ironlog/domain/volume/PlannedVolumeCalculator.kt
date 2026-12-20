package com.example.ironlog.domain.volume

import com.example.ironlog.data.models.MuscleGroup
import com.example.ironlog.data.models.getDefaultTarget
import com.example.ironlog.domain.HardSetConstants
import com.example.ironlog.domain.ProgressionEngine
import com.example.ironlog.domain.ProgressionStrategy
import com.example.ironlog.domain.ProgressionStrategyParser
import com.example.ironlog.domain.applyWeekConfig
import java.util.concurrent.ConcurrentHashMap

// Pure function: inputs, raw baselines and selected week produce the ledger; every visible muscle gets a row, credited on primary muscles with full sets and integers (empty list falls back to CORE). Only JSON parsing is cached.
object PlannedVolumeCalculator {

    private val parseCache = ConcurrentHashMap<String, ProgressionStrategy>()

    private fun parseStrategy(raw: String?): ProgressionStrategy? =
        raw?.takeIf { it.isNotBlank() }?.let {
            parseCache[it] ?: ProgressionStrategyParser.parseOrNull(it)
                ?.also { s -> parseCache[it] = s }
        }

    fun computeLedger(
        inputs: ProgramVolumeInputs,
        rawBaselines: Map<MuscleGroup, Int>,
        week: CycleWeek
    ): List<LedgerRow> {
        // The rotation factor is computed in one place so target and chain always receive the same value.
        val rotation = RotationFactor.of(
            restDaysPerRotation = inputs.restDaysPerRotation,
            trainingDaysPerRotation = inputs.trainingDaysPerRotation,
            restDaysInList = inputs.restDaysInList
        )

        val daysById = inputs.days.associateBy { it.dayId }
        val weekConfig = week.block.weekConfig(week.weekInBlock)
        val supplierAcc = mutableMapOf<MuscleGroup, MutableList<Supplier>>()
        val plannedAcc = mutableMapOf<MuscleGroup, Int>()

        inputs.slots
            .filter { slot -> daysById[slot.dayId]?.isRestDay == false }
            .sortedBy { slot -> daysById[slot.dayId]?.orderIndex ?: Int.MAX_VALUE }
            .forEach { slot ->
                val rawStrategy = parseStrategy(slot.strategyJson)
                val strategy = rawStrategy
                    ?.let { if (slot.followsWeekConfig) it.applyWeekConfig(weekConfig) else it }
                val effectiveSlot = if (slot.followsWeekConfig) {
                    val effectiveDeclared = when {
                        ProgressionEngine.producesBackoffs(strategy) ->
                            ProgressionEngine.topSetCount(strategy, slot.declaredSets)
                        ProgressionEngine.producesBackoffs(rawStrategy) ->
                            ProgressionEngine.generatedSetCount(rawStrategy, slot.declaredSets)
                        else -> slot.declaredSets
                    }
                    slot.copy(declaredSets = effectiveDeclared)
                } else {
                    slot
                }
                val counted = countedSetsFor(effectiveSlot, strategy)
                if (counted <= 0) return@forEach
                val muscles = slot.primaryMuscles.ifEmpty { listOf(MuscleGroup.CORE) }  // Empty primary muscles fall back to CORE.
                muscles.forEach { muscle ->
                    if (muscle in inputs.hiddenMuscles) return@forEach
                    plannedAcc.merge(muscle, counted, Int::plus)
                    supplierAcc.getOrPut(muscle) { mutableListOf() }.add(
                        Supplier(
                            exerciseName = slot.exerciseName,
                            dayName = daysById.getValue(slot.dayId).name,
                            dayId = slot.dayId,
                            slotId = slot.slotId,
                            countedSets = counted,
                            slotUiKey = slot.slotUiKey
                        )
                    )
                }
            }

        return MuscleGroup.entries
            .filter { it !in inputs.hiddenMuscles }
            .map { muscle ->
                val raw = rawBaselines[muscle]
                val base = raw ?: getDefaultTarget(muscle)
                val result = EffectiveWeeklyTarget.effective(
                    rawBaseline = raw,
                    defaultBaseline = getDefaultTarget(muscle),
                    volumeMultiplier = week.multiplier,
                    rotationFactor = rotation               // Same value the chain receives
                )
                val planned = plannedAcc[muscle] ?: 0
                LedgerRow(
                    muscle = muscle,
                    baseline = base,
                    isDefaultBaseline = raw == null,
                    chain = VolumeChainFactory.build(base, week.multiplier, rotation, result),
                    planned = planned,
                    suppliers = supplierAcc[muscle] ?: emptyList(),
                    status = VolumeTolerance.statusFor(planned, result.target),
                    deltaPercent = if (result.target > 0)
                        Math.round((planned - result.target) * 100f / result.target) else 0
                )
            }
    }

    // Maps one-to-one from the builder sheet; the plan is the sets Today generates, unscaled.
    internal fun countedSetsFor(
        slot: SlotInput,
        strategy: ProgressionStrategy?
    ): Int = Gate2Port.countedSets(slot, strategy)

    private object Gate2Port {
        fun countedSets(slot: SlotInput, strategy: ProgressionStrategy?): Int {
            // The strategy is authoritative for target RPE when present; otherwise slot.rpe is the plain-slot fallback, and an unparseable RPE counts as missing on a logged set. Top sets below the threshold are floored as in ProgressionEngine.
            val topRpe = ProgressionStrategyParser.targetRpe(strategy)
                ?.let { ProgressionEngine.prescribedTopRpe(strategy, it) }
                ?: slot.rpe.toFloatOrNull()
                ?: HardSetConstants.RPE_THRESHOLD
            val topCounts = topRpe >= HardSetConstants.RPE_THRESHOLD

            val declared = slot.declaredSets
            if (!ProgressionEngine.producesBackoffs(strategy)) {
                // LoggingRepository generates slot.targetSets unchanged; the block only affects the target.
                return if (topCounts) declared else 0
            }
            // Back-offs are floored by ProgressionEngine at the threshold so they always count; only the top set can drop out, and it is exactly one of the generated sets.
            val total = ProgressionEngine.generatedSetCount(strategy, declared)
            return if (topCounts) total else total - 1
        }
    }
}