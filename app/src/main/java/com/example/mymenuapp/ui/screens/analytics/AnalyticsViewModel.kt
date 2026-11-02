package com.example.mymenuapp.ui.screens.analytics

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.ActualRepPr
import com.example.mymenuapp.domain.ActualRepPrCalculator
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.domain.OneRMCalculator
import com.example.mymenuapp.domain.PrCalculator
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.RelativeStrengthCalculator
import com.example.mymenuapp.domain.RelativeStrengthTrend
import com.example.mymenuapp.domain.Session1RMPoint
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.TrainingFrequency
import com.example.mymenuapp.domain.TrainingFrequencyCalculator
import com.example.mymenuapp.domain.ai.E1rmTrendCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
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
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import javax.inject.Named



enum class ChartPeriod(val weeks: Int, val label: String) {
    LAST_4_WEEKS(4, "4W"),
    LAST_12_WEEKS(12, "12W"),
    LAST_6_MONTHS(26, "6M"),
    LAST_YEAR(52, "1Y")
}

/** Weeks a 1RM fetch must span to reach [startDate]; the window can start before the chip's weeks. */
internal fun fetchWeeksForWindow(startDate: LocalDate, today: LocalDate): Int =
    ((ChronoUnit.DAYS.between(startDate, today) + 6) / 7).toInt()

/** One e1RM point per training day in the selected period, oldest first. */
data class KeyLiftE1rmTrend(val series: List<Float> = emptyList()) {
    val latest: Float? get() = series.lastOrNull()

    /** Half against half, the AI report's own comparison (LOGIC-019); null below two points. */
    val delta: Float? get() = trend?.delta?.toFloat()

    /** A move inside the noise band is a plateau, never a gain the row can print as a number. */
    val isFlat: Boolean get() = trend?.direction == E1rmTrendCalculator.Direction.FLAT

    private val trend: E1rmTrendCalculator.Result?
        get() = E1rmTrendCalculator.of(series.map { it.toDouble() })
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
    val isResolving: Boolean = true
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
    val isRelativeStrength: Boolean = false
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
}

private data class SelectionInfo(
    val period: ChartPeriod, val exerciseId: Long?, val startDate: LocalDate, val today: LocalDate
)


