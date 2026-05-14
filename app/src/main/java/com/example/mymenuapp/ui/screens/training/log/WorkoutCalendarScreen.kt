package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
    onNavigateToSwap: (Long, LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()

    val haptic = LocalHapticFeedback.current
    val activeInput by viewModel.activeInput.collectAsStateWithLifecycle()
    val activeFocusTarget by viewModel.activeFocusTarget.collectAsStateWithLifecycle() // ← tilføj her

    val snackbarHostState = remember { SnackbarHostState() }


    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()

    val today by viewModel.reactiveToday.collectAsStateWithLifecycle()
    val hiddenMuscleGroups by viewModel.hiddenMuscleGroups.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshToday()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val anchorDate = remember { LocalDate.now() }
    val hiddenMuscles by viewModel.hiddenMuscleGroups.collectAsStateWithLifecycle()
    val muscleVolumes by viewModel.muscleVolumes.collectAsStateWithLifecycle()
    val initialPage = remember(initialDate) {
        val daysDiff = ChronoUnit.DAYS.between(anchorDate, initialDate).toInt()
        (PAGER_CENTER + daysDiff).coerceIn(0, PAGER_PAGE_COUNT - 1)
    }
    val pagerState = rememberPagerState(initialPage = initialPage) { PAGER_PAGE_COUNT }

    fun pageToDate(page: Int): LocalDate = anchorDate.plusDays((page - PAGER_CENTER).toLong())

    val currentPageDate = pageToDate(pagerState.currentPage)


// Undo snackbar – behold denne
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

// Fusioneret settledPage – behold kun denne
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.distinctUntilChanged().collect { page ->
            val current = pageToDate(page)
            val ps = state.pageCache[current] ?: WorkoutPageState.loading(current)
            val active =
                ps.workout != null && ps.exercises.isNotEmpty() && ps.workout?.isCompleted != true
            viewModel.setBottomNavVisible(!(active && current == today))
            viewModel.clearActiveInput()
            viewModel.setCurrentPageDate(current)   // ← NYT


            val visibleDates = setOf(pageToDate(page - 1), current, pageToDate(page + 1))
            viewModel.preloadDates(visibleDates)
        }
    }

