package com.example.mymenuapp.ui.screens.training.volume

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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

/** Supplier sheet starts on counted sets; Done closes without writing. Stepper injection is [UMÅLT] under Robolectric. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class VolumeCockpitSupplierSheetTest {

    @get:Rule
    val compose = createComposeRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private class FakeHost(private val flow: Flow<ProgramVolumeInputs>) : VolumeCockpitHost {
        override val programInputs: Flow<ProgramVolumeInputs> = flow
    }

    private class RecordingEditorHost : VolumeCockpitEditorHost {
        val setUpdates = mutableListOf<Triple<Long, Long, Int>>()
        override fun setRestDaysPerRotation(days: Int) {}
        override fun requestFocusDay(dayId: Long, slotId: Long) {}
        override fun updateSlotSets(dayId: Long, slotId: Long, newSets: Int) {
            setUpdates.add(Triple(dayId, slotId, newSets))
        }
    }

    private fun inputs() = ProgramVolumeInputs(
        days = (0..4).map { DayInput(it.toLong(), "Dag $it", it, false) },
        slots = listOf(
            SlotInput(1, 1, "Bænkpres", listOf(MuscleGroup.CHEST), null, "9.0", 16, 0),
            SlotInput(2, 2, "Squat", listOf(MuscleGroup.QUADS), null, "9.0", 8, 0),
            SlotInput(3, 3, "Roning", listOf(MuscleGroup.BACK), null, "9.0", 0, 0)
        ),
        restDaysPerRotation = 3,
        blockType = BlockType.ACCUMULATION,
        weekInBlock = 3,
        hiddenMuscles = emptySet()
    )

    private fun setContent(host: RecordingEditorHost) {
        val targets = mockk<MuscleGroupTargetRepository>(relaxed = true)
        every { targets.getAllTargetsFlow() } returns flowOf(
            mapOf(MuscleGroup.CHEST to 10, MuscleGroup.QUADS to 10, MuscleGroup.BACK to 10)
        )
        val vm = VolumeCockpitViewModel(targets, testDispatcher, SavedStateHandle(), mockk(), mockk())
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    VolumeCockpitScreen(
                        onBack = {},
                        host = FakeHost(MutableStateFlow(inputs())),
                        editorHost = host,
                        vm = vm
                    )
                }
            }
        }
    }

    private fun openSheet(muscle: String, exercise: String) {
        compose.onNodeWithText(muscle).performClick()
        compose.onNodeWithText(exercise).performClick()
        compose.mainClock.advanceTimeBy(1_000)   // ModalBottomSheet-vinduet
        compose.onNodeWithText("Planned sets").assertExists()
    }

    @Test
    fun `the sheet opens on the supplier's counted sets`() {
        setContent(RecordingEditorHost())

        openSheet("Chest", "Bænkpres")
        compose.onNodeWithText("16").assertExists()

        compose.onNodeWithText("Done").performClick()
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("Planned sets").assertDoesNotExist()
    }

    @Test
    fun `DONE closes the sheet without writing`() {
        val host = RecordingEditorHost()
        setContent(host)

        openSheet("Quads", "Squat")
        compose.onAllNodesWithText("8").onFirst().assertExists()

        compose.onNodeWithText("Done").performClick()
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("Planned sets").assertDoesNotExist()

        // Skrivning sker kun på stepper-tryk, aldrig på DONE (jf. klassedokumentationen).
        assertEquals(0, host.setUpdates.size)
    }

    @Test
    fun `sheet shows live muscle bar that updates when sets change`() {
        val flow = MutableStateFlow(inputs())
        val host = object : VolumeCockpitEditorHost {
            override fun setRestDaysPerRotation(days: Int) {}
            override fun requestFocusDay(dayId: Long, slotId: Long) {}
            override fun updateSlotSets(dayId: Long, slotId: Long, newSets: Int) {
                flow.value = flow.value.copy(
                    slots = flow.value.slots.map {
                        if (it.slotId == slotId) it.copy(declaredSets = newSets) else it
                    }
                )
            }
        }
        val targets = mockk<MuscleGroupTargetRepository>(relaxed = true)
        every { targets.getAllTargetsFlow() } returns flowOf(
            mapOf(MuscleGroup.CHEST to 10, MuscleGroup.QUADS to 20, MuscleGroup.BACK to 10)
        )
        val vm = VolumeCockpitViewModel(targets, testDispatcher, SavedStateHandle(), mockk(), mockk())
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    VolumeCockpitScreen(
                        onBack = {},
                        host = FakeHost(flow),
                        editorHost = host,
                        vm = vm
                    )
                }
            }
        }

        openSheet("Quads", "Squat")
        compose.onNodeWithText("Quads: 8 / 16 sets · Under band").assertExists()

        host.updateSlotSets(0L, 2L, 12)
        compose.waitForIdle()

        compose.onNodeWithText("Quads: 8 → 12 / 16 sets · In band").assertExists()
    }
}
