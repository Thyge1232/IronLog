package com.example.mymenuapp.ui.screens.backup

import android.content.ContentResolver
import android.content.Context
import android.content.UriPermission
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.lifecycle.SavedStateHandle
import com.example.mymenuapp.data.backup.SafAutoBackupHelper
import com.example.mymenuapp.data.backup.SafAutoBackupResult
import com.example.mymenuapp.data.repository.BackupCounts
import com.example.mymenuapp.data.repository.BackupReminderCadence
import com.example.mymenuapp.data.repository.BackupRepository
import com.example.mymenuapp.data.repository.BackupTooNewException
import com.example.mymenuapp.data.repository.BackupVerificationException
import com.example.mymenuapp.data.repository.PreRestoreCopy
import com.example.mymenuapp.data.repository.RestorePreviewCounts
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/** BK-02: `lastBackupAt` is the only claim about the safety of two years of training. */
@OptIn(ExperimentalCoroutinesApi::class)
class BackupViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val backupRepository = mockk<BackupRepository>()
    private val userPrefsRepository = mockk<UserPreferencesRepository>(relaxed = true)
    private val safAutoBackupHelper = mockk<SafAutoBackupHelper>(relaxed = true)
    private val contentResolver = mockk<ContentResolver>(relaxed = true)
    private val context = mockk<Context>(relaxed = true)
    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs() = 0L
        override fun wallClockMs() = 1_755_400_000_000L
    }
    private val uri = mockk<Uri>()
    private val folderUri = mockk<Uri>()
    private val reminderCadenceFlow = MutableStateFlow(BackupReminderCadence.EVERY_14_DAYS)
    private val folderUriFlow = MutableStateFlow<String?>(null)
    private val folderNameFlow = MutableStateFlow<String?>(null)
    private val autoAfterWorkoutFlow = MutableStateFlow(false)
    private lateinit var viewModel: BackupViewModel

    @Before
    fun setUp() {
        coEvery { backupRepository.listPreRestoreCopies() } returns emptyList()
        every { context.contentResolver } returns contentResolver
        every { userPrefsRepository.lastBackupAt } returns flowOf(null)
        every { userPrefsRepository.lastBackupSizeBytes } returns flowOf(null)
        every { userPrefsRepository.backupReminderCadence } returns reminderCadenceFlow
        every { userPrefsRepository.autoBackupFolderUri } returns folderUriFlow
        every { userPrefsRepository.autoBackupFolderName } returns folderNameFlow
        every { userPrefsRepository.autoBackupAfterWorkout } returns autoAfterWorkoutFlow
        mockkStatic(Uri::class)
        every { Uri.parse("content://tree/ironlog") } returns folderUri
        viewModel = newViewModel()
    }

    @After
    fun tearDown() {
        unmockkStatic(Uri::class)
    }

    private fun newViewModel() = BackupViewModel(
        backupRepository = backupRepository,
        userPrefsRepository = userPrefsRepository,
        timeSource = timeSource,
        ioDispatcher = testDispatcher,
        context = context,
        savedStateHandle = SavedStateHandle(),
        safAutoBackupHelper = safAutoBackupHelper
    )

    @Test
    fun `a verified export stamps the backup time`() {
        coEvery { backupRepository.exportBackup(uri) } returns Result.success(Unit)

        viewModel.onBackupUri(uri)

        coVerify(exactly = 1) { userPrefsRepository.setLastBackupAt(1_755_400_000_000L) }
        assertEquals("Backup complete", viewModel.uiState.value.message)
    }

    /** B12-05: the screen can only state a size if the export recorded one. */
    @Test
    fun `a verified export records the written file size`() {
        coEvery { backupRepository.exportBackup(uri) } returns Result.success(Unit)
        val descriptor = mockk<ParcelFileDescriptor>(relaxed = true)
        every { descriptor.statSize } returns 4_404_019L
        every { contentResolver.openFileDescriptor(uri, "r") } returns descriptor

        viewModel.onBackupUri(uri)

        coVerify(exactly = 1) { userPrefsRepository.setLastBackupSizeBytes(4_404_019L) }
    }

    @Test
    fun `an export that failed records no file size`() {
        coEvery { backupRepository.exportBackup(uri) } returns
            Result.failure(IllegalStateException("Cannot open output stream"))

        viewModel.onBackupUri(uri)

        coVerify(exactly = 0) { userPrefsRepository.setLastBackupSizeBytes(any()) }
    }

    /** AC2. */
    @Test
    fun `an export that could not be verified does not stamp the backup time`() {
        coEvery { backupRepository.exportBackup(uri) } returns
            Result.failure(BackupVerificationException("the file could not be decoded: Extra data"))

        viewModel.onBackupUri(uri)

        coVerify(exactly = 0) { userPrefsRepository.setLastBackupAt(any()) }
    }

    /** AC3. */
    @Test
    fun `an export that could not be verified says so, and says not to rely on the file`() {
        coEvery { backupRepository.exportBackup(uri) } returns
            Result.failure(BackupVerificationException("the file could not be decoded: Extra data"))

        viewModel.onBackupUri(uri)

        assertEquals(BACKUP_NOT_VERIFIED, viewModel.uiState.value.message)
        assertEquals(false, viewModel.uiState.value.isWorking)
    }

    /** An ordinary failure keeps its own wording — the two are not the same event. */
    @Test
    fun `an export that failed outright keeps the failure message`() {
        coEvery { backupRepository.exportBackup(uri) } returns
            Result.failure(IllegalStateException("Cannot open output stream"))

        viewModel.onBackupUri(uri)

        assertEquals("Backup failed: Cannot open output stream", viewModel.uiState.value.message)
        coVerify(exactly = 0) { userPrefsRepository.setLastBackupAt(any()) }
    }

    /** BK-Q3: the message carries both schema versions; "newer" alone cannot be checked. */
    @Test
    fun `a restore from a newer schema names both versions and says what to do`() {
        coEvery { backupRepository.importBackup(uri) } returns
            Result.failure(BackupTooNewException(fileDbVersion = 42, appDbVersion = 41))

        viewModel.onRestoreUri(uri)

        assertEquals(
            "This backup is from a newer version of IronLog (database 42, this app has 41). " +
                "Update the app, then try again.",
            viewModel.uiState.value.message
        )
        assertEquals(false, viewModel.uiState.value.isWorking)
    }

    /** The new branch must not swallow the general case — an ordinary failure keeps its wording. */
    @Test
    fun `a restore that failed for any other reason keeps the failure message`() {
        coEvery { backupRepository.importBackup(uri) } returns
            Result.failure(IllegalStateException("Cannot open input stream"))

        viewModel.onRestoreUri(uri)

        assertEquals("Restore failed: Cannot open input stream", viewModel.uiState.value.message)
    }

    @Test
    fun `pre-restore copies are listed when the screen opens`() {
        val copies = listOf(PreRestoreCopy("ironlog-prerestore-1.json", 1L))
        coEvery { backupRepository.listPreRestoreCopies() } returns copies

        val loaded = newViewModel()

        assertEquals(copies, loaded.uiState.value.preRestoreCopies)
    }

    @Test
    fun `restoring a pre-restore copy calls the repository and says it finished`() {
        val fileName = "ironlog-prerestore-1.json"
        coEvery { backupRepository.importPreRestoreCopy(fileName) } returns Result.success(Unit)

        viewModel.restorePreRestoreCopy(fileName)

        coVerify(exactly = 1) { backupRepository.importPreRestoreCopy(fileName) }
        assertEquals(
            "Restore complete",
            viewModel.uiState.value.message
        )
        assertEquals(false, viewModel.uiState.value.isWorking)
    }

    @Test
    fun `a failed pre-restore restore keeps the failure wording`() {
        coEvery { backupRepository.importPreRestoreCopy(any()) } returns
            Result.failure(IllegalStateException("the copy is gone"))

        viewModel.restorePreRestoreCopy("ironlog-prerestore-1.json")

        assertEquals("Restore failed: the copy is gone", viewModel.uiState.value.message)
        assertEquals(false, viewModel.uiState.value.isWorking)
    }

    // R8:LOGIC-018
    // K3:STATE-07
    @Test
    fun `clearing the message after the snackbar keeps it from replaying`() {
        coEvery { backupRepository.exportBackup(uri) } returns
            Result.failure(IllegalStateException("Cannot open output stream"))
        viewModel.onBackupUri(uri)

        assertEquals("Backup failed: Cannot open output stream", viewModel.uiState.value.message)

        viewModel.clearMessage()

        assertNull(viewModel.uiState.value.message)
    }

    // R8:LOGIC-023
    @Test
    fun `the age label clock comes from the injected time source`() {
        assertEquals(1_755_400_000_000L, viewModel.uiState.value.nowMillis)
    }

    @Test
    fun `concurrent backup and restore calls are ignored while working`() {
        val gate = CompletableDeferred<Result<Unit>>()
        coEvery { backupRepository.exportBackup(uri) } coAnswers { gate.await() }

        viewModel.onBackupUri(uri)
        viewModel.onBackupUri(uri)
        viewModel.onRestoreUri(uri)
        viewModel.restorePreRestoreCopy("copy.json")

        assertEquals(true, viewModel.uiState.value.isWorking)
        gate.complete(Result.success(Unit))

        coVerify(exactly = 1) { backupRepository.exportBackup(uri) }
        coVerify(exactly = 0) { backupRepository.importBackup(any()) }
        coVerify(exactly = 0) { backupRepository.importPreRestoreCopy(any()) }
        assertEquals(false, viewModel.uiState.value.isWorking)
    }

    @Test
    fun `successful backup refreshes nowMillis to current wall clock`() {
        var now = 1_755_400_000_000L
        val movingClock = object : TimeSource {
            override fun elapsedRealtimeMs() = 0L
            override fun wallClockMs() = now
        }
        val vm = BackupViewModel(
            backupRepository,
            userPrefsRepository,
            movingClock,
            testDispatcher,
            context
        )
        coEvery { backupRepository.exportBackup(uri) } returns Result.success(Unit)

        now += 60_000L
        vm.onBackupUri(uri)

        assertEquals(1_755_400_060_000L, vm.uiState.value.nowMillis)
    }

    @Test
    fun `picking a restore file populates backup and phone counts on pendingRestore`() {
        every { uri.lastPathSegment } returns "ironlog-backup-2026-10-27-193000.json"
        coEvery { backupRepository.previewRestoreCounts(uri) } returns RestorePreviewCounts(
            backup = BackupCounts(workouts = 142, programs = 3),
            onPhone = BackupCounts(workouts = 148, programs = 2)
        )

        viewModel.onRestoreFilePicked(uri)

        val pending = viewModel.uiState.value.pendingRestore
        assertEquals(142, pending?.backupWorkoutCount)
        assertEquals(3, pending?.backupProgramCount)
        assertEquals(148, pending?.phoneWorkoutCount)
    }

    @Test
    fun `setBackupReminderCadence delegates to preferences repository`() {
        viewModel.setBackupReminderCadence(BackupReminderCadence.OFF)

        coVerify(exactly = 1) { userPrefsRepository.setBackupReminderCadence(BackupReminderCadence.OFF) }
    }

    @Test
    fun `picking an auto-backup folder persists permission, resolves name and saves it`() {
        every { folderUri.toString() } returns "content://tree/ironlog"
        coEvery { safAutoBackupHelper.persistFolderPermission(folderUri) } returns Result.success(Unit)
        coEvery { safAutoBackupHelper.resolveFolderDisplayName(folderUri) } returns "IronLog"

        viewModel.onAutoBackupFolderPicked(folderUri)

        coVerify(exactly = 1) { safAutoBackupHelper.persistFolderPermission(folderUri) }
        coVerify(exactly = 1) { userPrefsRepository.setAutoBackupFolder("content://tree/ironlog", "IronLog") }
        assertEquals("Backup folder set: IronLog", viewModel.uiState.value.message)
    }

    @Test
    fun `failing to persist folder permission reports error and does not save folder`() {
        coEvery { safAutoBackupHelper.persistFolderPermission(folderUri) } returns
            Result.failure(SecurityException("Persistable permission denied"))

        viewModel.onAutoBackupFolderPicked(folderUri)

        coVerify(exactly = 0) { userPrefsRepository.setAutoBackupFolder(any(), any()) }
        assertTrue(viewModel.uiState.value.message?.startsWith("Could not connect backup folder:") == true)
    }

    @Test
    fun `setAutoBackupAfterWorkout ignores enabling without a selected folder`() {
        viewModel.setAutoBackupAfterWorkout(true)

        coVerify(exactly = 0) { userPrefsRepository.setAutoBackupAfterWorkout(true) }

        folderUriFlow.value = "content://tree/ironlog"
        viewModel.setAutoBackupAfterWorkout(true)

        coVerify(exactly = 1) { userPrefsRepository.setAutoBackupAfterWorkout(true) }
    }

    @Test
    fun `disconnectAutoBackupFolder releases permission and clears stored folder`() {
        folderUriFlow.value = "content://tree/ironlog"
        coEvery { safAutoBackupHelper.releaseFolderPermission(folderUri) } just Runs

        viewModel.disconnectAutoBackupFolder()

        coVerify(exactly = 1) { safAutoBackupHelper.releaseFolderPermission(folderUri) }
        coVerify(exactly = 1) { userPrefsRepository.clearAutoBackupFolder() }
    }

    @Test
    fun `backUpToFolderNow exports to folder and stamps backup time and size on success`() {
        folderUriFlow.value = "content://tree/ironlog"
        coEvery { backupRepository.exportBackupToFolder(folderUri, safAutoBackupHelper) } returns
            Result.success(SafAutoBackupResult(uri, "ironlog-auto-backup.json", 2048L))

        viewModel.backUpToFolderNow()

        coVerify(exactly = 1) { userPrefsRepository.setLastBackupAt(1_755_400_000_000L) }
        coVerify(exactly = 1) { userPrefsRepository.setLastBackupSizeBytes(2048L) }
        assertEquals("Folder backup complete", viewModel.uiState.value.message)
        assertFalse(viewModel.uiState.value.isWorking)
    }

    @Test
    fun `runAutoBackupIfEnabled runs only when toggle is on and folder is connected`() {
        folderUriFlow.value = "content://tree/ironlog"
        autoAfterWorkoutFlow.value = false

        viewModel.runAutoBackupIfEnabled()
        coVerify(exactly = 0) { backupRepository.exportBackupToFolder(any(), any()) }

        autoAfterWorkoutFlow.value = true
        coEvery { backupRepository.exportBackupToFolder(folderUri, safAutoBackupHelper) } returns
            Result.success(SafAutoBackupResult(uri, "ironlog-auto-backup.json", 512L))

        viewModel.runAutoBackupIfEnabled()
        coVerify(exactly = 1) { backupRepository.exportBackupToFolder(folderUri, safAutoBackupHelper) }
        coVerify(exactly = 1) { userPrefsRepository.setLastBackupAt(1_755_400_000_000L) }
    }

    @Test
    fun `missing persistedUriPermissions for saved folder sets isAutoBackupPermissionMissing`() {
        every { contentResolver.persistedUriPermissions } returns emptyList()

        folderUriFlow.value = "content://tree/ironlog"

        assertTrue(viewModel.uiState.value.isAutoBackupPermissionMissing)

        val granted = mockk<UriPermission> {
            every { uri } returns folderUri
            every { isReadPermission } returns true
            every { isWritePermission } returns true
        }
        every { contentResolver.persistedUriPermissions } returns listOf(granted)

        viewModel.refreshFolderPermission()

        assertFalse(viewModel.uiState.value.isAutoBackupPermissionMissing)
    }

    @Test
    fun `read-only persistedUriPermission still flags isAutoBackupPermissionMissing`() {
        val readOnly = mockk<UriPermission> {
            every { uri } returns folderUri
            every { isReadPermission } returns true
            every { isWritePermission } returns false
        }
        every { contentResolver.persistedUriPermissions } returns listOf(readOnly)

        folderUriFlow.value = "content://tree/ironlog"

        assertTrue(viewModel.uiState.value.isAutoBackupPermissionMissing)
    }

    @Test
    fun `picking a restore file populates latest workout dates and exportedAt fallback`() {
        every { uri.lastPathSegment } returns "ironlog-auto-backup.json"
        coEvery { backupRepository.previewRestoreCounts(uri) } returns RestorePreviewCounts(
            backup = BackupCounts(
                workouts = 10,
                programs = 2,
                latestWorkoutDate = LocalDate.of(2026, 10, 20)
            ),
            onPhone = BackupCounts(
                workouts = 15,
                programs = 2,
                latestWorkoutDate = LocalDate.of(2026, 10, 25)
            ),
            backupExportedAtMillis = 1_755_400_000_000L
        )

        viewModel.onRestoreFilePicked(uri)

        val pending = viewModel.uiState.value.pendingRestore
        assertEquals(LocalDate.of(2026, 10, 20), pending?.backupLatestWorkoutDate)
        assertEquals(LocalDate.of(2026, 10, 25), pending?.phoneLatestWorkoutDate)
        assertEquals(1_755_400_000_000L, pending?.backupExportedAtMillis)
        assertTrue(!pending?.exportedAtLabel.isNullOrBlank())
    }

    @Test
    fun `activeAction tracks current operation and clears on finish`() {
        val gate = CompletableDeferred<Result<Unit>>()
        coEvery { backupRepository.importBackup(uri) } coAnswers { gate.await() }

        viewModel.onRestoreUri(uri)

        assertTrue(viewModel.uiState.value.isWorking)
        assertEquals(BackupAction.RESTORE, viewModel.uiState.value.activeAction)

        gate.complete(Result.success(Unit))

        assertFalse(viewModel.uiState.value.isWorking)
        assertNull(viewModel.uiState.value.activeAction)
    }
}
