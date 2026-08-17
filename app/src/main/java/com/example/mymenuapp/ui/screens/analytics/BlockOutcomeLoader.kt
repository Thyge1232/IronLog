package com.example.mymenuapp.ui.screens.analytics

import com.example.mymenuapp.data.repository.AnalyticsRepository
import com.example.mymenuapp.data.repository.ExerciseRepository
import com.example.mymenuapp.data.repository.TrainingProgramRepository
import com.example.mymenuapp.domain.BlockLift
import com.example.mymenuapp.domain.BlockOutcome
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * The block verdict and the lifts behind it, or nothing at all.
 *
 * [line] is null when no lift could be judged — no active program, or no lift with a baseline.
 * [lifts] is empty when every judged lift is progressing: no list and no placeholder, the same
 * rule `BlockOutcome.line` follows for the verdict itself.
 */
data class BlockOutcomeState(
    val line: String? = null,
    val lifts: List<BlockLift> = emptyList()
)

/**
 * PR-04's count and PR-14's names, from the one pass over the program that produces both.
 *
 * Lifted out of `AnalyticsViewModel` so the query count can be asserted (BL-03/AC3) — the
 * ViewModel's only public surface is `onEvent`, and its `init` makes it the wrong seam for a test
 * about how many times a DAO is called. Same shape and same reason as `WorkoutPageLoader`.
 *
 * Sequential, and measured rather than assumed: 20 lifts x 3 queries is 19 ms on the 1-year window
 * against a 7,800-set history (SQLite, the shipping SQL — see the implementation log). `async` over
 * the lifts would buy that back and is not worth a second concurrency path here. The names cost ONE
 * more query for the whole program, not one per lift.
 *
 * Called on the IO dispatcher by `loadInsights`; nothing else calls it.
 */
class BlockOutcomeLoader @Inject constructor(
    private val trainingProgramRepository: TrainingProgramRepository,
    private val analyticsRepository: AnalyticsRepository,
    private val exerciseRepository: ExerciseRepository
) {

    /**
     * [weeks] and [inDeload] are the card's own — the period from the picker, the deload flag from
     * the active block — because a different window would judge the block against something other
     * than what the lifter is looking at.
     */
    suspend fun load(programId: Long?, weeks: Int, inDeload: Boolean): BlockOutcomeState {
        // No active program, no verdict. Not a placeholder — absent data does not get its own text.
        if (programId == null) return BlockOutcomeState()

        val liftIds = trainingProgramRepository.getDaysWithSlotsForProgram(programId).first()
            .flatMap { it.slots }
            .map { it.exerciseId }
            .distinct()
        // Every distinct lift in the program, main or accessory: isMainLift is progression
        // mechanics, not what the program consists of.
        val readings = liftIds.map { id ->
            analyticsRepository.detectStagnation(
                exerciseId = id,
                weeks = weeks,
                expectVolumeDrop = inDeload
            )
        }

        val tally = BlockOutcome.tally(readings)
        val line = BlockOutcome.line(tally) ?: return BlockOutcomeState()
        // The list is exactly the lifts the verdict already counted as flat or down (BL-Q1), so
        // when both are zero there is nothing to name and no reason to ask for names.
        if (tally.flat + tally.down == 0) return BlockOutcomeState(line)

        val names = exerciseRepository.getExercisesByIds(liftIds.toSet())
            .associate { it.id to it.name }
        return BlockOutcomeState(line, BlockOutcome.notProgressing(liftIds, readings, names))
    }
}
