package com.example.mymenuapp.screenshots

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.ProgramDao.ProgramSummary
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.StarterSplitId
import com.example.mymenuapp.ui.screens.training.program.create.ProgramCardTestTagPrefix
import com.example.mymenuapp.ui.screens.training.program.create.StarterSplitCardTagPrefix
import com.example.mymenuapp.ui.screens.training.program.create.TrainingProgramListEffect
import com.example.mymenuapp.ui.screens.training.program.create.TrainingProgramListEvent
import com.example.mymenuapp.ui.screens.training.program.create.TrainingProgramListScreen
import com.example.mymenuapp.ui.screens.training.program.create.TrainingProgramListUiState
import com.example.mymenuapp.ui.screens.training.program.create.TrainingProgramListViewModel
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** Programlistens tomme, fyldte og indlæsende tilstand i lys og mørk. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class ProgramListScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    /** Fast dato: recency-teksten skal ikke afhænge af, hvornår testen kører. */
    private val screenDate = LocalDate.of(2026, 10, 29)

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
            lastTrainedDate = screenDate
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
            lastTrainedDate = screenDate.minusDays(3)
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

    private val loadingState = TrainingProgramListUiState(
        programs = emptyList(),
        isLoading = true
    )

    private val errorState = TrainingProgramListUiState(
        programs = emptyList(),
        isLoading = false,
        loadError = true
    )

    private fun render(dark: Boolean, state: TrainingProgramListUiState): TrainingProgramListViewModel {
        val viewModel = mockk<TrainingProgramListViewModel>(relaxed = true)
        every { viewModel.uiState } returns MutableStateFlow(state)
        every { viewModel.effect } returns emptyFlow<TrainingProgramListEffect>()
        every { viewModel.today } returns screenDate

        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                TrainingProgramListScreen(
                    onNavigateToProgramBuilder = {},
                    onCreateNewProgram = {},
                    viewModel = viewModel
                )
            }
        }
        return viewModel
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
    fun `program list empty has one create entry`() {
        render(dark = false, state = emptyState)
        compose.onAllNodesWithText("Create program").assertCountEquals(1)
        compose.onAllNodesWithContentDescription("Create program").assertCountEquals(0)
    }

    @Test
    fun `program list empty shows starter split cards and opens preview sheet`() {
        val viewModel = render(dark = false, state = emptyState)

        compose.onNodeWithText("Quick start templates").assertExists()
        compose.onNodeWithText("Full Body (3d)").assertExists()
        compose.onNodeWithText("Upper / Lower (4d)").assertExists()
        compose.onNodeWithText("Push / Pull / Legs (6d)").assertExists()

        compose.onNodeWithTag("${StarterSplitCardTagPrefix}${StarterSplitId.FULL_BODY_3D.name}")
            .assertHeightIsAtLeast(48.dp)
        compose.onNodeWithText("Upper / Lower (4d)").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Customize in builder").performClick()
        verify {
            viewModel.onEvent(
                TrainingProgramListEvent.OnCreateFromStarterSplit(
                    splitId = StarterSplitId.UPPER_LOWER_4D,
                    progressionStyle = com.example.mymenuapp.domain.StarterProgressionStyle.DOUBLE_PROGRESSION,
                    activateAndGoToToday = false
                )
            )
        }
    }

    @Test
    fun `program list root tab has no back affordance`() {
        render(dark = false, state = populatedState)
        compose.onAllNodesWithText("Programs").assertCountEquals(1)
        compose.onAllNodesWithContentDescription("Back").assertCountEquals(0)
    }

    // R5:DS-002: Settings-indgangen er den samme gear-knap på alle faner.
    @Test
    fun `program list root tab exposes the shared Settings action`() {
        render(dark = false, state = populatedState)
        compose.onNodeWithContentDescription("Settings").assertExists()
        compose.onAllNodesWithContentDescription("More options").assertCountEquals(0)
    }

    @Test
    fun `program list error light`() =
        capture("program-list-error-light", dark = false, state = errorState)

    @Test
    fun `program list error dark`() =
        capture("program-list-error-dark", dark = true, state = errorState)

    @Test
    fun `program list error offers retry instead of an empty list`() {
        val viewModel = render(dark = false, state = errorState)

        // En tom liste ville bede brugeren oprette et program oveni de tre, der ikke blev læst.
        compose.onAllNodesWithText("No programs created").assertCountEquals(0)
        compose.onAllNodesWithText("Failed to load programs").assertCountEquals(1)
        compose.onNodeWithText("Retry").performClick()

        verify { viewModel.onEvent(TrainingProgramListEvent.OnRetryLoad) }
    }

    @Test
    fun `program list loading light`() =
        capture("program-list-loading-light", dark = false, state = loadingState)

    @Test
    fun `program list loading dark`() =
        capture("program-list-loading-dark", dark = true, state = loadingState)

    @Test
    fun `program list populated light`() =
        capture("program-list-populated-light", dark = false, state = populatedState)

    @Test
    fun `program list populated dark`() =
        capture("program-list-populated-dark", dark = true, state = populatedState)

    @Test
    fun `program list edit program only exists in the open menu`() {
        val viewModel = render(dark = false, state = populatedState)

        compose.onAllNodesWithText("Edit program").assertCountEquals(0)

        compose.onNodeWithContentDescription(
            "More options for Upper/Lower Bench Specialization"
        ).performClick()

        compose.onAllNodesWithText("Edit program").assertCountEquals(1)
        compose.onNodeWithText("Edit program").performClick()

        verify { viewModel.onEvent(TrainingProgramListEvent.OnEditProgram(1L)) }
    }

    @Test
    fun `the active card has no Continue button duplicating the bottom nav`() {
        val viewModel = render(dark = false, state = populatedState)

        // Knappen lovede et pas, den aldrig startede, og gik samme vej som bundnav (R9:UX-040).
        compose.onAllNodesWithText("Continue").assertCountEquals(0)
        compose.onNodeWithTag("${ProgramCardTestTagPrefix}1").performClick()
        compose.waitForIdle()
        verify { viewModel.onEvent(TrainingProgramListEvent.OnEditProgram(1L)) }
    }

    @Test
    fun `active program card shows split preview while inactive cards omit it`() {
        render(dark = false, state = populatedState)

        compose.onAllNodesWithText("Upper Heavy · Lower Quad · Upper Hypertrophy · Lower Hams")
            .assertCountEquals(1)
        compose.onAllNodesWithText("Push 1", substring = true).assertCountEquals(0)
    }

    @Test
    fun `program list shows Week X of Y on active card and block name on inactive cards`() {
        render(
            dark = false,
            state = TrainingProgramListUiState(
                programs = listOf(
                    populatedPrograms.first(),
                    populatedPrograms[1].copy(
                        program = populatedPrograms[1].program.copy(
                            blockType = BlockType.INTENSIFICATION.name,
                            weekInBlock = 2
                        )
                    )
                ),
                isLoading = false
            )
        )

        compose.onAllNodesWithText("Accumulation · Week 1 of 4", substring = true).assertCountEquals(1)
        compose.onAllNodesWithText("Intensification · Week 2 of 3", substring = true).assertCountEquals(1)
    }

    @Test
    fun `program list duplicate program action dispatches OnDuplicateProgram`() {
        val viewModel = render(dark = false, state = populatedState)

        compose.onNodeWithContentDescription(
            "More options for Push Pull Legs Hypertrophy"
        ).performClick()

        compose.onNodeWithText("Duplicate program").performClick()

        verify { viewModel.onEvent(TrainingProgramListEvent.OnDuplicateProgram(2L)) }
    }

    @Test
    fun `overflow menu button sits in the top right corner on all program cards`() {
        render(dark = false, state = populatedState)

        populatedPrograms.forEach { summary ->
            val card = compose.onNodeWithTag("$ProgramCardTestTagPrefix${summary.program.id}")
                .getUnclippedBoundsInRoot()
            val menu = compose.onNodeWithContentDescription("More options for ${summary.program.name}")
                .getUnclippedBoundsInRoot()
            assertTrue(
                "${summary.program.name}: menu top (${menu.top}) skal sidde i øverste del af kortet (${card.top})",
                menu.top.value - card.top.value <= 24f
            )
            assertTrue(
                "${summary.program.name}: menu højre (${menu.right}) skal sidde ved højre kant (${card.right})",
                card.right.value - menu.right.value <= 24f
            )
        }
    }

    @Test
    fun `program list disables delete for the active program`() {
        render(dark = false, state = populatedState)

        compose.onNodeWithContentDescription(
            "More options for Upper/Lower Bench Specialization"
        ).performClick()

        compose.onNodeWithText("Delete").assertIsNotEnabled()
    }

    @Test
    fun `program list keeps delete enabled for an inactive program`() {
        render(dark = false, state = populatedState)

        compose.onNodeWithContentDescription(
            "More options for Push Pull Legs Hypertrophy"
        ).performClick()

        compose.onNodeWithText("Delete").assertIsEnabled()
    }

    @Test
    fun `program list top bar create action has 48dp touch target and clears every card`() {
        render(dark = false, state = populatedState)

        val createButton = compose
            .onNodeWithContentDescription("Create program")
            .getUnclippedBoundsInRoot()
        assertTrue(
            "Create program touch target skal være mindst 48dp (var ${createButton.right - createButton.left} × ${createButton.bottom - createButton.top})",
            createButton.right - createButton.left >= 48.dp && createButton.bottom - createButton.top >= 48.dp
        )

        populatedPrograms.forEach { summary ->
            val card = compose
                .onNodeWithTag("$ProgramCardTestTagPrefix${summary.program.id}")
                .getUnclippedBoundsInRoot()
            assertTrue(
                "${summary.program.name} overlapper Create program-knappen (kortets top ${card.top}, knap bund ${createButton.bottom})",
                card.bottom <= createButton.top || card.top >= createButton.bottom
            )
        }
    }

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `program list populated large font light`() =
        capture("program-list-populated-large-font-light", dark = false, state = populatedState)

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `program list populated large font dark`() =
        capture("program-list-populated-large-font-dark", dark = true, state = populatedState)

    /** Pillen havde fast højde 28dp og klippede teksten ved fontScale 2,0. */
    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.5f)
    @Test
    fun `active status pill does not clip at fontScale 1_5`() {
        render(dark = false, state = populatedState)

        assertStatusPillIsNotClipped("ACTIVE")
    }

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `active status pill does not clip at fontScale 2_0`() {
        render(dark = false, state = populatedState)

        assertStatusPillIsNotClipped("ACTIVE")
    }

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `inactive program shows no status pill and keeps one Activate button`() {
        render(
            dark = false,
            state = TrainingProgramListUiState(
                programs = listOf(populatedPrograms[1]),
                isLoading = false
            )
        )

        compose.onAllNodesWithText("Inactive", useUnmergedTree = true).assertCountEquals(0)
        compose.onAllNodesWithText("ACTIVE", useUnmergedTree = true).assertCountEquals(0)
        compose.onAllNodesWithText("Activate", useUnmergedTree = true).assertCountEquals(1)
    }

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `status pills large font light`() =
        capture("program-list-status-pills-large-font-light", dark = false, state = populatedState)

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `status pills large font dark`() =
        capture("program-list-status-pills-large-font-dark", dark = true, state = populatedState)

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.0f)
    @Test
    fun `at normal font the ACTIVE overline pill sits above the single-line name`() {
        render(dark = false, state = populatedState)

        val name = compose
            .onNodeWithText("Upper/Lower Bench Specialization", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val pill = compose
            .onAllNodesWithText("ACTIVE", useUnmergedTree = true)[0]
            .getUnclippedBoundsInRoot()

        assertTrue(
            "ACTIVE chip skal ligge over titlen: pille bund ${pill.bottom}, navn top ${name.top}",
            pill.bottom <= name.top + 1.dp
        )
    }

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `at 1_3x the ACTIVE pill stays above a full width name`() {
        render(dark = false, state = populatedState)

        val card = compose.onNodeWithTag("${ProgramCardTestTagPrefix}1").getUnclippedBoundsInRoot()
        val name = compose
            .onNodeWithText("Upper/Lower Bench Specialization", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val pill = compose
            .onAllNodesWithText("ACTIVE", useUnmergedTree = true)[0]
            .getUnclippedBoundsInRoot()

        assertTrue(
            "ACTIVE chip skal blive over titlen ved 1,3x: pille bund ${pill.bottom}, navn top ${name.top}",
            pill.bottom <= name.top + 1.dp
        )
        assertTrue(
            "navnet skal beholde bredden ved siden af top-højre menuen: ${name.right - name.left} af ${card.right - card.left}",
            name.right - name.left >= (card.right - card.left) * 0.65f
        )
    }

    private fun assertStatusPillIsNotClipped(label: String) {
        val results = mutableListOf<TextLayoutResult>()
        compose.onAllNodesWithText(label, useUnmergedTree = true)[0]
            .fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action!!
            .invoke(results)
        val layout = results.first()

        assertEquals("$label skal stå på én linje", 1, layout.lineCount)
        assertFalse("$label må ikke klippes lodret", layout.didOverflowHeight)
        // didOverflowWidth måler den tilbudte bredde, ikke den brugte; mål den tegnede linje i stedet.
        val inkWidth = layout.getLineRight(0) - layout.getLineLeft(0)
        assertTrue(
            "$label må ikke klippes vandret: tekst ${inkWidth}px i ${layout.size.width}px",
            inkWidth <= layout.size.width + 0.5f
        )
    }
}
