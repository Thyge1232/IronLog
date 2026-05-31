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

    private val _selectionMode = MutableStateFlow(false)
    val selectionMode: StateFlow<Boolean> = _selectionMode.asStateFlow()

    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()

    private val _deleteConfirmId = MutableStateFlow<Long?>(null)
    val deleteConfirmId: StateFlow<Long?> = _deleteConfirmId.asStateFlow()

    private val _allExercises = MutableStateFlow<List<ExerciseWithMeta>>(emptyList())

    // 🆕 BUG FIX: Eksplicit flag der først sættes efter Room har returneret data.
    private val _hasInitialLoadCompleted = MutableStateFlow(false)

    init {
        loadExercises()
    }

    // 🆕 BUG FIX: Funktionen er nu public og idempotent.
    // UI'et kalder denne via LaunchedEffect bundet til Lifecycle.Event.ON_RESUME.
    fun loadExercises() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _allExercises.value = exerciseRepository.getAllExercisesWithPerformance()
                _hasInitialLoadCompleted.value = true
            } catch (e: Exception) {
                Log.e("ExerciseLibrary", "Failed to load exercises", e)
                _hasInitialLoadCompleted.value = true
            }
        }
    }

    val uiState: StateFlow<ExerciseLibraryUiState> = combine(
        _allExercises,
        _searchQuery.debounce(300),
        _filterMuscle,       // 🆕 BUG FIX: Fjernet .debounce(150) for instant reaktion
        _filterEquipmentType, // 🆕 BUG FIX: Fjernet .debounce(150) for instant reaktion
        _hasInitialLoadCompleted
    ) { exercises, query, muscle, equip, hasLoaded ->
        val filtered = exercises
            .filter { meta ->
                // 🆕 BUG FIX: Udvidet søgning der matcher på Name, Brand OG Equipment.
                val matchesSearch = query.isBlank() || run {
                    val q = query.trim()
                    meta.exercise.name.contains(q, ignoreCase = true) ||
                            meta.exercise.brand?.contains(q, ignoreCase = true) == true ||
                            meta.exercise.equipment?.name?.contains(q, ignoreCase = true) == true
                }
                val matchesMuscle = muscle == null || meta.exercise.primaryMuscles.contains(muscle)
                val matchesEquip = equip == null || meta.exercise.equipment == equip

                matchesSearch && matchesMuscle && matchesEquip
            }
            .distinctBy { it.exercise.id }
            .groupBy { it.exercise.primaryMuscles.firstOrNull() ?: MuscleGroup.CORE }
            .mapValues { (_, list) -> list.sortedWith(compareBy({ it.exercise.name }, { it.exercise.brand ?: " " })) }

        ExerciseLibraryUiState(
            groupedExercises = filtered,
            searchQuery = query,
            filterMuscle = muscle,
            filterEquipmentType = equip,
            isLoading = !hasLoaded
        )
    }.flowOn(Dispatchers.Default)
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
        viewModelScope.launch {
            exerciseRepository.softDeleteExercise(id)
            loadExercises() // 🆕 BUG FIX: Genindlæs efter sletning for at opdatere UI med det samme
        }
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
                isSwapMode    -> setOf(id)
                id in current -> current - id
                else          -> current + id
            }
        }
    }
}