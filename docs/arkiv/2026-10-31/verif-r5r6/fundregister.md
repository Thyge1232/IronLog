# Fundregister review5 + review6 + åbne kandidater (2026-10-29; kilde verif-H1..H6 @ a6323ccb)

Stier: `L/` = `ui/screens/training/log/`, `P/` = `ui/screens/training/program/create/`, `X/` = `ui/screens/training/exercises/library/`, `A/` = `ui/screens/analytics/`, `N/` = `nav/`, `C/` = `ui/components/`, `V/` = `ui/screens/training/volume/` (alle under `app/src/main/java/com/example/mymenuapp/`). `VM-gruppe Today` = `WorkoutSessionViewModel.kt` + `WorkoutSession{Input,Logic,Finish,Toggle,State}.kt` (én filgruppe). `VM-gruppe Builder` = `ProgramBuilderViewModel.kt` + dens nye hjælpefiler + `ProgramBuilderModel.kt`. `(del)` = filandel af et fund hvis hovedrække står i et andet spor; `efter Sxx` = venter på det spors leverance.

## Lukket uden byg

| ID | grund |
|---|---|
| R6:LOGIC-001 | #92b: back-off som topsæt i Peak/INT3/Deload er bevidst (`BlockWeekSync.kt:31-39`) |
| R6:LOGIC-004 | #58: `all`-semantik "beholdes i begge retninger" |
| R6:LOGIC-005b | reps bæres via `nextSessionTargetReps` (`LoggingRepository.kt:416-419`, #90 K1); ingen brugerfejl |
| R6:LOGIC-005d | #90 K2/#19: DP tæller ikke fejl i træk by design |
| R6:LOGIC-007c | falsk præmis: `onTimerStart` 0 forekomster |
| R6:LOGIC-008a | #14/#47/#76: "laveste reps vinder" |
| R6:LOGIC-008b | falsk præmis: `ActualRepPrCalculator` bruges kun i `AnalyticsViewModel.kt:287` |
| R6:LOGIC-009b | #93.2: forudfyldt vægt = e1RM-forslag (designvalg) |
| R6:LOGIC-014a | falsk præmis: `RotationFactor.AUTO` = 1.0 |
| R6:LOGIC-014c | #14: to metrikker, ikke to PR-definitioner |
| R6:LOGIC-015b | falsk præmis: `AdjustTarget` har `slotId`+`dayId` |
| R6:LOGIC-016a | falsk præmis: `windowContaining` har dato-grænse og cap |
| R6:LOGIC-016b | falsk præmis: matcher på id, ikke dayType |
| R6:LOGIC-017a | falsk præmis: switch skriver kun lokal `visibleState` |
| R6:LOGIC-017b | falsk præmis: `getDefaultTarget(FOREARMS)=4` |
| R6:LOGIC-018c | falsk præmis: `relativeStrength` forbruges i `ProgressScreen.kt` |
| R6:LOGIC-019a | falsk præmis: gem kun via "Save note", discard-dialog findes (`LocalDate.now()`-resten → R6:LOGIC-018d) |
| R6:LOGIC-019b | lav værdi: udvidet-tilstand mistes kun ved rotation |
| R6:UX-001c | #92e: ingen Haze |
| R6:DS-001 | falsk præmis (Haze bruges på BottomNavBar) + #92e |
| R6:UX-002a | #66/#76: sletning med bekræftelse uden undo holder |
| R6:UX-002c | #86e: advarsel om ufærdige sæt ved Finish bevares |
| R6:UX-003b | [UMÅLT] autofokus = runtime, ingen layoutrettelse; ikke målbart uden telefon (#93.4) |
| R6:UI-004a | bundpadding findes (`96.dp + LocalBottomBarPadding`); FAB-mønster normalt |
| R6:UI-005b | #47: overskridelse neutral er bevidst |
| R6:UI-009b | bevidst: "Navnet måles før udstyret" (UI-03) |
| R6:UI-010b | falsk præmis: `hasActiveWorkout` kræver `!isCompleted` |
| R6:UI-011b | [UMÅLT] 360dp "Week X of Y"; ingen rettelse rører layoutet; ikke målbart uden telefon (#93.4) |
| R6:UI-012e | [UMÅLT] batch-add-rute; ingen rettelse rører den; ikke målbart uden telefon (#93.4) |
| R6:UI-013b | #72/#76: Clear all med error + bekræftelse |
| R6:UI-013c | falsk præmis: chip-rækken har allerede fade edges |
| R6:DS-002a | #70/#51: `SelectedOutline = primary` |
| R6:DS-005a | #74: `CardBorder` i begge temaer |
| R6:DS-005b | #20/#26: tavlen (16/800) er facit |
| R6:A11Y-002b | falsk præmis (målt 4,36:1 / 3,26:1, ikke 2,55) |
| R6:A11Y-006a | DESIGN grundregel 3 (#20): færdige sæt dæmpet med vilje ≥4,5:1; ≥7:1-krav afvist |
| R6:A11Y-006b | falsk præmis: prikken er allerede `primary`; neutralt sætnummer bevidst |
| R6:TEST-001a | falsk præmis: bevidst fixture uden PR-liste |
| R6:TEST-001b | falsk præmis: `isPerSide` findes ikke |
| R6:TEST-001c | "active" uden numpad er reel tilstand; fokus-varianter findes |
| R5:LOGIC-003b | #2a/#92c: RPE forudfyldes |
| R5:LOGIC-006a | #76/#92c: deload tæller 0 hårde sæt |
| R5:LOGIC-029 | #83 RD-R2: ingen eksisterende formel ændres |
| R5:UX-029-b | falsk præmis: advarsel kræver `expectsLowerVolume` og fald |
| R5:UI-008 | format-del falsk (`ScaffoldBars.kt:178-205`); afstand [UMÅLT] uden layoutrettelse, ikke målbart uden telefon (#93.4); #89 ingen "Rest"-label |

## Byg

| Spor | ID(er) | hvad bygges | fase | filer | status |
|---|---|---|---|---|---|
| S01A b1 | R5:LOGIC-001 | ingen auto-finish; eksponér "alle sæt logget" til baren (#92a) | 1 | `WorkoutSessionToggle.kt:121`, `WorkoutSessionLogic.kt` | [LUKKET 2026-10-29 — bølge 1] |
| S01A b1 | R5:LOGIC-002 | bevar loggede sæt ved swap (ny PlannedExercise) + undo-event | 1 | `LoggingRepository.kt:70-105`, `WorkoutSessionViewModel.kt` | [LUKKET 2026-10-29 — bølge 1] |
| S01A b1 | R5:LOGIC-003a, NY-H3-02 | afvis ✓ ved 0 kg for udstyr ≠ bodyweight, også på `isCompleted`-stien; scratch-sæt 0.0 kg | 1 | `WorkoutSessionLogic.kt:93`, `WorkoutSessionViewModel.kt:1090-1096,1441` | [LUKKET 2026-10-29 — bølge 1] |
| S01A b1 | R6:LOGIC-009a | numpad-base `set.weight ?: suggestedWeight ?: targetWeight ?: 0` (#93.2) | 1 | `WorkoutSessionInput.kt:200-210` (placeholder `ExerciseGridCard.kt:498`, `WorkoutSessionLogic.kt:95`) | [LUKKET 2026-10-29 — bølge 1] |
| S01A b1 | R6:LOGIC-005a | sæt `isRpeMissing` i DP-grenen når styrende sæt mangler RPE | 1 | `WorkoutSessionFinish.kt:251-274` (`PostSessionFlashScreen.kt:663` læser) | [LUKKET 2026-10-29 — bølge 1] |
| S01A b1 | R5:LOGIC-005, NY-H3-01 | `advanceToNextWeek`: fejl som UI-event (ikke kun `Log.e`) + undo-handling | 1 | `WorkoutSessionViewModel.kt:944-946,735-763` | [LUKKET 2026-10-29 — bølge 1] |
| S01B b2 (efter S01A, S06) | R6:LOGIC-002 (del) | send dagens åbne pas' sæt til RotationVolumeBar | 1 | `WorkoutSessionViewModel.kt:616` | [LUKKET 2026-10-29 — bølge 2] |
| S01B b2 | R5:LOGIC-009 (del) | slots med soft-slettet øvelse håndteres i slot-stien | 1 | `LoggingRepository.kt:324,399-403` | [LUKKET 2026-10-29 — bølge 2] |
| S01B b2 | R5:LOGIC-003c | fjern opdigtet "Plan: 8 reps @8" for scratch-øvelser | 2 | `WorkoutSessionViewModel.kt:1105-1113,1436-1447` | [LUKKET 2026-10-29 — bølge 3 (w3-d): scratch-tilføjelse skriver ingen strategi] |
| S01B b2 | R5:LOGIC-012 | PROGRESS kræver ≥ targetSets fuldførte, ellers HOLD | 2 | `ProgressionEngine.kt:175-183,211-221`, `WorkoutSessionFinish.kt` | [LUKKET 2026-10-29 — bølge 2] |
| S01B b2 | R5:LOGIC-021 | RPE 1-10 trin 0,5 ("65" → 6,5 el. afvis); vægt-echo > 500 kg/2× max | 2 | `WorkoutSessionInput.kt:13-14,57,108` | [LUKKET 2026-10-29 — bølge 2] |
| S01B b2 | R5:UX-012-a | gem activeInput i SavedStateHandle / commit ved sideskift | 2 | `WorkoutSessionViewModel.kt:400`, `WorkoutSessionInput.kt:181` | [LUKKET 2026-10-29 — bølge 2: commit ved sideskift] |
| S01B b2 | R5:UX-013 (del) | fra-vægt (`oldWeight`) i `NextSessionTargetUi` | 2 | `WorkoutSessionState.kt:57-68`, `WorkoutSessionFinish.kt` | [LUKKET 2026-10-29 — bølge 2] |
| S01B b2 | R5:LOGIC-010 (del) | vægtændringens retning i `NextSessionTargetUi` (ikke kun verdict) | 2 | `WorkoutSessionFinish.kt` (`ProgressionEngine.kt:264-269,333-334`) | [LUKKET 2026-10-29 — bølge 2] |
| S01B b2 | R5:UX-027 | hviletid pr. øvelse via prefs (ingen migration) | 3 | `WorkoutSessionViewModel.kt:357-359`, `WorkoutSessionToggle.kt:139` | [LUKKET 2026-10-29 — bølge 2] |
| S01B b2 | R6:LOGIC-016c | `_rotationWindow.value = null` i `program == null`-grenen | 3 | `WorkoutSessionViewModel.kt:595-599,615` | [LUKKET 2026-10-29 — bølge 2] |
| S02 b1 | R5:UX-003, R6:LOGIC-003a, R6:LOGIC-003d, R6:LOGIC-019c | uden program: "No workout yet" + "Create a program"; skjul tomme kilder; tom-tekst i TemplatePicker | 1 | `WorkoutCalendarComponents.kt:89-95,237-315` (`:270`), `WorkoutCalendarScreen.kt:699-720` (`:705,717`); kilde `WorkoutSessionViewModel.kt:128-135` | [LUKKET 2026-10-29 — bølge 1] |
| S02 b1 | R5:UX-002 | "Next up: dag" + primær "Start dag" via `nextDayTemplateId` | 1 | `WorkoutCalendarComponents.kt:89-95`, `WorkoutCalendarScreen.kt` | [LUKKET 2026-10-29 — bølge 1] |
| S02 b1 | R5:UX-001, R5:UX-007, R5:UI-006 | muskelbar som én linje "Chest 2/8 · Triceps 4/4" (#92e) | 1 | `WorkoutCalendarComponents.kt:168,197-220`, `WorkoutCalendarScreen.kt:505,634-646` | [LUKKET 2026-10-29 — bølge 1] |
| S02 b1 | R5:UI-005, R6:UX-001b | fjern datostribens legende og månedslinje (#92e) | 1 | `DateStrip.kt:70-76,177-205`, `WorkoutCalendarScreen.kt:~636` | [LUKKET 2026-10-29 — bølge 1] |
| S02 b1 | R5:UX-026, R6:UX-002b | fjern "Leave this session?" + `hasIncompleteSets`/`showJumpConfirm`; navngiv øvelsen i "Exercise deleted" | 1 | `WorkoutSessionScreen.kt:112-114,224-236`, `WorkoutCalendarScreen.kt:189-201` | [LUKKET 2026-10-29 — bølge 1] |
| S02 b1 | R5:UX-012-b | "partial"-markering i stedet for X + banner Finish/Discard | 2 | `DateStrip.kt:82,158-163`, `WorkoutCalendarScreen.kt` | [LUKKET 2026-10-29 — bølge 1] |
| S02 b1 | R5:LOGIC-030, R6:LOGIC-006b | slet Todays ekstra timer-collector (#93.1) | 2 | `WorkoutCalendarScreen.kt:131-135` (bliver: `IronLogScaffold.kt:187-191`) | [LUKKET 2026-10-29 — bølge 1: kalenderens collector er eneste 10 s-tick (scaffold har kun ALERT), ingen dublet] |
| S02 b2 (efter S01A) | R5:LOGIC-001 (del) | "All sets logged · Finish workout" udløses fra skærmen, ingen auto-finish | 1 | `WorkoutCalendarScreen.kt:435-444` | [LUKKET 2026-10-29 — bølge 2] |
| S02 b2 (efter S03) | R5:UX-011 (del) | numpad-konfig: RPE "Next" → "Log set", "Done" → "Close" | 2 | `WorkoutCalendarScreen.kt:788-812` | [LUKKET 2026-10-29 — bølge 2] |
| S02 b3 (efter S01B) | R5:LOGIC-012 (del) | dialogtekst uden "hard sets"-jargon | 2 | `WorkoutCalendarScreen.kt:473` | [LUKKET 2026-10-29 — bølge 3 (w3-a): hverdagstekst uden "hard sets"] |
| S02 b3 (efter S01B) | R5:UX-012-a (del) | commit aktivt input ved sideskift | 2 | `WorkoutCalendarScreen.kt:251` | [LUKKET 2026-10-29 — bølge 2: `WorkoutCalendarScreen.kt:874` commitActiveInput] |
| S03 b1 | R5:UI-001, R6:UI-001a, R6:UI-001b, R6:TEST-001e | wrap/autoSize fra fontScale > 1,0; prik i egen 8 dp-kolonne; assertion på "%" i 1,3×-golden (#93.4) | 1 | `WorkoutSetRowComponents.kt:76,~190-235` (`:193`), test `WorkoutSetRowScreenshotTest.kt:159-167` | [LUKKET 2026-10-29 — bølge 1] |
| S03 b1 | R5:UX-026 (del) | spring slettedialog over ved 0 loggede sæt | 1 | `ExerciseGridCard.kt:104,185-193` | [LUKKET 2026-10-29 — bølge 1] |
| S03 b1 | R5:DS-009, R6:DS-002c (del) | `SelectionMark` → `IronLogSelectableRow`; ens størrelse (26/28 dp) | 2 | `QuickExercisePickerSheet.kt:448,473-497` | [LUKKET 2026-10-29 — bølge 1] |
| S03 b1 | R5:UX-011 | `nextLabel`-parameter på numpad tages i brug | 2 | `CustomNumpad.kt:75` (`WorkoutSessionInput.kt:47-79`) | [LUKKET 2026-10-29 — bølge 1] |
| S03 b1 | R6:LOGIC-010a | flyt `lastLine` ud af `targetRx?.let` | 3 | `ExerciseGridCard.kt:276,307` | [LUKKET 2026-10-29 — bølge 1] |
| S03 b1 | R6:UI-009a | vægt på `presetLabel` i stedet for `targetRx` | 3 | `ExerciseGridCard.kt:~312-330` | [LUKKET 2026-10-29 — bølge 1] |
| S03 b1 | R6:UI-010a | neutral chip for "Done" i sletetilstand | 3 | `ExerciseGridCard.kt:~524-526` | [LUKKET 2026-10-29 — bølge 1] |
| S03 b1 | R5:DS-008 | én formatter for mål/plan-tekster | 3 | `WorkoutPageBuilders.kt:49,77-88`, `ExerciseGridCard.kt:268-275` | [LUKKET 2026-10-29 — bølge 3 (w3-d): `formatSetTarget` eneste formatter, også AI-eksport] |
| S03 b1 | NY-H2-03 (del) | "Delete exercise?" siger at historik bevares (soft delete) | 3 | `ExerciseGridCard.kt:185` | [LUKKET 2026-10-29 — bølge 1] |
| S03 b1 | R5:A11Y-002, R6:A11Y-005c | log-knap-label med sætnummer/vægt/RPE; fjern barnets cd (behold stateDescription) | 3 | `WorkoutSetRowComponents.kt:~333-358,485-492,99-100` | [LUKKET 2026-10-29 — bølge 1] |
| S03 b1 | R5:UX-015 | "Show all muscles", formatér muskelnavn, knaptekst | 3 | `QuickExercisePickerSheet.kt:~266-269,~344-352,168-170` | [LUKKET 2026-10-29 — bølge 1] |
| S03 b2 (efter S01A) | R5:LOGIC-002 (del) | swap-dialog (min.) + undo-snackbar | 1 | `ExerciseGridCard.kt` | [LUKKET 2026-10-29 — bølge 2] |
| S04A b1 | R6:UX-003a | `isDirty`; ellers `onDismiss()` direkte | 1 | `PostWorkoutSurveySheet.kt:75-106` | [LUKKET 2026-10-29 — bølge 1] |
| S04A b1 | R5:UX-028-b, R6:UX-003c | slet "Max effort" (behold "Maximal"); nævn bodyweight i rækken | 1 | `PostWorkoutSurveySheet.kt:169-171`, `PostSessionFlashScreen.kt:717` | [LUKKET 2026-10-29 — bølge 1] |
| S04A b1 | R5:LOGIC-011, R6:LOGIC-005c | vis `kg × reps` på Next time-kortet | 2 | `PostSessionFlashScreen.kt:644-654` (reps sat `WorkoutSessionFinish.kt:327`) | [LUKKET 2026-10-29 — bølge 1] |
| S04A b1 | R5:LOGIC-019 | skjul "Top lift" uden positivt delta (el. "Closest to best") + golden | 2 | `AnalyticsCalculator.kt:178-182`, `PostSessionFlashScreen.kt:385-389,410-413` | [LUKKET 2026-10-29 — bølge 1] |
| S04A b1 | R5:LOGIC-020 | ét bånd (±0,25); procent flyttes til RPE-flisen | 2 | `PostSessionFlashScreen.kt:97,228-233,312-316`, `AnalyticsCalculator.kt:101` | [LUKKET 2026-10-29 — bølge 1] |
| S04A b1 | R5:A11Y-003, R6:UI-002a | navn `maxLines=2`, verdict bliver på linjen (#90); Roborazzi-fixture 1,3× (#93.4) | 2 | `PostSessionFlashScreen.kt:~625-653` | [LUKKET 2026-10-29 — bølge 1] |
| S04A b1 | R5:UX-028-a | vis/forudfyld survey-værdier, kan ryddes | 3 | `PostWorkoutSurveySheet.kt:78`, `PostSessionFlashScreen.kt:717` | [LUKKET 2026-10-29 — bølge 1] |
| S04A b1 | R5:UX-014 | én "Records"-overskrift; slet de to block/all-time-sætninger | 3 | `PostSessionFlashScreen.kt:356-360,372-389,422` | [LUKKET 2026-10-29 — bølge 1] |
| S04A b1 | R5:UX-029-a | Export CSV til overflow, slet "Advances program"-chip, "Session n of m this week" | 3 | `PostSessionFlashScreen.kt:173,525,539` | [LUKKET 2026-10-29 — bølge 1] |
| S04A b1 | R5:UI-002, R6:UI-002b | `Arrangement.spacedBy(12.dp)`; metrics-rækken ned | 3 | `PostSessionFlashScreen.kt:254-256,345-351` | [LUKKET 2026-10-29 — bølge 1] |
| S04A b1 | R5:TEST-001 | slet død `noSetsRecorded`-gren + golden `post-session-report-no-sets*` | 3 | `PostSessionFlashScreen.kt:241` (`WorkoutSessionFinish.kt:194-201,454`) | [LUKKET 2026-10-29 — bølge 1] |
| S04B b2 (efter S01A) | R5:LOGIC-005 (del) | "Now <block> week N · Undo" efter skift + fejl som snackbar | 1 | `PostSessionFlashScreen.kt:131,503` | [LUKKET 2026-10-29 — bølge 2] |
| S04B b2 (efter S06) | R5:LOGIC-013 (del) | brug fælles PR-funktion | 2 | `AnalyticsCalculator.kt` | [LUKKET 2026-10-29 — bølge 2] |
| S04B b3 (efter S01B) | R5:LOGIC-010 | ikon følger vægtændring, ellers "=" + "weight held" | 2 | `PostSessionFlashScreen.kt:728-757,659` | [LUKKET 2026-10-29 — bølge 3 (w3-a): retningsikon fra `direction`] |
| S04B b3 (efter S01B) | R5:UX-013 | "100 → 102.5 kg"; editor udskydes | 2 | `PostSessionFlashScreen.kt:~632-640,604` | [LUKKET 2026-10-29 — bølge 3 (w3-a): "100 → 102.5 kg × 5"] |
| S05 b1 | R5:UX-008, R5:A11Y-001, R6:UX-001a, R6:A11Y-001 | FinishWorkoutBar skjult før første sæt og mens numpad er åben (#92e) | 1 | `N/IronLogScaffold.kt:195,321-345,461`, `N/ScaffoldBars.kt:~60-80` | [LUKKET 2026-10-29 — bølge 1] |
| S05 b1 | R6:LOGIC-007a | `onTaskRemoved` kalder ikke `stopTimer()` | 1 | `WorkoutTimerService.kt:261-265` | [LUKKET 2026-10-29 — bølge 1] |
| S05 b1 | R6:LOGIC-007b | AUDIOFOCUS_LOSS stopper kun lyden | 1 | `WorkoutTimerService.kt:174-177` | [LUKKET 2026-10-29 — bølge 1] |
| S05 b1 | R5:UX-009, R6:LOGIC-006a | hent TimerManager uden `logViewModel`; RestTimerBar på alle faner mens pas aktivt (#93.1) | 2 | `N/IronLogScaffold.kt:100-113,165-167` | [LUKKET 2026-10-29 — bølge 1] |
| S05 b1 | R5:DS-002 | én rod-header; Settings samme sted på alle faner | 2 | `CompactIndustrialTopBar.kt:36,41`, `IronLogScreenHeader.kt:28-36`, `N/IronLogScaffold.kt:445` | [LUKKET 2026-10-29 — bølge 3 (w3-f): `IronLogRootHeader`, Settings yderst på alle faner] |
| S05 b1 | R5:UX-010 | tryk på valgt fane: `popBackStack(route, false)` | 3 | `N/IronLogScaffold.kt:562` | [LUKKET 2026-10-29 — bølge 1] |
| S05 b1 | R5:A11Y-009, R6:A11Y-005a | `contentDescription = null` på nav-ikon | 3 | `N/IronLogScaffold.kt:566,571-583` | [LUKKET 2026-10-29 — bølge 1] |
| S05 b1 | R5:A11Y-010, NY-H5-03 | `heading()` i headere; labels på "+30", "Skip", tidsaflæsning (liveRegion) | 3 | `CompactIndustrialTopBar.kt`, `IronLogScreenHeader.kt`, `N/ScaffoldBars.kt:196-213` | [LUKKET 2026-10-29 — bølge 1] |
| S05 b2 (efter S01A) | R5:LOGIC-001 (del) | FinishWorkoutBar-tekst "All sets logged · Finish workout" | 1 | `N/ScaffoldBars.kt:~66-80` | [LUKKET 2026-10-29 — bølge 2] |
| S05 b2 (efter S15B) | R5:DS-007 (del) | timer-knapper på fælles sekundær stil | 2 | `N/ScaffoldBars.kt:238-246` | [LUKKET 2026-10-29 — bølge 3 (w3-e): timerknapper på IronLogSecondaryButton] |
| S05 b2 (efter S15A) | R6:DS-004 (del) | rå `8.sp` → token | 3 | `N/IronLogScaffold.kt:581` | [LUKKET 2026-10-29 — bølge 2] |
| S06 b1 | R6:LOGIC-002 | tæl dagens åbne pas' gennemførte sæt med | 1 | `AnalyticsDao.kt:12-36`, `AnalyticsRepository.kt:273` | [LUKKET 2026-10-29 — bølge 1] |
| S06 b1 | R5:LOGIC-008 (del) | persistér AI-undo i prefs | 1 | `UserPreferencesRepository.kt` | [LUKKET 2026-10-29 — bølge 1] |
| S06 b1 | R5:LOGIC-013 | én PR-funktion, kræv faktisk forbedring | 2 | `PrCalculator.kt:56-65`, `WorkoutDao.kt:594-609` (`OneRMCalculator.kt:17-22`) | [LUKKET 2026-10-29 — bølge 1] |
| S06 b1 | R5:LOGIC-015 | opvarmningsfilter (< 40 %) før laveste-reps-reglen; hierarki bevares (#14/#47) | 2 | `ActualRepPrCalculator.kt:8-25` (`AiReportEngine.kt:152`) | [LUKKET 2026-10-29 — bølge 1] |
| S06 b1 | R5:LOGIC-016 | ensret CORE-fallback i AI-eksport | 2 | `AnalyticsRepository.kt:276`, `AiExportDataLoader.kt:162-172` (`HardSetConstants.kt:15-20`) | [LUKKET 2026-10-29 — bølge 1] |
| S06 b1 | R5:LOGIC-022 | udelad tomme REST-rækker i `getDayTypesInRange` + sideindlæsning | 2 | `AnalyticsRepository.kt:240-250`, `WorkoutDao.kt:228-236` | [LUKKET 2026-10-29 — bølge 1] |
| S06 b1 | R5:LOGIC-023 | `seeded`-flag; seed ikke igen efter sletning | 2 | `DataSeeder.kt:15-22`, `MyMenuApp.kt:20`, `UserPreferencesRepository.kt` | [LUKKET 2026-10-29 — bølge 1] |
| S06 b1 | R5:LOGIC-007 (del) | nulstil `nextSessionTargetReps` når slot-reps ændres | 2 | `ProgramRepository.kt`/`WorkoutDao.kt` (`LoggingRepository.kt:416-419` læser) | [LUKKET 2026-10-29 — bølge 1] |
| S06 b1 | R6:LOGIC-018d, NY-H1-01 | injicér today/`TimeSource` i stedet for `LocalDate.now()` | 3 | `AnalyticsRepository.kt:198,237,356`, `ExerciseNotesSheet.kt:249` | [LUKKET 2026-10-29 — bølge 3 (w3-d): `ExerciseNotesSheet` uden default; alle kaldere sender today] |
| S06 b1 | R5:UX-027 (del) | prefs-nøgle for hviletid pr. øvelse | 3 | `UserPreferencesRepository.kt` | [LUKKET 2026-10-29 — bølge 1] |
| S07 b1 | R5:UX-006 | progress-rækker åbner nyt bundark pr. øvelse (seneste pas, e1RM-kurve, næste mål) (#92f) | 1 | `A/ProgressScreen.kt:200,433,735`, `A/AnalyticsViewModel.kt:111-112`, nyt ark | [LUKKET 2026-10-29 — bølge 1] |
| S07 b1 | R6:UX-005b | key-lift-vælger viser alle biblioteksøvelser, loggede øverst | 2 | `A/AnalyticsViewModel.kt:370-372`, `A/KeyLiftPickerSheet.kt:85` | [LUKKET 2026-10-29 — bølge 1] |
| S07 b1 | R6:UI-007b, NY-H2-02, R6:DS-004 (del) | KPI-fliser stables ≥1,5; ikke-skalerende gulv for `10.sp`; caption/knap `maxLines=2` | 2 | `A/ProgressScreen.kt:~411,~785,~838` | [LUKKET 2026-10-29 — bølge 1] |
| S07 b1 | R5:LOGIC-016 (del) | etiket "RPE ≥ 7 or unrated" | 2 | `A/ProgressScreen.kt:727` | [LUKKET 2026-10-29 — bølge 1] |
| S07 b1 | R5:UX-021 | skeln "ingen historik"/"intet i perioden"; fjern død `SelectExercise`-gren | 3 | `A/ProgressScreen.kt:142-146,165`, `A/AnalyticsViewModel.kt:128,474` | [LUKKET 2026-10-29 — bølge 1] |
| S07 b1 | R5:UX-022 | bekræftelses-snackbar efter bodyweight; flise i tom-tilstand | 3 | `A/ProgressScreen.kt:~199-200`, `A/AnalyticsViewModel.kt:548-554` (`RelativeStrength.kt:168-169`) | [LUKKET 2026-10-29 — bølge 1] |
| S07 b1 | R5:UX-023 | startværdi `existingKg ?: latestKg ?: 80.0` | 3 | `LogBodyweightSheet.kt:55,72-80` | [LUKKET 2026-10-29 — bølge 1] |
| S07 b1 | R5:A11Y-011 | tint@0,38 ved disabled; autosize på RecordBadge | 3 | `LogBodyweightSheet.kt:160-166`, `A/ProgressScreen.kt:678-698` | [LUKKET 2026-10-29 — bølge 1] |
| S07 b1 | R6:UI-013a | `weight(1f, fill=false)`/`heightIn(max)` på listen | 3 | `A/KeyLiftPickerSheet.kt:~97` | [LUKKET 2026-10-29 — bølge 1] |
| S07 b2 (efter S06) | R5:LOGIC-013 (del) | Progress bruger fælles PR-funktion | 2 | `A/AnalyticsViewModel.kt:293-298,326-329` | [LUKKET 2026-10-29 — bølge 2] |
| S07 b2 (efter S08B, S15B) | R5:LOGIC-017 (del), R5:DS-011 (del) | CTA følger valgt `ChartPeriod`; fælles `PeriodChips` | 2 | `A/ProgressScreen.kt:329-350,820-843`, `A/AnalyticsViewModel.kt:154-158` | [LUKKET 2026-10-29 — bølge 2] |
| S07 b2 (efter S05) | R5:DS-002 (del) | rod-header + Settings-placering | 2 | `A/ProgressScreen.kt:151,304` | [LUKKET 2026-10-29 — bølge 3 (w3-f): `IronLogRootHeader`, Settings yderst på alle faner] |
| S08A b1 | R5:LOGIC-014, R6:LOGIC-010b, NY-H1-02 | "assumes RPE 8" + ret kommentarer/doc og test-strenge; rør ikke `estimateLoad` | 1 | `AiReportEngine.kt:372-390`, `OneRMCalculator.kt:16,24` (`HardSetConstants.kt:11`) | [LUKKET 2026-10-29 — bølge 1] |
| S08A b1 | R5:LOGIC-018 | skalér kun nyeste uge; læs en rapport end-to-end (AGENTS §4) | 2 | `AiReportEngine.kt:220-257` | [LUKKET 2026-10-29 — bølge 1] |
| S08B b1 | R5:LOGIC-017, R6:LOGIC-014b | ét periodebegreb: 26 uger → `minusMonths(6)`, 52 → `minusYears(1)` i `initialDateRange` | 1 | `A/AiExportViewModel.kt:450-455`, `A/AiExportSections.kt:268-274,305` | [LUKKET 2026-10-29 — bølge 1] |
| S08B b1 | R5:DS-004 | forudfyld AI-listen fra key lifts når tom (sammenlægning afvist, #86a) | 2 | `A/AiExportViewModel.kt` (`UserPreferencesRepository.kt:62-63` læses) | [LUKKET 2026-10-29 — bølge 1] |
| S08B b1 | R5:LOGIC-031 | "Exercise notes logged during sessions" | 3 | `A/AiExportSections.kt:265` | [LUKKET 2026-10-29 — bølge 1] |
| S08B b1 | R5:UX-024 | ens titel "navn (dag)"; grå kort for uløselige | 3 | `A/AiExportSections.kt:590,618`, `A/AiExportViewModel.kt:559-562` | [LUKKET 2026-10-29 — bølge 1] |
| S08B b1 | R5:UX-025 | samtykketekst nævner noter/data | 3 | `A/AiExportScreen.kt:259` | [LUKKET 2026-10-29 — bølge 1] |
| S08B b1 | R6:UX-005c | fjern MetricHelpSheet + ?-knap; hard-set-linjen til Include metrics | 3 | `A/MetricHelpSheet.kt:~70-82`, `A/AiExportScreen.kt:240-241,437`, `A/AiExportSections.kt:238` | [LUKKET 2026-10-29 — bølge 1] |
| S08B b1 | R6:UI-008b | `padding(vertical=6.dp, horizontal=8.dp)` | 3 | `A/AiExportScreen.kt:~474-505` | [LUKKET 2026-10-29 — bølge 1] |
| S08B b1 | R6:UI-008c | fjern indre ramme (kort i kort); mål badge-kontrast før alpha | 3 | `A/AiExportSections.kt:457,540` | [LUKKET 2026-10-29 — bølge 1] |
| S08B b1 | R6:A11Y-005b | `.toggleable(value, role=Checkbox)` | 3 | `A/AiExportSections.kt:~548-570` | [LUKKET 2026-10-29 — bølge 1] |
| S08B b1 | R5:DS-010 (del), NY-H5-01 | fjern dobbelt haptik hos kalderen | 3 | `A/AiExportSections.kt:316,326` | [LUKKET 2026-10-29 — bølge 1] |
| S08B b2 (efter S06) | R5:LOGIC-008 | persistér undo + bekræftelseslinje | 1 | `A/AiExportViewModel.kt:83`, `A/AiExportSections.kt` | [LUKKET 2026-10-29 — bølge 2] |
| S08B b2 (efter S15B) | R5:DS-011 (del) | fælles `PeriodChips` | 3 | `A/AiExportSections.kt:309-333` | [LUKKET 2026-10-29 — bølge 2] |
| S09 b1 | R5:UX-004 | gem som "Untitled program" ved indhold, ellers Discard/Keep | 1 | `ProgramBuilderModel.kt:120,173`, `ProgramBuilderViewModel.kt:1092` | [LUKKET 2026-10-29 — bølge 1] |
| S09 b1 | R6:LOGIC-011a | numpad-rækkefølge SETS→REPS→WEIGHT→RPE | 2 | `ProgramBuilderViewModel.kt:511` | [LUKKET 2026-10-29 — bølge 1] |
| S09 b1 | R6:LOGIC-011b | spring låste felter over ved næste slot | 2 | `ProgramBuilderViewModel.kt:517-527` | [LUKKET 2026-10-29 — bølge 1] |
| S09 b1 | R6:LOGIC-011c | RPE-vagt (`PendingRpeCustom`) også ved Next | 2 | `ProgramBuilderViewModel.kt:395,443,488,511-545,562` | [LUKKET 2026-10-29 — bølge 1] |
| S09 b1 | NY-H4-01 | `isBlockSynced` kun for `BLOCK_DEFAULT`, ikke HIT (#93.3) | 2 | `ProgramBuilderViewModel.kt:408` (`ProgramRepository.kt:98-101`, `WorkoutPageBuilders.kt:133`) | [LUKKET 2026-10-29 — bølge 1] |
| S09 b1 | R6:LOGIC-013a | lille note før back-off-slot kobles til CUSTOM | 3 | `ProgramBuilderViewModel.kt:1157-1169` | [LUKKET 2026-10-29 — bølge 1] |
| S09 b1 | R5:UX-018 (del) | undo i stedet for bekræftelse ved uge/blok-skift | 3 | `ProgramBuilderViewModel.kt` | [LUKKET 2026-10-29 — bølge 1] |
| S09 b1 | R5:UX-031 | presets 6 → 4 valg kun i vælgeren; enum og gemte værdier uændrede (#94.3) | 3 | `ProgressionUtils.kt:60-61`, `ProgressionStrategy.kt:31-37`, `ProgramBuilderModel.kt` | [LUKKET 2026-10-29 — bølge 1] |
| S09 b2 (efter S06) | R5:LOGIC-007 (del) | nulstil `nextSessionTargetReps` ved redigering af slot-reps | 2 | `ProgramBuilderViewModel.kt:81-94` | [LUKKET 2026-10-29 — bølge 2: nulstilling i `ProgramRepository.kt:48-52` ved gem] |
| S10A b1 | R5:LOGIC-007, R6:UX-004a | kildeetiket "from last session"; samme `displayReps` i Sets-linje/Reps-info (feltet bevarer slot.reps); RPE uændret (#76, #90 K1) | 2 | `P/ProgramBuilderExerciseCard.kt:364,432,~475,481-487` | [LUKKET 2026-10-29 — bølge 1] |
| S10A b1 | R5:UX-016, R6:UX-004b | "Sets follow the block" kun ved BLOCK_DEFAULT; parentes kun når `blockLabel != null` (#93.3) | 2 | `P/ProgramBuilderExerciseCard.kt:101-105,366,458,485` | [LUKKET 2026-10-29 — bølge 1] |
| S10A b1 | R5:UX-017 | "Make active" i header (`onActivateProgram` kaldes); tilbage til ark efter Progression/Custom | 2 | `P/ProgramBuilderScreen.kt:92`, `P/ProgramBuilderExerciseCard.kt:222-238` (lambda `TrainingProgramNavHost.kt:110`) | [LUKKET 2026-10-29 — bølge 3 (w3-c): aktivering kalder nav-pop efter succes] |
| S10A b1 | R6:UI-007a | AddDayTab som sidste element i scroll-Row (#86d) | 2 | `P/ProgramBuilderDayTabs.kt:~135-168` | [LUKKET 2026-10-29 — bølge 1] |
| S10A b1 | R6:LOGIC-017c | ", rounded down" kun når afrunding ændrer vægten | 3 | `P/ProgramBuilderExerciseCard.kt:570-572` | [LUKKET 2026-10-29 — bølge 1] |
| S10A b1 | R6:LOGIC-018b | decimalseparator kun for WEIGHT og RPE | 3 | `P/ProgramBuilderScreen.kt:635` | [LUKKET 2026-10-29 — bølge 1] |
| S10A b1 | R6:UI-011c | fjern dobbelt "Add day" i tomtilstand | 3 | `P/ProgramBuilderDayTabs.kt:~121-127`, `P/ProgramBuilderScreen.kt:~436-446` | [LUKKET 2026-10-29 — bølge 1] |
| S10A b1 | R6:TEST-002b (del) | kun test: `program-builder-empty-dark` | 3 | `ProgramBuilderScreenshotTest.kt` | [LUKKET 2026-10-29 — bølge 1] |
| S10A b2 (efter S09) | R5:UX-004 (del) | Discard/Keep-dialog ved tomt navn | 1 | `P/ProgramBuilderScreen.kt` | [LUKKET 2026-10-29 — bølge 2] |
| S10B b1 | R5:LOGIC-004 | kun tekst: "Targets rise ×1.25 → ×1.40. Your sets don't change." (#77/#92c) | 2 | `P/ProgramBuilderAdvanceDialog.kt:60-67` | [LUKKET 2026-10-29 — bølge 1] |
| S10B b1 | R5:A11Y-005 (del), R6:UI-003a (del) | PreviewRow: etiket over værdi i stedet for fast `width(80.dp)` | 2 | `P/CustomProgressionBottomSheet.kt:374-395` | [LUKKET 2026-10-29 — bølge 1] |
| S10B b1 | R6:UI-003b | fade edges på chip-rækken | 3 | `P/CustomProgressionBottomSheet.kt` | [LUKKET 2026-10-29 — bølge 1] |
| S10B b1 | R5:LOGIC-025 | kun tekst: "back-offs @7 (counts as volume)"; formel uændret | 3 | `P/CustomProgressionBottomSheet.kt` (`ProgressionEngine.kt:102-111`) | [LUKKET 2026-10-29 — bølge 1] |
| S10B b1 | R6:LOGIC-013b | kun tekst: forklar topsæt uden back-offs ved 1 sæt (fil ikke angivet i H1) | 3 | `P/ProgramBuilderSheets.kt` (`ProgramBuilderViewModel.kt:1155-1160`) | [LUKKET 2026-10-29 — bølge 1] |
| S10B b1 | R5:UI-003 | PeriodizationBand som ikke-trykbar tidslinje | 3 | `P/ProgramBuilderSheets.kt:726-772` | [LUKKET 2026-10-29 — bølge 1] |
| S10B b1 | R5:UX-031 (del) | ret "in its row menu"-henvisning | 3 | `P/ProgramBuilderSheets.kt:647` | [LUKKET 2026-10-29 — bølge 1] |
| S10B b1 | R6:LOGIC-018a | LUKKET (#94.1) | 3 | `P/CustomProgressionBottomSheet.kt:124,366-369` | [LUKKET 2026-10-29 — #94.1] |
| S10B b2 (efter S09) | R5:UX-018 | fjern bekræftelsesdialog i builder + undo-snackbar | 3 | `P/ProgramBuilderAdvanceDialog.kt:19-23`, `P/ProgramBuilderSheets.kt:~660` | [LUKKET 2026-10-29 — bølge 2] |
| S11 b1 | R6:LOGIC-003b | spring aktiver-dialog over når intet program er aktivt | 2 | `TrainingProgramListViewModel.kt:66-68` (`TrainingProgramListScreen.kt:197-203`) | [LUKKET 2026-10-29 — bølge 1] |
| S11 b1 | R5:LOGIC-024 | næste rotationsdag for aktivt program, ellers drop linjen | 2 | `P/TrainingProgramListScreen.kt:128-137` | [LUKKET 2026-10-29 — bølge 1] |
| S11 b1 | R6:LOGIC-003c | slet død skrivning af `selected_program_id` | 3 | `TrainingProgramNavHost.kt:84` | [LUKKET 2026-10-29 — bølge 1] |
| S11 b1 | R6:UI-004b | recency `maxLines=2`/FlowRow | 3 | `P/TrainingProgramListScreen.kt:~518-523` | [LUKKET 2026-10-29 — bølge 1] |
| S11 b1 | R6:UI-011d | kortet klikbart til `onEdit` | 3 | `P/TrainingProgramListScreen.kt:489-495,618` | [LUKKET 2026-10-29 — bølge 1] |
| S11 b1 | R5:UI-009 | to metalinjer; fjern "Inactive"-pille og menu-Activate | 3 | `P/TrainingProgramListScreen.kt:105-134,505-540,573,604,723` | [LUKKET 2026-10-29 — bølge 1] |
| S11 b2 (efter S08B) | R5:LOGIC-017 (del) | send `ChartPeriod`-datoer, ikke uger | 2 | `TrainingProgramNavHost.kt` | [LUKKET 2026-10-29 — bølge 4 (w4-g2): ruten bærer fromDate/toDate] |
| S11 b2 (efter S05) | R5:DS-002 (del) | rod-header | 2 | `P/TrainingProgramListScreen.kt:248` | [LUKKET 2026-10-29 — bølge 3 (w3-f): `IronLogRootHeader`, Settings yderst på alle faner] |
| S12 b1 | R5:LOGIC-006b, R6:LOGIC-012 | neutral deload-linje uden advarselsikon/farve; "Under band" ligeså (#92c) | 2 | `V/VolumeCockpitScreen.kt:569-611`, `V/LedgerRowView.kt:99`, evt. `VolumeCockpitViewModel.kt` (`VolumeCockpitPanels.kt:383-396`) | [LUKKET 2026-10-29 — bølge 1] |
| S12 b1 | R5:UI-004, R6:UI-005a | bånd som lys zone/2 dp kløft (målt 1,14:1 lys, 1,22:1 mørk); behold `bandEdge` | 2 | `V/LedgerRowView.kt:106,147-153` | [LUKKET 2026-10-29 — bølge 1] |
| S12 b1 | R5:UX-019, R6:UI-011a | slet Block Status, omdøb "Block ×", drop "Cycle n/m"; golden `volume-cockpit-empty-dark` genses | 2 | `V/VolumeCockpitPanels.kt:270-290`, `V/VolumeCockpitScreen.kt:353`, `CycleStrip.kt:~200,259` | [LUKKET 2026-10-29 — bølge 1] |
| S12 b1 | R6:UI-014c | NBSP i "week 1" | 3 | `V/VolumeCockpitPanels.kt:~408` | [LUKKET 2026-10-29 — var bygget (NBSP i alle tre grene, byte-søgt af reviewer)] |
| S12 b1 | R6:UI-006a, R6:UI-006b | titel `maxLines=2`; Roborazzi-fixture 1,3× for titel+undertitel (#93.4) | 3 | `MuscleTargetEditorSheet.kt:~263-280` | [LUKKET 2026-10-29 — bølge 1] |
| S12 b1 | R5:UX-030 | kun tekst: ét begreb "per rotation" vs "weekly" | 3 | `MuscleTargetEditorSheet.kt:183,326`, `ProgramBuilderVolumeCard.kt:78`, `V/VolumeCockpitScreen.kt:279` | [LUKKET 2026-10-29 — bølge 3 (w3-e): baseline sets/week, mål per rotation] |
| S12 b1 | R6:TEST-002a | kun test: `Surface(background)` i `cycle-strip-13-dark` | 3 | `CycleStripTest.kt:~144-149` | [LUKKET 2026-10-29 — bølge 1] |
| S12 b1 | R5:TEST-002, R6:TEST-002b (del) | kun test: fake `VolumeCockpitEditorHost` i goldens; omdøb `volume-cockpit-empty`; mørke loading-tavler (#74) | 3 | `VolumeCockpitScreenshotTest.kt:86`, `VolumeCockpitStatesScreenshotTest.kt:36,66`, `DataStatesScreenshotTest.kt:310,327` | [LUKKET 2026-10-29 — bølge 1] |
| S12 b2 (efter S15B) | R5:A11Y-004 (del) | Baselines-arkets `StepButton` på fælles stepper | 2 | `MuscleTargetEditorSheet.kt:300-310` | [LUKKET 2026-10-29 — bølge 2] |
| S12 b2 (efter S15A) | R6:DS-004 (del) | rå sp → token | 3 | `V/VolumeCockpitPanels.kt:328` | [LUKKET 2026-10-29 — bølge 2] |
| S13A b1 | R5:UX-005 | "Create exercise" i valgtilstand + auto-valg af ny id; bekræft tilbage | 1 | `X/ExerciseLibraryScreen.kt:188-192,294,361`, `ExerciseLibraryViewModel.kt` | [LUKKET 2026-10-29 — bølge 1] |
| S13A b1 | R6:LOGIC-015a | max-e1RM på gruppe og pr. brand (#87a) | 2 | `X/ExerciseLibraryList.kt:405-461`, `X/BrandPickerBottomSheet.kt`, `ExerciseLibraryViewModel.kt` | [LUKKET 2026-10-29 — ophævet af #96 (ingen e1RM på biblioteksrækker)] |
| S13A b1 | R6:DS-002c | `SelectionIndicator` → `IronLogSelectableRow` | 2 | `X/ExerciseLibraryList.kt:327` (`C/IronLogBottomSheet.kt` uændret) | [LUKKET 2026-10-29 — bølge 1] |
| S13A b1 | R5:UI-011, R6:UI-012f | US-stavning ("Favorite"), "No brand" | 3 | `X/ExerciseLibraryList.kt:~273-274`, `X/ExerciseLibraryScreen.kt:~350-351`, `X/BrandPickerBottomSheet.kt:161,219,265` | [LUKKET 2026-10-29 — bølge 1] |
| S13A b1 | R5:UI-010, R6:UI-008a | stjerneboks kun ved favorit / undertitel på titlens kant | 3 | `X/ExerciseLibraryList.kt:269-286,438-460` | [LUKKET 2026-10-29 — bølge 1] |
| S13A b1 | R6:UI-012a | header-antal = rækker (+ varianter) | 3 | `X/ExerciseLibraryList.kt:71-76` | [LUKKET 2026-10-29 — bølge 1] |
| S13A b1 | R6:UI-012c | skjul FAB ved `loadFailed` | 3 | `X/ExerciseLibraryScreen.kt:~295-303` | [LUKKET 2026-10-29 — bølge 1] |
| S13A b1 | R5:UX-032 | titel = øvelsesnavn; Done kun i valgtilstand | 3 | `X/BrandPickerBottomSheet.kt:117-130` | [LUKKET 2026-10-29 — bølge 1] |
| S13A b1 | R5:UX-033 | undertekst med aktive filtre ved 0 træf | 3 | `X/ExerciseLibraryScreen.kt:~277,358-361` | [LUKKET 2026-10-29 — bølge 1] |
| S13A b1 | R5:A11Y-007, R6:UI-012b, R6:A11Y-005d | muskelchip `Role.DropdownList` (semantics hos kalder); fjern/omdøb "Options"/⋮; stjerne-label "Favorite" på gruppe (brand-del afvist) | 3 | `X/ExerciseLibraryScreen.kt:244-258`, `X/ExerciseLibraryList.kt:~436-450` | [LUKKET 2026-10-29 — bølge 1] |
| S13A b1 | R5:DS-010, NY-H5-01 | fjern dobbelt haptik hos kalderne | 3 | `X/ExerciseLibraryScreen.kt:247,264,281` (`ChipColors.kt:88-90` bliver) | [LUKKET 2026-10-29 — bølge 1] |
| S13A b1 | R5:A11Y-006 | `toggleable(role=Checkbox)` + valgt i semantik (via modifier; `IronLogRows.kt:131-137` kun hvis nødvendigt → efter S15A) | 3 | `X/ExerciseLibraryList.kt` | [LUKKET 2026-10-29 — bølge 1] |
| S13B b2 (efter S14) | R5:LOGIC-009 (del), R5:LOGIC-032 (del), R6:UX-005a (del) | én slettedialog med programantal + undo; samme regel som editoren | 1 | `X/ExerciseLibraryScreen.kt:326`, `X/ExerciseLibraryList.kt:244-262`, `X/BrandPickerBottomSheet.kt:215-310`, `ExerciseLibraryViewModel.kt` | [LUKKET 2026-10-29 — bølge 2] |
| S13B b2 (efter S15A) | R5:A11Y-008 | lange navne ved stor skrift; fixture med 28-tegns navn | 3 | `X/ExerciseLibraryList.kt`, test `ExerciseLibraryScreenshotTest.kt:72` | [LUKKET 2026-10-29 — bølge 2] |
| S13B b2 (efter S05) | R5:DS-002 (del) | rod-header + Settings-placering | 2 | `X/ExerciseLibraryScreen.kt:209,495` | [LUKKET 2026-10-29 — bølge 3 (w3-f): `IronLogRootHeader`, Settings yderst på alle faner] |
| S14 b1 | R5:LOGIC-009, R5:LOGIC-032, R6:UX-005a, NY-H2-03 | ét sletteflow: `getExerciseUsageCount` tages i brug, undo; én regel (R5:LOGIC-032: alle må slettes; bekræftet #94.2); "cannot be undone" rettes (soft delete) | 1 | `EditExerciseScreen.kt:111,156`, `EditExerciseViewModel.kt`, `ExerciseRepository.kt`, `ExerciseDao.kt:81` | [LUKKET 2026-10-29 — bølge 1] |
| S14 b1 | R5:UX-020, R6:UI-012d | to rækker Primary/Secondary (max 2), ingen auto-promovering; slet døde `setPrimaryMuscle`/`toggleSecondaryMuscle` | 2 | `EditExerciseViewModel.kt:91-113,136-148,193`, `EditExerciseScreen.kt` | [LUKKET 2026-10-29 — bølge 1] |
| S14 b1 | R5:LOGIC-028 | brand/udstyrsskift på øvelse med historik: "Rename"/"Save as new" | 2 | `EditExerciseViewModel.kt:247-260`, `ExerciseDao.kt:71-72`, `ExerciseRepository.kt`, `EditExerciseScreen.kt` | [LUKKET 2026-10-29 — bølge 1] |
| S14 b1 | R5:LOGIC-026 | sammenlign/vis brand via `brandDisplayName`; migrér seed én gang | 3 | `EditExerciseScreen.kt:88-92,547`, `EditExerciseViewModel.kt:74`, `ExerciseSeedData.kt:67,149` (`BrandPickerBottomSheet.kt:66` læses) | [LUKKET 2026-10-29 — bølge 1: normaliseres ved visning via `brandDisplayName`; seed uændret] |
| S14 b1 | R5:LOGIC-027 | kun tekst: "Machine default" | 3 | `EditExerciseScreen.kt:350-351` | [LUKKET 2026-10-29 — bølge 1] |
| S14 b1 | R5:UI-011 (del) | "Standard / custom" → "No brand"; "Brand & weight step" | 3 | `EditExerciseScreen.kt:353,366,500,544` | [LUKKET 2026-10-29 — bølge 1] |
| S14 b1 | R5:DS-010 (del) | fjern dobbelt haptik | 3 | `EditExerciseScreen.kt:332,414` | [LUKKET 2026-10-29 — bølge 1] |
| S15A b1 | R5:UI-007 | ét kortmiddel i lyst tema (default i komponenten; kaldere uændret) | 2 | `Theme.kt:371`, `IndustrialSectionCard.kt:35-45` | [LUKKET 2026-10-29 — bølge 1] |
| S15A b1 | R6:DS-004, R5:DS-005, NY-H2-02 | typografi-tokens for rå sp (leveres først; dele i S05/S07/S12) | 3 | `Theme.kt:246-257`, `C/IronLogRows.kt:165,299` | [LUKKET 2026-10-29 — bølge 1] |
| S15A b1 | R5:DS-006, NY-H5-02 | slet kun `blockAccentContent`; behold `GroupShape` og #70-roller | 3 | `Theme.kt:414` | [LUKKET 2026-10-29 — bølge 1] |
| S15A b1 | R6:A11Y-003, NY-H2-01 | handle-alpha ≥ 0,70 (målt: 0,65 giver kun 2,98:1 lys) | 3 | `C/IronLogBottomSheet.kt:134` (`Theme.kt:301`) | [LUKKET 2026-10-29 — bølge 1] |
| S15A b1 | R6:A11Y-004b | padding uden for `size(48.dp)` | 3 | `C/IronLogRows.kt:~315-323` | [LUKKET 2026-10-29 — bølge 1] |
| S15A b1 | R6:UI-014a | `maxLines = 3` | 3 | `C/IronLogSettingRow.kt:76` | [LUKKET 2026-10-29 — bølge 1] |
| S15A b1 | R5:A11Y-008 (del) | `maxLines=2` ved stor skrift | 3 | `C/IronLogRows.kt:274-288` | [LUKKET 2026-10-29 — bølge 1] |
| S15B b1 | R5:A11Y-005, R6:UI-003a, R6:A11Y-004a | ikke-skalerende `minFontSize`-gulv; stabl footerknapper ved fontScale ≥ 1,5; Roborazzi-fixture 2,0× (#93.4) | 2 | `C/IronLogButtons.kt:108,170,179-215` | [LUKKET 2026-10-29 — bølge 1] |
| S15B b1 | R5:DS-007 | én sekundær knapstil og én primær form | 2 | `C/IronLogButtons.kt:54,66,236`, `C/IronLogConfirmDialog.kt:72,90-101`, `C/IndustrialStepper.kt:134` | [LUKKET 2026-10-29 — bølge 3 (w3-e): dialog på sekundærknap, tertiær PillShape] |
| S15B b1 | R5:A11Y-004, R6:A11Y-002a | stepper i hvile: `outline`-ramme ≥3:1 / `surfaceBright`, ikke dobbelt tone ved tryk (målt 2,08/2,79:1) | 2 | `C/IndustrialStepper.kt:80,134-152` | [LUKKET 2026-10-29 — bølge 1] |
| S15B b1 | R6:A11Y-002c | `textAlign = Center` på label | 3 | `C/IndustrialStepper.kt:~95-103` | [LUKKET 2026-10-29 — bølge 1] |
| S15B b1 | R6:A11Y-004c | `heightIn(min)` kun på klik-varianten | 3 | `C/ProgressionPresetTag.kt:~25-45` | [LUKKET 2026-10-29 — bølge 1] |
| S15B b1 | R6:DS-002b | fjern død `multiSelect`; behold pill (#29) | 3 | `C/ChipColors.kt:66`, `C/FlowChipGroup.kt:19,34` | [LUKKET 2026-10-29 — bølge 1] |
| S15B b1 | R5:DS-011 | fælles `PeriodChips` (dele i S07/S08B) | 3 | `C/ChipColors.kt` | [LUKKET 2026-10-29 — bølge 1] |
| S16 b1 | R5:UI-012 | én backup-tekstfunktion; CRITICAL i `error`-farve | 3 | `WorkoutSessionComponents.kt:131-158` (tjek at filen ikke indgår i VM-delingen, ellers efter S01), `BackupScreen.kt:116,131`, `S/settings/SettingsScreen.kt:212` | [LUKKET 2026-10-29 — bølge 1] |
| S16 b1 | R5:DS-012 | `color=onSurface` på korttitler | 3 | `SettingsScreen.kt:105-109`, `BackupScreen.kt:515` | [LUKKET 2026-10-29 — bølge 1] |
| S16 b1 | R6:UI-014b | fjern række-ikonet; Roborazzi-fixture 2,0× (#93.4) | 3 | `BackupScreen.kt:295,306` | [LUKKET 2026-10-29 — bølge 1] |
| S16 b1 | R5:UX-035 | kun tekst: advarslen nævner indstillinger/muskelmål | 3 | `BackupScreen.kt:299,312,319,401,417` | [LUKKET 2026-10-29 — bølge 1] |
| S16 b1 | R5:UX-034 | kun tekst: undertitel for AI Coach Studio | 3 | `SettingsScreen.kt:~235-238` | [LUKKET 2026-10-29 — bølge 1] |
| S16 b1 | R6:A11Y-005a (del) | `toggleable` på rækken; Switch uden egen cd | 3 | `SettingsScreen.kt:~163,~198` | [LUKKET 2026-10-29 — bølge 1] |
| S16 b2 (efter S05) | R5:DS-002 (del) | rod-header | 2 | `SettingsScreen.kt:81` | [LUKKET 2026-10-29 — bølge 3 (w3-f): `IronLogRootHeader`, Settings yderst på alle faner] |
| S17 b1 | R6:TEST-001d, R5:TEST-004 | kun test: `NumpadSample` som produktion (`onCancel`, "KG", "· Set N", Next/Done) | 3 | `DesignSystemScreenshotTest.kt:181-196`, `TrainingBarsScreenshotTest.kt` | [LUKKET 2026-10-29 — bølge 1] |
| S17 b1 | R5:TEST-003 | kun test: rigtig `aiPrompt`; `import-empty` lys variant | 3 | `SheetCoverageScreenshotTest.kt:45,110-116`, `AiCoachStudioScreenshotTest.kt:207` | [LUKKET 2026-10-29 — bølge 1] |
| S18 b1 (orkestrator) | R5:DS-001 | kun tekst: DESIGN.md beskriver tre blå roller (SelectedOutline-del afvist, #70/#76) | 2 | `DESIGN.md` | [LUKKET 2026-10-29 — S18: DESIGN.md tre blå roller (+ SelectedOutline som kantrolle)] |
| S18 b1 (orkestrator) | R5:DS-003 | kun tekst: DESIGN.md rettes til koden (#20, #87c, #86e) | 3 | `DESIGN.md` | [LUKKET 2026-10-29 — S18: DESIGN.md rettet til koden (PillShape, Haze, datostribe-ikoner, footerTopEdge, skriftgulve)] |

## Tælling

| Mål | Antal |
|---|---|
| Fund i alt (ID'er) | 248 = 237 tabelrækker (H1 46, H2 79, H3 35, H4 38, H5 39) + 11 nye kandidater |
| Lukket uden byg | 45 |
| Byg-ID'er | 203 (heraf 2 dubletter R6:A11Y-001/A11Y-004a slået sammen) |
| Byg-fund efter sammenlægning (rækker med mindst ét ID uden `(del)`) | 152 (af 193 byg-rækker) |
| — fase 1 | 25 |
| — fase 2 | 48 |
| — fase 3 | 79 |
| Del-rækker (samme fund, andet spors fil) | 41 |
| Spor | 18 (S01–S18); S01, S04, S08, S10, S13, S15 delt i A/B = 24 delspor, største 12 rækker |
| Åbne valg i rækkerne | R6:LOGIC-018a (byg/luk), R5:LOGIC-032 vs R6:UX-005a (sletteregel) |

| Bølge | Spor (indbyrdes uden fælles filer) |
|---|---|
| 1 | S01A, S02 b1, S03 b1, S04A, S05 b1, S06, S07 b1, S08A, S08B b1, S09 b1, S10A b1, S10B b1, S11 b1, S12 b1, S13A, S14, S15A, S15B, S16 b1, S17, S18 |
| 2 | S01B, S02 b2, S03 b2, S04B b2, S05 b2, S07 b2, S08B b2, S09 b2, S10A b2, S10B b2, S11 b2, S12 b2, S13B, S16 b2 |
| 3 | S02 b3, S04B b3 (begge efter S01B) |

## H6 — åbne kandidater (verif-H6.md), fordelt på sporene

| Spor | ID | hvad bygges | fase | filer | status |
|---|---|---|---|---|---|
| S04A b1 | IL-132 | metrics-arket lukker først ved gemt; svar bevares ved fejl | 1 | `PostSessionFlashScreen.kt:122-126` | [LUKKET 2026-10-29 — bølge 3 (w3-a): lukker kun ved onResult(true), ingen lukkevej under gem] |
| S04A b1 | IL-139 | verdict `maxLines=1`/`softWrap=false`; navnet beholder bredden | 2 | `PostSessionFlashScreen.kt:635-643,757-761` | [LUKKET 2026-10-29 — bølge 1] |
| S11 b1 | IL-133 (del) | kalender-entry læser `saved_exercise_name` | 1 | `TrainingProgramNavHost.kt:64-66,213-216` | [LUKKET 2026-10-29 — bølge 3 (w3-a)] |
| S02 b2 (efter S11) | IL-133 | ny øvelse fra vælgeren bliver valgt | 1 | `WorkoutCalendarScreen.kt:321-326` | [LUKKET 2026-10-29 — bølge 3 (w3-a): navnet overlever rotation, vælges én gang] |
| S06 b1 | IL-136 | chunk `IN(:exerciseIds)` i ≤ 900 | 1 | `AnalyticsDao.kt:459,468`, `AnalyticsRepository.kt:452-456` | [LUKKET 2026-10-29 — bølge 1] |
| S10A b1 | IL-138 | SlotEdit "Top set" viser `nextSessionTargetRpe ?: slot.rpe` | 1 | `ProgramBuilderExerciseCard.kt:486-490,560-565` | [LUKKET 2026-10-29 — bølge 1] |
| S10A b1 | IL-140 | "85% → 85" uden ".0" | 3 | `ProgramBuilderExerciseCard.kt:574-575` | [LUKKET 2026-10-29 — bølge 1] |
| S13A b1 | IL-135 | biblioteksmærkets e1RM i hele tal | 2 | `ExerciseLibraryList.kt:295` | [LUKKET 2026-10-29 — ophævet af #96] |
| S07 b1 | IL-142 | `FontWeight.SemiBold` → `FontWeight(650)` | 3 | `ProgressScreen.kt:399,537,641` | [LUKKET 2026-10-29 — bølge 1] |
| S15A b1 | IL-126 | `.footerTopEdge()` på ark-footeren | 3 | `IronLogBottomSheet.kt:109-118` | [LUKKET 2026-10-29 — bølge 1] |
| S17 b1 | IL-141, IL-143, FR-59a, FR-59b, FR-79b, FR-115 | kun test: målte bjælker i `NumpadFitTest`; 3 FK-filtre i round-trip; `log-notes-discard`-golden; `followsBlock` i periodiseringsfixture; animator-skala 0; dayId-fixture | 3 | `NumpadFitTest.kt:80-82`, `BackupRoundTripTest.kt`, `LogStatesScreenshotTest.kt`, `ProgramStatesScreenshotTest.kt:159-164`, ny SetStatusShape-test, `WorkoutRepositoryTest.kt:33` | [LUKKET 2026-10-29 — bølge 1] |
| S19 (vindue efter bølge 1) | IL-60, IL-134 | "Updated by workout · was N": nullable kolonne på `exercise_slots`, migration 41→42 | 2 | `ProgramDomain.kt:70`, entity, migration, `ProgramBuilderExerciseCard.kt` | [LUKKET 2026-10-29 — vindue S19, migration 41→42] |
| S18 (orkestrator, `canvas`) | IL-127, IL-128 | tavlerettelser | 3 | canvas | [LUKKET 2026-10-29 — repo-kopien rettet (w4-canvas, 22 filer, renderet); live-canvas ikke tilgængelig fra kontoen] |

Lukket uden byg fra H6: IL-129, FR-58a/b, FR-79a/c, FR-86a/b/c, FR-91a/b/c (rettet i kode); IL-131 (#88); FR-116 (#94.4); IL-130, FR-108 (telefon, #92d — telefon-planen).

## Nye ejerpunkter

| Spor | ID | hvad bygges | fase | filer | status |
|---|---|---|---|---|---|
| S10A b3 | EJ-2026-10-29a | programbyggerens øvelseskort: håndtag, titel/undertitel og preset-chip centreret lodret; afstande efter 4-dp-gitteret (ejer, screenshot) | 2 | `P/ProgramBuilderExerciseCard.kt` | [LUKKET 2026-10-29 — bølge 3 (w3-c)] |
| S10A b3 | EJ-2026-10-29b | Progression-arket: Straight sets på forsiden, Double progression som Custom-genvej (#97); `PICKER_PRESETS` styrer rækkerne i `FixedSchemeGroup` | 2 | `ProgressionUtils.kt`, `P/ProgramBuilderSheets.kt` | [LUKKET 2026-10-29 — bølge 3 (w3-c), #97] |

## Kandidater fra bølge 2–3 (reviewere/verifikation)

| Spor | ID | hvad bygges | fase | filer | status |
|---|---|---|---|---|---|
| W4-G1 | K3-01 | "fortryd ugeskift"-event kan leveres igen ved næste åbning | 1 | VM-gruppe Today (`weekAdvancedEvent`) | [LUKKET 2026-10-29 — bølge 4 (w4-g1)] |
| W4-G1 | K3-02 | rotation midt i survey-gem: resultatet ejes af VM'en, ikke kompositionen | 1 | `PostSessionFlashScreen.kt:157-164`, VM-gruppe Today | [LUKKET 2026-10-29 — bølge 4 (w4-g1)] |
| W4-G1 | K3-03 | HOLD med uændret vægt viser både "Weight held" og "Held — RPE missing" | 2 | `PostSessionFlashScreen.kt:684,700` | [LUKKET 2026-10-29 — bølge 4 (w4-g1)] |
| W4-G1 | K3-04 | numpad-advarslen gør pad'en højere end reservationen | 2 | `WorkoutSessionScreen.kt:158`, `WorkoutCalendarScreen.kt:159-180` | [LUKKET 2026-10-29 — bølge 4 (w4-g1)] |
| W4-G1 | K3-05 | `completedSummary` bruger gammelt format "100×5 @8" | 3 | `WorkoutPageBuilders.kt:23` | [LUKKET 2026-10-29 — bølge 4 (w4-g1)] |
| W4-G1 | K3-06 | hviletid: én preset-liste og ét tidsformat for kort og timerbar; menuen viser nuværende valg | 3 | `ExerciseGridCard.kt:84`, `ScaffoldBars.kt:199`, VM-gruppe Today | [LUKKET 2026-10-29 — bølge 4 (w4-g1)] |
| W4-G1 | K3-07 | More options-ikon 20 dp mod Settings 22 dp i Today-baren | 3 | `IronLogScaffold.kt:465` | [LUKKET 2026-10-29 — bølge 4 (w4-g1)] |
| W4-G2 | K3-08 | `emphasiseDismiss` er død efter DS-007 → fjern flag, kommentar og parameter | 3 | `EditExerciseScreen.kt:141-152`, `IronLogConfirmDialog.kt:43` | [LUKKET 2026-10-29 — bølge 4 (w4-g2)] |
| W4-G2 | K3-09 | stepperens egen `shapes.medium`/tryktone (DS-007-rest) | 3 | `IndustrialStepper.kt:169,243` | [LUKKET 2026-10-29 — bølge 4 (w4-g2)] |
| W4-G2 | K3-10 | `today = LocalDate.now()`-default i programbyggeren | 3 | `ProgramBuilderExerciseCard.kt:91`, `ProgramBuilderScreen.kt:265` | [LUKKET 2026-10-29 — bølge 4 (w4-g2)] |
| W4-G2 | K3-11 | `ScreenHeaderAdoptionTest` filtrerer på titeltekst | 3 | `ScreenHeaderAdoptionTest.kt:80` | [LUKKET 2026-10-29 — bølge 4 (w4-g2)] |
| W5 | K4-01 | Progress-grafens 6M/1Y bruger `minusWeeks(26/52)`, eksporten `minusMonths(6)`/`minusYears(1)` — ét periodebegreb | 3 | `A/AnalyticsViewModel.kt:162,458` | [LUKKET 2026-10-29 — bølge 5 (w5), #98] |
| W5 | K4-02 | `formatRecency` bruger `LocalDate.now()` → `TimeSource` | 3 | `P/TrainingProgramListScreen.kt:100` (+ VM) | [LUKKET 2026-10-29 — bølge 5 (w5), #98] |
| W5 | K4-03 | Settings' hviletidsliste bruger fælles `RestTimePresets` og `formatRestTime` | 3 | `settings/SettingsScreen.kt:452` | [LUKKET 2026-10-29 — Orkestratoren: Settings på `RestTimePresets` + 300 s] |

## Telefontest 2026-10-29 (`docs/redesign/telefon-2026-10-29.md`)

| Spor | ID | hvad bygges | fase | filer | status |
|---|---|---|---|---|---|
| fix4 | T-01 | AI-rapportens rotationsvolumen og "Rotations with logged sessions" dækker kun eksportvinduet (målt 57/23) | 1 | `AiExportDataLoader.kt`, `AiReportEngine.kt:719-728` | [LUKKET 2026-10-29 — fix4+fix5: faste rotationsrækker uden for det aktive program, præcis nævner; telefonen viser 24/24] |
| T-A | T-02 | datostribens "Today" brydes til "Tod/ay" ved fontScale 2,0 og skubber datoen ned → ét-linjes etiket med autosize/gulv | 2 | `log/DateStrip.kt` | [LUKKET 2026-10-29 — fast etikethøjde + skalauafhængigt gulv; set på telefonen ved 2,0] |
| T-A | T-04 | programkortets undertitel mister vægten ved 1,3 ("3 × 8 @8 …") → 2 linjer ved stor skrift | 3 | `P/ProgramBuilderExerciseCard.kt` | [LUKKET 2026-10-29 — 2 linjer ved fontScale ≥ 1,3 (t-a)] |
| T-B | T-03 | dag-fanerne: næste fane ("Lower …") ligger under "+ Add day" | 2 | `P/ProgramBuilderDayTabs.kt` | [LUKKET 2026-10-29 — bevidst, #100; ny overlap-test] |
| T-B | T-05 | AI-eksportens Volume-kontakt siger "Weekly hard-set counts", rapporten tæller pr. rotation | 3 | `A/AiExportSections.kt` | [LUKKET 2026-10-29 — "Hard-set counts per muscle vs targets"] |
| T-B | T-06 | systemets navigationsbjælke er lys under mørke bundark (edge-to-edge, #50) | 2 | `C/IronLogBottomSheet.kt` | [LUKKET 2026-10-29 — sheet-vinduets navbar = SheetContainer; set mørk på telefonen] |
