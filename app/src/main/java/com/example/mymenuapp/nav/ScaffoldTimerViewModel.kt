package com.example.mymenuapp.nav

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mymenuapp.PendingDeepLinkHolder
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.TimerManager
import com.example.mymenuapp.domain.UndoActionDispatcher
import com.example.mymenuapp.services.WorkoutTimerService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Giver rammen adgang til den fælles hviletimer, tværfane-undo og deep links (#93.1 / AP-06 / AP-24). */
@HiltViewModel
class ScaffoldTimerViewModel @Inject constructor(
    val timerManager: TimerManager,
    private val userPrefsRepository: UserPreferencesRepository,
    @ApplicationContext private val context: Context,
    val undoActionDispatcher: UndoActionDispatcher,
    val pendingDeepLinkHolder: PendingDeepLinkHolder
) : ViewModel() {
    val restSeconds: Flow<Int> = userPrefsRepository.userPreferencesFlow
        .map { it.restTimerSeconds }
        .distinctUntilChanged()

    val askedNotificationPermission: Flow<Boolean> = userPrefsRepository.askedNotificationPermission

    private val _aiCoachDraft = MutableStateFlow<String?>(null)
    val aiCoachDraft: StateFlow<String?> = _aiCoachDraft.asStateFlow()

    fun setAskedNotificationPermission(asked: Boolean) {
        viewModelScope.launch {
            userPrefsRepository.setAskedNotificationPermission(asked)
        }
    }

    /** Starter ét nedtælling; den gemte standardhvile bliver i Settings (LOGIC-007). */
    fun selectRestPreset(seconds: Int) {
        timerManager.startTimer(seconds)
        runCatching {
            val intent = Intent(context, WorkoutTimerService::class.java).apply {
                action = WorkoutTimerService.ACTION_START
                putExtra("SECONDS", seconds)
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }

    fun adjustTimer(deltaSeconds: Int) {
        if (deltaSeconds == 0 || !timerManager.timerState.value.isRunning) return
        if (deltaSeconds > 0) {
            timerManager.addTime(deltaSeconds)
        } else {
            val target = timerManager.timerState.value.secondsRemaining + deltaSeconds
            if (target <= 0) {
                skipTimer()
            } else {
                timerManager.startTimer(target)
                ensureForegroundServiceRunning()
            }
        }
    }

    fun ensureForegroundServiceRunning() {
        if (!timerManager.timerState.value.isRunning) return
        runCatching {
            val intent = Intent(context, WorkoutTimerService::class.java).apply {
                action = WorkoutTimerService.ACTION_START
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

    fun saveAiCoachDraft(text: String) {
        _aiCoachDraft.value = text
    }

    fun consumeAiCoachDraft(): String? = _aiCoachDraft.value.also { _aiCoachDraft.value = null }
}
