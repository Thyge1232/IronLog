# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Orkestratoren = den ledende session (roller og modeller: `AGENTS.md` *Subagenter og modeller*); builders og reviewere = nye `opencode run`-sessioner (skill `skriv-brief` §Opencode); skills læses fra `.agents/skills/<navn>/SKILL.md`. Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-11-02 aften (verif-r9: bølge 2 landet; bølge 3 flettet, goldens IKKE optaget)

- **Stand & Worktrees:** `redesign` pushet til `origin/redesign` (`IronLog_REDESIGN`-repoet; remote `ironlog` = den gamle app, røres ikke). `main` @ `0e154d2d` uændret. 11 træer `C:/IronLog/workingtree/ironlog-w3-*` findes kun på den gamle pc og er flettet (kan slettes der); intet nødvendigt ligger uden for git — KANDIDAT-rester er i `docs/redesign/verif-r9/kandidater-b2.md` og `kandidater-b3.md`.
- **Testtal & Porte:** bølge 2: `tests=2735 failures=0`, 280 goldens optaget (#126, `c16f2ff0`). Bølge 3: fuld port `tests=2821 failures=156` = 155 røde goldens i 26 klasser + 1 unit-fejl, som er rettet bagefter (`SetRoleLabelTextTest`, kørt grøn alene). `[UMÅLT]`: fuld port efter den rettelse.
- **Udført i sessionen:** bølge 2 landet (`c16f2ff0`, mutation 3/5 `7bed979f`); bølge 3 planlagt (`806ca72c`) og bygget af 11 opencode-spor, alle PASS, flettet (`ca22ea4e`…`e7876eb3`); Orkestrator-rettelser: 4 test-imports, 3 tests, hængende `ScaffoldTimerViewModelTest` (timer stoppes), trend i `ExerciseDetailSheet` = halvdel-mod-halvdel; DS-011 i muskelmål-arket rullet tilbage (`951b1c72`); #126 (godkendte valg bølge 2), #127 (RD-R2-undtagelse LOGIC-017; LOGIC-014 venter); skill `laeg-agentarbejde-ind` §3.2: kort compile+reviewer-test-kald før fuld port.
- **Åbent / Næste handling i rækkefølge:**
  1. Kør fuld port `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount --continue` → forvent kun røde goldens (~155). Se dem før/efter efter skill `golden-godkendelse` (byg ark med PIL; mørke modparter skjules af den lyse i `captureBoth` → se dem efter `recordRoborazziDebug`). Ventede: datostribe 12 dp lavere, Finish-flow uden måletrin, post-session uden egen topbar, bibliotek uden slette-dialog + historik-ark, cockpit rest-days læsning, neutrale labels, numpad-kanter.
  2. Optag (`recordRoborazziDebug`), derefter separat `assembleDebug verifyDesign printTestCount`; manifest `docs/redesign/golden-manifest-2026-11-02-r9b3.json`; baseline-række; luk bølge 3-rækker i `verif-r9/*.md` (DELVIS for KANDIDAT i `kandidater-b3.md`); mutation for LOGIC-015, LOGIC-019, LOGIC-026, DS-012-undo, K-DE-1.
  3. Bølge 3b (`plan.md` §Bølge 3 Fravalg + `kandidater-b3.md`): DS-002/003/006, Discard i topmenu (UX-010), UX-012-oprydning i `PostSessionFlashScreen.kt` (`askMetricsFirst` død), LOGIC-011-visning, UX-022 "Edit exercise" i arket, NumpadFitTest/DesignSystemScreenshotTest-tekster (UX-007/LOGIC-025).
  4. Ejer: LOGIC-013 (Room-migration for fortryd ved kassering) og DS-010/017 (`surfaceVariant`) afventer beslutning; e1RM-måling af sæt > 8 reps på en ny DB-backup (forslag: halvt RPE-tillæg over 8 reps) afventer backup-fil.
  5. Ejer-review venter: #101, #118, #119, #124, goldens r9b1/r9b2.
- **Nye fælder:** builders/reviewere kan ikke kompilere → 6–10 compile-/importfejl pr. bølge; kør det korte kald først. En `runTest` med kørende timer og stillestående falsk ur hænger i det uendelige (1 t CPU) — `jstack <pid>` på test-workeren viser testen. To-tema-tests (`captureBoth`) skjuler den mørke golden, når den lyse er rød. RD-R2-filer (`owner_decisions.md:10`) må ikke tildeles et spor uden undtagelse.

## Nye fælder (ældre)

- **PowerShell `Set-Content` skriver BOM** → brug `[IO.File]::WriteAllText(path, text, UTF8Encoding($false))`.
- `onAllNodes` er en medlemsfunktion i denne Compose-version; `import androidx.compose.ui.test.onAllNodes` giver `Unresolved reference`.
- Front-matter i `DESIGN.md` kan kun mappe til `ColorScheme`-slots; egne tokens (`navigationBlue`) skal stå i prosa-tabellen, ellers fejler gaten.
- `redesign` har `applicationId` `com.example.ironlog.redesign`; data via backup → "Restore from File".
- **Forgiftet Gradle build-cache giver `ClassNotFoundException` på telefonen**: `.\gradlew.bat --no-build-cache clean assembleDebug` + `adb install --no-streaming -r -t`.

- **Daglig version = `assembleProfile`** (R8, ikke debuggable, debug-signeret; kold start ca. 0,8 s mod 1,4–1,7 s i debug, målt 2026-10-31). Ingen `run-as` på profile: DB-kopi kræver først `install -r -d app-debug.apk` (samme nøgle), derefter profile igen. Stop appen og slet `-shm`/`-journal` før en DB-kopi, ellers vinder den gamle WAL.
