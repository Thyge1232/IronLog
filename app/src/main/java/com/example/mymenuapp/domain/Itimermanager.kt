package com.example.mymenuapp.domain

import kotlinx.coroutines.flow.StateFlow

interface ITimerManager {
    val timerState: StateFlow<TimerState>
    fun setTime(seconds: Int)
    fun tick()
    fun addTime(seconds: Int)
    fun stopTimer()
}