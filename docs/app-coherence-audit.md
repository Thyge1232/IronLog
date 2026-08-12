# Helhedsgennemgang — er der en rød tråd?

**Dato:** 2026-08-12. **Grundlag:** læsning af pakkestruktur, domænelag, Room-entiteter,
navigation og de skærme der har været åbne under UX-runderne. **Ikke** grundlag: brug over
tid, og ikke en gennemgang af hver enkelt skærm på enheden.

De øvrige `docs/*-audit.md` handler om én skærm eller ét område. Denne handler om appen som
helhed: hænger den sammen, hvad mangler, hvad er ulogisk. ID-præfiks er `AC`, så et fund
herfra kan refereres uden at kollidere med `LX`, `PB`, `P` eller `B`.

---

## Tråden, sagt i én sætning

IronLog er ikke en logbog. Det er **en autoreguleret periodiseringsmotor med en logbog
hængt på**:

> programmet foreskriver → sessionen måler (RPE) → motoren dømmer → næste session
> foreskrives på dét

Den kæde er implementeret hele vejen igennem — `ProgressionEngine` dømmer
PROGRESS/HOLD/REGRESS, `BlockType` leverer uge-for-uge multiplikatorer, `ReadinessAdvisor`
blander søvn og stress ind, og log-rækkens `Plan: 8 reps @ 7.5` viser resultatet tilbage.
Det er ét sammenhængende argument fordelt over femten filer, og det er sjældent.

Detaljen der viser at tråden er tænkt og ikke tilfældig: RPE er nullable hele vejen ind i
motoren (`ProgressionEngine.kt:8-11`). Den gamle kode substituerede mål-RPE for en manglende
måling, hvilket fik et umålt sæt til at læse som "ramte præcist" og progrediere vægten på
det. Nogen har skelnet mellem *ingen data* og *data der ligner planen*.

Den første version af dette dokument påstod at tråden kun kører én vej — at appen aldrig
lytter tilbage. Det holdt ikke: noter per øvelse findes og virker. Se rettelsen i AC1, og
læs den som en advarsel om at en helhedsvurdering skrevet oven på grep-resultater kan tage
fejl af netop det den er skrevet for at bedømme.

---

## Prioriteret liste

Rækkefølgen er efter værdi per indsats, ikke efter hvor generende de er.

### AC1. ~~Appen lytter ikke~~ — halvt forkert, og løst 2026-08-12

**Rettelse først.** Den oprindelige version af dette fund påstod at appen ikke havde nogen
kanal til at modtage kvalitativ information fra løfteren. Det var forkert, og ejeren fangede
det med det samme: *"Der kan vel tilføjes note til hver øvelse via loggingskærmen."*

Det kan der. ⋮ på øvelsesrækken → **Add Notes / Edit Notes** → dialog →
`updateExerciseNotes` → `planned_exercises.notes`, og AI-rapporten læser den
(`AiReportEngine.kt:462`). Program-builderen skriver det samme felt. Kanalen har været der
hele tiden og virker.

**Hvordan fejlen opstod:** jeg søgte på `updateNote` og `setNote` — begge navne på feltet per
*sæt* — og konkluderede "ingen UI skriver noter". Feltet per *øvelse* hedder `notes`. Syvende
gang i dette repo at en grep-søgnings omfang skjuler netop det den blev skrevet for at finde.

**Det der faktisk var dødt**, og som nu er fjernet:

| Felt | Læsere | Skrivere |
|---|---|---|
| `set_inputs.note` (per sæt) | `AiReportEngine`, CSV-eksporten | **Ingen, nogensinde** |
| `set_inputs.painLevel` | `AnalyticsRepository` → model | **Ingen, nogensinde** |
| `set_inputs.painLocation` | samme | **Ingen, nogensinde** |

"Nogensinde" er ikke et skøn: `git log -S` finder ingen revision i repoets historie hvor der
tildeles en værdi til nogen af dem. Kolonnerne har eksisteret siden første commit og er NULL
i hver eneste række.

**Ejerens afgørelse:** alle tre slettes. Noter hører til på øvelsen, hvor de allerede virker.

**Udført** (`MIGRATION_36_37`, skemaversion 36 → 37):

