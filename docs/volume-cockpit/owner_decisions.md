# Ejerbeslutninger: `volume-cockpit`

Kun gældende, permanente beslutninger og åbne poster (loft: **150 linjer**). Fuld historik ligger i [docs/arkiv/2026-08-09/ledgers/volume-cockpit/owner_decisions.md](file:///e:/Ironlog/docs/arkiv/2026-08-09/ledgers/volume-cockpit/owner_decisions.md).

## Faste ejerbeslutninger og fravalg (genåbnes ikke uden ny præmis)

| ID / Emne | Beslutning |
|---|---|
| **`computeEffectiveTarget` (Fase 1 & `78d3ce8`)** | `computeEffectiveTarget` delegerer til `EffectiveWeeklyTarget.effective(...)` med eksakt IEEE-semantik (`Auto = 1.00f`) og deles nu af Volume Cockpit, Analytics, Session og `AiReportEngine`. |
| **FUS-2 (BAND-linje fjernet)** | Kæde-/BAND-linjen i `LedgerRowView.kt` er permanent fjernet efter ejerbeslutning 2026-08-26 (`VolumeCockpitUiStateTest` vogter fraværet). |
| **PR-18 (Visuel udformning af volumenafvigelser)** | **Do Not Build (Mulighed C, 2026-08-27):** Ingen gule/orange advarselsfarver ved > 2 sæt afvigelse. `VolumeTolerance.band` (±20%), rolige piller (`ON TARGET`, `OK ±N`, `OVER +N`, `BEHIND −N`) og `ZERO VOLUME`-folden bevares for at undgå alarm fatigue. |

## Åbne poster

*Ingen åbne ejerbeslutninger.*
