package com.example.ironlog.ui.screens.training.log

import androidx.activity.compose.BackHandler
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.mapSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import com.composables.icons.lucide.CalendarX2
import com.composables.icons.lucide.ClipboardX
import com.composables.icons.lucide.Lucide
import com.example.ironlog.domain.BlockType
import com.example.ironlog.ui.components.IronLogConfirmDialog
import com.example.ironlog.ui.components.IronLogSnackbarHost
import com.example.ironlog.ui.components.WindowLayoutMode
import com.example.ironlog.ui.components.rememberWindowLayoutMode
import com.example.ironlog.ui.theme.TouchRole
import com.example.ironlog.ui.theme.perform
import com.example.ironlog.ui.screens.training.volume.MuscleTargetEditorSheet
import com.example.ironlog.ui.screens.training.program.create.AdvancePeriodizationDialog
import com.example.ironlog.ui.screens.training.program.create.advanceLabel
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val CALENDAR_SHORT_DATE_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)

// What Back closes on the calendar; `null` means Back leaves the screen.
internal enum class WorkoutBackAction {
    DISMISS_DELETE_MODE,
    COMMIT_NUMPAD,
    CLOSE_CARD,
    EXIT_EDIT_SESSION,
    GO_TO_TODAY
}

internal fun workoutBackAction(
    numpadOpen: Boolean,
    cardExpanded: Boolean,
    settledIsToday: Boolean,
    isDeleteMode: Boolean = false,
    isEditingCompletedSession: Boolean = false
): WorkoutBackAction? = when {
    isDeleteMode -> WorkoutBackAction.DISMISS_DELETE_MODE
    numpadOpen -> WorkoutBackAction.COMMIT_NUMPAD
    cardExpanded -> WorkoutBackAction.CLOSE_CARD
    isEditingCompletedSession -> WorkoutBackAction.EXIT_EDIT_SESSION
    !settledIsToday -> WorkoutBackAction.GO_TO_TODAY
    else -> null
}

