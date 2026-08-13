package com.example.mymenuapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Characterisation tests for the Strength chart's maths, extracted from `AnalyticsViewModel`.
 *
 * Only the yearly branch reads `today`, so every non-yearly case here is time-independent by
 * construction — the yearly ones pass an explicit date.
 */
class OneRmTrendCalculatorTest {

    private val start: LocalDate = LocalDate.of(2025, 6, 2) // a Monday

    private fun point(
        date: LocalDate,
        e1rm: Float,
        weight: Float = 100f,
        rpe: Float? = null
    ) = Session1RMPoint(
        date = date,
        raw1RM = e1rm,
        topWeight = weight,
        hasRpe = rpe != null,
        topRpe = rpe
    )

    @Test
    fun `no points yields no data and no PR`() {
        val result = OneRmTrendCalculator.compute(
            points = emptyList(), startDate = start, periodWeeks = 4
        )

        assertFalse(result.hasData)
        assertTrue(result.scatterX.isEmpty())
        assertTrue(result.trendY.isEmpty())
        assertNull(result.historicalPR)
    }

    @Test
    fun `scatter x is the day offset from the window start`() {
        val result = OneRmTrendCalculator.compute(
            points = listOf(
                point(start, 100f),
                point(start.plusDays(3), 105f),
                point(start.plusDays(10), 110f)
            ),
            startDate = start,
            periodWeeks = 4
        )

        assertEquals(listOf(0f, 3f, 10f), result.scatterX)
        assertEquals(listOf(100f, 105f, 110f), result.scatterY)
        assertTrue(result.hasData)
    }

    @Test
    fun `sessions past the end of the window are dropped`() {
        val result = OneRmTrendCalculator.compute(
            points = listOf(
                point(start, 100f),
                point(start.plusDays(29), 120f) // after `today`
            ),
            startDate = start,
            periodWeeks = 4,
            // R1: the window ends at TODAY, not at startDate + periodWeeks * 7. Passing it
            // explicitly is what keeps this test off the calendar — without it the window is
            // however long it happens to be when the suite runs.
            today = start.plusDays(28)
        )

        assertEquals(listOf(0f), result.scatterX)
        assertEquals(listOf(100f), result.scatterY)
    }

    @Test
    fun `history before the window seeds the trend without being plotted`() {
        // Eight pre-window sessions flat at 100 leave the EMA sitting at 100. The first plotted
        // session at 110 must therefore land on 0.30*110 + 0.70*100 = 103, not on 110 — this is
        // the whole point of the warm-up, and the assertion that would fail if it were dropped.
        val warmup = (1..8).map { point(start.minusDays(it * 7L), 100f) }

        val result = OneRmTrendCalculator.compute(
            points = warmup + point(start, 110f),
            startDate = start,
            periodWeeks = 4
        )

        assertEquals(listOf(0f), result.scatterX)      // warm-up is not plotted
        assertEquals(1, result.trendY.size)
        assertEquals(103f, result.trendY.first(), 0.01f)
    }

    @Test
    fun `without prior history the trend starts on the first session`() {
        val result = OneRmTrendCalculator.compute(
            points = listOf(point(start, 110f), point(start.plusDays(7), 120f)),
            startDate = start,
            periodWeeks = 4
        )

        assertEquals(110f, result.trendY.first(), 0.001f)
        // Second point: 0.30*120 + 0.70*110 = 113
        assertEquals(113f, result.trendY[1], 0.01f)
    }

    @Test
    fun `the measured single is the PR line, above the plotted maximum`() {
        val result = OneRmTrendCalculator.compute(
            points = listOf(point(start, 100f), point(start.plusDays(7), 110f)),
            startDate = start,
            periodWeeks = 4,
            measuredSingle = 150.0
        )

        assertEquals(150.0, result.historicalPR!!, 0.001)
    }

