package com.example.mymenuapp.ui.screens.training.log

import kotlinx.coroutines.CoroutineScope
import android.util.Log
import com.example.mymenuapp.data.local.ExerciseOrderUpdate
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CompletableDeferred
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.cancellation.CancellationException

private const val TAG = "IronLog"

private data class InPlaceSwapUndo(
    val originalPlannedExercise: PlannedExercise,
    val removedSets: List<SetInput>
)

internal class WorkoutSessionExercises(
    private val state: MutableStateFlow<WorkoutSessionState>,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
    private val loggingRepository: LoggingRepository,
    private val exerciseRepository: ExerciseRepository,
    private val trainingProgramRepository: TrainingProgramRepository,
    private val pageLoader: WorkoutPageLoader,
    private val reorderChannel: Channel<Pair<LocalDate, List<ExerciseOrderUpdate>>>,
    private val dbSyncError: Channel<String>,
    private val swapUndoEvent: Channel<SwapUndoPayload>,
    private val nextTempId: () -> Long,
    private val pages: WorkoutSessionPages,
    private val resolvedBackoffIds: ConcurrentHashMap<BackoffKey, CompletableDeferred<Long>>,
) {
    private val caches: PageSupportCaches get() = pageLoader.caches

    // Samme kilde som loadExercisesForPicker: skifter kun den ene, viser en søgning andre
    // data end en tom søgning. Debounced: arket emitterer pr. tast, og kilden er et fuldt
    // DB-JOIN, så kun den sidste søgning må ramme den — den forrige cancels med sit job.
    private val inPlaceSwapUndos = mutableMapOf<Long, InPlaceSwapUndo>()
    private val deletedExercisesQueue = ArrayDeque<Pair<Long, LocalDate>>()
    private var pickerSearchJob: Job? = null

    fun addExercisesToWorkout(exerciseIds: List<Long>, date: LocalDate) {
        scope.launch {
            val missingIds = caches.missingTemplateIds(exerciseIds).toSet()
            if (missingIds.isNotEmpty()) {
                val fetched = withContext(ioDispatcher) {
                    exerciseRepository.getExercisesByIds(missingIds).associateBy { it.id }
                }
                caches.putTemplates(fetched)
            }
            val workoutId = try {
                loggingRepository.createBlankSession(date)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to create session", e); return@launch
            }
            val histories = withContext(ioDispatcher) {
                loggingRepository.getExercisesHistory(exerciseIds, date)
            }
            val personalRecords = withContext(ioDispatcher) {
                loggingRepository.getPersonalRecordsForExercises(exerciseIds, excludeWorkoutId = workoutId)
            }
            val currentPage = state.value.pageCache[date] ?: WorkoutPageState.empty(date)
            val existingCount = currentPage.exercises.size
            val tempItems = exerciseIds.mapIndexed { index, templateId ->
                val tempExId = nextTempId()
                val template = caches.template(templateId) ?: Exercise(
                    id = templateId, name = "Loading...", primaryMuscles = persistentListOf()
                )
                val tempSets = listOf(
                    SetInput(
                        id = nextTempId(),
                        plannedExerciseId = tempExId,
                        setNumber = 1,
                        weight = 0.0,
                        reps = 8,
                        rpe = 8.0f,
                        volume = 0.0,
                        estimated1RM = 0.0,
                        isCompleted = false
                    )
                )
                val clientId = java.util.UUID.randomUUID().toString()
                caches.assignClientId(tempExId, clientId)
                val history = histories[templateId].orEmpty()
                val pr = personalRecords[templateId] ?: 0.0
                ExerciseWithSets(
                    clientId = clientId,
                    exercise = PlannedExercise(
                        id = tempExId,
                        workoutId = workoutId,
                        exerciseId = templateId,
                        order = existingCount + index,
                        targetSets = 1,
                        targetReps = 8,
                        targetRpe = 8.0f
                    ),
                    template = template,
                    sets = tempSets.toImmutableList(),
                    history = history.toImmutableList(),
                    historicalBest1RM = pr,
                    targetDisplay = null
                )
            }
            val newWorkout = PlannedWorkout(
                id = workoutId,
                scheduledDate = date,
                programId = state.value.activeProgramPeriodization?.programId ?: 0L,
                dayId = 0L,
                dayType = null
            )
            tempItems.flatMap { it.sets }.forEach { set ->
                resolvedBackoffIds[BackoffKey(date, set.id)] = CompletableDeferred()
            }
            state.update { state ->
                val page = state.pageCache[date] ?: return@update state
                val updatedExercises = page.exercises + tempItems
                val persistentCache = state.pageCache as PersistentMap<LocalDate, WorkoutPageState>
                state.copy(
                    pageCache = persistentCache.put(
                        date, page.copy(
                            exercises = updatedExercises.toImmutableList(),
                            isLoading = false,
                            hasWorkout = true,
                            workout = page.workout ?: newWorkout
                        )
                    )
                )
            }

            val batchInput = tempItems.map { tempItem ->
                // A scratch row has no progression; inventing RpeAuto 8@8 printed a plan nobody chose.
                val dbExercise =
                    tempItem.exercise.copy(id = 0L)
                val dbSets = listOf(
                    SetInput(
                        id = 0L,
                        plannedExerciseId = 0L,
                        setNumber = 1,
                        weight = 0.0,
                        reps = 8,
                        rpe = 8.0f,
                        volume = 0.0,
                        estimated1RM = 0.0,
                        isCompleted = false
                    )
                )
                dbExercise to dbSets
            }
            try {
                val results = loggingRepository.insertExerciseBatch(batchInput)
                results.forEachIndexed { index, result ->
                    val tempItem = tempItems[index]
                    result.setIdMap.forEach { (setNum, realId) ->
                        val tempSet = tempItem.sets.find { it.setNumber == setNum }
                        if (tempSet != null) {
                            resolvedBackoffIds[BackoffKey(date, tempSet.id)]?.complete(realId)
                        }
                    }
                }

                // Byg alle clientId-opdateringer og patches først
                val patches = results.mapIndexed { index, result ->
                    val tempItem = tempItems[index]
                    val clientId = caches.releaseClientId(tempItem.exercise.id)
                        ?: java.util.UUID.randomUUID().toString()
                    caches.assignClientId(result.plannedExerciseId, clientId)
                    tempItem.exercise.id to result
                }

                // Én samlet state update
                state.update { current ->
                    val page = current.pageCache[date] ?: return@update current
                    val patched = page.exercises.map { ex ->
                        val patch = patches.find { it.first == ex.exercise.id }
                        if (patch != null) {
                            val (_, result) = patch
                            val mergedSets = ex.sets.map { set ->
                                if (result.setIdMap.containsKey(set.setNumber)) set.copy(
                                    id = result.setIdMap[set.setNumber] ?: set.id,
                                    plannedExerciseId = result.plannedExerciseId
                                ) else set
                            }
                            ex.copy(
                                exercise = ex.exercise.copy(id = result.plannedExerciseId),
                                sets = mergedSets.toImmutableList()
                            )
                        } else ex
                    }
                    val persistentCache =
                        current.pageCache as PersistentMap<LocalDate, WorkoutPageState>
                    current.copy(
                        pageCache = persistentCache.put(
                            date, page.copy(exercises = patched.toImmutableList())
                        )
                    )

                }
                val catchUpUpdates =
                    state.value.pageCache[date]?.exercises?.mapIndexed { idx, item ->
                        ExerciseOrderUpdate(
                            id = item.exercise.id, newOrder = idx
                        )
                    }?.filter { it.id > 0 }
                if (!catchUpUpdates.isNullOrEmpty()) {
                    scope.launch {
                        try {
                            loggingRepository.updateExerciseOrders(catchUpUpdates)
                        } catch (e: Exception) {
                            Log.e(TAG, "Catch-up reorder failed", e)
                        }
                    }
                }
            } catch (e: Exception) {
                tempItems.flatMap { it.sets }.forEach { set ->
                    resolvedBackoffIds.remove(BackoffKey(date, set.id))?.cancel()
                }
                Log.e(TAG, "addExercisesToWorkout batch persistence failed", e)
                state.update { current ->
                    val page = current.pageCache[date] ?: return@update current
                    val persistentCache =
                        current.pageCache as PersistentMap<LocalDate, WorkoutPageState>
                    current.copy(
                        pageCache = persistentCache.put(
                            date,
                        page.copy(exercises = page.exercises.filter { it.exercise.id >= 0 }
                            .toImmutableList())))
                }
                pages.invalidateCache(date)
            } finally {
                tempItems.forEach { caches.releaseClientId(it.exercise.id) }
            }
        }
    }

    // Præstationsdata frem for bare Exercise: swap-arket viser "Last: …" på hver række.
    // `getAllExercisesWithPerformance()` er suspend og ét-shot, men begge indlæsningsveje
    // tog i forvejen `.first()` på `allExercises`, så ingen reaktivitet mistes.
    fun loadExercisesForPicker() {
        scope.launch {
            val all = exerciseRepository.getAllExercisesWithPerformance()
            val grouped = all.groupBy { it.exercise.primaryMuscles.firstOrNull() ?: MuscleGroup.CORE }
                .mapValues { it.value.toImmutableList() }.toImmutableMap()
            state.update { it.copy(exercisePickerResults = grouped) }
        }
    }

    fun reorderExercises(exercises: List<ExerciseWithSets>, date: LocalDate) {
        state.update { s ->
            val page = s.pageCache[date] ?: return@update s
            val persistentCache = s.pageCache as PersistentMap<LocalDate, WorkoutPageState>
            s.copy(
                pageCache = persistentCache.put(
                    date, page.copy(exercises = exercises.toImmutableList())
                )
            )
        }
        val updates = exercises.mapIndexed { index, item ->
            ExerciseOrderUpdate(
                id = item.exercise.id, newOrder = index
            )
        }.filter { it.id > 0 }
        if (updates.isNotEmpty()) reorderChannel.trySend(date to updates)
    }

    fun filterExercisePicker(query: String) {
        pickerSearchJob?.cancel()
        pickerSearchJob = scope.launch(ioDispatcher) {
            delay(250)
            exerciseRepository.getAllExercisesWithPerformance().let { all ->
                val q = query.trim()
                val filtered = if (q.isBlank()) all else all.filter { meta ->
                    val ex = meta.exercise
                    ex.name.contains(q, ignoreCase = true) ||
                            ex.brand?.contains(q, ignoreCase = true) == true ||
                            ex.equipment?.name?.contains(q, ignoreCase = true) == true ||
                            ex.primaryMuscles.any { it.name.contains(q, ignoreCase = true) }
                }
                val grouped =
                    filtered
                        .flatMap { meta ->
                            val muscles = meta.exercise.primaryMuscles
                                .ifEmpty { listOf(MuscleGroup.CORE) }
                            muscles.distinct().map { muscle -> muscle to meta }
                        }
                        .groupBy({ it.first }, { it.second })
                        .mapValues { it.value.toImmutableList() }
                        .toImmutableMap()
                state.update {
                    it.copy(
                        exercisePickerQuery = query, exercisePickerResults = grouped
                    )
                }
            }
        }
    }

    fun toggleExercisePicker(id: Long) {
        state.update {
            val currentSet = it.exercisePickerSelected as PersistentSet<Long>
            val newSet = if (id in currentSet) currentSet.remove(id) else currentSet.add(id)
            it.copy(exercisePickerSelected = newSet)
        }
    }

    fun selectSingleExercisePicker(id: Long) {
        state.update { it.copy(exercisePickerSelected = persistentSetOf(id)) }
    }

    fun buildSessionFromScratch(date: LocalDate) {
        scope.launch {
            val selectedIds = state.value.exercisePickerSelected.toList()
            if (selectedIds.isEmpty()) return@launch
            try {
                val batch = selectedIds.mapIndexed { index, exerciseId ->
                    val exercise = PlannedExercise(
                        workoutId = 0L,
                        exerciseId = exerciseId,
                        order = index,
                        targetSets = 1,
                        targetReps = 8,
                        targetRpe = 8.0f,
                        targetWeight = null,
                        notes = ""
                    )
                    val sets = listOf(
                        SetInput(
                            plannedExerciseId = 0L,
                            setNumber = 1,
                            weight = 0.0,
                            reps = 8,
                            rpe = 8.0f,
                            volume = 0.0,
                            estimated1RM = 0.0,
                            isCompleted = false
                        )
                    )
                    exercise to sets
                }
                loggingRepository.createSessionFromScratch(date, batch)

                pages.invalidateCache(date)
            } catch (e: Exception) {
                Log.e(TAG, "Error building session from scratch", e)
                state.update { it.copy(errorMessage = "Failed to create session: ${e.localizedMessage}") }
            } finally {
                state.update { it.copy(exercisePickerSelected = persistentSetOf()) }
            }
        }
    }

    fun confirmSwapFromLibrary(plannedExerciseId: Long, newTemplateId: Long, date: LocalDate) {
        scope.launch {
            val newTemplate = caches.template(newTemplateId)
                ?: withContext(ioDispatcher) { trainingProgramRepository.getExercise(newTemplateId) }
            if (newTemplate == null) {
                Log.e(
                    TAG, "confirmSwapFromLibrary: template $newTemplateId not found"
                ); return@launch
            }
            val oldEx = state.value.pageCache[date]?.exercises?.firstOrNull { it.exercise.id == plannedExerciseId }
            val oldTargetSets = oldEx?.exercise?.targetSets ?: 1
            val oldSets = oldEx?.sets.orEmpty()
            try {
                val swap = withContext(ioDispatcher) {
                    loggingRepository.swapKeepingLogged(plannedExerciseId, newTemplateId)
                }
                val newSetIds = swap.setIds
                if (swap.newPlannedExerciseId != null) {
                    // Logged sets stay on the old row; the new lift is a new row, so reload the page.
                    caches.putTemplate(newTemplateId, newTemplate)
                    caches.clearPersonalRecords()
                    state.update { s ->
                        val pruned = (s.pageCache as PersistentMap<LocalDate, WorkoutPageState>)
                            .filterKeys { it == date }.toPersistentMap()
                        s.copy(pageCache = pruned)
                    }
                    pages.invalidateCache(date)
                    swapUndoEvent.trySend(
                        SwapUndoPayload(
                            date, plannedExerciseId, swap.newPlannedExerciseId,
                            swap.removedSets, swap.originalTargetSets
                        )
                    )
                    return@launch
                }

                // The new lift has its own history and record; the old row's cache would be wrong.
                val workoutId = state.value.pageCache[date]?.workout?.id
                caches.clearPersonalRecords()
                val history = withContext(ioDispatcher) {
                    loggingRepository.getExercisesHistory(listOf(newTemplateId), date)[newTemplateId]
                        .orEmpty()
                }
                val historicalBest = workoutId?.let { id ->
                    withContext(ioDispatcher) {
                        loggingRepository.getPersonalRecordsForExercises(
                            listOf(newTemplateId), excludeWorkoutId = id
                        )[newTemplateId]
                    }
                } ?: 0.0

                state.update { s ->
                    val page = s.pageCache[date] ?: return@update s
                    val updatedExercises = page.exercises.map { ex ->
                        if (ex.exercise.id == plannedExerciseId) {
                            val swappedSets = newSetIds.mapIndexed { index, realId ->
                                SetInput(
                                    id = realId,
                                    plannedExerciseId = plannedExerciseId,
                                    setNumber = index + 1,
                                    weight = 0.0,
                                    // The slot's prescription stays; only the lift changed.
                                    reps = ex.exercise.targetReps,
                                    rpe = ex.exercise.targetRpe,
                                    volume = 0.0,
                                    estimated1RM = 0.0,
                                    isCompleted = false,
                                    isAutoGenerated = false
                                )
                            }.toImmutableList()

                            ex.copy(
                                template = newTemplate,
                                exercise = ex.exercise.copy(
                                    exerciseId = newTemplateId,
                                    targetWeight = null,
                                    nextSessionTargetWeight = null,
                                    nextSessionTargetReps = null,
                                    nextSessionTargetRpe = null,
                                    consecutiveFailures = 0
                                ),
                                sets = swappedSets,
                                history = history.toImmutableList(),
                                targetDisplay = null,
                                suggestedWeight = null,
                                isPrInSession = false,
                                historicalBest1RM = historicalBest
                            )
                        } else ex
                    }
                    val persistentCache = (s.pageCache as PersistentMap<LocalDate, WorkoutPageState>)
                        .filterKeys { it == date }.toPersistentMap()
                    s.copy(
                        pageCache = persistentCache.put(
                            date, page.copy(exercises = updatedExercises.toImmutableList())
                        )
                    )
                }
                caches.putTemplate(newTemplateId, newTemplate)
                if (oldEx != null) {
                    inPlaceSwapUndos[plannedExerciseId] = InPlaceSwapUndo(
                        originalPlannedExercise = oldEx.exercise,
                        removedSets = oldSets
                    )
                }
                swapUndoEvent.trySend(
                    SwapUndoPayload(
                        date = date,
                        originalPlannedExerciseId = plannedExerciseId,
                        newPlannedExerciseId = plannedExerciseId,
                        removedSets = oldSets,
                        originalTargetSets = oldTargetSets
                    )
                )
            } catch (e: Exception) {
                Log.e(TAG, "confirmSwapFromLibrary DB sync failed", e)
                pages.invalidateCache(date); state.update { it.copy(errorMessage = "Swap failed: ${e.localizedMessage}") }
            }
        }
    }

    fun undoSwap(payload: SwapUndoPayload) {
        scope.launch {
            try {
                if (payload.originalPlannedExerciseId == payload.newPlannedExerciseId) {
                    val inPlace = inPlaceSwapUndos.remove(payload.originalPlannedExerciseId)
                    if (inPlace != null) {
                        val newSetIds = withContext(ioDispatcher) {
                            loggingRepository.restoreInPlaceSwappedExercise(
                                inPlace.originalPlannedExercise
                            )
                        }
                        if (inPlace.removedSets.isNotEmpty()) {
                            withContext(ioDispatcher) {
                                newSetIds.forEach { loggingRepository.deleteSet(it) }
                                inPlace.removedSets.forEach { loggingRepository.restoreSet(it) }
                            }
                        }
                    }
                } else {
                    loggingRepository.undoSwapKeepingLogged(
                        payload.originalPlannedExerciseId, payload.newPlannedExerciseId,
                        payload.removedSets, payload.originalTargetSets
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "undoSwap failed", e)
                dbSyncError.trySend("Undo failed — the swap stands")
            }
            pages.invalidateCache(payload.date)
        }
    }

    fun deleteExercise(plannedExerciseId: Long, date: LocalDate) {
        deletedExercisesQueue.addLast(plannedExerciseId to date)
        state.update { s ->
            val page = s.pageCache[date]
            val newCache = if (page != null) {
                val updated = page.exercises.filter { it.exercise.id != plannedExerciseId }
                val persistentCache = (s.pageCache as PersistentMap<LocalDate, WorkoutPageState>)
                    .filterKeys { it == date }.toPersistentMap()
                persistentCache.put(date, page.copy(exercises = updated.toImmutableList()))
            } else s.pageCache
            s.copy(
                pageCache = newCache,
                deletedExerciseId = plannedExerciseId,
                deletedDate = date,
                showUndoSnackbar = true
            )
        }
        scope.launch {
            try {
                loggingRepository.deleteExercise(plannedExerciseId)
                pages.invalidateCache(date)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error deleting exercise", e)
                deletedExercisesQueue.remove(plannedExerciseId to date)
                val next = deletedExercisesQueue.lastOrNull()
                dbSyncError.trySend("Exercise not deleted — try again")
                state.update {
                    if (it.deletedExerciseId == plannedExerciseId || next == null) {
                        it.copy(
                            deletedExerciseId = next?.first,
                            deletedDate = next?.second,
                            showUndoSnackbar = next != null
                        )
                    } else it
                }
                pages.invalidateCache(date)
            }
        }
    }

    fun dismissUndoSnackbar() {
        deletedExercisesQueue.removeFirstOrNull()
        val next = deletedExercisesQueue.lastOrNull()
        state.update {
            it.copy(
                showUndoSnackbar = next != null,
                deletedExerciseId = next?.first,
                deletedDate = next?.second
            )
        }
    }

    fun undoDeleteExercise(exerciseId: Long? = null, targetDate: LocalDate? = null) {
        scope.launch {
            val popped = if (exerciseId != null) {
                val resolvedDate = targetDate ?: state.value.deletedDate ?: return@launch
                deletedExercisesQueue.remove(exerciseId to resolvedDate)
                exerciseId to resolvedDate
            } else {
                deletedExercisesQueue.removeFirstOrNull()
                    ?: (state.value.deletedExerciseId to state.value.deletedDate)
                        .takeIf { it.first != null && it.second != null }
                        ?.let { it.first!! to it.second!! }
                    ?: return@launch
            }
            val (toRestoreId, date) = popped
            val next = deletedExercisesQueue.lastOrNull()
            try {
                loggingRepository.restoreExercise(toRestoreId)
                state.update {
                    if (it.deletedExerciseId == toRestoreId || next == null) {
                        it.copy(
                            deletedExerciseId = next?.first,
                            deletedDate = next?.second,
                            showUndoSnackbar = next != null
                        )
                    } else it
                }
                pages.invalidateCache(date)
            } catch (e: Exception) {
                Log.e(TAG, "Error restoring exercise", e)
                dbSyncError.trySend("Undo failed — the exercise is still deleted")
                state.update {
                    if (it.deletedExerciseId == toRestoreId || next == null) {
                        it.copy(
                            deletedExerciseId = next?.first,
                            deletedDate = next?.second,
                            showUndoSnackbar = next != null
                        )
                    } else it
                }
                pages.invalidateCache(date)
            }
        }
    }
}
