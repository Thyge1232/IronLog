package com.example.mymenuapp.domain

import com.example.mymenuapp.data.repository.WorkoutRepository
import javax.inject.Inject

// FASE 2.2: Sammenligner sessionens højeste e1RM med historisk PR.
// Returnerer FatigueWarning som UI bruger til border-farve på WorkoutUnifiedScreen.
//
// Grænseværdier (fra arkitekturdokument):
//   3–7% fald  → WARNING  (orange border)
//   >7% fald   → CRITICAL (rød border + advarselstekst)
//   <3% fald   → NONE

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

        val dropPercent = ((pr - sessionMax) / pr) * 100.0

        return when {
            dropPercent > 7.0  -> Result.Critical(dropPercent)
            dropPercent >= 3.0 -> Result.Warning(dropPercent)
            else               -> Result.None
        }
    }
}