    @Test
    fun `the measured single stays the PR line even when the curve climbs above it`() {
        // R7 inverts R5. R5 made the line `max(single, plotted max)` so the newest dot could never
        // sit above it; the owner then ruled that the line must always state a measured 1RM, and a
        // line that follows the curve is an estimate. So the line stays at 123.8 and the 135.1 dot
        // is allowed to sit above it — the card says "Est. above PR" rather than "At PR".
        val result = OneRmTrendCalculator.compute(
            points = listOf(point(start, 100f), point(start.plusDays(7), 135.1f)),
            startDate = start,
            periodWeeks = 4,
            measuredSingle = 123.8
        )

        assertEquals(123.8, result.historicalPR!!, 0.001)
        assertTrue(result.scatterY.any { it > result.historicalPR!! })
    }

    @Test
    fun `without a measured single there is no PR line at all`() {
        // R7 AC2. The plotted maximum used to stand in, which drew a `Lifted PR` line from an
        // estimate. Null here is what removes the line, the legend swatch and the card's subtitle
        // downstream — all three already key off it.
        val result = OneRmTrendCalculator.compute(
            points = listOf(point(start, 100f), point(start.plusDays(7), 110f)),
            startDate = start,
            periodWeeks = 4,
            measuredSingle = null
        )

        assertTrue(result.hasData)
        assertNull(result.historicalPR)
    }

    @Test
    fun `a zero-weight single is not a PR line`() {
        val result = OneRmTrendCalculator.compute(
            points = listOf(point(start, 100f)),
            startDate = start,
            periodWeeks = 4,
            measuredSingle = 0.0
        )

        assertNull(result.historicalPR)
    }

    @Test
    fun `the y-range still spans the curve when no PR line is drawn`() {
        // R7 AC5. The PR line had been the chart's upper anchor for lifts whose line came from the
        // plotted maximum; removing it must not collapse the axis onto a subset of the curve.
        val result = OneRmTrendCalculator.compute(
            points = listOf(point(start, 100f), point(start.plusDays(7), 110f)),
            startDate = start,
            periodWeeks = 4,
            measuredSingle = null
        )

        assertNull(result.historicalPR)
        assertEquals(100f, result.scatterY.min(), 0.001f)
        assertEquals(110f, result.scatterY.max(), 0.001f)
    }

    @Test
    fun `yearly view plots one point per month at the month's peak`() {
        val yearStart = LocalDate.of(2025, 1, 1)
        val today = LocalDate.of(2025, 12, 15)

        val result = OneRmTrendCalculator.compute(
            points = listOf(
                point(LocalDate.of(2025, 1, 10), 100f),
                point(LocalDate.of(2025, 1, 25), 108f), // January's peak
                point(LocalDate.of(2025, 3, 4), 112f)   // nothing in February
            ),
            startDate = yearStart,
            periodWeeks = 52,
            today = today
        )

        assertEquals(listOf(0f, 2f), result.scatterX)   // month indices, February skipped
        assertEquals(listOf(108f, 112f), result.scatterY)
    }

    @Test
    fun `yearly view does not reserve a slot for a month that has not happened`() {
        // The right edge is the CURRENT month. A session dated into the following month must not
        // create a plotted point — this is the coupling with StrengthCard.getMaxX that made the
        // yearly Strength chart one month wider than Fatigue and Volume.
        val yearStart = LocalDate.of(2025, 1, 1)
        val today = LocalDate.of(2025, 6, 15)

        val result = OneRmTrendCalculator.compute(
            points = listOf(
                point(LocalDate.of(2025, 6, 10), 100f),
                point(LocalDate.of(2025, 7, 10), 200f)
            ),
            startDate = yearStart,
            periodWeeks = 52,
            today = today
        )

        assertEquals(listOf(5f), result.scatterX)
        assertEquals(listOf(100f), result.scatterY)
    }

    // ── the session list under the chart (B6) ───────────────────────────────

