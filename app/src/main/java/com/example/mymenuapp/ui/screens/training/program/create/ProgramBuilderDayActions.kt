package com.example.mymenuapp.ui.screens.training.program.create

import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.StarterSplitId
import com.example.mymenuapp.domain.StarterSplits
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

// ─── PROGRAM NAME & DAY MUTATIONS ────────────────────────────────────────────
internal class ProgramBuilderDayActions(
    private val json: Json,
    private val exerciseRepository: ExerciseRepository,
    private val scope: CoroutineScope,
    private val uiState: MutableStateFlow<ProgramBuilderUiState>,
    private val deleteConfirmDayId: MutableStateFlow<Long?>,
    private val snackbarEvent: MutableSharedFlow<BuilderSnackbar>,
    private val undo: ProgramBuilderUndo,
    private val markEdited: () -> Unit,
    private val triggerAutoSave: () -> Unit,
    private val commitActiveInput: () -> Unit,
) {
    private var starterApplyJob: Job? = null

    fun cancelStarterApply() {
        starterApplyJob?.cancel()
    }

    fun onProgramNameChange(newName: String) {
        val sanitized = newName.replace("\n", "").replace("\r", "")
        undo.pushUndoForNameEditIfNeeded()
        markEdited()
        uiState.update {
            it.copy(
                programName = sanitized,
                isDirty = true,
                canSave = evaluateCanSave(sanitized, it.days)
            )
        }
        triggerAutoSave()
    }

    fun addDay() {
        commitActiveInput()
        if (uiState.value.days.size >= MAX_DAYS_PER_ROTATION) {
            scope.launch {
                snackbarEvent.emit(
                    BuilderSnackbar("A program holds at most $MAX_DAYS_PER_ROTATION days")
                )
            }
            return
        }
        undo.pushUndo()
        markEdited()
        uiState.update { state ->
            val newDay = WorkoutDayDraft(name = "Day ${state.days.size + 1}")
            val updatedDays = (state.days + newDay).toImmutableList()
            state.copy(
                days = updatedDays,
                expandedDayId = newDay.id,
                expandedSlotUiKey = null,
                isDirty = true,
                canSave = evaluateCanSave(state.programName, updatedDays)
            )
        }
        triggerAutoSave()
    }

    fun applyStarterSplit(splitId: StarterSplitId) {
        commitActiveInput()
        if (uiState.value.days.isNotEmpty() || starterApplyJob?.isActive == true) return
        starterApplyJob = scope.launch {
            try {
                val spec = StarterSplits.byId(splitId)
                val exercises = exerciseRepository.allExercises.first()
                val currentState = uiState.value
                if (currentState.days.isNotEmpty()) return@launch
                val resolvedDays = StarterSplits.resolveSplitDays(
                    spec = spec,
                    exercises = exercises,
                    nameOf = { it.name },
                    incrementOf = { it.preferredIncrementKg },
                    isUnbranded = { it.brand == null },
                    idOf = { it.id },
                    blockType = currentState.blockType,
                    weekInBlock = currentState.weekInBlock
                )
                val newDays = resolvedDays.map { day ->
                    val slots = day.slots.map { slot ->
                        val ex = slot.exercise
                        ExerciseSlotDraft(
                            exerciseId = ex.id,
                            exerciseName = ex.name,
                            brand = ex.brand,
                            equipment = ex.equipment?.name,
                            sets = slot.resolvedTargetSets.toString(),
                            reps = slot.targetReps.toString(),
                            rpe = "%.1f".format(Locale.US, slot.strategy.targetRpe),
                            progressionStrategyJson = json.encodeToString(
                                ProgressionStrategy.serializer(),
                                slot.strategy
                            ),
                            progressionPreset = ProgressionPreset.BLOCK_DEFAULT,
                            preferredIncrementKg = ex.preferredIncrementKg,
                            primaryMuscles = ex.primaryMuscles
                        )
                    }.toImmutableList()
                    WorkoutDayDraft(
                        name = day.name,
                        isRestDay = false,
                        exercises = slots
                    )
                }.toImmutableList()
                undo.pushUndo()
                markEdited()
                uiState.update { state ->
                    val nextName = state.programName.ifBlank { spec.programName }
                    state.copy(
                        programName = nextName,
                        days = newDays,
                        expandedDayId = newDays.firstOrNull()?.id,
                        expandedSlotUiKey = null,
                        isDirty = true,
                        canSave = evaluateCanSave(nextName, newDays)
                    )
                }
                triggerAutoSave()
                snackbarEvent.emit(BuilderSnackbar("${spec.title} applied", withUndo = true))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                snackbarEvent.emit(
                    BuilderSnackbar("Could not apply starter split. Check storage.")
                )
            }
        }
    }

    fun duplicateDay(dayId: Long) {
        commitActiveInput()
        val sourceIndex = uiState.value.days.indexOfFirst { it.id == dayId }
        if (sourceIndex < 0) return
        if (uiState.value.days.size >= MAX_DAYS_PER_ROTATION) {
            scope.launch {
                snackbarEvent.emit(
                    BuilderSnackbar("A program holds at most $MAX_DAYS_PER_ROTATION days")
                )
            }
            return
        }
        undo.pushUndo()
        markEdited()
        uiState.update { state ->
            val sourceDay = state.days.getOrNull(sourceIndex) ?: return@update state
            val newDayId = generateTempId()
            val copiedExercises = sourceDay.exercises.map { slot ->
                val newSlotId = generateTempId()
                slot.copy(
                    id = newSlotId,
                    uiKey = newSlotId,
                    previousTargetWeight = null,
                    loadedTargetWeight = slot.weight.toDoubleOrNull(),
                    loadedReps = slot.reps
                )
            }.toImmutableList()
            val copiedDay = WorkoutDayDraft(
                id = newDayId,
                uiKey = newDayId,
                name = "${sourceDay.name} (Copy)",
                isRestDay = sourceDay.isRestDay,
                exercises = copiedExercises
            )
            val updatedDays = state.days.toMutableList().apply {
                add(sourceIndex + 1, copiedDay)
            }.toImmutableList()
            state.copy(
                days = updatedDays,
                expandedDayId = copiedDay.id,
                expandedSlotUiKey = null,
                isDirty = true,
                canSave = evaluateCanSave(state.programName, updatedDays)
            )
        }
        triggerAutoSave()
    }

    fun removeDay(dayId: Long) {
        commitActiveInput()
        val day = uiState.value.days.firstOrNull { it.id == dayId } ?: return
        undo.pushUndo()
        markEdited()
        uiState.update { state ->
            val updatedDays = state.days.filter { it.id != dayId }.toImmutableList()
            state.copy(
                days = updatedDays,
                expandedDayId = if (state.expandedDayId == dayId) null else state.expandedDayId,
                expandedSlotUiKey = if (state.expandedDayId == dayId) null else state.expandedSlotUiKey,
                isDirty = true,
                canSave = evaluateCanSave(state.programName, updatedDays)
            )
        }
        scope.launch {
            snackbarEvent.emit(BuilderSnackbar("${day.name} removed", withUndo = true))
        }
        triggerAutoSave()
    }

    fun updateDayName(dayId: Long, newName: String) {
        val day = uiState.value.days.firstOrNull { it.id == dayId } ?: return
        if (day.name == newName) return
        undo.pushUndo()
        markEdited()
        uiState.update { state ->
            state.copy(
                days = state.days.map { if (it.id == dayId) it.copy(name = newName) else it }
                    .toImmutableList(),
                isDirty = true
            )
        }
        triggerAutoSave()
    }

    fun toggleRestDay(dayId: Long) {
        val day = uiState.value.days.find { it.id == dayId } ?: return
        if (day.exercises.isNotEmpty()) return
        undo.pushUndo()
        markEdited()
        uiState.update { state ->
            state.copy(
                days = state.days.map {
                    if (it.id == dayId) it.copy(isRestDay = !it.isRestDay) else it
                }.toImmutableList(),
                isDirty = true
            )
        }
        triggerAutoSave()
    }

    fun toggleDayExpanded(dayId: Long) {
        commitActiveInput()
        uiState.update {
            it.copy(
                expandedDayId = if (it.expandedDayId == dayId) null else dayId,
                expandedSlotUiKey = null
            )
        }
    }

    fun reorderDayByKey(fromDayId: Long, toDayId: Long) {
        if (fromDayId == toDayId) return
        val dayIds = uiState.value.days.map { it.id }
        if (fromDayId !in dayIds || toDayId !in dayIds) return
        undo.pushUndo()
        markEdited()
        uiState.update { state ->
            val mutableDays = state.days.toMutableList()
            val fromIndex = mutableDays.indexOfFirst { it.id == fromDayId }
            val toIndex = mutableDays.indexOfFirst { it.id == toDayId }
            val item = mutableDays.removeAt(fromIndex)
            mutableDays.add(toIndex, item)
            state.copy(days = mutableDays.toImmutableList(), isDirty = true)
        }
        triggerAutoSave()
    }

    fun requestDeleteDay(dayId: Long) {
        deleteConfirmDayId.value = dayId
    }

    fun confirmDeleteDay() {
        val id = deleteConfirmDayId.value ?: return
        deleteConfirmDayId.value = null
        removeDay(id)
    }

    fun cancelDeleteDay() {
        deleteConfirmDayId.value = null
    }
}
