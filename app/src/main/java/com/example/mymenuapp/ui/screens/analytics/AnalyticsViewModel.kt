package com.example.mymenuapp.ui.screens.analytics

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.local.FatigueTrendPoint
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.StagnationStatus
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.data.repository.WorkoutRepository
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
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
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
    val isLoading: Boolean = false,
    val muscleHeatmapIsCurrentWeek: Boolean = true,
    val selectedExerciseId: Long? = null,
    val selectedPeriod: ChartPeriod = ChartPeriod.LAST_4_WEEKS,
    val availableExercises: List<ExerciseOption> = emptyList(),
    val hasVolumeData: Boolean = false,
    val hasOneRMData: Boolean = false,
    val workoutCount: Int = 0,
    val volumeChangePercent: Float = 0f,
    val oneRMChangeKg: Float = 0f,
    val stagnationStatus: StagnationStatus = StagnationStatus.NO_DATA,
    val motivationalText: String = "",
    val muscleHeatmap: List<MuscleHeatmapEntry> = emptyList(),
    val errorMessage: String? = null,
    val hasFatigueData: Boolean = false,
    val baselineActive: Boolean = false
)

data class ExerciseOption(
    val id: Long,
    val name: String,
    val sessionCount: Int = 0,
    val equipment: String? = null,
    val brand: String? = null          // <-- sikr at dette mappes korrekt
)

data class AnalyticsKpiData(
    val volumeChangePercent: Float = 0f,
    val oneRMChangeKg: Float = 0f,
    val workoutCount: Int = 0,
    val fatiguePercent: Float = 0f
)
private data class OneRMPlotData(
    val scatterX: List<Float>,
    val scatterY: List<Float>,
    val trendX: List<Float>,
    val trendY: List<Float>,
    val hasData: Boolean
)
private data class VolumePlotData(
    val xs: List<Float>,
    val ys: List<Float>,
    val hasData: Boolean,
    val weeks: Int,
    val startDate: LocalDate
)
data class FatiguePlotData(
    val xs: List<Float>,
    val ys: List<Float>,          // PR-distance
    val hasData: Boolean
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
    val startDate: LocalDate,
    val triggerId: Int = 0
)


