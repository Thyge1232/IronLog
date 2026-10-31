package com.example.mymenuapp.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** One completed session, reduced to when it happened and which program day it was. */
data class RotationSession(
    val date: LocalDate,
    /** `WorkoutDayTemplate.orderIndex` — the day's position in the program. */
    val orderIndex: Int
)

/**
 * Where the lifter is in their program's rotation, and which stretch of days the previous
 * complete rotation covered.
 */
data class RotationWindow(
    val lengthDays: Int,
    val currentStart: LocalDate,
    /** 1-based: on the first day of a rotation this is 1. Never exceeds [lengthDays]. */
    val dayInRotation: Int,
    /** Null until a full earlier rotation exists to compare against. */
    val previousStart: LocalDate? = null,
    val previousEnd: LocalDate? = null,
    /** True when the boundary was inferred from session order rather than assumed. */
    val anchored: Boolean = false
) {
    val previousRange: Pair<LocalDate, LocalDate>?
        get() = previousStart?.let { start -> previousEnd?.let { end -> start to end } }
}

/**
 * A concrete rotation window, for callers that ask about a particular date rather than "now".
 */
data class RotationRange(
    val start: LocalDate,
    val end: LocalDate,
    val lengthDays: Int,
    /** False when the boundary could not be inferred and a rolling window stood in for it. */
    val anchored: Boolean,
    /** True when the window reaches today, so the count inside it is still running. */
    val isCurrent: Boolean
)

/**
 * Works out the current rotation from the sessions actually logged.
 *
 * A calendar week is the wrong window for any program whose rotation is not seven days. On an
 * 8-day rotation the cycle slips one day against the week every time round, so a Mon–Sun window
 * holds four training days some weeks and five in others — a ±20% swing on identical training,
 * and a swing that WALKS rather than scattering, producing runs of "under target" weeks that
 * mean nothing.
 *
 * Nothing in the schema records which rotation a session belonged to: sessions are created one
 * at a time for a chosen date (`LoggingRepository.createSessionFromTemplate`), so the rotation
 * has to be inferred. The signal used here is that a rotation restarts when the program day's
 * order index stops increasing — day 4 followed by day 1 is a new cycle. That needs no schema
 * change and tolerates a skipped day, because a skip still leaves the order ascending.
 */
object RotationCalculator {

    /** Fallback when there is no program to read a rotation from. */
    const val DEFAULT_LENGTH_DAYS = 7

    /**
     * @param sessions completed sessions in ascending date order.
     * @param trainingDays days in the program that carry work.
     * @param restDaysPerRotation `ProgramTemplate.restDaysPerRotation`; -1 means "auto", which
     *   pads the rotation out to a seven-day week — the same rule the program builder's volume
     *   sheet uses, so the two screens cannot disagree about how long a rotation is.
     */
    fun resolve(
        sessions: List<RotationSession>,
        trainingDays: Int,
        restDaysPerRotation: Int,
        restDaysInList: Int = 0,
        today: LocalDate = LocalDate.now()
    ): RotationWindow {
        val length = rotationLength(trainingDays, restDaysInList, restDaysPerRotation)

        val boundaries = boundaryDates(sessions, length)

        if (boundaries.isEmpty()) {
            // No sessions at all — fall back to a rolling window ending today.
            val start = today.minusDays((length - 1).toLong())
            return RotationWindow(
                lengthDays = length,
                currentStart = start,
                dayInRotation = length,
                anchored = false
            )
        }

        val inferredStart = boundaries.last()
        val elapsed = ChronoUnit.DAYS.between(inferredStart, today).toInt()

        // A boundary older than one rotation means the lifter has drifted off the program — a
        // long break, or days run out of order. Anchoring to it would report a "rotation" of
        // thirty days. Fall back to a rolling window and say the boundary was not anchored.
        if (elapsed !in 0 until length) {
            val start = today.minusDays((length - 1).toLong())
            return RotationWindow(
                lengthDays = length,
                currentStart = start,
                dayInRotation = length,
                anchored = false
            )
        }

        // The previous complete rotation runs from the boundary before this one up to the day
        // before the current one starts.
        val candidatePrevStart = boundaries.dropLast(1).lastOrNull()
        val previousStart = if (
            candidatePrevStart != null &&
            ChronoUnit.DAYS.between(candidatePrevStart, inferredStart) <= length * 2L
        ) {
            candidatePrevStart
        } else {
            null
        }

        return RotationWindow(
            lengthDays = length,
            currentStart = inferredStart,
            dayInRotation = elapsed + 1,
            previousStart = previousStart,
            previousEnd = previousStart?.let { inferredStart.minusDays(1) },
            anchored = true
        )
    }

