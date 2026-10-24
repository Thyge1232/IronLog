# Ejerbeslutninger: `logging`

Kun aktive ejerbeslutninger og fravalg fra nuværende arbejdsrunder (loft: **150 linjer**). Alle tidligere ejerbeslutninger fra 2026-08/09 er arkiveret i [docs/arkiv/2026-08-09/ledgers/logging/owner_decisions.md](file:///e:/Ironlog/docs/arkiv/2026-08-09/ledgers/logging/owner_decisions.md).

## Aktive beslutninger og åbne poster

### [2026-10-20] #DS-01 — Planlagte dage i datostriben
- **Beslutning:** Label+status hentes med én query (`WorkoutDao.getDayTypesInRange`); ved flere `planned_workouts` samme dato vinder den gennemførte (`AnalyticsRepository.getDayLabelsInRange`). Gennemført = grøn prik, planlagt = `RestDayMarkerAlpha` uden prik. De 3 `getCompletedDayTypesInRange` (AnalyticsDao/WorkoutDao/AnalyticsRepository) slettet: 0 kaldere (`grep -rn "getCompletedDayTypesInRange" app/src`).
- **Status:** `[LUKKET 2026-10-20 — ejer godkendt]`

### [2026-10-20] #DS-01-K1 — Kontrast under krav i lyst tema
- **Målt** (`uimeasure.py`, baggrund `colorScheme.background`, `WorkoutCalendarScreen.kt:410`): planlagt label og "—" = `#374151` @0,75 over `#E9ECF0` → **4,47:1** (krav 4,5; mørkt `#9CA3AF` @0,85 over `#0F0F0F` = 5,74:1). Arkivets 4,68:1 var målt mod `#F3F4F6`.
- **Forslag:** `RestDayMarkerAlpha` lyst 0,75 → 0,77 (4,74:1). Ændrer golden `workout-calendar-light.png` ("—"-celler) → kræver ejer-go + bevidst re-record.
- **Status:** `[LUKKET 2026-10-20 — rettet i 5a3ae8e: alpha 0,77 lyst, Theme.kt:338]`

### [2026-10-20] #DS-01-K2 — Gennemført-prik under 3:1 i lyst tema
- **Målt:** `SignalGreen` `#16A34A` over `#E9ECF0` = **2,78:1** (krav 3:1, ikke-tekst); mørkt over `#0F0F0F` = 5,82:1. Handoff c foreskriver `SignalGreen`.
- **Forslag:** `SignalGreenOnTint` (lyst `#166534` = 6,02:1, mørkt `#4ADE80` = 11,00:1). Ingen golden berørt (`dayLabels = emptyMap()` i screenshot-testen).
- **Status:** `[LUKKET 2026-10-20 — rettet i 5a3ae8e: SignalGreenOnTint, DateStrip.kt:251]`
