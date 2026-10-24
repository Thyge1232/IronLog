package com.example.mymenuapp.ui.screens.analytics

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.repository.WorkoutRepository
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.computeEffectiveTarget
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.MuscleVolumeStats
import com.example.mymenuapp.data.repository.StagnationStatus
import com.example.mymenuapp.data.repository.StagnationTrigger
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.ActualRepPr
import com.example.mymenuapp.domain.ActualRepPrCalculator
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.BlockVerdict
import com.example.mymenuapp.domain.BlockVerdictCalculator
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.PrCalculator
import com.example.mymenuapp.domain.FormGapCalculator
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.domain.OneRMCalculator
import com.example.mymenuapp.domain.OneRmTrend
import com.example.mymenuapp.domain.OneRmTrendCalculator
import com.example.mymenuapp.domain.ReadinessAdvisor
import com.example.mymenuapp.domain.ReadinessTrendCalculator
import com.example.mymenuapp.domain.RelativeStrengthCalculator
import com.example.mymenuapp.domain.RelativeStrengthTrend
import com.example.mymenuapp.domain.RotationCalculator
import com.example.mymenuapp.domain.RotationWindow
import com.example.mymenuapp.domain.volume.RotationFactor
import com.example.mymenuapp.domain.RpeAdherenceCalculator
import com.example.mymenuapp.domain.RpeAdherenceTrend
import com.example.mymenuapp.domain.Session1RMPoint
import com.example.mymenuapp.domain.SessionDuration
import com.example.mymenuapp.domain.SessionDurationCalculator
import com.example.mymenuapp.domain.TrainingFrequency
import com.example.mymenuapp.domain.TrainingFrequencyCalculator
import com.example.mymenuapp.domain.WellnessReading
import com.example.mymenuapp.domain.WellnessSignal
import com.example.mymenuapp.domain.ReadinessIcon
import com.example.mymenuapp.domain.ReadinessTone
import com.example.mymenuapp.domain.ReadinessVerdict
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.columnSeries
import com.patrykandpatrick.vico.core.cartesian.data.lineSeries
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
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
import javax.inject.Inject
import javax.inject.Named
import kotlin.coroutines.cancellation.CancellationException


enum class ChartPeriod(val weeks: Int, val label: String) {
    LAST_4_WEEKS(4, "4W"),
    LAST_12_WEEKS(12, "12W"),
    LAST_6_MONTHS(26, "6M"),
    LAST_YEAR(52, "1Y")
}

data class MuscleHeatmapEntry(
    val muscleGroup: MuscleGroup,
    val hardSets: Int,
    /** The weekly target scaled onto the current rotation — 14/week over 8 days is 16. */
    val weeklyTarget: Int,
    // Null = no earlier rotation finished; 0 = finished but untrained. Must not render alike.
    val previousHardSets: Int? = null
)

/** How far into the rotation the heatmap's running count has got. */
data class RotationInfo(
    val lengthDays: Int = 7,
    val dayInRotation: Int = 1,
    // False when the rotation boundary could not be inferred and a rolling window was used.
    val anchored: Boolean = false,
    val hasPreviousRotation: Boolean = false
)

/** One e1RM point per training day in the selected period, oldest first. */
data class KeyLiftE1rmTrend(val series: List<Float> = emptyList()) {
    val latest: Float get() = series.lastOrNull() ?: 0f
    val delta: Float get() = if (series.size >= 2) series.last() - series.first() else 0f
}

