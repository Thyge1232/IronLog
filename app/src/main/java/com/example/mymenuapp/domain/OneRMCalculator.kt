package com.example.mymenuapp.domain


object OneRMCalculator {

    /** Above this rep count a Brzycki e1RM drifts badly; anything comparing peaks filters on it. */
    const val E1RM_RELIABLE_REP_CEILING = 12
    private const val HIGH_REP_DAMPING_THRESHOLD = 10.0
    private const val HIGH_REP_DAMPING_FACTOR = 0.5

    /** One validity rule for every e1RM comparison: load present and reps inside the ceiling. */
    fun isReliableSet(weight: Double, reps: Int): Boolean =
        weight.isFinite() && weight > 0.0 && reps in 1..E1RM_RELIABLE_REP_CEILING

    fun estimate1RM(weight: Double, reps: Int, rpe: Float? = null): Double {
        if (!weight.isFinite() || weight <= 0.0 || reps <= 0) return 0.0
        // A missing RPE is a working set at HardSetConstants.DEFAULT_RPE, never a max effort (R1-DATA-06).
        val effort = rpe?.takeIf { it.isFinite() } ?: HardSetConstants.DEFAULT_RPE
        if (reps == 1 && effort >= 10f) return weight

        val effectiveReps = dampHighEffectiveReps(
            (reps.toDouble() + (10.0 - effort.coerceIn(1f, 10f))).coerceIn(1.0, 15.0)
        )

        return weight / (1.0278 - 0.0278 * effectiveReps)
    }

    /** Inverse of [estimate1RM] for the same explicit RPE; a null RPE adds no RPE adjustment, unlike [estimate1RM]. */
    fun estimateLoad(target1RM: Double, targetReps: Int, targetRpe: Float? = null): Double {
        if (!target1RM.isFinite() || target1RM <= 0.0 || targetReps <= 0) return 0.0

        val finiteRpe = targetRpe?.takeIf { it.isFinite() }
        val rpeAdjustment = if (finiteRpe != null) (10.0 - finiteRpe.coerceIn(1f, 10f)) else 0.0
        val effectiveReps = dampHighEffectiveReps(
            (targetReps.toDouble() + rpeAdjustment).coerceIn(1.0, 15.0)
        )

        return target1RM * (1.0278 - 0.0278 * effectiveReps)
    }

    private fun dampHighEffectiveReps(effectiveReps: Double): Double =
        if (effectiveReps > HIGH_REP_DAMPING_THRESHOLD) {
            HIGH_REP_DAMPING_THRESHOLD + (effectiveReps - HIGH_REP_DAMPING_THRESHOLD) * HIGH_REP_DAMPING_FACTOR
        } else {
            effectiveReps
        }
}
