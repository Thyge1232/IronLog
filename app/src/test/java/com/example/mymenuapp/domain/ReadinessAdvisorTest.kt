package com.example.mymenuapp.domain

import com.example.mymenuapp.data.repository.StagnationStatus
import com.example.mymenuapp.data.repository.StagnationTrigger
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
        fatigueReliable: Boolean = true,
        // NONE is the shape of a call that does not care which signal fired: PLATEAU and the
        // no-data states never test one, and the pre-trigger branches must keep behaving as
        // they did. The trigger-aware branches set it explicitly.
        trigger: StagnationTrigger = StagnationTrigger.NONE,
        // The shape of every call before PR-03: no answers logged, so the signal is unreliable
        // and blocks nothing. The wellness tests set it explicitly.
        wellnessElevated: Boolean = false,
        wellnessReliable: Boolean = false
    ) = ReadinessAdvisor.verdictFor(
        stagnation, volumeChange, isHighVolume, inHighVolumeBlock, oneRMChangeKg, weeks,
        fatiguePercent, fatigueReliable, trigger, wellnessElevated, wellnessReliable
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

        assertTrue(result.detail.contains("Deload next session"))
    }

    @Test
    fun `a plateau on low volume suggests adding volume instead`() {
        val result = verdict(StagnationStatus.PLATEAU, isHighVolume = false)

        assertTrue(result.detail.contains("Increase volume or review form"))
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
        assertTrue(result.detail.contains("Review recovery metrics"))
        assertTrue(result.detail.contains("sleep / stress"))
    }

    @Test
    fun `regressing outside a volume block warns rather than alarms`() {
        // Owner, 2026-08-14 & 2026-08-21: one lift's regression must not fire the app's only red state,
        // and the headline states the trend down rather than prescribing a program-wide deload.
        val result = verdict(StagnationStatus.REGRESSING, inHighVolumeBlock = false, oneRMChangeKg = -7f)

        assertEquals(ReadinessTone.WARN, result.tone)
        assertEquals(ReadinessIcon.TREND_DOWN, result.icon)
        assertEquals("REGRESSING — trend down", result.headline)
        assertFalse(result.detail.contains("Deload recommended"))
    }

    @Test
    fun `no branch returns ERROR, whatever the inputs`() {
        // Pins the rule rather than the one branch: ERROR has no producer at all now (see the
        // KDoc on ReadinessTone). Asserting it only on the else branch would let a red state
        // reintroduced anywhere else reach a screenshot before it reached a test.
        val gaps = listOf(
            FormGapCalculator.NOTABLE_GAP_PERCENT - 1f,  // fatigueContradicted
            FormGapCalculator.NOTABLE_GAP_PERCENT + 1f   // fatigueCorroborated
        )
        StagnationStatus.entries.forEach { status ->
            StagnationTrigger.entries.forEach { trigger ->
                listOf(false, true).forEach { inBlock ->
                    gaps.forEach { gap ->
                        val result = verdict(
                            status,
                            inHighVolumeBlock = inBlock,
                            fatiguePercent = gap,
                            trigger = trigger
                        )
                        assertFalse(
                            "ERROR for $status / $trigger / inBlock=$inBlock / gap=$gap",
                            result.tone == ReadinessTone.ERROR
                        )
                    }
                }
            }
        }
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
        assertTrue(result.headline.contains("form ok"))
    }

    @Test
    fun `a corroborated gap keeps the deload recommendation and quotes the number`() {
        val result = verdict(
            StagnationStatus.REGRESSING,
            oneRMChangeKg = -8.1f,
            fatiguePercent = 7.4f
        )

        assertEquals(ReadinessTone.WARN, result.tone)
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

        assertEquals(ReadinessTone.WARN, result.tone)
        assertFalse(result.detail.contains("high fatigue"))
        assertFalse(result.headline.contains("form ok"))
        assertEquals("REGRESSING — trend down", result.headline)
        assertFalse(result.detail.contains("Deload recommended"))
    }

    // ── the measured channel: sleep, life stress and session RPE (PR-03) ─────────
    // Form Gap is inferred from e1RM and quantised in ~3% steps; these three are answered by the
    // lifter. Wellness may only BLOCK the "form intact" exit — it never asserts fatigue itself,
    // and the two do not even share a window (10/42 days against the last 8 sessions).

    @Test
    fun `reported recovery blocks the form-intact exit without prescribing a deload`() {
        val result = verdict(
            StagnationStatus.REGRESSING,
            oneRMChangeKg = -8.1f,
            fatiguePercent = 1f,
            wellnessElevated = true,
            wellnessReliable = true
        )

        assertEquals(ReadinessTone.WARN, result.tone)
        assertFalse("the gap is low — nothing here may claim fatigue", result.detail.contains("high fatigue"))
        assertFalse("must not tell a poorly recovered lifter to go heavier", result.detail.contains("heavier single"))
        // The whole point of the branch: it states the disagreement instead of falling through
        // to the deload wording (owner, 2026-08-14).
        assertFalse(result.detail.contains("Deload recommended"))
        assertTrue(result.headline.contains("recovery reported low"))
        assertTrue(result.detail.contains("sleep and stress"))
    }

    @Test
    fun `both channels low still exits on form intact`() {
        val result = verdict(
            StagnationStatus.REGRESSING,
            oneRMChangeKg = -8.1f,
            fatiguePercent = 1f,
            wellnessElevated = false,
            wellnessReliable = true
        )

        assertTrue(result.headline.contains("form ok"))
        assertTrue(result.detail.contains("heavier single"))
    }

    @Test
    fun `both channels agreeing on fatigue keeps the corroborated wording`() {
        val result = verdict(
            StagnationStatus.REGRESSING,
            oneRMChangeKg = -8.1f,
            fatiguePercent = 7.4f,
            wellnessElevated = true,
            wellnessReliable = true
        )

        assertTrue(result.detail.contains("high fatigue"))
        assertEquals("REGRESSING — trend down", result.headline)
        assertFalse(result.headline.contains("recovery reported low"))
    }

    @Test
    fun `an unreliable wellness signal blocks nothing`() {
        // Fewer than half the recent sessions were answered. Absence of evidence is not evidence
        // of poor recovery either, so the Form Gap keeps its say.
        val result = verdict(
            StagnationStatus.REGRESSING,
            oneRMChangeKg = -8.1f,
            fatiguePercent = 1f,
            wellnessElevated = true,
            wellnessReliable = false
        )

        assertTrue(result.headline.contains("form ok"))
        assertTrue(result.detail.contains("heavier single"))
    }

    @Test
    fun `a lifter who logs no wellness at all sees the pre-PR-03 verdict`() {
        val withoutSignal = verdict(StagnationStatus.REGRESSING, oneRMChangeKg = -8.1f, fatiguePercent = 1f)
        val explicitlyEmpty = verdict(
            StagnationStatus.REGRESSING,
            oneRMChangeKg = -8.1f,
            fatiguePercent = 1f,
            wellnessElevated = false,
            wellnessReliable = false
        )

        assertEquals(explicitlyEmpty, withoutSignal)
        assertTrue(withoutSignal.headline.contains("form ok"))
    }

    @Test
    fun `wellness cannot reach the verdict outside a regression`() {
        // It blocks one exit; it does not become a fourth classification. PLATEAU and SLOWING
        // read the same with the signal on as with it off.
        listOf(StagnationStatus.PROGRESSING, StagnationStatus.PLATEAU, StagnationStatus.SLOWING)
            .forEach { status ->
                assertEquals(
                    "$status changed when wellness was raised",
                    verdict(status, fatiguePercent = 1f),
                    verdict(status, fatiguePercent = 1f, wellnessElevated = true, wellnessReliable = true)
                )
            }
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

    // ── the headline may not contradict the figure printed beside it ──────────────
    // The screen showed "PROGRESSING — block is working" directly above "1RM -8.1kg", and on
    // another period "REGRESSING" above "+6.2kg". Two causes, fixed separately: the word and the
    // kilos came from different statistics (now one reading), and the classification ORs volume
    // with strength so volume alone can reach a REGRESSING word (now named by the trigger).
    // These tests pin the second half — the first is arithmetic in the repository.

    @Test
    fun `a volume-driven regression does not call the strength regressed`() {
        // The real 12-week case: volume -23%, trend +6.2kg. Nothing about strength regressed.
        val result = verdict(
            StagnationStatus.REGRESSING,
            volumeChange = -23.2f,
            oneRMChangeKg = 6.2f,
            trigger = StagnationTrigger.VOLUME
        )

        assertFalse(
            "the headline must not lead with REGRESSING when the trend rose",
            result.headline.startsWith("REGRESSING")
        )
        assertTrue(result.headline.contains("VOLUME DOWN"))
        assertTrue("the trend figure belongs in the sentence", result.detail.contains("+6.2kg"))
        // A volume problem is not solved by deloading.
        assertFalse(result.detail.contains("Deload recommended"))
    }

    @Test
    fun `a strength-driven regression is still a regression`() {
        val result = verdict(
            StagnationStatus.REGRESSING,
            oneRMChangeKg = -7f,
            fatiguePercent = 8f,
            trigger = StagnationTrigger.STRENGTH
        )

        assertTrue(result.headline.startsWith("REGRESSING"))
        assertEquals(ReadinessTone.WARN, result.tone)
    }

    @Test
    fun `a volume-driven slowdown does not send the lifter after recovery`() {
        val result = verdict(
            StagnationStatus.SLOWING,
            volumeChange = -8f,
            oneRMChangeKg = 0.5f,
            trigger = StagnationTrigger.VOLUME
        )

        assertTrue(result.headline.contains("VOLUME DOWN"))
        assertFalse("nothing says recovery is the problem", result.detail.contains("sleep / stress"))
    }

    @Test
    fun `volume rising without the trend following is not called a working block`() {
        val result = verdict(
            StagnationStatus.PROGRESSING,
            volumeChange = 18f,
            oneRMChangeKg = 0.4f,
            trigger = StagnationTrigger.VOLUME
        )

        assertEquals(ReadinessTone.WARN, result.tone)
        assertFalse(result.detail.contains("Block is working"))
        assertTrue(result.headline.contains("MORE VOLUME"))
    }

    @Test
    fun `progress bought with high volume says so in the word, not only in the colour`() {
        // The tone stays WARN by decision — the warning is real. What changed is that the word
        // no longer reads as unqualified good news under a caution colour.
        val result = verdict(
            StagnationStatus.PROGRESSING,
            volumeChange = 31.5f,
            oneRMChangeKg = 20.9f,
            trigger = StagnationTrigger.BOTH
        )

        assertEquals(ReadinessTone.WARN, result.tone)
        assertTrue(result.headline.contains("HIGH VOLUME"))
    }

    @Test
    fun `no headline exceeds the status strip's measured single-line budget`() {
        // 35 characters, measured on a device capture: "REGRESSING — peak down, form intact"
        // rendered whole at exactly that length in the strip, which is maxLines = 1 with
        // ellipsis. Two strings shipped over the budget and truncated where nobody looked,
        // because neither of their states was ever captured. A unit test sees every state.
        val everyBranch = listOf(
            verdict(StagnationStatus.PROGRESSING, volumeChange = 5f),
            verdict(StagnationStatus.PROGRESSING, volumeChange = 20f, trigger = StagnationTrigger.BOTH),
            verdict(StagnationStatus.PROGRESSING, volumeChange = 20f, trigger = StagnationTrigger.VOLUME),
            verdict(StagnationStatus.PLATEAU, isHighVolume = true),
            verdict(StagnationStatus.PLATEAU, isHighVolume = false),
            verdict(StagnationStatus.SLOWING, inHighVolumeBlock = true),
            verdict(StagnationStatus.SLOWING, inHighVolumeBlock = false),
            verdict(StagnationStatus.SLOWING, trigger = StagnationTrigger.VOLUME),
            verdict(StagnationStatus.REGRESSING, trigger = StagnationTrigger.VOLUME),
            verdict(StagnationStatus.REGRESSING, fatiguePercent = 1f),
            verdict(
                StagnationStatus.REGRESSING, fatiguePercent = 1f,
                wellnessElevated = true, wellnessReliable = true
            ),
            verdict(StagnationStatus.REGRESSING, inHighVolumeBlock = true),
            verdict(StagnationStatus.REGRESSING, fatiguePercent = 8f),
            verdict(StagnationStatus.NO_DATA)
        )

        everyBranch.forEach { v ->
            assertTrue(
                "headline over 35 chars will truncate on device: \"${v.headline}\" (${v.headline.length})",
                v.headline.length <= 35
            )
        }
    }

    @Test
    fun `no detail exceeds the prose budget, including the fatigue phrase`() {
        // The verdict box wraps at roughly 33 characters per line. Nine branches sat between 46
        // and 105 characters and four at 114, 132, 160 and 172 — the same box asking for two
        // lines of attention in one state and five in another. The owner spotted the 160 on a
        // device, which is the only way an outlier like that gets found without a test.
        //
        // fatiguePercent is 8f throughout so the corroborated fatigue phrase is present: that is
        // the longest any branch renders, and measuring the short form would pass while the
        // shipped string overflowed.
        val everyBranch = listOf(
            verdict(StagnationStatus.PROGRESSING, volumeChange = 5f),
            verdict(StagnationStatus.PROGRESSING, volumeChange = 20f, trigger = StagnationTrigger.BOTH),
            verdict(StagnationStatus.PROGRESSING, volumeChange = 20f, trigger = StagnationTrigger.VOLUME),
            verdict(StagnationStatus.PLATEAU, isHighVolume = true),
            verdict(StagnationStatus.PLATEAU, isHighVolume = false),
            verdict(StagnationStatus.SLOWING, inHighVolumeBlock = true),
            verdict(StagnationStatus.SLOWING, inHighVolumeBlock = false),
            verdict(StagnationStatus.SLOWING, trigger = StagnationTrigger.VOLUME),
            verdict(StagnationStatus.REGRESSING, trigger = StagnationTrigger.VOLUME),
            verdict(StagnationStatus.REGRESSING, fatiguePercent = 1f),
            verdict(
                StagnationStatus.REGRESSING, fatiguePercent = 1f,
                wellnessElevated = true, wellnessReliable = true
            ),
            verdict(StagnationStatus.REGRESSING, inHighVolumeBlock = true),
            verdict(StagnationStatus.REGRESSING),
            verdict(StagnationStatus.NO_DATA)
        )

        everyBranch.forEach { v ->
            assertTrue(
                "detail over 115 chars: \"${v.detail}\" (${v.detail.length})",
                v.detail.length <= 115
            )
        }
    }

    @Test
    fun `the longest and shortest verdicts stay within one wrapped line of each other`() {
        // The budget alone would allow 46 and 115 to sit side by side. What the lifter actually
        // notices is the box changing size between periods, so the SPREAD is the thing to pin —
        // it was 126 characters (46 to 172) before this was measured.
        val rendered = listOf(
            verdict(StagnationStatus.PROGRESSING, volumeChange = 5f),
            verdict(StagnationStatus.PROGRESSING, volumeChange = 20f, trigger = StagnationTrigger.VOLUME),
            verdict(StagnationStatus.SLOWING, trigger = StagnationTrigger.VOLUME),
            verdict(StagnationStatus.REGRESSING, trigger = StagnationTrigger.VOLUME),
            verdict(StagnationStatus.REGRESSING, fatiguePercent = 1f),
            verdict(
                StagnationStatus.REGRESSING, fatiguePercent = 1f,
                wellnessElevated = true, wellnessReliable = true
            ),
            verdict(StagnationStatus.REGRESSING, inHighVolumeBlock = true)
        ).map { it.detail.length }

        val spread = rendered.max() - rendered.min()
        assertTrue("spread of $spread characters across the coaching branches", spread <= 70)
    }
}
