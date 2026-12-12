# verif-r9 bølge 3 — KANDIDAT-rester (til bølge 3b)

Samlet 2026-11-02 fra builder- og reviewer-afleveringer (opencode, `C:/IronLog/workingtree/w3-briefs/` på Orkestratorens pc). Linjenumre er fra grenenes commit; grep efter navnet.

## w3-builder
- `LOGIC-017 | rettet ProgressionEngine.kt:57-67,120,157,227 + CustomProgressionBottomSheet.kt:72,81 + ProgramBuilderPresets.kt:198 | ProgressionEngineTest +3 (gulv, back-off ≤ top, næste mål), CustomProgressionRulesTest (uopnåelig `customRpePresets(0)` fjernet) | KANDIDAT: LOGIC-017 kræver `domain/volume/PlannedVolumeCalculator.kt` — `Gate2Port` læser ugulvet `ProgressionStrategyParser.targetRpe`, så et legacy-top-sæt på 6,5 stadig tæller 0 i planlagt volumen`.
- `DS-012 | rettet ProgramBuilderExerciseCard.kt:246 (ingen dialog), ProgramBuilderViewModel.kt:690,745 ("<navn> removed"), ProgramBuilderPresets.kt:75 ("Progression removed" + Undo) | ProgramBuilderExerciseCardTest (straks fjernet, ingen dialog), ProgramBuilderViewModelTest +2 (tekst + withUndo, Undo gendanner øvelse/preset) | KANDIDAT: DS-012 kræver `ProgramBuilderScreen.kt`/`ExerciseLibraryScreen.kt` for én fælles snackbar-varighed (builder `Long` vs bibliotek `Short`)`.

## w3-calendar
- `UX-012` | rettet `WorkoutCalendarScreen.kt:594` (`askMetricsFirst` væk; Finish → rapport) | `WorkoutFinishFlowTest.kt:188` | KANDIDAT: UX-012 kræver `log/PostSessionFlashScreen.kt` (fjern `askMetricsFirst` + `:152-168`) for at slette nu uopnåelige `SessionMetricsStepScreen.kt:39` (grep: ingen kaldersætter `true`).
- `LOGIC-025` | rettet `WorkoutCalendarMessages.kt:8` ("Over 2× last session — check") | `S01bLogicTest.kt:68` | KANDIDAT: UX-007-teksten står stadig hardcodet i `screenshots/DesignSystemScreenshotTest.kt:310` + `ui/components/CustomNumpadTest.kt:157-159` (goldens viser gammel copy).
- `UX-007` | rettet `WorkoutCalendarContent.kt:317` (`numpadConfigFor`) + `:360` (`numpadEchoContext`), brugt `:299` | `NumpadNextLabelTest.kt:26-72` | KANDIDAT: UX-007 kræver `screenshots/NumpadFitTest.kt:222-241` (rendér `numpadConfigFor`; fixturen bruger `doneLabel = "Close"` uden Next/Save-taster).
- `UX-003` | intet at rette i ejede filer: bundpladsen er tom mens pad'en er åben (`IronLogScaffold.kt:250,254` → `:507-508,533`, `:560` returnerer ved `None`); `isNumpadOpen` kommer fra `WorkoutSessionViewModel.kt:192` | `ShellChromeRulesTest` + `NumpadFitTest.kt:285-305` (ingen bar under pad) | KANDIDAT: UX-003 kræver `nav/IronLogScaffold.kt` hvis slotten skal *blive stående* og pad'en lægge sig over den med krydsfade.
- Usikkerheder:** `[UMÅLT]` intet kompileret/kørt (ingen Gradle). Goldens skifter forventet: `date-strip-markers-*`, `k1-datestrip-*`, `workout-calendar-*` (stribe 12 dp lavere), `DateStripFontScaleTest` uændret i påstande. `NumpadFitTest` er ikke rørt (KANDIDAT).

## w3-gridcard
- `DS-015` | rettet `ExerciseGridCard.kt:807` (PR-form = delt `DoneWavePolygon`, 12-lappet form slettet) | ingen unit-test (ren form) | KANDIDAT: DS-015 kræver golden med PR-mærke; nærmeste screenshot-test er ejet af `w3-tests`

