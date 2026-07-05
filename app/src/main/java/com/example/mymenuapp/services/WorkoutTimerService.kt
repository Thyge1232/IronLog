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
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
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
    lateinit var timerManager: com.example.mymenuapp.domain.TimerManager
    @Inject
    lateinit var userPrefsRepository: com.example.mymenuapp.data.repository.UserPreferencesRepository

    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var timerJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null

    // ✅ EKSPlicit STATE-TRACKING: Garanterer at start() kun kaldes når player er PREPARED
    private var isPrepared = false
    private var isSoundEnabled = true

    // ✅ AUDIO FOCUS: Pause musik automatisk når alarmen går i gang
    private var audioManager: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var hasAudioFocus = false

    companion object {
        private const val NOTIFICATION_ID = 142
        private const val CHANNEL_ID = "workout_timer_channel"
    }

    override fun onCreate() {
        super.onCreate()

        // ✅ INITIALISER AUDIO MANAGER
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager

        // Lyd-indstilling fra prefs
        serviceScope.launch {
            userPrefsRepository.userPreferencesFlow.collect { prefs ->
                isSoundEnabled = prefs.isTimerSoundEnabled
            }
        }

        // ✅ INITIALISER MEDIA PLAYER MED autoPlay=false (vi styrer start manuelt)
        setupMediaPlayer(autoPlay = false)
        createNotificationChannel()

        // ✅ TIMER-FINISHED COLLECTOR: Sikker afspilning via isPrepared-flag + AudioFocus
        serviceScope.launch {
            timerManager.onTimerFinished.collect {
                if (isSoundEnabled) {
                    // ✅ REQUEST AUDIO FOCUS FØR start (pauser musik)
                    if (requestAudioFocus()) {
                        if (isPrepared && mediaPlayer?.isPlaying == false) {
                            mediaPlayer?.seekTo(0)
                            mediaPlayer?.start()
                        } else {
                            setupMediaPlayer(autoPlay = true)
                        }
                    }
                }
                updateNotification(0)
                delay(3000)
                if (!timerManager.timerState.value.isRunning) stopSelf()
            }
        }

        // ✅ NOTIFICATION OPDATERING: Real-time countdown
        serviceScope.launch {
            timerManager.timerState.collect { state ->
                if (state.isRunning) {
                    updateNotification(state.secondsRemaining)
                }
            }
        }
    }

    // ✅ AUDIO FOCUS: Request eksklusiv kontrol (pauser Spotify/YouTube/etc.)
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
                        // Permanent tab (f.eks. opkald) - stop alarmen helt
                        stopAlarmSound()
                        timerManager.stopTimer()
                    }
                    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                        // Midlertidigt tab - pause alarmen
                        mediaPlayer?.pause()
                    }
                    AudioManager.AUDIOFOCUS_GAIN -> {
                        // Generhvervet focus - genoptag hvis den var pauset
                        if (isPrepared && mediaPlayer?.isPlaying == false) {
                            mediaPlayer?.start()
                        }
                    }
                }
            }
            .build()

        audioFocusRequest = focusRequest
        val result = audioManager?.requestAudioFocus(focusRequest)
        hasAudioFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return hasAudioFocus
    }

    // ✅ AUDIO FOCUS: Frigiv kontrol (genoptager musik)
    private fun abandonAudioFocus() {
        if (!hasAudioFocus) return
        audioFocusRequest?.let { request ->
            audioManager?.abandonAudioFocusRequest(request)
        }
        hasAudioFocus = false
        audioFocusRequest = null
    }

    // ✅ CENTRALISERET SETUP: autoPlay-parameter styrer om lyden starter automatisk
    private fun setupMediaPlayer(autoPlay: Boolean) {
        try {
            // Cleanup eksisterende instans
            mediaPlayer?.apply {
                if (isPlaying) stop()
                release()
            }
            mediaPlayer = null
            isPrepared = false

            // Fallback til notification hvis TYPE_ALARM mangler (emulator/custom ROM)
            val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: return

            mediaPlayer = MediaPlayer().apply {
                // ✅ USAGE_ALARM: Tvinger lyd igennem DND/lydløs
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@WorkoutTimerService, alarmUri)
                isLooping = true

                // ✅ ON_PREPARED: Garanterer at start() kun kaldes når buffer er klar
                setOnPreparedListener { player ->
                    isPrepared = true
                    if (autoPlay) {
                        // ✅ REQUEST AUDIO FOCUS FØR start (hvis ikke allerede requestet)
                        if (requestAudioFocus()) {
                            player.seekTo(0)
                            player.start()
                        }
                    }
                }

                // ✅ ON_ERROR: Fang native fejl og forhindre crash
                setOnErrorListener { _, _, _ ->
                    isPrepared = false
                    true // Returner true for at markere fejlen som håndteret
                }

                // ✅ ASYNKRON PREPARE: Blokerer ikke main thread
                prepareAsync()
            }
        } catch (e: Exception) {
            // Cleanup ved fejl i setup
            mediaPlayer?.release()
            mediaPlayer = null
            isPrepared = false
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            "ACTION_START" -> {
                val seconds = intent.getIntExtra("SECONDS", 120)
                startTimerLoop()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    startForeground(NOTIFICATION_ID, buildNotification(seconds), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                } else {
                    startForeground(NOTIFICATION_ID, buildNotification(seconds))
                }
            }
            "ACTION_ADD_30S" -> {
                stopAlarmSound()
                abandonAudioFocus()
                timerManager.addTime(30)
                startTimerLoop()
            }
            "ACTION_SKIP" -> {
                stopAlarmSound()
                abandonAudioFocus()
                timerManager.stopTimer()
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    // ✅ SIKKER STOP: Pause + seekTo(0) for at nulstille uden at release()
    private fun stopAlarmSound() {
        try {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.pause()
                    player.seekTo(0)
                }
            }
        } catch (e: Exception) {
            // Ignorer fejl ved stop for at undgå crash i UI-tråden
        }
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

    private fun updateNotification(seconds: Int) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(seconds))
    }

    private fun buildNotification(seconds: Int): Notification {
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

        // ✅ ABANDON AUDIO FOCUS (genoptager musik)
        abandonAudioFocus()

        // ✅ RELEASE: Forhindrer memory leak og ghost-audio
        mediaPlayer?.apply {
            if (isPlaying) stop()
            release()
        }
        mediaPlayer = null
        isPrepared = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTaskRemoved(rootIntent: Intent?) {
        timerManager.stopTimer()
        stopAlarmSound()
        abandonAudioFocus()
        super.onTaskRemoved(rootIntent)
    }
}