# Ejerbeslutninger: `logging`

Kun aktive ejerbeslutninger og fravalg fra nuværende arbejdsrunder (loft: **150 linjer**). Alle tidligere ejerbeslutninger fra 2026-08/09 er arkiveret i [docs/arkiv/2026-08-09/ledgers/logging/owner_decisions.md](file:///e:/Ironlog/docs/arkiv/2026-08-09/ledgers/logging/owner_decisions.md).

## Aktive beslutninger og åbne poster

*Ingen åbne poster — klar til ny runde.*

### [2026-10-20] #DS-01 — Planlagte dage i datostriben
- **Beslutning:** Label+status hentes med én query i `WorkoutDao` (den faktiske kalder i `AnalyticsRepository`); gennemført vises med grøn prik, planlagt dæmpet uden prik. `AnalyticsDao`-varianten bevares som legacy.
- **Status:** `[AUTO-BESLUTTET — kræver ejer-review]`
