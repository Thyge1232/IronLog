# Impeccable Native Audit: Modal Bottom Sheets (IronLog)

Dette er en 5D teknisk auditering af samtlige 20 Modal Bottom Sheets i IronLog. Vurderingen er baseret på referencen `audit.native.md` og system-specifikationen "The Heavy Forge Console".

## Audit Health Score

| # | Dimension | Score | Key Finding |
|---|-----------|-------|-------------|
| 1 | Accessibility | 2 | Manglende touch-target (min 48dp) og TalkBack labels på ad-hoc lukkeknapper |
| 2 | Performance | 1 | `Column` med `verticalScroll` anvendes frem for `LazyColumn` til uendelige lister (jank) |
| 3 | Appearance & Theming | 3 | Stringent farvepalet, men inkonsistente padding-konstanter |
| 4 | Platform Conformance | 2 | Manglende insets (`navigationBarsPadding()`) i flere sheets |
| 5 | Adaptivity | 2 | `skipPartiallyExpanded` udelades lokalt, hvilket bryder den mekaniske sheet-adfærd |
| **Total** | | **10/20** | **Acceptable (significant work needed)** |

### Platform Conformance Verdict
**Fail.** IronLog's bund-sheets læses for det meste som et fuldblods native-app fundament, men overtræder kant-til-kant principper (Edge-to-Edge). Appen bruger flere steder hardcoded `padding(bottom = 32.dp)` som "falsk bund", i stedet for reelle `navigationBarsPadding()` / `imePadding()`. Resultatet er layout-klipning og uforudsigelig rendering på tværs af foldables, tablets og standardtelefoner.

### Executive Summary
- Audit Health Score: **10/20** (Acceptable)
- Total issues found: 5 (P0: 0, P1: 2, P2: 2, P3: 1)
- Top critical issues:
  1. Main-thread jank forårsaget af `Column` med `verticalScroll` frem for `LazyColumn` i datatunge ark.
  2. Manglende system-insets (`navigationBarsPadding`) forårsager bund-klipning på enheder med system-navigation.
  3. UI-afvigelse på `AiExportScreen`, der mangler `skipPartiallyExpanded = true`.
- Recommended next steps: Kør adapt og optimize passes på de mest kritiske ark.

## Detailed Findings by Severity

**[P1] Main-thread jank i lister med mange elementer**
- **Location**: `ProgramBuilderScreen.kt` (linje 2296) og `CustomProgressionBottomSheet.kt`
- **Category**: Performance
- **Impact**: Når der oprettes mange "Exercise Slots" eller progression rules, skaber `Column` + `verticalScroll` main-thread block, der taber frames, da alle views instantieres samtidig, frem for virtualiseret.
- **Guideline**: Unvirtualized lists
- **Recommendation**: Omskriv `Column` med `.verticalScroll(rememberScrollState())` til `LazyColumn` for data-lister.
- **Suggested command**: `$impeccable optimize`

**[P1] Manglende navigation bars insets**
- **Location**: `VolumeCockpitScreen.kt` (linje 734) og dele af `AiExportScreen.kt`
- **Category**: Platform Conformance
- **Impact**: Bundens UI risikerer at skjules bag operativsystemets bund-navigation/hjem-bjælke. De anvender `padding(bottom = 24.dp)` eller `32.dp` uden rigtig inset-håndtering.
- **Guideline**: Inset violations (Under the home indicator)
- **Recommendation**: Erstat eller suppler bunden med `.navigationBarsPadding()`.
- **Suggested command**: `$impeccable adapt`

**[P2] `skipPartiallyExpanded` bryder det mekaniske flow**
- **Location**: `AiExportScreen.kt` (linje 259)
- **Category**: Adaptivity
- **Impact**: Arket stopper midt på skærmen (halv højde). På en app som IronLog, hvor alt skal føles lynhurtigt og præcist, ødelægger det det taktile flow at et ark kun åbner halvt, især med meget tekst.
- **Guideline**: Broken system gestures / Adaptivity
- **Recommendation**: Indsæt `sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)`.
- **Suggested command**: `$impeccable polish`

**[P2] Ad-hoc Headings bryder standardkomponent-reglen**
- **Location**: `MuscleTargetEditorSheet.kt` (linje 144)
- **Category**: Accessibility / Appearance
- **Impact**: Arket bruger en rå `Row` med `verticalAlignment = Alignment.Top` i stedet for `IronLogSheetHeader`. Dette bryder tilgængeligheds-rækkefølgen og gør lukkeknappens touch-target uforudsigeligt.
- **Guideline**: Touch targets & Component Normalization
- **Recommendation**: Udskift den rå `Row` med standardkomponenten `IronLogSheetHeader`.
- **Suggested command**: `$impeccable harden`

**[P3] Vildtvoksende Padding Konstanter**
- **Location**: På tværs af de 20 ark (bl.a. `ExerciseLibraryScreen.kt` vs `VolumeCockpitScreen.kt`)
- **Category**: Appearance & Theming
- **Impact**: Der skiftes konsekvent mellem `SheetPadding`, `DialogPadding` og `ScreenPadding` til horisontal padding. Selv om forskellen visuelt kan være lille, bryder det system-reglen om konsekvent `16.dp` polstring ("The Heavy Forge").
- **Guideline**: Theming consistency
- **Recommendation**: Ensret til `ScreenPadding` eller `SheetPadding` systematisk.
- **Suggested command**: `$impeccable layout`

## Patterns & Systemic Issues
- **Unvirtualized Scrolling**: Man har prioriteret nem layout-bygning (`Column` + `verticalScroll`) over performance, hvilket vil ramme 60/120Hz-oplevelsen når datamængden i en brugers træningshistorik vokser.
- **Manuel Inset-gætteri**: I stedet for eksplicit `navigationBarsPadding()`, gættes bunden med `.padding(bottom = 24.dp)` adskillige steder.

## Positive Findings
- **Kompromisløs farvepalet**: M3's indbyggede `surfaceContainerLow` (som er blød) bliver med stor selvdisciplin overskrevet af `MaterialTheme.colorScheme.surface` for at bevare det industrielle The Heavy Forge look.
- **Impeccable Header**: Den konsekvente brug af `IronLogSheetHeader` (med få undtagelser) viser et stærkt designsystem, der prioriterer tydeligt hierarki.

## Recommended Actions

1. **[P1] `$impeccable optimize`**: Omskriv store `Column`+`verticalScroll` lister til `LazyColumn` i ProgramBuilderScreen og CustomProgressionBottomSheet.
2. **[P1] `$impeccable adapt`**: Tilføj `navigationBarsPadding()` til alle sheets uden det.
3. **[P2] `$impeccable harden`**: Ensret `IronLogSheetHeader` på `MuscleTargetEditorSheet`.
4. **[P2] `$impeccable polish`**: Fix `skipPartiallyExpanded` og horisontale padding konstanter tværs over sheets.

> You can ask me to run these one at a time, all at once, or in any order you prefer.
>
> Re-run `$impeccable audit` after fixes to see your score improve.
