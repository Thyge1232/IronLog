package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.WeekConfig
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.ui.components.IndustrialStepperCard
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogSheetFooter
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.formatMultiplier
import com.example.mymenuapp.ui.components.formatPercent
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatRpeTarget
import com.example.mymenuapp.ui.components.fmtInc
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.screens.training.log.ProgramPeriodization
import com.example.mymenuapp.ui.theme.CardShadowElevation
import com.example.mymenuapp.ui.theme.ControlBorder
import com.example.mymenuapp.ui.theme.IronLogCompactShape
import com.example.mymenuapp.ui.theme.IronLogSheetSubtitle
import com.example.mymenuapp.ui.theme.SheetContainer
import com.example.mymenuapp.ui.theme.SheetSectionShape
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.theme.signalPalette
import kotlinx.coroutines.delay

/** Blokuge-data til Block sync-kortet; udelades når kalderen ikke har blokken ved hånden. */
@Immutable
data class BlockDefaultPreview(
    val blockType: BlockType,
    val weekInBlock: Int,
    val topSetReps: String,
    val topSetRpe: Float
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProgressionStrategySheet(
    currentPreset: ProgressionPreset,
    exerciseName: String,
    onSelectPreset: (ProgressionPreset) -> Unit,
    onOpenCustom: () -> Unit,
    onDismiss: () -> Unit,
    equipment: String? = null,
    dayName: String? = null,
    blockPreview: BlockDefaultPreview? = null,
    incrementKg: Float? = null,
    minReps: Int = 8,
    maxReps: Int = 12,
    onDoubleProgressionRange: (Int, Int) -> Unit = { _, _ -> }
) {
    val haptic = LocalHapticFeedback.current
    var pendingOverwrite by remember { mutableStateOf<ProgressionPreset?>(null) }
    val selectOrConfirm: (ProgressionPreset) -> Unit = { target ->
        if (currentPreset == ProgressionPreset.CUSTOM && target != ProgressionPreset.CUSTOM) {
            pendingOverwrite = target
        } else {
            onSelectPreset(target)
        }
    }
    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        header = {
            IronLogSheetHeader(
                onClose = {
                    haptic.perform(TouchRole.TICK)
                    onDismiss()
                },
                closeContentDescription = "Close progression"
            ) {
                Column {
                    Text(
                        "Progression",
                        modifier = Modifier.semantics { heading() }
                    )
                    SheetContextLines(
                        listOfNotNull(exerciseName, equipment)
                            .filter { it.isNotBlank() }
                            .joinToString(" · "),
                        dayName
                    )
                }
            }
        },
        footer = {
            Text(
                "Changes save as you pick.",
                style = IronLogSheetSubtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
    ) {
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(scrollState)
                .scrollAwareFadeEdgesVertical(
                    color = SheetContainer,
                    canScrollUp = scrollState.canScrollBackward,
                    canScrollDown = scrollState.canScrollForward
                )
                .padding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetGroupLabel("Follows the block")
            BlockDefaultCard(
                selected = currentPreset == ProgressionPreset.BLOCK_DEFAULT,
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    selectOrConfirm(ProgressionPreset.BLOCK_DEFAULT)
                }
            )
            if (blockPreview != null) {
                BlockDefaultMetrics(blockPreview, incrementKg)
            }
            SheetGroupLabel("Fixed scheme · ignores the block")
            FixedSchemeGroup(
                currentPreset = currentPreset,
                minReps = minReps,
                maxReps = maxReps,
                onRangeChange = onDoubleProgressionRange,
                onPick = selectOrConfirm,
                onOpenCustom = onOpenCustom
            )
            if (pendingOverwrite != null) {
                IronLogConfirmDialog(
                    title = "Overwrite custom strategy?",
                    body = "Replaces custom RPE, reps, and back-offs with preset values.",
                    confirmLabel = "Overwrite",
                    onConfirm = {
                        val t = pendingOverwrite
                        pendingOverwrite = null
                        if (t != null) onSelectPreset(t)
                    },
                    onDismiss = { pendingOverwrite = null }
                )
            }
        }
    }
}

@Composable
internal fun SheetGroupLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

