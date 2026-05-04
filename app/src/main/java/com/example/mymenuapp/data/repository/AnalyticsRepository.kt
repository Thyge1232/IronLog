package com.example.mymenuapp.data.repository

import com.example.mymenuapp.data.local.AnalyticsChunk
import com.example.mymenuapp.data.local.AnalyticsDao
import com.example.mymenuapp.data.local.ExerciseAggregate
import com.example.mymenuapp.data.local.FatigueTrendPoint
import com.example.mymenuapp.data.local.PeriodSummaryStats
import com.example.mymenuapp.data.local.WorkoutAggregate
import com.example.mymenuapp.data.local.WorkoutExerciseSetJoin
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.domain.OneRMCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton


data class Scored1RMPoint(
    val date: LocalDate,
    val raw1RM: Double,
    val smoothed1RM: Double,
    val confidence: Float
)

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
    private val exerciseRepository: ExerciseRepository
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
            volumeChange > PROGRESSING_VOLUME_THRESHOLD || oneRMChange > PROGRESSING_1RM_THRESHOLD
                -> StagnationStatus.PROGRESSING
            volumeChange < REGRESSING_VOLUME_THRESHOLD || oneRMChange < REGRESSING_1RM_THRESHOLD
                -> StagnationStatus.REGRESSING
            volumeChange < SLOWING_VOLUME_THRESHOLD || oneRMChange < SLOWING_1RM_THRESHOLD
                -> StagnationStatus.SLOWING
            else -> StagnationStatus.PLATEAU
        }
    }
    fun getVolumeChartData(startDate: LocalDate, weeks: Int, exerciseId: Long?): Flow<List<AnalyticsChunk>> {
        val endDate = LocalDate.now()
        val today = LocalDate.now()
        return if (weeks >= 52) {
            analyticsDao.getMonthlyVolumeTrends(startDate, endDate, exerciseId, today)
        } else {
            analyticsDao.getWeeklyVolumeTrends(startDate, endDate, exerciseId, today)
        }
    }
    suspend fun getCompletedWorkoutsAggregated(
        start: LocalDate,
        end: LocalDate
    ): List<WorkoutAggregate> = withContext(Dispatchers.IO) {
        val rows: List<WorkoutExerciseSetJoin> = analyticsDao.exportWorkoutDataFlow(
            start = start,
            end = end,
            today = LocalDate.now()
        ).first()  // virker nu korrekt – returnerer hele listen på én gang

        val workoutMap = mutableMapOf<Long, WorkoutAggregate>()
        // exerciseMap er lokal per workout via workoutId-prefix for at undgå cross-workout genbrug
        val exerciseMap = mutableMapOf<String, ExerciseAggregate>()  // var Long, skal være String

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
                        sessionFatigueRating = row.sessionFatigueRating
                    ),
                    exercises = mutableListOf()
                )
            }

            val exerciseId = row.exerciseId ?: return@forEach

            // Nøgle er workoutId + exerciseId for at forhindre cross-workout kollision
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

        // SQL garanterer allerede rækkefølge – sortedBy er redundant men beholdes som sikkerhedsnet
        workoutMap.values.map { w ->
            w.copy(exercises = w.exercises.sortedBy { it.exercise.order })
        }.sortedBy { it.workout.scheduledDate }
    }



    suspend fun getExercisesUsedInPeriod(
        start: LocalDate,
        end: LocalDate
    ): List<Pair<Long, Int>> = withContext(Dispatchers.IO) {
        analyticsDao.getExerciseFrequenciesInPeriod(start, end)
            .map { it.exerciseId to it.sessionCount }
    }
    fun getFatigueTrend(exerciseId: Long, weeks: Int): Flow<List<FatigueTrendPoint>> {
        val startDate = LocalDate.now().minusWeeks(weeks.toLong())
        return analyticsDao.getFatigueTrend(exerciseId, startDate)
            .map { points -> points.map { it.copy(fatiguePercent = -it.fatiguePercent) } } // ← tilføj
    }




    suspend fun compareToBaseline(
        baselineDate: LocalDate,
        exerciseId: Long? = null
    ): PeriodComparison {
        val now = LocalDate.now()

        // Guard: baseline skal være i fortiden og mindst 14 dage gammel
        if (baselineDate.isAfter(now) || baselineDate.isAfter(now.minusDays(14))) {
            return comparePeriods(currentWeeks = 4, previousWeeks = 4)
        }

        val baselineDuration = 4L  // uger – fast vindue
        val current = analyticsDao.getPeriodSummary(baselineDate, now)
            ?: PeriodSummaryStats.zero()
        val previousStart = baselineDate.minusWeeks(baselineDuration)
        val previous = analyticsDao.getPeriodSummary(previousStart, baselineDate)
            ?: PeriodSummaryStats.zero()

        val currentWorkouts = current.workoutCount
        val previousWorkouts = previous.workoutCount
        val volumeChange = calculatePercentChange(current.totalVolume, previous.totalVolume)
        val oneRMChange = calculateAbsoluteChange(current.peak1RM, previous.peak1RM)

        // Beregn stagnation FØR konstruktøren
        val stagnationLevel = evaluateStagnationStatus(
            volumeChange = volumeChange,
            oneRMChange = oneRMChange,
            currentWorkouts = currentWorkouts,
            previousWorkouts = previousWorkouts
        )

        return PeriodComparison(
            currentWorkouts = currentWorkouts,
            previousWorkouts = previousWorkouts,
            currentVolume = current.totalVolume,
            previousVolume = previous.totalVolume,
            volumeChange = volumeChange,
            frequencyChange = calculatePercentChange(currentWorkouts, previousWorkouts),
            intensityChange = calculatePercentChange(current.highIntensitySets, previous.highIntensitySets),
            oneRMChange = oneRMChange,
            stagnationLevel = stagnationLevel
        )
    }




    fun exportWorkoutDataFlow(
        start: LocalDate,
        end: LocalDate,
        today: LocalDate = LocalDate.now()
    ): Flow<List<WorkoutExerciseSetJoin>> {
        return analyticsDao.exportWorkoutDataFlow(start, end, today)
    }





    // ═══════════════════════════════════════════════════════════
    // FATIGUE GUARD
    // ═══════════════════════════════════════════════════════════

    suspend fun detectStagnation(exerciseId: Long): StagnationStatus {
        val now = LocalDate.now()
        val recent = analyticsDao.getRecentPerformance(
            exerciseId = exerciseId,
            recentStart = now.minusDays(14)
        )
        val older = analyticsDao.getOlderPerformance(
            exerciseId = exerciseId,
            olderStart = now.minusDays(42),
            olderEnd = now.minusDays(14)
        )

        // Verificér at vi har nok data
        if (recent == null || recent.recentAvg == null || recent.recentAvg == 0.0 || recent.sessionCount < 2)
            return StagnationStatus.INSUFFICIENT_DATA
        if (older == null || older == 0.0)
            return StagnationStatus.INSUFFICIENT_DATA

        // Her er recent.recentAvg og older garanteret non‑null
        val percentChange = ((recent.recentAvg - older) / older) * 100

        return when {
            percentChange > 2.5 -> StagnationStatus.PROGRESSING
            percentChange > -2.5 -> StagnationStatus.PLATEAU
            percentChange > -7.0 -> StagnationStatus.SLOWING
            else -> StagnationStatus.REGRESSING
        }
    }

    // ═══════════════════════════════════════════════════════════
    // PERIODE SAMMENLIGNING
    // ═══════════════════════════════════════════════════════════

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

        val volumeChange = calculatePercentChange(current.totalVolume, previous.totalVolume)
        val oneRMChange = calculateAbsoluteChange(current.peak1RM, previous.peak1RM)

        val stagnationLevel = evaluateStagnationStatus(
            volumeChange = volumeChange,
            oneRMChange = oneRMChange,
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
            oneRMChange = oneRMChange,
            stagnationLevel = stagnationLevel
        )
    }


    // ═══════════════════════════════════════════════════════════
    // MUSCLE HEATMAP
    // ═══════════════════════════════════════════════════════════

    fun getMuscleVolume(
        weekStart: LocalDate,
        weekEnd: LocalDate = weekStart.plusDays(6)
    ): Flow<List<MuscleVolumeStats>> {
        return combine(
            analyticsDao.getCompletedSetsForPeriod(weekStart, weekEnd),
            exerciseRepository.allExercises
        ) { sets, exercises ->
            val exerciseMap = exercises.associateBy { it.id }
            val accumulator = mutableMapOf<MuscleGroup, MuscleStatsAccumulator>()

            sets.forEach { set ->
                val exercise = exerciseMap[set.exerciseId]
                // Fallback: hvis muskelgrupper mangler, læg i CORE (undgå tomt heatmap)
                val muscles = exercise?.primaryMuscles?.ifEmpty { listOf(MuscleGroup.CORE) }
                    ?: listOf(MuscleGroup.CORE)

                muscles.forEach { muscle ->
                    val current = accumulator.getOrDefault(muscle, MuscleStatsAccumulator())
                    accumulator[muscle] = current.copy(
                        hardSets = current.hardSets + if (set.isHardSet) 1 else 0,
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
        }.flowOn(Dispatchers.IO)
    }

    private data class MuscleStatsAccumulator(
        val hardSets: Int = 0,
        val totalSets: Int = 0,
        val volume: Double = 0.0,
        val max1RM: Double = 0.0
    )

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

    data class Session1RMPoint(
        val date: LocalDate,
        val raw1RM: Float
    )

    suspend fun getAllUsedExerciseIds(): List<Long> =
        withContext(Dispatchers.IO) {
            analyticsDao.getAllUsedExerciseIds()
        }

    suspend fun getExtended1RMTrendData(
        exerciseIds: Set<Long>,
        start: LocalDate,
        end: LocalDate
    ): Map<Long, List<Pair<LocalDate, Double>>> = withContext(Dispatchers.IO) {
        analyticsDao.getExtended1RMTrendData(exerciseIds.toList(), start, end)
            .groupBy { it.exerciseId }
            .mapValues { (_, list) ->
                list.map { it.date to it.maxE1RM }.sortedBy { it.first }
            }
    }

    suspend fun getCompletedWorkoutDatesInRange(start: LocalDate, end: LocalDate): List<LocalDate> =
        withContext(Dispatchers.IO) {
            analyticsDao.getCompletedWorkoutDatesInRange(start, end)
        }

    fun getSession1RMProgression(exerciseId: Long, weeks: Int): Flow<List<Session1RMPoint>> {
        val startDate = LocalDate.now().minusWeeks(weeks.toLong())

        return analyticsDao.getDailyTopSets(exerciseId, startDate)
            .map { dailySets ->


                // Deduplikér – behold kun det sæt pr. dag med højest faktisk 1RM
                val deduped = dailySets
                    .groupBy { it.date }
                    .mapValues { (_, list) ->
                        list.maxByOrNull { OneRMCalculator.estimate1RM(it.weight, it.reps, it.rpe ?: 9f) }!!
                    }
                    .values
                    .sortedBy { it.date }


                deduped.map { raw ->
                    val rpe = raw.rpe ?: 9f
                    val e1rm = OneRMCalculator.estimate1RM(raw.weight, raw.reps, rpe)
                    Session1RMPoint(date = raw.date, raw1RM = e1rm.toFloat())
                }
            }
    }}

