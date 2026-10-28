package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.unit.sp
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.volume.CycleWeek
import com.example.mymenuapp.domain.volume.Supplier
import com.example.mymenuapp.ui.components.IndustrialStepperCard
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogSheetFooter
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.theme.DialogShape
import com.example.mymenuapp.ui.theme.IronLogHeroValue
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetContainer
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.theme.signalPalette
import com.composables.icons.lucide.CircleHelp
import com.composables.icons.lucide.Dumbbell
import com.composables.icons.lucide.Lucide

@Composable
internal fun TargetCalculationInfoDialog(onDismiss: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DialogShape,
        containerColor = SheetContainer,
        confirmButton = {
            TextButton(
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onDismiss()
                },
                modifier = Modifier.heightIn(min = SecondaryActionHeight)
            ) {
                Text("Close", fontWeight = FontWeight(650))
            }
        },
        icon = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.CircleHelp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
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
                    text = "Weekly muscle targets are computed from your baseline values scaled by the active training block and your rotation schedule, then rounded to whole sets (2–36 per muscle):",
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

/** Fase-badgen er information om blokken — ikke et valg. Der findes ingen valgt tilstand,
 *  så den bærer den neutrale flade og det neutrale indhold fra `DESIGN.md`; valgt-fladens
 *  blå `onPrimaryContainer` er forbeholdt en valgt chip (#34). */
internal data class BlockPhaseBadgeVisual(val container: Color, val content: Color)

@Composable
internal fun blockPhaseBadgeVisual(): BlockPhaseBadgeVisual = BlockPhaseBadgeVisual(
    container = MaterialTheme.colorScheme.surfaceContainerHigh,
    content = MaterialTheme.colorScheme.onSurfaceVariant
)

@Composable
private fun BlockPhaseBadge(label: String, modifier: Modifier = Modifier) {
    val visual = blockPhaseBadgeVisual()
    Surface(
        color = visual.container,
        contentColor = visual.content,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight(650)),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

/** KPI-badgen er kun SUCCESS ved præcis match; enhver afvigelse er NEUTRAL. */
internal fun kpiDiffRole(diff: Int): SignalRole =
    if (diff == 0) SignalRole.SUCCESS else SignalRole.NEUTRAL

@Composable
internal fun KpiDashboard(
    week: CycleWeek,
    delta: VolumeCockpitViewModel.DeltaLine?,
    totalPlanned: Int,
    totalTargets: Int,
    hasTargets: Boolean,
    isFirstWeek: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Block Status",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = week.block.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Week\u00A0${week.weekInBlock}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = "RPE\u00A0${formatRpe(week.baseRpe)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                if (week.block == BlockType.PEAK || week.block == BlockType.DELOAD) {
                    Spacer(Modifier.height(8.dp))
                    BlockPhaseBadge(label = if (week.block == BlockType.PEAK) "Taper" else "Deload")
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Planned / target",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                if (hasTargets && totalTargets > 0) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.semantics(mergeDescendants = true) {
                            contentDescription = "$totalPlanned of $totalTargets sets"
                        }
                    ) {
                        Text(
                            text = "$totalPlanned / $totalTargets",
                            style = IronLogHeroValue,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Visible,
                            autoSize = TextAutoSize.StepBased(
                                minFontSize = 14.sp,
                                maxFontSize = IronLogHeroValue.fontSize
                            ),
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "sets",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    val diff = totalPlanned - totalTargets
                    val role = kpiDiffRole(diff)
                    Surface(
                        // NEUTRAL-tint = surfaceVariant = kortets fyld i light (1,00:1).
                        color = if (role == SignalRole.NEUTRAL) MaterialTheme.colorScheme.surfaceContainerHigh else signalPalette(role).tint,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = kpiTargetDeltaLabel(diff),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight(650)),
                            color = signalPalette(role).onTint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (!isFirstWeek && delta != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = weekOneDeltaLabel(delta.setDelta),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                } else if (!hasTargets) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "All muscles hidden",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (week.block != BlockType.DELOAD) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "No counted sets this week",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                // Deload tæller 0 hårde sæt; forklaringen står i kortet, ikke kun i ledgeren (#76).
                if (week.block == BlockType.DELOAD && hasTargets) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = DELOAD_NOT_COUNTED,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

internal const val DELOAD_NOT_COUNTED = "Deload week — sets under RPE 7 are not counted"

/** Badgen er planlagt mod target — ikke en uge-til-uge-dom (R4:UX-010). */
internal fun kpiTargetDeltaLabel(diff: Int): String = when {
    diff == 0 -> "On target"
    diff > 0 -> "vs target +$diff"
    else -> "vs target −${-diff}"
}

/** Uge-til-uge-deltaet fra `DeltaLine.setDelta`; week 1-tallet alene var hypotetisk. */
internal fun weekOneDeltaLabel(setDelta: Int): String = when {
    setDelta == 0 -> "same as week 1"
    setDelta > 0 -> "+$setDelta sets vs week 1"
    else -> "−${-setDelta} sets vs week 1"
}
