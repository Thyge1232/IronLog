package com.example.mymenuapp.data.repository

import androidx.compose.runtime.Immutable
import com.example.mymenuapp.data.local.AnalyticsChunk
import com.example.mymenuapp.data.local.AnalyticsDao
import com.example.mymenuapp.data.local.BlockSetRow
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.local.DailyRawSet
import com.example.mymenuapp.data.local.ExerciseAggregate
import com.example.mymenuapp.data.local.PeriodSummaryStats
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
import com.example.mymenuapp.domain.RotationSession
import com.example.mymenuapp.domain.RpeSample
import com.example.mymenuapp.domain.Session1RMPoint
import com.example.mymenuapp.domain.SessionReadiness
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton


data class PeriodComparison(
    val currentWorkouts: Int,
    val previousWorkouts: Int,
    val currentVolume: Double,
    val previousVolume: Double,
    val volumeChange: Float,
    val intensityChange: Float,
    val oneRMChange: Float,
    val stagnationLevel: StagnationStatus,
    /** False when the previous period holds no sessions; every change field is then 0f, which
     *  is not the same as "no change". */
    val hasPreviousBaseline: Boolean
)

enum class StagnationStatus {
    PROGRESSING,
    PLATEAU,
    SLOWING,
    REGRESSING,
    NO_DATA,
    INSUFFICIENT_DATA
}

/** Which signal put the verdict where it is: `||` lets a volume collapse alone reach REGRESSING
 *  while strength climbs, and the coach text must name what actually moved. */
enum class StagnationTrigger { VOLUME, STRENGTH, BOTH, NONE }

/** The verdict with the two figures it came from: the screen must print these windows' numbers,
 *  never a peak over a different window (4 weeks once read "PROGRESSING" over "-8.1kg"). */
data class StagnationReading(
    val status: StagnationStatus,
    /** Mean daily-top-set e1RM, recent minus previous window, in kg — same basis as the EMA and
     *  Form Gap, deliberately not the peak. */
    val oneRMChangeKg: Float,
    /** Weekly-normalised volume, recent vs previous, in percent. */
    val volumeChangePercent: Float,
    val trigger: StagnationTrigger,
    /** False when there is no previous window to compare against, so the caller can show "—". */
    val hasBaseline: Boolean
) {
    companion object {
        fun insufficient() = StagnationReading(
            status = StagnationStatus.INSUFFICIENT_DATA,
            oneRMChangeKg = 0f,
            volumeChangePercent = 0f,
            trigger = StagnationTrigger.NONE,
            hasBaseline = false
        )
    }
}
@Immutable
data class MuscleVolumeStats(
    val muscleGroup: MuscleGroup,
    val hardSets: Int,
    val totalSets: Int,
    /** Tonnage, counted in full for every primary muscle, so it sums above session tonnage;
     *  used only to rank heatmap rows. */
    val volume: Double
)


