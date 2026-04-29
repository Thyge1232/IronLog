package com.example.mymenuapp.domain

// ============================================================
// OneRMCalculator.kt — SSOT, RPE-justeret
// ============================================================
object OneRMCalculator {

    /**
     * Estimerer 1RM fra udført vægt, reps og valgfri RPE.
     * Formel: 1RM = vægt / (1.0278 - 0.0278 * effectiveReps)
     * effectiveReps = reps + (10 - rpe) capped til 10.
     * Uden RPE falder vi tilbage til reps alene.
     */
    fun estimate1RM(weight: Double, reps: Int, rpe: Float? = null): Double {
        if (weight <= 0.0 || reps <= 0) return 0.0
        if (reps == 1 && (rpe == null || rpe >= 10f)) return weight

        val effectiveReps = if (rpe != null && rpe in 1f..10f) {
            (reps + (10.0 - rpe)).coerceAtMost(10.0)
        } else {
            reps.coerceAtMost(10).toDouble()
        }

        return weight / (1.0278 - 0.0278 * effectiveReps)
    }

    fun estimateLoad(target1RM: Double, targetReps: Int): Double {
        if (target1RM <= 0.0 || targetReps <= 0) return 0.0
        val effectiveReps = targetReps.coerceIn(1, 10)
        return target1RM * (1.0278 - 0.0278 * effectiveReps)
    }
}