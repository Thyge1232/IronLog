package com.example.mymenuapp.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class TimerState(
    val isRunning: Boolean = false,
    val secondsRemaining: Int = 0
)

// FASE 2.3: Implementerer ITimerManager — gør det muligt at mocke i unit tests
@Singleton
class TimerManager @Inject constructor() : ITimerManager {

    private val _timerState = MutableStateFlow(TimerState())
    override val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    override fun setTime(seconds: Int) {
        _timerState.value = TimerState(isRunning = true, secondsRemaining = seconds)
    }

    override fun tick() {
        val current = _timerState.value.secondsRemaining
        if (current > 0) {
            _timerState.value = _timerState.value.copy(secondsRemaining = current - 1)
        } else {
            stopTimer()
        }
    }

    override fun addTime(seconds: Int) {
        val current = _timerState.value.secondsRemaining
        _timerState.value = _timerState.value.copy(secondsRemaining = current + seconds)
    }

    override fun stopTimer() {
        _timerState.value = TimerState(isRunning = false, secondsRemaining = 0)
    }
}