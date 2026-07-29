package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.TrendingFlat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.components.IronLogGroupHeader
import com.example.mymenuapp.ui.components.IronLogSecondaryButton
import com.example.mymenuapp.ui.components.RowInstruction
import com.example.mymenuapp.ui.components.RowMeta
import com.example.mymenuapp.ui.components.RowProgressBadge
import com.example.mymenuapp.ui.components.RowTitle
import com.example.mymenuapp.ui.components.RowTrailingIconButton
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.DialogPadding
import com.example.mymenuapp.ui.theme.EmptyStatePadding
import com.example.mymenuapp.ui.theme.HighlightAlpha
import com.example.mymenuapp.ui.theme.PrimaryActionHeight
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.SetRowHeight
import com.example.mymenuapp.ui.theme.SheetPadding
import com.example.mymenuapp.ui.theme.SignalGreen
import com.example.mymenuapp.ui.theme.SignalGreenOnTint
import com.example.mymenuapp.ui.theme.SignalRedOnTint
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

enum class AdjustType { WEIGHT, REPS, RPE }

// Efter: samme sted
// #1-bredde: session RPE split into a primary whole-step row and an inset half-step
// row so each cell stays >=48dp wide on a 360dp sheet (9 cells in one row collapsed
// to ~35dp = Fitts failure between 7.5 and 8). Top-level = no per-recomposition alloc.
private val SESSION_RPE_WHOLE = listOf(6f, 7f, 8f, 9f, 10f)
private val SESSION_RPE_HALF = listOf(6.5f, 7.5f, 8.5f, 9.5f)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExerciseGridCard(
    item: ExerciseWithSets,
    activeFocusTarget: FocusTarget?,
    isExpanded: Boolean,
    onToggleExpand: (Boolean) -> Unit,
    activeInputFlow: StateFlow<ActiveInputTarget?>,
    onCellTap: (Long, Long, AdjustType, String) -> Unit,
    barbellWeight: Double,
    onLogSet: (Long, Boolean) -> Unit,
    onUpdateSet: (setId: Long, weight: Double, reps: Int, rpe: Float?) -> Unit,
    onSwap: () -> Unit,
    isDragging: Boolean = false,
    onChangeBarbell: (Double) -> Unit,
    onAddSet: () -> Unit,
    onDeleteSet: (Long) -> Unit,
    onDeleteExercise: () -> Unit,
    onSaveNotes: (String?) -> Unit,
    dragHandleModifier: Modifier? = null,
    isReadOnly: Boolean = false,
    setsEditable: Boolean = false,
    onFetchHistoryNotes: suspend (Long) -> List<Pair<String, String>> = { emptyList() }
) {
    var showDeleteExerciseDialog by remember { mutableStateOf(false) }
    var showRowMenu by remember { mutableStateOf(false) }
    var showNotesDialog by remember { mutableStateOf(false) }
    var notesText by remember { mutableStateOf("") }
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
    val headerColor =
        if (isDragging) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    val setReadOnly = isReadOnly && !setsEditable
    // Efter: samme sted
// Efter:
    val collapsedPreview = remember(item.sets) {
        val completed = item.sets.filter { it.isCompleted && !it.isAutoGenerated }
        when {
            completed.isEmpty() -> null
            completed.distinctBy { it.weight to it.reps }.size == 1 ->
                if (completed.size > 1) "${completed.size} × ${formatWeight(completed.first().weight)}×${completed.first().reps}"
                else null

            else -> completed.joinToString(" · ") { "${formatWeight(it.weight)}×${it.reps}" }
        }
    }
    val lastSessionDisplay = remember(item.history) {
        val completedHistory = item.history.filter { it.isCompleted }
        when {
            completedHistory.isEmpty() -> null
            completedHistory.distinctBy { it.weight to it.reps }.size == 1 ->
                if (completedHistory.size > 1) "${completedHistory.size} × ${
                    formatWeight(
                        completedHistory.first().weight
                    )
                }×${completedHistory.first().reps}"
                else "${formatWeight(completedHistory.first().weight)}×${completedHistory.first().reps}"

            else -> completedHistory.joinToString(" · ") { "${formatWeight(it.weight)}×${it.reps}" }
        }
    }
    val topSetDone = remember(item.sets) {
        item.sets.firstOrNull { it.setNumber == 1 }?.isCompleted == true
    }
    val backoffPreview = remember(item.sets, topSetDone) {
        if (!topSetDone) null else item.sets
            .filter { it.isAutoGenerated && !it.isCompleted && it.weight > 0.0 }
            .takeIf { it.isNotEmpty() }
            ?.joinToString(" · ") { "${formatWeight(it.weight)}×${it.reps}" }
    }

    val nextSessionDisplay = remember(
        item.exercise.nextSessionTargetWeight, item.exercise.nextSessionTargetReps,
        item.exercise.nextSessionTargetRpe, item.sets
    ) {
        val w = item.exercise.nextSessionTargetWeight
        val r = item.exercise.nextSessionTargetReps
        val rpe = item.exercise.nextSessionTargetRpe
        if (w == null || w <= 0.0 || r == null || rpe == null) null
        else {
            val todaysTopRpe = item.sets
                .filter { it.isCompleted && !it.isAutoGenerated }
                .maxByOrNull { it.estimated1RM }?.rpe
            val rpePart =
                if (todaysTopRpe != null && kotlin.math.abs(todaysTopRpe - rpe) < 0.001f) ""
                else " @${formatRpe(rpe)}"
            "Next: ${formatWeight(w)}×$r$rpePart"
        }
    }

    if (showDeleteExerciseDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteExerciseDialog = false },
            title = { Text("Delete exercise?") },
            text = { Text("All sets will be deleted.") },
            confirmButton = {
                TextButton(onClick = { onDeleteExercise(); showDeleteExerciseDialog = false }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteExerciseDialog = false }) { Text("Cancel") }
            }
        )
    }
    if (showNotesDialog) {
        ExerciseNotesSheet(
            exerciseName = item.template?.name ?: "Exercise",
            initialNotes = item.exercise.notes.orEmpty(),
            exerciseId = item.exercise.exerciseId,
            onDismiss = { showNotesDialog = false },
            onSaveNotes = { newNotes ->
                onSaveNotes(newNotes)
                showNotesDialog = false
            },
            onFetchHistoryNotes = onFetchHistoryNotes
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
    ) {

        IronLogGroupHeader(
            expanded = isExpanded,
            onClick = { onToggleExpand(!isExpanded) },
            containerColor = headerColor,
            horizontalPadding = ScreenPadding,
            dragHandleModifier = dragHandleModifier,
            trailing = {
                if (item.sets.isNotEmpty()) {
                    RowProgressBadge(
                        done = item.sets.count { it.isCompleted },
                        total = item.sets.size
                    )
                    Spacer(Modifier.width(2.dp))
                }
                if (!item.exercise.notes.isNullOrBlank()) {
                    Icon(
                        imageVector = Icons.Default.EditNote,
                        contentDescription = "Has notes",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                }
                Box {
                    RowTrailingIconButton(
                        onClick = { showRowMenu = true },
                        icon = Icons.Default.MoreVert,
                        contentDescription = "More options"
                    )
                    DropdownMenu(
                        expanded = showRowMenu,
                        onDismissRequest = { showRowMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(if (item.exercise.notes.isNullOrBlank()) "Add Notes" else "Edit Notes") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.EditNote,
                                    contentDescription = null,
                                    tint = if (item.exercise.notes.isNullOrBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showRowMenu = false
                                notesText = item.exercise.notes.orEmpty()
                                showNotesDialog = true
                            }
                        )

                        if (!setReadOnly) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            DropdownMenuItem(
                                text = { Text("Swap Exercise") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.SwapHoriz,
                                        null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = { showRowMenu = false; onSwap() }
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "Delete Exercise",
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Delete,
                                        null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = { showRowMenu = false; showDeleteExerciseDialog = true }
                            )
                        }
                    }
                }
            },
            content = {
                Column(
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RowTitle(
                            text = item.template?.name ?: "Exercise",
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        val metaTag = item.template?.brand?.takeIf { it.isNotBlank() }
                            ?: item.template?.equipment?.name?.lowercase()
                                ?.replaceFirstChar { it.uppercase() }
                        metaTag?.let { RowMeta(" · $it") }
                    }
                    if (isReadOnly) {
                        if (nextSessionDisplay != null) {
                            RowInstruction(nextSessionDisplay!!)
                            item.targetDisplay?.let { RowMeta(it) }
                        } else {
                            item.targetDisplay?.let { RowInstruction(it) }
                        }
                    } else {
                        item.targetDisplay?.let { RowInstruction(it) }
                        if (lastSessionDisplay != null) {
                            RowMeta("Last: $lastSessionDisplay")
                        }
                        if (!isExpanded) {
                            collapsedPreview?.let { RowMeta(it) }
                            backoffPreview?.let { RowMeta("Next: $it") }
                        }
                    }
                }
            }
        )


        if (isExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Text(
                        "SET",
                        Modifier.weight(0.12f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "KG",
                        Modifier.weight(0.30f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "REPS",
                        Modifier.weight(0.22f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "RPE",
                        Modifier.weight(0.22f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "✓",
                        Modifier.weight(0.14f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                item.sets.forEach { set ->
                    key(set.id) {
                        val isFocused =
                            activeFocusTarget?.exerciseId == item.exercise.id && activeFocusTarget?.setNumber == set.setNumber
                        UnifiedSetRow(
                            exerciseId = item.exercise.id,
                            set = set,
                            isFocused = isFocused,
                            activeInputFlow = activeInputFlow,
                            barbellWeight = barbellWeight,
                            onToggleCompleted = { completed ->
                                onToggleCompletedMemo(
                                    set.id,
                                    completed
                                )
                            },
                            onUpdateSet = { w, r, rpe -> onUpdateSetMemo(set.id, w, r, rpe) },
                            onCellTap = { type, valStr -> onCellTapMemo(set.id, type, valStr) },
                            onChangeBarbell = onChangeBarbell,
                            onDelete = { onDeleteSet(set.id) },
                            targetWeight = item.suggestedWeight,
                            targetReps = item.nextSessionTargetReps,
                            targetRpe = item.nextSessionTargetRpe,
                            weightIncrement = item.template?.preferredIncrementKg?.toDouble() ?: 2.5,
                            isReadOnly = setReadOnly
                        )
                    }
                }

                if (!isReadOnly) {
                    Button(
                        onClick = onAddSet,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ADD SET", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    } // ✅ yderste Column lukkes HER
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedSetRow(
    exerciseId: Long,
    isFocused: Boolean = false,
    set: SetInput,
    barbellWeight: Double,
    activeInputFlow: StateFlow<ActiveInputTarget?>,
    onToggleCompleted: (Boolean) -> Unit,
    onUpdateSet: (weight: Double, reps: Int, rpe: Float?) -> Unit,
    onCellTap: (AdjustType, String) -> Unit,
    onChangeBarbell: (Double) -> Unit,
    onDelete: () -> Unit,
    targetWeight: Double? = null,
    targetReps: Int? = null,
    targetRpe: Float? = null,
    weightIncrement: Double = 2.5,
    isReadOnly: Boolean = false
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val outlineColorDim = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
    val weightText = remember(set.weight) { formatWeight(set.weight) }
    val repsText = remember(set.reps) { set.reps.toString() }
    val rpeText = remember(set.rpe) { set.rpe?.let { formatRpe(it) } ?: "-" }

    val isCompleted = set.isCompleted
// Efter: samme sted — R3: reconcile to SSOT K24 (0.7f). 0.45 dropped completed text
// below WCAG AA on white under glare; 0.7 keeps the row visibly "logged" while the
// check icon + this dim carry completion. Text stays onSurface (no extra reduction).
    val rowAlpha by animateFloatAsState(
        targetValue = if (isCompleted) 0.7f else 1f,
        label = "rowAlpha"
    )

    val currentOnToggleCompleted by rememberUpdatedState(onToggleCompleted)
    val currentIsCompleted by rememberUpdatedState(isCompleted)

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete set?") }, text = { Text("This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(); showDeleteConfirm = false
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                }) { Text("Cancel") }
            }
        )
    }

    var pulseActive by remember(isFocused) { mutableStateOf(isFocused) }
    LaunchedEffect(isFocused) {
        if (isFocused) {
            delay(2000); pulseActive = false
        }
    }
    val focusAlpha by animateFloatAsState(
        targetValue = if (pulseActive) HighlightAlpha else 0f,
        animationSpec = tween(1000),
        label = "focusAlpha"
    )

    key(set.id) {
        val dismissState =
            rememberSwipeToDismissBoxState(positionalThreshold = { with(density) { 80.dp.toPx() } })
        LaunchedEffect(dismissState.currentValue) {
            when (dismissState.currentValue) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress); onToggleCompleted(
                        true
                    ); dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                }

                SwipeToDismissBoxValue.EndToStart -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress); onToggleCompleted(
                        false
                    ); dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                }

                else -> {}
            }
        }

        SwipeToDismissBox(
            state = dismissState,
            backgroundContent = {
                val direction = dismissState.targetValue

                if (direction != SwipeToDismissBoxValue.Settled) {
                    val bgColor = if (direction == SwipeToDismissBoxValue.EndToStart)
                        MaterialTheme.colorScheme.surfaceVariant
                    else
                        MaterialTheme.colorScheme.primaryContainer

                    val icon = if (direction == SwipeToDismissBoxValue.EndToStart)
                        Icons.Default.Close else Icons.Default.Check

                    val iconTint = if (direction == SwipeToDismissBoxValue.EndToStart)
                        MaterialTheme.colorScheme.onSurfaceVariant
                    else
                        MaterialTheme.colorScheme.onPrimaryContainer

                    val alignment = if (direction == SwipeToDismissBoxValue.EndToStart)
                        Alignment.CenterEnd else Alignment.CenterStart

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(bgColor)
                            .padding(horizontal = 20.dp),
                        contentAlignment = alignment
                    ) {
                        Icon(icon, contentDescription = null, tint = iconTint)
                    }
                }
            },

            enableDismissFromStartToEnd = !isReadOnly,
            enableDismissFromEndToStart = !isReadOnly
        )
        {

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SetRowHeight)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = focusAlpha))
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .alpha(rowAlpha),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(0.14f)
                            .fillMaxHeight()
                            .pointerInput(isReadOnly) {
                                if (isReadOnly) return@pointerInput
                                detectTapGestures(onLongPress = {
                                    haptic.performHapticFeedback(
                                        HapticFeedbackType.LongPress
                                    ); showDeleteConfirm = true
                                })
                            }
                    ) {
                        Text(
                            text = "${set.setNumber}",
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
                        )
                    }
                    Spacer(
                        Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(outlineColorDim)
                    )
                    SwipeAdjustCell(
                        currentValue = set.weight,
                        activeInputFlow = activeInputFlow,
                        setId = set.id,
                        adjustType = AdjustType.WEIGHT,
                        fallbackText = weightText,
                        isCompleted = isCompleted,
                        modifier = Modifier.weight(0.35f),
                        step = weightIncrement,
                        targetValue = targetWeight,
                        isReadOnly = isReadOnly,
                        onCommit = { newValue -> onUpdateSet(newValue, set.reps, set.rpe) },
                        onTap = { onCellTap(AdjustType.WEIGHT, weightText) }
                    )
                    Spacer(
                        Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(outlineColorDim)
                    )
                    SwipeAdjustCell(
                        currentValue = set.reps.toDouble(),
                        activeInputFlow = activeInputFlow,
                        setId = set.id,
                        adjustType = AdjustType.REPS,
                        fallbackText = repsText,
                        isCompleted = isCompleted,
                        modifier = Modifier.weight(0.26f),
                        step = 1.0,
                        targetValue = targetReps?.toDouble(),
                        onCommit = { newValue ->
                            onUpdateSet(
                                set.weight,
                                newValue.toInt(),
                                set.rpe
                            )
                        },
                        isReadOnly = isReadOnly,
                        onTap = { onCellTap(AdjustType.REPS, repsText) }
                    )
                    Spacer(
                        Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(outlineColorDim)
                    )
                    SwipeAdjustCell(
                        currentValue = set.rpe?.toDouble() ?: 0.0,
                        activeInputFlow = activeInputFlow,
                        setId = set.id,
                        adjustType = AdjustType.RPE,
                        fallbackText = set.rpe?.let { formatRpe(it) } ?: "-",
                        isCompleted = isCompleted,
                        modifier = Modifier.weight(0.25f),
                        step = 0.5,
                        targetValue = targetRpe?.toDouble(),
                        onCommit = { newValue ->
                            onUpdateSet(
                                set.weight,
                                set.reps,
                                newValue.toFloat()
                            )
                        },
                        isReadOnly = isReadOnly,
                        onTap = { onCellTap(AdjustType.RPE, set.rpe?.let { formatRpe(it) } ?: "") }
                    )
                }
                Spacer(
                    Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(outlineColorDim)
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .width(48.dp)
                        .fillMaxHeight()
                        .pointerInput(isReadOnly, isCompleted) {
                            if (isReadOnly) return@pointerInput
                            detectTapGestures(
                                onTap = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentOnToggleCompleted(!currentIsCompleted)
                                }
                            )
                        }
                ) {
                    if (isCompleted) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "Logged",
                            tint = SignalGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .border(
                                    2.dp,
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    MaterialTheme.shapes.small
                                )
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseNotesSheet(
    exerciseName: String,
    initialNotes: String,
    exerciseId: Long,
    onDismiss: () -> Unit,
    onSaveNotes: (String?) -> Unit,
    onFetchHistoryNotes: suspend (Long) -> List<Pair<String, String>>
) {
    var notesText by remember { mutableStateOf(initialNotes) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var historicalNotes by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var isLoadingHistory by remember { mutableStateOf(true) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    // Single source of truth for "did the user change anything" — drives BOTH the
    // dismiss-guard and the Save-button enabled-state so they can never disagree
    // (a disabled Save with a firing guard, or vice versa, is a mapping trap).
    val trimmedCurrent = notesText.trim()
    val trimmedInitial = initialNotes.trim()
    val isDirty = trimmedCurrent != trimmedInitial
    val isEmpty = trimmedCurrent.isEmpty()
    val hadInitial = trimmedInitial.isNotEmpty()

    // Contextual primary action (audit #2 synthesis, extended for guard parity):
    //  empty + had a note   -> destructive CLEAR (error tone + own signifier)
    //  empty + no note      -> no-op, disabled
    //  non-empty + unchanged-> no-op, disabled (no misleading active "Save")
    //  non-empty + changed  -> normal primary SAVE
    val isClearMode = isEmpty && hadInitial
    val saveEnabled = !isEmpty && isDirty

    val requestDismiss: () -> Unit = {
        if (isDirty) showDiscardDialog = true else onDismiss()
    }

    LaunchedEffect(exerciseId) {
        isLoadingHistory = true
        historicalNotes = onFetchHistoryNotes(exerciseId)
        isLoadingHistory = false
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard note?", fontWeight = FontWeight.Bold) },
            text = { Text("Your changes will be lost.") },
            confirmButton = {
                TextButton(onClick = { showDiscardDialog = false; onDismiss() }) {
                    Text("Discard", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { Text("Keep editing") }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = requestDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DialogPadding)
                .padding(bottom = 32.dp)
                .imePadding() // #10: footer lifts above soft-keyboard (no-op under adjustResize)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exerciseName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    // #1 (K13): prose subtitle -> Inter bodyMedium, not mono labelMedium.
                    Text(
                        text = "Exercise Notes",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = requestDismiss) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    text = { Text("Current Note", fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    text = {
                        Text(
                            text = if (historicalNotes.isNotEmpty()) "History (${historicalNotes.size})" else "History",
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
            }
            Spacer(Modifier.height(16.dp))
            // #5: fixed min-height mid-section dampens the height jump between tabs.
            Box(modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp)) {
                when (selectedTab) {
                    0 -> OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 4,
                        maxLines = 6,
                        placeholder = { Text("e.g. slow tempo, seat height 4, pause at bottom") },
                        shape = MaterialTheme.shapes.medium
                    )
                    1 -> when {
                        isLoadingHistory -> Box(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        }
                        historicalNotes.isEmpty() -> Box(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            // #7 teaching empty state: two-tier hierarchy matching
                            // EmptyStateLayout (title onSurface + helper onSurfaceVariant).
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "No previous notes yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Notes from earlier sessions of this exercise appear here, newest first.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        else -> LazyColumn(
                            modifier = Modifier.heightIn(max = 280.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(historicalNotes) { (dateStr, noteStr) ->
                                // Week-bucket tag reuses the app's own convention
                                // (CopyHistoryBottomSheet). Parsed back from the formatted
                                // string; repo uses "EEE, MMM d, yyyy" so this is not a
                                // no-op. If the format ever changes, the tag hides (safe).
                                val weekTag = remember(dateStr) {
                                    runCatching {
                                        LocalDate.parse(
                                            dateStr,
                                            DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.ENGLISH)
                                        )
                                    }.getOrNull()?.let { d ->
                                        val today = LocalDate.now()
                                        val thisWeekStart = today.with(DayOfWeek.MONDAY)
                                        val lastWeekStart = thisWeekStart.minusWeeks(1)
                                        when {
                                            d >= thisWeekStart -> "This Week"
                                            d >= lastWeekStart -> "Last Week"
                                            else -> null
                                        }
                                    }
                                }
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = dateStr,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                if (weekTag != null) {
                                                    Spacer(Modifier.width(8.dp))
                                                    Surface(
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = MaterialTheme.colorScheme.primaryContainer
                                                    ) {
                                                        Text(
                                                            text = weekTag,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            TextButton(
                                                onClick = {
                                                    notesText = noteStr
                                                    selectedTab = 0
                                                }
                                            ) {
                                                Text(
                                                    "COPY TO CURRENT",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        Text(
                                            text = noteStr,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            // #5: footer ALWAYS present with fixed height — bottom edge + thumb-zone
            // dismiss affordance never vanish on tab switch.
            if (selectedTab == 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = requestDismiss,
                        modifier = Modifier.weight(1f).height(SecondaryActionHeight)
                    ) {
                        Text("Cancel")
                    }
                    if (isClearMode) {
                        // Destructive clear gets its own signifier — never a blue "Save"
                        // that deletes. Error tone is contextual (modal the user opened),
                        // not persistent row noise, so K12/K28 hold.
                        OutlinedButton(
                            onClick = {
                                onSaveNotes(null)
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f).height(SecondaryActionHeight),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Clear Note", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = {
                                onSaveNotes(notesText.takeIf { it.isNotBlank() })
                                onDismiss()
                            },
                            enabled = saveEnabled,
                            modifier = Modifier.weight(1f).height(SecondaryActionHeight)
                        ) {
                            Text("Save Note", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                OutlinedButton(
                    onClick = requestDismiss,
                    modifier = Modifier.fillMaxWidth().height(SecondaryActionHeight)
                ) {
                    Text("Close")
                }
            }
        }
    }
}

@Composable
fun SwipeAdjustCell(
    currentValue: Double,
    activeInputFlow: StateFlow<ActiveInputTarget?>,
    setId: Long,
    adjustType: AdjustType,
    fallbackText: String,
    isCompleted: Boolean,
    modifier: Modifier = Modifier,
    step: Double = 1.0,
    targetValue: Double? = null,
    minValue: Double = 0.0,
    maxValue: Double = Double.MAX_VALUE,
    onCommit: (Double) -> Unit,
    onTap: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    isReadOnly: Boolean = false
) {
    val activeInput by activeInputFlow.collectAsStateWithLifecycle()
    val isActive = activeInput?.setId == setId && activeInput?.type == adjustType

    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val dragStepThresholdPx = with(density) { 35.dp.toPx() }

    // 🚀 STALE CLOSURE GUARD: Sikrer at pointerInput altid kalder nyeste lambda
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    val currentOnCommit by rememberUpdatedState(onCommit)

    var rememberedValue by remember { mutableDoubleStateOf(currentValue) }
    var dragStartValue by remember { mutableDoubleStateOf(currentValue) }
    var totalDrag by remember { mutableFloatStateOf(0f) }
    var lastStep by remember { mutableIntStateOf(0) }
    var isDragging by remember { mutableStateOf(false) }

    val showPlaceholder = !isDragging && currentValue == 0.0 && targetValue != null && !isCompleted

    LaunchedEffect(currentValue) { if (!isDragging) rememberedValue = currentValue }

    val displayText = when {
        showPlaceholder -> when (adjustType) {
            AdjustType.WEIGHT -> formatWeight(targetValue!!)
            AdjustType.REPS -> targetValue!!.toInt().toString()
            AdjustType.RPE -> formatRpe(targetValue!!.toFloat())
        }

        isDragging -> when (adjustType) {
            AdjustType.WEIGHT -> formatWeight(rememberedValue)
            AdjustType.REPS -> rememberedValue.toInt().toString()
            AdjustType.RPE -> formatRpe(rememberedValue.toFloat())
        }

        isActive -> activeInput?.currentValue?.ifEmpty { fallbackText } ?: fallbackText
        else -> fallbackText
    }

    val effectiveMax = if (adjustType == AdjustType.RPE) 10.0 else maxValue

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxHeight()
            .background(if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = HighlightAlpha) else Color.Transparent)


            .pointerInput(isReadOnly) {
                if (isReadOnly) return@pointerInput
                detectTapGestures(
                    onTap = { currentOnTap() },
                    onLongPress = { currentOnLongPress?.invoke() }
                )
            }
            .pointerInput(isCompleted, isReadOnly) {
                if (isCompleted || isReadOnly) return@pointerInput
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        dragStartValue = rememberedValue
                        totalDrag = 0f
                        lastStep = 0
                        isDragging = true
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        totalDrag += dragAmount.y
                        val steps = (-totalDrag / dragStepThresholdPx).toInt()
                        val newValue =
                            (dragStartValue + steps * step).coerceIn(minValue, effectiveMax)
                        if (steps != lastStep) {
                            lastStep = steps
                            rememberedValue = newValue
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDragEnd = {
                        isDragging = false
                        currentOnCommit(rememberedValue)
                    },
                    onDragCancel = {
                        isDragging = false
                        currentOnCommit(rememberedValue)
                    }


                )
            }
    )
    {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = displayText,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = DataFontFamily,
                    fontFeatureSettings = "tnum",
                    fontWeight = if (showPlaceholder) FontWeight.Normal else FontWeight.Bold
                ),
                color = when {
                    showPlaceholder -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
            // Efter: samme sted — R4: a completed cell in an EDITABLE context (active session,
// or completed workout in Edit mode) is tappable (tap opens numpad; K24 by design),
// so it earns the same solid "field" underline as an active cell. A read-only
// completed cell (no edit mode) keeps the faint underline = genuinely locked.
// This makes the affordance match the real tappability instead of looking dead.
            val isEditableLogged = isCompleted && !isReadOnly
            Spacer(Modifier.height(2.dp))
            Box(
                Modifier
                    .width(if (isActive || isEditableLogged) 20.dp else 14.dp)
                    .height(if (isActive || isEditableLogged) 2.dp else 1.dp)
                    .background(
                        color = if (isActive || isEditableLogged) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(1.dp)
                    )
            )
        }
    }

}


@Composable
fun SwipeHintBanner(visible: Boolean, onDismiss: () -> Unit) {
    if (!visible) return
    Surface(
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Tap a row to expand · Swipe → to log, ← to unlog",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun EmptyStateLayout(
    title: String,
    subtitle: String?,
    primaryButtonText: String,
    onPrimaryClick: () -> Unit,
    secondaryButton1Text: String,
    onSecondary1Click: () -> Unit,
    secondaryButton2Text: String,
    onSecondary2Click: () -> Unit,
    secondaryButton3Text: String? = null,
    secondaryButton3Icon: ImageVector? = null,
    onSecondary3Click: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(EmptyStatePadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.FitnessCenter,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(32.dp))
        IronLogSecondaryButton(
            text = primaryButtonText,
            icon = Icons.Default.Add,
            onClick = onPrimaryClick,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        IronLogSecondaryButton(
            text = secondaryButton1Text,
            icon = Icons.Default.Refresh,
            onClick = onSecondary1Click,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        IronLogSecondaryButton(
            text = secondaryButton2Text,
            icon = Icons.AutoMirrored.Filled.List,
            onClick = onSecondary2Click,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )
        if (secondaryButton3Text != null && onSecondary3Click != null) {
            Spacer(modifier = Modifier.height(12.dp))
            IronLogSecondaryButton(
                text = secondaryButton3Text,
                icon = secondaryButton3Icon ?: Icons.Default.Today,
                onClick = onSecondary3Click,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostSessionFlashScreen(
    summary: AnalyticsCalculator.SessionSummary,
    isToday: Boolean,
    activePeriodization: ProgramPeriodization?,
    onAdvanceWeek: () -> Unit,
    onExport: () -> Unit,
    onDone: () -> Unit
) {
    var showAdvanceConfirm by remember { mutableStateOf(false) }
// Efter: samme sted
    if (showAdvanceConfirm) {
        // ADV-01: read the derived marker, never recompute weekInBlock + 1 here.
        val rollsOver = activePeriodization?.isLastWeekInBlock == true
        val nextWeek = activePeriodization?.nextWeekInBlock ?: 1
        val nextBlockName = activePeriodization?.nextBlockType?.displayName
        val currentBlockName = activePeriodization?.blockType?.displayName
        AlertDialog(
            onDismissRequest = { showAdvanceConfirm = false },
            title = {
                Text(
                    if (rollsOver && nextBlockName != null) "Start $nextBlockName?"
                    else "Advance to Week $nextWeek?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    if (rollsOver && nextBlockName != null && currentBlockName != null) {
                        "Completes $currentBlockName and begins $nextBlockName (Week 1 of the next block). " +
                                "This week's logged workout is kept — only the program marker advances."
                    } else {
                        "Moves your active program forward to Week $nextWeek. " +
                                "This week's logged workout is kept — only the program marker advances."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = { showAdvanceConfirm = false; onAdvanceWeek() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text("ADVANCE", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAdvanceConfirm = false }) { Text("CANCEL") }
            }
        )
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onExport,
                        modifier = Modifier
                            .weight(1f)
                            .height(SecondaryActionHeight),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text("EXPORT CSV", fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                    }
                    Button(
                        onClick = onDone,
                        modifier = Modifier
                            .weight(1f)
                            .height(SecondaryActionHeight),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text("DONE", fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp)
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(paddingValues)
                .padding(horizontal = SheetPadding, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "SESSION REPORT",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "WORKOUT COMPLETE",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(24.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KpiBlock(
                        label = "Duration",
                        value = summary.durationMinutes.toString(),
                        unit = "MIN",
                        modifier = Modifier.weight(1f)
                    )
                    KpiBlock(
                        label = "Volume",
                        value = formatTonnage(summary.totalTonnage),
                        unit = "KG",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KpiBlock(
                        label = "RPE Match",
                        value = if (summary.hasRpeData) summary.rpeCompliancePercent.toString() else "—",
                        unit = if (summary.hasRpeData) "%" else "",
                        modifier = Modifier.weight(1f)
                    )
                    // Efter
                    KpiBlock(
                        label = "PRs",
                        value = summary.prsBroken.toString(),
                        unit = "",
                        highlight = summary.prsBroken > 0,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (summary.hasRpeData) {
                    Text(
                        text = "RPE Match: planned vs felt RPE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))

                // ── 3. PERFORMANCE SECTION ──
                IndustrialSectionCard {
                    Text(
                        "Performance",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    if (summary.totalCompletedSets == 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.FitnessCenter,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                "No sets logged this session.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        // Efter: samme sted (fortegns-/K12-korrekt: grøn fremgang, rød tilbagegang, grå neutral)
                    } else if (summary.topLiftName != null && summary.topLiftDelta != null) {
                        val delta = summary.topLiftDelta

                        val (deltaColor, deltaBg, deltaSign) = when {
                            delta > 0.0 -> Triple(
                                SignalGreenOnTint,                          // FIX 1b: AA-safe text on green tint
                                SignalGreen.copy(alpha = 0.15f),
                                "+"
                            )

                            delta < 0.0 -> Triple(
                                SignalRedOnTint,                            // FIX 1b: AA-safe text on red tint
                                MaterialTheme.colorScheme.error.copy(alpha = 0.15f),
                                "−"
                            )

                            else -> Triple(                                 // neutral: solid surfaceVariant bg, unchanged
                                MaterialTheme.colorScheme.onSurfaceVariant,
                                MaterialTheme.colorScheme.surfaceVariant,
                                ""
                            )
                        }
                        val deltaLabel = if (delta > 0.0) "e1RM Improvement" else "e1RM vs. Best"
                        val deltaText =
                            "$deltaSign${
                                String.format(
                                    Locale.US,
                                    "%.1f",
                                    kotlin.math.abs(delta)
                                )
                            } KG"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    summary.topLiftName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    deltaLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = deltaBg,
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Text(
                                    deltaText,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = DataFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = deltaColor,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.TrendingFlat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                "Baseline maintained. Log more sets for e1RM tracking.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // ── 4. PERIODIZATION ACTION ZONE ──
                if (isToday && activePeriodization != null) {
                    Spacer(modifier = Modifier.height(16.dp))

                    IndustrialSectionCard {
                        Text(
                            "Periodization",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            activePeriodization.programName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "${activePeriodization.blockType.displayName} · Week ${activePeriodization.weekInBlock}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = { showAdvanceConfirm = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(SecondaryActionHeight),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        ) {
// Efter: samme sted (indrykning vejledende — match på tokens)
                            Text(
                                text = if (activePeriodization.isLastWeekInBlock) {
                                    "START ${
                                        activePeriodization.nextBlockType.displayName.uppercase(
                                            Locale.US
                                        )
                                    }"
                                } else {
                                    "ADVANCE TO WEEK ${activePeriodization.nextWeekInBlock}"
                                },
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

// Efter: samme sted
// VOL-01 (K2): round, do not truncate — a .5-ending total lost 1 kg systematically.
private fun formatTonnage(v: Double): String =
    String.format(Locale.US, "%,d", v.roundToInt())

// Efter: samme sted — modifier-param erstatter fast width(120.dp); maxLines=1 forhindrer wrap
@Composable
private fun KpiBlock(
    label: String,
    value: String,
    unit: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (highlight) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.large,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = DataFontFamily,
                        fontWeight = FontWeight.Black,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (highlight) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                if (unit.isNotBlank()) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostWorkoutSurveyDialog(
    onDismiss: () -> Unit,
    onSubmit: (Int?, Int?, Float?) -> Unit,
    programName: String? = null,
    incompleteSets: Int = 0
) {
    val haptic = LocalHapticFeedback.current
    var sleep by remember { mutableIntStateOf(3) }
    var stress by remember { mutableIntStateOf(3) }
    var rpe by remember { mutableFloatStateOf(8f) }   // #1: Float for 0.5 steps
    var showCancelDialog by remember { mutableStateOf(false) }
    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("Discard survey?") },
            text = { Text("Your answers will be lost and the workout will remain active.") },
            confirmButton = {
                TextButton(onClick = {
                    showCancelDialog = false; onDismiss()
                }) { Text("Discard", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showCancelDialog = false
                }) { Text("Keep editing") }
            }
        )
    }
    ModalBottomSheet(
        onDismissRequest = { showCancelDialog = true },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = null,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())   // #2-guard: anchors add height; keep SAVE/CANCEL reachable
                .padding(horizontal = DialogPadding, vertical = DialogPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Session Metrics",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!programName.isNullOrBlank()) {   // F5
                Text(
                    text = programName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            if (incompleteSets > 0) {
                Text(
                    text = if (incompleteSets == 1) "1 set still incomplete"
                    else "$incompleteSets sets still incomplete",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            Spacer(Modifier.height(24.dp))
            SegmentedGridRow(
                label = "Sleep Quality",
                options = listOf(1, 2, 3, 4, 5),
                selectedValue = sleep,
                onValueChange = {
                    sleep = it; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
                display = { it.toString() },
                criticalCondition = { it <= 2 },
                startLabel = "Poor",
                endLabel = "Great"
            )
            SegmentedGridRow(
                label = "Life Stress",
                options = listOf(1, 2, 3, 4, 5),
                selectedValue = stress,
                onValueChange = {
                    stress = it; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
                display = { it.toString() },
                criticalCondition = { it >= 4 },
                startLabel = "Low",
                endLabel = "High"
            )
// Efter: samme sted
            SegmentedGridRow(
                label = "Session RPE",
                options = SESSION_RPE_WHOLE,            // #1-bredde: primary row, 5 cells (~62dp @360dp)
                interleavedOptions = SESSION_RPE_HALF,  // half-steps inset under the primary gaps
                selectedValue = rpe,
                onValueChange = {
                    rpe = it; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
                display = { formatRpe(it) },
                criticalCondition = { it >= 9f }
            )
            Spacer(Modifier.height(40.dp))
            Button(
                onClick = { onSubmit(sleep, stress, rpe) }, modifier = Modifier
                    .fillMaxWidth()
                    .height(PrimaryActionHeight), shape = MaterialTheme.shapes.medium
            ) { Text("SAVE & FINISH", fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showCancelDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SecondaryActionHeight),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) { Text("CANCEL", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}


@Composable
fun <T> SegmentedGridRow(
    label: String,
    options: List<T>,
    selectedValue: T,
    onValueChange: (T) -> Unit,
    display: (T) -> String,
    criticalCondition: (T) -> Boolean = { false },
    startLabel: String? = null,
    endLabel: String? = null,
    // #1-bredde: optional inset secondary row (e.g. 0.5 steps under whole steps).
    // Rendered as a narrower bordered band offset by half a primary cell so each
    // secondary cell centers under the gap between two primary cells — preserving
    // linear position=value mapping while keeping every cell >=48dp wide.
    // Contract: secondary[i] sits under the gap between primary[i] and primary[i+1],
    // so pass interleavedOptions.size == options.size - 1 for centered alignment.
    // Null (default) = single-row control, identical to SLEEP/STRESS (K27 extension).
    interleavedOptions: List<T>? = null
) {
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 6.dp, start = 4.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(SecondaryActionHeight)
                .border(1.dp, outlineColor, RoundedCornerShape(6.dp))
                .clip(RoundedCornerShape(6.dp))
        ) {
            options.forEachIndexed { index, option ->
                val isSelected = selectedValue == option
                val isCritical = criticalCondition(option)
                val bgColor = when {
                    isSelected && isCritical -> MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                    else -> Color.Transparent
                }
                val textColor = when {
                    isSelected && isCritical -> MaterialTheme.colorScheme.error; isSelected -> MaterialTheme.colorScheme.primary; else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(bgColor)
                        .clickable { onValueChange(option) }
                        .drawBehind {
                            if (index < options.size - 1) {
                                drawLine(
                                    color = outlineColor,
                                    start = Offset(size.width, 0f),
                                    end = Offset(size.width, size.height),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = display(option),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                        ),
                        color = textColor
                    )
                }
            }
        }
        // #1-bredde: inset secondary row. Outer Row carries the half-cell leading/
        // trailing offset via weight(0.5f) spacers; the inner bordered band takes
        // weight(size) so its cells match the primary row's cell width exactly.
        // Chip body is intentionally mirrored from the primary row (same file, same
        // function — keep the two blocks in sync on any styling change).
        if (!interleavedOptions.isNullOrEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.weight(0.5f))
                Row(
                    modifier = Modifier
                        .weight(interleavedOptions.size.toFloat())
                        .height(SecondaryActionHeight)
                        .border(1.dp, outlineColor, RoundedCornerShape(6.dp))
                        .clip(RoundedCornerShape(6.dp))
                ) {
                    interleavedOptions.forEachIndexed { index, option ->
                        val isSelected = selectedValue == option
                        val isCritical = criticalCondition(option)
                        val bgColor = when {
                            isSelected && isCritical -> MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                            isSelected -> MaterialTheme.colorScheme.primaryContainer
                            else -> Color.Transparent
                        }
                        val textColor = when {
                            isSelected && isCritical -> MaterialTheme.colorScheme.error; isSelected -> MaterialTheme.colorScheme.primary; else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(bgColor)
                                .clickable { onValueChange(option) }
                                .drawBehind {
                                    if (index < interleavedOptions.size - 1) {
                                        drawLine(
                                            color = outlineColor,
                                            start = Offset(size.width, 0f),
                                            end = Offset(size.width, size.height),
                                            strokeWidth = 1.dp.toPx()
                                        )
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = display(option),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFeatureSettings = "tnum",
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                                ),
                                color = textColor
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(0.5f))
            }
        }
        if (startLabel != null || endLabel != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, start = 4.dp, end = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = startLabel.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = endLabel.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
