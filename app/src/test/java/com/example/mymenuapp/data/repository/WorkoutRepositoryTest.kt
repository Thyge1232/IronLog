package com.example.mymenuapp.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.SetInput
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

// R1-TEST-05: the SQL filters on isCompleted and durationMinutes need a real DAO; the strict
// mock only pins the repository's day-id guard and ISO date contract.
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class WorkoutRepositoryTest {

    private val ioDispatcher = UnconfinedTestDispatcher()
    private val dayId = 7L
    private val before = LocalDate.of(2026, 10, 10)

    private lateinit var db: AppDatabase
    private lateinit var dao: WorkoutDao
    private lateinit var repository: WorkoutRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.workoutDao()
        repository = WorkoutRepository(dao, ioDispatcher)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `volume sums only completed sets from the newest completed session before the date`() = runTest {
        val olderWorkout = workout(LocalDate.of(2026, 10, 1), completed = true)
        addSets(olderWorkout, listOf(100.0, 50.0))

        val newestWorkout = workout(LocalDate.of(2026, 10, 5), completed = true)
        addSets(newestWorkout, listOf(200.0, 25.0))
        addSet(newestWorkout, volume = 500.0, completed = false)
        addSet(newestWorkout, volume = 700.0, deleted = true)

        val openSameDay = workout(LocalDate.of(2026, 10, 5), completed = false)
        addSets(openSameDay, listOf(4000.0))

        val openLater = workout(LocalDate.of(2026, 10, 8), completed = false)
        addSets(openLater, listOf(8000.0))

        val onTheDate = workout(before, completed = true)
        addSets(onTheDate, listOf(500.0))

        assertEquals(225.0, repository.getPreviousSessionVolume(dayId, before)!!, 1e-9)
    }

    @Test
    fun `volume is null when no completed session precedes the date`() = runTest {
        val futureWorkout = workout(LocalDate.of(2026, 10, 12), completed = true)
        addSets(futureWorkout, listOf(500.0))

        assertNull(repository.getPreviousSessionVolume(dayId, before))
    }

    @Test
    fun `volume is null for a non-positive day id without querying the dao`() = runTest {
        val strictDao = mockk<WorkoutDao>()
        val guardedRepository = WorkoutRepository(strictDao, ioDispatcher)

        assertNull(guardedRepository.getPreviousSessionVolume(0L, before))
        assertNull(guardedRepository.getPreviousSessionVolume(-3L, before))

        coVerify(exactly = 0) { strictDao.getPreviousCompletedVolumeForDay(any(), any()) }
    }

    @Test
    fun `volume sends the date to the dao in ISO form`() = runTest {
        val dates = mutableListOf<String>()
        val strictDao = mockk<WorkoutDao>()
        coEvery { strictDao.getPreviousCompletedVolumeForDay(dayId, capture(dates)) } returns 42.5
        val mockedRepository = WorkoutRepository(strictDao, ioDispatcher)

        assertEquals(42.5, mockedRepository.getPreviousSessionVolume(dayId, before)!!, 1e-9)
        assertEquals(listOf("2026-10-10"), dates)
    }

    @Test
    fun `duration skips sessions that never recorded a duration`() = runTest {
        workout(LocalDate.of(2026, 10, 1), completed = true, durationMinutes = 3600L)
        workout(LocalDate.of(2026, 10, 6), completed = true, durationMinutes = 4200L)
        workout(LocalDate.of(2026, 10, 8), completed = true, durationMinutes = null)
        workout(LocalDate.of(2026, 10, 9), completed = false, durationMinutes = 9999L)
        workout(before, completed = true, durationMinutes = 1111L)

        assertEquals(4200L, repository.getPreviousSessionDuration(dayId, before))
    }

    @Test
    fun `duration is null when the earlier sessions have no duration`() = runTest {
        workout(LocalDate.of(2026, 10, 1), completed = true, durationMinutes = null)
        workout(LocalDate.of(2026, 10, 6), completed = true, durationMinutes = null)

        assertNull(repository.getPreviousSessionDuration(dayId, before))
    }

    @Test
    fun `duration is null for a non-positive day id without querying the dao`() = runTest {
        val strictDao = mockk<WorkoutDao>()
        val guardedRepository = WorkoutRepository(strictDao, ioDispatcher)

        assertNull(guardedRepository.getPreviousSessionDuration(0L, before))
        assertNull(guardedRepository.getPreviousSessionDuration(-3L, before))

        coVerify(exactly = 0) { strictDao.getPreviousCompletedDurationForDay(any(), any()) }
    }

    @Test
    fun `duration sends the date to the dao in ISO form`() = runTest {
        val dates = mutableListOf<String>()
        val strictDao = mockk<WorkoutDao>()
        coEvery { strictDao.getPreviousCompletedDurationForDay(dayId, capture(dates)) } returns 4200L
        val mockedRepository = WorkoutRepository(strictDao, ioDispatcher)

        assertEquals(4200L, mockedRepository.getPreviousSessionDuration(dayId, before))
        assertEquals(listOf("2026-10-10"), dates)
    }

    @Test
    fun `volume and duration ignore a newer completed session on another day`() = runTest {
        val ownDay = workout(LocalDate.of(2026, 10, 1), completed = true, durationMinutes = 3600L)
        addSets(ownDay, listOf(100.0))

        // FR-115: newer and completed, but on day 8; the day filter alone keeps it out.
        val otherDay = workout(
            LocalDate.of(2026, 10, 6), completed = true, durationMinutes = 9000L, forDayId = dayId + 1
        )
        addSets(otherDay, listOf(900.0))

        assertEquals(100.0, repository.getPreviousSessionVolume(dayId, before)!!, 1e-9)
        assertEquals(3600L, repository.getPreviousSessionDuration(dayId, before))
        assertEquals(900.0, repository.getPreviousSessionVolume(dayId + 1, before)!!, 1e-9)
    }

    private suspend fun workout(
        date: LocalDate,
        completed: Boolean,
        durationMinutes: Long? = null,
        forDayId: Long = dayId
    ): Long = dao.insertWorkout(
        PlannedWorkout(
            scheduledDate = date,
            programId = 1L,
            dayId = forDayId,
            dayType = null,
            isCompleted = completed,
            durationMinutes = durationMinutes
        )
    )

    private suspend fun addSets(workoutId: Long, volumes: List<Double>) {
        volumes.forEach { addSet(workoutId, it) }
    }

    private suspend fun addSet(
        workoutId: Long,
        volume: Double,
        completed: Boolean = true,
        deleted: Boolean = false
    ) {
        val exerciseId = dao.insertExercise(
            PlannedExercise(
                exerciseId = 1L,
                workoutId = workoutId,
                order = 0,
                targetSets = 3,
                targetReps = 5,
                isDeleted = deleted
            )
        )
        dao.insertSets(
            listOf(
                SetInput(
                    plannedExerciseId = exerciseId,
                    setNumber = 1,
                    reps = 5,
                    weight = volume / 5.0,
                    isCompleted = completed,
                    volume = volume,
                    estimated1RM = volume
                )
            )
        )
    }
}
