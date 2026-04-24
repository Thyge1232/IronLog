package com.example.mymenuapp.ui.screens.training.log

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.models.DeloadModifier
import com.example.mymenuapp.data.models.DeloadSuggestion
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.data.models.getDefaultTarget
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.SetMetricsCalculator
import com.example.mymenuapp.domain.TimerManager
import com.example.mymenuapp.domain.TopSetData
import com.example.mymenuapp.services.WorkoutTimerService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject
import kotlin.math.floor
import kotlin.math.roundToInt

data class MuscleVolume(
    val muscleGroup: MuscleGroup,
    val hardSetsDone: Int,
    val weeklyTarget: Int = 12
)

data class ExerciseWithSets(
    val exercise: PlannedExercise,
    val template: Exercise?,
    val sets: List<SetInput>,
    val history: List<SetInput> = emptyList(),
    val suggestedWeight: Double? = null,
    val isPrInSession: Boolean = false,
    val historicalBest1RM: Double = 0.0,
    val nextSessionTargetWeight: Double? = null,
    val nextSessionTargetReps: Int? = null,
    val nextSessionTargetRpe: Float? = null,
    val progressionStrategy: ProgressionStrategy? = null,   // parsed strategy
    val targetDisplay: String? = null,                       // pre-formatted for UI
    val fatigueStatus: AnalyticsCalculator.FatigueStatus = AnalyticsCalculator.FatigueStatus.NEUTRAL
)

data class HistoricalWorkoutState(
    val date: LocalDate,
    val isLoading: Boolean = false,
    val workout: PlannedWorkout? = null,
    val exercises: List<ExerciseWithSets> = emptyList(),
    val totalVolume: Double = 0.0,
    val error: String? = null,
    val hasWorkout: Boolean = false,
    val loadedAt: Long = System.currentTimeMillis()
)

data class DeletedExerciseInfo(
    val exercise: ExerciseWithSets,
    val index: Int,
    val date: LocalDate
)

data class WorkoutSessionState(
    val pendingDeloadSuggestion: DeloadSuggestion? = null,
    val deloadModifiers: List<DeloadModifier> = emptyList(),
    val deletedDate: LocalDate? = null,
    val muscleGroupTargets: Map<MuscleGroup, Int> = emptyMap(),
    val showTargetEditor: Boolean = false,
    val deletedExerciseId: Long? = null,
    val showUndoSnackbar: Boolean = false,
    val deletedExerciseInfo: DeletedExerciseInfo? = null,
    val exercisePickerQuery: String = "",
    val exercisePickerResults: Map<MuscleGroup, List<Exercise>> = emptyMap(),
    val exercisePickerSelected: Set<Long> = emptySet(),
    val restTimerDuration: Int = 180,
    val availableTemplateDays: List<WorkoutDayTemplate> = emptyList(),
    val availableTemplatesByProgram: Map<ProgramTemplate, List<WorkoutDayTemplate>> = emptyMap(),
    val pageCache: Map<LocalDate, WorkoutPageState> = emptyMap(),
    val workout: PlannedWorkout? = null,
    val exercises: List<ExerciseWithSets> = emptyList(),
    val muscleVolumes: List<MuscleVolume> = emptyList(),
    val isLoading: Boolean = true,
    val isRestTimerRunning: Boolean = false,
    val restTimerSeconds: Int = 0,
    val totalVolume: Double = 0.0,
    val showSurvey: Boolean = false,
    val sessionStartTime: Long = System.currentTimeMillis(),
    val isSessionFinished: Boolean = false,
    val sessionSummary: AnalyticsCalculator.SessionSummary? = null,
    val barbellWeight: Double = 20.0,
    val nextDayTemplateId: Long? = null,
    val historicalCache: Map<LocalDate, HistoricalWorkoutState> = emptyMap(),
    val activeProgramPeriodization: ProgramPeriodization? = null,
    val showTemplateOverwriteDialog: Boolean = false,
    val pendingTemplateDayId: Long? = null,
    val pendingTemplateDate: LocalDate? = null,
)

data class ActiveInputTarget(
    val exerciseId: Long,
    val setId: Long,
    val type: AdjustType,
    val currentValue: String
)

data class ProgramPeriodization(
    val programId: Long,
    val programName: String,
    val blockType: BlockType,
    val mesoName: String,
    val weekNumber: Int,
    val progressionScheme: String
)

