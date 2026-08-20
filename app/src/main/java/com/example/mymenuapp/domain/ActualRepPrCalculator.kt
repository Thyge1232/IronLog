package com.example.mymenuapp.domain

import com.example.mymenuapp.data.local.RawPrSet

object ActualRepPrCalculator {

    /**
     * Finds the actual rep PR for a single exercise according to the specificity hierarchy:
     * 1. 1-rep set with max weight (tie-breaker: newest date)
     * 2. 2-rep set with max weight (tie-breaker: newest date)
     * 3. 3-rep set with max weight (tie-breaker: newest date)
     * 4. Lowest available rep count with max weight (tie-breaker: newest date)
     *
     * Returns null if there are no completed sets with weight > 0 and reps > 0.
     */
    fun calculate(sets: List<RawPrSet>): ActualRepPr? {
        val validSets = sets.filter { it.weight > 0.0 && it.reps > 0 }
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
