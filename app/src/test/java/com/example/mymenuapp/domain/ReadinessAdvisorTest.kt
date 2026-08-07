package com.example.mymenuapp.domain

import com.example.mymenuapp.data.repository.StagnationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * This decides whether the lifter is told to keep pushing or to deload, so each branch is
 * pinned explicitly — a wrong tone here is wrong coaching, not just a cosmetic slip.
 */
class ReadinessAdvisorTest {

    private fun verdict(
        stagnation: StagnationStatus,
        volumeChange: Float = 0f,
        isHighVolume: Boolean = false,
        inHighVolumeBlock: Boolean = false,
        oneRMChangeKg: Float = 0f,
        weeks: Int = 4,
        // Default to a corroborated, reliable gap so the existing branches are exercised as
        // before; the tests that care about the fatigue channel set it explicitly.
        fatiguePercent: Float = 8f,
        fatigueReliable: Boolean = true
    ) = ReadinessAdvisor.verdictFor(
        stagnation, volumeChange, isHighVolume, inHighVolumeBlock, oneRMChangeKg, weeks,
        fatiguePercent, fatigueReliable
    )

    @Test
    fun `progressing on normal volume is the only GOOD verdict`() {
        val result = verdict(StagnationStatus.PROGRESSING, volumeChange = 5f, oneRMChangeKg = 2.5f)

        assertEquals(ReadinessTone.GOOD, result.tone)
        assertEquals(ReadinessIcon.TREND_UP, result.icon)
        assertTrue(result.headline.startsWith("PROGRESSING"))
    }

    @Test
    fun `progressing on a big volume jump is downgraded to a warning`() {
        // Gaining while volume is climbing fast is a fatigue risk, not a green light.
        val result = verdict(StagnationStatus.PROGRESSING, volumeChange = 11f, oneRMChangeKg = 2.5f)

        assertEquals(ReadinessTone.WARN, result.tone)
        assertEquals(ReadinessIcon.SPEED, result.icon)
        assertTrue(result.detail.contains("Hold the line"))
    }

    @Test
    fun `the progressing volume threshold is strictly above 10 percent`() {
        assertEquals(ReadinessTone.GOOD, verdict(StagnationStatus.PROGRESSING, volumeChange = 10f).tone)
        assertEquals(ReadinessTone.WARN, verdict(StagnationStatus.PROGRESSING, volumeChange = 10.1f).tone)
    }

    @Test
    fun `a plateau on high volume suggests a deload, not more volume`() {
        val result = verdict(StagnationStatus.PLATEAU, isHighVolume = true, volumeChange = 15f)

        assertTrue(result.detail.contains("Consider a deload"))
    }

    @Test
    fun `a plateau on low volume suggests adding volume instead`() {
        val result = verdict(StagnationStatus.PLATEAU, isHighVolume = false)

        assertTrue(result.detail.contains("Add volume"))
    }

    @Test
    fun `slowing inside a high-volume block is framed as expected rather than alarming`() {
        val result = verdict(StagnationStatus.SLOWING, inHighVolumeBlock = true)

        assertEquals(ReadinessTone.WARN, result.tone)
        assertTrue(result.headline.contains("expected in volume block"))
    }

    @Test
    fun `slowing outside a volume block points at recovery`() {
        val result = verdict(StagnationStatus.SLOWING, inHighVolumeBlock = false)

        assertTrue(result.headline.contains("check recovery"))
        assertTrue(result.detail.contains("sleep / stress"))
    }

    @Test
    fun `regressing outside a volume block is the only ERROR verdict`() {
        val result = verdict(StagnationStatus.REGRESSING, inHighVolumeBlock = false, oneRMChangeKg = -7f)

        assertEquals(ReadinessTone.ERROR, result.tone)
        assertEquals(ReadinessIcon.TREND_DOWN, result.icon)
        assertTrue(result.detail.contains("Deload recommended"))
    }