// Dag og udstyr står på hver sin linje, aldrig "·"-delt (docs/redesign/ux-review-register.md UX-06).
@Composable
internal fun SheetContextLines(vararg lines: String?) {
    val visible = lines.filterNotNull().filter { it.isNotBlank() }
    if (visible.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        visible.forEach { line ->
            Text(
                text = line,
                style = IronLogSheetSubtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SelectionRing(selected: Boolean) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(32.dp)
            .border(
                width = 2.dp,
                color = if (selected) colors.primary else colors.outline,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(colors.primary)
            )
        }
    }
}

@Composable
private fun BlockDefaultCard(
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = SheetSectionShape,
        color = if (selected) colors.secondaryContainer else colors.surfaceContainerHighest,
        shadowElevation = CardShadowElevation
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .heightIn(min = 64.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SelectionRing(selected)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = ProgressionPreset.BLOCK_DEFAULT.tagLabel(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(
                    text = "RPE and back-offs change with the week. Weight goes up when the top set hits reps and RPE. With 1 set you get only the top set, no back-offs.",
                    style = IronLogSheetSubtitle,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

// Read-only stribe, ikke en vælger: ingen flade eller skygge som de klikbare rækker (B13-04).
@Composable
private fun BlockDefaultMetrics(preview: BlockDefaultPreview, incrementKg: Float?) {
    val config = remember(preview.blockType, preview.weekInBlock) {
        preview.blockType.weekConfig(preview.weekInBlock)
    }
    val valueStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight(650))
    val hairline = MaterialTheme.colorScheme.outlineVariant
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = 1.dp, color = hairline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Metric(
                label = "This week",
                value = "Week ${preview.weekInBlock} of ${preview.blockType.maxWeeks}",
                valueStyle = valueStyle,
                modifier = Modifier.weight(1f)
            )
            Metric(
                label = "Top set",
                value = "${preview.topSetReps} ${formatRpeTarget(preview.topSetRpe)}",
                valueStyle = valueStyle,
                modifier = Modifier.weight(1f)
            )
            Metric(
                label = "Back-offs",
                value = backoffLabel(config),
                valueStyle = valueStyle,
                modifier = Modifier.weight(1f)
            )
        }
        if (incrementKg != null && incrementKg > 0f) {
            Text(
                text = incrementLabel(incrementKg),
                style = IronLogSheetSubtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
        }
        HorizontalDivider(thickness = 1.dp, color = hairline)
    }
}

/** Vægtspringet pr. progressionstrin — strategyens `smallestIncrementKg` (R4:UX-008). */
internal fun incrementLabel(incrementKg: Float): String = "Increment +${fmtInc(incrementKg)} kg"

@Composable
private fun Metric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueStyle: TextStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight(650))
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = value,
            style = valueStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun backoffLabel(config: WeekConfig): String =
    if (config.backoffSets > 0) {
        "${config.backoffSets} × ${formatPercent(config.backoffPercent * 100)}"
    } else {
        "—"
    }

@Composable
private fun FixedSchemeGroup(
    currentPreset: ProgressionPreset,
    minReps: Int,
    maxReps: Int,
    onRangeChange: (Int, Int) -> Unit,
    onPick: (ProgressionPreset) -> Unit,
    onOpenCustom: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FixedSchemeRow(
            title = "HIT Standard",
            description = "Top set @ RPE 9 · 2 back-offs at −15%",
            selected = currentPreset == ProgressionPreset.HIT_STANDARD,
            onClick = {
                haptic.perform(TouchRole.TICK)
                onPick(ProgressionPreset.HIT_STANDARD)
            }
        )
        FixedSchemeRow(
            title = "Straight sets",
            description = "All sets @ target RPE · no back-offs",
            selected = currentPreset == ProgressionPreset.STRAIGHT_SETS,
            onClick = {
                haptic.perform(TouchRole.TICK)
                onPick(ProgressionPreset.STRAIGHT_SETS)
            }
        )
        FixedSchemeRow(
            title = "Double progression",
            description = "Reps $minReps–$maxReps · add weight at the top",
            selected = currentPreset == ProgressionPreset.DOUBLE_PROGRESSION,
            onClick = {
                haptic.perform(TouchRole.TICK)
                onPick(ProgressionPreset.DOUBLE_PROGRESSION)
            },
            content = if (currentPreset == ProgressionPreset.DOUBLE_PROGRESSION) {
                {
                    // To kort à 2×48dp knapper kan ikke dele 360dp; stablet får hvert kort 276dp.
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 32.dp, end = 12.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IndustrialStepperCard(
                            label = "Min reps",
                            value = minReps.toString(),
                            onDecrease = { onRangeChange(minReps - 1, maxReps) },
                            onIncrease = { onRangeChange(minReps + 1, maxReps) },
                            modifier = Modifier.fillMaxWidth(),
                            decreaseEnabled = minReps > 1,
                            increaseEnabled = minReps < maxReps
                        )
                        IndustrialStepperCard(
                            label = "Max reps",
                            value = maxReps.toString(),
                            onDecrease = { onRangeChange(minReps, maxReps - 1) },
                            onIncrease = { onRangeChange(minReps, maxReps + 1) },
                            modifier = Modifier.fillMaxWidth(),
                            decreaseEnabled = maxReps > minReps,
                            increaseEnabled = maxReps < 30
                        )
                    }
                }
            } else {
                null
            }
        )
        FixedSchemeRow(
            title = "Manual",
            description = "Fixed weight and reps · no automatic change",
            selected = currentPreset == ProgressionPreset.NONE,
            onClick = {
                haptic.perform(TouchRole.TICK)
                onPick(ProgressionPreset.NONE)
            }
        )
        FixedSchemeRow(
            title = "Custom…",
            description = "Your own RPE, reps and back-offs",
            selected = currentPreset == ProgressionPreset.CUSTOM,
            onClick = onOpenCustom,
            showChevron = true
        )
    }
}

