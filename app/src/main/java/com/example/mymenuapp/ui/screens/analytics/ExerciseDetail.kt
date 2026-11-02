package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.RawPrSet
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.domain.HardSetConstants
import com.example.mymenuapp.domain.OneRMCalculator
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
    val nextTarget: ExerciseNextTarget? = null
)

/** Pure over the full set history, so the sheet can be tested without a database. */
internal fun buildExerciseDetail(
    exerciseId: Long,
    exerciseName: String,
    sets: List<RawPrSet>,
    since: LocalDate,
    slot: ExerciseSlot?
): ExerciseDetailState {
    val mine = sets.filter { it.exerciseId == exerciseId }
    val lastDate = mine.maxOfOrNull { it.date }
    val series = mine
        .filter { !it.date.isBefore(since) && OneRMCalculator.isReliableSet(it.weight, it.reps) }
        .groupBy { it.date }
        .toSortedMap()
        .values
        .mapNotNull { day ->
            val dayMax = day.maxOfOrNull { it.weight } ?: 0.0
            day.filter { !HardSetConstants.isWarmup(it.weight, dayMax) }
                .map { OneRMCalculator.estimate1RM(it.weight, it.reps, it.rpe).toFloat() }
                .maxOrNull()
        }
    return ExerciseDetailState(
        exerciseId = exerciseId,
        exerciseName = exerciseName,
        isLoading = false,
        lastDate = lastDate,
        lastSets = mine.filter { it.date == lastDate }
            .sortedBy { it.setNumber }
            .map { ExerciseDetailSet(it.weight, it.reps, it.rpe) },
        e1rmSeries = series,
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
