package com.example.ironlog.domain.volume

// The single target function: baseline × block × rotation, clamp and integer rounding in one place; rotationFactor is precomputed and rounded, and this function knows no rest-day semantics.
object EffectiveWeeklyTarget {
    const val CLAMP_MIN = 2
    const val CLAMP_MAX = 36

    enum class ClampVerdict { NONE, HIGH, LOW }

    data class TargetResult(val target: Int, val clampVerdict: ClampVerdict)

    fun effective(
        rawBaseline: Int?,
        defaultBaseline: Int,
        volumeMultiplier: Float,
        rotationFactor: Float
    ): TargetResult {
        val base = (rawBaseline ?: defaultBaseline).toFloat()
        // Under auto the rotation factor is exactly 1.00f and x * 1.00f == x in IEEE 754, so multiplying directly gives the same result.
        val rounded = Math.round(base * volumeMultiplier * rotationFactor).toInt()
        return when {
            rounded > CLAMP_MAX -> TargetResult(CLAMP_MAX, ClampVerdict.HIGH)
            rounded < CLAMP_MIN -> TargetResult(CLAMP_MIN, ClampVerdict.LOW)
            else -> TargetResult(rounded, ClampVerdict.NONE)
        }
    }
}
