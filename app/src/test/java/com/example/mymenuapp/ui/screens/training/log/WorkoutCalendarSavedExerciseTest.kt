package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.models.DayLabel
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.domain.TimerManager
import com.example.mymenuapp.domain.TimerState
import com.example.mymenuapp.ui.theme.IronLogTheme
import io.mockk.every
import io.mockk.mockk
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/** IL-133: a new exercise created from the picker comes back selected, and the hand-off is consumed once. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class WorkoutCalendarSavedExerciseTest {

    @get:Rule
    val compose = createComposeRule()

    private val day = LocalDate.of(2026, 10, 29)
    private val timerManager = mockk<TimerManager>(relaxed = true)
    private val viewModel = mockk<WorkoutSessionViewModel>(relaxed = true)
    private lateinit var uiMeta: MutableStateFlow<UiMetaSnapshot>
    private lateinit var exercisePickerState: MutableStateFlow<ExercisePickerState>

    private val created = ExerciseDao.ExerciseWithMeta(
        exercise = Exercise(
            id = 42L,
            name = "Cable Y Raise",
            primaryMuscles = listOf(MuscleGroup.SHOULDERS)
        ),
        lastWeight = null,
        lastReps = null,
        lastPerformedAt = null
    )

    @Before
    fun setUp() {
        uiMeta = MutableStateFlow(
            initialUiMetaSnapshot(day).copy(
                exercisePickerResults = persistentMapOf(
                    MuscleGroup.SHOULDERS to persistentListOf(created)
                )
            )
        )
        exercisePickerState = MutableStateFlow(
            ExercisePickerState(
                results = persistentMapOf(
                    MuscleGroup.SHOULDERS to persistentListOf(created)
                )
            )
        )
        every { timerManager.timerState } returns MutableStateFlow(TimerState())
        every { timerManager.onTimerFinished } returns MutableSharedFlow<Unit>()
        every { viewModel.timerManager } returns timerManager
        every { viewModel.state } returns MutableStateFlow(
            WorkoutSessionState(currentPageDate = day)
        )
        every { viewModel.pageCacheFlow } returns MutableStateFlow(
            persistentMapOf<LocalDate, WorkoutPageState>(day to WorkoutPageState.empty(day))
        )
        every { viewModel.uiMetaFlow } returns uiMeta
        every { viewModel.nextUpPreviewFlow } returns MutableStateFlow<NextUpPreview?>(null)
        every { viewModel.exercisePickerStateFlow } returns exercisePickerState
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
        every { viewModel.toggleExercisePicker(any()) } answers {
            val id = firstArg<Long>()
            uiMeta.value = uiMeta.value.copy(exercisePickerSelected = persistentSetOf(id))
            exercisePickerState.value = exercisePickerState.value.copy(selectedIds = persistentSetOf(id))
        }
    }

    @Test
    fun `a new exercise from the editor reopens the picker with it selected`() {
        var savedName by mutableStateOf<String?>("Cable Y Raise")
        var consumed = 0
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    WorkoutCalendarScreen(
                        viewModel = viewModel,
                        savedExerciseName = savedName,
                        onConsumeSavedExercise = {
                            consumed++
                            savedName = null
                        }
                    )
                }
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("Cable Y Raise").assertIsSelected()
        assertEquals(1, consumed)
        assertNull(savedName)
    }
}
