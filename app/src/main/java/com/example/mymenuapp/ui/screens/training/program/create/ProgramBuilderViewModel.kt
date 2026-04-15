package com.example.mymenuapp.ui.screens.training.program.create

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import kotlin.random.Random

fun generateTempId() = Random.nextLong(Long.MIN_VALUE, -1L)

data class ProgramBuilderUiState(
    val originalIsActive: Boolean = false,   // 🆕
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
    val lastSavedText: String = "" // Vises i toppen ("Gemt 10:42")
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
    val weight: String = "", // String tillader et tomt felt!
    val rpe: String = "9.0",            // Opdateret default til 9.0 (HIT)
    val progressionStrategyJson: String? = null,
    val progressionPreset: ProgressionPreset = ProgressionPreset.HIT_STANDARD   // 🆕
)




@HiltViewModel
class ProgramBuilderViewModel @Inject constructor(
    private val repository: ProgramRepository,
    private val exerciseRepository: ExerciseRepository,
    private val trainingProgramRepository: TrainingProgramRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProgramBuilderUiState())
    val uiState = _uiState.asStateFlow()

    private var autoSaveJob: Job? = null
    private var lastDeletedExercise: Pair<Long, ExerciseSlotDraft>? = null

    private val _saveSuccess = MutableSharedFlow<Long>()
    val saveSuccess = _saveSuccess.asSharedFlow()

    private val _snackbarEvent = MutableSharedFlow<String>()
    val snackbarEvent = _snackbarEvent.asSharedFlow()

    // 🕒 Trigger Auto-Save med 2 sekunders Debounce
    private fun triggerAutoSave() {
        if (!_uiState.value.canSave) return

        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            _uiState.update { it.copy(lastSavedText = "Gemmer...") }
            delay(500)  // reduceret fra 2000 ms for hurtigere feedback
            performSave(isDraft = true)
            val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            _uiState.update { it.copy(lastSavedText = "Kladd gemt $time") }
        }
    }



    // Cache for increments – kan også lægges i ViewModel
    private val incrementCache = mutableMapOf<Long, Float>()

    /**
     * Hent preferredIncrementKg for en øvelse. I en fuld implementation injectes ExerciseRepository.
     * Her vises en placeholder, der returnerer 2.5f eller 1.25f baseret på en simpel heuristik.
     * Erstat med repository-kald i produktion.
     */
    private suspend fun getIncrementForExercise(exerciseId: Long): Float {
        // TODO: Erstat med exerciseRepository.getExerciseById(exerciseId)?.preferredIncrementKg
        // Midlertidig heuristik: upper body = 1.25, lower = 2.5
        return incrementCache.getOrPut(exerciseId) {
            // Dette er en placeholder. I praksis skal du injecte ExerciseRepository.
            // For nu returnerer vi 2.5f som default.
            2.5f
        }
    }







    fun loadProgram(programId: Long) {
        if (_uiState.value.originalProgramId == programId) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val program = repository.getProgramById(programId) ?: return@launch
                val daysWithSlots = trainingProgramRepository.getDaysWithSlotsForProgram(programId).first()

                val exerciseCache = mutableMapOf<Long, String>()
                val dayDrafts = daysWithSlots.map { item ->
                    val exerciseDrafts = item.slots.map { slot ->
                        val name = exerciseCache.getOrPut(slot.exerciseId) {
                            exerciseRepository.getExerciseById(slot.exerciseId)?.name ?: "Unknown"
                        }
                        ExerciseSlotDraft(
                            id = slot.id,
                            exerciseId = slot.exerciseId,
                            exerciseName = name,
                            sets = slot.targetSets.toString(),
                            reps = slot.targetReps.toString(),
                            weight = slot.targetWeight?.toString() ?: "",
                            rpe = slot.targetRpe?.toString() ?: "8.0",
                            progressionStrategyJson = slot.progressionStrategyJson,
                        )
                    }
                    WorkoutDayDraft(id = item.day.id, name = item.day.name, exercises = exerciseDrafts)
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
                        originalIsActive = program?.isActive ?: false
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // ✏️ INLINE EDITING LOGIK (Opdaterer state øjeblikkeligt)
    fun updateExerciseSlot(dayId: Long, slotId: Long, update: (ExerciseSlotDraft) -> ExerciseSlotDraft) {
        _uiState.update { state ->
            state.copy(
                isDirty = true,
                days = state.days.map { day ->
                    if (day.id != dayId) day
                    else day.copy(exercises = day.exercises.map { slot -> if (slot.id == slotId) update(slot) else slot })
                }
            )
        }
        triggerAutoSave()
    }

    fun onProgramNameChange(newName: String) {
        _uiState.update { it.copy(programName = newName, isDirty = true, canSave = evaluateCanSave(newName, it.days)) }
        triggerAutoSave()
    }

    fun addDay() {
        _uiState.update { state ->
            val newDay = WorkoutDayDraft(name = "Dag ${state.days.size + 1}")
            val updatedDays = state.days + newDay
            state.copy(days = updatedDays, expandedDayId = newDay.id, isDirty = true, canSave = evaluateCanSave(state.programName, updatedDays))
        }
        triggerAutoSave()
    }

    fun removeDay(dayId: Long) {
        _uiState.update { state ->
            val updatedDays = state.days.filter { it.id != dayId }
            state.copy(days = updatedDays, expandedDayId = if (state.expandedDayId == dayId) null else state.expandedDayId, isDirty = true, canSave = evaluateCanSave(state.programName, updatedDays))
        }
        triggerAutoSave()
    }

    fun updateDayName(dayId: Long, newName: String) {
        _uiState.update { state -> state.copy(days = state.days.map { if (it.id == dayId) it.copy(name = newName) else it }, isDirty = true) }
        triggerAutoSave()
    }

    fun toggleDayExpanded(dayId: Long) {
        _uiState.update { it.copy(expandedDayId = if (it.expandedDayId == dayId) null else dayId) }
    }

    fun onExerciseSelected(dayId: Long, exerciseId: Long) {
        viewModelScope.launch {
            val exercise = exerciseRepository.getExerciseById(exerciseId)
            _uiState.update { state ->
                state.copy(
                    days = state.days.map { day ->
                        if (day.id == dayId) day.copy(exercises = day.exercises + ExerciseSlotDraft(exerciseId = exerciseId, exerciseName = exercise?.name ?: "Ukendt"))
                        else day
                    },
                    isDirty = true,
                    expandedDayId = dayId // Sørg for at dagen forbliver åben
                )
            }
            triggerAutoSave()
        }
    }

    fun removeExerciseFromDay(dayId: Long, slotId: Long) {
        val slot = _uiState.value.days.find { it.id == dayId }?.exercises?.find { it.id == slotId } ?: return
        lastDeletedExercise = Pair(dayId, slot)
        _uiState.update { state -> state.copy(days = state.days.map { day -> if (day.id == dayId) day.copy(exercises = day.exercises.filter { it.id != slotId }) else day }, isDirty = true) }

        viewModelScope.launch { _snackbarEvent.emit("Slettet: ${slot.exerciseName}") }
        triggerAutoSave()
    }

    fun undoLastDelete() {
        val (dayId, slot) = lastDeletedExercise ?: return
        lastDeletedExercise = null
        _uiState.update { state -> state.copy(days = state.days.map { day -> if (day.id == dayId) day.copy(exercises = day.exercises + slot) else day }) }
        triggerAutoSave()
    }

    private fun evaluateCanSave(name: String, days: List<WorkoutDayDraft>): Boolean = name.isNotBlank() && days.isNotEmpty()

    // 💾 DATABASE PERSISTENCE
    private suspend fun performSave(isDraft: Boolean): Long {
        val state = _uiState.value
        val daysWithSlots = state.days.mapIndexed { index, dayDraft ->
            WorkoutDayTemplate(
                id = dayDraft.id,
                programId = state.originalProgramId ?: state.draftProgramId ?: 0L,
                name = dayDraft.name,
                orderIndex = index
            )  to dayDraft.exercises.mapIndexed { slotIndex, exDraft ->
                ExerciseSlot(
                    id = if (exDraft.id < 0) 0L else exDraft.id, // Sørg for at nye slots får 0L så Room genererer ID
                    workoutDayId = dayDraft.id,
                    exerciseId = exDraft.exerciseId,
                    orderIndex = slotIndex,
                    targetSets = exDraft.sets.toIntOrNull() ?: 3,
                    targetReps = exDraft.reps.toIntOrNull() ?: 8,
                    targetRpe = exDraft.rpe.toFloatOrNull() ?: 8.0f,
                    targetWeight = exDraft.weight.toDoubleOrNull(), // No `?: 0.0` – keep null for "Auto"
                    notes = "",
                    progressionStrategyJson = exDraft.progressionStrategyJson   // 🆕

                )
            }
        }

        val existingProgram = state.originalProgramId?.let { repository.getProgramById(it) }

        val program = ProgramTemplate(
            id = state.originalProgramId ?: state.draftProgramId ?: 0L,
            name = state.programName,
            isDraft = isDraft,
            isActive = existingProgram?.isActive ?: false,          // 🆕 Bevar aktiv status
            currentWeek = existingProgram?.currentWeek ?: 1,        // 🆕 Bevar uge
            blockType = existingProgram?.blockType,                 // 🆕 Bevar blocktype
            mesoName = existingProgram?.mesoName,                   // 🆕 Bevar meso navn
            progressionScheme = existingProgram?.progressionScheme  // 🆕 Bevar progression scheme
        )

        val savedId = repository.saveFullProgram(program, daysWithSlots)

        if (isDraft && state.draftProgramId == null) {
            _uiState.update { it.copy(draftProgramId = savedId) }
        }
        return savedId
    }

    fun saveProgramFinal() {
        if (!_uiState.value.canSave) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                autoSaveJob?.cancel()
                val savedId = performSave(isDraft = false)
                _uiState.update { it.copy(isSaving = false, isDirty = false) }
                _saveSuccess.emit(savedId)
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }
}