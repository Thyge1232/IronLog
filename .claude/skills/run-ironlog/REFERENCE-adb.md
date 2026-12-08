# ADB interaction & current app layout (`run-ironlog` reference)

## Coordinates (NEVER apply a blind scale multiplier)

- Always verify the real device resolution with `adb shell wm size` and compare against the captured PNG's pixel dimensions (`uimeasure.py` / PIL) — or read exact pixel bounds directly from `uiautomator dump` (`bounds="[x1,y1][x2,y2]"`). Do **not** blindly multiply coordinates by a client-specific factor.
- Coordinates go stale immediately when anything scrolls. Always read targets from the newest capture/dump. If an accidental tap mutates user data, undo it immediately, re-capture, and report plainly.

## Pressing things

- Navigation (tabs, rows, chevrons, dialog buttons): `adb shell input tap X Y`
- **Steppers & numeric grid cells ignore instant taps** (`MuscleTargetEditorSheet`, Program Builder cells). Use a 120 ms hold-swipe:
  ```bash
  adb shell input swipe X Y X Y 120
  ```
  Verify the first press on a fresh capture before repeating.

## Capturing a pressed state (safe against live data)

Use `CANCEL`, never `UP`, when photographing ripples/press states over interactive controls that mutate data:
```bash
export MSYS_NO_PATHCONV=1
adb shell "input motionevent DOWN X Y; sleep 0.2; screencap -p /data/local/tmp/p.png; input motionevent CANCEL X Y"
adb exec-out cat /data/local/tmp/p.png > "<scratch>/p.png"
adb shell "rm -f /data/local/tmp/p.png"
```
Keep sleep `< 500 ms` so value cells don't trigger `detectDragGesturesAfterLongPress`.

## Scrolling without editing

Program Builder & Log cells support swipe-to-step after long press. Scroll along the left margin rather than through KG/REPS/RPE columns:
```bash
adb shell input swipe 300 1700 300 900 400
```

## Current app layout (`main`, #1 / #116 / #126)

- **4 bottom tabs** (left to right, `BottomNavDestination.kt`): `Today` · `Program` · `Exercises` · `Progress`.
- **Settings & Backup:** in the top-bar overflow menu (`IronLogScaffold.kt`).
- **AI Coach:** accessible from `Progress` (`ProgressScreen.kt`) and top-bar overflow.
- **Empty day on `Today`:** offers `Copy from history` / template start (sheets open read-only; close with X).
- **Program Builder & Volume Cockpit:** `Program` tab → tap a program card to open the Builder; open Volume Cockpit from the Builder's volume summary card (periodization lives inside Volume Cockpit, #116).
- **Muscle volume bar on `Today`:** shows completed hard sets in the current rotation over the rotation-scaled target (numerator and denominator are meant to differ mid-rotation).
