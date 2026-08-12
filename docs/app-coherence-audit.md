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

**Men tråden kører kun én vej.** Se AC1.

---

## Prioriteret liste

Rækkefølgen er efter værdi per indsats, ikke efter hvor generende de er.

### AC1. Noter og smerte kan læses, men ikke skrives — appen lytter ikke

Motoren dømmer på tre tal: vægt, reps, RPE. Løfteren har ingen kanal til at sige *"skulderen
gjorde ondt"*, *"dårlig dag"*, *"stangen gled"*. RPE bliver bedt om at bære alt det, og RPE
kan ikke skelne mellem tungt og forkert.

Plumbing'en findes i forvejen — det er kun skrivehalvdelen der mangler:

| Led | Status |
|---|---|
| `SetInput.note`, `painLevel`, `painLocation` | Findes (`SetInput.kt:33,38,39`) |
| `WorkoutDao.updateNote(id, note, now)` | Findes (`WorkoutDao.kt:513`) — **nul kaldere** |
| AI-rapporten læser noter | `AiReportEngine.kt:466` udskriver `set 3: "…"` til modellen |
| CSV-eksporten læser noter | `AiExportViewModel.kt:700` |
| UI der skriver en note | **Findes ikke** |
| UI der skriver eller viser smerte | **Findes ikke** — `painLevel` læses helt op i `AnalyticsRepository.kt:290` og vises aldrig |

Det er den værste af de tre former for død kode: ikke ubrugt, men *halvt* brugt. Læsesiden
lover indhold som skrivesiden aldrig kan levere, og AI-eksporten lover modellen noter der
altid er tomme.

**Anbefaling:** byg skrivesiden. Note per sæt hører til i sæt-rækkens langtryk eller i ⋮-menuen
på øvelsen; smerte hører formentlig til i afslutnings-arket ved siden af søvn og stress,
ikke per sæt. **Ejerbeslutning:** per sæt eller per øvelse — det afgør om smerte kan spores
til en bevægelse eller kun til en dag.

### AC2. Tre døde tabeller bliver båret rundt for evigt

`rpe_trend`, `deload_suggestions` og `deload_modifiers` (`PeriodizationEntities.kt`) har
**ingen læsere**. De rører kun `BackupDao` — altså bliver de taget backup af, gendannet og
båret gennem alle 26 migrationer uden nogensinde at blive brugt til noget.

Værre: `deloadModifiers` står som felt i log-skærmens UiState
(`WorkoutSessionViewModel.kt:243`) og fyldes aldrig med andet end `persistentListOf()`. En
læser vil tro der findes en deload-mekanik der ikke findes.

**Anbefaling:** beslut om deload-automatikken skal bygges færdig eller droppes. Droppes den,
så fjern tabellerne i én migration og fjern feltet fra UiState. Skal den bygges, hører den
sammen med AC1 — den mangler netop det signal om hvordan løfteren har det, som noter og
smerte ville levere. **Ejerbeslutning.**

### AC3. AI har en af fem faner, og er en udgang

AI-skærmen samler data, viser en privatlivsadvarsel og kopierer en prompt til udklipsholderen
så den kan indsættes i en anden app. Nyttigt — men det er et sted man *forlader* appen, ikke
et sted man opholder sig. Den ligger yderst til venstre i bundlinjen, altså først i
læseretningen, foran ANALYTICS og LOG.

**Anbefaling:** flyt den ind under Analytics (en handling i toppen af den skærm, eller et
punkt i dens menu) og frigiv fanepladsen. Fire faner er også en roligere bundlinje end fem.
**Ejerbeslutning** — hvis eksporten bruges dagligt er argumentet svagere.

### AC4. Der findes ingen indstillingsskærm

Stangvægt sættes i et ark i loggen. Hviletid i timer-baren. Muskelmål i et tredje ark. Tema
følger systemet uden valg (`Theme.kt` bruger `isSystemInDarkTheme()` direkte). Hver placering
er forsvarlig i sig selv — man justerer stangvægten dér hvor man møder stangen — men
konsekvensen er at der ikke findes ét sted at svare på *"hvad kan jeg egentlig stille på?"*.

Symptomet på samme sag: **Backup & Restore er appens eneste globale indstilling, og den bor i
en session-menu.** Samme dropdown holder "Edit Sets" og "Delete Workout", som handler om
denne ene session. Der er en divider imellem, og det er ikke nok.

**Anbefaling:** en indstillingsskærm der *samler* det der allerede findes (stangvægt,
hviletid, muskelmål, backup) frem for at flytte det. De kontekstuelle genveje beholdes.

### AC5. Fire filer er blevet for store til at være sikre

| Fil | Linjer |
|---|---|
| `WorkoutSessionViewModel.kt` | 3.627 |
| `ProgramBuilderScreen.kt` | 2.804 |
| `WorkoutSessionComponents.kt` | 2.660 |
| `AnalyticsScreen.kt` | 2.128 |

Det er dér de næste fejl kommer til at bo. CLAUDE.md indrømmer allerede konsekvensen: sæt-
logning, sideindlæsning og afslut-workout er utestede fordi de kræver en udfyldt page-cache.
En fil på 3.600 linjer er ikke i sig selv en fejl — men den er grunden til at testen ikke
blev skrevet.

**Anbefaling:** ikke en oprydning for oprydningens skyld. Skær page-cachen ud af
`WorkoutSessionViewModel` som en seam der kan fakes, og lad testdækningen af sæt-logning være
det der betaler for udskillelsen.

### AC6. Manglende funktioner, rangeret

1. **Opvarmningssæt.** Der er *ingenting* om warm-up i kodebasen — nul træffere på
   `warmup`/`warmUp`. Appen foreskriver 87,5 kg × 8 og siger intet om vejen derhen. For en
   erfaren løfter måske acceptabelt, men det er et hul i "sessionen som helhed".
2. **Kropsvægt.** Findes ikke. Betyder at e1RM ikke kan relateres til noget, at
   kropsvægtsøvelser ikke kan logges meningsfuldt, og at fremgang kun kan måles i stangvægt.
3. **En PR-liste.** `getActualPR` findes (`AnalyticsRepository.kt:675`) og bruges til
   *"3 PRs"* i sessionsopsummeringen, men der er ingen skærm hvor de kan ses. Det er den mest
   motiverende data appen har, og den vises i to sekunder efter en session.

**Plade-beregner hører ikke på listen** — den er bevidst fjernet, se CLAUDE.md.

### AC7. Navigationskontrakten bærer indsætningsrester

`Screen.kt:1` starter med `// ERSTAT HELE FILEN MED:` og har `// ← tilføj` to steder. Rent
kosmetisk, men det er den fil der definerer samtlige skærme i appen.

**Anbefaling:** ryd op næste gang filen alligevel røres. Ikke en runde værd i sig selv.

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

| ID | Spørgsmål |
|---|---|
| AC1 | Note per sæt eller per øvelse? Og hører smerte i afslutnings-arket frem for på sættet? |
| AC2 | Skal deload-automatikken bygges færdig, eller skal de tre tabeller fjernes? |
| AC3 | Bruges AI-eksporten dagligt? Ellers flyttes den ud af bundlinjen. |
