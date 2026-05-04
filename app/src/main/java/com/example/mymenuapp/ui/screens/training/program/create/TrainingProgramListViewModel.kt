package com.example.mymenuapp.ui.screens.training.program.create

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.local.ProgramDao.ProgramSummary
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.retry
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TrainingProgramListUiState(
    val programs: List<ProgramSummary> = emptyList(),
    val isLoading: Boolean = false,
    val showDeleteConfirmForId: Long? = null
)

sealed class TrainingProgramListEffect {
    data class ShowError(val message: String) : TrainingProgramListEffect()
    data class NavigateToEdit(val programId: Long) : TrainingProgramListEffect()
}

@HiltViewModel
class TrainingProgramListViewModel @Inject constructor(
    private val repository: TrainingProgramRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TrainingProgramListUiState())
    val uiState = _uiState.asStateFlow()

    private val _effect = Channel<TrainingProgramListEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    init {
        viewModelScope.launch {
            repository.getAllProgramsDaySummary()
                .retry(1) { throwable ->
                    delay(500)
                    true
                }
                .catch { throwable ->
                    _uiState.update { it.copy(isLoading = false) }
                    _effect.send(TrainingProgramListEffect.ShowError(throwable.message ?: "Unknown error"))
                }
                .collect { data ->
                    _uiState.update { it.copy(programs = data, isLoading = false) }
                }        }
    }

    fun onEvent(event: TrainingProgramListEvent) {
        when (event) {
            is TrainingProgramListEvent.OnActivateProgram -> {
                viewModelScope.launch { repository.activateProgram(event.programId) }
            }
            is TrainingProgramListEvent.OnEditProgram -> {
                viewModelScope.launch {
                    _effect.send(TrainingProgramListEffect.NavigateToEdit(event.programId))
                }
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
        }
    }
}

// Events forbliver de samme, men ResetEditNavigation og ClearError udgår
sealed class TrainingProgramListEvent {
    data class OnActivateProgram(val programId: Long) : TrainingProgramListEvent()
    data class OnEditProgram(val programId: Long) : TrainingProgramListEvent()
    data class OnRequestDeleteProgram(val programId: Long) : TrainingProgramListEvent()
    data class OnConfirmDeleteProgram(val programId: Long) : TrainingProgramListEvent()
    object OnDismissDeleteDialog : TrainingProgramListEvent()
}