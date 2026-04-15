package com.example.mymenuapp.ui.screens.training.exercises.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.repository.ExerciseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class ExerciseLibraryUiState(
    val groupedExercises: Map<MuscleGroup, List<Exercise>> = emptyMap(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val isError: Boolean = false
)

@HiltViewModel
class ExerciseLibraryViewmodel @Inject constructor(
    private val repository: ExerciseRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")

    @OptIn(FlowPreview::class)
    private val _debouncedQuery = _searchQuery
        .debounce(300)
        .distinctUntilChanged()

    val uiState: StateFlow<ExerciseLibraryUiState> = combine(
        _searchQuery,
        _debouncedQuery,
        repository.allExercises
    ) { rawQuery, debouncedQuery, exercises ->

        val filteredList = if (debouncedQuery.isBlank()) {
            exercises
        } else {
            exercises.filter { it.name.contains(debouncedQuery, ignoreCase = true) }
        }

        val grouped = filteredList.groupBy { it.primaryMuscles.firstOrNull() ?: MuscleGroup.CORE }

        ExerciseLibraryUiState(
            groupedExercises = grouped,
            searchQuery = rawQuery,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ExerciseLibraryUiState(isLoading = true)
    )

    fun onSearchQueryChanged(newQuery: String) {
        _searchQuery.value = newQuery
    }
}