## w3-library
- `UX-022 | rettet ExerciseLibraryList.kt:114,123 + ExerciseLibraryScreen.kt:469,572 + ExerciseLibraryViewmodel.kt:233 + BrandPickerBottomSheet.kt:85 + TrainingProgramNavHost.kt:193-206 | test: ExerciseLibraryViewModelTest (`opening an exercise detail…`, `dismissing…`), ExerciseLibrarySemanticsTest (`tapping a row opens the exercise history…`), nye goldens `exercise-library-detail-{light,dark}` | KANDIDAT: "Edit exercise" inde i arket kræver analytics/ExerciseDetailSheet.kt (må ikke ændres) — editoren ligger derfor i ⋮` — rækketryk åbner `ExerciseDetailSheet` med 12-ugers-vindue som Progress; browse-hint rettet til "tap a brand to see its history".

## w3-postsession
- `LOGIC-011` | ikke rettet | – | **KANDIDAT:** kræver `log/WorkoutSessionState.kt` (`NextSessionTargetUi` mangler `HoldReason`) + `log/WorkoutSessionFinish.kt:277-331` (kaldssite). RPE-missing-noten står.

## w3-progress-ai
- `LOGIC-020 | rettet ExerciseDetail.kt:28,54-57 + AnalyticsViewModel.kt:726-736 + ProgressScreen.kt:347 | ExerciseDetailTest (pr. dato, carry-forward, uden vejning) + AnalyticsViewModelTest (VM-wiring) | KANDIDAT: arket viser stadig sidste−første delta (ExerciseDetailSheet.kt:122-127, ikke ejet)`
- `DS-018 | intet rettet | — | KANDIDAT: chip-pladsholdere er RoundedCornerShape(14.dp), ikke PillShape (ui/components/Skeleton.kt:291-298, ikke ejet; ProgressScreen.kt kalder blot ProgressSkeleton)`

## w3-shell
- UX-007 | rettet `app/src/test/.../nav/ShellBarsScreenshotTest.kt:365,275` (fixturen bygges af `logTopBarHeader`; "Upper Lower · Accumulation · Wk 3") | `nav-topbar-light/dark` + teksten | KANDIDAT: UX-007 kræver `NumpadFitTest.kt`, `DesignSystemScreenshotTest.kt` og en rig `IronLogScaffold`-golden (w3-calendar/w3-tests)
- DS-007 | rettet `nav/ScaffoldBars.kt:254,260` (aflæsning `onSurface` via `timerReadoutColor`) | `ShellChromeRulesTest:256` | KANDIDAT: DS-007 kræver `IndustrialStepper.kt:97`, `IronLogSheetHeader.kt:56`, `DESIGN.md` regel 8 (w3-components)
- UX-035 | rettet `.../log/WorkoutSessionFinish.kt:40,76` (15 → `RecentSessionsLimit`) | ingen (kun navn) | KANDIDAT: UX-035 kræver `CopyHistoryBottomSheet.kt` for at *vise* grænsen
- LOGIC-014 | ikke bygget | — | KANDIDAT: LOGIC-014 kræver `WorkoutSessionViewModel.kt` (kaldsvej) + genberegning ud af frossen `finishWorkout` (`WorkoutSessionFinish.kt:208+`)

