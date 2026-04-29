package com.example.mymenuapp.data.local

data class StagnationMetrics(
    val recentAvg: Double?,
    val avgFatigueIndicator: Double?,
    val sessionCount: Int      // antal sessioner i det nylige vindue

)