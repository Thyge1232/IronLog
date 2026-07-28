package com.example.mymenuapp.ui.screens.analytics

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
    val historicalPR: Double? = null,
    val formGapRpeCompliance: Int? = null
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
    val baselineWeeks: Int = 0,
    val formGapReliable: Boolean = true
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
    val xs: List<Float>,
    val ys: List<Float>,
    val hasData: Boolean,
    val rpeCompliancePercent: Int? = null
)

sealed class AnalyticsEvent {
    data class SelectExercise(val exerciseId: Long) : AnalyticsEvent()
    data class SelectPeriod(val period: ChartPeriod) : AnalyticsEvent()
}

// Trend-deviation form trend. 0.18 ≈ half-life ~3.5 sessions: a stable baseline that does
// NOT absorb a real dip, yet smooths single-session rep-noise. Tune 0.15 = more sensitive,
// 0.20 = more tolerant.
private const val FATIGUE_TREND_ALPHA = 0.18f
// Below this top-set RPE share, Form Gap cannot carry fatigue semantics -> gate the badge/KPI.
private const val RPE_RELIABLE_THRESHOLD = 50
private const val RPE_HARD_THRESHOLD = 6.5f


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
                        // Single alpha for every period. The old yearly 0.10 was the "pancake":
                        // on 12 monthly peaks alpha 0.10 has a ~6.6-month half-life (memory
                        // N = 2/0.10 - 1 = 19 months > the 12-point window), so the EMA trend
                        // sat permanently ~6 months behind the scatter and read as a flat line.
                        // 0.30 -> N ≈ 5.7 months ≈ half the yearly window = the same RELATIVE
                        // responsiveness the 4w/3m views already have on sessions, so the trend
                        // tracks form with ~2-month lag instead of 6. The warm-up loop above
                        // also runs on this alpha (per-session), which is correct: it seeds the
                        // yearly trend from recent form, not a slow average of old data.
                        // Non-yearly is unchanged (already 0.30). Tune here if the yearly line
                        // feels too jagged (try 0.25) or still too laggy (try 0.35).
                        val alpha = 0.30f
                        val isYearly = sel.period.weeks >= 52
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
        val selectionFlow = combine(_selectedPeriod, _selectedExercise) { period, exId ->
            val baseDate = LocalDate.now().minusWeeks(period.weeks.toLong())
            val adjustedStart = if (period.weeks >= 52) baseDate.withDayOfMonth(1)
            else baseDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            SelectionInfo(period, exId, adjustedStart)
        }.distinctUntilChanged()

        selectionFlow.flatMapLatest { sel ->
            if (sel.exerciseId == null) flowOf(emptyList<AnalyticsRepository.Session1RMPoint>() to sel)
            // Full history ON PURPOSE: trend EMA needs a long warm-up before the window.
            else analyticsRepository.getSession1RMProgressionFull(sel.exerciseId)
                .map { points -> points to sel }
        }.map { (points, sel) ->
            val startDate = sel.startDate
            val isYearly = sel.period.weeks >= 52
            val periodDays = (sel.period.weeks * 7).toFloat()

            // ── trend-deviation + light-day RPE disambiguation (single pass) ──────────
            // anchor = rolling EMA of session-max e1RM = recent form trend.
            // rawGap = one-step-ahead deviation below that trend (clamped at 0 above trend).
            // A low-weight day is hidden ONLY when it was not a hard effort:
            //   low weight + RPE >= 7  -> hard light day  -> KEPT  (real deviation)
            //   low weight + RPE <7 / no RPE -> technique/easy -> HIDDEN
            // On 0%-RPE history topRpe is null, so low-weight days hide by weight alone
            // (the honest default: we cannot tell technique from fatigue without RPE).
            var trend: Float? = null
            var seriousTopW: Float? = null
            var seriousCount = 0
            val anchored = mutableListOf<Pair<AnalyticsRepository.Session1RMPoint, Float>>()
            points.sortedBy { it.date }.forEach { point ->
                val w = point.topWeight
                val lowWeight = seriousCount >= 3 && seriousTopW != null && seriousTopW!! > 0f &&
                        w > 0f && w < 0.85f * seriousTopW!!
                val hardEffort = point.topRpe != null && point.topRpe!! >= RPE_HARD_THRESHOLD
                if (lowWeight && !hardEffort) return@forEach   // invisible
                if (w > 0f) {
                    seriousCount++
                    if (!lowWeight) seriousTopW =
                        if (seriousTopW == null) w else 0.2f * w + 0.8f * seriousTopW!!
                }
                val rawGap = if (trend != null && trend!! > 0f)
                    ((trend!! - point.raw1RM) / trend!! * 100f).coerceAtLeast(0f) else 0f
                trend = if (trend == null) point.raw1RM
                else FATIGUE_TREND_ALPHA * point.raw1RM + (1f - FATIGUE_TREND_ALPHA) * trend!!
                anchored.add(point to rawGap)
            }

            // second smoothing pass on the deviation signal only (daily / non-yearly line)
            val fatigueAlpha = 0.12f
            var emaFatigue: Float? = null
            val smoothedPoints: List<Pair<AnalyticsRepository.Session1RMPoint, Float>> =
                anchored.map { (point, rawGap) ->
                    emaFatigue = if (emaFatigue == null) rawGap
                    else {
                        val target = fatigueAlpha * rawGap + (1f - fatigueAlpha) * emaFatigue!!
                        emaFatigue!! + (target - emaFatigue!!).coerceIn(-5.0f, 5.0f)
                    }
                    point to emaFatigue!!
                }

            // compliance over the PLOT window (same source as the note + the gate)
            val windowPoints = points.filter { !it.date.isBefore(startDate) }
            val rpeCompliancePercent: Int? =
                if (windowPoints.isNotEmpty())
                    (windowPoints.count { it.hasRpe } * 100) / windowPoints.size else null

            val xs = mutableListOf<Float>()
            val ys = mutableListOf<Float>()
            if (isYearly) {
                // worst genuine week per month survives (conservative warning signal)
                val monthlyWorst = anchored
                    .filter { (pt, _) -> !pt.date.isBefore(startDate) }
                    .groupBy { (pt, _) -> YearMonth.from(pt.date) }
                    .mapValues { (_, pts) -> pts.maxOf { it.second } }
                val currentMonth = YearMonth.now()
                for (i in 11 downTo 0) {
                    monthlyWorst[currentMonth.minusMonths(i.toLong())]?.let { v ->
                        xs.add((11 - i).toFloat()); ys.add(v)
                    }
                }
            } else {
                smoothedPoints.filter { (pt, _) -> !pt.date.isBefore(startDate) }
                    .forEach { (point, smoothedVal) ->
                        val dayIndex = ChronoUnit.DAYS.between(startDate, point.date).toFloat()
                        if (dayIndex in 0f..periodDays) { xs.add(dayIndex); ys.add(smoothedVal) }
                    }
            }
            FatiguePlotData(xs, ys, hasData = ys.isNotEmpty(), rpeCompliancePercent = rpeCompliancePercent)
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
                val comp = plotData.rpeCompliancePercent
                // ONE flag drives note + KPI tint + badge — no more note/tint disagreement.
                _kpiData.update {
                    it.copy(
                        fatiguePercent = plotData.ys.last(),
                        formGapReliable = comp == null || comp >= RPE_RELIABLE_THRESHOLD
                    )
                }
                _uiState.update { it.copy(hasFatigueData = true, formGapRpeCompliance = comp) }
            } else {
                fatigueModelProducer.runTransaction { lineSeries { } }
                _kpiData.update { it.copy(fatiguePercent = 0f, formGapReliable = true) }
                _uiState.update { it.copy(hasFatigueData = false, formGapRpeCompliance = null) }
            }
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

