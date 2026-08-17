# HANDOFF — exercise-library + logging · SWP-01: bibliotekets swap-mode begraves, PR-12 flytter med

Skrevet 2026-08-14. Worktree `agents/swap-path`, cuttet fra `ux/fase-1` @ `ce52a76`.
Baseline: **737** tests.

**Denne runde retter en fejl fra runden umiddelbart før.** Læs baggrunden, ikke kun
acceptkriterierne — hele pointen er hvorfor den forrige runde ramte forbi.

---

## Baggrund — hvad der gik galt

PR-12 blev bygget 2026-08-14 (`15dfbe8`, merget `c4e0cad`): `ExerciseDao`s sidste præstation
skulle nå frem til biblioteket **i swap-mode**, hvor beslutningen *"byt en øvelse ud"* træffes.
Koden er rigtig. Gaten er død.

`ExerciseLibraryScreen`s `isSwapMode` (`:119`) sættes ét sted:

```
val isSwapMode = navController.previousBackStackEntry
    ?.savedStateHandle
    ?.contains("swapping_planned_id") == true      // TrainingProgramNavHost.kt:141-143
```

**Nøglen `swapping_planned_id` skrives aldrig.** Søgning over hele `app/src/` og `docs/`, kørt
2026-08-14 på `ux/fase-1` @ `ce52a76`:

```
grep -rn "swapping_planned_id\|swapping_date" app/src/ docs/
```

tre hits: én `contains`-læsning (`TrainingProgramNavHost.kt:143`) og to `remove`-kald (`:162`,
`:163`). **Ingen skriver.** `isSwapMode` er altså konstant `false` på den skærm, og med den er
`"SELECT TO SWAP"` (`:173`), `SWAP`-knappen (`:187`), single-select (`:488`, `:619`) og PR-12's
nye linje (`:456`) alle uopnåelige.

**Det rigtige swap-flow ligger i loggen, ikke i biblioteket.** `QuickExercisePickerSheet`
(`WorkoutCalendarScreen.kt:275-309`) får sin `isSwapMode` fra lokal state (`:272`), sat af
`onSwap` (`:668-673`), og den er den eneste vej til `confirmSwapFromLibrary` (`:293`).

**Kør begge søgninger igen i dit eget træ, før du sletter noget, og skriv resultatet i loggen.**
Fejlen der skal rettes her, opstod netop ved at koden blev efterprøvet og *kørselsvejen* ikke.

## Ejerens beslutning, 2026-08-14

> **"begraves"**

På spørgsmålet om bibliotekets døde swap-tilstand skulle begraves eller genoplives.

Runden har derfor to halvdele, og de hænger sammen: **A** fjerner den døde tilstand, **B** lander
PR-12 hvor byttet faktisk sker. Kun A ville slette arbejde uden at levere det, fundet handlede om.

---

# DEL A — begrav bibliotekets swap-mode

## AC1 — nav-hosten

`TrainingProgramNavHost.kt:139-165`:

- `isSwapMode`-udregningen (`:141-143`) væk.
- `isBatchAddMode` (`:144`) er i dag `route.isSelectionMode && !isSwapMode`. Med `isSwapMode`
  konstant falsk bliver den `route.isSelectionMode`. **Skriv den forenkling ud** — lad ikke `&&
  true` stå.
- `isSwapMode`-argumentet (`:157`) væk.
- De to `remove`-kald i `onBack` (`:162-163`) væk. De rydder en nøgle der aldrig sættes.

## AC2 — skærmen

`ExerciseLibraryScreen.kt`. Parameteren `isSwapMode` (`:119`) fjernes, og hver gren kollapser til
sin falske side:

| Linje | I dag | Efter |
| --- | --- | --- |
| `:153-154` | `LaunchedEffect(isBatchAddMode, isSwapMode)` | kun `isBatchAddMode` |
| `:173` | `if (isSwapMode) "SELECT TO SWAP" else …` | kun `"${selectedIds.size} SELECTED"` |
| `:175` | `if (isSwapMode \|\| isBatchAddMode) onBack()` | kun `isBatchAddMode` |
| `:187` | `if (isSwapMode) "SWAP" else "ADD (…)"` | kun `"ADD (…)"` |
| `:466` | `!selectionMode && !isSwapMode && !isBatchAddMode` | uden `!isSwapMode` |
| `:471-473` | tre grene | `isBatchAddMode \|\| selectionMode` og `else` |
| `:487`, `:618` | `isSwapMode \|\| isBatchAddMode \|\| selectionMode` | uden `isSwapMode` |
| `:488`, `:619` | `isSingleSelect = isSwapMode` | `false` |
| `:622-631` | `isSwapMode`-grenen | væk |

