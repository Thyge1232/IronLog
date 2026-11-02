package com.example.mymenuapp.ui.theme

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

// ═════════════════════════════════════════════════════════════════
// TOUCH FEEDBACK — the same figure as SignalRole, one channel over
// ═════════════════════════════════════════════════════════════════
//
// The app had haptics at 53 call sites across 14 files, and exactly TWO constants between them:
// `LongPress` (29) and `TextHandleMove` (24). Every one of those call sites picked its constant
// by hand, which is the same thing that happened to colour before `SignalRole` — a component
// deciding for itself what a thing should FEEL like, instead of saying what it MEANS.
//
// Two words is not enough vocabulary for what the app actually does. Counting the distinct
// meanings already on screen: a numpad key, one step on a scale, a rapid repeat while holding,
// a set logged, a set un-logged, a workout finished, a limit refused, a row picked up for
// dragging. Eight meanings, two vibrations — so most of them are wearing the wrong one:
//
//   - `LongPress` is the heaviest constant in the set and means "you have held this down long
//     enough". It is currently fired on PLAIN TAPS: the confirm dialog's confirm button, the
//     three AI-export destination buttons, the set-completed toggle. A tap that kicks like a
//     long-press reads as "something big happened" every time anything happens at all.
//   - `TextHandleMove` is the text-selection handle scrubbing between characters. It is being
//     used as the generic light tick — which is the right WEIGHT and the wrong NAME, and the
//     name is what the platform maps to a waveform. It may not stay the right weight.
//
// Compose UI 1.10.1 (verified against the resolved artifact, not assumed) ships eleven more:
// `KeyboardTap`, `SegmentTick`, `SegmentFrequentTick`, `ToggleOn`, `ToggleOff`, `Confirm`,
// `Reject`, `ContextClick`, `GestureEnd`, `GestureThresholdActivate`, `VirtualKey`. The app
// used none of them. The vocabulary was there the whole time.
//
// TWO shared components had no feedback at all — the numpad and the stepper, which are the two
// surfaces a lifter touches most during a session. In the stepper's case not even a visual one.
// That is the drift running backwards: ad-hoc call sites in screens got attention because
// someone was looking at that screen, and the shared components got none because they belong to
// nobody's screen.
//
// `IronLogButtons` also has no haptic and is deliberately LEFT that way. P7 decided it, and the
// reasoning is recorded at IronLogConfirmDialog's confirm button: `IronLogPrimaryButton` backs
// "Close", "Done" and "Apply" as well as the actions that commit, so a buzz on every filled
// button turns the signal into background noise. That decision is the same principle this file
// is built on — feedback that fires for everything communicates nothing — and it is why
// [TouchRole.COMMIT] is a role a call site opts into rather than something a component asserts
// on its behalf.

/**
 * What a touch MEANS, independent of which vibration expresses it.
 *
 * Components take a role, never a [HapticFeedbackType] — the same rule `SignalRole` sets for
 * colour, and for the same reason: the mapping is a design decision that belongs in one place,
 * so it can be retuned once when a device or a Compose version changes what a constant feels
 * like.
 */
enum class TouchRole {
    /**
     * A key on the numpad. `KeyboardTap` exists for precisely this and the app never used it.
     *
     * Deliberately its own role rather than sharing [TICK]: a digit is not a step on a scale,
     * it is a character. The distinction is invisible today (both are light) and will matter
     * the first time the pad and the steppers are tuned against each other.
     */
    KEY,

    /**
     * One discrete step on a scale — a stepper press, a segmented pick, a slider notch.
     *
     * `SegmentTick` rather than the `TextHandleMove` these sites use today. Same intended
     * weight, but named for what is happening.
     */
    TICK,

    /**
     * The repeats inside a hold, after the first.
     *
     * `SegmentFrequentTick` is the platform's own answer to "this is going to fire many times
     * per second, make it lighter" — without it, [RepeatablePressBox]'s 90ms repeat would fire
     * eleven full ticks a second and buzz rather than tick. The FIRST step of a hold is [TICK];
     * only the repeats are this.
     */
    TICK_REPEAT,

    /** A discrete state turned on: a set logged, a filter enabled, a day selected. */
    TOGGLE_ON,

    /** The same state turned off. Separate from [TOGGLE_ON] because the platform is. */
    TOGGLE_OFF,

    /**
     * A terminal or destructive action going through: finish workout, delete, confirm a dialog.
     *
     * This is the weight the app currently spends on ordinary taps. Reserving it is most of the
     * point of this enum — a confirmation that feels like everything else confirms nothing.
     */
    COMMIT,

    /**
     * The control refused: a stepper at its limit, a disabled edge, a save that cannot go
     * through. The app has no vocabulary for this at all today, which is why a stepper that
     * ignores a tap is indistinguishable from a stepper that did not receive it.
     */
    REJECT,

    /**
     * A drag picked something up.
     *
     * The one place `LongPress` is genuinely correct, and it keeps it — the reorderable exercise
     * list, the program builder's day rows.
     */
    GRAB,

    /**
     * Not an acknowledgement of anything the lifter did — the app interrupting them.
     *
     * Exactly one site: the rest timer expiring. It has to be the heaviest thing in this enum
     * because it competes with a gym, a phone in a pocket and someone mid-set, and because it is
     * the only feedback here that has to work when nobody is touching the screen.
     *
     * It is called out separately rather than folded into [COMMIT] because it is the one case
     * where "make it stronger" is the right instinct. Every other role in this file is fighting
     * the opposite battle.
     */
    ALERT,

    /** Exactly one site: a new all-time PR in Log. */
    PR,
}

/**
 * The single mapping from meaning to waveform. Change a feel here, not at 53 call sites.
 */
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

/**
 * Fire the feedback for [role].
 *
 * An extension on [HapticFeedback] rather than a new composable on purpose: every existing call
 * site already holds `val haptic = LocalHapticFeedback.current`, so migrating one is a rename
 * and not a restructure — `haptic.performHapticFeedback(HapticFeedbackType.LongPress)` becomes
 * `haptic.perform(TouchRole.COMMIT)`. A migration that touches 53 sites has to be mechanical to
 * be safe.
 */
fun HapticFeedback.perform(role: TouchRole) {
    performHapticFeedback(role.hapticType)
}

/**
 * Fire [onTrue] when [condition] holds and [TouchRole.REJECT] when it does not.
 *
 * For the case the app has been silent about: a control that is on screen, enabled-looking, and
 * declines. `stepper.perform(canIncrease, TouchRole.TICK)` says "tick if it moved, buzz if it
 * did not" in one line, so the refusing branch is as hard to forget as the accepting one.
 */
fun HapticFeedback.perform(condition: Boolean, onTrue: TouchRole) {
    perform(if (condition) onTrue else TouchRole.REJECT)
}
