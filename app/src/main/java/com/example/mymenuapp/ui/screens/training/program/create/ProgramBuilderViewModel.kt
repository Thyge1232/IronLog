package com.example.mymenuapp.ui.screens.training.program.create

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionStrategy
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Named
import kotlin.random.Random

fun generateTempId() = Random.nextLong(Long.MIN_VALUE, -1L)

data class ProgramBuilderUiState(
    val activeInput: ActiveInputTarget? = null,
    val blockType: BlockType = BlockType.ACCUMULATION,
    val mesoName: String = "",
    val progressionScheme: String = "RPE-based",
    val showPeriodizationSheet: Boolean = false,
    val originalIsActive: Boolean = false,
    val programName: String = "",
    val days: List<WorkoutDayDraft> = emptyList(),
    val expandedDayId: Long? = null,
    val isSaving: Boolean = false,
    val isLoading: Boolean = false,
    val canSave: Boolean = false,
    val isDirty: Boolean = false,
    val originalProgramId: Long? = null,
    val draftProgramId: Long? = null,
    val showDiscardDialog: Boolean = false,
    val lastSavedText: String = "",
    val currentWeek: Int = 1,
    val weekInBlock: Int = 1,
    val autoSyncTargets: Boolean = false
) {
    val isEditMode: Boolean get() = originalProgramId != null
}

data class WorkoutDayDraft(
    val id: Long = generateTempId(),
    val name: String = "",
    val exercises: List<ExerciseSlotDraft> = emptyList()
)

data class ExerciseSlotDraft(
    val id: Long = generateTempId(),
    val exerciseId: Long,
    val exerciseName: String = "",
    val sets: String = "3",
    val reps: String = "8",
    val weight: String = "",
    val rpe: String = "9.0",
    val progressionStrategyJson: String? = null,
    val progressionPreset: ProgressionPreset = ProgressionPreset.HIT_STANDARD,
    val preferredIncrementKg: Float = 2.5f
)

