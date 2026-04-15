package com.example.mymenuapp.domain


object SetMetricsCalculator {

    fun estimatedOneRM(weight: Double, reps: Int): Double {
        if (weight <= 0.0 || reps <= 0) return 0.0
        if (reps > 10) return 0.0
        return weight / (1.0278 - 0.0278 * reps)
    }

    fun volume(weight: Double, reps: Int): Double {
        if (weight <= 0.0 || reps <= 0) return 0.0
        return weight * reps
    }

    data class Metrics(val volume: Double, val estimated1RM: Double)

    // ✨ SPRINT 8: SetType-baseret filtrering
    fun calculate(weight: Double, reps: Int): Metrics {
        return Metrics(
            volume(weight, reps),
            estimatedOneRM(weight, reps))

    }
}
