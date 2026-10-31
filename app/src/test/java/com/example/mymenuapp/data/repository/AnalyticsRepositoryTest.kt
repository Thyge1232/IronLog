package com.example.mymenuapp.data.repository

import androidx.room.withTransaction
import com.example.mymenuapp.data.local.AnalyticsDao
import com.example.mymenuapp.data.local.AppDatabase
import com.example.mymenuapp.data.local.SetForMuscleStats
import com.example.mymenuapp.data.local.WorkoutDao
import com.example.mymenuapp.data.models.DayLabel
import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.data.models.PlannedWorkout
import com.example.mymenuapp.domain.OneRMCalculator
import com.example.mymenuapp.domain.TimeSource
import com.example.mymenuapp.testutil.workoutJoinRow
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class AnalyticsRepositoryTest {

    private val analyticsDao = mockk<AnalyticsDao>()
    private val workoutDao = mockk<WorkoutDao>(relaxed = true)
    private val db = mockk<AppDatabase>(relaxed = true)
    private val testDispatcher = UnconfinedTestDispatcher()
    private val today = LocalDate.of(2026, 10, 29)
    private val timeSource = object : TimeSource {
        override fun elapsedRealtimeMs(): Long = 0L
        override fun wallClockMs(): Long =
            today.atTime(12, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
    private val repository = AnalyticsRepository(analyticsDao, workoutDao, db, testDispatcher, timeSource)

    @Before
    fun stubRoomTransactions() {
        // db.withTransaction is a Room extension, not a virtual method: mocking db alone does
        // not intercept it. The stub runs the block, so a missing transaction stays detectable.
        mockkStatic("androidx.room.RoomDatabaseKt")
        coEvery { db.withTransaction<Any?>(any()) } coAnswers {
            secondArg<suspend () -> Any?>().invoke()
        }
    }

    @After
    fun unstubRoomTransactions() {
        unmockkStatic("androidx.room.RoomDatabaseKt")
    }

    @Test
    fun `day labels in one range keep planned and completed status`() = runTest {
        val start = LocalDate.of(2026, 10, 20)
        val end = LocalDate.of(2026, 10, 22)
        val plannedDate = LocalDate.of(2026, 10, 21)
        val completedDate = LocalDate.of(2026, 10, 20)
        coEvery { workoutDao.getDayTypesInRange(start, end) } returns listOf(
            WorkoutDao.DayTypeStatusEntry(plannedDate, "Upper 3 - Speed", isCompleted = false),
            WorkoutDao.DayTypeStatusEntry(completedDate, "Lower 1", isCompleted = true)
        )

        val labels = repository.getDayLabelsInRange(start, end)

        assertEquals("Upper 3 - Speed", labels.getValue(plannedDate).dayType)
        assertFalse(labels.getValue(plannedDate).isCompleted)
        assertTrue(labels.getValue(completedDate).isCompleted)
    }

    @Test
    fun `completed row wins when two planned workouts share a date`() = runTest {
        val date = LocalDate.of(2026, 10, 21)
        coEvery { workoutDao.getDayTypesInRange(date, date) } returns listOf(
            WorkoutDao.DayTypeStatusEntry(date, "Lower 1", isCompleted = true),
            WorkoutDao.DayTypeStatusEntry(date, "Upper 3 - Speed", isCompleted = false)
        )

        val labels = repository.getDayLabelsInRange(date, date)

        assertEquals(DayLabel("Lower 1", isCompleted = true), labels.getValue(date))
    }

    @Test
    fun `logged-set flag reaches the day label`() = runTest {
        val date = LocalDate.of(2026, 10, 21)
        coEvery { workoutDao.getDayTypesInRange(date, date) } returns listOf(
            WorkoutDao.DayTypeStatusEntry(date, "Upper 3 - Speed", isCompleted = false, hasLoggedSets = true)
        )

        assertTrue(repository.getDayLabelsInRange(date, date).getValue(date).hasLoggedSets)
    }

    // ── getActualPR ─────────────────────────────────────────────────

    @Test
    fun `a rep count logged at several RPEs contributes its best e1RM, not its first row`() = runTest {
        // getRepMaxCandidates groups by reps AND rpe now, so one rep count can return several
        // rows. The old `find` took whichever came first.
        coEvery { analyticsDao.getRepMaxCandidates(1L, IMPORT_CUTOFF) } returns listOf(
            AnalyticsDao.RepMaxCandidate(reps = 3, maxWeight = 80.0, rpe = null, maxE1RM = 0.0),
            AnalyticsDao.RepMaxCandidate(reps = 3, maxWeight = 94.44, rpe = null, maxE1RM = 0.0)
        )

        assertEquals(106.256, repository.getActualPR(1L)!!, 0.001)
    }

    @Test
    fun `the heaviest single wins across RPE variants of one rep`() = runTest {
        coEvery { analyticsDao.getRepMaxCandidates(1L, IMPORT_CUTOFF) } returns listOf(
            AnalyticsDao.RepMaxCandidate(reps = 1, maxWeight = 140.0, rpe = 8f, maxE1RM = 0.0),
            AnalyticsDao.RepMaxCandidate(reps = 1, maxWeight = 150.0, rpe = 10f, maxE1RM = 0.0)
        )

        assertEquals(150.0, repository.getActualPR(1L)!!, 0.0)
    }

    @Test
    fun `no rep-max candidates returns null`() = runTest {
        coEvery { analyticsDao.getRepMaxCandidates(1L, IMPORT_CUTOFF) } returns emptyList()

        assertNull(repository.getActualPR(1L))
    }

    @Test
    fun `a true 1-rep-max candidate with real weight is used directly, not the e1RM formula`() = runTest {
        coEvery { analyticsDao.getRepMaxCandidates(1L, IMPORT_CUTOFF) } returns listOf(
            AnalyticsDao.RepMaxCandidate(reps = 1, maxWeight = 150.0, rpe = 9.5f, maxE1RM = 0.0)
        )

        assertEquals(150.0, repository.getActualPR(1L)!!, 0.0)
    }

    @Test
    fun `a 1-rep candidate with no real weight falls through to the e1RM calculation`() = runTest {
        coEvery { analyticsDao.getRepMaxCandidates(1L, IMPORT_CUTOFF) } returns listOf(
            AnalyticsDao.RepMaxCandidate(reps = 1, maxWeight = 0.0, rpe = null, maxE1RM = 0.0),
            // 94.44kg @ 3 reps, no RPE -> RPE-8 default gives 5 effective reps; e1RM == 106.256.
            AnalyticsDao.RepMaxCandidate(reps = 3, maxWeight = 94.44, rpe = null, maxE1RM = 0.0)
        )

        assertEquals(106.256, repository.getActualPR(1L)!!, 0.001)
    }

    @Test
    fun `the best e1RM among 2-to-5 rep candidates wins`() = runTest {
        coEvery { analyticsDao.getRepMaxCandidates(1L, IMPORT_CUTOFF) } returns listOf(
            AnalyticsDao.RepMaxCandidate(reps = 2, maxWeight = 50.0, rpe = null, maxE1RM = 0.0),  // 54.55
            AnalyticsDao.RepMaxCandidate(reps = 5, maxWeight = 88.88, rpe = null, maxE1RM = 0.0)  // -> 106.673
        )

        assertEquals(106.673, repository.getActualPR(1L)!!, 0.001)
    }

    @Test
    fun `an eight-rep set counts towards the PR, because the ceiling is twelve`() = runTest {
        // R2: the window was 2..5, which made this a fourth definition of "PR" on one screen —
        // Recent PRs counted 1..12, the curve counted anything. A set at eight reps is inside the
        // range the app calls reliable, so it is a PR candidate like any other.
        coEvery { analyticsDao.getRepMaxCandidates(1L, IMPORT_CUTOFF) } returns listOf(
            AnalyticsDao.RepMaxCandidate(reps = 8, maxWeight = 80.0, rpe = null, maxE1RM = 0.0)
        )

        assertEquals(
            OneRMCalculator.estimate1RM(80.0, 8, null),
            repository.getActualPR(1L)!!,
            0.001
        )
    }

    @Test
    fun `no set inside the ceiling means no PR, not the stored column`() = runTest {
        // R2's guard: the stub is deliberately generous, so reinstating the stored-column
        // fallback fails this test.
        coEvery { analyticsDao.getRepMaxCandidates(1L, IMPORT_CUTOFF) } returns listOf(
            AnalyticsDao.RepMaxCandidate(reps = 15, maxWeight = 80.0, rpe = null, maxE1RM = 0.0)
        )

        assertNull(repository.getActualPR(1L))
    }

    @Test
    fun `logBodyweight updates existing workout when found`() = runTest {
        val testDate = LocalDate.of(2026, 8, 28)
        val existingWorkout = PlannedWorkout(
            id = 42L,
            scheduledDate = testDate,
            programId = 1L,
            dayId = 2L,
            dayType = "LEGS",
            isCompleted = false
        )
        coEvery { workoutDao.getAnyWorkoutForDate(testDate) } returns existingWorkout

        repository.logBodyweight(testDate, 82.5)

        coVerify(exactly = 1) { workoutDao.updateBodyweight(42L, 82.5) }
        coVerify(exactly = 0) { workoutDao.insertWorkout(any()) }
    }

    @Test
    fun `logBodyweight inserts rest workout when no workout exists for date`() = runTest {
        val testDate = LocalDate.of(2026, 8, 28)
        coEvery { workoutDao.getAnyWorkoutForDate(testDate) } returns null
        val workoutSlot = slot<PlannedWorkout>()
        coEvery { workoutDao.insertWorkout(capture(workoutSlot)) } returns 99L

        repository.logBodyweight(testDate, 79.2)

        coVerify(exactly = 1) { workoutDao.insertWorkout(any()) }
        coVerify(exactly = 0) { workoutDao.updateBodyweight(any(), any()) }

        val inserted = workoutSlot.captured
        assertEquals(testDate, inserted.scheduledDate)
        assertEquals(79.2, inserted.bodyweightKg ?: 0.0, 0.001)
        assertFalse(inserted.isCompleted)
        assertEquals("REST", inserted.dayType)
    }

    @Test
    fun `a weigh-in lookup and its update run inside one transaction`() = runTest {
        val testDate = LocalDate.of(2026, 8, 28)
        val transaction = slot<suspend () -> Any?>()
        // The transaction is captured, not run: DAO work done outside it happens before the block.
        coEvery { db.withTransaction<Any?>(capture(transaction)) } returns Unit
        coEvery { workoutDao.getAnyWorkoutForDate(testDate) } returns PlannedWorkout(
            id = 42L,
            scheduledDate = testDate,
            programId = 1L,
            dayId = 2L,
            dayType = "LEGS",
            isCompleted = true
        )

        repository.logBodyweight(testDate, 84.0)

        coVerify(exactly = 1) { db.withTransaction<Any?>(any()) }
        coVerify(exactly = 0) { workoutDao.getAnyWorkoutForDate(any()) }
        coVerify(exactly = 0) { workoutDao.updateBodyweight(any(), any()) }

        transaction.captured.invoke()

        coVerify(exactly = 1) { workoutDao.getAnyWorkoutForDate(testDate) }
        coVerify(exactly = 1) { workoutDao.updateBodyweight(42L, 84.0) }
    }

    @Test
    fun `a weigh-in without a workout inserts inside the same transaction`() = runTest {
        val testDate = LocalDate.of(2026, 8, 29)
        val transaction = slot<suspend () -> Any?>()
        coEvery { db.withTransaction<Any?>(capture(transaction)) } returns Unit
        coEvery { workoutDao.getAnyWorkoutForDate(testDate) } returns null

        repository.logBodyweight(testDate, 80.4)

        coVerify(exactly = 1) { db.withTransaction<Any?>(any()) }
        coVerify(exactly = 0) { workoutDao.getAnyWorkoutForDate(any()) }
        coVerify(exactly = 0) { workoutDao.insertWorkout(any()) }

        transaction.captured.invoke()

        coVerify(exactly = 1) { workoutDao.getAnyWorkoutForDate(testDate) }
        coVerify(exactly = 1) { workoutDao.insertWorkout(any()) }
    }

    @Test
    fun `a weigh-in on a future date is not written`() = runTest {
        val future = today.plusDays(1)

        repository.logBodyweight(future, 80.0)

        coVerify(exactly = 0) { db.withTransaction<Any?>(any()) }
        coVerify(exactly = 0) { workoutDao.getAnyWorkoutForDate(any()) }
        coVerify(exactly = 0) { workoutDao.updateBodyweight(any(), any()) }
        coVerify(exactly = 0) { workoutDao.insertWorkout(any()) }
    }

    // ── LEFT JOIN uden planlagt øvelse ───────────────────────────────

    @Test
    fun `a completed workout without planned exercises adds no exercise`() = runTest {
        val start = LocalDate.of(2026, 3, 1)
        val end = LocalDate.of(2026, 3, 31)
        coEvery { analyticsDao.getWorkoutDataDirect(any(), any(), any()) } returns listOf(
            workoutJoinRow(workoutId = 7L, date = LocalDate.of(2026, 3, 10))
        )

        val workouts = repository.getCompletedWorkoutsAggregated(start, end)

        assertEquals(1, workouts.size)
        assertTrue(workouts.single().exercises.isEmpty())
    }

    @Test
    fun `an empty workout next to a real one keeps the real exercise`() = runTest {
        val start = LocalDate.of(2026, 3, 1)
        val end = LocalDate.of(2026, 3, 31)
        coEvery { analyticsDao.getWorkoutDataDirect(any(), any(), any()) } returns listOf(
            workoutJoinRow(workoutId = 7L, date = LocalDate.of(2026, 3, 10)),
            workoutJoinRow(
                workoutId = 8L,
                date = LocalDate.of(2026, 3, 11),
                exerciseId = 21L,
                baseExerciseId = 3L
            )
        )

        val workouts = repository.getCompletedWorkoutsAggregated(start, end)
        val exercises = workouts.flatMap { it.exercises }

        assertEquals(2, workouts.size)
        assertEquals(1, exercises.size)
        assertEquals(21L, exercises.single().exercise.id)
        assertEquals(3L, exercises.single().exercise.exerciseId)
    }

    // ── IL-136: IN-lists are chunked ──

    @Test
    fun `raw PR sets are fetched in chunks of at most 900 ids`() = runTest {
        val ids = (1L..2000L).toList()
        coEvery { analyticsDao.getRawPrSetsForExercises(any(), any()) } returns emptyList()

        repository.getRawPrSetsForExercises(ids)

        coVerify(exactly = 1) { analyticsDao.getRawPrSetsForExercises(ids.subList(0, 900), IMPORT_CUTOFF) }
        coVerify(exactly = 1) { analyticsDao.getRawPrSetsForExercises(ids.subList(900, 1800), IMPORT_CUTOFF) }
        coVerify(exactly = 1) { analyticsDao.getRawPrSetsForExercises(ids.subList(1800, 2000), IMPORT_CUTOFF) }
    }

    // ── getMuscleVolume ──────────────────────────────────────────────

    @Test
    fun `hard sets count only rows that pass the HardSetConstants gate`() = runTest {
        val weekStart = LocalDate.of(2026, 10, 19)
        val weekEnd = weekStart.plusDays(6)
        every {
            analyticsDao.getCompletedSetsForPeriod(weekStart, weekEnd, IMPORT_CUTOFF, today)
        } returns flowOf(
            listOf(
            SetForMuscleStats(
                exerciseId = 1L,
                primaryMuscles = listOf(MuscleGroup.CHEST),
                volume = 800.0,
                estimated1RM = 112.5,
                rpe = 8f,
                isAutoGenerated = false
            ),
            SetForMuscleStats(
                exerciseId = 1L,
                primaryMuscles = listOf(MuscleGroup.CHEST),
                volume = 600.0,
                estimated1RM = 100.0,
                rpe = 6f,
                isAutoGenerated = false
            )
            )
        )

        val stats = repository.getMuscleVolume(weekStart).first().single()

        assertEquals(2, stats.totalSets)
        assertEquals(1, stats.hardSets)
    }

    // K3:DATA-10
    @Test
    fun `a legacy strategy row sets the sample target rpe`() = runTest {
        val date = LocalDate.of(2026, 10, 20)
        every {
            analyticsDao.getRpeAdherenceRows(date, date, any())
        } returns flowOf(
            listOf(
                AnalyticsDao.RpeAdherenceRow(
                    scheduledDate = date,
                    setNumber = 1,
                    rpe = 8.0f,
                    targetRpe = 9.0f,
                    progressionStrategyJson = """{"targetRpe":7.0,"targetReps":5}"""
                )
            )
        )

        val sample = repository.getRpeSamples(date, date).first().single()

        assertEquals(7.0f, sample.targetRpe, 0.001f)
    }

    @Test
    fun `warmup sets are excluded from hard sets in getMuscleVolume`() = runTest {
        val weekStart = LocalDate.of(2026, 10, 19)
        val weekEnd = weekStart.plusDays(6)
        every {
            analyticsDao.getCompletedSetsForPeriod(weekStart, weekEnd, IMPORT_CUTOFF, today)
        } returns flowOf(
            listOf(
                SetForMuscleStats(
                    exerciseId = 1L,
                    primaryMuscles = listOf(MuscleGroup.CHEST),
                    volume = 1000.0,
                    estimated1RM = 115.0,
                    rpe = 8f,
                    isAutoGenerated = false,
                    weight = 100.0
                ),
                SetForMuscleStats(
                    exerciseId = 1L,
                    primaryMuscles = listOf(MuscleGroup.CHEST),
                    volume = 300.0,
                    estimated1RM = 40.0,
                    rpe = 8f,
                    isAutoGenerated = false,
                    weight = 30.0 // warmup: 30 < 100 * 0.4
                )
            )
        )

        val stats = repository.getMuscleVolume(weekStart).first().single()

        assertEquals(2, stats.totalSets)
        assertEquals(1, stats.hardSets)
    }

    @Test
    fun `warmup sets are excluded from getExtended1RMTrendData`() = runTest {
        val date = LocalDate.of(2026, 10, 20)
        coEvery {
            analyticsDao.getExtended1RMCandidates(listOf(1L), date, date, any(), any())
        } returns listOf(
            AnalyticsDao.ExerciseDateCandidate(
                workoutId = 10L,
                date = date,
                exerciseId = 1L,
                reps = 5,
                rpe = 8f,
                maxWeight = 100.0,
                bodyweightKg = null
            ),
            AnalyticsDao.ExerciseDateCandidate(
                workoutId = 10L,
                date = date,
                exerciseId = 1L,
                reps = 10,
                rpe = 8f,
                maxWeight = 30.0, // warmup
                bodyweightKg = null
            )
        )

        val result = repository.getExtended1RMTrendData(setOf(1L), date, date)
        val points = result[1L]
        assertTrue(points != null && points.isNotEmpty())
        assertEquals(date, points!!.single().first)
        assertEquals(OneRMCalculator.estimate1RM(100.0, 5, 8f), points.single().second, 0.001)
    }
}
