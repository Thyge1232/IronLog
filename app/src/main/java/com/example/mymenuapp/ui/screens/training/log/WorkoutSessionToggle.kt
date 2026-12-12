package com.example.mymenuapp.ui.screens.training.log

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.TimerManager
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.WorkoutSetCompletionCoordinator
import com.example.mymenuapp.services.WorkoutTimerService
import com.example.mymenuapp.ui.widgets.NextWorkoutWidget
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.cancellation.CancellationException

private const val TAG = "IronLog"

internal class WorkoutSessionToggle(
    private val state: MutableStateFlow<WorkoutSessionState>,
    private val activeInput: MutableStateFlow<ActiveInputTarget?>,
    private val activeFocusTarget: MutableStateFlow<FocusTarget?>,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
    private val userPrefsRepository: UserPreferencesRepository,
    private val loggingRepository: LoggingRepository,
    private val timerManager: TimerManager,
    private val context: Context,
    private val toggleMutex: Mutex,
    private val toggleDbChannel: Channel<suspend () -> Unit>,
    private val resolvedBackoffIds: ConcurrentHashMap<BackoffKey, CompletableDeferred<Long>>,
    private val pendingBackoffDeletes: MutableSet<BackoffKey>,
    private val invalidateCache: (LocalDate) -> Unit,
    private val dbSyncError: Channel<String>,
    private val sets: WorkoutSessionSets,
    private val startRestTimer: (Int) -> Unit,
    private val startExerciseRestTimer: (Int) -> Unit = startRestTimer,
    private val timeSource: TimeSource,
    private val nextTempId: (() -> Long)? = null,
    private val evictOtherPagesAndResetPrCache: (LocalDate) -> Unit = {},
    private val exerciseRestSeconds: StateFlow<Map<Long, Int>>? = null,
    private val loadedExerciseRestIds: Set<Long>? = null,
    private val allExerciseRestLoaded: (() -> Boolean)? = null,
    private val coordinator: WorkoutSetCompletionCoordinator? = null,
    private val onNextSetIdsResolved: (LocalDate) -> Unit = {},
) {

    fun stopRestTimer() {
        timerManager.stopTimer()
        // A refused stopService must never turn a successful set write into a failure.
        runCatching { context.stopService(Intent(context, WorkoutTimerService::class.java)) }
            .onFailure { Log.w(TAG, "Stopping the timer service failed", it) }
    }

    internal suspend fun drainToggleDbChannel() {
        val barrier = CompletableDeferred<Unit>()
        toggleDbChannel.send { barrier.complete(Unit) }
        try {
            kotlinx.coroutines.withTimeout(30_000L) {
                barrier.await()
            }
        } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
            Log.e(TAG, "drainToggleDbChannel timed out after 30s. Data integrity at risk.", e)
            // Thrown, not logged: finishWorkout's catch is what shows the lifter a message.
            throw IllegalStateException("Pending DB operations did not drain within 30s", e)
        }
    }

    fun toggleSetCompleted(setId: Long, isCompleted: Boolean, date: LocalDate) {
        scope.launch {
            var backoffsToPersist: List<SetInput> = emptyList()
            var backoffsToRemove: List<Long> = emptyList()
            var toggledSet: SetInput? = null
            var exerciseId: Long = 0L
            var shouldStartTimer = false
            var shouldStopTimer = false
            var timerDuration = 0
            var timerTemplateId: Long? = null
            var startTimerChangedTo: Long? = null
            var prAffected = false
            toggleMutex.withLock {
                try {
                    val currentState = state.value
                    // `return@launch`, not `return@withLock`: a toggle is all or nothing. Without the page
                    // the set id cannot be verified, and half-applying skipped the session start time.
                    val page = currentState.pageCache[date] ?: return@launch
                    val mutation = computeToggleMutationFor(
                        page = page,
                        setId = setId,
                        isCompleted = isCompleted,
                        activeFocusTarget = activeFocusTarget.value,
                        now = timeSource.wallClockMs(),
                        nextTempId = nextTempId,
                        findNextTarget = ::findNextTarget,
                    )
                    if (mutation.rejectedZeroWeight) {
                        dbSyncError.trySend("Enter a weight before logging the set")
                        return@launch
                    }
                    toggledSet = mutation.exercises.flatMap { it.sets }.find { it.id == setId }
                    val hasCompletedSetsAfterToggle =
                        mutation.exercises.flatMap { it.sets }.any { it.isCompleted }
                    // Before the state update: observeFocusSeed would otherwise see the new page with the old target.
                    activeFocusTarget.value = mutation.focusTarget
                    state.update { state ->
                        val freshPage = state.pageCache[date] ?: return@update state
                        val newSessionStartTime = WorkoutSetCompletionCoordinator.resolveSessionStartTime(
                            isFirstComplete = mutation.isFirstComplete,
                            isCompleted = isCompleted,
                            hasCompletedSetsAfterToggle = hasCompletedSetsAfterToggle,
                            isWorkoutCompleted = freshPage.workout?.isCompleted == true,
                            currentSessionStartTime = state.sessionStartTime,
                            now = timeSource.wallClockMs()
                        )
                        if (newSessionStartTime != state.sessionStartTime) {
                            startTimerChangedTo = newSessionStartTime
                        }

                        val hadPr = freshPage.exercises.find { ex -> ex.sets.any { s -> s.id == setId } }?.isPrInSession == true
                        val hasPr = mutation.exercises.find { ex -> ex.sets.any { s -> s.id == setId } }?.isPrInSession == true
                        prAffected = hadPr || hasPr || !isCompleted
                        val baseCache = state.pageCache as PersistentMap<LocalDate, WorkoutPageState>
                        state.copy(
                            pageCache = baseCache.put(
                                date, freshPage.copy(
                                    exercises = mutation.exercises,
                                    totalVolume = mutation.totalVolume
                                )
                            ),
                            sessionStartTime = newSessionStartTime,
                        )
                    }
                    if (prAffected) evictOtherPagesAndResetPrCache(date)
                    // Persisted so a process death mid-session does not lose the start time.
                    if (mutation.isFirstComplete) {
                        val startTimeToSave = state.value.sessionStartTime
                        if (startTimeToSave > 0L) {
                            scope.launch(ioDispatcher) {
                                coordinator?.persistSessionStart(startTimeToSave, date)
                                    ?: userPrefsRepository.saveSessionStart(startTimeToSave, date)
                            }
                        }
                    } else if (!isCompleted && !hasCompletedSetsAfterToggle && startTimerChangedTo == 0L) {
                        scope.launch(ioDispatcher) {
                            coordinator?.clearSessionStart()
                                ?: userPrefsRepository.clearSessionStart()
                        }
                    }


                    if (isCompleted) {
                        // The last logged set ends the session: a rest timer there stacks under the finish bar.
                        if (!mutation.allSetsLogged) {
                            shouldStartTimer = true; timerDuration = state.value.restTimerDuration
                            timerTemplateId = mutation.exercises
                                .firstOrNull { ex -> ex.sets.any { it.id == setId } }?.exercise?.exerciseId
                        }
                    } else if (!hasCompletedSetsAfterToggle) {
                        shouldStopTimer = true
                    }
                    backoffsToPersist = mutation.backoffsToPersist
                    backoffsToRemove = mutation.backoffsToRemove
                    exerciseId = backoffsToPersist.firstOrNull()?.plannedExerciseId ?: 0L
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(
                        TAG, "toggleSetCompleted mutation failed", e
                    ); invalidateCache(date); return@launch
                }
            }
            val capturedRemove = backoffsToRemove
            val capturedPersist = backoffsToPersist
            val capturedExId = exerciseId
            val capturedSet = toggledSet
            toggleDbChannel.trySend {
                try {
                    val deferred = resolvedBackoffIds[BackoffKey(date, setId)]
                    val realSetId = deferred?.await() ?: setId
                    if (realSetId > 0) {
                        if (isCompleted) {
                            capturedSet?.let {
                                loggingRepository.updateSetAtomically(
                                    realSetId, it.weight, it.reps, it.rpe
                                )
                            }
                        }
                        loggingRepository.updateSetCompleted(realSetId, isCompleted)
                    } else if (isCompleted) {
                        val key = BackoffKey(date, setId)
                        val newDeferred = CompletableDeferred<Long>()
                        if (resolvedBackoffIds.putIfAbsent(key, newDeferred) != null) {
                            val existing = resolvedBackoffIds[key]
                            val resolvedId = existing?.await() ?: setId
                            if (resolvedId > 0) {
                                loggingRepository.persistResolvedSetCompleted(resolvedId, capturedSet)
                                activeInput.update { input ->
                                    if (input?.setId == setId) input.copy(setId = resolvedId) else input
                                }
                            }
                        } else {
                            try {
                                val page = state.value.pageCache[date]
                                val exWithSet =
                                    page?.exercises?.find { it.sets.any { s -> s.id == setId } }
                                val targetSet = exWithSet?.sets?.find { it.id == setId } ?: capturedSet
                                val targetExId = exWithSet?.exercise?.id ?: targetSet?.plannedExerciseId
                                if (targetSet != null && targetExId != null && targetExId > 0L) {
                                    val newId = loggingRepository.addSetToExerciseAndReturnId(
                                        targetExId, targetSet.copy(
                                            id = 0L, isCompleted = true
                                        )
                                    )
                                    newDeferred.complete(newId)
                                    if (pendingBackoffDeletes.remove(key)) {
                                        loggingRepository.deleteSet(newId)
                                        resolvedBackoffIds.remove(key)
                                    } else {
                                        state.update { current ->
                                            val p = current.pageCache[date] ?: return@update current
                                            val updatedExercises = p.exercises.map { ex ->
                                                if (ex.exercise.id != targetExId) ex
                                                else ex.copy(
                                                    sets = ex.sets.map { s ->
                                                        if (s.id == setId) s.copy(id = newId) else s
                                                    }.toImmutableList()
                                                )
                                            }.toImmutableList()
                                            val persistentCache =
                                                current.pageCache as PersistentMap<LocalDate, WorkoutPageState>
                                            current.copy(
                                                pageCache = persistentCache.put(
                                                    date, p.copy(exercises = updatedExercises)
                                                )
                                            )
                                        }
                                        activeInput.update { input ->
                                            if (input?.setId == setId) input.copy(setId = newId) else input
                                        }
                                    }
                                } else {
                                    newDeferred.completeExceptionally(IllegalStateException("Target set lost"))
                                    resolvedBackoffIds.remove(key)
                                }
                            } catch (e: Exception) {
                                newDeferred.completeExceptionally(e)
                                resolvedBackoffIds.remove(key)
                                throw e
                            }
                        }
                    }
                    val realIdsToRemove = capturedRemove.mapNotNull { tempId ->
                        if (tempId > 0) tempId else {
                            val key = BackoffKey(date, tempId)
                            val d = resolvedBackoffIds.remove(key)
                            if (d != null) {
                                try {
                                    val resolved = d.await(); if (resolved > 0) resolved else null
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    null
                                }
                            } else {
                                pendingBackoffDeletes.add(key); null
                            }
                        }
                    }
                    realIdsToRemove.forEach { realId ->
                        loggingRepository.deleteSet(realId)
                        sets.forgetResolvedBackoff(realId)
                    }
                    capturedPersist.forEach { tempSet ->
                        pendingBackoffDeletes.remove(BackoffKey(date, tempSet.id))
                    }
                    val idMap = mutableMapOf<Long, Long>()
                    capturedPersist.forEach { tempSet ->
                        val key = BackoffKey(date, tempSet.id)
                        val newDeferred = CompletableDeferred<Long>()

                        // putIfAbsent keeps a second writer from overwriting a live deferred.
                        val existing = resolvedBackoffIds.putIfAbsent(key, newDeferred)

                        if (existing != null) {
                            // Another writer is already materialising this row; follow its id.
                            try {
                                val resolvedId = existing.await()
                                if (resolvedId > 0) {
                                    idMap[tempSet.id] = resolvedId
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Log.e(TAG, "Existing deferred failed in toggleSetCompleted", e)
                            }
                        } else {
                            // We won the putIfAbsent, so this call owns the insert.
                            try {
                                val realId = loggingRepository.addSetToExerciseAndReturnId(
                                    capturedExId, tempSet.copy(id = 0L)
                                )
                                newDeferred.complete(realId)

                                if (pendingBackoffDeletes.remove(key)) {
                                    loggingRepository.deleteSet(realId)
                                    resolvedBackoffIds.remove(key)
                                } else {
                                    idMap[tempSet.id] = realId
                                }
                            } catch (e: Exception) {
                                newDeferred.completeExceptionally(e)
                                resolvedBackoffIds.remove(key)
                                throw e
                            }
                        }
                    }
                    var isOrphan = false
                    if (idMap.isNotEmpty()) {
                        state.update { current ->
                            val p = current.pageCache[date] ?: return@update current
                            val exerciseExists = p.exercises.any { it.exercise.id == capturedExId }
                            if (!exerciseExists) {
                                isOrphan = true; return@update current
                            }
                            val needsUpdate =
                                p.exercises.find { it.exercise.id == capturedExId }?.sets?.any {
                                    idMap.containsKey(it.id)
                                } == true
                            if (!needsUpdate) return@update current
                            val updatedExercises = p.exercises.map { ex ->
                                if (ex.exercise.id == capturedExId) ex.copy(sets = ex.sets.map { set ->
                                    idMap[set.id]?.let { realId ->
                                        set.copy(
                                            id = realId
                                        )
                                    } ?: set
                                }.toImmutableList()) else ex
                            }
                            val persistentCache =
                                current.pageCache as PersistentMap<LocalDate, WorkoutPageState>
                            current.copy(
                                pageCache = persistentCache.put(
                                    date, p.copy(exercises = updatedExercises.toImmutableList())
                                )
                            )
                        }
                    }
                    if (isOrphan && idMap.isNotEmpty()) {
                        idMap.forEach { (tempId, realId) ->
                            resolvedBackoffIds.remove(
                                BackoffKey(
                                    date, tempId
                                )
                            ); loggingRepository.deleteSet(realId)
                        }
                    } else if (idMap.isNotEmpty()) {
                        activeInput.update { input ->
                            if (input != null && idMap.containsKey(input.setId)) input.copy(
                                setId = idMap[input.setId]!!
                            ) else input
                        }
                        if (isCompleted && timerManager.timerState.value.isRunning) {
                            onNextSetIdsResolved(date)
                        }
                    }
                    NextWorkoutWidget.requestUpdate(context)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "DB sync failed in toggleSetCompleted", e)
                    dbSyncError.trySend("Set not saved — try again")
                    invalidateCache(date)
                }
            }
            if (shouldStartTimer) {
                // A length chosen for this exercise wins; it must not overwrite the global default.
                val own = timerTemplateId?.let { templateId ->
                    val cached = exerciseRestSeconds?.value?.get(templateId)
                    if (cached != null) cached
                    else if (allExerciseRestLoaded?.invoke() == true || (loadedExerciseRestIds != null && templateId in loadedExerciseRestIds)) null
                    else userPrefsRepository.getExerciseRestSeconds(templateId).first()
                }
                if (own != null) startExerciseRestTimer(own) else startRestTimer(timerDuration)
            }
            if (shouldStopTimer) stopRestTimer()
        }
    }
}
