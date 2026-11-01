package com.example.mymenuapp.nav

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.TimerManager
import com.example.mymenuapp.services.WorkoutTimerService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Giver rammen adgang til den fælles hviletimer på faner uden for passet (#93.1). */
@HiltViewModel
class ScaffoldTimerViewModel @Inject constructor(
    val timerManager: TimerManager,
    private val userPrefsRepository: UserPreferencesRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {
    val restSeconds: Flow<Int> = userPrefsRepository.userPreferencesFlow
        .map { it.restTimerSeconds }
        .distinctUntilChanged()

    val askedNotificationPermission: Flow<Boolean> = userPrefsRepository.askedNotificationPermission

    fun setAskedNotificationPermission(asked: Boolean) {
        viewModelScope.launch {
            userPrefsRepository.setAskedNotificationPermission(asked)
        }
    }

    fun selectRestPreset(seconds: Int) {
        viewModelScope.launch {
            userPrefsRepository.setRestTimerSeconds(seconds)
        }
        timerManager.startTimer(seconds)
        runCatching {
            val intent = Intent(context, WorkoutTimerService::class.java).apply {
                action = "ACTION_START"
                putExtra("SECONDS", seconds)
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }

    fun skipTimer() {
        timerManager.skipTimer()
        runCatching {
            context.stopService(Intent(context, WorkoutTimerService::class.java))
        }
    }
}
