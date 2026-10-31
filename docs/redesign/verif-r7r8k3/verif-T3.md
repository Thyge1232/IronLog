# Verifikation T3 — Exercises, Progress, onboarding

Kilde: review7.md (R7), review8.md (R8), review-kode-3.md (K3). Målt mod `3af80136` 2026-10-31 af Flash-verifikator (read-only). Dom-skala: `verificer-paastand`.

| ID | dom | fil:linje | rettelse | str | dublet | R5R6 |
|---|---|---|---|---|---|---|
| K3:BUG-10 [LUKKET 2026-10-31 — 2eecbfb8] | sandt nu | `ExerciseLibraryViewModel.kt:232`, `EditExerciseViewModel.kt:265` | fjern id fra _selectedIds; filtrér secondary mod alle primære | S | R8:LOGIC-015 (del 2) | |
| K3:DATA-12 [LUKKET 2026-10-31 — 1760c1a3] | delvist sandt (del 1-2; del 3 ejerkonflikt #14/#47/#76) | `HardSetConstants.kt:15`, `AnalyticsRepository.kt:285`, `AiReportEngine.kt:784` | ensret warmup-udelukkelse isHardSet ↔ AiReportEngine; trends filtrerer isWarmup | M | | R5:LOGIC-015 lukket, R6:LOGIC-008a afvist |
| K3:DATA-15 [LUKKET 2026-10-31 — bb101cc4] | sandt nu | `MyMenuApp.kt:20` → `DataSeeder.kt:20-28` | program-seeding som selvstændig if | S | | R5:LOGIC-023 lukket |
| R7:LOGIC-010 [LUKKET 2026-10-31 — 2eecbfb8] | delvist sandt (del 1; del 2 rettet) | `ExerciseLibraryViewModel.kt:314,335-343` | gruppér 2-primære i begge grupper | S | R8:LOGIC-008 | |
| R7:LOGIC-011 [LUKKET 2026-10-31 — 2eecbfb8] | sandt nu | `EditExerciseScreen.kt:169-182` ← `EditExerciseViewModel.kt:252-257` | nameChanged-trigger + Cancel | S | R8:LOGIC-014 (del 2) | R5:LOGIC-028 lukket |
| R7:LOGIC-012 [LUKKET 2026-10-31 — 2eecbfb8] | delvist sandt (del 2-3; del 1 #25/R5:UX-020; del 4 falsk) | `EditExerciseScreen.kt:87`, `EditExerciseViewModel.kt:148` | nulstil vægttrin ved udstyrsskift hvis default; Cybex i brandPresets | S | | R6:TEST-001b, R5:UX-020 |
| R7:LOGIC-013 [LUKKET 2026-10-31 — 2eecbfb8] | sandt nu | `ProgressScreen.kt:154-158,707,729` → `RelativeStrength.kt:106-114,168` | weighInY åbner skærmen; KPI = seneste rå vejning | M | ⊃ R8:LOGIC-001, R8:LOGIC-005 | R5:UX-022 lukket (regression) |
| R7:LOGIC-014 [LUKKET 2026-10-31 — 2eecbfb8] | delvist sandt (del 1; del 2 ejerkonflikt #14/#47/#76) | `ExerciseDetail.kt:50` ← `AnalyticsDao.kt:466` | setNumber i RawPrSet, sortér lastSets | S | ⊃ R8:LOGIC-003 | IL-136 lukket |
| R7:UX-010 [LUKKET 2026-10-31 — 2eecbfb8] | sandt nu | `EmptyDayCard:95-102` → `TrainingProgramNavHost.kt:79` | CTA → ProgramList når programmer findes; skjul Copy ved 0 pas | S | | R5:UX-003 lukket |
| R7:UX-011 [LUKKET 2026-10-31 — ea9afb21] | delvist sandt (del 1-2; del 3 falsk) | `ExerciseLibraryScreen.kt:227-238,535` | Add til bund-CTA; "Filtered by" | S | R8:UX-010 (del 1) | R5:UX-021 |
| R8:LOGIC-001 [LUKKET 2026-10-31 — 2eecbfb8] | sandt nu | `ProgressScreen.kt:158` → `RelativeStrength.kt:168` | = R7:LOGIC-013 del 1 | S | R7:LOGIC-013 | |
| R8:LOGIC-002 | ejerkonflikt #14/#47/#76 | `ActualRepPrCalculator.kt:15-18` | ingen | – | | R6:LOGIC-008a afvist |
| R8:LOGIC-003 [LUKKET 2026-10-31 — 2eecbfb8] | sandt nu | `ExerciseDetail.kt:50` ← `AnalyticsDao.kt:466` | = R7:LOGIC-014 del 1 | S | R7:LOGIC-014 | |
| R8:LOGIC-004 | ejerkonflikt #98 | `AnalyticsViewModel.kt:166-175` | ingen | – | | K4-01 (#98) |
| R8:LOGIC-005 [LUKKET 2026-10-31 — 2eecbfb8] | sandt nu | `ProgressScreen.kt:707,729` → `RelativeStrength.kt:60,106-114` | = R7:LOGIC-013 del 2 | S | R7:LOGIC-013 | |
| R8:LOGIC-008 [LUKKET 2026-10-31 — 2eecbfb8] | sandt nu | `ExerciseLibraryList.kt:283-294` ← `ExerciseLibraryViewModel.kt:314,335-343` | = R7:LOGIC-010 | S | R7:LOGIC-010 | |
| R8:LOGIC-014 [LUKKET 2026-10-31 — 2eecbfb8] | sandt nu | `EditExerciseViewModel.kt:232-279`, `EditExerciseScreen.kt:169-182,281` | duplikattjek (name,equipment,brand); "Update existing"; kræv isDirty | M | R7:LOGIC-011 | R5:LOGIC-028 |
| R8:LOGIC-015 [LUKKET 2026-10-31 — 2eecbfb8 + f6bea9ea] | sandt nu | `EditExerciseScreen.kt:119-130`, `ExerciseLibraryViewModel.kt:232` | naviger straks tilbage ved slet; consumeError; ryd _selectedIds | S | K3:BUG-10 | R5:LOGIC-009/032, R6:UX-005a |
| R8:LOGIC-019 | ejerkonflikt #86g | `AnalyticsViewModel.kt:346-348` | ingen | – | | #86g |
| R8:LOGIC-020 [LUKKET 2026-10-31 — 2eecbfb8] | sandt nu | `AnalyticsViewModel.kt:501,618-623` | nulstil/combine periodeflows før isLoading=false | M | | |
| R8:UX-009 [LUKKET 2026-10-31 — 0776ff0b] | sandt nu | `LogBodyweightSheet.kt:145-151,185-189` | numerisk indtastning + DatePicker | M | | R5:A11Y-011 |
| R8:UX-010 [LUKKET 2026-10-31 — ea9afb21] | sandt nu | `ExerciseLibraryScreen.kt:227-238,325-347` | skjul FAB i batch; bundbar "Add N" | S | R7:UX-011 | R6:UI-012e |
