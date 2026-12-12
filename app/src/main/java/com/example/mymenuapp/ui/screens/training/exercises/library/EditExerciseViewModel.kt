package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.local.ExerciseDao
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
    val startingWeightKg: String = "",
    val originalStartingWeightKg: Float = 0f,
    val isSaved: Boolean = false,
    val savedExerciseId: Long? = null,
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
    val originalIsCustom: Boolean = true,
    val isDirty: Boolean = false,
    /** Én-sigt besked til snackbar, fx når et udstyrsskift rydder brandet. */
    val noticeMessage: String? = null,
    val showDiscardDialog: Boolean = false,
    val showValidationErrors: Boolean = false,
    /** Sat når sletningen er gennemført; skærmen sender id og navn tilbage til bibliotekets Undo (#125.3). */
    val deletedExercise: LibraryDeleteRequest? = null,
    /** Navn, brand og udstyr som de var ved indlæsning; bruges til at se et skift på en øvelse med historik. */
    val originalName: String = "",
    val originalBrand: String = "",
    val originalEquipment: EquipmentType? = null,
    val showBrandChangeDialog: Boolean = false,
    /** Antal gennemførte sæt for øvelsen, så [BrandChangeDialog] viser omfanget af ændringen. */
    val loggedSetCount: Int = 0,
    /** Sættes når navn, udstyr og brand allerede findes; dialogen tilbyder at opdatere den række. */
    val pendingDuplicateId: Long? = null,
    val availableBrands: List<String> = emptyList(),
    val usageCount: Int = 0
)

internal const val MAX_MUSCLES_PER_ROW = 2

