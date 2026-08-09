---
name: run-ironlog
description: Build, install and drive IronLog on the connected physical phone, and capture screens. Use whenever a change needs to be seen working in the real app rather than only in tests, or when a screenshot of a screen is needed. Covers the adb specifics this app needs — steppers that ignore taps, saves that silently do not persist, and scroll gestures that can edit the user's program.
---

# Running IronLog on the device

The target is the user's **physical phone holding their real training history**. Not an
emulator, and not disposable data. Everything below exists because a shortcut failed here
once.

## Before anything else

`adb` is not on PATH. From the Bash tool:

```
ADB=/c/Users/thyge/AppData/Local/Android/Sdk/platform-tools/adb.exe
$ADB devices
```

If no device is listed, ask the user to plug the phone in and stop — do not install
against nothing and report success.

Build and install with `./gradlew installDebug`. Never `adb uninstall` to resolve a
signing mismatch: it deletes the user's logged training history. See CLAUDE.md rule 3.

## Waking and launching

```
$ADB shell input keyevent KEYCODE_WAKEUP
$ADB shell cmd statusbar collapse
$ADB shell monkey -p com.example.ironlog -c android.intent.category.LAUNCHER 1
```

The screen sleeps quickly. If a capture comes back black, it slept — wake it and retry
rather than concluding the app crashed. `KEYCODE_WAKEUP` does not dismiss a lock screen;
if the lock screen is up, ask the user to unlock rather than swiping blindly, because a
stray swipe lands on whatever is behind it.

## Capturing a screen

```
$ADB exec-out screencap -p > "$SCRATCHPAD/name.png"
```

Run the redirect from the **Bash** tool. PowerShell 5.1's `>` re-encodes the stream as
text and corrupts the PNG.

Screenshots are the most expensive thing in a device session by a wide margin — a full
screen is worth roughly a thousand lines of code in tokens. Capture to answer a specific
question, not to look around. Prefer one capture after a batch of actions over one per
action, and reason from the code between captures.

Write them to the scratchpad. `docs/screenshots/` belongs to the UX pipeline's reviewer
agent (see AGENTS.md) and is not a general dumping ground.

## Coordinates

A capture is 1080x2400 but is presented at 900x2000. **Coordinates read off the image
must be multiplied by 1.2** before being passed to `input`.

Coordinates go stale the moment anything scrolls. If two consecutive actions do not land
where expected, re-capture and re-measure instead of adjusting by feel — a tap that
misses is indistinguishable from a tap that lands on something invisible, and on this
device it may land on the user's data.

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

## Scrolling without editing

The builder's grid cells implement swipe-to-step through
`detectDragGesturesAfterLongPress`. A slow scroll over the exercise rows can change a
programmed value. Scroll from the left margin:

```
$ADB shell input swipe 300 1700 300 900 400
```

Not down the middle, and not through the Sets/Reps/Kg/RPE columns.

## A write is not saved until it has been re-read

`Save All` in the volume sheet has appeared to work and not persisted. Pressing the
button is not evidence.

**Close the sheet, reopen it, and read the value from a fresh capture.** Only then report
the change as done. This applies to anything that mutates the user's data.

## Changing the user's data at all

Prefer not to. Three routes exist and they are not interchangeable:

- **A code default** (`getDefaultTarget`) only affects muscles with no saved row. If the
  user has saved rows, the code change is inert for them.
- **A data migration** is heavier and, on a real training history, rarely worth it.
- **The UI** is usually theirs to drive — ten seconds for them, thirty-four presses over
  adb for us.

Say which route applies before touching anything. CLAUDE.md rules 20 and 21.

## What the app looks like

Bottom navigation, left to right: `AI`, `ANALYTICS`, `LOG`, `PROGRAMS`, `LIBRARY`.

To reach the program builder: `PROGRAMS` tab → tap the active program's name (not the
`Continue` button). The front-page card there holds Rotation length, Weekly targets and
Planned Volume.

The muscle bar at the top of the LOG screen shows work done so far in the current
rotation over the rotation-scaled target — the numerator and denominator are meant to
differ, that is not a bug.
