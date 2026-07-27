package com.example.mymenuapp.ui.screens.analytics

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.local.FatigueTrendPoint
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.getDefaultTarget
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.StagnationStatus
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.domain.BlockType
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
import java.util.Locale
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt


enum class ChartPeriod(val weeks: Int, val label: String) {
    LAST_4_WEEKS(4, "4 weeks"), LAST_3_MONTHS(12, "3 months"), LAST_YEAR(52, "1 year")
}
// Hjælpeklasse for at samle data

data class MuscleHeatmapEntry(
    val muscleGroup: MuscleGroup, val hardSets: Int, val weeklyTarget: Int
)

data class AnalyticsUiState(
    val isLoading: Boolean = false,
    val muscleHeatmapIsCurrentWeek: Boolean = true,
    val selectedExerciseId: Long? = null,
    val selectedPeriod: ChartPeriod = ChartPeriod.LAST_4_WEEKS,
    val availableExercises: List<ExerciseOption> = emptyList(),
    val hasVolumeData: Boolean = false,
    val hasOneRMData: Boolean = false,
    val stagnationStatus: StagnationStatus = StagnationStatus.NO_DATA,
    val motivationalText: String = "",
    val muscleHeatmap: List<MuscleHeatmapEntry> = emptyList(),
    val errorMessage: String? = null,
    val hasFatigueData: Boolean = false,
    val historicalPR: Double? = null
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
    val fatiguePercent: Float = 0f,
    val baselineWeeks: Int = 0
)

private data class OneRMPlotData(
    val scatterX: List<Float>,
    val scatterY: List<Float>,
    val trendX: List<Float>,
    val trendY: List<Float>,
    val hasData: Boolean,
    val historicalPR: Double? = null
)

private data class VolumePlotData(
    val xs: List<Float>,
    val ys: List<Float>,
    val hasData: Boolean,
    val weeks: Int,
    val startDate: LocalDate
)

data class FatiguePlotData(
    val xs: List<Float>, val ys: List<Float>, val hasData: Boolean, val historicalPR: Double? = null
)

sealed class AnalyticsEvent {
    data class SelectExercise(val exerciseId: Long) : AnalyticsEvent()
    data class SelectPeriod(val period: ChartPeriod) : AnalyticsEvent()
}

private data class SelectionInfo(
    val period: ChartPeriod, val exerciseId: Long?, val startDate: LocalDate
)


