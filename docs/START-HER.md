# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Orkestratoren = den ledende session (roller og modeller: `AGENTS.md` *Subagenter og modeller*); builders og reviewere = nye `opencode run`-sessioner (skill `skriv-brief` §Opencode); skills læses fra `.agents/skills/<navn>/SKILL.md`. Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-29 (3) (runde R5+R6: verifikation næsten færdig, intet bygget)

- **Stand & Worktrees:** `redesign` @ denne commit = `origin/redesign` før push (produktionskode uændret siden `0cc267d9`); kun hovedtræet, ingen agent-grene åbne. Nye træer oprettes med `bash tools/new-worktree.sh <slug>` (lander i `../workingtree/`; `E:/` findes ikke på denne maskine).
- **Testtal & Porte:** uændret `tests=2021 suites=199 failures=0 skipped=1`, **0 / 295** røde goldens (`docs/baseline.md`); ingen Gradle kørt i sessionen.
- **Udført i sessionen:** `review5.md` (lyst tema, 106 fund) skrevet; `review6.md` (mørkt tema) læst; ejer-interview → **#92** (alle punkter løses; sidste sæt auto-afslutter ikke; Peak-back-offs bevidst; #2a/#76/#77 står; Orkestratoren fletter uden telefon-test; pladsbudget = skær i barer, ingen Haze; Progress-rækker → nyt ark; agenter midlertidigt på Claude Sonnet/Opus, ikke DeepSeek). Verifikation: `docs/redesign/verif-r5r6/` (H1–H4 færdige, H5 åben).
- **Åbent / Næste handling i rækkefølge:**
  1. Genkør hold H5 (review5 UI/DS/A11Y/TEST) med `docs/redesign/verif-r5r6/verif-brief.md` → `verif-H5.md`, hvis filen mangler.
  2. Afgør de 4 uafgjorte: timerbar på alle faner (R6:LOGIC-006a — anbefalet ja, R5:UX-009), forudfyldt vægt fra `targetWeight` eller e1RM (R6:LOGIC-009b), HIT tæller som blok-synket (`ProgramBuilderViewModel.kt:408` mod `ProgramBuilderSheets.kt:185`, NY-H4-01), `[UMÅLT]`-pixeltal ved 1,3×/2,0×. Log som `[AUTO-BESLUTTET]`.
  3. Efterprøv de 61 åbne kandidater i `docs/redesign/implementation_log.md` (`bash tools/open-items.sh`) med samme brief (#92: løses i runden).
  4. Saml dubletter R5↔R6 til `docs/redesign/fundregister-2026-10-29-r5r6.md` og skriv planen efter `planlaegning` (faser, disjunkte filgrupper; overlap fra H3: `EditExerciseScreen`, `PostSessionFlashScreen`, `AiReportEngine`, `WorkoutSessionViewModel`, `AiExport*`, `WorkoutCalendarScreen` kører i rækkefølge).
  5. Bølge 0: del `WorkoutSessionViewModel.kt` (1731 l.) og `ProgramBuilderViewModel.kt` (1177 l.) som ren flyt; derefter bølger med Claude-builders i worktrees + frisk Claude-reviewer; Orkestratoren kører én port pr. bølge og fletter; golden-optagelse under #28/#71/#92.
- **Nye fælder:** Gemini CLI kan ikke bruges med Google-login (privatkonti lukket; API-nøgle virker, men 503 "high demand"); `node`/`npm` ligger i `/c/Program Files/nodejs` uden for Bash-stien; Windows' `timeout.exe` skygger GNU `timeout` — brug `/usr/bin/timeout`.

## Nye fælder (ældre)

- **PowerShell `Set-Content` skriver BOM** → brug `[IO.File]::WriteAllText(path, text, UTF8Encoding($false))`.
- `onAllNodes` er en medlemsfunktion i denne Compose-version; `import androidx.compose.ui.test.onAllNodes` giver `Unresolved reference`.
- Front-matter i `DESIGN.md` kan kun mappe til `ColorScheme`-slots; egne tokens (`navigationBlue`) skal stå i prosa-tabellen, ellers fejler gaten.
- `redesign` har `applicationId` `com.example.ironlog.redesign`; data via backup → "Restore from File".
- **Forgiftet Gradle build-cache giver `ClassNotFoundException` på telefonen**: `.\gradlew.bat --no-build-cache clean assembleDebug` + `adb install --no-streaming -r -t`.
