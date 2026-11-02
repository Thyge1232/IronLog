package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.DayLabel
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedWorkout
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** R1-STATE-06: efter process-død skal skærmen åbne på den gendannede dag, ikke på urets i dag. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class WorkoutCalendarRestoreTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val viewedDay = LocalDate.of(2026, 10, 20)
    private val today = LocalDate.of(2026, 10, 29)

    private val settledDates = mutableListOf<LocalDate>()
    private val reportedDates = mutableListOf<LocalDate>()

    private val timerManager = mockk<TimerManager>(relaxed = true)
    private val viewModel = mockk<WorkoutSessionViewModel>(relaxed = true)

    @Before
    fun setUp() {
        every { timerManager.timerState } returns MutableStateFlow(TimerState())
        every { timerManager.onTimerFinished } returns MutableSharedFlow<Unit>()
        every { viewModel.timerManager } returns timerManager
        every { viewModel.state } returns MutableStateFlow(
            WorkoutSessionState(currentPageDate = viewedDay)
        )
        every { viewModel.pageCacheFlow } returns MutableStateFlow(
            persistentMapOf<LocalDate, WorkoutPageState>(
                viewedDay to WorkoutPageState.empty(viewedDay)
            )
        )
        every { viewModel.uiMetaFlow } returns MutableStateFlow(initialUiMetaSnapshot(viewedDay))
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
        every { viewModel.activeInput } returns MutableStateFlow<ActiveInputTarget?>(null)
        every { viewModel.notesSaved } returns emptyFlow<String>()
        every { viewModel.dbSyncError } returns emptyFlow<String>()
        every { viewModel.setDeletedEvent } returns emptyFlow<SetUndoPayload>()
        every { viewModel.exerciseDeletedEvent } returns emptyFlow<DeletedExerciseInfo>()
        every { viewModel.scrollToToday } returns MutableSharedFlow<Unit>()
        every { viewModel.setCurrentPageDate(any()) } answers {
            settledDates += firstArg<LocalDate>()
            Unit
        }
    }

    private fun showScreen() {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    WorkoutCalendarScreen(
                        viewModel = viewModel,
                        onCurrentDateChanged = { reportedDates += it }
                    )
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `a restored day is shown and is not rolled back to today by the first settle`() {
        showScreen()

        compose.onNodeWithContentDescription("Tue 20").assertIsSelected()
        assertEquals(listOf(viewedDay), settledDates.distinct())
        assertEquals(listOf(viewedDay), reportedDates.distinct())
        assertFalse("dagens dato må ikke overskrive den gendannede", today in settledDates)
    }

    // LOGIC-026: ON_STOP is the last callback before the process can be killed; the pad is committed there.
    @Test
    fun `stopping the screen commits the open numpad`() {
        every { viewModel.activeInput } returns MutableStateFlow<ActiveInputTarget?>(
            ActiveInputTarget(
                exerciseId = 1L,
                setId = 10L,
                type = AdjustType.WEIGHT,
                currentValue = "120"
            )
        )
        showScreen()

        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)

        verify { viewModel.onScreenStopped() }
    }
}