- Felterne fjernet fra `SetInput` og `WorkoutExerciseSetJoin`
- `si.note`, `si.painLevel`, `si.painLocation` ud af begge `AnalyticsDao`-projektioner
- `WorkoutDao.updateNote` slettet — den kalderløse skrivevej
- `AiReportEngine`s "Set notes […]"-blok slettet; øvelsesnoten bliver stående
- CSV-eksportens `note`-kolonne fjernet fra både header og rækker
- Tabellen bygget om frem for `ALTER TABLE ... DROP COLUMN`, som kræver SQLite 3.35+ (API 31)
  mod appens minSdk 28

Ombygningen er sikker af en grund der er værd at holde adskilt fra MIGRATION_34_35's:
`set_inputs` er et **blad**. Ingen tabel peger på den, så `DROP TABLE` udløser ingen kaskade.
34_35 byggede en *forælder* om, og dér tog en kaskade engang 7.783 sæt med sig.

### AC2. Tre døde tabeller bliver båret rundt for evigt

`rpe_trend`, `deload_suggestions` og `deload_modifiers` (`PeriodizationEntities.kt`) har
**ingen læsere**. De rører kun `BackupDao` — altså bliver de taget backup af, gendannet og
båret gennem alle 26 migrationer uden nogensinde at blive brugt til noget.

Værre: `deloadModifiers` står som felt i log-skærmens UiState
(`WorkoutSessionViewModel.kt:243`) og fyldes aldrig med andet end `persistentListOf()`. En
læser vil tro der findes en deload-mekanik der ikke findes.

**Ejerens afgørelse 2026-08-12: tabellerne fjernes.**

**Udført** (`MIGRATION_37_38`, skemaversion 37 → 38):

- De tre entiteter slettet, og dermed hele `data/models/PeriodizationEntities.kt`
- Ni `BackupDao`-metoder (get/insert/clear × 3) og tre `BackupPayload`-felter væk
- `pendingDeloadSuggestion` og `deloadModifiers` ude af `WorkoutSessionState` og
  `UiMetaSnapshot` — begge blev båret gennem hele pipelinen og sammenlignet af
  `distinctUntilChanged()` ved hver emission, uden at nogen composable læste dem
- Tre `DROP TABLE IF EXISTS`. `IF EXISTS`, fordi en database gendannet fra en ældre backup
  ikke nødvendigvis bærer alle tre

**Ældre backup-filer virker uændret.** De bærer stadig `rpeTrends`, `deloadSuggestions` og
`deloadModifiers`; `ignoreUnknownKeys = true` gør at de nu bare ignoreres.

Verificeret mod rigtig SQLite med fremmednøgler slået **til**, med statements læst ud af
Kotlin-kilden: et logget sæt overlever, alle tre tabeller er væk, og migrationen kan køre to
gange uden fejl. En `DROP TABLE` er netop den operation der engang tog 7.783 sæt med sig i
MIGRATION_34_35 — forskellen er at ingen af de tre er forælder til noget.

### AC3. AI har en af fem faner, og er en udgang

AI-skærmen samler data, viser en privatlivsadvarsel og kopierer en prompt til udklipsholderen
så den kan indsættes i en anden app. Nyttigt — men det er et sted man *forlader* appen, ikke
et sted man opholder sig. Den ligger yderst til venstre i bundlinjen, altså først i
læseretningen, foran ANALYTICS og LOG.

**Ejerens afgørelse 2026-08-12: flyttes til Analytics, og pladsen bruges til Settings.**

AI-eksporten nås nu to steder: som handling i Analytics' topbar, ved siden af de tal den
eksporterer, og som en linje under Settings > Data. Bundlinjen er stadig fem faner — men
femte plads er nu et sted man vender tilbage til frem for en udgang. Se AC4.

### AC4. Der findes ingen indstillingsskærm

Stangvægt sættes i et ark i loggen. Hviletid i timer-baren. Muskelmål i et tredje ark. Tema
følger systemet uden valg (`Theme.kt` bruger `isSystemInDarkTheme()` direkte). Hver placering
er forsvarlig i sig selv — man justerer stangvægten dér hvor man møder stangen — men
konsekvensen er at der ikke findes ét sted at svare på *"hvad kan jeg egentlig stille på?"*.

Symptomet på samme sag: **Backup & Restore er appens eneste globale indstilling, og den bor i
en session-menu.** Samme dropdown holder "Edit Sets" og "Delete Workout", som handler om
denne ene session. Der er en divider imellem, og det er ikke nok.

**Ejerens afgørelse 2026-08-12: bygget**, i AI-fanens plads (AC3).

