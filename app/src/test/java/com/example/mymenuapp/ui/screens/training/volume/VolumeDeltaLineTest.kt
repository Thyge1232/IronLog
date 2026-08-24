package com.example.mymenuapp.ui.screens.training.volume

import com.example.mymenuapp.data.models.MuscleGroup
import com.example.mymenuapp.domain.BlockType
import com.example.mymenuapp.domain.volume.CycleWeek
import com.example.mymenuapp.domain.volume.DayInput
import com.example.mymenuapp.domain.volume.LedgerRow
import com.example.mymenuapp.domain.volume.PlannedVolumeCalculator
import com.example.mymenuapp.domain.volume.ProgramVolumeInputs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VolumeDeltaLineTest {
    private val w1 = CycleWeek(0, BlockType.ACCUMULATION, 1, 1.10f, 7.5f)
    private val w3 = CycleWeek(2, BlockType.ACCUMULATION, 3, 1.40f, 7.5f)

    private fun rows(week: CycleWeek): List<LedgerRow> {
        val inputs = ProgramVolumeInputs(
            days = listOf(DayInput(1L, "Day 1", 0, isRestDay = false)),
            slots = emptyList(),
            restDaysPerRotation = -1,
            blockType = BlockType.ACCUMULATION,
            weekInBlock = week.weekInBlock,
            hiddenMuscles = MuscleGroup.entries
                .filter { it != MuscleGroup.QUADS && it != MuscleGroup.CHEST }.toSet()
        )
        return PlannedVolumeCalculator.computeLedger(
            inputs, mapOf(MuscleGroup.QUADS to 10, MuscleGroup.CHEST to 4), week
        )
    }

    @Test fun `sæt-delta er heltalsforskel på summerede mål`() {
        val delta = computeDeltaLine(rows(w3), rows(w1), w1)!!
        assertEquals(2, rows(w3).size)                      // fixture-sanity
        assertEquals(20, delta.totalTargets)                // round(10×1,40)=14 + round(4×1,40)=6
        assertEquals(15, delta.week1Total)                  // round(10×1,10)=11 + round(4×1,10)=4
        assertEquals(5, delta.setDelta)
        assertEquals(1.10f, delta.week1Multiplier)
    }

    @Test fun `tom række-liste giver null`() =
        assertNull(computeDeltaLine(emptyList(), rows(w1), w1))

    @Test fun `procentfælden dokumenteret - rå ratio afviger fra afrundede summer`() {
        // 1,40/1,10 − 1 = 27,3 %; 20/15 − 1 = 33,3 %; sæt-deltaet er +5.
        // Ingen procent vises længere, netop fordi tre læsninger gav tre forventninger (A2-2).
        assertEquals(5, computeDeltaLine(rows(w3), rows(w1), w1)!!.setDelta)
    }
}
