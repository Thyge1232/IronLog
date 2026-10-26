# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Orkestratoren = den ledende session (roller og modeller: `AGENTS.md` *Subagenter og modeller*); builders og reviewere = nye `opencode run`-sessioner (skill `skriv-brief` §Opencode); skills læses fra `.agents/skills/<navn>/SKILL.md`. Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-26 (polish + re-record; næste: telefon-test → fletning)

- **Stand & Worktrees:** `redesign` @ port 4 (16 grene flettet: 7 polish + `merge-fix` + 5 r2 + `r3-fix` + `r4-cards` + `r4-session`; goldens optaget 2026-10-26). Worktrees: `E:/Ironlog` (main) + `E:/ironlog-redesign`. `main` @ `cfffedeb` (kode urørt siden `b2a2c133`).
- **Testtal & Porte:** port 3: `1200 tests/121 suites`, 107 røde goldens, 0 unit-fejl; compile, `assembleDebug`, `designRules`, `checkDesignSync` grønne. Re-record 2026-10-26 (#38): `verifyRoborazziDebug` + `printTestCount` = 1200/0 — port 4 grøn.
- **Udført:** alle 53 fund fra `docs/redesign/ux-review-register.md` bygget i 16 grene med frisk reviewer. Falske præmisser lukket med målinger (`A11Y-01/03`, `DS-03`, `DS-08`, `DS-12`, `UI-07`). 11 kandidatfund fra runde 1 bygget i runde 2, 5 i r3/r4. `[ÅBEN]`-kandidater (22) står i `implementation_log.md`; bygges ikke uden ejerbeslutning.

## Åbent / Næste handling

1. **Ejer-test på telefonen** (`installDebug` i `E:/ironlog-redesign`) — godkender goldens + #29–#35 samlet (#36).
2. **Fletning `redesign` → `main`** (kræver "Go"; #36/#37).
3. **Post-fletning (ny data, egen runde pr. punkt):** rest days i builder, log-preview i SlotEdit, e1RM/PR på bibliotek, timer "Next:" + "Open set"-notifikation, backup-statistik, Picker "All" + "Create new", Primary/Secondary-muskler, Efter træning "Next time" + metrics.
4. **Kandidater:** se `implementation_log.md` (22 `[ÅBEN]`), bl.a. Progress-refresh skubber listen ~28dp, sætvægt ≥1000 kg får tusindtal (`WorkoutSetRowComponents.kt:108`), 38 rå `RoundedCornerShape` uden for `ui/theme/`, `DESIGN.md:246` peger på `IronLogCellValue` uden forbrugere.

## Nye fælder

- **PowerShell `Set-Content` skriver BOM** → `DESIGN.md`s front-matter blev ulæselig for `checkDesignSync` (port 2). Brug `[IO.File]::WriteAllText(path, text, UTF8Encoding($false))`.
- `onAllNodes` er en medlemsfunktion i denne Compose-version; `import androidx.compose.ui.test.onAllNodes` giver `Unresolved reference`.
- Front-matter i `DESIGN.md` kan kun mappe til `ColorScheme`-slots; egne tokens (`navigationBlue`) skal stå i prosa-tabellen, ellers fejler gaten.
- To servergenstart kostede to kørsler; arbejde i commits + dirty træ overlevede, og en "tilstand + samme brief"-genstart var billigere end `-s`-fortsættelse.
- `opencode run` med `MSYS_NO_PATHCONV=1` fejler; brug kun den variabel til `opencode api`. Besked til en `idle`-session vækker den; skriv kun til `busy`-sessioner.
- `redesign` har `applicationId` `com.example.ironlog.redesign`; data via backup → "Restore from File". `tools/new-worktree.sh` skærer fra `main`; spor fra `redesign`: `git worktree add E:/ironlog-<slug> -b agents/<slug> redesign` + kopiér `local.properties`.
- **Forgiftet Gradle build-cache giver `ClassNotFoundException` på telefonen** (2026-10-25): APK 88 MB/17 dex, `ThemeKt` i kilden men ikke i dex. `clean` alene hjalp ikke; `.\gradlew.bat --no-build-cache clean assembleDebug` + `adb install --no-streaming -r -t` løste det. `gradle.properties` har `org.gradle.caching=true`.