Skærmen blev **kortere end foreslået**, og begge nedskæringer var ejerens:

- **Stangvægt** røg fordi den ikke gjorde noget — se AC9.
- **Ugentlige muskelmål** hører til i loggens volumen-header, hvor de tal de styrer er på
  skærmen. Et mål redigeres mens man ser hvor langt man er igennem det.

Tilbage er det der ikke har et bedre hjem: hviletimerens defaults og de to dataeksporter.
Backup boede før i loggens overflow-menu ved siden af "Edit Sets" og "Delete Workout" —
sessionshandlinger — selvom den er appens eneste globale.

To af kontrollerne var ikke bare svære at nå — de kunne slet ikke nås:

| Indstilling | Før |
|---|---|
| Standard hviletid | **Blev aldrig gemt.** `restTimerDuration` levede kun i `WorkoutSessionState`, blev sat når en timer startede, og var 180 igen ved hver appstart. Dropdownen i timer-baren påstod at huske valget; det døde med processen |
| Dæmp musik når hvilet slutter | Præferencen blev **læst** af `WorkoutTimerService`, men intet kunne skrive den, så den var permanent `true` |

Ingen af dem er nye funktioner. Begge er den manglende halvdel af en.

Genbrug frem for kopier: `MuscleTargetEditorSheet` tager rene værdier og bruges nu fra begge
skærme, og builderens private `SettingRow` er forfremmet til `IronLogSettingRow` i
`ui/components/`. `computeEffectiveTarget` er trukket ud af `WorkoutSessionViewModel` til
`data/models/MuscleGroupTarget.kt` med ni tests — to skærme der hver udleder "det effektive
mål" er nøjagtig formen på regel 12's årsakse-fejl.

### AC5. Fire filer er blevet for store til at være sikre — LØST for den første

| Fil | Linjer før | Linjer efter |
|---|---|---|
| `WorkoutSessionViewModel.kt` | 3.627 | **3.312** |
| `ProgramBuilderScreen.kt` | 2.804 | urørt |
| `WorkoutSessionComponents.kt` | 2.660 | urørt |
| `AnalyticsScreen.kt` | 2.128 | urørt |

Det er dér de næste fejl kommer til at bo. CLAUDE.md indrømmede allerede konsekvensen: sæt-
logning, sideindlæsning og afslut-workout var utestede fordi de krævede en udfyldt page-cache.
En fil på 3.600 linjer er ikke i sig selv en fejl — men den var grunden til at testen ikke
blev skrevet.

#### Hvad der blev gjort, 2026-08-12

Målt i kilden før noget blev rørt:

| | |
|---|---|
| Referencer til `pageCache` i ViewModel'en | **91** |
| Cachen selv | `WorkoutSessionState.pageCache` (et felt i `_state`) |
| Den der fyldte den | `loadPageForDate`, 309 linjer |
| Repositories den kaldte undervejs | `loggingRepository` x4, `exerciseRepository`, `workoutRepository` |

**Det var ikke cachen der var problemet — det var indlæsningen.** Cachen er et felt, og et felt
kan altid sættes. Grunden til at de tre veje var utestede var at den eneste rute til en *udfyldt*
cache gik gennem `loadPageForDate`, som skulle have seks repository-kald stubbet i rigtig
rækkefølge før én `WorkoutPageState` fandtes. Derfor blev **indlæsningen** udskilt, ikke cachen.

Fire nye filer:

| Fil | Hvad | Tests |
|---|---|---|
| `WorkoutPageLoader.kt` | Interface med ét kald: `load(date, periodization)`. `DefaultWorkoutPageLoader` er de to faser (IO, så CPU). | — |
| `PageSupportCaches.kt` | De fem cacher, med ét navngivet spørgsmål per opslag i stedet for `_prCache.value[PrKey(a,b)] ?: 0.0` skrevet ud i hånden tre steder. | 20 |
| `WorkoutPageBuilders.kt` | De fire rene funktioner (`buildTargetDisplay`, `adjustStrategyForBlock`, `buildPreviewSetInputs`, `calculateLoadSuggestion`). De rørte aldrig ViewModel'en — de var utestbare udelukkende på grund af deres adresse. | 30 |
| `di/PageLoaderModule.kt` | `@Binds`, uscoped. | — |

