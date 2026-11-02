package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.RawPrSet
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.domain.BodyweightReading
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.domain.OneRMCalculator
import com.example.mymenuapp.domain.PrCalculator
import com.example.mymenuapp.ui.components.formatComputedKg
import java.time.LocalDate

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
    val nextTarget: ExerciseNextTarget? = null
)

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
    val dailyWithDates = mine
        .filter { !it.date.isBefore(since) && OneRMCalculator.isReliableSet(it.weight, it.reps) }
        .groupBy { it.date }
        .toSortedMap()
        .mapNotNull { (date, day) ->
            val dayMax = day.maxOfOrNull { it.weight } ?: 0.0
            val e1rm = day.filter { !HardSetConstants.isWarmup(it.weight, dayMax) }
                .maxOfOrNull { OneRMCalculator.estimate1RM(it.weight, it.reps, it.rpe).toFloat() }
                ?: return@mapNotNull null
            date to e1rm
        }
    // One resolved bodyweight per training day, so the sheet never divides a window by a single weigh-in.
    val relativeSeries = if (weighIns.isEmpty()) null else dailyWithDates.mapNotNull { (date, e1rm) ->
        PrCalculator.resolveBodyweightOn(date, weighIns)?.toFloat()?.takeIf { it > 0f }?.let { bw -> e1rm / bw }
    }
    return ExerciseDetailState(
        exerciseId = exerciseId,
        exerciseName = exerciseName,
        isLoading = false,
        lastDate = lastDate,
        lastSets = mine.filter { it.date == lastDate }
            .sortedBy { it.setNumber }
            .map { ExerciseDetailSet(it.weight, it.reps, it.rpe) },
        e1rmSeries = dailyWithDates.map { it.second },
        relativeSeries = relativeSeries,
        nextTarget = slot?.let {
            ExerciseNextTarget(it.targetWeight?.takeIf { w -> w > 0.0 }, it.targetReps, it.targetRpe)
        }
    )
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
