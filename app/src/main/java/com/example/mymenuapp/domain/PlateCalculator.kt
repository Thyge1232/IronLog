package com.example.mymenuapp.domain

data class PlateBreakdown(
    val perSideKg: List<Double>,
    val remainderPerSideKg: Double
)

object PlateCalculator {
    const val BAR_KG = 20.0

    private val PLATE_SIZES_KG = listOf(20.0, 15.0, 10.0, 5.0, 2.5, 1.25)
    private const val EPSILON = 1e-9
    private const val MAX_TOTAL_KG = 2000.0

    fun calculate(totalKg: Double, baseWeightKg: Double = BAR_KG): PlateBreakdown {
        if (!totalKg.isFinite() || !baseWeightKg.isFinite() ||
            baseWeightKg < 0.0 || totalKg > MAX_TOTAL_KG || totalKg <= baseWeightKg
        ) {
            return PlateBreakdown(emptyList(), 0.0)
        }

        var remainingPerSideKg = (totalKg - baseWeightKg) / 2.0
        val plates = buildList {
            PLATE_SIZES_KG.forEach { plateKg ->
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
