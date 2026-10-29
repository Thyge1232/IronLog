package com.example.mymenuapp.data.models

data class DayLabel(
    val dayType: String,
    val isCompleted: Boolean,
    /** Mindst ét logget sæt; en forløben, ikke afsluttet dag med det vises som partial. */
    val hasLoggedSets: Boolean = false
)