## rev-builder
- KANDIDAT [LUKKET 2026-11-02 — registreret i `owner_decisions.md` #127]: `ProgressionEngine.kt` er RD-R2-frosset (`owner_decisions.md:10`), og ingen post registrerer RD-R2-undtagelse for LOGIC-017 (plan.md:61 ejer filen; #118 er præcedens).
- KANDIDAT: `ProgramBuilderPresets.kt:196-199` — `topCounts`-grenen er nu altid sand for back-off-strategier og har ingen test (adfærd ændret for legacy 6,5).
- KANDIDAT: `ProgramBuilderCockpitFeedbackTest.kt:167` bruger stadig fixture-teksten "Deleted: Bænkpres" (kun visningstest, ingen påstand om VM-teksten).

## rev-calendar
- KANDIDAT: UX-012 kræver `log/PostSessionFlashScreen.kt:116,142-168` (fjern `askMetricsFirst`; `SessionMetricsStepScreen.kt:39` er nu uopnåelig).
- KANDIDAT: UX-007 kræver `screenshots/NumpadFitTest.kt:222-241` (rendér `numpadConfigFor`; fixturen bruger `doneLabel = "Close"`).
- KANDIDAT: UX-003 kræver `nav/IronLogScaffold.kt:546-560` hvis slottet skal *blive stående* under pad'en med krydsfade.

## rev-cockpit
- KANDIDAT:

## rev-components
- KANDIDAT: `IronLogRows.kt:363` (`RowInstruction` er blå label, nu i strid med regel 8) · `DESIGN.md:223` (TextBlue-rollen "blå tekst på primaryContainer" vs regel 8's "labels i onSurfaceVariant" — ejer bør vælge).

## rev-data
- KANDIDAT: `CopyHistoryBottomSheet.kt:190` — `stateDescription` bærer en handling ("Copy to …") og ikke en tilstand; M3 `Surface(onClick)` har ingen `onClickLabel`, så korrekt API kræver komponentændring uden for ejerlisten.

## rev-gridcard
- KANDIDAT: `create/ProgramBuilderExerciseCard.kt:198-213` + `ProgramBuilderCardTextTest.kt:158` viser stadig "Machine · Hammer Strength", mens Log-kortet nu følger MB-01 — kræver ejerbeslutning, fil uden for ejerlisten.
- KANDIDAT: `QuickExercisePickerSheetTest.kt:220` hedder "keeps both lines", men rækken er nu én linje ("Barbell · Eleiko"); navnet er citeret i arkiveret MB-01 og er ikke omdøbt.

## rev-library
- KANDIDAT: `UX-022` — detaljearket har ingen "Edit exercise" som review9-rækken foreslår; kræver `analytics/ExerciseDetailSheet.kt` (uden for ejerlisten).
- KANDIDAT: `UX-040` — plan §Bølge 3 tildelte UX-040 til dette spor, briefen udelod den; ikke rettet, `create/TrainingProgramListScreen.kt` er ikke ejet.
- KANDIDAT: `ExerciseLibraryViewmodel.kt:233-266` er en kopi af `AnalyticsViewModel.kt:708-733` (kun perioden forskellig) — kandidat til én fælles funktion i `analytics/`.

## rev-postsession
- KANDIDAT: LOGIC-011 kræver `WorkoutSessionFinish.kt:277` + `WorkoutSessionState.kt:57` (`HoldReason`/sæt-tal bæres ikke ind i `NextSessionTargetUi`, så "2 of 3 sets" kan ikke vises i den ejede fil).
- KANDIDAT: UX-016 `PostSessionFlashScreen.kt:564` — "this week" tæller rotationsvinduet (`WorkoutSessionObservers.kt:420-423`); ved 8-dages rotation er ordet stadig upræcist (review9's egen indvending).

## rev-progress-ai
- KANDIDAT: `LOGIC-019` — arket viser stadig sidste−første uden bånd: `ExerciseDetailSheet.kt:122-133`, fastholdt af `ProgressScreenScreenshotTest.kt:878` (`+0.20×BW`); kræver `ExerciseDetailSheet.kt` (uden for ejerlisten), ellers to svar på samme trend ét tryk fra hinanden.

## rev-shell
- Tjek 1: **LOGIC-014 er ikke rettet og ikke meldt KANDIDAT** — `IronLogScaffold.kt:277,699` + `WorkoutSessionFinish.kt:137` (der findes ingen genberegningsvej; `grep -rn "recalculate" app/src/main` = kun advarselsteksten), og "Recalculate next targets" kræver `WorkoutSessionViewModel.kt` (w3-calendar).
- KANDIDAT: `LogStatesScreenshotTest.kt:441-442` — topbar-fixturen "Upper/Lower Bench"/"Intensification · Wk 3 · Editing" kan appen ikke bygge (UX-007 gælder også denne fil).
- KANDIDAT: `CustomNumpadTest.kt:344,347-348` — pladsmodellen regner stadig 56 dp topbar og 68 dp afslut-bar; nu 58/72.
- KANDIDAT: UX-035's visning af 15-loftet kræver `CopyHistoryBottomSheet.kt` (w3-data).

## rev-tests
- KANDIDAT: (1) `docs/baseline.md:11,27` — record-før-verify gør verify tautologisk; `plan.md:68`'s accept ("bevidst ændret mørk golden gør verify rød") kan ikke opfyldes før rækkefølgen vendes. (2) `WorkoutSessionPageTest.kt:871-899` — UX-008-reglen er allerede testet der; ny fil tilføjer reelt kun tom-vægt-tilfældet. (3) UX-046 mangler stadig golden for skal-dialogerne `nav/IronLogScaffold.kt:213-247` (uden for briefens "fx").
