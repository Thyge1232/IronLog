package com.example.mymenuapp.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.backup.BackupPayload
import com.example.mymenuapp.data.backup.PreferencesSnapshot
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.domain.TimeSource
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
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
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.IOException
import java.time.LocalDate

/** Real SQLite rollback: a failed restore must leave the old tables in place. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class BackupRepositoryRestoreRollbackTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val context = mockk<Context>(relaxed = true)
    private val userPrefsRepository = mockk<UserPreferencesRepository>()
    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs(): Long = 1_000L
        override fun wallClockMs(): Long = 1_000L
    }

    private lateinit var db: AppDatabase
    private lateinit var repository: BackupRepository

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        every { context.filesDir } returns temporaryFolder.root
        coEvery { userPrefsRepository.exportSnapshot() } returns PreferencesSnapshot()
        repository = BackupRepository(
            context = context,
            db = db,
            userPrefsRepository = userPrefsRepository,
            timeSource = timeSource,
            ioDispatcher = UnconfinedTestDispatcher()
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun payload() = BackupPayload(
        dbVersion = db.openHelper.readableDatabase.version,
        exercises = listOf(Exercise(id = 1L, name = "Squat")),
        programs = listOf(ProgramTemplate(id = 1L, name = "Base")),
        days = listOf(WorkoutDayTemplate(id = 1L, programId = 1L, name = "Day A", orderIndex = 0)),
        workouts = listOf(
            PlannedWorkout(
                id = 1L, scheduledDate = LocalDate.of(2026, 1, 1),
                programId = 1L, dayId = 1L, dayType = "A"
            )
        ),
        plannedExercises = listOf(
            PlannedExercise(
                id = 1L, exerciseId = 1L, workoutId = 1L, order = 0,
                targetSets = 3, targetReps = 5
            )
        ),
        sets = listOf(
            SetInput(
                id = 1L, plannedExerciseId = 1L, setNumber = 1, reps = 5,
                weight = 100.0, volume = 500.0, estimated1RM = 116.7
            )
        )
    )

    private suspend fun seedOldData() {
        db.backupDao().insertExercises(listOf(Exercise(id = 7L, name = "Old squat")))
        db.backupDao().insertPrograms(listOf(ProgramTemplate(id = 7L, name = "Old base")))
    }

    private suspend fun assertOldTablesSurvived() {
        assertEquals(listOf("Old squat"), db.backupDao().getAllExercises().map { it.name })
        assertEquals(listOf("Old base"), db.backupDao().getAllPrograms().map { it.name })
    }

    private suspend fun importPayload(payload: BackupPayload): Result<Unit> {
        val text = Json.encodeToString(BackupPayload.serializer(), payload)
        every { context.contentResolver.openInputStream(any()) } returns text.byteInputStream()
        return repository.importBackup(mockk<Uri>())
    }

    @Test
    fun `a failure while inserting rolls every table back`() = runTest {
        seedOldData()
        coEvery { userPrefsRepository.importSnapshot(any()) } just Runs
        db.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER fail_set_insert BEFORE INSERT ON set_inputs " +
                "BEGIN SELECT RAISE(ABORT, 'injected failure'); END"
        )

        val result = importPayload(payload())

        assertTrue("restore should have failed: ${result.exceptionOrNull()}", result.isFailure)
        assertOldTablesSurvived()
        coVerify(exactly = 0) { userPrefsRepository.importSnapshot(any()) }
    }

    /** The settings write is the last step inside the transaction, so its failure rolls the tables back. */
    @Test
    fun `a failed preferences write leaves the database untouched`() = runTest {
        seedOldData()
        coEvery { userPrefsRepository.importSnapshot(any()) } throws IOException("store is full")

        val result = importPayload(payload())

        assertTrue("restore should have failed: ${result.exceptionOrNull()}", result.isFailure)
        assertOldTablesSurvived()
    }

    @Test
    fun `a valid restore replaces the tables and imports its preferences`() = runTest {
        seedOldData()
        coEvery { userPrefsRepository.importSnapshot(any()) } just Runs

        val result = importPayload(payload())

        assertTrue("restore failed: ${result.exceptionOrNull()}", result.isSuccess)
        assertEquals(listOf("Squat"), db.backupDao().getAllExercises().map { it.name })
        assertEquals(1, db.backupDao().getAllSets().size)
        coVerify(exactly = 1) { userPrefsRepository.importSnapshot(payload().preferences) }
    }
}
