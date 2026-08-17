package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.BlockOutcome
import com.example.mymenuapp.domain.BlockOutcomeTally
import com.example.mymenuapp.domain.RpeAdherenceTrend
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.ScreenPadding
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Where PR-04's character budget comes from.
 *
 * The other two budgets on this screen (35 and 115) were measured on device captures, and both
 * were exceeded once before anyone looked. This one is measured here instead, because the phone is
 * off-limits.
 *
 * BTB-01 moved the line to the Whole Body tab as its own card, so the width had to be taken again.
 * It is now MEASURED rather than derived: the real shipping card is rendered with the list's own
 * `ScreenPadding` at the qualifier's screen width, and the text's inset is read off the layout.
 * That is what caught the hand-derived 327dp being 1.7dp short.
 *
 * OC-01 folded that card into [OverallCard], and the measurement is taken through the new one for
 * the same reason it was retaken then — the budget is a property of the box the line renders in,
 * not of a composable name. It is expected to come out unchanged: `IndustrialSectionCard`'s
 * padding does not depend on whether it was given a title. Expected, and therefore asserted rather
 * than assumed.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class BlockOutcomeLineTest {

    @get:Rule
    val compose = createComposeRule()

    /** One character — the reference height of a single rendered line. */
    private val oneLine = "M"

    /** The longest string [BlockOutcome.line] can build: three two-digit counts. */
    private val worst = BlockOutcome.line(BlockOutcomeTally(progressing = 33, flat = 33, down = 33))!!

    /** The owner's example, and the string the golden shows. */
    private val example = BlockOutcome.line(BlockOutcomeTally(progressing = 4, flat = 1, down = 1))!!

    /**
     * Two cards, stacked exactly as the tab stacks them: `fillMaxWidth` under `ScreenPadding`
     * inside the pager's list. The first holds a single character, so its height is the reference
     * a wrapped line is compared against.
     *
     * The rows below the verdict are left in their empty states. They sit under the line, so they
     * cannot change the width it is measured in, and giving them data would make this test depend
     * on figures it is not about.
     */
    private fun render(text: String) {
        @Composable
        fun card(line: String) = OverallCard(
            blockOutcome = line,
            frequency = null,
            rpe = RpeAdherenceTrend(null, null),
            duration = null,
            periodWeeks = 4,
            modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding)
        )

        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column {
                        card(oneLine)
                        card(text)
                    }
                }
            }
        }
    }

    @Test
    fun `the line's width is 32dp of inset per side, not 33`() {
        render(worst)

        // The text starts where the card's content starts, and IndustrialSectionCard's padding is
        // symmetric (start = end = 16dp), so twice the inset off the screen width is the content
        // width. Nothing here is assumed about ScreenPadding, the card padding or the border — the
        // inset they add up to is read back from the rendered layout.
        val root = compose.onRoot().getBoundsInRoot()
        val screen = root.right - root.left
        val inset = compose.onNodeWithText(oneLine).getBoundsInRoot().left
        val contentWidth = screen - inset * 2f

        // PR-04 derived 327dp by hand and subtracted the card's 1dp border on each side. Measured,
        // the inset is 32dp: `Surface`'s BorderStroke is drawn INSIDE its own bounds and insets
        // nothing. The box is 1.7dp wider than the budget was set against, so 60 was conservative
        // rather than wrong — which is the only reason this correction moves no other number.
        //
        // 392.7dp, not 393: the qualifier's width rounds to 1080px at 2.75x, and 1080 - 88 - 88 is
        // the 904px this reads back.
        assertEquals("inset measured ${inset.value}dp", 32f, inset.value, 0.2f)
        assertEquals("content measured ${contentWidth.value}dp", 328.7f, contentWidth.value, 0.5f)
    }

    @Test
    fun `the longest block line fits on one line at the real card width`() {
        // Two lines were allowed while the string carried its `Block:` prefix. Without it the
        // formatter's worst case is 44 characters and fits, which is the whole gain BTB-01 banked
        // — so the assertion is tightened rather than left where the old slack put it.
        render(worst)
        val single = compose.onNodeWithText(oneLine).fetchSemanticsNode().size.height
        val longest = compose.onNodeWithText(worst).fetchSemanticsNode().size.height

        assertTrue(
            "\"$worst\" (${worst.length} chars) rendered ${longest}px against a ${single}px line",
            single > 0 && longest == single
        )
    }

    @Test
    fun `the owner's example line renders on one line`() {
        // "4 of 6 lifts progressing, 1 flat, 1 down" — the form the owner chose. If this ever
        // needs two lines, the wording is what to revisit, not the budget.
        render(example)
        val single = compose.onNodeWithText(oneLine).fetchSemanticsNode().size.height
        val rendered = compose.onNodeWithText(example).fetchSemanticsNode().size.height

        assertTrue(
            "\"$example\" (${example.length} chars) rendered ${rendered}px against a ${single}px line",
            single > 0 && rendered == single
        )
    }
}
