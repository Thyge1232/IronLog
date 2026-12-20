package com.example.ironlog.screenshots

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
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
import com.example.ironlog.ui.screens.training.volume.TargetCalculationExample
import com.example.ironlog.ui.screens.training.volume.TargetCalculationInfoDialog
import com.example.ironlog.ui.screens.training.volume.VolumeCockpitScreen
import com.example.ironlog.ui.screens.training.volume.VolumeCockpitViewModel
import com.example.ironlog.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// Fixture: baseline 10 x ACC week 3 (x1.40) x 8-day rotation (1.14) -> target 16; the plan is the unscaled sets: CHEST 16 (In band), QUADS 12 (In band -4), BACK 0; every day needs a slot and empty days do not count as training days.
@OptIn(ExperimentalCoroutinesApi::class, ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class VolumeCockpitScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private class FakeHost(private val flow: Flow<ProgramVolumeInputs>) : VolumeCockpitHost {
        override val programInputs: Flow<ProgramVolumeInputs> = flow
    }

    private fun inputs() = ProgramVolumeInputs(
        days = (0..4).map { DayInput(it.toLong(), "Dag $it", it, false) },
        slots = listOf(
            SlotInput(1, 1, "Bænkpres", listOf(MuscleGroup.CHEST), null, "9.0", 16, 0),
            SlotInput(2, 2, "Squat", listOf(MuscleGroup.QUADS), null, "9.0", 12, 0),
            SlotInput(3, 3, "Roning", listOf(MuscleGroup.BACK), null, "9.0", 0, 0),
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
        vm.selectWeek(2)   // ACC week 3 - x1.40: the chain gets two factors
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    VolumeCockpitScreen(
                        onBack = {},
                        host = FakeHost(MutableStateFlow(inputs())),
                        editorHost = FakeVolumeCockpitEditorHost(),
                        vm = vm
                    )
                }
            }
        }
    }

    private fun capture(name: String, dark: Boolean) {
        setContent(dark = dark)
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `volume cockpit light`() = capture("volume-cockpit-light", dark = false)

    @Test
    fun `volume cockpit dark`() = capture("volume-cockpit-dark", dark = true)

    @Test
    fun `cockpit names the band tolerance and the zero volume count`() {
        setContent(dark = false)
        compose.waitForIdle()

        // CHEST 16 and QUADS 12 are in band 12-20; the other 9 muscles have 0 planned sets.
        compose.onNodeWithText("2 muscles in band (±20%, rounded outward)", useUnmergedTree = true)
            .assertExists()
        compose.onNodeWithText("8 muscles with no volume", useUnmergedTree = true)
            .assertExists()
    }

    @Test
    fun `band status and delta are named on the same line per row`() {
        setContent(dark = false)
        compose.waitForIdle()

        // CHEST 16/16 meets the target and QUADS 12/16 is in band 12-20; status and delta sit on the same line for both so "-4 sets" does not read as a contradiction.
        compose.onNodeWithText("In band · On target", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("In band · −4 sets", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `the cockpit shows the selected week as one line and no planned against target card`() {
        setContent(dark = false)
        compose.waitForIdle()

        // The selected week's numbers fit on one line, with no separate "Now: ." row.
        compose.onNodeWithText("Volume +40% · RPE 7.5 · 3 back-offs at 85%", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Now: ", substring = true, useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("Planned / target", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `cockpit explains planned sets and user example inside target calculation dialog (UX-19)`() {
        setContent(dark = false)
        compose.waitForIdle()

        // Lives in the (i) dialog together with the user's own number example, not in the top card.
        compose.onNodeWithText("Planned sets follow back-offs, not the multiplier").assertDoesNotExist()
        compose.onNodeWithContentDescription("How targets are calculated").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Planned sets follow back-offs, not the multiplier").assertExists()
        compose.onNodeWithText("Chest: 10 × 1.40 × (8÷7) = 16 sets").assertExists()
    }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `volume cockpit light large font`() = capture("volume-cockpit-light-large-font", dark = false)

    // The dialog shows the user's concrete example, the general formula and the back-off rule.
    private fun captureTargetCalculationDialog(name: String, dark: Boolean) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                TargetCalculationInfoDialog(
                    onDismiss = {},
                    example = TargetCalculationExample(
                        muscleName = "Chest",
                        baseline = 12,
                        blockMultiplier = 1.40f,
                        rotationDays = 8,
                        target = 19
                    )
                )
            }
        }
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `target calculation dialog names the three factors only (UX-038)`() {
        compose.setContent {
            IronLogTheme {
                TargetCalculationInfoDialog(onDismiss = {})
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("Total targets", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Progression intensity", substring = true).assertDoesNotExist()
        compose.onNodeWithText("the stepper edits this baseline", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Block: Volume ±% for the selected cycle week.", substring = true).assertExists()
        compose.onNodeWithText("Rotation: Scales with the rotation length (days ÷ 7).", substring = true).assertExists()
    }

    @Test
    fun `target calculation dialog light`() =
        captureTargetCalculationDialog("volume-target-calculation-light", dark = false)

    @Test
    fun `target calculation dialog dark`() =
        captureTargetCalculationDialog("volume-target-calculation-dark", dark = true)
}
