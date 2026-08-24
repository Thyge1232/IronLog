package com.example.mymenuapp.ui.screens.training.volume

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.domain.volume.CycleWeek
import com.example.mymenuapp.domain.volume.LedgerRow
import com.example.mymenuapp.domain.volume.PlannedVolumeCalculator
import com.example.mymenuapp.domain.volume.ProgramVolumeInputs
import com.example.mymenuapp.domain.volume.VolumeCockpitHost
import com.example.mymenuapp.domain.volume.VolumeRowStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class VolumeCockpitViewModel @Inject constructor(
    private val targetsRepository: MuscleGroupTargetRepository,
    @Named("default_dispatcher") private val defaultDispatcher: CoroutineDispatcher,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val inputs = MutableStateFlow<ProgramVolumeInputs?>(null)
    private var bindJob: Job? = null
    fun bind(host: VolumeCockpitHost) {
        bindJob?.cancel()                                    // re-indgang akkumulerer ikke
        bindJob = viewModelScope.launch {
            // FUS-6 (fusionsplan §4, trin 3): cockpittet åbner på programmets uge — den uge
            // builderens række lige sagde. En gemt scrub nulstilles kun når den tilhører en
            // anden programposition ((blok, uge) er unik i cyklussen, så sammenligningen er
            // præcis); ellers bevares den. Scrub EFTER åbning er inspektion og røres ikke.
            val first = host.programInputs.first()
            val storedWeek = CyclePlan.cycle.getOrNull(selectedWeekIndex.value)
            if (storedWeek == null ||
                storedWeek.block != first.blockType ||
                storedWeek.weekInBlock != first.weekInBlock
            ) {
                savedStateHandle.set(
                    KEY_WEEK, CyclePlan.currentWeekIndex(first.blockType, first.weekInBlock) ?: 0
                )
            }
            inputs.value = first
            host.programInputs.drop(1).collect { inputs.value = it }
        }
    }

    // ── Persisted view-state: SavedStateHandle — overlever navigation og process death ──

    /** Restore-sikkerhed VED KILDEN: ugen coerceres her; alle forbrugere ser sikre værdier. */
    val selectedWeekIndex: StateFlow<Int> =
        savedStateHandle.getStateFlow(KEY_WEEK, 0)
            .map { it.coerceIn(0, CyclePlan.cycle.lastIndex) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val expandedRaw = savedStateHandle.getStateFlow<String?>(KEY_EXPANDED, null)
    val expandedMuscle: StateFlow<MuscleGroup?> =
        expandedRaw.map { it?.let { n -> runCatching { MuscleGroup.valueOf(n) }.getOrNull() } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Læser KILDEN (handle — synkron), ikke den mappede flow (asynkron via
     *  viewModelScope). Dobbelttryk: andet tryk ser første tryks skrivning. */
    fun toggleExpanded(muscle: MuscleGroup) {
        savedStateHandle.set(KEY_EXPANDED,
            if (expandedRaw.value == muscle.name) null else muscle.name)
    }

    val viewMode: StateFlow<ViewMode> =
        savedStateHandle.getStateFlow(KEY_MODE, ViewMode.FOCUS.name)
            .map { runCatching { ViewMode.valueOf(it) }.getOrDefault(ViewMode.FOCUS) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, ViewMode.FOCUS)
    fun setViewMode(m: ViewMode) { savedStateHandle.set(KEY_MODE, m.name) }

    // FUS-9b: frysemaskinen (FOLD/SURFACE/FROZEN) og baseline-undo er slettet — BaselinesFold
    // er erstattet af den hostede MuscleTargetEditorSheet (FUS-3), som ejer sin egen guard.
    // Sorteringen er altid FOCUS/OVERBLIK; ingen frossen orden længere (kun skrevet af
    // enterBaselinesEditing, som ikke findes mere).

    // ── Baselines: DIREKT mod repo — ingen rundtur gennem builder-state ──
    val rawBaselines: StateFlow<Map<MuscleGroup, Int>> =
        targetsRepository.getAllTargetsFlow()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    // ── Ugevalg ──
    fun selectWeek(index: Int) {
        val coerced = index.coerceIn(0, CyclePlan.cycle.lastIndex)
        savedStateHandle.set(KEY_WEEK, coerced)
    }

    // ── State ──
    /** A2-2/A2-6: delta i sæt mod Week 1 — aritmetikken bor i computeDeltaLine. */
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
        val restDaysPerRotation: Int,      // chipsens valgte værdi (-1 = auto)
        val trainingDaysPerRotation: Int,  // A2-6: resolvede rotationsdage — Auto-teksten afleder sit tal herfra
        val isAuto: Boolean,
        val delta: DeltaLine?
    )

    val state: StateFlow<CockpitState?> =
        combine(inputs, rawBaselines, selectedWeekIndex, viewMode) {
                inp, bases, weekIdx, mode ->
            if (inp == null) return@combine null
            // JSON-parsning + fuldt gennemløb — ikke Main (repo-konvention).
            withContext(defaultDispatcher) {
                val wk = CyclePlan.cycle[weekIdx]          // allerede coerced ved kilden
                val unsorted = PlannedVolumeCalculator.computeLedger(inp, bases, wk)
                // FUS-9b: frysningen er væk — FOCUS/OVERBLIK sorterer direkte.
                val sorted = if (mode == ViewMode.FOCUS) unsorted.sortedWith(
                    compareByDescending<LedgerRow> { it.status != VolumeRowStatus.IN_BAND }
                        .thenByDescending { kotlin.math.abs(it.deltaPercent) }
                )
                else unsorted.sortedBy { it.muscle.ordinal }   // OVERBLIK: anatomisk
                val week1Rows = PlannedVolumeCalculator
                    .computeLedger(inp, bases, CyclePlan.cycle.first())
                val delta = computeDeltaLine(unsorted, week1Rows, CyclePlan.cycle.first())
                CockpitState(
                    week = wk,
                    currentIndex = CyclePlan.currentWeekIndex(inp.blockType, inp.weekInBlock),
                    rows = sorted,
                    inBandCount = unsorted.count { it.status == VolumeRowStatus.IN_BAND },
                    restDaysPerRotation = inp.restDaysPerRotation,
                    trainingDaysPerRotation = inp.trainingDaysPerRotation,
                    isAuto = inp.restDaysPerRotation < 0,
                    delta = delta
                )
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    enum class ViewMode { FOCUS, OVERBLIK }

    companion object {
        private const val KEY_WEEK = "vc_week"
        private const val KEY_MODE = "vc_mode"
        private const val KEY_EXPANDED = "vc_expanded"
    }
}

/**
 * A2-2/A2-6: ren funktion, så delta-aritmetikken kan enhedstestes uden Hilt.
 * totalTargets beregnes AF RÆKKERNE (samme computeLedger-output som UI viser) —
 * hero-tal og delta kan ikke divergere per konstruktion. Procenten er fjernet:
 * rækkefølgen af per-muskel-afrundinger gjorde den uforklarlig (1,40/1,10 giver
 * +27,3 %; summerede afrundede mål giver et andet tal; ingen af delene er "forkert").
 */
internal fun computeDeltaLine(
    selectedRows: List<LedgerRow>,
    week1Rows: List<LedgerRow>,
    week1: CycleWeek
): VolumeCockpitViewModel.DeltaLine? {
    if (selectedRows.isEmpty()) return null
    return VolumeCockpitViewModel.DeltaLine(
        totalTargets = selectedRows.sumOf { it.chain.target },
        week1Total = week1Rows.sumOf { it.chain.target },
        week1Multiplier = week1.multiplier
    )
}
