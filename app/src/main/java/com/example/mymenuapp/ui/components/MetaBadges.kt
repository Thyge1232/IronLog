package com.example.mymenuapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun MetaBadges(
    equipment: String?,
    brand: String?,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (!equipment.isNullOrEmpty()) {
            MetaBadge(label = equipmentShortCode(equipment))
        }
        if (!brand.isNullOrEmpty()) {
            MetaBadge(
                label = brand.uppercase(),
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

@Composable
internal fun MetaBadge(
    label: String,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .background(containerColor, MaterialTheme.shapes.small)
            .padding(horizontal = 4.dp, vertical = 2.dp)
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
    else -> equipment.take(3).uppercase()
}