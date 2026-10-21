package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.ui.screens.training.volume.MuscleTargetEditorSheet
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** AC3b: the effective number must follow the sheet's local stepper, not the saved baseline map. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class MuscleTargetEditorSheetTest {

    @get:Rule
    val compose = createComposeRule()

    /** Accumulation week 4, ×1.50 by default — the multiplier furthest from 1.0 on the way up. */
    private fun show(block: BlockType? = BlockType.ACCUMULATION, multiplier: Float? = 1.5f) {
        compose.setContent {
            IronLogTheme {
                MuscleTargetEditorSheet(
                    currentBaselines = mapOf(MuscleGroup.CHEST to 12),
                    hiddenMuscles = emptySet(),
                    activeBlock = block,
                    volumeMultiplier = multiplier,
                    onDismiss = {},
                    onSaveTargets = {},
                    onToggleVisibility = {}
                )
            }
        }
    }

    @Test
    fun `the effective number is computed from the sheet's own baseline`() {
        show()

        compose.onNodeWithText("Baseline 12 → 18 in Accumulation").assertExists()
    }

    @Test
    fun `stepping the baseline up moves the effective number without a save`() {
        // The clock is driven by hand: RepeatablePressBox steps from a LaunchedEffect keyed on the
        // press, and it repeats every 90ms while held. On autoAdvance the release would race the
        // repeat loop.
        compose.mainClock.autoAdvance = false
        show()
        compose.mainClock.advanceTimeByFrame()

        // #3 (MuscleTargetEditorSheet): descriptionen sidder nu på press-boxen, ikke Icon-barnet,
        // og navngiver musklen — "Increase" alene findes ikke længere.
        val increase = compose.onAllNodesWithContentDescription("Increase Chest")[0]
        increase.performTouchInput { down(center) }
        compose.mainClock.advanceTimeByFrame()
        increase.performTouchInput { up() }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()

        // 13 × 1.50 = 19.5, rounded up. onSaveTargets was never called.
        compose.onNodeWithText("Baseline 13 → 20 in Accumulation").assertExists()
        compose.onNodeWithText("Baseline 12 → 18 in Accumulation").assertDoesNotExist()
    }

    /** A null multiplier leaves the baseline unscaled, so the row keeps its plain line. */
    @Test
    fun `with no active program the row shows the baseline alone`() {
        show(block = null, multiplier = null)

        compose.onNodeWithText("Baseline 12\u00A0sets/week").assertExists()
    }

    /** The label names the number, so its centre must match the number's centre, not the stepper edge. */
    @Test
    fun `the Weekly label is centred over the number it names`() {
        show()

        // CHEST is the first row. Its baseline is 12, which no default uses, so the stepper's
        // own number is unambiguous — same reason the fixture picked 12 in the first place.
        val label = compose.onAllNodesWithText("Weekly")[0].getUnclippedBoundsInRoot()
        val value = compose.onNodeWithText("12").getUnclippedBoundsInRoot()

        val labelCentre = ((label.left + label.right) / 2f).value
        val valueCentre = ((value.left + value.right) / 2f).value

        assertEquals(valueCentre, labelCentre, 1f)
    }
}
