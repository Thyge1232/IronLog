package com.example.mymenuapp.ui.screens.training.volume

/**
 * FUS-2 (fusionsplan §4): rækkens værdi viser det RESULTERENDE tal, ikke kun
 * mode-ordet — "Auto" alene var en sort boks (runde 1, fund 7). Auto-reglen er
 * RotationFactors egen (rest = 7 − trainingDays, trainingDays ∈ 1..7); visningen
 * må ikke kunne afvige fra den faktor PlannedVolumeCalculator regner med.
 */
internal fun restDaysValueLabel(restDays: Int, trainingDaysPerRotation: Int): String {
    if (restDays != -1) return restDays.toString()
    val resolved = if (trainingDaysPerRotation in 1..7) 7 - trainingDaysPerRotation else null
    return if (resolved != null) "Auto · $resolved" else "Auto"
}
