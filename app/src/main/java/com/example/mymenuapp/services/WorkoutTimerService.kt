package com.example.mymenuapp.services

import android.app.ForegroundServiceStartNotAllowedException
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
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.mymenuapp.MainActivity
import com.example.mymenuapp.R
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatWeight
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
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
    @Inject
    lateinit var timeSource: com.example.mymenuapp.domain.TimeSource

    private val serviceScope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())

    private var isSoundEnabled = true
    private var isBeepEnabled = false
    private var isVibrateEnabled = true
    private var vibratorOverride: Vibrator? = null

    // Extras for the upcoming set arrive only with ACTION_START.
    private var nextSet: NextSetInfo? = null
    private var activeForegroundId: Int? = null
    private val notificationPendingIntents by lazy { NotificationPendingIntents.create(this) }

    private var audioManager: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var hasAudioFocus = false
    private var duckJob: Job? = null

    private val finishedNotification by lazy {
        FinishedRestNotification(
            scope = serviceScope,
            lingerMs = FINISH_LINGER_MS,
            isRunning = { timerManager.timerState.value.isRunning },
            tearDown = {
                activeForegroundId = null
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            },
        )
    }

    companion object {
        private const val TAG = "WorkoutTimerService"
        private const val NOTIFICATION_ID = 142
        private const val DONE_NOTIFICATION_ID = 143
        internal const val CHANNEL_ID = "workout_timer_channel"
        internal const val DONE_CHANNEL_ID = "workout_timer_done_channel"
        private const val MUTE_DURATION_MS = 2500L
        internal const val FINISH_LINGER_MS = 3_000L
        private const val BEEP_VOLUME = 100
        private const val BEEP_COUNT = 3
        private const val BEEP_DURATION_MS = 200
        private const val BEEP_GAP_MS = 120L
        private val REST_END_VIBRATION_PATTERN_MS = longArrayOf(0L, 180L, 90L, 260L)

        internal const val EXTRA_EXERCISE = "EXERCISE"
        internal const val EXTRA_SET_NUMBER = "SET_NUMBER"
        internal const val EXTRA_IS_BACKOFF = "IS_BACKOFF"
        internal const val EXTRA_WEIGHT_KG = "WEIGHT_KG"
        internal const val EXTRA_REPS = "REPS"
        internal const val EXTRA_RPE = "RPE"
    }

    override fun onCreate() {
        super.onCreate()

        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager

        serviceScope.launch {
            userPrefsRepository.userPreferencesFlow.collect { prefs ->
                isSoundEnabled = prefs.isTimerSoundEnabled
                isBeepEnabled = prefs.isTimerBeepEnabled
                isVibrateEnabled = prefs.isTimerVibrateEnabled
            }
        }

        createNotificationChannels(this)

        serviceScope.launch {
            timerManager.onTimerFinished.collect { onRestFinished() }
        }

        serviceScope.launch {
            var wasRunning = false
            timerManager.timerState.collect { state ->
                if (state.isRunning) {
                    if (!wasRunning) abandonAudioFocus()
                    wasRunning = true
                    finishedNotification.onRestarted()
                    updateNotification(state.secondsRemaining)
                } else if (wasRunning) {
                    wasRunning = false
                    // A rest started in between owns the service now; onDestroy would stop it.
                    if (!timerManager.timerState.value.isRunning) {
                        if (timerManager.hasExpired()) {
                            // "Rest over" stays readable for 3s; +30s inside the window cancels the teardown.
                            updateNotification(0)
                            finishedNotification.onFinished()
                        } else {
                            // Skipped or stopped early: no "Rest over" and no 3s window to keep alive.
                            abandonAudioFocus()
                            activeForegroundId = null
                            stopForeground(STOP_FOREGROUND_REMOVE)
                            stopSelf()
                        }
                    }
                }
            }
        }
    }

    // Dæmpningen er uafhængig af bippet: før slap bip-grenen fokus efter ~1s (for kort til at
    // høre musikken gå ned), og et fejlet ToneGenerator-kald sprang dæmpningen helt over.
    private fun onRestFinished() {
        if (isSoundEnabled) {
            if (requestAudioFocus()) {
                duckJob?.cancel()
                duckJob = serviceScope.launch {
                    delay(MUTE_DURATION_MS)
                    abandonAudioFocus()
                }
            } else {
                Log.w(TAG, "Audio focus denied; other audio is not ducked")
            }
        }
        if (isBeepEnabled) playBeep()
        if (isVibrateEnabled) vibrateRestEnd()
    }

    private fun vibrateRestEnd() {
        val vibrator = vibratorOverride ?: resolveVibrator()
        if (vibrator == null || !vibrator.hasVibrator()) return
        val effect = VibrationEffect.createWaveform(REST_END_VIBRATION_PATTERN_MS, -1)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_ALARM)
                    .build()
                vibrator.vibrate(effect, attrs)
            } else {
                vibrator.vibrate(effect)
            }
        }.onFailure {
            Log.w(TAG, "Vibration failed", it)
        }
    }

    private fun resolveVibrator(): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    // ToneGenerator bygges og frigives per bip: en delt instans ville reservere en audio-session
    // hvert par minutter, og konstruktøren kaster, hvis lydhardwaren er optaget.
    private fun playBeep() {
        serviceScope.launch(Dispatchers.IO) {
            val tone = runCatching { ToneGenerator(AudioManager.STREAM_ALARM, BEEP_VOLUME) }
                .onFailure { Log.w(TAG, "Beep failed", it) }
                .getOrNull() ?: return@launch
            try {
                repeat(BEEP_COUNT) {
                    tone.startTone(ToneGenerator.TONE_PROP_BEEP, BEEP_DURATION_MS)
                    delay(BEEP_DURATION_MS + BEEP_GAP_MS)
                }
            } finally {
                tone.release()
            }
        }
    }

    private fun requestAudioFocus(): Boolean {
        if (hasAudioFocus) return true

        val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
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
        duckJob?.cancel()
        duckJob = null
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
                nextSet = intent.readNextSet()
                val totalSeconds = if (::timerManager.isInitialized && timerManager.timerState.value.totalSeconds > 0) {
                    timerManager.timerState.value.totalSeconds
                } else {
                    seconds
                }
                val notification = buildNotification(
                    this,
                    seconds = seconds,
                    totalSeconds = totalSeconds,
                    nextSet = nextSet,
                    restEndsAtWallClockMs = restEndsAtWallClockMs(seconds),
                    pendingIntents = notificationPendingIntents,
                )
                postForeground(NOTIFICATION_ID, notification)
                if (::timerManager.isInitialized && !timerManager.timerState.value.isRunning) {
                    activeForegroundId = null
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return START_NOT_STICKY
                }
            }
            "ACTION_ADD_30S" -> {
                abandonAudioFocus()
                if (::timerManager.isInitialized) timerManager.addTime(ADD_30_SECONDS)
            }
            "ACTION_SKIP" -> {
                abandonAudioFocus()
                if (::timerManager.isInitialized) timerManager.stopTimer()
                activeForegroundId = null
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun updateNotification(seconds: Int) {
        val totalSeconds = if (::timerManager.isInitialized) {
            timerManager.timerState.value.totalSeconds
        } else {
            0
        }
        val notification = buildNotification(
            this,
            seconds = seconds,
            totalSeconds = totalSeconds,
            nextSet = nextSet,
            restEndsAtWallClockMs = restEndsAtWallClockMs(seconds),
            pendingIntents = notificationPendingIntents,
        )
        // "Rest over" needs a new notification id: Android keeps an already-posted notification's channel.
        val targetId = if (seconds > 0) NOTIFICATION_ID else DONE_NOTIFICATION_ID
        if (activeForegroundId == targetId) {
            getSystemService(NotificationManager::class.java).notify(targetId, notification)
        } else {
            postForeground(targetId, notification)
        }
    }

    // Wall-clock end of the rest for the chronometer: the elapsed-realtime deadline carried over
    // to wall clock here, in one place; falls back to the whole seconds if no live deadline exists.
    private fun restEndsAtWallClockMs(seconds: Int): Long? {
        if (seconds <= 0) return null
        val nowWall = if (::timeSource.isInitialized) timeSource.wallClockMs() else System.currentTimeMillis()
        val nowElapsed = if (::timeSource.isInitialized) timeSource.elapsedRealtimeMs() else SystemClock.elapsedRealtime()
        val leftMs = if (::timerManager.isInitialized) timerManager.deadline - nowElapsed else 0L
        return nowWall + if (leftMs > 0L) leftMs else seconds * 1000L
    }

    private fun postForeground(id: Int, notification: Notification) {
        val started = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(id, notification, foregroundType)
            } else {
                startForeground(id, notification)
            }
            true
        } catch (e: RuntimeException) {
            val isStartRestricted =
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    e is ForegroundServiceStartNotAllowedException) ||
                    e is IllegalStateException ||
                    e is SecurityException
            if (!isStartRestricted) throw e
            Log.w(TAG, "Foreground start rejected for notification $id", e)
            false
        }
        if (started) {
            activeForegroundId = id
            // The service tracks one foreground id, so the other one is cancelled by hand.
            val staleId = if (id == NOTIFICATION_ID) DONE_NOTIFICATION_ID else NOTIFICATION_ID
            getSystemService(NotificationManager::class.java).cancel(staleId)
        } else {
            runCatching {
                getSystemService(NotificationManager::class.java).notify(id, notification)
            }.onFailure {
                Log.w(TAG, "Fallback notify failed for notification $id", it)
            }
        }
    }

    private val foregroundType: Int
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }

    override fun onDestroy() {
        activeForegroundId = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        serviceScope.cancel()
        abandonAudioFocus()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // Swipe fra seneste apps stopper ikke hvilen; kun lydfokus slippes.
    override fun onTaskRemoved(rootIntent: Intent?) {
        abandonAudioFocus()
        super.onTaskRemoved(rootIntent)
    }
}

