package com.example.mymenuapp.domain

import com.example.mymenuapp.data.local.RawPrSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ActualRepPrCalculatorTest {

    private val jan1 = LocalDate.of(2026, 1, 1)
    private val feb1 = LocalDate.of(2026, 2, 1)
    private val mar1 = LocalDate.of(2026, 3, 1)

    @Test
    fun `1-rep set is prioritized over heavier multi-rep sets`() {
        val sets = listOf(
            RawPrSet(exerciseId = 1L, exerciseName = "Bench Press", weight = 140.0, reps = 1, rpe = 9.5f, date = jan1),
            RawPrSet(exerciseId = 1L, exerciseName = "Bench Press", weight = 150.0, reps = 3, rpe = 9.0f, date = feb1),
            RawPrSet(exerciseId = 1L, exerciseName = "Bench Press", weight = 160.0, reps = 5, rpe = 10.0f, date = mar1)
        )

        val pr = ActualRepPrCalculator.calculate(sets)

        assertNotNull(pr)
        assertEquals(140.0, pr!!.weightKg, 0.001)
        assertEquals(1, pr.reps)
        assertEquals(jan1, pr.date)
        assertEquals(9.5f, pr.rpe)
    }

    @Test
    fun `when no 1-rep sets exist heaviest 2-rep set is selected`() {
        val sets = listOf(
            RawPrSet(exerciseId = 1L, exerciseName = "Squat", weight = 160.0, reps = 2, rpe = 9.0f, date = jan1),
            RawPrSet(exerciseId = 1L, exerciseName = "Squat", weight = 170.0, reps = 2, rpe = 9.5f, date = feb1),
            RawPrSet(exerciseId = 1L, exerciseName = "Squat", weight = 180.0, reps = 3, rpe = 10.0f, date = mar1)
        )

        val pr = ActualRepPrCalculator.calculate(sets)

        assertNotNull(pr)
        assertEquals(170.0, pr!!.weightKg, 0.001)
        assertEquals(2, pr.reps)
        assertEquals(feb1, pr.date)
    }

    @Test
    fun `when no 1 or 2 rep sets exist heaviest 3-rep set is selected`() {
        val sets = listOf(
            RawPrSet(exerciseId = 1L, exerciseName = "Deadlift", weight = 200.0, reps = 3, rpe = 8.5f, date = jan1),
            RawPrSet(exerciseId = 1L, exerciseName = "Deadlift", weight = 210.0, reps = 3, rpe = 9.0f, date = feb1),
            RawPrSet(exerciseId = 1L, exerciseName = "Deadlift", weight = 220.0, reps = 5, rpe = 10.0f, date = mar1)
        )

        val pr = ActualRepPrCalculator.calculate(sets)

        assertNotNull(pr)
        assertEquals(210.0, pr!!.weightKg, 0.001)
        assertEquals(3, pr.reps)
        assertEquals(feb1, pr.date)
    }

    @Test
    fun `when only higher rep sets exist lowest rep count with heaviest weight is selected`() {
        val sets = listOf(
            RawPrSet(exerciseId = 1L, exerciseName = "Overhead Press", weight = 60.0, reps = 8, rpe = 8.0f, date = jan1),
            RawPrSet(exerciseId = 1L, exerciseName = "Overhead Press", weight = 65.0, reps = 8, rpe = 9.0f, date = feb1),
            RawPrSet(exerciseId = 1L, exerciseName = "Overhead Press", weight = 70.0, reps = 10, rpe = 10.0f, date = mar1)
        )

        val pr = ActualRepPrCalculator.calculate(sets)

        assertNotNull(pr)
        assertEquals(65.0, pr!!.weightKg, 0.001)
        assertEquals(8, pr.reps)
        assertEquals(feb1, pr.date)
    }

    @Test
    fun `a heavier 15-rep set does not change the PR`() {
        val sets = listOf(
            RawPrSet(exerciseId = 1L, exerciseName = "Bench Press", weight = 100.0, reps = 12, rpe = 9.0f, date = jan1),
            RawPrSet(exerciseId = 1L, exerciseName = "Bench Press", weight = 150.0, reps = 15, rpe = 10.0f, date = mar1)
        )

        val pr = ActualRepPrCalculator.calculate(sets)

        assertNotNull(pr)
        assertEquals(100.0, pr!!.weightKg, 0.001)
        assertEquals(12, pr.reps)
    }

    @Test
    fun `sets above twelve reps do not qualify as a PR`() {
        val sets = listOf(
            RawPrSet(exerciseId = 1L, exerciseName = "Bench Press", weight = 150.0, reps = 15, rpe = 10.0f, date = mar1),
            RawPrSet(exerciseId = 1L, exerciseName = "Bench Press", weight = 140.0, reps = 13, rpe = 9.5f, date = feb1)
        )

        assertNull(ActualRepPrCalculator.calculate(sets))
    }

    @Test
    fun `tie in weight and reps chooses the newest date`() {
        val sets = listOf(
            RawPrSet(exerciseId = 1L, exerciseName = "Bench Press", weight = 100.0, reps = 1, rpe = 8.0f, date = jan1),
            RawPrSet(exerciseId = 1L, exerciseName = "Bench Press", weight = 100.0, reps = 1, rpe = 7.5f, date = mar1),
            RawPrSet(exerciseId = 1L, exerciseName = "Bench Press", weight = 100.0, reps = 1, rpe = 8.5f, date = feb1)
        )

        val pr = ActualRepPrCalculator.calculate(sets)

        assertNotNull(pr)
        assertEquals(100.0, pr!!.weightKg, 0.001)
        assertEquals(1, pr.reps)
        assertEquals(mar1, pr.date)
        assertEquals(7.5f, pr.rpe)
    }

    @Test
    fun `sets with zero or negative weight or reps are ignored`() {
        val sets = listOf(
            RawPrSet(exerciseId = 1L, exerciseName = "Bench Press", weight = 0.0, reps = 1, rpe = 8.0f, date = mar1),
            RawPrSet(exerciseId = 1L, exerciseName = "Bench Press", weight = -50.0, reps = 1, rpe = 8.0f, date = feb1),
            RawPrSet(exerciseId = 1L, exerciseName = "Bench Press", weight = 100.0, reps = 0, rpe = 8.0f, date = jan1),
            RawPrSet(exerciseId = 1L, exerciseName = "Bench Press", weight = 90.0, reps = 5, rpe = 8.0f, date = jan1)
        )

        val pr = ActualRepPrCalculator.calculate(sets)

        assertNotNull(pr)
        assertEquals(90.0, pr!!.weightKg, 0.001)
        assertEquals(5, pr.reps)
    }

    @Test
    fun `empty set list returns null`() {
        assertNull(ActualRepPrCalculator.calculate(emptyList()))
    }

    @Test
    fun `calculateAll returns PRs grouped for each exercise`() {
        val sets = listOf(
            RawPrSet(exerciseId = 1L, exerciseName = "Squat", weight = 180.0, reps = 1, rpe = 9.0f, date = jan1),
            RawPrSet(exerciseId = 1L, exerciseName = "Squat", weight = 170.0, reps = 1, rpe = 8.5f, date = feb1),
            RawPrSet(exerciseId = 2L, exerciseName = "Bench Press", weight = 130.0, reps = 2, rpe = 9.0f, date = feb1),
            RawPrSet(exerciseId = 2L, exerciseName = "Bench Press", weight = 140.0, reps = 3, rpe = 10.0f, date = mar1)
        )

        val prs = ActualRepPrCalculator.calculateAll(sets)

        assertEquals(2, prs.size)
        val squatPr = prs.first { it.exerciseId == 1L }
        assertEquals(180.0, squatPr.weightKg, 0.001)
        assertEquals(1, squatPr.reps)

        val benchPr = prs.first { it.exerciseId == 2L }
        assertEquals(130.0, benchPr.weightKg, 0.001)
        assertEquals(2, benchPr.reps)
    }


    @Test
    fun `a light warm-up single does not outrank the working sets`() {
        val sets = listOf(
            RawPrSet(exerciseId = 1L, exerciseName = "Squat", weight = 40.0, reps = 1, rpe = 3.0f, date = feb1),
            RawPrSet(exerciseId = 1L, exerciseName = "Squat", weight = 120.0, reps = 5, rpe = 8.0f, date = feb1)
        )

        val pr = ActualRepPrCalculator.calculate(sets)

        assertEquals(120.0, pr!!.weightKg, 0.001)
        assertEquals(5, pr.reps)
    }

    @Test
    fun `a set at exactly 40 percent of the heaviest is still work`() {
        val sets = listOf(
            RawPrSet(exerciseId = 1L, exerciseName = "Squat", weight = 48.0, reps = 1, rpe = 6.0f, date = feb1),
            RawPrSet(exerciseId = 1L, exerciseName = "Squat", weight = 120.0, reps = 5, rpe = 8.0f, date = feb1)
        )

        assertEquals(1, ActualRepPrCalculator.calculate(sets)!!.reps)
    }

    @Test
    fun `a lighter session is not filtered out by a heavier session on another day`() {
        val sets = listOf(
            RawPrSet(exerciseId = 1L, exerciseName = "Squat", weight = 55.0, reps = 3, rpe = 8.0f, date = jan1),
            RawPrSet(exerciseId = 1L, exerciseName = "Squat", weight = 150.0, reps = 5, rpe = 9.0f, date = feb1)
        )

        val pr = ActualRepPrCalculator.calculate(sets)

        assertEquals(3, pr!!.reps)
        assertEquals(55.0, pr.weightKg, 0.001)
    }
}
