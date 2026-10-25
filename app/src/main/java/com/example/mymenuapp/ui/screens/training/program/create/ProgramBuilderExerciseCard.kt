package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.GripVertical
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.NotebookPen
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.volume.stripCode
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogSettingRow
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.formatRpeText
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.screens.training.log.ExerciseNotesSheet
import com.example.mymenuapp.ui.theme.CardHairline
import com.example.mymenuapp.ui.theme.CardShadowElevation
import com.example.mymenuapp.ui.theme.IronLogCompactShape
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.activeCell
import com.example.mymenuapp.ui.theme.perform
import kotlinx.serialization.json.Json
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
    isActive: Boolean = false,
    index: Int = 0,
    count: Int = 1,
    modifier: Modifier = Modifier
) {
    var showEditSheet by rememberSaveable { mutableStateOf(false) }
    var showStrategySheet by rememberSaveable { mutableStateOf(false) }
    var showCustomConfig by rememberSaveable { mutableStateOf(false) }
    var showSetsInfo by rememberSaveable { mutableStateOf(false) }
    var showNotesSheet by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }

    val backoffStrategy = remember(slot.progressionStrategyJson) {
        slot.progressionStrategyJson
            ?.let { runCatching { jsonParser.decodeFromString<ProgressionStrategy>(it) }.getOrNull() }
            ?.takeIf { ProgressionEngine.producesBackoffs(it) } as? ProgressionStrategy.RpeAuto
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

    val doubleProgression = remember(slot.progressionStrategyJson) {
        slot.progressionStrategyJson
            ?.let { runCatching { jsonParser.decodeFromString<ProgressionStrategy>(it) }.getOrNull() }
            as? ProgressionStrategy.DoubleProgression
    }
    val doubleMinReps = doubleProgression?.minReps ?: slot.reps.toIntOrNull() ?: 8
    val doubleMaxReps = doubleProgression?.maxReps ?: doubleMinReps + 4

    val blockLabel = remember(blockPreview) {
        blockPreview?.let { "${it.blockType.stripCode} week ${it.weekInBlock}" }
    }
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        onClick = { showEditSheet = true },
        modifier = modifier.fillMaxWidth(),
        shape = slotCardShape(index, count),
        color = MaterialTheme.colorScheme.surfaceContainer,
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
            verticalAlignment = Alignment.Top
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = slot.exerciseName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier.heightIn(min = SecondaryActionHeight),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Surface(
                            onClick = { showStrategySheet = true },
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest
                        ) {
                            Text(
                                text = slot.progressionPreset.tagLabel(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Text(
                    text = buildAnnotatedString {
                        equipmentText(slot)?.let { equipment ->
                            withStyle(SpanStyle(color = mutedColor)) {
                                append(equipment)
                                append(" · ")
                            }
                        }
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                            append(prescriptionText(slot, backoffCount))
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (showEditSheet) {
        ExerciseSlotEditSheet(
            slot = slot,
            dayName = dayName,
            blockLabel = blockLabel,
            backoffCount = backoffCount,
            setsLocked = backoffStrategy != null,
            onDismiss = { showEditSheet = false },
            onCellTap = { field ->
                showEditSheet = false
                onCellTap(field)
            },
            onSwipeStep = onSwipeStep,
            onShowSetsInfo = { showSetsInfo = true },
            onEditPreset = {
                showEditSheet = false
                showStrategySheet = true
            },
            onEditNotes = {
                showEditSheet = false
                showNotesSheet = true
            },
            onRemove = {
                showEditSheet = false
                showDeleteConfirm = true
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
            minReps = doubleMinReps,
            maxReps = doubleMaxReps,
            onDoubleProgressionRange = onSetDoubleProgressionRange,
            onSelectPreset = { preset ->
                if (preset != ProgressionPreset.DOUBLE_PROGRESSION) showStrategySheet = false
                onUpdatePreset(preset)
            },
            onOpenCustom = {
                showStrategySheet = false
                showCustomConfig = true
            },
            onDismiss = { showStrategySheet = false }
        )
    }
    if (showCustomConfig) {
        CustomProgressionBottomSheet(
            jsonParser = jsonParser,
            initialJson = slot.progressionStrategyJson,
            slot = slot,
            onDismiss = { showCustomConfig = false },
            onSave = { json, rpe, reps, increment ->
                showCustomConfig = false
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
            onFetchHistoryNotes = onFetchHistoryNotes
        )
    }
    if (showDeleteConfirm) {
        IronLogConfirmDialog(
            title = "Delete exercise?",
            body = "Remove ${slot.exerciseName} from this day?",
            confirmLabel = "Delete",
            onConfirm = {
                showDeleteConfirm = false
                onRemove()
            },
            onDismiss = { showDeleteConfirm = false }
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

// Felt-celler har 24dp-ender, stepperne 28dp (pill ved 56dp) — DESIGN.md §Spacing & radius.
private fun fieldCellShape(index: Int, count: Int, end: Dp = 24.dp): Shape = RoundedCornerShape(
    topStart = if (index == 0) end else 6.dp,
    bottomStart = if (index == 0) end else 6.dp,
    topEnd = if (index == count - 1) end else 6.dp,
    bottomEnd = if (index == count - 1) end else 6.dp
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseSlotEditSheet(
    slot: ExerciseSlotDraft,
    dayName: String?,
    blockLabel: String?,
    backoffCount: Int?,
    setsLocked: Boolean,
    onDismiss: () -> Unit,
    onCellTap: (SlotField) -> Unit,
    onSwipeStep: (SlotField, Int) -> Unit,
    onShowSetsInfo: () -> Unit,
    onEditPreset: () -> Unit,
    onEditNotes: () -> Unit,
    onRemove: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val subtitle = listOfNotNull(
        dayName?.takeIf { it.isNotBlank() },
        equipmentText(slot),
        blockLabel
    ).joinToString(" · ").takeIf { it.isNotEmpty() }
    val lockedSetsValue = backoffCount?.let { "${slot.sets} + $it B" } ?: slot.sets
    val stepLabel = formatWeight(slot.preferredIncrementKg.toDouble())

    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        header = {
            IronLogSheetHeader(
                onClose = onDismiss,
                subtitle = subtitle,
                closeContentDescription = "Close ${slot.exerciseName}"
            ) {
                Text(
                    text = slot.exerciseName,
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.semantics { heading() }
                )
            }
        },
        footer = {
            IronLogTertiaryButton(
                onClick = {
                    haptic.perform(TouchRole.REJECT)
                    onRemove()
                },
                height = PrimaryActionHeight,
                shape = PillShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Remove from day",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ProgressionButton(preset = slot.progressionPreset, onClick = onEditPreset)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                SheetFieldCell(
                    label = "Sets",
                    value = lockedSetsValue,
                    shape = fieldCellShape(0, 4),
                    locked = setsLocked,
                    onClick = { if (setsLocked) onShowSetsInfo() else onCellTap(SlotField.SETS) },
                    onSwipeStep = if (setsLocked) null else ({ delta -> onSwipeStep(SlotField.SETS, delta) }),
                    modifier = Modifier.weight(1f)
                )
                SheetFieldCell(
                    label = "Reps",
                    value = slot.reps,
                    shape = fieldCellShape(1, 4),
                    onClick = { onCellTap(SlotField.REPS) },
                    onSwipeStep = { delta -> onSwipeStep(SlotField.REPS, delta) },
                    modifier = Modifier.weight(1f)
                )
                SheetFieldCell(
                    label = "kg",
                    value = slot.weight.ifEmpty { "-" },
                    shape = fieldCellShape(2, 4),
                    placeholder = slot.weight.isEmpty(),
                    onClick = { onCellTap(SlotField.WEIGHT) },
                    onSwipeStep = { delta -> onSwipeStep(SlotField.WEIGHT, delta) },
                    modifier = Modifier.weight(1f)
                )
                SheetFieldCell(
                    label = "RPE",
                    value = slot.rpe,
                    shape = fieldCellShape(3, 4),
                    onClick = { onCellTap(SlotField.RPE) },
                    onSwipeStep = { delta -> onSwipeStep(SlotField.RPE, delta) },
                    modifier = Modifier.weight(1f)
                )
            }
            if (setsLocked && backoffCount != null && backoffCount > 0) {
                Text(
                    text = "Sets follow the block: ${blockLabel ?: "the block"} gives " +
                        (if (backoffCount == 1) "1 back-off" else "$backoffCount back-offs") +
                        ". Change Progression to Manual to set them yourself.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            WeightStepperRow(
                weight = slot.weight,
                stepLabel = stepLabel,
                onStep = { delta -> onSwipeStep(SlotField.WEIGHT, delta) },
                onEdit = { onCellTap(SlotField.WEIGHT) }
            )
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeightStepperRow(
    weight: String,
    stepLabel: String,
    onStep: (Int) -> Unit,
    onEdit: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        StepperButton(
            text = "−$stepLabel",
            shape = fieldCellShape(0, 3, end = 28.dp),
            onClick = {
                haptic.perform(TouchRole.TICK)
                onStep(-1)
            },
            modifier = Modifier.width(64.dp)
        )
        Surface(
            onClick = onEdit,
            shape = IronLogCompactShape,
            color = activeCell,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier.weight(1f).height(PrimaryActionHeight)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = weight.ifEmpty { "—" },
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }
        StepperButton(
            text = "+$stepLabel",
            shape = fieldCellShape(2, 3, end = 28.dp),
            onClick = {
                haptic.perform(TouchRole.TICK)
                onStep(1)
            },
            modifier = Modifier.width(64.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StepperButton(
    text: String,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = shape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = modifier.height(PrimaryActionHeight)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

internal fun prescriptionText(slot: ExerciseSlotDraft, backoffCount: Int?): String {
    val sets = if (backoffCount != null) {
        val backOffs = if (backoffCount == 1) "back-off" else "back-offs"
        "${slot.sets} × ${slot.reps} + $backoffCount $backOffs"
    } else "${slot.sets} × ${slot.reps}"
    val rpe = slot.rpe.takeIf { it.isNotBlank() }?.let { " ${formatRpeText(it)}" }.orEmpty()
    val load = slot.weight.takeIf { it.isNotBlank() }?.let { "$it kg" }
    return listOfNotNull("$sets$rpe", load).joinToString(" · ")
}

internal fun equipmentText(slot: ExerciseSlotDraft): String? {
    val equipment = slot.equipment
        ?.takeIf { it.isNotBlank() }
        ?.lowercase(Locale.ENGLISH)
        ?.replaceFirstChar { it.uppercase(Locale.ENGLISH) }
    val brand = slot.brand?.takeIf {
        it.isNotBlank() && slot.equipment?.uppercase(Locale.ENGLISH) in BrandedEquipment
    }
    return listOfNotNull(equipment, brand).joinToString(" · ").takeIf { it.isNotEmpty() }
}

private val BrandedEquipment = setOf("MACHINE", "CABLE")
