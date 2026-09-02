package com.example.mymenuapp.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Finds the moments a lifter beat their own best, from the raw sets rather than from a stored
 * column.
 *
 * The app already counts PRs in one place — `WorkoutSessionViewModel` compares a session's best
 * e1RM against the historical best and puts the count in the post-session summary. That number
 * is shown for a few seconds and then gone; nothing keeps a list. This computes the same idea
 * over all of history so Analytics can show what was beaten and when.
 *
 * Deliberately a pure function over a flat list, for the reason CLAUDE.md rule 12 gives: a PR is
 * a number derived twice in this app now, and two derivations that must agree are exactly what
 * stops agreeing silently. Here it can be pinned by tests; inside a 2,000-line screen it could
 * not.
 */
object PrCalculator {

    /**
     * One completed set, as the database can report it.
     *
     * Named `DailyBest` at first, which was a promise the query does not keep:
     * `getExtended1RMCandidates` groups by date, exercise, reps **and** RPE, so one session
     * arrives as several rows. [findPrs] collapses them; the type is honest about being a set.
     */
    data class SetRow(
        val exerciseId: Long,
        val date: LocalDate,
        val weight: Double,
        val reps: Int,
        val rpe: Float?,
        /** What the lifter weighed that day, if they said. Null for every pre-AC6 session. */
        val bodyweightKg: Double? = null
    )

    /**
     * A day on which an exercise's estimated 1RM exceeded everything before it.
     *
     * [previousBest] is carried so the UI can say how much was added without recomputing it, and
     * is 0.0 for a first-ever entry — see [findPrs] for why those are not events.
     */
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

        /**
         * The lift as a multiple of the lifter — the number "relative strength" actually means.
         *
         * Null rather than 1.0 when there is no reading: a PR with no bodyweight beside it is
         * not a lift of one bodyweight, and a card that printed 1.0x for every pre-AC6 record
         * would be inventing two years of data.
         */
        val bodyweightMultiple: Double?
            get() = bodyweightKg?.takeIf { it > 0.0 }?.let { weight / it }
    }

    /**
     * Every PR in [sets], newest first.
     *
     * **A first session is not a PR.** Someone who logs an exercise for the first time has not
     * beaten anything, and treating it as a record would make the first week of any new program
     * a wall of celebrations that mean nothing. This matches `isPrInSession`, which requires
     * `historicalBest > 0.0` for the same reason.
     *
     * **Ties are not PRs either.** Repeating a top set is a good session and not a record;
     * `>` rather than `>=` keeps a lifter who holds a weight for six weeks from collecting six
     * PRs for it.
     *
     * Input need not be sorted — it is sorted here, per exercise, because the running best is
     * meaningless in any other order and relying on the caller's ORDER BY is the kind of
     * assumption that survives until someone adds a `.groupBy`.
     *
     * Sets outside the reliable rep range are dropped rather than estimated: an e1RM from a set
     * of 15 is a different quantity from one from a set of 3, and mixing them produces "records"
     * that come and go with the rep scheme.
     *
     * **One session sets at most one record.** Each day is collapsed to its single best set
     * first. Without that, a lifter working up through 72.5x8 and then 80x8 collects two PRs for
     * one evening, and the card fills with the same lift on the same date — which is exactly how
     * this was caught, on screen, one build after the calculator's tests all passed.
     */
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
            .filter { it.weight > 0.0 && it.reps in 1..OneRMCalculator.E1RM_RELIABLE_REP_CEILING }
            .groupBy { it.exerciseId }
            .flatMap { (_, rows) ->
                var best = 0.0
                rows.groupBy { it.date }
                    .mapNotNull { (_, sameDay) -> sameDay.maxByOrNull { it.e1rm } }
                    .sortedBy { it.date }
                    .mapNotNull { row ->
                        val e1rm = row.e1rm
                        if (e1rm <= best) return@mapNotNull null

                        val previous = best
                        best = e1rm
                        // The first entry sets the bar rather than clearing it.
                        if (previous <= 0.0) null
                        else {
                            val resolvedBw = when {
                                row.bodyweightKg != null && row.bodyweightKg > 0.0 -> row.bodyweightKg
                                row.bodyweightKg == null && weighIns.isNotEmpty() ->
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
        val exact = sortedMeasured.firstOrNull { it.date == date }
        if (exact != null) return exact.kg.toDouble()

        val before = sortedMeasured.lastOrNull { it.date < date }
        val after = sortedMeasured.firstOrNull { it.date > date }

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

    /**
     * The standing record per lift among the PRs falling on or after [since], newest first,
     * capped at [limit].
     *
     * Filtering *after* [findPrs] rather than narrowing its input is the point of splitting these
     * two: a record is only a record against everything that came before, so the search has to
     * see all of history even when the card shows eight weeks. Narrowing first would make the
     * first session in any window look like a PR — the same warm-up-seeding trap the EMA in
     * `OneRmTrendCalculator` documents.
     *
     * A11: one row per exercise. This used to return every PR EVENT, so a lift improved twice in
     * a window appeared twice — and the lower entry was, by construction, a record the row above
     * it had already beaten. On a real four-week window that spent four of the card's eight rows
     * restating four of the other four. `distinctBy` keeps the FIRST occurrence and the list is
     * date-descending, so the survivor is the newest, which for a PR series is also the best:
     * `findPrs` only emits an event when it clears the running maximum.
     *
     * Deduplicating here rather than in the card keeps [limit] meaning what it says. Applied
     * after `take`, the cap would be spent on rows that then vanished, and a card asking for
     * eight lifts would show three.
     */
    fun recent(allPrs: List<PrEvent>, since: LocalDate, limit: Int): List<PrEvent> =
        allPrs.filter { !it.date.isBefore(since) }
            .distinctBy { it.exerciseId }
            .take(limit)
}
