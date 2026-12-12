package com.example.mymenuapp.ui.screens.settings

import android.app.Application
import android.provider.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.health.HealthConnectAvailability
import com.example.mymenuapp.ui.theme.IronLogTheme
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class SettingsScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private fun mount(state: SettingsUiState): SettingsViewModel {
        val viewModel = mockk<SettingsViewModel>(relaxed = true)
        every { viewModel.uiState } returns MutableStateFlow(state)
        compose.setContent {
            IronLogTheme(darkTheme = false) {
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
        return viewModel
    }

    @Test
    fun `vibrate, keep-screen-awake, and plate switches delegate clicks to viewModel`() {
        val viewModel = mount(
            SettingsUiState(
                isTimerVibrateEnabled = true,
                keepScreenAwakeDuringWorkout = false,
                plate25KgEnabled = false,
                plate125KgEnabled = true
            )
        )

        compose.onNodeWithText("Vibrate when rest ends").assertIsOn().performClick()
        verify { viewModel.setTimerVibrateEnabled(false) }

        compose.onNodeWithText("Keep screen awake during workout").assertIsOff().performClick()
        verify { viewModel.setKeepScreenAwakeDuringWorkout(true) }

        compose.onNode(hasScrollAction()).performScrollToNode(hasText("25 kg plates"))
        compose.onNodeWithText("25 kg plates").assertIsOff().performClick()
        verify { viewModel.setPlate25KgEnabled(true) }

        compose.onNodeWithText("1.25 kg microplates").assertIsOn().performClick()
        verify { viewModel.setPlate125KgEnabled(false) }
    }

    @Test
    fun `post-peak straight sets drop segmented control shows options and delegates selection`() {
        val viewModel = mount(SettingsUiState(postPeakStraightSetsDropPct = 10))

        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Post-Peak Straight Sets drop"))
        compose.onNodeWithText("Post-Peak Straight Sets drop").assertExists()
        compose.onNodeWithText("Reduces straight-set weights after a Peak block (skipped deloads drop once)")
            .assertExists()
        compose.onNodeWithText("Off").assertIsNotSelected()
        compose.onNodeWithText("−5%").assertIsNotSelected()
        compose.onNodeWithText("−10%").assertIsSelected()
        compose.onNodeWithText("−15%").assertIsNotSelected()

        compose.onNodeWithText("−15%").performClick()
        verify { viewModel.setPostPeakStraightSetsDropPct(15) }

        compose.onNodeWithText("Off").performClick()
        verify { viewModel.setPostPeakStraightSetsDropPct(0) }
    }

    @Test
    fun `default rest row uses compact picker pill and custom timer copy`() {
        mount(SettingsUiState(restTimerSeconds = 120))

        compose.onNodeWithText("2:00 ▾").assertExists()
        compose.onNodeWithText("Fallback when an exercise has no custom timer").assertExists()
    }

    @Test
    fun `blocked timer notifications show warning row and Turn on launches OS settings intent`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val shadowApp = Shadows.shadowOf(app)
        mount(
            SettingsUiState(
                areTimerNotificationsEnabled = false,
                askedNotificationPermission = true
            )
        )

        compose.onNodeWithText("Lock-screen timer notifications off").assertExists()
        compose.onNodeWithText("Turn on").performClick()

        val startedIntent = shadowApp.nextStartedActivity
        assertNotNull("Expected notification settings intent", startedIntent)
        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, startedIntent.action)
        assertEquals(app.packageName, startedIntent.getStringExtra(Settings.EXTRA_APP_PACKAGE))
    }

    @Test
    fun `version line sits in scroll column without closed test text`() {
        mount(SettingsUiState())

        compose.onNode(hasScrollAction()).performScrollToNode(hasText("IronLog 1.0 (1)"))
        compose.onNodeWithText("IronLog 1.0 (1)").assertExists()
        assertFalse(settingsVersionLabel("1.0").contains("closed test", ignoreCase = true))
    }

    @Test
    fun `health connect row displays offline subtitle and opens info dialog when unavailable`() {
        mount(SettingsUiState(healthConnectAvailability = HealthConnectAvailability.UNAVAILABLE))

        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Health Connect"))
        compose.onNodeWithText("Health Connect").assertExists()
        compose.onNodeWithText("Unavailable on this device · 100% offline").assertExists()

        compose.onNodeWithText("Health Connect").performClick()
        compose.onNodeWithText("Got it").assertExists()
    }
}
