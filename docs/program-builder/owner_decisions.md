# Ejerbeslutninger: `program-builder`

Kun gældende, permanente beslutninger og åbne poster (loft: **150 linjer**). Fuld historik ligger i [docs/arkiv/2026-08-09/ledgers/program-builder/owner_decisions.md](file:///e:/Ironlog/docs/arkiv/2026-08-09/ledgers/program-builder/owner_decisions.md).

## Faste ejerbeslutninger og fravalg (genåbnes ikke uden ny præmis)

| ID / Emne | Beslutning |
|---|---|
| **Volumenrække & Cockpit-fusion (FUS-2/6/10)** | Builderens *Volume*-række navigerer til `VolumeCockpitScreen` og viser `buildVolumeSummary` (`"N sets · on target"` / `"0 sets · baseline only"`). Rest days redigeres via inline stepper i Zone 4 (`RestDaysSheet` er slettet). |
| **PR-10 & `SEED-01` (`muscle_group_targets`)** | `muscle_group_targets` seedes ved DB-oprettelse, og `computeEffectiveTarget` bruges konsekvent med blok-multiplikator og `rotationDays`. |
| **Custom Numpad & Grid-interaktion (2026-08-22)** | 1) Echo Strip viser `echoLabel`, `echoValue` og `"$exerciseName · $dayName"`. 2) `numpadReserve = NumpadHeight + NumpadEchoHeight + 16.dp`. 3) `NEXT` går `SETS → REPS → WEIGHT → RPE → næste øvelses SETS`. 4) Tom vægt vises som `"-"` frem for `"Auto"`. 5) Swipe på låst backoff-celle åbner `BackoffSetsInfoDialog`; `TouchRole.TICK` ved step, `TouchRole.COMMIT` ved sletning. |

## Åbne poster

### [2026-08-29] #PB-AUD-02 — Telefon-portræt som bevidst produktramme (`program-builder` + `volume-cockpit`)
- **Beslutning:** 393dp telefon-portræt uden tablet-/landskabs-gitter er en bevidst produktramme (`PRODUCT.md`: *"single-hand phone operation"*), ikke en mangel.
- **Status:** `[AUTO-BESLUTTET — kræver ejer-review]`
