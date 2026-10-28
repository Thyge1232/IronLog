package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.lifecycle.SavedStateHandle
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
    private val exerciseRepository: ExerciseRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val _uiState = MutableStateFlow(restoredState())
    val uiState: StateFlow<EditExerciseUiState> = _uiState.asStateFlow()
    private var currentExerciseId: Long = savedStateHandle[KEY_EXERCISE_ID] ?: -1L

    fun loadExercise(exerciseId: Long) {
        // Rotation re-runs the screen's LaunchedEffect; a reload here would discard unsaved edits.
        if (exerciseId == currentExerciseId && !_uiState.value.isLoading) return
        currentExerciseId = exerciseId
        if (exerciseId == -1L) { updateState { EditExerciseUiState(isLoading = false, originalIsCustom = true) }; return }
        viewModelScope.launch {
            updateState { it.copy(isLoading = true) }
            val exercise = exerciseRepository.getExerciseById(exerciseId)
            updateState {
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

    fun updateName(name: String) = updateState { it.copy(name = name, isDirty = true, showValidationErrors = false) }

    fun toggleMuscle(muscle: MuscleGroup) {
        updateState { state ->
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

    fun setPrimaryMuscle(muscle: MuscleGroup) = updateState {
        it.copy(
            primaryMuscle = muscle,
            extraPrimaryMuscles = emptyList(),
            secondaryMuscles = it.secondaryMuscles - muscle,
            isDirty = true,
            showValidationErrors = false
        )
    }
    fun requestDiscard() {
        if (_uiState.value.isDirty) updateState { it.copy(showDiscardDialog = true) }
    }

    fun cancelDiscard() { updateState { it.copy(showDiscardDialog = false) } }
    fun confirmDiscard() { updateState { it.copy(showDiscardDialog = false, isDirty = false) } }

    fun setEquipment(type: EquipmentType?) = updateState { current ->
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
    fun consumeNotice() = updateState { it.copy(noticeMessage = null) }
    fun setBrand(brand: String) = updateState { it.copy(brand = brand, isDirty = true) }

    fun setPreferredIncrement(increment: Float) = updateState { it.copy(preferredIncrementKg = increment.coerceAtLeast(0.1f), isDirty = true) }
    fun toggleSecondaryMuscle(muscle: MuscleGroup) {
        updateState { state ->
            val current = state.secondaryMuscles.toMutableSet()
            if (current.contains(muscle)) current.remove(muscle) else current.add(muscle)
            state.copy(secondaryMuscles = current, isDirty = true)
        }
    }

    fun requestDelete() {
        updateState { it.copy(showDeleteDialog = true) }
    }

    fun dismissDelete() {
        updateState { it.copy(showDeleteDialog = false) }
    }

    fun confirmDelete() {
        if (currentExerciseId == -1L) return
        viewModelScope.launch {
            try {
                exerciseRepository.deleteExercise(currentExerciseId)
                updateState { it.copy(isDeleted = true, showDeleteDialog = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateState {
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
            updateState { it.copy(showValidationErrors = true) }
            return false
        }
        if (state.name.length > 50) {
            updateState {
                it.copy(
                    errorMessage = "Name must be 50 characters or less",
                    showValidationErrors = true
                )
            }
            return false
        }
        if (state.isSaving) return false
        updateState { it.copy(errorMessage = null, isSaving = true, showValidationErrors = false) }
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
                updateState { it.copy(isSaved = true, isDirty = false) }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { updateState { it.copy(errorMessage = "Failed to save: ${e.message}") } }
            finally { updateState { it.copy(isSaving = false) } }
        }
        return true
    }

    private fun updateState(transform: (EditExerciseUiState) -> EditExerciseUiState) {
        while (true) {
            val current = _uiState.value
            val next = transform(current)
            if (_uiState.compareAndSet(current, next)) {
                persistFormState(next)
                return
            }
        }
    }

    private fun persistFormState(state: EditExerciseUiState) {
        savedStateHandle[KEY_HAS_FORM] = !state.isLoading
        savedStateHandle[KEY_EXERCISE_ID] = currentExerciseId
        if (state.isLoading) return
        savedStateHandle[KEY_NAME] = state.name
        savedStateHandle[KEY_PRIMARY_MUSCLE] = state.primaryMuscle?.name
        savedStateHandle[KEY_EXTRA_PRIMARIES] = ArrayList(state.extraPrimaryMuscles.map { it.name })
        savedStateHandle[KEY_SECONDARIES] = ArrayList(state.secondaryMuscles.map { it.name })
        savedStateHandle[KEY_EQUIPMENT] = state.equipment?.name
        savedStateHandle[KEY_BRAND] = state.brand
        savedStateHandle[KEY_INCREMENT] = state.preferredIncrementKg
        savedStateHandle[KEY_ORIGINAL_INCREMENT] = state.originalPreferredIncrementKg
        savedStateHandle[KEY_ORIGINAL_CUSTOM] = state.originalIsCustom
        savedStateHandle[KEY_IS_DIRTY] = state.isDirty
    }

    private fun restoredState(): EditExerciseUiState {
        if (savedStateHandle.get<Boolean>(KEY_HAS_FORM) != true) return EditExerciseUiState()
        return EditExerciseUiState(
            isLoading = false,
            name = savedStateHandle[KEY_NAME] ?: "",
            primaryMuscle = savedStateHandle.get<String>(KEY_PRIMARY_MUSCLE)?.let(::muscleOrNull),
            extraPrimaryMuscles = savedStateHandle.get<ArrayList<String>>(KEY_EXTRA_PRIMARIES)
                .orEmpty().mapNotNull(::muscleOrNull),
            secondaryMuscles = savedStateHandle.get<ArrayList<String>>(KEY_SECONDARIES)
                .orEmpty().mapNotNull(::muscleOrNull).toSet(),
            equipment = savedStateHandle.get<String>(KEY_EQUIPMENT)?.let(::equipmentOrNull),
            brand = savedStateHandle[KEY_BRAND] ?: "",
            preferredIncrementKg = savedStateHandle[KEY_INCREMENT] ?: 2.5f,
            originalPreferredIncrementKg = savedStateHandle[KEY_ORIGINAL_INCREMENT] ?: 2.5f,
            originalIsCustom = savedStateHandle[KEY_ORIGINAL_CUSTOM] ?: true,
            isDirty = savedStateHandle[KEY_IS_DIRTY] ?: false
        )
    }

    private fun muscleOrNull(name: String): MuscleGroup? =
        runCatching { MuscleGroup.valueOf(name) }.getOrNull()

    private fun equipmentOrNull(name: String): EquipmentType? =
        runCatching { EquipmentType.valueOf(name) }.getOrNull()

    private companion object {
        const val KEY_HAS_FORM = "ee_has_form"
        const val KEY_EXERCISE_ID = "ee_exercise_id"
        const val KEY_NAME = "ee_name"
        const val KEY_PRIMARY_MUSCLE = "ee_primary_muscle"
        const val KEY_EXTRA_PRIMARIES = "ee_extra_primaries"
        const val KEY_SECONDARIES = "ee_secondaries"
        const val KEY_EQUIPMENT = "ee_equipment"
        const val KEY_BRAND = "ee_brand"
        const val KEY_INCREMENT = "ee_increment"
        const val KEY_ORIGINAL_INCREMENT = "ee_original_increment"
        const val KEY_ORIGINAL_CUSTOM = "ee_original_custom"
        const val KEY_IS_DIRTY = "ee_is_dirty"
    }
}
