package com.example.mymenuapp.ui.screens.training.program.create

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.local.ProgramDao.ProgramSummary
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.ProgressionStrategyParser
import com.example.mymenuapp.domain.StarterProgressionStyle
import com.example.mymenuapp.domain.StarterSplitId
import com.example.mymenuapp.domain.StarterSplits
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.today
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Named
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.retry
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.time.LocalDate
import javax.inject.Inject

data class TrainingProgramListUiState(
    val programs: List<ProgramSummary> = emptyList(),
    // Sand til første emission: listen viser skeleton i stedet for "No programs created" (R4:LOGIC-011a).
    val isLoading: Boolean = true,
    // Fejlen vises som egen tilstand med Retry; den må ikke ligne en tom liste (R9:LOGIC-018).
    val loadError: Boolean = false,
    val showDeleteConfirmForId: Long? = null,
    val showActivateConfirmForId: Long? = null,
    // P-13: samme mønster som de to ovenfor — dialogen ejes af state, ikke af
    // rækken. Selve tekstfeltets indhold hører derimod i dialog-composablen:
    // det er transient redigeringstilstand, ikke skærmtilstand.
    val showRenameForId: Long? = null,
    val isCreatingStarter: Boolean = false
)

sealed class TrainingProgramListEffect {
    data class ShowError(val message: String) : TrainingProgramListEffect()
    data class ShowMessage(val message: String) : TrainingProgramListEffect()
    data class NavigateToEdit(val programId: Long) : TrainingProgramListEffect()
    object NavigateToToday : TrainingProgramListEffect()
}

