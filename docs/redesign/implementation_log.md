# Redesign — implementation_log

## Runde Fase 0 — arbejdsordre (Argon 2026-10-22, ejer "Go Fase 0")

Rækkefølge: 0.1 → 0.2 → spor A–F. Spor A, B, D, E kan køre parallelt (egne worktrees, ingen fælles filer); C efter B; F efter C. Builders kører ingen Gradle; Argon kører `compileDebugKotlin` før review og efter hver fletning. Frosne filer (RD-R2) røres kun i de navngivne trin.

| Trin | Indhold | Artefakt | Accept (kommando → forventet) | Risiko |
|---|---|---|---|---|
| 0.1 | Logik-inventar: hver regel i progression, periodisering, volumen/rotation, Finish-flow, back-off-generering, auto-sync med `fil:linje` + dækkende test eller `[UTESTET]` | `docs/redesign/logik-inventar.md` | frisk reviewer stikprøver 10 regler mod kode → 10/10 korrekte | regel overset; kaldsvej uden skriver |
| 0.2 | Karakteriseringstests for `[UTESTET]`-regler (ingen produktionsændring) | `app/src/test/...` | `testDebugUnitTest --tests <nye>` grøn; mutation af reglen giver ≥ 1 rød | WSVM-testfælder regel 4–6 |
| A | S3-01 FAB-modifier | `ui/components/IronLogButtons.kt:281-289` | goldens: kun library/programs/builder-billeder ændres; FAB synlig i dump | ændrer alle `IronLogExtendedFab` |
| B | SYS-01 BackHandler kun når side ≠ i dag; L-02 fremtidig dag uden aktiv-session (`hasActiveWorkout` + dato); SYS-06 Log-cache invalideres ved ON_RESUME | `WorkoutSessionScreen.kt:94`, `WorkoutSessionViewModel.kt:498,2282` | test: fremtidig dato → `hasActiveWorkout=false`; test: ON_RESUME genindlæser side | WSVM 3.402 l.; `runCurrent()` ikke `advanceUntilIdle` |
| C | PR-02 ny `PlannedExercise` arver `consecutiveFailures` fra seneste session; PR-04 én kilde til næste dag (`getNextScheduledDayId` sorteret, uden hviledage; `nextWorkoutIndex` udfases) | `LoggingRepository.kt:418-429,530-544`, `ProgramDao.kt:187`, `WorkoutSessionViewModel.kt:774-791,1363-1373` | test: 2 fejlede sessioner i træk → vægt −1 spring (uden rettelse: uændret); test: hviledag springes over | rører frosset flow kun via input; efter B (WSVM) |
| D | AN-01 uge-snap mandag + indeværende uge med; PR-05 AI-patch kun aktivt programs slot/dag + fremtidige åbne pas, i `withTransaction`, med fortryd | `AnalyticsDao.kt:57`, `AnalyticsViewModel.kt:788`, `WorkoutDao.kt:685`, `ProgramDao.kt:274`, `AiExportViewModel.kt:936-965` | test: mandagspas i egen uge; test: patch rører 0 afsluttede `planned_exercises` | `ProgramDao` også i C (andre funktioner) |
| E | SYS-02 Cockpit-back lukker kun cockpit + flusher gem; S3-03 editor bruger `rotationDays` + valgt uges multiplier | `ProgramBuilderScreen.kt:181-199`, `VolumeCockpitScreen.kt:116`, `MuscleTargetEditorSheet.kt:224` | test: 8-dages rotation → editor = Cockpit-tal | — |
| F | SYS-07 automatisk kopi før gendannelse; 6 manglende DataStore-nøgler i backup (`pinned_key_lift_ids`, `rest_timer_seconds`, `ai_selected_exercises`, `timer_beep_enabled`, `theme_mode`, `volume_cockpit_enabled`) | `BackupRepository.kt:114-129`, `BackupPayload.kt`, `UserPreferencesRepository.kt` | test: rund-tur backup→restore bevarer alle nøgler; gammelt backup-format kan stadig læses | efter C (`nextWorkoutIndex`) |