data class AnalyticsUiState(
    // #2: rå y-span for strength-plottet, så skærmen kan vælge pænt kg-step.
    val strengthYRange: Pair<Float, Float>? = null,
    // #15: seneste uge-tonnage > 0 til TalkBack-summary.
    val latestVolumeTonnage: Float? = null,
    // Højeste uge-tonnage i perioden. Samme rolle som strengthYRange ovenfor: skærmen skal kunne
    // udlede ÉT step som både range-provideren og label-placeren bruger. Udleder de hver sit,
    // plotter Vico i et interval placeren ikke kender, og labels lander uden for de runde tal.
    val volumeYMax: Float? = null,
    val isLoading: Boolean = false,
    val rotation: RotationInfo = RotationInfo(),
    val selectedExerciseId: Long? = null,
    val selectedPeriod: ChartPeriod = ChartPeriod.LAST_12_WEEKS,
    val availableExercises: List<ExerciseOption> = emptyList(),
    val recentPrs: List<PrRow> = emptyList(),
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
    val historicalPR: Double? = null,
    // Most recent plotted e1RM point — the right end of the Strength scatter. Paired with
    // historicalPR it gives the screen "x kg from PR" without a second query.
    val latestOneRM: Float? = null,
    val readinessChannels: ReadinessChannels = ReadinessChannels(),
    /** Whole-body RPE adherence over the period, against the equally long period before it. */
    val rpeAdherence: RpeAdherenceTrend = RpeAdherenceTrend(null, null),
    /** Completed sets in the period at or above HardSetConstants.RPE_THRESHOLD; null until loaded. */
    val hardSets: Int? = null,
    val frequency: TrainingFrequency? = null,
    // OC-03. Null when the period holds no completed session.
    val sessionDuration: SessionDuration? = null,
    /** Actual rep PRs for pinned key lifts. */
    val keyLiftPrs: List<ActualRepPr> = emptyList(),
    /** e1RM trend per key lift, keyed by exerciseId. Empty when the period holds no sets. */
    val keyLiftE1rm: Map<Long, KeyLiftE1rmTrend> = emptyMap(),
    val blockVerdict: BlockVerdict? = null,
    val isKeyLiftPickerVisible: Boolean = false,
    val pinnedKeyLiftIds: Set<Long> = emptySet(),
    /** B6: the sessions behind the strength curve, newest first. Exercise-scoped. */
    val exerciseSessions: List<Session1RMPoint> = emptyList(),
    // PR-07. Whole result, not extracted counts: a count beside its series is rule 12's trap.
    val relativeStrength: RelativeStrengthTrend = RelativeStrengthTrend()
)

// Drives legend and line colours, so a missing channel cannot take another one's colour.
data class ReadinessChannels(
    val fatigue: Boolean = false,
    val stress: Boolean = false,
    val sleep: Boolean = false
) {
    val hasAny: Boolean get() = fatigue || stress || sleep
}