`:456` — PR-12's `lastPerformanceLabel`-gate — behandles i AC4.

## AC3 — hvor langt begravelsen går

`isSingleSelect = false` betyder ikke at parameteren kan slettes. `SelectionIndicator` kaldes med
`isSingleSelect = true` på `:565` og `:599`, og `QuickExercisePickerSheet.kt:342` bruger den også.
**Parameteren bliver. Kun bindingen til `isSwapMode` forsvinder.**

Derimod: `ExerciseLibraryViewModel.toggleExerciseSelection(id, isSwapMode)` (`:152-159`) har en
`setOf(id)`-gren der kun nås med `isSwapMode = true`. Efter AC2 sender ingen den. **Efterprøv med
en søgning at ingen kaldsteder er tilbage, og fjern så parameteren og grenen.** Skriv søgningen i
loggen.

Er `ExerciseLibraryRow`s `isSingleSelect`-parameter (`:846`) derefter altid `false` fra sit ene
kaldsted, så **lad den ligge** og notér det. Runden begraver swap-mode, ikke alt hvad der ligner
død kode; `variantOf` blev udtrykkeligt udskudt i forrige runde af samme grund.

## AC4 — PR-12's linje forlader biblioteket

`lastPerformanceLabel` (`ExerciseLibraryScreen.kt:979-995`) og kaldet på `:456` fjernes **fra
biblioteket**, men funktionen **slettes ikke** — den flytter til Del B.

Den er ren (`ExerciseWithMeta`, `LocalDate` → `String?`) og har seks tests
(`LastPerformanceLabelTest`). **Find den et sted der passer begge skærme og ikke skaber en ny
afhængighed fra loggen til biblioteket.** `ui/components/Formatters.kt` huser allerede
`formatRecencyBucket`, som den kalder — men vurdér selv om en DAO-type hører hjemme dér, og skriv
begrundelsen i loggen. `RecencyBucketTest` og `LastPerformanceLabelTest` skal begge stadig køre
og må ikke svækkes af flytningen.

`today`-`remember`'et (`:133-135`) flytter med, hvis biblioteket ikke længere bruger det.

---

# DEL B — PR-12 lander hvor byttet sker

## AC5 — pickeren får præstationsdata

`WorkoutSessionViewModel.loadExercisesForPicker` (`:2092-2098`) og `filterExercisePicker`
(`:2295-2315`) henter begge `exerciseRepository.allExercises.first()` — rene `Exercise`-objekter
uden præstationsdata.

`ExerciseRepository.getAllExercisesWithPerformance()` (`:14-16`) findes allerede og giver
`List<ExerciseDao.ExerciseWithMeta>`. Den er `suspend` og ét-shot; `allExercises` er en `Flow`,
men begge kaldsteder tager alligevel `.first()`, så der mistes ingen reaktivitet. **Skriv den
observation i loggen** — den er grunden til at skiftet er sikkert.

- `exercisePickerResults` (`WorkoutSessionViewModel.kt:235`, `:266`) skifter type til
  `ImmutableMap<MuscleGroup, ImmutableList<ExerciseDao.ExerciseWithMeta>>`.
- Grupperingen bliver `it.exercise.primaryMuscles`, filtreringen `it.exercise.name` osv.
- **Begge indlæsningsveje skal skifte.** Skifter kun den ene, viser en søgning andre data end en
  tom søgning — og det er præcis den slags forskel ingen opdager før den er i brug.

## AC6 — sheeten

`QuickExercisePickerSheet.kt:84-94`: `exercises`-parameteren skifter elementtype tilsvarende.

