package com.example.mymenuapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** PR-07's maths. `today` is passed on every case so none of these change tomorrow. */
class RelativeStrengthCalculatorTest {

    private val start: LocalDate = LocalDate.of(2025, 6, 2) // a Monday
    private val today: LocalDate = start.plusDays(28)

    private fun point(date: LocalDate, e1rm: Float) = Session1RMPoint(
        date = date,
        raw1RM = e1rm,
        topWeight = e1rm,
        hasRpe = false
    )

    private fun weighIn(day: Long, kg: Float) = BodyweightReading(start.plusDays(day), kg)

    private fun compute(
        points: List<Session1RMPoint>,
        weighIns: List<BodyweightReading>,
        periodWeeks: Int = 4,
        today: LocalDate = this.today
    ) = RelativeStrengthCalculator.compute(
        points = points,
        weighIns = weighIns,
        startDate = start,
        periodWeeks = periodWeeks,
        today = today
    )

    @Test
    fun `no weigh-ins yields no data`() {
        val result = compute(listOf(point(start.plusDays(3), 100f)), emptyList())

        assertFalse(result.hasData)
        assertTrue(result.ratioSegments.isEmpty())
        assertNull(result.latestRatio)
    }

    @Test
    fun `a session between two weigh-ins gets an interpolated weight`() {
        // 80 kg on day 0, 90 kg on day 10, session on day 5 — halfway, so 85.
        val result = compute(
            points = listOf(point(start.plusDays(5), 170f)),
            weighIns = listOf(weighIn(0, 80f), weighIn(10, 90f))
        )

        assertTrue(result.hasData)
        assertEquals(1, result.ratioSegments.size)
        assertEquals(170f / 85f, result.ratioSegments.single().y.single(), 0.0001f)
        // The number rests on a filled point, so the card must not print it on its own.
        assertFalse(result.latestRatioMeasured)
    }

    @Test
    fun `a session on a weigh-in day uses the measured weight`() {
        val result = compute(
            points = listOf(point(start.plusDays(10), 180f)),
            weighIns = listOf(weighIn(0, 80f), weighIn(10, 90f))
        )

        assertEquals(2f, result.latestRatio!!, 0.0001f)
        assertTrue(result.latestRatioMeasured)
    }

    @Test
    fun `nothing is extrapolated past the last weigh-in`() {
        val result = compute(
            points = listOf(point(start.plusDays(20), 170f)),
            weighIns = listOf(weighIn(0, 80f), weighIn(10, 90f))
        )

        assertFalse(result.hasData)
        assertTrue(result.ratioSegments.isEmpty())
    }

    @Test
    fun `nothing is extrapolated before the first weigh-in`() {
        val result = compute(
            points = listOf(point(start.plusDays(1), 170f)),
            weighIns = listOf(weighIn(5, 80f), weighIn(10, 90f))
        )

        assertFalse(result.hasData)
    }

    @Test
    fun `a gap wider than the ceiling is not filled`() {
        val gap = RelativeStrengthCalculator.MAX_GAP_DAYS + 1
        val result = compute(
            points = listOf(point(start.plusDays(5), 170f)),
            weighIns = listOf(weighIn(0, 80f), weighIn(gap, 90f)),
            periodWeeks = 12,
            today = start.plusDays(gap + 7)
        )

        assertFalse(result.hasData)
    }

    @Test
    fun `a gap exactly at the ceiling is still filled`() {
        val gap = RelativeStrengthCalculator.MAX_GAP_DAYS
        val result = compute(
            points = listOf(point(start.plusDays(5), 170f)),
            weighIns = listOf(weighIn(0, 80f), weighIn(gap, 90f)),
            periodWeeks = 12,
            today = start.plusDays(gap + 7)
        )

        assertTrue(result.hasData)
    }

