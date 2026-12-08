package com.example.mymenuapp.domain

import com.example.mymenuapp.data.local.RawPrSet
import java.time.LocalDate

object ActualRepPrCalculator {

    /** Laveste rep-tal vinder, derefter tungeste vægt; kun sæt inden for den fælles gyldighedsregel. */
    fun calculate(sets: List<RawPrSet>): ActualRepPr? {
        if (sets.isEmpty()) return null
        val dayMaxByKey = HashMap<Pair<Long, LocalDate>, Double>()
        for (set in sets) {
            if (!OneRMCalculator.isReliableSet(set.weight, set.reps)) continue
            val key = set.exerciseId to set.date
            val prev = dayMaxByKey[key]
            if (prev == null || set.weight > prev) {
                dayMaxByKey[key] = set.weight
            }
        }
        if (dayMaxByKey.isEmpty()) return null

        var bestSet: RawPrSet? = null
        for (set in sets) {
            if (!OneRMCalculator.isReliableSet(set.weight, set.reps)) continue
            val dayMax = dayMaxByKey[set.exerciseId to set.date] ?: set.weight
            if (HardSetConstants.isWarmup(set.weight, dayMax)) continue
            val current = bestSet
            if (current == null ||
                set.reps < current.reps ||
                (set.reps == current.reps && (
                    set.weight > current.weight ||
                        (set.weight == current.weight && set.date > current.date)
                    ))
            ) {
                bestSet = set
            }
        }
        val winner = bestSet ?: return null
        return ActualRepPr(
            exerciseId = winner.exerciseId,
            exerciseName = winner.exerciseName,
            weightKg = winner.weight,
            reps = winner.reps,
            rpe = winner.rpe,
            date = winner.date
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
        var hasPrior = false
        for (s in history) {
            if (s.exerciseId != top.exerciseId) continue
            if (s.date.isBefore(top.date)) hasPrior = true
            if (s.reps >= top.reps &&
                (s.weight > top.weightKg || (s.weight == top.weightKg && s.date.isBefore(top.date)))
            ) {
                return false
            }
        }
        return hasPrior
    }
}
