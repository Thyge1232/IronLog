package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.RotationCalculator
import com.example.mymenuapp.domain.volume.CycleWeek
import com.example.mymenuapp.domain.volume.DayInput
import com.example.mymenuapp.domain.volume.LedgerRow
import com.example.mymenuapp.domain.volume.PlannedVolumeCalculator
import com.example.mymenuapp.domain.volume.ProgramVolumeInputs
import com.example.mymenuapp.domain.volume.SlotInput
import com.example.mymenuapp.domain.volume.VolumeRowStatus
import com.example.mymenuapp.ui.screens.training.volume.withoutEmptyDays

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
        // Tomme dage er ikke træningsdage; en tom hviledag tæller i rotationen.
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
    // Samme inputs som rotationsfaktoren; etiket og regnestykke må ikke skride fra hinanden.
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
