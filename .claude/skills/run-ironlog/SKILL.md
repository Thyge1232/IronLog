---
name: run-ironlog
description: Build, install and drive IronLog on the connected physical phone, and capture screens/UI dumps. Single ADB SSOT for IronLog — includes live-database safety rules, theme toggling, coordinate/stepper quirks, and profile vs debug builds.
---

# Running IronLog on the device (ADB SSOT)

The target is the user's **physical phone holding their real training history** (`com.example.ironlog`, #134). Never treat it as disposable data.

## Hard safety rules (`AGENTS.md` §4 *Telefonen*)

1. **NEVER `adb uninstall com.example.ironlog`** (even on signing mismatch — copy the matching `~/.android/debug.keystore` instead).
2. **NEVER run `connectedAndroidTest` / `connectedDebugAndroidTest`** against the phone (AGP uninstalls the app and wipes the database).
3. **NEVER enable TalkBack or `touch_exploration_enabled`** on the phone (verify `contentDescription` in UI dumps instead).
4. **NEVER toggle Wi-Fi/mobile data via `adb shell svc`**.
5. Ask before mutating live user data via UI taps/swipes; prefer read-only navigation + captures.

## Build, install & device check

```powershell
adb devices
```
If no device is listed, ask the user to connect the phone and stop.

- **Debug build (development / `run-as` DB access):** `.\gradlew.bat installDebug`
- **Daily driver build (`assembleProfile`):** R8-minified, non-debuggable, debug-signed (~0.8 s cold start). Note: `run-as` does not work on profile builds.
- **Poisoned Gradle build-cache (`ClassNotFoundException` on phone):** `.\gradlew.bat --no-build-cache clean assembleDebug` + `adb install --no-streaming -r -t app/build/outputs/apk/debug/app-debug.apk`.

## Waking, launching & theme switching

```bash
adb shell input keyevent KEYCODE_WAKEUP
adb shell cmd statusbar collapse
adb shell monkey -p com.example.ironlog -c android.intent.category.LAUNCHER 1
```
If the lock screen is up, ask the user to unlock rather than swiping blindly.

**Toggle system theme** (when app `ThemeMode` is `SYSTEM`, `UserPreferencesRepository.kt:34,43`):
```bash
adb shell cmd uimode night yes   # dark theme
adb shell cmd uimode night no    # light theme
```

## Capturing screens & UI dumps

Run redirects from **Git Bash** (`"C:\Program Files\Git\bin\bash.exe"`) or Python — **never** PowerShell 5.1 `>`, which corrupts binary PNGs. Always set `MSYS_NO_PATHCONV=1` for on-device paths, and use `/data/local/tmp/` (never `/sdcard/`, which may be read-only for shell):

```bash
export MSYS_NO_PATHCONV=1
adb exec-out screencap -p > "<scratch>/name.png"
adb shell "uiautomator dump /data/local/tmp/dump.xml"
adb exec-out cat /data/local/tmp/dump.xml > "<scratch>/dump.xml"
adb shell "rm -f /data/local/tmp/dump.xml"
```

Check file size before reading (a 75-byte file means path conversion broke). Useful diagnostics: `adb shell wm size`, `adb shell wm density`.

## Verifying writes & changing user data

- **A write is not saved until re-read:** close the sheet, reopen it, and confirm the value on a fresh capture.
- **Prefer not to mutate live data via ADB:** clarify first whether the right route is a code default (`getDefaultTarget` only affects unsaved rows), a migration, or the user tapping the UI themselves.

Coordinates, steppers, pressed-state capture, safe scrolling, and current 4-tab layout: see `REFERENCE-adb.md` in this folder.
