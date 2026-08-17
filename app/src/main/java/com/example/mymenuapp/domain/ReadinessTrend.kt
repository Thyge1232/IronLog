package com.example.mymenuapp.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.SortedMap

/** One session's post-workout survey, as the lifter answered it. */
data class SessionReadiness(
    val date: LocalDate,
    /** 1–5, higher is better sleep. */
    val sleepQuality: Int?,
    /** 1–5, higher is more life stress. */
    val lifeStress: Int?,
    /** 0–10, higher is a harder-feeling session. */
    val sessionFatigue: Float?
)

/** One plotted channel. Empty when the lifter never answered that question in the window. */
data class ReadinessSeries(
    val xs: List<Float> = emptyList(),
    val ys: List<Float> = emptyList()
) {
    val hasData: Boolean get() = ys.isNotEmpty()
}

data class ReadinessTrend(
    val sessionFatigue: ReadinessSeries = ReadinessSeries(),
    val lifeStress: ReadinessSeries = ReadinessSeries(),
    val sleepDebt: ReadinessSeries = ReadinessSeries(),
    val hasData: Boolean = false
)

/**
 * Plots what the lifter actually reported about their own recovery.
 *
 * Every other signal on the analytics screen *infers* fatigue from performance.
 * [FormGapCalculator] in particular derives it from e1RM, which is quantised in ~3% steps by
 * the rep count and, because its baseline absorbs each dip, decays toward zero exactly when
 * fatigue is sustained. These three numbers are measured, not inferred: their weakness is
 * subjectivity, not arithmetic, and it is a different weakness — which is the point of showing
 * them beside it rather than instead of it.
 */
object ReadinessTrendCalculator {

    /** Top of the shared scale. Everything is mapped onto 0..10 so one axis can carry all three. */
    const val WORST = 10f

    /** Sleep and stress are logged 1–5; doubling puts them on the session-RPE 0–10 scale. */
    private const val FIVE_POINT_TO_TEN = 2f

    /** 1–5 life stress on the shared 0–10 scale. Called by [WellnessSignal] rather than restated
     * there: one conversion, one definition (CLAUDE.md rule 14). */
    internal fun stressOnScale(lifeStress: Int): Float = lifeStress * FIVE_POINT_TO_TEN

    /** 1–5 sleep quality as sleep DEBT, so up is worse for all three channels. Shared likewise. */
    internal fun sleepDebtOnScale(sleepQuality: Int): Float = (6 - sleepQuality) * FIVE_POINT_TO_TEN

    fun compute(
        sessions: List<SessionReadiness>,
        startDate: LocalDate,
        periodWeeks: Int,
        today: LocalDate = LocalDate.now()
    ): ReadinessTrend {
        val isYearly = periodWeeks >= 52

        // R1: derived from the window, not from its name. `startDate` is snapped back to the
        // previous Monday, so `periodWeeks * 7` is short by up to six days and the day filter
        // below then dropped the newest readings — the ones a lifter is most likely to be
        // looking for. Same bug and same fix as StrengthTrend and FormGapCalculator; the three
        // charts share an x-space and have to share its length too.
        val periodDays = ChronoUnit.DAYS.between(startDate, today).toFloat()
        val monthCount = ChronoUnit.MONTHS.between(startDate, today.withDayOfMonth(1)).toInt()

        // Same x-space as the Form Gap chart directly above: day offsets, or month indices on
        // the yearly view. The two cards are read against each other, so they must agree.
        fun xFor(date: LocalDate): Float? = if (isYearly) {
            val month = ChronoUnit.MONTHS.between(startDate, date).toInt()
            month.toFloat().takeIf { month in 0..monthCount }
        } else {
            val day = ChronoUnit.DAYS.between(startDate, date).toFloat()
            day.takeIf { it in 0f..periodDays }
        }

        // Mean, not worst. A month is summarised by how it generally felt; taking the maximum
        // would let one brutal session paint an otherwise easy month as a bad patch — the same
        // flaw that makes the yearly Form Gap chart hard to read. Two sessions on one day are
        // averaged for the same reason.
        fun channel(value: (SessionReadiness) -> Float?): ReadinessSeries {
            val byX: SortedMap<Float, MutableList<Float>> = sortedMapOf()
            sessions.forEach { session ->
                val y = value(session) ?: return@forEach
                val x = xFor(session.date) ?: return@forEach
                byX.getOrPut(x) { mutableListOf() }.add(y)
            }
            if (byX.isEmpty()) return ReadinessSeries()
            return ReadinessSeries(
                xs = byX.keys.toList(),
                ys = byX.values.map { samples -> samples.average().toFloat() }
            )
        }

        // All three are oriented so that UP = WORSE, or the reader has to hold two opposite
        // conventions in their head at once while tired. Session RPE and stress already run
        // that way; good sleep is a low number here because it is plotted as sleep DEBT.
        val fatigue = channel { it.sessionFatigue }
        val stress = channel { it.lifeStress?.let(::stressOnScale) }
        val sleepDebt = channel { it.sleepQuality?.let(::sleepDebtOnScale) }

        return ReadinessTrend(
            sessionFatigue = fatigue,
            lifeStress = stress,
            sleepDebt = sleepDebt,
            hasData = fatigue.hasData || stress.hasData || sleepDebt.hasData
        )
    }
}
