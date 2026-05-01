package com.example.mymenuapp.ui.screens.training.log

import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.local.ExerciseOrderUpdate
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
import com.example.mymenuapp.data.repository.LoggingRepository.CreateSessionResult
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.domain.OneRMCalculator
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
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Named
import kotlin.math.floor
import kotlin.math.roundToInt

data class MuscleVolume(
    val muscleGroup: MuscleGroup,
    val hardSetsDone: Int,
    val weeklyTarget: Int = 12,
    val isAutoAdjusted: Boolean = false   // ← NY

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

data class FocusTarget(
    val exerciseId: Long,
    val setNumber: Int,
    val timestamp: Long = System.currentTimeMillis()
)

data class WorkoutSessionState(
    val activeFocusTarget: FocusTarget? = null,

    val muscleGroupTargetBaselines: Map<MuscleGroup, Int> = emptyMap(),
    val currentPageDate: LocalDate = LocalDate.now(),
    val surveySleep: Int = 5,
    val surveyStress: Int = 5,
    val surveySessionRpe: Int = 7,
    val errorMessage: String? = null,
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
    val pendingSwapPlannedExerciseId: Long? = null,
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
    val currentValue: String,
    val isFirstKeystroke: Boolean = true
)

data class ToggleMutation(
    val exercises: List<ExerciseWithSets>,
    val totalVolume: Double,
    val focusTarget: FocusTarget?,
    val isFirstComplete: Boolean,
    val backoffsToPersist: List<SetInput>,
    val backoffsToRemove: List<Long>,
    val didUndoSet1: Boolean,
    val shouldTriggerSurvey: Boolean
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
    @Named("ironlog_json") private val jsonParser: Json,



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
    private val tempIdCounter = AtomicLong(-1L)
    private fun nextTempId(): Long = tempIdCounter.getAndDecrement()
    private val _templateCache = MutableStateFlow<Map<Long, Exercise?>>(emptyMap())
    private val _historyCache  = MutableStateFlow<Map<Long, List<SetInput>>>(emptyMap())
    private val _prCache       = MutableStateFlow<Map<Long, Double>>(emptyMap())
    private val _strategyParseCache = ConcurrentHashMap<String, ProgressionStrategy>()

    private val _scrollToTop = MutableSharedFlow<Unit>()
    private val _state = MutableStateFlow(WorkoutSessionState(isLoading = true))
    private val _muscleVolumeTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val _isBottomNavVisible = MutableStateFlow(true)
    val isBottomNavVisible: StateFlow<Boolean> = _isBottomNavVisible.asStateFlow()

    fun requestCreateWorkoutFromTemplate(
        templateDayId: Long,
        date: LocalDate,
        forceOverwrite: Boolean = false
    ) {
        viewModelScope.launch {
            when (val result = loggingRepository.createSessionFromTemplate(templateDayId, date, forceOverwrite)) {
                is CreateSessionResult.Success -> invalidateCache(date)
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
            loggingRepository.createSessionFromTemplate(dayId, date, forceOverwrite = true)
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

    fun requestScrollToTop() {
        viewModelScope.launch { _scrollToTop.emit(Unit) }
    }

    fun startRestTimer(seconds: Int) {
        _state.update { it.copy(restTimerDuration = seconds) }  // ← gem valget

        timerManager.startTimer(seconds)

        val intent = Intent(context, WorkoutTimerService::class.java).apply {
            action = "ACTION_START"
            putExtra("SECONDS", seconds)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    val state: StateFlow<WorkoutSessionState> = _state.asStateFlow()
    private val pageJobs = mutableMapOf<LocalDate, Job>()


    init {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                loggingRepository.migrateLegacyBackoffs()
            } catch (e: Exception) {
                Log.e(TAG, "Legacy migration failed", e)
            }
            withContext(Dispatchers.Main) {
                preloadDates(setOf(LocalDate.now()))
            }
        }
        // 1. Brugerpræferencer (barbell weight m.m.) – uændret
        viewModelScope.launch {
            userPrefsRepository.userPreferencesFlow.collect { prefs ->
                _state.update { it.copy(barbellWeight = prefs.barbellWeight) }
            }
        }

        // 2. Næste skabelon-dag – uændret
        viewModelScope.launch {
            val nextId = loggingRepository.getNextScheduledDayId()
            _state.update { it.copy(nextDayTemplateId = nextId) }
        }

        // 3. Forudindlæsning af datoer omkring i dag – uændret
        val today = LocalDate.now()
        preloadDates(setOf(today))
        viewModelScope.launch {
            delay(300)
            val weekStart = today.with(java.time.DayOfWeek.MONDAY)
            val weekDates = (0..6).map { weekStart.plusDays(it.toLong()) }.toSet()
            preloadDates(weekDates)
        }

        // 4. Lyt til ændringer i næste skabelon-dag – uændret
        observeNextDayTemplate()

        // 🆕 REAKTIV TARGETS (baseline → effektiv)
        viewModelScope.launch {
            combine(
                targetRepository.getAllTargetsFlow(),
                _state.map { it.activeProgramPeriodization?.blockType }.distinctUntilChanged()
            ) { baselineMap, blockType ->
                baselineMap to blockType
            }.collect { (baselineMap, blockType) ->
                val effective = MuscleGroup.entries.associateWith { muscle ->
                    computeEffectiveTarget(muscle, blockType, baselineMap[muscle])
                }
                _state.update {
                    it.copy(
                        muscleGroupTargets = effective,
                        muscleGroupTargetBaselines = baselineMap
                    )
                }
            }
        }

        // 🆕 Ugentlig muskelvolumen – bruger nu effective targets fra state
        viewModelScope.launch {
            combine(
                _muscleVolumeTrigger.onStart { emit(Unit) },
                _state.map { it.muscleGroupTargets }.distinctUntilChanged()
            ) { _, effectiveTargets ->
                withContext(Dispatchers.Default) {
                    calculateWeeklyMuscleVolume(effectiveTargets)
                }
            }.debounce(100)
                .collect { newVolumes ->
                    _state.update { it.copy(muscleVolumes = newVolumes) }
                }
        }

        // 6. REAKTIV PERIODISERING – OPDATERES ØJEBLIKKELIGT VED PROGRAM‑ÆNDRINGER – uændret
        viewModelScope.launch {
            trainingProgramRepository.getActiveProgramFlow()
                .flowOn(Dispatchers.IO)
                .distinctUntilChanged { old, new ->
                    old?.name == new?.name &&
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

    private fun computeEffectiveTarget(
        muscle: MuscleGroup,
        blockType: BlockType?,
        baselineFromDb: Int?
    ): Int {
        val baseline = baselineFromDb ?: getDefaultTarget(muscle)

        val multiplier = blockType?.volumeMultiplier ?: 1.0f

        val raw = baseline * multiplier
        val rounded = if (raw % 2.0 >= 1.0) (raw + 1).toInt() else raw.toInt()

        return rounded.coerceIn(2, 36)
    }

    fun setCurrentPageDate(date: LocalDate) {
        val oldWeek = _state.value.currentPageDate.with(DayOfWeek.MONDAY)
        val newWeek = date.with(DayOfWeek.MONDAY)
        _state.update { it.copy(currentPageDate = date) }
        if (oldWeek != newWeek) {
            viewModelScope.launch {
                val weekDays = (0..6).map { newWeek.plusDays(it.toLong()) }
                preloadDates(weekDays.toSet())
                _muscleVolumeTrigger.emit(Unit)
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
            // Fjern optimistisk state‑update – flowet vil opdatere automagisk
            try {
                targetRepository.saveTargets(targets)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save targets", e)
            }
            _muscleVolumeTrigger.emit(Unit)   // udløs volume‑beregning
        }
    }

    private val _activeInput = MutableStateFlow<ActiveInputTarget?>(null)
    val activeInput: StateFlow<ActiveInputTarget?> = _activeInput.asStateFlow()


    private fun formatWeight(v: Double): String =
        if (v % 1.0 == 0.0) v.toInt().toString() else v.toString()

    private fun formatRpe(v: Float): String =
        if (v % 1.0f == 0.0f) v.toInt().toString() else "%.1f".format(java.util.Locale.US, v)

    fun onContextAdd() {
        val step = when (_activeInput.value?.type) {
            AdjustType.WEIGHT -> 2.5
            AdjustType.REPS -> 1.0
            AdjustType.RPE -> 0.5
            else -> 0.0
        }
        if (step > 0) adjustActiveValueByStep(step)
    }

    fun onContextSub() {
        val step = when (_activeInput.value?.type) {
            AdjustType.WEIGHT -> -2.5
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
                val newValue =
                    if (input.currentValue.isEmpty()) null else input.currentValue.toFloatOrNull()
                        ?: currentSet.rpe
                updateSetAtomically(input.setId, currentSet.weight, currentSet.reps, newValue, date)
            }
        }
    }



    private fun findNextTarget(page: WorkoutPageState, currentExId: Long, currentSetId: Long): FocusTarget? {
        val exercises = page.exercises
        val exIndex = exercises.indexOfFirst { it.exercise.id == currentExId }
        if (exIndex == -1) return null

        val currentEx = exercises[exIndex]
        val currentSetIndex = currentEx.sets.indexOfFirst { it.id == currentSetId }

        // Case A: Næste sæt i samme øvelse (inkl. optimistiske backoffs)
        if (currentSetIndex != -1) {
            for (i in currentSetIndex + 1 until currentEx.sets.size) {
                if (!currentEx.sets[i].isCompleted) {
                    return FocusTarget(currentExId, currentEx.sets[i].setNumber)
                }
            }
        }

        // Case B: Første sæt i en efterfølgende øvelse
        for (i in exIndex + 1 until exercises.size) {
            val nextEx = exercises[i]
            val firstIncomplete = nextEx.sets.firstOrNull { !it.isCompleted }
            if (firstIncomplete != null) {
                return FocusTarget(nextEx.exercise.id, firstIncomplete.setNumber)
            }
        }

        return null
    }

    fun onNumpadKeyPress(key: String) {
        val current = _activeInput.value ?: return
        if (key == "." && current.currentValue.contains(".")) return
        val newValue = if (current.isFirstKeystroke) key
        else current.currentValue + key
        _activeInput.value = current.copy(
            currentValue = newValue,
            isFirstKeystroke = false
        )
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
                // Læs fresh state efter commit
                val freshEx = _state.value.pageCache[date]
                    ?.exercises?.find { it.exercise.id == current.exerciseId } ?: return
                val freshSetIndex = freshEx.sets.indexOfFirst { it.id == current.setId }

                val nextSet = freshEx.sets.drop(freshSetIndex + 1).firstOrNull { !it.isCompleted }
                    ?: freshEx.sets.firstOrNull { !it.isCompleted && it.id != current.setId }

                if (nextSet != null) {
                    ActiveInputTarget(current.exerciseId, nextSet.id, AdjustType.WEIGHT, "")
                } else {
                    val nextEx = exercises.getOrNull(exIndex + 1) ?: return
                    nextEx.sets.firstOrNull { !it.isCompleted }?.let {
                        ActiveInputTarget(nextEx.exercise.id, it.id, AdjustType.WEIGHT, "")
                    }
                }
            }
        }

        _activeInput.value = nextTarget
    }

    fun clearActiveInput() {
        _activeInput.value = null
    }

    private suspend fun calculateWeeklyMuscleVolume(
        targets: Map<MuscleGroup, Int>
    ): List<MuscleVolume> {
        val referenceDate = _state.value.currentPageDate
        val weekStart = referenceDate.with(DayOfWeek.MONDAY)
        val weekDates = (0..6).map { weekStart.plusDays(it.toLong()) }

        // Atomisk snapshot – én read, konsistent for hele beregningen
        val stateSnapshot = _state.value
        val pageCache = stateSnapshot.pageCache
        val historicalCache = stateSnapshot.historicalCache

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

        // isAutoAdjusted: kun true når blockens volumeMultiplier faktisk afviger fra baseline (1.0)
        val isAuto = stateSnapshot.activeProgramPeriodization
            ?.blockType
            ?.volumeMultiplier
            ?.let { it != 1.0f }
            ?: false

        return volumeMap.map { (muscle, hardSetsDone) ->
            MuscleVolume(
                muscleGroup = muscle,
                hardSetsDone = hardSetsDone,
                weeklyTarget = targets[muscle] ?: getDefaultTarget(muscle),
                isAutoAdjusted = isAuto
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



    /**
     * Historiske datoer: One-shot load med LRU cache
     */
    private fun loadHistoricalDate(date: LocalDate) {
        val cached = _state.value.historicalCache[date]
        if (cached != null && !cached.isLoading) return

        viewModelScope.launch {
            // Loading state (Main)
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
                val newState = withContext(Dispatchers.IO) {
                    val workout = loggingRepository.getWorkoutByDate(date)
                        ?: return@withContext HistoricalWorkoutState(
                            date = date,
                            isLoading = false,
                            hasWorkout = false
                        )

                    val exercisesWithSets = loggingRepository.getExercisesWithSetsSync(workout.id)

                    val totalVolume = exercisesWithSets.sumOf { item ->
                        item.sets.filter { it.isCompleted }.sumOf { it.weight * it.reps }
                    }

                    val displayList = exercisesWithSets.map { relation ->
                        val ex = relation.exercise

                        // Thread-safe cache read + conditional fetch
                        val template = _templateCache.value[ex.exerciseId]
                            ?: trainingProgramRepository.getExercise(ex.exerciseId)
                                ?.also { fetched ->
                                    _templateCache.update { it + (ex.exerciseId to fetched) }
                                }

                        ExerciseWithSets(
                            exercise = ex,
                            template = template,
                            sets = relation.sets.sortedBy { it.setNumber },
                        )
                    }

                    HistoricalWorkoutState(
                        date = date,
                        isLoading = false,
                        workout = workout,
                        exercises = displayList,
                        totalVolume = totalVolume,
                        hasWorkout = true
                    )
                }

                // Success commit (Main)
                _state.update { current ->
                    current.copy(
                        historicalCache = addToCacheLimited(
                            current.historicalCache,
                            date,
                            newState
                        )
                    )
                }

            } catch (e: Exception) {
                Log.e(TAG, "Error loading historical date $date", e)
                _state.update { current ->
                    current.copy(
                        historicalCache = addToCacheLimited(
                            current.historicalCache,
                            date,
                            HistoricalWorkoutState(date, isLoading = false, error = e.message)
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
            try {
                val current = _state.value.activeProgramPeriodization ?: return@launch
                val program = programRepository.getProgramById(current.programId) ?: return@launch
                val updated = program.copy(currentWeek = program.currentWeek + 1)
                programRepository.updateProgram(updated)

                _state.update {
                    it.copy(
                        isSessionFinished = false,
                        sessionSummary = null,
                        showSurvey = false
                    )
                }
                val today = LocalDate.now()
                val sessionDate = _state.value.pageCache[today]?.date ?: today
                if (sessionDate == today) {
                    requestScrollToToday()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Week advance failed", e)
            }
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

// ============================================================
// Erstat hele loadPageForDate i WorkoutSessionViewModel.kt
// ============================================================

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun loadPageForDate(
        date: LocalDate,
        visibleDates: Set<LocalDate> = emptySet()
    ) {
        pageJobs[date]?.cancel()
        pageJobs[date] = viewModelScope.launch {

            // ── STALE-WHILE-REVALIDATE: loading state sættes kun hvis nødvendigt ──
            val existingPage = _state.value.pageCache[date]
            if (existingPage == null || existingPage.isLoading) {
                var loadingEvicted = emptyList<LocalDate>()
                _state.update { s ->
                    val (newCache, evicted) = addPageToCacheLimited(
                        currentCache  = s.pageCache,
                        date          = date,
                        pageState     = WorkoutPageState.loading(date),
                        visibleDates  = visibleDates,
                        today         = LocalDate.now()
                    )
                    loadingEvicted = evicted
                    s.copy(pageCache = newCache)
                }
                // Side effects UDENFOR CAS-lambda
                loadingEvicted.forEach { pageJobs[it]?.cancel(); pageJobs.remove(it) }
            }

            // Capture UI-state før IO – undgår stale reads inde i withContext
            val currentBlock = _state.value.activeProgramPeriodization?.blockType

            try {
                // ── AL fetch + transform på IO/Default — Main er fri ──────────────
                val pageState = withContext(Dispatchers.IO) {

                    // 1. Workout
                    val workout = loggingRepository.getWorkoutByDate(date)
                        ?: return@withContext WorkoutPageState.empty(date)

                    val exercises = loggingRepository.getExercisesForWorkout(workout.id)
                    val allSets   = loggingRepository.getSetsForMultipleExercises(exercises.map { it.id })

                    // 2. Template cache (parallel fetch af manglende)
                    val templateIds     = exercises.map { it.exerciseId }.distinct()
                    val missingTplIds   = templateIds.filter { it !in _templateCache.value }
                    if (missingTplIds.isNotEmpty()) {
                        val fetched = coroutineScope {
                            missingTplIds.map { id ->
                                async { id to trainingProgramRepository.getExercise(id) }
                            }.awaitAll()
                        }.toMap()
                        _templateCache.update { it + fetched }
                    }

                    // 3. History cache
                    val missingHistIds = templateIds.filter { it !in _historyCache.value }
                    if (missingHistIds.isNotEmpty()) {
                        _historyCache.update { it + loggingRepository.getExercisesHistory(missingHistIds) }
                    }

                    // 4. PR cache
                    val missingPrIds = templateIds.filter { it !in _prCache.value }
                    if (missingPrIds.isNotEmpty()) {
                        _prCache.update { it + loggingRepository.getPersonalRecordsForExercises(missingPrIds) }
                    }

                    // Lokale snapshots — undgår gentagne StateFlow-reads i loop
                    val tplSnapshot  = _templateCache.value
                    val histSnapshot = _historyCache.value
                    val prSnapshot   = _prCache.value
                    val setsMap      = allSets.groupBy { it.plannedExerciseId }

                    // 5. Byg displayList
                    val displayList = exercises.map { ex ->
                        val sets            = (setsMap[ex.id] ?: emptyList()).sortedBy { it.setNumber }
                        val history         = histSnapshot[ex.exerciseId] ?: emptyList()
                        val historicalBest  = prSnapshot[ex.exerciseId] ?: 0.0
                        val currentBest     = sets.filter { it.isCompleted }.maxOfOrNull { it.estimated1RM } ?: 0.0

                        // JSON parse-cache: computeIfAbsent er atomisk (ikke getOrPut)
                        val parsedStrategy = ex.progressionStrategyJson?.takeIf { it.isNotBlank() }?.let { json ->
                            _strategyParseCache.getOrPut(json) {
                                runCatching { jsonParser.decodeFromString<ProgressionStrategy>(json) }
                                    .getOrElse { runCatching { jsonParser.decodeFromString<ProgressionStrategy.RpeAuto>(json) as ProgressionStrategy }.getOrNull() }
                            }
                        } ?: run {
                            if (ex.backoffPercentage != null && ex.backoffPercentage > 0f) {
                                ProgressionStrategy.RpeAuto(
                                    targetReps = ex.targetReps,
                                    targetRpe = ex.targetRpe ?: 8f,
                                    backoffPercentage = ex.backoffPercentage,
                                    backoffSetCount = ex.backoffSetCount ?: 2,
                                    smallestIncrementKg = tplSnapshot[ex.exerciseId]?.preferredIncrementKg?.toFloat() ?: 2.5f                                )
                            } else null
                        }
                        val activeStrategy = parsedStrategy?.let { adjustStrategyForBlock(it, currentBlock) }
                        val targetDisplay  = buildTargetDisplay(
                            nextWeight = ex.nextSessionTargetWeight,
                            nextReps   = ex.nextSessionTargetReps,
                            nextRpe    = ex.nextSessionTargetRpe,
                            strategy   = activeStrategy,
                            blockType  = currentBlock
                        )

                        val template = tplSnapshot[ex.exerciseId] ?: Exercise(
                            id             = ex.exerciseId,
                            name           = "Unknown Exercise",
                            primaryMuscles = emptyList(),
                            brand          = null,
                            equipment      = null
                        )

                        ExerciseWithSets(
                            exercise          = ex,
                            template          = template,
                            sets              = sets,
                            history           = history,
                            suggestedWeight   = calculateLoadSuggestion(ex, history),
                            isPrInSession     = currentBest > historicalBest && historicalBest > 0.0,
                            historicalBest1RM = historicalBest,
                            fatigueStatus     = AnalyticsCalculator.checkFatigue(currentBest, historicalBest),
                            progressionStrategy = parsedStrategy,
                            targetDisplay     = targetDisplay
                        )
                    }

                    // 6. Preview-backoffs (logik uændret, kører nu off-main)
                    val displayListWithBackoffs = displayList.map { exWithSets ->
                        val strategy = exWithSets.progressionStrategy as? ProgressionStrategy.RpeAuto
                            ?: return@map exWithSets
                        if (exWithSets.sets.any { it.isAutoGenerated }) return@map exWithSets
                        val set1 = exWithSets.sets.firstOrNull { it.setNumber == 1 }
                            ?: return@map exWithSets

                        val volumeMultiplier = currentBlock?.volumeMultiplier?.toDouble() ?: 1.0


                        val metrics = ProgressionEngine.calculatePreviewBackoffs(
                            topWeight = set1.weight,
                            topRpe    = set1.rpe ?: strategy.targetRpe,
                            strategy  = strategy,
                            volumeMultiplier = volumeMultiplier
                        )
                        if (metrics.isEmpty()) return@map exWithSets
                        exWithSets.copy(
                            sets = exWithSets.sets + buildPreviewSetInputs(metrics, exWithSets.exercise.id)
                        )
                    }

                    // 7. Byg endelig PageState
                    WorkoutPageState(
                        date        = date,
                        isLoading   = false,
                        workout     = workout,
                        exercises   = displayListWithBackoffs,
                        totalVolume = displayListWithBackoffs.sumOf { item ->
                            item.sets.filter { it.isCompleted }.sumOf { it.volume }
                        },
                        hasWorkout  = true,
                        loadedAt    = System.currentTimeMillis()
                    )
                } // ── withContext(IO) slut ──────────────────────────────────────

                // ── Success commit (Main) ─────────────────────────────────────────
                var successEvicted = emptyList<LocalDate>()
                _state.update { s ->
                    val (newCache, evicted) = addPageToCacheLimited(
                        currentCache = s.pageCache,
                        date         = date,
                        pageState    = pageState,
                        visibleDates = visibleDates,
                        today        = LocalDate.now()
                    )
                    successEvicted = evicted
                    s.copy(pageCache = newCache)
                }
                successEvicted.forEach { pageJobs[it]?.cancel(); pageJobs.remove(it) }

                _muscleVolumeTrigger.emit(Unit)

            } catch (e: Exception) {
                Log.e(TAG, "Error loading page for $date", e)

                // ── Error commit (Main) ───────────────────────────────────────────
                var errorEvicted = emptyList<LocalDate>()
                _state.update { s ->
                    val (newCache, evicted) = addPageToCacheLimited(
                        currentCache = s.pageCache,
                        date         = date,
                        pageState    = WorkoutPageState.empty(date),
                        visibleDates = visibleDates,
                        today        = LocalDate.now()
                    )
                    errorEvicted = evicted
                    s.copy(pageCache = newCache)
                }
                errorEvicted.forEach { pageJobs[it]?.cancel(); pageJobs.remove(it) }
            }
        }
    }
    private fun getVolumeMultiplier(): Double {
        val currentBlock = _state.value.activeProgramPeriodization?.blockType
        return currentBlock?.volumeMultiplier?.toDouble() ?: 1.0
    }
    /**
     * Tilføjer én eller flere øvelser til eksisterende workout på given dato.
     * Opretter workout hvis ingen eksisterer endnu.
     */
    fun addExercisesToWorkout(exerciseIds: List<Long>, date: LocalDate) {
        viewModelScope.launch {
            try {
                val workoutId = loggingRepository.createBlankSession(date)
                val existingCount = loggingRepository.getExercisesForWorkout(workoutId).size

                exerciseIds.forEachIndexed { index, exerciseId ->
                    val template = _templateCache.value[exerciseId]
                        ?: withContext(Dispatchers.IO) { trainingProgramRepository.getExercise(exerciseId) }
                            ?.also { _templateCache.update { cache -> cache + (exerciseId to it) } }

                    val strategyJson = template?.let {
                        val strategy = ProgressionStrategy.RpeAuto(
                            targetReps = 8,
                            targetRpe = 8.0f,
                            backoffPercentage = 0.85f,
                            backoffSetCount = 2,
                            smallestIncrementKg = it.preferredIncrementKg
                        )
                        jsonParser.encodeToString(ProgressionStrategy.serializer(), strategy)
                    }

                    val exercise = PlannedExercise(
                        workoutId = workoutId,
                        exerciseId = exerciseId,
                        order = existingCount + index,
                        targetSets = 3,
                        targetReps = 8,
                        targetRpe = 8.0f,
                        targetWeight = null,
                        notes = "",
                        progressionStrategyJson = strategyJson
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
                invalidateCache(date)
                _muscleVolumeTrigger.emit(Unit)

            } catch (e: Exception) {
                Log.e(TAG, "addExercisesToWorkout failed", e)
                _state.update { it.copy(errorMessage = "Failed to add exercises: ${e.localizedMessage}") }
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
            val tempId = nextTempId()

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

    // I ViewModel – mapper DTO til SetInput
    private fun buildPreviewSetInputs(
        metrics: List<ProgressionEngine.BackoffMetrics>,
        plannedExerciseId: Long
    ): List<SetInput> = metrics.map { m ->
        SetInput(
            id = nextTempId(),
            plannedExerciseId = plannedExerciseId,
            setNumber = 0,
            weight = m.weight,
            reps = m.reps,
            rpe = m.rpe,
            isAutoGenerated = true,
            isCompleted = false,
            volume = 0.0,
            estimated1RM = 0.0
        )
    }

    /**
     * Applies an optimistic update to a single set in today's pageCache.
     * Recalculates exercise-level metadata (isPrInSession, fatigueStatus)
     * and updates totalVolume + muscleVolumes.
     */
    private var backoffRecalcJob: Job? = null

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
                val currentBest = newSets.filter { it.isCompleted }.maxOfOrNull { it.estimated1RM } ?: 0.0
                // FIX: _prCache.value i stedet for gammel var prCache
                val historicalBest = _prCache.value[exerciseWithSets.exercise.exerciseId] ?: 0.0
                exerciseWithSets.copy(
                    sets = newSets,
                    isPrInSession = currentBest > historicalBest && historicalBest > 0.0,
                    fatigueStatus = AnalyticsCalculator.checkFatigue(currentBest, historicalBest)
                )
            }
            val newTotalVolume = newExercises.sumOf { item ->
                item.sets.filter { it.isCompleted }.sumOf { it.volume }
            }
            current.copy(
                pageCache = current.pageCache + (date to page.copy(
                    exercises = newExercises,
                    totalVolume = newTotalVolume
                ))
            )
        }

        // Reaktiv backoff-genberegning (uændret logik)
        val page = _state.value.pageCache[date] ?: return
        val exWithSets = page.exercises.find { ex -> ex.sets.any { it.id == setId } } ?: return
        val set1 = exWithSets.sets.find { it.id == setId && it.setNumber == 1 } ?: return
        val strategy = exWithSets.progressionStrategy as? ProgressionStrategy.RpeAuto ?: return
        if (strategy.backoffSetCount <= 0) return

        val autoSets = exWithSets.sets.filter { it.isAutoGenerated }
        if (autoSets.any { it.isCompleted }) return

        backoffRecalcJob?.cancel()
        backoffRecalcJob = viewModelScope.launch {
            val currentState = _state.value
            val blockType = currentState.activeProgramPeriodization?.blockType
            val volumeMultiplier = blockType?.volumeMultiplier?.toDouble() ?: 1.0

            val metrics = ProgressionEngine.calculatePreviewBackoffs(
                topWeight = set1.weight,
                topRpe = set1.rpe ?: strategy.targetRpe,
                strategy = strategy,
                volumeMultiplier = volumeMultiplier
            )
            val newBackoffs = buildPreviewSetInputs(metrics, exWithSets.exercise.id)

            _state.update { current ->
                val p = current.pageCache[date] ?: return@update current
                val updatedExercises = p.exercises.map { ex ->
                    if (ex.exercise.id != exWithSets.exercise.id) return@map ex
                    val preservedSets = ex.sets.filter { !it.isAutoGenerated || it.isCompleted }
                    ex.copy(sets = preservedSets + newBackoffs)
                }
                current.copy(pageCache = current.pageCache + (date to p.copy(exercises = updatedExercises)))
            }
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
            // 1. Optimistisk UI-opdatering: Fjern sættet fra pageCache
            _state.update { currentState ->
                val page = currentState.pageCache[date] ?: return@update currentState
                val updatedExercises = page.exercises.map { exerciseWithSets ->
                    val updatedSets = exerciseWithSets.sets.filter { it.id != setId }
                    exerciseWithSets.copy(sets = updatedSets)
                }
                val newTotalVolume = updatedExercises.sumOf { item ->
                    item.sets.filter { it.isCompleted }.sumOf { it.volume }
                }
                val updatedPage = page.copy(
                    exercises = updatedExercises,
                    totalVolume = newTotalVolume
                )
                currentState.copy(
                    pageCache = currentState.pageCache + (date to updatedPage)
                )
            }

            // 2. Kald DB i baggrunden – fejl håndteres ved rollback
            try {
                loggingRepository.deleteSet(setId)
                _muscleVolumeTrigger.emit(Unit)
            } catch (e: Exception) {
                Log.e(TAG, "Error deleting set from DB, rolling back", e)
                // Rollback: genindlæs siden fra DB
                invalidateCache(date)
            }
        }
    }


    fun reorderExercises(exercises: List<ExerciseWithSets>, date: LocalDate) {
        viewModelScope.launch {
            try {
                val updates = exercises.mapIndexed { index, item ->
                    ExerciseOrderUpdate(id = item.exercise.id, newOrder = index)
                }
                loggingRepository.updateExerciseOrders(updates)
                // Ingen invalidateCache – UI er allerede korrekt optimistisk
            } catch (e: Exception) {
                Log.e(TAG, "Error reordering exercises", e)
                invalidateCache(date) // kun ved fejl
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

    internal fun computeToggleMutation(
        page: WorkoutPageState,
        setId: Long,
        isCompleted: Boolean,
        activeFocusTarget: FocusTarget?,
        volumeMultiplier: Double,
        findNextTarget: (WorkoutPageState, Long, Long) -> FocusTarget?,
        idGenerator: () -> Long
    ): ToggleMutation {
        val exIndex = page.exercises.indexOfFirst { ex -> ex.sets.any { it.id == setId } }
        if (exIndex == -1) return ToggleMutation(
            exercises = page.exercises,
            totalVolume = page.totalVolume,
            focusTarget = activeFocusTarget,
            isFirstComplete = false,
            backoffsToPersist = emptyList(),
            backoffsToRemove = emptyList(),
            didUndoSet1 = false,
            shouldTriggerSurvey = false
        )

        val exercise = page.exercises[exIndex]
        val set = exercise.sets.first { it.id == setId }
        val isTopSet = set.setNumber == 1
        val isFirstComplete = isCompleted && page.exercises
            .flatMap { it.sets }
            .none { it.isCompleted }

        val backoffsToPersist = mutableListOf<SetInput>()
        val backoffsToRemove = mutableListOf<Long>()
        var didUndoSet1 = false
        val newExercises = page.exercises.mapIndexed { i, ex -> ex }.toMutableList()

        fun refreshMeta(ex: ExerciseWithSets): ExerciseWithSets {
            val sessionBest = ex.sets.filter { it.isCompleted }.maxOfOrNull { it.estimated1RM } ?: 0.0
            return ex.copy(
                isPrInSession = sessionBest > ex.historicalBest1RM && ex.historicalBest1RM > 0.0,
                fatigueStatus = AnalyticsCalculator.checkFatigue(sessionBest, ex.historicalBest1RM)
            )
        }

        if (isCompleted) {
            if (isTopSet) {
                val strategy = exercise.progressionStrategy as? ProgressionStrategy.RpeAuto
                if (strategy != null && strategy.backoffSetCount > 0) {
                    val oldAuto = exercise.sets.filter { it.isAutoGenerated && !it.isCompleted }
                    backoffsToRemove.addAll(oldAuto.map { it.id })

                    val metrics = ProgressionEngine.calculatePreviewBackoffs(
                        topWeight = set.weight,
                        topRpe = set.rpe ?: strategy.targetRpe,
                        strategy = strategy,
                        volumeMultiplier = volumeMultiplier
                    )
                    backoffsToPersist.addAll(metrics.mapIndexed { index, m ->
                        SetInput(
                            id = idGenerator(),
                            plannedExerciseId = exercise.exercise.id,
                            setNumber = 2 + index,
                            weight = m.weight,
                            reps = m.reps,
                            rpe = m.rpe,
                            isAutoGenerated = true,
                            isCompleted = false,
                            volume = 0.0,
                            estimated1RM = 0.0
                        )
                    })
                }
            }

            val toggledSets = exercise.sets.map { s ->
                if (s.id == setId) s.copy(isCompleted = true) else s
            }
            val finalSets = if (isTopSet) {
                toggledSets.filter { !it.isAutoGenerated || it.isCompleted } + backoffsToPersist
            } else {
                toggledSets
            }

            newExercises[exIndex] = refreshMeta(exercise.copy(sets = finalSets))

            val updatedPage = page.copy(exercises = newExercises)
            val focusTarget = findNextTarget(updatedPage, exercise.exercise.id, setId)
            val newVolume = newExercises.sumOf { ex -> ex.sets.filter { it.isCompleted }.sumOf { it.volume } }

            // Survey-guard: aldrig true på tom liste
            val allDone = newExercises
                .flatMap { it.sets }
                .filter { !it.isAutoGenerated }
                .takeIf { it.isNotEmpty() }
                ?.all { it.isCompleted } == true

            return ToggleMutation(
                exercises = newExercises,
                totalVolume = newVolume,
                focusTarget = focusTarget,
                isFirstComplete = isFirstComplete,
                backoffsToPersist = backoffsToPersist,
                backoffsToRemove = backoffsToRemove,
                didUndoSet1 = false,
                shouldTriggerSurvey = allDone
            )
        } else {
            if (isTopSet) {
                val oldAuto = exercise.sets.filter { it.isAutoGenerated && !it.isCompleted }
                backoffsToRemove.addAll(oldAuto.map { it.id })
                val cleanedSets = exercise.sets
                    .filter { !it.isAutoGenerated || it.isCompleted }
                    .map { s -> if (s.id == setId) s.copy(isCompleted = false) else s }
                newExercises[exIndex] = refreshMeta(exercise.copy(sets = cleanedSets))
                didUndoSet1 = true
            } else {
                val updatedSets = exercise.sets.map { s ->
                    if (s.id == setId) s.copy(isCompleted = false) else s
                }
                newExercises[exIndex] = refreshMeta(exercise.copy(sets = updatedSets))
            }

            val newVolume = newExercises.sumOf { ex -> ex.sets.filter { it.isCompleted }.sumOf { it.volume } }

            return ToggleMutation(
                exercises = newExercises,
                totalVolume = newVolume,
                focusTarget = null,
                isFirstComplete = false,
                backoffsToPersist = emptyList(),
                backoffsToRemove = backoffsToRemove,
                didUndoSet1 = didUndoSet1,
                shouldTriggerSurvey = false
            )
        }
    }
    private val toggleMutex = Mutex()


    fun toggleSetCompleted(setId: Long, isCompleted: Boolean, date: LocalDate) {

        viewModelScope.launch {
            toggleMutex.withLock {
                try {
                    val currentState = _state.value
                    val page = currentState.pageCache[date] ?: return@withLock

                    // 1. Beregn mutation — ren funktion
                    val mutation = computeToggleMutation(
                        page = page,
                        setId = setId,
                        isCompleted = isCompleted,
                        activeFocusTarget = currentState.activeFocusTarget,
                        volumeMultiplier = getVolumeMultiplier(),
                        findNextTarget = ::findNextTarget,
                        idGenerator = ::nextTempId
                    )
                    // 2. Atomisk state-opdatering
                    _state.update { state ->
                        val newSessionStartTime = if (mutation.isFirstComplete && state.sessionStartTime == 0L)
                            System.currentTimeMillis()
                        else
                            state.sessionStartTime

                        state.copy(
                            pageCache = state.pageCache + (date to page.copy(
                                exercises = mutation.exercises,
                                totalVolume = mutation.totalVolume
                            )),
                            activeFocusTarget = mutation.focusTarget,
                            sessionStartTime = newSessionStartTime,
                            showSurvey = mutation.shouldTriggerSurvey
                        )
                    }

                    // 3. Side-effects efter state-update
                    if (isCompleted) {
                        startRestTimer(_state.value.restTimerDuration)
                    } else if (mutation.didUndoSet1) {
                        val anyRemaining = mutation.exercises
                            .flatMap { it.sets }
                            .any { it.isCompleted }
                        if (!anyRemaining) {
                            timerManager.stopTimer()
                            context.startService(
                                Intent(context, WorkoutTimerService::class.java).apply {
                                    action = "ACTION_SKIP"
                                }
                            )
                        }
                    }

                    _muscleVolumeTrigger.emit(Unit)

                    // 4. DB-sync i baggrunden
                    launch(Dispatchers.IO) {
                        try {
                            loggingRepository.updateSetCompleted(setId, isCompleted)

                            // Slet kun persisterede IDs — aldrig negative temp-IDs
                            mutation.backoffsToRemove
                                .filter { it > 0 }
                                .forEach { loggingRepository.deleteSet(it) }

                            // Indsæt nye backoffs med zombie-guard
                            if (mutation.backoffsToPersist.isNotEmpty()) {
                                val exerciseId = mutation.backoffsToPersist.first().plannedExerciseId
                                val idMap = mutableMapOf<Long, Long>()

                                mutation.backoffsToPersist.forEach { tempSet ->
                                    val realId = loggingRepository.addSetToExerciseAndReturnId(
                                        exerciseId,
                                        tempSet.copy(id = 0L)
                                    )
                                    // Zombie-guard: tjek om temp-ID stadig eksisterer i cache
                                    val stillExists = _state.value.pageCache[date]
                                        ?.exercises
                                        ?.flatMap { it.sets }
                                        ?.any { it.id == tempSet.id } == true

                                    if (!stillExists) {
                                        // Brugeren undo'ede mens vi gemte — slet real ID med det samme
                                        loggingRepository.deleteSet(realId)
                                    } else {
                                        idMap[tempSet.id] = realId
                                    }
                                }

                                // Atomisk ID-merge — kun hvis vi har noget at merge
                                if (idMap.isNotEmpty()) {
                                    _state.update { current ->
                                        val p = current.pageCache[date] ?: return@update current
                                        val updatedExercises = p.exercises.map { ex ->
                                            if (ex.exercise.id == exerciseId) {
                                                ex.copy(sets = ex.sets.map { s ->
                                                    idMap[s.id]?.let { realId -> s.copy(id = realId) } ?: s
                                                })
                                            } else ex
                                        }
                                        current.copy(
                                            pageCache = current.pageCache + (date to p.copy(
                                                exercises = updatedExercises
                                            ))
                                        )
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "DB sync failed", e)
                            invalidateCache(date)
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "toggleSetCompleted failed", e)
                    invalidateCache(date)
                }
            }
        }
    }
    fun confirmSwapFromLibrary(
        plannedExerciseId: Long,
        newTemplateId: Long,
        date: LocalDate
    ) {
        viewModelScope.launch {
            val newTemplate = _templateCache.value[newTemplateId]
                ?: withContext(Dispatchers.IO) {
                    trainingProgramRepository.getExercise(newTemplateId)
                }

            if (newTemplate == null) {
                Log.e(TAG, "confirmSwapFromLibrary: template $newTemplateId not found")
                return@launch
            }

            // 1. Optimistisk cache-patch
            _state.update { s ->
                val page = s.pageCache[date] ?: return@update s
                val updatedExercises = page.exercises.map { ex ->
                    if (ex.exercise.id == plannedExerciseId) {
                        ex.copy(
                            template          = newTemplate,
                            exercise          = ex.exercise.copy(
                                exerciseId = newTemplateId,
                                progressionStrategyJson = null  // ryd gammel strategi
                            ),
                            sets              = ex.sets
                                .filter { !it.isAutoGenerated }
                                .map { it.copy(weight = 0.0, reps = 0, rpe = null, isCompleted = false) },
                            progressionStrategy = null,
                            targetDisplay     = null,
                            suggestedWeight   = null,
                            isPrInSession     = false,
                            historicalBest1RM = 0.0,
                            fatigueStatus     = AnalyticsCalculator.FatigueStatus.NEUTRAL
                        )
                    } else ex
                }
                s.copy(pageCache = s.pageCache + (date to page.copy(exercises = updatedExercises)))
            }

            // 2. DB-sync
            try {
                withContext(Dispatchers.IO) {
                    loggingRepository.swapExercise(plannedExerciseId, newTemplateId)
                    loggingRepository.clearProgressionStrategy(plannedExerciseId)
                }
                _templateCache.update { it + (newTemplateId to newTemplate) }
                _muscleVolumeTrigger.emit(Unit)
            } catch (e: Exception) {
                Log.e(TAG, "confirmSwapFromLibrary DB sync failed", e)
                invalidateCache(date)
                _state.update { it.copy(errorMessage = "Swap failed: ${e.localizedMessage}") }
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
        loadPageForDate(date)
        // loadHistoricalDate fjernet — kaldes kun ved eksplicit historik-navigation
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

    fun finishWorkout(date: LocalDate, sleep: Int?, stress: Int?, fatigueRating: Int?) {
        viewModelScope.launch {
            try {
                val page = _state.value.pageCache[date] ?: run {
                    Log.w(TAG, "finishWorkout: no page for $date"); return@launch
                }
                val workout = page.workout ?: return@launch
                val exercises = page.exercises
                // Captures før enhver suspension
                val sessionStartTime = _state.value.sessionStartTime
                val periodization = _state.value.activeProgramPeriodization

                loggingRepository.markWorkoutCompleteWithSurvey(workout.id, sleep, stress, fatigueRating)

                context.startService(Intent(context, WorkoutTimerService::class.java).apply {
                    action = "ACTION_SKIP"
                })

                _state.update { current ->
                    val p = current.pageCache[date] ?: return@update current
                    p.workout?.let { w ->
                        current.copy(pageCache = current.pageCache + (date to p.copy(
                            workout = w.copy(isCompleted = true)
                        )))
                    } ?: current
                }

                val summary = withContext(Dispatchers.Default) {
                    AnalyticsCalculator.calculateSessionSummary(exercises, sessionStartTime)
                }

                _state.update {
                    it.copy(showSurvey = false, isSessionFinished = true, sessionSummary = summary)
                }

                launch(Dispatchers.IO) {
                    val volumeMultiplier = periodization?.blockType?.volumeMultiplier?.toDouble() ?: 1.0
                    exercises.forEach { exWithSets ->
                        try {
                            val strategy = exWithSets.progressionStrategy as? ProgressionStrategy.RpeAuto
                                ?: return@forEach
                            val topSet = exWithSets.sets.find { it.setNumber == 1 && it.isCompleted }
                            val topSetData = topSet?.let {
                                TopSetData(it.weight, it.reps, it.rpe ?: strategy.targetRpe)
                            }
                            val nextTarget = ProgressionEngine.calculateNextSessionTarget(
                                strategy = strategy,
                                lastTopSet = topSetData,
                                failureStreak = exWithSets.exercise.consecutiveFailures ?: 0,
                                volumeMultiplier = volumeMultiplier
                            )
                            val newFailures = if (topSetData != null &&
                                topSetData.reps < strategy.targetReps &&
                                topSetData.rpe >= 9.5f
                            ) (exWithSets.exercise.consecutiveFailures ?: 0) + 1 else 0

                            loggingRepository.updateNextSessionTargets(
                                exerciseId = exWithSets.exercise.id,
                                weight = nextTarget.weight,
                                reps = nextTarget.reps,
                                rpe = nextTarget.rpe,
                                failures = newFailures
                            )
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to update targets for ${exWithSets.exercise.id}", e)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Finish workout failed", e)
                _state.update {
                    it.copy(showSurvey = false, errorMessage = "Failed to save workout: ${e.localizedMessage}")
                }
            }
        }
    }
    fun exportSessionData(date: LocalDate = _state.value.currentPageDate) {
        viewModelScope.launch {
            val pageState = _state.value.pageCache[date] ?: return@launch
            val workout = pageState.workout ?: return@launch
            val exercises = pageState.exercises

            val csv = StringBuilder("Date,Exercise,Set,Weight,Reps,RPE,Volume,e1RM\n")
            exercises.flatMap { it.sets }.forEach { s ->
                val name = exercises.find { it.exercise.id == s.plannedExerciseId }?.template?.name ?: "Unknown"
                csv.append("${workout.scheduledDate},$name,${s.setNumber},${s.weight},${s.reps},${s.rpe ?: ""},${s.volume},${s.estimated1RM}\n")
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
        val targetReps = if (planned.targetReps > 0) planned.targetReps else 8
        val targetRpe = planned.targetRpe ?: 8.0f
        val targetRir = (10f - targetRpe).roundToInt().coerceAtLeast(0)
        val effectiveReps = (targetReps + targetRir).coerceIn(1, 10)

        // Hent increment fra strategien (hvis RpeAuto), ellers fallback til 2.5
        val strategy = planned.progressionStrategyJson?.let {
            runCatching { jsonParser.decodeFromString<ProgressionStrategy>(it) }.getOrNull()
        }
        val increment = (strategy as? ProgressionStrategy.RpeAuto)?.smallestIncrementKg ?: 2.5f

        val suggested = OneRMCalculator.estimateLoad(lastE1RM, effectiveReps)
        return floor(suggested / increment) * increment   // ← dynamisk increment
    }


}
