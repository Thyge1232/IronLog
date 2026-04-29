package com.example.mymenuapp.ui.screens.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.StagnationStatus
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.columnSeries
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject


enum class ChartPeriod(val weeks: Int, val label: String) {
    LAST_4_WEEKS(4, "4 weeks"),
    LAST_3_MONTHS(12, "3 months"),
    LAST_YEAR(52, "1 year")
}
// Hjælpeklasse for at samle data

data class MuscleHeatmapEntry(
    val muscleGroup: MuscleGroup,
    val hardSets: Int,
    val weeklyTarget: Int = 12
)

data class AnalyticsUiState(
    val oneRMFirstDayIndex: Float = 0f,
    val fatigueFirstDayIndex: Float = 0f,
    val isLoading: Boolean = false,
    val chartStartDate: java.time.LocalDate? = null,
    val volumeXItemPositions: List<Float> = emptyList(),
    val fatigueXItemPositions: List<Float> = emptyList(),
    val oneRMXItemPositions: List<Float> = emptyList(),
    val muscleHeatmapIsCurrentWeek: Boolean = true,
    val oneRMMin: Float = 0f,
    val oneRMMax: Float = 0f,
    val fatigueMin: Float = -20f,
    val fatigueMax: Float = 5f,
    val selectedExerciseId: Long? = null,
    val selectedPeriod: ChartPeriod = ChartPeriod.LAST_4_WEEKS,
    val availableExercises: List<ExerciseOption> = emptyList(),
    val oneRMTotalDays: Float = 0f,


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
    val sessionCount: Int = 0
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
private data class SelectionInfo(
    val period: ChartPeriod,
    val exerciseId: Long?,
    val startDate: LocalDate
)

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val analyticsRepository: AnalyticsRepository,
    private val exerciseRepository: ExerciseRepository,
    private val userPrefsRepository: UserPreferencesRepository
) : ViewModel() {

    companion object {
        private const val DEBUG_1RM = true
    }


    private val _uiState = MutableStateFlow(AnalyticsUiState())
    val uiState: StateFlow<AnalyticsUiState> = _uiState.asStateFlow()

    val volumeModelProducer = CartesianChartModelProducer()
    val oneRMModelProducer = CartesianChartModelProducer()
    val fatigueModelProducer = CartesianChartModelProducer()
    private val _loadingJobs = MutableStateFlow(0)

    private val _selectedExercise = MutableStateFlow<Long?>(null)
    private val _selectedPeriod = MutableStateFlow(ChartPeriod.LAST_4_WEEKS)
    private val _kpiData = MutableStateFlow(AnalyticsKpiData())
    val kpiData: StateFlow<AnalyticsKpiData> = _kpiData.asStateFlow()
    private val _allExercises = MutableStateFlow<List<ExerciseOption>>(emptyList())
    private val _isInitialLoading = MutableStateFlow(true)
    private val _isRefreshing = MutableStateFlow(false)
    private val _baselineActive = MutableStateFlow(false)
    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    private val _usedFrequencies: StateFlow<List<Pair<Long, Int>>> =
        _selectedPeriod
            .debounce(300L)
            .mapLatest { period ->
                val end = LocalDate.now()
                val start = end.minusWeeks(period.weeks.toLong())
                withContext(Dispatchers.IO) {
                    analyticsRepository.getExercisesUsedInPeriod(start, end)
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        // Opsætning af reaktive pipelines (disse lytter automatisk fremover)
        setupExerciseFilterFlow()
        setupInsightsFlow()
        setupMuscleHeatmapFlow()
        setupVolumeChartFlow()
        // Engangs-hentning
        viewModelScope.launch {
            loadBaselinePreference()
            loadAvailableExercises()
        }
    }

    private fun loadAvailableExercises() {
        viewModelScope.launch {
            try {
                val exercises = withContext(Dispatchers.IO) {
                    exerciseRepository.allExercises.first()
                }
                _allExercises.value = exercises
                    .map { ExerciseOption(id = it.id, name = it.name) }
                    .sortedBy { it.name }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Failed to load exercises: ${e.message}") }
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupVolumeChartFlow() {
        val selectionFlow = combine(_selectedPeriod, _selectedExercise) { period, exId ->
            val baseDate = LocalDate.now().minusWeeks(period.weeks.toLong())
            val adjustedStart = if (period.weeks >= 52) {
                baseDate.withDayOfMonth(1)
            } else {
                baseDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            }
            SelectionInfo(period, exId, adjustedStart)
        }.debounce(150).distinctUntilChanged()

        selectionFlow.flatMapLatest { sel ->
            analyticsRepository.getVolumeChartData(sel.startDate, sel.period.weeks, sel.exerciseId)
                .map { chunks ->
                    val dataMap = chunks.associate { it.periodStartDate to it.totalVolume.toFloat() }
                    val xs = mutableListOf<Float>()
                    val ys = mutableListOf<Float>()
                    val isMonthly = sel.period.weeks >= 52

                    if (isMonthly) {
                        var current = sel.startDate
                        val end = LocalDate.now().withDayOfMonth(1)
                        var idx = 0
                        while (!current.isAfter(end)) {
                            xs.add(idx.toFloat())
                            ys.add(dataMap[current] ?: 0f)
                            current = current.plusMonths(1)
                            idx++
                        }
                    } else {
                        for (i in 0 until sel.period.weeks) {
                            val monday = sel.startDate.plusWeeks(i.toLong())
                            xs.add((i * 7).toFloat())
                            ys.add(dataMap[monday] ?: 0f)
                        }
                    }
                    VolumePlotData(
                        xs = xs, ys = ys,
                        hasData = ys.any { it > 0f },
                        weeks = sel.period.weeks,
                        startDate = sel.startDate
                    )
                }.flowOn(Dispatchers.Default)
        }.onEach { plot ->
            volumeModelProducer.runTransaction {
                columnSeries { series(x = plot.xs, y = plot.ys) }
            }
            _uiState.update { it.copy(hasVolumeData = plot.hasData, chartStartDate = plot.startDate) }
        }.launchIn(viewModelScope)
    }

    private fun setupExerciseFilterFlow() {
        combine(_allExercises, _usedFrequencies) { all, frequencies ->
            val freqMap = frequencies.toMap()
            all.filter { it.id in freqMap }
                .map { it.copy(sessionCount = freqMap[it.id] ?: 0) }
                .sortedByDescending { it.sessionCount }
        }.onEach { filtered ->
            val current = _selectedExercise.value
            val newSelection = if (current == null) {
                filtered.firstOrNull()?.id
            } else {
                current.takeIf { filtered.any { it.id == current } }
            }
            if (newSelection != _selectedExercise.value) {
                _selectedExercise.value = newSelection
            }
            _uiState.update {
                it.copy(
                    availableExercises = filtered,
                    selectedExerciseId = newSelection,
                    isLoading = false
                )
            }
        }.launchIn(viewModelScope)
    }


    private fun beginLoading() {
        _loadingJobs.update { it + 1 }
        _uiState.update { it.copy(isLoading = true) }
    }

    private fun endLoading() {
        _loadingJobs.update { (it - 1).coerceAtLeast(0) }
        if (_loadingJobs.value == 0) {
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    // ─── Heatmap: kun indeværende uge, reaktiv ───
    private fun setupMuscleHeatmapFlow() {
        val today = LocalDate.now()
        val thisWeekStart = today.minusDays(today.dayOfWeek.value.toLong() - 1)

        analyticsRepository.getMuscleVolume(thisWeekStart)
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
                _uiState.update {
                    it.copy(muscleHeatmap = entries, muscleHeatmapIsCurrentWeek = true)
                }
            }
            .launchIn(viewModelScope)
    }

    private fun loadBaselinePreference() {
        viewModelScope.launch {
            userPrefsRepository.analyticsBaselineActive().collect { active ->
                _baselineActive.value = active
                _uiState.update { it.copy(baselineActive = active) }
            }
        }
    }



    private data class VolumePlotData(
        val xs: List<Float>,
        val ys: List<Float>,
        val hasData: Boolean,
        val weeks: Int,
        val startDate: LocalDate
    )



    private fun setupInsightsFlow() {
        combine(_selectedPeriod, _selectedExercise, _baselineActive) { period, exId, baseline ->
            Triple(period, exId, baseline)
        }.onEach { (period, exId, baselineActive) ->
            loadInsights(period, exId, baselineActive)
        }.launchIn(viewModelScope)
    }

    private suspend fun loadInsights(
        period: ChartPeriod,
        exerciseId: Long?,
        baselineActive: Boolean
    ) {
        beginLoading()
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
                    comparison.previousVolume > 0 &&
                            comparison.currentVolume > (comparison.previousVolume * 1.2)
                )



                _kpiData.update {
                    AnalyticsKpiData(
                        volumeChangePercent = comparison.volumeChange,
                        oneRMChangeKg = comparison.oneRMChange,
                        workoutCount = comparison.currentWorkouts,
                    )
                }

                _uiState.update {
                    it.copy(
                        workoutCount = comparison.currentWorkouts,
                        volumeChangePercent = comparison.volumeChange,
                        oneRMChangeKg = comparison.oneRMChange,
                        stagnationStatus = stagnation,
                        motivationalText = motivationalText
                    )
                }
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(errorMessage = "Failed to calculate insights: ${e.message}")
            }
        } finally {
            endLoading()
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
                _uiState.update {
                    it.copy(
                        selectedPeriod = event.period
                        // Lad hasVolumeData osv. forblive urørte, de opdateres af pipelines når data er klar
                    )
                }
            }
            is AnalyticsEvent.Refresh -> {
                viewModelScope.launch {
                    _isRefreshing.value = true
                    try {
                        loadInsights(
                            _selectedPeriod.value,
                            _selectedExercise.value,
                            _baselineActive.value
                        )
                    } finally {
                        _isRefreshing.value = false
                    }
                }
            }

            is AnalyticsEvent.ToggleBaseline -> {
                val newValue = !_baselineActive.value
                _baselineActive.value = newValue
                viewModelScope.launch {
                    val old = _baselineActive.value
                    _baselineActive.value = newValue

                    try {
                        userPrefsRepository.setAnalyticsBaselineActive(newValue)
                    } catch (e: Exception) {
                        _baselineActive.value = old
                        _uiState.update { it.copy(baselineActive = old) }
                    }
                }
            }
        }
    }

    fun toggleBaseline() {
        onEvent(AnalyticsEvent.ToggleBaseline)
    }
    object ChartAxisCalculator {

        private const val PLATE_INCREMENT = 2.5f
        private const val MIN_ONE_RM_VISIBLE_RANGE = 5f
        private const val FATIGUE_TOP_CAP = 100f
        private const val MIN_FATIGUE_VISIBLE_RANGE = 10f

        fun calculateOneRMBounds(values: List<Float>): Pair<Float, Float> {
            if (values.isEmpty()) {
                return 0f to 100f
            }

            val rawMin = values.minOrNull() ?: 0f
            val rawMax = values.maxOrNull() ?: 100f
            val rawRange = rawMax - rawMin

            /*
             * Flat curves (ex: 100 -> 102.5)
             * Force minimum visible span so micro-loading becomes visible
             */
            val visibleRange = rawRange.coerceAtLeast(MIN_ONE_RM_VISIBLE_RANGE)

            /*
             * Symmetric center-based scaling
             * Prevents chart bias toward top/bottom
             */
            val center = (rawMin + rawMax) / 2f
            val halfRange = visibleRange / 2f

            val paddedMin = roundDownToPlate(center - halfRange - PLATE_INCREMENT)
            val paddedMax = roundUpToPlate(center + halfRange + PLATE_INCREMENT)

            return paddedMin to paddedMax
        }

        fun calculateFatigueBounds(values: List<Float>): Pair<Float, Float> {
            if (values.isEmpty()) {
                return -20f to 5f
            }

            val rawMin = values.minOrNull() ?: -10f
            val rawMax = values.maxOrNull() ?: 0f

            /*
             * Always preserve negative visibility
             * and keep upper cap fixed for perception consistency
             */
            val adjustedMax = rawMax
                .coerceAtLeast(5f)
                .coerceAtMost(FATIGUE_TOP_CAP)

            val visibleRange = (adjustedMax - rawMin)
                .coerceAtLeast(MIN_FATIGUE_VISIBLE_RANGE)

            val paddedMin = rawMin - (visibleRange * 0.15f)

            return paddedMin to FATIGUE_TOP_CAP
        }

        private fun roundDownToPlate(value: Float): Float {
            return kotlin.math.floor(value / PLATE_INCREMENT) * PLATE_INCREMENT
        }

        private fun roundUpToPlate(value: Float): Float {
            return kotlin.math.ceil(value / PLATE_INCREMENT) * PLATE_INCREMENT
        }
    }
}

