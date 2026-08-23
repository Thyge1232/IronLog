package com.example.mymenuapp.domain.volume

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T1 (D3): status og zone aflæser samme band() — egenskab over hele gitteret,
 * plus planens eksplicitte kanter.
 */
class VolumeToleranceTest {

    @Test
    fun `status and band agree on the whole grid`() {
        for (t in 2..36) {
            val band = VolumeTolerance.band(t)
            for (p in 0..60) {
                val status = VolumeTolerance.statusFor(p, t)
                val inside = p in band
                if (inside) {
                    assertEquals("expected IN_BAND for p=$p t=$t", VolumeRowStatus.IN_BAND, status)
                } else {
                    val expected = if (p > t) VolumeRowStatus.OVER else VolumeRowStatus.UNDER
                    assertEquals("expected $expected for p=$p t=$t", expected, status)
                }
            }
        }
    }

    @Test
    fun `explicit edge cases from the plan`() {
        assertEquals(12..20, VolumeTolerance.band(16))
        assertEquals(VolumeRowStatus.IN_BAND, VolumeTolerance.statusFor(12, 16))
        assertEquals(VolumeRowStatus.IN_BAND, VolumeTolerance.statusFor(20, 16))
        assertEquals(VolumeRowStatus.OVER, VolumeTolerance.statusFor(21, 16))
        assertEquals(VolumeRowStatus.UNDER, VolumeTolerance.statusFor(11, 16))
    }

    @Test
    fun `the band is conservatively inclusive at both ends`() {
        // floor/ceil udadtil: 12 og 20 ligger PÅ kanten af 16's bånd og er IN_BAND,
        // selvom de er 25% væk fra target — båndet er bredere end den eksakte 20%-tærskel.
        val band = VolumeTolerance.band(16)
        assertTrue(12 in band)
        assertTrue(20 in band)
    }

    @Test
    fun `the band is exact at multiples of five - integer arithmetic`() {
        // Float-versionen runde skævt her: 25×1.2f = 30.0000019 → ceil 31 (og 30×1.2f → 37).
        // Heltals-aritmetikken giver den matematisk korrekte ±20 %-zone.
        assertEquals(4..6, VolumeTolerance.band(5))
        assertEquals(20..30, VolumeTolerance.band(25))
        assertEquals(24..36, VolumeTolerance.band(30))
    }
}
