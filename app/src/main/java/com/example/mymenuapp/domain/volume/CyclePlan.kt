package com.example.mymenuapp.domain.volume

import com.example.mymenuapp.domain.BlockType

data class CycleWeek(
    val index: Int,          // 0..9 — scrubber-stop
    val block: BlockType,
    val weekInBlock: Int,
    val multiplier: Float,
    val baseRpe: Float
)

/** Strip-koder følger blockShortCode-konvention (ikke take(3)); exhaustive when tvinger kurateret kode. */
val BlockType.stripCode: String
    get() = when (this) {
        BlockType.ACCUMULATION -> "ACC"
        BlockType.INTENSIFICATION -> "INT"
        BlockType.PEAK -> "PEAK"
        BlockType.DELOAD -> "DEL"
    }

/** Stripen er SKEMA-RUM, ikke programmets historik; uger før markøren er inspicerbare, ikke trænede. */
object CyclePlan {

    /** Afledt af nextBlock (ADV-01 SSOT) — ingen privat dubletliste. Terminerer:
     *  nextBlock er total på et endeligt enum; kæden genbesøger en node ≤ |enum|+1. */
    val BLOCK_ORDER: List<BlockType> = buildList {
        var b = BlockType.ACCUMULATION
        while (b !in this) { add(b); b = b.nextBlock() }
    }

    val cycle: List<CycleWeek> = BLOCK_ORDER.flatMap { block ->
        (1..block.maxWeeks).map { w ->
            val cfg = block.weekConfig(w)
            CycleWeek(0, block, w, cfg.volumeMultiplier, cfg.baseRpe)
        }
    }.mapIndexed { i, w -> w.copy(index = i) }

    fun currentWeekIndex(blockType: BlockType, weekInBlock: Int, clamp: Boolean = false): Int? {
        val week = if (clamp) weekInBlock.coerceIn(1, blockType.maxWeeks) else weekInBlock
        return cycle.indexOfFirst { it.block == blockType && it.weekInBlock == week }
            .takeIf { it >= 0 }
    }
}
