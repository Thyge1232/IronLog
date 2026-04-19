package com.example.mymenuapp.ui.screens.training.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.StagnationStatus
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.columnSeries
import com.patrykandpatrick.vico.core.cartesian.data.lineSeries
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject

enum class ChartPeriod(val weeks: Int, val label: String) {
    LAST_4_WEEKS(4, "4 weeks"),
    LAST_3_MONTHS(12, "3 months"),
    LAST_YEAR(52, "1 year")
}

data class AnalyticsUiState(
    val isLoading: Boolean = true,
    val selectedExerciseId: Long? = null,
    val selectedPeriod: ChartPeriod = ChartPeriod.LAST_4_WEEKS,
    val availableExercises: List<ExerciseOption> = emptyList(),

    val volumeValues: List<Float> = emptyList(),
    val volumeXLabels: List<String> = emptyList(),
    val oneRMValues: List<Float> = emptyList(),
    val oneRMXLabels: List<String> = emptyList(),

    val hasVolumeData: Boolean = false,
    val hasOneRMData: Boolean = false,

    val workoutCount: Int = 0,
    val volumeChangePercent: Float = 0f,
    val oneRMChangeKg: Float = 0f,
    val stagnationStatus: StagnationStatus = StagnationStatus.NO_DATA,
    val motivationalText: String = "",

    val muscleHeatmap: List<MuscleHeatmapEntry> = emptyList(),

    val errorMessage: String? = null,
    val fatigueXLabels: List<String> = emptyList(),
    val hasFatigueData: Boolean = false,

    val baselineActive: Boolean = false   // 🆕
)

data class ExerciseOption(
    val id: Long,
    val name: String,
    val isBigThree: Boolean = false
)

data class AnalyticsKpiData(
    val volumeChangePercent: Float = 0f,
    val oneRMChangeKg: Float = 0f,
    val workoutCount: Int = 0,
    val fatiguePercent: Float = 0f
)

