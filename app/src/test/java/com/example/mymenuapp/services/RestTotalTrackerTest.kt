package com.example.mymenuapp.services

import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.TimerManager
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Test

/** R7:LOGIC-001: totalSeconds on TimerManager is the single source of truth for notification progress. */
class RestTotalTrackerTest {

    private class FakeClock(var nowMs: Long = 0L) : TimeSource {
        override fun elapsedRealtimeMs(): Long = nowMs
        override fun wallClockMs(): Long = nowMs
    }

    private fun timerManager(clock: FakeClock = FakeClock()): TimerManager {
        val prefs = mockk<UserPreferencesRepository>()
        every { prefs.getTimerDeadline() } returns flowOf(null)
        every { prefs.getTimerTotalSeconds() } returns flowOf(null)
        every { prefs.getTimerNextSetSnapshot() } returns flowOf(null)
        coEvery { prefs.saveTimerDeadline(any()) } just Runs
        coEvery { prefs.clearTimerDeadline() } just Runs
        coEvery { prefs.saveTimerSession(any(), any()) } just Runs
        coEvery { prefs.clearTimerSession() } just Runs
        coEvery { prefs.saveTimerNextSetSnapshot(any()) } just Runs
        coEvery { prefs.clearTimerNextSetSnapshot() } just Runs
        return TimerManager(prefs, clock, UnconfinedTestDispatcher())
    }

    // R7:LOGIC-001
    @Test
    fun `a plus thirty while running raises the total the progress divides by`() {
        val clock = FakeClock()
        val manager = timerManager(clock)
        manager.startTimer(120)

        assertEquals(120, manager.timerState.value.totalSeconds)
        manager.addTime(ADD_30_SECONDS)
        assertEquals(150, manager.timerState.value.totalSeconds)
        clock.nowMs = 1_000L
        manager.tick()
        assertEquals("a normal tick does not add again", 150, manager.timerState.value.totalSeconds)
    }

    @Test
    fun `plus thirty after rest over becomes a fresh thirty second rest`() {
        val clock = FakeClock()
        val manager = timerManager(clock)
        manager.startTimer(120)
        clock.nowMs = 120_000L
        manager.tick()

        manager.addTime(ADD_30_SECONDS)

        assertEquals(30, manager.timerState.value.totalSeconds)
    }

    @Test
    fun `a new rest resets the total instead of inheriting the old one`() {
        val manager = timerManager()
        manager.startTimer(180)
        manager.addTime(ADD_30_SECONDS)

        manager.startTimer(60)

        assertEquals(60, manager.timerState.value.totalSeconds)
    }
}
