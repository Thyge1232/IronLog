package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertAny
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.DayLabel
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.domain.AnalyticsCalculator
import com.example.mymenuapp.domain.TimerManager
import com.example.mymenuapp.domain.TimerState
import com.example.mymenuapp.ui.theme.IronLogTheme
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** State seams the calendar owns: pager date, numpad commit, preload, resume and undo channels. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class WorkoutCalendarScreenStateTest {

    @get:Rule
    val compose = createComposeRule()

    private val today: LocalDate = LocalDate.of(2026, 10, 29)
    private val timerManager = mockk<TimerManager>(relaxed = true)
    private val viewModel = mockk<WorkoutSessionViewModel>(relaxed = true)
    private val pageCache =
        MutableStateFlow<ImmutableMap<LocalDate, WorkoutPageState>>(
            persistentMapOf<LocalDate, WorkoutPageState>()
        )
    private val uiMeta = MutableStateFlow(initialUiMetaSnapshot(today))
    private val activeInput = MutableStateFlow<ActiveInputTarget?>(null)
    private val deletedEvents = MutableSharedFlow<DeletedExerciseInfo>(extraBufferCapacity = 4)
    private val preloaded = mutableListOf<Set<LocalDate>>()

    @Before
    fun setUp() {
        every { timerManager.timerState } returns MutableStateFlow(TimerState())
        every { timerManager.onTimerFinished } returns MutableSharedFlow<Unit>()
        every { viewModel.timerManager } returns timerManager
        every { viewModel.state } returns MutableStateFlow(
            WorkoutSessionState(currentPageDate = today)
        )
        every { viewModel.pageCacheFlow } returns pageCache
        every { viewModel.uiMetaFlow } returns uiMeta
        every { viewModel.exercisePickerStateFlow } returns MutableStateFlow(ExercisePickerState())
        every { viewModel.dayLabelsFlow } returns MutableStateFlow(
            persistentMapOf<LocalDate, DayLabel>()
        )
        every { viewModel.recentSessionsFlow } returns MutableStateFlow(
            persistentListOf<PlannedWorkout>()
        )
        every { viewModel.activeFocusTarget } returns MutableStateFlow<FocusTarget?>(null)
        every { viewModel.reactiveToday } returns MutableStateFlow(today)
        every { viewModel.hiddenMuscleGroups } returns MutableStateFlow(emptySet<MuscleGroup>())
        every { viewModel.exerciseRestSeconds } returns MutableStateFlow(emptyMap<Long, Int>())
        every { viewModel.surveySaveState } returns MutableStateFlow(SurveySaveState.IDLE)
        every { viewModel.muscleVolumes } returns MutableStateFlow(persistentListOf<MuscleVolume>())
        every { viewModel.rotationLengthDays } returns MutableStateFlow(7)
        every { viewModel.activeInput } returns activeInput
        every { viewModel.notesSaved } returns emptyFlow<String>()
        every { viewModel.dbSyncError } returns emptyFlow<String>()
        every { viewModel.setDeletedEvent } returns emptyFlow<SetUndoPayload>()
        every { viewModel.swapUndoEvent } returns emptyFlow<SwapUndoPayload>()
        every { viewModel.exerciseDeletedEvent } returns deletedEvents
        every { viewModel.weekAdvancedEvent } returns emptyFlow<WeekAdvanceUndoPayload>()
        every { viewModel.scrollToToday } returns MutableSharedFlow<Unit>()
        every { viewModel.scrollToDate } returns MutableSharedFlow<LocalDate>()
        every { viewModel.nextUpPreviewFlow } returns MutableStateFlow<NextUpPreview?>(null)
        every { viewModel.preloadDates(any()) } answers { preloaded += firstArg<Set<LocalDate>>() }
    }

    private fun showScreen() {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    WorkoutCalendarScreen(viewModel = viewModel)
                }
            }
        }
        compose.waitForIdle()
    }

    // K3:BUG-01 / R7:LOGIC-002
    @Test
    fun `settling on a day does not clear an open numpad before the commit`() {
        activeInput.value = ActiveInputTarget(
            exerciseId = 1L,
            setId = 10L,
            type = AdjustType.WEIGHT,
            currentValue = "100"
        )

        showScreen()

        verify { viewModel.setCurrentPageDate(today) }
        verify(exactly = 0) { viewModel.clearActiveInput() }
    }

    // K3:CACHE-04
    @Test
    fun `the pager preloads every date it composes`() {
        showScreen()

        val expected = (-1L..1L).map { offset -> today.plusDays(offset) }.toSet()
        assertEquals(expected, preloaded.last())
    }

    // LOGIC-026: ON_STOP is the last callback before the process can be killed; commit there.
    @Test
    fun `stopping the screen commits the open numpad`() {
        val owner = FakeLifecycleOwner()
        activeInput.value = ActiveInputTarget(
            exerciseId = 1L,
            setId = 10L,
            type = AdjustType.WEIGHT,
            currentValue = "120"
        )
        compose.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                IronLogTheme {
                    Surface(color = MaterialTheme.colorScheme.background) {
                        WorkoutCalendarScreen(viewModel = viewModel)
                    }
                }
            }
        }
        compose.waitForIdle()

        compose.runOnIdle { owner.moveTo(Lifecycle.State.RESUMED) }
        compose.waitForIdle()
        verify(exactly = 0) { viewModel.onScreenStopped() }

        compose.runOnIdle { owner.moveTo(Lifecycle.State.CREATED) }
        compose.waitForIdle()
        verify { viewModel.onScreenStopped() }
    }

    // K3:PERF-05
    @Test
    fun `the first resume does not reload pages`() {
        val owner = FakeLifecycleOwner()
        compose.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                IronLogTheme {
                    Surface(color = MaterialTheme.colorScheme.background) {
                        WorkoutCalendarScreen(viewModel = viewModel)
                    }
                }
            }
        }
        compose.waitForIdle()

        compose.runOnIdle { owner.moveTo(Lifecycle.State.RESUMED) }
        compose.waitForIdle()
        verify(exactly = 0) { viewModel.onResume() }

        compose.runOnIdle { owner.moveTo(Lifecycle.State.STARTED) }
        compose.runOnIdle { owner.moveTo(Lifecycle.State.RESUMED) }
        compose.waitForIdle()
        verify(exactly = 1) { viewModel.onResume() }
    }

    // K3:STATE-04
    @Test
    fun `a delete event offers undo once and is not replayed by recomposition`() {
        showScreen()

        deletedEvents.tryEmit(DeletedExerciseInfo(testExercise(), index = 0, date = today))
        compose.waitUntil {
            compose.onAllNodesWithText("Bench Press deleted").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Undo").performClick()
        compose.waitForIdle()
        verify(exactly = 1) { viewModel.undoDeleteExercise(100L, today) }

        pageCache.value = persistentMapOf<LocalDate, WorkoutPageState>(today to testPage(today))
        compose.waitForIdle()
        verify(exactly = 1) { viewModel.undoDeleteExercise(100L, today) }
    }

    // R7:LOGIC-007 prefill
    @Test
    fun `the finished report is prefilled from the page's stored workout`() {
        val summary = AnalyticsCalculator.SessionSummary(
            durationMinutes = 57,
            totalTonnage = 7_243.0,
            rpeCompliancePercent = 83,
            prsBroken = 0,
            topLiftName = null,
            topLiftDelta = null,
            totalCompletedSets = 18,
            hasRpeData = true,
            blockPRsBroken = 0,
            topBlockLiftName = null,
            topBlockLiftDelta = null
        )
        val completed = testWorkout(date = today, isCompleted = true).copy(
            sleepQuality = 4,
            lifeStress = 2,
            sessionFatigueRating = 8.5f,
            bodyweightKg = 82.5
        )
        pageCache.value = persistentMapOf<LocalDate, WorkoutPageState>(
            today to testPage(today, isCompleted = true).copy(workout = completed)
        )
        uiMeta.value = initialUiMetaSnapshot(today).copy(
            currentPageDate = today,
            isSessionFinished = true,
            sessionSummary = summary
        )

        showScreen()
        compose.onNodeWithText("Session metrics").performClick()
        compose.waitForIdle()

        compose.onAllNodesWithText("4").assertAny(
            SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)
        )
    }

    private class FakeLifecycleOwner : LifecycleOwner {
        private val registry = LifecycleRegistry(this)
        override val lifecycle: Lifecycle get() = registry
        fun moveTo(state: Lifecycle.State) {
            registry.currentState = state
        }
    }
}
