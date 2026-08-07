package com.example.mymenuapp.ui.screens.analytics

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
import com.example.mymenuapp.domain.FormGapCalculator
import com.example.mymenuapp.domain.OneRmTrend
import com.example.mymenuapp.domain.OneRmTrendCalculator
import com.example.mymenuapp.domain.ReadinessAdvisor
import com.example.mymenuapp.domain.ReadinessTrendCalculator
import com.example.mymenuapp.domain.Session1RMPoint
import com.example.mymenuapp.domain.ReadinessIcon
import com.example.mymenuapp.domain.ReadinessTone
import com.example.mymenuapp.domain.ReadinessVerdict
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
import kotlinx.coroutines.flow.filter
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
    val muscleGroup: MuscleGroup,
    val hardSets: Int,
    val weeklyTarget: Int,
    // Same muscle, one week earlier. The live flow always supplies a number (absent from
    // last week's stats = 0 hard sets trained, which is a real answer, not a missing one).
    // Nullable only so the trend column can be left off in previews and tests.
    val previousHardSets: Int? = null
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
    // Most recent plotted e1RM point — the right end of the Strength scatter. Paired with
    // historicalPR it gives the screen "x kg from PR" without a second query.
    val latestOneRM: Float? = null,
    val formGapRpeCompliance: Int? = null,
    val readinessChannels: ReadinessChannels = ReadinessChannels()
)

/**
 * Which post-session survey questions the lifter actually answered in this window. Drives the
 * legend and the line colours, so a missing channel cannot silently take another one's colour.
 */
data class ReadinessChannels(
    val fatigue: Boolean = false,
    val stress: Boolean = false,
    val sleep: Boolean = false
) {
    val hasAny: Boolean get() = fatigue || stress || sleep
}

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
    val inHighVolumeBlock: Boolean = false,
    // Change in hard sets between the two compared periods. Same population as the muscle
    // heatmap: AnalyticsDao.highIntensitySets resolves a missing RPE to 8.0 exactly as
    // HardSetConstants.isHardSet does, so the RPE-less imported history counts as trained
    // work in both places instead of scoring zero in one of them.
    val intensityChangePercent: Float = 0f,
    /**
     * False when there is no previous period to compare against. All three delta figures are
     * 0f in that case, and "+0.0%" reads as "flat" when it means "cannot be known".
     */
    val hasPreviousBaseline: Boolean = true
)

private data class VolumePlotData(
    val xs: List<Float>,
    val ys: List<Float>,
    val hasData: Boolean,
    val weeks: Int,
    val startDate: LocalDate
)


sealed class AnalyticsEvent {
    data class SelectExercise(val exerciseId: Long) : AnalyticsEvent()
    data class SelectPeriod(val period: ChartPeriod) : AnalyticsEvent()
}