Loaderen selv fik 29 tests bagefter mod mockede repositories — begge faser, inkl. hviledage
der ikke koster en eneste ekstra forespørgsel, legacy-strategirækker uden diskriminator, og
at et gemt `CUSTOM`-preset overlever en Peak-uge (regel 24).

`loadPageForDate` gik fra 309 til 79 linjer. Det der blev tilbage er generations-tælleren, jobbet
per dato og eviction af de fire dato-nøglede sidestrukturer — ægte ViewModel-ansvar.
Testene bruger `FakeWorkoutPageLoader`, som afleverer en færdigbygget side. **26 nye tests**
dækker nu sideindlæsning, sætlogning og afslut-workout (inkl. AC6's kropsvægt hele vejen ned i
kaldet til repositoriet).

**Ikke** en in-memory Room-database: den kræver instrumenterede tests, og dem kan denne telefon
ikke køre — CLAUDE.md regel 3b.

#### Fund, rettet efter ejerens afgørelse: et af-tik uden side skrev alligevel til databasen

Fundet af den første test der blev skrevet mod den nu tilgængelige kode — altså præcis det
udskillelsen var til for.

`toggleSetCompleted` starter med `val page = currentState.pageCache[date] ?: return@withLock`.
`return@withLock` forlader **lambdaen der er givet til `withLock`**, ikke coroutinen. Alt under
låsen kører derfor videre, og sættet bliver skrevet til databasen — mens den synlige halvdel
(sideopdatering, hviletimer, sessionsur) springes over.

Den dyre halvdel er ikke skrivningen — det er `sessionStartTime`, som aldrig bliver sat.
Sessionens varighed måles derfra, så et første sæt logget på den måde daterer sessionen fra
det *andet* sæt. Det er en stille datafejl i en historik der ikke kan rekonstrueres.

**Afgjort af ejeren 12/8: `return@launch`.** En toggle er hel eller slet ikke. Sæt-id'et giver
kun mening mod den side det kom fra, og uden den side er der intet at verificere det imod —
id'et kan pege på et sæt på en anden dato eller på et der er slettet. At droppe trykket er
synligt og kan gentages; at anvende det halvt er usynligt. Vinduet er i praksis smalt:
`invalidateCache` beholder siden og markerer den kun som indlæsende, så siden mangler kun hvis
den er evicted (ud over 30 cachede dage) eller aldrig indlæst — og i begge tilfælde kan
skærmen alligevel ikke vise en rigtig sæt-række for den dato.

#### Resten af listen

De øvrige tre filer er urørte, og det var med vilje: rækkefølgen var udskil først, skriv så
testene, og lad den første betale for sig før den næste røres. Den betalte 105 tests. Næste
kandidat er `WorkoutSessionComponents.kt` (2.660), som er ren UI og derfor en anden slags
opgave — den har ingen testgæld at indfri, kun læsbarhed.

### AC6. Manglende funktioner, rangeret

1. **Opvarmningssæt.** Der er *ingenting* om warm-up i kodebasen — nul træffere på
   `warmup`/`warmUp`. Appen foreskriver 87,5 kg × 8 og siger intet om vejen derhen. For en
   erfaren løfter måske acceptabelt, men det er et hul i "sessionen som helhed".
2. ~~**Kropsvægt.**~~ **Bygget 2026-08-12** som et valgfrit felt i afslutnings-arket,
   `MIGRATION_38_39`.

   Ejerens placering, og den rigtige: arket er det eneste tidspunkt appen allerede har
   opmærksomheden. Det er samtidig det **dårligste** tidspunkt at veje sig — efter træning, med
   varierende mad og væske — så feltet hedder "Bodyweight today" frem for noget der antyder
   "efter træning", og AI-eksporten skriver `(post-session, unfasted)` med, fordi en model der
   får en bar vægtserie læser 1,5 kg vand som en tendens.

   To aftagere fra dag ét, hvilket var betingelsen for overhovedet at bygge det — ellers var det
   `painLevel` om igen:

   - **AI-eksporten** skriver den i sessionens recovery-linje.
   - **PR-kortet** viser løftet i kropsvægte (`2.00x BW`) når sessionen har en aflæsning.
     `bodyweightMultiple` er **null** og ikke 1,0 uden aflæsning — et kort der trykte `1.00x` på
     to års gamle rekorder ville opfinde data.

   Kolonnen er nullable uden default. NULL betyder "sagde det ikke", og det er hvad hver eneste
   eksisterende række er.
