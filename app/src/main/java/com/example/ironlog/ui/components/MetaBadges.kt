package com.example.ironlog.ui.components

import java.util.Locale

// Full equipment name, so abbreviations like BB/DB/CB/MC/BD never stand alone on screen.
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

// A branded machine is named only by its brand; other equipment keeps both ("Cable · Life Fitness").
internal fun equipmentBrandText(equipment: String?, brand: String?): String? {
    val brandName = brand?.takeIf { it.isNotBlank() }
    if (equipment == "MACHINE" && brandName != null) return brandName
    return listOfNotNull(equipment?.takeIf { it.isNotBlank() }?.let(::equipmentFullName), brandName)
        .joinToString(" · ")
        .ifEmpty { null }
}
