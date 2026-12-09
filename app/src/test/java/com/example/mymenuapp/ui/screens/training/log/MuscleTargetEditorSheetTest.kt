package com.example.mymenuapp.ui.screens.training.log

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.computeEffectiveTarget
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.RotationCalculator
import com.example.mymenuapp.ui.screens.training.volume.MuscleTargetEditorSheet
import com.example.mymenuapp.ui.theme.IronLogTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
    private fun show(
        block: BlockType? = BlockType.ACCUMULATION,
        multiplier: Float? = 1.5f,
        rotationDays: Int = RotationCalculator.DEFAULT_LENGTH_DAYS,
        baselines: Map<MuscleGroup, Int> = mapOf(MuscleGroup.CHEST to 12),
        onDismiss: () -> Unit = {},
        onToggleVisibility: (MuscleGroup) -> Unit = {},
        onSaveHiddenMuscles: ((Set<MuscleGroup>) -> Unit)? = null
    ) {
        compose.setContent {
            IronLogTheme {
                MuscleTargetEditorSheet(
                    currentBaselines = baselines,
                    hiddenMuscles = emptySet(),
                    activeBlock = block,
                    volumeMultiplier = multiplier,
                    rotationDays = rotationDays,
                    onDismiss = onDismiss,
                    onSaveTargets = {},
                    onToggleVisibility = onToggleVisibility,
                    onSaveHiddenMuscles = onSaveHiddenMuscles
                )
            }
        }
    }

    @Test
    fun `the effective number is computed from the sheet's own baseline`() {
        show()

        compose.onNodeWithText("Target: 18 / rotation").assertExists()
    }

    /** S3-03: an eight-day rotation must land on the same number the cockpit's ledger shows. */
    @Test
    fun `an eight-day rotation scales the effective number like the cockpit`() {
        show(rotationDays = 8)

        val cockpit = computeEffectiveTarget(MuscleGroup.CHEST, 12, 1.5f, rotationDays = 8)
        assertEquals(21, cockpit)
        compose.onNodeWithText("Target: $cockpit / rotation").assertExists()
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
        compose.onNodeWithText("Target: 20 / rotation").assertExists()
        compose.onNodeWithText("Target: 18 / rotation").assertDoesNotExist()
    }

    /** A null multiplier leaves the baseline unscaled, so the row keeps its plain line. */
    @Test
    fun `with no active program the row shows the baseline alone`() {
        show(block = null, multiplier = null)

        compose.onAllNodesWithText("Sets / week").onFirst().assertExists()
    }

    /** The board centres the number between the two steppers, so the gaps must stay equal. */
    @Test
    fun `the baseline number is centred between the steppers`() {
        show()

        // CHEST is the first row and its baseline 12 is no muscle's default, so "12" is the stepper.
        val decrease = compose.onAllNodesWithContentDescription("Decrease Chest")[0]
            .getUnclippedBoundsInRoot()
        val increase = compose.onAllNodesWithContentDescription("Increase Chest")[0]
            .getUnclippedBoundsInRoot()
        val value = compose.onNodeWithText("12").getUnclippedBoundsInRoot()

        val steppersCentre = ((decrease.left + decrease.right) / 2f +
            (increase.left + increase.right) / 2f) / 2f
        val valueCentre = (value.left + value.right) / 2f
        assertEquals(steppersCentre.value, valueCentre.value, 1f)
    }

    /** Baselines hold only CHEST; the other muscles open at their defaults, which is not a change. */
    @Test
    fun `closing an untouched sheet dismisses without the discard dialog`() {
        var dismissed = false
        show(onDismiss = { dismissed = true })

        compose.onNodeWithText("Weekly baselines").assertExists()
        // Undo changes holds the footer slot but is dead until the sheet is dirty.
        compose.onNodeWithText("Undo changes").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Close weekly baselines").performClick()

        assertTrue(dismissed)
        compose.onNodeWithText("Discard volume changes?").assertDoesNotExist()
    }

    @Test
    fun `editing a target reveals Undo changes and guards the close`() {
        var dismissed = false
        compose.mainClock.autoAdvance = false
        show(onDismiss = { dismissed = true })
        compose.mainClock.advanceTimeByFrame()

        val increase = compose.onAllNodesWithContentDescription("Increase Chest")[0]
        increase.performTouchInput { down(center) }
        compose.mainClock.advanceTimeByFrame()
        increase.performTouchInput { up() }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()

        compose.mainClock.autoAdvance = true
        compose.onNodeWithText("Undo changes").assertExists()
        compose.onNodeWithContentDescription("Close weekly baselines").performClick()

        assertFalse(dismissed)
        compose.onNodeWithText("Discard volume changes?").assertExists()
    }

    @Test
    fun `the visibility switch waits for Save all`() {
        val toggles = mutableListOf<MuscleGroup>()
        show(onToggleVisibility = { toggles += it })

        compose.onNodeWithContentDescription("Hide Chest on volume bar").performClick()
        assertTrue("switchen må ikke gemme straks", toggles.isEmpty())

        compose.onNodeWithText("Save all").performClick()
        assertEquals(listOf(MuscleGroup.CHEST), toggles)
    }

    @Test
    fun `batch visibility save emits hidden set in one call on Save all`() {
        val batches = mutableListOf<Set<MuscleGroup>>()
        show(onSaveHiddenMuscles = { batches += it })

        compose.onNodeWithContentDescription("Hide Chest on volume bar").performClick()
        compose.onNodeWithContentDescription("Hide Back on volume bar").performClick()
        assertTrue("switchen må ikke gemme straks", batches.isEmpty())

        compose.onNodeWithText("Save all").performClick()
        assertEquals(listOf(setOf(MuscleGroup.CHEST, MuscleGroup.BACK)), batches)
    }

    @Test
    fun `a visibility change alone makes the sheet dirty`() {
        var dismissed = false
        show(onDismiss = { dismissed = true })

        compose.onNodeWithContentDescription("Hide Chest on volume bar").performClick()
        compose.onNodeWithContentDescription("Close weekly baselines").performClick()

        assertFalse(dismissed)
        compose.onNodeWithText("Discard volume changes?").assertExists()
    }

    @Test
    fun `Undo changes restores the visibility buffer`() {
        show()

        compose.onNodeWithContentDescription("Hide Chest on volume bar").performClick()
        compose.onNodeWithText("Undo changes").performClick()
        compose.onNodeWithText("Reset").performClick()

        compose.onNodeWithContentDescription("Hide Chest on volume bar").assertExists()
    }

    /** Værdien havde 32dp fast bredde og klippede "20" ved stor skrift. */
    @Config(sdk = [34], qualifiers = "w360dp-h640dp-440dpi", fontScale = 1.5f)
    @Test
    fun `baseline 20 stays on one line at fontScale 1_5`() {
        show(baselines = mapOf(MuscleGroup.CHEST to 20))

        assertStepperValueIsOneLine("20")
        val decrease = compose.onAllNodesWithContentDescription("Decrease Chest")[0]
            .getUnclippedBoundsInRoot()
        val increase = compose.onAllNodesWithContentDescription("Increase Chest")[0]
            .getUnclippedBoundsInRoot()
        val value = compose.onNodeWithText("20", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        assertTrue(
            "12dp luft før 20 ved stor skrift (var ${value.left.value - decrease.right.value}dp)",
            value.left.value - decrease.right.value >= 11.5f
        )
        assertTrue(
            "12dp luft efter 20 ved stor skrift (var ${increase.left.value - value.right.value}dp)",
            increase.left.value - value.right.value >= 11.5f
        )
    }

    @Config(sdk = [34], qualifiers = "w360dp-h640dp-440dpi", fontScale = 2.0f)
    @Test
    fun `baseline 20 stays on one line at fontScale 2_0`() {
        show(baselines = mapOf(MuscleGroup.CHEST to 20))

        assertStepperValueIsOneLine("20")
    }

    private fun assertStepperValueIsOneLine(value: String) {
        val node = compose.onNodeWithText(value, useUnmergedTree = true)
        val results = mutableListOf<TextLayoutResult>()
        node.fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action!!
            .invoke(results)
        val layout = results.first()

        assertEquals("$value skal stå på én linje", 1, layout.lineCount)
        assertFalse("$value må ikke ombrydes", layout.layoutInput.softWrap)
        // didOverflowWidth måler den tilbudte bredde, ikke den brugte; mål den tegnede linje i stedet.
        val inkWidth = layout.getLineRight(0) - layout.getLineLeft(0)
        assertTrue(
            "$value må ikke klippes: tekst ${inkWidth}px i ${layout.size.width}px",
            inkWidth <= layout.size.width + 0.5f
        )
        assertTrue(
            "værdien skal være mindst 32dp bred, var ${node.getUnclippedBoundsInRoot().width.value}",
            node.getUnclippedBoundsInRoot().width.value >= 32f
        )
    }
}
