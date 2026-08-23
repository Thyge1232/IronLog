package com.example.mymenuapp.domain.volume

import com.example.mymenuapp.domain.volume.EffectiveWeeklyTarget.ClampVerdict

/** Vist kædeled. Udelades iff value == 1.00f — aritmetisk neutral (x * 1.00f == x). */
data class NamedFactor(val label: String, val value: Float)

enum class ChainOperator { EXACT, ROUNDED, CLAMP_HIGH, CLAMP_LOW }

/**
 * Struktureret kæde; operator beregnes af fabrikken, UI mapper kun til tegn.
 * rawProduct er produktet af de VISTE led; udeladte led er præcis 1.00f, så
 * produktet af viste led == det interne produkt, eksakt.
 * VolumeChain ejer INGEN tal — clamp-annotation er ordet ("loft"/"gulv"), ikke grænsen.
 */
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
        rotationFactor: Float,                  // samme instans som effective() fik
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
