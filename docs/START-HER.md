# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Orkestratoren = den ledende session (roller og modeller: `AGENTS.md` *Subagenter og modeller*); builders og reviewere = nye `opencode run`-sessioner (skill `skriv-brief` §Opencode); skills læses fra `.agents/skills/<navn>/SKILL.md`. Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-11-03 (UI-rettelser #132; goldens IKKE optaget, port IKKE kørt)

- **Stand & Worktrees:** `redesign` @ `902752e5` pushet til `origin/redesign`; `main` @ `0e154d2d` uændret. De 4 `ironlog-ui3-*`-træer er flettet og slettet. 11 `ironlog-w3-*`-træer står stadig (flettet i bølge 3; kan slettes).
- **Testtal & Porte:** `[UMÅLT]` — ejeren stoppede porten 2026-11-03 ("test ikke"). Sidst målt: bølge 3 `tests=2821 failures=156` (155 røde goldens + 1 rettet unit-fejl). #132 ændrer tekster/layout → flere røde goldens og muligvis compile-/testfejl i de berørte tests.
- **Udført i sessionen:** #132 (`docs/redesign/ui-rettelser-2026-11-03.md`): flueben i 10 dp-boks i datostriben, ryddet kopier-ark (dagtype + dato, kun øvelser, intet ikon/undertekst), 32 tekster forkortet/fjernet (4 opencode-spor, 2 friske reviewere PASS, flettet `33270c5a`…`ea4bfa42`); Orkestrator-rettelse `902752e5`: mærke erstatter "Machine" i builder-kortet, nøgleløft-vælgeren viser "Barbell" i stedet for "BARBELL" (fælles `equipmentBrandText`), ental "back-off".
- **Åbent / Næste handling i rækkefølge:**
  1. Kør kort compile + berørte tests først: `CopyHistory*Test`, `DateStrip*Test`, `NoWorkoutContentTest`, `PartialDayBannerTest`, `PostSessionMetricsTest`, `ExerciseDetailTest`, `AiExport*Test`, `AiImportTabTest`, `VolumeCockpitUiStateTest`, `ProgramBuilderCardTextTest`, `TrainingBarsScreenshotTest`. Derefter fuld port `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount --continue` → forvent kun røde goldens.
  2. Goldens efter skill `golden-godkendelse`: bølge 3 (~155) + #132 (kopier-ark, tomme log-tilstande, survey, builder/cockpit-tekster, datostribe-flueben). Optag, manifest, baseline-række; luk #132-rækkerne (`[ÅBEN]` i `ui-rettelser-2026-11-03.md`) og bølge 3-rækker i `verif-r9/*.md`; mutation for LOGIC-015, LOGIC-019, LOGIC-026, DS-012-undo, K-DE-1.
  3. KANDIDAT fra review: `formatSessionDuration` (`WorkoutPageBuilders.kt:58`) har intet produktionskald; `date`-parameteren i `NoWorkoutContent` (`WorkoutCalendarComponents.kt:72`) er ubrugt.
  4. Bølge 3b (`plan.md` §Bølge 3 Fravalg + `kandidater-b3.md`): DS-002/003/006, Discard i topmenu (UX-010), UX-012-oprydning, LOGIC-011-visning, UX-022, NumpadFitTest-tekster.
  5. Ejer: LOGIC-013, DS-010/017, e1RM > 8 reps (afventer backup-fil). Ejer-review venter: #101, #118, #119, #124, #132-tekstvalg, goldens r9b1/r9b2.
- **Nye fælder:** opencode-gratismodellen ramte kvoteloftet (429 `FreeUsageLimitError`) midt i to reviews; fortsæt samme session med `-s <id> -m opencode-go/deepseek-v4.1-flash#high`. Python i heredoc: filerne er CRLF — erstat med `
`-bevidst kode, ellers matcher intet.
- **Fælder fra 2026-11-02:** builders/reviewere kan ikke kompilere → 6–10 compile-/importfejl pr. bølge; kør det korte kald først. En `runTest` med kørende timer og stillestående falsk ur hænger i det uendelige (1 t CPU) — `jstack <pid>` på test-workeren viser testen. To-tema-tests (`captureBoth`) skjuler den mørke golden, når den lyse er rød. RD-R2-filer (`owner_decisions.md:10`) må ikke tildeles et spor uden undtagelse.

## Nye fælder (ældre)

- **PowerShell `Set-Content` skriver BOM** → brug `[IO.File]::WriteAllText(path, text, UTF8Encoding($false))`.
- `onAllNodes` er en medlemsfunktion i denne Compose-version; `import androidx.compose.ui.test.onAllNodes` giver `Unresolved reference`.
- Front-matter i `DESIGN.md` kan kun mappe til `ColorScheme`-slots; egne tokens (`navigationBlue`) skal stå i prosa-tabellen, ellers fejler gaten.
- `redesign` har `applicationId` `com.example.ironlog.redesign`; data via backup → "Restore from File".
- **Forgiftet Gradle build-cache giver `ClassNotFoundException` på telefonen**: `.\gradlew.bat --no-build-cache clean assembleDebug` + `adb install --no-streaming -r -t`.

- **Daglig version = `assembleProfile`** (R8, ikke debuggable, debug-signeret; kold start ca. 0,8 s mod 1,4–1,7 s i debug, målt 2026-10-31). Ingen `run-as` på profile: DB-kopi kræver først `install -r -d app-debug.apk` (samme nøgle), derefter profile igen. Stop appen og slet `-shm`/`-journal` før en DB-kopi, ellers vinder den gamle WAL.
