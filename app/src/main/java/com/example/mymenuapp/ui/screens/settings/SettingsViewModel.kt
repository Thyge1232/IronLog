package com.example.mymenuapp.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.repository.ThemeMode
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Named

/**
 * Everything the settings screen shows, in one snapshot.
 *
 * Smaller than it started. Barbell weight was cut because it did nothing (AC9), and the muscle
 * targets because they belong beside the volume numbers in the log rather than in a settings
 * list — which also took `MuscleGroupTargetRepository` and `TrainingProgramRepository` back out
 * of this ViewModel's constructor.
 */
data class SettingsUiState(
    val restTimerSeconds: Int = 180,
    val isTimerSoundEnabled: Boolean = true,
    val isTimerBeepEnabled: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /**
     * When the last JSON backup succeeded, or null for never.
     *
     * B2. Shown beside the Backup row rather than as a subtitle under it: a date is a value, and
     * a label plus its value is a row (rule 26). "Never" is the case the line exists for.
     */
    val lastBackupAt: Long? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPrefsRepository: UserPreferencesRepository,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        userPrefsRepository.userPreferencesFlow,
        userPrefsRepository.lastBackupAt
    ) { prefs, lastBackup ->
        SettingsUiState(
            restTimerSeconds = prefs.restTimerSeconds,
            isTimerSoundEnabled = prefs.isTimerSoundEnabled,
            isTimerBeepEnabled = prefs.isTimerBeepEnabled,
            themeMode = prefs.themeMode,
            lastBackupAt = lastBackup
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
}
