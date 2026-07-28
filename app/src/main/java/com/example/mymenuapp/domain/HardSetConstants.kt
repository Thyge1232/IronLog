package com.example.mymenuapp.domain

import com.example.mymenuapp.data.models.SetInput

// Efter: HardSetConstants.kt
// Efter: domain/HardSetConstants.kt
object HardSetConstants {
    // AI-6 (owner decision): hard-set threshold = 6.5 (was 7.0; SSOT D1 updated).
    // SINGLE source for the hard-set RPE gate. The muscle-heatmap count
    // (AnalyticsRepository.getMuscleVolume) and the AI-prompt volume count
    // (AiExportViewModel weeklyVolume -> isHardSet(SetInput)) both read through the
    // overloads below, so they can no longer diverge. NOTE: three OTHER 7.0 literals
    // share the "hard/intense set" concept but are SEPARATE metrics NOT wired here
    // (SQL cannot read a Kotlin const) — see FIX HARDSET-GLOBAL; intentionally untouched.
    const val RPE_THRESHOLD = 6.5f

    // Raw-RPE overload: single home for BOTH the `?: 8.0f` no-RPE default AND the
    // threshold, so no call-site re-declares the default. The old
    // SetForMuscleStats.isHardSet literal (7.0f) was the exact divergence AI-6 closes —
    // now removed. isCompleted defaults to true for callers whose query already filters
    // completed sets (getCompletedSetsForPeriod WHERE s.isCompleted = 1).
    fun isHardSet(rpe: Float?, isCompleted: Boolean = true): Boolean =
        isCompleted && (rpe ?: 8.0f) >= RPE_THRESHOLD

    fun isHardSet(set: SetInput): Boolean = isHardSet(set.rpe, set.isCompleted)
}
