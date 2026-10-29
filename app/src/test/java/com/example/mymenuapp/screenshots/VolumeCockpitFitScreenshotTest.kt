package com.example.mymenuapp.screenshots

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
import com.example.mymenuapp.ui.screens.training.volume.VolumeCockpitScreen
import com.example.mymenuapp.ui.screens.training.volume.VolumeCockpitViewModel
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.captureRoboImage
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

/** Fit-gate: 360dp, worst-case-strenge, fontScale 1.3 → nul ellipsis/overlap/wrap;
 *  udfoldet leverandørrække må aldrig overskride skærmbredden. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h640dp-440dpi")
class VolumeCockpitFitScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private class FakeHost(private val flow: Flow<ProgramVolumeInputs>) : VolumeCockpitHost {
        override val programInputs: Flow<ProgramVolumeInputs> = flow
    }

    /** Worst-case: baseline 10 × ACC uge 3 (1.40) × 8-dages rotation (1.14) → target 16;
     *  band 12..20: CHEST 12 → "In band · −4 sets", QUADS 16 → "In band · On target", BACK 21 → "Above band · +5 sets";
     *  hver dag skal have en slot: tomme dage tæller ikke som træningsdage (R3:LOGIC-010c). */
    private fun inputs() = ProgramVolumeInputs(
        days = (0..4).map { DayInput(it.toLong(), "Dag $it", it, false) },
        slots = listOf(
            SlotInput(1, 1, "Bænkpres", listOf(MuscleGroup.CHEST), null, "9.0", 12, 0),
            SlotInput(2, 2, "Squat", listOf(MuscleGroup.QUADS), null, "9.0", 16, 0),
            SlotInput(3, 3, "Roning", listOf(MuscleGroup.BACK), null, "9.0", 21, 0),
            SlotInput(4, 4, "Roning", listOf(MuscleGroup.BACK), null, "9.0", 0, 1),
            SlotInput(5, 5, "Roning", listOf(MuscleGroup.BACK), null, "9.0", 0, 2),
            SlotInput(6, 6, "Roning", listOf(MuscleGroup.BACK), null, "9.0", 0, 3),
            SlotInput(7, 7, "Roning", listOf(MuscleGroup.BACK), null, "9.0", 0, 4)
        ),
        restDaysPerRotation = 3,
        blockType = BlockType.ACCUMULATION,
        weekInBlock = 3,
        hiddenMuscles = emptySet()
    )

    private fun setContent(dark: Boolean) {
        val targets = mockk<MuscleGroupTargetRepository>(relaxed = true)
        every { targets.getAllTargetsFlow() } returns flowOf(
            mapOf(MuscleGroup.CHEST to 10, MuscleGroup.QUADS to 10, MuscleGroup.BACK to 10)
        )
        val vm = VolumeCockpitViewModel(targets, testDispatcher, SavedStateHandle(), mockk(), mockk())
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    VolumeCockpitScreen(
                        onBack = {},
                        host = FakeHost(MutableStateFlow(inputs())),
                        editorHost = null,
                        vm = vm
                    )
                }
            }
        }
        compose.waitForIdle()
        vm.selectWeek(2)   // ACC uge 3 — ×1.40
    }

    private fun capture(name: String, dark: Boolean) {
        setContent(dark = dark)
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `fit light`() = capture("volume-cockpit-fit-light", dark = false)

    @Test
    fun `fit dark`() = capture("volume-cockpit-fit-dark", dark = true)

    @Config(sdk = [34], qualifiers = "w360dp-h640dp-440dpi", fontScale = 1.3f)
    @Test
    fun `fit light large font`() = capture("volume-cockpit-fit-light-large-font", dark = false)

    @Config(sdk = [34], qualifiers = "w360dp-h640dp-440dpi", fontScale = 1.3f)
    @Test
    fun `fit dark large font`() = capture("volume-cockpit-fit-dark-large-font", dark = true)

    /** Udfoldet leverandørrække skal ligge inden for skærmbredden (unclipped bounds).
     *  useUnmergedTree: klikbare rækker merger ellers deres tekst. */
    @Test
    fun `the expanded supplier row never overflows the screen at worst case`() {
        setContent(dark = false)
        compose.onNodeWithText("Quads").performScrollTo().performClick()
        val supplier = "Squat"
        val root = compose.onRoot().getUnclippedBoundsInRoot()
        val suppliers = compose.onAllNodesWithText(supplier, useUnmergedTree = true)
        assertTrue("forventede mindst 1 leverandør (Quads udfoldet), fandt ${suppliers.fetchSemanticsNodes().size}",
            suppliers.fetchSemanticsNodes().size >= 1)
        for (i in 0 until suppliers.fetchSemanticsNodes().size) {
            val b = suppliers[i].getUnclippedBoundsInRoot()
            assertTrue("leverandørrækken må ikke klippes: ${b.right} > ${root.right}",
                b.right.value <= root.right.value + 0.5f)
        }
    }
}