// Scroll til i dag – behold denne
    LaunchedEffect(Unit) {
        viewModel.scrollToToday.collect {
            scope.launch { pagerState.animateScrollToPage(PAGER_CENTER) }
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
            onDismiss = { showExercisePicker = false })
    }
    if (showTemplatePicker) {
        TemplatePickerBottomSheet(
            programsWithDays = state.availableTemplatesByProgram,
            onDismiss = { showTemplatePicker = false },
            onSelect = { day ->
                viewModel.requestCreateWorkoutFromTemplate(
                    templateDayId = day.id, date = currentPageDate
                )
                showTemplatePicker = false
            })
    }
    if (showCopyDatePicker) {
        DatePickerDialog(onDismissRequest = {
            showCopyDatePicker = false
            copyTargetDate = null
        }, confirmButton = {
            TextButton(onClick = {
                copyDatePickerState.selectedDateMillis?.let { millis ->
                    val sourceDate =
                        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
                    copyTargetDate?.let { target ->
                        viewModel.copyWorkoutFromDate(sourceDate, target)
                    }
                }
                showCopyDatePicker = false
                copyTargetDate = null
            }) { Text("Kopiér") }
        }, dismissButton = {
            TextButton(onClick = {
                showCopyDatePicker = false
                copyTargetDate = null
            }) { Text("Annuller") }
        }) { DatePicker(state = copyDatePickerState) }
    }
    if (showDatePicker) {
        DatePickerDialog(onDismissRequest = { showDatePicker = false }, confirmButton = {
            TextButton(onClick = {
                datePickerState.selectedDateMillis?.let { millis ->
                    val picked =
                        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
                    val target = PAGER_CENTER + ChronoUnit.DAYS.between(anchorDate, picked).toInt()
                    scope.launch { pagerState.scrollToPage(target) }
                }
                showDatePicker = false
            }) { Text("Choose") }
        }, dismissButton = {
            TextButton(onClick = { showDatePicker = false }) { Text("Annuller") }
        }) { DatePicker(state = datePickerState) }
    }
    if (state.showTargetEditor) {
        MuscleTargetEditorSheet(
            currentBaselines = state.muscleGroupTargetBaselines,
            effectiveTargets = state.muscleGroupTargets,
            hiddenMuscles = hiddenMuscles, // 👈 Send det opsamlede Set
            activeBlock = state.activeProgramPeriodization?.blockType,
            onDismiss = { viewModel.closeTargetEditor() },
            onSaveTargets = { targets -> viewModel.saveMuscleGroupTargets(targets) },
            onToggleVisibility = { muscle -> viewModel.toggleMuscleVisibility(muscle) } // 👈 Direkte kald til VM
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
            })
    }

    Box(
        modifier = modifier.fillMaxSize()

    ) {


        if (state.isSessionFinished && state.sessionSummary != null) {
            val sessionDate = pageToDate(pagerState.currentPage)
            val sessionIsToday = sessionDate == today

            PostSessionFlashScreen(
                summary = state.sessionSummary!!,
                isToday = sessionIsToday,
                activePeriodization = state.activeProgramPeriodization,
                onAdvanceWeek = { viewModel.advanceToNextWeek() },
                onExport = { viewModel.exportSessionData() },
                onDone = { viewModel.dismissSessionSummary() })
        } else {
            if (state.showSurvey) {
                PostWorkoutSurveyDialog(
                    onDismiss = { viewModel.closeSurvey() },
                    onSubmit = { sleep, stress, rpe ->
                        viewModel.finishWorkout(
                            date = currentPageDate,
                            sleep = sleep,
                            stress = stress,
                            fatigueRating = rpe
                        )
                    })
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
                            onDone = {
                                viewModel.commitActiveInput(currentPageDate)
                                viewModel.clearActiveInput()
                            }), modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }


            Column(modifier = Modifier.fillMaxSize()) {
                // Volume Header – vises kun når workout IKKE er aktiv
                //if (!hasActiveWorkout) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                    shadowElevation = 1.dp
                ) {
                    Column {
                        // Titel og Tune-knap (behold padding her for læsbarhed)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 0.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Weekly Volume",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            IconButton(
                                onClick = { viewModel.openTargetEditor() },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    Icons.Default.Tune,
                                    null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // SCROLLBAR (0 padding i siderne for edge-to-edge effekt)
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(1.dp) // "Celle"-separation
                        ) {
                            items(muscleVolumes, key = { it.muscleGroup.name }) { vol ->
                                VolumeChip(vol) // Din eksisterende chip
                            }
                        }
                    }
                }
                // DateStrip – altid synlig
                DateStrip(
                    today = today,              // 🆕 – allerede collectet øverst i composablen
                    selectedDate = pageToDate(pagerState.currentPage),
                    onDateSelected = { selectedDate ->
                        val targetPage =
                            PAGER_CENTER + ChronoUnit.DAYS.between(anchorDate, selectedDate).toInt()
                        scope.launch { pagerState.animateScrollToPage(targetPage) }
                    },
                    modifier = Modifier.fillMaxWidth()
                )


                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    beyondViewportPageCount = 2
                ) { page ->
                    val pageDate = pageToDate(page)
                    val ps by remember(pageDate) {
                        derivedStateOf {
                            state.pageCache[pageDate] ?: WorkoutPageState.loading(
                                pageDate
                            )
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

                    AnimatedContent(
                        targetState = displayMode,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "pageContent"
                    ) { mode ->
                        when (mode) {
                            "LOADING" -> {
                                Box(
                                    Modifier.fillMaxSize(), contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator()
                                }
                            }

                            "PAST_EMPTY" -> {
                                NoWorkoutContent(date = pageDate, isToday = pageIsToday, onStart = {
                                    val templateId = state.nextDayTemplateId
                                    if (templateId != null) {
                                        viewModel.requestCreateWorkoutFromTemplate(
                                            templateId, pageDate
                                        )
                                    } else {
                                        exercisePickerTargetDate = pageDate
                                        viewModel.loadExercisesForPicker()
                                        showExercisePicker = true
                                    }
                                }, onImportFromProgram = {
                                    templateTargetDate = pageDate
                                    viewModel.loadAllTemplateDays()
                                    showTemplatePicker = true
                                }, onCopyFromHistory = {
                                    copyTargetDate = pageDate
                                    showCopyDatePicker = true
                                })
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
                                    })
                            }

                            "ACTIVE" -> {
                                WorkoutSessionScreen(
                                    pageState = ps,
                                    isToday = pageIsToday,
                                    activeFocusTarget = activeFocusTarget,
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
                                            setId, isCompleted, pageDate
                                        )
                                        if (isCompleted) haptic.performHapticFeedback(
                                            HapticFeedbackType.LongPress
                                        )
                                    },
                                    onUpdateSet = { setId, weight, reps, rpe ->
                                        viewModel.updateSetAtomically(
                                            setId, weight, reps, rpe, pageDate
                                        )
                                    },
                                    onSwap = { onNavigateToSwap(it, pageDate) },
                                    onChangeBarbell = { viewModel.setBarbellWeight(it) },
                                    onAddSet = { viewModel.addSet(it, pageDate) },
                                    onDeleteSet = { setId ->
                                        viewModel.onDeleteSet(
                                            setId, pageDate
                                        )
                                    },
                                    onDeleteExercise = { id ->
                                        viewModel.deleteExercise(
                                            id, pageDate
                                        )
                                    },
                                    onReorder = { exercises ->
                                        viewModel.reorderExercises(
                                            exercises, pageDate
                                        )
                                    },
                                    onAddExercise = {
                                        exercisePickerTargetDate = pageDate
                                        viewModel.loadExercisesForPicker()
                                        showExercisePicker = true
                                    },
                                    )
                            }
                        }
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter)
        )

    }
}