    @Test
    fun `the kg line breaks over a gap wider than the ceiling`() {
        val far = RelativeStrengthCalculator.MAX_GAP_DAYS + 5
        val result = compute(
            points = listOf(point(start.plusDays(1), 170f), point(start.plusDays(far + 1), 180f)),
            weighIns = listOf(
                weighIn(0, 80f), weighIn(2, 81f),
                weighIn(far, 85f), weighIn(far + 2, 86f)
            ),
            periodWeeks = 12,
            today = start.plusDays(far + 7)
        )

        // Two runs, so two kg segments and two ratio segments — not one line drawn across
        // three weeks of unrecorded weight.
        assertEquals(2, result.bodyweightSegments.size)
        assertEquals(2, result.ratioSegments.size)
        assertEquals(4, result.weighInX.size)
    }

    @Test
    fun `x is the day offset from the window start`() {
        val points = listOf(point(start.plusDays(3), 170f), point(start.plusDays(11), 180f))
        val weighIns = listOf(weighIn(0, 85f), weighIn(6, 85f), weighIn(14, 85f))

        val relative = compute(points, weighIns)

        assertEquals(listOf(3f, 11f), relative.ratioSegments.single().x)
        assertEquals(listOf(0f, 6f, 14f), relative.weighInX)
    }

    @Test
    fun `points outside the window are not plotted`() {
        val result = compute(
            points = listOf(point(start.minusDays(3), 170f), point(start.plusDays(3), 180f)),
            weighIns = listOf(weighIn(-5, 85f), weighIn(0, 85f), weighIn(6, 85f))
        )

        assertEquals(listOf(3f), result.ratioSegments.single().x)
        // The weigh-in before the window feeds interpolation but is not drawn.
        assertEquals(listOf(0f, 6f), result.weighInX)
    }

    @Test
    fun `two weigh-ins on one day collapse to their mean`() {
        val result = compute(
            points = listOf(point(start.plusDays(0), 170f)),
            weighIns = listOf(weighIn(0, 80f), weighIn(0, 90f), weighIn(4, 85f))
        )

        assertEquals(listOf(85f, 85f), result.weighInY)
        assertEquals(2f, result.latestRatio!!, 0.0001f)
    }

    @Test
    fun `the yearly view aggregates to one point per month`() {
        val yearStart = LocalDate.of(2025, 1, 1)
        val yearToday = LocalDate.of(2025, 4, 15)
        val result = RelativeStrengthCalculator.compute(
            points = listOf(
                point(LocalDate.of(2025, 1, 10), 160f),
                point(LocalDate.of(2025, 1, 20), 180f), // January's best
                point(LocalDate.of(2025, 2, 10), 170f)
            ),
            weighIns = listOf(
                BodyweightReading(LocalDate.of(2025, 1, 10), 80f),
                BodyweightReading(LocalDate.of(2025, 1, 20), 90f), // month mean 85
                BodyweightReading(LocalDate.of(2025, 2, 10), 85f)
            ),
            startDate = yearStart,
            periodWeeks = 52,
            today = yearToday
        )

        assertEquals(listOf(0f, 1f), result.weighInX)
        assertEquals(listOf(85f, 85f), result.weighInY)
        assertEquals(listOf(0f, 1f), result.ratioSegments.single().x)
        assertEquals(2f, result.ratioSegments.single().y.first(), 0.0001f) // 180 / 90
    }

    @Test
    fun `the yearly line breaks over a month with no weigh-ins`() {
        val yearStart = LocalDate.of(2025, 1, 1)
        val result = RelativeStrengthCalculator.compute(
            points = emptyList(),
            weighIns = listOf(
                BodyweightReading(LocalDate.of(2025, 1, 10), 80f),
                BodyweightReading(LocalDate.of(2025, 3, 10), 85f)
            ),
            startDate = yearStart,
            periodWeeks = 52,
            today = LocalDate.of(2025, 4, 15)
        )

        // Two isolated months: no segment of two points anywhere, so no line at all.
        assertTrue(result.bodyweightSegments.isEmpty())
        assertEquals(listOf(0f, 2f), result.weighInX)
    }

