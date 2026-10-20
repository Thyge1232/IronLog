# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-20

- **Stand & Worktrees:** `main` @ `f4929ce` (+ overleveringscommit), **81 commits foran `origin/main` (ikke pushet)**. Aktivt worktree: `E:/ironlog-r5-volume-copy` (`agents/r5-volume-copy` @ `8259593`, runde 5 VC-01/CW-01/FM-01 — Opus-review var i gang; **ikke flettet**). Rest-mappe `E:/ironlog-datestrip` (ikke længere worktree; for lange stier — slet manuelt).
- **Testtal & Porte:** `tests=1054 suites=105 failures=0` (`printTestCount`, results just now, efter runde 4). `testDebugUnitTest` · `assembleDebug` · `designRules` **GRØNNE**. `verifyRoborazziDebug` **RØD** (registreret redesign-afvigelse, `docs/baseline.md` §3; re-record samlet efter redesign).
- **Udført (UI-redesign, alle på telefonen begge temaer):** R1 top-bar + tonal sekundærknap (`0add952`, `786c0cf`) · R2 Title Case + Log-kort/badges (`ce926f7`, `2acc0e2`) · R3 tonal FAB + Activate i ⋮ (`e349534`) · DS-01 planlagte dage i datostrip (`5a3ae8e`) · R4 kort/chips/Builder-dage/småting (`0cf35a9`, `5d5be5c`, `efb5c7b`, PB-01 merge) · Library header-zone (`b450a28`) · `printTestCount mustRunAfter` (`65f8d1d`) · docs-mappestruktur (`8537785`) · 3 Compose-skills fra chrisbanes (`57a7d33`).

## Åbent / Næste handling

1. **Runde 5:** læs reviewet af `agents/r5-volume-copy`; ved PASS: `git merge --no-ff`, `./gradlew compileDebugKotlin`, derefter port + `installDebug` + telefon (Volume Cockpit, Copy Workout-sheet).
2. **Runde 6** forberedt, **kræver ejer-go:** `docs/komponenter/handoffs/runde6-sheets-lister-polish-handoff.md` (SH-01 sheets, LI-01 grupperede lister, AF-01 søgefelt/faner, VL-01 ledger). Ejer spurgt om LI-01 skal med.
3. Ejer-review: `docs/logging/owner_decisions.md` DS-01 `[AUTO-BESLUTTET]` + K1/K2 `[ÅBEN]` (kontrast allerede rettet i `5a3ae8e` — luk posterne).
4. Efter redesign: re-record alle Roborazzi-goldens (ejerbeslutning 2026-10-20) og opdatér `docs/baseline.md` §3.
5. **Lagt på hylden (ejer 2026-10-20):** kode-refaktorering (mappe≠package, migrationsnavne, AiReportEngine → domain). Rør ikke uden nyt go.

## Nye fælder

- **Flash = Sonnet** (opencode free-endpoint utilgængeligt). Builders/reviewers uden Gradle → Argon kompilerer efter HVER fletning (to ukompilerbare fletninger i dag).
- `printTestCount` i samme kald som `testDebugUnitTest` læste gammel XML før `65f8d1d`.
- Telefon: luk sheets med X, aldrig tilbage-tasten — tilbage lukkede ikke Copy-sheetet, og næste tryk landede inde i det.
- TalkBack/semantics er ikke et krav (ejer).
