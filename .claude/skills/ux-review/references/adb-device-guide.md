# ADB & Device Reference Guide for IronLog

## Target Device
- **Physical Device:** POCO F5 (serial `mba6skkfrwgi4tqw`) holding real training history.
- **Density:** 440 DPI → **2.75 px/dp** (`dp = px / 2.75`).
- **Binary Path (Windows):** `C:\Users\<user>\AppData\Local\Android\Sdk\platform-tools\adb.exe`

## Critical Safety Rule
> [!CAUTION]
> **NEVER run `connectedAndroidTest` or `connectedDebugAndroidTest`.**
> AGP uninstalls the app and permanently deletes the local SQLite database.

## Safe ADB Commands

### 1. Verification & Setup
```bash
adb -s mba6skkfrwgi4tqw devices
adb -s mba6skkfrwgi4tqw shell wm size
adb -s mba6skkfrwgi4tqw shell wm density
```

### 2. Screenshots (Direct to Disk)
```bash
# Capture screenshot directly via exec-out
adb -s mba6skkfrwgi4tqw exec-out screencap -p > docs/<screen>/screenshots/<screen>-<state>-foer.png
```

### 3. UI Automator Dumps (XML Hierarchy)
```bash
adb -s mba6skkfrwgi4tqw shell uiautomator dump /sdcard/d.xml
adb -s mba6skkfrwgi4tqw pull /sdcard/d.xml docs/<screen>/dump-<state>.xml
adb -s mba6skkfrwgi4tqw shell rm /sdcard/d.xml
```

### 4. Safe Navigation & Gestures
- **Scroll Safely:** Always scroll from the left margin (`x=300`), never through numeric columns:
  ```bash
  adb -s mba6skkfrwgi4tqw shell input swipe 300 1700 300 700 400
  ```
- **Steppers & Numeric Cells:** Require duration:
  ```bash
  adb -s mba6skkfrwgi4tqw shell input swipe X Y X Y 120
  ```
- **Return Screen to Top:** Always reset the screen before concluding:
  ```bash
  adb -s mba6skkfrwgi4tqw shell input swipe 300 700 300 1700 300
  ```
