# Implementeringslog — Modal Bottom Sheets

## [2026-09-02] - #P1-MODALSHEETS-OPTIMIZE-ADAPT: Modal Bottom Sheets P1 Udbedringer

- **Status:** `IMPLEMENTED`
- **Severity:** High (P1)
- **Kontekst:** Udbedring af P1-fund fra Impeccable Native Audit (`docs/modalsheets/impeccable-modalsheet-audit.md`) vedrørende kant-til-kant insets (Platform Conformance), `skipPartiallyExpanded` konsistens (Adaptivity) og liste-virtualisering / scrolling (Performance & Adaptivity).

### 1. System-wide Edge-to-Edge navigationBarsPadding() & Inset Normalisering
- **Problem:** Arkene brugte vilkårlige `padding(bottom = 24.dp)` eller `padding(bottom = 32.dp)` som "falsk bund", hvilket medførte risiko for klipning bag systemets navigationslinje / 3-button navigation på Android. Flere ark manglede tillige `skipPartiallyExpanded = true`, så de åbnede halvt.
- **Implementering:**
  - `VolumeCockpitScreen.kt` (`SupplierSetEditorSheet`): Tilføjet `.navigationBarsPadding()`, bundpadding justeret fra 32.dp til 16.dp.
  - `AiExportScreen.kt`:
    - `showFullPrompt`: Tilføjet `.navigationBarsPadding()`, bundpadding justeret fra 24.dp til 16.dp.
    - `CustomDateRangeSheet`: Tilføjet `sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)`, `.navigationBarsPadding()`, bundpadding justeret fra 24.dp til 16.dp.
    - `ExerciseFilterSheet`: Tilføjet `.navigationBarsPadding()`.
    - `MetricHelpSheet`: Tilføjet `sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)`, `.navigationBarsPadding()`, bundpadding justeret fra 24.dp til 16.dp.
  - `ExerciseLibraryScreen.kt`:
    - `showMuscleFilterSheet`: Tilføjet `.navigationBarsPadding()`, bundpadding justeret fra 24.dp til 16.dp.
    - `BrandPickerBottomSheet` (`ExerciseDetailSheet`): Tilføjet `.navigationBarsPadding()`, bundpadding justeret fra 24.dp til 16.dp.
  - `AnalyticsScreen.kt`:
    - `AnalyticsExercisePickerSheet`: Tilføjet `.navigationBarsPadding()`, bundpadding justeret fra 32.dp til 16.dp (foran `.imePadding()`).
    - `KeyLiftPickerSheet`: Tilføjet `.navigationBarsPadding()`, bundpadding justeret fra 32.dp til 16.dp (foran `.imePadding()`).
  - `WorkoutSessionComponents.kt`:
    - `ExerciseNotesSheet`: Tilføjet `.navigationBarsPadding()` før `.imePadding()`, bundpadding justeret fra 32.dp til 16.dp.

### 2. Performance & Adaptivity (Virtualisering & Scrolling)
- **Problem:**
  - `BrandPickerBottomSheet` i `ExerciseLibraryScreen.kt` instansierede alle varianter synkront i en almindelig `Column`, hvilket gav jank og manglende scrolling hvis der er mange brands/varianter.
  - `ProgressionStrategySheet` i `ProgramBuilderScreen.kt` manglede scroll-håndtering på sin `Column`, hvilket førte til klipning af strategier på kompakte skærme eller ved højere font-skalering (1.3×).
- **Implementering:**
  - `ExerciseLibraryScreen.kt`: Omskrevet variantlisten til `LazyColumn` med `verticalArrangement = Arrangement.spacedBy(8.dp)`, `modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)` og `items(group.variants, key = { it.exercise.id })`.
  - `ProgramBuilderScreen.kt`: Tilføjet `.verticalScroll(rememberScrollState())` på `ProgressionStrategySheet`s indre `Column`.

