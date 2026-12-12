package com.example.mymenuapp.ui.screens.analytics

import android.util.Log
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.ProgressionStrategyParser
import com.example.mymenuapp.domain.SetMetricsCalculator
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.ai.AiPatchParser
import com.example.mymenuapp.domain.ai.AiPatchValidator
import com.example.mymenuapp.domain.ai.ValidatedAiAction
import com.example.mymenuapp.domain.ai.ValidatedAiPatch
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass
import kotlin.coroutines.cancellation.CancellationException

internal const val IMPORT_UNDO_MAX_AGE_MS = 24L * 60 * 60 * 1000

internal fun importConfirmationText(count: Int): String =
    "Applied $count AI adjustment" + if (count == 1) "" else "s"

internal val defaultIronLogJson: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true
    serializersModule = SerializersModule {
        polymorphic(ProgressionStrategy::class) {
            subclass(ProgressionStrategy.RpeAuto::class, ProgressionStrategy.RpeAuto.serializer())
            subclass(
                ProgressionStrategy.DoubleProgression::class,
                ProgressionStrategy.DoubleProgression.serializer()
            )
        }
    }
}

internal class AiExportPatchHandler(
    private val programDao: ProgramDao,
    private val workoutDao: WorkoutDao,
    private val db: AppDatabase,
    private val trainingProgramRepository: TrainingProgramRepository,
    private val exerciseRepository: ExerciseRepository,
    private val loggingRepository: LoggingRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    private val timeSource: TimeSource,
    private val ioDispatcher: CoroutineDispatcher,
    private val defaultDispatcher: CoroutineDispatcher,
    private val json: Json,
) {

    suspend fun parsePatch(text: String): Result<ValidatedAiPatch> = withContext(defaultDispatcher) {
        val parseResult = AiPatchParser.parse(text)
        parseResult.mapCatching { rawPatch ->
            val program = withContext(ioDispatcher) {
                trainingProgramRepository.getActiveProgramFlow().first()
            }
            val daysWithSlots = program?.let { p ->
                withContext(ioDispatcher) {
                    trainingProgramRepository.getDaysWithSlotsForProgram(p.id).first()
                }
            } ?: emptyList()
            val dayTemplates = daysWithSlots.map { it.day }
            val exerciseSlots = daysWithSlots.flatMap { it.slots }
            val exercises = withContext(ioDispatcher) {
                exerciseRepository.allExercises.first()
            }
            val latestPlannedByDay = withContext(ioDispatcher) {
                daysWithSlots
                    .flatMap { dayWithSlots ->
                        dayWithSlots.slots
                            .sortedBy { it.orderIndex }
                            .map { slot -> dayWithSlots.day.id to slot.exerciseId }
                    }
                    .distinct()
                    .groupBy({ it.first }, { it.second })
                    .flatMap { (dayId, exerciseIds) ->
                        val workoutId = workoutDao.getLastCompletedWorkoutByDayId(dayId)?.id
                        val completed = if (workoutId != null) {
                            workoutDao.getExercisesForWorkoutDirect(workoutId)
                        } else {
                            emptyList()
                        }
                        exerciseIds.mapNotNull { exerciseId ->
                            completed.firstOrNull { it.exerciseId == exerciseId }
                                ?.let { row -> (dayId to exerciseId) to row }
                        }
                    }
                    .toMap()
            }

            val validationContext = AiPatchValidator.ValidationContext(
                activeProgram = program,
                dayTemplates = dayTemplates,
                exerciseSlots = exerciseSlots,
                exercises = exercises,
                latestPlannedByDay = latestPlannedByDay
            )

            AiPatchValidator.validate(rawPatch, validationContext)
        }
    }

    suspend fun applyActions(actionsToApply: List<ValidatedAiAction>): AiImportUndo = withContext(ioDispatcher) {
        db.withTransaction {
            val plannedExercises = linkedMapOf<Long, PlannedExercise>()
            val slots = linkedMapOf<Long, ExerciseSlot>()
            val nextTargets = linkedMapOf<Long, PlannedExercise>()
            val nextTargetRowBySlot = mutableMapOf<Long, PlannedExercise>()
            val touchedSets = linkedMapOf<Long, List<SetInput>>()
            val swaps = linkedMapOf<Long, AiSwapUndo>()
            val matchedRowsByAction = mutableMapOf<String, List<PlannedExercise>>()
            val latestRowById = mutableMapOf<Long, PlannedExercise>()

            // Snapshot before any write, so undo restores only the rows the patch actually touched.
            actionsToApply.forEach { action ->
                when (action) {
                    is ValidatedAiAction.AdjustTarget -> {
                        val dayId = action.dayId ?: return@forEach
                        val slotId = action.slotId ?: return@forEach
                        val occurrenceIndex = occurrenceIndexForSlot(dayId, action.exerciseId, slotId)
                        val openRows = matchedOpenRows(action.exerciseId, dayId, occurrenceIndex)
                        matchedRowsByAction[action.id] = openRows
                        openRows.forEach { row ->
                            plannedExercises.getOrPut(row.id) { row }
                            latestRowById.getOrPut(row.id) { row }
                            touchedSets.getOrPut(row.id) {
                                workoutDao.getSetsForExerciseDirect(row.id)
                                    .filter { !it.isCompleted && !it.isAutoGenerated }
                            }
                        }
                        programDao.getSlotById(slotId)?.let { slots.getOrPut(it.id) { it } }
                        latestCompletedPlanned(dayId, action.exerciseId, occurrenceIndex)
                            ?.takeIf { it.carriesNextTarget() }
                            ?.let { row ->
                                nextTargetRowBySlot[slotId] = row
                                nextTargets.getOrPut(row.id) { row }
                            }
                    }
                    is ValidatedAiAction.AdjustSets -> {
                        programDao.getSlotById(action.slotId)
                            ?.let { slots.getOrPut(it.id) { it } }
                        val occurrenceIndex = occurrenceIndexForSlot(action.dayId, action.exerciseId, action.slotId)
                        val openRows = matchedOpenRows(action.exerciseId, action.dayId, occurrenceIndex)
                        matchedRowsByAction[action.id] = openRows
                        openRows.forEach { row ->
                            plannedExercises.getOrPut(row.id) { row }
                            latestRowById.getOrPut(row.id) { row }
                        }
                    }
                    is ValidatedAiAction.SwapExercise -> {
                        programDao.getSlotById(action.slotId)
                            ?.let { slots.getOrPut(it.id) { it } }
                        val occurrenceIndex = occurrenceIndexForSlot(action.dayId, action.currentExerciseId, action.slotId)
                        val openRows = matchedOpenRows(action.currentExerciseId, action.dayId, occurrenceIndex)
                        matchedRowsByAction[action.id] = openRows
                        openRows.forEach { row ->
                            swaps.getOrPut(row.id) {
                                AiSwapUndo(row, workoutDao.getSetsForExerciseDirect(row.id))
                            }
                        }
                    }
                }
            }

            actionsToApply.forEach { action ->
                when (action) {
                    is ValidatedAiAction.AdjustTarget -> {
                        val dayId = action.dayId ?: return@forEach
                        val slotId = action.slotId ?: return@forEach
                        action.newTargetWeight?.let { weight ->
                            programDao.updateSlotWeightDirect(slotId, weight)
                        }
                        action.newTargetRpe?.let { rpe ->
                            programDao.updateSlotRpeDirect(slotId, rpe)
                        }
                        action.newTargetReps?.let { reps ->
                            programDao.updateSlotRepsDirect(slotId, reps)
                        }
                        val slot = programDao.getSlotById(slotId)
                        val syncedSlotJson = syncStrategyJson(
                            json = slot?.progressionStrategyJson,
                            reps = action.newTargetReps,
                            rpe = action.newTargetRpe
                        )
                        if (slot != null && syncedSlotJson != slot.progressionStrategyJson) {
                            programDao.updateSlot(
                                slot.copy(
                                    targetWeight = action.newTargetWeight ?: slot.targetWeight,
                                    targetReps = action.newTargetReps ?: slot.targetReps,
                                    targetRpe = action.newTargetRpe ?: slot.targetRpe,
                                    progressionStrategyJson = syncedSlotJson
                                )
                            )
                        }
                        val now = timeSource.wallClockMs()
                        val matchedRows = matchedRowsByAction[action.id].orEmpty()
                        matchedRows.forEach { snapshotRow ->
                            val currentRow = latestRowById[snapshotRow.id] ?: snapshotRow
                            val rowJson = syncStrategyJson(
                                json = currentRow.progressionStrategyJson ?: slot?.progressionStrategyJson,
                                reps = action.newTargetReps,
                                rpe = action.newTargetRpe
                            )
                            val updatedRow = currentRow.copy(
                                targetWeight = action.newTargetWeight ?: currentRow.targetWeight,
                                targetReps = action.newTargetReps ?: currentRow.targetReps,
                                targetRpe = action.newTargetRpe ?: currentRow.targetRpe,
                                progressionStrategyJson = rowJson,
                                updatedAt = now
                            )
                            latestRowById[updatedRow.id] = updatedRow
                            workoutDao.updatePlannedExercise(updatedRow)

                            val setReps = action.newTargetReps ?: currentRow.targetReps
                            val setRpe = action.newTargetRpe ?: currentRow.targetRpe ?: slot?.targetRpe
                            val openSets = workoutDao.getSetsForExerciseDirect(updatedRow.id)
                                .filter { !it.isCompleted && !it.isAutoGenerated }
                            openSets.forEach { set ->
                                val newWeight = action.newTargetWeight ?: set.weight
                                val newRpe = setRpe ?: set.rpe
                                val metrics = SetMetricsCalculator.calculate(newWeight, setReps, newRpe)
                                workoutDao.updateSetPrescription(
                                    id = set.id,
                                    weight = newWeight,
                                    reps = setReps,
                                    rpe = newRpe,
                                    volume = metrics.volume,
                                    estimated1RM = metrics.estimated1RM,
                                    now = now
                                )
                            }
                        }
                        nextTargetRowBySlot[slotId]?.let { row ->
                            val rpe = action.newTargetRpe ?: row.nextSessionTargetRpe ?: return@let
                            workoutDao.updateNextSessionTargets(
                                plannedExerciseId = row.id,
                                weight = (action.newTargetWeight ?: row.nextSessionTargetWeight)
                                    ?.takeIf { it > 0.0 },
                                reps = action.newTargetReps ?: row.nextSessionTargetReps ?: row.targetReps,
                                rpe = rpe,
                                failures = row.consecutiveFailures,
                                now = now,
                            )
                        }
                    }
                    is ValidatedAiAction.AdjustSets -> {
                        programDao.updateSlotSetsDirect(action.slotId, action.newSets)
                        val now = timeSource.wallClockMs()
                        matchedRowsByAction[action.id].orEmpty().forEach { snapshotRow ->
                            val currentRow = latestRowById[snapshotRow.id] ?: snapshotRow
                            val updatedRow = currentRow.copy(
                                targetSets = action.newSets,
                                updatedAt = now
                            )
                            latestRowById[updatedRow.id] = updatedRow
                            workoutDao.updatePlannedExercise(updatedRow)
                        }
                    }
                    is ValidatedAiAction.SwapExercise -> {
                        val slot = programDao.getSlotById(action.slotId)
                        if (slot != null) {
                            programDao.updateSlot(
                                slot.copy(
                                    exerciseId = action.replacementExerciseId,
                                    targetWeight = null,
                                    previousTargetWeight = null
                                )
                            )
                        } else {
                            programDao.updateSlotExerciseIdDirect(action.slotId, action.replacementExerciseId)
                            programDao.updateSlotWeightDirect(action.slotId, null)
                        }
                        matchedRowsByAction[action.id].orEmpty().forEach { row ->
                            loggingRepository.swapExerciseInWorkout(
                                row.id,
                                action.replacementExerciseId
                            )
                        }
                    }
                }
            }

            AiImportUndo(plannedExercises, slots, nextTargets, touchedSets, swaps, actionsToApply.size, timeSource.wallClockMs())
        }
    }

    suspend fun undoImport(undo: AiImportUndo) = withContext(ioDispatcher) {
        db.withTransaction {
            undo.plannedExercises.values.forEach {
                workoutDao.restorePlannedExerciseTargets(
                    id = it.id,
                    weight = it.targetWeight,
                    rpe = it.targetRpe,
                    reps = it.targetReps
                )
                workoutDao.updatePlannedExercise(it)
            }
            undo.swaps.values.forEach { swap ->
                workoutDao.deleteSetsByPlannedExercise(swap.row.id)
                workoutDao.insertSets(swap.sets)
                workoutDao.updatePlannedExercise(swap.row)
            }
            undo.touchedSets.forEach { (plannedExerciseId, sets) ->
                if (plannedExerciseId !in undo.swaps && sets.isNotEmpty()) {
                    workoutDao.updateSets(sets)
                }
            }
            undo.nextTargets.values.forEach {
                val rpe = it.nextSessionTargetRpe ?: return@forEach
                workoutDao.updateNextSessionTargets(
                    plannedExerciseId = it.id,
                    weight = it.nextSessionTargetWeight,
                    reps = it.nextSessionTargetReps ?: it.targetReps,
                    rpe = rpe,
                    failures = it.consecutiveFailures,
                    now = timeSource.wallClockMs(),
                )
            }
            undo.slots.values.forEach {
                programDao.restoreSlotTargets(
                    id = it.id,
                    weight = it.targetWeight,
                    rpe = it.targetRpe,
                    reps = it.targetReps,
                    sets = it.targetSets,
                    restoredExerciseId = it.exerciseId
                )
                programDao.updateSlot(it)
            }
        }
    }

    suspend fun saveImportUndo(undo: AiImportUndo) {
        try {
            userPrefsRepository.saveAiImportUndoJson(json.encodeToString(undo))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("AiExport", "Could not store import undo", e)
        }
    }

    suspend fun restoreStoredImportUndo(): AiImportUndo? {
        val raw = try {
            withContext(ioDispatcher) { userPrefsRepository.aiImportUndoJson.first() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        } ?: return null
        val undo = try {
            withContext(defaultDispatcher) { json.decodeFromString<AiImportUndo>(raw) }
        } catch (e: SerializationException) {
            Log.e("AiExport", "Dropping unreadable stored import undo", e)
            withContext(ioDispatcher) { userPrefsRepository.clearAiImportUndo() }
            return null
        }
        val age = timeSource.wallClockMs() - undo.appliedAtMs
        if (undo.appliedAtMs <= 0L || age < 0L || age > IMPORT_UNDO_MAX_AGE_MS) {
            withContext(ioDispatcher) { userPrefsRepository.clearAiImportUndo() }
            return null
        }
        return undo
    }

    suspend fun clearImportUndo() {
        userPrefsRepository.clearAiImportUndo()
    }

    private suspend fun occurrenceIndexForSlot(dayId: Long, exerciseId: Long, slotId: Long): Int {
        val daySlots = programDao.getSlotsForDay(dayId).sortedBy { it.orderIndex }
        return daySlots.filter { it.exerciseId == exerciseId }
            .indexOfFirst { it.id == slotId }
            .coerceAtLeast(0)
    }

    private suspend fun matchedOpenRows(
        exerciseId: Long,
        dayId: Long,
        occurrenceIndex: Int
    ): List<PlannedExercise> {
        return workoutDao.getOpenPlannedExercisesForExerciseAndDay(exerciseId, dayId)
            .groupBy { it.workoutId }
            .values
            .mapNotNull { workoutRows ->
                workoutRows
                    .sortedWith(compareBy<PlannedExercise> { it.order }.thenBy { it.id })
                    .getOrNull(occurrenceIndex)
            }
    }

    suspend fun latestCompletedPlanned(
        dayId: Long,
        exerciseId: Long,
        occurrenceIndex: Int = 0
    ): PlannedExercise? {
        val workoutId = workoutDao.getLastCompletedWorkoutByDayId(dayId)?.id ?: return null
        return workoutDao.getExercisesForWorkoutDirect(workoutId)
            .filter { it.exerciseId == exerciseId }
            .getOrNull(occurrenceIndex)
    }

    private fun PlannedExercise.carriesNextTarget(): Boolean =
        nextSessionTargetReps != null && nextSessionTargetRpe != null

    fun syncStrategyJson(json: String?, reps: Int?, rpe: Float?): String? {
        if (json.isNullOrBlank() || (reps == null && rpe == null)) return json
        val strategy = ProgressionStrategyParser.parseOrNull(json, this.json) ?: return json
        val updated: ProgressionStrategy = when (strategy) {
            is ProgressionStrategy.RpeAuto -> {
                strategy.copy(
                    targetReps = reps ?: strategy.targetReps,
                    targetRpe = rpe ?: strategy.targetRpe
                )
            }
            is ProgressionStrategy.DoubleProgression -> {
                val updatedTargetRpe = rpe ?: strategy.targetRpe
                if (reps != null) {
                    strategy.copy(
                        minReps = minOf(reps, strategy.minReps),
                        maxReps = maxOf(reps, strategy.maxReps),
                        targetRpe = updatedTargetRpe
                    )
                } else {
                    strategy.copy(targetRpe = updatedTargetRpe)
                }
            }
        }
        return this.json.encodeToString(ProgressionStrategy.serializer(), updated)
    }
}

fun AiExportViewModel.onImportTextChanged(text: String) {
    saveImportDraftText(text)
    _uiState.update { it.copy(importedRawText = text) }
}

fun AiExportViewModel.parseImportedText() {
    val text = _uiState.value.importedRawText
    if (text.isBlank() || _uiState.value.isImporting || _uiState.value.isAnalyzing) return

    _uiState.update { it.copy(isAnalyzing = true) }
    viewModelScope.launch(defaultDispatcher) {
        try {
            val result = patchHandler.parsePatch(text)
            result.onSuccess { validated ->
                _uiState.update {
                    it.copy(
                        parsedPatch = validated,
                        selectedActionIds = validated.actions.map { a -> a.id }.toSet()
                    )
                }
            }.onFailure {
                _events.trySend(ExportEvent.ShowInfo("No valid JSON patch found in text."))
            }
        } finally {
            _uiState.update { it.copy(isAnalyzing = false) }
        }
    }
}

fun AiExportViewModel.toggleActionSelected(actionId: String) {
    _uiState.update { current ->
        val newSelection = if (actionId in current.selectedActionIds) {
            current.selectedActionIds - actionId
        } else {
            current.selectedActionIds + actionId
        }
        current.copy(selectedActionIds = newSelection)
    }
}

fun AiExportViewModel.applySelectedActions() {
    val state = _uiState.value
    if (state.isImporting || state.isAnalyzing) return
    val patch = state.parsedPatch ?: return
    val actionsToApply = patch.actions.filter { it.id in state.selectedActionIds }
    if (actionsToApply.isEmpty()) return

    _uiState.update { it.copy(isImporting = true) }
    viewModelScope.launch(ioDispatcher) {
        try {
            val undo = patchHandler.applyActions(actionsToApply)
            lastImportUndo = undo
            patchHandler.saveImportUndo(undo)
            saveImportDraftText("")
            _uiState.update {
                it.copy(
                    importConfirmation = importConfirmationText(actionsToApply.size),
                    isImporting = false,
                    parsedPatch = null,
                    importedRawText = "",
                    selectedActionIds = emptySet()
                )
            }
            val currentRange = _uiState.value.config.dateRange ?: getDefaultDateRange()
            loadData(currentRange, isUserInitiated = false)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("AiExport", "Failed applying actions", e)
            _uiState.update { it.copy(isImporting = false, errorMessage = "Failed to apply adjustments: ${e.message}") }
        }
    }
}

fun AiExportViewModel.dismissImportConfirmation() {
    if (_uiState.value.isImporting) return
    viewModelScope.launch(ioDispatcher) { clearImportUndo() }
}

internal suspend fun AiExportViewModel.clearImportUndo() {
    lastImportUndo = null
    _uiState.update { it.copy(importConfirmation = null) }
    patchHandler.clearImportUndo()
}

internal suspend fun AiExportViewModel.restoreStoredImportUndo() {
    if (lastImportUndo != null) return
    val undo = patchHandler.restoreStoredImportUndo() ?: return
    lastImportUndo = undo
    _uiState.update { it.copy(importConfirmation = importConfirmationText(undo.appliedCount)) }
}

fun AiExportViewModel.undoLastImport() {
    val state = _uiState.value
    if (state.isImporting || state.isAnalyzing) return
    val undo = lastImportUndo ?: return
    lastImportUndo = null
    _uiState.update { it.copy(isImporting = true) }
    viewModelScope.launch(ioDispatcher) {
        var undone = false
        try {
            patchHandler.undoImport(undo)
            undone = true
            clearImportUndo()
            _events.trySend(ExportEvent.ShowInfo("Import undone"))
            val currentRange = _uiState.value.config.dateRange ?: getDefaultDateRange()
            loadData(currentRange, isUserInitiated = false)
        } catch (e: CancellationException) {
            if (!undone) lastImportUndo = undo
            throw e
        } catch (e: Exception) {
            if (!undone) lastImportUndo = undo
            Log.e("AiExport", "Failed undoing import", e)
            _uiState.update { it.copy(errorMessage = "Failed to undo import: ${e.message}") }
        } finally {
            _uiState.update { it.copy(isImporting = false) }
        }
    }
}

fun AiExportViewModel.syncStrategyJson(json: String?, reps: Int?, rpe: Float?): String? =
    patchHandler.syncStrategyJson(json, reps, rpe)
