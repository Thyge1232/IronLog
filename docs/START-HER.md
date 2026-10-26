# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Orkestratoren = den ledende session (roller og modeller: `AGENTS.md` *Subagenter og modeller*); builders og reviewere = nye `opencode run`-sessioner (skill `skriv-brief` §Opencode); skills læses fra `.agents/skills/<navn>/SKILL.md`. Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-26 (bølge 1–2 landet; næste: 3b → planens 4 → telefon-test)

- **Stand & Worktrees:** `redesign` @ `4b82ba1c` (6 grene flettet: 1a/1b/1c/2b/2c/3a + 19 goldens). Eneste worktree: `E:/ironlog-redesign`. `main` @ `cfffedeb` er urørt; fletning `redesign` → `main` kræver ejerens telefon-test (#36).
- **Testtal & Porte:** `1252 tests / 123 suites`, 0 unit-fejl. `testDebugUnitTest`, `assembleDebug`, `verifyDesign` og `verifyRoborazziDebug` grønne (port 5, `EXIT=0`). 19 goldens optaget (#49): 13 ændrede + 6 nye → 0 røde af 133.
- **Udført i sessionen:** 1a `49713b19`/`2c97cd05`/`a13ab208` (vist vægt, back-off-oprydning, dato); 1b `d4512459`/`2af062ab` (rep-mål, null i stedet for 0.0); 1c `d1ffbca9`/`7a04a561` (backup-guard, pre-restore); 2b `55cda6c9`/`8bfc474c`/`5003e486`/`96ef49d5` (Bodyweight, Edit, Next session, pre-restore-UI); 2c `f4f18b30`/`45b530f3` (AI-guard); 3a `9707fc78`/`97dbb33a`/`0d114b89`/`f0133721` (PR 1–12, trænede muskler, neutral KPI). Alle med frisk reviewer-PASS.
- **Åbent / Næste handling i rækkefølge:**
  1. **3b (`p1-design-a11y`)** fra `4b82ba1c`: VolumeBar-fyld `primary` mod spor `outlineVariant` (målt 3,46:1 lys / 3,66:1 mørk), bevar border på valgt chip (`primary`, 4,74:1 mod `primaryContainer`), `KeyLiftRow` til `heightIn(min = 56.dp)` + fontScale 1,3-golden, `DateStrip` `contentDescription`/`stateDescription` med ✓ kun for gennemført pas (#51). Edge-to-edge er udskudt til telefonrunden (#50).
  2. **Planens 4 (`p2-finish`)** derefter: ens casing, hængende separator i `TrainingProgramListScreen.kt:108-124`, `KG` → `kg`, fælles sparkline-skala. Rør ikke `DateStrip` (3b).
  3. **3c:** genverificér badge/filter/`notes` mod koden, før gren oprettes (#48); `onBatchAdd` og selection-klik er falske fund.
  4. **Telefon-test** af `redesign` med `installDebug`, derefter fletning til `main` (ejer, #36).
- **Kandidater (ikke scope):** numpad-fit-gate (2a, #44); DELOAD `week1Total` ufiltreret (`VolumeCockpitViewModel.kt:242`); pre-restore uden bekræftelsesdialog; Progress nul-data viser ingen Bodyweight-flise; AI `ADJUST_TARGET` med tom dag er program-bredt.
- **Nye fælder:** `0.5..500.0` er `ClosedFloatingPointRange` uden `first/last` → brug `start/endInclusive`; en `opencode run`-builder kan stå stille i >20 min efter redigeringerne → commit det ucommitterede arbejde uændret og send frisk reviewer; `import androidx.compose.ui.test.onNode` er stadig ugyldig (medlemsfunktion).

## Nye fælder (ældre)

- **PowerShell `Set-Content` skriver BOM** → brug `[IO.File]::WriteAllText(path, text, UTF8Encoding($false))`.
- `onAllNodes` er en medlemsfunktion i denne Compose-version; `import androidx.compose.ui.test.onAllNodes` giver `Unresolved reference`.
- Front-matter i `DESIGN.md` kan kun mappe til `ColorScheme`-slots; egne tokens (`navigationBlue`) skal stå i prosa-tabellen, ellers fejler gaten.
- `redesign` har `applicationId` `com.example.ironlog.redesign`; data via backup → "Restore from File". `tools/new-worktree.sh` skærer fra `main`; spor fra `redesign`: `git worktree add E:/ironlog-<slug> -b agents/<slug> redesign` + kopiér `local.properties`.
- **Forgiftet Gradle build-cache giver `ClassNotFoundException` på telefonen** (2026-10-25): `.\gradlew.bat --no-build-cache clean assembleDebug` + `adb install --no-streaming -r -t`.