@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val analyticsRepository: AnalyticsRepository,
    private val loggingRepository: LoggingRepository,
    private val exerciseRepository: ExerciseRepository,
    private val trainingProgramRepository: TrainingProgramRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val timeSource: TimeSource,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
    @Named("default_dispatcher") private val defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {


    private val _uiState = MutableStateFlow(AnalyticsUiState(today = today(), isLoading = true))
    val uiState: StateFlow<AnalyticsUiState> = _uiState.asStateFlow()

    // Every chart derives its x from this; months and years use the export's calendar span (K4-01).
    internal fun windowStart(period: ChartPeriod): LocalDate {
        val from = chartPeriodRange(period, today()).first
        return when (period) {
            ChartPeriod.LAST_4_WEEKS, ChartPeriod.LAST_12_WEEKS ->
                from.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            // The yearly ratio chart plots a month index, so its left edge is the month's first day.
            ChartPeriod.LAST_YEAR -> from.withDayOfMonth(1)
            ChartPeriod.LAST_6_MONTHS -> from
        }
    }


    private val _selectedExercise = MutableStateFlow<Long?>(null)
    private val _selectedPeriod = MutableStateFlow(ChartPeriod.LAST_12_WEEKS)
    private val _allExercises = MutableStateFlow<List<ExerciseOption>>(emptyList())

    // All-history sets and their PRs, computed once; period narrowing happens in PrCalculator.periodBests.
    private val _prHistory = MutableStateFlow(PrHistory())
    private val _today = MutableStateFlow(_uiState.value.today)
    /** Bumped on resume and retry: a set logged in Log while this screen sat in the background changes key lifts. */
    private val _keyLiftRefresh = MutableStateFlow(0L)

    // Skrivninger der endnu ikke er emitteret tilbage; flowet må ikke overskrive optimistiske valg.
    private var pendingKeyLiftSaves = 0

    init {
        setupExercisesFlow()
        setupPrHistoryFlow()
        loadPrs()
        setupPrFlow()
        setupExerciseFilterFlow()
        setupRelativeStrengthFlow()
        setupRpeAdherenceFlow()
        setupFrequencyFlow()
        setupKeyLiftPrFlow()
    }

    // PR-07. Weigh-ins reach MAX_GAP_DAYS before the window so a left-edge session can still
    // sit between two measurements.
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupRelativeStrengthFlow() {
        val selectionFlow = combine(_selectedPeriod, _selectedExercise, _today) { period, exId, today ->
            SelectionInfo(period, exId, windowStart(period), today)
        }.distinctUntilChanged()

        selectionFlow.flatMapLatest { sel ->
            // The window can start a month before the chip's weeks imply: fetch the actual span.
            val pointsFlow = if (sel.exerciseId == null) {
                flowOf(emptyList<Session1RMPoint>())
            } else {
                analyticsRepository.getSession1RMProgression(
                    sel.exerciseId,
                    fetchWeeksForWindow(sel.startDate, sel.today)
                )
            }
            combine(
                pointsFlow,
                analyticsRepository.getBodyweightInRange(
                    sel.startDate.minusDays(RelativeStrengthCalculator.MAX_GAP_DAYS),
                    sel.today
                )
            ) { points, weighIns ->
                RelativeStrengthCalculator.compute(
                    points = points,
                    weighIns = weighIns,
                    startDate = sel.startDate,
                    periodWeeks = sel.period.weeks,
                    today = sel.today
                )
            }.flowOn(defaultDispatcher)
        }.onEach { trend ->
            _uiState.update { it.copy(relativeStrength = trend) }
        }.launchIn(viewModelScope)
    }

    // Whole-body, period-scoped hard sets: missing RPE resolves to 8.0 (HardSetConstants).
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupRpeAdherenceFlow() {
        combine(_selectedPeriod, _today) { period, today -> period to today }
            .flatMapLatest { (period, today) ->
                val start = windowStart(period)
                analyticsRepository.getRpeSamples(start, today)
                    .map { samples ->
                        samples.count {
                            !it.date.isBefore(start) && HardSetConstants.isHardSet(it.actualRpe)
                        }
                    }
            }.flowOn(defaultDispatcher).onEach { hardSets ->
                _uiState.update { it.copy(hardSets = hardSets) }
                clearLoadingWhenStatsEmitted()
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
                clearLoadingWhenStatsEmitted()
            }.launchIn(viewModelScope)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupKeyLiftPrFlow() {
        combine(
            userPreferencesRepository.getPinnedKeyLiftIds(),
            trainingProgramRepository.getActiveProgramFlow(),
            _selectedPeriod,
            _today,
            _keyLiftRefresh
        ) { pinnedIds, program, period, _, _ ->
            Triple(pinnedIds, program, period)
        }.flatMapLatest { (pinnedIds, program, period) ->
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
                val since = windowStart(period)
                val periodSets = rawSets.filter { !it.date.isBefore(since) }
                val prs = ActualRepPrCalculator.calculateAll(periodSets)
                val prMap = prs.associateBy { it.exerciseId }
                // Same 1-12 rep gate as ActualRepPrCalculator; 15 reps once read as a 163.7 kg e1RM.
                val scoredSets = periodSets.filter {
                    OneRMCalculator.isReliableSet(it.weight, it.reps)
                }
                val weighIns = analyticsRepository.getBodyweightInRange(
                    since.minusDays(RelativeStrengthCalculator.MAX_GAP_DAYS),
                    today()
                ).first()
                val sortedWeighIns = weighIns.filter { it.kg > 0f }.sortedBy { it.date }
                // #86g: PR kræver en målbar base før vinduet; uden den er der intet at slå.
                val bestBeforeWindow = rawSets
                    .filter { it.date.isBefore(since) && OneRMCalculator.isReliableSet(it.weight, it.reps) }
                    .groupBy { it.exerciseId }
                    .mapValues { (_, sets) ->
                        val dayBests = sets.groupBy { it.date }.mapNotNull { (_, sameDay) ->
                            val dayMax = sameDay.maxOfOrNull { it.weight } ?: 0.0
                            sameDay.filter { !HardSetConstants.isWarmup(it.weight, dayMax) }
                                .maxOfOrNull { OneRMCalculator.estimate1RM(it.weight, it.reps, it.rpe) }
                        }
                        dayBests.maxOrNull() ?: 0.0
                    }
                val bestInWindow = scoredSets
                    .groupBy { it.exerciseId }
                    .mapValues { (_, sets) ->
                        val dayBests = sets.groupBy { it.date }.mapNotNull { (_, sameDay) ->
                            val dayMax = sameDay.maxOfOrNull { it.weight } ?: 0.0
                            sameDay.filter { !HardSetConstants.isWarmup(it.weight, dayMax) }
                                .maxOfOrNull { OneRMCalculator.estimate1RM(it.weight, it.reps, it.rpe) }
                        }
                        dayBests.maxOrNull() ?: 0.0
                    }
                val names = if (targetIds.isNotEmpty()) {
                    exerciseRepository.getExercisesByIds(targetIds).associateBy { it.id }
                } else {
                    emptyMap()
                }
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
                        isPr = bestBeforeWindow[id]?.let { before ->
                            PrCalculator.isNewPr(bestInWindow[id] ?: 0.0, before)
                        } ?: false
                    )
                }

                emit(KeyLiftSnapshot(rows = rows, activeIds = targetIds))
            }.catch { e ->
                // Inde i flatMapLatest: en fejlet læsning dræber ikke combine, næste ændring prøver igen.
                Log.e("Analytics", "Failed to load key lifts", e)
            }
        }.flowOn(ioDispatcher).onEach { snapshot ->
            // En igangværende skrivning er endnu ikke emitteret tilbage: bevar brugerens valg.
            _uiState.update { state ->
                if (pendingKeyLiftSaves > 0) state.copy(keyLifts = snapshot.rows)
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
        viewModelScope.launch {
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
        combine(_prHistory, _selectedPeriod, _allExercises, _today) { history, period, exercises, _ ->
            if (exercises.isEmpty()) return@combine emptyList()
            val names = exercises.associate { it.id to it.name }
            PrCalculator.periodBests(history.sets, history.prs, since = windowStart(period), limit = PR_CARD_LIMIT)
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
        }.onEach { rows ->
            _uiState.update { it.copy(recentPrs = rows) }
        }.launchIn(viewModelScope)
    }

    private fun setupExerciseFilterFlow() {
        combine(_allExercises, _selectedPeriod, _today) { all, period, today ->
            Triple(all, period, today)
        }
            // Drop the empty seed emission: nothing to choose from, so nothing to publish.
            .filter { (all, _, _) -> all.isNotEmpty() }
            .debounce(300L)
            .flatMapLatest { (all, period, end) ->
                val start = chartPeriodRange(period, end).first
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
                    .sortedWith(compareByDescending<ExerciseOption> { it.sessionCount }
                        .thenByDescending { it.hasHistory }.thenBy { it.name })

                val current = _selectedExercise.value
                val newSelection = current?.takeIf { id -> enriched.any { it.id == id } }
                    ?: enriched.firstOrNull()?.id
                if (newSelection != _selectedExercise.value) {
                    _selectedExercise.value = newSelection
                }
                // Whole library, not filtered by period: a lift trained outside the period must stay selectable.
                _uiState.update { it.copy(availableExercises = enriched) }
            }.launchIn(viewModelScope)
    }

    fun onEvent(event: AnalyticsEvent) {
        when (event) {
            is AnalyticsEvent.SelectPeriod -> {
                if (event.period == _selectedPeriod.value) return
                // Null the period stats first: a stale value would let the first new flow end the spinner.
                _uiState.update {
                    it.copy(
                        selectedPeriod = event.period,
                        isLoading = true,
                        hardSets = null,
                        frequency = null
                    )
                }
                _selectedPeriod.value = event.period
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
        pendingKeyLiftSaves++
        viewModelScope.launch {
            try {
                userPreferencesRepository.savePinnedKeyLiftIds(updated)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("Analytics", "Failed to save pinned key lift ids", e)
            } finally {
                pendingKeyLiftSaves--
            }
        }
    }

    /** Opens on today: a weigh-in belongs to the day it was taken, never to a future one. */
    fun openBodyweightSheet() {
        val date = today()
        _uiState.update { it.copy(bodyweightSheet = BodyweightSheetState(date)) }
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
        viewModelScope.launch(ioDispatcher) {
            try {
                val existing = analyticsRepository.getBodyweightOn(date)
                val latest = analyticsRepository.getLatestWeighIn(today())?.kg?.toDouble()
                _uiState.update { state ->
                    val sheet = state.bodyweightSheet
                    if (sheet == null || sheet.date != date) state
                    else state.copy(
                        bodyweightSheet = sheet.copy(
                            existingKg = existing,
                            latestKg = latest,
                            isResolving = false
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

    fun dismissBodyweightSheet() {
        _uiState.update { it.copy(bodyweightSheet = null) }
    }

    fun logBodyweight(weightKg: Double) {
        val sheet = _uiState.value.bodyweightSheet ?: return
        if (sheet.isResolving || sheet.date.isAfter(today())) return
        viewModelScope.launch(ioDispatcher) {
            try {
                analyticsRepository.logBodyweight(sheet.date, weightKg)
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
            }
        }
    }

    fun consumeBodyweightConfirmation() {
        _uiState.update { it.copy(bodyweightConfirmation = null) }
    }

    /** Opens the per-exercise sheet at once with the name, then fills it from the full set history. */
    fun openExerciseDetail(exerciseId: Long, exerciseName: String) {
        _uiState.update { it.copy(exerciseDetail = ExerciseDetailState(exerciseId, exerciseName)) }
        viewModelScope.launch(ioDispatcher) {
            val detail = try {
                val sets = analyticsRepository.getRawPrSetsForExercises(listOf(exerciseId))
                val program = trainingProgramRepository.getActiveProgramFlow().first()
                val slot = program?.let {
                    val days = trainingProgramRepository.getDaysWithSlotsForProgram(it.id).first()
                    nextRotationSlot(days, loggingRepository.getNextScheduledDayId(), exerciseId)
                }
                val since = windowStart(_selectedPeriod.value)
                // Per-date weigh-ins, so a lift outside Key lifts gets the row's own xBW resolution (#119).
                val weighIns = analyticsRepository.getBodyweightInRange(
                    since.minusDays(RelativeStrengthCalculator.MAX_GAP_DAYS),
                    today()
                ).first().filter { it.kg > 0f }.sortedBy { it.date }
                buildExerciseDetail(
                    exerciseId, exerciseName, sets, since, slot, weighIns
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
        loadAvailableExercises()
    }

    private fun today(): LocalDate =
        Instant.ofEpochMilli(timeSource.wallClockMs())
            .atZone(ZoneId.systemDefault())
            .toLocalDate()

    private companion object {
        // Past about eight rows the list stops being readable at arm's length.
        const val PR_CARD_LIMIT = 8
    }
}
