package com.example.mymenuapp.ui.screens.training.log

import android.util.Log
import com.example.mymenuapp.data.models.DayLabel
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.ProgramRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.data.repository.WorkoutRepository
import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.HoldReason
import com.example.mymenuapp.domain.LoggedSetData
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.ProgressionStrategyParser
import com.example.mymenuapp.domain.SessionVerdict
import com.example.mymenuapp.domain.TimeSource
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.cancellation.CancellationException

private const val TAG = "IronLog"

/** UX-035: antallet af pas kopi-arket kan tilbyde; arket skal vise grænsen, listen ikke. */
internal const val RecentSessionsLimit = 15

internal class WorkoutSessionFinish(
    private val state: MutableStateFlow<WorkoutSessionState>,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
    private val defaultDispatcher: CoroutineDispatcher,
    private val pageLoader: WorkoutPageLoader,
    private val loggingRepository: LoggingRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    private val workoutRepository: WorkoutRepository,
    private val programRepository: ProgramRepository,
    private val trainingProgramRepository: TrainingProgramRepository,
    private val jsonParser: Json,
    private val toggle: WorkoutSessionToggle,
    private val timeSource: TimeSource,
    private val surveySaveState: MutableStateFlow<SurveySaveState>,
    private val onSessionFinishedSaved: (LocalDate) -> Unit = {},
) {

    private val caches: PageSupportCaches get() = pageLoader.caches
    private val isFinishing = AtomicBoolean(false)

    fun observeNextDayTemplate(
        activeProgramFlow: Flow<ProgramTemplate?> = trainingProgramRepository.getActiveProgramFlow()
    ) {
        scope.launch(ioDispatcher) {
            combine(
                activeProgramFlow,
                loggingRepository.observeLatestCompletedWorkoutId()
            ) { program, _ -> program }
                .catch { e -> Log.e(TAG, "observeNextDayTemplate flow crashed", e) }
                .collect { program ->
                    if (program == null) {
                        state.update { it.copy(nextDayTemplateId = null) }
                        return@collect
                    }
                    try {
                        val nextId = loggingRepository.getNextScheduledDayId()
                        state.update { it.copy(nextDayTemplateId = nextId) }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to resolve next scheduled day", e)
                    }
                }
        }
    }

    fun loadRecentCompletedSessions() {
        scope.launch {
            val sessions = loggingRepository.getRecentCompletedSessions(RecentSessionsLimit)
            val stats = loggingRepository.getSessionStats(sessions.map { it.id })
            state.update {
                it.copy(
                    recentCompletedSessions = sessions.toImmutableList(),
                    recentSessionSummaries = stats.toImmutableMap()
                )
            }
        }
    }

    fun clearRecentCompletedSessions() {
        state.update {
            it.copy(
                recentCompletedSessions = persistentListOf(),
                recentSessionSummaries = persistentMapOf()
            )
        }
    }

    /** Top-bar Finish requests a close; the calendar confirms unfinished sets or finishes directly. */
    fun openSurvey() {
        state.update { it.copy(showSurvey = true) }
    }

    fun closeSurvey() {
        state.update { it.copy(showSurvey = false) }
    }

    fun loadAllTemplateDays() {
        scope.launch(ioDispatcher) {
            try {
                val allPrograms = trainingProgramRepository.getAllPrograms()
                val result = allPrograms.sortedByDescending { it.isActive }.associateWith { program -> // F3: aktivt program først
                    trainingProgramRepository.getWorkoutDaysForProgram(program.id).first()
                        .filter { !it.isRestDay }.toImmutableList()
                }.toImmutableMap()
                state.update { it.copy(availableTemplatesByProgram = result) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "loadAllTemplateDays failed", e)
            }
        }
    }

    fun finishWorkout(
        date: LocalDate,
        sleep: Int?,
        stress: Int?,
        fatigueRating: Float?,
        bodyweightKg: Double? = null
    ) {
        if (!isFinishing.compareAndSet(false, true)) return
        try {
            val job = scope.launch {
                try {
                    toggle.drainToggleDbChannel()
                    val page = state.value.pageCache[date] ?: run {
                        Log.w(TAG, "finishWorkout: no page for $date")
                        markSurveyFailedIfOpen()
                        return@launch
                    }
                    val workout = page.workout ?: run {
                        markSurveyFailedIfOpen()
                        return@launch
                    }
                    // Completed sessions never re-run progression; only post-session survey metrics may be saved.
                    if (workout.isCompleted) {
                        if (state.value.sessionSummary != null && surveySaveState.value != SurveySaveState.SAVING) {
                            surveySaveState.value = SurveySaveState.SAVING
                            surveySaveState.value = if (
                                saveSurveyOnly(
                                    date = date,
                                    sleep = sleep,
                                    stress = stress,
                                    fatigueRating = fatigueRating,
                                    bodyweightKg = bodyweightKg
                                )
                            ) {
                                SurveySaveState.SAVED
                            } else {
                                SurveySaveState.FAILED
                            }
                        }
                        return@launch
                    }
                    val sessionStartTime = state.value.sessionStartTime
                    val periodization = state.value.activeProgramPeriodization

                    val exercisesForSummary: List<ExerciseWithSets>
                    val progressionData: List<Pair<PlannedExercise, List<LoggedSetData>>>

                    if (page.exercises.isEmpty() || page.isLoading) {
                        val dbData = withContext(ioDispatcher) {
                            loggingRepository.getExercisesWithSetsSync(workout.id)
                        }
                        exercisesForSummary = withContext(defaultDispatcher) {
                            dbData.map { rel ->
                                val parsedStrategy =
                                    ProgressionStrategyParser.parseOrNull(rel.exercise.progressionStrategyJson, jsonParser)
                                val parsedPreset =
                                    ProgressionPreset.fromStored(rel.exercise.progressionPreset)
                                val activeStrategy = (parsedStrategy as? ProgressionStrategy.RpeAuto)?.let {
                                    adjustStrategyForBlock(it, periodization, parsedPreset)
                                } ?: parsedStrategy
                                ExerciseWithSets(
                                    clientId = caches.clientIdFor(rel.exercise.id),
                                    exercise = rel.exercise,
                                    template = caches.template(rel.exercise.exerciseId),
                                    sets = rel.sets.toImmutableList(),
                                    historicalBest1RM = caches.personalRecord(
                                        rel.exercise.workoutId, rel.exercise.exerciseId
                                    ),
                                    isPrInSession = false,
                                    progressionStrategy = activeStrategy,
                                    progressionPreset = parsedPreset
                                )
                            }
                        }
                        progressionData = dbData.map { rel ->
                            rel.exercise to rel.sets.map { it.toLoggedSetData() }
                        }
                    } else {
                        exercisesForSummary = page.exercises
                        progressionData = page.exercises.map { ex ->
                            ex.exercise to ex.sets.map { it.toLoggedSetData() }
                        }
                    }

                    // R4:LOGIC-001b: an empty session must not be completed — the survey would claim a
                    // workout that has no logged work. Say why, write nothing.
                    if (exercisesForSummary.none { ex -> ex.sets.any { it.isCompleted } }) {
                        state.update {
                            it.copy(
                                showSurvey = false,
                                errorMessage = "No sets logged — nothing to finish"
                            )
                        }
                        return@launch
                    }

                    val nameByPlannedId = exercisesForSummary
                        .associate { it.exercise.id to (it.template?.name ?: "Unknown") }
                    val exerciseTemplateIds = exercisesForSummary
                        .map { it.exercise.exerciseId }
                        .distinct()

                    val (progress, previousSessionVolume, previousSessionDuration, blockPRs) =
                        withContext(ioDispatcher) {
                            coroutineScope {
                                val progressDef = async {
                                    computeProgressUpdates(
                                        dayId = workout.dayId,
                                        programId = periodization?.programId,
                                        periodization = periodization,
                                        progressionData = progressionData,
                                        nameByPlannedId = nameByPlannedId,
                                        sessionAlreadyCounted = false
                                    )
                                }
                                val prevVolDef = async {
                                    workoutRepository.getPreviousSessionVolume(
                                        dayId = workout.dayId,
                                        beforeDate = workout.scheduledDate
                                    )
                                }
                                val prevDurDef = async {
                                    workoutRepository.getPreviousSessionDuration(
                                        dayId = workout.dayId,
                                        beforeDate = workout.scheduledDate
                                    )
                                }
                                val blockPrsDef = async {
                                    if (periodization != null) {
                                        workoutRepository.getBlockPRsForExercises(
                                            exerciseTemplateIds,
                                            periodization.blockType.name,
                                            excludeWorkoutId = workout.id
                                        )
                                    } else emptyMap()
                                }
                                FinishIoReads(
                                    progress = progressDef.await(),
                                    previousSessionVolume = prevVolDef.await(),
                                    previousSessionDuration = prevDurDef.await(),
                                    blockPRs = blockPrsDef.await()
                                )
                            }
                        }
                    val targetUpdates = progress.targetUpdates
                    val nextSessionTargets = progress.nextSessionTargets

                    val summary = withContext(defaultDispatcher) {
                        AnalyticsCalculator.calculateSessionSummary(
                            exercises = exercisesForSummary,
                            startTimeMillis = sessionStartTime,
                            nowMillis = timeSource.wallClockMs(),
                            previousSessionTonnage = previousSessionVolume,
                            previousSessionDurationMinutes = previousSessionDuration,
                            blockPRs = blockPRs
                        )
                    }

                    loggingRepository.completeWorkoutAndProgressTargets(
                        workoutId = workout.id,
                        sleep = sleep,
                        stress = stress,
                        fatigueRating = fatigueRating,
                        bodyweightKg = bodyweightKg,
                        targetUpdates = targetUpdates,
                        slotUpdates = progress.slotUpdates,
                        durationMinutes = summary.durationMinutes.takeIf { it > 0L },
                        blockType = periodization?.blockType?.name,
                        weekInBlock = periodization?.weekInBlock,
                        sessionStartedAt = summary.sessionStartedAt
                    )

                    // Clear persisted start only after the session write succeeds so a failed save preserves duration.
                    try {
                        userPrefsRepository.clearSessionStart()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Clearing session start failed after workout save", e)
                    }

                    // Saved; a refused service stop must not surface as "Failed to save workout".
                    toggle.stopRestTimer()

                    val lastBodyweightKg = resolveLastBodyweightKg(workout.id)

                    state.update { current ->
                        val p = current.pageCache[date]
                        val updatedBase = if (p != null && p.workout != null) {
                            val w = p.workout
                            val persistentLabels =
                                current.dayLabels as PersistentMap<LocalDate, DayLabel>
                            val dayType = w.dayType ?: "Custom"
                            val updatesById = targetUpdates.associateBy { it.plannedExerciseId }
                            val mergedExercises = p.exercises.map { exWithSets ->
                                // targetDisplay must flip before the update lookup; rows without an
                                // update otherwise keep the open-session form.
                                val completed =
                                    exWithSets.copy(targetDisplay = completedSummary(exWithSets.sets))
                                val update =
                                    updatesById[exWithSets.exercise.id] ?: return@map completed
                                completed.copy(
                                    exercise = exWithSets.exercise.copy(
                                        nextSessionTargetWeight = update.weight,
                                        nextSessionTargetReps = update.reps,
                                        nextSessionTargetRpe = update.rpe,
                                        consecutiveFailures = update.failures
                                    )
                                )
                            }.toImmutableList()
                            val persistentCache =
                                current.pageCache as PersistentMap<LocalDate, WorkoutPageState>
                            current.copy(
                                pageCache = persistentCache.put(
                                    date, p.copy(
                                        workout = w.copy(isCompleted = true),
                                        exercises = mergedExercises
                                    )
                                ),
                                dayLabels = persistentLabels.put(
                                    date, DayLabel(dayType, isCompleted = true)
                                )
                            )
                        } else {
                            current
                        }
                        updatedBase.copy(
                            showSurvey = false,
                            isSessionFinished = true,
                            isHistoricalSummary = false,
                            completedReportWorkout = null,
                            sessionSummary = summary.copy(lastBodyweightKg = lastBodyweightKg),
                            nextSessionTargets = nextSessionTargets.toImmutableList(),
                            sessionStartTime = 0L
                        )
                    }
                    onSessionFinishedSaved(date)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Finish workout failed", e)
                    state.update {
                        it.copy(errorMessage = "Failed to save workout: ${e.localizedMessage}")
                    }
                }
            }
            job.invokeOnCompletion { isFinishing.set(false) }
        } catch (t: Throwable) {
            isFinishing.set(false)
            throw t
        }
    }

    private data class FinishIoReads(
        val progress: ProgressUpdates,
        val previousSessionVolume: Double?,
        val previousSessionDuration: Long?,
        val blockPRs: Map<Long, Double>
    )

    /** What a finish writes: the row targets, the slots they belong to, and the card rows. */
    private data class ProgressUpdates(
        val targetUpdates: List<LoggingRepository.TargetUpdate>,
        val slotUpdates: List<LoggingRepository.SlotUpdate>,
        val nextSessionTargets: List<NextSessionTargetUi>
    )

    /** Targets and slots a session writes; shared by the finish and the re-locked-edit path. */
    private suspend fun computeProgressUpdates(
        dayId: Long,
        programId: Long?,
        periodization: ProgramPeriodization?,
        progressionData: List<Pair<PlannedExercise, List<LoggedSetData>>>,
        nameByPlannedId: Map<Long, String>,
        sessionAlreadyCounted: Boolean
    ): ProgressUpdates {
        val activeProgram = programId?.let { programRepository.getProgramById(it) }

        // Slots only exist for a program day; the update below is gated on a match.
        val templateSlots = if (activeProgram != null && dayId > 0L) {
            programRepository.getSlotsForDay(dayId)
        } else {
            emptyList()
        }

        val slotsByExercise = templateSlots.groupBy { it.exerciseId }
            .mapValues { (_, list) -> list.sortedBy { it.orderIndex } }

        val occurrenceCounters = mutableMapOf<Long, Int>()
        val localTargetUpdates = mutableListOf<LoggingRepository.TargetUpdate>()
        val localSlotUpdates = mutableListOf<LoggingRepository.SlotUpdate>()
        val localNextTargets = mutableListOf<NextSessionTargetUi>()

        progressionData.forEach { (exercise, loggedSets) ->
            if (loggedSets.none { it.isCompleted }) return@forEach

            val rpeStrategy =
                ProgressionStrategyParser.parseOrNull(exercise.progressionStrategyJson, jsonParser)
                    ?: return@forEach

            // The weight this session was prescribed at. Null is "unknown", which blocks
            // nothing — a slot that never carried a weight must not stall progression.
            val prescribedWeight = exercise.targetWeight?.takeIf { it > 0.0 }

            var isRpeMissing = false
            var verdict = SessionVerdict.HOLD
            var holdReason: HoldReason? = null
            val (nextTarget, newFailures) = when (rpeStrategy) {
                is ProgressionStrategy.DoubleProgression -> {
                    val target = ProgressionEngine.calculateDoubleProgressionTarget(
                        strategy = rpeStrategy,
                        sets = loggedSets,
                        prescribedWeight = prescribedWeight,
                        targetSets = exercise.targetSets,
                    )
                    val workingSets = loggedSets.filter {
                        it.isCompleted && !it.isAutoGenerated
                    }
                    val anchor = prescribedWeight
                        ?: workingSets.minByOrNull { it.setNumber }?.weight
                    val currentMaxWeight = anchor ?: 0.0
                    if (anchor != null && (target.weight > currentMaxWeight || (target.weight == currentMaxWeight && target.reps > exercise.targetReps))) {
                        verdict = SessionVerdict.PROGRESS
                    } else if (workingSets.any { it.reps < exercise.targetReps }) {
                        verdict = SessionVerdict.REGRESS
                    }
                    // Double progression never drops the weight on short reps, so a
                    // streak here would warn about a consequence that does not exist.
                    val newFailures = 0
                    isRpeMissing = isDoubleProgressionRpeMissing(rpeStrategy, loggedSets)
                    target to newFailures
                }

                is ProgressionStrategy.RpeAuto -> {
                    // Same resolution as the display path, so shown and judged targets cannot drift.
                    val preset = ProgressionPreset.fromStored(exercise.progressionPreset)

                    val adjustedStrategy = adjustStrategyForBlock(
                        rpeStrategy, periodization, preset
                    )

                    val eval = ProgressionEngine.evaluateSessionWithReason(
                        strategy = adjustedStrategy,
                        sets = loggedSets,
                        prescribedWeight = prescribedWeight,
                        targetSets = exercise.targetSets,
                    )
                    verdict = eval.verdict
                    holdReason = eval.holdReason

                    val storedFailures = exercise.consecutiveFailures ?: 0
                    // A re-locked session already counted this failure; discount it before counting again.
                    val oldFailures =
                        if (sessionAlreadyCounted && storedFailures > 0) storedFailures - 1 else storedFailures
                    val newFailures =
                        if (verdict == SessionVerdict.REGRESS) oldFailures + 1 else 0

                    // Same rule that makes the engine hold: an unmeasured governing set
                    // cannot be a verdict, so the screen must say why the number stayed.
                    isRpeMissing = ProgressionEngine.governingSets(adjustedStrategy, loggedSets)
                        .any { it.rpe == null }

                    ProgressionEngine.calculateNextSessionTarget(
                        strategy = adjustedStrategy,
                        sets = loggedSets,
                        failureStreak = oldFailures,
                        prescribedWeight = prescribedWeight,
                        targetSets = exercise.targetSets,
                    ) to newFailures
                }

                else -> return@forEach
            }

            localTargetUpdates.add(
                LoggingRepository.TargetUpdate(
                    plannedExerciseId = exercise.id,
                    weight = nextTarget.weight,
                    reps = nextTarget.reps,
                    rpe = nextTarget.rpe,
                    failures = newFailures
                )
            )
            // 0.0 is "no decision" and reaches the DB as NULL, so the summary must not
            // present a 0 kg target the exercise will not start at.
            if (nextTarget.weight > 0.0) {
                val oldWeight = prescribedWeight
                    ?: loggedSets.filter { it.isCompleted && !it.isAutoGenerated }
                        .minByOrNull { it.setNumber }?.weight
                localNextTargets.add(
                    NextSessionTargetUi(
                        oldWeight = oldWeight,
                        direction = weightDirection(oldWeight, nextTarget.weight),
                        exerciseName = nameByPlannedId[exercise.id] ?: "Unknown",
                        weight = nextTarget.weight,
                        reps = nextTarget.reps,
                        rpe = nextTarget.rpe,
                        isRpeMissing = isRpeMissing,
                        verdict = verdict,
                        failureStreak = newFailures,
                        holdReason = holdReason
                    )
                )
            }

            val targetWeightToPersist = nextTarget.weight.takeIf { it > 0.0 }
            val targetRepsToPersist = if (rpeStrategy is ProgressionStrategy.DoubleProgression) nextTarget.reps else null
            if (targetWeightToPersist != null || targetRepsToPersist != null) {
                val occurrence = occurrenceCounters.getOrDefault(exercise.exerciseId, 0)
                occurrenceCounters[exercise.exerciseId] = occurrence + 1

                val matchedSlot =
                    slotsByExercise[exercise.exerciseId]?.getOrNull(occurrence)

                if (matchedSlot != null) {
                    localSlotUpdates.add(
                        LoggingRepository.SlotUpdate(
                            slotId = matchedSlot.id,
                            targetWeight = targetWeightToPersist,
                            targetReps = targetRepsToPersist
                        )
                    )
                }
            }
        }

        return ProgressUpdates(localTargetUpdates, localSlotUpdates, localNextTargets)
    }

    // A re-locked session's own failure is already in the streak, so it is discounted (#128.2).
    fun recalculateTargetsForCompletedWorkout(date: LocalDate, onApplied: () -> Unit = {}) {
        scope.launch {
            try {
                // The edit's own set toggles may still be queued; reading before they land would
                // recompute from the sets the lifter just corrected.
                toggle.drainToggleDbChannel()
                val stored = withContext(ioDispatcher) {
                    loggingRepository.getWorkoutByDate(date)?.let { workout ->
                        workout to loggingRepository.getExercisesWithSetsSync(workout.id)
                    }
                } ?: return@launch
                val (workout, exercises) = stored
                // The write below marks the workout complete, so an unfinished day must not reach it.
                if (!workout.isCompleted) return@launch
                val activePeriodization = state.value.activeProgramPeriodization
                val workoutPeriodization = if (workout.blockType != null) {
                    val blockType = BlockType.fromString(workout.blockType)
                    val weekInBlock = (workout.weekInBlock ?: 1).coerceIn(1, blockType.maxWeeks)
                    ProgramPeriodization(
                        programId = workout.programId.takeIf { it > 0L }
                            ?: activePeriodization?.programId ?: 0L,
                        programName = activePeriodization?.programName.orEmpty(),
                        blockType = blockType,
                        weekInBlock = weekInBlock,
                        currentWeek = activePeriodization?.currentWeek ?: weekInBlock,
                        progressionScheme = activePeriodization?.progressionScheme ?: "RPE-based"
                    )
                } else {
                    activePeriodization
                }
                val resolvedProgramId = workout.programId.takeIf { it > 0L }
                    ?: activePeriodization?.programId
                val progress = withContext(ioDispatcher) {
                    computeProgressUpdates(
                        dayId = workout.dayId,
                        programId = resolvedProgramId,
                        periodization = workoutPeriodization,
                        progressionData = exercises.map { rel ->
                            rel.exercise to rel.sets.map { it.toLoggedSetData() }
                        },
                        nameByPlannedId = exercises.associate { rel ->
                            rel.exercise.id to (caches.template(rel.exercise.exerciseId)?.name ?: "Unknown")
                        },
                        sessionAlreadyCounted = true
                    )
                }
                loggingRepository.completeWorkoutAndProgressTargets(
                    workoutId = workout.id,
                    sleep = workout.sleepQuality,
                    stress = workout.lifeStress,
                    fatigueRating = workout.sessionFatigueRating,
                    bodyweightKg = workout.bodyweightKg,
                    targetUpdates = progress.targetUpdates,
                    slotUpdates = progress.slotUpdates,
                    durationMinutes = workout.durationMinutes,
                    blockType = workout.blockType,
                    weekInBlock = workout.weekInBlock,
                    sessionStartedAt = workout.sessionStartedAt
                )
                onApplied()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Recalculating targets failed", e)
            }
        }
    }

    /** A survey save whose page vanished must still leave the sheet retryable, not spinning. */
    private fun markSurveyFailedIfOpen() {
        if (state.value.sessionSummary != null) surveySaveState.value = SurveySaveState.FAILED
    }

    /** Resolves the most recent logged bodyweight from prior sessions for the post-session survey suggestion. */
    private suspend fun resolveLastBodyweightKg(excludeWorkoutId: Long): Double? {
        state.value.recentCompletedSessions
            .firstOrNull { it.id != excludeWorkoutId && (it.bodyweightKg ?: 0.0) > 0.0 }
            ?.bodyweightKg
            ?.let { return it }
        return try {
            withContext(ioDispatcher) {
                loggingRepository.getRecentCompletedSessions(RecentSessionsLimit)
                    .firstOrNull { it.id != excludeWorkoutId && (it.bodyweightKg ?: 0.0) > 0.0 }
                    ?.bodyweightKg
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    /** Writes only the survey columns of a finished session; its saved snapshot is passed back unchanged. */
    private suspend fun saveSurveyOnly(
        date: LocalDate,
        sleep: Int?,
        stress: Int?,
        fatigueRating: Float?,
        bodyweightKg: Double?
    ): Boolean {
        try {
            val stored = loggingRepository.getWorkoutByDate(date)
            if (stored == null) {
                state.update {
                    it.copy(errorMessage = "Failed to save session metrics: workout not found")
                }
                return false
            }
            loggingRepository.completeWorkoutAndProgressTargets(
                workoutId = stored.id,
                // A cleared field is saved as empty: the sheet passes the value it shows.
                sleep = sleep,
                stress = stress,
                fatigueRating = fatigueRating,
                bodyweightKg = bodyweightKg,
                targetUpdates = emptyList(),
                slotUpdates = emptyList(),
                durationMinutes = stored.durationMinutes,
                blockType = stored.blockType,
                weekInBlock = stored.weekInBlock,
                sessionStartedAt = stored.sessionStartedAt
            )
            state.update { it.copy(showSurvey = false) }
            return true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Saving session metrics failed", e)
            state.update {
                it.copy(errorMessage = "Failed to save session metrics: ${e.localizedMessage}")
            }
            return false
        }
    }
}

/** Where a survey save is: owned here so a rotation mid-save cannot leave the sheet disabled. */
enum class SurveySaveState { IDLE, SAVING, SAVED, FAILED }

/** `rpe` stays nullable: substituting the target made an unmeasured set look like it hit target. */
private fun SetInput.toLoggedSetData(): LoggedSetData = LoggedSetData(
    setNumber = setNumber,
    weight = weight,
    reps = reps,
    rpe = rpe,
    isCompleted = isCompleted,
    isAutoGenerated = isAutoGenerated,
)

/** Which way the target moved from what the session started at; unknown start counts as unchanged. */
internal fun weightDirection(oldWeight: Double?, newWeight: Double): WeightDirection = when {
    oldWeight == null || oldWeight <= 0.0 -> WeightDirection.SAME
    newWeight > oldWeight + 1e-9 -> WeightDirection.UP
    newWeight < oldWeight - 1e-9 -> WeightDirection.DOWN
    else -> WeightDirection.SAME
}
