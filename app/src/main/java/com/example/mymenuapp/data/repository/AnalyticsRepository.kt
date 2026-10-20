package com.example.mymenuapp.data.repository

import androidx.compose.runtime.Immutable
import com.example.mymenuapp.data.local.AnalyticsChunk
import com.example.mymenuapp.data.local.AnalyticsDao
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
    /**
     * False when the previous period holds no sessions to compare against. Every change field
     * above is 0f in that case — calculatePercentChange returns 0 for a zero denominator — so
     * without this flag "no baseline" and "no change" are the same number on screen.
     */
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

/**
 * Which of the two signals put the verdict where it is.
 *
 * The classification combines volume and strength with `||`, so a volume collapse alone reaches
 * REGRESSING while the strength trend is still climbing. That is a true fact about the block and
 * a false thing to call "regressing" without saying what regressed — on a real 12-week window
 * this screen printed "REGRESSING" directly above "+6.2kg". Carrying the trigger lets the coach
 * text name the signal that actually moved, instead of asserting a strength verdict the kilos
 * beside it contradict.
 */
enum class StagnationTrigger { VOLUME, STRENGTH, BOTH, NONE }

/**
 * The verdict together with the two figures it was computed from.
 *
 * It returns the numbers because throwing them away is what broke the screen: the word came from
 * these windows, and the kilos printed in the very same sentence came from a *peak* comparison
 * over different windows. Two statistics, one sentence, and no mechanism forcing them to agree —
 * so 4 weeks read "PROGRESSING" over "-8.1kg". Anything that shows the verdict must show these
 * figures and no others.
 */
data class StagnationReading(
    val status: StagnationStatus,
    /**
     * Mean daily-top-set e1RM, recent window minus previous, in kg. The same basis as the EMA
     * trend line and Form Gap — deliberately NOT the peak, which moves on a single heavy single
     * and calls a block that stopped taking them a regression.
     */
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
    /**
     * Tonnage attributed to this muscle. A set counts in FULL for every primary muscle it
     * trains, so these deliberately sum to more than the session's actual tonnage — a bench
     * press set is real work for both chest and triceps. Used only to rank the heatmap rows;
     * do not surface it as a volume figure without deciding what it should mean first.
     */
    val volume: Double
)


