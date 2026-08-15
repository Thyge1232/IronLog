package com.example.mymenuapp.domain

import com.example.mymenuapp.data.repository.StagnationReading
import com.example.mymenuapp.data.repository.StagnationStatus

/**
 * The active program's lifts, counted by outcome.
 *
 * [judged] is the denominator the line prints, and it is *lifts that could be judged* — not lifts
 * in the program. A lift whose reading has no baseline falls out of both numbers, so a program
 * that was just rebuilt says "4 of 6" while holding nine slots.
 */
data class BlockOutcomeTally(
    val progressing: Int = 0,
    val flat: Int = 0,
    val down: Int = 0
) {
    val judged: Int get() = progressing + flat + down
}

/**
 * One statement about the whole block, from the per-lift verdicts the app already computes.
 *
 * Owner's form, 2026-08-15: **count the lifts.** It states what happened per lift and leaves the
 * conclusion to the lifter — no deload wording, no recommendation (standing owner rule,
 * 2026-08-14). Nothing here re-defines stagnation: the statuses come from `detectStagnation`.
 */
object BlockOutcome {

    /**
     * Characters, MEASURED: the line wraps at 64 at the real Coach's Corner width (327dp,
     * bodySmall, 393dp/440dpi), so 63 fit on one. 60 keeps three characters of headroom, and the
     * formatter's own worst case — three two-digit counts — is 51. `BlockOutcomeLineTest` renders
     * it; the other two budgets on this screen were measured on device captures and both shipped
     * over budget once, so this one is measured where the phone is not needed.
     */
    const val LINE_BUDGET = 60

    /**
     * Four of the six [StagnationStatus] values are outcomes; the owner's form has three words, so
     * SLOWING joins REGRESSING under "down".
     *
     * Not "flat": SLOWING fires on a volume or trend figure that has moved DOWN past a threshold,
     * and calling that flat would report a decline as stability. A fourth word ("1 slowing") was
     * the alternative — dropped because it splits a distinction the lifter cannot act on at
     * program level, which is the level this line speaks at.
     */
    fun tally(readings: List<StagnationReading>): BlockOutcomeTally {
        var progressing = 0
        var flat = 0
        var down = 0
        readings.forEach { reading ->
            when (reading.status) {
                StagnationStatus.PROGRESSING -> progressing++
                StagnationStatus.PLATEAU -> flat++
                StagnationStatus.SLOWING, StagnationStatus.REGRESSING -> down++
                // No baseline, no verdict. Counted in neither number — see BlockOutcomeTally.
                StagnationStatus.NO_DATA, StagnationStatus.INSUFFICIENT_DATA -> Unit
            }
        }
        return BlockOutcomeTally(progressing, flat, down)
    }

    /**
     * The line, or null when nothing could be judged — no line and no placeholder, the same rule
     * `formatRecency` and PR-12's line follow.
     *
     * Zero categories are omitted: with the denominator present, "6 of 6 lifts progressing" says
     * everything ", 0 flat, 0 down" would.
     */
    fun line(tally: BlockOutcomeTally): String? {
        if (tally.judged == 0) return null
        val noun = if (tally.judged == 1) "lift" else "lifts"
        return buildString {
            append("Block: ${tally.progressing} of ${tally.judged} $noun progressing")
            if (tally.flat > 0) append(", ${tally.flat} flat")
            if (tally.down > 0) append(", ${tally.down} down")
        }
    }
}
