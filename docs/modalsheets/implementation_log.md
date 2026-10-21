# Implementationslog: `modalsheets`

Kun de **2 nyeste runder** og åbne kandidatfund opbevares her (loft: **150 linjer**). Alle afsluttede runder fra 2026-08/09 er arkiveret i [docs/arkiv/2026-08-09/ledgers/modalsheets/implementation_log.md](file:///e:/Ironlog/docs/arkiv/2026-08-09/ledgers/modalsheets/implementation_log.md).

## Status (2026-10-17)

- Alle tidligere handoff-ID'er og 5D-poleringsbølger er implementeret, verificeret og landet på `main`.
- Ingen åbne blokkere eller afventende implementationer i denne skærmmappe.

## 2026-10-21 — SL fase A (fælles skal)
- SL-01..07 bygget på `agents/sl-shell`: tokens i `Theme.kt`, ny `IronLogBottomSheet` + `IronLogSheetSection`, løftet header/dialog/footer.
- Eksisterende kaldere er uændrede; nye parametre har defaults. Fravalg: Haze (eget vindue), app-brede `Shapes`.
- Kontrast [UMÅLT] — Argon måler med `ui-measure`. Kandidatfund: intet.

## 2026-10-21 — SL fase B (program)
- `ProgramBuilderSheets.kt`: strategy + periodization → `IronLogBottomSheet`/`IronLogSheetHeader`/`IronLogSheetSection`/`IronLogSheetFooter`; Lucide `TrendingUp`/`CalendarRange`; footer-pills "Apply block"/"Cancel".
- `CustomProgressionBottomSheet.kt`: header + øvelses-subtitle; sektioner Target RPE/Backoff intensity/Strategy preview; footer "Apply strategy"/"Cancel"; discard-guard (`confirmValueChange`) uændret.
- `ProgramBuilderDayHeader.kt` + `TrainingProgramListScreen.kt`: rename-dialoger → `DialogShape`/`PillShape`, SAVE/CANCEL → Save/Cancel.
- `ProgramBuilderScreen.kt`: SAVE PROGRAM/RETRY/UNDO/SAVING → sentence case; ikoner `Save`/`Trash2` på confirm-dialoger.
- Fravalg: SL-08/09 (valgrækker/søg/chips) kun token-rørt.
- QA-fix: `@OptIn(ExperimentalMaterial3Api)` genindsat på begge program-sheets; intro-linjen "Target RPE, back-off sets…" gendannet som muted tekst (målbillede); backoff-chips fade = `SheetSectionContainer`.
- Kontrast [UMÅLT] — Argon måler med `ui-measure`. Kandidatfund: ingen nye.

## Kandidatfund (SL ux-review 2026-10-21, uden for scope)

- [ÅBEN] `MuscleTargetEditorSheet.kt:121` "Discard volume changes?" vises ved Cancel uden ændring (ejerens telefon, 2026-10-21) — dirty-flag sættes ved åbning.
