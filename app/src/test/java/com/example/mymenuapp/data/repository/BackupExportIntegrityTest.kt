package com.example.mymenuapp.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.mymenuapp.data.backup.BackupPayload
import com.example.mymenuapp.data.backup.PreferencesSnapshot
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.BackupDao
import com.example.mymenuapp.domain.TimeSource
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.OutputStream

/** A SAF document whose "w" overwrites in place and leaves the old tail; "wt" truncates (PR-15 F1). */
internal class FakeSafFile {
    var bytes: ByteArray = ByteArray(0)

    fun open(mode: String): OutputStream {
        val tail = if (mode.contains("t")) ByteArray(0) else bytes
        return object : ByteArrayOutputStream() {
            override fun close() {
                val written = toByteArray()
                this@FakeSafFile.bytes =
                    if (written.size >= tail.size) written
                    else written + tail.copyOfRange(written.size, tail.size)
            }
        }
    }

    fun text(): String = String(bytes, Charsets.UTF_8)
}

class BackupExportIntegrityTest {

    private val context = mockk<Context>(relaxed = true)
    private val db = mockk<AppDatabase>(relaxed = true)
    private val backupDao = mockk<BackupDao>(relaxed = true)
    private val userPrefs = mockk<UserPreferencesRepository>()
    private val file = FakeSafFile()
    private val uri = mockk<Uri>()
    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs(): Long = 0L
        override fun wallClockMs(): Long = 0L
    }
    private lateinit var repository: BackupRepository

    private val json = Json { prettyPrint = true; encodeDefaults = true; ignoreUnknownKeys = true }

    @Before
    fun setUp() {
        every { db.backupDao() } returns backupDao
        every { context.contentResolver.openOutputStream(any()) } answers { file.open("w") }
        every { context.contentResolver.openOutputStream(any(), any()) } answers { file.open(secondArg()) }
        every { context.contentResolver.openInputStream(any()) } answers { file.bytes.inputStream() }
        mockkStatic("androidx.room.RoomDatabaseKt")
        coEvery { db.withTransaction<Any?>(any()) } coAnswers {
            secondArg<suspend () -> Any?>().invoke()
        }
        repository = BackupRepository(context, db, userPrefs, timeSource, UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        unmockkStatic("androidx.room.RoomDatabaseKt")
    }

    /** AC1. The owner's 2026-08-13 file: a valid document followed by 11,161 bytes of an older one. */
    @Test
    fun `a short export written over a long one leaves a file that parses`() = runTest {
        coEvery { userPrefs.exportSnapshot() } returns
            PreferencesSnapshot(hiddenMuscleGroups = List(2_000) { "MUSCLE_GROUP_$it" })
        assertTrue(repository.exportBackup(uri).isSuccess)
        val longSize = file.bytes.size

        coEvery { userPrefs.exportSnapshot() } returns PreferencesSnapshot()
        val result = repository.exportBackup(uri)

        assertTrue("second export failed: ${result.exceptionOrNull()}", result.isSuccess)
        assertTrue(
            "file did not shrink — the old tail is still there: $longSize -> ${file.bytes.size}",
            file.bytes.size < longSize
        )
        val decoded = json.decodeFromString(BackupPayload.serializer(), file.text())
        assertEquals(emptyList<String>(), decoded.preferences.hiddenMuscleGroups)
    }

    /** AC1: a provider that accepts "wt" and writes in place anyway must not report success. */
    @Test
    fun `an export whose provider ignores the truncate mode is reported as unverified`() = runTest {
        every { context.contentResolver.openOutputStream(any(), any()) } answers { file.open("w") }
        coEvery { userPrefs.exportSnapshot() } returns
            PreferencesSnapshot(hiddenMuscleGroups = List(2_000) { "MUSCLE_GROUP_$it" })
        assertTrue(repository.exportBackup(uri).isSuccess)

        coEvery { userPrefs.exportSnapshot() } returns PreferencesSnapshot()
        val result = repository.exportBackup(uri)

        assertTrue(result.exceptionOrNull() is BackupVerificationException)
    }

    /** AC2/AC3 at the repository: a write that silently loses the bytes must not report success. */
    @Test
    fun `an export whose bytes never reach the file is reported as unverified`() = runTest {
        every { context.contentResolver.openOutputStream(any(), any()) } returns
            object : OutputStream() {
                override fun write(b: Int) = Unit
            }
        coEvery { userPrefs.exportSnapshot() } returns PreferencesSnapshot()

        val result = repository.exportBackup(uri)

        assertTrue(result.exceptionOrNull() is BackupVerificationException)
    }

    /** AC2: a file that is the right length and still not JSON fails on the decode. */
    @Test
    fun `an export that reads back as something other than the payload is reported as unverified`() = runTest {
        coEvery { userPrefs.exportSnapshot() } returns PreferencesSnapshot()
        every { context.contentResolver.openInputStream(any()) } answers {
            "x".repeat(file.bytes.size).byteInputStream()
        }

        val result = repository.exportBackup(uri)

        assertTrue(result.exceptionOrNull() is BackupVerificationException)
    }

    /** AC7: the ordinary export still succeeds, and what it wrote decodes. */
    @Test
    fun `an ordinary export succeeds and the file it wrote decodes`() = runTest {
        coEvery { userPrefs.exportSnapshot() } returns PreferencesSnapshot(nextWorkoutIndex = 3)

        assertTrue(repository.exportBackup(uri).isSuccess)

        val decoded = json.decodeFromString(BackupPayload.serializer(), file.text())
        assertEquals(3, decoded.preferences.nextWorkoutIndex)
    }

    /** AC5: the payload carries the version the open database actually reports. */
    @Test
    fun `a new backup carries the database version rather than a literal`() = runTest {
        every { db.openHelper.readableDatabase.version } returns 39
        coEvery { userPrefs.exportSnapshot() } returns PreferencesSnapshot()

        assertTrue(repository.exportBackup(uri).isSuccess)

        assertEquals(39, json.decodeFromString(BackupPayload.serializer(), file.text()).dbVersion)
    }

    /** AC6: an older file has no `dbVersion`, and 32 is the true answer for those files. */
    @Test
    fun `a payload written before the field existed still decodes as 32`() {
        val decoded = json.decodeFromString(BackupPayload.serializer(), """{"formatVersion":1}""")

        assertEquals(32, decoded.dbVersion)
    }
}
