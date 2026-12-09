package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.RawPrSet
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.domain.BodyweightReading
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.domain.OneRMCalculator
import com.example.mymenuapp.domain.PrCalculator
import com.example.mymenuapp.domain.SetMetricsCalculator
import com.example.mymenuapp.ui.components.formatComputedKg
import java.time.LocalDate
import kotlin.math.roundToInt

enum class ExerciseMetric(val label: String) {
    E1RM("e1RM"),
    BEST_SET("Best set"),
    MAX_WEIGHT("Max weight"),
    VOLUME("Volume")
}

data class ExerciseChartPoint(
    val date: LocalDate,
    val e1rmKg: Float? = null,
    val bestSetWeightKg: Double,
    val bestSetReps: Int,
    val bestSetRpe: Float? = null,
    val bestSetVolumeKg: Float = (bestSetWeightKg * bestSetReps).toFloat(),
    val maxWeightKg: Float,
    val volumeKg: Float,
    val relativeE1rm: Float? = null
)

data class RepPrEntry(
    val targetReps: Int,
    val weightKg: Double?,
    val date: LocalDate?
)

data class ExerciseSessionHistory(
    val date: LocalDate,
    val sets: List<ExerciseDetailSet>,
    val totalVolumeKg: Double,
    val bestE1rmKg: Double?
)

data class BodyweightTrendPoint(
    val date: LocalDate,
    val rawKg: Float,
    val trendKg: Float
)

data class ExerciseDetailSet(val weightKg: Double, val reps: Int, val rpe: Float?)

/** The weight the active program will ask for next; null weight means the slot has none yet. */
data class ExerciseNextTarget(val weightKg: Double?, val reps: Int, val rpe: Float?)

/** Bundark for én øvelse (#92f): seneste pas, e1RM-kurve over perioden og næste planlagte mål. */
data class ExerciseDetailState(
    val exerciseId: Long,
    val exerciseName: String,
    val isLoading: Boolean = true,
    val lastDate: LocalDate? = null,
    val lastSets: List<ExerciseDetailSet> = emptyList(),
    /** One e1RM point per training day since the window start, oldest first. */
    val e1rmSeries: List<Float> = emptyList(),
    /** The same days as xBW, resolved per date; null when no weigh-in covers them (LOGIC-020). */
    val relativeSeries: List<Float>? = null,
    val nextTarget: ExerciseNextTarget? = null,
    val chartPoints: List<ExerciseChartPoint> = emptyList(),
    val repPrs: List<RepPrEntry> = emptyList(),
    val sessions: List<ExerciseSessionHistory> = emptyList()
)

internal val REP_PR_TARGETS = listOf(1, 3, 5, 8, 10)

