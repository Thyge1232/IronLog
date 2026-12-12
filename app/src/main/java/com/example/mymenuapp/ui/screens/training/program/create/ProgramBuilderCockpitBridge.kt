package com.example.mymenuapp.ui.screens.training.program.create

import android.util.Log
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.computeEffectiveTarget
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.RotationCalculator
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.domain.volume.DayInput
import com.example.mymenuapp.domain.volume.ProgramVolumeInputs
import com.example.mymenuapp.domain.volume.SlotInput
import com.example.mymenuapp.ui.screens.training.volume.BlockSyncSummary
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

// ─── VOLUME COCKPIT & TARGET SCALING BRIDGE ─────────────────────────────────
internal class ProgramBuilderCockpitBridge(
    private val json: Json,
    private val targetRepository: MuscleGroupTargetRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    private val timeSource: TimeSource,
    defaultDispatcher: CoroutineDispatcher,
    private val scope: CoroutineScope,
    private val uiState: MutableStateFlow<ProgramBuilderUiState>,
    private val defaultRestTimerSeconds: MutableStateFlow<Int>,
    private val undo: ProgramBuilderUndo,
    private val host: ProgramBuilderEditHost,
    private val markEdited: () -> Unit,
    private val commitActiveInput: () -> Unit,
    private val updatePeriodization: (BlockType, String, Int) -> Unit,
) {
    private data class TargetScaleConfig(
        val blockType: BlockType,
        val weekInBlock: Int,
        val trainingCount: Int,
        val restCount: Int,
        val restDaysPerRotation: Int
    )

    private data class VolumeInputSource(
        val days: ImmutableList<WorkoutDayDraft>,
        val restDaysPerRotation: Int,
        val blockType: BlockType,
        val weekInBlock: Int,
        val hiddenMuscleGroups: Set<MuscleGroup>
    )

    private data class VolumeSummarySource(
        val days: ImmutableList<WorkoutDayDraft>,
        val baselines: Map<MuscleGroup, Int>,
        val hiddenMuscleGroups: Set<MuscleGroup>,
        val restDaysPerRotation: Int,
        val blockType: BlockType,
        val weekInBlock: Int
    )

    private val _baselines = MutableStateFlow<Map<MuscleGroup, Int>>(emptyMap())
    private val _hiddenMuscles = MutableStateFlow<Set<MuscleGroup>>(emptySet())
    private var isSupplierEditSessionActive = false
    /** Stepper target for the session: a back-off slot counts in back-offs, not top sets. */
    private var supplierStepperEditsBackoffs = false

    fun startTargetCollectors() {
        scope.launch {
            targetRepository.getAllTargetsFlow()
                .catch { e -> Log.e("IronLog", "Targets flow crashed", e); emit(emptyMap()) }
                .collect { _baselines.value = it }
        }
        scope.launch {
            userPrefsRepository.userPreferencesFlow
                .map { it.hiddenMuscleGroups to it.restTimerSeconds }.distinctUntilChanged()
                .collect { (hidden, defaultRest) ->
                    _hiddenMuscles.value = hidden
                    defaultRestTimerSeconds.value = defaultRest
                }
        }
    }

    fun startEffectiveTargetScaling() {
        scope.launch {
            combine(
                _baselines,
                _hiddenMuscles,
                uiState.map {
                    TargetScaleConfig(
                        blockType = it.blockType,
                        weekInBlock = it.weekInBlock,
                        trainingCount = it.days.count { d -> !d.isRestDay },
                        restCount = it.days.count { d -> d.isRestDay },
                        restDaysPerRotation = it.restDaysPerRotation
                    )
                }.distinctUntilChanged()
            ) { baselines, hidden, config ->
                val rotationDays = RotationCalculator.rotationLength(
                    trainingDays = config.trainingCount,
                    restDaysInList = config.restCount,
                    restDaysPerRotation = config.restDaysPerRotation
                )
                val multiplier = config.blockType.weekConfig(config.weekInBlock).volumeMultiplier
                val effective = MuscleGroup.entries.associateWith { m ->
                    computeEffectiveTarget(m, baselines[m], multiplier, rotationDays = rotationDays)
                }
                Triple(baselines, effective, hidden)
            }.collect { (baselines, effective, hidden) ->
                uiState.update {
                    it.copy(
                        muscleGroupTargetBaselines = baselines,
                        muscleGroupTargets = effective,
                        hiddenMuscleGroups = hidden
                    )
                }
            }
        }
    }

    fun resetSession() {
        isSupplierEditSessionActive = false
        supplierStepperEditsBackoffs = false
    }

    val programId: Flow<Long?> =
        uiState.map { it.originalProgramId ?: it.draftProgramId }.distinctUntilChanged()

    val programInputs: Flow<ProgramVolumeInputs> =
        uiState.map {
            VolumeInputSource(
                days = it.days,
                restDaysPerRotation = it.restDaysPerRotation,
                blockType = it.blockType,
                weekInBlock = it.weekInBlock,
                hiddenMuscleGroups = it.hiddenMuscleGroups
            )
        }
            .distinctUntilChanged()
            .map { src ->
                ProgramVolumeInputs(
                    days = src.days.mapIndexed { i, d -> DayInput(d.id, d.name, i, isRestDay = d.isRestDay) },
                    slots = src.days.flatMap { d ->
                        d.exercises.map { s ->
                            SlotInput(
                                slotId = s.id,
                                exerciseId = s.exerciseId,
                                exerciseName = s.exerciseName,
                                primaryMuscles = s.primaryMuscles,
                                strategyJson = s.progressionStrategyJson,
                                rpe = s.rpe,
                                declaredSets = s.sets.toIntOrNull() ?: 0,
                                dayId = d.id,
                                followsWeekConfig = s.progressionPreset == ProgressionPreset.BLOCK_DEFAULT,
                                slotUiKey = s.uiKey
                            )
                        }
                    },
                    restDaysPerRotation = src.restDaysPerRotation,
                    blockType = src.blockType,
                    weekInBlock = src.weekInBlock,
                    hiddenMuscles = src.hiddenMuscleGroups
                )
            }
            .distinctUntilChanged()

    val volumeSummary: StateFlow<VolumeSummary> =
        uiState.map {
            VolumeSummarySource(
                days = it.days,
                baselines = it.muscleGroupTargetBaselines,
                hiddenMuscleGroups = it.hiddenMuscleGroups,
                restDaysPerRotation = it.restDaysPerRotation,
                blockType = it.blockType,
                weekInBlock = it.weekInBlock
            )
        }
            .distinctUntilChanged()
            .map { src ->
                val week = CyclePlan.cycle[
                    CyclePlan.currentWeekIndex(src.blockType, src.weekInBlock, clamp = true) ?: 0
                ]
                buildVolumeSummary(
                    src.days,
                    src.baselines,
                    src.hiddenMuscleGroups,
                    src.restDaysPerRotation,
                    week
                )
            }
            .flowOn(defaultDispatcher)
            .stateIn(
                scope = scope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = EMPTY_VOLUME_SUMMARY
            )

    fun saveMuscleGroupTargets(targets: Map<MuscleGroup, Int>) {
        scope.launch {
            runCatching { targetRepository.saveTargets(targets) }
                .onFailure { Log.e("IronLog", "Saving muscle targets failed", it) }
        }
    }

    fun currentBaselines(): Map<MuscleGroup, Int> = uiState.value.muscleGroupTargetBaselines
    fun hiddenMuscles(): Set<MuscleGroup> = uiState.value.hiddenMuscleGroups
    fun activeBlock(): BlockType? = uiState.value.blockType
    fun toggleMuscleVisibility(muscle: MuscleGroup) {
        scope.launch { userPrefsRepository.toggleMuscleVisibility(muscle) }
    }
    fun setHiddenMuscleGroups(hidden: Set<MuscleGroup>) {
        scope.launch { userPrefsRepository.setHiddenMuscleGroups(hidden) }
    }

    fun setProgramWeekIndex(cycleIndex: Int) {
        val week = CyclePlan.cycle.getOrNull(cycleIndex) ?: return
        updatePeriodization(week.block, uiState.value.progressionScheme, week.weekInBlock)
    }

    fun openVolumeCockpit() {
        commitActiveInput()
        uiState.update { it.copy(showVolumeCockpit = true) }
    }

    fun closeVolumeCockpit() {
        uiState.update { it.copy(showVolumeCockpit = false) }
    }

    fun setRestDaysPerRotation(days: Int) {
        undo.pushUndoForRestDaysStep(timeSource.wallClockMs())
        markEdited()
        uiState.update { it.copy(restDaysPerRotation = days.coerceIn(-1, 7), isDirty = true) }
        host.triggerAutoSave()
    }

    fun blockSyncSummary(): BlockSyncSummary? {
        val state = uiState.value
        val day = state.days.firstOrNull { it.id == state.expandedDayId } ?: state.days.firstOrNull()
            ?: return null
        val synced = day.exercises.filter { it.progressionPreset == ProgressionPreset.BLOCK_DEFAULT }
        return BlockSyncSummary(
            syncedCount = synced.size,
            totalCount = day.exercises.size,
            dayName = day.name,
            syncedExerciseNames = synced.map { it.exerciseName }
        )
    }

    fun finishSupplierEditSession() {
        if (isSupplierEditSessionActive) {
            isSupplierEditSessionActive = false
            supplierStepperEditsBackoffs = false
            undo.finalizeUndo()
        }
    }

    fun requestFocusDay(dayId: Long, slotId: Long) {
        uiState.update { it.copy(expandedDayId = dayId) }
    }

    fun updateSlotSets(dayId: Long, slotId: Long, newSets: Int) =
        updateSlotSets(
            dayId, slotId, newSets,
            uiState.value.blockType, uiState.value.weekInBlock
        )

    /** The cockpit may inspect another week than the builder; sets are read in the inspected week (K3:BUG-05). */
    fun updateSlotSets(
        dayId: Long,
        slotId: Long,
        newSets: Int,
        blockType: BlockType,
        weekInBlock: Int
    ) {
        val clamped = newSets.coerceAtLeast(1)
        val config = blockType.weekConfig(weekInBlock)
        if (!isSupplierEditSessionActive) {
            undo.pushUndo()
            isSupplierEditSessionActive = true
            val slot = uiState.value.days.firstOrNull { it.id == dayId }
                ?.exercises?.firstOrNull { it.id == slotId }
            supplierStepperEditsBackoffs = slot?.let { isBackoffSlot(json, it, config) } == true
            if (supplierStepperEditsBackoffs && slot?.progressionPreset != ProgressionPreset.CUSTOM) {
                host.notify("Editing back-offs makes this exercise Custom")
            }
        }
        host.updateExerciseSlot(dayId, slotId) { slot ->
            if (supplierStepperEditsBackoffs) slot.withBackoffCount(json, clamped, config)
            else slot.copy(sets = clamped.toString())
        }
    }
}

private val EMPTY_VOLUME_SUMMARY = VolumeSummary(
    rows = emptyList(),
    trainingDays = 0,
    restDays = 0,
    rotationDays = RotationCalculator.DEFAULT_LENGTH_DAYS,
    totalPlannedSets = 0,
    onTarget = false,
    teaser = "0 sets · on target",
    displayValue = "0 sets · baseline only"
)
