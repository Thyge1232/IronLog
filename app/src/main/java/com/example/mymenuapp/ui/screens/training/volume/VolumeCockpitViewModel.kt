package com.example.mymenuapp.ui.screens.training.volume

import android.util.Log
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
import kotlinx.coroutines.flow.catch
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
        bindJob?.cancel()
        bindJob = viewModelScope.launch {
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

    // ── Persisted view-state: SavedStateHandle ──
    val selectedWeekIndex: StateFlow<Int> =
        savedStateHandle.getStateFlow(KEY_WEEK, 0)
            .map { it.coerceIn(0, CyclePlan.cycle.lastIndex) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val expandedRaw = savedStateHandle.getStateFlow<String?>(KEY_EXPANDED, null)
    val expandedMuscle: StateFlow<MuscleGroup?> =
        expandedRaw.map { it?.let { n -> runCatching { MuscleGroup.valueOf(n) }.getOrNull() } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun toggleExpanded(muscle: MuscleGroup) {
        savedStateHandle.set(KEY_EXPANDED,
            if (expandedRaw.value == muscle.name) null else muscle.name)
    }

    val viewMode: StateFlow<ViewMode> =
        savedStateHandle.getStateFlow(KEY_MODE, ViewMode.FOCUS.name)
            .map { runCatching { ViewMode.valueOf(it) }.getOrDefault(ViewMode.FOCUS) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, ViewMode.FOCUS)
    fun setViewMode(m: ViewMode) { savedStateHandle.set(KEY_MODE, m.name) }

    // #6: Fejlhåndtering på baselines-flow
    private val baselinesError = MutableStateFlow(false)

    val rawBaselines: StateFlow<Map<MuscleGroup, Int>> =
        targetsRepository.getAllTargetsFlow()
            .catch { e ->
                Log.e("IronLog", "VolumeCockpit targets flow crashed", e)
                baselinesError.value = true
                emit(emptyMap())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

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
        val trainingDaysPerRotation: Int,
        val isAuto: Boolean,
        val delta: DeltaLine?,
        val hasError: Boolean = false
    ) {
        val hasTargets: Boolean get() = rows.isNotEmpty()
    }

    val state: StateFlow<CockpitState?> =
        combine(inputs, rawBaselines, selectedWeekIndex, viewMode, baselinesError) {
                inp, bases, weekIdx, mode, hasErr ->
            if (inp == null) return@combine null
            withContext(defaultDispatcher) {
                val wk = CyclePlan.cycle[weekIdx]
                val unsorted = PlannedVolumeCalculator.computeLedger(inp, bases, wk)
                val sorted = if (mode == ViewMode.FOCUS) unsorted.sortedWith(
                    compareByDescending<LedgerRow> { it.status != VolumeRowStatus.IN_BAND }
                        .thenByDescending { kotlin.math.abs(it.deltaPercent) }
                )
                else unsorted.sortedBy { it.muscle.ordinal }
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
                    delta = delta,
                    hasError = hasErr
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