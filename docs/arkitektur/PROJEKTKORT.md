# Projektkort — IronLog

**Formål: Gå fra opgave/feature til de 3–6 relevante filer uden at scanne hele repoet.**
Beskriver arkitekturen som koden er implementeret i `app/src/main/java/com/example/mymenuapp/`.
Regler og roller: [AGENTS.md](../../AGENTS.md). Workflow og dokumenter: [WORKFLOW.md](WORKFLOW.md).
Design, tokens og typografi: [DESIGN.md](../../DESIGN.md). Målt testtal og regression: [baseline.md](../baseline.md).

---

## 1. Nøgletal & Rammer
- **Moduler & Pakke:** 1 modul (`:app`), single-activity (`MainActivity`), `@HiltAndroidApp MyMenuApp` (`MyMenuApp/MyMenuApp.kt`). Kotlin-pakke: `com.example.mymenuapp`; `applicationId`: `com.example.ironlog` (`.redesign` i debug).
- **Data & Room:** Room v41, 8 `@Serializable` entiteter (`data/models/`), 7 DAO'er (`data/local/`), 34 migrationer i `AppDatabase.ALL_MIGRATIONS`, 9 repositories.
- **DI & Sømlinje:** Hilt i `SingletonComponent` (5 moduler i `di/`). Eneste `@Binds`-interface er `WorkoutPageLoader → DefaultWorkoutPageLoader` (`di/PageLoaderModule.kt`), indskudt mellem `WorkoutSessionViewModel` og `LoggingRepository`/`ExerciseRepository`/`WorkoutRepository` så log-skærmen kan testes via `FakeWorkoutPageLoader`.
- **ViewModels:** 11 `@HiltViewModel` (alle med egen testklasse). Ingen use-case-lag; forretningslogik bor i `domain/` og i repositories/VM'er.
- **Offline-first:** 0 netværkskald, 0 eksterne API'er. Eneste baggrundsarbejde er `@AndroidEntryPoint WorkoutTimerService.kt` (`specialUse` foreground service).

---

