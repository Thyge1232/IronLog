package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.animation.AnimatedVisibility
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.NotebookPen
import com.composables.icons.lucide.SlidersHorizontal
import com.composables.icons.lucide.Lucide
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.times
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IndustrialStepperCard
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogRow
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.RowEmphasis
import com.example.mymenuapp.ui.components.RowProgressionTag
import com.example.mymenuapp.ui.components.RowSubtitle
import com.example.mymenuapp.ui.components.RowTitle
import com.example.mymenuapp.ui.components.RowTrailingIconButton
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.screens.training.log.ExerciseNotesSheet
import com.example.mymenuapp.ui.screens.training.log.ProgramPeriodization
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.IronLogCompactShape
import com.example.mymenuapp.ui.theme.RowPaddingCompact
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetFooterPadding
import com.example.mymenuapp.ui.theme.SheetPadding
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.footerTopEdge
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.theme.signalPalette
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import java.util.Locale
import kotlin.math.roundToInt

// BLD-05: Cell touch insets separate adjacent hit targets without squeezing content text.
internal val CellTouchInset = 4.dp
internal val MinTouchTarget = 48.dp
internal val StatusChipShape = RoundedCornerShape(50)

internal val SetsColWidthBase = 30.dp
internal val RepsColWidthBase = 30.dp
internal val KgColWidthBase = 50.dp
internal val RpeColWidthBase = 34.dp
internal val TrailingMenuWidthBase = 38.dp

internal data class GridColumnWidths(
    val sets: Dp, val reps: Dp, val kg: Dp, val rpe: Dp, val menu: Dp
)

@Composable
internal fun gridColumnWidths(): GridColumnWidths {
    val scale = LocalDensity.current.fontScale
    fun scaled(base: Dp) = (base * scale).coerceIn(base, base * 1.3f)
    return GridColumnWidths(
        sets = scaled(SetsColWidthBase),
        reps = scaled(RepsColWidthBase),
        kg = scaled(KgColWidthBase),
        rpe = scaled(RpeColWidthBase),
        menu = scaled(TrailingMenuWidthBase)
    )
}

