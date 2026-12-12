package com.example.mymenuapp.data.repository

import android.content.Context
import android.database.Cursor
import android.net.Uri
import androidx.room.withTransaction
import com.example.mymenuapp.data.backup.BackupPayload
import com.example.mymenuapp.data.backup.PreferencesSnapshot
import com.example.mymenuapp.data.backup.SafAutoBackupHelper
import com.example.mymenuapp.data.backup.SafAutoBackupResult
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.BackupDao
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.MuscleGroupTarget
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.domain.TimerManager
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.w3c.dom.Element
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.time.LocalDate
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.coroutines.cancellation.CancellationException

class BackupRepositoryTest {

    private val context = mockk<Context>(relaxed = true)
    private val db = mockk<AppDatabase>(relaxed = true)
    private val backupDao = mockk<BackupDao>(relaxed = true)
    private val userPrefsRepository = mockk<UserPreferencesRepository>()
    private val timerManager = mockk<TimerManager>(relaxed = true)
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: BackupRepository

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private var now = 1_000L
    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs(): Long = now
        override fun wallClockMs(): Long = now
    }

    private val APP_DB_VERSION = 42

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
        repository = BackupRepository(context, db, userPrefsRepository, timeSource, testDispatcher, timerManager = timerManager)
    }

    @After
    fun tearDown() {
        unmockkStatic("androidx.room.RoomDatabaseKt")
    }

    private fun validPayload() = BackupPayload(
        dbVersion = APP_DB_VERSION,
        exercises = listOf(Exercise(id = 1L, name = "Squat")),
        programs = listOf(ProgramTemplate(id = 1L, name = "Base")),
        days = listOf(WorkoutDayTemplate(id = 1L, programId = 1L, name = "Day A", orderIndex = 0)),
        workouts = listOf(
            PlannedWorkout(id = 1L, scheduledDate = LocalDate.of(2026, 1, 1), programId = 1L, dayId = 1L, dayType = "A")
        ),
        plannedExercises = listOf(
            PlannedExercise(id = 1L, exerciseId = 1L, workoutId = 1L, order = 0, targetSets = 3, targetReps = 5)
        ),
        sets = listOf(
            SetInput(
                id = 1L, plannedExerciseId = 1L, setNumber = 1, reps = 5,
                weight = 100.0, volume = 500.0, estimated1RM = 116.7
            )
        )
    )

    private fun validPayloadJson() = Json.encodeToString(BackupPayload.serializer(), validPayload())

    private fun writePreRestoreFile(name: String, text: String): File {
        val dir = File(temporaryFolder.root, "pre-restore").apply { mkdirs() }
        return File(dir, name).apply { writeText(text, Charsets.UTF_8) }
    }

    private fun assertRejectedAsNoData(result: Result<Unit>) {
        assertTrue("expected failure, was success", result.isFailure)
        val e = result.exceptionOrNull()
        assertTrue("expected BackupVerificationException, was $e", e is BackupVerificationException)
        assertEquals(
            "This file holds no IronLog data — restoring it would erase everything on this phone. " +
                "Choose a file made in IronLog.",
            (e as BackupVerificationException).message
        )
    }

    /** Every table restore() would clear, plus the preferences half, must still hold its rows. */
    private suspend fun assertDatabaseUntouched() {
        coVerify(exactly = 0) { backupDao.clearSets() }
        coVerify(exactly = 0) { backupDao.clearPlannedExercises() }
        coVerify(exactly = 0) { backupDao.clearWorkouts() }
        coVerify(exactly = 0) { backupDao.clearSlots() }
        coVerify(exactly = 0) { backupDao.clearDays() }
        coVerify(exactly = 0) { backupDao.clearPrograms() }
        coVerify(exactly = 0) { backupDao.clearExercises() }
        coVerify(exactly = 0) { backupDao.clearMuscleTargets() }
        coVerify(exactly = 0) { backupDao.insertExercises(any()) }
        coVerify(exactly = 0) { userPrefsRepository.importSnapshot(any()) }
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
    fun `restore defers foreign keys and checks them before commit`() = runTest {
        val payloadJson = validPayloadJson()
        every { context.contentResolver.openInputStream(any()) } returns payloadJson.byteInputStream()
        coEvery { userPrefsRepository.importSnapshot(any()) } just Runs
        var inTransaction = false
        var checkRanInsideTransaction = false
        coEvery { db.withTransaction<Any?>(any()) } coAnswers {
            inTransaction = true
            try {
                secondArg<suspend () -> Any?>().invoke()
            } finally {
                inTransaction = false
            }
        }
        val noViolations = mockk<Cursor>(relaxed = true)
        every { db.openHelper.writableDatabase.query("PRAGMA foreign_key_check") } answers {
            checkRanInsideTransaction = inTransaction
            noViolations
        }

        assertTrue(repository.importBackup(mockk<Uri>()).isSuccess)
        assertTrue("foreign_key_check ran outside the restore transaction", checkRanInsideTransaction)

        coVerifyOrder {
            db.openHelper.writableDatabase.execSQL("PRAGMA defer_foreign_keys = ON")
            backupDao.clearSets()
            backupDao.insertSets(any())
            db.openHelper.writableDatabase.query("PRAGMA foreign_key_check")
        }
    }

    /** The database itself is the last line of defence when the payload validator missed a parent. */
    @Test
    fun `a foreign key violation found before commit aborts the restore`() = runTest {
        val payloadJson = validPayloadJson()
        every { context.contentResolver.openInputStream(any()) } returns payloadJson.byteInputStream()
        val violations = mockk<Cursor>(relaxed = true)
        every { violations.moveToFirst() } returns true
        every { db.openHelper.writableDatabase.query("PRAGMA foreign_key_check") } returns violations

        val result = repository.importBackup(mockk<Uri>())

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is BackupVerificationException)
        coVerify(exactly = 0) { userPrefsRepository.importSnapshot(any()) }
    }

    @Test
    fun `a successful restore clears every table before inserting`() = runTest {
        val payload = validPayload()
        val payloadJson = Json.encodeToString(BackupPayload.serializer(), payload)
        every { context.contentResolver.openInputStream(any()) } returns payloadJson.byteInputStream()
        coEvery { userPrefsRepository.importSnapshot(any()) } just Runs
        val statements = mutableListOf<String>()
        every { db.openHelper.writableDatabase.execSQL(capture(statements)) } just Runs

        val result = repository.importBackup(mockk<Uri>())

        assertTrue(result.isSuccess)
        coVerifyOrder {
            backupDao.clearExercises()
            backupDao.insertExercises(any())
        }
        coVerify { userPrefsRepository.importSnapshot(payload.preferences) }
        assertTrue(
            "foreign_keys must never be switched off; got $statements",
            statements.none { it.contains("foreign_keys = OFF", ignoreCase = true) }
        )
        assertTrue(
            "restore must defer foreign keys to the explicit check; got $statements",
            statements.contains("PRAGMA defer_foreign_keys = ON")
        )
    }

    @Test
    fun `an unreadable start date is rejected before the database or a safety copy is touched`() = runTest {
        val payload = validPayload().copy(preferences = PreferencesSnapshot(startDate = "not-a-date"))
        every { context.contentResolver.openInputStream(any()) } returns
            Json.encodeToString(BackupPayload.serializer(), payload).byteInputStream()

        val result = repository.importBackup(mockk<Uri>())

        assertTrue(result.isFailure)
        val message = result.exceptionOrNull()?.message.orEmpty()
        assertTrue("unexpected message: $message", message.contains("start date"))
        assertDatabaseUntouched()
        assertTrue(File(temporaryFolder.root, "pre-restore").listFiles().isNullOrEmpty())
    }

    /** The parent row is not in the file, so inserting the set would leave a silent half-restore. */
    @Test
    fun `a set pointing at a missing planned exercise is rejected before the database is touched`() = runTest {
        val payload = validPayload().copy(
            sets = validPayload().sets.map { it.copy(plannedExerciseId = 999L) }
        )
        every { context.contentResolver.openInputStream(any()) } returns
            Json.encodeToString(BackupPayload.serializer(), payload).byteInputStream()

        val result = repository.importBackup(mockk<Uri>())

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is BackupVerificationException)
        assertDatabaseUntouched()
    }

    /** Two rows with the same id would make REPLACE drop one of them without a word. */
    @Test
    fun `duplicate ids in the backup are rejected before the database is touched`() = runTest {
        val payload = validPayload().let { it.copy(sets = it.sets + it.sets) }
        every { context.contentResolver.openInputStream(any()) } returns
            Json.encodeToString(BackupPayload.serializer(), payload).byteInputStream()

        val result = repository.importBackup(mockk<Uri>())

        assertTrue(result.isFailure)
        val message = result.exceptionOrNull()?.message.orEmpty()
        assertTrue("unexpected message: $message", message.contains("twice"))
        assertDatabaseUntouched()
        assertTrue(
            "validation must run before the pre-restore copy",
            File(temporaryFolder.root, "pre-restore").listFiles().isNullOrEmpty()
        )
    }

    @Test
    fun `duplicate muscle targets are rejected before the database is touched`() = runTest {
        val target = MuscleGroupTarget(muscleGroup = "Chest", weeklyTarget = 10)
        val payload = validPayload().copy(muscleTargets = listOf(target, target))
        every { context.contentResolver.openInputStream(any()) } returns
            Json.encodeToString(BackupPayload.serializer(), payload).byteInputStream()

        val result = repository.importBackup(mockk<Uri>())

        assertTrue(result.isFailure)
        val message = result.exceptionOrNull()?.message.orEmpty()
        assertTrue("unexpected message: $message", message.contains("twice"))
        assertDatabaseUntouched()
    }

    /** A day whose program is gone would land as an orphan; the restore is refused before any write. */
    @Test
    fun `a day pointing at a missing program is rejected before the database is touched`() = runTest {
        val payload = validPayload().copy(days = validPayload().days.map { it.copy(programId = 999L) })
        every { context.contentResolver.openInputStream(any()) } returns
            Json.encodeToString(BackupPayload.serializer(), payload).byteInputStream()

        val result = repository.importBackup(mockk<Uri>())

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is BackupVerificationException)
        assertDatabaseUntouched()
    }

    /** An id 0 means "new row" in an older file; two of them must be renumbered, not read as duplicates. */
    @Test
    fun `two id-0 rows are renumbered instead of rejected as duplicates`() = runTest {
        val payload = validPayload().copy(
            exercises = listOf(Exercise(id = 0L, name = "Squat"), Exercise(id = 0L, name = "Bench"))
        )
        every { context.contentResolver.openInputStream(any()) } returns
            Json.encodeToString(BackupPayload.serializer(), payload).byteInputStream()
        coEvery { userPrefsRepository.importSnapshot(any()) } just Runs

        val result = repository.importBackup(mockk<Uri>())

        assertTrue("two id-0 rows must be renumbered: ${result.exceptionOrNull()}", result.isSuccess)
        coVerify(exactly = 1) { backupDao.insertExercises(any()) }
    }

    @Test
    fun `a negative row id is rejected before the database is touched`() = runTest {
        val payload = validPayload().copy(exercises = listOf(Exercise(id = -1L, name = "invalid")))
        every { context.contentResolver.openInputStream(any()) } returns
            Json.encodeToString(BackupPayload.serializer(), payload).byteInputStream()

        val result = repository.importBackup(mockk<Uri>())

        assertTrue(result.isFailure)
        val message = result.exceptionOrNull()?.message.orEmpty()
        assertTrue("unexpected message: $message", message.contains("negative"))
        assertDatabaseUntouched()
    }

    @Test
    fun `an import larger than 25 MB is refused`() = runTest {
        every { context.contentResolver.openInputStream(any()) } returns object : InputStream() {
            private var remaining = MAX_BACKUP_BYTES + 1L

            override fun read(): Int = if (remaining > 0L) {
                remaining--
                ' '.code
            } else -1

            override fun read(b: ByteArray, off: Int, len: Int): Int {
                if (remaining <= 0L) return -1
                val count = minOf(len.toLong(), remaining).toInt()
                b.fill(' '.code.toByte(), off, off + count)
                remaining -= count
                return count
            }
        }

        val result = repository.importBackup(mockk<Uri>())

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is BackupVerificationException)
        assertDatabaseUntouched()
    }

    /** The import runs in viewModelScope; cancelling must propagate, not become a "Restore failed". */
    @Test
    fun `a cancelled import is rethrown instead of reported as a failed restore`() = runTest {
        every { context.contentResolver.openInputStream(any()) } throws CancellationException("cancelled")

        val thrown = runCatching { repository.importBackup(mockk<Uri>()) }.exceptionOrNull()

        assertTrue("cancellation was swallowed: $thrown", thrown is CancellationException)
    }

    @Test
    fun `export reads every table inside one database transaction`() = runTest {
        val file = temporaryFolder.newFile("export.json")
        every { context.contentResolver.openOutputStream(any(), any()) } answers { FileOutputStream(file) }
        every { context.contentResolver.openInputStream(any()) } answers { FileInputStream(file) }
        var inTransaction = false
        coEvery { db.withTransaction<Any?>(any()) } coAnswers {
            inTransaction = true
            try {
                secondArg<suspend () -> Any?>().invoke()
            } finally {
                inTransaction = false
            }
        }
        coEvery { backupDao.getAllExercises() } coAnswers {
            assertTrue("table read outside the snapshot transaction", inTransaction)
            emptyList()
        }
        coEvery { userPrefsRepository.exportSnapshot() } coAnswers {
            assertTrue("preferences read outside the snapshot transaction", inTransaction)
            PreferencesSnapshot()
        }

        val result = repository.exportBackup(mockk<Uri>())

        assertTrue(result.isSuccess)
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
        val older = Json.encodeToString(BackupPayload.serializer(), validPayload().copy(dbVersion = 32))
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
        val same = Json.encodeToString(BackupPayload.serializer(), validPayload())
        every { context.contentResolver.openInputStream(any()) } returns same.byteInputStream()
        coEvery { userPrefsRepository.importSnapshot(any()) } just Runs

        val result = repository.importBackup(mockk<Uri>())

        assertTrue("current-schema file was rejected: ${result.exceptionOrNull()}", result.isSuccess)
        coVerify { backupDao.insertExercises(any()) }
    }

    @Test
    fun `import writes the current state to a pre-restore copy before restoring`() = runTest {
        val payloadJson = validPayloadJson()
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
        val payloadJson = validPayloadJson()
        every { context.contentResolver.openInputStream(any()) } answers { payloadJson.byteInputStream() }

        val result = repository.importBackup(mockk<Uri>())

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { backupDao.clearSets() }
        coVerify(exactly = 0) { backupDao.clearExercises() }
        coVerify(exactly = 0) { backupDao.clearMuscleTargets() }
        coVerify(exactly = 0) { userPrefsRepository.importSnapshot(any()) }
    }

    // K3:DATA-17
    @Test
    fun `a half-written pre-restore copy never replaces the existing copy`() = runTest {
        val dir = File(temporaryFolder.root, "pre-restore").apply { mkdirs() }
        val existing = File(dir, "pre-restore-4242.json").apply { writeText("old copy") }
        // The temp path cannot be written, so the new copy must fail before it touches the old one.
        File(dir, "pre-restore-4242.json.tmp").mkdirs()
        val payloadJson = validPayloadJson()
        every { context.contentResolver.openInputStream(any()) } answers { payloadJson.byteInputStream() }
        now = 4_242L

        val result = repository.importBackup(mockk<Uri>())

        assertTrue("a failed safety copy must abort the restore", result.isFailure)
        assertEquals("old copy", existing.readText())
        assertFalse(File(dir, "pre-restore-4242.json.tmp").isDirectory)
        coVerify(exactly = 0) { backupDao.clearSets() }
        coVerify(exactly = 0) { userPrefsRepository.importSnapshot(any()) }
    }

    @Test
    fun `the fourth pre-restore copy deletes the oldest`() = runTest {
        val payloadJson = validPayloadJson()
        every { context.contentResolver.openInputStream(any()) } answers { payloadJson.byteInputStream() }
        coEvery { userPrefsRepository.importSnapshot(any()) } just Runs

        (1L..4L).forEach { tick ->
            now = tick
            assertTrue(repository.importBackup(mockk<Uri>()).isSuccess)
        }

        val names = File(temporaryFolder.root, "pre-restore").listFiles()!!.map { it.name }.sorted()
        assertEquals(listOf("pre-restore-2.json", "pre-restore-3.json", "pre-restore-4.json"), names)
    }

    /** Risk in 1c: the copy being restored is the one the prune deletes, so it must be read first. */
    @Test
    fun `restoring the oldest copy succeeds before the prune deletes it`() = runTest {
        (1L..3L).forEach { writePreRestoreFile("pre-restore-$it.json", validPayloadJson()) }
        coEvery { userPrefsRepository.importSnapshot(any()) } just Runs
        now = 4L

        val result = repository.importPreRestoreCopy("pre-restore-1.json")

        assertTrue("oldest copy was rejected: ${result.exceptionOrNull()}", result.isSuccess)
        coVerify { backupDao.insertExercises(validPayload().exercises) }
        // Windows kan ikke slette den kopi, restore stadig læser; Android sletter den.
        val pruned = listOf("pre-restore-2.json", "pre-restore-3.json", "pre-restore-4.json")
        val kept = if (System.getProperty("os.name").orEmpty().startsWith("Windows")) {
            listOf("pre-restore-1.json") + pruned
        } else pruned
        val names = File(temporaryFolder.root, "pre-restore").listFiles()!!.map { it.name }.sorted()
        assertEquals(kept, names)
    }

    /** `{}` decodes to an all-default payload, so without this guard it would clear every table. */
    @Test
    fun `an empty object is rejected as containing no IronLog data`() = runTest {
        every { context.contentResolver.openInputStream(any()) } returns "{}".byteInputStream()

        val result = repository.importBackup(mockk<Uri>())

        assertRejectedAsNoData(result)
        assertDatabaseUntouched()
        assertTrue(
            "validation must run before the pre-restore copy",
            File(temporaryFolder.root, "pre-restore").listFiles().isNullOrEmpty()
        )
    }

    @Test
    fun `foreign json is rejected as containing no IronLog data`() = runTest {
        every { context.contentResolver.openInputStream(any()) } returns
            """{"app":"another-app","items":[{"id":1}]}""".byteInputStream()

        val result = repository.importBackup(mockk<Uri>())

        assertRejectedAsNoData(result)
        assertDatabaseUntouched()
    }

    @Test
    fun `an all-default payload with every list present is rejected`() = runTest {
        val empty = Json { encodeDefaults = true }.encodeToString(BackupPayload.serializer(), BackupPayload())
        every { context.contentResolver.openInputStream(any()) } returns empty.byteInputStream()

        val result = repository.importBackup(mockk<Uri>())

        assertRejectedAsNoData(result)
        assertDatabaseUntouched()
    }

    @Test
    fun `a pre-restore copy can be listed and restored`() = runTest {
        writePreRestoreFile("pre-restore-1000.json", validPayloadJson())
        writePreRestoreFile("notes.txt", "not a copy")
        coEvery { userPrefsRepository.importSnapshot(any()) } just Runs
        now = 2_000L

        val copies = repository.listPreRestoreCopies()
        assertEquals(listOf(PreRestoreCopy("pre-restore-1000.json", 1_000L)), copies)

        val result = repository.importPreRestoreCopy("pre-restore-1000.json")

        assertTrue("pre-restore copy was rejected: ${result.exceptionOrNull()}", result.isSuccess)
        coVerify { backupDao.clearExercises() }
        coVerify { backupDao.insertExercises(validPayload().exercises) }
        coVerify { userPrefsRepository.importSnapshot(validPayload().preferences) }
        assertTrue(
            "restoring a copy must itself keep a safety copy",
            File(temporaryFolder.root, "pre-restore/pre-restore-2000.json").isFile
        )
    }

    @Test
    fun `a pre-restore copy name outside the folder pattern is refused`() = runTest {
        File(temporaryFolder.root, "pre-restore-1000.json").writeText(validPayloadJson(), Charsets.UTF_8)

        listOf(
            "../pre-restore-1000.json",
            "..\\pre-restore-1000.json",
            "pre-restore-1000.txt",
            "backup.json",
            ""
        ).forEach { name ->
            val result = repository.importPreRestoreCopy(name)
            assertTrue("$name was accepted", result.isFailure)
        }

        assertDatabaseUntouched()
    }

    @Test
    fun `a pre-restore copy without content is refused by the same validation`() = runTest {
        writePreRestoreFile("pre-restore-1000.json", "{}")

        val result = repository.importPreRestoreCopy("pre-restore-1000.json")

        assertRejectedAsNoData(result)
        assertDatabaseUntouched()
    }

    @Test
    fun `restoring a backup stops active timer`() = runTest {
        writePreRestoreFile("pre-restore-1000.json", validPayloadJson())
        coEvery { userPrefsRepository.importSnapshot(any()) } just Runs
        now = 2_000L

        repository.importPreRestoreCopy("pre-restore-1000.json")

        coVerify { timerManager.stopTimer() }
    }

    @Test
    fun `previewRestoreCounts reads backup and phone workout, program and date counts`() = runTest {
        val uri = mockk<Uri>()
        val payloadJson = Json.encodeToString(
            BackupPayload.serializer(),
            validPayload().copy(exportedAtMillis = 9_999L)
        )
        every { context.contentResolver.openInputStream(uri) } returns payloadJson.byteInputStream()
        coEvery { backupDao.getAllWorkouts() } returns listOf(
            PlannedWorkout(id = 1L, scheduledDate = LocalDate.of(2026, 1, 1), programId = 1L, dayId = 1L, dayType = "A"),
            PlannedWorkout(id = 2L, scheduledDate = LocalDate.of(2026, 1, 2), programId = 1L, dayId = 1L, dayType = "A")
        )
        coEvery { backupDao.getAllPrograms() } returns listOf(ProgramTemplate(id = 1L, name = "Base"))

        val counts = repository.previewRestoreCounts(uri)

        assertEquals(
            RestorePreviewCounts(
                backup = BackupCounts(1, 1, latestWorkoutDate = LocalDate.of(2026, 1, 1)),
                onPhone = BackupCounts(2, 1, latestWorkoutDate = LocalDate.of(2026, 1, 2)),
                backupExportedAtMillis = 9_999L
            ),
            counts
        )
    }

    @Test
    fun `previewRestoreCounts returns null for empty or foreign json`() = runTest {
        val uri = mockk<Uri>()
        every { context.contentResolver.openInputStream(uri) } returns "{}".byteInputStream()

        val counts = repository.previewRestoreCounts(uri)

        assertEquals(null, counts)
    }

    @Test
    fun `exportBackupToFolder delegates to SafAutoBackupHelper and writes verified backup`() = runTest {
        val folderUri = mockk<Uri>()
        val docUri = mockk<Uri>()
        val safHelper = mockk<SafAutoBackupHelper>()
        val outFile = temporaryFolder.newFile("ironlog-auto-backup.json")
        every { context.contentResolver.openOutputStream(docUri, "wt") } answers { FileOutputStream(outFile) }
        every { context.contentResolver.openInputStream(docUri) } answers { FileInputStream(outFile) }
        coEvery {
            safHelper.writeBackupToFolder(
                folderUri,
                any<String>(),
                any<suspend (Uri) -> Result<Unit>>()
            )
        } coAnswers {
            val writer = thirdArg<suspend (Uri) -> Result<Unit>>()
            writer(docUri).map {
                SafAutoBackupResult(docUri, SafAutoBackupHelper.AUTO_BACKUP_FILE_NAME, outFile.length())
            }
        }

        val result = repository.exportBackupToFolder(folderUri, safHelper)

        assertTrue("expected success, got ${result.exceptionOrNull()}", result.isSuccess)
        assertEquals(SafAutoBackupHelper.AUTO_BACKUP_FILE_NAME, result.getOrThrow().fileName)
        val decoded = Json.decodeFromString(BackupPayload.serializer(), outFile.readText(Charsets.UTF_8))
        assertEquals(APP_DB_VERSION, decoded.dbVersion)
    }

    @Test
    fun `restore completes database and preferences atomically even if caller scope is cancelled mid-restore`() = runTest {
        val sharedDispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = BackupRepository(context, db, userPrefsRepository, timeSource, sharedDispatcher, timerManager = timerManager)
        val payloadJson = validPayloadJson()
        every { context.contentResolver.openInputStream(any()) } returns payloadJson.byteInputStream()
        var prefsCompleted = false
        var importResult: Result<Unit>? = null
        lateinit var importJob: Job
        coEvery { backupDao.insertSets(any()) } coAnswers {
            importJob.cancel()
        }
        coEvery { userPrefsRepository.importSnapshot(any()) } coAnswers {
            yield()
            prefsCompleted = true
        }
        val emissions = mutableListOf<Unit>()
        val collectJob = launch(sharedDispatcher) {
            repo.onDatabaseRestored.collect { emissions.add(it) }
        }

        importJob = launch {
            importResult = repo.importBackup(mockk<Uri>())
        }
        importJob.join()
        testScheduler.advanceUntilIdle()
        collectJob.cancel()

        assertTrue(
            "preferences import was aborted by caller cancellation (result=$importResult, ex=${importResult?.exceptionOrNull()})",
            prefsCompleted
        )
        coVerify(exactly = 1) { userPrefsRepository.importSnapshot(any()) }
        assertEquals(1, emissions.size)
    }

    @Test
    fun `onDatabaseRestored emits on successful restore and stays quiet on failure`() = runTest {
        val emissions = mutableListOf<Unit>()
        val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
            repository.onDatabaseRestored.collect { emissions.add(it) }
        }

        val violations = mockk<Cursor>(relaxed = true)
        every { violations.moveToFirst() } returns true
        every { db.openHelper.writableDatabase.query("PRAGMA foreign_key_check") } returns violations
        every { context.contentResolver.openInputStream(any()) } returns validPayloadJson().byteInputStream()
        assertTrue(repository.importBackup(mockk<Uri>()).isFailure)
        assertEquals(0, emissions.size)

        every { violations.moveToFirst() } returns false
        coEvery { userPrefsRepository.importSnapshot(any()) } just Runs
        every { context.contentResolver.openInputStream(any()) } returns validPayloadJson().byteInputStream()
        assertTrue(repository.importBackup(mockk<Uri>()).isSuccess)
        assertEquals(1, emissions.size)

        collectJob.cancel()
    }

    @Test
    fun `checkpointWal runs passive WAL checkpoint and ignores non-cancellation failures`() = runTest {
        val cursor = mockk<Cursor>(relaxed = true)
        every { db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(PASSIVE)") } returns cursor

        repository.checkpointWal()

        coVerify(exactly = 1) { db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(PASSIVE)") }

        every { db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(PASSIVE)") } throws IllegalStateException("busy")
        repository.checkpointWal()
    }

    private fun repoFile(relativePath: String): File {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (dir != null) {
            val candidate = File(dir, relativePath)
            if (candidate.isFile) return candidate
            dir = dir.parentFile
        }
        error("Could not locate $relativePath from ${System.getProperty("user.dir")}")
    }

    private fun parseXml(relativePath: String) = DocumentBuilderFactory.newInstance()
        .newDocumentBuilder()
        .parse(repoFile(relativePath))
        .documentElement

    private fun Element.childRules(tagName: String): List<Pair<String, String>> {
        val list = getElementsByTagName(tagName)
        return (0 until list.length).map { idx ->
            val el = list.item(idx) as Element
            el.getAttribute("domain") to el.getAttribute("path")
        }
    }

    @Test
    fun `data_extraction_rules excludes all 5 domains from cloud backup and excludes db-shm from device transfer`() {
        val root = parseXml("app/src/main/res/xml/data_extraction_rules.xml")
        val cloudBackup = root.getElementsByTagName("cloud-backup").item(0) as Element
        val deviceTransfer = root.getElementsByTagName("device-transfer").item(0) as Element

        val expectedFiveDomains = setOf("root", "file", "database", "sharedpref", "external")
        val cloudExcludes = cloudBackup.childRules("exclude")
        assertEquals(0, cloudBackup.childRules("include").size)
        assertEquals(expectedFiveDomains, cloudExcludes.filter { it.second == "." }.map { it.first }.toSet())

        val d2dIncludes = deviceTransfer.childRules("include").map { it.first }.toSet()
        val d2dExcludes = deviceTransfer.childRules("exclude")
        assertTrue(d2dIncludes.containsAll(setOf("root", "file", "database", "sharedpref")))
        assertTrue(d2dExcludes.contains("database" to "ironlog_database.db-shm"))
    }

    @Test
    fun `backup_rules excludes all 5 domains and v31 bools enables allow_backup`() {
        val backupRules = parseXml("app/src/main/res/xml/backup_rules.xml")
        val expectedFiveDomains = setOf("root", "file", "database", "sharedpref", "external")
        val excluded = backupRules.childRules("exclude")
        assertEquals(expectedFiveDomains, excluded.filter { it.second == "." }.map { it.first }.toSet())

        val bools = parseXml("app/src/main/res/values-v31/bools.xml")
        val boolNodes = bools.getElementsByTagName("bool")
        val allowBackup = (0 until boolNodes.length)
            .map { boolNodes.item(it) as Element }
            .firstOrNull { it.getAttribute("name") == "allow_backup" }
        assertEquals("true", allowBackup?.textContent?.trim())
    }
}
