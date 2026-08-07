package com.example.mymenuapp.domain

import com.example.mymenuapp.data.repository.WorkoutRepository
import javax.inject.Inject
import kotlin.math.round

class CalculateFatigueWarningUseCase @Inject constructor(
    private val workoutRepository: WorkoutRepository
) {
    sealed class Result {
        data object None : Result()
        data class Warning(val dropPercent: Double) : Result()
        data class Critical(val dropPercent: Double) : Result()
    }

    suspend operator fun invoke(workoutId: Long, exerciseId: Long): Result {
        val pr = workoutRepository.getPersonalRecordForExercise(exerciseId)
            ?: return Result.None // Ingen historik — ingen advarsel

        val sessionMax = workoutRepository.getSessionMaxE1RM(workoutId, exerciseId)
            ?: return Result.None // Ingen gennemførte sæt endnu i sessionen

        if (pr <= 0.0) return Result.None

        // Rounded to 2 decimals once, here, so neither the threshold comparisons nor
        // the value stored in the Result carry float noise (a true 7.0% drop can
        // otherwise compute as 7.0000000000000009 and be misclassified as Critical).
        val dropPercent = round((((pr - sessionMax) / pr) * 100.0) * 100.0) / 100.0

        return when {
            dropPercent > 7.0  -> Result.Critical(dropPercent)
            dropPercent >= 3.0 -> Result.Warning(dropPercent)
            else               -> Result.None
        }
    }
}