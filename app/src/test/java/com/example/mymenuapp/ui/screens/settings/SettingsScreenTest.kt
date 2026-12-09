package com.example.mymenuapp.ui.screens.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.theme.IronLogTheme
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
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
    fun `vibrate and keep-screen-awake switches delegate clicks to viewModel`() {
        val viewModel = mount(
            SettingsUiState(
                isTimerVibrateEnabled = true,
                keepScreenAwakeDuringWorkout = false
            )
        )

        compose.onNodeWithText("Vibrate when rest ends").assertIsOn().performClick()
        verify { viewModel.setTimerVibrateEnabled(false) }

        compose.onNodeWithText("Keep screen awake during workout").assertIsOff().performClick()
        verify { viewModel.setKeepScreenAwakeDuringWorkout(true) }
    }

    @Test
    fun `default rest row uses compact picker pill and custom timer copy`() {
        mount(SettingsUiState(restTimerSeconds = 120))

        compose.onNodeWithText("2:00 ▾").assertExists()
        compose.onNodeWithText("Fallback when an exercise has no custom timer").assertExists()
    }
}
