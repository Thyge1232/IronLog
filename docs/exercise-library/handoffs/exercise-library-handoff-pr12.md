# HANDOFF — exercise-library · PR-12 + PR-11: ét felt kobles til, to slettes

Skrevet 2026-08-14. Egen fil, ikke en ny version af `exercise-library-handoff.md`.

Worktree `agents/library-recency`, cuttet fra `ux/fase-1` @ `648834e`. Baseline: **725** tests.

---

## Hvad runden er

To fund fra delta-reviewet (`docs/product-review/2026-08-14-product-review-delta.md`), begge i
DAO-laget, begge små. Det ene felt bliver **koblet til**, de to andre bliver **slettet**. De rører
ikke samme filer, og de kan bygges i vilkårlig rækkefølge.

| Fund | Hvad | Prioritet |
| --- | --- | --- |
| **PR-12** | `ExerciseDao` henter sidste præstation, og biblioteket viser den ikke | Medium |
| **PR-11** | `ProgramDao` beregner volumen og tonnage, som blev fjernet fra skærmen i juli | Low |

---

# PR-12 — sidste præstation når frem til swap-beslutningen

## Baggrund

`ExerciseDao.getAllExercisesWithLastPerformance` (`ExerciseDao.kt:22-43`) joiner det seneste
gennemførte sæt på hver øvelse ind i `ExerciseWithMeta` (`:13-19`). Objektet rejser hele vejen —
repository (`ExerciseRepository.kt:14-15`), ViewModel (`ExerciseLibraryViewModel.kt:66`), skærm
(`ExerciseLibraryScreen.kt:821`) — og **`lastWeight`, `lastReps` og `hasLastPerformance` bliver
aldrig læst.** Rækkens sekundære linje er `metaLabel` (`ExerciseLibraryScreen.kt:840-851`), som
kun er udstyr og brand.

Beslutningen det rammer, er *"byt en øvelse ud?"* — klassificeret `DELVIST`. Biblioteket åbnes i
swap-mode (`ExerciseLibraryScreen.kt:112`, `:163` `"SELECT TO SWAP"`), og løfteren vælger
erstatning ud fra navn og udstyr alene, mens tallene ligger i samme query.

**Det er ikke PR-01 om igen.** Dér var *slet* det rigtige, fordi visning ville give to definitioner
af fatigue. Her findes ingen konkurrerende definition: logskærmen viser allerede `"Last: …"`
(`WorkoutSessionComponents.kt:496`), så samme konvention i biblioteket er én definition, ikke to.

## Ejerens tre beslutninger, 2026-08-14

| # | Spørgsmål | Valg |
| --- | --- | --- |
| E1 | Hvor vises den? | **Kun i swap-mode** |
| E2 | Hvad står der? | **Tal + hvor længe siden** |
| E3 | Kommer PR-11 med? | **Ja, samme runde** |

E1 er begrundet: `isSwapMode` er allerede ført ind i skærmen og når frem til rækken, tallet står
præcis hvor beslutningen træffes, og browselisten holdes ren. **Vis den ikke i almindelig
browsing, ikke i batch-add.** `isBatchAddMode` (`TrainingProgramNavHost.kt:144`) er en *anden*
tilstand og skal ikke have linjen.

---

## AC1 — datoen ud af SQL'en

Subqueryen beregner allerede `MAX(si.createdAt) as maxCreatedAt` (`ExerciseDao.kt:33`) og
**selecter den ikke ud**. Det er derfor recency er gratis: én kolonne i den ydre SELECT og ét felt
på dataklassen.

- Tilføj `latest.maxCreatedAt as lastPerformedAt` til den ydre SELECT (ved siden af
  `:25-26`).
- Nyt felt på `ExerciseWithMeta`. **Giv det en default (`= null`)** — `ExerciseLibraryViewModelTest`
  bygger objektet i en helper (`:49-59`) og må ikke brydes af et nyt påkrævet felt.
- Typen skal matche det `createdAt` er gemt som. **Slå det op i `SetInput`-entiteten frem for at
  gætte**, og se efter en eksisterende Room `TypeConverter` — appen har allerede konvertere, og en
  ny til samme type er CLAUDE.md regel 14's fejlform.

**Bemærk hvad `GROUP BY` her faktisk returnerer.** Subqueryen grupperer på `pe.exerciseId` og
vælger bare `si.weight`, `si.reps` sammen med `MAX(si.createdAt)`. Det virker kun fordi SQLite har
en dokumenteret udvidelse: ved bare kolonner sammen med `MAX()`/`MIN()` tages de fra netop den
række der bar maksimum. Det er ikke standard-SQL, men det er den database appen kører på, og
adfærden er garanteret. **Skriv det i en kommentar over queryen** — den næste læser vil ellers
enten "rette" den eller mistro tallet.

## AC2 — hvad linjen siger

Et sæt, ikke en session:

> **Queryen giver det seneste gennemførte `set_input`, ikke hele sidste session.** Logskærmens
> `"Last: …"` (`WorkoutSessionComponents.kt:312-325`) samler alle sæt fra sidste session og kan
> skrive `"3 × 100×5"`. Bibliotekets linje kan kun sige ét sæt.

