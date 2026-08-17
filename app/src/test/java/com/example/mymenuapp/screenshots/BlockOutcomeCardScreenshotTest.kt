package com.example.mymenuapp.screenshots

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.BlockOutcome
import com.example.mymenuapp.domain.BlockOutcomeTally
import com.example.mymenuapp.domain.RpeAdherence
import com.example.mymenuapp.domain.RpeAdherenceTrend
import com.example.mymenuapp.ui.screens.analytics.BlockOutcomeCard
import com.example.mymenuapp.ui.screens.analytics.RpeAdherenceCard
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * BTB-01's card, with the card that follows it, because the question is about the pair.
 *
 * The line moved off Coach's Corner to open the Whole Body tab, and what had to be seen was
 * whether it then reads as the tab's verdict or as a stray caption above the figures. One card
 * alone cannot answer that, so the golden is the top of the tab: background, the list's own
 * `ScreenPadding` and 12dp gap, and the real `RpeAdherenceCard` underneath.
 *
 * No `LocalInspectionMode`. It exists for Vico's asynchronous model delivery and neither card here
 * draws a chart — checked rather than copied from `RelativeStrengthCardScreenshotTest`.
 *
 * Nothing on either card is a date or a clock reading, so there is nothing to pin.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class BlockOutcomeCardScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    /** The owner's own example: `4 of 6 lifts progressing, 1 flat, 1 down`. */
    private val line = BlockOutcome.line(BlockOutcomeTally(progressing = 4, flat = 1, down = 1))!!

    private val adherence = RpeAdherenceTrend(
        current = RpeAdherence(percent = 62, onTarget = 31, rated = 50, total = 58, avgDeviation = 0.4f),
        previous = RpeAdherence(percent = 58, onTarget = 29, rated = 50, total = 55, avgDeviation = 0.6f)
    )

    @Composable
    private fun TabTop() {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BlockOutcomeCard(
                    text = line,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding)
                )
                RpeAdherenceCard(
                    trend = adherence,
                    periodWeeks = 4,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding)
                )
            }
        }
    }

    private fun capture(name: String, dark: Boolean) {
        compose.setContent { IronLogTheme(darkTheme = dark) { TabTop() } }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `block outcome card light`() = capture("block-outcome-card-light", dark = false)

    @Test
    fun `block outcome card dark`() = capture("block-outcome-card-dark", dark = true)
}
