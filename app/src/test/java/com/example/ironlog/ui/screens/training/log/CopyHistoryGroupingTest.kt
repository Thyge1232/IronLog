package com.example.ironlog.ui.screens.training.log

import com.example.ironlog.data.models.PlannedWorkout
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

// The sheet groups by the passed-in `today` parameter, so week boundaries are assertable.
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

    // Week starts Monday: 10 Aug is this week's Monday, 9 Aug belongs to the week before.
    @Test
    fun `monday of the current week is This Week, the sunday before it is Last Week`() {
        val result = group(LocalDate.of(2026, 8, 10), LocalDate.of(2026, 8, 9))

        assertEquals(listOf(LocalDate.of(2026, 8, 10)), result["This week"]?.map { it.scheduledDate })
        assertEquals(listOf(LocalDate.of(2026, 8, 9)), result["Last week"]?.map { it.scheduledDate })
    }

    @Test
    fun `the monday before last is Older, the sunday after it is Last Week`() {
        val result = group(LocalDate.of(2026, 8, 3), LocalDate.of(2026, 8, 2))

        assertEquals(listOf(LocalDate.of(2026, 8, 3)), result["Last week"]?.map { it.scheduledDate })
        assertEquals(listOf(LocalDate.of(2026, 8, 2)), result["Older"]?.map { it.scheduledDate })
    }

    // Same session, two different `today` values: crossing midnight moves it out of This Week.
    @Test
    fun `crossing midnight moves a session out of This Week`() {
        val monday = session(LocalDate.of(2026, 8, 10))

        val onWednesday = groupSessionsByRecency(listOf(monday), today).toMap()
        val nextWeek = groupSessionsByRecency(listOf(monday), LocalDate.of(2026, 8, 17)).toMap()

        assertEquals(1, onWednesday["This week"]?.size)
        assertEquals(1, nextWeek["Last week"]?.size)
        assertEquals(null, nextWeek["This week"])
    }

    @Test
    fun `sections keep insertion order rather than being re-sorted`() {
        // The sheet renders in list order; groupBy preserves first-seen order so This Week stays above Last Week.
        val result = groupSessionsByRecency(
            listOf(
                session(LocalDate.of(2026, 8, 11)),
                session(LocalDate.of(2026, 8, 5)),
                session(LocalDate.of(2026, 8, 10))
            ),
            today
        )

        assertEquals(listOf("This week", "Last week"), result.map { it.first })
        assertEquals(2, result.first().second.size)
    }

    @Test
    fun `no sessions yields no sections`() {
        assertEquals(emptyList<Pair<String, List<PlannedWorkout>>>(), groupSessionsByRecency(emptyList(), today))
    }
}