@HiltViewModel
class EditExerciseViewModel @Inject constructor(
    private val exerciseRepository: ExerciseRepository,
    private val savedStateHandle: SavedStateHandle,
    private val exerciseDao: ExerciseDao
) : ViewModel() {
    private val _uiState = MutableStateFlow(restoredState())
    val uiState: StateFlow<EditExerciseUiState> = _uiState.asStateFlow()
    private var currentExerciseId: Long = savedStateHandle[KEY_EXERCISE_ID] ?: -1L

    init {
        viewModelScope.launch {
            try {
                exerciseRepository.observeDistinctBrands().collect { brands ->
                    updateState { it.copy(availableBrands = brands) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Fallback: BrandNamePickerSheet tilbyder stadig standard-presets.
            }
        }
    }

    fun loadExercise(exerciseId: Long) {
        // Rotation re-runs the screen's LaunchedEffect; a reload here would discard unsaved edits.
        if (exerciseId == currentExerciseId && !_uiState.value.isLoading) return
        currentExerciseId = exerciseId
        if (exerciseId == -1L) {
            updateState {
                EditExerciseUiState(
                    isLoading = false,
                    originalIsCustom = true,
                    availableBrands = it.availableBrands
                )
            }
            return
        }
        viewModelScope.launch {
            updateState { it.copy(isLoading = true) }
            try {
                val exercise = exerciseRepository.getExerciseById(exerciseId)
                val usageCount = if (exercise != null) {
                    exerciseRepository.getExerciseUsageCount(exerciseId)
                } else 0
                updateState {
                    if (exercise != null) {
                        val primaryForEditor = exercise.primaryMuscles.firstOrNull()
                        val extraPrimaries = exercise.primaryMuscles.drop(1)
                        val displayStartingWeight = when {
                            exercise.equipment == EquipmentType.BARBELL && exercise.startingWeightKg <= 0f -> "20"
                            exercise.startingWeightKg > 0f ->
                                com.example.mymenuapp.ui.components.fmtInc(exercise.startingWeightKg)
                            else -> ""
                        }
                        it.copy(
                            isLoading = false, name = exercise.name,
                            primaryMuscle = primaryForEditor,
                            extraPrimaryMuscles = extraPrimaries,
                            secondaryMuscles = exercise.secondaryMuscles
                                .filter { muscle -> muscle != primaryForEditor && muscle !in extraPrimaries }
                                .toSet(),
                            equipment = exercise.equipment,
                            // Seed-brands er gemt som "HAMMER_STRENGTH"; vist og gemt igen som "Hammer Strength".
                            brand = brandDisplayName(exercise.brand),
                            originalName = exercise.name,
                            originalBrand = brandDisplayName(exercise.brand),
                            originalEquipment = exercise.equipment,
                            preferredIncrementKg = exercise.preferredIncrementKg,
                            originalPreferredIncrementKg = exercise.equipment?.defaultIncrementKg()
                                ?: exercise.preferredIncrementKg,
                            startingWeightKg = displayStartingWeight,
                            originalStartingWeightKg = exercise.startingWeightKg,
                            originalIsCustom = exercise.isCustom,
                            usageCount = usageCount,
                            isDirty = false, showDiscardDialog = false,
                            showValidationErrors = false,
                            deletedExercise = null,
                            pendingDuplicateId = null,
                            savedExerciseId = null
                        )
                    } else it.copy(isLoading = false, errorMessage = "Exercise not found")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateState { it.copy(isLoading = false, errorMessage = "Failed to load: ${e.message}") }
            }
        }
    }

    fun updateName(name: String) = updateState { it.copy(name = name, isDirty = true, showValidationErrors = false) }

    /** Primær-rækken: op til [MAX_MUSCLES_PER_ROW]; en muskel ligger kun i én række, og intet rykkes op automatisk. */
    fun togglePrimary(muscle: MuscleGroup) = updateState { state ->
        val primaries = state.primaries()
        when {
            muscle in primaries -> state.withPrimaries(primaries - muscle)
            primaries.size >= MAX_MUSCLES_PER_ROW -> state
            else -> state.withPrimaries(primaries + muscle)
                .copy(secondaryMuscles = state.secondaryMuscles - muscle)
        }.let { if (it === state) it else it.copy(isDirty = true, showValidationErrors = false) }
    }

    fun toggleSecondary(muscle: MuscleGroup) = updateState { state ->
        when {
            muscle in state.secondaryMuscles ->
                state.copy(secondaryMuscles = state.secondaryMuscles - muscle, isDirty = true)
            state.secondaryMuscles.size >= MAX_MUSCLES_PER_ROW -> state
            else -> state.withPrimaries(state.primaries() - muscle)
                .copy(secondaryMuscles = state.secondaryMuscles + muscle, isDirty = true)
        }
    }

    private fun EditExerciseUiState.primaries() =
        (listOfNotNull(primaryMuscle) + extraPrimaryMuscles).distinct()

    private fun EditExerciseUiState.withPrimaries(list: List<MuscleGroup>) =
        copy(primaryMuscle = list.firstOrNull(), extraPrimaryMuscles = list.drop(1))

    fun requestDiscard() {
        if (_uiState.value.isDirty) updateState { it.copy(showDiscardDialog = true) }
    }

    fun cancelDiscard() { updateState { it.copy(showDiscardDialog = false) } }
    fun confirmDiscard() { updateState { it.copy(showDiscardDialog = false, isDirty = false) } }

    fun setEquipment(type: EquipmentType?) = updateState { current ->
        val newType = if (current.equipment == type) null else type
        // Et vægttrin, der stadig er udstyrets standard, skal følge med over til det nye udstyr.
        val wasDefault = kotlin.math.abs(
            current.preferredIncrementKg - current.originalPreferredIncrementKg
        ) <= 0.001f
        val newInc = when {
            newType == null -> current.preferredIncrementKg
            newType == EquipmentType.BODYWEIGHT -> 0f
            wasDefault -> newType.defaultIncrementKg()
            else -> current.preferredIncrementKg
        }
        val isMachineOrCable = newType == EquipmentType.MACHINE || newType == EquipmentType.CABLE
        val clearsBrand = current.brand.isNotBlank() && !isMachineOrCable
        val newStartingWeight = when (newType) {
            EquipmentType.BARBELL -> "20"
            EquipmentType.MACHINE -> if (current.equipment == EquipmentType.MACHINE) current.startingWeightKg else ""
            else -> ""
        }
        current.copy(
            equipment = newType,
            preferredIncrementKg = newInc,
            originalPreferredIncrementKg = newType?.defaultIncrementKg()
                ?: current.originalPreferredIncrementKg,
            brand = if (isMachineOrCable) current.brand else "",
            startingWeightKg = newStartingWeight,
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
    fun setStartingWeight(weight: String) = updateState {
        val cleaned = weight.replace(',', '.').filter { c -> c.isDigit() || c == '.' }
        if (cleaned.count { c -> c == '.' } <= 1) it.copy(startingWeightKg = cleaned, isDirty = true) else it
    }
    /** Sletter straks og blødt, så historik og programmer bevares (#125.3). */
    fun deleteExercise() {
        if (currentExerciseId == -1L) return
        val deleted = LibraryDeleteRequest(currentExerciseId, _uiState.value.name.trim())
        viewModelScope.launch {
            try {
                exerciseRepository.softDeleteExercise(deleted.id)
                // Intet er tilbage at gemme: ellers spørger Back om "Discard changes?" på en slettet øvelse.
                updateState { it.copy(deletedExercise = deleted, isDirty = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateState { it.copy(errorMessage = "Failed to delete: ${e.message}") }
            }
        }
    }

    /** Fortryder sletningen, når editoren selv bærer Undo-snackbaren. */
    fun undoDelete() {
        val deleted = _uiState.value.deletedExercise ?: return
        updateState { it.copy(deletedExercise = null) }
        viewModelScope.launch {
            try {
                exerciseRepository.restoreExercise(deleted.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateState { it.copy(errorMessage = "Failed to undo: ${e.message}") }
            }
        }
    }

    fun consumeDeleted() = updateState { it.copy(deletedExercise = null) }

    fun dismissBrandChange() { updateState { it.copy(showBrandChangeDialog = false) } }

    /** [asNew]: gem som ny og lad den gamle stå; [renameConfirmed]: spring historik-spørgsmålet over. */
    fun saveExercise(asNew: Boolean = false, renameConfirmed: Boolean = false): Boolean =
        startSave(asNew = asNew, renameConfirmed = renameConfirmed, existingId = null)

    /** "Update existing": overskriv den række, dublet-dialogen pegede på, i stedet for at oprette en ny. */
    fun updateExistingDuplicate() {
        val duplicateId = _uiState.value.pendingDuplicateId ?: return
        updateState { it.copy(pendingDuplicateId = null) }
        startSave(asNew = false, renameConfirmed = true, existingId = duplicateId)
    }

    fun dismissDuplicate() = updateState { it.copy(pendingDuplicateId = null) }

    fun consumeError() = updateState { it.copy(errorMessage = null) }

    private fun startSave(asNew: Boolean, renameConfirmed: Boolean, existingId: Long?): Boolean {
        val state = _uiState.value
        if (!state.isDirty) return false
        if (state.name.isBlank() || state.primaryMuscle == null) {
            updateState { it.copy(showValidationErrors = true) }
            return false
        }
        if (state.name.trim().length > 50) {
            updateState {
                it.copy(
                    errorMessage = "Name must be 50 characters or less",
                    showValidationErrors = true
                )
            }
            return false
        }
        if (state.isSaving) return false
        updateState { it.copy(errorMessage = null, isSaving = true, showValidationErrors = false, showBrandChangeDialog = false) }
        viewModelScope.launch {
            try {
                val isNew = existingId == null && (currentExerciseId == -1L || asNew)
                if (existingId == null) {
                    val excludeId = if (isNew) null else currentExerciseId
                    val duplicate = findDuplicate(state, excludeId)
                    if (duplicate != null) {
                        updateState { it.copy(pendingDuplicateId = duplicate.id, isSaving = false) }
                        return@launch
                    }
                }
                val nameChanged = state.name.trim() != state.originalName.trim()
                val gearChanged = state.brand.trim() != state.originalBrand ||
                    state.equipment != state.originalEquipment
                val historyId = existingId ?: currentExerciseId
                // Et navneskift omskriver historikkens etiket lige så stille som et udstyrsskift (R7:LOGIC-011).
                if (!isNew && !renameConfirmed && (nameChanged || gearChanged) &&
                    exerciseRepository.hasHistory(historyId)
                ) {
                    val loggedSetCount = exerciseDao.getCompletedSetCount(historyId)
                    updateState {
                        it.copy(
                            showBrandChangeDialog = true,
                            loggedSetCount = loggedSetCount
                        )
                    }
                    return@launch
                }
                val primaries = (listOfNotNull(state.primaryMuscle) + state.extraPrimaryMuscles)
                    .distinct()
                val targetIsCustom = if (isNew) {
                    true
                } else if (existingId != null) {
                    exerciseRepository.getExerciseById(existingId)?.isCustom ?: false
                } else {
                    state.originalIsCustom
                }
                val exerciseToSave = Exercise(
                    id = existingId ?: if (isNew) 0L else currentExerciseId,
                    name = state.name.trim(),
                    // Alle primære bevares; en to-primær øvelse må ikke miste sin anden muskel ved gem.
                    primaryMuscles = primaries.toImmutableList(),
                    // Sekundære må ikke gentage nogen primær, heller ikke den ekstra primære.
                    secondaryMuscles = state.secondaryMuscles.filter { it !in primaries }.toImmutableList(),
                    isCustom = targetIsCustom,
                    equipment = state.equipment,
                    brand = state.brand.trim().ifBlank { null },
                    preferredIncrementKg = state.preferredIncrementKg,
                    startingWeightKg = when (state.equipment) {
                        EquipmentType.BARBELL -> {
                            val parsed = state.startingWeightKg.toFloatOrNull() ?: 20f
                            if (parsed <= 0f) 20f else parsed
                        }
                        EquipmentType.MACHINE -> (state.startingWeightKg.toFloatOrNull() ?: 0f).coerceAtLeast(0f)
                        else -> 0f
                    }
                )
                val savedId = exerciseRepository.insertOrUpdateExercise(exerciseToSave)
                if (currentExerciseId == -1L || asNew || existingId != null) currentExerciseId = savedId
                updateState { it.copy(isSaved = true, isDirty = false, savedExerciseId = savedId) }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { updateState { it.copy(errorMessage = "Failed to save: ${e.message}") } }
            finally { updateState { it.copy(isSaving = false) } }
        }
        return true
    }

    /** Samme (navn, udstyr, brand) betyder samme øvelse; id'et undtages, så en redigering ikke rammer sig selv. */
    private suspend fun findDuplicate(state: EditExerciseUiState, excludeId: Long?): Exercise? {
        val name = state.name.trim()
        val brand = state.brand.trim()
        return exerciseRepository.getAllExercisesWithPerformance()
            .asSequence()
            .map { it.exercise }
            .firstOrNull { exercise ->
                exercise.id != excludeId &&
                    exercise.name.trim().equals(name, ignoreCase = true) &&
                    exercise.equipment == state.equipment &&
                    brandDisplayName(exercise.brand).equals(brandDisplayName(brand), ignoreCase = true)
            }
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
        savedStateHandle[KEY_ORIGINAL_NAME] = state.originalName
        savedStateHandle[KEY_ORIGINAL_BRAND] = state.originalBrand
        savedStateHandle[KEY_ORIGINAL_EQUIPMENT] = state.originalEquipment?.name
        savedStateHandle[KEY_INCREMENT] = state.preferredIncrementKg
        savedStateHandle[KEY_ORIGINAL_INCREMENT] = state.originalPreferredIncrementKg
        savedStateHandle[KEY_STARTING_WEIGHT] = state.startingWeightKg
        savedStateHandle[KEY_ORIGINAL_STARTING_WEIGHT] = state.originalStartingWeightKg
        savedStateHandle[KEY_ORIGINAL_CUSTOM] = state.originalIsCustom
        savedStateHandle[KEY_IS_DIRTY] = state.isDirty
        savedStateHandle[KEY_USAGE_COUNT] = state.usageCount
        savedStateHandle[KEY_SHOW_DISCARD_DIALOG] = state.showDiscardDialog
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
            // Ældre gemt formular uden nøglen: navnet var originalt, indtil brugeren ændrede det.
            originalName = savedStateHandle[KEY_ORIGINAL_NAME] ?: savedStateHandle[KEY_NAME] ?: "",
            originalBrand = savedStateHandle[KEY_ORIGINAL_BRAND] ?: "",
            originalEquipment = savedStateHandle.get<String>(KEY_ORIGINAL_EQUIPMENT)?.let(::equipmentOrNull),
            preferredIncrementKg = savedStateHandle[KEY_INCREMENT] ?: 2.5f,
            originalPreferredIncrementKg = savedStateHandle[KEY_ORIGINAL_INCREMENT] ?: 2.5f,
            startingWeightKg = savedStateHandle[KEY_STARTING_WEIGHT] ?: "",
            originalStartingWeightKg = savedStateHandle[KEY_ORIGINAL_STARTING_WEIGHT] ?: 0f,
            originalIsCustom = savedStateHandle[KEY_ORIGINAL_CUSTOM] ?: true,
            isDirty = savedStateHandle[KEY_IS_DIRTY] ?: false,
            usageCount = savedStateHandle[KEY_USAGE_COUNT] ?: 0,
            showDiscardDialog = savedStateHandle[KEY_SHOW_DISCARD_DIALOG] ?: false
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
        const val KEY_ORIGINAL_NAME = "ee_original_name"
        const val KEY_ORIGINAL_BRAND = "ee_original_brand"
        const val KEY_ORIGINAL_EQUIPMENT = "ee_original_equipment"
        const val KEY_INCREMENT = "ee_increment"
        const val KEY_ORIGINAL_INCREMENT = "ee_original_increment"
        const val KEY_STARTING_WEIGHT = "ee_starting_weight"
        const val KEY_ORIGINAL_STARTING_WEIGHT = "ee_original_starting_weight"
        const val KEY_ORIGINAL_CUSTOM = "ee_original_custom"
        const val KEY_IS_DIRTY = "ee_is_dirty"
        const val KEY_USAGE_COUNT = "ee_usage_count"
        const val KEY_SHOW_DISCARD_DIALOG = "ee_show_discard_dialog"
    }
}
