package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Flame
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Timer
import com.example.mymenuapp.domain.PlateCalculator
import com.example.mymenuapp.domain.WarmupRampCalculator
import com.example.mymenuapp.domain.WarmupStep
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogSecondaryButton
import com.example.mymenuapp.ui.components.IronLogSelectableRow
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform

internal const val WARMUP_DEFAULT_REST_SECONDS = 45

/** AP-38 Alt A: RD-R2-free warm-up guide; never writes to set_inputs or progression targets. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WarmupRampSheet(
    exerciseName: String,
    workingWeightKg: Double,
    barWeightKg: Double,
    incrementKg: Double = 2.5,
    availablePlatesKg: List<Double> = PlateCalculator.DEFAULT_PLATES_KG,
    checkedSteps: Set<Int>,
    onToggleStep: (Int) -> Unit,
    onStartWarmupRest: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val steps = remember(workingWeightKg, barWeightKg, incrementKg, availablePlatesKg) {
        WarmupRampCalculator.calculateRamp(
            workingWeightKg = workingWeightKg,
            barWeightKg = barWeightKg,
            incrementKg = incrementKg,
            availablePlatesKg = availablePlatesKg
        )
    }

    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        header = {
            IronLogSheetHeader(
                onClose = onDismiss,
                icon = Lucide.Flame,
                subtitle = if (workingWeightKg > 0.0) {
                    "$exerciseName · Target ${formatWeight(workingWeightKg)} kg"
                } else {
                    exerciseName
                },
                closeContentDescription = "Close warm-up ramp"
            ) {
                Text("Warm-up ramp")
            }
        },
        footer = {
            if (steps.isNotEmpty()) {
                IronLogSecondaryButton(
                    text = "${WARMUP_DEFAULT_REST_SECONDS}s rest",
                    icon = Lucide.Timer,
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onStartWarmupRest(WARMUP_DEFAULT_REST_SECONDS)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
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
    ) {
        if (steps.isEmpty()) {
            EmptyStateCompact(
                title = "No warm-up needed",
                subtitle = "Set a working weight above ${formatWeight(barWeightKg)} kg to generate ramp-up sets.",
                icon = Lucide.Flame
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Checklist only — warm-ups do not affect working sets or volume.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                steps.forEach { step ->
                    val isChecked = step.stepNumber in checkedSteps
                    IronLogSelectableRow(
                        selected = isChecked,
                        onClick = { onToggleStep(step.stepNumber) },
                        role = Role.Checkbox,
                        supportingText = warmupStepPlateLabel(step, barWeightKg),
                        modifier = Modifier.heightIn(min = 56.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${formatWeight(step.weightKg)} kg × ${step.reps}",
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (step.percentOfWorking == 0) "Bar" else "${step.percentOfWorking}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun warmupStepPlateLabel(step: WarmupStep, barWeightKg: Double): String {
    if (barWeightKg <= 0.0) return "Warm-up set ${step.stepNumber}"
    if (step.plates.perSideKg.isEmpty()) return "Empty bar (${formatWeight(barWeightKg)} kg)"
    val perSide = formatWeight((step.weightKg - barWeightKg) / 2.0)
    val grouped = step.plates.perSideKg.groupBy { it }.map { (p, list) ->
        if (list.size > 1) "${list.size} × ${formatWeight(p)}" else formatWeight(p)
    }.joinToString(" + ")
    return "$perSide kg/side: $grouped"
}
