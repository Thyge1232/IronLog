package com.example.mymenuapp.services

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FinishedRestNotificationTest {

    @Test
    fun `the Rest over notification is not torn down before three seconds`() = runTest {
        var tornDown = false
        val notification = FinishedRestNotification(
            scope = this,
            lingerMs = 3_000L,
            isRunning = { false },
            tearDown = { tornDown = true },
        )

        notification.onFinished()
        testScheduler.advanceTimeBy(2_999L)
        testScheduler.runCurrent()
        assertFalse(tornDown)

        testScheduler.advanceTimeBy(1L)
        testScheduler.runCurrent()
        assertTrue(tornDown)
    }

    @Test
    fun `the service keeps the Rest over notification for at least three seconds`() {
        assertTrue(WorkoutTimerService.FINISH_LINGER_MS >= 3_000L)
    }

    @Test
    fun `restarting the timer inside the window cancels the teardown`() = runTest {
        var tornDown = false
        var running = false
        val notification = FinishedRestNotification(
            scope = this,
            lingerMs = 3_000L,
            isRunning = { running },
            tearDown = { tornDown = true },
        )

        notification.onFinished()
        testScheduler.advanceTimeBy(1_000L)
        running = true
        notification.onRestarted()
        testScheduler.advanceTimeBy(10_000L)
        testScheduler.runCurrent()

        assertFalse(tornDown)
    }

    @Test
    fun `a timer that is running again is not torn down even without an explicit restart`() = runTest {
        var tornDown = false
        var running = false
        val notification = FinishedRestNotification(
            scope = this,
            lingerMs = 3_000L,
            isRunning = { running },
            tearDown = { tornDown = true },
        )

        notification.onFinished()
        running = true
        testScheduler.advanceTimeBy(3_000L)
        testScheduler.runCurrent()

        assertFalse(tornDown)
    }

    @Test
    fun `teardown waits for awaitBeforeTeardown before detaching`() = runTest {
        var tornDown = false
        val beepDone = CompletableDeferred<Unit>()
        val notification = FinishedRestNotification(
            scope = this,
            lingerMs = 3_000L,
            isRunning = { false },
            awaitBeforeTeardown = { beepDone.await() },
            tearDown = { tornDown = true },
        )

        notification.onFinished()
        testScheduler.advanceTimeBy(3_000L)
        testScheduler.runCurrent()
        assertFalse("teardown must wait until beepJob finishes", tornDown)

        beepDone.complete(Unit)
        testScheduler.runCurrent()
        assertTrue(tornDown)
    }
}
