package com.example.mymenuapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale

@Composable
internal fun MetaBadges(
    equipment: String?,
    brand: String?,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!equipment.isNullOrEmpty()) {
            MetaBadge(label = equipmentShortCode(equipment), description = equipmentFullName(equipment))
        }
        if (!brand.isNullOrEmpty()) {
            MetaBadge(label = brand)
        }
    }
}

@Composable
private fun MetaBadge(
    label: String,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    description: String? = null
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .background(containerColor, MaterialTheme.shapes.small)
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .then(
                if (description != null) {
                    Modifier.clearAndSetSemantics { contentDescription = description }
                } else {
                    Modifier
                }
            )
    )
}

internal fun equipmentShortCode(equipment: String): String = when (equipment) {
    "BARBELL" -> "BB"
    "DUMBBELL" -> "DB"
    "CABLE" -> "CB"
    "MACHINE" -> "MC"
    "KETTLEBELL" -> "KB"
    "BODYWEIGHT" -> "BW"
    "BAND" -> "BD"
    else -> equipment.take(3).uppercase(Locale.ENGLISH)
}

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