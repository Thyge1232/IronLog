package com.example.mymenuapp.domain

import app.cash.turbine.test
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UndoActionDispatcherTest {

    @Test
    fun `postUndo emits request and performUndo executes action idempotently`() = runTest {
        val dispatcher = UndoActionDispatcher(StandardTestDispatcher(testScheduler))
        var undoCalls = 0
        var dismissCalls = 0

        dispatcher.requests.test {
            val id = dispatcher.postUndo(
                message = "Exercise removed",
                onUndo = { undoCalls++ },
                onDismissed = { dismissCalls++ }
            )
            val request = awaitItem()
            assertEquals(id, request.actionId)
            assertEquals("Exercise removed", request.message)
            assertEquals("Undo", request.actionLabel)

            dispatcher.performUndo(id)?.join()
            advanceUntilIdle()
            assertEquals(1, undoCalls)
            assertEquals(0, dismissCalls)
            assertEquals(0, dispatcher.pendingCount())

            // Andet kald (dobbelttryk eller dismiss efter undo) maa ikke koere igen.
            assertNull(dispatcher.performUndo(id))
            assertNull(dispatcher.dismiss(id))
            assertEquals(1, undoCalls)
            assertEquals(0, dismissCalls)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `dismiss runs cleanup under NonCancellable and failure isolates siblings`() = runTest {
        val dispatcher = UndoActionDispatcher(StandardTestDispatcher(testScheduler))
        var cleaned = false
        var secondRan = false

        val failingId = dispatcher.postUndo(
            message = "Fail",
            onUndo = { error("boom") }
        )
        val dismissId = dispatcher.postUndo(
            message = "Cleanup",
            onUndo = {},
            onDismissed = { cleaned = true }
        )

        dispatcher.performUndo(failingId)?.join()
        dispatcher.dismiss(dismissId)?.join()
        dispatcher.dispatch { secondRan = true }.join()
        advanceUntilIdle()

        assertEquals(true, cleaned)
        assertEquals(true, secondRan)
    }

    @Test
    fun `cancellation inside action does not break subsequent dispatches`() = runTest {
        val dispatcher = UndoActionDispatcher(StandardTestDispatcher(testScheduler))
        var afterCancelRan = false

        val cancelledId = dispatcher.postUndo(
            message = "Cancel",
            onUndo = { throw CancellationException("cancelled") }
        )
        dispatcher.performUndo(cancelledId)?.join()
        dispatcher.dispatch { afterCancelRan = true }.join()
        advanceUntilIdle()

        assertEquals(true, afterCancelRan)
    }
}
