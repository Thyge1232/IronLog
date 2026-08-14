package com.example.mymenuapp.domain

import com.example.mymenuapp.data.repository.UserPreferencesRepository
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerManagerTest {

    /** Both clocks are independently settable, which is the whole point — see [TimeSource]. */
    private class FakeTimeSource(
        var elapsed: Long = 0L,
        var wallClock: Long = 0L
    ) : TimeSource {
        override fun elapsedRealtimeMs(): Long = elapsed
        override fun wallClockMs(): Long = wallClock
    }

    private val userPrefs = mockk<UserPreferencesRepository>()
    private val testDispatcher = UnconfinedTestDispatcher()

    private fun timerManager(
        timeSource: FakeTimeSource,
        savedDeadline: Long? = null
    ): TimerManager {
        every { userPrefs.getTimerDeadline() } returns flowOf(savedDeadline)
        coEvery { userPrefs.saveTimerDeadline(any()) } just Runs
        coEvery { userPrefs.clearTimerDeadline() } just Runs
        return TimerManager(userPrefs, timeSource, testDispatcher)
    }

    @Test
    fun `a fresh manager with no saved deadline is not running`() = runTest {
        val manager = timerManager(FakeTimeSource())

        assertFalse(manager.timerState.value.isRunning)
        assertEquals(0, manager.timerState.value.secondsRemaining)
    }

    @Test
    fun `starting a timer persists a WALL-CLOCK deadline, not the elapsed-realtime one`() = runTest {
        // The two clocks are deliberately far apart here: if the implementation ever goes
        // back to persisting elapsed-realtime, this catches it immediately.
        val time = FakeTimeSource(elapsed = 500_000L, wallClock = 1_700_000_000_000L)
        val manager = timerManager(time)
        val saved = slot<Long>()
        coEvery { userPrefs.saveTimerDeadline(capture(saved)) } just Runs

        manager.startTimer(120)

        assertEquals(1_700_000_120_000L, saved.captured) // wall clock + 120s
        assertEquals(120, manager.timerState.value.secondsRemaining)
        assertTrue(manager.timerState.value.isRunning)
    }

    @Test
    fun `a deadline saved before a reboot does not resurrect as a huge countdown`() = runTest {
        // THE REGRESSION THIS GUARDS: elapsed-realtime resets to ~0 on reboot. A deadline
        // persisted as elapsed-realtime (e.g. 432000120, from a device up ~5 days) would,
        // after reboot, compare as "still in the future" and produce a ~120-hour timer.
        // Because the stored value is wall-clock, an expired rest is correctly seen as
        // expired regardless of how long the device had been up when it was saved.
        val wallClockDeadlineInThePast = 1_700_000_000_000L
        val afterReboot = FakeTimeSource(
            elapsed = 30_000L,                      // 30s since boot
            wallClock = wallClockDeadlineInThePast + 60_000L // a minute past the deadline
        )

        val manager = timerManager(afterReboot, savedDeadline = wallClockDeadlineInThePast)

        assertFalse(manager.timerState.value.isRunning)
        coVerify { userPrefs.clearTimerDeadline() }
    }

    @Test
    fun `a still-valid deadline survives a reboot with the correct remaining time`() = runTest {
        val wallClockDeadline = 1_700_000_090_000L
        val afterReboot = FakeTimeSource(
            elapsed = 30_000L,                  // fresh boot
            wallClock = 1_700_000_000_000L      // 90s before the deadline
        )

        val manager = timerManager(afterReboot, savedDeadline = wallClockDeadline)

        assertTrue(manager.timerState.value.isRunning)
        assertEquals(90, manager.timerState.value.secondsRemaining)
        // The countdown deadline is rebased onto the *current* elapsed-realtime clock.
        assertEquals(30_000L + 90_000L, manager.deadline)
    }

    @Test
    fun `the countdown ignores a mid-rest system clock change`() = runTest {
        val time = FakeTimeSource(elapsed = 0L, wallClock = 1_700_000_000_000L)
        val manager = timerManager(time)
        manager.startTimer(120)

        // User (or NTP) jumps the wall clock an hour forward; only elapsed time advanced 30s.
        time.wallClock += 3_600_000L
        time.elapsed = 30_000L
        manager.tick()

        assertEquals(90, manager.timerState.value.secondsRemaining)
        assertTrue(manager.timerState.value.isRunning)
    }

    @Test
    fun `tick counts down and finishes exactly at zero`() = runTest {
        val time = FakeTimeSource()
        val manager = timerManager(time)
        manager.startTimer(10)

        time.elapsed = 4_000L
        manager.tick()
        assertEquals(6, manager.timerState.value.secondsRemaining)

        time.elapsed = 10_000L
        manager.tick()

        assertFalse(manager.timerState.value.isRunning)
        assertEquals(0, manager.timerState.value.secondsRemaining)
    }

    @Test
    fun `finishing the timer emits the finished signal exactly once`() = runTest {
        val time = FakeTimeSource()
        val manager = timerManager(time)
        // onTimerFinished has no replay, so the collector has to be subscribed before the tick
        // that fires it. Counting also pins "exactly once", which first() could never see.
        val received = mutableListOf<Unit>()
        val collector = CoroutineScope(testDispatcher).launch {
            manager.onTimerFinished.collect { received += it }
        }
        manager.startTimer(5)

        time.elapsed = 5_000L
        manager.tick()
        manager.tick() // a second tick after finishing must not re-fire

        assertEquals(1, received.size)
        collector.cancel()
    }

    @Test
    fun `every collector sees the finished signal, not just the first to subscribe`() = runTest {
        // The service ducks the music and the log screen buzzes; a Channel delivered to one of
        // them and picked which at random.
        val time = FakeTimeSource()
        val manager = timerManager(time)
        val scope = CoroutineScope(testDispatcher)
        val service = mutableListOf<Unit>()
        val screen = mutableListOf<Unit>()
        val jobs = listOf(
            scope.launch { manager.onTimerFinished.collect { service += it } },
            scope.launch { manager.onTimerFinished.collect { screen += it } }
        )
        manager.startTimer(5)

        time.elapsed = 5_000L
        manager.tick()

        assertEquals(1, service.size)
        assertEquals(1, screen.size)
        jobs.forEach { it.cancel() }
    }

    @Test
    fun `tick on a stopped timer does nothing`() = runTest {
        val manager = timerManager(FakeTimeSource())

        manager.tick()

        assertFalse(manager.timerState.value.isRunning)
    }

    @Test
    fun `adding time extends the deadline and re-persists it as wall clock`() = runTest {
        val time = FakeTimeSource(elapsed = 0L, wallClock = 1_700_000_000_000L)
        val manager = timerManager(time)
        manager.startTimer(60)
        time.elapsed = 10_000L // 50s left
        val saved = slot<Long>()
        coEvery { userPrefs.saveTimerDeadline(capture(saved)) } just Runs

        manager.addTime(30)

        assertEquals(80, manager.timerState.value.secondsRemaining)
        assertEquals(1_700_000_000_000L + 80_000L, saved.captured)
    }

    @Test
    fun `adding time to a finished timer restarts it rather than leaving it stopped`() = runTest {
        val time = FakeTimeSource()
        val manager = timerManager(time)
        manager.startTimer(5)
        time.elapsed = 5_000L
        manager.tick()
        assertFalse(manager.timerState.value.isRunning)

        manager.addTime(30)

        assertTrue(manager.timerState.value.isRunning)
        assertEquals(30, manager.timerState.value.secondsRemaining)
    }

    @Test
    fun `stopping clears both the state and the persisted deadline`() = runTest {
        val manager = timerManager(FakeTimeSource())
        manager.startTimer(60)

        manager.stopTimer()

        assertFalse(manager.timerState.value.isRunning)
        assertEquals(0, manager.timerState.value.secondsRemaining)
        coVerify { userPrefs.clearTimerDeadline() }
    }

    @Test
    fun `skip is equivalent to stop`() = runTest {
        val manager = timerManager(FakeTimeSource())
        manager.startTimer(60)

        manager.skipTimer()

        assertFalse(manager.timerState.value.isRunning)
    }

    @Test
    fun `the app counts as foregrounded only when the screen is mounted AND the activity is visible`() = runTest {
        val manager = timerManager(FakeTimeSource())

        manager.setScreenMounted(true)
        assertFalse(manager.appInForeground.value)

        manager.setActivityVisible(true)
        assertTrue(manager.appInForeground.value)

        manager.setActivityVisible(false)
        assertFalse(manager.appInForeground.value)
    }
}
