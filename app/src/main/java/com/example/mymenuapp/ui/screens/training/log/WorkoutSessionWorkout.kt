package com.example.mymenuapp.ui.screens.training.log

import kotlinx.coroutines.CoroutineScope
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.mymenuapp.data.models.DayLabel
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.LoggingRepository.CreateSessionResult
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private const val TAG = "IronLog"

internal class WorkoutSessionWorkout(
    private val state: MutableStateFlow<WorkoutSessionState>,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
    private val context: Context,
    private val loggingRepository: LoggingRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    private val programRepository: ProgramRepository,
    private val notesSaved: Channel<String>,
    private val dbSyncError: Channel<String>,
    private val weekAdvancedEvent: MutableSharedFlow<WeekAdvanceUndoPayload>,
    private val pages: WorkoutSessionPages,
) {
    private fun getVolumeMultiplier(): Float =
        state.value.activeProgramPeriodization?.weekConfig?.volumeMultiplier ?: 1.0f


    suspend fun getPreviousNotesForExercise(templateExerciseId: Long, date: LocalDate): List<Pair<String, String>> {
        return withContext(ioDispatcher) {
            try {
                loggingRepository.getPreviousNotesForExercise(templateExerciseId, date)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to fetch previous notes for exercise $templateExerciseId", e)
                emptyList<Pair<String, String>>()
            }
        }
    }

    fun updateExerciseNotes(plannedExerciseId: Long, notes: String?, date: LocalDate) {
        val normalized = notes?.takeIf { it.isNotBlank() }
        state.update { current ->
            val page = current.pageCache[date] ?: return@update current
            val persistentList = page.exercises as PersistentList<ExerciseWithSets>
            val updatedExercises = persistentList.map { ex ->
                if (ex.exercise.id != plannedExerciseId) ex
                else ex.copy(exercise = ex.exercise.copy(notes = normalized))
            }.toImmutableList()
            val persistentCache = current.pageCache as PersistentMap<LocalDate, WorkoutPageState>
            current.copy(pageCache = persistentCache.put(date, page.copy(exercises = updatedExercises)))
        }
        scope.launch {
            try {
                loggingRepository.updateExerciseNotes(plannedExerciseId, normalized)
                // Emit only on successful persist (catch path = no feedback; the
                // invalidateCache rollback already removes the optimistic note).
                val name = state.value.pageCache[date]
                    ?.exercises
                    ?.firstOrNull { it.exercise.id == plannedExerciseId }
                    ?.template?.name
                val msg = if (normalized == null) {
                    "Note cleared"
                } else {
                    "Note saved${name?.let { " to $it" } ?: ""}"
                }
                notesSaved.trySend(msg)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to persist exercise notes", e)
                // B4. Success emits "Note saved"; failure used to emit nothing at all, so a lost
                // note was indistinguishable from a note the lifter forgot to confirm. They had
                // typed it, closed the sheet, and it was gone.
                dbSyncError.trySend("Note not saved — try again")
                pages.invalidateCache(date)
            }
        }
    }

    fun requestCreateWorkoutFromTemplate(
        templateDayId: Long, date: LocalDate, forceOverwrite: Boolean = false
    ) {
        scope.launch {
            when (val result =
                loggingRepository.createSessionFromTemplate(
                    templateDayId, date, forceOverwrite, getVolumeMultiplier()
                )) {
                is CreateSessionResult.Success -> {
                    pages.invalidateCache(date)

                }

                is CreateSessionResult.Conflict -> state.update {
                    it.copy(
                        pendingTemplateDayId = templateDayId,
                        pendingTemplateDate = date,
                        showTemplateOverwriteDialog = true
                    )
                }
            }
        }
    }

    fun confirmOverwriteWorkout() {
        val dayId = state.value.pendingTemplateDayId ?: return
        val date = state.value.pendingTemplateDate ?: return
        state.update { it.copy(showTemplateOverwriteDialog = false) }
        scope.launch {
            loggingRepository.createSessionFromTemplate(
                dayId, date, forceOverwrite = true, volumeMultiplier = getVolumeMultiplier()
            )

            pages.invalidateCache(date)
        }
    }

    fun cancelOverwriteWorkout() {
        state.update {
            it.copy(
                pendingTemplateDayId = null,
                pendingTemplateDate = null,
                showTemplateOverwriteDialog = false
            )
        }
    }

    fun copyWorkoutFromDate(
        sourceDate: LocalDate,
        targetDate: LocalDate,
        forceOverwrite: Boolean = false
    ) {
        scope.launch {
            try {
                when (val result = loggingRepository.copyFullWorkout(sourceDate, targetDate, forceOverwrite)) {
                    is LoggingRepository.CopyWorkoutResult.Success -> pages.invalidateCache(targetDate)
                    is LoggingRepository.CopyWorkoutResult.Conflict -> state.update {
                        it.copy(
                            pendingCopySourceDate = sourceDate,
                            pendingCopyTargetDate = targetDate,
                            showCopyOverwriteDialog = true
                        )
                    }

                }
            } catch (e: Exception) {
                Log.e(TAG, "Copy workout failed", e)
                state.update { it.copy(errorMessage = "Copy failed: ${e.message}") }
            }
        }
    }

    fun confirmCopyOverwrite() {
        val source = state.value.pendingCopySourceDate ?: return
        val target = state.value.pendingCopyTargetDate ?: return
        state.update { it.copy(showCopyOverwriteDialog = false) }
        scope.launch {
            try {
                when (loggingRepository.copyFullWorkout(source, target, forceOverwrite = true)) {
                    is LoggingRepository.CopyWorkoutResult.Success -> pages.invalidateCache(target)
                    is LoggingRepository.CopyWorkoutResult.Conflict -> Unit // impossible with forceOverwrite
                }
            } catch (e: Exception) {
                Log.e(TAG, "Copy overwrite failed", e)
                state.update { it.copy(errorMessage = "Copy failed: ${e.message}") }
            }
        }
    }

    fun cancelCopyOverwrite() {
        state.update {
            it.copy(
                showCopyOverwriteDialog = false,
                pendingCopySourceDate = null,
                pendingCopyTargetDate = null
            )
        }
    }

    fun deleteWorkout(date: LocalDate) {
        scope.launch {
            state.update { it.copy(isDeletingWorkout = true) }
            userPrefsRepository.clearSessionStart()
            val workoutId = state.value.pageCache[date]?.workout?.id ?: run {
                state.update { it.copy(isDeletingWorkout = false) }; return@launch
            }
            state.update { current ->
                val persistentCache =
                    current.pageCache as PersistentMap<LocalDate, WorkoutPageState>
                val prunedCache = persistentCache.filterKeys { it == date }.toPersistentMap()
                val persistentLabels =
                    current.dayLabels as PersistentMap<LocalDate, DayLabel>
                current.copy(
                    pageCache = prunedCache.put(date, WorkoutPageState.empty(date)),
                    dayLabels = persistentLabels.remove(date),
                    sessionStartTime = 0L
                )
            }

            try {
                loggingRepository.deleteWorkoutCascade(workoutId)
            } catch (e: Exception) {
                Log.e(TAG, "Delete workout failed", e)
                // The reload can put the whole session back with no explanation, which reads as
                // the app having resurrected it. Say it did not delete.
                dbSyncError.trySend("Session not deleted — try again")
                pages.invalidateCache(date)
            } finally {
                state.update { it.copy(isDeletingWorkout = false) }
            }
        }
    }

    fun exportSessionData(date: LocalDate = state.value.currentPageDate) {
        scope.launch {
            val pageState = state.value.pageCache[date] ?: return@launch
            val workout = pageState.workout ?: return@launch
            val exercises = pageState.exercises
            val nameLookup =
                exercises.associate { it.exercise.id to (it.template?.name ?: "Unknown") }
            val csv = StringBuilder("Date,Exercise,Set,Weight,Reps,RPE,Volume,e1RM\n")
            exercises.flatMap { it.sets }.filter { it.isCompleted }.forEach { s ->
                val name = nameLookup[s.plannedExerciseId] ?: "Unknown"
                val safeName = "\"${name.replace("\"", "\"\"")}\""
                csv.append("${workout.scheduledDate},$safeName,${s.setNumber},${s.weight},${s.reps},${s.rpe ?: ""},${s.volume},${s.estimated1RM}\n")
            }
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, csv.toString())
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(sendIntent, "Export Training Data").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching {
                context.startActivity(chooser)
            }.onFailure {
                state.update { it.copy(errorMessage = "No app available to export training data.") }
            }
        }
    }

    fun advanceToNextWeek() {
        scope.launch {
            try {
                val current = state.value.activeProgramPeriodization ?: run {
                    dbSyncError.trySend("No active program — week not advanced"); return@launch
                }
                val program = programRepository.getProgramById(current.programId) ?: run {
                    dbSyncError.trySend("Program not found — week not advanced"); return@launch
                }
                val nextWeekInBlock = current.weekInBlock + 1
                val (newBlockType, newWeekInBlock, newMacroWeek) = if (nextWeekInBlock > current.blockType.maxWeeks) {
                    Triple(current.blockType.nextBlock(), 1, program.currentWeek + 1)
                } else Triple(current.blockType, nextWeekInBlock, program.currentWeek + 1)
                programRepository.advanceProgramToWeek(
                    program = program,
                    blockType = newBlockType,
                    weekInBlock = newWeekInBlock,
                    currentWeek = newMacroWeek
                )
                weekAdvancedEvent.tryEmit(
                    WeekAdvanceUndoPayload(
                        programId = program.id,
                        previousBlockType = current.blockType,
                        previousWeekInBlock = current.weekInBlock,
                        previousCurrentWeek = program.currentWeek,
                        newBlockType = newBlockType,
                        newWeekInBlock = newWeekInBlock
                    )
                )
            } catch (e: Exception) {
                Log.e(TAG, "Week advance failed", e)
                dbSyncError.trySend("Week not advanced — try again")
            }
        }
    }

    fun undoAdvanceWeek(payload: WeekAdvanceUndoPayload) {
        scope.launch {
            try {
                val program = programRepository.getProgramById(payload.programId) ?: run {
                    dbSyncError.trySend("Program not found — week not restored"); return@launch
                }
                programRepository.advanceProgramToWeek(
                    program = program,
                    blockType = payload.previousBlockType,
                    weekInBlock = payload.previousWeekInBlock,
                    currentWeek = payload.previousCurrentWeek
                )
            } catch (e: Exception) {
                Log.e(TAG, "Week advance undo failed", e)
                dbSyncError.trySend("Undo failed — the week stays advanced")
            }
        }
    }
}
