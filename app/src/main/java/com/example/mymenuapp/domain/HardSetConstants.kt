package com.example.mymenuapp.domain

import com.example.mymenuapp.data.models.SetInput


object HardSetConstants {

    const val RPE_THRESHOLD = 7f

    fun isHardSet(rpe: Float?, isCompleted: Boolean = true): Boolean =
        isCompleted && (rpe ?: 8.0f) >= RPE_THRESHOLD

    fun isHardSet(set: SetInput): Boolean = isHardSet(set.rpe, set.isCompleted)
}
