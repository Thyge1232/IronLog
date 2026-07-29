package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.ui.components.IronLogSecondaryButton
import com.example.mymenuapp.ui.theme.ScreenPadding
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

sealed interface EmptyWorkoutAction {
    data class ImportTemplate(val date: LocalDate) : EmptyWorkoutAction
    data class CopyHistory(val date: LocalDate) : EmptyWorkoutAction
    data class BuildScratch(val date: LocalDate) : EmptyWorkoutAction
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WorkoutSessionScreen(
    pageState: WorkoutPageState,
    activeInputFlow: StateFlow<ActiveInputTarget?>,
    activeFocusTarget: FocusTarget?,
    isToday: Boolean,
    restTimerDuration: Int,
    barbellWeight: Double,
    onCellTap: (Long, Long, AdjustType, String) -> Unit,
    onEmptyAction: (EmptyWorkoutAction) -> Unit,
    onLogSet: (Long, Boolean) -> Unit,
    onUpdateSet: (setId: Long, weight: Double, reps: Int, rpe: Float?) -> Unit,
    onSwap: (Long) -> Unit,
    onChangeBarbell: (Double) -> Unit,
    onAddSet: (Long) -> Unit,
    onDeleteSet: (Long) -> Unit,
    onDeleteExercise: (Long) -> Unit,
    onSaveNotes: (Long, String?) -> Unit,
    onReorder: (List<ExerciseWithSets>) -> Unit,
    onAddExercise: () -> Unit,
    onDeleteWorkout: () -> Unit,
    setsEditable: Boolean = false,
    showSwipeHint: Boolean,
    onDismissSwipeHint: () -> Unit,
    expandedStates: SnapshotStateMap<String, Boolean>,
    onGoToToday: () -> Unit = {},
    onFetchHistoryNotes: (suspend (Long) -> List<Pair<String, String>>)? = null
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val hasAnyCompletedSet = remember(pageState.exercises) {
        pageState.exercises.flatMap { it.sets }.any { it.isCompleted }
    }
    LaunchedEffect(hasAnyCompletedSet) {
        if (hasAnyCompletedSet) onDismissSwipeHint()
    }
    val exercises = remember(pageState.date) {
        mutableStateListOf<ExerciseWithSets>().also { it.addAll(pageState.exercises) }
    }
    val activeInput by activeInputFlow.collectAsStateWithLifecycle()
    val isReadOnly = pageState.workout?.isCompleted == true
    val lazyListState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(
        lazyListState = lazyListState,
        onMove = { from, to ->
            exercises.add(to.index, exercises.removeAt(from.index))
        }
    )

    LaunchedEffect(reorderState) {
        snapshotFlow { reorderState.isAnyItemDragging }
            .distinctUntilChanged()
            .drop(1)
            .collect { isDragging ->
                if (!isDragging) onReorder(exercises.toList())
            }
    }

    LaunchedEffect(pageState.exercises, reorderState.isAnyItemDragging) {
        val newItems = pageState.exercises
        val structuralChange = exercises.size != newItems.size ||
                exercises.indices.any { i -> exercises[i].clientId != newItems[i].clientId }

        if (structuralChange && !reorderState.isAnyItemDragging) {
            Snapshot.withMutableSnapshot {
                exercises.clear()
                exercises.addAll(newItems)
            }
        }
    }

    val numpadHeight = 280.dp

    val density = LocalDensity.current
    val focusScrollOffsetPx = remember(numpadHeight, density) {
        with(density) { -(numpadHeight + 40.dp).toPx().toInt() }
    }

    val exerciseLookup = remember(pageState.exercises) {
        pageState.exercises.associateBy { it.clientId }
    }

    LaunchedEffect(activeFocusTarget) {
        val target = activeFocusTarget ?: return@LaunchedEffect
        if (activeInput != null) return@LaunchedEffect
        val targetClientId = exercises.find { it.exercise.id == target.exerciseId }?.clientId
        if (targetClientId != null && expandedStates[targetClientId] != true) {
            expandedStates.keys.forEach { key ->
                if (key != targetClientId) expandedStates[key] = false
            }
            expandedStates[targetClientId] = true
        }
        val index = withTimeoutOrNull(300L) {
            snapshotFlow { exercises.indexOfFirst { it.exercise.id == target.exerciseId } }
                .first { it != -1 }
        }
        if (index != null && !lazyListState.isScrollInProgress) {
            lazyListState.animateScrollToItem(index, scrollOffset = focusScrollOffsetPx)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        when {
            pageState.exercises.isEmpty() -> EmptyWorkoutContent(
                date = pageState.date,
                isToday = isToday,
                onAction = onEmptyAction,
                onGoToToday = onGoToToday
            )

            else -> {
                SwipeHintBanner(
                    visible = showSwipeHint && !hasAnyCompletedSet && pageState.exercises.any { ex -> ex.sets.any { !it.isCompleted } },
                    onDismiss = onDismissSwipeHint
                )
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = if (activeInput != null) numpadHeight else 16.dp),
                    state = lazyListState,
                    contentPadding = PaddingValues(top = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(exercises, key = { it.clientId }) { item ->

                        val currentItem = exerciseLookup[item.clientId] ?: item
                        val clientId = currentItem.clientId
                        val exerciseId = currentItem.exercise.id
                        val isExpanded = expandedStates[clientId] ?: false

                        ReorderableItem(reorderState, key = item.clientId) { isDragging ->                            LaunchedEffect(isDragging) {
                                if (isDragging) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            ExerciseGridCard(
                                item = currentItem,
                                isExpanded = isExpanded,
                                onToggleExpand = { expanded ->
                                    if (expanded) {
                                        expandedStates.keys.forEach { key ->
                                            if (key != clientId) expandedStates[key] = false
                                        }
                                    }
                                    expandedStates[clientId] = expanded
                                },
                                activeInputFlow = activeInputFlow,
                                activeFocusTarget = activeFocusTarget,
                                onCellTap = onCellTap,
                                barbellWeight = barbellWeight,
                                onLogSet = onLogSet,
                                onUpdateSet = onUpdateSet,
                                onSwap = { onSwap(exerciseId) },
                                onChangeBarbell = onChangeBarbell,
                                onAddSet = { onAddSet(exerciseId) },
                                onDeleteSet = onDeleteSet,
                                onDeleteExercise = {
                                    expandedStates.remove(clientId)
                                    onDeleteExercise(exerciseId)
                                },
                                onSaveNotes = { notes -> onSaveNotes(exerciseId, notes) },
                                dragHandleModifier = if (isReadOnly) null else Modifier.longPressDraggableHandle(),
                                isDragging = isDragging,
                                isReadOnly = isReadOnly,
                                setsEditable = setsEditable,
                                onFetchHistoryNotes = { exId -> onFetchHistoryNotes?.invoke(exId) ?: emptyList() }
                            )

                        }
                    }
                    if (pageState.workout == null || !pageState.workout.isCompleted) {
                        item(key = "add_exercise_button") {
                            IronLogSecondaryButton(
                                text = "Add Exercise",
                                icon = Icons.Default.Add,
                                onClick = onAddExercise,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = ScreenPadding, vertical = 8.dp)
                            )
                        }
                    }
                    if (!isToday) {
                        item(key = "jump_to_today_button") {
                            IronLogSecondaryButton(
                                text = "Jump to Today",
                                icon = Icons.Default.Today,
                                onClick = onGoToToday,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = ScreenPadding, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete this workout?") },
            text = {
                Text(
                    if (isToday)
                        "This will permanently delete all exercises and logged sets for today. This action cannot be undone."
                    else
                        "This will remove the planned workout for this date. This action cannot be undone."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { showDeleteDialog = false; onDeleteWorkout() },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },

            dismissButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                }) { Text("Cancel") }
            }
        )
    }
}


@Composable
private fun EmptyWorkoutContent(
    date: LocalDate,
    isToday: Boolean,
    onAction: (EmptyWorkoutAction) -> Unit,
    onGoToToday: () -> Unit
) {
    EmptyStateLayout(
        title = "Workout is empty",
        subtitle = date.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)),
        primaryButtonText = "Add Exercise",
        onPrimaryClick = { onAction(EmptyWorkoutAction.BuildScratch(date)) },
        secondaryButton1Text = "Copy from History",
        onSecondary1Click = { onAction(EmptyWorkoutAction.CopyHistory(date)) },
        secondaryButton2Text = "Import Template",
        onSecondary2Click = { onAction(EmptyWorkoutAction.ImportTemplate(date)) },
        secondaryButton3Text = if (!isToday) "Jump to Today" else null,
        secondaryButton3Icon = Icons.Default.Today,
        onSecondary3Click = if (!isToday) onGoToToday else null
    )
}
