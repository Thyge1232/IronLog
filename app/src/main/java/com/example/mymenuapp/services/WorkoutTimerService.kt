package com.example.mymenuapp.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.mymenuapp.R
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class WorkoutTimerService : Service() {
    @Inject
    lateinit var timerManager: com.example.mymenuapp.domain.TimerManager
    @Inject
    lateinit var userPrefsRepository: com.example.mymenuapp.data.repository.UserPreferencesRepository

    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    private var isSoundEnabled = true
    private var isBeepEnabled = false

    private var audioManager: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var hasAudioFocus = false

    private val finishedNotification by lazy {
        FinishedRestNotification(
            scope = serviceScope,
            lingerMs = FINISH_LINGER_MS,
            isRunning = { timerManager.timerState.value.isRunning },
            tearDown = {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            },
        )
    }

    companion object {
        private const val TAG = "WorkoutTimerService"
        private const val NOTIFICATION_ID = 142
        private const val CHANNEL_ID = "workout_timer_channel"
        private const val MUTE_DURATION_MS = 2500L
        internal const val FINISH_LINGER_MS = 3_000L
        private const val BEEP_VOLUME = 100
        private const val BEEP_COUNT = 3
        private const val BEEP_DURATION_MS = 200
        private const val BEEP_GAP_MS = 120L
    }

    override fun onCreate() {
        super.onCreate()

        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager

        serviceScope.launch {
            userPrefsRepository.userPreferencesFlow.collect { prefs ->
                isSoundEnabled = prefs.isTimerSoundEnabled
                isBeepEnabled = prefs.isTimerBeepEnabled
            }
        }

        createNotificationChannel()

        serviceScope.launch {
            timerManager.onTimerFinished.collect {
                if (isSoundEnabled) {
                    if (requestAudioFocus()) {
                        serviceScope.launch {
                            delay(MUTE_DURATION_MS)
                            abandonAudioFocus()
                        }
                    }
                }

                if (isBeepEnabled) playBeep()
            }
        }

        serviceScope.launch {
            var wasRunning = false
            combine(timerManager.timerState, timerManager.appInForeground) { state, fg ->
                state to fg
            }.collect { (state, fg) ->
                if (state.isRunning) {
                    wasRunning = true
                    finishedNotification.onRestarted()
                    updateNotification(state.secondsRemaining, appInForeground = fg)
                } else if (wasRunning) {
                    wasRunning = false
                    // A rest started in between owns the service now; onDestroy would stop it.
                    if (!timerManager.timerState.value.isRunning) {
                        if (timerManager.hasExpired()) {
                            // "Rest over" stays readable for 3s; +30s inside the window cancels the teardown.
                            updateNotification(0, appInForeground = fg)
                            finishedNotification.onFinished()
                        } else {
                            // Skipped or stopped early: no "Rest over" and no 3s window to keep alive.
                            stopForeground(STOP_FOREGROUND_REMOVE)
                            stopSelf()
                        }
                    }
                }
            }
        }
    }

    // ToneGenerator bygges og frigives per bip: en delt instans ville reservere en audio-session
    // hvert par minutter, og konstruktøren kaster, hvis lydhardwaren er optaget.
    private fun playBeep() {
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_ALARM, BEEP_VOLUME)
            serviceScope.launch {
                try {
                    repeat(BEEP_COUNT) {
                        tone.startTone(ToneGenerator.TONE_PROP_BEEP, BEEP_DURATION_MS)
                        delay(BEEP_DURATION_MS + BEEP_GAP_MS)
                    }
                } finally {
                    tone.release()
                }
            }
        }.onFailure { Log.w(TAG, "Beep failed", it) }
    }

    private fun requestAudioFocus(): Boolean {
        if (hasAudioFocus) return true

        val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setOnAudioFocusChangeListener { focusChange ->
                when (focusChange) {
                    AudioManager.AUDIOFOCUS_LOSS -> {
                        abandonAudioFocus()
                        timerManager.stopTimer()
                    }
                    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                    }
                    AudioManager.AUDIOFOCUS_GAIN -> {
                    }
                }
            }
            .build()

        audioFocusRequest = focusRequest
        val result = audioManager?.requestAudioFocus(focusRequest)
        hasAudioFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return hasAudioFocus
    }

    private fun abandonAudioFocus() {
        if (!hasAudioFocus) return
        audioFocusRequest?.let { request ->
            audioManager?.abandonAudioFocusRequest(request)
        }
        hasAudioFocus = false
        audioFocusRequest = null
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            "ACTION_START" -> {
                val seconds = intent.getIntExtra("SECONDS", 120)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {

                    startForeground(NOTIFICATION_ID, buildNotification(seconds, appInForeground = timerManager.appInForeground.value), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                } else {
                    startForeground(NOTIFICATION_ID, buildNotification(seconds, appInForeground = timerManager.appInForeground.value))
                }
            }
            "ACTION_ADD_30S" -> {
                abandonAudioFocus()
                timerManager.addTime(30)
            }
            "ACTION_SKIP" -> {
                abandonAudioFocus()
                timerManager.stopTimer()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun updateNotification(seconds: Int, appInForeground: Boolean) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(seconds, appInForeground))
    }
    private fun buildNotification(seconds: Int, appInForeground: Boolean): Notification {
        // I forgrunden bærer appens egen bjælke tallet; trækbeskeden må ikke gentage det.
        val contentText = if (seconds > 0) {
            val clock = String.format(Locale.US, "%d:%02d", seconds / 60, seconds % 60)
            if (appInForeground) "Rest" else "Rest · $clock"
        } else {
            "Rest over"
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
            .setContentTitle("IronLog")
            .setContentText(contentText)
            .setSmallIcon(R.drawable.ic_rest_timer)
            .setOnlyAlertOnce(true)
            .setOngoing(seconds > 0)
            .addAction(android.R.drawable.ic_input_add, "+30s", addPendingIntent)
            .addAction(android.R.drawable.ic_media_next, "Skip rest", skipPendingIntent)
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
        abandonAudioFocus()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTaskRemoved(rootIntent: Intent?) {
        timerManager.stopTimer()
        abandonAudioFocus()
        super.onTaskRemoved(rootIntent)
    }
}
