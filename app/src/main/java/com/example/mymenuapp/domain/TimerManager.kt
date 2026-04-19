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

@Singleton
class TimerManager @Inject constructor() {

    private val _timerState = MutableStateFlow(TimerState())
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    /** Start timer med angivne sekunder (bruges af UI) */
    fun startTimer(seconds: Int) {
        _timerState.value = TimerState(isRunning = true, secondsRemaining = seconds)
    }

    /** Sæt timer state (bruges internt eller fra service) */
    fun setTime(seconds: Int) {
        _timerState.value = TimerState(isRunning = true, secondsRemaining = seconds)
    }

    /** Kald fra service hvert sekund */
    fun tick() {
        val current = _timerState.value.secondsRemaining
        if (current > 0) {
            _timerState.value = _timerState.value.copy(secondsRemaining = current - 1)
        } else {
            stopTimer()
        }
    }

    fun addTime(seconds: Int) {
        val current = _timerState.value.secondsRemaining
        _timerState.value = _timerState.value.copy(secondsRemaining = current + seconds)
    }

    fun stopTimer() {
        _timerState.value = TimerState(isRunning = false, secondsRemaining = 0)
    }

    fun skipTimer() {
        stopTimer()
    }
}