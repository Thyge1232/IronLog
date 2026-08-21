package com.example.mymenuapp.screenshots

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.screens.training.log.PostWorkoutSurveyDialog
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * PSM-14: the Session Metrics sheet had **zero** goldens, and three of round 1's ten IDs were
 * open for that reason alone. The report had four; the sheet had none.
 *
 * `captureScreenRoboImage`, not `onRoot().captureRoboImage`: `ModalBottomSheet` renders into its
 * own window, so the composition under the test rule's root is the empty host behind the scrim.
 * This captures every Robolectric window in depth order, which is the sheet plus its scrim.
 *
 * One image per state, never one image for two. Round 1 tried to close PSM-02 with a single
 * "empty sheet" capture that turned out to be the OPENING state rather than a cleared one, and
 * the ID is still open because of it.
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class PostWorkoutSurveyScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun show(dark: Boolean, incompleteSets: Int = 0) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                PostWorkoutSurveyDialog(
                    onDismiss = {},
                    onSubmit = { _, _, _, _ -> },
                    programName = "Upper/Lower Bench",
                    incompleteSets = incompleteSets
                )
            }
        }
    }

    private fun capture(name: String) =
        captureScreenRoboImage("src/test/screenshots/$name.png")

    /**
     * All three scales unanswered, bodyweight empty — the state the sheet opens in, and the one
     * the "no silent defaults" rule exists to keep reachable. A filled cell here would mean the
     * sheet had invented an observation.
     */
    @Test
    fun `post session survey empty light`() {
        show(dark = false)
        capture("post-session-survey-empty-light")
    }

    @Test
    fun `post session survey empty dark`() {
        show(dark = true)
        capture("post-session-survey-empty-dark")
    }

    /**
     * One ordinary mark and one flagged mark in the same image, which is the comparison PSM-01
     * was about: sleep 5 takes `primaryContainer` + `SelectionBlueOnTint`, RPE 10 takes the
     * WARNING tint + `SignalAmberOnTint`. Round 1 measured 7.18:1 and 6.46:1 in light; until now
     * nothing held them to it.
     *
     * The values are set by clicking, because the sheet owns its own state — there is no
     * parameter to preselect a scale, and adding one for a screenshot would widen a production
     * signature for a test.
     */
    @Test
    fun `post session survey selected light`() {
        show(dark = false)
        markSleepFiveAndRpeTen()
        capture("post-session-survey-selected-light")
    }

    @Test
    fun `post session survey selected dark`() {
        show(dark = true)
        markSleepFiveAndRpeTen()
        capture("post-session-survey-selected-dark")
    }

    /**
     * PSM-05: the sheet's only warning, covering the only irreversible thing it does — SAVE &
     * FINISH closes those sets unlogged. It has never been seen rendered, in any round, because
     * producing it on the owner's phone means abandoning real sets mid-session.
     */
    @Test
    fun `post session survey incomplete sets light`() {
        show(dark = false, incompleteSets = 3)
        capture("post-session-survey-incomplete-light")
    }

    @Test
    fun `post session survey incomplete sets dark`() {
        show(dark = true, incompleteSets = 3)
        capture("post-session-survey-incomplete-dark")
    }

    /**
     * "5" is on both the Sleep and Life Stress scales, so it is taken by index rather than by
     * `onNodeWithText`, which demands exactly one match. "10" is unique to the RPE band.
     */
    private fun markSleepFiveAndRpeTen() {
        compose.onAllNodesWithText("5")[0].performClick()
        compose.onAllNodesWithText("5")[0].assertIsSelected()
        compose.onNodeWithText("10").performClick()
        compose.onNodeWithText("10").assertIsSelected()
    }
}
