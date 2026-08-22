package com.example.mymenuapp.screenshots

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.ProgramDao.ProgramSummary
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.ui.screens.training.program.create.TrainingProgramListEffect
import com.example.mymenuapp.ui.screens.training.program.create.TrainingProgramListScreen
import com.example.mymenuapp.ui.screens.training.program.create.TrainingProgramListUiState
import com.example.mymenuapp.ui.screens.training.program.create.TrainingProgramListViewModel
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * Screenshot tests for TrainingProgramListScreen (#UX-02).
 *
 * Covers:
 * - Empty state (first run with no programs created) in Light and Dark mode.
 * - Populated state (active hero card and inactive cards with recency sorting) in Light and Dark mode.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class ProgramListScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val populatedPrograms = listOf(
        ProgramSummary(
            program = ProgramTemplate(
                id = 1L,
                name = "Upper/Lower Bench Specialization",
                isActive = true
            ),
            dayNames = "Upper Heavy, Lower Quad, Upper Hypertrophy, Lower Hams",
            daysCount = 4,
            exerciseCount = 22,
            lastTrainedDate = LocalDate.now()
        ),
        ProgramSummary(
            program = ProgramTemplate(
                id = 2L,
                name = "Push Pull Legs Hypertrophy",
                isActive = false
            ),
            dayNames = "Push 1, Pull 1, Legs 1, Push 2, Pull 2, Legs 2",
            daysCount = 6,
            exerciseCount = 30,
            lastTrainedDate = LocalDate.now().minusDays(3)
        ),
        ProgramSummary(
            program = ProgramTemplate(
                id = 3L,
                name = "5/3/1 BBB Strength",
                isActive = false
            ),
            dayNames = "Squat 531, Bench 531, Deadlift 531, Press 531",
            daysCount = 4,
            exerciseCount = 16,
            lastTrainedDate = null
        )
    )

    private val emptyState = TrainingProgramListUiState(
        programs = emptyList(),
        isLoading = false
    )

    private val populatedState = TrainingProgramListUiState(
        programs = populatedPrograms,
        isLoading = false
    )

    private fun render(dark: Boolean, state: TrainingProgramListUiState) {
        val viewModel = mockk<TrainingProgramListViewModel>(relaxed = true)
        every { viewModel.uiState } returns MutableStateFlow(state)
        every { viewModel.effect } returns emptyFlow<TrainingProgramListEffect>()

        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                TrainingProgramListScreen(
                    onBack = {},
                    onNavigateToProgramBuilder = {},
                    onCreateNewProgram = {},
                    onStartWorkout = {},
                    viewModel = viewModel
                )
            }
        }
    }

    private fun capture(name: String, dark: Boolean, state: TrainingProgramListUiState) {
        render(dark = dark, state = state)
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `program list empty light`() =
        capture("program-list-empty-light", dark = false, state = emptyState)

    @Test
    fun `program list empty dark`() =
        capture("program-list-empty-dark", dark = true, state = emptyState)

    @Test
    fun `program list populated light`() =
        capture("program-list-populated-light", dark = false, state = populatedState)

    @Test
    fun `program list populated dark`() =
        capture("program-list-populated-dark", dark = true, state = populatedState)
}
