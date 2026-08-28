package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.volume.DayInput
import com.example.mymenuapp.domain.volume.ProgramVolumeInputs
import com.example.mymenuapp.domain.volume.SlotInput
import com.example.mymenuapp.domain.volume.VolumeCockpitHost
import com.example.mymenuapp.testutil.MainDispatcherRule
import com.example.mymenuapp.ui.theme.IronLogTheme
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

/**
 * Afløser `RestDaysSheetTest` (FUS-2). Arket blev erstattet af en inline stepper-række i
 * Zone 4, og de to tests der vogtede arkets discard-guard er slettet frem for vendt om:
 * mekanismen findes ikke længere. Belæg — `grep -rln "Discard changes?\|KEEP EDITING"
 * app/src/main/` rammer fire filer (`IronLogConfirmDialog`, `EditExerciseScreen`,
 * `WorkoutSessionComponents`, `CustomProgressionBottomSheet`), og INGEN af dem ligger på
 * rest-days-vejen; stepperen skriver direkte gennem `editorHost.setRestDaysPerRotation`.
 *
 * #VC-10-vagten er derimod bevaret — den overlevede flytningen fra RotationChips til arket
 * og overlever nu flytningen fra arket til rækken. Den måles skarpere end før: arkets test
 * sammenlignede chip-HØJDER som stedfortræder for "én linje"; her aflæses linjeantallet
 * direkte af `TextLayoutResult`.
 *
 * `[UMÅLT]` — selve stepper-TRYKKET drives ikke her. `RepeatablePressBox` med
 * contentDescription på boksen (ikke på ikon-childet) leverer måleligt intet trin under
 * Robolectric; efterprøvet i `VolumeCockpitSupplierSheetTest` for præcis denne widget-form.
 * Trin-matematikken (Auto ↔ 0-grænsen, klemning ved 7) sidder som inline lambdaer i
 * `VolumeCockpitScreen.kt:454-473` og er dermed utestet — kandidatfund, ikke bygget om her.
 */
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

    private fun inputs(restDays: Int, trainingDays: Int) = ProgramVolumeInputs(
        days = (0 until trainingDays).map { DayInput(it.toLong(), "Dag $it", it, false) },
        slots = listOf(
            SlotInput(1, 1, "Bænkpres", listOf(MuscleGroup.CHEST), null, "9.0", 12, 0)
        ),
        restDaysPerRotation = restDays,
        blockType = BlockType.ACCUMULATION,
        weekInBlock = 1,
        hiddenMuscles = emptySet()
    )

    private fun setContent(
        restDays: Int,
        trainingDays: Int,
        editorHost: VolumeCockpitEditorHost?
    ) {
        val targets = mockk<MuscleGroupTargetRepository>(relaxed = true)
        every { targets.getAllTargetsFlow() } returns flowOf(mapOf(MuscleGroup.CHEST to 10))
        val vm = VolumeCockpitViewModel(targets, testDispatcher, SavedStateHandle())
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    VolumeCockpitScreen(
                        onBack = {},
                        host = FakeHost(MutableStateFlow(inputs(restDays, trainingDays))),
                        editorHost = editorHost,
                        vm = vm
                    )
                }
            }
        }
    }

    /** Linjeantallet aflæst af tekstens egen layout — ikke udledt af en højde. */
    private fun lineCount(node: SemanticsNodeInteraction): Int {
        val results = mutableListOf<TextLayoutResult>()
        node.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult]
            .action!!.invoke(results)
        return results.first().lineCount
    }

    // Rækkevidde: at `restDaysValueLabel` regner rigtigt er `RestDaysValueLabelTest`s job.
    // Denne test beviser at nogen KALDER den — at tallet når skærmen.
    @Test
    fun `Auto viser den resolvede vaerdi paa raekken`() {
        setContent(restDays = -1, trainingDays = 4, editorHost = FakeEditorHost())

        compose.onNodeWithText("Rest days").assertIsDisplayed()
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

    // #VC-10, arvet fra RotationChips -> RestDaysSheet -> denne række: "Auto" må aldrig
    // bryde til to linjer. Målt hvor det gør ondt — smalleste bredde, stor skrift.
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

    // Uden builder-bundet editorHost er rækken ren læsning: ingen steppere, og en linje
    // der siger hvor værdien så redigeres.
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
}
