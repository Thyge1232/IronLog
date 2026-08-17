package com.example.mymenuapp.screenshots

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.BlockOutcome
import com.example.mymenuapp.domain.BlockOutcomeTally
import com.example.mymenuapp.ui.components.IndustrialSectionCard
import com.example.mymenuapp.ui.screens.analytics.BlockOutcomeCard
import com.example.mymenuapp.ui.screens.analytics.ReadinessChannels
import com.example.mymenuapp.ui.screens.analytics.ReadinessLegend
import com.example.mymenuapp.ui.theme.ChartLine
import com.example.mymenuapp.ui.theme.ChartSleep
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.example.mymenuapp.ui.theme.SignalOrange
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Two wraps on the Whole Body tab at `font_scale` 1.3, and the rule both of them broke.
 *
 * **The rule: a value is never separated from the word that says what it is.** Neither card
 * truncated — both grew and stayed fully readable, which is why nothing here asserts about
 * clipping. What was lost is the pairing:
 *
 * ```
 * 1.0   15 of 22 lifts progressing, 1 flat, 6 down
 * 1.3   15 of 22 lifts progressing, 1 flat, 6
 *       down                                        <- the count left behind
 *
 * 1.0   — Session RPE   — Life stress   --- Sleep debt
 * 1.3   — Session RPE   — Life stress   --- Sleep
 *                                           debt    <- the key left behind
 * ```
 *
 * **One class, not two, and the font scale is why.** The scale is the load-bearing condition for
 * both findings and it is set ONCE here, at class level, where a later edit cannot drop it from a
 * single method and leave that method silently measuring 1.0 again. It is a `@Config` field rather
 * than part of the `qualifiers` string because font scale is not an Android resource qualifier —
 * Robolectric carries it separately and writes it onto `Configuration.fontScale`
 * (`AndroidTestEnvironment.java:201`), which is where Compose's `Density` reads it from.
 *
 * **Light theme only.** Where a line breaks is geometry, and geometry does not change with the
 * colour scheme; the paired dark goldens elsewhere in this package exist for contrast and tint
 * questions, which these two are not. The 1.0 baseline for the block card keeps both themes in
 * `BlockOutcomeCardScreenshotTest`.
 *
 * The measurements are read off the real `TextLayoutResult` rather than off the PNG — where a line
 * actually broke, not where it looks like it broke.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.3f)
class LargeFontWrapScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    /**
     * The tally from the capture the finding was measured in: `15 of 22 lifts progressing, 1 flat,
     * 6 down`. Not the owner's 4/1/1 example, which fits on one line at 1.3 and would photograph a
     * card that never had the problem.
     */
    private val tally = BlockOutcomeTally(progressing = 15, flat = 1, down = 6)
    private val line = BlockOutcome.line(tally)!!

    private val channels = ReadinessChannels(fatigue = true, stress = true, sleep = true)

    /** The card as the tab builds it: `fillMaxWidth` inside the list's own `ScreenPadding`. */
    private fun blockCard() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = ScreenPadding)) {
                        BlockOutcomeCard(
                            text = line,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding)
                        )
                    }
                }
            }
        }
    }

    /**
     * The legend at the width the readiness card gives it.
     *
     * `IndustrialSectionCard`, not `AnalyticsCard`: the latter is private and is a one-line
     * delegation to this one, so the surface, padding and border are the same. The chart is left
     * out on purpose — Vico delivers its model over `Dispatchers.Default`, which is the race the
     * other goldens need `LocalInspectionMode` for, and it sits BELOW the legend so it changes
     * nothing about the width the legend is measured in.
     */
    private fun legend() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = ScreenPadding)) {
                        IndustrialSectionCard(
                            title = "Reported Readiness",
                            modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding)
                        ) {
                            ReadinessLegend(
                                channels = channels,
                                fatigueColor = ChartLine,
                                stressColor = SignalOrange,
                                sleepColor = ChartSleep
                            )
                        }
                    }
                }
            }
        }
    }

    /** The lines the text ACTUALLY rendered on, read back from its own layout. */
    private fun SemanticsNodeInteraction.renderedLines(): List<String> {
        val node = fetchSemanticsNode()
        val text = node.config[SemanticsProperties.Text].joinToString("") { it.text }
        val results = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        val layout = results.first()
        return (0 until layout.lineCount).map {
            text.substring(layout.getLineStart(it), layout.getLineEnd(it))
        }
    }

    @Test
    fun `no count is left behind by the block line's wrap`() {
        blockCard()
        val lines = compose.onNodeWithText(line).renderedLines()

        // The clauses after the first are the count-category pairs: "1 flat", "6 down". Each has
        // to sit WHOLE on one rendered line — that is the entire rule this round is about.
        //
        // The leading clause is deliberately NOT held to it. "15 of 22 lifts progressing" keeps
        // its ordinary spaces so the line always has somewhere to break; binding it too would
        // leave a long enough string with no break opportunity at all, and Text's default
        // overflow is Clip. Trading a wrap for a truncation would be a worse card, not a fixed
        // one — the finding itself notes that today it wraps and does NOT truncate.
        val pairs = line.split(", ").drop(1)
        assertTrue("expected trailing clauses in \"$line\"", pairs.isNotEmpty())

        pairs.forEach { pair ->
            assertTrue(
                "\"$pair\" was split across the wrap. Rendered lines: $lines",
                lines.any { it.contains(pair) }
            )
        }
    }

    @Test
    fun `block outcome card at font scale 1_3`() {
        blockCard()
        compose.onRoot().captureRoboImage("src/test/screenshots/block-outcome-card-large-font.png")
    }

    @Test
    fun `no legend label is left behind by the legend's wrap`() {
        legend()

        // One line each. A legend item is a key and a name side by side; the moment the name takes
        // two lines, the second one sits under the key with nothing beside it, and the pairing the
        // legend exists to state is gone. The item may move to a new row — it may not split.
        listOf("Session RPE", "Life stress", "Sleep debt").forEach { label ->
            val lines = compose.onNodeWithText(label).renderedLines()
            assertEquals("\"$label\" wrapped inside itself: $lines", 1, lines.size)
        }
    }

    @Test
    fun `readiness legend at font scale 1_3`() {
        legend()
        compose.onRoot().captureRoboImage("src/test/screenshots/readiness-legend-large-font.png")
    }
}
