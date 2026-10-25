package com.example.mymenuapp.screenshots

import androidx.compose.ui.test.assertCountEquals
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

    @Test
    fun `post session survey header and single save`() {
        show(dark = false)
        compose.onNodeWithText("Session metrics").assertExists()
        compose.onNodeWithText("Optional recovery and exertion metrics.").assertExists()
        compose.onNodeWithText("Save").assertExists()
        compose.onAllNodesWithText("Cancel").assertCountEquals(0)
        compose.onAllNodesWithText("6.5").assertCountEquals(0)
    }

    @Test
    fun `max effort is a text note on the selected value`() {
        show(dark = false)
        markSleepFiveAndRpeTen()

        compose.onNodeWithText("10").assertIsSelected()
        compose.onNodeWithText("Max effort").assertExists()
    }

    private fun markSleepFiveAndRpeTen() {
        compose.onAllNodesWithText("5")[0].performClick()
        compose.onAllNodesWithText("5")[0].assertIsSelected()
        compose.onNodeWithText("10").performClick()
        compose.onNodeWithText("10").assertIsSelected()
    }
}
