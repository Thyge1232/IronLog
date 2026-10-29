package com.example.mymenuapp.ui.screens.training.log

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.models.DayLabel
import com.example.mymenuapp.data.models.MuscleGroup
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.Color
import com.composables.icons.lucide.CalendarX2
import com.composables.icons.lucide.ClipboardX
import com.composables.icons.lucide.Lucide
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.WorkoutPageSkeleton
import com.example.mymenuapp.ui.theme.DialogShape
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
import com.example.mymenuapp.ui.components.IronLogSnackbarHost
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.components.CustomNumpad
import com.example.mymenuapp.ui.components.NumpadConfig
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.ui.screens.training.volume.MuscleTargetEditorSheet
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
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
    viewModel: WorkoutSessionViewModel,
    modifier: Modifier = Modifier,
    onNavigateToSwap: ((Long, LocalDate) -> Unit)? = null,
    /** PR-06: the post-session footer's BACK UP action; defaulted for previews. */
    onNavigateToBackup: () -> Unit = {},
    /** Pickerens "Create new exercise" går til øvelseseditoren med id -1, som biblioteket gør. */
    onCreateExercise: () -> Unit = {},
    /** Mirrors the settled page date into the caller's saved state for library returns. */
    onCurrentDateChanged: (LocalDate) -> Unit = {},
    /** Tom-tilstanden uden program peger her hen: programbyggeren med nyt program. */
    onCreateProgram: () -> Unit = {},
    /** IL-133: navnet på en øvelse oprettet fra vælgeren; skærmen vælger den og åbner vælgeren igen. */
    savedExerciseName: String? = null,
    onConsumeSavedExercise: () -> Unit = {}
) {
    val pageCache by viewModel.pageCacheFlow.collectAsStateWithLifecycle()
    val uiMeta by viewModel.uiMetaFlow.collectAsStateWithLifecycle()
    val dayLabels by viewModel.dayLabelsFlow.collectAsStateWithLifecycle()
    val recentSessions by viewModel.recentSessionsFlow.collectAsStateWithLifecycle()
    val recentSessionSummaries by remember(viewModel) {
        viewModel.state.map { it.recentSessionSummaries }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = persistentMapOf())

    val scope = rememberCoroutineScope()


    val haptic = LocalHapticFeedback.current
    val activeFocusTarget by viewModel.activeFocusTarget.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    val today by viewModel.reactiveToday.collectAsStateWithLifecycle()

    val hiddenMuscleGroups by viewModel.hiddenMuscleGroups.collectAsStateWithLifecycle()
    val muscleVolumes by viewModel.muscleVolumes.collectAsStateWithLifecycle()
    val rotationDays by viewModel.rotationLengthDays.collectAsStateWithLifecycle()
    val exerciseRestSeconds by viewModel.exerciseRestSeconds.collectAsStateWithLifecycle()
    val surveySaveState by viewModel.surveySaveState.collectAsStateWithLifecycle()
    val timerState by viewModel.timerManager.timerState.collectAsStateWithLifecycle()
    LaunchedEffect(timerState.secondsRemaining, timerState.isRunning) {
        if (timerState.isRunning && timerState.secondsRemaining == 10) {
            haptic.perform(TouchRole.TICK)
        }
    }



    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        viewModel.timerManager.setScreenMounted(true)
        viewModel.timerManager.setActivityVisible(
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        )
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onResume()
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
    // Process death: the ViewModel restores the viewed day, so the pager must open there. A start
    // date from the caller's clock would be written back over the restored day by the first settle.
    val startDate = remember(viewModel) { viewModel.state.value.currentPageDate }
    val initialPage = remember(startDate) {
        val daysDiff = ChronoUnit.DAYS.between(anchorDate, startDate).toInt()
        (PAGER_CENTER + daysDiff).coerceIn(0, PAGER_PAGE_COUNT - 1)
    }
    val pagerState = rememberPagerState(initialPage = initialPage) { PAGER_PAGE_COUNT }
    val pageToDate = remember(anchorDate) {
        { page: Int -> anchorDate.plusDays((page - PAGER_CENTER).toLong()) }
    }

    val currentPageDateState = rememberUpdatedState(uiMeta.currentPageDate)
    val latestOnCurrentDateChanged by rememberUpdatedState(onCurrentDateChanged)

    LaunchedEffect(uiMeta.errorMessage) {
        uiMeta.errorMessage?.let {
            snackbarHostState.showSnackbar(message = it, duration = SnackbarDuration.Long)
            viewModel.clearError()
        }
    }

    var deletedExerciseName by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(uiMeta.showUndoSnackbar) {
        if (uiMeta.showUndoSnackbar) {
            val result = snackbarHostState.showSnackbar(
                message = exerciseDeletedMessage(deletedExerciseName),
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
        viewModel.dbSyncError.collect { msg ->
            snackbarHostState.showSnackbar(message = msg, duration = SnackbarDuration.Long)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.setDeletedEvent.collect { payload ->
            val result = snackbarHostState.showSnackbar(
                message = setDeletedMessage(payload, pageCache[payload.date]?.exercises.orEmpty()),
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.undoSetDelete(payload)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.swapUndoEvent.collect { payload ->
            val result = snackbarHostState.showSnackbar(
                message = swapUndoMessage(payload, pageCache[payload.date]?.exercises.orEmpty()),
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.undoSwap(payload)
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
        viewModel.setExerciseCardExpanded(anyExpandedOnSettled)
    }
    DisposableEffect(viewModel) {
        onDispose { viewModel.setExerciseCardExpanded(false) }
    }

    // LX2: numpad og udvidet kort skal kunne lukkes med BACK; numpad lukker uden at gemme (UX-008).
    val numpadOpen by remember(viewModel) {
        viewModel.activeInput.map { it != null }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    BackHandler(enabled = numpadOpen || anyExpandedOnSettled) {
        if (numpadOpen) viewModel.clearActiveInput() else expandedStates.clear()
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.distinctUntilChanged().collect { page ->
            val current = pageToDate(page)
            expandedStates.clear()
            viewModel.clearActiveInput()
            viewModel.setCurrentPageDate(current)
            latestOnCurrentDateChanged(current)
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

    val nextDayId = uiMeta.nextDayTemplateId
    // Før programstatus er slået op, antages et program: ellers blinker "No workout yet" for brugere med program.
    val hasProgram = !uiMeta.programStatusKnown || nextDayId != null || uiMeta.activeProgramPeriodization != null
    LaunchedEffect(nextDayId) { if (nextDayId != null) viewModel.loadAllTemplateDays() }
    val nextUpDay = remember(nextDayId, uiMeta.availableTemplatesByProgram) {
        uiMeta.availableTemplatesByProgram.values.flatten().firstOrNull { it.id == nextDayId }
    }
    var discardPartialDate by rememberSaveable { mutableStateOf<Long?>(null) }

    var showCopyDatePicker by rememberSaveable { mutableStateOf(false) }
    var showTemplatePicker by rememberSaveable { mutableStateOf(false) }
    var showExercisePicker by rememberSaveable { mutableStateOf(false) }
    val sheets = rememberWorkoutCalendarSheetState()

    // IL-133: efter oprettelse fra vælgeren vælges den nye øvelse, og vælgeren åbnes igen.
    LaunchedEffect(savedExerciseName) {
        val name = savedExerciseName ?: return@LaunchedEffect
        viewModel.loadExercisesForPicker()
        val id = withTimeoutOrNull(3_000L) {
            snapshotFlow { uiMeta.exercisePickerResults }
                .first { pickerIdForSavedName(it, name) != null }
                .let { pickerIdForSavedName(it, name) }
        }
        if (id != null) {
            // En genkørsel efter rotation må ikke vælge den samme øvelse fra igen.
            if (sheets.swappingPlannedExerciseId != null) viewModel.selectSingleExercisePicker(id)
            else if (id !in uiMeta.exercisePickerSelected) viewModel.toggleExercisePicker(id)
            showExercisePicker = true
        }
        onConsumeSavedExercise()
    }

    if (showExercisePicker) {
        QuickExercisePickerSheet(
            exercises = uiMeta.exercisePickerResults,
            selectedIds = uiMeta.exercisePickerSelected,
            searchQuery = uiMeta.exercisePickerQuery,
            isSwapMode = sheets.swappingPlannedExerciseId != null,
            today = today,
            replacing = sheets.swappingPlannedExerciseId?.let { swapId ->
                sheets.exerciseTargetDate?.let { pageCache[it] }?.exercises
                    ?.firstOrNull { it.exercise.id == swapId }?.template
            },
            onSearchChange = { viewModel.filterExercisePicker(it) },
            onToggle = { id ->
                if (sheets.swappingPlannedExerciseId != null) {
                    viewModel.selectSingleExercisePicker(id)
                } else {
                    viewModel.toggleExercisePicker(id)
                }
            },
            onConfirm = {
                val targetDate = sheets.exerciseTargetDate ?: currentPageDateState.value
                val swapId = sheets.swappingPlannedExerciseId
                val selectedId = uiMeta.exercisePickerSelected.firstOrNull()

                when (pickerWrite(swapping = swapId != null, addingToWorkout = sheets.addingToWorkout)) {
                    PickerWrite.SWAP ->
                        if (swapId != null && selectedId != null) {
                            viewModel.confirmSwapFromLibrary(
                                plannedExerciseId = swapId,
                                newTemplateId = selectedId,
                                date = targetDate
                            )
                        }

                    PickerWrite.ADD_TO_WORKOUT ->
                        if (uiMeta.exercisePickerSelected.isNotEmpty()) {
                            viewModel.addExercisesToWorkout(
                                exerciseIds = uiMeta.exercisePickerSelected.toList(),
                                date = targetDate
                            )
                        }

                    PickerWrite.NEW_SESSION ->
                        viewModel.buildSessionFromScratch(targetDate)
                }
                viewModel.clearExercisePickerSelection()
                sheets.clearExerciseSheet()
                showExercisePicker = false
            },
            onCreateExercise = {
                viewModel.clearExercisePickerSelection()
                showExercisePicker = false
                onCreateExercise()
            },
            onDismiss = {
                viewModel.clearExercisePickerSelection()
                sheets.clearExerciseSheet()
                showExercisePicker = false
            }
        )
    }
    if (showTemplatePicker) {
        TemplatePickerBottomSheet(
            programsWithDays = uiMeta.availableTemplatesByProgram,
            onDismiss = { showTemplatePicker = false },
            targetDate = sheets.templateTargetDate,
            onSelect = { day ->
                viewModel.requestCreateWorkoutFromTemplate(
                    templateDayId = day.id,
                    date = sheets.templateTargetDate ?: currentPageDateState.value
                )
                showTemplatePicker = false
            }
        )
    }
    if (showCopyDatePicker) {
        LaunchedEffect(Unit) { viewModel.loadRecentCompletedSessions() }
        CopyHistoryBottomSheet(
            sessions = recentSessions,
            summaries = recentSessionSummaries,
            targetDate = sheets.copyTargetDate,
            today = today,
            onSelect = { sourceDate ->
                val target = sheets.copyTargetDate ?: currentPageDateState.value
                viewModel.copyWorkoutFromDate(sourceDate, target)
                showCopyDatePicker = false
                sheets.copyTargetEpochDay = null
                viewModel.clearRecentCompletedSessions()
            },
            onDismiss = {
                showCopyDatePicker = false
                sheets.copyTargetEpochDay = null
                viewModel.clearRecentCompletedSessions()
            }
        )
    }
    if (showDatePicker) {
        JumpToDateDialog(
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
            rotationDays = rotationDays,
            onDismiss = { viewModel.closeTargetEditor() },
            onSaveTargets = { targets -> viewModel.saveMuscleGroupTargets(targets) },
            onToggleVisibility = { muscle -> viewModel.toggleMuscleVisibility(muscle) }
        )
    }
    discardPartialDate?.let { epochDay ->
        val discardDate = LocalDate.ofEpochDay(epochDay)
        IronLogConfirmDialog(
            title = "Discard this workout?",
            body = "This deletes the exercises and logged sets for " +
                discardDate.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)) + ".",
            confirmLabel = "Discard",
            onConfirm = {
                discardPartialDate = null
                viewModel.deleteWorkout(discardDate)
            },
            onDismiss = { discardPartialDate = null },
            dismissLabel = "Keep",
            icon = Lucide.CalendarX2
        )
    }
    if (uiMeta.showTemplateOverwriteDialog) {
        IronLogConfirmDialog(
            title = "Replace workout?",
            body = "Replacing will delete all logged sets for this day.",
            confirmLabel = "Replace",
            onConfirm = { viewModel.confirmOverwriteWorkout() },
            onDismiss = { viewModel.cancelOverwriteWorkout() },
            dismissLabel = "Keep",
            icon = Lucide.CalendarX2
        )
    }
    if (uiMeta.showCopyOverwriteDialog) {
        val copyLabel = uiMeta.pendingCopyTargetDate?.format(
            DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)
        ) ?: "this date"
        IronLogConfirmDialog(
            title = "Replace workout?",
            body = "Replacing will delete all logged sets on $copyLabel.",
            confirmLabel = "Replace",
            onConfirm = { viewModel.confirmCopyOverwrite() },
            onDismiss = { viewModel.cancelCopyOverwrite() },
            dismissLabel = "Keep",
            icon = Lucide.CalendarX2
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val incompleteSets = remember(pageCache, currentPageDateState.value) {
            pageCache[currentPageDateState.value]
                ?.exercises
                ?.flatMap { it.sets }
                ?.count { !it.isCompleted && !it.isAutoGenerated }
                ?: 0
        }
        // Only the Finish tap sets showSurvey (#92a): with every set logged the session closes here,
        // otherwise the lifter confirms the sets left behind. Logging the last set never finishes.
        // A completed session being edited must never finish again: progression would apply twice.
        val pageIsCompleted = pageCache[currentPageDateState.value]?.workout?.isCompleted == true
        LaunchedEffect(uiMeta.showSurvey, incompleteSets, uiMeta.isSessionFinished, pageIsCompleted) {
            if (uiMeta.showSurvey && !uiMeta.isSessionFinished && !pageIsCompleted && incompleteSets == 0) {
                viewModel.finishWorkout(
                    date = currentPageDateState.value,
                    sleep = null,
                    stress = null,
                    fatigueRating = null
                )
            }
        }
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
                nextSessionTargets = uiMeta.nextSessionTargets,
                onAdvanceWeek = { viewModel.advanceToNextWeek() },
                weekAdvancedEvents = viewModel.weekAdvancedEvent,
                onUndoAdvanceWeek = viewModel::undoAdvanceWeek,
                onExport = { viewModel.exportSessionData() },
                onNavigateToBackup = onNavigateToBackup,
                onSaveMetrics = { sleep, stress, rpe, bodyweight ->
                    viewModel.finishWorkout(
                        date = sessionDate,
                        sleep = sleep,
                        stress = stress,
                        fatigueRating = rpe,
                        bodyweightKg = bodyweight
                    )
                },
                surveySaveState = surveySaveState,
                onSurveySaveHandled = viewModel::consumeSurveySaveResult,
                onDone = { viewModel.dismissSessionSummary() })
        } else {
            if (uiMeta.showSurvey && !pageIsCompleted && incompleteSets > 0) {
                val title =
                    if (incompleteSets == 1) "1 set not logged" else "$incompleteSets sets not logged"
                IronLogConfirmDialog(
                    title = title,
                    body = "Unfinished sets stay in the log but don't count toward this workout's totals.",
                    confirmLabel = "Finish",
                    onConfirm = {
                        viewModel.finishWorkout(
                            date = currentPageDateState.value,
                            sleep = null,
                            stress = null,
                            fatigueRating = null
                        )
                    },
                    onDismiss = { viewModel.closeSurvey() },
                    dismissLabel = "Cancel",
                    destructive = false,
                    icon = Lucide.ClipboardX
                )
            }
            Column(modifier = Modifier.fillMaxSize()) {
                WorkoutCalendarContent(
                    today = today,
                    pagerState = pagerState,
                    pageToDate = pageToDate,
                    dayLabels = dayLabels,
                    pageCache = pageCache,
                    rotationDays = rotationDays,
                    exerciseRestSeconds = exerciseRestSeconds,
                    activeInputFlow = viewModel.activeInput,
                    activeFocusTarget = activeFocusTarget,
                    expandedStates = expandedStates,
                    isEditingCompletedSession = uiMeta.isEditingCompletedSession,
                    uiCurrentPageDate = uiMeta.currentPageDate,
                    muscleVolumes = muscleVolumes,
                    hideDateChrome = anyExpandedOnSettled,
                    hasProgram = hasProgram,
                    nextUpDayName = nextUpDay?.name,
                    onStartNextUp = { pageDate ->
                        nextDayId?.let { viewModel.requestCreateWorkoutFromTemplate(it, pageDate) }
                    },
                    onCreateProgram = onCreateProgram,
                    onFinishPartial = { date ->
                        viewModel.finishWorkout(date = date, sleep = null, stress = null, fatigueRating = null)
                    },
                    onDiscardPartial = { date -> discardPartialDate = date.toEpochDay() },
                    onDateSelected = { selectedDate ->
                        val targetPage =
                            PAGER_CENTER + ChronoUnit.DAYS.between(anchorDate, selectedDate).toInt()
                        scope.launch { pagerState.animateScrollToPage(targetPage) }
                    },
                    onSelectedDateTapped = { showDatePicker = true },
                    onBuildScratch = { pageDate ->
                        sheets.startExerciseSheet(pageDate, swapId = null, adding = false)
                        viewModel.loadExercisesForPicker()
                        showExercisePicker = true
                    },
                    onImportFromProgram = { pageDate ->
                        sheets.templateTargetEpochDay = pageDate.toEpochDay()
                        viewModel.loadAllTemplateDays()
                        showTemplatePicker = true
                    },
                    onCopyFromHistory = { pageDate ->
                        sheets.copyTargetEpochDay = pageDate.toEpochDay()
                        showCopyDatePicker = true
                    },
                    onGoToToday = { viewModel.requestScrollToToday() },
                    onCellTap = { exId, setId, type, valStr ->
                        viewModel.setActiveInput(exId, setId, type, valStr)
                    },
                    onEmptyAction = { action ->
                        when (action) {
                            is EmptyWorkoutAction.ImportTemplate -> {
                                sheets.templateTargetEpochDay = action.date.toEpochDay()
                                viewModel.loadAllTemplateDays()
                                showTemplatePicker = true
                            }

                            is EmptyWorkoutAction.CopyHistory -> {
                                sheets.copyTargetEpochDay = action.date.toEpochDay()
                                showCopyDatePicker = true
                            }

                            is EmptyWorkoutAction.BuildScratch -> {
                                sheets.startExerciseSheet(action.date, swapId = null, adding = false)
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
                        sheets.startExerciseSheet(pageDate, swapId = plannedExId, adding = false)
                        viewModel.clearExercisePickerSelection()
                        viewModel.loadExercisesForPicker()
                        showExercisePicker = true
                    },
                    onAddSet = { id, pageDate -> viewModel.addSet(id, pageDate) },
                    onDeleteSet = { setId, pageDate -> viewModel.deleteSetWithUndo(setId, pageDate) },
                    onDeleteExercise = { id, pageDate ->
                        deletedExerciseName = pageCache[pageDate]?.exercises
                            ?.firstOrNull { it.exercise.id == id }?.template?.name
                        viewModel.deleteExercise(id, pageDate)
                    },
                    onSaveNotes = { exId, notes, pageDate ->
                        viewModel.updateExerciseNotes(exId, notes, pageDate)
                    },
                    onReorder = { list, pageDate -> viewModel.reorderExercises(list, pageDate) },
                    onAddExercise = { pageDate ->
                        sheets.startExerciseSheet(pageDate, swapId = null, adding = true)
                        viewModel.loadExercisesForPicker()
                        showExercisePicker = true
                    },
                    onFetchHistoryNotes = { exId, pageDate ->
                        viewModel.getPreviousNotesForExercise(exId, pageDate)
                    },
                    onSetExerciseRestSeconds = viewModel::setExerciseRestSeconds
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
        IronLogSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}


/** Page holder for the date strip and swipeable day pages; parameter-only so goldens can render it. */
@OptIn(ExperimentalFoundationApi::class, ExperimentalAnimationApi::class)
@Composable
fun WorkoutCalendarContent(
    today: LocalDate,
    pagerState: PagerState,
    pageToDate: (Int) -> LocalDate,
    dayLabels: Map<LocalDate, DayLabel>,
    pageCache: Map<LocalDate, WorkoutPageState>,
    rotationDays: Int,
    exerciseRestSeconds: Map<Long, Int> = emptyMap(),
    activeInputFlow: StateFlow<ActiveInputTarget?>,
    activeFocusTarget: FocusTarget?,
    expandedStates: SnapshotStateMap<String, Boolean>,
    isEditingCompletedSession: Boolean,
    uiCurrentPageDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onSelectedDateTapped: () -> Unit,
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
    onSetExerciseRestSeconds: (Long, Int) -> Unit,
    muscleVolumes: ImmutableList<MuscleVolume> = persistentListOf(),
    hideDateChrome: Boolean = false,
    hasProgram: Boolean = true,
    nextUpDayName: String? = null,
    onStartNextUp: (LocalDate) -> Unit = {},
    onCreateProgram: () -> Unit = {},
    onFinishPartial: (LocalDate) -> Unit = {},
    onDiscardPartial: (LocalDate) -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current
    val partialDates = remember(pageCache, today) { partialDates(pageCache, today) }
    Column(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(visible = !hideDateChrome) {
            DateStrip(
                today = today,
                selectedDate = pageToDate(pagerState.currentPage),
                dayLabels = dayLabels,
                onDateSelected = onDateSelected,
                onSelectedDateTapped = onSelectedDateTapped,
                partialDates = partialDates,
                modifier = Modifier.fillMaxWidth()
            )
        }
        AnimatedVisibility(visible = !hideDateChrome && pageToDate(pagerState.settledPage) in partialDates) {
            val settled = pageToDate(pagerState.settledPage)
            PartialDayBanner(
                onFinish = { onFinishPartial(settled) },
                onDiscard = { onDiscardPartial(settled) }
            )
        }
        AnimatedVisibility(visible = !hideDateChrome && pageToDate(pagerState.settledPage) == today) {
            RotationVolumeBar(muscleVolumes = muscleVolumes)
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
                    "LOADING" -> WorkoutPageSkeleton(modifier = Modifier.fillMaxSize())

                    "PAST_EMPTY" -> NoWorkoutContent(
                        date = pageDate,
                        isToday = pageIsToday,
                        isFuture = false,
                        plannedDayType = dayLabels[pageDate]?.dayType,
                        rotationDays = rotationDays,
                        onStart = { onBuildScratch(pageDate) },
                        onImportFromProgram = { onImportFromProgram(pageDate) },
                        onCopyFromHistory = { onCopyFromHistory(pageDate) },
                        onGoToToday = onGoToToday,
                        hasProgram = hasProgram,
                        nextUpDayName = nextUpDayName,
                        onStartNextUp = { onStartNextUp(pageDate) },
                        onCreateProgram = onCreateProgram
                    )

                    "FUTURE_EMPTY" -> NoWorkoutContent(
                        date = pageDate,
                        isToday = pageIsToday,
                        isFuture = true,
                        plannedDayType = null,
                        rotationDays = rotationDays,
                        onStart = { onBuildScratch(pageDate) },
                        onImportFromProgram = { onImportFromProgram(pageDate) },
                        onCopyFromHistory = { onCopyFromHistory(pageDate) },
                        onGoToToday = onGoToToday,
                        hasProgram = hasProgram,
                        nextUpDayName = nextUpDayName,
                        onStartNextUp = { onStartNextUp(pageDate) },
                        onCreateProgram = onCreateProgram
                    )

                    "ACTIVE" -> WorkoutSessionScreen(
                        pageState = ps,
                        isToday = pageIsToday,
                        today = today,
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
                        onFetchHistoryNotes = { exId -> onFetchHistoryNotes(exId, pageDate) },
                        onSetExerciseRestSeconds = onSetExerciseRestSeconds,
                        exerciseRestSeconds = exerciseRestSeconds
                    )
                }
            }
        }
    }
}

/** A2: the typed weight is kept, but a jump over twice the best earlier lift is called out. */
internal const val WEIGHT_ECHO_WARNING = "Over 2× your best — check"

internal fun weightEchoWarning(input: ActiveInputTarget): String? =
    WEIGHT_ECHO_WARNING.takeIf { input.type == AdjustType.WEIGHT && input.weightEcho }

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
            // LX25: sættets nummer er rækkens position, ikke database-id'et.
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
                    contextStepSub = "−$contextStep",
                    echoLabel = when (input.type) {
                        AdjustType.WEIGHT -> "KG"
                        AdjustType.REPS -> "REPS"
                        AdjustType.RPE -> "RPE"
                    },
                    echoValue = input.currentValue,
                    echoContext = echoContext,
                    echoWarning = weightEchoWarning(input),
                    nextLabel = numpadNextLabel(input.type),
                    doneLabel = "Close",
                    showNextButton = true,
                    showDoneButton = true,
                    onKeyPress = viewModel::onNumpadKey,
                    onBackspace = viewModel::onNumpadBackspace,
                    onContextAdd = viewModel::onContextAdd,
                    onContextSub = viewModel::onContextSub,
                    onNext = onNextClick,
                    onDone = onDoneClick,
                    onCancel = viewModel::clearActiveInput
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// DatePicker reads its grid locale from LocalConfiguration and its title from LocalContext.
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
            initialSelectedDateMillis = initialDate.toEpochDay() * MILLIS_PER_DAY
        )
        val haptic = LocalHapticFeedback.current
        DatePickerDialog(
            onDismissRequest = {
                haptic.perform(TouchRole.TICK)
                onDismiss()
            },
            shape = DialogShape,
            confirmButton = {
                IronLogPrimaryButton(
                    text = "Jump",
                    onClick = {
                        val millis = state.selectedDateMillis
                        if (millis == null) {
                            haptic.perform(TouchRole.TICK)
                            onDismiss()
                        } else {
                            // UTC, ikke systemzonen: DatePicker returnerer UTC-midnat.
                            haptic.perform(TouchRole.COMMIT)
                            onPick(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                        }
                    },
                    height = SecondaryActionHeight,
                    shape = PillShape
                )
            },
            dismissButton = {
                IronLogTertiaryButton(
                    text = "Cancel",
                    onClick = {
                        haptic.perform(TouchRole.TICK)
                        onDismiss()
                    },
                    height = SecondaryActionHeight,
                    shape = PillShape,
                    border = BorderStroke(0.dp, Color.Transparent),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        ) {
            // Provided again inside: the dialog's own window re-provides both locals, so the outer
            // override reaches only the state, not the title and headline (verified on device).
            CompositionLocalProvider(
                LocalConfiguration provides englishConfiguration,
                LocalContext provides englishContext
            ) {
                DatePicker(state = state)
            }
        }
    }
}

/** Hvad vælgerens "Add" skriver: tilføj til kørende pas bevarer rækkefølge og mål (R3:LOGIC-001b). */
internal enum class PickerWrite { SWAP, ADD_TO_WORKOUT, NEW_SESSION }

internal fun pickerWrite(swapping: Boolean, addingToWorkout: Boolean): PickerWrite = when {
    swapping -> PickerWrite.SWAP
    addingToWorkout -> PickerWrite.ADD_TO_WORKOUT
    else -> PickerWrite.NEW_SESSION
}

/** Navngiver øvelsen i fortryd-snackbaren; uden navn står den neutrale tekst. */
internal fun exerciseDeletedMessage(name: String?): String =
    name?.takeIf { it.isNotBlank() }?.let { "$it deleted" } ?: "Exercise deleted"

/** Forløbne dage med mindst ét logget sæt og et pas, der aldrig blev afsluttet. */
internal fun partialDates(pageCache: Map<LocalDate, WorkoutPageState>, today: LocalDate): Set<LocalDate> =
    pageCache.filter { (date, page) ->
        date.isBefore(today) && page.workout?.isCompleted == false &&
            page.exercises.any { ex -> ex.sets.any { it.isCompleted } }
    }.keys

/** Fortryd-snackbaren efter et bytte; navnet på den nye øvelse, når siden er genindlæst. */
internal fun swapUndoMessage(payload: SwapUndoPayload, exercises: List<ExerciseWithSets>): String {
    val name = exercises
        .firstOrNull { it.exercise.id == payload.newPlannedExerciseId }
        ?.template?.name
        ?.takeIf { it.isNotBlank() }
    return if (name == null) "Exercise swapped" else "Swapped to $name"
}

/** Id på den gemte øvelse i vælgerens liste, fundet på navn (IL-133); ved flere med samme navn vælges den nyeste (højeste id). */
internal fun pickerIdForSavedName(
    results: Map<MuscleGroup, List<ExerciseDao.ExerciseWithMeta>>,
    name: String
): Long? = results.values.flatten()
    .filter { it.exercise.name.equals(name, ignoreCase = true) }
    .maxByOrNull { it.exercise.id }?.exercise?.id

/** §3-B2f: one set is not identifiable without its exercise and set number. */
internal fun setDeletedMessage(payload: SetUndoPayload, exercises: List<ExerciseWithSets>): String {
    val name = exercises
        .firstOrNull { it.exercise.id == payload.deletedSet.plannedExerciseId }
        ?.template?.name
        ?.takeIf { it.isNotBlank() }
    val setNumber = payload.deletedSet.setNumber
    return if (name == null) "Set $setNumber deleted" else "$name · set $setNumber deleted"
}

private const val MILLIS_PER_DAY = 86_400_000L
