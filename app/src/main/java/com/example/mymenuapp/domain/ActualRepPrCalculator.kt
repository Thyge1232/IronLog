package com.example.mymenuapp.domain

import com.example.mymenuapp.data.local.RawPrSet

object ActualRepPrCalculator {

    /** Laveste rep-tal vinder, derefter tungeste vægt; kun sæt inden for den fælles gyldighedsregel. */
    fun calculate(sets: List<RawPrSet>): ActualRepPr? {
        val reliable = sets.filter { OneRMCalculator.isReliableSet(it.weight, it.reps) }
        if (reliable.isEmpty()) return null
        // Warm-ups first: a light single must not outrank the working sets (R5:LOGIC-015).
        val heaviest = reliable.maxOf { it.weight }
        val validSets = reliable.filterNot { HardSetConstants.isWarmup(it.weight, heaviest) }

        val minReps = validSets.minOf { it.reps }
        val candidateSets = validSets.filter { it.reps == minReps }
        val bestSet = candidateSets.maxWithOrNull(
            compareBy<RawPrSet> { it.weight }.thenBy { it.date }
        ) ?: return null

        return ActualRepPr(
            exerciseId = bestSet.exerciseId,
            exerciseName = bestSet.exerciseName,
            weightKg = bestSet.weight,
            reps = bestSet.reps,
            rpe = bestSet.rpe,
            date = bestSet.date
        )
    }

    /**
     * Calculates the PR for each exercise present in [sets].
     */
    fun calculateAll(sets: List<RawPrSet>): List<ActualRepPr> {
        return sets.groupBy { it.exerciseId }
            .values
            .mapNotNull { calculate(it) }
    }
}
