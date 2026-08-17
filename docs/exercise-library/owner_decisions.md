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
- **Status:** `[LUKKET 2026-08-17 — ratificeret ved brug]`. Begravelsen selv blev besluttet
  eksplicit af ejeren ("begraves", 2026-08-15). **Stedet linjen flytter TIL står stadig åbent** og
  behandles i `docs/logging/owner_decisions.md` #L-SWP-01 — ikke her.

---

## [2026-08-17] - Oprydning i `[AUTO-BESLUTTET]`-køen

**Konflikt/Tvetydighed:** Konventionen var "byggeren beslutter, ejeren kan omgøre billigt".
Første halvdel virkede. Anden halvdel skete aldrig: **22 poster** stod som
`Kræver ejer-review` på tværs af fire filer, den ældste fem dage gammel. En markering der aldrig
behandles, er reelt en beslutning uden gennemsyn — og køen gjorde det umuligt at se, hvilke af
dem der stadig betød noget.

**Ejerens valg (2026-08-17):** luk de trivielle samlet, så kun de poster der stadig ændrer
noget, kommer til gennemsyn. 15 lukket, 6 tilbage.

**De to lukkegrunde, og forskellen mellem dem:**

- **`ratificeret ved brug`** — kosmetiske valg der er skibet og har kørt uimodsagt i tre til fem
  dage på ejerens egen telefon. Alpha-værdier, labelbredder, `"Vol"` → `"Tonnage"`, at ordet
  "session" forsvandt fra én overskrift, en ujævn tilerække. Ejeren har set skærmene dagligt.
  **Det er en ratifikation, ikke en forældelse:** vises et af dem at være forkert, genåbnes
  posten frem for at der skrives en ny.
- **`teknisk, ingen UX-konsekvens`** — poster hvis egen konsekvenslinje siger "ingen på UX".
  De havde aldrig noget at gennemse; markeringen var for forsigtig fra starten.

**Hvad der IKKE blev lukket, og hvorfor det er de rigtige seks:** hver af dem ændrer stadig hvad
appen fortæller løfteren — `#A1`, `#PR-07`, `#PR-03`s gate, og `#PR-04`s kategorier, ordlyd og
placering. Dertil `#L-SWP-01` om hvor `lastPerformanceLabel` endte.

**Ét fund kom ud af selve triagen, og det er grunden til at den var værd at lave.**
`#A1` begrundede 2026-08-12, at Form Gaps to niveauer må dele kulør, med at de allerede er
skelnet **tre** steder — heraf "Form Gap-grafens 3 %- og 7 %-linjer umiddelbart nedenunder".
**FGC-01 fjernede den graf 2026-08-14.** Benet findes ikke længere, og ingen bemærkede det, heller
ikke i FGC-01's egen handoff, som ellers gennemgik hvad der falder med grafen. A1's egen
konsekvenslinje forudså tilfældet præcist — *"en løfter der kigger på tilen ALENE, uden grafen og
uden stripen"* — og det er nu standardtilfældet frem for undtagelsen.

Det er SWP-01's fejlform flyttet fra kode til begrundelser: **en beslutning truffet på en præmis,
der siden holdt op med at være sand.** Værd at kigge efter, næste gang noget fjernes: hvilke
beslutninger hvilede på det?

**Konsekvens:** Køen kan bruges igen. Bliver den lang næste gang, er det signalet om at
gennemsynet er sakket bagud — ikke om at der er truffet for mange beslutninger.

---

## E5 — sidste præstation vises i BEGGE tilstande

**Overhaler #E1's tilstandsbegrænsning.** Stedet fra #E4 står ved magt.

- **Konflikt:** E1 begrænsede linjen til swap-mode, med begrundelsen at man dér *vælger mellem to*
  øvelser, mens man i add-mode *tilføjer*. Add-vejen fik udtrykkeligt ingen linje.
- **Ejerens valg (2026-08-17):** *"add og swap exercise skal have ens oplysninger."* Linjen vises
  i begge.
- **Hvorfor E1's begrundelse ikke holdt:** at tilføje en øvelse til dagens session er også et
  valg — hvilken øvelse, og med hvilken belastning man sidst tog den. `"Last: 100×5 · 12d ago"` er
  det samme svar på begge spørgsmål. Skellet var mit, ikke ejerens, og det gav to forskellige
  informationsniveauer i det samme ark.
- **Fravalgt:** *at gøre de to tilstande ens på alle punkter.* `isSingleSelect` bliver ved med at
  følge `isSwapMode` — et bytte vælger én øvelse, en tilføjelse vælger flere. Det er en
  funktionsforskel, ikke en informationsforskel, og den blev ikke bedt om.
- **Konsekvens:** `lastPerformanceLabel` er ikke længere gated. Rækken har op til tre tekstlinjer i
  begge tilstande — samme højde som swap havde i forvejen.
- **Testen er vendt, ikke slettet.** `the add sheet shows the same exercise without it` beviste at
  gaten var der; den hedder nu `the add sheet carries it too` og beviser at den er væk. Parret
  asserterer det samme to gange, én gang pr. tilstand, så en gate der genindføres ved et uheld
  fejler en test frem for at bestå i stilhed.

**Afvist i samme omgang, fordi det ikke var det der blev spurgt om:** jeg læste først "de to
visninger" som biblioteket og pickeren og begyndte at samle deres udstyr/brand-linjer i én delt
funktion. Ejeren rettede: det var add og swap. Arbejdet blev rullet tilbage urørt. **De tre
konventioner for udstyr+brand står altså stadig** — biblioteket viser `"Machine · Hammer
Strength"`, pickeren lader mærket erstatte ordet på maskiner, og logskærmens tag lader mærket
erstatte udstyret for alle typer. Det er et åbent kandidatfund, ikke en beslutning.
