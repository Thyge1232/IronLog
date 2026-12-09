package com.example.mymenuapp.ui.screens.backup

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.app.ActivityOptionsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.repository.BackupReminderCadence
import com.example.mymenuapp.data.repository.PreRestoreCopy
import com.example.mymenuapp.ui.theme.IronLogTheme
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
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
import java.util.TimeZone

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi")
class BackupScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val viewModel = mockk<BackupViewModel>(relaxed = true)
    private val originalTimeZone = TimeZone.getDefault()
    private val copy = PreRestoreCopy(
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

    private fun show(
        state: BackupViewModel.UiState,
        nowMillis: Long = Instant.parse("2026-10-25T12:00:00Z").toEpochMilli()
    ) {
        every { viewModel.uiState } returns MutableStateFlow(state)
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    BackupScreen(onBack = {}, viewModel = viewModel, nowMillis = nowMillis)
                }
            }
        }
        compose.waitForIdle()
    }

    private fun clickRestoreOnCopy() {
        compose.onNodeWithText("Use this copy").performClick()
    }

    @Test
    fun `pre-restore copies show local time and ask before restoring`() {
        show(BackupViewModel.UiState(preRestoreCopies = listOf(copy)))

        compose.onNodeWithText("Automatic safety snapshots").assertExists()
        compose.onNodeWithText("Saved automatically before every restore (keeps the last 3).").assertExists()
        compose.onNodeWithText("26 Oct 2026 14:32").assertExists()

        clickRestoreOnCopy()

        compose.onNodeWithText("Restore this copy?").assertExists()
        compose.onAllNodesWithText("copy from 26 Oct 2026 14:32", substring = true)
            .assertCountEquals(1)
        verify(exactly = 0) { viewModel.restorePreRestoreCopy(any()) }
    }

    @Test
    fun `confirming the copy dialog restores the chosen copy`() {
        show(BackupViewModel.UiState(preRestoreCopies = listOf(copy)))

        clickRestoreOnCopy()
        compose.onNodeWithText("Restore copy").performClick()

        verify(exactly = 1) { viewModel.restorePreRestoreCopy(copy.fileName) }
    }

    @Test
    fun `no pre-restore section without copies`() {
        show(BackupViewModel.UiState())

        compose.onNodeWithText("Automatic safety snapshots").assertDoesNotExist()
    }

    /** B12-05: the three facts that make the backup believable sit together. */
    @Test
    fun `status line states age, status, date and size`() {
        show(
            BackupViewModel.UiState(
                lastBackupAt = Instant.parse("2026-10-23T12:00:00Z").toEpochMilli(),
                lastBackupSizeBytes = 4_404_019L
            )
        )

        compose.onNodeWithText("2 days ago · OK").assertExists()
        compose.onNodeWithText("23 Oct 2026").assertExists()
        compose.onNodeWithText("4.2 MB").assertExists()
        compose.onNodeWithText("Included: workouts, sets, programs, exercises", substring = true)
            .assertExists()
    }

    /** R4:LOGIC-020a: the status row must agree with the Today banner's 24-hour age. */
    @Test
    fun `a backup under 24 hours old reads Today`() {
        show(
            BackupViewModel.UiState(
                lastBackupAt = Instant.parse("2026-10-24T13:00:00Z").toEpochMilli(),
                lastBackupSizeBytes = 4_404_019L
            )
        )

        compose.onNodeWithText("Today · OK").assertExists()
    }

    /** R4:LOGIC-020c: the dialog names what replaces the data, not "the file". */
    @Test
    fun `restore dialog names the data in the backup file as the replacement`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                RestoreConfirmDialog(
                    fileName = "ironlog-backup-2026-10-27-193000.json",
                    exportedAtLabel = "27 Oct 2026 19:30",
                    onConfirm = {},
                    onDismiss = {}
                )
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("replaced with the data in the backup file", substring = true)
            .assertExists()
        compose.onAllNodesWithText("replaced by the file", substring = true).assertCountEquals(0)
        compose.onNodeWithText("ironlog-backup-2026-10-27-193000.json", substring = true)
            .assertExists()
        compose.onNodeWithText("27 Oct 2026 19:30", substring = true).assertExists()
    }

    /** A foreign file name carries no export time; the dialog must not invent one. */
    @Test
    fun `restore dialog shows only the file name when it has no export stamp`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                RestoreConfirmDialog(
                    fileName = "my-backup.json",
                    exportedAtLabel = null,
                    onConfirm = {},
                    onDismiss = {}
                )
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("File: my-backup.json", substring = true).assertExists()
        compose.onAllNodesWithText("Exported", substring = true).assertCountEquals(0)
    }

    /** UX-045: the Restore card warns once; the dialog carries the detail. */
    @Test
    fun `restore card warns once`() {
        show(BackupViewModel.UiState())

        compose.onAllNodesWithText("Replaces all data on this phone", substring = true)
            .assertCountEquals(1)
        compose.onAllNodesWithText("Overwrites your current data", substring = true)
            .assertCountEquals(0)
    }

    // R8:LOGIC-023
    @Test
    fun `restore dialog says that sets are replaced too`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                RestoreConfirmDialog(
                    fileName = "ironlog-backup-2026-10-27-193000.json",
                    exportedAtLabel = null,
                    onConfirm = {},
                    onDismiss = {}
                )
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("workouts, sets, programs", substring = true).assertExists()
    }

    @Test
    fun `restore dialog shows backup counts vs phone counts when available`() {
        compose.setContent {
            IronLogTheme(darkTheme = false) {
                RestoreConfirmDialog(
                    fileName = "ironlog-backup-2026-10-27-193000.json",
                    exportedAtLabel = "27 Oct 2026 19:30",
                    backupWorkoutCount = 142,
                    backupProgramCount = 3,
                    phoneWorkoutCount = 148,
                    onConfirm = {},
                    onDismiss = {}
                )
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("Backup: 142 workouts · 3 programs", substring = true).assertExists()
        compose.onNodeWithText("On this phone: 148 workouts", substring = true).assertExists()
    }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `backup metadata stacks vertically at 2x font scale`() {
        show(
            BackupViewModel.UiState(
                lastBackupAt = Instant.parse("2026-10-23T12:00:00Z").toEpochMilli(),
                lastBackupSizeBytes = 4_404_019L
            )
        )

        val lastBackupBounds = compose.onNodeWithText("Last backup").getUnclippedBoundsInRoot()
        val sizeBounds = compose.onNodeWithText("Size").getUnclippedBoundsInRoot()
        assertTrue(
            "Size (${sizeBounds.top}) skal ligge under Last backup (${lastBackupBounds.bottom}) ved 2x",
            sizeBounds.top >= lastBackupBounds.bottom
        )
    }

    /** STATE-09: a recreate must keep the dialog for the file the owner already picked. */
    @Test
    fun `the picked restore file and its dialog survive a recreate`() {
        val registry = TestActivityResultRegistry()
        val stateFlow = MutableStateFlow(BackupViewModel.UiState())
        every { viewModel.uiState } returns stateFlow
        every { viewModel.onRestoreFilePicked(any()) } answers {
            val uri = firstArg<Uri?>()
            if (uri != null) {
                val fileName = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: uri.toString()
                stateFlow.value = stateFlow.value.copy(
                    pendingRestore = PendingRestore(uri, fileName, restoreExportedAtLabel(fileName))
                )
            }
        }
        val tester = StateRestorationTester(compose)
        tester.setContent {
            CompositionLocalProvider(
                LocalActivityResultRegistryOwner provides TestRegistryOwner(registry)
            ) {
                IronLogTheme(darkTheme = false) {
                    Surface(color = MaterialTheme.colorScheme.background) {
                        BackupScreen(
                            onBack = {},
                            viewModel = viewModel,
                            nowMillis = Instant.parse("2026-10-25T12:00:00Z").toEpochMilli()
                        )
                    }
                }
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("Restore from file").performClick()
        compose.runOnIdle {
            registry.deliver(
                Intent().setData(
                    Uri.parse("content://test/ironlog-backup-2026-10-27-193000.json")
                )
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("Restore from file?").assertExists()

        tester.emulateSavedInstanceStateRestore()
        compose.waitForIdle()

        compose.onNodeWithText("Restore from file?").assertExists()
        compose.onNodeWithText("Exported 27 Oct 2026 19:30", substring = true).assertExists()
        verify(exactly = 0) { viewModel.onRestoreUri(any()) }
    }

    /** STATE-09: the same rule for a pre-restore copy chosen from the list. */
    @Test
    fun `the pre-restore copy dialog survives a recreate`() {
        every { viewModel.uiState } returns
            MutableStateFlow(BackupViewModel.UiState(preRestoreCopies = listOf(copy)))
        val tester = StateRestorationTester(compose)
        tester.setContent {
            IronLogTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    BackupScreen(
                        onBack = {},
                        viewModel = viewModel,
                        nowMillis = Instant.parse("2026-10-25T12:00:00Z").toEpochMilli()
                    )
                }
            }
        }
        compose.waitForIdle()

        clickRestoreOnCopy()
        compose.onNodeWithText("Restore this copy?").assertExists()

        tester.emulateSavedInstanceStateRestore()
        compose.waitForIdle()

        compose.onNodeWithText("Restore this copy?").assertExists()
        compose.onNodeWithText("copy from 26 Oct 2026 14:32", substring = true).assertExists()
        verify(exactly = 0) { viewModel.restorePreRestoreCopy(any()) }
    }

    @Test
    fun `selecting reminder cadence invokes viewModel`() {
        show(BackupViewModel.UiState(backupReminderCadence = BackupReminderCadence.EVERY_14_DAYS))

        compose.onNodeWithText("30 days").performScrollTo().performClick()

        verify(exactly = 1) {
            viewModel.setBackupReminderCadence(BackupReminderCadence.EVERY_30_DAYS)
        }
    }

    @Test
    fun `choosing a folder launches OpenDocumentTree and delivers Uri`() {
        val registry = TestActivityResultRegistry()
        every { viewModel.uiState } returns MutableStateFlow(BackupViewModel.UiState())
        compose.setContent {
            CompositionLocalProvider(
                LocalActivityResultRegistryOwner provides TestRegistryOwner(registry)
            ) {
                IronLogTheme(darkTheme = false) {
                    Surface(color = MaterialTheme.colorScheme.background) {
                        BackupScreen(
                            onBack = {},
                            viewModel = viewModel,
                            nowMillis = Instant.parse("2026-10-25T12:00:00Z").toEpochMilli()
                        )
                    }
                }
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("Choose folder").performScrollTo().performClick()
        val picked = Uri.parse("content://com.android.externalstorage.documents/tree/primary%3AIronLog")
        compose.runOnIdle {
            registry.deliver(Intent().setData(picked))
        }
        compose.waitForIdle()

        verify(exactly = 1) { viewModel.onAutoBackupFolderPicked(picked) }
    }

    @Test
    fun `connected folder displays name, auto-backup toggle and folder actions`() {
        show(
            BackupViewModel.UiState(
                autoBackupFolderUri = "content://tree/ironlog",
                autoBackupFolderName = "Syncthing Backups",
                autoBackupAfterWorkout = false
            )
        )

        compose.onNodeWithText("Syncthing Backups").performScrollTo().assertExists()
        compose.onNodeWithText("Auto-backup after workout").performScrollTo().performClick()
        verify(exactly = 1) { viewModel.setAutoBackupAfterWorkout(true) }

        compose.onNodeWithText("Back up to folder now").performScrollTo().performClick()
        verify(exactly = 1) { viewModel.backUpToFolderNow() }

        compose.onNodeWithText("Disconnect folder").performScrollTo().performClick()
        verify(exactly = 1) { viewModel.disconnectAutoBackupFolder() }
    }

    @Config(sdk = [34], qualifiers = "w393dp-h873dp-440dpi", fontScale = 2.0f)
    @Test
    fun `folder management buttons stack vertically at 2x font scale`() {
        show(
            BackupViewModel.UiState(
                autoBackupFolderUri = "content://tree/ironlog",
                autoBackupFolderName = "Syncthing Backups",
                autoBackupAfterWorkout = true
            )
        )

        compose.onNodeWithText("Disconnect folder").performScrollTo()
        val changeBounds = compose.onNodeWithText("Change folder").getUnclippedBoundsInRoot()
        val disconnectBounds = compose.onNodeWithText("Disconnect folder").getUnclippedBoundsInRoot()
        assertTrue(
            "Disconnect (${disconnectBounds.top}) skal ligge under Change (${changeBounds.bottom}) ved 2x",
            disconnectBounds.top >= changeBounds.bottom
        )
    }
}

/** SAF answers through the registry; the test needs the same door to pick a file. */
private class TestActivityResultRegistry : ActivityResultRegistry() {
    private var requestCode: Int? = null

    override fun <I, O> onLaunch(
        requestCode: Int,
        contract: ActivityResultContract<I, O>,
        input: I,
        options: ActivityOptionsCompat?
    ) {
        this.requestCode = requestCode
    }

    fun deliver(intent: Intent) {
        dispatchResult(checkNotNull(requestCode), Activity.RESULT_OK, intent)
    }
}

private class TestRegistryOwner(
    override val activityResultRegistry: ActivityResultRegistry
) : ActivityResultRegistryOwner
