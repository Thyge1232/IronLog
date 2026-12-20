package com.example.ironlog.ui.screens.training.volume

// Resulting rest-day count, not just "Auto", matching the RotationFactors formula.
internal fun restDaysValueLabel(restDays: Int, trainingDaysPerRotation: Int): String {
    if (restDays != -1) return restDays.toString()
    val resolved = if (trainingDaysPerRotation in 1..7) 7 - trainingDaysPerRotation else null
    return if (resolved != null) "Auto · $resolved" else "Auto"
}
