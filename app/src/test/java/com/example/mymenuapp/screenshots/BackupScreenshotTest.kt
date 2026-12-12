package com.example.mymenuapp.screenshots

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.repository.BackupReminderCadence
import com.example.mymenuapp.data.repository.PreRestoreCopy
import com.example.mymenuapp.ui.components.LocalBottomBarPadding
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant
import java.time.LocalDate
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
        nowMillis: Long = 1_792_929_600_000L,
        bottomBarPadding: Dp = 0.dp
    ) {
        val viewModel = mockk<BackupViewModel>(relaxed = true)
        every { viewModel.uiState } returns MutableStateFlow(state)
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    CompositionLocalProvider(LocalBottomBarPadding provides bottomBarPadding) {
                        BackupScreen(onBack = {}, viewModel = viewModel, nowMillis = nowMillis)
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun showDialog(dark: Boolean) {
        compose.setContent {
            IronLogTheme(darkTheme = dark) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    RestoreConfirmDialog(
                        fileName = "ironlog-backup-2026-10-27-193000.json",
                        exportedAtLabel = "27 Oct 2026 19:30",
                        backupWorkoutCount = 142,
                        backupProgramCount = 3,
                        phoneWorkoutCount = 148,
                        backupLatestWorkoutDate = LocalDate.of(2026, 10, 20),
                        phoneLatestWorkoutDate = LocalDate.of(2026, 10, 25),
                        onConfirm = {},
                        onDismiss = {}
                    )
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

    private fun folderConnectedState() = BackupViewModel.UiState(
        lastBackupAt = Instant.parse("2026-10-23T12:00:00Z").toEpochMilli(),
        lastBackupSizeBytes = 4_404_019L,
        backupReminderCadence = BackupReminderCadence.EVERY_30_DAYS,
        autoBackupFolderUri = "content://tree/ironlog",
        autoBackupFolderName = "IronLog Backups",
        autoBackupAfterWorkout = true
    )

    @Test
    fun `backup folder connected light`() {
        showScreen(dark = false, state = folderConnectedState())
        compose.onNodeWithText("Disconnect folder").performScrollTo()
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/backup-folder-light.png")
    }

    @Test
    fun `backup folder connected dark`() {
        showScreen(dark = true, state = folderConnectedState())
        compose.onNodeWithText("Disconnect folder").performScrollTo()
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/backup-folder-dark.png")
    }

    @Test
    fun `backup folder reconnect warning light`() {
        showScreen(
            dark = false,
            state = folderConnectedState().copy(isAutoBackupPermissionMissing = true)
        )
        captureScreenRoboImage("src/test/screenshots/backup-reconnect-light.png")
    }

    @Test
    fun `backup folder reconnect warning dark`() {
        showScreen(
            dark = true,
            state = folderConnectedState().copy(isAutoBackupPermissionMissing = true)
        )
        captureScreenRoboImage("src/test/screenshots/backup-reconnect-dark.png")
    }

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

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `backup 2x light`() {
        showScreen(dark = false)
        captureScreenRoboImage("src/test/screenshots/backup-2x-light.png")
    }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `backup 2x dark`() {
        showScreen(dark = true)
        captureScreenRoboImage("src/test/screenshots/backup-2x-dark.png")
    }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `backup content ends above the bottom inset`() {
        showScreen(dark = false, bottomBarPadding = 24.dp)
        repeat(4) {
            compose.onNode(hasScrollAction()).performTouchInput { swipeUp() }
            compose.waitForIdle()
        }
        val root = compose.onRoot().getUnclippedBoundsInRoot()
        val last = compose.onNodeWithText("Restore from file").getUnclippedBoundsInRoot()
        assertTrue(
            "indholdet ender ved ${last.bottom}; insetkravet er ${root.bottom - 24.dp}",
            last.bottom <= root.bottom - 24.dp
        )
    }
}
