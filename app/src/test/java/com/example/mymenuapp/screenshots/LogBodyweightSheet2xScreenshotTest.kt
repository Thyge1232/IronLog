package com.example.mymenuapp.screenshots

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.screens.analytics.LogBodyweightSheet
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
class LogBodyweightSheet2xScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 10, 20)

    @Test
    fun `bodyweight sheet 2x dark`() {
        compose.setContent {
            IronLogTheme(darkTheme = true) {
                LogBodyweightSheet(
                    date = today,
                    today = today,
                    latestKg = 82.4,
                    onDismiss = {},
                    onSave = {}
                )
            }
        }
        compose.onNodeWithContentDescription("Bodyweight in kilograms").performTextReplacement("124.85")
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/progress-bodyweight-sheet-2x-dark.png")
    }
}
