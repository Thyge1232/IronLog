package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.height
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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// Skærm-tilstandstests: cyklus-kort, periodization-panel, rækker, ZERO VOLUME, empty state, supplier-ark.
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class VolumeCockpitUiStateTest {

    @get:Rule
    val compose = createComposeRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private class FakeHost(private val flow: Flow<ProgramVolumeInputs>) : VolumeCockpitHost {
        override val programInputs: Flow<ProgramVolumeInputs> = flow
    }

    private class RecordingEditorHost : VolumeCockpitEditorHost {
        val weekIndexes = mutableListOf<Int>()

        override fun setRestDaysPerRotation(days: Int) {}
        override fun requestFocusDay(dayId: Long, slotId: Long) {}
        override fun setProgramWeekIndex(cycleIndex: Int) { weekIndexes += cycleIndex }
    }

    /** Baseline 10 × ACC u. 3 (×1.40) × 8-dages rotation (1.14) → target 16, bånd 12–20.
     *  Planen er de uskalerede sæt: CHEST 16 → IN BAND; QUADS 8 → UNDER; BACK 0 → ZERO VOLUME.
     *  Hver dag skal have en slot: tomme dage tæller ikke som træningsdage (R3:LOGIC-010c). */
    private fun inputs(allHidden: Boolean = false, restDays: Int = 3) = ProgramVolumeInputs(
        days = (0..4).map { DayInput(it.toLong(), "Dag $it", it, false) },
        slots = listOf(
            SlotInput(1, 1, "Bænkpres", listOf(MuscleGroup.CHEST), null, "9.0", 16, 0),
            SlotInput(2, 2, "Squat", listOf(MuscleGroup.QUADS), null, "9.0", 8, 0),
            SlotInput(3, 3, "Roning", listOf(MuscleGroup.BACK), null, "9.0", 0, 0),
            SlotInput(4, 4, "Roning", listOf(MuscleGroup.BACK), null, "9.0", 0, 1),
            SlotInput(5, 5, "Roning", listOf(MuscleGroup.BACK), null, "9.0", 0, 2),
            SlotInput(6, 6, "Roning", listOf(MuscleGroup.BACK), null, "9.0", 0, 3),
            SlotInput(7, 7, "Roning", listOf(MuscleGroup.BACK), null, "9.0", 0, 4)
        ),
        restDaysPerRotation = restDays,
        blockType = BlockType.ACCUMULATION,
        weekInBlock = 3,
        hiddenMuscles = if (allHidden) MuscleGroup.entries.toSet() else emptySet()
    )

    private fun setContent(
        weekIndex: Int = 2,
        allHidden: Boolean = false,
        editorHost: VolumeCockpitEditorHost? = null,
        onBack: () -> Unit = {},
        restDays: Int = 3
    ) {
        val targets = mockk<MuscleGroupTargetRepository>(relaxed = true)
        every { targets.getAllTargetsFlow() } returns flowOf(
            mapOf(MuscleGroup.CHEST to 10, MuscleGroup.QUADS to 10, MuscleGroup.BACK to 10)
        )
        val vm = VolumeCockpitViewModel(targets, testDispatcher, SavedStateHandle(), mockk(), mockk())
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    VolumeCockpitScreen(
                        onBack = onBack,
                        host = FakeHost(MutableStateFlow(inputs(allHidden, restDays))),
                        editorHost = editorHost,
                        vm = vm
                    )
                }
            }
        }
        // FUS-6: bind() nulstiller ugen til programmets position ved åbning — tests vælger
        // ugen EFTER komposition, ellers overskriver nulstillingen deres valg.
        compose.waitForIdle()
        vm.selectWeek(weekIndex)
    }

    // ── Cyklus-kortet ────────────────────────────────────────────────────

    @Test
    fun `the planned against target card is gone`() {
        setContent(weekIndex = 0)
        compose.onNodeWithText("Block Status").assertDoesNotExist()
        compose.onNodeWithText("RPE\u00A07").assertDoesNotExist()
        compose.onNodeWithText("Planned / target").assertDoesNotExist()
        compose.onNodeWithText("24 / 26").assertDoesNotExist()
        compose.onNodeWithText("Cycle & block").assertIsDisplayed()
    }

    @Test
    fun `selecting another week names the inspected week against the program week`() {
        setContent(weekIndex = 2)
        compose.onNodeWithText("Viewing", substring = true).assertDoesNotExist()

        compose.onNodeWithContentDescription("Next week").performClick()

        compose.onNodeWithText("Viewing", substring = true).assertExists()
        compose.onNodeWithText("program at", substring = true).assertExists()
    }

    // ── Periodiseringslinjen (#116) ──────────────────────────────────────

    @Test
    fun `the cycle card shows one week line instead of the periodization panel`() {
        setContent(editorHost = RecordingEditorHost())
        compose.onAllNodesWithText("Volume +40% · RPE", substring = true).onFirst().assertExists()
        compose.onNodeWithText("Now:", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Advance to week", substring = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("Intensification").assertDoesNotExist()
        compose.onNodeWithText("Set as current").assertDoesNotExist()
    }

    @Test
    fun `the week line stays without an editor host but cannot write`() {
        setContent(editorHost = null)
        compose.onNodeWithContentDescription("Next week").performClick()

        compose.onAllNodesWithText("· RPE", substring = true).onFirst().assertExists()
        compose.onNodeWithText("Set as current").assertDoesNotExist()
    }

    @Test
    fun `set as current writes the inspected week as a cycle index`() {
        val host = RecordingEditorHost()
        setContent(weekIndex = 2, editorHost = host)

        compose.onNodeWithContentDescription("Next week").performClick()
        compose.onNodeWithText("Set as current").performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(listOf(3), host.weekIndexes)
    }

    // ── Rækkerne ─────────────────────────────────────────────────────────

    @Test
    fun `rows show muscle name fraction and delta`() {
        setContent()   // ACC u. 3 — target 16
        // Rækkerne ligger på fold-grænsen i LazyColumn'en — scroll til hver assertion,
        // ellers er rækken uden for viewporten.
        compose.onNodeWithText("Chest").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("16 / 16").assertIsDisplayed()
        // #76: uden aktive data (intet program) står der "—", ikke et gammelt rotationstal.
        compose.onAllNodesWithText("Actual —", useUnmergedTree = true).onFirst().assertExists()
        compose.onAllNodesWithText("In band · On target").onFirst().assertIsDisplayed()   // status + delta i ét svar
        compose.onNodeWithText("Quads").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("8 / 16").assertIsDisplayed()
        // Kortet er højere end viewporten — række og delta kan ikke altid være synlige
        // samtidig; eksistens er kravet her, visning hører til goldens. Minus-tegn-agnostisk.
        // Assert delta FØR videre scroll: LazyColumn'en disposer rækker uden for vinduet.
        compose.onAllNodesWithText("Under band · −8 sets", useUnmergedTree = true)
            .onFirst().assertExists()
        compose.onNodeWithText("1 muscle in band (±20%, rounded outward)").performScrollTo().assertIsDisplayed()
    }

    // Kæde-/BAND-linjen er fjernet fra LedgerRowView ved ejerens beslutning 2026-08-26.
    // Vagten nedenfor beviser at fjernelsen ikke kan fortrydes tavst.
    @Test
    fun `expanding a row reveals the suppliers without a chain line`() {
        setContent()
        compose.onNodeWithText("Quads").performClick()
        compose.onNodeWithText("Squat").assertIsDisplayed()
        compose.onNodeWithText("Dag 0 · 8\u00A0sets").assertIsDisplayed()
        compose.onAllNodesWithText("BAND", substring = true, useUnmergedTree = true)
            .assertCountEquals(0)
    }

    // A11Y-009: rækken er en knap; uden stateDescription hører TalkBack kun tallene.
    @Test
    fun `a ledger row tells whether it is expanded`() {
        setContent()
        val collapsed = SemanticsMatcher.expectValue(
            SemanticsProperties.StateDescription, "Collapsed"
        )
        val expanded = SemanticsMatcher.expectValue(
            SemanticsProperties.StateDescription, "Expanded"
        )

        compose.onNodeWithText("Quads").assert(collapsed)
        compose.onNodeWithText("Quads").performClick()
        compose.onNodeWithText("Quads").assert(expanded)
    }

    // ── ZERO VOLUME-gruppen ──────────────────────────────────────────────

    @Test
    fun `zero rows collapse into one group line`() {
        setContent()
        compose.onNodeWithText("8 muscles with no volume", substring = true).assertIsDisplayed()
        compose.onAllNodesWithText("Under band · 0 sets").assertCountEquals(0)
    }

    // ── Empty state ──────────────────────────────────────────────────────

    @Test
    fun `the Baselines row opens the editor in place`() {
        val editorHost = RecordingEditorHost()
        setContent(allHidden = true, editorHost = editorHost)

        // UX-041: én indgang til baselines — rækken, ikke topbaren eller tomtilstanden.
        compose.onNodeWithText("No muscles visible").assertIsDisplayed()
        compose.onNodeWithText("Unhide muscles to see your volume ledger").assertIsDisplayed()
        compose.onNodeWithText("Planned / target").assertDoesNotExist()
        compose.onNodeWithText("No volume targets until muscles are added").assertDoesNotExist()
        compose.onNodeWithText("0 visible").assertExists()
        compose.onNodeWithText("Edit baselines").assertDoesNotExist()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Baselines"))
        compose.onNodeWithText("Baselines").performClick()

        compose.onNodeWithText("Weekly baselines").assertIsDisplayed()
    }

    @Test
    fun `empty state Show muscles CTA opens Weekly baselines`() {
        setContent(allHidden = true, editorHost = RecordingEditorHost())

        compose.onNodeWithText("Show muscles").performClick()

        compose.onNodeWithText("Weekly baselines").assertIsDisplayed()
    }

    @Test
    fun `the empty ledger shows no band line (UX-041)`() {
        setContent(allHidden = true, editorHost = null)

        compose.onNodeWithText("muscles in band", substring = true).assertDoesNotExist()
    }

    // ── Synlighedslinjen, A2-3 ─────────────────────────────────────────────

    @Test
    fun `visibility line appears only when muscles are hidden`() {
        val inputs = inputs().copy(hiddenMuscles = setOf(MuscleGroup.BACK))
        val targets = mockk<MuscleGroupTargetRepository>(relaxed = true)
        every { targets.getAllTargetsFlow() } returns flowOf(
            mapOf(MuscleGroup.CHEST to 10, MuscleGroup.QUADS to 10, MuscleGroup.BACK to 10)
        )
        val vm = VolumeCockpitViewModel(targets, testDispatcher, SavedStateHandle(), mockk(), mockk())
        vm.selectWeek(2)
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    VolumeCockpitScreen(
                        onBack = {},
                        host = FakeHost(MutableStateFlow(inputs)),
                        editorHost = null,
                        vm = vm
                    )
                }
            }
        }
        compose.onNodeWithText("1 muscle hidden")
            .assertIsDisplayed()
    }

    // ── Supplier-arket ────────────────────────────────────────────────────

    @Test
    fun `tapping a supplier opens the set editor sheet`() {
        setContent(editorHost = RecordingEditorHost())   // arket kræver en editor-host
        compose.onNodeWithText("Chest").performClick()        // udfold CHEST
        compose.onNodeWithText("Bænkpres").performClick()     // åbn leverandør-arket
        compose.mainClock.advanceTimeBy(1_000)                // ModalBottomSheet-animationen
        // Arket komponerer i sit eget vindue — eksistens er kravet, ikke pixel-placering.
        compose.onNodeWithText("Planned sets").assertExists()
        compose.onNodeWithText("Done").performClick()
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("Planned sets").assertDoesNotExist()
    }

    // ── Touch targets, #VC-14 ─────────────────────────────────────────────

    // #VC-14: ZERO VOLUME-linjen og leverandør-rækken skal nå 48dp-minimum.
    @Test
    fun `both secondary tap targets are at least 48dp tall`() {
        setContent(editorHost = RecordingEditorHost())

        val zeroGroup = compose.onNodeWithText("8 muscles with no volume", substring = true)
            .getUnclippedBoundsInRoot()
        assertTrue("ZERO VOLUME-linjen måler ${zeroGroup.height}", zeroGroup.height.value >= 48f)

        compose.onNodeWithText("Chest").performClick()   // udfold — leverandøren vises kun der
        val supplier = compose.onNodeWithText("Bænkpres").getUnclippedBoundsInRoot()
        assertTrue("leverandør-rækken måler ${supplier.height}", supplier.height.value >= 48f)
    }

    // UX-030: baseline er ugentlig, cockpittets target pr. rotation — dialogen navngiver begge.
    @Test
    fun `calculation dialog names the baseline and the target unit`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                TargetCalculationInfoDialog(onDismiss = {})
            }
        }

        compose.onNodeWithText("weekly baselines", substring = true).assertExists()
        compose.onNodeWithText("per rotation", substring = true).assertExists()
        compose.onNodeWithText("Planned sets follow back-offs, not the multiplier").assertExists()
    }
}
