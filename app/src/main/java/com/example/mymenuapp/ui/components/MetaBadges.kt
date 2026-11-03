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

/** MB-01: en maskine med mærke hedder kun mærket; andet udstyr beholder begge ("Cable · Life Fitness"). */
internal fun equipmentBrandText(equipment: String?, brand: String?): String? {
    val brandName = brand?.takeIf { it.isNotBlank() }
    if (equipment == "MACHINE" && brandName != null) return brandName
    return listOfNotNull(equipment?.takeIf { it.isNotBlank() }?.let(::equipmentFullName), brandName)
        .joinToString(" · ")
        .ifEmpty { null }
}
