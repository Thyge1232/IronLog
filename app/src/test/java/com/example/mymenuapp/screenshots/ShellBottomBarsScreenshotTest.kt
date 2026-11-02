package com.example.mymenuapp.screenshots

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.nav.FinishWorkoutBar
import com.example.mymenuapp.nav.RestBarMode
import com.example.mymenuapp.nav.RestTimerBar
import com.example.mymenuapp.nav.WorkoutBottomSlot
import com.example.mymenuapp.nav.finishBarVisible
import com.example.mymenuapp.nav.restBarMode
import com.example.mymenuapp.nav.workoutBottomSlotContent
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** UX-046: pin the scaffold's rest/finish bars; same slot as IronLogScaffold.kt:388-415.
 * Roborazzi 1.72 rejects any pixel farther than 0,007 from the golden, so a green verify proves
 * nothing when it runs after the round's own record — then it compares a file with itself. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 1.3f)
class ShellBottomBarsScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `rest bar running light`() {
        capture("shell-rest-bar-running-light", dark = false) {
            SlotSample(
                restMode = restBarMode(true, null, numpadOpen = false, sessionFinished = false, allSetsLogged = false),
                loggedSetCount = 1
            )
        }
        compose.onNodeWithText("1:42").assertIsDisplayed()
        compose.onNodeWithText("Finish workout").assertDoesNotExist()
    }

    @Test
    fun `rest bar running dark`() {
        capture("shell-rest-bar-running-dark", dark = true) {
            SlotSample(
                restMode = restBarMode(true, null, numpadOpen = false, sessionFinished = false, allSetsLogged = false),
                loggedSetCount = 1
            )
        }
        compose.onNodeWithText("1:42").assertIsDisplayed()
    }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `rest bar running at 2x light`() {
        capture("shell-rest-bar-running-2x-light", dark = false) {
            SlotSample(
                restMode = restBarMode(true, null, numpadOpen = false, sessionFinished = false, allSetsLogged = false),
                loggedSetCount = 1
            )
        }
        compose.onNodeWithText("1:42").assertIsDisplayed()
    }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `rest bar running at 2x dark`() {
        capture("shell-rest-bar-running-2x-dark", dark = true) {
            SlotSample(
                restMode = restBarMode(true, null, numpadOpen = false, sessionFinished = false, allSetsLogged = false),
                loggedSetCount = 1
            )
        }
        compose.onNodeWithText("1:42").assertIsDisplayed()
    }

    @Test
    fun `rest bar counting up after zero light`() {
        compose.setContent {
            SampleSurface(dark = false) {
                SlotSample(restMode = RestBarMode.Finished(12), loggedSetCount = 1)
            }
        }
        compose.onNodeWithText("+0:12").assertIsDisplayed()
        compose.onNodeWithText("Finish workout").assertDoesNotExist()
        compose.onRoot().captureRoboImage("src/test/screenshots/shell-rest-bar-done-light.png")
    }

    @Test
    fun `rest bar counting up after zero dark`() {
        compose.setContent {
            SampleSurface(dark = true) {
                SlotSample(restMode = RestBarMode.Finished(12), loggedSetCount = 1)
            }
        }
        compose.onNodeWithText("+0:12").assertIsDisplayed()
        compose.onRoot().captureRoboImage("src/test/screenshots/shell-rest-bar-done-dark.png")
    }

    @Test
    fun `finish bar armed light`() {
        capture("shell-finish-bar-armed-light", dark = false) {
            SlotSample(restMode = RestBarMode.Hidden, loggedSetCount = 1)
        }
        compose.onNodeWithText("Finish workout").assertIsDisplayed()
        compose.onNodeWithText("1:42").assertDoesNotExist()
    }

    @Test
    fun `finish bar armed dark`() {
        capture("shell-finish-bar-armed-dark", dark = true) {
            SlotSample(restMode = RestBarMode.Hidden, loggedSetCount = 1)
        }
        compose.onNodeWithText("Finish workout").assertIsDisplayed()
    }

    @Test
    fun `finish bar with every set logged light`() {
        compose.setContent {
            SampleSurface(dark = false) {
                SlotSample(restMode = RestBarMode.Hidden, loggedSetCount = 8, allSetsLogged = true)
            }
        }
        compose.onNodeWithText("All sets logged · Finish workout").assertIsDisplayed()
        compose.onRoot().captureRoboImage("src/test/screenshots/shell-finish-bar-all-sets-light.png")
    }

    @Test
    fun `finish bar with every set logged dark`() {
        compose.setContent {
            SampleSurface(dark = true) {
                SlotSample(restMode = RestBarMode.Hidden, loggedSetCount = 8, allSetsLogged = true)
            }
        }
        compose.onNodeWithText("All sets logged · Finish workout").assertIsDisplayed()
        compose.onRoot().captureRoboImage("src/test/screenshots/shell-finish-bar-all-sets-dark.png")
    }

    private fun capture(name: String, dark: Boolean, content: @Composable () -> Unit) {
        compose.setContent { SampleSurface(dark = dark) { content() } }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Composable
    private fun SampleSurface(dark: Boolean, content: @Composable () -> Unit) {
        IronLogTheme(darkTheme = dark) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                content()
            }
        }
    }

    @Composable
    private fun SlotSample(
        restMode: RestBarMode,
        loggedSetCount: Int,
        allSetsLogged: Boolean = false
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(Modifier.weight(1f))
            WorkoutBottomSlot(
                content = workoutBottomSlotContent(
                    restMode,
                    finishBarVisible(
                        hasActiveWorkout = true,
                        loggedSetCount = loggedSetCount,
                        numpadOpen = false
                    )
                ),
                restBar = {
                    RestTimerBar(
                        secondsRemaining = 102,
                        selectedDuration = 180,
                        onPresetSelected = {},
                        onAdd30 = {},
                        onSkip = {},
                        doneSecondsAgo = (restMode as? RestBarMode.Finished)?.secondsAgo
                    )
                },
                finishBar = {
                    FinishWorkoutBar(
                        loggedSetCount = loggedSetCount,
                        onFinish = {},
                        allSetsLogged = allSetsLogged
                    )
                }
            )
        }
    }
}
