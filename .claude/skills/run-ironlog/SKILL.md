---
name: run-ironlog
description: Build, install and drive IronLog on the connected physical phone, and capture screens. Use whenever a change needs to be seen working in the real app rather than only in tests, or when a screenshot of a screen is needed. Covers the adb specifics this app needs — steppers that ignore taps, saves that silently do not persist, and scroll gestures that can edit the user's program.
---

# Running IronLog on the device

The target is the user's **physical phone holding their real training history**. Not an
emulator, and not disposable data. Everything below exists because a shortcut failed here
once.

## Before anything else

`adb` is on PATH on this machine (verified 2026-10-20; the SDK path under
`AppData/Local/Android/Sdk` does not exist here). From the Bash tool:

```bash
adb devices
```

If no device is listed, ask the user to plug the phone in and stop — do not install
against nothing and report success.

Build and install with `./gradlew installDebug`. Never `adb uninstall` to resolve a
signing mismatch: it deletes the user's logged training history. See `AGENTS.md` rule 3.

## Waking and launching

```
$ADB shell input keyevent KEYCODE_WAKEUP
$ADB shell cmd statusbar collapse
$ADB shell monkey -p com.example.ironlog -c android.intent.category.LAUNCHER 1  # main/daglig; redesign-grenen bruger com.example.ironlog.redesign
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

**Any path *on the device* needs `MSYS_NO_PATHCONV=1`.** Git Bash rewrites a leading
`/data/...` or `/sdcard/...` into a Windows path before adb ever sees it, and the failure
is quiet: the command appears to succeed and the file arrives at 75 bytes.

```
export MSYS_NO_PATHCONV=1
$ADB shell "screencap -p /data/local/tmp/x.png"
$ADB exec-out cat /data/local/tmp/x.png > "$SCRATCHPAD/x.png"
```

Check the size of what you pulled before reading it. `/sdcard/` may not be writable by
the shell user at all; `/data/local/tmp/` is. Clean up afterwards.

Screenshots are the most expensive thing in a device session by a wide margin — a full
screen is worth roughly a thousand lines of code in tokens. Capture to answer a specific
question, not to look around. Prefer one capture after a batch of actions over one per
action, and reason from the code between captures.

Write them to the scratchpad. `docs/<skærm>/screenshots/` belongs to the UX pipeline's reviewer
agent (`ux-review`) and is not a general dumping ground.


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

Say which route applies before touching anything. `AGENTS.md` rules 20 and 21.

Koordinater, tryk, swipe og indfangning af trykket tilstand:

Detaljerne staar i `REFERENCE-adb.md` i denne mappe.
