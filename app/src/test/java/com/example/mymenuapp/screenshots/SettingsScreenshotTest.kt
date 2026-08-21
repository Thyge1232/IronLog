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

/**
 * The settings screen had no golden at all, so `verifyDesign` was blind to it — which is how the
 * About row could be reshaped with all three gates green.
 *
 * What it guards is the left edge. That row's own history is a misalignment: S4 found it as a
 * hand-rolled Row starting 78 px left of the rows above it. Taking its card away on 2026-08-21 put
 * the same hazard back, because the card was what supplied the 16 dp.
 *
 * `lastBackupAt` is pinned, or the Backup row's date moves every day and the image never matches.
 */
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

    /**
     * The measurement the golden cannot make on its own: the About row's left edge against the
     * card rows'. Removing the card removed the 16 dp that produced this alignment, so the
     * assertion names what would break rather than leaving it to a reader of the PNG.
     *
     * Compared against "Beep when rest ends" and not against a clickable row: a clickable row
     * MERGES its semantics, so onNodeWithText returns the Row for those and the bare Text for the
     * others. Measured, after that mistake failed this test once: the clickable rows report 32.0
     * dp (the row origin) and the unclickable ones 60.36 dp (origin + 18 dp icon + 10 dp spacer).
     * Both rows here put the same icon and spacer in front of the label, so equal label edges
     * mean equal row origins.
     */
    @Test
    fun `the About row's left edge matches the rows inside the cards`() {
        setContent(dark = false)

        val about = compose.onNodeWithText("IronLog").getUnclippedBoundsInRoot().left
        val inCard = compose.onNodeWithText("Beep when rest ends").getUnclippedBoundsInRoot().left

        assertEquals(inCard.value, about.value, 0.5f)
    }
}