// A new message replaces the shown one, so two quick deletes do not wait 4s each.
internal suspend fun SnackbarHostState.showReplacing(
    message: String,
    actionLabel: String? = null,
    duration: SnackbarDuration = SnackbarDuration.Short
): SnackbarResult {
    currentSnackbarData?.dismiss()
    return showSnackbar(message = message, actionLabel = actionLabel, duration = duration)
}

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
    // The post-session footer's BACK UP action; defaulted for previews.
    onNavigateToBackup: () -> Unit = {},
    // The picker's \"Create new exercise\" opens the exercise editor with id -1, like the library.
    onCreateExercise: () -> Unit = {},
    onEditExercise: (Long) -> Unit = {},
    // Mirrors the settled page date into the caller's saved state for library returns.
    onCurrentDateChanged: (LocalDate) -> Unit = {},
    // Empty state without a program points here: the program builder with a new program.
    onCreateProgram: () -> Unit = {},
    // Name of an exercise created from the picker; the screen selects it and reopens the picker.
    savedExerciseName: String? = null,
    onConsumeSavedExercise: () -> Unit = {},
    createdExerciseId: Long? = null,
    onConsumeCreatedExerciseId: () -> Unit = {}
) {
    val pageCache by viewModel.pageCacheFlow.collectAsStateWithLifecycle()
    val uiMeta by viewModel.uiMetaFlow.collectAsStateWithLifecycle()
    val exercisePickerState by viewModel.exercisePickerStateFlow.collectAsStateWithLifecycle()
    val dayLabels by viewModel.dayLabelsFlow.collectAsStateWithLifecycle()
    val nextUpPreview by viewModel.nextUpPreviewFlow.collectAsStateWithLifecycle()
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

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel.timerManager, lifecycleOwner) {
        viewModel.timerManager.timerState
            .flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
            .map { it.isRunning && it.secondsRemaining == 10 }
            .distinctUntilChanged()
            .collect { atTenSeconds ->
                if (atTenSeconds) haptic.perform(TouchRole.TICK)
            }
    }

    var firstResume by rememberSaveable { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner, viewModel) {
        // Observing an already resumed lifecycle delivers one synthetic ON_RESUME; the page it would reload was just loaded, so only later resumes refresh caches.
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    if (firstResume) firstResume = false else viewModel.onResume()
                    // Keeps \"Copy from history\" visible as soon as at least one completed session exists.
                    viewModel.loadRecentCompletedSessions()
                }
                Lifecycle.Event.ON_STOP -> {
                    // The process may die while stopped; the typed value is committed first.
                    viewModel.onScreenStopped()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }


    val anchorDate = rememberAnchorDate(today)
    // Process death: the ViewModel restores the viewed day, so the pager must open there; a start date from the clock would overwrite it on first settle.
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
            snackbarHostState.showReplacing(message = it, duration = SnackbarDuration.Long)
            viewModel.clearError()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.exerciseDeletedEvent.collect { payload ->
            val result = snackbarHostState.showReplacing(
                message = exerciseDeletedMessage(payload.exercise?.template?.name),
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            when (result) {
                SnackbarResult.ActionPerformed -> viewModel.undoDeleteExercise(payload.plannedExerciseId, payload.date)
                SnackbarResult.Dismissed -> viewModel.dismissUndoSnackbar(payload.plannedExerciseId, payload.date)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.notesSaved.collect { msg -> snackbarHostState.showReplacing(msg) }
    }

    LaunchedEffect(Unit) {
        viewModel.dbSyncError.collect { msg ->
            snackbarHostState.showReplacing(message = msg, duration = SnackbarDuration.Long)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.setDeletedEvent.collect { payload ->
            val result = snackbarHostState.showReplacing(
                message = setDeletedMessage(payload, pageCache[payload.date]?.exercises.orEmpty()),
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.undoSetDelete(payload)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.swapUndoEvent.collect { payload ->
            val result = snackbarHostState.showReplacing(
                message = swapUndoMessage(payload, pageCache[payload.date]?.exercises.orEmpty()),
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.undoSwap(payload)
        }
    }

    // The advance can be undone, also when it happens from Today; the report has its own listener.
    LaunchedEffect(uiMeta.isSessionFinished) {
        if (uiMeta.isSessionFinished) return@LaunchedEffect
        viewModel.weekAdvancedEvent.collect { payload ->
            val result = snackbarHostState.showReplacing(
                message = weekAdvancedMessage(payload),
                actionLabel = "Undo",
                duration = if (payload.resetSlotAdjustments.isNotEmpty()) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.undoAdvanceWeek(payload)
        }
    }

    val expandedStates = rememberExpandedStates()
    val deleteModeStates = remember { mutableStateMapOf<String, Boolean>() }
    val anyExpandedOnSettled by remember {
        derivedStateOf {
            val settledDate = pageToDate(pagerState.settledPage)
            val exercises = pageCache[settledDate]?.exercises ?: emptyList()
            exercises.any { expandedStates[it.clientId] == true }
        }
    }
    val anyDeleteModeOnSettled by remember {
        derivedStateOf {
            val settledDate = pageToDate(pagerState.settledPage)
            val exercises = pageCache[settledDate]?.exercises ?: emptyList()
            exercises.any { deleteModeStates[it.clientId] == true }
        }
    }
    LaunchedEffect(anyExpandedOnSettled) {
        viewModel.setExerciseCardExpanded(anyExpandedOnSettled)
    }
    DisposableEffect(viewModel) {
        onDispose { viewModel.setExerciseCardExpanded(false) }
    }

    // Only Cancel discards. Back saves the field like other exits and closes the numpad before the card, edit mode, day switch and app.
    val numpadOpen by remember(viewModel) {
        viewModel.activeInput.map { it != null }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    val settledIsToday by remember(pagerState, pageToDate, today) {
        derivedStateOf { pageToDate(pagerState.settledPage) == today }
    }
    val isSwipeLocked by remember(pagerState, pageToDate, pageCache, today) {
        derivedStateOf {
            val settledDate = pageToDate(pagerState.settledPage)
            val settledPage = pageCache[settledDate]
            val workout = settledPage?.workout
            val hasActiveWorkout = workout != null && !workout.isCompleted
            val loggedCount = settledPage?.exercises?.sumOf { ex -> ex.sets.count { it.isCompleted } } ?: 0
            numpadOpen || (settledIsToday && hasActiveWorkout && loggedCount > 0 && anyExpandedOnSettled)
        }
    }
    // The post-session summary covers the pager, so \"go to today\" would be an invisible Back press; keep the summary's own Done instead of scrolling an invisible page.
    val postSessionVisible = uiMeta.isSessionFinished && uiMeta.sessionSummary != null
    val backAction = workoutBackAction(
        numpadOpen = numpadOpen,
        cardExpanded = anyExpandedOnSettled,
        settledIsToday = settledIsToday || postSessionVisible,
        isDeleteMode = anyDeleteModeOnSettled,
        isEditingCompletedSession = uiMeta.isEditingCompletedSession
    )
    BackHandler(enabled = backAction != null) {
        when (backAction) {
            WorkoutBackAction.DISMISS_DELETE_MODE -> deleteModeStates.clear()
            WorkoutBackAction.COMMIT_NUMPAD ->
                viewModel.commitActiveInput(currentPageDateState.value)
            WorkoutBackAction.CLOSE_CARD -> expandedStates.clear()
            WorkoutBackAction.EXIT_EDIT_SESSION -> viewModel.setEditCompletedSession(false)
            WorkoutBackAction.GO_TO_TODAY -> viewModel.requestScrollToToday()
            null -> Unit
        }
    }
    LaunchedEffect(pagerState) {
        var firstSettle = true
        snapshotFlow { pagerState.settledPage }.distinctUntilChanged().collect { page ->
            val current = pageToDate(page)
            // A restored card belongs to the page the pager opens on; only a real day change clears it, or clearing the first settle would undo the saveable state.
            if (!firstSettle) {
                expandedStates.clear()
                deleteModeStates.clear()
            }
            firstSettle = false
            // setCurrentPageDate commits an open numpad on the outgoing day; clearing it here before the commit would drop the typed value.
            viewModel.setCurrentPageDate(current)
            latestOnCurrentDateChanged(current)
        }
    }

    LaunchedEffect(pagerState, pageToDate) {
        snapshotFlow { pagerState.currentPage }.distinctUntilChanged().collect { page ->
            viewModel.preloadDates(visibleDatesAround(page, pageToDate))
        }
    }


    LaunchedEffect(Unit) {
        suspend fun scrollPagerTo(date: LocalDate) {
            val target = (PAGER_CENTER + ChronoUnit.DAYS.between(anchorDate, date).toInt())
                .coerceIn(0, PAGER_PAGE_COUNT - 1)
            scope.launch { pagerState.animateScrollToPage(target) }
        }
        launch { viewModel.scrollToToday.collect { scrollPagerTo(today) } }
        launch { viewModel.scrollToDate.collect { date -> scrollPagerTo(date) } }
    }

    val nextDayId = uiMeta.nextDayTemplateId
    // Assume a program before program status is loaded; otherwise \"No workout yet\" blinks for users with a program.
    val hasProgram = !uiMeta.programStatusKnown || nextDayId != null || uiMeta.activeProgramPeriodization != null
    LaunchedEffect(nextDayId) { if (nextDayId != null) viewModel.loadAllTemplateDays() }
    val nextUpDay = remember(nextDayId, uiMeta.availableTemplatesByProgram) {
        uiMeta.availableTemplatesByProgram.values.flatten().firstOrNull { it.id == nextDayId }
    }
    var discardPartialDate by rememberSaveable { mutableStateOf<Long?>(null) }
    var showAdvanceConfirm by rememberSaveable { mutableStateOf(false) }
    val periodization = uiMeta.activeProgramPeriodization
    val weekComplete = shouldOfferWeekAdvance(uiMeta.weekSessionsDone, uiMeta.weekSessionsTotal)
    // Remember which program week was completed, so the advance removes the reminder.
    var weekWhenCompleted by rememberSaveable { mutableStateOf<Int?>(null) }
    LaunchedEffect(weekComplete, periodization?.currentWeek) {
        if (!weekComplete) weekWhenCompleted = null
        else if (weekWhenCompleted == null) weekWhenCompleted = periodization?.currentWeek
    }
    val weekAdvanceLabel = periodization
        ?.takeIf { weekAdvanceReminderVisible(weekComplete, it.currentWeek, weekWhenCompleted) }
        ?.let { advanceLabel(it) }

    var showCopyDatePicker by rememberSaveable { mutableStateOf(false) }
    var showTemplatePicker by rememberSaveable { mutableStateOf(false) }
    var showExercisePicker by rememberSaveable { mutableStateOf(false) }
    val sheets = rememberWorkoutCalendarSheetState()

    // Direct id from a created exercise needs no name lookup.
    LaunchedEffect(createdExerciseId) {
        val id = createdExerciseId ?: return@LaunchedEffect
        viewModel.loadExercisesForPicker()
        if (sheets.swappingPlannedExerciseId != null) viewModel.selectSingleExercisePicker(id)
        else if (id !in exercisePickerState.selectedIds) viewModel.toggleExercisePicker(id)
        showExercisePicker = true
        onConsumeCreatedExerciseId()
    }
    // Fallback if the caller still sends only savedExerciseName.
    LaunchedEffect(savedExerciseName) {
        val name = savedExerciseName ?: return@LaunchedEffect
        viewModel.loadExercisesForPicker()
        val id = withTimeoutOrNull(3_000L) {
            snapshotFlow { exercisePickerState.results }
                .first { pickerIdForSavedName(it, name) != null }
                .let { pickerIdForSavedName(it, name) }
        }
        if (id != null) {
            if (sheets.swappingPlannedExerciseId != null) viewModel.selectSingleExercisePicker(id)
            else if (id !in exercisePickerState.selectedIds) viewModel.toggleExercisePicker(id)
            showExercisePicker = true
        }
        onConsumeSavedExercise()
    }

    if (showExercisePicker) {
        val replacingExercise = sheets.swappingPlannedExerciseId?.let { swapId ->
            sheets.exerciseTargetDate?.let { pageCache[it] }?.exercises
                ?.firstOrNull { it.exercise.id == swapId }?.template
        }
        QuickExercisePickerSheet(
            exercises = exercisePickerState.results,
            selectedIds = exercisePickerState.selectedIds,
            searchQuery = exercisePickerState.query,
            isSwapMode = sheets.swappingPlannedExerciseId != null,
            today = today,
            replacing = replacingExercise,
            favoriteIds = uiMeta.favoriteExerciseIds,
            swapTargetMuscle = replacingExercise?.primaryMuscles?.firstOrNull(),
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
                val selectedId = exercisePickerState.selectedIds.firstOrNull()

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
                        if (exercisePickerState.selectedIds.isNotEmpty()) {
                            viewModel.addExercisesToWorkout(
                                exerciseIds = exercisePickerState.selectedIds.toList(),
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
            },
            onDismiss = {
                showCopyDatePicker = false
                sheets.copyTargetEpochDay = null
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
                    (PAGER_CENTER + ChronoUnit.DAYS.between(anchorDate, picked).toInt())
                        .coerceIn(0, PAGER_PAGE_COUNT - 1)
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
            onSaveHiddenMuscles = { hidden -> viewModel.setHiddenMuscleGroups(hidden) }
        )
    }
    discardPartialDate?.let { epochDay ->
        val discardDate = LocalDate.ofEpochDay(epochDay)
        IronLogConfirmDialog(
            title = "Discard this workout?",
            body = "This deletes the exercises and logged sets for " +
                discardDate.format(CALENDAR_SHORT_DATE_FORMAT) + ".",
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
    if (showAdvanceConfirm) {
        uiMeta.activeProgramPeriodization?.let { current ->
            AdvancePeriodizationDialog(
                current = current,
                onConfirm = {
                    showAdvanceConfirm = false
                    viewModel.advanceToNextWeek()
                },
                onDismiss = { showAdvanceConfirm = false }
            )
        }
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
        val copyLabel = uiMeta.pendingCopyTargetDate?.format(CALENDAR_SHORT_DATE_FORMAT) ?: "this date"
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
            unfinishedSetCount(pageCache[currentPageDateState.value]?.exercises.orEmpty())
        }
        // Only the Finish tap sets showSurvey: with every set logged the session closes here, otherwise the lifter confirms sets left behind; logging the last set never finishes. A completed session being edited must never finish again, or progression would apply twice.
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
            val sessionDate = uiMeta.completedReportWorkout?.scheduledDate ?: currentPageDateState.value
            val sessionIsToday = sessionDate == today
            val isHistorical = uiMeta.isHistoricalSummary
            PostSessionFlashScreen(
                summary = uiMeta.sessionSummary!!,
                isToday = sessionIsToday,
                activePeriodization = if (isHistorical) null else uiMeta.activeProgramPeriodization,
                weekSessionsDone = uiMeta.weekSessionsDone,
                weekSessionsTotal = uiMeta.weekSessionsTotal,
                lastBackupAt = uiMeta.lastBackupAt,
                nextSessionTargets = if (isHistorical) emptyList() else uiMeta.nextSessionTargets,
                onAdvanceWeek = if (isHistorical) null else { { viewModel.advanceToNextWeek() } },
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
                onDone = { viewModel.dismissSessionSummary() },
                completedWorkout = uiMeta.completedReportWorkout ?: pageCache[sessionDate]?.workout,
                isHistoricalReplay = isHistorical,
                askMetricsFirst = !isHistorical
            )
        } else {
            if (uiMeta.showSurvey && !pageIsCompleted && incompleteSets > 0) {
                UnfinishedSetsDialog(
                    incompleteSets = incompleteSets,
                    onConfirm = {
                        viewModel.finishWorkout(
                            date = currentPageDateState.value,
                            sleep = null,
                            stress = null,
                            fatigueRating = null
                        )
                    },
                    onDismiss = { viewModel.closeSurvey() }
                )
            }
            val layoutMode = rememberWindowLayoutMode()
            val isLandscapeDock = layoutMode == WindowLayoutMode.LandscapeSideDock
            Row(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = if (isLandscapeDock) {
                        Modifier.weight(1f).fillMaxHeight()
                    } else {
                        Modifier.fillMaxSize()
                    }
                ) {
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
                        isDeloadWeek = uiMeta.activeProgramPeriodization?.blockType == BlockType.DELOAD,
                        weekAdvanceLabel = weekAdvanceLabel,
                        onAdvanceWeek = { showAdvanceConfirm = true },
                        hasProgram = hasProgram,
                        hasWorkoutHistory = recentSessions.isNotEmpty(),
                        nextUpDayName = nextUpDay?.name,
                        nextUpPreview = nextUpPreview,
                        isRestDay = (dayLabels[today]?.dayType == "REST"),
                        onFinishWorkout = { viewModel.openSurvey() },
                        onStartNextUp = { pageDate ->
                            nextDayId?.let { viewModel.requestCreateWorkoutFromTemplate(it, pageDate) }
                        },
                        onCreateProgram = onCreateProgram,
                        onDateSelected = { selectedDate ->
                            val targetPage =
                                (PAGER_CENTER + ChronoUnit.DAYS.between(anchorDate, selectedDate).toInt())
                                    .coerceIn(0, PAGER_PAGE_COUNT - 1)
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

                                is EmptyWorkoutAction.DeleteWorkout -> {
                                    discardPartialDate = action.date.toEpochDay()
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
                            viewModel.deleteExercise(id, pageDate)
                        },
                        onSaveNotes = { exId, notes, pageDate ->
                            viewModel.updateExerciseNotes(exId, notes, pageDate)
                        },
                        onSavePinnedNotes = { templateExId, notes, pageDate ->
                            viewModel.updatePinnedExerciseNotes(templateExId, notes, pageDate)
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
                        onSetExerciseRestSeconds = viewModel::setExerciseRestSeconds,
                        onEditExercise = onEditExercise,
                        isSwipeLocked = isSwipeLocked,
                        plate25KgEnabled = uiMeta.plate25KgEnabled,
                        plate125KgEnabled = uiMeta.plate125KgEnabled,
                        checkedWarmupStepsByExercise = uiMeta.checkedWarmupStepsByExercise,
                        onToggleWarmupStep = viewModel::toggleWarmupStep,
                        onStartWarmupRest = viewModel::startRestTimer,
                        onCopyPreviousSet = viewModel::copyPreviousSetToRow,
                        onStartEditCompletedSession = { viewModel.setEditCompletedSession(true) },
                        onFinishEditCompletedSession = { viewModel.setEditCompletedSession(false) },
                        onOpenWorkoutSummary = viewModel::openWorkoutSummary,
                        onLockedRowTap = {
                            scope.launch {
                                val res = snackbarHostState.showReplacing(
                                    message = "Workout completed — unlock to edit",
                                    actionLabel = "Edit",
                                    duration = SnackbarDuration.Short
                                )
                                if (res == SnackbarResult.ActionPerformed) {
                                    viewModel.setEditCompletedSession(true)
                                }
                            }
                        },
                        deleteModeStates = deleteModeStates
                    )
                }
                if (isLandscapeDock) {
                    NumpadOverlay(
                        viewModel = viewModel,
                        currentPageDateState = currentPageDateState,
                        exercises = pageCache[currentPageDateState.value]?.exercises ?: emptyList(),
                        today = today,
                        modifier = Modifier.fillMaxHeight()
                    )
                }
            }
            if (!isLandscapeDock) {
                NumpadOverlay(
                    viewModel = viewModel,
                    currentPageDateState = currentPageDateState,
                    exercises = pageCache[currentPageDateState.value]?.exercises ?: emptyList(),
                    today = today,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .zIndex(10f)
                )
            }
        }
        IronLogSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

// The one finish confirmation; the screenshot test renders this instead of keeping its own copy.
@Composable
internal fun UnfinishedSetsDialog(
    incompleteSets: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    IronLogConfirmDialog(
        title = if (incompleteSets == 1) "1 set not logged" else "$incompleteSets sets not logged",
        body = "Unfinished sets stay in the log but don't count toward this workout's totals.",
        confirmLabel = "Finish",
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        dismissLabel = "Cancel",
        destructive = false,
        icon = Lucide.ClipboardX
    )
}

// The pager's zero point, saved so process death cannot re-center it on the clock's today.
@Composable
internal fun rememberAnchorDate(today: LocalDate): LocalDate {
    val epochDay = rememberSaveable { today.toEpochDay() }
    return remember(epochDay) { LocalDate.ofEpochDay(epochDay) }
}

// Card expansion is UI state the lifter chose; it must survive process death like the viewed day.
@Composable
internal fun rememberExpandedStates(): SnapshotStateMap<String, Boolean> =
    rememberSaveable(saver = ExpandedStatesSaver) { mutableStateMapOf() }

internal val ExpandedStatesSaver: Saver<SnapshotStateMap<String, Boolean>, Any> =
    mapSaver(
        save = { state -> state.toMap() },
        restore = { saved ->
            mutableStateMapOf<String, Boolean>().apply {
                saved.forEach { (key, value) -> if (value is Boolean) put(key, value) }
            }
        }
    )
