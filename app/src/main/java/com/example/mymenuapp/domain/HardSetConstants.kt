package com.example.mymenuapp.domain

import com.example.mymenuapp.data.models.SetInput

object HardSetConstants {
    fun isHardSet(set: SetInput): Boolean {
        // Et sæt betragtes som "hårdt", hvis RPE >= 7.0 (svarende til RIR <= 3)
        return set.isCompleted && (set.rpe ?: 0f) >= 7.0f
    }
}