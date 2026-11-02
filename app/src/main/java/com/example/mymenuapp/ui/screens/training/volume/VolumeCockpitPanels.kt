package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.volume.Supplier
import com.example.mymenuapp.ui.components.IndustrialStepperCard
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogSheetFooter
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.composables.icons.lucide.CircleHelp
import com.composables.icons.lucide.Dumbbell
import com.composables.icons.lucide.Lucide

@Composable
internal fun TargetCalculationInfoDialog(onDismiss: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        confirmButton = {
            IronLogPrimaryButton(
                text = "Got it",
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onDismiss()
                }
            )
        },
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.CircleHelp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        title = {
            Text(
                text = "Volume target calculation",
                fontWeight = FontWeight(650),
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Targets scale your weekly baselines by the active block and rotation schedule, then round to whole sets per rotation (2–36 per muscle):",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Target = Baseline × Block\u00A0Multiplier × Rotation\u00A0Factor",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight(650)),
                    color = MaterialTheme.colorScheme.primary
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val bullets = listOf(
                        "Baseline" to "Configured per muscle under Baselines; the stepper edits this baseline.",
                        "Block multiplier" to "Progression intensity based on current cycle week.",
                        "Rotation factor" to "Accounts for training vs. rest days in your split.",
                        "Band" to "In band means the planned sets are within ±20% of the target, with each edge rounded outward; every row names its status: In band, Above band or Under band.",
                        "Total targets" to "The sum of the per-muscle targets listed in the ledger."
                    )
                    bullets.forEach { (label, desc) ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "• ",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(fontWeight = FontWeight(650))) {
                                        append(label)
                                        append(": ")
                                    }
                                    append(desc)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SupplierSetEditorSheet(
    supplier: Supplier,
    onUpdateSets: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var currentSets by remember(supplier) { mutableIntStateOf(supplier.countedSets) }
    val haptic = LocalHapticFeedback.current

    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        header = {
            IronLogSheetHeader(
                onClose = onDismiss,
                icon = Lucide.Dumbbell,
                subtitle = supplier.dayName,
                closeContentDescription = "Close set editor"
            ) {
                Text(
                    text = supplier.exerciseName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        footer = {
            IronLogSheetFooter(
                primaryText = "Done",
                onPrimaryClick = {
                    haptic.perform(TouchRole.COMMIT)
                    onDismiss()
                }
            )
        }
    ) {
        Spacer(Modifier.height(16.dp))
        IndustrialStepperCard(
            label = "Planned sets",
            value = currentSets.toString(),
            onDecrease = {
                if (currentSets > 1) {
                    currentSets--
                    onUpdateSets(currentSets)
                }
            },
            onIncrease = {
                currentSets++
                onUpdateSets(currentSets)
            },
            decreaseEnabled = currentSets > 1
        )
    }
}

internal const val DELOAD_NOT_COUNTED = "Deload week — sets under RPE 7 are not counted"

internal const val NO_COUNTED_SETS = "No counted sets this week"

/** #77: planlagte sæt følger blokkens back-offs, ikke volumenfaktoren. */
internal const val PLANNED_SETS_NOTE = "Planned sets follow back-offs, not the multiplier"

/** Forklaringen bag en uge uden tællede sæt; skjulte muskler forklares af ledgerens tomtilstand. */
internal fun weekCountNote(block: BlockType, hasTargets: Boolean, countedTargets: Int, hasError: Boolean): String? = when {
    hasError || !hasTargets -> null
    block == BlockType.DELOAD -> DELOAD_NOT_COUNTED
    countedTargets == 0 -> NO_COUNTED_SETS
    else -> null
}