    @Test
    fun `regressing inside a volume block is softened to a transient dip`() {
        // Late-accumulation dips are expected, so this must NOT escalate to ERROR.
        val result = verdict(StagnationStatus.REGRESSING, inHighVolumeBlock = true, oneRMChangeKg = -7f)

        assertEquals(ReadinessTone.WARN, result.tone)
        assertTrue(result.headline.contains("transient"))
    }

    @Test
    fun `a falling peak with intact form is not called fatigue`() {
        // The case that exposed the bug: 1RM down, but Form Gap at 1% and trustworthy. The old
        // wording asserted "with high fatigue" as fixed prose, three lines above a green 1.0%.
        val result = verdict(
            StagnationStatus.REGRESSING,
            oneRMChangeKg = -8.1f,
            fatiguePercent = 1f
        )

        assertEquals(ReadinessTone.WARN, result.tone)
        assertFalse(
            "must not claim fatigue the gap does not show",
            result.detail.contains("high fatigue")
        )
        assertTrue(result.detail.contains("Form Gap"))
        assertTrue(result.headline.contains("form intact"))
    }

    @Test
    fun `a corroborated gap keeps the deload recommendation and quotes the number`() {
        val result = verdict(
            StagnationStatus.REGRESSING,
            oneRMChangeKg = -8.1f,
            fatiguePercent = 7.4f
        )

        assertEquals(ReadinessTone.ERROR, result.tone)
        assertTrue(result.detail.contains("high fatigue"))
        assertTrue("the claim should carry its evidence", result.detail.contains("7.4%"))
    }

    @Test
    fun `an unreliable gap neither claims fatigue nor rules it out`() {
        // Too few recent sessions carry an RPE. Absence of evidence is not evidence of
        // freshness, so this must not take the "form intact" exit either.
        val result = verdict(
            StagnationStatus.REGRESSING,
            oneRMChangeKg = -8.1f,
            fatiguePercent = 0f,
            fatigueReliable = false
        )

        assertEquals(ReadinessTone.ERROR, result.tone)
        assertFalse(result.detail.contains("high fatigue"))
        assertFalse(result.headline.contains("form intact"))
        assertTrue(result.detail.contains("Deload recommended"))
    }

    @Test
    fun `both no-data states fall back to the same neutral baseline message`() {
        val noData = verdict(StagnationStatus.NO_DATA)
        val insufficient = verdict(StagnationStatus.INSUFFICIENT_DATA)

        assertEquals(ReadinessTone.NEUTRAL, noData.tone)
        assertEquals(noData, insufficient)
        assertTrue(noData.headline.startsWith("BASELINE"))
    }

    @Test
    fun `numbers are rendered with an explicit sign so a gain never reads as a loss`() {
        val gain = verdict(StagnationStatus.PROGRESSING, volumeChange = 5f, oneRMChangeKg = 2.5f)
        assertTrue(gain.detail.contains("+2.5kg"))
        assertTrue(gain.detail.contains("+5%"))

        val loss = verdict(StagnationStatus.REGRESSING, oneRMChangeKg = -7.25f)
        assertTrue(loss.detail.contains("-7.2kg") || loss.detail.contains("-7.3kg"))
    }

    @Test
    fun `numbers use a dot decimal separator regardless of the device locale`() {
        // Forced US locale in the implementation — on a Danish device the default would be
        // a comma, which reads wrong next to "kg" in an otherwise English sentence.
        val default = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("da-DK"))

            val result = verdict(StagnationStatus.PROGRESSING, volumeChange = 5f, oneRMChangeKg = 2.5f)

            assertTrue(result.detail.contains("+2.5kg"))
        } finally {
            java.util.Locale.setDefault(default)
        }
    }

    @Test
    fun `the week count is reflected in the detail text`() {
        val result = verdict(StagnationStatus.PROGRESSING, weeks = 12)

        assertTrue(result.detail.contains("12w"))
    }
}
