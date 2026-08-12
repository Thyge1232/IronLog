package com.example.mymenuapp.domain

import com.example.mymenuapp.domain.PrCalculator.SetRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PrCalculatorTest {

    private val bench = 1L
    private val squat = 2L
    private fun day(n: Int) = LocalDate.of(2026, 1, n)

    private fun best(id: Long, day: Int, weight: Double, reps: Int, rpe: Float? = 8f) =
        SetRow(exerciseId = id, date = day(day), weight = weight, reps = reps, rpe = rpe)

    @Test
    fun `a first session is not a PR`() {
        val prs = PrCalculator.findPrs(listOf(best(bench, 1, 100.0, 5)))

        assertTrue("nothing was beaten, so nothing is a record", prs.isEmpty())
    }

    @Test
    fun `beating the first session is`() {
        val prs = PrCalculator.findPrs(
            listOf(best(bench, 1, 100.0, 5), best(bench, 8, 105.0, 5))
        )

        assertEquals(1, prs.size)
        assertEquals(day(8), prs.single().date)
        assertEquals(105.0, prs.single().weight, 0.001)
    }

    @Test
    fun `repeating a top set is not a PR`() {
        val prs = PrCalculator.findPrs(
            listOf(best(bench, 1, 100.0, 5), best(bench, 8, 100.0, 5), best(bench, 15, 100.0, 5))
        )

        assertTrue("a held weight must not collect a record every week", prs.isEmpty())
    }

    @Test
    fun `a lighter session after a PR does not undo it or add one`() {
        val prs = PrCalculator.findPrs(
            listOf(
                best(bench, 1, 100.0, 5),
                best(bench, 8, 110.0, 5),
                best(bench, 15, 90.0, 5)
            )
        )

        assertEquals(1, prs.size)
        assertEquals(day(8), prs.single().date)
    }

    @Test
    fun `more reps at the same weight is a PR`() {
        // The whole reason a record is measured in e1RM rather than in kilos.
        val prs = PrCalculator.findPrs(
            listOf(best(bench, 1, 100.0, 5), best(bench, 8, 100.0, 8))
        )

        assertEquals(1, prs.size)
        assertEquals(8, prs.single().reps)
    }

    @Test
    fun `each exercise keeps its own record`() {
        val prs = PrCalculator.findPrs(
            listOf(
                best(bench, 1, 100.0, 5),
                best(squat, 1, 140.0, 5),
                best(bench, 8, 105.0, 5)
            )
        )

        assertEquals("the squat's heavier bar must not shadow the bench", 1, prs.size)
        assertEquals(bench, prs.single().exerciseId)
    }

    @Test
    fun `unsorted input still yields the right records`() {
        // Relying on the caller's ORDER BY is an assumption that survives until someone adds a
        // groupBy upstream, so the calculator sorts for itself.
        val ordered = PrCalculator.findPrs(
            listOf(best(bench, 1, 100.0, 5), best(bench, 8, 105.0, 5), best(bench, 15, 110.0, 5))
        )
        val shuffled = PrCalculator.findPrs(
            listOf(best(bench, 15, 110.0, 5), best(bench, 1, 100.0, 5), best(bench, 8, 105.0, 5))
        )

        assertEquals(ordered, shuffled)
    }

    @Test
    fun `the gain is measured against the previous record, not the previous session`() {
        val prs = PrCalculator.findPrs(
            listOf(
                best(bench, 1, 100.0, 5),
                best(bench, 8, 110.0, 5),
                best(bench, 15, 80.0, 5),   // a light day in between
                best(bench, 22, 115.0, 5)
            )
        )

        val latest = prs.first()
        assertEquals(day(22), latest.date)
        val previousRecord = prs.first { it.date == day(8) }.e1rm
        assertEquals(previousRecord, latest.previousBest, 0.001)
        assertTrue("a PR must gain something", latest.gain > 0.0)
    }

    @Test
    fun `sets beyond the reliable rep ceiling are ignored`() {
        // An e1RM off a set of 20 is a different quantity; letting it in produces records that
        // appear and vanish with the rep scheme.
        val prs = PrCalculator.findPrs(
            listOf(best(bench, 1, 100.0, 5), best(bench, 8, 60.0, 20))
        )

        assertTrue(prs.isEmpty())
    }

    @Test
    fun `a set with no weight is ignored rather than counted as zero`() {
        val prs = PrCalculator.findPrs(
            listOf(best(bench, 1, 0.0, 5), best(bench, 8, 100.0, 5))
        )

        assertTrue("the first real session is still the bar, not a record", prs.isEmpty())
    }

    /**
     * The bug the tests missed and the screen showed. `getExtended1RMCandidates` groups by reps
     * and RPE as well as by date, so one evening arrives as several rows — and a lifter working
     * up 72.5x8 then 80x8 collected two records for one session. The card filled with the same
     * lift on the same date.
     */
    @Test
    fun `one session sets at most one record, however many sets it took`() {
        val prs = PrCalculator.findPrs(
            listOf(
                best(bench, 1, 60.0, 8),
                best(bench, 8, 72.5, 8),
                best(bench, 8, 80.0, 8),
                best(bench, 8, 77.5, 8)
            )
        )

        assertEquals("one evening, one record", 1, prs.size)
        assertEquals("and it is the best set of that evening", 80.0, prs.single().weight, 0.001)
    }

    @Test
    fun `a session whose best is beaten by a later one still counts only once each`() {
        val prs = PrCalculator.findPrs(
            listOf(
                best(bench, 1, 60.0, 8),
                best(bench, 8, 70.0, 8), best(bench, 8, 75.0, 8),
                best(bench, 15, 77.5, 8), best(bench, 15, 80.0, 8)
            )
        )

        assertEquals(listOf(day(15), day(8)), prs.map { it.date })
    }

    @Test
    fun `results are newest first`() {
        val prs = PrCalculator.findPrs(
            listOf(best(bench, 1, 100.0, 5), best(bench, 8, 105.0, 5), best(bench, 15, 110.0, 5))
        )

        assertEquals(listOf(day(15), day(8)), prs.map { it.date })
    }

    @Test
    fun `recent filters by date without changing what counted as a record`() {
        val all = PrCalculator.findPrs(
            listOf(best(bench, 1, 100.0, 5), best(bench, 8, 105.0, 5), best(bench, 20, 110.0, 5))
        )

        val recent = PrCalculator.recent(all, since = day(15), limit = 10)

        assertEquals(1, recent.size)
        assertEquals(day(20), recent.single().date)
        // The point of splitting the two functions: the day-8 PR is out of the window but was
        // still the bar the day-20 set had to clear.
        assertEquals(all.first { it.date == day(8) }.e1rm, recent.single().previousBest, 0.001)
    }

    @Test
    fun `recent caps the list`() {
        // Ten lifts improving once each: the cap is what limits the list, not the dedupe.
        val all = PrCalculator.findPrs(
            (1..10).flatMap { listOf(best(it.toLong(), 1, 100.0, 5), best(it.toLong(), 8, 105.0, 5)) }
        )

        assertEquals(3, PrCalculator.recent(all, since = day(1), limit = 3).size)
    }

    @Test
    fun `recent keeps one row per lift, and it is the standing record`() {
        // Bench improved twice inside the window. The day-8 record was beaten by the day-15 one
        // and is no longer a record — showing both spends two rows to say one thing.
        val all = PrCalculator.findPrs(
            listOf(
                best(bench, 1, 100.0, 5), best(bench, 8, 105.0, 5), best(bench, 15, 110.0, 5),
                best(squat, 1, 140.0, 5), best(squat, 9, 145.0, 5)
            )
        )

        val recent = PrCalculator.recent(all, since = day(1), limit = 10)

        assertEquals(2, recent.size)
        assertEquals(listOf(bench, squat), recent.map { it.exerciseId })
        assertEquals(110.0, recent.first { it.exerciseId == bench }.weight, 0.001)
    }

    @Test
    fun `the cap counts lifts, not superseded records`() {
        // Two lifts, five records each. A cap of 2 must return both lifts — not bench twice.
        val all = PrCalculator.findPrs(
            (1..5).map { best(bench, it, 100.0 + it, 5) } +
                    (1..5).map { best(squat, it, 140.0 + it, 5) }
        )

        val recent = PrCalculator.recent(all, since = day(1), limit = 2)

        assertEquals(listOf(bench, squat).sorted(), recent.map { it.exerciseId }.sorted())
    }

    @Test
    fun `a record with no bodyweight reading has no multiple, rather than a multiple of one`() {
        val prs = PrCalculator.findPrs(
            listOf(best(bench, 1, 100.0, 5), best(bench, 8, 110.0, 5))
        )

        assertEquals(null, prs.single().bodyweightMultiple)
    }

    @Test
    fun `a record with a bodyweight reading reports the lift in bodyweights`() {
        val prs = PrCalculator.findPrs(
            listOf(
                best(bench, 1, 100.0, 5),
                SetRow(bench, day(8), weight = 165.0, reps = 5, rpe = 8f, bodyweightKg = 82.5)
            )
        )

        assertEquals(2.0, prs.single().bodyweightMultiple!!, 0.001)
    }

    @Test
    fun `a bodyweight of zero is treated as no reading`() {
        val prs = PrCalculator.findPrs(
            listOf(
                best(bench, 1, 100.0, 5),
                SetRow(bench, day(8), weight = 110.0, reps = 5, rpe = 8f, bodyweightKg = 0.0)
            )
        )

        assertEquals("dividing by it would be worse than saying nothing", null, prs.single().bodyweightMultiple)
    }

    @Test
    fun `an empty history produces nothing rather than throwing`() {
        assertTrue(PrCalculator.findPrs(emptyList()).isEmpty())
        assertTrue(PrCalculator.recent(emptyList(), day(1), 5).isEmpty())
    }
}
