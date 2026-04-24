package com.example.mymenuapp.data.repository

import com.example.mymenuapp.data.local.AnalyticsChunk
import com.example.mymenuapp.data.local.AnalyticsDao
import com.example.mymenuapp.data.local.ExerciseAggregate
import com.example.mymenuapp.data.local.FatigueTrendPoint
import com.example.mymenuapp.data.local.PeriodSummaryStats
import com.example.mymenuapp.data.local.StagnationMetrics
import com.example.mymenuapp.data.local.WorkoutAggregate
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min

data class VolumeChartModel(
    val xAxisLabels: List<String>,      // "U14" eller "Jan"
    val volumeValues: List<Float>,
    val metadata: List<VolumeMeta>,
    val isMonthly: Boolean              // true hvis månedsvisning
)

data class VolumeMeta(
    val workoutCount: Int,
    val avgRpe: Double?,
    val dateRange: String
)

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
    suspend fun getCompletedWorkoutsAggregated(
        start: LocalDate,
        end: LocalDate
    ): List<WorkoutAggregate> = withContext(Dispatchers.IO) {
        val flatRows = analyticsDao.getWorkoutDataFlat(start, end)

        val workoutMap = mutableMapOf<Long, MutableMap<Long, MutableList<SetInput>>>()
        val workoutMeta = mutableMapOf<Long, PlannedWorkout>()
        val exerciseMeta = mutableMapOf<Long, PlannedExercise>()

        flatRows.forEach { row ->
            if (!workoutMeta.containsKey(row.workoutId)) {
                workoutMeta[row.workoutId] = PlannedWorkout(
                    id = row.workoutId,
                    scheduledDate = row.scheduledDate,
                    programId = row.programId,
                    dayId = row.dayId,
                    dayType = row.dayType,
                    isCompleted = row.workoutCompleted,
                    sleepQuality = row.sleepQuality,
                    lifeStress = row.lifeStress,
                    sessionFatigueRating = row.sessionFatigueRating
                )
                workoutMap[row.workoutId] = mutableMapOf()
            }

            val exerciseId = row.exerciseId
            if (exerciseId != null) {
                if (!exerciseMeta.containsKey(exerciseId)) {
                    exerciseMeta[exerciseId] = PlannedExercise(
                        id = exerciseId,
                        exerciseId = row.baseExerciseId,
                        workoutId = row.workoutIdRef,
                        order = row.order,
                        targetSets = row.targetSets,
                        targetReps = row.targetReps,
                        targetWeight = row.targetWeight,
                        notes = row.exerciseNotes,
                        targetRpe = row.targetRpe,
                        progressionStrategyJson = row.progressionStrategyJson,
                        nextSessionTargetWeight = row.nextSessionTargetWeight,
                        nextSessionTargetReps = row.nextSessionTargetReps,
                        nextSessionTargetRpe = row.nextSessionTargetRpe,
                        consecutiveFailures = row.consecutiveFailures
                    )
                }

                val exercisesInWorkout = workoutMap[row.workoutId]!!
                if (!exercisesInWorkout.containsKey(exerciseId)) {
                    exercisesInWorkout[exerciseId] = mutableListOf()
                }

                row.setId?.let { setId ->
                    val set = SetInput(
                        id = setId,
                        plannedExerciseId = exerciseId,
                        setNumber = row.setNumber!!,
                        reps = row.reps!!,
                        rpe = row.rpe,
                        weight = row.weight!!,
                        isCompleted = row.setCompleted!!,
                        note = row.setNote ?: "",
                        isAutoGenerated = row.isAutoGenerated ?: false,
                        volume = row.volume ?: 0.0,
                        estimated1RM = row.estimated1RM ?: 0.0,
                        painLevel = row.painLevel,
                        painLocation = row.painLocation
                    )
                    exercisesInWorkout[exerciseId]!!.add(set)
                }
            }
        }

        workoutMap.map { (workoutId, exerciseMap) ->
            val exercises = exerciseMap.map { (exId, sets) ->
                ExerciseAggregate(
                    exercise = exerciseMeta[exId]!!,
                    sets = sets.sortedBy { it.setNumber }
                )
            }.sortedBy { it.exercise.order }

            WorkoutAggregate(
                workout = workoutMeta[workoutId]!!,
                exercises = exercises
            )
        }.sortedBy { it.workout.scheduledDate }
    }

    // Tilføj metode i AnalyticsRepository

    fun getFatigueTrend(exerciseId: Long, weeks: Int): Flow<List<FatigueTrendPoint>> {
        val startDate = LocalDate.now().minusWeeks(weeks.toLong())
        return analyticsDao.getFatigueTrend(exerciseId, startDate)
    }
    // WorkoutRepository.kt – tilføj
    suspend fun getCompletedWorkoutsInRange(startDate: LocalDate, endDate: LocalDate): List<PlannedWorkout> =
        withContext(Dispatchers.IO) {
            analyticsDao.getCompletedWorkoutsInRange(startDate, endDate)
        }



    // ═══════════════════════════════════════════════════════════
    // VOLUMEN GRAF - Vælger automatisk uge eller måned baseret på periode
    // ═══════════════════════════════════════════════════════════

    fun getVolumeChartData(weeks: Int, isMonthly: Boolean = false): Flow<VolumeChartModel> {
        val endDate: LocalDate = LocalDate.now()
        val startDate: LocalDate = endDate.minusWeeks(weeks.toLong())

        return if (isMonthly && weeks >= 52) {
            // 1 år: vis måneder
            analyticsDao.getMonthlyVolumeTrends(startDate, endDate)
                .map { chunks -> mapToMonthlyModel(chunks) }
        } else {
            // 4 uger eller 3 måneder: vis uger
            analyticsDao.getWeeklyVolumeTrends(startDate, endDate)
                .map { chunks -> mapToWeeklyModel(chunks) }
        }
    }

    // Tilføj i AnalyticsRepository
    suspend fun compareToBaseline(
        baselineDate: LocalDate,
        exerciseId: Long? = null
    ): PeriodComparison {
        val now = LocalDate.now()
        val current = analyticsDao.getPeriodSummary(baselineDate, now)
            ?: PeriodSummaryStats.zero()

        // For baseline har vi ingen "previous" periode – vi returnerer bare ændring som 0
        // eller sammenligner med en standard baseline (f.eks. forventet progression)
        return PeriodComparison(
            currentWorkouts = current.workoutCount,
            previousWorkouts = 0,
            currentVolume = current.totalVolume,
            previousVolume = 0.0,
            volumeChange = 0f,
            frequencyChange = 0f,
            intensityChange = 0f,
            oneRMChange = 0f,
            stagnationLevel = StagnationStatus.NO_DATA
        )
    }

    private fun mapToWeeklyModel(chunks: List<AnalyticsChunk>): VolumeChartModel {
        return VolumeChartModel(
            xAxisLabels = chunks.map { chunk ->
                chunk.periodLabel?.substringAfter('-') ?: ""
            },
            volumeValues = chunks.map { chunk ->
                (chunk.totalVolume / 1000).toFloat()
            },
            metadata = chunks.map { chunk ->
                VolumeMeta(
                    workoutCount = chunk.workoutCount,
                    avgRpe = chunk.avgRpe,
                    dateRange = "${chunk.periodStartDate.dayOfMonth}/${chunk.periodStartDate.monthValue} - " +
                            "${chunk.periodStartDate.plusDays(6).dayOfMonth}/${chunk.periodStartDate.plusDays(6).monthValue}"
                )
            },
            isMonthly = false
        )
    }

    private fun mapToMonthlyModel(chunks: List<AnalyticsChunk>): VolumeChartModel {
        return VolumeChartModel(
            xAxisLabels = chunks.map { chunk ->
                chunk.periodLabel?.let { label ->
                    val yearMonth = label.split("-")
                    if (yearMonth.size == 2) {
                        val month = yearMonth[1].toIntOrNull() ?: 0
                        java.time.Month.of(month)
                            .getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.ENGLISH)
                    } else "?"
                } ?: "?"
            },
            volumeValues = chunks.map { chunk -> (chunk.totalVolume / 1000).toFloat() },
            metadata = chunks.map { chunk ->
                VolumeMeta(
                    workoutCount = chunk.workoutCount,
                    avgRpe = chunk.avgRpe,
                    dateRange = chunk.periodStartDate.month.toString()
                )
            },
            isMonthly = true
        )
    }

    // ═══════════════════════════════════════════════════════════
    // 1RM PROGRESSION (altid daglig, uafhængigt af periode)
    // ═══════════════════════════════════════════════════════════

    fun getSmoothed1RMProgression(
        exerciseId: Long,
        weeks: Int,
        smoothingWindow: Int = 3
    ): Flow<List<Scored1RMPoint>> {
        val startDate: LocalDate = LocalDate.now().minusWeeks(weeks.toLong())

        return analyticsDao.getExercise1RMProgression(exerciseId, startDate)
            .map { dailyStats ->
                if (dailyStats.size < smoothingWindow) {
                    dailyStats.map { stat ->
                        Scored1RMPoint(
                            date = stat.date,
                            raw1RM = stat.max1RM,
                            smoothed1RM = stat.max1RM,
                            confidence = 0.5f
                        )
                    }
                } else {
                    dailyStats.mapIndexed { index, stat ->
                        val windowStart = max(0, index - smoothingWindow / 2)
                        val windowEnd = min(dailyStats.size, index + smoothingWindow / 2 + 1)
                        val window = dailyStats.subList(windowStart, windowEnd)

                        Scored1RMPoint(
                            date = stat.date,
                            raw1RM = stat.max1RM,
                            smoothed1RM = window.map { it.max1RM }.average(),
                            confidence = if (window.size >= smoothingWindow) 1.0f else 0.6f
                        )
                    }
                }
            }
    }

    // ═══════════════════════════════════════════════════════════
    // FATIGUE GUARD
    // ═══════════════════════════════════════════════════════════

    suspend fun detectStagnation(exerciseId: Long): StagnationStatus {
        val now = LocalDate.now()
        val recent: StagnationMetrics? = analyticsDao.getRecentPerformance(
            exerciseId = exerciseId,
            recentStart = now.minusDays(14)
        )
        val older: Double? = analyticsDao.getOlderPerformance(
            exerciseId = exerciseId,
            olderStart = now.minusDays(42),
            olderEnd = now.minusDays(14)
        )

        if (recent?.recentAvg == null) return StagnationStatus.NO_DATA
        if (older == null) return StagnationStatus.INSUFFICIENT_DATA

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

        return PeriodComparison(
            currentWorkouts = current.workoutCount,
            previousWorkouts = previous.workoutCount,
            currentVolume = current.totalVolume,
            previousVolume = previous.totalVolume,
            volumeChange = calculatePercentChange(current.totalVolume, previous.totalVolume),
            frequencyChange = calculatePercentChange(current.workoutCount, previous.workoutCount),
            intensityChange = calculatePercentChange(current.highIntensitySets, previous.highIntensitySets),
            oneRMChange = calculateAbsoluteChange(current.peak1RM, previous.peak1RM),
            stagnationLevel = StagnationStatus.PLATEAU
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
                val exercise = exerciseMap[set.exerciseId] ?: return@forEach

                exercise.primaryMuscles.forEach { muscle ->
                    val current = accumulator.getOrDefault(muscle, MuscleStatsAccumulator())

                    accumulator[muscle] = MuscleStatsAccumulator(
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
        }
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
}