@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val analyticsRepository: AnalyticsRepository,
    private val exerciseRepository: ExerciseRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    private val workoutRepository: WorkoutRepository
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
    private val _volumeReady = MutableStateFlow(false)
    private val _oneRMReady = MutableStateFlow(false)
    private val _fatigueReady = MutableStateFlow(false)

    private val _selectedExercise = MutableStateFlow<Long?>(null)
    private val _selectedPeriod = MutableStateFlow(ChartPeriod.LAST_4_WEEKS)
    private val _kpiData = MutableStateFlow(AnalyticsKpiData())
    val kpiData: StateFlow<AnalyticsKpiData> = _kpiData.asStateFlow()
    private val _refreshTrigger = MutableStateFlow(0)
    private val _allExercises = MutableStateFlow<List<ExerciseOption>>(emptyList())
    private val _isRefreshing = MutableStateFlow(false)
    private val _baselineActive = MutableStateFlow(false)
    private val _heatmapWeekStart = MutableStateFlow(
        LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    )


    init {
        // Opsætning af reaktive pipelines (disse lytter automatisk fremover)
        loadAvailableExercises()
        setupExerciseFilterFlow()
        setupInsightsFlow()
        setupMuscleHeatmapFlow()
        setupVolumeChartFlow()
        setupOneRMChartFlow()
        setupFatigueChartFlow()
        // Engangs-hentning
        viewModelScope.launch {
            loadBaselinePreference()
        }
        viewModelScope.launch {
            combine(_volumeReady, _oneRMReady, _fatigueReady) { v, o, f -> v && o && f }
                .collect { allReady ->
                    _uiState.update { it.copy(isLoading = !allReady) }
                }
        }
    }


    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupOneRMChartFlow() {
        val selectionFlow = combine(
            _selectedPeriod, _selectedExercise, _refreshTrigger   // ← tilføjet
        ) { period, exId, trigger ->
            val baseDate = LocalDate.now().minusWeeks(period.weeks.toLong())
            val adjustedStart = if (period.weeks >= 52) baseDate.withDayOfMonth(1)
            else baseDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            SelectionInfo(period, exId, adjustedStart, trigger)    // ← triggerId sendes med
        }.debounce(150).distinctUntilChanged()

        selectionFlow.flatMapLatest { sel ->
            if (sel.exerciseId == null) {
                flowOf(OneRMPlotData(emptyList(), emptyList(), emptyList(), emptyList(), false))
            } else {
                val totalWeeks = sel.period.weeks + 26
                val warmupStart = sel.startDate.minusWeeks(4)

                analyticsRepository.getSession1RMProgression(sel.exerciseId, totalWeeks)
                    .map { points ->
                    val alpha = if (sel.period.weeks >= 52) 0.10f else 0.30f
                    val isYearly = sel.period.weeks >= 52

                    val periodDays = if (isYearly) {
                        ChronoUnit.DAYS.between(
                            sel.startDate,
                            LocalDate.now().plusMonths(1).withDayOfMonth(1)
                        ).toFloat()
                    } else {
                        (sel.period.weeks * 7).toFloat()
                    }

                    // Adaptiv warmup (uændret)
                    val minWarmupSessions = 8
                    val prePeriodPoints = points.filter { it.date < sel.startDate }.sortedBy { it.date }
                    val effectiveWarmupStart = if (prePeriodPoints.size >= minWarmupSessions) {
                        prePeriodPoints.takeLast(minWarmupSessions).first().date
                    } else {
                        val extendedStart = sel.startDate.minusWeeks(26)
                        points.filter { it.date >= extendedStart && it.date < sel.startDate }
                            .sortedBy { it.date }
                            .let { extended ->
                                if (extended.size >= minWarmupSessions)
                                    extended.takeLast(minWarmupSessions).first().date
                                else
                                    extended.firstOrNull()?.date ?: sel.startDate.minusWeeks(4)
                            }
                    }

                    var ema: Float? = null
                    points.filter { it.date >= effectiveWarmupStart && it.date < sel.startDate }
                        .sortedBy { it.date }
                        .forEach { point ->
                            ema = if (ema == null) point.raw1RM
                            else alpha * point.raw1RM + (1f - alpha) * ema!!
                        }

                    val scatterX = mutableListOf<Float>()
                    val scatterY = mutableListOf<Float>()
                    val trendX = mutableListOf<Float>()
                    val trendY = mutableListOf<Float>()

                        points.filter { it.date >= sel.startDate }
                            .sortedBy { it.date }
                            .forEach { point ->
                                val dayIdx = ChronoUnit.DAYS.between(sel.startDate, point.date).toFloat()
                                if (dayIdx !in 0f..periodDays) return@forEach


                                scatterX.add(dayIdx)
                                scatterY.add(point.raw1RM)

                                ema = if (ema == null) point.raw1RM
                                else alpha * point.raw1RM + (1f - alpha) * ema!!
                                trendX.add(dayIdx)
                                trendY.add(ema!!)
                            }

                    OneRMPlotData(scatterX, scatterY, trendX, trendY, hasData = scatterY.any { it > 0f })
                }
            }
        }.onEach { plotData ->
            android.util.Log.d("IronLog/1RM", "hasData=${plotData.hasData} scatter=${plotData.scatterX.size} trend=${plotData.trendX.size}")

            if (plotData.hasData) {
                oneRMModelProducer.runTransaction {
                    lineSeries {
                        series(plotData.scatterX, plotData.scatterY)
                        if (plotData.trendY.size >= 3)
                            series(plotData.trendX, plotData.trendY)
                    }
                }
            } else {
                oneRMModelProducer.runTransaction { lineSeries { } }
            }
            _uiState.update { it.copy(hasOneRMData = plotData.hasData) }
            _oneRMReady.value = true
        }.launchIn(viewModelScope)
    }
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupFatigueChartFlow() {
        val selectionFlow = combine(
            _selectedPeriod, _selectedExercise, _refreshTrigger
        ) { period, exId, trigger ->
            val baseDate = LocalDate.now().minusWeeks(period.weeks.toLong())
            val adjustedStart = if (period.weeks >= 52) baseDate.withDayOfMonth(1)
            else baseDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            SelectionInfo(period, exId, adjustedStart, trigger)
        }.debounce(150).distinctUntilChanged()

        selectionFlow.flatMapLatest { sel ->
            if (sel.exerciseId == null) flowOf(emptyList<FatigueTrendPoint>())
            else analyticsRepository.getFatigueTrend(sel.exerciseId, sel.period.weeks)
        }.map { points ->
            val period = _selectedPeriod.value
            val startDate = if (period.weeks >= 52) {
                LocalDate.now().minusWeeks(period.weeks.toLong()).withDayOfMonth(1)
            } else {
                LocalDate.now()
                    .minusWeeks(period.weeks.toLong())
                    .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            }
            val isYearly = period.weeks >= 52
            val periodDays = (period.weeks * 7).toFloat()

            val xs = mutableListOf<Float>()
            val ys = mutableListOf<Float>()

            if (isYearly) {
                val monthlyAvg = points
                    .filter { !it.date.isBefore(startDate) }
                    .groupBy { YearMonth.from(it.date) }
                    .mapValues { (_, pts) -> pts.map { it.fatiguePercent }.average().toFloat() }

                val currentMonth = YearMonth.now()
                for (i in 11 downTo 0) {
                    val targetMonth = currentMonth.minusMonths(i.toLong())
                    val value = monthlyAvg[targetMonth]
                    if (value != null) {
                        xs.add((11 - i).toFloat())
                        ys.add(value)
                    }
                }
            } else {
                points.filter { !it.date.isBefore(startDate) }
                    .sortedBy { it.date }
                    .forEach { point ->
                        val dayIndex = ChronoUnit.DAYS.between(startDate, point.date).toFloat()
                        if (dayIndex in 0f..periodDays) {
                            xs.add(dayIndex)
                            ys.add(point.fatiguePercent.toFloat())
                        }
                    }
            }
            FatiguePlotData(xs, ys, hasData = ys.isNotEmpty())
        }.flowOn(Dispatchers.Default)
            .onEach { plotData ->
                if (plotData.hasData) {
                    fatigueModelProducer.runTransaction {
                        lineSeries { series(x = plotData.xs, y = plotData.ys) }
                    }
                    _kpiData.update { it.copy(fatiguePercent = plotData.ys.last()) }
                } else {
                    fatigueModelProducer.runTransaction { lineSeries { } }
                    _kpiData.update { it.copy(fatiguePercent = 0f) }
                }
                _uiState.update { it.copy(hasFatigueData = plotData.hasData) }
                _fatigueReady.value = true
            }.launchIn(viewModelScope)
    }
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupVolumeChartFlow() {
        val selectionFlow = combine(
            _selectedPeriod, _selectedExercise, _refreshTrigger
        ) { period, exId, trigger ->
            val baseDate = LocalDate.now().minusWeeks(period.weeks.toLong())
            val adjustedStart = if (period.weeks >= 52) baseDate.withDayOfMonth(1)
            else baseDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            SelectionInfo(period, exId, adjustedStart, trigger)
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
                        val end = LocalDate.now().plusMonths(1).withDayOfMonth(1)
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
            Log.d("IronLog/Volume", "hasData=${plot.hasData} xs=${plot.xs.size} ys=${plot.ys.size}")
            volumeModelProducer.runTransaction {
                columnSeries { series(x = plot.xs, y = plot.ys) }
            }
            _uiState.update { it.copy(hasVolumeData = plot.hasData) }
            _volumeReady.value = true
        }.launchIn(viewModelScope)
    }

    private fun loadAvailableExercises() {
        viewModelScope.launch {
            try {
                val usedIds = analyticsRepository.getAllUsedExerciseIds()
                val exercises = if (usedIds.isEmpty()) emptyList()
                else exerciseRepository.getExercisesByIds(usedIds.toSet())

                _allExercises.value = exercises.map { ex ->
                    ExerciseOption(
                        id = ex.id,
                        name = ex.name,
                        equipment = ex.equipment?.name,  // hvis EquipmentType er en enum
                        brand = ex.brand
                    )
                }.sortedBy { it.name }
            } catch (e: Exception) {
                Log.e("Analytics", "Failed to load exercises", e)
                _uiState.update {
                    it.copy(
                        errorMessage = "Failed to load exercises: ${e.message}",
                        isLoading = false   // åbn “panik‑udgang” for spinneren
                    )
                }
                // ingen _oneRMReady manipulation – graf‑flows klarer sig selv
            }
        }
    }

    private fun setupExerciseFilterFlow() {
        combine(_allExercises, _selectedPeriod) { all, period -> all to period }
            .debounce(300L)
            .flatMapLatest { (all, period) ->
                val end = LocalDate.now()
                val start = end.minusWeeks(period.weeks.toLong())
                flow {
                    val frequencies = withContext(Dispatchers.IO) {
                        analyticsRepository.getExercisesUsedInPeriod(start, end)
                    }
                    emit(all to frequencies)
                }
            }
            .onEach { (all, frequencies) ->
                val freqMap = frequencies.toMap()
                val enriched = all
                    .map { it.copy(sessionCount = freqMap[it.id] ?: 0) }
                    .sortedByDescending { it.sessionCount }

                val current = _selectedExercise.value
                val newSelection = when {
                    current != null && enriched.any { it.id == current } -> current
                    current != null -> current
                    else -> enriched.firstOrNull()?.id
                }
                if (newSelection != _selectedExercise.value) {
                    _selectedExercise.value = newSelection
                }
                val pickerList = enriched.filter { it.sessionCount > 0 || it.id == newSelection }
                _uiState.update {
                    it.copy(availableExercises = pickerList, selectedExerciseId = newSelection)
                }
            }
            .launchIn(viewModelScope)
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
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupMuscleHeatmapFlow() {
        _heatmapWeekStart
            // .distinctUntilChanged() ← FJERNET: StateFlow er allerede distinct
            .flatMapLatest { weekStart ->
                analyticsRepository.getMuscleVolume(weekStart, weekStart.plusDays(6))
                    .flowOn(Dispatchers.IO)
            }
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
                val currentWeekStart = LocalDate.now()
                    .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                _uiState.update {
                    it.copy(
                        muscleHeatmap = entries,
                        muscleHeatmapIsCurrentWeek = _heatmapWeekStart.value == currentWeekStart
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    fun refreshHeatmapWeek() {
        val newWeekStart = LocalDate.now()
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        if (_heatmapWeekStart.value != newWeekStart) {
            _heatmapWeekStart.value = newWeekStart
        }
    }

    private fun loadBaselinePreference() {
        viewModelScope.launch {
            userPrefsRepository.analyticsBaselineActive().collect { active ->
                _baselineActive.value = active
                _uiState.update { it.copy(baselineActive = active) }
            }
        }
    }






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



                _kpiData.update { current ->
                    current.copy(
                        volumeChangePercent = comparison.volumeChange,
                        oneRMChangeKg = comparison.oneRMChange,
                        workoutCount = comparison.currentWorkouts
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
                    _uiState.update { it.copy(isLoading = true) }
                    _volumeReady.value = false
                    _oneRMReady.value = false
                    _fatigueReady.value = false
                    _refreshTrigger.update { it + 1 }
                    loadInsights(_selectedPeriod.value, _selectedExercise.value, _baselineActive.value)
                }
            }
            is AnalyticsEvent.ToggleBaseline -> {
                val old = _baselineActive.value  // gem FØR ændring
                val newValue = !old
                _baselineActive.value = newValue
                _uiState.update { it.copy(baselineActive = newValue) }

                viewModelScope.launch {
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
}

