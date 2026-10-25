## Coordinates

A capture is 1080x2400 but is presented at 900x2000. **Coordinates read off the image
must be multiplied by 1.2** before being passed to `input`.

Coordinates go stale the moment anything scrolls. If two consecutive actions do not land
where expected, re-capture and re-measure instead of adjusting by feel — a tap that
misses is indistinguishable from a tap that lands on something invisible, and on this
device it may land on the user's data.

That is not hypothetical. On 2026-08-10 a chevron was tapped at the y it had occupied in
an *earlier* screen state; the DateStrip had since scrolled into view and moved it, and
the tap landed on a set's check-toggle and logged the set in the user's real training log
for that day. It was undone by pressing the same toggle again and verified on a fresh
capture — but the rule is: **read the target's position from the newest screenshot, every
time, even when you "just" measured it.** Re-capturing is cheaper than the alternative.

If you do write something by accident: undo it immediately, re-capture, and state plainly
what happened and what the state is now. Do not leave it for the user to discover.

## Pressing things

Navigation — tabs, rows, chevrons, dialog buttons — works with:

```
$ADB shell input tap X Y
```

**Steppers and grid cells do not.** The `+`/`−` buttons in `MuscleTargetEditorSheet` and
the numeric cells in the program builder ignore an instant tap completely. They need a
press with duration:

```
$ADB shell input swipe X Y X Y 120
```

Verify with a capture after the **first** press before repeating it N times. Twelve
presses that changed nothing look exactly like twelve presses that missed.

## Capturing a pressed state

A ripple or state layer needs the pointer held down *and* a beat before the capture, or
`screencap` returns the frame from before the ripple's first frame — which looks exactly
like feedback that isn't there. That misdiagnosis cost a round.

Use `CANCEL`, never `UP`, whenever the thing under the finger writes to the user's data.
`CANCEL` guarantees no click fires, so a check-toggle can be photographed without logging
a set:

```
$ADB shell "input motionevent DOWN 959 763; sleep 0.2; \
            screencap -p /data/local/tmp/p.png; \
            input motionevent CANCEL 959 763"
```

Holding longer than ~500ms starts a long-press instead, which on a value cell begins a
drag. Keep the sleep short.

## Scrolling without editing

The builder's grid cells implement swipe-to-step through
`detectDragGesturesAfterLongPress`. A slow scroll over the exercise rows can change a
programmed value. Scroll from the left margin:

```
$ADB shell input swipe 300 1700 300 900 400
```

Not down the middle, and not through the Sets/Reps/Kg/RPE columns.

## What the app looks like

Bottom navigation, left to right: `Analytics`, `Log`, `Programs`, `Library`, `Settings`; AI Coach Studio is the `AI export` icon top-right on Analytics. A rest day shows `Copy from History` / `Import Template` (sheets open without writing; close with X).

To reach the program builder: `PROGRAMS` tab → tap the active program's name (not the
`Continue` button). The front-page card there holds Rotation length, Weekly targets and
Planned Volume.

The muscle bar at the top of the LOG screen shows work done so far in the current
rotation over the rotation-scaled target — the numerator and denominator are meant to
differ, that is not a bug.
