package com.example.mymenuapp.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.ExerciseSlot
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.WorkoutDayTemplate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ProgramDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: ProgramDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.programDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `the summary lists training days in day order and leaves rest days out`() = runTest {
        // GROUP_CONCAT had no ORDER BY and the count included rest days, so the card could say
        // "next Rest" and overstate the rotation (R3:LOGIC-017c).
        val programId = dao.insertProgram(ProgramTemplate(name = "PPL", isDraft = false))
        dao.insertDay(WorkoutDayTemplate(programId = programId, name = "Push", orderIndex = 1))
        dao.insertDay(
            WorkoutDayTemplate(programId = programId, name = "Rest", orderIndex = 2, isRestDay = true)
        )
        dao.insertDay(WorkoutDayTemplate(programId = programId, name = "Pull", orderIndex = 0))

        val summary = dao.getAllProgramsDaySummary().first().single()

        assertEquals("Pull, Push", summary.dayNames)
        assertEquals(2, summary.daysCount)
    }

    @Test
    fun `the summary counts rest days in the list for the rotation length`() = runTest {
        // Rotationen skal regnes som i cockpittet (R9:LOGIC-016).
        val programId = dao.insertProgram(ProgramTemplate(name = "PPL", isDraft = false))
        dao.insertDay(WorkoutDayTemplate(programId = programId, name = "Push", orderIndex = 0))
        dao.insertDay(
            WorkoutDayTemplate(programId = programId, name = "Rest", orderIndex = 1, isRestDay = true)
        )

        val summary = dao.getAllProgramsDaySummary().first().single()

        assertEquals(1, summary.daysCount)
        assertEquals(1, summary.restDaysInList)
    }

    @Test
    fun `the summary includes drafts so none is orphaned`() = runTest {
        dao.insertProgram(ProgramTemplate(name = "Unfinished", isDraft = true))

        val summaries = dao.getAllProgramsDaySummary().first()

        assertEquals(listOf("Unfinished"), summaries.map { it.program.name })
    }

    @Test
    fun `activating a draft makes it a real program`() = runTest {
        // Drafts are now reachable from the list; activating one must not leave it flagged as a
        // draft, or it drops out of the queries that feed the rest of the app.
        val programId = dao.insertProgram(ProgramTemplate(name = "Unfinished", isDraft = true))

        dao.activateProgram(programId)

        assertEquals(true, dao.getProgramById(programId)?.isActive)
        assertEquals(false, dao.getProgramById(programId)?.isDraft)
    }

    @Test
    fun `saving an existing program keeps its day and slot ids`() = runTest {
        val programId = dao.insertProgram(ProgramTemplate(name = "PPL", isDraft = true))
        val dayId = dao.insertDay(WorkoutDayTemplate(programId = programId, name = "Push", orderIndex = 0))
        val slotId = dao.insertSlot(ExerciseSlot(workoutDayId = dayId, exerciseId = 1L, orderIndex = 0))

        val ids = dao.updateFullProgram(
            ProgramTemplate(id = programId, name = "PPL", isDraft = false),
            listOf(
                WorkoutDayTemplate(id = dayId, programId = programId, name = "Push A", orderIndex = 0) to
                        listOf(
                            ExerciseSlot(
                                id = slotId,
                                workoutDayId = dayId,
                                exerciseId = 1L,
                                orderIndex = 0,
                                targetSets = 5
                            )
                        )
            )
        )

        assertEquals(listOf(dayId to listOf(slotId)), ids)
        assertEquals("Push A", dao.getWorkoutDayById(dayId)?.name)
        assertEquals(5, dao.getSlotById(slotId)?.targetSets)
        assertEquals(false, dao.getProgramById(programId)?.isDraft)
    }

    @Test
    fun `a day missing from the save is deleted with its slots`() = runTest {
        val programId = dao.insertProgram(ProgramTemplate(name = "PPL", isDraft = false))
        val keptDayId = dao.insertDay(
            WorkoutDayTemplate(programId = programId, name = "Push", orderIndex = 0)
        )
        val droppedDayId = dao.insertDay(
            WorkoutDayTemplate(programId = programId, name = "Pull", orderIndex = 1)
        )
        dao.insertSlot(ExerciseSlot(workoutDayId = droppedDayId, exerciseId = 2L, orderIndex = 0))

        dao.updateFullProgram(
            ProgramTemplate(id = programId, name = "PPL", isDraft = false),
            listOf(
                WorkoutDayTemplate(id = keptDayId, programId = programId, name = "Push", orderIndex = 0)
                        to emptyList()
            )
        )

        assertNull(dao.getWorkoutDayById(droppedDayId))
        assertEquals(listOf(keptDayId), dao.getDaysForProgramSync(programId).map { it.id })
        assertEquals(emptyList<ExerciseSlot>(), dao.getSlotsForDaySync(droppedDayId))
    }

    @Test
    fun `a day and slot restored after a delete are inserted again`() = runTest {
        // Removing a day deletes its rows; undo restores the old ids in state, so the save must
        // insert them again instead of updating rows that are gone.
        val programId = dao.insertProgram(ProgramTemplate(name = "PPL", isDraft = false))
        val dayId = dao.insertDay(
            WorkoutDayTemplate(programId = programId, name = "Push", orderIndex = 0)
        )
        val slotId = dao.insertSlot(
            ExerciseSlot(workoutDayId = dayId, exerciseId = 1L, orderIndex = 0)
        )
        dao.updateFullProgram(ProgramTemplate(id = programId, name = "PPL", isDraft = false), emptyList())
        assertNull(dao.getWorkoutDayById(dayId))

        val ids = dao.updateFullProgram(
            ProgramTemplate(id = programId, name = "PPL", isDraft = false),
            listOf(
                WorkoutDayTemplate(id = dayId, programId = programId, name = "Push", orderIndex = 0) to
                        listOf(
                            ExerciseSlot(
                                id = slotId,
                                workoutDayId = dayId,
                                exerciseId = 1L,
                                orderIndex = 0
                            )
                        )
            )
        )

        val restoredDayId = ids.single().first
        val restoredSlotId = ids.single().second.single()
        assertEquals("Push", dao.getWorkoutDayById(restoredDayId)?.name)
        assertEquals(1L, dao.getSlotById(restoredSlotId)?.exerciseId)
        assertEquals(listOf(restoredDayId), dao.getDaysForProgramSync(programId).map { it.id })
    }

    @Test
    fun `a slot restored after a delete is inserted again under the kept day`() = runTest {
        val programId = dao.insertProgram(ProgramTemplate(name = "PPL", isDraft = false))
        val dayId = dao.insertDay(
            WorkoutDayTemplate(programId = programId, name = "Push", orderIndex = 0)
        )
        val slotId = dao.insertSlot(
            ExerciseSlot(workoutDayId = dayId, exerciseId = 1L, orderIndex = 0)
        )
        dao.updateFullProgram(
            ProgramTemplate(id = programId, name = "PPL", isDraft = false),
            listOf(
                WorkoutDayTemplate(id = dayId, programId = programId, name = "Push", orderIndex = 0)
                        to emptyList()
            )
        )
        assertNull(dao.getSlotById(slotId))

        val ids = dao.updateFullProgram(
            ProgramTemplate(id = programId, name = "PPL", isDraft = false),
            listOf(
                WorkoutDayTemplate(id = dayId, programId = programId, name = "Push", orderIndex = 0) to
                        listOf(
                            ExerciseSlot(
                                id = slotId,
                                workoutDayId = dayId,
                                exerciseId = 1L,
                                orderIndex = 0
                            )
                        )
            )
        )

        assertEquals(dayId, ids.single().first)
        assertEquals(1L, dao.getSlotById(ids.single().second.single())?.exerciseId)
        assertEquals(listOf(dayId), dao.getDaysForProgramSync(programId).map { it.id })
    }

    @Test
    fun `a slot missing from a kept day is deleted and the kept slot survives`() = runTest {
        // The save is a diff, so a removed exercise now has to be deleted by the diff itself;
        // REPLACE + delete no longer hides a missing delete.
        val programId = dao.insertProgram(ProgramTemplate(name = "PPL", isDraft = false))
        val dayId = dao.insertDay(
            WorkoutDayTemplate(programId = programId, name = "Push", orderIndex = 0)
        )
        val keptSlotId = dao.insertSlot(
            ExerciseSlot(workoutDayId = dayId, exerciseId = 1L, orderIndex = 0)
        )
        val droppedSlotId = dao.insertSlot(
            ExerciseSlot(workoutDayId = dayId, exerciseId = 2L, orderIndex = 1)
        )

        val ids = dao.updateFullProgram(
            ProgramTemplate(id = programId, name = "PPL", isDraft = false),
            listOf(
                WorkoutDayTemplate(id = dayId, programId = programId, name = "Push", orderIndex = 0) to
                        listOf(
                            ExerciseSlot(
                                id = keptSlotId,
                                workoutDayId = dayId,
                                exerciseId = 1L,
                                orderIndex = 0
                            )
                        )
            )
        )

        assertEquals(listOf(dayId to listOf(keptSlotId)), ids)
        assertNull(dao.getSlotById(droppedSlotId))
        assertEquals(listOf(keptSlotId), dao.getSlotsForDaySync(dayId).map { it.id })
    }

    private suspend fun slotWithWeight(weight: Double?): Triple<Long, Long, Long> {
        val programId = dao.insertProgram(ProgramTemplate(name = "PPL", isDraft = false))
        val dayId = dao.insertDay(WorkoutDayTemplate(programId = programId, name = "Push", orderIndex = 0))
        val slotId = dao.insertSlot(
            ExerciseSlot(workoutDayId = dayId, exerciseId = 1L, orderIndex = 0, targetWeight = weight)
        )
        return Triple(programId, dayId, slotId)
    }

    @Test
    fun `a session that changes the slot weight remembers the replaced weight`() = runTest {
        val (_, _, slotId) = slotWithWeight(80.0)

        dao.updateSlotWeightFromWorkout(slotId, 82.5)

        val slot = dao.getSlotById(slotId)!!
        assertEquals(82.5, slot.targetWeight!!, 0.0)
        assertEquals(80.0, slot.previousTargetWeight!!, 0.0)
    }

    @Test
    fun `a session that leaves the weight unchanged keeps the earlier marker`() = runTest {
        val (_, _, slotId) = slotWithWeight(80.0)
        dao.updateSlotWeightFromWorkout(slotId, 82.5)

        dao.updateSlotWeightFromWorkout(slotId, 82.5)

        assertEquals(80.0, dao.getSlotById(slotId)!!.previousTargetWeight!!, 0.0)
    }

    @Test
    fun `the direct weight write used by the AI patch does not set the marker`() = runTest {
        val (_, _, slotId) = slotWithWeight(80.0)

        dao.updateSlotWeightDirect(slotId, 85.0)

        assertNull(dao.getSlotById(slotId)!!.previousTargetWeight)
    }

    @Test
    fun `a program save that carries the marker keeps it in the stored slot`() = runTest {
        val (programId, dayId, slotId) = slotWithWeight(80.0)
        dao.updateSlotWeightFromWorkout(slotId, 82.5)

        dao.updateFullProgram(
            ProgramTemplate(id = programId, name = "PPL", isDraft = false),
            listOf(
                WorkoutDayTemplate(id = dayId, programId = programId, name = "Push", orderIndex = 0) to
                    listOf(
                        ExerciseSlot(
                            id = slotId, workoutDayId = dayId, exerciseId = 1L, orderIndex = 0,
                            targetWeight = 82.5, previousTargetWeight = 80.0
                        )
                    )
            )
        )

        assertEquals(80.0, dao.getSlotById(slotId)!!.previousTargetWeight!!, 0.0)
    }
}
