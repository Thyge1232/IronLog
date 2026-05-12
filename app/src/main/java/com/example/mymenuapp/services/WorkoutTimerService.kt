package com.example.mymenuapp.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.IBinder
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.mymenuapp.R
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.TimerManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class WorkoutTimerService : Service() {

    @Inject
    lateinit var timerManager: TimerManager
    @Inject
    lateinit var userPrefsRepository: UserPreferencesRepository

    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var timerJob: Job? = null

    private lateinit var soundPool: SoundPool
    private var beepSoundId = 0
    private var isSoundEnabled = true
    private var isSoundLoaded = false

    companion object {
        private const val NOTIFICATION_ID = 142
        private const val CHANNEL_ID = "workout_timer_channel"
    }

    override fun onCreate() {
        super.onCreate()

        serviceScope.launch {
            userPrefsRepository.userPreferencesFlow.collect { prefs ->
                isSoundEnabled = prefs.isTimerSoundEnabled // FIX: collect prefs
            }
        }

        // ALARM-kanal for at trænge igennem lydløs
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(1)
            .setAudioAttributes(attrs)
            .build()

        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                Log.d("IronLog", "Lydfil loadet (ID: $sampleId)")
                isSoundLoaded = true
            }
        }
        beepSoundId = soundPool.load(this, R.raw.timer_beep, 1)

        createNotificationChannel()

        serviceScope.launch {
            timerManager.onTimerFinished.collect {
                if (isSoundEnabled && isSoundLoaded && beepSoundId != 0) {
                    soundPool.play(beepSoundId, 1f, 1f, 1, 0, 1f)
                }
                updateNotification(0)
                delay(3000)
                if (!timerManager.timerState.value.isRunning) stopSelf()
            }
        }

        // Opdater notifikationen hver gang timerState ændres (typisk hvert sekund)
        serviceScope.launch {
            timerManager.timerState.collect { state ->
                if (state.isRunning) {
                    updateNotification(state.secondsRemaining)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            "ACTION_START" -> {
                val seconds = intent.getIntExtra("SECONDS", 120)
                startTimerLoop()
                startForeground(NOTIFICATION_ID, buildNotification(seconds))
            }
            "ACTION_ADD_30S" -> {
                timerManager.addTime(30)
                startTimerLoop()
            }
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
            while (timerManager.timerState.value.isRunning) {
                val start = SystemClock.elapsedRealtime()
                timerManager.tick()
                val elapsed = SystemClock.elapsedRealtime() - start
                delay(maxOf(0L, 1000L - elapsed))
            }
        }
    }

    private fun updateNotification(seconds: Int) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(seconds))
    }

    private fun buildNotification(seconds: Int): android.app.Notification {
        val timeString = if (seconds > 0) {
            String.format("%d:%02d", seconds / 60, seconds % 60)
        } else {
            "Time's up!"
        }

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
            .setContentTitle(if (seconds > 0) "Rest Timer" else "Rest finished")
            .setContentText(timeString)
            .setSmallIcon(android.R.drawable.ic_menu_today)
            .setOnlyAlertOnce(true)
            .setOngoing(seconds > 0)               // færdig = ikke ongoing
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

    override fun onDestroy() {
        timerManager.stopTimer()
        stopForeground(STOP_FOREGROUND_REMOVE)
        serviceScope.cancel()
        soundPool.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTaskRemoved(rootIntent: Intent?) {
        timerManager.stopTimer() // Sikrer cleanup ved swipe fra recents
        super.onTaskRemoved(rootIntent)
    }
}