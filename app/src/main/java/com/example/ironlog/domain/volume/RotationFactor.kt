package com.example.ironlog.domain.volume

import com.example.ironlog.domain.RotationCalculator

// Share of a rotation relative to a week (lengthDays / 7); target scales up for rotations longer than 7 days, the factor is computed once and passed precomputed to both target and chain, and length always comes from RotationCalculator.rotationLength.
object RotationFactor {

    fun of(
        restDaysPerRotation: Int,
        trainingDaysPerRotation: Int,
        restDaysInList: Int = 0
    ): Float = round2(
        RotationCalculator.rotationLength(
            trainingDays = trainingDaysPerRotation,
            restDaysInList = restDaysInList,
            restDaysPerRotation = restDaysPerRotation
        ) / 7f
    )

    fun of(lengthDays: Int): Float = round2(lengthDays / 7f)

    // Auto factor: exactly 1.00f because rotationLength(0, 0, -1) = 7.
    val AUTO: Float = of(restDaysPerRotation = -1, trainingDaysPerRotation = 0)

    private fun round2(v: Float): Float = Math.round(v * 100f) / 100f
}
