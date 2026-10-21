package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.graphics.compositeOver
import com.example.mymenuapp.ui.theme.HighlightAlpha
import com.example.mymenuapp.ui.components.IronLogOverflowMenu
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.ArrowLeftRight
import com.composables.icons.lucide.NotebookPen
import com.composables.icons.lucide.Lucide
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogGroupHeader
import com.example.mymenuapp.ui.components.RowInstruction
import com.example.mymenuapp.ui.components.RowMeta
import com.example.mymenuapp.ui.components.RowTitle
import com.example.mymenuapp.ui.components.RowTrailingIconButton
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.theme.DataFontFamily
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SignalRedOnTint
import com.example.mymenuapp.ui.theme.SignalRole
import com.example.mymenuapp.ui.theme.TextBlue
import com.example.mymenuapp.ui.theme.signalPalette
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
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
    dragHandleModifier: Modifier? = null,
    isReadOnly: Boolean = false,
    setsEditable: Boolean = false,
    onFetchHistoryNotes: suspend (Long) -> List<Pair<String, String>> = { emptyList() },
    modifier: Modifier = Modifier
) {
    var isDeleteMode by remember { mutableStateOf(false) }
    var showDeleteExerciseDialog by rememberSaveable { mutableStateOf(false) }
    var showRowMenu by remember { mutableStateOf(false) }
    var showNotesDialog by rememberSaveable { mutableStateOf(false) }
    var notesText by rememberSaveable { mutableStateOf("") }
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
    val collapsedPreview = remember(item.sets) {
        val completed = item.sets.filter { it.isCompleted && !it.isAutoGenerated }
        when {
            completed.isEmpty() -> null
            completed.distinctBy { it.weight to it.reps }.size == 1 ->
                if (completed.size > 1) "${completed.size} × ${formatWeight(completed.first().weight)}\u00A0kg × ${completed.first().reps}"
                else null

            else -> completed.joinToString(" · ") { "${formatWeight(it.weight)}\u00A0kg × ${it.reps}" }
        }
    }
    val lastSessionDisplay = remember(item.history) {
        val completedHistory = item.history.filter { it.isCompleted }
        when {
            completedHistory.isEmpty() -> null
            completedHistory.distinctBy { it.weight to it.reps }.size == 1 ->
                if (completedHistory.size > 1) "${completedHistory.size} × ${formatWeight(completedHistory.first().weight)}\u00A0kg × ${completedHistory.first().reps}"
                else "${formatWeight(completedHistory.first().weight)}\u00A0kg × ${completedHistory.first().reps}"

            else -> completedHistory.joinToString(" · ") { "${formatWeight(it.weight)}\u00A0kg × ${it.reps}" }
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

    // Kun afsluttet session renderer dette; formateres via lokal formatter.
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
            body = "All sets will be deleted.",
            confirmLabel = "Delete",
            onConfirm = { onDeleteExercise(); showDeleteExerciseDialog = false },
            onDismiss = { showDeleteExerciseDialog = false },
            icon = Lucide.Trash2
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

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = if (isDragging) MaterialTheme.colorScheme.primaryContainer
        else if (showRowMenu) MaterialTheme.colorScheme.primary.copy(alpha = HighlightAlpha)
            .compositeOver(MaterialTheme.colorScheme.surfaceContainer)
        else MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column {
            IronLogGroupHeader(
                expanded = isExpanded,
                onClick = { onToggleExpand(!isExpanded) },
                containerColor = Color.Transparent,
                horizontalPadding = ScreenPadding,
                dragHandleModifier = dragHandleModifier,
                trailing = {
                    if (item.sets.isNotEmpty()) {
                        ExerciseSetCounterBadge(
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
                            contentDescription = "More options for ${item.template?.name ?: "Exercise"}"
                        )
                        IronLogOverflowMenu(
                            expanded = showRowMenu,
                            onDismissRequest = { showRowMenu = false },
                            header = item.template?.name ?: "Exercise"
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
                                    notesText = item.exercise.notes.orEmpty()
                                    showNotesDialog = true
                                }
                            )

                            if (!setReadOnly) {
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
                                    onClick = { showRowMenu = false; onSwap() }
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
                                    onClick = { showRowMenu = false; showDeleteExerciseDialog = true }
                                )
                            }
                        }
                    }
                },
                content = {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RowTitle(
                                text = item.template?.name ?: "Exercise",
                                modifier = Modifier.weight(1f, fill = false)
                            )

                            val metaTag = item.template?.brand?.takeIf { it.isNotBlank() }
                                ?: item.template?.equipment?.name?.lowercase()
                                    ?.replaceFirstChar { it.uppercase(Locale.ENGLISH) }
                            metaTag?.let { RowMeta(" · $it") }
                        }
                        if (isReadOnly) {
                            // LX12: På afsluttet session prioriteres faktisk løft over prognose.
                            item.targetDisplay?.let { RowInstruction(it) }
                            nextSessionDisplay?.let { RowMeta(it) }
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
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    // UI2-#5: strukturen herunder er UnifiedSetRow's, linje for linje —
                    // indre Row(weight(1f)) med de fire vægte og tre dividere, så
                    // check-kolonnen udenfor. Se kommentaren ved COL_WEIGHT_SET.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { heading() }
                            .padding(bottom = 8.dp)
                    ) {
                        Row(modifier = Modifier.weight(1f)) {
                            SetGridHeaderLabel("SET", Modifier.weight(COL_WEIGHT_SET))
                            Spacer(Modifier.width(ColumnDividerWidth))
                            SetGridHeaderLabel("KG", Modifier.weight(COL_WEIGHT_KG))
                            Spacer(Modifier.width(ColumnDividerWidth))
                            SetGridHeaderLabel("REPS", Modifier.weight(COL_WEIGHT_REPS))
                            Spacer(Modifier.width(ColumnDividerWidth))
                            SetGridHeaderLabel("RPE", Modifier.weight(COL_WEIGHT_RPE))
                        }
                        Spacer(Modifier.width(CheckColumnGutter))
                        // LX14: kolonnen bærer slet-handlingen i delete-mode, og headeren siger det.
                        SetGridHeaderLabel(if (isDeleteMode) "⊖" else "✓", Modifier.width(CheckColumnWidth))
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
                                isDeleteMode = isDeleteMode
                            )
                        }
                    }
                    if (!isReadOnly) {
                        // LX29: Centreret par af ens-bredde piller for Add/Remove.
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(
                                12.dp,
                                Alignment.CenterHorizontally
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SetActionPill(
                                label = "Add Set",
                                icon = Icons.Default.Add,
                                tint = TextBlue,
                                onClick = onAddSet
                            )
                            SetActionPill(
                                label = if (isDeleteMode) "Done" else "Remove Sets",
                                icon = if (isDeleteMode) Icons.Default.Check else Icons.Default.RemoveCircleOutline,
                                tint = if (isDeleteMode) SignalRedOnTint
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                // #5 AC3: nothing to remove -> disabled. DONE stays tappable to exit.
                                enabled = isDeleteMode || item.sets.isNotEmpty(),
                                onClick = { isDeleteMode = !isDeleteMode }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseSetCounterBadge(done: Int, total: Int, modifier: Modifier = Modifier) {
    val (palette, icon) = when {
        done >= total -> signalPalette(SignalRole.SUCCESS) to Icons.Default.CheckCircle
        done > 0 -> signalPalette(SignalRole.WARNING) to Icons.Default.Circle
        else -> null to null
    }
    val contentColor = palette?.onTint ?: MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = modifier,
        color = palette?.tint ?: MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.small
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(horizontal = 8.dp, vertical = 2.dp)
                .clearAndSetSemantics { contentDescription = "$done of $total sets logged" }
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(if (done >= total) 16.dp else 12.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = "$done/$total",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = DataFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = contentColor
            )
        }
    }
}
