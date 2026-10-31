# Projektkort — IronLog

**Formål: at gå fra "jeg skal ændre X" til de 3–6 filer der faktisk er involveret, uden at læse
repoet igennem.** Beskriver arkitekturen som den **er**, ikke som den burde være. Anbefalinger og
observerede problemer ligger i [DATAFLOW-OG-RISICI.md](DATAFLOW-OG-RISICI.md).

Kortlagt 2026-08-21 mod `ux/fase-1` @ `043d89b`. **Opdateret 2026-10-17** (`main` @ `78d3ce8`).
Alle stier er relative til repo-roden.
Se [§ Vedligeholdelse](#vedligeholdelse) for hvad der forældes hurtigst.

---

## 0. Fakta målt, ikke skønnet

| | | Sådan er det målt |
|---|---|---|
| Gradle-moduler | **1** (`:app`) | `settings.gradle.kts` |
| Kotlin-filer | 284 (main 175 / test 107 / androidTest 2) | `find app/src -name '*.kt' \| wc -l` |
| Linjer i `main` | 48.292 | `find … -exec wc -l {} +` |
| Room-entiteter | 8 | `entities = [...]` i `AppDatabase.kt` |
| DAO'er | 7 | `abstract fun …Dao()` |
| Migrationer | 34 (i 30 filer) | `grep -o 'val MIGRATION_[0-9_]*'` — alle 34 er registreret i `ALL_MIGRATIONS` |
| Room-version | 41 | `AppDatabase.kt:60` |
| `@HiltViewModel` | 10 | `grep -rn '@HiltViewModel'` |
| Repositories | 9 | `data/repository/` + `MuscleGroupTargetRepository` |
| Interfaces i `main` | 11 = 7 DAO'er + `TimeSource` + `WorkoutPageLoader` + `VolumeCockpitHost` + `VolumeCockpitEditorHost` | `grep -rn '^interface '` |
| `@Binds` | **1** | `di/PageLoaderModule.kt` |
| Use cases / interactors | **0 filer** | `find -iname '*usecase*'` → tom |
| Roborazzi-goldens | 127 PNG (21 klasser) | `ls app/src/test/screenshots/` |
| `@Test`-annotationer | 1.200 kørende (port 3, 2026-10-25) + 9 (androidTest) | `grep -rh '^[[:space:]]*@Test'`. **Det kørte tal ejes af `docs/baseline.md`** (senest 1051 / 105 suites pr. 2026-10-17) og hentes med `./gradlew printTestCount` — brug ikke det statiske tal som facit |

---

## 1. Det faktiske flow

Der er **ingen use-case-lag**. Forretningslogikken ligger to steder: i `domain/`
(rene beregninger) og inde i repositories og ViewModels (transaktioner, orkestrering).

```
Composable (ui/screens/<feature>/)
   │  hiltViewModel()
   ▼
ViewModel (@HiltViewModel)  ──kalder──►  domain/-objekt (rent, uden Android)
   │
   ▼
Repository (data/repository/)            ← forretningsregler bor OGSÅ her
   │
   ▼
DAO (data/local/, interface)             ← mockes direkte med MockK
   │
   ▼
Room / AppDatabase   ·   DataStore (præferencer)   ·   SAF-fil (backup)
```

Undtagelsen der er værd at kende: **`WorkoutPageLoader`** er indskudt mellem
`WorkoutSessionViewModel` og tre repositories (`LoggingRepository`, `ExerciseRepository`, `WorkoutRepository`). Det er projektets eneste interface-baserede
sømlinje, og den findes så log-skærmen kan testes ([§ 6](#6-testlandskabet)).

---

## 2. Opslag pr. feature

Find sektionen for det du skal ændre, læs de 3–5 filer den nævner, lad resten ligge.

### LOG — det største flow (bundfane 2, `startDestination`)

| | |
|---|---|
| **Rute** | `Screen.WorkoutUnified` → `nav/TrainingProgramNavHost.kt:42` |
| **Skærm** | `ui/screens/training/log/WorkoutCalendarScreen.kt` (633 l.) — sideholder + ark; `WorkoutCalendarContent.kt` (indhold, numpad-overlay, jump-dialog); `WorkoutCalendarMessages.kt` (snackbar-tekster, `pickerWrite`) — delt i S0 `1fca5b0a` |
| **Indhold** | `WorkoutSessionScreen.kt:61` (kaldes fra `WorkoutCalendarContent.kt` (grep `WorkoutSessionScreen(`), kun ved `"ACTIVE"`) |
| **Komponenter** | `WorkoutSessionComponents.kt` (202 l. — `EmptyStateLayout`, `BackupAgeLine`), `PostSessionFlashScreen.kt` (914 l. — `PostSessionFlashScreen`), `ExerciseNotesSheet.kt` (337 l. — `ExerciseNotesSheet`), `PostWorkoutSurveySheet.kt` (390 l. — `PostWorkoutSurveyDialog`), `ExerciseGridCard.kt` (447 l. — `ExerciseGridCard`, `ExerciseSetCounterBadge`), `WorkoutSetRowComponents.kt` (536 l. — `UnifiedSetRow`, `SwipeAdjustCell`, `SetActionPill`), `WorkoutCalendarComponents.kt`, `DateStrip.kt` |
| **Ark** | `QuickExercisePickerSheet.kt`, `CopyHistoryBottomSheet.kt`, `MuscleTargetEditorSheet` (hostes her — filen bor i volume-pakken siden FUS-1), `TemplatePickerBottomSheet` (i `WorkoutCalendarComponents.kt:194`) |
| **ViewModel** | `WorkoutSessionViewModel.kt` (2.742 l., **15 injicerede afhængigheder**) |
| **Sideindlæsning** | `WorkoutPageLoader.kt` — `interface` + `DefaultWorkoutPageLoader`, bundet i `di/PageLoaderModule.kt` |
| **Byggere / caches** | `WorkoutPageBuilders.kt`, `PageSupportCaches.kt` (5 caches, delt mellem loader og VM) |
| **Repositories** | `LoggingRepository`, `WorkoutRepository`, `ExerciseRepository`, `ProgramRepository`, `TrainingProgramRepository`, `MuscleGroupTargetRepository`, `AnalyticsRepository`, `UserPreferencesRepository` |
| **Domain** | `ProgressionEngine`, `SetMetricsCalculator`, `AnalyticsCalculator`, `RotationCalculator`, `TimerManager`, `EffectiveWeeklyTarget` |
| **Tests** | `WorkoutSessionViewModelTest`, `WorkoutSessionPageTest`, `WorkoutSessionSemanticsTest`, `ComputeToggleMutationTest`, `DefaultWorkoutPageLoaderTest`, `WorkoutPageBuildersTest`, `PageSupportCachesTest`, `CopyHistoryGroupingTest`, `DayTypeLabelTest`, `QuickExercisePickerSheetTest`, `TemplatePickerBottomSheetTest`, `MuscleTargetEditorSheetTest`, `SegmentedGridRowTest`, `BackupAgeTest` — alle under `app/src/test/java/…/ui/screens/training/log/` (+ `screenshots/`: `WorkoutCalendarScreenshotTest`, `WorkoutSessionScreenshotTest`, `PostSessionFlashScreenshotTest`, `PostWorkoutSurveyScreenshotTest`, `BackupAgeLineScreenshotTest`) |
| **Testdouble** | `FakeWorkoutPageLoader.kt` — **plus fixturerne** `testWorkout/testSet/testExercise/testPage` i samme fil. Byg ikke dine egne |

### VOLUME COCKPIT (i Program Builder, 2026-08-23; fusioneret 2026-08-24)

| | |
|---|---|
| **Rute** | Ingen egen — fuldskærms-overlay fra builderen (`uiState.showVolumeCockpit`). Feature-flaget `volumeCockpitEnabled` er slettet (FUS-9a) — cockpittet åbnes altid |
| **Skærm** | `ui/screens/training/volume/VolumeCockpitScreen.kt` (970 l. + `CycleStrip.kt`, `LedgerRowView.kt`, `RestDaysValue.kt`, `MuscleTargetEditorSheet.kt` — flyttet hertil FUS-1 og hostet af skærmen; `BaselinesFold.kt` og `RestDaysSheet.kt` slettet FUS-9b / FUS-2) |
| **ViewModel** | `VolumeCockpitViewModel` (`@HiltViewModel`, SavedStateHandle-persisted view-state: uge/mode/expanded — fold/surface/frozen slettet FUS-9b) |
| **Hosts** | `domain/volume/VolumeCockpitHost` (læsning: `programInputs: Flow<ProgramVolumeInputs>`) + `ui/.../volume/VolumeCockpitEditorHost` (valgfri builder-evner: rest days, baselines/targets, uge — `setProgramWeekIndex`, `updateSlotSets` m.fl.) — implementeret af `ProgramBuilderViewModel` |
| **Domain** | `domain/volume/` (8 filer): `PlannedVolumeCalculator` (ledger + Gate2Port), `EffectiveWeeklyTarget` (target-funktionen, D1-delegation), `RotationFactor`, `VolumeTolerance` (band), `VolumeChain` (+fabrik), `CyclePlan`, `VolumeLedger` (inputs), `VolumeCockpitHost` |
| **Arket** | `PlannedVolumeSheet` er slettet (FUS-9a) — cockpittet er den eneste volumenflade; `buildVolumeSummary` i `ProgramBuilderScreen.kt` (omdøbt FUS-10) leverer Volume-rækkens værdi |
| **Tests** | `domain/volume/`: `VolumeToleranceTest`, `RotationFactorTest`, `VolumeChainTest`, `PlannedVolumeCalculatorTest`, `CyclePlanTest`, `EffectiveTargetRotationHarmonizationTest`; `ui/.../volume/`: `VolumeCockpitViewModelTest`, `VolumeCockpitUiStateTest`, `VolumeCockpitSupplierSheetTest`, `VolumeCockpitGroupTest`, `RestDaysStepperTest`, `RestDaysValueLabelTest`, `VolumeStatusLabelTest`, `VolumeDeltaLineTest`, `CycleStripLabelMappingTest`, `CycleStripProportionTest`; `program/create/`: `VolumeSummaryTest`, `VolumeLedgerGoldennessTest`; `screenshots/`: `VolumeCockpit*ScreenshotTest`; `data/models/MuscleGroupTargetTest` (+T8) |

### PROGRAMS (bundfane 3)

| | |
|---|---|
| **Liste** | `Screen.ProgramList` → `TrainingProgramListScreen.kt` (629 l.) → `TrainingProgramListViewModel` → `TrainingProgramRepository` → `ProgramDao` |
| **Builder** | `Screen.ProgramOverview(programId)` → `ProgramBuilderScreen.kt` (1.092 l.) + `ProgramBuilderDayHeader.kt` (227 l. — `DayHeader`) + `ProgramBuilderGridAndSheets.kt` (714 l. — `ExerciseGridRow`, `GridCell`, `BackoffSetsInfoDialog`) + `ProgramBuilderSheets.kt` (487 l. — `ProgressionStrategySheet`, `ProgramPeriodizationSheet`) → `ProgramBuilderViewModel.kt` (1.169 l.) |
| **`programId = -1L`** | betyder "nyt program" — `NavHost` kalder `resetForNewProgram()`, ellers `loadProgram(id)` (`TrainingProgramNavHost.kt:88-93`) |
| **Progression** | `ProgressionUtils.kt` — `resolveProgressionPreset`, `createBlockDefaultJsonForWeek`, `createHitStandardJson`, `createStraightSetsJson`. **Bruges også fra log-pakken** |
| **Ark** | `CustomProgressionBottomSheet.kt` (418 l.), `ProgramPeriodizationSheet` (i `ProgramBuilderSheets.kt`); `MuscleTargetEditorSheet` hostes ikke længere her — den bor i cockpittet (FUS-3/WP7) |
| **Tests** | `ProgramBuilderViewModelTest`, `ProgramBuilderSemanticsTest`, `TrainingProgramListViewModelTest`, `VolumeSummaryTest`, `VolumeLedgerGoldennessTest`, `ProgressionPresetResolutionTest`, `ProgramRepositoryTest`, `ProgramBuilderScreenshotTest`, `ProgramListScreenshotTest` |

### ANALYTICS (bundfane 1)

| | |
|---|---|
| **Skærm** | `AnalyticsScreen.kt` (2.372 l.) + `AnalyticsHeaderAndKpiComponents.kt` + `LogBodyweightSheet.kt` + `KeyLiftPickerSheet.kt` |
| **ViewModel** | `AnalyticsViewModel.kt` (1.243 l., 8 afhængigheder) — dækket af `AnalyticsViewModelTest` (`BlockOutcomeLoader` fjernet i `f8dfec5`) |
| **Domain** | `AnalyticsCalculator`, `PrCalculator`, `OneRmTrendCalculator`, `StrengthTrend`, `ReadinessAdvisor`, `ReadinessTrend`, `WellnessSignal`, `FormGapCalculator`, `RelativeStrength`, `WorkCapacityCalculator`, `TrainingFrequencyCalculator`, `SessionDurationCalculator`, `RpeAdherenceCalculator`, `ActualRepPrCalculator`, `BlockOutcome` (kun `NBSP`), `AxisScale`, `HardSetConstants` |
| **Data** | `AnalyticsRepository` (920 l.) → `AnalyticsDao` (780 l., næsten kun `@Query` med projektioner) |
| **Diagrammer** | Vico (`com.patrykandpatrick.vico:compose-m3:2.1.3`) |
| **Tests** | Domain-testene ovenfor + `AnalyticsViewModelTest`, `AnalyticsAccessibilityTest`, `OverallCardTest`, `AnalyticsRepositoryTest` + Roborazzi-klasser (`AnalyticsScreenScreenshotTest`, `OverallCardScreenshotTest`, `RelativeStrengthCardScreenshotTest`, `ReadinessLegendScreenshotTest`, `LargeFontWrapScreenshotTest`) |

### AI-EKSPORT (fra Analytics og Settings — **ikke** en fane)

| | |
|---|---|
| **Rute** | `Screen.AiExport(programId)` — kaldes altid med `-1L` fra begge kaldssteder |
| **Skærm/VM** | `AiExportScreen.kt` (1.193 l.) + `FullPromptSheet.kt` + `CustomDateRangeSheet.kt` + `AiExportExercisePickerSheet.kt` + `MetricHelpSheet.kt` → `AiExportViewModel.kt` (987 l., **11 afhængigheder**) |
| **Prompt** | `domain/ai/AiReportEngine.kt` (988 l.) + `ExportConfig.kt` + `AiReportInputs.kt` |
| **Retur-vej** | Modellens svar indsættes som tekst → `domain/ai/AiPatchParser` → `AiPatchValidator` → `ValidatedAiPatch` |
| **Udgang** | Clipboard + `Intent` (`ExportEvent.CopyAndOpenChatGpt` / `…Gemini` / `SharePrompt`) — **appen kalder ingen AI-API** |
| **Tests** | `AiExportViewModelTest`, `AiReportEngineTest`, `AiPatchParserTest`, `AiPatchValidatorTest`, `AiCoachStudioScreenshotTest` |

### LIBRARY (bundfane 4)

`ExerciseLibraryScreen.kt` (595 l.; utdraget: `ExerciseLibraryList.kt` liste + rækker, `BrandPickerBottomSheet.kt`) → `ExerciseLibraryViewModel` → `ExerciseRepository` → `ExerciseDao`; e1RM-mærket via `AnalyticsRepository.getRawPrSetsForExercises` (samme regel som Progress' key lifts, #87a).
Redigering: `Screen.EditExercise(exerciseId)`, `-1L` = ny. `EditExerciseScreen` (702 l.) → `EditExerciseViewModel`.
Udvælgelse tilbage til LOG går gennem `savedStateHandle["selected_exercises"]`, ikke gennem en delt VM.
Tests: `ExerciseLibraryViewModelTest`, `ExerciseLibrarySemanticsTest`, `EditExerciseViewModelTest`, `ExerciseDisplayNameTest`, `RecencyBucketTest`, `LastPerformanceLabelTest`, `ExerciseLibraryScreenshotTest`, `EditExerciseScreenshotTest`.

### SETTINGS (bundfane 5) og BACKUP

`SettingsScreen.kt` → `SettingsViewModel` → `UserPreferencesRepository` → DataStore. Testet i `SettingsViewModelTest` og `SettingsScreenshotTest`.
Backup: `Screen.Backup` → `BackupScreen`/`BackupViewModel` → `BackupRepository` → `BackupDao` + SAF-URI. Pre-restore-kopier listes og gendannes via `listPreRestoreCopies()`/`importPreRestoreCopy()` (samme validering som fil-import).
⚠️ **De to backup-UI-filer ligger i `data/backup/` men erklærer pakken `ui.screens.backup`** — søg på pakkenavn, ikke på mappe.
Tests: `BackupViewModelTest`, `BackupRepositoryTest`, `BackupExportIntegrityTest`, `BackupFileNameTest`, `ZeroIdNormalizerTest`, `UserPreferencesRepositoryTest`, `SettingsViewModelTest`, `SettingsScreenshotTest`.

---

## 3. Dependency Injection — hele billedet

**Hilt/Dagger med KSP. Alt ligger i `SingletonComponent`. Fem moduler.**

| Modul | Leverer | Scope |
|---|---|---|
| `di/DatabaseModule.kt` | `AppDatabase` (+ `ALL_MIGRATIONS`, `MuscleGroupTargetSeedCallback`), 6 DAO'er, `@Named("ironlog_json") Json` | `@Singleton` |
| `di/DispatcherModule.kt` | `@Named("io_dispatcher"/"default_dispatcher"/"main_dispatcher") CoroutineDispatcher` | **uscoped** |
| `di/DataStoreModule.kt` | `DataStore<Preferences>` fra `Context.dataStore` | `@Singleton` |
| `di/TimeSourceModule.kt` | `TimeSource` (anonymt objekt over `SystemClock`/`System`) | `@Singleton` |
| `di/PageLoaderModule.kt` | `@Binds WorkoutPageLoader → DefaultWorkoutPageLoader` | **bevidst uscoped** (kommentaren i filen forklarer hvorfor) |

**Alt andet kommer fra `@Inject constructor`.** Der er ingen manuelle providers for repositories,
`TimerManager`, `DataSeeder` eller `AiReportEngine`.

**`BackupDao` er ikke i modulet** — `BackupRepository` henter den med `db.backupDao()` (`BackupRepository.kt:41`).

Entry points: `@HiltAndroidApp MyMenuApp` · `@AndroidEntryPoint MainActivity` · `@AndroidEntryPoint WorkoutTimerService`.

**Konkret kæde, hele vejen ned:**

```
WorkoutCalendarScreen
  → hiltViewModel<WorkoutSessionViewModel>()          nav/TrainingProgramNavHost.kt:43
     → WorkoutPageLoader        (@Binds → DefaultWorkoutPageLoader)
        → LoggingRepository     (@Inject constructor)
           → WorkoutDao / ProgramDao / ExerciseDao / AppDatabase   (DatabaseModule)
        → ExerciseRepository → ExerciseDao
        → WorkoutRepository  → WorkoutDao
        → @Named("ironlog_json") Json                  (DatabaseModule)
     → TimerManager → UserPreferencesRepository → DataStore<Preferences>  (DataStoreModule)
                    → TimeSource                       (TimeSourceModule)
     → 6 øvrige repositories + 3 dispatchers + @ApplicationContext
```

**Vil du bytte en implementation ud:** der er kun ét sted i projektet hvor et interface bindes
(`PageLoaderModule`). Alle andre afhængigheder er konkrete klasser, så substitution sker i
konstruktøren i testen — ikke via DI.

---

## 4. Data-laget

### Repositories

| Repository | DAO/kilde | Bruges af | Test |
|---|---|---|---|
| `LoggingRepository` (694 l.) | `WorkoutDao`, `ProgramDao`, `ExerciseDao`, `AppDatabase` | `WorkoutSessionViewModel`, `ProgramBuilderViewModel`, `DefaultWorkoutPageLoader` | `LoggingRepositoryTest` |
| `AnalyticsRepository` (920 l.) | `AnalyticsDao` | `AnalyticsViewModel`, `AiExportViewModel`, `WorkoutSessionViewModel` | `AnalyticsRepositoryTest` |
| `UserPreferencesRepository` (310 l.) | `DataStore<Preferences>` | 6 VM'er + `TimerManager` + `WorkoutTimerService` + `MainActivity` | `UserPreferencesRepositoryTest` |
| `ProgramRepository` | `ProgramDao`, `AppDatabase` | `ProgramBuilderViewModel`, `WorkoutSessionViewModel`, `DataSeeder` | `ProgramRepositoryTest` |
| `TrainingProgramRepository` | `ProgramDao` | 4 VM'er (`WorkoutSessionViewModel`, `ProgramBuilderViewModel`, `TrainingProgramListViewModel`, `AnalyticsViewModel`, `AiExportViewModel`) | ingen |
| `ExerciseRepository` | `ExerciseDao` | 5 forbrugere | ingen |
| `WorkoutRepository` | `WorkoutDao` | `AnalyticsViewModel`, `WorkoutSessionViewModel`, `DefaultWorkoutPageLoader` | ingen |
| `BackupRepository` | `BackupDao` (lazy), `Context`, `UserPreferencesRepository` | `BackupViewModel` | `BackupRepositoryTest`, `BackupExportIntegrityTest` |
| `MuscleGroupTargetRepository` ⚠️ ligger i `data/models/` | `MuscleGroupTargetDao` | `WorkoutSessionViewModel`, `AnalyticsViewModel`, `AiExportViewModel`, `ProgramBuilderViewModel`, `VolumeCockpitViewModel` | ingen (modellen dækkes af `MuscleGroupTargetTest`) |

**To repositories deler `ProgramDao`** (`ProgramRepository` + `TrainingProgramRepository`) og
**to deler `WorkoutDao`** (`LoggingRepository` + `WorkoutRepository`). Skal du ændre en
program- eller workout-forespørgsel: tjek begge.

Repositories er **ikke** tynde CRUD-lag. Ægte logik bor bl.a. i
`LoggingRepository.copyFullWorkout` / `createSessionFromTemplate` / `completeWorkoutAndProgressTargets`
(alle `db.withTransaction`) og `AnalyticsRepository.getActualPR` / `detectStagnation` / `getMuscleVolume`.

### Room

**Entiteter** (`data/models/`) — 8, alle `@Serializable` (bruges direkte som backup-DTO'er):

```
ProgramTemplate ──1:n──► WorkoutDayTemplate ──1:n──► ExerciseSlot      (skabelonen)
PlannedWorkout  ──1:n──► PlannedExercise    ──1:n──► SetInput          (det loggede, CASCADE)
Exercise            (øvelseskatalog, blødt slettet via isDeleted)
MuscleGroupTarget   (PK = muskelgruppens navn)
```

`ExerciseSlot` (planlagt) og `PlannedExercise` (udført) er **to forskellige tabeller** med
overlappende felter — `targetSets/targetReps/targetWeight/progressionStrategyJson/progression_preset`.
En session materialiserer slots til planned exercises.

**`progressionStrategyJson`** er en `String?`-kolonne på begge. Den afkodes med
`@Named("ironlog_json") Json` til `ProgressionStrategy` (sealed interface, `@SerialName("RpeAuto")`).
`encodeDefaults = true` og ingen `classDiscriminator`-override — nøglen er `"type"`.

**Konvertere:** `data/local/Converters.kt` — `LocalDate`↔`String`, `Instant`↔`Long`,
`List<MuscleGroup>`↔kommasepareret, `List<String>`↔`||`-separeret, `EquipmentType`↔navn,
plus `ImmutableList`-varianter af de samme.

**Migrationer:** 34 stk. i `data/local/migrations/`, alle registreret i `AppDatabase.ALL_MIGRATIONS`.
Bemærk: **filnavn ≠ migrationsnavn.** `Migration_14_17.kt` indeholder 14→15, 15→16 og 16→17;
`Migration_39_40.kt` indeholder **både** `MIGRATION_39_40` og `MIGRATION_40_41` (linje 220).
Der findes ingen `Migration_40_41.kt` — led ikke efter den. Nogle filer har mellemrum i navnet
(`Migration 7 8.kt`).

Eksporterede skemaer: `app/schemas/…AppDatabase/` — 8–25 og 29–41 (26–28 mangler; eksport var slået fra).

⚠️ **Ingen `fallbackToDestructiveMigration()`.** En knækket migration wiper ikke data — den
forhindrer appen i at starte. `MigrationTest` er den eneste beskyttelse, og den er
**instrumenteret** (`connectedAndroidTest` er forbudt i dette projekt), altså kompileret men ikke kørt.

---

## 5. Øvrige lag

**`domain/` (36 filer inkl. `domain/ai/` og `domain/volume/`, heraf 25 i rodpakken) — rent, ingen Android-import undtagen `TimerManager`.**
Overvejende `object` med rene funktioner: `ProgressionEngine`, `AnalyticsCalculator`, `PrCalculator`,
`OneRMCalculator`, `SetMetricsCalculator`, `RotationCalculator`, `ReadinessAdvisor`, `ReadinessTrend`, `WellnessSignal`,
`FormGapCalculator`, `RelativeStrength`, `StrengthTrend`, `BlockOutcome` (kun `NBSP`), `WorkCapacityCalculator`, `TrainingFrequencyCalculator`,
`SessionDurationCalculator`, `RpeAdherenceCalculator`, `ActualRepPrCalculator`, `OneRmTrendCalculator`,
`AxisScale`, `HardSetConstants`, samt `domain/ai/` (`AiPatchDomain`, `AiPatchParser`, `AiPatchValidator`) og `domain/volume/` (8 filer).
Undtagelser: `TimerManager` (klasse med egen `CoroutineScope`, `@Inject`), `TimeSource` (interface),
`ProgressionStrategy` (sealed interface), `BlockType`/`WeekConfig` (periodiseringsregler).

**`nav/`** — `Screen.kt` (typesikre `@Serializable` ruter), `BottomNavDestination.kt` (5 faner:
ANALYTICS · LOG · PROGRAMS · LIBRARY · SETTINGS), `TrainingProgramNavHost.kt` (9 destinationer),
`IronLogScaffold.kt` (468 l. — top-bar, Haze-glasbundlinje; NavHost får kun top-padding undtagen på Log) + `ScaffoldBars.kt` (194 l. — `RestTimerBar`, `FinishWorkoutBar`).
**`IronLogScaffold` henter `WorkoutSessionViewModel` fra log-ruten via
`hiltViewModel<…>(it)` (linje 102–103)** — samme instans som skærmen, med vilje.

**`services/WorkoutTimerService.kt`** — foreground service (`specialUse`), injicerer `TimerManager`
og `UserPreferencesRepository`. Styres via `Intent`-actions fra `WorkoutSessionViewModel` (næste sæt som extras). To kanaler: nedtælling (LOW) og "Rest over" (`workout_timer_done_channel`, HIGH, eget notifikations-id; #86f).
Eneste baggrundsarbejde i appen — **ingen WorkManager, ingen netværk.**

**`ui/components/` (23 filer)** — designsystemet: `IronLogButtons`, `IronLogRows` (462 l.), `GroupedCardItem` (grupperet kort-række, Library + Programs),
`IronLogTextField`, `IronLogSettingRow`, `IronLogSheetHeader`, `IronLogConfirmDialog`,
`IndustrialStepper`, `IndustrialSectionCard`, `CompactIndustrialTopBar`, `CustomNumpad` (387 l.),
`ChipColors`, `FlowChipGroup`, `MetaBadges`, `Skeleton`, `EmptyStates`, `FadeEdges`,
`IronLogOverflowMenu` (⋮-menu: 16dp, løftet flade i mørkt, MenuBorder i lyst, målnavn-overskrift), `IronLogBottomSheet` (321 l.; sheet-skal, header/footer, `IronLogSelectableRow`/søg/chips), `MonoDigits` (mono kun på cifre; Program + Volume), `IncrementSelector`, `Formatters`, `LocalBottomBarPadding` (bundbarens højde; skærme under glasbaren lægger den til bund-contentPadding).

**`ui/theme/Theme.kt` (917 l.)** — eneste sted farver og typeskala må defineres. Håndhævet
maskinelt af `gradle/design-rules.gradle.kts` (regler `K13-fontsize`, `K-color-literal`, TouchRole, `checkDesignSync`),
kørt via `./gradlew verifyDesign`. Undertrykkelse: `design-rules:allow <RULE-ID> — <grund>`.

**`data/seed/`** — `DataSeeder` kaldes fra `MyMenuApp.onCreate()` på `Dispatchers.IO` og seeder kun
tomme tabeller. `MuscleGroupTargetSeedCallback` seeder mål ved `onCreate` af databasen
(kun ved friske installationer).

---

## 6. Testlandskabet

**Alt kører på JVM.** `androidTest` består af `MigrationTest` og et tomt template-eksempel.

| Type | Hvor | Værktøj |
|---|---|---|
| Domain-tests (29 klasser) | `test/…/domain/` | ren JUnit, ingen mocks |
| Repository-tests (6) | `test/…/data/repository/` | MockK mod DAO-interfaces |
| ViewModel-tests (10) | ved siden af VM'en | MockK `relaxed = true` + `MainDispatcherRule` |
| Compose-UI-tests | `test/…/ui/screens/` | Robolectric + `createComposeRule` |
| Screenshot-goldens (127 PNG i 21 klasser) | `test/…/screenshots/` + `test/screenshots/` | Robolectric + Roborazzi |
| Migration (9 tests) | `androidTest/…/MigrationTest.kt` | `MigrationTestHelper` — **kompileres, køres ikke** |

**Testdoubles:** kun **én** håndskrevet fake — `FakeWorkoutPageLoader.kt`, som også ejer
side-fixturerne. Alt andet er MockK. **Ingen test-DI** — ingen `@TestInstallIn`, ingen
`HiltAndroidTest`. ViewModels konstrueres direkte med positionelle argumenter, så en
konstruktørændring brækker testfilen (det er ikke en fejl — det er sømlinjen).

**`MuscleGroupTargetSeedTest`** bygger databasen gennem `DatabaseModule.provideAppDatabase(context)`
under Robolectric — den eneste test der rører den rigtige DI-provider.

`isReturnDefaultValues = true` i `app/build.gradle.kts`: ikke-mockede Android-kald returnerer
0/null/false i stedet for at kaste. Nødvendigt fordi sæt-logning konstruerer en `Intent` —
og prisen er at en test kan bestå uden at bevise noget om ægte framework-adfærd.

**Uden direkte testklasse:** `ExerciseRepository`, `TrainingProgramRepository`, `WorkoutRepository`, `MuscleGroupTargetRepository` (samtlige 10 `@HiltViewModel` har nu egen testklasse).

---

## 7. Gradle

Ét modul. Ingen versionskatalog-overraskelser ud over at nogle afhængigheder står som strenge
frem for `libs.*` (Room, DataStore, Vico, reorderable, hilt-navigation-compose).

**Plugins:** AGP · Kotlin Android · Compose Compiler · Hilt · KSP · kotlinx-serialization · Roborazzi.

**Egne tasks (begge i `app/build.gradle.kts`):**

- **`verifyDesign`** = `designRules` + `designRulesRatchetSelfTest` + `verifyRoborazziDebug` +
  `checkAgentRulesSync` + `checkDesignSync` (`app/build.gradle.kts:138-148`). Den eneste task der
  faktisk **sammenligner** goldens — `testDebugUnitTest` kører screenshot-testene, men
  `captureRoboImage` er en no-op uden en Roborazzi-task i grafen, så en forældet golden består.
- **`printTestCount`** — parser `app/build/test-results/`. Bevidst uden `dependsOn`; udskriver
  resultaternes alder. Under ~50 suites betyder det at sidste kørsel var filtreret.

**Portene efter enhver produktionsændring:** `testDebugUnitTest` + `assembleDebug` + `verifyDesign`.

`check` er ubrugelig her — den trækker AGP's Lint ind, som crasher på AGP 8.7.3 mod Kotlin 2.2.20.

**Bemærk:** `libs.firebase.ai` er fjernet 2026-10-29 (ejerbeslutning); `grep -rin firebase app/src/` giver
**nul** træffere. Se risici.

---

## 8. Faldgruber der koster tid

1. **Pakke ≠ mappe** tre steder: `data/backup/BackupScreen.kt` + `BackupViewModel.kt` →
   `ui.screens.backup`; `data/models/MuscleGroupTargetRepository.kt` → `data.repository`;
   `MyMenuApp/MyMenuApp.kt` → rodpakken. **Søg på symbol, ikke på sti.**
2. **`MIGRATION_40_41` har ingen egen fil** — den bor i `Migration_39_40.kt:220`.
3. **Pakkenavn er `com.example.mymenuapp`, applicationId er `com.example.ironlog`.** Bevidst.
4. **DAO-projektioner er UI-modeller**: `ExerciseDao.ExerciseWithMeta` og `ProgramDao.ProgramSummary`
   bruges direkte i composables. Ændrer du projektionen, ændrer du UI'et.
5. **`WorkoutPageLoader` ligger i UI-pakken**, men er et data-orkestreringslag.
6. Filnavnet er `ExerciseLibraryViewmodel.kt` (lille m) — klassen hedder `ExerciseLibraryViewModel`.

---

## 9. Struktur (mapper og kode; Orkestratoren ejer, `AGENTS.md` §1)

**Mapper:** repo-roden har kun build-filer og `AGENTS.md`/`DESIGN.md`/`PRODUCT.md`; scripts ligger i `tools/`. `docs/<skærm>/` har kun hovedbøgerne (`owner_decisions`, `implementation_log`, `qa-report`, `review-evidence`) + undermapperne `handoffs/`, `screenshots/`, `dumps/` — ingen løse billeder eller XML. Tværgående komponent-handoffs: `docs/komponenter/handoffs/`. Én mappe pr. skærm (genbrug eksisterende navn). Udtrukne Compose-filer ligger i skærmens egen pakke; fælles komponenter i `ui/components/`.

**Kode:** mappe = `package` (ingen afvigelser); filnavn = `PascalCase.kt` uden mellemrum; `data/` har ingen Compose/ViewModels, `domain/` ingen Android-/Compose-imports (motorer som `AiReportEngine` hører i `domain/`), `ui/screens/<skærm>/` har skærmen, dens ViewModel og udtrukne sektioner, `ui/components/` kun komponenter brugt af ≥ 2 skærme. Orkestratoren tjekker strukturen ved hver fletning og retter afvigelser som ren flyt-commit.

## Vedligeholdelse

Kortet er kun værd noget, hvis det ikke lyver. Rangeret efter hvad der forældes først.

**Kan verificeres maskinelt på under et minut** — kør disse fra repo-roden, når du er i tvivl:

```bash
grep -rn '@HiltViewModel' app/src/main --include=*.kt          # ViewModel-listen
grep -rn '@Inject constructor' -A 12 app/src/main --include=*.kt   # hele DI-grafen
grep -rn 'hiltViewModel()' app/src/main --include=*.kt          # skærm → VM
grep -rn '@Binds\|@Provides' app/src/main/java/com/example/mymenuapp/di/
grep -o 'val MIGRATION_[0-9_]*' -r app/src/main/.../migrations/ | sort -u | wc -l
find app/src/main -name '*.kt' -exec wc -l {} + | sort -rn | head -20   # hotspots
./gradlew printTestCount                                        # testtallet, aldrig gættet
```

**Kræver et menneske** — det er derfor det står skrevet ned: hvorfor `WorkoutPageLoader` er
den eneste sømlinje; hvorfor to repositories deler `ProgramDao`; hvad `progressionStrategyJson`
betyder; hvilke risici der er kendte og accepterede.

**Opdatér kortet når** — en ny `@HiltViewModel` eller `@Provides` lander · en Room-version
bumpes · en fil krydser ~1.000 linjer · et repository får en ny forbruger · et Gradle-modul
tilføjes. **Ikke** ved almindelige UI-ændringer.

Tallene i [§ 0](#0-fakta-målt-ikke-skønnet) er øjebliksbilleder pr. 2026-10-17. Uenighed mellem
kortet og koden: **koden vinder** — og ret så kortet i samme commit, jf. `CLAUDE.md`'s
"luk hovedbogen i samme commit som rettelsen".
