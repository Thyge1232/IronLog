package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronUp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trash2
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.WeekConfig
import com.example.mymenuapp.ui.components.IncrementSelector
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.fmtInc
import com.example.mymenuapp.ui.components.formatPercent
import com.example.mymenuapp.ui.components.formatRpeTarget
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.theme.CardShadowElevation
import com.example.mymenuapp.ui.theme.IronLogSheetSubtitle
import com.example.mymenuapp.ui.theme.SelectedOutline
import com.example.mymenuapp.ui.theme.SheetContainer
import com.example.mymenuapp.ui.theme.SheetSectionShape
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import java.util.Locale
import kotlinx.serialization.json.Json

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
internal fun ProgressionSheet(
    currentPreset: ProgressionPreset,
    exerciseName: String,
    onSelectPreset: (ProgressionPreset) -> Unit,
    onDismiss: () -> Unit,
    equipment: String? = null,
    dayName: String? = null,
    blockPreview: BlockDefaultPreview? = null,
    incrementKg: Float? = null,
    minReps: Int = 8,
    maxReps: Int = 12,
    onDoubleProgressionRange: (Int, Int) -> Unit = { _, _ -> },
    onSelectIncrement: (Float) -> Unit = {},
    slot: ExerciseSlotDraft? = null,
    jsonParser: Json = rememberDefaultJson,
    initialCustomExpanded: Boolean = currentPreset.pickerChoice() == ProgressionPreset.CUSTOM,
    onSaveCustom: (newJson: String, newRpe: String, newReps: String, newIncrement: Float) -> Unit = { _, _, _, _ -> }
) {
    val haptic = LocalHapticFeedback.current
    var pendingOverwrite by remember { mutableStateOf<ProgressionPreset?>(null) }
    var customExpanded by rememberSaveable(currentPreset, initialCustomExpanded) {
        mutableStateOf(initialCustomExpanded || currentPreset.pickerChoice() == ProgressionPreset.CUSTOM)
    }

    val effectiveSlot = remember(slot, exerciseName, incrementKg, currentPreset) {
        slot ?: ExerciseSlotDraft(
            exerciseId = 0L,
            exerciseName = exerciseName,
            preferredIncrementKg = incrementKg?.takeIf { it > 0f } ?: 2.5f,
            progressionPreset = currentPreset
        )
    }
    val initialCustomStrategy = rememberSaveable(
        effectiveSlot.uiKey, effectiveSlot.progressionStrategyJson, effectiveSlot.rpe, effectiveSlot.reps,
        saver = RpeAutoSaver
    ) {
        initialCustomStrategyForSlot(effectiveSlot, effectiveSlot.progressionStrategyJson, jsonParser)
    }
    var customStrategy by rememberSaveable(
        effectiveSlot.uiKey, effectiveSlot.progressionStrategyJson, effectiveSlot.rpe, effectiveSlot.reps,
        stateSaver = RpeAutoSaver
    ) {
        mutableStateOf(initialCustomStrategy)
    }

    val isCustomDirty = customExpanded &&
        currentPreset != ProgressionPreset.DOUBLE_PROGRESSION &&
        customStrategy.copy(smallestIncrementKg = initialCustomStrategy.smallestIncrementKg) !=
        initialCustomStrategy
    val isCustomDirtyNow by rememberUpdatedState(isCustomDirty)
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { target ->
            if (target == SheetValue.Hidden && isCustomDirtyNow) {
                showDiscardDialog = true
                false
            } else {
                true
            }
        }
    )

    val requestDismiss: () -> Unit = {
        if (isCustomDirty) showDiscardDialog = true else onDismiss()
    }

    val selectOrConfirm: (ProgressionPreset) -> Unit = { target ->
        if (currentPreset == ProgressionPreset.CUSTOM && target != ProgressionPreset.CUSTOM) {
            pendingOverwrite = target
        } else {
            onSelectPreset(target)
        }
    }

    if (showDiscardDialog) {
        IronLogConfirmDialog(
            title = "Discard changes?",
            body = "Discard unsaved custom progression settings?",
            confirmLabel = "Discard",
            onConfirm = { showDiscardDialog = false; onDismiss() },
            onDismiss = { showDiscardDialog = false },
            dismissLabel = "Keep editing",
            icon = Lucide.Trash2
        )
    }

    IronLogBottomSheet(
        onDismissRequest = requestDismiss,
        sheetState = sheetState,
        header = {
            IronLogSheetHeader(
                onClose = {
                    haptic.perform(TouchRole.TICK)
                    requestDismiss()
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
        }
    ) {
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .scrollAwareFadeEdgesVertical(
                    color = SheetContainer,
                    canScrollUp = { scrollState.canScrollBackward },
                    canScrollDown = { scrollState.canScrollForward }
                )
                .verticalScroll(scrollState)
                .padding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetGroupLabel("Follows the block")
            BlockDefaultCard(
                selected = currentPreset == ProgressionPreset.BLOCK_DEFAULT,
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    customExpanded = false
                    selectOrConfirm(ProgressionPreset.BLOCK_DEFAULT)
                }
            )
            if (blockPreview != null && currentPreset == ProgressionPreset.BLOCK_DEFAULT) {
                BlockDefaultMetrics(blockPreview)
            }
            SheetGroupLabel("Fixed scheme · ignores the block")
            FixedSchemeGroup(
                currentPreset = currentPreset,
                customExpanded = customExpanded,
                minReps = minReps,
                maxReps = maxReps,
                incrementKg = incrementKg,
                slot = effectiveSlot,
                customStrategy = customStrategy,
                onCustomStrategyChange = { customStrategy = it },
                onRangeChange = onDoubleProgressionRange,
                onPick = { preset ->
                    customExpanded = false
                    selectOrConfirm(preset)
                },
                onToggleCustom = { customExpanded = !customExpanded },
                onApplyShortcut = { shortcut ->
                    onSelectPreset(shortcut)
                    if (shortcut != ProgressionPreset.DOUBLE_PROGRESSION) {
                        onDismiss()
                    }
                },
                onApplyCustom = {
                    val jsonString = jsonParser.encodeToString(ProgressionStrategy.serializer(), customStrategy)
                    val rpeStr = "%.1f".format(Locale.US, customStrategy.targetRpe)
                    val repsStr = customStrategy.targetReps.toString()
                    onSaveCustom(jsonString, rpeStr, repsStr, customStrategy.smallestIncrementKg)
                    onDismiss()
                }
            )
            if (currentPreset != ProgressionPreset.NONE) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SheetGroupLabel("Weight increment")
                    IncrementSelector(
                        value = incrementKg?.takeIf { it > 0f } ?: 2.5f,
                        onValueChange = { inc ->
                            customStrategy = customStrategy.copy(smallestIncrementKg = inc)
                            onSelectIncrement(inc)
                        }
                    )
                }
            }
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

