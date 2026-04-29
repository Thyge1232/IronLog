package com.example.mymenuapp.domain

// ============================================================
// SetMetricsCalculator.kt — opdaterede signaturer
// ============================================================
object SetMetricsCalculator {

    fun estimatedOneRM(weight: Double, reps: Int, rpe: Float? = null): Double =
        OneRMCalculator.estimate1RM(weight, reps, rpe)

    fun volume(weight: Double, reps: Int): Double =
        if (weight <= 0.0 || reps <= 0) 0.0 else weight * reps

    data class Metrics(val volume: Double, val estimated1RM: Double)

    fun calculate(weight: Double, reps: Int, rpe: Float? = null): Metrics =
        Metrics(
            volume = volume(weight, reps),
            estimated1RM = estimatedOneRM(weight, reps, rpe)
        )
}