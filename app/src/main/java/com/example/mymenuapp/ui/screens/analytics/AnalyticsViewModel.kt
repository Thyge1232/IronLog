package com.example.mymenuapp.ui.screens.analytics

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.computeEffectiveTarget
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.ActualRepPr
import com.example.mymenuapp.domain.ActualRepPrCalculator
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.BodyweightReading
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.domain.OneRMCalculator
import com.example.mymenuapp.domain.PrCalculator
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.RelativeStrengthCalculator
import com.example.mymenuapp.domain.RelativeStrengthTrend
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.TrainingFrequency
import com.example.mymenuapp.domain.TrainingFrequencyCalculator
import com.example.mymenuapp.domain.ai.E1rmTrendCalculator
import com.example.mymenuapp.domain.volume.RotationFactor
import com.example.mymenuapp.domain.volume.VolumeRowStatus
import com.example.mymenuapp.domain.volume.VolumeTolerance
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Named



enum class ChartPeriod(val weeks: Int, val label: String) {
    LAST_4_WEEKS(4, "4W"),
    LAST_12_WEEKS(12, "12W"),
    LAST_6_MONTHS(26, "6M"),
    LAST_YEAR(52, "1Y"),
    ALL(0, "All")
}

enum class ProgressLens(val label: String) {
    OVERVIEW("Overview"),
    VOLUME("Volume"),
    BODY_RECOVERY("Body & Recovery")
}

data class MuscleVolumeProgressRow(
    val muscleGroup: MuscleGroup,
    val loggedSetsPerWeek: Int,
    val targetWeeklySets: Int,
    val totalHardSets: Int,
    val status: VolumeRowStatus
)

data class RecoveryCheckInEntry(
    val date: LocalDate,
    val sleepQuality: Int?,
    val lifeStress: Int?,
    val sessionFatigueRating: Float?
)

data class RecoveryTrendSummary(
    val checkIns: List<RecoveryCheckInEntry> = emptyList(),
    val avgSleep: Float? = null,
    val avgStress: Float? = null,
    val avgSessionFatigue: Float? = null
)

internal val ALL_HISTORY_START_DATE: LocalDate = LocalDate.of(2000, 1, 1)

/** Weeks a 1RM fetch must span to reach [startDate]; the window can start before the chip's weeks. */
internal fun fetchWeeksForWindow(startDate: LocalDate, today: LocalDate): Int =
    ((ChronoUnit.DAYS.between(startDate, today) + 6) / 7).toInt()

/** One e1RM point per training day in the selected period, oldest first. */
data class KeyLiftE1rmTrend(val series: List<Float> = emptyList()) {
    private val trend: E1rmTrendCalculator.Result? =
        E1rmTrendCalculator.of(series.map { it.toDouble() })

    val latest: Float? get() = series.lastOrNull()

    /** Half against half, the AI report's own comparison (LOGIC-019); null below two points. */
    val delta: Float? get() = trend?.delta?.toFloat()

    /** A move inside the noise band is a plateau, never a gain the row can print as a number. */
    val isFlat: Boolean get() = trend?.direction == E1rmTrendCalculator.Direction.FLAT
}

/** A pinned lift, with or without sets in the selected period: an empty row is still a row. */
data class KeyLiftRow(
    val exerciseId: Long,
    val exerciseName: String,
    val topSet: ActualRepPr?,
    val trend: KeyLiftE1rmTrend = KeyLiftE1rmTrend(),
    val relativeTrend: KeyLiftE1rmTrend = KeyLiftE1rmTrend(),
    /** True when the period's best e1RM beats every reliable set before the window. */
    val isPr: Boolean = false
)

/** The weight sheet's date is owned here, so the logged value can be read before it is replaced. */
data class BodyweightSheetState(
    val date: LocalDate,
    val existingKg: Double? = null,
    val latestKg: Double? = null,
    val isResolving: Boolean = true,
    val isSaving: Boolean = false,
    val history: List<BodyweightReading> = emptyList(),
    val lastDeleted: BodyweightReading? = null,
    val unlockHint: String? = null
)

data class AnalyticsUiState(
    val today: LocalDate,
    val isLoading: Boolean = false,
    val selectedPeriod: ChartPeriod = ChartPeriod.LAST_12_WEEKS,
    val availableExercises: List<ExerciseOption> = emptyList(),
    val recentPrs: List<PrRow> = emptyList(),
    /** A failed read is not an empty library: the screen must offer a retry instead. */
    val loadFailed: Boolean = false,
    /** Completed sets in the period at or above HardSetConstants.RPE_THRESHOLD; null until loaded. */
    val hardSets: Int? = null,
    val frequency: TrainingFrequency? = null,
    /** Pinned lifts in display order; [KeyLiftRow.topSet] is null when the period holds none. */
    val keyLifts: List<KeyLiftRow> = emptyList(),
    val isKeyLiftPickerVisible: Boolean = false,
    val pinnedKeyLiftIds: Set<Long> = emptySet(),
    val bodyweightSheet: BodyweightSheetState? = null,
    /** Any logged set at all, in any period: separates "no history" from "nothing in this period". */
    val hasHistory: Boolean = false,
    /** Bundark for én øvelse (#92f); null når det er lukket. */
    val exerciseDetail: ExerciseDetailState? = null,
    /** One-shot text for a snackbar after a weigh-in is saved; the screen clears it once shown. */
    val bodyweightConfirmation: String? = null,
    // PR-07. Whole result, not extracted counts: a count beside its series is rule 12's trap.
    val relativeStrength: RelativeStrengthTrend = RelativeStrengthTrend(),
    val isRelativeStrength: Boolean = false,
    val selectedLens: ProgressLens = ProgressLens.OVERVIEW,
    val customRange: Pair<LocalDate, LocalDate>? = null,
    val avgRpe: Float? = null,
    val streakWeeks: Int = 0,
    val muscleVolumeRows: List<MuscleVolumeProgressRow> = emptyList(),
    val bodyweightTrend: List<BodyweightTrendPoint> = emptyList(),
    val recoverySummary: RecoveryTrendSummary = RecoveryTrendSummary()
)