private val rememberDefaultJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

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
    onDoubleProgressionRange: (Int, Int) -> Unit = { _, _ -> },
    onSelectIncrement: (Float) -> Unit = {}
) {
    ProgressionSheet(
        currentPreset = currentPreset,
        exerciseName = exerciseName,
        onSelectPreset = onSelectPreset,
        onDismiss = onDismiss,
        equipment = equipment,
        dayName = dayName,
        blockPreview = blockPreview,
        incrementKg = incrementKg,
        minReps = minReps,
        maxReps = maxReps,
        onDoubleProgressionRange = onDoubleProgressionRange,
        onSelectIncrement = onSelectIncrement,
        onSaveCustom = { _, _, _, _ -> onOpenCustom() }
    )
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
    // design-rules:allow GRID-4dp — 2dp tight context-line spacing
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
private fun selectedRowColor(selected: Boolean): Color =
    if (selected) MaterialTheme.colorScheme.secondaryContainer
    else MaterialTheme.colorScheme.surfaceContainerHighest

@Composable
private fun selectedRowBorder(selected: Boolean): BorderStroke? =
    if (selected) BorderStroke(1.dp, SelectedOutline) else null

@Composable
private fun selectedRowTitleColor(selected: Boolean): Color =
    if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface

@Composable
private fun selectedRowBodyColor(selected: Boolean): Color =
    if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

@Composable
private fun BlockDefaultCard(
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = SheetSectionShape,
        color = selectedRowColor(selected),
        border = selectedRowBorder(selected),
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
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = selectedRowTitleColor(selected)
                )
                Text(
                    text = "RPE and back-offs follow the block week. Weight goes up when the top set hits reps and RPE.",
                    style = IronLogSheetSubtitle,
                    color = selectedRowBodyColor(selected)
                )
            }
        }
    }
}

