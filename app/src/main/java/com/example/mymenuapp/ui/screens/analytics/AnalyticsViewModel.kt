package com.example.mymenuapp.ui.screens.analytics

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.repository.WorkoutRepository
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.computeEffectiveTarget
import com.example.mymenuapp.data.models.getDefaultTarget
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
import com.example.mymenuapp.domain.BlockLift
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.PrCalculator
import com.example.mymenuapp.domain.FormGapCalculator
import com.example.mymenuapp.domain.OneRmTrend
import com.example.mymenuapp.domain.OneRmTrendCalculator
import com.example.mymenuapp.domain.ReadinessAdvisor
import com.example.mymenuapp.domain.ReadinessTrendCalculator
import com.example.mymenuapp.domain.RelativeStrengthCalculator
import com.example.mymenuapp.domain.RelativeStrengthTrend
import com.example.mymenuapp.domain.RotationCalculator
import com.example.mymenuapp.domain.RotationWindow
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
import java.util.Locale
import javax.inject.Inject
import javax.inject.Named
import kotlin.coroutines.cancellation.CancellationException


enum class ChartPeriod(val weeks: Int, val label: String) {
    LAST_4_WEEKS(4, "4 weeks"), LAST_3_MONTHS(12, "3 months"), LAST_YEAR(52, "1 year")
}
// Hjælpeklasse for at samle data

data class MuscleHeatmapEntry(
    val muscleGroup: MuscleGroup,
    val hardSets: Int,
    /** The weekly target scaled onto the current rotation — 14/week over 8 days is 16. */
    val weeklyTarget: Int,
    /**
     * The same muscle in the previous COMPLETE rotation. Null when no earlier rotation has
     * finished; 0 means it finished and this muscle was not trained in it. The two must not
     * render alike.
     */
    val previousHardSets: Int? = null
)

/** How far into the rotation the heatmap's running count has got. */
data class RotationInfo(
    val lengthDays: Int = 7,
    val dayInRotation: Int = 1,
    /**
     * False when the rotation boundary could not be inferred from the logged sessions and a
     * rolling window was used instead. The screen says so rather than implying precision.
     */
    val anchored: Boolean = false,
    val hasPreviousRotation: Boolean = false
)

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
    val selectedPeriod: ChartPeriod = ChartPeriod.LAST_4_WEEKS,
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
    /**
     * PR-04. One statement about the whole block, or null — no active program, or no lift with a
     * baseline, means no line at all. [readinessVerdict] is about the SELECTED lift; since BTB-01
     * the two sit on different tabs, which is what keeps them from reading as one claim.
     */
    val blockOutcome: String? = null,
    /**
     * PR-14. The lifts [blockOutcome] counted as flat or down, by name and worst first — empty
     * when every judged lift is progressing. The verdict used to compute this pairing and discard
     * it, so the lifter was told one lift was down and had to go find which.
     */
    val blockLifts: List<BlockLift> = emptyList(),
    val errorMessage: String? = null,
    val historicalPR: Double? = null,
    // Most recent plotted e1RM point — the right end of the Strength scatter. Paired with
    // historicalPR it gives the screen "x kg from PR" without a second query.
    val latestOneRM: Float? = null,
    val readinessChannels: ReadinessChannels = ReadinessChannels(),
    /** Whole-body RPE adherence over the period, against the equally long period before it. */
    val rpeAdherence: RpeAdherenceTrend = RpeAdherenceTrend(null, null),
    val frequency: TrainingFrequency? = null,
    /**
     * OC-03. Mean session length over the period, with the share of sessions it rests on — null
     * when the period holds no completed session at all.
     */
    val sessionDuration: SessionDuration? = null,
    /** Actual rep PRs for pinned key lifts shown in the OverallCard. */
    val keyLiftPrs: List<ActualRepPr> = emptyList(),
    val isKeyLiftPickerVisible: Boolean = false,
    val pinnedKeyLiftIds: Set<Long> = emptySet(),
    /** B6: the sessions behind the strength curve, newest first. Exercise-scoped. */
    val exerciseSessions: List<Session1RMPoint> = emptyList(),
    /**
     * PR-07. The whole result, not extracted counts: the card has to build one Vico line per
     * segment, and a count kept beside the series it describes is rule 12's trap.
     */
    val relativeStrength: RelativeStrengthTrend = RelativeStrengthTrend()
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