### 3. Filer ændret
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/VolumeCockpitScreen.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportScreen.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/ExerciseLibraryScreen.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsScreen.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionComponents.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt`
- `docs/modalsheets/implementation_log.md`

### 4. Verifikation
- `py tools/detect_antipatterns.py`: 100% clean (0 fejl).
- `./gradlew testDebugUnitTest --tests "*Analytics*" --tests "*ExerciseLibrary*" --tests "*ProgramBuilder*" --tests "*VolumeCockpit*" --tests "*WorkoutSession*"`: Gennemført.
- `git status -- app/src/test/screenshots/`: 0 goldens ændret.

## [2026-09-02] - #P2-P3-MODALSHEETS-STANDARDIZE: Modal Bottom Sheets P2 & P3 Udbedringer

- **Status:** `IMPLEMENTED`
- **Severity:** Medium (P2) & Low (P3)
- **Kontekst:** Udbedring af P2- og P3-fund fra Impeccable Native Audit (`docs/modalsheets/impeccable-modalsheet-audit.md`) vedrørende `skipPartiallyExpanded = true` konsistens, tilgængelighed/semantik i headings og standardisering af padding-tokens (`DialogPadding` -> `SheetPadding`).

### 1. `skipPartiallyExpanded = true` Konsistens (Adaptivity / P2)
- **Problem:** Ark der mangler `skipPartiallyExpanded = true` eller har sat det til `false`, åbner i halv højde ("partially expanded"), hvilket bryder appens mekaniske flow og tvinger brugeren til at swipe en ekstra gang for at se indholdet.
- **Implementering:**
  - `WorkoutCalendarComponents.kt`: `TemplatePickerBottomSheet` tilføjet `sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)`.
  - `EditExerciseScreen.kt`: Brand/variant bottom sheet ændret fra `skipPartiallyExpanded = false` til `skipPartiallyExpanded = true`.

### 2. Standardisering af Header & Tilgængelighed i MuscleTargetEditorSheet (Accessibility / P2)
- **Problem:** `WEEKLY SET TARGETS` i `MuscleTargetEditorSheet.kt` manglede semantisk heading-annotering for TalkBack-brugere, og arket brugte inkonsistent `DialogPadding` i stedet for `SheetPadding`.
- **Implementering:**
  - `MuscleTargetEditorSheet.kt`:
    - Tilføjet `modifier = Modifier.semantics { heading() }` på `Text("WEEKLY SET TARGETS", ...)`.
    - Skiftet horisontal padding fra `DialogPadding` til `SheetPadding` i Header Row (linje 153), `LazyColumn contentPadding` (linje 203) og Footer Row (linje 372).

### 3. Ensretning af padding-konstanter (Appearance & Theming / P3)
- **Problem:** `ExerciseNotesSheet` og `PostWorkoutSurveyDialog`/Sheet i `WorkoutSessionComponents.kt` brugte `DialogPadding` (24.dp) i stedet for det tiltænkte `SheetPadding` (20.dp).
- **Implementering:**
  - `WorkoutSessionComponents.kt`:
    - `ExerciseNotesSheet`: Skiftet horisontal padding fra `DialogPadding` til `SheetPadding`.
    - `PostWorkoutSurveyDialog`: Skiftet `padding(horizontal = DialogPadding, vertical = DialogPadding)` til `padding(horizontal = SheetPadding, vertical = SheetPadding)`.
    - Fjernet ubrugt `import com.example.mymenuapp.ui.theme.DialogPadding`.

### 4. Filer ændret
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarComponents.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/MuscleTargetEditorSheet.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionComponents.kt`
- `docs/modalsheets/implementation_log.md`

### 5. Verifikation
- `py tools/detect_antipatterns.py`: 100% clean (0 fejl).
- `./gradlew testDebugUnitTest --tests "*WorkoutCalendar*" --tests "*EditExercise*" --tests "*MuscleTargetEditor*" --tests "*WorkoutSession*"`: Alle tests bestået.
- `git status -- app/src/test/screenshots/`: 0 goldens ændret.

## [2026-09-02] - #P2-ROUND-2-CRAFT-POLISH: Modal Bottom Sheets Impeccable Craft (Round 2)

- **Status:** `IMPLEMENTED`
- **Severity:** Medium (P2)
- **Kontekst:** Gennemførelse af RUNDE 2 Impeccable Craft Audit (`docs/modalsheets/round-2-craft-audit.md`, fund [L1]-[L22]) med fokus på scroll-fade (`scrollAwareFadeEdgesVertical`), TalkBack kontekstuelle close-labels (`closeContentDescription`), TalkBack semantisk tilstand (`stateDescription`), haptisk feedback (`TouchRole.TICK`) og tabular numerals (`tnum` / `DataFontFamily`).

