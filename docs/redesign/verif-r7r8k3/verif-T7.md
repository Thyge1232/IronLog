# Verifikation T7 — Tests, docs, hygiejne, migrationer

Kilde: review7.md (R7), review8.md (R8), review-kode-3.md (K3). Målt mod `3af80136` 2026-10-31 af Flash-verifikator (read-only). Dom-skala: `verificer-paastand`.

| ID | dom | fil:linje | rettelse | str | R5R6 |
|---|---|---|---|---|---|
| R7:TEST-001 [LUKKET 2026-10-31 — c26d33c4] | delvist sandt (inset80 ikke forældreløs) | `NumpadFitTest.kt:172,521`, `IronLogSheetFooterFontScaleTest.kt:34` | renderWithMeasuredBars i shell-today-2x; fillMaxSize i s15b; 6 manglende -dark | M | FR-59a/b |
| R7:TEST-002 [LUKKET 2026-10-31 — c26d33c4] | delvist sandt (calendar-expanded ER åben) | `WorkoutSessionScreenshotTest.kt:264`, `LogStatesScreenshotTest.kt:258,282`, `PostSessionFlashScreenshotTest.kt:244-253`, `WorkoutCalendarScreenshotTest.kt:234` | ret 5 fixtures | M | IL-141 |
| R7:TEST-003 [LUKKET 2026-10-31 — c26d33c4] | sandt nu | `ExerciseLibraryScreenshotTest.kt:104-114`, `AiCoachStudioScreenshotTest.kt:85-90,189`, `ProgressScreenScreenshotTest.kt:597-608` | ret fixtures | S | |
| R7:DS-010 [LUKKET 2026-10-31 — 02eabd0d] | sandt nu | `docs/arkitektur/PROJEKTKORT.md:105,134,256,270` | synk PROJEKTKORT | S | |
| K3:HYG-01 [LUKKET 2026-10-31 — bbc35c53] | sandt nu | `WorkoutSessionState.kt:105,117,214-237`, `Converters.kt:24-47`, ~42 DAO-metoder | slet død kode (grep-citat pr. sletning) | M | |
| K3:HYG-03 [DELVIST LUKKET 2026-10-31 — bbc35c53: TimeSource.today(); R8 + flyt backup-filer i T4] | sandt nu | `app/build.gradle.kts:45`, `data/backup/BackupScreen.kt:1`, 6 VM'er | R8 i release; flyt backup-filer; TimeSource.today() | M | |
| K3:PERF-06 [LUKKET 2026-10-31 — 2eecbfb8 + 44df2ecd] | sandt nu | `TrainingProgramListScreen.kt:285,304`, `ExerciseLibraryScreen.kt:309` | remember + key | S | |
| K3:TEST-01 [LUKKET 2026-10-31 — 2c1c6846] | sandt nu | `WorkoutSessionPageTest.kt:1848,1858` | startForegroundService + test for startExerciseRestTimer | S | |
| K3:TEST-02 [LUKKET 2026-10-31 — dc84147c] | delvist sandt (MigrationTest #83) | StrengthTrend/DataSeeder 0 tests; `ProgressionEngine.kt:155,157`; `AiPatchValidator.kt:145` | nye tests | M | R5:LOGIC-023 |
| K3:DATA-20 | delvist (exercise_equivalence/@Ignore = #83; restoreSequence mangler) | `MIGRATION_21_22.kt:52` m.fl. | restoreSequence i 6 migrationer | S | |
