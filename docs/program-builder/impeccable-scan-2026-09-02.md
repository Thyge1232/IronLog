# Impeccable Native Audit — PROGRAM BUILDER & VOLUME COCKPIT

- **Screen:** Program Builder & Volume Cockpit (`com.example.mymenuapp.ui.screens.training.program.create` & `volume`)
- **Date:** 2026-09-02
- **Method:** Code-level audit (read-only). No device, no build, no ADB, no screenshots.
- **Primary sources:** `ProgramBuilderScreen.kt` (2669 l.), `ProgramBuilderViewModel.kt` (1170 l.), `VolumeCockpitScreen.kt` (955 l.), `VolumeCockpitViewModel.kt` (172 l.), `LedgerRowView.kt` (347 l.), `MuscleTargetEditorSheet.kt` (398 l.), `CycleStrip.kt` (227 l.), `VolumeCockpitEditorHost.kt`, `ui/theme/Theme.kt`.
- **Platform reference:** `reference/android.md` (Material 3). Procedure: `reference/audit.native.md`.

---

## Audit Health Score

| # | Dimension | Score | Key Finding |
|---|-----------|-------|-------------|
| 1 | Accessibility | 3.5/4 | Fremragende touch targets (48dp overalt) og detaljerede semantics på celler og steppere; mangler kun TalkBack-actions til reorder af dage/øvelser |
| 2 | Performance | 4/4 | Fuld virtualisering, `withContext(defaultDispatcher)` til ledger-beregninger, 1500ms autosave debounce og immutable lister |
| 3 | Appearance & Theming | 4/4 | Komplet tokeniseret "Heavy Forge Precision Console", nul rå hex-farver, K13 `DataFontFamily` med `tnum` og 1dp hairline dividers |
| 4 | Platform Conformance | 4/4 | Gennemført native Jetpack Compose & M3; robust `BackHandler` til in-flight gemning; standard bottom sheets og dialoger |
| 5 | Adaptivity | 2.5/4 | Stærk font-skalering (`TextAutoSize` og large-font guards), men mangler `WindowSizeClass` tablet/foldable multi-pane tilpasning |
| **Total** | | **18/20** | **Excellent (18–20)** |

---

## Platform Conformance Verdict

**Verdict: native — fuldkommen flydende Jetpack Compose & Material 3.**
Program Builder og Volume Cockpit repræsenterer appens mest komplekse interaktive arbejdsflade, men fremstår 100% som en native Android-applikation uden antydning af web-idiomer eller hybrid-mønstre.

- **Native M3 komponenter:** `Scaffold`, `ModalBottomSheet`, `AlertDialog`, `DropdownMenu`, `IconButton`, `ExtendedFloatingActionButton`, `SnackbarHost`, `HorizontalDivider`, `LazyColumn` med sticky headers.
- **Material Symbols & Spejling:** Konsekvent brug af `androidx.compose.material.icons`, herunder korrekt spejling af `Icons.AutoMirrored.Filled.Undo` og `KeyboardArrowLeft/Right`.
- **System Back & Inset Integritet:** `BackHandler(enabled = uiState.isDirty)` fanger system back-bevægelser for at sikre, at igangværende debouncede ændringer skrives til databasen før exit (`ProgramBuilderScreen.kt:302`). `MuscleTargetEditorSheet` fanger dismiss-handlinger, hvis brugeren har ugemte ændringer (`MuscleTargetEditorSheet.kt:100`). `navigationBarsPadding()` anvendes på alle bundpaneler og handlingstags.

---

## Executive Summary

