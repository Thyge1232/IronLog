package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/** K-A-1: to hurtige sletninger må ikke stå i kø bag hinandens 4-sekunders visning. */
class SnackbarReplaceTest {

    @Test
    fun `a second snackbar replaces the first instead of queueing behind it`() = runTest {
        val host = SnackbarHostState()
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val results = mutableListOf<SnackbarResult>()

        val first = launch(dispatcher) {
            results += host.showReplacing("Bench Press deleted", actionLabel = "Undo")
        }
        runCurrent()
        assertEquals("Bench Press deleted", host.currentSnackbarData?.visuals?.message)

        val second = launch(dispatcher) {
            results += host.showReplacing("Squat deleted", actionLabel = "Undo")
        }
        runCurrent()

        assertEquals(listOf(SnackbarResult.Dismissed), results)
        assertEquals("Squat deleted", host.currentSnackbarData?.visuals?.message)
        assertNotNull(host.currentSnackbarData)

        first.cancel()
        second.cancel()
    }
}
