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
    /** Primære muskler ud over den redigerede; bevares ved gem, så en to-primær øvelse ikke mister en. */
    val extraPrimaryMuscles: List<MuscleGroup> = emptyList(),
    val secondaryMuscles: Set<MuscleGroup> = emptySet(),
    val equipment: EquipmentType? = null,
    val brand: String = "",
    val preferredIncrementKg: Float = 2.5f,
    /** Udstyrets standardtrin; forskel fra [preferredIncrementKg] = bevidst override. */
    val originalPreferredIncrementKg: Float = 2.5f,
    val isSaved: Boolean = false,
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
    val originalIsCustom: Boolean = true,
    val isDirty: Boolean = false,
    /** Én-sigt besked til snackbar, fx når et udstyrsskift rydder brandet. */
    val noticeMessage: String? = null,
    val showDiscardDialog: Boolean = false,
    val showValidationErrors: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val isDeleted: Boolean = false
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
                    val primaryForEditor = exercise.primaryMuscles.firstOrNull()
                    val extraPrimaries = exercise.primaryMuscles.drop(1)
                    it.copy(
                        isLoading = false, name = exercise.name,
                        primaryMuscle = primaryForEditor,
                        extraPrimaryMuscles = extraPrimaries,
                        secondaryMuscles = exercise.secondaryMuscles
                            .filter { muscle -> muscle != primaryForEditor && muscle !in extraPrimaries }
                            .toSet(),
                        equipment = exercise.equipment,
                        brand = exercise.brand ?: "",
                        preferredIncrementKg = exercise.preferredIncrementKg,
                        originalPreferredIncrementKg = exercise.equipment?.defaultIncrementKg()
                            ?: exercise.preferredIncrementKg,
                        originalIsCustom = exercise.isCustom,
                        isDirty = false, showDiscardDialog = false,
                        showValidationErrors = false,
                        showDeleteDialog = false,
                        isDeleted = false
                    )
                } else it.copy(isLoading = false, errorMessage = "Exercise not found")
            }
        }
    }

    fun updateName(name: String) = _uiState.update { it.copy(name = name, isDirty = true, showValidationErrors = false) }

    fun toggleMuscle(muscle: MuscleGroup) {
        _uiState.update { state ->
            val primaries = (listOfNotNull(state.primaryMuscle) + state.extraPrimaryMuscles).distinct()
            val secondaries = state.secondaryMuscles.toMutableList()

            when {
                primaries.firstOrNull() == muscle -> {
                    val remaining = primaries.drop(1)
                    val promoted = remaining.firstOrNull()
                        ?: if (secondaries.isEmpty()) null else secondaries.removeAt(0)
                    state.copy(
                        primaryMuscle = promoted,
                        extraPrimaryMuscles = remaining.drop(1),
                        secondaryMuscles = secondaries.toSet(),
                        isDirty = true,
                        showValidationErrors = false
                    )
                }
                primaries.contains(muscle) -> {
                    state.copy(
                        extraPrimaryMuscles = primaries.filterNot { it == muscle }.drop(1),
                        isDirty = true,
                        showValidationErrors = false
                    )
                }
                secondaries.contains(muscle) -> {
                    secondaries.remove(muscle)
                    state.copy(
                        secondaryMuscles = secondaries.toSet(),
                        isDirty = true
                    )
                }
                primaries.isEmpty() -> {
                    state.copy(
                        primaryMuscle = muscle,
                        isDirty = true,
                        showValidationErrors = false
                    )
                }
                secondaries.size < 2 -> {
                    secondaries.add(muscle)
                    state.copy(
                        secondaryMuscles = secondaries.toSet(),
                        isDirty = true
                    )
                }
                else -> {
                    secondaries[1] = muscle
                    state.copy(
                        secondaryMuscles = secondaries.toSet(),
                        isDirty = true
                    )
                }
            }
        }
    }

    fun setPrimaryMuscle(muscle: MuscleGroup) = _uiState.update {
        it.copy(
            primaryMuscle = muscle,
            extraPrimaryMuscles = emptyList(),
            secondaryMuscles = it.secondaryMuscles - muscle,
            isDirty = true,
            showValidationErrors = false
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
            newType == null -> current.preferredIncrementKg
            current.equipment == null -> newType.defaultIncrementKg()
            current.preferredIncrementKg == 0f -> newType.defaultIncrementKg()
            newType == EquipmentType.BODYWEIGHT -> 0f
            else -> current.preferredIncrementKg
        }
        val isMachineOrCable = newType == EquipmentType.MACHINE || newType == EquipmentType.CABLE
        val clearsBrand = current.brand.isNotBlank() && !isMachineOrCable
        current.copy(
            equipment = newType,
            preferredIncrementKg = newInc,
            originalPreferredIncrementKg = newType?.defaultIncrementKg()
                ?: current.originalPreferredIncrementKg,
            brand = if (isMachineOrCable) current.brand else "",
            noticeMessage = if (clearsBrand) {
                "Brand cleared: it only applies to Machine or Cable."
            } else {
                current.noticeMessage
            },
            isDirty = true
        )
    }
    fun consumeNotice() = _uiState.update { it.copy(noticeMessage = null) }
    fun setBrand(brand: String) = _uiState.update { it.copy(brand = brand, isDirty = true) }

    fun setPreferredIncrement(increment: Float) = _uiState.update { it.copy(preferredIncrementKg = increment.coerceAtLeast(0.1f), isDirty = true) }
    fun toggleSecondaryMuscle(muscle: MuscleGroup) {
        _uiState.update { state ->
            val current = state.secondaryMuscles.toMutableSet()
            if (current.contains(muscle)) current.remove(muscle) else current.add(muscle)
            state.copy(secondaryMuscles = current, isDirty = true)
        }
    }

    fun requestDelete() {
        _uiState.update { it.copy(showDeleteDialog = true) }
    }

    fun dismissDelete() {
        _uiState.update { it.copy(showDeleteDialog = false) }
    }

    fun confirmDelete() {
        if (currentExerciseId == -1L) return
        viewModelScope.launch {
            try {
                exerciseRepository.deleteExercise(currentExerciseId)
                _uiState.update { it.copy(isDeleted = true, showDeleteDialog = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        showDeleteDialog = false,
                        errorMessage = "Failed to delete: ${e.message}"
                    )
                }
            }
        }
    }

    fun saveExercise(): Boolean {
        val state = _uiState.value
        if (state.name.isBlank() || state.primaryMuscle == null) {
            _uiState.update { it.copy(showValidationErrors = true) }
            return false
        }
        if (state.name.length > 50) {
            _uiState.update {
                it.copy(
                    errorMessage = "Name must be 50 characters or less",
                    showValidationErrors = true
                )
            }
            return false
        }
        if (state.isSaving) return false
        _uiState.update { it.copy(errorMessage = null, isSaving = true, showValidationErrors = false) }
        viewModelScope.launch {
            try {
                val exerciseToSave = Exercise(
                    id = if (currentExerciseId == -1L) 0L else currentExerciseId,
                    name = state.name.trim(),
                    // Alle primære bevares; en to-primær øvelse må ikke miste sin anden muskel ved gem.
                    primaryMuscles = (listOfNotNull(state.primaryMuscle) + state.extraPrimaryMuscles)
                        .distinct()
                        .toImmutableList(),
                    secondaryMuscles = state.secondaryMuscles.filter { it != state.primaryMuscle }.toImmutableList(),
                    isCustom = if (currentExerciseId == -1L) true else state.originalIsCustom,
                    equipment = state.equipment,
                    brand = state.brand.trim().ifBlank { null },
                    preferredIncrementKg = state.preferredIncrementKg
                )
                val savedId = exerciseRepository.insertOrUpdateExercise(exerciseToSave)
                if (currentExerciseId == -1L) currentExerciseId = savedId
                _uiState.update { it.copy(isSaved = true, isDirty = false) }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { _uiState.update { it.copy(errorMessage = "Failed to save: ${e.message}") } }
            finally { _uiState.update { it.copy(isSaving = false) } }
        }
        return true
    }
}