Trin 0.1 [LUKKET 2026-10-22 — stikprøve 10 regler (opencode DeepSeek) 7/10; de 3 fejl (back-off-RPE-test, preview ikke grå, Cockpit-plan) efterprøvet i koden og rettet i `logik-inventar.md` v2; 14 `[UTESTET]` → trin 0.2]

Trin 0.2 [LUKKET 2026-10-23 — 17 karakteriseringstests (3 opencode-grene + frisk Opus-review, rettelser `122467c`, `30df450`, `e16827b`); mutation af hver regel gav røde tests (domæne 2/2, repo 5/5, WSVM 8/8); fuld port 1078/106, 0 fejl; tilbage `[UTESTET]`: PR-04-sortering (spor C), `drainToggleDbChannel`]

Spor A, B, D, E [LUKKET 2026-10-23 — 5 opencode-grene + 2 friske Opus-reviewere (PASS); fletninger `49004ae`, `97de54b`, `f0147e0`, `21f14d2`, `b0bf2c7`; Argon-rettelser `b72be44`, `45e0dc9` (B-tests), `caa3ee9` (D2 aktivt program); reviewer-rettelser `6681eb7`, `ec3ff13`; mutation: L-02, SYS-06, AN-01, S3-03 røde; fuld port 1088/106, 0 fejl, 0 ændrede goldens]
- [ÅBEN] KANDIDAT 2026-10-23: S3-01 er ikke dækket af en golden — `LocalBottomBarPadding` er 0dp i tests (`ui/components/LocalBottomBarPadding.kt:8`), så FAB-fejlen kunne ikke ses; screenshot med 80dp mangler.
- [ÅBEN] KANDIDAT 2026-10-23: PR-05 `AdjustTarget` har intet `slotId` (`domain/ai/AiPatchDomain.kt:36-47`); patchen rammer alle slots med øvelsen i det aktive program.

Spor C, F [LUKKET 2026-10-23 — opencode-grene + frisk Opus-review (PASS); fletninger `ff9aa10`, `af6f26b`; reviewer-rettelse `6dacfcc`; mutation: PR-02, PR-04 (sortering, hviledag), SYS-07 (kopi, null-guard) røde; fuld port 1101/106, 0 fejl, 0 ændrede goldens]
Fase 0 [LUKKET 2026-10-23 — 0.1, 0.2, A–F landet på `main`; hentes til `redesign` (RD-R6)]
- [ÅBEN] KANDIDAT 2026-10-23: næste programdag (`WorkoutSessionViewModel.kt` `observeNextDayTemplate`) genberegnes kun ved programændring, ikke når en workout afsluttes; kræver flow på afsluttede workouts (`WorkoutDao.kt:254`).

Fravalg i Fase 0: S3-08 (grid erstattes af kort, beslutning 5), AN-02/AN-04 (redesign, beslutning 7), L-05 (numpad, beslutning 4), S3-12 (lukket, beslutning 10).

## Runde 1 — målbillede v1 i koden (Argon 2026-10-23, ejer "Go")

Gren `redesign` (`60085e6`, main flettet ind). Kilde pr. skærm: `docs/redesign/handoffs/maalbillede-v1/<Skærm>.dc.html` (layout, tekster, tokens i `renderVals`; tallene er eksempeldata). Farver kun via eksisterende tokens (`ui/theme/Theme.kt`); mangler et token → stop og meld. Inter overalt, `DataFontFamily` kun i sæt-celler, timer og rx-tal (beslutning 8). Builders: kun UI-filerne i deres række; kræver trinnet ny VM-state → stop og meld. Frosne filer (RD-R2) røres ikke.