3. ~~**En PR-liste.**~~ **Bygget 2026-08-12.** `Recent PRs`-kortet på Analytics, under
   styrke-grafen som det er toppunkterne af. Følger periode-chipsene som de øvrige kort.

   Udvælgelsen ligger i `domain/PrCalculator` med 15 tests, ikke i skærmen — en PR udledes nu to
   steder i appen (her og `isPrInSession`), og det er præcis regel 12's form.

   To ting værd at holde fast i:

   - **Rekorder søges over hele historikken, ikke over perioden.** `findPrs` ser alt; `recent`
     filtrerer bagefter. Havde forespørgslen været afgrænset, ville den første session i ethvert
     vindue have set ud som en rekord — samme opvarmnings-fælde som EMA'en i
     `OneRmTrendCalculator`.
   - **Én session sætter højst én rekord.** Første version gjorde ikke det, fordi
     `getExtended1RMCandidates` grupperer på reps og RPE ud over dato: en aften hvor der blev
     arbejdet op gennem 72,5×8 og 80×8 gav to rekorder, og kortet fyldtes med samme løft på samme
     dato. Femten grønne tests fangede det ikke; ét screenshot gjorde. Typen hed `DailyBest` og
     lovede noget forespørgslen ikke leverer — den hedder nu `SetRow`.

**Plade-beregner hører ikke på listen** — den er bevidst fjernet, se CLAUDE.md.

### AC8. En gendannelse taber lydløst enhver række med id 0

Fundet den hårde vej 2026-08-12: efter en gendannelse manglede præcis én øvelse ud af 153, og
tabet var lydløst — ingen fejl, ingen advarsel, gendannelsen meldte succes.

Mekanikken:

1. `Exercise.id` er `@PrimaryKey(autoGenerate = true)`. Room behandler værdien 0 som "ikke
   sat" og binder NULL i stedet.
2. Tabellen er netop ryddet, så SQLite tildeler rækken `rowid` **1**.
3. Den rigtige øvelse med id 1 indsættes et øjeblik senere med
   `OnConflictStrategy.REPLACE` — og skriver oven i den.

Nettoresultat: rækken forsvinder, og alt der peger på `exerciseId = 0` bliver en død
reference. I det konkrete tilfælde fire planlagte øvelser fra maj–juni med 10 loggede sæt,
plus én slot i et inaktivt program.

Det gælder **enhver** entitet med `autoGenerate = true` hvis en gemt række har id 0. Kun
`exercises` havde sådan en række her; de øvrige tabellers antal stemte præcist, hvilket er
hvad der gør diagnosen sikker frem for sandsynlig.

Rækken med id 0 var i øvrigt en tombstone (`isDeleted = true`) — en øvelse brugeren allerede
havde slettet. At den overhovedet fandtes med id 0 er sit eget spørgsmål, som denne
gennemgang ikke besvarer.

**Rettet for den konkrete backup** ved at pege de fem referencer over på den levende dublet
(id 129, samme navn) og fjerne tombstonen, hvorefter filen blev gendannet gennem appens egen
vej frem for et `UPDATE` mod en kørende database.

**Rettet i koden 2026-08-12:** `BackupPayload.withZeroIdsNormalized()` i
`data/backup/ZeroIdNormalizer.kt`. En ren funktion — ingen database, ingen Room, ingen I/O —
der kaldes i `BackupRepository.restore` **før** noget ryddes, så en fejl efterlader databasen
urørt. Den giver hver id-0-række `max + 1` og omskriver alle otte referencer, ikke kun den ene
der ramte her: fire deklarerede fremmednøgler plus fire udeklarerede
(`plannedExercises.exerciseId`, `slots.exerciseId`, `workouts.programId`, `workouts.dayId`).

Omnummerering frem for at bevare nullet: en `autoGenerate`-kolonne producerer aldrig 0, så en
id-0-række kan ikke være skabt af appen — den er skade, sandsynligvis fra en tidligere
gendannelse. At bevare den ville kræve at man går uden om Room's insert-vej for hver eneste
entitet for at redde netop den værdi der er anomalien.

Ti unit-tests, én per relation der kan bære en id-0-reference plus tre "lad være"-tilfælde:
en payload uden id-0 returneres som **samme instans** (så den normale vej ikke betaler i
kopier af 7.799 sæt), en allerede hængende reference opfindes der ikke en forælder til, og tom
payload håndteres uden at opfinde id'er.

