# Implementationslog: `logging`

Kun de **2 nyeste runder** og åbne kandidatfund opbevares her (loft: **150 linjer**). Alle afsluttede runder fra 2026-08/09 er arkiveret i [docs/arkiv/2026-08-09/ledgers/logging/implementation_log.md](file:///e:/Ironlog/docs/arkiv/2026-08-09/ledgers/logging/implementation_log.md).

## Status (2026-10-17)

- Alle tidligere handoff-ID'er og 5D-poleringsbølger er implementeret, verificeret og landet på `main`.
- Ingen åbne blokkere eller afventende implementationer i denne skærmmappe.

### [2026-10-20] #DS-01 — `[LUKKET 2026-10-20 — implementeret på agents/datestrip, frisk Argon-QA PASS]`
- **Ændring:** `WorkoutDao.getDayTypesInRange` (range-query uden `isCompleted = 1`); `AnalyticsRepository.getDayLabelsInRange` giver `Map<LocalDate, DayLabel>`, gennemført vinder ved dublet-dato; `WorkoutSessionViewModel.dayLabels` → `DateStrip.kt:242`.
- **Kaldsvej (sætter mappet):** `preloadCompletedDayTypes` (init, ±45 dage om `_reactiveToday`) og `preloadDates` putter; finish putter `DayLabel(dayType, true)`; `deleteWorkout` fjerner datoen.
- **Kandidatfund:** en planned workout oprettet i sessionen (fx tom dag → start) får først label ved næste `preloadDates`. Ikke bygget.
- **Verifikation:** se QA-commit; kontrast-fund i `owner_decisions.md` #DS-01-K1/K2.
