package com.example.mymenuapp.domain

import androidx.room.withTransaction
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.models.EquipmentType
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.LoggingRepository
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlin.math.abs

/** Pure input describing one planned exercise and its sets for completion planning. */
data class ExerciseCompletionInput(
    val plannedExerciseId: Long,
    val templateExerciseId: Long,
    val exerciseName: String? = null,
    val equipment: EquipmentType? = null,
    val sets: List<SetInput>,
    val suggestedWeight: Double? = null,
    val progressionStrategy: ProgressionStrategy? = null,
    val barWeightKg: Double? = null
)

/** Next uncompleted set after the logged set, carrying rest-notification metadata. */
data class NextIncompleteSet(
    val plannedExerciseId: Long,
    val templateExerciseId: Long,
    val exerciseName: String?,
    val set: SetInput,
    val isBackoffExercise: Boolean,
    val effectiveWeightKg: Double,
    val barWeightKg: Double? = null
)

/** Pure result of planning a set completion (or zero-weight rejection) across a session. */
data class SetCompletionPlan(
    val updatedSetsByExercise: Map<Long, List<SetInput>>,
    val completedSet: SetInput?,
    val completedExerciseId: Long?,
    val isFirstComplete: Boolean,
    val backoffsToPersist: List<SetInput>,
    val backoffsToRemove: List<Long>,
    val allSetsLogged: Boolean,
    val rejectedZeroWeight: Boolean = false,
    val nextIncompleteSet: NextIncompleteSet? = null
) {
    val shouldStartRestTimer: Boolean
        get() = !rejectedZeroWeight && completedSet != null && !allSetsLogged
}

/** Result of atomically persisting a set completion for [date]. */
sealed class SetCompletionOutcome {
    data class Completed(
        val date: LocalDate,
        val completedSet: SetInput,
        val isFirstComplete: Boolean,
        val sessionStartTime: Long,
        val allSetsLogged: Boolean,
        val shouldStartRestTimer: Boolean,
        val restTimerSeconds: Int,
        val nextIncompleteSet: NextIncompleteSet?,
        val persistedBackoffs: List<SetInput>,
        val removedBackoffIds: List<Long>
    ) : SetCompletionOutcome()

    data class AlreadyCompleted(val date: LocalDate, val set: SetInput) : SetCompletionOutcome()
    data class RejectedZeroWeight(val date: LocalDate, val setId: Long) : SetCompletionOutcome()
    data class NotFound(val date: LocalDate, val setId: Long) : SetCompletionOutcome()
}

