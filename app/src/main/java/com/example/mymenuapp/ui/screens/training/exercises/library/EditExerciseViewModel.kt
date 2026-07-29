package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.defaultIncrementKg
import com.example.mymenuapp.data.repository.ExerciseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

data class EditExerciseUiState(
    val isLoading: Boolean = true,
    val name: String = "",
    val primaryMuscle: MuscleGroup? = null,
    val secondaryMuscles: Set<MuscleGroup> = emptySet(),
    val equipment: EquipmentType? = null,
    val brand: String = "",
    val preferredIncrementKg: Float = 2.5f,
    val isSaved: Boolean = false,
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
    val originalIsCustom: Boolean = true,
    val isDirty: Boolean = false,            // P1-1
    val showDiscardDialog: Boolean = false   // P1-1
)

@HiltViewModel
class EditExerciseViewModel @Inject constructor(
    private val exerciseRepository: ExerciseRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(EditExerciseUiState())
    val uiState: StateFlow<EditExerciseUiState> = _uiState.asStateFlow()
    private var currentExerciseId: Long = -1L

    fun loadExercise(exerciseId: Long) {
        currentExerciseId = exerciseId
        if (exerciseId == -1L) { _uiState.value = EditExerciseUiState(isLoading = false, originalIsCustom = true); return }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val exercise = exerciseRepository.getExerciseById(exerciseId)
            _uiState.update {
                if (exercise != null) {
                    val primary = exercise.primaryMuscles.firstOrNull()
                    it.copy(
                        isLoading = false, name = exercise.name,
                        primaryMuscle = primary,
                        secondaryMuscles = exercise.secondaryMuscles.filter { it != primary }.toSet(),  // P1-3: healer korrupt DB-data
                        equipment = exercise.equipment,
                        brand = exercise.brand ?: "",
                        preferredIncrementKg = exercise.preferredIncrementKg,
                        originalIsCustom = exercise.isCustom,
                        isDirty = false, showDiscardDialog = false
                    )
                } else it.copy(isLoading = false, errorMessage = "Exercise not found")
            }
        }
    }

    fun updateName(name: String) = _uiState.update { it.copy(name = name, isDirty = true) }
    fun setPrimaryMuscle(muscle: MuscleGroup) = _uiState.update {
        it.copy(
            primaryMuscle = muscle,
            secondaryMuscles = it.secondaryMuscles - muscle,  // P1-3: rens duplikat live
            isDirty = true
        )
    }
    fun requestDiscard() {
        if (_uiState.value.isDirty) _uiState.update { it.copy(showDiscardDialog = true) }
    }

    fun cancelDiscard() { _uiState.update { it.copy(showDiscardDialog = false) } }
    fun confirmDiscard() { _uiState.update { it.copy(showDiscardDialog = false, isDirty = false) } }

    fun setEquipment(type: EquipmentType?) = _uiState.update { current ->
        val newType = if (current.equipment == type) null else type
        val newInc = when {
            newType == null -> current.preferredIncrementKg                      // deselect: behold
            current.equipment == null -> newType.defaultIncrementKg()            // første valg: equipment-default (DB→2.0)
            current.preferredIncrementKg == 0f -> newType.defaultIncrementKg()   // væk fra bodyweight: equipment-default
            newType == EquipmentType.BODYWEIGHT -> 0f                            // til bodyweight: ingen load
            else -> current.preferredIncrementKg                                 // switch mellem ikke-BW: behold brugers værdi
        }
        current.copy(equipment = newType, preferredIncrementKg = newInc, isDirty = true)
    }
    fun setBrand(brand: String) = _uiState.update { it.copy(brand = brand, isDirty = true) }

    fun setPreferredIncrement(increment: Float) = _uiState.update { it.copy(preferredIncrementKg = increment.coerceAtLeast(0.5f), isDirty = true) }
    fun toggleSecondaryMuscle(muscle: MuscleGroup) {
        _uiState.update { state ->
            val current = state.secondaryMuscles.toMutableSet()
            if (current.contains(muscle)) current.remove(muscle) else current.add(muscle)
            state.copy(secondaryMuscles = current, isDirty = true)
        }
    }

    fun saveExercise() {
        val state = _uiState.value
        if (state.isSaving || state.name.isBlank() || state.primaryMuscle == null) return
        _uiState.update { it.copy(errorMessage = null, isSaving = true) }
        viewModelScope.launch {
            try {
                val exerciseToSave = Exercise(
                    id = if (currentExerciseId == -1L) 0L else currentExerciseId,
                    name = state.name.trim(),
                    primaryMuscles = listOfNotNull(state.primaryMuscle).toImmutableList(),
                    secondaryMuscles = state.secondaryMuscles.filter { it != state.primaryMuscle }.toImmutableList(),
                    isCustom = if (currentExerciseId == -1L) true else state.originalIsCustom,
                    equipment = state.equipment,
                    brand = state.brand.trim().ifBlank { null },
                    preferredIncrementKg = state.preferredIncrementKg
                )
                val savedId = exerciseRepository.insertOrUpdateExercise(exerciseToSave)
                if (currentExerciseId == -1L) currentExerciseId = savedId
                _uiState.update { it.copy(isSaved = true) }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { _uiState.update { it.copy(errorMessage = "Failed to save: ${e.message}") } }
            finally { _uiState.update { it.copy(isSaving = false) } }
        }
    }
}