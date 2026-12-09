package com.example.mymenuapp.ui.screens.training.volume

import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.volume.ChainOperator
import com.example.mymenuapp.domain.volume.EffectiveWeeklyTarget
import com.example.mymenuapp.domain.volume.LedgerRow
import com.example.mymenuapp.domain.volume.VolumeChain
import com.example.mymenuapp.domain.volume.VolumeRowStatus
import com.example.mymenuapp.domain.volume.VolumeTolerance
import com.example.mymenuapp.ui.theme.SignalRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VolumeStatusLabelTest {
    @Test fun `lig med target er On target`() =
        assertEquals("On target", volumeDeltaLabel(16, 16))

    @Test fun `over target navngiver overskuddet`() =
        assertEquals("+3 sets", volumeDeltaLabel(19, 16))

    @Test fun `under target baerer saet-forskellen`() =
        assertEquals("−4 sets", volumeDeltaLabel(12, 16))

    @Test fun `over target med et saet bruger ental set`() =
        assertEquals("+1 set", volumeDeltaLabel(17, 16))

    @Test fun `under target med et saet bruger ental set`() =
        assertEquals("−1 set", volumeDeltaLabel(15, 16))

    @Test fun `target nul giver no direct target`() {
        assertEquals("No direct target", volumeRowLabel(VolumeRowStatus.IN_BAND, 0, 0))
        assertEquals("3 sets · no direct target", volumeRowLabel(VolumeRowStatus.IN_BAND, 3, 0))
        assertEquals("1 set · no direct target", volumeRowLabel(VolumeRowStatus.IN_BAND, 1, 0))
    }

    @Test fun `baandstatus og delta staar som ét svar (B7-02)`() {
        assertEquals("In band · −4 sets", volumeRowLabel(VolumeRowStatus.IN_BAND, 12, 16))
        assertEquals("In band · On target", volumeRowLabel(VolumeRowStatus.IN_BAND, 16, 16))
        assertEquals("Above band · +5 sets", volumeRowLabel(VolumeRowStatus.OVER, 21, 16))
        assertEquals("Under band · −8 sets", volumeRowLabel(VolumeRowStatus.UNDER, 8, 16))
    }

    @Test fun `ingen raekke kalder sig In band uden at vaere i baandet`() {
        for (t in 2..36) {
            val band = VolumeTolerance.band(t)
            for (p in 0..60) {
                val status = VolumeTolerance.statusFor(p, t)
                val label = volumeRowLabel(status, p, t)
                assertEquals(
                    "planned=$p target=$t band=$band",
                    p in band,
                    label.startsWith("In band")
                )
            }
        }
    }

    @Test fun `en nul-raekke beholder nul saet som delta`() =
        assertEquals("Under band · 0 sets", volumeRowLabel(VolumeRowStatus.UNDER, 0, 16))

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

    @Test fun `uge-linjen viser volumen som procent og back-offs i ord (UX-021)`() {
        assertEquals(
            "Volume +40% · RPE 7.5 · 3 back-offs at 85%",
            cycleWeekLineText(BlockType.ACCUMULATION.weekConfig(3))
        )
        assertEquals(
            "Volume −10% · RPE 9",
            cycleWeekLineText(BlockType.INTENSIFICATION.weekConfig(3))
        )
        assertEquals(
            "Volume −45% · RPE 8.5",
            cycleWeekLineText(BlockType.PEAK.weekConfig(1))
        )
    }

    @Test fun `volumenfaktoren vises som ændring mod 1,0`() {
        assertEquals("+40%", volumeShiftLabel(1.40f))
        assertEquals("−10%", volumeShiftLabel(0.90f))
        assertEquals("0%", volumeShiftLabel(1.0f))
    }

    @Test fun `cockpittet navngiver kun Block sync og lader andre skemaer være (UX-015)`() {
        assertEquals(
            "Only Block sync exercises change: 0 of 5 exercises on Push. " +
                "Other exercises keep their own plan.",
            followsBlockText(
                BlockSyncSummary(
                    syncedCount = 0,
                    totalCount = 5,
                    dayName = "Push"
                )
            )
        )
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

    @Test fun `overshoot role signals amber for moderate overload and danger at 50 percent or more`() {
        assertEquals(SignalRole.WARNING, volumeOvershootRole(VolumeRowStatus.OVER, planned = 21, target = 16))
        assertEquals(SignalRole.DANGER, volumeOvershootRole(VolumeRowStatus.OVER, planned = 12, target = 5))
        assertEquals(SignalRole.DANGER, volumeOvershootRole(VolumeRowStatus.OVER, planned = 24, target = 16))
        assertEquals(SignalRole.NEUTRAL, volumeOvershootRole(VolumeRowStatus.IN_BAND, planned = 19, target = 16))
        assertEquals(SignalRole.NEUTRAL, volumeOvershootRole(VolumeRowStatus.UNDER, planned = 8, target = 16))
    }

    @Test fun `supplier muscle summary tracks initial to live sets and band status`() {
        assertEquals(
            "Chest: 12 → 14 / 16 sets · In band",
            supplierMuscleSummary("Chest", initialPlanned = 12, livePlanned = 14, target = 16, VolumeRowStatus.IN_BAND)
        )
        assertEquals(
            "Chest: 12 / 16 sets · In band",
            supplierMuscleSummary("Chest", initialPlanned = 12, livePlanned = 12, target = 16, VolumeRowStatus.IN_BAND)
        )
        assertEquals(
            "Chest: 12 → 21 / 16 sets · Above band",
            supplierMuscleSummary("Chest", initialPlanned = 12, livePlanned = 21, target = 16, VolumeRowStatus.OVER)
        )
    }

    @Test fun `target calculation example formats user numbers and picks active muscle`() {
        val exampleText = targetCalculationExampleText(
            TargetCalculationExample("Chest", baseline = 12, blockMultiplier = 1.40f, rotationDays = 8, target = 19)
        )
        assertEquals("Chest: 12 × 1.40 × (8÷7) = 19 sets", exampleText)

        assertNull(targetCalculationExample(emptyList(), blockMultiplier = 1.40f, rotationDays = 8))
        val row = ledgerRow(planned = 12, target = 19)
        val picked = targetCalculationExample(listOf(row), blockMultiplier = 1.40f, rotationDays = 8)
        assertEquals("Chest", picked!!.muscleName)
        assertEquals(19, picked.target)
    }

    @Test fun `actual names the selected week and shows a dash without data`() {
        assertEquals("Actual 12", actualWeekLabel(12))
        assertEquals("Actual —", actualWeekLabel(null))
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

    @Test fun `baandkanten tegnes kun uden for fyldet (B7-01)`() {
        val edges = volumeBandEdges(25)
        // 21/25 ligger i båndet: venstre kant er dækket af fyldet, højre er fri.
        val inBandFill = volumeBarFillFraction(21, 25)
        assertFalse(volumeBandEdgeVisible(edges.left, inBandFill))
        assertTrue(volumeBandEdgeVisible(edges.right, inBandFill))
        // 25/25: samme billede; 40/25 fylder forbi begge kanter.
        assertFalse(volumeBandEdgeVisible(edges.left, volumeBarFillFraction(25, 25)))
        assertTrue(volumeBandEdgeVisible(edges.right, volumeBarFillFraction(25, 25)))
        assertFalse(volumeBandEdgeVisible(edges.right, volumeBarFillFraction(40, 25)))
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
