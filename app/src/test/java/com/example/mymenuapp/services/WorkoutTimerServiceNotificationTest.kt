package com.example.mymenuapp.services

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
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
    fun `rest over shows the next set with open set and plus 30s on the high channel`() {
        val notification = buildNotification(
            context = context,
            seconds = 0,
            totalSeconds = 120,
            nextSet = nextSet(),
        )

        assertEquals(
            "Go: Bench Press · back-off 2 · 85 × 8 @ 7",
            notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
        )
        assertEquals(
            "Rest over",
            notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString()
        )
        assertEquals(WorkoutTimerService.DONE_CHANNEL_ID, notification.channelId)
        assertEquals(listOf("Open set", "+30s"), notification.actions.map { it.title.toString() })
    }

    @Test
    fun `rest over without a next set only says rest over`() {
        val notification = buildNotification(context, 0, 120, null)

        assertEquals(
            "Rest over",
            notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString()
        )
        assertNull(notification.extras.getCharSequence(Notification.EXTRA_TEXT))
        assertEquals(listOf("Open set", "+30s"), notification.actions.map { it.title.toString() })
    }

    @Test
    fun `an active rest shows progress and skip rest`() {
        val notification = buildNotification(context, 30, 120, null)

        assertEquals(WorkoutTimerService.CHANNEL_ID, notification.channelId)
        assertEquals(120, notification.extras.getInt(NotificationCompat.EXTRA_PROGRESS_MAX, -1))
        assertEquals(90, notification.extras.getInt(NotificationCompat.EXTRA_PROGRESS, -1))
        assertFalse(
            notification.extras.getBoolean(NotificationCompat.EXTRA_PROGRESS_INDETERMINATE, true)
        )
        assertEquals(listOf("+30s", "Skip rest"), notification.actions.map { it.title.toString() })
        val addIntent = shadowOf(notification.actions[0].actionIntent)
        val skipIntent = shadowOf(notification.actions[1].actionIntent)
        assertTrue("notification +30s must use broadcast PendingIntent", addIntent.isBroadcastIntent)
        assertTrue("notification Skip rest must use broadcast PendingIntent", skipIntent.isBroadcastIntent)
        assertEquals(WorkoutTimerActionReceiver.ACTION_ADD_30S, addIntent.savedIntent.action)
        assertEquals(WorkoutTimerActionReceiver.ACTION_SKIP, skipIntent.savedIntent.action)
    }

    @Test
    fun `an active rest counts down with the system chronometer and shows on the lock screen`() {
        val deadline = 1_700_000_090_000L
        val notification = buildNotification(context, 90, 120, null, deadline)

        assertEquals(
            "Rest",
            notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
        )
        assertTrue(notification.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
        assertTrue(notification.extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN))
        assertEquals(deadline, notification.`when`)
        assertEquals(Notification.VISIBILITY_PUBLIC, notification.visibility)
        assertEquals(Notification.CATEGORY_STOPWATCH, notification.category)

        val extended = buildNotification(context, 120, 150, null, deadline + 30_000L)
        assertEquals(deadline + 30_000L, extended.`when`)
    }

    @Test
    fun `rest over is public on the lock screen without a chronometer`() {
        val notification = buildNotification(context, 0, 120, nextSet(), 1_700_000_000_000L)

        assertFalse(notification.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
        assertEquals(Notification.VISIBILITY_PUBLIC, notification.visibility)
    }

    @Test
    fun `the finished rest channel is high importance and the countdown channel is kept`() {
        createNotificationChannels(context)
        val manager = context.getSystemService(NotificationManager::class.java)

        assertEquals(
            NotificationManager.IMPORTANCE_HIGH,
            manager.getNotificationChannel(WorkoutTimerService.DONE_CHANNEL_ID).importance
        )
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
            action = "ACTION_START"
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