@Singleton
class AnalyticsRepository @Inject constructor(
    private val analyticsDao: AnalyticsDao,
    private val workoutDao: WorkoutDao,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
) {

    private companion object {
        /** Pre-import history was never "completed" in this app's sense; queries requiring
         *  isCompleted exempt rows before this date. */
        val IMPORT_CUTOFF: LocalDate = LocalDate.of(2026, 4, 23)

        /** Same fallback as AnalyticsCalculator and AiReportEngine.resolveTargetRpe. */
        const val DEFAULT_TARGET_RPE = 8.0f

        /** `ignoreUnknownKeys`: a strategy written by a newer build must not take the whole
         *  RPE figure down with it. */
        val strategyJson = Json { ignoreUnknownKeys = true }

        const val PROGRESSING_1RM_THRESHOLD = 2.5f
        const val REGRESSING_1RM_THRESHOLD = -5f
        const val SLOWING_1RM_THRESHOLD = -2.5f
        const val PROGRESSING_VOLUME_THRESHOLD = 5f
        const val REGRESSING_VOLUME_THRESHOLD = -10f
        const val SLOWING_VOLUME_THRESHOLD = -5f
    }
    /** @param expectVolumeDrop true in a deload: neutralises the volume signal, or a planned
     *  drop is diagnosed as a regression and answered with another deload. */
    private fun evaluateStagnationStatus(
        volumeChange: Float,
        oneRMChange: Float,
        currentWorkouts: Int,
        previousWorkouts: Int,
        expectVolumeDrop: Boolean = false
    ): StagnationStatus {
        if (previousWorkouts == 0 && currentWorkouts == 0) return StagnationStatus.NO_DATA
        if (previousWorkouts == 0 || currentWorkouts == 0) return StagnationStatus.INSUFFICIENT_DATA
        val volumeSignal = if (expectVolumeDrop) 0f else volumeChange
        return when {
            volumeSignal < REGRESSING_VOLUME_THRESHOLD || oneRMChange < REGRESSING_1RM_THRESHOLD
                -> StagnationStatus.REGRESSING
            volumeSignal < SLOWING_VOLUME_THRESHOLD || oneRMChange < SLOWING_1RM_THRESHOLD
                -> StagnationStatus.SLOWING
            volumeSignal > PROGRESSING_VOLUME_THRESHOLD || oneRMChange > PROGRESSING_1RM_THRESHOLD
                -> StagnationStatus.PROGRESSING
            else -> StagnationStatus.PLATEAU
        }
    }

    /** Which side of `||` in [evaluateStagnationStatus] fired; kept beside the thresholds so the
     *  coach text cannot name a signal that did not fire. */
    private fun stagnationTrigger(
        status: StagnationStatus,
        volumeChange: Float,
        oneRMChange: Float,
        expectVolumeDrop: Boolean
    ): StagnationTrigger {
        val volumeSignal = if (expectVolumeDrop) 0f else volumeChange
        val (volumeFired, strengthFired) = when (status) {
            StagnationStatus.REGRESSING ->
                (volumeSignal < REGRESSING_VOLUME_THRESHOLD) to (oneRMChange < REGRESSING_1RM_THRESHOLD)
            StagnationStatus.SLOWING ->
                (volumeSignal < SLOWING_VOLUME_THRESHOLD) to (oneRMChange < SLOWING_1RM_THRESHOLD)
            StagnationStatus.PROGRESSING ->
                (volumeSignal > PROGRESSING_VOLUME_THRESHOLD) to (oneRMChange > PROGRESSING_1RM_THRESHOLD)
            // A plateau is the absence of both signals, and the two no-data states never got as
            // far as testing one. None of the three has a trigger to name.
            else -> false to false
        }
        return when {
            volumeFired && strengthFired -> StagnationTrigger.BOTH
            volumeFired -> StagnationTrigger.VOLUME
            strengthFired -> StagnationTrigger.STRENGTH
            else -> StagnationTrigger.NONE
        }
    }

    suspend fun getDayLabelsInRange(
        start: LocalDate,
        end: LocalDate
    ): Map<LocalDate, DayLabel> = withContext(ioDispatcher) {
        // scheduledDate is not unique; sorting puts completed rows last so they win the date.
        workoutDao.getDayTypesInRange(start, end)
            .sortedBy { it.isCompleted }
            .associate { it.scheduledDate to DayLabel(it.dayType, it.isCompleted) }
    }

    fun getVolumeChartData(startDate: LocalDate, weeks: Int, exerciseId: Long?): Flow<List<AnalyticsChunk>> {
        val endDate = LocalDate.now()
        val importDateCutoff = IMPORT_CUTOFF

        return if (weeks >= 52) {
            analyticsDao.getMonthlyVolumeTrends(startDate, endDate, exerciseId, importDateCutoff)
        } else {
            analyticsDao.getWeeklyVolumeTrends(startDate, endDate, exerciseId, importDateCutoff)
        }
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

            val exerciseKey = "${row.workoutId}_$exerciseId"
            val exercise = exerciseMap.getOrPut(exerciseKey) {
                ExerciseAggregate(
                    exercise = PlannedExercise(
                        id = exerciseId,
                        exerciseId = row.baseExerciseId,
                        workoutId = row.workoutIdRef,
                        order = row.order,
                        targetSets = row.targetSets,
                        targetReps = row.targetReps,
                        targetWeight = row.targetWeight,
                        targetRpe = row.targetRpe,
                        notes = row.exerciseNotes,
                        progressionStrategyJson = row.progressionStrategyJson,
                        nextSessionTargetWeight = row.nextSessionTargetWeight,
                        nextSessionTargetReps = row.nextSessionTargetReps,
                        nextSessionTargetRpe = row.nextSessionTargetRpe,
                        consecutiveFailures = row.consecutiveFailures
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
        analyticsDao.getExerciseFrequenciesInPeriod(start, end)
            .map { it.exerciseId to it.sessionCount }
    }
    // Tilføj i AnalyticsRepository.kt (øvelsesspecifik sammenligning, periode-responsiv):
    suspend fun comparePeriodsForExercise(
        exerciseId: Long,
        currentWeeks: Int,
        previousWeeks: Int = 0,
        expectVolumeDrop: Boolean = false
    ): PeriodComparison {
        val now = LocalDate.now()
        val prevWeeks = if (previousWeeks == 0) currentWeeks else previousWeeks
        val currentStart = now.minusWeeks(currentWeeks.toLong())
        val previousStart = now.minusWeeks((currentWeeks + prevWeeks).toLong())
        val previousEnd = now.minusWeeks(currentWeeks.toLong())
        val current = analyticsDao.getPeriodSummaryForExercise(exerciseId, currentStart, now)
            ?: PeriodSummaryStats.zero()
        val previous = analyticsDao.getPeriodSummaryForExercise(exerciseId, previousStart, previousEnd)
            ?: PeriodSummaryStats.zero()
        // Peaks come from peak1RMInRange, not from the summary's stored-column MAX — see there.
        val currentPeak = peak1RMInRange(currentStart, now, exerciseId)
        val previousPeak = peak1RMInRange(previousStart, previousEnd, exerciseId)
        val volumeChange = calculatePercentChange(current.totalVolume, previous.totalVolume)
        val oneRMChangeKg = calculateAbsoluteChange(currentPeak, previousPeak)
        val oneRMChangePct = calculatePercentChange(currentPeak ?: 0.0, previousPeak ?: 0.0)
        val stagnationLevel = evaluateStagnationStatus(
            volumeChange = volumeChange,
            oneRMChange = oneRMChangePct,
            currentWorkouts = current.workoutCount,
            previousWorkouts = previous.workoutCount,
            expectVolumeDrop = expectVolumeDrop
        )
        return PeriodComparison(
            currentWorkouts = current.workoutCount,
            previousWorkouts = previous.workoutCount,
            currentVolume = current.totalVolume,
            previousVolume = previous.totalVolume,
            volumeChange = volumeChange,
            intensityChange = calculatePercentChange(current.highIntensitySets, previous.highIntensitySets),
            oneRMChange = oneRMChangeKg,
            stagnationLevel = stagnationLevel,
            hasPreviousBaseline = previous.workoutCount > 0
        )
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
        val startDate = LocalDate.now().minusWeeks(weeks.toLong())
        return analyticsDao.getCompletedSetsSince(exerciseId, startDate)
            .map { it.toSession1RMPoints() }.flowOn(ioDispatcher)
    }

    fun getSession1RMProgressionFull(exerciseId: Long): Flow<List<Session1RMPoint>> =
        analyticsDao.getAllCompletedSets(exerciseId)
            .map { it.toSession1RMPoints() }.flowOn(ioDispatcher)

    /** Completed sessions with their program-day order, for
     *  [com.example.mymenuapp.domain.RotationCalculator]. */
    fun getCompletedSessionDays(
        programId: Long,
        since: LocalDate
    ): Flow<List<RotationSession>> =
        analyticsDao.getCompletedSessionDays(programId, since)
            .map { rows -> rows.map { RotationSession(it.scheduledDate, it.orderIndex) } }
            .flowOn(ioDispatcher)

    /** Post-session survey by date; whole-body by design — sleep/stress/fatigue belong to the
     *  day, not the selected lift. */
    fun getSessionReadiness(start: LocalDate, end: LocalDate): Flow<List<SessionReadiness>> =
        analyticsDao.getSessionReadinessInRange(start, end)
            .map { rows ->
                rows.map { row ->
                    SessionReadiness(
                        date = row.scheduledDate,
                        sleepQuality = row.sleepQuality,
                        lifeStress = row.lifeStress,
                        sessionFatigue = row.sessionFatigueRating
                    )
                }
            }.flowOn(ioDispatcher)

    /** PR-07: the weigh-ins behind the relative-strength chart. Whole-body, like readiness. */
    fun getBodyweightInRange(start: LocalDate, end: LocalDate): Flow<List<BodyweightReading>> =
        analyticsDao.getBodyweightInRange(start, end)
            .map { rows ->
                rows.map { BodyweightReading(it.scheduledDate, it.bodyweightKg.toFloat()) }
            }.flowOn(ioDispatcher)

    suspend fun logBodyweight(date: LocalDate, weightKg: Double) = withContext(ioDispatcher) {
        val existing = workoutDao.getAnyWorkoutForDate(date)
        if (existing != null) {
            workoutDao.updateBodyweight(existing.id, weightKg)
        } else {
            val newWorkout = PlannedWorkout(
                scheduledDate = date,
                bodyweightKg = weightKg,
                isCompleted = false,
                programId = 0L,
                dayId = 0L,
                dayType = "REST"
            )
            workoutDao.insertWorkout(newWorkout)
        }
    }






    fun exportWorkoutDataFlow(
        start: LocalDate,
        end: LocalDate,
        legacyCutoff: LocalDate = IMPORT_CUTOFF
    ): Flow<List<WorkoutExerciseSetJoin>> {
        return analyticsDao.exportWorkoutDataFlow(start, end, legacyCutoff)
    }





    // ═══════════════════════════════════════════════════════════
    // FATIGUE GUARD
    // ═══════════════════════════════════════════════════════════

    /** Strength/volume verdict for one exercise with the figures behind it: the caller prints
     *  these numbers, not its own (see [StagnationReading]). */
    suspend fun detectStagnation(
        exerciseId: Long,
        weeks: Int = 4,
        expectVolumeDrop: Boolean = false
    ): StagnationReading {
        val now = LocalDate.now()
        val daysInPeriod = (weeks * 7).coerceAtLeast(14).toLong()
        val recentStart = now.minusDays(daysInPeriod)
        val olderStart = now.minusDays(daysInPeriod * 2)
        // One day short of recentStart. getVolumeForExerciseInRange uses an inclusive BETWEEN,
        // so an olderEnd equal to recentStart put the boundary day's volume in BOTH windows and
        // dragged volumeChange towards zero. The e1RM windows below are already disjoint.
        val olderEnd = recentStart.minusDays(1)

        // Both windows are daily top sets with e1RM recomputed from weight/reps/rpe — the same
        // basis as the strength chart and Form Gap. `first()` avoids duplicating the top-set
        // subquery as a suspend variant.
        val points = analyticsDao.getCompletedSetsSince(exerciseId, olderStart)
            .first()
            .toSession1RMPoints()

        // Disjoint windows. The SQL used `>= recentStart` for one and an inclusive BETWEEN
        // ending on the same date for the other, so a session on the boundary counted twice.
        val recent = points.filter { !it.date.isBefore(recentStart) }
        val older = points.filter { !it.date.isBefore(olderStart) && it.date.isBefore(recentStart) }
        if (recent.size < 2) return StagnationReading.insufficient()
        if (older.isEmpty()) return StagnationReading.insufficient()

        val recentAvg = recent.map { it.raw1RM.toDouble() }.average()
        val olderAvg = older.map { it.raw1RM.toDouble() }.average()
        if (recentAvg <= 0.0 || olderAvg <= 0.0) return StagnationReading.insufficient()

        val oneRMChange = (((recentAvg - olderAvg) / olderAvg) * 100).toFloat()
        // The same two averages in kilos. The percent classifies, the kilos are printed, and
        // deriving both from one pair is the whole point — a sign disagreement between the
        // verdict and the figure beside it is now arithmetically impossible.
        val oneRMChangeKg = (recentAvg - olderAvg).toFloat()

        val weeksFactor = daysInPeriod / 7.0
        val recentWeeklyVolume = (analyticsDao.getVolumeForExerciseInRange(exerciseId, recentStart, now) ?: 0.0) / weeksFactor
        val olderWeeklyVolume = (analyticsDao.getVolumeForExerciseInRange(exerciseId, olderStart, olderEnd) ?: 0.0) / weeksFactor

        val volumeChange = calculatePercentChange(recentWeeklyVolume, olderWeeklyVolume)

        // Real session counts. This used to pass `previousWorkouts = 1` — a literal, invented
        // to slip past the zero-guard inside evaluateStagnationStatus. The guard is now
        // satisfied honestly: `older` is checked non-empty above, so its size is at least 1.
        val status = evaluateStagnationStatus(
            volumeChange = volumeChange,
            oneRMChange = oneRMChange,
            currentWorkouts = recent.size,
            previousWorkouts = older.size,
            expectVolumeDrop = expectVolumeDrop
        )
        return StagnationReading(
            status = status,
            oneRMChangeKg = oneRMChangeKg,
            volumeChangePercent = volumeChange,
            trigger = stagnationTrigger(status, volumeChange, oneRMChange, expectVolumeDrop),
            hasBaseline = true
        )
    }

    suspend fun comparePeriods(
        currentWeeks: Int,
        previousWeeks: Int = 0,
        expectVolumeDrop: Boolean = false
    ): PeriodComparison {
        val now = LocalDate.now()
        val prevWeeks = if (previousWeeks == 0) currentWeeks else previousWeeks

        val currentStart = now.minusWeeks(currentWeeks.toLong())
        val previousStart = now.minusWeeks((currentWeeks + prevWeeks).toLong())
        val previousEnd = now.minusWeeks(currentWeeks.toLong())

        val current = analyticsDao.getPeriodSummary(currentStart, now)
            ?: PeriodSummaryStats.zero()
        val previous = analyticsDao.getPeriodSummary(previousStart, previousEnd)
            ?: PeriodSummaryStats.zero()

        // Peaks come from peak1RMInRange, not from the summary's stored-column MAX — see there.
        val currentPeak = peak1RMInRange(currentStart, now, exerciseId = null)
        val previousPeak = peak1RMInRange(previousStart, previousEnd, exerciseId = null)
        val volumeChange = calculatePercentChange(current.totalVolume, previous.totalVolume)
        val oneRMChangeKg = calculateAbsoluteChange(currentPeak, previousPeak)               // til KPI (absolut)
        val oneRMChangePct = calculatePercentChange(currentPeak ?: 0.0, previousPeak ?: 0.0) // til stagnation
        val stagnationLevel = evaluateStagnationStatus(
            volumeChange = volumeChange,
            oneRMChange = oneRMChangePct,
            currentWorkouts = current.workoutCount,
            previousWorkouts = previous.workoutCount,
            expectVolumeDrop = expectVolumeDrop
        )
        return PeriodComparison(
            currentWorkouts = current.workoutCount,
            previousWorkouts = previous.workoutCount,
            currentVolume = current.totalVolume,
            previousVolume = previous.totalVolume,
            volumeChange = volumeChange,
            intensityChange = calculatePercentChange(current.highIntensitySets, previous.highIntensitySets),
            oneRMChange = oneRMChangeKg,
            stagnationLevel = stagnationLevel,
            hasPreviousBaseline = previous.workoutCount > 0
        )
    }

    fun getMuscleVolume(
        weekStart: LocalDate,
        weekEnd: LocalDate = weekStart.plusDays(6)
    ): Flow<List<MuscleVolumeStats>> {
        // 🔥 Eliminerer combine med allExercises. SQL JOIN'et håndterer relationen.
        return analyticsDao.getCompletedSetsForPeriod(weekStart, weekEnd).map { sets ->
            val accumulator = mutableMapOf<MuscleGroup, MuscleStatsAccumulator>()

            sets.forEach { set ->
                // Brug musklerne direkte fra SQL resultatsættet
                val muscles = set.primaryMuscles.ifEmpty { listOf(MuscleGroup.CORE) }

                muscles.forEach { muscle ->
                    val current = accumulator.getOrDefault(muscle, MuscleStatsAccumulator())
                    accumulator[muscle] = current.copy(
                        // AI-6 SSOT: HardSetConstants gates the hard sets, so this count
                        // matches the AI prompt exactly.
                        hardSets = current.hardSets + if (
                            HardSetConstants.isHardSet(
                                rpe = set.rpe,
                                isCompleted = true // guaranteed by the query's WHERE clause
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

    /** Peak e1RM in a range, recomputed from raw sets and bounded by
     *  [OneRMCalculator.E1RM_RELIABLE_REP_CEILING]; the stored column is never read. */
    private suspend fun peak1RMInRange(
        start: LocalDate,
        end: LocalDate,
        exerciseId: Long?
    ): Double? {
        val candidates = analyticsDao.getPeakCandidatesInRange(
            startDate = start,
            endDate = end,
            exerciseId = exerciseId,
            repCeiling = OneRMCalculator.E1RM_RELIABLE_REP_CEILING
        )
        var best = 0.0
        candidates.forEach { candidate ->
            val e1rm = OneRMCalculator.estimate1RM(candidate.maxWeight, candidate.reps, candidate.rpe)
            if (e1rm > best) best = e1rm
        }
        return best.takeIf { it > 0.0 }
    }

    private fun calculatePercentChange(current: Number, previous: Number): Float {
        val curr = current.toDouble()
        val prev = previous.toDouble()
        if (prev == 0.0) return 0f
        return (((curr - prev) / prev) * 100).toFloat()
    }

    private fun calculateAbsoluteChange(current: Double?, previous: Double?): Float {
        if (current == null || previous == null) return 0f
        return (current - previous).toFloat()
    }

    suspend fun getAllUsedExerciseIds(): List<Long> =
        withContext(ioDispatcher) {
            analyticsDao.getAllUsedExerciseIds()
        }

    /** Best e1RM per day per exercise, recomputed from raw sets, for the AI export's strength
     *  trend. */
    suspend fun getExtended1RMTrendData(
        exerciseIds: Set<Long>,
        start: LocalDate,
        end: LocalDate
    ): Map<Long, List<Pair<LocalDate, Double>>> = withContext(ioDispatcher) {
        analyticsDao.getExtended1RMCandidates(
            exerciseIds = exerciseIds.toList(),
            start = start,
            end = end,
            repCeiling = OneRMCalculator.E1RM_RELIABLE_REP_CEILING
        )
            .groupBy { it.exerciseId }
            .mapValues { (_, rows) ->
                rows.groupBy { it.date }
                    .mapNotNull { (date, sameDay) ->
                        val best = sameDay.maxOf {
                            OneRMCalculator.estimate1RM(it.maxWeight, it.reps, it.rpe)
                        }
                        if (best > 0.0) date to best else null
                    }
                    .sortedBy { it.first }
            }
    }

    /** Every completed set worth scoring, all of history: a record only means something against
     *  everything before it. Window narrowing happens in `PrCalculator.recent`. */
    suspend fun getSetRowsForPrs(): List<PrCalculator.SetRow> = withContext(ioDispatcher) {
        val ids = analyticsDao.getAllUsedExerciseIds()
        if (ids.isEmpty()) return@withContext emptyList()

        analyticsDao.getExtended1RMCandidates(
            exerciseIds = ids,
            start = LocalDate.of(2000, 1, 1),
            end = LocalDate.now(),
            repCeiling = OneRMCalculator.E1RM_RELIABLE_REP_CEILING
        ).map {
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

    /** Completed session lengths in a window; nulls must survive the mapping — they are the
     *  window's untimed sessions, and dropping them inflates the mean. */
    fun getSessionDurations(start: LocalDate, end: LocalDate): Flow<List<Long?>> =
        analyticsDao.getSessionDurationsInRange(start, end)
            .map { rows -> rows.map { it.durationMinutes } }
            .flowOn(ioDispatcher)

    /** Completed sets with the RPE they were programmed at, resolved here via
     *  `ProgressionEngine.targetRpeForSet` from the slot's strategy and the set's position. */
    fun getRpeSamples(start: LocalDate, end: LocalDate): Flow<List<RpeSample>> =
        analyticsDao.getRpeAdherenceRows(start, end)
            .map { rows ->
                rows.map { row ->
                    val strategy = parseStrategy(row.progressionStrategyJson)
                    // Target source mirrors AnalyticsCalculator and AiReportEngine.resolveTargetRpe:
                    // the strategy's RPE wins, then the slot's own, then 8.0.
                    val topSetTarget = (strategy as? ProgressionStrategy.RpeAuto)?.targetRpe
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
            strategyCache[raw] ?: runCatching {
                strategyJson.decodeFromString<ProgressionStrategy>(raw)
            }.getOrNull()?.also { strategyCache[raw] = it }
        }

    /** Heaviest set actually performed at one rep — a measured 1RM, never an estimate; no
     *  reliability ceiling applies. [getActualPR] is kept for its tests' sake (owner 2026-08-13,
     *  `AnalyticsRepositoryTest`). */
    suspend fun getMeasuredSingle(exerciseId: Long): Double? = withContext(ioDispatcher) {
        heaviestSingle(analyticsDao.getRepMaxCandidates(exerciseId))
    }

    // Shared so the two callers cannot drift on what "a single" means. The `> 0.0` guard is the
    // one-rep row logged without a weight, which must fall through rather than become a 0 kg PR.
    private fun heaviestSingle(candidates: List<AnalyticsDao.RepMaxCandidate>): Double? =
        candidates.filter { it.reps == 1 }
            .maxOfOrNull { it.maxWeight }
            ?.takeIf { it > 0.0 }

    suspend fun getActualPR(exerciseId: Long): Double? = withContext(ioDispatcher) {
        val candidates = analyticsDao.getRepMaxCandidates(exerciseId)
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
            else analyticsDao.getRawPrSetsForExercises(exerciseIds)
        }

    suspend fun getBlockSetsForExercises(exerciseIds: List<Long>): List<BlockSetRow> =
        withContext(ioDispatcher) {
            if (exerciseIds.isEmpty()) emptyList()
            else analyticsDao.getBlockSetsForExercises(exerciseIds)
        }

}

