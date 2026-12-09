package com.example.mymenuapp.data.repository

import androidx.room.withTransaction
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.ExerciseDao
import com.example.mymenuapp.data.local.ProgramDao
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import com.example.mymenuapp.data.seed.ExerciseSeedData
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.ProgressionPreset
import com.example.mymenuapp.domain.StarterSplitId
import com.example.mymenuapp.domain.TimeSource
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ProgramRepositoryTest {

    private val programDao = mockk<ProgramDao>(relaxed = true)
    private val workoutDao = mockk<WorkoutDao>(relaxed = true)
    private val exerciseDao = mockk<ExerciseDao>(relaxed = true)
    private val db = mockk<AppDatabase>(relaxed = true)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val testDispatcher = UnconfinedTestDispatcher()
    private val storedPrograms = MutableStateFlow<List<ProgramTemplate>>(emptyList())
    private val testTimestamp = 1700000000000L
    private val fakeTimeSource = object : TimeSource {
        override fun elapsedRealtimeMs(): Long = 0L
        override fun wallClockMs(): Long = testTimestamp
    }
    private lateinit var repository: ProgramRepository

    @Before
    fun setUp() {
        mockkStatic("androidx.room.RoomDatabaseKt")
        coEvery { db.withTransaction<Any?>(any()) } coAnswers {
            secondArg<suspend () -> Any?>().invoke()
        }
        every { programDao.getAllPrograms() } returns storedPrograms
        every { exerciseDao.getAllExercises() } returns flowOf(emptyList())
        repository = ProgramRepository(
            programDao, workoutDao, db, json, testDispatcher, fakeTimeSource, exerciseDao
        )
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

        coVerify(exactly = 0) { programDao.deleteDayById(any()) }
    }

    @Test
    fun `saving an existing program updates it in place instead of deleting its days`() = runTest {
        // REPLACE + delete recreated every day row on each autosave, so ids churned and a failed
        // write could leave the program without days (R3:LOGIC-009a).
        val program = ProgramTemplate(id = 5L, name = "Existing Program")
        coEvery { programDao.getProgramById(5L) } returns ProgramTemplate(id = 5L, name = "Existing Program")
        coEvery { programDao.updateFullProgram(any(), any()) } returns listOf(50L to listOf(500L))

        repository.saveFullProgram(program, listOf(day("Push") to listOf(exerciseSlot(1L))))

        coVerify { programDao.updateFullProgram(any(), any()) }
        coVerify(exactly = 0) { programDao.deleteDayById(any()) }
        coVerify(exactly = 0) { programDao.insertProgram(any()) }
    }

    @Test
    fun `saving a program deleted since it was loaded leaves no program behind`() = runTest {
        // Autosave keeps the old id; falling through to the insert branch would quietly
        // recreate the program the owner just deleted, once per save (#78).
        val deleted = ProgramTemplate(id = 5L, name = "PPL")
        coEvery { programDao.getProgramById(5L) } returns null
        coEvery { programDao.insertProgram(any()) } coAnswers {
            storedPrograms.value = storedPrograms.value + firstArg<ProgramTemplate>().copy(id = 9L)
            9L
        }

        val result = repository.saveFullProgram(deleted, listOf(day("Push") to listOf(exerciseSlot(1L))))

        assertNull("a save for a deleted program must report that nothing was written", result)
        assertTrue("the program list must stay empty", repository.allPrograms.first().isEmpty())
        coVerify(exactly = 0) { programDao.insertProgram(any()) }
        coVerify(exactly = 0) { programDao.insertSlots(any()) }
    }

    @Test
    fun `saving keeps the stored creation time so the list does not reorder`() = runTest {
        val stored = ProgramTemplate(id = 5L, name = "Existing Program", createdAt = 1234L)
        val incoming = ProgramTemplate(id = 5L, name = "Existing Program", createdAt = 9999L)
        val captured = slot<ProgramTemplate>()
        coEvery { programDao.getProgramById(5L) } returns stored
        coEvery { programDao.updateFullProgram(capture(captured), any()) } returns emptyList()

        repository.saveFullProgram(incoming, emptyList())

        assertEquals(1234L, captured.captured.createdAt)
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

        val (programId, dayResults) = requireNotNull(
            repository.saveFullProgram(program, listOf(day("Rest") to emptyList()))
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

        val (_, dayResults) = requireNotNull(
            repository.saveFullProgram(
                program,
                listOf(
                    day("Push") to listOf(exerciseSlot(1L)),
                    day("Pull") to listOf(exerciseSlot(2L), exerciseSlot(3L))
                )
            )
        )

        assertEquals(listOf(70L to listOf(700L), 71L to listOf(710L, 711L)), dayResults)
    }

    @Test
    fun `editing a slot's reps drops the carried-over reps, leaving other slots alone`() = runTest {
        val repsChanged = ExerciseSlot(id = 11L, workoutDayId = 4L, exerciseId = 1L, orderIndex = 0, targetReps = 8)
        val repsSame = ExerciseSlot(id = 12L, workoutDayId = 4L, exerciseId = 2L, orderIndex = 1, targetReps = 10)
        coEvery { programDao.getProgramById(5L) } returns ProgramTemplate(id = 5L, name = "P")
        coEvery { programDao.getDaysWithSlotsForProgramSync(5L) } returns listOf(
            ProgramDao.WorkoutDayWithSlots(
                WorkoutDayTemplate(id = 4L, programId = 5L, name = "Push", orderIndex = 0),
                listOf(repsChanged, repsSame)
            )
        )
        coEvery { programDao.updateFullProgram(any(), any()) } returns listOf(4L to listOf(11L, 12L))

        repository.saveFullProgram(
            ProgramTemplate(id = 5L, name = "P"),
            listOf(
                WorkoutDayTemplate(id = 4L, programId = 5L, name = "Push", orderIndex = 0) to
                    listOf(repsChanged.copy(targetReps = 12), repsSame)
            )
        )

        coVerify(exactly = 1) { workoutDao.clearNextSessionTargetReps(4L, 1L, testTimestamp) }
        coVerify(exactly = 0) { workoutDao.clearNextSessionTargetReps(4L, 2L, any()) }
    }

    @Test
    fun `saving an active program syncs open planned exercises for all slots`() = runTest {
        val activeProgram = ProgramTemplate(id = 5L, name = "PPL", isActive = true)
        val dayTemplate = WorkoutDayTemplate(id = 4L, programId = 5L, name = "Push", orderIndex = 0)
        val slot1 = ExerciseSlot(
            id = 11L,
            workoutDayId = 4L,
            exerciseId = 1L,
            orderIndex = 0,
            targetSets = 4,
            targetReps = 8,
            targetRpe = 8.5f,
            progressionStrategyJson = """{"type":"RpeAuto"}"""
        )
        val slot2 = ExerciseSlot(
            id = 12L,
            workoutDayId = 4L,
            exerciseId = 2L,
            orderIndex = 1,
            targetSets = 3,
            targetReps = 10,
            targetRpe = 7.5f,
            progressionStrategyJson = """{"type":"RpeAuto"}"""
        )

        coEvery { programDao.getProgramById(5L) } returns activeProgram
        coEvery { programDao.getDaysWithSlotsForProgramSync(5L) } returns listOf(
            ProgramDao.WorkoutDayWithSlots(dayTemplate, listOf(slot1, slot2))
        )
        coEvery { programDao.updateFullProgram(any(), any()) } returns listOf(4L to listOf(11L, 12L))

        repository.saveFullProgram(
            activeProgram,
            listOf(dayTemplate to listOf(slot1, slot2))
        )

        coVerify(exactly = 1) {
            workoutDao.updateOpenPlannedExerciseForWeek(
                exerciseId = 1L,
                dayId = 4L,
                sets = 4,
                rpe = 8.5f,
                json = """{"type":"RpeAuto"}""",
                now = testTimestamp
            )
        }
        coVerify(exactly = 1) {
            workoutDao.updateOpenPlannedExerciseForWeek(
                exerciseId = 2L,
                dayId = 4L,
                sets = 3,
                rpe = 7.5f,
                json = """{"type":"RpeAuto"}""",
                now = testTimestamp
            )
        }
    }

    @Test
    fun `saving an inactive program does not sync open planned exercises`() = runTest {
        val inactiveProgram = ProgramTemplate(id = 5L, name = "PPL", isActive = false)
        val dayTemplate = WorkoutDayTemplate(id = 4L, programId = 5L, name = "Push", orderIndex = 0)
        val slot = ExerciseSlot(id = 11L, workoutDayId = 4L, exerciseId = 1L, orderIndex = 0)

        coEvery { programDao.getProgramById(5L) } returns inactiveProgram
        coEvery { programDao.getDaysWithSlotsForProgramSync(5L) } returns listOf(
            ProgramDao.WorkoutDayWithSlots(dayTemplate, listOf(slot))
        )
        coEvery { programDao.updateFullProgram(any(), any()) } returns listOf(4L to listOf(11L))

        repository.saveFullProgram(
            inactiveProgram,
            listOf(dayTemplate to listOf(slot))
        )

        coVerify(exactly = 0) {
            workoutDao.updateOpenPlannedExerciseForWeek(any(), any(), any(), any(), any(), any())
        }
    }

    @Test
    fun `inserting a new active program clears existing active flags first`() = runTest {
        val activeProgram = ProgramTemplate(id = 0L, name = "New Active", isActive = true)
        coEvery { programDao.insertProgram(any()) } returns 9L

        repository.saveFullProgram(activeProgram, emptyList())

        coVerify(exactly = 1) { programDao.clearAllActive() }
        coVerify(exactly = 1) { programDao.insertProgram(activeProgram.copy(id = 0L)) }
    }

    @Test
    fun `syncing a slot with null strategy passes null rather than empty string`() = runTest {
        val activeProgram = ProgramTemplate(id = 5L, name = "PPL", isActive = true)
        val dayTemplate = WorkoutDayTemplate(id = 4L, programId = 5L, name = "Push", orderIndex = 0)
        val slotNoStrategy = ExerciseSlot(
            id = 11L,
            workoutDayId = 4L,
            exerciseId = 1L,
            orderIndex = 0,
            targetSets = 3,
            targetReps = 10,
            targetRpe = 8.0f,
            progressionStrategyJson = null
        )
        coEvery { programDao.getProgramById(5L) } returns activeProgram
        coEvery { programDao.getDaysWithSlotsForProgramSync(5L) } returns listOf(
            ProgramDao.WorkoutDayWithSlots(dayTemplate, listOf(slotNoStrategy))
        )
        coEvery { programDao.updateFullProgram(any(), any()) } returns listOf(4L to listOf(11L))

        repository.saveFullProgram(activeProgram, listOf(dayTemplate to listOf(slotNoStrategy)))

        coVerify(exactly = 1) {
            workoutDao.updateOpenPlannedExerciseForWeek(
                exerciseId = 1L,
                dayId = 4L,
                sets = 3,
                rpe = 8.0f,
                json = null,
                now = testTimestamp
            )
        }
    }

    @Test
    fun `advanceProgramToWeek uses targeted week update instead of full entity update`() = runTest {
        val program = ProgramTemplate(id = 5L, name = "PPL", isActive = true)
        coEvery { programDao.getDaysWithSlotsForProgramSync(5L) } returns emptyList()

        repository.advanceProgramToWeek(
            program = program,
            blockType = com.example.mymenuapp.domain.BlockType.INTENSIFICATION,
            weekInBlock = 2,
            currentWeek = 6
        )

        coVerify(exactly = 1) {
            programDao.advanceProgramToWeek(
                id = 5L,
                blockType = com.example.mymenuapp.domain.BlockType.INTENSIFICATION.name,
                weekInBlock = 2,
                currentWeek = 6
            )
        }
        coVerify(exactly = 0) { programDao.updateProgram(any()) }
    }

    @Test
    fun `duplicateProgram clones program, days and slots as an inactive copy in one transaction`() = runTest {
        val original = ProgramTemplate(
            id = 5L,
            name = "Upper/Lower",
            isActive = true,
            isDraft = false,
            blockType = "INTENSIFICATION",
            currentWeek = 6,
            weekInBlock = 2,
            progressionScheme = "RPE-based",
            createdAt = 1000L,
            autoSyncTargets = true,
            restDaysPerRotation = 2
        )
        val day1 = WorkoutDayTemplate(id = 40L, programId = 5L, name = "Upper A", orderIndex = 0)
        val day2 = WorkoutDayTemplate(id = 41L, programId = 5L, name = "Rest", orderIndex = 1, isRestDay = true)
        val slot1 = ExerciseSlot(
            id = 400L,
            workoutDayId = 40L,
            exerciseId = 10L,
            orderIndex = 0,
            targetSets = 3,
            targetReps = 6,
            targetWeight = 100.0,
            targetRpe = 8.5f,
            notes = "Pause",
            progressionStrategyJson = """{"type":"RpeAuto"}""",
            progressionPreset = "STRAIGHT_SETS",
            previousTargetWeight = 97.5
        )
        coEvery { programDao.getProgramById(5L) } returns original
        coEvery { programDao.getDaysWithSlotsForProgramSync(5L) } returns listOf(
            ProgramDao.WorkoutDayWithSlots(day1, listOf(slot1)),
            ProgramDao.WorkoutDayWithSlots(day2, emptyList())
        )
        val insertedProgram = slot<ProgramTemplate>()
        val insertedDays = mutableListOf<WorkoutDayTemplate>()
        val insertedSlots = slot<List<ExerciseSlot>>()
        coEvery { programDao.insertProgram(capture(insertedProgram)) } returns 99L
        coEvery { programDao.insertDay(capture(insertedDays)) } returnsMany listOf(900L, 901L)
        coEvery { programDao.insertSlots(capture(insertedSlots)) } returns listOf(9000L)

        val newId = repository.duplicateProgram(5L)

        assertEquals(99L, newId)
        assertEquals(0L, insertedProgram.captured.id)
        assertEquals("Upper/Lower (Copy)", insertedProgram.captured.name)
        assertEquals(false, insertedProgram.captured.isActive)
        assertEquals(false, insertedProgram.captured.isDraft)
        assertEquals(testTimestamp, insertedProgram.captured.createdAt)
        assertEquals("INTENSIFICATION", insertedProgram.captured.blockType)
        assertEquals(2, insertedProgram.captured.weekInBlock)

        assertEquals(2, insertedDays.size)
        assertEquals(0L, insertedDays[0].id)
        assertEquals(99L, insertedDays[0].programId)
        assertEquals("Upper A", insertedDays[0].name)
        assertEquals(0L, insertedDays[1].id)
        assertEquals(99L, insertedDays[1].programId)
        assertEquals(true, insertedDays[1].isRestDay)

        val clonedSlot = insertedSlots.captured.single()
        assertEquals(0L, clonedSlot.id)
        assertEquals(900L, clonedSlot.workoutDayId)
        assertEquals(10L, clonedSlot.exerciseId)
        assertEquals(100.0, clonedSlot.targetWeight!!, 0.0)
        assertEquals("Pause", clonedSlot.notes)
        assertNull(clonedSlot.previousTargetWeight)
    }

    @Test
    fun `duplicateProgram returns null when source program does not exist`() = runTest {
        coEvery { programDao.getProgramById(999L) } returns null

        val result = repository.duplicateProgram(999L)

        assertNull(result)
        coVerify(exactly = 0) { programDao.insertProgram(any()) }
    }

    @Test
    fun `createProgramFromStarterSplit matches exercises by name with BLOCK_DEFAULT and baseRpe`() = runTest {
        every { exerciseDao.getAllExercises() } returns flowOf(ExerciseSeedData.allTemplates)
        val insertedProgram = slot<ProgramTemplate>()
        val insertedDays = mutableListOf<WorkoutDayTemplate>()
        val insertedSlots = mutableListOf<List<ExerciseSlot>>()
        coEvery { programDao.insertProgram(capture(insertedProgram)) } returns 77L
        coEvery { programDao.insertDay(capture(insertedDays)) } returnsMany listOf(701L, 702L, 703L)
        coEvery { programDao.insertSlots(capture(insertedSlots)) } returns listOf(1L)

        val newId = repository.createProgramFromStarterSplit(
            splitId = StarterSplitId.FULL_BODY_3D,
            activate = true
        )

        assertEquals(77L, newId)
        coVerify(exactly = 1) { programDao.clearAllActive() }
        assertEquals("Full Body 3d", insertedProgram.captured.name)
        assertTrue(insertedProgram.captured.isActive)
        assertEquals(BlockType.ACCUMULATION.name, insertedProgram.captured.blockType)
        assertEquals(1, insertedProgram.captured.weekInBlock)
        assertEquals(listOf("Full Body A", "Full Body B", "Full Body C"), insertedDays.map { it.name })
        assertEquals(3, insertedSlots.size)

        val expectedBaseRpe = BlockType.ACCUMULATION.weekConfig(1).baseRpe
        insertedSlots.flatten().forEach { slot ->
            assertEquals(ProgressionPreset.BLOCK_DEFAULT.name, slot.progressionPreset)
            assertEquals(expectedBaseRpe, slot.targetRpe!!, 0.001f)
            assertEquals(1, slot.targetSets)
        }
    }

    @Test
    fun `createProgramFromStarterSplit skips deleted exercises without failing`() = runTest {
        every { exerciseDao.getAllExercises() } returns flowOf(
            listOf(ExerciseSeedData.benchPress)
        )
        val insertedDays = mutableListOf<WorkoutDayTemplate>()
        val insertedSlots = mutableListOf<List<ExerciseSlot>>()
        coEvery { programDao.insertProgram(any()) } returns 88L
        coEvery { programDao.insertDay(capture(insertedDays)) } returnsMany listOf(801L, 802L, 803L)
        coEvery { programDao.insertSlots(capture(insertedSlots)) } returns listOf(1L)

        val newId = repository.createProgramFromStarterSplit(
            splitId = StarterSplitId.FULL_BODY_3D,
            activate = false
        )

        assertEquals(88L, newId)
        assertEquals(3, insertedDays.size)
        // Only Full Body A contains Flat Barbell Bench Press; its orderIndex must be re-indexed to 0.
        assertEquals(1, insertedSlots.size)
        val benchSlot = insertedSlots.single().single()
        assertEquals(ExerciseSeedData.benchPress.id, benchSlot.exerciseId)
        assertEquals(0, benchSlot.orderIndex)
    }
}
