package com.example.mymenuapp.domain

import com.example.mymenuapp.data.models.EquipmentType

data class PlateBreakdown(
    val perSideKg: List<Double>,
    val remainderPerSideKg: Double
)

object PlateCalculator {
    const val BAR_KG = 20.0

    val DEFAULT_PLATES_KG: List<Double> = listOf(20.0, 15.0, 10.0, 5.0, 2.5, 1.25)
    private const val EPSILON = 1e-9
    private const val MAX_TOTAL_KG = 2000.0

    fun availablePlates(
        include25Kg: Boolean = false,
        include125Kg: Boolean = true
    ): List<Double> = buildList {
        if (include25Kg) add(25.0)
        add(20.0)
        add(15.0)
        add(10.0)
        add(5.0)
        add(2.5)
        if (include125Kg) add(1.25)
    }

    fun barWeightFor(equipment: EquipmentType?, startingWeightKg: Float?): Double? = when (equipment) {
        EquipmentType.BARBELL -> startingWeightKg?.toDouble()?.takeIf { it > 0.0 } ?: BAR_KG
        EquipmentType.MACHINE -> startingWeightKg?.toDouble()?.takeIf { it > 0.0 }
        else -> null
    }

    fun calculate(
        totalKg: Double,
        baseWeightKg: Double = BAR_KG,
        availablePlatesKg: List<Double> = DEFAULT_PLATES_KG
    ): PlateBreakdown {
        if (!totalKg.isFinite() || !baseWeightKg.isFinite() ||
            baseWeightKg < 0.0 || totalKg > MAX_TOTAL_KG || totalKg <= baseWeightKg
        ) {
            return PlateBreakdown(emptyList(), 0.0)
        }

        val sortedPlates = availablePlatesKg
            .asSequence()
            .filter { it.isFinite() && it > EPSILON }
            .distinct()
            .sortedDescending()
            .toList()
        if (sortedPlates.isEmpty()) {
            val perSide = (totalKg - baseWeightKg) / 2.0
            val rounded = (Math.round(perSide * 1000.0) / 1000.0).takeIf { it > EPSILON } ?: 0.0
            return PlateBreakdown(emptyList(), rounded)
        }

        var remainingPerSideKg = (totalKg - baseWeightKg) / 2.0
        val plates = buildList {
            sortedPlates.forEach { plateKg ->
                while (remainingPerSideKg + EPSILON >= plateKg) {
                    add(plateKg)
                    remainingPerSideKg -= plateKg
                }
            }
        }
        // Rounded: the UI prints it with formatWeight, which shows raw binary noise (0.39999…).
        val remainderPerSideKg = (Math.round(remainingPerSideKg * 1000.0) / 1000.0).takeIf { it > EPSILON } ?: 0.0
        return PlateBreakdown(plates, remainderPerSideKg)
    }
}
