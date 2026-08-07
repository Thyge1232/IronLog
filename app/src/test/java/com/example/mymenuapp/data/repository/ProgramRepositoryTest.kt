package com.example.mymenuapp.data.repository

import androidx.room.withTransaction
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class ProgramRepositoryTest {

    private val programDao = mockk<ProgramDao>(relaxed = true)
    private val db = mockk<AppDatabase>(relaxed = true)
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: ProgramRepository

    @Before
    fun setUp() {
        mockkStatic("androidx.room.RoomDatabaseKt")
        coEvery { db.withTransaction<Any?>(any()) } coAnswers {
            secondArg<suspend () -> Any?>().invoke()
        }
        repository = ProgramRepository(programDao, db, testDispatcher)
    }

    @After
    fun tearDown() {
        unmockkStatic("androidx.room.RoomDatabaseKt")
    }

    private fun day(name: String) = WorkoutDayTemplate(programId = 0L, name = name, orderIndex = 0)
    private fun exerciseSlot(exerciseId: Long) = ExerciseSlot(workoutDayId = 0L, exerciseId = exerciseId, orderIndex = 0)

    @Test
    fun `saving a brand-new program does not delete any existing days`() = runTest {
        // A new program has id == 0, so there is nothing to clear — calling the delete
        // would be destructive against whatever row id the insert happens to return.
        val program = ProgramTemplate(id = 0L, name = "New Program")
        coEvery { programDao.insertProgram(program) } returns 5L
        coEvery { programDao.insertDay(any()) } returns 50L
        coEvery { programDao.insertSlots(any()) } returns listOf(500L)

        repository.saveFullProgram(program, listOf(day("Push") to listOf(exerciseSlot(1L))))

        coVerify(exactly = 0) { programDao.deleteDaysByProgramId(any()) }
    }

    @Test
    fun `saving an existing program clears its days first, so the save is a replace not an append`() = runTest {
        val program = ProgramTemplate(id = 5L, name = "Existing Program")
        coEvery { programDao.insertProgram(program) } returns 5L
        coEvery { programDao.insertDay(any()) } returns 50L
        coEvery { programDao.insertSlots(any()) } returns listOf(500L)

        repository.saveFullProgram(program, listOf(day("Push") to listOf(exerciseSlot(1L))))

        coVerify { programDao.deleteDaysByProgramId(5L) }
    }

    @Test
    fun `each day is reparented to the saved program id, and each slot to its new day id`() = runTest {
        val program = ProgramTemplate(id = 0L, name = "New Program")
        coEvery { programDao.insertProgram(program) } returns 7L
        val capturedDay = slot<WorkoutDayTemplate>()
        val capturedSlots = slot<List<ExerciseSlot>>()
        coEvery { programDao.insertDay(capture(capturedDay)) } returns 70L
        coEvery { programDao.insertSlots(capture(capturedSlots)) } returns listOf(700L)

        repository.saveFullProgram(program, listOf(day("Push") to listOf(exerciseSlot(1L))))

        assertEquals(7L, capturedDay.captured.programId)
        assertEquals(70L, capturedSlots.captured.single().workoutDayId)
    }

    @Test
    fun `a day with no slots skips the insert entirely rather than inserting an empty list`() = runTest {
        val program = ProgramTemplate(id = 0L, name = "New Program")
        coEvery { programDao.insertProgram(program) } returns 7L
        coEvery { programDao.insertDay(any()) } returns 70L

        val (programId, dayResults) = repository.saveFullProgram(
            program,
            listOf(day("Rest") to emptyList())
        )

        assertEquals(7L, programId)
        assertEquals(listOf(70L to emptyList<Long>()), dayResults)
        coVerify(exactly = 0) { programDao.insertSlots(any()) }
    }

    @Test
    fun `the returned id structure maps each day id to its own slot ids`() = runTest {
        val program = ProgramTemplate(id = 0L, name = "New Program")
        coEvery { programDao.insertProgram(program) } returns 7L
        coEvery { programDao.insertDay(any()) } returnsMany listOf(70L, 71L)
        coEvery { programDao.insertSlots(any()) } returnsMany listOf(listOf(700L), listOf(710L, 711L))

        val (_, dayResults) = repository.saveFullProgram(
            program,
            listOf(
                day("Push") to listOf(exerciseSlot(1L)),
                day("Pull") to listOf(exerciseSlot(2L), exerciseSlot(3L))
            )
        )

        assertEquals(listOf(70L to listOf(700L), 71L to listOf(710L, 711L)), dayResults)
    }
}
