# Review-evidens: komponenter

## MN (⋮-menuer + Swap Exercise), 2026-10-20

| ID | Før | Efter (ux-qa) | Måling |
|---|---|---|---|
| MN-01 | `screenshots/menu-library-dark-foer.png`, `screenshots/menu-log-card-dark-foer.png` | `menu-*-dark-efter.png`; ejer telefon-verificeret 2026-10-21, lyst + mørkt | `uimeasure contrast "#1F1F1F" "#1F1F1F"` = 1,00:1; `"#6B7280" "#1F1F1F"` = 3,41:1 |
| MN-02 | `screenshots/menu-builder-row-dark-foer.png`, `screenshots/menu-builder-day-dark-foer.png` | `menu-builder-row-dark-efter.png`; ejer telefon-verificeret 2026-10-21, lyst + mørkt | visuel: overskrift + ankermarkering |
| MN-03 | `screenshots/menu-programs-light-foer.png`, `screenshots/menu-programs-dark-foer.png` | ejer telefon-verificeret 2026-10-21, lyst + mørkt | — |
| MN-04 | kode: `grep "Icons.Default" ` i menupunkter | grep = 0; StarOff ejer telefon-verificeret 2026-10-21, lyst + mørkt | — |
| SW-01..03 | kode `QuickExercisePickerSheet.kt:95-156` `[UMÅLT PÅ SKÆRM]` (fremtidig dag åbnes ikke — kunne oprette session) | Roborazzi/Compose-test af swap-tilstand | — |

DL-02 Haze-bundbar: ejer telefon-verificeret 2026-10-21, lyst + mørkt.

Dump: `dumps/dump-menu-programs-light.xml`, `dumps/dump-menu-log-card-dark.xml`.
