# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-21

- **Stand & Worktrees:** `main` @ `d1a167b` (+ denne commit), **144 commits foran `origin/main` (ikke pushet)**. Ingen aktive agent-worktrees. Rest-mappe `E:/ironlog-datestrip` (slet manuelt).
- **Testtal & Porte:** `tests=1055 suites=105 failures=0` (`printTestCount`, results just now). `testDebugUnitTest` · `assembleDebug` · `designRules` **GRØNNE**; app installeret. `verifyRoborazziDebug` **RØD, antal [UMÅLT]** (registreret 60/66 i `docs/baseline.md` §3; runde 6–8/MN har flere pixel-ændringer).
- **Udført 2026-10-20:** byggestige fra ponytail i builder-skills (`4bf56ad`) · R5 telefon-verificeret · runde 6 SH/LI/AF/VL (`b75beed`, `e5bf116`, `821c1fe`, `7ca175d`) · ProgramRow-luft (`3bdda23`) · VC-SORT ledger alfabetisk (`bd2db24`) · AN-HDR Analytics-header 160→105dp (`44f01df`) · runde 7 DL-01 skygge lyst / DL-02 Haze bundbar / DL-03 motion · r8 versaler kun til koder · `DESIGN.md` 3 regler (`fe79ba3`) · MN-01..04 fælles `IronLogOverflowMenu`, ingen dæmpning, Lucide · SW-01..03 Swap-sheet (`b6d9e82`, `d1a167b`).

## Åbent / Næste handling

1. Telefon begge temaer `[UMÅLT]`: ⋮-menuer (kant, overskrift, ankertint, StarOff) og Haze-bundbar; Swap-sheet kun via aktiv træning (åbn ikke fremtidig dag — kan oprette session). Evidens i `docs/komponenter/review-evidence.md`; luk MN/SW-rækkerne der.
2. Versal-rester efter ny `DESIGN.md`-regel: knapper ("CANCEL", "SAVE PROGRAM", "DELETE EXERCISE", "RETRY") og overskrifter ("WORKOUT COMPLETE", "WEEKLY SET TARGETS", "PROGRESSION STRATEGY", "PRIMARY") — én builder-runde; `PEAK` i `CyclePlan.kt` stripCode = kode (behold).
3. Haze-kontrast: valgt fane-label 4,41:1 (lyst) / 4,38:1 (mørkt) i værste tilfælde under `ultraThick` — ejerbeslutning; top-bar-Haze (12 skærme) ikke startet.
4. Kandidatfund: `WorkoutSessionViewModel.kt:433` `LocalDate.now()` (regel 11); indre Scaffolds tæller system-nav-inset dobbelt (Library/Programs/Builder FAB); valgt muskelchip i Swap scrolles ikke i syne.
5. Re-record alle Roborazzi-goldens når redesign er slut (ejerbeslutning) → `docs/baseline.md` §3. Arkivér runde 5–7-handoffs i `docs/komponenter/handoffs/` til `docs/arkiv/`.
6. **På hylden (ejer):** kode-refaktorering (mappe≠package, migrationsnavne, AiReportEngine → domain).

## Nye fælder

- **Flash = DeepSeek via opencode** (`AGENTS.md` *Subagenter og modeller*; Sonnet ved kvote/fejl). Builders/reviewers uden Gradle → Argon kompilerer efter HVER fletning (to ukompilerbare fletninger i dag).
- `printTestCount` i samme kald som `testDebugUnitTest` læste gammel XML før `65f8d1d`.
- Reviewer-subagenter fanger reelle fejl hver runde (rememberHazeState findes ikke i 1.5.4; LI-01/AF-imports; SW-01 async-tabs). Flet aldrig uden compileDebugKotlin.
- Telefon: luk sheets med X, aldrig tilbage-tasten — tilbage lukkede ikke Copy-sheetet, og næste tryk landede inde i det.
- TalkBack/semantics er ikke et krav (ejer).
