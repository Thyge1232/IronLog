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
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.MuscleGroupTarget
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.domain.TimeSource
import io.mockk.Runs
import io.mockk.coEvery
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
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.time.LocalDate

/** #90: eksport og import måles som én vej på en database, der som telefonens har forældreløse sæt. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class BackupRoundTripTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val context = mockk<Context>(relaxed = true)
    private val userPrefsRepository = mockk<UserPreferencesRepository>()
    private val uri = mockk<Uri>()
    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs(): Long = 1_000L
        override fun wallClockMs(): Long = 1_000L
    }

    private lateinit var source: AppDatabase
    private lateinit var target: AppDatabase
    private lateinit var sourceRepository: BackupRepository
    private lateinit var targetRepository: BackupRepository
    private val backupFile: File by lazy { temporaryFolder.newFile("round-trip.json") }

    @Before
    fun setUp() {
        val appContext = ApplicationProvider.getApplicationContext<Context>()
        source = inMemory(appContext)
        target = inMemory(appContext)
        every { context.filesDir } returns temporaryFolder.root
        every { context.contentResolver.openOutputStream(any(), any()) } answers { FileOutputStream(backupFile) }
        every { context.contentResolver.openInputStream(any()) } answers { FileInputStream(backupFile) }
        coEvery { userPrefsRepository.exportSnapshot() } returns PreferencesSnapshot()
        coEvery { userPrefsRepository.importSnapshot(any()) } just Runs
        sourceRepository = BackupRepository(context, source, userPrefsRepository, timeSource, UnconfinedTestDispatcher())
        targetRepository = BackupRepository(context, target, userPrefsRepository, timeSource, UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        source.close()
        target.close()
    }

    private fun inMemory(context: Context) = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
        .allowMainThreadQueries()
        .build()

    private fun rawSetCount(db: AppDatabase): Int = db.openHelper.readableDatabase
        .query("SELECT COUNT(*) FROM set_inputs")
        .use { cursor -> cursor.moveToFirst(); cursor.getInt(0) }

    private suspend fun seedSourceWithOrphans() {
        // Telefonens database har allerede forældreløse sæt; FK er kun slået fra for denne fixture (#88).
        source.openHelper.writableDatabase.execSQL("PRAGMA foreign_keys = OFF")
        val dao = source.backupDao()
        dao.insertExercises(listOf(Exercise(id = 1L, name = "Squat"), Exercise(id = 2L, name = "Bench")))
        dao.insertPrograms(listOf(ProgramTemplate(id = 1L, name = "Base")))
        dao.insertDays(listOf(WorkoutDayTemplate(id = 1L, programId = 1L, name = "Day A", orderIndex = 0)))
        dao.insertSlots(listOf(ExerciseSlot(id = 1L, workoutDayId = 1L, exerciseId = 1L, orderIndex = 0)))
        dao.insertWorkouts(
            listOf(
                PlannedWorkout(
                    id = 1L,
                    scheduledDate = LocalDate.of(2026, 1, 1),
                    programId = 1L,
                    dayId = 1L,
                    dayType = "A"
                )
            )
        )
        dao.insertPlannedExercises(
            listOf(
                PlannedExercise(
                    id = 1L,
                    exerciseId = 1L,
                    workoutId = 1L,
                    order = 0,
                    targetSets = 3,
                    targetReps = 5
                )
            )
        )
        dao.insertSets(
            listOf(
                setRow(id = 1L, plannedExerciseId = 1L),
                setRow(id = 2L, plannedExerciseId = 1L),
                setRow(id = 900001L, plannedExerciseId = 900000L),
                setRow(id = 900002L, plannedExerciseId = 900000L),
                setRow(id = 900003L, plannedExerciseId = 900000L)
            )
        )
        dao.insertMuscleTargets(listOf(MuscleGroupTarget(muscleGroup = "Chest", weeklyTarget = 10)))
    }

    private fun setRow(id: Long, plannedExerciseId: Long) = SetInput(
        id = id,
        plannedExerciseId = plannedExerciseId,
        setNumber = 1,
        reps = 5,
        weight = 100.0,
        volume = 500.0,
        estimated1RM = 116.7
    )

    @Test
    fun `a backup with three orphan sets exports and imports into a fresh database`() = runTest {
        seedSourceWithOrphans()
        assertEquals("fixturen skal have tre forældreløse sæt i kilden", 5, rawSetCount(source))

        val export = sourceRepository.exportBackup(uri)
        assertTrue("eksporten fejlede: ${export.exceptionOrNull()}", export.isSuccess)
        val exported = Json.decodeFromString(BackupPayload.serializer(), backupFile.readText())
        assertEquals(listOf(1L, 2L), exported.sets.map { it.id }.sorted())

        // Frisk database: intet at rydde, så kun de eksporterede rækker kan komme ind.
        val import = targetRepository.importBackup(uri)
        assertTrue("importen fejlede: ${import.exceptionOrNull()}", import.isSuccess)

        assertEquals(2, rawSetCount(target))
        val dao = target.backupDao()
        assertEquals(listOf(1L, 2L), dao.getAllSets().map { it.id }.sorted())
        assertTrue(
            "round-trip tabte sættenes værdier: ${dao.getAllSets().map { it.weight to it.reps }}",
            dao.getAllSets().all { it.weight == 100.0 && it.reps == 5 }
        )
        assertEquals(listOf("Bench", "Squat"), dao.getAllExercises().map { it.name }.sorted())
        assertEquals(1, dao.getAllPrograms().size)
        assertEquals(1, dao.getAllDays().size)
        assertEquals(1, dao.getAllSlots().size)
        assertEquals(1, dao.getAllWorkouts().size)
        assertEquals(1, dao.getAllPlannedExercises().size)
        assertEquals(1, dao.getAllMuscleTargets().size)
    }

    private suspend fun seedSlotWithMarker() {
        seedSourceWithOrphans()
        source.backupDao().insertSlots(
            listOf(
                ExerciseSlot(
                    id = 2L, workoutDayId = 1L, exerciseId = 2L, orderIndex = 1,
                    targetWeight = 82.5, previousTargetWeight = 80.0
                )
            )
        )
    }

    @Test
    fun `the previous-weight marker survives export and import`() = runTest {
        seedSlotWithMarker()

        assertTrue(sourceRepository.exportBackup(uri).isSuccess)
        assertTrue(targetRepository.importBackup(uri).isSuccess)

        val slots = target.backupDao().getAllSlots().associateBy { it.id }
        assertEquals(80.0, slots.getValue(2L).previousTargetWeight!!, 0.0)
        assertEquals(null, slots.getValue(1L).previousTargetWeight)
    }

    @Test
    fun `an older backup without the previous-weight field imports it as null`() = runTest {
        seedSlotWithMarker()
        assertTrue(sourceRepository.exportBackup(uri).isSuccess)
        val withField = backupFile.readText()
        val oldFormat = withField.replace(Regex(",\\s*\"previousTargetWeight\":\\s*[^,\\n}]+"), "")
        assertTrue("fixturen skal have fjernet feltet", oldFormat != withField && "previousTargetWeight" !in oldFormat)
        backupFile.writeText(oldFormat)

        val import = targetRepository.importBackup(uri)

        assertTrue("importen fejlede: ${import.exceptionOrNull()}", import.isSuccess)
        val slots = target.backupDao().getAllSlots()
        assertEquals(2, slots.size)
        assertTrue(slots.all { it.previousTargetWeight == null })
        assertEquals(82.5, slots.first { it.id == 2L }.targetWeight!!, 0.0)
    }

    @Test
    fun `orphan days, slots and planned exercises are left out of the round trip`() = runTest {
        seedSourceWithOrphans()
        val dao = source.backupDao()
        // IL-143: de tre øvrige FK-filtre. Forældreløse rækker peger på et program/dag/pas der ikke findes.
        dao.insertDays(listOf(WorkoutDayTemplate(id = 900000L, programId = 900000L, name = "Orphan", orderIndex = 1)))
        dao.insertSlots(listOf(ExerciseSlot(id = 900000L, workoutDayId = 900000L, exerciseId = 1L, orderIndex = 0)))
        dao.insertPlannedExercises(
            listOf(
                PlannedExercise(
                    id = 900000L, exerciseId = 1L, workoutId = 900000L,
                    order = 1, targetSets = 3, targetReps = 5
                )
            )
        )

        val export = sourceRepository.exportBackup(uri)
        assertTrue("eksporten fejlede: ${export.exceptionOrNull()}", export.isSuccess)
        val exported = Json.decodeFromString(BackupPayload.serializer(), backupFile.readText())
        assertEquals(listOf(1L), exported.days.map { it.id })
        assertEquals(listOf(1L), exported.slots.map { it.id })
        assertEquals(listOf(1L), exported.plannedExercises.map { it.id })

        val import = targetRepository.importBackup(uri)
        assertTrue("importen fejlede: ${import.exceptionOrNull()}", import.isSuccess)
        val targetDao = target.backupDao()
        assertEquals(listOf(1L), targetDao.getAllDays().map { it.id })
        assertEquals(listOf(1L), targetDao.getAllSlots().map { it.id })
        assertEquals(listOf(1L), targetDao.getAllPlannedExercises().map { it.id })
    }
}
