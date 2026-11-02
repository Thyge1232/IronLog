# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Orkestratoren = den ledende session (roller og modeller: `AGENTS.md` *Subagenter og modeller*); builders og reviewere = nye `opencode run`-sessioner (skill `skriv-brief` §Opencode); skills læses fra `.agents/skills/<navn>/SKILL.md`. Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-11-02 (verif-r9: bølge 1 landet; bølge 2 bygget + reviewet, IKKE flettet)

- **Stand & Worktrees:** `redesign` @ `23678b05` (pushet til `dcd9e733`; plan-commit `23678b05` ikke pushet). `main` @ `0e154d2d` uændret (ingen fletning til `main` i dag). 17 agent-træer `C:/IronLog/workingtree/ironlog-w2-*` på `agents/w2-*` fra `23678b05`, alle committet og rene, alle `PASS` fra frisk reviewer (12 reviewere). Briefs, målinger (`measure.json`) og reviewer-domme (`out-rev-*.md`) er kopieret til `C:/IronLog/workingtree/w2-briefs/` (scratchpad ryddes). Træ `ironlog-main` beholdes.
- **Testtal & Porte:** `tests=2553 suites=245 failures=0 skipped=1` på `redesign` @ `dcd9e733`; `testDebugUnitTest assembleDebug verifyDesign printTestCount` grøn efter optagelse af 8 goldens (`golden-manifest-2026-11-02-r9b1.json`). Bølge 2 er `[UMÅLT]` (ingen Gradle kørt på grenene).
- **Udført i sessionen:** `verif-r9` (`docs/redesign/verif-r9/`: 124 domme, 113 sandt nu, 8 ejerkonflikter, `b4ef3529`); #123 DeepSeek `#high` til build/review (`4a468e6f`); #124 auto-afgjorte konflikter, #125 ejerinterview (datofarver, top set-etiket, fortryd overalt) (`9a9d2544`); bølge 1 P1 flettet: LOGIC-001/002/003, UX-001, A11Y-001 (`2eeebbec` `bd59ff42` `603c93a8` `86632f5f`, lukket `dcd9e733`); bølge 2 planlagt (`docs/redesign/verif-r9/plan.md`, `23678b05`) og bygget.
- **Åbent / Næste handling i rækkefølge:**
  1. Land bølge 2 efter `laeg-agentarbejde-ind`: `git merge --no-ff agents/w2-<slug>` for alle 17 (`slugs.txt` i `w2-briefs/`). Forventede konflikter kun i tre testfiler: `WorkoutSessionPageTest.kt` (postsession+today-input), `SetRoleLabelTest.kt` (builder+domain), `PostSessionAdvanceDialogTest.kt` (postsession+cockpit). Derefter ét portkald; røde goldens efter `golden-godkendelse` (mange forventes: design-system, date-colors, shell); mutation pr. ændret regel; luk rækker i `verif-r9/*.md` og plan.md; slet træer.
  2. Bølge 3 (`plan.md` §Bølge 3): DS-012 fortryd overalt (#125.3), A11Y-009, LOGIC-019, UX-002, UX-022, LOGIC-026, UX-046 + KANDIDAT-meldinger fra bølge 2: UX-012 (`WorkoutCalendarScreen.kt` + `SessionMetricsStepScreen.kt`), LOGIC-015 (`VolumeCockpitViewModel.kt`), LOGIC-008 (`IronLogScaffold.kt`), LOGIC-007/014/025 (`ScaffoldTimerViewModel.kt`, `IronLogScaffold.kt`, `WorkoutCalendarMessages.kt`), LOGIC-013 (kræver DAO/migration — ejerbeslutning), A11Y-010-rest (`CustomNumpad.kt`). Kilde: `w2-briefs/oc-w2-*.jsonl` sidste tekst.
  3. Gratiskvoten (opencode free) var opbrugt 2026-11-02 ~09:30, retry ~16 t; al kørsel gik på `opencode-go` (betalt) efter #122.
  4. Hviletimer/Spotify (`implementation_log.md` §2) kræver telefonmåling; backup af rigtig DB før `main` installeres (Room 41→45).
  5. Ejer-review venter: #101, #118, #119, #124, goldens r9b1.
- **Nye fælder:** `git worktree`-slugs fra en Python-skrevet fil får `` (CRLF) → `tr -d ''`. Mutation med `if (false && x != null && x.y …)` bryder smart-cast og kompilerer ikke; mutér selve sammenligningen. Opencode-reviewere kan skrive "FAIL-grund: ingen" — tæl domme, ikke ordet.

## Nye fælder (ældre)

- **PowerShell `Set-Content` skriver BOM** → brug `[IO.File]::WriteAllText(path, text, UTF8Encoding($false))`.
- `onAllNodes` er en medlemsfunktion i denne Compose-version; `import androidx.compose.ui.test.onAllNodes` giver `Unresolved reference`.
- Front-matter i `DESIGN.md` kan kun mappe til `ColorScheme`-slots; egne tokens (`navigationBlue`) skal stå i prosa-tabellen, ellers fejler gaten.
- `redesign` har `applicationId` `com.example.ironlog.redesign`; data via backup → "Restore from File".
- **Forgiftet Gradle build-cache giver `ClassNotFoundException` på telefonen**: `.\gradlew.bat --no-build-cache clean assembleDebug` + `adb install --no-streaming -r -t`.

- **Daglig version = `assembleProfile`** (R8, ikke debuggable, debug-signeret; kold start ca. 0,8 s mod 1,4–1,7 s i debug, målt 2026-10-31). Ingen `run-as` på profile: DB-kopi kræver først `install -r -d app-debug.apk` (samme nøgle), derefter profile igen. Stop appen og slet `-shm`/`-journal` før en DB-kopi, ellers vinder den gamle WAL.
