package com.example.mymenuapp.domain

import com.example.mymenuapp.data.repository.StagnationStatus
import com.example.mymenuapp.data.repository.StagnationTrigger
import java.util.Locale

/**
 * ERROR has no producer. The REGRESSING `else` branch below was the only one, and the owner
 * dropped it to WARN on 2026-08-14: one lift's regression must not fire the app's only red state.
 *
 * **It is kept anyway**, against this repo's habit of deleting dead code with the thing it
 * belonged to, because the scale it was reserved for does not exist yet — a verdict across lifts.
 * `detectStagnation` is per-exercise and nothing aggregates (open finding PR-04). Documented
 * exception on the same footing as [com.example.mymenuapp.data.repository.AnalyticsRepository]'s
 * `getActualPR`; if you are here to remove an unused constant, that is the reason not to.
 */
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
     * @param oneRMChangeKg the change in the 1RM TREND (mean daily top-set e1RM), not in the
     *   peak. It must come from the same two windows that produced [stagnation], because it is
     *   printed inside the sentence [stagnation] chose. When the two came from different
     *   statistics the screen said "PROGRESSING" above "-8.1kg".
     * @param trigger which signal reached [stagnation]. The classification uses `||`, so volume
     *   alone can land on REGRESSING while the trend climbs; naming the signal keeps the headline
     *   from asserting a strength verdict the kilos beside it deny.
     * @param wellnessElevated the lifter's own sleep / stress / session-RPE answers, averaged by
     *   [WellnessSignal]. Measured where the Form Gap is inferred, so it may only BLOCK the
     *   "form intact" exit — it never corroborates fatigue in its place.
     * @param wellnessReliable false when too few recent sessions were answered. Withheld, not
     *   denied, exactly as [fatigueReliable].
     *
     * **The two channels do not share a window.** The Form Gap is 10 acute days against 42
     * chronic ones; wellness is the last 8 sessions. They can therefore disagree on the window
     * alone, with nothing wrong in either — which is the case the branch below exists for.
     *
     * Headlines are budgeted at **35 characters**. The status strip is a single line with
     * ellipsis, and 35 was measured on a real capture — "REGRESSING — peak down, form intact"
     * rendered whole at exactly that length. Two strings here used to exceed it and truncated
     * unseen; check any new one against the budget rather than against how it reads here.
     *
     * Details are budgeted at **115 characters**, rendered — values substituted and the fatigue
     * phrase present, since that is the longest a branch ever gets. The prose box wraps at about
     * 33 characters per line, so the budget is three or four lines. Four branches were once at
     * 114, 132, 160 and 172 while the other nine sat between 46 and 105: the same verdict box
     * asking for two lines of attention in one state and five in another, with no rule saying
     * which. Under a hard set nobody reads the five. Both budgets are enforced by tests rather
     * than by judgement, because judgement is what produced the 172.
     */
    fun verdictFor(
        stagnation: StagnationStatus,
        volumeChange: Float,
        isHighVolume: Boolean,
        inHighVolumeBlock: Boolean,
        oneRMChangeKg: Float,
        weeks: Int,
        fatiguePercent: Float = 0f,
        fatigueReliable: Boolean = true,
        trigger: StagnationTrigger = StagnationTrigger.NONE,
        wellnessElevated: Boolean = false,
        wellnessReliable: Boolean = false
    ): ReadinessVerdict {
        // Corroborated only when the gap is both trustworthy and actually elevated — at least
        // one rep below form. An unreliable gap leaves the fatigue claim unmade rather than
        // denied, which is why this is not simply `fatiguePercent <= NOTABLE`.
        val fatigueCorroborated =
            fatigueReliable && fatiguePercent >= FormGapCalculator.NOTABLE_GAP_PERCENT
        val formGapLow =
            fatigueReliable && fatiguePercent < FormGapCalculator.NOTABLE_GAP_PERCENT
        val wellnessBlocks = wellnessReliable && wellnessElevated
        // A low gap stops meaning "you are fine" the moment the lifter's own answers say
        // otherwise. Blocked, not inverted: wellness never makes the fatigue claim itself.
        val fatigueContradicted = formGapLow && !wellnessBlocks
        val kg = String.format(Locale.US, "%+.1f", oneRMChangeKg) + "kg"
        val vol = String.format(Locale.US, "%+.0f", volumeChange) + "%"
        val gap = String.format(Locale.US, "%.1f", fatiguePercent) + "%"
        // Only claims fatigue when the gap actually shows it. When the reading is unreliable the
        // phrase is simply absent — the verdict still stands on the 1RM trend, it just stops
        // asserting a cause it cannot see.
        // "(Form Gap 7.4%)" shortened to "(7.4%)": the sentence it lands in already begins with
        // "1RM trend", the tile below is labelled Form Gap, and the phrase pushed its two
        // branches past the prose budget on its own.
        val fatiguePhrase = if (fatigueCorroborated) " with high fatigue ($gap)" else ""
        return when (stagnation) {
            StagnationStatus.PROGRESSING -> when {
                // Volume rose past its threshold and the trend did not. "Block is working" would
                // claim an output that has not arrived — more work is going in than is coming out.
                trigger == StagnationTrigger.VOLUME -> ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.SPEED,
                    "MORE VOLUME — trend flat",
                    "Volume $vol over ${weeks}w but the 1RM trend is only $kg. More work going in than is coming out."
                )
                // Amber is deliberate and was re-confirmed: progress bought with a large volume
                // increase is worth a warning. The WORD carries the qualification too, because a
                // caution colour under the bare word "PROGRESSING" made the two disagree.
                volumeChange > 10 -> ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.SPEED,
                    "PROGRESSING ON HIGH VOLUME",
                    "1RM trend $kg over ${weeks}w on high volume ($vol). Hold the line."
                )
                else -> ReadinessVerdict(
                    ReadinessTone.GOOD, ReadinessIcon.TREND_UP,
                    "PROGRESSING — block is working",
                    "1RM trend $kg over ${weeks}w ($vol volume). Block is working."
                )
            }
            StagnationStatus.PLATEAU ->
                if (isHighVolume) ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.TREND_FLAT,
                    "PLATEAU — hold or adjust",
                    "1RM trend flat ($kg) despite $vol volume. Deload next session."
                ) else ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.TREND_FLAT,
                    "PLATEAU — hold or adjust",
                    "1RM trend flat ($kg) over ${weeks}w. Increase volume or review form."
                )
            StagnationStatus.SLOWING -> when {
                // Only volume dipped. "Check sleep / stress" would send the lifter after a
                // recovery problem the trend says they do not have.
                trigger == StagnationTrigger.VOLUME -> ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.TREND_DOWN,
                    "VOLUME DOWN — trend intact",
                    "Volume $vol over ${weeks}w, 1RM trend $kg. Less work, same strength — fine for a taper."
                )
                inHighVolumeBlock -> ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.SPEED,
                    "SLOWING — expected in volume block",
                    "1RM trend $kg over ${weeks}w ($vol volume). Slowing is expected in a volume block — hold."
                )
                else -> ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.SPEED,
                    "SLOWING — check recovery",
                    "1RM trend $kg over ${weeks}w ($vol volume). Review recovery metrics: sleep / stress."
                )
            }
            StagnationStatus.REGRESSING -> when {
                // Volume collapsed; the strength trend did not. This is the case that printed
                // "REGRESSING" above "+6.2kg" on a real 12-week window. Nothing about strength
                // regressed, so the headline must not say so — and the fix is a volume decision,
                // not a deload.
                trigger == StagnationTrigger.VOLUME -> ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.TREND_DOWN,
                    "VOLUME DOWN — strength holding",
                    "Volume $vol over ${weeks}w, 1RM trend $kg. A volume drop, not a strength loss — bring the work back."
                )
                // The peak fell but day-to-day form is intact. Deloading here costs training
                // for a problem the lifter does not have.
                fatigueContradicted -> ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.TREND_DOWN,
                    // "peak down" was left over from when this number was a peak comparison. It
                    // is the trend now, and the headline has to say which.
                    "REGRESSING — trend down, form ok",
                    "1RM trend $kg over ${weeks}w, Form Gap only ${gap}. Missing peaking, not fatigue — try a heavier single."
                )
                // Reached only when the branch above was blocked: the gap is low but the lifter
                // has been reporting poor recovery. It STATES the disagreement instead of
                // falling through to the deload wording below — blocking the "form intact" exit
                // must not make the app prescribe deloads more often (owner, 2026-08-14).
                // No `fatiguePhrase`: this branch fires precisely when the gap is low.
                wellnessBlocks && formGapLow -> ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.TREND_DOWN,
                    "REGRESSING — recovery reported low",
                    "1RM trend $kg over ${weeks}w, Form Gap only $gap. Your own sleep and stress disagree."
                )
                inHighVolumeBlock -> ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.SPEED,
                    // Was 41 characters and truncated on device, unseen — see the budget note
                    // on this function. The deload instruction lives in the prose below.
                    "REGRESSING — transient dip",
                    "1RM trend $kg over ${weeks}w${fatiguePhrase}. Transient dip — a deload should restore it."
                )
                // WARN, not ERROR: one lift's trend must not fire the app's only red state
                // (owner, 2026-08-14; copy aligned 2026-08-21). The headline states the trend
                // rather than prescribing a program-wide deload.
                else -> ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.TREND_DOWN,
                    "REGRESSING — trend down",
                    "1RM trend $kg over ${weeks}w${fatiguePhrase}."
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
