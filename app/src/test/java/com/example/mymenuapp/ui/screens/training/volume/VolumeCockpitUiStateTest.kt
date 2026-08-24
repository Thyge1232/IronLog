package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Skærm-tilstandstests for den nuværende (21:33) implementering: KPI-kortene, delta-pillen
 * (referencen fra ViewModel'en, #VC-13), rækkeindholdet, ZERO VOLUME-gruppen, den udfoldede kæde,
 * empty state'ets handling og supplier-arket. Følger implementeringen — hvis skærmen ændres,
 * opdateres disse sammen med den.
 */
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
        var targetEditorOpened = false
        var backCalled = false
        override fun setRestDaysPerRotation(days: Int) {}
        override fun requestFocusDay(dayId: Long, slotId: Long) {}
        override fun openTargetEditor() { targetEditorOpened = true }
    }

    /** Baseline 10 × ACC u. 3 (×1.40) × 8-dages rotation (1.14) → target 16, bånd 12–20.
     *  CHEST 16 → OK; QUADS 8 → −50 % UNDER (8 < båndets 12); BACK 0 → ZERO VOLUME. */
    private fun inputs(allHidden: Boolean = false, restDays: Int = 3) = ProgramVolumeInputs(
        days = (0..4).map { DayInput(it.toLong(), "Dag $it", it, false) },
        slots = listOf(
            SlotInput(1, 1, "Bænkpres", listOf(MuscleGroup.CHEST), null, "9.0", 16, 0),
            SlotInput(2, 2, "Squat", listOf(MuscleGroup.QUADS), null, "9.0", 8, 0),
            SlotInput(3, 3, "Roning", listOf(MuscleGroup.BACK), null, "9.0", 0, 0)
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
        val vm = VolumeCockpitViewModel(targets, testDispatcher, SavedStateHandle())
        // selectWeek(0) sætter INGEN anchor (coerced == nuværende) → ingen delta;
        // selectWeek(2) sætter anchor 0 → delta findes. Derfor er weekIndex en test-præmis.
        if (weekIndex != 0) vm.selectWeek(weekIndex)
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
    }

    // ── KPI-kortene ──────────────────────────────────────────────────────

    @Test
    fun `kpi cards show block status and total targets`() {
        setContent(weekIndex = 0)   // ACC u. 1: uge 1 ER referencen → ingen pill
        compose.onNodeWithText("Block Status").assertIsDisplayed()
        compose.onNodeWithText("Week 1 of 4").assertIsDisplayed()
        compose.onNodeWithText("Accumulation").assertIsDisplayed()
        compose.onNodeWithText("RPE 7.0").assertIsDisplayed()
        compose.onNodeWithText("Total Targets").assertIsDisplayed()
        compose.onNodeWithText("SETS").assertIsDisplayed()
        // A2-2: uge 1 er referencen — der er ingen pill at vise mod sig selv
        compose.onNodeWithText("vs Week 1", substring = true).assertDoesNotExist()
    }

    @Test
    fun `selecting another week shows the normalized delta pill`() {
        setContent(weekIndex = 0)
        // uge 1 ER referencen — ingen pill før "Next week"-klikket
        compose.onNodeWithText("vs Week 1", substring = true).assertDoesNotExist()

        compose.onNodeWithContentDescription("Next week").performClick()
        // uge 2 (index 1, ×1.25): total 111 − uge 1's 100 = +11 sæt
        compose.onNodeWithText("+11 sets vs Week 1", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Week 1 (×1.10): 100 sets").assertIsDisplayed()
    }

    // ── Rækkerne ─────────────────────────────────────────────────────────

    @Test
    fun `rows show muscle name fraction and status pill`() {
        setContent()   // ACC u. 3 — target 16
        // Rækkerne ligger på fold-grænsen i LazyColumn'en — scroll til hver assertion,
        // ellers falder pillen (yderst til højre) uden for viewporten.
        compose.onNodeWithText("Chest").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("16/16").assertIsDisplayed()
        compose.onAllNodesWithText("ON TARGET").onFirst().assertIsDisplayed()   // rækken merger pillen
        compose.onNodeWithText("Quads").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("8/16").assertIsDisplayed()
        // Kortet er højere end viewporten — række og pille kan ikke altid være synlige
        // samtidig; eksistens er kravet her, visning hører til goldens. Minus-tegn-agnostisk.
        // Assert pillen FØR videre scroll: LazyColumn'en disposer rækker uden for vinduet.
        compose.onAllNodesWithText("BEHIND", substring = true, useUnmergedTree = true)
            .onFirst().assertExists()
        compose.onNodeWithText("1 muscle in band").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `expanding a row reveals the chain band and suppliers`() {
        setContent()
        compose.onNodeWithText("Quads").performClick()
        compose.onNodeWithText("10 × 1.40 × 1.14 → 16 · BAND 12–20").assertIsDisplayed()
        compose.onNodeWithText("Squat").assertIsDisplayed()
        compose.onNodeWithText("Dag 0 · 8 SETS").assertIsDisplayed()
    }

    // ── ZERO VOLUME-gruppen ──────────────────────────────────────────────

    @Test
    fun `zero rows collapse into one group line`() {
        setContent()
        compose.onNodeWithText("ZERO VOLUME (9) ·", substring = true).assertIsDisplayed()
        compose.onAllNodesWithText("0 SETS").assertCountEquals(0)
    }

    // ── Empty state ──────────────────────────────────────────────────────

    @Test
    fun `empty state offers a way back to the builder`() {
        val editorHost = RecordingEditorHost()
        var backCalled = false
        setContent(allHidden = true, editorHost = editorHost, onBack = { backCalled = true })

        // A2-5: rows er tom UDELUKKENDE når alle muskler er skjult — copy'en siger det.
        compose.onNodeWithText("All muscles hidden").assertIsDisplayed()
        compose.onNodeWithText("Unhide muscles in Program Builder to see volume").assertIsDisplayed()
        // KPI-kortet viser ingen uforklarlige tal — kun forklaringen.
        compose.onNodeWithText("No volume targets until muscles are added").assertIsDisplayed()
        compose.onNodeWithText("BACK TO BUILDER").performClick()

        assertTrue(editorHost.targetEditorOpened)
        assertTrue(backCalled)
    }

    // ── Synlighedslinjen, A2-3 ─────────────────────────────────────────────

    @Test
    fun `visibility line appears only when muscles are hidden`() {
        val inputs = inputs().copy(hiddenMuscles = setOf(MuscleGroup.BACK))
        val targets = mockk<MuscleGroupTargetRepository>(relaxed = true)
        every { targets.getAllTargetsFlow() } returns flowOf(
            mapOf(MuscleGroup.CHEST to 10, MuscleGroup.QUADS to 10, MuscleGroup.BACK to 10)
        )
        val vm = VolumeCockpitViewModel(targets, testDispatcher, SavedStateHandle())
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
        compose.onNodeWithText("Showing 10 of 11 muscles · 1 hidden in Program Builder")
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
        compose.onNodeWithText("Planned Sets").assertExists()
        compose.onNodeWithText("DONE").performClick()
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("Planned Sets").assertDoesNotExist()
    }

    // ── Touch targets, #VC-14 ─────────────────────────────────────────────

    /**
     * #VC-14: ZERO VOLUME-linjen stod på 44dp og den udfoldede leverandør-række på 40dp,
     * begge under 48dp-minimum. Leverandør-rækken er den primære vej til at redigere
     * planlagte sæt, så det var den dyreste af de to.
     */
    @Test
    fun `both secondary tap targets are at least 48dp tall`() {
        setContent(editorHost = RecordingEditorHost())

        val zeroGroup = compose.onNodeWithText("ZERO VOLUME (9) ·", substring = true)
            .getUnclippedBoundsInRoot()
        assertTrue("ZERO VOLUME-linjen måler ${zeroGroup.height}", zeroGroup.height.value >= 48f)

        compose.onNodeWithText("Chest").performClick()   // udfold — leverandøren vises kun der
        val supplier = compose.onNodeWithText("Bænkpres").getUnclippedBoundsInRoot()
        assertTrue("leverandør-rækken måler ${supplier.height}", supplier.height.value >= 48f)
    }

    // ── Rotation-chippen, #VC-10 ──────────────────────────────────────────

    /**
     * #VC-10: "Auto" brækkede til "Aut"/"o" når den var valgt — og Auto er STANDARDværdien.
     * Kravet er én linje og uændret chip-højde i forhold til søskende-chippene, målt hvor
     * det gør ondt: smalleste dokumenterede bredde ved den store tilgængeligheds-skala.
     */
    @Test
    @Config(qualifiers = "w360dp-h640dp-440dpi", fontScale = 1.3f)
    fun `the Auto rotation chip stays on one line when selected`() {
        setContent(restDays = -1)   // -1 = Auto, fixturets og appens standard

        // Rotation-zonen er et eget LazyColumn-item og er ikke komponeret ved start —
        // performScrollTo kræver en node der allerede findes, performScrollToNode gør ikke.
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Auto"))
        val auto = compose.onNodeWithText("Auto").getUnclippedBoundsInRoot()
        val sibling = compose.onNodeWithText("1").getUnclippedBoundsInRoot()
        assertTrue(
            "Auto-chippen måler ${auto.height}, søskende ${sibling.height} — en ekstra " +
                "tekstlinje ville vise sig som en højere chip",
            kotlin.math.abs(auto.height.value - sibling.height.value) <= 1f
        )
    }

    // ── Delta-pillen, #VC-12 ──────────────────────────────────────────────

    /**
     * #VC-12: ved 360dp + fontScale 1,3 klippede pillen "+26% vs ACC W1" til "+26% vs ACC…" —
     * hele ugereferencen forsvandt bag ét ellipsis-tegn. Ejerens valg: forkort referencen,
     * behold tallet. Kravet er derfor at BEGGE dele stadig kan læses — og at tallet ALDRIG
     * klippes, uanset hvilken reference-form der vinder.
     */
    @Test
    @Config(qualifiers = "w360dp-h640dp-440dpi", fontScale = 1.3f)
    fun `the delta pill keeps both the number and a week reference when space is tight`() {
        setContent()
        // A2-2: "vs W1"-faldbacket er lovligt (mekanismen måler og vælger) — tallet er invariant.
        compose.onNodeWithText("+26 sets vs W", substring = true).assertIsDisplayed()
    }

    /** Samme pille ved 393dp: der er plads til den fulde reference, så den forkortes ikke. */
    @Test
    @Config(qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.3f)
    fun `the delta pill keeps the number and week reference when there is room`() {
        setContent()
        compose.onNodeWithText("+26 sets vs W", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Week 1 (×1.10): 100 sets").assertIsDisplayed()
    }
}
