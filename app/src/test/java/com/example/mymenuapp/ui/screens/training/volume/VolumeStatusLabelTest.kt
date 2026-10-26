package com.example.mymenuapp.ui.screens.training.volume

import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.volume.ChainOperator
import com.example.mymenuapp.domain.volume.EffectiveWeeklyTarget
import com.example.mymenuapp.domain.volume.LedgerRow
import com.example.mymenuapp.domain.volume.VolumeChain
import com.example.mymenuapp.domain.volume.VolumeTolerance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VolumeStatusLabelTest {
    @Test fun `lig med target er On target`() =
        assertEquals("On target", volumeDeltaLabel(16, 16))

    @Test fun `over target navngiver overskuddet`() =
        assertEquals("+3 above target", volumeDeltaLabel(19, 16))

    @Test fun `under target baerer saet-forskellen`() =
        assertEquals("−4 sets", volumeDeltaLabel(12, 16))

    @Test fun `On target siges kun ved nul forskel`() {
        for (t in 2..36) for (p in 0..60) {
            if (p != t) assertFalse(volumeDeltaLabel(p, t) == "On target")
        }
    }

    @Test fun `minus er altid U+2212, aldrig bindestreg`() {
        for (t in 2..36) for (p in 0..60) {
            assertFalse(volumeDeltaLabel(p, t).contains('-'))
        }
    }

    @Test fun `zero volume row names the count instead of three letter codes`() {
        assertEquals("9 muscles with no volume", zeroVolumeSummary(9))
        assertEquals("1 muscle with no volume", zeroVolumeSummary(1))
    }

    @Test fun `in band names the tolerance in words`() {
        assertEquals("2 muscles in band (±20%, rounded outward)", inBandSummary(2))
        assertEquals("0 muscles in band (±20%, rounded outward)", inBandSummary(0))
    }

    @Test fun `et per-muskel-mål er baseline gange blok gange rotation`() {
        val r = EffectiveWeeklyTarget.effective(20, 20, 1.4f, 0.9f)
        assertEquals(25, r.target)
        assertEquals(EffectiveWeeklyTarget.ClampVerdict.NONE, r.clampVerdict)
    }

    @Test fun `loft og gulv gør summen af mål til andet end baseline gange blok`() {
        // UX-11: "×1,40× baseline" er ikke en gyldig udledning af totalen — hver muskel clampes.
        assertEquals(36, EffectiveWeeklyTarget.effective(40, 40, 1.4f, 1.0f).target)
        assertEquals(2, EffectiveWeeklyTarget.effective(1, 1, 1.0f, 1.0f).target)
    }

    @Test fun `over target fill passes the tick and under stops before it`() {
        assertTrue(volumeBarFillFraction(19, 16) > 0.8f)
        assertTrue(volumeBarFillFraction(12, 16) < 0.8f)
        assertEquals(1f, volumeBarFillFraction(40, 16))
    }

    @Test fun `et LedgerRow med target over nul faar to forskellige baandkanter`() {
        val row = ledgerRow(planned = 25, target = 25)
        val edges = volumeBandEdges(row.chain.target)
        assertTrue(edges.left > 0f)
        assertTrue(edges.right > edges.left)
        assertTrue(edges.right <= 1f)
        assertEquals(0.64f, edges.left, 0.0001f)
        assertEquals(0.96f, edges.right, 0.0001f)
    }

    private fun ledgerRow(planned: Int, target: Int): LedgerRow = LedgerRow(
        muscle = MuscleGroup.CHEST,
        baseline = target,
        isDefaultBaseline = true,
        chain = VolumeChain(
            baseline = target,
            factors = emptyList(),
            rawProduct = target.toFloat(),
            target = target,
            operator = ChainOperator.EXACT,
            clampVerdict = EffectiveWeeklyTarget.ClampVerdict.NONE
        ),
        planned = planned,
        suppliers = emptyList(),
        status = VolumeTolerance.statusFor(planned, target),
        deltaPercent = 0
    )
}
