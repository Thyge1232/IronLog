# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Orkestratoren = den ledende session (roller og modeller: `AGENTS.md` *Subagenter og modeller*); builders og reviewere = nye `opencode run`-sessioner (skill `skriv-brief` §Opencode); skills læses fra `.agents/skills/<navn>/SKILL.md`. Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-29 (1) (port grøn; 44 tavler afventer din telefon-test)

- **Stand & Worktrees:** `redesign` @ denne commit; `main` @ `258cda3a` urørt; alle `agents/*`-worktrees er ryddet. `origin/redesign` er ikke pushet.
- **Testtal & Porte:** `tests=1934 suites=187 failures=0 errors=0 skipped=1` var grøn 2026-10-29 02:30; **efter de sidste 10 grene går test-JVM'en OOM** (`java.lang.OutOfMemoryError`, Test worker) trods `maxHeapSize=3g` + `forkEvery=250` — porten er **rød på ressourcer**, ikke på en test. 44 tavler (43 ændrede + 1 ny `volume-cockpit-empty-dark`) er optaget i nat — `[AUTO-BESLUTTET — kræver ejer-review]`, **ejeren tester dem på telefonen** (interview 2026-10-28). Manifest: `docs/redesign/golden-manifest-2026-10-29-fase3.json`.
- **Udført i nat:** fase 2 lukket (34 spor; 17 grene flettet efter frisk review); fase 3-kode T1-T5, T6-T8, T10 lukket (`docs/redesign/plan-fase3-kode-2026-10-28.md` §4); 16 kandidater fra reviews afgjort (`fundregister-2026-10-28.md` §Domme 2026-10-29); `autoSyncTargets` parkeret efter ejerbeslutning; Firebase-beslutning taget (fjernes, spor ikke startet).
- **Åbent / Næste handling i rækkefølge:**
  1. Ejer-test på telefonen: byg + installér, gennemgå de 44 tavler og de tre nye enhedsposter i `plan-fase3-telefon-2026-10-28.md`.
  2. T9-rester: ~60 gamle kandidater mangler dom; tre test-huller (`ExerciseLibrarySemanticsTest` dækker ikke #38-wiring, `WorkoutRepositoryTest` dayId=7, `exMax` genimplementeret i CSV-stien).
  3. P3-bunken: 14 stadig sande fund (planen §1).
  4. `redesign` → `main` kræver dit "Go" (#75).
- **Nye fælder:** `recordRoborazziDebug` kan være **UP-TO-DATE** og så matcher verify ikke — brug `--rerun-tasks` når en golden afviger uden kodeændring; `compose.mainClock.advanceTimeBy(1_000)` er ikke deterministisk ved tema-skift — brug `repeat(60) { advanceTimeByFrame() }` (målt på `DataStatesScreenshotTest`); to samtidige Gradle-kald giver "Failed to delete some children".

## Nye fælder (ældre)

- **PowerShell `Set-Content` skriver BOM** → brug `[IO.File]::WriteAllText(path, text, UTF8Encoding($false))`.
- `onAllNodes` er en medlemsfunktion i denne Compose-version; `import androidx.compose.ui.test.onAllNodes` giver `Unresolved reference`.
- Front-matter i `DESIGN.md` kan kun mappe til `ColorScheme`-slots; egne tokens (`navigationBlue`) skal stå i prosa-tabellen, ellers fejler gaten.
- `redesign` har `applicationId` `com.example.ironlog.redesign`; data via backup → "Restore from File".
- **Forgiftet Gradle build-cache giver `ClassNotFoundException` på telefonen**: `.\gradlew.bat --no-build-cache clean assembleDebug` + `adb install --no-streaming -r -t`.
