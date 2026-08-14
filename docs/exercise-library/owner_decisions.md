# Ejerbeslutninger — exercise-library

Log, ikke spec. Formatet følger `docs/program-list/owner_decisions.md`.

## E1 — hvor sidste præstation vises: KUN I SWAP-MODE — **SUPERSEDED BY #E4** (2026-08-14)

**Beslutningen står ved magt. Stedet var forkert.** "Kun i swap-mode" er uændret ejerpolitik og
implementeret præcis som skrevet — men den blev implementeret på den skærm hvis swap-mode ikke
kan blive sand. Konsekvenslinjen nedenfor peger på `ExerciseLibraryScreen.kt:456`, og den linje
findes ikke længere: gaten sidder nu på `QuickExercisePickerSheet.kt:355`, hvor byttet faktisk
sker. Se #E4 for beviset.

- **Konflikt:** `ExerciseDao.getAllExercisesWithLastPerformance` har hentet `lastWeight`/`lastReps`
  hele vejen til rækken uden at nogen læste dem. Skal linjen vises altid, eller kun hvor
  beslutningen træffes?
- **Ejerens valg (2026-08-14):** kun i swap-mode.
- **Fravalgt:** *altid i biblioteket.* Browselisten er en katalogliste — dér er tallet støj, ikke
  beslutningsgrundlag, og det ville lægge en tredje linje på hver eneste række.
- **Fravalgt:** *batch-add.* `isBatchAddMode` er en anden tilstand end `isSwapMode`; man tilføjer
  øvelser til en dag, man vælger ikke mellem to. Får ikke linjen.
- **Konsekvens (overhalet):** gaten sad på kaldstedet (`ExerciseLibraryScreen.kt:456`), ikke i
  rækken. Rækken tager en færdig `String?` og kender ikke til modes — den del gælder stadig, nu
  for `ExercisePickerRow`.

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

## E4 — bibliotekets swap-mode: BEGRAVES

**Erstatter #E1's stedvalg.** Handoff: `handoffs/exercise-library-handoff-swap-path.md` (SWP-01).

- **Konflikt:** `ExerciseLibraryScreen`s `isSwapMode` udledes af nøglen `swapping_planned_id` i
  `previousBackStackEntry.savedStateHandle`. Ingen skriver nøglen. Skal tilstanden genoplives
  eller begraves?
- **Ejerens valg (2026-08-14):** **begraves.**
- **Beviset, kørt i dette træ før nogen sletning:**

  ```
  $ grep -rn "swapping_planned_id\|swapping_date" app/src/ docs/
  app/src/.../nav/TrainingProgramNavHost.kt:143:    ?.contains("swapping_planned_id") == true
  app/src/.../nav/TrainingProgramNavHost.kt:162:    ...remove<Long>("swapping_planned_id")
  app/src/.../nav/TrainingProgramNavHost.kt:163:    ...remove<String>("swapping_date")
  ```

  Tre hits i `app/src/`: én læsning og to `remove`. **Ingen skriver.** `isSwapMode` var altså
  konstant `false`, og med den var `"SELECT TO SWAP"`, `SWAP`-knappen, single-select og PR-12's
  linje alle uopnåelige. Efter runden: nul hits i `app/src/`.
- **Fravalgt:** *genoplive den* — skrive nøglen fra et sted i loggen. Der findes allerede en
  levende swap-vej (`QuickExercisePickerSheet` → `confirmSwapFromLibrary`); to veje til samme
  handling er den tilstand hvor den ene stille holder op med at virke.
- **Fravalgt:** *lade den ligge* — den koster ingenting at have. Den kostede PR-12: et helt stykke
  arbejde blev bygget bag en gren der aldrig kunne nås, og det så rigtigt ud i koden.
- **Konsekvens:** `isSwapMode` findes ikke længere i biblioteket eller i nav-hosten.
  `isBatchAddMode` er nu `route.isSelectionMode` ligeud. Program-builderens batch-add-vej
  (`ProgramBuilderScreen.kt:892` → `Screen.ExerciseLibrary(isSelectionMode = true)`) er efterprøvet
  uændret: de eneste to indgange til ruten sætter `isSelectionMode` til henholdsvis `true` og
  `false`, og `&& !false` var det eneste led der forsvandt.
- **Status:** `[AUTO-BESLUTTET - Kræver ejer-review]` for stedet linjen flytter TIL — se
  `docs/logging/owner_decisions.md` #L-SWP-01.