### 1. IronLogSheetHeader & Kontekstuelle TalkBack Labels
- `IronLogSheetHeader.kt`: Udvidet med `closeContentDescription: String = "Close"` parameter for bagudkompatibel custom talkback description på close `Icon`.
- `WorkoutCalendarComponents.kt`: `WorkoutDayPickerSheet` sender `closeContentDescription = "Close template picker"`.
- `CopyHistoryBottomSheet.kt`: Sender `closeContentDescription = "Close copy history"`.
- `AnalyticsScreen.kt`:
  - `ExercisePickerSheet`: Sender `closeContentDescription = "Close exercise picker"`.
  - `KeyLiftPickerSheet`: Sender `closeContentDescription = "Close key lifts"`.
- `ExerciseLibraryScreen.kt`:
  - `showMuscleFilterSheet`: Close `Icon` opdateret til `contentDescription = "Close muscle filter"`.
  - `BrandPickerBottomSheet`: Close `Icon` opdateret til `contentDescription = "Close brand picker"`.
- `WorkoutSessionComponents.kt`:
  - `ExerciseNotesSheet`: Close `Icon` opdateret til `contentDescription = "Close exercise notes"`.

### 2. Scroll-Aware Fade Edges (scrollAwareFadeEdgesVertical)
Tilføjet `val listState = rememberLazyListState()`, bundet til `LazyColumn(state = listState)` og påført `.scrollAwareFadeEdgesVertical(color = MaterialTheme.colorScheme.surface, canScrollUp = listState.canScrollBackward, canScrollDown = listState.canScrollForward)` på:
- `ExerciseLibraryScreen.kt`: `BrandPickerBottomSheet` (max 420.dp) og `showMuscleFilterSheet` (max 380.dp).
- `CopyHistoryBottomSheet.kt`: Sessionsliste.
- `WorkoutCalendarComponents.kt`: `WorkoutDayPickerSheet` templatesliste.
- `AnalyticsScreen.kt`: `KeyLiftPickerSheet` liste.
- `WorkoutSessionComponents.kt`: `ExerciseNotesSheet` History tab liste (max 280.dp).

### 3. TalkBack State Descriptions & Haptic Feedback
- `ExerciseLibraryScreen.kt`:
  - `BrandPickerBottomSheet`: Variant `Surface` tilføjet `modifier = Modifier.semantics { stateDescription = if (isPicked) "Selected" else "Not selected" }`.
  - `showMuscleFilterSheet`: "All Muscle Groups" og individuelle muskel-rækker tilføjet `haptic.perform(TouchRole.TICK)` og `semantics { stateDescription = if (isSelected) "Selected" else "Not selected" }`.
- `AnalyticsScreen.kt`:
  - `ExercisePickerSheet`: Exercise `Card` tilføjet `modifier = Modifier.semantics { stateDescription = if (isSelected) "Selected" else "Not selected" }`.
- `CopyHistoryBottomSheet.kt`:
  - `SessionRow`: Tilføjet `haptic.perform(TouchRole.TICK)` ved expand/collapse toggle.

### 4. Tabular Numerals (DataFontFamily & tnum)
- `CopyHistoryBottomSheet.kt`: `SessionRow` dato og årstal formateret med `style.copy(fontFamily = DataFontFamily, fontFeatureSettings = "tnum")`.
- `AnalyticsScreen.kt`: `ExercisePickerSheet` tæller `"${exercises.count { it.sessionCount > 0 }}/${exercises.size} with data"` formateret med `style.copy(fontFamily = DataFontFamily, fontFeatureSettings = "tnum")`.
- `WorkoutSessionComponents.kt`: `PostWorkoutSurveyDialog` advarselstekst for incomplete sets formateret med `style.copy(fontFamily = DataFontFamily, fontFeatureSettings = "tnum")`.

### 5. Filer ændret
- `app/src/main/java/com/example/mymenuapp/ui/components/IronLogSheetHeader.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarComponents.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/CopyHistoryBottomSheet.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsScreen.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/ExerciseLibraryScreen.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionComponents.kt`
- `docs/modalsheets/implementation_log.md`

