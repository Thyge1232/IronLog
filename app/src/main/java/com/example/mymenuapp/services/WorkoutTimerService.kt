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
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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
    private var timerJob: Job? = null

    private var isSoundEnabled = true
    private var isBeepEnabled = false

    // ✅ AUDIO FOCUS: Muter musik kortvarigt ved timer-udløb (ingen alarm-lyd)
    private var audioManager: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var hasAudioFocus = false

    companion object {
        private const val TAG = "WorkoutTimerService"
        private const val NOTIFICATION_ID = 142
        private const val CHANNEL_ID = "workout_timer_channel"
        private const val MUTE_DURATION_MS = 2500L
        // Volumen er en PROCENTDEL af alarm-stream'ens volumen, ikke en absolut størrelse, så
        // 100 er blot "alt hvad alarm-skyderen tillader". Tre korte bip frem for ét langt:
        // loftet er telefonens, og gentagelse er det eneste der er tilbage at skrue på.
        // Hele sekvensen er ~960 ms og ligger dermed inde i duckingens 2500 ms.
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

        // ✅ TIMER-FINISHED: Muter musik kortvarigt via audio focus — INGEN alarm-lyd
        serviceScope.launch {
            timerManager.onTimerFinished.collect {
                if (isSoundEnabled) {
                    if (requestAudioFocus()) {
                        // ✅ Genoptag musik automatisk efter kort pause
                        serviceScope.launch {
                            delay(MUTE_DURATION_MS)
                            abandonAudioFocus()
                        }
                    }
                }

                // Efter fokus-anmodningen, så bippet lander i det hul duckingen laver.
                // De to indstillinger er uafhængige: bip uden ducking spiller oven i musikken.
                if (isBeepEnabled) playBeep()

                updateNotification(0, appInForeground = timerManager.appInForeground.value)
                delay(3000)
                if (!timerManager.timerState.value.isRunning) stopSelf()
            }
        }

        serviceScope.launch {
            combine(timerManager.timerState, timerManager.appInForeground) { state, fg ->
                state to fg
            }.collect { (state, fg) ->
                if (state.isRunning) {
                    updateNotification(state.secondsRemaining, appInForeground = fg)
                }
            }
        }
    }

    /**
     * ToneGenerator frem for MediaPlayer/Ringtone: ingen lydfil at pakke, og ingen afhængighed
     * af hvilken notifikationslyd telefonen tilfældigvis har valgt. Den bygges og frigives per
     * bip — konstruktøren kaster hvis lydhardwaren er optaget, og en instans holdt i servicens
     * levetid ville reservere en audio-session for et bip hvert par minutter.
     */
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
                    tone.release()   // delay() kaster ved cancel og springer ellers release over
                }
            }
        }.onFailure { Log.w(TAG, "Beep failed", it) }
    }

    // ✅ AUDIO FOCUS: Request transient kontrol (pauser/ducker musik)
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
                        // Permanent tab (f.eks. opkald) — stop timeren
                        abandonAudioFocus()
                        timerManager.stopTimer()
                    }
                    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                        // Midlertidigt tab — intet at gøre (vi afspiller ikke lyd)
                    }
                    AudioManager.AUDIOFOCUS_GAIN -> {
                        // Generhvervet focus — intet at gøre
                    }
                }
            }
            .build()

        audioFocusRequest = focusRequest
        val result = audioManager?.requestAudioFocus(focusRequest)
        hasAudioFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return hasAudioFocus
    }

    // ✅ AUDIO FOCUS: Frigiv kontrol (musik genoptager)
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
                startTimerLoop()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {

                    startForeground(NOTIFICATION_ID, buildNotification(seconds, appInForeground = timerManager.appInForeground.value), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                } else {
                    startForeground(NOTIFICATION_ID, buildNotification(seconds, appInForeground = timerManager.appInForeground.value))
                }
            }
            "ACTION_ADD_30S" -> {
                abandonAudioFocus()
                timerManager.addTime(30)
                startTimerLoop()
            }
            "ACTION_SKIP" -> {
                abandonAudioFocus()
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
                timerManager.tick()
                val now = SystemClock.elapsedRealtime()
                val remainingMs = timerManager.deadline - now
                if (remainingMs <= 0) break
                val msUntilNextSecond = remainingMs % 1000L
                delay(if (msUntilNextSecond == 0L) 1000L else msUntilNextSecond)
            }
        }
    }


    private fun updateNotification(seconds: Int, appInForeground: Boolean) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(seconds, appInForeground))
    }
    private fun buildNotification(seconds: Int, appInForeground: Boolean): Notification {
        val timeString = if (seconds > 0) {
            String.format(Locale.US, "%d:%02d", seconds / 60, seconds % 60)
        } else {
            "Time's up!"
        }
        // TIMER = A: foreground (in-app bar visible) -> no numeric text, so the tray
        // never duplicates the bar's countdown. Background/locked -> the live number,
        // which is the only countdown the lifter can see there.
        val contentText = when {
            appInForeground && seconds > 0 -> "Active"
            appInForeground -> ""
            else -> timeString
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
            .setContentText(contentText)
            .setSmallIcon(android.R.drawable.ic_menu_today)
            .setOnlyAlertOnce(true)
            .setOngoing(seconds > 0)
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