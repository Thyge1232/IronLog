# verif-r9 — område A

Domme pr. fund i `review9.md` §6 mod koden @ `4015efb1` (app/ = `b6c8c9c8`). Læse-agent opencode DeepSeek `#max`; konflikter og målinger afgjort af Orkestratoren 2026-11-02. Afgørelser A*/I*: `README.md`.

| ID | Prio | Dom | Evidens fil:linje | Filgruppe | Note |
|---|---|---|---|---|---|
| A11Y-001 | P1 | [LUKKET 2026-11-02 — merge `86632f5f`; port 2553/0, mutation rød] sandt nu | nav/ScaffoldBars.kt:315-334 (farver :328-331; labelLarge Theme.kt:186-192) | nav/ | målt 4,17/4,27:1 (#1560D0/#D5DBE3 · #4C9AFF/#30363F); rettelse 8,88/10,28:1 eller 12,89/9,92:1; primary på surfaceContainerHighest; tal: Orkestrator måler |
| LOGIC-007 | P2 | sandt nu | log/WorkoutSessionViewModel.kt:293-299 ← nav/IronLogScaffold.kt:122-127 | ui/screens/training/log/ | preset persisterer standard og genstarter; kaldsvej Today → RestTimerBar |
| LOGIC-008 | P2 | sandt nu | log/WorkoutSessionObservers.kt:350-369 → nav/IronLogScaffold.kt:291-303 | nav/ | program uafhængigt af dato; dato kun ved i dag og udvidet |
| UX-002 | P2 | sandt nu | log/DateStrip.kt:115,209-257; nav/ScaffoldBars.kt:88-91,152,232-234 | nav/ + training/log/ | 394 dp = 56+86+24+80+68+80; tal: Orkestrator måler |
| UX-003 | P2 | sandt nu | nav/IronLogScaffold.kt:171,328,343,351,436-437 | nav/ | +148 dp = 80+68 ved første sæt |
| UX-004 | P2 | sandt nu | nav/IronLogScaffold.kt:171,192-196; domain/TimerManager.kt:180-189 | nav/ | isRunning=false ved 0; baren fjernes uden slutmarkering |
| UX-005 | P2 | sandt nu | program/create/ProgramBuilderScreen.kt:230 → nav/IronLogScaffold.kt:256-258,415-420 | nav/ | fanen springer til Exercises i selection mode |
| UX-006 | P2 | sandt nu | nav/ScaffoldBars.kt:84-92,97; nav/IronLogScaffold.kt:436-437 | nav/ | fuld bredde primary fra sæt 1; 16 dp over Skip |
| UX-007 | P2 | testdata | screenshots/NumpadFitTest.kt:82-84,207-223 vs log/WorkoutCalendarContent.kt:299,309 | app/src/test | fixture stabler skjulte bars, Done og ASCII-minus |
| A11Y-002 | P2 | sandt nu | log/WorkoutCalendarComponents.kt:198-210; TrainingBarsScreenshotTest.kt:202-205 | ui/screens/training/log/ | maxLines=1; testen måler bounds, ikke overflow |
| DS-001 | P2 | sandt nu | ui/components/CompactIndustrialTopBar.kt:42-49 vs IronLogScreenHeader.kt:38-52 | ui/components/ | 18 vs 32 sp, ArrowBack vs ChevronLeft, 4 vs 8 dp |
| DS-002 | P2 | sandt nu | nav/IronLogScaffold.kt:484; ChipColors.kt:81,175; IndustrialStepper.kt:109,127 | ui/components/ | Material- og Lucide-glyffer side om side |
| DS-003 | P2 | sandt nu | Theme.kt:300 (10 vs 8); GroupedCardItem.kt:28; Skeleton.kt:38 | ui/theme/ | ret DayTabs:300 til :467; :300 er 24 dp dagchip (#111) |
| DS-004 | P2 | sandt nu | ChipColors.kt:109 (percent=50); SettingsScreen.kt:378-386; AiExportScreen.kt:643-648 | ui/components/ | pill og flueben til alt; to lokale segmentShape-kopier |
| DS-005 | P2 | sandt nu | IronLogButtons.kt:70,138,252,298; ProgressScreen.kt:210-243 | ui/components/ | fem varianter; tre sekundære knapper på tom Progress |
| DS-006 | P2 | sandt nu | log/WorkoutCalendarScreen.kt:170,194,205; program/create/TrainingProgramListScreen.kt:219-229 | ui/components/ | Short 4 s mod 5 s; rå værter med 0/16/80 dp |
| DS-007 | P2 | ejerkonflikt #64 delvis → INTERVIEW (I1) | log/DateStrip.kt:233,237 vs DESIGN.md:290 | DESIGN.md | 1 dp valgt dag er #64; fyld og semantik uafgjort |
| DS-008 | P2 | sandt nu | DESIGN.md:265 → PostSessionFlashScreen.kt (616 linjer); Motion.kt:13 | DESIGN.md | Motion-tabellen mangler CelebrationSpring; 10 forbrugere, ikke 9 |
| DS-013 | P3 | sandt nu | ui/theme/Theme.kt:164-259,284-288 | ui/theme/ | bodyMedium==bodySmall; Normal og Medium renderer begge 500 |
| DS-014 | P3 | golden-artefakt | screenshots/coverage/LogStatesScreenshotTest.kt:224,470-475; nav/IronLogScaffold.kt:436-437 | app/src/test + ui/theme | fixture kalder count=0; signalRoleForDelta død (Theme.kt:470) |
| UI-002 | P3 | sandt nu | nav/IronLogScaffold.kt:617-632 | nav/ | egen TextAutoSize pr. fanelabel |
| UI-003 | P3 | sandt nu | ChipColors.kt:95,186-247 | ui/components/ | label-Box uden fillMaxWidth; tal: Orkestrator måler |
| UI-004 | P3 | sandt nu | IronLogButtons.kt:61-65 (hex Theme.kt:128; knap EmptyStates.kt:103) | ui/theme/ | målt fyld 1,27/1,13:1 (#0E2A4A mod surface/surfaceContainer mørk); mørk primaryContainer #0E2A4A; tal: Orkestrator måler |
| K-A-1 | kand. | sandt nu | log/WorkoutCalendarScreen.kt:165-210 | ui/screens/training/log/ | showSnackbar serialiseres; kø ved flere hurtige sletninger |
| K-A-2 | kand. | golden-artefakt | exercises/library/ExerciseLibraryScreen.kt:470 (108 dp bundpadding) | ui/screens/training/exercises/library/ | FAB-overlap er frame 0; listen kan scrolles klar |
| K-A-3 | kand. | golden-artefakt | ShellInsetScreenshotTest.kt:118,208-209; AiExportScreen.kt:528-541 | app/src/test | fixturens 0-inset klipper foderen; fane har maxLines=2 |