/** Pure over the full set history, so the sheet can be tested without a database. */
internal fun buildExerciseDetail(
    exerciseId: Long,
    exerciseName: String,
    sets: List<RawPrSet>,
    since: LocalDate,
    slot: ExerciseSlot?,
    weighIns: List<BodyweightReading> = emptyList()
): ExerciseDetailState {
    val mine = sets.filter { it.exerciseId == exerciseId }
    val lastDate = mine.maxOfOrNull { it.date }
    val sessions = mine
        .groupBy { it.date }
        .toSortedMap(compareByDescending { it })
        .map { (date, day) ->
            val dayMax = day.maxOfOrNull { it.weight } ?: 0.0
            val bestE1rm = day
                .filter { OneRMCalculator.isReliableSet(it.weight, it.reps) && !HardSetConstants.isWarmup(it.weight, dayMax) }
                .maxOfOrNull { OneRMCalculator.estimate1RM(it.weight, it.reps, it.rpe) }
            ExerciseSessionHistory(
                date = date,
                sets = day.sortedBy { it.setNumber }.map { ExerciseDetailSet(it.weight, it.reps, it.rpe) },
                totalVolumeKg = day.sumOf { SetMetricsCalculator.volume(it.weight, it.reps) },
                bestE1rmKg = bestE1rm
            )
        }

    val chartPoints = mine
        .filter { !it.date.isBefore(since) && it.weight > 0.0 && it.reps > 0 }
        .groupBy { it.date }
        .toSortedMap()
        .map { (date, day) ->
            val dayMax = day.maxOfOrNull { it.weight } ?: 0.0
            val working = day.filter { !HardSetConstants.isWarmup(it.weight, dayMax) }.ifEmpty { day }
            val e1rm = day
                .filter { OneRMCalculator.isReliableSet(it.weight, it.reps) && !HardSetConstants.isWarmup(it.weight, dayMax) }
                .maxOfOrNull { OneRMCalculator.estimate1RM(it.weight, it.reps, it.rpe).toFloat() }
            val bestSet = working.maxWithOrNull(
                compareBy<RawPrSet> { SetMetricsCalculator.volume(it.weight, it.reps) }
                    .thenBy { it.weight }
                    .thenBy { it.reps }
            ) ?: day.first()
            val relE1rm = if (e1rm != null && weighIns.isNotEmpty()) {
                PrCalculator.resolveBodyweightOn(date, weighIns)?.toFloat()?.takeIf { it > 0f }?.let { bw ->
                    e1rm / bw
                }
            } else null
            ExerciseChartPoint(
                date = date,
                e1rmKg = e1rm,
                bestSetWeightKg = bestSet.weight,
                bestSetReps = bestSet.reps,
                bestSetRpe = bestSet.rpe,
                maxWeightKg = dayMax.toFloat(),
                volumeKg = day.sumOf { SetMetricsCalculator.volume(it.weight, it.reps) }.toFloat(),
                relativeE1rm = relE1rm
            )
        }

    val repPrs = REP_PR_TARGETS.map { target ->
        val best = mine
            .filter { it.reps == target && it.weight > 0.0 }
            .maxWithOrNull(compareBy<RawPrSet> { it.weight }.thenBy { it.date })
        RepPrEntry(targetReps = target, weightKg = best?.weight, date = best?.date)
    }

    return ExerciseDetailState(
        exerciseId = exerciseId,
        exerciseName = exerciseName,
        isLoading = false,
        lastDate = lastDate,
        lastSets = mine.filter { it.date == lastDate }
            .sortedBy { it.setNumber }
            .map { ExerciseDetailSet(it.weight, it.reps, it.rpe) },
        e1rmSeries = chartPoints.mapNotNull { it.e1rmKg },
        relativeSeries = if (weighIns.isEmpty()) null else chartPoints.mapNotNull { it.relativeE1rm },
        nextTarget = slot?.let {
            ExerciseNextTarget(it.targetWeight?.takeIf { w -> w > 0.0 }, it.targetReps, it.targetRpe)
        },
        chartPoints = chartPoints,
        repPrs = repPrs,
        sessions = sessions
    )
}

/** 7-dages glidende vinduesgennemsnit over daglige målinger (MacroFactor-stil). */
internal fun buildBodyweightTrendPoints(weighIns: List<BodyweightReading>): List<BodyweightTrendPoint> {
    val daily = weighIns
        .filter { it.kg > 0f }
        .groupBy { it.date }
        .map { (date, rows) -> BodyweightReading(date, rows.map { it.kg }.average().toFloat()) }
        .sortedBy { it.date }
    if (daily.isEmpty()) return emptyList()
    return daily.map { reading ->
        val windowStart = reading.date.minusDays(6)
        val inWindow = daily.filter { !it.date.isBefore(windowStart) && !it.date.isAfter(reading.date) }
        val avg = inWindow.map { it.kg }.average().toFloat()
        BodyweightTrendPoint(date = reading.date, rawKg = reading.kg, trendKg = avg)
    }
}

/** Maps a horizontal pointer coordinate to the nearest point index inside a padded chart canvas. */
internal fun nearestChartPointIndex(x: Float, widthPx: Float, padPx: Float, count: Int): Int {
    if (count <= 1) return 0
    val usable = (widthPx - padPx * 2f).coerceAtLeast(1f)
    val fraction = ((x - padPx) / usable).coerceIn(0f, 1f)
    return (fraction * (count - 1)).roundToInt().coerceIn(0, count - 1)
}

internal fun bodyweightConfirmationText(date: LocalDate, today: LocalDate, weightKg: Double): String {
    val weight = formatComputedKg(weightKg)
    return if (date == today) "Logged $weight kg" else "Logged $weight kg for ${date.dayOfMonth}/${date.monthValue}"
}

/** The slot for [exerciseId] on the first day, counting from the next day in the rotation and
 *  wrapping round, that trains it; null when no non-rest day does. */
internal fun nextRotationSlot(
    days: List<ProgramDao.WorkoutDayWithSlots>,
    nextDayId: Long?,
    exerciseId: Long
): ExerciseSlot? {
    val ordered = days.filterNot { it.day.isRestDay }.sortedBy { it.day.orderIndex }
    val start = ordered.indexOfFirst { it.day.id == nextDayId }.coerceAtLeast(0)
    return (ordered.drop(start) + ordered.take(start))
        .firstNotNullOfOrNull { d -> d.slots.firstOrNull { it.exerciseId == exerciseId } }
}
