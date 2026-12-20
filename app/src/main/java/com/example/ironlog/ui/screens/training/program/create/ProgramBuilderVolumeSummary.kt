package com.example.ironlog.ui.screens.training.program.create

import com.example.ironlog.data.models.MuscleGroup
import com.example.ironlog.domain.ProgressionPreset
import com.example.ironlog.domain.RotationCalculator
import com.example.ironlog.domain.volume.CycleWeek
import com.example.ironlog.domain.volume.DayInput
import com.example.ironlog.domain.volume.LedgerRow
import com.example.ironlog.domain.volume.PlannedVolumeCalculator
import com.example.ironlog.domain.volume.ProgramVolumeInputs
import com.example.ironlog.domain.volume.SlotInput
import com.example.ironlog.domain.volume.VolumeRowStatus
import com.example.ironlog.ui.screens.training.volume.withoutEmptyDays

data class VolumeSummary(
    val rows: List<LedgerRow>,
    val trainingDays: Int, val restDays: Int, val rotationDays: Int,
    val totalPlannedSets: Int, val onTarget: Boolean, val teaser: String,
    val displayValue: String
)

internal fun buildVolumeSummary(
    days: List<WorkoutDayDraft>,
    rawBaselines: Map<MuscleGroup, Int>,
    hidden: Set<MuscleGroup>,
    restDaysRaw: Int,
    week: CycleWeek
): VolumeSummary {
    val inputs = ProgramVolumeInputs(
        // Empty days are not training days; an empty rest day counts in the rotation.
        days = days.mapIndexed { i, d -> DayInput(d.id, d.name, i, isRestDay = d.isRestDay) },
        slots = days.flatMap { d -> d.exercises.map { s ->
            SlotInput(
                slotId = s.id, exerciseId = s.exerciseId, exerciseName = s.exerciseName,
                primaryMuscles = s.primaryMuscles,
                strategyJson = s.progressionStrategyJson, rpe = s.rpe,
                declaredSets = s.sets.toIntOrNull() ?: 0, dayId = d.id,
                followsWeekConfig = s.progressionPreset == ProgressionPreset.BLOCK_DEFAULT,
                slotUiKey = s.uiKey
            )
        } },
        restDaysPerRotation = restDaysRaw,
        blockType = week.block,
        weekInBlock = week.weekInBlock,
        hiddenMuscles = hidden
    ).withoutEmptyDays()
    val ledger = PlannedVolumeCalculator.computeLedger(inputs, rawBaselines, week)
    // Same inputs as the rotation factor; label and calculation must not drift apart.
    val trainingDays = inputs.trainingDaysPerRotation
    val rotationDays = RotationCalculator.rotationLength(
        trainingDays = trainingDays,
        restDaysInList = inputs.restDaysInList,
        restDaysPerRotation = restDaysRaw
    )
    val restDays = (rotationDays - trainingDays).coerceAtLeast(0)
    val totalPlanned = ledger.sumOf { it.planned }
    val alerts = ledger.filter { it.status != VolumeRowStatus.IN_BAND && it.planned > 0 }
    val notTrained = ledger.filter { it.planned == 0 }
    val onTarget = alerts.isEmpty() && notTrained.isEmpty()
    val teaser = buildString {
        append("$totalPlanned sets")
        when {
            alerts.isNotEmpty() -> append(" · ${alerts.size} off")
            notTrained.isNotEmpty() -> append(" · ${notTrained.size} not trained")
            else -> append(" · on target")
        }
    }
    return VolumeSummary(ledger, trainingDays, restDays, rotationDays, totalPlanned, onTarget, teaser,
        if (totalPlanned == 0) "0 sets · baseline only" else teaser)
}
