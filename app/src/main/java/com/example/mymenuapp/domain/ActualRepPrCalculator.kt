package com.example.mymenuapp.domain

import com.example.mymenuapp.data.local.RawPrSet

object ActualRepPrCalculator {

    /** Laveste rep-tal vinder, derefter tungeste vægt; kun sæt inden for den fælles gyldighedsregel. */
    fun calculate(sets: List<RawPrSet>): ActualRepPr? {
        val reliable = sets.filter { OneRMCalculator.isReliableSet(it.weight, it.reps) }
        if (reliable.isEmpty()) return null
        val dayMaxByDate = reliable.groupBy { it.exerciseId to it.date }
            .mapValues { (_, daySets) -> daySets.maxOf { it.weight } }
        val validSets = reliable.filterNot { set ->
            val dayMax = dayMaxByDate[set.exerciseId to set.date] ?: set.weight
            HardSetConstants.isWarmup(set.weight, dayMax)
        }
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

    /** #137: rep-rekord = intet sæt med mindst lige så mange reps var tungere, eller lige så tungt før; kræver historik før (#86g). */
    fun isRepPr(top: ActualRepPr, history: List<RawPrSet>): Boolean {
        val own = history.filter { it.exerciseId == top.exerciseId }
        if (own.none { it.date.isBefore(top.date) }) return false
        return own.none { s ->
            s.reps >= top.reps &&
                (s.weight > top.weightKg || (s.weight == top.weightKg && s.date.isBefore(top.date)))
        }
    }
}
