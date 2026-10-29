package com.example.mymenuapp.services

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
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
            appInForeground = false,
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
        val notification = buildNotification(context, 0, 120, false, null)

        assertEquals(
            "Rest over",
            notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString()
        )
        assertNull(notification.extras.getCharSequence(Notification.EXTRA_TEXT))
        assertEquals(listOf("Open set", "+30s"), notification.actions.map { it.title.toString() })
    }

    @Test
    fun `an active rest shows progress and skip rest`() {
        val notification = buildNotification(context, 30, 120, false, null)

        assertEquals(WorkoutTimerService.CHANNEL_ID, notification.channelId)
        assertEquals(120, notification.extras.getInt(NotificationCompat.EXTRA_PROGRESS_MAX, -1))
        assertEquals(90, notification.extras.getInt(NotificationCompat.EXTRA_PROGRESS, -1))
        assertFalse(
            notification.extras.getBoolean(NotificationCompat.EXTRA_PROGRESS_INDETERMINATE, true)
        )
        assertEquals(listOf("+30s", "Skip rest"), notification.actions.map { it.title.toString() })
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
}
