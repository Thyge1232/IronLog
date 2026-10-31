package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.mymenuapp.ui.theme.CelebrationSpring
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.motionEnabled
import com.example.mymenuapp.ui.theme.perform
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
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
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.domain.PlateCalculator
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.example.mymenuapp.ui.components.RestTimePresets
import com.example.mymenuapp.ui.components.RowChevron
import com.example.mymenuapp.ui.components.RowInstruction
import com.example.mymenuapp.ui.components.RowMeta
import com.example.mymenuapp.ui.components.RowTrailingIconButton
import com.example.mymenuapp.ui.components.formatRestTime
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.screens.training.program.create.tagLabel
import com.example.mymenuapp.ui.theme.CardShadowElevation
import com.example.mymenuapp.ui.theme.CollapsedExerciseCardHeight
import com.example.mymenuapp.ui.theme.HighlightAlpha
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.signalPalette
import com.composables.icons.lucide.ArrowLeftRight
import com.composables.icons.lucide.CircleMinus
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.NotebookPen
import com.composables.icons.lucide.Timer
import com.composables.icons.lucide.Trash2
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.Locale

private val CardPadding = 16.dp
private val CardEndPadding = 8.dp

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
    modifier: Modifier = Modifier
) {
    var isDeleteMode by remember { mutableStateOf(false) }
    var showDeleteExerciseDialog by rememberSaveable { mutableStateOf(false) }
    var showRowMenu by remember { mutableStateOf(false) }
    var showRestMenu by remember { mutableStateOf(false) }
    var showSwapDialog by rememberSaveable { mutableStateOf(false) }
    var showNotesDialog by rememberSaveable { mutableStateOf(false) }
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
    // Numpad'ens overkant må ikke dække den aktive sæt-række; rækken beder listen scrolle sig fri (B3-05).
    val activeSetFlow = remember(activeInputFlow) {
        activeInputFlow.map { it?.setId }.distinctUntilChanged()
    }
    val activeSetId by activeSetFlow.collectAsStateWithLifecycle(initialValue = null)
    val exerciseName = item.template?.name ?: "Exercise"
    val equipmentTag = remember(item.template?.equipment, item.template?.brand) {
        equipmentLabel(item.template?.equipment, item.template?.brand)
    }
    val presetLabel = remember(item.progressionPreset) { item.progressionPreset.tagLabel() }
    val backoffSuffix = remember(item.progressionStrategy) {
        backoffTargetSuffix(item.progressionStrategy)
    }
    val targetRx = remember(item.targetDisplay) { item.targetDisplay?.removePrefix("→ ") }
    // Same weight as buildTargetDisplay (WorkoutPageBuilders.kt), which the Target line shows.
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
    val plateLine = remember(item.template?.equipment, item.template?.startingWeightKg, targetWeightKg) {
        val baseWeightKg = when (item.template?.equipment) {
            EquipmentType.BARBELL -> PlateCalculator.BAR_KG
            EquipmentType.MACHINE -> item.template.startingWeightKg.toDouble().takeIf { it > 0.0 }
            else -> null
        }
        if (baseWeightKg == null || targetWeightKg == null || targetWeightKg <= baseWeightKg) {
            null
        } else {
            val breakdown = PlateCalculator.calculate(targetWeightKg, baseWeightKg)
            val perSide = breakdown.perSideKg.map { formatWeight(it) } +
                breakdown.remainderPerSideKg.takeIf { it > 0.0 }
                    ?.let { listOf(formatWeight(it)) }.orEmpty()
            perSide.joinToString(" + ") + " kg/side"
        }
    }
    // B2-02: last completed set from `history`, which holds only the most recent earlier workout.
    val lastLine = remember(item.history) {
        item.history.lastOrNull()?.let { "Last ${formatWeight(it.weight)}×${it.reps}" }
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

    if (showDeleteExerciseDialog) {
        IronLogConfirmDialog(
            title = "Delete exercise?",
            body = "The exercise leaves this workout. Your logged history is kept.",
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
            today = today
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        shadowElevation = CardShadowElevation,
        color = if (isDragging) MaterialTheme.colorScheme.primaryContainer
        else if (showRowMenu) MaterialTheme.colorScheme.primary.copy(alpha = HighlightAlpha)
            .compositeOver(MaterialTheme.colorScheme.surfaceContainer)
        else MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column {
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
                    .then(dragHandleModifier ?: Modifier)
                    .padding(
                        start = CardPadding,
                        end = CardEndPadding,
                        top = if (isExpanded) 16.dp else 0.dp,
                        bottom = if (isExpanded) 8.dp else 0.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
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
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        targetRx?.let { rx ->
                                            Text(
                                                text = rx,
                                                style = rxStyle,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            backoffSuffix?.let { suffix ->
                                                Text(
                                                    text = " $suffix",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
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
                                }
                                targetRx?.let {
                                    plateLine?.let { line ->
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
                        Row {
                            targetRx?.let { rx ->
                                Text(
                                    text = rx,
                                    style = rxStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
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
                    }
                }
                ExercisePrBadge(item.isPrInSession)
                if (isExpanded) {
                    Spacer(Modifier.width(4.dp))
                    Box {
                        RowTrailingIconButton(
                            onClick = { showRowMenu = true },
                            icon = Icons.Default.MoreVert,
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
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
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
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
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
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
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
                                    onClick = { showRowMenu = false; isDeleteMode = true }
                                )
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
                                                Icons.Default.Check,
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { heading() },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SetGridHeaderLabel(
                            "SET",
                            Modifier.width(SetLabelColumnWidth)
                        )
                        Spacer(Modifier.width(SetGridGap))
                        SetGridHeaderLabel("KG", Modifier.weight(1f))
                        Spacer(Modifier.width(SetGridGap))
                        SetGridHeaderLabel("REPS", Modifier.weight(1f))
                        Spacer(Modifier.width(SetGridGap))
                        SetGridHeaderLabel("RPE", Modifier.weight(1f))
                        Spacer(Modifier.width(SetGridGap))
                        SetGridHeaderLabel(if (isDeleteMode) "⊖" else "", Modifier.width(CheckColumnWidth))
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
                                    setRole = setRoleLabel(set.setNumber, item.progressionStrategy)
                                )
                            }
                        }
                    }
                    item.exercise.notes?.takeIf { it.isNotBlank() }?.let { ExerciseNoteLine(it) }
                    // Done maa aldrig mangle: den kan aabne slette-tilstand fra menuen i en laast,
                    // redigerbar session, hvor Add set-rækken ellers er skjult.
                    if (!isReadOnly || isDeleteMode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            horizontalArrangement = if (isDeleteMode) Arrangement.Center
                            else Arrangement.Start,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isDeleteMode) {
                                SetActionPill(
                                    label = "Done",
                                    icon = Icons.Default.Check,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    onClick = { isDeleteMode = false }
                                )
                            } else {
                                SetActionPill(
                                    label = "Add set",
                                    icon = Icons.Default.Add,
                                    tint = TextBlue,
                                    onClick = onAddSet
                                )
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

internal fun equipmentLabel(equipment: EquipmentType?, brand: String?): String? {
    val equipmentName = equipment?.name
        ?.lowercase(Locale.ENGLISH)
        ?.replaceFirstChar { it.uppercase(Locale.ENGLISH) }
    val branded = equipment == EquipmentType.MACHINE || equipment == EquipmentType.CABLE
    return listOfNotNull(equipmentName, brand?.takeIf { branded && it.isNotBlank() })
        .joinToString(" · ")
        .ifBlank { null }
}

@Composable
private fun ExerciseNoteLine(note: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Lucide.NotebookPen,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    imageVector = Icons.Default.Check,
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

/**
 * Skal PR-mærket animere ind? Kun ved overgang false til true i denne komposition; var det allerede
 * true ved første visning (genindlæst side), vises det statisk.
 */
internal fun shouldAnimatePrBadge(initiallyPr: Boolean, isPr: Boolean, motionEnabled: Boolean): Boolean =
    motionEnabled && isPr && !initiallyPr

private const val PrBadgeLobes = 12
private const val PrBadgeAmplitude = 0.1f
private const val PrBadgeBaseRatio = 17f / 20f
private const val PrBadgeSegments = 96

private val PrBadgeShape = GenericShape { size, _ ->
    val baseRadius = size.minDimension / 2f * PrBadgeBaseRatio
    for (segment in 0 until PrBadgeSegments) {
        val angle = segment.toFloat() / PrBadgeSegments * (2 * PI).toFloat()
        val radius = baseRadius * (1f + PrBadgeAmplitude * cos(PrBadgeLobes * angle))
        val x = size.width / 2f + radius * cos(angle)
        val y = size.height / 2f + radius * sin(angle)
        if (segment == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/**
 * PR-mærke til øvelseskortets header. Skal altid komponeres (også ved false), så første værdi
 * huskes; er den true fra start (genindlæst side), vises mærket statisk uden animation og haptik.
 */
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
