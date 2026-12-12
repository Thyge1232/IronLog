package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowLeftRight
import com.composables.icons.lucide.GripVertical
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.NotebookPen
import com.composables.icons.lucide.Timer
import com.composables.icons.lucide.Trash2
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.ProgressionStrategyParser
import com.example.mymenuapp.domain.volume.stripCode
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.example.mymenuapp.ui.components.RestTimePresets
import com.example.mymenuapp.ui.components.equipmentBrandText
import com.example.mymenuapp.ui.screens.training.exercises.library.brandDisplayName
import com.example.mymenuapp.ui.components.IronLogSettingRow
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.ProgressionPresetTag
import com.example.mymenuapp.ui.components.formatComputedKg
import com.example.mymenuapp.ui.components.formatPercent
import com.example.mymenuapp.ui.components.formatRestTime
import com.example.mymenuapp.ui.components.formatRpeTarget
import com.example.mymenuapp.ui.components.formatRpeText
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.components.scrollAwareFadeEdgesVertical
import com.example.mymenuapp.ui.screens.training.log.ExerciseNotesSheet
import com.example.mymenuapp.ui.theme.CardContainer
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.CardShadowElevation
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SheetContainer
import com.example.mymenuapp.ui.theme.SheetSectionShape
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExerciseSlotCard(
    slot: ExerciseSlotDraft,
    dayName: String?,
    blockPreview: BlockDefaultPreview?,
    jsonParser: Json,
    dragHandleModifier: Modifier?,
    onCellTap: (SlotField) -> Unit,
    onSwipeStep: (SlotField, Int) -> Unit,
    onUpdatePreset: (ProgressionPreset) -> Unit,
    onSetDoubleProgressionRange: (Int, Int) -> Unit,
    onSaveCustom: (String, String, String, Float) -> Unit,
    onRemove: () -> Unit,
    onSaveNotes: (String?) -> Unit,
    onFetchHistoryNotes: suspend (Long) -> List<Pair<String, String>>,
    onFetchNextSessionReps: suspend (Long) -> Int? = { null },
    onFetchNextSessionRpe: suspend (Long) -> Float? = { null },
    today: LocalDate,
    isActive: Boolean = false,
    isNumpadOpen: Boolean = false,
    index: Int = 0,
    count: Int = 1,
    restSeconds: Int? = null,
    defaultRestSeconds: Int = 180,
    onSetWeightIncrement: (Float) -> Unit = {},
    onReplace: () -> Unit = {},
    onSetRestSeconds: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showEditSheet by rememberSaveable { mutableStateOf(false) }
    var showStrategySheet by rememberSaveable { mutableStateOf(false) }
    var showCustomConfig by rememberSaveable { mutableStateOf(false) }
    var returnToEdit by rememberSaveable { mutableStateOf(false) }
    val reopenEditSheet = {
        if (returnToEdit) {
            returnToEdit = false
            showEditSheet = true
        }
    }
    // The numpad closes on Done; the cell was opened from the edit sheet, so land back there (R7:UX-006).
    // A numpad that is still open has moved to another exercise, and that must not reopen this sheet.
    LaunchedEffect(isActive, isNumpadOpen) {
        if (isActive) return@LaunchedEffect
        if (isNumpadOpen) returnToEdit = false else reopenEditSheet()
    }
    var showSetsInfo by rememberSaveable { mutableStateOf(false) }
    var showNotesSheet by rememberSaveable { mutableStateOf(false) }

    val parsedStrategy = remember(slot.progressionStrategyJson, jsonParser) {
        ProgressionStrategyParser.parseOrNull(slot.progressionStrategyJson, jsonParser)
    }
    val backoffStrategy = remember(parsedStrategy) {
        parsedStrategy?.takeIf { ProgressionEngine.producesBackoffs(it) } as? ProgressionStrategy.RpeAuto
    }
    val backoffCount = remember(backoffStrategy, slot.weight, slot.rpe) {
        backoffStrategy?.let { strategy ->
            val topWeight = slot.weight.toDoubleOrNull()
            val preview = if (topWeight != null && topWeight > 0.0) {
                ProgressionEngine.calculatePreviewBackoffs(
                    topWeight = topWeight,
                    topRpe = slot.rpe.toFloatOrNull() ?: strategy.targetRpe,
                    strategy = strategy
                )
            } else {
                emptyList()
            }
            preview.size.takeIf { it > 0 } ?: strategy.backoffSetCount
        }?.takeIf { it > 0 }
    }

    val doubleProgression = parsedStrategy as? ProgressionStrategy.DoubleProgression
    val doubleMinReps = doubleProgression?.minReps ?: slot.reps.toIntOrNull() ?: 8
    val doubleMaxReps = doubleProgression?.maxReps ?: doubleMinReps + 4

    val blockLabel = remember(blockPreview) {
        blockPreview?.let {
            "${it.blockType.stripCode}, Week ${it.weekInBlock} of ${it.blockType.maxWeeks}"
        }
    }
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        onClick = { showEditSheet = true },
        modifier = modifier.fillMaxWidth(),
        shape = slotCardShape(index, count),
        color = CardContainer,
        border = if (isActive) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else if (LocalIsDarkTheme.current ?: isSystemInDarkTheme()) {
            null
        } else {
            BorderStroke(1.dp, CardHairline)
        },
        shadowElevation = CardShadowElevation
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, top = 8.dp, end = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .then(dragHandleModifier ?: Modifier),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.GripVertical,
                    contentDescription = "Reorder ${slot.exerciseName}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = buildAnnotatedString {
                        append(slot.exerciseName)
                        equipmentText(slot)?.let { equipment ->
                            withStyle(SpanStyle(color = mutedColor)) {
                                append(" · ")
                                append(equipment)
                            }
                        }
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = prescriptionText(slot, backoffCount),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            ProgressionPresetTag(
                label = slot.progressionPreset.tagLabel(),
                onClick = { showStrategySheet = true },
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }

    if (showEditSheet) {
        ExerciseSlotEditSheet(
            slot = slot,
            dayName = dayName,
            blockLabel = blockLabel,
            backoffStrategy = backoffStrategy,
            restSeconds = restSeconds,
            defaultRestSeconds = defaultRestSeconds,
            onFetchNextSessionReps = onFetchNextSessionReps,
            onFetchNextSessionRpe = onFetchNextSessionRpe,
            onDismiss = { showEditSheet = false },
            onCellTap = { field ->
                returnToEdit = true
                showEditSheet = false
                onCellTap(field)
            },
            onSwipeStep = onSwipeStep,
            onShowSetsInfo = { showSetsInfo = true },
            onEditPreset = {
                showEditSheet = false
                returnToEdit = true
                showStrategySheet = true
            },
            onSwitchToCustom = {
                showEditSheet = false
                returnToEdit = true
                showCustomConfig = true
            },
            onEditNotes = {
                showEditSheet = false
                showNotesSheet = true
            },
            onReplace = {
                showEditSheet = false
                onReplace()
            },
            onSetRestSeconds = onSetRestSeconds,
            onRemove = {
                showEditSheet = false
                onRemove()
            }
        )
    }
    if (showSetsInfo && backoffStrategy != null) {
        BackoffSetsInfoDialog(
            strategy = backoffStrategy,
            topWeight = slot.weight.toDoubleOrNull(),
            topRpe = slot.rpe.toFloatOrNull() ?: backoffStrategy.targetRpe,
            topReps = slot.reps,
            onDismiss = { showSetsInfo = false }
        )
    }
    if (showStrategySheet) {
        ProgressionStrategySheet(
            currentPreset = slot.progressionPreset,
            exerciseName = slot.exerciseName,
            equipment = equipmentText(slot),
            dayName = dayName,
            blockPreview = blockPreview,
            incrementKg = slot.preferredIncrementKg,
            minReps = doubleMinReps,
            maxReps = doubleMaxReps,
            onDoubleProgressionRange = onSetDoubleProgressionRange,
            onSelectIncrement = onSetWeightIncrement,
            onSelectPreset = { preset ->
                if (preset != ProgressionPreset.DOUBLE_PROGRESSION) {
                    showStrategySheet = false
                    reopenEditSheet()
                }
                onUpdatePreset(preset)
            },
            onOpenCustom = {
                showStrategySheet = false
                showCustomConfig = true
            },
            onDismiss = {
                showStrategySheet = false
                reopenEditSheet()
            }
        )
    }
    if (showCustomConfig) {
        CustomProgressionBottomSheet(
            jsonParser = jsonParser,
            initialJson = slot.progressionStrategyJson,
            slot = slot,
            dayName = dayName,
            currentPreset = slot.progressionPreset,
            onApplyShortcut = { preset ->
                showCustomConfig = false
                reopenEditSheet()
                onUpdatePreset(preset)
            },
            onDismiss = {
                showCustomConfig = false
                reopenEditSheet()
            },
            onSave = { json, rpe, reps, increment ->
                showCustomConfig = false
                reopenEditSheet()
                onSaveCustom(json, rpe, reps, increment)
            }
        )
    }
    if (showNotesSheet) {
        ExerciseNotesSheet(
            exerciseName = slot.exerciseName,
            initialNotes = slot.notes.orEmpty(),
            exerciseId = slot.exerciseId,
            onDismiss = { showNotesSheet = false },
            onSaveNotes = { notes ->
                onSaveNotes(notes)
                showNotesSheet = false
            },
            onFetchHistoryNotes = onFetchHistoryNotes,
            today = today
        )
    }
}

