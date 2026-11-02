# verif-r9 bølge 2 — KANDIDAT-rester (kilde for bølge 3/3b)

## w2-ai-export (builder)
| ID | rettet | test | KANDIDAT |
## w2-builder (builder)
  - LOGIC-017 | rettet `CustomProgressionBottomSheet.kt:72-102,276,369` | `CustomProgressionRulesTest:23`, `CustomShortcutChipsTest:86` | KANDIDAT: LOGIC-017 kræver `domain/ProgressionEngine.kt` for strategier, der aldrig åbnes i Custom
## w2-cockpit (builder)
  - `LOGIC-015 | KANDIDAT: kræver VolumeCockpitViewModel.kt (restDaysInList i CockpitState) | — | KANDIDAT`
## w2-date-colors (builder)
  - `DS-007` | rettet `DateStrip.kt:215,266,279,315` (`navigationBlue` på "Today"; `outline`-halvcirkel; 6 dp `outlineVariant`-prik; færdig dag = `tertiary`-bølge) | test `date-strip-markers-light/dark` + `k1-datestrip-*` ([UMÅLT] goldens) | KANDIDAT: DS-007 kræver `nav/ScaffoldBars.kt:226`, `ui/components/IndustrialStepper.kt:97`, `ui/components/IronLogSheetHeader.kt:56` og `DESIGN.md` regel 8 (w2-design-system)
  - `DS-015` | rettet `SetStatusShape.kt:68,102,105` (én delt 9-lappet bølge + morph) og `DateStrip.kt:325` (bruger den) | test `date-strip-markers-*` + `k1-datestrip-*` | KANDIDAT: DS-015 kræver `ExerciseGridCard.kt:750-765,785-796` (PR's 12 lapper)
## w2-design-system (builder)
| ID | Rettet | Test | KANDIDAT |
- **Løsning:** 15 commits, `23678b05..ae02b059`; 9 ejede produktions-/doc-filer + 8 testfiler. Kommentar-sanering: 0 blokke > 3 linjer i alle 16 ændrede `.kt` (`detect_antipatterns.py` → `[OK] 0`). Fravalg: skærmernes lokale `segmentShape`/`SnackbarHost`/steppere er ikke rørt (uden for ejerskab, se KANDIDAT).
## w2-domain (builder)
  - `LOGIC-011` | rettet `domain/ProgressionEngine.kt:99` (`HoldReason`/`SessionEvaluation`, `evaluateSessionWithReason`; `:135` returnerer grunden) | test: `ProgressionEngineTest` +8 (`RPE_MISSING`, `SETS_SHORT`, `REPS_SHORT`, `EFFORT_OVER`, `UNDER_PRESCRIBED`, `NO_GOVERNING_SET`, "HOLD ⇒ grund", verdict-lighed) | **KANDIDAT: LOGIC-011 kræver `ui/screens/training/log/PostSessionFlashComponents.kt`** (vis "Held — RPE 8.5 vs 8" / "2 of 3 sets")
  - `LOGIC-013` | intet bygget | — | **KANDIDAT: LOGIC-013 kræver `data/local/WorkoutDao.kt` + `data/local/ProgramDao.kt`/migration**: `LoggingRepository.deleteWorkoutCascade(:579)` kan ikke finde passets `dayId` (ingen `getWorkoutById` i DAO'en), og kun `exercise_slots.previousTargetWeight` (én generation) findes — en korrekt tilbagerulning kræver et snapshot pr. pas (fx `previousTargetReps` + slot-id pr. pas); en gættet tilbagerulning ville rulle et HOLD-pas forkert
  - `LOGIC-024` | rettet `log/WorkoutPageBuilders.kt:102,113` (`setRoleLabel(…, topWeightKg)` → "set 2 · 85% of 100 kg"; uden kg uændret) | test: `SetRoleLabelTest` +3 | **KANDIDAT: LOGIC-024 kræver `log/ExerciseGridCard.kt:632`** (send topsættets vægt)
  - `UI-005` | rettet `ui/components/Formatters.kt:25` (`formatSetSummary`), `:63` (`lastPerformanceLabel` → "Last: 100 kg × 5"), `log/WorkoutPageBuilders.kt:53` (`formatSetTarget` bygger på den) | test: `FormattersTest` +2, `LastPerformanceLabelTest` 4 opdateret | **KANDIDAT: UI-005 kræver `log/ExerciseGridCard.kt:196,675-683` + `log/QuickExercisePickerSheet.kt:428-436`** (kortets "Last 100×5" og de to brand-regler)
## w2-exercise-card (builder)
  - `A11Y-010 | rettet WorkoutSetRowComponents.kt:519-527 (1 dp CardBorder på åbne celler) | golden workout-set-row-* | KANDIDAT: A11Y-010 kræver CustomNumpad.kt (samme flade på tasten)`
## w2-library (builder)
| ID | Rettet | Test | KANDIDAT |
## w2-postsession (builder)
  - *Fravalg:* UX-012 bygges ikke — kræver `WorkoutCalendarScreen.kt:539` og sletning i `SessionMetricsStepScreen.kt` (briefens KANDIDAT-regel).
  - `UX-012 | KANDIDAT: kræver WorkoutCalendarScreen.kt:539 | — | ja`
## w2-program-list (builder)
  - `UX-040 | rettet TrainingProgramListScreen.kt:506 | ProgramListScreenshotTest."the active card has no Continue button duplicating the bottom nav" | KANDIDAT: fjern `onStartWorkout`-parameteren kræver `screenshots/coverage/ProgramStatesScreenshotTest.kt` (ikke ejet)`
## w2-progress (builder)
  - `LOGIC-020` | rettet `ExerciseDetailSheet.kt:42,82,180` + `ProgressScreen.kt:347` (rækkens `relativeTrend.series`) | `ExerciseDetailRelativeSeriesTest` (4), `the exercise detail sheet plots the row's xBW days` | `KANDIDAT: LOGIC-020 arket for øvelser uden for key lifts har ingen rækkeserie og deler stadig med seneste vejning — kræver ExerciseDetail.kt`
  - `A11Y-007` | rettet `ProgressScreen.kt:505-558` (`selectableGroup` + `Role.RadioButton` + `minimumInteractiveComponentSize()`) og `:655-666` (link = 48 dp `Role.Button`) | `kg and xBW are selectable segments with 48 dp targets`, `xBW segment reports the selected relative mode`, `relative row with sets but no weigh-in asks for a weigh-in` (48 dp) | `KANDIDAT: DS-004 fælles segmenteret kontrol kræver ui/components`
  - `UI-013` | rettet `ProgressScreen.kt:168-191` (linje under topbaren, rækken fjernet) | `progress refresh keeps data and shows indicator` (+ "Refreshing" væk) | `KANDIDAT: M3-linjen er 4 dp, ikke 2 dp som review9; samme standard som AiExportScreen.kt:304`
## w2-sheets (builder)
ID | rettet fil:linje | test | KANDIDAT
  - **UX-034** | `PostWorkoutSurveySheet.kt:207,220,233` alle tre skalaer slutter med samme `↑`; stress hedder nu "Low stress"/"High stress ↑". Commit `c873db09`. | `PostWorkoutSurveySheetTest.every scale marks its direction at the high end` + opdateret `selecting ten…`. | `KANDIDAT: "RPE" → "Effort" i opsummeringen kræver PostSessionFlashComponents.kt:500`
  - **UX-035** | `CopyHistoryBottomSheet.kt:151-214` ét tryk kopierer; rækken viser altid `n exercises · min · kg`, udfoldning/chevron væk, `ContentCopy` markerer handlingen. Commit `0c90ce07`. | `CopyHistorySheetTest.one tap on a session hands the date to the copy action`; `CopyHistoryScreenshotTest` opdateret. | `KANDIDAT: øvelsesnavne kræver LoggingRepository.kt/WorkoutDao.kt (SessionStats har kun exerciseCount); "15"-grænsen kræver WorkoutSessionFinish.kt:73`
  - **UX-036** | `ExerciseNotesSheet.kt:299,327` "Copy to note" lægger noten oveni (trimmet, linjeskift) i stedet for at overskrive. Commit `659c24ad`. | Ny `ExerciseNotesSheetTest` (3 test). | `KANDIDAT: "Keep for next time" kræver ExerciseGridCard.kt:232 + ProgramBuilderExerciseCard.kt:315 (slot-skrivning)`
## w2-shell (builder)
  - `UX-003` | `IronLogScaffold.kt:384` + `:547` + `ScaffoldBars.kt:270` — hvilebar og afslut-bar deler én fast 80 dp-bundplads med crossfade i samme højde (ingen `AnimatedVisibility` på højden); afslut-baren vises stadig først efter første sæt (#92e). | `WorkoutBottomSlotTest` (begge indhold = 80 dp), `ShellChromeRulesTest.den faste bundplads…` | `KANDIDAT: UX-003 numpad-over-slot kræver log/WorkoutCalendarScreen.kt`
  - `UX-011` | `IronLogScaffold.kt:327` + `:471` + `:507` — app-topbar og bundnav skjules ved `isSessionFinished`. | `ShellChromeRulesTest.bundnav og topbar skjules…` | `KANDIDAT: UX-011 kræver log/PostSessionFlashScreen.kt` (fjern rapportens topbar, flyt Export CSV til footeren)
## w2-tests (builder)
  - UX-007 | rettet `app/src/test/java/com/example/mymenuapp/screenshots/NumpadFitTest.kt:141-266,269-320` | `assertNumpadClearsThirdSet`/`assertNumpadInsideContent` (rød hvis barerne stables under pad’en) | KANDIDAT: kræver `nav/IronLogScaffold.kt`, `log/WorkoutCalendarContent.kt` (`numpadConfigFor`), `screenshots/DesignSystemScreenshotTest.kt`, `nav/ShellBarsScreenshotTest.kt` (nav-topbar “Hypertrophy · W3”)
  - DS-014 | rettet `LogStatesScreenshotTest.kt:222`, `nav/FinishBarTextTest.kt:9`, `nav/FinishBarVisibilityTest.kt:8` | `FinishBarVisibilityTest` (bar skjult ved 0 sæt/numpad) | KANDIDAT: kræver `ui/theme/Theme.kt`, `nav/ScaffoldBars.kt`, `nav/ShellBarsScreenshotTest.kt:148-156`
## w2-today-calendar (builder)
| LOGIC-008 | ikke bygget: undertitel/dato ejes af nav | — | `KANDIDAT: LOGIC-008 kræver app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt` |
## w2-today-input (builder)
  - `LOGIC-007 | rettet WorkoutSessionViewModel.kt:293-296,379 | test WorkoutSessionPageTest.kt:730 | KANDIDAT: nav/ScaffoldTimerViewModel.kt:38-42 + nav/ScaffoldBars.kt:257-263 ('Rest 2:00 from now')` — preset starter kun nedtællingen; `restTimerDuration`/prefs røres ikke, standarden bliver i Settings. `51a20dc1`+`e7449a78`.
  - `K-DE-1 | rettet WorkoutSessionLogic.kt:29-39,135 + WorkoutSessionSets.kt:376-380 + WorkoutSetUpdates.kt:77 | test ComputeToggleMutationTest.kt:595 | KANDIDAT: WorkoutPageLoader.kt:156-159 (fjerde forekomst, ikke ejet)` — én `sessionBestE1Rm` (dagens tungeste som reference, `HardSetConstants.isWarmup` på alle tre PR-steder). `742046af`+`2f49c0b8`.
  - `KANDIDAT (implementation_log §2) | rettet WorkoutSessionInput.kt:261-265 | test WorkoutSessionViewModelTest.kt:289 | —` — gen-tap på samme felt beholder `currentValue`; commit ved celleskift fra bølge 1 står urørt. `1b8adfce`+`44afd9b9`.
  - `LOGIC-014 | — | — | KANDIDAT: kræver nav/IronLogScaffold.kt:216,316 (Done editing + dialog) og WorkoutSessionFinish.kt (RD-R2-frossen genberegning)`.
  - `LOGIC-025 | — | — | KANDIDAT: kræver WorkoutCalendarMessages.kt:8 (teksten 'Over 2× last session') eller WorkoutDao/WorkoutPageLoader (altid-bedste vægt; `history` er kun seneste pas)`.
## ai-export-sheets (reviewer)
KANDIDAT: UX-035 kræver `LoggingRepository.kt:33` (`SessionStats` har intet øvelsesnavn) + `WorkoutSessionFinish.kt:73` (15-loftet vises intetsteds).
KANDIDAT: UX-036 kræver `WorkoutSessionWorkout.kt:58-66`/`LoggingRepository.kt:529` (note gemmes pr. pas, ikke pr. øvelse).
KANDIDAT: UX-034 kræver `PostSessionFlashComponents.kt:500` ("Effort 10" i opsummeringen).
## builder (reviewer)
KANDIDAT: `ProgressionPresetTag.kt:23-30` ikke-klikbar gren uden forbrugere (præeksisterende død kode). · `ProgramBuilderVolumeCard.kt:102` `Icons.Default.ChevronRight` mod `icons-lucide` i resten af appen (præeksisterende). · `CustomProgressionBottomSheet.kt:82` `customRpePresets(0)`-grenen er uopnåelig, fordi arket altid har ≥1 back-off (`:410-412`).
## cockpit-settings (reviewer)
Tjek 1: `LOGIC-015` findes ikke i diffen (9 commits, ingen omnævnt) og er ikke meldt `KANDIDAT`; `CockpitState` (`VolumeCockpitViewModel.kt:185-200`) har ikke `restDaysInList`, så stepperen kan ikke gøres skrivebeskyttet i de ejede filer.
KANDIDAT: `LOGIC-015` kræver `ui/screens/training/volume/VolumeCockpitViewModel.kt` (eksponér `restDaysInList`; derefter read-only + "Edit in Program Builder" i `VolumeCockpitScreen.kt:642-745`).
KANDIDAT: `DS-018` resten — `ProgressScreen.kt:266-286` chip-pladsholdere som rektangler (uden for ejerlisten); cockpittets skelet er nu bygget af `ledgerTileShape`, `CyclePlan`-søjler og skærmens kort.
## design-system (reviewer)
KANDIDAT: `FlowChipGroup.kt:41` og `EditExerciseScreen.kt:627` mangler `multiSelect = true` (flervalgschips mister fluebenet); `Theme.kt:107,147` surfaceVariant = surfaceContainer (DS-010/DS-017); `IronLogScaffold.kt:456` Today-hoved er stadig 18 sp (DS-001).
KANDIDAT: `MuscleTargetEditorSheet.kt:329,406` bygger egen stepper (DS-011); 6 rå `SnackbarHost` + 7 × `SnackbarDuration.Short` (DS-006); `ProgressScreenComponents.kt:352` CoachCta er stadig primary (DS-005).
KANDIDAT: 29 filer uden for ejerlisten importerer Material-glyffer (DS-002); 7 skærmfiler har rå 14/20/24/6-radier (DS-003); `ExerciseNotesSheet.kt:260` fliser (DS-017).
| DS-001 | rettet i komponent + KANDIDAT | `IronLogScreenHeader.kt:36-108` (compact, 56 dp, 8 dp start, Lucide-chevron 22 dp), `IronLogScreenHeaderTest.kt:73-116`; kaldesteder uden for ejerliste |
| DS-002 | rettet i 7 ejede komponenter + KANDIDAT | `LucideIconAdoptionTest.kt:26-38`; 29 filer + `tools/`-regel mangler |
| DS-003 | rettet i `Theme.kt` + KANDIDAT | `Theme.kt:290-313`, `ShapeTokenUsageTest.kt:27-55`; 7 skærmfiler |
| DS-004 | rettet + KANDIDAT | `ChipColors.kt:65-67,76-79,116,182`, `IronLogChipShapeTest.kt`; `FlowChipGroup.kt:41`, `EditExerciseScreen.kt:627` |
| DS-005 | kun doc/kommentar (per brief) + KANDIDAT | `IronLogButtons.kt:68-70`, `DESIGN.md:325`; `ProgressScreenComponents.kt:352` |
| DS-006 | ikke rettet (KANDIDAT) | 6 rå `SnackbarHost`, 7 × `Short` |
| DS-010 | ikke rettet (KANDIDAT) | `Theme.kt:107,147`; `QuickExercisePickerSheet.kt:143`, `ProgramBuilderVolumeCard.kt:58` |
| DS-011 | kun doc/kommentar + KANDIDAT | `IndustrialStepper.kt:65`, `DESIGN.md:326`; `MuscleTargetEditorSheet.kt:329,406` |
| DS-017 | ikke rettet (KANDIDAT) | `ExerciseNotesSheet.kt:260` |
**Risici 1-3:** hvert ID er rettet i ejet fil eller udpeget som KANDIDAT med fil uden for ejerlisten — undtagelsen er DS-010/DS-017, hvor `surfaceVariant`-varianten lå i `Theme.kt` og blev valgt fra (global visuel beslutning). Reglerne har tal-tests (56 dp, fem radier, 1,51:1, 13 sp, midtstilling ±1 dp); eneste slettede assert er `CardShape` 20 dp, erstattet af `GroupShape` + ny 16 dp-assert. Ingen ophævelse af #35.1/#64/#66/#76/#77/#96/#97/#111, og bølge 1 står: timerknapperne er `IronLogTertiaryButton` med `primaryContainer`-fyld (`ScaffoldBars.kt:321-333`), så DESIGN.md's nye navn er korrekt. Bemærk: DS-004 fjerner fluebenet på enkeltvalgschips, som arkiveret #22 lovede — det er præcis review9's anbefaling.
## library-date-colors (reviewer)
KANDIDAT: DS-015 PR-form kræver `ExerciseGridCard.kt:750-796` (uden for ejerlisten).
KANDIDAT: DS-007 aflæsning/labels/DESIGN.md regel 8 kræver `nav/ScaffoldBars.kt:224`, `ui/components/IndustrialStepper.kt:97`, `ui/components/IronLogSheetHeader.kt:56`, `DESIGN.md:290`.
KANDIDAT: UI-011 `supportingText` kræver `ui/components/IronLogTextField.kt` (ingen slot i dag).
## postsession (reviewer)
| UX-012 | KANDIDAT | kræver `WorkoutCalendarScreen.kt:539` (`askMetricsFirst = true`) + sletning i `SessionMetricsStepScreen.kt`; trinnet står stadig `PostSessionFlashScreen.kt:152-168` |
KANDIDAT: LOGIC-029 (delvis) `PostSessionFlashScreen.kt:392` — et afbrudt pas med >5 % fald viser både "shorter session" (`:287`) og "Lower volume expected"; noten bør kræve samme ratio som fodnoten (≥ 0,5). · UX-016 (rest) `:536` vs `:583` — samme enhed hedder "week" i kortets første linje og "rotation" i chippen; tværgående ordvalg (programliste, cockpit) ligger uden for grenen.
## program-list-exercise-card (reviewer)
KANDIDAT: A11Y-010 kræver `CustomNumpad.kt:101,313-314` (tastfladen deler `surfaceContainerHighest`; kun cellen er ejet her).
## progress (reviewer)
KANDIDAT: LOGIC-006 — etiketten kan afkortes ved 1,3× (`ProgressScreen.kt:597,601`); afgøres af golden, ikke af kode.
## shell (reviewer)
KANDIDAT: UX-011 kræver `PostSessionFlashScreen.kt:204-224` (fjern rapportens egen topbar, flyt "Export CSV" til footeren).
KANDIDAT: UI-002 `IronLogScaffold.kt:845` — `NavLabelSlotBudget = 40.dp` er et skøn, ikke målt `[UMÅLT]`; kan give mindre labels end nødvendigt ved 1,0×.
## tests (reviewer)
Tjek 1: UX-007/UX-018/DS-014/K-A-3 er rettet i de ejede filer; de dele, der kræver `nav/`, `ui/theme/` og `log/`, er KANDIDAT nedenfor.
KANDIDAT: UX-007 kræver `nav/ShellBarsScreenshotTest.kt:272,359` + `nav/IronLogScaffold.kt` — "Hypertrophy · W3" kan appen ikke lave (`formatPeriodizationTag` = "· Wk 3"), og skal-golden med rigtig `IronLogScaffold` er ikke bygget (kræver Hilt/nav).
KANDIDAT: DS-014 kræver `nav/ShellBarsScreenshotTest.kt:149-155`, `ui/theme/Theme.kt:470`, `nav/ScaffoldBars.kt:96` — 0-sæt-testen, den døde `signalRoleForDelta` og `canFinish`-grenen står stadig; den slettede `SignalRoleTest` efterlader derfor død produktion udækket.
KANDIDAT: UX-018 kræver `log/WorkoutCalendarScreen.kt:541-560` — finish-dialogen er stadig inline og kopieres ordret i `PostWorkoutSurveyScreenshotTest.kt:49-68`.
## today-calendar (reviewer)
`KANDIDAT: LOGIC-008 kræver nav/IronLogScaffold.kt:272-303` — grenen har ikke rørt `WorkoutSessionObservers.kt:350-369` eller topbarens dato/blok-linje.
## today-input-domain (reviewer)
- **w2-today-input:** UX-008 `WorkoutSessionInput.kt:42-63,196-242` rettet som anbefalet (rækkens tal + `isFirstKeystroke`), test `WorkoutSessionPageTest.kt:867,896,925`. LOGIC-007 `WorkoutSessionViewModel.kt:293-296` fjerner persistering, test `WorkoutSessionPageTest.kt:730`; «Rest 2:00 from now»-teksten ligger i `nav/ScaffoldBars.kt:257-263` (KANDIDAT). UI-006 `CustomNumpad.kt:190-250` matcher anbefalingen (trin i 4. kolonne, «.» 4/3, ⌫ over Done), test `CustomNumpadTest.kt:206`. K-DE-1 `WorkoutSessionLogic.kt:29-39` + tre kald, test `ComputeToggleMutationTest.kt:595`. Gen-tap-kandidaten `WorkoutSessionInput.kt:261-265` holder bølge-1-committet ved celleskift.
- **w2-domain:** LOGIC-011 `ProgressionEngine.kt:99-135` (HoldReason, 5 grunde + `NO_GOVERNING_SET`), 8 tests; visningen `PostSessionFlashComponents.kt:124-146` er ikke bygget → **ingen synlig ændring i denne bølge**. LOGIC-031 `WorkoutSessionToggle.kt:154` (`!mutation.allDone` = hele passet, `WorkoutSessionLogic.kt:186`), 2 nye tests + 3 rettede fixtures. UI-005 `Formatters.kt:25,63` virker i pickeren; kortets format `ExerciseGridCard.kt:196` (KANDIDAT). LOGIC-024 `WorkoutPageBuilders.kt:102-113` er korrekt, men `ExerciseGridCard.kt:632` sender ikke `topWeightKg`, så etiketten er uændret i appen og parameteren er død indtil kandidaten lukkes.
- **w2-domain:** LOGIC-013 intet bygget; `LoggingRepository.deleteWorkoutCascade` kan ikke slå `dayId` op (ingen `getWorkoutById`) og der findes kun én `previousTargetWeight`-generation → berettiget KANDIDAT.
KANDIDAT: LOGIC-011/024/UI-005 call sites — `PostSessionFlashComponents.kt:124-146`, `ExerciseGridCard.kt:632` og `:196,675-683`.
KANDIDAT: LOGIC-014 `IronLogScaffold.kt:216,316`; LOGIC-025 `WorkoutCalendarMessages.kt:8` eller `WorkoutDao`/`WorkoutPageLoader`.
KANDIDAT: K-DE-1 4. sted `WorkoutPageLoader.kt:156-159`; LOGIC-007 andre faner `ScaffoldTimerViewModel.kt:38-42`.
