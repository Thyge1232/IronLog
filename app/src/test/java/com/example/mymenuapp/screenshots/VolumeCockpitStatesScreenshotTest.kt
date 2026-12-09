package com.example.mymenuapp.screenshots

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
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
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Loading (state == null — aldrig hvid flade) og all-hidden (alle muskler skjult). */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class VolumeCockpitStatesScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private class FakeHost(private val flow: Flow<ProgramVolumeInputs>) : VolumeCockpitHost {
        override val programInputs: Flow<ProgramVolumeInputs> = flow
    }

    /** En host der aldrig emitterer — inputs forbliver null → loading-tilstanden. */
    private fun neverHost() = FakeHost(flow { kotlinx.coroutines.awaitCancellation() })

    private fun inputs(allHidden: Boolean, deload: Boolean = false) = ProgramVolumeInputs(
        days = (0..4).map { DayInput(it.toLong(), "Dag $it", it, false) },
        slots = listOf(
            SlotInput(1, 1, "Bænkpres", listOf(MuscleGroup.CHEST), null, if (deload) "6.5" else "9.0", 12, 0)
        ),
        restDaysPerRotation = -1,
        blockType = if (deload) BlockType.DELOAD else BlockType.ACCUMULATION,
        weekInBlock = 1,
        hiddenMuscles = if (allHidden) MuscleGroup.entries.toSet() else emptySet()
    )

    private fun setContent(dark: Boolean, host: FakeHost, allHidden: Boolean) {
        val targets = mockk<MuscleGroupTargetRepository>(relaxed = true)
        every { targets.getAllTargetsFlow() } returns flowOf(mapOf(MuscleGroup.CHEST to 10))
        val vm = VolumeCockpitViewModel(targets, testDispatcher, SavedStateHandle(), mockk(), mockk())
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    VolumeCockpitScreen(
                        onBack = {},
                        host = host,
                        editorHost = FakeVolumeCockpitEditorHost(),
                        vm = vm
                    )
                }
            }
        }
    }

    @Test
    fun `loading light`() {
        setContent(dark = false, host = neverHost(), allHidden = false)
        compose.onRoot().captureRoboImage("src/test/screenshots/volume-cockpit-loading-light.png")
    }

    @Test
    fun `loading dark`() {
        setContent(dark = true, host = neverHost(), allHidden = false)
        compose.onRoot().captureRoboImage("src/test/screenshots/volume-cockpit-loading-dark.png")
    }

    @Test
    fun `loading names the volume skeleton instead of a bare spinner`() {
        setContent(dark = false, host = neverHost(), allHidden = false)
        compose.onNodeWithText("Loading volume…").assertExists()
    }

    @Test
    fun `all hidden light`() {
        setContent(dark = false, host = FakeHost(MutableStateFlow(inputs(allHidden = true))), allHidden = true)
        compose.onRoot().captureRoboImage("src/test/screenshots/volume-cockpit-all-hidden-light.png")
    }

    @Test
    fun `all hidden dark`() {
        setContent(dark = true, host = FakeHost(MutableStateFlow(inputs(allHidden = true))), allHidden = true)
        compose.onRoot().captureRoboImage("src/test/screenshots/volume-cockpit-all-hidden-dark.png")
    }

    @Test
    fun `all hidden state names hidden muscles and the full baseline count`() {
        setContent(dark = false, host = FakeHost(MutableStateFlow(inputs(allHidden = true))), allHidden = true)

        compose.onNodeWithText("No muscles visible").assertExists()
        compose.onNodeWithText("Unhide muscles to see your volume ledger").assertExists()
        compose.onNodeWithText("Show muscles").assertExists()
        compose.onNodeWithText("0 visible").assertExists()
        compose.onNodeWithText("No volume targets until muscles are added").assertDoesNotExist()
    }

    @Test
    fun `deload light`() {
        setContent(dark = false, host = FakeHost(MutableStateFlow(inputs(allHidden = false, deload = true))), allHidden = false)
        compose.onRoot().captureRoboImage("src/test/screenshots/volume-cockpit-deload-light.png")
    }

    @Test
    fun `deload dark`() {
        setContent(dark = true, host = FakeHost(MutableStateFlow(inputs(allHidden = false, deload = true))), allHidden = false)
        compose.onRoot().captureRoboImage("src/test/screenshots/volume-cockpit-deload-dark.png")
    }

    @Test
    fun `deload week shows calm recovery banner instead of alarming zero counts`() {
        setContent(dark = false, host = FakeHost(MutableStateFlow(inputs(allHidden = false, deload = true))), allHidden = false)

        compose.onNodeWithText("Recovery week").assertExists()
        compose.onNodeWithText("Deload week — sets under RPE 7 are not counted").assertExists()
        compose.onNodeWithText("0 muscles in band", substring = true).assertDoesNotExist()
        compose.onNodeWithText("with no volume", substring = true).assertDoesNotExist()
        compose.onNodeWithText("No counted sets this week").assertDoesNotExist()
    }

    /** LOGIC-015: dagslisten har egne hviledage — rækken er læsning, ikke en stepper. */
    private fun inputsWithRestDays() = inputs(allHidden = false).copy(
        days = inputs(allHidden = false).days + listOf(
            DayInput(7, "Hviledag", 7, true),
            DayInput(8, "Hviledag", 8, true)
        ),
        restDaysPerRotation = 3
    )

    @Test
    fun `rest days from the day list light`() {
        setContent(dark = false, host = FakeHost(MutableStateFlow(inputsWithRestDays())), allHidden = false)
        compose.onRoot().captureRoboImage("src/test/screenshots/volume-cockpit-rest-in-list-light.png")
    }

    @Test
    fun `rest days from the day list dark`() {
        setContent(dark = true, host = FakeHost(MutableStateFlow(inputsWithRestDays())), allHidden = false)
        compose.onRoot().captureRoboImage("src/test/screenshots/volume-cockpit-rest-in-list-dark.png")
    }
}