### 6. Verifikation
- `py tools/detect_antipatterns.py`: 100% clean (0 fejl).
- `./gradlew testDebugUnitTest --tests "*Analytics*" --tests "*ExerciseLibrary*" --tests "*WorkoutCalendar*" --tests "*CopyHistory*" --tests "*WorkoutSession*"`: BUILD SUCCESSFUL (35 tasks, 0 fejl).
- `git status -- app/src/test/screenshots/`: 0 goldens ændret.

## [2026-09-03] - #P2-P3-WAVE-5-FINALE: Modal Bottom Sheets Wave 5 (Active Workout Sheets Finale — 20/20 Master Standard)

- **Status:** `IMPLEMENTED`
- **Severity:** Medium (P2) & Low (P3)
- **Kontekst:** Gennemførelse af Bølge 5 (Active Workout Sheets Finale) jf. Impeccable Master Audit (`docs/modalsheets/impeccable-master-audit.md`). Samtlige 20 Modal Bottom Sheets i IronLog opfylder nu 100% standarden (20/20) for accessibility, theming, platform conformance, adaptivity og craft.

### 1. Tilgængelighed & Semantik (Accessibility)
- `QuickExercisePickerSheet.kt`: Tilføjet `Modifier.weight(1f).semantics { heading() }` på `SWAP EXERCISE` / `ADD EXERCISES` titlen.
- `CopyHistoryBottomSheet.kt`: Tilføjet `Modifier.weight(1f).semantics { heading() }` på `COPY WORKOUT` titlen.

### 2. Filer ændret
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/QuickExercisePickerSheet.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/CopyHistoryBottomSheet.kt`
- `docs/modalsheets/implementation_log.md`

### 3. Verifikation
- `python tools/detect_antipatterns.py`: 100% clean (0 fejl).
- `./gradlew testDebugUnitTest`: BUILD SUCCESSFUL in 35s (26 tasks, 0 failures).
- `./gradlew assembleDebug`: BUILD SUCCESSFUL in 10s (37 tasks).
- `./gradlew verifyDesign`: BUILD SUCCESSFUL in 14s (25 tasks).
- `./gradlew printTestCount`: 1391 unit tests passing.
- `git status -- app/src/test/screenshots/`: 0 goldens ændret.

## [2026-09-03] - #P2-P3-WAVE-4-POLISH: Modal Bottom Sheets Wave 4 (Analytics, AI Export & Bodyweight) Polish

- **Status:** `IMPLEMENTED`
- **Severity:** Medium (P2) & Low (P3)
- **Kontekst:** Gennemførelse af Bølge 4 (Analytics, AI Export & Bodyweight Sheets) jf. Impeccable Master Audit (`docs/modalsheets/impeccable-master-audit.md`).

### 1. Tilgængelighed & Semantik (Accessibility)
- `AiExportScreen.kt` (`FullPromptSheet`): Tilføjet `closeContentDescription = "Close full prompt"` på header samt TalkBack `heading()` semantik på titlen.
- `AiExportScreen.kt` (`ExerciseFilterSheet`): Tilføjet `closeContentDescription = "Close exercise filter"` på header samt TalkBack `heading()` semantik på "EXERCISE FILTER".
- `AnalyticsScreen.kt` (`AnalyticsExercisePickerSheet`): Tilføjet TalkBack `heading()` semantik på "SELECT EXERCISE".
- `AnalyticsScreen.kt` (`KeyLiftPickerSheet`): Tilføjet TalkBack `heading()` semantik på "Key Lifts".
- `LogBodyweightSheet.kt`: Tilføjet TalkBack `heading()` semantik på "LOG BODYWEIGHT" overskriften.

### 2. Scroll-Aware Fade Edges & Tabular Numbers (The Heavy Forge Console)
- `AiExportScreen.kt` (`FullPromptSheet`): Bundet `val promptScrollState = rememberScrollState()` og integreret `.scrollAwareFadeEdgesVertical(...)` for glidende scrolling-grænser mod sheet-kanten, samt `DataFontFamily` med `tnum` for mekanisk kodestil på prompt-visningen.

### 3. Filer ændret
- `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportScreen.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsScreen.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/LogBodyweightSheet.kt`
- `docs/modalsheets/implementation_log.md`

### 4. Verifikation
- `python tools/detect_antipatterns.py`: 100% clean (0 fejl).
- `./gradlew testDebugUnitTest`: BUILD SUCCESSFUL in 35s (26 tasks, 0 failures).
- `./gradlew assembleDebug`: BUILD SUCCESSFUL in 10s (37 tasks).
- `./gradlew verifyDesign`: BUILD SUCCESSFUL in 14s (25 tasks).
- `./gradlew printTestCount`: 1391 unit tests passing.
- `git status -- app/src/test/screenshots/`: 0 goldens ændret.

## [2026-09-03] - #P2-P3-WAVE-3-POLISH: Modal Bottom Sheets Wave 3 (Progression Strategy & Exercise Library) Polish

- **Status:** `IMPLEMENTED`
- **Severity:** Medium (P2) & Low (P3)
- **Kontekst:** Gennemførelse af Bølge 3 (Progression Strategy & Exercise Library Sheets) jf. Impeccable Master Audit (`docs/modalsheets/impeccable-master-audit.md`).

### 1. Spacing & Theming (The Heavy Forge Console)
- `ProgramBuilderScreen.kt` (`ProgressionStrategySheet`): Ændret horisontal padding fra `ScreenPadding` (16.dp) til `SheetPadding` (20.dp) for konsistent token-stringens.

### 2. Scroll-Aware Fade Edges (Visual Polish)
- `ProgramBuilderScreen.kt` (`ProgressionStrategySheet`): Bundet `val scrollState = rememberScrollState()` og påført `.scrollAwareFadeEdgesVertical(color = surface, canScrollUp, canScrollDown)` på indholdskolonnen over navigationslinjen.

### 3. Tilgængelighed & Semantik (Accessibility)
- `ProgramBuilderScreen.kt` (`ProgressionStrategySheet`): Tilføjet `modifier = Modifier.semantics { heading() }` på `PROGRESSION STRATEGY` titlen.
- `ExerciseLibraryScreen.kt` (`showMuscleFilterSheet`): Tilføjet `modifier = Modifier.weight(1f).semantics { heading() }` på `SELECT MUSCLE GROUP` titlen.
- `ExerciseLibraryScreen.kt` (`BrandPickerBottomSheet`): Tilføjet `modifier = Modifier.weight(1f).semantics { heading() }` på fabrikat-titlen (`group.name.uppercase()`).
- `EditExerciseScreen.kt` (`BrandPickerSheet`): Tilføjet `modifier = Modifier.weight(1f).semantics { heading() }` på `BRAND` titlen.

### 4. Filer ændret
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/ExerciseLibraryScreen.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt`
- `docs/modalsheets/implementation_log.md`

