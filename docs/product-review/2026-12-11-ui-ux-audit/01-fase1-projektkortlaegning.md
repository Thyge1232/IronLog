# FASE 1 – Fuldstændig kortlægning af Android-projektet (IronLog)

**Dato:** 2026-12-11  
**Git-stand:** `main` @ `6855ab1c`  
**Formål:** Fuld, faktuel kortlægning af hele Kotlin/Android-kodebasen, alle brugerrettede flader (1–16) og samtlige **355 Roborazzi-golden PNG-skærmbilleder** (`app/src/test/screenshots/`), så hele applikationen dokumenteret gennemgås uden at springe én eneste flade over.

---

## 1. Projektstruktur, Moduler, Gradle & Dependencies

- **Moduler (`settings.gradle.kts`):** Single-module Android-projekt (`:app`, `rootProject.name = "IronLog"`).
- **Namespace & Pakke (`app/build.gradle.kts`):**
  - `namespace = "com.example.mymenuapp"` (kildekode under `app/src/main/java/com/example/mymenuapp/`).
  - `applicationId = "com.example.ironlog"`.
  - `minSdk = 28` (Android 9), `targetSdk = 35` (Android 15), `compileSdk = 35`, `JVM_11`.
  - Build types: `debug`, `release` (`isMinifyEnabled = true`, R8/ProGuard), `profile` (release-optimeret, debug-signeret).
