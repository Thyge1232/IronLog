package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.RotationCalculator
import com.example.mymenuapp.domain.volume.CycleWeek
import com.example.mymenuapp.domain.volume.DayInput
import com.example.mymenuapp.domain.volume.LedgerRow
import com.example.mymenuapp.domain.volume.PlannedVolumeCalculator
import com.example.mymenuapp.domain.volume.ProgramVolumeInputs
import com.example.mymenuapp.domain.volume.SlotInput
import com.example.mymenuapp.domain.volume.VolumeRowStatus

internal data class VolumeSummary(
    val rows: List<LedgerRow>,
    val trainingDays: Int, val restDays: Int, val rotationDays: Int,
    val totalPlannedSets: Int, val onTarget: Boolean, val teaser: String,
    // FUS-6 (fusionsplan §3 fase 2): Volume-rækkens værdi — sammendraget af det cockpittet
    // viser for samme uge (samme computeLedger-kilde). "baseline only" når intet er planlagt.
    val displayValue: String
)

/** FUS-10: Maps draft types to ProgramVolumeInputs and computes ledger via domain. */
internal fun buildVolumeSummary(
    days: List<WorkoutDayDraft>,
    rawBaselines: Map<MuscleGroup, Int>,
    hidden: Set<MuscleGroup>,
    restDaysRaw: Int,
    week: CycleWeek
): VolumeSummary {
    val inputs = ProgramVolumeInputs(
        // Tomme dage (endnu ingen øvelser) er ikke træningsdage — legacy talte
        // exercises.isNotEmpty(); domænet tæller !isRestDay. Filteret holder de to ens,
        // uden at misbruge restDaysInList (som ville vinde over restDaysPerRotation).
        days = days.filter { it.exercises.isNotEmpty() }.mapIndexed { i, d ->
            DayInput(d.id, d.name, i, isRestDay = false)
        },
        slots = days.flatMap { d -> d.exercises.map { s ->
            SlotInput(
                slotId = s.id, exerciseId = s.exerciseId, exerciseName = s.exerciseName,
                primaryMuscles = s.primaryMuscles,
                strategyJson = s.progressionStrategyJson, rpe = s.rpe,
                declaredSets = s.sets.toIntOrNull() ?: 0, dayId = d.id
            )
        } },
        restDaysPerRotation = restDaysRaw,
        blockType = week.block,
        weekInBlock = week.weekInBlock,
        hiddenMuscles = hidden
    )
    val ledger = PlannedVolumeCalculator.computeLedger(inputs, rawBaselines, week)
    // Visningstallene er arkets egne: "5 training + 3 rest" og teaseren. rotationDays kommer
    // fra de SAMME inputs som rotationsfaktoren — etiket og regnestykke kan ikke skride fra
    // hinanden (det gjorde de engang, og begge skærme var stille forkerte i samme retning).
    val trainingDays = inputs.trainingDaysPerRotation
    val rotationDays = RotationCalculator.rotationLength(
        trainingDays = trainingDays,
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
