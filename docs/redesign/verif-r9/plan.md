# verif-r9 — plan (skill `planlaegning`, 2026-11-02)

Grundlag: domme i `A.md`…`DE.md`, afgørelser `README.md`, `owner_decisions.md` #123–#128. Model: builder/reviewer `#high` (#123). Ingen fil > 1.000 linjer uden for seed-data (`find app/src/main -name '*.kt' | xargs wc -l`, 2026-11-02), så ingen opdelingsspor først.

## Status

| Område | Status | fil:linje | Kilde |
|---|---|---|---|
| Testtal | 2837 tests, 0 fejl, goldens 349/349 | `docs/baseline.md` §1/§3 | port 2026-11-02 efter bølge 3b |
| Bølge 1–3b | Lukket (123 af 124 fund + 7 kandidater; kun UI-007 `[UMÅLT]`) | `A.md`, `B1.md`, `B2.md`, `C.md`, `DE.md` | merges `2eeebbec`…`c2d8a733` |
| Bølge 3b | Lukket (8 spor flettet, #128/#129) | `owner_decisions.md` #128/#129 | merges `599809b0`…`c2d8a733` |

## Bølge 1 — P1 (fire spor, disjunkte filer) [LUKKET 2026-11-02 — merges `2eeebbec` `bd59ff42` `603c93a8` `86632f5f`; 2553 tests 0 fejl; 8 goldens optaget (`golden-manifest-2026-11-02-r9b1.json`)]

| Spor | Fund | Skill | Filer (ejet) | Accept |
|---|---|---|---|---|
| `p1-log-input` | LOGIC-001, LOGIC-002 | `ui-builder` | `log/WorkoutSessionInput.kt`, `log/WorkoutCalendarScreen.kt`, `log/WorkoutSessionScreen.kt`, `WorkoutSessionViewModelTest.kt`, ny back-test | VM-test "cellskift committer tastet værdi" rød uden rettelsen; Robolectric-test: Back lukker numpad → udvidet kort → slås fra |
| `p1-closest` | LOGIC-003 | `domain-builder` | `domain/AnalyticsCalculator.kt`, `AnalyticsCalculatorTest.kt` | test −2/−10 → −2 for både pas- og blokdelta; rød med `POSITIVE_INFINITY`/`<` |
| `p1-advance` | UX-001 (kortets placering) | `ui-builder` | `log/PostSessionFlashScreen.kt` | ved `isLastSessionInWeek` står Periodization-kortet før `NextSessionCard` |
| `p1-timer-contrast` | A11Y-001 | `ui-builder` | `nav/ScaffoldBars.kt` | timerknapper `primaryContainer`/`onPrimaryContainer` uden egen kant (målt 8,88/10,28:1) |

## Bølge 2 — P2/P3 pr. filgruppe (17 spor, disjunkte filer) [LUKKET 2026-11-02 — merges `ccaee1dc`…`a2dedd9a`; 2735 tests 0 fejl; 280 goldens (#126, `golden-manifest-2026-11-02-r9b2.json`); mutation 3/5 røde]

17 spor (`w2-progress`, `w2-ai-export`, `w2-library`, `w2-postsession`, `w2-builder`, `w2-program-list`, `w2-cockpit`, `w2-today-calendar`, `w2-today-input`, `w2-exercise-card`, `w2-shell`, `w2-design-system`, `w2-date-colors`, `w2-domain`, `w2-sheets`, `w2-settings`, `w2-tests`) lukket i `A.md`…`DE.md`.

## Bølge 3 — rester og tværgående fund (11 spor, disjunkte filer) [LUKKET 2026-11-02 — merges `ca22ea4e`…`e7876eb3`; 2821 tests 0 fejl; 159 goldens optaget (`golden-manifest-2026-11-02-r9b3.json`, #28/#71); mutation 5/5 røde (`VolumeCockpitViewModelTest`, `ProgressRowRulesTest`, `WorkoutSessionViewModelTest`, `ProgramBuilderViewModelTest`, `DefaultWorkoutPageLoaderTest`/`ComputeToggleMutationTest`)]

11 spor (`w3-shell`, `w3-calendar`, `w3-gridcard`, `w3-postsession`, `w3-library`, `w3-builder`, `w3-cockpit`, `w3-components`, `w3-progress-ai`, `w3-data`, `w3-tests`) lukket i `A.md`…`DE.md`; KANDIDAT-rester i `kandidater-b3.md`.

## Bølge 3b — afslutning af sidste DELVIS-fund og ejerbeslutninger (#128/#129) (8 spor, disjunkte filer) [LUKKET 2026-11-02 — merges `599809b0`…`c2d8a733`; 2837 tests 0 fejl; 111 goldens optaget (`golden-manifest-2026-11-02-r9b3b.json`, #28/#71/#128/#129); mutation 5/5 røde]

| Spor | Fund | Skill | Ejede filer (Artefakt) | Accept & Risiko |
|---|---|---|---|---|
| `w3b-theme-design` | DS-010, DS-017 (#128.3), DS-002, DS-003, DS-018 (chip-skelet) | `ui-builder` | `ui/theme/Theme.kt`, `DESIGN.md`, `ui/components/GroupedCardItem.kt`, `ui/components/Skeleton.kt`, `ui/components/ChipColors.kt`, `ui/components/IndustrialStepper.kt`, `ui/components/IronLogRows.kt`, `create/ProgramBuilderDayTabs.kt` | `surfaceVariant` = `#DEE3EA` (lys) / `#262B33` (mørk) i `Theme.kt:107,147` + `DESIGN.md:26,65,230`; `Skeleton.kt:291-298` bruger `PillShape`; `ProgramBuilderDayTabs.kt:467` bruger `ChipCornerRadius`; `RowInstruction` (`IronLogRows.kt:363`) bruger `onSurfaceVariant`; `checkDesignSync` grøn. |
| `w3b-detail-library` | LOGIC-019 (#128.4), UX-022 (#128.4) | `ui-builder` | `analytics/ExerciseDetailSheet.kt`, `exercises/library/ExerciseLibraryScreen.kt`, `analytics/ExerciseDetailRelativeSeriesTest.kt`, `exercises/library/ExerciseLibrarySemanticsTest.kt` | `ExerciseDetailSheet.kt:122-133` bruger `E1rmTrendCalculator.of(...)` til delta/flat (samme tal som `KeyLiftE1rmTrend`); headeren viser `"Edit exercise"`-handling når `onEditExercise != null` og `ExerciseLibraryScreen.kt:572` videresender den til editoren. Mutation af delta i arket giver rød test. |
| `w3b-finish-targets` | LOGIC-011, LOGIC-014 (#128.2), UX-012 (oprydning) | `domain-builder` | `log/WorkoutSessionState.kt`, `log/WorkoutSessionFinish.kt`, `log/WorkoutSessionWorkout.kt`, `log/PostSessionFlashScreen.kt`, `log/PostSessionFlashComponents.kt`, slet `log/SessionMetricsStepScreen.kt`, `log/WorkoutSessionFinishFailureStreakTest.kt` | `NextSessionTargetUi` bærer `HoldReason`; `PostSessionFlashComponents.kt:124-146` viser konkret hold-årsag (`"2 of 3 sets"`, `"reps short"`, `"RPE above target"`, `"below target weight"`); `exitEditCompletedSession` genberegner `nextSessionTarget*` for det redigerede pas; død `askMetricsFirst` + `SessionMetricsStepScreen.kt` slettet (`grep askMetricsFirst` = 0). |
| `w3b-delete-volume` | LOGIC-013 (#128.1), LOGIC-017 (rest i volumen) | `domain-builder` | `data/repository/LoggingRepository.kt`, `data/local/WorkoutDao.kt`, `domain/volume/PlannedVolumeCalculator.kt`, `data/repository/LoggingRepositoryTest.kt`, `domain/volume/PlannedVolumeCalculatorTest.kt` | Ved sletning af et afsluttet pas (`LoggingRepository.kt:579`) genberegnes `ExerciseSlot.nextSessionTarget*` fra forrige afsluttede pas for øvelsen (eller nulstilles til `null` hvis intet findes); `PlannedVolumeCalculator.kt` (`Gate2Port`) bruger `ProgressionEngine.prescribedTopRpe` så legacy top-RPE 6,5 med back-offs tæller med. Mutation rød i begge testklasser. |
| `w3b-shell-discard` | UX-010 (#126.2), DS-006, LOGIC-014 (fjern advarsel) | `ui-builder` | `nav/IronLogScaffold.kt`, `log/WorkoutCalendarScreen.kt`, `log/WorkoutCalendarContent.kt`, `log/WorkoutCalendarComponents.kt`, `create/TrainingProgramListScreen.kt`, `create/ProgramBuilderScreen.kt` | Topbarens `⋮`-menu på ufærdig dag har `"Discard workout"` med bekræftelse, og `IronLogScaffold.kt:277` nævner ikke længere at næste mål ikke genberegnes; snackbar-varighed ensrettet (`Short` = 4 s / Undo = 5 s via fælles konstant) på tværs af Log, Builder og Library. |
| `w3b-test-fixtures` | UX-007 (rest), LOGIC-025 (rest) | `testing` | `screenshots/NumpadFitTest.kt`, `screenshots/DesignSystemScreenshotTest.kt`, `ui/components/CustomNumpadTest.kt`, `screenshots/coverage/LogStatesScreenshotTest.kt` | `NumpadFitTest.kt:222-241` bruger `numpadConfigFor`; `DesignSystemScreenshotTest.kt:310` og `CustomNumpadTest.kt:157-159` bruger `"Over 2× last session — check"` og `58`/`72` dp bar-højder; `LogStatesScreenshotTest.kt:441-442` bruger `logTopBarHeader`. |

## Fravalg

- UX-029 (#35.1), LOGIC-005's skalering (#77), UX-020's femte række (#97), UX-023's LazyRow (#111), UX-036 "Keep for next time": bygges ikke (#124, `B2.md`).
- UI-007 og dialoger kant til kant: telefonmåling først (`README.md` §Ikke afgjort).