@HiltViewModel
class TrainingProgramListViewModel @Inject constructor(
    private val repository: TrainingProgramRepository,
    private val programRepository: ProgramRepository,
    private val timeSource: TimeSource,
    @Named("ironlog_json") private val json: Json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
) : ViewModel() {

    /** The screen's date comes from the injected clock, not `LocalDate.now()` (K4-02). */
    val today: LocalDate get() = timeSource.today()

    private val _uiState = MutableStateFlow(TrainingProgramListUiState())
    val uiState = _uiState.asStateFlow()

    private val _effect = Channel<TrainingProgramListEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    private var loadJob: Job? = null

    init {
        loadPrograms()
    }

    /** Loads on start and on Retry; a failure becomes [TrainingProgramListUiState.loadError], never a raw message. */
    private fun loadPrograms() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadError = false) }
            repository.getAllProgramsDaySummary()
                .retry(1) { _ ->
                    delay(500)
                    true
                }
                .catch { _ ->
                    _uiState.update { it.copy(isLoading = false, loadError = true) }
                }
                .collect { data ->
                    _uiState.update { it.copy(programs = data, isLoading = false, loadError = false) }
                }
        }
    }

    private fun activate(programId: Long) {
        val previousActiveId = _uiState.value.programs.firstOrNull { it.program.isActive }?.program?.id
        _uiState.update { state ->
            state.copy(
                showActivateConfirmForId = null,
                programs = state.programs.map { summary ->
                    val shouldBeActive = summary.program.id == programId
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
                repository.activateProgram(programId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(
                        programs = state.programs.map { summary ->
                            val shouldBeActive = summary.program.id == previousActiveId
                            if (summary.program.isActive == shouldBeActive) {
                                summary
                            } else {
                                summary.copy(program = summary.program.copy(isActive = shouldBeActive))
                            }
                        }
                    )
                }
                _effect.send(TrainingProgramListEffect.ShowError(
                    "Failed to activate program. Check storage."
                ))
            }
        }
    }

    fun onEvent(event: TrainingProgramListEvent) {
        when (event) {
            is TrainingProgramListEvent.OnRetryLoad -> loadPrograms()
            is TrainingProgramListEvent.OnActivateProgram -> {
                // Intet at skifte væk fra: ingen bekræftelse (R6:LOGIC-003b).
                if (_uiState.value.programs.none { it.program.isActive }) {
                    activate(event.programId)
                } else {
                    _uiState.update { it.copy(showActivateConfirmForId = event.programId) }
                }
            }
            is TrainingProgramListEvent.OnConfirmActivateProgram -> activate(event.programId)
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
                _uiState.update { it.copy(showDeleteConfirmForId = null) }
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
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            _effect.send(TrainingProgramListEffect.ShowError(
                                "Failed to delete program. Check storage."
                            ))
                        }
                    }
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

                // Tomt/trimmet navn må ikke nå disken; uændret navn er ingen ændring og kræver ingen skrivning.
                if (newName.isBlank() || newName == currentName) {
                    _uiState.update { it.copy(showRenameForId = null) }
                    return
                }

                _uiState.update { it.copy(showRenameForId = null) }
                viewModelScope.launch {
                    try {
                        repository.renameProgram(event.programId, newName)
                    } catch (e: CancellationException) {
                        throw e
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
            is TrainingProgramListEvent.OnDuplicateProgram -> {
                viewModelScope.launch {
                    try {
                        val newId = programRepository.duplicateProgram(event.programId)
                        if (newId != null) {
                            _effect.send(TrainingProgramListEffect.ShowMessage("Program duplicated"))
                        } else {
                            _effect.send(TrainingProgramListEffect.ShowError(
                                "Failed to duplicate program. Check storage."
                            ))
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _effect.send(TrainingProgramListEffect.ShowError(
                            "Failed to duplicate program. Check storage."
                        ))
                    }
                }
            }
            is TrainingProgramListEvent.OnCreateFromStarterSplit -> {
                if (_uiState.value.isCreatingStarter) return
                _uiState.update { it.copy(isCreatingStarter = true) }
                viewModelScope.launch {
                    try {
                        val activate = event.activateAndGoToToday ||
                            _uiState.value.programs.none { it.program.isActive }
                        val newId = programRepository.createProgramFromStarterSplit(
                            splitId = event.splitId,
                            activate = activate
                        )
                        if (event.progressionStyle == StarterProgressionStyle.DOUBLE_PROGRESSION) {
                            applyDoubleProgressionToStarter(newId, event.splitId)
                        }
                        _effect.send(
                            if (event.activateAndGoToToday) TrainingProgramListEffect.NavigateToToday
                            else TrainingProgramListEffect.NavigateToEdit(newId)
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _effect.send(
                            TrainingProgramListEffect.ShowError(
                                "Failed to create starter program. Check storage."
                            )
                        )
                    } finally {
                        _uiState.update { it.copy(isCreatingStarter = false) }
                    }
                }
            }
        }
    }

    private suspend fun applyDoubleProgressionToStarter(
        programId: Long,
        splitId: StarterSplitId
    ) {
        val program = programRepository.getProgramById(programId) ?: return
        val daysWithSlots = repository.getDaysWithSlotsForProgram(programId).first()
        if (daysWithSlots.isEmpty()) return
        val spec = StarterSplits.byId(splitId)
        val updatedDays = daysWithSlots.mapIndexed { dayIndex, dayWithSlots ->
            val specDay = spec.days.getOrNull(dayIndex)
            val updatedSlots = dayWithSlots.slots.mapIndexed { slotIndex, slot ->
                val specSlot = specDay?.slots?.getOrNull(slotIndex)
                val targetSets = specSlot?.targetSets ?: 3
                val increment = ProgressionStrategyParser.smallestIncrementKg(
                    ProgressionStrategyParser.parseOrNull(slot.progressionStrategyJson, json)
                ) ?: 2.5f
                val strategy = StarterSplits.doubleProgressionStrategy(
                    targetReps = slot.targetReps,
                    incrementKg = increment
                )
                slot.copy(
                    targetSets = targetSets,
                    targetRpe = strategy.targetRpe,
                    progressionPreset = ProgressionPreset.DOUBLE_PROGRESSION.name,
                    progressionStrategyJson = json.encodeToString(
                        ProgressionStrategy.serializer(),
                        strategy
                    )
                )
            }
            dayWithSlots.day to updatedSlots
        }
        programRepository.saveFullProgram(program, updatedDays)
    }
}

sealed class TrainingProgramListEvent {
    object OnRetryLoad : TrainingProgramListEvent()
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
    data class OnDuplicateProgram(val programId: Long) : TrainingProgramListEvent()
    data class OnCreateFromStarterSplit(
        val splitId: StarterSplitId,
        val progressionStyle: StarterProgressionStyle = StarterProgressionStyle.BLOCK_SYNC,
        val activateAndGoToToday: Boolean = false
    ) : TrainingProgramListEvent()
}