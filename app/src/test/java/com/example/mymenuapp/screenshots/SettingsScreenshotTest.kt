package com.example.mymenuapp.screenshots

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.screens.settings.SettingsScreen
import com.example.mymenuapp.ui.screens.settings.SettingsUiState
import com.example.mymenuapp.ui.screens.settings.SettingsViewModel
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Settings i begge temaer; `lastBackupAt` er pinnet, så datoen ikke flytter sig. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class SettingsScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun setContent(dark: Boolean) {
        val viewModel = mockk<SettingsViewModel>(relaxed = true)
        every { viewModel.uiState } returns MutableStateFlow(
            SettingsUiState(lastBackupAt = 1_755_400_000_000L)
        )
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    SettingsScreen(
                        onNavigateToBackup = {},
                        onNavigateToAiExport = {},
                        appVersion = "1.0 (1)",
                        viewModel = viewModel
                    )
                }
            }
        }
    }

    private fun capture(name: String, dark: Boolean) {
        setContent(dark = dark)
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `settings light`() = capture("settings-light", dark = false)

    @Test
    fun `settings dark`() = capture("settings-dark", dark = true)

    /** Clickable rows merge semantics and report the row origin; both compared rows are bare. */
    @Test
    fun `the About row's left edge matches the rows inside the cards`() {
        setContent(dark = false)

        val about = compose.onNodeWithText("IronLog").getUnclippedBoundsInRoot().left
        val inCard = compose.onNodeWithText("Beep when rest ends").getUnclippedBoundsInRoot().left

        assertEquals(inCard.value, about.value, 0.5f)
    }
}
