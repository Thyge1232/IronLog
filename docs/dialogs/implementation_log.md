# Implementation Log: Dialogbokse Standardisering

Append-only log over arkitektoniske beslutninger, tilvalg, fravalg og gennemførte bølger i standardiseringen af dialogbokse i IronLog.

---

## Baseline
- **Audit-dokument**: [`docs/dialogs/impeccable-dialog-audit.md`](file:///c:/IronLog/repo/docs/dialogs/impeccable-dialog-audit.md)
- **Scope**: 1 kerne-komponent (`IronLogConfirmDialog`), 21 call sites, 1 rå confirm dialog, 5 specialiserede `AlertDialog`s, 3 `DatePickerDialog`s.
