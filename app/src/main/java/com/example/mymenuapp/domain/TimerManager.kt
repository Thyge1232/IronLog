package com.example.mymenuapp.domain

import android.os.SystemClock
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton

data class TimerState(
    val isRunning: Boolean = false,
    val secondsRemaining: Int = 0
)

@Singleton
class TimerManager @Inject constructor() {
    private val _timerState = MutableStateFlow(TimerState())
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    val deadline: Long get() = deadlineElapsedMs.get()

    private val _onTimerFinished = Channel<Unit>(Channel.BUFFERED)
    val onTimerFinished = _onTimerFinished.receiveAsFlow()

    private val deadlineElapsedMs = AtomicLong(0L)

    fun startTimer(seconds: Int) {
        deadlineElapsedMs.set(SystemClock.elapsedRealtime() + seconds * 1000L)
        _timerState.value = TimerState(isRunning = true, secondsRemaining = seconds)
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
    }

    fun stopTimer() {
        _timerState.value = TimerState(isRunning = false, secondsRemaining = 0)
    }

    fun skipTimer() = stopTimer()
}