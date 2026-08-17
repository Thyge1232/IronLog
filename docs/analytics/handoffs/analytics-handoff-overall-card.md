<!-- version: 1 -->

# HANDOFF — analytics: de tre øverste kort på Whole Body samles til ét "Overall"

- **Screen name:** analytics
- **Slug:** overall-card
- **Dato:** 2026-08-17
- **Kilde:** ejerinstruks direkte, ikke en ANALYSÉR-runde. Denne handoff specificerer en beslutning ejeren har truffet, og efterprøver dens forudsætninger — den diagnosticerer ikke skærmen forfra.

## Device evidence

Evidensen er dels enheds-captures, dels **Roborazzi-goldens** — og for den ene tilstand, hvor de er uenige, er goldenen den gyldige.

| Fil | Tilstand | Optaget |
| --- | --- | --- |
| `app/src/test/screenshots/block-outcome-card-large-font.png` | Blokdommen ved `fontScale` 1,3, **efter** ombrydningsrettelsen | Roborazzi, 20:00 |
| `app/src/test/screenshots/block-outcome-card-light.png` | Blokdommen, lyst tema | Roborazzi, 17:36 |
| `app/src/test/screenshots/block-outcome-card-dark.png` | Blokdommen, mørkt tema | Roborazzi, 17:36 |
| `app/src/test/screenshots/readiness-legend.png` | Readiness-legenden, normal fontskala | Roborazzi, 20:00 |
| `docs/analytics/screenshots/analytics-body-4w-overall-foer.png` | Whole Body, 4 uger, hele toppen med alle tre kort. `font_scale` 1,0 | Enhed, 19:17 |
| `docs/analytics/screenshots/analytics-body-4w-overall-fontscale13-foer.png` | Samme ved `font_scale` 1,3 — **forældet, se nedenfor** | Enhed, 19:18 |

**Input-status:**

- **Enheds-captures: middel konfidens.** Begge er taget FØR ombrydningsrettelsen blev installeret 20:00. Ved `font_scale` 1,0 er billedet uændret af rettelsen — bevist ved at ingen eksisterende golden blev ændret i den runde — så `-foer.png` er gyldig for helheden og er den eneste evidens der viser **alle tre kort sammen**.
- **`fontscale13`-billedet er overhalet.** Det viser den gamle ombrydning, hvor `6` stod alene i slutningen af linje 1 og `down` alene på linje 2. Goldenen `block-outcome-card-large-font.png` viser tilstanden efter rettelsen, hvor `6 down` holdes samlet. **Brug goldenen, ikke billedet**, når ombrydning skal vurderes.
- **Goldens: høj konfidens.** De er deterministiske, renderet i `w393dp-h873dp-440dpi` og verificeret af `verifyDesign` i samme runde de blev optaget.
- **Frisk enheds-capture 20:25 fejlede:** `adb devices` gav `no devices/emulators found`. En 0-byte PNG blev skrevet og slettet igen frem for at stå som evidens.
- **Intet UI-dump for denne runde.** Alle dp-påstande er derfor `[UMÅLT]`. **De skal lukkes med en Roborazzi-måling på det rendrede layout — ikke med en probe på et enheds-billede**, og ikke ved at hente enheden frem igen.
- Skærmstørrelse og density er ikke hentet i denne runde. Kendt fra tidligere: 1080x2400, density 440 (2,75 px/dp) — **ESTIMATE her.**
- Offline-test: ikke relevant.

## Executive summary

**Score: 3 af 5.** Skærmens tal er rigtige og dens beslutninger er velbegrundede hver for sig; problemet er formen. De tre øverste kort viser tilsammen ni tal i fem KPI-tiles, hvoraf **tre er udledt af de andre**, og de tre kort bærer samme ramme, samme rytme og samme vægt — hvilket fortæller løfteren at alt er lige vigtigt.

**Værste blocker: redundansen i Frequency.** Kortet viser `29` to gange og et tal der er `29 − 18`. Det er ikke en smagssag; det er samme information sat to gange med forskellig etiket.

