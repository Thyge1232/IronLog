package com.example.mymenuapp.ui.screens.training.log

import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.local.ExerciseOrderUpdate
import com.example.mymenuapp.data.local.PlannedExerciseWithSets
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.data.models.computeEffectiveTarget
import com.example.mymenuapp.data.models.getDefaultTarget
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.LoggingRepository.CreateSessionResult
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.data.repository.WorkoutRepository
import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.OneRMCalculator
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.RotationCalculator
import com.example.mymenuapp.domain.RotationRange
import com.example.mymenuapp.domain.SetMetricsCalculator
import com.example.mymenuapp.domain.LoggedSetData
import com.example.mymenuapp.domain.TimerManager
import com.example.mymenuapp.domain.WeekConfig
import com.example.mymenuapp.services.WorkoutTimerService
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatWeight
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.ui.screens.training.program.create.resolveProgressionPreset
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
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
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Named
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt

@Immutable
data class MuscleVolume(
    val muscleGroup: MuscleGroup,
    val hardSetsDone: Int,
    val weeklyTarget: Int = 12,
    val isAutoAdjusted: Boolean = false
)

@Immutable
data class ExerciseWithSets(
    val blockBest1RM: Double = 0.0,
    val progressionPreset: ProgressionPreset = ProgressionPreset.BLOCK_DEFAULT,
    val clientId: String,
    val exercise: PlannedExercise,
    val template: Exercise?,
    val sets: ImmutableList<SetInput>,
    val history: ImmutableList<SetInput> = persistentListOf(),
    val suggestedWeight: Double? = null,
    val isPrInSession: Boolean = false,
    val historicalBest1RM: Double = 0.0,
    val nextSessionTargetWeight: Double? = null,
    val nextSessionTargetReps: Int? = null,
    val nextSessionTargetRpe: Float? = null,
    val progressionStrategy: ProgressionStrategy? = null,
    val targetDisplay: String? = null,
    val fatigueStatus: AnalyticsCalculator.FatigueStatus = AnalyticsCalculator.FatigueStatus.NEUTRAL
)

private data class SetUndoPayload(
    val date: LocalDate,
    val deletedSet: SetInput,
    val originalOrder: List<Long>
)

@Immutable
data class HistoricalWorkoutState(
    val date: LocalDate,
    val isLoading: Boolean = false,
    val workout: PlannedWorkout? = null,
    val exercises: ImmutableList<ExerciseWithSets> = persistentListOf(),
    val totalVolume: Double = 0.0,
    val error: String? = null,
    val hasWorkout: Boolean = false,
    val loadedAt: Long = System.currentTimeMillis()
)

@Immutable
data class DeletedExerciseInfo(
    val exercise: ExerciseWithSets, val index: Int, val date: LocalDate
)

@Immutable
data class FocusTarget(
    val exerciseId: Long,
    val setNumber: Int,
    val timestamp: Long = System.currentTimeMillis(),
    /**
     * LX1: whether the UI may open this target's card and scroll to it.
     *
     * A target produced by logging a set should pull the screen along — that is the whole
     * point of it. A target *seeded* on page load must not: opening a card collapses the
     * date strip, the muscle bar and the bottom navigation, so landing on the LOG tab would
     * hide three things the lifter has not asked to lose. The seed marks the row and waits.
     */
    val reveal: Boolean = true
)

@Immutable
data class WorkoutPageState(
    val date: LocalDate,
    val isLoading: Boolean = true,
    val workout: PlannedWorkout? = null,
    val exercises: ImmutableList<ExerciseWithSets> = persistentListOf(),
    val totalVolume: Double = 0.0,
    val hasWorkout: Boolean = false,
    val loadedAt: Long = System.currentTimeMillis()
) {
    companion object {
        fun loading(date: LocalDate) = WorkoutPageState(date = date, isLoading = true)
        fun empty(date: LocalDate) =
            WorkoutPageState(date = date, isLoading = false, hasWorkout = false)
    }
}

@Immutable
data class ScaffoldUiState(
    val hasActiveWorkout: Boolean = false,
    val activeProgramPeriodization: ProgramPeriodization? = null,
    val isCurrentPageCompleted: Boolean = false,        // REVIEW-04: gate topbar "Edit Sets"
    val isEditingCompletedSession: Boolean = false,     // REVIEW-04: topbar menu-text + indicator
    // LX3: expanding a card hides BOTH the muscle strip and the date strip, so the state the
    // lifter actually logs in named no date anywhere. The top bar is the one thing that
    // survives it, and it already had a subtitle line. isToday lets it stay quiet on today.
    val currentPageDate: LocalDate? = null,
    val currentPageIsToday: Boolean = true
)

@Immutable
data class UiMetaSnapshot(
    val showSurvey: Boolean,
    val showTargetEditor: Boolean,
    val showUndoSnackbar: Boolean,
    val errorMessage: String?,
    val currentPageDate: LocalDate,
    val activeProgramPeriodization: ProgramPeriodization?,
    val restTimerDuration: Int,
    val barbellWeight: Double,
    val isDeletingWorkout: Boolean,
    val showTemplateOverwriteDialog: Boolean,
    val isSessionFinished: Boolean,
    val sessionSummary: AnalyticsCalculator.SessionSummary?,
    val nextDayTemplateId: Long?,
    val muscleGroupTargetBaselines: ImmutableMap<MuscleGroup, Int>,
    val muscleGroupTargets: ImmutableMap<MuscleGroup, Int>,
    val exercisePickerQuery: String,
    val exercisePickerResults: ImmutableMap<MuscleGroup, ImmutableList<Exercise>>,
    val exercisePickerSelected: ImmutableSet<Long>,
    val availableTemplatesByProgram: ImmutableMap<ProgramTemplate, ImmutableList<WorkoutDayTemplate>>,
    val showCopyOverwriteDialog: Boolean,
    val pendingCopyTargetDate: LocalDate?,
    val isEditingCompletedSession: Boolean,
    val weekSessionsDone: Int,
    val weekSessionsTotal: Int
)

@Immutable
data class WorkoutSessionState(
    val isDeletingWorkout: Boolean = false,
    val recentCompletedSessions: ImmutableList<PlannedWorkout> = persistentListOf(),
    val completedDayTypes: ImmutableMap<LocalDate, String> = persistentMapOf(),
    val muscleGroupTargetBaselines: ImmutableMap<MuscleGroup, Int> = persistentMapOf(),
    val currentPageDate: LocalDate = LocalDate.now(),
    val surveySleep: Int = 5,
    val surveyStress: Int = 5,
    val surveySessionRpe: Int = 7,
    val errorMessage: String? = null,
    val deletedDate: LocalDate? = null,
    val muscleGroupTargets: ImmutableMap<MuscleGroup, Int> = persistentMapOf(),
    val showTargetEditor: Boolean = false,
    val deletedExerciseId: Long? = null,
    val showUndoSnackbar: Boolean = false,
    val deletedExerciseInfo: DeletedExerciseInfo? = null,
    val exercisePickerQuery: String = "",
    val exercisePickerResults: ImmutableMap<MuscleGroup, ImmutableList<Exercise>> = persistentMapOf(),
    val exercisePickerSelected: ImmutableSet<Long> = persistentSetOf(),
    val restTimerDuration: Int = 180,
    val availableTemplateDays: ImmutableList<WorkoutDayTemplate> = persistentListOf(),
    val availableTemplatesByProgram: ImmutableMap<ProgramTemplate, ImmutableList<WorkoutDayTemplate>> = persistentMapOf(),
    val pageCache: ImmutableMap<LocalDate, WorkoutPageState> = persistentMapOf(),
    val workout: PlannedWorkout? = null,
    val exercises: ImmutableList<ExerciseWithSets> = persistentListOf(),
    val isLoading: Boolean = true,
    val isRestTimerRunning: Boolean = false,
    val restTimerSeconds: Int = 0,
    val pendingSwapPlannedExerciseId: Long? = null,
    val totalVolume: Double = 0.0,
    val showSurvey: Boolean = false,
    val sessionStartTime: Long = 0L,
    val isSessionFinished: Boolean = false,
    val sessionSummary: AnalyticsCalculator.SessionSummary? = null,
    val barbellWeight: Double = 20.0,
    val nextDayTemplateId: Long? = null,
    val historicalCache: ImmutableMap<LocalDate, HistoricalWorkoutState> = persistentMapOf(),
    val activeProgramPeriodization: ProgramPeriodization? = null,
    val showTemplateOverwriteDialog: Boolean = false,
    val pendingTemplateDayId: Long? = null,
    val pendingTemplateDate: LocalDate? = null,
    val showCopyOverwriteDialog: Boolean = false,
    val pendingCopySourceDate: LocalDate? = null,
    val pendingCopyTargetDate: LocalDate? = null,
    val isEditingCompletedSession: Boolean = false,
    val weekSessionsDone: Int = 0,
    val weekSessionsTotal: Int = 0,
)


@Immutable
data class ActiveInputTarget(
    val exerciseId: Long,
    val setId: Long,
    val type: AdjustType,
    val currentValue: String,
    val isFirstKeystroke: Boolean = true,
    val weightIncrement: Double = 2.5
)

@Immutable
data class ToggleMutation(
    val exercises: ImmutableList<ExerciseWithSets>,
    val totalVolume: Double,
    val focusTarget: FocusTarget?,
    val isFirstComplete: Boolean,
    val backoffsToPersist: List<SetInput>,
    val backoffsToRemove: List<Long>,
    val didUndoSet1: Boolean,
    val shouldTriggerSurvey: Boolean
)

private data class PageLoadDbResult(
    val blockPrSnapshot: Map<Long, Double>,

    val workout: PlannedWorkout,
    val exercisesWithSets: List<PlannedExerciseWithSets>,
    val tplSnapshot: Map<Long, Exercise?>,
    val histSnapshot: Map<Long, List<SetInput>>,
    val prSnapshot: Map<Long, Double>
)

@Immutable
data class ProgramPeriodization(
    val programId: Long,
    val programName: String,
    val blockType: BlockType,
    val weekInBlock: Int,
    val currentWeek: Int,
    val progressionScheme: String
) {
    val weekConfig: WeekConfig get() = blockType.weekConfig(weekInBlock)

    val isLastWeekInBlock: Boolean get() = weekInBlock >= blockType.maxWeeks
    val nextBlockType: BlockType get() = if (isLastWeekInBlock) blockType.nextBlock() else blockType
    val nextWeekInBlock: Int get() = if (isLastWeekInBlock) 1 else weekInBlock + 1
}

private data class Quad<A, B, C, D>(
    val first: A, val second: B, val third: C, val fourth: D
)

private data class BackoffKey(val date: LocalDate, val tempId: Long)

/**
 * Cache key for a personal record.
 *
 * The workout id is part of the key because the record is "best e1RM EXCLUDING this workout" —
 * the bar a set logged here has to clear. Keying on the exercise alone let whichever page loaded
 * first decide the value for every other page, and the value it stored was scoped to a different
 * session's exclusion.
 */
