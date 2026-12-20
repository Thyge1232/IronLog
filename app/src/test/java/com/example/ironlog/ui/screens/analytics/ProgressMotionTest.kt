package com.example.ironlog.ui.screens.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Pure logic behind sparkline drawing and number count-up.
class ProgressMotionTest {

    @Test
    fun `countUpStart tæller fra 0 ved første visning`() {
        assertEquals(0f, countUpStart(null), 0f)
    }

    @Test
    fun `countUpStart tæller fra forrige værdi ved ændring`() {
        assertEquals(120f, countUpStart(120f), 0f)
    }

    @Test
    fun `sparkline tegnes kun ind første gang pr serie`() {
        val hash = listOf(100f, 110f).hashCode()
        assertTrue(sparklineShouldAnimate(null, hash))
        assertFalse(sparklineShouldAnimate(hash, hash))
        assertTrue(sparklineShouldAnimate(hash, listOf(100f, 120f).hashCode()))
    }
}
