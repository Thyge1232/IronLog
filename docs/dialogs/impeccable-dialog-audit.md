# Impeccable 5D Master-Audit & UX Critique: Dialogbokse i IronLog

**Dato:** 2026-09-03  
**Status:** Baseline fastlagt  
**Reference-spec:** [DESIGN.md](file:///c:/IronLog/repo/DESIGN.md), [PRODUCT.md](file:///c:/IronLog/repo/PRODUCT.md), `.agents/skills/impeccable/reference/audit.native.md`

---

## 1. Executive Summary

En komplet auditering af samtlige dialogbokse i IronLog viser, at `IronLogConfirmDialog` (oprettet under en tidligere mønster-oprydning) dækker 21 call sites og har skabt solid ensartethed på bekræftelseshandlinger. Dog er der identificeret 4 klare drift-områder:

1. **Tilgængelighed (A11y)**: `IronLogConfirmDialog` og samtlige rå dialoger mangler `semantics { heading() }` på dialogens overskrift. TalkBack-brugere kan derfor ikke orientere sig eller springe direkte til dialogtitlen.
2. **Haptik ved afvisning**: Bekræftelsesknappen har `TouchRole.COMMIT`, men afvis- og lukkeknapperne mangler konsekvent `TouchRole.TICK`.
3. **Button Casing & Tekstafvigelser**: Nogle skærme bruger Title-case eller Sentence-case (`"Discard"`, `"Reset"`, `"Jump"`, `"Close"`, `"Cancel"`), mens Heavy Forge Console-standarden foreskriver streng **UPPERCASE** (`"DISCARD"`, `"RESET"`, `"JUMP"`, `"CLOSE"`, `"CANCEL"`).
4. **Platform Locale & DatePickers**: Material3 `DatePickerDialog` opretter sit eget Compose-vindue. `AiExportScreen` manglede engelsk `CompositionLocalProvider` både uden for og inden i dialogen, hvilket forårsager blandet dansk/engelsk interface på danske enheder.
5. **U-migreret Confirm Dialog**: `AiExportScreen.kt:357` (Privacy Consent) er en rå `AlertDialog`, der bør migreres til `IronLogConfirmDialog(destructive = false)`.

---

## 2. Dialog Scorecard (0–20 Point)

Hver dialog bedømmes på 5 dimensioner (hver 0–4 point):

- **A11y (0-4)**: TalkBack overskrift, touch targets $\ge 48$dp, semantik.
- **Theme (0-4)**: The Heavy Forge Console tokens, strikt UPPERCASE på knaplabels, ingen rå farver.
- **Haptic (0-4)**: `TouchRole.COMMIT` på bekræft, `TouchRole.TICK` på afvis/luk.
- **Data (0-4)**: `DataFontFamily` og tabular numbers (`tnum`) på tal, formler og datoer.
- **Conf (0-4)**: Dismiss-guards, IME Done action, locale isolation.

| #   | Dialog / Placering                                | A11y | Theme | Haptic | Data | Conf |   Total   | Hovedmangel                                        |
| --- | ------------------------------------------------- | :--: | :---: | :----: | :--: | :--: | :-------: | :------------------------------------------------- |
| 1   | `IronLogConfirmDialog` (Kerne, 21 call sites)     |  2   |   4   |   3    |  4   |  4   | **17/20** | Mangler `heading()` på titel & `TICK` på dismiss   |
| 2   | `AiExportScreen:357` (Privacy Consent Dialog)     |  2   |   3   |   1    |  4   |  3   | **13/20** | Rå `AlertDialog`, mangler commit-haptic            |
| 3   | `WorkoutSessionComponents:1768` (Advance Week)    |  3   |   4   |   4    |  4   |  4   | **19/20** | Mangler `heading()` på titel                       |
| 4   | `ProgramBuilderScreen:1403` (Rename Day)          |  2   |   4   |   3    |  4   |  4   | **17/20** | Mangler `heading()` på titel & commit haptic       |
| 5   | `TrainingProgramListScreen:500` (Rename Program)  |  2   |   4   |   4    |  4   |  4   | **18/20** | Mangler `heading()` på titel                       |
| 6   | `ProgramBuilderScreen:1850` (Backoff Sets Info)   |  2   |   4   |   3    |  4   |  4   | **17/20** | Mangler `heading()` på titel                       |
| 7   | `VolumeCockpitScreen:660` (Target Calculation)    |  2   |   3   |   2    |  4   |  4   | **15/20** | Title-case `"Close"`, mangler `heading()` & haptik |
| 8   | `WorkoutCalendarScreen:857` (Jump to Date)        |  2   |   3   |   2    |  4   |  4   | **15/20** | Mixed-case `"Jump"`/`"Cancel"`, mangler haptik     |
| 9   | `AiExportScreen:706/713` (Date Range Pickers)     |  2   |   3   |   1    |  4   |  2   | **12/20** | Mangler engelsk locale, mixed-case `"Cancel"`      |
| 10  | `MuscleTargetEditorSheet:119/131` (Discard/Reset) |  2   |   3   |   3    |  4   |  4   | **16/20** | Mixed-case `"Discard"` & `"Reset"` i call sites    |

---

## 3. P0–P3 Fundkatalog

### [P1] Manglende Heading Semantik i `IronLogConfirmDialog` & Rå Dialoger

- **Evidens**:
  - `IronLogConfirmDialog.kt:54`: `title = { Text(title, fontWeight = FontWeight.Bold) }`
  - `ProgramBuilderScreen.kt:1405`: `title = { Text("Rename Day", fontWeight = FontWeight.Bold) }`
  - `TrainingProgramListScreen.kt:502`: `title = { Text("Rename Program", fontWeight = FontWeight.Bold) }`
  - `VolumeCockpitScreen.kt:671`: `title = { Text("Volume Target Calculation", fontWeight = FontWeight.Bold) }`
  - `ProgramBuilderScreen.kt:1860`: `title = { Text("Back-off sets", style = MaterialTheme.typography.titleSmall) }`
- **Konsekvens**: TalkBack-brugere kan ikke navigere til dialogtitlen som overskrift.
- **Rettelse**: Tilføj `modifier = Modifier.semantics { heading() }`.

### [P1] Locale Isolation på `AiExportScreen` DatePickers

- **Evidens**: `AiExportScreen.kt:706` og `713` instansierer `DatePickerDialog` uden `CompositionLocalProvider(LocalConfiguration provides ..., LocalContext provides ...)`.
- **Konsekvens**: På danske telefoner vises "Vælg dato" og danske månedsnavne i headeren, mens resten af appen er strikt engelsk.
- **Rettelse**: Wrap med engelsk configuration/context på samme måde som `WorkoutCalendarScreen.kt:847-850`.

### [P2] Knaptekster i Mixed-Case & Manglende Haptik

- **Evidens**:
  - `MuscleTargetEditorSheet.kt:122 & 134`: `confirmLabel = "Discard"` og `"Reset"` -> skal være `"DISCARD"` og `"RESET"`.
  - `VolumeCockpitScreen.kt:667`: `Text("Close")` -> skal være `"CLOSE"`.
  - `WorkoutCalendarScreen.kt:871 & 874`: `Text("Jump")` og `Text("Cancel")` -> skal være `"JUMP"` (med `TouchRole.COMMIT`) og `"CANCEL"` (med `TouchRole.TICK`).
  - `AiExportScreen.kt:708 & 716`: `Text("Cancel")` -> skal være `"CANCEL"` (med `TouchRole.TICK`) og `Text("OK")` (med `TouchRole.COMMIT`).

### [P2] Rå Confirm Dialog i `AiExportScreen.kt:357`

- **Evidens**: Rå `AlertDialog` til Privacy Consent uden brug af `IronLogConfirmDialog`.
- **Rettelse**: Migrér til `IronLogConfirmDialog(title = "Export Prompt", body = "Copies training data to clipboard.", confirmLabel = "CONTINUE", destructive = false)`.

---

## 4. Handlingsplan (Waves)

### Bølge 1: Kerne-Komponent, Casing & Lavthængende Frugter

1. `IronLogConfirmDialog.kt`: Tilføj `semantics { heading() }` og `TouchRole.TICK` på dismiss-knappen.
2. `MuscleTargetEditorSheet.kt`: Ret `"Discard"` og `"Reset"` til `"DISCARD"` og `"RESET"`.
3. `AiExportScreen.kt`: Migrér Privacy Consent til `IronLogConfirmDialog(destructive = false)`. Tilføj engelsk locale wrapper og UPPERCASE knapper på Fra/Til `DatePickerDialog`s.

### Bølge 2: Specialiserede Info- & Rollover-Dialoger

1. `VolumeCockpitScreen.kt` (`TargetCalculationInfoDialog`): Tilføj `heading()`, `"CLOSE"`, og `TouchRole.TICK`.
2. `ProgramBuilderScreen.kt` (`BackoffSetsInfoDialog`): Tilføj `heading()`.
3. `WorkoutSessionComponents.kt` (`AdvanceWeekDialog`): Tilføj `heading()`.

### Bølge 3: Input & DatePickers

1. `ProgramBuilderScreen.kt` (`RenameDayDialog`): Tilføj `heading()` og `TouchRole.COMMIT`.
2. `TrainingProgramListScreen.kt` (`RenameProgramDialog`): Tilføj `heading()`.
3. `WorkoutCalendarScreen.kt` (`JumpToDateDialog`): Tilføj `heading()`, `"JUMP"` med `TouchRole.COMMIT`, `"CANCEL"` med `TouchRole.TICK`.
