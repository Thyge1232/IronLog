package com.example.mymenuapp.screenshots

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.ui.screens.training.volume.MuscleTargetEditorSheet
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// captureScreenRoboImage: ModalBottomSheet renders in its own window, so onRoot() holds only the host.
// Both themes: footerTopEdge() is a no-op in light.
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class MuscleTargetEditorSheetScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    // Baselines pinned (not getDefaultTarget) so a default change cannot redraw the golden.
    private fun show(dark: Boolean) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                MuscleTargetEditorSheet(
                    currentBaselines = mapOf(
                        MuscleGroup.CHEST to 12,
                        MuscleGroup.BACK to 16,
                        MuscleGroup.SHOULDERS to 10,
                        MuscleGroup.QUADS to 10
                    ),
                    hiddenMuscles = setOf(MuscleGroup.CALVES),
                    activeBlock = BlockType.ACCUMULATION,
                    volumeMultiplier = 1.2f,
                    onDismiss = {},
                    onSaveTargets = {},
                    onToggleVisibility = {}
                )
            }
        }
    }

    @Test
    fun `configure volume footer light`() {
        show(dark = false)
        captureScreenRoboImage("src/test/screenshots/configure-volume-footer-light.png")
    }

    @Test
    fun `configure volume footer dark`() {
        show(dark = true)
        captureScreenRoboImage("src/test/screenshots/configure-volume-footer-dark.png")
    }
}
