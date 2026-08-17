package com.example.mymenuapp.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The one place the 7- and 30-day thresholds live. Two screens now compose their own wording
 * around this string — the program list's "Last trained …" and the library's "Last: 100×5 · …"
 * — so a threshold that moves here moves in both, which is the point of extracting it.
 *
 * The boundaries are asserted from both sides: 6/7 and 29/30 are where a wrong comparison
 * operator hides, and neither screen would show it as anything but a plausible number.
 */
class RecencyBucketTest {

    @Test
    fun `today is a day, not a duration`() {
        assertEquals("today", formatRecencyBucket(0L))
    }

    @Test
    fun `a future timestamp reads as today rather than a negative count`() {
        // A clock change or an imported set can put the last performance ahead of today.
        assertEquals("today", formatRecencyBucket(-3L))
    }

    @Test
    fun `days are days right up to the week boundary`() {
        assertEquals("1d ago", formatRecencyBucket(1L))
        assertEquals("6d ago", formatRecencyBucket(6L))
    }

    @Test
    fun `seven days is the first week`() {
        assertEquals("1w ago", formatRecencyBucket(7L))
        assertEquals("4w ago", formatRecencyBucket(29L))
    }

    @Test
    fun `thirty days is the first month`() {
        assertEquals("1mo ago", formatRecencyBucket(30L))
    }

    @Test
    fun `a long absence stays in months`() {
        assertEquals("12mo ago", formatRecencyBucket(365L))
    }
}
