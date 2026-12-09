package com.example.mymenuapp.ui.screens.backup

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.example.mymenuapp.data.repository.BackupCounts
import com.example.mymenuapp.data.repository.BackupRepository
import com.example.mymenuapp.data.repository.BackupTooNewException
import com.example.mymenuapp.data.repository.BackupVerificationException
import com.example.mymenuapp.data.repository.PreRestoreCopy
import com.example.mymenuapp.data.repository.RestorePreviewCounts
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** BK-02: `lastBackupAt` is the only claim about the safety of two years of training. */
@OptIn(ExperimentalCoroutinesApi::class)
class BackupViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val backupRepository = mockk<BackupRepository>()
    private val userPrefsRepository = mockk<UserPreferencesRepository>(relaxed = true)
    private val contentResolver = mockk<ContentResolver>(relaxed = true)
    private val context = mockk<Context>(relaxed = true)
    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs() = 0L
        override fun wallClockMs() = 1_755_400_000_000L
    }
    private val uri = mockk<Uri>()
    private lateinit var viewModel: BackupViewModel

    @Before
    fun setUp() {
        coEvery { backupRepository.listPreRestoreCopies() } returns emptyList()
        every { context.contentResolver } returns contentResolver
        every { userPrefsRepository.lastBackupAt } returns flowOf(null)
        every { userPrefsRepository.lastBackupSizeBytes } returns flowOf(null)
        viewModel = newViewModel()
    }

    private fun newViewModel() = BackupViewModel(
        backupRepository,
        userPrefsRepository,
        timeSource,
        testDispatcher,
        context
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
            "Restore complete — restart recommended",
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
}
