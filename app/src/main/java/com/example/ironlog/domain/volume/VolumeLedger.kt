package com.example.ironlog.domain.volume

import com.example.ironlog.data.models.MuscleGroup
import com.example.ironlog.domain.BlockType

data class DayInput(
    val dayId: Long,
    val name: String,
    val orderIndex: Int,
    val isRestDay: Boolean            // Mirrors WorkoutDayTemplate.isRestDay
)

data class SlotInput(
    val slotId: Long,
    val exerciseId: Long,
    val exerciseName: String,
    val primaryMuscles: List<MuscleGroup>,
    val strategyJson: String?,
    val rpe: String,                  // Raw cell text; the hard-set threshold is read from it
    val declaredSets: Int,
    val dayId: Long,
    // BLOCK_DEFAULT follows the selected week; the strategy JSON is only a snapshot of the active one.
    val followsWeekConfig: Boolean = false,
    val slotUiKey: Long = slotId
)

data class ProgramVolumeInputs(
    val days: List<DayInput>,
    val slots: List<SlotInput>,
    val restDaysPerRotation: Int,     // -1 = auto, matching ProgramTemplate
    val blockType: BlockType,
    val weekInBlock: Int,
    val hiddenMuscles: Set<MuscleGroup>
) {
    // Declared derivations; no other code computes these numbers.
    val trainingDaysPerRotation: Int get() = days.count { !it.isRestDay }
    val restDaysInList: Int get() = days.count { it.isRestDay }
}

data class Supplier(
    val exerciseName: String,
    val dayName: String,
    val dayId: Long,
    val slotId: Long,
    val countedSets: Int,
    val slotUiKey: Long = slotId
)

data class LedgerRow(
    val muscle: MuscleGroup,
    val baseline: Int,
    val isDefaultBaseline: Boolean,
    val chain: VolumeChain,
    val planned: Int,
    val suppliers: List<Supplier>,
    val status: VolumeRowStatus,
    val deltaPercent: Int
)
