package com.example.mymenuapp.ui.screens.training.log

import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.local.ExerciseOrderUpdate
import com.example.mymenuapp.data.models.DayLabel
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.LoggingRepository.CreateSessionResult
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.data.repository.WorkoutRepository
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.RotationCalculator
import com.example.mymenuapp.domain.RotationRange
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.TimerManager
import com.example.mymenuapp.domain.volume.RotationFactor
import com.example.mymenuapp.services.WorkoutTimerService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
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
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Named
import kotlin.coroutines.cancellation.CancellationException

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class WorkoutSessionViewModel @Inject constructor(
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
) : ViewModel() {

    companion object {
        private const val TAG = "IronLog"

        /** Enough history behind the viewed day to find its rotation boundary. */
        private const val ROTATION_LOOKBACK_DAYS = 90L

        /** Epoch day of the viewed page, so process death does not send the log back to today. */
        private const val KEY_PAGE_DATE = "ws_page_date"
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

    private val _state = MutableStateFlow(
        WorkoutSessionState(
            isLoading = true,
            currentPageDate = savedStateHandle.get<Long>(KEY_PAGE_DATE)
                ?.let(LocalDate::ofEpochDay) ?: today()
        )
    )
    private val loadGenerations = ConcurrentHashMap<LocalDate, AtomicLong>()
    private val toggleDbChannel = Channel<suspend () -> Unit>(capacity = Channel.UNLIMITED)
    private val _activeFocusTarget = MutableStateFlow<FocusTarget?>(null)
    val activeFocusTarget: StateFlow<FocusTarget?> = _activeFocusTarget.asStateFlow()
    private val _muscleStats = MutableStateFlow<Map<MuscleGroup, Int>>(emptyMap())
    private val _hiddenMuscleGroups = MutableStateFlow<Set<MuscleGroup>>(emptySet())
    val hiddenMuscleGroups: StateFlow<Set<MuscleGroup>> = _hiddenMuscleGroups.asStateFlow()
    private val _reactiveToday = MutableStateFlow(today())
    val reactiveToday: StateFlow<LocalDate> = _reactiveToday.asStateFlow()

    /** The app's calendar day on the injected clock; the rest of the screen reads dates through it. */
    private fun today(): LocalDate =
        Instant.ofEpochMilli(timeSource.wallClockMs())
            .atZone(ZoneId.systemDefault())
            .toLocalDate()

    suspend fun getPreviousNotesForExercise(templateExerciseId: Long, date: LocalDate): List<Pair<String, String>> {
        return withContext(ioDispatcher) {
            try {
                loggingRepository.getPreviousNotesForExercise(templateExerciseId, date)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to fetch previous notes for exercise $templateExerciseId", e)
                emptyList<Pair<String, String>>()
            }
        }
    }
    fun updateExerciseNotes(plannedExerciseId: Long, notes: String?, date: LocalDate) {
        val normalized = notes?.takeIf { it.isNotBlank() }
        _state.update { current ->
            val page = current.pageCache[date] ?: return@update current
            val persistentList = page.exercises as PersistentList<ExerciseWithSets>
            val updatedExercises = persistentList.map { ex ->
                if (ex.exercise.id != plannedExerciseId) ex
                else ex.copy(exercise = ex.exercise.copy(notes = normalized))
            }.toImmutableList()
            val persistentCache = current.pageCache as PersistentMap<LocalDate, WorkoutPageState>
            current.copy(pageCache = persistentCache.put(date, page.copy(exercises = updatedExercises)))
        }
        viewModelScope.launch {
            try {
                loggingRepository.updateExerciseNotes(plannedExerciseId, normalized)
                // Emit only on successful persist (catch path = no feedback; the
                // invalidateCache rollback already removes the optimistic note).
                val name = _state.value.pageCache[date]
                    ?.exercises
                    ?.firstOrNull { it.exercise.id == plannedExerciseId }
                    ?.template?.name
                val msg = if (normalized == null) {
                    "Note cleared"
                } else {
                    "Note saved${name?.let { " to $it" } ?: ""}"
                }
                _notesSaved.trySend(msg)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to persist exercise notes", e)
                // B4. Success emits "Note saved"; failure used to emit nothing at all, so a lost
                // note was indistinguishable from a note the lifter forgot to confirm. They had
                // typed it, closed the sheet, and it was gone.
                _dbSyncError.trySend("Note not saved — try again")
                invalidateCache(date)
            }
        }
    }

    private val _exerciseCardExpanded = MutableStateFlow(false)

    // Third stream, so editing changes re-emit the scaffold state.
    val scaffoldUiState: StateFlow<ScaffoldUiState> =
        combine(
            _state.map { it.currentPageDate }.distinctUntilChanged(),
            _state.map { it.pageCache to it.activeProgramPeriodization }
                .distinctUntilChanged(),
            // PSM-12 rides along on the editing stream; both change on the same transition.
            _state.map { it.isEditingCompletedSession to it.isSessionFinished }
                .distinctUntilChanged(),
            _reactiveToday,
            _exerciseCardExpanded
        ) { currentPageDate, (cache, periodization), (editing, finished), today, expanded ->
            val page = cache[currentPageDate]
            ScaffoldUiState(
                hasActiveWorkout = page != null && page.workout != null &&
                    !page.workout.isCompleted && page.exercises.isNotEmpty() &&
                    !currentPageDate.isAfter(today),
                activeProgramPeriodization = periodization,
                isCurrentPageCompleted = page?.workout?.isCompleted == true,
                isEditingCompletedSession = editing,
                isSessionFinished = finished,
                currentPageDate = currentPageDate,
                currentPageIsToday = currentPageDate == today,
                // Top bar reads the page's own dayType: today's session is not completed yet.
                currentPageDayType = page?.workout?.dayType,
                isExerciseCardExpanded = expanded
            )
        }.distinctUntilChanged().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ScaffoldUiState()
        )

    fun setExerciseCardExpanded(expanded: Boolean) {
        _exerciseCardExpanded.value = expanded
    }

    private var deleteExerciseJob: Job? = null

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

    private fun getVolumeMultiplier(): Float =
        _state.value.activeProgramPeriodization?.weekConfig?.volumeMultiplier ?: 1.0f

    fun requestCreateWorkoutFromTemplate(
        templateDayId: Long, date: LocalDate, forceOverwrite: Boolean = false
    ) {
        viewModelScope.launch {
            when (val result =
                loggingRepository.createSessionFromTemplate(
                    templateDayId, date, forceOverwrite, getVolumeMultiplier()
                )) {
                is CreateSessionResult.Success -> {
                    invalidateCache(date)

                }

                is CreateSessionResult.Conflict -> _state.update {
                    it.copy(
                        pendingTemplateDayId = templateDayId,
                        pendingTemplateDate = date,
                        showTemplateOverwriteDialog = true
                    )
                }
            }
        }
    }

    fun confirmOverwriteWorkout() {
        val dayId = _state.value.pendingTemplateDayId ?: return
        val date = _state.value.pendingTemplateDate ?: return
        _state.update { it.copy(showTemplateOverwriteDialog = false) }
        viewModelScope.launch {
            loggingRepository.createSessionFromTemplate(
                dayId, date, forceOverwrite = true, volumeMultiplier = getVolumeMultiplier()
            )

            invalidateCache(date)
        }
    }

    fun cancelOverwriteWorkout() {
        _state.update {
            it.copy(
                pendingTemplateDayId = null,
                pendingTemplateDate = null,
                showTemplateOverwriteDialog = false
            )
        }
    }

    fun setEditCompletedSession(enabled: Boolean) {
        _state.update { it.copy(isEditingCompletedSession = enabled) }
    }

    fun startRestTimer(seconds: Int) {
        _state.update { it.copy(restTimerDuration = seconds) }
        // The bar's preset also sets the persisted default (AC3/AC4), shared with the settings screen.
        viewModelScope.launch { userPrefsRepository.setRestTimerSeconds(seconds) }
        timerManager.startTimer(seconds)
        val focus = _activeFocusTarget.value
        val nextSet = focus?.let { target ->
            _state.value.pageCache[_state.value.currentPageDate]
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
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
        else context.startService(intent)
    }

    val state: StateFlow<WorkoutSessionState> = _state.asStateFlow()

    private val pageJobs = ConcurrentHashMap<LocalDate, Job>()

    private val _activeInput = MutableStateFlow<ActiveInputTarget?>(null)
    val activeInput: StateFlow<ActiveInputTarget?> = _activeInput.asStateFlow()

    private val toggleMutex = Mutex()

    private val sets = WorkoutSessionSets(
        state = _state, activeInput = _activeInput, activeFocusTarget = _activeFocusTarget,
        scope = viewModelScope, ioDispatcher = ioDispatcher,
        loggingRepository = loggingRepository, pageLoader = pageLoader,
        toggleMutex = toggleMutex, toggleDbChannel = toggleDbChannel,
        resolvedBackoffIds = resolvedBackoffIds, pendingBackoffDeletes = pendingBackoffDeletes,
        dbSyncError = _dbSyncError, setDeletedEvent = _setDeletedEvent,
        nextTempId = ::nextTempId, invalidateCache = ::invalidateCache,
    )

    private val toggle = WorkoutSessionToggle(
        state = _state, activeInput = _activeInput, activeFocusTarget = _activeFocusTarget,
        scope = viewModelScope, ioDispatcher = ioDispatcher,
        userPrefsRepository = userPrefsRepository, loggingRepository = loggingRepository,
        timerManager = timerManager, context = context,
        toggleMutex = toggleMutex, toggleDbChannel = toggleDbChannel,
        resolvedBackoffIds = resolvedBackoffIds, pendingBackoffDeletes = pendingBackoffDeletes,
        invalidateCache = ::invalidateCache, dbSyncError = _dbSyncError,
        sets = sets, startRestTimer = ::startRestTimer, timeSource = timeSource,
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
        toggle = toggle, timeSource = timeSource,
    )

    init {

        observeFocusSeed()

        viewModelScope.launch(ioDispatcher) {
            try {
                for (dbAction in toggleDbChannel) {
                    try {
                        dbAction.invoke()
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        Log.e(TAG, "DB action failed, triggering rollback", e)
                        _dbSyncError.trySend("Failed to save changes")
                        withContext(mainDispatcher) {
                            _state.value.pageCache.keys.toList().forEach { date ->
                                invalidateCache(date)
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                withContext(NonCancellable) {
                    var pending = toggleDbChannel.tryReceive().getOrNull()
                    while (pending != null) {
                        try {
                            pending.invoke()
                        } catch (e: Exception) {
                            Log.e(TAG, "Drain error", e)
                        }
                        pending = toggleDbChannel.tryReceive().getOrNull()
                    }
                }
                throw e
            }
        }

        // 2. Reorder Channel (NonCancellable drain)
        viewModelScope.launch(ioDispatcher) {
            try {
                for ((date, updates) in _reorderChannel) {
                    try {
                        val activeIds =
                            _state.value.pageCache[date]?.exercises?.map { it.exercise.id }?.toSet()
                                ?: emptySet()
                        val safeUpdates =
                            if (activeIds.isEmpty()) updates else updates.filter { it.id in activeIds }
                        if (safeUpdates.isNotEmpty()) loggingRepository.updateExerciseOrders(
                            safeUpdates
                        )
                    } catch (e: Exception) {
                        Log.e(TAG, "Reorder persist failed", e)
                    }
                }
            } catch (e: CancellationException) {
                withContext(NonCancellable) {
                    var pending = _reorderChannel.tryReceive().getOrNull()
                    while (pending != null) {
                        try {
                            val (pDate, pUpdates) = pending
                            val activeIds =
                                _state.value.pageCache[pDate]?.exercises?.map { it.exercise.id }
                                    ?.toSet() ?: emptySet()
                            val safeUpdates =
                                if (activeIds.isEmpty()) pUpdates else pUpdates.filter { it.id in activeIds }
                            if (safeUpdates.isNotEmpty()) loggingRepository.updateExerciseOrders(
                                safeUpdates
                            )
                        } catch (e: Exception) {
                            Log.e(TAG, "Reorder drain failed", e)
                        }
                        pending = _reorderChannel.tryReceive().getOrNull()
                    }
                }
                throw e
            }
        }

        // 3. User Preferences
        viewModelScope.launch {
            userPrefsRepository.userPreferencesFlow.catch { e ->
                Log.e(
                    TAG, "UserPrefs flow crashed", e
                )
            }.collect { prefs ->
                // AC3/AC4: the rest length is a setting now, so it arrives from DataStore
                // rather than defaulting to 180 on every process start.
                _state.update {
                    it.copy(
                        restTimerDuration = prefs.restTimerSeconds,
                        lastBackupAt = prefs.lastBackupAt
                    )
                }
                _hiddenMuscleGroups.value = prefs.hiddenMuscleGroups
            }
        }

        // 4. Next Scheduled Day
        viewModelScope.launch {
            val nextId = loggingRepository.getNextScheduledDayId()
            _state.update { it.copy(nextDayTemplateId = nextId) }
        }

        // 5. Initial Preload
        viewModelScope.launch {
            preloadCompletedDayTypes()
            val todayDate = today()
            preloadDates(setOf(todayDate))
            delay(300)
            val weekStart = todayDate.with(DayOfWeek.MONDAY)
            val weekDates = (0..6).map { weekStart.plusDays(it.toLong()) }.toSet()
            preloadDates(weekDates)
        }

        // 6. Observe Next Day Template
        finish.observeNextDayTemplate()

        // 7. Muscle Group Targets
        viewModelScope.launch {
            combine(
                targetRepository.getAllTargetsFlow()
                .catch { e -> Log.e(TAG, "Targets flow crashed", e); emit(emptyMap()) },
                _state.map { it.activeProgramPeriodization }.distinctUntilChanged()
            ) { baselineMap, periodization -> baselineMap to periodization }.collect { (baselineMap, periodization) ->
                val effective = MuscleGroup.entries.associateWith {
                    computeEffectiveTarget(it, periodization, baselineMap[it])
                }
                _state.update {
                    it.copy(
                        muscleGroupTargets = effective.toImmutableMap(),
                        muscleGroupTargetBaselines = baselineMap.toImmutableMap()
                    )
                }
            }
        }

        // 8. Session Start Time (Process Death Recovery)
        viewModelScope.launch {
            userPrefsRepository.getSessionStart().first()?.let { (time, date) ->
                val sixHoursInMs = 6 * 60 * 60 * 1000L
                if (timeSource.wallClockMs() - time < sixHoursInMs &&
                    date >= today().minusDays(1)
                ) {
                    _state.update { it.copy(sessionStartTime = time) }
                } else {
                    userPrefsRepository.clearSessionStart()
                }
            }
        }

        // 10. Muscle volume windowed on the ROTATION containing the viewed day, not the calendar week. See RotationCalculator.
        viewModelScope.launch {
            combine(
                _state.map { it.currentPageDate }.distinctUntilChanged(),
                trainingProgramRepository.getActiveProgramFlow()
            ) { pageDate, program -> pageDate to program }
                .flatMapLatest { (pageDate, program) ->
                    if (program == null) {
                        // No program means no rotation to speak of; keep the calendar week.
                        val weekStart = pageDate.with(DayOfWeek.MONDAY)
                        analyticsRepository.getMuscleVolume(weekStart, weekStart.plusDays(6))
                    } else {
                        combine(
                            trainingProgramRepository.getWorkoutDaysForProgram(program.id),
                            analyticsRepository.getCompletedSessionDays(
                                programId = program.id,
                                since = pageDate.minusDays(ROTATION_LOOKBACK_DAYS)
                            )
                        ) { days, sessions ->
                            RotationCalculator.windowContaining(
                                sessions = sessions,
                                trainingDays = days.count { !it.isRestDay },
                                restDaysPerRotation = program.restDaysPerRotation,
                                restDaysInList = days.count { it.isRestDay },
                                date = pageDate
                            )
                        }.distinctUntilChanged().flatMapLatest { window ->
                            _rotationWindow.value = window
                            analyticsRepository.getMuscleVolume(window.start, window.end)
                        }
                    }
                        .catch { e ->
                            Log.e(TAG, "MuscleVolume flow crashed", e); emit(emptyList())
                        }
                        .map { statsList ->
                            statsList.associateBy({ it.muscleGroup }, { it.hardSets })
                        }.flowOn(ioDispatcher)
                }.collect { statsMap -> _muscleStats.value = statsMap }
        }

        // 11. Muscle Volumes (Filtered)
        viewModelScope.launch {
            combine(
                _muscleStats,
                _state.map { it.muscleGroupTargetBaselines }.distinctUntilChanged(),
                _state.map { it.activeProgramPeriodization }.distinctUntilChanged(),
                _hiddenMuscleGroups,
                // R4:UX-003: only the muscles the day actually works. A seeded baseline for all
                // eleven is a target, not volume, and produced 11 cells / 6 rows.
                _state.map { st ->
                    st.pageCache[st.currentPageDate]?.let(::musclesWithDayVolume)
                        ?: emptySet()
                }.distinctUntilChanged(),
                _rotationWindow
            ) { values ->
                @Suppress("UNCHECKED_CAST")
                val statsMap = values[0] as Map<MuscleGroup, Int>
                @Suppress("UNCHECKED_CAST")
                val baselines = values[1] as Map<MuscleGroup, Int>
                val periodization = values[2] as ProgramPeriodization?
                @Suppress("UNCHECKED_CAST")
                val hidden = values[3] as Set<MuscleGroup>
                @Suppress("UNCHECKED_CAST")
                val dayMuscles = values[4] as Set<MuscleGroup>
                val window = values[5] as RotationRange?

                val isAuto =
                    periodization?.weekConfig?.volumeMultiplier?.let { it != 1.0f } ?: false
                // The weekly target expressed over this rotation, so the bar compares like with
                // like. Without it an 8-day rotation reads as overtraining on every muscle.
                val rotationDays = window?.lengthDays ?: RotationCalculator.DEFAULT_LENGTH_DAYS
                // A day's muscle with no stats or saved target still gets a row; hidden wins.
                dayMuscles
                    .filter { !hidden.contains(it) }
                    .map { muscle ->
                        val target = com.example.mymenuapp.data.models.computeEffectiveTarget(
                            muscle = muscle,
                            baseline = baselines[muscle],
                            volumeMultiplier = periodization?.weekConfig?.volumeMultiplier,
                            rotationFactor = RotationFactor.of(rotationDays)
                        )
                        MuscleVolume(
                            muscleGroup = muscle,
                            hardSetsDone = statsMap[muscle] ?: 0,
                            weeklyTarget = target,
                            isAutoAdjusted = isAuto
                        )
                    }
                    .sortedBy { it.muscleGroup.ordinal }
                    .toImmutableList()
            }.collect { filteredVolumes -> _muscleVolumes.value = filteredVolumes }
        }

        viewModelScope.launch {
            trainingProgramRepository.getActiveProgramFlow()
                .catch { e -> Log.e(TAG, "ActiveProgram flow crashed", e) }.flowOn(ioDispatcher)
                .distinctUntilChanged { old, new ->
                    old?.name == new?.name && old?.blockType == new?.blockType && old?.currentWeek == new?.currentWeek && old?.weekInBlock == new?.weekInBlock
                }.collect { program ->
                    val periodization = program?.let {
                        ProgramPeriodization(
                            programId = it.id,
                            programName = it.name,
                            blockType = BlockType.fromString(it.blockType),
                            weekInBlock = it.weekInBlock.coerceAtLeast(1),
                            currentWeek = it.currentWeek,
                            progressionScheme = it.progressionScheme ?: "RPE-based"
                        )
                    }
                    _state.update { currentState -> currentState.copy(activeProgramPeriodization = periodization) }
                }
        }


        viewModelScope.launch {
            _state.map { it.activeProgramPeriodization }.distinctUntilChanged().drop(1)
                .collect { periodization ->
                    if (periodization != null) {
                        val visibleDates = getCurrentVisibleDates()
                        visibleDates.forEach { date ->
                            if (_state.value.pageCache.containsKey(date)) {
                                invalidateCache(date, visibleDates)
                            }
                        }
                    }
                }
        }

        // Sessions completed in the current ROTATION ("session X of Y" chip + ADVANCE gate).
        // Same window as the muscle bar; Room's Flow must re-emit on the completion write.
        viewModelScope.launch {
            combine(
                _state.map { state -> state.activeProgramPeriodization }.distinctUntilChanged(),
                _reactiveToday
            ) { periodization, today -> periodization to today }
                .distinctUntilChanged()
                .flatMapLatest { (periodization, today) ->
                    if (periodization == null) {
                        flowOf(0 to 0)
                    } else {
                        combine(
                            trainingProgramRepository.getActiveProgramFlow(),
                            trainingProgramRepository.getWorkoutDaysForProgram(periodization.programId),
                            analyticsRepository.getCompletedSessionDays(
                                programId = periodization.programId,
                                since = today.minusDays(ROTATION_LOOKBACK_DAYS)
                            )
                        ) { program, days, sessions ->
                            val trainingDays = days.count { day -> !day.isRestDay }
                            val window = RotationCalculator.windowContaining(
                                sessions = sessions,
                                trainingDays = trainingDays,
                                // Only trust the rest count when the active program IS the one the
                                // periodization describes; otherwise fall back to "auto".
                                restDaysPerRotation = program
                                    ?.takeIf { it.id == periodization.programId }
                                    ?.restDaysPerRotation ?: -1,
                                restDaysInList = days.count { day -> day.isRestDay },
                                date = today,
                                today = today
                            )
                            val done = sessions.count { session ->
                                session.date >= window.start && session.date <= window.end
                            }
                            done to trainingDays
                        }
                    }
                }
                .catch { e ->
                    Log.e(TAG, "Rotation-session conditioning failed", e)
                    emit(0 to 0)
                }
                .flowOn(defaultDispatcher)
                .collect { (done, total) ->
                    _state.update { current ->
                        current.copy(weekSessionsDone = done, weekSessionsTotal = total)
                    }
                }
        }
        // 12. Date rollover while foregrounded over midnight (ON_RESUME covers background→foreground).
        //     +500ms buffer + coerceAtLeast(1000) prevent spin on clock skew.
        viewModelScope.launch {
            while (isActive) {
                val now = LocalDateTime.ofInstant(
                    Instant.ofEpochMilli(timeSource.wallClockMs()), ZoneId.systemDefault()
                )
                val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay()
                val millis = Duration.between(now, nextMidnight).toMillis().coerceAtLeast(1_000L)
                delay(millis + 500L)
                refreshToday()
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
    }

    fun toggleMuscleVisibility(muscle: MuscleGroup) {
        viewModelScope.launch { userPrefsRepository.toggleMuscleVisibility(muscle) }
    }

    private fun preloadCompletedDayTypes() {
        viewModelScope.launch(ioDispatcher) {
            val today = _reactiveToday.value
            val start = today.minusDays(45)
            val end = today.plusDays(45)
            val newLabels = analyticsRepository.getDayLabelsInRange(start, end)
            _state.update { current ->
                val persistentLabels = current.dayLabels as PersistentMap<LocalDate, DayLabel>
                current.copy(dayLabels = persistentLabels.putAll(newLabels))
            }
        }
    }

    fun setCurrentPageDate(date: LocalDate) {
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
        // Owner #76/#78: Next on RPE is the log action — never a second log of a set already logged.
        val setToLog = input.onNumpadNext(date) ?: return
        val page = _state.value.pageCache[date]
        val alreadyLogged = page != null && page.exercises.any { ex ->
            ex.sets.any { it.id == setToLog && it.isCompleted }
        }
        if (!alreadyLogged) toggleSetCompleted(setToLog, isCompleted = true, date = date)
    }

    fun onNumpadKey(key: String) = input.onNumpadKey(key)

    fun commitActiveInput(date: LocalDate) = input.commitActiveInput(date)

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

    fun clearExercisePickerSelection() {
        _state.update { it.copy(exercisePickerSelected = persistentSetOf()) }
    }

    fun loadRecentCompletedSessions() = finish.loadRecentCompletedSessions()

    fun clearRecentCompletedSessions() = finish.clearRecentCompletedSessions()

    fun adjustActiveValueByStep(step: Double) = input.adjustActiveValueByStep(step)

    private val _scrollToToday = MutableSharedFlow<Unit>()
    val scrollToToday: SharedFlow<Unit> = _scrollToToday.asSharedFlow()
    fun requestScrollToToday() {
        viewModelScope.launch { _scrollToToday.emit(Unit) }
    }

    fun updateSetAtomically(
        setId: Long, weight: Double, reps: Int, rpe: Float?, date: LocalDate
    ) = sets.updateSetAtomically(setId, weight, reps, rpe, date)

    fun dismissSessionSummary() {
        _state.update {
            it.copy(
                isSessionFinished = false,
                sessionSummary = null,
                nextSessionTargets = persistentListOf()
            )
        }
    }

    fun advanceToNextWeek() {
        viewModelScope.launch {
            try {
                val current = _state.value.activeProgramPeriodization ?: return@launch
                val program = programRepository.getProgramById(current.programId) ?: return@launch
                val nextWeekInBlock = current.weekInBlock + 1
                val (newBlockType, newWeekInBlock, newMacroWeek) = if (nextWeekInBlock > current.blockType.maxWeeks) {
                    Triple(current.blockType.nextBlock(), 1, program.currentWeek + 1)
                } else Triple(current.blockType, nextWeekInBlock, program.currentWeek + 1)
                programRepository.advanceProgramToWeek(
                    program = program,
                    blockType = newBlockType,
                    weekInBlock = newWeekInBlock,
                    currentWeek = newMacroWeek
                )
            } catch (e: Exception) {
                Log.e(TAG, "Week advance failed", e)
            }
        }
    }

    fun preloadDates(visibleDates: Set<LocalDate>) {
        val today = _reactiveToday.value
        val protectedDates = visibleDates + setOf(today, today.minusDays(1), today.plusDays(1))
        viewModelScope.launch(ioDispatcher) {
            val rangeStart = visibleDates.minOrNull() ?: return@launch
            val rangeEnd = visibleDates.maxOrNull() ?: return@launch
            val delta = analyticsRepository.getDayLabelsInRange(rangeStart, rangeEnd)
            if (delta.isNotEmpty()) {
                _state.update { current ->
                    val persistentLabels =
                        current.dayLabels as PersistentMap<LocalDate, DayLabel>
                    current.copy(dayLabels = persistentLabels.putAll(delta))
                }
            }
        }
        visibleDates.forEach { date ->
            val existingJob = pageJobs[date]
            val existingPage = _state.value.pageCache[date]
            val isJobActive = existingJob?.isActive == true
            val needsLoad = existingPage == null || existingPage.isLoading
            if (!isJobActive && needsLoad) loadPageForDate(date, visibleDates)
        }
        pageJobs.keys.filter { it !in protectedDates }.forEach { date ->
            pageJobs[date]?.cancel()
            pageJobs.remove(date)
        }
    }


    /** Generation counter per date: a slower load must lose to a newer one, or a fast swipe writes day 3 over day 5.
     *  Evicts [loadGenerations], [resolvedBackoffIds], [pendingBackoffDeletes], [pageJobs] with the date. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun loadPageForDate(date: LocalDate, visibleDates: Set<LocalDate> = emptySet()) {
        val thisLoadId = loadGenerations.computeIfAbsent(date) { AtomicLong(0L) }.incrementAndGet()
        pageJobs[date]?.cancel()
        pageJobs[date] = viewModelScope.launch {
            val existingPage = _state.value.pageCache[date]
            if (existingPage == null) {
                var evictedKeys: List<LocalDate> = emptyList()
                _state.update { s ->
                    val (newCache, evicted) = addPageToCacheLimited(
                        s.pageCache, date, WorkoutPageState.loading(date),
                        visibleDates, today()
                    )
                    evictedKeys = evicted
                    s.copy(pageCache = newCache)
                }
                evictedKeys.forEach { evictedDate ->
                    loadGenerations.remove(evictedDate)
                    resolvedBackoffIds.keys.removeAll { it.date == evictedDate }
                    pendingBackoffDeletes.removeAll { it.date == evictedDate }
                    pageJobs[evictedDate]?.cancel(); pageJobs.remove(evictedDate)
                }
            }
            try {
                val pageState = pageLoader.load(date, _state.value.activeProgramPeriodization)

                // ═══════════════════════════════════════════════════════
                // STATE UPDATE
                // ═══════════════════════════════════════════════════════
                if (loadGenerations[date]?.get() == thisLoadId) {
                    var evictedKeys: List<LocalDate> = emptyList()
                    _state.update { s ->
                        val (newCache, evicted) = addPageToCacheLimited(
                            s.pageCache, date, pageState, visibleDates, today()
                        )
                        evictedKeys = evicted
                        s.copy(pageCache = newCache).withLabelFrom(date, pageState.workout)
                    }
                    evictedKeys.forEach { evictedDate ->
                        loadGenerations.remove(evictedDate)
                        resolvedBackoffIds.keys.removeAll { it.date == evictedDate }
                        pendingBackoffDeletes.removeAll { it.date == evictedDate }
                        pageJobs[evictedDate]?.cancel(); pageJobs.remove(evictedDate)
                    }
                    if (_state.value.pageCache.size > 25 || caches.parsedStrategyCount() > 100) {
                        viewModelScope.launch(defaultDispatcher) { pruneSupportCaches() }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "LOAD_CATCH: $date | ${e::class.simpleName}: ${e.message}")
                if (loadGenerations[date]?.get() == thisLoadId) {
                    var evictedKeys: List<LocalDate> = emptyList()
                    _state.update { s ->
                        val existing = s.pageCache[date]
                        val persistentCache = s.pageCache as PersistentMap<LocalDate, WorkoutPageState>
                        if (existing == null) {
                            val (newCache, evicted) = addPageToCacheLimited(
                                s.pageCache, date, WorkoutPageState.empty(date),
                                visibleDates, today()
                            )
                            evictedKeys = evicted; s.copy(pageCache = newCache)
                        } else {
                            s.copy(pageCache = persistentCache.put(date, existing.copy(isLoading = false)))
                        }
                    }
                    evictedKeys.forEach { evictedDate ->
                        loadGenerations.remove(evictedDate)
                        resolvedBackoffIds.keys.removeAll { it.date == evictedDate }
                        pendingBackoffDeletes.removeAll { it.date == evictedDate }
                        pageJobs[evictedDate]?.cancel(); pageJobs.remove(evictedDate)
                    }
                    if (_state.value.pageCache.size > 25 || caches.parsedStrategyCount() > 100) {
                        viewModelScope.launch(defaultDispatcher) { pruneSupportCaches() }
                    }
                }
            }
        }
    }

    fun addExercisesToWorkout(exerciseIds: List<Long>, date: LocalDate) {
        viewModelScope.launch {
            val missingIds = caches.missingTemplateIds(exerciseIds).toSet()
            if (missingIds.isNotEmpty()) {
                val fetched = withContext(ioDispatcher) {
                    exerciseRepository.getExercisesByIds(missingIds).associateBy { it.id }
                }
                caches.putTemplates(fetched)
            }
            val workoutId = try {
                loggingRepository.createBlankSession(date)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to create session", e); return@launch
            }
            val currentPage = _state.value.pageCache[date] ?: WorkoutPageState.empty(date)
            val existingCount = currentPage.exercises.size
            val tempItems = exerciseIds.mapIndexed { index, templateId ->
                val tempExId = nextTempId()
                val template = caches.template(templateId) ?: Exercise(
                    id = templateId, name = "Loading...", primaryMuscles = persistentListOf()
                )
                val tempSets = listOf(
                    SetInput(
                        id = nextTempId(),
                        plannedExerciseId = tempExId,
                        setNumber = 1,
                        weight = 0.0,
                        reps = 8,
                        rpe = 8.0f,
                        volume = 0.0,
                        estimated1RM = 0.0,
                        isCompleted = false
                    )
                )
                val clientId = java.util.UUID.randomUUID().toString()
                caches.assignClientId(tempExId, clientId)
                ExerciseWithSets(
                    clientId = clientId,
                    exercise = PlannedExercise(
                        id = tempExId,
                        workoutId = workoutId,
                        exerciseId = templateId,
                        order = existingCount + index,
                        targetSets = 1,
                        targetReps = 8,
                        targetRpe = 8.0f
                    ),
                    template = template,
                    sets = tempSets.toImmutableList(),
                    targetDisplay = "Plan: 8 reps @8"
                )
            }
            val newWorkout = PlannedWorkout(
                id = workoutId,
                scheduledDate = date,
                programId = _state.value.activeProgramPeriodization?.programId ?: 0L,
                dayId = 0L,
                dayType = null
            )
            _state.update { state ->
                val page = state.pageCache[date] ?: return@update state
                val updatedExercises = page.exercises + tempItems
                val persistentCache = state.pageCache as PersistentMap<LocalDate, WorkoutPageState>
                state.copy(
                    pageCache = persistentCache.put(
                        date, page.copy(
                            exercises = updatedExercises.toImmutableList(),
                            isLoading = false,
                            hasWorkout = true,
                            workout = page.workout ?: newWorkout
                        )
                    )
                )
            }

            val batchInput = tempItems.map { tempItem ->
                val template = caches.template(tempItem.exercise.exerciseId)
                val strategyJson = template?.let {
                    val strategy = ProgressionStrategy.RpeAuto(
                        targetReps = 8,
                        targetRpe = 8.0f,
                        backoffPercentage = 0.85f,
                        backoffSetCount = 0,
                        smallestIncrementKg = it.preferredIncrementKg
                    )
                    jsonParser.encodeToString(ProgressionStrategy.serializer(), strategy)
                }
                val dbExercise =
                    tempItem.exercise.copy(id = 0L, progressionStrategyJson = strategyJson)
                val dbSets = listOf(
                    SetInput(
                        id = 0L,
                        plannedExerciseId = 0L,
                        setNumber = 1,
                        weight = 0.0,
                        reps = 8,
                        rpe = 8.0f,
                        volume = 0.0,
                        estimated1RM = 0.0,
                        isCompleted = false
                    )
                )
                dbExercise to dbSets
            }
            try {
                val results = loggingRepository.insertExerciseBatch(batchInput)

                // Byg alle clientId-opdateringer og patches først
                val patches = results.mapIndexed { index, result ->
                    val tempItem = tempItems[index]
                    val clientId = caches.releaseClientId(tempItem.exercise.id)
                        ?: java.util.UUID.randomUUID().toString()
                    caches.assignClientId(result.plannedExerciseId, clientId)
                    tempItem.exercise.id to result
                }

                // Én samlet state update
                _state.update { current ->
                    val page = current.pageCache[date] ?: return@update current
                    val patched = page.exercises.map { ex ->
                        val patch = patches.find { it.first == ex.exercise.id }
                        if (patch != null) {
                            val (_, result) = patch
                            val mergedSets = ex.sets.map { set ->
                                if (result.setIdMap.containsKey(set.setNumber)) set.copy(
                                    id = result.setIdMap[set.setNumber] ?: set.id,
                                    plannedExerciseId = result.plannedExerciseId
                                ) else set
                            }
                            ex.copy(
                                exercise = ex.exercise.copy(id = result.plannedExerciseId),
                                sets = mergedSets.toImmutableList()
                            )
                        } else ex
                    }
                    val persistentCache =
                        current.pageCache as PersistentMap<LocalDate, WorkoutPageState>
                    current.copy(
                        pageCache = persistentCache.put(
                            date, page.copy(exercises = patched.toImmutableList())
                        )
                    )

                }
                val catchUpUpdates =
                    _state.value.pageCache[date]?.exercises?.mapIndexed { idx, item ->
                        ExerciseOrderUpdate(
                            id = item.exercise.id, newOrder = idx
                        )
                    }?.filter { it.id > 0 }
                if (!catchUpUpdates.isNullOrEmpty()) {
                    viewModelScope.launch {
                        try {
                            loggingRepository.updateExerciseOrders(catchUpUpdates)
                        } catch (e: Exception) {
                            Log.e(TAG, "Catch-up reorder failed", e)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "addExercisesToWorkout batch persistence failed", e)
                _state.update { current ->
                    val page = current.pageCache[date] ?: return@update current
                    val persistentCache =
                        current.pageCache as PersistentMap<LocalDate, WorkoutPageState>
                    current.copy(
                        pageCache = persistentCache.put(
                            date,
                        page.copy(exercises = page.exercises.filter { it.exercise.id >= 0 }
                            .toImmutableList())))
                }
                invalidateCache(date)
            } finally {
                tempItems.forEach { caches.releaseClientId(it.exercise.id) }
            }
        }
    }

    fun copyWorkoutFromDate(
        sourceDate: LocalDate,
        targetDate: LocalDate,
        forceOverwrite: Boolean = false
    ) {
        viewModelScope.launch {
            try {
                when (val result = loggingRepository.copyFullWorkout(sourceDate, targetDate, forceOverwrite)) {
                    is LoggingRepository.CopyWorkoutResult.Success -> invalidateCache(targetDate)
                    is LoggingRepository.CopyWorkoutResult.Conflict -> _state.update {
                        it.copy(
                            pendingCopySourceDate = sourceDate,
                            pendingCopyTargetDate = targetDate,
                            showCopyOverwriteDialog = true
                        )
                    }

                }
            } catch (e: Exception) {
                Log.e(TAG, "Copy workout failed", e)
                _state.update { it.copy(errorMessage = "Copy failed: ${e.message}") }
            }
        }
    }
    fun confirmCopyOverwrite() {
        val source = _state.value.pendingCopySourceDate ?: return
        val target = _state.value.pendingCopyTargetDate ?: return
        _state.update { it.copy(showCopyOverwriteDialog = false) }
        viewModelScope.launch {
            try {
                when (loggingRepository.copyFullWorkout(source, target, forceOverwrite = true)) {
                    is LoggingRepository.CopyWorkoutResult.Success -> invalidateCache(target)
                    is LoggingRepository.CopyWorkoutResult.Conflict -> Unit // impossible with forceOverwrite
                }
            } catch (e: Exception) {
                Log.e(TAG, "Copy overwrite failed", e)
                _state.update { it.copy(errorMessage = "Copy failed: ${e.message}") }
            }
        }
    }
    fun cancelCopyOverwrite() {
        _state.update {
            it.copy(
                showCopyOverwriteDialog = false,
                pendingCopySourceDate = null,
                pendingCopyTargetDate = null
            )
        }
    }


    fun addSet(plannedExerciseId: Long, date: LocalDate) = sets.addSet(plannedExerciseId, date)

    // Præstationsdata frem for bare Exercise: swap-arket viser "Last: …" på hver række.
    // `getAllExercisesWithPerformance()` er suspend og ét-shot, men begge indlæsningsveje
    // tog i forvejen `.first()` på `allExercises`, så ingen reaktivitet mistes.
    fun loadExercisesForPicker() {
        viewModelScope.launch {
            val all = exerciseRepository.getAllExercisesWithPerformance()
            val grouped = all.groupBy { it.exercise.primaryMuscles.firstOrNull() ?: MuscleGroup.CORE }
                .mapValues { it.value.toImmutableList() }.toImmutableMap()
            _state.update { it.copy(exercisePickerResults = grouped) }
        }
    }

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
            val visibleDates = getCurrentVisibleDates()
            dropPagesOutside(visibleDates)
            // Library edits, AI patches and restores land in the DB without touching these.
            caches.clearTemplates()
            caches.clearPersonalRecords()
            visibleDates.forEach { date -> invalidateCache(date, visibleDates) }
        }
    }

    /** The screen cannot reach a page outside one swipe; the loader rebuilds it on the next preload. */
    private fun dropPagesOutside(visibleDates: Set<LocalDate>) {
        val dropped = (pageJobs.keys + _state.value.pageCache.keys)
            .filter { it !in visibleDates }
        if (dropped.isEmpty()) return
        _state.update { current ->
            var pageCache = current.pageCache as PersistentMap<LocalDate, WorkoutPageState>
            dropped.forEach { date -> pageCache = pageCache.remove(date) }
            current.copy(pageCache = pageCache)
        }
        dropped.forEach { date ->
            pageJobs[date]?.cancel(); pageJobs.remove(date)
            loadGenerations.remove(date)
            resolvedBackoffIds.keys.removeAll { it.date == date }
            pendingBackoffDeletes.removeAll { it.date == date }
        }
    }

    fun reorderExercises(exercises: List<ExerciseWithSets>, date: LocalDate) {
        _state.update { s ->
            val page = s.pageCache[date] ?: return@update s
            val persistentCache = s.pageCache as PersistentMap<LocalDate, WorkoutPageState>
            s.copy(
                pageCache = persistentCache.put(
                    date, page.copy(exercises = exercises.toImmutableList())
                )
            )
        }
        val updates = exercises.mapIndexed { index, item ->
            ExerciseOrderUpdate(
                id = item.exercise.id, newOrder = index
            )
        }.filter { it.id > 0 }
        if (updates.isNotEmpty()) _reorderChannel.trySend(date to updates)
    }

    // Samme kilde som loadExercisesForPicker: skifter kun den ene, viser en søgning andre
    // data end en tom søgning. Debounced: arket emitterer pr. tast, og kilden er et fuldt
    // DB-JOIN, så kun den sidste søgning må ramme den — den forrige cancels med sit job.
    private var pickerSearchJob: Job? = null

    fun filterExercisePicker(query: String) {
        pickerSearchJob?.cancel()
        pickerSearchJob = viewModelScope.launch(ioDispatcher) {
            delay(250)
            exerciseRepository.getAllExercisesWithPerformance().let { all ->
                val q = query.trim()
                val filtered = if (q.isBlank()) all else all.filter { meta ->
                    val ex = meta.exercise
                    ex.name.contains(q, ignoreCase = true) ||
                            ex.brand?.contains(q, ignoreCase = true) == true ||
                            ex.equipment?.name?.contains(q, ignoreCase = true) == true ||
                            ex.primaryMuscles.any { it.name.contains(q, ignoreCase = true) }
                }
                val grouped =
                    filtered
                        .flatMap { meta ->
                            val muscles = meta.exercise.primaryMuscles
                                .ifEmpty { listOf(MuscleGroup.CORE) }
                            muscles.distinct().map { muscle -> muscle to meta }
                        }
                        .groupBy({ it.first }, { it.second })
                        .mapValues { it.value.toImmutableList() }
                        .toImmutableMap()
                _state.update {
                    it.copy(
                        exercisePickerQuery = query, exercisePickerResults = grouped
                    )
                }
            }
        }
    }

    fun toggleExercisePicker(id: Long) {
        _state.update {
            val currentSet = it.exercisePickerSelected as PersistentSet<Long>
            val newSet = if (id in currentSet) currentSet.remove(id) else currentSet.add(id)
            it.copy(exercisePickerSelected = newSet)
        }
    }

    fun selectSingleExercisePicker(id: Long) {
        _state.update { it.copy(exercisePickerSelected = persistentSetOf(id)) }
    }

    fun buildSessionFromScratch(date: LocalDate) {
        viewModelScope.launch {
            val selectedIds = _state.value.exercisePickerSelected.toList()
            if (selectedIds.isEmpty()) return@launch
            try {
                val batch = selectedIds.mapIndexed { index, exerciseId ->
                    val exercise = PlannedExercise(
                        workoutId = 0L,
                        exerciseId = exerciseId,
                        order = index,
                        targetSets = 1,
                        targetReps = 8,
                        targetRpe = 8.0f,
                        targetWeight = null,
                        notes = ""
                    )
                    val sets = listOf(
                        SetInput(
                            plannedExerciseId = 0L,
                            setNumber = 1,
                            weight = 0.0,
                            reps = 8,
                            rpe = 8.0f,
                            volume = 0.0,
                            estimated1RM = 0.0,
                            isCompleted = false
                        )
                    )
                    exercise to sets
                }
                loggingRepository.createSessionFromScratch(date, batch)

                invalidateCache(date)
            } catch (e: Exception) {
                Log.e(TAG, "Error building session from scratch", e)
                _state.update { it.copy(errorMessage = "Failed to create session: ${e.localizedMessage}") }
            } finally {
                _state.update { it.copy(exercisePickerSelected = persistentSetOf()) }
            }
        }
    }

    private fun pruneSupportCaches() {
        if (pageJobs.values.any { it.isActive }) return
        val pageExercises = _state.value.pageCache.values.flatMap { it.exercises }
        val activeTemplateIds = pageExercises.map { it.exercise.exerciseId }.toSet()
        val activePlannedIds = pageExercises.map { it.exercise.id }.toSet()
        if (activeTemplateIds.isEmpty()) return
        caches.prune(
            activeTemplateIds = activeTemplateIds,
            activePlannedIds = activePlannedIds,
            activeStrategyJson = pageExercises.mapNotNull {
                it.exercise.progressionStrategyJson
            }.toSet()
        )
        val cachedDates = _state.value.pageCache.keys
        loadGenerations.keys.removeAll { it !in cachedDates }
    }


    fun toggleSetCompleted(setId: Long, isCompleted: Boolean, date: LocalDate) {
        // The field may hold a typed, uncommitted value; tick must log that number, not the old one.
        if (_activeInput.value?.setId == setId) input.commitActiveInput(date)
        toggle.toggleSetCompleted(setId, isCompleted, date)
    }

    fun deleteWorkout(date: LocalDate) {
        viewModelScope.launch {
            _state.update { it.copy(isDeletingWorkout = true) }
            userPrefsRepository.clearSessionStart()
            val workoutId = _state.value.pageCache[date]?.workout?.id ?: run {
                _state.update { it.copy(isDeletingWorkout = false) }; return@launch
            }
            _state.update { current ->
                val persistentCache =
                    current.pageCache as PersistentMap<LocalDate, WorkoutPageState>
                val persistentLabels =
                    current.dayLabels as PersistentMap<LocalDate, DayLabel>
                current.copy(
                    pageCache = persistentCache.put(date, WorkoutPageState.empty(date)),
                    dayLabels = persistentLabels.remove(date),
                    sessionStartTime = 0L
                )
            }

            try {
                loggingRepository.deleteWorkoutCascade(workoutId)
            } catch (e: Exception) {
                Log.e(TAG, "Delete workout failed", e)
                // The reload can put the whole session back with no explanation, which reads as
                // the app having resurrected it. Say it did not delete.
                _dbSyncError.trySend("Session not deleted — try again")
                invalidateCache(date)
            } finally {
                _state.update { it.copy(isDeletingWorkout = false) }
            }
        }
    }

    fun confirmSwapFromLibrary(plannedExerciseId: Long, newTemplateId: Long, date: LocalDate) {
        viewModelScope.launch {
            val newTemplate = caches.template(newTemplateId)
                ?: withContext(ioDispatcher) { trainingProgramRepository.getExercise(newTemplateId) }
            if (newTemplate == null) {
                Log.e(
                    TAG, "confirmSwapFromLibrary: template $newTemplateId not found"
                ); return@launch
            }
            try {
                val newSetIds = withContext(ioDispatcher) {
                    loggingRepository.swapExerciseInWorkout(plannedExerciseId, newTemplateId)
                }

                _state.update { s ->
                    val page = s.pageCache[date] ?: return@update s
                    val updatedExercises = page.exercises.map { ex ->
                        if (ex.exercise.id == plannedExerciseId) {
                            val swappedSets = newSetIds.mapIndexed { index, realId ->
                                SetInput(
                                    id = realId,
                                    plannedExerciseId = plannedExerciseId,
                                    setNumber = index + 1,
                                    weight = 0.0,
                                    // The slot's prescription stays; only the lift changed.
                                    reps = ex.exercise.targetReps,
                                    rpe = ex.exercise.targetRpe,
                                    volume = 0.0,
                                    estimated1RM = 0.0,
                                    isCompleted = false,
                                    isAutoGenerated = false
                                )
                            }.toImmutableList()

                            ex.copy(
                                template = newTemplate,
                                exercise = ex.exercise.copy(
                                    exerciseId = newTemplateId,
                                    targetWeight = null,
                                    nextSessionTargetWeight = null,
                                    nextSessionTargetReps = null,
                                    nextSessionTargetRpe = null,
                                    consecutiveFailures = 0
                                ),
                                sets = swappedSets,
                                targetDisplay = null,
                                suggestedWeight = null,
                                isPrInSession = false,
                                historicalBest1RM = 0.0
                            )
                        } else ex
                    }
                    val persistentCache = s.pageCache as PersistentMap<LocalDate, WorkoutPageState>
                    s.copy(
                        pageCache = persistentCache.put(
                            date, page.copy(exercises = updatedExercises.toImmutableList())
                        )
                    )
                }
                caches.putTemplate(newTemplateId, newTemplate)
            } catch (e: Exception) {
                Log.e(TAG, "confirmSwapFromLibrary DB sync failed", e)
                invalidateCache(date); _state.update { it.copy(errorMessage = "Swap failed: ${e.localizedMessage}") }
            }
        }
    }

    fun deleteExercise(plannedExerciseId: Long, date: LocalDate) {
        deleteExerciseJob?.cancel()  // ✅ Annuller tidligere delete hvis undo kommer først
        deleteExerciseJob = viewModelScope.launch {
            _state.update {
                it.copy(
                    deletedExerciseId = plannedExerciseId,
                    deletedDate = date,
                    showUndoSnackbar = true
                )
            }
            try {
                loggingRepository.deleteExercise(plannedExerciseId)
                invalidateCache(date)
            } catch (e: CancellationException) {
                throw e  // ✅ Undo annullerede — stop uden fejl
            } catch (e: Exception) {
                Log.e("IronLog", "Error deleting exercise", e)
                // invalidateCache sits after the delete inside the try, so state must be reset here.
                _dbSyncError.trySend("Exercise not deleted — try again")
                _state.update {
                    it.copy(deletedExerciseId = null, deletedDate = null, showUndoSnackbar = false)
                }
                invalidateCache(date)
            }
        }
    }

    fun undoDeleteExercise() {
        deleteExerciseJob?.cancel()  // ✅ Annuller pending delete
        viewModelScope.launch {
            val exerciseId = _state.value.deletedExerciseId ?: return@launch
            val date = _state.value.deletedDate ?: return@launch
            try {
                loggingRepository.restoreExercise(exerciseId)
                _state.update {
                    it.copy(deletedExerciseId = null, deletedDate = null, showUndoSnackbar = false)
                }
                invalidateCache(date)
            } catch (e: Exception) {
                Log.e("IronLog", "Error restoring exercise", e)
                // Clear the undo offer too: a second press would do nothing.
                _dbSyncError.trySend("Undo failed — the exercise is still deleted")
                _state.update {
                    it.copy(deletedExerciseId = null, deletedDate = null, showUndoSnackbar = false)
                }
                invalidateCache(date)
            }
        }
    }

    /** Clears the error once shown, so it neither re-fires on recomposition nor outlives a later success. */
    fun clearError() {
        if (_state.value.errorMessage != null) _state.update { it.copy(errorMessage = null) }
    }

    fun dismissUndoSnackbar() {
        _state.update {
            it.copy(
                showUndoSnackbar = false, deletedExerciseId = null, deletedDate = null
            )
        }
    }

    /** The page can add or refresh a label; an empty page has no day type, so it must not erase one. */
    private fun WorkoutSessionState.withLabelFrom(
        date: LocalDate, workout: PlannedWorkout?
    ): WorkoutSessionState {
        val dayType = workout?.dayType ?: return this
        val labels = dayLabels as PersistentMap<LocalDate, DayLabel>
        val updated = labels.put(date, DayLabel(dayType, workout.isCompleted))
        return if (updated == labels) this else copy(dayLabels = updated)
    }

    private fun invalidateCache(
        date: LocalDate, visibleDates: Set<LocalDate> = getCurrentVisibleDates()
    ) {
        pageJobs[date]?.cancel(); loadGenerations.remove(date)
        resolvedBackoffIds.keys.removeAll { it.date == date }
        pendingBackoffDeletes.removeAll { it.date == date }
        _state.update { current ->
            val existing = current.pageCache[date]
            val persistentCache = current.pageCache as PersistentMap<LocalDate, WorkoutPageState>
            if (existing != null) current.copy(
                pageCache = persistentCache.put(
                    date, existing.copy(isLoading = true)
                )
            )
            else current.copy(pageCache = persistentCache.remove(date))
        }
        loadPageForDate(date, visibleDates)
    }

    fun openSurvey() = finish.openSurvey()

    fun closeSurvey() = finish.closeSurvey()

    fun loadAllTemplateDays() = finish.loadAllTemplateDays()

    fun finishWorkout(
        date: LocalDate,
        sleep: Int?,
        stress: Int?,
        fatigueRating: Float?,
        bodyweightKg: Double? = null
    ) = finish.finishWorkout(date, sleep, stress, fatigueRating, bodyweightKg)

    fun exportSessionData(date: LocalDate = _state.value.currentPageDate) {
        viewModelScope.launch {
            val pageState = _state.value.pageCache[date] ?: return@launch
            val workout = pageState.workout ?: return@launch
            val exercises = pageState.exercises
            val nameLookup =
                exercises.associate { it.exercise.id to (it.template?.name ?: "Unknown") }
            val csv = StringBuilder("Date,Exercise,Set,Weight,Reps,RPE,Volume,e1RM\n")
            exercises.flatMap { it.sets }.filter { it.isCompleted }.forEach { s ->
                val name = nameLookup[s.plannedExerciseId] ?: "Unknown"
                val safeName = "\"${name.replace("\"", "\"\"")}\""
                csv.append("${workout.scheduledDate},$safeName,${s.setNumber},${s.weight},${s.reps},${s.rpe ?: ""},${s.volume},${s.estimated1RM}\n")
            }
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, csv.toString())
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(sendIntent, "Export Training Data").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching {
                context.startActivity(chooser)
            }.onFailure {
                _state.update { it.copy(errorMessage = "No app available to export training data.") }
            }
        }
    }

    private fun getCurrentVisibleDates(): Set<LocalDate> {
        val current = _state.value.currentPageDate
        return setOf(current.minusDays(1), current, current.plusDays(1))
    }

}