**Og `resetSequences()` er slettet.** Den var en tom funktion under en kommentar der påstod
den var en "AUTOINCREMENT-kollision-guard". Den var ikke nogen: SQLite hæver selv
`sqlite_sequence` når man indsætter et eksplicit rowid over den nuværende værdi, hvilket blev
efterprøvet mod rigtig SQLite. En tom funktion under en selvsikker kommentar er værre end
ingen funktion — den læses som et løst problem.

### AC9. Stangvægten var en indstilling der ikke gjorde noget

Ejeren, da Settings-skærmen stod færdig: *"Virker funktionen barbell weight overhovedet?? Jeg
logger jo altid det samlede antal kg? og der er ingen platecalculator"*. Nej, den virkede ikke.

Kæden fulgt fra ende til anden:

```
DataStore → UserPreferences.barbellWeight
          → WorkoutSessionState → UiMetaSnapshot
          → WorkoutCalendarScreen → WorkoutSessionScreen
          → øvelseskortet → UnifiedSetRow   ← og her stopper det
```

`UnifiedSetRow` **erklærede** `barbellWeight` som parameter og læste den aldrig. `onChangeBarbell`
blev trådet hele vejen ned og aldrig kaldt. Grep over hele `app/src/main` uden store/små
bogstaver: ingen anden forbruger. Præferencen blev gemt, taget backup af, gendannet og migreret
— og påvirkede intet.

Årsagen er næsten sikkert at den fodrede plade-beregneren. `PlateCalculator.kt` findes ikke
længere (CLAUDE.md siger stadig at objektet er "tomt med vilje"; filen er slettet). Beregneren
gik, indstillingen blev stående uden aftager.

**Ejerens afgørelse: fjernes, og ingen plade-beregner.** Hele kæden er væk — seks filer,
`setBarbellWeight` i både ViewModel og repository, og feltet i `PreferencesSnapshot`. Ældre
backups bærer det stadig; `ignoreUnknownKeys` gør at de dekoder uændret.

**Hvordan det nåede så langt.** Jeg samlede den op i Settings uden at tjekke at den gjorde
noget — regel 13, auditér før du bygger, sprunget over for præcis den række. Havde jeg fulgt
tallet først, var rækken aldrig blevet skrevet. Det var ejeren der fandt symptomet ved at læse
skærmen, hvilket er regel 17 nøjagtigt som den er formuleret.

### AC10. Tema fulgte systemet, og femten farver fulgte det uanset hvad

Ejeren: *"Skal der være en indstilling til light / dark theme"*. Ja — men det afslørede en
fælde der lå og ventede.

`IronLogTheme` tog allerede `darkTheme` som parameter. Men **femten farve-accessorer i
`Theme.kt` kaldte `isSystemInDarkTheme()` direkte**, altså udenom temaet. Det var usynligt så
længe appen kun fulgte systemet, og ville være brudt i samme sekund den holdt op: en app tvunget
til lys ville have haft mørk kort-hairline, mørk `TextBlue`, mørke graf-ramper og en mørk
logo-flise. Femten steder, hver især forkert på sin egen lille måde.

**Rettet:** `LocalIsDarkTheme` — en `compositionLocalOf<Boolean?>` som `IronLogTheme` udfylder,
med en privat accessor der falder tilbage på systemet når værdien er `null`. Null betyder
"ingen har sagt det", hvilket sker i en `@Preview` eller udenfor temaet, og der er systemets
svar stadig det rigtige.

Valget læses i `MainActivity` og ikke inde i `IronLogTheme`, så temaet forbliver en ren funktion
af sit argument — det er dét der holder `@Preview` og en eventuel fremtidig screenshot-test i
stand til at bede om et bestemt skema.

**Verificeret på enheden:** telefonens system står i lyst tema. Med `Dark` valgt blev hele
log-skærmen mørk **inklusive logo-flisen**, som er en af de femten. Det er beviset for at
override'et driver dem og ikke systemet.

### AC7. Navigationskontrakten bærer indsætningsrester — LØST 2026-08-12

`Screen.kt:1` startede med `// ERSTAT HELE FILEN MED:` og havde `// ← tilføj` stående. Rent
kosmetisk, men det var den fil der definerer samtlige skærme i appen — og en instruktion til
en agent, efterladt i produktionskode, er en instruktion til den næste agent der læser den.