@Composable
private fun FixedSchemeRow(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    showChevron: Boolean = false,
    content: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = SheetSectionShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shadowElevation = CardShadowElevation
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SelectionRing(selected)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = description,
                        style = IronLogSheetSubtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (showChevron) {
                    Icon(
                        imageVector = Lucide.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            content?.invoke()
        }
    }
}

/** Antal øvelser på dagens program, der følger blokken; udelades når kalderen ikke har dagene. */
@Immutable
data class BlockSyncSummary(
    val syncedCount: Int,
    val totalCount: Int,
    val dayName: String,
    val syncedExerciseNames: List<String> = emptyList()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgramPeriodizationSheet(
    current: ProgramPeriodization,
    onDismiss: () -> Unit,
    onSave: (BlockType, String, Int) -> Unit,
    onAdvance: () -> Unit = {},
    followsBlock: BlockSyncSummary? = null
) {
    var editing by remember { mutableStateOf(false) }
    var selectedBlockType by remember { mutableStateOf(current.blockType) }
    var week by remember { mutableIntStateOf(current.weekInBlock) }
    var showAdvanceDialog by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    var showClampMessage by remember { mutableStateOf(false) }
    LaunchedEffect(selectedBlockType) {
        val clamped = week.coerceIn(1, selectedBlockType.maxWeeks)
        if (clamped != week) {
            week = clamped
            showClampMessage = true
        }
    }
    val editorFooter: (@Composable RowScope.() -> Unit)? = if (editing) {
        {
            IronLogSheetFooter(
                primaryText = "Apply block",
                onPrimaryClick = {
                    haptic.perform(TouchRole.COMMIT)
                    onSave(selectedBlockType, current.progressionScheme, week)
                },
                secondaryText = "Cancel",
                onSecondaryClick = {
                    haptic.perform(TouchRole.TICK)
                    selectedBlockType = current.blockType
                    week = current.weekInBlock
                    editing = false
                }
            )
        }
    } else {
        null
    }
    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        header = {
            IronLogSheetHeader(
                onClose = {
                    haptic.perform(TouchRole.TICK)
                    onDismiss()
                },
                subtitle = listOfNotNull(
                    current.programName.takeIf { it.isNotBlank() },
                    "cycle of ${CyclePlan.cycle.size} weeks"
                ).joinToString(" · "),
                closeContentDescription = "Close periodization"
            ) {
                Text(
                    "Periodization",
                    modifier = Modifier.semantics { heading() }
                )
            }
        },
        footer = editorFooter
    ) {
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(scrollState)
                .scrollAwareFadeEdgesVertical(
                    color = SheetContainer,
                    canScrollUp = scrollState.canScrollBackward,
                    canScrollDown = scrollState.canScrollForward
                )
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (editing) {
                BlockEditor(
                    selectedBlockType = selectedBlockType,
                    onSelectBlockType = { type ->
                        selectedBlockType = type
                        haptic.perform(TouchRole.TICK)
                    },
                    week = week,
                    onDecreaseWeek = {
                        week = (week - 1).coerceAtLeast(1)
                        haptic.perform(TouchRole.TICK)
                    },
                    onIncreaseWeek = {
                        week = (week + 1).coerceIn(1, selectedBlockType.maxWeeks)
                        haptic.perform(TouchRole.TICK)
                    }
                )
                AnimatedVisibility(
                    visible = showClampMessage,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Text(
                        "Week adjusted to ${selectedBlockType.maxWeeks} (max for ${selectedBlockType.displayName})",
                        style = MaterialTheme.typography.labelSmall,
                        color = signalPalette(SignalRole.WARNING).onTint,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                LaunchedEffect(showClampMessage) {
                    if (showClampMessage) {
                        delay(3000)
                        showClampMessage = false
                    }
                }
                Text(
                    "Progression is set per exercise, on its Progression row.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp)
                )
                WeekPreview(
                    blockType = selectedBlockType,
                    week = week
                )
            } else {
                PeriodizationBand(current)
                NowNextCard(current)
                if (followsBlock != null) {
                    Text(
                        text = followsBlockText(followsBlock),
                        style = IronLogSheetSubtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    IronLogPrimaryButton(
                        text = advanceLabel(current),
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            showAdvanceDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = SheetSectionShape
                    )
                    IronLogTertiaryButton(
                        text = "Change block or week…",
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            editing = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = SheetSectionShape,
                        border = BorderStroke(1.dp, ControlBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.Transparent,
                            contentColor = TextBlue
                        )
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
    if (showAdvanceDialog) {
        AdvancePeriodizationDialog(
            current = current,
            onConfirm = {
                showAdvanceDialog = false
                onAdvance()
            },
            onDismiss = {
                showAdvanceDialog = false
            },
            onEdit = {
                showAdvanceDialog = false
                editing = true
            }
        )
    }
}

private fun followsBlockText(summary: BlockSyncSummary): String {
    val names = summary.syncedExerciseNames.filter { it.isNotBlank() }
    val scope = when {
        summary.syncedCount <= 0 -> "0 of ${summary.totalCount} exercises on ${summary.dayName}"
        names.isEmpty() -> "${summary.syncedCount} of ${summary.totalCount} exercises on ${summary.dayName}"
        else -> "${summary.syncedCount} of ${summary.totalCount} exercises on ${summary.dayName} " +
            "(${names.joinToString(", ")})"
    }
    return "Only Block sync exercises change: $scope. HIT, Straight sets, Manual, Custom and " +
        "Double progression keep their own scheme."
}

@Composable
private fun PeriodizationBand(current: ProgramPeriodization) {
    val description = remember(current.blockType, current.weekInBlock) {
        val blocks = CyclePlan.BLOCK_ORDER.joinToString(", ") { "${it.displayName} ${it.maxWeeks} weeks" }
        "Cycle: $blocks. Now in ${current.blockType.displayName}, " +
            "Week ${current.weekInBlock} of ${current.blockType.maxWeeks}."
    }
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        CyclePlan.BLOCK_ORDER.forEachIndexed { index, block ->
            val active = block == current.blockType
            val shape = bandSegmentShape(index, CyclePlan.BLOCK_ORDER.size)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(shape)
                    .background(if (active) colors.secondaryContainer else Color.Transparent)
                    .then(if (active) Modifier else Modifier.border(1.dp, colors.outline, shape)),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (active) {
                        Icon(
                            imageVector = Lucide.Check,
                            contentDescription = null,
                            tint = colors.onSecondaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = block.bandLabel(),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) colors.onSecondaryContainer else colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// C1-Sheet-Periodization: pille-ender 20dp (halv højde) på striben, indersider 6dp.
private val BandEdgeCorner = CornerSize(20.dp)

private fun bandSegmentShape(index: Int, count: Int): RoundedCornerShape = when (index) {
    0 -> RoundedCornerShape(
        topStart = BandEdgeCorner,
        topEnd = IronLogCompactShape.topEnd,
        bottomEnd = IronLogCompactShape.bottomEnd,
        bottomStart = BandEdgeCorner
    )
    count - 1 -> RoundedCornerShape(
        topStart = IronLogCompactShape.topStart,
        topEnd = BandEdgeCorner,
        bottomEnd = BandEdgeCorner,
        bottomStart = IronLogCompactShape.bottomStart
    )
    else -> IronLogCompactShape
}

private fun BlockType.bandLabel(): String = when (this) {
    BlockType.ACCUMULATION -> "Accum."
    BlockType.INTENSIFICATION -> "Intens."
    BlockType.PEAK -> "Peak"
    BlockType.DELOAD -> "Deload"
}

@Composable
private fun NowNextCard(current: ProgramPeriodization) {
    val next = current.nextBlockType.weekConfig(current.nextWeekInBlock)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PeriodizationDetail(
            label = "Now: ${current.blockType.displayName}, " +
                "Week ${current.weekInBlock} of ${current.blockType.maxWeeks}",
            config = current.weekConfig
        )
        Text(
            text = "Next: ${current.nextBlockType.displayName}, " +
                "Week ${current.nextWeekInBlock} of ${current.nextBlockType.maxWeeks} · " +
                "×${formatMultiplier(next.volumeMultiplier)} · RPE ${formatRpe(next.baseRpe)} · " +
                backoffLabel(next),
            style = IronLogSheetSubtitle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
private fun PeriodizationDetail(
    label: String,
    config: WeekConfig
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = SheetSectionShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shadowElevation = CardShadowElevation
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            val valueStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight(650))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Metric(
                    label = "Volume target",
                    value = "×${formatMultiplier(config.volumeMultiplier)}",
                    valueStyle = valueStyle,
                    modifier = Modifier.weight(1f)
                )
                Metric(
                    label = "Top-set RPE",
                    value = formatRpe(config.baseRpe),
                    valueStyle = valueStyle,
                    modifier = Modifier.weight(1f)
                )
                Metric(
                    label = "Back-offs",
                    value = backoffLabel(config),
                    valueStyle = valueStyle,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BlockEditor(
    selectedBlockType: BlockType,
    onSelectBlockType: (BlockType) -> Unit,
    week: Int,
    onDecreaseWeek: () -> Unit,
    onIncreaseWeek: () -> Unit
) {
    IronLogSheetSection(title = "Block type") {
        Column(modifier = Modifier.padding(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BlockType.entries.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { type ->
                            IronLogFilterChip(
                                selected = selectedBlockType == type,
                                onClick = { onSelectBlockType(type) },
                                modifier = Modifier.weight(1f),
                                label = {
                                    Box(
                                        Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(type.displayName, fontWeight = FontWeight(650))
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
    IndustrialStepperCard(
        label = "Week in block",
        value = week.toString(),
        onDecrease = onDecreaseWeek,
        onIncrease = onIncreaseWeek,
        modifier = Modifier.fillMaxWidth(),
        decreaseEnabled = week > 1,
        increaseEnabled = week < selectedBlockType.maxWeeks
    )
}

@Composable
private fun WeekPreview(
    blockType: BlockType,
    week: Int
) {
    val previewConfig = blockType.weekConfig(week)
    IronLogSheetSection(title = "Week $week preview") {
        Column(modifier = Modifier.padding(16.dp)) {
            PreviewRow(
                label = "Target RPE",
                value = formatRpe(previewConfig.baseRpe),
                isPrimary = true
            )
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            PreviewRow(
                label = "Volume",
                value = "${formatPercent(previewConfig.volumeMultiplier * 100)} (${formatMultiplier(previewConfig.volumeMultiplier)}×)",
                isPrimary = false
            )
            Text(
                text = if (blockType == BlockType.DELOAD) "50% volume multiplier · 0 back-offs · recovery week"
                else "${formatPercent(previewConfig.volumeMultiplier * 100)} volume multiplier (${formatMultiplier(previewConfig.volumeMultiplier)}× baseline)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp)
            )
            if (previewConfig.backoffSets > 0) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                PreviewRow(
                    label = "Backoffs",
                    value = "${previewConfig.backoffSets} " +
                            "${if (previewConfig.backoffSets == 1) "backoff" else "backoffs"} " +
                            "−${formatPercent((1 - previewConfig.backoffPercent) * 100)} (${formatPercent(previewConfig.backoffPercent * 100)} load)",
                    isPrimary = false
                )
            }
        }
    }
}

@Composable
internal fun PreviewRow(
    label: String,
    value: String,
    isPrimary: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isPrimary) FontWeight(650) else FontWeight.Normal,
            color = if (isPrimary) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )

        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = IronLogCompactShape
        ) {
            Text(
                value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight(650)),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}
