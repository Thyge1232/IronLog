package com.example.mymenuapp.ui.screens.training.log

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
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
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.ui.components.LoadingArea
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.components.CustomNumpad
import com.example.mymenuapp.ui.components.NumpadConfig
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.screens.analytics.ExportEvent
import com.example.mymenuapp.ui.screens.training.volume.MuscleTargetEditorSheet
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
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
    onNavigateToSwap: ((Long, LocalDate) -> Unit)? = null,
    /** PR-06: the post-session footer's BACK UP action. Defaulted so previews and the two
     *  existing call sites that do not route anywhere keep compiling. */
    onNavigateToBackup: () -> Unit = {}
) {
    val pageCache by viewModel.pageCacheFlow.collectAsStateWithLifecycle()
    val uiMeta by viewModel.uiMetaFlow.collectAsStateWithLifecycle()
    val completedDayTypes by viewModel.completedDayTypesFlow.collectAsStateWithLifecycle()
    val recentSessions by viewModel.recentSessionsFlow.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()


    val haptic = LocalHapticFeedback.current
    val activeFocusTarget by viewModel.activeFocusTarget.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    val today by viewModel.reactiveToday.collectAsStateWithLifecycle()

    val hiddenMuscleGroups by viewModel.hiddenMuscleGroups.collectAsStateWithLifecycle()
    val timerState by viewModel.timerManager.timerState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.timerManager.onTimerFinished.collect {
            haptic.perform(TouchRole.ALERT)
        }
    }
    LaunchedEffect(timerState.secondsRemaining, timerState.isRunning) {
        if (timerState.isRunning && timerState.secondsRemaining == 10) {
            haptic.perform(TouchRole.TICK)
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

    // uiMeta.errorMessage was written by six failure paths in the ViewModel and read by nothing,
    // so a failed save, copy or swap simply did not appear. Long duration for the same reason
    // dbSyncError uses it: these say work was NOT done, and must outlast a glance.
    LaunchedEffect(uiMeta.errorMessage) {
        uiMeta.errorMessage?.let {
            snackbarHostState.showSnackbar(message = it, duration = SnackbarDuration.Long)
            viewModel.clearError()
        }
    }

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

    // dbSyncError has been emitted since the write queue was built and collected by nobody. The
    // queue carries set toggles — the most frequent write in the app — and on failure it rolls the
    // page cache back, so a set the lifter had ticked silently un-ticked itself. Long duration:
    // this says work was NOT saved, and it must outlast a glance.
    LaunchedEffect(Unit) {
        viewModel.dbSyncError.collect { msg ->
            snackbarHostState.showSnackbar(message = msg, duration = SnackbarDuration.Long)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.setDeletedEvent.collect { payload ->
            val result = snackbarHostState.showSnackbar(
                message = "Set deleted",
                // P18: "Undo", not "UNDO" — the exercise-deleted snackbar 28 lines up says it
                // this way, as does every other action label in the app.
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.undoSetDelete(payload)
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

    // LX2: neither the numpad nor an expanded card had a back-out. Both hide the bottom
    // navigation, so they present as modal, and BACK left the app instead — verified on the
    // phone: numpad open, BACK, launcher.
    //
    // Mapped as a boolean rather than collecting activeInput itself: activeInput changes on
    // every keypress, and this sits at screen level.
    val numpadOpen by remember(viewModel) {
        viewModel.activeInput.map { it != null }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    BackHandler(enabled = numpadOpen || anyExpandedOnSettled) {
        // Innermost first. Commits any pending numpad edit to prevent data loss on back gestures.
        if (numpadOpen) viewModel.commitActiveInput(currentPageDateState.value) else expandedStates.clear()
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
        JumpToDateDialog(
            // Read here rather than seeded through the DateStrip's callback: the dialog is only
            // composed while open, so it can simply ask which page is showing.
            initialDate = pageToDate(pagerState.currentPage),
            onDismiss = { showDatePicker = false },
            onPick = { picked ->
                showDatePicker = false
                val target =
                    PAGER_CENTER + ChronoUnit.DAYS.between(anchorDate, picked).toInt()
                scope.launch { pagerState.scrollToPage(target) }
            }
        )
    }
    if (uiMeta.showTargetEditor) {
        MuscleTargetEditorSheet(
            currentBaselines = uiMeta.muscleGroupTargetBaselines,
            hiddenMuscles = hiddenMuscleGroups,
            activeBlock = uiMeta.activeProgramPeriodization?.blockType,
            volumeMultiplier = uiMeta.activeProgramPeriodization?.weekConfig?.volumeMultiplier,
            onDismiss = { viewModel.closeTargetEditor() },
            onSaveTargets = { targets -> viewModel.saveMuscleGroupTargets(targets) },
            onToggleVisibility = { muscle -> viewModel.toggleMuscleVisibility(muscle) }
        )
    }
    if (uiMeta.showTemplateOverwriteDialog) {
        // This one had no dismissButton at all: a destructive Replace whose only way out was
        // tapping the scrim. The shared component always renders one.
        IronLogConfirmDialog(
            title = "Replace workout?",
            body = "Replacing will delete all logged sets for this day.",
            confirmLabel = "REPLACE",
            onConfirm = { viewModel.confirmOverwriteWorkout() },
            onDismiss = { viewModel.cancelOverwriteWorkout() },
            dismissLabel = "KEEP"
        )
    }
    if (uiMeta.showCopyOverwriteDialog) {
        val copyLabel = uiMeta.pendingCopyTargetDate?.format(
            DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)
        ) ?: "this date"
        IronLogConfirmDialog(
            title = "Replace workout?",
            body = "Replacing will delete all logged sets on $copyLabel.",
            confirmLabel = "REPLACE",
            onConfirm = { viewModel.confirmCopyOverwrite() },
            onDismiss = { viewModel.cancelCopyOverwrite() },
            dismissLabel = "KEEP"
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
                lastBackupAt = uiMeta.lastBackupAt,
                onAdvanceWeek = { viewModel.advanceToNextWeek() },
                onExport = { viewModel.exportSessionData() },
                onNavigateToBackup = onNavigateToBackup,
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
                    onSubmit = { sleep, stress, rpe, bodyweight ->
                        viewModel.finishWorkout(
                            date = currentPageDateState.value,
                            sleep = sleep,
                            stress = stress,
                            fatigueRating = rpe,
                            bodyweightKg = bodyweight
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
                        RotationVolumeBar(viewModel = viewModel)
                    }
                }
                WorkoutCalendarContent(
                    today = today,
                    pagerState = pagerState,
                    pageToDate = pageToDate,
                    completedDayTypes = completedDayTypes,
                    pageCache = pageCache,
                    programName = uiMeta.activeProgramPeriodization?.programName,
                    nextDayTemplateId = uiMeta.nextDayTemplateId,
                    activeInputFlow = viewModel.activeInput,
                    activeFocusTarget = activeFocusTarget,
                    expandedStates = expandedStates,
                    stripsVisible = !anyExpandedOnSettled,
                    isEditingCompletedSession = uiMeta.isEditingCompletedSession,
                    uiCurrentPageDate = uiMeta.currentPageDate,
                    onDateSelected = { selectedDate ->
                        val targetPage =
                            PAGER_CENTER + ChronoUnit.DAYS.between(anchorDate, selectedDate).toInt()
                        scope.launch { pagerState.animateScrollToPage(targetPage) }
                    },
                    onSelectedDateTapped = { showDatePicker = true },
                    onCreateFromTemplate = { templateId, pageDate ->
                        viewModel.requestCreateWorkoutFromTemplate(templateId, pageDate)
                    },
                    onBuildScratch = { pageDate ->
                        exercisePickerTargetDate = pageDate
                        viewModel.loadExercisesForPicker()
                        showExercisePicker = true
                    },
                    onImportFromProgram = { pageDate ->
                        templateTargetDate = pageDate
                        viewModel.loadAllTemplateDays()
                        showTemplatePicker = true
                    },
                    onCopyFromHistory = { pageDate ->
                        copyTargetDate = pageDate
                        showCopyDatePicker = true
                    },
                    onGoToToday = { viewModel.requestScrollToToday() },
                    onCellTap = { exId, setId, type, valStr ->
                        viewModel.setActiveInput(exId, setId, type, valStr)
                    },
                    onEmptyAction = { action ->
                        when (action) {
                            is EmptyWorkoutAction.ImportTemplate -> {
                                templateTargetDate = action.date
                                viewModel.loadAllTemplateDays()
                                showTemplatePicker = true
                            }

                            is EmptyWorkoutAction.CopyHistory -> {
                                copyTargetDate = action.date
                                showCopyDatePicker = true
                            }

                            is EmptyWorkoutAction.BuildScratch -> {
                                exercisePickerTargetDate = action.date
                                viewModel.loadExercisesForPicker()
                                showExercisePicker = true
                            }
                        }
                    },
                    onLogSet = { setId, isCompleted, date ->
                        viewModel.toggleSetCompleted(setId, isCompleted, date)
                    },
                    onUpdateSet = { setId, w, r, rpe, date ->
                        viewModel.updateSetAtomically(setId, w, r, rpe, date)
                    },
                    onSwap = { plannedExId, pageDate ->
                        swappingPlannedExerciseId = plannedExId
                        exercisePickerTargetDate = pageDate
                        viewModel.clearExercisePickerSelection()
                        viewModel.loadExercisesForPicker()
                        showExercisePicker = true
                    },
                    onAddSet = { id, pageDate -> viewModel.addSet(id, pageDate) },
                    onDeleteSet = { setId, pageDate -> viewModel.deleteSetWithUndo(setId, pageDate) },
                    onDeleteExercise = { id, pageDate -> viewModel.deleteExercise(id, pageDate) },
                    onSaveNotes = { exId, notes, pageDate ->
                        viewModel.updateExerciseNotes(exId, notes, pageDate)
                    },
                    onReorder = { list, pageDate -> viewModel.reorderExercises(list, pageDate) },
                    onAddExercise = { pageDate ->
                        exercisePickerTargetDate = pageDate
                        viewModel.loadExercisesForPicker()
                        showExercisePicker = true
                    },
                    onFetchHistoryNotes = { exId, pageDate ->
                        viewModel.getPreviousNotesForExercise(exId, pageDate)
                    }
                )
            }
        }
        NumpadOverlay(
            viewModel = viewModel,
            currentPageDateState = currentPageDateState,
            exercises = pageCache[currentPageDateState.value]?.exercises ?: emptyList(),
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


/**
 * The calendar's page holder: the date strip plus the swipeable per-day page below it.
 *
 * Extracted from [WorkoutCalendarScreen] so the calendar view can be rendered with fixed state in
 * screenshot tests (no `hiltViewModel`, no coroutines) and so the golden covers the real rendering
 * path. Every action is a parameter; the screen owns the ViewModel wiring, this only draws.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalAnimationApi::class)
@Composable
fun WorkoutCalendarContent(
    today: LocalDate,
    pagerState: PagerState,
    pageToDate: (Int) -> LocalDate,
    completedDayTypes: Map<LocalDate, String>,
    pageCache: Map<LocalDate, WorkoutPageState>,
    programName: String?,
    nextDayTemplateId: Long?,
    activeInputFlow: StateFlow<ActiveInputTarget?>,
    activeFocusTarget: FocusTarget?,
    expandedStates: SnapshotStateMap<String, Boolean>,
    stripsVisible: Boolean,
    isEditingCompletedSession: Boolean,
    uiCurrentPageDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onSelectedDateTapped: () -> Unit,
    onCreateFromTemplate: (Long, LocalDate) -> Unit,
    onBuildScratch: (LocalDate) -> Unit,
    onImportFromProgram: (LocalDate) -> Unit,
    onCopyFromHistory: (LocalDate) -> Unit,
    onGoToToday: () -> Unit,
    onCellTap: (Long, Long, AdjustType, String) -> Unit,
    onEmptyAction: (EmptyWorkoutAction) -> Unit,
    onLogSet: (Long, Boolean, LocalDate) -> Unit,
    onUpdateSet: (Long, Double, Int, Float?, LocalDate) -> Unit,
    onSwap: (Long, LocalDate) -> Unit,
    onAddSet: (Long, LocalDate) -> Unit,
    onDeleteSet: (Long, LocalDate) -> Unit,
    onDeleteExercise: (Long, LocalDate) -> Unit,
    onSaveNotes: (Long, String?, LocalDate) -> Unit,
    onReorder: (List<ExerciseWithSets>, LocalDate) -> Unit,
    onAddExercise: (LocalDate) -> Unit,
    onFetchHistoryNotes: suspend (Long, LocalDate) -> List<Pair<String, String>>,
) {
    val haptic = LocalHapticFeedback.current
    Column(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = stripsVisible,
            enter = expandVertically() + fadeIn(animationSpec = tween(150)),
            exit = shrinkVertically() + fadeOut(animationSpec = tween(150))
        ) {
            DateStrip(
                today = today,
                selectedDate = pageToDate(pagerState.currentPage),
                completedDayTypes = completedDayTypes,
                onDateSelected = onDateSelected,
                onSelectedDateTapped = onSelectedDateTapped,
                modifier = Modifier.fillMaxWidth()
            )
        }
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
            beyondViewportPageCount = 2
        ) { page ->
            val pageDate = pageToDate(page)
            val ps = pageCache[pageDate] ?: WorkoutPageState.loading(pageDate)
            val pageIsToday = pageDate == today
            val pageIsFuture = pageDate.isAfter(today)
            val displayMode = when {
                ps.isLoading && ps.exercises.isEmpty() -> "LOADING"
                ps.workout == null && !pageIsFuture -> "PAST_EMPTY"
                ps.workout == null && pageIsFuture -> "FUTURE_EMPTY"
                else -> "ACTIVE"
            }
            val deleteExercise = remember(onDeleteExercise, pageDate) {
                { id: Long -> onDeleteExercise(id, pageDate) }
            }
            val addSet = remember(onAddSet, pageDate) {
                { id: Long -> onAddSet(id, pageDate) }
            }
            val logSet = remember(onLogSet, pageDate, haptic) {
                { setId: Long, isCompleted: Boolean ->
                    onLogSet(setId, isCompleted, pageDate)
                    if (isCompleted) {
                        haptic.perform(TouchRole.TOGGLE_ON)
                    }
                }
            }
            val updateSet = remember(onUpdateSet, pageDate) {
                { setId: Long, w: Double, r: Int, rpe: Float? ->
                    onUpdateSet(setId, w, r, rpe, pageDate)
                }
            }
            val deleteSet = remember(onDeleteSet, pageDate) {
                { setId: Long -> onDeleteSet(setId, pageDate) }
            }
            val reorder = remember(onReorder, pageDate) {
                { list: List<ExerciseWithSets> -> onReorder(list, pageDate) }
            }
            val saveNotes = remember(onSaveNotes, pageDate) {
                { exId: Long, notes: String? -> onSaveNotes(exId, notes, pageDate) }
            }

            AnimatedContent(
                targetState = displayMode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "pageContent"
            ) { mode ->
                when (mode) {
                    "LOADING" -> LoadingArea(
                        modifier = Modifier.fillMaxSize(),
                        label = "Loading workout"
                    )

                    "PAST_EMPTY" -> NoWorkoutContent(
                        date = pageDate,
                        isToday = pageIsToday,
                        programName = programName,
                        onStart = {
                            val templateId = nextDayTemplateId
                            if (templateId != null) {
                                onCreateFromTemplate(templateId, pageDate)
                            } else {
                                onBuildScratch(pageDate)
                            }
                        },
                        onImportFromProgram = { onImportFromProgram(pageDate) },
                        onCopyFromHistory = { onCopyFromHistory(pageDate) },
                        onGoToToday = onGoToToday
                    )

                    "FUTURE_EMPTY" -> NoWorkoutContent(
                        date = pageDate,
                        isToday = pageIsToday,
                        programName = programName,
                        onStart = { onBuildScratch(pageDate) },
                        onImportFromProgram = { onImportFromProgram(pageDate) },
                        onCopyFromHistory = { onCopyFromHistory(pageDate) },
                        onGoToToday = onGoToToday
                    )

                    "ACTIVE" -> WorkoutSessionScreen(
                        pageState = ps,
                        isToday = pageIsToday,
                        activeFocusTarget = activeFocusTarget,
                        activeInputFlow = activeInputFlow,
                        onCellTap = onCellTap,
                        onEmptyAction = onEmptyAction,
                        onLogSet = logSet,
                        onUpdateSet = updateSet,
                        onSwap = { plannedExId -> onSwap(plannedExId, pageDate) },
                        onAddSet = addSet,
                        onDeleteSet = deleteSet,
                        onDeleteExercise = deleteExercise,
                        onSaveNotes = saveNotes,
                        onReorder = reorder,
                        onAddExercise = { onAddExercise(pageDate) },
                        setsEditable = isEditingCompletedSession && pageDate == uiCurrentPageDate,
                        expandedStates = expandedStates,
                        onGoToToday = onGoToToday,
                        onFetchHistoryNotes = { exId -> onFetchHistoryNotes(exId, pageDate) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
private fun NumpadOverlay(
    viewModel: WorkoutSessionViewModel,
    currentPageDateState: State<LocalDate>,
    exercises: List<ExerciseWithSets>,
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
            // LX25: the set NUMBER is the row's position in its exercise, not its database id —
            // the same "Set 2" the grid shows in its first column. Nulls out rather than guessing
            // if the page has moved on since the input opened.
            val echoContext = remember(input.exerciseId, input.setId, exercises) {
                val owner = exercises.firstOrNull { it.exercise.id == input.exerciseId }
                val name = owner?.template?.name
                val setNumber = owner?.sets?.indexOfFirst { it.id == input.setId }?.plus(1) ?: 0
                when {
                    name == null -> null
                    setNumber > 0 -> "$name · Set $setNumber"
                    else -> name
                }
            }
            CustomNumpad(
                config = NumpadConfig(
                    decimalSeparatorEnabled = input.type != AdjustType.REPS,
                    contextStepAdd = "+$contextStep",
                    contextStepSub = "-$contextStep",
                    // LX25: the same three words the grid header uses, so the strip names the
                    // column the keys are writing into rather than inventing a second vocabulary.
                    echoLabel = when (input.type) {
                        AdjustType.WEIGHT -> "KG"
                        AdjustType.REPS -> "REPS"
                        AdjustType.RPE -> "RPE"
                    },
                    echoValue = input.currentValue,
                    echoContext = echoContext,
                    showNextButton = true,
                    showDoneButton = true,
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

/**
 * Jump to any date, in the app's own language.
 *
 * `DatePickerDialog` is a platform component, and it localises itself twice over: the month and
 * weekday names come from the CalendarModel's locale, and the "Select date" title comes from
 * Material's own string resources. Both resolve from the DEVICE, so on a Danish phone the sheet
 * read "Vælg dato" and "august 2026" above our own "Cancel" and "Choose" — one dialog, two
 * languages. Every other screen in this app is English on purpose.
 *
 * Overriding one of the two is not enough, and which one you would reach for first is the trap:
 * read from the 1.4.0 sources rather than guessed at.
 *
 *  - `defaultLocale()` — what the calendar grid is built from — is
 *    `LocalConfiguration.current.locales[0]`.
 *  - `getString(Strings.DatePickerTitle)` — the title — is `LocalContext.current.resources`.
 *
 * So both locals are provided. The state is created INSIDE the override because
 * `rememberDatePickerState` resolves the locale once, at construction, and a state built outside
 * would keep the Danish calendar however the strings were dressed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JumpToDateDialog(
    initialDate: LocalDate,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val englishConfiguration = remember(configuration) {
        Configuration(configuration).apply { setLocale(Locale.ENGLISH) }
    }
    val englishContext = remember(context, englishConfiguration) {
        context.createConfigurationContext(englishConfiguration)
    }

    CompositionLocalProvider(
        LocalConfiguration provides englishConfiguration,
        LocalContext provides englishContext
    ) {
        val state = rememberDatePickerState(
            // toEpochDay * a day of millis is UTC midnight, which is the clock DatePicker itself
            // works in. It opened on nothing at all before — never noticed, because until B11
            // nothing could open it.
            initialSelectedDateMillis = initialDate.toEpochDay() * MILLIS_PER_DAY
        )
        val haptic = LocalHapticFeedback.current
        DatePickerDialog(
            onDismissRequest = {
                haptic.perform(TouchRole.TICK)
                onDismiss()
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = state.selectedDateMillis
                        if (millis == null) {
                            haptic.perform(TouchRole.TICK)
                            onDismiss()
                        } else {
                            // UTC, not the system zone. DatePicker hands back UTC midnight for the
                            // chosen day; reading it in a zone behind UTC lands on the previous date.
                            // On a Danish phone (UTC+1/+2) it happens to agree, so this would have
                            // shipped looking correct and been off by one for anyone west of London.
                            haptic.perform(TouchRole.COMMIT)
                            onPick(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                        }
                    },
                    modifier = Modifier.heightIn(min = SecondaryActionHeight)
                ) {
                    Text("JUMP", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onDismiss()
                    },
                    modifier = Modifier.heightIn(min = SecondaryActionHeight)
                ) {
                    Text("CANCEL")
                }
            }
        ) {
            // Provided a SECOND time, inside the dialog's content.
            //
            // Verified on the device, not assumed: with the override only on the outside, the
            // calendar grid came out English ("August 2026", S M T W T F S, weeks starting
            // Sunday) while the title still read "Vælg dato" and the headline "12. aug. 2026".
            // Half a dialog in each language, which is worse than either.
            //
            // The split says exactly where the boundary is. DatePickerDialog opens its own
            // window, and that window's composition re-provides LocalContext and
            // LocalConfiguration from itself — so an override outside the dialog cannot reach
            // anything the dialog draws. The grid was English because the STATE is built out
            // here, and rememberDatePickerState resolves its locale once at construction. Title
            // and headline are rendered inside, from resources and a formatter that both read
            // the locals afresh.
            //
            // Hence both: outside for the state, inside for everything drawn.
            CompositionLocalProvider(
                LocalConfiguration provides englishConfiguration,
                LocalContext provides englishContext
            ) {
                DatePicker(state = state)
            }
        }
    }
}

private const val MILLIS_PER_DAY = 86_400_000L
