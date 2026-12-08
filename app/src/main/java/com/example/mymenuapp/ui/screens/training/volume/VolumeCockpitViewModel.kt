package com.example.mymenuapp.ui.screens.training.volume

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.domain.RotationCalculator
import com.example.mymenuapp.domain.RotationRange
import com.example.mymenuapp.domain.RotationSession
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.today
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.domain.volume.CycleWeek
import com.example.mymenuapp.domain.volume.LedgerRow
import com.example.mymenuapp.domain.volume.PlannedVolumeCalculator
import com.example.mymenuapp.domain.volume.ProgramVolumeInputs
import com.example.mymenuapp.domain.volume.VolumeCockpitHost
import com.example.mymenuapp.domain.volume.VolumeRowStatus
import com.example.mymenuapp.ui.components.displayName
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectIndexed
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class VolumeCockpitViewModel @Inject constructor(
    private val targetsRepository: MuscleGroupTargetRepository,
    @Named("default_dispatcher") private val defaultDispatcher: CoroutineDispatcher,
    private val savedStateHandle: SavedStateHandle,
    private val analyticsRepository: AnalyticsRepository,
    private val timeSource: TimeSource
) : ViewModel() {

    private val inputs = MutableStateFlow<ProgramVolumeInputs?>(null)
    private val actualByMuscle = MutableStateFlow<Map<MuscleGroup, Int>?>(null)
    private var bindJob: Job? = null
    private var actualsJob: Job? = null
    private var boundHost: VolumeCockpitHost? = null

    fun bind(host: VolumeCockpitHost) {
        boundHost = host
        bindJob?.cancel()
        bindJob = viewModelScope.launch {
            host.programInputs.collectIndexed { index, raw ->
                val cleaned = raw.withoutEmptyDays()
                if (index == 0) {
                    val storedWeek = CyclePlan.cycle.getOrNull(selectedWeekIndex.value)
                    if (storedWeek == null ||
                        storedWeek.block != cleaned.blockType ||
                        storedWeek.weekInBlock != cleaned.weekInBlock
                    ) {
                        savedStateHandle.set(
                            KEY_WEEK,
                            CyclePlan.currentWeekIndex(
                                cleaned.blockType,
                                cleaned.weekInBlock,
                                clamp = true
                            ) ?: 0
                        )
                    }
                }
                inputs.value = cleaned
            }
        }
        bindActuals(host)
    }

    fun unbind() {
        bindJob?.cancel()
        bindJob = null
        actualsJob?.cancel()
        actualsJob = null
        boundHost = null
    }

    private fun bindActuals(host: VolumeCockpitHost) {
        actualsJob?.cancel()
        actualsJob = viewModelScope.launch {
            val repository = analyticsRepository
            host.programId
                .flatMapLatest { programId ->
                    if (programId == null) {
                        flowOf<Map<MuscleGroup, Int>?>(null)
                    } else {
                        val today = timeSource.today()
                        combine(
                            inputs.filterNotNull(),
                            selectedWeekIndex,
                            repository.getCompletedSessionDays(
                                programId = programId,
                                since = today.minusDays(ROTATION_LOOKBACK_DAYS)
                            )
                        ) { inp, weekIndex, sessions -> Triple(inp, weekIndex, sessions) }
                            .map { (inp, weekIndex, sessions) ->
                                selectedWeekRange(inp, sessions, weekIndex, today)
                            }
                            .distinctUntilChanged()
                            .flatMapLatest { range ->
                                if (range == null) {
                                    flowOf<Map<MuscleGroup, Int>?>(null)
                                } else {
                                    repository.getMuscleVolume(range.start, range.end)
                                        .map { stats ->
                                            stats.associateBy({ it.muscleGroup }, { it.hardSets })
                                        }
                                }
                            }
                            .catch { e ->
                                Log.e("IronLog", "VolumeCockpit actual volume flow crashed", e)
                                emit(null)
                            }
                    }
                }
                .flowOn(defaultDispatcher)
                .collect { actualByMuscle.value = it }
        }
    }

    // ── Persisted view-state: SavedStateHandle ──
    val selectedWeekIndex: StateFlow<Int> =
        savedStateHandle.getStateFlow(KEY_WEEK, 0)
            .map { it.coerceIn(0, CyclePlan.cycle.lastIndex) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val expandedRaw = savedStateHandle.getStateFlow<String?>(KEY_EXPANDED, null)
    val expandedMuscle: StateFlow<MuscleGroup?> =
        expandedRaw.map { it?.let { n -> runCatching { MuscleGroup.valueOf(n) }.getOrNull() } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun retryLoad() {
        retryBaselines()
        boundHost?.let { bind(it) }
    }

    fun toggleExpanded(muscle: MuscleGroup) {
        savedStateHandle.set(KEY_EXPANDED,
            if (expandedRaw.value == muscle.name) null else muscle.name)
    }

    private val baselinesError = MutableStateFlow(false)
    private val retryTrigger = MutableStateFlow(0)

    fun retryBaselines() {
        retryTrigger.update { it + 1 }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val rawBaselines: StateFlow<Map<MuscleGroup, Int>> =
        retryTrigger.flatMapLatest {
            baselinesError.value = false
            targetsRepository.getAllTargetsFlow()
                .catch { e ->
                    Log.e("IronLog", "VolumeCockpit targets flow crashed", e)
                    baselinesError.value = true
                    emit(emptyMap())
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    // ── Ugevalg ──
    fun selectWeek(index: Int) {
        val coerced = index.coerceIn(0, CyclePlan.cycle.lastIndex)
        savedStateHandle.set(KEY_WEEK, coerced)
    }

    // ── State ──
    data class DeltaLine(
        val totalTargets: Int,
        val week1Total: Int,
        val week1Multiplier: Float
    ) {
        val setDelta: Int get() = totalTargets - week1Total
    }

    data class CockpitState(
        val week: CycleWeek,
        val currentIndex: Int?,
        val rows: List<LedgerRow>,
        val inBandCount: Int,
        val restDaysPerRotation: Int,
        /** LOGIC-015: dagslistens hviledage; > 0 gør rest-days-stepperen skrivebeskyttet. */
        val restDaysInList: Int,
        val trainingDaysPerRotation: Int,
        val rotationDays: Int,
        val isAuto: Boolean,
        val delta: DeltaLine?,
        val hasError: Boolean = false,
        val actualByMuscle: Map<MuscleGroup, Int>? = null
    ) {
        val hasTargets: Boolean get() = rows.isNotEmpty()
    }

    private data class Week1LedgerBundle(
        val inputs: ProgramVolumeInputs,
        val baselines: Map<MuscleGroup, Int>,
        val week1Rows: List<LedgerRow>
    )

    private data class SelectedLedgerBundle(
        val inputs: ProgramVolumeInputs,
        val week: CycleWeek,
        val sortedRows: List<LedgerRow>,
        val inBandCount: Int,
        val delta: DeltaLine?
    )

    private val week1Ledger: Flow<Week1LedgerBundle?> =
        combine(inputs, rawBaselines) { inp, bases ->
            if (inp == null) null else inp to bases
        }
            .distinctUntilChanged()
            .map { pair ->
                pair?.let { (inp, bases) ->
                    Week1LedgerBundle(
                        inputs = inp,
                        baselines = bases,
                        week1Rows = PlannedVolumeCalculator.computeLedger(inp, bases, CyclePlan.cycle.first())
                    )
                }
            }
            .flowOn(defaultDispatcher)

    private val selectedLedger: Flow<SelectedLedgerBundle?> =
        combine(week1Ledger, selectedWeekIndex) { base, weekIdx ->
            if (base == null) return@combine null
            val wk = CyclePlan.cycle[weekIdx]
            val unsorted = if (weekIdx == 0) {
                base.week1Rows
            } else {
                PlannedVolumeCalculator.computeLedger(base.inputs, base.baselines, wk)
            }
            val sorted = unsorted.sortedBy { it.muscle.displayName() } // VC-SORT: altid alfabetisk
            val delta = computeDeltaLine(unsorted, base.week1Rows, CyclePlan.cycle.first())
            SelectedLedgerBundle(
                inputs = base.inputs,
                week = wk,
                sortedRows = sorted,
                inBandCount = unsorted.inBandCount(),
                delta = delta
            )
        }.flowOn(defaultDispatcher)

    val state: StateFlow<CockpitState?> =
        combine(selectedLedger, baselinesError, actualByMuscle) { ledger, hasErr, actuals ->
            if (ledger == null) return@combine null
            val inp = ledger.inputs
            CockpitState(
                week = ledger.week,
                currentIndex = CyclePlan.currentWeekIndex(inp.blockType, inp.weekInBlock, clamp = true),
                rows = ledger.sortedRows,
                inBandCount = ledger.inBandCount,
                restDaysPerRotation = inp.restDaysPerRotation,
                restDaysInList = inp.restDaysInList,
                trainingDaysPerRotation = inp.trainingDaysPerRotation,
                rotationDays = RotationCalculator.rotationLength(
                    trainingDays = inp.trainingDaysPerRotation,
                    restDaysInList = inp.restDaysInList,
                    restDaysPerRotation = inp.restDaysPerRotation
                ),
                isAuto = inp.restDaysPerRotation < 0,
                delta = ledger.delta,
                hasError = hasErr,
                actualByMuscle = actuals
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    companion object {
        private const val KEY_WEEK = "vc_week"
        private const val KEY_EXPANDED = "vc_expanded"

        /** Længste rotation vinduet skal kunne rumme. */
        private const val LONGEST_ROTATION_DAYS = 14L

        /** Stripen går op til `cycle.lastIndex` uger tilbage; hver kræver en hel rotation med data. */
        private val ROTATION_LOOKBACK_DAYS = CyclePlan.cycle.lastIndex * LONGEST_ROTATION_DAYS
    }
}

internal fun computeDeltaLine(
    selectedRows: List<LedgerRow>,
    week1Rows: List<LedgerRow>,
    week1: CycleWeek
): VolumeCockpitViewModel.DeltaLine? {
    if (selectedRows.isEmpty()) return null
    return VolumeCockpitViewModel.DeltaLine(
        totalTargets = selectedRows.countedTargets(),
        week1Total = week1Rows.countedTargets(),
        week1Multiplier = week1.multiplier
    )
}

/** Samme filter som skærmens total (#47): muskler uden planlagt volumen tælles ikke. */
internal fun List<LedgerRow>.countedTargets(): Int =
    filter { it.planned > 0 }.sumOf { it.chain.target }

/** #76: en muskel uden planlagt volumen hører ikke i båndet, uanset hvilken række den fik. */
internal fun List<LedgerRow>.inBandCount(): Int =
    count { it.planned > 0 && it.status == VolumeRowStatus.IN_BAND }

/** Tomme dage er ikke træningsdage i builderens ark; cockpittet tæller dem ens (R3:LOGIC-010c). */
internal fun ProgramVolumeInputs.withoutEmptyDays(): ProgramVolumeInputs =
    copy(days = days.filter { day -> day.isRestDay || slots.any { it.dayId == day.dayId } })

/** Stregens uge → rotationen der lå dér; uger efter programmets nuværende uge har ingen data (#76). */
internal fun selectedWeekRange(
    inputs: ProgramVolumeInputs,
    sessions: List<RotationSession>,
    selectedWeekIndex: Int,
    today: LocalDate
): RotationRange? {
    val currentIndex = CyclePlan.currentWeekIndex(inputs.blockType, inputs.weekInBlock, clamp = true) ?: return null
    var weeksBack = currentIndex - selectedWeekIndex
    if (weeksBack < 0) return null
    var anchor = today
    while (weeksBack > 0) {
        anchor = rotationWindow(inputs, sessions, anchor, today).start.minusDays(1)
        weeksBack--
    }
    return rotationWindow(inputs, sessions, anchor, today)
}

private fun rotationWindow(
    inputs: ProgramVolumeInputs,
    sessions: List<RotationSession>,
    date: LocalDate,
    today: LocalDate
): RotationRange = RotationCalculator.windowContaining(
    sessions = sessions,
    trainingDays = inputs.trainingDaysPerRotation,
    restDaysPerRotation = inputs.restDaysPerRotation,
    restDaysInList = inputs.restDaysInList,
    date = date,
    today = today
)
