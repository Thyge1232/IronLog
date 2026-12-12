package com.example.mymenuapp.ui.screens.training.log

import kotlinx.coroutines.CoroutineScope
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File
import com.example.mymenuapp.data.models.DayLabel
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.LoggingRepository.CreateSessionResult
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.coroutines.cancellation.CancellationException

private const val TAG = "IronLog"
private const val SHARE_CACHE_TTL_MS = 24L * 60L * 60L * 1000L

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
    private val activeInput: MutableStateFlow<ActiveInputTarget?>? = null,
    private val activeFocusTarget: MutableStateFlow<FocusTarget?>? = null,
    private val drainToggleDbChannel: suspend () -> Unit = {},
    private val exerciseRepository: ExerciseRepository? = null,
    private val caches: PageSupportCaches? = null,
) {
    private fun getVolumeMultiplier(): Float =
        state.value.activeProgramPeriodization?.weekConfig?.volumeMultiplier ?: 1.0f

    private fun clearInteractionIfCurrentPage(date: LocalDate) {
        if (state.value.currentPageDate == date) {
            activeInput?.value = null
            activeFocusTarget?.value = null
            state.update {
                if (it.currentPageDate == date && it.isEditingCompletedSession) {
                    it.copy(isEditingCompletedSession = false)
                } else it
            }
        }
    }

    suspend fun getPreviousNotesForExercise(templateExerciseId: Long, date: LocalDate): List<Pair<String, String>> {
        return withContext(ioDispatcher) {
            try {
                loggingRepository.getPreviousNotesForExercise(templateExerciseId, date)
            } catch (e: CancellationException) {
                throw e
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
            } catch (e: CancellationException) {
                throw e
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

    fun updatePinnedExerciseNotes(templateExerciseId: Long, notes: String?, date: LocalDate) {
        val normalized = notes?.trim()?.takeIf { it.isNotEmpty() }
        caches?.template(templateExerciseId)?.let { tpl ->
            caches.putTemplate(templateExerciseId, tpl.copy(notes = normalized))
        }
        state.update { current ->
            var persistentCache = current.pageCache as PersistentMap<LocalDate, WorkoutPageState>
            var changed = false
            current.pageCache.forEach { (cachedDate, page) ->
                val hasMatch = page.exercises.any {
                    it.exercise.exerciseId == templateExerciseId && it.template != null
                }
                if (hasMatch) {
                    val updatedExercises = page.exercises.map { ex ->
                        if (ex.exercise.exerciseId == templateExerciseId && ex.template != null) {
                            ex.copy(template = ex.template.copy(notes = normalized))
                        } else {
                            ex
                        }
                    }.toImmutableList()
                    persistentCache = persistentCache.put(cachedDate, page.copy(exercises = updatedExercises))
                    changed = true
                }
            }
            if (changed) current.copy(pageCache = persistentCache) else current
        }
        scope.launch {
            try {
                exerciseRepository?.updateExerciseNotes(templateExerciseId, normalized)
                val name = state.value.pageCache[date]
                    ?.exercises
                    ?.firstOrNull { it.exercise.exerciseId == templateExerciseId }
                    ?.template?.name
                val msg = if (normalized == null) {
                    "Pinned note cleared"
                } else {
                    "Pinned note saved${name?.let { " to $it" } ?: ""}"
                }
                notesSaved.trySend(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to persist pinned exercise notes", e)
                dbSyncError.trySend("Pinned note not saved — try again")
                caches?.clearTemplates()
                pages.invalidateCache(date)
            }
        }
    }

    fun requestCreateWorkoutFromTemplate(
        templateDayId: Long, date: LocalDate, forceOverwrite: Boolean = false
    ) {
        scope.launch {
            try {
                drainToggleDbChannel()
                when (
                    loggingRepository.createSessionFromTemplate(
                        templateDayId, date, forceOverwrite, getVolumeMultiplier()
                    )
                ) {
                    is CreateSessionResult.Success -> {
                        clearInteractionIfCurrentPage(date)
                        pages.invalidateCache(date)
                    }

                    is CreateSessionResult.Conflict -> state.update {
                        it.copy(
                            pendingTemplateDayId = templateDayId,
                            pendingTemplateDate = date,
                            showTemplateOverwriteDialog = true
                        )
                    }

                    is CreateSessionResult.TemplateNotFound -> state.update {
                        it.copy(errorMessage = "Template not found")
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Create workout from template failed", e)
                state.update { it.copy(errorMessage = "Failed to create workout: ${e.message}") }
            }
        }
    }

    fun confirmOverwriteWorkout() {
        val dayId = state.value.pendingTemplateDayId ?: return
        val date = state.value.pendingTemplateDate ?: return
        state.update {
            it.copy(
                showTemplateOverwriteDialog = false,
                pendingTemplateDayId = null,
                pendingTemplateDate = null
            )
        }
        scope.launch {
            try {
                drainToggleDbChannel()
                when (
                    loggingRepository.createSessionFromTemplate(
                        dayId, date, forceOverwrite = true, volumeMultiplier = getVolumeMultiplier()
                    )
                ) {
                    is CreateSessionResult.Success -> {
                        clearInteractionIfCurrentPage(date)
                        pages.invalidateCache(date)
                    }

                    is CreateSessionResult.Conflict -> Unit

                    is CreateSessionResult.TemplateNotFound -> state.update {
                        it.copy(errorMessage = "Template not found")
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Confirm overwrite workout failed", e)
                state.update { it.copy(errorMessage = "Failed to overwrite workout: ${e.message}") }
            }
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
                drainToggleDbChannel()
                when (loggingRepository.copyFullWorkout(sourceDate, targetDate, forceOverwrite)) {
                    is LoggingRepository.CopyWorkoutResult.Success -> {
                        clearInteractionIfCurrentPage(targetDate)
                        pages.invalidateCache(targetDate)
                    }

                    is LoggingRepository.CopyWorkoutResult.Conflict -> state.update {
                        it.copy(
                            pendingCopySourceDate = sourceDate,
                            pendingCopyTargetDate = targetDate,
                            showCopyOverwriteDialog = true
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Copy workout failed", e)
                state.update { it.copy(errorMessage = "Copy failed: ${e.message}") }
            }
        }
    }

    fun confirmCopyOverwrite() {
        val source = state.value.pendingCopySourceDate ?: return
        val target = state.value.pendingCopyTargetDate ?: return
        state.update {
            it.copy(
                showCopyOverwriteDialog = false,
                pendingCopySourceDate = null,
                pendingCopyTargetDate = null
            )
        }
        scope.launch {
            try {
                drainToggleDbChannel()
                when (loggingRepository.copyFullWorkout(source, target, forceOverwrite = true)) {
                    is LoggingRepository.CopyWorkoutResult.Success -> {
                        clearInteractionIfCurrentPage(target)
                        pages.invalidateCache(target)
                    }

                    is LoggingRepository.CopyWorkoutResult.Conflict -> Unit
                }
            } catch (e: CancellationException) {
                throw e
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
            try {
                drainToggleDbChannel()
                val workout = state.value.pageCache[date]?.workout ?: return@launch
                val workoutId = workout.id
                val previousSessionStartTime = state.value.sessionStartTime
                val savedStartDate = try {
                    userPrefsRepository.getSessionStart().first()?.second
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Could not read session start date before delete", e)
                    null
                }
                val matchesActiveSession = if (savedStartDate != null) {
                    savedStartDate == date
                } else {
                    !workout.isCompleted && previousSessionStartTime > 0L
                }

                clearInteractionIfCurrentPage(date)
                state.update { current ->
                    val persistentCache =
                        current.pageCache as PersistentMap<LocalDate, WorkoutPageState>
                    val persistentLabels =
                        current.dayLabels as PersistentMap<LocalDate, DayLabel>
                    current.copy(
                        pageCache = persistentCache.put(date, WorkoutPageState.empty(date)),
                        dayLabels = persistentLabels.remove(date),
                        sessionStartTime = if (matchesActiveSession) 0L else current.sessionStartTime,
                        isEditingCompletedSession = if (current.currentPageDate == date) false else current.isEditingCompletedSession
                    )
                }
                pages.evictOtherPagesAndResetPrCache(date)

                try {
                    loggingRepository.deleteWorkoutCascade(workoutId)
                    if (matchesActiveSession) {
                        userPrefsRepository.clearSessionStart()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Delete workout failed", e)
                    if (matchesActiveSession) {
                        state.update { it.copy(sessionStartTime = previousSessionStartTime) }
                    }
                    // The reload can put the whole session back with no explanation, which reads as
                    // the app having resurrected it. Say it did not delete.
                    dbSyncError.trySend("Session not deleted — try again")
                    pages.invalidateCache(date)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Delete workout pre-check failed", e)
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
            val uri = runCatching {
                kotlinx.coroutines.withContext(ioDispatcher) {
                    cleanupStaleShareCache(context.cacheDir)
                    val sharesDir = File(context.cacheDir, "shares").apply { mkdirs() }
                    val csvFile = File(sharesDir, "ironlog-workout-${workout.scheduledDate}.csv")
                    csvFile.writeText(csv.toString())
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", csvFile)
                }
            }.getOrElse { error ->
                Log.e(TAG, "CSV export failed", error)
                state.update { it.copy(errorMessage = "Failed to export workout CSV.") }
                return@launch
            }
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "IronLog ${workout.scheduledDate}")
                clipData = ClipData.newUri(context.contentResolver, "Workout CSV", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(sendIntent, "Export Workout CSV").apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching {
                context.startActivity(chooser)
            }.onFailure {
                state.update { it.copy(errorMessage = "No app available to export training data.") }
            }
        }
    }

    private fun cleanupStaleShareCache(cacheDir: File) {
        val cutoffMs = System.currentTimeMillis() - SHARE_CACHE_TTL_MS
        listOf("shares", "exports").forEach { dirName ->
            File(cacheDir, dirName).listFiles()?.forEach { file ->
                if (file.isFile && file.lastModified() < cutoffMs) {
                    runCatching { file.delete() }
                }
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
                val dropPct = userPrefsRepository.userPreferencesFlow.first().postPeakStraightSetsDropPct
                val nextWeekInBlock = current.weekInBlock + 1
                val (newBlockType, newWeekInBlock, newMacroWeek) = if (nextWeekInBlock > current.blockType.maxWeeks) {
                    Triple(current.blockType.nextBlock(), 1, program.currentWeek + 1)
                } else Triple(current.blockType, nextWeekInBlock, program.currentWeek + 1)
                val adjustments = programRepository.advanceProgramToWeekWithReset(
                    program = program,
                    blockType = newBlockType,
                    weekInBlock = newWeekInBlock,
                    currentWeek = newMacroWeek,
                    dropPct = dropPct
                )
                weekAdvancedEvent.tryEmit(
                    WeekAdvanceUndoPayload(
                        programId = program.id,
                        previousBlockType = current.blockType,
                        previousWeekInBlock = current.weekInBlock,
                        previousCurrentWeek = program.currentWeek,
                        newBlockType = newBlockType,
                        newWeekInBlock = newWeekInBlock,
                        straightSetsDropPct = if (adjustments.isNotEmpty()) dropPct else 0,
                        resetSlotAdjustments = adjustments
                    )
                )
            } catch (e: CancellationException) {
                throw e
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
                programRepository.advanceProgramToWeekWithReset(
                    program = program,
                    blockType = payload.previousBlockType,
                    weekInBlock = payload.previousWeekInBlock,
                    currentWeek = payload.previousCurrentWeek,
                    restoreSlotWeights = payload.resetSlotAdjustments
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Week advance undo failed", e)
                dbSyncError.trySend("Undo failed — the week stays advanced")
            }
        }
    }
}
