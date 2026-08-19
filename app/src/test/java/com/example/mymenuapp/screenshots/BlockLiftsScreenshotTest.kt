package com.example.mymenuapp.screenshots

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * PR-14's list under the verdict — BL-02 in both themes, and BL-04's empty state.
 *
 * A separate class from `OverallCardScreenshotTest` on purpose. That one photographs the card as it
 * shipped before this round, and its three goldens must stay byte-identical (AC7); the card takes
 * the lifts as a defaulted parameter precisely so they can. Recording here cannot touch them.
 *
 * The empty state is a golden rather than only an assertion because "no list and no placeholder"
 * is a claim about what is NOT drawn, and the two cheap failures — a stray gap where the rows would
 * be, or an empty framed area — are both invisible to `onNodeWithText`.
 *
 * Figures are `OverallCardScreenshotTest`'s, measured on the owner's own data 2026-08-17, so the
 * two cards differ in exactly one thing.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class BlockLiftsScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val line = BlockOutcome.line(BlockOutcomeTally(progressing = 4, flat = 1, down = 1))!!
    private val allProgressing = BlockOutcome.line(BlockOutcomeTally(progressing = 6))!!

    /**
     * The lifts BEHIND the verdict's `1 down`, worst first.
     *
     * BL-Q1 (owner, 2026-08-19): only falling lifts get a row, so the plateau this used to hold is
     * gone. Keeping it would have put "2 lifts falling" on a card whose own line says "1 down" —
     * the golden made that visible, which is the reason it is worth having.
     */
    private val lifts = listOf(
        BlockLift(exerciseId = 2L, name = "Squat", status = StagnationStatus.REGRESSING)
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

    @Composable
    private fun Card(verdict: String, blockLifts: List<BlockLift>) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = ScreenPadding)) {
                OverallCard(
                    blockOutcome = verdict,
                    frequency = frequency,
                    rpe = adherence,
                    duration = duration,
                    periodWeeks = 4,
                    blockLifts = blockLifts,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding)
                )
            }
        }
    }

    private fun capture(
        name: String,
        dark: Boolean = false,
        verdict: String = line,
        blockLifts: List<BlockLift> = lifts
    ) {
        compose.setContent { IronLogTheme(darkTheme = dark) { Card(verdict, blockLifts) } }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `block lifts light`() = capture("block-lifts-light")

    @Test
    fun `block lifts dark`() = capture("block-lifts-dark", dark = true)

    @Test
    fun `block lifts none falling behind`() =
        capture("block-lifts-all-progressing", verdict = allProgressing, blockLifts = emptyList())
}
