package com.example.mymenuapp.data.repository

import androidx.compose.runtime.Immutable
import androidx.room.withTransaction
import com.example.mymenuapp.data.local.AnalyticsDao
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.local.DailyRawSet
import com.example.mymenuapp.data.local.ExerciseAggregate
import com.example.mymenuapp.data.local.RawPrSet
import com.example.mymenuapp.data.local.WorkoutAggregate
import com.example.mymenuapp.data.local.WorkoutExerciseSetJoin
import com.example.mymenuapp.data.models.DayLabel
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.BodyweightReading
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.domain.OneRMCalculator
import com.example.mymenuapp.domain.PrCalculator
import com.example.mymenuapp.domain.ProgressionEngine
import com.example.mymenuapp.domain.ProgressionStrategy
import com.example.mymenuapp.domain.ProgressionStrategyParser
import com.example.mymenuapp.domain.RotationSession
import com.example.mymenuapp.domain.RpeSample
import com.example.mymenuapp.domain.Session1RMPoint
import com.example.mymenuapp.domain.TimeSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton


/** Pre-import history was never "completed" in this app's sense; queries requiring
 *  isCompleted exempt rows before this date. */
internal val IMPORT_CUTOFF: LocalDate = LocalDate.of(2026, 4, 23)


@Immutable
data class MuscleVolumeStats(
    val muscleGroup: MuscleGroup,
    val hardSets: Int,
    val totalSets: Int,
    /** Tonnage, counted in full for every primary muscle; used only to rank rows. */
    val volume: Double
)


