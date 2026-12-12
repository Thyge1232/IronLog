package com.example.mymenuapp

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Window
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import com.example.mymenuapp.data.repository.ThemeMode
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.TimerManager
import com.example.mymenuapp.nav.IronLogScaffold
import com.example.mymenuapp.services.WorkoutTimerService
import com.example.mymenuapp.ui.theme.IronLogTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

private const val SESSION_AWAKE_MAX_AGE_MS = 6 * 60 * 60 * 1000L
internal const val SPLASH_THEME_TIMEOUT_MS = 250L

enum class ShortcutTarget(val extraValue: String) {
    TODAY("today"),
    LOG_BODYWEIGHT("log_bodyweight"),
    AI_COACH("ai_coach");

    companion object {
        fun fromExtra(value: String?): ShortcutTarget? =
            entries.firstOrNull { it.extraValue == value }
    }
}

sealed interface PendingDeepLink {
    data object FocusActiveWorkout : PendingDeepLink
    data class Shortcut(val target: ShortcutTarget) : PendingDeepLink
    data class AiCoachImport(val text: String) : PendingDeepLink
}

@Singleton
class PendingDeepLinkHolder @Inject constructor() {
    private val _pendingDeepLink = MutableStateFlow<PendingDeepLink?>(null)
    val pendingDeepLink: StateFlow<PendingDeepLink?> = _pendingDeepLink.asStateFlow()

    fun submit(deepLink: PendingDeepLink) {
        _pendingDeepLink.value = deepLink
    }

    fun consume(expected: PendingDeepLink? = null) {
        if (expected == null || _pendingDeepLink.value == expected) {
            _pendingDeepLink.value = null
        }
    }
}

internal suspend fun resolveInitialThemeMode(
    userPrefsRepository: UserPreferencesRepository,
    timeoutMs: Long = SPLASH_THEME_TIMEOUT_MS
): ThemeMode = withTimeoutOrNull(timeoutMs) {
    userPrefsRepository.userPreferencesFlow.map { it.themeMode }.first()
} ?: ThemeMode.SYSTEM

internal fun parsePendingDeepLink(intent: Intent?): PendingDeepLink? {
    if (intent == null) return null
    if (intent.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
        val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.takeIf { it.isNotBlank() }
        if (sharedText != null) {
            return PendingDeepLink.AiCoachImport(sharedText)
        }
    }
    ShortcutTarget.fromExtra(intent.getStringExtra(MainActivity.EXTRA_SHORTCUT_TARGET))?.let { target ->
        return PendingDeepLink.Shortcut(target)
    }
    if (intent.getBooleanExtra(MainActivity.EXTRA_FOCUS_ACTIVE_WORKOUT, false)) {
        return PendingDeepLink.FocusActiveWorkout
    }
    return null
}

internal fun shouldKeepScreenAwake(
    preferenceEnabled: Boolean,
    sessionStart: Pair<Long, LocalDate>?,
    isTimerRunning: Boolean,
    nowWallClockMs: Long,
    zoneId: ZoneId = ZoneId.systemDefault()
): Boolean {
    if (!preferenceEnabled) return false
    if (isTimerRunning) return true
    val (startTimeMs, startDate) = sessionStart ?: return false
    val today = Instant.ofEpochMilli(nowWallClockMs).atZone(zoneId).toLocalDate()
    return (nowWallClockMs - startTimeMs) < SESSION_AWAKE_MAX_AGE_MS &&
        !startDate.isBefore(today.minusDays(1))
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var userPrefsRepository: UserPreferencesRepository

    @Inject
    lateinit var timerManager: TimerManager

    @Inject
    lateinit var timeSource: TimeSource

    @Inject
    lateinit var pendingDeepLinkHolder: PendingDeepLinkHolder

    internal var isSplashThemeResolved: Boolean = false
        private set

    val pendingDeepLink: StateFlow<PendingDeepLink?>
        get() = deepLinkHolder().pendingDeepLink

    fun consumePendingDeepLink(expected: PendingDeepLink? = null) {
        deepLinkHolder().consume(expected)
    }

    private fun deepLinkHolder(): PendingDeepLinkHolder {
        if (!::pendingDeepLinkHolder.isInitialized) {
            pendingDeepLinkHolder = PendingDeepLinkHolder()
        }
        return pendingDeepLinkHolder
    }

    private fun handleIncomingIntent(incomingIntent: Intent?) {
        parsePendingDeepLink(incomingIntent)?.let { deepLinkHolder().submit(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        isSplashThemeResolved = false
        splashScreen.setKeepOnScreenCondition { !isSplashThemeResolved }
        val initialThemeMode = MutableStateFlow(ThemeMode.SYSTEM)
        if (::userPrefsRepository.isInitialized) {
            lifecycleScope.launch {
                initialThemeMode.value = resolveInitialThemeMode(userPrefsRepository)
                isSplashThemeResolved = true
            }
        } else {
            isSplashThemeResolved = true
        }

        val launchedFromHistory = ((intent?.flags ?: 0) and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0
        if (savedInstanceState == null && !launchedFromHistory) {
            handleIncomingIntent(intent)
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            KeepScreenAwakeEffect(
                window = window,
                userPrefsRepository = userPrefsRepository,
                timerManager = timerManager,
                timeSource = timeSource
            )

            val initialMode by initialThemeMode.collectAsState()
            val themeModeFlow = remember(userPrefsRepository) {
                userPrefsRepository.userPreferencesFlow
                    .map { it.themeMode }
                    .distinctUntilChanged()
            }
            val mode by themeModeFlow.collectAsState(initial = initialMode)

            val dark = when (mode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // SystemBarStyle.auto only reads the system night mode, but the Theme setting can
            // override it, so the bar icons must follow [dark]. enableEdgeToEdge is safe to call
            // again and keeps a transparent nav bar without the platform contrast scrim.
            DisposableEffect(dark) {
                val barStyle = if (dark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
                onDispose {}
            }

            IronLogTheme(darkTheme = dark) {
                val navController = rememberNavController()
                IronLogScaffold(navController = navController)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        WorkoutTimerService.dismissFinishedNotification(this)
    }

    companion object {
        const val EXTRA_FOCUS_ACTIVE_WORKOUT = "EXTRA_FOCUS_ACTIVE_WORKOUT"
        const val EXTRA_SHORTCUT_TARGET = "EXTRA_SHORTCUT_TARGET"
    }
}

@Composable
private fun KeepScreenAwakeEffect(
    window: Window,
    userPrefsRepository: UserPreferencesRepository,
    timerManager: TimerManager,
    timeSource: TimeSource
) {
    val keepScreenAwakePref by remember(userPrefsRepository) {
        userPrefsRepository.userPreferencesFlow
            .map { it.keepScreenAwakeDuringWorkout }
            .distinctUntilChanged()
    }.collectAsState(initial = false)
    val sessionStart by remember(userPrefsRepository) {
        userPrefsRepository.getSessionStart()
    }.collectAsState(initial = null)
    val isTimerRunning by remember(timerManager) {
        timerManager.timerState
            .map { it.isRunning }
            .distinctUntilChanged()
    }.collectAsState(initial = false)
    val keepScreenAwake = shouldKeepScreenAwake(
        preferenceEnabled = keepScreenAwakePref,
        sessionStart = sessionStart,
        isTimerRunning = isTimerRunning,
        nowWallClockMs = timeSource.wallClockMs()
    )

    DisposableEffect(window, keepScreenAwake) {
        if (keepScreenAwake) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}
