package com.example.mymenuapp.domain.volume

import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.BlockType

data class DayInput(
    val dayId: Long,
    val name: String,
    val orderIndex: Int,
    val isRestDay: Boolean            // WorkoutDayTemplate.isRestDay — skemafelt
)

data class SlotInput(
    val slotId: Long,
    val exerciseId: Long,
    val exerciseName: String,
    val primaryMuscles: List<MuscleGroup>,
    val strategyJson: String?,
    val rpe: String,                  // cellens rå tekst — hard-set-tærsklen læses herfra (G2-port)
    val declaredSets: Int,
    val dayId: Long,
    /** BLOCK_DEFAULT følger den valgte uge; strategi-JSON'en er kun et snapshot af den aktive. */
    val followsWeekConfig: Boolean = false,
    val slotUiKey: Long = slotId
)

data class ProgramVolumeInputs(
    val days: List<DayInput>,
    val slots: List<SlotInput>,
    val restDaysPerRotation: Int,     // -1 = auto, som ProgramTemplate
    val blockType: BlockType,
    val weekInBlock: Int,
    val hiddenMuscles: Set<MuscleGroup>
) {
    /** Deklarerede afledninger — ingen anden beregner tallene. */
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
