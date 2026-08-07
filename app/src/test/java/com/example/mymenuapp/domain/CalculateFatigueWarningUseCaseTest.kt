package com.example.mymenuapp.domain

import com.example.mymenuapp.data.repository.WorkoutRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class CalculateFatigueWarningUseCaseTest {

    private val repository = mockk<WorkoutRepository>()
    private val useCase = CalculateFatigueWarningUseCase(repository)

    @Test
    fun `no personal record yields no warning`() = runTest {
        coEvery { repository.getPersonalRecordForExercise(1L) } returns null

        val result = useCase(workoutId = 1L, exerciseId = 1L)

        assertEquals(CalculateFatigueWarningUseCase.Result.None, result)
    }

    @Test
    fun `no completed sets yet this session yields no warning`() = runTest {
        coEvery { repository.getPersonalRecordForExercise(1L) } returns 100.0
        coEvery { repository.getSessionMaxE1RM(1L, 1L) } returns null

        val result = useCase(workoutId = 1L, exerciseId = 1L)

        assertEquals(CalculateFatigueWarningUseCase.Result.None, result)
    }

    @Test
    fun `a drop under 3 percent is not flagged`() = runTest {
        coEvery { repository.getPersonalRecordForExercise(1L) } returns 100.0
        coEvery { repository.getSessionMaxE1RM(1L, 1L) } returns 98.0 // 2% drop

        val result = useCase(workoutId = 1L, exerciseId = 1L)

        assertEquals(CalculateFatigueWarningUseCase.Result.None, result)
    }

    @Test
    fun `a drop of exactly 3 percent is the warning boundary, inclusive`() = runTest {
        coEvery { repository.getPersonalRecordForExercise(1L) } returns 100.0
        coEvery { repository.getSessionMaxE1RM(1L, 1L) } returns 97.0 // exactly 3% drop

        val result = useCase(workoutId = 1L, exerciseId = 1L)

        assertEquals(CalculateFatigueWarningUseCase.Result.Warning(3.0), result)
    }

    @Test
    fun `a drop of exactly 7 percent is still a warning, not critical`() = runTest {
        coEvery { repository.getPersonalRecordForExercise(1L) } returns 100.0
        coEvery { repository.getSessionMaxE1RM(1L, 1L) } returns 93.0 // exactly 7% drop

        val result = useCase(workoutId = 1L, exerciseId = 1L)

        assertEquals(CalculateFatigueWarningUseCase.Result.Warning(7.0), result)
    }

    @Test
    fun `a drop over 7 percent is critical`() = runTest {
        coEvery { repository.getPersonalRecordForExercise(1L) } returns 100.0
        coEvery { repository.getSessionMaxE1RM(1L, 1L) } returns 90.0 // 10% drop

        val result = useCase(workoutId = 1L, exerciseId = 1L)

        assertEquals(CalculateFatigueWarningUseCase.Result.Critical(10.0), result)
    }
}
