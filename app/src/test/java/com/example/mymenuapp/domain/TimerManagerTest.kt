package com.example.mymenuapp.domain

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.example.mymenuapp.data.repository.TimerNextSetSnapshot
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class TimerManagerTest {

    /** Both clocks are independently settable, which is the whole point — see [TimeSource]. */
    private class FakeTimeSource(
        var elapsed: Long = 0L,
        var wallClock: Long = 0L
    ) : TimeSource {
        override fun elapsedRealtimeMs(): Long = elapsed
        override fun wallClockMs(): Long = wallClock
    }

    /** One-shot gate: the next clock read blocks until [release], emulating a tick stalled post-expiry. */
    private class BlockingTimeSource(
        @Volatile var elapsed: Long = 0L,
        @Volatile var wallClock: Long = 0L
    ) : TimeSource {
        private val armed = AtomicBoolean(false)
        private val entered = CountDownLatch(1)
        private val gate = CountDownLatch(1)

        fun arm() = armed.set(true)
        fun awaitBlocked(): Boolean = entered.await(5, TimeUnit.SECONDS)
        fun release() = gate.countDown()

        override fun elapsedRealtimeMs(): Long {
            if (armed.compareAndSet(true, false)) {
                entered.countDown()
                gate.await(5, TimeUnit.SECONDS)
            }
            return elapsed
        }

        override fun wallClockMs(): Long = wallClock
    }

    private class FakeDataStore : DataStore<Preferences> {
        private val state = MutableStateFlow(emptyPreferences())
        override val data: Flow<Preferences> = state

        override suspend fun updateData(
            transform: suspend (t: Preferences) -> Preferences
        ): Preferences {
            val updated = transform(state.value)
            state.value = updated
            return updated
        }
    }

    private val userPrefs = mockk<UserPreferencesRepository>()
    private val testDispatcher = UnconfinedTestDispatcher()

    private fun timerManager(
        timeSource: TimeSource,
        savedDeadline: Long? = null,
        savedTotalSeconds: Int? = null,
        dispatcher: CoroutineDispatcher = testDispatcher
    ): TimerManager {
        every { userPrefs.getTimerDeadline() } returns flowOf(savedDeadline)
        every { userPrefs.getTimerTotalSeconds() } returns flowOf(savedTotalSeconds)
        every { userPrefs.getTimerNextSetSnapshot() } returns flowOf(null)
        coEvery { userPrefs.saveTimerSession(any(), any()) } just Runs
        coEvery { userPrefs.clearTimerSession() } just Runs
        coEvery { userPrefs.saveTimerNextSetSnapshot(any()) } just Runs
        coEvery { userPrefs.clearTimerNextSetSnapshot() } just Runs
        return TimerManager(userPrefs, timeSource, dispatcher)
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
        val savedDeadline = slot<Long>()
        val savedTotal = slot<Int>()
        coEvery { userPrefs.saveTimerSession(capture(savedDeadline), capture(savedTotal)) } just Runs

        manager.startTimer(120)

        assertEquals(1_700_000_120_000L, savedDeadline.captured) // wall clock + 120s
        assertEquals(120, savedTotal.captured)
        assertEquals(120, manager.timerState.value.secondsRemaining)
        assertTrue(manager.timerState.value.isRunning)
    }

    @Test
    fun `a deadline saved before a reboot does not resurrect as a huge countdown`() = runTest {
        // Regression: elapsed-realtime resets on reboot, so a deadline stored that way would
        // read as hours away after a restart. Wall-clock storage expires correctly.
        val wallClockDeadlineInThePast = 1_700_000_000_000L
        val afterReboot = FakeTimeSource(
            elapsed = 30_000L,                      // 30s since boot
            wallClock = wallClockDeadlineInThePast + 60_000L // a minute past the deadline
        )

        val manager = timerManager(afterReboot, savedDeadline = wallClockDeadlineInThePast)

        assertFalse(manager.timerState.value.isRunning)
        coVerify { userPrefs.clearTimerSession() }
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
    fun `a restored deadline counts down without the service`() = runTest {
        val time = FakeTimeSource(elapsed = 0L, wallClock = 1_700_000_000_000L)
        val manager = timerManager(
            timeSource = time,
            savedDeadline = 1_700_000_060_000L,
            dispatcher = UnconfinedTestDispatcher(testScheduler)
        )
        assertEquals(60, manager.timerState.value.secondsRemaining)

        time.elapsed = 1_000L
        testScheduler.advanceTimeBy(1_000)
        testScheduler.runCurrent()
        assertEquals(59, manager.timerState.value.secondsRemaining)

        time.elapsed = 2_000L
        testScheduler.advanceTimeBy(1_000)
        testScheduler.runCurrent()
        assertTrue(manager.timerState.value.isRunning)
        assertEquals(58, manager.timerState.value.secondsRemaining)
        manager.stopTimer()
    }

    @Test
    fun `skipping clears the countdown and the tick loop`() = runTest {
        val time = FakeTimeSource()
        val manager = timerManager(time, dispatcher = UnconfinedTestDispatcher(testScheduler))
        manager.startTimer(60)

        time.elapsed = 1_000L
        testScheduler.advanceTimeBy(1_000)
        testScheduler.runCurrent()
        assertEquals(59, manager.timerState.value.secondsRemaining)

        manager.skipTimer()
        time.elapsed = 10_000L
        testScheduler.advanceTimeBy(5_000)
        testScheduler.runCurrent()

        assertFalse(manager.timerState.value.isRunning)
        assertEquals(0, manager.timerState.value.secondsRemaining)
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
        val savedDeadline = slot<Long>()
        val savedTotal = slot<Int>()
        coEvery { userPrefs.saveTimerSession(capture(savedDeadline), capture(savedTotal)) } just Runs

        manager.addTime(30)

        assertEquals(80, manager.timerState.value.secondsRemaining)
        assertEquals(1_700_000_000_000L + 80_000L, savedDeadline.captured)
        assertEquals(90, savedTotal.captured)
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
        assertEquals(35_000L, manager.deadline)
    }

    @Test
    fun `a tick that saw expiry cannot stop a timer extended while it was deciding`() = runTest {
        val time = BlockingTimeSource(elapsed = 0L, wallClock = 1_700_000_000_000L)
        val manager = timerManager(time)
        manager.startTimer(5)
        time.elapsed = 5_000L

        time.arm()
        val staleTick = launch(Dispatchers.Default) { manager.tick() }
        assertTrue(time.awaitBlocked())

        manager.addTime(30)
        time.release()
        staleTick.join()

        assertTrue(manager.timerState.value.isRunning)
        assertEquals(30, manager.timerState.value.secondsRemaining)
        assertEquals(35_000L, manager.deadline)
    }

    @Test
    fun `a tick that saw expiry cannot stop a timer started while it was deciding`() = runTest {
        val time = BlockingTimeSource()
        val manager = timerManager(time)
        manager.startTimer(5)
        time.elapsed = 5_000L

        time.arm()
        val staleTick = launch(Dispatchers.Default) { manager.tick() }
        assertTrue(time.awaitBlocked())

        manager.startTimer(90)
        time.release()
        staleTick.join()

        assertTrue(manager.timerState.value.isRunning)
        assertEquals(90, manager.timerState.value.secondsRemaining)
        // The new deadline is rebased on the current clock (5s elapsed), not on zero.
        assertEquals(5_000L + 90_000L, manager.deadline)
    }

    @Test
    fun `adding time after the rest ended still gives a full thirty seconds`() = runTest {
        val time = FakeTimeSource()
        val manager = timerManager(time)
        manager.startTimer(5)
        time.elapsed = 5_000L
        manager.tick()

        time.elapsed = 7_000L // two seconds into the "Rest over" window
        manager.addTime(30)

        assertTrue(manager.timerState.value.isRunning)
        assertEquals(30, manager.timerState.value.secondsRemaining)
        assertEquals(37_000L, manager.deadline)
    }

    @Test
    fun `an expired rest reports expiry while a skipped rest does not`() = runTest {
        val time = FakeTimeSource()
        val manager = timerManager(time)
        manager.startTimer(5)
        time.elapsed = 5_000L
        manager.tick()
        assertTrue(manager.hasExpired())

        manager.startTimer(60)
        manager.stopTimer()

        assertFalse(manager.hasExpired())
    }

    @Test
    fun `stopping clears both the state and the persisted deadline`() = runTest {
        val manager = timerManager(FakeTimeSource())
        manager.startTimer(60)

        manager.stopTimer()

        assertFalse(manager.timerState.value.isRunning)
        assertEquals(0, manager.timerState.value.secondsRemaining)
        coVerify { userPrefs.clearTimerSession() }
    }

    @Test
    fun `skip is equivalent to stop`() = runTest {
        val manager = timerManager(FakeTimeSource())
        manager.startTimer(60)

        manager.skipTimer()

        assertFalse(manager.timerState.value.isRunning)
    }

    @Test
    fun `totalSeconds tracks full duration and addTime extensions`() = runTest {
        val time = FakeTimeSource()
        val manager = timerManager(time)
        manager.startTimer(90)

        assertEquals(90, manager.timerState.value.totalSeconds)
        assertEquals(90, manager.timerState.value.secondsRemaining)

        manager.addTime(30)
        assertEquals(120, manager.timerState.value.totalSeconds)
        assertEquals(120, manager.timerState.value.secondsRemaining)

        manager.stopTimer()
        assertEquals(0, manager.timerState.value.totalSeconds)
        assertEquals(0, manager.timerState.value.secondsRemaining)
    }

    @Test
    fun `ceiling division keeps secondsRemaining at 1 until the final millisecond expires`() = runTest {
        val time = FakeTimeSource(elapsed = 0L)
        val manager = timerManager(time)
        manager.startTimer(10)

        time.elapsed = 9_001L
        manager.tick()
        assertEquals(1, manager.timerState.value.secondsRemaining)
        assertTrue(manager.timerState.value.isRunning)

        time.elapsed = 9_999L
        manager.tick()
        assertEquals(1, manager.timerState.value.secondsRemaining)
        assertTrue(manager.timerState.value.isRunning)

        time.elapsed = 10_000L
        manager.tick()
        assertEquals(0, manager.timerState.value.secondsRemaining)
        assertFalse(manager.timerState.value.isRunning)
    }

    @Test
    fun `stopping clears deadlineElapsedMs so hasExpired stays false after elapsed passes old deadline`() = runTest {
        val time = FakeTimeSource(elapsed = 0L)
        val manager = timerManager(time)
        manager.startTimer(60)
        manager.stopTimer()

        time.elapsed = 120_000L

        assertEquals(0L, manager.deadline)
        assertFalse(manager.hasExpired())
    }

    @Test
    fun `non-positive seconds stop in startTimer and no-op in addTime`() = runTest {
        val time = FakeTimeSource(elapsed = 0L)
        val manager = timerManager(time)
        manager.startTimer(60)

        manager.addTime(0)
        manager.addTime(-30)
        assertEquals(60, manager.timerState.value.secondsRemaining)
        assertEquals(60, manager.timerState.value.totalSeconds)

        manager.startTimer(0)
        assertFalse(manager.timerState.value.isRunning)
        assertEquals(0, manager.timerState.value.secondsRemaining)
    }

    @Test
    fun `startTimer before delayed init read wins over stale saved deadline`() = runTest {
        val time = FakeTimeSource(elapsed = 0L, wallClock = 1_700_000_000_000L)
        val savedFlow = kotlinx.coroutines.flow.MutableSharedFlow<Long?>()
        every { userPrefs.getTimerDeadline() } returns savedFlow
        every { userPrefs.getTimerTotalSeconds() } returns flowOf(null)
        coEvery { userPrefs.saveTimerSession(any(), any()) } just Runs
        coEvery { userPrefs.clearTimerSession() } just Runs

        val manager = TimerManager(userPrefs, time, UnconfinedTestDispatcher(testScheduler))
        manager.startTimer(90)
        savedFlow.emit(1_700_000_030_000L)

        assertTrue(manager.timerState.value.isRunning)
        assertEquals(90, manager.timerState.value.secondsRemaining)
        assertEquals(90_000L, manager.deadline)
        manager.stopTimer()
    }

    @Test
    fun `totalSeconds and TimerNextSetSnapshot survive re-instantiation across simulated process death`() = runTest {
        val realPrefs = UserPreferencesRepository(FakeDataStore())
        val clock1 = FakeTimeSource(elapsed = 10_000L, wallClock = 1_700_000_000_000L)
        val manager1 = TimerManager(realPrefs, clock1, UnconfinedTestDispatcher())
        val nextSet = TimerNextSetSnapshot(
            exerciseName = "Squat",
            setNumber = 2,
            isBackoff = true,
            weightKg = 130.0,
            reps = 6,
            rpe = 8.0f
        )

        manager1.startTimer(180)
        manager1.saveNextSetSnapshot(nextSet)

        // Simulate 120s passing and fresh process start on a new TimerManager instance.
        val clock2 = FakeTimeSource(elapsed = 500L, wallClock = 1_700_000_120_000L)
        val manager2 = TimerManager(realPrefs, clock2, UnconfinedTestDispatcher())

        assertTrue(manager2.timerState.value.isRunning)
        assertEquals(60, manager2.timerState.value.secondsRemaining)
        assertEquals(180, manager2.timerState.value.totalSeconds)
        assertEquals(nextSet, manager2.readNextSetSnapshot())

        manager2.stopTimer()
        val manager3 = TimerManager(realPrefs, clock2, UnconfinedTestDispatcher())
        assertFalse(manager3.timerState.value.isRunning)
        assertEquals(0, manager3.timerState.value.totalSeconds)
        assertNull(manager3.readNextSetSnapshot())
    }

    @Test
    fun `addTime updates persisted totalSeconds across simulated process death`() = runTest {
        val realPrefs = UserPreferencesRepository(FakeDataStore())
        val clock1 = FakeTimeSource(elapsed = 0L, wallClock = 1_700_000_000_000L)
        val manager1 = TimerManager(realPrefs, clock1, UnconfinedTestDispatcher())

        manager1.startTimer(120)
        clock1.elapsed = 30_000L
        clock1.wallClock = 1_700_000_030_000L
        manager1.addTime(30) // remaining = 120s, total = 150s

        val clock2 = FakeTimeSource(elapsed = 1_000L, wallClock = 1_700_000_060_000L)
        val manager2 = TimerManager(realPrefs, clock2, UnconfinedTestDispatcher())

        assertTrue(manager2.timerState.value.isRunning)
        assertEquals(90, manager2.timerState.value.secondsRemaining)
        assertEquals(150, manager2.timerState.value.totalSeconds)
        manager2.stopTimer()
    }

    @Test
    fun `restoring without positive persisted totalSeconds falls back to remainingSeconds`() = runTest {
        val afterReboot = FakeTimeSource(elapsed = 10_000L, wallClock = 1_700_000_000_000L)
        val manager = timerManager(
            timeSource = afterReboot,
            savedDeadline = 1_700_000_075_000L,
            savedTotalSeconds = 0
        )

        assertTrue(manager.timerState.value.isRunning)
        assertEquals(75, manager.timerState.value.secondsRemaining)
        assertEquals(75, manager.timerState.value.totalSeconds)
        manager.stopTimer()
    }
}