@HiltViewModel
class ProgramBuilderViewModel @Inject constructor(
    @Named("ironlog_json") private val json: Json,
    private val repository: ProgramRepository,
    private val exerciseRepository: ExerciseRepository,
    private val trainingProgramRepository: TrainingProgramRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProgramBuilderUiState())
    val uiState = _uiState.asStateFlow()

    private val _deleteConfirmDayId = MutableStateFlow<Long?>(null)
    val deleteConfirmDayId: StateFlow<Long?> = _deleteConfirmDayId.asStateFlow()

    private var autoSaveJob: Job? = null
    private var lastDeletedExercise: Pair<Long, ExerciseSlotDraft>? = null

    private val _invalidInputEvent = MutableSharedFlow<Unit>()
    val invalidInputEvent = _invalidInputEvent.asSharedFlow()

    private val _saveSuccess = MutableSharedFlow<Long>(extraBufferCapacity = 1)
    val saveSuccess = _saveSuccess.asSharedFlow()  // ✅ NY: Expose til UI

    val jsonParser: Json = json
    private val _snackbarEvent = MutableSharedFlow<String>()

    fun resetForNewProgram() {
        autoSaveJob?.cancel()
        _uiState.value = ProgramBuilderUiState()
    }

    fun reorderExerciseByKey(fromSlotId: Long, toSlotId: Long) {
        if (fromSlotId == toSlotId) return
        _uiState.update { state ->
            val updatedDays = state.days.map { day ->
                val hasFrom = day.exercises.any { it.id == fromSlotId }
                val hasTo = day.exercises.any { it.id == toSlotId }
                if (hasFrom && hasTo) {
                    val mutableExercises = day.exercises.toMutableList()
                    val fromIndex = mutableExercises.indexOfFirst { it.id == fromSlotId }
                    val toIndex = mutableExercises.indexOfFirst { it.id == toSlotId }
                    val item = mutableExercises.removeAt(fromIndex)
                    mutableExercises.add(toIndex, item)
                    day.copy(exercises = mutableExercises)
                } else {
                    day
                }
            }
            state.copy(days = updatedDays, isDirty = true)
        }
        triggerAutoSave()
    }

    fun requestDeleteDay(dayId: Long) { _deleteConfirmDayId.value = dayId }
    fun confirmDeleteDay() {
        val id = _deleteConfirmDayId.value ?: return
        _deleteConfirmDayId.value = null
        removeDay(id)
    }
    fun cancelDeleteDay() { _deleteConfirmDayId.value = null }

    fun onExercisesBatchSelected(dayId: Long, exerciseIds: List<Long>) {
        viewModelScope.launch {
            val exercises = exerciseRepository.getExercisesByIds(exerciseIds.toSet())
            val exerciseMap = exercises.associateBy { it.id }

            _uiState.update { state ->
                val newSlots = exerciseIds.mapNotNull { id ->
                    val ex = exerciseMap[id] ?: return@mapNotNull null
                    ExerciseSlotDraft(
                        exerciseId = id,
                        exerciseName = ex.name,
                        rpe = "%.1f".format(Locale.US, state.blockType.weekConfig(state.weekInBlock).baseRpe),
                        progressionStrategyJson = createBlockDefaultJsonForWeek(json, "8", state.blockType, state.weekInBlock, ex.preferredIncrementKg),
                        progressionPreset = ProgressionPreset.BLOCK_DEFAULT,
                        preferredIncrementKg = ex.preferredIncrementKg
                    )
                }
                state.copy(
                    days = state.days.map { day ->
                        if (day.id == dayId) day.copy(exercises = day.exercises + newSlots) else day
                    },
                    isDirty = true,
                    expandedDayId = dayId
                )
            }
            triggerAutoSave()
        }
    }

    // 🛑 BUG 4 FIX: Deaktiver auto-save for live (ikke-kladde) programmer.
    private fun triggerAutoSave() {
        if (!_uiState.value.canSave) return

        // Hvis originalProgramId er sat, redigerer vi et live program.
        // Auto-save blokeres for at forhindre uoprettelige overskrivninger af produktion.
        if (_uiState.value.originalProgramId != null) return

        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            _uiState.update { it.copy(lastSavedText = "Saving...") }
            delay(500)

            val existingIsDraft = _uiState.value.draftProgramId?.let {
                withContext(Dispatchers.IO) { repository.getProgramById(it)?.isDraft }
            }
            val isDraft = existingIsDraft ?: true
            performSave(isDraft = isDraft)

            val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            _uiState.update { it.copy(lastSavedText = "Kladde gemt $time") }
        }
    }

    fun onCellTapped(dayId: Long, slotId: Long, field: SlotField) {
        _uiState.update { it.copy(activeInput = ActiveInputTarget(dayId, slotId, field)) }
    }
    fun onToggleAutoSync(enabled: Boolean) {
        _uiState.update { it.copy(autoSyncTargets = enabled, isDirty = true) }
        triggerAutoSave()
    }

    fun onNumpadInput(value: String) {
        val target = _uiState.value.activeInput ?: return
        updateExerciseSlot(target.dayId, target.slotId) { slot ->
            val current = when (target.field) {
                SlotField.WEIGHT -> slot.weight
                SlotField.SETS   -> slot.sets
                SlotField.REPS   -> slot.reps
                SlotField.RPE    -> slot.rpe
            }
            val isPresetValue = current.isEmpty() || current == "0" || current == "0.0"
            val candidate = if (isPresetValue) value else current + value
            val isValid = when (target.field) {
                SlotField.SETS, SlotField.REPS -> candidate.all { it.isDigit() } && (candidate.toIntOrNull() ?: 0) > 0
                SlotField.WEIGHT, SlotField.RPE -> candidate.matches(Regex("^\\d*\\.?\\d*$")) && candidate != "."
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
    }

    fun applyPreset(dayId: Long, slotId: Long, preset: ProgressionPreset) {
        updateExerciseSlot(dayId, slotId) { slot ->
            val currentBlock = _uiState.value.blockType
            val (newJson, newRpe) = when (preset) {
                ProgressionPreset.BLOCK_DEFAULT -> {
                    val currentWeekInBlock = _uiState.value.weekInBlock
                    val rpe = String.format(Locale.US, "%.1f", currentBlock.weekConfig(currentWeekInBlock).baseRpe)
                    createBlockDefaultJsonForWeek(json, slot.reps, currentBlock, currentWeekInBlock, slot.preferredIncrementKg) to rpe
                }
                ProgressionPreset.HIT_STANDARD -> {
                    val rpe = String.format(Locale.US, "%.1f", 9.0f)
                    createHitStandardJson(json, slot) to rpe
                }
                ProgressionPreset.STRAIGHT_SETS -> {
                    val rpe = String.format(Locale.US, "%.1f", 8.0f)
                    createStraightSetsJson(json, slot) to rpe
                }
                ProgressionPreset.NONE -> { null to slot.rpe }
                ProgressionPreset.CUSTOM -> { slot.progressionStrategyJson to slot.rpe }
            }
            slot.copy(
                progressionPreset = preset,
                progressionStrategyJson = newJson,
                rpe = newRpe
            )
        }
        triggerAutoSave()
    }

    fun onNumpadBackspace() {
        val target = _uiState.value.activeInput ?: return
        updateExerciseSlot(target.dayId, target.slotId) { slot ->
            when (target.field) {
                SlotField.WEIGHT -> slot.copy(weight = slot.weight.dropLast(1))
                SlotField.SETS   -> slot.copy(sets   = slot.sets.dropLast(1))
                SlotField.REPS   -> slot.copy(reps   = slot.reps.dropLast(1))
                SlotField.RPE    -> slot.copy(rpe    = slot.rpe.dropLast(1))
            }
        }
    }

    fun onNumpadDone() { _uiState.update { it.copy(activeInput = null) } }

    fun onNumpadNext() {
        val current = _uiState.value.activeInput ?: return
        val fields = listOf(SlotField.SETS, SlotField.REPS, SlotField.WEIGHT, SlotField.RPE)
        val nextIndex = (fields.indexOf(current.field) + 1) % fields.size
        _uiState.update { it.copy(activeInput = current.copy(field = fields[nextIndex])) }
    }

    fun onNumpadContextAdd(target: ActiveInputTarget) { applyStep(target, +1) }
    fun onNumpadContextSub(target: ActiveInputTarget) { applyStep(target, -1) }
    fun onSwipeStep(dayId: Long, slotId: Long, field: SlotField, multiplier: Int) {
        applyStep(ActiveInputTarget(dayId, slotId, field), multiplier)
    }

    private fun applyStep(target: ActiveInputTarget, multiplier: Int) {
        val step = when (target.field) {
            SlotField.WEIGHT -> 2.5f
            SlotField.SETS   -> 1f
            SlotField.REPS   -> 1f
            SlotField.RPE    -> 0.5f
        } * multiplier

        updateExerciseSlot(target.dayId, target.slotId) { slot ->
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
                    slot.copy(weight = (current + step).coerceAtLeast(0f).toString())
                }
                SlotField.RPE -> {
                    val current = slot.rpe.toFloatOrNull() ?: 8.0f
                    val newRpe = (current + step).coerceIn(0f, 10f)
                    slot.copy(rpe = "%.1f".format(Locale.US, newRpe))
                }
            }
        }
    }

    fun onPeriodizationEditClick() { _uiState.update { it.copy(showPeriodizationSheet = true) } }
    fun onPeriodizationDismiss() { _uiState.update { it.copy(showPeriodizationSheet = false) } }

    fun updatePeriodization(
        blockType: BlockType,
        mesoName: String,
        progressionScheme: String,
        weekInBlock: Int
    ) {
        _uiState.update { state ->
            // 🛡️ FIX: Server-side validering mod BlockType.maxWeeks
            val safeWeekInBlock = weekInBlock.coerceIn(1, blockType.maxWeeks)

            val config = blockType.weekConfig(safeWeekInBlock)
            val updatedDays = state.days.map { day ->
                day.copy(exercises = day.exercises.map { slot ->
                    if (slot.progressionPreset == ProgressionPreset.BLOCK_DEFAULT) {
                        val newJson = createBlockDefaultJsonForWeek(json, slot.reps, blockType, safeWeekInBlock, slot.preferredIncrementKg)
                        slot.copy(
                            rpe = "%.1f".format(Locale.US, config.baseRpe),
                            progressionStrategyJson = newJson
                        )
                    } else slot
                })
            }
            state.copy(
                blockType = blockType,
                mesoName = mesoName,
                progressionScheme = progressionScheme,
                showPeriodizationSheet = false,
                isDirty = true,
                days = updatedDays,
                weekInBlock = safeWeekInBlock
            )
        }
        triggerAutoSave()
    }

    fun applyCustomStrategy(dayId: Long, slotId: Long, json: String, rpe: String, reps: String, increment: Float) {
        updateExerciseSlot(dayId, slotId) { slot ->
            slot.copy(
                progressionStrategyJson = json,
                rpe = rpe,
                reps = reps,
                progressionPreset = ProgressionPreset.CUSTOM,
                preferredIncrementKg = increment
            )
        }
        triggerAutoSave()
    }

    fun loadProgram(programId: Long) {
        if (_uiState.value.originalProgramId == programId || _uiState.value.draftProgramId == programId) return
        viewModelScope.launch {
            // ✅ BUG 5 FIX: Eksplicit loading state for at forhindre blank screen jank
            _uiState.update { it.copy(isLoading = true) }
            try {
                val program = repository.getProgramById(programId) ?: return@launch

                val blockType = BlockType.fromString(program.blockType ?: "")
                val weekInBlock = program.weekInBlock

                val daysWithSlots = trainingProgramRepository.getDaysWithSlotsForProgram(programId).first()

                // ✅ OPTIMERING: Batch query for at undgå N+1 database kald
                val allExerciseIds = daysWithSlots.flatMap { it.slots.map { s -> s.exerciseId } }.toSet()
                val exerciseMap = exerciseRepository.getExercisesByIds(allExerciseIds).associateBy { it.id }

                val dayDrafts = daysWithSlots.map { item ->
                    val exerciseDrafts = item.slots.map { slot ->
                        val exercise = exerciseMap[slot.exerciseId]
                        ExerciseSlotDraft(
                            id = slot.id,
                            exerciseId = slot.exerciseId,
                            exerciseName = exercise?.name ?: "Unknown",
                            sets = slot.targetSets.toString(),
                            reps = slot.targetReps.toString(),
                            weight = slot.targetWeight?.toString() ?: "",
                            rpe = slot.targetRpe?.toString() ?: "%.1f".format(Locale.US, blockType.weekConfig(weekInBlock).baseRpe),
                            progressionStrategyJson = slot.progressionStrategyJson,
                            progressionPreset = slot.progressionPreset?.let { presetString ->
                                runCatching { ProgressionPreset.valueOf(presetString) }.getOrDefault(jsonToPreset(json, slot.progressionStrategyJson, blockType, weekInBlock))
                            } ?: jsonToPreset(json, slot.progressionStrategyJson, blockType, weekInBlock),
                            preferredIncrementKg = exercise?.preferredIncrementKg ?: 2.5f
                        )
                    }
                    WorkoutDayDraft(
                        id = item.day.id,
                        name = item.day.name,
                        exercises = exerciseDrafts
                    )
                }

                _uiState.update { state ->
                    state.copy(
                        programName = program.name,
                        days = dayDrafts,
                        originalProgramId = if (program.isDraft) null else programId,
                        draftProgramId = if (program.isDraft) programId else null,
                        isLoading = false,
                        isDirty = false,
                        canSave = evaluateCanSave(program.name, dayDrafts),
                        lastSavedText = if (program.isDraft) "Udkast indlæst" else "",
                        originalIsActive = program.isActive,
                        mesoName = program.mesoName ?: "",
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

    fun updateExerciseSlot(dayId: Long, slotId: Long, update: (ExerciseSlotDraft) -> ExerciseSlotDraft) {
        _uiState.update { state ->
            state.copy(
                isDirty = true,
                days = state.days.map { day ->
                    if (day.id != dayId) day
                    else day.copy(exercises = day.exercises.map { slot ->
                        if (slot.id == slotId) update(slot) else slot
                    })
                }
            )
        }
        triggerAutoSave()
    }

    fun onProgramNameChange(newName: String) {
        _uiState.update {
            it.copy(programName = newName, isDirty = true, canSave = evaluateCanSave(newName, it.days))
        }
        triggerAutoSave()
    }

    fun addDay() {
        _uiState.update { state ->
            val newDay = WorkoutDayDraft(name = "Dag ${state.days.size + 1}")
            val updatedDays = state.days + newDay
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
        _uiState.update { state ->
            val updatedDays = state.days.filter { it.id != dayId }
            state.copy(
                days = updatedDays,
                expandedDayId = if (state.expandedDayId == dayId) null else state.expandedDayId,
                isDirty = true,
                canSave = evaluateCanSave(state.programName, updatedDays)
            )
        }
        triggerAutoSave()
    }

    fun updateDayName(dayId: Long, newName: String) {
        _uiState.update { state ->
            state.copy(days = state.days.map { if (it.id == dayId) it.copy(name = newName) else it }, isDirty = true)
        }
        triggerAutoSave()
    }

    fun toggleDayExpanded(dayId: Long) {
        _uiState.update { it.copy(expandedDayId = if (it.expandedDayId == dayId) null else dayId) }
    }

    fun removeExerciseFromDay(dayId: Long, slotId: Long) {
        val slot = _uiState.value.days.find { it.id == dayId }?.exercises?.find { it.id == slotId } ?: return
        lastDeletedExercise = Pair(dayId, slot)
        _uiState.update { state ->
            state.copy(days = state.days.map { day ->
                if (day.id == dayId) day.copy(exercises = day.exercises.filter { it.id != slotId }) else day
            }, isDirty = true)
        }
        viewModelScope.launch { _snackbarEvent.emit("Slettet: ${slot.exerciseName}") }
        triggerAutoSave()
    }

    private suspend fun generateProgressionJson(draft: ExerciseSlotDraft): String? {
        if (draft.progressionPreset == ProgressionPreset.NONE) return null
        if (draft.progressionPreset == ProgressionPreset.CUSTOM) return draft.progressionStrategyJson

        val reps = draft.reps.ifBlank { "8" }
        return when (draft.progressionPreset) {
            ProgressionPreset.HIT_STANDARD  -> createHitStandardJson(json, draft)
            ProgressionPreset.STRAIGHT_SETS -> createStraightSetsJson(json, draft)
            ProgressionPreset.BLOCK_DEFAULT -> {
                val currentBlock = _uiState.value.blockType
                createBlockDefaultJsonForWeek(json, reps, currentBlock, _uiState.value.weekInBlock, draft.preferredIncrementKg)
            }
            else -> null
        }
    }

    private fun evaluateCanSave(name: String, days: List<WorkoutDayDraft>): Boolean =
        name.isNotBlank() && days.isNotEmpty()

    // 💾 DATABASE PERSISTENCE
    private suspend fun performSave(isDraft: Boolean): Long = withContext(Dispatchers.IO) {
        val state = _uiState.value
        val daysWithSlots = state.days.mapIndexed { index, dayDraft ->

            // 🚀 BUG 3 FIX: Bevar positive ID'er for at forhindre historik-tab (orphaned foreign keys).
            // Nulstil kun til 0L (Room auto-increment) hvis ID'et er negativt (nyoprettet temp ID).
            val dayIdToSave = if (dayDraft.id < 0) 0L else dayDraft.id

            WorkoutDayTemplate(
                id = dayIdToSave,
                programId = state.originalProgramId ?: state.draftProgramId ?: 0L,
                name = dayDraft.name,
                orderIndex = index
            ) to dayDraft.exercises.mapIndexed { slotIndex, exDraft ->
                val jsonToSave = generateProgressionJson(exDraft)
                Log.d("IronLog", "performSave: ${exDraft.exerciseName} -> $jsonToSave")

                val strategyRpe: Float?
                val strategyReps: Int?
                if (!jsonToSave.isNullOrEmpty()) {
                    val strategy = runCatching {
                        json.decodeFromString<ProgressionStrategy.RpeAuto>(jsonToSave)
                    }.getOrNull()
                    strategyRpe = strategy?.targetRpe
                    strategyReps = strategy?.targetReps
                } else {
                    strategyRpe = null
                    strategyReps = null
                }

                val slotIdToSave = if (exDraft.id < 0) 0L else exDraft.id

                ExerciseSlot(
                    id = slotIdToSave,
                    workoutDayId = 0,
                    exerciseId = exDraft.exerciseId,
                    orderIndex = slotIndex,
                    targetSets = exDraft.sets.toIntOrNull() ?: 3,
                    targetReps = exDraft.reps.toIntOrNull() ?: strategyReps ?: 8,
                    targetRpe = exDraft.rpe.toFloatOrNull() ?: strategyRpe ?: 8.0f,
                    targetWeight = exDraft.weight.toDoubleOrNull(),
                    notes = "",
                    progressionStrategyJson = jsonToSave,
                    progressionPreset = exDraft.progressionPreset.name
                )
            }
        }

        val existingProgram = state.originalProgramId?.let { repository.getProgramById(it) }

        val program = ProgramTemplate(
            id = state.originalProgramId ?: state.draftProgramId ?: 0L,
            name = state.programName,
            isDraft = isDraft,
            isActive = existingProgram?.isActive ?: false,
            currentWeek = state.currentWeek,
            weekInBlock = state.weekInBlock,
            blockType = state.blockType.name,
            mesoName = state.mesoName,
            progressionScheme = state.progressionScheme,
            autoSyncTargets = state.autoSyncTargets
        )

        val savedId = repository.saveFullProgram(program, daysWithSlots)

        if (isDraft && state.draftProgramId == null) {
            _uiState.update { it.copy(draftProgramId = savedId) }
        }
        savedId
    }

    fun saveProgramFinal() {
        if (!_uiState.value.canSave) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                autoSaveJob?.cancel()
                val stateBeforeSave = _uiState.value
                val savedId = performSave(isDraft = false)

                _uiState.update { current ->
                    val currentData = current.copy(activeInput = null, isSaving = false, lastSavedText = "", isLoading = false)
                    val beforeData = stateBeforeSave.copy(activeInput = null, isSaving = false, lastSavedText = "", isLoading = false)

                    if (currentData == beforeData) {
                        current.copy(isSaving = false, isDirty = false, originalProgramId = savedId, draftProgramId = null)
                    } else {
                        current.copy(isSaving = false, originalProgramId = savedId, draftProgramId = null)
                    }
                }
                _saveSuccess.emit(savedId)
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    // Discard logic
    fun requestDiscard() { _uiState.update { it.copy(showDiscardDialog = true) } }
    fun cancelDiscard() { _uiState.update { it.copy(showDiscardDialog = false) } }
    fun confirmDiscard() {
        autoSaveJob?.cancel()
        _uiState.update { it.copy(showDiscardDialog = false) }
        // View'et skal kalde onBack() efter denne
    }
}