Skriv derfor **ikke** en tekst der lover en session. `"Last: 100×5 · 12d ago"` er sand;
`"Last session: …"` er ikke.

- Vægt og reps formateres med den **eksisterende** `formatWeight`, den samme logskærmen bruger.
  Find den og importér den. Skriv den ikke af.
- Rækkefølgen er `vægt×reps`, uden mellemrum om `×` — logskærmen skriver
  `"${formatWeight(...)}×${...}"` (`:322`), og to konventioner for samme tal to skærme fra
  hinanden er præcis det regel 14 findes for.
- Findes ingen sidste præstation (`hasLastPerformance` falsk), **udelad linjen helt.** Ingen
  pladsholder, ingen "Never performed". Begrundelsen står allerede i kodebasen, i `formatRecency`s
  kommentar (`TrainingProgramListScreen.kt:98-101`): teksten bar kun fraværet af data og blev
  gentaget på fem rækker i træk. Samme fejl må ikke genopstå her.

## AC3 — recency, og den ene funktion der allerede findes

`formatRecency` (`TrainingProgramListScreen.kt:102-113`) laver allerede bucketing d → w → mo:

```
days <= 0  -> "Trained today"
days == 1  -> "Last trained 1d ago"
days < 7   -> "Last trained ${days}d ago"
days < 30  -> "Last trained ${days / 7}w ago"
else       -> "Last trained ${days / 30}mo ago"
```

Den er `private` og dens ordlyd er programspecifik — `"Last trained 12d ago"` er forkert om en
øvelse i en swap-liste.

**Kopiér den ikke.** Udtræk **bucketingen** — den del der bliver `"12d ago"` / `"2w ago"` /
`"3mo ago"` — til én delt funktion, og lad `formatRecency` sætte sit `"Last trained "`-præfiks
foran den. Så findes tærsklerne 7/30 ét sted. Bibliotekets linje bliver
`"Last: 100×5 · " + bucket`.

`days <= 0` er en særlig sag: `"Trained today"` er en hel sætning, ikke et bucket. Vælg selv om
den delte funktion returnerer `"today"` og programlisten særbehandler, eller om
programlistens gren bliver stående uden for det delte. **Begge er forsvarlige — skriv i loggen
hvilken du valgte og hvorfor**, og hold `TrainingProgramListScreen`s tekst *ordret uændret* i alle
fem grene. Runden må ikke ændre programlistens ordlyd.

Hvor den delte funktion skal ligge, afgør du efter hvad kodebasen allerede gør. Kig efter en
eksisterende formateringsfil under `ui/` før du opretter en ny.

## AC4 — rækken

`ExerciseLibraryRow` (`ExerciseLibraryScreen.kt:820-832`) har **ét** kaldsted (`:442`). Ny
parameter med default, så signaturen ikke tvinger andre kald frem.

Kaldstedet kender allerede `isSwapMode` (det bruges `:457` og `:472`), så gaten sættes der. Læg
ikke `isSwapMode` ind som parameter på rækken hvis en nullable streng gør det samme — **rækken
skal ikke kende til modes; den skal kende til den tekst den skal vise.** Er strengen null,
rendres linjen ikke.

Linjen hører under `metaLabel`-linjen, i samme `RowMeta`-rolle som logskærmen bruger
(`WorkoutSessionComponents.kt:496`). Brug de eksisterende komponenter og tokens —
`ScreenPadding`, `SetRowHeight` og resten af `IronLogRow`-kaldet er allerede sat.

**Bemærk højden.** `IronLogRow` kaldes med `minHeight = SetRowHeight` (`:864`). En ekstra tekstlinje
kan skubbe rækken over den højde. Det er sandsynligvis fint — men efterprøv at det er `minHeight`
og ikke en fast højde, og skriv i loggen hvad du fandt.

## AC5 — det du IKKE skal røre

1. **`FlatVariantGroupRow`** (`ExerciseLibraryScreen.kt:465`). Den repræsenterer flere øvelser på
   én række; ét sæt tal ville være misvisende. Uændret.
2. **`variantOf`-parameteren** (`ExerciseLibraryRow`, `:832`, brugt `:838` og `:841`). Du vil
   opdage at **ingen kaldsteder sætter den** — den er altid null, og hele
   `variantOf != null`-grenen er død. **Ret det ikke i denne runde.** Skriv det ned i
   `implementation_log.md` som et kandidatfund, så det kan tages op med ejeren. Runden bliver
   ikke bredere end de to fund.
3. **Logskærmens `"Last: …"`.** Uændret.
4. **Programlistens fem recency-tekster.** Uændret, ordret.

---

# PR-11 — to subqueries uden læser

`ProgramSummary.weeklySets` og `estimatedTonnage` (`ProgramDao.kt:50-51`) beregnes af hver sin
korrelerede subquery (`:62-73`) ved hver indlæsning af programlisten. **De har nul læsere.**

