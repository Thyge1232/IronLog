package com.example.ironlog.data.models

data class DayLabel(
    val dayType: String,
    val isCompleted: Boolean,
    // At least one logged set; an elapsed, unfinished day with one shows as partial.
    val hasLoggedSets: Boolean = false
)
