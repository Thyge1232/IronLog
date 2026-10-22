# Ejerbeslutninger: `modalsheets`

Kun aktive ejerbeslutninger og fravalg fra nuværende arbejdsrunder (loft: **150 linjer**). Alle tidligere ejerbeslutninger fra 2026-08/09 er arkiveret i [docs/arkiv/2026-08-09/ledgers/modalsheets/owner_decisions.md](file:///e:/Ironlog/docs/arkiv/2026-08-09/ledgers/modalsheets/owner_decisions.md).

## Aktive beslutninger og åbne poster

- **SL (2026-10-21, ejer):** løft af alle modal sheets + dialoger; frie tøjler ud over `DESIGN.md`, ikke komplet redesign, informationstæthed bevares; byg direkte. Berørte goldens må være røde til samlet re-record ved rundens slut. Spec: `handoffs/sl-sheet-loeft-handoff.md`.
- [AUTO-BESLUTTET — kræver ejer-review] SL-A: `IronLogSheetFooter` tager labels + callbacks (ikke slots) og giver begge knapper `weight(1f)`; drag-handle top-luft 8dp i stedet for 10dp for at overholde 4/8dp-skalaen (`detect_antipatterns` 0 fund).
- [AUTO-BESLUTTET — kræver ejer-review] SL-A2: `IronLogSelectableRow` har `title`-slot + `role` (default RadioButton, Checkbox til flervalg); søgefeltet er en `BasicTextField`, fordi `IronLogTextField` låser 8dp-form og 56dp; `DialogContainer` er egen token, fordi dialog og sheet har forskellig mørk flade.
- [LUKKET 2026-10-21 — ejer: Argons anbefaling gælder; lyst sheet uden egen skygge, drag-handle M3-standard alpha 0,4 (2,1:1, ikke en kontrol); ses på telefon i slut-QA] SL-QA: dialogens dismiss = tonal pill (`surfaceContainerHighest`) som målbilledet; tekstknap var 4,11:1 mørk. Sheet-skygge (`Modifier.shadow` på `ModalBottomSheet`) fjernet: tegnede fuldhøjde-skyggeflade med runde hjørner i skærmtoppen (`sl-sheet-light.png`).
- **SL målbillede (2026-10-21, ejer):** godkendt — https://claude.ai/artifact/BXJLoS5e1JsHyqaSp4QTHx; mørkt sheet `#1F1F1F` frem for `#1A1A1A`.
- [LUKKET 2026-10-22 — fase A/A2/B flettet 2026-10-21 (`d62adf9`, `e9ed16e`, `0ea4b43`)] SL fase A + A2 (`agents/sl-shell`) · fase B (`sl-log`, `sl-program`, `sl-analytics`, `sl-misc`).
- [LUKKET 2026-10-22 — erstattet af runde 2: `subtitle =` + SL-08/09 (`0120807`, `6b85e4c`, `b815f1a`)] SL-B1: sheet-undertekst sendes i `IronLogSheetHeader`'s title-slot (Column + `bodySmall`) fordi `subtitle`-parameteren (SL-03b) ikke findes i fase A-grenen; valgrækker er ikke migreret til SL-08/09.
- [LUKKET 2026-10-22 — `StrategyRow` erstattet af `IronLogSelectableRow` (R2-PV, `0721d5f`)] SL-B-program: `StrategyRow` var kun token-løftet (`SelectionBlueOnTint` på `primaryContainer`, 16dp `SheetSectionShape`), fordi SL-08 bygges parallelt; intro-linjen i strategy-sheetet beholdes som muted tekst (målbillede).
- [AUTO-BESLUTTET — kræver ejer-review] SL-B-AN: analytics-sheets beholder M3 `DatePickerDialog` (med `DialogShape` + sentence case "Cancel") fordi den ikke er en bekræftelsesdialog; valgrækker/søgefelt/chips migreret i sl2-analytics (`0120807`); `FullPromptSheet` har ingen footer. (`CustomDateRangeSheet.kt:99-126`, `FullPromptSheet.kt:52-91`).
- [LUKKET 2026-10-22 — dublet af fase A/B-posten; flettet] SL fase A + A2 (`agents/sl-shell`) · fase B: sl-analytics løftet i denne gren (afventer review/fletning); sl-log, sl-program, sl-misc resterer.
