package com.example.mymenuapp.services

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Looper
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.repository.UserPreferences
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.TimerManager
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit
import kotlin.coroutines.ContinuationInterceptor

/** Hilt is not started here: the service is built bare and the fields the tests use are set by hand. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class WorkoutTimerServiceLifecycleTest {

    private class FixedClock(var nowMs: Long = 0L) : TimeSource {
        override fun elapsedRealtimeMs(): Long = nowMs
        override fun wallClockMs(): Long = nowMs
    }

    private lateinit var context: Context
    private lateinit var service: WorkoutTimerService
    private lateinit var timerManager: TimerManager
    private lateinit var audioManager: AudioManager
    private lateinit var vibrator: Vibrator
    private lateinit var clock: FixedClock

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = mockk<UserPreferencesRepository>(relaxed = true)
        every { prefs.getTimerDeadline() } returns flowOf(null)
        every { prefs.getTimerTotalSeconds() } returns flowOf(null)
        every { prefs.getTimerNextSetSnapshot() } returns flowOf(null)
        every { prefs.userPreferencesFlow } returns flowOf(
            UserPreferences(
                startDate = null,
                nextWorkoutIndex = 0,
                hasSeenAiDisclaimer = false,
                isTimerSoundEnabled = true,
                isTimerBeepEnabled = false
            )
        )
        coEvery { prefs.saveTimerDeadline(any()) } just Runs
        coEvery { prefs.clearTimerDeadline() } just Runs
        clock = FixedClock()
        timerManager = TimerManager(prefs, clock, UnconfinedTestDispatcher())
        audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

        service = Robolectric.buildService(WorkoutTimerService::class.java).get()
        service.timerManager = timerManager
        service.userPrefsRepository = prefs
        service.timeSource = clock
        setPrivate("audioManager", audioManager)
        vibrator = mockk(relaxed = true)
        every { vibrator.hasVibrator() } returns true
        setPrivate("vibratorOverride", vibrator)
    }

    private fun setPrivate(name: String, value: Any?) {
        WorkoutTimerService::class.java.getDeclaredField(name).apply { isAccessible = true }.set(service, value)
    }

    private fun markInjectedAndCreate() {
        WorkoutTimerService::class.java.superclass
            .getDeclaredField("injected")
            .apply { isAccessible = true }
            .setBoolean(service, true)
        service.onCreate()
    }

    private fun finishRest() {
        WorkoutTimerService::class.java.getDeclaredMethod("onRestFinished")
            .apply { isAccessible = true }.invoke(service)
    }

    private fun requestFocus() {
        WorkoutTimerService::class.java.getDeclaredMethod("requestAudioFocus")
            .apply { isAccessible = true }.invoke(service)
    }

    // K3:SEC-01
    @Test
    fun `the service runs its coroutines on the main thread`() {
        val scope = WorkoutTimerService::class.java.getDeclaredField("serviceScope")
            .apply { isAccessible = true }.get(service) as CoroutineScope

        assertEquals(
            Dispatchers.Main.immediate,
            scope.coroutineContext[ContinuationInterceptor]
        )
    }

    // R8:LOGIC-017
    @Test
    fun `rest end asks for transient focus that may duck other audio`() {
        requestFocus()

        assertEquals(
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK,
            shadowOf(audioManager).lastAudioFocusRequest.audioFocusRequest.focusGain
        )
    }

    // R8:LOGIC-017: med bip slap fokus efter ~1s, så musikken nåede ikke at blive dæmpet hørbart.
    @Test
    fun `rest end ducks for the full window also when the beep is on`() {
        setPrivate("isBeepEnabled", true)
        finishRest()
        shadowOf(Looper.getMainLooper()).idle()

        assertNotNull(shadowOf(audioManager).lastAudioFocusRequest)

        shadowOf(Looper.getMainLooper()).idleFor(1200, TimeUnit.MILLISECONDS)
        assertNull(
            "focus must outlast the beep",
            shadowOf(audioManager).lastAbandonedAudioFocusRequest
        )

        shadowOf(Looper.getMainLooper()).idleFor(1500, TimeUnit.MILLISECONDS)
        assertNotNull(
            "focus must be released once the duck window is over",
            shadowOf(audioManager).lastAbandonedAudioFocusRequest
        )
    }

    @Test
    fun `rest end does not take focus when ducking is off`() {
        setPrivate("isSoundEnabled", false)
        finishRest()
        shadowOf(Looper.getMainLooper()).idle()

        assertNull(shadowOf(audioManager).lastAudioFocusRequest)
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
        val listener = shadowOf(audioManager).lastAudioFocusRequest.listener

        listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS)

        assertTrue(timerManager.timerState.value.isRunning)
        assertEquals(90, timerManager.timerState.value.secondsRemaining)
    }

    @Test
    fun `onStartCommand with ACTION_START when timer is not running stops foreground and self immediately`() {
        val intent = Intent(service, WorkoutTimerService::class.java).apply {
            action = WorkoutTimerService.ACTION_START
            putExtra("SECONDS", 60)
        }
        val result = service.onStartCommand(intent, 0, 1)

        assertEquals(Service.START_NOT_STICKY, result)
        assertTrue(shadowOf(service).isStoppedBySelf)
    }

    @Test
    fun `onDestroy while a rest is running does not stop TimerManager`() {
        timerManager.startTimer(120)
        assertTrue(timerManager.timerState.value.isRunning)

        service.onDestroy()

        assertTrue(timerManager.timerState.value.isRunning)
        assertEquals(120, timerManager.timerState.value.secondsRemaining)
    }

    @Test
    fun `collector path without beep ducks audio for full window and releases focus without tone`() {
        markInjectedAndCreate()
        timerManager.startTimer(1)
        clock.nowMs = 1_000L
        timerManager.tick()
        shadowOf(Looper.getMainLooper()).idle()

        assertNotNull(shadowOf(audioManager).lastAudioFocusRequest)

        shadowOf(Looper.getMainLooper()).idleFor(1500, TimeUnit.MILLISECONDS)
        assertNull(shadowOf(audioManager).lastAbandonedAudioFocusRequest)

        shadowOf(Looper.getMainLooper()).idleFor(1200, TimeUnit.MILLISECONDS)
        assertNotNull(shadowOf(audioManager).lastAbandonedAudioFocusRequest)
    }

    @Test
    fun `rest expiry detaches foreground and onDestroy preserves ID 143`() {
        markInjectedAndCreate()
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        val shadowManager = shadowOf(notificationManager)

        timerManager.startTimer(1)
        clock.nowMs = 1_000L
        timerManager.tick()
        shadowOf(Looper.getMainLooper()).idle()

        assertNotNull("ID 143 must be posted on expiry", shadowManager.getNotification(143))

        shadowOf(Looper.getMainLooper()).idleFor(WorkoutTimerService.FINISH_LINGER_MS, TimeUnit.MILLISECONDS)
        assertTrue(shadowOf(service).isForegroundStopped)
        assertTrue(shadowOf(service).isStoppedBySelf)
        assertNotNull("ID 143 must remain after STOP_FOREGROUND_DETACH", shadowManager.getNotification(143))

        service.onDestroy()
        assertNotNull("onDestroy must never remove detached ID 143", shadowManager.getNotification(143))
    }

    @Test
    fun `expiry waits for active beepJob before detaching and stopping`() {
        markInjectedAndCreate()
        val scope = WorkoutTimerService::class.java.getDeclaredField("serviceScope")
            .apply { isAccessible = true }.get(service) as CoroutineScope
        val beepGate = CompletableDeferred<Unit>()
        val pendingBeep: Job = scope.launch { beepGate.await() }
        setPrivate("beepJob", pendingBeep)

        timerManager.startTimer(1)
        clock.nowMs = 1_000L
        timerManager.tick()
        shadowOf(Looper.getMainLooper()).idle()

        shadowOf(Looper.getMainLooper()).idleFor(WorkoutTimerService.FINISH_LINGER_MS, TimeUnit.MILLISECONDS)
        assertFalse("service must wait for beepJob.join() before stopSelf", shadowOf(service).isStoppedBySelf)

        beepGate.complete(Unit)
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(shadowOf(service).isForegroundStopped)
        assertTrue(shadowOf(service).isStoppedBySelf)
    }

    @Test
    fun `120s countdown posts notification once at start, zero times during ticks, and once at expiry`() {
        markInjectedAndCreate()
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        val shadowManager = shadowOf(notificationManager)

        timerManager.startTimer(120)
        shadowOf(Looper.getMainLooper()).idle()
        assertNotNull("ID 142 must be posted at start", shadowManager.getNotification(142))

        // Clear ID 142 to prove the 119 intermediate 1s ticks emit zero notify() calls.
        notificationManager.cancel(142)
        assertNull(shadowManager.getNotification(142))

        for (sec in 1..119) {
            clock.nowMs = sec * 1_000L
            timerManager.tick()
            shadowOf(Looper.getMainLooper()).idle()
            assertNull("tick $sec must not spam notify()", shadowManager.getNotification(142))
        }

        clock.nowMs = 120_000L
        timerManager.tick()
        shadowOf(Looper.getMainLooper()).idle()
        assertNotNull("ID 143 must be posted on expiry", shadowManager.getNotification(143))
    }

    @Test
    fun `ACTION_ADD_30S after expiry cancels ID 143 and restarts WorkoutTimerService with ACTION_START`() {
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.notify(
            WorkoutTimerService.DONE_NOTIFICATION_ID,
            buildNotification(context, 0, 120, null)
        )
        assertNotNull(shadowOf(notificationManager).getNotification(WorkoutTimerService.DONE_NOTIFICATION_ID))

        val startedIntents = mutableListOf<Intent>()
        val receiver = WorkoutTimerActionReceiver().apply {
            timerManager = this@WorkoutTimerServiceLifecycleTest.timerManager
            serviceStarter = TimerForegroundServiceStarter { _, intent -> startedIntents += intent }
        }

        receiver.handleAction(
            context,
            Intent(context, WorkoutTimerActionReceiver::class.java).apply {
                action = WorkoutTimerActionReceiver.ACTION_ADD_30S
            }
        )

        assertTrue(timerManager.timerState.value.isRunning)
        assertEquals(30, timerManager.timerState.value.secondsRemaining)
        assertNull(
            "ID 143 must be cancelled on +30s restart",
            shadowOf(notificationManager).getNotification(WorkoutTimerService.DONE_NOTIFICATION_ID)
        )
        assertEquals(1, startedIntents.size)
        assertEquals(WorkoutTimerService.ACTION_START, startedIntents.single().action)
    }

    @Test
    fun `ACTION_ADD_30S while timer is running extends timer without restarting FGS`() {
        timerManager.startTimer(60)
        val startedIntents = mutableListOf<Intent>()
        val receiver = WorkoutTimerActionReceiver().apply {
            timerManager = this@WorkoutTimerServiceLifecycleTest.timerManager
            serviceStarter = TimerForegroundServiceStarter { _, intent -> startedIntents += intent }
        }

        receiver.handleAction(
            context,
            Intent(context, WorkoutTimerActionReceiver::class.java).apply {
                action = WorkoutTimerActionReceiver.ACTION_ADD_30S
            }
        )

        assertTrue(timerManager.timerState.value.isRunning)
        assertEquals(90, timerManager.timerState.value.secondsRemaining)
        assertTrue(startedIntents.isEmpty())
    }

    @Test
    fun `ACTION_SKIP and dismissFinishedNotification cancel ID 143`() {
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.notify(
            WorkoutTimerService.DONE_NOTIFICATION_ID,
            buildNotification(context, 0, 120, null)
        )
        val receiver = WorkoutTimerActionReceiver().apply {
            timerManager = this@WorkoutTimerServiceLifecycleTest.timerManager
        }

        receiver.handleAction(
            context,
            Intent(context, WorkoutTimerActionReceiver::class.java).apply {
                action = WorkoutTimerActionReceiver.ACTION_SKIP
            }
        )
        assertNull(shadowOf(notificationManager).getNotification(WorkoutTimerService.DONE_NOTIFICATION_ID))

        notificationManager.notify(
            WorkoutTimerService.DONE_NOTIFICATION_ID,
            buildNotification(context, 0, 120, null)
        )
        WorkoutTimerService.dismissFinishedNotification(context)
        assertNull(shadowOf(notificationManager).getNotification(WorkoutTimerService.DONE_NOTIFICATION_ID))
    }

    @Test
    fun `rest end vibrates when vibrate preference is enabled`() {
        setPrivate("isVibrateEnabled", true)

        finishRest()
        shadowOf(Looper.getMainLooper()).idle()

        verify(exactly = 1) {
            vibrator.vibrate(any<VibrationEffect>(), any<VibrationAttributes>())
        }
    }

    @Test
    fun `rest end does not vibrate when vibrate preference is disabled`() {
        setPrivate("isVibrateEnabled", false)

        finishRest()
        shadowOf(Looper.getMainLooper()).idle()

        verify(exactly = 0) {
            vibrator.vibrate(any<VibrationEffect>(), any<VibrationAttributes>())
        }
    }

    @Test
    fun `rest end skips vibration when device reports no vibrator`() {
        setPrivate("isVibrateEnabled", true)
        every { vibrator.hasVibrator() } returns false

        finishRest()
        shadowOf(Looper.getMainLooper()).idle()

        verify(exactly = 0) {
            vibrator.vibrate(any<VibrationEffect>(), any<VibrationAttributes>())
        }
    }
}