## Measured findings

### F1 — Frequency viser tre udledte tal ud af seks

Målt i kilden, `TrainingFrequencyCalculator.kt:66` og `:72-75`: `restDays` er `daysElapsed − trainingDays`, og begge rater er den samme størrelse ganget med `7 / daysElapsed`.

| Vist i dag | Værdi | Status |
| --- | --- | --- |
| Sessions/week | 4,3 | bærende |
| sublabel | 18 in 29 days | bærende |
| Rest days/week | 2,7 | **udledt** — `7 − 4,3` |
| sublabel | 11 in 29 days | **udledt** — `29 − 18`, og `29` er allerede vist |

**Fælde, som builderen skal kende:** `restDays` regnes af `trainingDays` (distinkte dage), mens `sessionsPerWeek` regnes af `sessions`. Træner løfteren to gange på én dag, summer de to rater **ikke** til 7. Begrund derfor ikke fjernelsen med "det er bare 7 minus" — begrund den med at hviledage ikke bærer information ud over træningsdage.

### F2 — RPE Adherence er ikke redundant, men er kryptisk mærket

De tre tal er tre forskellige fakta: andel sæt på måltallet, gennemsnitlig afvigelse i RPE-point, og ændring mod forrige periode. Ingen af dem kan udledes af de andre. Men etiketterne `Avg vs plan` / `RPE points` og `vs prev 4w` / `pp` er forkortelser, valgt fordi en KPI-tile er smal — ikke fordi indholdet er kort.

### F3 — Gennemsnitlig varighed findes ikke, og feltet er ungt

`durationMinutes` findes på workout-entiteten og bruges i post-session-opsummeringen og AI-eksporten. **Ingen aggregering beregner et gennemsnit** — søgt på `durationMinutes` sammen med avg/average/sum/mean: to hits, ingen af dem et gennemsnit.

Udfyldningsgrad målt på ejerens eksport af 2026-08-17, 455 gennemførte sessioner:

| Vindue | Med varighed | Andel |
| --- | --- | --- |
| Hele historikken | 10 af 455 | **2 %** |
| Seneste 4 uger | 10 af 18 | **56 %** |

Fordeling på de ti: min 35, median 56, middel 59, max 73 minutter. Ingen urimelige værdier — intet over 240 og intet under 10.

**Det er ikke et dødt felt, det er et nyt.** Alle ti målinger ligger i de seneste fire uger. Konsekvensen er, at rækken er ærlig ved 4 uger og nærmest tom ved 3 måneder og 1 år, og skærmen har en periodevælger.

### F4 — AI-slop, punkt 0

Begge de to tells der kan opstå i Compose/M3 er til stede: **ét stort tal pr. kort med en billedtekst under** (fem gange), og **ens kort på stribe** (tre gange). Testen er stump: hvis nogen sagde at skærmens top var AI-genereret, ville det være troværdigt.

## Prioriteret action-tabel

| ID | Severity | Component | Problem | Specification | Success metric |
| --- | --- | --- | --- | --- | --- |
| OC-01 | High | BlockOutcomeCard, RpeAdherenceCard, FrequencyCard | Tre kort, samme vægt, ni tal | Ét kort med titlen `Overall` og rækker frem for tiles | Tre kort bliver ét; antal viste tal falder fra ni til seks |
| OC-02 | High | FrequencyCard | `29` vist to gange, `11` er `29 − 18` | Hviledage udgår helt, både rate og sublabel | Ingen værdi på kortet kan regnes ud af de øvrige |
| OC-03 | Medium | Ny række | Gennemsnitlig varighed findes ikke | Ny aggregering over periodens sessioner med varighed | Rækken viser middelværdi og hvor mange sessioner den hviler på |
| OC-04 | Medium | Ny række | Rækken er tom for lange perioder | Rækken skjules under en dækningstærskel frem for at vise et gennemsnit af tre sessioner ud af 200 | Ved 1 år vises rækken ikke, eller den viser sin dækning eksplicit |
| OC-05 | Low | RpeAdherenceCard | Kryptiske forkortelser valgt af pladshensyn | En række kan bære en hel etiket; `pp` og `RPE points` skrives ud | Ingen forkortelse på kortet kræver forklaring |

