package com.example.mymenuapp.domain


object OneRMCalculator {

    /** Above this rep count a Brzycki e1RM drifts badly; anything comparing peaks filters on it. */
    const val E1RM_RELIABLE_REP_CEILING = 12

    /** One validity rule for every e1RM comparison: load present and reps inside the ceiling. */
    fun isReliableSet(weight: Double, reps: Int): Boolean =
        weight > 0.0 && reps in 1..E1RM_RELIABLE_REP_CEILING
  
    fun estimate1RM(weight: Double, reps: Int, rpe: Float? = null): Double {
        if (weight <= 0.0 || reps <= 0) return 0.0
        if (reps == 1 && (rpe == null || rpe >= 10f)) return weight

        val rpeAdjustment = if (rpe != null) (10.0 - rpe.coerceIn(1f, 10f)) else 0.0
        val effectiveReps = (reps.toDouble() + rpeAdjustment).coerceIn(1.0, 15.0)

        return weight / (1.0278 - 0.0278 * effectiveReps)
    }

    /** Inverse of [estimate1RM]; the 15-cap keeps every suggestion on the same effective reps. */
    fun estimateLoad(target1RM: Double, targetReps: Int, targetRpe: Float? = null): Double {
        if (target1RM <= 0.0 || targetReps <= 0) return 0.0

        val rpeAdjustment = if (targetRpe != null) (10.0 - targetRpe.coerceIn(1f, 10f)) else 0.0
        val effectiveReps = (targetReps.toDouble() + rpeAdjustment).coerceIn(1.0, 15.0)

        return target1RM * (1.0278 - 0.0278 * effectiveReps)
    }
}
