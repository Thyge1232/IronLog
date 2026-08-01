package com.example.mymenuapp.domain

import android.os.SystemClock
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

data class TimerState(
    val isRunning: Boolean = false,
    val secondsRemaining: Int = 0
)

@Singleton
class TimerManager @Inject constructor(
    private val userPrefsRepository: UserPreferencesRepository
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val _timerState = MutableStateFlow(TimerState())
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()
    val deadline: Long get() = deadlineElapsedMs.get()
    private val _onTimerFinished = Channel<Unit>(Channel.BUFFERED)
    val onTimerFinished = _onTimerFinished.receiveAsFlow()

    private val _screenMounted = MutableStateFlow(false)
    private val _activityVisible = MutableStateFlow(false)
    val appInForeground: StateFlow<Boolean> =
        combine(_screenMounted, _activityVisible) { mounted, visible -> mounted && visible }
            .stateIn(scope, SharingStarted.Eagerly, false)
    fun setScreenMounted(mounted: Boolean) { _screenMounted.value = mounted }
    fun setActivityVisible(visible: Boolean) { _activityVisible.value = visible }
    private val deadlineElapsedMs = AtomicLong(0L)

    init {
        scope.launch {
            val savedDeadline = userPrefsRepository.getTimerDeadline().first()
            if (savedDeadline != null && savedDeadline > System.currentTimeMillis()) {
                val remainingMs = savedDeadline - System.currentTimeMillis()
                val remainingSeconds = (remainingMs / 1000L).toInt().coerceAtLeast(0)

                val realtimeDeadline = SystemClock.elapsedRealtime() + remainingMs
                deadlineElapsedMs.set(realtimeDeadline)
                _timerState.value = TimerState(isRunning = true, secondsRemaining = remainingSeconds)
            } else if (savedDeadline != null) {
                userPrefsRepository.clearTimerDeadline()
            }
        }
    }

    fun startTimer(seconds: Int) {
        val newRealtimeDeadline = SystemClock.elapsedRealtime() + seconds * 1000L
        deadlineElapsedMs.set(newRealtimeDeadline)
        _timerState.value = TimerState(isRunning = true, secondsRemaining = seconds)

        val wallClockDeadline = System.currentTimeMillis() + seconds * 1000L
        scope.launch {
            userPrefsRepository.saveTimerDeadline(wallClockDeadline)
        }
    }

    fun tick() {
        if (!_timerState.value.isRunning) return
        val remaining = ((deadlineElapsedMs.get() - SystemClock.elapsedRealtime()) / 1000L)
            .toInt()
            .coerceAtLeast(0)
        if (remaining > 0) {
            _timerState.value = _timerState.value.copy(secondsRemaining = remaining)
        } else {
            stopTimer()
            _onTimerFinished.trySend(Unit)
        }
    }

    fun addTime(seconds: Int) {
        deadlineElapsedMs.addAndGet(seconds * 1000L)
        val newRemaining = ((deadlineElapsedMs.get() - SystemClock.elapsedRealtime()) / 1000L)
            .toInt()
            .coerceAtLeast(0)
        _timerState.value = _timerState.value.copy(
            secondsRemaining = newRemaining,
            isRunning = true
        )

        val newWallClockDeadline = System.currentTimeMillis() + newRemaining * 1000L
        scope.launch {
            userPrefsRepository.saveTimerDeadline(newWallClockDeadline)
        }
    }

    fun stopTimer() {
        _timerState.value = TimerState(isRunning = false, secondsRemaining = 0)
        scope.launch {
            userPrefsRepository.clearTimerDeadline()
        }
    }

    fun skipTimer() = stopTimer()
}