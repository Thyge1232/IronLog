package com.example.mymenuapp.domain

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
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

    // Bug 18 FIX: Channel garanterer levering selv hvis collector er suspenderet
    // da tryEmit på SharedFlow(extraBufferCapacity=1) kan droppe event ved slow subscriber
    private val _onTimerFinished = Channel<Unit>(Channel.BUFFERED)
    val onTimerFinished = _onTimerFinished.receiveAsFlow()

    fun startTimer(seconds: Int) {
        _timerState.value = TimerState(isRunning = true, secondsRemaining = seconds)
    }

    fun tick() {
        val current = _timerState.value.secondsRemaining
        if (current > 1) {
            _timerState.value = _timerState.value.copy(secondsRemaining = current - 1)
        } else if (current == 1) {
            stopTimer()
            _onTimerFinished.trySend(Unit)
        } else {
            stopTimer()
        }
    }

    fun skipTimer() {
        stopTimer()
    }

    fun addTime(seconds: Int) {
        val current = _timerState.value.secondsRemaining
        _timerState.value = _timerState.value.copy(secondsRemaining = current + seconds)
    }

    fun stopTimer() {
        _timerState.value = TimerState(isRunning = false, secondsRemaining = 0)
    }
}