Linjen rendres **kun når `isSwapMode`** (`:93`, sat af `WorkoutCalendarScreen.kt:279`). Det er
ejerens E1 uændret: man vælger mellem to øvelser i swap, man tilføjer i add-mode.
`buildSessionFromScratch`-vejen (`WorkoutCalendarScreen.kt:300`) får ingen linje.

Teksten er den samme som PR-12 byggede: `"Last: 100×5 · 12d ago"`. **Genbrug funktionen fra
AC4 — skriv den ikke af.** Formen `vægt×reps` og `"Last: "`-præfikset skal blive ordret, så
loggens `"Last: …"` (`WorkoutSessionComponents.kt:496`) og denne stadig er samme konvention.

Brug sheetens egne rækkekomponenter og tokens. **Ingen ny rækketype.**

## AC7 — det du IKKE rører

1. **`confirmSwapFromLibrary`** (`WorkoutSessionViewModel`) og swap-logikken. Runden ændrer hvad
   der *vises* før valget, ikke hvad valget gør.
2. **Batch-add fra program-builderen** (`ProgramBuilderScreen.kt:891` → `Screen.ExerciseLibrary`
   med `isSelectionMode = true`). Den vej er levende og skal fortsætte uændret — efterprøv det
   eksplicit efter AC1's forenkling af `isBatchAddMode`.
3. **`variantOf`** (`ExerciseLibraryScreen.kt:854` m.fl.). Stadig udskudt, stadig ikke denne runde.
4. **Logskærmens `"Last: …"`** og **programlistens fem recency-tekster.** Ordret uændrede.

---

# Fælles

## AC8 — tests

- `WorkoutSessionViewModelTest` har mindst otte assertions på `exercisePickerResults`
  (`:318`, `:332`, `:345-351`, `:360`, `:380`). De skal følge typeskiftet — `it.name` bliver
  `it.exercise.name`. **Ret dem, svæk dem ikke**, og slet ingen.
- `ExerciseLibraryViewModelTest` skal overleve at `isSwapMode` forsvinder fra
  `toggleExerciseSelection`. Testede den single-select-grenen, så **slet ikke testen uden at sige
  det i loggen** — en test der beviste en gren, der viser sig aldrig at kunne nås, er selv et
  fund værd at skrive ned.
- Ny dækning på at linjen kommer i swap-mode og **ikke** i add-mode. Det er hele runden i én test.
- `LastPerformanceLabelTest` og `RecencyBucketTest` skal stadig køre efter flytningen.

## AC9 — grønt, hver for sig

`./gradlew testDebugUnitTest` og `./gradlew assembleDebug`, begge grønne. Tæl testene ved at
**parse XML-attributterne** i `app/build/test-results/` og skriv tallet i `docs/baseline.md`.
Baseline før runden er **737**.

## AC10 — dokumenterne

- **`docs/exercise-library/owner_decisions.md`:** E1 skal markeres **SUPERSEDED**. Beslutningen
  *"kun i swap-mode"* står ved magt; det var **stedet** der var forkert. Skriv hvorfor, ikke bare
  at den er overhalet — E1's konsekvenslinje peger på `ExerciseLibraryScreen.kt:456`, som ikke
  længere findes.
- **Ny post om begravelsen** med søgningen som bevis.
- **`docs/logging/`** får posten om at pickeren nu bærer præstationsdata.
- **`implementation_log.md`** i begge områder.

## Fælder

1. **Rør ikke telefonen.** Ingen adb, ingen builds til enhed, og **aldrig**
   `connectedAndroidTest` / `connectedDebugAndroidTest`: den afinstallerer appen og slettede
   ejerens fulde træningshistorik 2026-08-12 — 7.799 sæt tilbage til 2024. CLAUDE.md regel 3b.
2. **Bevis før du sletter.** Denne runde findes, fordi noget blev bygget på en gren, der ikke
   kunne nås. Enhver sletning skal have en søgning bag sig, og søgningen skal stå i loggen.
3. **Ingen ny definition af noget der har én.** `lastPerformanceLabel`, `formatRecencyBucket`,
   `formatWeight`, `SelectionIndicator`.
4. **Ingen migration, intet nyt databasefelt, ingen ny skærm.**

## Log

**Commit ikke uden at blive bedt om det.**
