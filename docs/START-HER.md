# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Orkestratoren = den ledende session (roller og modeller: `AGENTS.md` *Subagenter og modeller*); builders og reviewere = nye `opencode run`-sessioner (skill `skriv-brief` §Opencode); skills læses fra `.agents/skills/<navn>/SKILL.md`. Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-11-02 (main flettet; næste runde: review9 + nye kandidater, alt via opencode/DeepSeek #122)

- **Stand & Worktrees:** `redesign` @ overleveringscommit, pushet til `origin` (IronLog_REDESIGN). `main` @ `0e154d2d` i `github.com/Thyge1232/IronLog` (git-remote `ironlog`), synk med `ironlog/main`; = `redesign`s træ pr. `b6c8c9c8` + `applicationId = com.example.ironlog` (#121). Fremtidig fletning: i `C:/IronLog/worktrees/ironlog-main` køres `git merge redesign` (behold kun app-id-linjen fra `main`). Træer: `ironlog-main` (behold), `ironlog-{period,spark,timer}` (flettet, 0 commits foran → slet). Tom fejlmappe `C:/c/` er ejerens at slette. Nye agent-træer: `bash tools/new-worktree.sh <slug>` → `C:/IronLog/workingtree/ironlog-<slug>` (ikke `E:/`).
- **Testtal & Porte:** `tests=2545 suites=244 failures=0 skipped=1`; `testDebugUnitTest assembleDebug verifyDesign printTestCount` grøn på `main`-træet 2026-11-02 (8 min), goldens 327/327 `unchanged`. Room `version = 45`.
- **Udført i sessionen:** #104 ejergodkendt (`281cc828`); #121 fletning til `main` (`8b683607`, app-id `0e154d2d`); `review9.md` (uvildigt UX/UI+logik-review, 124 fund: P0 0 · P1 6 · P2 65 · P3 53; delrapporter + brief i `docs/arkiv/2026-11-02/review9-delrapporter/`); #122 opencode/DeepSeek til al implementering og review; ejerfund hviletimer/Spotify som `[ÅBEN]` kandidat (`implementation_log.md` §2).
- **Åbent / Næste handling i rækkefølge:**
  1. `verificer-paastand` på `review9.md` (én dom pr. fund mod koden; opencode-læseagenter pr. område A/B1/B2/C/D+E). Register: `docs/redesign/verif-r9/`. 8 fund står `[UMÅLT]`; P2/P3 er ikke efterprøvet af samleren.
  2. `planlaegning`: bølger efter disjunkte filgrupper; P1 først: LOGIC-001 numpad kasserer værdi, LOGIC-002 Back kapres af naboside, LOGIC-003 "Closest to best" omvendt, LOGIC-004 deload-sæt tæller ikke, UX-001 uge-/blokskift under folden, A11Y-001 timerknap-kontrast 4,17/4,27:1. Ejerkonflikter (fund mod `owner_decisions.md`) samles til ét interview; resten afgøres `[AUTO-BESLUTTET]` (#28/#71).
  3. Byg + review via opencode efter `skriv-brief` §Opencode og `review-gren` (#122); land efter `laeg-agentarbejde-ind`; nye kandidater undervejs registreres i `implementation_log.md` §2 og tages i næste bølge.
  4. Hviletimer dæmper ikke Spotify: kræver telefonmåling (`implementation_log.md` §2). Før første installation af `main` på telefonen: backup af den rigtige database (Room 41→45).
  5. Ejer-review venter: #101, #118, #119.
- **Nye fælder:** Git Bash oversætter `/c/...` i `git worktree add` til `C:/c/...` → brug altid `C:/...`-stier. `opencode` er ikke på PATH; brug `env -u PWD "$APPDATA/npm/node_modules/@opencode/cli/bin/opencode.exe"` (v2.2.0, DeepSeek-modeller listet 2026-11-02).

## Nye fælder (ældre)

- **PowerShell `Set-Content` skriver BOM** → brug `[IO.File]::WriteAllText(path, text, UTF8Encoding($false))`.
- `onAllNodes` er en medlemsfunktion i denne Compose-version; `import androidx.compose.ui.test.onAllNodes` giver `Unresolved reference`.
- Front-matter i `DESIGN.md` kan kun mappe til `ColorScheme`-slots; egne tokens (`navigationBlue`) skal stå i prosa-tabellen, ellers fejler gaten.
- `redesign` har `applicationId` `com.example.ironlog.redesign`; data via backup → "Restore from File".
- **Forgiftet Gradle build-cache giver `ClassNotFoundException` på telefonen**: `.\gradlew.bat --no-build-cache clean assembleDebug` + `adb install --no-streaming -r -t`.

- **Daglig version = `assembleProfile`** (R8, ikke debuggable, debug-signeret; kold start ca. 0,8 s mod 1,4–1,7 s i debug, målt 2026-10-31). Ingen `run-as` på profile: DB-kopi kræver først `install -r -d app-debug.apk` (samme nøgle), derefter profile igen. Stop appen og slet `-shm`/`-journal` før en DB-kopi, ellers vinder den gamle WAL.
