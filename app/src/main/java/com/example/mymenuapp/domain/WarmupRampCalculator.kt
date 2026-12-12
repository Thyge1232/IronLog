package com.example.mymenuapp.domain

import kotlin.math.floor

data class WarmupStep(
    val stepNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val percentOfWorking: Int,
    val plates: PlateBreakdown
)

/** RD-R2-free warm-up ramp generator: steps never enter set_inputs or progression/volume math. */
object WarmupRampCalculator {
    private const val EPSILON = 1e-9
    private const val DEFAULT_INCREMENT_KG = 2.5

    fun calculateRamp(
        workingWeightKg: Double,
        barWeightKg: Double = PlateCalculator.BAR_KG,
        incrementKg: Double = DEFAULT_INCREMENT_KG,
        availablePlatesKg: List<Double> = PlateCalculator.DEFAULT_PLATES_KG
    ): List<WarmupStep> {
        if (!workingWeightKg.isFinite() || !barWeightKg.isFinite() || !incrementKg.isFinite() ||
            workingWeightKg <= 0.0 || barWeightKg < 0.0 || incrementKg <= 0.0
        ) {
            return emptyList()
        }
        if (workingWeightKg <= barWeightKg + EPSILON) {
            return emptyList()
        }

        val candidates = buildList {
            if (barWeightKg > 0.0) {
                add(Triple(barWeightKg, 10, 0))
            } else {
                val light = roundToIncrement(workingWeightKg * 0.40, incrementKg)
                if (light > EPSILON && light < workingWeightKg - EPSILON) {
                    add(Triple(light, 10, 40))
                }
            }
            listOf(
                Triple(0.50, 5, 50),
                Triple(0.70, 3, 70),
                Triple(0.85, 2, 85)
            ).forEach { (ratio, reps, pct) ->
                val target = roundToIncrement(workingWeightKg * ratio, incrementKg)
                if (target > barWeightKg + EPSILON && target < workingWeightKg - EPSILON) {
                    add(Triple(target, reps, pct))
                }
            }
        }

        val deduped = mutableListOf<Triple<Double, Int, Int>>()
        candidates.forEach { entry ->
            val lastWeight = deduped.lastOrNull()?.first
            if (lastWeight == null || entry.first > lastWeight + EPSILON) {
                deduped.add(entry)
            }
        }

        return deduped.mapIndexed { index, (weight, reps, pct) ->
            WarmupStep(
                stepNumber = index + 1,
                weightKg = weight,
                reps = reps,
                percentOfWorking = pct,
                plates = if (barWeightKg > 0.0) {
                    PlateCalculator.calculate(weight, barWeightKg, availablePlatesKg)
                } else {
                    PlateBreakdown(emptyList(), 0.0)
                }
            )
        }
    }

    internal fun roundToIncrement(weightKg: Double, incrementKg: Double): Double {
        if (!weightKg.isFinite() || !incrementKg.isFinite() || incrementKg <= 0.0) return 0.0
        return floor(weightKg / incrementKg + 0.5) * incrementKg
    }
}
