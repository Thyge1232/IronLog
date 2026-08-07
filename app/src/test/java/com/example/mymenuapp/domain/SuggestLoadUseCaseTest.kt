package com.example.mymenuapp.domain

import com.example.mymenuapp.data.repository.WorkoutRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

class SuggestLoadUseCaseTest {

    private val repository = mockk<WorkoutRepository>()
    private val useCase = SuggestLoadUseCase(repository)

    @Test
    fun `no personal record on file returns no suggestion`() = runTest {
        coEvery { repository.getPersonalRecordForExercise(1L) } returns null

        val result = useCase(exerciseId = 1L, targetReps = 5, targetRpe = 8f)

        assertNull(result)
    }

    @Test
    fun `a non-positive personal record returns no suggestion`() = runTest {
        coEvery { repository.getPersonalRecordForExercise(1L) } returns 0.0

        val result = useCase(exerciseId = 1L, targetReps = 5, targetRpe = 8f)

        assertNull(result)
    }

    @Test
    fun `default readiness applies no adjustment`() = runTest {
        coEvery { repository.getPersonalRecordForExercise(1L) } returns 100.0
        coEvery { repository.getSessionCountForExerciseSince(1L, any()) } returns 6

        // targetReps=5, targetRpe=8: effectiveReps=7, denom=0.8332, baseWeightRaw=83.32.
        // floored to the nearest 2.5kg increment: 82.5.
        val result = useCase(
            exerciseId = 1L,
            targetReps = 5,
            targetRpe = 8f,
            readinessScore = null,
            incrementKg = 2.5f
        )

        assertEquals(82.5, result!!.baseWeight, 0.001)
        assertEquals(82.5, result.suggestedWeight, 0.001)
        assertEquals(0.0, result.readinessAdjustmentPercent, 0.001)
    }

    @Test
    fun `above-average readiness scales the suggested weight up`() = runTest {
        coEvery { repository.getPersonalRecordForExercise(1L) } returns 100.0
        coEvery { repository.getSessionCountForExerciseSince(1L, any()) } returns 6

        // score=9: adjustmentFactor=(9-7)*0.01=0.02 -> readinessAdjustmentPercent=2.0
        val result = useCase(
            exerciseId = 1L,
            targetReps = 5,
            targetRpe = 8f,
            readinessScore = 9,
            incrementKg = 2.5f
        )

        assertEquals(2.0, result!!.readinessAdjustmentPercent, 0.001)
        assertEquals(true, result.suggestedWeight >= result.baseWeight)
    }

    @Test
    fun `below-average readiness scales the suggested weight down`() = runTest {
        coEvery { repository.getPersonalRecordForExercise(1L) } returns 100.0
        coEvery { repository.getSessionCountForExerciseSince(1L, any()) } returns 6

        // score=3: adjustmentFactor=(3-7)*0.02=-0.08 -> readinessAdjustmentPercent=-8.0
        val result = useCase(
            exerciseId = 1L,
            targetReps = 5,
            targetRpe = 8f,
            readinessScore = 3,
            incrementKg = 2.5f
        )

        assertEquals(-8.0, result!!.readinessAdjustmentPercent, 0.001)
        assertEquals(true, result.suggestedWeight <= result.baseWeight)
    }

    @Test
    fun `confidence tiers follow the recent session count thresholds`() = runTest {
        coEvery { repository.getPersonalRecordForExercise(1L) } returns 100.0

        coEvery { repository.getSessionCountForExerciseSince(1L, any()) } returns 5
        assertEquals(
            SuggestLoadUseCase.Confidence.HIGH,
            useCase(exerciseId = 1L, targetReps = 5, targetRpe = 8f)!!.confidence
        )

        coEvery { repository.getSessionCountForExerciseSince(1L, any()) } returns 2
        assertEquals(
            SuggestLoadUseCase.Confidence.MEDIUM,
            useCase(exerciseId = 1L, targetReps = 5, targetRpe = 8f)!!.confidence
        )

        coEvery { repository.getSessionCountForExerciseSince(1L, any()) } returns 1
        assertEquals(
            SuggestLoadUseCase.Confidence.LOW,
            useCase(exerciseId = 1L, targetReps = 5, targetRpe = 8f)!!.confidence
        )
    }

    @Test
    fun `non-positive targetReps is rejected before touching the repository`() = runTest {
        try {
            useCase(exerciseId = 1L, targetReps = 0, targetRpe = 8f)
            fail("Expected an IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // expected
        }
    }

    @Test
    fun `targetRpe outside 1 to 10 is rejected`() = runTest {
        try {
            useCase(exerciseId = 1L, targetReps = 5, targetRpe = 11f)
            fail("Expected an IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // expected
        }
    }

    @Test
    fun `non-positive incrementKg is rejected`() = runTest {
        try {
            useCase(exerciseId = 1L, targetReps = 5, targetRpe = 8f, incrementKg = 0f)
            fail("Expected an IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // expected
        }
    }
}
