package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Dumbbell
import com.composables.icons.lucide.GripVertical
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.NotebookPen
import com.composables.icons.lucide.SlidersHorizontal
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.TrendingUp
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogSettingRow
import com.example.mymenuapp.ui.components.IronLogSheetHeader
import com.example.mymenuapp.ui.components.IronLogSheetSection
import com.example.mymenuapp.ui.components.IronLogBottomSheet
import com.example.mymenuapp.ui.components.displayName
import com.example.mymenuapp.ui.screens.training.log.ExerciseNotesSheet
import com.example.mymenuapp.ui.theme.CardShadowElevation
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.IronLogCompactShape
import com.example.mymenuapp.ui.theme.LocalIsDarkTheme
import com.example.mymenuapp.ui.theme.TouchRole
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

    Surface(
        onClick = { showEditSheet = true },
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = if (LocalIsDarkTheme.current ?: isSystemInDarkTheme()) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        shadowElevation = CardShadowElevation,
        border = if (isActive) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, top = 12.dp, end = 12.dp, bottom = 12.dp),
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
                Text(
                    text = slot.exerciseName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                equipmentText(slot)?.let { equipment ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Lucide.Dumbbell,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = equipment,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
                Text(
                    text = prescriptionText(slot, backoffCount),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = DataFontFamily,
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                muscleText(slot)?.let { muscles ->
                    Text(
                        text = muscles,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(
                modifier = Modifier.heightIn(min = 48.dp),
                contentAlignment = Alignment.TopEnd
            ) {
                Surface(
                    onClick = { showStrategySheet = true },
                    shape = IronLogCompactShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = slot.progressionPreset.tagLabel(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }

    if (showEditSheet) {
        ExerciseSlotEditSheet(
            slot = slot,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseSlotEditSheet(
    slot: ExerciseSlotDraft,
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
    IronLogBottomSheet(
        onDismissRequest = onDismiss,
        header = {
            IronLogSheetHeader(
                onClose = onDismiss,
                icon = Lucide.SlidersHorizontal,
                subtitle = listOfNotNull(equipmentText(slot), muscleText(slot))
                    .joinToString(" · ")
                    .takeIf { it.isNotEmpty() },
                closeContentDescription = "Close ${slot.exerciseName}"
            ) {
                Text(
                    text = slot.exerciseName,
                    modifier = Modifier.semantics { heading() }
                )
            }
        }
    ) {
        IronLogSheetSection(title = "Prescription") {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SheetValueCell(
                    label = "Sets",
                    value = slot.sets,
                    modifier = Modifier.weight(1f),
                    locked = setsLocked,
                    onClick = { if (setsLocked) onShowSetsInfo() else onCellTap(SlotField.SETS) },
                    onSwipeStep = if (setsLocked) null else ({ delta -> onSwipeStep(SlotField.SETS, delta) })
                )
                SheetValueCell(
                    label = "Kg",
                    value = slot.weight.ifEmpty { "-" },
                    modifier = Modifier.weight(1f),
                    placeholder = slot.weight.isEmpty(),
                    onClick = { onCellTap(SlotField.WEIGHT) },
                    onSwipeStep = { delta -> onSwipeStep(SlotField.WEIGHT, delta) }
                )
                SheetValueCell(
                    label = "Reps",
                    value = slot.reps,
                    modifier = Modifier.weight(1f),
                    onClick = { onCellTap(SlotField.REPS) },
                    onSwipeStep = { delta -> onSwipeStep(SlotField.REPS, delta) }
                )
                SheetValueCell(
                    label = "RPE",
                    value = slot.rpe,
                    modifier = Modifier.weight(1f),
                    onClick = { onCellTap(SlotField.RPE) },
                    onSwipeStep = { delta -> onSwipeStep(SlotField.RPE, delta) }
                )
            }
        }
        IronLogSettingRow(
            icon = Lucide.TrendingUp,
            label = "Progression",
            subtitle = slot.progressionPreset.tagLabel(),
            onClick = {
                haptic.perform(TouchRole.TICK)
                onEditPreset()
            }
        ) {
            Icon(
                Icons.Default.ChevronRight,
                null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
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
                null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        IronLogSettingRow(
            icon = Lucide.Trash2,
            label = "Delete exercise",
            onClick = {
                haptic.perform(TouchRole.REJECT)
                onRemove()
            }
        ) {
            Icon(
                Lucide.Trash2,
                null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SheetValueCell(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    locked: Boolean = false,
    placeholder: Boolean = false,
    onSwipeStep: ((Int) -> Unit)? = null
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        GridCell(
            value = value,
            isFocused = false,
            modifier = Modifier.fillMaxWidth(),
            onClick = onClick,
            onSwipeStep = onSwipeStep,
            placeholderStyle = placeholder,
            locked = locked,
            marker = if (locked) "*" else null
        )
    }
}

@Composable
internal fun AddExerciseButton(
    dayName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = MaterialTheme.colorScheme.outline
    val dash = remember { PathEffect.dashPathEffect(floatArrayOf(12f, 8f)) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(MaterialTheme.shapes.large)
            .clickable(onClickLabel = "Add exercise to $dayName", onClick = onClick)
            .drawBehind {
                val stroke = 2.dp.toPx()
                drawRoundRect(
                    color = borderColor,
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(12.dp.toPx()),
                    style = Stroke(width = stroke, pathEffect = dash)
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Default.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Add exercise",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

internal fun prescriptionText(slot: ExerciseSlotDraft, backoffCount: Int?): String {
    val sets = if (backoffCount != null) "1 + $backoffCount" else "${slot.sets} × ${slot.reps}"
    val load = slot.weight.takeIf { it.isNotBlank() }?.let { "$it kg" }
    return listOfNotNull("$sets @ ${slot.rpe}", load).joinToString(" · ")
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

internal fun muscleText(slot: ExerciseSlotDraft): String? =
    slot.primaryMuscles
        .takeIf { it.isNotEmpty() }
        ?.joinToString(" · ") { it.displayName() }

private val BrandedEquipment = setOf("MACHINE", "CABLE")
