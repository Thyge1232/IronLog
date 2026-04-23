package com.example.mymenuapp.domain

import android.content.Context
import android.util.Log
import com.example.mymenuapp.data.local.AppDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

object PlateCalculator {
    // Standard olympiske skiver (i kg)
    private val PLATES = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25, 1.0, 0.5)

    data class PlateResult(
        val barbellWeight: Double,
        val platesPerSide: List<Double>,
        val totalWeight: Double,
        val remainder: Double // Hvis det ikke går præcist op
    )

    fun calculate(targetWeight: Double, barbellWeight: Double): PlateResult {
        if (targetWeight <= barbellWeight) {
            return PlateResult(barbellWeight, emptyList(), barbellWeight, targetWeight - barbellWeight)
        }

        val weightToDistribute = targetWeight - barbellWeight
        val targetPerSide = weightToDistribute / 2.0

        val plates = mutableListOf<Double>()
        var remainingPerSide = targetPerSide

        for (plate in PLATES) {
            while (remainingPerSide >= plate - 0.01) { // Lidt tolerance for float-math
                plates.add(plate)
                remainingPerSide -= plate
            }
        }

        val actualTotal = barbellWeight + (plates.sum() * 2)

        return PlateResult(
            barbellWeight = barbellWeight,
            platesPerSide = plates,
            totalWeight = actualTotal,
            remainder = targetWeight - actualTotal
        )
    }
}
