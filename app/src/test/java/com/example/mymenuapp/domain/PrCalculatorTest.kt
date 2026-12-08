package com.example.mymenuapp.domain

import com.example.mymenuapp.domain.PrCalculator.SetRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    /** Multiple sets on the same date collapse into at most one record per session. */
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

    private fun periodBests(sets: List<SetRow>, since: Int, limit: Int = 10) =
        PrCalculator.periodBests(sets, since = day(since), limit = limit)

    // #112: the 6M case from the phone — e1RM rose inside the window but stayed under the
    // all-time best set before it. The card shows the period's best, without a PR mark.
    @Test
    fun `a rising e1RM below the all-time best is a period best, not a record`() {
        val sets = listOf(best(bench, 1, 120.0, 5), best(bench, 15, 100.0, 5), best(bench, 20, 110.0, 5))

        val row = periodBests(sets, since = 10).single()

        assertEquals(day(20), row.date)
        assertEquals(110.0, row.weight, 0.001)
        assertTrue("110 never beat the day-1 120", !row.isRecord)
    }

    @Test
    fun `a period best that beats all history is a record`() {
        // The day-8 PR is out of the window but was still the bar the day-20 set had to clear.
        val sets = listOf(best(bench, 1, 100.0, 5), best(bench, 8, 105.0, 5), best(bench, 20, 110.0, 5))

        val row = periodBests(sets, since = 15).single()

        assertEquals(day(20), row.date)
        assertTrue(row.isRecord)
    }

    // #139: ejerens bænk — 130x8 uden RPE (e1RM 173) før vinduet, 150x1 @10 (e1RM 150) i vinduet.
    @Test
    fun `a heaviest single is a record even when an older unrated set had a higher e1RM`() {
        val sets = listOf(best(bench, 1, 130.0, 8, rpe = null), best(bench, 20, 150.0, 1, rpe = 10f))

        val row = periodBests(sets, since = 10).single()

        assertEquals(150.0, row.weight, 0.001)
        assertTrue(row.isRecord)
    }

    @Test
    fun `a period best beaten by a heavier set with more reps is not a record`() {
        val sets = listOf(best(bench, 1, 155.0, 2), best(bench, 20, 150.0, 1, rpe = 10f))

        assertTrue(!periodBests(sets, since = 10).single().isRecord)
    }

    @Test
    fun `a first-ever lift in the window is a period best, not a record`() {
        assertTrue(!periodBests(listOf(best(bench, 12, 100.0, 5)), since = 10).single().isRecord)
    }

    @Test
    fun `period bests keep one row per lift, records first, then newest`() {
        val sets = listOf(
            best(bench, 1, 100.0, 5), best(bench, 8, 105.0, 5), best(bench, 15, 110.0, 5),
            best(squat, 1, 150.0, 5), best(squat, 20, 145.0, 5)
        )

        val rows = periodBests(sets, since = 1)

        assertEquals(listOf(bench, squat), rows.map { it.exerciseId })
        assertEquals(110.0, rows.first().weight, 0.001)
        assertEquals(listOf(true, false), rows.map { it.isRecord })
    }

    @Test
    fun `the cap counts lifts, not sets`() {
        // Ten lifts with two sets each: the cap is what limits the list, not the dedupe.
        val sets = (1..10).flatMap { listOf(best(it.toLong(), 1, 100.0, 5), best(it.toLong(), 8, 105.0, 5)) }

        assertEquals(3, periodBests(sets, since = 1, limit = 3).size)
    }

    @Test
    fun `sets beyond the reliable rep ceiling are not a period best`() {
        assertTrue(periodBests(listOf(best(bench, 12, 60.0, 20)), since = 10).isEmpty())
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
        assertTrue(PrCalculator.periodBests(emptyList(), day(1), 5).isEmpty())
    }

    @Test
    fun `direct bodyweight on SetRow takes precedence over weigh-ins`() {
        val weighIns = listOf(
            BodyweightReading(day(1), 80.0f),
            BodyweightReading(day(10), 82.0f)
        )
        val prs = PrCalculator.findPrs(
            sets = listOf(
                best(bench, 1, 100.0, 5),
                SetRow(bench, day(10), weight = 170.0, reps = 5, rpe = 8f, bodyweightKg = 85.0)
            ),
            weighIns = weighIns
        )

        assertEquals(1, prs.size)
        assertEquals(85.0, prs.single().bodyweightKg!!, 0.001)
        assertEquals(2.0, prs.single().bodyweightMultiple!!, 0.001)
    }

    @Test
    fun `missing bodyweight is linearly interpolated between two weigh-ins`() {
        // Day 1: 80.0 kg, Day 20: 89.5 kg (span = 19 days, +9.5 kg)
        // Day 10 is 9 days after day 1 -> 80.0 + 9.5 * (9 / 19) = 84.5 kg
        val weighIns = listOf(
            BodyweightReading(day(1), 80.0f),
            BodyweightReading(day(20), 89.5f)
        )
        val prs = PrCalculator.findPrs(
            sets = listOf(
                best(bench, 1, 100.0, 5),
                best(bench, 10, 169.0, 5) // bodyweightKg is null
            ),
            weighIns = weighIns
        )

        assertEquals(1, prs.size)
        assertEquals(84.5, prs.single().bodyweightKg!!, 0.001)
        assertEquals(2.0, prs.single().bodyweightMultiple!!, 0.001)
    }

    @Test
    fun `interpolation is rejected when gap between weigh-ins exceeds maxGapDays`() {
        // Day 1 to Day 26 is 25 days, exceeding default maxGapDays = 21
        val weighIns = listOf(
            BodyweightReading(day(1), 80.0f),
            BodyweightReading(day(26), 85.0f)
        )
        val prs = PrCalculator.findPrs(
            sets = listOf(
                best(bench, 1, 100.0, 5),
                best(bench, 10, 110.0, 5)
            ),
            weighIns = weighIns,
            maxGapDays = 21L
        )

        assertEquals(1, prs.size)
        assertNull(prs.single().bodyweightKg)
        assertNull(prs.single().bodyweightMultiple)
    }

    @Test
    fun `missing bodyweight carries forward from latest weigh-in within carryForwardDays`() {
        // Latest weigh-in on Day 10 at 80.0 kg. PR on Day 15 (5 days later <= 7 days)
        val weighIns = listOf(
            BodyweightReading(day(10), 80.0f)
        )
        val prs = PrCalculator.findPrs(
            sets = listOf(
                best(bench, 1, 100.0, 5),
                best(bench, 15, 160.0, 5)
            ),
            weighIns = weighIns,
            carryForwardDays = 7L
        )

        assertEquals(1, prs.size)
        assertEquals(80.0, prs.single().bodyweightKg!!, 0.001)
        assertEquals(2.0, prs.single().bodyweightMultiple!!, 0.001)
    }

    @Test
    fun `carry-forward is rejected when days since latest weigh-in exceeds carryForwardDays`() {
        // Latest weigh-in on Day 10 at 80.0 kg. PR on Day 20 (10 days later > 7 days)
        val weighIns = listOf(
            BodyweightReading(day(10), 80.0f)
        )
        val prs = PrCalculator.findPrs(
            sets = listOf(
                best(bench, 1, 100.0, 5),
                best(bench, 20, 110.0, 5)
            ),
            weighIns = weighIns,
            carryForwardDays = 7L
        )

        assertEquals(1, prs.size)
        assertNull(prs.single().bodyweightKg)
        assertNull(prs.single().bodyweightMultiple)
    }

    @Test
    fun `adding a subsequent weigh-in upgrades carry-forward to linear interpolation`() {
        // Initially, PR on Day 15 only has Day 10 (80.0 kg) -> carry-forward = 80.0 kg
        val initialWeighIns = listOf(
            BodyweightReading(day(10), 80.0f)
        )
        val initialPrs = PrCalculator.findPrs(
            sets = listOf(best(bench, 1, 100.0, 5), best(bench, 15, 170.0, 5)),
            weighIns = initialWeighIns
        )
        assertEquals(80.0, initialPrs.single().bodyweightKg!!, 0.001)

        // Now a weigh-in on Day 20 at 90.0 kg arrives:
        // Day 15 is halfway between Day 10 (80.0) and Day 20 (90.0) -> interpolated = 85.0 kg
        val updatedWeighIns = listOf(
            BodyweightReading(day(10), 80.0f),
            BodyweightReading(day(20), 90.0f)
        )
        val updatedPrs = PrCalculator.findPrs(
            sets = listOf(best(bench, 1, 100.0, 5), best(bench, 15, 170.0, 5)),
            weighIns = updatedWeighIns
        )
        assertEquals(85.0, updatedPrs.single().bodyweightKg!!, 0.001)
        assertEquals(2.0, updatedPrs.single().bodyweightMultiple!!, 0.001)
    }

    @Test
    fun `exact date weigh-in is used when SetRow has no bodyweight`() {
        val weighIns = listOf(BodyweightReading(day(8), 82.5f))
        val prs = PrCalculator.findPrs(
            sets = listOf(best(bench, 1, 100.0, 5), best(bench, 8, 165.0, 5)),
            weighIns = weighIns
        )
        assertEquals(82.5, prs.single().bodyweightKg!!, 0.001)
        assertEquals(2.0, prs.single().bodyweightMultiple!!, 0.001)
    }

    @Test
    fun `multiple weigh-ins on the same date are averaged`() {
        val weighIns = listOf(
            BodyweightReading(day(8), 80.0f),
            BodyweightReading(day(8), 82.0f)
        )
        val prs = PrCalculator.findPrs(
            sets = listOf(best(bench, 1, 100.0, 5), best(bench, 8, 162.0, 5)),
            weighIns = weighIns
        )
        assertEquals(81.0, prs.single().bodyweightKg!!, 0.001)
        assertEquals(2.0, prs.single().bodyweightMultiple!!, 0.001)
    }

    @Test
    fun `a tie is not a PR and does not move the bar`() {
        val prs = PrCalculator.findPrs(
            listOf(best(bench, 1, 100.0, 5), best(bench, 8, 100.0, 5), best(bench, 15, 105.0, 5))
        )

        assertEquals(listOf(day(15)), prs.map { it.date })
    }

    @Test
    fun `isNewPr needs a measurable earlier best and a real improvement`() {
        assertTrue(PrCalculator.isNewPr(e1rm = 111.0, previousBest = 110.0))
        assertTrue("equal is no record", !PrCalculator.isNewPr(110.0, 110.0))
        assertTrue("nothing earlier to beat", !PrCalculator.isNewPr(110.0, 0.0))
    }

    @Test
    fun `zero bodyweight on SetRow falls back to weigh-ins`() {
        val weighIns = listOf(BodyweightReading(day(8), 80.0f))
        val prs = PrCalculator.findPrs(
            sets = listOf(
                best(bench, 1, 100.0, 5),
                SetRow(bench, day(8), weight = 160.0, reps = 5, rpe = 8f, bodyweightKg = 0.0)
            ),
            weighIns = weighIns
        )

        assertEquals(80.0, prs.single().bodyweightKg!!, 0.001)
        assertEquals(2.0, prs.single().bodyweightMultiple!!, 0.001)
    }
}
