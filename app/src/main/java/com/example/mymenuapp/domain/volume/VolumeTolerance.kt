package com.example.mymenuapp.domain.volume

enum class VolumeRowStatus { IN_BAND, OVER, UNDER }

/**
 * SSOT for volumen-tolerance. Statustekst og barens grafiske zone aflæser
 * samme band() — divergens er per konstruktion umulig (testet som egenskab).
 * Båndet er konservativt-inklusivt: et planned-tal, status kalder IN_BAND,
 * kan aldrig ligge uden for det interval, zonen tegner.
 */
object VolumeTolerance {
    const val FACTOR = 0.20f

    /**
     * ±20 % i HELTALS-aritmetik. Float-versionen (floor(t×0.8f)..ceil(t×1.2f)) runder
     * skævt ved multipla af 5: 25×1.2f = 30.0000019 → ceil 31, 30×1.2f → 37 — zonen blev
     * én for bred i toppen, præcis der hvor båndets øvre kant er det der beskytter mod
     * overtræning. floor(4t/5) = (4t)/5; ceil(6t/5) = (6t+4)/5.
     */
    fun band(target: Int): IntRange =
        (target * 4 / 5)..((target * 6 + 4) / 5)

    fun statusFor(planned: Int, target: Int): VolumeRowStatus =
        if (planned in band(target)) VolumeRowStatus.IN_BAND
        else if (planned > target) VolumeRowStatus.OVER
        else VolumeRowStatus.UNDER
}
