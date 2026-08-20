package com.example.mymenuapp.domain

import java.time.LocalDate

data class ActualRepPr(
    val exerciseId: Long,
    val exerciseName: String,
    val weightKg: Double,
    val reps: Int,
    val rpe: Float?,
    val date: LocalDate
)
