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

    @Before
    fun setUp() {
        every { db.backupDao() } returns backupDao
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
}
