package com.example.mymenuapp.domain

import kotlin.math.abs

/** Recorded straight-set weight drop for one slot so Undo can restore the exact prior weight. */
data class ResetSlotAdjustment(
    val slotId: Long,
    val oldWeight: Double,
    val newWeight: Double
)

/** Pure domain rules for the post-Peak straight-set weight drop (#145.9). */
object PostPeakStraightSetReset {

    private const val DEFAULT_INCREMENT_KG = 2.5

    /** Fires only when leaving Peak for Deload or Accumulation; Deload -> Accumulation never drops again. */
    fun shouldApplyPostPeakReset(
        previousBlock: BlockType,
        newBlock: BlockType,
        dropPct: Int
    ): Boolean = previousBlock == BlockType.PEAK &&
        (newBlock == BlockType.DELOAD || newBlock == BlockType.ACCUMULATION) &&
        dropPct > 0

    fun isAffectedPreset(preset: ProgressionPreset): Boolean =
        preset == ProgressionPreset.STRAIGHT_SETS

    fun isAffectedStoredPreset(storedPreset: String?): Boolean =
        isAffectedPreset(ProgressionPreset.fromStored(storedPreset))

    fun resetWeightForStraightSet(
        targetWeight: Double?,
        incrementKg: Double,
        dropPct: Int
    ): Double? {
        if (targetWeight == null || !targetWeight.isFinite() || targetWeight <= 0.0) return null
        if (dropPct !in 1..99) return null
        val safeIncrement =
            (incrementKg.takeIf { it.isFinite() && it > 0.0 } ?: DEFAULT_INCREMENT_KG).toFloat()
        val raw = targetWeight * (1.0 - dropPct / 100.0)
        val floored = ProgressionEngine.floorToIncrement(raw, safeIncrement)
        return floored.takeIf { it.isFinite() && it > 0.0 }
    }

    data class SlotWeightInput(
        val slotId: Long,
        val preset: ProgressionPreset,
        val targetWeight: Double?,
        val incrementKg: Double
    )

    fun computeAdjustments(
        previousBlock: BlockType,
        newBlock: BlockType,
        dropPct: Int,
        slots: List<SlotWeightInput>
    ): List<ResetSlotAdjustment> {
        if (!shouldApplyPostPeakReset(previousBlock, newBlock, dropPct)) return emptyList()
        return slots.mapNotNull { slot ->
            if (!isAffectedPreset(slot.preset)) return@mapNotNull null
            val oldWeight =
                slot.targetWeight?.takeIf { it.isFinite() && it > 0.0 } ?: return@mapNotNull null
            val newWeight = resetWeightForStraightSet(oldWeight, slot.incrementKg, dropPct)
                ?: return@mapNotNull null
            if (abs(newWeight - oldWeight) < 1e-9) return@mapNotNull null
            ResetSlotAdjustment(slotId = slot.slotId, oldWeight = oldWeight, newWeight = newWeight)
        }
    }
}
