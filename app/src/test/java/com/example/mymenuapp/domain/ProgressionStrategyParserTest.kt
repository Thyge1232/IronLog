package com.example.mymenuapp.domain

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProgressionStrategyParserTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    // K3:DATA-10
    @Test
    fun `a typed RpeAuto row keeps every stored field`() {
        val raw = """{"type":"RpeAuto","targetRpe":7.5,"targetReps":5,""" +
            """"backoffPercentage":0.9,"backoffSetCount":2,"smallestIncrementKg":1.25}"""

        val parsed = ProgressionStrategyParser.parseOrNull(raw) as ProgressionStrategy.RpeAuto

        assertEquals(7.5f, parsed.targetRpe, 0f)
        assertEquals(5, parsed.targetReps)
        assertEquals(0.9f, parsed.backoffPercentage, 0f)
        assertEquals(2, parsed.backoffSetCount)
        assertEquals(1.25f, parsed.smallestIncrementKg, 0f)
    }

    // K3:DATA-10
    @Test
    fun `a typed DoubleProgression row keeps its own type`() {
        val raw = """{"type":"DoubleProgression","minReps":6,"maxReps":10,""" +
            """"targetRpe":7.0,"smallestIncrementKg":1.25}"""

        val parsed = ProgressionStrategyParser.parseOrNull(raw) as ProgressionStrategy.DoubleProgression

        assertEquals(6, parsed.minReps)
        assertEquals(10, parsed.maxReps)
        assertEquals(7.0f, parsed.targetRpe, 0f)
        assertEquals(1.25f, parsed.smallestIncrementKg, 0f)
    }

    // K3:DATA-10 / R8:LOGIC-016
    @Test
    fun `a legacy row without type decodes as RpeAuto`() {
        val raw = """{"targetRpe":6.5,"targetReps":4,"backoffPercentage":0.8,""" +
            """"backoffSetCount":2,"smallestIncrementKg":1.25}"""

        val parsed = ProgressionStrategyParser.parseOrNull(raw) as ProgressionStrategy.RpeAuto

        assertEquals(6.5f, parsed.targetRpe, 0f)
        assertEquals(4, parsed.targetReps)
        assertEquals(2, parsed.backoffSetCount)
        assertEquals(1.25f, parsed.smallestIncrementKg, 0f)
    }

    // K3:DATA-10
    @Test
    fun `invalid JSON has no strategy`() {
        assertNull(ProgressionStrategyParser.parseOrNull("{ not json at all"))
        assertNull(ProgressionStrategyParser.parseOrNull(""))
        assertNull(ProgressionStrategyParser.parseOrNull(null))
    }

    // K3:DATA-10
    @Test
    fun `an unknown type is not silently read as RpeAuto`() {
        assertNull(ProgressionStrategyParser.parseOrNull("""{"type":"Wave","targetRpe":8.0}"""))
    }

    // K3:DATA-11
    @Test
    fun `target RPE is read from both strategy types`() {
        assertEquals(
            7.0f,
            ProgressionStrategyParser.targetRpe(
                ProgressionStrategy.RpeAuto(targetRpe = 7.0f)
            )
        )
        assertEquals(
            6.5f,
            ProgressionStrategyParser.targetRpe(
                ProgressionStrategy.DoubleProgression(targetRpe = 6.5f)
            )
        )
        assertNull(ProgressionStrategyParser.targetRpe(null))
    }

    // K3:DATA-11
    @Test
    fun `smallest increment is read from both strategy types`() {
        assertEquals(
            1.25f,
            ProgressionStrategyParser.smallestIncrementKg(
                ProgressionStrategy.RpeAuto(smallestIncrementKg = 1.25f)
            )
        )
        assertEquals(
            0.5f,
            ProgressionStrategyParser.smallestIncrementKg(
                ProgressionStrategy.DoubleProgression(smallestIncrementKg = 0.5f)
            )
        )
        assertNull(ProgressionStrategyParser.smallestIncrementKg(null))
    }

    // K3:DATA-10
    @Test
    fun `the Json overload follows the same legacy rule`() {
        val legacy = """{"targetRpe":6.5,"targetReps":5}"""
        val parsed = ProgressionStrategyParser.parseOrNull(legacy, json)
            as ProgressionStrategy.RpeAuto

        assertEquals(6.5f, parsed.targetRpe)
        assertNull(ProgressionStrategyParser.parseOrNull("{ not json", json))
    }
}
