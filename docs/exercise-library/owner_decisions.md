# Ejerbeslutninger — exercise-library

Log, ikke spec. Formatet følger `docs/program-list/owner_decisions.md`.

## E1 — hvor sidste præstation vises: KUN I SWAP-MODE

- **Konflikt:** `ExerciseDao.getAllExercisesWithLastPerformance` har hentet `lastWeight`/`lastReps`
  hele vejen til rækken uden at nogen læste dem. Skal linjen vises altid, eller kun hvor
  beslutningen træffes?
- **Ejerens valg (2026-08-14):** kun i swap-mode.
- **Fravalgt:** *altid i biblioteket.* Browselisten er en katalogliste — dér er tallet støj, ikke
  beslutningsgrundlag, og det ville lægge en tredje linje på hver eneste række.
- **Fravalgt:** *batch-add.* `isBatchAddMode` er en anden tilstand end `isSwapMode`; man tilføjer
  øvelser til en dag, man vælger ikke mellem to. Får ikke linjen.
- **Konsekvens:** gaten sidder på kaldstedet (`ExerciseLibraryScreen.kt:456`), ikke i rækken.
  Rækken tager en færdig `String?` og kender ikke til modes.

## E2 — hvad linjen siger: TAL + HVOR LÆNGE SIDEN

- **Konflikt:** vægt×reps alene, recency alene, eller begge.
- **Ejerens valg (2026-08-14):** begge. `"Last: 100×5 · 1w ago"`.
- **Fravalgt:** *kun tal.* 100×5 uden alder kan være fra i går eller fra marts, og de to fører til
  hver sin beslutning om en erstatningsøvelse.
- **Fravalgt:** *kun recency.* "1w ago" siger at øvelsen er i brug, men ikke om belastningen er
  sammenlignelig med den den skal erstatte.
- **Konsekvens:** linjen er `"Last: "`, ikke `"Last session: "`. Queryen giver ét `set_input`, ikke
  en session — se implementeringsloggen.

## E3 — PR-11 i samme runde: JA

- **Ejerens valg (2026-08-14):** ja. `ProgramDao`s `weeklySets` og `estimatedTonnage` slettes i
  samme runde. Beslutningen om selve sletningen er logget i `docs/program-list/owner_decisions.md`,
  fordi felterne hører til den skærm.
