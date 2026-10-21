# Implementationslog: `modalsheets`

Kun de **2 nyeste runder** og åbne kandidatfund opbevares her (loft: **150 linjer**). Alle afsluttede runder fra 2026-08/09 er arkiveret i [docs/arkiv/2026-08-09/ledgers/modalsheets/implementation_log.md](file:///e:/Ironlog/docs/arkiv/2026-08-09/ledgers/modalsheets/implementation_log.md).

## Status (2026-10-17)

- Alle tidligere handoff-ID'er og 5D-poleringsbølger er implementeret, verificeret og landet på `main`.
- Ingen åbne blokkere eller afventende implementationer i denne skærmmappe.

## 2026-10-21 — SL fase A (fælles skal)
- SL-01..07 bygget på `agents/sl-shell`: tokens i `Theme.kt`, ny `IronLogBottomSheet` + `IronLogSheetSection`, løftet header/dialog/footer.
- Eksisterende kaldere er uændrede; nye parametre har defaults. Fravalg: Haze (eget vindue), app-brede `Shapes`.
- Kontrast [UMÅLT] — Argon måler med `ui-measure`. Kandidatfund: intet.

## 2026-10-21 — SL fase A2 (målbillede)
- SL-01b/03b/08/09 bygget på `agents/sl-shell`: flader, header-subtitle, `IronLogSelectableRow`, `IronLogSheetSearchField`, `IronLogSheetFilterChip`.
- `DialogContainer` tilføjet, så dialogens mørke flade er `surfaceContainerHigh`; `IronLogConfirmDialog` bruger den.
- Ny `IronLogSheetScreenshotTest` (+4 tests) dækker sheet + destructive dialog i lyst og mørkt. [UMÅLT] indtil Argon renderer.
- Kandidatfund: intet.

## Kandidatfund (SL ux-review 2026-10-21, uden for scope)

- [ÅBEN] `MuscleTargetEditorSheet.kt:121` "Discard volume changes?" vises ved Cancel uden ændring (ejerens telefon, 2026-10-21) — dirty-flag sættes ved åbning.
