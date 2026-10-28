# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Orkestratoren = den ledende session (roller og modeller: `AGENTS.md` *Subagenter og modeller*); builders og reviewere = nye `opencode run`-sessioner (skill `skriv-brief` §Opencode); skills læses fra `.agents/skills/<navn>/SKILL.md`. Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-28 (2) (goldens optaget, fase 1b landet; næste: fase 2)

- **Stand & Worktrees:** `redesign` @ `16d3be8d` + overleveringscommit, repo `C:/IronLog/IronLog_REDESIGN`. `main` urørt; fletning kræver ejerens telefon-test (#75). **0 worktrees, 0 `agents/*`-grene**; opencode-sessionen "Review beskrevet i reviewprompt.md" er ejerens og bevaret.
- **Testtal & Porte:** målt 2026-10-28 på `378eb410`: **1643 tests / 165 suites, 0 fejl, 0 af 200 goldens røde**; `testDebugUnitTest`, `assembleDebug`, `verifyDesign` grønne (`docs/baseline.md` §1/§3).
- **Udført i sessionen:** alle 141 røde tavler set beskåret; 3 kodefejl rettet før optagelse (cockpit-fit 8 dage, "this block N" bundet, REPS på én linje: `17257812`, `1980903b`); 141 goldens optaget + manifest `docs/redesign/golden-manifest-2026-10-28.json` (`5b8d3c21`); #78 ejerens ja til kandidat-bunke 1+2 (`49506398`); fase 1b: `k-cleanup` `598d2997`, `k-ai` `62a7bff4`, `k-builder` `9afaec6b`, `k-session` `378eb410`; 7 af 8 mutationer røde.
- **Åbent / Næste handling i rækkefølge:**
  1. Fase 2-sweeps én ad gangen: `s-weights` → `s-type` → `s-selection` (`docs/redesign/fundregister-2026-10-28.md` §Fase 2); goldens ses og optages efter hvert sweep (`golden-godkendelse`).
  2. Fund: PR-testen `WorkoutSessionViewModelTest.kt:867` er grøn uden reglen (`fundregister` linje "FUND (mutation …)") — gør den rød uden `isReliableSet` i `WorkoutSetUpdates.kt:74-76`.
  3. Rigtig AI-rapport end-to-end, når telefonen er tilsluttet (`run-ironlog`; DATA QUALITY og NEXT SESSION ændret).
  4. Telefon-test, når ejeren siger til: B7-18, R4:DS-009b, Skip-klip ved stor skrift, dobbelt bund-inset AiExport/Backup, dagfaner skåret af under "Add day"; ejer-review af #77/#78 og golden-manifestet.
- **Nye fælder:** Bash-værktøjet sluger `\` i kommandoer og heredocs til Python — byg backslash med `chr(92)`; `Edit` oversætter `\u00A0` i old/new_string og kan ødelægge Kotlin-escapes — tjek `git diff` bagefter. En reviewer-test kan være grøn uden reglen (PR-optimistik) — kør altid mutationen. Goldens for AiExport/Backup tages uden bundbjælke (`ShellInsetScreenshotTest.kt:139`), så insets kan ikke måles dér.

## Nye fælder (ældre)

- **PowerShell `Set-Content` skriver BOM** → brug `[IO.File]::WriteAllText(path, text, UTF8Encoding($false))`.
- `onAllNodes` er en medlemsfunktion i denne Compose-version; `import androidx.compose.ui.test.onAllNodes` giver `Unresolved reference`.
- Front-matter i `DESIGN.md` kan kun mappe til `ColorScheme`-slots; egne tokens (`navigationBlue`) skal stå i prosa-tabellen, ellers fejler gaten.
- `redesign` har `applicationId` `com.example.ironlog.redesign`; data via backup → "Restore from File". Spor fra `redesign`: `git worktree add C:/IronLog/ironlog-<slug> -b agents/<slug> redesign` + kopiér `local.properties`.
- **Forgiftet Gradle build-cache giver `ClassNotFoundException` på telefonen** (2026-10-25): `.\gradlew.bat --no-build-cache clean assembleDebug` + `adb install --no-streaming -r -t`.
