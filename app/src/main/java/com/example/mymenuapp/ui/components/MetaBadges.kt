package com.example.mymenuapp.ui.components

import java.util.Locale

/** Fuldt udstyrnavn, så forkortelser som BB/DB/CB/MC/BD aldrig står alene på skærmen. */
internal fun equipmentFullName(equipment: String): String = when (equipment) {
    "BARBELL" -> "Barbell"
    "DUMBBELL" -> "Dumbbell"
    "CABLE" -> "Cable"
    "MACHINE" -> "Machine"
    "KETTLEBELL" -> "Kettlebell"
    "BODYWEIGHT" -> "Bodyweight"
    "BAND" -> "Band"
    else -> equipment.lowercase(Locale.ENGLISH)
        .replaceFirstChar { it.titlecase(Locale.ENGLISH) }
}