- **Kerne-teknologier (`gradle/libs.versions.toml` & `app/build.gradle.kts`):**
  - **Kotlin:** `2.2.20`, KSP `2.2.20-2.0.2`, `kotlinx-serialization-json:1.7.3`, `kotlinx-collections-immutable:0.3.5`.
  - **UI-framework:** 100% **Jetpack Compose** (`composeBom = 2026.01.00`, Material 3, Foundation, Animation, `activity-compose:1.9.3`, `lifecycle-runtime-compose:2.9.4`). **0 XML-layouts, 0 Fragments, 0 klassiske Android Views**.
  - **Navigation & DI:** `navigation-compose:2.8.4` (type-safe `@Serializable` ruter), Hilt `2.57.1` + `hilt-navigation-compose:1.2.0`.
  - **Visuelle biblioteker:** `sh.calvin.reorderable:reorderable:3.0.0` (drag-and-drop), `com.patrykandpatrick.vico:compose-m3:2.1.3` (diagrammer), `androidx.graphics:graphics-shapes:1.0.1` (M3 polygon/cookie morphing), `dev.chrisbanes.haze:haze:1.5.4` (glas/blur på bundnavigation), `com.composables:icons-lucide:1.1.0` + `material-icons-extended`.
  - **Persistens:** Room `2.7.2` (SQLite skema `version = 45`, 8 entiteter, 6 DAO'er, 38 migrationer uden destructive fallback) + `datastore-preferences:1.1.1`. Offline-first (0 netværksbiblioteker, 0 internet-permissions).
  - **Tests & Goldens:** 285 JVM unit-/screenshot-testfiler (`3104` tests i `283` suites) med JUnit4, MockK, Turbine, Coroutines-Test, Robolectric `4.16.1` og **Roborazzi `1.72.0`** (**355 golden PNG-filer** i `app/src/test/screenshots/`), plus 1 placeholder `androidTest` (`ExampleInstrumentedTest.kt`). Statiske design-gates i `gradle/design-rules.gradle.kts`.

---

## 2. Kildekode-arkitektur (231 Kotlin-filer i `app/src/main/java/com/example/mymenuapp/`)

| Lag / Pakke | Antal filer | Nøglefiler og ansvar |
|---|---:|---|
| **App & Entry** (`.`, `MyMenuApp/`) | 2 | `MainActivity.kt` (edge-to-edge, `KeepScreenAwakeEffect`, tema-observation), `MyMenuApp/MyMenuApp.kt` (`@HiltAndroidApp`, `DataSeeder` på IO ved opstart). |
| **Navigation & Skal** (`nav/`) | 6 | `Screen.kt` (9 `@Serializable` ruter), `BottomNavDestination.kt` (4 bundfaner), `TrainingProgramNavHost.kt`, `IronLogScaffold.kt` (1.112 l. — delt `WorkoutSessionViewModel`, topbar, bund-slot, notifikations-permission), `ScaffoldBars.kt` (747 l. — `RestTimerBar`, `RestTimerDoneBar`, `FinishWorkoutBar`, `TopBarTimerPill`), `ScaffoldTimerViewModel.kt`. |
| **Services** (`services/`) | 3 | `WorkoutTimerService.kt` (517 l. — `specialUse` foreground-service, 2 notifikationskanaler, audio-ducking, alarm-bip, vibration), `WorkoutTimerActionReceiver.kt`, `FinishedRestNotification.kt`. |
| **DI** (`di/`) | 5 | `DatabaseModule.kt`, `DataStoreModule.kt`, `DispatcherModule.kt`, `TimeSourceModule.kt`, `PageLoaderModule.kt`. |
| **Data & Room** (`data/`) | 58 | `local/` (`AppDatabase.kt` v45, 6 DAO'er, `Converters.kt`, 29 migrationsfiler), `models/` (8 entiteter + `MuscleGroupTargetRepository.kt`), `repository/` (8 repositories), `backup/` (SAF auto-backup, payload, `ZeroIdNormalizer`), `seed/` (`DataSeeder`, `ExerciseSeedData.kt`, `ProgramSeedData.kt`). |
| **Domain** (`domain/`) | 35 | `ProgressionEngine`, `ProgressionStrategy`, `BlockType`, `BlockWeekSync`, `OneRMCalculator`, `PlateCalculator`, `PrCalculator`, `ActualRepPrCalculator`, `RelativeStrength`, `RotationCalculator`, `RpeAdherenceCalculator`, `StarterSplits`, `TimerManager`, `TrainingFrequencyCalculator`, `WorkCapacityCalculator`, `AnalyticsCalculator`, `domain/volume/*` (8 filer), `domain/ai/*` (6 filer: `AiReportEngine`, `AiPatchParser`, `AiPatchValidator` m.fl.). |
| **Tema, Motion & Haptik** (`ui/theme/`) | 3 | `Theme.kt` (549 l. — `LightColorScheme`, `DarkColorScheme`, variabel `Roboto Flex` typografi med `tnum`, shape/spacing/elevation/semantic tokens), `Motion.kt` (70 l. — fjedre + `ANIMATOR_DURATION_SCALE`-observer), `Haptics.kt` (168 l. — `TouchRole` 10 semantiske haptikroller). |
| **Fælles UI-komponenter** (`ui/components/`) | 28 | `CustomNumpad`, `IndustrialStepper`, `IndustrialSectionCard`, `GroupedCardItem`, `IronLogButtons`, `IronLogRows`, `IronLogTextField`, `IronLogSettingRow`, `IronLogBottomSheet`, `IronLogSheetHeader`, `IronLogConfirmDialog`, `IronLogOverflowMenu`, `IronLogScreenHeader`, `CompactIndustrialTopBar`, `IronLogSnackbar`, `ExerciseFilterBar`, `FlowChipGroup`, `ChipColors`, `IncrementSelector`, `MetaBadges`, `ProgressionPresetTag`, `RestTimePresets`, `SetStatusShape`, `EmptyStates`, `Skeleton`, `FadeEdges`, `Formatters`, `LocalBottomBarPadding`. |
| ** Brugerflader / Skærme** (`ui/screens/`) | 91 | `training/log/` (32 filer), `training/program/create/` (18 filer), `training/volume/` (8 filer), `training/exercises/library/` (6 filer), `analytics/` (16 filer inkl. AI Coach), `backup/` (2 filer), `settings/` (2 filer). |

### Res-filer (`app/src/main/res/`, 13 filer) & Manifest (`AndroidManifest.xml`)
- **Drawables & Ikoner:** `drawable/ic_launcher_foreground.xml`, `drawable/ic_launcher_monochrome.xml`, `drawable/ic_rest_timer.xml`, `mipmap-anydpi-v26/ic_launcher.xml`, `mipmap-anydpi-v26/ic_launcher_round.xml`. Øvrige UI-ikoner leveres i Kotlin via `icons-lucide` og `material-icons-extended`.
- **Typografi:** `font/roboto_flex.ttf` (variabel font med vægt 500/650/800, bredde 100–130 og dark-mode grade `-25`).
- **Values & XML:** `values/strings.xml` (kun `app_name`; al øvrig UI-tekst er hardcoded på engelsk i Kotlin!), `values/themes.xml` (`Theme.Material.Light.NoActionBar`), `values/colors.xml`, `values/ic_launcher_background.xml`, `xml/backup_rules.xml`, `xml/data_extraction_rules.xml`, `xml/file_paths.xml` (`allowBackup="false"` i Manifest).
- **Manifest-komponenter & Permissions:**
  - Permissions: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`, `VIBRATE`.
  - `<queries>`: `com.openai.chatgpt`, `com.google.android.apps.bard` (til AI Coach deep-launch).
  - `MainActivity` (`exported="true"`, `windowSoftInputMode="adjustResize"`, ingen `screenOrientation`-lås, ingen deep-link `<intent-filter>` ud over `MAIN`/`LAUNCHER`).
  - `WorkoutTimerService` (`foregroundServiceType="specialUse"`, `stopWithTask="false"`), `WorkoutTimerActionReceiver` (`exported="false"`), `FileProvider`.

---

## 3. Komplet oversigt over alle 16 kategorier af brugerflader

### 1. Screens og skærmbilleder (9 ruter + 3 fuldskærms-/dockede overlays)
1. **Today / Træningslog (`Screen.WorkoutUnified` — startDestination):** `WorkoutCalendarScreen.kt` + `WorkoutSessionScreen.kt` (`HorizontalPager` over datoer, `DateStrip`, `RotationVolumeBar`, kollapsede/udfoldede `ExerciseGridCard`, sæt-gitter `UnifiedSetRow`).
2. **Post-Session Rapport (fuldskærms-tilstand på `Screen.WorkoutUnified` når `isSessionFinished == true`):** `PostSessionFlashScreen.kt` + `PostSessionFlashComponents.kt` (skjuler appens top- og bundbar; viser hero- nøgletal, `RecordsCard`, `NextSessionCard`, `PeriodizationCard`, `SessionMetricsRow`, Share-knap og Done-CTA).
3. **Programliste (`Screen.ProgramList` — Fane 2):** `TrainingProgramListScreen.kt` (aktivt programkort, inaktive programkort, `StarterSplitCard`-skabeloner til hurtig oprettelse, `+`-handling i topbar).
4. **Program Builder (`Screen.ProgramOverview(programId)`):** `ProgramBuilderScreen.kt` (`-1L` = nyt program; inline redigerbar programtitel + autosave-status, `VolumeRotationCard`, `DayTabsRow`, drag-reorder `ExerciseSlotCard`-liste, tom-dags/hviledags-kort).
5. **Volume Cockpit (fuldskærms-overlay i `ProgramBuilderScreen` når `showVolumeCockpit == true`):** `VolumeCockpitScreen.kt` + `VolumeCockpitPanels.kt` + `CycleStrip.kt` + `LedgerRowView.kt` (cyklus-søjlegraf over blokke/uger, `"Set as current"`, `DeloadRecoveryBanner`, muskel-ledger med mål/plan/faktisk og fold-ud af leverende øvelser, `RestDaysCard`).
6. **Øvelsesbibliotek (`Screen.ExerciseLibrary(isSelectionMode)` — Fane 3 & batch-picker):** `ExerciseLibraryScreen.kt` + `ExerciseLibraryList.kt` (søgefelt, `ExerciseFilterBar` med Favorites/Recent/Muscle/Equipment, grupperede rækker + maskin-brand-gruppering, sticky `"Add N exercises"`-bundbar i `isSelectionMode = true`).
7. **Øvelseseditor (`Screen.EditExercise(exerciseId)`):** `EditExerciseScreen.kt` (`-1L` = opret øvelse; navn, udstyrs-chips, betinget `BrandSelector` + `startingWeightKg` for Machine/Cable, primær muskel, fold-ud sekundære muskler, kropsvægt-toggle, gem-knap og slet-menu).
8. **Progress / Analytics (`Screen.Analytics` — Fane 4):** `ProgressScreen.kt` + `ProgressScreenComponents.kt` (periode-chips `4w / 12w / 6m / 1y / All / Custom`, `KeyLiftsCard` med `kg | ×BW`-toggle og `E1rmSparkline`, `PersonalRecordsCard` *"Best this period"*, `WholeBodyStats` 2×2 KPI-fliser: Hard sets, Sessions/wk, Bodyweight, Avg RPE, samt `CoachCta`).
9. **AI Coach Studio (`Screen.AiExport`):** `AiExportScreen.kt` + `AiExportSections.kt` (2 faner via `StudioTabSelector`: **Export** med periodevalg, trend-øvelser, datagranularitet, metrik-toggles, prompt-preview, Copy / Share / Open in ChatGPT, Gemini, CSV; **Import** med JSON-format-hjælp, tekstfelt, `"Paste & Analyze"`, valideret patch-diff pr. kort med til/fravalg, `"Apply N changes"` og 24-timers `"Undo last patch"`).
10. **Settings (`Screen.Settings`):** `SettingsScreen.kt` (Appearance/Theme, Rest Timer-indstillinger, Workout Keep Screen Awake, genveje til Backup & Restore og AI Coach Studio, versionsfodnote).
11. **Backup & Restore (`Screen.Backup`):** `BackupScreen.kt` (statuskort med seneste backup-alder, eksport/import af JSON via Android SAF, automatisk mappe-backup efter afsluttede pas, liste over automatiske `pre-restore` sikkerhedskopier).
12. **Global Hviletimer, Afslut-bar & Docked Numpad (`ScaffoldBars.kt`, `CustomNumpad.kt`):** `RestTimerBar` (vises på tværs af bundfaner), `RestTimerDoneBar` (grøn overtidsbar `+0:12` i op til 3 min), `TopBarTimerPill` (når numpad er åben), `FinishWorkoutBar`, samt `CustomNumpad` (i Log og Program Builder).

### 2. Activities og Fragments
- **Activities (1):** `MainActivity` (`ComponentActivity`).
- **Fragments (0):** Ingen Fragments anvendes.
- **Baggrundskomponenter:** `WorkoutTimerService` (foreground service), `WorkoutTimerActionReceiver` (broadcast receiver), `FileProvider`.

### 3. Compose Screens og Composables (~326 `@Composable`-funktioner)
- 11 `@HiltViewModel`-klasser: `WorkoutSessionViewModel` (opdelt i 13 filer), `TrainingProgramListViewModel`, `ProgramBuilderViewModel` (1.353 l.), `VolumeCockpitViewModel`, `ExerciseLibraryViewModel`, `EditExerciseViewModel`, `AnalyticsViewModel`, `AiExportViewModel`, `SettingsViewModel`, `BackupViewModel`, `ScaffoldTimerViewModel`.
- 28 delte UI-komponentfiler i `ui/components/` (bl.a. `IndustrialSectionCard`, `GroupedCardItem`, `IronLogRow`, `IronLogPrimaryButton`/`SecondaryButton`/`TertiaryButton`/`ExtendedFab`, `CustomNumpad`, `IndustrialStepper`, `SetStatusShape`, `EmptyStateCompact`, 5 skærm-specifikke `Skeleton`s).

### 4. XML-baserede layouts
- **0 XML-layouts** (`app/src/main/res/layout/` eksisterer ikke). Kun Manifest, adaptive launcher-ikoner, én notifikations-vektor (`ic_rest_timer.xml`), `roboto_flex.ttf`, basal `themes.xml`/`strings.xml` og backup/FileProvider XML-regler.

### 5. Navigationselementer
- **Bundnavigation (`BottomNavBar` i `IronLogScaffold.kt:966`):** 4 faner (`Today`, `Program`, `Exercises`, `Progress`) med `Haze`-sløring og dynamisk fælles font-nedskalering (`sharedNavLabelFontSize`). Skjules automatisk på `Settings`, `Backup`, `AiExport`, `EditExercise`, `ExerciseLibrary(isSelectionMode=true)`, `PostSessionFlashScreen`, når et øvelseskort er foldet ud på `Today`, og når en dag redigeres med aktiv detalje i `ProgramBuilder` (`expandedDayId != null`).
- **Topbars:** `WorkoutLogTopBar` (`32sp` titel `"Today"` + undertitel med program/blok/uge eller dato/dagtype + `LiveSessionStatusLine` `"42 min · 9/14 sets"`), `IronLogRootHeader` (øvrige rodskærme/underskærme med tilbagepil, `⚙` og `+`), `ProgramBuilderHeader` (tilbagepil, inline redigerbart programnavn, `"Saving… / Saved HH:MM"`, program-`⋮`).
- **Sekundær navigation:** `DateStrip` (horisontal kalenderstribe) + `HorizontalPager` (swipe mellem dage) + `"Jump to today"`-pille; `DayTabsRow` i Builder (`FlowRow` ved 1.0×, horisontal scroll ved `≥ 1.3×`); `CycleStrip` + `‹ ›` ugepile i Volume Cockpit; `StudioTabSelector` (Export/Import) i AI Coach.
- **System Back (`BackHandler`):**
  - `WorkoutCalendarScreen.kt:289`: lukker aktivt numpad → kollapser åbent øvelseskort → hopper tilbage til i dag.
  - `PostSessionFlashScreen.kt:182`: kalder `onDone` (lukker rapporten).
  - `ProgramBuilderScreen.kt:178,218,219`: lukker Volume Cockpit → lukker aktivt numpad → flusher autosave ved exit.
  - `EditExerciseScreen.kt:202`: viser `"Discard changes?"`-dialog hvis formularen er dirty.

### 6. Menupunkter og undermenuer (16 `DropdownMenu` / `IronLogOverflowMenu`-flader)
1. **Today TopBar `⋮` (`IronLogScaffold.kt:803`):** `Finish workout`, `Weekly muscle targets`, `Edit sets` / `Done editing`, `Settings` (ved `≥1.3×`, edit-mode eller timer-pill), `Discard workout` / `Delete workout`.
2. **Hviletimer-intervalmenu (`ScaffoldBars.kt:506`):** `1:00`, `1:30`, `2:00`, `2:30`, `3:00`, `4:00`, `5:00` + inline ekspanderbar `Custom` (`− 15s / + 15s / Set`).
3. **Øvelseskort `⋮` på Today (`ExerciseGridCard.kt:462`):** Klikbar `RowMenuHeader` med blyant (åbner `EditExercise`), `Add notes` / `Edit notes`, `Rest time` (åbner undermenu), `Swap exercise`, `Remove sets`, `Delete exercise`.
4. **Øvelseskort `Rest time`-undermenu (`ExerciseGridCard.kt:556`):** Tidsvalg pr. øvelse.
5. **Sæt-række hurtig-slet menu (`WorkoutSetRowComponents.kt:318`):** Tap på sætnummer åbner `"Remove set N"`.
6. **Programkort `⋮` på Programliste (`TrainingProgramListScreen.kt:668`):** `Edit program`, `Rename`, `Duplicate program`, `Delete` (deaktiveret på aktivt program).
7. **Program Builder Header `⋮` (`ProgramBuilderScreen.kt`):** Programhandlinger i builder.
8. **Program Builder Dag-menu `⋮` (`ProgramBuilderDayTabs.kt:239`):** `Rename day`, `Duplicate day`, `Move left`, `Move right`, `Mark as rest day` / `Mark as training day` (kun tom dag), `Delete day`.
9. **Program Builder Slot hvile-menu (`ProgramBuilderExerciseCard.kt:610`):** Hviletid for øvelsesslot.
10. **Progression-ark inkrement-menu (`ProgramBuilderSheets.kt:367`):** `+0.5 kg`, `+1.0 kg`, `+1.25 kg`, `+2.5 kg`, `+5.0 kg`.
11. **Øvelsesbibliotek række-`⋮` (`ExerciseLibraryList.kt:227`):** `Add/Remove favorite`, `Edit exercise`, `Delete exercise`.
12. **Brand-picker række-`⋮` (`BrandPickerBottomSheet.kt:427`):** `Add/Remove favorite`, `Edit exercise`, `Delete exercise`.
13. **EditExercise TopBar `⋮` (`EditExerciseScreen.kt:294`):** `Delete exercise`.
14. **Filter-menuer (`ExerciseFilterBar.kt:206`):** `Muscle`-dropdown og `Equipment`-dropdown.
15. **AI Coach `"Open in"`-menu (`AiExportScreen.kt:644`):** `ChatGPT`, `Gemini`, `Export CSV`.
16. **Settings `"Default rest"`-menu (`SettingsScreen.kt:416`):** Standard-hviletider (rå M3 `DropdownMenu`, ikke `IronLogOverflowMenu`).

### 7. Dialoger og bekræftelsesvinduer (28 dialog-instanser)
- **Standardiserede `IronLogConfirmDialog` (`OverlayRadius = 28.dp`):**
  - `IronLogScaffold.kt`: *Edit finished session?* · *Discard this workout? / Delete \<day\> \<date\>?*
  - `WorkoutCalendarScreen.kt`: *UnfinishedSetsDialog* (ved afslutning med uloggede sæt) · *Replace workout?* · *Copy workout?* · *Delete/Confirm-dialoger*.
  - `PostWorkoutSurveySheet.kt`: *PostWorkoutSurveyDialog* (frivillig Effort 1–5, Recovery 1–5, Bodyweight, Notes før/efter finish).
  - `ProgramBuilderAdvanceDialog.kt`: *AdvancePeriodizationDialog* (rykker programmet til næste uge/blok efter sidste ugepas).
  - `ExerciseGridCard.kt`: *Remove unlogged sets?* · *Delete exercise from workout?*
  - `ExerciseNotesSheet.kt`: *Discard unsaved note?*
  - `TrainingProgramListScreen.kt`: *Switch active program?* · *Delete program?*
  - `ProgramBuilderScreen.kt` / `ProgramBuilderSheets.kt` / `CustomProgressionBottomSheet.kt`: *Delete day?* · *Discard custom progression changes?* · *Overwrite custom progression rules?*
  - `MuscleTargetEditorSheet.kt`: *Reset muscle targets to defaults?* · *Discard target changes?*
  - `EditExerciseScreen.kt`: *Discard changes?* · *Delete exercise?*
  - `AiExportScreen.kt` / `AiExportExercisePickerSheet.kt`: *Privacy notice (first export)* · *Apply AI changes?* · *Clear selected exercises?*
  - `BackupScreen.kt`: *RestoreConfirmDialog* (viser antal pas i valgt backupfil) · *PreRestoreConfirmDialog*.
- **Rå `AlertDialog`-instanser (5 stk. uden om `IronLogConfirmDialog`):**
  1. `BrandChangeDialog` (`EditExerciseScreen.kt:530` — Create variant vs Rename in history).
  2. `RenameProgramDialog` (`TrainingProgramListScreen.kt:433` — tekstfelt til omdøbning).
  3. `RenameDayDialog` (`ProgramBuilderDayTabs.kt:562` — tekstfelt til dagnavn).
  4. `BackoffSetsInfoDialog` (`ProgramBuilderGridAndSheets.kt:73` — forklaring af auto-backoffs).
  5. `TargetCalculationInfoDialog` (`VolumeCockpitPanels.kt:92` — forklaring af volumenformel).
- **Dato-dialoger (`DatePickerDialog` — 4 stk.):**
  - `JumpToDateDialog` (`WorkoutCalendarContent.kt:410`), `LogBodyweightSheet.kt:438`, `CustomDateRangeSheet.kt:167,212` (fra/til).

### 8. Bottom Sheets (18 `IronLogBottomSheet`-flader)
1. `TemplatePickerBottomSheet` (`WorkoutCalendarComponents.kt:514`) — start pas fra programdag.
2. `CopyHistoryBottomSheet` (`CopyHistoryBottomSheet.kt:60`) — kopiér tidligere pas.
3. `QuickExercisePickerSheet` (`QuickExercisePickerSheet.kt:149`) — hurtig tilføj/erstat øvelse med søgning og filtre (+ link til fuldt bibliotek).
4. `ExerciseNotesSheet` (`ExerciseNotesSheet.kt:156`) — fast øvelsesnote + historik over tidligere pas-noter.
5. `PostWorkoutSurveySheet` (`PostWorkoutSurveySheet.kt:140`) — bottom-sheet-variant af post-workout survey.
6. `MuscleTargetEditorSheet` (`MuscleTargetEditorSheet.kt:205`) — ugentlige sæt-baselines pr. muskelgruppe + vis/skjul-toggle.
7. `ExerciseSlotEditSheet` (`ProgramBuilderExerciseCard.kt:414`) — redigér sæt, reps, RPE, hviletid og progression for et øvelsesslot i Builder.
8. `ProgressionStrategySheet` (`ProgramBuilderSheets.kt:107`) — vælg Block sync, Straight sets, Manual eller Custom (+ inkrement og rep-spænd).
9. `CustomProgressionBottomSheet` (`CustomProgressionBottomSheet.kt:192`) — detaljeret regel-bygger (RPE/RIR, top-set + back-offs, double progression, HIT-genveje, live preview).
10. `SupplierSetEditorSheet` (`VolumeCockpitPanels.kt:234`) — justér en øvelses sættal direkte inde fra Volume Cockpit.
11. `BrandPickerBottomSheet` (`BrandPickerBottomSheet.kt:136`) — vælg eller opret maskin-/kabel-brandvariant i Øvelsesbiblioteket.
12. `Choose brand`-ark (`EditExerciseScreen.kt:628`) — separat inline brand-vælger inde i `EditExerciseScreen`.
13. `ExerciseDetailSheet` (`ExerciseDetailSheet.kt:102`) — interaktivt e1RM/×BW-diagram med touch-scrubbing, Rep-PR-oversigt (1–12RM) og sessionshistorik + genvej til Edit Exercise.
14. `KeyLiftPickerSheet` (`KeyLiftPickerSheet.kt:53`) — vælg op til 4 nøgleløft til Progress-forsiden.
15. `LogBodyweightSheet` (`LogBodyweightSheet.kt:158`) — indtast kropsvægt (`±1.0 / ±0.1` + direkte talinput), dato, 7-dages glidende trendgraf og historik med slet/fortryd.
16. `CustomDateRangeSheet` (`CustomDateRangeSheet.kt:92`) — brugerdefineret datointerval på Progress og AI Coach.
17. `AiExportExercisePickerSheet` (`AiExportExercisePickerSheet.kt:71`) — vælg øvelser til AI-trendeksport.
18. `FullPromptSheet` (`FullPromptSheet.kt:73`) — fuld læsevisning af den genererede AI-prompt med sektionsopdeling og Copy-footer.

### 9. Formularer og inputfelter
- **Custom Gym Numpad (`CustomNumpad.kt`):** Docked 4-rækkers tastatur (`1-2-3` øverst, `+step`/`−step`, decimalpunktum, backspace, `Next`/flueben + `NumpadEchoStrip` med live kontekst og advarsel ved store vægthop). Bruges til sæt-celler på Today og tal-felter i Program Builder.
- **Swipe-celler (`SwipeAdjustCell` i `WorkoutSetRowComponents.kt:508`):** Vandret træk på kg-, reps- og RPE-celler for finjustering uden at åbne numpad.
- **Hold-to-repeat steppere (`IndustrialStepper.kt`):** `RepeatablePressBox` med accelererende gentagelse og `TouchRole.TICK` / `TICK_REPEAT` / `REJECT`.
- **Tekstfelter (`IronLogTextField` & `BasicTextField`):** Øvelsesnavn, startvægt på maskine, brandnavn, øvelsesnote, survey-kropsvægt & note, søgefelter i bibliotek/pickers, programnavn i Builder-header, omdøb program/dag, AI JSON-importfelt, kropsvægt-input.

### 10. Settings og konfigurationssider
- `SettingsScreen.kt`: Tema (`System / Light / Dark`), Standard-hviletid, Bip ved udløb, Dæmp musik ved udløb, Vibrér ved udløb, Hold skærm vågen under træning, Backup & Restore-indgang, AI Coach Studio-indgang.
- `BackupScreen.kt`: Manuel SAF JSON eksport/import, automatisk mappe-backup via vedvarende SAF URI-tilladelse, pre-restore snapshots.

### 11. Login-, registrerings- og onboardingflows
- Ingen brugerkonto, login eller sky-registrering (100% lokal SQLite/DataStore).
- Førstegangsseeding (`DataSeeder.kt`): præ-udfylder stort øvelseskatalog og muskelmål; starter **uden** et aktivt program hvis brugeren ikke har valgt et.
- Onboarding i UI:
  - `Today` uden program (`workout-calendar-no-program-*`): `EmptyStateCompact` med CTA til Program-fanen.
  - `Program`-fanen tom (`program-list-empty-*`): viser `StarterSplitCard`-skabeloner (*Upper / Lower*, *Push / Pull / Legs*, *Full Body*) + `"Create custom program"`.
  - `Progress` uden data (`progress-screen-empty-*`): tom-tilstand + oplåsningsforklaring på `×BW` når kropsvægt mangler.
  - `AI Coach` førstegangsbrug (`ai-coach-studio-privacy-gate-*`): privatlivsdialog før første eksport til ekstern AI.

### 12. Dashboard og oversigter
- **Today-overblik:** `DateStrip`, `LiveSessionStatusLine` (`"42 min · 9/14 sets"`), `RotationVolumeBar` (horisontale muskel-piller med aktuel/mål-sæt), `NextUpPreviewCard`, `BackupAgeLine`.
- **Post-Session Flash Report:** Samlet pas-resumé med varighed, sæt, tonnage, All-time/Block PRs, næste-pas-mål og periodiseringsfremrykning.
- **Progress Dashboard:** `KeyLiftsCard` (e1RM og `×BW` sparklines), `PersonalRecordsCard` (*Best this period*), `WholeBodyStats` (4 KPI-kort).
- **Volume Cockpit:** Makrocyklus-overblik (`CycleStrip`) + muskelgruppe-regnskab (`LedgerRowView` med Under / In band / Above band).

### 13. Loading-, error-, empty- og success-states
- **Loading:** 5 skærmtilpassede skeletons (`WorkoutPageSkeleton`, `ProgramListSkeleton`, `ExerciseListSkeleton`, `ProgressSkeleton`, `VolumeCockpitSkeleton`), top-`LinearProgressIndicator` ved opdatering på `ProgressScreen` og `AiExportScreen`, `CircularProgressIndicator` i `EditExerciseScreen` og `ExerciseNotesSheet`.
- **Error:** Dedikerede fejl-tilstande med `"Retry"` på `ProgramList`, `ExerciseLibrary`, `ProgressScreen` og `VolumeCockpit`; banner-/snackbar-fejl på `PostWorkoutSurvey`, `EditExercise`, `AiExport` og `BackupScreen`.
- **Empty:** Ensartet `EmptyStateCompact` på tværs af alle lister, filtre, historik-ark og tomme træningsdage.
- **Success & Undo:** `SetStatusShape` (cirkel → aktiv ring m. svagt flueben → grøn 9-takket bølge ved logget sæt), PR-fejringsanimation (`ExercisePrBadge`), `RestTimerDoneBar` (grøn overtid), `IronLogSnackbarHost` (`"… removed · Undo"`).

### 14. Notifikationsrelaterede brugerflows
- `WorkoutTimerService.kt` starter som `specialUse` foreground-service under hvile:
  - **Under nedtælling (`CHANNEL_ID`, `IMPORTANCE_LOW`, ID `142`):** Viser titel `"IronLog"`, tekst `"Rest"`, `ChronometerCountDown`, progress-bar og knapperne `"+30s"` samt `"Skip rest"`. *(Bemærkning fra kodekortlægning: `setContentIntent` kaldes i `WorkoutTimerService.kt:457-460` kun når `!isResting`!).*
  - **Ved udløb (`DONE_CHANNEL_ID`, `IMPORTANCE_HIGH`, ID `143`):** Viser `"Rest over"` + `"Go: <Øvelse> · set <N> · <kg> × <reps> @ <RPE>"` med knapperne `"Open set"` og `"+30s"` i 3 sekunder (`FINISH_LINGER_MS`), akkompagneret af valgfri lyd-dæmpning (2,5 s), 3 alarm-bip og alarm-vibration.

### 15. Permission-dialoger og tilladelsesflows
- `POST_NOTIFICATIONS` på Android 13+ (`IronLogScaffold.kt:230-248`): Spørger automatisk via `ActivityResultContracts.RequestPermission()` første gang hviletimeren starter (`timerManager.timerState.first { it.isRunning }`), markerer `askedNotificationPermission = true` permanent i DataStore — uden forklarende forhåndsdialog og uden genvejs-banner i Settings/Timer, hvis brugeren afviser tilladelsen.
- Filadgang i `BackupScreen` og CSV-eksport kører uden storage-permissions via Android SAF (`CreateDocument`, `OpenDocument`, `OpenDocumentTree` med `takePersistableUriPermission`) og `FileProvider`.

### 16. Øvrige interaktive elementer
- Drag-and-drop rækkefølge på øvelser (Log & Builder), `HorizontalPager` dag-swipe, `SwipeAdjustCell` værdi-scrubbing, `InteractiveExerciseChart` graf-scrubbing i `ExerciseDetailSheet`, 10-rolles haptisk motor (`TouchRole`), system-respekterende `Motion.kt` (`ANIMATOR_DURATION_SCALE`), Android Sharesheet (`ACTION_SEND`) for træningsrapport, AI-prompt og CSV, samt direkte pakke-intents til ChatGPT og Gemini.

---

## 4. Komplet Golden-inventar (355 PNG-skærmbilleder i `app/src/test/screenshots/`)

Alle 355 Roborazzi-goldens er grupperet efter funktionelt område, så samtlige visuelle tilstande (mørkt/lyst tema, `1.3×`/`2.0×` skrift, tom/loading/fejl, ark og dialoger) kan inspiceres systematisk:

| Område | Antal PNG | Golden-præfikser i `app/src/test/screenshots/` |
|---|---:|---|
| **1. Designsystem, Tokens & Skal/Navigation** | 46 | `tokens-*`, `components-*`, `sl-*` (10), `stepper-*` (4), `set-status-*` (2), `progression-preset-tag-*` (2), `undo-snackbar-*` (2), `s15b-footer-font2-*` (2), `nav-bottom-*` (4), `nav-topbar-*` (2), `shell-*` (18: `finish-bar`, `rest-bar-running`, `rest-bar-done`, `today-2x`, `progress-2x`, `ai-export-2x`, `inset80`) |
| **2. Today / Kalender, Aktiv Session, Numpad & Ark** | 90 | `workout-calendar-*` (20), `date-strip-markers-*` (2), `k1-datestrip-*` (2), `k1-musclebar-*` (4), `k1-resttimer-*` (2), `skeleton-workout-page-*` (2), `workout-session-*` (16), `workout-set-row-*` (8), `numpad-*` (10), `log-*` (22: `backup-working`, `card-delete-menu`, `completed-readonly`, `copy-history-empty`, `delete-exercise`, `editing-topbar-menu`, `notes-discard`, `notes-history`, `rest-timer-presets`, `today-empty`, `post-session-advance*`), `copy-history-*` (2), `exercise-notes-*` (2), `picker-*` (4) |
| **3. Post-Session Survey & Flash Rapport** | 30 | `post-session-finish-confirm-*` (2), `post-session-survey-*` (8), `post-session-report-*` (10), `post-session-next-*` (10) |
| **4. Programliste & Program Builder** | 50 | `program-list-*` (18), `skeleton-program-list-*` (2), `program-builder-*` (24), `redesign-periodization-sheet-*` (2), `redesign-progression-sheet-*` (2), `progression-pair-360-*` (2) |
| **5. Volume Cockpit & Muskelmål** | 32 | `volume-cockpit-*` (20), `volume-supplier-set-editor-*` (2), `volume-target-calculation-*` (2), `cycle-strip-13-*` (2), `configure-volume-footer-*` (2), `muscle-target-*` (4) |
| **6. Øvelsesbibliotek, Brand-picker & Editor** | 26 | `exercise-library-*` (16), `brand-picker-*` (2), `create-exercise-*` (2), `edit-exercise-*` (6) |
| **7. Progress / Analytics & Detalje-ark** | 34 | `progress-screen-*` (14), `progress-keylifts-*` / `progress-key-lift-*` / `progress-keylift-picker-*` (6), `progress-nothing-in-period-*` (2), `progress-bodyweight-*` (4), `progress-exercise-detail-*` (2), `exercise-detail-interactive-*` (2), `custom-date-range-*` (2) |
| **8. AI Coach Studio & Full Prompt** | 14 | `ai-coach-studio-*` (12: `export`, `export-large-font`, `import-empty`, `import-diff`, `picker`, `privacy-gate`), `full-prompt-*` (2) |
| **9. Settings & Backup/Restore** | 22 | `settings-*` (4), `backup-*` (14), `restore-dialog-*` (2), *(+ `log-backup-working-*` talt ovenfor)* |
| **Total** | **355** | **100% af `app/src/test/screenshots/*.png` kortlagt** |
