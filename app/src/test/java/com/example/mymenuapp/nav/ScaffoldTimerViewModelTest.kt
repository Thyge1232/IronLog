package com.example.mymenuapp.nav

import android.content.Context
import com.example.mymenuapp.PendingDeepLinkHolder
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.TimerManager
import com.example.mymenuapp.domain.UndoActionDispatcher
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** LOGIC-007 / AP-06 / AP-07 / AP-24: timer, tværfane-undo og AI-kladde i rammens ViewModel. */
class ScaffoldTimerViewModelTest {

    private class FakeTimeSource : TimeSource {
        override fun elapsedRealtimeMs(): Long = 0L
        override fun wallClockMs(): Long = 1_700_000_000_000L
    }

    private val prefs = mockk<UserPreferencesRepository>()
    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        every { prefs.getTimerDeadline() } returns flowOf(null)
        every { prefs.getTimerTotalSeconds() } returns flowOf(null)
        every { prefs.getTimerNextSetSnapshot() } returns flowOf(null)
        every { prefs.userPreferencesFlow } returns emptyFlow()
        every { prefs.askedNotificationPermission } returns flowOf(false)
        coEvery { prefs.saveTimerDeadline(any()) } just Runs
        coEvery { prefs.clearTimerDeadline() } just Runs
        coEvery { prefs.saveTimerSession(any(), any()) } just Runs
        coEvery { prefs.clearTimerSession() } just Runs
        coEvery { prefs.saveTimerNextSetSnapshot(any()) } just Runs
        coEvery { prefs.clearTimerNextSetSnapshot() } just Runs
        coEvery { prefs.setRestTimerSeconds(any()) } just Runs
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(manager: TimerManager): ScaffoldTimerViewModel =
        ScaffoldTimerViewModel(
            timerManager = manager,
            userPrefsRepository = prefs,
            context = mockk<Context>(relaxed = true),
            undoActionDispatcher = UndoActionDispatcher(dispatcher),
            pendingDeepLinkHolder = PendingDeepLinkHolder()
        )

    @Test
    fun `preset paa en anden fane starter kun nedtaellingen`() = runTest {
        val manager = TimerManager(prefs, FakeTimeSource(), dispatcher)
        val viewModel = createViewModel(manager)

        viewModel.selectRestPreset(120)

        assertTrue(manager.timerState.value.isRunning)
        assertEquals(120, manager.timerState.value.totalSeconds)
        coVerify(exactly = 0) { prefs.setRestTimerSeconds(any()) }
        // The fake clock never moves, so a running countdown would tick forever under runTest.
        manager.stopTimer()
    }

    @Test
    fun `hurtigjustering af koerende timer tilfoejer og traekker fra`() = runTest {
        val manager = TimerManager(prefs, FakeTimeSource(), dispatcher)
        val viewModel = createViewModel(manager)

        viewModel.selectRestPreset(60)
        viewModel.adjustTimer(15)
        assertEquals(75, manager.timerState.value.secondsRemaining)

        viewModel.adjustTimer(-15)
        assertEquals(60, manager.timerState.value.secondsRemaining)

        viewModel.adjustTimer(-60)
        assertFalse(manager.timerState.value.isRunning)
    }

    @Test
    fun `undoActionDispatcher eksekverer undo og dismiss uafhaengigt`() = runTest {
        val manager = TimerManager(prefs, FakeTimeSource(), dispatcher)
        val viewModel = createViewModel(manager)
        var undone = false
        var dismissed = false

        val firstId = viewModel.undoActionDispatcher.postUndo(
            message = "Exercise deleted",
            onUndo = { undone = true },
            onDismissed = { dismissed = true }
        )
        viewModel.undoActionDispatcher.performUndo(firstId)
        assertTrue(undone)
        assertFalse(dismissed)

        val secondId = viewModel.undoActionDispatcher.postUndo(
            message = "Workout deleted",
            onUndo = { },
            onDismissed = { dismissed = true }
        )
        viewModel.undoActionDispatcher.dismiss(secondId)
        assertTrue(dismissed)
    }

    @Test
    fun `ai coach kladde gemmes og konsumeres een gang`() = runTest {
        val manager = TimerManager(prefs, FakeTimeSource(), dispatcher)
        val viewModel = createViewModel(manager)

        viewModel.saveAiCoachDraft("""{"actions":[]}""")
        assertEquals("""{"actions":[]}""", viewModel.consumeAiCoachDraft())
        assertNull(viewModel.consumeAiCoachDraft())
    }
}
