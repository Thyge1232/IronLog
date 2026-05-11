package com.example.mymenuapp.ui.screens.training.exercises.library

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.local.ExerciseDao.ExerciseWithMeta
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.repository.ExerciseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ExerciseLibraryUiState(
    val groupedExercises: Map<MuscleGroup, List<ExerciseWithMeta>> = emptyMap(),
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val filterMuscle: MuscleGroup? = null,
    val filterEquipmentType: EquipmentType? = null
)

@HiltViewModel
class ExerciseLibraryViewModel @Inject constructor(
    private val exerciseRepository: ExerciseRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    private val _filterMuscle = MutableStateFlow<MuscleGroup?>(null)
    private val _filterEquipmentType = MutableStateFlow<EquipmentType?>(null)

    // Multi‑select state
    private val _selectionMode = MutableStateFlow(false)
    val selectionMode: StateFlow<Boolean> = _selectionMode.asStateFlow()

    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()
    private val _deleteConfirmId = MutableStateFlow<Long?>(null)
    val deleteConfirmId: StateFlow<Long?> = _deleteConfirmId.asStateFlow()
    // 1. Interne cache-flows for rådata
    private val _allExercises = MutableStateFlow<List<ExerciseWithMeta>>(emptyList())

    // 2. Load data one-shot ved init (eller via en refresh-funktion)
    init {
        loadExercises()
    }

    fun loadExercises() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _allExercises.value = exerciseRepository.getAllExercisesWithPerformance()
            } catch (e: Exception) {
                Log.e("ExerciseLibrary", "Failed to load exercises", e)
            }
        }
    }

    // 3. Reaktiv filtrering udelukkende i RAM via combine på StateFlows
    val uiState: StateFlow<ExerciseLibraryUiState> = combine(
        _allExercises, // ✅ Nu et StateFlow, så combine virker!
        _searchQuery.debounce(300),
        _filterMuscle.debounce(150),
        _filterEquipmentType.debounce(150)
    ) { exercises, query, muscle, equip ->
        val filtered = exercises
            .filter { meta ->
                (query.isBlank() || meta.exercise.name.contains(query, ignoreCase = true)) &&
                        (muscle == null || meta.exercise.primaryMuscles.contains(muscle)) &&
                        (equip == null || meta.exercise.equipment == equip)
            }
            .distinctBy { it.exercise.id }
            .groupBy { it.exercise.primaryMuscles.firstOrNull() ?: MuscleGroup.CORE }
            .mapValues { (_, list) -> list.sortedWith(compareBy({ it.exercise.name }, { it.exercise.brand ?: "" })) }

        ExerciseLibraryUiState(
            groupedExercises = filtered,
            searchQuery = query,
            filterMuscle = muscle,
            filterEquipmentType = equip,
            isLoading = false
        )
    }.flowOn(Dispatchers.Default) // ✅ Filtrering kører på Default thread, ikke Main
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ExerciseLibraryUiState(isLoading = true)
        )

    fun startSelectionWithItem(id: Long) {
        _selectionMode.value = true
        _selectedIds.update { it + id }
    }

    fun requestDelete(exerciseId: Long) {
        _deleteConfirmId.value = exerciseId
    }

    fun confirmDelete() {
        val id = _deleteConfirmId.value ?: return
        _deleteConfirmId.value = null
        viewModelScope.launch { exerciseRepository.softDeleteExercise(id) }
    }

    fun cancelDelete() {
        _deleteConfirmId.value = null
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun setMuscleFilter(muscle: MuscleGroup?) {
        _filterMuscle.value = muscle
    }

    fun setEquipmentTypeFilter(equipment: EquipmentType?) {
        _filterEquipmentType.value = equipment
    }

    fun toggleSelectionMode(enabled: Boolean) {
        _selectionMode.value = enabled
        if (!enabled) _selectedIds.value = emptySet()
    }

    fun toggleExerciseSelection(id: Long, isSwapMode: Boolean = false) {
        _selectedIds.update { current ->
            when {
                isSwapMode    -> setOf(id)          // enkelt valg, ingen afmarkering
                id in current -> current - id
                else          -> current + id
            }
        }
    }



}