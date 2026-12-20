package com.example.ironlog.ui.screens.training.volume

import com.example.ironlog.domain.volume.CyclePlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Renderer proportionality: hgt/multiplier is constant across the cycle, with strictly proportional bars and no min-normalisation.
class CycleStripProportionTest {

    private val canvasHeight = 56f   // CycleStrip's canvas height

    @Test
    fun `height over multiplier is constant across the whole cycle`() {
        val maxM = CyclePlan.cycle.maxOf { it.multiplier }
        val ratios = CyclePlan.cycle.map { wk ->
            barHeightFor(wk.multiplier, maxM, canvasHeight) / wk.multiplier
        }
        val first = ratios.first()
        ratios.forEachIndexed { i, r ->
            assertEquals("uge $i", first, r, 0.0001f)
        }
    }

    @Test
    fun `a higher multiplier always draws a higher bar - schema monotonicity`() {
        val maxM = CyclePlan.cycle.maxOf { it.multiplier }
        for (i in CyclePlan.cycle.indices) {
            for (j in CyclePlan.cycle.indices) {
                val mi = CyclePlan.cycle[i].multiplier
                val mj = CyclePlan.cycle[j].multiplier
                if (mi > mj) {
                    assertTrue(
                        "uge ${CyclePlan.cycle[i].index} (×$mi) skal være højere end uge ${CyclePlan.cycle[j].index} (×$mj)",
                        barHeightFor(mi, maxM, canvasHeight) > barHeightFor(mj, maxM, canvasHeight)
                    )
                }
            }
        }
    }

    @Test
    fun `the heaviest week reaches seventy percent of the canvas`() {
        val maxM = CyclePlan.cycle.maxOf { it.multiplier }
        assertEquals(canvasHeight * 0.70f, barHeightFor(maxM, maxM, canvasHeight), 0.0001f)
    }

    @Test
    fun `a zero max multiplier draws no bar instead of dividing by zero`() {
        // Not in the schema today — a future x0.00 week must not crash drawing.
        assertEquals(0f, barHeightFor(0f, 0f, canvasHeight), 0f)
        assertEquals(0f, barHeightFor(0.5f, 0f, canvasHeight), 0f)
    }
}
