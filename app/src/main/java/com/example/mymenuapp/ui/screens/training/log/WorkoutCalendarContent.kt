package com.example.mymenuapp.ui.screens.training.log

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Calendar
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Undo2
import com.example.mymenuapp.data.models.DayLabel
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.Color
import com.example.mymenuapp.ui.components.IronLogFilterChip
import com.example.mymenuapp.ui.components.IronLogPrimaryButton
import com.example.mymenuapp.ui.components.IronLogTertiaryButton
import com.example.mymenuapp.ui.components.WindowLayoutMode
import com.example.mymenuapp.ui.components.WorkoutPageSkeleton
import com.example.mymenuapp.ui.components.rememberWindowLayoutMode
import com.example.mymenuapp.ui.theme.DialogShape
import com.example.mymenuapp.ui.theme.PillShape
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SecondaryActionHeight
import com.example.mymenuapp.ui.theme.TouchRole
import com.example.mymenuapp.ui.theme.perform
import com.example.mymenuapp.ui.components.CustomNumpad
import com.example.mymenuapp.ui.components.NumpadConfig
import com.example.mymenuapp.ui.components.formatWeight
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.StateFlow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Pages the pager composes on each side of the visible one; their dates must be preloaded too. */
internal const val PAGER_BEYOND_VIEWPORT_COUNT = 1

/** UX-009: fallback done-label; aktivt sæt viser "Log ✓" eller "Update" via numpadDoneLabel. */
internal const val NUMPAD_DONE_LABEL = "Update"

private val CALENDAR_MONTH_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)
private val CALENDAR_CHIP_DAY_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)

internal fun numpadDoneLabel(canQuickLog: Boolean): String =
    if (canQuickLog) "Log ✓" else "Update"

