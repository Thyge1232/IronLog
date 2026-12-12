# Projektkort — IronLog

**Formål: Gå fra opgave/feature til de 3–6 relevante filer uden at scanne hele repoet.**
Beskriver arkitekturen som koden er implementeret i `app/src/main/java/com/example/mymenuapp/`.
Regler og roller: [AGENTS.md](../../AGENTS.md). Workflow og dokumenter: [WORKFLOW.md](WORKFLOW.md).
Design, tokens og typografi: [DESIGN.md](../../DESIGN.md). Målt testtal og regression: [baseline.md](../baseline.md).

---

## 1. Nøgletal & Rammer
- **Moduler & Pakke:** 1 modul (`:app`), single-activity (`MainActivity`), `@HiltAndroidApp MyMenuApp` (`MyMenuApp/MyMenuApp.kt`). Kotlin-pakke: `com.example.mymenuapp`; `applicationId`: `com.example.ironlog` i alle byggetyper (#134).
- **Data & Room:** Room v45, 8 `@Serializable` entiteter (`data/models/`), 6 DAO'er (`data/local/`), 38 migrationer i `AppDatabase.ALL_MIGRATIONS`, 10 repositories (`+ AiExportRepository`, `+ data/health/HealthConnectSyncManager`).
- **DI & Sømlinje:** Hilt i `SingletonComponent` (5 moduler i `di/`). Eneste `@Binds`-interface er `WorkoutPageLoader → DefaultWorkoutPageLoader` (`di/PageLoaderModule.kt`), indskudt mellem `WorkoutSessionViewModel` og `LoggingRepository`/`ExerciseRepository`/`WorkoutRepository` så log-skærmen kan testes via `FakeWorkoutPageLoader`. `WorkoutSetCompletionCoordinator` koordinerer sæt-fuldførelse mellem UI og lockscreen-notifikation.
- **ViewModels:** 11 `@HiltViewModel` (alle med egen testklasse). Ingen use-case-lag; forretningslogik bor i `domain/` og i repositories/VM'er (`PostPeakStraightSetReset` til Post-Peak vægtdrop, `WarmupRampCalculator` til opvarmningsrampe).
- **Offline-first & Adaptive:** 0 netværkskald, 0 eksterne API'er (`android.permission.INTERNET` forbudt). Baggrund/widgets: `@AndroidEntryPoint WorkoutTimerService.kt` (`specialUse` FGS + API 36 `ProgressStyle`), `WorkoutTimerActionReceiver.kt` (`goAsync()` `"✓ Log Set"`), `ui/widgets/` (`NextWorkoutWidget`, `BodyweightTrendWidget`) og `nav/IronLogNavigationRail.kt` (`>=600dp` rail / `>=720dp` 2-pane).

---

## 2. Navigation & Opslag pr. Feature
Navigation styres af `nav/Screen.kt` (`@Serializable` ruter), `nav/TrainingProgramNavHost.kt`, `nav/BottomNavDestination.kt`, `nav/IronLogScaffold.kt` (`IronLogTopBars.kt`, `IronLogBottomNav.kt`, `IronLogNavigationRail.kt`) og `nav/ScaffoldBars.kt` (`RestTimerBar`, `FinishWorkoutBar`).
- **4 faner (Today · Program · Exercises · Progress); Settings/AI Coach/Backup åbnes fra top-barens overflow-menu (#24).** `IronLogScaffold` deler `WorkoutSessionViewModel`-instans med log-ruten via `hiltViewModel(backStackEntry)`.

| Feature / Fane | Rute & Skærm | ViewModel | Nøglefiler, Ark, Domain & Test-indgang |
|---|---|---|---|
| **Today / Log** (Fane 1, `startDestination`) | `Screen.WorkoutUnified`<br>`ui/screens/training/log/WorkoutCalendarScreen.kt` | `WorkoutSessionViewModel` (+ `WorkoutSessionSets.kt`, `WorkoutSessionExercises.kt`, `WorkoutSetUpdates.kt`, `WorkoutSessionLogic.kt`, `WorkoutSessionToggle.kt`, `domain/WorkoutSetCompletionCoordinator.kt`, `WorkoutSessionFinish.kt`, `WorkoutSessionObservers.kt`, `WorkoutSessionPages.kt`, `WorkoutSessionInput.kt`, `WorkoutSessionState.kt`, `WorkoutSessionWorkout.kt`, `WorkoutSessionViewSupport.kt`) | **Skærm & Kalender:** `WorkoutCalendarScreen.kt`, `WorkoutCalendarComponents.kt`, `WorkoutCalendarContent.kt`, `WorkoutCalendarMessages.kt`, `WorkoutCalendarSheetState.kt`, `DateStrip.kt`.<br>**Aktiv session & Deling:** `WorkoutSessionScreen.kt`, `WorkoutSessionComponents.kt` (`EmptyStateLayout`, `BackupAgeLine`), `ExerciseGridCard.kt`, `WorkoutSetRowComponents.kt` (`UnifiedSetRow`, `SwipeAdjustCell`, `SetActionPill`), `PostSessionFlashScreen.kt`, `PostSessionFlashComponents.kt`, `PostSessionShareCard.kt`.<br>**Ark & Domain:** `QuickExercisePickerSheet.kt`, `CopyHistoryBottomSheet.kt`, `ExerciseNotesSheet.kt`, `PlateCalculatorSheet.kt`, `WarmupRampSheet.kt`, `PostWorkoutSurveySheet.kt`, `TemplatePickerBottomSheet`, `domain/PlateCalculator.kt`, `domain/WarmupRampCalculator.kt`, `domain/PostPeakStraightSetReset.kt`.<br>**Data/Cache & Tests:** `WorkoutPageLoader.kt`, `WorkoutPageBuilders.kt`, `PageSupportCaches.kt`, `FakeWorkoutPageLoader.kt`, `WorkoutSessionViewModelTest`, `WorkoutSessionPageTest`, `WorkoutSetCompletionCoordinatorTest`. |
| **Program** (Fane 2) | `Screen.ProgramList`<br>`Screen.ProgramOverview(programId)` (`-1L` = nyt program)<br>`ui/screens/training/program/create/` | `TrainingProgramListViewModel`<br>`ProgramBuilderViewModel` (`ProgramBuilderCockpitBridge.kt`, `ProgramBuilderSlotActions.kt`, `ProgramBuilderDayActions.kt`, `ProgramBuilderPersistence.kt`, `ProgramBuilderUndo.kt`, `ProgramBuilderModel.kt`) | **Filer:** `TrainingProgramListScreen.kt` (`StarterSplitPreviewSheet`), `StarterSplits.kt` (`domain/`), `ProgramBuilderScreen.kt` (2-pane ved `>= 720.dp`), `ProgramBuilderHeader.kt`, `ProgramBuilderDayTabs.kt`, `ProgramBuilderExerciseCard.kt` (inline slot-edit #145.4), `ProgramBuilderGridAndSheets.kt`, `ProgramBuilderNumpad.kt`, `ProgramBuilderPresets.kt`, `ProgramBuilderSave.kt`, `ProgramBuilderVolumeCard.kt`, `ProgramBuilderVolumeSummary.kt`, `ProgramBuilderSheets.kt` (`ProgressionStrategySheet`, `ProgramPeriodizationSheet`), `ProgramBuilderAdvanceDialog.kt`, `CustomProgressionBottomSheet.kt`, `ProgressionUtils.kt`.<br>**Tests:** `ProgramBuilderViewModelTest`, `TrainingProgramListViewModelTest`, `ProgressionPresetResolutionTest`, `StarterSplitsTest`, `PostPeakStraightSetResetTest`. |
| **Volume Cockpit** (Overlay / 2-pane i Builder) | Fuldt overlay (`uiState.showVolumeCockpit`) eller 2-pane `embedded = true` (`>= 720.dp`)<br>`ui/screens/training/volume/VolumeCockpitScreen.kt` | `VolumeCockpitViewModel` | **UI & Hosts:** `CycleStrip.kt`, `LedgerRowView.kt`, `RestDaysValue.kt`, `MuscleTargetEditorSheet.kt` (hostes også fra Log), `VolumeCockpitEditorHost.kt` (impl. af `ProgramBuilderViewModel`).<br>**Domain (`domain/volume/`):** `PlannedVolumeCalculator.kt`, `EffectiveWeeklyTarget.kt`, `RotationFactor.kt`, `VolumeTolerance.kt`, `VolumeChain.kt`, `CyclePlan.kt`, `VolumeLedger.kt`, `VolumeCockpitHost.kt`. |
| **Exercises** (Fane 3) | `Screen.ExerciseLibrary`<br>`Screen.EditExercise(exerciseId)` (`-1L` = ny)<br>`ui/screens/training/exercises/library/` | `ExerciseLibraryViewModel` (i `ExerciseLibraryViewmodel.kt`)<br>`EditExerciseViewModel` | **Filer:** `ExerciseLibraryScreen.kt`, `ExerciseLibraryList.kt`, `EditExerciseScreen.kt`, `BrandPickerBottomSheet.kt`. Returnerer valgte/oprettede øvelser til Log via `NavResults`; e1RM indlæses on-demand ved `openBrandPicker` (#96/#141); valgfri `startingWeightKg` på `MACHINE` og `BARBELL`.<br>**Tests:** `ExerciseLibraryViewModelTest`, `EditExerciseViewModelTest`. |
| **Progress** (Fane 4) | `Screen.Analytics`<br>`ui/screens/analytics/ProgressScreen.kt` | `AnalyticsViewModel` | **UI & Ark:** `ProgressScreen.kt` (3 linser: *Overview · Volume · Body & Recovery*; 2-pane ved `>= 720.dp`), `ProgressScreenComponents.kt` (`KpiTile`, `E1rmSparkline`), `ExerciseDetailSheet.kt`, `ExerciseDetail.kt`, `KeyLiftPickerSheet.kt`, `LogBodyweightSheet.kt`, `CustomDateRangeSheet.kt`, Vico-diagrammer.<br>**Domain:** `AnalyticsCalculator`, `PrCalculator`, `ActualRepPrCalculator`, `RelativeStrength`, `StrengthTrend`, `TrainingFrequencyCalculator`, `WorkCapacityCalculator`, `RpeAdherenceCalculator`, `SetMetricsCalculator`, `BlockWeekSync`, `HardSetConstants`. |
| **AI Coach** (Overflow / Sharesheet) | `Screen.AiExport(programId = -1L)` + `.AiCoachImportAlias`<br>`ui/screens/analytics/AiExportScreen.kt` | `AiExportViewModel` (`AiExportPatchHandler.kt`, `AiExportUiState.kt`, `AiExportDataLoader.kt`) | **UI & Ark:** `AiExportSections.kt`, `FullPromptSheet.kt`, `AiExportExercisePickerSheet.kt`, `MetricHelpSheet.kt`.<br>**Data & Domain:** `data/repository/AiExportRepository.kt`, `domain/ai/` (`AiReportEngine.kt`, `ExportConfig.kt`, `AiReportInputs.kt`, `AiPatchDomain.kt`, `AiPatchParser.kt`, `AiPatchValidator.kt` — udgang/indgang via Clipboard/`Intent`, 0 API-kald). |
| **Settings, Backup & Health** (Overflow) | `Screen.Settings`, `Screen.Backup`<br>`ui/screens/settings/SettingsScreen.kt`<br>`ui/screens/backup/BackupScreen.kt` | `SettingsViewModel`<br>`BackupViewModel` (`ui/screens/backup/BackupViewModel.kt`) | **Data:** `UserPreferencesRepository.kt` (DataStore), `BackupRepository.kt` (`BackupDao` + SAF JSON import/export + `listPreRestoreCopies()`/`importPreRestoreCopy()`, D2D cloud-eksklusion), `SafAutoBackupHelper.kt` (`data/backup/`), `ZeroIdNormalizer.kt`, `data/health/HealthConnectSyncManager.kt` (`ACTION_SHOW_PERMISSIONS_RATIONALE`, `ViewPermissionUsageAlias`, `HealthConnectSyncManagerTest`). |
| **Global Timer & Widgets** (Scaffold / OS) | `nav/ScaffoldBars.kt` (`RestTimerBar`) + `ui/widgets/` | `ScaffoldTimerViewModel` | `domain/TimerManager.kt`, `services/WorkoutTimerService.kt`, `services/WorkoutTimerActionReceiver.kt`, `services/FinishedRestNotification.kt` (LOW nedtælling m. API 36 `ProgressStyle` + lydløs HIGH `workout_timer_done_v2` m. `PlateCalculator` `BigTextStyle` og `"✓ Log Set"` `goAsync()`); `ui/widgets/NextWorkoutWidget.kt`, `BodyweightTrendWidget.kt`, `IronLogWidgetState.kt`. |

---

## 3. Dependency Injection (`di/`)
Alle 5 Hilt-moduler er installeret i `SingletonComponent`; øvrige klasser (`TimerManager`, repositories, `DataSeeder`, `AiReportEngine`) bruger `@Inject constructor`.

| Modul | Leverer | Scope / Bemærkning |
|---|---|---|
| `di/DatabaseModule.kt` | `AppDatabase` (+ `ALL_MIGRATIONS`, `MuscleGroupTargetSeedCallback`), 5 DAO'er, `@Named("ironlog_json") Json` | `@Singleton`. **`BackupDao` er ikke i modulet** — hentes via `db.backupDao()` i `BackupRepository.kt:66`. |
| `di/DispatcherModule.kt` | `@Named("io_dispatcher" / "default_dispatcher" / "main_dispatcher") CoroutineDispatcher` | Uscoped. |
| `di/DataStoreModule.kt` | `DataStore<Preferences>` (`Context.dataStore`) | `@Singleton`. |
| `di/TimeSourceModule.kt` | `TimeSource` (over `SystemClock`/`System`) | `@Singleton`. |
| `di/PageLoaderModule.kt` | `@Binds WorkoutPageLoader → DefaultWorkoutPageLoader` | Bevidst uscoped (eneste interface-binding; øvrige afhængigheder substitueres via konstruktør i tests). |

---

## 4. Data, Room & Fælles UI
- **Entiteter (`data/models/`, 8 stk.):**
  - *Skabelon:* `ProgramTemplate` ──1:n──► `WorkoutDayTemplate` ──1:n──► `ExerciseSlot`
  - *Logget (CASCADE):* `PlannedWorkout` ──1:n──► `PlannedExercise` ──1:n──► `SetInput`
  - *Katalog & Mål:* `Exercise` (blødt slettet via `isDeleted`), `MuscleGroupTarget` (PK = muskelgruppens navn).
  - `ExerciseSlot` (planlagt) og `PlannedExercise` (udført) er separate tabeller; begge har `progressionStrategyJson: String?`, som afkodes med `@Named("ironlog_json") Json` til `ProgressionStrategy` (sealed interface, discriminator `"type"`, `encodeDefaults = true`).
- **Konvertere & Seeding:** `data/local/Converters.kt`; `data/seed/DataSeeder.kt` (fra `MyMenuApp.onCreate()` på `Dispatchers.IO`, kun tomme tabeller) + `MuscleGroupTargetSeedCallback`.
- **Repositories (10 stk., `data/repository/` + `data/models/MuscleGroupTargetRepository.kt`, samt `data/health/HealthConnectSyncManager.kt`):**

| Repository | DAO / Kilde | Primære forbrugere & Ansvar | Testklasse |
|---|---|---|---|
| `LoggingRepository` | `WorkoutDao`, `ProgramDao`, `ExerciseDao`, `AppDatabase` | `WorkoutSessionViewModel`, `ProgramBuilderViewModel`, `DefaultWorkoutPageLoader`, `WorkoutSetCompletionCoordinator` (`db.withTransaction`: `copyFullWorkout`, `createSessionFromTemplate`, `completeWorkoutAndProgressTargets`) | `LoggingRepositoryTest` |
| `AnalyticsRepository` | `AnalyticsDao` | `AnalyticsViewModel`, `AiExportViewModel`, `WorkoutSessionViewModel`, `ExerciseLibraryViewModel` (`detectStagnation`, `getMuscleVolume`, `getRawPrSetsForExercises`) | `AnalyticsRepositoryTest` |
| `UserPreferencesRepository` | `DataStore<Preferences>` | 8 VM'er + `BackupRepository` + `DataSeeder` + `TimerManager` + `WorkoutTimerService` + `MainActivity` (inkl. skive-toggles & Post-Peak drop-procent) | `UserPreferencesRepositoryTest` |
| `ProgramRepository` | `ProgramDao`, `AppDatabase` | `ProgramBuilderViewModel`, `WorkoutSessionViewModel`, `DataSeeder` (inkl. atomar `advanceProgramToWeekWithReset`) | `ProgramRepositoryTest` |
| `TrainingProgramRepository` | `ProgramDao` | `WorkoutSessionViewModel`, `ProgramBuilderViewModel`, `TrainingProgramListViewModel`, `AnalyticsViewModel`, `AiExportViewModel` | — |
| `ExerciseRepository` | `ExerciseDao` | `ExerciseLibraryViewModel`, `EditExerciseViewModel`, `DefaultWorkoutPageLoader`, `WorkoutSessionViewModel`, `ProgramBuilderViewModel` | `ExerciseRepositorySaveTest` |
| `WorkoutRepository` | `WorkoutDao` | `AnalyticsViewModel`, `WorkoutSessionViewModel`, `DefaultWorkoutPageLoader` | `WorkoutRepositoryTest` |
| `BackupRepository` | `BackupDao` (`db.backupDao()`), `Context`, `UserPreferencesRepository` | `BackupViewModel` (SAF import/export + `wal_checkpoint` + `NonCancellable` restore + pre-restore snapshots) | `BackupRepositoryTest`, `BackupExportIntegrityTest` |
| `MuscleGroupTargetRepository` | `MuscleGroupTargetDao` | `WorkoutSessionViewModel`, `AnalyticsViewModel`, `AiExportViewModel`, `ProgramBuilderViewModel`, `VolumeCockpitViewModel` (bor i `data/models/`) | `MuscleGroupTargetTest` |
| `AiExportRepository` | `ProgramDao`, `WorkoutDao`, `AppDatabase`, `Context` | `AiExportViewModel`, `AiExportDataLoader`, `AiExportPatchHandler` (prompt-data, atomar JSON-patch-transaktion, `FileProvider`-eksport m. 24h TTL) | `AiExportRepositoryTest` |

- **Fælles UI (`ui/components/`, 30 filer) & Tema (`ui/theme/`):** `IronLogDialogs` (alt dialog-ansvar), `IndustrialSectionCard`, `GroupedCardItem`, `IronLogButtons`, `IronLogRows`, `IronLogTextField`, `IronLogSettingRow`, `IronLogBottomSheet`, `IronLogSheetHeader`, `IronLogConfirmDialog`, `IronLogOverflowMenu`, `IronLogScreenHeader`, `CompactIndustrialTopBar`, `IronLogSnackbar`, `ExerciseFilterBar`, `CustomNumpad`, `IndustrialStepper`, `IncrementSelector`, `FlowChipGroup`, `ChipColors`, `MetaBadges`, `ProgressionPresetTag`, `RestTimePresets`, `SetStatusShape`, `EmptyStates`, `Skeleton`, `FadeEdges`, `Formatters`, `LocalBottomBarPadding`, `AdaptiveLayout` + `ui/common/UiText`. Tema (`ui/theme/`): `Theme.kt`, `Motion.kt` (`LocalMotionEnabled` + `0ms`-helpers), `Haptics.kt` (`TouchRole`). `gradle/design-rules.gradle.kts` håndhæver **9 regler** (`K13-fontsize`, `K-color-literal`, `HAPTIC-role`, `GRID-4dp`, `DIALOG-ironlog-only`, `SNACKBAR-ironlog-only`, `SHAPE-tokens-only`, `ICON-lucide-only`, `LOCALE-explicit`).

---

## 5. Faldgruber & Verifikationsporte
1. **Pakke ≠ mappe (2 steder — søg på symbol, ikke sti):** `data/models/MuscleGroupTargetRepository.kt` → `package com.example.mymenuapp.data.repository`; `MyMenuApp/MyMenuApp.kt` → rodpakken `com.example.mymenuapp`.
2. **Pakkenavn vs. applicationId:** Koden ligger i `com.example.mymenuapp`, men `applicationId` er `com.example.ironlog` (#134; ingen separat testapp).
3. **Delt DAO mellem repositories:** `ProgramDao` deles af `ProgramRepository`, `TrainingProgramRepository` og `AiExportRepository`. `WorkoutDao` deles af `LoggingRepository`, `WorkoutRepository` og `AiExportRepository`. Tjek alle forbrugere ved ændring af queries.
4. **DAO-projektioner er UI-modeller:** `ExerciseDao.ExerciseWithMeta` og `ProgramDao.ProgramSummary` bruges direkte i composables.
5. **Migrationer & skema:** Filnavn ≠ migrationsnavn: `data/local/migrations/Migration_39_40.kt` indeholder `MIGRATION_39_40` (`:9`)..`MIGRATION_44_45` (`:242-270`); `Migration_14_17.kt` samler 14→17; enkelte filer har mellemrum (`Migration 7 8.kt`). Ingen `fallbackToDestructiveMigration()` — fejl blokerer opstart. Skemaer i `app/schemas/` (8–25, 29–45).
6. **Filnavn med lille `m`:** `ExerciseLibraryViewmodel.kt` definerer `class ExerciseLibraryViewModel`.
7. **WorkoutPageLoader i UI-pakken:** `WorkoutPageLoader.kt` ligger i `ui/screens/training/log/`, men er et data-orkestreringslag.
8. **Tests & Porte (`app/build.gradle.kts`):** Alt kører på JVM (JUnit + MockK + Robolectric + Roborazzi; ingen `@HiltAndroidTest`, `isReturnDefaultValues = true`). Porte: `testDebugUnitTest` + `assembleDebug` + `verifyDesign` (`designRules` + `designRulesRatchetSelfTest` + `verifyRoborazziDebug` + `checkAgentRulesSync` + `checkDesignSync`) + `printTestCount`. Brug aldrig `./gradlew check` (AGP Lint crasher mod Kotlin 2.2.20).
