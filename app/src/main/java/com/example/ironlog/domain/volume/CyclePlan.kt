package com.example.ironlog.domain.volume

import com.example.ironlog.domain.BlockType

data class CycleWeek(
    val index: Int,          // 0..9 — scrubber-stop
    val block: BlockType,
    val weekInBlock: Int,
    val multiplier: Float,
    val baseRpe: Float
)

// Strip codes follow the blockShortCode convention (not take(3)); exhaustive when enforces a curated code.
val BlockType.stripCode: String
    get() = when (this) {
        BlockType.ACCUMULATION -> "ACC"
        BlockType.INTENSIFICATION -> "INT"
        BlockType.PEAK -> "PEAK"
        BlockType.DELOAD -> "DEL"
    }

// The strip is PLAN SPACE, not program history; weeks before the marker are inspectable, not trained.
object CyclePlan {

    // Derived from nextBlock; no private duplicate list. Terminates because nextBlock is total over a finite enum and the chain revisits a node within |enum|+1 steps.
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
