# Ejerbeslutninger: `logging`

Kun gældende, permanente beslutninger og åbne poster (loft: **150 linjer**). Fuld historik ligger i [docs/arkiv/2026-08-09/ledgers/logging/owner_decisions.md](file:///e:/Ironlog/docs/arkiv/2026-08-09/ledgers/logging/owner_decisions.md).

## Faste ejerbeslutninger og fravalg (genåbnes ikke uden ny præmis)

| ID / Emne | Beslutning |
|---|---|
| **#LX1 / #LX10 (`firstIncompleteTarget`)** | Markøren for næste ufuldstændige sæt seedes ved sideindlæsning og bevares ved af-tik af et tidligere sæt. |
| **#L-SWP-01 (Exercise Swap)** | Hurtig øvelsesudskiftning i aktiv træning kører via `QuickExercisePickerSheet` med `ExerciseWithMeta` og seneste præstationslinje. |
| **#MB-01 (Machine Brand)** | Maskinbrand vises i øvelsesrækken og eksporteres i `AiReportEngine`, når `brand` er sat. |
| **BUG-006 (Progression på fejlet session)** | En mislykket session må aldrig hæve target til den fejlede vægt; både `HOLD` og `REGRESS` forankres i det foreskrevne target. |
| **#LOG-AUTOSCROLL / #LOG-RPE-PRESERVE / #LOG-CELL-HIGHLIGHT** | Automatisk scroll ved numpad-fokus respekterer echo-strip; eksisterende RPE bevares ved redigering af vægt/reps; aktiv celle fremhæves med semantisk border/container-token. |
| **#P2-8SP / #P3-DYNCOLOR** | K13-typografi (mindst `11sp`) og `dynamicColor = false` håndhæves uden undtagelse. |

## Åbne poster

*Ingen åbne ejerbeslutninger.*
