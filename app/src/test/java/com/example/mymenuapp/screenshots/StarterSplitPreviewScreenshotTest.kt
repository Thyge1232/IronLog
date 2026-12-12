package com.example.mymenuapp.screenshots

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.domain.StarterSplitId
import com.example.mymenuapp.domain.StarterSplits
import com.example.mymenuapp.ui.screens.training.program.create.StarterSplitPreviewSheet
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
class StarterSplitPreviewScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(name: String, dark: Boolean) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                StarterSplitPreviewSheet(
                    split = StarterSplits.byId(StarterSplitId.UPPER_LOWER_4D),
                    isCreating = false,
                    onDismiss = {},
                    onActivateAndGoToToday = {},
                    onCustomizeInBuilder = {}
                )
            }
        }
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `starter split preview sheet light`() =
        capture("starter-split-preview-light", dark = false)

    @Test
    fun `starter split preview sheet dark`() =
        capture("starter-split-preview-dark", dark = true)
}
