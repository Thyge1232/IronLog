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
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.repository.StagnationStatus
import com.example.mymenuapp.domain.BlockLift
import com.example.mymenuapp.domain.BlockOutcome
import com.example.mymenuapp.domain.BlockOutcomeTally
import com.example.mymenuapp.domain.RpeAdherence
import com.example.mymenuapp.domain.RpeAdherenceTrend
import com.example.mymenuapp.domain.SessionDuration
import com.example.mymenuapp.domain.TrainingFrequency
import com.example.mymenuapp.ui.screens.analytics.OverallCard
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * AC6: at `font_scale` 1.3 no lift name is separated from its word.
 *
 * The font scale is set ONCE, at class level, for `LargeFontWrapScreenshotTest`'s reason — a
 * method-level `@Config` can be dropped from one method and leave it silently measuring 1.0 again.
 * A separate class from that one so recording this round's goldens cannot re-record its two.
 *
 * The name and the word sit in one `Row`, so the pairing cannot break by wrapping the way the
 * verdict line's could — it breaks by the name growing tall enough to push its word off the row's
 * vertical centre, or by the word itself wrapping. Both are measured here off the real layout and
 * the real bounds rather than off the PNG.
 *
 * The longest real name in the owner's library is the shape this has to survive, so the fixture
 * uses one rather than the two-word examples the other goldens carry.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.3f)
class BlockLiftsLargeFontScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val line = BlockOutcome.line(BlockOutcomeTally(progressing = 4, flat = 1, down = 1))!!

    private val lifts = listOf(
        BlockLift(
            exerciseId = 2L,
            name = "Bulgarian Split Squat · Smith Machine",
            status = StagnationStatus.REGRESSING
        )
        // BL-Q1 took the second row out rather than restating it: it was the flat lift, and a
        // falling replacement would print "down" too — two identical labels make the finder below
        // ambiguous, and this test is about the long name wrapping, not about row count.
    )

    private val frequency = TrainingFrequency(
        sessionsPerWeek = 18 * 7f / 29f,
        restDaysPerWeek = 11 * 7f / 29f,
        sessions = 18,
        trainingDays = 18,
        restDays = 11,
        daysElapsed = 29
    )

    private val adherence = RpeAdherenceTrend(
        current = RpeAdherence(percent = 62, onTarget = 31, rated = 50, total = 58, avgDeviation = 0.4f),
        previous = RpeAdherence(percent = 58, onTarget = 29, rated = 50, total = 55, avgDeviation = 0.6f)
    )

    private val duration = SessionDuration(averageMinutes = 59, timedSessions = 10, totalSessions = 18)

    private fun card() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = ScreenPadding)) {
                        OverallCard(
                            blockOutcome = line,
                            frequency = frequency,
                            rpe = adherence,
                            duration = duration,
                            periodWeeks = 4,
                            blockLifts = lifts,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding)
                        )
                    }
                }
            }
        }
        // BL-Q2: collapsed by default, and these tests measure the rows. Expanding is setup, not
        // the thing under test.
        compose.onNodeWithText("falling", substring = true).performClick()
    }

    /**
     * The lines the text ACTUALLY rendered on, read back from its own layout.
     *
     * Every finder here reads the UNMERGED tree. The row is clickable, so the merged node carries
     * both texts and one layout result: asking it for "down" returned the NAME's two lines and the
     * assertion failed against a wrap that was not there.
     */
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
    fun `AC6 - a wrapping name keeps its word beside it`() {
        card()

        val name = compose.onNodeWithText(lifts[0].name, useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val word = compose.onNodeWithText(lifts[0].label, useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot

        // The name is allowed to take two lines — `maxLines` would ellipsise it instead, which
        // loses the end of the name and is the worse failure. What may not happen is the word
        // leaving the name's own vertical extent, which is what "separated from its status" means
        // for a row rather than for a line of prose.
        assertTrue(
            "\"${lifts[0].label}\" sits outside the name's rows: name=$name word=$word",
            word.top >= name.top && word.bottom <= name.bottom
        )
    }

    @Test
    fun `AC6 - the word itself never wraps`() {
        card()

        // "down" and "flat" are four characters and have no break opportunity, so a second line
        // here would mean the column had collapsed to nothing — the state where a row shows a
        // name and no verdict at all.
        lifts.forEach { lift ->
            val lines = compose.onNodeWithText(lift.label, useUnmergedTree = true).renderedLines()
            assertEquals("\"${lift.label}\" wrapped inside itself: $lines", 1, lines.size)
        }
    }

    @Test
    fun `block lifts at font scale 1_3`() {
        card()
        compose.onRoot().captureRoboImage("src/test/screenshots/block-lifts-large-font.png")
    }
}
