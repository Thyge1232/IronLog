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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.WeekConfig
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.domain.volume.stripCode
import com.example.mymenuapp.ui.components.IndustrialStepperCard
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogSheetFooter
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.monoDigits
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.screens.training.log.ProgramPeriodization
import com.example.mymenuapp.ui.theme.CardShadowElevation
import com.example.mymenuapp.ui.theme.ControlBorder
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.IronLogCompactShape
import com.example.mymenuapp.ui.theme.IronLogSheetSubtitle
import com.example.mymenuapp.ui.theme.SheetContainer
import com.example.mymenuapp.ui.theme.SheetSectionContainer
import com.example.mymenuapp.ui.theme.SheetSectionShape
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.blockAccent
import com.example.mymenuapp.ui.theme.blockAccentContent
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.theme.signalPalette
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

/** Blokuge-data til Block default-kortet; udelades når kalderen ikke har blokken ved hånden. */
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
                subtitle = listOfNotNull(exerciseName, equipment, dayName)
                    .filter { it.isNotBlank() }
                    .joinToString(" · "),
                closeContentDescription = "Close progression"
            ) {
                Text(
                    "Progression",
                    modifier = Modifier.semantics { heading() }
                )
            }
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
                .padding(top = 8.dp)
        ) {
            GroupLabel("FOLLOWS THE BLOCK")
            BlockDefaultCard(
                selected = currentPreset == ProgressionPreset.BLOCK_DEFAULT,
                preview = blockPreview,
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    selectOrConfirm(ProgressionPreset.BLOCK_DEFAULT)
                }
            )
            Spacer(Modifier.height(16.dp))
            GroupLabel("FIXED SCHEME · IGNORES THE BLOCK")
            FixedSchemeGroup(
                currentPreset = currentPreset,
                minReps = minReps,
                maxReps = maxReps,
                onRangeChange = onDoubleProgressionRange,
                onPick = selectOrConfirm,
                onOpenCustom = onOpenCustom
            )
            Text(
                "Changes save as you pick.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 16.dp)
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
private fun GroupLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun SelectionDot(selected: Boolean) {
    Box(
        modifier = Modifier
            .size(20.dp)
            .border(
                width = if (selected) 6.dp else 2.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                shape = CircleShape
            )
    )
}

@Composable
private fun SelectedChip() {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = IronLogCompactShape
    ) {
        Text(
            text = "Selected",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun BlockDefaultCard(
    selected: Boolean,
    preview: BlockDefaultPreview?,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SheetSectionShape)
            .background(SheetSectionContainer)
            .then(if (selected) Modifier.border(2.dp, colors.primary, SheetSectionShape) else Modifier)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SelectionDot(selected)
            Text(
                text = "Block default",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.weight(1f)
            )
            if (selected) SelectedChip()
        }
        Text(
            text = "RPE and back-offs change with the week. Weight goes up when the top set hits reps and RPE.",
            style = IronLogSheetSubtitle,
            color = colors.onSurfaceVariant
        )
        if (preview != null) {
            BlockDefaultMetrics(preview)
        }
    }
}

@Composable
private fun BlockDefaultMetrics(preview: BlockDefaultPreview) {
    val config = remember(preview.blockType, preview.weekInBlock) {
        preview.blockType.weekConfig(preview.weekInBlock)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(SheetContainer)
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Metric(
            label = "This week",
            value = "${preview.blockType.stripCode} ${preview.weekInBlock}/${preview.blockType.maxWeeks}",
            valueStyle = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.weight(1f)
        )
        Metric(
            label = "Top set",
            value = "${preview.topSetReps} @ ${"%.1f".format(Locale.US, preview.topSetRpe)}",
            modifier = Modifier.weight(1f)
        )
        Metric(
            label = "Back-offs",
            value = backoffLabel(config),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun Metric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueStyle: TextStyle = MaterialTheme.typography.labelLarge.copy(
        fontFamily = DataFontFamily,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum"
    )
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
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
        "${config.backoffSets} × ${(config.backoffPercent * 100).roundToInt()} %"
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
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = SheetSectionShape,
        color = SheetSectionContainer,
        shadowElevation = CardShadowElevation
    ) {
        Column {
            FixedSchemeRow(
                title = "HIT",
                description = "Top set @ RPE 9 · 2 back-offs at −15 %",
                selected = currentPreset == ProgressionPreset.HIT_STANDARD,
                showDivider = false,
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
                }
            )
            if (currentPreset == ProgressionPreset.DOUBLE_PROGRESSION) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 32.dp, end = 12.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IndustrialStepperCard(
                        label = "Min reps",
                        value = minReps.toString(),
                        onDecrease = { onRangeChange(minReps - 1, maxReps) },
                        onIncrease = { onRangeChange(minReps + 1, maxReps) },
                        modifier = Modifier.weight(1f),
                        decreaseEnabled = minReps > 1,
                        increaseEnabled = minReps < maxReps
                    )
                    IndustrialStepperCard(
                        label = "Max reps",
                        value = maxReps.toString(),
                        onDecrease = { onRangeChange(minReps, maxReps - 1) },
                        onIncrease = { onRangeChange(minReps, maxReps + 1) },
                        modifier = Modifier.weight(1f),
                        decreaseEnabled = maxReps > minReps,
                        increaseEnabled = maxReps < 30
                    )
                }
            }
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
                onClick = onOpenCustom
            )
        }
    }
}