/** Every date the pager currently has composed, centred on the page the lifter is looking at. */
internal fun visibleDatesAround(page: Int, pageToDate: (Int) -> LocalDate): Set<LocalDate> =
    (-PAGER_BEYOND_VIEWPORT_COUNT..PAGER_BEYOND_VIEWPORT_COUNT)
        .mapTo(linkedSetOf()) { offset -> pageToDate(page + offset) }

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
    onSavePinnedNotes: ((Long, String?, LocalDate) -> Unit)? = null,
    onReorder: (List<ExerciseWithSets>, LocalDate) -> Unit,
    onAddExercise: (LocalDate) -> Unit,
    onFetchHistoryNotes: suspend (Long, LocalDate) -> List<Pair<String, String>>,
    onSetExerciseRestSeconds: (Long, Int) -> Unit,
    muscleVolumes: ImmutableList<MuscleVolume> = persistentListOf(),
    isDeloadWeek: Boolean = false,
    weekAdvanceLabel: String? = null,
    onAdvanceWeek: () -> Unit = {},
    hideDateChrome: Boolean = false,
    hasProgram: Boolean = true,
    hasWorkoutHistory: Boolean = true,
    nextUpDayName: String? = null,
    nextUpPreview: NextUpPreview? = null,
    isRestDay: Boolean = false,
    onFinishWorkout: () -> Unit = {},
    onStartNextUp: (LocalDate) -> Unit = {},
    onCreateProgram: () -> Unit = {},
    onEditExercise: (Long) -> Unit = {},
    isSwipeLocked: Boolean = false,
    plate25KgEnabled: Boolean = true,
    plate125KgEnabled: Boolean = true,
    checkedWarmupStepsByExercise: Map<Long, Set<Int>> = emptyMap(),
    onToggleWarmupStep: (Long, Int) -> Unit = { _, _ -> },
    onStartWarmupRest: (Int) -> Unit = {},
    onCopyPreviousSet: (Long, PreviousSetUi, LocalDate) -> Unit = { _, _, _ -> },
    onStartEditCompletedSession: () -> Unit = {},
    onFinishEditCompletedSession: () -> Unit = {},
    onOpenWorkoutSummary: (Long) -> Unit = {},
    onLockedRowTap: (() -> Unit)? = null,
    deleteModeStates: SnapshotStateMap<String, Boolean>? = null
) {
    val haptic = LocalHapticFeedback.current
    val partialDates = remember(pageCache, today) { partialDates(pageCache, today) }
    val selectedDate = pageToDate(pagerState.currentPage)
    val settledDate = pageToDate(pagerState.settledPage)
    var stripToggledWhileExpanded by remember(settledDate, hideDateChrome) { mutableStateOf(false) }
    val showFullDateChrome = !hideDateChrome || stripToggledWhileExpanded
    Column(modifier = Modifier.fillMaxSize()) {
        if (hideDateChrome) {
            val dateChipLabel = if (selectedDate == today) {
                "Today"
            } else {
                selectedDate.format(CALENDAR_CHIP_DAY_FORMAT)
            }
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScreenPadding, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IronLogFilterChip(
                    selected = stripToggledWhileExpanded,
                    onClick = { stripToggledWhileExpanded = !stripToggledWhileExpanded },
                    label = { Text(dateChipLabel) },
                    leadingIcon = {
                        Icon(
                            imageVector = Lucide.Calendar,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    trailingIcon = {
                        Icon(
                            imageVector = Lucide.ChevronDown,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }
        }
        AnimatedVisibility(visible = showFullDateChrome) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ScreenPadding),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IronLogFilterChip(
                        selected = false,
                        onClick = onSelectedDateTapped,
                        label = { Text(selectedDate.format(CALENDAR_MONTH_FORMAT)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Lucide.Calendar,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        trailingIcon = {
                            Icon(
                                imageVector = Lucide.ChevronDown,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                    if (selectedDate != today) {
                        IronLogFilterChip(
                            selected = false,
                            onClick = onGoToToday,
                            label = { Text("Today") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Lucide.Undo2,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
                DateStrip(
                    today = today,
                    selectedDate = selectedDate,
                    dayLabels = dayLabels,
                    onDateSelected = onDateSelected,
                    onSelectedDateTapped = onSelectedDateTapped,
                    partialDates = partialDates,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        AnimatedVisibility(visible = !hideDateChrome && settledDate in partialDates) {
            val settledSets = pageCache[settledDate]?.exercises.orEmpty().flatMap { it.sets }
            PartialDayBanner(
                loggedSets = settledSets.count { it.isCompleted },
                totalSets = settledSets.size,
                onFinishWorkout = onFinishWorkout
            )
        }
        AnimatedVisibility(visible = !hideDateChrome && settledDate == today) {
            RotationVolumeBar(muscleVolumes = muscleVolumes, isDeloadWeek = isDeloadWeek)
        }
        AnimatedVisibility(
            visible = !hideDateChrome && settledDate == today &&
                weekAdvanceLabel != null
        ) {
            // UX-001: påmindelsen bliver stående, indtil ugen er rykket frem.
            weekAdvanceLabel?.let { label ->
                WeekAdvanceReminder(label = label, onClick = onAdvanceWeek)
            }
        }
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
            beyondViewportPageCount = PAGER_BEYOND_VIEWPORT_COUNT,
            userScrollEnabled = !isSwipeLocked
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
            val savePinnedNotes = remember(onSavePinnedNotes, pageDate) {
                onSavePinnedNotes?.let { cb ->
                    { exId: Long, notes: String? -> cb(exId, notes, pageDate) }
                }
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
                        hasWorkoutHistory = hasWorkoutHistory,
                        nextUpDayName = nextUpDayName,
                        nextUpPreview = nextUpPreview,
                        isRestDay = isRestDay,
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
                        hasWorkoutHistory = hasWorkoutHistory,
                        nextUpDayName = nextUpDayName,
                        nextUpPreview = nextUpPreview,
                        isRestDay = isRestDay,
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
                        onSavePinnedNotes = savePinnedNotes,
                        onReorder = reorder,
                        onAddExercise = { onAddExercise(pageDate) },
                        setsEditable = isEditingCompletedSession && pageDate == uiCurrentPageDate,
                        expandedStates = expandedStates,
                        onGoToToday = onGoToToday,
                        onFetchHistoryNotes = { exId -> onFetchHistoryNotes(exId, pageDate) },
                        onSetExerciseRestSeconds = onSetExerciseRestSeconds,
                        exerciseRestSeconds = exerciseRestSeconds,
                        onEditExercise = onEditExercise,
                        isCurrentPage = pageDate == uiCurrentPageDate,
                        plate25KgEnabled = plate25KgEnabled,
                        plate125KgEnabled = plate125KgEnabled,
                        checkedWarmupStepsByExercise = checkedWarmupStepsByExercise,
                        onToggleWarmupStep = onToggleWarmupStep,
                        onStartWarmupRest = onStartWarmupRest,
                        onCopyPreviousSet = { setId, prev ->
                            onCopyPreviousSet(setId, prev, pageDate)
                        },
                        onStartEditCompletedSession = onStartEditCompletedSession,
                        onFinishEditCompletedSession = onFinishEditCompletedSession,
                        onOpenWorkoutSummary = onOpenWorkoutSummary,
                        onLockedRowTap = onLockedRowTap,
                        deleteModeStates = deleteModeStates
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
internal fun NumpadOverlay(
    viewModel: WorkoutSessionViewModel,
    currentPageDateState: State<LocalDate>,
    exercises: List<ExerciseWithSets>,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now()
) {
    val activeInput by viewModel.activeInput.collectAsStateWithLifecycle()
    val layoutMode = rememberWindowLayoutMode()
    val isLandscapeDock = layoutMode == WindowLayoutMode.LandscapeSideDock
    AnimatedVisibility(
        visible = activeInput != null,
        modifier = modifier,
        enter = slideInVertically(initialOffsetY = { if (isLandscapeDock) 0 else it }),
        exit = slideOutVertically(targetOffsetY = { if (isLandscapeDock) 0 else it })
    ) {
        activeInput?.let { input ->
            val currentDate = currentPageDateState.value
            val isSetCompleted = remember(input.exerciseId, input.setId, exercises) {
                exercises.firstOrNull { it.exercise.id == input.exerciseId }
                    ?.sets?.firstOrNull { it.id == input.setId }?.isCompleted == true
            }
            val pageIsFuture = currentDate.isAfter(today)
            val canQuickLog = !isSetCompleted && !pageIsFuture
            val onNextClick = remember(viewModel, currentPageDateState) {
                {
                    viewModel.onNumpadNext(currentPageDateState.value)
                }
            }
            val onDoneClick = remember(viewModel, currentPageDateState, canQuickLog) {
                {
                    if (canQuickLog) {
                        viewModel.logActiveSetAndCommit(currentPageDateState.value)
                    } else {
                        viewModel.commitActiveInput(currentPageDateState.value)
                    }
                }
            }
            val echoContext = remember(input.exerciseId, input.setId, exercises) {
                numpadEchoContext(input, exercises)
            }
            CustomNumpad(
                config = numpadConfigFor(
                    input = input,
                    echoContext = echoContext,
                    onKeyPress = viewModel::onNumpadKey,
                    onBackspace = viewModel::onNumpadBackspace,
                    onContextAdd = viewModel::onContextAdd,
                    onContextSub = viewModel::onContextSub,
                    onNext = onNextClick,
                    onDone = onDoneClick,
                    onCancel = viewModel::clearActiveInput,
                    isSetCompleted = isSetCompleted,
                    pageIsFuture = pageIsFuture
                ),
                modifier = if (isLandscapeDock) Modifier else Modifier.fillMaxWidth()
            )
        }
    }
}

/** UX-007: the pad the lifter actually sees, so the fit gate and goldens cannot render a private copy. */
internal fun numpadConfigFor(
    input: ActiveInputTarget,
    echoContext: String?,
    onKeyPress: (String) -> Unit,
    onBackspace: () -> Unit,
    onContextAdd: () -> Unit,
    onContextSub: () -> Unit,
    onNext: () -> Unit,
    onDone: () -> Unit,
    onCancel: () -> Unit,
    isSetCompleted: Boolean = false,
    pageIsFuture: Boolean = false
): NumpadConfig {
    val contextStep = when (input.type) {
        AdjustType.WEIGHT -> formatWeight(input.weightIncrement)
        AdjustType.REPS -> "1"
        AdjustType.RPE -> "0.5"
    }
    val canQuickLog = !isSetCompleted && !pageIsFuture
    return NumpadConfig(
        decimalSeparatorEnabled = input.type != AdjustType.REPS,
        contextStepAdd = "+$contextStep",
        contextStepSub = "−$contextStep",
        echoLabel = when (input.type) {
            AdjustType.WEIGHT -> "KG"
            AdjustType.REPS -> "REPS"
            AdjustType.RPE -> "RPE"
        },
        echoValue = input.currentValue,
        isValueSelected = input.isFirstKeystroke,
        echoContext = echoContext,
        echoWarning = weightEchoWarning(input),
        nextLabel = numpadNextLabel(input.type),
        doneLabel = numpadDoneLabel(canQuickLog),
        showNextButton = true,
        showDoneButton = true,
        onKeyPress = onKeyPress,
        onBackspace = onBackspace,
        onContextAdd = onContextAdd,
        onContextSub = onContextSub,
        onNext = onNext,
        onDone = onDone,
        onCancel = onCancel
    )
}

/** LX25: sættets nummer er rækkens position, ikke database-id'et. */
internal fun numpadEchoContext(input: ActiveInputTarget, exercises: List<ExerciseWithSets>): String? {
    val owner = exercises.firstOrNull { it.exercise.id == input.exerciseId }
    val name = owner?.template?.name
    val setNumber = owner?.sets?.indexOfFirst { it.id == input.setId }?.plus(1) ?: 0
    return when {
        name == null -> null
        setNumber > 0 -> "$name · Set $setNumber"
        else -> name
    }
}

// DatePicker reads its grid locale from LocalConfiguration and its title from LocalContext.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun JumpToDateDialog(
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

private const val MILLIS_PER_DAY = 86_400_000L
