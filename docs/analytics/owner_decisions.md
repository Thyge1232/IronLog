# Ejerbeslutninger: `analytics`

Kun gældende, permanente beslutninger og åbne poster (loft: **150 linjer**). Fuld historik (1.226 linjer) ligger i [docs/arkiv/2026-08-09/ledgers/analytics/owner_decisions.md](file:///e:/Ironlog/docs/arkiv/2026-08-09/ledgers/analytics/owner_decisions.md).

## Faste ejerbeslutninger og fravalg (genåbnes ikke uden ny præmis)

| ID / Emne | Beslutning |
|---|---|
| **#A11 (`PrCalculator.recent`)** | Viser kun gældende rekord pr. løft (dedupet på løft, uafgjort er ikke ny rekord, én session sætter højst én rekord). |
| **#R2 / #R7 (PR-linje & rep-loft)** | `MAX_REPS_FOR_1RM = 10` gælder overalt. PR-linjen på e1RM-grafen viser et **målt single** (`reps == 1`) eller ingenting. |
| **#BW-01 / PR-07 (Relative Strength)** | Kropsvægt interpoleres kun mellem to vejninger ≤ 21 dage fra hinanden; ingen ekstrapolation efter sidste vejning. Ved manglende aktuel vejning vises inline *Log Bodyweight*-handling (`ef1a39c`). |
| **PR-03 (Wellness & Readiness)** | Kræver minimum 4 besvarede sessioner (`MIN_ANSWERED_SESSIONS = 4`) før wellness-signal vægter i `ReadinessAdvisor`. |
| **PR-09 (`ReadinessTone`)** | Ingen gren i `ReadinessAdvisor` returnerer `ERROR` (maks. `WARN` på `REGRESSING`), da røde alarmer er forbeholdt fejl/datatab. |
| **FGC-01 (Fatigue / Form Gap Card)** | Det separate `FatigueCard` på Body-fanen er permanent fjernet; Form Gap lever på Exercise-fanen. |
| **Key Lifts vs. BlockOutcome (`f8dfec5`)** | `OverallCard` viser *Key Lifts* (`#BL-Q1..Q4`: top løft, altid synlig, inkl. `SLOWING`/`REGRESSING`, klikbar til Exercise-fanen). Den døde `BlockOutcome`-kæde er slettet. |
| **Effektive volumenmål (`78d3ce8`)** | Analytics bruger `computeEffectiveTarget` (med `rotationDays` og blok-multiplikator) ligesom Volume Cockpit, Session og `AiReportEngine`. |

## Åbne poster

*Ingen åbne ejerbeslutninger.*
