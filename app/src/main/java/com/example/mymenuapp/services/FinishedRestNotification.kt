package com.example.mymenuapp.services

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Keeps the finished rest notification for [lingerMs], unless a new timer starts meanwhile. */
internal class FinishedRestNotification(
    private val scope: CoroutineScope,
    private val lingerMs: Long,
    private val isRunning: () -> Boolean,
    private val awaitBeforeTeardown: suspend () -> Unit = {},
    private val tearDown: () -> Unit,
) {
    private val lock = Any()
    private var generation = 0L
    private var teardownJob: Job? = null

    fun onFinished() {
        synchronized(lock) {
            teardownJob?.cancel()
            val attempt = ++generation
            teardownJob = scope.launch {
                delay(lingerMs)
                awaitBeforeTeardown()
                synchronized(lock) {
                    if (attempt == generation && !isRunning()) tearDown()
                }
            }
        }
    }

    fun onRestarted() {
        synchronized(lock) {
            generation++
            teardownJob?.cancel()
            teardownJob = null
        }
    }
}
