package com.example.mymenuapp.services

import android.content.Context
import android.media.AudioManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Hilt is not started here: the service is built bare and its two injected fields are set by hand. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class WorkoutTimerServiceLifecycleTest {

    private class FixedClock : TimeSource {
        override fun elapsedRealtimeMs(): Long = 0L
        override fun wallClockMs(): Long = 0L
    }

    private lateinit var service: WorkoutTimerService
    private lateinit var timerManager: TimerManager
    private lateinit var audioManager: AudioManager

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = mockk<UserPreferencesRepository>()
        every { prefs.getTimerDeadline() } returns flowOf(null)
        coEvery { prefs.saveTimerDeadline(any()) } just Runs
        coEvery { prefs.clearTimerDeadline() } just Runs
        timerManager = TimerManager(prefs, FixedClock(), UnconfinedTestDispatcher())
        audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

        service = Robolectric.buildService(WorkoutTimerService::class.java).get()
        service.timerManager = timerManager
        setPrivate("audioManager", audioManager)
    }

    private fun setPrivate(name: String, value: Any?) {
        WorkoutTimerService::class.java.getDeclaredField(name).apply { isAccessible = true }.set(service, value)
    }

    private fun requestFocus() {
        WorkoutTimerService::class.java.getDeclaredMethod("requestAudioFocus")
            .apply { isAccessible = true }.invoke(service)
    }

    @Test
    fun `swiping the app from recents keeps the rest running and releases audio focus`() {
        timerManager.startTimer(120)
        requestFocus()
        assertNotNull(shadowOf(audioManager).lastAudioFocusRequest)

        service.onTaskRemoved(null)

        assertTrue(timerManager.timerState.value.isRunning)
        assertEquals(120, timerManager.timerState.value.secondsRemaining)
        assertTrue(shadowOf(audioManager).lastAbandonedAudioFocusRequest != null)
    }

    @Test
    fun `losing audio focus stops the sound but not the rest`() {
        timerManager.startTimer(90)
        requestFocus()
        val listener = shadowOf(audioManager).lastAudioFocusRequest.audioFocusRequest.onAudioFocusChangeListener

        listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS)

        assertTrue(timerManager.timerState.value.isRunning)
        assertEquals(90, timerManager.timerState.value.secondsRemaining)
    }
}