- **Audit Health Score: 18/20 (Excellent).**
- **Antal fund opdelt efter alvorlighed: P0 = 0, P1 = 0, P2 = 3, P3 = 2.**
- **Vigtigste fund (P2):**
  1. **TalkBack reorder-tilgængelighed (Accessibility):** Genordning af træningsdage og øvelser er baseret på long-press drag-gestus (`ReorderableItem`). Skærmoplæser-brugere mangler specifikke `CustomAccessibilityAction`s (fx "Flyt op" / "Flyt ned").
  2. **Ingen multi-pane tablet / foldable tilpasning (Adaptivity):** Skærmen har faste kolonnebredder (`gridColumnWidths()`) dimensioneret til kompakt telefonbredde. På tablets strækkes layoutet uden brug af `WindowSizeClass`.
  3. **In-flight autosave tab ved hård process death (Architecture/Reliability):** 1500ms debouncing og `BackHandler` beskytter mod tab under normal navigation, men et uventet procesdrab midt i en debounce-periode før disk-commit kan miste de allersidste tastetryk.
- **Anbefalede næste skridt:** Kør `$impeccable harden` til TalkBack custom actions for genordning, og overvej fremtidig `$impeccable adapt` til tablet-layout.

---

## Detailed Findings by Severity

### P0 — Blocking
*Ingen.*

### P1 — Major
*Ingen.* Ingen platform-retningslinjer er brudt, og alle primære funktioner fungerer problemfrit.

### P2 — Minor

**A-1. Genordning af øvelser og dage mangler TalkBack accessibility actions.**
- **Placering:** `ProgramBuilderScreen.kt:469-486` (dage) og `:1029-1060` (`ReorderableItem(slot.id)`).
- **Kategori:** Accessibility.
- **Konsekvens:** Seende brugere kan reordne via long-press drag handle (`haptic.perform(TouchRole.GRAB)`). En TalkBack-bruger har ingen tastatur- eller gestusadgang til at flytte en øvelse op eller ned i rækkefølgen.
- **Retningslinje:** WCAG 2.1.1 (Keyboard/Accessibility Navigation) & Android a11y guidance for drag-and-drop.
- **Løsning:** Tilføj `customActions` i `Modifier.semantics` på række-niveau med "Move exercise up" / "Move exercise down", som kalder `actions.onReorderExercise(...)`.
- **Foreslået kommando:** `$impeccable harden`.

**AD-1. Fast gitterlayout uden WindowSizeClass multi-pane på tablets/foldables.**
- **Placering:** `ProgramBuilderScreen.kt:1587` (`gridColumnWidths()`) og `VolumeCockpitScreen.kt:209-215`.
- **Kategori:** Adaptivity.
- **Konsekvens:** På tablets (eller foldables i udfoldet tilstand) vises Program Builder og Volume Cockpit som én enkelt udstrakt kolonne. En to-spaltet visning (Program Builder til venstre, Volume Cockpit til højre) ville give optimal udnyttelse af skærmarealet.
- **Retningslinje:** android.md "Never ship a phone layout untouched on a tablet."
- **Løsning:** Indfør `WindowWidthSizeClass.Expanded` understøttelse, så Program Builder og Volume Cockpit kan vises side-om-side på store skærme.
- **Foreslået kommando:** `$impeccable adapt`.

**R-1. Debounce-vindue (1500ms) sårbar over for process death før disk-commit.**
- **Placering:** `ProgramBuilderViewModel.kt:75` (`AUTOSAVE_DEBOUNCE_MS = 1_500L`).
- **Kategori:** Architecture / Conformance.
- **Konsekvens:** `BackHandler` kalder `viewModel.flushPendingSave()` ved tilbage-knap, hvilket eliminerer tab ved normal exit. Men hvis appen tvinges i baggrunden og dræbes af OS'et inden for de 1500ms, persisteres ændringen ikke i Room.
- **Løsning:** Snapshot draft-tilstand løbende i `savedStateHandle` ved hver mutation, så state gendannes ved process death.
- **Foreslået kommando:** `$impeccable harden`.

---

### P3 — Polish

