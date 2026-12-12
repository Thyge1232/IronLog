package com.example.mymenuapp.ui.screens.training.log

import android.graphics.Matrix
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.mymenuapp.ui.theme.CelebrationSpring
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.motionEnabled
import com.example.mymenuapp.ui.theme.perform
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.toPath
import androidx.graphics.shapes.transformed
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.PlateCalculator
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.ui.components.DoneWavePolygon
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.example.mymenuapp.ui.components.RestTimePresets
import com.example.mymenuapp.ui.components.RowChevron
import com.example.mymenuapp.ui.components.RowInstruction
import com.example.mymenuapp.ui.components.RowMeta
import com.example.mymenuapp.ui.components.RowTrailingIconButton
import com.example.mymenuapp.ui.components.formatRestTime
import com.example.mymenuapp.ui.components.formatSetSummary
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.screens.training.exercises.library.brandDisplayName
import com.example.mymenuapp.ui.screens.training.program.create.tagLabel
import com.example.mymenuapp.ui.theme.CardContainer
import com.example.mymenuapp.ui.theme.CardDefaultBorder
import com.example.mymenuapp.ui.theme.CardShadowElevation
import com.example.mymenuapp.ui.theme.CollapsedExerciseCardHeight
import com.example.mymenuapp.ui.theme.HighlightAlpha
import com.example.mymenuapp.ui.theme.InputShape
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.signalPalette
import com.composables.icons.lucide.ArrowLeftRight
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.CircleMinus
import com.composables.icons.lucide.Disc
import com.composables.icons.lucide.EllipsisVertical
import com.composables.icons.lucide.Flame
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.NotebookPen
import com.composables.icons.lucide.Pin
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Timer
import com.composables.icons.lucide.Trash2
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.Locale

private val CardPadding = 16.dp
private val CardEndPadding = 8.dp
private const val EquipmentMetaStackFontScale = 1.15f

internal fun shouldStackEquipmentMeta(fontScale: Float): Boolean =
    fontScale > EquipmentMetaStackFontScale

