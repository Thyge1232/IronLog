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

/**
 * AC3b. The row reads `Baseline 8 → 12`; the left number followed the stepper and the right one
 * did not, because it came from a map derived from the *saved* baselines — so it only moved after
 * SAVE ALL had written to the database.
 *
 * Driven through the real sheet rather than a helper: what was wrong was where the number came
 * from, and only the composable holds the local stepper state that had to become its source.
 *
 * CHEST is `MuscleGroup.entries[0]`, so it is the first row and the first stepper pair. Its
 * baseline is 12 rather than its default 8 on purpose: four muscles default to 8, `onNodeWithText`
 * demands exactly one node, and on 8 the assertion matched three rows at once — including rows the
 * stepper never touched.
 */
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

    /**
     * The log opens the same sheet with no active program. `computeEffectiveTarget` leaves the
     * baseline unscaled on a null multiplier, so the row keeps the plain line it had before.
     */
    @Test
    fun `with no active program the row shows the baseline alone`() {
        show(block = null, multiplier = null)

        compose.onNodeWithText("Baseline 12\u00A0sets/week").assertExists()
    }

    /**
     * The label names the number, so it has to sit over the number. `Alignment.End` aligned it
     * with the stepper's right edge instead — that is the `+` button, and on the device the two
     * centres measured 933 px against 816 px on a 1080-wide screen.
     *
     * Asserted as a relation between the two nodes rather than as a coordinate: the row's absolute
     * position moves with every layout change around it, and only the relation is the rule.
     */
    @Test
    fun `the WEEKLY label is centred over the number it names`() {
        show()

        // CHEST is the first row. Its baseline is 12, which no default uses, so the stepper's
        // own number is unambiguous — same reason the fixture picked 12 in the first place.
        val label = compose.onAllNodesWithText("WEEKLY")[0].getUnclippedBoundsInRoot()
        val value = compose.onNodeWithText("12").getUnclippedBoundsInRoot()

        val labelCentre = ((label.left + label.right) / 2f).value
        val valueCentre = ((value.left + value.right) / 2f).value

        assertEquals(valueCentre, labelCentre, 1f)
    }
}
