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
import com.example.mymenuapp.data.repository.TimerNextSetSnapshot
import com.example.mymenuapp.domain.PlateCalculator
import com.example.mymenuapp.ui.components.formatRpe
import com.example.mymenuapp.ui.components.formatSetSummary
import com.example.mymenuapp.ui.components.formatWeight
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

private data class TimerNotificationKey(
    val isRunning: Boolean,
    val deadline: Long,
)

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

    // Extras for the upcoming set arrive with ACTION_START; preserved across +30s restarts.
    private var nextSet: NextSetInfo? = null
    private var activeForegroundId: Int? = null
    private val notificationPendingIntents by lazy { NotificationPendingIntents.create(this) }

    private var audioManager: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var hasAudioFocus = false
    private var duckJob: Job? = null
    private var beepJob: Job? = null

    private val finishedNotification by lazy {
        FinishedRestNotification(
            scope = serviceScope,
            lingerMs = FINISH_LINGER_MS,
            isRunning = { timerManager.timerState.value.isRunning },
            awaitBeforeTeardown = { beepJob?.join() },
            tearDown = {
                activeForegroundId = null
                stopForeground(STOP_FOREGROUND_DETACH)
                stopSelf()
            },
        )
    }

    companion object {
        private const val TAG = "WorkoutTimerService"
        private const val NOTIFICATION_ID = 142
        internal const val DONE_NOTIFICATION_ID = 143
        internal const val ACTION_START = "ACTION_START"
        internal const val CHANNEL_ID = "workout_timer_channel"
        internal const val DONE_CHANNEL_ID_V2 = "workout_timer_done_v2"
        internal const val LEGACY_DONE_CHANNEL_ID = "workout_timer_done_channel"
        internal const val DONE_TIMEOUT_MS = 180_000L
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
        internal const val EXTRA_SET_ID = "SET_ID"
        internal const val EXTRA_WORKOUT_EPOCH_DAY = "WORKOUT_EPOCH_DAY"
        internal const val EXTRA_BAR_WEIGHT_KG = "BAR_WEIGHT_KG"

        fun dismissFinishedNotification(context: Context) {
            context.getSystemService(NotificationManager::class.java)?.cancel(DONE_NOTIFICATION_ID)
        }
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
            if (nextSet == null && ::timerManager.isInitialized) {
                val restored = runCatching { timerManager.readNextSetSnapshot() }.getOrNull()
                if (restored != null && nextSet == null) {
                    nextSet = restored.toNextSetInfo()
                    if (timerManager.timerState.value.isRunning) {
                        updateNotification(timerManager.timerState.value.secondsRemaining)
                    }
                }
            }
        }

        serviceScope.launch {
            timerManager.onTimerFinished.collect { onRestFinished() }
        }

        serviceScope.launch {
            var wasRunning = false
            timerManager.timerState
                .map { state -> state to TimerNotificationKey(state.isRunning, timerManager.deadline) }
                .distinctUntilChangedBy { (_, key) -> key }
                .collect { (state, _) ->
                    if (state.isRunning) {
                        if (!wasRunning) abandonAudioFocus()
                        wasRunning = true
                        finishedNotification.onRestarted()
                        updateNotification(state.secondsRemaining)
                    } else if (wasRunning) {
                        wasRunning = false
                        // A rest started in between owns the service now; teardown would stop it.
                        if (!timerManager.timerState.value.isRunning) {
                            if (timerManager.hasExpired()) {
                                updateNotification(0)
                                finishedNotification.onFinished()
                            } else {
                                // Skipped or stopped early: remove notification immediately.
                                abandonAudioFocus()
                                activeForegroundId = null
                                stopForeground(STOP_FOREGROUND_REMOVE)
                                getSystemService(NotificationManager::class.java)
                                    ?.cancel(DONE_NOTIFICATION_ID)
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
        beepJob?.cancel()
        beepJob = serviceScope.launch(Dispatchers.IO) {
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
            ACTION_START -> {
                val fallbackSeconds = if (::timerManager.isInitialized && timerManager.timerState.value.secondsRemaining > 0) {
                    timerManager.timerState.value.secondsRemaining
                } else {
                    ADD_30_SECONDS
                }
                val seconds = intent.getIntExtra("SECONDS", fallbackSeconds)
                val incomingNextSet = intent.readNextSet()
                if (incomingNextSet != null || intent.hasExtra("SECONDS")) {
                    nextSet = incomingNextSet
                    if (::timerManager.isInitialized) {
                        timerManager.saveNextSetSnapshot(incomingNextSet?.toSnapshot())
                    }
                }
                val notification = buildNotification(
                    this,
                    seconds = seconds,
                    totalSeconds = if (::timerManager.isInitialized) timerManager.timerState.value.totalSeconds else 0,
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
            WorkoutTimerActionReceiver.ACTION_ADD_30S -> {
                abandonAudioFocus()
                if (::timerManager.isInitialized) timerManager.addTime(ADD_30_SECONDS)
            }
            WorkoutTimerActionReceiver.ACTION_SKIP -> {
                abandonAudioFocus()
                if (::timerManager.isInitialized) timerManager.stopTimer()
                activeForegroundId = null
                stopForeground(STOP_FOREGROUND_REMOVE)
                getSystemService(NotificationManager::class.java)?.cancel(DONE_NOTIFICATION_ID)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun updateNotification(seconds: Int) {
        val notification = buildNotification(
            this,
            seconds = seconds,
            totalSeconds = if (::timerManager.isInitialized) timerManager.timerState.value.totalSeconds else 0,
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

    // Wall-clock timestamp for the chronometer: countdown end when running, expiry time at 0.
    private fun restEndsAtWallClockMs(seconds: Int): Long {
        val nowWall = if (::timeSource.isInitialized) timeSource.wallClockMs() else System.currentTimeMillis()
        val nowElapsed = if (::timeSource.isInitialized) timeSource.elapsedRealtimeMs() else SystemClock.elapsedRealtime()
        val deadline = if (::timerManager.isInitialized) timerManager.deadline else 0L
        if (seconds <= 0) {
            return if (deadline != 0L) nowWall + (deadline - nowElapsed) else nowWall
        }
        val leftMs = deadline - nowElapsed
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

    // Never call stopForeground(STOP_FOREGROUND_REMOVE) here: detached ID 143 must outlive stopSelf().
    override fun onDestroy() {
        activeForegroundId = null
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
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(MainActivity.EXTRA_FOCUS_ACTIVE_WORKOUT, true)
                },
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
    val setId: Long = 0L,
    val workoutEpochDay: Long? = null,
    val barWeightKg: Double? = null,
) {
    fun toSnapshot(): TimerNextSetSnapshot = TimerNextSetSnapshot(
        exerciseName = exerciseName,
        setNumber = setNumber,
        isBackoff = isBackoff,
        weightKg = weightKg,
        reps = reps,
        rpe = rpe,
    )
}

internal fun TimerNextSetSnapshot.toNextSetInfo(): NextSetInfo = NextSetInfo(
    exerciseName = exerciseName,
    setNumber = setNumber,
    isBackoff = isBackoff,
    weightKg = weightKg,
    reps = reps,
    rpe = rpe,
)

internal fun buildNotification(
    context: Context,
    seconds: Int,
    totalSeconds: Int = 0,
    nextSet: NextSetInfo?,
    restEndsAtWallClockMs: Long? = null,
    pendingIntents: NotificationPendingIntents = NotificationPendingIntents.create(context),
): Notification {
    val isResting = seconds > 0
    val exerciseName = nextSet?.exerciseName?.trim()?.takeIf { it.isNotEmpty() }
    val title = when {
        isResting && exerciseName != null -> "Resting · $exerciseName"
        isResting -> "Resting"
        exerciseName != null -> "Rest over — $exerciseName"
        else -> "Rest over"
    }
    val contentText = if (isResting) {
        nextSet?.let { formatNextSetLine("Up next", it) } ?: "Rest"
    } else {
        nextSet?.let { formatNextSetLine("Go", it) }
    }

    val builder = NotificationCompat.Builder(
        context,
        if (isResting) WorkoutTimerService.CHANNEL_ID else WorkoutTimerService.DONE_CHANNEL_ID_V2
    )
        .setContentTitle(title)
        .setContentText(contentText)
        .setSmallIcon(R.drawable.ic_notif_timer)
        .setContentIntent(pendingIntents.openSet)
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
        val plateLine = if (nextSet != null && nextSet.weightKg > 0.0) {
            formatPlateBreakdownLine(nextSet.weightKg, nextSet.barWeightKg)
        } else {
            null
        }
        if (plateLine != null && contentText != null) {
            builder.setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$contentText\n$plateLine")
            )
        }
        if (nextSet != null && nextSet.setId > 0L && nextSet.workoutEpochDay != null) {
            builder.addAction(
                R.drawable.ic_notif_timer,
                formatLogSetActionLabel(nextSet),
                createLogSetPendingIntent(
                    context = context,
                    setId = nextSet.setId,
                    workoutEpochDay = nextSet.workoutEpochDay,
                )
            )
        }
    } else {
        builder.setAutoCancel(true)
            .setTimeoutAfter(WorkoutTimerService.DONE_TIMEOUT_MS)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(false)
        if (restEndsAtWallClockMs != null) {
            builder.setWhen(restEndsAtWallClockMs)
        }
        builder.addAction(R.drawable.ic_notif_timer, "Open set", pendingIntents.openSet)
    }
    builder.addAction(R.drawable.ic_notif_plus_30, "+30s", pendingIntents.add)
    if (isResting) {
        builder.addAction(R.drawable.ic_notif_skip, "Skip rest", pendingIntents.skip)
    }
    return applyAndroid16LiveUpdateIfSupported(
        context = context,
        notification = builder.build(),
        seconds = seconds,
        totalSeconds = totalSeconds,
    )
}

internal fun createLogSetPendingIntent(
    context: Context,
    setId: Long,
    workoutEpochDay: Long,
): PendingIntent = PendingIntent.getBroadcast(
    context,
    4,
    Intent(context, WorkoutTimerActionReceiver::class.java).apply {
        action = WorkoutTimerActionReceiver.ACTION_LOG_SET
        putExtra(WorkoutTimerActionReceiver.EXTRA_SET_ID, setId)
        putExtra(WorkoutTimerActionReceiver.EXTRA_WORKOUT_EPOCH_DAY, workoutEpochDay)
    },
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
)

internal fun formatLogSetActionLabel(nextSet: NextSetInfo): String = when {
    nextSet.weightKg > 0.0 && nextSet.reps > 0 ->
        "✓ Log ${formatWeight(nextSet.weightKg)}×${nextSet.reps}"
    nextSet.reps > 0 -> "✓ Log Set ${nextSet.setNumber} (${nextSet.reps})"
    else -> "✓ Log Set ${nextSet.setNumber}"
}

internal fun formatPlateBreakdownLine(weightKg: Double, barWeightKg: Double?): String? {
    if (!weightKg.isFinite() || weightKg <= 0.0) return null
    val baseBar = barWeightKg?.takeIf { it.isFinite() && it > 0.0 } ?: return null
    val breakdown = PlateCalculator.calculate(totalKg = weightKg, baseWeightKg = baseBar)
    if (breakdown.perSideKg.isEmpty()) return null
    val plates = breakdown.perSideKg.joinToString(" + ") { formatWeight(it) }
    val remainder = if (breakdown.remainderPerSideKg > 0.0) {
        " + ${formatWeight(breakdown.remainderPerSideKg)} kg rem"
    } else {
        ""
    }
    return "Per side: $plates kg$remainder (bar ${formatWeight(baseBar)} kg)"
}

/** Upgrades active rest notifications to Android 16 ProgressStyle / promoted ongoing via reflection. */
internal fun applyAndroid16LiveUpdateIfSupported(
    context: Context,
    notification: Notification,
    seconds: Int,
    totalSeconds: Int,
    sdkInt: Int = Build.VERSION.SDK_INT,
): Notification {
    if (sdkInt < 36 || seconds <= 0) return notification
    return runCatching {
        val platformBuilder = Notification.Builder.recoverBuilder(context, notification)
        platformBuilder.javaClass
            .getMethod("setRequestPromotedOngoing", Boolean::class.javaPrimitiveType)
            .invoke(platformBuilder, true)
        val effectiveTotal = totalSeconds.coerceAtLeast(seconds).coerceAtLeast(1)
        val elapsed = (effectiveTotal - seconds).coerceIn(0, effectiveTotal)
        val styleClass = Class.forName("android.app.Notification\$ProgressStyle")
        val styleInstance = styleClass.getConstructor().newInstance()
        styleClass.getMethod("setStyledByProgress", Boolean::class.javaPrimitiveType)
            .invoke(styleInstance, true)
        styleClass.getMethod("setProgress", Int::class.javaPrimitiveType)
            .invoke(styleInstance, elapsed)
        val segmentClass = Class.forName("android.app.Notification\$ProgressStyle\$Segment")
        val segment = segmentClass.getConstructor(Int::class.javaPrimitiveType)
            .newInstance(effectiveTotal)
        styleClass.getMethod("addProgressSegment", segmentClass)
            .invoke(styleInstance, segment)
        platformBuilder.setStyle(styleInstance as Notification.Style)
        platformBuilder.build()
    }.getOrElse { notification }
}

private fun formatNextSetLine(prefix: String, nextSet: NextSetInfo): String? {
    if (nextSet.exerciseName.trim().isEmpty()) return null
    val summary = formatSetSummary(
        weight = nextSet.weightKg.takeIf { it > 0.0 },
        reps = nextSet.reps.toString(),
    )
    val rpe = nextSet.rpe?.let { " @ ${formatRpe(it)}" }.orEmpty()
    return "$prefix: Set ${nextSet.setNumber} · $summary$rpe"
}

internal fun createNotificationChannels(context: Context) {
    val manager = context.getSystemService(NotificationManager::class.java)
    manager.deleteNotificationChannel(WorkoutTimerService.LEGACY_DONE_CHANNEL_ID)
    manager.createNotificationChannel(
        NotificationChannel(
            WorkoutTimerService.CHANNEL_ID,
            "Rest Timer",
            NotificationManager.IMPORTANCE_LOW
        ).apply { description = "Shows the active rest timer during workouts" }
    )
    manager.createNotificationChannel(
        NotificationChannel(
            WorkoutTimerService.DONE_CHANNEL_ID_V2,
            "Rest over",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when the rest timer finishes"
            setSound(null, null)
            enableVibration(false)
        }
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
        setId = getLongExtra(WorkoutTimerService.EXTRA_SET_ID, 0L),
        workoutEpochDay = if (hasExtra(WorkoutTimerService.EXTRA_WORKOUT_EPOCH_DAY)) {
            getLongExtra(WorkoutTimerService.EXTRA_WORKOUT_EPOCH_DAY, 0L)
        } else {
            null
        },
        barWeightKg = if (hasExtra(WorkoutTimerService.EXTRA_BAR_WEIGHT_KG)) {
            getDoubleExtra(WorkoutTimerService.EXTRA_BAR_WEIGHT_KG, 0.0).takeIf { it > 0.0 }
        } else {
            null
        },
    )
}
