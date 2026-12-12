package com.example.mymenuapp.ui.screens.settings

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.health.HealthConnectAvailability
import com.example.mymenuapp.data.health.HealthConnectSyncManager
import com.example.mymenuapp.data.repository.ThemeMode
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.TimeSource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Named

/** Snapshot of all settings shown on SettingsScreen. */
data class SettingsUiState(
    val restTimerSeconds: Int = 180,
    val isTimerSoundEnabled: Boolean = true,
    val isTimerBeepEnabled: Boolean = false,
    val isTimerVibrateEnabled: Boolean = true,
    val keepScreenAwakeDuringWorkout: Boolean = false,
    val plate25KgEnabled: Boolean = false,
    val plate125KgEnabled: Boolean = true,
    val postPeakStraightSetsDropPct: Int = 10,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Epoch millis when the last JSON backup succeeded, or null if never (B2). */
    val lastBackupAt: Long? = null,
    val areTimerNotificationsEnabled: Boolean = true,
    val askedNotificationPermission: Boolean = false,
    val healthConnectAvailability: HealthConnectAvailability = HealthConnectAvailability.AVAILABLE_FRAMEWORK
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPrefsRepository: UserPreferencesRepository,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher,
    private val timeSource: TimeSource = object : TimeSource {
        override fun elapsedRealtimeMs(): Long = 0L
        override fun wallClockMs(): Long = System.currentTimeMillis()
    },
    private val healthConnectSyncManager: HealthConnectSyncManager? = null
) : ViewModel() {

    private val _timerNotificationsEnabled = MutableStateFlow(true)
    private val _healthConnectAvailability = MutableStateFlow(
        healthConnectSyncManager?.checkAvailability() ?: HealthConnectAvailability.UNAVAILABLE
    )

    fun nowMillis(): Long = timeSource.wallClockMs()

    val uiState: StateFlow<SettingsUiState> = combine(
        userPrefsRepository.userPreferencesFlow,
        userPrefsRepository.lastBackupAt,
        userPrefsRepository.askedNotificationPermission,
        _timerNotificationsEnabled,
        _healthConnectAvailability
    ) { prefs, lastBackup, askedPermission, notificationsEnabled, healthConnectAvailability ->
        SettingsUiState(
            restTimerSeconds = prefs.restTimerSeconds,
            isTimerSoundEnabled = prefs.isTimerSoundEnabled,
            isTimerBeepEnabled = prefs.isTimerBeepEnabled,
            isTimerVibrateEnabled = prefs.isTimerVibrateEnabled,
            keepScreenAwakeDuringWorkout = prefs.keepScreenAwakeDuringWorkout,
            plate25KgEnabled = prefs.plate25KgEnabled,
            plate125KgEnabled = prefs.plate125KgEnabled,
            postPeakStraightSetsDropPct = prefs.postPeakStraightSetsDropPct,
            themeMode = prefs.themeMode,
            lastBackupAt = lastBackup,
            areTimerNotificationsEnabled = notificationsEnabled,
            askedNotificationPermission = askedPermission,
            healthConnectAvailability = healthConnectAvailability
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun setRestTimerSeconds(seconds: Int) = viewModelScope.launch {
        withContext(ioDispatcher) { userPrefsRepository.setRestTimerSeconds(seconds) }
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        withContext(ioDispatcher) { userPrefsRepository.setThemeMode(mode) }
    }

    fun setTimerSoundEnabled(enabled: Boolean) = viewModelScope.launch {
        withContext(ioDispatcher) { userPrefsRepository.setTimerSoundEnabled(enabled) }
    }

    fun setTimerBeepEnabled(enabled: Boolean) = viewModelScope.launch {
        withContext(ioDispatcher) { userPrefsRepository.setTimerBeepEnabled(enabled) }
    }

    fun setTimerVibrateEnabled(enabled: Boolean) = viewModelScope.launch {
        withContext(ioDispatcher) { userPrefsRepository.setTimerVibrateEnabled(enabled) }
    }

    fun setKeepScreenAwakeDuringWorkout(enabled: Boolean) = viewModelScope.launch {
        withContext(ioDispatcher) { userPrefsRepository.setKeepScreenAwakeDuringWorkout(enabled) }
    }

    fun setPlate25KgEnabled(enabled: Boolean) = viewModelScope.launch {
        withContext(ioDispatcher) { userPrefsRepository.setPlate25KgEnabled(enabled) }
    }

    fun setPlate125KgEnabled(enabled: Boolean) = viewModelScope.launch {
        withContext(ioDispatcher) { userPrefsRepository.setPlate125KgEnabled(enabled) }
    }

    fun setPostPeakStraightSetsDropPct(pct: Int) = viewModelScope.launch {
        withContext(ioDispatcher) { userPrefsRepository.setPostPeakStraightSetsDropPct(pct) }
    }

    fun updateTimerNotificationsEnabled(enabled: Boolean) {
        _timerNotificationsEnabled.value = enabled
    }

    fun markNotificationPermissionAsked() = viewModelScope.launch {
        withContext(ioDispatcher) { userPrefsRepository.setAskedNotificationPermission(true) }
    }

    fun refreshHealthConnectAvailability() {
        healthConnectSyncManager?.let {
            _healthConnectAvailability.value = it.checkAvailability()
        }
    }

    fun buildHealthConnectPermissionsIntent(): Intent? =
        healthConnectSyncManager?.buildPermissionsSettingsIntent(_healthConnectAvailability.value)
}
