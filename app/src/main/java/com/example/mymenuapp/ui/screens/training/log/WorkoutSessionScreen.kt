package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.CalendarCheck
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Copy
import com.composables.icons.lucide.Dumbbell
import com.composables.icons.lucide.ListPlus
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Trash2
import com.example.mymenuapp.ui.components.EmptyStateCompact
import com.example.mymenuapp.ui.components.IronLogSecondaryButton
import com.example.mymenuapp.ui.components.LocalAppSnackbarHostState
import com.example.mymenuapp.ui.components.NumpadEchoHeight
import com.example.mymenuapp.ui.components.WindowLayoutMode
import com.example.mymenuapp.ui.components.numpadContentHeight
import com.example.mymenuapp.ui.components.rememberWindowLayoutMode
import com.example.mymenuapp.ui.theme.CardContainer
import com.example.mymenuapp.ui.theme.CardDefaultBorder
import com.example.mymenuapp.ui.theme.CardShape
import com.example.mymenuapp.ui.theme.EmptyStatePadding
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.motionEnabled
import com.example.mymenuapp.ui.theme.perform
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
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
    data class DeleteWorkout(val date: LocalDate) : EmptyWorkoutAction
}

/** Fade over numpad-kanten: smal så det aktive sæt på 640dp ikke fader ud under scrimmen (UX-03). */
private val NumpadEdgeFade = 16.dp
private val EMPTY_WORKOUT_DATE_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)

private data class SessionInputProjection(
    val hasActiveInput: Boolean,
    val hasWarning: Boolean,
    val activeExerciseId: Long?,
    val activeSetId: Long?
)

