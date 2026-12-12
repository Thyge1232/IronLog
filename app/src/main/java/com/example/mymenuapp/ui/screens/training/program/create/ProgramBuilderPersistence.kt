package com.example.mymenuapp.ui.screens.training.program.create

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionStrategyParser
import com.example.mymenuapp.domain.TimeSource
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

internal const val KEY_PENDING_ADD_EXERCISE_DAY_ID = "pending_add_exercise_day_id"
internal const val KEY_PENDING_REPLACE_DAY_ID = "pending_replace_day_id"
internal const val KEY_PENDING_REPLACE_SLOT_ID = "pending_replace_slot_id"
internal const val KEY_EXPANDED_SLOT_UI_KEY = "expanded_slot_ui_key"

// ─── LOAD / AUTOSAVE / FLUSH / ACTIVATE ──────────────────────────────────────
internal class ProgramBuilderPersistence(
    private val json: Json,
    private val repository: ProgramRepository,
    private val exerciseRepository: ExerciseRepository,
    private val trainingProgramRepository: TrainingProgramRepository,
    private val ioDispatcher: CoroutineDispatcher,
    private val timeSource: TimeSource,
    private val savedStateHandle: SavedStateHandle,
    private val scope: CoroutineScope,
    private val uiState: MutableStateFlow<ProgramBuilderUiState>,
    private val deleteConfirmDayId: MutableStateFlow<Long?>,
    private val pendingRpeCustom: MutableStateFlow<PendingRpeCustom?>,
    private val saveSuccess: MutableSharedFlow<Long>,
    private val snackbarEvent: MutableSharedFlow<BuilderSnackbar>,
    private val saver: ProgramBuilderSaver,
    private val undo: ProgramBuilderUndo,
    private val commitActiveInput: () -> Unit,
    private val onClearSession: () -> Unit,
) {
    private var editVersion = 0L
    private var savedVersion = 0L
    private var inFlightFlushVersion: Long? = null

    private var autoSaveJob: Job? = null
    private var loadJob: Job? = null
    private var activeFlushJob: Job? = null

    private val saveMutex = Mutex()
    /** Set once a save finds the program row gone; autosave must not recreate it (#78). */
    private var programDeletedDuringEdit = false
    private var entryInitialised = false

    fun markEdited() {
        editVersion++
    }

    /** Adding the first exercise makes an unnamed program worth keeping. */
    fun refreshCanSave() {
        uiState.update { it.copy(canSave = evaluateCanSave(it.programName, it.days)) }
    }

    fun triggerAutoSave() {
        refreshCanSave()
        if (!uiState.value.canSave || programDeletedDuringEdit) return

        autoSaveJob?.cancel()
        autoSaveJob = scope.launch {
            uiState.update { it.copy(lastSavedText = SavingLabel) }
            delay(AUTOSAVE_DEBOUNCE_MS)

            try {
                val versionAtStart = editVersion
                if (performSave() == null) {
                    uiState.update { it.copy(lastSavedText = "Not saved") }
                    reportProgramDeleted()
                    return@launch
                }
                ensureActive()
                savedVersion = versionAtStart
                val time = SimpleDateFormat("HH:mm", Locale.US).format(Date(timeSource.wallClockMs()))
                uiState.update {
                    it.copy(
                        isDirty = (editVersion != versionAtStart),
                        lastSavedText = "Saved $time"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("IronLog", "Autosave failed", e)
                uiState.update { it.copy(lastSavedText = "Not saved") }
                snackbarEvent.emit(
                    BuilderSnackbar("Autosave failed. Check storage and retry.", retry = RetryAction.SAVE)
                )
            }
        }
    }

    private fun resetTransientState() {
        loadJob?.cancel()
        autoSaveJob?.cancel()
        undo.clear()
        onClearSession()
        editVersion = 0L
        savedVersion = 0L
        inFlightFlushVersion = null
        deleteConfirmDayId.value = null
        pendingRpeCustom.value = null
        savedStateHandle[KEY_PENDING_ADD_EXERCISE_DAY_ID] = null
        savedStateHandle[KEY_PENDING_REPLACE_DAY_ID] = null
        savedStateHandle[KEY_PENDING_REPLACE_SLOT_ID] = null
        savedStateHandle[KEY_EXPANDED_SLOT_UI_KEY] = null
    }

    /** Only the first entry into a new program resets; coming back from the library keeps the draft. */
    fun resetForNewProgram() {
        if (entryInitialised) return
        val autosavedId = savedStateHandle.get<Long>("autosaved_program_id")
        if (autosavedId != null && autosavedId > 0L) {
            loadProgram(autosavedId)
            return
        }
        entryInitialised = true
        programDeletedDuringEdit = false
        resetTransientState()
        val initialDay = WorkoutDayDraft(name = "Day 1")
        uiState.update { current ->
            ProgramBuilderUiState(
                isNewProgram = true,
                days = persistentListOf(initialDay),
                expandedDayId = initialDay.id,
                muscleGroupTargetBaselines = current.muscleGroupTargetBaselines,
                muscleGroupTargets = current.muscleGroupTargets,
                hiddenMuscleGroups = current.hiddenMuscleGroups
            )
        }
    }

    fun loadProgram(programId: Long) {
        if (uiState.value.originalProgramId == programId ||
            uiState.value.draftProgramId == programId
        ) return
        entryInitialised = true
        programDeletedDuringEdit = false
        resetTransientState()

        loadJob = scope.launch {
            uiState.update { it.copy(isLoading = true, activeInput = null) }
            try {
                val program = repository.getProgramById(programId)
                if (program == null) {
                    uiState.update { it.copy(isLoading = false) }
                    return@launch
                }
                val blockType = BlockType.fromString(program.blockType ?: "")
                val weekInBlock = program.weekInBlock

                val daysWithSlots =
                    trainingProgramRepository.getDaysWithSlotsForProgram(programId).first()
                val allExerciseIds =
                    daysWithSlots.flatMap { it.slots.map { s -> s.exerciseId } }.toSet()
                val exerciseMap =
                    exerciseRepository.getExercisesByIds(allExerciseIds).associateBy { it.id }

                val rawDrafts = buildDayDrafts(daysWithSlots, exerciseMap, blockType, weekInBlock)
                val dayDrafts = rawDrafts.map { day ->
                    day.copy(
                        exercises = day.exercises.map { slot ->
                            val strategyIncrement = slot.progressionStrategyJson?.let { raw ->
                                ProgressionStrategyParser.smallestIncrementKg(parseStrategy(json, raw))
                            }?.takeIf { it > 0f }
                            if (strategyIncrement != null &&
                                kotlin.math.abs(strategyIncrement - slot.preferredIncrementKg) > 1e-6f
                            ) {
                                slot.copy(preferredIncrementKg = strategyIncrement)
                            } else {
                                slot
                            }
                        }.toImmutableList()
                    )
                }.toImmutableList()

                uiState.update { state ->
                    state.copy(
                        programName = program.name,
                        days = dayDrafts,
                        isNewProgram = false,
                        originalProgramId = if (program.isDraft) null else programId,
                        draftProgramId = if (program.isDraft) programId else null,
                        isLoading = false,
                        isDirty = false,
                        canSave = evaluateCanSave(program.name, dayDrafts),
                        lastSavedText = if (program.isDraft) "Draft loaded" else "",
                        originalIsActive = program.isActive,
                        restDaysPerRotation = program.restDaysPerRotation,
                        progressionScheme = program.progressionScheme ?: "RPE-based",
                        currentWeek = program.currentWeek,
                        weekInBlock = weekInBlock,
                        blockType = blockType,
                        autoSyncTargets = program.autoSyncTargets,
                        expandedDayId = savedStateHandle.get<Long>("expanded_day_id")
                            ?.takeIf { expId -> dayDrafts.any { it.id == expId } }
                            ?: dayDrafts.firstOrNull()?.id,
                        expandedSlotUiKey = savedStateHandle.get<Long>(KEY_EXPANDED_SLOT_UI_KEY)
                            ?.takeIf { key -> dayDrafts.any { d -> d.exercises.any { it.uiKey == key } } }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private suspend fun performSave(): Long? = withContext(NonCancellable) {
        saveMutex.withLock {
            // NonCancellable: a save awaiting the lock or writing to the database must complete and hand ids back.
            val outcome = withContext(ioDispatcher) { saver.writeProgram() }
            if (outcome == null) {
                programDeletedDuringEdit = true
                return@withLock null
            }
            // Main thread when scope is active: the undo stack is not thread-safe against pushUndo/undo.
            applySaveOutcome(outcome)
            if (outcome.programId > 0L) {
                savedStateHandle["autosaved_program_id"] = outcome.programId
            }
            uiState.value.expandedDayId?.let { expandedId ->
                savedStateHandle["expanded_day_id"] = expandedId
            }
            savedStateHandle[KEY_EXPANDED_SLOT_UI_KEY] = uiState.value.expandedSlotUiKey
            outcome.programId
        }
    }

    private fun applySaveOutcome(outcome: SaveOutcome) {
        val hasRemap = outcome.dayIdMap.isNotEmpty() || outcome.slotIdMap.isNotEmpty()
        val hasSavedWeights = outcome.savedWeightsByUiKey.isNotEmpty()
        if (hasRemap || hasSavedWeights) {
            uiState.update { currentState ->
                val remapped = if (hasRemap) {
                    remapDays(currentState.days, outcome.dayIdMap, outcome.slotIdMap)
                } else {
                    currentState.days
                }
                val updatedDays = if (hasSavedWeights) {
                    applySavedWeights(remapped, outcome.savedWeightsByUiKey)
                } else {
                    remapped
                }
                currentState.copy(
                    days = updatedDays,
                    expandedDayId = if (hasRemap) {
                        currentState.expandedDayId?.let { outcome.dayIdMap[it] ?: it }
                    } else {
                        currentState.expandedDayId
                    },
                    activeInput = if (hasRemap) {
                        currentState.activeInput?.remapped(outcome.dayIdMap, outcome.slotIdMap)
                    } else {
                        currentState.activeInput
                    }
                )
            }
        }
        if (!hasRemap) return
        if (scope.isActive) {
            undo.remapSnapshots(outcome.dayIdMap, outcome.slotIdMap)
        }
        deleteConfirmDayId.update { it?.let { id -> outcome.dayIdMap[id] ?: id } }
        val remappedPendingDayId = savedStateHandle.get<Long?>(KEY_PENDING_ADD_EXERCISE_DAY_ID)
            ?.let { id -> outcome.dayIdMap[id] ?: id }
        savedStateHandle[KEY_PENDING_ADD_EXERCISE_DAY_ID] = remappedPendingDayId
        val remappedReplaceDayId = savedStateHandle.get<Long?>(KEY_PENDING_REPLACE_DAY_ID)
            ?.let { id -> outcome.dayIdMap[id] ?: id }
        savedStateHandle[KEY_PENDING_REPLACE_DAY_ID] = remappedReplaceDayId
        val remappedReplaceSlotId = savedStateHandle.get<Long?>(KEY_PENDING_REPLACE_SLOT_ID)
            ?.let { id -> outcome.slotIdMap[id] ?: id }
        savedStateHandle[KEY_PENDING_REPLACE_SLOT_ID] = remappedReplaceSlotId
        pendingRpeCustom.update { pending ->
            pending?.copy(
                dayId = outcome.dayIdMap[pending.dayId] ?: pending.dayId,
                slotId = outcome.slotIdMap[pending.slotId] ?: pending.slotId
            )
        }
    }

    /** "Make active" (UX-017): lands pending edits, activates the saved program, then notifies caller. */
    fun activateProgram(onActivated: (Long) -> Unit = {}) {
        commitActiveInput()
        refreshCanSave()
        if (!uiState.value.canSave) return
        if (programDeletedDuringEdit) {
            reportProgramDeleted()
            return
        }
        scope.launch {
            try {
                autoSaveJob?.cancel()
                val versionAtStart = editVersion
                val programId = performSave() ?: run { reportProgramDeleted(); return@launch }
                ensureActive()
                savedVersion = versionAtStart
                trainingProgramRepository.activateProgram(programId)
                val time = SimpleDateFormat("HH:mm", Locale.US).format(Date(timeSource.wallClockMs()))
                uiState.update {
                    it.copy(
                        originalIsActive = true,
                        isDirty = (editVersion != versionAtStart),
                        lastSavedText = "Saved $time"
                    )
                }
                snackbarEvent.emit(BuilderSnackbar("Program activated"))
                onActivated(programId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                snackbarEvent.emit(BuilderSnackbar("Could not activate the program. Check storage."))
            }
        }
    }

    /** Autosave already persists every edit; this retries a failed write and reports it. */
    fun saveProgramFinal() {
        refreshCanSave()
        if (!uiState.value.canSave) return
        if (programDeletedDuringEdit) {
            reportProgramDeleted()
            return
        }
        scope.launch {
            try {
                autoSaveJob?.cancel()
                val versionAtStart = editVersion
                val savedId = performSave() ?: run { reportProgramDeleted(); return@launch }
                ensureActive()
                savedVersion = versionAtStart
                val time = SimpleDateFormat("HH:mm", Locale.US).format(Date(timeSource.wallClockMs()))
                uiState.update {
                    it.copy(
                        isDirty = (editVersion != versionAtStart),
                        lastSavedText = "Saved $time"
                    )
                }
                saveSuccess.emit(savedId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                snackbarEvent.emit(BuilderSnackbar("Save failed. Check storage and retry.", retry = RetryAction.SAVE))
            }
        }
    }

    /** Suspends until any pending edit is persisted; used before popping the back stack (B-K5). */
    suspend fun flushPendingSaveSuspend() {
        autoSaveJob?.cancel()
        commitActiveInput()
        refreshCanSave()
        val versionToFlush = editVersion
        if (savedVersion == versionToFlush) return
        if (inFlightFlushVersion == versionToFlush) {
            activeFlushJob?.join()
            return
        }
        if (!uiState.value.isDirty || !uiState.value.canSave || programDeletedDuringEdit) return
        inFlightFlushVersion = versionToFlush
        executeFlush(versionToFlush)
    }

    /** The screen is leaving: close an open numpad and write whatever still only lives in memory. */
    fun flushPendingSave() {
        autoSaveJob?.cancel()
        commitActiveInput()
        refreshCanSave()
        val versionToFlush = editVersion
        if (savedVersion == versionToFlush || inFlightFlushVersion == versionToFlush) return
        if (!uiState.value.isDirty || !uiState.value.canSave || programDeletedDuringEdit) return
        inFlightFlushVersion = versionToFlush
        val flushScope = if (scope.isActive) {
            scope
        } else {
            CoroutineScope(SupervisorJob() + ioDispatcher)
        }
        activeFlushJob = flushScope.launch {
            executeFlush(versionToFlush)
        }
    }

    private suspend fun executeFlush(versionToFlush: Long) {
        withContext(NonCancellable) {
            try {
                if (performSave() == null) return@withContext
                savedVersion = versionToFlush
                // The cancelled autosave left "Saving…" behind; the flip back to the builder must not.
                val time = SimpleDateFormat("HH:mm", Locale.US).format(Date(timeSource.wallClockMs()))
                uiState.update {
                    it.copy(
                        isDirty = (editVersion != versionToFlush),
                        lastSavedText = "Saved $time"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("IronLog", "Flush on exit failed", e)
                uiState.update { it.copy(lastSavedText = "Not saved") }
            } finally {
                if (inFlightFlushVersion == versionToFlush) {
                    inFlightFlushVersion = null
                }
            }
        }
    }

    private fun reportProgramDeleted() {
        scope.launch {
            snackbarEvent.emit(
                BuilderSnackbar("This program no longer exists. Your changes cannot be saved.")
            )
        }
    }
}
