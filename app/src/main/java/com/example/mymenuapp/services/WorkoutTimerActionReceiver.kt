package com.example.mymenuapp.services

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.mymenuapp.domain.SetCompletionOutcome
import com.example.mymenuapp.domain.TimerManager
import com.example.mymenuapp.domain.WorkoutSetCompletionCoordinator
import com.example.mymenuapp.ui.widgets.NextWorkoutWidget
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Named
import kotlin.coroutines.cancellation.CancellationException

internal fun interface TimerForegroundServiceStarter {
    fun startForegroundService(context: Context, intent: Intent)
}

internal fun interface ReceiverPendingResult {
    fun finish()
}

/** Handles +30s / Skip rest / lock-screen Log Set notification actions. */
@AndroidEntryPoint
class WorkoutTimerActionReceiver : BroadcastReceiver() {

    @Inject
    lateinit var timerManager: TimerManager

    @Inject
    lateinit var setCompletionCoordinator: WorkoutSetCompletionCoordinator

    @Inject
    @Named("io_dispatcher")
    lateinit var ioDispatcher: CoroutineDispatcher

    internal var serviceStarter: TimerForegroundServiceStarter =
        TimerForegroundServiceStarter { ctx, serviceIntent ->
            ContextCompat.startForegroundService(ctx, serviceIntent)
        }

    internal var asyncResultStarter: () -> ReceiverPendingResult? = {
        goAsync()?.let { pending ->
            ReceiverPendingResult { pending.finish() }
        }
    }

    internal var actionTimeoutMs: Long = LOG_SET_TIMEOUT_MS

    internal var scopeProvider: (CoroutineDispatcher) -> CoroutineScope = { dispatcher ->
        CoroutineScope(dispatcher + SupervisorJob())
    }

    override fun onReceive(context: Context, intent: Intent?) {
        handleAction(context, intent)
    }

    internal fun handleAction(context: Context, intent: Intent?) {
        if (!::timerManager.isInitialized) return
        when (intent?.action) {
            ACTION_ADD_30S -> {
                val wasStopped = !timerManager.timerState.value.isRunning
                timerManager.addTime(ADD_30_SECONDS)
                if (wasStopped) {
                    context.getSystemService(NotificationManager::class.java)
                        ?.cancel(WorkoutTimerService.DONE_NOTIFICATION_ID)
                    val startIntent = Intent(context, WorkoutTimerService::class.java).apply {
                        action = WorkoutTimerService.ACTION_START
                    }
                    serviceStarter.startForegroundService(context, startIntent)
                }
            }
            ACTION_SKIP -> {
                timerManager.stopTimer()
                context.getSystemService(NotificationManager::class.java)
                    ?.cancel(WorkoutTimerService.DONE_NOTIFICATION_ID)
            }
            ACTION_LOG_SET -> {
                handleLogSet(context, intent)
            }
        }
    }

    internal fun handleLogSet(context: Context, intent: Intent): Job? {
        if (!::setCompletionCoordinator.isInitialized || !::ioDispatcher.isInitialized) return null
        val setId = intent.getLongExtra(EXTRA_SET_ID, 0L)
        if (setId <= 0L || !intent.hasExtra(EXTRA_WORKOUT_EPOCH_DAY)) return null
        val epochDay = intent.getLongExtra(EXTRA_WORKOUT_EPOCH_DAY, 0L)
        val pendingResult = asyncResultStarter()
        val date = LocalDate.ofEpochDay(epochDay)
        return scopeProvider(ioDispatcher).launch {
            try {
                withTimeout(actionTimeoutMs) {
                    when (val outcome = setCompletionCoordinator.completeSet(setId, date)) {
                        is SetCompletionOutcome.Completed -> {
                            context.getSystemService(NotificationManager::class.java)
                                ?.cancel(WorkoutTimerService.DONE_NOTIFICATION_ID)
                            if (outcome.shouldStartRestTimer && outcome.restTimerSeconds > 0) {
                                timerManager.startTimer(outcome.restTimerSeconds)
                                val next = outcome.nextIncompleteSet
                                val startIntent = Intent(context, WorkoutTimerService::class.java).apply {
                                    action = WorkoutTimerService.ACTION_START
                                    putExtra("SECONDS", outcome.restTimerSeconds)
                                    if (next != null) {
                                        next.exerciseName?.let { putExtra(WorkoutTimerService.EXTRA_EXERCISE, it) }
                                        putExtra(WorkoutTimerService.EXTRA_SET_NUMBER, next.set.setNumber)
                                        putExtra(WorkoutTimerService.EXTRA_IS_BACKOFF, next.isBackoffExercise)
                                        putExtra(WorkoutTimerService.EXTRA_WEIGHT_KG, next.effectiveWeightKg)
                                        putExtra(WorkoutTimerService.EXTRA_REPS, next.set.reps)
                                        next.set.rpe?.let { putExtra(WorkoutTimerService.EXTRA_RPE, it) }
                                        if (next.set.id > 0L) {
                                            putExtra(WorkoutTimerService.EXTRA_SET_ID, next.set.id)
                                        }
                                        putExtra(WorkoutTimerService.EXTRA_WORKOUT_EPOCH_DAY, epochDay)
                                        next.barWeightKg?.let { putExtra(WorkoutTimerService.EXTRA_BAR_WEIGHT_KG, it) }
                                    }
                                }
                                runCatching {
                                    serviceStarter.startForegroundService(context, startIntent)
                                }.onFailure {
                                    Log.w(TAG, "Starting timer service from lock-screen failed", it)
                                }
                            } else if (outcome.allSetsLogged) {
                                timerManager.stopTimer()
                                runCatching {
                                    context.stopService(Intent(context, WorkoutTimerService::class.java))
                                }.onFailure {
                                    Log.w(TAG, "Stopping timer service from lock-screen failed", it)
                                }
                            }
                            NextWorkoutWidget.requestUpdate(context)
                        }
                        is SetCompletionOutcome.AlreadyCompleted,
                        is SetCompletionOutcome.RejectedZeroWeight,
                        is SetCompletionOutcome.NotFound -> Unit
                    }
                }
            } catch (e: CancellationException) {
                if (e !is TimeoutCancellationException) throw e
                Log.w(TAG, "Lock-screen log set timed out", e)
            } catch (e: Exception) {
                Log.e(TAG, "Lock-screen log set failed", e)
            } finally {
                pendingResult?.finish()
            }
        }
    }

    companion object {
        private const val TAG = "WorkoutTimerActionRcv"
        private const val LOG_SET_TIMEOUT_MS = 8_000L
        const val ACTION_ADD_30S = "ACTION_ADD_30S"
        const val ACTION_SKIP = "ACTION_SKIP"
        const val ACTION_LOG_SET = "ACTION_LOG_SET"
        const val EXTRA_SET_ID = "EXTRA_SET_ID"
        const val EXTRA_WORKOUT_EPOCH_DAY = "EXTRA_WORKOUT_EPOCH_DAY"
    }
}
