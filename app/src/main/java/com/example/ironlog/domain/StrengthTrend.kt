package com.example.ironlog.domain

import java.time.LocalDate

// One training session's top set for a single exercise, reduced to what the charts read.
data class Session1RMPoint(
    val date: LocalDate,
    val raw1RM: Float,
    val topWeight: Float,
    val hasRpe: Boolean,
    val topRpe: Float? = null,
    // Carried so a session list can show the lift behind each dot.
    val topReps: Int = 0
)