@Composable
fun ExerciseGridCard(
    item: ExerciseWithSets,
    activeFocusTarget: FocusTarget?,
    isExpanded: Boolean,
    onToggleExpand: (Boolean) -> Unit,
    activeInputFlow: StateFlow<ActiveInputTarget?>,
    onCellTap: (Long, Long, AdjustType, String) -> Unit,
    onLogSet: (Long, Boolean) -> Unit,
    onUpdateSet: (setId: Long, weight: Double, reps: Int, rpe: Float?) -> Unit,
    onSwap: () -> Unit,
    isDragging: Boolean = false,
    onAddSet: () -> Unit,
    onDeleteSet: (Long) -> Unit,
    onDeleteExercise: () -> Unit,
    onSaveNotes: (String?) -> Unit,
    today: LocalDate,
    onSetRestSeconds: (Int) -> Unit = {},
    currentRestSeconds: Int? = null,
    dragHandleModifier: Modifier? = null,
    isReadOnly: Boolean = false,
    setsEditable: Boolean = false,
    onFetchHistoryNotes: suspend (Long) -> List<Pair<String, String>> = { emptyList() },
    onEditExercise: () -> Unit = {},
    onSavePinnedNotes: ((String?) -> Unit)? = null,
    plate25KgEnabled: Boolean = false,
    plate125KgEnabled: Boolean = true,
    checkedWarmupSteps: Set<Int> = emptySet(),
    onToggleWarmupStep: ((Int) -> Unit)? = null,
    onStartWarmupRest: ((Int) -> Unit)? = null,
    onCopyPreviousSet: ((Long, PreviousSetUi) -> Unit)? = null,
    onLockedRowTap: (() -> Unit)? = null,
    externalDeleteMode: Boolean? = null,
    onExternalDeleteModeChange: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var localDeleteMode by remember { mutableStateOf(false) }
    val isDeleteMode = externalDeleteMode ?: localDeleteMode
    val setDeleteMode: (Boolean) -> Unit = { next ->
        if (onExternalDeleteModeChange != null) onExternalDeleteModeChange(next)
        else localDeleteMode = next
    }
    var showDeleteExerciseDialog by rememberSaveable { mutableStateOf(false) }
    var showRowMenu by remember { mutableStateOf(false) }
    var showRestMenu by remember { mutableStateOf(false) }
    var showSwapDialog by rememberSaveable { mutableStateOf(false) }
    var showNotesDialog by rememberSaveable { mutableStateOf(false) }
    var showPlateCalculatorSheet by rememberSaveable { mutableStateOf(false) }
    var showWarmupSheet by rememberSaveable { mutableStateOf(false) }
    val currentOnLogSet by rememberUpdatedState(onLogSet)
    val currentOnUpdateSet by rememberUpdatedState(onUpdateSet)
    val currentOnCellTap by rememberUpdatedState(onCellTap)

    val onToggleCompletedMemo = remember(item.exercise.id) {
        { setId: Long, completed: Boolean -> currentOnLogSet(setId, completed) }
    }
    val onUpdateSetMemo = remember(item.exercise.id) {
        { setId: Long, w: Double, r: Int, rpe: Float? -> currentOnUpdateSet(setId, w, r, rpe) }
    }
    val onCellTapMemo = remember(item.exercise.id) {
        { setId: Long, type: AdjustType, valStr: String ->
            currentOnCellTap(
                item.exercise.id,
                setId,
                type,
                valStr
            )
        }
    }
    val setReadOnly = isReadOnly && !setsEditable
    LaunchedEffect(isExpanded, setReadOnly) {
        if (!isExpanded || setReadOnly) setDeleteMode(false)
    }
    // Numpad'ens overkant må ikke dække den aktive sæt-række; rækken beder listen scrolle sig fri (B3-05).
    val activeSetId = if (isExpanded) {
        val exerciseId = item.exercise.id
        val activeSetFlow = remember(activeInputFlow, exerciseId) {
            activeInputFlow
                .map { target -> target?.takeIf { it.exerciseId == exerciseId }?.setId }
                .distinctUntilChanged()
        }
        activeSetFlow.collectAsStateWithLifecycle(
            initialValue = activeInputFlow.value?.takeIf { it.exerciseId == exerciseId }?.setId
        ).value
    } else {
        null
    }
    val exerciseName = item.template?.name ?: "Exercise"
    val equipmentTag = remember(item.template?.equipment, item.template?.brand) {
        equipmentLabel(item.template?.equipment, item.template?.brand)
    }
    val presetLabel = remember(item.progressionPreset) { item.progressionPreset.tagLabel() }
    val backoffSuffix = remember(item.progressionStrategy) {
        backoffTargetSuffix(item.progressionStrategy)
    }
    val targetRx = remember(item.targetDisplay) { item.targetDisplay?.removePrefix("→ ") }
    // Target line's own weight, kept for the plate base when no set has been filled in yet.
    val targetWeightKg = remember(item.exercise, item.progressionStrategy) {
        val ex = item.exercise
        val next = ex.nextSessionTargetWeight
        if (next != null && next > 0.0 &&
            ex.nextSessionTargetReps != null && ex.nextSessionTargetRpe != null
        ) {
            next
        } else if (item.progressionStrategy is ProgressionStrategy.RpeAuto) {
            ex.targetWeight?.takeIf { it > 0.0 }
        } else {
            null
        }
    }
    val plateBaseKg = remember(item.template?.equipment, item.template?.startingWeightKg) {
        plateBaseWeightKg(item.template?.equipment, item.template?.startingWeightKg)
    }
    val availablePlatesKg = remember(plate25KgEnabled, plate125KgEnabled) {
        PlateCalculator.availablePlates(plate25KgEnabled, plate125KgEnabled)
    }
    // The plates follow the set being worked, not the unchanged target (LOGIC-027).
    val activeSetWeightKg = remember(item.sets, activeSetId) {
        item.sets.firstOrNull { it.id == activeSetId }?.weight
    }
    val plateWeightKg = remember(targetWeightKg, activeSetWeightKg, item.sets) {
        plateWeightForLine(targetWeightKg, activeSetWeightKg, item.sets)
    }
    val plateLine = remember(plateWeightKg, plateBaseKg, availablePlatesKg) {
        plateLineText(plateWeightKg, plateBaseKg, availablePlatesKg)
    }
    // B2-02: last completed workout's top set, so a back-off never reads as the progression (LOGIC-010).
    val lastLine = remember(item.history, item.progressionStrategy) {
        lastSessionLine(item.history, item.progressionStrategy)
    }
    // Back-off-procenten kvalificeres med det sæt, den følger (LOGIC-024).
    val topSetWeight = remember(item.sets, item.suggestedWeight) {
        topSetWeightKg(item.sets, item.suggestedWeight)
    }
    val nextSessionDisplay = remember(
        isReadOnly, item.exercise.nextSessionTargetWeight, item.exercise.nextSessionTargetReps,
        item.exercise.nextSessionTargetRpe, item.sets
    ) {
        if (!isReadOnly) null else buildNextSessionDisplay(
            nextWeight = item.exercise.nextSessionTargetWeight,
            nextReps = item.exercise.nextSessionTargetReps,
            nextRpe = item.exercise.nextSessionTargetRpe,
            sets = item.sets
        )
    }
    // At 1,5× and up the collapsed target line needs two lines instead of an ellipsis (A11Y-008).
    val fontScale = LocalDensity.current.fontScale

    if (showDeleteExerciseDialog) {
        IronLogConfirmDialog(
            title = "Delete exercise?",
            body = deleteExerciseDialogBody(exerciseName, item.sets.count { it.isCompleted }),
            confirmLabel = "Delete",
            onConfirm = { onDeleteExercise(); showDeleteExerciseDialog = false },
            onDismiss = { showDeleteExerciseDialog = false },
            icon = Lucide.Trash2
        )
    }
    if (showSwapDialog) {
        IronLogConfirmDialog(
            title = "Swap exercise?",
            body = "Logged sets stay on $exerciseName. The new exercise gets its own sets. You can undo it.",
            confirmLabel = "Swap",
            onConfirm = { showSwapDialog = false; onSwap() },
            onDismiss = { showSwapDialog = false },
            destructive = false,
            icon = Lucide.ArrowLeftRight
        )
    }
    if (showNotesDialog) {
        ExerciseNotesSheet(
            exerciseName = exerciseName,
            initialNotes = item.exercise.notes.orEmpty(),
            exerciseId = item.exercise.exerciseId,
            onDismiss = { showNotesDialog = false },
            onSaveNotes = { newNotes ->
                onSaveNotes(newNotes)
                showNotesDialog = false
            },
            onFetchHistoryNotes = onFetchHistoryNotes,
            today = today,
            initialPinnedNotes = item.setupCue.orEmpty(),
            onSavePinnedNotes = onSavePinnedNotes
        )
    }
    if (showPlateCalculatorSheet && plateBaseKg != null) {
        val targetSet = item.sets.firstOrNull { it.id == activeSetId }
            ?: item.sets.firstOrNull { !it.isCompleted }
        val onApplyWeight: ((Double) -> Unit)? = if (!setReadOnly && targetSet != null) {
            { chosenWeight ->
                onUpdateSet(targetSet.id, chosenWeight, targetSet.reps, targetSet.rpe)
                showPlateCalculatorSheet = false
            }
        } else null
        PlateCalculatorSheet(
            exerciseName = exerciseName,
            initialWeightKg = plateWeightKg ?: plateBaseKg,
            barWeightKg = plateBaseKg,
            availablePlatesKg = availablePlatesKg,
            onDismiss = { showPlateCalculatorSheet = false },
            onApplyWeight = onApplyWeight
        )
    }
    if (showWarmupSheet) {
        val warmupBarKg = plateBaseKg ?: item.template?.startingWeightKg?.toDouble() ?: 0.0
        val warmupWorkingKg = plateWeightKg ?: topSetWeight ?: 0.0
        WarmupRampSheet(
            exerciseName = exerciseName,
            workingWeightKg = warmupWorkingKg,
            barWeightKg = warmupBarKg,
            incrementKg = item.template?.preferredIncrementKg?.toDouble() ?: 2.5,
            availablePlatesKg = availablePlatesKg,
            checkedSteps = checkedWarmupSteps,
            onToggleStep = { step -> onToggleWarmupStep?.invoke(step) },
            onStartWarmupRest = { sec -> onStartWarmupRest?.invoke(sec) },
            onDismiss = { showWarmupSheet = false }
        )
    }

    val accentColor = MaterialTheme.colorScheme.primary
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = CardDefaultBorder,
        shadowElevation = CardShadowElevation,
        color = if (isDragging) MaterialTheme.colorScheme.primaryContainer
        else if (showRowMenu) MaterialTheme.colorScheme.primary.copy(alpha = HighlightAlpha)
            .compositeOver(CardContainer)
        else CardContainer
    ) {
        Column(
            modifier = if (isExpanded) {
                Modifier.drawBehind {
                    drawRect(
                        color = accentColor,
                        topLeft = Offset.Zero,
                        size = Size(3.dp.toPx(), size.height)
                    )
                }
            } else {
                Modifier
            }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = CollapsedExerciseCardHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true),
                        onClickLabel = if (isExpanded) "Collapse" else "Expand",
                        role = Role.Button,
                        onClick = { onToggleExpand(!isExpanded) }
                    )
                    .semantics { stateDescription = if (isExpanded) "Expanded" else "Collapsed" }
                    .then(dragHandleModifier ?: Modifier)
                    .padding(
                        start = CardPadding,
                        end = CardEndPadding,
                        top = if (isExpanded) 16.dp else 8.dp,
                        bottom = 8.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val stackEquipment = shouldStackEquipmentMeta(fontScale)
                    if (stackEquipment) {
                        Text(
                            text = exerciseName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = if (isExpanded) 2 else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        equipmentTag?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        // Navnet måles før udstyret; vægten sidder kun på udstyret, så det viger (UI-03).
                        Row {
                            Text(
                                text = exerciseName,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = if (isExpanded) 2 else 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.alignByBaseline()
                            )
                            equipmentTag?.let {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .alignByBaseline()
                                )
                            }
                        }
                    }
                    if (isExpanded) {
                        if (isReadOnly) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                targetRx?.let {
                                    RowInstruction(it)
                                    if (presetLabel != null) {
                                        Text(
                                            text = " · ",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                presetLabel?.let { tag ->
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                            }
                            nextSessionDisplay?.let { RowMeta(it) }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (presetLabel != null || targetRx != null) {
                                    val targetMaxLines = if (fontScale >= 1.3f) 2 else 1
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        targetRx?.let { rx ->
                                            Text(
                                                text = rx,
                                                style = rxStyle,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = targetMaxLines,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            backoffSuffix?.let { suffix ->
                                                Text(
                                                    text = suffix,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = targetMaxLines,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (presetLabel != null) {
                                                Text(
                                                    text = "·",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        presetLabel?.let { tag ->
                                            Text(
                                                text = tag,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = targetMaxLines,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                plateLine?.let { line ->
                                    if (plateBaseKg != null) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                                .clip(InputShape)
                                                .clickable(
                                                    onClickLabel = "Open plate calculator",
                                                    role = Role.Button,
                                                    onClick = { showPlateCalculatorSheet = true }
                                                )
                                                .padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Lucide.Disc,
                                                contentDescription = null,
                                                tint = TextBlue,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = line,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextBlue,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = line,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                lastLine?.let { RowMeta(it) }
                            }
                        }
                    } else {
                        // Preset only in the expanded header; on a collapsed card it is noise (UX-030).
                        Row {
                            targetRx?.let { rx ->
                                Text(
                                    text = rx,
                                    style = rxStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = if (fontScale >= 1.5f) 2 else 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        item.setupCue?.takeIf { it.isNotBlank() }?.let { cue ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Lucide.Pin,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = cue,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                ExercisePrBadge(item.isPrInSession)
                if (isExpanded) {
                    Spacer(Modifier.width(4.dp))
                    Box {
                        RowTrailingIconButton(
                            onClick = { showRowMenu = true },
                            icon = Lucide.EllipsisVertical,
                            contentDescription = "More options for $exerciseName"
                        )
                        IronLogOverflowMenu(
                            expanded = showRowMenu,
                            onDismissRequest = { showRowMenu = false },
                            header = exerciseName,
                            onHeaderClick = {
                                showRowMenu = false
                                onEditExercise()
                            }
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (item.exercise.notes.isNullOrBlank()) "Add notes" else "Edit notes") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Lucide.NotebookPen,
                                        contentDescription = null,
                                        tint = if (item.exercise.notes.isNullOrBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    showRowMenu = false
                                    showNotesDialog = true
                                }
                            )

                            if (!setReadOnly) {
                                DropdownMenuItem(
                                    text = { Text("Rest time") },
                                    leadingIcon = {
                                        Icon(
                                            Lucide.Timer,
                                            null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showRowMenu = false
                                        showRestMenu = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Swap exercise") },
                                    leadingIcon = {
                                        Icon(
                                            Lucide.ArrowLeftRight,
                                            null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showRowMenu = false
                                        if (item.sets.any { it.isCompleted }) showSwapDialog = true else onSwap()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Remove sets") },
                                    leadingIcon = {
                                        Icon(
                                            Lucide.CircleMinus,
                                            null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    enabled = item.sets.isNotEmpty(),
                                    onClick = { showRowMenu = false; setDeleteMode(true) }
                                )
                                // One line only, so the destructive item stands apart (DS-016).
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "Delete exercise",
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Lucide.Trash2,
                                            null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showRowMenu = false
                                        if (item.sets.any { it.isCompleted }) showDeleteExerciseDialog = true
                                        else onDeleteExercise()
                                    }
                                )
                            }
                        }
                        IronLogOverflowMenu(
                            expanded = showRestMenu,
                            onDismissRequest = { showRestMenu = false },
                            header = currentRestSeconds
                                ?.let { "Rest time · ${formatRestTime(it)}" }
                                ?: "Rest time"
                        ) {
                            RestTimePresets.forEach { seconds ->
                                val isCurrent = currentRestSeconds == seconds
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = formatRestTime(seconds),
                                            modifier = if (isCurrent) {
                                                Modifier.semantics { selected = true }
                                            } else {
                                                Modifier
                                            }
                                        )
                                    },
                                    trailingIcon = if (isCurrent) {
                                        {
                                            Icon(
                                                Lucide.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        showRestMenu = false
                                        onSetRestSeconds(seconds)
                                    }
                                )
                            }
                        }
                    }
                } else {
                    if (item.sets.isNotEmpty()) {
                        ExerciseSetCounterBadge(
                            done = item.sets.count { it.isCompleted },
                            total = item.sets.size
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Box(Modifier.clearAndSetSemantics { }) {
                        RowChevron(expanded = false)
                    }
                }
            }

            if (isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = CardPadding, end = CardEndPadding, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(SetGridGap)
                ) {
                    val headerRequester = remember { BringIntoViewRequester() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(headerRequester)
                            .semantics { heading() },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SetGridHeaderLabel(
                            "SET",
                            Modifier.width(SetLabelColumnWidth)
                        )
                        Spacer(Modifier.width(SetGridGap))
                        SetGridHeaderLabel("KG", Modifier.weight(SetWeightColumnWeight))
                        Spacer(Modifier.width(SetGridGap))
                        SetGridHeaderLabel("REPS", Modifier.weight(SetRepsColumnWeight))
                        Spacer(Modifier.width(SetGridGap))
                        SetGridHeaderLabel("RPE", Modifier.weight(SetRpeColumnWeight))
                        Spacer(Modifier.width(SetGridGap))
                        Spacer(Modifier.width(CheckColumnWidth))
                    }

                    item.sets.forEach { set ->
                        key(set.id) {
                            val isNextSet =
                                activeFocusTarget?.exerciseId == item.exercise.id && activeFocusTarget?.setNumber == set.setNumber
                            val isActiveSet = activeSetId == set.id
                            val rowRequester = remember { BringIntoViewRequester() }
                            LaunchedEffect(isActiveSet) {
                                if (!isActiveSet) return@LaunchedEffect
                                // Efter denne frame er numpad-reserven målt ind i listens viewport.
                                withFrameNanos { }
                                rowRequester.bringIntoView()
                                if (set.setNumber <= 3) {
                                    headerRequester.bringIntoView()
                                }
                            }
                            Box(Modifier.bringIntoViewRequester(rowRequester)) {
                                UnifiedSetRow(
                                    set = set,
                                    isNextSet = isNextSet,
                                    activeInputFlow = activeInputFlow,
                                    onToggleCompleted = { completed ->
                                        onToggleCompletedMemo(
                                            set.id,
                                            completed
                                        )
                                    },
                                    onUpdateSet = { w, r, rpe -> onUpdateSetMemo(set.id, w, r, rpe) },
                                    onCellTap = { type, valStr -> onCellTapMemo(set.id, type, valStr) },
                                    onDelete = { onDeleteSet(set.id) },
                                    targetWeight = item.suggestedWeight,
                                    targetReps = item.nextSessionTargetReps,
                                    targetRpe = item.nextSessionTargetRpe,
                                    weightIncrement = item.template?.preferredIncrementKg?.toDouble()
                                        ?: 2.5,
                                    isReadOnly = setReadOnly,
                                    isDeleteMode = isDeleteMode,
                                    setRole = setRoleLabel(
                                        set.setNumber,
                                        item.progressionStrategy,
                                        topSetWeight
                                    ),
                                    isEditingRow = activeSetId == set.id,
                                    previousSet = item.previousSetsByNumber[set.setNumber],
                                    onCopyPrevious = onCopyPreviousSet?.let { cb ->
                                        { prev -> cb(set.id, prev) }
                                    },
                                    onLockedRowTap = onLockedRowTap
                                )
                            }
                        }
                    }
                    item.setupCue?.let { cue -> ExerciseNoteLine(cue, pinned = true) }
                    item.exercise.notes
                        ?.takeIf { it.isNotBlank() && it != item.setupCue }
                        ?.let { ExerciseNoteLine(it) }
                    val showWarmupChip = !setReadOnly && item.template?.equipment in WARMUP_EQUIPMENTS
                    if (!isReadOnly || isDeleteMode) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            horizontalArrangement = if (isDeleteMode) {
                                Arrangement.Center
                            } else {
                                Arrangement.spacedBy(8.dp)
                            },
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isDeleteMode) {
                                SetActionPill(
                                    label = "Done",
                                    icon = Lucide.Check,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    onClick = { setDeleteMode(false) }
                                )
                            } else {
                                SetActionPill(
                                    label = "Add set",
                                    icon = Lucide.Plus,
                                    tint = TextBlue,
                                    onClick = onAddSet
                                )
                                if (showWarmupChip) {
                                    IronLogFilterChip(
                                        selected = showWarmupSheet,
                                        onClick = { showWarmupSheet = true },
                                        label = { Text("Warm-up") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Lucide.Flame,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private val rxStyle: TextStyle
    @Composable get() = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)

/** Top-sættet er forrige pas' tungeste sæt; en back-off må ikke læses som progressionen (LOGIC-010). */
internal fun lastSessionLine(history: List<SetInput>, strategy: ProgressionStrategy?): String? {
    val top = history.maxWithOrNull(compareBy<SetInput>({ it.weight }, { it.reps })) ?: return null
    val line = "Last ${formatSetSummary(top.weight, top.reps.toString())}"
    val others = history.size - 1
    if (others <= 0) return line
    val backoffCount = (strategy as? ProgressionStrategy.RpeAuto)?.backoffSetCount ?: 0
    val noun = when {
        backoffCount > 0 && others == 1 -> "back-off"
        backoffCount > 0 -> "back-offs"
        others == 1 -> "set"
        else -> "sets"
    }
    return "$line (+$others $noun)"
}

/** Topsættets vægt: det loggede første sæt, ellers den foreslåede belastning (LOGIC-024). */
internal fun topSetWeightKg(sets: List<SetInput>, suggestedWeight: Double?): Double? =
    sets.firstOrNull { it.setNumber == 1 }?.weight?.takeIf { it > 0.0 }
        ?: suggestedWeight?.takeIf { it > 0.0 }

private val WARMUP_EQUIPMENTS = setOf(
    EquipmentType.BARBELL,
    EquipmentType.DUMBBELL,
    EquipmentType.MACHINE
)

internal fun plateBaseWeightKg(equipment: EquipmentType?, startingWeightKg: Float?): Double? =
    PlateCalculator.barWeightFor(equipment, startingWeightKg)

/** Pladerne hører til vægten på det sæt, der arbejdes med, ellers det tungeste sæt (LOGIC-027). */
internal fun plateWeightForLine(
    targetWeightKg: Double?,
    activeSetWeightKg: Double?,
    sets: List<SetInput>
): Double? = activeSetWeightKg?.takeIf { it > 0.0 }
    ?: sets.maxOfOrNull { it.weight }?.takeIf { it > 0.0 }
    ?: targetWeightKg

/** "40 kg/side: 2 x 20" — totalen pr. side først, så skiverne med antal (LOGIC-027). */
internal fun plateLineText(
    weightKg: Double?,
    baseWeightKg: Double?,
    availablePlatesKg: List<Double> = PlateCalculator.DEFAULT_PLATES_KG
): String? {
    if (weightKg == null || baseWeightKg == null || weightKg <= baseWeightKg) return null
    val breakdown = PlateCalculator.calculate(weightKg, baseWeightKg, availablePlatesKg)
    val perSideTotal = formatWeight((weightKg - baseWeightKg) / 2.0)
    val groups = breakdown.perSideKg.groupBy { it }.map { (plateKg, same) ->
        if (same.size > 1) "${same.size} x ${formatWeight(plateKg)}" else formatWeight(plateKg)
    }
    val remainder = breakdown.remainderPerSideKg.takeIf { it > 0.0 }?.let { formatWeight(it) }
    val list = (groups + listOfNotNull(remainder)).joinToString(" + ")
    return if (list.isEmpty()) "$perSideTotal kg/side" else "$perSideTotal kg/side: $list"
}

/** The dialog names what actually disappears now, so "history kept" is not read as today's sets (UX-032). */
internal fun deleteExerciseDialogBody(exerciseName: String, loggedSets: Int): String {
    val sets = if (loggedSets == 1) "1 logged set" else "$loggedSets logged sets"
    return "Removes $exerciseName and its $sets from this workout. Earlier sessions are kept."
}

/** Én brand-regel (UI-005): kun en maskine lader mærket erstatte ordet "Machine" (MB-01); andet udstyr beholder begge ("Cable · Life Fitness"). */
internal fun equipmentLabel(equipment: EquipmentType?, brand: String?): String? {
    if (equipment == null) return null
    val brandName = brandDisplayName(brand).takeIf { it.isNotBlank() }
    if (equipment == EquipmentType.MACHINE && brandName != null) return brandName
    val equipmentName = equipment.name
        .lowercase(Locale.ENGLISH)
        .replaceFirstChar { it.uppercase(Locale.ENGLISH) }
    return listOfNotNull(equipmentName, brandName).joinToString(" · ")
}

@Composable
private fun ExerciseNoteLine(note: String, pinned: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (pinned) Lucide.Pin else Lucide.NotebookPen,
            contentDescription = null,
            tint = if (pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = note,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ExerciseSetCounterBadge(done: Int, total: Int, modifier: Modifier = Modifier) {
    // B13-09: a check alone once every set is logged; the count only while sets remain.
    val isComplete = done >= total
    val palette = if (isComplete) signalPalette(SignalRole.SUCCESS) else null
    val contentColor = palette?.onTint ?: MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = modifier,
        color = palette?.tint ?: MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.small
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .clearAndSetSemantics { contentDescription = "$done of $total sets logged" }
        ) {
            if (isComplete) {
                Icon(
                    imageVector = Lucide.Check,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Text(
                    text = "$done/$total",
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor
                )
            }
        }
    }
}

/** PR-mærket animerer kun ved overgang false til true; var det true fra start, vises det statisk. */
internal fun shouldAnimatePrBadge(initiallyPr: Boolean, isPr: Boolean, motionEnabled: Boolean): Boolean =
    motionEnabled && isPr && !initiallyPr

private const val PrBadgeBaseRatio = 17f / 20f

/** PR-mærket bærer den delte 9-lappede bølge fra [DoneWavePolygon] (DS-015). */
private val PrBadgeShape: Shape = object : Shape {
    private var cachedSize: Size = Size.Unspecified
    private var cachedOutline: Outline? = null
    private val matrix = Matrix()

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        if (size.minDimension <= 0f) return Outline.Rectangle(Rect(0f, 0f, size.width, size.height))
        synchronized(this) {
            if (size == cachedSize) cachedOutline?.let { return it }
            val radius = size.minDimension / 2f * PrBadgeBaseRatio
            matrix.reset()
            matrix.setScale(radius, radius)
            matrix.postTranslate(size.width / 2f, size.height / 2f)
            val outline = Outline.Generic(DoneWavePolygon.transformed(matrix).toPath().asComposePath())
            cachedSize = size
            cachedOutline = outline
            return outline
        }
    }
}

/** Altid komponeret, så første værdi huskes; fylder intet ved false. */
@Composable
internal fun ExercisePrBadge(isPr: Boolean, modifier: Modifier = Modifier) {
    val motionOn = motionEnabled()
    val haptic = LocalHapticFeedback.current
    val initiallyPr = remember { isPr }
    val animate = shouldAnimatePrBadge(initiallyPr, isPr, motionOn)
    val scale = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(animate) {
        if (animate) {
            scale.snapTo(0f)
            haptic.perform(TouchRole.PR)
            scale.animateTo(1f, CelebrationSpring)
        } else {
            scale.snapTo(1f)
        }
    }
    if (!isPr) return
    Surface(
        shape = PrBadgeShape,
        color = MaterialTheme.colorScheme.tertiary,
        modifier = modifier
            .padding(end = 4.dp)
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .semantics { contentDescription = "Personal record" }
    ) {
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            Text("PR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onTertiary)
        }
    }
}
