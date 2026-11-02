package com.example.mymenuapp.domain.volume

import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.getDefaultTarget
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.ProgressionStrategyParser
import com.example.mymenuapp.domain.applyWeekConfig
import java.util.concurrent.ConcurrentHashMap

/** Ren funktion: inputs + rå baselines + valgt uge → ledger; alle ikke-skjulte muskler får en række.
 * Kreditering (D5): primære muskler, fuldt sæt, heltal; tom liste → CORE. Parse-cache kun på JSON. */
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
        // Rotationsfaktoren beregnes ÉT sted — samme værdi fodrer target OG kæde.
        // Divergens mellem kæde og target er umulig per konstruktion.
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
                        slot.declaredSets == 1 ->
                            1 + BlockType.ACCUMULATION.weekConfig(1).backoffSets
                        else -> slot.declaredSets
                    }
                    slot.copy(declaredSets = effectiveDeclared)
                } else {
                    slot
                }
                val counted = countedSetsFor(effectiveSlot, strategy)
                if (counted <= 0) return@forEach
                val muscles = slot.primaryMuscles.ifEmpty { listOf(MuscleGroup.CORE) }  // D5
                muscles.forEach { muscle ->
                    if (muscle in inputs.hiddenMuscles) return@forEach
                    plannedAcc.merge(muscle, counted, Int::plus)
                    supplierAcc.getOrPut(muscle) { mutableListOf() }.add(
                        Supplier(
                            exerciseName = slot.exerciseName,
                            dayName = daysById.getValue(slot.dayId).name,
                            dayId = slot.dayId,
                            slotId = slot.slotId,
                            countedSets = counted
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
                    rotationFactor = rotation               // samme værdi som kæden får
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

    /** [GATE 2-PORT] 1:1 fra builder-sheetet; planen er de sæt, Today genererer — uskaleret. */
    internal fun countedSetsFor(
        slot: SlotInput,
        strategy: ProgressionStrategy?
    ): Int = Gate2Port.countedSets(slot, strategy)

    private object Gate2Port {
        fun countedSets(slot: SlotInput, strategy: ProgressionStrategy?): Int {
            // Strategien er autoritet på target-RPE hvor én findes; slot.rpe er plain-slot-
            // tilfældet, og en uparsebar RPE tæller som en manglende på et logget sæt.
            // Legacy-top-sæt under tærsklen gulves som i ProgressionEngine (#127.1).
            val topRpe = ProgressionStrategyParser.targetRpe(strategy)
                ?.let { ProgressionEngine.prescribedTopRpe(strategy, it) }
                ?: slot.rpe.toFloatOrNull()
                ?: HardSetConstants.RPE_THRESHOLD
            val topCounts = topRpe >= HardSetConstants.RPE_THRESHOLD

            val declared = slot.declaredSets
            if (!ProgressionEngine.producesBackoffs(strategy)) {
                // LoggingRepository genererer slot.targetSets uændret; blokken rammer kun målet.
                return if (topCounts) declared else 0
            }
            // Back-offs floores af ProgressionEngine ved tærsklen, så de tæller altid;
            // kun top-sættet kan falde ud, og det er præcis ét af de genererede sæt.
            val total = ProgressionEngine.generatedSetCount(strategy, declared)
            return if (topCounts) total else total - 1
        }
    }
}