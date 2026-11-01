package com.example.mymenuapp.domain

import com.example.mymenuapp.data.repository.UserPreferencesRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

data class TimerState(
    val isRunning: Boolean = false,
    val secondsRemaining: Int = 0,
    val totalSeconds: Int = 0
)

@Singleton
class TimerManager @Inject constructor(
    private val userPrefsRepository: UserPreferencesRepository,
    private val timeSource: TimeSource,
    @Named("io_dispatcher") ioDispatcher: CoroutineDispatcher,
) {
    private val scope = CoroutineScope(ioDispatcher + SupervisorJob())
    // Written from the main thread (start/stop) and the tick loop's io thread; volatile so a
    // cancel can never act on a stale reference and leave a second loop alive.
    @Volatile
    private var tickJob: Job? = null
    // All timer-state transitions take this lock. The generation is bumped last inside it, so a
    // tick that reads a new generation also sees the matching deadline and running state.
    private val stateLock = Any()
    private val timerGeneration = AtomicLong(0L)
    private val _timerState = MutableStateFlow(TimerState())
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()
    val deadline: Long get() = deadlineElapsedMs.get()
    /** Millisekunder til deadline via TimeSource (kan være negativ efter udløb); læses pr. frame af UI. */
    fun remainingMs(): Long = deadlineElapsedMs.get() - timeSource.elapsedRealtimeMs()
    // SharedFlow, not a Channel: receiveAsFlow() is fan-out, so with both the service (audio
    // ducking) and the log screen (haptic) collecting, each finished timer reached only one of
    // them. replay stays 0 — a replayed event would re-buzz on every recomposition.
    private val _onTimerFinished = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val onTimerFinished: SharedFlow<Unit> = _onTimerFinished.asSharedFlow()

    @Deprecated("No-op. WorkoutCalendarScreen lifecycle observer will be cleaned up.")
    fun setScreenMounted(mounted: Boolean) { /* no-op */ }

    @Deprecated("No-op. WorkoutCalendarScreen lifecycle observer will be cleaned up.")
    fun setActivityVisible(visible: Boolean) { /* no-op */ }

    private val deadlineElapsedMs = AtomicLong(0L)

    /** True when the last rest ran past its deadline instead of being stopped or skipped. */
    fun hasExpired(): Boolean =
        deadlineElapsedMs.get() != 0L && deadlineElapsedMs.get() <= timeSource.elapsedRealtimeMs()

    init {
        scope.launch {
            // Stored deadline is wall-clock (survives reboot); the countdown reruns on elapsed
            // realtime so a system clock change mid-rest cannot move it.
            val savedWallClockDeadline = userPrefsRepository.getTimerDeadline().first()
            if (savedWallClockDeadline != null && savedWallClockDeadline > timeSource.wallClockMs()) {
                val remainingMs = savedWallClockDeadline - timeSource.wallClockMs()
                val remainingSeconds = ((remainingMs + 999L) / 1000L).toInt().coerceAtLeast(0)
                synchronized(stateLock) {
                    deadlineElapsedMs.set(timeSource.elapsedRealtimeMs() + remainingMs)
                    _timerState.value = TimerState(
                        isRunning = true,
                        secondsRemaining = remainingSeconds,
                        totalSeconds = remainingSeconds
                    )
                    timerGeneration.incrementAndGet()
                    startTicking()
                }
            } else if (savedWallClockDeadline != null) {
                userPrefsRepository.clearTimerDeadline()
            }
        }
    }

    fun startTimer(seconds: Int) {
        val deadline = timeSource.elapsedRealtimeMs() + seconds * 1000L
        synchronized(stateLock) {
            deadlineElapsedMs.set(deadline)
            _timerState.value = TimerState(
                isRunning = true,
                secondsRemaining = seconds,
                totalSeconds = seconds
            )
            timerGeneration.incrementAndGet()
            startTicking()
        }
        val wallClockDeadline = timeSource.wallClockMs() + seconds * 1000L
        scope.launch {
            userPrefsRepository.saveTimerDeadline(wallClockDeadline)
        }
    }

    fun tick() {
        val generation = timerGeneration.get()
        if (!_timerState.value.isRunning) return
        val remainingMs = deadlineElapsedMs.get() - timeSource.elapsedRealtimeMs()
        val remaining = ((remainingMs + 999L) / 1000L)
            .toInt()
            .coerceAtLeast(0)
        if (remaining > 0) {
            synchronized(stateLock) {
                if (timerGeneration.get() != generation) return
                _timerState.value = _timerState.value.copy(secondsRemaining = remaining)
            }
        } else if (stopTimerIfCurrent(generation)) {
            _onTimerFinished.tryEmit(Unit)
        }
    }

    fun addTime(seconds: Int) {
        val newRemaining = synchronized(stateLock) {
            val now = timeSource.elapsedRealtimeMs()
            // Never add to a deadline that already passed: "+30s" after expiry is a full 30s from now.
            val newDeadline = maxOf(now, deadlineElapsedMs.get()) + seconds * 1000L
            val remaining = ((newDeadline - now + 999L) / 1000L).toInt().coerceAtLeast(0)
            val total = if (_timerState.value.isRunning) {
                _timerState.value.totalSeconds + seconds
            } else {
                seconds
            }
            deadlineElapsedMs.set(newDeadline)
            _timerState.value = _timerState.value.copy(
                secondsRemaining = remaining,
                totalSeconds = total,
                isRunning = true
            )
            timerGeneration.incrementAndGet()
            startTicking()
            remaining
        }
        // Persist as wall-clock, matching startTimer — never the raw elapsed-realtime deadline.
        val wallClockDeadline = timeSource.wallClockMs() + newRemaining * 1000L
        scope.launch {
            userPrefsRepository.saveTimerDeadline(wallClockDeadline)
        }
    }

    fun stopTimer() {
        synchronized(stateLock) {
            timerGeneration.incrementAndGet()
            cancelTick()
            _timerState.value = TimerState(isRunning = false, secondsRemaining = 0, totalSeconds = 0)
        }
        clearPersistedDeadline()
    }

    fun skipTimer() = stopTimer()

    private fun startTicking() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (isActive && _timerState.value.isRunning) {
                delay(TICK_INTERVAL_MS)
                tick()
            }
        }
    }

    // An expired tick may only stop the attempt it measured; a newer timer or a +30s keeps running.
    private fun stopTimerIfCurrent(generation: Long): Boolean {
        synchronized(stateLock) {
            if (timerGeneration.get() != generation) return false
            timerGeneration.incrementAndGet()
            cancelTick()
            _timerState.value = TimerState(isRunning = false, secondsRemaining = 0, totalSeconds = 0)
        }
        clearPersistedDeadline()
        return true
    }

    private fun cancelTick() {
        tickJob?.cancel()
        tickJob = null
    }

    private fun clearPersistedDeadline() {
        scope.launch {
            userPrefsRepository.clearTimerDeadline()
        }
    }

    private companion object {
        const val TICK_INTERVAL_MS = 1000L
    }
}