// Name resolved here so PrCalculator stays a pure function over ids.
data class PrRow(
    // A3: carried so the row can open the lift it names.
    val exerciseId: Long,
    val exerciseName: String,
    val date: LocalDate,
    val weight: Double,
    val reps: Int,
    val gain: Double,
    /** The lift in bodyweights, when that session recorded one. */
    val bodyweightMultiple: Double?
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
    val inHighVolumeBlock: Boolean = false,
    // True in a deload block, where a volume drop is planned and not a warning.
    val expectedVolumeDrop: Boolean = false,
    // Same population as the muscle heatmap: missing RPE resolves to 8.0 (HardSetConstants).
    val intensityChangePercent: Float = 0f,
    // False without a previous period: the deltas are 0f and mean "unknown", not "flat".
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

internal fun weeklyVolumeSeries(
    startDate: LocalDate,
    today: LocalDate,
    dataMap: Map<LocalDate, Float>
): Pair<List<Float>, List<Float>> {
    val xs = mutableListOf<Float>()
    val ys = mutableListOf<Float>()
    var monday = startDate
    var idx = 0
    while (!monday.isAfter(today)) {
        xs.add((idx * 7).toFloat())
        ys.add(dataMap[monday] ?: 0f)
        monday = monday.plusWeeks(1)
        idx++
    }
    return xs to ys
}

// Kilos first, then the ratio. Shared with the screenshot golden: two copies would let the
// golden pass while production drifts (rule 12).
internal fun CartesianChartModelProducer.Transaction.relativeStrengthSeries(
    trend: RelativeStrengthTrend
) {
    lineSeries {
        if (trend.weighInX.isNotEmpty()) series(trend.weighInX, trend.weighInY)
        trend.bodyweightSegments.forEach { series(it.x, it.y) }
    }
    // A2: only when the card draws the ratio layer. Model count and layer count must match.
    if (trend.hasRatioLine) {
        lineSeries {
            trend.ratioSegments.forEach { series(it.x, it.y) }
        }
    }
}


@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val analyticsRepository: AnalyticsRepository,
    private val workoutRepository: WorkoutRepository,
    private val exerciseRepository: ExerciseRepository,
    private val targetRepository: MuscleGroupTargetRepository,
    private val trainingProgramRepository: TrainingProgramRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
    @Named("default_dispatcher") private val defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {


    private val _uiState = MutableStateFlow(AnalyticsUiState())
    val uiState: StateFlow<AnalyticsUiState> = _uiState.asStateFlow()

    val volumeModelProducer = CartesianChartModelProducer()
    val oneRMModelProducer = CartesianChartModelProducer()
    val readinessModelProducer = CartesianChartModelProducer()
    val relativeStrengthModelProducer = CartesianChartModelProducer()

    // Every chart derives its x from this: Monday for week periods, first-of-month for yearly.
    internal fun windowStart(period: ChartPeriod): LocalDate {
        val base = LocalDate.now().minusWeeks(period.weeks.toLong())
        return if (period.weeks >= 52) base.withDayOfMonth(1)
        else base.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }


    private val _selectedExercise = MutableStateFlow<Long?>(null)
    private val _selectedPeriod = MutableStateFlow(ChartPeriod.LAST_12_WEEKS)
    private val _kpiData = MutableStateFlow(AnalyticsKpiData())
    val kpiData: StateFlow<AnalyticsKpiData> = _kpiData.asStateFlow()
    private val _allExercises = MutableStateFlow<List<ExerciseOption>>(emptyList())

    // All-history PRs computed once; period narrowing happens in PrCalculator.recent.
    private val _allPrs = MutableStateFlow<List<PrCalculator.PrEvent>>(emptyList())
    // Bumped on resume so the rotation is recomputed against the real date (RotationCalculator).
    private val _today = MutableStateFlow(LocalDate.now())
    private data class TargetConfig(
        val baselines: Map<MuscleGroup, Int> = emptyMap(),
        val multiplier: Float = 1.0f
    )
    private val _targetConfig = MutableStateFlow(TargetConfig())
    private val _activeBlockType = MutableStateFlow<BlockType?>(null)

    // PR-04. Set by the same collector as _activeBlockType.
    private val _activeProgramId = MutableStateFlow<Long?>(null)

    // Verdict-only copy of the readiness data; feeds ReadinessAdvisor, not the screen.
    private val _wellness = MutableStateFlow(WellnessReading())

    /** Enough history to see the current rotation and the one before it, with room to spare. */
    private val rotationLookbackDays = 90L

    @OptIn(ExperimentalCoroutinesApi::class)
    private val rotationWindow: Flow<RotationWindow> =
        combine(trainingProgramRepository.getActiveProgramFlow(), _today) { program, today ->
            program to today
        }.flatMapLatest { (program, today) ->
            if (program == null) {
                // No active program: nothing defines a rotation, so fall back to a rolling week.
                flowOf(
                    RotationCalculator.resolve(
                        sessions = emptyList(),
                        trainingDays = 0,
                        restDaysPerRotation = -1,
                        today = today
                    )
                )
            } else {
                combine(
                    trainingProgramRepository.getWorkoutDaysForProgram(program.id),
                    analyticsRepository.getCompletedSessionDays(
                        programId = program.id,
                        since = today.minusDays(rotationLookbackDays)
                    )
                ) { days, sessions ->
                    // Both representations are handed over; RotationCalculator decides which
                    // one counts. Passing only the training-day count and the separate number
                    // would double the rest the day rest days become real days in the list.
                    RotationCalculator.resolve(
                        sessions = sessions,
                        trainingDays = days.count { !it.isRestDay },
                        restDaysPerRotation = program.restDaysPerRotation,
                        restDaysInList = days.count { it.isRestDay },
                        today = today
                    )
                }
            }
        }.distinctUntilChanged().flowOn(defaultDispatcher)


    init {
        loadAvailableExercises()
        loadPrs()
        setupPrFlow()
        setupExerciseFilterFlow()
        setupInsightsFlow()
        setupMuscleHeatmapFlow()
        setupVolumeChartFlow()
        setupOneRMChartFlow()
        setupRelativeStrengthFlow()
        setupFormGapFlow()
        setupReadinessFlow()
        setupRpeAdherenceFlow()
        setupFrequencyFlow()
        setupSessionDurationFlow()
        setupKeyLiftPrFlow()
        viewModelScope.launch {
            combine(
                targetRepository.getAllTargetsFlow(),
                trainingProgramRepository.getActiveProgramFlow()
            ) { baselineMap, program ->
                val blockType = program?.let { BlockType.fromString(it.blockType) }
                val multiplier = blockType
                    ?.weekConfig(program?.weekInBlock?.coerceAtLeast(1) ?: 1)
                    ?.volumeMultiplier ?: 1.0f
                Triple(blockType, TargetConfig(baselineMap, multiplier), program?.id)
            }.collect { (blockType, config, programId) ->
                _activeBlockType.value = blockType
                _targetConfig.value = config
                _activeProgramId.value = programId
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
                // R7: the measured single, not getActualPR. The dashed line states a 1RM max or it
                // is not drawn. This was getActualPR's last production caller — see R7's dead-code
                // note in the handoff before deleting it; its tests are R2's only guard.
                val measuredSingle = analyticsRepository.getMeasuredSingle(sel.exerciseId)

                analyticsRepository.getSession1RMProgression(sel.exerciseId, totalWeeks)
                    .map { points ->
                        OneRmTrendCalculator.compute(
                            points = points,
                            startDate = sel.startDate,
                            periodWeeks = sel.period.weeks,
                            measuredSingle = measuredSingle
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
                    }
                    // No else: an empty lineSeries {} throws in Vico's producer and crashes the app
                    // (measured 2026-08-14).
                _uiState.update {
                    it.copy(
                        hasOneRMData = plotData.hasData,
                        historicalPR = plotData.historicalPR,
                        latestOneRM = plotData.scatterY.lastOrNull(),
                        // B6. Comes off the same computation as the scatter rather than a second
                        // query, so the list cannot cover a different window than the curve it
                        // sits under — the failure mode rule 12 was written for.
                        exerciseSessions = plotData.sessions,
                        // #2: span inkl. trend + PR, så step-placeren dækker alt der plottes.
                        strengthYRange = if (plotData.hasData) {
                            val ys = plotData.scatterY + plotData.trendY +
                                    (plotData.historicalPR?.let { pr -> listOf(pr.toFloat()) } ?: emptyList())
                            val lo = ys.minOrNull(); val hi = ys.maxOrNull()
                            if (lo != null && hi != null) lo to hi else null
                        } else null
                    )
                }
            }
        }.launchIn(viewModelScope)
    }

    // PR-07. Same getSession1RMProgression as the Strength card; weigh-ins reach MAX_GAP_DAYS
    // before the window so a left-edge session can still sit between two measurements.
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupRelativeStrengthFlow() {
        val selectionFlow = combine(_selectedPeriod, _selectedExercise) { period, exId ->
            SelectionInfo(period, exId, windowStart(period))
        }.distinctUntilChanged()

        selectionFlow.flatMapLatest { sel ->
            if (sel.exerciseId == null) flowOf(RelativeStrengthTrend())
            else combine(
                // +1 week because windowStart snaps back to a Monday, up to six days earlier
                // than `period.weeks` alone implies.
                analyticsRepository.getSession1RMProgression(sel.exerciseId, sel.period.weeks + 1),
                analyticsRepository.getBodyweightInRange(
                    sel.startDate.minusDays(RelativeStrengthCalculator.MAX_GAP_DAYS),
                    LocalDate.now()
                )
            ) { points, weighIns ->
                RelativeStrengthCalculator.compute(
                    points = points,
                    weighIns = weighIns,
                    startDate = sel.startDate,
                    periodWeeks = sel.period.weeks
                )
            }.flowOn(defaultDispatcher)
        }.onEach { trend ->
            // Only when both layers have a series. `hasData` is that condition, defined once on
            // the trend so this and the card cannot disagree — see the three flows above for what
            // an empty partial does to the process.
            if (trend.hasData) {
                relativeStrengthModelProducer.runTransaction { relativeStrengthSeries(trend) }
            }
            _uiState.update { it.copy(relativeStrength = trend) }
        }.launchIn(viewModelScope)
    }

    // Feeds the Form Gap tile and the verdict (verdictFor reads _kpiData); no chart.
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupFormGapFlow() {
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
                // The calculator decides reliability; the ViewModel only forwards it. Both fields
                // feed `verdictFor` — `formGapReliable` plus the gap is what keeps a REGRESSING
                // lift with intact form off the deload branch.
                _kpiData.update {
                    it.copy(
                        fatiguePercent = plotData.ys.last(),
                        formGapReliable = plotData.reliable
                    )
                }
            } else {
                _kpiData.update { it.copy(fatiguePercent = 0f, formGapReliable = true) }
            }
        }.launchIn(viewModelScope)
    }

    // Keyed on PERIOD ONLY: readiness is a property of the day, not the lift.
    // Verdict and chart share the SAME fetch so they cannot disagree.
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupReadinessFlow() {
        _selectedPeriod.flatMapLatest { period ->
            val start = windowStart(period)
            val today = LocalDate.now()
            analyticsRepository.getSessionReadiness(start, today)
                .map { sessions ->
                    ReadinessTrendCalculator.compute(
                        sessions = sessions,
                        startDate = start,
                        periodWeeks = period.weeks
                    ) to WellnessSignal.compute(sessions, today)
                }
        }.flowOn(defaultDispatcher).onEach { (trend, wellness) ->
            _wellness.value = wellness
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
            }
            // No else, same reason as the other two: `trend.hasData` false means the card draws
            // a placeholder instead of a host, so an empty transaction serves nothing and throws.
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

    // Whole-body, period-scoped. Both windows in one query, split in the calculator,
    // so the boundary is defined once.
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupRpeAdherenceFlow() {
        _selectedPeriod.flatMapLatest { period ->
            val today = LocalDate.now()
            val start = windowStart(period)
            // The previous window is the same length again, so the fetch reaches back twice the
            // window plus one day — RpeAdherenceCalculator.trend re-derives the same boundary
            // from currentStart and today rather than being handed a second date to disagree with.
            val fetchFrom = start.minusDays(ChronoUnit.DAYS.between(start, today) + 1)
            analyticsRepository.getRpeSamples(fetchFrom, today)
                .map { samples ->
                    val trend = RpeAdherenceCalculator.trend(
                        samples = samples,
                        currentStart = start,
                        today = today
                    )
                    val hardSets = samples.count {
                        !it.date.isBefore(start) && HardSetConstants.isHardSet(it.actualRpe)
                    }
                    trend to hardSets
                }
        }.flowOn(defaultDispatcher).onEach { (trend, hardSets) ->
            _uiState.update { it.copy(rpeAdherence = trend, hardSets = hardSets) }
        }.launchIn(viewModelScope)
    }

    // Ends at today: days that have not happened are not rest days.
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupFrequencyFlow() {
        combine(_selectedPeriod, _today) { period, today -> period to today }
            .flatMapLatest { (period, today) ->
                val start = windowStart(period)
                analyticsRepository.getSessionsPerDay(start, today)
                    .map { byDay ->
                        TrainingFrequencyCalculator.compute(
                            sessionsByDay = byDay,
                            start = start,
                            today = today
                        )
                    }
            }.flowOn(defaultDispatcher).onEach { frequency ->
                _uiState.update { it.copy(frequency = frequency) }
            }.launchIn(viewModelScope)
    }

    // OC-03. Same _selectedPeriod/_today and windowStart as setupFrequencyFlow, so both rows
    // on the card share one denominator.
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupSessionDurationFlow() {
        combine(_selectedPeriod, _today) { period, today -> period to today }
            .flatMapLatest { (period, today) ->
                analyticsRepository.getSessionDurations(windowStart(period), today)
                    .map { durations -> SessionDurationCalculator.compute(durations) }
            }.flowOn(defaultDispatcher).onEach { duration ->
                _uiState.update { it.copy(sessionDuration = duration) }
            }.launchIn(viewModelScope)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupKeyLiftPrFlow() {
        combine(
            userPreferencesRepository.getPinnedKeyLiftIds(),
            trainingProgramRepository.getActiveProgramFlow(),
            _selectedPeriod
        ) { pinnedIds, program, period ->
            Triple(pinnedIds, program, period)
        }.flatMapLatest { (pinnedIds, program, period) ->
            flow {
                val targetIds = if (pinnedIds.isNotEmpty()) {
                    pinnedIds
                } else if (program != null) {
                    val daysWithSlots = trainingProgramRepository.getDaysWithSlotsForProgram(program.id).first()
                    val allSlots = daysWithSlots.flatMap { it.slots }
                    val mainLiftIds = allSlots.filter { slot ->
                        slot.progressionPreset?.let {
                            runCatching { ProgressionPreset.valueOf(it) }.getOrNull()
                        }?.let { ProgressionEngine.isMainLift(it, null) } == true
                    }.map { it.exerciseId }.distinct()

                    if (mainLiftIds.isNotEmpty()) {
                        mainLiftIds.toSet()
                    } else {
                        val firstSlotIds = allSlots.filter { it.orderIndex == 0 }.map { it.exerciseId }.distinct()
                        if (firstSlotIds.isNotEmpty()) firstSlotIds.toSet()
                        else allSlots.map { it.exerciseId }.distinct().toSet()
                    }
                } else {
                    emptySet()
                }

                val rawSets = if (targetIds.isNotEmpty()) {
                    analyticsRepository.getRawPrSetsForExercises(targetIds.toList())
                } else {
                    emptyList()
                }
                val blockSets = if (targetIds.isNotEmpty()) {
                    analyticsRepository.getBlockSetsForExercises(targetIds.toList())
                } else {
                    emptyList()
                }

                // Bedste faktiske løft i perioden, ikke all-time (docs/redesign/owner_decisions.md #14).
                val since = windowStart(period)
                val periodSets = rawSets.filter { !it.date.isBefore(since) }
                val prs = ActualRepPrCalculator.calculateAll(periodSets)
                val prMap = prs.associateBy { it.exerciseId }
                val orderedPrs = targetIds.mapNotNull { prMap[it] }
                val trends = orderedPrs.associate { pr ->
                    val daily = periodSets.filter { it.exerciseId == pr.exerciseId }
                        .groupBy { it.date }
                        .entries
                        .sortedBy { it.key }
                        .map { (_, sets) ->
                            sets.maxOf {
                                OneRMCalculator.estimate1RM(it.weight, it.reps, it.rpe).toFloat()
                            }
                        }
                    pr.exerciseId to KeyLiftE1rmTrend(daily)
                }

                emit(
                    KeyLiftSnapshot(
                        prs = orderedPrs,
                        activeIds = targetIds,
                        trends = trends,
                        blockVerdict = BlockVerdictCalculator.calculate(blockSets, targetIds)
                    )
                )
            }
        }.flowOn(ioDispatcher).onEach { snapshot ->
            _uiState.update {
                it.copy(
                    keyLiftPrs = snapshot.prs,
                    pinnedKeyLiftIds = snapshot.activeIds,
                    keyLiftE1rm = snapshot.trends,
                    blockVerdict = snapshot.blockVerdict
                )
            }
        }.launchIn(viewModelScope)
    }

    private data class KeyLiftSnapshot(
        val prs: List<ActualRepPr>,
        val activeIds: Set<Long>,
        val trends: Map<Long, KeyLiftE1rmTrend>,
        val blockVerdict: BlockVerdict?
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupVolumeChartFlow() {
        val selectionFlow = combine(
            _selectedPeriod, _selectedExercise, _today
        ) { period, exId, today ->
            SelectionInfo(period, exId, windowStart(period)) to today
        }.distinctUntilChanged()

        selectionFlow.flatMapLatest { (sel, today) ->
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
                        val (weekXs, weekYs) = weeklyVolumeSeries(sel.startDate, today, dataMap)
                        xs.addAll(weekXs)
                        ys.addAll(weekYs)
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
            _uiState.update {
                it.copy(
                    hasVolumeData = plot.hasData,
                    latestVolumeTonnage = plot.ys.lastOrNull { v -> v > 0f },  // #15
                    volumeYMax = plot.ys.maxOrNull()
                )
            }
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

    private fun loadPrs() {
        viewModelScope.launch {
            // A failure here must not take the screen with it: the PR card is the least
            // important thing on it, and every chart below loads independently.
            try {
                analyticsRepository.getBodyweightInRange(
                    LocalDate.of(2000, 1, 1),
                    LocalDate.now().plusDays(1)
                ).collect { weighIns ->
                    val bests = runCatching { analyticsRepository.getSetRowsForPrs() }
                        .getOrDefault(emptyList())
                    _allPrs.value = withContext(defaultDispatcher) {
                        PrCalculator.findPrs(bests, weighIns)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Analytics", "Failed to load PRs", e)
            }
        }
    }

    // Waits on _allExercises so a PR never renders with an unresolved name.
    private fun setupPrFlow() {
        combine(_allPrs, _selectedPeriod, _allExercises) { prs, period, exercises ->
            if (exercises.isEmpty()) return@combine emptyList()
            val names = exercises.associate { it.id to it.name }
            PrCalculator.recent(prs, since = windowStart(period), limit = PR_CARD_LIMIT)
                .mapNotNull { pr ->
                    // An exercise deleted from the library takes its records with it rather than
                    // showing a bare id.
                    names[pr.exerciseId]?.let { name ->
                        PrRow(
                            exerciseId = pr.exerciseId,
                            exerciseName = name,
                            date = pr.date,
                            weight = pr.weight,
                            reps = pr.reps,
                            gain = pr.gain,
                            bodyweightMultiple = pr.bodyweightMultiple
                        )
                    }
                }
        }.onEach { rows ->
            _uiState.update { it.copy(recentPrs = rows) }
        }.launchIn(viewModelScope)
    }

    private fun setupExerciseFilterFlow() {
        combine(_allExercises, _selectedPeriod) { all, period -> all to period }
            // Drop the empty seed emission: nothing to choose from, so nothing to publish.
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
                // Frequency first so the lifts actually being trained sit at the top, then name,
                // so the tail of untrained exercises is alphabetical rather than in whatever
                // order the library query returned.
                val enriched = all.map { it.copy(sessionCount = freqMap[it.id] ?: 0) }
                    .sortedWith(compareByDescending<ExerciseOption> { it.sessionCount }.thenBy { it.name })

                val current = _selectedExercise.value
                val newSelection = current?.takeIf { id -> enriched.any { it.id == id } }
                    ?: enriched.firstOrNull()?.id
                if (newSelection != _selectedExercise.value) {
                    _selectedExercise.value = newSelection
                }
                // Whole library, not filtered by period: a lift trained outside the period must stay selectable.
                _uiState.update {
                    it.copy(availableExercises = enriched, selectedExerciseId = newSelection)
                }
            }.launchIn(viewModelScope)
    }


    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupMuscleHeatmapFlow() {
        // Running count in the current rotation, compared against the previous COMPLETE rotation.
        // No pace-adjusted target: volume is not evenly spread inside a rotation.
        val currentStats = rotationWindow.flatMapLatest { window ->
            analyticsRepository.getMuscleVolume(window.currentStart, _today.value)
                .flowOn(ioDispatcher)
        }
        // The last rotation that actually finished. Null until a second one has begun — a
        // half-finished rotation is not a fair comparison for a half-finished rotation.
        val previousStats = rotationWindow.flatMapLatest { window ->
            val range = window.previousRange
            if (range == null) flowOf(emptyList())
            else analyticsRepository.getMuscleVolume(range.first, range.second)
                .flowOn(ioDispatcher)
        }
        combine(
            currentStats, previousStats, _targetConfig, rotationWindow
        ) { muscleStats, previousRotation, targetConfig, window ->
            RotationHeatmapInputs(muscleStats, previousRotation, targetConfig, window)
        }.onEach { (muscleStats, previousRotation, targetConfig, window) ->
                val thisRotation = muscleStats.associate { it.muscleGroup to it.hardSets }
                val lastRotation = previousRotation.associate { it.muscleGroup to it.hardSets }
                // Union of both rotations so a muscle that dropped to zero stays visible; guarded on a
                // non-empty rotation so day one shows the placeholder, not ten zero rows.
                val orderedMuscles = if (muscleStats.isEmpty()) emptyList() else
                    muscleStats.map { it.muscleGroup } +
                            previousRotation.map { it.muscleGroup }
                                .filterNot { thisRotation.containsKey(it) }
                val entries = orderedMuscles.map { muscle ->
                    val target = computeEffectiveTarget(
                        muscle = muscle,
                        baseline = targetConfig.baselines[muscle],
                        volumeMultiplier = targetConfig.multiplier,
                        rotationFactor = RotationFactor.of(window.lengthDays)
                    )
                    MuscleHeatmapEntry(
                        muscleGroup = muscle,
                        hardSets = thisRotation[muscle] ?: 0,
                        // The weekly target expressed over this rotation with single-step rounding.
                        weeklyTarget = target,
                        previousHardSets = window.previousRange?.let { lastRotation[muscle] ?: 0 }
                    )
                }
                _uiState.update {
                    it.copy(
                        muscleHeatmap = entries,
                        rotation = RotationInfo(
                            lengthDays = window.lengthDays,
                            dayInRotation = window.dayInRotation,
                            anchored = window.anchored,
                            hasPreviousRotation = window.previousRange != null
                        )
                    )
                }
            }.launchIn(viewModelScope)
    }

    private data class RotationHeatmapInputs(
        val current: List<MuscleVolumeStats>,
        val previous: List<MuscleVolumeStats>,
        val targetConfig: TargetConfig,
        val window: RotationWindow
    )

    fun refreshHeatmapWeek() {
        val now = LocalDate.now()
        if (_today.value != now) {
            _today.value = now
        }
    }


    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupInsightsFlow() {
        // Form Gap is a verdict input, so the verdict recomputes when it lands. Feedback-safe:
        // loadInsights never writes fatiguePercent or formGapReliable.
        val fatigueSignal = _kpiData
            .map { it.fatiguePercent to it.formGapReliable }
            .distinctUntilChanged()

        // Wellness and program id are INPUTS, not .value reads: their collectors start later and a
        // .value read would miss them on a cold start (PR-04).
        combine(
            _selectedPeriod, _selectedExercise, fatigueSignal, _wellness, _activeProgramId
        ) { period, exId, fatigue, wellness, programId ->
            InsightInputs(period, exId, fatigue.first, fatigue.second, wellness, programId)
        }.flatMapLatest { inputs ->
            flow {
                loadInsights(inputs)
                emit(Unit)
            }
        }.launchIn(viewModelScope)
    }

    private data class InsightInputs(
        val period: ChartPeriod,
        val exerciseId: Long?,
        val fatiguePercent: Float,
        val fatigueReliable: Boolean,
        val wellness: WellnessReading,
        val programId: Long?
    )

    private suspend fun loadInsights(inputs: InsightInputs) {
        val (period, exerciseId, fatiguePercent, fatigueReliable, wellness) = inputs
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


                // ONE reading feeds the word, the prose and both delta tiles, so the verdict matches the
                // displayed numbers. No baseline shows BASELINE and "—".
                val reading = exerciseId?.let { id ->
                    analyticsRepository.detectStagnation(
                        exerciseId = id,
                        weeks = period.weeks,
                        expectVolumeDrop = inDeload
                    )
                }

                val stagnation = reading?.status ?: StagnationStatus.NO_DATA
                // With an exercise selected these come from the reading. Without one (an empty
                // library — nothing else leaves it null) there is no per-exercise reading and the
                // all-exercise comparison is all there is; the verdict is NO_DATA there anyway.
                val volumeChange = reading?.volumeChangePercent ?: comparison.volumeChange
                val oneRMChangeKg = reading?.oneRMChangeKg ?: comparison.oneRMChange.toFloat()
                val hasBaseline = reading?.hasBaseline ?: comparison.hasPreviousBaseline

                // Was `currentVolume > previousVolume * 1.2` off the raw totals — a fourth
                // definition of "the volume moved". Same threshold, expressed in the percent the
                // screen prints, so the flag cannot disagree with the tile that shows it.
                val isHighVolume = hasBaseline && volumeChange > 20f
                // R1 SSOT: computed once; coach text, tile and badge all read this flag.
                val inHighVolumeBlock =
                    _activeBlockType.value == BlockType.ACCUMULATION && isHighVolume
                val verdict = computeReadinessVerdict(
                    stagnation = stagnation,
                    volumeChange = volumeChange,
                    isHighVolume = isHighVolume,
                    inHighVolumeBlock = inHighVolumeBlock,
                    oneRMChangeKg = oneRMChangeKg,
                    weeks = period.weeks,
                    fatiguePercent = fatiguePercent,
                    fatigueReliable = fatigueReliable,
                    trigger = reading?.trigger ?: StagnationTrigger.NONE,
                    wellnessElevated = wellness.elevated,
                    wellnessReliable = wellness.reliable
                )
                _kpiData.update { current ->
                    current.copy(
                        volumeChangePercent = volumeChange,
                        oneRMChangeKg = oneRMChangeKg,
                        workoutCount = comparison.currentWorkouts,
                        baselineWeeks = period.weeks,
                        inHighVolumeBlock = inHighVolumeBlock,
                        // A planned volume drop must not be coloured as a loss. The flag existed
                        // only inside this function; the tile could not see it.
                        expectedVolumeDrop = inDeload,
                        intensityChangePercent = comparison.intensityChange,
                        hasPreviousBaseline = hasBaseline
                    )
                }

                _uiState.update {
                    it.copy(
                        stagnationStatus = stagnation,
                        readinessVerdict = verdict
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


    // One when emits both strings + tone + icon; conditions mirror the coach wording so the
    // colours follow the text.
    private fun computeReadinessVerdict(
        stagnation: StagnationStatus,
        volumeChange: Float,
        isHighVolume: Boolean,
        inHighVolumeBlock: Boolean,
        oneRMChangeKg: Float,
        weeks: Int,
        fatiguePercent: Float,
        fatigueReliable: Boolean,
        trigger: StagnationTrigger,
        wellnessElevated: Boolean,
        wellnessReliable: Boolean
    ): ReadinessVerdict = ReadinessAdvisor.verdictFor(
        stagnation = stagnation,
        volumeChange = volumeChange,
        isHighVolume = isHighVolume,
        inHighVolumeBlock = inHighVolumeBlock,
        oneRMChangeKg = oneRMChangeKg,
        weeks = weeks,
        fatiguePercent = fatiguePercent,
        fatigueReliable = fatigueReliable,
        trigger = trigger,
        wellnessElevated = wellnessElevated,
        wellnessReliable = wellnessReliable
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

    fun toggleKeyLiftPicker(visible: Boolean) {
        _uiState.update { it.copy(isKeyLiftPickerVisible = visible) }
    }

    fun toggleKeyLiftPinned(exerciseId: Long, isPinned: Boolean) {
        viewModelScope.launch {
            val current = _uiState.value.pinnedKeyLiftIds
            val updated = if (isPinned) current + exerciseId else current - exerciseId
            userPreferencesRepository.savePinnedKeyLiftIds(updated)
        }
    }

    fun logBodyweight(weightKg: Double, date: LocalDate = LocalDate.now()) {
        viewModelScope.launch(ioDispatcher) {
            analyticsRepository.logBodyweight(date, weightKg)
        }
    }

    private companion object {
        // Past about eight rows the list stops being readable at arm's length.
        const val PR_CARD_LIMIT = 8
    }
}