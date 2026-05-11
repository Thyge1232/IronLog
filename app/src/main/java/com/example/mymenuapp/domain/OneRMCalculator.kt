package com.example.mymenuapp.domain


object OneRMCalculator {

    fun estimate1RM(weight: Double, reps: Int, rpe: Float? = null): Double {
        if (weight <= 0.0 || reps <= 0) return 0.0
        if (reps == 1 && (rpe == null || rpe >= 10f)) return weight

        val rpeAdjustment = if (rpe != null) (10.0 - rpe.coerceIn(1f, 10f)) else 0.0
        val effectiveReps = (reps.toDouble() + rpeAdjustment).coerceIn(1.0, 15.0)

        return weight / (1.0278 - 0.0278 * effectiveReps)
    }

    /**
     * SSOT for inverse 1RM lookup.
     * Håndterer RPE-justering internt med float-præcision.
     * Uniform 15-cap sikrer konsistente forslag på tværs af alle call-sites.
     */
    fun estimateLoad(target1RM: Double, targetReps: Int, targetRpe: Float? = null): Double {
        if (target1RM <= 0.0 || targetReps <= 0) return 0.0

        val rpeAdjustment = if (targetRpe != null) (10.0 - targetRpe.coerceIn(1f, 10f)) else 0.0
        val effectiveReps = (targetReps.toDouble() + rpeAdjustment).coerceIn(1.0, 15.0)

        return target1RM * (1.0278 - 0.0278 * effectiveReps)
    }
}
