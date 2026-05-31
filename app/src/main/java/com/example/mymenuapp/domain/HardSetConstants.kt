package com.example.mymenuapp.domain

import com.example.mymenuapp.data.models.SetInput

object HardSetConstants {
    fun isHardSet(set: SetInput): Boolean {
        return set.isCompleted && (set.rpe ?: 8.0f) >= 7.0f
    }
}