/** Pinned table header with background fill so scrolling rows do not bleed through. */
@Composable
fun TableHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .background(MaterialTheme.colorScheme.background)
            .padding(start = ScreenPadding, end = RowPaddingCompact)
            .semantics { heading() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        val cols = gridColumnWidths()
        Text(
            "Exercise",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "Sets",
            modifier = Modifier.width(cols.sets),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            "Kg",
            modifier = Modifier.width(cols.kg),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            "Reps",
            modifier = Modifier.width(cols.reps),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            "RPE",
            modifier = Modifier.width(cols.rpe),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall
        )
        Spacer(modifier = Modifier.width(cols.menu))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseGridRow(
    slot: ExerciseSlotDraft,
    dayId: Long,
    jsonParser: Json,
    dragHandleModifier: Modifier? = null,
    isFocused: Boolean,
    focusField: SlotField?,
    dimRpe: Boolean = false,
    onCellTap: (SlotField) -> Unit,
    onSwipeStep: (SlotField, Int) -> Unit,
    onUpdatePreset: (ProgressionPreset) -> Unit,
    onRemove: () -> Unit,
    onSaveCustom: (dayId: Long, slotId: Long, json: String, rpe: String, reps: String, increment: Float) -> Unit,
    onSaveNotes: (String?) -> Unit,
    onFetchHistoryNotes: suspend (Long) -> List<Pair<String, String>> = { emptyList() }
) {
    var showRowMenu by remember { mutableStateOf(false) }
    var showStrategySheet by rememberSaveable { mutableStateOf(false) }
    var showCustomConfig by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var showNotesDialog by rememberSaveable { mutableStateOf(false) }
    var notesText by rememberSaveable { mutableStateOf("") }
    val haptic = LocalHapticFeedback.current

    val preset = slot.progressionPreset
    val progressionIcon = when (preset) {
        ProgressionPreset.BLOCK_DEFAULT -> Icons.Default.Link
        ProgressionPreset.HIT_STANDARD -> Icons.Default.FlashOn
        // PB3: TrendingFlat indicates unchanged progression for straight sets.
        ProgressionPreset.STRAIGHT_SETS -> Icons.AutoMirrored.Filled.TrendingFlat
        ProgressionPreset.NONE -> Icons.Default.Edit
        ProgressionPreset.CUSTOM -> Icons.Default.Settings
    }
    // Derived Sets cell when strategy produces backoffs.
    val backoffStrategy = remember(slot.progressionStrategyJson) {
        slot.progressionStrategyJson
            ?.let { runCatching { jsonParser.decodeFromString<ProgressionStrategy>(it) }.getOrNull() }
            ?.takeIf { ProgressionEngine.producesBackoffs(it) } as? ProgressionStrategy.RpeAuto
    }
    val setsOwnedByStrategy = backoffStrategy != null
    var showSetsInfo by rememberSaveable { mutableStateOf(false) }

    if (showSetsInfo && backoffStrategy != null) {
        BackoffSetsInfoDialog(
            strategy = backoffStrategy,
            topWeight = slot.weight.toDoubleOrNull(),
            topRpe = slot.rpe.toFloatOrNull() ?: backoffStrategy.targetRpe,
            topReps = slot.reps,
            onDismiss = { showSetsInfo = false }
        )
    }

    val progressionLabel = when (preset) {
        ProgressionPreset.BLOCK_DEFAULT -> "Block Sync"
        ProgressionPreset.HIT_STANDARD -> "HIT Standard"
        ProgressionPreset.STRAIGHT_SETS -> "Straight Sets"
        ProgressionPreset.NONE -> "Manual"
        ProgressionPreset.CUSTOM -> "Custom"
    }

    val cols = gridColumnWidths()

    IronLogRow(
        emphasis = if (isFocused || showRowMenu) RowEmphasis.Focused else RowEmphasis.Normal,
        startPadding = ScreenPadding,
        endPadding = RowPaddingCompact,
        onClick = null,
        onLongClick = null,
        dragHandleModifier = dragHandleModifier,
        trailing = {
            GridCell(
                value = slot.sets,
                isFocused = isFocused && focusField == SlotField.SETS,
                modifier = Modifier.width(cols.sets),
                onClick = {
                    if (setsOwnedByStrategy) showSetsInfo = true else onCellTap(SlotField.SETS)
                },
                onSwipeStep = { delta -> onSwipeStep(SlotField.SETS, delta) },
                locked = setsOwnedByStrategy,
                marker = if (setsOwnedByStrategy) "*" else null
            )
            Spacer(Modifier.width(4.dp))
            GridCell(
                value = slot.weight.ifEmpty { "-" },
                isFocused = isFocused && focusField == SlotField.WEIGHT,
                modifier = Modifier.width(cols.kg),
                onClick = { onCellTap(SlotField.WEIGHT) },
                placeholderStyle = slot.weight.isEmpty(),
                onSwipeStep = { delta -> onSwipeStep(SlotField.WEIGHT, delta) }
            )
            Spacer(Modifier.width(4.dp))

            GridCell(
                value = slot.reps,
                isFocused = isFocused && focusField == SlotField.REPS,
                modifier = Modifier.width(cols.reps),
                onClick = { onCellTap(SlotField.REPS) },
                onSwipeStep = { delta -> onSwipeStep(SlotField.REPS, delta) }
            )
            Spacer(Modifier.width(4.dp))
            GridCell(
                value = slot.rpe,
                isFocused = isFocused && focusField == SlotField.RPE,
                modifier = Modifier.width(cols.rpe),
                onClick = { onCellTap(SlotField.RPE) },
                dimmed = dimRpe,
                onSwipeStep = { delta -> onSwipeStep(SlotField.RPE, delta) }
            )

            Box(Modifier.width(cols.menu), contentAlignment = Alignment.Center) {
                if (!slot.notes.isNullOrBlank()) {
                    Icon(
                        imageVector = Icons.Default.EditNote,
                        contentDescription = "Has notes",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                }
                RowTrailingIconButton(
                    onClick = { showRowMenu = true },
                    icon = Icons.Default.MoreVert,
                    contentDescription = "More options for ${slot.exerciseName}"
                )

                IronLogOverflowMenu(
                    expanded = showRowMenu,
                    onDismissRequest = { showRowMenu = false },
                    header = slot.exerciseName
                ) {
                    DropdownMenuItem(
                        text = { Text("Progression Strategy…") },
                        leadingIcon = {
                            Icon(
                                Lucide.SlidersHorizontal,
                                null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            showRowMenu = false
                            showStrategySheet = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (slot.notes.isNullOrBlank()) "Add Notes" else "Edit Notes") },
                        leadingIcon = {
                            Icon(
                                imageVector = Lucide.NotebookPen,
                                contentDescription = null,
                                tint = if (slot.notes.isNullOrBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            haptic.perform(TouchRole.TICK)
                            showRowMenu = false
                            notesText = slot.notes.orEmpty()
                            showNotesDialog = true
                        }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Delete Exercise", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(
                                Lucide.Trash2,
                                null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            haptic.perform(TouchRole.REJECT)
                            showRowMenu = false
                            showDeleteConfirm = true
                        }
                    )
                }
            }
        }
    ) {
        val subText = slot.brand?.takeIf { it.isNotBlank() }
            ?: slot.equipment?.takeIf { it.isNotBlank() }?.lowercase()
                ?.replaceFirstChar { it.uppercase(Locale.ENGLISH) }

        Column(
            modifier = Modifier.padding(end = 8.dp)
        ) {
            RowTitle(
                text = slot.exerciseName,
                maxLines = 1
            )
            subText?.let { text ->
                RowSubtitle(text = text)
            }
            RowProgressionTag(icon = progressionIcon, label = progressionLabel)
            stackRoundWarning(
                slot.weight,
                slot.equipment,
                slot.preferredIncrementKg
            )?.let { label ->
                StackRoundChip(label = label)
            }
        }
    }

    if (showDeleteConfirm) {
        IronLogConfirmDialog(
            title = "Delete Exercise?",
            body = "Remove ${slot.exerciseName} from this day?",
            confirmLabel = "Delete",
            onConfirm = {
                showDeleteConfirm = false
                onRemove()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
    if (showNotesDialog) {
        ExerciseNotesSheet(
            exerciseName = slot.exerciseName,
            initialNotes = slot.notes.orEmpty(),
            exerciseId = slot.exerciseId,
            onDismiss = { showNotesDialog = false },
            onSaveNotes = { newNotes ->
                onSaveNotes(newNotes)
                showNotesDialog = false
            },
            onFetchHistoryNotes = onFetchHistoryNotes
        )
    }

    if (showStrategySheet) {
        ProgressionStrategySheet(
            currentPreset = slot.progressionPreset,
            exerciseName = slot.exerciseName,
            onSelectPreset = { selected -> onUpdatePreset(selected); showStrategySheet = false },
            onOpenCustom = { showStrategySheet = false; showCustomConfig = true },
            onDismiss = { showStrategySheet = false }
        )
    }
    if (showCustomConfig) {
        CustomProgressionBottomSheet(
            jsonParser = jsonParser,
            initialJson = slot.progressionStrategyJson,
            slot = slot,
            onDismiss = { showCustomConfig = false },
            onSave = { newJson, newRpe, newReps, newIncrement ->
                onSaveCustom(dayId, slot.id, newJson, newRpe, newReps, newIncrement)
                showCustomConfig = false
            }
        )
    }
}

/** Explains derived Sets cell using [ProgressionEngine.calculatePreviewBackoffs]. */
@Composable
internal fun BackoffSetsInfoDialog(
    strategy: ProgressionStrategy.RpeAuto,
    topWeight: Double?,
    topRpe: Float,
    topReps: String,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val backoffs = remember(strategy, topWeight, topRpe) {
        if (topWeight != null && topWeight > 0.0) {
            ProgressionEngine.calculatePreviewBackoffs(
                topWeight = topWeight,
                topRpe = topRpe,
                strategy = strategy
            )
        } else emptyList()
    }
    val count = backoffs.size.takeIf { it > 0 } ?: strategy.backoffSetCount
    val percent = (strategy.backoffPercentage * 100).roundToInt()

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onDismiss()
                },
                modifier = Modifier.heightIn(min = SecondaryActionHeight)
            ) {
                Text("CLOSE", fontWeight = FontWeight.Bold)
            }
        },
        title = {
            Text(
                text = "Back-off sets",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.semantics { heading() }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (backoffs.isEmpty()) {
                    Text(
                        "$count × $percent% of the top set",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Bold
                        )
                    )
                } else {
                    // Top set listed first so the tapped number is explained alongside backoffs.
                    if (topWeight != null && topWeight > 0.0) {
                        Text(
                            "Top set   ${formatWeight(topWeight)} kg × $topReps @ $topRpe",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = DataFontFamily,
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    backoffs.forEach {
                        Text(
                            "Back-off  ${formatWeight(it.weight)} kg × ${it.reps} @ ${it.rpe}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = DataFontFamily,
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Total volume: 1 top set + ${backoffs.size} back-offs (${backoffs.size + 1} sets total).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    )
}

@Composable
fun GridCell(
    value: String,
    isFocused: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onSwipeStep: ((Int) -> Unit)? = null,
    placeholderStyle: Boolean = false,
    dimmed: Boolean = false,
    locked: Boolean = false,
    marker: String? = null,
    enabled: Boolean = !locked
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val dragStepThresholdPx = with(density) { 35.dp.toPx() }
    var totalDrag by remember { mutableFloatStateOf(0f) }
    var lastStep by remember { mutableIntStateOf(0) }
    var isDragging by remember { mutableStateOf(false) }
    val updatedOnSwipeStep by rememberUpdatedState(onSwipeStep)

    val shape = MaterialTheme.shapes.small
    val cellBackground = when {
        isFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
        enabled -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> Color.Transparent
    }

    Box(
        modifier = modifier
            .height(MinTouchTarget)
            .background(cellBackground, shape)
            .then(
                if (isFocused) {
                    Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, shape)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        // BLD-05: Inset touch area separates hit rects without squeezing text width.
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = CellTouchInset)
                .clickable(enabled = enabled || locked) {
                    if (!isDragging) onClick()
                }
                .semantics {
                    contentDescription = if (locked) {
                        "$value sets, set by the progression strategy. Opens an explanation."
                    } else {
                        "$value, editable"
                    }
                }
                .pointerInput(locked) {
                    if (locked) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { onClick() },
                            onDrag = { change, _ -> change.consume() }
                        )
                        return@pointerInput
                    }
                    if (updatedOnSwipeStep == null) return@pointerInput
                    detectDragGesturesAfterLongPress(
                        onDragStart = {
                            haptic.perform(TouchRole.GRAB)
                            totalDrag = 0f
                            lastStep = 0
                            isDragging = true
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            totalDrag += dragAmount.y
                            val steps = (-totalDrag / dragStepThresholdPx).toInt()
                            if (steps != lastStep) {
                                val delta = steps - lastStep
                                lastStep = steps
                                updatedOnSwipeStep?.invoke(delta)
                                haptic.perform(TouchRole.TICK)
                            }
                        },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false }
                    )
                }
        )
        val markerColor = TextBlue
        Text(
            text = buildAnnotatedString {
                append(value)
                if (marker != null) {
                    withStyle(
                        SpanStyle(
                            color = markerColor,
                            // design-rules:allow K13-fontsize — superscript marker sized to base glyph.
                            fontSize = 10.sp,
                            baselineShift = BaselineShift.Superscript
                        )
                    ) { append(marker) }
                }
            },
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = DataFontFamily,
                fontFeatureSettings = "tnum",
                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Normal,
                color = when {
                    placeholderStyle -> MaterialTheme.colorScheme.onSurfaceVariant
                    locked -> MaterialTheme.colorScheme.onSurfaceVariant
                    dimmed && !isFocused -> MaterialTheme.colorScheme.onSurfaceVariant
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProgressionStrategySheet(
    currentPreset: ProgressionPreset,
    exerciseName: String,
    onSelectPreset: (ProgressionPreset) -> Unit,
    onOpenCustom: () -> Unit,
    onDismiss: () -> Unit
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
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .scrollAwareFadeEdgesVertical(
                    color = MaterialTheme.colorScheme.surface,
                    canScrollUp = scrollState.canScrollBackward,
                    canScrollDown = scrollState.canScrollForward
                )
                .padding(horizontal = SheetPadding)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "PROGRESSION STRATEGY",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        exerciseName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                IconButton(
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onDismiss()
                    },
                    modifier = Modifier.size(MinTouchTarget)
                ) {
                    Icon(
                        Icons.Default.Close, contentDescription = "Close progression strategy",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                "Target RPE, back-off sets, and automated weight progression.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(Modifier.height(16.dp))

            Text(
                "FOLLOWS BLOCK",
                style = MaterialTheme.typography.labelSmall,
                color = TextBlue,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp, bottom = 4.dp)
            )
            StrategyRow(
                icon = Icons.Default.Link,
                title = "Block Sync",
                description = "Match block RPE ➔ Adjust back-offs by week ➔ Auto-update weights",
                isSelected = currentPreset == ProgressionPreset.BLOCK_DEFAULT,
                onClick = { selectOrConfirm(ProgressionPreset.BLOCK_DEFAULT) }
            )
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Text(
                "FIXED SCHEME",
                style = MaterialTheme.typography.labelSmall,
                color = TextBlue,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp, bottom = 4.dp)
            )
            StrategyRow(
                icon = Icons.Default.FlashOn,
                title = "HIT (RPE 9 + Backoffs)",
                description = "Top set @ RPE 9 ➔ 2 back-offs @ −15% ➔ Add weight on target",
                isSelected = currentPreset == ProgressionPreset.HIT_STANDARD,
                onClick = { selectOrConfirm(ProgressionPreset.HIT_STANDARD) }
            )
            StrategyRow(
                icon = Icons.AutoMirrored.Filled.TrendingFlat,
                title = "Straight Sets",
                description = "Sets @ target RPE ➔ No back-offs ➔ Add weight on target",
                isSelected = currentPreset == ProgressionPreset.STRAIGHT_SETS,
                onClick = { selectOrConfirm(ProgressionPreset.STRAIGHT_SETS) }
            )
            StrategyRow(
                icon = Icons.Default.Edit,
                title = "None (Manual)",
                description = "Fixed weight & reps ➔ Manual entry ➔ No auto-updates",
                isSelected = currentPreset == ProgressionPreset.NONE,
                onClick = { selectOrConfirm(ProgressionPreset.NONE) }
            )
            StrategyRow(
                icon = Icons.Default.Settings,
                title = "Custom…",
                description = "Custom RPE, reps & back-offs ➔ Independent of block",
                isSelected = currentPreset == ProgressionPreset.CUSTOM,
                onClick = onOpenCustom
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
internal fun StrategyRow(
    icon: ImageVector, title: String, description: String,
    isSelected: Boolean, onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val bg = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    val titleColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurface
    val descColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable {
                haptic.perform(TouchRole.TICK)
                onClick()
            }
            .semantics { stateDescription = if (isSelected) "Selected" else "Not selected" }
            .background(bg, MaterialTheme.shapes.medium)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            null,
            tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = titleColor
            )
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = descColor,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        Spacer(Modifier.width(8.dp))

        Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            if (isSelected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = "Current",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgramPeriodizationSheet(
    current: ProgramPeriodization,
    onDismiss: () -> Unit,
    onSave: (BlockType, String, Int) -> Unit
) {
    var selectedBlockType by remember { mutableStateOf(current.blockType) }
    var progressionScheme by remember { mutableStateOf(current.progressionScheme) }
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
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(scrollState)
                .scrollAwareFadeEdgesVertical(
                    color = MaterialTheme.colorScheme.surface,
                    canScrollUp = scrollState.canScrollBackward,
                    canScrollDown = scrollState.canScrollForward
                )
                .padding(horizontal = SheetPadding)
                .padding(top = 16.dp, bottom = 24.dp)
        ) {
            Text(
                "EDIT TRAINING BLOCK",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() }
            )
            // Displays edited week/maxWeeks from local state, keeping macro-cycle on current.
            Text(
                "Macro Cycle Week ${current.currentWeek} · Block Week $week/${selectedBlockType.maxWeeks}",
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(24.dp))
            IndustrialSectionCard(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Text(
                    "Block Type",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextBlue,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BlockType.entries.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { type ->
                                IronLogFilterChip(
                                    selected = selectedBlockType == type,
                                    onClick = {
                                        selectedBlockType = type
                                        haptic.perform(TouchRole.TICK)
                                    },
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
            Spacer(modifier = Modifier.height(16.dp))
            IndustrialStepperCard(
                label = "Week in Block",
                value = week.toString(),
                onDecrease = {
                    week = (week - 1).coerceAtLeast(1)
                    haptic.perform(TouchRole.TICK)
                },
                onIncrease = {
                    week = (week + 1).coerceIn(1, selectedBlockType.maxWeeks)
                    haptic.perform(TouchRole.TICK)
                },
                modifier = Modifier.fillMaxWidth(),
                decreaseEnabled = week > 1,
                increaseEnabled = week < selectedBlockType.maxWeeks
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
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                )
            }
            LaunchedEffect(showClampMessage) {
                if (showClampMessage) {
                    delay(3000)
                    showClampMessage = false
                }
            }
            // Informational hint: progression model is configured per exercise row.
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "Progression is set per exercise, in its row menu.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(24.dp))
            val previewConfig = selectedBlockType.weekConfig(week)
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "WEEK $week PREVIEW",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextBlue,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    PreviewRow(
                        label = "Target RPE",
                        value = "%.1f".format(Locale.US, previewConfig.baseRpe),
                        isPrimary = true
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    )
                    PreviewRow(
                        label = "Volume",
                        value = "${(previewConfig.volumeMultiplier * 100).roundToInt()}% (${previewConfig.volumeMultiplier}×)",
                        isPrimary = false
                    )
                    Text(
                        text = if (selectedBlockType == BlockType.DELOAD) "50% volume multiplier · 0 back-offs · recovery week"
                        else "${(previewConfig.volumeMultiplier * 100).roundToInt()}% volume multiplier (${previewConfig.volumeMultiplier}× baseline)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                    if (previewConfig.backoffSets > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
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
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth().footerTopEdge()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(SheetFooterPadding),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IronLogTertiaryButton(
                    text = "Cancel",
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.large
                )
                IronLogPrimaryButton(
                    text = "Apply Block",
                    onClick = {
                        haptic.perform(TouchRole.COMMIT)
                        onSave(selectedBlockType, progressionScheme, week)
                    },
                    modifier = Modifier.weight(1f),
                    height = SecondaryActionHeight,
                    shape = MaterialTheme.shapes.large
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
                value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = DataFontFamily,
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

/** PB8: Auto-sync status indicator pill. */
@Composable
internal fun AutoSyncStatusPill(on: Boolean) {
    val bg = if (on) MaterialTheme.colorScheme.primaryContainer
    else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (on) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(color = bg, shape = StatusChipShape) {
        Text(
            text = if (on) "ON" else "OFF",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

private val STACK_BOUND_EQUIPMENT = setOf("MACHINE", "CABLE", "KETTLEBELL", "BAND")

internal fun stackRoundWarning(
    weightStr: String,
    equipment: String?,
    increment: Float
): String? {
    if (equipment !in STACK_BOUND_EQUIPMENT) return null
    if (increment <= 0f) return null
    val w = weightStr.toFloatOrNull() ?: return null
    if (w <= 0f) return null
    val rem = w % increment
    val misaligned = rem > 1e-4f && (increment - rem) > 1e-4f
    if (!misaligned) return null
    val rounded = (w / increment).roundToInt() * increment
    return "≈ ${formatWeight(rounded.toDouble())} kg"
}

@Composable
internal fun StackRoundChip(label: String) {
    Surface(
        color = signalPalette(SignalRole.WARNING).tint,
        shape = StatusChipShape,
        modifier = Modifier.padding(top = 2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Icon(
                Icons.Default.Warning,
                null,
                tint = signalPalette(SignalRole.WARNING).onTint,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = DataFontFamily,
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Bold
                ),
                color = signalPalette(SignalRole.WARNING).onTint,
                maxLines = 1
            )
        }
    }
}
