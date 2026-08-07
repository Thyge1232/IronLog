package com.example.mymenuapp.data.repository

import androidx.compose.runtime.Immutable
import com.example.mymenuapp.data.local.AnalyticsChunk
import com.example.mymenuapp.data.local.AnalyticsDao
import com.example.mymenuapp.data.local.DailyRawSet
import com.example.mymenuapp.data.local.ExerciseAggregate
import com.example.mymenuapp.data.local.PeriodSummaryStats
import com.example.mymenuapp.data.local.WorkoutAggregate
import com.example.mymenuapp.data.local.WorkoutExerciseSetJoin
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.domain.OneRMCalculator
import com.example.mymenuapp.domain.Session1RMPoint
import com.example.mymenuapp.domain.SessionReadiness
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton


data class PeriodComparison(
    val currentWorkouts: Int,
    val previousWorkouts: Int,
    val currentVolume: Double,
    val previousVolume: Double,
    val volumeChange: Float,
    val frequencyChange: Float,
    val intensityChange: Float,
    val oneRMChange: Float,
    val stagnationLevel: StagnationStatus
)

enum class StagnationStatus {
    PROGRESSING,
    PLATEAU,
    SLOWING,
    REGRESSING,
    NO_DATA,
    INSUFFICIENT_DATA
}
@Immutable
data class MuscleVolumeStats(
    val muscleGroup: MuscleGroup,
    val hardSets: Int,
    val totalSets: Int,
    val volume: Double,
    val max1RM: Double?
)


