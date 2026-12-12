package com.example.mymenuapp.screenshots

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.repository.ThemeMode
import com.example.mymenuapp.ui.screens.settings.SettingsScreen
import com.example.mymenuapp.ui.screens.settings.SettingsUiState
import com.example.mymenuapp.ui.screens.settings.SettingsViewModel
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.captureRoboImage
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    private fun setContent(
        dark: Boolean,
        areTimerNotificationsEnabled: Boolean = true
    ) {
        val viewModel = mockk<SettingsViewModel>(relaxed = true)
        every { viewModel.uiState } returns MutableStateFlow(
            SettingsUiState(
                restTimerSeconds = 120,
                isTimerSoundEnabled = false,
                isTimerBeepEnabled = true,
                themeMode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT,
                lastBackupAt = 1_792_756_800_000L,
                areTimerNotificationsEnabled = areTimerNotificationsEnabled
            )
        )
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    SettingsScreen(
                        onBack = {},
                        onNavigateToBackup = {},
                        onNavigateToAiExport = {},
                        appVersion = "1.0 (1)",
                        nowMillis = 1_792_929_600_000L,
                        viewModel = viewModel
                    )
                }
            }
        }
    }

    private fun capture(
        name: String,
        dark: Boolean,
        areTimerNotificationsEnabled: Boolean = true,
        verify: () -> Unit = {}
    ) {
        setContent(dark = dark, areTimerNotificationsEnabled = areTimerNotificationsEnabled)
        verify()
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `settings light`() = capture("settings-light", dark = false) {
        compose.onNodeWithText("Light").assertIsSelected()
        compose.onNodeWithText("Dark").assertIsNotSelected()
    }

    // R5:DS-002: Settings-skærmen er ikke en fane og skal ikke tilbyde sin egen indgang.
    @Test
    fun `the settings screen offers no Settings entry of its own`() {
        setContent(dark = false)

        compose.onNodeWithContentDescription("Back").assertExists()
        compose.onAllNodesWithContentDescription("Settings").assertCountEquals(0)
    }

    @Test
    fun `default rest displays compact pill and fallback subtitle`() {
        setContent(dark = false)

        compose.onNodeWithText("2:00 ▾").assertExists()
        compose.onNodeWithText("Fallback when an exercise has no custom timer").assertExists()
        compose.onAllNodesWithText(" · Change").assertCountEquals(0)
        compose.onAllNodesWithText("Used when an exercise has no own rest").assertCountEquals(0)
    }

    @Test
    fun `the default rest menu offers every shared preset`() {
        setContent(dark = false)

        compose.onNodeWithText("Default rest").performClick()
        compose.onNodeWithText("5:00").assertExists()
    }

    @Test
    fun `the backup row states one relative age`() {
        setContent(dark = false)

        compose.onNodeWithText("Backed up 2 days ago").assertExists()
        compose.onAllNodesWithText("23 Oct 2026").assertCountEquals(0)
    }

    @Test
    fun `the music row says what happens`() {
        setContent(dark = false)

        compose.onNodeWithText("Lower music when rest ends").assertExists()
        compose.onAllNodesWithText("Duck music when rest ends").assertCountEquals(0)
    }

    @Test
    fun `the rest-timer and workout switches are toggled by their whole row`() {
        setContent(dark = false)

        compose.onAllNodes(isToggleable()).assertCountEquals(6)
        compose.onAllNodes(isToggleable())[0].assertIsOn()
        compose.onAllNodes(isToggleable())[1].assertIsOff()
        compose.onAllNodes(isToggleable())[2].assertIsOn()
        compose.onAllNodes(isToggleable())[3].assertIsOff()
        compose.onAllNodes(isToggleable())[4].assertIsOff()
        compose.onAllNodes(isToggleable())[5].assertIsOn()
        compose.onNodeWithText("Beep when rest ends").assertExists()
        compose.onNodeWithText("Vibrate when rest ends").assertExists()
        compose.onNodeWithText("Keep screen awake during workout").assertExists()
        compose.onNodeWithText("25 kg plates").assertExists()
        compose.onNodeWithText("1.25 kg microplates").assertExists()
    }

    @Test
    fun `settings notifications blocked dark`() = capture(
        name = "settings-notifications-blocked-dark",
        dark = true,
        areTimerNotificationsEnabled = false
    ) {
        compose.onNodeWithText("Lock-screen timer notifications off").assertExists()
        compose.onNodeWithText("Turn on").assertExists()
    }

    @Test
    fun `settings dark`() = capture("settings-dark", dark = true)

    @Test
    fun `the theme choices are 48dp and the selected mode is marked`() {
        setContent(dark = true)

        val dark = compose.onNodeWithText("Dark")
        dark.assertIsSelected()
        assertEquals(48f, dark.getUnclippedBoundsInRoot().height.value, 0.5f)
    }

    @Test
    fun `the section labels share the screen margin`() {
        setContent(dark = false)

        val appearance = compose.onNodeWithText("APPEARANCE").getUnclippedBoundsInRoot().left
        val data = compose.onNodeWithText("DATA").getUnclippedBoundsInRoot().left

        assertEquals(appearance.value, data.value, 0.5f)
    }

    @Test
    fun `the AI Coach Studio row sits in its own section below Data`() {
        setContent(dark = true)

        val data = compose.onNodeWithText("DATA").getUnclippedBoundsInRoot()
        val backup = compose.onNodeWithText("Backup & Restore").getUnclippedBoundsInRoot()
        val coach = compose.onNodeWithText("AI COACH").getUnclippedBoundsInRoot()
        val studio = compose.onNodeWithText("AI Coach Studio").getUnclippedBoundsInRoot()

        assertTrue(coach.top > data.bottom)
        assertTrue(coach.top >= backup.bottom)
        assertTrue(studio.top > coach.bottom)
    }

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `settings large font light`() = capture("settings-large-font-light", dark = false)

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `settings large font dark`() = capture("settings-large-font-dark", dark = true)
}