sealed class AnalyticsEvent {
    data class SelectExercise(val exerciseId: Long) : AnalyticsEvent()
    data class SelectPeriod(val period: ChartPeriod) : AnalyticsEvent()
    object Refresh : AnalyticsEvent()
    object ToggleBaseline : AnalyticsEvent()
}

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val analyticsRepository: AnalyticsRepository,
    private val exerciseRepository: ExerciseRepository,
    private val userPrefsRepository: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AnalyticsUiState())
    val uiState: StateFlow<AnalyticsUiState> = _uiState.asStateFlow()

    val volumeModelProducer = CartesianChartModelProducer()
    val oneRMModelProducer = CartesianChartModelProducer()
    val fatigueModelProducer = CartesianChartModelProducer()

    private val _selectedExercise = MutableStateFlow<Long?>(null)
    private val _selectedPeriod = MutableStateFlow(ChartPeriod.LAST_4_WEEKS)

    private val _kpiData = MutableStateFlow(AnalyticsKpiData())
    val kpiData: StateFlow<AnalyticsKpiData> = _kpiData.asStateFlow()

    private val _baselineActive = MutableStateFlow(false)

    init {
        loadAvailableExercises()
        setupChartDataFlows()
        setupInsightsFlow()
        setupMuscleHeatmapFlow()
        loadBaselinePreference()
    }

    private fun loadBaselinePreference() {
        viewModelScope.launch {
            userPrefsRepository.analyticsBaselineActive().collect { active ->
                _baselineActive.value = active
                _uiState.update { it.copy(baselineActive = active) }
            }
        }
    }

    private fun loadAvailableExercises() {
        viewModelScope.launch {
            try {
                val exercises = withContext(Dispatchers.IO) {
                    exerciseRepository.allExercises.first()
                }
                val bigThreeNames = setOf(
                    "Flat Barbell Bench Press",
                    "Barbell Back Squat",
                    "Deadlift"
                )
                val options = exercises.map { ex ->
                    ExerciseOption(
                        id = ex.id,
                        name = ex.name,
                        isBigThree = ex.name in bigThreeNames
                    )
                }.sortedWith(
                    compareByDescending<ExerciseOption> { it.isBigThree }
                        .thenBy { it.name }
                )
                val defaultId = options.find { it.isBigThree }?.id ?: options.firstOrNull()?.id
                _uiState.update {
                    it.copy(availableExercises = options, selectedExerciseId = defaultId)
                }
                _selectedExercise.value = defaultId
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(errorMessage = "Failed to load exercises: ${e.message}")
                }
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupChartDataFlows() {
        val volumeFlow = _selectedPeriod.flatMapLatest { period ->
            val isMonthly = period.weeks >= 52
            analyticsRepository.getVolumeChartData(
                weeks = period.weeks,
                isMonthly = isMonthly
            ).flowOn(Dispatchers.IO)
        }

        val fatigueFlow = combine(_selectedExercise, _selectedPeriod) { exId, period ->
            exId to period
        }.flatMapLatest { (exId, period) ->
            if (exId == null) flowOf(emptyList())
            else analyticsRepository.getFatigueTrend(exId, period.weeks).flowOn(Dispatchers.IO)
        }

        val oneRMFlow = combine(_selectedExercise, _selectedPeriod) { exId, period ->
            exId to period
        }.flatMapLatest { (exId, period) ->
            if (exId == null) flowOf(emptyList())
            else analyticsRepository.getSmoothed1RMProgression(
                exerciseId = exId,
                weeks = period.weeks,
                smoothingWindow = 3
            ).flowOn(Dispatchers.IO)
        }

        combine(volumeFlow, oneRMFlow, fatigueFlow) { volumeModel, oneRMData, fatigueData ->
            Triple(volumeModel, oneRMData, fatigueData)
        }.onEach { (volumeModel, oneRMData, fatigueData) ->
            if (volumeModel.volumeValues.isNotEmpty()) {
                volumeModelProducer.runTransaction {
                    columnSeries { series(volumeModel.volumeValues) }
                }
            }
            val oneRMRawValues = oneRMData.map { it.smoothed1RM.toFloat() }
            if (oneRMRawValues.isNotEmpty()) {
                oneRMModelProducer.runTransaction {
                    lineSeries { series(oneRMRawValues) }
                }
            }
            if (fatigueData.isNotEmpty()) {
                fatigueModelProducer.runTransaction {
                    lineSeries { series(fatigueData.map { it.fatiguePercent.toFloat() }) }
                }
            }
            _uiState.update { current ->
                current.copy(
                    volumeValues = volumeModel.volumeValues,
                    volumeXLabels = volumeModel.xAxisLabels,
                    hasVolumeData = volumeModel.volumeValues.isNotEmpty(),
                    oneRMValues = oneRMRawValues,
                    oneRMXLabels = oneRMData.map { it.date.toString() },
                    hasOneRMData = oneRMRawValues.isNotEmpty(),
                    fatigueXLabels = fatigueData.map { it.date.toString() },
                    hasFatigueData = fatigueData.isNotEmpty(),
                    isLoading = false
                )
            }
        }.launchIn(viewModelScope)
    }

    private fun setupInsightsFlow() {
        combine(_selectedPeriod, _selectedExercise, _baselineActive) { period, exId, baseline ->
            Triple(period, exId, baseline)
        }.onEach { (period, exId, baselineActive) ->
            loadInsights(period, exId, baselineActive)
        }.launchIn(viewModelScope)
    }
    private suspend fun loadInsights(period: ChartPeriod, exerciseId: Long?, baselineActive: Boolean) {
        _uiState.update { it.copy(isLoading = true) }
        try {
            withContext(Dispatchers.IO) {
                val comparison = if (baselineActive) {
                    val baselineDate = userPrefsRepository.getAnalyticsBaselineDate()
                    if (baselineDate != null) {
                        analyticsRepository.compareToBaseline(
                            baselineDate = baselineDate,
                            exerciseId = exerciseId
                        )
                    } else {
                        // Fallback hvis baseline dato mangler
                        analyticsRepository.comparePeriods(
                            currentWeeks = period.weeks,
                            previousWeeks = period.weeks
                        )
                    }
                } else {
                    analyticsRepository.comparePeriods(
                        currentWeeks = period.weeks,
                        previousWeeks = period.weeks
                    )
                }

                val stagnation = exerciseId?.let { id ->
                    analyticsRepository.detectStagnation(exerciseId = id)
                } ?: StagnationStatus.NO_DATA

                val motivationalText = generateMotivationalText(
                    stagnation = stagnation,
                    volumeChange = comparison.volumeChange,
                    isHighVolume = comparison.currentVolume > (comparison.previousVolume * 1.2)
                )

                val fatiguePercent = when (stagnation) {
                    StagnationStatus.REGRESSING -> -8.0f
                    StagnationStatus.SLOWING -> -4.5f
                    StagnationStatus.PLATEAU -> -1.5f
                    StagnationStatus.PROGRESSING -> 0.0f
                    else -> 0.0f
                }

                _kpiData.update {
                    AnalyticsKpiData(
                        volumeChangePercent = comparison.volumeChange,
                        oneRMChangeKg = comparison.oneRMChange,
                        workoutCount = comparison.currentWorkouts,
                        fatiguePercent = fatiguePercent
                    )
                }

                _uiState.update {
                    it.copy(
                        workoutCount = comparison.currentWorkouts,
                        volumeChangePercent = comparison.volumeChange,
                        oneRMChangeKg = comparison.oneRMChange,
                        stagnationStatus = stagnation,
                        motivationalText = motivationalText,
                        isLoading = false
                    )
                }
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    errorMessage = "Failed to calculate insights: ${e.message}",
                    isLoading = false
                )
            }
        }
    }

    private fun setupMuscleHeatmapFlow() {
        viewModelScope.launch {
            val weekStart = LocalDate.now().minusDays(LocalDate.now().dayOfWeek.value.toLong() - 1)
            analyticsRepository.getMuscleVolume(weekStart)
                .flowOn(Dispatchers.IO)
                .onEach { muscleStats ->
                    val entries = muscleStats.map { stat ->
                        MuscleHeatmapEntry(
                            muscleGroup = stat.muscleGroup,
                            hardSets = stat.hardSets,
                            weeklyTarget = when (stat.muscleGroup) {
                                MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.QUADS -> 12
                                MuscleGroup.HAMSTRINGS, MuscleGroup.SHOULDERS -> 10
                                else -> 8
                            }
                        )
                    }
                    _uiState.update { it.copy(muscleHeatmap = entries) }
                }
                .launchIn(viewModelScope)
        }
    }

    private fun generateMotivationalText(
        stagnation: StagnationStatus,
        volumeChange: Float,
        isHighVolume: Boolean
    ): String = when (stagnation) {
        StagnationStatus.PROGRESSING ->
            if (volumeChange > 10) "Strong progression! Consider maintaining volume."
            else "Good strength gains. Continue current block."
        StagnationStatus.PLATEAU ->
            if (isHighVolume) "Stagnation despite high volume. Consider deload."
            else "Stagnation detected. Consider volume increase or technique work."
        StagnationStatus.SLOWING ->
            "Progress slowing down. Monitor recovery (sleep/stress)."
        StagnationStatus.REGRESSING ->
            "Fatigue accumulation detected. Deload recommended."
        StagnationStatus.NO_DATA, StagnationStatus.INSUFFICIENT_DATA ->
            "Not enough data for trend analysis yet."
    }

    fun onEvent(event: AnalyticsEvent) {
        when (event) {
            is AnalyticsEvent.SelectExercise -> {
                _selectedExercise.value = event.exerciseId
                _uiState.update { it.copy(selectedExerciseId = event.exerciseId) }
            }
            is AnalyticsEvent.SelectPeriod -> {
                _selectedPeriod.value = event.period
                _uiState.update { it.copy(selectedPeriod = event.period, isLoading = true) }
            }
            is AnalyticsEvent.Refresh -> {
                viewModelScope.launch {
                    loadInsights(_selectedPeriod.value, _selectedExercise.value, _baselineActive.value)
                }
            }
            is AnalyticsEvent.ToggleBaseline -> {
                val newValue = !_baselineActive.value
                _baselineActive.value = newValue
                viewModelScope.launch {
                    userPrefsRepository.setAnalyticsBaselineActive(newValue)
                }
                _uiState.update { it.copy(baselineActive = newValue) }
            }
        }
    }

    fun toggleBaseline() {
        onEvent(AnalyticsEvent.ToggleBaseline)
    }
}