| Spor | Indhold (beslutning) | Filer (eneste skrivbare) | Accept (kommando → forventet) | Risiko |
|---|---|---|---|---|
| S | 4 bundfaner Today · Program · Exercises · Progress (Exercises = nuværende Library, Progress = Analytics); tandhjul i topbar → Settings; bundbar skjules aldrig på rodfaner; blok-chip "Accumulation · Week 2/4" i Today-topbar (1, 4) | `nav/BottomNavDestination.kt`, `nav/IronLogScaffold.kt` | `grep -c "BottomNavDestination\." nav/BottomNavDestination.kt` i `bottomNavItems` = 4; Settings nås via topbar; `logNavFlow` (`IronLogScaffold.kt:125`) bruges ikke til at skjule bar | `isBottomNavVisible` (`WorkoutSessionViewModel.kt:378-385`) bliver død kode → fjernes efter T1/T2 |
| T1 | Øvelseskort Today: udfoldet kort (titel · udstyr, Target-linje, SET/KG/REPS/RPE + ✓ 48dp, note), sammenfoldet 64dp-kort (rx · preset-tag, `0/3`); swipe-for-log på sæt-rækker fjernes, swipe-justering på celler bevares (4, 10b) | `ui/screens/training/log/ExerciseGridCard.kt`, `WorkoutSetRowComponents.kt` | `grep -n SwipeToDismissBox WorkoutSetRowComponents.kt` → 0; `SwipeAdjustCell` uændret; `detect_antipatterns.py` → 0 | `WorkoutSessionSemanticsTest` matcher på tekster |
| T2 | Today-krom: 7-kolonne DateStrip (fremhævet dag, prik = udført/plan), volumestrip "Weekly sets · after today's plan", RestTimer + Finish nederst; header/DateStrip forbliver ved kort-udfoldning (4, L-01) | `log/WorkoutCalendarScreen.kt`, `log/DateStrip.kt`, `nav/ScaffoldBars.kt` | `WorkoutCalendarScreen.kt:448-452` skjuler ikke krom ved udfoldning; fremtidig dag uden Finish (L-02 bevaret) | `ScaffoldBars.kt` også importeret af S → S ændrer den ikke |
| B | Builder: kort pr. øvelse (navn, udstyr · brand, `3 × 8 @ 8 · 100 kg`, muskler, preset-tag), dag-faner, volume-kort → cockpit; preset-tag åbner `ProgressionStrategySheet`; kort-tryk åbner redigering af sæt/kg/reps/RPE med eksisterende celler (5, 10b). Først ren flyt-commit (`ProgramBuilderScreen.kt` 1.072 l.) | `program/create/ProgramBuilderScreen.kt`, `ProgramBuilderGridAndSheets.kt`, `ProgramBuilderDayHeader.kt` | `ExerciseGridRow` ikke kaldt fra skærmen; auto-save uændret (`flushPendingSave` `:183,:202`); `ProgramBuilderSemanticsTest` grøn | redigeringsarket er ikke tegnet → [AUTO-BESLUTTET — kræver ejer-review] |
| P | Progression-ark (Follows the block / Fixed scheme, gem ved valg) og Periodisering-ark (10-ugers bånd, Now/Next-rækker, "Advance to week N") | `program/create/ProgramBuilderSheets.kt` | arkene viser målbilledets sektioner; valg kalder eksisterende VM-callbacks | "Change block or week…" ikke tegnet → beholder nuværende handling |
| G1 | Progress-perioder 4W · 12W · 6M · 1Y (6M tilføjes); ét vindue for hele skærmen (7) | `ui/screens/analytics/AnalyticsViewModel.kt` + test | `ChartPeriod` har 4 værdier; test: 6M = 26 uger; mutation (26→52) → rød | AN-01-rettelsen (`:788`) bevares |
| G2 | Progress-skærm: Key lifts (e1RM-sparkline + delta), Personal records (én definition, `PrCalculator`), Whole body (sessions, hard sets, kropsvægt), "Ask the coach about these N weeks" → `AiExport` (7) | ny `ui/screens/analytics/ProgressScreen.kt`; rute i `nav/TrainingProgramNavHost.kt` | `Screen.Analytics` viser `ProgressScreen`; `AnalyticsScreen.kt` uberørt (slettes i senere strukturrunde) | efter G1; AI-arv af periode = kandidat hvis `AiExport` kun tager `programId` |

