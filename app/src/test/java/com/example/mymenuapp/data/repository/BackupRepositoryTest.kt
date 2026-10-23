package com.example.mymenuapp.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.mymenuapp.data.backup.BackupPayload
import com.example.mymenuapp.data.backup.PreferencesSnapshot
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.BackupDao
import com.example.mymenuapp.domain.TimeSource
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
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class BackupRepositoryTest {

    private val context = mockk<Context>(relaxed = true)
    private val db = mockk<AppDatabase>(relaxed = true)
    private val backupDao = mockk<BackupDao>(relaxed = true)
    private val userPrefsRepository = mockk<UserPreferencesRepository>()
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: BackupRepository

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private var now = 1_000L
    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs(): Long = now
        override fun wallClockMs(): Long = now
    }

    private val APP_DB_VERSION = 41

    @Before
    fun setUp() {
        every { db.backupDao() } returns backupDao
        every { db.openHelper.readableDatabase.version } returns APP_DB_VERSION
        every { context.filesDir } returns temporaryFolder.root
        coEvery { userPrefsRepository.exportSnapshot() } returns PreferencesSnapshot()
        mockkStatic("androidx.room.RoomDatabaseKt")
        coEvery { db.withTransaction<Any?>(any()) } coAnswers {
            secondArg<suspend () -> Any?>().invoke()
        }
        repository = BackupRepository(context, db, userPrefsRepository, timeSource, testDispatcher)
    }

    @After
    fun tearDown() {
        unmockkStatic("androidx.room.RoomDatabaseKt")
    }

    @Test
    fun `export fails cleanly when the output stream cannot be opened`() = runTest {
        every { context.contentResolver.openOutputStream(any(), any()) } returns null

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

    /** BK-Q3: a newer file is refused before restore() has cleared anything. */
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

    /** BK-Q3: Room migrates upward, so an older file is ordinary. */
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

    /** The boundary itself: equal is not newer. */
    @Test
    fun `a backup from the current schema still restores`() = runTest {
        val same = Json.encodeToString(BackupPayload.serializer(), BackupPayload(dbVersion = APP_DB_VERSION))
        every { context.contentResolver.openInputStream(any()) } returns same.byteInputStream()
        coEvery { userPrefsRepository.importSnapshot(any()) } just Runs

        val result = repository.importBackup(mockk<Uri>())

        assertTrue("current-schema file was rejected: ${result.exceptionOrNull()}", result.isSuccess)
        coVerify { backupDao.insertExercises(any()) }
    }

    @Test
    fun `import writes the current state to a pre-restore copy before restoring`() = runTest {
        val payloadJson = Json.encodeToString(BackupPayload.serializer(), BackupPayload())
        every { context.contentResolver.openInputStream(any()) } answers { payloadJson.byteInputStream() }
        coEvery { userPrefsRepository.exportSnapshot() } returns PreferencesSnapshot(restTimerSeconds = 240)
        coEvery { userPrefsRepository.importSnapshot(any()) } just Runs
        now = 4_242L

        assertTrue(repository.importBackup(mockk<Uri>()).isSuccess)

        val copy = File(temporaryFolder.root, "pre-restore/pre-restore-4242.json")
        assertTrue("pre-restore copy was not written", copy.isFile)
        val decoded = Json.decodeFromString(BackupPayload.serializer(), copy.readText())
        assertEquals(4_242L, decoded.exportedAtMillis)
        assertEquals(240, decoded.preferences.restTimerSeconds)
    }

    @Test
    fun `a failed pre-restore copy aborts the restore without clearing a table`() = runTest {
        every { context.filesDir } returns temporaryFolder.newFile("not-a-directory")
        val payloadJson = Json.encodeToString(BackupPayload.serializer(), BackupPayload())
        every { context.contentResolver.openInputStream(any()) } answers { payloadJson.byteInputStream() }

        val result = repository.importBackup(mockk<Uri>())

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { backupDao.clearSets() }
        coVerify(exactly = 0) { backupDao.clearExercises() }
        coVerify(exactly = 0) { backupDao.clearMuscleTargets() }
        coVerify(exactly = 0) { userPrefsRepository.importSnapshot(any()) }
    }

    @Test
    fun `the fourth pre-restore copy deletes the oldest`() = runTest {
        val payloadJson = Json.encodeToString(BackupPayload.serializer(), BackupPayload())
        every { context.contentResolver.openInputStream(any()) } answers { payloadJson.byteInputStream() }
        coEvery { userPrefsRepository.importSnapshot(any()) } just Runs

        (1L..4L).forEach { tick ->
            now = tick
            assertTrue(repository.importBackup(mockk<Uri>()).isSuccess)
        }

        val names = File(temporaryFolder.root, "pre-restore").listFiles()!!.map { it.name }.sorted()
        assertEquals(listOf("pre-restore-2.json", "pre-restore-3.json", "pre-restore-4.json"), names)
    }
}
