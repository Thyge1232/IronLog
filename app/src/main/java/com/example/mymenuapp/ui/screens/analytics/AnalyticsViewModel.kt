package com.example.mymenuapp.ui.screens.analytics

import android.annotation.SuppressLint
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.repository.WorkoutRepository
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
import kotlinx.coroutines.CoroutineDispatcher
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
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import javax.inject.Inject
import javax.inject.Named
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt


enum class ChartPeriod(val weeks: Int, val label: String) {
    LAST_4_WEEKS(4, "4 weeks"), LAST_3_MONTHS(12, "3 months"), LAST_YEAR(52, "1 year")
}
// Hjælpeklasse for at samle data

data class MuscleHeatmapEntry(
    val muscleGroup: MuscleGroup, val hardSets: Int, val weeklyTarget: Int
)
enum class ReadinessTone { ERROR, WARN, GOOD, NEUTRAL }
enum class ReadinessIcon { TREND_UP, TREND_DOWN, TREND_FLAT, SPEED }
data class ReadinessVerdict(
    val tone: ReadinessTone,
    val icon: ReadinessIcon,
    val headline: String,   // short — the status strip (the scanned-first dom word)
    val detail: String      // long  — the coach prose box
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
    val readinessVerdict: ReadinessVerdict = ReadinessVerdict(
        tone = ReadinessTone.NEUTRAL,
        icon = ReadinessIcon.TREND_FLAT,
        headline = "STABLE — maintain the block",
        detail = "Not enough data yet — keep logging ~2 weeks on this lift."
    ),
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
    val formGapReliable: Boolean = true,
    val inHighVolumeBlock: Boolean = false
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
private const val RPE_COMPLIANCE_TRAILING_SESSIONS = 8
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
    private val workoutRepository: WorkoutRepository,
    private val exerciseRepository: ExerciseRepository,
    private val targetRepository: MuscleGroupTargetRepository,
    private val trainingProgramRepository: TrainingProgramRepository,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
    @Named("default_dispatcher") private val defaultDispatcher: CoroutineDispatcher,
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
                    }.flowOn(defaultDispatcher)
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

    @SuppressLint("SuspiciousIndentation")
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

            // P1: compliance over the TRAILING N surviving sessions, not the whole plot
            // window. Whole-window punished 1y forever (48 points, ~12 with RPE = 24% < 50%
            // -> KPI greyed + "unreliable" note) even though the lifter's CURRENT form is
            // RPE-measured. Trailing answers the honest question "are you logging RPE now?":
            // if the last 8 trained sessions carry RPE, the moment is reliable regardless of
            // RPE-less history. anchored is chronological over surviving sessions, so
            // takeLast is the most recent trained (non-light-day-hidden) sessions.

            val trailing = anchored.takeLast(RPE_COMPLIANCE_TRAILING_SESSIONS)
            val rpeCompliancePercent: Int? =
                if (trailing.isNotEmpty())
                    (trailing.count { it.first.hasRpe } * 100) / trailing.size else null

            val xs = mutableListOf<Float>()
            val ys = mutableListOf<Float>()
                if (isYearly) {
                    // OFFBYONE fix: plot on month-indices relative to startDate — the SAME x-space
                    // the screen's FatigueCard axis + valueFormatter use (x -> startDate.plusMonths(x)).
                    // The old (11 - i) scheme pinned x=0 to "11 months before now", but the screen pins
                    // x=0 to startDate = now.minusWeeks(52).withDayOfMonth(1); the mismatch shifted every
                    // yearly Form Gap label by one month (a spike you read as "J" was really the prior
                    // month). monthCount mirrors the screen's getMaxX edge (now.withDayOfMonth(1)) so the
                    // right axis tick and the last plotted month agree. worst-per-month aggregation kept.
                    val monthCount = ChronoUnit.MONTHS.between(
                        startDate, LocalDate.now().withDayOfMonth(1)
                    ).toInt()
                    val monthlyWorst = anchored
                        .filter { (pt, _) -> !pt.date.isBefore(startDate) }
                        .groupBy { (pt, _) -> ChronoUnit.MONTHS.between(startDate, pt.date).toInt() }
                        .mapValues { (_, pts) -> pts.maxOf { it.second } }
                    for (m in 0..monthCount) {
                        monthlyWorst[m]?.let { v -> xs.add(m.toFloat()); ys.add(v) }
                    }
                } else {
                // Raw trend-deviation — same signal the yearly branch already plots.
                // A real dip now reaches the 3%/7% thresholds in the session it happens,
                // instead of being attenuated ~88% by the removed deviation-EMA.
                anchored.filter { (pt, _) -> !pt.date.isBefore(startDate) }
                    .forEach { (point, rawGap) ->
                        val dayIndex = ChronoUnit.DAYS.between(startDate, point.date).toFloat()
                        if (dayIndex in 0f..periodDays) { xs.add(dayIndex); ys.add(rawGap) }
                    }
            }
            FatiguePlotData(xs, ys, hasData = ys.isNotEmpty(), rpeCompliancePercent = rpeCompliancePercent)
        }.flowOn(defaultDispatcher).onEach { plotData ->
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
                }.flowOn(defaultDispatcher)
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
                    val frequencies = withContext(ioDispatcher) {
                        analyticsRepository.getExercisesUsedInPeriod(start, end)
                    }
                    emit(all to frequencies)
                }
            }.onEach { (all, frequencies) ->
                val freqMap = frequencies.toMap()
                val enriched = all.map { it.copy(sessionCount = freqMap[it.id] ?: 0) }
                    .sortedByDescending { it.sessionCount }

                val current = _selectedExercise.value
                val newSelection = current?.takeIf { id -> enriched.any { it.id == id } }
                    ?: enriched.firstOrNull()?.id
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
                    .flowOn(ioDispatcher)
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
            withContext(ioDispatcher) {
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

                val isHighVolume = comparison.previousVolume > 0 &&
                        comparison.currentVolume > (comparison.previousVolume * 1.2)
                // R1 SSOT: compute the contextual flag ONCE here and feed both the
                // coach text and the KPI state. The tile + badge read it back from
                // kpiData, so the three consumers can no longer disagree on whether
                // a negative 1RM in a volume block is an alarm or an artefact.
                val inHighVolumeBlock =
                    _activeBlockType.value == BlockType.ACCUMULATION && isHighVolume
                val verdict = computeReadinessVerdict(
                    stagnation = stagnation,
                    volumeChange = comparison.volumeChange,
                    isHighVolume = isHighVolume,
                    inHighVolumeBlock = inHighVolumeBlock,
                    oneRMChangeKg = comparison.oneRMChange.toFloat(),
                    weeks = period.weeks
                )
                _kpiData.update { current ->
                    current.copy(
                        volumeChangePercent = comparison.volumeChange,
                        oneRMChangeKg = comparison.oneRMChange,
                        workoutCount = comparison.currentWorkouts,
                        baselineWeeks = period.weeks,
                        inHighVolumeBlock = inHighVolumeBlock
                    )
                }

                _uiState.update {
                    it.copy(stagnationStatus = stagnation, readinessVerdict = verdict)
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


    // Før: hele private fun generateMotivationalText(...) { ... } (streng-returnerende when)
// Efter: one when emits BOTH strings + tone + icon. Conditions mirror the shipped
// coach wording verbatim (volumeChange > 10, isHighVolume, inHighVolumeBlock) so the
// colors now FOLLOW the coach text instead of being a parallel, drifting `when`.
// "hold the line" / "block is working" / "deload recommended" are reused as the
// short headline where possible, so strip and prose agree on the dom word.
    private fun computeReadinessVerdict(
        stagnation: StagnationStatus,
        volumeChange: Float,
        isHighVolume: Boolean,
        inHighVolumeBlock: Boolean,
        oneRMChangeKg: Float,
        weeks: Int
    ): ReadinessVerdict {
        val kg = String.format(Locale.US, "%+.1f", oneRMChangeKg) + "kg"
        val vol = String.format(Locale.US, "%+.0f", volumeChange) + "%"
        return when (stagnation) {
            StagnationStatus.PROGRESSING ->
                if (volumeChange > 10) ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.SPEED,
                    "PROGRESSING — hold the line",
                    "1RM $kg over ${weeks}w on high volume ($vol). Hold the line."
                ) else ReadinessVerdict(
                    ReadinessTone.GOOD, ReadinessIcon.TREND_UP,
                    "PROGRESSING — block is working",
                    "1RM $kg over ${weeks}w ($vol volume). Block is working."
                )
            StagnationStatus.PLATEAU ->
                if (isHighVolume) ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.TREND_FLAT,
                    "PLATEAU — hold or adjust",
                    "1RM flat ($kg) despite $vol volume. Consider a deload."
                ) else ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.TREND_FLAT,
                    "PLATEAU — hold or adjust",
                    "1RM flat ($kg) over ${weeks}w. Add volume or refine technique."
                )
            StagnationStatus.SLOWING ->
                if (inHighVolumeBlock) ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.SPEED,
                    "SLOWING — expected in volume block",
                    "1RM $kg over ${weeks}w ($vol volume) — slowing is expected in a high-volume block. Hold unless fatigue stays high after a deload."
                ) else ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.SPEED,
                    "SLOWING — check recovery",
                    "1RM $kg over ${weeks}w ($vol volume) — progress slowing. Check sleep / stress."
                )
            StagnationStatus.REGRESSING ->
                if (inHighVolumeBlock) ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.SPEED,
                    "REGRESSING — transient, deload to restore",
                    "1RM $kg over ${weeks}w with high fatigue — a transient dip is common late-accumulation. A deload week should restore it."
                ) else ReadinessVerdict(
                    ReadinessTone.ERROR, ReadinessIcon.TREND_DOWN,
                    "REGRESSING — deload recommended",
                    "1RM $kg over ${weeks}w with high fatigue. Deload recommended."
                )
            StagnationStatus.NO_DATA, StagnationStatus.INSUFFICIENT_DATA ->
                ReadinessVerdict(
                    ReadinessTone.NEUTRAL, ReadinessIcon.TREND_FLAT,
                    "BASELINE — keep logging",
                    "Not enough data yet — keep logging ~2 weeks on this lift."
                )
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

