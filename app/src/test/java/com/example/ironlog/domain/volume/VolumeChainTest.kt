package com.example.ironlog.domain.volume

import com.example.ironlog.domain.volume.EffectiveWeeklyTarget.ClampVerdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Unclamped: target equals the rounded chain; clamped: target sits on the boundary while the raw product exceeds it.
class VolumeChainTest {

    @Test
    fun `an exact product reconstructs the target`() {
        val result = EffectiveWeeklyTarget.effective(10, 10, 1.4f, 1.0f)
        assertEquals(14, result.target)
        assertEquals(ClampVerdict.NONE, result.clampVerdict)
        val chain = VolumeChainFactory.build(10, 1.4f, 1.0f, result)
        assertEquals(ChainOperator.EXACT, chain.operator)
        assertEquals(14f, chain.rawProduct, 0.0001f)
    }

    @Test
    fun `rounding marks the chain rounded`() {
        // 10 × 1.4 × 0.86 = 12.04 → target 12: the raw product carries the truth, the target is rounded.
        val result = EffectiveWeeklyTarget.effective(10, 10, 1.4f, 0.86f)
        assertEquals(12, result.target)
        val chain = VolumeChainFactory.build(10, 1.4f, 0.86f, result)
        assertEquals(ChainOperator.ROUNDED, chain.operator)
        assertEquals(12.04f, chain.rawProduct, 0.0001f)
        assertEquals(2, chain.factors.size)
    }

    @Test
    fun `a high clamp lands on the boundary with the product above it`() {
        val result = EffectiveWeeklyTarget.effective(30, 30, 2.0f, 1.0f)
        assertEquals(EffectiveWeeklyTarget.CLAMP_MAX, result.target)
        val chain = VolumeChainFactory.build(30, 2.0f, 1.0f, result)
        assertEquals(ChainOperator.CLAMP_HIGH, chain.operator)
        assertTrue(chain.rawProduct > EffectiveWeeklyTarget.CLAMP_MAX)
    }

    @Test
    fun `a low clamp lands on the boundary with the product below it`() {
        val result = EffectiveWeeklyTarget.effective(4, 4, 0.1f, 1.0f)
        assertEquals(EffectiveWeeklyTarget.CLAMP_MIN, result.target)
        val chain = VolumeChainFactory.build(4, 0.1f, 1.0f, result)
        assertEquals(ChainOperator.CLAMP_LOW, chain.operator)
        assertTrue(chain.rawProduct < EffectiveWeeklyTarget.CLAMP_MIN)
    }

    @Test
    fun `a factor of one is not shown`() {
        val result = EffectiveWeeklyTarget.effective(10, 10, 1.0f, 1.0f)
        val chain = VolumeChainFactory.build(10, 1.0f, 1.0f, result)
        assertTrue(chain.factors.isEmpty())
        assertEquals(ChainOperator.EXACT, chain.operator)
    }
}
