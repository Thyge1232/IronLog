package com.example.mymenuapp.domain

/**
 * Constants and format helpers for analytics summaries.
 */
object BlockOutcome {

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
