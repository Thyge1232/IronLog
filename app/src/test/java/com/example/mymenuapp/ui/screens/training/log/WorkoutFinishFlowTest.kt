package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** #86(e): Finish closes the session; only the post-session row opens the metrics sheet. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class WorkoutFinishFlowTest {

    @get:Rule
    val compose = createComposeRule()

    private val day = LocalDate.of(2026, 10, 29)
    private val timerManager = mockk<TimerManager>(relaxed = true)
    private val viewModel = mockk<WorkoutSessionViewModel>(relaxed = true)
    private lateinit var uiMeta: MutableStateFlow<UiMetaSnapshot>

    private val summary = AnalyticsCalculator.SessionSummary(
        durationMinutes = 57,
        totalTonnage = 7_243.0,
        rpeCompliancePercent = 83,
        prsBroken = 0,
        topLiftName = null,
        topLiftDelta = null,
        totalCompletedSets = 18,
        hasRpeData = true,
        previousSessionTonnage = null,
        previousSessionDurationMinutes = null,
        durationDeltaMinutes = null,
        avgSignedRpeDeviation = null,
        liftDeltas = emptyList(),
        volumeDeltaKg = null,
        blockPRsBroken = 0,
        topBlockLiftName = null,
        topBlockLiftDelta = null,
        blockLiftDeltas = emptyList()
    )

    @Before
    fun setUp() {
        uiMeta = MutableStateFlow(initialUiMetaSnapshot(day).copy(showSurvey = true))
        every { timerManager.timerState } returns MutableStateFlow(TimerState())
        every { timerManager.onTimerFinished } returns MutableSharedFlow<Unit>()
        every { viewModel.timerManager } returns timerManager
        every { viewModel.state } returns MutableStateFlow(
            WorkoutSessionState(currentPageDate = day)
        )
        every { viewModel.uiMetaFlow } returns uiMeta
        every { viewModel.nextUpPreviewFlow } returns MutableStateFlow<NextUpPreview?>(null)
        every { viewModel.exercisePickerStateFlow } returns MutableStateFlow(ExercisePickerState())
        every { viewModel.dayLabelsFlow } returns MutableStateFlow(
            persistentMapOf<LocalDate, DayLabel>()
        )
        every { viewModel.recentSessionsFlow } returns MutableStateFlow(
            persistentListOf<PlannedWorkout>()
        )
        every { viewModel.activeFocusTarget } returns MutableStateFlow<FocusTarget?>(null)
        every { viewModel.reactiveToday } returns MutableStateFlow(day)
        every { viewModel.hiddenMuscleGroups } returns MutableStateFlow(emptySet<MuscleGroup>())
        every { viewModel.exerciseRestSeconds } returns MutableStateFlow(emptyMap<Long, Int>())
        every { viewModel.surveySaveState } returns MutableStateFlow(SurveySaveState.IDLE)
        every { viewModel.muscleVolumes } returns MutableStateFlow(persistentListOf<MuscleVolume>())
        every { viewModel.rotationLengthDays } returns MutableStateFlow(7)
        every { viewModel.activeInput } returns MutableStateFlow<ActiveInputTarget?>(null)
        every { viewModel.notesSaved } returns emptyFlow<String>()
        every { viewModel.dbSyncError } returns emptyFlow<String>()
        every { viewModel.setDeletedEvent } returns emptyFlow<SetUndoPayload>()
        every { viewModel.exerciseDeletedEvent } returns emptyFlow<DeletedExerciseInfo>()
        every { viewModel.scrollToToday } returns MutableSharedFlow<Unit>()
        every { viewModel.scrollToDate } returns MutableSharedFlow<LocalDate>()
    }

    private fun showScreen(page: WorkoutPageState) {
        every { viewModel.pageCacheFlow } returns MutableStateFlow(
            persistentMapOf<LocalDate, WorkoutPageState>(day to page)
        )
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    WorkoutCalendarScreen(viewModel = viewModel)
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `finish with one set left asks before closing and opens no metrics sheet`() {
        showScreen(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(id = 1000L, setNumber = 1, isCompleted = true),
                            testSet(id = 1001L, setNumber = 2, isCompleted = false)
                        )
                    )
                )
            )
        )

        compose.onNodeWithText("1 set not logged").assertExists()
        compose.onAllNodesWithText("Sleep quality").assertCountEquals(0)
        verify(exactly = 0) { viewModel.finishWorkout(day, null, null, null, null) }

        compose.onNodeWithText("Finish").performClick()

        verify(exactly = 1) { viewModel.finishWorkout(day, null, null, null, null) }
        compose.onAllNodesWithText("Sleep quality").assertCountEquals(0)
    }

    @Test
    fun `the unfinished-sets dialog says they do not count, without jargon`() {
        showScreen(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(id = 1000L, setNumber = 1, isCompleted = true),
                            testSet(id = 1001L, setNumber = 2, isCompleted = false)
                        )
                    )
                )
            )
        )

        compose.onNodeWithText("1 set not logged").assertExists()
        compose.onNodeWithText(
            "Unfinished sets stay in the log but don't count toward this workout's totals."
        ).assertExists()
        compose.onAllNodesWithText("hard sets", substring = true).assertCountEquals(0)
    }

    @Test
    fun `cancelling the confirmation leaves the session active`() {
        every { viewModel.closeSurvey() } answers {
            uiMeta.value = uiMeta.value.copy(showSurvey = false)
        }
        showScreen(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(
                            testSet(id = 1000L, setNumber = 1, isCompleted = true),
                            testSet(id = 1001L, setNumber = 2, isCompleted = false)
                        )
                    )
                )
            )
        )

        compose.onNodeWithText("Cancel").performClick()
        compose.waitForIdle()

        compose.onAllNodesWithText("1 set not logged").assertCountEquals(0)
        compose.onAllNodesWithText("Workout complete").assertCountEquals(0)
        verify(exactly = 0) { viewModel.finishWorkout(day, null, null, null, null) }
    }

    // UX-012: the report carries the metrics row itself, so Finish goes straight to the reward.
    @Test
    fun `the last logged set opens the report without a metrics step`() {
        every { viewModel.finishWorkout(day, null, null, null, null) } answers {
            uiMeta.value = uiMeta.value.copy(
                showSurvey = false,
                isSessionFinished = true,
                sessionSummary = summary
            )
        }
        showScreen(
            testPage(
                day,
                exercises = listOf(
                    testExercise(
                        sets = listOf(testSet(id = 1000L, setNumber = 1, isCompleted = true))
                    )
                )
            )
        )

        compose.waitForIdle()
        verify(exactly = 1) { viewModel.finishWorkout(day, null, null, null, null) }
        compose.onNodeWithText("Workout complete").assertExists()
        compose.onAllNodesWithText("Optional. Your workout is already saved.").assertCountEquals(0)
        compose.onAllNodesWithText("Save and continue").assertCountEquals(0)
        verify(exactly = 1) { viewModel.finishWorkout(any(), any(), any(), any(), any()) }
    }
}
