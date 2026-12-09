package com.example.mymenuapp.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.data.models.PlannedExercise
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.data.models.ProgramTemplate
import com.example.mymenuapp.data.models.SetInput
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
import java.time.LocalDate

/** Statistics may only count sessions the lifter actually finished. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class AnalyticsDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: AnalyticsDao

    private val start = LocalDate.of(2026, 3, 1)
    private val end = LocalDate.of(2026, 3, 31)
    private val cutoff = LocalDate.of(2026, 1, 1)
    private val today = LocalDate.of(2026, 3, 20)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.analyticsDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun benchPress(): Long =
        db.exerciseDao().insertExercise(Exercise(name = "Bench Press"))

    private suspend fun session(
        exerciseId: Long,
        date: LocalDate,
        isCompleted: Boolean,
        weight: Double
    ) {
        val workoutId = db.workoutDao().insertWorkout(
            PlannedWorkout(
                scheduledDate = date,
                programId = 1L,
                dayId = 1L,
                dayType = "PUSH",
                isCompleted = isCompleted
            )
        )
        val plannedExerciseId = db.workoutDao().insertExercise(
            PlannedExercise(
                exerciseId = exerciseId,
                workoutId = workoutId,
                order = 0,
                targetSets = 1,
                targetReps = 5
            )
        )
        db.workoutDao().insertSetRaw(
            SetInput(
                plannedExerciseId = plannedExerciseId,
                setNumber = 1,
                reps = 5,
                rpe = 8f,
                weight = weight,
                isCompleted = true,
                volume = weight * 5,
                estimated1RM = weight
            )
        )
    }

    @Test
    fun `an unfinished session does not feed set statistics`() = runTest {
        val exerciseId = benchPress()
        session(exerciseId, LocalDate.of(2026, 3, 10), isCompleted = true, weight = 100.0)
        session(exerciseId, LocalDate.of(2026, 3, 11), isCompleted = false, weight = 200.0)

        val sets = dao.getCompletedSetsForPeriod(start, end, cutoff, today).first()

        assertEquals(1, sets.size)
        assertEquals(100.0, sets.single().volume / 5.0, 0.001)
    }

    @Test
    fun `an unfinished session does not feed RPE adherence`() = runTest {
        val exerciseId = benchPress()
        session(exerciseId, LocalDate.of(2026, 3, 10), isCompleted = true, weight = 100.0)
        session(exerciseId, LocalDate.of(2026, 3, 11), isCompleted = false, weight = 200.0)

        val rows = dao.getRpeAdherenceRows(start, end, cutoff).first()

        assertEquals(1, rows.size)
        assertEquals(LocalDate.of(2026, 3, 10), rows.single().scheduledDate)
    }

    @Test
    fun `an unfinished session does not feed PR candidates`() = runTest {
        val exerciseId = benchPress()
        session(exerciseId, LocalDate.of(2026, 3, 10), isCompleted = true, weight = 100.0)
        session(exerciseId, LocalDate.of(2026, 3, 11), isCompleted = false, weight = 200.0)

        val candidates = dao.getExtended1RMCandidates(
            exerciseIds = listOf(exerciseId),
            start = start,
            end = end,
            repCeiling = 12,
            legacyCutoff = cutoff
        )

        assertEquals(1, candidates.size)
        assertEquals(100.0, candidates.single().maxWeight, 0.001)
    }

    @Test
    fun `an unfinished session does not feed key lift sets or the exercise list`() = runTest {
        val exerciseId = benchPress()
        session(exerciseId, LocalDate.of(2026, 3, 10), isCompleted = true, weight = 100.0)
        session(exerciseId, LocalDate.of(2026, 3, 11), isCompleted = false, weight = 200.0)

        val history = dao.getCompletedSetsSince(exerciseId, start, cutoff).first()
        val rawPrSets = dao.getRawPrSetsForExercises(listOf(exerciseId), cutoff)
        val frequencies = dao.getExerciseFrequenciesInPeriod(start, end, cutoff)

        assertEquals(1, history.size)
        assertEquals(100.0, history.single().weight, 0.001)
        assertEquals(1, rawPrSets.size)
        assertEquals(100.0, rawPrSets.single().weight, 0.001)
        assertEquals(1, frequencies.single().sessionCount)
    }

    @Test
    fun `today's unfinished session counts but yesterday's does not`() = runTest {
        val exerciseId = benchPress()
        session(exerciseId, today, isCompleted = false, weight = 100.0)
        session(exerciseId, today.minusDays(1), isCompleted = false, weight = 200.0)

        val sets = dao.getCompletedSetsForPeriod(start, end, cutoff, today).first()

        assertEquals(1, sets.size)
        assertEquals(100.0, sets.single().volume / 5.0, 0.001)
    }

    @Test
    fun `day label flags an unfinished day with a logged set as partial data`() = runTest {
        val exerciseId = benchPress()
        val loggedDay = LocalDate.of(2026, 3, 6)
        session(exerciseId, loggedDay, isCompleted = false, weight = 50.0)
        val untouchedDay = LocalDate.of(2026, 3, 7)
        val workoutId = db.workoutDao().insertWorkout(
            PlannedWorkout(scheduledDate = untouchedDay, programId = 1L, dayId = 1L, dayType = "PUSH", isCompleted = false)
        )
        val plannedId = db.workoutDao().insertExercise(
            PlannedExercise(exerciseId = exerciseId, workoutId = workoutId, order = 0, targetSets = 1, targetReps = 5)
        )
        db.workoutDao().insertSetRaw(
            SetInput(plannedExerciseId = plannedId, setNumber = 1, reps = 5, weight = 50.0, isCompleted = false, volume = 0.0, estimated1RM = 0.0)
        )

        val byDate = db.workoutDao().getDayTypesInRange(start, end).associateBy { it.scheduledDate }

        assertEquals(true, byDate.getValue(loggedDay).hasLoggedSets)
        assertEquals(false, byDate.getValue(untouchedDay).hasLoggedSets)
    }

    @Test
    fun `an empty rest row from a weigh-in is not a day label but a trained rest day is`() = runTest {
        val exerciseId = benchPress()
        val weighInDay = LocalDate.of(2026, 3, 5)
        db.workoutDao().insertWorkout(
            PlannedWorkout(scheduledDate = weighInDay, programId = 0L, dayId = 0L, dayType = "REST", isCompleted = false, bodyweightKg = 80.0)
        )
        session(exerciseId, LocalDate.of(2026, 3, 6), isCompleted = false, weight = 50.0)

        val labels = db.workoutDao().getDayTypesInRange(start, end).map { it.scheduledDate }

        assertEquals(listOf(LocalDate.of(2026, 3, 6)), labels)
    }

    @Test
    fun `history before the import cutoff survives without a completed flag`() = runTest {
        val importCutoff = LocalDate.of(2026, 4, 23)
        val exerciseId = benchPress()
        session(exerciseId, LocalDate.of(2026, 3, 10), isCompleted = false, weight = 90.0)

        val sets = dao.getCompletedSetsForPeriod(start, end, importCutoff, today).first()

        assertEquals(1, sets.size)
    }

    @Test
    fun `a weigh-in on an unfinished rest day is still read`() = runTest {
        val date = LocalDate.of(2026, 3, 12)
        db.workoutDao().insertWorkout(
            PlannedWorkout(
                scheduledDate = date,
                programId = 0L,
                dayId = 0L,
                dayType = "REST",
                bodyweightKg = 82.0,
                isCompleted = false
            )
        )

        assertEquals(82.0, dao.getBodyweightOn(date) ?: 0.0, 0.001)
        assertEquals(date, dao.getLatestWeighIn(date)?.scheduledDate)
    }

    @Test
    fun `a completed workout without planned exercises reads null exercise fields`() = runTest {
        db.workoutDao().insertWorkout(
            PlannedWorkout(
                scheduledDate = LocalDate.of(2026, 3, 12),
                programId = 1L,
                dayId = 1L,
                dayType = "PUSH",
                isCompleted = true
            )
        )

        val rows = dao.getWorkoutDataDirect(start, end, cutoff)

        assertEquals(1, rows.size)
        assertNull(rows.single().exerciseId)
        assertNull(rows.single().baseExerciseId)
        assertNull(rows.single().order)
    }

    @Test
    fun `an empty workout next to a filled one exports only the real exercise`() = runTest {
        val exerciseId = benchPress()
        session(exerciseId, LocalDate.of(2026, 3, 10), isCompleted = true, weight = 100.0)
        db.workoutDao().insertWorkout(
            PlannedWorkout(
                scheduledDate = LocalDate.of(2026, 3, 11),
                programId = 1L,
                dayId = 1L,
                dayType = "PUSH",
                isCompleted = true
            )
        )

        val rows = dao.exportWorkoutDataFlow(start, end, cutoff).first()

        assertEquals(2, rows.size)
        val real = rows.single { it.exerciseId != null }
        assertEquals(exerciseId, real.baseExerciseId)
        assertEquals(100.0, real.weight ?: 0.0, 0.001)
    }

    private suspend fun workout(
        programId: Long,
        dayId: Long,
        date: LocalDate,
        isCompleted: Boolean
    ): Long = db.workoutDao().insertWorkout(
        PlannedWorkout(
            scheduledDate = date,
            programId = programId,
            dayId = dayId,
            dayType = "PUSH",
            isCompleted = isCompleted
        )
    )

    @Test
    fun `completed session days come from the program that was trained`() = runTest {
        val program = db.programDao().insertProgram(ProgramTemplate(name = "PPL"))
        val otherProgram = db.programDao().insertProgram(ProgramTemplate(name = "Old"))
        val push = db.programDao().insertDay(
            WorkoutDayTemplate(programId = program, name = "Push", orderIndex = 0)
        )
        val pull = db.programDao().insertDay(
            WorkoutDayTemplate(programId = program, name = "Pull", orderIndex = 1)
        )
        val legs = db.programDao().insertDay(
            WorkoutDayTemplate(programId = otherProgram, name = "Legs", orderIndex = 0)
        )
        workout(program, push, LocalDate.of(2026, 3, 2), isCompleted = true)
        workout(otherProgram, legs, LocalDate.of(2026, 3, 3), isCompleted = true)
        workout(program, pull, LocalDate.of(2026, 3, 4), isCompleted = true)
        workout(program, push, LocalDate.of(2026, 3, 5), isCompleted = false)
        workout(program, push, LocalDate.of(2026, 2, 10), isCompleted = true)

        val days = dao.getCompletedSessionDays(program, LocalDate.of(2026, 3, 1)).first()

        assertEquals(
            listOf(LocalDate.of(2026, 3, 2) to 0, LocalDate.of(2026, 3, 4) to 1),
            days.map { it.scheduledDate to it.orderIndex }
        )
    }

    // R7:LOGIC-014 / R8:LOGIC-003
    @Test
    fun `raw PR sets carry the logged set number`() = runTest {
        val exerciseId = benchPress()
        val workoutId = db.workoutDao().insertWorkout(
            PlannedWorkout(
                scheduledDate = LocalDate.of(2026, 3, 10),
                programId = 1L,
                dayId = 1L,
                dayType = "PUSH",
                isCompleted = true
            )
        )
        val plannedExerciseId = db.workoutDao().insertExercise(
            PlannedExercise(
                exerciseId = exerciseId,
                workoutId = workoutId,
                order = 0,
                targetSets = 2,
                targetReps = 5
            )
        )
        listOf(2 to 90.0, 1 to 100.0).forEach { (number, weight) ->
            db.workoutDao().insertSetRaw(
                SetInput(
                    plannedExerciseId = plannedExerciseId,
                    setNumber = number,
                    reps = 5,
                    rpe = 8f,
                    weight = weight,
                    isCompleted = true,
                    volume = weight * 5,
                    estimated1RM = weight
                )
            )
        }

        val sets = dao.getRawPrSetsForExercises(listOf(exerciseId), cutoff)

        assertEquals(setOf(1, 2), sets.map { it.setNumber }.toSet())
    }

    @Test
    fun `clearBodyweightOn removes weigh-in without deleting completed workout`() = runTest {
        val targetDate = LocalDate.of(2026, 3, 14)
        val otherDate = LocalDate.of(2026, 3, 15)
        val workoutId = db.workoutDao().insertWorkout(
            PlannedWorkout(
                scheduledDate = targetDate,
                programId = 1L,
                dayId = 1L,
                dayType = "PUSH",
                bodyweightKg = 82.4,
                isCompleted = true
            )
        )
        db.workoutDao().insertWorkout(
            PlannedWorkout(
                scheduledDate = otherDate,
                programId = 0L,
                dayId = 0L,
                dayType = "REST",
                bodyweightKg = 82.0,
                isCompleted = false
            )
        )

        dao.clearBodyweightOn(targetDate)

        assertNull(dao.getBodyweightOn(targetDate))
        assertEquals(82.0, dao.getBodyweightOn(otherDate) ?: 0.0, 0.001)
        assertEquals(true, db.workoutDao().getAnyWorkoutForDate(targetDate)?.isCompleted)
        assertEquals(workoutId, db.workoutDao().getAnyWorkoutForDate(targetDate)?.id)
    }
}