Rækkefølge: S, T1, T2, B, P, G1 parallelt (disjunkte filer); G2 efter G1. Argon: `compileDebugKotlin` pr. gren før review, frisk reviewer pr. ≤ 800 linjer, `compileDebugKotlin` efter hver fletning, fuld port én gang til sidst. Goldens for log/builder/analytics/skal bliver røde → antal registreres i `docs/baseline.md` §3; re-record kræver ejerens godkendelse af runden.

- [ÅBEN] EJER 2026-10-23: beslutning 2b (auto-sync altid til) kræver ændring i `WorkoutSessionViewModel.kt:3010` inde i frosne `finishWorkout` (RD-R2). Forslag: betingelsen `activeProgram != null && workout.dayId > 0L` + toggle fjernes (`ProgramBuilderScreen.kt:666-673`). Ikke i runde 1 før ejerens ord.

Fravalg i runde 1: Exercises-hub-indhold og redigeringsark-design (ikke tegnet), Volume Cockpit som egen skærm (6, runde 2), skiveberegner/dobbelt progression/blokdom (9, runde 2+), sletning af `AnalyticsScreen.kt` (struktur), installation på telefonen (RD-R5).

Spor G1, P, T1, S [LUKKET 2026-10-24 — opencode (DeepSeek; S's første commit `86788c9` Nemotron) + frisk Opus-review; fletninger `6b55a58`, `cfd8bd3`, `6acd2c8`, `f791cee`; reviewer-rettelser `1127b6f` (P), `a93751b` (T1), `4735220` + Argon `71bee15` (S); mutation G1 26→52 og T1 brand-regel røde; fuld port ikke kørt]
- [ÅBEN] KANDIDAT 2026-10-24: P "Advance to week N" rykker ikke makro-ugen `currentWeek`, i modsætning til `WorkoutSessionViewModel.kt:1490-1493` (genbruger `updatePeriodization`); ingen test af Advance.
- [ÅBEN] KANDIDAT 2026-10-24: P's nye parametre `equipment`, `dayName`, `blockPreview`, `followsBlock` (`ProgramBuilderSheets.kt`) sendes ikke af nogen kalder — arkets This week/Top set/Follows-tekst er tom i appen.
- [ÅBEN] KANDIDAT 2026-10-24: `DESIGN.md` mangler `Block*`-tokens + `blockAccent()` (P) og `SetCellShape`, `CollapsedExerciseCardHeight` (T1) i `ui/theme/Theme.kt`.
- [ÅBEN] KANDIDAT 2026-10-24: T1-tags "Block sync"/"HIT Standard" mod målbilledets "Block default"/"HIT"; sæt-labels Top set/Back-off og "· then 2 back-offs at 85 %" ikke bygget; preset-label dobbelt (`ExerciseGridCard.kt:459-465` = `ProgramBuilderGridAndSheets.kt:231-237`).
- [ÅBEN] KANDIDAT 2026-10-24: S — indre titler "My Programs"/"Exercise Library"/"Analytics" ≠ fanenavne; `isBottomNavVisible` uden læsere (`WorkoutSessionViewModel.kt:378-383`); M3 `NavigationBar` 80dp ≠ målbilledets 64dp.
- [ÅBEN] KANDIDAT 2026-10-24: G1 `weeksPerTick(26)` = 2 → ca. 13 x-ticks ved 6M (`AnalyticsScreen.kt:158`).
- [ÅBEN] Goldens røde ventet efter runde 1 (Analytics, ExerciseLibrary, ProgramList, WorkoutSession, Log m.fl.) `[UMÅLT]` — tælles ved fuld port og registreres i `docs/baseline.md` §3; re-record kræver ejer.
Spor T2 [LUKKET 2026-10-24 — Nemotron-bygget, frisk Opus-review rettede plan-segment, −30 s/preset-menu og 12 rå sp (`b6c6363`); fletning `f66281a`]
- [ÅBEN] KANDIDAT 2026-10-24: T2 "after today's plan" og "Rotation N days" kræver ny VM-state (`_rotationWindow` privat, `WorkoutSessionViewModel.kt:355`); volumestripen ligger over DateStrip (målbillede: under); `stripsVisible` død (`WorkoutCalendarScreen.kt:~553`); `capDayTypeLabel` kun brugt af test.
