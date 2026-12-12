package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.repository.MuscleGroupTargetRepository
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.volume.DayInput
import com.example.mymenuapp.domain.volume.ProgramVolumeInputs
import com.example.mymenuapp.domain.volume.SlotInput
import com.example.mymenuapp.testutil.MainDispatcherRule
import com.example.mymenuapp.ui.screens.training.volume.VolumeCockpitViewModel
import com.example.mymenuapp.ui.theme.IronLogTheme
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Cockpittet er en overlay: builderens feedback skal virke videre, og Retry skal gemme. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class ProgramBuilderCockpitFeedbackTest {

    @get:Rule
    val compose = createComposeRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val saveSuccessEvents = MutableSharedFlow<Long>(replay = 1)
    private val invalidInputEvents = MutableSharedFlow<Unit>(replay = 1)
    private val snackbarEvents = MutableSharedFlow<BuilderSnackbar>(replay = 1)

    private val haptic = RecordingHaptic()
    private val navController = mockk<NavController>(relaxed = true)
    private val builder = mockk<ProgramBuilderViewModel>(relaxed = true)

    // Rigtig tom handle: en relaxed mock returnerer Object for get<List<Long>>, som kaster i skærmen.
    private val backStackEntry = mockk<NavBackStackEntry>(relaxed = true) {
        every { savedStateHandle } returns SavedStateHandle()
    }

    private class RecordingHaptic : HapticFeedback {
        val types = mutableListOf<HapticFeedbackType>()
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            types.add(hapticFeedbackType)
        }
    }

    private fun inputs() = ProgramVolumeInputs(
        days = listOf(DayInput(1, "Dag 1", 0, false)),
        slots = listOf(
            SlotInput(1, 1, "Bænkpres", listOf(MuscleGroup.CHEST), null, "9.0", 16, 1)
        ),
        restDaysPerRotation = 3,
        blockType = BlockType.ACCUMULATION,
        weekInBlock = 3,
        hiddenMuscles = emptySet()
    )

    @Before
    fun setUp() {
        every { navController.currentBackStackEntry } returns backStackEntry
        every { builder.uiState } returns MutableStateFlow(
            ProgramBuilderUiState(showVolumeCockpit = true, programName = "PPL")
        )
        every { builder.saveSuccess } returns saveSuccessEvents
        every { builder.invalidInputEvent } returns invalidInputEvents
        every { builder.snackbarEvent } returns snackbarEvents
        every { builder.canUndo } returns MutableStateFlow(false)
        every { builder.pendingAddExerciseDayId } returns MutableStateFlow<Long?>(null)
        every { builder.pendingReplaceDayId } returns MutableStateFlow<Long?>(null)
        every { builder.pendingReplaceSlotId } returns MutableStateFlow<Long?>(null)
        every { builder.deleteConfirmDayId } returns MutableStateFlow<Long?>(null)
        every { builder.pendingRpeCustom } returns MutableStateFlow<PendingRpeCustom?>(null)
        every { builder.exerciseRestSeconds } returns MutableStateFlow<Map<Long, Int>>(emptyMap())
        every { builder.defaultRestTimerSeconds } returns MutableStateFlow(120)
        every { builder.volumeSummary } returns MutableStateFlow(
            VolumeSummary(emptyList(), 1, 3, 7, 16, false, "", "")
        )
        every { builder.programInputs } returns MutableStateFlow(inputs())
        every { builder.programId } returns flowOf(null)
    }

    private fun setContent() {
        val targets = mockk<MuscleGroupTargetRepository>(relaxed = true)
        every { targets.getAllTargetsFlow() } returns flowOf(mapOf(MuscleGroup.CHEST to 10))
        val cockpitVm = VolumeCockpitViewModel(
            targets, testDispatcher, SavedStateHandle(), mockk(), mockk()
        )
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                CompositionLocalProvider(LocalHapticFeedback provides haptic) {
                    ProgramBuilderScreen(
                        onBack = {},
                        onActivateProgram = {},
                        navController = navController,
                        viewModel = builder,
                        volumeCockpitViewModel = cockpitVm
                    )
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `a failed save in the cockpit offers a retry that saves`() {
        setContent()

        snackbarEvents.tryEmit(
            BuilderSnackbar("Autosave failed. Check storage and retry.", retry = RetryAction.SAVE)
        )
        compose.waitUntil {
            compose.onAllNodesWithText("Retry").fetchSemanticsNodes().isNotEmpty()
        }

        compose.onNodeWithText("Retry").performClick()
        compose.waitForIdle()

        verify(exactly = 1) { builder.onSave() }
    }

    @Test
    fun `a successful save reaches the cockpit frame via haptic without snackbar spam`() {
        setContent()

        saveSuccessEvents.tryEmit(42L)
        compose.waitUntil { haptic.types.isNotEmpty() }

        assertTrue(haptic.types.isNotEmpty())
        compose.onAllNodesWithText("Program saved").assertCountEquals(0)
    }

    @Test
    fun `invalid input still buzzes while the cockpit is open`() {
        setContent()

        invalidInputEvents.tryEmit(Unit)
        compose.waitUntil { haptic.types.isNotEmpty() }

        assertTrue(haptic.types.isNotEmpty())
    }

    @Test
    fun `undo in the cockpit still undoes`() {
        setContent()

        snackbarEvents.tryEmit(BuilderSnackbar("Deleted: Bænkpres", withUndo = true))
        compose.waitUntil {
            compose.onAllNodesWithText("Undo").fetchSemanticsNodes().isNotEmpty()
        }

        compose.onNodeWithText("Undo").performClick()
        compose.waitForIdle()

        verify(exactly = 1) { builder.undo() }
    }
}
