package com.example.mymenuapp.screenshots

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.repository.PreRestoreCopy
import com.example.mymenuapp.ui.screens.backup.BackupScreen
import com.example.mymenuapp.ui.screens.backup.BackupViewModel
import com.example.mymenuapp.ui.screens.backup.RestoreConfirmDialog
import com.example.mymenuapp.ui.theme.IronLogTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant
import java.util.TimeZone

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class BackupScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val originalTimeZone = TimeZone.getDefault()
    private val preRestoreCopy = PreRestoreCopy(
        fileName = "pre-restore-1790000000000.json",
        exportedAtMillis = Instant.parse("2026-10-26T14:32:00Z").toEpochMilli()
    )

    @Before
    fun setUp() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(originalTimeZone)
    }

    private fun showScreen(
        dark: Boolean,
        state: BackupViewModel.UiState = BackupViewModel.UiState(),
        nowMillis: Long = 1_792_929_600_000L
    ) {
        val viewModel = mockk<BackupViewModel>(relaxed = true)
        every { viewModel.uiState } returns MutableStateFlow(state)
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    BackupScreen(onBack = {}, viewModel = viewModel, nowMillis = nowMillis)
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
    fun `backup with status light`() {
        showScreen(dark = false, state = backedUpState())
        captureScreenRoboImage("src/test/screenshots/backup-status-light.png")
    }

    @Test
    fun `backup with status dark`() {
        showScreen(dark = true, state = backedUpState())
        captureScreenRoboImage("src/test/screenshots/backup-status-dark.png")
    }

    private fun backedUpState() = BackupViewModel.UiState(
        lastBackupAt = Instant.parse("2026-10-23T12:00:00Z").toEpochMilli(),
        lastBackupSizeBytes = 4_404_019L
    )

    @Test
    fun `backup with pre-restore copies light`() {
        showScreen(
            dark = false,
            state = BackupViewModel.UiState(preRestoreCopies = listOf(preRestoreCopy))
        )
        captureScreenRoboImage("src/test/screenshots/backup-pre-restore-light.png")
    }

    @Test
    fun `backup with pre-restore copies dark`() {
        showScreen(
            dark = true,
            state = BackupViewModel.UiState(preRestoreCopies = listOf(preRestoreCopy))
        )
        captureScreenRoboImage("src/test/screenshots/backup-pre-restore-dark.png")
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

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `backup large font light`() {
        showScreen(dark = false)
        captureScreenRoboImage("src/test/screenshots/backup-large-font-light.png")
    }

    @Config(sdk = [34], qualifiers = "w360dp-h873dp-440dpi", fontScale = 1.3f)
    @Test
    fun `backup large font dark`() {
        showScreen(dark = true)
        captureScreenRoboImage("src/test/screenshots/backup-large-font-dark.png")
    }
}
