package com.example.mymenuapp.domain

import com.example.mymenuapp.data.repository.UserPreferencesRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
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
import javax.inject.Named
import javax.inject.Singleton

data class TimerState(
    val isRunning: Boolean = false,
    val secondsRemaining: Int = 0
)

@Singleton
class TimerManager @Inject constructor(
    private val userPrefsRepository: UserPreferencesRepository,
    private val timeSource: TimeSource,
    @Named("io_dispatcher") ioDispatcher: CoroutineDispatcher,
) {
    private val scope = CoroutineScope(ioDispatcher + SupervisorJob())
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
            // The stored deadline is WALL-CLOCK (see saveTimerDeadline calls below), so it
            // survives a reboot. Convert it back to an elapsed-realtime deadline for the
            // countdown itself, which must not be affected if the user changes the system
            // clock mid-rest. Persisting elapsed-realtime directly would be wrong: it
            // resets to zero on reboot, so a stored value would then read as hours away.
            val savedWallClockDeadline = userPrefsRepository.getTimerDeadline().first()
            if (savedWallClockDeadline != null && savedWallClockDeadline > timeSource.wallClockMs()) {
                val remainingMs = savedWallClockDeadline - timeSource.wallClockMs()
                val remainingSeconds = (remainingMs / 1000L).toInt().coerceAtLeast(0)
                deadlineElapsedMs.set(timeSource.elapsedRealtimeMs() + remainingMs)
                _timerState.value = TimerState(isRunning = true, secondsRemaining = remainingSeconds)
            } else if (savedWallClockDeadline != null) {
                userPrefsRepository.clearTimerDeadline()
            }
        }
    }

    fun startTimer(seconds: Int) {
        deadlineElapsedMs.set(timeSource.elapsedRealtimeMs() + seconds * 1000L)
        _timerState.value = TimerState(isRunning = true, secondsRemaining = seconds)
        val wallClockDeadline = timeSource.wallClockMs() + seconds * 1000L
        scope.launch {
            userPrefsRepository.saveTimerDeadline(wallClockDeadline)
        }
    }

    fun tick() {
        if (!_timerState.value.isRunning) return
        val remaining = ((deadlineElapsedMs.get() - timeSource.elapsedRealtimeMs()) / 1000L)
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
        val newRemaining = ((deadlineElapsedMs.get() - timeSource.elapsedRealtimeMs()) / 1000L)
            .toInt()
            .coerceAtLeast(0)
        _timerState.value = _timerState.value.copy(
            secondsRemaining = newRemaining,
            isRunning = true
        )
        // Persist as wall-clock, matching startTimer — never the raw elapsed-realtime deadline.
        val wallClockDeadline = timeSource.wallClockMs() + newRemaining * 1000L
        scope.launch {
            userPrefsRepository.saveTimerDeadline(wallClockDeadline)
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