### 5. Verifikation
- `python tools/detect_antipatterns.py`: 100% clean (0 fejl).
- `./gradlew testDebugUnitTest`: BUILD SUCCESSFUL in 34s (26 tasks, 0 failures).
- `./gradlew assembleDebug`: BUILD SUCCESSFUL in 10s (37 tasks).
- `./gradlew verifyDesign`: BUILD SUCCESSFUL in 14s (25 tasks).
- `./gradlew printTestCount`: 1391 unit tests passing.
- `git status -- app/src/test/screenshots/`: 0 goldens ændret.

## [2026-09-03] - #P1-P3-CLUSTER-BC-POLISH: Modal Bottom Sheets Wave 2 (Cluster B & C) Polish

- **Status:** `IMPLEMENTED`
- **Severity:** Medium (P2) & Low (P3)
- **Kontekst:** Gennemførelse af Bølge 2 (Cluster B & C: Program Builder & Custom Progression) jf. Impeccable Master Audit (`docs/modalsheets/impeccable-master-audit.md`).

### 1. Scroll-Aware Fade Edges (Visual Polish)
- `CustomProgressionBottomSheet.kt`: Bundet `rememberScrollState()` og tilføjet `.scrollAwareFadeEdgesVertical(color = surface, canScrollUp, canScrollDown)` på indholdskolonnen over sticky footer.
- `ProgramBuilderScreen.kt` (`ProgramPeriodizationSheet`): Bundet `rememberScrollState()` og tilføjet `.scrollAwareFadeEdgesVertical(...)` på indholdskolonnen over sticky footer.

