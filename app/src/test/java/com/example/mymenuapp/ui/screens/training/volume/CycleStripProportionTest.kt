package com.example.mymenuapp.ui.screens.training.volume

import com.example.mymenuapp.domain.volume.CyclePlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T9 — renderer-proportionalitet: hgt/multiplier er konstant over hele cyklussen
 * (strikt proportionale søjler, ingen min-normalisering). Schema-monotonicitet
 * dokumenteres som schema-ejet egenskab: højere multiplier → højere søjle.
 */
class CycleStripProportionTest {

    private val canvasHeight = 56f   // CycleStrip's canvas-højde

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
        // 21:03-revisionen ændrede konstanten 0.72 → 0.70.
        val maxM = CyclePlan.cycle.maxOf { it.multiplier }
        assertEquals(canvasHeight * 0.70f, barHeightFor(maxM, maxM, canvasHeight), 0.0001f)
    }

    @Test
    fun `a zero max multiplier draws no bar instead of dividing by zero`() {
        // Findes ikke i schemaet i dag — en fremtidig ×0.00-uge må ikke crashe tegningen.
        assertEquals(0f, barHeightFor(0f, 0f, canvasHeight), 0f)
        assertEquals(0f, barHeightFor(0.5f, 0f, canvasHeight), 0f)
    }
}
