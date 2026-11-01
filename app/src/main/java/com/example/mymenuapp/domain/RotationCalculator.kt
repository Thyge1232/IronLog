package com.example.mymenuapp.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** One completed session, reduced to when it happened and which program day it was. */
data class RotationSession(
    val date: LocalDate,
    /** `WorkoutDayTemplate.orderIndex` — the day's position in the program. */
    val orderIndex: Int
)

/** Where the lifter is in the program's rotation and previous rotation range. */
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

/** Works out current rotation from logged sessions (restarts when orderIndex stops increasing). */
object RotationCalculator {

    /** Fallback when there is no program to read a rotation from. */
    const val DEFAULT_LENGTH_DAYS = 7

    /** Resolves rotation window for completed sessions and program configuration. */
    fun resolve(
        sessions: List<RotationSession>,
        trainingDays: Int,
        restDaysPerRotation: Int,
        restDaysInList: Int = 0,
        timeSource: TimeSource? = null,
        today: LocalDate = timeSource?.today() ?: LocalDate.now()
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

    /** Rotation boundary dates: first session and sessions where orderIndex failed to advance. */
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

    /** The rotation that [date] falls inside for calendar browsing. */
    fun windowContaining(
        sessions: List<RotationSession>,
        trainingDays: Int,
        restDaysPerRotation: Int,
        restDaysInList: Int = 0,
        date: LocalDate,
        timeSource: TimeSource? = null,
        today: LocalDate = timeSource?.today() ?: LocalDate.now()
    ): RotationRange {
        val length = rotationLength(trainingDays, restDaysInList, restDaysPerRotation)
        val boundaries = boundaryDates(sessions, length)
        val startIndex = boundaries.indexOfLast { !it.isAfter(date) }

        // Fall back to rolling window if nearest boundary is missing or exceeds rotation length.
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

    /** Rotation length in days; restDaysInList wins over restDaysPerRotation when present. */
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