## Detailed specifications

### OC-01 — kortets struktur

**Måltilstand:** Ét kort øverst på Whole Body med titlen `Overall`, indeholdende blokdommen og tre mærkede rækker.

Rækkefølge, og den er ikke vilkårlig — dommen først, fordi den er den eneste påstand der dækker hele blokken, og de øvrige er enkelttal:

1. Blokdommen, uændret ordlyd
2. Trained — sessioner pr. uge, med rå optælling
3. RPE on target — andel, med ændring mod forrige periode
4. Duration — gennemsnit, jf. OC-03 og OC-04

**Ordlyden af blokdommen er urørlig.** `#PR-04` har afgjort: tre ord (`progressing` / `flat` / `down`), SLOWING tælles som "down", nul-kategorier udelades, nævneren er i ental ved ét løft, og der er intet `Block:`-præfiks. Rør ingen af delene.

**Ejeren har ikke afgjort, hvordan dommen sættes inde i et kort med titel** — hans egne ord: *"ved ikke lige hvordan dette kan formateres pænt"*. Se Open issues; det skal besvares før OC-01 bygges færdig.

### OC-02 — hviledage udgår

Både `Rest days/week` og dens sublabel fjernes fra visningen. `TrainingFrequency.restDays` og `restDaysPerWeek` **beholdes i domænet** — AI-eksporten bruger de samme tal, og en fjernelse dér er en anden runde. Fjern kun visningen, og skriv i loggen at feltet stadig har en læser.

Den tilbageværende række viser raten og den rå optælling, så `29` optræder én gang.

### OC-03 og OC-04 — varighed

Aggregeringen skal beregnes over periodens gennemførte sessioner **der har en varighed**, ikke over alle. Middelværdi.

**Dækningen skal med i visningen eller styre den.** Et gennemsnit af 10 ud af 455 sessioner præsenteret som et periodetal er en ekstrapolation sat i samme type som en måling — præcis det, `FrequencyCard`s egen `tooShortToRate`-regel findes for at forhindre. Vælg én af to og skriv hvilken og hvorfor:

- Rækken skjules under en dækningstærskel
- Rækken vises altid, men bærer sin dækning i klar tekst

Tærsklens værdi er **ejerens**, ikke builderens. Forslag til beslutning: 50 %, samme tal som `WellnessSignal.RELIABLE_THRESHOLD_PERCENT` bruger for samme slags problem. Med 56 % de seneste fire uger ville rækken netop vises der og skjules for længere perioder.

### OC-05 — etiketter

Skriv forkortelserne ud. `pp` og `RPE points` findes fordi en tile er smal; en række er det ikke.

**Ordlyd er ejerens.** Alle strenge herunder er `[FORSLAG — ejerens ordlyd]` og skal godkendes, ikke bygges som givet.

## Acceptance criteria

| ID | Kriterie | Verificeres ved |
| --- | --- | --- |
| AC1 | Whole Body har ét kort hvor der før var tre, med titlen `Overall` | Roborazzi-golden, begge temaer |
| AC2 | Ingen værdi på kortet kan udregnes af de øvrige værdier på kortet | Kodegennemgang, skrevet i loggen |
| AC3 | Blokdommens streng er tegn for tegn identisk med i dag | Eksisterende `BlockOutcomeTest`-assertions urørte og grønne |
| AC4 | Ved `font_scale` 1,3 skilles intet tal fra sin kategori | Roborazzi ved forhøjet fontskala, som i `LargeFontWrapScreenshotTest` |
| AC5 | `tooShortToRate` overlever: under syv dage vises rå optælling, ikke en rate | Unit-test på grænsen |
| AC6 | Varighedsrækken opfører sig som besluttet under dækningstærsklen | Unit-test med 0 %, lige under og lige over tærsklen |
| AC7 | Ingen eksisterende golden er ændret for at opnå grønt | `git diff --stat` på screenshots-mappen er tom for `M` |