/** Coordinates pure set-completion rules and atomic DB persistence for UI and lockscreen callers. */
@Singleton
class WorkoutSetCompletionCoordinator @Inject constructor(
    private val db: AppDatabase,
    private val workoutDao: WorkoutDao,
    private val exerciseRepository: ExerciseRepository,
    private val programDao: ProgramDao,
    private val loggingRepository: LoggingRepository,
    private val userPrefsRepository: UserPreferencesRepository,
    private val timeSource: TimeSource,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
) {
    private val completionMutex = Mutex()

    private val _cacheInvalidations = MutableSharedFlow<LocalDate>(
        extraBufferCapacity = 16,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val cacheInvalidations: SharedFlow<LocalDate> = _cacheInvalidations.asSharedFlow()

    fun notifyCacheInvalidated(date: LocalDate) {
        _cacheInvalidations.tryEmit(date)
    }

    suspend fun persistSessionStart(time: Long, date: LocalDate) {
        if (time > 0L) userPrefsRepository.saveSessionStart(time, date)
    }

    suspend fun clearSessionStart() {
        userPrefsRepository.clearSessionStart()
    }

    suspend fun resolveRestTimerSeconds(
        templateExerciseId: Long?,
        fallbackRestSeconds: Int? = null
    ): Int {
        val own = templateExerciseId?.let { userPrefsRepository.getExerciseRestSeconds(it).first() }
        if (own != null) return own
        return fallbackRestSeconds ?: userPrefsRepository.userPreferencesFlow.first().restTimerSeconds
    }

    /** Atomically completes [setId] on [date], updates back-offs, persists session start, and emits cache invalidation. */
    suspend fun completeSet(
        setId: Long,
        date: LocalDate,
        overrideWeight: Double? = null,
        overrideReps: Int? = null,
        overrideRpe: Float? = null,
    ): SetCompletionOutcome = withContext(ioDispatcher) {
        if (setId <= 0L) return@withContext SetCompletionOutcome.NotFound(date, setId)
        completionMutex.withLock {
            val now = timeSource.wallClockMs()
            val workout = workoutDao.getWorkoutByDate(date)
                ?: return@withLock SetCompletionOutcome.NotFound(date, setId)
            val exercisesWithSets = workoutDao.getExercisesWithSetsDirect(workout.id)
            val targetRel = exercisesWithSets.firstOrNull { rel -> rel.sets.any { it.id == setId } }
                ?: return@withLock SetCompletionOutcome.NotFound(date, setId)
            val targetSet = targetRel.sets.first { it.id == setId }
            if (targetSet.isCompleted) {
                return@withLock SetCompletionOutcome.AlreadyCompleted(date, targetSet)
            }

            val program = if (workout.programId > 0L) {
                programDao.getProgramById(workout.programId)
            } else {
                programDao.getActiveProgram()
            }
            val exerciseIds = exercisesWithSets.map { it.exercise.exerciseId }.distinct().toSet()
            val templatesById = if (exerciseIds.isEmpty()) {
                emptyMap()
            } else {
                exerciseRepository.getExercisesByIds(exerciseIds).associateBy { it.id }
            }

            val targetRawStrategy = ProgressionStrategyParser.parseOrNull(targetRel.exercise.progressionStrategyJson)
            val effectiveInputWeight = overrideWeight ?: targetSet.weight
            val targetSuggestedWeight = if (overrideWeight == null && (!effectiveInputWeight.isFinite() || effectiveInputWeight <= 0.0)) {
                val history = loggingRepository.getExercisesHistory(listOf(targetRel.exercise.exerciseId), date)[targetRel.exercise.exerciseId].orEmpty()
                val historicalBest = loggingRepository.getPersonalRecordsForExercises(listOf(targetRel.exercise.exerciseId), workout.id)[targetRel.exercise.exerciseId] ?: 0.0
                calculateLoadSuggestion(targetRel.exercise, history, historicalBest, targetRawStrategy)
            } else {
                null
            }

            val inputs = exercisesWithSets.map { rel ->
                val parsedStrategy = ProgressionStrategyParser.parseOrNull(rel.exercise.progressionStrategyJson)
                val preset = ProgressionPreset.fromStored(rel.exercise.progressionPreset)
                val activeStrategy = (parsedStrategy as? ProgressionStrategy.RpeAuto)?.let {
                    adjustStrategyForProgram(it, program, preset)
                } ?: parsedStrategy
                val template = templatesById[rel.exercise.exerciseId]
                val sortedSets = rel.sets.sortedBy { it.setNumber }.map { s ->
                    if (s.id == setId) {
                        s.copy(
                            weight = overrideWeight ?: s.weight,
                            reps = overrideReps ?: s.reps,
                            rpe = overrideRpe ?: s.rpe
                        )
                    } else s
                }
                ExerciseCompletionInput(
                    plannedExerciseId = rel.exercise.id,
                    templateExerciseId = rel.exercise.exerciseId,
                    exerciseName = template?.name,
                    equipment = template?.equipment,
                    sets = sortedSets,
                    suggestedWeight = if (rel.exercise.id == targetRel.exercise.id && overrideWeight == null) {
                        targetSuggestedWeight
                    } else null,
                    progressionStrategy = activeStrategy,
                    barWeightKg = PlateCalculator.barWeightFor(template?.equipment, template?.startingWeightKg)
                )
            }

            val plan = planSetCompletion(inputs, setId = setId, now = now)
            if (plan.rejectedZeroWeight) {
                return@withLock SetCompletionOutcome.RejectedZeroWeight(date, setId)
            }
            val completedSet = plan.completedSet
                ?: return@withLock SetCompletionOutcome.NotFound(date, setId)

            var persistedBackoffs: List<SetInput> = emptyList()
            val realIdsToRemove = plan.backoffsToRemove.filter { it > 0L }
            db.withTransaction {
                realIdsToRemove.forEach { oldId ->
                    workoutDao.deleteSetAndRenumber(oldId, now)
                }
                if (plan.backoffsToPersist.isNotEmpty()) {
                    val rowsToInsert = plan.backoffsToPersist.map {
                        it.copy(id = 0L, createdAt = now, updatedAt = now)
                    }
                    val insertedIds = workoutDao.insertSets(rowsToInsert)
                    persistedBackoffs = rowsToInsert.mapIndexed { idx, row ->
                        row.copy(id = insertedIds.getOrNull(idx) ?: 0L)
                    }
                }
                workoutDao.updateSetMetrics(
                    id = setId,
                    weight = completedSet.weight,
                    reps = completedSet.reps,
                    rpe = completedSet.rpe,
                    volume = completedSet.volume,
                    estimated1RM = completedSet.estimated1RM,
                    now = now
                )
                workoutDao.updateCompleted(id = setId, completed = true, now = now)
            }

            val resolvedNextIncomplete = plan.nextIncompleteSet?.let { next ->
                val matched = persistedBackoffs.firstOrNull {
                    it.plannedExerciseId == next.plannedExerciseId && it.setNumber == next.set.setNumber
                }
                val remapped = if (matched != null) next.copy(set = matched) else next
                if (remapped.effectiveWeightKg <= 0.0 && remapped.plannedExerciseId != targetRel.exercise.id) {
                    val nextRel = exercisesWithSets.firstOrNull { it.exercise.id == remapped.plannedExerciseId }
                    if (nextRel != null) {
                        val nextStrategy = ProgressionStrategyParser.parseOrNull(nextRel.exercise.progressionStrategyJson)
                        val history = loggingRepository.getExercisesHistory(listOf(nextRel.exercise.exerciseId), date)[nextRel.exercise.exerciseId].orEmpty()
                        val best = loggingRepository.getPersonalRecordsForExercises(listOf(nextRel.exercise.exerciseId), workout.id)[nextRel.exercise.exerciseId] ?: 0.0
                        val nextSuggested = calculateLoadSuggestion(nextRel.exercise, history, best, nextStrategy)
                        if (nextSuggested != null && nextSuggested > 0.0) {
                            remapped.copy(effectiveWeightKg = nextSuggested)
                        } else remapped
                    } else remapped
                } else {
                    remapped
                }
            }

            val existingStart = userPrefsRepository.getSessionStart().first()
            val sessionStartTime = when {
                existingStart != null && isStoredSessionStartValid(
                    storedTime = existingStart.first,
                    storedDate = existingStart.second,
                    targetDate = date,
                    now = now
                ) -> existingStart.first
                plan.isFirstComplete -> {
                    userPrefsRepository.saveSessionStart(now, date)
                    now
                }
                else -> 0L
            }

            val restTimerSeconds = if (plan.shouldStartRestTimer) {
                resolveRestTimerSeconds(targetRel.exercise.exerciseId)
            } else {
                0
            }

            notifyCacheInvalidated(date)

            SetCompletionOutcome.Completed(
                date = date,
                completedSet = completedSet,
                isFirstComplete = plan.isFirstComplete,
                sessionStartTime = sessionStartTime,
                allSetsLogged = plan.allSetsLogged,
                shouldStartRestTimer = plan.shouldStartRestTimer,
                restTimerSeconds = restTimerSeconds,
                nextIncompleteSet = resolvedNextIncomplete,
                persistedBackoffs = persistedBackoffs,
                removedBackoffIds = realIdsToRemove
            )
        }
    }

    companion object {
        private const val SIX_HOURS_MS = 6L * 60L * 60L * 1000L

        fun resolveLoggedWeight(setWeight: Double, suggestedWeight: Double?): Double =
            setWeight.takeIf { it.isFinite() && it > 0.0 }
                ?: suggestedWeight?.takeIf { it.isFinite() && it > 0.0 }
                ?: 0.0

        fun isZeroWeightRejected(loggedWeight: Double, equipment: EquipmentType?): Boolean =
            (!loggedWeight.isFinite() || loggedWeight <= 0.0) &&
                equipment != null &&
                equipment != EquipmentType.BODYWEIGHT

        fun isStoredSessionStartValid(
            storedTime: Long,
            storedDate: LocalDate,
            targetDate: LocalDate,
            now: Long
        ): Boolean = storedTime > 0L &&
            now - storedTime < SIX_HOURS_MS &&
            storedDate == targetDate

        fun resolveSessionStartTime(
            isFirstComplete: Boolean,
            isCompleted: Boolean,
            hasCompletedSetsAfterToggle: Boolean,
            isWorkoutCompleted: Boolean,
            currentSessionStartTime: Long,
            now: Long
        ): Long = when {
            isFirstComplete && currentSessionStartTime == 0L -> now
            !isCompleted && !hasCompletedSetsAfterToggle && !isWorkoutCompleted -> 0L
            else -> currentSessionStartTime
        }

        fun adjustStrategyForProgram(
            strategy: ProgressionStrategy.RpeAuto,
            program: ProgramTemplate?,
            preset: ProgressionPreset
        ): ProgressionStrategy.RpeAuto {
            if (program == null || preset != ProgressionPreset.BLOCK_DEFAULT) return strategy
            val blockType = BlockType.fromString(program.blockType)
            val config = blockType.weekConfig(program.weekInBlock.coerceIn(1, blockType.maxWeeks))
            return strategy.applyWeekConfig(config) as ProgressionStrategy.RpeAuto
        }

        fun calculateLoadSuggestion(
            planned: PlannedExercise,
            history: List<SetInput>,
            historicalBest1RM: Double,
            parsedStrategy: ProgressionStrategy? = null
        ): Double? {
            val lastBestSet = history.maxByOrNull { it.estimated1RM }
            val lastE1RM = lastBestSet?.estimated1RM?.takeIf { it.isFinite() && it > 0.0 } ?: 0.0
            val safeBest = historicalBest1RM.takeIf { it.isFinite() && it > 0.0 } ?: 0.0
            val baselineE1RM = maxOf(lastE1RM, safeBest)
            if (baselineE1RM <= 0.0) return null
            val targetReps = if (planned.targetReps > 0) planned.targetReps else 8
            val targetRpe = planned.targetRpe ?: 8.0f
            val increment = ProgressionStrategyParser.smallestIncrementKg(parsedStrategy) ?: 2.5f
            val suggestedRaw = OneRMCalculator.estimateLoad(baselineE1RM, targetReps, targetRpe)
            return ProgressionEngine.floorToIncrement(suggestedRaw, increment)
        }

        /** Builds preview back-offs when no auto back-off is already logged, skipping slots covered by manual sets. */
        fun buildRegeneratedPreviewBackoffs(
            plannedExerciseId: Long,
            strategy: ProgressionStrategy?,
            sets: List<SetInput>,
            topSetWeight: Double,
            nextTempId: (() -> Long)? = null
        ): List<SetInput> {
            val rpeAuto = strategy as? ProgressionStrategy.RpeAuto ?: return emptyList()
            if (rpeAuto.backoffSetCount <= 0) return emptyList()
            if (sets.any { it.isAutoGenerated && it.isCompleted }) return emptyList()
            val allMetrics = ProgressionEngine.calculatePreviewBackoffs(
                topSetWeight,
                rpeAuto.targetRpe,
                rpeAuto
            )
            val manualFollowUps = sets.count { !it.isAutoGenerated && it.setNumber > 1 }
            val metrics = allMetrics.drop(manualFollowUps)
            if (metrics.isEmpty()) return emptyList()
            val maxManualSet = sets.filter { !it.isAutoGenerated }.maxOfOrNull { it.setNumber } ?: 1
            return metrics.mapIndexed { index, m ->
                val setNumber = maxManualSet + 1 + index
                val id = nextTempId?.invoke() ?: -(abs(plannedExerciseId) * 1_000_000L + setNumber)
                SetInput(
                    id = id,
                    plannedExerciseId = plannedExerciseId,
                    setNumber = setNumber,
                    weight = m.weight,
                    reps = m.reps,
                    rpe = m.rpe,
                    isAutoGenerated = true,
                    isCompleted = false,
                    volume = 0.0,
                    estimated1RM = 0.0
                )
            }
        }

        fun findNextIncompleteSet(
            exercises: List<ExerciseCompletionInput>,
            currentPlannedExerciseId: Long,
            currentSetId: Long
        ): NextIncompleteSet? {
            val exIndex = exercises.indexOfFirst { it.plannedExerciseId == currentPlannedExerciseId }
            if (exIndex == -1) return null
            val currentEx = exercises[exIndex]
            val currentSetIndex = currentEx.sets.indexOfFirst { it.id == currentSetId }
            if (currentSetIndex != -1) {
                for (i in currentSetIndex + 1 until currentEx.sets.size) {
                    val candidate = currentEx.sets[i]
                    if (!candidate.isCompleted) return toNextIncompleteSet(currentEx, candidate)
                }
            }
            for (i in exIndex + 1 until exercises.size) {
                val nextEx = exercises[i]
                val firstOpen = nextEx.sets.firstOrNull { !it.isCompleted } ?: continue
                return toNextIncompleteSet(nextEx, firstOpen)
            }
            return null
        }

        fun findFirstIncompleteSet(exercises: List<ExerciseCompletionInput>): NextIncompleteSet? {
            for (ex in exercises) {
                val firstOpen = ex.sets.firstOrNull { !it.isCompleted } ?: continue
                return toNextIncompleteSet(ex, firstOpen)
            }
            return null
        }

        private fun toNextIncompleteSet(
            ex: ExerciseCompletionInput,
            set: SetInput
        ): NextIncompleteSet = NextIncompleteSet(
            plannedExerciseId = ex.plannedExerciseId,
            templateExerciseId = ex.templateExerciseId,
            exerciseName = ex.exerciseName,
            set = set,
            isBackoffExercise = ProgressionEngine.producesBackoffs(ex.progressionStrategy),
            effectiveWeightKg = resolveLoggedWeight(set.weight, ex.suggestedWeight),
            barWeightKg = ex.barWeightKg
        )

        /** Purely plans completing [setId] across [exercises], including back-off regeneration and zero-weight check. */
        fun planSetCompletion(
            exercises: List<ExerciseCompletionInput>,
            setId: Long,
            now: Long,
            nextTempId: (() -> Long)? = null
        ): SetCompletionPlan {
            val exIndex = exercises.indexOfFirst { ex -> ex.sets.any { it.id == setId } }
            if (exIndex == -1) {
                val unchanged = exercises.associate { it.plannedExerciseId to it.sets }
                return SetCompletionPlan(
                    updatedSetsByExercise = unchanged,
                    completedSet = null,
                    completedExerciseId = null,
                    isFirstComplete = false,
                    backoffsToPersist = emptyList(),
                    backoffsToRemove = emptyList(),
                    allSetsLogged = false
                )
            }
            val exercise = exercises[exIndex]
            val targetSet = exercise.sets.first { it.id == setId }
            val loggedWeight = resolveLoggedWeight(targetSet.weight, exercise.suggestedWeight)
            if (isZeroWeightRejected(loggedWeight, exercise.equipment)) {
                val unchanged = exercises.associate { it.plannedExerciseId to it.sets }
                return SetCompletionPlan(
                    updatedSetsByExercise = unchanged,
                    completedSet = null,
                    completedExerciseId = exercise.plannedExerciseId,
                    isFirstComplete = false,
                    backoffsToPersist = emptyList(),
                    backoffsToRemove = emptyList(),
                    allSetsLogged = false,
                    rejectedZeroWeight = true
                )
            }

            val isFirstComplete = exercises.flatMap { it.sets }.none { it.isCompleted }
            val isTopSet = targetSet.setNumber == 1
            val backoffsToPersist = mutableListOf<SetInput>()
            val backoffsToRemove = mutableListOf<Long>()

            if (isTopSet) {
                val strategy = exercise.progressionStrategy as? ProgressionStrategy.RpeAuto
                if (strategy != null && strategy.backoffSetCount > 0) {
                    val staleAuto = exercise.sets.filter { it.isAutoGenerated && !it.isCompleted }
                    backoffsToRemove.addAll(staleAuto.map { it.id })
                    val generated = buildRegeneratedPreviewBackoffs(
                        plannedExerciseId = exercise.plannedExerciseId,
                        strategy = strategy,
                        sets = exercise.sets,
                        topSetWeight = loggedWeight,
                        nextTempId = nextTempId
                    )
                    backoffsToPersist.addAll(generated)
                }
            }

            var completedSet: SetInput? = null
            val toggledSets = exercise.sets.map { s ->
                if (s.id == setId) {
                    val metrics = SetMetricsCalculator.calculate(loggedWeight, s.reps, s.rpe)
                    s.copy(
                        isCompleted = true,
                        weight = loggedWeight,
                        volume = metrics.volume,
                        estimated1RM = metrics.estimated1RM,
                        updatedAt = now
                    ).also { completedSet = it }
                } else s
            }
            val finalSets = if (isTopSet) {
                toggledSets.filter { !it.isAutoGenerated || it.isCompleted } + backoffsToPersist
            } else {
                toggledSets
            }

            val updatedExercises = exercises.toMutableList()
            updatedExercises[exIndex] = exercise.copy(sets = finalSets)
            val allSets = updatedExercises.flatMap { it.sets }
            val allDone = allSets.isNotEmpty() && allSets.all { it.isCompleted }
            val nextIncomplete = findNextIncompleteSet(updatedExercises, exercise.plannedExerciseId, setId)

            return SetCompletionPlan(
                updatedSetsByExercise = updatedExercises.associate { it.plannedExerciseId to it.sets },
                completedSet = completedSet,
                completedExerciseId = exercise.plannedExerciseId,
                isFirstComplete = isFirstComplete,
                backoffsToPersist = backoffsToPersist,
                backoffsToRemove = backoffsToRemove,
                allSetsLogged = allDone,
                rejectedZeroWeight = false,
                nextIncompleteSet = nextIncomplete
            )
        }
    }
}
