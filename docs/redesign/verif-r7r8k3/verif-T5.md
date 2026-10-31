# Verifikation T5 — UI/DS/A11Y: designsystem, skal, Today, Post-Session

Kilde: review7.md (R7), review8.md (R8), review-kode-3.md (K3). Målt mod `3af80136` 2026-10-31 af Flash-verifikator (read-only). Dom-skala: `verificer-paastand`.

| ID | dom | fil:linje | rettelse | str | dublet | R5R6 | måling |
|---|---|---|---|---|---|---|---|
| R7:UI-001 [LUKKET 2026-10-31 — ea36e343] | sandt nu | `AiExportSections.kt:316`, `ChipColors.kt:228` | Custom ud af chiprækken / skalauafhængigt gulv + flow | S | | R5:DS-011 | j |
| R7:UI-002 [LUKKET 2026-10-31 — 232f376b] | sandt nu | `WorkoutSetRowComponents.kt:76,202,228` | TextAutoSize m. skalauafh. gulv på titel/undertitel; kortere etiket | S | | R5:UI-001, R6:UI-001a/b | j |
| R7:UI-003 [LUKKET 2026-10-31 — 232f376b] | delvist sandt (padding/autoSize mangler; 1px [UMÅLT]) | `WorkoutSetRowComponents.kt:543` | padding + TextAutoSize i SwipeAdjustCell | S | | | j |
| R7:UI-006 [LUKKET 2026-10-31 — 232f376b] | sandt nu | `ExerciseGridCard.kt:366` | presetLabel ind i venstre Column | S | | R6:UI-009a | j |
| R7:UI-007 [LUKKET 2026-10-31 — 232f376b] | delvist sandt (Transparent sand; statusBarsPadding #63) | `IronLogScaffold.kt:567` | fallback-baggrund på BottomNavBar | S | | R6:DS-001 | n |
| R7:UI-012 | falsk/ejerkonflikt (allerede centreret; 52dp #92e) | `WorkoutSetRowComponents.kt:138`, `ScaffoldBars.kt:71` | ingen | – | | | n |
| R7:UX-001 [LUKKET 2026-10-31 — 232f376b] | sandt nu | `IronLogScaffold.kt:169` | skjul RestTimerBar ved åben numpad (kompakt i topbar) | S | | R5:UX-009, R6:LOGIC-006a | j |
| R7:UX-002 [LUKKET 2026-10-31 — ea36e343] | sandt nu | `AiExportScreen.kt:542` | slank PromptExportBar | M | | | j |
| R7:UX-003 [LUKKET 2026-10-31 — 7f0504a9] | sandt nu | `PostSessionFlashScreen.kt:306` | scroll-fade | S | | | n |
| R7:UX-004 | ejerkonflikt #66/#76 | `ExerciseGridCard.kt:195-215` | ingen | – | | | n |
| R7:UX-005 [DELVIST LUKKET 2026-10-31 — 7f0504a9: Advance week early; CoachCta på tom Progress → U5] | sandt nu | `PostSessionFlashScreen.kt:183,564`, `ProgressScreen.kt:180` | "Advance week early"; CoachCta på tom Progress | M | | R5:UX-029-a | n |
| R7:DS-001 [LUKKET 2026-10-31 — 232f376b] | delvist sandt (knapper; track bruger outline) | `ScaffoldBars.kt:200-286`, `IronLogButtons.kt:60-64` | distinkt knapflade + symmetrisk form | S | | | j |
| R7:DS-002 [LUKKET 2026-10-31 — be9f31ae] | sandt nu | `IronLogConfirmDialog.kt:77,95` | dismiss via Tertiary; ensret fejlfarve | S | | R5:DS-007 | j |
| R7:DS-003 [LUKKET 2026-10-31 — be9f31ae + 7f0504a9] | sandt nu | `IronLogButtons.kt:153`, `PostSessionFlashScreen.kt:550` | ControlBorderStroke default; fjern primary.copy(0.5f) | S | | | j |
| R7:DS-004 [LUKKET 2026-10-31 — be9f31ae] | sandt nu | `Theme.kt:275-278` | .sp-gulve → ironLogScaleIndependentFloor | S | | | n |
| R7:DS-005 [LUKKET 2026-10-31 — be9f31ae] | sandt nu | `IndustrialStepper.kt:138,251`, `Theme.kt:343` | PressedStateAlpha ned | S | | | j |
| R7:DS-006 [LUKKET 2026-10-31 — 02eabd0d] | falsk præmis (#20/#83; DESIGN.md:286 forældet) | `WorkoutSetRowComponents.kt:80,113` | ret DESIGN.md:286 | S | | R6:A11Y-006b | n |
| R7:A11Y-002 | falsk præmis (M3 48dp touch-target) | `WorkoutSessionComponents.kt:178`, `ExerciseNotesSheet.kt:162` | ingen | – | | | n |
| R7:A11Y-003 [DELVIST LUKKET 2026-10-31 — 232f376b + f6bea9ea: WorkoutSetRowComponents, CopyHistoryBottomSheet; ProgressScreen → U5] | delvist sandt (SegmentedGridCell har Radio) | `WorkoutSetRowComponents.kt:490`, `CopyHistoryBottomSheet.kt:211`, `ProgressScreen.kt:380,419` | sætnummer i semantik; fjern dobbelt-fokus; heading() | S | | | n |
| R8:UI-001 [LUKKET 2026-10-31 — 7f0504a9] | sandt nu | `PostSessionFlashScreen.kt:660-698` | NextSessionCard i 2 rækker | S | | IL-139 | j |
| R8:UI-002 [LUKKET 2026-10-31 — ea36e343] | sandt nu | = R7:UI-001 | | S | R7:UI-001 | | j |
| R8:UI-003 [LUKKET 2026-10-31 — 232f376b] | sandt nu | = R7:UI-002 | | S | R7:UI-002 | | j |
| R8:UI-007 [LUKKET 2026-10-31 — 232f376b] | sandt nu | `IronLogScaffold.kt:567,583` | = R7:UI-007 + label-padding | S | R7:UI-007 | | j |
| R8:UI-010 [LUKKET 2026-10-31 — 232f376b] | sandt nu | `ScaffoldBars.kt:157` | progress som fuldbredde bjælke | S | | R5:UI-008 | j |
| R8:UI-011 [LUKKET 2026-10-31 — 232f376b + f6bea9ea] | sandt nu | `ExerciseGridCard.kt:291`, `WorkoutPageBuilders.kt:77` | fjern "→ " på read-only | S | | | n |
| R8:UI-012 [LUKKET 2026-10-31 — 7f0504a9] | sandt nu | `PostSessionFlashScreen.kt:448,462,491` | PR-farver, divider, fade | S | R7:UX-003 (del) | R5:UX-014 | n |
| R8:A11Y-001 [LUKKET 2026-10-31 — be9f31ae] | sandt nu | = R7:DS-004 | | S | R7:DS-004 | | n |
| R8:A11Y-005 [LUKKET 2026-10-31 — 7f0504a9] | sandt nu | `PostSessionFlashScreen.kt:550`, `WorkoutCalendarComponents.kt:154-175` | Advance-kant; Finish vs Discard | S | R7:DS-003 (del) | | j |
| R8:UX-001 [LUKKET 2026-10-31 — 232f376b] | sandt nu | `WorkoutSessionScreen.kt:235-247`, `IronLogScaffold.kt:169` | NumpadEdgeFade væk over aktivt sæt | M | R7:UX-001 | | j |
| R8:UX-006 [LUKKET 2026-10-31 — 7f0504a9] | sandt nu | `PostWorkoutSurveySheet.kt:134,149,235` | divider, Save disabled tom, vægt-input | S | | R5:UX-028 | n |
| R8:DS-002 | falsk præmis (DESIGN.md:230-234) | `Theme.kt:251-256` | ingen | – | | R3:DS-001b1 | n |
| R8:DS-005 [LUKKET 2026-10-31 — 02eabd0d] | sandt nu | `DESIGN.md:279,310` | ret DESIGN.md:310 | S | | | n |
| R8:DS-006 [LUKKET 2026-10-31 — 02eabd0d] | ejerkonflikt #66/#76 | = R7:UX-004 (ret DESIGN.md:283) | | S | R7:UX-004 | | n |
| R8:DS-007 [LUKKET 2026-10-31 — 02eabd0d] | falsk præmis | = R7:DS-006 | | – | R7:DS-006 | | n |
| R8:DS-008 [LUKKET 2026-10-31 — 02eabd0d] | sandt nu (docs) | `DESIGN.md:290` | ret DESIGN.md:290 | S | | | n |
| K3:BUG-08 [LUKKET 2026-10-31 — be9f31ae + 44df2ecd] | sandt nu | `ProgramBuilderGridAndSheets.kt:171`, `IronLogButtons.kt:82,151` | height → heightIn | S | | | j |
| K3:BUG-09 [DELVIST LUKKET 2026-10-31 — 232f376b: DateStrip + CustomNumpad; ProgressScreen → U5] | sandt nu | `DateStrip.kt:139,149`, `ProgressScreen.kt:616,643`, `CustomNumpad.kt:359,377` | TextAutoSize + heightIn/widthIn | M | | | j |
