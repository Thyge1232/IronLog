package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CircleHelp
import com.composables.icons.lucide.Dumbbell
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Moon
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.volume.LedgerRow
import com.example.mymenuapp.domain.volume.Supplier
import com.example.mymenuapp.domain.volume.VolumeRowStatus
import com.example.mymenuapp.ui.components.IndustrialStepperCard
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogSheetFooter
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.components.formatMultiplier
import com.example.mymenuapp.ui.theme.DialogContainer
import com.example.mymenuapp.ui.theme.DialogShape
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SheetSectionContainer
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.theme.signalPalette

internal data class TargetCalculationExample(
    val muscleName: String,
    val baseline: Int,
    val blockMultiplier: Float,
    val rotationDays: Int,
    val target: Int
)

internal fun targetCalculationExample(
    rows: List<LedgerRow>,
    blockMultiplier: Float,
    rotationDays: Int
): TargetCalculationExample? {
    val row = rows.firstOrNull { it.planned > 0 } ?: rows.firstOrNull() ?: return null
    return TargetCalculationExample(
        muscleName = row.muscle.displayName(),
        baseline = row.baseline,
        blockMultiplier = blockMultiplier,
        rotationDays = rotationDays,
        target = row.chain.target
    )
}

internal fun targetCalculationExampleText(example: TargetCalculationExample): String {
    val unit = if (example.target == 1) "set" else "sets"
    return "${example.muscleName}: ${example.baseline} × ${formatMultiplier(example.blockMultiplier)} × " +
        "(${example.rotationDays}÷7) = ${example.target} $unit"
}

@Composable
internal fun TargetCalculationInfoDialog(
    onDismiss: () -> Unit,
    example: TargetCalculationExample? = null
) {
    val haptic = LocalHapticFeedback.current
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DialogShape,
        containerColor = DialogContainer,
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
                if (example != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Your current numbers",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = targetCalculationExampleText(example),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight(650)),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Text(
                    text = "Target = Baseline × Block\u00A0Multiplier × Rotation\u00A0Factor",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight(650)),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // UX-038: tre linjer — hvad de tre faktorer er, ikke flere navne for det samme.
                    val bullets = listOf(
                        "Baseline" to "Sets per week per muscle, set under Baselines.",
                        "Block" to "Volume ±% for the selected cycle week.",
                        "Rotation" to "Scales with the rotation length (days ÷ 7)."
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
                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = PLANNED_SETS_NOTE,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}

internal fun supplierMuscleSummary(
    muscleName: String,
    initialPlanned: Int,
    livePlanned: Int,
    target: Int,
    status: VolumeRowStatus
): String {
    val setsText = if (initialPlanned != livePlanned) "$initialPlanned → $livePlanned" else "$livePlanned"
    return if (target > 0) {
        "$muscleName: $setsText / $target sets · ${volumeStatusWord(status)}"
    } else {
        val unit = if (livePlanned == 1) "set" else "sets"
        "$muscleName: $setsText $unit"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SupplierSetEditorSheet(
    supplier: Supplier,
    onUpdateSets: (Int) -> Unit,
    onDismiss: () -> Unit,
    muscleRow: LedgerRow? = null,
    initialMusclePlanned: Int = muscleRow?.planned ?: 0
) {
    val currentSets = supplier.countedSets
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
        if (muscleRow != null) {
            val summaryColor = if (muscleRow.chain.target > 0 && muscleRow.status == VolumeRowStatus.OVER) {
                signalPalette(
                    volumeOvershootRole(muscleRow.status, muscleRow.planned, muscleRow.chain.target)
                ).base
            } else {
                MaterialTheme.colorScheme.onSurface
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = SheetSectionContainer,
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = supplierMuscleSummary(
                            muscleName = muscleRow.muscle.displayName(),
                            initialPlanned = initialMusclePlanned,
                            livePlanned = muscleRow.planned,
                            target = muscleRow.chain.target,
                            status = muscleRow.status
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight(650)),
                        color = summaryColor
                    )
                    VolumeBar(row = muscleRow)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        IndustrialStepperCard(
            label = "Planned sets",
            value = currentSets.toString(),
            onDecrease = {
                if (currentSets > 1) {
                    onUpdateSets(currentSets - 1)
                }
            },
            onIncrease = {
                onUpdateSets(currentSets + 1)
            },
            decreaseEnabled = currentSets > 1
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
internal fun DeloadRecoveryBanner(modifier: Modifier = Modifier) {
    LedgerTile(
        shape = ledgerTileShape(isFirst = true, isLast = true),
        modifier = modifier.padding(horizontal = ScreenPadding)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.Moon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Recovery week",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight(650)),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = DELOAD_NOT_COUNTED,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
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
