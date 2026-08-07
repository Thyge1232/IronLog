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
                point(start.plusDays(29), 120f) // 4 weeks = 28 days
            ),
            startDate = start,
            periodWeeks = 4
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
    fun `an actual PR wins over the plotted maximum`() {
        val result = OneRmTrendCalculator.compute(
            points = listOf(point(start, 100f), point(start.plusDays(7), 110f)),
            startDate = start,
            periodWeeks = 4,
            actualPR = 150.0
        )

        assertEquals(150.0, result.historicalPR!!, 0.001)
    }

    @Test
    fun `without an actual PR the plotted maximum stands in`() {
        val result = OneRmTrendCalculator.compute(
            points = listOf(point(start, 100f), point(start.plusDays(7), 110f)),
            startDate = start,
            periodWeeks = 4,
            actualPR = null
        )

        assertEquals(110.0, result.historicalPR!!, 0.001)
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
}