@Singleton
class AnalyticsRepository @Inject constructor(
    private val analyticsDao: AnalyticsDao,
    private val workoutDao: WorkoutDao,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
) {

    private companion object {
        /**
         * The day the pre-existing training history was imported from another app. Rows before
         * it were never "completed" in this app's sense, so queries that require isCompleted
         * exempt them. One business rule — it used to be spelled out at three call sites.
         */
        val IMPORT_CUTOFF: LocalDate = LocalDate.of(2026, 4, 23)

        /** Same fallback as AnalyticsCalculator and AiReportEngine.resolveTargetRpe. */
        const val DEFAULT_TARGET_RPE = 8.0f

        /**
         * `ignoreUnknownKeys` because a strategy written by a newer build must not take the
         * whole RPE figure down with it — an unparseable row falls back to the slot's own
         * targetRpe, which is the honest degradation.
         */
        val strategyJson = Json { ignoreUnknownKeys = true }

        const val PROGRESSING_1RM_THRESHOLD = 2.5f
        const val REGRESSING_1RM_THRESHOLD = -5f
        const val SLOWING_1RM_THRESHOLD = -2.5f
        const val PROGRESSING_VOLUME_THRESHOLD = 5f
        const val REGRESSING_VOLUME_THRESHOLD = -10f
        const val SLOWING_VOLUME_THRESHOLD = -5f
    }
    /**
     * @param expectVolumeDrop true when the lifter is in a deload block. A deload IS a large
     *   planned volume drop, and the volume thresholds below fire on volume ALONE — so without
     *   this the app diagnosed a deload as a regression and recommended a deload. When set, the
     *   volume signal is neutralised entirely (it must not read as progress either) and the
     *   verdict rests on the strength trend, which is the thing a deload is not supposed to
     *   damage.
     */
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

    /**
     * Which side of the `||` in [evaluateStagnationStatus] actually fired.
     *
     * Kept next to the thresholds it re-tests rather than derived at the call site, so the two
     * cannot drift: a threshold moved here without moving there would leave the coach text
     * naming a signal that did not fire.
     */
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

    suspend fun getCompletedDayTypesInRange(
        start: LocalDate,
        end: LocalDate
    ): Map<LocalDate, String> = withContext(ioDispatcher) {
        analyticsDao.getCompletedDayTypesInRange(start, end)
            .associate { it.scheduledDate to it.dayType }
    }

    suspend fun getDayLabelsInRange(
        start: LocalDate,
        end: LocalDate
    ): Map<LocalDate, DayLabel> = withContext(ioDispatcher) {
        workoutDao.getDayTypesInRange(start, end)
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

    /**
     * Raw sets in, one point per training day out — the day's best set, by an e1RM this function
     * computes itself.
     *
     * R2: both halves of that sentence changed here. The day's representative used to be picked
     * in SQL by ranking on the STORED `estimated1RM` column, and the rep range was unbounded, so
     * a 13-rep set could speak for a day and the number it spoke with was one this very function
     * refuses to trust. On 11 August 2026 that made Hip Abduction's day read 135.1 off a 13-rep
     * set, while `getActualPR` — through an unfiltered fallback — reported the same set as the
     * all-time PR to compare against.
     *
     * Now the selection and the value are one computation, in one place, and nothing on this path
     * reads the stored column.
     *
     * **No rep ceiling here — that is deliberate, and it is the owner's call.** `getActualPR` is
     * bounded by `E1RM_RELIABLE_REP_CEILING`, because a PR is a claim about a best. The curve is
     * not: it is a record of what was done, and the owner chose to keep every session on it rather
     * than lose most of an accessory's history. Measured on their data, a 12-rep ceiling would
     * have cut the Crunches curve from eight points to two — the lift is programmed at 17 to 20
     * reps, so almost every session would have vanished.
     *
     * The consequence has to be known rather than discovered: the curve can now plot a point ABOVE
     * the PR line, because the point may come from a rep range the PR refuses to count. See the
     * note on R2 in `docs/analytics/implementation_log.md`.
     */
    private fun List<DailyRawSet>.toSession1RMPoints(): List<Session1RMPoint> =
        mapNotNull { raw ->
            // P0: ALWAYS recompute e1RM from weight/reps/rpe — never trust the stored
            // column. The column goes stale when RPE is filled in AFTER the set was saved
            // (updateRpe did not recompute it), so a 110x8@8.0 set logged RPE-less keeps a
            // no-RPE e1RM forever and prints as a fake Form Gap dip. Recomputing here makes
            // the read path the single source of truth: pre-RPE rows (rpe=null) sit on the
            // no-RPE scale consistently, RPE rows on the RPE scale consistently. The RPE
            // on/off step at the boundary then reads as progress (coerceAtLeast(0) = 0 gap),
            // not as fatigue. No migration, no history rewrite — the chart is corrected live.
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

    /**
     * Completed sessions paired with the order of the program day they ran, for inferring where
     * the current rotation began. See [com.example.mymenuapp.domain.RotationCalculator].
     */
    fun getCompletedSessionDays(
        programId: Long,
        since: LocalDate
    ): Flow<List<RotationSession>> =
        analyticsDao.getCompletedSessionDays(programId, since)
            .map { rows -> rows.map { RotationSession(it.scheduledDate, it.orderIndex) } }
            .flowOn(ioDispatcher)

    /**
     * The post-session survey over a date range. Whole-body by design — sleep, stress and how
     * hard a session felt are properties of the day, not of whichever lift is selected above.
     */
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

    /**
     * The strength/volume verdict for one exercise, WITH the figures behind it.
     *
     * Returns a [StagnationReading] rather than a bare status because the caller has to print
     * the same numbers this used to compute and discard — see the type's own note.
     */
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

        // Both windows are built from daily top sets with e1RM RECOMPUTED from weight/reps/rpe,
        // the same basis as the strength chart and Form Gap. The SQL this replaces averaged
        // MAX(s.estimated1RM) — the stored column — so the verdict box could recommend a deload
        // off numbers that no other part of the screen agreed with. `first()` reads the Flow
        // once; duplicating its twenty-line top-set subquery as a suspend variant would be the
        // worse trade.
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
                        // AI-6 SSOT: hard-set gate via HardSetConstants (single source), so the
                        // heatmap count matches the AI-prompt count exactly. isCompleted = true
                        // is guaranteed by getCompletedSetsForPeriod's WHERE s.isCompleted = 1 —
                        // the row-type no longer carries the gate.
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

    /**
     * Peak e1RM in a range, recomputed from raw sets on the SSOT formula and filtered to reps
     * the estimator is actually validated for. Replaces `PeriodSummaryStats.peak1RM`, which
     * reads the stored e1RM column — stale whenever an RPE was added after the set was saved —
     * and had no rep ceiling, so one 15-rep back-off set could set a phantom period peak and
     * make the next block look like a regression.
     */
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

    /**
     * Best e1RM per day per exercise, recomputed from raw sets. Feeds the AI export's strength
     * trend, which previously read the stored e1RM column — the one every chart on the analytics
     * screen deliberately avoids.
     */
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

    /**
     * Every completed set worth scoring, over all of history, for [PrCalculator].
     *
     * All of history on purpose, and not the selected period: a record only means something
     * against everything before it, so narrowing the query would turn the first session in any
     * window into a PR. The window is applied afterwards, by `PrCalculator.recent`.
     *
     * Reuses `getExtended1RMCandidates`, which groups by date, exercise, reps and RPE — so one
     * session arrives as several rows. Collapsing them is the calculator's job, not this one's. The date floor is 2000-01-01
     * rather than `LocalDate.MIN`: the column is a stored ISO string, and comparing against a
     * year-zero date is a string comparison nobody should have to reason about.
     */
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

    /**
     * Training days in a window, with the session count on each. Feeds
     * [com.example.mymenuapp.domain.TrainingFrequencyCalculator].
     */
    fun getSessionsPerDay(start: LocalDate, end: LocalDate): Flow<Map<LocalDate, Int>> =
        analyticsDao.getSessionsPerDayInRange(start, end)
            .map { rows -> rows.associate { it.scheduledDate to it.sessions } }
            .flowOn(ioDispatcher)

    /**
     * Every completed session in a window, as its recorded length or null. Feeds
     * [com.example.mymenuapp.domain.SessionDurationCalculator].
     *
     * The nulls are the point and must survive the mapping: they are the window's untimed
     * sessions, and dropping them here would turn a mean over 10 of 18 into a mean over 10 of 10.
     */
    fun getSessionDurations(start: LocalDate, end: LocalDate): Flow<List<Long?>> =
        analyticsDao.getSessionDurationsInRange(start, end)
            .map { rows -> rows.map { it.durationMinutes } }
            .flowOn(ioDispatcher)

    /**
     * Every completed set in a window, paired with the RPE it was programmed at.
     *
     * The target is resolved HERE rather than being handed to the screen raw, because resolving
     * it needs both the slot's strategy JSON and the set's position, and that is exactly the pair
     * of facts three separate call sites got wrong in three different ways before
     * `ProgressionEngine.targetRpeForSet` existed.
     */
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

    /**
     * Cached because the same JSON string repeats on every set of a slot and across every session
     * of a program — a 12-week window is thousands of rows over a few dozen distinct strategies,
     * and parsing each row's JSON separately is the difference between a flow that lands and one
     * that hitches every time a period chip is pressed.
     *
     * `ConcurrentHashMap` because the flow runs on the IO dispatcher and nothing stops two
     * collections (the two windows, or a re-collection after a chip press) overlapping.
     */
    private val strategyCache = ConcurrentHashMap<String, ProgressionStrategy>()

    private fun parseStrategy(json: String?): ProgressionStrategy? =
        json?.takeIf { it.isNotBlank() }?.let { raw ->
            strategyCache[raw] ?: runCatching {
                strategyJson.decodeFromString<ProgressionStrategy>(raw)
            }.getOrNull()?.also { strategyCache[raw] = it }
        }

    /**
     * The heaviest set actually performed at ONE rep — a measured 1RM, never an estimate.
     *
     * R7: the Strength card's dashed line is drawn from this alone, and a lift without a single
     * gets no line at all. Two questions — "what is a measured 1RM" and "what is this lift's best,
     * however it was reached" — were one function, and the line answered the wrong one.
     *
     * Splitting them left [getActualPR] with no production caller. **The owner decided on
     * 2026-08-13 to keep it**, against this repo's usual habit of deleting dead code with the thing
     * it belonged to: its nine tests are the only guard that R2's unbounded fallback stays gone,
     * and one of them is written as exactly that trap. If you are here to remove an unused
     * function, that is the reason not to — read `AnalyticsRepositoryTest` before deciding again.
     */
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

        // 1. Tjek for faktisk 1-rep max (hvor weight er king)
        //
        // R2: this branch is untouched by the ceiling on purpose. A single is a MEASURED PR, not
        // an estimate, so no reliability bound applies to it.
        heaviestSingle(candidates)?.let { return@withContext it }

        // 2. Best estimated PR, over the SAME rep range every other card uses.
        //
        // R2: was `2..5`. That was a fourth definition of "PR" on one screen — Recent PRs took
        // 1..12, the curve took anything, and this took 2..5 — so the three could not agree, and
        // "x kg from PR" subtracted a 2-to-5-rep best from an all-rep latest. For a lift trained
        // at ten and eleven reps the gap was mostly an artefact of rep range.
        val bestE1RM = candidates
            .filter { it.reps in 2..OneRMCalculator.E1RM_RELIABLE_REP_CEILING }
            .maxOfOrNull { OneRMCalculator.estimate1RM(it.maxWeight, it.reps, it.rpe) }
            ?: 0.0

        if (bestE1RM > 0.0) return@withContext bestE1RM

        // 3. No reliable set exists, so there is no honest PR to report.
        //
        // R2: this used to fall back to `getMaxEstimated1RM`, the stored column with neither a
        // rep ceiling nor a window. That is how a 13-rep set became the "135.1 kg" PR the curve
        // was measured against while refusing to plot the very session it came from. Reaching
        // here now means the lift has no set at 12 reps or fewer, and an unbounded maximum is the
        // worst possible answer to that: it would reinstate exactly the number the ceiling exists
        // to exclude. `null` is honest, and the caller already handles it by falling back to the
        // plotted maximum — which is itself now bounded by the same ceiling.
        null
    }

    suspend fun getRawPrSetsForExercises(exerciseIds: List<Long>): List<RawPrSet> =
        withContext(ioDispatcher) {
            if (exerciseIds.isEmpty()) emptyList()
            else analyticsDao.getRawPrSetsForExercises(exerciseIds)
        }

}

