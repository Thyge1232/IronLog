package com.example.ironlog.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

// Finds the moments a lifter beat their own best, from raw sets rather than a stored column.
object PrCalculator {

    // One completed set; `getExtended1RMCandidates` groups by reps and RPE, so a session arrives as several rows that [findPrs] collapses.
    data class SetRow(
        val exerciseId: Long,
        val date: LocalDate,
        val weight: Double,
        val reps: Int,
        val rpe: Float?,
        // What the lifter weighed that day, if they logged it; null when no bodyweight was recorded.
        val bodyweightKg: Double? = null
    )

    // A day on which an e1RM exceeded everything before it; [previousBest] lets the UI show the gain without recomputing, and is 0.0 for a first-ever entry, which is not a PR.
    data class PrEvent(
        val exerciseId: Long,
        val date: LocalDate,
        val e1rm: Double,
        val weight: Double,
        val reps: Int,
        val rpe: Float?,
        val previousBest: Double,
        val bodyweightKg: Double? = null
    ) {
        val gain: Double get() = e1rm - previousBest

        // The lift as a multiple of the lifter; null rather than 1.0 when no bodyweight reading exists, so records without one do not invent data.
        val bodyweightMultiple: Double?
            get() = bodyweightKg?.takeIf { it > 0.0 }?.let { weight / it }
    }

    // The one definition of "new PR": a measurable earlier best exists and [e1rm] beats it by more than float noise; a tie and a first-ever entry are not records.
    fun isNewPr(e1rm: Double, previousBest: Double): Boolean =
        previousBest > 0.0 && e1rm > previousBest + PR_EPSILON

    private const val PR_EPSILON = 1e-9

    // Every PR in [sets], newest first; each day yields at most one, and sets outside the reliable rep range are dropped rather than estimated.
    fun findPrs(
        sets: List<SetRow>,
        weighIns: List<BodyweightReading> = emptyList(),
        maxGapDays: Long = 21L,
        carryForwardDays: Long = 7L
    ): List<PrEvent> {
        val sortedMeasured = if (weighIns.isEmpty()) emptyList() else {
            weighIns
                .filter { it.kg > 0f }
                .groupBy { it.date }
                .map { (d, list) -> BodyweightReading(d, list.map { it.kg }.average().toFloat()) }
                .sortedBy { it.date }
        }

        return sets
            .filter { OneRMCalculator.isReliableSet(it.weight, it.reps) }
            .groupBy { it.exerciseId }
            .flatMap { (_, rows) ->
                var best = 0.0
                rows.groupBy { it.date }
                    .mapNotNull { (_, sameDay) ->
                        val dayMax = sameDay.maxOfOrNull { it.weight } ?: 0.0
                        sameDay.filter { !HardSetConstants.isWarmup(it.weight, dayMax) }
                            .maxByOrNull { it.e1rm }
                    }
                    .sortedBy { it.date }
                    .mapNotNull { row ->
                        val e1rm = row.e1rm
                        val previous = best
                        if (e1rm > best) best = e1rm
                        if (!isNewPr(e1rm, previous)) null
                        else {
                            val resolvedBw = when {
                                row.bodyweightKg != null && row.bodyweightKg > 0.0 -> row.bodyweightKg
                                sortedMeasured.isNotEmpty() ->
                                    resolveBodyweightOn(row.date, sortedMeasured, maxGapDays, carryForwardDays)
                                else -> row.bodyweightKg
                            }
                            PrEvent(
                                exerciseId = row.exerciseId,
                                date = row.date,
                                e1rm = e1rm,
                                weight = row.weight,
                                reps = row.reps,
                                rpe = row.rpe,
                                previousBest = previous,
                                bodyweightKg = resolvedBw
                            )
                        }
                    }
            }
            .sortedByDescending { it.date }
    }

    internal fun resolveBodyweightOn(
        date: LocalDate,
        sortedMeasured: List<BodyweightReading>,
        maxGapDays: Long = 21L,
        carryForwardDays: Long = 7L
    ): Double? {
        if (sortedMeasured.isEmpty()) return null
        val idx = sortedMeasured.binarySearchBy(date) { it.date }
        if (idx >= 0) return sortedMeasured[idx].kg.toDouble()

        val insertionPoint = -(idx + 1)
        val before = sortedMeasured.getOrNull(insertionPoint - 1)
        val after = sortedMeasured.getOrNull(insertionPoint)

        return when {
            before != null && after != null -> {
                val span = ChronoUnit.DAYS.between(before.date, after.date)
                if (span in 1..maxGapDays) {
                    val t = ChronoUnit.DAYS.between(before.date, date).toDouble() / span.toDouble()
                    before.kg.toDouble() + (after.kg.toDouble() - before.kg.toDouble()) * t
                } else {
                    null
                }
            }
            before != null && after == null -> {
                val daysSince = ChronoUnit.DAYS.between(before.date, date)
                if (daysSince in 0..carryForwardDays) {
                    before.kg.toDouble()
                } else {
                    null
                }
            }
            else -> null
        }
    }

    private val SetRow.e1rm: Double
        get() = OneRMCalculator.estimate1RM(weight, reps, rpe)

    // A lift's best set from a window; [isRecord] is true when [findPrs] found a record for the lift inside the window and that record is this set.
    data class PeriodBest(
        val exerciseId: Long,
        val date: LocalDate,
        val weight: Double,
        val reps: Int,
        val e1rm: Double,
        val isRecord: Boolean
    )

    // One row per lift trained since [since]: records first, then newest first, at most [limit]; a rising e1RM below the all-time best is a period best without a PR mark.
    fun periodBests(
        sets: List<SetRow>,
        since: LocalDate,
        limit: Int
    ): List<PeriodBest> {
        val byExercise = sets.groupBy { it.exerciseId }
        return byExercise.entries
            .mapNotNull { (id, allOwn) ->
                val windowRows = allOwn.filter {
                    !it.date.isBefore(since) && OneRMCalculator.isReliableSet(it.weight, it.reps)
                }
                if (windowRows.isEmpty()) return@mapNotNull null
                val dayBests = windowRows.groupBy { it.date }
                    .mapNotNull { (_, sameDay) ->
                        val dayMax = sameDay.maxOfOrNull { it.weight } ?: 0.0
                        sameDay.filter { !HardSetConstants.isWarmup(it.weight, dayMax) }
                            .maxByOrNull { it.e1rm }
                    }
                if (dayBests.isEmpty()) return@mapNotNull null
                val top = dayBests.sortedBy { it.date }.maxBy { it.e1rm }
                PeriodBest(
                    id, top.date, top.weight, top.reps, top.e1rm,
                    isRecord = isRepRecord(top, allOwn)
                )
            }
            .sortedWith(compareByDescending<PeriodBest> { it.isRecord }.thenByDescending { it.date })
            .take(limit)
    }

    // The badge follows the displayed set: the same rep record as Key lifts, requiring prior history.
    private fun isRepRecord(top: SetRow, own: List<SetRow>): Boolean {
        if (own.none { it.date.isBefore(top.date) }) return false
        return own.none { s ->
            s !== top && s.reps >= top.reps &&
                (s.weight > top.weight || (s.weight == top.weight && s.date.isBefore(top.date)))
        }
    }
}
