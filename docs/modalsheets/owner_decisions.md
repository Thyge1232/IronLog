# Ejerbeslutninger: `modalsheets`

Kun aktive ejerbeslutninger og fravalg fra nuværende arbejdsrunder (loft: **150 linjer**). Alle tidligere ejerbeslutninger fra 2026-08/09 er arkiveret i [docs/arkiv/2026-08-09/ledgers/modalsheets/owner_decisions.md](file:///e:/Ironlog/docs/arkiv/2026-08-09/ledgers/modalsheets/owner_decisions.md).

## Aktive beslutninger og åbne poster

- **SL (2026-10-21, ejer):** løft af alle modal sheets + dialoger; frie tøjler ud over `DESIGN.md`, ikke komplet redesign, informationstæthed bevares; byg direkte. Berørte goldens må være røde til samlet re-record ved rundens slut. Spec: `handoffs/sl-sheet-loeft-handoff.md`.
- [AUTO-BESLUTTET — kræver ejer-review] SL-A: `IronLogSheetFooter` tager labels + callbacks (ikke slots) og giver begge knapper `weight(1f)`; drag-handle top-luft 8dp i stedet for 10dp for at overholde 4/8dp-skalaen (`detect_antipatterns` 0 fund).
- **SL målbillede (2026-10-21, ejer):** godkendt — https://claude.ai/artifact/BXJLoS5e1JsHyqaSp4QTHx; mørkt sheet `#1F1F1F` frem for `#1A1A1A`.
- [AUTO-BESLUTTET — kræver ejer-review] SL-B-AN: analytics-sheets beholder M3 `DatePickerDialog` (med `DialogShape` + sentence case "Cancel") fordi den ikke er en bekræftelsesdialog; valgrækker/søgefelt/chips venter på SL-08/09; `FullPromptSheet` har ingen footer. (`CustomDateRangeSheet.kt:99-126`, `FullPromptSheet.kt:52-91`).
- [ÅBEN] SL fase A + A2 (`agents/sl-shell`) · fase B: sl-analytics løftet i denne gren (afventer review/fletning); sl-log, sl-program, sl-misc resterer.
