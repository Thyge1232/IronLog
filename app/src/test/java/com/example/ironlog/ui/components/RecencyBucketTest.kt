package com.example.ironlog.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

// The single source of the 7- and 30-day thresholds used by both the program list and library; boundaries 6/7 and 29/30 catch a wrong comparison operator.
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
