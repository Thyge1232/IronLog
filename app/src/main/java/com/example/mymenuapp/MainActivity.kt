package com.example.mymenuapp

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
import androidx.navigation.compose.rememberNavController
import com.example.mymenuapp.data.repository.ThemeMode
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.TimerManager
import com.example.mymenuapp.nav.IronLogScaffold
import com.example.mymenuapp.ui.theme.IronLogTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

private const val SESSION_AWAKE_MAX_AGE_MS = 6 * 60 * 60 * 1000L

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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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

            // AC10: read here so IronLogTheme stays a pure function of its argument,
            // keeping @Preview and screenshot tests able to pick a scheme; SYSTEM
            // avoids a flash before DataStore answers.
            val themeModeFlow = remember(userPrefsRepository) {
                userPrefsRepository.userPreferencesFlow
                    .map { it.themeMode }
                    .distinctUntilChanged()
            }
            val mode by themeModeFlow.collectAsState(initial = ThemeMode.SYSTEM)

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
