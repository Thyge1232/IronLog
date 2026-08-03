package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.ui.components.CustomNumpad
import com.example.mymenuapp.ui.components.NumpadConfig
import com.example.mymenuapp.ui.components.formatWeight
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class,
    ExperimentalAnimationApi::class
)
@Composable
fun WorkoutCalendarScreen(
    initialDate: LocalDate,
    viewModel: WorkoutSessionViewModel,
    modifier: Modifier = Modifier,
    onNavigateToSwap: ((Long, LocalDate) -> Unit)? = null
) {
    val pageCache by viewModel.pageCacheFlow.collectAsStateWithLifecycle()
    val uiMeta by viewModel.uiMetaFlow.collectAsStateWithLifecycle()
    val completedDayTypes by viewModel.completedDayTypesFlow.collectAsStateWithLifecycle()
    val recentSessions by viewModel.recentSessionsFlow.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    var showSwipeHint by remember { mutableStateOf(true) }   // #3: deles på tværs af alle page-instanser
    val activeFocusTarget by viewModel.activeFocusTarget.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()
    val today by viewModel.reactiveToday.collectAsStateWithLifecycle()

    val hiddenMuscleGroups by viewModel.hiddenMuscleGroups.collectAsStateWithLifecycle()
    val timerState by viewModel.timerManager.timerState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.timerManager.onTimerFinished.collect {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    LaunchedEffect(timerState.secondsRemaining, timerState.isRunning) {
        if (timerState.isRunning && timerState.secondsRemaining == 10) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    // TIMER = A: two independent signals. screenMounted = this screen (the only place
    // the bar renders) is composed; activityVisible = activity not locked/minimized.
    // Bar visible ⟺ both true → notification hides its number only then. Fixes the
    // duplicate without regressing locked-screen countdown or the Analytics tab.
    DisposableEffect(lifecycleOwner) {
        viewModel.timerManager.setScreenMounted(true)
        viewModel.timerManager.setActivityVisible(
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        )
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.refreshToday()
                Lifecycle.Event.ON_START -> viewModel.timerManager.setActivityVisible(true)
                Lifecycle.Event.ON_STOP -> viewModel.timerManager.setActivityVisible(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.timerManager.setScreenMounted(false)
        }
    }


    val anchorDate = remember { today }
    val initialPage = remember(initialDate) {
        val daysDiff = ChronoUnit.DAYS.between(anchorDate, initialDate).toInt()
        (PAGER_CENTER + daysDiff).coerceIn(0, PAGER_PAGE_COUNT - 1)
    }
    val pagerState = rememberPagerState(initialPage = initialPage) { PAGER_PAGE_COUNT }
    val pageToDate = remember(anchorDate) {
        { page: Int -> anchorDate.plusDays((page - PAGER_CENTER).toLong()) }
    }

    val currentPageDateState = rememberUpdatedState(uiMeta.currentPageDate)

    LaunchedEffect(uiMeta.showUndoSnackbar) {
        if (uiMeta.showUndoSnackbar) {
            val result = snackbarHostState.showSnackbar(
                message = "Exercise deleted",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            when (result) {
                SnackbarResult.ActionPerformed -> viewModel.undoDeleteExercise()
                SnackbarResult.Dismissed -> viewModel.dismissUndoSnackbar()
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.notesSaved.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    LaunchedEffect(Unit) {
        viewModel.setDeletedEvent.collect {
            val result = snackbarHostState.showSnackbar(
                message = "Set deleted",
                actionLabel = "UNDO",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.undoSetDelete()
        }
    }

    val expandedStates = remember { mutableStateMapOf<String, Boolean>() }
    val anyExpandedOnSettled by remember {
        derivedStateOf {
            val settledDate = pageToDate(pagerState.settledPage)
            val exercises = pageCache[settledDate]?.exercises ?: emptyList()
            exercises.any { expandedStates[it.clientId] == true }
        }
    }
    LaunchedEffect(anyExpandedOnSettled) {
        viewModel.setBottomNavVisible(!anyExpandedOnSettled)
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.distinctUntilChanged().collect { page ->
            val current = pageToDate(page)
            expandedStates.clear()
            viewModel.clearActiveInput()
            viewModel.setCurrentPageDate(current)
            val visibleDates = setOf(pageToDate(page - 1), current, pageToDate(page + 1))
            viewModel.preloadDates(visibleDates)
        }
    }


    LaunchedEffect(Unit) {
        viewModel.scrollToToday.collect {
            val target = PAGER_CENTER + ChronoUnit.DAYS.between(anchorDate, today).toInt()
            scope.launch { pagerState.animateScrollToPage(target) }
        }
    }

    var showCopyDatePicker by rememberSaveable { mutableStateOf(false) }
    var copyTargetDate by remember { mutableStateOf<LocalDate?>(null) }
    var showTemplatePicker by rememberSaveable { mutableStateOf(false) }
    var templateTargetDate by remember { mutableStateOf<LocalDate?>(null) }
    var showExercisePicker by rememberSaveable { mutableStateOf(false) }
    var exercisePickerTargetDate by remember { mutableStateOf<LocalDate?>(null) }
    var swappingPlannedExerciseId by remember { mutableStateOf<Long?>(null) }

    if (showExercisePicker) {
        QuickExercisePickerSheet(
            exercises = uiMeta.exercisePickerResults,
            selectedIds = uiMeta.exercisePickerSelected,
            searchQuery = uiMeta.exercisePickerQuery,
            isSwapMode = swappingPlannedExerciseId != null,
            onSearchChange = { viewModel.filterExercisePicker(it) },
            onToggle = { id ->
                if (swappingPlannedExerciseId != null) {
                    viewModel.selectSingleExercisePicker(id)
                } else {
                    viewModel.toggleExercisePicker(id)
                }
            },
            onConfirm = {
                val targetDate = exercisePickerTargetDate ?: currentPageDateState.value
                val swapId = swappingPlannedExerciseId
                val selectedId = uiMeta.exercisePickerSelected.firstOrNull()

                if (swapId != null && selectedId != null) {
                    viewModel.confirmSwapFromLibrary(
                        plannedExerciseId = swapId,
                        newTemplateId = selectedId,
                        date = targetDate
                    )
                } else {
                    exercisePickerTargetDate?.let { viewModel.buildSessionFromScratch(it) }
                }
                viewModel.clearExercisePickerSelection()
                swappingPlannedExerciseId = null
                showExercisePicker = false
            },
            // Efter: app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarScreen.kt (Omkring linje 185–225)
            onDismiss = {
                viewModel.clearExercisePickerSelection()
                swappingPlannedExerciseId = null
                showExercisePicker = false
            }
        )
    }
    if (showTemplatePicker) {
        TemplatePickerBottomSheet(
            programsWithDays = uiMeta.availableTemplatesByProgram,
            onDismiss = { showTemplatePicker = false },
            targetDate = templateTargetDate,
            onSelect = { day ->
                viewModel.requestCreateWorkoutFromTemplate(
                    templateDayId = day.id,
                    date = currentPageDateState.value
                )
                showTemplatePicker = false
            }
        )
    }
    if (showCopyDatePicker) {
        LaunchedEffect(Unit) { viewModel.loadRecentCompletedSessions() }
        CopyHistoryBottomSheet(
            sessions = recentSessions,
            targetDate = copyTargetDate,
            onSelect = { sourceDate ->
                copyTargetDate?.let { target ->
                    viewModel.copyWorkoutFromDate(
                        sourceDate,
                        target
                    )
                }
                showCopyDatePicker = false
                copyTargetDate = null
                viewModel.clearRecentCompletedSessions()
            },
            onDismiss = {
                showCopyDatePicker = false
                copyTargetDate = null
                viewModel.clearRecentCompletedSessions()
            }
        )
    }
    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val picked = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
                            .toLocalDate();
                        val target = PAGER_CENTER + ChronoUnit.DAYS.between(anchorDate, picked)
                            .toInt(); scope.launch { pagerState.scrollToPage(target) }
                    }; showDatePicker = false
                }) { Text("Choose") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = datePickerState) }
    }
    if (uiMeta.showTargetEditor) {
        MuscleTargetEditorSheet(
            currentBaselines = uiMeta.muscleGroupTargetBaselines,
            effectiveTargets = uiMeta.muscleGroupTargets,
            hiddenMuscles = hiddenMuscleGroups,
            activeBlock = uiMeta.activeProgramPeriodization?.blockType,
            onDismiss = { viewModel.closeTargetEditor() },
            onSaveTargets = { targets -> viewModel.saveMuscleGroupTargets(targets) },
            onToggleVisibility = { muscle -> viewModel.toggleMuscleVisibility(muscle) }
        )
    }
    if (uiMeta.showTemplateOverwriteDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.cancelOverwriteWorkout() },
            title = { Text("Workout already exists") },
            text = { Text("There is already a workout on this date. Replacing it will delete all logged sets. Continue?") },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmOverwriteWorkout() }) {
                    Text(
                        "Replace",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        )
    }
    if (uiMeta.showCopyOverwriteDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.cancelCopyOverwrite() },
            title = { Text("Workout already exists") },
            text = {
                val label = uiMeta.pendingCopyTargetDate?.format(
                    DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)
                ) ?: "this date"
                Text("There is already a workout on $label. Replacing it will delete all logged sets. Continue?")
            },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmCopyOverwrite() }) {
                    Text("Replace", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { viewModel.cancelCopyOverwrite() }) { Text("Keep existing") } }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (uiMeta.isSessionFinished && uiMeta.sessionSummary != null) {
            val sessionDate = pageToDate(pagerState.currentPage)
            val sessionIsToday = sessionDate == today
            PostSessionFlashScreen(
                summary = uiMeta.sessionSummary!!,
                isToday = sessionIsToday,
                activePeriodization = uiMeta.activeProgramPeriodization,
                weekSessionsDone = uiMeta.weekSessionsDone,
                weekSessionsTotal = uiMeta.weekSessionsTotal,
                onAdvanceWeek = { viewModel.advanceToNextWeek() },
                onExport = { viewModel.exportSessionData() },
                onDone = { viewModel.dismissSessionSummary() })
        } else {
            val incompleteSets = remember(pageCache, currentPageDateState.value) {
                pageCache[currentPageDateState.value]
                    ?.exercises
                    ?.flatMap { it.sets }
                    ?.count { !it.isCompleted && !it.isAutoGenerated }
                    ?: 0
            }
            if (uiMeta.showSurvey) {
                PostWorkoutSurveyDialog(
                    programName = uiMeta.activeProgramPeriodization?.programName,
                    incompleteSets = incompleteSets,
                    onDismiss = { viewModel.closeSurvey() },
                    onSubmit = { sleep, stress, rpe ->
                        viewModel.finishWorkout(
                            date = currentPageDateState.value,
                            sleep = sleep,
                            stress = stress,
                            fatigueRating = rpe
                        )
                    }
                )
            }
            Column(modifier = Modifier.fillMaxSize()) {
                // #10 (audit): muscle-strip foldes i State A (se U20-note ovenfor).
                AnimatedVisibility(
                    visible = !anyExpandedOnSettled,
                    enter = expandVertically() + fadeIn(animationSpec = tween(150)),
                    exit = shrinkVertically() + fadeOut(animationSpec = tween(150))
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth(),
                        shadowElevation = 1.dp
                    ) {
                        WeeklyVolumeBar(viewModel = viewModel)
                    }
                }
                AnimatedVisibility(
                    visible = !anyExpandedOnSettled,
                    enter = expandVertically() + fadeIn(animationSpec = tween(150)),
                    exit = shrinkVertically() + fadeOut(animationSpec = tween(150))
                ) {
                    DateStrip(
                        today = today,
                        selectedDate = pageToDate(pagerState.currentPage),
                        completedDayTypes = completedDayTypes,
                        onDateSelected = { selectedDate ->
                            val targetPage =
                                PAGER_CENTER + ChronoUnit.DAYS.between(anchorDate, selectedDate)
                                    .toInt(); scope.launch {
                            pagerState.animateScrollToPage(
                                targetPage
                            )
                        }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f),
                    beyondViewportPageCount = 2
                ) { page ->
                    val pageDate = pageToDate(page)
                    val ps by remember(pageDate) {
                        derivedStateOf {
                            pageCache[pageDate] ?: WorkoutPageState.loading(pageDate)
                        }
                    }
                    val pageIsToday = pageDate == today
                    val pageIsFuture = pageDate.isAfter(today)
                    val displayMode =
                        remember(ps.isLoading, ps.workout, ps.exercises.isEmpty(), pageIsFuture) {
                            when {
                                ps.isLoading && ps.exercises.isEmpty() -> "LOADING"
                                ps.workout == null && !pageIsFuture -> "PAST_EMPTY"
                                ps.workout == null && pageIsFuture -> "FUTURE_EMPTY"
                                else -> "ACTIVE"
                            }
                        }
                    val onDeleteExercise = remember(viewModel, pageDate) {
                        { id: Long ->
                            viewModel.deleteExercise(
                                id,
                                pageDate
                            )
                        }
                    }
                    val onAddSet = remember(viewModel, pageDate) {
                        { id: Long ->
                            viewModel.addSet(
                                id,
                                pageDate
                            )
                        }
                    }
                    val onLogSet = remember(
                        viewModel,
                        pageDate,
                        haptic,
                        scope,
                        snackbarHostState
                    ) {
                        { setId: Long, isCompleted: Boolean ->
                            viewModel.toggleSetCompleted(setId, isCompleted, pageDate)
                            if (isCompleted) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                // #9 (audit): visible undo after log. The host shows one
                                // snackbar at a time (new replaces old), so 15-20 logs
                                // never stack. Undo = toggle back, no penalty.
                                scope.launch {
                                    val result = snackbarHostState.showSnackbar(
                                        message = "Set logged",
                                        actionLabel = "UNDO",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        viewModel.toggleSetCompleted(setId, false, pageDate)
                                    }
                                }
                            }
                        }
                    }
                    val onUpdateSet = remember(
                        viewModel,
                        pageDate
                    ) {
                        { setId: Long, w: Double, r: Int, rpe: Float? ->
                            viewModel.updateSetAtomically(
                                setId,
                                w,
                                r,
                                rpe,
                                pageDate
                            )
                        }
                    }

                    val onDeleteSet = remember(viewModel, pageDate)
                    { { setId: Long -> viewModel.deleteSetWithUndo(setId, pageDate) } }
                    val onReorder = remember(
                        viewModel,
                        pageDate
                    ) {
                        { list: List<ExerciseWithSets> ->
                            viewModel.reorderExercises(
                                list,
                                pageDate
                            )
                        }
                    }
                    val onSaveNotes = remember(
                        viewModel,
                        pageDate
                    ) {
                        { exId: Long, notes: String? ->
                            viewModel.updateExerciseNotes(
                                exId,
                                notes,
                                pageDate
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = displayMode,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "pageContent"
                    ) { mode ->
                        when (mode) {
                            "LOADING" -> Box(
                                Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) { CircularProgressIndicator() }

                            "PAST_EMPTY" -> NoWorkoutContent(
                                date = pageDate,
                                isToday = pageIsToday,
                                programName = uiMeta.activeProgramPeriodization?.programName,
                                onStart = {
                                    val templateId = uiMeta.nextDayTemplateId
                                    if (templateId != null) {
                                        viewModel.requestCreateWorkoutFromTemplate(
                                            templateId,
                                            pageDate
                                        )
                                    } else {
                                        exercisePickerTargetDate = pageDate
                                        viewModel.loadExercisesForPicker()
                                        showExercisePicker = true
                                    }
                                },
                                onImportFromProgram = {
                                    templateTargetDate = pageDate
                                    viewModel.loadAllTemplateDays()
                                    showTemplatePicker = true
                                },
                                onCopyFromHistory = {
                                    copyTargetDate = pageDate
                                    showCopyDatePicker = true
                                },
                                onGoToToday = { viewModel.requestScrollToToday() }

                            )

                            "FUTURE_EMPTY" -> NoWorkoutContent(
                                date = pageDate,
                                isToday = pageIsToday,
                                programName = uiMeta.activeProgramPeriodization?.programName,
                                onStart = {
                                    exercisePickerTargetDate = pageDate
                                    viewModel.loadExercisesForPicker()
                                    showExercisePicker = true
                                },
                                onImportFromProgram = {
                                    templateTargetDate = pageDate
                                    viewModel.loadAllTemplateDays()
                                    showTemplatePicker = true
                                },
                                onCopyFromHistory = {
                                    copyTargetDate = pageDate
                                    showCopyDatePicker = true
                                },
                                onGoToToday = { viewModel.requestScrollToToday() }
                            )

                            "ACTIVE" -> WorkoutSessionScreen(
                                pageState = ps,
                                isToday = pageIsToday,
                                activeFocusTarget = activeFocusTarget,
                                activeInputFlow = viewModel.activeInput,
                                onCellTap = { exId, setId, type, valStr ->
                                    viewModel.setActiveInput(
                                        exId,
                                        setId,
                                        type,
                                        valStr
                                    )
                                },
                                barbellWeight = uiMeta.barbellWeight,
                                restTimerDuration = uiMeta.restTimerDuration,
                                onEmptyAction = { action ->
                                    when (action) {
                                        is EmptyWorkoutAction.ImportTemplate -> {
                                            templateTargetDate =
                                                action.date; viewModel.loadAllTemplateDays(); showTemplatePicker =
                                                true
                                        }

                                        is EmptyWorkoutAction.CopyHistory -> {
                                            copyTargetDate = action.date; showCopyDatePicker = true
                                        }

                                        is EmptyWorkoutAction.BuildScratch -> {
                                            exercisePickerTargetDate =
                                                action.date; viewModel.loadExercisesForPicker(); showExercisePicker =
                                                true
                                        }
                                    }
                                },
                                onLogSet = onLogSet,
                                onUpdateSet = onUpdateSet,
                                onSwap = { plannedExId ->
                                    swappingPlannedExerciseId = plannedExId
                                    exercisePickerTargetDate = pageDate
                                    viewModel.clearExercisePickerSelection()
                                    viewModel.loadExercisesForPicker()
                                    showExercisePicker = true
                                },
                                onChangeBarbell = { viewModel.setBarbellWeight(it) },
                                onAddSet = onAddSet,
                                onDeleteSet = onDeleteSet,
                                onDeleteExercise = onDeleteExercise,
                                onSaveNotes = onSaveNotes,
                                onReorder = onReorder,
                                onAddExercise = {
                                    exercisePickerTargetDate =
                                        pageDate; viewModel.loadExercisesForPicker(); showExercisePicker =
                                    true
                                },
                                setsEditable = uiMeta.isEditingCompletedSession && pageDate == uiMeta.currentPageDate,
                                showSwipeHint = showSwipeHint,
                                onDismissSwipeHint = { showSwipeHint = false },
                                expandedStates = expandedStates,
                                onGoToToday = { viewModel.requestScrollToToday() },
                                onFetchHistoryNotes = { exId -> viewModel.getPreviousNotesForExercise(exId, pageDate) }
                            )

                        }
                    }
                }
            }
        }
        NumpadOverlay(
            viewModel = viewModel,
            currentPageDateState = currentPageDateState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(10f)
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}


@Composable
private fun CompactTimerButton(
    label: String,
    onClick: () -> Unit,
    secondary: Boolean = false
) {
    // #6 (audit): Skip = FilledTonal, ikke mørkeste element. I DENNE theme er
    // secondaryContainer GraphiteLight (#4B5563) = netop det mørke element der
    // vandt squint-testen; tonal-rollen bæres derfor af tertiaryContainer
    // (#E5E7EB lys / #374151 mørk) — navngiven theme-undtagelse, ikke ny hue.
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (secondary) MaterialTheme.colorScheme.tertiaryContainer
        else MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.height(48.dp).widthIn(min = 48.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (secondary) MaterialTheme.colorScheme.onTertiaryContainer
                else MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
private fun NumpadOverlay(
    viewModel: WorkoutSessionViewModel,
    currentPageDateState: State<LocalDate>,
    modifier: Modifier = Modifier
) {
    val activeInput by viewModel.activeInput.collectAsStateWithLifecycle()
    AnimatedVisibility(
        visible = activeInput != null,
        modifier = modifier,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it })
    ) {
        activeInput?.let { input ->
            val contextStep = when (input.type) {
                AdjustType.WEIGHT -> formatWeight(input.weightIncrement)
                AdjustType.REPS -> "1"
                AdjustType.RPE -> "0.5"
            }
            val onNextClick = remember(viewModel, currentPageDateState) {
                {
                    viewModel.onNumpadNext(currentPageDateState.value)
                }
            }
            val onDoneClick = remember(viewModel, currentPageDateState) {
                {
                    viewModel.commitActiveInput(currentPageDateState.value)
                }
            }
            CustomNumpad(
                config = NumpadConfig(
                    decimalSeparatorEnabled = input.type != AdjustType.REPS,
                    contextStepAdd = "+$contextStep",
                    contextStepSub = "-$contextStep",
                    showNextButton = true,
                    showDoneButton = true,
                    primaryColor = MaterialTheme.colorScheme.primary,
                    onKeyPress = viewModel::onNumpadKey,
                    onBackspace = viewModel::onNumpadBackspace,
                    onContextAdd = viewModel::onContextAdd,
                    onContextSub = viewModel::onContextSub,
                    onNext = onNextClick,
                    onDone = onDoneClick
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}