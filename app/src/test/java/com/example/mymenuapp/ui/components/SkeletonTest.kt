package com.example.mymenuapp.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Programlistens skeleton i begge temaer; pillen har hairline, og den sidste blok er ikke en cirkel. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class SkeletonTest {

    @get:Rule
    val compose = createComposeRule()

    private fun render(dark: Boolean) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ProgramListSkeleton(
                        modifier = Modifier.padding(vertical = 16.dp),
                        cards = 1
                    )
                }
            }
        }
        compose.waitForIdle()
    }

    private fun capture(name: String, dark: Boolean) {
        render(dark = dark)
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `program list skeleton light`() = capture("skeleton-program-list-light", dark = false)

    @Test
    fun `program list skeleton dark`() = capture("skeleton-program-list-dark", dark = true)

    @Test
    fun `program list skeleton announces loading`() {
        render(dark = false)
        compose.onNodeWithContentDescription("Loading programs").assertExists()
    }

    private fun renderWorkout(dark: Boolean) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    WorkoutPageSkeleton(
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `workout page skeleton light`() {
        renderWorkout(dark = false)
        compose.onRoot().captureRoboImage("src/test/screenshots/skeleton-workout-page-light.png")
    }

    @Test
    fun `workout page skeleton dark`() {
        renderWorkout(dark = true)
        compose.onRoot().captureRoboImage("src/test/screenshots/skeleton-workout-page-dark.png")
    }

    @Test
    fun `workout page skeleton announces loading`() {
        renderWorkout(dark = false)
        compose.onNodeWithContentDescription("Loading workout").assertExists()
    }

    @Test
    fun `loading area shows its label as text, not only in semantics (K-B2-2)`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                LoadingArea(label = "Working")
            }
        }

        compose.onNodeWithText("Working").assertExists()
        compose.onNodeWithContentDescription("Working").assertDoesNotExist()
    }
}
