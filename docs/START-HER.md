# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Orkestratoren = den ledende session (roller og modeller: `AGENTS.md` *Subagenter og modeller*); builders og reviewere = nye `opencode run`-sessioner (skill `skriv-brief` §Opencode); skills læses fra `.agents/skills/<navn>/SKILL.md`. Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-31 (runde R7+R8+K3, bølge 1 næsten landet; Orkestrator skifter til Opus i Antigravity, #103)

- **Stand & Worktrees:** `redesign` @ HEAD (overleveringscommit), ikke pushet (`origin/redesign` er ~240 commits bagud). Åbne træer: `E:/workingtree/ironlog-r78-a1a` (`agents/r78-a1a` @ `58a268a2`, bygget, **review ikke færdigt**) og `E:/workingtree/ironlog-r78-d1` (`agents/r78-d1` @ `62c2a2d2`, bygget, **review ikke startet**). Grene beholdt til grøn port: `agents/r78-{a1b,a1c,a2,a4,a5,a6}`. Nye træer: `git worktree add E:/workingtree/ironlog-<slug> -b agents/<slug> refs/heads/redesign` + kopiér `local.properties` (`tools/new-worktree.sh` afviser linket worktree).
- **Testtal & Porte:** sidst målt grøn `tests=2283 suites=224 failures=0` efter S0 (`1fca5b0a`). Port for A1b+A6+A2+A1c+A5+A4 kørte rød på testkompilering (ugyldig `onNode`-import, rettet `d1fd9bc2`); **2. kørsel var i gang ved skiftet** — resultat i `C:/Users/vvvvv/AppData/Local/Temp/claude/e--ironlog-redesign/ecfffd19-fb46-43db-9b11-be6585ebba81/scratchpad/port-w1b.log` (linjen `exit=`); start ingen Gradle før den står der. `[UMÅLT]` indtil da. Ventede ændrede goldens: 4 (A2 builder-sheet/slot-edit), 2 (A5 edit-exercise-delete-dialog), restore-dialog + evt. AI-eksport (A4).
- **Udført i sessionen:** #101–#104 (`owner_decisions.md`); S0 split `1fca5b0a`; flettet A1b `bb101cc4`, A6 `202211d1`, A2 `67e3a178`, A1c `2c1c6846`, A5 `2eecbfb8`, A4 `d675fbb7` — ID'er lukket i `verif-r7r8k3/verif-T*.md`, kandidater i `implementation_log.md`; ejer-ønsker (swipebar datostribe → U1, relativ styrke-toggle → U5) som `[ÅBEN]`.
- **Åbent / Næste handling i rækkefølge:**
  1. Afvent `exit=` i `port-w1b.log`; rød → triage lag for lag; grøn → optag goldens efter `golden-godkendelse` (#28/#71, manifest + `baseline.md` §3), opdatér `baseline.md`, slet de flettede `agents/r78-*`-grene.
  2. Review `agents/r78-a1a` (brief `E:/workingtree/briefs-r78/r78-a1a-rev.md`), flet, luk ID'er (`python E:/workingtree/briefs-r78/close.py <merge> <ID>…`), port.
  3. Review `agents/r78-d1` (brief `E:/workingtree/briefs-r78/r78-d1-rev.md`; vigtigst: `null`-preset låser nu sæt i `setsAreLocked`), flet, luk ID'er.
  4. Ejerbeslutning til #104: må `finishWorkout`/`WorkoutSessionFinish.kt:166` (frosset, RD-R2) bruge `ProgressionStrategyParser`? Derefter D2, bølge 3 (U0 først) og bølge 4 efter `docs/redesign/verif-r7r8k3/plan.md`.
  5. Live-status og værktøj: `E:/workingtree/ANTIGRAVITY.md`; briefs + hjælpere `E:/workingtree/briefs-r78/`.
- **Nye fælder:** DeepSeek Go har en **ugentlig** grænse (`provider.go-limit`, ramt 2026-10-31 07:33 efter ~12 agentkørsler på én dag; nulstilles 2026-11-02 01:00); overskriv aldrig et bash-script, som kørende processer læser (bash læser løbende → dobbeltkørsler); reviewere fanger ikke altid `import …ui.test.onNode` — grep selv før porten.

## Nye fælder (ældre)

- **PowerShell `Set-Content` skriver BOM** → brug `[IO.File]::WriteAllText(path, text, UTF8Encoding($false))`.
- `onAllNodes` er en medlemsfunktion i denne Compose-version; `import androidx.compose.ui.test.onAllNodes` giver `Unresolved reference`.
- Front-matter i `DESIGN.md` kan kun mappe til `ColorScheme`-slots; egne tokens (`navigationBlue`) skal stå i prosa-tabellen, ellers fejler gaten.
- `redesign` har `applicationId` `com.example.ironlog.redesign`; data via backup → "Restore from File".
- **Forgiftet Gradle build-cache giver `ClassNotFoundException` på telefonen**: `.\gradlew.bat --no-build-cache clean assembleDebug` + `adb install --no-streaming -r -t`.

- **Daglig version = `assembleProfile`** (R8, ikke debuggable, debug-signeret; kold start ca. 0,8 s mod 1,4–1,7 s i debug, målt 2026-10-31). Ingen `run-as` på profile: DB-kopi kræver først `install -r -d app-debug.apk` (samme nøgle), derefter profile igen. Stop appen og slet `-shm`/`-journal` før en DB-kopi, ellers vinder den gamle WAL.
