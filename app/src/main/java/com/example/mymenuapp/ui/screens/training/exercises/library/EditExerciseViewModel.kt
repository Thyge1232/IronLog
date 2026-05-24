package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.repository.ExerciseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

// EditExerciseUiState — tilføj errorMessage, fjern originalPrimaryMuscles
data class EditExerciseUiState(
    val isLoading: Boolean = true,
    val name: String = "",
    val primaryMuscle: MuscleGroup? = null,
    val secondaryMuscles: Set<MuscleGroup> = emptySet(),
    val equipment: EquipmentType? = null,
    val brand: String = "",
    val preferredIncrementKg: Float = 2.5f,
    val isSaved: Boolean = false,
    val errorMessage: String? = null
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
        if (exerciseId == -1L) {
            _uiState.value = EditExerciseUiState(isLoading = false)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val exercise = exerciseRepository.getExerciseById(exerciseId)
            _uiState.update {
                if (exercise != null) {
                    it.copy(
                        isLoading = false,
                        name = exercise.name,
                        primaryMuscle = exercise.primaryMuscles.firstOrNull(),
                        secondaryMuscles = exercise.secondaryMuscles.toSet(),
                        equipment = exercise.equipment,
                        brand = exercise.brand ?: "",
                        preferredIncrementKg = exercise.preferredIncrementKg
                    )
                } else {
                    it.copy(isLoading = false, errorMessage = "Exercise not found")
                }
            }
        }
    }
    fun updateName(name: String) = _uiState.update { it.copy(name = name) }
    fun setPrimaryMuscle(muscle: MuscleGroup) = _uiState.update { it.copy(primaryMuscle = muscle) }
    fun setEquipment(type: EquipmentType?) = _uiState.update { it.copy(equipment = type) }
    fun setBrand(brand: String) = _uiState.update { it.copy(brand = brand.uppercase()) }
    fun setPreferredIncrement(increment: Float) = _uiState.update { it.copy(preferredIncrementKg = increment) }

    fun toggleSecondaryMuscle(muscle: MuscleGroup) {
        _uiState.update { state ->
            val current = state.secondaryMuscles.toMutableSet()
            if (current.contains(muscle)) current.remove(muscle) else current.add(muscle)
            state.copy(secondaryMuscles = current)
        }
    }

    fun saveExercise() {
        val state = _uiState.value
        if (state.name.isBlank() || state.primaryMuscle == null) return
        _uiState.update { it.copy(errorMessage = null) }

        viewModelScope.launch {
            try {
                val exerciseToSave = Exercise(
                    id = if (currentExerciseId == -1L) 0L else currentExerciseId,
                    name = state.name.trim(),
                    primaryMuscles = listOf(state.primaryMuscle),
                    secondaryMuscles = state.secondaryMuscles.toList(),
                    isCustom = true,
                    equipment = state.equipment,
                    brand = state.brand.ifBlank { null },
                    preferredIncrementKg = state.preferredIncrementKg
                )
                val savedId = exerciseRepository.insertOrUpdateExercise(exerciseToSave)
                if (currentExerciseId == -1L) currentExerciseId = savedId  // ← fang det auto-genererede ID
                _uiState.update { it.copy(isSaved = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Failed to save: ${e.message}") }
            }
        }
    }
}