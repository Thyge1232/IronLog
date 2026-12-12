package com.example.mymenuapp.ui.screens.training.log

import android.util.Log
import com.example.mymenuapp.data.local.ExerciseOrderUpdate
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.data.models.displayName
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.RotationCalculator
import com.example.mymenuapp.domain.RotationRange
import com.example.mymenuapp.domain.RotationSession
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.volume.RotationFactor
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEmpty
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Enough history behind the viewed day to find its rotation boundary. */
private const val ROTATION_LOOKBACK_DAYS = 90L

private const val TAG = "IronLog"

/** Today's unfinished session also starts or continues a rotation, so its sets land in the right window. */
internal fun withOpenSession(
    completed: List<RotationSession>,
    open: Pair<LocalDate, Long>?,
    days: List<WorkoutDayTemplate>
): List<RotationSession> {
    val (date, dayId) = open ?: return completed
    if (completed.any { it.date == date }) return completed
    val orderIndex = days.firstOrNull { it.id == dayId }?.orderIndex ?: return completed
    return (completed + RotationSession(date, orderIndex)).sortedBy { it.date }
}

@OptIn(ExperimentalCoroutinesApi::class)
internal class WorkoutSessionObservers(
    private val state: MutableStateFlow<WorkoutSessionState>,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
    private val defaultDispatcher: CoroutineDispatcher,
    private val mainDispatcher: CoroutineDispatcher,
    private val timeSource: TimeSource,
    private val today: () -> LocalDate,
    private val refreshToday: () -> Unit,
    private val loggingRepository: LoggingRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    private val trainingProgramRepository: TrainingProgramRepository,
    private val targetRepository: MuscleGroupTargetRepository,
    private val analyticsRepository: AnalyticsRepository,
    private val finish: WorkoutSessionFinish,
    private val pages: WorkoutSessionPages,
    private val toggleDbChannel: Channel<suspend () -> Unit>,
    private val reorderChannel: Channel<Pair<LocalDate, List<ExerciseOrderUpdate>>>,
    private val dbSyncError: Channel<String>,
    private val rotationWindow: MutableStateFlow<RotationRange?>,
    private val muscleStats: MutableStateFlow<Map<MuscleGroup, Int>>,
    private val muscleVolumes: MutableStateFlow<ImmutableList<MuscleVolume>>,
    private val hiddenMuscleGroups: MutableStateFlow<Set<MuscleGroup>>,
    private val reactiveToday: MutableStateFlow<LocalDate>,
    private val onRolloverPageDate: (previousDate: LocalDate, newDate: LocalDate) -> Unit = { _, _ -> },
    private val exerciseRepository: ExerciseRepository? = null,
    private val databaseRestoredEvents: Flow<Unit>? = null,
    private val onDatabaseRestored: () -> Unit = {},
) {
    // Excludes empty training days (BUG-12); falls back to raw days when tests stub only getWorkoutDaysForProgram.
    private fun observeProgramDays(programId: Long): Flow<Pair<List<WorkoutDayTemplate>, Int>> =
        combine(
            trainingProgramRepository.getDaysWithSlotsForProgram(programId).onEmpty { emit(emptyList()) },
            trainingProgramRepository.getWorkoutDaysForProgram(programId).onEmpty { emit(emptyList()) }
        ) { daysWithSlots, rawDays ->
            if (daysWithSlots.isNotEmpty()) {
                daysWithSlots.map { it.day } to daysWithSlots.count { !it.day.isRestDay && it.slots.isNotEmpty() }
            } else {
                rawDays to rawDays.count { !it.isRestDay }
            }
        }

    fun start() {
        scope.launch(ioDispatcher) {
            try {
                for (dbAction in toggleDbChannel) {
                    try {
                        dbAction.invoke()
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        Log.e(TAG, "DB action failed, triggering rollback", e)
                        dbSyncError.trySend("Failed to save changes")
                        withContext(mainDispatcher) {
                            pages.getCurrentVisibleDates().forEach { date ->
                                pages.invalidateCache(date)
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                withContext(NonCancellable) {
                    var pending = toggleDbChannel.tryReceive().getOrNull()
                    while (pending != null) {
                        try {
                            pending.invoke()
                        } catch (e: Exception) {
                            Log.e(TAG, "Drain error", e)
                        }
                        pending = toggleDbChannel.tryReceive().getOrNull()
                    }
                }
                throw e
            }
        }

        // 2. Reorder Channel (NonCancellable drain)
        scope.launch(ioDispatcher) {
            try {
                for ((date, updates) in reorderChannel) {
                    try {
                        val activeIds =
                            state.value.pageCache[date]?.exercises?.map { it.exercise.id }?.toSet()
                                ?: emptySet()
                        val safeUpdates =
                            if (activeIds.isEmpty()) updates else updates.filter { it.id in activeIds }
                        if (safeUpdates.isNotEmpty()) loggingRepository.updateExerciseOrders(
                            safeUpdates
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e(TAG, "Reorder persist failed", e)
                    }
                }
            } catch (e: CancellationException) {
                withContext(NonCancellable) {
                    var pending = reorderChannel.tryReceive().getOrNull()
                    while (pending != null) {
                        try {
                            val (pDate, pUpdates) = pending
                            val activeIds =
                                state.value.pageCache[pDate]?.exercises?.map { it.exercise.id }
                                    ?.toSet() ?: emptySet()
                            val safeUpdates =
                                if (activeIds.isEmpty()) pUpdates else pUpdates.filter { it.id in activeIds }
                            if (safeUpdates.isNotEmpty()) loggingRepository.updateExerciseOrders(
                                safeUpdates
                            )
                        } catch (e: Exception) {
                            Log.e(TAG, "Reorder drain failed", e)
                        }
                        pending = reorderChannel.tryReceive().getOrNull()
                    }
                }
                throw e
            }
        }

        // 3. User Preferences
        scope.launch {
            userPrefsRepository.userPreferencesFlow.catch { e ->
                Log.e(
                    TAG, "UserPrefs flow crashed", e
                )
            }.collect { prefs ->
                // AC3/AC4: the rest length is a setting now, so it arrives from DataStore
                // rather than defaulting to 180 on every process start.
                state.update {
                    it.copy(
                        restTimerDuration = prefs.restTimerSeconds,
                        lastBackupAt = prefs.lastBackupAt,
                        plate25KgEnabled = prefs.plate25KgEnabled,
                        plate125KgEnabled = prefs.plate125KgEnabled
                    )
                }
                hiddenMuscleGroups.value = prefs.hiddenMuscleGroups
            }
        }

        // 3b. Favorite exercise IDs for QuickExercisePickerSheet (AP-16)
        scope.launch {
            userPrefsRepository.getFavoriteExerciseIds()
                .catch { e -> Log.e(TAG, "FavoriteExerciseIds flow crashed", e); emit(emptySet()) }
                .collect { ids ->
                    state.update { it.copy(favoriteExerciseIds = ids.toImmutableSet()) }
                }
        }

        // 3c. Invalidate page & support caches on backup restore (AP-18)
        databaseRestoredEvents?.let { events ->
            scope.launch {
                events.collect {
                    onDatabaseRestored()
                }
            }
        }

        val activeProgramFlow = trainingProgramRepository.getActiveProgramFlow()
            .onEmpty { emit(null) }
            .catch { e ->
                Log.e(TAG, "ActiveProgram flow crashed", e)
                emit(null)
            }
            .flowOn(ioDispatcher)
            .shareIn(scope, SharingStarted.Eagerly, replay = 1)

        val rotationWindowAndStats = MutableStateFlow<Pair<RotationRange?, Map<MuscleGroup, Int>>>(
            rotationWindow.value to muscleStats.value
        )

        // 4. Next Scheduled Day
        scope.launch {
            val nextId = loggingRepository.getNextScheduledDayId()
            state.update { it.copy(nextDayTemplateId = nextId) }
        }

        // 5. Initial Preload (wait for initial program emission so the first page builds with periodization)
        scope.launch {
            pages.preloadCompletedDayTypes()
            state.first { it.programStatusKnown }
            val targetDate = state.value.currentPageDate
            pages.preloadDates(setOf(targetDate))
            delay(300)
            val weekStart = state.value.currentPageDate.with(DayOfWeek.MONDAY)
            val weekDates = (0..6).map { weekStart.plusDays(it.toLong()) }.toSet()
            pages.preloadDates(weekDates)
        }

        // 6. Observe Next Day Template
        finish.observeNextDayTemplate(activeProgramFlow)

        // 6b. Next up preview (exercises, planned sets, target muscles) for Today empty card.
        scope.launch {
            combine(
                activeProgramFlow,
                state.map { it.nextDayTemplateId }.distinctUntilChanged()
            ) { program, nextDayId -> program to nextDayId }
                .distinctUntilChanged()
                .flatMapLatest { (program, nextDayId) ->
                    if (program == null || nextDayId == null) {
                        flowOf(null)
                    } else {
                        trainingProgramRepository.getDaysWithSlotsForProgram(program.id)
                            .onEmpty { emit(emptyList()) }
                            .map { daysWithSlots ->
                                val target = daysWithSlots.firstOrNull { it.day.id == nextDayId }
                                    ?: return@map null
                                val trainingDays =
                                    daysWithSlots.count { !it.day.isRestDay && it.slots.isNotEmpty() }
                                val restDaysInList = daysWithSlots.count { it.day.isRestDay }
                                val rotationDays = RotationCalculator.rotationLength(
                                    trainingDays = trainingDays,
                                    restDaysInList = restDaysInList,
                                    restDaysPerRotation = program.restDaysPerRotation
                                )
                                val sortedSlots = target.slots.sortedBy { it.orderIndex }
                                val exerciseIds = sortedSlots.map { it.exerciseId }.distinct().toSet()
                                val exercisesById = if (exerciseIds.isEmpty() || exerciseRepository == null) {
                                    emptyMap()
                                } else {
                                    exerciseRepository.getExercisesByIds(exerciseIds)
                                        .filter { !it.isDeleted }
                                        .associateBy { it.id }
                                }
                                val previewExercises = sortedSlots.mapNotNull { slot ->
                                    val ex = exercisesById[slot.exerciseId] ?: return@mapNotNull null
                                    NextUpExercisePreview(
                                        name = ex.displayName(),
                                        targetSets = slot.targetSets,
                                        targetReps = slot.targetReps,
                                        primaryMuscles = ex.primaryMuscles.toImmutableList()
                                    )
                                }.toImmutableList()
                                val targetMuscles = previewExercises
                                    .flatMap { it.primaryMuscles }
                                    .distinct()
                                    .sortedBy { it.ordinal }
                                    .toImmutableList()
                                NextUpPreview(
                                    dayId = target.day.id,
                                    dayName = target.day.name,
                                    rotationDays = rotationDays,
                                    exercises = previewExercises,
                                    targetMuscles = targetMuscles
                                )
                            }
                    }
                }
                .flowOn(ioDispatcher)
                .catch { e ->
                    Log.e(TAG, "NextUpPreview flow crashed", e)
                    emit(null)
                }
                .collect { preview ->
                    state.update { it.copy(nextUpPreview = preview) }
                }
        }

        // 7. Muscle Group Target Baselines
        scope.launch {
            targetRepository.getAllTargetsFlow()
                .catch { e -> Log.e(TAG, "Targets flow crashed", e); emit(emptyMap()) }
                .collect { baselineMap ->
                    state.update {
                        it.copy(muscleGroupTargetBaselines = baselineMap.toImmutableMap())
                    }
                }
        }

        // 8. Session Start Time (Process Death Recovery)
        scope.launch {
            userPrefsRepository.getSessionStart().first()?.let { (time, date) ->
                val sixHoursInMs = 6 * 60 * 60 * 1000L
                if (timeSource.wallClockMs() - time < sixHoursInMs &&
                    date >= today().minusDays(1)
                ) {
                    state.update { it.copy(sessionStartTime = time) }
                } else {
                    userPrefsRepository.clearSessionStart()
                }
            }
        }

        // 10. Muscle volume windowed on the ROTATION containing the viewed day, not the calendar week. See RotationCalculator.
        scope.launch {
            combine(
                state.map { it.currentPageDate }.distinctUntilChanged(),
                activeProgramFlow
            ) { pageDate, program -> pageDate to program }
                .flatMapLatest { (pageDate, program) ->
                    if (program == null) {
                        // No program means no rotation to speak of; keep the calendar week.
                        val weekStart = pageDate.with(DayOfWeek.MONDAY)
                        analyticsRepository.getMuscleVolume(weekStart, weekStart.plusDays(6))
                            .map { statsList ->
                                null to statsList.associateBy({ it.muscleGroup }, { it.hardSets })
                            }
                    } else {
                        combine(
                            observeProgramDays(program.id),
                            analyticsRepository.getCompletedSessionDays(
                                programId = program.id,
                                since = pageDate.minusDays(ROTATION_LOOKBACK_DAYS)
                            ),
                            state.map { st ->
                                val currentToday = reactiveToday.value
                                st.pageCache[currentToday]?.workout
                                    ?.takeIf { !it.isCompleted }
                                    ?.let { it.scheduledDate to it.dayId }
                            }.distinctUntilChanged(),
                            reactiveToday
                        ) { (days, trainingDays), completed, open, currentToday ->
                            val sessions = withOpenSession(completed, open, days)
                            RotationCalculator.windowContaining(
                                sessions = sessions,
                                trainingDays = trainingDays,
                                restDaysPerRotation = program.restDaysPerRotation,
                                restDaysInList = days.count { it.isRestDay },
                                date = pageDate,
                                today = currentToday
                            )
                        }.distinctUntilChanged().flatMapLatest { window ->
                            analyticsRepository.getMuscleVolume(window.start, window.end)
                                .map { statsList ->
                                    window to statsList.associateBy({ it.muscleGroup }, { it.hardSets })
                                }
                        }
                    }
                }
                .flowOn(ioDispatcher)
                .catch { e ->
                    Log.e(TAG, "MuscleVolume flow crashed", e)
                    emit(null to emptyMap())
                }
                .collect { (window, statsMap) ->
                    rotationWindowAndStats.value = window to statsMap
                    rotationWindow.value = window
                    muscleStats.value = statsMap
                }
        }

        // 11. Muscle Volumes (Filtered)
        scope.launch {
            combine(
                rotationWindowAndStats,
                state.map { it.muscleGroupTargetBaselines }.distinctUntilChanged(),
                state.map { it.activeProgramPeriodization }.distinctUntilChanged(),
                hiddenMuscleGroups,
                // R4:UX-003: only the muscles the day actually works. A seeded baseline for all
                // eleven is a target, not volume, and produced 11 cells / 6 rows.
                state.map { st ->
                    st.pageCache[st.currentPageDate]?.let(::musclesWithDayVolume)
                        ?: emptySet()
                }.distinctUntilChanged(),
            ) { (window, statsMap), baselines, periodization, hidden, dayMuscles ->
                val isAuto =
                    periodization?.weekConfig?.volumeMultiplier?.let { it != 1.0f } ?: false
                // The weekly target expressed over this rotation, so the bar compares like with
                // like. Without it an 8-day rotation reads as overtraining on every muscle.
                val rotationDays = window?.lengthDays ?: RotationCalculator.DEFAULT_LENGTH_DAYS
                // A day's muscle with no stats or saved target still gets a row; hidden wins.
                dayMuscles
                    .filter { !hidden.contains(it) }
                    .map { muscle ->
                        val target = com.example.mymenuapp.data.models.computeEffectiveTarget(
                            muscle = muscle,
                            baseline = baselines[muscle],
                            volumeMultiplier = periodization?.weekConfig?.volumeMultiplier,
                            rotationFactor = RotationFactor.of(rotationDays)
                        )
                        MuscleVolume(
                            muscleGroup = muscle,
                            hardSetsDone = statsMap[muscle] ?: 0,
                            weeklyTarget = target,
                            isAutoAdjusted = isAuto
                        )
                    }
                    .sortedBy { it.muscleGroup.ordinal }
                    .toImmutableList()
            }.flowOn(defaultDispatcher).collect { filteredVolumes ->
                muscleVolumes.value = filteredVolumes
            }
        }

        scope.launch {
            activeProgramFlow
                .distinctUntilChanged { old, new ->
                    old?.id == new?.id &&
                        old?.name == new?.name &&
                        old?.blockType == new?.blockType &&
                        old?.currentWeek == new?.currentWeek &&
                        old?.weekInBlock == new?.weekInBlock &&
                        old?.progressionScheme == new?.progressionScheme
                }.collect { program ->
                    val periodization = program?.let {
                        val blockType = BlockType.fromString(it.blockType)
                        ProgramPeriodization(
                            programId = it.id,
                            programName = it.name,
                            blockType = blockType,
                            weekInBlock = it.weekInBlock.coerceIn(1, blockType.maxWeeks),
                            currentWeek = it.currentWeek,
                            progressionScheme = it.progressionScheme ?: "RPE-based"
                        )
                    }
                    state.update { currentState ->
                        currentState.copy(activeProgramPeriodization = periodization, programStatusKnown = true)
                    }
                }
        }


        scope.launch {
            state.filter { it.programStatusKnown }
                .map { it.activeProgramPeriodization }
                .distinctUntilChanged()
                .drop(1)
                .collect {
                    val visibleDates = pages.getCurrentVisibleDates()
                    pages.dropPagesOutside(visibleDates)
                    visibleDates.forEach { date ->
                        if (state.value.pageCache.containsKey(date)) {
                            pages.invalidateCache(date, visibleDates)
                        }
                    }
                }
        }

        // Sessions completed in the current ROTATION ("session X of Y" chip + ADVANCE gate).
        // Same window as the muscle bar; Room's Flow must re-emit on the completion write.
        scope.launch {
            combine(
                state.map { state -> state.activeProgramPeriodization }.distinctUntilChanged(),
                reactiveToday
            ) { periodization, today -> periodization to today }
                .distinctUntilChanged()
                .flatMapLatest { (periodization, today) ->
                    if (periodization == null) {
                        flowOf(0 to 0)
                    } else {
                        combine(
                            activeProgramFlow,
                            observeProgramDays(periodization.programId),
                            analyticsRepository.getCompletedSessionDays(
                                programId = periodization.programId,
                                since = today.minusDays(ROTATION_LOOKBACK_DAYS)
                            )
                        ) { program, (days, trainingDays), sessions ->
                            val window = RotationCalculator.windowContaining(
                                sessions = sessions,
                                trainingDays = trainingDays,
                                // Only trust the rest count when the active program IS the one the
                                // periodization describes; otherwise fall back to "auto".
                                restDaysPerRotation = program
                                    ?.takeIf { it.id == periodization.programId }
                                    ?.restDaysPerRotation ?: -1,
                                restDaysInList = days.count { day -> day.isRestDay },
                                date = today,
                                today = today
                            )
                            val done = sessions.count { session ->
                                session.date >= window.start && session.date <= window.end
                            }
                            done to trainingDays
                        }
                    }
                }
                .catch { e ->
                    Log.e(TAG, "Rotation-session conditioning failed", e)
                    emit(0 to 0)
                }
                .flowOn(defaultDispatcher)
                .collect { (done, total) ->
                    state.update { current ->
                        current.copy(weekSessionsDone = done, weekSessionsTotal = total)
                    }
                }
        }

        // 12. Roll currentPageDate forward when reactiveToday advances and lifter was on previous today.
        scope.launch {
            var previousToday = reactiveToday.value
            reactiveToday.collect { currentToday ->
                val prev = previousToday
                previousToday = currentToday
                if (currentToday != prev && state.value.currentPageDate == prev) {
                    onRolloverPageDate(prev, currentToday)
                    state.update {
                        if (it.currentPageDate == prev) {
                            it.copy(
                                currentPageDate = currentToday,
                                isEditingCompletedSession = false
                            )
                        } else it
                    }
                }
            }
        }

        // 13. Date rollover while foregrounded over midnight (ON_RESUME covers background→foreground).
        //     +500ms buffer + coerceAtLeast(1000) prevent spin on clock skew.
        scope.launch {
            while (isActive) {
                val now = LocalDateTime.ofInstant(
                    Instant.ofEpochMilli(timeSource.wallClockMs()), ZoneId.systemDefault()
                )
                val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay()
                val millis = Duration.between(now, nextMidnight).toMillis().coerceAtLeast(1_000L)
                delay(millis + 500L)
                refreshToday()
            }
        }
    }
}
