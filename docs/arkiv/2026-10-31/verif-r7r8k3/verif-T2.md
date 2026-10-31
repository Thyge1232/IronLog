# Verifikation T2 — Program, Volume, periodisering

Kilde: review7.md (R7), review8.md (R8), review-kode-3.md (K3). Målt mod `3af80136` 2026-10-31 af Flash-verifikator (read-only). Dom-skala: `verificer-paastand`.

| ID | dom | fil:linje | rettelse | str | dublet | R5R6 |
|---|---|---|---|---|---|---|
| K3:DATA-02 [LUKKET 2026-10-31 — 67e3a178] | sandt nu | `ProgramBuilderViewModel.kt:725` ← `ProgramBuilderScreen.kt:138,162` | flushPendingSave gemmer også ved isDirty/activeInput; onNumpadDone før gem | S | | |
| K3:DATA-03 [LUKKET 2026-10-31 — 67e3a178] | sandt nu | `ProgramBuilderViewModel.kt:501-520` → `IronLogScaffold.kt:144` | expandedDayId = første dag i loadProgram / skjul bundbar på ProgramOverview | S | | |
| K3:DATA-04 [LUKKET 2026-10-31 — 67e3a178] | sandt nu | `ProgramBuilderScreen.kt:125-134` → `ProgramBuilderViewModel.kt:376` | pendingAddExerciseDayId remappes via dayIdMap | S | | |
| K3:DATA-10 [LUKKET 2026-10-31 — 948f444a] | sandt nu | `PlannedVolumeCalculator.kt:41`, `AnalyticsRepository.kt:426`, `AiReportEngine.kt:67`, `AiPatchValidator.kt:279`, `LoggingRepository.kt:215`, `ProgramBuilderModel.kt:190` | ProgressionStrategy.parseOrNull med RpeAuto-fallback | S | | |
| K3:DATA-11 [LUKKET 2026-10-31 — 948f444a] | sandt nu | `AiExportDataLoader.kt:453,473`, `AnalyticsCalculator.kt:77`, `AnalyticsRepository.kt:403`, `WorkoutPageBuilders.kt:166` | targetRpe/smallestIncrementKg på sealed interface | S | | |
| K3:DATA-19 [LUKKET 2026-10-31 — 1760c1a3] | sandt nu | `WorkoutSessionLogic.kt:45`, `WorkoutSessionObservers.kt:213`, `ProgramBuilderViewModel.kt:203`, `AiExportDataLoader.kt:252` | CORE-fallback + rotationDays | S | | R5:LOGIC-016 |
| K3:BUG-04 [LUKKET 2026-10-31 — 67e3a178] | sandt nu | `ProgramBuilderNumpad.kt:140-148` → `ProgramBuilderModel.kt:303,362` | isFirstKeystroke=false, autoSave=false, normalisér tomt felt | S | | |
| K3:BUG-05 [LUKKET 2026-10-31 — 67e3a178] | sandt nu | `VolumeCockpitScreen.kt:265` → `ProgramBuilderViewModel.kt:765` | send inspiceret blok/uge til updateSlotSets | M | | |
| K3:BUG-07 [LUKKET 2026-10-31 — 1760c1a3] | sandt nu | `RotationCalculator.kt:118,133` ← `WorkoutSessionObservers.kt:264` | ny boundary ved gab ≥ længde; loft på previousRange | M | | |
| K3:STATE-03 [LUKKET 2026-10-31 — 44df2ecd] | sandt nu | `MuscleTargetEditorSheet.kt:79,111-118` | rememberUpdatedState(isDirty); key states | S | | |
| K3:STATE-06 [LUKKET 2026-10-31 — 67e3a178] | sandt nu | `ProgramBuilderViewModel.kt:476-525` | cancel autoSaveJob, ryd undo/transient, rethrow Cancellation | S | | |
| K3:PERF-02 [LUKKET 2026-10-31 — dac6ec1e] | sandt nu | `ProgramRepository.kt:41-44,103` → `ProgramDao.kt:185,200` | @Transaction getDaysWithSlotsForProgramSync | M | | |
| K3:PERF-03 [LUKKET 2026-10-31 — dac6ec1e] | sandt nu | `PlannedWorkout.kt:15`, `ProgramDomain.kt:61` | 3 indeks + migration | M | | |
| R7:LOGIC-003 | ejerkonflikt #76/#92c | `BlockType.kt:68-76`, `HardSetConstants.kt:15` | ingen | – | | R5:LOGIC-006a afvist |
| R7:LOGIC-004 | ejerkonflikt #92b | `BlockWeekSync.kt:31-39` | ingen | – | | R6:LOGIC-001 afvist |
| R7:LOGIC-008 [LUKKET 2026-10-31 — 1760c1a3] | sandt nu | `WorkoutSessionFinish.kt:280,288,366` → `ProgressionEngine.kt:271` | targetReps på slots, RPE-loft for +1 rep, PROGRESS-visning | M | | |
| R7:LOGIC-009 [LUKKET 2026-10-31 — 67e3a178 + 44df2ecd] | sandt nu | `ProgramBuilderExerciseCard.kt:390,459,610` | slot.reps i Sets; smallestIncrementKg i backoffPercentLine | M | | |
| R7:UX-006 [LUKKET 2026-10-31 — 67e3a178] | sandt nu | `ProgramBuilderExerciseCard.kt:227`, `ProgramBuilderNumpad.kt:164` | returnToEdit; spring låst RPE over | S | | R6:LOGIC-011c |
| R7:UX-007 | falsk præmis | `ProgramBuilderSheets.kt:725-752` (bevidst passiv, R5:UI-003) | ingen | – | | R5:UI-003 lukket |
| R7:UX-008 | ejerkonflikt #97 | `ProgressionUtils.kt:69-77`, `ProgramBuilderSheets.kt:240-294` | ingen | – | | #97 |
| R7:UX-009 [LUKKET 2026-10-31 — 44df2ecd] | sandt nu | `VolumeCockpitScreen.kt:226,473` | Retry + "—" i KpiDashboard ved fejl | S | | |
| R8:LOGIC-006 | ejerkonflikt #97 | `ProgramBuilderSheets.kt:317-322,395-463` | ingen ("Week ..."-klip: se R7:UI-011) | – | R7:UX-008 | #97 |
| R8:LOGIC-007 [LUKKET 2026-10-31 — 67e3a178 + 44df2ecd] | sandt nu | `ProgramBuilderExerciseCard.kt:390,459` | = R7:LOGIC-009 | S | R7:LOGIC-009 | |
| R8:LOGIC-013 [LUKKET 2026-10-31 — 44df2ecd] | sandt nu | `VolumeCockpitScreen.kt:473`, `LedgerRowView.kt:90` | Retry + "+1 set" ental | S | R7:UX-009 (del) | |
| R8:UX-004 [LUKKET 2026-10-31 — 44df2ecd] | delvist sandt (RestDays-dublet + 3 knapnavne; "Actual —" låst #76/#92c) | `VolumeCockpitScreen.kt:255,348` | fjern RestDaysCard-dublet; "Edit baselines" | S | | R5:UX-030, R6:UI-011a |
| R8:UX-005 [LUKKET 2026-10-31 — 44df2ecd] | sandt nu | `ProgramBuilderAdvanceDialog.kt:70-73` | præcisér advanceBody-tekst | S | | R6:LOGIC-013b |