private data class PrKey(val workoutId: Long, val exerciseId: Long)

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
    val timerManager: TimerManager,
    @Named("ironlog_json") private val jsonParser: Json,
    @ApplicationContext private val context: Context,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
    @Named("default_dispatcher") private val defaultDispatcher: CoroutineDispatcher,
    @Named("main_dispatcher") private val mainDispatcher: CoroutineDispatcher,
) : ViewModel() {

    companion object {
        private const val MAX_PAGE_CACHE_SIZE = 30
        private const val TAG = "IronLog"

        /** Enough history behind the viewed day to find its rotation boundary. */
        private const val ROTATION_LOOKBACK_DAYS = 90L
    }

    /**
     * The rotation window the muscle bar counts over. Internal on purpose: the bar shows only
     * the numbers, so this exists to scale the targets onto the rotation, not to be displayed.
     */
    private val _rotationWindow = MutableStateFlow<RotationRange?>(null)


    private val _reorderChannel =
        Channel<Pair<LocalDate, List<ExerciseOrderUpdate>>>(Channel.UNLIMITED)
    private val _fallbackStrategyCache = ConcurrentHashMap<Long, ProgressionStrategy>()
    private val tempIdCounter = AtomicLong(-1L)
    private fun nextTempId(): Long = tempIdCounter.getAndDecrement()
    private val _templateCache = MutableStateFlow<Map<Long, Exercise?>>(emptyMap())
    private val _prCache = MutableStateFlow<Map<PrKey, Double>>(emptyMap())
    private val _strategyParseCache = ConcurrentHashMap<String, ProgressionStrategy>()

    private val _scrollToTop = MutableSharedFlow<Unit>()

    private val _notesSaved = MutableSharedFlow<String>(extraBufferCapacity = 1)

    private val _dbSyncError = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val dbSyncError: SharedFlow<String> = _dbSyncError.asSharedFlow()

    private var pendingSetUndo: SetUndoPayload? = null
    private val _setDeletedEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val setDeletedEvent: SharedFlow<Unit> = _setDeletedEvent.asSharedFlow()

    val notesSaved: SharedFlow<String> = _notesSaved.asSharedFlow()
    private val _state = MutableStateFlow(WorkoutSessionState(isLoading = true))
    private val _muscleVolumeTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val _isBottomNavVisible = MutableStateFlow(true)
    val isBottomNavVisible: StateFlow<Boolean> = _isBottomNavVisible.asStateFlow()
    private val loadGenerations = ConcurrentHashMap<LocalDate, AtomicLong>()
    private val clientIdCache = ConcurrentHashMap<Long, String>()
    private val toggleDbChannel = Channel<suspend () -> Unit>(capacity = Channel.UNLIMITED)
    private val _activeFocusTarget = MutableStateFlow<FocusTarget?>(null)
    val activeFocusTarget: StateFlow<FocusTarget?> = _activeFocusTarget.asStateFlow()
    private val _muscleStats = MutableStateFlow<Map<MuscleGroup, Int>>(emptyMap())
    private val _hiddenMuscleGroups = MutableStateFlow<Set<MuscleGroup>>(emptySet())
    val hiddenMuscleGroups: StateFlow<Set<MuscleGroup>> = _hiddenMuscleGroups.asStateFlow()
    private val _reactiveToday = MutableStateFlow(LocalDate.now())
    val reactiveToday: StateFlow<LocalDate> = _reactiveToday.asStateFlow()
    private val _weekSessionsRefresh = MutableStateFlow(0)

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
                _notesSaved.tryEmit(msg)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to persist exercise notes", e)
                invalidateCache(date)
            }
        }
    }

    // Third stream, so editing changes re-emit the scaffold state.
    val scaffoldUiState: StateFlow<ScaffoldUiState> =
        combine(
            _state.map { it.currentPageDate }.distinctUntilChanged(),
            _state.map { it.pageCache to it.activeProgramPeriodization }
                .distinctUntilChanged(),
            _state.map { it.isEditingCompletedSession }.distinctUntilChanged(),
            _reactiveToday
        ) { currentPageDate, (cache, periodization), editing, today ->
            val page = cache[currentPageDate]
            ScaffoldUiState(
                hasActiveWorkout = page != null && page.workout != null && !page.workout.isCompleted && page.exercises.isNotEmpty(),
                activeProgramPeriodization = periodization,
                isCurrentPageCompleted = page?.workout?.isCompleted == true,
                isEditingCompletedSession = editing,
                currentPageDate = currentPageDate,
                currentPageIsToday = currentPageDate == today
            )
        }.distinctUntilChanged().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ScaffoldUiState()
        )
    private var deleteExerciseJob: Job? = null

    private val _muscleVolumes = MutableStateFlow<ImmutableList<MuscleVolume>>(persistentListOf())
    val muscleVolumes: StateFlow<ImmutableList<MuscleVolume>> = _muscleVolumes.asStateFlow()
    private val resolvedBackoffIds = ConcurrentHashMap<BackoffKey, CompletableDeferred<Long>>()
    private val pendingBackoffDeletes = ConcurrentHashMap.newKeySet<BackoffKey>()

    private fun getOrCreateClientId(exerciseId: Long): String =
        clientIdCache.getOrPut(exerciseId) { java.util.UUID.randomUUID().toString() }


    val completedDayTypesFlow: StateFlow<ImmutableMap<LocalDate, String>> =
        _state.map { it.completedDayTypes }.distinctUntilChanged().stateIn(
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
        UiMetaSnapshot(
            showSurvey = s.showSurvey,
            showTargetEditor = s.showTargetEditor,
            showUndoSnackbar = s.showUndoSnackbar,
            errorMessage = s.errorMessage,
            currentPageDate = s.currentPageDate,
            activeProgramPeriodization = s.activeProgramPeriodization,
            restTimerDuration = s.restTimerDuration,
            barbellWeight = s.barbellWeight,
            isDeletingWorkout = s.isDeletingWorkout,
            showTemplateOverwriteDialog = s.showTemplateOverwriteDialog,
            isSessionFinished = s.isSessionFinished,
            sessionSummary = s.sessionSummary,
            nextDayTemplateId = s.nextDayTemplateId,
            muscleGroupTargetBaselines = s.muscleGroupTargetBaselines,
            muscleGroupTargets = s.muscleGroupTargets,
            exercisePickerQuery = s.exercisePickerQuery,
            exercisePickerResults = s.exercisePickerResults,
            exercisePickerSelected = s.exercisePickerSelected,
            availableTemplatesByProgram = s.availableTemplatesByProgram,
            showCopyOverwriteDialog = s.showCopyOverwriteDialog,
            pendingCopyTargetDate = s.pendingCopyTargetDate,
            isEditingCompletedSession = s.isEditingCompletedSession,
            weekSessionsDone = s.weekSessionsDone,
            weekSessionsTotal = s.weekSessionsTotal
        )
    }.distinctUntilChanged().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UiMetaSnapshot(
            showSurvey = false,
            showTargetEditor = false,
            showUndoSnackbar = false,
            errorMessage = null,
            currentPageDate = LocalDate.now(),
            activeProgramPeriodization = null,
            restTimerDuration = 180,
            barbellWeight = 20.0,
            isDeletingWorkout = false,
            showTemplateOverwriteDialog = false,
            isSessionFinished = false,
            sessionSummary = null,
            nextDayTemplateId = null,
            muscleGroupTargetBaselines = persistentMapOf(),
            muscleGroupTargets = persistentMapOf(),
            exercisePickerQuery = "",
            exercisePickerResults = persistentMapOf(),
            exercisePickerSelected = persistentSetOf(),
            availableTemplatesByProgram = persistentMapOf(),
            showCopyOverwriteDialog = false,
            pendingCopyTargetDate = null,
            isEditingCompletedSession = false,
            weekSessionsDone = 0,
            weekSessionsTotal = 0
        )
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

    fun setBottomNavVisible(visible: Boolean) {
        _isBottomNavVisible.value = visible
    }
    fun setEditCompletedSession(enabled: Boolean) {
        _state.update { it.copy(isEditingCompletedSession = enabled) }
    }

    fun requestScrollToTop() {
        viewModelScope.launch { _scrollToTop.emit(Unit) }
    }

    fun startRestTimer(seconds: Int) {
        _state.update { it.copy(restTimerDuration = seconds) }
        // Picking a preset in the timer bar sets the default too — that is what the bar has
        // always claimed to do, and until AC3/AC4 the claim died with the process. Writing it
        // here rather than in the bar keeps the two entry points (bar and settings screen)
        // agreeing without either knowing about the other.
        viewModelScope.launch { userPrefsRepository.setRestTimerSeconds(seconds) }
        timerManager.startTimer(seconds)
        val intent = Intent(context, WorkoutTimerService::class.java).apply {
            action = "ACTION_START"
            putExtra("SECONDS", seconds)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
        else context.startService(intent)
    }

    val state: StateFlow<WorkoutSessionState> = _state.asStateFlow()
    // Tilføj efter _notesSaved declaration (omkring linje ~80):

    private val pageJobs = ConcurrentHashMap<LocalDate, Job>()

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
                        _dbSyncError.tryEmit("Failed to save changes")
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

        // 2. Legacy Migration
        val migrationJob = viewModelScope.launch(ioDispatcher) {
            try {
                loggingRepository.migrateLegacyBackoffs()
            } catch (e: Exception) {
                Log.e(TAG, "Legacy migration failed", e)
            }
        }

        // 3. Reorder Channel (NonCancellable drain)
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

        // 4. User Preferences
        viewModelScope.launch {
            userPrefsRepository.userPreferencesFlow.catch { e ->
                Log.e(
                    TAG, "UserPrefs flow crashed", e
                )
            }.collect { prefs ->
                _state.update {
                    it.copy(
                        barbellWeight = prefs.barbellWeight,
                        // AC3/AC4: the rest length is a setting now, so it arrives from
                        // DataStore rather than defaulting to 180 on every process start.
                        restTimerDuration = prefs.restTimerSeconds
                    )
                }
                _hiddenMuscleGroups.value = prefs.hiddenMuscleGroups
            }
        }

        // 5. Next Scheduled Day
        viewModelScope.launch {
            val nextId = loggingRepository.getNextScheduledDayId()
            _state.update { it.copy(nextDayTemplateId = nextId) }
        }

        // 6. Initial Preload
        viewModelScope.launch {
            migrationJob.join()
            preloadCompletedDayTypes()
            val today = LocalDate.now()
            preloadDates(setOf(today))
            delay(300)
            val weekStart = today.with(DayOfWeek.MONDAY)
            val weekDates = (0..6).map { weekStart.plusDays(it.toLong()) }.toSet()
            preloadDates(weekDates)
        }

        // 7. Observe Next Day Template
        observeNextDayTemplate()

        // 8. Muscle Group Targets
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

        // 9. Session Start Time (Process Death Recovery)
// 9. Session Start Time (Process Death Recovery)
        viewModelScope.launch {
            userPrefsRepository.getSessionStart().first()?.let { (time, date) ->
                val sixHoursInMs = 6 * 60 * 60 * 1000L
                if (System.currentTimeMillis() - time < sixHoursInMs && date >= LocalDate.now()
                        .minusDays(1)
                ) {
                    _state.update { it.copy(sessionStartTime = time) }
                } else {
                    userPrefsRepository.clearSessionStart()
                }
            }
        }

        // 10. Muscle Volume Stats — windowed on the ROTATION containing the day being viewed,
        // not on its calendar week. A Monday–Sunday window resets at a boundary the program does
        // not have: on an 8-day rotation it catches four training days some weeks and five
        // in others, so the bar swung ±20% on identical training. See RotationCalculator.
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
                _state.map { it.muscleGroupTargets }.distinctUntilChanged(),
                _state.map { it.activeProgramPeriodization }.distinctUntilChanged(),
                _hiddenMuscleGroups,
                // N1: the selected day's trained muscles. distinctUntilChanged on the
                // derived Set means this stream only re-emits on a day change or an
                // exercise-list change for that day — not on every page-cache write.
                _state.map { st ->
                    st.pageCache[st.currentPageDate]?.exercises
                        ?.mapNotNull { ex -> ex.template?.primaryMuscles }
                        ?.flatten()?.toSet() ?: emptySet<MuscleGroup>()
                }.distinctUntilChanged(),
                _rotationWindow
            ) { values ->
                @Suppress("UNCHECKED_CAST")
                val statsMap = values[0] as Map<MuscleGroup, Int>
                @Suppress("UNCHECKED_CAST")
                val targets = values[1] as Map<MuscleGroup, Int>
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
                // N1: include the day's muscles even with no hard-set stats / saved
                // target yet, so e.g. QUADS surfaces on a LOWER day instead of hiding
                // behind the horizontal fade. The hidden-toggle still wins.
                (statsMap.keys + targets.keys + dayMuscles)
                    .filter { !hidden.contains(it) }
                    .map { muscle ->
                        MuscleVolume(
                            muscleGroup = muscle,
                            hardSetsDone = statsMap[muscle] ?: 0,
                            weeklyTarget = RotationCalculator.scaleWeeklyTarget(
                                weeklyTarget = targets[muscle] ?: getDefaultTarget(muscle),
                                lengthDays = rotationDays
                            ),
                            isAutoAdjusted = isAuto
                        )
                    }
                    .sortedWith(
                        compareBy<MuscleVolume> { if (dayMuscles.contains(it.muscleGroup)) 0 else 1 }
                            .thenBy { it.muscleGroup.ordinal }
                    )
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

        // Sessions completed so far in the current ROTATION — the "session X of Y" chip on the
        // post-session report, and the gate on whether ADVANCE TO WEEK N is offered.
        //
        // Both halves were wrong. It counted over `today.with(DayOfWeek.MONDAY)` .. +6 days, and
        // an 8-day rotation lands five sessions in some calendar weeks and four in others, so the
        // gate on advancing the programme's week opened on a boundary the programme does not
        // have. And it was a one-shot read inside a flow keyed only on the periodization and the
        // date, neither of which changes when a workout is finished — so the chip read
        // "session 0 of 5" immediately after completing one.
        //
        // Both go away by using the same window the muscle bar above already uses and letting
        // Room's Flow re-emit on the completion write.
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
        // 12. Date rollover guard — lukker hullet "app i forgrund over midnat uden
        //     ON_RESUME". ON_RESUME (screen) dækker baggrund→forgrund; denne løkke
        //     dækker forgrund-over-midnat. delay suspenderer (blokerer ikke Main);
        //     +500ms buffer + coerceAtLeast(1000) forhindrer spin ved clock-skew.
        //     while(isActive) + CancellationException ved onCleared = clean exit.
        viewModelScope.launch {
            while (isActive) {
                val now = LocalDateTime.now()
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
    }

    fun toggleMuscleVisibility(muscle: MuscleGroup) {
        viewModelScope.launch { userPrefsRepository.toggleMuscleVisibility(muscle) }
    }

    private fun preloadCompletedDayTypes() {
        viewModelScope.launch(ioDispatcher) {
            val today = LocalDate.now()
            val start = today.minusDays(45)
            val end = today.plusDays(45)
            val newMap = analyticsRepository.getCompletedDayTypesInRange(start, end)
            _state.update { current ->
                val persistentMap = current.completedDayTypes as PersistentMap<LocalDate, String>
                current.copy(completedDayTypes = persistentMap.putAll(newMap))
            }
        }
    }

    /**
     * AC3/AC4: the body moved to `computeEffectiveTarget` in `data/models/MuscleGroupTarget.kt`
     * so the settings screen can ask for the same number instead of deriving its own. This
     * wrapper stays because the call site here has a `ProgramPeriodization`, not a multiplier.
     */
    private fun computeEffectiveTarget(
        muscle: MuscleGroup, periodization: ProgramPeriodization?, baselineFromDb: Int?
    ): Int = computeEffectiveTarget(
        muscle = muscle,
        baseline = baselineFromDb,
        volumeMultiplier = periodization?.weekConfig?.volumeMultiplier
    )

    fun setCurrentPageDate(date: LocalDate) {
        val oldWeek = _state.value.currentPageDate.with(DayOfWeek.MONDAY)
        val newWeek = date.with(DayOfWeek.MONDAY)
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
                _muscleVolumeTrigger.tryEmit(Unit)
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
            }
            _muscleVolumeTrigger.tryEmit(Unit)
        }
    }

    private val _activeInput = MutableStateFlow<ActiveInputTarget?>(null)
    val activeInput: StateFlow<ActiveInputTarget?> = _activeInput.asStateFlow()

    fun onContextAdd() {
        val step = when (_activeInput.value?.type) {
            AdjustType.WEIGHT -> _activeInput.value?.weightIncrement ?: 2.5
            AdjustType.REPS -> 1.0
            AdjustType.RPE -> 0.5
            else -> 0.0
        }
        if (step > 0) adjustActiveValueByStep(step)
    }

    fun onContextSub() {
        val step = when (_activeInput.value?.type) {
            AdjustType.WEIGHT -> -(_activeInput.value?.weightIncrement ?: 2.5)
            AdjustType.REPS -> -1.0
            AdjustType.RPE -> -0.5
            null -> 0.0
        }
        if (step != 0.0) adjustActiveValueByStep(step)
    }

    fun onNumpadNext(date: LocalDate) = onNextInputRequested(date)
    fun onNumpadKey(key: String) = onNumpadKeyPress(key)

    fun commitActiveInput(date: LocalDate) {
        val input = _activeInput.value ?: return
        _activeInput.value = null
        val pageState = _state.value.pageCache[date] ?: return
        val currentSet =
            pageState.exercises.flatMap { it.sets }.find { it.id == input.setId } ?: return
        when (input.type) {
            AdjustType.WEIGHT -> updateSetAtomically(
                input.setId,
                input.currentValue.toDoubleOrNull() ?: currentSet.weight,
                currentSet.reps,
                currentSet.rpe,
                date
            )

            AdjustType.REPS -> updateSetAtomically(
                input.setId,
                currentSet.weight,
                input.currentValue.toIntOrNull() ?: currentSet.reps,
                currentSet.rpe,
                date
            )

            AdjustType.RPE -> updateSetAtomically(
                input.setId,
                currentSet.weight,
                currentSet.reps,
                if (input.currentValue.isEmpty()) null else input.currentValue.toFloatOrNull()
                    ?: currentSet.rpe,
                date
            )
        }
    }

    /**
     * LX1: the first set still to be logged on [page], as a non-revealing target.
     *
     * Distinct from [findNextTarget], which answers "what comes *after* the set just
     * toggled" and so skips everything before it. Seeding must answer "what has not been
     * done yet", or logging set 2 first would leave set 1 unmarked forever.
     *
     * Auto-generated back-off sets count: they are real rows the lifter ticks off.
     */
    internal fun firstIncompleteTarget(page: WorkoutPageState): FocusTarget? {
        for (exercise in page.exercises) {
            val set = exercise.sets.firstOrNull { !it.isCompleted } ?: continue
            return FocusTarget(exercise.exercise.id, set.setNumber, reveal = false)
        }
        return null
    }

    private fun seedFocusTarget(date: LocalDate) {
        val page = _state.value.pageCache[date] ?: return
        if (page.isLoading && page.exercises.isEmpty()) return
        _activeFocusTarget.value = firstIncompleteTarget(page)
    }

    /** LX10: does this target still name a set on [page] that has not been logged? */
    internal fun FocusTarget.stillOpenOn(page: WorkoutPageState): Boolean =
        page.exercises
            .firstOrNull { it.exercise.id == exerciseId }
            ?.sets
            ?.any { it.setNumber == setNumber && !it.isCompleted } == true

    /**
     * Keeps the marker pointing at a set that still needs logging.
     *
     * LX1 shipped this as "seed when the target is null", which covered the case it was
     * written for — a page whose rows had not arrived when [setCurrentPageDate] ran — and
     * nothing else. LX10: that is not the invariant the grid now promises. Un-ticking a set
     * returns a null focus target from `computeToggleMutation`, so the marker vanished and
     * never came back: the page's exercise count had not changed, so the old null-check
     * never fired again. Swapping an exercise and undoing a delete left it pointing at a row
     * id that no longer existed, with the same result.
     *
     * Validating instead of null-checking covers all four. It does NOT override
     * `findNextTarget`: a target that still names an open set is left exactly as it is, so
     * ticking set 2 first keeps the marker moving forward rather than snapping back to set 1.
     */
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

    private fun findNextTarget(
        page: WorkoutPageState, currentExId: Long, currentSetId: Long
    ): FocusTarget? {
        val exercises = page.exercises
        val exIndex = exercises.indexOfFirst { it.exercise.id == currentExId }
        if (exIndex == -1) return null
        val currentEx = exercises[exIndex]
        val currentSetIndex = currentEx.sets.indexOfFirst { it.id == currentSetId }
        if (currentSetIndex != -1) {
            for (i in currentSetIndex + 1 until currentEx.sets.size) {
                if (!currentEx.sets[i].isCompleted) return FocusTarget(
                    currentExId, currentEx.sets[i].setNumber
                )
            }
        }
        for (i in exIndex + 1 until exercises.size) {
            val nextEx = exercises[i]
            val firstIncomplete = nextEx.sets.firstOrNull { !it.isCompleted }
            if (firstIncomplete != null) return FocusTarget(
                nextEx.exercise.id, firstIncomplete.setNumber
            )
        }
        return null
    }

    fun onNumpadKeyPress(key: String) {
        val current = _activeInput.value ?: return
        if (key == "." && current.currentValue.contains(".")) return
        val newValue = if (current.isFirstKeystroke) key else current.currentValue + key
        _activeInput.value = current.copy(currentValue = newValue, isFirstKeystroke = false)
    }

    fun onNumpadBackspace() {
        val current = _activeInput.value ?: return
        if (current.currentValue.isNotEmpty()) {
            val newValue = current.currentValue.dropLast(1)
            _activeInput.value =
                current.copy(currentValue = newValue, isFirstKeystroke = newValue.isEmpty())
        }
    }

    fun onNextInputRequested(date: LocalDate) {
        val current = _activeInput.value ?: return
        val pageState = _state.value.pageCache[date] ?: return
        val currentSet =
            pageState.exercises.flatMap { it.sets }.find { it.id == current.setId } ?: return
        val weight: Double
        val reps: Int
        val rpe: Float?
        when (current.type) {
            AdjustType.WEIGHT -> {
                weight = current.currentValue.toDoubleOrNull() ?: currentSet.weight; reps =
                    currentSet.reps; rpe = currentSet.rpe
            }

            AdjustType.REPS -> {
                weight = currentSet.weight; reps =
                    current.currentValue.toIntOrNull() ?: currentSet.reps; rpe = currentSet.rpe
            }

            AdjustType.RPE -> {
                weight = currentSet.weight; reps = currentSet.reps; rpe =
                    if (current.currentValue.isEmpty()) null else current.currentValue.toFloatOrNull()
                        ?: currentSet.rpe
            }
        }
        val metrics = SetMetricsCalculator.calculate(weight, reps, rpe)
        applyOptimisticSetUpdate(current.setId, date) { set ->
            set.copy(
                weight = weight,
                reps = reps,
                rpe = rpe,
                volume = metrics.volume,
                estimated1RM = metrics.estimated1RM,
                isAutoGenerated = false  // ✅ Bruger har overtaget sættet i UI RAM
            )
        }
        var nextInput: ActiveInputTarget? = null
        when (current.type) {
            AdjustType.WEIGHT -> nextInput =
                current.copy(type = AdjustType.REPS, currentValue = "", isFirstKeystroke = true)

            AdjustType.REPS -> nextInput =
                current.copy(type = AdjustType.RPE, currentValue = "", isFirstKeystroke = true)

            AdjustType.RPE -> {
                val freshExercises = _state.value.pageCache[date]?.exercises ?: run {
                    _activeInput.value = null; return
                }
                val freshExIndex =
                    freshExercises.indexOfFirst { it.exercise.id == current.exerciseId }
                if (freshExIndex != -1) {
                    val freshEx = freshExercises[freshExIndex]
                    val freshSetIndex = freshEx.sets.indexOfFirst { it.id == current.setId }
                    val fromSet = if (freshSetIndex != -1) freshSetIndex + 1 else 0
                    outer@ for (i in freshExIndex until freshExercises.size) {
                        val ex = freshExercises[i]
                        val start = if (i == freshExIndex) fromSet else 0
                        for (j in start until ex.sets.size) {
                            val s = ex.sets[j]
                            if (!s.isCompleted) {
                                val templateId = ex.exercise.exerciseId
                                val increment =
                                    _templateCache.value[templateId]?.preferredIncrementKg?.toDouble()
                                        ?: 2.5
                                nextInput = ActiveInputTarget(
                                    exerciseId = ex.exercise.id,
                                    setId = s.id,
                                    type = AdjustType.WEIGHT,
                                    currentValue = "",
                                    isFirstKeystroke = true,
                                    weightIncrement = increment
                                )
                                break@outer
                            }
                        }
                    }
                }
            }
        }
        _activeInput.value = nextInput
        persistSetUpdate(current.setId, weight, reps, rpe, date)
    }

    fun clearActiveInput() {
        _activeInput.value = null
    }

    private fun observeNextDayTemplate() {
        viewModelScope.launch(ioDispatcher) {
            combine(userPrefsRepository.userPreferencesFlow.map { it.nextWorkoutIndex }
                .distinctUntilChanged(),
                trainingProgramRepository.getActiveProgramFlow()) { index, program -> index to program }.collect { (index, program) ->
                val activeProgram = program ?: return@collect
                val days =
                    trainingProgramRepository.getWorkoutDaysForProgram(activeProgram.id).first()
                val nextDay = days.getOrNull(index) ?: days.firstOrNull()
                _state.update { it.copy(nextDayTemplateId = nextDay?.id) }
            }
        }
    }

    fun setActiveInput(exerciseId: Long, setId: Long, type: AdjustType, initialValue: String) {
        val page = _state.value.pageCache[_state.value.currentPageDate]
        val templateId =
            page?.exercises?.find { it.exercise.id == exerciseId }?.exercise?.exerciseId
        val increment =
            templateId?.let { _templateCache.value[it]?.preferredIncrementKg?.toDouble() } ?: 2.5
        _activeInput.value = ActiveInputTarget(
            exerciseId = exerciseId,
            setId = setId,
            type = type,
            currentValue = initialValue,
            weightIncrement = increment
        )
    }

    fun clearExercisePickerSelection() {
        _state.update { it.copy(exercisePickerSelected = persistentSetOf()) }
    }

    fun loadRecentCompletedSessions() {
        viewModelScope.launch {
            val sessions = loggingRepository.getRecentCompletedSessions(15)
            _state.update { it.copy(recentCompletedSessions = sessions.toImmutableList()) }
        }
    }

    fun clearRecentCompletedSessions() {
        _state.update { it.copy(recentCompletedSessions = persistentListOf()) }
    }

    fun adjustActiveValueByStep(step: Double) {
        _activeInput.update { input ->
            input ?: return@update null
            val page = _state.value.pageCache[_state.value.currentPageDate]
            val exWithSets = page?.exercises?.find { it.exercise.id == input.exerciseId }
            val set = exWithSets?.sets?.find { it.id == input.setId }
            val baseValue = if (input.currentValue.isEmpty()) {
                when (input.type) {
                    AdjustType.WEIGHT -> set?.weight?.takeIf { it > 0.0 }
                        ?: exWithSets?.exercise?.targetWeight ?: 0.0

                    AdjustType.REPS -> set?.reps?.toDouble()?.takeIf { it > 0.0 }
                        ?: exWithSets?.exercise?.targetReps?.toDouble() ?: 0.0

                    AdjustType.RPE -> set?.rpe?.toDouble()?.takeIf { it > 0.0 }
                        ?: exWithSets?.exercise?.targetRpe?.toDouble() ?: 0.0
                }
            } else input.currentValue.toDoubleOrNull() ?: return@update input
            val newValue = (baseValue + step).coerceAtLeast(0.0)
            val formatted = when (input.type) {
                AdjustType.WEIGHT -> formatWeight(newValue)
                AdjustType.REPS -> newValue.toInt().toString()
                AdjustType.RPE -> formatRpe(newValue.toFloat())
            }
            input.copy(currentValue = formatted, isFirstKeystroke = false)
        }
    }

    private val _scrollToToday = MutableSharedFlow<Unit>()
    val scrollToToday: SharedFlow<Unit> = _scrollToToday.asSharedFlow()
    fun requestScrollToToday() {
        viewModelScope.launch { _scrollToToday.emit(Unit) }
    }

    // ✅ Ekstraheret: Kun DB-persist, ingen state-mutation
    private fun persistSetUpdate(
        setId: Long, weight: Double, reps: Int, rpe: Float?, date: LocalDate
    ) {
        viewModelScope.launch {
            try {
                val deferred = resolvedBackoffIds[BackoffKey(date, setId)]
                val liveId = deferred?.await() ?: setId
                if (liveId > 0) {
                    loggingRepository.updateSetAtomically(liveId, weight, reps, rpe)
                    _muscleVolumeTrigger.tryEmit(Unit)
                } else {
                    val newDeferred = CompletableDeferred<Long>()
                    if (resolvedBackoffIds.putIfAbsent(
                            BackoffKey(date, setId), newDeferred
                        ) != null
                    ) {
                        val existing = resolvedBackoffIds[BackoffKey(date, setId)]
                        val resolvedId = existing?.await() ?: setId
                        if (resolvedId > 0) {
                            loggingRepository.updateSetAtomically(resolvedId, weight, reps, rpe)
                            _muscleVolumeTrigger.tryEmit(Unit)
                        }
                    } else {
                        try {
                            val page = _state.value.pageCache[date] ?: run {
                                resolvedBackoffIds.remove(BackoffKey(date, setId))
                                newDeferred.completeExceptionally(IllegalStateException("Page missing"))
                                return@launch
                            }
                            val exWithSet =
                                page.exercises.find { it.sets.any { s -> s.id == setId } } ?: run {
                                    resolvedBackoffIds.remove(BackoffKey(date, setId))
                                    newDeferred.completeExceptionally(IllegalStateException("Exercise missing"))
                                    return@launch
                                }
                            val targetSet = exWithSet.sets.find { it.id == setId } ?: run {
                                resolvedBackoffIds.remove(BackoffKey(date, setId))
                                newDeferred.completeExceptionally(IllegalStateException("Set missing"))
                                return@launch
                            }
                            val realId = loggingRepository.addSetToExerciseAndReturnId(
                                exWithSet.exercise.id,
                                targetSet.copy(id = 0L, isAutoGenerated = false)
                            )
                            newDeferred.complete(realId)
                            _state.update { current ->
                                val p = current.pageCache[date] ?: return@update current
                                val persistentList = p.exercises as PersistentList<ExerciseWithSets>
                                val updatedExercises = persistentList.map { ex ->
                                    if (ex.exercise.id != exWithSet.exercise.id) ex
                                    else {
                                        val setPersistent = ex.sets as PersistentList<SetInput>
                                        ex.copy(sets = setPersistent.map { s ->
                                            if (s.id == setId) s.copy(
                                                id = realId, isAutoGenerated = false
                                            ) else s
                                        }.toImmutableList())
                                    }
                                }.toImmutableList()
                                val persistentCache =
                                    current.pageCache as PersistentMap<LocalDate, WorkoutPageState>
                                current.copy(
                                    pageCache = persistentCache.put(
                                        date, p.copy(exercises = updatedExercises)
                                    )
                                )
                            }
                            _muscleVolumeTrigger.tryEmit(Unit)
                        } catch (e: Exception) {
                            newDeferred.completeExceptionally(e)
                            resolvedBackoffIds.remove(BackoffKey(date, setId))
                            Log.e(TAG, "Ghost set materialization failed", e)
                            invalidateCache(date)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "persistSetUpdate failed", e)
                invalidateCache(date)
            }
        }
    }

    fun updateSetAtomically(setId: Long, weight: Double, reps: Int, rpe: Float?, date: LocalDate) {
        val metrics = SetMetricsCalculator.calculate(weight, reps, rpe)
        applyOptimisticSetUpdate(setId, date) { set ->
            set.copy(
                weight = weight,
                reps = reps,
                rpe = rpe,
                volume = metrics.volume,
                estimated1RM = metrics.estimated1RM,
                isAutoGenerated = false
            )
        }
        persistSetUpdate(setId, weight, reps, rpe, date)
    }

    private fun addPageToCacheLimited(
        currentCache: ImmutableMap<LocalDate, WorkoutPageState>,
        date: LocalDate,
        pageState: WorkoutPageState,
        visibleDates: Set<LocalDate> = emptySet(),
        today: LocalDate = LocalDate.now()
    ): Pair<ImmutableMap<LocalDate, WorkoutPageState>, List<LocalDate>> {
        var newCache =
            (currentCache as PersistentMap<LocalDate, WorkoutPageState>).put(date, pageState)
        if (newCache.size > MAX_PAGE_CACHE_SIZE) {
            val weekStart = today.with(DayOfWeek.MONDAY)
            val weekDates = (0..6).map { weekStart.plusDays(it.toLong()) }.toSet()
            val protected = weekDates + today + date + visibleDates + visibleDates.flatMap {
                listOf(
                    it.minusDays(1), it.plusDays(1)
                )
            }
            val candidates = newCache.filterKeys { it !in protected }
            if (candidates.isNotEmpty()) {
                val oldestEntry = candidates.minByOrNull { (_, state) -> state.loadedAt }
                oldestEntry?.let { (key, _) ->
                    newCache = newCache.remove(key)
                    return newCache to listOf(key)
                }
            }
        }
        return newCache to emptyList()
    }

    fun dismissSessionSummary() {
        _state.update { it.copy(isSessionFinished = false, sessionSummary = null) }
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
                val updatedProgram = program.copy(
                    blockType = newBlockType.name,
                    weekInBlock = newWeekInBlock,
                    currentWeek = newMacroWeek
                )
                programRepository.updateProgram(updatedProgram)
            } catch (e: Exception) {
                Log.e(TAG, "Week advance failed", e)
            }
        }
    }

    fun preloadDates(visibleDates: Set<LocalDate>) {
        val today = LocalDate.now()
        val protectedDates = visibleDates + setOf(today, today.minusDays(1), today.plusDays(1))
        viewModelScope.launch(ioDispatcher) {
            val rangeStart = visibleDates.minOrNull() ?: return@launch
            val rangeEnd = visibleDates.maxOrNull() ?: return@launch
            val delta = analyticsRepository.getCompletedDayTypesInRange(rangeStart, rangeEnd)
            if (delta.isNotEmpty()) {
                _state.update { current ->
                    val persistentMap =
                        current.completedDayTypes as PersistentMap<LocalDate, String>
                    current.copy(completedDayTypes = persistentMap.putAll(delta))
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
                        visibleDates, LocalDate.now()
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
                // ═══════════════════════════════════════════════════════
                // PHASE 1: DB + IO
                // ═══════════════════════════════════════════════════════
                val dbResult: PageLoadDbResult? = withContext(ioDispatcher) {
                    val workout =
                        loggingRepository.getWorkoutByDate(date) ?: return@withContext null

                    val exercisesWithSets = loggingRepository.getExercisesWithSetsSync(workout.id)
                    val exercises = exercisesWithSets.map { it.exercise }
                    val templateIds = exercises.map { it.exerciseId }.distinct()
                    val missingTplIds = templateIds.filter { it !in _templateCache.value }
                    val missingPrIds =
                        templateIds.filter { PrKey(workout.id, it) !in _prCache.value }

                    // ✅ FIX 1: blockPrs awaites HER og gemmes i PageLoadDbResult
                    val blockType = _state.value.activeProgramPeriodization?.blockType?.name

                    val (fetchedTemplates, fetchedHistory, fetchedPRs, fetchedBlockPRs) = coroutineScope {
                        val tpl = async {
                            if (missingTplIds.isNotEmpty()) exerciseRepository.getExercisesByIds(
                                missingTplIds.toSet()
                            ).associateBy { it.id } else emptyMap<Long, Exercise?>() // ✅ Eksplicit type
                        }
                        val hist = async {
                            if (templateIds.isNotEmpty()) loggingRepository.getExercisesHistory(
                                templateIds, date
                            ) else emptyMap<Long, List<SetInput>>() // ✅ Eksplicit type
                        }
                        // Both historical bests leave THIS workout out. Sets are persisted as they
                        // are logged, so including it makes "did I beat my best" unsatisfiable.
                        val prs = async {
                            if (missingPrIds.isNotEmpty()) loggingRepository.getPersonalRecordsForExercises(
                                missingPrIds,
                                excludeWorkoutId = workout.id
                            ) else emptyMap<Long, Double>() // ✅ Eksplicit type
                        }

                        // ✅ FIX 1: async + await i samme coroutineScope
                        val blockPrs = async {
                            if (blockType != null && templateIds.isNotEmpty()) {
                                workoutRepository.getBlockPRsForExercises(
                                    templateIds,
                                    blockType,
                                    excludeWorkoutId = workout.id
                                )
                            } else emptyMap<Long, Double>() // ✅ FIX: Eksplicit type forhindrer 'Any'
                        }

                        Quad(tpl.await(), hist.await(), prs.await(), blockPrs.await())
                    }

                    if (fetchedTemplates.isNotEmpty()) _templateCache.update { it + fetchedTemplates }
                    if (fetchedPRs.isNotEmpty()) _prCache.update { cache ->
                        cache + fetchedPRs.mapKeys { (exerciseId, _) ->
                            PrKey(workout.id, exerciseId)
                        }
                    }

                    PageLoadDbResult(
                        workout = workout,
                        exercisesWithSets = exercisesWithSets,
                        tplSnapshot = _templateCache.value + fetchedTemplates,
                        histSnapshot = fetchedHistory,
                        // Flattened back to exerciseId: every exercise on this page belongs to
                        // this workout, so the workout half of the key is constant here.
                        prSnapshot = _prCache.value
                            .filterKeys { it.workoutId == workout.id }
                            .mapKeys { it.key.exerciseId } + fetchedPRs,
                        blockPrSnapshot = fetchedBlockPRs          // ✅ FIX 4: gemt
                    )
                }

                // ═══════════════════════════════════════════════════════
                // PHASE 2: CPU-beregninger på Default-dispatcher
                // ═══════════════════════════════════════════════════════
                val pageState: WorkoutPageState =
                    if (dbResult == null) WorkoutPageState.empty(date)
                    else withContext(defaultDispatcher) {
                        val workout = dbResult.workout
                        val exercisesWithSets = dbResult.exercisesWithSets
                        val tplSnapshot = dbResult.tplSnapshot
                        val histSnapshot = dbResult.histSnapshot
                        val prSnapshot = dbResult.prSnapshot
                        val blockPrSnapshot = dbResult.blockPrSnapshot   // ✅ FIX 3: tilgængelig
                        val exercises = exercisesWithSets.map { it.exercise }

                        val setsMap =
                            exercisesWithSets.associate { it.exercise.id to it.sets.sortedBy { s -> s.setNumber } }

                        val displayList = exercises.map { ex ->
                            val sets = setsMap[ex.id] ?: emptyList()
                            val history = histSnapshot[ex.exerciseId] ?: emptyList()
                            val historicalBest = prSnapshot[ex.exerciseId] ?: 0.0
                            val currentBest =
                                sets.filter { it.isCompleted }.maxOfOrNull { it.estimated1RM } ?: 0.0

                            val parsedStrategy =
                                ex.progressionStrategyJson?.takeIf { it.isNotBlank() }
                                    ?.let { json ->
                                        _strategyParseCache[json] ?: runCatching {
                                            jsonParser.decodeFromString<ProgressionStrategy>(json)
                                        }.getOrElse {
                                            runCatching {
                                                jsonParser.decodeFromString<ProgressionStrategy.RpeAuto>(
                                                    json
                                                ) as ProgressionStrategy
                                            }.getOrNull()
                                        }?.also { _strategyParseCache[json] = it }
                                    } ?: _fallbackStrategyCache[ex.exerciseId] ?: run {
                                    if (ex.backoffPercentage != null && ex.backoffPercentage > 0f) {
                                        val fallback = ProgressionStrategy.RpeAuto(
                                            targetReps = ex.targetReps,
                                            targetRpe = ex.targetRpe ?: 8f,
                                            backoffPercentage = ex.backoffPercentage,
                                            backoffSetCount = ex.backoffSetCount ?: 2,
                                            smallestIncrementKg = tplSnapshot[ex.exerciseId]?.preferredIncrementKg?.toFloat()
                                                ?: 2.5f
                                        )
                                        _fallbackStrategyCache[ex.exerciseId] = fallback; fallback
                                    } else null
                                }

                            val activePeriodization = _state.value.activeProgramPeriodization

                            val parsedPreset = resolveProgressionPreset(
                                jsonParser = jsonParser,
                                storedPreset = ex.progressionPreset,
                                strategyJson = ex.progressionStrategyJson,
                                blockType = activePeriodization?.blockType ?: BlockType.ACCUMULATION,
                                weekInBlock = activePeriodization?.weekInBlock ?: 1
                            )

                            val activeStrategy =
                                (parsedStrategy as? ProgressionStrategy.RpeAuto)?.let {
                                    adjustStrategyForBlock(it, activePeriodization, parsedPreset)
                                } ?: parsedStrategy

                            val targetDisplay = if (workout.isCompleted) {
                                val completedManual = sets.filter { it.isCompleted && !it.isAutoGenerated }
                                val topSet = completedManual.maxByOrNull { it.estimated1RM }
                                topSet?.let { top ->
                                    val rpeStr = top.rpe?.let { r -> " @${formatRpe(r)}" } ?: ""
                                    val topStr = "${formatWeight(top.weight)}×${top.reps}$rpeStr"
                                    when {
                                        completedManual.size <= 1 -> "✓ $topStr"
                                        completedManual.distinctBy { it.weight to it.reps }.size == 1 ->
                                            "✓ ${completedManual.size} × $topStr"
                                        else -> "✓ Top $topStr"
                                    }
                                }
                            } else {
                                buildTargetDisplay(
                                    ex.nextSessionTargetWeight,
                                    ex.nextSessionTargetReps,
                                    ex.nextSessionTargetRpe,
                                    activeStrategy,
                                    activePeriodization
                                )
                            }

                            val template = tplSnapshot[ex.exerciseId] ?: Exercise(
                                id = ex.exerciseId,
                                name = "Unknown Exercise",
                                primaryMuscles = persistentListOf(),
                                brand = null,
                                equipment = null
                            )

                            // ✅ FIX 2: Ingen async her — blockPrSnapshot er allerede loadet i IO-fasen

                            ExerciseWithSets(
                                clientId = getOrCreateClientId(ex.id),
                                exercise = ex,
                                blockBest1RM = blockPrSnapshot[ex.exerciseId] ?: 0.0,  // ✅ FIX 3
                                template = template,
                                sets = sets.toImmutableList(),
                                history = history.toImmutableList(),
                                suggestedWeight = calculateLoadSuggestion(
                                    ex, history, historicalBest, parsedStrategy
                                ),
                                isPrInSession = currentBest > historicalBest && historicalBest > 0.0,
                                historicalBest1RM = historicalBest,
                                fatigueStatus = AnalyticsCalculator.checkFatigue(
                                    currentBest, historicalBest
                                ),
                                progressionStrategy = activeStrategy,
                                progressionPreset = parsedPreset,
                                targetDisplay = targetDisplay
                            )
                        }

                        val displayListWithBackoffs =
                            if (workout.isCompleted) displayList else displayList.map { exWithSets ->
                                val strategy =
                                    exWithSets.progressionStrategy as? ProgressionStrategy.RpeAuto
                                        ?: return@map exWithSets
                                val set1 = exWithSets.sets.firstOrNull { it.setNumber == 1 }
                                    ?: return@map exWithSets
                                val metrics = ProgressionEngine.calculatePreviewBackoffs(
                                    set1.weight,
                                    set1.rpe ?: strategy.targetRpe,
                                    strategy,
                                )
                                if (metrics.isEmpty()) return@map exWithSets

                                val desiredTotal = 1 + metrics.size
                                val existingCount = exWithSets.sets.size
                                if (existingCount >= desiredTotal) return@map exWithSets

                                val missingCount = desiredTotal - existingCount
                                val maxSetNumber = exWithSets.sets.maxOf { it.setNumber }
                                val newBackoffs = buildPreviewSetInputs(
                                    metrics.take(missingCount),
                                    exWithSets.exercise.id,
                                    maxSetNumber + 1
                                )
                                exWithSets.copy(sets = (exWithSets.sets + newBackoffs).toImmutableList())
                            }

                        WorkoutPageState(
                            date = date,
                            isLoading = false,
                            workout = workout,
                            exercises = displayListWithBackoffs.toImmutableList(),
                            totalVolume = displayListWithBackoffs.sumOf {
                                it.sets.filter { s -> s.isCompleted }.sumOf { s -> s.volume }
                            },
                            hasWorkout = true,
                            loadedAt = System.currentTimeMillis()
                        )
                    }

                // ═══════════════════════════════════════════════════════
                // STATE UPDATE
                // ═══════════════════════════════════════════════════════
                if (loadGenerations[date]?.get() == thisLoadId) {
                    var evictedKeys: List<LocalDate> = emptyList()
                    _state.update { s ->
                        val (newCache, evicted) = addPageToCacheLimited(
                            s.pageCache, date, pageState, visibleDates, LocalDate.now()
                        )
                        evictedKeys = evicted; s.copy(pageCache = newCache)
                    }
                    evictedKeys.forEach { evictedDate ->
                        loadGenerations.remove(evictedDate)
                        resolvedBackoffIds.keys.removeAll { it.date == evictedDate }
                        pendingBackoffDeletes.removeAll { it.date == evictedDate }
                        pageJobs[evictedDate]?.cancel(); pageJobs.remove(evictedDate)
                    }
                    if (_state.value.pageCache.size > 25 || _strategyParseCache.size > 100) {
                        viewModelScope.launch(defaultDispatcher) { pruneSupportCaches() }
                    }
                    _muscleVolumeTrigger.tryEmit(Unit)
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
                                visibleDates, LocalDate.now()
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
                    if (_state.value.pageCache.size > 25 || _strategyParseCache.size > 100) {
                        viewModelScope.launch(defaultDispatcher) { pruneSupportCaches() }
                    }
                }
            }
        }
    }

    fun addExercisesToWorkout(exerciseIds: List<Long>, date: LocalDate) {
        viewModelScope.launch {
            val missingIds = exerciseIds.filter { it !in _templateCache.value }.toSet()
            if (missingIds.isNotEmpty()) {
                val fetched = withContext(ioDispatcher) {
                    exerciseRepository.getExercisesByIds(missingIds).associateBy { it.id }
                }
                _templateCache.update { it + fetched }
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
                val template = _templateCache.value[templateId] ?: Exercise(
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
                clientIdCache[tempExId] = clientId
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
                    targetDisplay = "Plan: 8 reps @ 8"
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
                val template = _templateCache.value[tempItem.exercise.exerciseId]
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
                    val clientId =
                        clientIdCache.remove(tempItem.exercise.id) ?: java.util.UUID.randomUUID()
                            .toString()
                    clientIdCache[result.plannedExerciseId] = clientId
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
                _muscleVolumeTrigger.tryEmit(Unit)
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
                tempItems.forEach { clientIdCache.remove(it.exercise.id) }
            }
        }
    }

    private fun buildTargetDisplay(
        nextWeight: Double?,
        nextReps: Int?,
        nextRpe: Float?,
        strategy: ProgressionStrategy?,
        periodization: ProgramPeriodization?
    ): String? {
        val isDeload = periodization?.blockType == BlockType.DELOAD
        val prefix = if (isDeload) "Deload " else "→ "   // K8: kolon fjernet → matcher strategy-grenen
        if (nextWeight != null && nextWeight > 0 && nextReps != null && nextRpe != null) {
            return "$prefix${formatWeight(nextWeight)}×$nextReps @${formatRpe(nextRpe)}" // K8: SSOT formatters
        }
        if (strategy is ProgressionStrategy.RpeAuto) {
            val backoffStr = if (strategy.backoffSetCount > 0) String.format(
                Locale.US, " + %d×%.0f%%×%d", strategy.backoffSetCount, strategy.backoffPercentage * 100, strategy.targetReps
            ) else ""
            return "${if (isDeload) "Deload " else ""}Plan: ${strategy.targetReps} reps @ ${formatRpe(strategy.targetRpe)}$backoffStr"
        }
        return null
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

    fun addSet(plannedExerciseId: Long, date: LocalDate) {
        if (plannedExerciseId < 0) return
        viewModelScope.launch {
            val currentPage = _state.value.pageCache[date] ?: return@launch
            val tempId = nextTempId()
            val insertDeferred = CompletableDeferred<Long>()
            resolvedBackoffIds[BackoffKey(date, tempId)] = insertDeferred
            val targetExercise = currentPage.exercises.find { it.exercise.id == plannedExerciseId }
                ?: run { resolvedBackoffIds.remove(BackoffKey(date, tempId)); return@launch }
            val currentSets = targetExercise.sets
            val manualSets = currentSets.filter { !it.isAutoGenerated }
            val lastManualSet = manualSets.maxByOrNull { it.setNumber }
            val newSetNumber = (manualSets.maxOfOrNull { it.setNumber } ?: 0) + 1
            val newSet = SetInput(
                id = tempId,
                plannedExerciseId = plannedExerciseId,
                setNumber = newSetNumber,
                weight = lastManualSet?.weight ?: targetExercise.exercise.targetWeight ?: 0.0,
                reps = lastManualSet?.reps ?: targetExercise.exercise.targetReps,
                rpe = lastManualSet?.rpe ?: targetExercise.exercise.targetRpe,
                volume = 0.0,
                estimated1RM = 0.0,
                isCompleted = false,
                isAutoGenerated = false
            )

            _state.update { state ->
                val page = state.pageCache[date] ?: return@update state
                val freshEx = page.exercises.find { it.exercise.id == plannedExerciseId }
                    ?: return@update state
                val cleanedSets = freshEx.sets.filter { !(it.isAutoGenerated && !it.isCompleted) }
                val persistentList = page.exercises as PersistentList<ExerciseWithSets>
                val updatedExercises = persistentList.map { ex ->
                    if (ex.exercise.id == plannedExerciseId) ex.copy(sets = (cleanedSets + newSet).toImmutableList()) else ex
                }.toImmutableList()
                val persistentCache = state.pageCache as PersistentMap<LocalDate, WorkoutPageState>
                state.copy(
                    pageCache = persistentCache.put(
                        date, page.copy(exercises = updatedExercises)
                    )
                )
            }

            try {
                val realId = loggingRepository.addSetToExerciseAndReturnId(
                    plannedExerciseId, newSet.copy(id = 0L)
                )
                insertDeferred.complete(realId)
                resolvedBackoffIds.remove(BackoffKey(date, tempId))
                _state.update { current ->
                    val page = current.pageCache[date] ?: return@update current
                    val ex = page.exercises.find { it.exercise.id == plannedExerciseId }
                    if (ex == null || ex.sets.none { it.id == tempId }) return@update current
                    _activeInput.update { active -> if (active?.setId == tempId) active.copy(setId = realId) else active }
                    val fixedExercises = page.exercises.map { e ->
                        if (e.exercise.id != plannedExerciseId) e
                        else e.copy(sets = e.sets.map { s -> if (s.id == tempId) s.copy(id = realId) else s }
                            .toImmutableList())
                    }
                    val persistentCache =
                        current.pageCache as PersistentMap<LocalDate, WorkoutPageState>
                    current.copy(
                        pageCache = persistentCache.put(
                            date, page.copy(exercises = fixedExercises.toImmutableList())
                        )
                    )
                }
                var survivedInState = false
                toggleMutex.withLock {
                    survivedInState =
                        _state.value.pageCache[date]?.exercises?.find { it.exercise.id == plannedExerciseId }?.sets?.any { it.id == realId } == true
                }
                if (!survivedInState) {
                    loggingRepository.deleteSet(realId)
                    Log.w(TAG, "Zombie Guard: Deleted orphaned realId $realId")
                } else {
                    _muscleVolumeTrigger.tryEmit(Unit)
                }
            } catch (e: CancellationException) {
                insertDeferred.completeExceptionally(e); resolvedBackoffIds.remove(
                    BackoffKey(
                        date, tempId
                    )
                ); throw e
            } catch (e: Exception) {
                insertDeferred.completeExceptionally(e); resolvedBackoffIds.remove(
                    BackoffKey(
                        date, tempId
                    )
                ); Log.e(TAG, "Error adding set", e); invalidateCache(date)
            }
        }
    }

    private fun buildPreviewSetInputs(
        metrics: List<ProgressionEngine.BackoffMetrics>,
        plannedExerciseId: Long,
        startingSetNumber: Int
    ): ImmutableList<SetInput> = metrics.mapIndexed { index, m ->
        val setNumber = startingSetNumber + index
        SetInput(
            id = -(kotlin.math.abs(plannedExerciseId) * 1_000_000L + setNumber),
            plannedExerciseId = plannedExerciseId,
            setNumber = setNumber,
            weight = m.weight,
            reps = m.reps,
            rpe = m.rpe,
            isAutoGenerated = true,
            isCompleted = false,
            volume = 0.0,
            estimated1RM = 0.0
        )
    }.toImmutableList()

    private fun applyOptimisticSetUpdate(
        setId: Long, date: LocalDate, transform: (SetInput) -> SetInput
    ) {
        val isActivelyTyping = _activeInput.value?.setId == setId
        _state.update { current ->
            val page = current.pageCache[date] ?: return@update current
            val exerciseWithSets = page.exercises.find { ex -> ex.sets.any { it.id == setId } }
                ?: return@update current
            val isSet1 = exerciseWithSets.sets.find { it.id == setId }?.setNumber == 1
            val shouldRecomputeDerived = !isActivelyTyping || isSet1
            val newSets =
                exerciseWithSets.sets.map { set -> if (set.id == setId) transform(set) else set }
            val finalSets: ImmutableList<SetInput> = if (shouldRecomputeDerived) {
                val updatedSet1 =
                    if (isSet1) newSets.find { it.id == setId } else newSets.find { it.setNumber == 1 }
                val strategy = exerciseWithSets.progressionStrategy as? ProgressionStrategy.RpeAuto
                val hasCompletedAuto = newSets.any { it.isAutoGenerated && it.isCompleted }
                val maxExistingSet =
                    newSets.filter { !it.isAutoGenerated }.maxOfOrNull { it.setNumber } ?: 0
                val precomputedBackoffs: List<SetInput>? =
                    if (isSet1 && updatedSet1 != null && strategy != null && strategy.backoffSetCount > 0 && !hasCompletedAuto) {
                        val metrics = ProgressionEngine.calculatePreviewBackoffs(
                            updatedSet1.weight,
                            updatedSet1.rpe ?: strategy.targetRpe,
                            strategy,
                        )
                        buildPreviewSetInputs(
                            metrics, exerciseWithSets.exercise.id, maxExistingSet + 1
                        )
                    } else null
                if (precomputedBackoffs != null) {
                    val preserved = newSets.filter { !it.isAutoGenerated || it.isCompleted }
                    (preserved + precomputedBackoffs).toImmutableList()
                } else newSets.toImmutableList()
            } else newSets.toImmutableList()
            val historicalBest = _prCache.value[
                PrKey(
                    exerciseWithSets.exercise.workoutId,
                    exerciseWithSets.exercise.exerciseId
                )
            ] ?: 0.0
            val currentBest =
                finalSets.filter { it.isCompleted }.maxOfOrNull { it.estimated1RM } ?: 0.0
            val newExercises = page.exercises.map { ex ->
                if (ex.exercise.id != exerciseWithSets.exercise.id) ex
                else {
                    // 🔥 RENSNING: Preset forbliver uændret. Logning er ikke et strategisk override.
                    ex.copy(
                        sets = finalSets,
                        isPrInSession = currentBest > historicalBest && historicalBest > 0.0,
                        fatigueStatus = AnalyticsCalculator.checkFatigue(
                            currentBest, historicalBest
                        )
                    )
                }
            }
            val newTotalVolume = if (shouldRecomputeDerived) {
                val oldSet = exerciseWithSets.sets.find { it.id == setId } ?: return@update current
                val newSet = finalSets.find { it.id == setId } ?: return@update current
                val oldCompletedVol = if (oldSet.isCompleted) oldSet.volume else 0.0
                val newCompletedVol = if (newSet.isCompleted) newSet.volume else 0.0
                (page.totalVolume - oldCompletedVol + newCompletedVol).coerceAtLeast(0.0)
            } else page.totalVolume
            val persistentCache = current.pageCache as PersistentMap<LocalDate, WorkoutPageState>
            current.copy(
                pageCache = persistentCache.put(
                    date, page.copy(
                        exercises = newExercises.toImmutableList(), totalVolume = newTotalVolume
                    )
                )
            )
        }
    }

    fun loadExercisesForPicker() {
        viewModelScope.launch {
            val all = exerciseRepository.allExercises.first()
            val grouped = all.groupBy { it.primaryMuscles.firstOrNull() ?: MuscleGroup.CORE }
                .mapValues { it.value.toImmutableList() }.toImmutableMap()
            _state.update { it.copy(exercisePickerResults = grouped) }
        }
    }

    // ─── SET DELETE UNDO (#8 audit) ─────────────────────────────────────────
    // Owner decision: immediate delete + Snackbar UNDO, in-memory re-insert (no
    // soft-delete column, no migration). Payload captured BEFORE delete so undo
    // restores the exact row incl. original id; numbering is restored from the
    // pre-delete order (delete renumbers the tail down by one).
    // ─── SET DELETE UNDO (#8, owner) ────────────────────────────────────────
    // Immediate delete + Snackbar UNDO. In-memory re-insert, ingen migration:
    // payload fanges FØR delete (originalt id + original rækkefølge); undo
    // genindsætter rækken og genskaber setNumber fra originalOrder — delete's
    // egen renumbering (deleteSetAndRenumber) er urørt.
    fun deleteSetWithUndo(setId: Long, date: LocalDate) {
        val page = _state.value.pageCache[date] ?: return
        val ex = page.exercises.find { it.sets.any { s -> s.id == setId } } ?: return
        val deleted = ex.sets.find { it.id == setId } ?: return
        pendingSetUndo = SetUndoPayload(
            date,
            deleted,
            ex.sets.sortedBy { it.setNumber }.map { it.id }
        )
        onDeleteSet(setId, date)
        _setDeletedEvent.tryEmit(Unit)
    }

    fun undoSetDelete() {
        val payload = pendingSetUndo ?: return
        pendingSetUndo = null
        viewModelScope.launch {
            try {
                withContext(ioDispatcher) {
                    loggingRepository.restoreSet(payload.deletedSet)
                    payload.originalOrder.forEachIndexed { index, id ->
                        loggingRepository.updateSetNumber(id, index + 1)
                    }
                }
                invalidateCache(payload.date)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Set undo failed", e)
                invalidateCache(payload.date)
            }
        }
    }


    fun onDeleteSet(setId: Long, date: LocalDate) {
        viewModelScope.launch {
            var newFocusTarget: FocusTarget? = _activeFocusTarget.value
            val dbDeleteQueue = mutableListOf<Long>()
            val tempZombieKeys = mutableListOf<BackoffKey>()

            toggleMutex.withLock {
                _state.update { currentState ->
                    val page = currentState.pageCache[date] ?: return@update currentState
                    val deletedSet = page.exercises.flatMap { it.sets }.find { it.id == setId }
                    val currentTarget = _activeFocusTarget.value

                    newFocusTarget = if (deletedSet != null) {
                        when {
                            currentTarget?.exerciseId != deletedSet.plannedExerciseId -> currentTarget
                            currentTarget.setNumber > deletedSet.setNumber -> currentTarget.copy(
                                setNumber = currentTarget.setNumber - 1
                            )

                            currentTarget.setNumber == deletedSet.setNumber -> if (deletedSet.setNumber > 1) currentTarget.copy(
                                setNumber = deletedSet.setNumber - 1
                            ) else null

                            else -> currentTarget
                        }
                    } else currentTarget

                    val updatedExercises = page.exercises.map { exerciseWithSets ->
                        if (exerciseWithSets.sets.any { it.id == setId }) {
                            val setsAfterDelete = exerciseWithSets.sets.filter { it.id != setId }

                            val wasSet1 = deletedSet?.setNumber == 1
                            val hasManualSets = setsAfterDelete.any { !it.isAutoGenerated }

                            // Zombie cleanup: Fjern auto-genererede sæt, der mister deres anker
                            val cleanedSets = if (wasSet1 || !hasManualSets) {
                                setsAfterDelete.filter { !it.isAutoGenerated || it.isCompleted }
                            } else {
                                setsAfterDelete
                            }

                            // Identificér de fjernede zombiesæt til asynkron oprydning
                            val removedZombies = setsAfterDelete.filter {
                                it.isAutoGenerated && !it.isCompleted && it !in cleanedSets
                            }

                            removedZombies.forEach { zombie ->
                                if (zombie.id > 0) {
                                    dbDeleteQueue.add(zombie.id)
                                } else {
                                    tempZombieKeys.add(BackoffKey(date, zombie.id))
                                }
                            }

                            val updatedSets = cleanedSets.sortedBy { it.setNumber }
                                .mapIndexed { index, set -> set.copy(setNumber = index + 1) }
                                .toImmutableList()

                            exerciseWithSets.copy(sets = updatedSets)
                        } else exerciseWithSets
                    }

                    val newTotalVolume = updatedExercises.sumOf {
                        it.sets.filter { s -> s.isCompleted }.sumOf { s -> s.volume }
                    }
                    val hasCompletedSets =
                        updatedExercises.flatMap { it.sets }.any { it.isCompleted }

                    val persistentCache =
                        currentState.pageCache as PersistentMap<LocalDate, WorkoutPageState>
                    currentState.copy(
                        pageCache = persistentCache.put(
                            date, page.copy(
                                exercises = updatedExercises.toImmutableList(),
                                totalVolume = newTotalVolume
                            )
                        ),
                        sessionStartTime = if (!hasCompletedSets) 0L else currentState.sessionStartTime
                    )
                }

                _activeFocusTarget.value = newFocusTarget
                if (_activeInput.value?.setId == setId) _activeInput.value = null

                try {
                    // 1. Slet det primære sæt fra DB
                    loggingRepository.deleteSet(setId)

                    // 2. Slet materialiserede zombie-sæt fra DB (ID > 0)
                    dbDeleteQueue.forEach { zombieId ->
                        try {
                            loggingRepository.deleteSet(zombieId)
                        } catch (e: Exception) {
                            Log.w(TAG, "Failed to delete zombie set $zombieId", e)
                        }
                    }

                    // 3. Neutraliser pending materialization for zombie-sæt med tempIds (ID < 0)
                    // Forhindrer at de genopstår via CompletableDeferred i toggle/update flows
                    tempZombieKeys.forEach { key ->
                        resolvedBackoffIds.remove(key)
                        pendingBackoffDeletes.add(key)
                    }

                    _muscleVolumeTrigger.tryEmit(Unit)
                } catch (e: Exception) {
                    Log.e(TAG, "Error deleting set from DB, rolling back", e)
                    invalidateCache(date)
                }
            }
        }
    }

    fun refreshToday() {
        val realToday = LocalDate.now()
        if (_reactiveToday.value != realToday) {
            _reactiveToday.value = realToday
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

    fun filterExercisePicker(query: String) {
        viewModelScope.launch {
            exerciseRepository.allExercises.first().let { all ->
                val q = query.trim()
                val filtered = if (q.isBlank()) all else all.filter { ex ->
                    ex.name.contains(q, ignoreCase = true) ||
                            ex.brand?.contains(q, ignoreCase = true) == true ||
                            ex.equipment?.name?.contains(q, ignoreCase = true) == true ||
                            ex.primaryMuscles.any { it.name.contains(q, ignoreCase = true) }
                }
                val grouped =
                    filtered.groupBy { it.primaryMuscles.firstOrNull() ?: MuscleGroup.CORE }
                        .mapValues { it.value.toImmutableList() }.toImmutableMap()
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

    /**
     * @param now stamped onto the toggled set's `updatedAt`, mirroring what
     *   `WorkoutDao.updateCompleted(id, completed, now)` writes to the row. The in-memory copy
     *   used to keep whatever `updatedAt` the page load had read, so the object and the row
     *   disagreed for the rest of the session — and the session summary reads the OBJECT.
     *   Injected rather than read from the clock so this function stays pure.
     */
    internal fun computeToggleMutation(
        page: WorkoutPageState,
        setId: Long,
        isCompleted: Boolean,
        activeFocusTarget: FocusTarget?,
        now: Long = System.currentTimeMillis(),
        findNextTarget: (WorkoutPageState, Long, Long) -> FocusTarget?
    ): ToggleMutation {
        val exIndex = page.exercises.indexOfFirst { ex -> ex.sets.any { it.id == setId } }
        if (exIndex == -1) return ToggleMutation(
            page.exercises,
            page.totalVolume,
            activeFocusTarget,
            false,
            emptyList(),
            emptyList(),
            false,
            false
        )
        val exercise = page.exercises[exIndex]
        val set = exercise.sets.first { it.id == setId }
        val isTopSet = set.setNumber == 1
        val isFirstComplete =
            isCompleted && page.exercises.flatMap { it.sets }.none { it.isCompleted }
        val backoffsToPersist = mutableListOf<SetInput>()
        val backoffsToRemove = mutableListOf<Long>()
        var didUndoSet1 = false
        val newExercises = page.exercises.toMutableList()

        fun refreshMeta(ex: ExerciseWithSets): ExerciseWithSets {
            val sessionBest =
                ex.sets.filter { it.isCompleted }.maxOfOrNull { it.estimated1RM } ?: 0.0
            return ex.copy(
                isPrInSession = sessionBest > ex.historicalBest1RM && ex.historicalBest1RM > 0.0,
                fatigueStatus = AnalyticsCalculator.checkFatigue(sessionBest, ex.historicalBest1RM)
            )
        }

        if (isCompleted) {
            if (isTopSet) {
                val strategy = exercise.progressionStrategy as? ProgressionStrategy.RpeAuto
                val hasCompletedAuto = exercise.sets.any { it.isAutoGenerated && it.isCompleted }
                if (strategy != null && strategy.backoffSetCount > 0 && !hasCompletedAuto) {
                    val oldAuto = exercise.sets.filter { it.isAutoGenerated && !it.isCompleted }
                    backoffsToRemove.addAll(oldAuto.map { it.id })
                    val metrics = ProgressionEngine.calculatePreviewBackoffs(
                        set.weight,
                        set.rpe ?: strategy.targetRpe,
                        strategy,
                    )
                    val maxManualSet =
                        exercise.sets.filter { !it.isAutoGenerated }.maxOfOrNull { it.setNumber }
                            ?: 1

                    // 🔥 FIX 5: Genbrug buildPreviewSetInputs for at garantere identisk TempID Space (1_000_000L)
                    backoffsToPersist.addAll(
                        buildPreviewSetInputs(
                            metrics, exercise.exercise.id, maxManualSet + 1
                        )
                    )
                }
            }

            // 🔥 BUG 4 FIX: Genberegn Volume/E1RM ved Toggle til Completed
            val toggledSets = exercise.sets.map { s ->
                if (s.id == setId) {
                    val metrics = SetMetricsCalculator.calculate(s.weight, s.reps, s.rpe)
                    s.copy(
                        isCompleted = true,
                        isAutoGenerated = false,
                        volume = metrics.volume,
                        estimated1RM = metrics.estimated1RM,
                        // Same value the DB row gets. Without it the summary's end anchor is the
                        // timestamp from the last PAGE LOAD, not from the last set logged.
                        updatedAt = now
                    )
                } else s
            }

            val finalSets =
                if (isTopSet) (toggledSets.filter { !it.isAutoGenerated || it.isCompleted } + backoffsToPersist).toImmutableList() else toggledSets.toImmutableList()
            newExercises[exIndex] = refreshMeta(exercise.copy(sets = finalSets))
            val updatedPage = page.copy(exercises = newExercises.toImmutableList())
            val focusTarget = findNextTarget(updatedPage, exercise.exercise.id, setId)
            val newVolume =
                newExercises.sumOf { ex -> ex.sets.filter { it.isCompleted }.sumOf { it.volume } }
            val manualSets = newExercises.flatMap { it.sets }.filter { !it.isAutoGenerated }
            val allDone = manualSets.isNotEmpty() && manualSets.all { it.isCompleted }
            return ToggleMutation(
                newExercises.toImmutableList(),
                newVolume,
                focusTarget,
                isFirstComplete,
                backoffsToPersist,
                backoffsToRemove,
                false,
                allDone
            )
        } else {
            if (isTopSet) {
                // 🔥 FIX 1: Tilføj strategy i scope for genberegning ved undo
                val strategy = exercise.progressionStrategy as? ProgressionStrategy.RpeAuto
                val hasCompletedAuto = exercise.sets.any { it.isAutoGenerated && it.isCompleted }

                val oldAuto = exercise.sets.filter { it.isAutoGenerated && !it.isCompleted }
                backoffsToRemove.addAll(oldAuto.map { it.id })

                var cleanedSets = exercise.sets.filter { !it.isAutoGenerated || it.isCompleted }
                    .map { s -> if (s.id == setId) s.copy(isCompleted = false, updatedAt = now) else s }
                    .toMutableList()

                // 🔥 FIX 1: Genberegn KUN hvis der ikke er completed auto-sæt
                if (strategy != null && strategy.backoffSetCount > 0 && !hasCompletedAuto) {
                    val metrics = ProgressionEngine.calculatePreviewBackoffs(
                        set.weight,
                        set.rpe ?: strategy.targetRpe,
                        strategy,
                    )
                    val maxManualSet =
                        cleanedSets.filter { !it.isAutoGenerated }.maxOfOrNull { it.setNumber } ?: 1
                    val newBackoffs =
                        buildPreviewSetInputs(metrics, exercise.exercise.id, maxManualSet + 1)
                    cleanedSets.addAll(newBackoffs)
                }

                newExercises[exIndex] =
                    refreshMeta(exercise.copy(sets = cleanedSets.toImmutableList()))
                didUndoSet1 = true
            } else {
                val updatedSets =
                    exercise.sets.map { s ->
                        if (s.id == setId) s.copy(isCompleted = false, updatedAt = now) else s
                    }.toImmutableList()
                newExercises[exIndex] = refreshMeta(exercise.copy(sets = updatedSets))
            }
            val newVolume =
                newExercises.sumOf { ex -> ex.sets.filter { it.isCompleted }.sumOf { it.volume } }
            return ToggleMutation(
                newExercises.toImmutableList(),
                newVolume,
                null,
                false,
                emptyList(),
                backoffsToRemove,
                didUndoSet1,
                false
            )
        }
    }

    private val toggleMutex = Mutex()

    private suspend fun drainToggleDbChannel() {
        val barrier = CompletableDeferred<Unit>()
        toggleDbChannel.send { barrier.complete(Unit) }
        try {
            kotlinx.coroutines.withTimeout(30_000L) {
                barrier.await()
            }
        } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
            Log.e(TAG, "drainToggleDbChannel timed out after 30s. Data integrity at risk.", e)
            // ✅ Kast IllegalStateException — finishWorkout() catch(e: Exception) viser fejlbesked
            throw IllegalStateException("Pending DB operations did not drain within 30s", e)
        }
    }

    private fun pruneSupportCaches() {
        if (pageJobs.values.any { it.isActive }) return
        val pageExercises = _state.value.pageCache.values.flatMap { it.exercises }
        val activeTemplateIds = pageExercises.map { it.exercise.exerciseId }.toSet()
        val activePlannedIds = pageExercises.map { it.exercise.id }.toSet()
        if (activeTemplateIds.isEmpty()) return
        _templateCache.update { it.filterKeys { id -> id in activeTemplateIds } }
        _prCache.update { it.filterKeys { key -> key.exerciseId in activeTemplateIds } }
        _fallbackStrategyCache.keys.removeAll { it !in activeTemplateIds }
        clientIdCache.entries.removeIf { it.key !in activePlannedIds }
        val cachedDates = _state.value.pageCache.keys
        loadGenerations.keys.removeAll { it !in cachedDates }
        val activeJsonStrings = pageExercises.mapNotNull {
            it.exercise.progressionStrategyJson
        }.toSet()
        _strategyParseCache.keys.removeAll { it !in activeJsonStrings }
    }

    fun toggleSetCompleted(setId: Long, isCompleted: Boolean, date: LocalDate) {
        viewModelScope.launch {
            var backoffsToPersist: List<SetInput> = emptyList()
            var backoffsToRemove: List<Long> = emptyList()
            var exerciseId: Long = 0L
            var shouldStartTimer = false
            var shouldStopTimer = false
            var timerDuration = 0
            var startTimerChangedTo: Long? = null
            toggleMutex.withLock {
                try {
                    val currentState = _state.value
                    val page = currentState.pageCache[date] ?: return@withLock
                    val mutation = computeToggleMutation(
                        page,
                        setId,
                        isCompleted,
                        _activeFocusTarget.value,
                        System.currentTimeMillis(),
                        ::findNextTarget,
                    )
                    // Before the state update, not after. observeFocusSeed watches the page and
                    // re-seeds any target that no longer names an open set; writing the target
                    // second leaves a window where the page is new and the target is the old,
                    // now-completed one. Nothing suspends between the two today, so the window
                    // never opened — but it would be reopened by the first suspend call added
                    // here, and it would present as the marker jumping backwards.
                    _activeFocusTarget.value = mutation.focusTarget
                    _state.update { state ->
                        val freshPage = state.pageCache[date] ?: return@update state
                        val hasCompletedSets =
                            mutation.exercises.flatMap { it.sets }.any { it.isCompleted }
                        val newSessionStartTime = when {
                            mutation.isFirstComplete && state.sessionStartTime == 0L -> System.currentTimeMillis()
                            mutation.didUndoSet1 && !hasCompletedSets -> 0L
                            else -> state.sessionStartTime
                        }
                        if (newSessionStartTime != state.sessionStartTime) {
                            startTimerChangedTo = newSessionStartTime
                        }

                        val persistentCache =
                            state.pageCache as PersistentMap<LocalDate, WorkoutPageState>
                        state.copy(
                            pageCache = persistentCache.put(
                                date, freshPage.copy(
                                    exercises = mutation.exercises,
                                    totalVolume = mutation.totalVolume
                                )
                            ),
                            sessionStartTime = newSessionStartTime,
                            showSurvey = mutation.shouldTriggerSurvey
                        )
                    }
                    // 🛠 FIX: Persist session start time til DataStore for Process Death recovery
                    if (mutation.isFirstComplete) {
                        val startTimeToSave = _state.value.sessionStartTime
                        if (startTimeToSave > 0L) {
                            viewModelScope.launch(ioDispatcher) {
                                userPrefsRepository.saveSessionStart(startTimeToSave, date)
                            }
                        }
                    } else if (mutation.didUndoSet1 && _state.value.sessionStartTime == 0L) {
                        viewModelScope.launch(ioDispatcher) {
                            userPrefsRepository.clearSessionStart()
                        }
                    }


                    if (isCompleted) {
                        shouldStartTimer = true; timerDuration = _state.value.restTimerDuration
                    } else if (mutation.didUndoSet1) {
                        if (!mutation.exercises.flatMap { it.sets }
                                .any { it.isCompleted }) shouldStopTimer = true
                    }
                    _muscleVolumeTrigger.tryEmit(Unit)
                    backoffsToPersist = mutation.backoffsToPersist
                    backoffsToRemove = mutation.backoffsToRemove
                    exerciseId = backoffsToPersist.firstOrNull()?.plannedExerciseId ?: 0L
                } catch (e: Exception) {
                    Log.e(
                        TAG, "toggleSetCompleted mutation failed", e
                    ); invalidateCache(date); return@launch
                }
            }
            if (shouldStartTimer) startRestTimer(timerDuration)
            if (shouldStopTimer) {
                timerManager.stopTimer(); context.startService(
                    Intent(
                        context, WorkoutTimerService::class.java
                    ).apply { action = "ACTION_SKIP" })
            }
            val capturedRemove = backoffsToRemove
            val capturedPersist = backoffsToPersist
            val capturedExId = exerciseId
            toggleDbChannel.trySend {
                try {
                    val deferred = resolvedBackoffIds[BackoffKey(date, setId)]
                    val realSetId = deferred?.await() ?: setId
                    if (realSetId > 0) loggingRepository.updateSetCompleted(realSetId, isCompleted)
                    else if (isCompleted) {
                        val newDeferred = CompletableDeferred<Long>()
                        if (resolvedBackoffIds.putIfAbsent(
                                BackoffKey(date, setId), newDeferred
                            ) != null
                        ) {
                            val existing = resolvedBackoffIds[BackoffKey(date, setId)]
                            val resolvedId = existing?.await() ?: setId
                            if (resolvedId > 0) loggingRepository.updateSetCompleted(
                                resolvedId, true
                            )
                        } else {
                            try {
                                val page = _state.value.pageCache[date]
                                val exWithSet =
                                    page?.exercises?.find { it.sets.any { s -> s.id == setId } }
                                val targetSet = exWithSet?.sets?.find { it.id == setId }
                                if (targetSet != null && exWithSet != null) {
                                    val newId = loggingRepository.addSetToExerciseAndReturnId(
                                        exWithSet.exercise.id, targetSet.copy(
                                            id = 0L, isCompleted = true, isAutoGenerated = false
                                        )  // ✅ Overtag ejerskab i DB
                                    )
                                    newDeferred.complete(newId)
                                } else {
                                    newDeferred.completeExceptionally(IllegalStateException("Target set lost")); resolvedBackoffIds.remove(
                                        BackoffKey(date, setId)
                                    )
                                }
                            } catch (e: Exception) {
                                newDeferred.completeExceptionally(e); resolvedBackoffIds.remove(
                                    BackoffKey(date, setId)
                                ); throw e
                            }
                        }
                    }
                    val realIdsToRemove = capturedRemove.mapNotNull { tempId ->
                        if (tempId > 0) tempId else {
                            val key = BackoffKey(date, tempId)
                            val d = resolvedBackoffIds.remove(key)
                            if (d != null) {
                                try {
                                    val resolved = d.await(); if (resolved > 0) resolved else null
                                } catch (e: Exception) {
                                    null
                                }
                            } else {
                                pendingBackoffDeletes.add(key); null
                            }
                        }
                    }
                    realIdsToRemove.forEach { loggingRepository.deleteSet(it) }
                    val idMap = mutableMapOf<Long, Long>()
                    capturedPersist.forEach { tempSet ->
                        val key = BackoffKey(date, tempSet.id)
                        val newDeferred = CompletableDeferred<Long>()

                        // ✅ FIX: Thread-safe putIfAbsent forhindrer blind overskrivning
                        val existing = resolvedBackoffIds.putIfAbsent(key, newDeferred)

                        if (existing != null) {
                            // En annen thread (updateSetAtomically) materialiserer allerede dette settet
                            try {
                                val resolvedId = existing.await()
                                if (resolvedId > 0) {
                                    idMap[tempSet.id] = resolvedId
                                }
                            } catch (e: Exception) {
                                Log.e(TAG, "Existing deferred failed in toggleSetCompleted", e)
                            }
                        } else {
                            // Vi er de første. Utfør DB insert.
                            try {
                                val realId = loggingRepository.addSetToExerciseAndReturnId(
                                    capturedExId, tempSet.copy(id = 0L)
                                )
                                newDeferred.complete(realId)

                                if (pendingBackoffDeletes.remove(key)) {
                                    loggingRepository.deleteSet(realId)
                                    resolvedBackoffIds.remove(key)
                                } else {
                                    idMap[tempSet.id] = realId
                                }
                            } catch (e: Exception) {
                                newDeferred.completeExceptionally(e)
                                resolvedBackoffIds.remove(key)
                                throw e
                            }
                        }
                    }
                    var isOrphan = false
                    if (idMap.isNotEmpty()) {
                        _state.update { current ->
                            val p = current.pageCache[date] ?: return@update current
                            val exerciseExists = p.exercises.any { it.exercise.id == capturedExId }
                            if (!exerciseExists) {
                                isOrphan = true; return@update current
                            }
                            val needsUpdate =
                                p.exercises.find { it.exercise.id == capturedExId }?.sets?.any {
                                    idMap.containsKey(it.id)
                                } == true
                            if (!needsUpdate) return@update current
                            val updatedExercises = p.exercises.map { ex ->
                                if (ex.exercise.id == capturedExId) ex.copy(sets = ex.sets.map { set ->
                                    idMap[set.id]?.let { realId ->
                                        set.copy(
                                            id = realId
                                        )
                                    } ?: set
                                }.toImmutableList()) else ex
                            }
                            val persistentCache =
                                current.pageCache as PersistentMap<LocalDate, WorkoutPageState>
                            current.copy(
                                pageCache = persistentCache.put(
                                    date, p.copy(exercises = updatedExercises.toImmutableList())
                                )
                            )
                        }
                    }
                    if (isOrphan && idMap.isNotEmpty()) {
                        idMap.forEach { (tempId, realId) ->
                            resolvedBackoffIds.remove(
                                BackoffKey(
                                    date, tempId
                                )
                            ); loggingRepository.deleteSet(realId)
                        }
                    } else if (idMap.isNotEmpty()) {
                        _activeInput.update { input ->
                            if (input != null && idMap.containsKey(input.setId)) input.copy(
                                setId = idMap[input.setId]!!
                            ) else input
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "DB sync failed in toggleSetCompleted", e); invalidateCache(date)
                }
            }
        }
    }

    fun deleteWorkout(date: LocalDate) {
        viewModelScope.launch {
            _state.update { it.copy(isDeletingWorkout = true) }
            userPrefsRepository.clearSessionStart()  // ✅ Direkte suspend-kald
            val workoutId = _state.value.pageCache[date]?.workout?.id ?: run {
                _state.update { it.copy(isDeletingWorkout = false) }; return@launch
            }
            _state.update { current ->
                val persistentCache =
                    current.pageCache as PersistentMap<LocalDate, WorkoutPageState>
                val persistentDayTypes =
                    current.completedDayTypes as PersistentMap<LocalDate, String>
                current.copy(
                    pageCache = persistentCache.put(date, WorkoutPageState.empty(date)),
                    completedDayTypes = persistentDayTypes.remove(date), // ✅ Fjerner ghost-prik i kalenderen
                    sessionStartTime = 0L
                )
            }

            _muscleVolumeTrigger.tryEmit(Unit)
            try {
                loggingRepository.deleteWorkoutCascade(workoutId)
            } catch (e: Exception) {
                Log.e(TAG, "Delete workout failed", e); invalidateCache(date)
            } finally {
                _state.update { it.copy(isDeletingWorkout = false) }
                _weekSessionsRefresh.update { it + 1 }   // #9 undo-paritet
            }
        }
    }

    fun confirmSwapFromLibrary(plannedExerciseId: Long, newTemplateId: Long, date: LocalDate) {
        viewModelScope.launch {
            val newTemplate = _templateCache.value[newTemplateId]
                ?: withContext(ioDispatcher) { trainingProgramRepository.getExercise(newTemplateId) }
            if (newTemplate == null) {
                Log.e(
                    TAG, "confirmSwapFromLibrary: template $newTemplateId not found"
                ); return@launch
            }
            try {
                // ✅ Fang de nye Set-ID'er fra databasen
                val newSetIds = withContext(ioDispatcher) {
                    loggingRepository.swapExerciseInWorkout(plannedExerciseId, newTemplateId)
                }

                _state.update { s ->
                    val page = s.pageCache[date] ?: return@update s
                    val updatedExercises = page.exercises.map { ex ->
                        if (ex.exercise.id == plannedExerciseId) {
                            // ✅ FIX: Opbyg en helt frisk liste baseret på de faktiske DB-indtastninger (targetSets = 3)
                            val swappedSets = newSetIds.mapIndexed { index, realId ->
                                SetInput(
                                    id = realId,
                                    plannedExerciseId = plannedExerciseId,
                                    setNumber = index + 1,
                                    weight = 0.0,
                                    reps = 8,
                                    rpe = 8.0f,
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
                                    progressionStrategyJson = null,
                                    targetSets = 3,
                                    targetReps = 8,
                                    targetRpe = 8.0f,
                                    nextSessionTargetWeight = null,
                                    nextSessionTargetReps = null,
                                    nextSessionTargetRpe = null,
                                    consecutiveFailures = 0
                                ),
                                sets = swappedSets,
                                progressionStrategy = null,
                                targetDisplay = null,
                                suggestedWeight = null,
                                isPrInSession = false,
                                historicalBest1RM = 0.0,
                                fatigueStatus = AnalyticsCalculator.FatigueStatus.NEUTRAL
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
                _templateCache.update { it + (newTemplateId to newTemplate) }
                _muscleVolumeTrigger.tryEmit(Unit)
            } catch (e: Exception) {
                Log.e(TAG, "confirmSwapFromLibrary DB sync failed", e)
                invalidateCache(date); _state.update { it.copy(errorMessage = "Swap failed: ${e.localizedMessage}") }
            }
        }
    }

    private fun adjustStrategyForBlock(
        strategy: ProgressionStrategy.RpeAuto,
        periodization: ProgramPeriodization?,
        preset: ProgressionPreset
    ): ProgressionStrategy.RpeAuto {
        if (periodization == null || preset == ProgressionPreset.CUSTOM) return strategy
        if (preset != ProgressionPreset.BLOCK_DEFAULT) return strategy
        val config = periodization.weekConfig
        return strategy.copy(
            targetRpe = config.baseRpe,
            backoffSetCount = config.backoffSets,
            backoffPercentage = config.backoffPercent
        )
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
                _muscleVolumeTrigger.tryEmit(Unit)
            } catch (e: CancellationException) {
                throw e  // ✅ Undo annullerede — stop uden fejl
            } catch (e: Exception) {
                Log.e("IronLog", "Error deleting exercise", e)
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
                _muscleVolumeTrigger.tryEmit(Unit)
            } catch (e: Exception) {
                Log.e("IronLog", "Error restoring exercise", e)
            }
        }
    }

    /**
     * Clears the error after the screen has shown it, so it does not re-fire on the next
     * recomposition and does not survive as a stale message behind a later success.
     *
     * Added because nothing read `errorMessage` at all. Six failure paths in this ViewModel set
     * it — copy failed, session creation failed, swap failed, export failed, and "Failed to save
     * workout" — and every one of them was silent. Setting state that no screen collects is the
     * same defect `AnalyticsScreen` already carries a comment about for `isLoading`.
     */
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

    fun setBarbellWeight(weight: Double) {
        viewModelScope.launch { userPrefsRepository.setBarbellWeight(weight) }
    }

    fun openSurvey() {
        _state.update { it.copy(showSurvey = true) }
    }

    fun closeSurvey() {
        _state.update { it.copy(showSurvey = false) }
    }

    fun loadAllTemplateDays() {
        viewModelScope.launch {
            val allPrograms = trainingProgramRepository.getAllPrograms()
            val result = allPrograms.sortedByDescending { it.isActive }.associateWith { program -> // F3: aktivt program først
                trainingProgramRepository.getWorkoutDaysForProgram(program.id).first()
                    .filter { !it.isRestDay }.toImmutableList()
            }.toImmutableMap()
            _state.update { it.copy(availableTemplatesByProgram = result) }
        }
    }

    fun finishWorkout(date: LocalDate, sleep: Int?, stress: Int?, fatigueRating: Float?) {
        viewModelScope.launch {
            try {
                drainToggleDbChannel()
                userPrefsRepository.clearSessionStart()
                val page = _state.value.pageCache[date] ?: run {
                    Log.w(TAG, "finishWorkout: no page for $date")
                    return@launch
                }
                val workout = page.workout ?: return@launch
                val sessionStartTime = _state.value.sessionStartTime
                val periodization = _state.value.activeProgramPeriodization

                val exercisesForSummary: List<ExerciseWithSets>
                val progressionData: List<Pair<PlannedExercise, List<LoggedSetData>>>

                if (page.exercises.isEmpty() || page.isLoading) {
                    val dbData = withContext(ioDispatcher) {
                        loggingRepository.getExercisesWithSetsSync(workout.id)
                    }
                    exercisesForSummary = withContext(ioDispatcher) {
                        dbData.map { rel ->
                            val parsedStrategy =
                                rel.exercise.progressionStrategyJson?.takeIf { it.isNotBlank() }
                                    ?.let { jsonStr ->
                                        runCatching {
                                            jsonParser.decodeFromString<ProgressionStrategy>(jsonStr)
                                        }.getOrElse {
                                            runCatching {
                                                jsonParser.decodeFromString<ProgressionStrategy.RpeAuto>(
                                                    jsonStr
                                                ) as ProgressionStrategy
                                            }.getOrNull()
                                        }
                                    }
                            val parsedPreset = resolveProgressionPreset(
                                jsonParser = jsonParser,
                                storedPreset = rel.exercise.progressionPreset,
                                strategyJson = rel.exercise.progressionStrategyJson,
                                blockType = periodization?.blockType ?: BlockType.ACCUMULATION,
                                weekInBlock = periodization?.weekInBlock ?: 1
                            )
                            val activeStrategy = (parsedStrategy as? ProgressionStrategy.RpeAuto)?.let {
                                adjustStrategyForBlock(it, periodization, parsedPreset)
                            } ?: parsedStrategy
                            ExerciseWithSets(
                                clientId = getOrCreateClientId(rel.exercise.id),
                                exercise = rel.exercise,
                                template = _templateCache.value[rel.exercise.exerciseId],
                                sets = rel.sets.toImmutableList(),
                                historicalBest1RM = _prCache.value[
                                    PrKey(rel.exercise.workoutId, rel.exercise.exerciseId)
                                ] ?: 0.0,
                                isPrInSession = false,
                                fatigueStatus = AnalyticsCalculator.FatigueStatus.NEUTRAL,
                                progressionStrategy = activeStrategy,
                                progressionPreset = parsedPreset
                            )
                        }
                    }
                    progressionData = dbData.map { rel ->
                        rel.exercise to rel.sets.map { it.toLoggedSetData() }
                    }
                } else {
                    exercisesForSummary = page.exercises
                    progressionData = page.exercises.map { ex ->
                        ex.exercise to ex.sets.map { it.toLoggedSetData() }
                    }
                }

                val (targetUpdates, slotUpdates) = withContext(ioDispatcher) {
                    val activeProgram = periodization?.programId?.let { programId ->
                        programRepository.getProgramById(programId)
                    }
                    val isAutoSyncEnabled =
                        activeProgram?.autoSyncTargets == true && workout.dayId > 0L

                    val templateSlots = if (isAutoSyncEnabled) {
                        programRepository.getSlotsForDay(workout.dayId)
                    } else {
                        emptyList()
                    }

                    val slotsByExercise = templateSlots.groupBy { it.exerciseId }
                        .mapValues { (_, list) -> list.sortedBy { it.orderIndex } }

                    val occurrenceCounters = mutableMapOf<Long, Int>()
                    val localTargetUpdates = mutableListOf<LoggingRepository.TargetUpdate>()
                    val localSlotUpdates = mutableListOf<LoggingRepository.SlotUpdate>()

                    progressionData.forEach { (exercise, loggedSets) ->
                        if (loggedSets.none { it.isCompleted }) return@forEach

                        val rpeStrategy =
                            exercise.progressionStrategyJson?.takeIf { it.isNotBlank() }
                                ?.let { jsonStr ->
                                    runCatching {
                                        jsonParser.decodeFromString(
                                            ProgressionStrategy.serializer(), jsonStr
                                        )
                                    }.getOrElse {
                                        runCatching {
                                            jsonParser.decodeFromString<ProgressionStrategy.RpeAuto>(
                                                jsonStr
                                            ) as ProgressionStrategy
                                        }.getOrNull()
                                    }
                                } as? ProgressionStrategy.RpeAuto ?: return@forEach

                        // Same resolution as the display path above, deliberately. This used to
                        // fall back to BLOCK_DEFAULT when the column was empty while the screen
                        // fell back to inference, so the target shown and the target judged could
                        // be different numbers for the same slot.
                        val preset = resolveProgressionPreset(
                            jsonParser = jsonParser,
                            storedPreset = exercise.progressionPreset,
                            strategyJson = exercise.progressionStrategyJson,
                            blockType = periodization?.blockType ?: BlockType.ACCUMULATION,
                            weekInBlock = periodization?.weekInBlock ?: 1
                        )

                        val adjustedStrategy = adjustStrategyForBlock(
                            rpeStrategy, periodization, preset
                        )

                        // The weight this session was prescribed at. Null is "unknown", which blocks
                        // nothing — a slot that never carried a weight must not stall progression.
                        val prescribedWeight = exercise.targetWeight?.takeIf { it > 0.0 }

                        val isFailure = ProgressionEngine.isFailedSession(
                            strategy = adjustedStrategy,
                            sets = loggedSets,
                            prescribedWeight = prescribedWeight,
                        )

                        val oldFailures = exercise.consecutiveFailures ?: 0
                        val newFailures = if (isFailure) oldFailures + 1 else 0

                        val nextTarget = ProgressionEngine.calculateNextSessionTarget(
                            strategy = adjustedStrategy,
                            sets = loggedSets,
                            failureStreak = oldFailures,
                            prescribedWeight = prescribedWeight,
                        )

                        localTargetUpdates.add(
                            LoggingRepository.TargetUpdate(
                                plannedExerciseId = exercise.id,
                                weight = nextTarget.weight,
                                reps = nextTarget.reps,
                                rpe = nextTarget.rpe,
                                failures = newFailures
                            )
                        )

                        if (isAutoSyncEnabled && nextTarget.weight > 0.0) {
                            val occurrence = occurrenceCounters.getOrDefault(exercise.exerciseId, 0)
                            occurrenceCounters[exercise.exerciseId] = occurrence + 1

                            val matchedSlot =
                                slotsByExercise[exercise.exerciseId]?.getOrNull(occurrence)

                            if (matchedSlot != null) {
                                localSlotUpdates.add(
                                    LoggingRepository.SlotUpdate(
                                        slotId = matchedSlot.id, targetWeight = nextTarget.weight
                                    )
                                )
                            }
                        }
                    }

                    Pair(localTargetUpdates, localSlotUpdates)
                }

                val previousSessionVolume = withContext(ioDispatcher) {
                    workoutRepository.getPreviousSessionVolume(
                        dayId = workout.dayId,
                        beforeDate = workout.scheduledDate
                    )
                }

                val previousSessionDuration = withContext(ioDispatcher) {
                    workoutRepository.getPreviousSessionDuration(
                        dayId = workout.dayId,
                        beforeDate = workout.scheduledDate
                    )
                }

                // The exclusion is stated now. It used to be carried by the fact that this
                // workout's blockType column is still NULL right here — true, but only because
                // markWorkoutCompleteWithSurvey runs a dozen lines BELOW. See WorkoutRepository.
                val blockPRs: Map<Long, Double> = if (periodization != null) {
                    val exerciseTemplateIds = exercisesForSummary
                        .map { it.exercise.exerciseId }
                        .distinct()
                    workoutRepository.getBlockPRsForExercises(
                        exerciseTemplateIds,
                        periodization.blockType.name,
                        excludeWorkoutId = workout.id
                    )
                } else emptyMap()

                val summary = withContext(defaultDispatcher) {
                    AnalyticsCalculator.calculateSessionSummary(
                        exercises = exercisesForSummary,
                        startTimeMillis = sessionStartTime,
                        previousSessionTonnage = previousSessionVolume,
                        previousSessionDurationMinutes = previousSessionDuration,
                        blockPRs = blockPRs
                    )
                }

                loggingRepository.completeWorkoutAndProgressTargets(
                    workoutId = workout.id,
                    sleep = sleep,
                    stress = stress,
                    fatigueRating = fatigueRating,
                    targetUpdates = targetUpdates,
                    slotUpdates = slotUpdates,
                    durationMinutes = summary.durationMinutes.takeIf { it > 0L },
                    blockType = periodization?.blockType?.name,
                    weekInBlock = periodization?.weekInBlock,
                    sessionStartedAt = summary.sessionStartedAt
                )

                // ✅ FIX: Erstattet udefineret '_weekSessionsRefresh' med ViewModel'ens etablerede trigger
                _muscleVolumeTrigger.tryEmit(Unit)

                // ✅ FIX: Rettede syntaxfejlen ">w(0)"
                context.startService(
                    Intent(context, WorkoutTimerService::class.java).apply {
                        action = "ACTION_SKIP"
                    }
                )

                _state.update { current ->
                    val p = current.pageCache[date] ?: return@update current
                    val persistentDayTypes =
                        current.completedDayTypes as PersistentMap<LocalDate, String>
                    val dayType = p.workout?.dayType ?: "Custom"
                    p.workout?.let { w ->
                        val updatesById = targetUpdates.associateBy { it.plannedExerciseId }
                        val mergedExercises = p.exercises.map { exWithSets ->
                            val update =
                                updatesById[exWithSets.exercise.id] ?: return@map exWithSets
                            exWithSets.copy(
                                exercise = exWithSets.exercise.copy(
                                    nextSessionTargetWeight = update.weight,
                                    nextSessionTargetReps = update.reps,
                                    nextSessionTargetRpe = update.rpe,
                                    consecutiveFailures = update.failures
                                ), targetDisplay = buildTargetDisplay(
                                    update.weight,
                                    update.reps,
                                    update.rpe,
                                    exWithSets.progressionStrategy,
                                    periodization
                                )
                            )
                        }.toImmutableList()
                        val persistentCache =
                            current.pageCache as PersistentMap<LocalDate, WorkoutPageState>
                        current.copy(
                            pageCache = persistentCache.put(
                                date, p.copy(
                                    workout = w.copy(isCompleted = true),
                                    exercises = mergedExercises
                                )
                            ), completedDayTypes = persistentDayTypes.put(date, dayType)
                        )
                    } ?: current
                }
                _state.update {
                    it.copy(
                        showSurvey = false, isSessionFinished = true, sessionSummary = summary
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Finish workout failed", e)
                _state.update {
                    it.copy(
                        showSurvey = false,
                        errorMessage = "Failed to save workout: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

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

    private fun calculateLoadSuggestion(
        planned: PlannedExercise,
        history: List<SetInput>,
        historicalBest1RM: Double,
        parsedStrategy: ProgressionStrategy? = null
    ): Double? {
        val lastBestSet = history.maxByOrNull { it.estimated1RM }
        val lastE1RM = lastBestSet?.estimated1RM?.takeIf { it > 0.0 } ?: 0.0
        val baselineE1RM = maxOf(lastE1RM, historicalBest1RM)
        if (baselineE1RM <= 0.0) return null
        val targetReps = if (planned.targetReps > 0) planned.targetReps else 8
        val targetRpe = planned.targetRpe ?: 8.0f
        val increment =
            (parsedStrategy as? ProgressionStrategy.RpeAuto)?.smallestIncrementKg ?: 2.5f
        val suggestedRaw = OneRMCalculator.estimateLoad(baselineE1RM, targetReps, targetRpe)
        return ProgressionEngine.floorToIncrement(suggestedRaw, increment)
    }
}

/**
 * Hands a logged set to the progression rules with its RPE intact.
 *
 * The `rpe` stays nullable across this boundary deliberately — substituting the target for a missing
 * one is what made an unmeasured set look like a set that hit target exactly.
 */
private fun SetInput.toLoggedSetData(): LoggedSetData = LoggedSetData(
    setNumber = setNumber,
    weight = weight,
    reps = reps,
    rpe = rpe,
    isCompleted = isCompleted,
    isAutoGenerated = isAutoGenerated,
)