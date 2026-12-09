package com.example.mymenuapp.ui.screens.training.program.create

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.testutil.MainDispatcherRule
import com.example.mymenuapp.ui.theme.IronLogTheme
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.serialization.json.Json
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** R5:UX-017 (Make active går gennem skærmens nav-lambda) og R5:UX-004 (Discard/Keep ved tomt navn). */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class ProgramBuilderScreenActionsTest {

    @get:Rule
    val compose = createComposeRule()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(UnconfinedTestDispatcher())

    private val builder = mockk<ProgramBuilderViewModel>(relaxed = true)
    private val navController = mockk<NavController>(relaxed = true)
    private val backStackEntry = mockk<NavBackStackEntry>(relaxed = true) {
        every { savedStateHandle } returns SavedStateHandle()
    }

    @Before
    fun setUp() {
        every { navController.currentBackStackEntry } returns backStackEntry
        every { builder.saveSuccess } returns MutableSharedFlow()
        every { builder.invalidInputEvent } returns MutableSharedFlow()
        every { builder.snackbarEvent } returns MutableSharedFlow()
        every { builder.canUndo } returns MutableStateFlow(false)
        every { builder.deleteConfirmDayId } returns MutableStateFlow<Long?>(null)
        every { builder.pendingRpeCustom } returns MutableStateFlow<PendingRpeCustom?>(null)
        every { builder.pendingAddExerciseDayId } returns MutableStateFlow<Long?>(null)
        every { builder.pendingReplaceDayId } returns MutableStateFlow<Long?>(null)
        every { builder.pendingReplaceSlotId } returns MutableStateFlow<Long?>(null)
        every { builder.exerciseRestSeconds } returns MutableStateFlow(emptyMap())
        every { builder.defaultRestTimerSeconds } returns MutableStateFlow(180)
        every { builder.volumeSummary } returns MutableStateFlow(
            VolumeSummary(
                rows = emptyList(),
                trainingDays = 0,
                restDays = 0,
                rotationDays = 7,
                totalPlannedSets = 0,
                onTarget = false,
                teaser = "",
                displayValue = "0 sets"
            )
        )
        every { builder.jsonParser } returns Json { ignoreUnknownKeys = true }
        every { builder.today } returns LocalDate.of(2026, 10, 29)
    }

    private fun show(
        state: ProgramBuilderUiState,
        onBack: () -> Unit = {},
        onActivateProgram: (Long) -> Unit = {}
    ) {
        every { builder.uiState } returns MutableStateFlow(state)
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ProgramBuilderScreen(
                        onBack = onBack,
                        onActivateProgram = onActivateProgram,
                        navController = navController,
                        viewModel = builder
                    )
                }
            }
        }
        compose.waitForIdle()
    }

    private fun namelessDraft() = ProgramBuilderUiState(
        programName = "",
        isDirty = true,
        canSave = false
    )

    private fun savedProgram() = ProgramBuilderUiState(
        programName = "PPL",
        originalProgramId = 7L,
        isNewProgram = false,
        originalIsActive = false,
        isDirty = false,
        canSave = true
    )

    private fun clickBackToPrograms() {
        val back = SemanticsMatcher("Back to Programs") { node ->
            node.config.getOrNull(SemanticsActions.OnClick)?.label == "Back to Programs"
        }
        compose.onNode(back).performClick()
        compose.waitForIdle()
    }

    @Test
    fun `leaving a nameless draft asks before throwing it away`() {
        show(namelessDraft())

        clickBackToPrograms()

        compose.onNodeWithText("Discard program?").assertExists()
        compose.onNodeWithText("This program has no name and no exercises, so it can't be saved.")
            .assertExists()
        compose.onNodeWithText("Discard").assertExists()
        compose.onNodeWithText("Keep").assertExists()
    }

    @Test
    fun `keeping the nameless draft stays in the builder`() {
        var backs = 0
        show(namelessDraft(), onBack = { backs++ })

        clickBackToPrograms()
        compose.onNodeWithText("Keep").performClick()
        compose.waitForIdle()

        compose.onAllNodesWithText("Discard program?").assertCountEquals(0)
        assertEquals(0, backs)
    }

    @Test
    fun `discarding the nameless draft leaves the builder`() {
        var backs = 0
        show(namelessDraft(), onBack = { backs++ })

        clickBackToPrograms()
        compose.onNodeWithText("Discard").performClick()
        compose.waitForIdle()

        assertEquals(1, backs)
    }

    @Test
    fun `make active hands the saved program to the screen's navigation callback`() {
        var activated: Long? = null
        every { builder.activateProgram(any()) } answers {
            firstArg<(Long) -> Unit>().invoke(7L)
        }
        show(savedProgram(), onActivateProgram = { activated = it })

        compose.onNodeWithText("Make active").performClick()
        compose.waitForIdle()

        assertEquals(7L, activated)
        verify(exactly = 1) { builder.activateProgram(any()) }
    }
}
