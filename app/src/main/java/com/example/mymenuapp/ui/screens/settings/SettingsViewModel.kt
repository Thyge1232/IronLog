package com.example.mymenuapp.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.repository.ThemeMode
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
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
    val themeMode: ThemeMode = ThemeMode.SYSTEM
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPrefsRepository: UserPreferencesRepository,
    @Named("io_dispatcher") private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = userPrefsRepository.userPreferencesFlow.map { prefs ->
        SettingsUiState(
            restTimerSeconds = prefs.restTimerSeconds,
            isTimerSoundEnabled = prefs.isTimerSoundEnabled,
            themeMode = prefs.themeMode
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
}
