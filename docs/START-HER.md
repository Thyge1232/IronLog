# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Orkestratoren = den ledende session (roller og modeller: `AGENTS.md` *Subagenter og modeller*); builders og reviewere = nye `opencode run`-sessioner (skill `skriv-brief` §Opencode); skills læses fra `.agents/skills/<navn>/SKILL.md`. Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-28 (5) (port 3 grøn; goldens ejer-godkendt; næste: flet k-programblock)

- **Stand & Worktrees:** `redesign` @ `9e660a84` (kode; docs-runden `2fdee88e`); `main` @ `258cda3a` urørt; `origin/redesign` 460 commits bagud (ikke pushet). Eneste agent-worktree: `E:/ironlog-k-programblock` (`b2920798`, bloknavn på programkort, afventer review/fletning).
- **Testtal & Porte:** port 3 grøn: `tests=1879 suites=179 failures=0 errors=0 skipped=1`; `assembleDebug`, `verifyDesign` og `verifyRoborazziDebug` grønne; **37 goldens ejer-godkendt** (26 nye + 11 ændrede; telefon-test 2026-10-28), 0/286 røde. `baseline.md` §1/§3 opdateret i `90af320e` + denne runde.
- **Udført i sessionen:** fem P1-spor lukket/flettet (`1550a708` migration-28, `9bd1b09b` week-null, `d63de150` restore, `d7757e51` block-history); port-fix `cc2x` `d114c649` + `timer-race` `a2422839`; fase 2-spor `k-rawsp` `194c14a5`, `p2-noworkout` `185b1a8b`, `k-restorename` `099b410c`, `k-survey` `e7c9a4fd`, `p2-cyclestrip` `3e29d82e`, `p2-hardset` `e7e2b96e`; reviewrapporter arkiveret (`80dec599`), fase 1-plan arkiveret (`d4ba965a`); telefon-build installeret 21:34; **punkt 1 lukket**: 37 goldens ejer-godkendt ("GO"), manifest `golden-manifest-2026-10-28-p1-fase2.json`.
- **Åbent / Næste handling i rækkefølge:**
  1. Review + flet `agents/k-programblock` (`b2920798`); kør derefter `record` for `program-list-*`.
  2. Fase 2: `docs/redesign/plan-fase2-2026-10-28.md` spor 1–12, 21–22, 24–33 med maks. parallelisme (#71); nye spor 35–38 står under "Poster uden for de 34 spor".
  3. Efter ejer-test: flet `redesign` → `main` (kræver "Go").
  4. Resten: `p2-ai-trend-window`, `p2-ai-privacy` m.fl. ikke startet; P3-bunken (26 sande) senere.
- **Nye fælder:** `CycleStripTest`-swipe skal bruge `width / cycle.size` (én ugebredde), ikke `width`; `didOverflowWidth` er falsk positiv ved `softWrap=false` (mål `getLineRight-getLineLeft`); 28→29-rebuild skal kopiere 28-tabellens faktiske kolonner (`PRAGMA table_info`), ikke entityens; Gradle-kald må ikke overlappe mellem worktrees.

## Nye fælder (ældre)

- **PowerShell `Set-Content` skriver BOM** → brug `[IO.File]::WriteAllText(path, text, UTF8Encoding($false))`.
- `onAllNodes` er en medlemsfunktion i denne Compose-version; `import androidx.compose.ui.test.onAllNodes` giver `Unresolved reference`.
- Front-matter i `DESIGN.md` kan kun mappe til `ColorScheme`-slots; egne tokens (`navigationBlue`) skal stå i prosa-tabellen, ellers fejler gaten.
- `redesign` har `applicationId` `com.example.ironlog.redesign`; data via backup → "Restore from File". Spor fra `redesign`: `git worktree add C:/IronLog/ironlog-<slug> -b agents/<slug> redesign` + kopiér `local.properties`.
- **Forgiftet Gradle build-cache giver `ClassNotFoundException` på telefonen** (2026-10-25): `.\gradlew.bat --no-build-cache clean assembleDebug` + `adb install --no-streaming -r -t`.
