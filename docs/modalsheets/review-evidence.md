# Review-evidens: modalsheets (SL, 2026-10-21)

Målbillede: https://claude.ai/artifact/BXJLoS5e1JsHyqaSp4QTHx (Strategy, Swap, Delete-dialog; før mørk · efter mørk · efter lys). Status: `[ÅBEN]` — afventer ejergodkendelse.

## Captures (ADB, 1080×2400, 440 dpi = 2,75 px/dp)

| Flade | Mørk | Lys |
|---|---|---|
| Notes | `screenshots/notes-dark-foer.png` | `notes-light-foer.png` |
| Swap | `swap-dark-foer.png` | `swap-light-foer.png` |
| Muscle targets | `targets-dark-foer.png` | — |
| Discard targets-dialog | `dialog-discard-targets-dark-foer.png` | — |
| Delete workout-dialog | `dialog-delete-workout-dark-foer.png` | `dialog-delete-workout-light-foer.png` |
| Rename-dialog | `dialog-rename-dark-foer.png` | — |
| Periodization | `periodization-dark-foer.png` | — |
| Progression strategy | `strategy-dark-foer.png` | `strategy-light-foer.png` |
| Custom progression | `custom-progression-dark-foer.png` | — |
| Supplier set editor | `supplier-dark-foer.png` | `supplier-light-foer.png` |
| Cockpit help-dialog | `cockpit-help-dark-foer.png` | — |
| Brand picker | `brand-picker-dark-foer.png` | `brand-picker-light-foer.png` |
| Muscle filter | `muscle-filter-dark-foer.png` | — |
| Analytics exercise picker | `analytics-exercise-picker-dark-foer.png` | — |
| Key lifts | `keylift-picker-dark-foer.png` | — |
| AI exercise filter | `ai-exercise-picker-dark-foer.png` | — |
| AI date range | `ai-daterange-dark-foer.png` | `ai-daterange-light-foer.png` |

Dumps: `dumps/dump-<samme navn>.xml`. `[UMÅLT PÅ SKÆRM]`: LogBodyweightSheet, MetricHelpSheet, TemplatePicker (fremtidig dag kan oprette session), CopyHistory, PostWorkoutSurvey (goldens `post-session-survey-*`), EditExercise BrandSelector (kun maskiner).

## Målinger

- Notes-footer: knapper y 2193–2325 px, nav-bar y 2270–2400 px → 55 px = 20 dp overlap (`dump-notes-light-foer.xml`).
- Kontrast målbillede (`uimeasure.py contrast`): primær-label mørk 4,82:1 · lys 5,17:1; destruktiv mørk 5,84:1 · lys 4,83:1; muted på sheet/sektion mørk 6,49/5,96:1 · lys 10,31/9,37:1; valgt række mørk 8,10:1 · lys 7,15:1; ikon-chip fejl lys 5,30:1.