internal const val ADD_30_SECONDS = 30

internal data class NotificationPendingIntents(
    val add: PendingIntent,
    val skip: PendingIntent,
    val openSet: PendingIntent,
) {
    companion object {
        fun create(context: Context): NotificationPendingIntents = NotificationPendingIntents(
            add = PendingIntent.getBroadcast(
                context,
                1,
                Intent(context, WorkoutTimerActionReceiver::class.java).apply {
                    action = WorkoutTimerActionReceiver.ACTION_ADD_30S
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            ),
            skip = PendingIntent.getBroadcast(
                context,
                2,
                Intent(context, WorkoutTimerActionReceiver::class.java).apply {
                    action = WorkoutTimerActionReceiver.ACTION_SKIP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            ),
            openSet = PendingIntent.getActivity(
                context,
                3,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            ),
        )
    }
}

internal data class NextSetInfo(
    val exerciseName: String,
    val setNumber: Int,
    val isBackoff: Boolean,
    val weightKg: Double,
    val reps: Int,
    val rpe: Float?,
)

internal fun buildNotification(
    context: Context,
    seconds: Int,
    totalSeconds: Int,
    nextSet: NextSetInfo?,
    restEndsAtWallClockMs: Long? = null,
    pendingIntents: NotificationPendingIntents = NotificationPendingIntents.create(context),
): Notification {
    val isResting = seconds > 0
    val go = if (isResting) null else nextSet?.let(::goText)
    // The chronometer shows the time, so the text is only the label.
    val contentText = go ?: if (isResting) "Rest" else null
    val builder = NotificationCompat.Builder(
        context,
        if (isResting) WorkoutTimerService.CHANNEL_ID else WorkoutTimerService.DONE_CHANNEL_ID
    )
        .setContentTitle(if (isResting) "IronLog" else "Rest over")
        .setContentText(contentText)
        .setSmallIcon(R.drawable.ic_rest_timer)
        .setOnlyAlertOnce(true)
        .setOngoing(isResting)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

    if (isResting) {
        builder.setCategory(NotificationCompat.CATEGORY_STOPWATCH)
        if (restEndsAtWallClockMs != null) {
            builder.setShowWhen(true)
                .setWhen(restEndsAtWallClockMs)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
        }
    }

    if (!isResting) {
        builder.setContentIntent(pendingIntents.openSet)
        builder.addAction(android.R.drawable.ic_menu_edit, "Open set", pendingIntents.openSet)
    }
    builder.addAction(android.R.drawable.ic_input_add, "+30s", pendingIntents.add)
    if (isResting) {
        if (totalSeconds > 0) {
            builder.setProgress(totalSeconds, (totalSeconds - seconds).coerceIn(0, totalSeconds), false)
        }
        builder.addAction(android.R.drawable.ic_media_next, "Skip rest", pendingIntents.skip)
    }
    return builder.build()
}

private fun goText(nextSet: NextSetInfo): String? {
    val name = nextSet.exerciseName.trim()
    if (name.isEmpty()) return null
    val setLabel = when {
        !nextSet.isBackoff -> "set ${nextSet.setNumber}"
        nextSet.setNumber <= 1 -> "top set ${nextSet.setNumber}"
        else -> "back-off ${nextSet.setNumber}"
    }
    val rpe = nextSet.rpe?.let { " @ ${formatRpe(it)}" }.orEmpty()
    return "Go: $name · $setLabel · ${formatWeight(nextSet.weightKg)} × ${nextSet.reps}$rpe"
}

internal fun createNotificationChannels(context: Context) {
    val manager = context.getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(
        NotificationChannel(
            WorkoutTimerService.CHANNEL_ID,
            "Rest Timer",
            NotificationManager.IMPORTANCE_LOW
        ).apply { description = "Shows the active rest timer during workouts" }
    )
    manager.createNotificationChannel(
        NotificationChannel(
            WorkoutTimerService.DONE_CHANNEL_ID,
            "Rest over",
            NotificationManager.IMPORTANCE_HIGH
        ).apply { description = "Alerts when the rest timer finishes" }
    )
}

internal fun Intent.readNextSet(): NextSetInfo? {
    val name = getStringExtra(WorkoutTimerService.EXTRA_EXERCISE) ?: return null
    val setNumber = getIntExtra(WorkoutTimerService.EXTRA_SET_NUMBER, 0)
    if (setNumber <= 0) return null
    return NextSetInfo(
        exerciseName = name,
        setNumber = setNumber,
        isBackoff = getBooleanExtra(WorkoutTimerService.EXTRA_IS_BACKOFF, false),
        weightKg = getDoubleExtra(WorkoutTimerService.EXTRA_WEIGHT_KG, 0.0),
        reps = getIntExtra(WorkoutTimerService.EXTRA_REPS, 0),
        rpe = if (hasExtra(WorkoutTimerService.EXTRA_RPE)) {
            getFloatExtra(WorkoutTimerService.EXTRA_RPE, 0f)
        } else {
            null
        },
    )
}
