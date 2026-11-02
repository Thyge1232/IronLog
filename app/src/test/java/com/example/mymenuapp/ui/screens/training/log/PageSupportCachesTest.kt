package com.example.mymenuapp.ui.screens.training.log

import com.example.mymenuapp.data.models.Exercise
import com.example.mymenuapp.domain.ProgressionStrategy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** AC5 — the five caches. Records are keyed on (workout, exercise): "best e1RM excluding that workout". */
class PageSupportCachesTest {

    private val caches = PageSupportCaches()

    private fun exercise(id: Long, name: String = "Bench Press", increment: Float = 2.5f) =
        Exercise(id = id, name = name, preferredIncrementKg = increment)

    private val strategy = ProgressionStrategy.RpeAuto(
        targetReps = 5, targetRpe = 8f, backoffPercentage = 0.85f,
        backoffSetCount = 2, smallestIncrementKg = 2.5f
    )

    // ── Templates ───────────────────────────────────────────────────────────

    @Test
    fun `a template is returned once stored and null before`() {
        assertNull(caches.template(10L))

        caches.putTemplates(mapOf(10L to exercise(10L)))

        assertEquals("Bench Press", caches.template(10L)?.name)
    }

    @Test
    fun `only the ids not already held are reported missing`() {
        caches.putTemplates(mapOf(10L to exercise(10L)))

        assertEquals(listOf(11L, 12L), caches.missingTemplateIds(listOf(10L, 11L, 12L)))
    }

    @Test
    fun `an empty fetch does not disturb what is already cached`() {
        caches.putTemplates(mapOf(10L to exercise(10L)))

        caches.putTemplates(emptyMap())

        assertEquals(1, caches.templateSnapshot().size)
    }

    @Test
    fun `a single put replaces the entry rather than adding beside it`() {
        // The exercise-swap path stores a template under an id it may already hold.
        caches.putTemplate(10L, exercise(10L, "Bench Press"))
        caches.putTemplate(10L, exercise(10L, "Incline Press"))

        assertEquals("Incline Press", caches.template(10L)?.name)
        assertEquals(1, caches.templateSnapshot().size)
    }

    // ── Personal records ────────────────────────────────────────────────────

    @Test
    fun `the same exercise holds a different record in a different workout`() {
        // The bug the key exists for. Both values are "best excluding THIS workout", so they are
        // genuinely different numbers, not a cache inconsistency.
        caches.putPersonalRecords(workoutId = 1L, fetched = mapOf(10L to 140.0))
        caches.putPersonalRecords(workoutId = 2L, fetched = mapOf(10L to 150.0))

        assertEquals(140.0, caches.personalRecord(1L, 10L), 0.001)
        assertEquals(150.0, caches.personalRecord(2L, 10L), 0.001)
    }

    @Test
    fun `an exercise with no record reads as zero, not as missing`() {
        // Every caller wants "the bar to clear", and that is what makes
        // `currentBest > historicalBest && historicalBest > 0.0` refuse to call a first attempt
        // a PR.
        assertEquals(0.0, caches.personalRecord(1L, 10L), 0.001)
    }

    @Test
    fun `a record cached for one workout is still missing for another`() {
        caches.putPersonalRecords(1L, mapOf(10L to 140.0))

        assertEquals(emptyList<Long>(), caches.missingPrIds(1L, listOf(10L)))
        assertEquals(listOf(10L), caches.missingPrIds(2L, listOf(10L)))
    }

    @Test
    fun `flattening by workout returns only that workout's records`() {
        caches.putPersonalRecords(1L, mapOf(10L to 140.0, 11L to 90.0))
        caches.putPersonalRecords(2L, mapOf(10L to 150.0))

        val forFirst = caches.personalRecordsForWorkout(1L)

        assertEquals(mapOf(10L to 140.0, 11L to 90.0), forFirst)
    }

    // ── Strategies ──────────────────────────────────────────────────────────

    @Test
    fun `a parsed strategy is returned by its exact json`() {
        caches.putParsedStrategy("{\"a\":1}", strategy)

        assertEquals(strategy, caches.parsedStrategy("{\"a\":1}"))
        assertNull("a different string is a different strategy", caches.parsedStrategy("{\"a\":2}"))
    }

    @Test
    fun `the parsed count is what the ViewModel watches to schedule a prune`() {
        assertEquals(0, caches.parsedStrategyCount())

        caches.putParsedStrategy("a", strategy)
        caches.putParsedStrategy("b", strategy)

        assertEquals(2, caches.parsedStrategyCount())
    }

    @Test
    fun `identical json from two exercises is parsed once`() {
        // The whole point of keying on the string rather than on the exercise: a program where
        // every accessory shares one strategy would otherwise parse it once per row per page.
        caches.putParsedStrategy("shared", strategy)
        caches.putParsedStrategy("shared", strategy)

        assertEquals(1, caches.parsedStrategyCount())
    }

    /** K3:CACHE-02: the cache had no writer and is removed rather than kept warm for a future caller. */
    @Test
    fun `the dead fallback strategy cache is gone`() {
        assertTrue(
            "fallbackStrategies must not come back",
            PageSupportCaches::class.java.declaredFields.none { it.name == "fallbackStrategies" }
        )
    }

