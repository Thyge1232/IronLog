package com.example.mymenuapp.services

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.mymenuapp.domain.TimerManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

internal fun interface TimerForegroundServiceStarter {
    fun startForegroundService(context: Context, intent: Intent)
}

/** Handles +30s / Skip rest notification actions and restarts the timer FGS after expiry detach. */
@AndroidEntryPoint
class WorkoutTimerActionReceiver : BroadcastReceiver() {

    @Inject
    lateinit var timerManager: TimerManager

    internal var serviceStarter: TimerForegroundServiceStarter =
        TimerForegroundServiceStarter { ctx, serviceIntent ->
            ContextCompat.startForegroundService(ctx, serviceIntent)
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
        }
    }

    companion object {
        const val ACTION_ADD_30S = "ACTION_ADD_30S"
        const val ACTION_SKIP = "ACTION_SKIP"
    }
}