## State-gaps

Disse skal specificeres, ikke opdages under bygningen:

| Tilstand | Krav |
| --- | --- |
| Ingen sessioner i perioden | Kortet skal sige noget brugbart, ikke forsvinde. `FrequencyCard` har allerede `No sessions in this period` |
| Ingen RPE logget | `RpeAdherenceCard` har allerede to varianter — `No sets logged` og `No RPE logged on this period's N sets`. Begge skal overleve som rækker |
| Ingen varighed i perioden | Jf. OC-04 |
| Ingen blokdom | `blockOutcome` er nullable i dag og kortet vises slet ikke. I det samlede kort skal de øvrige rækker stadig vises |
| Under syv dage | Rå optælling, ikke rate |
| Mørkt tema | Golden i begge temaer |
| Stor tekst | `font_scale` 1,3, jf. AC4 |

## Open issues

| ID | Status | Severity | Kort problem | Næste handling |
| --- | --- | --- | --- | --- |
| OC-Q1 | ÅBEN | High | Hvordan sættes blokdommen i et kort med titel? Ejeren har ikke afgjort formen | Ejeren beslutter før OC-01 bygges færdig |
| OC-Q2 | ÅBEN | High | Kortet får titlen `Overall`. Det omgør `#BW-01` fra 2026-08-17, som gav blokkortet ramme og **ingen titel**, og `#PR-04`s omgørelse samme dag, som gav dommen sit **eget kort øverst** | Skrives som ny post i `owner_decisions.md` med hvad der omgøres og hvad der stadig står |
| OC-Q3 | ÅBEN | Medium | Dækningstærsklen for varighed | Ejeren beslutter; forslag 50 % |
| OC-Q4 | ÅBEN | Medium | Etiketternes ordlyd | Ejeren godkender, jf. OC-05 |
| OC-Q5 | ÅBEN | Low | Evidensen er fra før 20:00-installationen, og der er intet UI-dump | Ny capture når enheden er tilsluttet, hvis en dp-påstand skal lukkes |

## Verification plan

1. Roborazzi-goldens i begge temaer for det samlede kort, plus en variant ved `font_scale` 1,3.
2. `./gradlew verifyDesign` skal være grøn **uden** at en eksisterende golden er ændret.
3. `./gradlew testDebugUnitTest` og `./gradlew assembleDebug`.
4. `./gradlew printTestCount`, og `docs/baseline.md` opdateres med `+N` — ikke med et absolut tal, jf. filens egen note om parallelle runder.
5. Kodegennemgang for AC2: skriv i loggen hvilke værdier der vises, og at ingen af dem kan udledes af de øvrige.

## Ikke i denne runde

**PR-kortet med til- og fravalg er en separat handoff.** Ejeren har bedt om et kort med en liste over øvelser, hvor de enkelte kan vælges til og fra, og hvor **reelle PR'er** kan vises frem for estimerede (e1RM). Det er en ny feature med egen datamodel og egen persistering, ikke en oprydning — husregel 5.

Forarbejdet er gjort og hører til den handoff:

- `AnalyticsRepository.getMeasuredSingle` og `getActualPR` findes begge. Kommentaren på `:825` siger at opsplitningen efterlod `getActualPR` **uden produktionskalder**, og at ejeren besluttede at beholde den. Det er sandsynligvis netop den funktion, et "reelle PR"-kort skal bruge — men **rækkevidden skal bevises, ikke antages.**
- `RecentPrsCard` findes allerede på skærmen og fodres af `uiState.recentPrs`. Om den viser målte eller estimerede PR'er er ikke afgjort i denne runde.

**Åbent spørgsmål til den handoff:** skal til- og fravalg gemmes pr. øvelse i databasen, eller er det en visningsindstilling? Det afgør, om runden rører datalaget.

## Review history

Ingen. Version 1.