private fun ActiveInputTarget?.toSessionProjection(): SessionInputProjection = SessionInputProjection(
    hasActiveInput = this != null,
    hasWarning = this?.let(::weightEchoWarning) != null,
    activeExerciseId = this?.exerciseId,
    activeSetId = this?.setId
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WorkoutSessionScreen(
    pageState: WorkoutPageState,
    activeInputFlow: StateFlow<ActiveInputTarget?>,
    activeFocusTarget: FocusTarget?,
    isToday: Boolean,
    today: LocalDate,
    onCellTap: (Long, Long, AdjustType, String) -> Unit,
    onEmptyAction: (EmptyWorkoutAction) -> Unit,
    onLogSet: (Long, Boolean) -> Unit,
    onUpdateSet: (setId: Long, weight: Double, reps: Int, rpe: Float?) -> Unit,
    onSwap: (Long) -> Unit,
    onAddSet: (Long) -> Unit,
    onDeleteSet: (Long) -> Unit,
    onDeleteExercise: (Long) -> Unit,
    onSaveNotes: (Long, String?) -> Unit,
    onSavePinnedNotes: ((Long, String?) -> Unit)? = null,
    onSetExerciseRestSeconds: (Long, Int) -> Unit,
    exerciseRestSeconds: Map<Long, Int> = emptyMap(),
    onReorder: (List<ExerciseWithSets>) -> Unit,
    onAddExercise: () -> Unit,
    setsEditable: Boolean = false,
    expandedStates: SnapshotStateMap<String, Boolean>,
    onGoToToday: () -> Unit = {},
    onFetchHistoryNotes: (suspend (Long) -> List<Pair<String, String>>)? = null,
    onEditExercise: (Long) -> Unit = {},
    isCurrentPage: Boolean = true,
    plate25KgEnabled: Boolean = true,
    plate125KgEnabled: Boolean = true,
    checkedWarmupStepsByExercise: Map<Long, Set<Int>> = emptyMap(),
    onToggleWarmupStep: (Long, Int) -> Unit = { _, _ -> },
    onStartWarmupRest: (Int) -> Unit = {},
    onCopyPreviousSet: (Long, PreviousSetUi) -> Unit = { _, _ -> },
    onStartEditCompletedSession: () -> Unit = {},
    onFinishEditCompletedSession: () -> Unit = {},
    onOpenWorkoutSummary: (Long) -> Unit = {},
    onLockedRowTap: (() -> Unit)? = null,
    deleteModeStates: SnapshotStateMap<String, Boolean>? = null
) {
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = LocalAppSnackbarHostState.current
    val snackbarScope = rememberCoroutineScope()
    val exercises = remember(pageState.date) {
        mutableStateListOf<ExerciseWithSets>().also { it.addAll(pageState.exercises) }
    }
    // The drag effect outlives the page state it started with; reorder must still read fresh rows.
    val latestPageExercises by rememberUpdatedState(pageState.exercises)
    val currentOnReorder by rememberUpdatedState(onReorder)
    val inputProjection by remember(activeInputFlow) {
        activeInputFlow.map { it.toSessionProjection() }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = activeInputFlow.value.toSessionProjection())
    val isReadOnly = pageState.workout?.isCompleted == true

    // Første uafsluttede kort åbnes ved indgang; en manuel lukning bliver stående (R3:UX-004a).
    // STATE-11: pageren komponerer nabodatoer, mens den forrige dates nøgler stadig står i mappet;
    // seedet venter derfor på forælderens clear ved settle i stedet for at brænde sidens ene seed.
    val seededDate = remember { mutableStateOf<LocalDate?>(null) }
    val mapEmpty = remember(expandedStates) { derivedStateOf { expandedStates.isEmpty() } }
    LaunchedEffect(pageState.date, pageState.exercises, mapEmpty.value, isCurrentPage) {
        if (!isCurrentPage) return@LaunchedEffect
        if (seededDate.value == pageState.date || pageState.exercises.isEmpty()) return@LaunchedEffect
        if (pageState.exercises.any { expandedStates[it.clientId] == true }) {
            // Siden har allerede et åbent kort: den er seedet, også hvis kortet lukkes igen.
            seededDate.value = pageState.date
            return@LaunchedEffect
        }
        if (!mapEmpty.value) return@LaunchedEffect
        seededDate.value = pageState.date
        firstUnfinishedClientId(pageState.exercises)?.let { expandedStates[it] = true }
    }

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
                if (!isDragging) {
                    currentOnReorder(freshExerciseOrder(exercises.toList(), latestPageExercises))
                }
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

    val layoutMode = rememberWindowLayoutMode()
    // LX6/UX-03: reserver plads til valgt numpad-layout; landscape-dock lægger ikke i bunden.
    val numpadClearance = if (layoutMode == WindowLayoutMode.PortraitCompactHeight) 16.dp else 24.dp
    // LX25: the pad's echo strip adds exactly NumpadEchoHeight to the room the list reserves.
    // K3-04: the weight warning adds up to two lines above the keys, so it must be reserved too.
    val warningReserve = if (inputProjection.hasWarning && layoutMode != WindowLayoutMode.LandscapeSideDock) {
        with(LocalDensity.current) {
            MaterialTheme.typography.bodySmall.lineHeight.toDp() * 2
        } + 8.dp
    } else 0.dp
    val numpadReserve = if (layoutMode == WindowLayoutMode.LandscapeSideDock) {
        0.dp
    } else {
        numpadContentHeight(layoutMode) + NumpadEchoHeight + numpadClearance + warningReserve
    }
    val screenBackground = MaterialTheme.colorScheme.background

    val density = LocalDensity.current
    val focusScrollOffsetPx = remember(numpadReserve, density) {
        with(density) { -(numpadReserve + 40.dp).toPx().toInt() }
    }

    val exerciseLookup = remember(pageState.exercises) {
        pageState.exercises.associateBy { it.clientId }
    }

    LaunchedEffect(activeFocusTarget, isCurrentPage) {
        if (!isCurrentPage) return@LaunchedEffect
        val target = activeFocusTarget ?: return@LaunchedEffect
        // LX1: a seeded target marks its row but must not drag the screen to it — see the
        // `reveal` doc on FocusTarget. Only a target earned by logging a set opens a card.
        if (!target.reveal) return@LaunchedEffect
        if (inputProjection.hasActiveInput) return@LaunchedEffect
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

    LaunchedEffect(inputProjection.activeExerciseId, inputProjection.activeSetId, isCurrentPage) {
        if (!isCurrentPage) return@LaunchedEffect
        val activeExerciseId = inputProjection.activeExerciseId ?: return@LaunchedEffect
        val targetClientId = exercises.find { it.exercise.id == activeExerciseId }?.clientId
        if (targetClientId != null && expandedStates[targetClientId] != true) {
            expandedStates.keys.forEach { key ->
                if (key != targetClientId) expandedStates[key] = false
            }
            expandedStates[targetClientId] = true
        }
        val index = withTimeoutOrNull(300L) {
            snapshotFlow { exercises.indexOfFirst { it.exercise.id == activeExerciseId } }
                .first { it != -1 }
        }
        if (index != null) {
            lazyListState.animateScrollToItem(index)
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
                val motionOn = motionEnabled()
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = if (inputProjection.hasActiveInput) numpadReserve else 0.dp)
                        .drawWithCache {
                            val fade = NumpadEdgeFade.toPx()
                            // Listen slutter over pad'en; faden ligger ved dens egen bund (B3-09).
                            val padEdge = size.height
                            val scrimBrush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, screenBackground),
                                startY = padEdge - fade,
                                endY = padEdge
                            )
                            val scrimTopLeft = Offset(0f, padEdge - fade)
                            val scrimSize = Size(size.width, fade)
                            onDrawWithContent {
                                drawContent()
                                if (inputProjection.hasActiveInput && lazyListState.canScrollForward) {
                                    drawRect(
                                        brush = scrimBrush,
                                        topLeft = scrimTopLeft,
                                        size = scrimSize
                                    )
                                }
                            }
                        },
                    state = lazyListState,
                    contentPadding = PaddingValues(
                        top = 0.dp,
                        start = ScreenPadding,
                        end = ScreenPadding,
                        bottom = if (inputProjection.hasActiveInput) 32.dp else 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(
                        exercises,
                        key = { _, item -> item.clientId },
                        contentType = { _, item ->
                            if (expandedStates[item.clientId] == true) "exercise_expanded"
                            else "exercise_collapsed"
                        }
                    ) { exerciseIndex, item ->
                        val currentItem = exerciseLookup[item.clientId] ?: item
                        val clientId = currentItem.clientId
                        val exerciseId = currentItem.exercise.id
                        val isExpanded = expandedStates[clientId] ?: false

                        ReorderableItem(
                            reorderState,
                            key = item.clientId,
                            animateItemModifier = if (motionOn) Modifier.animateItem() else Modifier
                        ) { isDragging ->
                            LaunchedEffect(isDragging) {
                                if (isDragging) haptic.perform(TouchRole.GRAB)
                            }
                            ExerciseGridCard(
                                modifier = Modifier.semantics {
                                    val exerciseLabel = currentItem.template?.name ?: "exercise"
                                    val actions = listOfNotNull(
                                        if (exerciseIndex > 0) {
                                            CustomAccessibilityAction("Move $exerciseLabel up") {
                                                exercises.add(exerciseIndex - 1, exercises.removeAt(exerciseIndex))
                                                currentOnReorder(freshExerciseOrder(exercises.toList(), latestPageExercises))
                                                true
                                            }
                                        } else null,
                                        if (exerciseIndex < exercises.lastIndex) {
                                            CustomAccessibilityAction("Move $exerciseLabel down") {
                                                exercises.add(exerciseIndex + 1, exercises.removeAt(exerciseIndex))
                                                currentOnReorder(freshExerciseOrder(exercises.toList(), latestPageExercises))
                                                true
                                            }
                                        } else null
                                    )
                                    if (actions.isNotEmpty()) {
                                        customActions = actions
                                    }
                                },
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
                                onLogSet = onLogSet,
                                onUpdateSet = onUpdateSet,
                                onSwap = { onSwap(exerciseId) },
                                onAddSet = { onAddSet(exerciseId) },
                                onDeleteSet = onDeleteSet,
                                onDeleteExercise = {
                                    expandedStates.remove(clientId)
                                    onDeleteExercise(exerciseId)
                                },
                                onSaveNotes = { notes -> onSaveNotes(exerciseId, notes) },
                                onSavePinnedNotes = onSavePinnedNotes?.let { cb ->
                                    { notes -> cb(currentItem.exercise.exerciseId, notes) }
                                },
                                onSetRestSeconds = { seconds ->
                                    onSetExerciseRestSeconds(currentItem.exercise.exerciseId, seconds)
                                },
                                currentRestSeconds = exerciseRestSeconds[currentItem.exercise.exerciseId],
                                today = today,
                                dragHandleModifier = if (isReadOnly) null else Modifier.longPressDraggableHandle(),
                                isDragging = isDragging,
                                isReadOnly = isReadOnly,
                                setsEditable = setsEditable,
                                onFetchHistoryNotes = { exId -> onFetchHistoryNotes?.invoke(exId) ?: emptyList() },
                                onEditExercise = { onEditExercise(currentItem.exercise.exerciseId) },
                                plate25KgEnabled = plate25KgEnabled,
                                plate125KgEnabled = plate125KgEnabled,
                                checkedWarmupSteps = checkedWarmupStepsByExercise[exerciseId].orEmpty(),
                                onToggleWarmupStep = { step -> onToggleWarmupStep(exerciseId, step) },
                                onStartWarmupRest = onStartWarmupRest,
                                onCopyPreviousSet = onCopyPreviousSet,
                                onLockedRowTap = onLockedRowTap ?: {
                                    val host = snackbarHostState
                                    if (host != null) {
                                        snackbarScope.launch {
                                            val result = host.showReplacing(
                                                message = "Workout completed — unlock to edit",
                                                actionLabel = "Edit"
                                            )
                                            if (result == SnackbarResult.ActionPerformed) {
                                                onStartEditCompletedSession()
                                            }
                                        }
                                    }
                                },
                                externalDeleteMode = deleteModeStates?.let { it[clientId] == true },
                                onExternalDeleteModeChange = deleteModeStates?.let { map ->
                                    { next ->
                                        if (next) map[clientId] = true else map.remove(clientId)
                                    }
                                }
                            )
                        }
                    }
                    if (isReadOnly) {
                        item(key = "completed_workout_banner", contentType = "completed_banner") {
                            CompletedWorkoutCard(
                                setsCount = pageState.exercises.sumOf { ex -> ex.sets.count { it.isCompleted } },
                                setsEditable = setsEditable,
                                onEdit = onStartEditCompletedSession,
                                onDoneEditing = onFinishEditCompletedSession,
                                onViewSummary = {
                                    pageState.workout?.id?.let(onOpenWorkoutSummary)
                                }
                            )
                        }
                    }
                    if (pageState.workout == null || !pageState.workout.isCompleted) {
                        item(key = "add_exercise_button", contentType = "action_button") {
                            // #138: centreret som "Jump to today" nedenfor.
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                EmptyDayTextAction(
                                    text = "Add exercise",
                                    icon = Lucide.Plus,
                                    onClick = onAddExercise
                                )
                            }
                        }
                    }
                    if (!isToday) {
                        item(key = "jump_to_today_button", contentType = "action_button") {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                // UX-031: samme tekstknap med ikon som tom-tilstanden.
                                EmptyDayTextAction(
                                    text = "Jump to today",
                                    icon = Lucide.CalendarCheck,
                                    onClick = onGoToToday
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletedWorkoutCard(
    setsCount: Int,
    setsEditable: Boolean,
    onEdit: () -> Unit,
    onDoneEditing: () -> Unit,
    onViewSummary: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        shape = CardShape,
        border = CardDefaultBorder,
        color = CardContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Lucide.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (setsEditable) "Editing completed workout" else "Workout completed",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (setsCount == 1) "1 logged set" else "$setsCount logged sets",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (setsEditable) {
                    IronLogSecondaryButton(
                        text = "Done editing",
                        onClick = onDoneEditing
                    )
                } else {
                    IronLogSecondaryButton(
                        text = "Edit",
                        onClick = onEdit
                    )
                }
                IronLogSecondaryButton(
                    text = "View summary",
                    onClick = onViewSummary
                )
            }
        }
    }
}

@Composable
private fun EmptyWorkoutContent(
    date: LocalDate,
    isToday: Boolean,
    onAction: (EmptyWorkoutAction) -> Unit,
    onGoToToday: () -> Unit
) {
    // DS-009: samme tom-tilstandssystem som en tom dag; indholdet er top-forankret.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = EmptyStatePadding),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        EmptyStateCompact(
            title = "Workout is empty",
            subtitle = date.format(EMPTY_WORKOUT_DATE_FORMAT),
            icon = Lucide.Dumbbell,
            actionLabel = "Add exercise",
            onAction = { onAction(EmptyWorkoutAction.BuildScratch(date)) },
            modifier = Modifier.fillMaxWidth()
        )
        EmptyDayTextAction(
            text = "Copy from history",
            icon = Lucide.Copy,
            onClick = { onAction(EmptyWorkoutAction.CopyHistory(date)) }
        )
        EmptyDayTextAction(
            text = "Import template",
            icon = Lucide.ListPlus,
            onClick = { onAction(EmptyWorkoutAction.ImportTemplate(date)) }
        )
        if (!isToday) {
            EmptyDayTextAction(
                text = "Jump to today",
                icon = Lucide.CalendarCheck,
                onClick = onGoToToday
            )
        }
        HorizontalDivider(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenPadding, vertical = 8.dp),
            color = MaterialTheme.colorScheme.outlineVariant
        )
        EmptyDayTextAction(
            text = "Delete workout",
            icon = Lucide.Trash2,
            contentColor = MaterialTheme.colorScheme.error,
            onClick = { onAction(EmptyWorkoutAction.DeleteWorkout(date)) }
        )
    }
}
