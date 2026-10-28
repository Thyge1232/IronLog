# Review-kode 1+2 — samlet verifikation (2026-10-28)

**Mål:** `redesign` @ `d2b2da04`. **Kilder:** `review-kode-1.md` (58 påstande) og `review-kode-2.md` (35). **Metode:** fem read-only DeepSeek-verifikatorer (data, log/timer, program/analytics/UI, tests, sikkerhed/hygiejne) plus Orkestratorens egen måling af testsporet; hver påstand har én dom og et `fil:linje`-bevis. Domme: `sandt nu`, `delvist sandt`, `falsk præmis`, `rettet i kode`, `[UMÅLT]`.

## Tælling

| Dom | Antal |
|---|---:|
| sandt | 65 |
| delvist | 28 |
| **I alt** | **93** |

| Handling | Antal |
|---|---:|
| udskudt | 47 |
| byg | 46 |

## Register

| ID | Prio | Dom | Bevis (denne commit) | Handling |
|---|---|---|---|---|
| R1-DATA-01 | P1 | sandt nu | UserPreferencesRepository.kt:114, :155; MainActivity.kt:42 | byg: backup-guard |
| R1-DATA-02 | P2 | sandt nu | BackupRepository.kt:52-64; BackupViewModel.kt:82 | byg: backup-guard (P2 medtaget) |
| R1-DATA-03 | P2 | sandt nu | BackupRepository.kt:167-168; BackupViewModel.kt:118 | byg: backup-guard (P2 medtaget) |
| R1-DATA-04 | P2 | sandt nu | BackupRepository.kt:105,152,159-166; ZeroIdNormalizer.kt:99-100 | byg: backup-guard (P2 medtaget) |
| R1-DATA-05 | P2 | sandt nu | WorkoutDao.kt:584,517 vs AnalyticsDao.kt:193 | byg: pr-fix (P2 medtaget) |
| R1-DATA-06 | P2 | sandt nu | HardSetConstants.kt:42; OneRMCalculator.kt:17 | udskudt |
| R1-DATA-07 | P3 | delvist sandt | AnalyticsViewModel.kt:151-153 | udskudt |
| R1-DATA-08 | P3 | sandt nu | WorkoutSessionInput.kt:69; OneRMCalculator.kt:17 | udskudt |
| R1-DATA-09 | P3 | sandt nu | Formatters.kt:18,21; WorkoutSessionInput.kt:214; WorkoutSetRowComponents.kt:106 | udskudt |
| R1-DATA-10 | P3 | sandt nu | ActualRepPrCalculator.kt:12-16; ProgressScreen.kt:482,502 | udskudt |
| R1-DATA-11 | P2 | sandt nu | AiExportDataLoader.kt:191-194; AiReportEngine.kt:137-138,564-567 | udskudt |
| R1-DATA-12 | P2 | delvist sandt | AiExportDataLoader.kt:74,177; AiReportEngine.kt:244-250 | udskudt |
| R1-DATA-13 | P2 | sandt nu | AiExportViewModel.kt:602-607 vs :577-579 | byg: ai-patch (P2 medtaget) |
| R1-DATA-14 | P3 | delvist sandt | AiExportViewModel.kt:300-308; AiReportEngine.kt:172,447-456 | udskudt |
| R1-DATA-15 | P3 | sandt nu | AiReportEngine.kt:717-722 | udskudt |
| R1-DATA-16 | P3 | sandt nu | AiExportDataLoader.kt:79,83,206 | udskudt |
| R1-DATA-17 | P3 | sandt nu | AiPatchValidator.kt:90; ExerciseGridCard.kt:145-149 | udskudt |
| R1-DATA-18 | P3 | sandt nu | AnalyticsRepository.kt:169-175,194; OneRMCalculator.kt:7-11 | udskudt |
| R1-DATA-19 | P3 | sandt nu | Migration_39_40.kt:220-223,27-31 | byg: migration-seq (P2 medtaget) |
| R1-DATA-20 | P3 | sandt nu | WorkoutSessionViewModel.kt:88-104,529; AnalyticsCalculator.kt:180 | udskudt |
| R1-STATE-01 | P1 | sandt nu | WorkoutSessionToggle.kt:307-309; WorkoutSessionViewModel.kt:402; grep `dbSyncError` i app/src/test = 0 | byg: toggle-error |
| R1-STATE-02 | P2 | delvist sandt | ProgramBuilderViewModel.kt:1019-1023, 946; ProgramBuilderScreen.kt:119-122; TrainingProgramNavHost.kt:103 | udskudt |
| R1-STATE-03 | P2 | sandt nu | TimerManager.kt:57-74; WorkoutTimerService.kt:185,192; TimerManagerTest.kt:89-102 | byg: timer-service (P2 medtaget) |
| R1-STATE-04 | P2 | sandt nu | IronLogScaffold.kt:112-114; WorkoutTimerService.kt:174-183,214-222 | byg: timer-service (P2 medtaget) |
| R1-STATE-05 | P2 | sandt nu | AndroidManifest.xml:6; grep `RequestPermission` i app/src/main = 0; UserPreferencesRepository.kt:118 | byg: timer-service (P2 medtaget) |
| R1-STATE-06 | P3 | sandt nu | WorkoutSessionState.kt:177,224-231; WorkoutSessionViewModel.kt:88-104 | udskudt |
| R1-STATE-07 | P3 | delvist sandt | AiExportViewModel.kt:292-293,319-321; AiExportScreen.kt:325 | udskudt |
| R1-STATE-08 | P3 | delvist sandt | WorkoutSessionViewModel.kt:1585-1586; WorkoutSessionToggle.kt:156-157 | udskudt |
| R1-STATE-09 | P3 | sandt nu | BackupScreen.kt:130-131,146 | udskudt |
| R1-STATE-10 | P2 | sandt nu | WorkoutCalendarScreen.kt:262-269,313-315; WorkoutCalendarPickerWriteTest.kt:11-28 | byg: calendar-state (P2 medtaget) |
| R1-STATE-11 | P3 | sandt nu | WorkoutSessionScreen.kt:124-125; WorkoutCalendarScreen.kt:245; WorkoutSessionExpansionTest.kt:46 | udskudt |
| R1-CACHE-01 | P2 | delvist sandt | PageSupportCaches.kt:42,63-65; WorkoutPageLoader.kt:79,113; EditExerciseViewModel.kt:257; PageLoaderModule.kt:13-16 | byg: cache-refresh (P2 medtaget) |
| R1-BUG-01 | P2 | sandt nu | WorkoutSetRowComponents.kt:471-473,490-492; WorkoutCalendarScreen.kt:525-526 | udskudt |
| R1-BUG-02 | P2 | delvist sandt | CycleStrip.kt:92-102 (consume:95); VolumeCockpitScreen.kt:202,209 | udskudt |
| R1-BUG-03 | P2 | sandt nu | ExerciseGridCard.kt:222; Theme.kt:312,238-239,181-182,241 | byg: layout-log (P2 medtaget) |
| R1-BUG-04 | P3 | sandt nu | TrainingProgramListScreen.kt:692,718; ProgramBuilderHeader.kt:234; Theme.kt:181-182 | byg: layout-builder (P2 medtaget) |
| R1-BUG-05 | P3 | sandt nu | AiExportScreen.kt:157-164 | udskudt |
| R1-PERF-01 | P3 | delvist sandt | WorkoutSetRowComponents.kt:146,398; ExerciseGridCard.kt:132 | udskudt |
| R1-SEC-01 | P2 | delvist sandt | `AndroidManifest.xml:12`; `data_extraction_rules.xml:3-9`; `backup_rules.xml:3-4`; `PlannedWorkout.kt:24-25,36`; `UserPreferencesRepository.kt:52-74` | udskudt |
| R1-SEC-02 | P2 | sandt nu | `app/build.gradle.kts:102`; `libs.versions.toml:41,92`; grep app/src = 0; firebase-ai-AAR: INTERNET; firebase-common-22.0.1-AAR: FirebaseInitProvider | udskudt |
| R1-SEC-03 | P3 | sandt nu | `file_paths.xml:4,6,8,9`; `BackupRepository.kt:135`; `AiExportViewModel.kt:279,350` | udskudt |
| R1-HYG-01 | P3 | sandt nu | `AnalyticsRepository.kt:415-417`; `WorkoutDao.kt:662`; `OneRMCalculator.kt:7`; `AnalyticsRepositoryTest.kt:111,121`; `WorkoutDaoTest.kt:123` | udskudt |
| R1-HYG-02 | P3 | sandt nu | `Migration_36_37.kt:32`; `Migration_34_35.kt:126`; room-compiler-2.7.2 `OpenDelegateWriter` emitter `PRAGMA foreign_keys = ON` | udskudt |
| R1-HYG-03 | P3 | sandt nu | `app/build.gradle.kts:42,40-48`; grep *.kts: ingen `signingConfig`/keystore | udskudt |
| R1-HYG-04 | P3 | sandt nu | `MockRepository.kt:10`; `MockDao.kt:12`; `DatabaseModule.kt:57`; grep: ingen kaldere | udskudt |
| R1-HYG-05 | P3 | sandt nu | `WorkoutSessionViewModel.kt:88-104` (15 parametre), 1648 linjer målt; 932, 865, 1412, 1606, 1614 | udskudt |
| R1-TEST-01 | P1 | sandt nu | `MigrationTest.kt:22,30,238-274`; `migrations/Migration_39_40.kt:63-64`; `app/build.gradle.kts:119` | byg: migration-seq |
| R1-TEST-02 | P2 | sandt nu | `WorkoutSessionPageTest.kt:362-367`; `WorkoutSetUpdates.kt:54`; `ProgressionEngine.kt:289-296`; `WorkoutPageBuilders.kt:155` | udskudt |
| R1-TEST-03 | P2 | sandt nu | `WorkoutDaoTest.kt:102`; `WorkoutDao.kt:46,588` | udskudt |
| R1-TEST-04 | P2 | sandt nu | `AnalyticsRepository.kt:274-279`; `VolumeCockpitViewModelTest.kt:220`; `AnalyticsRepositoryTest.kt` uden getMuscleVolume | udskudt |
| R1-TEST-05 | P2 | sandt nu | `WorkoutDao.kt:85,609`; ingen `WorkoutRepositoryTest.kt` | udskudt |
| R1-TEST-06 | P2 | sandt nu | `WorkoutSessionViewModel.kt:527-535`; `WorkoutSessionPageTest.kt:103`; `WorkoutSessionViewModelTest.kt:101`; `ComputeToggleMutationTest.kt:64` | udskudt |
| R1-TEST-07 | P2 | delvist sandt | `ProgramRepositoryTest.kt:38-40`; `LoggingRepositoryTest.kt:51-55,794-850` | udskudt |
| R1-TEST-08 | P3 | sandt nu | `TrainingProgramListViewModel.kt:112-115`; `TrainingProgramListViewModelTest.kt` (kun rename) | udskudt |
| R1-TEST-09 | P3 | sandt nu | `WorkoutDao.kt:404-418`; grep: ingen testkald | udskudt |
| R1-TEST-10 | P3 | sandt nu | `ExerciseDao.kt:25,29`; `LastPerformanceLabelTest.kt:31`; ingen `ExerciseDaoTest` | udskudt |
| R1-TEST-11 | P3 | sandt nu | `AnalyticsDao.kt:153`; `VolumeCockpitViewModelTest.kt:218`; `AnalyticsDaoTest.kt` uden getCompletedSessionDays | udskudt |
| R1-TEST-12 | P3 | sandt nu | `TimerManagerTest.kt:89-102` | udskudt |
| R2-DATA-01 | P0 | sandt nu | ProgramDao.kt:186,202-204; ProgramBuilderViewModel.kt:960-987 | byg: program-undo |
| R2-DATA-02 | P1 | delvist sandt | Migration_39_40.kt:205-206; Migration_34_35.kt:146 | byg: migration-seq |
| R2-DATA-03 | P1 | sandt nu | ZeroIdNormalizer.kt:72-73,99-100; AnalyticsRepository.kt:238-239 | byg: backup-guard |
| R2-DATA-04 | P1 | delvist sandt | BackupRepository.kt:52-64,147-172; UserPreferencesRepository.kt:155,157 | byg: backup-guard |
| R2-DATA-05 | P2 | delvist sandt | LoggingRepository.kt:437,149; WorkoutDao.kt:577; AnalyticsDao.kt:362; WorkoutDao.kt:74,603 | byg: pr-fix (P2 medtaget) |
| R2-DATA-06 | P2 | delvist sandt | LoggingRepository.kt:597-615; AnalyticsRepository.kt:227-245; ProgramDao.kt:26; AiExportViewModel.kt:543 | udskudt |
| R2-STATE-01 | P1 | sandt nu | EditExerciseScreen.kt:113; EditExerciseViewModel.kt:53-84 | byg: edit-exercise |
| R2-STATE-02 | P1 | delvist sandt | ProgramBuilderViewModel.kt:973-987; ProgramBuilderScreen.kt:275-276,605-606 | byg: program-undo |
| R2-STATE-03 | P1 | sandt nu | WorkoutCalendarScreen.kt:262-270,351,313-315 | byg: calendar-state |
| R2-STATE-04 | P1 | sandt nu | WorkoutSessionSets.kt:49-55; WorkoutSessionFinish.kt:121; WorkoutSessionViewModel.kt:1271 | byg: set-update-channel |
| R2-STATE-05 | P1 | sandt nu | AnalyticsViewModel.kt:261-281,329,460-466 | byg: keylift |
| R2-STATE-06 | P1 | sandt nu | ProgramBuilderScreen.kt:98-110,124-160; VolumeCockpitScreen.kt:133-136 | byg: program-builder-state |
| R2-STATE-07 | P2 | sandt nu | AiExportScreen.kt:122-179; VolumeCockpitViewModel.kt:66-74; ProgramBuilderViewModel.kt:744-746; ExerciseNotesSheet.kt:238; CycleStrip.kt:92-102 | udskudt |
| R2-STATE-08 | P1 | sandt nu | TrainingProgramNavHost.kt:94-100; ProgramBuilderViewModel.kt:946-955; AiExportViewModel.kt:107,409 | byg: program-builder-state |
| R2-CACHE-01 | P1 | delvist sandt | WorkoutSessionViewModel.kt:1267-1283,974-975; PageSupportCaches.kt:42-43 | byg: cache-refresh |
| R2-CACHE-02 | P1 | sandt nu | AnalyticsViewModel.kt:165-174,372,525-529; ProgressScreen.kt:102-105 | byg: cache-refresh |
| R2-CACHE-03 | P2 | delvist sandt | WorkoutSessionViewModel.kt:932-991; WorkoutSessionState.kt:207; WorkoutPageLoader.kt:161,247 | byg: cache-refresh (P2 medtaget) |
| R2-BUG-01 | P0 | delvist sandt | WorkoutSessionViewModel.kt:879-898; WorkoutPageBuilders.kt:126-138; WorkoutPageLoader.kt:172; AnalyticsRepository.kt:374-394 | byg: week-advance |
| R2-BUG-02 | P0 | sandt nu | WorkoutSessionInput.kt:96,129-133; WorkoutSetUpdates.kt:150-176 | byg: numpad-ghost |
| R2-BUG-03 | P1 | sandt nu | WorkoutSetUpdates.kt:45-46,63; WorkoutSessionSets.kt:102; SetInput.kt:26 | byg: numpad-ghost |
| R2-BUG-04 | P1 | sandt nu | WorkoutExerciseSetJoin.kt:20-23; AnalyticsRepository.kt:112; AnalyticsDao.kt:247 | byg: pr-join |
| R2-BUG-05 | P1 | sandt nu | AiExportViewModel.kt:577-588,605-607; WorkoutDao.kt:690-702; WorkoutSessionFinish.kt:243; LoggingRepository.kt:394 | byg: ai-patch |
| R2-BUG-06 | P1 | delvist sandt | AnalyticsCalculator.kt:132-135,140,138; PostSessionFlashScreen.kt:168-170 | byg: pr-fix |
| R2-BUG-07 | P1 | sandt nu | Formatters.kt:18,22; WorkoutSetRowComponents.kt:106-107; WorkoutSessionInput.kt:51,211,214 | byg: format-weight |
| R2-BUG-08 | P1 | sandt nu | CustomDateRangeSheet.kt:70-88,189-198 | byg: calendar-state |
| R2-BUG-09 | P1 | delvist sandt | ProgramBuilderViewModel.kt:1058-1060; ProgressionEngine.kt:58-63; PlannedVolumeCalculator.kt:65-66,126; VolumeCockpitViewModel.kt:243-244 | byg: program-builder-state |
| R2-BUG-10 | P1 | delvist sandt | WorkoutSetUpdates.kt:38,96; WorkoutSessionSets.kt:167; WorkoutSessionViewModel.kt:1485-1509,1047-1061 | byg: numpad-ghost |
| R2-BUG-11 | P1 | delvist sandt | IndustrialStepper.kt:159; MuscleTargetEditorSheet.kt:298; ExerciseGridCard.kt:553-554; EditExerciseScreen.kt:547 | byg: layout-builder |
| R2-BUG-12 | P2 | delvist sandt | ExerciseGridCard.kt:222; WorkoutSetRowComponents.kt:178; IronLogButtons.kt:236; ProgressScreen.kt:203,215,496,608 | byg: layout-log (P2 medtaget) |
| R2-BUG-13 | P1 | delvist sandt | IronLogScaffold.kt:112-114; WorkoutTimerService.kt:185; AndroidManifest.xml:6; grep service-tests = 0 | byg: timer-service |
| R2-PERF-01 | P2 | delvist sandt | WorkoutSessionFinish.kt:101-108; LoggingRepository.kt:368-372; AnalyticsRepository.kt:338-347; PlannedWorkout.kt:15; ProgramDomain.kt:61 | udskudt |
| R2-SEC-01 | P1 | sandt nu | `BackupScreen.kt:255`; `BackupRepository.kt:43,81-82`; `BackupRepositoryTest.kt:129-364` | byg: backup-guard |
| R2-SEC-02 | P2 | sandt nu | `AiExportViewModel.kt:205-210,310,435-440,139-145`; `file_paths.xml:4-9`; `AiExportViewModelTest.kt:205` | udskudt |
| R2-HYG-01 | P2 | delvist sandt | `app/build.gradle.kts:42,102`; `AnalyticsRepository.kt:193`; pakkemismatch data/backup, data/models, MyMenuApp; `AnalyticsCalculator.kt:3`; `AiReportEngine.kt:13-19`; 37 døde DAO-metoder | udskudt |
| R2-TEST-01 | P1 | delvist sandt | `WorkoutSessionViewModelTest.kt:867-902`; `WorkoutSetUpdates.kt:69-83`; `WorkoutSessionPageTest.kt:326-368`; `FakeWorkoutPageLoader.kt:82`; `app/build.gradle.kts:58` | byg: tests |

## Læsning

- **Bygges nu:** de fem P0/P1-spor i `review-kode-phase1-2026-10-28.md` plus `pr-join`, `calendar-state`, `edit-exercise` og `keylift`.
- **Bygges i fase 2:** `week-advance`, `ai-patch`, `pr-fix`, `format-weight`, `program-builder-state`, `cache-refresh`, `layout-log`, `layout-builder`, `toggle-error`, `set-update-channel`, `tests` — hver kun efter de filer, den deler, er landet.
- **Udskudt:** P2/P3-fund uden for blocker-kæden; de har dom og bevis i tabellen og bygges i en senere runde.
- **Afvist:** falske præmisser og allerede rettede fund; de bygges ikke.