package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.mymenuapp.ui.components.CustomNumpad
import com.example.mymenuapp.ui.components.NumpadConfig
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutCalendarScreen(
    initialDate: LocalDate,
    viewModel: WorkoutSessionViewModel,
    onNavigateToSwap: (Long) -> Unit,
    modifier: Modifier = Modifier   // 🆕 Modtager padding fra IronLogScaffold
) {
    val state by viewModel.state.collectAsState()
    val timerState by viewModel.timerManager.timerState.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val today = LocalDate.now()
    val activeInput by viewModel.activeInput.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    val volumeHeaderVisible = remember { mutableStateOf(true) }
    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -10) volumeHeaderVisible.value = false
                if (available.y > 10) volumeHeaderVisible.value = true
                return Offset.Zero
            }
        }
    }

    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()

    val initialPage = remember(initialDate) {
        PAGER_CENTER + ChronoUnit.DAYS.between(today, initialDate).toInt()
    }
    val pagerState = rememberPagerState(initialPage = initialPage) { PAGER_PAGE_COUNT }

    fun pageToDate(page: Int): LocalDate = today.plusDays((page - PAGER_CENTER).toLong())

    // 🆕 Beregn currentPageDate tidligt
    val currentPageDate = pageToDate(pagerState.currentPage)
    val pageState = viewModel.getPageState(currentPageDate)
    val hasActiveWorkout = pageState.workout != null
            && pageState.exercises.isNotEmpty()
            && pageState.workout?.isCompleted != true
    val isToday = currentPageDate == today

    LaunchedEffect(state.showUndoSnackbar) {
        if (state.showUndoSnackbar && state.deletedExerciseId != null) {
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

    LaunchedEffect(pagerState, state.pageCache) {
        val current = pageToDate(pagerState.currentPage)
        val ps = viewModel.getPageState(current)
        val active = ps.workout != null && ps.exercises.isNotEmpty()
        val todayFlag = current == today
        viewModel.setBottomNavVisible(!(active && todayFlag))
    }
    LaunchedEffect(pagerState.currentPage) {
        val current = pageToDate(pagerState.currentPage)
        val expandedDates = setOf(
            current.minusDays(2), current.minusDays(1),
            current,
            current.plusDays(1), current.plusDays(2)
        )
        viewModel.preloadDates(expandedDates)
    }

    LaunchedEffect(Unit) {
        viewModel.scrollToToday.collect {
            val todayPage = PAGER_CENTER + ChronoUnit.DAYS.between(today, today).toInt()
            scope.launch { pagerState.animateScrollToPage(todayPage) }
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                val current = pageToDate(page)
                val visibleDates = setOf(
                    pageToDate(page - 1),
                    current,
                    pageToDate(page + 1)
                )
                viewModel.preloadDates(visibleDates)
            }
    }

    var showCopyDatePicker by remember { mutableStateOf(false) }
    var copyTargetDate by remember { mutableStateOf<LocalDate?>(null) }
    val copyDatePickerState = rememberDatePickerState()
    var showTemplatePicker by remember { mutableStateOf(false) }
    var templateTargetDate by remember { mutableStateOf<LocalDate?>(null) }
    var showExercisePicker by remember { mutableStateOf(false) }
    var exercisePickerTargetDate by remember { mutableStateOf<LocalDate?>(null) }

    // Sheets og pickers
    if (showExercisePicker) {
        QuickExercisePickerSheet(
            exercises = state.exercisePickerResults,
            selectedIds = state.exercisePickerSelected,
            searchQuery = state.exercisePickerQuery,
            onSearchChange = { viewModel.filterExercisePicker(it) },
            onToggle = { viewModel.toggleExercisePicker(it) },
            onConfirm = {
                exercisePickerTargetDate?.let { viewModel.buildSessionFromScratch(it) }
                showExercisePicker = false
            },
            onDismiss = { showExercisePicker = false }
        )
    }
    if (showTemplatePicker) {
        TemplatePickerBottomSheet(
            programsWithDays = state.availableTemplatesByProgram,
            onDismiss = { showTemplatePicker = false },
            onSelect = { day ->
                templateTargetDate?.let { date ->
                    viewModel.requestCreateWorkoutFromTemplate(day.id, date)
                }
            }
        )
    }
    if (showCopyDatePicker) {
        DatePickerDialog(
            onDismissRequest = {
                showCopyDatePicker = false
                copyTargetDate = null
            },
            confirmButton = {
                TextButton(onClick = {
                    copyDatePickerState.selectedDateMillis?.let { millis ->
                        val sourceDate = Instant.ofEpochMilli(millis)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                        copyTargetDate?.let { target ->
                            viewModel.copyWorkoutFromDate(sourceDate, target)
                        }
                    }
                    showCopyDatePicker = false
                    copyTargetDate = null
                }) { Text("Kopiér") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showCopyDatePicker = false
                    copyTargetDate = null
                }) { Text("Annuller") }
            }
        ) { DatePicker(state = copyDatePickerState) }
    }
    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val picked = Instant.ofEpochMilli(millis)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                        val target = PAGER_CENTER + ChronoUnit.DAYS.between(today, picked).toInt()
                        scope.launch { pagerState.scrollToPage(target) }
                    }
                    showDatePicker = false
                }) { Text("Choose") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Annuller") }
            }
        ) { DatePicker(state = datePickerState) }
    }
    if (state.showTargetEditor) {
        MuscleTargetEditorSheet(
            currentTargets = state.muscleGroupTargets,
            onDismiss = { viewModel.closeTargetEditor() },
            onSaveTargets = { targets -> viewModel.saveMuscleGroupTargets(targets) }
        )
    }
    if (state.showTemplateOverwriteDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.cancelOverwriteWorkout() },
            title = { Text("Workout already exists") },
            text = { Text("There is already a workout on this date. Replacing it will delete all logged sets. Continue?") },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmOverwriteWorkout() }) {
                    Text("Replace", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelOverwriteWorkout() }) {
                    Text("Keep existing")
                }
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp) // valgfri ekstra padding
    ) {
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        if (state.isSessionFinished && state.sessionSummary != null) {
            val sessionDate = pageToDate(pagerState.currentPage)
            val sessionIsToday = sessionDate == today

            PostSessionFlashScreen(
                summary = state.sessionSummary!!,
                isToday = sessionIsToday,
                activePeriodization = state.activeProgramPeriodization,
                onAdvanceWeek = { viewModel.advanceToNextWeek() },
                onExport = { viewModel.exportSessionData(context) },
                onDone = { viewModel.dismissSessionSummary() }
            )
        } else {
            if (state.showSurvey) {
                PostWorkoutSurveySheet(
                    onDismiss = { viewModel.closeSurvey() },
                    onSubmit = { sleep, stress, rpe ->
                        viewModel.finishWorkout(sleep, stress, rpe)
                    }
                )
            }

            AnimatedVisibility(
                visible = activeInput != null,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(10f),
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                activeInput?.let { input ->
                    val contextStep = when (input.type) {
                        AdjustType.WEIGHT -> "2.5"
                        AdjustType.REPS -> "1"
                        AdjustType.RPE -> "0.5"
                    }
                    CustomNumpad(
                        config = NumpadConfig(
                            decimalSeparatorEnabled = input.type != AdjustType.REPS,
                            contextStepAdd = "+$contextStep",
                            contextStepSub = "-$contextStep",
                            showNextButton = true,
                            showDoneButton = true,
                            primaryColor = MaterialTheme.colorScheme.primary,
                            onKeyPress = viewModel::onNumpadKey,               // ✅ matcher nu ViewModel
                            onBackspace = viewModel::onNumpadBackspace,
                            onContextAdd = viewModel::onContextAdd,
                            onContextSub = viewModel::onContextSub,
                            onNext = { viewModel.onNumpadNext(currentPageDate) }, // ✅ dato medsendes
                            onDone = viewModel::onNumpadDone
                        ),
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(nestedScrollConnection)
            ) {
                AnimatedVisibility(visible = volumeHeaderVisible.value) {
                    Column {
                        // Volume Header – kun synlig når workout IKKE er aktiv
                        if (!hasActiveWorkout) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "Weekly Volume (Hard Sets)",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(start = 8.dp)
                                        )
                                        IconButton(
                                            onClick = { viewModel.openTargetEditor() },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Tune,
                                                contentDescription = "Edit volume targets",
                                                modifier = Modifier.size(24.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 8.dp)
                                    ) {
                                        items(state.muscleVolumes) { vol -> VolumeChip(vol) }
                                    }
                                }
                            }
                        }

                        // DateStrip – altid synlig
                        DateStrip(
                            selectedDate = pageToDate(pagerState.currentPage),
                            onDateSelected = { selectedDate ->
                                val targetPage =
                                    PAGER_CENTER + ChronoUnit.DAYS.between(today, selectedDate)
                                        .toInt()
                                scope.launch { pagerState.animateScrollToPage(targetPage) }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )


                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.weight(1f),
                            beyondViewportPageCount = 2
                        ) { page ->
                            val pageDate = pageToDate(page)
                            val ps = viewModel.getPageState(pageDate)
                            val pageIsToday = pageDate == today
                            val pageIsFuture = pageDate.isAfter(today)

                            val isLoadingWithoutData = ps.isLoading && ps.workout == null && ps.exercises.isEmpty()

                            val displayMode = when {
                                isLoadingWithoutData -> "SKELETON"
                                ps.workout == null && !pageIsFuture -> "PAST_EMPTY"
                                ps.workout == null && pageIsFuture -> "FUTURE_EMPTY"
                                else -> "ACTIVE"
                            }

                            AnimatedContent(
                                targetState = displayMode,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "pageContent"
                            ) { mode ->
                                when (mode) {
                                    "LOADING" -> {
                                        Box(
                                            Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator()
                                        }
                                    }

                                    "PAST_EMPTY" -> {
                                        NoWorkoutContent(
                                            date = pageDate,
                                            isToday = pageIsToday,
                                            onStart = {
                                                val templateId = state.nextDayTemplateId
                                                if (templateId != null) {
                                                    viewModel.createWorkoutFromTemplate(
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
                                            }
                                        )
                                    }

                                    "FUTURE_EMPTY" -> {
                                        val formattedDate =
                                            pageDate.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
                                        FutureEmptySessionScreen(
                                            date = formattedDate,
                                            programName = null,
                                            onImportFromProgram = {
                                                templateTargetDate = pageDate
                                                viewModel.loadAllTemplateDays()
                                                showTemplatePicker = true
                                            },
                                            onCopyFromHistory = {
                                                copyTargetDate = pageDate
                                                showCopyDatePicker = true
                                            },
                                            onBuildFromScratch = {
                                                exercisePickerTargetDate = pageDate
                                                viewModel.loadExercisesForPicker()
                                                showExercisePicker = true
                                            }
                                        )
                                    }

                                    "ACTIVE" -> {
                                        WorkoutSessionScreen(
                                            pageState = ps,
                                            isToday = pageIsToday,
                                            activeInput = activeInput,
                                            onCellTap = { exId, setId, type, valStr ->
                                                viewModel.setActiveInput(exId, setId, type, valStr)
                                            },
                                            barbellWeight = state.barbellWeight,
                                            restTimerDuration = state.restTimerDuration,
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
                                            onLogSet = { setId, isCompleted ->
                                                viewModel.toggleSetCompleted(
                                                    setId,
                                                    isCompleted,
                                                    pageDate
                                                )
                                                if (isCompleted) haptic.performHapticFeedback(
                                                    HapticFeedbackType.LongPress
                                                )
                                            },
                                            onUpdateSet = { setId, weight, reps, rpe ->
                                                viewModel.updateSetAtomically(
                                                    setId,
                                                    weight,
                                                    reps,
                                                    rpe,
                                                    pageDate
                                                )
                                            },
                                            onSwap = { onNavigateToSwap(it) },
                                            onChangeBarbell = { viewModel.setBarbellWeight(it) },
                                            onAddSet = { viewModel.addSet(it, pageDate) },
                                            onDeleteSet = { setId ->
                                                viewModel.onDeleteSet(
                                                    setId,
                                                    pageDate
                                                )
                                            },
                                            onDeleteExercise = { id ->
                                                viewModel.deleteExercise(
                                                    id,
                                                    pageDate
                                                )
                                            },
                                            onReorder = { exercises ->
                                                viewModel.reorderExercises(
                                                    exercises,
                                                    pageDate
                                                )
                                            }
                                        )
                                    }
                                    "SKELETON" -> {
                                        // Let placeholder – ingen tung spinner, så animationen forbliver flydende
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 16.dp, vertical = 32.dp),
                                            contentAlignment = Alignment.TopCenter
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                repeat(3) {
                                                    // Grå bokse der ligner et øvelseskort
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(64.dp)
                                                            .background(
                                                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                                                                RoundedCornerShape(8.dp)
                                                            )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}