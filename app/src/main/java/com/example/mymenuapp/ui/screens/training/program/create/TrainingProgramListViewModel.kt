package com.example.mymenuapp.ui.screens.training.program.create

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.local.ProgramDao.ProgramSummary
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TrainingProgramListUiState(
    val programs: List<ProgramSummary> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,                     // 🆕 Added for error feedback
    val navigateToEdit: Long? = null,
    val showDeleteConfirmForId: Long? = null
)

sealed class TrainingProgramListEvent {
    data class OnActivateProgram(val programId: Long) : TrainingProgramListEvent()
    data class OnEditProgram(val programId: Long) : TrainingProgramListEvent()
    data class OnRequestDeleteProgram(val programId: Long) : TrainingProgramListEvent()
    data class OnConfirmDeleteProgram(val programId: Long) : TrainingProgramListEvent()
    object OnDismissDeleteDialog : TrainingProgramListEvent()
    object ResetEditNavigation : TrainingProgramListEvent()
    object ClearError : TrainingProgramListEvent()    // 🆕 Added
}

@HiltViewModel
class TrainingProgramListViewModel @Inject constructor(
    private val repository: TrainingProgramRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TrainingProgramListUiState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.getAllProgramsDaySummary()
                .catch { throwable ->
                    _uiState.update { it.copy(isLoading = false, error = throwable.message) }
                }
                .collect { data ->
                    _uiState.update { it.copy(programs = data, isLoading = false) }
                }
        }
    }

    fun onEvent(event: TrainingProgramListEvent) {
        when (event) {
            is TrainingProgramListEvent.OnActivateProgram -> {
                viewModelScope.launch { repository.activateProgram(event.programId) }
            }
            is TrainingProgramListEvent.OnEditProgram -> {
                _uiState.update { it.copy(navigateToEdit = event.programId) }
            }
            is TrainingProgramListEvent.OnRequestDeleteProgram -> {
                _uiState.update { it.copy(showDeleteConfirmForId = event.programId) }
            }
            is TrainingProgramListEvent.OnConfirmDeleteProgram -> {
                viewModelScope.launch {
                    repository.deleteProgram(event.programId)
                    _uiState.update { it.copy(showDeleteConfirmForId = null) }
                }
            }
            is TrainingProgramListEvent.OnDismissDeleteDialog -> {
                _uiState.update { it.copy(showDeleteConfirmForId = null) }
            }
            is TrainingProgramListEvent.ResetEditNavigation -> {
                _uiState.update { it.copy(navigateToEdit = null) }
            }
            is TrainingProgramListEvent.ClearError -> {
                _uiState.update { it.copy(error = null) }
            }
        }
    }
}