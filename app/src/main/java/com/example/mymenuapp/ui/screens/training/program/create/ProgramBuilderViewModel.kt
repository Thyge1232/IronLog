package com.example.mymenuapp.ui.screens.training.program.create

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.computeEffectiveTarget
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.RotationCalculator
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.today
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.domain.volume.ProgramVolumeInputs
import com.example.mymenuapp.domain.volume.VolumeCockpitHost
import com.example.mymenuapp.ui.screens.training.volume.BlockSyncSummary
import com.example.mymenuapp.ui.screens.training.volume.VolumeCockpitEditorHost
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Named
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

// ─── VIEWMODEL ──────────────────────────────────────────────────────────────
@HiltViewModel
class ProgramBuilderViewModel @Inject constructor(
    @Named("ironlog_json") private val json: Json,
    private val repository: ProgramRepository,
    private val exerciseRepository: ExerciseRepository,
    private val trainingProgramRepository: TrainingProgramRepository,
    private val loggingRepository: LoggingRepository,
    private val targetRepository: MuscleGroupTargetRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
    private val timeSource: TimeSource,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel(), VolumeCockpitHost, VolumeCockpitEditorHost {

    /** The screen's date comes from the injected clock, not `LocalDate.now()` (R6:LOGIC-018d). */
    val today: LocalDate
        get() = timeSource.today()

    suspend fun getPreviousNotesForExercise(exerciseId: Long): List<Pair<String, String>> {
        return withContext(ioDispatcher) {
            loggingRepository.getPreviousNotesForExercise(exerciseId, today)
        }
    }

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

    /** The reps the log starts the next session with; null means no history or reps edited since load
     *  (the save drops the carry-over), so the sheet keeps the slot's own reps. */
    suspend fun getNextSessionRepsForSlot(slotId: Long): Int? {
        val slot = _uiState.value.days.flatMap { it.exercises }.firstOrNull { it.id == slotId }
        if (slot?.loadedReps != null && slot.loadedReps != slot.reps) return null
        return lastSessionRowForSlot(slotId)?.nextSessionTargetReps?.takeIf { it > 0 }
    }

    /** The RPE the log starts the next session with (IL-138); null keeps the slot's own RPE. */
    suspend fun getNextSessionRpeForSlot(slotId: Long): Float? =
        lastSessionRowForSlot(slotId)?.nextSessionTargetRpe?.takeIf { it > 0f }

    /** "Make active" (UX-017): lands the pending edits, activates the saved program, then tells the screen. */
    fun activateProgram(onActivated: (Long) -> Unit = {}) {
        refreshCanSave()
        if (!_uiState.value.canSave) return
        if (programDeletedDuringEdit) {
            reportProgramDeleted()
            return
        }
        viewModelScope.launch {
            try {
                autoSaveJob?.cancel()
                val programId = performSave() ?: run { reportProgramDeleted(); return@launch }
                trainingProgramRepository.activateProgram(programId)
                _uiState.update { it.copy(originalIsActive = true) }
                _snackbarEvent.emit(BuilderSnackbar("Program activated"))
                onActivated(programId)
            } catch (e: Exception) {
                _snackbarEvent.emit(BuilderSnackbar("Could not activate the program. Check storage."))
            }
        }
    }

    private val _uiState = MutableStateFlow(ProgramBuilderUiState())
    val uiState = _uiState.asStateFlow()

    private val _deleteConfirmDayId = MutableStateFlow<Long?>(null)
    val deleteConfirmDayId: StateFlow<Long?> = _deleteConfirmDayId.asStateFlow()

    /** The day the library returns exercises to; the id follows the autosave's rename (K3:DATA-04). */
    val pendingAddExerciseDayId: StateFlow<Long?> =
        savedStateHandle.getStateFlow(KEY_PENDING_ADD_EXERCISE_DAY_ID, null)

    /** Remembers the day before the screen switches to the library. */
    fun beginAddExercise(dayId: Long) {
        savedStateHandle[KEY_PENDING_ADD_EXERCISE_DAY_ID] = dayId
    }

    private val _pendingRpeCustom = MutableStateFlow<PendingRpeCustom?>(null)
    val pendingRpeCustom: StateFlow<PendingRpeCustom?> = _pendingRpeCustom.asStateFlow()
    
    private var editVersion = 0L
    private var savedVersion = 0L
    private var inFlightFlushVersion: Long? = null

    private var autoSaveJob: Job? = null

    private val saveMutex = Mutex()

    private val _invalidInputEvent = MutableSharedFlow<Unit>()
    val invalidInputEvent = _invalidInputEvent.asSharedFlow()

    private val _saveSuccess = MutableSharedFlow<Long>(extraBufferCapacity = 1)
    val saveSuccess = _saveSuccess.asSharedFlow()

    val jsonParser: Json = json

    private val _snackbarEvent = MutableSharedFlow<BuilderSnackbar>(extraBufferCapacity = 1)
    override val snackbarEvent: Flow<BuilderSnackbar> = _snackbarEvent.asSharedFlow()

    private val editHost = object : ProgramBuilderEditHost {
        override fun pushUndo() = this@ProgramBuilderViewModel.pushUndo()
        override fun finalizeUndo() = this@ProgramBuilderViewModel.finalizeUndo()
        override fun triggerAutoSave() = this@ProgramBuilderViewModel.triggerAutoSave()
        override fun notify(message: String, withUndo: Boolean) {
            viewModelScope.launch { _snackbarEvent.emit(BuilderSnackbar(message, withUndo = withUndo)) }
        }
        override fun updateExerciseSlot(
            dayId: Long,
            slotId: Long,
            autoSave: Boolean,
            update: (ExerciseSlotDraft) -> ExerciseSlotDraft
        ) = this@ProgramBuilderViewModel.updateExerciseSlot(dayId, slotId, autoSave, update)
    }
    private val numpad = ProgramBuilderNumpad(_uiState, _pendingRpeCustom, _invalidInputEvent, viewModelScope, json, editHost)
    private val presets = ProgramBuilderPresets(_uiState, json, editHost)
    private val saver = ProgramBuilderSaver(json, repository, _uiState)


    // ─── UNDO (audit #1) — full-state snapshot stack, push on commit, never per keystroke ───
    private val undoStack = ArrayDeque<ProgramSnapshot>()
    private val _canUndo = MutableStateFlow(false)
    override val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private var nameEditOpen = false
    private var isSupplierEditSessionActive = false
    /** Stepperens mål for sessionen: et back-off-slot tælles i back-offs, ikke i topsættet. */
    private var supplierStepperEditsBackoffs = false
    /** Set once a save finds the program row gone; autosave must not recreate it (#78). */
    private var programDeletedDuringEdit = false

    private val _baselines = MutableStateFlow<Map<MuscleGroup, Int>>(emptyMap())
    private val _hiddenMuscles = MutableStateFlow<Set<MuscleGroup>>(emptySet())

    init {
        viewModelScope.launch {
            targetRepository.getAllTargetsFlow()
                .catch { e -> Log.e("IronLog", "Targets flow crashed", e); emit(emptyMap()) }
                .collect { _baselines.value = it }
        }
        viewModelScope.launch {
            userPrefsRepository.userPreferencesFlow
                .map { it.hiddenMuscleGroups }.distinctUntilChanged()
                .collect { _hiddenMuscles.value = it }
        }
        viewModelScope.launch {
            combine(
                _baselines, _hiddenMuscles,
                _uiState.map {
                    Triple(it.blockType to it.weekInBlock, it.days, it.restDaysPerRotation)
                }.distinctUntilChanged()
            ) { baselines, hidden, configTriple ->
                val (blockAndWeek, days, restDaysPerRotation) = configTriple
                val (blockType, weekInBlock) = blockAndWeek
                val rotationDays = RotationCalculator.rotationLength(
                    trainingDays = days.count { !it.isRestDay },
                    restDaysInList = days.count { it.isRestDay },
                    restDaysPerRotation = restDaysPerRotation
                )
                val multiplier = blockType.weekConfig(weekInBlock).volumeMultiplier
                val effective = MuscleGroup.entries.associateWith { m ->
                    computeEffectiveTarget(m, baselines[m], multiplier, rotationDays = rotationDays)
                }
                Triple(baselines, effective, hidden)
            }.collect { (baselines, effective, hidden) ->
                _uiState.update { it.copy(
                    muscleGroupTargetBaselines = baselines,
                    muscleGroupTargets = effective,
                    hiddenMuscleGroups = hidden
                ) }
            }
        }
    }

    fun saveMuscleGroupTargets(targets: Map<MuscleGroup, Int>) {
        viewModelScope.launch {
            runCatching { targetRepository.saveTargets(targets) }
                .onFailure { Log.e("IronLog", "Saving muscle targets failed", it) }
        }
    }

    override fun currentBaselines(): Map<MuscleGroup, Int> = _uiState.value.muscleGroupTargetBaselines
    override fun hiddenMuscles(): Set<MuscleGroup> = _uiState.value.hiddenMuscleGroups
    override fun activeBlock(): BlockType? = _uiState.value.blockType
    override fun saveMuscleTargets(targets: Map<MuscleGroup, Int>) = saveMuscleGroupTargets(targets)
    override fun toggleMuscleVisibility(muscle: MuscleGroup) {
        viewModelScope.launch { userPrefsRepository.toggleMuscleVisibility(muscle) }
    }

    override fun setProgramWeekIndex(cycleIndex: Int) {
        val week = CyclePlan.cycle.getOrNull(cycleIndex) ?: return
        updatePeriodization(week.block, _uiState.value.progressionScheme, week.weekInBlock)
    }

    fun openVolumeCockpit() { _uiState.update { it.copy(showVolumeCockpit = true) } }
    fun closeVolumeCockpit() { _uiState.update { it.copy(showVolumeCockpit = false) } }

    private var lastRestDaysPushTime = 0L

    override fun setRestDaysPerRotation(days: Int) {
        // Coalesce a held stepper into one undo entry.
        val now = timeSource.wallClockMs()
        if (now - lastRestDaysPushTime > 1_500L) {
            pushUndo()
            lastRestDaysPushTime = now
        }
        editVersion++
        _uiState.update { it.copy(restDaysPerRotation = days.coerceIn(-1, 7), isDirty = true) }
        triggerAutoSave()
    }

    private fun pushUndo() {
        val snap = snapshotOf(_uiState.value)
        if (undoStack.lastOrNull() == snap) return          // coalesce no-op re-entry
        undoStack.addLast(snap)
        while (undoStack.size > UNDO_LIMIT) undoStack.removeFirst()
        _canUndo.value = true
    }

    private fun finalizeUndo() {                            // drop snapshot if edit changed nothing
        if (undoStack.isNotEmpty() && undoStack.last() == snapshotOf(_uiState.value)) undoStack.removeLast()
        _canUndo.value = undoStack.isNotEmpty()
    }

    override fun undo() {
        val snap = undoStack.removeLastOrNull() ?: return
        _canUndo.value = undoStack.isNotEmpty()
        editVersion++
        _uiState.update {
            it.copy(
                days = snap.days, programName = snap.programName, autoSyncTargets = snap.autoSyncTargets,
                blockType = snap.blockType, weekInBlock = snap.weekInBlock,
                currentWeek = snap.currentWeek,
                progressionScheme = snap.progressionScheme,
                restDaysPerRotation = snap.restDaysPerRotation,
                activeInput = null, isDirty = true, canSave = evaluateCanSave(snap.programName, snap.days)
            )
        }
        // Undo must persist, or the pre-undo autosave stands on disk.
        triggerAutoSave()
    }

    fun onNameEditEnd() { if (nameEditOpen) { nameEditOpen = false; finalizeUndo() } }
    private fun clearUndo() {
        undoStack.clear()
        _canUndo.value = false
        nameEditOpen = false
        isSupplierEditSessionActive = false
    }

    // ─── RESET ──────────────────────────────────────────────────────────────
    private var entryInitialised = false

    /** Only the first entry into a new program resets; coming back from the library must keep the draft. */
    fun resetForNewProgram() {
        if (entryInitialised) return
        val autosavedId = savedStateHandle.get<Long>("autosaved_program_id")
        if (autosavedId != null && autosavedId > 0L) {
            loadProgram(autosavedId)
            return
        }
        entryInitialised = true
        programDeletedDuringEdit = false
        autoSaveJob?.cancel()
        clearUndo()
        _deleteConfirmDayId.value = null
        _pendingRpeCustom.value = null
        savedStateHandle[KEY_PENDING_ADD_EXERCISE_DAY_ID] = null
        editVersion = 0L
        savedVersion = 0L
        inFlightFlushVersion = null
        _uiState.value = ProgramBuilderUiState(isNewProgram = true)
    }

    // ─── REORDER ────────────────────────────────────────────────────────────
    fun reorderDayByKey(fromDayId: Long, toDayId: Long) {
        if (fromDayId == toDayId) return
        val dayIds = _uiState.value.days.map { it.id }
        if (fromDayId !in dayIds || toDayId !in dayIds) return
        pushUndo()
        editVersion++
        _uiState.update { state ->
            val mutableDays = state.days.toMutableList()
            val fromIndex = mutableDays.indexOfFirst { it.id == fromDayId }
            val toIndex = mutableDays.indexOfFirst { it.id == toDayId }
            val item = mutableDays.removeAt(fromIndex)
            mutableDays.add(toIndex, item)
            state.copy(days = mutableDays.toImmutableList(), isDirty = true)
        }
        triggerAutoSave()
    }

    fun applyNotes(dayId: Long, slotId: Long, notes: String?) {
        val slot = _uiState.value.days.firstOrNull { it.id == dayId }
            ?.exercises?.firstOrNull { it.id == slotId } ?: return
        if (slot.notes == notes?.takeIf { it.isNotBlank() }) return
        pushUndo()
        updateExerciseSlot(dayId, slotId) { current ->
            current.copy(notes = notes?.takeIf { it.isNotBlank() })
        }
    }

    fun reorderExerciseByKey(fromSlotId: Long, toSlotId: Long) {
        if (fromSlotId == toSlotId) return
        val day = _uiState.value.days.firstOrNull { candidate ->
            candidate.exercises.any { it.id == fromSlotId || it.uiKey == fromSlotId } &&
                candidate.exercises.any { it.id == toSlotId || it.uiKey == toSlotId }
        } ?: return
        pushUndo()
        editVersion++
        _uiState.update { state ->
            val updatedDays = state.days.map { candidate ->
                if (candidate.id != day.id) candidate
                else {
                    val mutableExercises = candidate.exercises.toMutableList()
                    val fromIndex = mutableExercises.indexOfFirst { it.id == fromSlotId || it.uiKey == fromSlotId }
                    val toIndex = mutableExercises.indexOfFirst { it.id == toSlotId || it.uiKey == toSlotId }
                    val item = mutableExercises.removeAt(fromIndex)
                    mutableExercises.add(toIndex, item)
                    candidate.copy(exercises = mutableExercises.toImmutableList())
                }
            }.toImmutableList()
            state.copy(days = updatedDays, isDirty = true)
        }
        triggerAutoSave()
    }

    // ─── DELETE DAY ─────────────────────────────────────────────────────────
    fun requestDeleteDay(dayId: Long) {
        _deleteConfirmDayId.value = dayId
    }

    fun confirmDeleteDay() {
        val id = _deleteConfirmDayId.value ?: return
        _deleteConfirmDayId.value = null
        removeDay(id)
    }

    fun cancelDeleteDay() {
        _deleteConfirmDayId.value = null
    }

    // ─── BATCH ADD EXERCISES ────────────────────────────────────────────────
    fun onExercisesBatchSelected(dayId: Long, exerciseIds: List<Long>) {
        if (exerciseIds.isEmpty()) return
        viewModelScope.launch {
            val exercises = exerciseRepository.getExercisesByIds(exerciseIds.toSet())
            val exerciseMap = exercises.associateBy { it.id }
            val state = _uiState.value
            if (state.days.none { it.id == dayId }) {
                savedStateHandle[KEY_PENDING_ADD_EXERCISE_DAY_ID] = null
                return@launch
            }

            val newSlots = exerciseIds.mapNotNull { id ->
                val ex = exerciseMap[id] ?: return@mapNotNull null
                ExerciseSlotDraft(
                    exerciseId = id,
                    exerciseName = ex.name,
                    brand = ex.brand,
                    equipment = ex.equipment?.name,
                    rpe = "%.1f".format(Locale.US, state.blockType.weekConfig(state.weekInBlock).baseRpe),
                    progressionStrategyJson = createBlockDefaultJsonForWeek(
                        json, "8", state.blockType, state.weekInBlock, ex.preferredIncrementKg
                    ),
                    progressionPreset = ProgressionPreset.BLOCK_DEFAULT,
                    preferredIncrementKg = ex.preferredIncrementKg,
                    primaryMuscles = ex.primaryMuscles
                ).withSetsFromStrategy(json, previousJson = null)
            }
            if (newSlots.isEmpty()) return@launch
            pushUndo()
            editVersion++
            _uiState.update { current ->
                current.copy(
                    days = current.days.map { day ->
                        if (day.id == dayId) day.copy(
                            exercises = (day.exercises + newSlots).toImmutableList(),
                            isRestDay = false
                        ) else day
                    }.toImmutableList(),
                    isDirty = true,
                    expandedDayId = dayId
                )
            }
            savedStateHandle[KEY_PENDING_ADD_EXERCISE_DAY_ID] = null
            triggerAutoSave()
        }
    }

    // ─── AUTO-SAVE ──────────────────────────────────────────────────────────
    /** Adding the first exercise makes an unnamed program worth keeping. */
    private fun refreshCanSave() {
        _uiState.update { it.copy(canSave = evaluateCanSave(it.programName, it.days)) }
    }

    private fun triggerAutoSave() {
        refreshCanSave()
        if (!_uiState.value.canSave || programDeletedDuringEdit) return

        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            _uiState.update { it.copy(lastSavedText = SavingLabel) }
            delay(AUTOSAVE_DEBOUNCE_MS)

            try {
                val versionAtStart = editVersion
                if (performSave() == null) {
                    _uiState.update { it.copy(lastSavedText = "Not saved") }
                    reportProgramDeleted()
                    return@launch
                }
                ensureActive()
                savedVersion = versionAtStart
                val time = SimpleDateFormat("HH:mm", Locale.US).format(Date(timeSource.wallClockMs()))
                _uiState.update {
                    it.copy(
                        isDirty = (editVersion != versionAtStart),
                        lastSavedText = "Saved $time"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("IronLog", "Autosave failed", e)
                _uiState.update { it.copy(lastSavedText = "Not saved") }
                _snackbarEvent.emit(
                    BuilderSnackbar("Autosave failed. Check storage and retry.", retry = RetryAction.SAVE)
                )
            }
        }
    }

    // ─── CELL TAP / NUMPAD ──────────────────────────────────────────────────
    fun onCellTapped(dayId: Long, slotId: Long, field: SlotField) = numpad.onCellTapped(dayId, slotId, field)
    fun confirmRpeCustom() = numpad.confirmRpeCustom()
    fun cancelRpeCustom() = numpad.cancelRpeCustom()
    fun onNumpadInput(value: String) = numpad.onNumpadInput(value)
    fun onNumpadBackspace() = numpad.onNumpadBackspace()
    fun onNumpadDone() = numpad.onNumpadDone()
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
        editVersion++
        presets.updatePeriodization(blockType, progressionScheme, weekInBlock)
    }
    fun advancePeriodization() {
        editVersion++
        presets.advancePeriodization()
    }
    override fun blockSyncSummary(): BlockSyncSummary? {
        val state = _uiState.value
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
    fun applyCustomStrategy(
        dayId: Long, slotId: Long,
        json: String, rpe: String, reps: String, increment: Float
    ) = presets.applyCustomStrategy(dayId, slotId, json, rpe, reps, increment)

    // ─── LOAD PROGRAM ───────────────────────────────────────────────────────
    fun loadProgram(programId: Long) {
        if (_uiState.value.originalProgramId == programId ||
            _uiState.value.draftProgramId == programId
        ) return
        entryInitialised = true
        programDeletedDuringEdit = false
        // A load must not inherit the previous draft's pending write, undo or open questions.
        autoSaveJob?.cancel()
        clearUndo()
        editVersion = 0L
        savedVersion = 0L
        inFlightFlushVersion = null
        _deleteConfirmDayId.value = null
        _pendingRpeCustom.value = null
        savedStateHandle[KEY_PENDING_ADD_EXERCISE_DAY_ID] = null

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, activeInput = null) }
            try {
                val program = repository.getProgramById(programId) ?: return@launch
                val blockType = BlockType.fromString(program.blockType ?: "")
                val weekInBlock = program.weekInBlock

                val daysWithSlots =
                    trainingProgramRepository.getDaysWithSlotsForProgram(programId).first()
                val allExerciseIds =
                    daysWithSlots.flatMap { it.slots.map { s -> s.exerciseId } }.toSet()
                val exerciseMap =
                    exerciseRepository.getExercisesByIds(allExerciseIds).associateBy { it.id }

                val dayDrafts = buildDayDrafts(
                    daysWithSlots, exerciseMap, blockType, weekInBlock
                )

                _uiState.update { state ->
                    state.copy(
                        programName = program.name,
                        days = dayDrafts,
                        isNewProgram = false,
                        originalProgramId = if (program.isDraft) null else programId,
                        draftProgramId = if (program.isDraft) programId else null,
                        isLoading = false,
                        isDirty = false,
                        canSave = evaluateCanSave(program.name, dayDrafts),
                        lastSavedText = if (program.isDraft) "Draft loaded" else "",
                        originalIsActive = program.isActive,
                        restDaysPerRotation = program.restDaysPerRotation,
                        progressionScheme = program.progressionScheme ?: "RPE-based",
                        currentWeek = program.currentWeek,
                        weekInBlock = weekInBlock,
                        blockType = blockType,
                        autoSyncTargets = program.autoSyncTargets,
                        expandedDayId = savedStateHandle.get<Long>("expanded_day_id")
                            ?.takeIf { expId -> dayDrafts.any { it.id == expId } }
                            ?: dayDrafts.firstOrNull()?.id
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // ─── SLOT UPDATE (med autoSave-kontrol) ─────────────────────────────────
    fun updateExerciseSlot(
        dayId: Long,
        slotId: Long,
        autoSave: Boolean = true,
        update: (ExerciseSlotDraft) -> ExerciseSlotDraft
    ) {
        editVersion++
        _uiState.update { state ->
            state.copy(
                isDirty = true,
                days = state.days.map { day ->
                    if (day.id != dayId) day
                    else day.copy(exercises = day.exercises.map { slot ->
                        if (slot.id == slotId) update(slot).withSyncedCustomJson() else slot
                    }.toImmutableList())
                }.toImmutableList()
            )
        }
        if (autoSave) triggerAutoSave()
    }

    /** A custom slot carries its own RPE and reps in the JSON, not only at the next save (R3:LOGIC-011a). */
    private fun ExerciseSlotDraft.withSyncedCustomJson(): ExerciseSlotDraft =
        if (progressionPreset == ProgressionPreset.CUSTOM) {
            copy(progressionStrategyJson = syncCustomStrategyJson(json, this) ?: progressionStrategyJson)
        } else this

    // ─── PROGRAM NAME / DAYS ────────────────────────────────────────────────
    fun onProgramNameChange(newName: String) {
        if (!nameEditOpen) { pushUndo(); nameEditOpen = true }
        editVersion++
        _uiState.update {
            it.copy(
                programName = newName,
                isDirty = true,
                canSave = evaluateCanSave(newName, it.days)
            )
        }
        triggerAutoSave()
    }

    fun addDay() {
        if (_uiState.value.days.size >= MAX_DAYS_PER_ROTATION) {
            viewModelScope.launch {
                _snackbarEvent.emit(
                    BuilderSnackbar("A program holds at most $MAX_DAYS_PER_ROTATION days")
                )
            }
            return
        }
        pushUndo()
        editVersion++
        _uiState.update { state ->
            val newDay = WorkoutDayDraft(name = "Day ${state.days.size + 1}")
            val updatedDays = (state.days + newDay).toImmutableList()
            state.copy(
                days = updatedDays,
                expandedDayId = newDay.id,
                isDirty = true,
                canSave = evaluateCanSave(state.programName, updatedDays)
            )
        }
        triggerAutoSave()
    }

    fun removeDay(dayId: Long) {
        val day = _uiState.value.days.firstOrNull { it.id == dayId } ?: return
        pushUndo()
        editVersion++
        _uiState.update { state ->
            val updatedDays = state.days.filter { it.id != dayId }.toImmutableList()
            state.copy(
                days = updatedDays,
                expandedDayId = if (state.expandedDayId == dayId) null else state.expandedDayId,
                isDirty = true,
                canSave = evaluateCanSave(state.programName, updatedDays)
            )
        }
        viewModelScope.launch {
            _snackbarEvent.emit(BuilderSnackbar("Deleted: ${day.name}", withUndo = true))
        }
        triggerAutoSave()
    }

    fun updateDayName(dayId: Long, newName: String) {
        val day = _uiState.value.days.firstOrNull { it.id == dayId } ?: return
        if (day.name == newName) return
        pushUndo()
        editVersion++
        _uiState.update { state ->
            state.copy(
                days = state.days.map { if (it.id == dayId) it.copy(name = newName) else it }
                    .toImmutableList(),
                isDirty = true
            )
        }
        triggerAutoSave()
    }

    fun toggleRestDay(dayId: Long) {
        val day = _uiState.value.days.find { it.id == dayId } ?: return
        if (day.exercises.isNotEmpty()) return
        pushUndo()
        editVersion++
        _uiState.update { state ->
            state.copy(
                days = state.days.map {
                    if (it.id == dayId) it.copy(isRestDay = !it.isRestDay) else it
                }.toImmutableList(),
                isDirty = true
            )
        }
        triggerAutoSave()
    }

    fun toggleDayExpanded(dayId: Long) {
        _uiState.update { it.copy(expandedDayId = if (it.expandedDayId == dayId) null else dayId) }
    }

    fun removeExerciseFromDay(dayId: Long, slotId: Long) {
        val slot = _uiState.value.days.find { it.id == dayId }
            ?.exercises?.find { it.id == slotId } ?: return
        pushUndo()
        editVersion++
        _uiState.update { state ->
            state.copy(
                days = state.days.map { day ->
                    if (day.id == dayId) day.copy(
                        exercises = day.exercises.filter { it.id != slotId }.toImmutableList()
                    ) else day
                }.toImmutableList(),
                isDirty = true
            )
        }
        viewModelScope.launch { _snackbarEvent.emit(BuilderSnackbar("Deleted: ${slot.exerciseName}", withUndo = true)) }
        triggerAutoSave()
    }

    private suspend fun performSave(): Long? = saveMutex.withLock {
        // NonCancellable: a save that reached the database must still hand its ids back to state.
        val outcome = withContext(NonCancellable + ioDispatcher) { saver.writeProgram() }
        if (outcome == null) {
            programDeletedDuringEdit = true
            return@withLock null
        }
        // Main thread: the undo stack is not thread-safe against pushUndo/undo.
        withContext(NonCancellable) { applySaveOutcome(outcome) }
        if (outcome.programId > 0L) {
            savedStateHandle["autosaved_program_id"] = outcome.programId
        }
        _uiState.value.expandedDayId?.let { expandedId ->
            savedStateHandle["expanded_day_id"] = expandedId
        }
        outcome.programId
    }

    private fun applySaveOutcome(outcome: SaveOutcome) {
        val hasRemap = outcome.dayIdMap.isNotEmpty() || outcome.slotIdMap.isNotEmpty()
        _uiState.update { currentState ->
            if (!hasRemap) currentState
            else currentState.copy(
                days = remapDays(currentState.days, outcome.dayIdMap, outcome.slotIdMap),
                expandedDayId = currentState.expandedDayId?.let { outcome.dayIdMap[it] ?: it },
                activeInput = currentState.activeInput?.remapped(outcome.dayIdMap, outcome.slotIdMap)
            )
        }
        if (!hasRemap) return
        remapUndoSnapshots(outcome.dayIdMap, outcome.slotIdMap)
        _deleteConfirmDayId.update { it?.let { id -> outcome.dayIdMap[id] ?: id } }
        val remappedPendingDayId = savedStateHandle.get<Long?>(KEY_PENDING_ADD_EXERCISE_DAY_ID)
            ?.let { id -> outcome.dayIdMap[id] ?: id }
        savedStateHandle[KEY_PENDING_ADD_EXERCISE_DAY_ID] = remappedPendingDayId
        _pendingRpeCustom.update { pending ->
            pending?.copy(
                dayId = outcome.dayIdMap[pending.dayId] ?: pending.dayId,
                slotId = outcome.slotIdMap[pending.slotId] ?: pending.slotId
            )
        }
    }

    /** Snapshots taken before a save still carry the temporary ids the save replaced.
     *  Main thread only: [undoStack] is an ArrayDeque and must not be touched from IO. */
    private fun remapUndoSnapshots(dayIdMap: Map<Long, Long>, slotIdMap: Map<Long, Long>) {
        for (index in undoStack.indices) {
            val snapshot = undoStack[index]
            undoStack[index] = snapshot.copy(days = remapDays(snapshot.days, dayIdMap, slotIdMap))
        }
    }

    /** Autosave already persists every edit; this retries a failed write and reports it. */
    fun saveProgramFinal() {
        refreshCanSave()
        if (!_uiState.value.canSave) return
        if (programDeletedDuringEdit) {
            reportProgramDeleted()
            return
        }
        viewModelScope.launch {
            try {
                autoSaveJob?.cancel()
                val versionAtStart = editVersion
                val savedId = performSave() ?: return@launch
                ensureActive()
                savedVersion = versionAtStart
                val time = SimpleDateFormat("HH:mm", Locale.US).format(Date(timeSource.wallClockMs()))
                _uiState.update {
                    it.copy(
                        isDirty = (editVersion != versionAtStart),
                        lastSavedText = "Saved $time"
                    )
                }
                _saveSuccess.emit(savedId)
            } catch (e: Exception) {
                _snackbarEvent.emit(BuilderSnackbar("Save failed. Check storage and retry.", retry = RetryAction.SAVE))
            }
        }
    }

    /** The screen is leaving: close an open numpad and write whatever still only lives in memory. */
    fun flushPendingSave() {
        autoSaveJob?.cancel()
        numpad.commitActiveInput()
        refreshCanSave()
        val versionToFlush = editVersion
        if (savedVersion == versionToFlush || inFlightFlushVersion == versionToFlush) return
        if (!_uiState.value.isDirty || !_uiState.value.canSave || programDeletedDuringEdit) return
        inFlightFlushVersion = versionToFlush
        viewModelScope.launch {
            try {
                if (performSave() == null) return@launch
                ensureActive()
                savedVersion = versionToFlush
                // The cancelled autosave left "Saving…" behind; the flip back to the builder must not.
                val time = SimpleDateFormat("HH:mm", Locale.US).format(Date(timeSource.wallClockMs()))
                _uiState.update {
                    it.copy(
                        isDirty = (editVersion != versionToFlush),
                        lastSavedText = "Saved $time"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("IronLog", "Flush on exit failed", e)
                _uiState.update { it.copy(lastSavedText = "Not saved") }
            } finally {
                if (inFlightFlushVersion == versionToFlush) {
                    inFlightFlushVersion = null
                }
            }
        }
    }

    /** The row is gone, so nothing can be written; saying so beats a retry that silently does nothing (#78). */
    private fun reportProgramDeleted() {
        viewModelScope.launch {
            _snackbarEvent.emit(
                BuilderSnackbar("This program no longer exists. Your changes cannot be saved.")
            )
        }
    }

    // ─── VOLUME COCKPIT-HOST ──────────────────────────────────────────────────
    override val programId: Flow<Long?> =
        uiState.map { it.originalProgramId ?: it.draftProgramId }.distinctUntilChanged()

    override val programInputs: Flow<ProgramVolumeInputs> =
        uiState.map { it.toProgramVolumeInputs() }.distinctUntilChanged()

    override fun finishSupplierEditSession() {
        if (isSupplierEditSessionActive) {
            isSupplierEditSessionActive = false
            supplierStepperEditsBackoffs = false
            finalizeUndo()
        }
    }

    override fun requestFocusDay(dayId: Long, slotId: Long) {
        _uiState.update { it.copy(expandedDayId = dayId) }
    }

    override fun updateSlotSets(dayId: Long, slotId: Long, newSets: Int) =
        updateSlotSets(
            dayId, slotId, newSets,
            _uiState.value.blockType, _uiState.value.weekInBlock
        )

    /** The cockpit may inspect another week than the builder; the sets are read in the inspected week (K3:BUG-05). */
    override fun updateSlotSets(
        dayId: Long,
        slotId: Long,
        newSets: Int,
        blockType: BlockType,
        weekInBlock: Int
    ) {
        val clamped = newSets.coerceAtLeast(1)
        val config = blockType.weekConfig(weekInBlock)
        if (!isSupplierEditSessionActive) {
            pushUndo()
            isSupplierEditSessionActive = true
            supplierStepperEditsBackoffs = _uiState.value.days
                .firstOrNull { it.id == dayId }
                ?.exercises?.firstOrNull { it.id == slotId }
                ?.let { isBackoffSlot(json, it, config) } == true
            val preset = _uiState.value.days.firstOrNull { it.id == dayId }
                ?.exercises?.firstOrNull { it.id == slotId }?.progressionPreset
            if (supplierStepperEditsBackoffs && preset != ProgressionPreset.CUSTOM) {
                viewModelScope.launch {
                    _snackbarEvent.emit(BuilderSnackbar("Editing back-offs makes this exercise Custom"))
                }
            }
        }
        updateExerciseSlot(dayId, slotId) { slot ->
            if (supplierStepperEditsBackoffs) slot.withBackoffCount(json, clamped, config)
            else slot.copy(sets = clamped.toString())
        }
    }

    override fun onSave() = saveProgramFinal()
}

private const val KEY_PENDING_ADD_EXERCISE_DAY_ID = "pending_add_exercise_day_id"