@Composable
private fun FixedSchemeRow(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    showDivider: Boolean = true
) {
    Column {
        if (showDivider) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .heightIn(min = 60.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SelectionDot(selected)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                    "Progression is set per exercise, in its row menu.",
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
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    IronLogPrimaryButton(
                        text = advanceLabel(current),
                        onClick = {
                            haptic.perform(TouchRole.COMMIT)
                            onAdvance()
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
}

private fun advanceLabel(current: ProgramPeriodization): String =
    if (current.isLastWeekInBlock) {
        "Advance to ${current.nextBlockType.displayName} week 1"
    } else {
        "Advance to week ${current.nextWeekInBlock}"
    }

private fun followsBlockText(summary: BlockSyncSummary): String {
    val names = summary.syncedExerciseNames.filter { it.isNotBlank() }
    val scope = when {
        summary.syncedCount <= 0 -> "0 of ${summary.totalCount} exercises on ${summary.dayName}"
        names.isEmpty() -> "${summary.syncedCount} of ${summary.totalCount} exercises on ${summary.dayName}"
        else -> "${summary.syncedCount} of ${summary.totalCount} exercises on ${summary.dayName} " +
            "(${names.joinToString(", ")})"
    }
    return "Follows the block: $scope. Exercises on HIT, Straight sets or Manual keep their own scheme."
}

@Composable
private fun PeriodizationBand(current: ProgramPeriodization) {
    val currentIndex = remember(current.blockType, current.weekInBlock) {
        CyclePlan.currentWeekIndex(current.blockType, current.weekInBlock)
    }
    val description = remember(current.blockType, current.weekInBlock) {
        val blocks = CyclePlan.BLOCK_ORDER.joinToString(", ") { "${it.displayName} ${it.maxWeeks} weeks" }
        "Cycle: $blocks. Now in ${current.blockType.displayName} week ${current.weekInBlock}."
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            CyclePlan.cycle.forEachIndexed { index, cycleWeek ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(IronLogCompactShape)
                        .background(blockAccent(cycleWeek.block))
                        .then(
                            if (index == currentIndex) {
                                Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, IronLogCompactShape)
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = cycleWeek.weekInBlock.toString(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = DataFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = blockAccentContent(),
                        maxLines = 1
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            CyclePlan.BLOCK_ORDER.forEach { block ->
                Text(
                    text = if (block == BlockType.DELOAD) "Del." else block.displayName,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(block.maxWeeks.toFloat())
                )
            }
        }
    }
}

@Composable
private fun NowNextCard(current: ProgramPeriodization) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = SheetSectionShape,
        color = SheetSectionContainer,
        shadowElevation = CardShadowElevation
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PeriodizationDetail(
                label = "Now · ${current.blockType.displayName} week ${current.weekInBlock}",
                config = current.weekConfig,
                labelColor = MaterialTheme.colorScheme.onSurface
            )
            PeriodizationDetail(
                label = "Next · ${current.nextBlockType.displayName} week ${current.nextWeekInBlock}",
                config = current.nextBlockType.weekConfig(current.nextWeekInBlock),
                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PeriodizationDetail(
    label: String,
    config: WeekConfig,
    labelColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = labelColor
        )
        val valueStyle = MaterialTheme.typography.titleMedium.copy(
            fontFamily = DataFontFamily,
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = "tnum"
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Metric(
                label = "Volume target",
                value = "×${"%.2f".format(Locale.US, config.volumeMultiplier)}",
                valueStyle = valueStyle,
                modifier = Modifier.weight(1f)
            )
            Metric(
                label = "Top-set RPE",
                value = "%.1f".format(Locale.US, config.baseRpe),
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
                                        Text(type.displayName, fontWeight = FontWeight.Bold)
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
                value = "%.1f".format(Locale.US, previewConfig.baseRpe),
                isPrimary = true
            )
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            PreviewRow(
                label = "Volume",
                value = "${(previewConfig.volumeMultiplier * 100).roundToInt()}% (${previewConfig.volumeMultiplier}×)",
                isPrimary = false
            )
            Text(
                text = if (blockType == BlockType.DELOAD) "50% volume multiplier · 0 back-offs · recovery week"
                else "${(previewConfig.volumeMultiplier * 100).roundToInt()}% volume multiplier (${previewConfig.volumeMultiplier}× baseline)",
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
                            "@ −${((1 - previewConfig.backoffPercent) * 100).roundToInt()}% (${(previewConfig.backoffPercent * 100).roundToInt()}% load)",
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
            fontWeight = if (isPrimary) FontWeight.Bold else FontWeight.Normal,
            color = if (isPrimary) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )

        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = IronLogCompactShape
        ) {
            Text(
                monoDigits(value),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}
