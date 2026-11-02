package com.example.mymenuapp.ui.screens.training.program.create

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.ui.screens.training.log.ProgramPeriodization
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", application = Application::class)
class ProgramBuilderAdvanceDialogTest {

    @get:Rule
    val compose = createComposeRule()

    private val weekOne = ProgramPeriodization(
        programId = 1L,
        programName = "A1",
        blockType = BlockType.ACCUMULATION,
        weekInBlock = 1,
        currentWeek = 1,
        progressionScheme = "RPE-based"
    )

    private fun show(
        current: ProgramPeriodization,
        onConfirm: () -> Unit = {},
        onDismiss: () -> Unit = {},
        onEdit: () -> Unit = {}
    ) {
        compose.setContent {
            IronLogTheme {
                AdvancePeriodizationDialog(
                    current = current,
                    onConfirm = onConfirm,
                    onDismiss = onDismiss,
                    onEdit = onEdit
                )
            }
        }
    }

    @Test
    fun `advance names the next week metrics before anything is applied`() {
        var confirmed = false
        show(weekOne, onConfirm = { confirmed = true })

        compose.onNodeWithText("Advance to week 2?").assertExists()
        compose.onNodeWithText("Block sync lifts: top set RPE 7 → 7.5, 2 back-offs at 85%.", substring = true).assertExists()
        compose.onNodeWithText("Weekly set targets per muscle: +14%.", substring = true).assertExists()
        compose.onNodeWithText("Other exercises keep their own plan.", substring = true).assertExists()
        compose.onNodeWithText("Completes", substring = true).assertDoesNotExist()
        assertFalse("ugen må ikke være anvendt før bekræftelse", confirmed)

        compose.onNodeWithText("Advance").performSemanticsAction(SemanticsActions.OnClick)

        assertTrue("bekræftelsen skal kalde onAdvance", confirmed)
    }

    @Test
    fun `change week opens editing without dismissing`() {
        var dismissed = false
        var edited = false
        show(weekOne, onDismiss = { dismissed = true }, onEdit = { edited = true })

        compose.onNodeWithText("Change week…").performSemanticsAction(SemanticsActions.OnClick)

        assertTrue("Change week… skal åbne redigeringen", edited)
        assertFalse("Change week… må ikke gå gennem scrim-stien", dismissed)
    }

    @Test
    fun `block rollover changes only exercises on the block scheme`() {
        show(weekOne.copy(weekInBlock = 4))

        compose.onNodeWithText("Advance to Intensification week 1?").assertExists()
        compose.onNodeWithText("Block sync lifts: top set RPE 8 → 8, 2 back-offs at 85%.", substring = true).assertExists()
        compose.onNodeWithText("Weekly set targets per muscle: −20%.", substring = true).assertExists()
        compose.onNodeWithText("Other exercises keep their own plan.", substring = true).assertExists()
        compose.onNodeWithText("Completes", substring = true).assertDoesNotExist()
        compose.onNodeWithText("All exercises change", substring = true).assertDoesNotExist()
    }
}
