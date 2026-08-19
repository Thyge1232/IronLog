package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.StagnationReading
import com.example.mymenuapp.data.repository.StagnationStatus
import com.example.mymenuapp.data.repository.StagnationTrigger
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.domain.BlockOutcome
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * PR-14's loader: the verdict, the names behind it, and how many queries that costs.
 *
 * The query count is the point of testing here rather than in the ViewModel. BL-03's failure mode
 * is a name lookup per lift, which no assertion about the returned list can see — it is green
 * either way, and 20 extra queries land on the lifter instead.
 */
class BlockOutcomeLoaderTest {

    private val programRepository = mockk<TrainingProgramRepository>()
    private val analyticsRepository = mockk<AnalyticsRepository>()
    private val exerciseRepository = mockk<ExerciseRepository>()

    private val loader = BlockOutcomeLoader(
        trainingProgramRepository = programRepository,
        analyticsRepository = analyticsRepository,
        exerciseRepository = exerciseRepository
    )

    private fun reading(status: StagnationStatus) = StagnationReading(
        status = status,
        oneRMChangeKg = 0f,
        volumeChangePercent = 0f,
        trigger = StagnationTrigger.NONE,
        hasBaseline = status != StagnationStatus.INSUFFICIENT_DATA &&
                status != StagnationStatus.NO_DATA
    )

    /** One program day per lift, which is how a real program spreads them anyway. */
    private fun givenProgram(vararg lifts: Pair<String, StagnationStatus>) {
        val days = lifts.mapIndexed { index, _ ->
            val id = (index + 1).toLong()
            ProgramDao.WorkoutDayWithSlots(
                day = WorkoutDayTemplate(id = id, programId = PROGRAM_ID, name = "Day $id", orderIndex = index),
                slots = listOf(ExerciseSlot(id = id, workoutDayId = id, exerciseId = id, orderIndex = 0))
            )
        }
        every { programRepository.getDaysWithSlotsForProgram(PROGRAM_ID) } returns flowOf(days)
        lifts.forEachIndexed { index, (_, status) ->
            coEvery {
                analyticsRepository.detectStagnation((index + 1).toLong(), any(), any())
            } returns reading(status)
        }
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns
            lifts.mapIndexed { index, (name, _) -> Exercise(id = (index + 1).toLong(), name = name) }
    }

    private suspend fun load() = loader.load(PROGRAM_ID, weeks = 4, inDeload = false)

    @Test
    fun `AC3 - the names cost one query, not one per lift`() = runTest {
        givenProgram(
            "Bench Press" to StagnationStatus.PLATEAU,
            "Squat" to StagnationStatus.REGRESSING,
            "Deadlift" to StagnationStatus.PROGRESSING,
            "Row" to StagnationStatus.SLOWING,
            "Overhead Press" to StagnationStatus.PROGRESSING
        )

        load()

        coVerify(exactly = 1) { exerciseRepository.getExercisesByIds(any()) }
    }

    @Test
    fun `the lifts are the ones the line counted as down, named`() = runTest {
        givenProgram(
            "Bench Press" to StagnationStatus.PLATEAU,
            "Squat" to StagnationStatus.REGRESSING,
            "Deadlift" to StagnationStatus.PROGRESSING
        )

        val state = load()

        assertEquals("1 of 3 lifts progressing, 1${NBSP}flat, 1${NBSP}down", state.line)
        // BL-Q1: the line still counts the plateau, the list no longer names it.
        assertEquals(listOf("Squat"), state.lifts.map { it.name })
    }

    @Test
    fun `AC4 - all progressing means a line and no lifts, and no query for names`() = runTest {
        givenProgram(
            "Bench Press" to StagnationStatus.PROGRESSING,
            "Squat" to StagnationStatus.PROGRESSING
        )

        val state = load()

        assertEquals("2 of 2 lifts progressing", state.line)
        assertTrue("expected no rows, got ${state.lifts.map { it.name }}", state.lifts.isEmpty())
        // Nothing to name, so nothing is asked for. The guard reads the tally the line was built
        // from, so it cannot disagree with what the card shows.
        coVerify(exactly = 0) { exerciseRepository.getExercisesByIds(any()) }
    }

    @Test
    fun `AC2 - a program where nothing can be judged has neither a line nor a list`() = runTest {
        givenProgram(
            "Bench Press" to StagnationStatus.NO_DATA,
            "Squat" to StagnationStatus.INSUFFICIENT_DATA
        )

        val state = load()

        assertNull(state.line)
        assertTrue(state.lifts.isEmpty())
    }

    @Test
    fun `no active program means no verdict and no queries`() = runTest {
        val state = loader.load(programId = null, weeks = 4, inDeload = false)

        assertNull(state.line)
        assertTrue(state.lifts.isEmpty())
        coVerify(exactly = 0) { analyticsRepository.detectStagnation(any(), any(), any()) }
    }

    @Test
    fun `a lift used on two days is judged once`() = runTest {
        // `.distinct()` on the slots. Without it the same lift would be queried twice and counted
        // twice in a verdict that says "of N lifts".
        val day = { id: Long, exerciseId: Long ->
            ProgramDao.WorkoutDayWithSlots(
                day = WorkoutDayTemplate(id = id, programId = PROGRAM_ID, name = "Day $id", orderIndex = id.toInt()),
                slots = listOf(ExerciseSlot(id = id, workoutDayId = id, exerciseId = exerciseId, orderIndex = 0))
            )
        }
        every { programRepository.getDaysWithSlotsForProgram(PROGRAM_ID) } returns
            flowOf(listOf(day(1L, 1L), day(2L, 1L)))
        coEvery { analyticsRepository.detectStagnation(1L, any(), any()) } returns
            reading(StagnationStatus.PLATEAU)
        coEvery { exerciseRepository.getExercisesByIds(any()) } returns
            listOf(Exercise(id = 1L, name = "Bench Press"))

        val state = load()

        assertEquals("0 of 1 lift progressing, 1${NBSP}flat", state.line)
        // BL-Q1: a lone plateau produces a verdict and no rows.
        assertTrue("expected no rows, got ${state.lifts.map { it.name }}", state.lifts.isEmpty())
        coVerify(exactly = 1) { analyticsRepository.detectStagnation(1L, any(), any()) }
    }

    private companion object {
        const val PROGRAM_ID = 42L
        val NBSP = BlockOutcome.NBSP
    }
}