    // ── Client ids ──────────────────────────────────────────────────────────

    @Test
    fun `a client id is stable across calls`() {
        val first = caches.clientIdFor(100L)

        assertEquals(first, caches.clientIdFor(100L))
    }

    // K3:CACHE-03
    @Test
    fun `a client id is derived from the planned exercise id`() {
        assertEquals("ex-100", caches.clientIdFor(100L))
    }

    @Test
    fun `two exercises get different client ids`() {
        assertNotEquals(caches.clientIdFor(100L), caches.clientIdFor(101L))
    }

    @Test
    fun `a client id survives the swap from a temp id to a real one`() {
        // An optimistically added exercise starts at a negative temp id. Compose keys off the
        // client id, so if it changed when the insert returned, the row would be torn down and
        // rebuilt mid-entry and the lifter would lose focus.
        caches.assignClientId(-1L, "stable")

        val carried = caches.releaseClientId(-1L)!!
        caches.assignClientId(500L, carried)

        assertEquals("stable", caches.clientIdFor(500L))
        assertNotEquals(
            "the temp id must not keep serving the old key",
            "stable",
            caches.clientIdFor(-1L)
        )
    }

    @Test
    fun `releasing an id that was never assigned reports null instead of throwing`() {
        // The insert-failure path releases unconditionally in a `finally`.
        assertNull(caches.releaseClientId(-99L))
    }

    // ── Invalidation ────────────────────────────────────────────────────────

    @Test
    fun `clearing templates drops stale names but keeps the parsed strategies`() {
        // EditExercise and a backup restore rewrite names outside the page path.
        caches.putTemplates(mapOf(10L to exercise(10L)))
        caches.putParsedStrategy("live", strategy)
        caches.assignClientId(100L, "keep")

        caches.clearTemplates()

        assertTrue(caches.templateSnapshot().isEmpty())
        assertEquals(listOf(10L), caches.missingTemplateIds(listOf(10L)))
        assertEquals(strategy, caches.parsedStrategy("live"))
        assertEquals("keep", caches.clientIdFor(100L))
    }

    @Test
    fun `clearing personal records keeps templates and re-asks every page`() {
        caches.putTemplates(mapOf(10L to exercise(10L)))
        caches.putPersonalRecords(1L, mapOf(10L to 140.0))
        caches.putParsedStrategy("live", strategy)

        caches.clearPersonalRecords()

        assertEquals(0.0, caches.personalRecord(1L, 10L), 0.001)
        assertEquals(listOf(10L), caches.missingPrIds(1L, listOf(10L)))
        assertEquals("Bench Press", caches.template(10L)?.name)
        assertEquals(strategy, caches.parsedStrategy("live"))
    }

    // ── Pruning ─────────────────────────────────────────────────────────────

    @Test
    fun `pruning keeps what is still on a cached page and drops the rest`() {
        caches.putTemplates(mapOf(10L to exercise(10L), 11L to exercise(11L)))
        caches.putPersonalRecords(1L, mapOf(10L to 140.0, 11L to 90.0))
        caches.assignClientId(100L, "keep")
        caches.assignClientId(101L, "drop")
        caches.putParsedStrategy("live", strategy)
        caches.putParsedStrategy("dead", strategy)

        caches.prune(
            activeTemplateIds = setOf(10L),
            activePlannedIds = setOf(100L),
            activeStrategyJson = setOf("live")
        )

        assertEquals(mapOf(10L to exercise(10L)), caches.templateSnapshot())
        assertEquals(140.0, caches.personalRecord(1L, 10L), 0.001)
        assertEquals(0.0, caches.personalRecord(1L, 11L), 0.001)
        assertEquals("keep", caches.clientIdFor(100L))
        assertNotEquals("drop", caches.clientIdFor(101L))
        assertEquals(strategy, caches.parsedStrategy("live"))
        assertNull(caches.parsedStrategy("dead"))
    }

    @Test
    fun `pruning drops a record for a dropped exercise in every workout it was held for`() {
        // The prune matches on the exercise half of the key. An exercise no page shows any more
        // must not survive because some other workout happened to cache it too.
        caches.putPersonalRecords(1L, mapOf(11L to 90.0))
        caches.putPersonalRecords(2L, mapOf(11L to 95.0))

        caches.prune(setOf(10L), setOf(100L), emptySet())

        assertEquals(0.0, caches.personalRecord(1L, 11L), 0.001)
        assertEquals(0.0, caches.personalRecord(2L, 11L), 0.001)
    }

    @Test
    fun `pruning against nothing empties the caches rather than throwing`() {
        caches.putTemplates(mapOf(10L to exercise(10L)))

        caches.prune(emptySet(), emptySet(), emptySet())

        assertTrue(caches.templateSnapshot().isEmpty())
        assertFalse(caches.missingTemplateIds(listOf(10L)).isEmpty())
    }

    // K3:CACHE-03: a derived id comes back identical after a prune, so a reload keeps Compose keys.
    @Test
    fun `a pruned client id is the same on the next load`() {
        assertEquals("ex-100", caches.clientIdFor(100L))

        caches.prune(setOf(10L), activePlannedIds = emptySet(), activeStrategyJson = emptySet())

        assertEquals("ex-100", caches.clientIdFor(100L))
    }
}
