# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Orkestratoren = den ledende session (roller og modeller: `AGENTS.md` *Subagenter og modeller*); builders og reviewere = nye `opencode run`-sessioner (skill `skriv-brief` §Opencode); skills læses fra `.agents/skills/<navn>/SKILL.md`. Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-25 (polish-runderne; næste: r3-fix → port 3 → baseline)

- **Stand & Worktrees:** `redesign` @ `e1f50677` (13 grene flettet: 7 polish + `merge-fix` + 5 r2). Eneste worktree: `E:/ironlog-r3-fix` (fixer kører). `main` @ `b2a2c133` (docs + retro; kode urørt).
- **Testtal & Porte:** port 2 (`1189 tests, 110 failed`) = 105 røde goldens + 5 unit (`ExerciseCardTest:112,126,134`, `VolumeStatusLabelTest:43`, `CustomNumpadTest:85`). `checkDesignSync` var rød pga. BOM i `DESIGN.md` → rettet i `e1f50677`; ikke verificeret endnu. `assembleDebug` grøn i port 2.
- **Udført:** alle 53 fund fra `docs/redesign/ux-review-register.md` bygget i 13 grene med frisk reviewer pr. gren (2 grene delte reviewer). 4 fund lukket som falske præmisser med målinger (`A11Y-01/03`, `DS-03`, `DS-08`, `DS-12`, `UI-07`). 11 kandidatfund fra runde 1 bygget i runde 2. Retro-ændringer: `skriv-brief` (docs før worktrees, ui-measure er Orkestratorens), `planlaegning` (max 3 spor pr. bølge), `SKABELONER` §2 (20-linjers loft håndhæves). Omdøbning: orkestratorrollen hedder kun **Orkestratoren**.

## Åbent / Næste handling

1. **`r3-fix`:** review + flet → **port 3** (`testDebugUnitTest assembleDebug verifyDesign printTestCount`). Forvent kun goldens røde.
2. **`baseline.md`:** §1 nyt testtal, §3 røde goldens som `AUTO-BESLUTTET` (#28) + re-record-betingelse. Hovedbøger i samme commit; luk `implementation_log.md` runde-poster.
3. **Re-record** af de 105 goldens (kræver ejerens godkendelse, `AGENTS.md` §3) — derefter `verifyRoborazziDebug` grøn.
4. **Ejer-test på telefonen** (`installDebug` i `E:/ironlog-redesign`), derefter fletning `redesign` → `main` (kræver "Go").
5. **Kandidater til senere runder:** `DateStrip.kt:98` "Today" i `primary`; Progress refresh-række skubber listen ~28dp og annoncerer to gange; golden med uendelig spinner (`ProgressScreenScreenshotTest.kt:235-246`); sætvægt ≥1000 kg får tusindtal i `WorkoutSetRowComponents.kt:108`; 38 rå `RoundedCornerShape` uden for `ui/theme/`; `DESIGN.md:246` peger på `IronLogCellValue` uden forbrugere.

## Nye fælder

- **PowerShell `Set-Content` skriver BOM** → `DESIGN.md`s front-matter blev ulæselig for `checkDesignSync` (port 2). Brug `[IO.File]::WriteAllText(path, text, UTF8Encoding($false))`.
- `onAllNodes` er en medlemsfunktion i denne Compose-version; `import androidx.compose.ui.test.onAllNodes` giver `Unresolved reference`.
- Front-matter i `DESIGN.md` kan kun mappe til `ColorScheme`-slots; egne tokens (`navigationBlue`) skal stå i prosa-tabellen, ellers fejler gaten.
- To servergenstart kostede to kørsler; arbejde i commits + dirty træ overlevede, og en "tilstand + samme brief"-genstart var billigere end `-s`-fortsættelse.
- `opencode run` med `MSYS_NO_PATHCONV=1` fejler; brug kun den variabel til `opencode api`. Besked til en `idle`-session vækker den; skriv kun til `busy`-sessioner.
- `redesign` har `applicationId` `com.example.ironlog.redesign`; data via backup → "Restore from File". `tools/new-worktree.sh` skærer fra `main`; spor fra `redesign`: `git worktree add E:/ironlog-<slug> -b agents/<slug> redesign` + kopiér `local.properties`.
- **Forgiftet Gradle build-cache giver `ClassNotFoundException` på telefonen** (2026-10-25): APK 88 MB/17 dex, `ThemeKt` i kilden men ikke i dex. `clean` alene hjalp ikke; `.\gradlew.bat --no-build-cache clean assembleDebug` + `adb install --no-streaming -r -t` løste det. `gradle.properties` har `org.gradle.caching=true`.