/**
 * One line of the PR card: what was beaten, when, and with what.
 *
 * The name is resolved here rather than in `PrCalculator` so the calculator stays a pure
 * function over ids — the same split the three chart calculators use.
 */
data class PrRow(
    /**
     * A3: carried so the row can open the lift it names. The card used to hold only the name,
     * which reads fine and cannot be navigated from — selecting that lift on the Exercise tab
     * meant swiping back and finding the name again in a picker.
     */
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
    /**
     * True in a deload block, where a volume drop is the plan rather than a loss. The flag
     * already existed inside `loadInsights` to keep the verdict from recommending a deload to
     * someone already deloading; it is carried here so the Vol tile can stop colouring a
     * planned drop as a warning.
     */
    val expectedVolumeDrop: Boolean = false,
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

/**
 * The relative-strength chart's two models, in layer order: kilos first, then the ratio.
 *
 * Written once because the screenshot golden emits the same series. Two copies would let the
 * golden go on passing while production drew something else — rule 12.
 */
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
    private val blockOutcomeLoader: BlockOutcomeLoader,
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

    /**
     * Every PR in the lifter's history, computed once.
     *
     * Once, and not per period: a record is decided against all of history, so the expensive
     * part does not change when the period chips do. Narrowing by period happens in
     * `PrCalculator.recent`, over this list.
     */
    private val _allPrs = MutableStateFlow<List<PrCalculator.PrEvent>>(emptyList())
    /**
     * Bumped on resume so the rotation is recomputed against the real date. Replaces the old
     * Monday-anchored week start: a calendar week is the wrong window for any rotation that is
     * not seven days long. See RotationCalculator.
     */
    private val _today = MutableStateFlow(LocalDate.now())
    private val _muscleTargets = MutableStateFlow<Map<MuscleGroup, Int>>(emptyMap())
    private val _activeBlockType = MutableStateFlow<BlockType?>(null)

    /**
     * PR-04. Set by the same collector as [_activeBlockType], off the same program flow, so the
     * block outcome costs no extra lookup of the active program — only its slots.
     */
    private val _activeProgramId = MutableStateFlow<Long?>(null)

    /**
     * The verdict's copy of what the readiness card plots. Not in `_kpiData`: nothing on screen
     * shows it, and the two flags exist only to reach [ReadinessAdvisor].
     */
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
                val targets = MuscleGroup.entries.associateWith { muscle ->
                    computeEffectiveTarget(muscle, baselineMap[muscle], multiplier)
                }
                Triple(blockType, targets, program?.id)
            }.collect { (blockType, effectiveTargets, programId) ->
                _activeBlockType.value = blockType
                _muscleTargets.value = effectiveTargets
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
                    // No else. An empty `lineSeries { }` is not "clear the chart" — Vico's
                    // LineCartesianLayerModel requires at least one series and throws
                    // IllegalArgumentException from the producer's own coroutine, which is
                    // unhandled and kills the app. Measured on device 2026-08-14: switching to a
                    // lift with no data crashed IronLog from the Analytics screen. The card
                    // renders EmptyChartPlaceholder in this branch and never composes a host, so
                    // there is nothing subscribed that a transaction could serve.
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

    /**
     * PR-07: bodyweight in kg and e1RM/bodyweight for the selected lift, in one x-space.
     *
     * Reads the same `getSession1RMProgression` the Strength card does, so the two curves cannot
     * disagree about which sessions exist. The weigh-in query reaches [MAX_GAP_DAYS] back before
     * the window, so a session at the left edge can still sit between two measurements.
     */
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

    /**
     * Feeds the Form Gap KPI tile and the verdict. No chart since the card was removed
     * 2026-08-14 — the flow stayed because `_kpiData` is what `verdictFor` reads.
     */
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

    /**
     * Deliberately keyed on the PERIOD ONLY, not the selected exercise. Sleep, life stress and
     * how hard a session felt are properties of the day, not of whichever lift is picked at the
     * top — which is why this card belongs under the whole-body heading and not with the
     * per-lift charts.
     *
     * Feeds the verdict as well as the chart, from the SAME fetch. A second query would let the
     * graph and the verdict disagree about the sessions they are both describing.
     */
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

    /**
     * Whole-body RPE adherence, period-scoped — like [setupReadinessFlow] and unlike the four
     * per-lift charts.
     *
     * How closely you hit the RPE you programmed is a property of how you trained, not of which
     * lift is selected. It also could not be looked up anywhere in the app before this: the only
     * place the figure existed over more than one session was inside the AI export.
     *
     * Fetches BOTH windows in one query and splits in the calculator. Two queries with two
     * separately computed start dates is how a boundary ends up defined twice.
     */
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
                    RpeAdherenceCalculator.trend(
                        samples = samples,
                        currentStart = start,
                        today = today
                    )
                }
        }.flowOn(defaultDispatcher).onEach { trend ->
            _uiState.update { it.copy(rpeAdherence = trend) }
        }.launchIn(viewModelScope)
    }

    /**
     * Sessions per week and rest days per week over the period. Whole body.
     *
     * Ends at today, not at the period's nominal end: days that have not happened yet are not
     * rest days, and counting them as such made every in-progress window look like a deload.
     */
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

    /**
     * OC-03. Mean session length over the same window [setupFrequencyFlow] counts sessions in.
     *
     * Same `_selectedPeriod`/`_today` pair and the same `windowStart`, deliberately: the two rows
     * sit on one card and state counts over the same days, so a second definition of the window
     * would put two different denominators one line apart. Kept as its own flow rather than folded
     * into the frequency one — the frequency query groups by day and this one needs a row per
     * session, and combining them would mean one query serving two shapes.
     */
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
            trainingProgramRepository.getActiveProgramFlow()
        ) { pinnedIds, program ->
            pinnedIds to program
        }.flatMapLatest { (pinnedIds, program) ->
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

                val prs = ActualRepPrCalculator.calculateAll(rawSets)
                val prMap = prs.associateBy { it.exerciseId }
                val orderedPrs = targetIds.mapNotNull { prMap[it] }

                emit(orderedPrs to targetIds)
            }
        }.flowOn(ioDispatcher).onEach { (prs, activeIds) ->
            _uiState.update {
                it.copy(
                    keyLiftPrs = prs,
                    pinnedKeyLiftIds = activeIds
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
            val bests = runCatching { analyticsRepository.getSetRowsForPrs() }
                .getOrDefault(emptyList())
            _allPrs.value = PrCalculator.findPrs(bests)
        }
    }

    /**
     * The card's rows: recent PRs, named, following the period chips like every other card.
     *
     * Waits on `_allExercises` for the same reason `setupExerciseFilterFlow` does — a PR whose
     * exercise name has not loaded yet would render as an id.
     */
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
                // The whole library, not `filter { sessionCount > 0 }`. Filtering by the selected
                // period made the count on the row change (26 / 43 / 62) as the period changed,
                // and — the real cost — it made a lift you trained six weeks ago unselectable on
                // the 4-week view, with nothing on screen saying why. The sheet marks the ones
                // with no data in the period instead of hiding them; it has a search field, so
                // the longer list costs nothing to navigate.
                _uiState.update {
                    it.copy(availableExercises = enriched, selectedExerciseId = newSelection)
                }
            }.launchIn(viewModelScope)
    }


    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupMuscleHeatmapFlow() {
        // What has been taken SO FAR in the rotation currently running — a running count, not a
        // rate. It is naturally low early in a rotation, which is why the screen shows how far
        // in you are and compares against the previous COMPLETE rotation rather than pretending
        // to know what "on pace" means. Volume is not evenly spread inside a rotation: all the
        // chest work might sit on day 2, so a pace-adjusted target would look precise and be
        // invented.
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
            currentStats, previousStats, _muscleTargets, rotationWindow
        ) { muscleStats, previousRotation, targets, window ->
            RotationHeatmapInputs(muscleStats, previousRotation, targets, window)
        }.onEach { (muscleStats, previousRotation, targets, window) ->
                val thisRotation = muscleStats.associate { it.muscleGroup to it.hardSets }
                val lastRotation = previousRotation.associate { it.muscleGroup to it.hardSets }
                // Union of both rotations, not just this one. A muscle that went from 12 hard
                // sets to zero drops out of muscleStats entirely, and silently vanishing is the
                // worst possible rendering of the one regression the lifter most needs to see.
                // Guarded on a non-empty rotation ON PURPOSE: on day one the union would turn a
                // clean "nothing logged yet" placeholder into ten zero rows all marked down.
                val orderedMuscles = if (muscleStats.isEmpty()) emptyList() else
                    muscleStats.map { it.muscleGroup } +
                            previousRotation.map { it.muscleGroup }
                                .filterNot { thisRotation.containsKey(it) }
                val entries = orderedMuscles.map { muscle ->
                    val weekly = targets[muscle] ?: getDefaultTarget(muscle)
                    MuscleHeatmapEntry(
                        muscleGroup = muscle,
                        hardSets = thisRotation[muscle] ?: 0,
                        // The weekly target expressed over this rotation. Without this, every
                        // rotation longer than a week reads as overtraining and every shorter
                        // one as slacking.
                        weeklyTarget = RotationCalculator.scaleWeeklyTarget(
                            weeklyTarget = weekly,
                            lengthDays = window.lengthDays
                        ),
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
        val targets: Map<MuscleGroup, Int>,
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

        // Wellness lands the same way and for the same reason: the readiness flow finishes
        // independently, so the first pass would otherwise judge before the answers arrived.
        // PR-04: the program id is an INPUT, not a `.value` read like `_activeBlockType`. The
        // collector that sets it starts after this flow does, so reading it would leave the block
        // line absent on a cold start until the lifter happened to change a chip.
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


                // ONE reading feeds the word, the prose and the two delta tiles. It used to be
                // three sources: the word came from detectStagnation (mean e1RM over its own
                // windows), the kilos from comparison (PEAK e1RM), and the volume percent from a
                // third computation again — so none of the verdict's inputs was a number the
                // card displayed. That is how "PROGRESSING" ended up over "-8.1kg".
                //
                // The INSUFFICIENT_DATA fallback to comparison.stagnationLevel is gone with it:
                // it silently switched statistic in exactly the state where the data is thinnest.
                // A reading without a baseline now shows BASELINE and "—", which is the truth.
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
                // R1 SSOT: compute the contextual flag ONCE here and feed both the
                // coach text and the KPI state. The tile + badge read it back from
                // kpiData, so the three consumers can no longer disagree on whether
                // a negative 1RM in a volume block is an alarm or an artefact.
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

                val block = blockOutcomeLoader.load(inputs.programId, period.weeks, inDeload)
                _uiState.update {
                    it.copy(
                        stagnationStatus = stagnation,
                        readinessVerdict = verdict,
                        blockOutcome = block.line,
                        blockLifts = block.lifts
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
        /**
         * Eight rows. The card is a glance at what was beaten lately, not a record book — past
         * about this many the list stops being readable at arm's length in a gym.
         */
        const val PR_CARD_LIMIT = 8
    }
}