package com.example.ironlog.ui.screens.training.volume

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ironlog.data.models.MuscleGroup
import com.example.ironlog.data.repository.MuscleGroupTargetRepository
import com.example.ironlog.domain.BlockType
import com.example.ironlog.domain.volume.DayInput
import com.example.ironlog.domain.volume.ProgramVolumeInputs
import com.example.ironlog.domain.volume.SlotInput
import com.example.ironlog.domain.volume.VolumeCockpitHost
import com.example.ironlog.testutil.MainDispatcherRule
import com.example.ironlog.ui.theme.IronLogTheme
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// Line count is read from TextLayoutResult; stepper presses are not driven under Robolectric (RepeatablePressBox, see VolumeCockpitSupplierSheetTest).
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h2400dp-440dpi")
class RestDaysStepperTest {

    @get:Rule
    val compose = createComposeRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private class FakeHost(private val flow: Flow<ProgramVolumeInputs>) : VolumeCockpitHost {
        override val programInputs: Flow<ProgramVolumeInputs> = flow
    }

    private class FakeEditorHost(val applied: MutableList<Int> = mutableListOf()) :
        VolumeCockpitEditorHost {
        override fun setRestDaysPerRotation(days: Int) { applied += days }
        override fun requestFocusDay(dayId: Long, slotId: Long) {}
    }

    private fun inputs(restDays: Int, trainingDays: Int, restInList: Int = 0) = ProgramVolumeInputs(
        days = (0 until trainingDays).map { DayInput(it.toLong(), "Dag $it", it, false) } +
            (0 until restInList).map {
                DayInput((100 + it).toLong(), "Hviledag $it", 100 + it, true)
            },
        // Empty days are not training days (ProgramVolumeInputs.withoutEmptyDays); every day needs a slot or Auto resolves to 7 - 1 instead of 7 - 4.
        slots = (0 until trainingDays).map { day ->
            SlotInput(day + 1L, day + 1L, "Bænkpres", listOf(MuscleGroup.CHEST), null, "9.0", 12, day.toLong())
        },
        restDaysPerRotation = restDays,
        blockType = BlockType.ACCUMULATION,
        weekInBlock = 1,
        hiddenMuscles = emptySet()
    )

    private fun setContent(
        restDays: Int,
        trainingDays: Int,
        editorHost: VolumeCockpitEditorHost?,
        restInList: Int = 0,
        onBack: () -> Unit = {}
    ) {
        val targets = mockk<MuscleGroupTargetRepository>(relaxed = true)
        every { targets.getAllTargetsFlow() } returns flowOf(mapOf(MuscleGroup.CHEST to 10))
        val vm = VolumeCockpitViewModel(targets, testDispatcher, SavedStateHandle(), mockk(), mockk())
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    VolumeCockpitScreen(
                        onBack = onBack,
                        host = FakeHost(MutableStateFlow(inputs(restDays, trainingDays, restInList))),
                        editorHost = editorHost,
                        vm = vm
                    )
                }
            }
        }
    }

    // Line count read from the text's own layout, not derived from a height.
    private fun lineCount(node: SemanticsNodeInteraction): Int {
        val results = mutableListOf<TextLayoutResult>()
        node.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult]
            .action!!.invoke(results)
        return results.first().lineCount
    }

    // Range is RestDaysValueLabelTest's job; this test proves someone CALLS it, that the number reaches the screen.
    @Test
    fun `Auto viser den resolvede vaerdi paa raekken`() {
        setContent(restDays = -1, trainingDays = 4, editorHost = FakeEditorHost())

        compose.onAllNodesWithText("Rest days").onFirst().assertIsDisplayed()
        compose.onNodeWithText("Auto · 3").assertIsDisplayed()
    }

    @Test
    fun `eksplicit vaerdi vises som tallet alene`() {
        setContent(restDays = 2, trainingDays = 4, editorHost = FakeEditorHost())

        compose.onNode(
            androidx.compose.ui.test.hasText("2") and
                androidx.compose.ui.test.hasAnySibling(androidx.compose.ui.test.hasContentDescription("Decrease rest days"))
        ).assertIsDisplayed()
    }

    // "Auto" must never wrap to two lines; measured at the tightest width, large font.
    @Test
    @Config(qualifiers = "w360dp-h2400dp-440dpi", fontScale = 1.3f)
    fun `Auto-vaerdien bliver paa een linje ved stor skrift`() {
        setContent(restDays = -1, trainingDays = 4, editorHost = FakeEditorHost())

        val lines = lineCount(compose.onNodeWithText("Auto · 3"))
        assertEquals(
            "\"Auto · 3\" brød til $lines linjer ved fontScale 1.3 på 360dp — #VC-10",
            1,
            lines
        )
    }

    // Without a builder-bound editorHost the row is read-only: no steppers, and a line telling where the value is edited.
    @Test
    fun `uden editorHost er raekken laesning med henvisning til builderen`() {
        setContent(restDays = -1, trainingDays = 4, editorHost = null)

        compose.onNodeWithText("Auto · 3").assertIsDisplayed()
        compose.onNodeWithText("Edit in Program Builder").assertIsDisplayed()
        compose.onAllNodesWithContentDescription("Decrease rest days").assertCountEquals(0)
        compose.onAllNodesWithContentDescription("Increase rest days").assertCountEquals(0)
    }

    @Test
    fun `med editorHost findes begge steppere`() {
        setContent(restDays = -1, trainingDays = 4, editorHost = FakeEditorHost())

        compose.onNodeWithContentDescription("Decrease rest days").assertIsDisplayed()
        compose.onNodeWithContentDescription("Increase rest days").assertIsDisplayed()
    }

    // If the day list has rest days they win in RotationCalculator, so the stepper must not change a number the rotation ignores.
    @Test
    fun `hviledage i dagslisten goer raekken skrivebeskyttet`() {
        setContent(restDays = 3, trainingDays = 4, editorHost = FakeEditorHost(), restInList = 2)

        compose.onNodeWithText("2 · from day list").assertIsDisplayed()
        compose.onNodeWithText("Edit in Program Builder").assertIsDisplayed()
        compose.onAllNodesWithContentDescription("Decrease rest days").assertCountEquals(0)
        compose.onAllNodesWithContentDescription("Increase rest days").assertCountEquals(0)
    }

    @Test
    fun `Edit in Program Builder er klikbar med builder-host`() {
        var navigatedToBuilder = 0
        setContent(
            restDays = 3,
            trainingDays = 4,
            editorHost = FakeEditorHost(),
            restInList = 2,
            onBack = { navigatedToBuilder++ }
        )

        compose.onNodeWithText("Edit in Program Builder").performClick()

        assertEquals(1, navigatedToBuilder)
    }
}