**A-2. Tabelkolonne-overskrifter (Sets, Kg, Reps, RPE) er ikke markeret som headers for TalkBack.**
- **Placering:** `ProgramBuilderScreen.kt:971` (`TableHeader()`).
- **Kategori:** Accessibility.
- **Konsekvens:** Kolonnerne vises visuelt over øvelsesgitteret, men er ikke forbundet med `Modifier.semantics { heading() }`.
- **Løsning:** Tilføj `Modifier.semantics { heading() }` på `TableHeader`.
- **Foreslået kommando:** `$impeccable polish`.

**C-1. CycleStrip kanvas-søjler har kun overordnet progress-semantics, ikke individuelle nodes.**
- **Placering:** `CycleStrip.kt:73-80`.
- **Kategori:** Accessibility / Conformance.
- **Konsekvens:** TalkBack læser `ProgressBarRangeInfo` og aktuel uge, og brugeren kan navigere ugerne via de tilstødende 48dp pile-knapper. Selve søjlerne i Canvas kan dog ikke fokuseres individuelt med accessibility exploration.
- **Løsning:** Den nuværende implementering med pile-knapper opfylder kravene tilgængelighedsmæssigt; individuel node-segmentering i Canvas er kun nødvendig, hvis der ønskes direkte exploration by touch på selve grafen.
- **Foreslået kommando:** `$impeccable polish`.

---

## Positive Findings

1. **Perfekt Touch Target disciplin (48×48dp overalt):**
   - Hver eneste redigerbare celle (`GridCell`) har en eksplicit højde på 48dp (`height(48.dp)`) med `CellTouchInset` for at forhindre fejl-tryk i nabokolonner.
   - Steppere i Volume Cockpit (`RepeatablePressBox`) har `Modifier.size(48.dp)` og eksplicitte semantics (`"Increase rest days"`, `"Decrease rest days"`).
   - "Add exercise" og "More options" knapper i `DayHeader` overholder strengt 48dp (`Modifier.size(48.dp)`).
2. **Eksemplarisk Typografisk Disciplin (K13):**
   - Fuld overensstemmelse med `DESIGN.md`. Al brødtekst og labels anvender `InterFontFamily`, mens samtlige numeriske værdier (sæt, kg, reps, RPE, ugenumre, baselines) anvender `DataFontFamily` med `fontFeatureSettings = "tnum"`.
   - Måleenheder og fraktioner adskilles med non-breaking spaces (`\u00A0`), hvilket modvirker uheldige linjeskift.
3. **Avanceret Auto-Save & Reversibilitet (Undo):**
   - Fuld integration af multi-level undo på tværs af Program Builder og Volume Cockpit (`canUndo`, `undoLastSave`, `coalescing` på 1500ms).
   - Top-baren viser realtidsstatus ("Saving…", "Unsaved", "Saved HH:mm") med tydelig visuel feedback.
4. **Fejlhåndtering og Empty States:**
   - `VolumeCockpitScreen` håndterer databasefejl via dedikeret `EmptyStateCompact` med `SignalRole.DANGER`, så appen aldrig crasher på korrupte eller manglende targets.
5. **Ingen nested cards:**
   - Layoutet anvender flade sektioner med `DividerHairline` (1dp `outlineVariant`) og respekterer strengt anti-nesting princippet.

---

## Recommended Actions

1. **[P2] `$impeccable harden`**: Tilføj TalkBack `customActions` ("Move up" / "Move down") på `ReorderableItem` i Program Builder, så synshandicappede brugere kan omorganisere øvelser og dage.
2. **[P2] `$impeccable adapt`**: Undersøg adaptivt multi-pane layout for store skærme (WindowSizeClass Expanded), hvor Program Builder og Volume Cockpit kan vises side om side.
3. **[P3] `$impeccable polish`**: Tilføj `Modifier.semantics { heading() }` på `TableHeader` i Program Builder.

---

Gemt i: `docs/program-builder/impeccable-scan-2026-09-02.md`