    @Test
    fun `the session list covers the same window as the scatter`() {
        // The list and the curve are read as one thing, so they must not be able to disagree
        // about where the window starts. Deriving the list here rather than in the ViewModel is
        // what makes that structural — the VolumeCard bug (rule 12) was two places computing one
        // edge, and a whole month's bar stopped rendering.
        val result = OneRmTrendCalculator.compute(
            points = listOf(
                point(start.minusDays(5), 90f),
                point(start, 100f),
                point(start.plusDays(10), 110f),
                point(start.plusDays(40), 120f)   // past today
            ),
            startDate = start,
            periodWeeks = 4,
            today = start.plusDays(28)
        )

        assertEquals(result.scatterY.size, result.sessions.size)
        assertEquals(listOf(110f, 100f), result.sessions.map { it.raw1RM })
    }

    @Test
    fun `a session in the window's Monday-snapped tail is plotted`() {
        // R1. The screen hands this calculator a startDate snapped back to the previous Monday,
        // so a "4 weeks" window is 28 days only when today is a Monday — on a Thursday it is 31.
        // Deriving the end from `periodWeeks * 7` clipped those extra days, and on 2026-08-13 that
        // removed three real training days from the curve and the session list for every exercise.
        // The bound has to come from the window, not from its name.
        val today = start.plusDays(31)

        val result = OneRmTrendCalculator.compute(
            points = listOf(
                point(start, 100f),
                point(start.plusDays(29), 120f)  // inside the window, past periodWeeks * 7
            ),
            startDate = start,
            periodWeeks = 4,
            today = today
        )

        assertEquals(listOf(0f, 29f), result.scatterX)
        assertEquals(listOf(100f, 120f), result.scatterY)
        assertEquals(2, result.sessions.size)
    }

    @Test
    fun `the session list is newest first`() {
        // The chart reads left to right in time; the list reads top down in recency. A lifter
        // opening it wants the last session, not the first one of the period.
        val result = OneRmTrendCalculator.compute(
            points = listOf(
                point(start, 100f),
                point(start.plusDays(7), 105f),
                point(start.plusDays(14), 110f)
            ),
            startDate = start,
            periodWeeks = 4
        )

        assertEquals(
            listOf(start.plusDays(14), start.plusDays(7), start),
            result.sessions.map { it.date }
        )
    }

    @Test
    fun `warm-up history seeds the trend without appearing in the list`() {
        // The fetch deliberately reaches 26 weeks before the window so the EMA starts settled.
        // Those sessions are not in the period and must not be listed as if they were.
        val result = OneRmTrendCalculator.compute(
            points = (1..10).map { point(start.minusWeeks(it.toLong()), 90f) } +
                    point(start.plusDays(2), 100f),
            startDate = start,
            periodWeeks = 4
        )

        assertEquals(1, result.sessions.size)
        assertEquals(start.plusDays(2), result.sessions.first().date)
    }

    @Test
    fun `the yearly list stays per session while the scatter aggregates to months`() {
        // Not a contradiction: the chart plots one dot per month and the list stays at session
        // granularity, because the finer of the two is the one worth listing. Pinned so nobody
        // "fixes" the list to match the dot count.
        val yearStart = LocalDate.of(2025, 1, 1)
        val today = LocalDate.of(2025, 6, 15)

        val result = OneRmTrendCalculator.compute(
            points = listOf(
                point(LocalDate.of(2025, 3, 3), 100f),
                point(LocalDate.of(2025, 3, 17), 105f),
                point(LocalDate.of(2025, 4, 7), 110f)
            ),
            startDate = yearStart,
            periodWeeks = 52,
            today = today
        )

        assertEquals("one dot per month", 2, result.scatterY.size)
        assertEquals("one row per session", 3, result.sessions.size)
    }

    @Test
    fun `reps travel with the session so the list can show the lift`() {
        val result = OneRmTrendCalculator.compute(
            points = listOf(
                Session1RMPoint(
                    date = start.plusDays(1), raw1RM = 120f, topWeight = 100f,
                    hasRpe = true, topRpe = 8f, topReps = 5
                )
            ),
            startDate = start,
            periodWeeks = 4
        )

        assertEquals(5, result.sessions.single().topReps)
        assertEquals(100f, result.sessions.single().topWeight, 0.001f)
    }
}
