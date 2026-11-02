# verif-r9 — område DE

Domme pr. fund i `review9.md` §6 mod koden @ `4015efb1` (app/ = `b6c8c9c8`). Læse-agent opencode DeepSeek `#max`; konflikter og målinger afgjort af Orkestratoren 2026-11-02. Afgørelser A*/I*: `README.md`.

| ID | Prio | Dom | Evidens fil:linje | Filgruppe | Note |
|---|---|---|---|---|---|
| LOGIC-006 | P2 | ejerkonflikt #14/#47 → INTERVIEW (I2) | ProgressScreen.kt:564-568; ActualRepPrCalculator.kt:19-23; AnalyticsViewModel.kt:73-75,357-383; ProgressScreenComponents.kt:86 | ui/screens/analytics | top set er #14/47-besluttet; tre tal i én række er reelt |
| LOGIC-019 | P2 | sandt nu | AnalyticsViewModel.kt:73-75; AiReportEngine.kt:625-673,661; ProgressScreenComponents.kt:398-404 | ui/screens/analytics + domain/ai | delta sidste−første mod halvdel/bånd; sparkline-skala er #68-besluttet |
| LOGIC-020 | P2 | sandt nu | ExerciseDetailSheet.kt:88; AnalyticsViewModel.kt:372-374; ProgressScreen.kt:338 | ui/screens/analytics | arket deler med én seneste vejning; #119(2) kræver resolveBodyweightOn |
| LOGIC-021 | P2 | sandt nu | ProgressScreen.kt:574-629 (tekst 617-628) | ui/screens/analytics | tom relativ serie giver «Log bodyweight» også når sæt mangler |
| LOGIC-022 | P2 | sandt nu | OneRMCalculator.kt:12-13; PrCalculator.kt:65,164; AnalyticsViewModel.kt:321-323; ProgressScreenComponents.kt:88 | ui/screens/analytics | #14/47 fastlægger 1–12 reps; kun tomteksten er forkert |
| LOGIC-023 | P2 | sandt nu | AiReportEngine.kt:202; AiExportSections.kt:261; ProgressScreenComponents.kt:208; HardSetConstants.kt:18 | domain/ai + ui/screens/analytics | ingen heatmap i UI; hard set-tekst udelader uratede sæt |
| UX-022 | P2 | sandt nu | TrainingProgramNavHost.kt:210-215; ProgressScreen.kt:334; BrandPickerBottomSheet.kt:234-235 | ui/screens/training/exercises/library + nav | række åbner editor; detaljeark kun fra Progress; #96/97 gælder rækker |
| UX-025 | P2 | sandt nu | WorkoutCalendarComponents.kt:97-104; DataSeeder.kt:25-29; ProgramDomain.kt:16; TrainingProgramNavHost.kt:82-85 | ui/screens/training/log | syv seedede programmer, ingen aktiv; «Create a program» fører til listen |
| UX-026 | P2 | sandt nu | EditExerciseScreen.kt:199-209; EditExerciseViewModel.kt:292-296 | ui/screens/training/exercises/library | outlined «Save as new» kalder saveExercise(asNew = true) |
| UX-027 | P2 | sandt nu | ProgressScreen.kt:224-232; AiExportScreen.kt:657-659 | ui/screens/analytics | CoachCta på tom skærm; eksporten siger «No sessions in this period» |
| UX-028 | P2 | sandt nu | AiExportScreen.kt:237; AiReportEngine.kt:398-400; AiExportViewModel.kt:174-179 | ui/screens/analytics + domain/ai | «set notes» findes ikke; ét samtykke dækker også CSV |
| A11Y-007 | P2 | sandt nu | ProgressScreen.kt:459-492,617-628 | ui/components + ui/screens/analytics | to Box.clickable uden Role/selected; størrelse = Orkestrator måler |
| DS-012 | P2 | ejerkonflikt #66 → INTERVIEW (I3) | ExerciseLibraryViewmodel.kt:268-285; ExerciseLibraryScreen.kt:214-222,386; EditExerciseViewModel.kt:222-239; EditExerciseScreen.kt:141-146; ProgramBuilderExerciseCard.kt:328-339; ProgramBuilderViewModel.kt:279-285; TrainingProgramListViewModel.kt:98-106 (rettet); ProgramBuilderViewModel.kt:110-128 (rettet); VolumeCockpitScreen.kt:414-427; ProgramBuilderPresets.kt:124 | ui/screens/training + DESIGN.md | #66 kræver bekræftelse ved Delete exercise; undo-overalt er ikke besluttet |
| UI-001 | P2 | sandt nu | IronLogRows.kt:128-145; IronLogSettingRow.kt:39-50; SettingsScreen.kt:198 | ui/components | kun heightIn og vandret padding; intet vertikalt ved ombrud |
| LOGIC-028 | P3 | sandt nu | OneRMCalculator.kt:17-18; AiReportEngine.kt:370-374; ProgressScreenComponents.kt:396 | ui/screens/analytics | RPE 8-antagelsen står i AI, ikke i Progress; 120,0 mod 112,5 |
| UX-042 | P3 | sandt nu | ExerciseLibraryScreen.kt:192-198,358-378,448-453 | ui/screens/training/exercises/library | FAB og «Create custom exercise» ved filtreret tomt resultat |
| UX-043 | P3 | sandt nu | BrandPickerBottomSheet.kt:109-113; ExerciseLibraryScreen.kt:555-562 | ui/screens/training/exercises/library | «tap a brand to open the exercise» åbner editoren |
| UX-044 | P3 | sandt nu | AiExportSections.kt:418-435,561-563 | ui/screens/analytics | rå JSON og «ironlog-patch JSON block» vises til brugeren |
| UX-045 | P3 | sandt nu | SettingsScreen.kt:185,222-225; BackupScreen.kt:305-315,397 | ui/screens/settings + ui/screens/backup | «Duck music»-jargon; alder og dato dobbelt; Restore advarer tre steder |
| A11Y-013 | P3 | sandt nu | ExerciseLibraryList.kt:384-392 | ui/screens/training/exercises/library | kun valgte rækker har flueben; kontrast = Orkestrator måler |
| DS-019 | P3 | sandt nu | AiExportScreen.kt:519-617; segmentShape :643-648 (brug :579-593) | ui/screens/analytics | CSV og «Open in…» formeret som segmenter; 188 dp = Orkestrator måler |
| DS-020 | P3 | sandt nu | AiExportSections.kt:293-294; ExerciseDetailSheet.kt:170-171; ProgressScreenComponents.kt:406-407; ProgressScreen.kt:201 vs ExerciseLibraryScreen.kt:408 | ui/screens/analytics + exercises/library | fire datoformater, «Retry»/«Try again», Title Case i AI-skærmen |
| UI-010 | P3 | sandt nu | ExerciseLibraryList.kt:164-169,409-411,299-309; ExerciseLibraryScreenshotTest.kt:95-97 | ui/screens/training/exercises/library | label-uensartethed reel; «2 / 3» er fixture-testdata |
| UI-011 | P3 | sandt nu | ChipColors.kt:78-86; EditExerciseScreen.kt:390-396,416-427 | ui/components + exercises/library | flueben ændrer chipbredde i FlowRow; forklaring kun som placeholder |
| UI-012 | P3 | sandt nu | ProgressScreenComponents.kt:392-396; ProgressScreen.kt:590,605,646,670 | ui/screens/analytics | e1RM heltal, delta én decimal; «×BW» mangler på deltaen |
| UI-013 | P3 | sandt nu | ProgressScreen.kt:266-286; AiExportScreen.kt:299-305 | ui/screens/analytics | «Refreshing»-række i LazyColumn skubber indhold; højde = måles |
| K-DE-1 | kand. | sandt nu | WorkoutSessionSets.kt:377-380; WorkoutSetUpdates.kt:78-81; WorkoutSessionLogic.kt:122-126 | ui/screens/training/log | ingen isWarmup-filter; PR kræver historisk bedste, konsekvens ej påvist |
