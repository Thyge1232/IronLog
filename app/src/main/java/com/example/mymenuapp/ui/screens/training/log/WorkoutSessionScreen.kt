package com.example.mymenuapp.ui.screens.training.log
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color // ✅ FIX: Compose Color, ikke android.graphics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.time.LocalDate
import java.time.format.DateTimeFormatter

sealed interface EmptyWorkoutAction {
    data class ImportTemplate(val date: LocalDate) : EmptyWorkoutAction
    data class CopyHistory(val date: LocalDate) : EmptyWorkoutAction
    data class BuildScratch(val date: LocalDate) : EmptyWorkoutAction
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WorkoutSessionScreen(
    pageState: WorkoutPageState,
    activeInputFlow: StateFlow<ActiveInputTarget?>, // ✅ KUN Flow, ingen duplikat
    activeFocusTarget: FocusTarget?, // ✅ TILFØJET: Manglende parameter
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
    onReorder: (List<ExerciseWithSets>) -> Unit,
    onAddExercise: () -> Unit,
    onDeleteWorkout: () -> Unit,
) {
    val expandedStates = remember { mutableStateMapOf<String, Boolean>() }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val exercises = remember(pageState.date) {
        mutableStateListOf<ExerciseWithSets>().also { it.addAll(pageState.exercises) }
    }
    // ✅ OBSERVER FLOW LOKALT - kun denne composable ser den ændrede værdi
    val activeInput by activeInputFlow.collectAsStateWithLifecycle()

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

    LaunchedEffect(pageState.exercises) {
        val newItems = pageState.exercises
        val structuralChange = exercises.size != newItems.size ||
                exercises.indices.any { i -> exercises[i].clientId != newItems[i].clientId }

        if (structuralChange) {
            Snapshot.withMutableSnapshot {
                exercises.clear()
                exercises.addAll(newItems)
            }
        }
    }

    // ✅ DYNAMISK PADDING: Beregn numpad-højde korrekt
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val numpadHeight = 280.dp // Din CustomNumpad højde
    val bottomPadding = if (activeInput != null) {
        if (imeBottom > 0.dp) imeBottom else numpadHeight
    } else 16.dp

    // ✅ DYNAMISK SCROLL-OFFSET: Brug density til at beregne offset baseret på numpad-højde
    val density = LocalDensity.current
    val focusScrollOffsetPx = remember(numpadHeight, density) {
        with(density) { -(numpadHeight + 40.dp).toPx().toInt() } // +40dp buffer for header
    }

    // ✅ FIX: Scroll kun når activeInput ændres, med dynamisk offset
    LaunchedEffect(activeInput) {
        val exerciseId = activeInput?.exerciseId ?: return@LaunchedEffect
        val targetClientId = exercises.find { it.exercise.id == exerciseId }?.clientId
        if (targetClientId != null && expandedStates[targetClientId] != true) {
            expandedStates[targetClientId] = true
        }
        val index = exercises.indexOfFirst { it.exercise.id == exerciseId }
        if (index != -1) {
            // ✅ Brug det dynamisk beregnede offset i stedet for hårdkodet -100
            lazyListState.animateScrollToItem(index = index, scrollOffset = focusScrollOffsetPx)
        }
    }

    LaunchedEffect(activeFocusTarget) {
        val target = activeFocusTarget ?: return@LaunchedEffect
        if (activeInput != null) return@LaunchedEffect // Skip hvis numpad allerede styrer scroll
        val targetClientId = exercises.find { it.exercise.id == target.exerciseId }?.clientId
        if (targetClientId != null && expandedStates[targetClientId] != true) {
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
            pageState.exercises.isEmpty() && pageState.isLoading -> Box(Modifier.fillMaxSize())
            pageState.exercises.isEmpty() -> EmptyWorkoutContent(
                date = pageState.date,
                onAction = onEmptyAction
            )
            else -> {
                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(
                        bottom = bottomPadding, // ✅ Dynamisk padding baseret på numpad/IME
                        start = 8.dp,
                        end = 8.dp,
                        top = 2.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(exercises, key = { it.clientId }) { item ->
                        val currentItem = pageState.exercises.find { it.clientId == item.clientId } ?: item
                        val clientId = currentItem.clientId
                        val exerciseId = currentItem.exercise.id
                        val isExpanded = expandedStates[clientId] ?: false

                        ReorderableItem(reorderState, key = item.clientId) { isDragging ->
                            ExerciseGridCard(
                                item = currentItem,
                                isExpanded = isExpanded,
                                onToggleExpand = { expanded -> expandedStates[clientId] = expanded },
                                activeInputFlow = activeInputFlow, // ✅ Send Flow, ikke snapshot
                                activeFocusTarget = activeFocusTarget, // ✅ Nu tilgængelig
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
                                dragHandle = {
                                    Icon(
                                        Icons.Default.DragHandle,
                                        contentDescription = null,
                                        modifier = Modifier.draggableHandle(),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                isDragging = isDragging
                            )
                        }
                    }
                    item(key = "add_exercise_button") {
                        TextButton(
                            onClick = onAddExercise,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Add Exercise")
                        }
                    }
                    if (pageState.workout != null && !pageState.workout.isCompleted) item(key = "delete_workout_button") {
                        TextButton(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Delete Workout")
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
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun ActiveCellText(
    flow: StateFlow<ActiveInputTarget?>,
    setId: Long,
    type: AdjustType,
    fallback: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified // ✅ Compose Color
) {
    val input by flow.collectAsStateWithLifecycle()
    val text = if (input?.setId == setId && input?.type == type) {
        input?.currentValue?.ifEmpty { fallback } ?: fallback
    } else {
        fallback
    }
    Text(text = text, style = style, color = color, modifier = modifier, maxLines = 1)
}

@Composable
private fun EmptyWorkoutContent(
    date: LocalDate,
    onAction: (EmptyWorkoutAction) -> Unit
) {
    EmptyStateLayout(
        title = "Workout is empty",
        subtitle = date.format(DateTimeFormatter.ofPattern("EEE, MMM d")),
        primaryButtonText = "Add Exercise",
        onPrimaryClick = { onAction(EmptyWorkoutAction.BuildScratch(date)) },
        secondaryButton1Text = "Copy from History",
        onSecondary1Click = { onAction(EmptyWorkoutAction.CopyHistory(date)) },
        secondaryButton2Text = "Import Template",
        onSecondary2Click = { onAction(EmptyWorkoutAction.ImportTemplate(date)) }
    )
}