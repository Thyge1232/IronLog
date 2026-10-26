package com.example.mymenuapp.domain

import com.example.mymenuapp.data.local.RawPrSet

object ActualRepPrCalculator {

    /** Laveste rep-tal vinder, derefter tungeste vægt; kun 1–12 reps kvalificerer. */
    fun calculate(sets: List<RawPrSet>): ActualRepPr? {
        val validSets = sets.filter { it.weight > 0.0 && it.reps in 1..12 }
        if (validSets.isEmpty()) return null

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
