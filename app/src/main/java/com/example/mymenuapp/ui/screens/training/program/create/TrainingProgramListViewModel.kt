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
    val showDeleteConfirmForId: Long? = null,
    val showActivateConfirmForId: Long? = null,
    // P-13: samme mønster som de to ovenfor — dialogen ejes af state, ikke af
    // rækken. Selve tekstfeltets indhold hører derimod i dialog-composablen:
    // det er transient redigeringstilstand, ikke skærmtilstand.
    val showRenameForId: Long? = null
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
                _uiState.update { it.copy(showActivateConfirmForId = event.programId) }
            }
            is TrainingProgramListEvent.OnConfirmActivateProgram -> {
                val previousPrograms = _uiState.value.programs  // ← Snapshot til rollback
                _uiState.update { state ->
                    state.copy(
                        showActivateConfirmForId = null,
                        programs = state.programs.map { summary ->
                            val shouldBeActive = summary.program.id == event.programId
                            if (summary.program.isActive == shouldBeActive) {
                                summary
                            } else {
                                summary.copy(program = summary.program.copy(isActive = shouldBeActive))
                            }
                        }
                    )
                }
                viewModelScope.launch {
                    try {
                        repository.activateProgram(event.programId)
                    } catch (e: Exception) {
                        _uiState.update { it.copy(programs = previousPrograms) }
                        _effect.send(TrainingProgramListEffect.ShowError(
                            "Failed to activate program. Check storage."
                        ))
                    }
                }
            }
            is TrainingProgramListEvent.OnDismissActivateDialog -> {
                _uiState.update { it.copy(showActivateConfirmForId = null) }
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
                    val isTargetActive = _uiState.value.programs.any {
                        it.program.id == event.programId && it.program.isActive
                    }

                    if (isTargetActive) {
                        _effect.send(TrainingProgramListEffect.ShowError(
                            "Cannot delete the active program. Activate another program first."
                        ))
                    } else {
                        try {
                            repository.deleteProgram(event.programId)
                        } catch (e: Exception) {
                            _effect.send(TrainingProgramListEffect.ShowError(
                                "Failed to delete program. Check storage."
                            ))
                        }
                    }
                    _uiState.update { it.copy(showDeleteConfirmForId = null) }
                }
            }
            is TrainingProgramListEvent.OnDismissDeleteDialog -> {
                _uiState.update { it.copy(showDeleteConfirmForId = null) }
            }
            is TrainingProgramListEvent.OnRequestRenameProgram -> {
                _uiState.update { it.copy(showRenameForId = event.programId) }
            }
            is TrainingProgramListEvent.OnConfirmRenameProgram -> {
                val newName = event.newName.trim()
                val currentName = _uiState.value.programs
                    .find { it.program.id == event.programId }
                    ?.program?.name

                // Defensiv guard: dialogens confirm-knap er allerede disabled ved
                // tomt/kun-whitespace navn, men invarianten "et program kan ikke få
                // tomt navn" må ikke afhænge af UI'et. Uændret navn efter trim er
                // ikke en fejl — det er bare ingen ændring, og en skrivning til
                // disk for den ville kun bruge en transaktion på ingenting.
                if (newName.isBlank() || newName == currentName) {
                    _uiState.update { it.copy(showRenameForId = null) }
                    return
                }

                _uiState.update { it.copy(showRenameForId = null) }
                viewModelScope.launch {
                    try {
                        repository.renameProgram(event.programId, newName)
                    } catch (e: Exception) {
                        _effect.send(TrainingProgramListEffect.ShowError(
                            "Failed to rename program. Check storage."
                        ))
                    }
                }
            }
            is TrainingProgramListEvent.OnDismissRenameDialog -> {
                _uiState.update { it.copy(showRenameForId = null) }
            }
        }
    }
}

sealed class TrainingProgramListEvent {
    data class OnActivateProgram(val programId: Long) : TrainingProgramListEvent()
    data class OnConfirmActivateProgram(val programId: Long) : TrainingProgramListEvent()
    object OnDismissActivateDialog : TrainingProgramListEvent()
    data class OnEditProgram(val programId: Long) : TrainingProgramListEvent()
    data class OnRequestDeleteProgram(val programId: Long) : TrainingProgramListEvent()
    data class OnConfirmDeleteProgram(val programId: Long) : TrainingProgramListEvent()
    object OnDismissDeleteDialog : TrainingProgramListEvent()
    data class OnRequestRenameProgram(val programId: Long) : TrainingProgramListEvent()
    data class OnConfirmRenameProgram(val programId: Long, val newName: String) : TrainingProgramListEvent()
    object OnDismissRenameDialog : TrainingProgramListEvent()
}