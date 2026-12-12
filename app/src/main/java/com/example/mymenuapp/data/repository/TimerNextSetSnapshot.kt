package com.example.mymenuapp.data.repository

/** Persisted next-set summary so the rest notification survives process death. */
data class TimerNextSetSnapshot(
    val exerciseName: String,
    val setNumber: Int,
    val isBackoff: Boolean,
    val weightKg: Double,
    val reps: Int,
    val rpe: Float?
)
