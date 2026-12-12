package com.example.mymenuapp.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class WorkoutTimerServiceNotificationTest {

    private val context: Context = ApplicationProvider.getApplicationContext<Context>()

    private fun nextSet() = NextSetInfo(
        exerciseName = "Bench Press",
        setNumber = 2,
        isBackoff = true,
        weightKg = 85.0,
        reps = 8,
        rpe = 7f,
    )

    @Test
    fun `active rest notification sets contentIntent, Up next line, countdown chronometer, and no progress bar`() {
        val deadline = 1_700_000_090_000L
        val notification = buildNotification(
            context = context,
            seconds = 90,
            totalSeconds = 120,
            nextSet = nextSet(),
            restEndsAtWallClockMs = deadline,
        )

        assertEquals(WorkoutTimerService.CHANNEL_ID, notification.channelId)
        assertEquals(
            "Resting · Bench Press",
            notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString()
        )
        assertEquals(
            "Up next: Set 2 · 85 kg × 8 @ 7",
            notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
        )
        assertNotNull("contentIntent must be set during active rest", notification.contentIntent)
        assertEquals(0, notification.extras.getInt(NotificationCompat.EXTRA_PROGRESS_MAX, 0))
        assertEquals(0, notification.extras.getInt(NotificationCompat.EXTRA_PROGRESS, 0))
        assertTrue(notification.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
        assertTrue(notification.extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN))
        assertEquals(deadline, notification.`when`)
        assertEquals(Notification.VISIBILITY_PUBLIC, notification.visibility)
        assertEquals(Notification.CATEGORY_STOPWATCH, notification.category)
        assertEquals(listOf("+30s", "Skip rest"), notification.actions.map { it.title.toString() })

        val addIntent = shadowOf(notification.actions[0].actionIntent)
        val skipIntent = shadowOf(notification.actions[1].actionIntent)
        assertTrue("notification +30s must use broadcast PendingIntent", addIntent.isBroadcastIntent)
        assertTrue("notification Skip rest must use broadcast PendingIntent", skipIntent.isBroadcastIntent)
        assertEquals(WorkoutTimerActionReceiver.ACTION_ADD_30S, addIntent.savedIntent.action)
        assertEquals(WorkoutTimerActionReceiver.ACTION_SKIP, skipIntent.savedIntent.action)
    }

    @Test
    fun `active rest without next set shows Resting and Rest with contentIntent`() {
        val notification = buildNotification(context, 30, 120, null)

        assertEquals(
            "Resting",
            notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString()
        )
        assertEquals(
            "Rest",
            notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
        )
        assertNotNull(notification.contentIntent)
        assertEquals(0, notification.extras.getInt(NotificationCompat.EXTRA_PROGRESS_MAX, 0))
    }

    @Test
    fun `rest over shows Go next set on v2 channel with overtime chronometer, timeout, autoCancel, and openSet intent`() {
        val expiredAt = 1_700_000_000_000L
        val notification = buildNotification(
            context = context,
            seconds = 0,
            totalSeconds = 120,
            nextSet = nextSet(),
            restEndsAtWallClockMs = expiredAt,
        )

        assertEquals(WorkoutTimerService.DONE_CHANNEL_ID_V2, notification.channelId)
        assertEquals(
            "Rest over — Bench Press",
            notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString()
        )
        assertEquals(
            "Go: Set 2 · 85 kg × 8 @ 7",
            notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
        )
        assertNotNull("contentIntent must be set on Rest over", notification.contentIntent)
        assertTrue(notification.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
        assertFalse(notification.extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN))
        assertEquals(expiredAt, notification.`when`)
        assertEquals(WorkoutTimerService.DONE_TIMEOUT_MS, notification.timeoutAfter)
        assertTrue((notification.flags and Notification.FLAG_AUTO_CANCEL) != 0)
        assertEquals(Notification.VISIBILITY_PUBLIC, notification.visibility)
        assertEquals(listOf("Open set", "+30s"), notification.actions.map { it.title.toString() })

        val openSetShadow = shadowOf(notification.contentIntent)
        val openSetIntent = openSetShadow.savedIntent
        assertTrue(
            "openSet must include SINGLE_TOP",
            (openSetIntent.flags and Intent.FLAG_ACTIVITY_SINGLE_TOP) != 0
        )
        assertTrue(
            "openSet must include CLEAR_TOP",
            (openSetIntent.flags and Intent.FLAG_ACTIVITY_CLEAR_TOP) != 0
        )
        assertTrue(openSetIntent.getBooleanExtra(MainActivity.EXTRA_FOCUS_ACTIVE_WORKOUT, false))
    }

    @Test
    fun `rest over without a next set only says Rest over`() {
        val notification = buildNotification(context, 0, 120, null)

        assertEquals(
            "Rest over",
            notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString()
        )
        assertNull(notification.extras.getCharSequence(Notification.EXTRA_TEXT))
        assertEquals(listOf("Open set", "+30s"), notification.actions.map { it.title.toString() })
    }

    @Test
    fun `next set formatting always uses Locale US decimal dot under da-DK locale`() {
        val original = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("da-DK"))
        try {
            val notification = buildNotification(
                context = context,
                seconds = 60,
                totalSeconds = 120,
                nextSet = NextSetInfo(
                    exerciseName = "Romanian Deadlift",
                    setNumber = 3,
                    isBackoff = false,
                    weightKg = 102.5,
                    reps = 6,
                    rpe = 8.5f,
                ),
            )
            val text = notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
            assertEquals("Up next: Set 3 · 102.5 kg × 6 @ 8.5", text)
            assertFalse(text.contains(','))
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun `v2 done channel has null sound and vibration disabled, and legacy done channel is deleted`() {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                WorkoutTimerService.LEGACY_DONE_CHANNEL_ID,
                "Legacy Rest over",
                NotificationManager.IMPORTANCE_HIGH
            )
        )

        createNotificationChannels(context)

        assertNull(
            "legacy done channel must be deleted",
            manager.getNotificationChannel(WorkoutTimerService.LEGACY_DONE_CHANNEL_ID)
        )
        val doneV2 = manager.getNotificationChannel(WorkoutTimerService.DONE_CHANNEL_ID_V2)
        assertNotNull(doneV2)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, doneV2.importance)
        assertNull(doneV2.sound)
        assertFalse(doneV2.shouldVibrate())
        assertEquals(
            NotificationManager.IMPORTANCE_LOW,
            manager.getNotificationChannel(WorkoutTimerService.CHANNEL_ID).importance
        )
    }

    // K3:SEC-01
    @Test
    fun `the finished notification replaces the running one and keeps the service type`() {
        createNotificationChannels(context)
        val service = Robolectric.buildService(WorkoutTimerService::class.java).get()
        val manager = shadowOf(context.getSystemService(NotificationManager::class.java))

        updateNotification(service, seconds = 30)
        assertNotNull(manager.getNotification(142))

        updateNotification(service, seconds = 0)

        assertNotNull(manager.getNotification(143))
        assertNull("the running 142 notification must not linger", manager.getNotification(142))
        assertEquals(
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            service.foregroundServiceType
        )
    }

    private fun updateNotification(service: WorkoutTimerService, seconds: Int) {
        WorkoutTimerService::class.java
            .getDeclaredMethod("updateNotification", Int::class.java)
            .apply { isAccessible = true }
            .invoke(service, seconds)
    }

    @Test
    fun `the start intent's extras become the next set`() {
        val intent = Intent(context, WorkoutTimerService::class.java).apply {
            action = WorkoutTimerService.ACTION_START
            putExtra(WorkoutTimerService.EXTRA_EXERCISE, "Back Squat")
            putExtra(WorkoutTimerService.EXTRA_SET_NUMBER, 2)
            putExtra(WorkoutTimerService.EXTRA_IS_BACKOFF, true)
            putExtra(WorkoutTimerService.EXTRA_WEIGHT_KG, 85.0)
            putExtra(WorkoutTimerService.EXTRA_REPS, 8)
            putExtra(WorkoutTimerService.EXTRA_RPE, 7f)
        }

        assertEquals(
            NextSetInfo(
                exerciseName = "Back Squat",
                setNumber = 2,
                isBackoff = true,
                weightKg = 85.0,
                reps = 8,
                rpe = 7f,
            ),
            intent.readNextSet()
        )
    }

    @Test
    fun `a start intent without an exercise or set number has no next set`() {
        assertNull(
            "an unknown exercise means no Go line",
            Intent(context, WorkoutTimerService::class.java).readNextSet()
        )
        assertNull(
            "set number 0 is not a set",
            Intent(context, WorkoutTimerService::class.java)
                .putExtra(WorkoutTimerService.EXTRA_EXERCISE, "Back Squat")
                .putExtra(WorkoutTimerService.EXTRA_SET_NUMBER, 0)
                .readNextSet()
        )
        assertEquals(
            "a start without an RPE extra must leave the @ off the Go line",
            NextSetInfo(
                exerciseName = "Back Squat",
                setNumber = 1,
                isBackoff = false,
                weightKg = 0.0,
                reps = 0,
                rpe = null,
            ),
            Intent(context, WorkoutTimerService::class.java)
                .putExtra(WorkoutTimerService.EXTRA_EXERCISE, "Back Squat")
                .putExtra(WorkoutTimerService.EXTRA_SET_NUMBER, 1)
                .readNextSet()
        )
    }
}