// Name resolved here so PrCalculator stays a pure function over ids.
data class PrRow(
    // A3: carried so the row can open the lift it names.
    val exerciseId: Long,
    val exerciseName: String,
    val date: LocalDate,
    val weight: Double,
    val reps: Int,
    /** The period's best is also an all-time record (#112); false rows show without the PR mark. */
    val isRecord: Boolean = true
)

private data class PrHistory(
    val sets: List<PrCalculator.SetRow> = emptyList(),
    val prs: List<PrCalculator.PrEvent> = emptyList()
)

data class ExerciseOption(
    val id: Long,
    val name: String,
    val sessionCount: Int = 0,
    val equipment: String? = null,
    val brand: String? = null,
    /** Logged at least once, ever; sorts logged lifts above untouched library entries. */
    val hasHistory: Boolean = false
)

sealed class AnalyticsEvent {
    data class SelectPeriod(val period: ChartPeriod) : AnalyticsEvent()
    data class SelectLens(val lens: ProgressLens) : AnalyticsEvent()
    data class SelectCustomRange(val start: LocalDate, val end: LocalDate) : AnalyticsEvent()
}


@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val analyticsRepository: AnalyticsRepository,
    private val loggingRepository: LoggingRepository,
    private val exerciseRepository: ExerciseRepository,
    private val trainingProgramRepository: TrainingProgramRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val muscleGroupTargetRepository: MuscleGroupTargetRepository,
    private val timeSource: TimeSource,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
    @Named("default_dispatcher") private val defaultDispatcher: CoroutineDispatcher,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle()
) : ViewModel() {


    private val initialPeriod: ChartPeriod = savedStateHandle.get<String>(KEY_SELECTED_PERIOD)
        ?.let { runCatching { ChartPeriod.valueOf(it) }.getOrNull() }
        ?: ChartPeriod.LAST_12_WEEKS
    private val initialLens: ProgressLens = savedStateHandle.get<String>(KEY_SELECTED_LENS)
        ?.let { runCatching { ProgressLens.valueOf(it) }.getOrNull() }
        ?: ProgressLens.OVERVIEW
    private val initialCustomRange: Pair<LocalDate, LocalDate>? = run {
        val fromEpoch = savedStateHandle.get<Long>(KEY_CUSTOM_FROM_EPOCH)
        val toEpoch = savedStateHandle.get<Long>(KEY_CUSTOM_TO_EPOCH)
        if (fromEpoch != null && toEpoch != null && fromEpoch <= toEpoch) {
            LocalDate.ofEpochDay(fromEpoch) to LocalDate.ofEpochDay(toEpoch)
        } else null
    }

    private val _uiState = MutableStateFlow(
        AnalyticsUiState(
            today = today(),
            isLoading = true,
            selectedPeriod = initialPeriod,
            selectedLens = initialLens,
            customRange = initialCustomRange
        )
    )
    val uiState: StateFlow<AnalyticsUiState> = _uiState.asStateFlow()

    // Every chart derives its x from this; months and years use the export's calendar span (K4-01).
    internal fun windowStart(period: ChartPeriod, today: LocalDate = today()): LocalDate {
        val from = chartPeriodRange(period, today).first
        return when (period) {
            ChartPeriod.LAST_4_WEEKS, ChartPeriod.LAST_12_WEEKS ->
                from.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            // The yearly ratio chart plots a month index, so its left edge is the month's first day.
            ChartPeriod.LAST_YEAR -> from.withDayOfMonth(1)
            ChartPeriod.LAST_6_MONTHS, ChartPeriod.ALL -> from
        }
    }

    private fun effectiveWindow(
        period: ChartPeriod,
        customRange: Pair<LocalDate, LocalDate>?,
        today: LocalDate
    ): Pair<LocalDate, LocalDate> = customRange ?: (windowStart(period, today) to today)


    private val _selectedPeriod = MutableStateFlow(initialPeriod)
    private val _customRange = MutableStateFlow(initialCustomRange)
    private val _allExercises = MutableStateFlow<List<ExerciseOption>>(emptyList())

    // All-history sets and their PRs, computed once; period narrowing happens in PrCalculator.periodBests.
    private val _prHistory = MutableStateFlow(PrHistory())
    private val _today = MutableStateFlow(_uiState.value.today)
    /** Bumped on resume and retry: a set logged in Log while this screen sat in the background changes key lifts. */
    private val _keyLiftRefresh = MutableStateFlow(0L)

    // Serializes pinned key lift writes so rapid toggles never race in DataStore.
    private val pinnedSaveChannel = Channel<Pair<Long, Set<Long>>>(Channel.CONFLATED)
    private val latestPinnedSaveSeq = AtomicLong(0L)
    private val completedPinnedSaveSeq = AtomicLong(0L)
    private var loadPrsJob: Job? = null
    private var exerciseDetailJob: Job? = null
    private var resolveBodyweightJob: Job? = null

    init {
        setupPinnedKeyLiftSaveCollector()
        setupExercisesFlow()
        setupPrHistoryFlow()
        loadPrs()
        setupPrFlow()
        setupExerciseFilterFlow()
        setupBodyweightTrendFlow()
        setupRpeAdherenceFlow()
        setupFrequencyFlow()
        setupKeyLiftPrFlow()
        setupMuscleVolumeFlow()
        setupRecoveryCheckInsFlow()
    }

    private fun setupPinnedKeyLiftSaveCollector() {
        viewModelScope.launch {
            for ((seq, ids) in pinnedSaveChannel) {
                try {
                    userPreferencesRepository.savePinnedKeyLiftIds(ids)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e("Analytics", "Failed to save pinned key lift ids", e)
                } finally {
                    if (completedPinnedSaveSeq.get() < seq) {
                        completedPinnedSaveSeq.set(seq)
                    }
                }
            }
        }
    }

    // Lightweight weigh-in trend for the KPI tile, xBW toggle, and Body & Recovery lens.
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupBodyweightTrendFlow() {
        combine(_selectedPeriod, _customRange, _today) { period, customRange, today ->
            Triple(period, customRange, today)
        }.distinctUntilChanged().flatMapLatest { (period, customRange, today) ->
            val (startDate, endDate) = effectiveWindow(period, customRange, today)
            val periodWeeks = if (customRange != null) {
                fetchWeeksForWindow(startDate, endDate)
            } else {
                period.weeks
            }
            analyticsRepository.getBodyweightInRange(
                startDate.minusDays(RelativeStrengthCalculator.MAX_GAP_DAYS),
                endDate
            ).map { weighIns ->
                val trend = RelativeStrengthCalculator.compute(
                    points = emptyList(),
                    weighIns = weighIns,
                    startDate = startDate,
                    periodWeeks = periodWeeks,
                    today = endDate
                )
                val inWindow = weighIns
                    .filter { !it.date.isBefore(startDate) && !it.date.isAfter(endDate) && it.kg > 0f }
                    .sortedBy { it.date }
                trend to buildBodyweightTrendPoints(inWindow)
            }.flowOn(defaultDispatcher)
        }.onEach { (trend, points) ->
            _uiState.update { it.copy(relativeStrength = trend, bodyweightTrend = points) }
        }.launchIn(viewModelScope)
    }

    // Whole-body, period-scoped hard sets & avg RPE: missing RPE resolves to 8.0 for hard sets.
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupRpeAdherenceFlow() {
        combine(_selectedPeriod, _customRange, _today) { period, customRange, today ->
            Triple(period, customRange, today)
        }.distinctUntilChanged().flatMapLatest { (period, customRange, today) ->
            val (start, end) = effectiveWindow(period, customRange, today)
            analyticsRepository.getRpeSamples(start, end)
                .map { samples ->
                    val inWindow = samples.filter { !it.date.isBefore(start) && !it.date.isAfter(end) }
                    val hardSets = inWindow.count { HardSetConstants.isHardSet(it.actualRpe) }
                    val rated = inWindow.mapNotNull { it.actualRpe }
                    val avgRpe = if (rated.isEmpty()) null else rated.average().toFloat()
                    hardSets to avgRpe
                }
        }.flowOn(defaultDispatcher).onEach { (hardSets, avgRpe) ->
            _uiState.update { it.copy(hardSets = hardSets, avgRpe = avgRpe) }
            clearLoadingWhenStatsEmitted()
        }.launchIn(viewModelScope)
    }

    // Ends at today (or custom end): days that have not happened are not rest days.
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupFrequencyFlow() {
        combine(_selectedPeriod, _customRange, _today) { period, customRange, today ->
            Triple(period, customRange, today)
        }.distinctUntilChanged().flatMapLatest { (period, customRange, today) ->
            val (start, end) = effectiveWindow(period, customRange, today)
            analyticsRepository.getSessionsPerDay(start, end)
                .map { byDay ->
                    val effectiveStart = if (customRange == null && period == ChartPeriod.ALL) {
                        byDay.keys.minOrNull()?.let { minOf(it, end) } ?: end
                    } else {
                        start
                    }
                    val frequency = TrainingFrequencyCalculator.compute(
                        sessionsByDay = byDay,
                        start = effectiveStart,
                        today = end
                    )
                    frequency to computeWeekStreak(byDay.keys, end)
                }
        }.flowOn(defaultDispatcher).onEach { (frequency, streakWeeks) ->
            _uiState.update { it.copy(frequency = frequency, streakWeeks = streakWeeks) }
            clearLoadingWhenStatsEmitted()
        }.launchIn(viewModelScope)
    }

    private fun computeWeekStreak(trainingDates: Set<LocalDate>, endDate: LocalDate): Int {
        if (trainingDates.isEmpty()) return 0
        val activeWeeks = trainingDates
            .filter { !it.isAfter(endDate) }
            .map { it.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
            .toSet()
        var cursor = endDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        if (cursor !in activeWeeks) {
            cursor = cursor.minusWeeks(1)
        }
        var streak = 0
        while (cursor in activeWeeks) {
            streak++
            cursor = cursor.minusWeeks(1)
        }
        return streak
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupMuscleVolumeFlow() {
        combine(
            combine(_selectedPeriod, _customRange, _today) { period, customRange, today ->
                Triple(period, customRange, today)
            }.distinctUntilChanged(),
            userPreferencesRepository.userPreferencesFlow,
            muscleGroupTargetRepository.getAllTargetsFlow(),
            trainingProgramRepository.getActiveProgramFlow()
        ) { window, prefs, targets, program ->
            VolumeQueryKey(window.first, window.second, window.third, prefs.hiddenMuscleGroups, targets, program)
        }.flatMapLatest { (period, customRange, today, hiddenMuscles, targets, program) ->
            val (start, end) = effectiveWindow(period, customRange, today)
            val multiplier = program?.let { p ->
                runCatching { BlockType.valueOf(p.blockType).weekConfig(p.weekInBlock).volumeMultiplier }
                    .getOrNull()
            }
            val restDaysPref = program?.restDaysPerRotation ?: -1
            val rotationFactor = if (restDaysPref < 0) RotationFactor.AUTO else RotationFactor.of(restDaysPref)
            analyticsRepository.getMuscleVolume(start, end).map { stats ->
                val weeks = when {
                    customRange != null ->
                        maxOf(1.0, (ChronoUnit.DAYS.between(start, end) + 1) / 7.0)
                    period == ChartPeriod.ALL -> {
                        val firstDay = analyticsRepository.getSessionsPerDay(start, end).first().keys.minOrNull()
                        val effectiveStart = firstDay?.let { minOf(it, end) } ?: end
                        maxOf(1.0, (ChronoUnit.DAYS.between(effectiveStart, end) + 1) / 7.0)
                    }
                    else -> period.weeks.toDouble()
                }
                val statsByMuscle = stats.associateBy { it.muscleGroup }
                MuscleGroup.entries
                    .filter { it !in hiddenMuscles }
                    .map { muscle ->
                        val hardSets = statsByMuscle[muscle]?.hardSets ?: 0
                        val loggedPerWeek = kotlin.math.round(hardSets / weeks).toInt()
                        val target = computeEffectiveTarget(
                            muscle = muscle,
                            baseline = targets[muscle],
                            volumeMultiplier = multiplier,
                            rotationFactor = rotationFactor
                        )
                        MuscleVolumeProgressRow(
                            muscleGroup = muscle,
                            loggedSetsPerWeek = loggedPerWeek,
                            targetWeeklySets = target,
                            totalHardSets = hardSets,
                            status = VolumeTolerance.statusFor(loggedPerWeek, target)
                        )
                    }
            }.catch { e ->
                Log.e("Analytics", "Failed to load muscle volume", e)
            }
        }.flowOn(ioDispatcher).onEach { rows ->
            _uiState.update { it.copy(muscleVolumeRows = rows) }
        }.launchIn(viewModelScope)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupRecoveryCheckInsFlow() {
        combine(
            combine(_selectedPeriod, _customRange, _today) { period, customRange, today ->
                Triple(period, customRange, today)
            }.distinctUntilChanged(),
            loggingRepository.getAllCompletedWorkouts()
        ) { (period, customRange, today), workouts ->
            val (start, end) = effectiveWindow(period, customRange, today)
            val entries = workouts
                .asSequence()
                .filter { !it.scheduledDate.isBefore(start) && !it.scheduledDate.isAfter(end) }
                .filter {
                    it.sleepQuality != null || it.lifeStress != null || it.sessionFatigueRating != null
                }
                .sortedBy { it.scheduledDate }
                .map { w ->
                    RecoveryCheckInEntry(
                        date = w.scheduledDate,
                        sleepQuality = w.sleepQuality,
                        lifeStress = w.lifeStress,
                        sessionFatigueRating = w.sessionFatigueRating
                    )
                }
                .toList()
            val sleepValues = entries.mapNotNull { it.sleepQuality }
            val stressValues = entries.mapNotNull { it.lifeStress }
            val fatigueValues = entries.mapNotNull { it.sessionFatigueRating }
            RecoveryTrendSummary(
                checkIns = entries,
                avgSleep = if (sleepValues.isEmpty()) null else sleepValues.average().toFloat(),
                avgStress = if (stressValues.isEmpty()) null else stressValues.average().toFloat(),
                avgSessionFatigue = if (fatigueValues.isEmpty()) null else fatigueValues.average().toFloat()
            )
        }.flowOn(defaultDispatcher).onEach { summary ->
            _uiState.update { it.copy(recoverySummary = summary) }
        }.launchIn(viewModelScope)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupKeyLiftPrFlow() {
        combine(
            userPreferencesRepository.getPinnedKeyLiftIds(),
            trainingProgramRepository.getActiveProgramFlow(),
            combine(_selectedPeriod, _customRange, _today) { p, c, t -> Triple(p, c, t) },
            _keyLiftRefresh
        ) { pinnedIds, program, window, _ ->
            KeyLiftQueryKey(pinnedIds, program, window.first, window.second, window.third)
        }.flatMapLatest { (pinnedIds, program, period, customRange, today) ->
            flow {
                // null = aldrig konfigureret (brug programmet); emptySet = brugeren har fravalgt alle.
                val targetIds = when {
                    pinnedIds != null -> pinnedIds
                    program != null -> defaultKeyLiftIds(program.id)
                    else -> emptySet()
                }

                val rawSets = if (targetIds.isNotEmpty()) {
                    analyticsRepository.getRawPrSetsForExercises(targetIds.toList())
                } else {
                    emptyList()
                }

                // Bedste faktiske løft i perioden, ikke all-time (docs/redesign/owner_decisions.md #14).
                val (since, until) = effectiveWindow(period, customRange, today)
                val periodSets = rawSets.filter { !it.date.isBefore(since) && !it.date.isAfter(until) }
                val prs = ActualRepPrCalculator.calculateAll(periodSets)
                val prMap = prs.associateBy { it.exerciseId }
                // Same 1-12 rep gate as ActualRepPrCalculator; 15 reps once read as a 163.7 kg e1RM.
                val scoredSets = periodSets.filter {
                    OneRMCalculator.isReliableSet(it.weight, it.reps)
                }
                val names = if (targetIds.isNotEmpty()) {
                    exerciseRepository.getExercisesByIds(targetIds).associateBy { it.id }
                } else {
                    emptyMap()
                }
                analyticsRepository.getBodyweightInRange(
                    since.minusDays(RelativeStrengthCalculator.MAX_GAP_DAYS),
                    until
                ).collect { weighIns ->
                    val sortedWeighIns = weighIns.filter { it.kg > 0f }.sortedBy { it.date }
                    val rows = targetIds.mapNotNull { id ->
                        val topSet = prMap[id]
                        val name = topSet?.exerciseName ?: names[id]?.name ?: return@mapNotNull null
                        val dailyWithDates = scoredSets.filter { it.exerciseId == id }
                            .groupBy { it.date }
                            .entries
                            .sortedBy { it.key }
                            .mapNotNull { (date, sets) ->
                                val dayMax = sets.maxOfOrNull { it.weight } ?: 0.0
                                val nonWarmups = sets.filter { !HardSetConstants.isWarmup(it.weight, dayMax) }
                                if (nonWarmups.isEmpty()) null
                                else date to nonWarmups.maxOf {
                                    OneRMCalculator.estimate1RM(it.weight, it.reps, it.rpe).toFloat()
                                }
                            }
                        val daily = dailyWithDates.map { it.second }
                        val relativeDaily = if (sortedWeighIns.isEmpty()) emptyList() else dailyWithDates.mapNotNull { (date, e1rm) ->
                            PrCalculator.resolveBodyweightOn(date, sortedWeighIns)?.toFloat()?.let { bw -> (e1rm / bw) }
                        }
                        KeyLiftRow(
                            exerciseId = id,
                            exerciseName = name,
                            topSet = topSet,
                            trend = KeyLiftE1rmTrend(daily),
                            relativeTrend = KeyLiftE1rmTrend(relativeDaily),
                            isPr = topSet?.let { ActualRepPrCalculator.isRepPr(it, rawSets) } ?: false
                        )
                    }
                    emit(KeyLiftSnapshot(rows = rows, activeIds = targetIds))
                }
            }.catch { e ->
                // Inde i flatMapLatest: en fejlet læsning dræber ikke combine, næste ændring prøver igen.
                Log.e("Analytics", "Failed to load key lifts", e)
            }
        }.flowOn(ioDispatcher).onEach { snapshot ->
            // En igangværende skrivning er endnu ikke emitteret tilbage: bevar brugerens valg.
            val hasPendingSave = latestPinnedSaveSeq.get() > completedPinnedSaveSeq.get()
            _uiState.update { state ->
                if (hasPendingSave) state.copy(keyLifts = snapshot.rows)
                else state.copy(keyLifts = snapshot.rows, pinnedKeyLiftIds = snapshot.activeIds)
            }
        }.launchIn(viewModelScope)
    }

    private suspend fun defaultKeyLiftIds(programId: Long): Set<Long> {
        val allSlots = trainingProgramRepository.getDaysWithSlotsForProgram(programId)
            .first()
            .flatMap { it.slots }
        val mainLiftIds = allSlots.filter { slot ->
            ProgressionPreset.fromStored(slot.progressionPreset)?.let {
                ProgressionEngine.isMainLift(it, null)
            } == true
        }.map { it.exerciseId }.distinct()
        if (mainLiftIds.isNotEmpty()) return mainLiftIds.toSet()
        val firstSlotIds = allSlots.filter { it.orderIndex == 0 }.map { it.exerciseId }.distinct()
        return (if (firstSlotIds.isNotEmpty()) firstSlotIds else allSlots.map { it.exerciseId }.distinct())
            .toSet()
    }

    private data class KeyLiftQueryKey(
        val pinnedIds: Set<Long>?,
        val program: com.example.mymenuapp.data.models.ProgramTemplate?,
        val period: ChartPeriod,
        val customRange: Pair<LocalDate, LocalDate>?,
        val today: LocalDate
    )

    private data class VolumeQueryKey(
        val period: ChartPeriod,
        val customRange: Pair<LocalDate, LocalDate>?,
        val today: LocalDate,
        val hiddenMuscles: Set<MuscleGroup>,
        val targets: Map<MuscleGroup, Int>,
        val program: com.example.mymenuapp.data.models.ProgramTemplate?
    )

    private data class KeyLiftSnapshot(
        val rows: List<KeyLiftRow>,
        val activeIds: Set<Long>
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupExercisesFlow() {
        exerciseRepository.allExercisesWithPerformance
            .onEach { libraryWithMeta ->
                try {
                    val usedIds = analyticsRepository.getAllUsedExerciseIds().toSet()
                    val used = if (usedIds.isEmpty()) emptyList()
                    else exerciseRepository.getExercisesByIds(usedIds)
                    val library = libraryWithMeta.map { it.exercise }.filter { !it.isDeleted }

                    _allExercises.value = (used + library).distinctBy { it.id }.map { ex ->
                        ExerciseOption(
                            id = ex.id, name = ex.name, equipment = ex.equipment?.name, brand = ex.brand,
                            hasHistory = ex.id in usedIds
                        )
                    }.sortedBy { it.name }
                    _uiState.update { it.copy(loadFailed = false, hasHistory = usedIds.isNotEmpty()) }
                    clearLoadingWhenStatsEmitted()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e("Analytics", "Failed to load exercises", e)
                    _uiState.update { it.copy(loadFailed = true, isLoading = false) }
                }
            }
            .flowOn(ioDispatcher)
            .launchIn(viewModelScope)
    }

    private fun setupPrHistoryFlow() {
        loggingRepository.getAllCompletedWorkouts()
            .drop(1)
            .onEach {
                loadPrs()
            }
            .flowOn(ioDispatcher)
            .launchIn(viewModelScope)
    }

    private fun loadAvailableExercises() {
        viewModelScope.launch {
            try {
                val usedIds = analyticsRepository.getAllUsedExerciseIds().toSet()
                val used = if (usedIds.isEmpty()) emptyList()
                else exerciseRepository.getExercisesByIds(usedIds)
                val library = exerciseRepository.getAllExercisesWithPerformance()
                    .map { it.exercise }
                    .filter { !it.isDeleted }

                _allExercises.value = (used + library).distinctBy { it.id }.map { ex ->
                    ExerciseOption(
                        id = ex.id, name = ex.name, equipment = ex.equipment?.name, brand = ex.brand,
                        hasHistory = ex.id in usedIds
                    )
                }.sortedBy { it.name }
                _uiState.update { it.copy(loadFailed = false, hasHistory = usedIds.isNotEmpty()) }
                clearLoadingWhenStatsEmitted()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Analytics", "Failed to load exercises", e)
                _uiState.update { it.copy(loadFailed = true, isLoading = false) }
            }
        }
    }

    /** A failed read keeps its own screen; retrying is the only way forward from it. */
    fun setRelativeStrength(enabled: Boolean) {
        _uiState.update { it.copy(isRelativeStrength = enabled) }
    }

    fun toggleRelativeStrength() {
        _uiState.update { it.copy(isRelativeStrength = !it.isRelativeStrength) }
    }

    fun retryLoad() {
        _uiState.update { it.copy(loadFailed = false, isLoading = true) }
        loadAvailableExercises()
        loadPrs()
        _keyLiftRefresh.update { it + 1 }
    }

    private fun loadPrs() {
        loadPrsJob?.cancel()
        loadPrsJob = viewModelScope.launch {
            val bests = try {
                analyticsRepository.getSetRowsForPrs()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Analytics", "Failed to load PRs", e)
                emptyList()
            }
            val weighIns = try {
                analyticsRepository.getBodyweightInRange(LocalDate.MIN, today()).first()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Analytics", "Failed to load weigh-ins for PRs", e)
                emptyList()
            }
            _prHistory.value = withContext(defaultDispatcher) {
                PrHistory(sets = bests, prs = PrCalculator.findPrs(bests, weighIns))
            }
        }
    }

    // Waits on _allExercises so a PR never renders with an unresolved name.
    private fun setupPrFlow() {
        combine(_prHistory, _selectedPeriod, _customRange, _allExercises, _today) { history, period, customRange, exercises, today ->
            if (exercises.isEmpty()) return@combine emptyList()
            val (since, until) = effectiveWindow(period, customRange, today)
            val scopedSets = if (customRange != null) {
                history.sets.filter { !it.date.isAfter(until) }
            } else {
                history.sets
            }
            val names = exercises.associate { it.id to it.name }
            PrCalculator.periodBests(scopedSets, since = since, limit = PR_CARD_LIMIT)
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
                            isRecord = pr.isRecord
                        )
                    }
                }
        }.flowOn(defaultDispatcher).onEach { rows ->
            _uiState.update { it.copy(recentPrs = rows) }
        }.launchIn(viewModelScope)
    }

    private fun setupExerciseFilterFlow() {
        combine(_allExercises, _selectedPeriod, _customRange, _today) { all, period, customRange, today ->
            Triple(all, period, customRange to today)
        }
            // Drop the empty seed emission: nothing to choose from, so nothing to publish.
            .filter { (all, _, _) -> all.isNotEmpty() }
            .debounce(300L)
            .flatMapLatest { (all, period, rangeAndEnd) ->
                val (customRange, end) = rangeAndEnd
                val (start, windowEnd) = effectiveWindow(period, customRange, end)
                flow {
                    val frequencies = withContext(ioDispatcher) {
                        analyticsRepository.getExercisesUsedInPeriod(start, windowEnd)
                    }
                    val freqMap = frequencies.toMap()
                    val enriched = all.map { it.copy(sessionCount = freqMap[it.id] ?: 0) }
                        .sortedWith(
                            compareByDescending<ExerciseOption> { it.sessionCount }
                                .thenByDescending { it.hasHistory }
                                .thenBy { it.name }
                        )
                    emit(enriched)
                }
            }.flowOn(defaultDispatcher).onEach { enriched ->
                // Whole library, not filtered by period: a lift trained outside the period must stay selectable.
                _uiState.update { it.copy(availableExercises = enriched) }
            }.launchIn(viewModelScope)
    }

    fun onEvent(event: AnalyticsEvent) {
        when (event) {
            is AnalyticsEvent.SelectPeriod -> {
                if (event.period == _selectedPeriod.value && _customRange.value == null) return
                savedStateHandle[KEY_SELECTED_PERIOD] = event.period.name
                savedStateHandle.remove<Long>(KEY_CUSTOM_FROM_EPOCH)
                savedStateHandle.remove<Long>(KEY_CUSTOM_TO_EPOCH)
                // Null the period stats first: a stale value would let the first new flow end the spinner.
                _uiState.update {
                    it.copy(
                        selectedPeriod = event.period,
                        customRange = null,
                        isLoading = true,
                        hardSets = null,
                        frequency = null
                    )
                }
                _customRange.value = null
                _selectedPeriod.value = event.period
            }
            is AnalyticsEvent.SelectLens -> {
                if (event.lens == _uiState.value.selectedLens) return
                savedStateHandle[KEY_SELECTED_LENS] = event.lens.name
                _uiState.update { it.copy(selectedLens = event.lens) }
            }
            is AnalyticsEvent.SelectCustomRange -> {
                val range = event.start to event.end
                if (_customRange.value == range) return
                savedStateHandle[KEY_CUSTOM_FROM_EPOCH] = event.start.toEpochDay()
                savedStateHandle[KEY_CUSTOM_TO_EPOCH] = event.end.toEpochDay()
                _uiState.update {
                    it.copy(
                        customRange = range,
                        isLoading = true,
                        hardSets = null,
                        frequency = null
                    )
                }
                _customRange.value = range
            }
        }
    }

    fun toggleKeyLiftPicker(visible: Boolean) {
        _uiState.update { it.copy(isKeyLiftPickerVisible = visible) }
    }

    fun toggleKeyLiftPinned(exerciseId: Long, isPinned: Boolean) {
        // Optimistisk før IO: næste hurtige tryk skal se dette valg, ikke den gamle DataStore-værdi.
        val updated = _uiState.updateAndGet { state ->
            state.copy(
                pinnedKeyLiftIds = if (isPinned) state.pinnedKeyLiftIds + exerciseId
                else state.pinnedKeyLiftIds - exerciseId
            )
        }.pinnedKeyLiftIds
        val seq = latestPinnedSaveSeq.incrementAndGet()
        pinnedSaveChannel.trySend(seq to updated)
    }

    /** Opens on today: a weigh-in belongs to the day it was taken, never to a future one. */
    fun openBodyweightSheet() = openBodyweightSheetInternal(unlockHint = null)

    fun openBodyweightSheetWithHint(unlockHint: String) =
        openBodyweightSheetInternal(unlockHint = unlockHint)

    private fun openBodyweightSheetInternal(unlockHint: String?) {
        val date = today()
        _uiState.update { it.copy(bodyweightSheet = BodyweightSheetState(date = date, unlockHint = unlockHint)) }
        resolveBodyweight(date)
    }

    fun moveBodyweightDate(days: Int) {
        val sheet = _uiState.value.bodyweightSheet ?: return
        val target = sheet.date.plusDays(days.toLong())
        if (target == sheet.date || target.isAfter(today())) return
        _uiState.update {
            it.copy(bodyweightSheet = sheet.copy(date = target, existingKg = null, isResolving = true))
        }
        resolveBodyweight(target)
    }

    // Only the date still on screen may receive the result: a fast double-step must not
    // paint yesterday's value onto today.
    private fun resolveBodyweight(date: LocalDate) {
        resolveBodyweightJob?.cancel()
        resolveBodyweightJob = viewModelScope.launch(ioDispatcher) {
            try {
                val now = today()
                val existing = analyticsRepository.getBodyweightOn(date)
                val latest = analyticsRepository.getLatestWeighIn(now)?.kg?.toDouble()
                val history = analyticsRepository.getBodyweightInRange(ALL_HISTORY_START_DATE, now)
                    .first()
                    .filter { it.kg > 0f }
                    .sortedBy { it.date }
                _uiState.update { state ->
                    val sheet = state.bodyweightSheet
                    if (sheet == null || sheet.date != date) state
                    else state.copy(
                        bodyweightSheet = sheet.copy(
                            existingKg = existing,
                            latestKg = latest,
                            isResolving = false,
                            history = history
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Analytics", "Failed to resolve bodyweight", e)
                _uiState.update { state ->
                    val sheet = state.bodyweightSheet
                    if (sheet == null || sheet.date != date) state
                    else state.copy(bodyweightSheet = sheet.copy(isResolving = false))
                }
            }
        }
    }

    fun deleteBodyweight(date: LocalDate) {
        val sheet = _uiState.value.bodyweightSheet ?: return
        if (sheet.isResolving || sheet.isSaving) return
        mutateBodyweightSheet(
            fallbackDate = sheet.date,
            errorMessage = "Could not delete bodyweight. Please try again."
        ) {
            val previousKg = sheet.history.lastOrNull { it.date == date }?.kg
                ?: analyticsRepository.getBodyweightOn(date)?.toFloat()
            analyticsRepository.deleteBodyweight(date)
            previousKg?.let { BodyweightReading(date, it) }
        }
    }

    fun undoDeleteBodyweight() {
        val sheet = _uiState.value.bodyweightSheet ?: return
        val deleted = sheet.lastDeleted ?: return
        if (sheet.isSaving) return
        mutateBodyweightSheet(
            fallbackDate = sheet.date,
            errorMessage = "Could not restore bodyweight. Please try again."
        ) {
            analyticsRepository.logBodyweight(deleted.date, deleted.kg.toDouble())
            null
        }
    }

    private fun mutateBodyweightSheet(
        fallbackDate: LocalDate,
        errorMessage: String,
        mutation: suspend () -> BodyweightReading?
    ) {
        _uiState.update { state ->
            state.bodyweightSheet?.let { current ->
                state.copy(bodyweightSheet = current.copy(isSaving = true))
            } ?: state
        }
        viewModelScope.launch(ioDispatcher) {
            try {
                val nextDeleted = mutation()
                val now = today()
                val currentDate = _uiState.value.bodyweightSheet?.date ?: fallbackDate
                val existing = analyticsRepository.getBodyweightOn(currentDate)
                val latest = analyticsRepository.getLatestWeighIn(now)?.kg?.toDouble()
                val history = analyticsRepository.getBodyweightInRange(ALL_HISTORY_START_DATE, now)
                    .first()
                    .filter { it.kg > 0f }
                    .sortedBy { it.date }
                _keyLiftRefresh.update { it + 1 }
                _uiState.update { state ->
                    val current = state.bodyweightSheet ?: return@update state
                    state.copy(
                        bodyweightSheet = current.copy(
                            existingKg = existing,
                            latestKg = latest,
                            isSaving = false,
                            history = history,
                            lastDeleted = nextDeleted
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Analytics", errorMessage, e)
                _uiState.update { state ->
                    state.copy(
                        bodyweightSheet = state.bodyweightSheet?.copy(isSaving = false),
                        bodyweightConfirmation = errorMessage
                    )
                }
            }
        }
    }

    fun dismissBodyweightSheet() {
        resolveBodyweightJob?.cancel()
        _uiState.update { it.copy(bodyweightSheet = null) }
    }

    fun logBodyweight(weightKg: Double) {
        val sheet = _uiState.value.bodyweightSheet ?: return
        if (sheet.isResolving || sheet.isSaving || sheet.date.isAfter(today())) return
        _uiState.update { state ->
            state.bodyweightSheet?.let { current ->
                state.copy(bodyweightSheet = current.copy(isSaving = true))
            } ?: state
        }
        viewModelScope.launch(ioDispatcher) {
            try {
                analyticsRepository.logBodyweight(sheet.date, weightKg)
                _keyLiftRefresh.update { it + 1 }
                _uiState.update {
                    it.copy(
                        bodyweightSheet = null,
                        bodyweightConfirmation = bodyweightConfirmationText(sheet.date, it.today, weightKg)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Analytics", "Failed to log bodyweight", e)
                _uiState.update { state ->
                    state.copy(
                        bodyweightSheet = state.bodyweightSheet?.copy(isSaving = false),
                        bodyweightConfirmation = "Could not save bodyweight. Please try again."
                    )
                }
            }
        }
    }

    fun consumeBodyweightConfirmation() {
        _uiState.update { it.copy(bodyweightConfirmation = null) }
    }

    /** Opens the per-exercise sheet at once with the name, then fills it from the full set history. */
    fun openExerciseDetail(exerciseId: Long, exerciseName: String) {
        _uiState.update { it.copy(exerciseDetail = ExerciseDetailState(exerciseId, exerciseName)) }
        exerciseDetailJob?.cancel()
        exerciseDetailJob = viewModelScope.launch(ioDispatcher) {
            val detail = try {
                val sets = analyticsRepository.getRawPrSetsForExercises(listOf(exerciseId))
                val program = trainingProgramRepository.getActiveProgramFlow().first()
                val slot = program?.let {
                    val days = trainingProgramRepository.getDaysWithSlotsForProgram(it.id).first()
                    nextRotationSlot(days, loggingRepository.getNextScheduledDayId(), exerciseId)
                }
                val (since, until) = effectiveWindow(_selectedPeriod.value, _customRange.value, today())
                // Per-date weigh-ins, so a lift outside Key lifts gets the row's own xBW resolution (#119).
                val weighIns = analyticsRepository.getBodyweightInRange(
                    since.minusDays(RelativeStrengthCalculator.MAX_GAP_DAYS),
                    until
                ).first().filter { it.kg > 0f }.sortedBy { it.date }
                buildExerciseDetail(
                    exerciseId, exerciseName, sets.filter { !it.date.isAfter(until) }, since, slot, weighIns
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Analytics", "Failed to load exercise detail", e)
                ExerciseDetailState(exerciseId, exerciseName, isLoading = false)
            }
            _uiState.update { s ->
                if (s.exerciseDetail?.exerciseId == exerciseId) s.copy(exerciseDetail = detail) else s
            }
        }
    }

    fun dismissExerciseDetail() {
        exerciseDetailJob?.cancel()
        _uiState.update { it.copy(exerciseDetail = null) }
    }

    private fun clearLoadingWhenStatsEmitted() {
        _uiState.update { state ->
            if (state.hardSets != null && state.frequency != null) state.copy(isLoading = false)
            else state
        }
    }

    fun refreshToday() {
        val now = today()
        val sameDay = now == _today.value
        if (!sameDay) {
            // New window: drop the old period's stats so neither flow can end the spinner early.
            _uiState.update {
                it.copy(today = now, isLoading = true, hardSets = null, frequency = null)
            }
            _today.value = now
        }
        // Reached from the screen's ON_RESUME: a session finished in Log the same day must show here.
        if (sameDay) _keyLiftRefresh.update { it + 1 }
        loadPrs()
    }

    private fun today(): LocalDate =
        Instant.ofEpochMilli(timeSource.wallClockMs())
            .atZone(ZoneId.systemDefault())
            .toLocalDate()

    private companion object {
        // Past about eight rows the list stops being readable at arm's length.
        const val PR_CARD_LIMIT = 8
        const val KEY_SELECTED_PERIOD = "progress_selected_period"
        const val KEY_SELECTED_LENS = "progress_selected_lens"
        const val KEY_CUSTOM_FROM_EPOCH = "progress_custom_from_epoch"
        const val KEY_CUSTOM_TO_EPOCH = "progress_custom_to_epoch"
    }
}
