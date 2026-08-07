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

    fun verdictFor(
        stagnation: StagnationStatus,
        volumeChange: Float,
        isHighVolume: Boolean,
        inHighVolumeBlock: Boolean,
        oneRMChangeKg: Float,
        weeks: Int
    ): ReadinessVerdict {
        val kg = String.format(Locale.US, "%+.1f", oneRMChangeKg) + "kg"
        val vol = String.format(Locale.US, "%+.0f", volumeChange) + "%"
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
            StagnationStatus.REGRESSING ->
                if (inHighVolumeBlock) ReadinessVerdict(
                    ReadinessTone.WARN, ReadinessIcon.SPEED,
                    "REGRESSING — transient, deload to restore",
                    "1RM $kg over ${weeks}w with high fatigue — a transient dip is common late-accumulation. A deload week should restore it."
                ) else ReadinessVerdict(
                    ReadinessTone.ERROR, ReadinessIcon.TREND_DOWN,
                    "REGRESSING — deload recommended",
                    "1RM $kg over ${weeks}w with high fatigue. Deload recommended."
                )
            StagnationStatus.NO_DATA, StagnationStatus.INSUFFICIENT_DATA ->
                ReadinessVerdict(
                    ReadinessTone.NEUTRAL, ReadinessIcon.TREND_FLAT,
                    "BASELINE — keep logging",
                    "Not enough data yet — keep logging ~2 weeks on this lift."
                )
        }
    }
}