@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val analyticsRepository: AnalyticsRepository,
    private val exerciseRepository: ExerciseRepository,
    private val targetRepository: MuscleGroupTargetRepository,
    private val trainingProgramRepository: TrainingProgramRepository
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
    private val _allExercises = MutableStateFlow<List<ExerciseOption>>(emptyList())
    private val _heatmapWeekStart = MutableStateFlow(
        LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    )
    private val _muscleTargets = MutableStateFlow<Map<MuscleGroup, Int>>(emptyMap())
    private val _activeBlockType = MutableStateFlow<BlockType?>(null)


    init {
        loadAvailableExercises()
        setupExerciseFilterFlow()
        setupInsightsFlow()
        setupMuscleHeatmapFlow()
        setupVolumeChartFlow()
        setupOneRMChartFlow()
        setupFatigueChartFlow()
// Efter:
        viewModelScope.launch {
            combine(
                targetRepository.getAllTargetsFlow(),
                trainingProgramRepository.getActiveProgramFlow()
            ) { baselineMap, program ->
                val blockType = program?.let { BlockType.fromString(it.blockType) }
                val multiplier = blockType
                    ?.weekConfig(program?.weekInBlock?.coerceAtLeast(1) ?: 1)
                    ?.volumeMultiplier ?: 1.0f
                val targets = MuscleGroup.entries.associateWith { muscle ->
                    val baseline = baselineMap[muscle] ?: getDefaultTarget(muscle)
                    (baseline * multiplier).roundToInt().coerceIn(2, 36)
                }
                blockType to targets
            }.collect { (blockType, effectiveTargets) ->
                _activeBlockType.value = blockType
                _muscleTargets.value = effectiveTargets
            }
        }
    }


    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupOneRMChartFlow() {
        val selectionFlow = combine(
            _selectedPeriod, _selectedExercise
        ) { period, exId ->
            val baseDate = LocalDate.now().minusWeeks(period.weeks.toLong())
            val adjustedStart = if (period.weeks >= 52) baseDate.withDayOfMonth(1)
            else baseDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            SelectionInfo(period, exId, adjustedStart)
        }.distinctUntilChanged()

        selectionFlow.flatMapLatest { sel ->
            if (sel.exerciseId == null) {
                flowOf(OneRMPlotData(emptyList(), emptyList(), emptyList(), emptyList(), false))
            } else {
                val totalWeeks = sel.period.weeks + 26
                val actualPR = analyticsRepository.getActualPR(sel.exerciseId)

                analyticsRepository.getSession1RMProgression(sel.exerciseId, totalWeeks)
                    .map { points ->
                        // Efter:
                        val alpha = if (sel.period.weeks >= 52) 0.10f else 0.30f
                        val isYearly = sel.period.weeks >= 52
                        // non-yearly guard only; yearly uses an explicit month-count loop below.
                        val periodDays = (sel.period.weeks * 7).toFloat()

                        // Adaptiv warmup (uændret)
                        val minWarmupSessions = 8
                        val prePeriodPoints =
                            points.filter { it.date < sel.startDate }.sortedBy { it.date }
                        val effectiveWarmupStart = if (prePeriodPoints.size >= minWarmupSessions) {
                            prePeriodPoints.takeLast(minWarmupSessions).first().date
                        } else {
                            val extendedStart = sel.startDate.minusWeeks(26)
                            points.filter { it.date >= extendedStart && it.date < sel.startDate }
                                .sortedBy { it.date }.let { extended ->
                                    if (extended.size >= minWarmupSessions) extended.takeLast(
                                        minWarmupSessions
                                    ).first().date
                                    else extended.firstOrNull()?.date ?: sel.startDate.minusWeeks(4)
                                }
                        }

                        var ema: Float? = null
                        points.filter { it.date >= effectiveWarmupStart && it.date < sel.startDate }
                            .sortedBy { it.date }.forEach { point ->
                                ema = if (ema == null) point.raw1RM
                                else alpha * point.raw1RM + (1f - alpha) * ema!!
                            }

                        val scatterX = mutableListOf<Float>()
                        val scatterY = mutableListOf<Float>()
                        val trendX = mutableListOf<Float>()
                        val trendY = mutableListOf<Float>()
                        if (isYearly) {
                            // #8 root fix: aggregate to whole-month indices so xStep == 1 and the
                            // screen's aligned(spacing = 1) yields one tick per month — parity with
                            // Fatigue/Volume, which both plot on integer-month x. monthCount uses
                            // now.plusMonths(1).withDayOfMonth(1) as the right edge — MATCHING the
                            // screen's StrengthCard.getMaxX exactly (do not "simplify" to
                            // now.withDayOfMonth(1) without changing the screen too). Holes (no data
                            // in a month) skip the dot but NOT the axis tick (aligned is
                            // entry-independent). Aggregating also resolves the yearly overplot
                            // clumps (#5b).
                            val monthCount = ChronoUnit.MONTHS.between(
                                sel.startDate, LocalDate.now().plusMonths(1).withDayOfMonth(1)
                            ).toInt()
                            val monthlyPeak = points.filter { it.date >= sel.startDate }
                                .groupBy { ChronoUnit.MONTHS.between(sel.startDate, it.date).toInt() }
                                .mapValues { (_, pts) -> pts.maxOf { it.raw1RM } }
                            var emaM: Float? = ema // continue smoothing from the warm-up value
                            for (m in 0..monthCount) {
                                val peak = monthlyPeak[m] ?: continue
                                scatterX.add(m.toFloat()); scatterY.add(peak)
                                emaM = if (emaM == null) peak else alpha * peak + (1f - alpha) * emaM!!
                                trendX.add(m.toFloat()); trendY.add(emaM!!)
                            }
                        } else {
                            points.filter { it.date >= sel.startDate }.sortedBy { it.date }
                                .forEach { point ->
                                    val dayIdx =
                                        ChronoUnit.DAYS.between(sel.startDate, point.date).toFloat()
                                    if (dayIdx !in 0f..periodDays) return@forEach
                                    scatterX.add(dayIdx)
                                    scatterY.add(point.raw1RM)
                                    ema = if (ema == null) point.raw1RM
                                    else alpha * point.raw1RM + (1f - alpha) * ema!!
                                    trendX.add(dayIdx)
                                    trendY.add(ema!!)
                                }

                        }

                        val effectivePR = (actualPR ?: scatterY.maxOrNull()?.toDouble())?.takeIf { it > 0.0 }
                        OneRMPlotData(
                            scatterX,
                            scatterY,
                            trendX,
                            trendY,
                            hasData = scatterY.any { it > 0f },
                            historicalPR = effectivePR
                        )
                    }.flowOn(Dispatchers.Default)
            }.onEach { plotData ->
                    if (plotData.hasData) {
                        oneRMModelProducer.runTransaction {
                            lineSeries {
                                series(plotData.scatterX, plotData.scatterY)
                                series(plotData.trendX, plotData.trendY)
                                val pr = plotData.historicalPR
                                if (pr != null && pr > 0) {
                                    val maxDay = plotData.scatterX.maxOrNull() ?: 0f
                                    series(listOf(0f, maxDay), listOf(pr.toFloat(), pr.toFloat()))
                                }
                            }
                        }
                    } else {
                        oneRMModelProducer.runTransaction { lineSeries { } }
                    }
                    _uiState.update {
                        it.copy(
                            hasOneRMData = plotData.hasData, historicalPR = plotData.historicalPR
                        )
                    }
                }
        }.launchIn(viewModelScope)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupFatigueChartFlow() {
        val selectionFlow = combine(
            _selectedPeriod, _selectedExercise
        ) { period, exId ->
            val baseDate = LocalDate.now().minusWeeks(period.weeks.toLong())
            val adjustedStart = if (period.weeks >= 52) baseDate.withDayOfMonth(1)
            else baseDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            SelectionInfo(period, exId, adjustedStart)
        }.distinctUntilChanged()

        selectionFlow.flatMapLatest { sel ->
            if (sel.exerciseId == null) flowOf(emptyList<FatigueTrendPoint>() to sel)
            else analyticsRepository.getFatigueTrend(sel.exerciseId, sel.period.weeks + 12) // 12 ugers opvarmning
                .map { points -> points to sel }
        }.map { (points, sel) ->
            val startDate = sel.startDate
            val isYearly = sel.period.weeks >= 52
            val periodDays = (sel.period.weeks * 7).toFloat()

            val alpha = 0.12f
            var emaFatigue: Float? = null

            val smoothedPoints = points.sortedBy { it.date }.map { point ->
                val rawFatigue = point.fatiguePercent.toFloat().coerceAtLeast(0f)
                emaFatigue = if (emaFatigue == null) {
                    rawFatigue
                } else {
                    val targetEma = alpha * rawFatigue + (1f - alpha) * emaFatigue!!
                    val delta = targetEma - emaFatigue!!
                    val clampedDelta = delta.coerceIn(-2.0f, 2.0f) // Max +-2% ændring pr. session
                    emaFatigue!! + clampedDelta
                }
                point to emaFatigue!!
            }

            val xs = mutableListOf<Float>()
            val ys = mutableListOf<Float>()

            if (isYearly) {
                val monthlyAvg = smoothedPoints
                    .filter { (pt, _) -> !pt.date.isBefore(startDate) }
                    .groupBy { (pt, _) -> YearMonth.from(pt.date) }
                    .mapValues { (_, pts) -> pts.map { it.second }.average().toFloat() }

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
                smoothedPoints
                    .filter { (pt, _) -> !pt.date.isBefore(startDate) }
                    .forEach { (point, smoothedVal) ->
                        val dayIndex = ChronoUnit.DAYS.between(startDate, point.date).toFloat()
                        if (dayIndex in 0f..periodDays) {
                            xs.add(dayIndex)
                            ys.add(smoothedVal)
                        }
                    }
            }
            FatiguePlotData(
                xs,
                ys,
                hasData = ys.isNotEmpty(),
                historicalPR = points.maxOfOrNull { it.historicalPR }
            )
        }.flowOn(Dispatchers.Default).onEach { plotData ->
            if (plotData.hasData) {
                val maxX = plotData.xs.maxOrNull() ?: 0f
                fatigueModelProducer.runTransaction {
                    lineSeries {
                        series(x = plotData.xs, y = plotData.ys)
                        series(listOf(0f, maxX), listOf(3f, 3f))
                        series(listOf(0f, maxX), listOf(7f, 7f))
                    }
                }
                _kpiData.update { it.copy(fatiguePercent = plotData.ys.last()) }
            } else {
                fatigueModelProducer.runTransaction { lineSeries { } }
                _kpiData.update { it.copy(fatiguePercent = 0f) }
            }
            _uiState.update { it.copy(hasFatigueData = plotData.hasData) }
        }.launchIn(viewModelScope)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupVolumeChartFlow() {
        val selectionFlow = combine(
            _selectedPeriod, _selectedExercise
        ) { period, exId ->
            val baseDate = LocalDate.now().minusWeeks(period.weeks.toLong())
            val adjustedStart = if (period.weeks >= 52) baseDate.withDayOfMonth(1)
            else baseDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            SelectionInfo(period, exId, adjustedStart)
        }.distinctUntilChanged()

        selectionFlow.flatMapLatest { sel ->
            analyticsRepository.getVolumeChartData(sel.startDate, sel.period.weeks, sel.exerciseId)
                .map { chunks ->
                    val dataMap =
                        chunks.associate { it.periodStartDate to it.totalVolume.toFloat() }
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
                        xs = xs,
                        ys = ys,
                        hasData = ys.any { it > 0f },
                        weeks = sel.period.weeks,
                        startDate = sel.startDate
                    )
                }.flowOn(Dispatchers.Default)
        }.onEach { plot ->
            volumeModelProducer.runTransaction {
                columnSeries { series(x = plot.xs, y = plot.ys) }
            }
            _uiState.update { it.copy(hasVolumeData = plot.hasData) }
        }.launchIn(viewModelScope)
    }

    private fun loadAvailableExercises() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val usedIds = analyticsRepository.getAllUsedExerciseIds()
                val exercises = if (usedIds.isEmpty()) emptyList()
                else exerciseRepository.getExercisesByIds(usedIds.toSet())

                _allExercises.value = exercises.map { ex ->
                    ExerciseOption(
                        id = ex.id, name = ex.name, equipment = ex.equipment?.name, brand = ex.brand
                    )
                }.sortedBy { it.name }
            } catch (e: Exception) {
                Log.e("Analytics", "Failed to load exercises", e)
                _uiState.update {
                    it.copy(
                        errorMessage = "Failed to load exercises: ${e.message}", isLoading = false
                    )
                }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }


        }
    }

    private fun setupExerciseFilterFlow() {
        combine(_allExercises, _selectedPeriod) { all, period -> all to period }.debounce(300L)
            .flatMapLatest { (all, period) ->
                val end = LocalDate.now()
                val start = end.minusWeeks(period.weeks.toLong())
                flow {
                    val frequencies = withContext(Dispatchers.IO) {
                        analyticsRepository.getExercisesUsedInPeriod(start, end)
                    }
                    emit(all to frequencies)
                }
            }.onEach { (all, frequencies) ->
                val freqMap = frequencies.toMap()
                val enriched = all.map { it.copy(sessionCount = freqMap[it.id] ?: 0) }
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
            }.launchIn(viewModelScope)
    }


    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupMuscleHeatmapFlow() {
        combine(
            _heatmapWeekStart.flatMapLatest { weekStart ->
                analyticsRepository.getMuscleVolume(weekStart, weekStart.plusDays(6))
                    .flowOn(Dispatchers.IO)
            }, _muscleTargets
        ) { muscleStats, targets ->
            muscleStats to targets
        }.onEach { (muscleStats, targets) ->
                val entries = muscleStats.map { stat ->
                    MuscleHeatmapEntry(
                        muscleGroup = stat.muscleGroup,
                        hardSets = stat.hardSets,
                        weeklyTarget = targets[stat.muscleGroup]
                            ?: getDefaultTarget(stat.muscleGroup)
                    )
                }
                val currentWeekStart =
                    LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                _uiState.update {
                    it.copy(
                        muscleHeatmap = entries,
                        muscleHeatmapIsCurrentWeek = _heatmapWeekStart.value == currentWeekStart
                    )
                }
            }.launchIn(viewModelScope)
    }

    fun refreshHeatmapWeek() {
        val newWeekStart = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        if (_heatmapWeekStart.value != newWeekStart) {
            _heatmapWeekStart.value = newWeekStart
        }
    }


    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupInsightsFlow() {
        combine(_selectedPeriod, _selectedExercise) { period, exId ->
            period to exId
        }.flatMapLatest { (period, exId) ->
            flow {
                loadInsights(period, exId)
                emit(Unit)
            }
        }.launchIn(viewModelScope)
    }

    private suspend fun loadInsights(
        period: ChartPeriod, exerciseId: Long?
    ) {
        try {
            withContext(Dispatchers.IO) {
                val comparison = if (exerciseId != null) {
                    analyticsRepository.comparePeriodsForExercise(
                        exerciseId = exerciseId,
                        currentWeeks = period.weeks,
                        previousWeeks = period.weeks
                    )
                } else {
                    analyticsRepository.comparePeriods(
                        currentWeeks = period.weeks, previousWeeks = period.weeks
                    )
                }


                val stagnation = exerciseId?.let { id ->
                    val detected = analyticsRepository.detectStagnation(
                        exerciseId = id,
                        weeks = period.weeks
                    )
                    if (detected != StagnationStatus.INSUFFICIENT_DATA) detected
                    else comparison.stagnationLevel
                } ?: StagnationStatus.NO_DATA

                val motivationalText = generateMotivationalText(
                    stagnation = stagnation,
                    volumeChange = comparison.volumeChange,
                    isHighVolume = comparison.previousVolume > 0 &&
                            comparison.currentVolume > (comparison.previousVolume * 1.2),
                    oneRMChangeKg = comparison.oneRMChange.toFloat(),
                    weeks = period.weeks,
                    blockType = _activeBlockType.value
                )



                _kpiData.update { current ->
                    current.copy(
                        volumeChangePercent = comparison.volumeChange,
                        oneRMChangeKg = comparison.oneRMChange,
                        workoutCount = comparison.currentWorkouts,
                        baselineWeeks = period.weeks
                    )
                }

                _uiState.update {
                    it.copy(
                        stagnationStatus = stagnation, motivationalText = motivationalText
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _uiState.update {
                it.copy(errorMessage = "Failed to calculate insights: ${e.message}")
            }
        }
    }


    // Efter:
    private fun generateMotivationalText(
        stagnation: StagnationStatus,
        volumeChange: Float,
        isHighVolume: Boolean,
        oneRMChangeKg: Float,
        weeks: Int,
        blockType: BlockType?
    ): String {
        val kg = String.format(Locale.US, "%+.1f", oneRMChangeKg) + "kg"
        val vol = String.format(Locale.US, "%+.0f", volumeChange) + "%"
        // In a high-volume accumulation block a transient 1RM dip is expected
        // (Banister fitness-fatigue) — don't alarm the lifter as if it were a true regression.
        val inHighVolumeBlock = blockType == BlockType.ACCUMULATION && isHighVolume
        return when (stagnation) {
            StagnationStatus.PROGRESSING ->
                if (volumeChange > 10) "1RM $kg over ${weeks}w on high volume ($vol). Hold the line."
                else "1RM $kg over ${weeks}w ($vol volume). Block is working."
            StagnationStatus.PLATEAU ->
                if (isHighVolume) "1RM flat ($kg) despite $vol volume. Consider a deload."
                else "1RM flat ($kg) over ${weeks}w. Add volume or refine technique."
            StagnationStatus.SLOWING ->
                if (inHighVolumeBlock)
                    "1RM $kg over ${weeks}w ($vol volume) — slowing is expected in a high-volume block. Hold unless fatigue stays high after a deload."
                else
                    "1RM $kg over ${weeks}w ($vol volume) — progress slowing. Check sleep / stress."
            StagnationStatus.REGRESSING ->
                if (inHighVolumeBlock)
                    "1RM $kg over ${weeks}w with high fatigue — a transient dip is common late-accumulation. A deload week should restore it."
                else
                    "1RM $kg over ${weeks}w with high fatigue. Deload recommended."
            StagnationStatus.NO_DATA, StagnationStatus.INSUFFICIENT_DATA ->
                "Not enough data yet — keep logging ~2 weeks on this lift."
        }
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
                    )
                }
            }
        }
    }

}