@Composable
private fun BlockDefaultMetrics(preview: BlockDefaultPreview) {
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
                value = "${preview.weekInBlock} of ${preview.blockType.maxWeeks}",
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

internal fun backoffLabel(config: WeekConfig): String =
    if (config.backoffSets > 0) {
        "${config.backoffSets} × ${formatPercent(config.backoffPercent * 100)}"
    } else {
        "—"
    }

@Composable
private fun FixedSchemeGroup(
    currentPreset: ProgressionPreset,
    customExpanded: Boolean,
    minReps: Int,
    maxReps: Int,
    incrementKg: Float?,
    slot: ExerciseSlotDraft,
    customStrategy: ProgressionStrategy.RpeAuto,
    onCustomStrategyChange: (ProgressionStrategy.RpeAuto) -> Unit,
    onRangeChange: (Int, Int) -> Unit,
    onPick: (ProgressionPreset) -> Unit,
    onToggleCustom: () -> Unit,
    onApplyShortcut: (ProgressionPreset) -> Unit,
    onApplyCustom: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PICKER_PRESETS
            .filter { it != ProgressionPreset.BLOCK_DEFAULT }
            .forEach { preset ->
                val isCustomRow = preset == ProgressionPreset.CUSTOM
                FixedSchemeRow(
                    title = preset.pickerRowTitle(),
                    description = preset.pickerRowDescription(incrementKg),
                    selected = currentPreset.pickerChoice() == preset,
                    onClick = if (isCustomRow) {
                        {
                            haptic.perform(TouchRole.TICK)
                            onToggleCustom()
                        }
                    } else {
                        {
                            haptic.perform(TouchRole.TICK)
                            onPick(preset)
                        }
                    },
                    showChevron = isCustomRow,
                    expanded = isCustomRow && customExpanded,
                    content = if (isCustomRow && customExpanded) {
                        {
                            CustomProgressionInlineContent(
                                slot = slot,
                                currentPreset = currentPreset,
                                strategy = customStrategy,
                                onStrategyChange = onCustomStrategyChange,
                                minReps = minReps,
                                maxReps = maxReps,
                                onDoubleProgressionRange = onRangeChange,
                                onApplyShortcut = onApplyShortcut,
                                onApplyCustom = onApplyCustom,
                                modifier = Modifier.padding(start = 16.dp, end = 12.dp, bottom = 12.dp)
                            )
                        }
                    } else {
                        null
                    }
                )
            }
    }
}

private fun ProgressionPreset.pickerRowTitle(): String = when (this) {
    ProgressionPreset.STRAIGHT_SETS -> "Straight sets"
    ProgressionPreset.NONE -> "Manual"
    ProgressionPreset.CUSTOM -> "Custom…"
    ProgressionPreset.BLOCK_DEFAULT,
    ProgressionPreset.HIT_STANDARD,
    ProgressionPreset.DOUBLE_PROGRESSION -> tagLabel()
}

internal fun ProgressionPreset.pickerRowDescription(incrementKg: Float? = null): String = when (this) {
    ProgressionPreset.STRAIGHT_SETS ->
        "Same weight on every set · +${fmtInc(incrementKg?.takeIf { it > 0f } ?: 2.5f)} kg " +
            "when every set hits reps and RPE"
    ProgressionPreset.NONE -> "Fixed weight and reps · no weight progression"
    ProgressionPreset.CUSTOM -> "Your own RPE, reps and back-offs"
    ProgressionPreset.BLOCK_DEFAULT,
    ProgressionPreset.HIT_STANDARD,
    ProgressionPreset.DOUBLE_PROGRESSION -> ""
}

@Composable
private fun FixedSchemeRow(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    showChevron: Boolean = false,
    expanded: Boolean = false,
    content: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = SheetSectionShape,
        color = selectedRowColor(selected),
        border = selectedRowBorder(selected),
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
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = selectedRowTitleColor(selected)
                    )
                    Text(
                        text = description,
                        style = IronLogSheetSubtitle,
                        color = selectedRowBodyColor(selected)
                    )
                }
                if (showChevron) {
                    Icon(
                        imageVector = if (expanded) Lucide.ChevronUp else Lucide.ChevronDown,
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
