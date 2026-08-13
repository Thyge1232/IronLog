package com.example.mymenuapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * The post-session survey is the one fatigue signal on the analytics screen that is measured
 * rather than inferred, so the transformations applied to it before plotting — the orientation
 * flip on sleep, the 1–5 to 0–10 rescale, the per-month mean — are worth pinning exactly.
 */
class ReadinessTrendCalculatorTest {

    private val start: LocalDate = LocalDate.of(2025, 6, 2) // a Monday

    private fun session(
        date: LocalDate,
        sleep: Int? = null,
        stress: Int? = null,
        fatigue: Float? = null
    ) = SessionReadiness(date, sleep, stress, fatigue)

    @Test
    fun `no sessions yields no data on any channel`() {
        val result = ReadinessTrendCalculator.compute(
            sessions = emptyList(), startDate = start, periodWeeks = 4
        )

        assertFalse(result.hasData)
        assertFalse(result.sessionFatigue.hasData)
        assertFalse(result.lifeStress.hasData)
        assertFalse(result.sleepDebt.hasData)
    }

    @Test
    fun `session RPE is plotted as logged`() {
        val result = ReadinessTrendCalculator.compute(
            sessions = listOf(session(start, fatigue = 7.5f)),
            startDate = start,
            periodWeeks = 4
        )

        assertEquals(listOf(0f), result.sessionFatigue.xs)
        assertEquals(7.5f, result.sessionFatigue.ys.single(), 0.001f)
    }

    @Test
    fun `good sleep becomes a low debt and bad sleep a high one`() {
        // The orientation flip: sleepQuality is "higher is better", but every line on this
        // chart must mean "higher is worse", so it is plotted as debt.
        val best = ReadinessTrendCalculator.compute(
            sessions = listOf(session(start, sleep = 5)), startDate = start, periodWeeks = 4
        )
        val worst = ReadinessTrendCalculator.compute(
            sessions = listOf(session(start, sleep = 1)), startDate = start, periodWeeks = 4
        )

        assertEquals(2f, best.sleepDebt.ys.single(), 0.001f)
        assertEquals(ReadinessTrendCalculator.WORST, worst.sleepDebt.ys.single(), 0.001f)
    }

    @Test
    fun `life stress keeps its direction and is rescaled onto the ten point axis`() {
        val result = ReadinessTrendCalculator.compute(
            sessions = listOf(session(start, stress = 4)), startDate = start, periodWeeks = 4
        )

        // 4 of 5 stress is bad, and stays high after the rescale — no flip here.
        assertEquals(8f, result.lifeStress.ys.single(), 0.001f)
    }

    @Test
    fun `a channel the lifter never answered stays empty without hiding the others`() {
        val result = ReadinessTrendCalculator.compute(
            sessions = listOf(session(start, sleep = 3), session(start.plusDays(2), sleep = 4)),
            startDate = start,
            periodWeeks = 4
        )

        assertTrue(result.hasData)
        assertTrue(result.sleepDebt.hasData)
        assertFalse(result.sessionFatigue.hasData)
        assertFalse(result.lifeStress.hasData)
    }

    @Test
    fun `sessions outside the window are dropped`() {
        val result = ReadinessTrendCalculator.compute(
            sessions = listOf(
                session(start.minusDays(1), fatigue = 9f),
                session(start, fatigue = 5f),
                session(start.plusDays(29), fatigue = 9f) // after `today`
            ),
            startDate = start,
            periodWeeks = 4,
            // R1: the window ends at today, so the test has to say when today is.
            today = start.plusDays(28)
        )

        assertEquals(listOf(0f), result.sessionFatigue.xs)
        assertEquals(5f, result.sessionFatigue.ys.single(), 0.001f)
    }

    @Test
    fun `two sessions on one day are averaged rather than double-plotted`() {
        val result = ReadinessTrendCalculator.compute(
            sessions = listOf(session(start, fatigue = 4f), session(start, fatigue = 8f)),
            startDate = start,
            periodWeeks = 4
        )

        assertEquals(listOf(0f), result.sessionFatigue.xs)
        assertEquals(6f, result.sessionFatigue.ys.single(), 0.001f)
    }

    @Test
    fun `yearly view takes each month's mean, not its worst session`() {
        val yearStart = LocalDate.of(2025, 1, 1)

        val result = ReadinessTrendCalculator.compute(
            sessions = listOf(
                session(LocalDate.of(2025, 1, 10), fatigue = 4f),
                session(LocalDate.of(2025, 1, 24), fatigue = 8f),
                session(LocalDate.of(2025, 3, 5), fatigue = 9f)   // nothing in February
            ),
            startDate = yearStart,
            periodWeeks = 52,
            today = LocalDate.of(2025, 12, 15)
        )

        assertEquals(listOf(0f, 2f), result.sessionFatigue.xs)
        // Mean of 4 and 8. Taking the worst would give 8 and paint an ordinary month as a
        // bad patch — the same flaw that makes the yearly Form Gap chart hard to read.
        assertEquals(6f, result.sessionFatigue.ys[0], 0.001f)
        assertEquals(9f, result.sessionFatigue.ys[1], 0.001f)
    }

    @Test
    fun `yearly view does not plot a month that has not happened`() {
        val yearStart = LocalDate.of(2025, 1, 1)

        val result = ReadinessTrendCalculator.compute(
            sessions = listOf(
                session(LocalDate.of(2025, 6, 10), fatigue = 5f),
                session(LocalDate.of(2025, 7, 10), fatigue = 9f)
            ),
            startDate = yearStart,
            periodWeeks = 52,
            today = LocalDate.of(2025, 6, 15)
        )

        assertEquals(listOf(5f), result.sessionFatigue.xs)
        assertEquals(5f, result.sessionFatigue.ys.single(), 0.001f)
    }
}
