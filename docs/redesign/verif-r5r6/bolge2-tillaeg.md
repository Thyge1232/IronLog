# Bølge 2 — tillæg fra bølge 1 (2026-10-29)

Rækker, som bølge 1-builders eller reviewere sendte videre. De gælder sammen med sporets `b2`-rækker i `fundregister.md`. Format: `Spor | hvad | filer`.

| Spor | Hvad | Filer |
|---|---|---|
| S01B | `isNewPr` (S06) i stedet for `currentBest > historicalBest` | `WorkoutSetUpdates.kt:~75` |
| S01B | LOGIC-022 sideindlæsning: dag med kun vejning giver "Workout is empty"/`Conflict` ved oprettelse | `LoggingRepository.getWorkoutByDate`, `WorkoutPageLoader.kt`, `createSessionFromTemplate` |
| S01B | IL-132: `finishWorkout`/survey-gem melder succes/fejl tilbage (så arket kan lukke først ved succes) | `WorkoutSessionFinish.kt` |
| S01B | `saveSurveyOnly` gemmer en ryddet værdi som tom (ikke `?: stored`) | `WorkoutSessionFinish.kt:~494-497` |
| S02 b2 | "All sets logged · Finish workout" fra `WorkoutPageState.allSetsLogged`; kalenderens `LaunchedEffect` (`:435-444`) uden auto-finish | `WorkoutCalendarScreen.kt` |
| S02 b2 | UX-011 kald: `nextLabel = numpadNextLabel(input.type)`, `doneLabel = "Close"` | `WorkoutCalendarScreen.kt:~793` |
| S02 b2 | IL-133: `savedExerciseName`/`onConsumeSavedExercise` på `WorkoutCalendarScreen`; nav-entry sender dem (nav-linjen tages af S11 i bølge 3) | `WorkoutCalendarScreen.kt` |
| S02 b2 | Partial for alle dage: felt i `DayLabel` fra `AnalyticsRepository.getDayTypesInRange` (S06-fil, kun dette felt) + `DateStrip` | `DateStrip.kt`, `AnalyticsRepository.kt`, `DayLabel` |
| S02 b2 | Snackbar-forbruger for `swapUndoEvent` → `undoSwap(payload)` | `WorkoutCalendarScreen.kt` |
| S03 b2 | `ExerciseNotesSheet(today = …)` fra `TimeSource` | `ExerciseGridCard.kt:~196` |
| S03 b2 | Multi-select i vælgeren: kun ét mærke (`showTrailingCheck`-parameter på `IronLogSelectableRow`) | `C/IronLogBottomSheet.kt`, `QuickExercisePickerSheet.kt` (+ ubrugte imports) |
| S04B b2 | Snackbar for `weekAdvancedEvent` → `undoAdvanceWeek(payload)`; `isNewPr` (S06); døde `sessionHeadline(0)`, `sessionBadge(0)`, `SegmentedGridRow.selectedNote` slettes | `PostSessionFlashScreen.kt`, `PostSessionCopy*`, `SegmentedGridRow` |
| S04B b2 | IL-132: arket lukker først ved gemt (bruger S01B's tilbagemelding) | `PostSessionFlashScreen.kt` |
| S05 b2 | Test af `WorkoutTimerService` (swipe/lydfokus stopper ikke timeren) via Robolectric `ServiceController` | ny test |
| S06 b2 | Ét RPE-bånd: `RpeAdherenceCalculator.kt:37` (`< 0.001f`) → `AnalyticsCalculator.RPE_ON_PLAN_BAND` | `RpeAdherenceCalculator.kt` |
| S07 b2 | Øvelsesarket: næste mål = slot på næste dag i rotationen (ikke første); `isNewPr` (S06) | `ExerciseDetail.kt`, `AnalyticsViewModel.kt` |
| S08B b2 | AI-undo serialiseres til `aiImportUndoJson` (S06 prefs); vælgere viser `brandDisplayName` | `AiExportViewModel.kt`, `AiExportExercisePickerSheet.kt` |
| S09 b2 | `getNextSessionRpeForSlot` + `ProgramBuilderActions.onFetchNextSessionRpe` (IL-138); `activateProgram()` til "Make active" (UX-017) | `ProgramBuilderViewModel.kt`, `ProgramBuilderModel.kt` |
| S10A b2 | Skærmen sender `onFetchNextSessionRpe`; "Untitled program" som placeholder; "Make active"-knap i headeren; `ExerciseNotesSheet(today)` | `ProgramBuilderScreen.kt`, `ProgramBuilderHeader.kt`, `ProgramBuilderExerciseCard.kt:~287` |
| S10B b2 | Vælgeren bruger `PICKER_PRESETS`/`CUSTOM_SHORTCUT_PRESETS`/`pickerChoice()` (S09) | `ProgramBuilderSheets.kt` |
| S11 b2 (bølge 3) | "Make active"-lambda i nav aktiverer (`TrainingProgramNavHost.kt:~110`) | `TrainingProgramNavHost.kt` |
| S13B | Slet i biblioteket via `getExerciseUsageCount`/`softDeleteExercise`/`restoreExercise` + `deleteDialogBody` (S14); `idsBeforeCreate` ryddes ved annulleret oprettelse; `stateDescription` for delvist valgt gruppe | `ExerciseLibraryViewmodel.kt`, `ExerciseLibraryList.kt`, `ExerciseLibraryScreen.kt` |
| S14 b2 | KANDIDAT (data): gem i editoren overskriver `exercises.notes` med null via REPLACE — verificér; bevar noter | `EditExerciseViewModel.kt`, `ExerciseRepository.kt` |
| S19 (vindue) | IL-60/134 migration 41→42 | se `fundregister.md` H6 |
| S20 (bølge 3) | R5:DS-002 én rod-header + Settings samme sted (alle `(del)`-rækker med DS-002) | `CompactIndustrialTopBar.kt`, `IronLogScreenHeader.kt`, de fem fane-skærme |
| S21 (bølge 3, efter S03 b2) | R5:DS-008 én formatter for mål/plan-tekster (rører AI-eksport; læs en genereret rapport) + `AdjustTarget.dayName` | `WorkoutPageBuilders.kt`, `ExerciseGridCard.kt` (efter S03 b2), `AiExportDataLoader.kt`, `AiPatchDomain.kt` |
| S18 (Orkestratoren) | `DESIGN.md:270` "PillShape kun periode-/dagvælger" er uaktuel (S15B) | `DESIGN.md` |

Lukket i bølge 1 uden byg: R6:UI-007a (#86d), R5:UI-012 farvedel (#30), R5:UI-003 (var allerede ikke-trykbar).

## Bølgefordeling (disjunkte filer)

| Bølge | Spor |
|---|---|
| vindue | S19 |
| 2 | S01B, S02 b2, S03 b2, S04B b2, S05 b2, S06 b2, S07 b2, S08B b2, S09 b2, S10A b2, S10B b2, S12 b2, S13B, S14 b2 |
| 3 | S02 b3, S04B b3 (efter S01B), S11 b2 (nav: IL-133-linjen, "Make active", LOGIC-017 del), S20 (DS-002 inkl. alle `(del)`-rækker med DS-002), S21 |
| sidst | S18 (Orkestratoren: DESIGN.md, canvas) |

DS-002-`(del)`-rækker i S07 b2, S11 b2, S13B og S16 b2 bygges af S20, ikke af de spor.
