package com.example.mymenuapp.domain

import com.example.mymenuapp.data.models.SetInput

object HardSetConstants {

    const val RPE_THRESHOLD = 7.0f

    fun isHardSet(set: SetInput): Boolean {
        return set.isCompleted && (set.rpe ?: 8.0f) >= RPE_THRESHOLD
    }
}