package com.example.mymenuapp.screenshots

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.ui.screens.backup.BackupScreen
import com.example.mymenuapp.ui.screens.backup.BackupViewModel
import com.example.mymenuapp.ui.screens.backup.RestoreConfirmDialog
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class BackupScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun showScreen(dark: Boolean) {
        val viewModel = mockk<BackupViewModel>(relaxed = true)
        every { viewModel.uiState } returns MutableStateFlow(BackupViewModel.UiState())
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    BackupScreen(onBack = {}, viewModel = viewModel)
                }
            }
        }
        compose.waitForIdle()
    }

    private fun showDialog(dark: Boolean) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    RestoreConfirmDialog(onConfirm = {}, onDismiss = {})
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `backup light`() {
        showScreen(dark = false)
        captureScreenRoboImage("src/test/screenshots/backup-light.png")
    }

    @Test
    fun `backup dark`() {
        showScreen(dark = true)
        captureScreenRoboImage("src/test/screenshots/backup-dark.png")
    }

    @Test
    fun `restore dialog light`() {
        showDialog(dark = false)
        captureScreenRoboImage("src/test/screenshots/restore-dialog-light.png")
    }

    @Test
    fun `restore dialog dark`() {
        showDialog(dark = true)
        captureScreenRoboImage("src/test/screenshots/restore-dialog-dark.png")
    }
}
