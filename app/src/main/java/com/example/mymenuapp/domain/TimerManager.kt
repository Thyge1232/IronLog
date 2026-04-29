package com.example.mymenuapp.domain

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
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

    private val _onTimerFinished = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val onTimerFinished = _onTimerFinished.asSharedFlow()

    /** Start timer og opdater state øjeblikkeligt (0ms UI latency) */
    fun startTimer(seconds: Int) {
        _timerState.value = TimerState(isRunning = true, secondsRemaining = seconds)
    }

    /** Præcis tick-logik: trigger event præcis ved 0 */
    fun tick() {
        val current = _timerState.value.secondsRemaining
        if (current > 1) {
            _timerState.value = _timerState.value.copy(secondsRemaining = current - 1)
        } else if (current == 1) {
            // Naturlig afslutning
            stopTimer()
            _onTimerFinished.tryEmit(Unit)
        }
    }
    /** Alias til stopTimer for at matche UI intent */
    fun skipTimer() {
        stopTimer()
    }

    fun addTime(seconds: Int) {
        val current = _timerState.value.secondsRemaining
        _timerState.value = _timerState.value.copy(secondsRemaining = current + seconds)
    }

    /** Stopper timeren uden at trigge finish-event (bruges til Skip) */
    fun stopTimer() {
        _timerState.value = TimerState(isRunning = false, secondsRemaining = 0)
    }
}