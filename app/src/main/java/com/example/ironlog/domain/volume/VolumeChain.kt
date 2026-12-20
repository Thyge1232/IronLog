package com.example.ironlog.domain.volume

import com.example.ironlog.domain.volume.EffectiveWeeklyTarget.ClampVerdict

// Displayed chain factor, omitted iff value == 1.00f because it is arithmetically neutral (x * 1.00f == x).
data class NamedFactor(val label: String, val value: Float)

enum class ChainOperator { EXACT, ROUNDED, CLAMP_HIGH, CLAMP_LOW }

// Structured chain whose operator is computed by the factory; rawProduct is the product of displayed factors, omitted factors are exactly 1.00f, and clamp wording ("ceiling"/"floor") belongs to the UI rather than this type.
data class VolumeChain(
    val baseline: Int,
    val factors: List<NamedFactor>,
    val rawProduct: Float,
    val target: Int,
    val operator: ChainOperator,
    val clampVerdict: ClampVerdict
)

object VolumeChainFactory {
    fun build(
        baseline: Int,
        blockMultiplier: Float,
        rotationFactor: Float,                  // Same instance passed to effective()
        result: EffectiveWeeklyTarget.TargetResult
    ): VolumeChain {
        val factors = buildList {
            if (blockMultiplier != 1.00f) add(NamedFactor("Block", blockMultiplier))
            if (rotationFactor != 1.00f) add(NamedFactor("Rot", rotationFactor))
        }
        val raw = factors.fold(baseline.toFloat()) { acc, f -> acc * f.value }
        val op = when (result.clampVerdict) {
            ClampVerdict.HIGH -> ChainOperator.CLAMP_HIGH
            ClampVerdict.LOW -> ChainOperator.CLAMP_LOW
            ClampVerdict.NONE ->
                if (raw == result.target.toFloat()) ChainOperator.EXACT
                else ChainOperator.ROUNDED
        }
        return VolumeChain(baseline, factors, raw, result.target, op, result.clampVerdict)
    }
}