// The plot maths, its tuning constants and its result types now live in domain/ — see
// OneRmTrendCalculator and FormGapCalculator, which are unit-tested directly.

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
    val readinessModelProducer = CartesianChartModelProducer()

    /**
     * Left edge of the plotted window: Monday-aligned for week-based periods, first-of-month
     * for the yearly one. Every chart derives its x from this, so they must all derive it the
     * same way — this expression was already copied verbatim into three selection flows before
     * the readiness chart would have made it four.
     */
    private fun windowStart(period: ChartPeriod): LocalDate {
        val base = LocalDate.now().minusWeeks(period.weeks.toLong())
        return if (period.weeks >= 52) base.withDayOfMonth(1)
        else base.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }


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
        setupReadinessFlow()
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
            SelectionInfo(period, exId, windowStart(period))
        }.distinctUntilChanged()

        selectionFlow.flatMapLatest { sel ->
            if (sel.exerciseId == null) {
                flowOf(OneRmTrend(emptyList(), emptyList(), emptyList(), emptyList(), false))
            } else {
                // 26 extra weeks of history feed the calculator's EMA warm-up; they are not
                // plotted. See OneRmTrendCalculator.
                val totalWeeks = sel.period.weeks + 26
                val actualPR = analyticsRepository.getActualPR(sel.exerciseId)

                analyticsRepository.getSession1RMProgression(sel.exerciseId, totalWeeks)
                    .map { points ->
                        OneRmTrendCalculator.compute(
                            points = points,
                            startDate = sel.startDate,
                            periodWeeks = sel.period.weeks,
                            actualPR = actualPR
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
                            hasOneRMData = plotData.hasData,
                            historicalPR = plotData.historicalPR,
                            // scatterY is built in ascending x order in both branches, so the
                            // last element is the most recent session (or month peak, yearly).
                            latestOneRM = plotData.scatterY.lastOrNull()
                        )
                    }
                }
        }.launchIn(viewModelScope)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupFatigueChartFlow() {
        val selectionFlow = combine(_selectedPeriod, _selectedExercise) { period, exId ->
            SelectionInfo(period, exId, windowStart(period))
        }.distinctUntilChanged()

        selectionFlow.flatMapLatest { sel ->
            if (sel.exerciseId == null) flowOf(emptyList<Session1RMPoint>() to sel)
            // Full history ON PURPOSE: the trend EMA needs a long warm-up before the window.
            else analyticsRepository.getSession1RMProgressionFull(sel.exerciseId)
                .map { points -> points to sel }
        }.map { (points, sel) ->
            FormGapCalculator.compute(
                points = points,
                startDate = sel.startDate,
                periodWeeks = sel.period.weeks
            )
        }.flowOn(defaultDispatcher).onEach { plotData ->
            if (plotData.hasData) {
                val maxX = plotData.xs.maxOrNull() ?: 0f
                fatigueModelProducer.runTransaction {
                    lineSeries {
                        series(x = plotData.xs, y = plotData.ys)
                        val notable = FormGapCalculator.NOTABLE_GAP_PERCENT
                        val high = FormGapCalculator.HIGH_GAP_PERCENT
                        series(listOf(0f, maxX), listOf(notable, notable))
                        series(listOf(0f, maxX), listOf(high, high))
                    }
                }
                val comp = plotData.rpeCompliancePercent
                // ONE flag drives note + KPI tint + badge — no more note/tint disagreement.
                // The calculator decides reliability; the ViewModel only forwards it.
                _kpiData.update {
                    it.copy(
                        fatiguePercent = plotData.ys.last(),
                        formGapReliable = plotData.reliable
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

    /**
     * Deliberately keyed on the PERIOD ONLY, not the selected exercise. Sleep, life stress and
     * how hard a session felt are properties of the day, not of whichever lift is picked at the
     * top — which is why this card belongs under the whole-body heading and not with the
     * per-lift charts.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupReadinessFlow() {
        _selectedPeriod.flatMapLatest { period ->
            val start = windowStart(period)
            analyticsRepository.getSessionReadiness(start, LocalDate.now())
                .map { sessions ->
                    ReadinessTrendCalculator.compute(
                        sessions = sessions,
                        startDate = start,
                        periodWeeks = period.weeks
                    )
                }
        }.flowOn(defaultDispatcher).onEach { trend ->
            if (trend.hasData) {
                // Emitted in a fixed order, and the screen builds its line list from the same
                // channel flags — so a lifter who logs stress but skips sleep cannot end up
                // with the sleep colour drawn over their stress data.
                readinessModelProducer.runTransaction {
                    lineSeries {
                        if (trend.sessionFatigue.hasData)
                            series(trend.sessionFatigue.xs, trend.sessionFatigue.ys)
                        if (trend.lifeStress.hasData)
                            series(trend.lifeStress.xs, trend.lifeStress.ys)
                        if (trend.sleepDebt.hasData)
                            series(trend.sleepDebt.xs, trend.sleepDebt.ys)
                    }
                }
            } else {
                readinessModelProducer.runTransaction { lineSeries { } }
            }
            _uiState.update {
                it.copy(
                    readinessChannels = ReadinessChannels(
                        fatigue = trend.sessionFatigue.hasData,
                        stress = trend.lifeStress.hasData,
                        sleep = trend.sleepDebt.hasData
                    )
                )
            }
        }.launchIn(viewModelScope)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupVolumeChartFlow() {
        val selectionFlow = combine(
            _selectedPeriod, _selectedExercise
        ) { period, exId ->
            SelectionInfo(period, exId, windowStart(period))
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
        combine(_allExercises, _selectedPeriod) { all, period -> all to period }
            // _allExercises starts empty and is filled by loadAvailableExercises. If that read
            // outruns the 300 ms debounce, the empty seed emission gets through: the picker is
            // built from nothing, the selection resolves to null, and the whole screen then
            // re-resolves a moment later when the real list lands. There is nothing to choose
            // from in that state, so there is nothing to publish either.
            .filter { (all, _) -> all.isNotEmpty() }
            .debounce(300L)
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
        val thisWeekStats = _heatmapWeekStart.flatMapLatest { weekStart ->
            analyticsRepository.getMuscleVolume(weekStart, weekStart.plusDays(6))
                .flowOn(ioDispatcher)
        }
        // The same parameterised Flow, shifted one week back. A snapshot of "this week" alone
        // cannot answer the question the heatmap is actually asked — am I catching up on this
        // muscle or falling further behind — and reusing getMuscleVolume costs no new DAO query.
        val lastWeekStats = _heatmapWeekStart.flatMapLatest { weekStart ->
            val previousStart = weekStart.minusWeeks(1)
            analyticsRepository.getMuscleVolume(previousStart, previousStart.plusDays(6))
                .flowOn(ioDispatcher)
        }
        combine(
            thisWeekStats, lastWeekStats, _muscleTargets
        ) { muscleStats, previousStats, targets ->
            Triple(muscleStats, previousStats, targets)
        }.onEach { (muscleStats, previousStats, targets) ->
                val thisWeek = muscleStats.associate { it.muscleGroup to it.hardSets }
                val lastWeek = previousStats.associate { it.muscleGroup to it.hardSets }
                // Union of both weeks, not just this one. A muscle that went from 12 hard sets
                // to zero drops out of muscleStats entirely, and silently vanishing is the worst
                // possible rendering of the one regression the lifter most needs to see. Order
                // follows this week's volume ranking (getMuscleVolume sorts by volume desc);
                // muscles trained only last week are appended after it, as 0/target.
                // Guarded on a non-empty week ON PURPOSE: on a Monday morning the union would
                // otherwise turn a clean "nothing logged yet" placeholder into ten zero rows all
                // marked down-arrow, which reads as a collapse rather than as a week not started.
                val orderedMuscles = if (muscleStats.isEmpty()) emptyList() else
                    muscleStats.map { it.muscleGroup } +
                            previousStats.map { it.muscleGroup }
                                .filterNot { thisWeek.containsKey(it) }
                val entries = orderedMuscles.map { muscle ->
                    MuscleHeatmapEntry(
                        muscleGroup = muscle,
                        hardSets = thisWeek[muscle] ?: 0,
                        weeklyTarget = targets[muscle] ?: getDefaultTarget(muscle),
                        previousHardSets = lastWeek[muscle] ?: 0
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
        // The Form Gap is part of the input now, not just a neighbouring tile, so the verdict
        // has to recompute when it lands. The fatigue flow finishes independently of this one:
        // keyed on period and exercise alone, the first pass would read a fatigue of 0 and
        // conclude "form intact" before the gap had been measured at all.
        // Safe against feedback: loadInsights writes volume, 1RM, workouts, baseline, block and
        // intensity into _kpiData but never fatiguePercent or formGapReliable, so this
        // distinctUntilChanged cannot be retriggered by its own output.
        val fatigueSignal = _kpiData
            .map { it.fatiguePercent to it.formGapReliable }
            .distinctUntilChanged()

        combine(_selectedPeriod, _selectedExercise, fatigueSignal) { period, exId, fatigue ->
            Triple(period, exId, fatigue)
        }.flatMapLatest { (period, exId, fatigue) ->
            flow {
                loadInsights(period, exId, fatigue.first, fatigue.second)
                emit(Unit)
            }
        }.launchIn(viewModelScope)
    }

    private suspend fun loadInsights(
        period: ChartPeriod,
        exerciseId: Long?,
        fatiguePercent: Float,
        fatigueReliable: Boolean
    ) {
        try {
            withContext(ioDispatcher) {
                // A deload block is a planned volume drop. Without telling the repository, the
                // volume thresholds fire on their own and the screen recommends a deload to a
                // lifter who is already deloading.
                val inDeload = _activeBlockType.value == BlockType.DELOAD

                val comparison = if (exerciseId != null) {
                    analyticsRepository.comparePeriodsForExercise(
                        exerciseId = exerciseId,
                        currentWeeks = period.weeks,
                        previousWeeks = period.weeks,
                        expectVolumeDrop = inDeload
                    )
                } else {
                    analyticsRepository.comparePeriods(
                        currentWeeks = period.weeks,
                        previousWeeks = period.weeks,
                        expectVolumeDrop = inDeload
                    )
                }


                val stagnation = exerciseId?.let { id ->
                    val detected = analyticsRepository.detectStagnation(
                        exerciseId = id,
                        weeks = period.weeks,
                        expectVolumeDrop = inDeload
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
                    weeks = period.weeks,
                    fatiguePercent = fatiguePercent,
                    fatigueReliable = fatigueReliable
                )
                _kpiData.update { current ->
                    current.copy(
                        volumeChangePercent = comparison.volumeChange,
                        oneRMChangeKg = comparison.oneRMChange,
                        workoutCount = comparison.currentWorkouts,
                        baselineWeeks = period.weeks,
                        inHighVolumeBlock = inHighVolumeBlock,
                        intensityChangePercent = comparison.intensityChange,
                        hasPreviousBaseline = comparison.hasPreviousBaseline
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
        weeks: Int,
        fatiguePercent: Float,
        fatigueReliable: Boolean
    ): ReadinessVerdict = ReadinessAdvisor.verdictFor(
        stagnation = stagnation,
        volumeChange = volumeChange,
        isHighVolume = isHighVolume,
        inHighVolumeBlock = inHighVolumeBlock,
        oneRMChangeKg = oneRMChangeKg,
        weeks = weeks,
        fatiguePercent = fatiguePercent,
        fatigueReliable = fatigueReliable
    )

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

