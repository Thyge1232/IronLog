package com.example.mymenuapp.ui.screens.training.program.create

import androidx.lifecycle.SavedStateHandle
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.ProgressionStrategyParser
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

// ─── SLOT MUTATIONS & STRATEGY SYNC ──────────────────────────────────────────
internal class ProgramBuilderSlotActions(
    private val json: Json,
    private val exerciseRepository: ExerciseRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    private val savedStateHandle: SavedStateHandle,
    private val scope: CoroutineScope,
    private val uiState: MutableStateFlow<ProgramBuilderUiState>,
    private val snackbarEvent: MutableSharedFlow<BuilderSnackbar>,
    private val undo: ProgramBuilderUndo,
    private val markEdited: () -> Unit,
    private val triggerAutoSave: () -> Unit,
    private val commitActiveInput: () -> Unit,
) {
    fun updateExerciseSlot(
        dayId: Long,
        slotId: Long,
        autoSave: Boolean = true,
        update: (ExerciseSlotDraft) -> ExerciseSlotDraft
    ) {
        markEdited()
        uiState.update { state ->
            state.copy(
                isDirty = true,
                days = state.days.map { day ->
                    if (day.id != dayId) day
                    else day.copy(exercises = day.exercises.map { slot ->
                        if (slot.id == slotId) update(slot).withSyncedStrategyJson(state) else slot
                    }.toImmutableList())
                }.toImmutableList()
            )
        }
        if (autoSave) triggerAutoSave()
    }

    /** Keeps progressionStrategyJson in sync with slot edits across all presets before save. */
    private fun ExerciseSlotDraft.withSyncedStrategyJson(
        state: ProgramBuilderUiState
    ): ExerciseSlotDraft = when (progressionPreset) {
        ProgressionPreset.CUSTOM -> {
            val parsed = progressionStrategyJson?.let {
                ProgressionStrategyParser.parseOrNull(it, json) as? ProgressionStrategy.RpeAuto
            }
            if (parsed != null) {
                copy(
                    progressionStrategyJson = json.encodeToString(
                        ProgressionStrategy.serializer(),
                        parsed.copy(
                            targetReps = reps.toIntOrNull() ?: parsed.targetReps,
                            targetRpe = rpe.toFloatOrNull() ?: parsed.targetRpe,
                            smallestIncrementKg = preferredIncrementKg
                        )
                    )
                )
            } else {
                copy(progressionStrategyJson = syncCustomStrategyJson(json, this) ?: progressionStrategyJson)
            }
        }
        ProgressionPreset.STRAIGHT_SETS ->
            copy(progressionStrategyJson = createStraightSetsJson(json, this))
        ProgressionPreset.DOUBLE_PROGRESSION -> {
            val current =
                parseStrategy(json, progressionStrategyJson) as? ProgressionStrategy.DoubleProgression
            val minReps = reps.toIntOrNull() ?: current?.minReps ?: 8
            val maxReps = maxOf(current?.maxReps ?: (minReps + 4), minReps)
            val targetRpe = rpe.toFloatOrNull() ?: current?.targetRpe ?: 8.0f
            copy(
                progressionStrategyJson = createDoubleProgressionJson(
                    json, minReps, maxReps, targetRpe, preferredIncrementKg
                )
            )
        }
        ProgressionPreset.HIT_STANDARD ->
            copy(progressionStrategyJson = createHitStandardJson(json, this))
        ProgressionPreset.BLOCK_DEFAULT -> {
            val strategy = progressionStrategyJson?.let {
                ProgressionStrategyParser.parseOrNull(it, json) as? ProgressionStrategy.RpeAuto
            }
            val nextReps = reps.toIntOrNull()
            if (strategy != null &&
                ((nextReps != null && nextReps != strategy.targetReps) ||
                    kotlin.math.abs(preferredIncrementKg - strategy.smallestIncrementKg) > 1e-6f)
            ) {
                copy(
                    progressionStrategyJson = json.encodeToString(
                        ProgressionStrategy.serializer(),
                        strategy.copy(
                            targetReps = nextReps ?: strategy.targetReps,
                            smallestIncrementKg = preferredIncrementKg
                        )
                    )
                )
            } else if (strategy == null) {
                copy(
                    progressionStrategyJson = createBlockDefaultJsonForWeek(
                        json, reps.ifBlank { "8" }, state.blockType, state.weekInBlock, preferredIncrementKg
                    )
                )
            } else this
        }
        ProgressionPreset.NONE -> this
    }

    fun setWeightIncrement(dayId: Long, slotId: Long, incrementKg: Float) {
        if (!incrementKg.isFinite() || incrementKg <= 0f) return
        val slot = uiState.value.days.firstOrNull { it.id == dayId }
            ?.exercises?.firstOrNull { it.id == slotId } ?: return
        if (kotlin.math.abs(slot.preferredIncrementKg - incrementKg) < 1e-6f) return
        undo.pushUndo()
        updateExerciseSlot(dayId, slotId) { current ->
            current.copy(preferredIncrementKg = incrementKg)
        }
        undo.finalizeUndo()
    }

    fun setExerciseRestSeconds(exerciseId: Long, seconds: Int) {
        scope.launch {
            try {
                userPrefsRepository.setExerciseRestSeconds(exerciseId, seconds)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                snackbarEvent.emit(BuilderSnackbar("Could not save rest timer."))
            }
        }
    }

    fun onExerciseReplaced(dayId: Long, slotId: Long, newExerciseId: Long) {
        scope.launch {
            val ex = exerciseRepository.getExercisesByIds(setOf(newExerciseId)).firstOrNull()
            val resolvedDayId = savedStateHandle.get<Long>(KEY_PENDING_REPLACE_DAY_ID) ?: dayId
            val resolvedSlotId = savedStateHandle.get<Long>(KEY_PENDING_REPLACE_SLOT_ID) ?: slotId
            savedStateHandle[KEY_PENDING_REPLACE_DAY_ID] = null
            savedStateHandle[KEY_PENDING_REPLACE_SLOT_ID] = null
            if (ex == null) return@launch
            val exists = uiState.value.days.any { d ->
                d.id == resolvedDayId && d.exercises.any { it.id == resolvedSlotId }
            }
            if (!exists) return@launch
            undo.pushUndo()
            updateExerciseSlot(resolvedDayId, resolvedSlotId) { slot ->
                slot.copy(
                    exerciseId = ex.id,
                    exerciseName = ex.name,
                    brand = ex.brand,
                    equipment = ex.equipment?.name,
                    preferredIncrementKg = ex.preferredIncrementKg,
                    primaryMuscles = ex.primaryMuscles,
                    previousTargetWeight = null
                )
            }
            undo.finalizeUndo()
            snackbarEvent.emit(BuilderSnackbar("Replaced with ${ex.name}", withUndo = true))
        }
    }

    fun onExercisesBatchSelected(dayId: Long, exerciseIds: List<Long>) {
        if (exerciseIds.isEmpty()) return
        scope.launch {
            val exercises = exerciseRepository.getExercisesByIds(exerciseIds.toSet())
            val exerciseMap = exercises.associateBy { it.id }
            val resolvedDayId = savedStateHandle.get<Long>(KEY_PENDING_ADD_EXERCISE_DAY_ID) ?: dayId
            val state = uiState.value
            if (state.days.none { it.id == resolvedDayId }) {
                savedStateHandle[KEY_PENDING_ADD_EXERCISE_DAY_ID] = null
                return@launch
            }

            val newSlots = exerciseIds.mapNotNull { id ->
                val ex = exerciseMap[id] ?: return@mapNotNull null
                ExerciseSlotDraft(
                    exerciseId = id,
                    exerciseName = ex.name,
                    brand = ex.brand,
                    equipment = ex.equipment?.name,
                    rpe = "%.1f".format(Locale.US, state.blockType.weekConfig(state.weekInBlock).baseRpe),
                    progressionStrategyJson = createBlockDefaultJsonForWeek(
                        json, "8", state.blockType, state.weekInBlock, ex.preferredIncrementKg
                    ),
                    progressionPreset = ProgressionPreset.BLOCK_DEFAULT,
                    preferredIncrementKg = ex.preferredIncrementKg,
                    primaryMuscles = ex.primaryMuscles
                ).withSetsFromStrategy(json, previousJson = null)
            }
            if (newSlots.isEmpty()) {
                savedStateHandle[KEY_PENDING_ADD_EXERCISE_DAY_ID] = null
                return@launch
            }
            undo.pushUndo()
            markEdited()
            uiState.update { current ->
                val targetDayId =
                    savedStateHandle.get<Long>(KEY_PENDING_ADD_EXERCISE_DAY_ID) ?: dayId
                current.copy(
                    days = current.days.map { day ->
                        if (day.id == targetDayId) day.copy(
                            exercises = (day.exercises + newSlots).toImmutableList(),
                            isRestDay = false
                        ) else day
                    }.toImmutableList(),
                    isDirty = true,
                    expandedDayId = targetDayId
                )
            }
            savedStateHandle[KEY_PENDING_ADD_EXERCISE_DAY_ID] = null
            triggerAutoSave()
        }
    }

    fun applyNotes(dayId: Long, slotId: Long, notes: String?) {
        val slot = uiState.value.days.firstOrNull { it.id == dayId }
            ?.exercises?.firstOrNull { it.id == slotId } ?: return
        if (slot.notes == notes?.takeIf { it.isNotBlank() }) return
        undo.pushUndo()
        updateExerciseSlot(dayId, slotId) { current ->
            current.copy(notes = notes?.takeIf { it.isNotBlank() })
        }
    }

    fun reorderExerciseByKey(fromSlotId: Long, toSlotId: Long) {
        if (fromSlotId == toSlotId) return
        val day = uiState.value.days.firstOrNull { candidate ->
            candidate.exercises.any { it.id == fromSlotId || it.uiKey == fromSlotId } &&
                candidate.exercises.any { it.id == toSlotId || it.uiKey == toSlotId }
        } ?: return
        undo.pushUndo()
        markEdited()
        uiState.update { state ->
            val updatedDays = state.days.map { candidate ->
                if (candidate.id != day.id) candidate
                else {
                    val mutableExercises = candidate.exercises.toMutableList()
                    val fromIndex = mutableExercises.indexOfFirst { it.id == fromSlotId || it.uiKey == fromSlotId }
                    val toIndex = mutableExercises.indexOfFirst { it.id == toSlotId || it.uiKey == toSlotId }
                    val item = mutableExercises.removeAt(fromIndex)
                    mutableExercises.add(toIndex, item)
                    candidate.copy(exercises = mutableExercises.toImmutableList())
                }
            }.toImmutableList()
            state.copy(days = updatedDays, isDirty = true)
        }
        triggerAutoSave()
    }

    fun toggleSlotExpanded(slotUiKey: Long) {
        val wasExpanded = uiState.value.expandedSlotUiKey == slotUiKey
        commitActiveInput()
        val nextKey = if (wasExpanded) null else slotUiKey
        savedStateHandle[KEY_EXPANDED_SLOT_UI_KEY] = nextKey
        uiState.update { it.copy(expandedSlotUiKey = nextKey) }
    }

    fun onSlotDragStarted() {
        commitActiveInput()
        savedStateHandle[KEY_EXPANDED_SLOT_UI_KEY] = null
        uiState.update { it.copy(expandedSlotUiKey = null) }
    }

    fun removeExerciseFromDay(dayId: Long, slotId: Long) {
        commitActiveInput()
        val slot = uiState.value.days.find { it.id == dayId }
            ?.exercises?.find { it.id == slotId } ?: return
        undo.pushUndo()
        markEdited()
        uiState.update { state ->
            val clearExpanded = state.expandedSlotUiKey == slot.uiKey
            if (clearExpanded) savedStateHandle[KEY_EXPANDED_SLOT_UI_KEY] = null
            state.copy(
                days = state.days.map { day ->
                    if (day.id == dayId) day.copy(
                        exercises = day.exercises.filter { it.id != slotId }.toImmutableList()
                    ) else day
                }.toImmutableList(),
                expandedSlotUiKey = if (clearExpanded) null else state.expandedSlotUiKey,
                isDirty = true
            )
        }
        scope.launch { snackbarEvent.emit(BuilderSnackbar("${slot.exerciseName} removed", withUndo = true)) }
        triggerAutoSave()
    }
}
