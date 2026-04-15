package com.example.mymenuapp.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.mymenuapp.domain.ITimerManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class WorkoutTimerService : Service() {

    // FASE 2.3: Injicér via interface — gør det muligt at teste isoleret
    @Inject
    lateinit var timerManager: ITimerManager

    // FASE 2.3: SupervisorJob i stedet for Job()
    // Med Job(): én fejlet coroutine canceller hele scopet (service dør stille)
    // Med SupervisorJob(): fejl i én coroutine påvirker ikke de andre
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var timerJob: Job? = null

    private val NOTIFICATION_ID = 142
    private val CHANNEL_ID = "workout_timer_channel"

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification(0))

        serviceScope.launch {
            timerManager.timerState.collectLatest { state ->
                if (state.isRunning) {
                    updateNotification(state.secondsRemaining)
                } else {
                    stopSelf()
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            "ACTION_START" -> {
                val seconds = intent.getIntExtra("SECONDS", 120)
                timerManager.setTime(seconds)
                startTimerLoop()
            }
            "ACTION_ADD_30S" -> timerManager.addTime(30)
            "ACTION_SKIP" -> {
                timerManager.stopTimer()
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (timerManager.timerState.value.isRunning &&
                timerManager.timerState.value.secondsRemaining > 0) {
                delay(1000)
                timerManager.tick()
            }
            stopSelf()
        }
    }

    private fun updateNotification(seconds: Int) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(seconds))
    }

    private fun buildNotification(seconds: Int): android.app.Notification {
        val timeString = String.format("%d:%02d", seconds / 60, seconds % 60)

        val addPendingIntent = PendingIntent.getService(
            this, 1,
            Intent(this, WorkoutTimerService::class.java).apply { action = "ACTION_ADD_30S" },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val skipPendingIntent = PendingIntent.getService(
            this, 2,
            Intent(this, WorkoutTimerService::class.java).apply { action = "ACTION_SKIP" },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Rest Timer")
            .setContentText(timeString)
            .setSmallIcon(android.R.drawable.ic_menu_today)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_input_add, "+30s", addPendingIntent)
            .addAction(android.R.drawable.ic_media_next, "Skip", skipPendingIntent)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Rest Timer",
            NotificationManager.IMPORTANCE_LOW
        ).apply { description = "Shows the active rest timer during workouts" }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        timerJob?.cancel()
    }
}