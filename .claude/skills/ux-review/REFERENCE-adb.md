# ADB-evidens (reference)

Enheden er ejerens fysiske telefon med live træningshistorik (`AGENTS.md` §4 pkt. 1–3).

- **Spørg før tryk/scroll:** `screencap` og `uiautomator dump` er rene læsninger, men navigation, scroll og tryk kræver ejerens eksplicitte ja til hele capture-serien på én gang. Stil skærmen tilbage bagefter.
- **Forbudt på enheden:** Kør aldrig `connectedAndroidTest`, afinstallér aldrig appen, tænd aldrig TalkBack (`touch_exploration_enabled`), og slå **aldrig** Wi-Fi eller mobildata fra via `adb shell svc`.
- **Hent al evidens i én samlet runde før analysen:**
  - `adb exec-out screencap -p > docs/<skærmnavn>/screenshots/<skærm>-<tilstand>-foer.png` (redirect fra Git Bash, aldrig PowerShell `>`).
  - `MSYS_NO_PATHCONV=1 adb shell uiautomator dump /sdcard/d.xml && MSYS_NO_PATHCONV=1 adb pull /sdcard/d.xml docs/<skærmnavn>/dumps/dump-<tilstand>.xml && adb shell rm /sdcard/d.xml`.
  - **Temaskift:** appens `ThemeMode` (`UserPreferencesRepository.kt:38`) er `SYSTEM` som standard; skift med `adb shell cmd uimode night yes|no`, læs udgangsværdien med `adb shell cmd uimode night` først og sæt den tilbage bagefter. Er `ThemeMode` låst til LIGHT/DARK, skiftes i appens Settings (kræver ja).
  - Verificér med `md5sum`, at to tilstandsbilleder ikke er identiske, og konvertér bounds til dp via `adb shell wm density` (`dp = px / (density / 160)`, typisk `440 dpi` = `2,75 px/dp`).
