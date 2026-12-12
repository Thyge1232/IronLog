package com.example.mymenuapp.domain

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

/** Letvægts snackbar-ordre uden ViewModel-reference til tværfane-undo (QA2-01). */
data class UndoSnackbarRequest(
    val actionId: Long,
    val message: String,
    val actionLabel: String = "Undo"
)

/** Afvikler tværfane-undo og dismiss-oprydning i eget SupervisorJob-scope uafhængigt af skærmens levetid. */
@Singleton
class UndoActionDispatcher @Inject constructor(
    @Named("io_dispatcher") ioDispatcher: CoroutineDispatcher
) {
    private data class PendingAction(
        val onUndo: suspend () -> Unit,
        val onDismissed: (suspend () -> Unit)?
    )

    private val scope = CoroutineScope(ioDispatcher + SupervisorJob())
    private val nextId = AtomicLong(1L)
    private val pending = ConcurrentHashMap<Long, PendingAction>()

    private val _requests = MutableSharedFlow<UndoSnackbarRequest>(
        extraBufferCapacity = 16,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val requests: SharedFlow<UndoSnackbarRequest> = _requests.asSharedFlow()

    fun postUndo(
        message: String,
        actionLabel: String = "Undo",
        onUndo: suspend () -> Unit,
        onDismissed: (suspend () -> Unit)? = null
    ): Long {
        val id = nextId.getAndIncrement()
        pending[id] = PendingAction(onUndo = onUndo, onDismissed = onDismissed)
        _requests.tryEmit(UndoSnackbarRequest(actionId = id, message = message, actionLabel = actionLabel))
        return id
    }

    fun performUndo(actionId: Long): Job? {
        val action = pending.remove(actionId) ?: return null
        return launchSafely { action.onUndo() }
    }

    fun dismiss(actionId: Long): Job? {
        val onDismissed = pending.remove(actionId)?.onDismissed ?: return null
        return launchSafely {
            withContext(NonCancellable) { onDismissed() }
        }
    }

    fun dispatch(block: suspend () -> Unit): Job = launchSafely(block)

    fun pendingCount(): Int = pending.size

    private fun launchSafely(block: suspend () -> Unit): Job =
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                // SupervisorJob isolerer fejl mellem handlinger; fejl i én undo må ikke vælte appen.
            }
        }
}
