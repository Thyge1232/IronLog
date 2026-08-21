package com.example.mymenuapp.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.mymenuapp.data.backup.BackupPayload
import com.example.mymenuapp.data.backup.PreferencesSnapshot
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.BackupDao
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BackupRepositoryTest {

    private val context = mockk<Context>(relaxed = true)
    private val db = mockk<AppDatabase>(relaxed = true)
    private val backupDao = mockk<BackupDao>(relaxed = true)
    private val userPrefsRepository = mockk<UserPreferencesRepository>()
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: BackupRepository

    /** Stubbed rather than read from the annotation: these tests are about the comparison. */
    private val APP_DB_VERSION = 41

    @Before
    fun setUp() {
        every { db.backupDao() } returns backupDao
        every { db.openHelper.readableDatabase.version } returns APP_DB_VERSION
        mockkStatic("androidx.room.RoomDatabaseKt")
        coEvery { db.withTransaction<Any?>(any()) } coAnswers {
            secondArg<suspend () -> Any?>().invoke()
        }
        repository = BackupRepository(context, db, userPrefsRepository, testDispatcher)
    }

    @After
    fun tearDown() {
        unmockkStatic("androidx.room.RoomDatabaseKt")
    }

    @Test
    fun `export fails cleanly when the output stream cannot be opened`() = runTest {
        // BK-01 moved the call to the two-argument overload; the one-argument stub would no longer
        // be reached and the test would have passed on a relaxed mock instead of on this branch.
        every { context.contentResolver.openOutputStream(any(), any()) } returns null
        coEvery { userPrefsRepository.exportSnapshot() } returns PreferencesSnapshot()

        val result = repository.exportBackup(mockk<Uri>())

        assertTrue(result.isFailure)
    }

    @Test
    fun `import fails cleanly when the input stream cannot be opened, without touching the database`() = runTest {
        every { context.contentResolver.openInputStream(any()) } returns null

        val result = repository.importBackup(mockk<Uri>())

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { backupDao.clearSets() }
    }

    @Test
    fun `foreign keys are re-enabled even if the restore transaction throws`() = runTest {
        val payloadJson = Json.encodeToString(BackupPayload.serializer(), BackupPayload())
        every { context.contentResolver.openInputStream(any()) } returns payloadJson.byteInputStream()
        coEvery { db.withTransaction<Any?>(any()) } throws RuntimeException("boom")

        val result = repository.importBackup(mockk<Uri>())

        assertTrue(result.isFailure)
        coVerifyOrder {
            db.openHelper.writableDatabase.execSQL("PRAGMA foreign_keys = OFF")
            db.openHelper.writableDatabase.execSQL("PRAGMA foreign_keys = ON")
        }
    }

    @Test
    fun `a successful restore clears every table before inserting, then re-enables foreign keys`() = runTest {
        val payload = BackupPayload()
        val payloadJson = Json.encodeToString(BackupPayload.serializer(), payload)
        every { context.contentResolver.openInputStream(any()) } returns payloadJson.byteInputStream()
        coEvery { userPrefsRepository.importSnapshot(any()) } just Runs

        val result = repository.importBackup(mockk<Uri>())

        assertTrue(result.isSuccess)
        coVerify { backupDao.clearExercises() }
        coVerify { backupDao.insertExercises(any()) }
        coVerify { userPrefsRepository.importSnapshot(payload.preferences) }
        verify { db.openHelper.writableDatabase.execSQL("PRAGMA foreign_keys = ON") }
    }

    /**
     * BK-Q3, the direction that rejects. A file from a schema this build has no migration for is
     * refused, and — the half that matters — refused before `restore` has cleared anything.
     */
    @Test
    fun `a backup from a newer schema is rejected without touching the database`() = runTest {
        val newer = Json.encodeToString(BackupPayload.serializer(), BackupPayload(dbVersion = APP_DB_VERSION + 1))
        every { context.contentResolver.openInputStream(any()) } returns newer.byteInputStream()

        val result = repository.importBackup(mockk<Uri>())

        assertTrue(result.isFailure)
        val e = result.exceptionOrNull()
        assertTrue("expected BackupTooNewException, was $e", e is BackupTooNewException)
        assertEquals(APP_DB_VERSION + 1, (e as BackupTooNewException).fileDbVersion)
        assertEquals(APP_DB_VERSION, e.appDbVersion)
        coVerify(exactly = 0) { backupDao.clearSets() }
        coVerify(exactly = 0) { backupDao.clearExercises() }
        coVerify(exactly = 0) { userPrefsRepository.importSnapshot(any()) }
    }

    /** BK-Q3, the direction that allows: Room migrates upward, so an older file is ordinary. */
    @Test
    fun `a backup from an older schema still restores`() = runTest {
        val older = Json.encodeToString(BackupPayload.serializer(), BackupPayload(dbVersion = 32))
        every { context.contentResolver.openInputStream(any()) } returns older.byteInputStream()
        coEvery { userPrefsRepository.importSnapshot(any()) } just Runs

        val result = repository.importBackup(mockk<Uri>())

        assertTrue("older file was rejected: ${result.exceptionOrNull()}", result.isSuccess)
        coVerify { backupDao.clearExercises() }
        coVerify { backupDao.insertExercises(any()) }
    }

    /** The boundary itself: equal is not newer. An off-by-one here refuses today's own exports. */
    @Test
    fun `a backup from the current schema still restores`() = runTest {
        val same = Json.encodeToString(BackupPayload.serializer(), BackupPayload(dbVersion = APP_DB_VERSION))
        every { context.contentResolver.openInputStream(any()) } returns same.byteInputStream()
        coEvery { userPrefsRepository.importSnapshot(any()) } just Runs

        val result = repository.importBackup(mockk<Uri>())

        assertTrue("current-schema file was rejected: ${result.exceptionOrNull()}", result.isSuccess)
        coVerify { backupDao.insertExercises(any()) }
    }
}
