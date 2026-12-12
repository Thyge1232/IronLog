package com.example.mymenuapp.ui.screens.training.program.create

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.StarterSplitId
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.today
import com.example.mymenuapp.domain.volume.ProgramVolumeInputs
import com.example.mymenuapp.domain.volume.VolumeCockpitHost
import com.example.mymenuapp.ui.screens.training.volume.BlockSyncSummary
import com.example.mymenuapp.ui.screens.training.volume.VolumeCockpitEditorHost
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

// ─── VIEWMODEL ──────────────────────────────────────────────────────────────
@HiltViewModel
class ProgramBuilderViewModel @Inject constructor(
    @Named("ironlog_json") private val json: Json,
    repository: ProgramRepository,
    exerciseRepository: ExerciseRepository,
    trainingProgramRepository: TrainingProgramRepository,
    private val loggingRepository: LoggingRepository,
    targetRepository: MuscleGroupTargetRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
    private val timeSource: TimeSource,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
    @Named("default_dispatcher") defaultDispatcher: CoroutineDispatcher = ioDispatcher,
) : ViewModel(), VolumeCockpitHost, VolumeCockpitEditorHost {

    /** The screen's date comes from the injected clock, not `LocalDate.now()` (R6:LOGIC-018d). */
    val today: LocalDate
        get() = timeSource.today()

    private val _uiState = MutableStateFlow(ProgramBuilderUiState())
    val uiState = _uiState.asStateFlow()

    private val _deleteConfirmDayId = MutableStateFlow<Long?>(null)
    val deleteConfirmDayId: StateFlow<Long?> = _deleteConfirmDayId.asStateFlow()

    /** The day the library returns exercises to; the id follows the autosave's rename (K3:DATA-04). */
    val pendingAddExerciseDayId: StateFlow<Long?> =
        savedStateHandle.getStateFlow(KEY_PENDING_ADD_EXERCISE_DAY_ID, null)

    val pendingReplaceDayId: StateFlow<Long?> =
        savedStateHandle.getStateFlow(KEY_PENDING_REPLACE_DAY_ID, null)

    val pendingReplaceSlotId: StateFlow<Long?> =
        savedStateHandle.getStateFlow(KEY_PENDING_REPLACE_SLOT_ID, null)

    private val _pendingRpeCustom = MutableStateFlow<PendingRpeCustom?>(null)
    val pendingRpeCustom: StateFlow<PendingRpeCustom?> = _pendingRpeCustom.asStateFlow()

    private val _invalidInputEvent = MutableSharedFlow<Unit>()
    val invalidInputEvent = _invalidInputEvent.asSharedFlow()

    private val _saveSuccess = MutableSharedFlow<Long>(extraBufferCapacity = 1)
    val saveSuccess = _saveSuccess.asSharedFlow()

    val jsonParser: Json = json

    private val _snackbarEvent = MutableSharedFlow<BuilderSnackbar>(extraBufferCapacity = 1)
    override val snackbarEvent: Flow<BuilderSnackbar> = _snackbarEvent.asSharedFlow()

    private val _exerciseRestSeconds = MutableStateFlow<Map<Long, Int>>(emptyMap())
    val exerciseRestSeconds: StateFlow<Map<Long, Int>> = _exerciseRestSeconds.asStateFlow()
    private val _defaultRestTimerSeconds = MutableStateFlow(180)
    val defaultRestTimerSeconds: StateFlow<Int> = _defaultRestTimerSeconds.asStateFlow()
    private val _postPeakStraightSetsDropPct = MutableStateFlow(10)

    private val saver = ProgramBuilderSaver(json, repository, _uiState)
    private val undoManager = ProgramBuilderUndo(_uiState)
    override val canUndo: StateFlow<Boolean> = undoManager.canUndo

    private val persistence: ProgramBuilderPersistence = ProgramBuilderPersistence(
        json = json,
        repository = repository,
        exerciseRepository = exerciseRepository,
        trainingProgramRepository = trainingProgramRepository,
        ioDispatcher = ioDispatcher,
        timeSource = timeSource,
        savedStateHandle = savedStateHandle,
        scope = viewModelScope,
        uiState = _uiState,
        deleteConfirmDayId = _deleteConfirmDayId,
        pendingRpeCustom = _pendingRpeCustom,
        saveSuccess = _saveSuccess,
        snackbarEvent = _snackbarEvent,
        saver = saver,
        undo = undoManager,
        commitActiveInput = { numpad.commitActiveInput() },
        onClearSession = {
            dayActions.cancelStarterApply()
            cockpitBridge.resetSession()
        }
    )

    private val slotActions: ProgramBuilderSlotActions = ProgramBuilderSlotActions(
        json = json,
        exerciseRepository = exerciseRepository,
        userPrefsRepository = userPrefsRepository,
        savedStateHandle = savedStateHandle,
        scope = viewModelScope,
        uiState = _uiState,
        snackbarEvent = _snackbarEvent,
        undo = undoManager,
        markEdited = { persistence.markEdited() },
        triggerAutoSave = { persistence.triggerAutoSave() },
        commitActiveInput = { numpad.commitActiveInput() }
    )

    private val dayActions: ProgramBuilderDayActions = ProgramBuilderDayActions(
        json = json,
        exerciseRepository = exerciseRepository,
        scope = viewModelScope,
        uiState = _uiState,
        deleteConfirmDayId = _deleteConfirmDayId,
        snackbarEvent = _snackbarEvent,
        undo = undoManager,
        markEdited = { persistence.markEdited() },
        triggerAutoSave = { persistence.triggerAutoSave() },
        commitActiveInput = { numpad.commitActiveInput() }
    )

    private val editHost: ProgramBuilderEditHost = object : ProgramBuilderEditHost {
        override fun pushUndo() = undoManager.pushUndo()
        override fun finalizeUndo() = undoManager.finalizeUndo()
        override fun triggerAutoSave() = persistence.triggerAutoSave()
        override fun notify(message: String, withUndo: Boolean) {
            viewModelScope.launch { _snackbarEvent.emit(BuilderSnackbar(message, withUndo = withUndo)) }
        }
        override fun updateExerciseSlot(
            dayId: Long,
            slotId: Long,
            autoSave: Boolean,
            update: (ExerciseSlotDraft) -> ExerciseSlotDraft
        ) = slotActions.updateExerciseSlot(dayId, slotId, autoSave, update)
    }

    private val numpad: ProgramBuilderNumpad = ProgramBuilderNumpad(
        _uiState, _pendingRpeCustom, _invalidInputEvent, viewModelScope, json, editHost
    )
    private val presets: ProgramBuilderPresets = ProgramBuilderPresets(
        _uiState, json, editHost, postPeakDropPct = { _postPeakStraightSetsDropPct.value }
    )

    private val cockpitBridge: ProgramBuilderCockpitBridge = ProgramBuilderCockpitBridge(
        json = json,
        targetRepository = targetRepository,
        userPrefsRepository = userPrefsRepository,
        timeSource = timeSource,
        defaultDispatcher = defaultDispatcher,
        scope = viewModelScope,
        uiState = _uiState,
        defaultRestTimerSeconds = _defaultRestTimerSeconds,
        undo = undoManager,
        host = editHost,
        markEdited = { persistence.markEdited() },
        commitActiveInput = { numpad.commitActiveInput() },
        updatePeriodization = ::updatePeriodization
    )

    init {
        cockpitBridge.startTargetCollectors()
        viewModelScope.launch {
            userPrefsRepository.observeAllExerciseRestSeconds()
                .catch { e -> Log.e("IronLog", "Exercise rest flow crashed", e); emit(emptyMap()) }
                .collect { _exerciseRestSeconds.value = it }
        }
        viewModelScope.launch {
            userPrefsRepository.userPreferencesFlow
                .map { it.postPeakStraightSetsDropPct }
                .distinctUntilChanged()
                .catch { e -> Log.e("IronLog", "Post-peak drop pct flow crashed", e); emit(10) }
                .collect { _postPeakStraightSetsDropPct.value = it }
        }
        cockpitBridge.startEffectiveTargetScaling()
    }

    suspend fun getPreviousNotesForExercise(exerciseId: Long): List<Pair<String, String>> =
        withContext(ioDispatcher) { loggingRepository.getPreviousNotesForExercise(exerciseId, today) }

    /** The last session's plan row for this slot, matched as [LoggingRepository.createSessionFromTemplate] does. */
    private suspend fun lastSessionRowForSlot(slotId: Long): PlannedExercise? = withContext(ioDispatcher) {
        val days = _uiState.value.days
        val day = days.firstOrNull { day -> day.exercises.any { it.id == slotId } }
            ?: return@withContext null
        val exerciseId = day.exercises.first { it.id == slotId }.exerciseId
        val occurrence = day.exercises.takeWhile { it.id != slotId }
            .count { it.exerciseId == exerciseId }
        loggingRepository.getLastCompletedExercisesForDay(day.id)
            .filter { it.exerciseId == exerciseId }
            .sortedBy { it.id }
            .getOrNull(occurrence)
    }

    /** Next session's reps; null means no history or edited since load so the sheet keeps the slot's reps. */
    suspend fun getNextSessionRepsForSlot(slotId: Long): Int? {
        val slot = _uiState.value.days.flatMap { it.exercises }.firstOrNull { it.id == slotId }
        if (slot?.loadedReps != null && slot.loadedReps != slot.reps) return null
        return lastSessionRowForSlot(slotId)?.nextSessionTargetReps?.takeIf { it > 0 }
    }

    /** Next session's RPE (IL-138); BLOCK_DEFAULT always follows the week's baseRpe (#143). */
    suspend fun getNextSessionRpeForSlot(slotId: Long): Float? {
        val slot = _uiState.value.days.flatMap { it.exercises }.firstOrNull { it.id == slotId }
        if (slot?.progressionPreset == ProgressionPreset.BLOCK_DEFAULT) return null
        return lastSessionRowForSlot(slotId)?.nextSessionTargetRpe?.takeIf { it > 0f }
    }

    /** Remembers the day before the screen switches to the library. */
    fun beginAddExercise(dayId: Long) {
        savedStateHandle[KEY_PENDING_REPLACE_DAY_ID] = null
        savedStateHandle[KEY_PENDING_REPLACE_SLOT_ID] = null
        savedStateHandle[KEY_PENDING_ADD_EXERCISE_DAY_ID] = dayId
    }

    /** Remembers the day and slot before switching to the library to replace an exercise. */
    fun beginReplaceExercise(dayId: Long, slotId: Long) {
        savedStateHandle[KEY_PENDING_ADD_EXERCISE_DAY_ID] = null
        savedStateHandle[KEY_PENDING_REPLACE_DAY_ID] = dayId
        savedStateHandle[KEY_PENDING_REPLACE_SLOT_ID] = slotId
    }

    // ─── UNDO ───────────────────────────────────────────────────────────────
    override fun undo() = undoManager.undo {
        persistence.markEdited()
        persistence.triggerAutoSave()
    }
    fun onNameEditEnd() = undoManager.onNameEditEnd()

    // ─── LOAD / SAVE / LIFECYCLE ────────────────────────────────────────────
    fun resetForNewProgram() = persistence.resetForNewProgram()
    fun loadProgram(programId: Long) = persistence.loadProgram(programId)
    fun activateProgram(onActivated: (Long) -> Unit = {}) = persistence.activateProgram(onActivated)
    fun saveProgramFinal() = persistence.saveProgramFinal()
    suspend fun flushPendingSaveSuspend() = persistence.flushPendingSaveSuspend()
    fun flushPendingSave() = persistence.flushPendingSave()
    override fun onCleared() { flushPendingSave(); super.onCleared() }

    // ─── DAY & PROGRAM ACTIONS ──────────────────────────────────────────────
    fun onProgramNameChange(newName: String) = dayActions.onProgramNameChange(newName)
    fun addDay() = dayActions.addDay()
    fun applyStarterSplit(splitId: StarterSplitId) = dayActions.applyStarterSplit(splitId)
    fun duplicateDay(dayId: Long) = dayActions.duplicateDay(dayId)
    fun removeDay(dayId: Long) = dayActions.removeDay(dayId)
    fun updateDayName(dayId: Long, newName: String) = dayActions.updateDayName(dayId, newName)
    fun toggleRestDay(dayId: Long) = dayActions.toggleRestDay(dayId)
    fun toggleDayExpanded(dayId: Long) = dayActions.toggleDayExpanded(dayId)
    fun reorderDayByKey(fromDayId: Long, toDayId: Long) = dayActions.reorderDayByKey(fromDayId, toDayId)
    fun requestDeleteDay(dayId: Long) = dayActions.requestDeleteDay(dayId)
    fun confirmDeleteDay() = dayActions.confirmDeleteDay()
    fun cancelDeleteDay() = dayActions.cancelDeleteDay()

    // ─── SLOT ACTIONS ───────────────────────────────────────────────────────
    fun updateExerciseSlot(
        dayId: Long,
        slotId: Long,
        autoSave: Boolean = true,
        update: (ExerciseSlotDraft) -> ExerciseSlotDraft
    ) = slotActions.updateExerciseSlot(dayId, slotId, autoSave, update)
    fun setWeightIncrement(dayId: Long, slotId: Long, incrementKg: Float) =
        slotActions.setWeightIncrement(dayId, slotId, incrementKg)
    fun setExerciseRestSeconds(exerciseId: Long, seconds: Int) =
        slotActions.setExerciseRestSeconds(exerciseId, seconds)
    fun onExerciseReplaced(dayId: Long, slotId: Long, newExerciseId: Long) =
        slotActions.onExerciseReplaced(dayId, slotId, newExerciseId)
    fun onExercisesBatchSelected(dayId: Long, exerciseIds: List<Long>) =
        slotActions.onExercisesBatchSelected(dayId, exerciseIds)
    fun applyNotes(dayId: Long, slotId: Long, notes: String?) =
        slotActions.applyNotes(dayId, slotId, notes)
    fun reorderExerciseByKey(fromSlotId: Long, toSlotId: Long) =
        slotActions.reorderExerciseByKey(fromSlotId, toSlotId)
    fun toggleSlotExpanded(slotUiKey: Long) = slotActions.toggleSlotExpanded(slotUiKey)
    fun onSlotDragStarted() = slotActions.onSlotDragStarted()
    fun removeExerciseFromDay(dayId: Long, slotId: Long) =
        slotActions.removeExerciseFromDay(dayId, slotId)

    // ─── CELL TAP / NUMPAD ──────────────────────────────────────────────────
    fun onCellTapped(dayId: Long, slotId: Long, field: SlotField) = numpad.onCellTapped(dayId, slotId, field)
    fun confirmRpeCustom() = numpad.confirmRpeCustom()
    fun cancelRpeCustom() = numpad.cancelRpeCustom()
    fun onNumpadInput(value: String) = numpad.onNumpadInput(value)
    fun onNumpadBackspace() = numpad.onNumpadBackspace()
    fun onNumpadDone() = numpad.onNumpadDone()
    fun cancelActiveInput() = numpad.cancelActiveInput()
    fun onNumpadNext() = numpad.onNumpadNext()
    fun onNumpadContextAdd(target: ActiveInputTarget) = numpad.onNumpadContextAdd(target)
    fun onNumpadContextSub(target: ActiveInputTarget) = numpad.onNumpadContextSub(target)
    fun onSwipeStep(dayId: Long, slotId: Long, field: SlotField, multiplier: Int) =
        numpad.onSwipeStep(dayId, slotId, field, multiplier)

    // ─── PRESETS / PERIODIZATION ────────────────────────────────────────────
    fun applyPreset(dayId: Long, slotId: Long, preset: ProgressionPreset) =
        presets.applyPreset(dayId, slotId, preset)
    fun setDoubleProgressionRange(dayId: Long, slotId: Long, minReps: Int, maxReps: Int) =
        presets.setDoubleProgressionRange(dayId, slotId, minReps, maxReps)
    fun updatePeriodization(blockType: BlockType, progressionScheme: String, weekInBlock: Int) {
        persistence.markEdited()
        presets.updatePeriodization(blockType, progressionScheme, weekInBlock)
    }
    fun advancePeriodization() {
        persistence.markEdited()
        presets.advancePeriodization()
    }
    fun applyCustomStrategy(
        dayId: Long, slotId: Long,
        json: String, rpe: String, reps: String, increment: Float
    ) = presets.applyCustomStrategy(dayId, slotId, json, rpe, reps, increment)

    // ─── VOLUME COCKPIT BRIDGE ──────────────────────────────────────────────
    override val programId: Flow<Long?> = cockpitBridge.programId
    override val programInputs: Flow<ProgramVolumeInputs> = cockpitBridge.programInputs
    val volumeSummary: StateFlow<VolumeSummary> = cockpitBridge.volumeSummary
    fun saveMuscleGroupTargets(targets: Map<MuscleGroup, Int>) = cockpitBridge.saveMuscleGroupTargets(targets)
    override fun currentBaselines(): Map<MuscleGroup, Int> = cockpitBridge.currentBaselines()
    override fun hiddenMuscles(): Set<MuscleGroup> = cockpitBridge.hiddenMuscles()
    override fun activeBlock(): BlockType? = cockpitBridge.activeBlock()
    override fun saveMuscleTargets(targets: Map<MuscleGroup, Int>) = cockpitBridge.saveMuscleGroupTargets(targets)
    override fun toggleMuscleVisibility(muscle: MuscleGroup) = cockpitBridge.toggleMuscleVisibility(muscle)
    override fun setHiddenMuscleGroups(hidden: Set<MuscleGroup>) = cockpitBridge.setHiddenMuscleGroups(hidden)
    override fun setProgramWeekIndex(cycleIndex: Int) = cockpitBridge.setProgramWeekIndex(cycleIndex)
    fun openVolumeCockpit() = cockpitBridge.openVolumeCockpit()
    fun closeVolumeCockpit() = cockpitBridge.closeVolumeCockpit()
    override fun setRestDaysPerRotation(days: Int) = cockpitBridge.setRestDaysPerRotation(days)
    override fun blockSyncSummary(): BlockSyncSummary? = cockpitBridge.blockSyncSummary()
    override fun finishSupplierEditSession() = cockpitBridge.finishSupplierEditSession()
    override fun requestFocusDay(dayId: Long, slotId: Long) = cockpitBridge.requestFocusDay(dayId, slotId)
    override fun updateSlotSets(dayId: Long, slotId: Long, newSets: Int) =
        cockpitBridge.updateSlotSets(dayId, slotId, newSets)
    override fun updateSlotSets(
        dayId: Long,
        slotId: Long,
        newSets: Int,
        blockType: BlockType,
        weekInBlock: Int
    ) = cockpitBridge.updateSlotSets(dayId, slotId, newSets, blockType, weekInBlock)
    override fun onSave() = saveProgramFinal()
}
