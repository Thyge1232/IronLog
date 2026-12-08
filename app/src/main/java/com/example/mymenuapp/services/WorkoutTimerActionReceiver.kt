package com.example.mymenuapp.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.mymenuapp.domain.TimerManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** Handles +30s / Skip rest notification actions without launching a background service. */
@AndroidEntryPoint
class WorkoutTimerActionReceiver : BroadcastReceiver() {

    @Inject
    lateinit var timerManager: TimerManager

    override fun onReceive(context: Context, intent: Intent?) {
        if (!::timerManager.isInitialized) return
        when (intent?.action) {
            ACTION_ADD_30S -> timerManager.addTime(ADD_30_SECONDS)
            ACTION_SKIP -> timerManager.stopTimer()
        }
    }

    companion object {
        const val ACTION_ADD_30S = "ACTION_ADD_30S"
        const val ACTION_SKIP = "ACTION_SKIP"
    }
}
