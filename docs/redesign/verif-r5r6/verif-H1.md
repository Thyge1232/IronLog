# H1 — review6 LOGIC-001..019 (kode: app/src/main/java/com/example/mymenuapp/)

| ID | dom | fil:linje / måling | handling | fase | filgruppe |
|---|---|---|---|---|---|
| LOGIC-001 | ejerkonflikt #92(b) (genbrugt) | Preview-tjek: `BlockDefaultPreview` (`ProgramBuilderSheets.kt:94-99`) har intet sætantal-felt; `backoffLabel` (`:374-379`) viser "—" ved 0 back-offs; kortlinjen bruger slottets egne `slot.sets` (`ProgramBuilderExerciseCard.kt:577-582`). Ingen tekst modsiger, hvad Today genererer | afvis (#92b) | - | - |
| LOGIC-002 | sandt nu (genbrugt) | `AnalyticsDao.kt:12-36`; `AnalyticsRepository.kt:273`; `WorkoutSessionViewModel.kt:616` | byg: tæl dagens åbne pas' gennemførte sæt med i RotationVolumeBar | 1 | AnalyticsDao.kt, AnalyticsRepository.kt, WorkoutSessionViewModel.kt |
| LOGIC-003a | sandt nu | tom-tilstand `WorkoutCalendarComponents.kt:92` ("rest day in your N-day rotation") sendes af `WorkoutCalendarScreen.kt:699-720` uden program-tjek | byg: anden tekst når intet aktivt program | 2 | WorkoutCalendarComponents.kt, WorkoutCalendarScreen.kt |
| LOGIC-003b | sandt nu | `TrainingProgramListViewModel.kt:66-68` sætter altid `showActivateConfirmForId`; dialog `TrainingProgramListScreen.kt:197-203` | byg: spring dialogen over når intet program er aktivt | 2 | TrainingProgramListViewModel.kt |
| LOGIC-003c | sandt nu | `selected_program_id` skrives `TrainingProgramNavHost.kt:84`; søgning på nøglen i `app/src/main`: kun den ene forekomst, ingen læser | byg: slet skrivningen (programmet er allerede aktivt) | 3 | TrainingProgramNavHost.kt |
| LOGIC-003d | sandt nu | `onStart = onBuildScratch` (`WorkoutCalendarScreen.kt:705,717`) → `:512-516` åbner øvelsesvælger (tomt pas) | kun tekst: scratch er rigtig for "Start workout" på tom dag; ret kun hvis 003a gør dagen programløs | 3 | WorkoutCalendarScreen.kt |
| LOGIC-004 | ejerkonflikt #58 | `ProgressionEngine.kt:202-225` `all`-semantik; #58 "beholdes i begge retninger" (og kommentaren "Deliberately symmetric") | afvis (#58) | - | - |
| LOGIC-005a | sandt nu | DP-grenen i `WorkoutSessionFinish.kt:251-274` lader `isRpeMissing=false`; `ProgressionEngine.calculateDoubleProgressionTarget` kræver `rpe != null` for atTopOfRange; kortet viser derfor ingen forklaring (`PostSessionFlashScreen.kt:663`) | byg: sæt `isRpeMissing` i DP-grenen når et styrende sæt mangler RPE | 1 | WorkoutSessionFinish.kt |
| LOGIC-005b | delvist | `SlotUpdate` har kun `targetWeight` (`LoggingRepository.kt:635-638`), men reps bæres via `TargetUpdate.reps`→`nextSessionTargetReps` og læses først ved næste pas (`LoggingRepository.kt:416-419`, #90 K1). Ingen brugerfejl | afvis | - | - |
| LOGIC-005c | sandt nu | `PostSessionFlashScreen.kt:644` viser kun vægt + verdict "Hold"/"Progress" (`:762-775`); rep-stigning ses ikke | byg: vis vægt × reps på kortet | 2 | PostSessionFlashScreen.kt |
| LOGIC-005d | ejerkonflikt #90 K2 / #19 | DP tæller ikke fejl i træk by design; ingen regression under minReps | afvis | - | - |
| LOGIC-006a | sandt nu | `IronLogScaffold.kt:101-113,167`: `logViewModel` kun på workout-grafen, så `timerBarVisible` er false på andre faner | byg: hent TimerManager uafhængigt af fane (kun hvis ejer vil have baren overalt; ellers tekst) | 2 | IronLogScaffold.kt |
| LOGIC-006b | sandt nu | to collectors: `IronLogScaffold.kt:187-191` og `WorkoutCalendarScreen.kt:131-135`, begge `haptic.perform(ALERT)` på Today | byg: fjern collectoren i WorkoutCalendarScreen | 3 | WorkoutCalendarScreen.kt |
| LOGIC-007a | sandt nu (genbrugt) | `WorkoutTimerService.kt:261-265` onTaskRemoved kalder `stopTimer()` (sletter deadline) | byg: fjern kaldet | 1 | WorkoutTimerService.kt |
| LOGIC-007b | sandt nu (genbrugt) | `WorkoutTimerService.kt:174-177` AUDIOFOCUS_LOSS kalder `stopTimer()` | byg: stop kun lyden | 1 | WorkoutTimerService.kt |
| LOGIC-007c | falsk præmis | søgning `onTimerStart` i `app/src/main`: 0 forekomster; `MyMenuApp.kt:15-22` registrerer ingen callback (kun seeding) | afvis | - | - |
| LOGIC-008a | ejerkonflikt #14/#47 | `ActualRepPrCalculator.kt:10-16` "laveste reps vinder" = #14's hierarki, bekræftet #47, "Holder" i #76 | afvis | - | - |
| LOGIC-008b | falsk præmis | `ActualRepPrCalculator` bruges kun i `AnalyticsViewModel.kt:287`; biblioteksbadgen (`ExerciseLibraryList.kt:201,292`) bruger den ikke | afvis | - | - |
| LOGIC-009a | sandt nu | `WorkoutSessionInput.kt:200-210` base = `set.weight`, `exercise.targetWeight`, 0; rækkens placeholder er `suggestedWeight` (`ExerciseGridCard.kt:498`, logges via `WorkoutSessionLogic.kt:95`) — to forskellige kilder | byg: base `set.weight ?: suggestedWeight ?: targetWeight ?: 0` | 1 | WorkoutSessionInput.kt |
| LOGIC-009b | delvist | `WorkoutPageBuilders.kt:165-181`: `maxOf(lastE1RM, historicalBest)` og rå `planned.targetRpe ?: 8` er sandt; forslaget ignorerer også `targetWeight` helt, så det er et designvalg, ikke kun en bug | byg efter ejer-OK (ændrer forudfyldt vægt), ellers afvis | 1 | WorkoutPageBuilders.kt |
| LOGIC-010a | sandt nu | `ExerciseGridCard.kt:307` `lastLine` ligger inde i `targetRx?.let` (`:276`) | byg: flyt ud | 3 | ExerciseGridCard.kt |
| LOGIC-010b | sandt nu | `AiReportEngine.kt:377,390` "assumes RPE10" mod `OneRMCalculator.kt:16` + `HardSetConstants.kt:11` DEFAULT_RPE=8 (reviewet citerer rigtig værdi, men konstanten bor i HardSetConstants) | byg: ret teksten til RPE8; rør ikke `estimateLoad` | 1 | AiReportEngine.kt |
| LOGIC-011a | sandt nu | `ProgramBuilderViewModel.kt:511` fields = SETS,WEIGHT,REPS,RPE; kortet viser Sets,Reps,kg,RPE (`ProgramBuilderExerciseCard.kt:420-454`) | byg: SETS→REPS→WEIGHT→RPE | 2 | ProgramBuilderViewModel.kt |
| LOGIC-011b | sandt nu | `:517-527` næste slot starter altid på SETS uden lås-tjek (SETS-cellen skjules når `setsLocked`, `ExerciseCard.kt:420`) | byg: spring låste felter over | 2 | ProgramBuilderViewModel.kt |
| LOGIC-011c | sandt nu | RPE-vagten `isBlockSynced`→`PendingRpeCustom` står i `:395,443,488,562`; `onNumpadNext:511-545` har den ikke | byg: samme vagt ved Next til RPE | 2 | ProgramBuilderViewModel.kt |
| LOGIC-012 | sandt nu (+ #92c beder om det) | `VolumeCockpitScreen.kt:569-611` `InBandLine` viser Warning-ikon + "0 muscles in band" uden deload-tjek; `LedgerRowView.kt:99` "Under band" ligeså. Forklaringen findes kun i KPI-kortet (`VolumeCockpitPanels.kt:383-390`) | byg: neutral deload-status uden advarselsikon (#92c) | 2 | VolumeCockpitScreen.kt, LedgerRowView.kt |
| LOGIC-013a | delvist | `ProgramBuilderViewModel.kt:1157-1169`: kun back-off-slots (`supplierStepperEditsBackoffs`) kobles til CUSTOM (også fra BLOCK_DEFAULT/HIT_STANDARD); andre slots får kun `sets` ændret. Ingen advarsel | byg: lille note før frakobling | 3 | ProgramBuilderViewModel.kt |
| LOGIC-013b | sandt nu | `:1155-1160` ved totalSets=1 og topCounts giver `backoffSetCount=0`, så `producesBackoffs` bliver falsk | kun tekst: bevidst topsæt uden back-offs (ånd som #92b); forklar i sheet | 3 | - |
| LOGIC-014a | falsk præmis | `RotationFactor.AUTO` er præcis 1.0 (`MuscleGroupTarget.kt:58-65`); de tre kald (`ProgramBuilderViewModel.kt:154`, `AiExportDataLoader.kt:251`, `WorkoutSessionLogic.kt:13-19`) viser ugemål; Today skalerer selv (`WorkoutSessionViewModel.kt:663-667`), AI-rapporten pr. vindue (`AiReportEngine.kt:248-253`) | afvis | - | - |
| LOGIC-014b | sandt nu | `ChartPeriod` 26/52 uger (`AnalyticsViewModel.kt:57-62`) → `AiExportViewModel.kt:454` `minusWeeks`; presets er `minusMonths(6)/minusYears(1)` (`AiExportSections.kt:272-273`); `isCustom = presets.none{ it.second==currentRange }` (`:305`). 52 uger = 364 d, aldrig lig 1 år, så "Custom" | byg: map 26→minusMonths(6), 52→minusYears(1) i `initialDateRange` | 1 | AiExportViewModel.kt |
| LOGIC-014c | ejerkonflikt #14 | `AnalyticsViewModel.kt:327` vs `PrCalculator`: "To metrikker, ikke to PR-definitioner" | afvis (#14) | - | - |
| LOGIC-015a | sandt nu | `FlatVariantGroupRow` (`ExerciseLibraryList.kt:405-461`) har intet e1RM-badge; `BrandPickerBottomSheet.kt`: søgning `e1Rm` 0 hits. #87(a) genindsætter badge på biblioteksrækker | byg: vis max-e1RM på gruppen og pr. brand | 2 | ExerciseLibraryList.kt, BrandPickerBottomSheet.kt, ExerciseLibraryViewModel.kt |
| LOGIC-015b | falsk præmis | `AdjustTarget` har `slotId` og `dayId` (`AiPatchDomain.kt:35-38`); `applySelectedActions` kræver begge (`AiExportViewModel.kt:644-646`) | afvis | - | - |
| LOGIC-016a | falsk præmis | `RotationCalculator.kt:49-51` er doc-tekst; `windowContaining` (`:145-183`) har `date`-grænse (`:155`) og cap `minOf(.., today)` (`:166,178`) | afvis | - | - |
| LOGIC-016b | falsk præmis | `LoggingRepository.kt:~540-547` matcher `days.indexOfFirst { it.id == lastCompleted.dayId }` (id, ikke dayType) | afvis | - | - |
| LOGIC-016c | delvist | `_rotationWindow` nulstilles ikke i `program == null`-grenen (`WorkoutSessionViewModel.kt:595-599`, sat først `:615`): sandt; `weekSessionsTotal` = `days.count{!isRestDay}` (`~:740`) tæller tomme dage: sandt, lille konsekvens | byg: `_rotationWindow.value = null` i null-grenen | 3 | WorkoutSessionViewModel.kt |
| LOGIC-017a | falsk præmis | Switch skriver kun til lokal `visibleState` (`MuscleTargetEditorSheet.kt:229-247`) | afvis | - | - |
| LOGIC-017b | falsk præmis | `getDefaultTarget(FOREARMS)=4` (`MuscleGroupTarget.kt:35`), ikke 0 | afvis | - | - |
| LOGIC-017c | sandt nu | `backoffPercentLine` (`ProgramBuilderExerciseCard.kt:570-572`) hardkoder ", rounded down" og 0,1 kg-trin | byg: vis kun hvis afrunding ændrer vægten | 3 | ProgramBuilderExerciseCard.kt |
| LOGIC-018a | sandt nu | `CustomProgressionBottomSheet.kt:124,366-369` min 1 back-off | byg efter ejer-OK (0 back-offs = straight sets med eget increment), ellers afvis | 3 | CustomProgressionBottomSheet.kt |
| LOGIC-018b | sandt nu | `ProgramBuilderScreen.kt:635` `decimalSeparatorEnabled = field != REPS`, så SETS tillader komma | byg: kun WEIGHT og RPE | 3 | ProgramBuilderScreen.kt |
| LOGIC-018c | falsk præmis | `relativeStrength` forbruges af `ProgressScreen.kt:146,265,703`; pipelinen er ikke død | afvis | - | - |
| LOGIC-018d | sandt nu | `LocalDate.now()` i `AnalyticsRepository.kt:198,237,356` (AGENTS.md: injicér TimeSource) | byg: injicér today | 3 | AnalyticsRepository.kt |
| LOGIC-019a | falsk præmis | Gem kun via "Save note" (`ExerciseNotesSheet.kt:136-143`); X/scrim giver discard-dialog (`:88,114`); `notesText` er `rememberSaveable` (`:72`). Rest: `LocalDate.now()` `:249` sandt (bagatel) | afvis | - | - |
| LOGIC-019b | sandt nu | `WorkoutCalendarScreen.kt:224` `remember { mutableStateMapOf }` (reviewet citerer :151) — udvidet-tilstand mistes ved rotation | afvis: lav værdi | - | - |
| LOGIC-019c | sandt nu | `TemplatePickerBottomSheet` (`WorkoutCalendarComponents.kt:237-315`) springer tomme programmer over (`:270`), ingen empty state | byg: tom-tekst | 3 | WorkoutCalendarComponents.kt |

Nye kandidater
- NY-H1-01 | sandt nu | `ExerciseNotesSheet.kt:249` og `AnalyticsRepository.kt:198,237,356` bruger `LocalDate.now()` (AGENTS.md Domæne) | byg | 3 | ExerciseNotesSheet.kt, AnalyticsRepository.kt
- NY-H1-02 | sandt nu | `OneRMCalculator.kt:24` doc "null RPE assumes a max-effort set" modsiger `:16` (DEFAULT_RPE=8); `AiReportEngine.kt:373-376` kommentar forældet | kun tekst | 3 | OneRMCalculator.kt, AiReportEngine.kt

Kunne ikke afgøres
- LOGIC-006a: ingen ejerbeslutning fundet om timerbar på andre faner; kræver ejerens ønske (pladsbudget #92e).
- LOGIC-009b: ejer skal vælge om forudfyldt vægt skal følge planlagt `targetWeight` frem for e1RM-forslag.
