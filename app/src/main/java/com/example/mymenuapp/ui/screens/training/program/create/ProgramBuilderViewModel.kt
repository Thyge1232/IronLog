package com.example.mymenuapp.ui.screens.training.program.create

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.data.models.computeEffectiveTarget
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.WeekConfig
import com.example.mymenuapp.domain.applyWeekConfig
import com.example.mymenuapp.domain.volume.CyclePlan
import com.example.mymenuapp.domain.volume.ProgramVolumeInputs
import com.example.mymenuapp.domain.volume.VolumeCockpitHost
import com.example.mymenuapp.ui.components.formatWeightInput
import com.example.mymenuapp.ui.screens.training.volume.VolumeCockpitEditorHost
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Named
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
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
) : ViewModel(), VolumeCockpitHost, VolumeCockpitEditorHost {

    suspend fun getPreviousNotesForExercise(exerciseId: Long): List<Pair<String, String>> {
        return withContext(ioDispatcher) {
            loggingRepository.getPreviousNotesForExercise(exerciseId, LocalDate.now())
        }
    }

    /** The reps the log starts the next session with, matched as [LoggingRepository.createSessionFromTemplate]
     *  does; null means no history, so the sheet keeps the slot's own reps. */
    suspend fun getNextSessionRepsForSlot(slotId: Long): Int? = withContext(ioDispatcher) {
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
            ?.nextSessionTargetReps
            ?.takeIf { it > 0 }
    }

    private val _uiState = MutableStateFlow(ProgramBuilderUiState())
    val uiState = _uiState.asStateFlow()

    private val _deleteConfirmDayId = MutableStateFlow<Long?>(null)
    val deleteConfirmDayId: StateFlow<Long?> = _deleteConfirmDayId.asStateFlow()

    private val _pendingRpeCustom = MutableStateFlow<PendingRpeCustom?>(null)
    val pendingRpeCustom: StateFlow<PendingRpeCustom?> = _pendingRpeCustom.asStateFlow()
    private var bufferedRpeStep = 0

    private var autoSaveJob: Job? = null

    private val saveMutex = Mutex()

    private val _invalidInputEvent = MutableSharedFlow<Unit>()
    val invalidInputEvent = _invalidInputEvent.asSharedFlow()

    private val _saveSuccess = MutableSharedFlow<Long>(extraBufferCapacity = 1)
    val saveSuccess = _saveSuccess.asSharedFlow()

    val jsonParser: Json = json

    private val _snackbarEvent = MutableSharedFlow<BuilderSnackbar>(extraBufferCapacity = 1)
    override val snackbarEvent: Flow<BuilderSnackbar> = _snackbarEvent.asSharedFlow()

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
                _uiState.map { it.blockType to it.weekInBlock }.distinctUntilChanged()
            ) { baselines, hidden, (blockType, weekInBlock) ->
                val multiplier = blockType.weekConfig(weekInBlock).volumeMultiplier
                val effective = MuscleGroup.entries.associateWith { m ->
                    computeEffectiveTarget(m, baselines[m], multiplier)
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
        val now = System.currentTimeMillis()
        if (now - lastRestDaysPushTime > 1_500L) {
            pushUndo()
            lastRestDaysPushTime = now
        }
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
        _uiState.update {
            it.copy(
                days = snap.days, programName = snap.programName, autoSyncTargets = snap.autoSyncTargets,
                blockType = snap.blockType, weekInBlock = snap.weekInBlock,
                currentWeek = snap.currentWeek,
                progressionScheme = snap.progressionScheme,
                restDaysPerRotation = snap.restDaysPerRotation,
                activeInput = null, isDirty = true, canSave = evaluateCanSave(snap.programName)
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
        entryInitialised = true
        programDeletedDuringEdit = false
        autoSaveJob?.cancel()
        clearUndo()
        _uiState.value = ProgramBuilderUiState(isNewProgram = true)
    }

    // ─── REORDER ────────────────────────────────────────────────────────────
    fun reorderDayByKey(fromDayId: Long, toDayId: Long) {
        if (fromDayId == toDayId) return
        val dayIds = _uiState.value.days.map { it.id }
        if (fromDayId !in dayIds || toDayId !in dayIds) return
        pushUndo()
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
            candidate.exercises.any { it.id == fromSlotId } &&
                candidate.exercises.any { it.id == toSlotId }
        } ?: return
        pushUndo()
        _uiState.update { state ->
            val updatedDays = state.days.map { candidate ->
                if (candidate.id != day.id) candidate
                else {
                    val mutableExercises = candidate.exercises.toMutableList()
                    val fromIndex = mutableExercises.indexOfFirst { it.id == fromSlotId }
                    val toIndex = mutableExercises.indexOfFirst { it.id == toSlotId }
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
            if (state.days.none { it.id == dayId }) return@launch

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
            triggerAutoSave()
        }
    }

    // ─── AUTO-SAVE ──────────────────────────────────────────────────────────
    private fun triggerAutoSave() {
        if (!_uiState.value.canSave || programDeletedDuringEdit) return

        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            _uiState.update { it.copy(lastSavedText = SavingLabel) }
            delay(AUTOSAVE_DEBOUNCE_MS)

            try {
                if (performSave() == null) {
                    _uiState.update { it.copy(lastSavedText = "Not saved") }
                    reportProgramDeleted()
                    return@launch
                }
                val time = SimpleDateFormat("HH:mm", Locale.US).format(Date())
                _uiState.update { it.copy(isDirty = false, lastSavedText = "Saved $time") }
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
    fun onCellTapped(dayId: Long, slotId: Long, field: SlotField) {
        finalizeUndo()
        if (field == SlotField.RPE && isBlockSynced(dayId, slotId)) {
            bufferedRpeStep = 0
            _pendingRpeCustom.value = PendingRpeCustom(dayId, slotId, opensInput = true)
            _uiState.update { it.copy(activeInput = null) }
            return
        }
        pushUndo()
        _uiState.update { it.copy(activeInput = ActiveInputTarget(dayId, slotId, field)) }
    }

    private fun isBlockSynced(dayId: Long, slotId: Long): Boolean {
        val preset = _uiState.value.days.firstOrNull { it.id == dayId }
            ?.exercises?.firstOrNull { it.id == slotId }?.progressionPreset ?: return false
        return preset == ProgressionPreset.BLOCK_DEFAULT || preset == ProgressionPreset.HIT_STANDARD
    }

    private fun hasSlot(dayId: Long, slotId: Long): Boolean =
        _uiState.value.days.any { day -> day.id == dayId && day.exercises.any { it.id == slotId } }

    /** Custom RPE detaches the slot from the block, so it is a confirmed choice (#76). */
    fun confirmRpeCustom() {
        val pending = _pendingRpeCustom.value ?: return
        _pendingRpeCustom.value = null
        pushUndo()
        updateExerciseSlot(pending.dayId, pending.slotId) {
            it.copy(progressionPreset = ProgressionPreset.CUSTOM)
        }
        if (pending.opensInput) {
            _uiState.update {
                it.copy(activeInput = ActiveInputTarget(pending.dayId, pending.slotId, SlotField.RPE))
            }
            return
        }
        val step = bufferedRpeStep
        bufferedRpeStep = 0
        if (step != 0) applyStep(ActiveInputTarget(pending.dayId, pending.slotId, SlotField.RPE), step)
    }

    fun cancelRpeCustom() {
        val pending = _pendingRpeCustom.value
        _pendingRpeCustom.value = null
        bufferedRpeStep = 0
        if (pending?.opensInput == true) _uiState.update { it.copy(activeInput = null) }
        finalizeUndo()
    }

    fun onNumpadInput(value: String) {
        val target = _uiState.value.activeInput ?: return
        if (target.field == SlotField.RPE && isBlockSynced(target.dayId, target.slotId)) {
            _pendingRpeCustom.value = PendingRpeCustom(target.dayId, target.slotId, opensInput = false)
            return
        }

        updateExerciseSlot(target.dayId, target.slotId, autoSave = false) { slot ->
            val current = when (target.field) {
                SlotField.WEIGHT -> slot.weight
                SlotField.SETS   -> slot.sets
                SlotField.REPS   -> slot.reps
                SlotField.RPE    -> slot.rpe
            }

            val candidate = if (target.isFirstKeystroke) value else current + value

            val isValid = when (target.field) {
                SlotField.SETS, SlotField.REPS ->
                    candidate.all { it.isDigit() } && (candidate.toIntOrNull() ?: 0) > 0
                SlotField.WEIGHT ->
                    candidate.matches(Regex("^\\d*\\.?\\d*$")) && candidate != "."
                SlotField.RPE ->
                    candidate.matches(Regex("^\\d*\\.?\\d*$")) && candidate != "." &&
                            (candidate.toFloatOrNull() ?: 0f) in 0f..10f
            }

            if (isValid) {
                when (target.field) {
                    SlotField.WEIGHT -> slot.copy(weight = candidate)
                    SlotField.SETS   -> slot.copy(sets = candidate)
                    SlotField.REPS   -> slot.copy(reps = candidate)
                    SlotField.RPE    -> slot.copy(rpe = candidate)
                }
            } else {
                viewModelScope.launch { _invalidInputEvent.emit(Unit) }
                slot
            }
        }

        if (target.isFirstKeystroke) {
            _uiState.update { it.copy(activeInput = it.activeInput?.copy(isFirstKeystroke = false)) }
        }
    }

    fun onNumpadBackspace() {
        val target = _uiState.value.activeInput ?: return
        if (target.field == SlotField.RPE && isBlockSynced(target.dayId, target.slotId)) {
            _pendingRpeCustom.value = PendingRpeCustom(target.dayId, target.slotId, opensInput = false)
            return
        }
        updateExerciseSlot(target.dayId, target.slotId) { slot ->
            when (target.field) {
                SlotField.WEIGHT -> slot.copy(weight = slot.weight.dropLast(1))
                SlotField.SETS   -> slot.copy(sets = slot.sets.dropLast(1))
                SlotField.REPS   -> slot.copy(reps = slot.reps.dropLast(1))
                SlotField.RPE    -> slot.copy(rpe = slot.rpe.dropLast(1))
            }
        }
    }

    fun onNumpadDone() {
        finalizeUndo()
        _uiState.update { it.copy(activeInput = null) }
        // Typing runs with autoSave off, so the session end is what lands the value on disk.
        triggerAutoSave()
    }

    fun onNumpadNext() {
        val current = _uiState.value.activeInput ?: return
        pushUndo()
        val fields = listOf(SlotField.SETS, SlotField.WEIGHT, SlotField.REPS, SlotField.RPE)
        if (current.field == SlotField.RPE) {
            val day = _uiState.value.days.firstOrNull { it.id == current.dayId }
            val exercises = day?.exercises.orEmpty()
            val currentIndex = exercises.indexOfFirst { it.id == current.slotId }
            if (currentIndex != -1 && currentIndex + 1 < exercises.size) {
                val nextSlot = exercises[currentIndex + 1]
                _uiState.update {
                    it.copy(
                        activeInput = ActiveInputTarget(
                            dayId = current.dayId,
                            slotId = nextSlot.id,
                            field = SlotField.SETS,
                            isFirstKeystroke = true
                        )
                    )
                }
            } else {
                onNumpadDone()
            }
        } else {
            val nextIndex = fields.indexOf(current.field) + 1
            if (nextIndex in fields.indices) {
                _uiState.update {
                    it.copy(
                        activeInput = current.copy(
                            field = fields[nextIndex],
                            isFirstKeystroke = true
                        )
                    )
                }
            } else {
                onNumpadDone()
            }
        }
    }

    fun onNumpadContextAdd(target: ActiveInputTarget) { applyStep(target, +1) }
    fun onNumpadContextSub(target: ActiveInputTarget) { applyStep(target, -1) }

    fun onSwipeStep(dayId: Long, slotId: Long, field: SlotField, multiplier: Int) {
        val exists = _uiState.value.days.any { day ->
            day.id == dayId && day.exercises.any { it.id == slotId }
        }
        if (!exists) return
        pushUndo()
        applyStep(ActiveInputTarget(dayId, slotId, field), multiplier)
    }

    private fun applyStep(target: ActiveInputTarget, multiplier: Int) {
        if (target.field == SlotField.RPE && isBlockSynced(target.dayId, target.slotId)) {
            bufferedRpeStep = multiplier
            _pendingRpeCustom.value = PendingRpeCustom(target.dayId, target.slotId, opensInput = false)
            return
        }
        updateExerciseSlot(target.dayId, target.slotId) { slot ->
            val weightStep = _uiState.value.days.firstOrNull { it.id == target.dayId }
                ?.exercises?.firstOrNull { it.id == target.slotId }?.preferredIncrementKg ?: 2.5f
            val step = when (target.field) {
                SlotField.WEIGHT -> weightStep
                SlotField.SETS   -> 1f
                SlotField.REPS   -> 1f
                SlotField.RPE    -> 0.5f
            } * multiplier

            when (target.field) {
                SlotField.SETS -> {
                    val current = slot.sets.toFloatOrNull() ?: 0f
                    slot.copy(sets = (current + step).toInt().coerceAtLeast(1).toString())
                }
                SlotField.REPS -> {
                    val current = slot.reps.toFloatOrNull() ?: 0f
                    slot.copy(reps = (current + step).toInt().coerceAtLeast(1).toString())
                }
                SlotField.WEIGHT -> {
                    val current = slot.weight.toFloatOrNull() ?: 0f
                    val newWeight = (current + step).coerceAtLeast(0f)
                    val rounded = (newWeight * 100).roundToInt() / 100f
                    slot.copy(weight = formatWeightInput(rounded.toDouble()))
                }
                SlotField.RPE -> {
                    val current = slot.rpe.toFloatOrNull() ?: 8.0f
                    val newRpe = (current + step).coerceIn(0f, 10f)
                    slot.copy(rpe = "%.1f".format(Locale.US, newRpe))
                }
            }
        }
    }

    // ─── PRESETS ────────────────────────────────────────────────────────────
    fun applyPreset(dayId: Long, slotId: Long, preset: ProgressionPreset) {
        if (!hasSlot(dayId, slotId)) return
        pushUndo()
        updateExerciseSlot(dayId, slotId) { slot ->
            val currentBlock = _uiState.value.blockType
            val (newJson, newRpe) = when (preset) {
                ProgressionPreset.BLOCK_DEFAULT -> {
                    val currentWeekInBlock = _uiState.value.weekInBlock
                    val rpe = String.format(
                        Locale.US, "%.1f",
                        currentBlock.weekConfig(currentWeekInBlock).baseRpe
                    )
                    createBlockDefaultJsonForWeek(
                        json, slot.reps, currentBlock, currentWeekInBlock, slot.preferredIncrementKg
                    ) to rpe
                }
                ProgressionPreset.HIT_STANDARD -> {
                    val rpe = String.format(Locale.US, "%.1f", 9.0f)
                    createHitStandardJson(json, slot) to rpe
                }
                ProgressionPreset.STRAIGHT_SETS -> {
                    val rpe = slot.rpe.ifEmpty { "8.0" }
                    createStraightSetsJson(json, slot) to rpe
                }
                ProgressionPreset.DOUBLE_PROGRESSION -> {
                    val current = parseStrategy(json, slot.progressionStrategyJson)
                        as? ProgressionStrategy.DoubleProgression
                    val minReps = slot.reps.toIntOrNull() ?: current?.minReps ?: 8
                    val rpe = slot.rpe.ifEmpty { "8.0" }
                    createDoubleProgressionJson(
                        json,
                        minReps,
                        maxOf(current?.maxReps ?: minReps + 4, minReps),
                        slot.rpe.toFloatOrNull() ?: current?.targetRpe ?: 8.0f,
                        current?.smallestIncrementKg ?: slot.preferredIncrementKg
                    ) to rpe
                }
                ProgressionPreset.NONE   -> null to slot.rpe
                ProgressionPreset.CUSTOM -> slot.progressionStrategyJson to slot.rpe
            }
            slot.copy(
                progressionPreset = preset,
                progressionStrategyJson = newJson,
                rpe = newRpe
            ).withSetsFromStrategy(json, slot.progressionStrategyJson)
        }
        finalizeUndo()   // re-picking the active preset must not leave an empty undo step
        triggerAutoSave()
    }

    fun setDoubleProgressionRange(dayId: Long, slotId: Long, minReps: Int, maxReps: Int) {
        if (minReps < 1 || maxReps > 30 || minReps > maxReps) return
        if (!hasSlot(dayId, slotId)) return
        pushUndo()
        updateExerciseSlot(dayId, slotId) { slot ->
            val current =
                parseStrategy(json, slot.progressionStrategyJson) as? ProgressionStrategy.DoubleProgression
            slot.copy(
                reps = minReps.toString(),
                progressionPreset = ProgressionPreset.DOUBLE_PROGRESSION,
                progressionStrategyJson = createDoubleProgressionJson(
                    json,
                    minReps,
                    maxReps,
                    slot.rpe.toFloatOrNull() ?: current?.targetRpe ?: 8.0f,
                    current?.smallestIncrementKg ?: slot.preferredIncrementKg
                )
            )
        }
    }

    // ─── PERIODIZATION ──────────────────────────────────────────────────────
    fun onPeriodizationEditClick() {
        _uiState.update { it.copy(showPeriodizationSheet = true) }
    }

    fun onPeriodizationDismiss() {
        _uiState.update { it.copy(showPeriodizationSheet = false) }
    }

    fun updatePeriodization(
        blockType: BlockType,
        progressionScheme: String,
        weekInBlock: Int
    ) {
        applyPeriodization(blockType, progressionScheme, weekInBlock, advance = false)
    }

    fun advancePeriodization() {
        val state = _uiState.value
        val nextWeek = state.weekInBlock + 1
        val rollsOver = nextWeek > state.blockType.maxWeeks
        val nextBlock = if (rollsOver) state.blockType.nextBlock() else state.blockType
        applyPeriodization(
            blockType = nextBlock,
            progressionScheme = state.progressionScheme,
            weekInBlock = if (rollsOver) 1 else nextWeek,
            advance = true
        )
    }

    private fun applyPeriodization(
        blockType: BlockType,
        progressionScheme: String,
        weekInBlock: Int,
        advance: Boolean
    ) {
        // pushUndo makes week and block changes undoable.
        pushUndo()
        _uiState.update { state ->
            val safeWeekInBlock = weekInBlock.coerceIn(1, blockType.maxWeeks)
            val config = blockType.weekConfig(safeWeekInBlock)
            val updatedDays = state.days.map { day ->
                day.copy(exercises = day.exercises.map { slot ->
                    if (slot.progressionPreset == ProgressionPreset.BLOCK_DEFAULT) {
                        val newJson = createBlockDefaultJsonForWeek(
                            json, slot.reps, blockType, safeWeekInBlock, slot.preferredIncrementKg
                        )
                        slot.copy(
                            rpe = "%.1f".format(Locale.US, config.baseRpe),
                            progressionStrategyJson = newJson
                        ).withSetsFromStrategy(json, slot.progressionStrategyJson)
                    } else slot
                }.toImmutableList())
            }.toImmutableList()
            state.copy(
                blockType = blockType,
                progressionScheme = progressionScheme,
                showPeriodizationSheet = false,
                isDirty = true,
                days = updatedDays,
                weekInBlock = safeWeekInBlock,
                currentWeek = if (advance) state.currentWeek + 1 else state.currentWeek
            )
        }
        triggerAutoSave()
    }

    fun applyCustomStrategy(
        dayId: Long, slotId: Long,
        json: String, rpe: String, reps: String, increment: Float
    ) {
        if (!hasSlot(dayId, slotId)) return
        pushUndo()
        updateExerciseSlot(dayId, slotId) { slot ->
            slot.copy(
                progressionStrategyJson = json,
                rpe = rpe,
                reps = reps,
                progressionPreset = ProgressionPreset.CUSTOM,
                preferredIncrementKg = increment
            ).withSetsFromStrategy(this.json, slot.progressionStrategyJson)
        }
        triggerAutoSave()
    }

    // ─── LOAD PROGRAM ───────────────────────────────────────────────────────
    fun loadProgram(programId: Long) {
        if (_uiState.value.originalProgramId == programId ||
            _uiState.value.draftProgramId == programId
        ) return
        entryInitialised = true
        programDeletedDuringEdit = false

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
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
                        canSave = evaluateCanSave(program.name),
                        lastSavedText = if (program.isDraft) "Draft loaded" else "",
                        originalIsActive = program.isActive,
                        restDaysPerRotation = program.restDaysPerRotation,
                        progressionScheme = program.progressionScheme ?: "RPE-based",
                        currentWeek = program.currentWeek,
                        weekInBlock = weekInBlock,
                        blockType = blockType,
                        autoSyncTargets = program.autoSyncTargets
                    )
                }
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
        _uiState.update {
            it.copy(
                programName = newName,
                isDirty = true,
                canSave = evaluateCanSave(newName)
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
        _uiState.update { state ->
            val newDay = WorkoutDayDraft(name = "Day ${state.days.size + 1}")
            val updatedDays = (state.days + newDay).toImmutableList()
            state.copy(
                days = updatedDays,
                expandedDayId = newDay.id,
                isDirty = true,
                canSave = evaluateCanSave(state.programName)
            )
        }
        triggerAutoSave()
    }

    fun removeDay(dayId: Long) {
        val day = _uiState.value.days.firstOrNull { it.id == dayId } ?: return
        pushUndo()
        _uiState.update { state ->
            val updatedDays = state.days.filter { it.id != dayId }.toImmutableList()
            state.copy(
                days = updatedDays,
                expandedDayId = if (state.expandedDayId == dayId) null else state.expandedDayId,
                isDirty = true,
                canSave = evaluateCanSave(state.programName)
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
        val outcome = withContext(NonCancellable + ioDispatcher) { writeProgram() }
        if (outcome == null) {
            programDeletedDuringEdit = true
            return@withLock null
        }
        // Main thread: the undo stack is not thread-safe against pushUndo/undo.
        withContext(NonCancellable) { applySaveOutcome(outcome) }
        outcome.programId
    }

    private data class SaveOutcome(
        val programId: Long,
        val dayIdMap: Map<Long, Long>,
        val slotIdMap: Map<Long, Long>
    )

    /** Database half of a save; the caller applies the ids on main. */
    private suspend fun writeProgram(): SaveOutcome? {
        val stateAtSave = _uiState.value
        val storedId = stateAtSave.originalProgramId ?: stateAtSave.draftProgramId

        val daysWithSlots = stateAtSave.days.mapIndexed { index, dayDraft ->
            val dayIdToSave = if (dayDraft.id < 0) 0L else dayDraft.id
            WorkoutDayTemplate(
                id = dayIdToSave,
                programId = storedId ?: 0L,
                name = dayDraft.name,
                orderIndex = index,
                isRestDay = dayDraft.isRestDay
            ) to dayDraft.exercises.mapIndexed { slotIndex, exDraft ->
                exDraft.toExerciseSlot(
                    json, slotIndex, stateAtSave.blockType, stateAtSave.weekInBlock
                )
            }
        }

        val existingProgram = storedId?.let { repository.getProgramById(it) }

        val program = ProgramTemplate(
            id = storedId ?: 0L,
            name = stateAtSave.programName,
            isDraft = false,
            isActive = existingProgram?.isActive ?: stateAtSave.originalIsActive,
            currentWeek = stateAtSave.currentWeek,
            weekInBlock = stateAtSave.weekInBlock,
            blockType = stateAtSave.blockType.name,
            progressionScheme = stateAtSave.progressionScheme,
            autoSyncTargets = stateAtSave.autoSyncTargets,
            restDaysPerRotation = stateAtSave.restDaysPerRotation
        )

        val saved = withContext(NonCancellable) {
            repository.saveFullProgram(program, daysWithSlots)?.also { result ->
                _uiState.update { current ->
                    if (current.originalProgramId == null) {
                        current.copy(originalProgramId = result.first, draftProgramId = null)
                    } else current
                }
            }
        } ?: return null

        val dayIdMap = mutableMapOf<Long, Long>()
        val slotIdMap = mutableMapOf<Long, Long>()

        stateAtSave.days.forEachIndexed { dIndex, draftDay ->
            val realDayId = saved.second[dIndex].first
            if (realDayId > 0 && draftDay.id != realDayId) dayIdMap[draftDay.id] = realDayId

            draftDay.exercises.forEachIndexed { sIndex, draftSlot ->
                val realSlotId = saved.second[dIndex].second.getOrNull(sIndex) ?: 0L
                if (realSlotId > 0 && draftSlot.id != realSlotId) slotIdMap[draftSlot.id] = realSlotId
            }
        }

        return SaveOutcome(saved.first, dayIdMap, slotIdMap)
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
        _pendingRpeCustom.update { pending ->
            pending?.copy(
                dayId = outcome.dayIdMap[pending.dayId] ?: pending.dayId,
                slotId = outcome.slotIdMap[pending.slotId] ?: pending.slotId
            )
        }
    }

    private fun remapDays(
        days: List<WorkoutDayDraft>,
        dayIdMap: Map<Long, Long>,
        slotIdMap: Map<Long, Long>
    ) = days.map { day ->
        day.copy(
            id = dayIdMap[day.id] ?: day.id,
            exercises = day.exercises.map { slot ->
                slot.copy(id = slotIdMap[slot.id] ?: slot.id)
            }.toImmutableList()
        )
    }.toImmutableList()

    private fun ActiveInputTarget.remapped(dayIdMap: Map<Long, Long>, slotIdMap: Map<Long, Long>) =
        copy(dayId = dayIdMap[dayId] ?: dayId, slotId = slotIdMap[slotId] ?: slotId)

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
        if (!_uiState.value.canSave) return
        if (programDeletedDuringEdit) {
            reportProgramDeleted()
            return
        }
        viewModelScope.launch {
            try {
                autoSaveJob?.cancel()
                val savedId = performSave() ?: return@launch
                val time = SimpleDateFormat("HH:mm", Locale.US).format(Date())
                _uiState.update {
                    it.copy(isDirty = false, lastSavedText = "Saved $time")
                }
                _saveSuccess.emit(savedId)
            } catch (e: Exception) {
                _snackbarEvent.emit(BuilderSnackbar("Save failed. Check storage and retry.", retry = RetryAction.SAVE))
            }
        }
    }

    fun flushPendingSave() {
        if (autoSaveJob?.isActive != true) return
        autoSaveJob?.cancel()
        if (!_uiState.value.canSave || programDeletedDuringEdit) return
        viewModelScope.launch {
            runCatching { performSave() }
                .onFailure { Log.e("IronLog", "Flush on exit failed", it) }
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

    override fun updateSlotSets(dayId: Long, slotId: Long, newSets: Int) {
        val clamped = newSets.coerceAtLeast(1)
        val config = _uiState.value.blockType.weekConfig(_uiState.value.weekInBlock)
        if (!isSupplierEditSessionActive) {
            pushUndo()
            isSupplierEditSessionActive = true
            supplierStepperEditsBackoffs = _uiState.value.days
                .firstOrNull { it.id == dayId }
                ?.exercises?.firstOrNull { it.id == slotId }
                ?.let { isBackoffSlot(it, config) } == true
        }
        updateExerciseSlot(dayId, slotId) { slot ->
            if (supplierStepperEditsBackoffs) slot.withBackoffCount(clamped, config)
            else slot.copy(sets = clamped.toString())
        }
    }

    /** Den gemte JSON er kun et snapshot af den aktive uge, så blok-default læses fra ugen. */
    private fun isBackoffSlot(slot: ExerciseSlotDraft, config: WeekConfig): Boolean =
        ProgressionEngine.producesBackoffs(slot.effectiveStrategy(config))

    private fun ExerciseSlotDraft.effectiveStrategy(config: WeekConfig): ProgressionStrategy? {
        val strategy = parseStrategy(json, progressionStrategyJson)
        return if (progressionPreset == ProgressionPreset.BLOCK_DEFAULT) {
            strategy?.applyWeekConfig(config)
        } else strategy
    }

    /** Back-offs hold the top set at one; the stepper's total therefore edits their count. */
    private fun ExerciseSlotDraft.withBackoffCount(
        totalSets: Int,
        config: WeekConfig
    ): ExerciseSlotDraft {
        val detachingBlock = progressionPreset == ProgressionPreset.BLOCK_DEFAULT
        val strategy = effectiveStrategy(config) as? ProgressionStrategy.RpeAuto
            ?: return copy(sets = totalSets.toString())
        // Under tærsklen tæller topsættet ikke, så det samlede tal ER back-off-antallet (G2-port).
        val topCounts = strategy.targetRpe >= HardSetConstants.RPE_THRESHOLD
        val backoffs = (totalSets - if (topCounts) 1 else 0).coerceAtLeast(0)
        return copy(
            progressionPreset = ProgressionPreset.CUSTOM,
            rpe = if (detachingBlock) "%.1f".format(Locale.US, strategy.targetRpe) else rpe,
            progressionStrategyJson = json.encodeToString(
                ProgressionStrategy.serializer(),
                strategy.copy(backoffSetCount = backoffs)
            )
        )
    }

    override fun onSave() = saveProgramFinal()
}
