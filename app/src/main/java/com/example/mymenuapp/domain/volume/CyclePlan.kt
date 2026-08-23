package com.example.mymenuapp.domain.volume

import com.example.mymenuapp.domain.BlockType

data class CycleWeek(
    val index: Int,          // 0..9 — scrubber-stop
    val block: BlockType,
    val weekInBlock: Int,
    val multiplier: Float,
    val baseRpe: Float
)

/**
 * Strip-koder følger builderens blockShortCode-konvention — ikke take(3)
 * (som gav "PEA"/"DEL"). Exhaustive when: ny BlockType = compile-error,
 * tvinger kurateret kode (samme mønster som muscleShortCode).
 */
val BlockType.stripCode: String
    get() = when (this) {
        BlockType.ACCUMULATION -> "ACC"
        BlockType.INTENSIFICATION -> "INT"
        BlockType.PEAK -> "PEAK"
        BlockType.DELOAD -> "DELOAD"
    }

/**
 * Stripen er SKEMA-RUM, ikke programmets historik. Aktuel-uge-markør udledes
 * af (blockType, weekInBlock) uden antagelse om startpunkt; uger før markøren
 * er inspicerbare, ikke trænede.
 */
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

    /** Bloksegmenter til strip-etiketter — afledt, ingen hardcodede indekser. */
    val blockSegments: List<Pair<String, IntRange>> = BLOCK_ORDER.mapIndexed { bi, b ->
        val start = BLOCK_ORDER.take(bi).sumOf { it.maxWeeks }
        b.stripCode to (start until (start + b.maxWeeks))
    }

    fun currentWeekIndex(blockType: BlockType, weekInBlock: Int): Int? =
        cycle.indexOfFirst { it.block == blockType && it.weekInBlock == weekInBlock }
            .takeIf { it >= 0 }
}
