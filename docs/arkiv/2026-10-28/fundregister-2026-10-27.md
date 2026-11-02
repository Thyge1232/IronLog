# Fundregister 2026-10-27 — review3/review4 mod koden

**Mål:** `redesign` @ `f559d10f`. **Status:** A–C er klassificeret 2026-10-27; alle `byg`/`byg-P2`-rækker er bygget og reviewet 2026-10-28 (se `implementation_log.md`). `afvis`, `lukket` og `[UMÅLT]` står med grund.

## A. Aktiv træning og post-session

| ID | Dom | Bevis | Handling | Fase |
|---|---|---|---|---|
| B2-02 | byg-P2 | `ExerciseGridCard.kt:261-295` | Vis dæmpet “Sidst 140×5” under Target; data skal ind i kortet [LUKKET 2026-10-28] | 5 |
| B2-09 | byg | `ExerciseGridCard.kt:477-492` | `Remove sets` til overflow + bekræftelse (#66) [LUKKET 2026-10-28] | 1 |
| B2-12 | byg | `WorkoutSessionScreen.kt:327-339`, `WorkoutSessionComponents.kt:88-124` | Fire knapper → én CTA + tre tekstlinks som #33 [LUKKET 2026-10-28] | 2 |
| B2-14 | byg-P2 | `ExerciseGridCard.kt:148-158` | “25 + 15 kg/side” i stedet for “Per side 25 · 15” [LUKKET 2026-10-28] | 5 |
| B3-01 | byg-P2 | `CustomNumpad.kt:255-266`, `Theme.kt:96,136` | STEP/NEXT modtager `secondaryContainer` ≈1,0:1 mod tastens flade; brug `ControlOutline`/tydeligere rolle [LUKKET 2026-10-28] | 5 |
| B3-05 | byg | `NumpadFitTest.kt:233-245`, `WorkoutCalendarScreen.kt:536-543` | Auto-scroll aktiv række + 640dp-assert [LUKKET 2026-10-28] | 2 |
| B3-06 | byg-P2 | `CustomNumpad.kt:130-134,224-249` | Flyt Cancel væk fra backspace/taltastaturet [LUKKET 2026-10-28] | 5 |
| B3-09 | byg-P2 | `WorkoutSessionScreen.kt:222-228` | Listen skal fade/scrolles fri af pad-kanten [LUKKET 2026-10-28] | 2 |
| B3-16 | byg-P2 | `IndustrialStepper.kt:127-159` | Hvile får samme dæmpede flade som tryk [LUKKET 2026-10-28] | 5 |
| B3-19 | byg | `ScaffoldBars.kt:164-191`, `IronLogScaffold.kt:370-389` | Skip neutral, +30 tonal; kun Finish er fyldt primær (#67) [LUKKET 2026-10-28] | 1 |
| B3-20 | byg | `ScaffoldBars.kt:241-270` | Bølgen læses som “~”; brug entydig brugt/rest-opdeling [LUKKET 2026-10-28] | 2 |
| B4-02 | byg | `PostSessionFlashScreen.kt:332-431` | Grøn PR-linje; all-time som dæmpet tekst uden pill [LUKKET 2026-10-28] | 4 |
| B4-10 | byg | `PostSessionFlashScreen.kt:620-634`, `WorkoutSessionViewModel.kt:2521-2524` | “@ 7” + “RPE missing” modsiger hinanden; omformulér til “holdt — RPE manglede på arbejdssættet” [LUKKET 2026-10-28] | 4 |
| B4-11 | byg-P2 | `PostSessionFlashScreen.kt:121-164` | `footerTopEdge()` + hairline i lyst tema [LUKKET 2026-10-28] | 0 |
| B5-02 | byg-P2 | `PostWorkoutSurveySheet.kt:69,198-209` | Mærk rækken “Effort (RPE 6–10)” [LUKKET 2026-10-28] | 5 |
| B5-06 | byg | `PostWorkoutSurveySheet.kt:352-362` | Valgt flise: `primaryContainer` 1,07/1,13 → `SelectedOutline` [LUKKET 2026-10-28] | 1 |
| B5-07 | byg-P2 | `PostWorkoutSurveySheet.kt:206,312-339` | “Max effort” skubber felter; fast notehøjde eller fjern [LUKKET 2026-10-28] | 5 |
| B5-09 | byg | `CopyHistoryBottomSheet.kt:172-182` | Udvidet række viser øvelser/varighed/volumen [LUKKET 2026-10-28] | 2 |
| B5-12 | byg | `CopyHistoryScreenshotTest.kt:74-86` | Golden fanger frame 0; clock-advance + assert Copy [LUKKET 2026-10-28] | 0 |
| §3-B2a | byg-P2 | `ExerciseGridCard.kt:328-332`, `ProgressionPresetTag.kt:17-35` | “Block sync”-tag skal være label, ikke knapform [LUKKET 2026-10-28] | 5 |
| §3-B2b | byg-P2 | `WorkoutSetRowComponents.kt:238,407,504-510` | Tom RPE vises som “-” i 24/800; brug “—” i metadata-stil [LUKKET 2026-10-28] | 5 |
| §3-B2f | byg-P2 | `WorkoutCalendarScreen.kt:208` | “Set deleted” mangler øvelse/sæt; brug `SetUndoPayload` [LUKKET 2026-10-28] | 5 |
| §3-B3d | byg | `ExerciseGridCard.kt:261-284` | Target klippes ved 360dp/1,3; egen linje [LUKKET 2026-10-28] | 2 |
| §3-B3e | byg-P2 | `WorkoutSetRowComponents.kt:408-419`, `Theme.kt:85` | Fire blå signaler i aktiv række; behold ring + markør [LUKKET 2026-10-28] | 5 |
| §3-B45c | byg-P2 | `WorkoutSessionComponents.kt:162` | Netop taget backup giver ingen bekræftelse [LUKKET 2026-10-28] | 5 |
| §3-B45e | byg-P2 | `PostSessionFlashScreen.kt:265-298` | 0 sæt viser 0 kg/0 sæt som data; brug “—” [LUKKET 2026-10-28] | 5 |

**Afvist i A:** B2-01 (færdig er dæmpet, aktiv er 24/800), B2-05 (kun udfoldet kort), B2-15 (strider mod #25), B2-17 (Undo 4,73:1), B3-13 (flueben 8,5:1), B5-01 (blå kant = fokus), B5-10 (Copy findes i udvidet række), §3-B2c (`[UMÅLT]`), §3-B2d, §3-B2e, §3-B3a-c, §3-B3f-h, §3-B45a-b, §3-B45d, §3-B45f. **Konflikt:** B3-10 (#55: 4×56dp låst; løs med auto-scroll, ikke komprimering).

## B. Program, builder og cockpit

| ID | Dom | Bevis | Handling | Fase |
|---|---|---|---|---|
| B6-02 | byg | `TrainingProgramListScreen.kt:525-549` | Activate tonal; kun Continue fyldt (#67) [LUKKET 2026-10-28] | 3 |
| B6-03 | byg | `TrainingProgramListScreen.kt:509-518,700-718` | Dagchips opsummeres til “4 dage · næste … +3” [LUKKET 2026-10-28] | 3 |
| B6-10 | byg | `ProgramBuilderDayTabs.kt:111-143,227-233` | Dag 2 klippes midt i ord; ellipsis/peek [LUKKET 2026-10-28] | 3 |
| B6-11 | byg | `ProgramBuilderVolumeCard.kt:87-89,95-147` | Volumenpanel kollapses til resumé + “Open cockpit” [LUKKET 2026-10-28] | 3 |
| B6-12 | byg | `ProgramBuilderExerciseCard.kt:191-206`, `ProgressionUtils.kt:116-121` | Sæt-ladder + ensartet tag-vokabulum [LUKKET 2026-10-28] | 3 |
| B6-17 | byg | `ProgramBuilderDayTabs.kt:104-109`, `ProgramBuilderScreen.kt:525-536` | Tom builder får panel med primær “Add day” [LUKKET 2026-10-28] | 3 |
| B6-21 | byg | `ProgramBuilderExerciseCard.kt:385-420,430-435` | Fjern dobbelt vægtkontrol; indfør sæt-ladder [LUKKET 2026-10-28] | 3 |
| B7-01 | byg-P2 | `LedgerRowView.kt:179-191` | Båndkant males oven på fyldet; tegn kun uden for fyld [LUKKET 2026-10-28] | 5 |
| B7-02 | byg | `VolumeTolerance.kt:12-20`, `LedgerRowView.kt:96-121` | “In band” + “−4 sæt” modsiger hinanden; vis båndstatus pr. række [LUKKET 2026-10-28] | 3 |
| B7-13 | byg | `VolumeCockpitScreen.kt:288-344` | Stor tekst: fold cyklus til én linje [LUKKET 2026-10-28] | 3 |
| B7-15 | byg-P2 | `VolumeCockpitScreen.kt:195-199` | Loading = skeleton + “Loading volume…” [LUKKET 2026-10-28] | 3 |
| B7-17 | byg | `MuscleTargetEditorSheet.kt:170,206,253-258,279-285` | Stepper styrer baseline (#25); titel → "Weekly baselines", rækken viser baseline og blokkens mål (#73) [ÅBEN] | 3 |
| B7-18 | [UMÅLT] | `VolumeCockpitScreen.kt:138-192,206` | Ingen footer; klippet er 640dp-viewport. Mål på telefon | — |
| B8-10 | byg | `EditExerciseScreen.kt:197-205` | Save disabled ved tomt navn/muskel; markér felter [LUKKET 2026-10-28] | 1 |
| B8-14 | byg | `IronLogTextField.kt:26-27` | `ControlOutline` + labelflade (#70) [LUKKET 2026-10-28] | 1 |
| B8-16 | byg | `EditExerciseScreen.kt:230-254` | Delete til overflow + bekræftelse (#66) [LUKKET 2026-10-28] | 1 |
| B8-18 | byg | `ExerciseNotesSheet.kt:136-150` | Save primær, Cancel tekst [LUKKET 2026-10-28] | 1 |
| B9-01 | byg-P2 | `QuickExercisePickerSheet.kt:206-216` | Muskelrækken får “All” [LUKKET 2026-10-28] | 5 |
| B9-02 | byg | `QuickExercisePickerSheet.kt:393-399` | Titel får `onSurface` i mørkt [LUKKET 2026-10-28] | 1 |
| B9-09 | byg-P2 | `BrandPickerBottomSheet.kt:139-142` | Vægtstep højrejusteret i fast kolonne [LUKKET 2026-10-28] | 5 |
| B9-13 | byg | `DateStrip.kt:106-143` | Valgt = flade uden ✓ (#64) [LUKKET 2026-10-28] | 1 |
| B9-14 | byg-P2 | `DateStrip.kt:149-173` | Statusikoner får legende [LUKKET 2026-10-28] | 3 |
| B9-17 | byg | `WorkoutCalendarComponents.kt:149-198` | 2×2-grid (#65) [LUKKET 2026-10-28] | 3 |
| §3-B6b | byg-P2 | `Skeleton.kt:53-55,163-165` | Skeleton-cirkel ligner avatar; pill uden kant [LUKKET 2026-10-28] | 5 |
| §3-B7a | byg-P2 | `CycleStrip.kt:187-192` | Ugechip wrapper ved 1,3; cap til én linje [LUKKET 2026-10-28] | 5 |
| §3-B8a | byg-P2 | `ExerciseLibraryList.kt:254-269` | Stjerne forskyder titel; fast leading-slot [LUKKET 2026-10-28] | 5 |
| §3-B8b | byg-P2 | `ExerciseLibraryList.kt:377-380` | “2 brands · Machine” i stedet for omvendt [LUKKET 2026-10-28] | 5 |
| §3-B8c | byg-P2 | `ExerciseLibraryScreen.kt:202-274` | Søgning/chips skjules i first-run [LUKKET 2026-10-28] | 5 |
| §3-B8f | byg-P2 | `ExerciseNotesSheet.kt:119-122,146-147` | X og Cancel gør det samme; fjern én [LUKKET 2026-10-28] | 5 |
| §3-B9b | byg | `DateStrip.kt:128-143` | Badge-cirkel forsvinder med #64 [LUKKET 2026-10-28] | 1 |
| §3-B9c | byg-P2 | `WorkoutCalendarComponents.kt:216-224` | Slå `drawStopIndicator` fra [LUKKET 2026-10-28] | 5 |
| §3-B9d | byg-P2 | `WorkoutCalendarComponents.kt:229-234` | “2/8 sets” [LUKKET 2026-10-28] | 5 |

**Afvist/lukket i B:** B6-01 (96dp bundpadding; FAB-overlap er midt-scroll — bekræftes med scroll-top-test før den lukkes), B6-20 (fixture), B7-05 (Edit muscles findes), B7-10/B7-11 (målte farver/bar er korrekte), B8-01/B8-05 (lukket), B8-02/B8-11/B8-15 (rækken/primær-badge/inset findes), B9-05/B9-10/B9-18 (faner/ikonroller/kontinuert bar), §3-B6a/B6c/B7b/c/d/B8d/e/B9a (dokumenterede valg). **Konflikt:** B7-17 (#25). **[UMÅLT]:** B7-18 (mål på telefon).

## C. Progress, AI og settings

| ID | Dom | Bevis | Handling | Fase |
|---|---|---|---|---|
| B10-01 | byg | `ProgressScreen.kt:345-346,476-513` | Egen skala pr. løft + slutpunkt (#68) [LUKKET 2026-10-28] | 4 |
| B10-08 | byg | `ProgressScreen.kt:604-623,636-668` | Bodyweight får synlig +/chevron; “Tap to log” bevares [LUKKET 2026-10-28] | 4 |
| B10-10 | byg | `LogBodyweightSheet.kt:74-76,111-125,183-195` | “Ikke logget i dag · senest 82,4 kg”; forudfyld ikke dagens vægt [LUKKET 2026-10-28] | 4 |
| B10-15 | byg | `ProgressScreen.kt:278-292`, `ChipColors.kt:76-84` | “12W” må ikke klippes; wrap eller skjul flueben ved 1,3 [LUKKET 2026-10-28] | 4 |
| B10-16 | byg | `ProgressScreen.kt:315-335` | Titel/caption på egen linje ved stor tekst [LUKKET 2026-10-28] | 4 |
| B10-17 | byg | `ProgressScreen.kt:554-561` | Datokolonne bred nok; “18 Oct” bevares [LUKKET 2026-10-28] | 4 |
| B10-P2-1 | byg-P2 | `ProgressScreen.kt:733-734` | Delta får enhed/periode: “−0,8 kg · 12 uger” [LUKKET 2026-10-28] | 5 |
| B10-P2-3 | byg-P2 | `ProgressScreen.kt:166` | Tom-tekst lover volume; ret copy [LUKKET 2026-10-28] | 5 |
| B10-P2-4 | byg | `ProgressScreen.kt:174-177,188` | Periodechips vises også i tom tilstand [LUKKET 2026-10-28] | 4 |
| B10-P2-6 | byg-P2 | `LogBodyweightSheet.kt:204-205`, `Formatters.kt:25` | Ens minus (U+2212) i stepper og delta [LUKKET 2026-10-28] | 5 |
| B11-01 | byg | `AiExportSections.kt:284-289` | Årstal + “3 sessioner · tyndt grundlag” [LUKKET 2026-10-28] | 4 |
| B11-04 | byg-P2 | `AiExportSections.kt:515-543` | Diff får Før/Ny + delta [LUKKET 2026-10-28] | 4 |
| B11-05 | byg | `AiExportSections.kt:397-405,440-448` | Analyze tonal; Apply Selected i fast footer med opsummering [LUKKET 2026-10-28] | 4 |
| B11-08 | byg | `AiExportSections.kt:362-406` | Formatlinje + eksempel + deaktiveret Analyze [LUKKET 2026-10-28] | 4 |
| B11-10 | konflikt | `AiExportExercisePickerSheet.kt:97-123` | Clear all skal bekræftes/undo; farvepolaritet rettes [LUKKET 2026-10-28 — bygget i bølge 2 (#72): `error` + bekræftelse, `confirmClearAll` `AiExportExercisePickerSheet.kt:118`] | 1 |
| B11-13 | byg-P2 | `FullPromptSheet.kt:76-92` | Reel prompt med `###` vises fladt; sektionsstil [LUKKET 2026-10-28] | 5 |
| B11-14 | byg | `FullPromptSheet.kt:54-72,75-95` | Bred “Kopiér prompt” i footer [LUKKET 2026-10-28] | 4 |
| B11-P2-1 | byg-P2 | `AiExportScreen.kt:672-676` | “Prompt · long” forklares som ~1.500 tokens [LUKKET 2026-10-28] | 5 |
| B11-P2-3 | byg-P2 | `AiExportExercisePickerSheet.kt:81` | “Done · 2 selected” [LUKKET 2026-10-28] | 5 |
| B11-P2-4 | byg-P2 | `MetaBadges.kt:53-62` | BB/DB/CB/MC/BD forkortelser forklares [LUKKET 2026-10-28] | 5 |
| B11-P2-8 | byg-P2 | `IronLogScaffold.kt:238-249`, `DateStrip.kt:107-112` | “Today” gentages i topbar og datostribe; fjern fra subtitle [LUKKET 2026-10-28] | 5 |
| B12-01 | byg | `SettingsScreen.kt:202-205,437-442` | Relativ backupalder + status; absolut dato sekundær [LUKKET 2026-10-28] | 4 |
| B12-04 | byg-P2 | `BackupScreen.kt:171-199` | Restore-kortet får ikon/label som fare [LUKKET 2026-10-28] | 4 |
| B12-05 | byg-P2 | `BackupScreen.kt:149-245`, `BackupViewModel.kt:41-45` | Statuslinje med alder/størrelse/dækning [LUKKET 2026-10-28] | 4 |
| B12-07 | byg-P2 | `BackupScreen.kt:183-198,224-234` | Kopi-handling hedder “Use this copy” [LUKKET 2026-10-28] | 4 |
| B12-09 | byg-P2 | `WorkoutSessionComponents.kt:170-177` | Due/overdue får ikon/ord, ikke kun farve [LUKKET 2026-10-28] | 5 |
| B12-12 | byg | `IronLogConfirmDialog.kt:71-74`, `Theme.kt:102-103,142-143` | Fast `DestructiveFill`/`OnDestructiveFill` i begge temaer (#70) [LUKKET 2026-10-28] | 1 |
| B12-P2-1 | byg-P2 | `SettingsScreen.kt:441`, `BackupScreen.kt:69` | Ét datoformat [LUKKET 2026-10-28] | 5 |
| B12-P2-2 | byg-P2 | `BackupScreen.kt:240-245` | “Included” ind i Back up-kortet [LUKKET 2026-10-28] | 5 |
| B13-02 | byg-P2 | `ProgramBuilderSheets.kt:786-849` | Next-kort klappes til én dæmpet linje [LUKKET 2026-10-28] | 3 |
| B13-04 | byg-P2 | `ProgramBuilderSheets.kt:305-334,455-469` | “This week” gøres til ikke-klikbar stribe [LUKKET 2026-10-28] | 3 |
| B13-08 | byg | `ExerciseGridCard.kt:466-493` | Remove sets til overflow + bekræftelse (#66) [LUKKET 2026-10-28] | 1 |
| B13-09 | byg-P2 | `ExerciseGridCard.kt:417-435` | Statuskolonne får ✓/label [LUKKET 2026-10-28] | 5 |
| B13-15 | byg | `IronLogConfirmDialog.kt:62-75`, `Theme.kt:142-143` | Samme som B12-12 [LUKKET 2026-10-28] | 1 |
| B13-16 | byg-P2 | `IronLogScaffold.kt:185-196` | Delete-dialog navngiver “Push A · 14 Oct” [LUKKET 2026-10-28] | 5 |
| B13-19 | byg-P2 | `WorkoutCalendarComponents.kt:98-118` | “Log Legs A” i stedet for “Log it now” [LUKKET 2026-10-28] | 5 |
| B1-P2-1 | byg-P2 | `WorkoutCalendarComponents.kt:225-234` | “2/8 sæt” [LUKKET 2026-10-28] | 5 |
| B1-P2-2 | byg-P2 | `DateStrip.kt:145-174,128-143` | Statusikoner får legende; valgt-✓ fjernet (#64) [LUKKET 2026-10-28] | 3 |
| B1-P2-3 | byg-P2 | `DateStrip.kt:149-155` | Tomme dage tegner ingen 10×2-streg [LUKKET 2026-10-28] | 5 |
| B1-03 | byg | `ExerciseGridCard.kt:316-324,540-570`, `ProgressionUtils.kt:117` | “Block sync” + “0 of 1 sets” [LUKKET 2026-10-28] | 3 |

**Afvist i C:** B10-P2-2 (identisk PR-chip er korrekt), B10-P2-5 (Refresh er synlig), B11-02 (midt-scroll-golden), B11-18/19 (testtavler), B11-P2-2 (valgt som default), B11-P2-5 (ISO i prompt er korrekt), B11-P2-6 (debugtal), B11-P2-7 (Haze-bar), B12-P2-3 (samme røde er bevidst), B12-P2-4/5/6 (samme header/to lag/token-par), B13-21 (kilden udelukkes i produktion). **Konflikt:** B11-10 (Clear all vs Undo; afgøres i fase 1), B11-13 (mock-labels, men reel prompt er stadig flad).
