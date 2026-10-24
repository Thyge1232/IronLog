package com.example.mymenuapp.domain

import com.example.mymenuapp.data.local.BlockSetRow
import java.time.LocalDate

enum class BlockProgress { PROGRESSING, HOLDING, REGRESSING }

data class BlockVerdict(
    val blockType: BlockType,
    val sessionCount: Int,
    val weekCount: Int,
    val up: Int,
    val flat: Int,
    val down: Int,
    val averageRpe: Float?,
    val progress: BlockProgress
)

object BlockVerdictCalculator {

    private const val E1RM_DELTA_KG = 1.0

    fun calculate(rows: List<BlockSetRow>, keyLiftIds: Collection<Long>): BlockVerdict? {
        val blocks = splitBlocks(rows)
        // The newest block is still in progress; only the one before it is complete.
        val block = blocks.getOrNull(blocks.size - 2) ?: return null

        val weeks = block.mapNotNull { it.weekInBlock }
        val firstWeek = weeks.minOrNull()
        val lastWeek = weeks.maxOrNull()
        val weekCount = if (firstWeek != null && lastWeek != null) {
            lastWeek - firstWeek + 1
        } else {
            block.map { weekStart(it.date) }.distinct().size
        }

        val blockSets = block.flatMap { it.sets }
        var up = 0
        var flat = 0
        var down = 0
        keyLiftIds.forEach { exerciseId ->
            val liftSets = blockSets.filter { it.exerciseId == exerciseId }
            val before = bestE1rm(liftSets, firstWeek)
            val after = bestE1rm(liftSets, lastWeek)
            if (before != null && after != null) {
                val delta = after - before
                when {
                    delta >= E1RM_DELTA_KG -> up++
                    delta <= -E1RM_DELTA_KG -> down++
                    else -> flat++
                }
            }
        }

        val compared = up + flat + down
        val progress = when {
            compared == 0 -> BlockProgress.HOLDING
            down * 2 >= compared -> BlockProgress.REGRESSING
            up > down && up * 2 > compared -> BlockProgress.PROGRESSING
            else -> BlockProgress.HOLDING
        }

        val hardRpes = blockSets
            .filter { HardSetConstants.isHardSet(it.rpe) }
            .map { it.rpe ?: 8.0f }

        return BlockVerdict(
            blockType = block.first().blockType,
            sessionCount = block.size,
            weekCount = weekCount,
            up = up,
            flat = flat,
            down = down,
            averageRpe = hardRpes.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
            progress = progress
        )
    }

    private fun splitBlocks(rows: List<BlockSetRow>): List<List<Session>> {
        val sessions = rows
            .filter { !it.blockType.isNullOrBlank() }
            .groupBy { it.workoutId }
            .mapNotNull { (workoutId, sets) ->
                val first = sets.first()
                val blockType = BlockType.entries.firstOrNull {
                    it.name.equals(first.blockType, ignoreCase = true)
                } ?: return@mapNotNull null
                Session(workoutId, first.scheduledDate, blockType, first.weekInBlock, sets)
            }
            .sortedWith(compareBy<Session> { it.date }.thenBy { it.workoutId })

        val blocks = mutableListOf<MutableList<Session>>()
        sessions.forEach { session ->
            val current = blocks.lastOrNull()
            if (current != null && continues(current.last(), session)) {
                current.add(session)
            } else {
                blocks.add(mutableListOf(session))
            }
        }
        return blocks
    }

    private fun continues(previous: Session, next: Session): Boolean =
        previous.blockType == next.blockType &&
            (previous.weekInBlock == null ||
                next.weekInBlock == null ||
                next.weekInBlock >= previous.weekInBlock)

    private fun bestE1rm(sets: List<BlockSetRow>, week: Int?): Double? =
        week?.let { blockWeek ->
            sets.filter { it.weekInBlock == blockWeek }
                .maxOfOrNull { OneRMCalculator.estimate1RM(it.weight, it.reps, it.rpe) }
        }

    private fun weekStart(date: LocalDate): LocalDate =
        date.minusDays((date.dayOfWeek.value - 1).toLong())

    private data class Session(
        val workoutId: Long,
        val date: LocalDate,
        val blockType: BlockType,
        val weekInBlock: Int?,
        val sets: List<BlockSetRow>
    )
}
