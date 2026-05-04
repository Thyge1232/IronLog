package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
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
    activeFocusTarget: FocusTarget?,
    isToday: Boolean,
    restTimerDuration: Int,
    barbellWeight: Double,
    activeInput: ActiveInputTarget?,
    onCellTap: (Long, Long, AdjustType, String) -> Unit,
    onEmptyAction: (EmptyWorkoutAction) -> Unit,
    onLogSet: (Long, Boolean) -> Unit,
    onUpdateSet: (setId: Long, weight: Double, reps: Int, rpe: Float?) -> Unit,
    onSwap: (Long) -> Unit,
    onChangeBarbell: (Double) -> Unit,
    onAddSet: (Long) -> Unit,
    onDeleteSet: (Long) -> Unit,
    onDeleteExercise: (Long) -> Unit,
    onReorder: (List<ExerciseWithSets>) -> Unit
) {
    val exercises = remember(pageState.exercises) {
        pageState.exercises.toMutableStateList()
    }
    val expandedStates = remember { mutableStateMapOf<Long, Boolean>() }

    val lazyListState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(
        lazyListState = lazyListState,
        onMove = { from, to ->
            exercises.add(to.index, exercises.removeAt(from.index))
            onReorder(exercises.toList())
        }
    )

    LaunchedEffect(activeInput) {
        activeInput?.exerciseId?.let { activeExerciseId ->
            val index = exercises.indexOfFirst { it.exercise.id == activeExerciseId }
            if (index != -1) {
                lazyListState.animateScrollToItem(
                    index = index,
                    scrollOffset = -100
                )
            }
        }
    }

    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val bottomPadding = if (activeInput != null) {
        if (imeBottom > 0.dp) imeBottom else 280.dp
    } else 16.dp
    val density = LocalDensity.current
    val focusScrollOffsetPx = remember { with(density) { -150.dp.toPx().toInt() } }

    LaunchedEffect(activeFocusTarget) {
        val target = activeFocusTarget ?: return@LaunchedEffect
        if (activeInput != null) return@LaunchedEffect
        if (expandedStates[target.exerciseId] != true) {
            expandedStates[target.exerciseId] = true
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

        AnimatedContent(
            targetState = exercises.isEmpty(),
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "emptyContentTransition"
        ) { isEmpty ->
            if (isEmpty) {
                EmptyWorkoutContent(
                    date = pageState.date,
                    onAction = onEmptyAction
                )
            } else {
                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(
                        bottom = bottomPadding,
                        start = 8.dp,
                        end = 8.dp,
                        top = 2.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(exercises, key = { it.exercise.id }) { item ->
                        val exerciseId = item.exercise.id
                        val isExpanded = expandedStates[exerciseId] ?: false

                        LaunchedEffect(activeInput) {
                            if (activeInput?.exerciseId == exerciseId && !isExpanded) {
                                expandedStates[exerciseId] = true
                            }
                        }

                        ReorderableItem(reorderState, key = item.exercise.id) { isDragging ->
                            ExerciseGridCard(
                                item = item,
                                isExpanded = isExpanded,
                                onToggleExpand = { expanded -> expandedStates[exerciseId] = expanded },
                                activeInput = activeInput,
                                activeFocusTarget = activeFocusTarget, // 🆕 TILFØJET HER
                                onCellTap = onCellTap,
                                barbellWeight = barbellWeight,
                                onLogSet = onLogSet,
                                onUpdateSet = onUpdateSet,
                                onSwap = { onSwap(item.exercise.id) },
                                onChangeBarbell = onChangeBarbell,
                                onAddSet = { onAddSet(item.exercise.id) },
                                onDeleteSet = onDeleteSet,
                                onDeleteExercise = {
                                    expandedStates.remove(exerciseId)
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
                }
            }
        }
    }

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