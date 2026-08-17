package com.example.mymenuapp.ui.screens.analytics

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.BlockOutcome
import com.example.mymenuapp.domain.BlockOutcomeTally
import com.example.mymenuapp.ui.theme.IronLogTheme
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
 * off-limits: the line is rendered at the real Coach's Corner width and its height is compared to
 * a known single line.
 *
 * **327dp** is that width, derived from the shipping layout: 393dp screen, minus ScreenPadding
 * (16dp x 2), minus IndustrialSectionCard's own 16dp x 2, minus its 1dp border on each side.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class BlockOutcomeLineTest {

    @get:Rule
    val compose = createComposeRule()

    private val cardContentWidth = 327.dp

    /** One character — the reference height of a single rendered line. */
    private val oneLine = "M"

    /** The longest string [BlockOutcome.line] can build: three two-digit counts. */
    private val worst = BlockOutcome.line(BlockOutcomeTally(progressing = 33, flat = 33, down = 33))!!

    private fun heights(): Pair<Int, Int> {
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Column(Modifier.width(cardContentWidth)) {
                        BlockOutcomeLine(oneLine)
                        BlockOutcomeLine(worst)
                    }
                }
            }
        }
        val single = compose.onNodeWithText(oneLine).fetchSemanticsNode().size.height
        val longest = compose.onNodeWithText(worst).fetchSemanticsNode().size.height
        return single to longest
    }

    @Test
    fun `the longest block line wraps to at most two lines at the real card width`() {
        val (single, longest) = heights()
        val lines = if (single == 0) 0 else longest / single

        assertTrue(
            "\"$worst\" (${worst.length} chars) rendered ${longest}px against a ${single}px line",
            single > 0 && longest <= single * 2
        )
        assertTrue("measured $lines lines", lines <= 2)
    }

    @Test
    fun `the owner's example line renders on one line`() {
        // "Block: 4 of 6 lifts progressing, 1 flat, 1 down" — the form the owner chose. If this
        // ever needs two lines, the wording is what to revisit, not the budget.
        val example = BlockOutcome.line(BlockOutcomeTally(progressing = 4, flat = 1, down = 1))!!
        compose.setContent {
            IronLogTheme {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Column(Modifier.width(cardContentWidth)) {
                        BlockOutcomeLine(oneLine)
                        BlockOutcomeLine(example)
                    }
                }
            }
        }

        val single = compose.onNodeWithText(oneLine).fetchSemanticsNode().size.height
        val rendered = compose.onNodeWithText(example).fetchSemanticsNode().size.height
        assertTrue(
            "\"$example\" (${example.length} chars) rendered ${rendered}px against a ${single}px line",
            single > 0 && rendered == single
        )
    }
}
