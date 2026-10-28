# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Orkestratoren = den ledende session (roller og modeller: `AGENTS.md` *Subagenter og modeller*); builders og reviewere = nye `opencode run`-sessioner (skill `skriv-brief` §Opencode); skills læses fra `.agents/skills/<navn>/SKILL.md`. Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-28 (Review3/review4: fase 0+1 landet; port rød på 19 tests + 135 goldens)

- **Stand & Worktrees:** `redesign` @ `a2c781da`, repo `C:/IronLog/IronLog_REDESIGN` (E:-drevet findes ikke længere). `main` urørt; fletning kræver ejerens telefon-test (#75: "når ejeren siger til"). 19 worktrees `C:/IronLog/ironlog-<slug>`: 16 flettede (r1c, 14 fase 1-spor, a-ai-b, fix-tests) venter på oprydning efter grøn port; **2 kører**: `fix-volume` (DeepSeek-session `fix-volume`, opfølgning: fjern planskalering #77 og regn 11 testtal om) og `fix-comp` (5 komponentfejl).
- **Testtal & Porte:** målt 2026-10-28 på `dc857514`: **1642 tests / 166 suites, 154 røde** = 135 goldens (ændret/nye, ventet) + 19 rigtige (14 volume → `fix-volume`, 5 komponent → `fix-comp`). `assembleDebug` og `compileDebugUnitTestKotlin` grønne; `verifyDesign` ikke nået. Kør Gradle med `--max-workers=1` (ejerens PC er belastet). Android SDK installeret minimalt i `C:/Users/thyge/AppData/Local/Android/Sdk` (`local.properties` med `/`-stier).
- **Udført i sessionen:** reviewprompt opdateret (`d2ec3f0a`); Review3/review4 verificeret af 7 DeepSeek-verifikatorer → `docs/redesign/fundregister-2026-10-28.md` + arkiv (`025af5d6`); ejer-interviews #73–#76, AUTO #77; fase 0 `r1c` VM 2.752 → 1.653 l. (`5fd66331`); fase 1: 14 spor bygget og reviewet af DeepSeek og flettet (`c9c7a871` … `29fc3909`, rækker lukket i registret); port-rettelser `3783e882`, `dc857514`, `a2c781da`; skills: opencode-exe uden `PWD`, oprydningsansvar og løbende lukning af poster (`laeg-agentarbejde-ind` §3/§4).
- **Åbent / Næste handling i rækkefølge:**
  1. Afvent `fix-volume` og `fix-comp` (afleveringer i `opencode session list`; svar via `opencode session export <id>`); frisk DeepSeek-reviewer på hver; flet; kør `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount --continue --max-workers=1`.
  2. Goldens: se de 135 (+ nye) beskåret før optagelse (skill `golden-godkendelse`, #71); `recordRoborazziDebug`; `baseline.md` §3.
  3. Læs én rigtig genereret AI-rapport end-to-end (AGENTS §4 Domæne; a-ai ændrede NEXT SESSION og sæt-begrebet).
  4. Oprydning efter grøn port: 19 worktrees + `agents/*`-grene + opencode-sessioner + Temp (skill `laeg-agentarbejde-ind` §4).
  5. Fase 2-sweeps (`fundregister-2026-10-28.md` §Fase 2: vægte 650, letterSpacing, valgt-tilstand) og opfølgning på BLOCKED/KANDIDAT-linjerne nederst i registret.
  6. Ejer-review af #77; telefon-test, når ejeren siger til (B7-18, R4:DS-009b, Skip-klip ved stor skrift).
- **Nye fælder:** npm-shimmen `opencode` sætter `PWD=/c/...` → servicen fejler; kald `opencode.exe` direkte med `env -u PWD` (skill `skriv-brief`); en reviewer kan oprette sin egen gren (`agents/a-ai-b`) — tjek `git branch --contains <reviewer-hash>` før en gren kaldes flettet; afbrudte opencode-kørsler kan genoptages med `-s <id>`; parallelle spor rører samme typer → forvent test-compile-fejl efter bølgefletning, kompilér tests før fuld port; `DpRect.height` kræver `import androidx.compose.ui.unit.height`.

## Nye fælder (ældre)

- **PowerShell `Set-Content` skriver BOM** → brug `[IO.File]::WriteAllText(path, text, UTF8Encoding($false))`.
- `onAllNodes` er en medlemsfunktion i denne Compose-version; `import androidx.compose.ui.test.onAllNodes` giver `Unresolved reference`.
- Front-matter i `DESIGN.md` kan kun mappe til `ColorScheme`-slots; egne tokens (`navigationBlue`) skal stå i prosa-tabellen, ellers fejler gaten.
- `redesign` har `applicationId` `com.example.ironlog.redesign`; data via backup → "Restore from File". Spor fra `redesign`: `git worktree add C:/IronLog/ironlog-<slug> -b agents/<slug> redesign` + kopiér `local.properties`.
- **Forgiftet Gradle build-cache giver `ClassNotFoundException` på telefonen** (2026-10-25): `.\gradlew.bat --no-build-cache clean assembleDebug` + `adb install --no-streaming -r -t`.
