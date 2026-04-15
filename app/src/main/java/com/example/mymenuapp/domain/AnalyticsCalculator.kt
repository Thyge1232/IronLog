package com.example.mymenuapp.domain

import com.example.mymenuapp.data.local.WorkoutDao.DailyVolume
import com.example.mymenuapp.data.models.SetInput
import com.example.mymenuapp.ui.screens.training.log.ExerciseWithSets
import java.time.LocalDate

object AnalyticsCalculator {

    fun calculateVolume(weight: Double, reps: Int): Double {
        if (weight <= 0.0 || reps <= 0) return 0.0
        return weight * reps
    }

    fun calculateEstimated1RM(weight: Double, reps: Int): Double {
        if (reps == 0 || weight <= 0.0) return 0.0
        if (reps == 1) return weight
        return weight * (1.0 + (reps / 30.0))
    }

    // --- SOTA FATIGUE DETECTION ---
    fun checkFatigue(currentE1RM: Double, historicalE1RM: Double): FatigueStatus {
        if (historicalE1RM <= 0) return FatigueStatus.NEUTRAL
        val percentage = (currentE1RM / historicalE1RM)
        return when {
            percentage < 0.93 -> FatigueStatus.CRITICAL // Over 7% fald
            percentage < 0.97 -> FatigueStatus.WARNING  // 3-7% fald
            else -> FatigueStatus.NEUTRAL
        }
    }

    enum class FatigueStatus { NEUTRAL, WARNING, CRITICAL }

    fun calculateTotalVolumeForSets(sets: List<SetInput>): Double {
        return sets.filter { it.isCompleted }
            .sumOf { it.volume }
    }

    fun aggregateDailyVolume(sets: List<SetInput>, date: LocalDate): DailyVolume {
        val volume = calculateTotalVolumeForSets(sets)
        return DailyVolume(date = date, totalVolume = volume)
    }

    data class InsightSummary(
        val volumeChangePercent: Double,
        val oneRMChange: Double,
        val workoutCount: Int,
        val stagnationLevel: StagnationLevel,
        val motivationalText: String
    )

    enum class StagnationLevel { PROGRESSING, SLOWING, PLATEAU }

    fun generateInsightSummary(
        currentVolume: Double,
        previousVolume: Double,
        current1RM: Double?,
        previous1RM: Double?,
        workoutCount: Int
    ): InsightSummary {
        val volumeChange =
            if (previousVolume == 0.0) 100.0 else ((currentVolume - previousVolume) / previousVolume) * 100
        val oneRMChange =
            if (current1RM != null && previous1RM != null) current1RM - previous1RM else 0.0

        val text = when {
            oneRMChange > 0 -> "🔥 Du bliver stærkere! Din 1RM stiger flot."
            oneRMChange < 0 -> "📉 Plateau detekteret. Overvej en let deload-uge."
            else -> "➡️ Din fremgang er stabiliseret."
        }

        return InsightSummary(
            volumeChangePercent = volumeChange,
            oneRMChange = oneRMChange,
            workoutCount = workoutCount,
            stagnationLevel = if (oneRMChange < 0) StagnationLevel.PLATEAU else StagnationLevel.PROGRESSING,
            motivationalText = text
        )
    }

    // ✨ SPRINT 7: SESSION SUMMARY DATA ✨
    data class SessionSummary(
        val durationMinutes: Long,
        val totalTonnage: Double,
        val rpeCompliancePercent: Int,
        val prsBroken: Int,
        val topLiftName: String?,
        val topLiftDelta: Double?
    )

    /**
     * Calculates post-session performance snapshot for experienced lifters.
     * Optimized for sub-100ms execution on mid-tier devices.
     *
     * @param exercises List of ExerciseWithSets with completed sets
     * @param startTimeMillis Session start timestamp
     * @return SessionSummary with key performance metrics
     */
    fun calculateSessionSummary(
        exercises: List<ExerciseWithSets>,
        startTimeMillis: Long
    ): SessionSummary {
        val durationMinutes = maxOf(1L, (System.currentTimeMillis() - startTimeMillis) / 60_000)

        var totalTonnage = 0.0
        var compliantSets = 0
        var totalSetsWithRpe = 0
        var prCount = 0
        var bestDelta = -999.0
        var bestLiftName: String? = null

        exercises.forEach { item ->
            // 1. Tonnage (completed sets only)
            totalTonnage += item.sets
                .filter { it.isCompleted }
                .sumOf { it.volume }

// 2. RPE Compliance – tilpasset til HIT‑løftere (RPE 8–10)
            val targetRpe = item.exercise.targetRpe ?: 8.0f   // ✅ Float direkte
// Tillad ±0.5 ved RPE ≥ 9, ellers ±1.0
            val allowedDeviation = if (targetRpe >= 9.0f) 0.5f else 1.0f

            item.sets.filter { it.isCompleted }.forEach { set ->
                if (set.rpe != null) {
                    totalSetsWithRpe++
                    val deviation = kotlin.math.abs(set.rpe - targetRpe)
                    if (deviation <= allowedDeviation) {
                        compliantSets++
                    }
                }
            }

            // 3. PR Tracking
            if (item.isPrInSession) prCount++

            // 4. Top Lift Delta (best e1RM improvement vs historical)
            val sessionMaxE1RM = item.sets
                .filter { it.isCompleted }
                .maxOfOrNull { it.estimated1RM } ?: 0.0

            if (sessionMaxE1RM > 0 && item.historicalBest1RM > 0) {
                val delta = sessionMaxE1RM - item.historicalBest1RM
                if (delta > bestDelta) {
                    bestDelta = delta
                    bestLiftName = item.template?.name
                }
            }
        }

        // Calculate compliance percentage with zero-division guard
        val compliancePercent = if (totalSetsWithRpe > 0) {
            (compliantSets * 100) / totalSetsWithRpe
        } else {
            100 // Default to 100% if no RIR data (neutral assumption)
        }

        return SessionSummary(
            durationMinutes = durationMinutes,
            totalTonnage = totalTonnage,
            rpeCompliancePercent = compliancePercent,
            prsBroken = prCount,
            topLiftName = bestLiftName,
            topLiftDelta = if (bestDelta > -999.0) bestDelta else null
        )
    }
}