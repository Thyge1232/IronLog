package com.example.mymenuapp.ui.screens.backup

import android.net.Uri
import com.example.mymenuapp.data.repository.BackupRepository
import com.example.mymenuapp.data.repository.BackupTooNewException
import com.example.mymenuapp.data.repository.BackupVerificationException
import com.example.mymenuapp.data.repository.UserPreferencesRepository
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * BK-02. `lastBackupAt` is the app's only claim about the safety of two years of training, and
 * before this round it was stamped whenever `write` had not thrown.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class BackupViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val backupRepository = mockk<BackupRepository>()
    private val userPrefsRepository = mockk<UserPreferencesRepository>(relaxed = true)
    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs() = 0L
        override fun wallClockMs() = 1_755_400_000_000L
    }
    private val uri = mockk<Uri>()
    private lateinit var viewModel: BackupViewModel

    @Before
    fun setUp() {
        viewModel = BackupViewModel(backupRepository, userPrefsRepository, timeSource)
    }

    @Test
    fun `a verified export stamps the backup time`() {
        coEvery { backupRepository.exportBackup(uri) } returns Result.success(Unit)

        viewModel.onBackupUri(uri)

        coVerify(exactly = 1) { userPrefsRepository.setLastBackupAt(1_755_400_000_000L) }
        assertEquals("Backup complete", viewModel.uiState.value.message)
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

    /**
     * BK-Q3. The message has to carry both numbers: the owner builds this app themselves, so
     * "a newer version" is not something they can check without them.
     */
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
}