@Singleton
class AnalyticsRepository @Inject constructor(
    private val analyticsDao: AnalyticsDao,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
) {

    private companion object {
        const val PROGRESSING_1RM_THRESHOLD = 2.5f
        const val REGRESSING_1RM_THRESHOLD = -5f
        const val SLOWING_1RM_THRESHOLD = -2.5f
        const val PROGRESSING_VOLUME_THRESHOLD = 5f
        const val REGRESSING_VOLUME_THRESHOLD = -10f
        const val SLOWING_VOLUME_THRESHOLD = -5f
    }
    private fun evaluateStagnationStatus(
        volumeChange: Float,
        oneRMChange: Float,
        currentWorkouts: Int,
        previousWorkouts: Int
    ): StagnationStatus {
        if (previousWorkouts == 0 && currentWorkouts == 0) return StagnationStatus.NO_DATA
        if (previousWorkouts == 0 || currentWorkouts == 0) return StagnationStatus.INSUFFICIENT_DATA
        return when {
            volumeChange < REGRESSING_VOLUME_THRESHOLD || oneRMChange < REGRESSING_1RM_THRESHOLD
                -> StagnationStatus.REGRESSING
            volumeChange < SLOWING_VOLUME_THRESHOLD || oneRMChange < SLOWING_1RM_THRESHOLD
                -> StagnationStatus.SLOWING
            volumeChange > PROGRESSING_VOLUME_THRESHOLD || oneRMChange > PROGRESSING_1RM_THRESHOLD
                -> StagnationStatus.PROGRESSING
            else -> StagnationStatus.PLATEAU
        }
    }

    suspend fun getCompletedDayTypesInRange(
        start: LocalDate,
        end: LocalDate
    ): Map<LocalDate, String> = withContext(ioDispatcher) {
        analyticsDao.getCompletedDayTypesInRange(start, end)
            .associate { it.scheduledDate to it.dayType }
    }
    fun getVolumeChartData(startDate: LocalDate, weeks: Int, exerciseId: Long?): Flow<List<AnalyticsChunk>> {
        val endDate = LocalDate.now()
        val importDateCutoff = LocalDate.of(2026, 4, 23)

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
            legacyCutoff = LocalDate.of(2026, 4, 23)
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
                        note = row.setNote ?: "",
                        isAutoGenerated = row.isAutoGenerated ?: false,
                        volume = row.volume ?: 0.0,
                        estimated1RM = row.estimated1RM ?: 0.0,
                        painLevel = row.painLevel,
                        painLocation = row.painLocation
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
        previousWeeks: Int = 0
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
            previousWorkouts = previous.workoutCount
        )
        return PeriodComparison(
            currentWorkouts = current.workoutCount,
            previousWorkouts = previous.workoutCount,
            currentVolume = current.totalVolume,
            previousVolume = previous.totalVolume,
            volumeChange = volumeChange,
            frequencyChange = calculatePercentChange(current.workoutCount, previous.workoutCount),
            intensityChange = calculatePercentChange(current.highIntensitySets, previous.highIntensitySets),
            oneRMChange = oneRMChangeKg,
            stagnationLevel = stagnationLevel
        )
    }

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
                topRpe = raw.rpe
            )
        }

    fun getSession1RMProgression(exerciseId: Long, weeks: Int): Flow<List<Session1RMPoint>> {
        val startDate = LocalDate.now().minusWeeks(weeks.toLong())
        return analyticsDao.getDailyTopSets(exerciseId, startDate)
            .map { it.toSession1RMPoints() }.flowOn(ioDispatcher)
    }

    fun getSession1RMProgressionFull(exerciseId: Long): Flow<List<Session1RMPoint>> =
        analyticsDao.getAllDailyTopSets(exerciseId)
            .map { it.toSession1RMPoints() }.flowOn(ioDispatcher)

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






    fun exportWorkoutDataFlow(
        start: LocalDate,
        end: LocalDate,
        legacyCutoff: LocalDate = LocalDate.of(2026, 4, 23) // 🚨 Din faktiske import dato
    ): Flow<List<WorkoutExerciseSetJoin>> {
        return analyticsDao.exportWorkoutDataFlow(start, end, legacyCutoff)
    }





    // ═══════════════════════════════════════════════════════════
    // FATIGUE GUARD
    // ═══════════════════════════════════════════════════════════

    suspend fun detectStagnation(
        exerciseId: Long,
        weeks: Int = 4
    ): StagnationStatus {
        val now = LocalDate.now()
        val daysInPeriod = (weeks * 7).coerceAtLeast(14).toLong()
        val recentStart = now.minusDays(daysInPeriod)
        val olderStart = now.minusDays(daysInPeriod * 2)
        val olderEnd = now.minusDays(daysInPeriod)

        // Both windows are built from daily top sets with e1RM RECOMPUTED from weight/reps/rpe,
        // the same basis as the strength chart and Form Gap. The SQL this replaces averaged
        // MAX(s.estimated1RM) — the stored column — so the verdict box could recommend a deload
        // off numbers that no other part of the screen agreed with. `first()` reads the Flow
        // once; duplicating its twenty-line top-set subquery as a suspend variant would be the
        // worse trade.
        val points = analyticsDao.getDailyTopSets(exerciseId, olderStart)
            .first()
            .toSession1RMPoints()

        // Disjoint windows. The SQL used `>= recentStart` for one and an inclusive BETWEEN
        // ending on the same date for the other, so a session on the boundary counted twice.
        val recent = points.filter { !it.date.isBefore(recentStart) }
        val older = points.filter { !it.date.isBefore(olderStart) && it.date.isBefore(recentStart) }
        if (recent.size < 2) return StagnationStatus.INSUFFICIENT_DATA
        if (older.isEmpty()) return StagnationStatus.INSUFFICIENT_DATA

        val recentAvg = recent.map { it.raw1RM.toDouble() }.average()
        val olderAvg = older.map { it.raw1RM.toDouble() }.average()
        if (recentAvg <= 0.0 || olderAvg <= 0.0) return StagnationStatus.INSUFFICIENT_DATA

        val oneRMChange = (((recentAvg - olderAvg) / olderAvg) * 100).toFloat()

        val weeksFactor = daysInPeriod / 7.0
        val recentWeeklyVolume = (analyticsDao.getVolumeForExerciseInRange(exerciseId, recentStart, now) ?: 0.0) / weeksFactor
        val olderWeeklyVolume = (analyticsDao.getVolumeForExerciseInRange(exerciseId, olderStart, olderEnd) ?: 0.0) / weeksFactor

        val volumeChange = calculatePercentChange(recentWeeklyVolume, olderWeeklyVolume)

        // Real session counts. This used to pass `previousWorkouts = 1` — a literal, invented
        // to slip past the zero-guard inside evaluateStagnationStatus. The guard is now
        // satisfied honestly: `older` is checked non-empty above, so its size is at least 1.
        return evaluateStagnationStatus(
            volumeChange = volumeChange,
            oneRMChange = oneRMChange,
            currentWorkouts = recent.size,
            previousWorkouts = older.size
        )
    }

    suspend fun comparePeriods(
        currentWeeks: Int,
        previousWeeks: Int = 0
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
            previousWorkouts = previous.workoutCount
        )
        return PeriodComparison(
            currentWorkouts = current.workoutCount,
            previousWorkouts = previous.workoutCount,
            currentVolume = current.totalVolume,
            previousVolume = previous.totalVolume,
            volumeChange = volumeChange,
            frequencyChange = calculatePercentChange(current.workoutCount, previous.workoutCount),
            intensityChange = calculatePercentChange(current.highIntensitySets, previous.highIntensitySets),
            oneRMChange = oneRMChangeKg,
            stagnationLevel = stagnationLevel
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
                        hardSets = current.hardSets + if (HardSetConstants.isHardSet(set.rpe, isCompleted = true)) 1 else 0,
                        totalSets = current.totalSets + 1,
                        volume = current.volume + set.volume,
                        max1RM = maxOf(current.max1RM, set.estimated1RM)
                    )
                }
            }

            accumulator.map { (muscle, stats) ->
                MuscleVolumeStats(
                    muscleGroup = muscle,
                    hardSets = stats.hardSets,
                    totalSets = stats.totalSets,
                    volume = stats.volume,
                    max1RM = if (stats.max1RM > 0) stats.max1RM else null
                )
            }.sortedByDescending { it.volume }
        }.flowOn(ioDispatcher)
    }

    private data class MuscleStatsAccumulator(
        val hardSets: Int = 0,
        val totalSets: Int = 0,
        val volume: Double = 0.0,
        val max1RM: Double = 0.0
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

    suspend fun getCompletedWorkoutDatesInRange(start: LocalDate, end: LocalDate): List<LocalDate> =
        withContext(ioDispatcher) {
            analyticsDao.getCompletedWorkoutDatesInRange(start, end)
        }

    suspend fun getActualPR(exerciseId: Long): Double? = withContext(ioDispatcher) {
        val candidates = analyticsDao.getRepMaxCandidates(exerciseId)
        if (candidates.isEmpty()) return@withContext null

        // 1. Tjek for faktisk 1-rep max (hvor weight er king)
        candidates.find { it.reps == 1 }?.let { candidate ->
            if (candidate.maxWeight > 0.0) return@withContext candidate.maxWeight
        }

        // 2. Beregn e1RM for 2-5 reps kandidater sikkert i Kotlin (SSOT)
        var bestE1RM = 0.0
        for (r in 2..5) {
            candidates.find { it.reps == r }?.let { candidate ->
                val e1rm = OneRMCalculator.estimate1RM(candidate.maxWeight, candidate.reps, candidate.rpe)
                if (e1rm > bestE1RM) bestE1RM = e1rm
            }
        }

        if (bestE1RM > 0.0) return@withContext bestE1RM

        // 3. Fallback til DB-kolonne KUN hvis ingen rå data kunne behandles (bør ikke ske)
        analyticsDao.getMaxEstimated1RM(exerciseId)
    }

}

