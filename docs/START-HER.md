# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Orkestratoren = den ledende session (roller og modeller: `AGENTS.md` *Subagenter og modeller*); builders og reviewere = nye `opencode run`-sessioner (skill `skriv-brief` §Opencode); skills læses fra `.agents/skills/<navn>/SKILL.md`. Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-28 (fase 1 landet og ryddet; kun 135 goldens tilbage)

- **Stand & Worktrees:** `redesign` @ `53441b7c` + overleveringscommit, repo `C:/IronLog/IronLog_REDESIGN`. `main` urørt; fletning kræver ejerens telefon-test (#75). **0 worktrees, 0 `agents/*`-grene** (alle 20 flettet og slettet); tom mappe `C:/IronLog/ironlog-fix-volume` var låst af en proces — slet den. Opencode-sessionen "Review beskrevet i reviewprompt.md" er bevidst bevaret (ejerens).
- **Testtal & Porte:** målt 2026-10-28 på `53441b7c`: **1644 tests / 166 suites, 135 røde = kun Roborazzi** (125 ændrede + 10 nye af 200); 0 unit-fejl. `assembleDebug` grøn; `verifyDesign` ikke nået (afhænger af grøn `testDebugUnitTest`). Fuld port tager ~5 min; `--max-workers=1` er ikke længere nødvendig (ejer 2026-10-28).
- **Udført i sessionen:** #77 planskalering fjernet + 14 volume-tests (`694f087f`); 5 komponenttests + synlig import-status "Applying adjustments…" (`f07f76e1`); cockpit-fixtures med slot pr. dag, så rotationen er 8 dage efter R3:LOGIC-010c (`53441b7c`); kandidat 11.sp/numpad-goldens i registret (`1c27a94f`); oprydning af 20 worktrees/grene, 8 opencode-sessioner og Temp.
- **Åbent / Næste handling i rækkefølge:**
  1. Goldens (skill `golden-godkendelse`, #71): se alle 135 beskåret (`app/build/outputs/roborazzi/*_compare.png` efter en port; PIL findes i `C:/Users/thyge/AppData/Local/Programs/Python/Python314/python.exe`). Tjek særligt cockpit-tavlerne (skal vise "Rotation 8 days") og `numpad-fit-*`/`shell-today-2x-*` (echo `autoSize`). Fejl → ret kode; ellers `recordRoborazziDebug`, derefter separat `verifyRoborazziDebug printTestCount`; ret `baseline.md` §3 og skriv manifest.
  2. Læs én rigtig genereret AI-rapport end-to-end (AGENTS §4 Domæne; a-ai ændrede NEXT SESSION og sæt-begrebet).
  3. Fase 2-sweeps (`docs/redesign/fundregister-2026-10-28.md` §Fase 2: vægte 650, letterSpacing, valgt-tilstand) og KANDIDAT-linjerne nederst i registret.
  4. Ejer-review af #77; telefon-test, når ejeren siger til (B7-18, R4:DS-009b, Skip-klip ved stor skrift).
- **Nye fælder:** builders og reviewere regner testtal i hånden uden Gradle — cockpit-tests var røde i tre runder, fordi fixturen havde tomme dage (rotation 8 → 4, mål halveret); se `_compare.png` for den viste skærm, før en ny agent sættes på talfejl. `python`/`node`/`powershell` findes ikke i Bash-værktøjets PATH; brug den fulde Python-sti. opencode-eksport: `opencode.exe session export <id>` (ikke `export <id>`).

## Nye fælder (ældre)

- **PowerShell `Set-Content` skriver BOM** → brug `[IO.File]::WriteAllText(path, text, UTF8Encoding($false))`.
- `onAllNodes` er en medlemsfunktion i denne Compose-version; `import androidx.compose.ui.test.onAllNodes` giver `Unresolved reference`.
- Front-matter i `DESIGN.md` kan kun mappe til `ColorScheme`-slots; egne tokens (`navigationBlue`) skal stå i prosa-tabellen, ellers fejler gaten.
- `redesign` har `applicationId` `com.example.ironlog.redesign`; data via backup → "Restore from File". Spor fra `redesign`: `git worktree add C:/IronLog/ironlog-<slug> -b agents/<slug> redesign` + kopiér `local.properties`.
- **Forgiftet Gradle build-cache giver `ClassNotFoundException` på telefonen** (2026-10-25): `.\gradlew.bat --no-build-cache clean assembleDebug` + `adb install --no-streaming -r -t`.
