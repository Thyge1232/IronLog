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
 * PR-14: one of the lifts the verdict counted as flat or down, by name.
 *
 * [status] keeps the distinction the [label] merges — splitting SLOWING from REGRESSING in the
 * list is a label change here and nothing else, no new data (BL-Q3).
 */
data class BlockLift(
    val exerciseId: Long,
    val name: String,
    val status: StagnationStatus
) {
    /**
     * The same word the line uses for this lift, so the row cannot say something the verdict
     * above it does not — `down` covers SLOWING and REGRESSING exactly as [BlockOutcome.tally]
     * counts them.
     */
    val label: String
        get() = when (status) {
            StagnationStatus.PLATEAU -> "flat"
            StagnationStatus.SLOWING, StagnationStatus.REGRESSING -> "down"
            // [BlockOutcome.notProgressing] is the only constructor and admits three statuses.
            // Kept exhaustive so a new StagnationStatus is a compile error here too.
            StagnationStatus.PROGRESSING,
            StagnationStatus.NO_DATA,
            StagnationStatus.INSUFFICIENT_DATA -> ""
        }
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
     * Characters, MEASURED — re-measured against the Whole Body card in BTB-01, where the line now
     * lives. `BlockOutcomeLineTest` reads the width off the shipping layout instead of deriving it,
     * and gets **328.7dp**, not the 327 PR-04 worked out by hand: a `Surface`'s BorderStroke draws
     * inside its own bounds and insets nothing, so the two 1dp borders were subtracted twice over.
     * The box is wider than the budget was set against, which is why the correction moves nothing.
     *
     * What did move is the slack. Dropping the `Block:` prefix took the formatter's worst case —
     * three two-digit counts — from 51 characters to 44, and it now renders on ONE line where two
     * were allowed. Those seven characters stay headroom rather than becoming room for new text.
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
     *
     * No `Block:` prefix (owner, 2026-08-17). It was compensating for a program-wide line sitting on
     * the Exercise tab; on Whole Body the tab states the scope, the same argument that retired
     * "Whole-Body Balance" one card below.
     */
    fun line(tally: BlockOutcomeTally): String? {
        if (tally.judged == 0) return null
        val noun = if (tally.judged == 1) "lift" else "lifts"
        return buildString {
            append("${tally.progressing} of ${tally.judged} $noun progressing")
            if (tally.flat > 0) append(", ${tally.flat}${NBSP}flat")
            if (tally.down > 0) append(", ${tally.down}${NBSP}down")
        }
    }

    /**
     * PR-14: the lifts behind the DOWN count, worst first.
     *
     * BL-Q1 (owner, 2026-08-19): a flat lift gets no row. The rows are what is falling, not
     * everything that failed to rise, so they are a subset of the tally rather than all of its
     * non-progressing half — [tally] still counts flat.
     *
     * [liftIds] and [readings] are the same list in the same order — the pairing the verdict used
     * to compute and throw away. A lift whose name is missing from [names] is dropped rather than
     * shown as an id.
     */
    fun notProgressing(
        liftIds: List<Long>,
        readings: List<StagnationReading>,
        names: Map<Long, String>
    ): List<BlockLift> = liftIds.zip(readings)
        .mapNotNull { (id, reading) ->
            if (fallRank(reading.status) == null) null
            else names[id]?.let { BlockLift(id, it, reading.status) }
        }
        .sortedWith(compareBy({ fallRank(it.status) }, { it.name }))

    /**
     * How far down, for ordering — or null for a status that gets no row.
     *
     * Regressing before slowing even though both print "down": the order is what the lifter reads
     * first, and it survives the two being told apart later.
     */
    private fun fallRank(status: StagnationStatus): Int? = when (status) {
        StagnationStatus.REGRESSING -> 0
        StagnationStatus.SLOWING -> 1
        // BL-Q1: flat gets no row. Still counted by [tally]; the list is only what is falling.
        StagnationStatus.PLATEAU,
        // No baseline, no verdict — and no row. Same rule as [tally], which counts these in
        // neither number.
        StagnationStatus.PROGRESSING,
        StagnationStatus.NO_DATA,
        StagnationStatus.INSUFFICIENT_DATA -> null
    }

    /**
     * The space that holds a count to the category it counts.
     *
     * At `font_scale` 1.3 the line wraps — it does not truncate, the card grows — but it wrapped in
     * the worst place available to it. MEASURED on the shipping layout, not guessed
     * (`LargeFontWrapScreenshotTest`, which reads the rendered `TextLayoutResult`):
     *
     * ```
     * 1.0   15 of 22 lifts progressing, 1 flat, 6 down
     * 1.3   15 of 22 lifts progressing, 1 flat, 6
     *       down
     * ```
     *
     * `6` and `down` are one fact, and a break between them leaves a bare numeral ending one line
     * and a bare adjective opening the next. For a line whose whole job is to be read as one
     * verdict, that is the most expensive of the available breaks. A no-break space removes it as a
     * break opportunity, so the wrap falls back to the next one up — after `1 flat,` — and both
     * pairs survive.
     *
     * **Only the trailing pairs are bound.** `15 of 22 lifts progressing` keeps ordinary spaces so
     * the line always has somewhere left to break: `Text`'s default overflow is Clip, and a string
     * with no break opportunity at all would trade this wrap for a truncation. The count there also
     * keeps its noun across a break (`15 of 22 lifts` / `progressing`), which is the readable half
     * of the same problem.
     *
     * Same length as the space it replaces, so [LINE_BUDGET] is untouched. The owner's wording is
     * untouched too — this changes which spaces may break, not a single visible character.
     *
     * Written as a CODE POINT rather than as a literal U+00A0 in the source. A no-break space is
     * indistinguishable from an ordinary one on screen, so pasted into the string it would be a
     * decision no reader could see and any reformat could quietly undo.
     *
     * `internal` since OC-01, not `private`: the Overall card's rows have the same count-and-
     * category pairs and the same wrap to defend against, and a second `Char(0x00A0)` one file
     * away would be two definitions of one decision — husregel 6.
     */
    internal val NBSP: Char = Char(0x00A0)
}