    @Test
    fun `the headline weight is the one the latest ratio was divided by`() {
        // Session on day 6, one last weigh-in on day 12: the two numbers in the card's headline
        // must come from the same day, not from the newest reading on file.
        val result = compute(
            points = listOf(point(start.plusDays(6), 170f)),
            weighIns = listOf(weighIn(0, 80f), weighIn(6, 85f), weighIn(12, 90f))
        )

        assertEquals(85f, result.latestBodyweight!!, 0.0001f)
        assertEquals(170f / 85f, result.latestRatio!!, 0.0001f)
    }

    // R7:LOGIC-013 / R8:LOGIC-005
    @Test
    fun `the KPI weigh-in is the newest raw reading, not the monthly mean`() {
        val yearStart = LocalDate.of(2025, 1, 1)
        val result = RelativeStrengthCalculator.compute(
            points = emptyList(),
            weighIns = listOf(
                BodyweightReading(LocalDate.of(2025, 1, 10), 80f),
                BodyweightReading(LocalDate.of(2025, 1, 20), 90f), // January mean 85
                BodyweightReading(LocalDate.of(2025, 2, 10), 84f),
                BodyweightReading(LocalDate.of(2025, 2, 20), 86f) // February mean 85, latest raw 86
            ),
            startDate = yearStart,
            periodWeeks = 52,
            today = LocalDate.of(2025, 4, 15)
        )

        assertEquals(listOf(85f, 85f), result.weighInY)
        assertEquals(86f, result.latestWeighInKg!!, 0.0001f)
    }

    @Test
    fun `hasData is false when only one of the two layers has a series`() {
        // Weigh-ins but no lifts: the kg layer has points and the ratio layer none.
        // Vico throws "At least one series should be added" on an empty layer (device 2026-08-14).
        val result = compute(
            points = emptyList(),
            weighIns = listOf(weighIn(0, 80f), weighIn(4, 81f), weighIn(8, 82f))
        )

        assertFalse(result.hasData)
        assertTrue(result.weighInX.isNotEmpty())
        assertTrue(result.ratioSegments.isEmpty())
    }

    @Test
    fun `ranges cover what is plotted`() {
        val result = compute(
            points = listOf(point(start.plusDays(2), 170f), point(start.plusDays(8), 180f)),
            weighIns = listOf(weighIn(0, 80f), weighIn(6, 84f), weighIn(12, 90f))
        )

        assertEquals(80f to 90f, result.kgRange)
        val ys = result.ratioSegments.flatMap { it.y }
        assertEquals(ys.min() to ys.max(), result.ratioRange)
    }

    @Test
    fun `carried-forward ratio points after the last weigh-in appear in ratioSegments without extending bodyweight`() {
        val result = compute(
            points = listOf(
                point(start.plusDays(2), 160f),
                point(start.plusDays(6), 168f),
                point(start.plusDays(11), 176f)
            ),
            weighIns = listOf(weighIn(0, 80f), weighIn(6, 84f))
        )

        assertEquals(listOf(0f, 6f), result.bodyweightSegments.single().x)
        assertEquals(listOf(2f, 6f, 11f), result.ratioSegments.single().x)
        assertEquals(176f / 84f, result.latestRatio!!, 0.0001f)
    }

    @Test
    fun `yearly mode groups early and late dates in the same month onto one x index with mid-month startDate`() {
        val midMonthStart = LocalDate.of(2025, 1, 15)
        val result = RelativeStrengthCalculator.compute(
            points = listOf(
                point(LocalDate.of(2025, 2, 2), 160f),
                point(LocalDate.of(2025, 2, 25), 170f)
            ),
            weighIns = listOf(
                BodyweightReading(LocalDate.of(2025, 2, 2), 80f),
                BodyweightReading(LocalDate.of(2025, 2, 25), 84f)
            ),
            startDate = midMonthStart,
            periodWeeks = 52,
            today = LocalDate.of(2025, 3, 20)
        )

        assertEquals(listOf(1f), result.weighInX)
        assertEquals(listOf(82f), result.weighInY)
        assertEquals(listOf(1f), result.ratioSegments.single().x)
    }
}
