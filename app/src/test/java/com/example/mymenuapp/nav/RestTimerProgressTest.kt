package com.example.mymenuapp.nav

import androidx.compose.runtime.State
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class RestTimerProgressTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun pulsesOnlyInLastThreeSeconds() {
        assertEquals(listOf(false, true, true, true, false), listOf(0, 1, 2, 3, 4).map(::shouldPulse))
        assertEquals(false, shouldPulse(60))
    }

    @Test
    fun smoothElapsedFollowsRemainingMillis() {
        assertEquals(0f, smoothElapsed(60, 60_000L), 0.0001f)
        assertEquals(0.5f, smoothElapsed(60, 30_000L), 0.0001f)
        assertEquals(1f, smoothElapsed(60, -500L), 0.0001f)
        assertEquals(0f, smoothElapsed(0, 1_000L), 0.0001f)
    }

    @Test
    fun addedTimeMovesProgressBackwards() {
        assertEquals(true, smoothElapsed(90, 60_000L) < smoothElapsed(60, 30_000L))
    }

    @Test
    fun progressThrottleRequiresOnePermilleDelta() {
        assertEquals(100L, RestTimerPollIntervalMs)
        assertFalse(shouldUpdateProgress(0.5000f, 0.5005f))
        assertTrue(shouldUpdateProgress(0.5000f, 0.5015f))
        assertTrue(shouldUpdateProgress(0.5000f, 0.4985f))
    }

    @Test
    fun rememberFrameProgressPollsRemainingMsAt100msIntervals() {
        var currentRemainingMs = 100_000L
        var calls = 0
        lateinit var progress: State<Float>
        compose.mainClock.autoAdvance = false
        compose.setContent {
            progress = rememberFrameProgress(
                tickProgress = 0f,
                totalSeconds = 100,
                remainingMs = {
                    calls++
                    currentRemainingMs
                },
                motion = true
            )
        }
        compose.mainClock.advanceTimeByFrame()
        assertEquals(1, calls)
        assertEquals(0f, progress.value, 0.0001f)

        // Sub-0.001 delta (50ms / 100_000ms = 0.0005) does not bump progress; 100ms triggers one poll.
        currentRemainingMs = 99_950L
        compose.mainClock.advanceTimeBy(100L)
        assertEquals(2, calls)
        assertEquals(0f, progress.value, 0.0001f)

        currentRemainingMs = 99_000L
        compose.mainClock.advanceTimeBy(100L)
        assertEquals(3, calls)
        assertEquals(0.01f, progress.value, 0.0001f)
    }
}
