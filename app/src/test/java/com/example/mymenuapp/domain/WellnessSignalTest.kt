package com.example.mymenuapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * This is the only channel that can talk the app OUT of "your form is fine", so the gate, the
 * averaging and the scale it reads the three answers on are each pinned separately.
 */
class WellnessSignalTest {

    private val today: LocalDate = LocalDate.of(2025, 6, 30)

    private fun session(
        date: LocalDate,
        sleep: Int? = null,
        stress: Int? = null,
        fatigue: Float? = null
    ) = SessionReadiness(date, sleep, stress, fatigue)

    /** `n` consecutive days ending yesterday, so nothing sits on or past [today]. */
    private fun days(n: Int): List<LocalDate> = (n downTo 1).map { today.minusDays(it.toLong()) }

    /**
     * The same answer repeated over the smallest window the gate accepts, so a test about the
     * SCALE does not quietly become a test about reliability. Identical sessions mean the mean
     * over sessions is the single session's own value.
     */
    private fun minimumWindow(build: (LocalDate) -> SessionReadiness): List<SessionReadiness> =
        days(WellnessSignal.MIN_ANSWERED_SESSIONS).map(build)

    @Test
    fun `no sessions at all is unreliable, not fresh`() {
        val result = WellnessSignal.compute(emptyList(), today)

        assertFalse(result.reliable)
        assertFalse(result.elevated)
    }

    @Test
    fun `each channel is read on the same scale the chart plots it`() {
        // Binds the conversion to ReadinessTrendCalculator instead of restating it: whatever the
        // chart draws for a session is what this averages for the same session. A copied constant
        // here would pass this file and drift from the graph.
        val day = today.minusDays(1)
        listOf<(LocalDate) -> SessionReadiness>(
            { d -> session(d, sleep = 2) },
            { d -> session(d, sleep = 5) },
            { d -> session(d, stress = 4) },
            { d -> session(d, stress = 3) },
            { d -> session(d, fatigue = 8f) },
            { d -> session(d, fatigue = 6f) }
        ).forEach { build ->
            val trend = ReadinessTrendCalculator.compute(listOf(build(day)), day, 4, today)
            val plotted = (trend.sleepDebt.ys + trend.lifeStress.ys + trend.sessionFatigue.ys).single()

            assertEquals(
                "${build(day)} plots at $plotted",
                plotted >= WellnessSignal.ELEVATED_THRESHOLD,
                WellnessSignal.compute(minimumWindow(build), today).elevated
            )
        }
    }

    @Test
    fun `the elevated threshold includes its own value`() {
        assertTrue(
            WellnessSignal.compute(minimumWindow { session(it, fatigue = 6.5f) }, today).elevated
        )
        assertFalse(
            WellnessSignal.compute(minimumWindow { session(it, fatigue = 6.4f) }, today).elevated
        )
    }

    @Test
    fun `an unanswered channel is silence, not a good score`() {
        // Fatigue 9 alone is the mean of what was answered.
        assertTrue(
            WellnessSignal.compute(minimumWindow { session(it, fatigue = 9f) }, today).elevated
        )
        // The same 9 beside good sleep (debt 2) averages to 5.5 — the answer pulls it down, the
        // absence of one does not.
        assertFalse(
            WellnessSignal.compute(
                minimumWindow { session(it, fatigue = 9f, sleep = 5) }, today
            ).elevated
        )
    }

    @Test
    fun `two answered sessions are too few even when they are all there is`() {
        // The gate that actually bites, measured from below. The screen's query only ever hands
        // over sessions that carry an answer, so the 50% share is always satisfied — without a
        // floor, two bad evenings in an otherwise empty period would move the verdict on their own.
        // The floor was four until the owner lowered it 2026-08-17; this pair is the boundary.
        val thin = days(2).map { session(it, fatigue = 10f) }

        val result = WellnessSignal.compute(thin, today)

        assertFalse(result.reliable)
        assertFalse("an unreliable reading withholds its claim, it does not invert it", result.elevated)
    }

    @Test
    fun `three answered sessions clear the minimum`() {
        val enough = days(3).map { session(it, fatigue = 10f) }

        val result = WellnessSignal.compute(enough, today)

        assertEquals(3, WellnessSignal.MIN_ANSWERED_SESSIONS)
        assertTrue(result.reliable)
        assertTrue(result.elevated)
    }

    @Test
    fun `the share gate passes at exactly half the sessions and fails just below`() {
        val dates = days(8)
        val answered = { date: LocalDate -> session(date, fatigue = 9f) }
        val silent = { date: LocalDate -> session(date) }

        // Since MIN_ANSWERED_SESSIONS dropped to 3 (owner, 2026-08-17) this test measures the
        // share ALONE: `justUnder`'s three answers clear the floor and fail only on 3/8 < 50%.
        // At a floor of four the two conditions coincided and this could not tell them apart.
        val half = dates.mapIndexed { i, d -> if (i < 4) answered(d) else silent(d) }
        val justUnder = dates.mapIndexed { i, d -> if (i < 3) answered(d) else silent(d) }

        assertTrue(WellnessSignal.compute(half, today).reliable)
        assertTrue(WellnessSignal.compute(half, today).elevated)
        assertFalse(WellnessSignal.compute(justUnder, today).reliable)
        // Under the gate the claim is withheld, not inverted into freshness.
        assertFalse(WellnessSignal.compute(justUnder, today).elevated)
    }

    @Test
    fun `only the trailing sessions count`() {
        val dates = days(12)
        // Four brutal weeks followed by eight easy sessions: the window has moved on.
        val recovered = dates.mapIndexed { i, d ->
            if (i < 4) session(d, fatigue = 10f) else session(d, fatigue = 3f)
        }
        val worsening = dates.mapIndexed { i, d ->
            if (i < 4) session(d, fatigue = 3f) else session(d, fatigue = 10f)
        }

        assertEquals(8, WellnessSignal.TRAILING_SESSIONS)
        assertFalse(WellnessSignal.compute(recovered, today).elevated)
        assertTrue(WellnessSignal.compute(worsening, today).elevated)
    }

    @Test
    fun `the mean is taken across the sessions, not from the worst one`() {
        val dates = days(4)
        val sessions = listOf(
            session(dates[0], fatigue = 10f),
            session(dates[1], fatigue = 5f),
            session(dates[2], fatigue = 5f),
            session(dates[3], fatigue = 5f)
        )

        // 6.25 — one brutal day inside four does not carry the verdict on its own.
        assertTrue(WellnessSignal.compute(sessions, today).reliable)
        assertFalse(WellnessSignal.compute(sessions, today).elevated)
    }

    @Test
    fun `a session dated past today cannot push a real one out of the window`() {
        val filled = days(8).map { session(it, fatigue = 3f) }
        val future = session(today.plusDays(3), fatigue = 10f)

        val result = WellnessSignal.compute(filled + future, today)

        assertTrue(result.reliable)
        assertFalse(result.elevated)
    }

    @Test
    fun `all three channels are averaged together within a session`() {
        // Sleep 2 -> debt 8, stress 4 -> 8, fatigue 8 -> mean 8.
        assertTrue(
            WellnessSignal.compute(
                minimumWindow { session(it, sleep = 2, stress = 4, fatigue = 8f) }, today
            ).elevated
        )
        // Sleep 4 -> debt 4, stress 2 -> 4, fatigue 4 -> mean 4.
        assertFalse(
            WellnessSignal.compute(
                minimumWindow { session(it, sleep = 4, stress = 2, fatigue = 4f) }, today
            ).elevated
        )
    }
}
