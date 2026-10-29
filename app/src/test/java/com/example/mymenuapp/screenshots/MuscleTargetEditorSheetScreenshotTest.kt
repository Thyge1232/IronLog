package com.example.mymenuapp.screenshots

import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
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
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class MuscleTargetEditorSheetScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    // Baselines pinned (not getDefaultTarget) so a default change cannot redraw the golden.
    private fun show(
        dark: Boolean,
        hiddenMuscles: Set<MuscleGroup> = setOf(MuscleGroup.CALVES),
        chestBaseline: Int = 12
    ) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                MuscleTargetEditorSheet(
                    currentBaselines = mapOf(
                        MuscleGroup.CHEST to chestBaseline,
                        MuscleGroup.BACK to 16,
                        MuscleGroup.SHOULDERS to 10,
                        MuscleGroup.QUADS to 10
                    ),
                    hiddenMuscles = hiddenMuscles,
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

    @Test
    fun `hidden muscle switch reads as off`() {
        show(dark = false, hiddenMuscles = setOf(MuscleGroup.CHEST))

        compose.onNodeWithContentDescription("Show Chest on volume bar").assertIsOff()
    }

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.5f)
    @Test
    fun `muscle target 20 large font light`() {
        show(dark = false, chestBaseline = 20)

        captureScreenRoboImage("src/test/screenshots/muscle-target-20-large-font-light.png")
    }

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.5f)
    @Test
    fun `muscle target 20 large font dark`() {
        show(dark = true, chestBaseline = 20)

        captureScreenRoboImage("src/test/screenshots/muscle-target-20-large-font-dark.png")
    }

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `muscle target title and subtitle at 1_3 font light`() {
        show(dark = false, chestBaseline = 20)

        captureScreenRoboImage("src/test/screenshots/muscle-target-title-subtitle-1-3-light.png")
    }

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `muscle target title and subtitle at 1_3 font dark`() {
        show(dark = true, chestBaseline = 20)

        captureScreenRoboImage("src/test/screenshots/muscle-target-title-subtitle-1-3-dark.png")
    }
}
