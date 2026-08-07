package com.example.mymenuapp.domain

import com.example.mymenuapp.data.repository.StagnationStatus
import java.util.Locale

enum class ReadinessTone { ERROR, WARN, GOOD, NEUTRAL }
enum class ReadinessIcon { TREND_UP, TREND_DOWN, TREND_FLAT, SPEED }

data class ReadinessVerdict(
    val tone: ReadinessTone,
    val icon: ReadinessIcon,
    val headline: String,   // short — the status strip (the scanned-first dom word)
    val detail: String      // long  — the coach prose box
)

/**
 * Turns raw progress signals into the coaching verdict shown on the analytics screen.
 *
 * Pure logic, deliberately kept out of the ViewModel: this decides whether the lifter is
 * told to hold the line or to deload, so its branches are worth testing directly rather
 * than through a ViewModel that needs eight repositories to construct.
 */
object ReadinessAdvisor {

    /**
     * @param fatiguePercent the current Form Gap. Both REGRESSING branches used to assert "with
     *   high fatigue" as fixed prose while this function took no fatigue argument at all — so
     *   the app claimed high fatigue three lines above its own fatigue reading, which could be
     *   sitting at 1% in green. A falling peak with intact day-to-day form is a peaking problem,
     *   not a recovery one, and the two call for opposite responses.
     * @param fatigueReliable false when too few recent sessions carry an RPE for the gap to mean
     *   anything. An unreliable reading must not be used to talk the lifter OUT of a deload
     *   either — absence of evidence is not evidence of freshness.
     */
    fun verdictFor(
        stagnation: StagnationStatus,
        volumeChange: Float,
        isHighVolume: Boolean,
        inHighVolumeBlock: Boolean,
        oneRMChangeKg: Float,
        weeks: Int,
        fatiguePercent: Float = 0f,
        fatigueReliable: Boolean = true
    ): ReadinessVerdict {
        // Corroborated only when the gap is both trustworthy and actually elevated — at least
        // one rep below form. An unreliable gap leaves the fatigue claim unmade rather than
        // denied, which is why this is not simply `fatiguePercent <= NOTABLE`.
        val fatigueCorroborated =
            fatigueReliable && fatiguePercent >= FormGapCalculator.NOTABLE_GAP_PERCENT
        val fatigueContradicted =
            fatigueReliable && fatiguePercent < FormGapCalculator.NOTABLE_GAP_PERCENT
        val kg = String.format(Locale.US, "%+.1f", oneRMChangeKg) + "kg"
        val vol = String.format(Locale.US, "%+.0f", volumeChange) + "%"
        val gap = String.format(Locale.US, "%.1f", fatiguePercent) + "%"
        // Only claims fatigue when the gap actually shows it. When the reading is unreliable the
        // phrase is simply absent — the verdict still stands on the 1RM trend, it just stops
        // asserting a cause it cannot see.
        val fatiguePhrase = if (fatigueCorroborated) " with high fatigue (Form Gap $gap)" else ""
        return when (stagnation) {
            StagnationStatus.PROGRESSING ->
                if (volumeChange > 10) ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.SPEED,
                    "PROGRESSING — hold the line",
                    "1RM $kg over ${weeks}w on high volume ($vol). Hold the line."
                ) else ReadinessVerdict(
                    ReadinessTone.GOOD, ReadinessIcon.TREND_UP,
                    "PROGRESSING — block is working",
                    "1RM $kg over ${weeks}w ($vol volume). Block is working."
                )
            StagnationStatus.PLATEAU ->
                if (isHighVolume) ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.TREND_FLAT,
                    "PLATEAU — hold or adjust",
                    "1RM flat ($kg) despite $vol volume. Consider a deload."
                ) else ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.TREND_FLAT,
                    "PLATEAU — hold or adjust",
                    "1RM flat ($kg) over ${weeks}w. Add volume or refine technique."
                )
            StagnationStatus.SLOWING ->
                if (inHighVolumeBlock) ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.SPEED,
                    "SLOWING — expected in volume block",
                    "1RM $kg over ${weeks}w ($vol volume) — slowing is expected in a high-volume block. Hold unless fatigue stays high after a deload."
                ) else ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.SPEED,
                    "SLOWING — check recovery",
                    "1RM $kg over ${weeks}w ($vol volume) — progress slowing. Check sleep / stress."
                )
            StagnationStatus.REGRESSING -> when {
                // The peak fell but day-to-day form is intact. Deloading here costs training
                // for a problem the lifter does not have.
                fatigueContradicted -> ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.TREND_DOWN,
                    "REGRESSING — peak down, form intact",
                    "1RM $kg over ${weeks}w, but Form Gap is only ${gap} — your working form is holding. Looks like missing peaking rather than fatigue: take a heavier single before deloading."
                )
                inHighVolumeBlock -> ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.SPEED,
                    "REGRESSING — transient, deload to restore",
                    "1RM $kg over ${weeks}w${fatiguePhrase} — a transient dip is common late-accumulation. A deload week should restore it."
                )
                else -> ReadinessVerdict(
                    ReadinessTone.ERROR, ReadinessIcon.TREND_DOWN,
                    "REGRESSING — deload recommended",
                    "1RM $kg over ${weeks}w${fatiguePhrase}. Deload recommended."
                )
            }
            StagnationStatus.NO_DATA, StagnationStatus.INSUFFICIENT_DATA ->
                ReadinessVerdict(
                    ReadinessTone.NEUTRAL, ReadinessIcon.TREND_FLAT,
                    "BASELINE — keep logging",
                    "Not enough data yet — keep logging ~2 weeks on this lift."
                )
        }
    }
}