## 2. Navigation & Opslag pr. Feature
Navigation styres af `nav/Screen.kt` (`@Serializable` ruter), `nav/TrainingProgramNavHost.kt`, `nav/BottomNavDestination.kt` og `nav/IronLogScaffold.kt` + `nav/ScaffoldBars.kt` (`RestTimerBar`, `FinishWorkoutBar`).
- **4 faner (Today · Program · Exercises · Progress); Settings/AI Coach/Backup åbnes fra top-barens overflow-menu (#24).** `IronLogScaffold` deler `WorkoutSessionViewModel`-instans med log-ruten via `hiltViewModel(backStackEntry)`.

| Feature / Fane | Rute & Skærm | ViewModel | Nøglefiler, Ark, Domain & Test-indgang |
|---|---|---|---|
| **Today / Log** (Fane 1, `startDestination`) | `Screen.WorkoutUnified`<br>`ui/screens/training/log/WorkoutCalendarScreen.kt` | `WorkoutSessionViewModel` (+ `WorkoutSessionSets.kt`, `WorkoutSessionExercises.kt`, `WorkoutSetUpdates.kt`, `WorkoutSessionLogic.kt`, `WorkoutSessionToggle.kt`, `WorkoutSessionFinish.kt`, `WorkoutSessionObservers.kt`, `WorkoutSessionPages.kt`) | **Skærm & Kalender:** `WorkoutCalendarScreen.kt`, `WorkoutCalendarComponents.kt`, `WorkoutCalendarDaySheet.kt`, `WorkoutCalendarContent.kt`, `WorkoutCalendarMessages.kt`, `DateStrip.kt`.<br>**Aktiv session:** `WorkoutSessionScreen.kt`, `WorkoutSessionComponents.kt` (`EmptyStateLayout`, `BackupAgeLine`), `ExerciseGridCard.kt`, `WorkoutSetRowComponents.kt` (`UnifiedSetRow`, `SwipeAdjustCell`, `SetActionPill`), `PostSessionFlashScreen.kt`.<br>**Ark:** `QuickExercisePickerSheet.kt`, `CopyHistoryBottomSheet.kt`, `ExerciseNotesSheet.kt`, `PostWorkoutSurveySheet.kt`, `TemplatePickerBottomSheet` (i `WorkoutCalendarComponents.kt`).<br>**Data/Cache:** `WorkoutPageLoader.kt`, `WorkoutPageBuilders.kt`, `PageSupportCaches.kt`.<br>**Tests:** `FakeWorkoutPageLoader.kt` (ejer også `testWorkout`/`testSet`/`testExercise`/`testPage`-fixturer), `WorkoutSessionViewModelTest`, `WorkoutSessionPageTest`. |
| **Program** (Fane 2) | `Screen.ProgramList`<br>`Screen.ProgramOverview(programId)` (`-1L` = nyt program)<br>`ui/screens/training/program/` | `TrainingProgramListViewModel`<br>`ProgramBuilderViewModel` (`ProgramBuilderModel.kt`) | **Filer:** `TrainingProgramListScreen.kt`, `ProgramBuilderScreen.kt`, `ProgramBuilderDayHeader.kt`, `ProgramBuilderDayTabs.kt`, `ProgramBuilderExerciseCard.kt`, `ProgramBuilderGridAndSheets.kt`, `ProgramBuilderNumpad.kt`, `ProgramBuilderSheets.kt` (`ProgressionStrategySheet`, `ProgramPeriodizationSheet`), `ProgramBuilderAdvanceDialog.kt`, `CustomProgressionBottomSheet.kt`, `ProgressionUtils.kt` (deles med log).<br>**Tests:** `ProgramBuilderViewModelTest`, `TrainingProgramListViewModelTest`, `ProgressionPresetResolutionTest`. |
| **Volume Cockpit** (Overlay i Builder) | Fuldt overlay (`uiState.showVolumeCockpit`)<br>`ui/screens/training/volume/VolumeCockpitScreen.kt` | `VolumeCockpitViewModel` | **UI & Hosts:** `CycleStrip.kt`, `LedgerRowView.kt`, `RestDaysValue.kt`, `MuscleTargetEditorSheet.kt` (hostes også fra Log), `VolumeCockpitEditorHost.kt` (impl. af `ProgramBuilderViewModel`).<br>**Domain (`domain/volume/`):** `PlannedVolumeCalculator.kt`, `EffectiveWeeklyTarget.kt`, `RotationFactor.kt`, `VolumeTolerance.kt`, `VolumeChain.kt`, `CyclePlan.kt`, `VolumeLedger.kt`, `VolumeCockpitHost.kt`. |
| **Exercises** (Fane 3) | `Screen.ExerciseLibrary`<br>`Screen.EditExercise(exerciseId)` (`-1L` = ny)<br>`ui/screens/training/library/` | `ExerciseLibraryViewModel` (i `ExerciseLibraryViewmodel.kt`)<br>`EditExerciseViewModel` | **Filer:** `ExerciseLibraryScreen.kt`, `ExerciseLibraryList.kt`, `EditExerciseScreen.kt`, `BrandPickerBottomSheet.kt`. Returnerer valgte øvelser til Log via `savedStateHandle["selected_exercises"]`; e1RM via `AnalyticsRepository.getRawPrSetsForExercises` (#87a).<br>**Tests:** `ExerciseLibraryViewModelTest`, `EditExerciseViewModelTest`. |
| **Progress** (Fane 4) | `Screen.Analytics`<br>`ui/screens/analytics/ProgressScreen.kt` | `AnalyticsViewModel` | **UI & Ark:** `ProgressScreen.kt`, `AnalyticsHeaderAndKpiComponents.kt`, `ExerciseDetailSheet.kt`, `ExerciseDetail.kt`, `KeyLiftPickerSheet.kt`, `LogBodyweightSheet.kt`, `CustomDateRangeSheet.kt`, Vico-diagrammer.<br>**Domain:** `AnalyticsCalculator`, `PrCalculator`, `OneRmTrendCalculator`, `StrengthTrend`, `ReadinessAdvisor`, `ReadinessTrend`, `WellnessSignal`, `FormGapCalculator`, `RelativeStrength`, `WorkCapacityCalculator`, `TrainingFrequencyCalculator`, `SessionDurationCalculator`, `RpeAdherenceCalculator`, `ActualRepPrCalculator`, `AxisScale`, `HardSetConstants`. |
| **AI Coach** (Overflow / Progress) | `Screen.AiExport(programId = -1L)`<br>`ui/screens/training/ai/AiExportScreen.kt` | `AiExportViewModel` (`AiExportUiState.kt`, `AiExportDataLoader.kt`) | **UI & Ark:** `AiExportSections.kt`, `FullPromptSheet.kt`, `AiExportExercisePickerSheet.kt`, `MetricHelpSheet.kt`.<br>**Domain (`domain/ai/`):** `AiReportEngine.kt`, `ExportConfig.kt`, `AiReportInputs.kt`, `AiPatchDomain.kt`, `AiPatchParser.kt`, `AiPatchValidator.kt` (udgang via Clipboard/`Intent`, 0 API-kald). |
| **Settings & Backup** (Overflow) | `Screen.Settings`, `Screen.Backup`<br>`ui/screens/settings/SettingsScreen.kt`<br>`data/backup/BackupScreen.kt` | `SettingsViewModel`<br>`BackupViewModel` (`data/backup/BackupViewModel.kt`) | **Data:** `UserPreferencesRepository.kt` (DataStore), `BackupRepository.kt` (`BackupDao` + SAF JSON import/export + `listPreRestoreCopies()`/`importPreRestoreCopy()`), `ZeroIdNormalizer.kt`. |
| **Global Timer** (i Scaffold) | `nav/ScaffoldBars.kt` (`RestTimerBar`) | `ScaffoldTimerViewModel` | `domain/TimerManager.kt`, `services/WorkoutTimerService.kt` (2 notifikationskanaler: LOW nedtælling + HIGH `workout_timer_done_channel` #86f). |

---

## 3. Dependency Injection (`di/`)
Alle 5 Hilt-moduler er installeret i `SingletonComponent`; øvrige klasser (`TimerManager`, repositories, `DataSeeder`, `AiReportEngine`) bruger `@Inject constructor`.

| Modul | Leverer | Scope / Bemærkning |
|---|---|---|
| `di/DatabaseModule.kt` | `AppDatabase` (+ `ALL_MIGRATIONS`, `MuscleGroupTargetSeedCallback`), 6 DAO'er, `@Named("ironlog_json") Json` | `@Singleton`. **`BackupDao` er ikke i modulet** — hentes via `db.backupDao()` i `BackupRepository.kt:41`. |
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
- **Repositories (9 stk., `data/repository/` + `data/models/MuscleGroupTargetRepository.kt`):**

| Repository | DAO / Kilde | Primære forbrugere & Ansvar | Testklasse |
|---|---|---|---|
| `LoggingRepository` | `WorkoutDao`, `ProgramDao`, `ExerciseDao`, `AppDatabase` | `WorkoutSessionViewModel`, `ProgramBuilderViewModel`, `DefaultWorkoutPageLoader` (`db.withTransaction`: `copyFullWorkout`, `createSessionFromTemplate`, `completeWorkoutAndProgressTargets`) | `LoggingRepositoryTest` |
| `AnalyticsRepository` | `AnalyticsDao` | `AnalyticsViewModel`, `AiExportViewModel`, `WorkoutSessionViewModel`, `ExerciseLibraryViewModel` (`getActualPR`, `detectStagnation`, `getMuscleVolume`, `getRawPrSetsForExercises`) | `AnalyticsRepositoryTest` |
| `UserPreferencesRepository` | `DataStore<Preferences>` | 6 VM'er + `TimerManager` + `WorkoutTimerService` + `MainActivity` | `UserPreferencesRepositoryTest` |
| `ProgramRepository` | `ProgramDao`, `AppDatabase` | `ProgramBuilderViewModel`, `WorkoutSessionViewModel`, `DataSeeder` | `ProgramRepositoryTest` |
| `TrainingProgramRepository` | `ProgramDao` | `WorkoutSessionViewModel`, `ProgramBuilderViewModel`, `TrainingProgramListViewModel`, `AnalyticsViewModel`, `AiExportViewModel` | — |
| `ExerciseRepository` | `ExerciseDao` | `ExerciseLibraryViewModel`, `EditExerciseViewModel`, `DefaultWorkoutPageLoader`, `WorkoutSessionViewModel`, `ProgramBuilderViewModel` | — |
| `WorkoutRepository` | `WorkoutDao` | `AnalyticsViewModel`, `WorkoutSessionViewModel`, `DefaultWorkoutPageLoader` | — |
| `BackupRepository` | `BackupDao` (`db.backupDao()`), `Context`, `UserPreferencesRepository` | `BackupViewModel` (SAF import/export + pre-restore snapshots) | `BackupRepositoryTest`, `BackupExportIntegrityTest` |
| `MuscleGroupTargetRepository` | `MuscleGroupTargetDao` | `WorkoutSessionViewModel`, `AnalyticsViewModel`, `AiExportViewModel`, `ProgramBuilderViewModel`, `VolumeCockpitViewModel` (bor i `data/models/`) | `MuscleGroupTargetTest` |

- **Fælles UI (`ui/components/`, 27 filer) & Tema (`ui/theme/`):** `IndustrialSectionCard`, `GroupedCardItem`, `IronLogButtons`, `IronLogRows`, `IronLogTextField`, `IronLogSettingRow`, `IronLogBottomSheet`, `IronLogSheetHeader`, `IronLogConfirmDialog`, `IronLogOverflowMenu`, `IronLogScreenHeader`, `IronLogSnackbar`, `CustomNumpad`, `IndustrialStepper`, `IncrementSelector`, `FlowChipGroup`, `ChipColors`, `MetaBadges`, `ProgressionPresetTag`, `RestTimePresets`, `SetStatusShape`, `EmptyStates`, `Skeleton`, `FadeEdges`, `Formatters`, `LocalBottomBarPadding`. Det tidligere `MonoDigits` er slettet — tal bruger `tnum` og navngivne tokens i `Theme.kt` (`IronLogHeroValue`, `IronLogCellValue` osv.).

---

## 5. Faldgruber & Verifikationsporte
1. **Pakke ≠ mappe (3 steder — søg på symbol, ikke sti):** `data/backup/BackupScreen.kt` + `BackupViewModel.kt` → `package com.example.mymenuapp.ui.screens.backup`; `data/models/MuscleGroupTargetRepository.kt` → `package com.example.mymenuapp.data.repository`; `MyMenuApp/MyMenuApp.kt` → rodpakken `com.example.mymenuapp`.
2. **Pakkenavn vs. applicationId:** Koden ligger i `com.example.mymenuapp`, men `applicationId` er `com.example.ironlog` (`.redesign` i debug).
3. **Delt DAO mellem repositories:** `ProgramDao` deles af `ProgramRepository` og `TrainingProgramRepository`. `WorkoutDao` deles af `LoggingRepository` og `WorkoutRepository`. Tjek begge ved ændring af queries.
4. **DAO-projektioner er UI-modeller:** `ExerciseDao.ExerciseWithMeta` og `ProgramDao.ProgramSummary` bruges direkte i composables.
5. **Migrationer & skema:** Filnavn ≠ migrationsnavn: `Migration_39_40.kt:220` indeholder **både** `MIGRATION_39_40` og `MIGRATION_40_41` (ingen `Migration_40_41.kt`); `Migration_14_17.kt` samler 14→17; enkelte filer har mellemrum (`Migration 7 8.kt`). Ingen `fallbackToDestructiveMigration()` — fejl blokerer opstart. Skemaer i `app/schemas/` (8–25, 29–41).
6. **Filnavn med lille `m`:** `ExerciseLibraryViewmodel.kt` definerer `class ExerciseLibraryViewModel`.
7. **WorkoutPageLoader i UI-pakken:** `WorkoutPageLoader.kt` ligger i `ui/screens/training/log/`, men er et data-orkestreringslag.
8. **Tests & Porte (`app/build.gradle.kts`):** Alt kører på JVM (JUnit + MockK + Robolectric + Roborazzi; ingen `@HiltAndroidTest`, `isReturnDefaultValues = true`). Porte: `testDebugUnitTest` + `assembleDebug` + `verifyDesign` (`designRules` + `designRulesRatchetSelfTest` + `verifyRoborazziDebug` + `checkAgentRulesSync` + `checkDesignSync`) + `printTestCount`. Brug aldrig `./gradlew check` (AGP Lint crasher mod Kotlin 2.2.20).