    /**
     * The dates on which a rotation started: the first logged session, and every session whose
     * program-day order failed to advance on the one before it. Shared by [resolve] and
     * [windowContaining] so the analytics heatmap and the logging screen's muscle bar can never
     * disagree about where a rotation begins.
     */
    private fun boundaryDates(
        sessions: List<RotationSession>,
        length: Int = Int.MAX_VALUE
    ): List<LocalDate> {
        val ordered = sessions.sortedBy { it.date }
        return ordered.indices
            .filter { i ->
                i == 0 ||
                    ordered[i].orderIndex <= ordered[i - 1].orderIndex ||
                    ChronoUnit.DAYS.between(ordered[i - 1].date, ordered[i].date) >= length
            }
            .map { ordered[it].date }
    }

    /**
     * The rotation that [date] falls inside — for screens that browse a calendar rather than
     * always meaning "now".
     *
     * A past rotation is returned complete; the one containing today stops at today, because a
     * running count must not include days that have not happened. [RotationRange.isCurrent] says
     * which of the two it is, so the caller can label a partial count as partial.
     */
    fun windowContaining(
        sessions: List<RotationSession>,
        trainingDays: Int,
        restDaysPerRotation: Int,
        restDaysInList: Int = 0,
        date: LocalDate,
        today: LocalDate = LocalDate.now()
    ): RotationRange {
        val length = rotationLength(trainingDays, restDaysInList, restDaysPerRotation)
        val boundaries = boundaryDates(sessions, length)
        val startIndex = boundaries.indexOfLast { !it.isAfter(date) }

        // Either nothing was logged before this date, or the nearest boundary is further back
        // than a whole rotation — a break in training, or days run badly out of order. Anchoring
        // to it would report a thirty-day "rotation", so fall back to a rolling window and let
        // `anchored` tell the caller not to present it as a rotation.
        val start = boundaries.getOrNull(startIndex)
        if (start == null || ChronoUnit.DAYS.between(start, date) >= length) {
            val rollingStart = date.minusDays((length - 1).toLong())
            return RotationRange(
                start = rollingStart,
                end = minOf(date, today),
                lengthDays = length,
                anchored = false,
                isCurrent = !date.isBefore(today)
            )
        }

        val next = boundaries.getOrNull(startIndex + 1)
        val naturalEnd = start.plusDays((length - 1).toLong())
        val end = if (next != null) minOf(next.minusDays(1), naturalEnd) else naturalEnd
        return RotationRange(
            start = start,
            end = minOf(end, today),
            lengthDays = length,
            anchored = true,
            isCurrent = !end.isBefore(today)
        )
    }

    /**
     * Rotation length in days. THE single derivation — the analytics heatmap and the program
     * builder's volume sheet both call this, so they cannot disagree about how long a rotation
     * is. They did once, and both screens were quietly wrong in the same direction.
     *
     * Rest is expressed two ways in this app, and they must never be added together:
     *
     *  - [restDaysInList] — `WorkoutDayTemplate.isRestDay` days sitting in the program's day
     *    sequence. This says WHERE the rest falls, not merely how much, so it wins when present.
     *    Nothing writes it today; the builder cannot create rest days.
     *  - [restDaysPerRotation] — `ProgramTemplate.restDaysPerRotation`, a bare count, added
     *    because the builder could not express the above. -1 means "auto".
     *
     * Counting both would double the rest for any program that ever gains real rest days.
     */
    fun rotationLength(
        trainingDays: Int,
        restDaysInList: Int = 0,
        restDaysPerRotation: Int = -1
    ): Int {
        if (trainingDays <= 0) return DEFAULT_LENGTH_DAYS
        val rest = when {
            restDaysInList > 0 -> restDaysInList
            restDaysPerRotation >= 0 -> restDaysPerRotation
            else -> (DEFAULT_LENGTH_DAYS - trainingDays).coerceAtLeast(0)
        }
        return (trainingDays + rest).coerceAtLeast(1)
    }

    /** A weekly target expressed over a rotation of [lengthDays]. 14/week over 8 days = 16. */
    @Deprecated(
        message = "Brug computeEffectiveTarget med rotationDays eller RotationFactor for at undgå compound rounding fejl.",
        level = DeprecationLevel.WARNING
    )
    fun scaleWeeklyTarget(weeklyTarget: Int, lengthDays: Int): Int =
        Math.round(weeklyTarget * lengthDays / DEFAULT_LENGTH_DAYS.toFloat())
}
