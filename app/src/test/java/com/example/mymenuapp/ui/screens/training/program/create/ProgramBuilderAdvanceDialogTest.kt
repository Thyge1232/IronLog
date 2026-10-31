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
import org.junit.Assert.assertEquals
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
        compose.onNodeWithText("Accumulation week 1 → week 2", substring = true).assertExists()
        compose.onNodeWithText("Completes", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Targets rise ×1.10 → ×1.25. Planned exercises stay the same;", substring = true).assertExists()
        compose.onNodeWithText("block-scheme top-set RPE 7 → 7.5", substring = true).assertExists()
        compose.onNodeWithText("2 × 85% back-offs", substring = true).assertExists()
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
    fun `change block opens editing from the periodization sheet`() {
        compose.setContent {
            IronLogTheme {
                ProgramPeriodizationSheet(
                    current = weekOne.copy(weekInBlock = 4),
                    onDismiss = {},
                    onSave = { _, _, _ -> }
                )
            }
        }

        compose.onNodeWithText("Change block or week…").performSemanticsAction(SemanticsActions.OnClick)

        compose.onNodeWithText("Apply block").assertExists()
    }

    @Test
    fun `block rollover changes only exercises on the block scheme`() {
        show(weekOne.copy(weekInBlock = 4))

        compose.onNodeWithText("Advance to Intensification week 1?").assertExists()
        compose.onNodeWithText("Accumulation week 4 → Intensification week 1", substring = true).assertExists()
        compose.onNodeWithText("Completes", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Only exercises on the block scheme change", substring = true).assertExists()
        compose.onNodeWithText("HIT, straight sets, manual, custom and double progression keep their own scheme", substring = true).assertExists()
        compose.onNodeWithText("All exercises change", substring = true).assertDoesNotExist()
    }

    @Test
    fun `advance button in the periodization sheet advances at once without a confirmation`() {
        var advanced = 0
        compose.setContent {
            IronLogTheme {
                ProgramPeriodizationSheet(
                    current = weekOne,
                    onDismiss = {},
                    onSave = { _, _, _ -> },
                    onAdvance = { advanced++ }
                )
            }
        }

        compose.onNodeWithText("Advance to week 2").performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(1, advanced)
        compose.onNodeWithText("Advance to week 2?").assertDoesNotExist()
        compose.onNodeWithText("Change week…").assertDoesNotExist()
    }
}
