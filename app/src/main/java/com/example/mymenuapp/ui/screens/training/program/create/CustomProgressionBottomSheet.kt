package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.domain.ProgressionStrategy
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale
import kotlin.math.roundToInt

private val RPE_PRESETS = persistentListOf(7.0f, 7.5f, 8.0f, 8.5f, 9.0f, 9.5f, 10.0f)
private val BACKOFF_PRESETS = persistentListOf(0.70f, 0.75f, 0.80f, 0.85f, 0.90f)

private fun sanitizeBackoffInvariant(s: ProgressionStrategy.RpeAuto): ProgressionStrategy.RpeAuto =
    if (s.backoffSetCount > 0 && s.backoffPercentage <= 0f) s.copy(backoffPercentage = 0.85f) else s
private val RpeAutoSaver = listSaver<ProgressionStrategy.RpeAuto, Any>(
    save = { listOf(it.targetRpe, it.targetReps, it.backoffPercentage, it.backoffSetCount, it.smallestIncrementKg) },
    restore = { list ->
        ProgressionStrategy.RpeAuto(
            targetRpe = list[0] as Float,
            targetReps = list[1] as Int,
            backoffPercentage = list[2] as Float,
            backoffSetCount = list[3] as Int,
            smallestIncrementKg = list[4] as Float
        )
    }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomProgressionBottomSheet(
    jsonParser: Json,
    initialJson: String?,
    slot: ExerciseSlotDraft,
    onDismiss: () -> Unit,
    onSave: (newJson: String, newRpe: String, newReps: String, newIncrement: Float) -> Unit
) {
    fun defaultStrategy() = ProgressionStrategy.RpeAuto(
        targetRpe = 9.0f,
        targetReps = 8,
        backoffPercentage = 0.85f,
        backoffSetCount = 2,
        smallestIncrementKg = slot.preferredIncrementKg
    )

    val rpeAutoSaver = remember(jsonParser) {
        Saver<ProgressionStrategy.RpeAuto, String>(
            save = { strategyToSave ->
                jsonParser.encodeToString(ProgressionStrategy.serializer(), strategyToSave)
            },
            restore = { jsonString ->
                runCatching {
                    jsonParser.decodeFromString(ProgressionStrategy.serializer(), jsonString) as? ProgressionStrategy.RpeAuto
                }.getOrNull()
            }
        )
    }

    var strategy by rememberSaveable(slot.id, initialJson, stateSaver = RpeAutoSaver) {
        mutableStateOf(
            if (initialJson.isNullOrEmpty()) {
                ProgressionStrategy.RpeAuto(
                    targetRpe = slot.rpe.toFloatOrNull() ?: 9.0f,
                    targetReps = slot.reps.toIntOrNull() ?: 8,
                    backoffPercentage = 0.85f,
                    backoffSetCount = 2,
                    smallestIncrementKg = slot.preferredIncrementKg
                )
            } else {
                try {
                    sanitizeBackoffInvariant(
                        jsonParser.decodeFromString<ProgressionStrategy>(initialJson) as? ProgressionStrategy.RpeAuto
                            ?: defaultStrategy()
                    )
                } catch (e: Exception) {
                    defaultStrategy()
                }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // ── HEADER ──
            Text(
                "Custom Progression",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                slot.exerciseName,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(24.dp))

            // ── TARGET RPE ──
            SectionCard {
                Text(
                    "TARGET RPE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalFadeEdges(MaterialTheme.colorScheme.background) // F2: U2, FØR scroll; background = scaffold-container
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                    RPE_PRESETS.forEach { rpe ->
                        FilterChip(
                            selected = strategy.targetRpe == rpe,
                            onClick = { strategy = strategy.copy(targetRpe = rpe) },
                            label = {
                                Text(
                                    "%.1f".format(Locale.US, rpe),
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                    },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── TARGET REPS & BACKOFF SETS (STEPPERS) ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Reps Stepper
                StepperCard(
                    label = "REPS",
                    value = strategy.targetReps.toString(),
                    onDecrease = { strategy = strategy.copy(targetReps = (strategy.targetReps - 1).coerceAtLeast(1)) },
                    onIncrease = { strategy = strategy.copy(targetReps = strategy.targetReps + 1) },
                    modifier = Modifier.weight(1f),
                    decreaseEnabled = strategy.targetReps > 1
                )

                // Backoff Sets Stepper
                StepperCard(
                    label = "BACKOFFS",
                    onIncrease = {
                        strategy = sanitizeBackoffInvariant(
                            strategy.copy(backoffSetCount = (strategy.backoffSetCount + 1).coerceAtMost(5))
                        )
                    },
                    value = strategy.backoffSetCount.toString(),
                    onDecrease = { strategy = strategy.copy(backoffSetCount = (strategy.backoffSetCount - 1).coerceAtLeast(0)) },
                    modifier = Modifier.weight(1f),
                    decreaseEnabled = strategy.backoffSetCount > 0,
                    increaseEnabled = strategy.backoffSetCount < 5
                )
            }


            // ── BACKOFF INTENSITY ──
            if (strategy.backoffSetCount > 0) {
                Spacer(modifier = Modifier.height(16.dp))
                // ── BACKOFF INTENSITY ──
                SectionCard {
                    Text(
                        "BACKOFF INTENSITY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .horizontalFadeEdges(MaterialTheme.colorScheme.surfaceVariant),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BACKOFF_PRESETS.forEach { pct ->
                            FilterChip(
                                selected = strategy.backoffPercentage == pct,
                                onClick = { strategy = strategy.copy(backoffPercentage = pct) },
                                label = {
                                    Text(
                                        "-${((1 - pct) * 100).roundToInt()}%",
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))

            // ── LIVE PREVIEW ──
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "STRATEGY PREVIEW",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Top Set
                    PreviewRow(
                        label = "Top Set",
                        volume = "1 × ${strategy.targetReps}",
                        detail = "RPE ${"%.1f".format(Locale.US, strategy.targetRpe)}",
                        isPrimary = true
                    )

                    if (strategy.backoffSetCount > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                        )
                        val backoffRpe = (strategy.targetRpe - 2.0f).coerceAtLeast(7.0f)
                        PreviewRow(
                            label = "Backoffs",
                            volume = "${strategy.backoffSetCount} × ${strategy.targetReps}",
                            detail = "-${((1 - strategy.backoffPercentage) * 100).roundToInt()}% · RPE ${"%.1f".format(Locale.US, backoffRpe)}",
                            isPrimary = false
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ── SAVE BUTTON ──
            Button(
                onClick = {
                    val newJson = jsonParser.encodeToString<ProgressionStrategy>(strategy)
                    onSave(newJson, strategy.targetRpe.toString(), strategy.targetReps.toString(), strategy.smallestIncrementKg)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    "APPLY STRATEGY",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            // ✅ INGEN BUND-SPACER: ModalBottomSheet håndterer navigation bar insets automatisk
        }
    }
}

// ─── UNDERKOMPONENTER ───────────────────────────────────────────────────────

@Composable
private fun SectionCard(content: @Composable () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
private fun StepperCard(
    label: String,
    value: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
    decreaseEnabled: Boolean = true,
    increaseEnabled: Boolean = true
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StepperButton(Icons.Default.Remove, onDecrease, enabled = decreaseEnabled)  // ✅
                StepperButton(Icons.Default.Add, onIncrease, enabled = increaseEnabled)      // ✅
            }
        }
    }
}

@Composable
private fun StepperButton(icon: ImageVector, onClick: () -> Unit, enabled: Boolean = true) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                icon,
                null,
                tint = if (enabled) MaterialTheme.colorScheme.onSecondaryContainer
                else MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.38f),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun PreviewRow(
    label: String,
    volume: String,
    detail: String,
    isPrimary: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isPrimary) FontWeight.Bold else FontWeight.Normal,
                color = if (isPrimary) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Text(
            volume,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            ),
            color = if (isPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.width(16.dp))

        Surface(
            color = if (isPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(4.dp)
        ) {
            Text(
                detail,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                ),
                color = if (isPrimary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}