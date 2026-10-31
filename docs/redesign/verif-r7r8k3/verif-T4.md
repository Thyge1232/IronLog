# Verifikation T4 — AI, Backup, Settings, Service

Kilde: review7.md (R7), review8.md (R8), review-kode-3.md (K3). Målt mod `3af80136` 2026-10-31 af Flash-verifikator (read-only). Dom-skala: `verificer-paastand`.

| ID | dom | fil:linje + kaldsvej (kort) | rettelse i én sætning | størrelse S/M/L | dublet af | overlap R5R6 |
|---|---|---|---|---|---|---|
| K3:DATA-09 [LUKKET 2026-10-31 — d675fbb7 + 948f444a] | sandt nu | `AiExportViewModel.kt:658-713`, `AiPatchValidator.kt:276-280` | Opdatér åbne pas ved AdjustSets, nulstil previousTargetWeight ved SwapExercise, synk progressionStrategyJson ved AdjustTarget, tjek BLOCK_DEFAULT i setsAreLocked. | M | | R7:LOGIC-015 (del 2) |
| K3:DATA-16 [LUKKET 2026-10-31 — d675fbb7] | sandt nu | `UserPreferencesRepository.kt:131-170, 276-285` | Ryd AI_IMPORT_UNDO_KEY og nullable præferencer ved restore; exerciseRestSeconds i snapshot. | M | | R5:LOGIC-008 (del) |
| K3:DATA-17 [LUKKET 2026-10-31 — d675fbb7] | delvist sandt (.tmp mangler, ZeroId kollaps; dup-PK tjekkes, exerciseId bevidst tolereret) | `BackupRepository.kt:145, 185-192`, `ZeroIdNormalizer.kt:20-25` | Pre-restore via .tmp + renameTo; normalisér flere id=0 unikt. | S | | R5:LOGIC-030 |
| K3:DATA-18 [DELVIST LUKKET 2026-10-31 — bb101cc4: withTransaction i createBlankSession; insertOrUpdateExercise + REPLACE→ABORT åbne (T4)] | sandt nu | `LoggingRepository.kt:686-704`, `WorkoutDao.kt:91`, `ProgramDao.kt:26` | withTransaction i createBlankSession; REPLACE→ABORT på forældre. | S | | |
| K3:BUG-03 [LUKKET 2026-10-31 — d675fbb7] | sandt nu | `AiExportScreen.kt:163-174`, `AndroidManifest.xml` | openExternalApp før showSnackbar; `<queries>` for ChatGPT/Gemini. | S | | |
| K3:BUG-06 [LUKKET 2026-10-31 — d675fbb7] | sandt nu | `AiPatchParser.kt:38-58` | Spor inString/escaped. | S | | |
| K3:STATE-01 | sandt nu | `TrainingProgramNavHost.kt:114-121`, `AiExportViewModel.kt:64-92`, `ExerciseLibraryViewmodel.kt:96` | Nøglestate i SavedStateHandle; nyt autosavet program må ikke nulstilles. | M | | |
| K3:STATE-07 [DELVIST LUKKET 2026-10-31 — 2eecbfb8 + d675fbb7: EditExercise + backup; periodiserings-remember åben → U3] | sandt nu | `ProgramBuilderSheets.kt:538-539`, `EditExerciseScreen.kt:128-130`, `BackupScreen.kt:205-209` | Key remember på blok/uge; consumeError/clearMessage. | S | | |
| K3:CACHE-05 [LUKKET 2026-10-31 — d675fbb7] | sandt nu | `AiExportViewModel.kt:132-133`, `AiExportDataLoader.kt:228-235` | Fjern cachedSplitDescription. | S | | |
| K3:SEC-01 [LUKKET 2026-10-31 — 202211d1] | sandt nu | `WorkoutTimerService.kt:41, 116-141, 237-248` | Main.immediate scope; 3-arg startForeground; cancel 142 ved 143. | M | | R6:LOGIC-007a/b (del) |
| K3:SEC-02 [LUKKET 2026-10-31 — d675fbb7] | delvist sandt (escapeCsv; datastore allerede ekskluderet) | `AiExportUiState.kt:113-120` | Formel-tegn og \r i escapeCsv. | S | | FR-116 |
| K3:HYG-02 [LUKKET 2026-10-31 — 948f444a] | sandt nu | `AiPatchValidator.kt:42`, `ExerciseLibraryViewmodel.kt:318, 338`, `QuickExercisePickerSheet.kt:81, 482` | Locale.US/ENGLISH. | S | | |
| R7:LOGIC-015 [DELVIST LUKKET 2026-10-31 — d675fbb7: latestPlannedByDay + AdjustSets; prompt-note i AiReportEngine åben → D2] | sandt nu | `AiExportViewModel.kt:549-557, 699-701`, `AiReportEngine.kt:139-141` | latestPlannedByDay fra DB, AdjustSets på åbne rækker, ret prompt-note. | M | | R5:LOGIC-008 (del), R5:DS-004 |
| R7:LOGIC-016 [LUKKET 2026-10-31 — dec7c4eb] | delvist sandt (backupAge, expandedStates, getBlockPRs; 1-dags label rettet) | `WorkoutSessionComponents.kt:134`, `WorkoutCalendarScreen.kt:242`, `WorkoutDao.kt:696-708` | days==0 for "today"; rememberSaveable; afgræns getBlockPRs. | M | | R5:UI-012, R5:LOGIC-030 |
| R8:LOGIC-009 [LUKKET 2026-10-31 — d675fbb7] | sandt nu | `UserPreferencesRepository.kt:150-170, 276-284` | = K3:DATA-16. | M | K3:DATA-16 | R5:LOGIC-008 (del) |
| R8:LOGIC-010 [LUKKET 2026-10-31 — d675fbb7] | sandt nu | `AiExportScreen.kt:195, 203-212, 559-570` | enabled på View full prompt; luk sheet ved copy. | S | | |
| R8:LOGIC-011 [LUKKET 2026-10-31 — d675fbb7] | sandt nu | `AiExportViewModel.kt:549-557` | latestPlannedByDay fra DB. | S | R7:LOGIC-015 (del 1) | R5:UX-024 |
| R8:LOGIC-016 [LUKKET 2026-10-31 — 948f444a] | sandt nu | `AiReportEngine.kt:67, 98`, `AiPatchValidator.kt:279` | RpeAuto-fallback. | S | K3:DATA-10 (del) | |
| R8:LOGIC-017 [LUKKET 2026-10-31 — 202211d1] | sandt nu | `WorkoutTimerService.kt:103-112, 165` | MAY_DUCK + frigiv fokus. | S | | R6:LOGIC-007b |
| R8:LOGIC-018 [LUKKET 2026-10-31 — d675fbb7] | sandt nu | `BackupScreen.kt:205-209`, `BackupViewModel.kt:111` | clearMessage(). | S | K3:STATE-07 (del) | |
| R8:LOGIC-021 [LUKKET 2026-10-31 — 948f444a] | sandt nu | `AiPatchValidator.kt:85-101, 167-205`, `AiExportDataLoader.kt:98-102` | Afvis no-op/selv-swap, displayName(), tæl kun gennemførte sæt. | M | | R5:UX-024 (del) |
| R8:LOGIC-022 | sandt nu | `AnalyticsDao.kt:77-86`, `AiReportEngine.kt:488-491`, `AiExportScreen.kt:240-249` | Udelad igangværende uge, samtykketekst CSV, formatér RPE-tærskel. | M | | R5:UX-025 |
| R8:LOGIC-023 [LUKKET 2026-10-31 — d675fbb7] | sandt nu | `BackupScreen.kt:96, 145, 283` | Robust filnavns-regex, nowMillis, "sets" i RESTORE_REPLACES. | S | | R5:UX-035 |