@Singleton
class AnalyticsRepository @Inject constructor(
    private val analyticsDao: AnalyticsDao,
    private val workoutDao: WorkoutDao,
    private val db: AppDatabase,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
    private val timeSource: TimeSource,
) {

    private fun today(): LocalDate =
        java.time.Instant.ofEpochMilli(timeSource.wallClockMs()).atZone(ZoneId.systemDefault()).toLocalDate()

    private companion object {
        /** Same fallback as AnalyticsCalculator and AiReportEngine.resolveTargetRpe. */
        const val DEFAULT_TARGET_RPE = 8.0f

        /** SQLite caps bound variables per statement (999 on older builds); IN lists stay below it. */
        const val SQLITE_IN_CHUNK = 900
    }

    suspend fun getDayLabelsInRange(
        start: LocalDate,
        end: LocalDate
    ): Map<LocalDate, DayLabel> = withContext(ioDispatcher) {
        // scheduledDate is not unique; sorting puts completed rows last so they win the date.
        workoutDao.getDayTypesInRange(start, end)
            .sortedBy { it.isCompleted }
            .associate { it.scheduledDate to DayLabel(it.dayType, it.isCompleted, it.hasLoggedSets) }
    }

    suspend fun getCompletedWorkoutsAggregated(
        start: LocalDate,
        end: LocalDate
    ): List<WorkoutAggregate> = withContext(ioDispatcher) {
        val rows = analyticsDao.getWorkoutDataDirect(
            start = start,
            end = end,
            legacyCutoff = IMPORT_CUTOFF
        )
        val workoutMap = mutableMapOf<Long, WorkoutAggregate>()
        val exerciseMap = mutableMapOf<String, ExerciseAggregate>()
        rows.forEach { row ->
            val workout = workoutMap.getOrPut(row.workoutId) {
                WorkoutAggregate(
                    workout = PlannedWorkout(
                        id = row.workoutId,
                        scheduledDate = row.scheduledDate,
                        programId = row.programId,
                        dayId = row.dayId,
                        dayType = row.dayType,
                        isCompleted = row.workoutCompleted,
                        sleepQuality = row.sleepQuality,
                        lifeStress = row.lifeStress,
                        sessionFatigueRating = row.sessionFatigueRating,
                        bodyweightKg = row.bodyweightKg,
                        durationMinutes = row.durationMinutes,
                        blockType = row.blockType,
                        weekInBlock = row.weekInBlock,
                        sessionStartedAt = row.sessionStartedAt
                    ),
                    exercises = mutableListOf()
                )
            }

            val exerciseId = row.exerciseId ?: return@forEach
            val baseExerciseId = row.baseExerciseId ?: return@forEach

            val exerciseKey = "${row.workoutId}_$exerciseId"
            val exercise = exerciseMap.getOrPut(exerciseKey) {
                ExerciseAggregate(
                    exercise = PlannedExercise(
                        id = exerciseId,
                        exerciseId = baseExerciseId,
                        workoutId = row.workoutIdRef ?: row.workoutId,
                        order = row.order ?: 0,
                        targetSets = row.targetSets ?: 0,
                        targetReps = row.targetReps ?: 0,
                        targetWeight = row.targetWeight,
                        targetRpe = row.targetRpe,
                        notes = row.exerciseNotes,
                        progressionStrategyJson = row.progressionStrategyJson,
                        nextSessionTargetWeight = row.nextSessionTargetWeight,
                        nextSessionTargetReps = row.nextSessionTargetReps,
                        nextSessionTargetRpe = row.nextSessionTargetRpe,
                        consecutiveFailures = row.consecutiveFailures ?: 0
                    ),
                    sets = mutableListOf()
                ).also { (workout.exercises as MutableList).add(it) }
            }

            row.setId?.let { setId ->
                (exercise.sets as MutableList).add(
                    SetInput(
                        id = setId,
                        plannedExerciseId = exerciseId,
                        setNumber = row.setNumber ?: 0,
                        reps = row.reps ?: 0,
                        rpe = row.rpe,
                        weight = row.weight ?: 0.0,
                        isCompleted = row.setCompleted ?: false,
                        isAutoGenerated = row.isAutoGenerated ?: false,
                        volume = row.volume ?: 0.0,
                        estimated1RM = row.estimated1RM ?: 0.0
                    )
                )
            }
        }

        workoutMap.values.map { w ->
            w.copy(exercises = w.exercises.sortedBy { it.exercise.order })
        }.sortedBy { it.workout.scheduledDate }
    }


    suspend fun getExercisesUsedInPeriod(
        start: LocalDate,
        end: LocalDate
    ): List<Pair<Long, Int>> = withContext(ioDispatcher) {
        analyticsDao.getExerciseFrequenciesInPeriod(start, end, IMPORT_CUTOFF)
            .map { it.exerciseId to it.sessionCount }
    }

    /** One point per training day: that day's best set by an e1RM computed here, never the
     *  stored column. No rep ceiling on purpose — owner's call (implementation_log.md R2). */
    private fun List<DailyRawSet>.toSession1RMPoints(): List<Session1RMPoint> =
        mapNotNull { raw ->
            // Recompute e1RM from weight/reps/rpe: the stored column goes stale when RPE is
            // filled in after the set was saved.
            val e1rm = OneRMCalculator.estimate1RM(raw.weight, raw.reps, raw.rpe)
            if (e1rm <= 0.0) return@mapNotNull null
            Session1RMPoint(
                date = raw.date,
                raw1RM = e1rm.toFloat(),
                topWeight = raw.weight.toFloat(),
                hasRpe = raw.rpe != null,
                topRpe = raw.rpe,
                topReps = raw.reps
            )
        }
        // Best set of each day, by the e1RM computed just above. `maxByOrNull` on a non-empty
        // group cannot return null; the elvis is there so the type is not nullable downstream.
        .groupBy { it.date }
        .mapNotNull { (_, sets) -> sets.maxByOrNull { it.raw1RM } }
        .sortedBy { it.date }

    fun getSession1RMProgression(exerciseId: Long, weeks: Int): Flow<List<Session1RMPoint>> {
        val startDate = today().minusWeeks(weeks.toLong())
        return analyticsDao.getCompletedSetsSince(exerciseId, startDate, IMPORT_CUTOFF)
            .map { it.toSession1RMPoints() }.flowOn(ioDispatcher)
    }

    /** Completed sessions with their program-day order, for
     *  [com.example.mymenuapp.domain.RotationCalculator]. */
    fun getCompletedSessionDays(
        programId: Long,
        since: LocalDate
    ): Flow<List<RotationSession>> =
        analyticsDao.getCompletedSessionDays(programId, since)
            .map { rows -> rows.map { RotationSession(it.scheduledDate, it.orderIndex) } }
            .flowOn(ioDispatcher)

    /** PR-07: the weigh-ins behind the relative-strength chart. */
    fun getBodyweightInRange(start: LocalDate, end: LocalDate): Flow<List<BodyweightReading>> =
        analyticsDao.getBodyweightInRange(start, end)
            .map { rows ->
                rows.map { BodyweightReading(it.scheduledDate, it.bodyweightKg.toFloat()) }
            }.flowOn(ioDispatcher)

    /** The weigh-in already logged on [date], so the sheet can show it before it is replaced. */
    suspend fun getBodyweightOn(date: LocalDate): Double? = withContext(ioDispatcher) {
        analyticsDao.getBodyweightOn(date)
    }

    /** Newest weigh-in on or before [today], for the sheet's "last" line. */
    suspend fun getLatestWeighIn(today: LocalDate): BodyweightReading? = withContext(ioDispatcher) {
        analyticsDao.getLatestWeighIn(today)
            ?.let { BodyweightReading(it.scheduledDate, it.bodyweightKg.toFloat()) }
    }

    /** A weigh-in is never a completed session: logging one may create an unfinished REST row.
     *  The lookup and the write share one transaction, so two weigh-ins for the same day cannot
     *  both read "no workout" and insert a row each. */
    suspend fun logBodyweight(date: LocalDate, weightKg: Double) {
        withContext(ioDispatcher) {
            // The sheet stops its date arrow at today; a direct call must not write the future either.
            if (date.isAfter(today())) return@withContext
            db.withTransaction {
                val existing = workoutDao.getAnyWorkoutForDate(date)
                if (existing != null) {
                    workoutDao.updateBodyweight(existing.id, weightKg)
                } else {
                    workoutDao.insertWorkout(
                        PlannedWorkout(
                            scheduledDate = date,
                            bodyweightKg = weightKg,
                            isCompleted = false,
                            programId = 0L,
                            dayId = 0L,
                            dayType = "REST"
                        )
                    )
                }
            }
        }
    }


    fun exportWorkoutDataFlow(
        start: LocalDate,
        end: LocalDate,
        legacyCutoff: LocalDate = IMPORT_CUTOFF
    ): Flow<List<WorkoutExerciseSetJoin>> {
        return analyticsDao.exportWorkoutDataFlow(start, end, legacyCutoff)
    }


    fun getMuscleVolume(
        weekStart: LocalDate,
        weekEnd: LocalDate = weekStart.plusDays(6)
    ): Flow<List<MuscleVolumeStats>> {
        // 🔥 Eliminerer combine med allExercises. SQL JOIN'et håndterer relationen.
        return analyticsDao.getCompletedSetsForPeriod(weekStart, weekEnd, IMPORT_CUTOFF, today()).map { sets ->
            val maxWeightByExercise = sets.groupBy { it.exerciseId }
                .mapValues { (_, exSets) -> exSets.maxOfOrNull { it.weight } ?: 0.0 }
            val accumulator = mutableMapOf<MuscleGroup, MuscleStatsAccumulator>()

            sets.forEach { set ->
                val exMax = maxWeightByExercise[set.exerciseId] ?: 0.0
                // Brug musklerne direkte fra SQL resultatsættet
                val muscles = set.primaryMuscles.ifEmpty { listOf(MuscleGroup.CORE) }

                muscles.forEach { muscle ->
                    val current = accumulator.getOrDefault(muscle, MuscleStatsAccumulator())
                    accumulator[muscle] = current.copy(
                        hardSets = current.hardSets + if (
                            HardSetConstants.isHardWorkingSet(
                                rpe = set.rpe,
                                isCompleted = true, // guaranteed by the query's WHERE clause
                                weight = set.weight,
                                exerciseMaxKg = exMax
                            )
                        ) 1 else 0,
                        totalSets = current.totalSets + 1,
                        volume = current.volume + set.volume
                    )
                }
            }

            accumulator.map { (muscle, stats) ->
                MuscleVolumeStats(
                    muscleGroup = muscle,
                    hardSets = stats.hardSets,
                    totalSets = stats.totalSets,
                    volume = stats.volume
                )
            }.sortedByDescending { it.volume }
        }.flowOn(ioDispatcher)
    }

    private data class MuscleStatsAccumulator(
        val hardSets: Int = 0,
        val totalSets: Int = 0,
        val volume: Double = 0.0
    )


    suspend fun getAllUsedExerciseIds(): List<Long> =
        withContext(ioDispatcher) {
            analyticsDao.getAllUsedExerciseIds()
        }

    private suspend fun extended1RMCandidates(
        ids: List<Long>,
        start: LocalDate,
        end: LocalDate
    ) = ids.chunked(SQLITE_IN_CHUNK).flatMap {
        analyticsDao.getExtended1RMCandidates(
            exerciseIds = it,
            start = start,
            end = end,
            repCeiling = OneRMCalculator.E1RM_RELIABLE_REP_CEILING,
            legacyCutoff = IMPORT_CUTOFF
        )
    }

    /** Best e1RM per day per exercise, recomputed from raw sets, for the AI export's strength
     *  trend. */
    suspend fun getExtended1RMTrendData(
        exerciseIds: Set<Long>,
        start: LocalDate,
        end: LocalDate
    ): Map<Long, List<Pair<LocalDate, Double>>> = withContext(ioDispatcher) {
        extended1RMCandidates(exerciseIds.toList(), start, end)
            .groupBy { it.exerciseId }
            .mapValues { (_, rows) ->
                rows.groupBy { it.date }
                    .mapNotNull { (date, sameDay) ->
                        val exMax = sameDay.maxOfOrNull { it.maxWeight } ?: 0.0
                        val workingSets = sameDay.filter { !HardSetConstants.isWarmup(it.maxWeight, exMax) }
                        val best = workingSets.maxOfOrNull {
                            OneRMCalculator.estimate1RM(it.maxWeight, it.reps, it.rpe)
                        } ?: 0.0
                        if (best > 0.0) date to best else null
                    }
                    .sortedBy { it.first }
            }
    }

    /** Every completed set worth scoring, all of history: a record only means something against
     *  everything before it. Window narrowing happens in `PrCalculator.periodBests`. */
    suspend fun getSetRowsForPrs(): List<PrCalculator.SetRow> = withContext(ioDispatcher) {
        val ids = analyticsDao.getAllUsedExerciseIds()
        if (ids.isEmpty()) return@withContext emptyList()

        extended1RMCandidates(ids, LocalDate.of(2000, 1, 1), today()).map {
            PrCalculator.SetRow(
                exerciseId = it.exerciseId,
                date = it.date,
                weight = it.maxWeight,
                reps = it.reps,
                rpe = it.rpe,
                bodyweightKg = it.bodyweightKg
            )
        }
    }

    suspend fun getCompletedWorkoutDatesInRange(start: LocalDate, end: LocalDate): List<LocalDate> =
        withContext(ioDispatcher) {
            analyticsDao.getCompletedWorkoutDatesInRange(start, end)
        }

    /** Training days in a window with the session count on each, for
     *  [com.example.mymenuapp.domain.TrainingFrequencyCalculator]. */
    fun getSessionsPerDay(start: LocalDate, end: LocalDate): Flow<Map<LocalDate, Int>> =
        analyticsDao.getSessionsPerDayInRange(start, end)
            .map { rows -> rows.associate { it.scheduledDate to it.sessions } }
            .flowOn(ioDispatcher)

    /** Completed sets with the RPE they were programmed at, resolved here via
     *  `ProgressionEngine.targetRpeForSet` from the slot's strategy and the set's position. */
    fun getRpeSamples(start: LocalDate, end: LocalDate): Flow<List<RpeSample>> =
        analyticsDao.getRpeAdherenceRows(start, end, IMPORT_CUTOFF)
            .map { rows ->
                rows.map { row ->
                    val strategy = parseStrategy(row.progressionStrategyJson)
                    // Target source mirrors AnalyticsCalculator and AiReportEngine.resolveTargetRpe:
                    // the strategy's RPE wins, then the slot's own, then 8.0.
                    val topSetTarget = ProgressionStrategyParser.targetRpe(strategy)
                        ?: row.targetRpe
                        ?: DEFAULT_TARGET_RPE
                    RpeSample(
                        date = row.scheduledDate,
                        actualRpe = row.rpe,
                        targetRpe = ProgressionEngine.targetRpeForSet(
                            strategy = strategy,
                            topSetTargetRpe = topSetTarget,
                            setNumber = row.setNumber
                        )
                    )
                }
            }
            .flowOn(ioDispatcher)

    /** Parsed per JSON string: thousands of rows over a few dozen distinct strategies.
     *  `ConcurrentHashMap` because two collections can overlap on the IO dispatcher. */
    private val strategyCache = ConcurrentHashMap<String, ProgressionStrategy>()

    private fun parseStrategy(json: String?): ProgressionStrategy? =
        json?.takeIf { it.isNotBlank() }?.let { raw ->
            strategyCache[raw] ?: ProgressionStrategyParser.parseOrNull(raw)
                ?.also { strategyCache[raw] = it }
        }

    // The `> 0.0` guard is the one-rep row logged without a weight, which must fall through
    // rather than become a 0 kg PR.
    private fun heaviestSingle(candidates: List<AnalyticsDao.RepMaxCandidate>): Double? =
        candidates.filter { it.reps == 1 }
            .maxOfOrNull { it.maxWeight }
            ?.takeIf { it > 0.0 }

    /** Heaviest measured single, else the best e1RM inside the reliable ceiling.
     *  Kept for its tests' sake (owner 2026-08-13, `AnalyticsRepositoryTest`). */
    suspend fun getActualPR(exerciseId: Long): Double? = withContext(ioDispatcher) {
        val candidates = analyticsDao.getRepMaxCandidates(exerciseId, IMPORT_CUTOFF)
        if (candidates.isEmpty()) return@withContext null

        // getRepMaxCandidates now groups by reps AND rpe, so a rep count can appear several
        // times — once per RPE it was logged at. `find` would have taken whichever row came
        // first; these take the best across all of them.

        // A single is a MEASURED PR, not an estimate: the R2 ceiling must not touch it.
        heaviestSingle(candidates)?.let { return@withContext it }

        // Best estimated PR over the same rep range every other card uses; was `2..5`, a fourth
        // definition of "PR" on one screen.
        val bestE1RM = candidates
            .filter { it.reps in 2..OneRMCalculator.E1RM_RELIABLE_REP_CEILING }
            .maxOfOrNull { OneRMCalculator.estimate1RM(it.maxWeight, it.reps, it.rpe) }
            ?: 0.0

        if (bestE1RM > 0.0) return@withContext bestE1RM

        // No reliable set exists, so no honest PR to report. `null` is honest; the stored-column
        // fallback this replaced is why a 13-rep set once read as the all-time PR.
        null
    }

    suspend fun getRawPrSetsForExercises(exerciseIds: List<Long>): List<RawPrSet> =
        withContext(ioDispatcher) {
            if (exerciseIds.isEmpty()) emptyList()
            else exerciseIds.chunked(SQLITE_IN_CHUNK).flatMap {
                analyticsDao.getRawPrSetsForExercises(it, IMPORT_CUTOFF)
            }
        }

}

