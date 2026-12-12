package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Disc
import com.composables.icons.lucide.Lucide
import com.example.mymenuapp.domain.PlateBreakdown
import com.example.mymenuapp.domain.PlateCalculator
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.theme.ActionShape
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.InputShape
import com.example.mymenuapp.ui.theme.IronLogHeroValue
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlateCalculatorSheet(
    exerciseName: String,
    initialWeightKg: Double,
    barWeightKg: Double,
    availablePlatesKg: List<Double> = PlateCalculator.DEFAULT_PLATES_KG,
    onDismiss: () -> Unit,
    onApplyWeight: ((Double) -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    var targetWeightKg by rememberSaveable(initialWeightKg) {
        mutableDoubleStateOf(initialWeightKg.coerceAtLeast(barWeightKg))
    }
    val breakdown = remember(targetWeightKg, barWeightKg, availablePlatesKg) {
        PlateCalculator.calculate(targetWeightKg, barWeightKg, availablePlatesKg)
    }
    val perSideTotalKg = ((targetWeightKg - barWeightKg) / 2.0).coerceAtLeast(0.0)
    val smallestStep = availablePlatesKg.minOrNull()?.let { it * 2.0 } ?: 2.5

    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        header = {
            IronLogSheetHeader(
                onClose = onDismiss,
                icon = Lucide.Disc,
                subtitle = "$exerciseName · ${formatWeight(barWeightKg)} kg base",
                closeContentDescription = "Close plate calculator"
            ) {
                Text("Plate calculator")
            }
        },
        footer = {
            if (onApplyWeight != null) {
                IronLogPrimaryButton(
                    text = "Use ${formatWeight(targetWeightKg)} kg",
                    onClick = {
                        haptic.perform(TouchRole.COMMIT)
                        onApplyWeight(targetWeightKg)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    height = PrimaryActionHeight,
                    shape = PillShape
                )
            } else {
                IronLogPrimaryButton(
                    text = "Done",
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    height = PrimaryActionHeight,
                    shape = PillShape
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IronLogSheetSection(title = "Total load") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "${formatWeight(targetWeightKg)} kg",
                        style = IronLogHeroValue,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${formatWeight(perSideTotalKg)} kg per side",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(-10.0, -smallestStep, smallestStep, 10.0).forEach { delta ->
                            val label = if (delta > 0) "+${formatWeight(delta)}" else "−${formatWeight(-delta)}"
                            val next = (targetWeightKg + delta).coerceAtLeast(barWeightKg)
                            IronLogFilterChip(
                                selected = false,
                                onClick = {
                                    haptic.perform(TouchRole.TICK)
                                    targetWeightKg = next
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            IronLogSheetSection(title = "Per side breakdown") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PlateVisualBarbell(
                        barWeightKg = barWeightKg,
                        breakdown = breakdown
                    )
                    Text(
                        text = formatPlateBreakdownSummary(breakdown, targetWeightKg, barWeightKg),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (breakdown.remainderPerSideKg > 0.0) {
                        Text(
                            text = "Unmatched remainder: ${formatWeight(breakdown.remainderPerSideKg)} kg per side",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlateVisualBarbell(
    barWeightKg: Double,
    breakdown: PlateBreakdown
) {
    val platesDesc = breakdown.perSideKg.take(8)
    val description = if (platesDesc.isEmpty()) {
        "Barbell only, ${formatWeight(barWeightKg)} kilograms"
    } else {
        "Plates per side: " + platesDesc.joinToString(", ") { "${formatWeight(it)} kg" }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
            .clip(ActionShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(1.dp, CardHairline, ActionShape)
            .padding(horizontal = 12.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .width(56.dp)
                .height(12.dp)
                .background(MaterialTheme.colorScheme.outline, InputShape)
        )
        Spacer(Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .width(8.dp)
                .height(32.dp)
                .background(MaterialTheme.colorScheme.onSurfaceVariant, InputShape)
        )
        if (platesDesc.isEmpty()) {
            Spacer(Modifier.width(12.dp))
            Text(
                text = "No plates",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Spacer(Modifier.width(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                platesDesc.forEach { plateKg ->
                    PlateSleeveBlock(plateKg = plateKg)
                }
            }
        }
    }
}

@Composable
private fun PlateSleeveBlock(plateKg: Double) {
    val height: Dp = when {
        plateKg >= 25.0 -> 72.dp
        plateKg >= 20.0 -> 68.dp
        plateKg >= 15.0 -> 60.dp
        plateKg >= 10.0 -> 52.dp
        plateKg >= 5.0 -> 44.dp
        plateKg >= 2.5 -> 36.dp
        else -> 32.dp
    }
    val container = when {
        plateKg >= 25.0 -> MaterialTheme.colorScheme.errorContainer
        plateKg >= 20.0 -> MaterialTheme.colorScheme.primaryContainer
        plateKg >= 15.0 -> MaterialTheme.colorScheme.tertiaryContainer
        plateKg >= 10.0 -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val content = when {
        plateKg >= 25.0 -> MaterialTheme.colorScheme.onErrorContainer
        plateKg >= 20.0 -> MaterialTheme.colorScheme.onPrimaryContainer
        plateKg >= 15.0 -> MaterialTheme.colorScheme.onTertiaryContainer
        plateKg >= 10.0 -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
        shape = InputShape,
        color = container,
        modifier = Modifier.height(height)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = formatWeight(plateKg),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = content,
                maxLines = 1
            )
        }
    }
}

internal fun formatPlateBreakdownSummary(
    breakdown: PlateBreakdown,
    totalWeightKg: Double,
    barWeightKg: Double
): String {
    if (totalWeightKg <= barWeightKg || breakdown.perSideKg.isEmpty()) {
        return "Bar / base only (${formatWeight(barWeightKg)} kg)"
    }
    val grouped = breakdown.perSideKg.groupBy { it }.map { (plate, list) ->
        if (list.size > 1) "${list.size} × ${formatWeight(plate)} kg" else "${formatWeight(plate)} kg"
    }.joinToString(" + ")
    return "Each side: $grouped"
}
