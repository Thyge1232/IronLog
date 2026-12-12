# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Alle faste regler og stier står i `AGENTS.md`, workflow i `docs/arkitektur/WORKFLOW.md`, og skills i `.agents/skills/<navn>/SKILL.md`.

## 0. Status, 2026-12-12 (UI/UX `v2` Bølge `0a`–`4E` `#145`, telefon-fix `#146`, `/retro` & docs pushet)

- **Stand & Worktrees:** `main` synkron med `origin/main` (efter doc-commit & push); én aktiv gren (`main`) og én app (`com.example.ironlog`, #134). `redesign` er frosset arkiv @ `931b4491`. `0` åbne agent-worktrees (`git worktree list`: kun `E:/Ironlog` og `E:/ironlog-redesign`).
- **Testtal & Porte:** **GRØN** (`f9348365`; kun docs/skills ændret siden): `tests=3329 failures=0 errors=0 skipped=1 suites=305`, `assembleDebug`, `assembleProfile` (bygget og installeret på telefon `mba6skkfrwgi4tqw`), `verifyDesign` (`0 / 378` røde PNG-goldens), `designRules` (9 regler, 0 brud), `checkDesignSync`, `checkAgentRulesSync`. Room-skema v45.
- **Udført i sessionen:**
  - `#144` (`6855ab1c`) + `#145` (`7b053ff6` → `01981918`): Komplet UI/UX `v2` overhaling landet i 5 bølger (`0a` `75fa1560`, `0b` `12d46788`, `1A–1D` `9842f8f5`, `2` `36f11e45`, `3A–3D` `72b4167e`, `4A+4B` Post-Peak Straight Sets drop `cb516f48`, `4C+4D` rail/2-pane + lockscreen `"✓ Log Set"` + offline widgets `4def7218`, `4E` `LOCALE-explicit` + Health Connect + `UiText` + `AiExportRepository` `01981918`).
  - `#146` (`f9348365`): Fjernet `"Prev: ... ↵"`-rækken under aktive sæt på udfoldet øvelseskort + geninstalleret `assembleProfile` på telefonen.
  - `/retro` (`a071c20d`): Genoprettet `retro`-skill, opdateret `AGENTS.md` og 4 skills (`golden-godkendelse`, `ui-builder`, `laeg-agentarbejde-ind`, `testing`) + spejlet til `.claude/skills/`.
- **Åbent / Næste handling i rækkefølge:**
  1. Ejerens løbende telefon-brug og godkendelse af `[AUTO-BESLUTTET — kræver ejer-review]`-goldens fra `Bølge 0b`–`4C` (`docs/baseline.md` §3) samt visuel telefon-verifikation af `#92d` hviletimer-notifikationens `Go:`-linje og `"✓ Log Set"`.
  2. Oprydningskandidat efter `#146`: fjern ubrugt `PreviousSetUi` / `previousSetsByNumber` / `copyPreviousSetToRow`-rørledning i 8 filer under `ui/screens/training/log/` (`docs/redesign/implementation_log.md:17`).
  3. Næste Room-migration (v46): fjern redundant `index_planned_exercises_workoutId` (`PlannedExercise.kt:18`, dækket af `(workoutId, order)`).

## Faste fælder

- **Git Bash & UTF-8 på Windows:** brug `"C:\Program Files\Git\bin\bash.exe"` til `tools/*.sh` (`bash` rammer WSL); PowerShell 5.1 har ikke `&&` (brug `;` + `$LASTEXITCODE`); skriv UTF-8 uden BOM (`UTF8Encoding($false)`).
- **Windows MAX_PATH:** hold `git config core.longpaths true` pga. lange arkiv-screenshotstier.
- **`WorkoutSessionViewModel` i tests:** brug aldrig `runTest` / `advanceUntilIdle()` (uendelig midnats-loop) — brug `@Test` + `UnconfinedTestDispatcher` + `runCurrent()`.
- **Compose- & Roborazzi-tests:** `composeTestRule.onAllNodes` er en medlemsfunktion; ved 2-pane (`>= 720dp`) brug `onAllNodesWithText(...).onFirst()`; `recordRoborazziDebug --tests` kræver alle 4 screenshot-pakker (`com.example.mymenuapp.screenshots.*`, `.ui.screenshots.*`, `.nav.*`, `.ui.screens.training.log.*`).
- **Telefonen (`com.example.ironlog`, #134):** daglig version = `assembleProfile` (R8). Aldrig `adb uninstall`, aldrig `connectedAndroidTest`, aldrig TalkBack. Ved forgiftet build-cache (`ClassNotFoundException`): `.\gradlew.bat --no-build-cache clean assembleDebug` + `adb install --no-streaming -r -t`.
