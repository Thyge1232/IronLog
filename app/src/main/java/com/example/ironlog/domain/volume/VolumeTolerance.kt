package com.example.ironlog.domain.volume

enum class VolumeRowStatus { IN_BAND, OVER, UNDER }

// Single source for volume tolerance: status and zone read the same band(), which is conservatively inclusive.
object VolumeTolerance {
    const val FACTOR = 0.20f

    // ±20% in integer arithmetic; floating point rounded the zone one step too wide at multiples of 5.
    fun band(target: Int): IntRange =
        (target * 4 / 5)..((target * 6 + 4) / 5)

    fun statusFor(planned: Int, target: Int): VolumeRowStatus =
        if (planned in band(target)) VolumeRowStatus.IN_BAND
        else if (planned > target) VolumeRowStatus.OVER
        else VolumeRowStatus.UNDER
}
