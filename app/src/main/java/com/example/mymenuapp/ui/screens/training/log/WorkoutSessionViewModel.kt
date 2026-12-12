package com.example.mymenuapp.ui.screens.training.log

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.local.ExerciseOrderUpdate
import com.example.mymenuapp.data.models.DayLabel
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.BackupRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.data.repository.WorkoutRepository
import com.example.mymenuapp.domain.PlateCalculator
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.RotationCalculator
import com.example.mymenuapp.domain.RotationRange
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.today
import com.example.mymenuapp.domain.TimerManager
import com.example.mymenuapp.domain.WorkoutSetCompletionCoordinator
import com.example.mymenuapp.services.WorkoutTimerService
import com.example.mymenuapp.ui.widgets.BodyweightTrendWidget
import com.example.mymenuapp.ui.widgets.NextWorkoutWidget
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Named
import kotlin.coroutines.cancellation.CancellationException

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class WorkoutSessionViewModel internal constructor(
    private val loggingRepository: LoggingRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    private val trainingProgramRepository: TrainingProgramRepository,
    private val exerciseRepository: ExerciseRepository,
    private val programRepository: ProgramRepository,
    private val targetRepository: MuscleGroupTargetRepository,
    private val analyticsRepository: AnalyticsRepository,
    private val workoutRepository: WorkoutRepository,
    private val pageLoader: WorkoutPageLoader,
    val timerManager: TimerManager,
    @Named("ironlog_json") private val jsonParser: Json,
    @ApplicationContext private val context: Context,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
    @Named("default_dispatcher") private val defaultDispatcher: CoroutineDispatcher,
    @Named("main_dispatcher") private val mainDispatcher: CoroutineDispatcher,
    private val timeSource: TimeSource,
    // Defaulted only so directly constructed tests keep compiling; Hilt injects the real handle.
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
    private val databaseRestoredEvents: Flow<Unit>? = null,
    private val setCompletionCoordinator: WorkoutSetCompletionCoordinator? = null,
) : ViewModel() {

    @Inject
    constructor(
        loggingRepository: LoggingRepository,
        userPrefsRepository: UserPreferencesRepository,
        trainingProgramRepository: TrainingProgramRepository,
        exerciseRepository: ExerciseRepository,
        programRepository: ProgramRepository,
        targetRepository: MuscleGroupTargetRepository,
        analyticsRepository: AnalyticsRepository,
        workoutRepository: WorkoutRepository,
        pageLoader: WorkoutPageLoader,
        timerManager: TimerManager,
        @Named("ironlog_json") jsonParser: Json,
        @ApplicationContext context: Context,
        @Named("io_dispatcher") ioDispatcher: CoroutineDispatcher,
        @Named("default_dispatcher") defaultDispatcher: CoroutineDispatcher,
        @Named("main_dispatcher") mainDispatcher: CoroutineDispatcher,
        timeSource: TimeSource,
        savedStateHandle: SavedStateHandle,
        backupRepository: BackupRepository,
        setCompletionCoordinator: WorkoutSetCompletionCoordinator,
    ) : this(
        loggingRepository = loggingRepository,
        userPrefsRepository = userPrefsRepository,
        trainingProgramRepository = trainingProgramRepository,
        exerciseRepository = exerciseRepository,
        programRepository = programRepository,
        targetRepository = targetRepository,
        analyticsRepository = analyticsRepository,
        workoutRepository = workoutRepository,
        pageLoader = pageLoader,
        timerManager = timerManager,
        jsonParser = jsonParser,
        context = context,
        ioDispatcher = ioDispatcher,
        defaultDispatcher = defaultDispatcher,
        mainDispatcher = mainDispatcher,
        timeSource = timeSource,
        savedStateHandle = savedStateHandle,
        databaseRestoredEvents = backupRepository.onDatabaseRestored,
        setCompletionCoordinator = setCompletionCoordinator,
    )

    companion object {
        private const val TAG = "IronLog"

        /** Epoch day of the viewed page, so process death does not send the log back to today. */
        private const val KEY_PAGE_DATE = "ws_page_date"
        internal const val KEY_FINISHED_REPORT_EPOCH_DAY = "ws_finished_report_epoch_day"
        private const val KEY_WARMUP_STEPS = "ws_warmup_steps"
    }

    /** Rotation containing the viewed day; scales targets and labels the volume strip. */
    private val _rotationWindow = MutableStateFlow<RotationRange?>(null)

    /** Rotation length for the volume strip; a week when no rotation could be inferred. */
    val rotationLengthDays: StateFlow<Int> = _rotationWindow
        .map { it?.lengthDays ?: RotationCalculator.DEFAULT_LENGTH_DAYS }
        .distinctUntilChanged()
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            RotationCalculator.DEFAULT_LENGTH_DAYS
        )


    private val _reorderChannel =
        Channel<Pair<LocalDate, List<ExerciseOrderUpdate>>>(Channel.UNLIMITED)
    private val tempIdCounter = AtomicLong(-1L)
    private fun nextTempId(): Long = tempIdCounter.getAndDecrement()

    /** Owned by the loader so both sides share one instance. */
    private val caches: PageSupportCaches get() = pageLoader.caches

    // Channels, not SharedFlows: the collector suspends for the snackbar's length and a
    // SharedFlow(extraBufferCapacity = 1) dropped events in that window (incl. "work was NOT saved").
    private val _notesSaved = Channel<String>(Channel.BUFFERED)
    val notesSaved: Flow<String> = _notesSaved.receiveAsFlow()

    private val _dbSyncError = Channel<String>(Channel.BUFFERED)
    val dbSyncError: Flow<String> = _dbSyncError.receiveAsFlow()

    private val _setDeletedEvent = Channel<SetUndoPayload>(Channel.BUFFERED)
    val setDeletedEvent: Flow<SetUndoPayload> = _setDeletedEvent.receiveAsFlow()

    private val _weekAdvancedEvent = MutableSharedFlow<WeekAdvanceUndoPayload>(
        // Replay 0: an advance left behind when the report closed must not offer Undo on the next
        // opening; the extra slot only covers the screen being busy showing a snackbar.
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val weekAdvancedEvent: Flow<WeekAdvanceUndoPayload> = _weekAdvancedEvent.asSharedFlow()

    /** K3-02: the survey save belongs to the ViewModel, so a rotation mid-save cannot strand `isSaving`. */
    private val _surveySaveState = MutableStateFlow(SurveySaveState.IDLE)
    val surveySaveState: StateFlow<SurveySaveState> = _surveySaveState.asStateFlow()

    fun consumeSurveySaveResult() {
        if (_surveySaveState.value != SurveySaveState.SAVING) {
            _surveySaveState.value = SurveySaveState.IDLE
        }
    }

    private val _swapUndoEvent = Channel<SwapUndoPayload>(Channel.BUFFERED)
    val swapUndoEvent: Flow<SwapUndoPayload> = _swapUndoEvent.receiveAsFlow()

    private val _exerciseDeletedEvent = Channel<DeletedExerciseInfo>(Channel.BUFFERED)
    val exerciseDeletedEvent: Flow<DeletedExerciseInfo> = _exerciseDeletedEvent.receiveAsFlow()

    private val _state = MutableStateFlow(
        WorkoutSessionState(
            currentPageDate = savedStateHandle.get<Long>(KEY_PAGE_DATE)
                ?.let(LocalDate::ofEpochDay) ?: today(),
            checkedWarmupStepsByExercise = decodeWarmupSteps(
                savedStateHandle.get<String>(KEY_WARMUP_STEPS)
            )
        )
    )
    private val toggleDbChannel = Channel<suspend () -> Unit>(capacity = Channel.UNLIMITED)
    private val _activeFocusTarget = MutableStateFlow<FocusTarget?>(null)
    val activeFocusTarget: StateFlow<FocusTarget?> = _activeFocusTarget.asStateFlow()
    private val _muscleStats = MutableStateFlow<Map<MuscleGroup, Int>>(emptyMap())
    private val _hiddenMuscleGroups = MutableStateFlow<Set<MuscleGroup>>(emptySet())
    val hiddenMuscleGroups: StateFlow<Set<MuscleGroup>> = _hiddenMuscleGroups.asStateFlow()
    private val _reactiveToday = MutableStateFlow(today())
    val reactiveToday: StateFlow<LocalDate> = _reactiveToday.asStateFlow()

    /** K3-06: the rest length chosen per exercise, read from prefs so the card's menu can mark it. */
    private val _exerciseRestSeconds = MutableStateFlow<Map<Long, Int>>(emptyMap())
    val exerciseRestSeconds: StateFlow<Map<Long, Int>> = _exerciseRestSeconds.asStateFlow()
    private val loadedExerciseRestIds = ConcurrentHashMap.newKeySet<Long>()
    private val allExerciseRestLoaded = AtomicBoolean(false)

    /** The app's calendar day on the injected clock; the rest of the screen reads dates through it. */
    private fun today(): LocalDate = timeSource.today()


    private val _activeInput = MutableStateFlow<ActiveInputTarget?>(null)
    val activeInput: StateFlow<ActiveInputTarget?> = _activeInput.asStateFlow()

    private val _exerciseCardExpanded = MutableStateFlow(false)

    private data class CurrentPageScaffoldProjection(
        val currentPageDate: LocalDate,
        val hasWorkout: Boolean = false,
        val hasExercises: Boolean = false,
        val isCompleted: Boolean = false,
        val dayType: String? = null,
        val loggedSetCount: Int = 0,
        val everySetLogged: Boolean = false,
        val periodization: ProgramPeriodization? = null,
    )

    // Projects only scalar fields of currentPage so edits to other pages or set weights never re-emit.
    val scaffoldUiState: StateFlow<ScaffoldUiState> =
        combine(
            _state.map { s ->
                val page = s.pageCache[s.currentPageDate]
                var loggedCount = 0
                var totalCount = 0
                if (page != null) {
                    for (ex in page.exercises) {
                        for (set in ex.sets) {
                            totalCount++
                            if (set.isCompleted) loggedCount++
                        }
                    }
                }
                CurrentPageScaffoldProjection(
                    currentPageDate = s.currentPageDate,
                    hasWorkout = page?.workout != null,
                    hasExercises = page?.exercises?.isNotEmpty() == true,
                    isCompleted = page?.workout?.isCompleted == true,
                    dayType = page?.workout?.dayType,
                    loggedSetCount = loggedCount,
                    everySetLogged = totalCount > 0 && loggedCount == totalCount,
                    periodization = s.activeProgramPeriodization
                )
            }.distinctUntilChanged(),
            // PSM-12 rides along on the editing stream; both change on the same transition.
            _state.map { it.isEditingCompletedSession to it.isSessionFinished }
                .distinctUntilChanged(),
            _reactiveToday,
            combine(_exerciseCardExpanded, _activeInput.map { it != null }.distinctUntilChanged()) { expanded, numpad ->
                expanded to numpad
            }
        ) { proj, (editing, finished), today, (expanded, numpadOpen) ->
            ScaffoldUiState(
                hasActiveWorkout = proj.hasWorkout && !proj.isCompleted &&
                    proj.hasExercises && !proj.currentPageDate.isAfter(today),
                hasUncompletedWorkout = proj.hasWorkout && !proj.isCompleted,
                activeProgramPeriodization = proj.periodization,
                isCurrentPageCompleted = proj.isCompleted,
                isEditingCompletedSession = editing,
                isSessionFinished = finished,
                currentPageDate = proj.currentPageDate,
                currentPageIsToday = proj.currentPageDate == today,
                // Top bar reads the page's own dayType: today's session is not completed yet.
                currentPageDayType = proj.dayType,
                isExerciseCardExpanded = expanded,
                isNumpadOpen = numpadOpen,
                loggedSetCount = proj.loggedSetCount,
                everySetLogged = proj.everySetLogged
            )
        }.distinctUntilChanged().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ScaffoldUiState()
        )

    fun setExerciseCardExpanded(expanded: Boolean) {
        _exerciseCardExpanded.value = expanded
    }


    private val _muscleVolumes = MutableStateFlow<ImmutableList<MuscleVolume>>(persistentListOf())
    val muscleVolumes: StateFlow<ImmutableList<MuscleVolume>> = _muscleVolumes.asStateFlow()
    private val resolvedBackoffIds = ConcurrentHashMap<BackoffKey, CompletableDeferred<Long>>()
    private val pendingBackoffDeletes = ConcurrentHashMap.newKeySet<BackoffKey>()

    val dayLabelsFlow: StateFlow<ImmutableMap<LocalDate, DayLabel>> =
        _state.map { it.dayLabels }.distinctUntilChanged().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = persistentMapOf()
        )

    val recentSessionsFlow: StateFlow<ImmutableList<PlannedWorkout>> =
        _state.map { it.recentCompletedSessions }.distinctUntilChanged().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = persistentListOf()
        )

    val pageCacheFlow: StateFlow<ImmutableMap<LocalDate, WorkoutPageState>> =
        _state.map { it.pageCache }.distinctUntilChanged().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = persistentMapOf()
        )

    val uiMetaFlow: StateFlow<UiMetaSnapshot> = _state.map { s ->
        uiMetaSnapshotOf(s)
    }.distinctUntilChanged().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = initialUiMetaSnapshot(today())
    )

    val nextUpPreviewFlow: StateFlow<NextUpPreview?> = _state
        .map { it.nextUpPreview }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val exercisePickerStateFlow: StateFlow<ExercisePickerState> = _state.map { s ->
        ExercisePickerState(
            query = s.exercisePickerQuery,
            results = s.exercisePickerResults,
            selectedIds = s.exercisePickerSelected
        )
    }.distinctUntilChanged().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ExercisePickerState()
    )





    fun setEditCompletedSession(enabled: Boolean) {
        val wasEditing = _state.value.isEditingCompletedSession
        _state.update { it.copy(isEditingCompletedSession = enabled) }
        // #128.2: leaving edit mode recomputes what the corrected session earned, then reloads
        // the page so the rows show the new target instead of the pre-edit one.
        if (!enabled && wasEditing) {
            val date = _state.value.currentPageDate
            finish.recalculateTargetsForCompletedWorkout(date) { pages.invalidateCache(date) }
        }
    }

    fun startExerciseRestTimer(seconds: Int) = startRestTimerService(seconds)

    fun setExerciseRestSeconds(exerciseTemplateId: Long, seconds: Int) {
        loadedExerciseRestIds.add(exerciseTemplateId)
        _exerciseRestSeconds.update { it + (exerciseTemplateId to seconds) }
        viewModelScope.launch { userPrefsRepository.setExerciseRestSeconds(exerciseTemplateId, seconds) }
    }

    /** Observes all per-exercise rest overrides in one flow so DataStore is not queried per exercise. */
    private fun observeExerciseRestSeconds() {
        viewModelScope.launch {
            userPrefsRepository.observeAllExerciseRestSeconds()
                .catch { e -> Log.e(TAG, "Failed to observe exercise rest seconds", e) }
                .collect { allRestSeconds ->
                    allExerciseRestLoaded.set(true)
                    loadedExerciseRestIds.addAll(allRestSeconds.keys)
                    _exerciseRestSeconds.value = allRestSeconds
                }
        }
    }

    /** Starter ét nedtælling; den gemte standardhvile bliver i Settings (LOGIC-007). */
    fun startRestTimer(seconds: Int) {
        startRestTimerService(seconds)
    }

    private fun startRestTimerService(seconds: Int) {
        timerManager.startTimer(seconds)
        startOrRefreshTimerService(seconds = seconds, date = _state.value.currentPageDate)
    }

    private fun refreshRestTimerNextSet(date: LocalDate) {
        val remaining = timerManager.timerState.value.secondsRemaining
        if (remaining > 0 && timerManager.timerState.value.isRunning) {
            startOrRefreshTimerService(seconds = remaining, date = date)
        }
    }

    private fun startOrRefreshTimerService(seconds: Int, date: LocalDate) {
        val focus = _activeFocusTarget.value
        val nextSet = focus?.let { target ->
            _state.value.pageCache[date]
                ?.exercises
                ?.firstOrNull { it.exercise.id == target.exerciseId }
                ?.let { exercise ->
                    exercise.sets.firstOrNull { it.setNumber == target.setNumber && !it.isCompleted }
                        ?.let { exercise to it }
                }
        }
        val intent = Intent(context, WorkoutTimerService::class.java).apply {
            action = "ACTION_START"
            putExtra("SECONDS", seconds)
            nextSet?.let { (exercise, set) ->
                exercise.template?.name?.let { putExtra(WorkoutTimerService.EXTRA_EXERCISE, it) }
                putExtra(WorkoutTimerService.EXTRA_SET_NUMBER, set.setNumber)
                putExtra(
                    WorkoutTimerService.EXTRA_IS_BACKOFF,
                    ProgressionEngine.producesBackoffs(exercise.progressionStrategy)
                )
                // Samme kg som rækken viser: et planlagt sæt kan have weight 0.0 og suggestedWeight
                // som pladsholder (WorkoutSetRowComponents.weightTapText), ellers stod der "0 × 8".
                putExtra(
                    WorkoutTimerService.EXTRA_WEIGHT_KG,
                    set.weight.takeIf { it > 0.0 } ?: exercise.suggestedWeight ?: 0.0
                )
                putExtra(WorkoutTimerService.EXTRA_REPS, set.reps)
                set.rpe?.let { putExtra(WorkoutTimerService.EXTRA_RPE, it) }
                if (set.id > 0L) {
                    putExtra(WorkoutTimerService.EXTRA_SET_ID, set.id)
                }
                putExtra(WorkoutTimerService.EXTRA_WORKOUT_EPOCH_DAY, date.toEpochDay())
                PlateCalculator.barWeightFor(exercise.template?.equipment, exercise.template?.startingWeightKg)
                    ?.let { putExtra(WorkoutTimerService.EXTRA_BAR_WEIGHT_KG, it) }
            }
        }
        runCatching { context.startForegroundService(intent) }
            .onFailure { Log.w(TAG, "Starting the timer service failed", it) }
    }

    val state: StateFlow<WorkoutSessionState> = _state.asStateFlow()

    private val toggleMutex = Mutex()

    private val pages = WorkoutSessionPages(
        state = _state, scope = viewModelScope, ioDispatcher = ioDispatcher,
        defaultDispatcher = defaultDispatcher, pageLoader = pageLoader,
        analyticsRepository = analyticsRepository, reactiveToday = _reactiveToday,
        today = ::today, resolvedBackoffIds = resolvedBackoffIds,
        pendingBackoffDeletes = pendingBackoffDeletes,
        toggleDbChannel = toggleDbChannel,
    )

    private val sets = WorkoutSessionSets(
        state = _state, activeInput = _activeInput, activeFocusTarget = _activeFocusTarget,
        scope = viewModelScope,
        loggingRepository = loggingRepository, pageLoader = pageLoader,
        toggleMutex = toggleMutex, toggleDbChannel = toggleDbChannel,
        resolvedBackoffIds = resolvedBackoffIds, pendingBackoffDeletes = pendingBackoffDeletes,
        dbSyncError = _dbSyncError, setDeletedEvent = _setDeletedEvent,
        nextTempId = ::nextTempId, invalidateCache = ::invalidateCache,
        evictOtherPagesAndResetPrCache = pages::evictOtherPagesAndResetPrCache,
        clearSessionStart = {
            viewModelScope.launch(ioDispatcher) { userPrefsRepository.clearSessionStart() }
        },
    )

    private val toggle = WorkoutSessionToggle(
        state = _state, activeInput = _activeInput, activeFocusTarget = _activeFocusTarget,
        scope = viewModelScope, ioDispatcher = ioDispatcher,
        userPrefsRepository = userPrefsRepository, loggingRepository = loggingRepository,
        timerManager = timerManager, context = context,
        toggleMutex = toggleMutex, toggleDbChannel = toggleDbChannel,
        resolvedBackoffIds = resolvedBackoffIds, pendingBackoffDeletes = pendingBackoffDeletes,
        invalidateCache = ::invalidateCache, dbSyncError = _dbSyncError,
        sets = sets, startRestTimer = { seconds -> startRestTimer(seconds) },
        startExerciseRestTimer = ::startExerciseRestTimer, timeSource = timeSource,
        nextTempId = ::nextTempId,
        evictOtherPagesAndResetPrCache = pages::evictOtherPagesAndResetPrCache,
        exerciseRestSeconds = exerciseRestSeconds,
        loadedExerciseRestIds = loadedExerciseRestIds,
        allExerciseRestLoaded = allExerciseRestLoaded::get,
        coordinator = setCompletionCoordinator,
        onNextSetIdsResolved = ::refreshRestTimerNextSet,
    )

    private val exercises = WorkoutSessionExercises(
        state = _state, scope = viewModelScope, ioDispatcher = ioDispatcher,
        loggingRepository = loggingRepository, exerciseRepository = exerciseRepository,
        trainingProgramRepository = trainingProgramRepository, pageLoader = pageLoader,
        reorderChannel = _reorderChannel, dbSyncError = _dbSyncError,
        swapUndoEvent = _swapUndoEvent, nextTempId = ::nextTempId, pages = pages,
        resolvedBackoffIds = resolvedBackoffIds, defaultDispatcher = defaultDispatcher,
        activeInput = _activeInput, activeFocusTarget = _activeFocusTarget,
        toggleDbChannel = toggleDbChannel,
        drainToggleDbChannel = toggle::drainToggleDbChannel,
    )

    private val workout = WorkoutSessionWorkout(
        state = _state, scope = viewModelScope, ioDispatcher = ioDispatcher, context = context,
        loggingRepository = loggingRepository, userPrefsRepository = userPrefsRepository,
        programRepository = programRepository, notesSaved = _notesSaved,
        dbSyncError = _dbSyncError, weekAdvancedEvent = _weekAdvancedEvent, pages = pages,
        activeInput = _activeInput, activeFocusTarget = _activeFocusTarget,
        drainToggleDbChannel = toggle::drainToggleDbChannel,
        exerciseRepository = exerciseRepository,
        caches = caches,
    )

    private val input = WorkoutSessionInput(
        state = _state, activeInput = _activeInput, pageLoader = pageLoader, sets = sets,
    )

    private val finish = WorkoutSessionFinish(
        state = _state, scope = viewModelScope, ioDispatcher = ioDispatcher,
        defaultDispatcher = defaultDispatcher, pageLoader = pageLoader,
        loggingRepository = loggingRepository, userPrefsRepository = userPrefsRepository,
        workoutRepository = workoutRepository, programRepository = programRepository,
        trainingProgramRepository = trainingProgramRepository, jsonParser = jsonParser,
        toggle = toggle, timeSource = timeSource, surveySaveState = _surveySaveState,
        onSessionFinishedSaved = { finishedDate ->
            savedStateHandle[KEY_FINISHED_REPORT_EPOCH_DAY] = finishedDate.toEpochDay()
        }
    )

    private val observers = WorkoutSessionObservers(
        state = _state, scope = viewModelScope, ioDispatcher = ioDispatcher,
        defaultDispatcher = defaultDispatcher, mainDispatcher = mainDispatcher,
        timeSource = timeSource, today = ::today, refreshToday = ::refreshToday,
        loggingRepository = loggingRepository, userPrefsRepository = userPrefsRepository,
        trainingProgramRepository = trainingProgramRepository, targetRepository = targetRepository,
        analyticsRepository = analyticsRepository, finish = finish, pages = pages,
        toggleDbChannel = toggleDbChannel, reorderChannel = _reorderChannel,
        dbSyncError = _dbSyncError, rotationWindow = _rotationWindow, muscleStats = _muscleStats,
        muscleVolumes = _muscleVolumes, hiddenMuscleGroups = _hiddenMuscleGroups,
        reactiveToday = _reactiveToday,
        onRolloverPageDate = { previousDate, newDate ->
            if (_activeInput.value != null) input.commitActiveInput(previousDate)
            _activeFocusTarget.value = null
            savedStateHandle[KEY_PAGE_DATE] = newDate.toEpochDay()
        },
        exerciseRepository = exerciseRepository,
        databaseRestoredEvents = databaseRestoredEvents,
        onDatabaseRestored = ::handleDatabaseRestored,
    )

    init {

        observeFocusSeed()
        observeExerciseRestSeconds()
        observers.start()
        restoreFinishedReportIfSaved()
        setCompletionCoordinator?.let { coordinator ->
            viewModelScope.launch {
                coordinator.cacheInvalidations.collect { invalidatedDate ->
                    invalidateCache(invalidatedDate)
                }
            }
        }
    }


    override fun onCleared() {
        super.onCleared()
        toggleDbChannel.close()
        _reorderChannel.close()
        _notesSaved.close()
        _dbSyncError.close()
        _setDeletedEvent.close()
        _swapUndoEvent.close()
        _exerciseDeletedEvent.close()
    }

    fun toggleMuscleVisibility(muscle: MuscleGroup) {
        viewModelScope.launch { userPrefsRepository.toggleMuscleVisibility(muscle) }
    }

    fun setHiddenMuscleGroups(hidden: Set<MuscleGroup>) {
        viewModelScope.launch { userPrefsRepository.setHiddenMuscleGroups(hidden) }
    }


    fun setCurrentPageDate(date: LocalDate) {
        // An open numpad belongs to the page being left: commit it there before the page changes.
        if (_activeInput.value != null) input.commitActiveInput(_state.value.currentPageDate)
        val oldWeek = _state.value.currentPageDate.with(DayOfWeek.MONDAY)
        val newWeek = date.with(DayOfWeek.MONDAY)
        savedStateHandle[KEY_PAGE_DATE] = date.toEpochDay()
        _state.update { it.copy(currentPageDate = date, isEditingCompletedSession = false) }
        // The outgoing page's target does not describe this one. Clearing it first also means
        // a page that is not cached yet leaves the marker off rather than pointing at
        // yesterday's exercise; observeFocusSeed picks it up when the rows arrive.
        _activeFocusTarget.value = null
        seedFocusTarget(date)
        if (oldWeek != newWeek) {
            viewModelScope.launch {
                val weekDays = (0..6).map { newWeek.plusDays(it.toLong()) }
                preloadDates(weekDays.toSet())
            }
        }
    }

    fun openTargetEditor() {
        _state.update { it.copy(showTargetEditor = true) }
    }

    fun closeTargetEditor() {
        _state.update { it.copy(showTargetEditor = false) }
    }

    fun saveMuscleGroupTargets(targets: Map<MuscleGroup, Int>) {
        viewModelScope.launch {
            try {
                targetRepository.saveTargets(targets)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save targets", e)
                // B4, and this one has already happened. CLAUDE.md rule 21: "Save All appeared to
                // work and did not — the values were still the old ones when the sheet was
                // reopened much later." A silent catch is exactly how that presents.
                _dbSyncError.trySend("Targets not saved — reopen and try again")
            }
        }
    }

    fun onContextAdd() = input.onContextAdd()

    fun onContextSub() = input.onContextSub()

    fun onNumpadNext(date: LocalDate) {
        // Owner #76/#78: Next on RPE is the log action — never a second log of a set already logged or future date.
        val setToLog = input.onNumpadNext(date) ?: return
        if (date.isAfter(today())) return
        val page = _state.value.pageCache[date]
        val alreadyLogged = page != null && page.exercises.any { ex ->
            ex.sets.any { it.id == setToLog && it.isCompleted }
        }
        if (!alreadyLogged) toggleSetCompleted(setToLog, isCompleted = true, date = date)
    }

    /** AP-13: primary corner action "Log ✓" commits the field and logs the set in one tap. */
    fun logActiveSetAndCommit(date: LocalDate) {
        val target = _activeInput.value ?: return
        input.commitActiveInput(date)
        if (date.isAfter(today())) return
        val page = _state.value.pageCache[date]
        val alreadyLogged = page != null && page.exercises.any { ex ->
            ex.sets.any { it.id == target.setId && it.isCompleted }
        }
        if (!alreadyLogged) toggleSetCompleted(target.setId, isCompleted = true, date = date)
    }

    /** AP-13: 1-tap fill from previous session micro-line without auto-completing the set. */
    fun copyPreviousSetToRow(setId: Long, prev: PreviousSetUi, date: LocalDate) {
        updateSetAtomically(setId, prev.weight, prev.reps, prev.rpe, date)
    }

    /** AP-38 Alt A: session-scoped warm-up checklist persisted in SavedStateHandle (0 DB writes). */
    fun toggleWarmupStep(plannedExerciseId: Long, stepNumber: Int) {
        _state.update { current ->
            val existing = current.checkedWarmupStepsByExercise[plannedExerciseId] ?: persistentSetOf()
            val updatedSteps = if (stepNumber in existing) {
                (existing - stepNumber).toImmutableSet()
            } else {
                (existing + stepNumber).toImmutableSet()
            }
            val updatedMap = if (updatedSteps.isEmpty()) {
                (current.checkedWarmupStepsByExercise - plannedExerciseId).toImmutableMap()
            } else {
                (current.checkedWarmupStepsByExercise + (plannedExerciseId to updatedSteps)).toImmutableMap()
            }
            savedStateHandle[KEY_WARMUP_STEPS] = encodeWarmupSteps(updatedMap)
            current.copy(checkedWarmupStepsByExercise = updatedMap)
        }
    }

    fun onNumpadKey(key: String) = input.onNumpadKey(key)

    fun commitActiveInput(date: LocalDate) = input.commitActiveInput(date)

    /** LOGIC-026: ON_STOP is the last callback before the process can be killed, so the typed value lands there. */
    fun onScreenStopped() = input.commitActiveInput(_state.value.currentPageDate)

    internal fun firstIncompleteTarget(page: WorkoutPageState): FocusTarget? =
        firstIncompleteTargetOf(page)

    private fun seedFocusTarget(date: LocalDate) {
        val page = _state.value.pageCache[date] ?: return
        if (page.isLoading && page.exercises.isEmpty()) return
        _activeFocusTarget.value = firstIncompleteTarget(page)
    }

    /** LX10: re-seeds whenever the target no longer names an open set (un-tick, swap, undo delete), not only on null.
     *  A target that still names an open set is left as is, so ticking set 2 first keeps moving forward. */
    private fun observeFocusSeed() {
        viewModelScope.launch {
            _state
                .map { s -> s.currentPageDate to s.pageCache[s.currentPageDate] }
                .distinctUntilChanged()
                .collect { (date, page) ->
                    if (page == null) return@collect
                    if (_activeFocusTarget.value?.stillOpenOn(page) != true) seedFocusTarget(date)
                }
        }
    }

    fun onNumpadKeyPress(key: String) = input.onNumpadKeyPress(key)

    fun onNumpadBackspace() = input.onNumpadBackspace()

    fun onNextInputRequested(date: LocalDate) = input.onNextInputRequested(date)

    fun clearActiveInput() = input.clearActiveInput()

    fun setActiveInput(exerciseId: Long, setId: Long, type: AdjustType, initialValue: String) =
        input.setActiveInput(exerciseId, setId, type, initialValue)

    fun clearExercisePickerSelection() = exercises.clearExercisePickerSelection()

    fun loadRecentCompletedSessions() = finish.loadRecentCompletedSessions()

    fun clearRecentCompletedSessions() = finish.clearRecentCompletedSessions()

    fun adjustActiveValueByStep(step: Double) = input.adjustActiveValueByStep(step)

    private val _scrollToToday = MutableSharedFlow<Unit>()
    val scrollToToday: SharedFlow<Unit> = _scrollToToday.asSharedFlow()
    private val _scrollToDate = MutableSharedFlow<LocalDate>(extraBufferCapacity = 1)
    val scrollToDate: SharedFlow<LocalDate> = _scrollToDate.asSharedFlow()
    fun requestScrollToToday() {
        viewModelScope.launch { _scrollToToday.emit(Unit) }
    }
    fun requestScrollToDate(date: LocalDate) {
        _scrollToDate.tryEmit(date)
    }

    fun updateSetAtomically(
        setId: Long, weight: Double, reps: Int, rpe: Float?, date: LocalDate
    ) = sets.updateSetAtomically(setId, weight, reps, rpe, date)

    fun dismissSessionSummary() {
        savedStateHandle.remove<Long>(KEY_FINISHED_REPORT_EPOCH_DAY)
        _state.update {
            it.copy(
                isSessionFinished = false,
                isHistoricalSummary = false,
                completedReportWorkout = null,
                sessionSummary = null,
                nextSessionTargets = persistentListOf()
            )
        }
    }

    /** AP-25: read-only replay of a completed workout report without mutating progression or periodization. */
    fun openWorkoutSummary(workoutId: Long) {
        viewModelScope.launch {
            try {
                val report = loggingRepository.getCompletedWorkoutReport(workoutId) ?: return@launch
                savedStateHandle[KEY_FINISHED_REPORT_EPOCH_DAY] = report.workout.scheduledDate.toEpochDay()
                _state.update {
                    it.copy(
                        isSessionFinished = true,
                        isHistoricalSummary = true,
                        completedReportWorkout = report.workout,
                        sessionSummary = report.summary,
                        nextSessionTargets = persistentListOf()
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "openWorkoutSummary failed", e)
            }
        }
    }

    private fun restoreFinishedReportIfSaved() {
        val epochDay = savedStateHandle.get<Long>(KEY_FINISHED_REPORT_EPOCH_DAY) ?: return
        if (_state.value.sessionSummary != null) return
        val reportDate = LocalDate.ofEpochDay(epochDay)
        viewModelScope.launch {
            try {
                val workout = loggingRepository.getWorkoutByDate(reportDate)
                    ?.takeIf { it.isCompleted } ?: run {
                    savedStateHandle.remove<Long>(KEY_FINISHED_REPORT_EPOCH_DAY)
                    return@launch
                }
                val report = loggingRepository.getCompletedWorkoutReport(workout.id) ?: return@launch
                if (_state.value.sessionSummary != null) return@launch
                _state.update {
                    it.copy(
                        isSessionFinished = true,
                        isHistoricalSummary = report.hasNewerSessions || reportDate != today(),
                        completedReportWorkout = report.workout,
                        sessionSummary = report.summary,
                        nextSessionTargets = persistentListOf()
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "restoreFinishedReportIfSaved failed", e)
            }
        }
    }

    private fun handleDatabaseRestored() {
        val visibleDates = getCurrentVisibleDates()
        caches.clearTemplates()
        caches.clearPersonalRecords()
        refreshCalendarDates()
        pages.dropPagesOutside(visibleDates)
        visibleDates.forEach { date -> invalidateCache(date, visibleDates) }
    }








    fun addSet(plannedExerciseId: Long, date: LocalDate) = sets.addSet(plannedExerciseId, date)


    fun deleteSetWithUndo(setId: Long, date: LocalDate) = sets.deleteSetWithUndo(setId, date)

    fun undoSetDelete(payload: SetUndoPayload) = sets.undoSetDelete(payload)

    fun onDeleteSet(setId: Long, date: LocalDate) = sets.onDeleteSet(setId, date)

    fun refreshToday() {
        val realToday = today()
        if (_reactiveToday.value != realToday) {
            _reactiveToday.value = realToday
        }
    }

    fun onResume() {
        refreshToday()
        viewModelScope.launch(ioDispatcher) {
            try {
                toggle.drainToggleDbChannel()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "onResume drain failed; cached pages left untouched", e)
                return@launch
            }
            refreshCalendarDates()
            val sessionStart = userPrefsRepository.getSessionStart().first()
            val sixHoursInMs = 6 * 60 * 60 * 1000L
            val restoredTime = if (sessionStart != null &&
                timeSource.wallClockMs() - sessionStart.first < sixHoursInMs &&
                sessionStart.second >= today().minusDays(1)
            ) {
                sessionStart.first
            } else {
                0L
            }
            _state.update { it.copy(sessionStartTime = restoredTime) }

            val visibleDates = getCurrentVisibleDates()
            pages.dropPagesOutside(visibleDates)
            // Library edits, AI patches and restores land in the DB without touching these.
            caches.clearTemplates()
            caches.clearPersonalRecords()
            visibleDates.forEach { date -> invalidateCache(date, visibleDates) }
        }
    }

    private fun refreshCalendarDates() {
        pages.refreshCalendarDates()
    }










    fun toggleSetCompleted(setId: Long, isCompleted: Boolean, date: LocalDate) {
        // The field may hold a typed, uncommitted value; tick must log that number, not the old one.
        if (_activeInput.value?.setId == setId) input.commitActiveInput(date)
        toggle.toggleSetCompleted(setId, isCompleted, date)
    }





    /** Clears the error once shown, so it neither re-fires on recomposition nor outlives a later success. */
    fun clearError() {
        if (_state.value.errorMessage != null) _state.update { it.copy(errorMessage = null) }
    }

    fun dismissUndoSnackbar(exerciseId: Long? = null, date: LocalDate? = null) =
        exercises.dismissUndoSnackbar(exerciseId, date)



    fun openSurvey() = finish.openSurvey()

    fun closeSurvey() = finish.closeSurvey()

    fun loadAllTemplateDays() = finish.loadAllTemplateDays()

    fun finishWorkout(
        date: LocalDate,
        sleep: Int?,
        stress: Int?,
        fatigueRating: Float?,
        bodyweightKg: Double? = null
    ) {
        finish.finishWorkout(date, sleep, stress, fatigueRating, bodyweightKg)
        NextWorkoutWidget.requestUpdate(context)
        if (bodyweightKg != null) {
            BodyweightTrendWidget.requestUpdate(context)
        }
    }

    suspend fun getPreviousNotesForExercise(templateExerciseId: Long, date: LocalDate): List<Pair<String, String>> =
        workout.getPreviousNotesForExercise(templateExerciseId, date)

    fun updateExerciseNotes(plannedExerciseId: Long, notes: String?, date: LocalDate) =
        workout.updateExerciseNotes(plannedExerciseId, notes, date)

    fun updatePinnedExerciseNotes(templateExerciseId: Long, notes: String?, date: LocalDate) =
        workout.updatePinnedExerciseNotes(templateExerciseId, notes, date)

    fun requestCreateWorkoutFromTemplate(
        templateDayId: Long, date: LocalDate, forceOverwrite: Boolean = false
    ) = workout.requestCreateWorkoutFromTemplate(templateDayId, date, forceOverwrite)

    fun confirmOverwriteWorkout() = workout.confirmOverwriteWorkout()

    fun cancelOverwriteWorkout() = workout.cancelOverwriteWorkout()

    fun copyWorkoutFromDate(
        sourceDate: LocalDate,
        targetDate: LocalDate,
        forceOverwrite: Boolean = false
    ) = workout.copyWorkoutFromDate(sourceDate, targetDate, forceOverwrite)

    fun confirmCopyOverwrite() = workout.confirmCopyOverwrite()

    fun cancelCopyOverwrite() = workout.cancelCopyOverwrite()

    fun deleteWorkout(date: LocalDate) = workout.deleteWorkout(date)

    fun exportSessionData(date: LocalDate = _state.value.currentPageDate) =
        workout.exportSessionData(date)

    fun advanceToNextWeek() = workout.advanceToNextWeek()

    fun undoAdvanceWeek(payload: WeekAdvanceUndoPayload) = workout.undoAdvanceWeek(payload)

    fun preloadDates(visibleDates: Set<LocalDate>) = pages.preloadDates(visibleDates)

    fun addExercisesToWorkout(exerciseIds: List<Long>, date: LocalDate) =
        exercises.addExercisesToWorkout(exerciseIds, date)

    fun loadExercisesForPicker() = exercises.loadExercisesForPicker()

    fun reorderExercises(exercises: List<ExerciseWithSets>, date: LocalDate) =
        this.exercises.reorderExercises(exercises, date)

    fun filterExercisePicker(query: String) = exercises.filterExercisePicker(query)

    fun toggleExercisePicker(id: Long) = exercises.toggleExercisePicker(id)

    fun selectSingleExercisePicker(id: Long) = exercises.selectSingleExercisePicker(id)

    fun buildSessionFromScratch(date: LocalDate) = exercises.buildSessionFromScratch(date)

    fun confirmSwapFromLibrary(plannedExerciseId: Long, newTemplateId: Long, date: LocalDate) =
        exercises.confirmSwapFromLibrary(plannedExerciseId, newTemplateId, date)

    fun undoSwap(payload: SwapUndoPayload) = exercises.undoSwap(payload)

    fun deleteExercise(plannedExerciseId: Long, date: LocalDate) {
        val pageExercises = _state.value.pageCache[date]?.exercises.orEmpty()
        val index = pageExercises.indexOfFirst { it.exercise.id == plannedExerciseId }
        _exerciseDeletedEvent.trySend(
            DeletedExerciseInfo(
                exercise = pageExercises.getOrNull(index),
                index = index,
                date = date,
                plannedExerciseId = plannedExerciseId
            )
        )
        exercises.deleteExercise(plannedExerciseId, date)
    }

    fun undoDeleteExercise(exerciseId: Long? = null, date: LocalDate? = null) =
        exercises.undoDeleteExercise(exerciseId, date)

    private fun invalidateCache(
        date: LocalDate, visibleDates: Set<LocalDate> = getCurrentVisibleDates()
    ) = pages.invalidateCache(date, visibleDates)

    private fun getCurrentVisibleDates(): Set<LocalDate> = pages.getCurrentVisibleDates()
}

private fun encodeWarmupSteps(map: ImmutableMap<Long, ImmutableSet<Int>>): String =
    map.entries.joinToString(";") { (id, steps) -> "$id:${steps.sorted().joinToString(",")}" }

private fun decodeWarmupSteps(raw: String?): ImmutableMap<Long, ImmutableSet<Int>> {
    if (raw.isNullOrBlank()) return persistentMapOf()
    val result = mutableMapOf<Long, ImmutableSet<Int>>()
    raw.split(";").forEach { entry ->
        val exId = entry.substringBefore(':').toLongOrNull() ?: return@forEach
        val steps = entry.substringAfter(':', "")
            .split(",")
            .mapNotNull { it.toIntOrNull() }
            .toImmutableSet()
        if (steps.isNotEmpty()) result[exId] = steps
    }
    return result.toImmutableMap()
}
