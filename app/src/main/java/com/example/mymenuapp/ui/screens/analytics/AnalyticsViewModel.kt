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


    private val _selectedPeriod = MutableStateFlow(ChartPeriod.LAST_12_WEEKS)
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

    // Lightweight weigh-in trend for the KPI tile and xBW toggle without querying 1RM progression.
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun setupBodyweightTrendFlow() {
        combine(_selectedPeriod, _today) { period, today ->
            period to today
        }.distinctUntilChanged().flatMapLatest { (period, today) ->
            val startDate = windowStart(period, today)
            analyticsRepository.getBodyweightInRange(
                startDate.minusDays(RelativeStrengthCalculator.MAX_GAP_DAYS),
                today
            ).map { weighIns ->
                RelativeStrengthCalculator.compute(
                    points = emptyList(),
                    weighIns = weighIns,
                    startDate = startDate,
                    periodWeeks = period.weeks,
                    today = today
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
                val start = windowStart(period, today)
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
                val start = windowStart(period, today)
                analyticsRepository.getSessionsPerDay(start, today)
                    .map { byDay ->
                        val effectiveStart = if (period == ChartPeriod.ALL) {
                            byDay.keys.minOrNull()?.let { minOf(it, today) } ?: today
                        } else {
                            start
                        }
                        TrainingFrequencyCalculator.compute(
                            sessionsByDay = byDay,
                            start = effectiveStart,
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
        ) { pinnedIds, program, period, today, _ ->
            KeyLiftQueryKey(pinnedIds, program, period, today)
        }.flatMapLatest { (pinnedIds, program, period, today) ->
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
                val since = windowStart(period, today)
                val periodSets = rawSets.filter { !it.date.isBefore(since) }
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
                    today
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
        val today: LocalDate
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
        combine(_prHistory, _selectedPeriod, _allExercises, _today) { history, period, exercises, today ->
            if (exercises.isEmpty()) return@combine emptyList()
            val names = exercises.associate { it.id to it.name }
            PrCalculator.periodBests(history.sets, since = windowStart(period, today), limit = PR_CARD_LIMIT)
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
    }
}