Bekræftende søgning, kørt 2026-08-14 på `ux/fase-1` @ `648834e`:

```
grep -rn "weeklySets\|estimatedTonnage" app/src/ --include=*.kt
```

fire hits, alle fire i `ProgramDao.kt` selv (`:50`, `:51`, `:66`, `:73`). **Kør den igen i dit
eget træ før du sletter, og skriv resultatet i loggen** — CLAUDE.md's regel om at bevise et felt
er ubrugt, ikke antage det.

## Historikken, som afgør hvad anbefalingen er

Begge felter blev vist på programlisten fra `9d589f7` (2026-04-19) som `"${summary.weeklySets}s/wk"`
og tonnage i tusinder. `estimatedTonnage` blev fjernet fra UI i `3542106` (07-23), `weeklySets` i
`95b114c` (07-24). Ved fjernelsen stod labelen allerede som `"…s"` — **`"/wk"`-suffikset var
droppet forinden.**

Det er altså ikke unået logik. Det er et **levn fra uge-æraen**: appen er gået fra uge- til
rotationsenheder (`RotationVolumeBar`, `WorkoutCalendarComponents.kt:124`; `scaleWeeklyTarget`,
`RotationCalculator.kt:215`). Nogen ramte enhedsproblemet i juli og fjernede *enheden* frem for at
rette tallet — og fjernede så hele chippen dagen efter.

## AC6 — sletningen

Fjern begge felter fra `ProgramSummary` og begge subqueries fra queryen.

- **Genopliv dem ikke.** Anbefalingen er sletning, ikke at vise felterne igen.
- `lastTrainedDate`, `daysCount`, `exerciseCount` og `dayNames` bliver. De har læsere.
- Felterne har defaults (`= 0`, `= 0.0`), så konstruktørkald andre steder kan være uden dem —
  søg efter `ProgramSummary(` og efterprøv at intet testfixture sætter dem ved navn.
- **Ingen migration.** Det er en `@Query`-projektion, ikke en tabel. Rør ikke skemaet, rør ikke
  `data/local/migrations/`.

## AC7 — logfør at fjernelsen var udokumenteret

Fjernelsen fra UI i juli står **ikke** i `docs/program-list/owner_decisions.md` — den skete i
store "Overhaul"-commits før beslutningsloggen begyndte 2026-08-12. Den er altså udokumenteret
snarere end besluttet.

Skriv derfor en post i `docs/program-list/owner_decisions.md` der fastholder **både** at felterne
fjernes nu, **og** at den oprindelige UI-fjernelse ikke var logget. Det andet er pointen: næste
læser skal kunne se at der ikke findes en ejerbeslutning at slå op.

---

# Fælles

## AC8 — tests

- **`WellnessSignal`-style ren enhedstest hvor det kan lade sig gøre.** Bucketingen fra AC3 er en
  ren funktion og skal testes direkte: 0 dage, 1, 6, 7, 29, 30, og en stor værdi.
- `ExerciseLibraryViewModelTest` skal stadig være grøn med det nye felt.
- Testene bevises på **adfærd**, ikke på at koden kompilerer: en øvelse uden sidste præstation
  giver ingen linje; en med giver både tal og recency.
- Er der en eksisterende test der læser `ProgramSummary`, skal den overleve sletningen.

## AC9 — grønt, hver for sig

`./gradlew testDebugUnitTest` og `./gradlew assembleDebug`, begge grønne.

Tæl testene ved at **parse XML-attributterne** i `app/build/test-results/` — ikke ved at læse
Gradles output — og skriv tallet i `docs/baseline.md` med en linje der siger hvad der kom til.
Baseline før runden er **725**.

## Fælder

1. **Rør ikke telefonen.** Ingen adb, ingen builds til enhed, og **aldrig**
   `connectedAndroidTest` / `connectedDebugAndroidTest`: den afinstallerer appen og slettede
   ejerens fulde træningshistorik 2026-08-12 — 7.799 sæt tilbage til 2024. CLAUDE.md regel 3b.
   Fejler en installation, er det beskyttelse, ikke en forhindring.
2. **Ingen ny skærm, intet nyt felt i databasen, ingen migration.** Alle data findes.
3. **Ingen ny definition af noget der allerede har én.** `formatWeight`, recency-bucketingen,
   `"Last: "`-konventionen, `RowMeta`. Regel 14 har kostet denne kodebase tre gange.
4. **Runden bliver ikke bredere.** Finder du noget (og du finder `variantOf`), så skriv det i
   loggen. Byg det ikke.

## Log

`docs/exercise-library/` har hverken `owner_decisions.md` eller `implementation_log.md` — opret
begge, med samme format som `docs/program-list/owner_decisions.md`. PR-11's post hører hjemme i
`docs/program-list/owner_decisions.md`, ikke i exercise-library.

Skriv **fravalgene** med, ikke kun valgene: E1's fravalg af "altid i biblioteket", E2's fravalg af
"kun tal" og "kun recency", og AC3's valg omkring `"Trained today"`.

**Commit ikke uden at blive bedt om det.**
