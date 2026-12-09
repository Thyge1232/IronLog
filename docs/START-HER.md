# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Alle faste regler og stier står i `AGENTS.md`, workflow i `docs/arkitektur/WORKFLOW.md`, og skills i `.agents/skills/<navn>/SKILL.md`.

## 0. Status, 2026-12-09 (#141–#142 pushet til `main` + oprydning efter ejerinterview)

- **Stand & Worktrees:** `main` pushet t.o.m. `3d39ef4f` (#141–#142; lokalt efterfølgende commit kun oprydning/`open-items.sh`). Én aktiv gren (`main`) og én app (`com.example.ironlog`, #134); `redesign` er frosset arkiv @ `931b4491`. Alle agent- og opencode-worktrees er ryddet.
- **Testtal & Porte:** **GRØN** (`29441b53`): `tests=2940 failures=0 errors=0 skipped=1 suites=278` (+84 tests), `assembleDebug`, `verifyDesign` (alle 347 PNG-goldens grønne, 0 diffs), `designRules`, `checkDesignSync`, `checkAgentRulesSync`. Room-skema v45.
- **Udført i runden (#141–#142):** Komplet kodebase-audit (~225 filer) + 6 disjunkte swarm-spor rettede alle verificerede bugs/Flow-/Compose-optimeringer; `#142` (skills/docs-modernisering) lukket og godkendt af ejer; `tools/open-items.sh` udvidet til også at scanne aktive undermapper.
- **Åbent / Næste:**
  1. Push efterfølgende lokale commit til `origin/main` når ejeren ønsker det, og byg/installér `assembleProfile` på telefonen ved lejlighed.
  2. Ejer-review venter stadig på tidligere `[AUTO-BESLUTTET]`-poster (#101, #118, #119, #124, #132) + telefon-godkendelse af `#132`–`#140`-goldens.
  3. Næste Room-migration (v46): fjern redundant `index_planned_exercises_workoutId` (`PlannedExercise.kt:18`, dækket af `(workoutId, order)`).

## Faste fælder

- **Git Bash på Windows:** `bash` i PowerShell rammer WSL (ingen distro) — brug `"C:\Program Files\Git\bin\bash.exe"` til `tools/*.sh`. PowerShell `Set-Content` skriver BOM → brug `[IO.File]::WriteAllText(path, text, UTF8Encoding($false))`.
- **Windows MAX_PATH i git worktrees:** `git config core.longpaths true` er nødvendig pga. lange arkiv-screenshotstier.
- **`WorkoutSessionViewModel` i tests:** brug aldrig `runTest` / `advanceUntilIdle()` (uendelig midnats-loop) — brug `@Test` + `UnconfinedTestDispatcher` + `runCurrent()`.
- **Telefonen (`com.example.ironlog`, #134):** daglig version = `assembleProfile` (R8, ~0,8 s kold start). Ingen `run-as` på profile; aldrig `adb uninstall`, aldrig `connectedAndroidTest`, aldrig TalkBack.
- **Forgiftet Gradle build-cache (`ClassNotFoundException` på telefonen):** `.\gradlew.bat --no-build-cache clean assembleDebug` + `adb install --no-streaming -r -t`.
- **`onAllNodes`** er en medlemsfunktion i projektets Compose-version (`import androidx.compose.ui.test.onAllNodes` giver `Unresolved reference`).
