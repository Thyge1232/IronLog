# Implementation Log: Dialogbokse Standardisering

Append-only log over arkitektoniske beslutninger, tilvalg, fravalg og gennemførte bølger i standardiseringen af dialogbokse i IronLog.

---

## Baseline
- **Audit-dokument**: [`docs/dialogs/impeccable-dialog-audit.md`](file:///c:/IronLog/repo/docs/dialogs/impeccable-dialog-audit.md)
- **Scope**: 1 kerne-komponent (`IronLogConfirmDialog`), 21 call sites, 1 rå confirm dialog, 5 specialiserede `AlertDialog`s, 3 `DatePickerDialog`s.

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