// Listeender 20dp, indre led 6dp (DESIGN.md §Spacing & radius); kortene har 4dp luft imellem sig.
private fun slotCardShape(index: Int, count: Int): Shape = RoundedCornerShape(
    topStart = if (index == 0) 20.dp else 6.dp,
    bottomStart = if (index == 0) 20.dp else 6.dp,
    topEnd = if (index == count - 1) 20.dp else 6.dp,
    bottomEnd = if (index == count - 1) 20.dp else 6.dp
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseSlotEditSheet(
    slot: ExerciseSlotDraft,
    dayName: String?,
    blockLabel: String?,
    backoffStrategy: ProgressionStrategy.RpeAuto?,
    restSeconds: Int?,
    defaultRestSeconds: Int,
    onFetchNextSessionReps: suspend (Long) -> Int?,
    onFetchNextSessionRpe: suspend (Long) -> Float?,
    onDismiss: () -> Unit,
    onCellTap: (SlotField) -> Unit,
    onSwipeStep: (SlotField, Int) -> Unit,
    onShowSetsInfo: () -> Unit,
    onEditPreset: () -> Unit,
    onSwitchToCustom: () -> Unit,
    onEditNotes: () -> Unit,
    onReplace: () -> Unit,
    onSetRestSeconds: (Int) -> Unit,
    onRemove: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var showRestMenu by remember { mutableStateOf(false) }
    var nextSessionReps by remember(slot.id) { mutableStateOf<Int?>(null) }
    var nextSessionRpe by remember(slot.id) { mutableStateOf<Float?>(null) }
    LaunchedEffect(slot.id) {
        nextSessionReps = onFetchNextSessionReps(slot.id)
        nextSessionRpe = onFetchNextSessionRpe(slot.id)
    }
    val topWeight = remember(slot.weight) { slot.weight.toDoubleOrNull()?.takeIf { it > 0.0 } }
    val previewBackoffs = remember(backoffStrategy, topWeight, slot.rpe) {
        if (backoffStrategy == null || topWeight == null) {
            emptyList()
        } else {
            ProgressionEngine.calculatePreviewBackoffs(
                topWeight = topWeight,
                topRpe = slot.rpe.toFloatOrNull() ?: backoffStrategy.targetRpe,
                strategy = backoffStrategy
            )
        }
    }
    val backoffCount = previewBackoffs.size.takeIf { it > 0 } ?: backoffStrategy?.backoffSetCount
    val setsLocked = backoffStrategy != null
    // Reps-feltet redigerer slottet; top-sæt-previewen viser det, loggen starter med.
    val displayReps = nextSessionReps?.toString() ?: slot.reps
    val lockedSetsValue = lockedSetsText(slot, backoffCount)

    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        header = {
            IronLogSheetHeader(
                onClose = onDismiss,
                closeContentDescription = "Close ${slot.exerciseName}"
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = slot.exerciseName,
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.semantics { heading() }
                    )
                    SheetContextLines(dayName, equipmentText(slot))
                }
                IconButton(
                    onClick = {
                        haptic.perform(TouchRole.REJECT)
                        onRemove()
                    },
                    modifier = Modifier.size(SecondaryActionHeight)
                ) {
                    Icon(
                        imageVector = Lucide.Trash2,
                        contentDescription = "Remove from day",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    ) {
        val inputCellShape = MaterialTheme.shapes.medium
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
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProgressionButton(preset = slot.progressionPreset, onClick = onEditPreset)
            // #35-teksten kan ikke stå i en kvart bredde, så den låste celle fylder rækken;
            // forklaring og "Switch to Custom"-handling står direkte under den (UX-09).
            if (setsLocked) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SheetFieldCell(
                        label = "Sets",
                        value = lockedSetsValue,
                        shape = inputCellShape,
                        locked = true,
                        onClick = onShowSetsInfo,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (backoffCount != null && backoffCount > 0) {
                        Text(
                            text = setsFollowText(slot.progressionPreset, blockLabel, backoffCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                onSwitchToCustom()
                            },
                            modifier = Modifier.heightIn(min = SecondaryActionHeight),
                            contentPadding = PaddingValues(horizontal = 0.dp)
                        ) {
                            Text(
                                text = "Switch to Custom",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!setsLocked) {
                    SheetFieldCell(
                        label = "Sets",
                        value = slot.sets,
                        shape = inputCellShape,
                        onClick = { onCellTap(SlotField.SETS) },
                        onSwipeStep = { delta -> onSwipeStep(SlotField.SETS, delta) },
                        modifier = Modifier.weight(1f)
                    )
                }
                SheetFieldCell(
                    label = "Reps",
                    value = repsCellText(slot, nextSessionReps),
                    shape = inputCellShape,
                    onClick = { onCellTap(SlotField.REPS) },
                    onSwipeStep = { delta -> onSwipeStep(SlotField.REPS, delta) },
                    modifier = Modifier.weight(1f)
                )
                SheetFieldCell(
                    label = "kg",
                    value = slot.weight.ifEmpty { "-" },
                    shape = inputCellShape,
                    placeholder = slot.weight.isEmpty(),
                    onClick = { onCellTap(SlotField.WEIGHT) },
                    onSwipeStep = { delta -> onSwipeStep(SlotField.WEIGHT, delta) },
                    modifier = Modifier.weight(1f)
                )
                SheetFieldCell(
                    label = "RPE",
                    value = slot.rpe,
                    shape = inputCellShape,
                    onClick = { onCellTap(SlotField.RPE) },
                    onSwipeStep = { delta -> onSwipeStep(SlotField.RPE, delta) },
                    modifier = Modifier.weight(1f)
                )
            }
            updatedByWorkoutLine(slot.previousTargetWeight, slot.weight.toDoubleOrNull())?.let { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (backoffStrategy != null && topWeight != null && previewBackoffs.isNotEmpty()) {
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
                        SheetGroupLabel("What the log will show")
                        PreviewRow(
                            label = "Top set",
                            value = logTopSetLine(
                                slot = slot,
                                topWeight = topWeight,
                                reps = displayReps,
                                nextRpe = nextSessionRpe
                            ),
                            detail = if (nextSessionReps != null || nextSessionRpe != null) "From last session" else null
                        )
                        PreviewRow(
                            label = "Back-offs",
                            value = logBackoffLine(previewBackoffs.first(), previewBackoffs.size),
                            detail = backoffPercentLine(
                                topWeight,
                                backoffStrategy.backoffPercentage,
                                backoffStrategy.smallestIncrementKg
                            )
                        )
                    }
                }
            }
            IronLogSettingRow(
                icon = Lucide.NotebookPen,
                label = "Notes",
                subtitle = slot.notes?.takeIf { it.isNotBlank() },
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onEditNotes()
                }
            ) {
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Box {
                IronLogSettingRow(
                    icon = Lucide.Timer,
                    label = "Default rest timer",
                    subtitle = restSeconds?.let { formatRestTime(it) }
                        ?: "Default (${formatRestTime(defaultRestSeconds)})",
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        showRestMenu = true
                    }
                ) {
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IronLogOverflowMenu(
                    expanded = showRestMenu,
                    onDismissRequest = { showRestMenu = false },
                    header = restSeconds
                        ?.let { "Rest time · ${formatRestTime(it)}" }
                        ?: "Rest time"
                ) {
                    RestTimePresets.forEach { seconds ->
                        val isCurrent = restSeconds == seconds
                        DropdownMenuItem(
                            text = { Text(formatRestTime(seconds)) },
                            trailingIcon = if (isCurrent) {
                                {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else null,
                            onClick = {
                                haptic.perform(TouchRole.TICK)
                                showRestMenu = false
                                onSetRestSeconds(seconds)
                            }
                        )
                    }
                }
            }
            IronLogSettingRow(
                icon = Lucide.ArrowLeftRight,
                label = "Replace exercise",
                onClick = {
                    haptic.perform(TouchRole.TICK)
                    onReplace()
                }
            ) {
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProgressionButton(preset: ProgressionPreset, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptic.perform(TouchRole.TICK)
            onClick()
        },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = PrimaryActionHeight)
                .padding(start = 16.dp, top = 8.dp, end = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Progression",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = preset.tagLabel(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// #35: back-off-sættet er ét top-sæt plus strategiens back-offs (ProgressionEngine.topSetCount).
internal fun backoffSetsText(reps: String, backoffCount: Int): String =
    "1 × $reps + $backoffCount back-off"

/** The Sets cell describes the slot's own reps, not the reps the next session may start with (R7:LOGIC-009). */
internal fun lockedSetsText(slot: ExerciseSlotDraft, backoffCount: Int?): String =
    backoffCount?.let { backoffSetsText(slot.reps, it) } ?: slot.sets

/** Loggen starter med næste pas' RPE, når den findes, ellers slottets (som LoggingRepository, #76). */
internal fun logTopSetLine(slot: ExerciseSlotDraft, topWeight: Double, reps: String, nextRpe: Float? = null): String =
    buildString {
        append("1 × $reps · ${formatWeight(topWeight)} kg")
        val rpe = nextRpe?.takeIf { it > 0f }?.let { formatRpeTarget(it) } ?: formatRpeText(slot.rpe)
        if (rpe.isNotBlank()) append(" $rpe")
    }

/** Shared by both previews: computed kg on the 0,1 kg step with no bare ".0", as the board shows "85 kg". */
internal fun logBackoffLine(backoff: ProgressionEngine.BackoffMetrics, count: Int): String =
    "$count × ${backoff.reps} · ${trimmedKg(backoff.weight)} kg ${formatRpeTarget(backoff.rpe)}"

/** Hele regnestykket ét sted (R9:UX-039): "85% of 102.5 kg = 87.1 → 85 kg"; pilen vises kun, når trinnet ændrer kg. */
internal fun backoffPercentLine(
    topWeight: Double,
    percentage: Float,
    smallestIncrementKg: Float = 0.1f
): String {
    val raw = topWeight * percentage
    val floored = ProgressionEngine.floorToIncrement(raw, smallestIncrementKg)
    val percent = formatPercent(percentage * 100)
    val top = trimmedKg(topWeight)
    val rawShown = trimmedKg(raw)
    val flooredShown = trimmedKg(floored)
    return if (rawShown != flooredShown) {
        "$percent of $top kg = $rawShown → $flooredShown kg"
    } else {
        "$percent of $top kg = $flooredShown kg"
    }
}

private fun trimmedKg(kg: Double): String = formatComputedKg(kg).trimEnd('0').trimEnd('.')

/** SlotEdit note when a finished session moved the weight; null when nothing was replaced or it is back where it was. */
internal fun updatedByWorkoutLine(previousKg: Double?, currentKg: Double?): String? =
    previousKg?.takeIf { currentKg != null && kotlin.math.abs(it - currentKg) > 1e-9 }
        ?.let { "Updated by workout · was ${trimmedKg(it)} kg" }

/** Sets-forklaringen under felterne; "the block" nævnes kun ved BLOCK_DEFAULT (#93.3).
 *  Back-off-antal redigeres i Custom, ikke i Manual, som også fjerner vægtprogressionen (R9:UX-019). */
internal fun setsFollowText(preset: ProgressionPreset, blockLabel: String?, backoffCount: Int): String {
    val follow = if (preset == ProgressionPreset.BLOCK_DEFAULT) {
        "Sets follow the block" + blockLabel?.let { " ($it)" }.orEmpty()
    } else {
        "Sets follow the progression"
    }
    val backoffs = if (backoffCount == 1) "1 back-off" else "$backoffCount back-offs"
    return "$follow: $backoffs. Change Progression to Custom to set them yourself."
}

/** Reps-feltet bærer overleveringen fra sidste pas, så felt, top-sæt og back-off ikke giver tre tal (R9:UX-039). */
internal fun repsCellText(slot: ExerciseSlotDraft, nextSessionReps: Int?): String =
    nextSessionReps
        ?.takeIf { it.toString() != slot.reps.trim() }
        ?.let { "${slot.reps}→$it" }
        ?: slot.reps

internal fun prescriptionText(slot: ExerciseSlotDraft, backoffCount: Int?): String {
    val sets = if (backoffCount != null) backoffSetsText(slot.reps, backoffCount)
    else "${slot.sets} × ${slot.reps}"
    val load = slot.weight.takeIf { it.isNotBlank() }?.let { "$it kg" }
    val rpe = slot.rpe.takeIf { it.isNotBlank() }?.let { " ${formatRpeText(it)}" }.orEmpty()
    return listOfNotNull(sets, load).joinToString(" · ") + rpe
}

internal fun equipmentText(slot: ExerciseSlotDraft): String? {
    val equipment = slot.equipment?.uppercase(Locale.ENGLISH)
    val brand = brandDisplayName(slot.brand).takeIf { equipment in BrandedEquipment }
    return equipmentBrandText(equipment, brand)
}

private val BrandedEquipment = setOf("MACHINE", "CABLE")
