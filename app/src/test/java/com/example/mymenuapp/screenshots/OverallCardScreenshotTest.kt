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
import com.example.mymenuapp.domain.ActualRepPr
import com.example.mymenuapp.domain.RpeAdherence
import com.example.mymenuapp.domain.RpeAdherenceTrend
import com.example.mymenuapp.domain.SessionDuration
import com.example.mymenuapp.domain.TrainingFrequency
import com.example.mymenuapp.ui.screens.analytics.OverallCard
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.example.mymenuapp.ui.theme.ScreenPadding
import com.github.takahirom.roborazzi.captureRoboImage
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * OC-01's card — AC1, in both themes.
 *
 * Replaces `BlockOutcomeCardScreenshotTest`, which photographed the top of the tab as two cards
 * because the question then was whether the verdict read as the tab's statement or as a caption
 * over the figures. That question is answered by the card existing: the verdict now sits inside
 * the thing it summarises. The goldens `block-outcome-card-light/dark.png` were deleted rather
 * than re-recorded — their subject is gone, and a golden kept past its composable is a picture
 * nobody can fail.
 *
 * The figures are the ones MEASURED for the handoff on the owner's own data (2026-08-17), not
 * invented ones: 18 sessions over 29 days, 62 % on target against 58 % in the previous window,
 * 59 minutes over 10 timed sessions out of 18. The duration row is present here precisely because
 * 10 of 18 clears `SessionDurationCalculator.COVERAGE_THRESHOLD_PERCENT`; its absence at 3 months
 * and 1 year is asserted in `SessionDurationCalculatorTest` rather than photographed.
 *
 * No `LocalInspectionMode`. It exists for Vico's asynchronous model delivery and nothing here
 * draws a chart — checked rather than copied from `RelativeStrengthCardScreenshotTest`.
 *
 * The key-lift rows render `MMM d` dates, so the populated fixture pins its `LocalDate`s; the
 * empty state has nothing to pin.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class OverallCardScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    /** Key lifts with their latest PRs — dates pinned so the golden never moves. */
    private val keyLifts = listOf(
        ActualRepPr(exerciseId = 1L, exerciseName = "Bench Press", weightKg = 100.0, reps = 5, rpe = 9.0f, date = LocalDate.of(2026, 8, 15)),
        ActualRepPr(exerciseId = 2L, exerciseName = "Squat", weightKg = 140.0, reps = 3, rpe = 8.0f, date = LocalDate.of(2026, 8, 12)),
        ActualRepPr(exerciseId = 3L, exerciseName = "Deadlift", weightKg = 180.0, reps = 2, rpe = 9.5f, date = LocalDate.of(2026, 8, 10))
    )

    /** `11 in 29 days` is `29 − 18`, which is why rest days are not on the card any more. */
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

    /** Median 56, mean 59, over the ten sessions in the window that carry a duration. */
    private val duration = SessionDuration(averageMinutes = 59, timedSessions = 10, totalSessions = 18)

    @Composable
    private fun TabTop(keyLiftPrs: List<ActualRepPr> = emptyList()) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = ScreenPadding)) {
                OverallCard(
                    keyLiftPrs = keyLiftPrs,
                    frequency = frequency,
                    rpe = adherence,
                    duration = duration,
                    periodWeeks = 4,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding)
                )
            }
        }
    }

    private fun capture(name: String, dark: Boolean, keyLiftPrs: List<ActualRepPr> = emptyList()) {
        compose.setContent { IronLogTheme(darkTheme = dark) { TabTop(keyLiftPrs = keyLiftPrs) } }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `overall card light`() = capture("overall-card-light", dark = false)

    @Test
    fun `overall card dark`() = capture("overall-card-dark", dark = true)

    @Test
    fun `overall card with key lifts light`() = capture("overall-card-key-lifts-light", dark = false, keyLiftPrs = keyLifts)

    @Test
    fun `overall card with key lifts dark`() = capture("overall-card-key-lifts-dark", dark = true, keyLiftPrs = keyLifts)
}