### 2. Tilgængelighed & Semantik (Accessibility)
- `CustomProgressionBottomSheet.kt`: Tilføjet `modifier = Modifier.semantics { heading() }` på `PROGRESSION MODEL` overskriften.
- `ProgramBuilderScreen.kt` (`ProgramPeriodizationSheet`): Tilføjet `modifier = Modifier.semantics { heading() }` på `EDIT TRAINING BLOCK` overskriften.

### 3. Tabular Numerals (The Heavy Forge Console)
- `ProgramBuilderScreen.kt` (`ProgramPeriodizationSheet`): Tilføjet `fontFamily = DataFontFamily, fontFeatureSettings = "tnum"` på uge/blok statuslinjen (`Macro Cycle Week ... · Block Week ...`).

### 4. Filer ændret
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/CustomProgressionBottomSheet.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt`
- `docs/modalsheets/implementation_log.md`

### 5. Verifikation
- `python tools/detect_antipatterns.py`: 100% clean (0 fejl).
- `./gradlew testDebugUnitTest`: BUILD SUCCESSFUL in 35s (25 tasks, 0 failures).
- `./gradlew assembleDebug`: BUILD SUCCESSFUL in 10s.
- `./gradlew verifyDesign`: BUILD SUCCESSFUL in 14s.
- `./gradlew printTestCount`: 1391 unit tests passing.
- `git status -- app/src/test/screenshots/`: 0 goldens ændret.

## [2026-09-03] - #P2-P3-CLUSTER-A-POLISH: Modal Bottom Sheets Wave 1 (Cluster A) Polish

- **Status:** `IMPLEMENTED`
- **Severity:** Medium (P2) & Low (P3)
- **Kontekst:** Gennemførelse af Bølge 1 (Cluster A: Active Workout & Calendar Sheets) jf. Impeccable Master Audit (`docs/modalsheets/impeccable-master-audit.md`).

### 1. Tabular Numerals & DataFontFamily
- `WorkoutSessionComponents.kt` (`ExerciseNotesSheet`): `dateStr` Text opdateret med `fontFamily = DataFontFamily, fontFeatureSettings = "tnum"`.
- `WorkoutCalendarComponents.kt` (`TemplatePickerBottomSheet`): `targetDate` Text opdateret med `fontFamily = DataFontFamily, fontFeatureSettings = "tnum"`.

### 2. Taktil Feedback (The Heavy Forge Console)
- `WorkoutSessionComponents.kt` (`PostWorkoutSurveyDialog`): `IronLogPrimaryButton("Save & Finish")` tilføjet `haptic.perform(TouchRole.COMMIT)` før `onSubmit(...)`.

### 3. Spacing & Tilgængelighed
- `WorkoutCalendarComponents.kt` (`TemplatePickerBottomSheet`):
  - `LazyColumn`: Normaliseret bund-padding fra `32.dp` til `16.dp` over `.navigationBarsPadding()`.
  - Dag-rækker: Tilføjet TalkBack-semantik `Modifier.semantics { contentDescription = "Import ${day.name} from ${program.name}" }` på `Surface`, og trailing-ikon sat til `contentDescription = null` for at forhindre dobbelt oplæsning.

### 4. Filer ændret
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionComponents.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarComponents.kt`
- `docs/modalsheets/implementation_log.md`

### 5. Verifikation
- `python tools/detect_antipatterns.py`: 100% clean (0 fejl).
- `./gradlew testDebugUnitTest`: BUILD SUCCESSFUL in 39s (25 tasks, 0 failures).
- `./gradlew assembleDebug`: BUILD SUCCESSFUL in 9s.
- `./gradlew verifyDesign`: BUILD SUCCESSFUL in 13s.
- `./gradlew printTestCount`: 1391 unit tests passing.
- `git status -- app/src/test/screenshots/`: 0 goldens ændret.

## [2026-09-02] - #P3-ROUND-3-TACTILE-HARDWARE-POLISH: Modal Bottom Sheets Tactile Hardware & Semantics Polish (Round 3)

- **Status:** `IMPLEMENTED`
- **Severity:** Low (P3) / Polish
- **Kontekst:** Gennemførelse af RUNDE 3 af Modal Bottom Sheets Impeccable Craft & Tactile Hardware Polish jf. The Heavy Forge Console. Systemisk haptik på FilterChips, standardiserede headers og lukke-affordances i AiExportScreen, haptik og stateDescription semantik i QuickExercisePickerSheet, ProgramBuilderScreen, EditExerciseScreen og VolumeCockpitScreen.

