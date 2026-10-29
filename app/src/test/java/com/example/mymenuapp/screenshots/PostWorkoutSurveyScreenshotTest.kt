package com.example.mymenuapp.screenshots

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.composables.icons.lucide.ClipboardX
import com.composables.icons.lucide.Lucide
import com.example.mymenuapp.ui.components.IronLogConfirmDialog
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

    private fun show(dark: Boolean) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                PostWorkoutSurveyDialog(
                    onDismiss = {},
                    onSubmit = { _, _, _, _ -> }
                )
            }
        }
    }

    /** The pre-session confirmation that replaced the warning inside the sheet (#86e). */
    private fun showFinishConfirm(dark: Boolean) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize()
                ) {
                    IronLogConfirmDialog(
                        title = "3 sets not logged",
                        body = "Incomplete sets stay in the log but count as neither hard sets nor volume.",
                        confirmLabel = "Finish",
                        onConfirm = {},
                        onDismiss = {},
                        destructive = false,
                        icon = Lucide.ClipboardX
                    )
                }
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
    fun `finish confirmation with incomplete sets light`() {
        showFinishConfirm(dark = false)
        capture("post-session-finish-confirm-light")
    }

    @Test
    fun `finish confirmation with incomplete sets dark`() {
        showFinishConfirm(dark = true)
        capture("post-session-finish-confirm-dark")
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
    fun `rpe ten is selected without a separate max effort note`() {
        show(dark = false)
        markSleepFiveAndRpeTen()

        compose.onNodeWithText("10").assertIsSelected()
        compose.onAllNodesWithText("Max effort").assertCountEquals(0)
    }

    private fun markSleepFiveAndRpeTen() {
        compose.onAllNodesWithText("5")[0].performClick()
        compose.onAllNodesWithText("5")[0].assertIsSelected()
        compose.onNodeWithText("10").performClick()
        compose.onNodeWithText("10").assertIsSelected()
    }
}
