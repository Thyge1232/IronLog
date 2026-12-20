package com.example.ironlog.ui.theme

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType


// What a touch MEANS, independent of which vibration expresses it; components take a role, never a [HapticFeedbackType].
enum class TouchRole {
    // A key on the numpad; deliberately its own role rather than sharing [TICK] because a digit is a character, not a step.
    KEY,

    // One discrete step on a scale — a stepper press, a segmented pick, a slider notch; maps to `SegmentTick`.
    TICK,

    // The repeats inside a hold after the first; maps to `SegmentFrequentTick` because [RepeatablePressBox] fires every 90ms and a full tick would buzz.
    TICK_REPEAT,

    // A discrete state turned on: a set logged, a filter enabled, a day selected.
    TOGGLE_ON,

    // That state turned off. Separate from [TOGGLE_ON] because the platform is.
    TOGGLE_OFF,

    // A terminal or destructive action going through: finish workout, delete, confirm a dialog.
    COMMIT,

    // The control refused: a stepper at its limit, a disabled edge, a save that cannot go through.
    REJECT,

    // A drag picked something up; the one place `LongPress` is genuinely correct (reorderable exercise list, day rows).
    GRAB,

    // Not an acknowledgement — the app interrupting the lifter; exactly one site: the rest timer expiring. It must work when nobody is touching the screen.
    ALERT,

    // Exactly one site: a new all-time PR in Log.
    PR,
}

// The single mapping from meaning to waveform; change a feel here, not at every call site.
val TouchRole.hapticType: HapticFeedbackType
    get() = when (this) {
        TouchRole.KEY -> HapticFeedbackType.KeyboardTap
        TouchRole.TICK -> HapticFeedbackType.SegmentTick
        TouchRole.TICK_REPEAT -> HapticFeedbackType.SegmentFrequentTick
        TouchRole.TOGGLE_ON -> HapticFeedbackType.ToggleOn
        TouchRole.TOGGLE_OFF -> HapticFeedbackType.ToggleOff
        TouchRole.COMMIT -> HapticFeedbackType.Confirm
        TouchRole.REJECT -> HapticFeedbackType.Reject
        TouchRole.GRAB -> HapticFeedbackType.LongPress
        TouchRole.ALERT -> HapticFeedbackType.LongPress
        TouchRole.PR -> HapticFeedbackType.Confirm
    }

// Fire the feedback for [role]; an extension on [HapticFeedback] rather than a composable so call sites migrate with a rename.
fun HapticFeedback.perform(role: TouchRole) {
    performHapticFeedback(role.hapticType)
}

// Fire [onTrue] when [condition] holds and [TouchRole.REJECT] when it does not, so a refusing branch is as hard to forget as an accepting one.
fun HapticFeedback.perform(condition: Boolean, onTrue: TouchRole) {
    perform(if (condition) onTrue else TouchRole.REJECT)
}
