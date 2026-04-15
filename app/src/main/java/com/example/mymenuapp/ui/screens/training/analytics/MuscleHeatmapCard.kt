package com.example.mymenuapp.ui.screens.training.analytics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.data.models.MuscleGroup

data class MuscleHeatmapEntry(
    val muscleGroup: MuscleGroup,
    val hardSets: Int,
    val weeklyTarget: Int = 12
)

@Composable
fun MuscleHeatmapCard(entries: List<MuscleHeatmapEntry>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        // FIX 1: Konsistent form og kant ligesom de andre kort
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(
            // FIX 2: Solid surface farve (Hvid i Light, Mørk i Dark) ingen alpha!
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // FIX 3: Gjort titlen konsistent med "Weekly Volume" og "Insights"
            Text(
                text = "Weekly Hard Sets",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 2.dp)
            )
            Text(
                text = "Working sets · Target: 10-20/week",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            entries.forEach { entry ->
                MuscleHeatmapRow(entry)
                Spacer(Modifier.height(10.dp))
            }

            Spacer(Modifier.height(8.dp))

            // Legend (Low -> High)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("LOW", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(0.1f, 0.35f, 0.6f, 0.8f, 1.0f).forEach { intensity ->
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(RoundedCornerShape(1.dp))
                                // Bruger outlineVariant som baggrund for de tomme firkanter
                                .background(heatColor(intensity, MaterialTheme.colorScheme.outlineVariant))
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                Text("HIGH", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun MuscleHeatmapRow(entry: MuscleHeatmapEntry) {
    val progress = (entry.hardSets.toFloat() / entry.weeklyTarget.toFloat()).coerceIn(0f, 1.2f)

    // Vi sender temaets subtile kantfarve med, så 0-intensitet kan ses mod den hvide/mørke baggrund
    val emptyColor = MaterialTheme.colorScheme.outlineVariant
    val color = heatColor(progress, emptyColor)
    val label = muscleGroupLabel(entry.muscleGroup)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.width(90.dp),
            color = MaterialTheme.colorScheme.onSurface
        )

        // Progress Bar
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(1.dp))
                // FIX 4: Ændret fra surfaceVariant til outlineVariant.
                // Ellers ville den "tomme" bar være usynlig i Light Theme!
                .background(MaterialTheme.colorScheme.outlineVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((entry.hardSets.toFloat() / entry.weeklyTarget).coerceAtMost(1f))
                    .fillMaxHeight()
                    .background(color)
            )
        }

        Spacer(Modifier.width(12.dp))

        Text(
            text = "${entry.hardSets}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(28.dp),
            textAlign = TextAlign.End,
            // Highlightes i heatmap-farven hvis målet er nået, ellers standard tekstfarve
            color = if (entry.hardSets >= entry.weeklyTarget) color else MaterialTheme.colorScheme.onSurface
        )
    }
}

// Heatmap farverne er bevaret - de fungerer fantastisk
private fun heatColor(intensity: Float, emptyColor: Color): Color {
    val low = Color(0xFF1565C0)
    val mid = Color(0xFF43A047)
    val high = Color(0xFFE53935)
    return when {
        intensity <= 0f -> emptyColor
        intensity < 0.5f -> lerp(low, mid, intensity * 2f)
        else -> lerp(mid, high, (intensity - 0.5f) * 2f)
    }
}

private fun muscleGroupLabel(group: MuscleGroup): String = when (group) {
    MuscleGroup.CHEST -> "Chest"
    MuscleGroup.BACK -> "Back"
    MuscleGroup.QUADS -> "Quads"
    MuscleGroup.HAMSTRINGS -> "Hamstrings"
    MuscleGroup.GLUTES -> "Glutes"
    MuscleGroup.SHOULDERS -> "Shoulders"
    MuscleGroup.TRICEPS -> "Triceps"
    MuscleGroup.BICEPS -> "Biceps"
    MuscleGroup.CALVES -> "Calves"
    MuscleGroup.CORE -> "Core"
    else -> group.name.lowercase().replaceFirstChar { it.uppercase() }
}