@HiltViewModel
class WorkoutSessionViewModel @Inject constructor(
    private val loggingRepository: LoggingRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    private val trainingProgramRepository: TrainingProgramRepository,
    private val exerciseRepository: ExerciseRepository,
    private val programRepository: ProgramRepository,
    private val targetRepository: MuscleGroupTargetRepository,
    private val analyticsRepository: AnalyticsRepository,
    val timerManager: TimerManager,

    @ApplicationContext private val context: Context
) : ViewModel() {

    companion object {
        private const val MAX_PAGE_CACHE_SIZE = 30
        private const val TAG = "IronLog"


        private val jsonParser = Json {
            ignoreUnknownKeys = true
            isLenient = true
            serializersModule = SerializersModule {
                polymorphic(ProgressionStrategy::class) {
                    subclass(
                        ProgressionStrategy.RpeAuto::class,
                        ProgressionStrategy.RpeAuto.serializer()
                    )
                    subclass(
                        ProgressionStrategy.Linear::class,
                        ProgressionStrategy.Linear.serializer()
                    )
                }
            }
        }
    }


    private val _scrollToTop = MutableSharedFlow<Unit>()


    private val _state = MutableStateFlow(WorkoutSessionState(isLoading = true))

    private val _muscleVolumeTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    // In-memoAry cache for statisk data (templates, history, PRs)
    private var templateCache: Map<Long, Exercise?> = emptyMap()
    private var historyCache: Map<Long, List<SetInput>> = emptyMap()
    private var prCache: Map<Long, Double> = emptyMap()
    private val _isBottomNavVisible = MutableStateFlow(true)
    val isBottomNavVisible: StateFlow<Boolean> = _isBottomNavVisible.asStateFlow()

    fun requestCreateWorkoutFromTemplate(templateDayId: Long, date: LocalDate) {
        viewModelScope.launch {
            val exists = loggingRepository.getWorkoutByDate(date) != null
            if (exists) {
                _state.update { it.copy(
                    pendingTemplateDayId = templateDayId,
                    pendingTemplateDate = date,
                    showTemplateOverwriteDialog = true
                )}
            } else {
                loggingRepository.createSessionFromTemplate(templateDayId, date)
                invalidateCache(date)
            }
        }
    }

    fun confirmOverwriteWorkout() {
        val dayId = _state.value.pendingTemplateDayId ?: return
        val date = _state.value.pendingTemplateDate ?: return
        _state.update { it.copy(showTemplateOverwriteDialog = false) }
        viewModelScope.launch {
            loggingRepository.createSessionFromTemplate(dayId, date, forceOverwrite = true)
            invalidateCache(date)
        }
    }

    fun cancelOverwriteWorkout() {
        _state.update { it.copy(
            pendingTemplateDayId = null,
            pendingTemplateDate = null,
            showTemplateOverwriteDialog = false
        )}
    }
    fun setBottomNavVisible(visible: Boolean) {
        _isBottomNavVisible.value = visible
    }

    fun requestScrollToTop() {
        viewModelScope.launch { _scrollToTop.emit(Unit) }
    }
    fun startRestTimer(seconds: Int) {
        timerManager.startTimer(seconds)
        context.startService(
            Intent(context, WorkoutTimerService::class.java).apply {
                action = "ACTION_START"
                putExtra("SECONDS", seconds)
            }
        )
    }

    val state: StateFlow<WorkoutSessionState> = _state.asStateFlow()
    private val pageJobs = mutableMapOf<LocalDate, Job>()



    init {
        // 1. Brugerpræferencer (barbell weight m.m.)
        viewModelScope.launch {
            userPrefsRepository.userPreferencesFlow.collect { prefs ->
                _state.update { it.copy(barbellWeight = prefs.barbellWeight) }
            }
        }

        // 2. Næste skabelon-dag (engangs-load)
        viewModelScope.launch {
            val nextId = loggingRepository.getNextScheduledDayId()
            _state.update { it.copy(nextDayTemplateId = nextId) }
        }

        // 3. Forudindlæsning af datoer omkring i dag
        val today = LocalDate.now()
        preloadDates(setOf(today))
        viewModelScope.launch {
            delay(300) // lad UI'et starte op først
            val weekStart = today.with(java.time.DayOfWeek.MONDAY)
            val weekDates = (0..6).map { weekStart.plusDays(it.toLong()) }.toSet()
            preloadDates(weekDates)
        }

        // 4. Lyt til ændringer i næste skabelon-dag (fx når program skiftes)
        observeNextDayTemplate()

        // 5. Muskelgruppemål (fra DB + fald tilbage til standard)
        loadMuscleGroupTargets()

        // 6. Ugentlig muskelvolumen – kombineret trigger og targets
        viewModelScope.launch {
            combine(
                _muscleVolumeTrigger.onStart { emit(Unit) },
                targetRepository.getAllTargetsFlow()
            ) { _, targets ->
                withContext(Dispatchers.Default) {
                    val currentState = _state.value
                    calculateWeeklyMuscleVolume(
                        pageCache = currentState.pageCache,
                        historicalCache = currentState.historicalCache,
                        targets = targets
                    )
                }
            }
                .debounce(100)
                .collect { newVolumes ->
                    _state.update { it.copy(muscleVolumes = newVolumes) }
                }
        }

        // 7. REAKTIV PERIODISERING – OPDATERES ØJEBLIKKELIGT VED PROGRAM‑ÆNDRINGER
        // 7. REAKTIV PERIODISERING – OPDATERES ØJEBLIKKELIGT VED PROGRAM‑ÆNDRINGER
        viewModelScope.launch {
            trainingProgramRepository.getActiveProgramFlow()          // Room Flow fra DAO
                .flowOn(Dispatchers.IO)                               // DB‑kald på baggrundstråd
                .distinctUntilChanged { old, new ->                  // Sammenlign ALT der vises i headeren
                    old?.name == new?.name &&                         // Programnavn
                            old?.blockType == new?.blockType &&
                            old?.currentWeek == new?.currentWeek &&
                            old?.mesoName == new?.mesoName
                }
                .collect { program ->
                    val periodization = program?.let {
                        ProgramPeriodization(
                            programId = it.id,
                            programName = it.name,
                            blockType = BlockType.fromString(it.blockType)
                                ?: BlockType.ACCUMULATION,
                            mesoName = it.mesoName ?: it.name,
                            weekNumber = it.currentWeek,
                            progressionScheme = it.progressionScheme ?: "RPE-based"
                        )
                    }
                    _state.update { currentState ->
                        currentState.copy(activeProgramPeriodization = periodization)
                    }
                }
        }
    }

    private fun loadMuscleGroupTargets() {
        viewModelScope.launch {
            targetRepository.getAllTargetsFlow().collect { targets ->
                // Opdater kun state – emit klarer combine
                _state.update { it.copy(muscleGroupTargets = targets) }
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
            val oldTargets = _state.value.muscleGroupTargets

            _state.update { it.copy(muscleGroupTargets = targets) }
            _muscleVolumeTrigger.emit(Unit)

            try {
                targetRepository.saveTargets(targets)
            } catch (e: Exception) {
                // Rollback
                _state.update { it.copy(muscleGroupTargets = oldTargets) }
                _muscleVolumeTrigger.emit(Unit)
                Log.e(TAG, "Failed to save targets", e)
            }
        }
    }

    private val _activeInput = MutableStateFlow<ActiveInputTarget?>(null)
    val activeInput: StateFlow<ActiveInputTarget?> = _activeInput.asStateFlow()


    private fun formatWeight(v: Double): String = if (v % 1.0 == 0.0) v.toInt().toString() else v.toString()
    private fun formatRpe(v: Float): String = if (v % 1.0f == 0.0f) v.toInt().toString() else "%.1f".format(java.util.Locale.US, v)

    fun onContextAdd() {
        val step = when (_activeInput.value?.type) {
            AdjustType.WEIGHT -> 2.5
            AdjustType.REPS   -> 1.0
            AdjustType.RPE    -> 0.5
            else -> 0.0
        }
        if (step > 0) adjustActiveValueByStep(step)
    }
    fun onContextSub() {
        val step = when (_activeInput.value?.type) {
            AdjustType.WEIGHT -> -2.5
            AdjustType.REPS   -> -1.0
            AdjustType.RPE    -> -0.5
            null              -> 0.0
        }
        if (step != 0.0) adjustActiveValueByStep(step)
    }

    fun onNumpadNext(date: LocalDate) = onNextInputRequested(date)
    fun onNumpadKey(key: String) = onNumpadKeyPress(key)

    fun onNumpadDone() = clearActiveInput()

    fun commitActiveInput(date: LocalDate) {
        val input = _activeInput.value ?: return

        // Find det eksisterende sæt i cachen for at undgå null-værdier
        val pageState = _state.value.pageCache[date] ?: return
        val currentSet = pageState.exercises
            .flatMap { it.sets }
            .find { it.id == input.setId } ?: return

        when (input.type) {
            AdjustType.WEIGHT -> {
                // Hvis input er tomt, behold gl. vægt, ellers brug ny
                val newValue = input.currentValue.toDoubleOrNull() ?: currentSet.weight
                updateSetAtomically(input.setId, newValue, currentSet.reps, currentSet.rpe, date)
            }
            AdjustType.REPS -> {
                val newValue = input.currentValue.toIntOrNull() ?: currentSet.reps
                updateSetAtomically(input.setId, currentSet.weight, newValue, currentSet.rpe, date)
            }
            AdjustType.RPE -> {
                // RPE må gerne være null, så vi dækker tomt felt
                val newValue = if (input.currentValue.isEmpty()) null else input.currentValue.toFloatOrNull() ?: currentSet.rpe
                updateSetAtomically(input.setId, currentSet.weight, currentSet.reps, newValue, date)
            }
        }
    }

    // I WorkoutSessionViewModel
    fun onNumpadKeyPress(key: String) {
        val current = _activeInput.value ?: return
        if (key == "." && current.currentValue.contains(".")) return
        _activeInput.value = current.copy(currentValue = current.currentValue + key)
    }
    fun onNumpadBackspace() {
        val current = _activeInput.value ?: return
        if (current.currentValue.isNotEmpty()) {
            _activeInput.value = current.copy(currentValue = current.currentValue.dropLast(1))
        }
    }
    fun onNextInputRequested(date: LocalDate) {
        val current = _activeInput.value ?: return
        val pageState = _state.value.pageCache[date] ?: return
        val exercises = pageState.exercises

        // Gem nuværende input
        commitActiveInput(date)

        val exIndex = exercises.indexOfFirst { it.exercise.id == current.exerciseId }
        if (exIndex == -1) return
        val exercise = exercises[exIndex]

        val setIndex = exercise.sets.indexOfFirst { it.id == current.setId }
        if (setIndex == -1) return

        val nextTarget = when (current.type) {
            AdjustType.WEIGHT -> ActiveInputTarget(current.exerciseId, current.setId, AdjustType.REPS, "")
            AdjustType.REPS -> ActiveInputTarget(current.exerciseId, current.setId, AdjustType.RPE, "")
            AdjustType.RPE -> {
                if (setIndex + 1 < exercise.sets.size) {
                    val nextSet = exercise.sets[setIndex + 1]
                    ActiveInputTarget(current.exerciseId, nextSet.id, AdjustType.WEIGHT, "")
                } else if (exIndex + 1 < exercises.size) {
                    val nextEx = exercises[exIndex + 1]
                    if (nextEx.sets.isNotEmpty()) {
                        ActiveInputTarget(nextEx.exercise.id, nextEx.sets.first().id, AdjustType.WEIGHT, "")
                    } else null
                } else null
            }
        }

        _activeInput.value = nextTarget
    }
    fun clearActiveInput() {
        _activeInput.value = null
    }
    private fun calculateWeeklyMuscleVolume(
        pageCache: Map<LocalDate, WorkoutPageState>,
        historicalCache: Map<LocalDate, HistoricalWorkoutState>,
        targets: Map<MuscleGroup, Int>
    ): List<MuscleVolume> {
        val weekStart = LocalDate.now().with(java.time.DayOfWeek.MONDAY)
        val weekDates = (0..6).map { weekStart.plusDays(it.toLong()) }
        val volumeMap = mutableMapOf<MuscleGroup, Int>()

        weekDates.forEach { date ->
            val exercises = pageCache[date]?.exercises
                ?: historicalCache[date]?.exercises
                ?: emptyList()

            exercises.forEach { item ->
                val hardSets = item.sets.count { set ->
                    set.isCompleted && HardSetConstants.isHardSet(set)
                }
                item.template?.primaryMuscles?.forEach { muscle ->
                    volumeMap[muscle] = (volumeMap[muscle] ?: 0) + hardSets
                }
            }
        }

        return volumeMap.map { (muscle, hardSetsDone) ->
            MuscleVolume(
                muscleGroup = muscle,
                hardSetsDone = hardSetsDone,
                weeklyTarget = targets[muscle] ?: getDefaultTarget(muscle)
            )
        }.sortedByDescending { it.hardSetsDone }
    }


    private fun observeNextDayTemplate() {
        viewModelScope.launch {
            userPrefsRepository.userPreferencesFlow.collect { prefs ->
                val activeProgram = trainingProgramRepository.getFirstProgram() ?: return@collect
                val days =
                    trainingProgramRepository.getWorkoutDaysForProgram(activeProgram.id).first()
                val nextDay = days.getOrNull(prefs.nextWorkoutIndex) ?: days.firstOrNull()
                _state.update { it.copy(nextDayTemplateId = nextDay?.id) }
            }
        }
    }

    // I WorkoutSessionViewModel.kt
    fun setActiveInput(exerciseId: Long, setId: Long, type: AdjustType, initialValue: String) {
        _activeInput.value = ActiveInputTarget(exerciseId, setId, type, initialValue)
    }
    fun adjustActiveValueByStep(step: Double) {
        val input = _activeInput.value ?: return
        val current = input.currentValue.toDoubleOrNull() ?: 0.0
        val newValue = (current + step).coerceAtLeast(0.0)
        val formatted = when (input.type) {
            AdjustType.WEIGHT -> formatWeight(newValue)
            AdjustType.REPS -> newValue.toInt().toString()
            AdjustType.RPE -> formatRpe(newValue.toFloat())
        }
        _activeInput.value = input.copy(currentValue = formatted)
    }
    private val _scrollToToday = MutableSharedFlow<Unit>()
    val scrollToToday: SharedFlow<Unit> = _scrollToToday.asSharedFlow()


    fun requestScrollToToday() {
        viewModelScope.launch { _scrollToToday.emit(Unit) }
    }
    fun updateSetAtomically(setId: Long, weight: Double, reps: Int, rpe: Float?, date: LocalDate) {
        viewModelScope.launch {
            val metrics = SetMetricsCalculator.calculate(weight, reps)
            applyOptimisticSetUpdate(setId, date) { set ->
                set.copy(
                    weight = weight,
                    reps = reps,
                    rpe = rpe,
                    volume = metrics.volume,
                    estimated1RM = metrics.estimated1RM
                )
            }
            try {
                loggingRepository.updateSetAtomically(setId, weight, reps, rpe)
                _muscleVolumeTrigger.emit(Unit)   // 🆕

            } catch (e: Exception) {
                Log.e(TAG, "Failed to update set atomically", e)
                invalidateCache(date)
            }
        }
    }

    private fun addPageToCacheLimited(
        currentCache: Map<LocalDate, WorkoutPageState>,
        date: LocalDate,                     // datoen der tilføjes/opdateres
        pageState: WorkoutPageState,
        visibleDates: Set<LocalDate> = emptySet(),  // pagerens aktuelle sider
        today: LocalDate = LocalDate.now()
    ): Pair<Map<LocalDate, WorkoutPageState>, List<LocalDate>> {
        val mutableCache = currentCache.toMutableMap()
        mutableCache[date] = pageState

        if (mutableCache.size > MAX_PAGE_CACHE_SIZE) {
            // Beskyt hele den aktuelle uge (mandag – søndag)
            val weekStart = today.with(java.time.DayOfWeek.MONDAY)
            val weekDates = (0..6).map { weekStart.plusDays(it.toLong()) }.toSet()

            // Beskyt: hele ugen, i dag, den tilføjede dato, plus viewport og naboer
            val protected = weekDates + today + date + visibleDates +
                    visibleDates.flatMap { listOf(it.minusDays(1), it.plusDays(1)) }

            // Kandidater til eviction = alle der IKKE er beskyttede
            val candidates = mutableCache.filterKeys { it !in protected }

            if (candidates.isNotEmpty()) {
                // Fjern den ældste (lavest loadedAt) – tomme (0) ryger først
                val oldestKey = candidates.minByOrNull { (_, state) -> state.loadedAt }?.key
                oldestKey?.let {
                    Log.d(TAG, "Evicted pageCache: $it (loadedAt=${mutableCache[it]?.loadedAt})")
                    mutableCache.remove(it)
                    return mutableCache to listOf(it)   // returnér evicted key til job-cleanup
                }
            }
        }
        return mutableCache to emptyList()
    }

    /*
        /**
         * Dagens workout: Bruger den nye getExercisesWithSetsFlow for atomic loading
         */
        @OptIn(ExperimentalCoroutinesApi::class)
        private fun loadTodayWorkout() {
            viewModelScope.launch {
                _state.update { it.copy(isLoading = true) }

                loggingRepository.getWorkoutByDateFlow(LocalDate.now())
                    .flatMapLatest { workout ->
                        if (workout == null) {
                            flowOf(null to emptyList<PlannedExerciseWithSets>())
                        } else {
                            combine(
                                flowOf(workout),
                                loggingRepository.getExercisesWithSetsFlow(workout.id)
                            ) { w, exercisesWithSets ->
                                if (exercisesWithSets.isNotEmpty() && templateCache.isEmpty()) {
                                    preloadCaches(exercisesWithSets.map { it.exercise.exerciseId })
                                }
                                w to exercisesWithSets
                            }
                        }
                    }
                    .catch { e -> Log.e(TAG, "Error loading today workout", e) }
                    .collectLatest { (workout, exercisesWithSets) ->
                        updateStateFromWorkoutData(workout, exercisesWithSets, isToday = true)
                    }
            }
        }*/

    /**
     * Historiske datoer: One-shot load med LRU cache
     */
    private fun loadHistoricalDate(date: LocalDate) {
        val cached = _state.value.historicalCache[date]
        if (cached != null && !cached.isLoading) {
            return
        }

        viewModelScope.launch {
            _state.update { current ->
                current.copy(
                    historicalCache = addToCacheLimited(
                        current.historicalCache,
                        date,
                        HistoricalWorkoutState(date, isLoading = true)
                    )
                )
            }

            try {
                val workout = loggingRepository.getWorkoutByDate(date)

                if (workout != null) {
                    val exercisesWithSets = loggingRepository.getExercisesWithSetsSync(workout.id)

                    // Beregn totaler
                    val totalVolume = exercisesWithSets.sumOf { item ->
                        item.sets.filter { it.isCompleted }.sumOf { it.weight * it.reps }
                    }

                    // Byg ExerciseWithSets med metadata
                    val displayList = exercisesWithSets.map { relation ->
                        val ex = relation.exercise
                        val template = templateCache[ex.exerciseId]
                            ?: trainingProgramRepository.getExercise(ex.exerciseId).also {
                                templateCache = templateCache + (ex.exerciseId to it)
                            }

                        ExerciseWithSets(
                            exercise = ex,
                            template = template,
                            sets = relation.sets.sortedBy { it.setNumber },
                        )
                    }

                    val newState = HistoricalWorkoutState(
                        date = date,
                        isLoading = false,
                        workout = workout,
                        exercises = displayList,
                        totalVolume = totalVolume,
                        hasWorkout = true
                    )

                    _state.update { current ->
                        current.copy(
                            historicalCache = addToCacheLimited(
                                current.historicalCache,
                                date,
                                newState
                            )
                        )
                    }
                } else {
                    val emptyState = HistoricalWorkoutState(
                        date = date,
                        isLoading = false,
                        hasWorkout = false
                    )
                    _state.update { current ->
                        current.copy(
                            historicalCache = addToCacheLimited(
                                current.historicalCache,
                                date,
                                emptyState
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading historical date $date", e)
                val errorState = HistoricalWorkoutState(
                    date = date,
                    isLoading = false,
                    error = e.message
                )
                _state.update { current ->
                    current.copy(
                        historicalCache = addToCacheLimited(
                            current.historicalCache,
                            date,
                            errorState
                        )
                    )
                }
            }
        }
    }

    fun dismissSessionSummary() {
        _state.update { it.copy(isSessionFinished = false, sessionSummary = null) }
    }

    private suspend fun loadActiveProgramPeriodization() {
        val activeProgram = trainingProgramRepository.getFirstProgram()
        val periodization = activeProgram?.let { program ->
            ProgramPeriodization(
                programId = program.id,
                programName = program.name,
                blockType = BlockType.fromString(program.blockType),
                mesoName = program.mesoName ?: program.name,
                weekNumber = program.currentWeek,
                progressionScheme = program.progressionScheme ?: "RPE-based"
            )
        }
        _state.update { it.copy(activeProgramPeriodization = periodization) }
    }

    fun advanceToNextWeek() {
        viewModelScope.launch {
            val current = _state.value.activeProgramPeriodization ?: return@launch
            val program = programRepository.getProgramById(current.programId) ?: return@launch
            val updated = program.copy(currentWeek = program.currentWeek + 1)
            programRepository.updateProgram(updated)
            loadActiveProgramPeriodization()
        }
    }

    /**
     * LRU Cache med size limit. Fjerner ældste entry ved overflow.
     */
    private fun addToCacheLimited(
        currentCache: Map<LocalDate, HistoricalWorkoutState>,
        date: LocalDate,
        state: HistoricalWorkoutState
    ): Map<LocalDate, HistoricalWorkoutState> {
        val mutableCache = currentCache.toMutableMap()
        mutableCache[date] = state

        if (mutableCache.size > MAX_PAGE_CACHE_SIZE) {
            val oldest = mutableCache.minByOrNull { (_, cached) -> cached.loadedAt }?.key
            oldest?.let {
                mutableCache.remove(it)
                Log.d(TAG, "Cache LRU evicted: $it")
            }
        }

        return mutableCache
    }


    /**
     * Forudindlæser og administrerer caching af datoer i kalenderens pager.
     * @param visibleDates De datoer, der aktuelt er synlige i pageren (typisk 3: venstre, center, højre)
     */
    fun preloadDates(visibleDates: Set<LocalDate>) {
        val today = LocalDate.now()

        // Beskyttede datoer: synlige datoer + i dag, i går, i morgen
        // Dette sikrer, at muscle volume beregning altid har data for hele ugen
        val protectedDates = visibleDates + setOf(
            today,
            today.minusDays(1),
            today.plusDays(1)
        )

        // 1. Start jobs for alle synlige datoer, hvis de ikke allerede kører
        visibleDates.forEach { date ->
            val existingJob = pageJobs[date]
            if (existingJob == null || !existingJob.isActive) {
                // Send visibleDates med, så cache-funktionen kan beskytte dem mod eviction
                loadPageForDate(date, visibleDates)
                Log.d(TAG, "Started preload job for $date")
            }
        }

        // 2. Ryd jobs for datoer, der hverken er synlige eller beskyttede
        val jobsToCancel = pageJobs.keys.filter { it !in protectedDates }
        jobsToCancel.forEach { date ->
            pageJobs[date]?.cancel()
            pageJobs.remove(date)
            Log.d(TAG, "Cancelled and removed job for $date (no longer visible or protected)")
        }

        // 3. (Valgfrit) Log cache-størrelse til debugging
        Log.d(
            TAG,
            "Active pageJobs: ${pageJobs.keys}, pageCache size: ${_state.value.pageCache.size}"
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun loadPageForDate(
        date: LocalDate,
        visibleDates: Set<LocalDate> = emptySet()
    ) {
        pageJobs[date]?.cancel()
        pageJobs[date] = viewModelScope.launch {

            // 🆕 STALE‑WHILE‑REVALIDATE: Sæt kun loading, hvis vi IKKE allerede har data
            val existingPage = _state.value.pageCache[date]
            if (existingPage == null || existingPage.isLoading) {
                _state.update { s ->
                    val (newCache, evicted) = addPageToCacheLimited(
                        currentCache = s.pageCache,
                        date = date,
                        pageState = WorkoutPageState.loading(date),
                        visibleDates = visibleDates,
                        today = LocalDate.now()
                    )
                    evicted.forEach { pageJobs[it]?.cancel(); pageJobs.remove(it) }
                    s.copy(pageCache = newCache)
                }
            }


            // ONE‑SHOT FETCH – ingen Flow der overskriver UI
            try {
                val workout = loggingRepository.getWorkoutByDate(date)
                if (workout == null) {
                    _state.update { s ->
                        val (newCache, evicted) = addPageToCacheLimited(
                            currentCache = s.pageCache,
                            date = date,
                            pageState = WorkoutPageState.empty(date),
                            visibleDates = visibleDates,
                            today = LocalDate.now()
                        )
                        evicted.forEach { pageJobs[it]?.cancel(); pageJobs.remove(it) }
                        s.copy(pageCache = newCache)
                    }
                    return@launch
                }

                val exercises = loggingRepository.getExercisesForWorkout(workout.id)
                val exerciseIds = exercises.map { it.id }
                val templateIds = exercises.map { it.exerciseId }.distinct()

                if (historyCache.isEmpty() || templateIds.any { it !in historyCache }) {
                    historyCache = historyCache + loggingRepository.getExercisesHistory(templateIds)
                    prCache =
                        prCache + loggingRepository.getPersonalRecordsForExercises(templateIds)
                    templateCache = templateCache + templateIds.associateWith { id ->
                        trainingProgramRepository.getExercise(id)
                    }
                }

                val allSets = loggingRepository.getSetsForMultipleExercises(exerciseIds)
                val setsMap = allSets.groupBy { it.plannedExerciseId }

                val displayList = exercises.map { ex ->
                    val sets = (setsMap[ex.id] ?: emptyList()).sortedBy { it.setNumber }
                    val history = historyCache[ex.exerciseId] ?: emptyList()
                    val historicalBest = prCache[ex.exerciseId] ?: 0.0
                    val currentBest =
                        sets.filter { it.isCompleted }.maxOfOrNull { it.estimated1RM } ?: 0.0

                    // Parse progression strategy
                    val parsedStrategy = ex.progressionStrategyJson?.let { json ->
                        runCatching {
                            jsonParser.decodeFromString<ProgressionStrategy>(json)
                        }.getOrElse { e ->
                            // Polymorf parsing fejlede → prøv direkte RpeAuto (legacy format)
                            Log.w(
                                TAG,
                                "Polymorphic parse failed for exercise ${ex.id}, trying direct RpeAuto: ${e.message}"
                            )
                            runCatching {
                                Json.decodeFromString<ProgressionStrategy.RpeAuto>(json) as ProgressionStrategy
                            }.getOrElse { e2 ->
                                Log.e(
                                    TAG,
                                    "Direct RpeAuto parse also failed for exercise ${ex.id}",
                                    e2
                                )
                                null
                            }
                        }
                    }

                    val currentBlock = _state.value.activeProgramPeriodization?.blockType
                    val activeStrategy =
                        parsedStrategy?.let { adjustStrategyForBlock(it, currentBlock) }

                    val targetDisplay = buildTargetDisplay(
                        nextWeight = ex.nextSessionTargetWeight,
                        nextReps = ex.nextSessionTargetReps,
                        nextRpe = ex.nextSessionTargetRpe,
                        strategy = activeStrategy, // Brug den justerede!
                        blockType = currentBlock   // Send blokken med til formatering
                    )

                    ExerciseWithSets(
                        exercise = ex,
                        template = templateCache[ex.exerciseId],
                        sets = sets,
                        history = history,
                        suggestedWeight = calculateLoadSuggestion(ex, history),
                        isPrInSession = currentBest > historicalBest && historicalBest > 0.0,
                        historicalBest1RM = historicalBest,
                        fatigueStatus = AnalyticsCalculator.checkFatigue(
                            currentBest,
                            historicalBest
                        ),
                        progressionStrategy = parsedStrategy,
                        targetDisplay = targetDisplay
                    )
                }

                val pageState = WorkoutPageState(
                    date = date,
                    isLoading = false,
                    workout = workout,
                    exercises = displayList,
                    totalVolume = displayList.sumOf { item ->
                        item.sets.filter { it.isCompleted }.sumOf { it.volume }
                    },
                    hasWorkout = true,
                    loadedAt = System.currentTimeMillis()
                )

                _state.update { s ->
                    val (newCache, evicted) = addPageToCacheLimited(
                        currentCache = s.pageCache,
                        date = date,
                        pageState = pageState,
                        visibleDates = visibleDates,
                        today = LocalDate.now()
                    )
                    evicted.forEach { pageJobs[it]?.cancel(); pageJobs.remove(it) }
                    s.copy(pageCache = newCache)
                }

                _muscleVolumeTrigger.emit(Unit)


            } catch (e: Exception) {
                Log.e(TAG, "Error loading page for $date", e)
                _state.update { s ->
                    val (newCache, evicted) = addPageToCacheLimited(
                        currentCache = s.pageCache,
                        date = date,
                        pageState = WorkoutPageState.empty(date),
                        visibleDates = visibleDates,
                        today = LocalDate.now()
                    )
                    evicted.forEach { pageJobs[it]?.cancel(); pageJobs.remove(it) }
                    s.copy(pageCache = newCache)
                }
            }
        }
    }

    private fun buildTargetDisplay(
        nextWeight: Double?,
        nextReps: Int?,
        nextRpe: Float?,
        strategy: ProgressionStrategy?,
        blockType: BlockType?
    ): String? {
        val prefix = if (blockType == BlockType.DELOAD) "Deload: " else "→ "

        if (nextWeight != null && nextWeight > 0 && nextReps != null && nextRpe != null) {
            // Hvis der er et gemt target, men vi ER i deload, bør vi egentlig
            // nedjustere targetWeight her visuelt (f.eks. * 0.8), men for V1
            // markerer vi det bare tydeligt.
            return String.format(
                Locale.US,
                "%s%.1f×%d @%.0f",
                prefix,
                nextWeight,
                nextReps,
                nextRpe
            )
        }

        if (strategy is ProgressionStrategy.RpeAuto) {
            val backoffStr = if (strategy.backoffSetCount > 0) {
                " + %d×%.0f%%".format(strategy.backoffSetCount, strategy.backoffPercentage * 100)
            } else ""

            return String.format(
                Locale.US,
                "%sPlan: %d reps @ RPE %.1f%s",
                if (blockType == BlockType.DELOAD) "Deload " else "",
                strategy.targetReps,
                strategy.targetRpe,
                backoffStr
            )
        }
        return null
    }

    fun copyWorkoutFromDate(sourceDate: LocalDate, targetDate: LocalDate) {
        viewModelScope.launch {
            try {
                val sourceWorkout = loggingRepository.getWorkoutByDate(sourceDate) ?: return@launch
                val sourceExercises = loggingRepository.getExercisesWithSetsSync(sourceWorkout.id)
                val targetWorkoutId =
                    loggingRepository.createBlankSession(targetDate) // Genbruger hvis findes

                sourceExercises.forEach { relation ->
                    val setsToInsert = relation.sets.map { set ->
                        val metrics = SetMetricsCalculator.calculate(set.weight, set.reps)
                        set.copy(
                            id = 0L,
                            isCompleted = false,
                            volume = metrics.volume,
                            estimated1RM = metrics.estimated1RM
                        )
                    }
                    loggingRepository.insertExerciseAndSets(
                        exercise = relation.exercise.copy(id = 0L, workoutId = targetWorkoutId),
                        sets = setsToInsert
                    )
                }
                invalidateCache(targetDate)
            } catch (e: Exception) {
                Log.e(TAG, "Error copying workout", e)
            }
        }
    }

    fun getPageState(date: LocalDate): WorkoutPageState {
        // 1. Prioriter pageCache – det er vores mest opdaterede UI-state
        val cached = _state.value.pageCache[date]
        if (cached != null) return cached

        // 2. Fallback til historicalCache – data er allerede hentet tidligere i dag/ugen
        val hist = _state.value.historicalCache[date]
        if (hist != null && !hist.isLoading) {
            return WorkoutPageState(
                date = date,
                isLoading = false,
                workout = hist.workout,
                exercises = hist.exercises,
                totalVolume = hist.totalVolume,
                hasWorkout = hist.hasWorkout,
                loadedAt = hist.loadedAt
            )
        }

        // 3. Første gang vi ser datoen: Vis loading (vil blive til skeleton senere)
        return WorkoutPageState.loading(date)
    }
    /*
        private suspend fun updateStateFromWorkoutData(
            workout: PlannedWorkout?,
            exercisesWithSets: List<PlannedExerciseWithSets>,
            isToday: Boolean
        ) {
            if (workout == null) {
                _state.update { it.copy(isLoading = false, workout = null, exercises = emptyList()) }
                return
            }

            val displayList = exercisesWithSets.map { relation ->
                val ex = relation.exercise
                val sets = relation.sets.sortedBy { it.setNumber }
                val template = templateCache[ex.exerciseId]
                val history = historyCache[ex.exerciseId] ?: emptyList()
                val historicalBest = prCache[ex.exerciseId] ?: 0.0
                val currentBest = sets.filter { it.isCompleted }.maxOfOrNull { it.estimated1RM } ?: 0.0

                ExerciseWithSets(
                    exercise = ex,
                    template = template,
                    sets = sets,
                    history = history,
                    suggestedWeight = calculateLoadSuggestion(ex, history),
                    isPrInSession = currentBest > historicalBest && historicalBest > 0.0,
                    historicalBest1RM = historicalBest,
                    fatigueStatus = AnalyticsCalculator.checkFatigue(currentBest, historicalBest)
                )
            }

            val totalVolume = displayList.sumOf { item ->
                item.sets.filter { it.isCompleted }.sumOf { it.volume }
            }

            val today = LocalDate.now()
            val cacheUpdate = if (isToday) {
                mapOf(
                    today to HistoricalWorkoutState(
                        date = today,
                        isLoading = false,
                        workout = workout,
                        exercises = displayList,
                        totalVolume = totalVolume,
                        hasWorkout = true
                    )
                )
            } else emptyMap()

            _state.update {
                it.copy(
                    workout = workout,
                    exercises = displayList,
                    muscleVolumes = calculateWeeklyMuscleVolume(
                        displayList,
                        it.historicalCache + cacheUpdate
                    ),
                    isLoading = false,
                    totalVolume = totalVolume,
                    historicalCache = it.historicalCache + cacheUpdate
                )
            }
        }
    */
    // ═══════════════════════════════════════════════════════════
    // MUTATIONER MED CACHE INVALIDERING
    // ═══════════════════════════════════════════════════════════

    fun createWorkoutFromTemplate(templateDayId: Long, date: LocalDate) {
        viewModelScope.launch {
            try {
                loggingRepository.createSessionFromTemplate(templateDayId, date)
                invalidateCache(date)
            } catch (e: Exception) {
                android.util.Log.e("IronLog", "createWorkoutFromTemplate failed", e)
            }
        }
    }


    fun addSet(plannedExerciseId: Long, date: LocalDate) {
        viewModelScope.launch {
            val currentPage = _state.value.pageCache[date] ?: return@launch

            // Generer midlertidigt negativt ID
            val tempId = -(System.currentTimeMillis() % 1_000_000L)

            val targetExercise = currentPage.exercises.find { it.exercise.id == plannedExerciseId }
                ?: return@launch

            val currentSets = targetExercise.sets
            val lastSet = currentSets.maxByOrNull { it.setNumber }
            val newSetNumber = (currentSets.maxOfOrNull { it.setNumber } ?: 0) + 1

            val newSet = SetInput(
                id = tempId,
                plannedExerciseId = plannedExerciseId,
                setNumber = newSetNumber,
                weight = lastSet?.weight ?: 0.0,
                reps = lastSet?.reps ?: targetExercise.exercise.targetReps,
                rpe = lastSet?.rpe ?: targetExercise.exercise.targetRpe, volume = 0.0,
                estimated1RM = 0.0,
                isCompleted = false
            )

            // Optimistisk UI‑opdatering
            val updatedExercises = currentPage.exercises.map { ex ->
                if (ex.exercise.id == plannedExerciseId) {
                    ex.copy(sets = ex.sets + newSet)
                } else ex
            }

            _state.update { state ->
                state.copy(
                    pageCache = state.pageCache + (date to currentPage.copy(exercises = updatedExercises))
                )
            }

            try {
                // Gem i DB og få det ægte ID
                val realId =
                    loggingRepository.addSetToExerciseAndReturnId(plannedExerciseId, newSet)

                // Erstat tempId med realId uden at trigge recomposition
                _state.update { state ->
                    val page = state.pageCache[date] ?: return@update state
                    val fixedExercises = page.exercises.map { ex ->
                        if (ex.exercise.id == plannedExerciseId) {
                            val updatedSets = ex.sets.map { set ->
                                if (set.id == tempId) set.copy(id = realId) else set
                            }
                            ex.copy(sets = updatedSets)
                        } else ex
                    }
                    state.copy(
                        pageCache = state.pageCache + (date to page.copy(exercises = fixedExercises))
                    )
                }

                // Opdater muskelvolumen i baggrunden
                _muscleVolumeTrigger.emit(Unit)

            } catch (e: Exception) {
                Log.e(TAG, "Error adding set", e)
                // Rollback: fjern temp sæt og genindlæs fra DB
                invalidateCache(date)
            }
        }
    }


    /**
     * Applies an optimistic update to a single set in today's pageCache.
     * Recalculates exercise-level metadata (isPrInSession, fatigueStatus)
     * and updates totalVolume + muscleVolumes.
     */
    private suspend fun applyOptimisticSetUpdate(
        setId: Long,
        date: LocalDate,
        transform: (SetInput) -> SetInput
    ) {
        _state.update { current ->
            val page = current.pageCache[date] ?: return@update current
            val newExercises = page.exercises.map { exerciseWithSets ->
                val newSets = exerciseWithSets.sets.map { set ->
                    if (set.id == setId) transform(set) else set
                }

                // Recalculate exercise-level metadata that depends on sets
                val currentBest =
                    newSets.filter { it.isCompleted }.maxOfOrNull { it.estimated1RM } ?: 0.0
                val historicalBest = prCache[exerciseWithSets.exercise.exerciseId] ?: 0.0

                exerciseWithSets.copy(
                    sets = newSets,
                    isPrInSession = currentBest > historicalBest && historicalBest > 0.0,
                    fatigueStatus = AnalyticsCalculator.checkFatigue(currentBest, historicalBest),
                    // Keep suggestedWeight unchanged (depends on history, not current session)
                )
            }

            val newTotalVolume = newExercises.sumOf { item ->
                item.sets.filter { it.isCompleted }.sumOf { it.volume }
            }



            current.copy(
                pageCache = current.pageCache + (date to page.copy(
                    exercises = newExercises,
                    totalVolume = newTotalVolume
                )),
            )
        }
    }

    fun loadExercisesForPicker() {
        viewModelScope.launch {
            exerciseRepository.allExercises.collect { all ->
                val grouped = all.groupBy { it.primaryMuscles.firstOrNull() ?: MuscleGroup.CORE }
                _state.update { it.copy(exercisePickerResults = grouped) }
            }
        }
    }


    fun onDeleteSet(setId: Long, date: LocalDate) {
        viewModelScope.launch {
            try {
                loggingRepository.deleteSet(setId)
                invalidateCache(date)
                _muscleVolumeTrigger.emit(Unit)   // 🆕

            } catch (e: Exception) {
                Log.e(TAG, "Error deleting set", e)
            }
        }
    }


    fun reorderExercises(exercises: List<ExerciseWithSets>, date: LocalDate) {
        if (date != LocalDate.now()) return // Kun tillad reordering for dagens workout

        viewModelScope.launch {
            try {
                // Forbered batch updates - brug 'id' ikke 'exerciseId'
                val updates = exercises.mapIndexed { index, item ->
                    com.example.mymenuapp.data.local.ExerciseOrderUpdate(
                        id = item.exercise.id,        // ← Rettet: 'id' ikke 'exerciseId'
                        newOrder = index
                    )
                }

                // Batch update i databasen
                loggingRepository.updateExerciseOrders(updates)

            } catch (e: Exception) {
                Log.e(TAG, "Error reordering exercises", e)
                // Ved fejl: reload data for at sikre konsistens
                invalidateCache(date)
            }
        }
    }

    fun filterExercisePicker(query: String) {
        viewModelScope.launch {
            exerciseRepository.allExercises.first().let { all ->
                val filtered = if (query.isBlank()) all
                else all.filter { it.name.contains(query, ignoreCase = true) }
                _state.update {
                    it.copy(
                        exercisePickerQuery = query,
                        exercisePickerResults = filtered.groupBy {
                            it.primaryMuscles.firstOrNull() ?: MuscleGroup.CORE
                        }
                    )
                }
            }
        }
    }

    fun toggleExercisePicker(id: Long) {
        _state.update {
            it.copy(
                exercisePickerSelected = if (id in it.exercisePickerSelected)
                    it.exercisePickerSelected - id
                else it.exercisePickerSelected + id
            )
        }
    }

    fun buildSessionFromScratch(date: LocalDate) {
        viewModelScope.launch {
            try {
                val workoutId = loggingRepository.createBlankSession(date) // Altid korrekt ID nu

                _state.value.exercisePickerSelected.forEachIndexed { index, exerciseId ->
                    val exercise = PlannedExercise(
                        workoutId = workoutId,
                        exerciseId = exerciseId,
                        order = index,
                        targetSets = 3,
                        targetReps = 8,
                        targetRpe = 8.0f,
                        targetWeight = null,
                        notes = ""
                    )
                    val sets = (1..3).map { i ->
                        SetInput(
                            plannedExerciseId = 0L,
                            setNumber = i,
                            weight = 0.0,
                            reps = 8,
                            rpe = 8.0f,
                            volume = 0.0,
                            estimated1RM = 0.0,
                            isCompleted = false
                        )
                    }
                    loggingRepository.insertExerciseAndSets(exercise, sets)
                }
                _state.update { it.copy(exercisePickerSelected = emptySet()) }
                invalidateCache(date)
            } catch (e: Exception) {
                Log.e(TAG, "Error building session from scratch", e)
            }
        }
    }

    fun toggleSetCompleted(setId: Long, isCompleted: Boolean, date: LocalDate) {
        viewModelScope.launch {
            try {
                // 1. Opdater databasen
                loggingRepository.updateSetCompleted(setId, isCompleted)

                // ══════ NYT: Håndter undo (fjern backoffs + opdater UI straks) ══════
                if (!isCompleted) {
                    val currentPage = _state.value.pageCache[date]
                    val exerciseWithSets = currentPage?.exercises?.find { ex ->
                        ex.sets.any { it.id == setId }
                    }
                    val completedSet = exerciseWithSets?.sets?.find { it.id == setId }

                    if (completedSet?.setNumber == 1) {
                        // Fjern alle auto‑genererede sæt fra cachen optimistisk
                        _state.update { currentState ->
                            val page = currentState.pageCache[date] ?: return@update currentState
                            val updatedExercises = page.exercises.map { ex ->
                                if (ex.exercise.id == exerciseWithSets?.exercise?.id) {
                                    val cleaned = ex.sets.filterNot { it.isAutoGenerated }
                                    ex.copy(sets = cleaned.map { if (it.id == setId) it.copy(isCompleted = false) else it })
                                } else ex
                            }
                            currentState.copy(pageCache = currentState.pageCache + (date to page.copy(exercises = updatedExercises)))
                        }

                        // Slet auto‑sæt i databasen i baggrunden
                        viewModelScope.launch(Dispatchers.IO) {
                            val autoSets = exerciseWithSets?.sets?.filter { it.isAutoGenerated } ?: emptyList()
                            autoSets.forEach { loggingRepository.deleteSet(it.id) }
                        }

                        _muscleVolumeTrigger.emit(Unit)
                        return@launch   // spring over resten – alt er håndteret
                    }
                }
                if (isCompleted) {
                    val page = _state.value.pageCache[date]
                    val hasAnyCompletedSet = page?.exercises
                        ?.flatMap { it.sets }
                        ?.any { it.isCompleted } == true
                    if (!hasAnyCompletedSet) {
                        _state.update { it.copy(sessionStartTime = System.currentTimeMillis()) }
                    }
                }

                // 2. Start timer hvis sættet blev markeret som færdigt
                if (isCompleted && _state.value.restTimerDuration > 0) {
                    startRestTimer(_state.value.restTimerDuration)
                }
                _muscleVolumeTrigger.emit(Unit)

                // 3. Find Sættet og Strategien (til resten af den oprindelige logik)
                val currentPage = _state.value.pageCache[date] ?: return@launch
                val exerciseWithSets =
                    currentPage.exercises.find { ex -> ex.sets.any { it.id == setId } }
                val completedSet = exerciseWithSets?.sets?.find { it.id == setId }

                // 4. BEREGN BACKOFFS (optimistisk – FØR databasen)
                var newBackoffSets: List<SetInput> = emptyList()
                var cleanedSets = exerciseWithSets?.sets ?: emptyList()

                if (isCompleted && completedSet?.setNumber == 1) {
                    val strategy =
                        exerciseWithSets?.progressionStrategy as? ProgressionStrategy.RpeAuto
                    if (strategy != null && strategy.backoffSetCount > 0) {
                        // Fjern gamle auto‑sæt fra UI (optimistisk)
                        cleanedSets = cleanedSets.filterNot { it.isAutoGenerated }

                        val targetData = ProgressionEngine.calculateNextSessionTarget(
                            strategy = strategy,
                            lastTopSet = TopSetData(
                                completedSet.weight,
                                completedSet.reps,
                                completedSet.rpe ?: strategy.targetRpe
                            )
                        )

                        newBackoffSets = targetData.backoffSets.mapIndexed { index, backoff ->
                            SetInput(
                                id = -(System.currentTimeMillis() + index), // midlertidigt negativt ID
                                plannedExerciseId = exerciseWithSets.exercise.id,
                                setNumber = 2 + index,
                                weight = backoff.weight,
                                reps = backoff.reps,
                                rpe = backoff.rpe,
                                isAutoGenerated = true,
                                isCompleted = false,
                                volume = 0.0,
                                estimated1RM = 0.0
                            )
                        }
                    }
                }

                // 5. OPDATER UI INSTANTANT (0ms latency)
                _state.update { currentState ->
                    val page = currentState.pageCache[date] ?: return@update currentState
                    val updatedExercises = page.exercises.map { ex ->
                        if (ex.exercise.id == exerciseWithSets?.exercise?.id) {
                            val setsWithCompleted = cleanedSets.map { s ->
                                if (s.id == setId) s.copy(isCompleted = isCompleted) else s
                            }
                            ex.copy(sets = setsWithCompleted + newBackoffSets)
                        } else ex
                    }
                    val newVolume = updatedExercises.sumOf { item ->
                        item.sets.filter { it.isCompleted }.sumOf { it.volume }
                    }
                    currentState.copy(
                        pageCache = currentState.pageCache + (date to page.copy(
                            exercises = updatedExercises,
                            totalVolume = newVolume
                        ))
                    )
                }

                // 6. SYNKRONISER MED DATABASE I BAGGRUNDEN (kun ID‑merge)
                if (newBackoffSets.isNotEmpty() && exerciseWithSets != null) {
                    launch(Dispatchers.IO) {
                        try {
                            // Slet gamle auto‑sæt i DB (dette snapshot er pre‑optimistisk og matcher DB)
                            val oldAutoSets = exerciseWithSets.sets.filter { it.isAutoGenerated }
                            oldAutoSets.forEach { loggingRepository.deleteSet(it.id) }

                            // Indsæt nye backoff‑sæt og byg tempId → realId mapping
                            val idMap = mutableMapOf<Long, Long>()
                            newBackoffSets.forEach { dummySet ->
                                val realId = loggingRepository.addSetToExerciseAndReturnId(
                                    dummySet.plannedExerciseId,
                                    dummySet.copy(id = 0L) // Room genererer nyt ID
                                )
                                idMap[dummySet.id] = realId
                            }

                            // Atomisk opdatering af cachen – kun ID'erne skiftes
                            _state.update { currentState ->
                                val page = currentState.pageCache[date] ?: return@update currentState
                                val updatedExercises = page.exercises.map { ex ->
                                    if (ex.exercise.id == exerciseWithSets.exercise.id) {
                                        val updatedSets = ex.sets.map { set ->
                                            idMap[set.id]?.let { realId -> set.copy(id = realId) } ?: set
                                        }
                                        ex.copy(sets = updatedSets)
                                    } else ex
                                }
                                currentState.copy(
                                    pageCache = currentState.pageCache + (date to page.copy(exercises = updatedExercises))
                                )
                            }
                        } catch (e: Exception) {
                            // Ved persistens‑fejl ruller vi cachen tilbage ved at genindlæse dagen
                            Log.e(TAG, "Bagggrundssynkronisering af backoff‑sæt fejlede", e)
                            invalidateCache(date)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error toggling set completion", e)
                // Hvis den indledende DB‑opdatering fejlede, er cachen muligvis allerede ændret.
                // Vi genindlæser siden for at sikre konsistens.
                invalidateCache(date)
            }
        }
    }

    // 1. TILFØJ DENNE FUNKTION I VIEWMODELLEN:
    private fun adjustStrategyForBlock(
        strategy: ProgressionStrategy,
        blockType: BlockType?
    ): ProgressionStrategy {
        if (strategy !is ProgressionStrategy.RpeAuto) return strategy
        return when (blockType) {
            BlockType.DELOAD -> strategy.copy(
                targetRpe = (strategy.targetRpe - 1.0f).coerceAtLeast(6.0f),
                backoffSetCount = 0 // Ingen backoffs i deload
            )
            // Tilføj PEAK eller INTENSIFICATION her senere hvis nødvendigt
            else -> strategy
        }
    }

    fun updatePeriodization(
        blockType: BlockType,
        mesoName: String,
        progressionScheme: String,
        currentDate: LocalDate
    ) {
        viewModelScope.launch {
            val current = _state.value.activeProgramPeriodization ?: return@launch
            val program = programRepository.getProgramById(current.programId) ?: return@launch
            val updated = program.copy(
                blockType = blockType.name,
                mesoName = mesoName,
                progressionScheme = progressionScheme
            )
            programRepository.updateProgram(updated)
            loadActiveProgramPeriodization() // Opdaterer _state.activeProgramPeriodization

            // ⚡ Målrettet, optimistisk opdatering (Zero-Flicker)
            _state.update { currentState ->
                val page = currentState.pageCache[currentDate] ?: return@update currentState

                val refreshedExercises = page.exercises.map { ex ->
                    // 1. Hent den RÅ strategi fra databasens sandhedskilde (JSON)
                    val rawStrategy = ex.exercise.progressionStrategyJson?.let { json ->
                        runCatching { jsonParser.decodeFromString<ProgressionStrategy>(json) }.getOrNull()
                    }

                    // 2. Anvend det nye Block-filter
                    val adjustedStrategy =
                        rawStrategy?.let { adjustStrategyForBlock(it, blockType) }

                    // 3. Byg den nye tekst til UI'et
                    val newTargetDisplay = buildTargetDisplay(
                        nextWeight = ex.nextSessionTargetWeight,
                        nextReps = ex.nextSessionTargetReps,
                        nextRpe = ex.nextSessionTargetRpe,
                        strategy = adjustedStrategy,
                        blockType = blockType
                    )

                    // 4. Returner den opdaterede række
                    ex.copy(
                        progressionStrategy = adjustedStrategy,
                        targetDisplay = newTargetDisplay
                    )
                }

                // 5. Gem i cachen
                currentState.copy(
                    pageCache = currentState.pageCache + (currentDate to page.copy(exercises = refreshedExercises))
                )
            }
        }
    }

    fun deleteExercise(plannedExerciseId: Long, date: LocalDate) {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    deletedExerciseId = plannedExerciseId,
                    deletedDate = date, // 🆕 Gem datoen her
                    showUndoSnackbar = true
                )
            }

            try {
                loggingRepository.deleteExercise(plannedExerciseId)
                invalidateCache(date)
                _muscleVolumeTrigger.emit(Unit)   // 🆕

            } catch (e: Exception) {
                android.util.Log.e("IronLog", "Error deleting exercise", e)
            }
        }
    }

    // 🆕 Fjern parameteren - ViewModellen kender den nu fra sin state!
    fun undoDeleteExercise() {
        viewModelScope.launch {
            val exerciseId = _state.value.deletedExerciseId ?: return@launch
            val date = _state.value.deletedDate ?: return@launch // 🆕 Hent datoen

            try {
                loggingRepository.restoreExercise(exerciseId)

                // Skjul snackbar og ryd op
                _state.update {
                    it.copy(
                        deletedExerciseId = null,
                        deletedDate = null,
                        showUndoSnackbar = false
                    )
                }
                invalidateCache(date)
                _muscleVolumeTrigger.emit(Unit)   // 🆕


            } catch (e: Exception) {
                android.util.Log.e("IronLog", "Error restoring exercise", e)
            }
        }
    }

    fun dismissUndoSnackbar() {
        _state.update {
            it.copy(
                showUndoSnackbar = false,
                deletedExerciseId = null,
                deletedDate = null
            )
        }
    }


    // WorkoutSessionViewModel.kt – invalidateCache (nuværende implementation)
    private fun invalidateCache(date: LocalDate) {
        _state.update { it.copy(historicalCache = it.historicalCache - date) }
        loadHistoricalDate(date)
        loadPageForDate(date)   // Henter nye data asynkront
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

    // I ViewModel
    fun loadAllTemplateDays() {
        viewModelScope.launch {
            val allPrograms = trainingProgramRepository.getAllPrograms()
            val result = allPrograms.associateWith { program ->
                trainingProgramRepository.getWorkoutDaysForProgram(program.id)
                    .first()
                    .filter { !it.isRestDay }
            }
            _state.update { it.copy(availableTemplatesByProgram = result) }
        }
    }

    fun finishWorkout(sleep: Int?, stress: Int?, fatigueRating: Int?) {
        viewModelScope.launch {
            val today = LocalDate.now()
            val workout = _state.value.pageCache[today]?.workout ?: return@launch
            val exercises = _state.value.pageCache[today]?.exercises ?: emptyList()

            // 1. UI Opdateres Instant
            loggingRepository.markWorkoutCompleteWithSurvey(
                workout.id,
                sleep,
                stress,
                fatigueRating
            )
            // Opdater cachen optimistisk, så navigation og Volume Header straks opdateres
            _state.update { current ->
                val today = LocalDate.now()
                val page = current.pageCache[today]
                if (page != null && page.workout != null) {
                    val updatedPage = page.copy(
                        workout = page.workout.copy(isCompleted = true)
                    )
                    current.copy(pageCache = current.pageCache + (today to updatedPage))
                } else current
            }
            context.startService(Intent(context, WorkoutTimerService::class.java).apply {
                action = "ACTION_SKIP"
            })
            val summary = AnalyticsCalculator.calculateSessionSummary(
                exercises,
                _state.value.sessionStartTime
            )

            _state.update {
                it.copy(
                    showSurvey = false,
                    isSessionFinished = true,
                    sessionSummary = summary
                )
            }


            // 2. ⚡ BAGGRUNDS-BEREGNING (Rører ikke Main Thread)
            launch(Dispatchers.IO) {
                exercises.forEach { exWithSets ->
                    val strategy = exWithSets.progressionStrategy as? ProgressionStrategy.RpeAuto
                        ?: return@forEach
                    val topSet = exWithSets.sets.find { it.setNumber == 1 && it.isCompleted }

                    val topSetData = topSet?.let {
                        TopSetData(
                            it.weight,
                            it.reps,
                            it.rpe ?: strategy.targetRpe
                        )
                    }

                    val nextTarget = ProgressionEngine.calculateNextSessionTarget(
                        strategy = strategy,
                        lastTopSet = topSetData,
                        failureStreak = exWithSets.exercise.consecutiveFailures ?: 0
                    )

                    val newFailures =
                        if (topSetData != null && topSetData.reps < strategy.targetReps && topSetData.rpe >= 9.5f) {
                            (exWithSets.exercise.consecutiveFailures ?: 0) + 1
                        } else 0

                    loggingRepository.updateNextSessionTargets(
                        exerciseId = exWithSets.exercise.id,
                        weight = nextTarget.weight,
                        reps = nextTarget.reps,
                        rpe = nextTarget.rpe,
                        failures = newFailures
                    )
                }
            }
        }
    }

    fun exportSessionData(context: Context) {
        viewModelScope.launch {
            val today = LocalDate.now()
            val pageState = _state.value.pageCache[today] ?: return@launch
            val workout = pageState.workout ?: return@launch
            val exercises = pageState.exercises
            val data = exercises.flatMap { it.sets }

            val csv = StringBuilder("Date,Exercise,Set,Weight,Reps,RPE,Volume,e1RM\n")
            data.forEach { s ->
                val exerciseName = exercises
                    .find { it.exercise.id == s.plannedExerciseId }?.template?.name ?: "Unknown"
                csv.append("${workout.scheduledDate},$exerciseName,${s.setNumber},${s.weight},${s.reps},${s.rpe ?: ""},${s.volume},${s.estimated1RM}\n")
            }

            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, csv.toString())
            }
            context.startActivity(Intent.createChooser(sendIntent, "Eksporter Træningsdata"))
        }
    }

    private fun calculateLoadSuggestion(
        planned: PlannedExercise,
        history: List<SetInput>
    ): Double? {
        val lastBestSet = history.maxByOrNull { it.estimated1RM } ?: return null
        val lastE1RM = lastBestSet.estimated1RM.takeIf { it > 0.0 } ?: return null
        val targetReps = if (planned.targetReps > 0) planned.targetReps else 8   // ✅ tilføjet
        val targetRpe = planned.targetRpe ?: 8.0f
        val targetRir = (10f - targetRpe).roundToInt().coerceAtLeast(0)
        val suggested = lastE1RM / (1 + (targetReps + targetRir) / 30.0)
        return floor(suggested / 2.5) * 2.5
    }


}
