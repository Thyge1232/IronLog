# Projektkort — IronLog

**Formål: Gå fra opgave/feature til de 3–6 relevante filer uden at scanne hele repoet.**
Beskriver arkitekturen som koden rent faktisk er implementeret i `app/src/main/`.
Regler og roller: [AGENTS.md](../../AGENTS.md). Workflow og dokumenter: [WORKFLOW.md](WORKFLOW.md).
Design, tokens og typografi: [DESIGN.md](../../DESIGN.md). Målt testtal og regression: [baseline.md](../baseline.md).

---

## 1. Nøgletal & Rammer
- **Moduler:** 1 modul (`:app`), single-activity (`MainActivity`).
- **Data & Room:** Room v41, 8 entiteter (`data/models/`), 7 DAO'er (`data/local/`), 34 migrationer i `AppDatabase.ALL_MIGRATIONS`.
- **DI & Scopes:** Hilt i `SingletonComponent`. Eneste interface-baserede sømlinje / `@Binds` er `WorkoutPageLoader → DefaultWorkoutPageLoader` (`di/PageLoaderModule.kt`).
- **ViewModels:** 11 `@HiltViewModel` (se tabel nedenfor; alle har tilhørende testklasse).
- **Offline-first:** 0 netværkskald, 0 eksterne API'er. Eneste baggrundsarbejde er foreground service `WorkoutTimerService.kt`.

---

## 2. Navigation & Skærmkort
Appens navigation styres af `TrainingProgramNavHost.kt` og `IronLogScaffold.kt`.
- **4 faner (Today · Program · Exercises · Progress); Settings/AI Coach/Backup åbnes fra top-barens overflow-menu (#24)** (`BottomNavDestination.kt`).

| Feature / Fane | Rute / Skærm | ViewModel | Nøglefiler & Komponenter |
|---|---|---|---|
| **Today / Log** (Fane 1) | `Screen.WorkoutUnified`<br>`WorkoutCalendarScreen.kt` | `WorkoutSessionViewModel` | Kalender-komponenterne ligger i `WorkoutCalendarScreen.kt`, `WorkoutCalendarComponents.kt` og `WorkoutCalendarDaySheet.kt` (samt `WorkoutCalendarContent.kt`, `WorkoutSessionScreen.kt`, `WorkoutSetRowComponents.kt`, `DateStrip.kt`, `WorkoutPageLoader.kt`) |
| **Program** (Fane 2) | `Screen.ProgramList`<br>`TrainingProgramListScreen.kt`<br>`ProgramBuilderScreen.kt` | `TrainingProgramListViewModel`<br>`ProgramBuilderViewModel` | `ProgramBuilderGridAndSheets.kt`, `ProgramBuilderSheets.kt`, `ProgramBuilderDayHeader.kt`, `ProgressionUtils.kt` |
| **Volume Cockpit** (Overlay i Program) | Fuldt overlay i Builder (`uiState.showVolumeCockpit`) | `VolumeCockpitViewModel` | `VolumeCockpitScreen.kt`, `LedgerRowView.kt`, `CycleStrip.kt`, `domain/volume/PlannedVolumeCalculator.kt`, `domain/volume/VolumeCockpitHost.kt` |
| **Exercises** (Fane 3) | `Screen.ExerciseLibrary`<br>`ExerciseLibraryScreen.kt` | `ExerciseLibraryViewModel`<br>`EditExerciseViewModel` | `ExerciseLibraryList.kt`, `EditExerciseScreen.kt`, `BrandPickerBottomSheet.kt` |
| **Progress** (Fane 4) | `Screen.Analytics`<br>`ProgressScreen.kt` | `AnalyticsViewModel` | Under `ui/screens/analytics/`: `ProgressScreen.kt`, `AnalyticsHeaderAndKpiComponents.kt`, `LogBodyweightSheet.kt`, `KeyLiftPickerSheet.kt`, `ExerciseDetailSheet.kt`, Vico diagrammer |
| **AI Coach** (fra overflow/progress) | `Screen.AiExport`<br>`AiExportScreen.kt` | `AiExportViewModel` | `AiExportSections.kt`, `FullPromptSheet.kt`, `domain/ai/AiReportEngine.kt`, `domain/ai/AiPatchParser.kt` (0 API-kald, prompt/patch-workflow) |
| **Settings & Backup** (fra overflow) | `Screen.Settings`, `Screen.Backup`<br>`SettingsScreen.kt`, `BackupScreen.kt` | `SettingsViewModel`<br>`BackupViewModel` | `BackupRepository.kt` (SAF import/export + pre-restore snapshots). UI-filer ligger i `data/backup/` men erklærer pakke `ui.screens.backup` |
| **Global Timer** (i scaffold) | `ScaffoldBars.kt` (`RestTimerBar`) | `ScaffoldTimerViewModel` | `TimerManager.kt`, `WorkoutTimerService.kt` |

---

## 3. Arkitektur & Dataflow

```
Composable (ui/screens/<feature>/)
   │  hiltViewModel()
   ▼
ViewModel (@HiltViewModel)  ──kalder──►  domain/ (rene beregninger, ingen Android-afhængigheder)
   │
   ▼
Repository (data/repository/)            ← Forretningsregler og DB-transaktioner
   │
   ▼
DAO (data/local/, interface)             ← Mockes direkte i MockK
   │
   ▼
Room SQLite / DataStore (præferencer) / SAF JSON (backup)
```

- **Domain (`domain/`):** Rene beregninger uden Android/Compose (`ProgressionEngine`, `SetMetricsCalculator`, `AnalyticsCalculator`, `RotationCalculator`, `domain/volume/*`, `domain/ai/*`). Undtagelse: `TimerManager` (har CoroutineScope).
- **Repositories (9):** `LoggingRepository`, `WorkoutRepository`, `ExerciseRepository`, `ProgramRepository`, `TrainingProgramRepository`, `AnalyticsRepository`, `UserPreferencesRepository`, `BackupRepository`, samt `MuscleGroupTargetRepository` (i `data/models/`).
- **UI-komponenter (`ui/components/`):** Fælles komponenter brugt af ≥ 2 steder (`IndustrialSectionCard`, `UnifiedSetRow`, `NumericKeypad`, `IronLogConfirmDialog`, `IronLogBottomSheet`, `IronLogOverflowMenu`).
- **Typografi & Tal:** Det tidligere `MonoDigits` er slettet — talformatering bruger typeskalaens tabulære cifre via `tnum` og navngivne tokens i `Theme.kt` (`IronLogHeroValue`, `IronLogCellValue` osv.).

---

## 4. Faldgruber & Særlige Regler
1. **Pakke ≠ mappe:** `data/backup/BackupScreen.kt` + `BackupViewModel.kt` → `ui.screens.backup`; `data/models/MuscleGroupTargetRepository.kt` → `data.repository`.
2. **Delt DAO:** `ProgramDao` deles af `ProgramRepository` og `TrainingProgramRepository`. `WorkoutDao` deles af `LoggingRepository` og `WorkoutRepository`.
3. **Migrationer:** `MIGRATION_40_41` findes i `Migration_39_40.kt:220` (ingen separat fil).
4. **Filnavn med lille bogstav:** `ExerciseLibraryViewmodel.kt` (lille m) definerer `class ExerciseLibraryViewModel`.
5. **Autosize:** `IronLogAutoSizeFloor*` bruger `ironLogScaleIndependentFloor` til fontScale 1.3–2.0.
