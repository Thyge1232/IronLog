package com.example.mymenuapp.domain.volume

enum class VolumeRowStatus { IN_BAND, OVER, UNDER }

/** SSOT for volumen-tolerance: status og zone aflæser samme band(); båndet er konservativt-inklusivt. */
object VolumeTolerance {
    const val FACTOR = 0.20f

    /** ±20 % i heltalsaritmetik; float rundede zonen én for bred ved multipla af 5. */
    fun band(target: Int): IntRange =
        (target * 4 / 5)..((target * 6 + 4) / 5)

    fun statusFor(planned: Int, target: Int): VolumeRowStatus =
        if (planned in band(target)) VolumeRowStatus.IN_BAND
        else if (planned > target) VolumeRowStatus.OVER
        else VolumeRowStatus.UNDER
}