Ryddet: destinationerne står nu i den rækkefølge de nås i, `Backup` er flyttet ned til
Settings hvor den hører til efter AC3/AC4, og `AiExport` har fået nøjagtig én linje om hvorfor
den ikke længere er en fane. Klassen fik en kommentar om at `@Serializable` er nødvendig på
både den forseglede klasse og hvert enkelt objekt — udelades den på et argumentløst objekt,
fejler det ved navigation, ikke ved oversættelse.

---

## Hvad der er godt, og som ikke skal laves om

Skrevet ned fordi en fundliste ellers læser som om alt er galt.

- **Domænelaget er ægte adskilt.** `domain/` har ingen Android-afhængigheder og er fuldt
  testet. Træningslogikken kan diskuteres uden at diskutere Compose — og det er præcis den
  diskussion der er værd at have i denne app.
- **Historikken er immutabel.** `planned_workouts` gemmer `blockType` og `weekInBlock` som
  snapshot ved afslutning (`PlannedWorkout.kt:27-33`), så en session fra maj stadig ved
  hvilken blok den tilhørte, selvom programmet siden er redigeret eller slettet. Det problem
  opdager de fleste hobby-apps to år for sent.
- **Periodiseringsmodellen er sat op mod litteraturen og pinnet af en test.**
  Multiplikatorerne summerede før til et gennemsnit på 0,72, så en baseline på 12 sæt reelt
  bad om 8,6. Rettet, dokumenteret med tallet, og låst af `BlockTypeTest`.
- **Kommentarerne dokumenterer hvorfor, inklusive de forkastede alternativer.** Det er
  grunden til at UX-runderne overhovedet kunne gennemføres uden at gætte.
- **Visuelt sprog er nu konsistent:** kort, række, pille, tre knap-niveauer. Det var det ikke
  for ti runder siden.

---

## Beslutninger der venter på ejeren

| ID | Spørgsmål | Status |
|---|---|---|
| AC1 | Note per sæt eller per øvelse? | **Afgjort 12/8** — per øvelse, som allerede virkede. Smerte og sæt-noten slettet |
| AC2 | Skal deload-automatikken bygges færdig, eller skal de tre tabeller fjernes? | **Afgjort 12/8** — fjernet. `MIGRATION_37_38` dropper `rpe_trend`, `deload_suggestions`, `deload_modifiers` |
| AC3 | Bruges AI-eksporten dagligt? Ellers flyttes den ud af bundlinjen. | **Afgjort 12/8** — flyttet til Analytics; pladsen i bundlinjen gik til Settings |
| AC5 | Skal et tryk uden cachet side skrives til databasen? | **Afgjort 12/8** — nej. `return@launch`, så en toggle er hel eller slet ikke |

Ingen åbne beslutninger. Tabellen skal holdes ærlig: den er det eneste sted ejeren læser for at
vide hvad der venter på dem, og den stod med AC2 og AC3 som åbne i timevis efter begge var
afgjort.

---

## Verifikationsstatus for AC1's migration

`MigrationTest` er udvidet med `aLoggedSetSurvivesTheColumnDropFrom36ToCurrent`, som sår et
sæt på v36 med værdier i alle tre kolonner og kræver det tilbage bagefter. **Den har ikke
kunnet køre på telefonen:** MIUI afviser installationen af test-APK'en med
`INSTALL_FAILED_USER_RESTRICTED: Install canceled by user`. Almindelig `installDebug` virker;
det er kun instrumenterings-APK'en der blokeres, hvilket kræver "Installer via USB" i
udviklerindstillingerne.

Migrationens SQL er derfor kørt direkte mod rigtig SQLite i stedet, med statements læst ud af
Kotlin-kilden så det er dem der faktisk shipper der testes. Alle otte kontroller passerer:

- hver række overlever ombygningen
- det loggede sæt beholder vægt, reps, RPE, volumen, e1RM og begge tidsstempler
- et sæt hvis forælder-øvelse mangler bliver kopieret med, ikke tabt
- alle tre kolonner er væk, og kolonnelisten matcher det eksporterede v37-skema præcist
- indekset er genskabt
- `AUTOINCREMENT`-sekvensen overlever: næste id efter 7.783 blev 7.784, ikke et genbrugt id

Det dækker det der kan ødelægge data. Det dækker **ikke** Room's egen skemavalidering ved
åbning — den kræver `MigrationTest` på en enhed. Skal den køres, skal telefonen slippe
test-APK'en ind.