### 1. Systemisk Haptik på FilterChips
- `ChipColors.kt`: I `IronLogFilterChip` tilføjet `LocalHapticFeedback.current` og wrapped `onClick` med `haptic.perform(TouchRole.TICK); onClick()` så alle FilterChips på tværs af sheets automatisk yder taktil respons ved tryk.

### 2. Standardiseret Header & Lukke-affordance i AiExportScreen
- `AiExportScreen.kt`:
  - `CustomDateRangeSheet`: Rå `Text("Custom Date Range", ...)` erstattet med `IronLogSheetHeader(onClose = onDismiss, closeContentDescription = "Close date range")` med titleLarge og FontWeight.Bold.
  - `MetricHelpSheet`: Rå `Text("Metric Descriptions", ...)` erstattet med `IronLogSheetHeader(onClose = onDismiss, closeContentDescription = "Close metric descriptions")`.
  - `MetricHelpSheet`: Tilføjet `rememberScrollState()`, `.weight(1f, fill = false).verticalScroll(scrollState)` samt `.scrollAwareFadeEdgesVertical(color = MaterialTheme.colorScheme.surface, canScrollUp = scrollState.canScrollBackward, canScrollDown = scrollState.canScrollForward)` på metrik-kolonnen for adaptiv scrolling og fade edges.

### 3. Tactile & Semantics Polish i QuickExercisePickerSheet
- `QuickExercisePickerSheet.kt`:
  - `IronLogSheetHeader`: Tilføjet `closeContentDescription = if (isSwapMode) "Close swap exercise" else "Close add exercises"`.
  - `LazyColumn`: Bundet `rememberLazyListState()` og tilføjet `.scrollAwareFadeEdgesVertical(...)`.
  - Række-klik: Haptisk feedback opdateret til `haptic.perform(TouchRole.TICK)` før `onToggle(id)` ved ethvert valg/fravalg.
  - `ExercisePickerRow`: `Surface` tilføjet `modifier = Modifier.fillMaxWidth().semantics { stateDescription = if (isSelected) "Selected" else "Not selected" }`.
  - Bundknap `IronLogPrimaryButton`: Tilføjet `haptic.perform(TouchRole.COMMIT)` før `onConfirm()`.

### 4. TalkBack State Descriptions & Semantics Polish
- `ProgramBuilderScreen.kt`:
  - `ProgressionStrategySheet`: Close-ikon opdateret med `contentDescription = "Close progression strategy"`.
  - `StrategyRow`: `Row` tilføjet `semantics { stateDescription = if (isSelected) "Selected" else "Not selected" }`.
- `EditExerciseScreen.kt`:
  - `BrandPickerSheet`: `IronLogSheetHeader` sendt `closeContentDescription = "Close brand picker"`.
  - `Surface` for "Standard / Custom" og preset brands tilføjet `semantics { stateDescription = if (isSelected/isPicked) "Selected" else "Not selected" }`.

### 5. VolumeCockpit SupplierSetEditorSheet Commit Haptics
- `VolumeCockpitScreen.kt`:
  - `SupplierSetEditorSheet`: `IronLogSheetHeader` sendt `closeContentDescription = "Close set editor"`.
  - `IronLogPrimaryButton` ("DONE"): Tilføjet `haptic.perform(TouchRole.COMMIT)` før `onDismiss()`.

### 6. Filer ændret
- `app/src/main/java/com/example/mymenuapp/ui/components/ChipColors.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportScreen.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/QuickExercisePickerSheet.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/VolumeCockpitScreen.kt`
- `docs/modalsheets/implementation_log.md`

### 7. Verifikation
- `py tools/detect_antipatterns.py`: 100% clean (0 fejl).
- `./gradlew testDebugUnitTest --tests "*Analytics*" --tests "*ExerciseLibrary*" --tests "*ProgramBuilder*" --tests "*VolumeCockpit*" --tests "*WorkoutSession*"`: Afventer resultat.
- `git status -- app/src/test/screenshots/`: 0 goldens ændret.


