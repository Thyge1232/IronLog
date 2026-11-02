# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Orkestratoren = den ledende session (roller og modeller: `AGENTS.md` *Subagenter og modeller*); builders og reviewere = nye `opencode run`-sessioner (skill `skriv-brief` §Opencode); skills læses fra `.agents/skills/<navn>/SKILL.md`. Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-11-02 (K4 lukket; næste: fletning `redesign` → `main`)

- **Stand:** `redesign` @ docs-commit efter `a29c2167` (`a29c2167` er pushet til `origin` = IronLog_REDESIGN). Runde R7+R8+K3 lukket 2026-10-31 (arkiv `docs/arkiv/2026-10-31/README.md`); runde K4 (`review-kode-4.md`, 81 rækker) lukket 2026-11-01 (`docs/redesign/verif-k4/`). Åbne træer `agents/{period,spark,timer}` er flettet (0 commits foran) og kan slettes.
- **Testtal:** `docs/baseline.md` §1 (2545 / 244, 2026-11-01). Room `version = 45`.
- **Ejer-review:** #104 og #121 (telefon-test, golden-sweep, fletning til `main`) godkendt 2026-11-02. Stadig `[AUTO-BESLUTTET]`: #101, #118, #119.
- **`main`:** ligger i `github.com/Thyge1232/IronLog` (git-remote `ironlog`); flettes fra `redesign` med `redesign`s træ; eneste forskel er `applicationId = com.example.ironlog` (#121). **Før første installation af `main` på telefonen: tag backup af den rigtige database** (Room 41→45).

## Nye fælder (ældre)

- **PowerShell `Set-Content` skriver BOM** → brug `[IO.File]::WriteAllText(path, text, UTF8Encoding($false))`.
- `onAllNodes` er en medlemsfunktion i denne Compose-version; `import androidx.compose.ui.test.onAllNodes` giver `Unresolved reference`.
- Front-matter i `DESIGN.md` kan kun mappe til `ColorScheme`-slots; egne tokens (`navigationBlue`) skal stå i prosa-tabellen, ellers fejler gaten.
- `redesign` har `applicationId` `com.example.ironlog.redesign`; data via backup → "Restore from File".
- **Forgiftet Gradle build-cache giver `ClassNotFoundException` på telefonen**: `.\gradlew.bat --no-build-cache clean assembleDebug` + `adb install --no-streaming -r -t`.

- **Daglig version = `assembleProfile`** (R8, ikke debuggable, debug-signeret; kold start ca. 0,8 s mod 1,4–1,7 s i debug, målt 2026-10-31). Ingen `run-as` på profile: DB-kopi kræver først `install -r -d app-debug.apk` (samme nøgle), derefter profile igen. Stop appen og slet `-shm`/`-journal` før en DB-kopi, ellers vinder den gamle WAL.
