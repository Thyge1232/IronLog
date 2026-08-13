package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.models.PlannedWorkout
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/**
 * S5. The Copy from History sheet's week split used to read `LocalDate.now()` inside
 * `remember(sessions)`, so it froze for the sheet's lifetime and could not be tested at all
 * without waiting for a calendar day to pass. `today` is a parameter now, so the boundaries are
 * assertable.
 */
class CopyHistoryGroupingTest {

    // A Wednesday, so "this week" has a Monday behind it and days on either side.
    private val today: LocalDate = LocalDate.of(2026, 8, 12)

    private fun session(date: LocalDate, id: Long = date.toEpochDay()) = PlannedWorkout(
        id = id,
        scheduledDate = date,
        programId = 1L,
        dayId = 1L,
        dayType = "UPPER"
    )

    private fun group(vararg dates: LocalDate) =
        groupSessionsByRecency(dates.map { session(it) }, today).toMap()

    @Test
    fun `monday of the current week is This Week, the sunday before it is Last Week`() {
        // The boundary itself, from both sides. Week starts Monday: 10 Aug is this week's Monday,
        // 9 Aug is the Sunday that belongs to the week before.
        val result = group(LocalDate.of(2026, 8, 10), LocalDate.of(2026, 8, 9))

        assertEquals(listOf(LocalDate.of(2026, 8, 10)), result["This Week"]?.map { it.scheduledDate })
        assertEquals(listOf(LocalDate.of(2026, 8, 9)), result["Last Week"]?.map { it.scheduledDate })
    }

    @Test
    fun `the monday before last is Older, the sunday after it is Last Week`() {
        val result = group(LocalDate.of(2026, 8, 3), LocalDate.of(2026, 8, 2))

        assertEquals(listOf(LocalDate.of(2026, 8, 3)), result["Last Week"]?.map { it.scheduledDate })
        assertEquals(listOf(LocalDate.of(2026, 8, 2)), result["Older"]?.map { it.scheduledDate })
    }

    @Test
    fun `crossing midnight moves a session out of This Week`() {
        // The bug this fix exists for: the sheet was opened on the 12th and still held that
        // Monday as "This Week" days later. Same session, two different `today` values.
        val monday = session(LocalDate.of(2026, 8, 10))

        val onWednesday = groupSessionsByRecency(listOf(monday), today).toMap()
        val nextWeek = groupSessionsByRecency(listOf(monday), LocalDate.of(2026, 8, 17)).toMap()

        assertEquals(1, onWednesday["This Week"]?.size)
        assertEquals(1, nextWeek["Last Week"]?.size)
        assertEquals(null, nextWeek["This Week"])
    }

    @Test
    fun `sections keep insertion order rather than being re-sorted`() {
        // The sheet renders these in list order; groupBy preserves first-seen order, and the
        // caller relies on it to put This Week above Last Week.
        val result = groupSessionsByRecency(
            listOf(
                session(LocalDate.of(2026, 8, 11)),
                session(LocalDate.of(2026, 8, 5)),
                session(LocalDate.of(2026, 8, 10))
            ),
            today
        )

        assertEquals(listOf("This Week", "Last Week"), result.map { it.first })
        assertEquals(2, result.first().second.size)
    }

    @Test
    fun `no sessions yields no sections`() {
        assertEquals(emptyList<Pair<String, List<PlannedWorkout>>>(), groupSessionsByRecency(emptyList(), today))
    }
}
