# Implementation Log: Dialogbokse Standardisering

Append-only log over arkitektoniske beslutninger, tilvalg, fravalg og gennemførte bølger i standardiseringen af dialogbokse i IronLog.

---

## Baseline

- **Audit-dokument**: [`docs/dialogs/impeccable-dialog-audit.md`](file:///c:/IronLog/repo/docs/dialogs/impeccable-dialog-audit.md)
- **Scope**: 1 kerne-komponent (`IronLogConfirmDialog`), 21 call sites, 1 rå confirm dialog, 5 specialiserede `AlertDialog`s, 3 `DatePickerDialog`s.

## [2026-09-03] - #P1-WAVE-4-STANDARDIZATION: 48dp Touch Targets across all Dialog Buttons

- **Status:** `IMPLEMENTED`
- **Severity:** High (P1)
- **Kontekst:** Løft af samtlige touch targets på knapper inden i `AlertDialog` og `DatePickerDialog` til minimum 48.dp (`SecondaryActionHeight`) jf. `DESIGN.md` og Master-Audit (`docs/dialogs/impeccable-dialog-audit.md`).

### 1. Tilgængelighed & Ergonomi (Accessibility / 48dp Touch Targets)

- `IronLogConfirmDialog.kt`:
  - `confirmButton` (`TextButton`): Tilføjet `modifier = Modifier.heightIn(min = SecondaryActionHeight)`.
  - `dismissButton`: Tilføjet `modifier = Modifier.heightIn(min = SecondaryActionHeight)` til både `FilledTonalButton` (emphasiseDismiss) og `TextButton`.
- `TrainingProgramListScreen.kt` (`RenameProgramDialog`):
  - `confirmButton` (`TextButton` "RENAME"): Tilføjet `modifier = Modifier.heightIn(min = SecondaryActionHeight)`.
  - `dismissButton` (`TextButton` "CANCEL"): Tilføjet `modifier = Modifier.heightIn(min = SecondaryActionHeight)`.
- `ProgramBuilderScreen.kt`:
  - `RenameDayDialog`: Tilføjet `modifier = Modifier.heightIn(min = SecondaryActionHeight)` til `confirmButton` ("SAVE") og `dismissButton` ("CANCEL").
  - `BackoffSetsInfoDialog`: Tilføjet `modifier = Modifier.heightIn(min = SecondaryActionHeight)` til `confirmButton` ("CLOSE").
- `WorkoutSessionComponents.kt` (`AdvanceWeekDialog` / `showAdvanceConfirm`):
  - `dismissButton` (`TextButton` "CANCEL"): Tilføjet `modifier = Modifier.heightIn(min = SecondaryActionHeight)` (confirm er allerede 48dp+ via `IronLogPrimaryButton`).
- `WorkoutCalendarScreen.kt` (`JumpToDateDialog`):
  - `confirmButton` (`TextButton` "JUMP"): Tilføjet `modifier = Modifier.heightIn(min = SecondaryActionHeight)`.
  - `dismissButton` (`TextButton` "CANCEL"): Tilføjet `modifier = Modifier.heightIn(min = SecondaryActionHeight)`.
- `AiExportScreen.kt` (`DatePickerDialog` x2):
  - Begge `confirmButton`s (`TextButton` "OK"): Tilføjet `modifier = Modifier.heightIn(min = SecondaryActionHeight)`.
  - Begge `dismissButton`s (`TextButton` "CANCEL"): Tilføjet `modifier = Modifier.heightIn(min = SecondaryActionHeight)`.

### 2. Filer ændret

- `app/src/main/java/com/example/mymenuapp/ui/components/IronLogConfirmDialog.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/TrainingProgramListScreen.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionComponents.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarScreen.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportScreen.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/VolumeCockpitScreen.kt` (fjernelse af pre-existing duplikerede/konfliktende imports)
- `docs/dialogs/impeccable-dialog-audit.md`
- `docs/dialogs/implementation_log.md`

### 3. Verifikation

- `python tools/detect_antipatterns.py`: 100% clean (0 fejl).
- Bevaret al haptik, TalkBack `heading()`, UPPERCASE formatering og dismiss logik uændret.

## [2026-09-03] - #P1-P2-WAVE-3-STANDARDIZATION: Input Dialogs & Jump to Date Pickers

- **Status:** `IMPLEMENTED`
- **Severity:** High (P1) & Medium (P2)
- **Kontekst:** Gennemførelse af Bølge 3 (Finale) jf. Master-Audit (`docs/dialogs/impeccable-dialog-audit.md`).

### 1. Tilgængelighed & Semantik (Accessibility)

- `ProgramBuilderScreen.kt` (`RenameDayDialog`): Tilføjet TalkBack `modifier = Modifier.semantics { heading() }` på titlen, samt `TouchRole.TICK` haptisk feedback på `onDismissRequest`.
- `TrainingProgramListScreen.kt` (`RenameProgramDialog`): Tilføjet TalkBack `modifier = Modifier.semantics { heading() }` på titlen, samt `TouchRole.TICK` på `onDismissRequest` og dismissButton ("CANCEL").

### 2. The Heavy Forge Console Casing & Haptik

- `WorkoutCalendarScreen.kt` (`JumpToDateDialog`):
  - Standardiseret confirm label til `"JUMP"` (bold) med `TouchRole.COMMIT` ved dato-bekræftelse og `TouchRole.TICK` ved ugyldig dismiss.
  - Standardiseret dismiss label til `"CANCEL"` med `TouchRole.TICK` på både knap og `onDismissRequest`.

### 3. Filer ændret

- `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/TrainingProgramListScreen.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarScreen.kt`
- `docs/dialogs/implementation_log.md`

### 4. Verifikation

- `python tools/detect_antipatterns.py`: 100% clean (0 fejl).
- `./gradlew testDebugUnitTest`: BUILD SUCCESSFUL (36s, 26 tasks, 0 fejl).
- `./gradlew assembleDebug`: BUILD SUCCESSFUL (10s, 37 tasks).
- `./gradlew verifyDesign`: BUILD SUCCESSFUL (14s, 25 tasks).
- `./gradlew printTestCount`: 1391 unit tests passing.
- `git status -- app/src/test/screenshots/`: 0 goldens ændret.

## [2026-09-03] - #P1-P2-WAVE-2-STANDARDIZATION: Volume Target, Backoff Sets & Advance Week Dialogs

- **Status:** `IMPLEMENTED`
- **Severity:** High (P1) & Medium (P2)
- **Kontekst:** Gennemførelse af Bølge 2 jf. Master-Audit (`docs/dialogs/impeccable-dialog-audit.md`).

### 1. Tilgængelighed & Semantik (Accessibility)

- `VolumeCockpitScreen.kt` (`TargetCalculationInfoDialog`): Tilføjet TalkBack `modifier = Modifier.semantics { heading() }` på titlen.
- `ProgramBuilderScreen.kt` (`BackoffSetsInfoDialog`): Tilføjet TalkBack `modifier = Modifier.semantics { heading() }` på titlen.
- `WorkoutSessionComponents.kt` (`AdvanceWeekDialog` / `showAdvanceConfirm`): Tilføjet TalkBack `modifier = Modifier.semantics { heading() }` på titlen.

### 2. The Heavy Forge Console Casing & Haptik

- `VolumeCockpitScreen.kt` (`TargetCalculationInfoDialog`): Standardiseret knaplabel fra `"Close"` til `"CLOSE"` (bold) samt tilføjet `TouchRole.TICK` haptik ved afvisning/luk.
- `WorkoutSessionComponents.kt` (`AdvanceWeekDialog`): Standardiseret confirm label til `"ADVANCE"` (uppercase) samt tilføjet `TouchRole.TICK` haptik ved afvisning/annullering (både knap og `onDismissRequest`).

### 3. Filer ændret

- `app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/VolumeCockpitScreen.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionComponents.kt`
- `docs/dialogs/implementation_log.md`

### 4. Verifikation

- `python tools/detect_antipatterns.py`: 100% clean (0 fejl).
- `./gradlew testDebugUnitTest`: BUILD SUCCESSFUL (36s, 26 tasks, 0 fejl).
- `./gradlew assembleDebug`: BUILD SUCCESSFUL (10s, 37 tasks).
- `./gradlew verifyDesign`: BUILD SUCCESSFUL (14s, 25 tasks).
- `./gradlew printTestCount`: 1391 unit tests passing.
- `git status -- app/src/test/screenshots/`: 0 goldens ændret.

## [2026-09-03] - #P1-P2-WAVE-1-STANDARDIZATION: IronLogConfirmDialog, Privacy Gate & Date Pickers

- **Status:** `IMPLEMENTED`
- **Severity:** High (P1) & Medium (P2)
- **Kontekst:** Gennemførelse af Bølge 1 jf. Master-Audit (`docs/dialogs/impeccable-dialog-audit.md`).

### 1. Kerne-komponenten (`IronLogConfirmDialog.kt`)

- Tilføjet TalkBack `modifier = Modifier.semantics { heading() }` på `title = { Text(title, fontWeight = FontWeight.Bold) }`. Løfter a11y på samtlige 21 call sites på én gang.
- Tilføjet taktil feedback (`haptic.perform(TouchRole.TICK)`) ved afvisning (`dismissButton`) for både `FilledTonalButton` og `TextButton`.
- `confirmButton` bibeholder `TouchRole.COMMIT`.

### 2. Standardisering af Call Sites & Migrering

- `MuscleTargetEditorSheet.kt`: Standardiseret `confirmLabel` fra `"Discard"` og `"Reset"` til `"DISCARD"` og `"RESET"` i tråd med Heavy Forge UPPERCASE-standarden.
- `AiExportScreen.kt`:
  - Migreret rå Privacy Gate `AlertDialog` til `IronLogConfirmDialog(title = "Export Prompt", body = "Copies training data to clipboard.", confirmLabel = "CONTINUE", destructive = false)`.
  - Poleret `CustomDateRangeSheet` date pickers med engelsk locale isolation (`CompositionLocalProvider` med `LocalConfiguration` og `LocalContext` både uden for og inden i `DatePickerDialog`) for at forhindre sproglækage på danske telefoner.
  - Standardiseret knapper til UPPERCASE med haptik (`"OK"` med `TouchRole.COMMIT`, `"CANCEL"` med `TouchRole.TICK`).

### 3. Filer ændret

- `app/src/main/java/com/example/mymenuapp/ui/components/IronLogConfirmDialog.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/MuscleTargetEditorSheet.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportScreen.kt`
- `docs/dialogs/implementation_log.md`

### 4. Verifikation

- `python tools/detect_antipatterns.py`: 100% clean (0 fejl).
- `./gradlew testDebugUnitTest`: BUILD SUCCESSFUL (35s, 26 tasks, 0 fejl).
- `./gradlew assembleDebug`: BUILD SUCCESSFUL (10s, 37 tasks).
- `./gradlew verifyDesign`: BUILD SUCCESSFUL (14s, 25 tasks).
- `./gradlew printTestCount`: 1391 unit tests passing.
- `git status -- app/src/test/screenshots/`: 0 goldens ændret.
