<!-- version: 1 -->

# HANDOFF — analytics: PR-14, hvilke løft der falder

- **Screen name:** analytics
- **Slug:** block-lifts
- **Dato:** 2026-08-17
- **Kilde:** `PR-14` i `docs/product-review/2026-08-17-product-review.md`, prioritet High. Sektion 4 kalder den rapportens billigste værdi.

## Device evidence

| Fil | Tilstand | Optaget |
| --- | --- | --- |
| `app/src/test/screenshots/overall-card-light.png` | Overall-kortet, lyst tema, med dommen `4 of 6 lifts progressing, 1 flat, 1 down` | Roborazzi, 2026-08-17 |
| `app/src/test/screenshots/overall-card-dark.png` | Samme, mørkt tema | Roborazzi |
| `app/src/test/screenshots/overall-card-large-font.png` | Samme ved `fontScale` 1,3 | Roborazzi |

**Input-status:** Enheden er koblet fra (`no devices/emulators found`, 20:25). **Evidensen er Roborazzi-goldens, og det er tilstrækkeligt her** — runden ændrer hvad kortet indeholder, ikke hvordan enheden opfører sig. Alle dp- og ombrydningspåstande skal lukkes med Roborazzi på det rendrede layout. Intet UI-dump; dp-påstande er `[UMÅLT]`.

## Executive summary

**Score: 2 af 5 på det led PR-14 rammer.** Appen regner præcis det, løfteren har brug for, og smider det væk i samme åndedrag.

`AnalyticsViewModel.blockOutcomeLine` kører `detectStagnation` for **hvert distinkt løft i det aktive program**, samler resultaterne i en liste, tæller dem til tre `Int` og returnerer en `String`. Løftenes identitet findes i funktionen — `liftIds` og `readings` ligger side om side i samme rækkefølge — og kasseres ved hver eneste indlæsning.

Løfteren får at vide at **1 løft er fladt og 1 er nede**, men ikke hvilke. Det er en dom uden en handling: for at reagere skal han forlade kortet, gå til Exercise-fanen og gennemgå løftene ét ad gangen for at finde de to.

**Værste blocker: ingen.** Der er ingen ny beregning, ingen ny datakilde og ingen ny forespørgsel pr. løft. Se Measured findings.

## Measured findings

### F1 — identiteten findes allerede i funktionen

I `AnalyticsViewModel.blockOutcomeLine`:

- `liftIds` udledes af programmets dage og slots, `.distinct()`
- `readings` er `liftIds.map { detectStagnation(...) }` — **samme rækkefølge, samme længde**
- funktionen returnerer `BlockOutcome.line(BlockOutcome.tally(readings))`, altså en `String?`

Parringen `liftIds.zip(readings)` er derfor gratis. Der er ingen ny beregning at lave.

### F2 — `StagnationReading` bærer ikke identitet, og det er den eneste reelle ændring i datalaget

`AnalyticsRepository.kt:86` — typen har `status`, `oneRMChangeKg`, `volumeChangePercent`, `trigger`, `hasBaseline`. Ingen `exerciseId`, intet navn.

**To veje, og valget skal begrundes i loggen:** bær identiteten i en ny type ved siden af, eller udvid `StagnationReading`. Udvidelsen rammer alle kaldere; en parring i `blockOutcomeLine` rammer kun den ene. Handoffen foreskriver ikke hvilken — men den der vælges, skal begrundes med hvad den koster de øvrige kaldere.

### F3 — navnene koster ét opslag, ikke N

`ExerciseDao.kt:62-63` har `getExercisesByIds(ids: List<Long>): List<Exercise>` — én forespørgsel for hele listen.

**Det er afgørende for at runden er billig, og det er også dens vigtigste faldgrube:** et navneopslag pr. løft ville lægge 20 forespørgsler oven i de 60, funktionen allerede kører. Kommentaren på `blockOutcomeLine` har målt de nuværende: 20 løft × 3 forespørgsler er **19 ms** på 1-års-vinduet mod en historik på 7.800 sæt. Den måling er rundens performance-budget. **Bruger du ikke bulk-opslaget, skal du måle igen og skrive tallet.**

### F4 — kategorierne må ikke omdefineres

`BlockOutcome.tally` afgør i dag hvad der tælles hvor, og det er ejerbesluttet:

| Status | Tælles som |
| --- | --- |
| `PROGRESSING` | progressing |
| `PLATEAU` | flat |
| `SLOWING`, `REGRESSING` | **down** |
| `NO_DATA`, `INSUFFICIENT_DATA` | **ingen af delene** |

De to sidste er ikke en forglemmelse: uden baseline er der ingen dom. Et løft der ikke tælles i dommen, må heller ikke dukke op i listen som om det var vurderet.

**`SLOWING` og `REGRESSING` er slået sammen med vilje** — posten begrunder det med at forskellen ikke er noget løfteren kan handle på *på programniveau*. En liste er derimod løft-niveau, hvor forskellen kunne betyde noget. **Det er et spørgsmål til ejeren, ikke en beslutning builderen tager.** Se OC-Q.

## Prioriteret action-tabel

| ID | Severity | Component | Problem | Specification | Success metric |
| --- | --- | --- | --- | --- | --- |
| BL-01 | High | `AnalyticsViewModel.blockOutcomeLine` | Løftenes identitet kasseres | Returnér parring af løft og status frem for kun en streng | Dommens tre tal kan stadig udledes af det returnerede |
| BL-02 | High | `OverallCard` | Løfteren kan ikke se hvilke løft der falder | De ikke-progredierende løft vises ved navn | Fra dommen til navnene uden at forlade kortet |
| BL-03 | Medium | Navneopslag | Risiko for N forespørgsler | `getExercisesByIds` i ét kald | Antal forespørgsler pr. indlæsning uændret + 1 |
| BL-04 | Medium | Tom tilstand | Alle løft progredierer | Ingen liste, ingen pladsholder | `6 of 6 lifts progressing` står alene, som i dag |

## Detailed specifications

### BL-01 — hvad funktionen returnerer

`blockOutcomeLine` returnerer i dag `String?`. Den skal returnere både linjen og de løft, der ligger bag — eller returnere parringen og lade kaldestedet danne linjen.

**Uanset form: `BlockOutcome.line` og `BlockOutcome.tally` er urørlige.** De er dækket af `BlockOutcomeTest`, og deres ordlyd er ejerbesluttet. Ændr ikke deres signaturer, hvis det kan undgås; kan det ikke, så sig hvorfor.

**Rækkeviddekravet gælder skarpt her.** Runden findes præcis fordi noget beregnes og aldrig når frem. **Skriv kaldevejen fra skærmen ned til de nye data i loggen** — ikke kun at koden findes. En grøn test på en liste, ingen composable læser, ville være PR-14 gentaget i sig selv.

### BL-02 — hvordan de vises

**Måltilstand:** fra Overall-kortets dom kan løfteren se hvilke løft der ikke progredierer, uden at forlade kortet.

`RecentPrsCard` på samme fane er det nærmeste mønster — en liste af navngivne rækker i samme kort. Genbrug dens form frem for at opfinde en ny.

**Åbne valg, som builderen foreslår og markerer `[AUTO-BESLUTTET - Kræver ejer-review]`:**

- **Hvilke løft?** Kun `down`, eller også `flat`? Dommen nævner begge.
- **Altid synlig eller foldet ud?** Kortet har netop fået fire rækker; en permanent liste kan gøre det langt. En sammenfoldet visning koster et tryk.
- **Skal `SLOWING` og `REGRESSING` skilles i listen**, når de er slået sammen i dommen? Se F4.
- **Rækkefølge og loft.** Værst først er det oplagte; et loft på antal skal begrundes hvis det sættes.

**Uden en handling er en dom halv støtte.** Et navn løfteren kan trykke på og lande på øvelsens egen visning er den fulde version. Kan det ikke nås i denne runde, så log det som kandidatfund frem for at bygge halvt.

### BL-03 — forespørgsler

Ét `getExercisesByIds`-kald for hele `liftIds`. Ikke ét pr. løft.

## Acceptance criteria

| ID | Kriterie | Verificeres ved |
| --- | --- | --- |
| AC1 | Dommens streng er tegn for tegn uændret | `BlockOutcomeTest` urørt og grøn |
| AC2 | Løft uden baseline (`NO_DATA`, `INSUFFICIENT_DATA`) optræder hverken i tallene eller i listen | Unit-test med begge statusser |
| AC3 | Navneopslaget er ét kald uanset antal løft | Test med fake DAO der tæller kald |
| AC4 | Alle løft progredierer → ingen liste, ingen pladsholder | Roborazzi-golden af den tilstand |
| AC5 | Kaldevejen fra composable til de nye data står skrevet i loggen | Loggen |
| AC6 | Ved `font_scale` 1,3 ombrydes intet navn så det skilles fra sin status | Roborazzi ved forhøjet fontskala |
| AC7 | Ingen eksisterende golden ændret for at opnå grønt | `git status` på screenshots-mappen har ingen `M` |

## State-gaps

| Tilstand | Krav |
| --- | --- |
| Intet aktivt program | `blockOutcomeLine` returnerer `null` i dag, og kortet viser ingen dom. Uændret |
| Alle løft progredierer | BL-04 |
| Alle løft uden baseline | Ingen dom og ingen liste — dommen er allerede `null` i det tilfælde |
| Ét løft | Nævneren er i ental, `0 of 1 lift progressing, 1 down`. Listen skal kunne bære ét navn |
| Mange løft | Loft eller ej, jf. BL-02 |
| Mørkt tema | Golden |
| Stor tekst | AC6 |

## Open issues

| ID | Status | Severity | Kort problem | Næste handling |
| --- | --- | --- | --- | --- |
| BL-Q1 | ÅBEN | Medium | Kun `down`, eller også `flat`? | Builder foreslår, ejer godkender |
| BL-Q2 | ÅBEN | Medium | Altid synlig eller foldet? Kortet har netop fået fire rækker | Builder foreslår, ejer godkender |
| BL-Q3 | ÅBEN | Medium | Skal `SLOWING` skilles fra `REGRESSING` i listen, når de er slået sammen i dommen? | **Ejeren** — det rører en truffet beslutning om ordlyd på programniveau |
| BL-Q4 | ÅBEN | Low | Skal et navn kunne trykkes på? | Kandidatfund hvis det ikke nås |
| BL-Q5 | ÅBEN | Low | Ingen frisk enheds-capture | Når enheden er tilsluttet |

## Verification plan

1. Roborazzi-goldens i begge temaer, plus forhøjet fontskala og den tomme tilstand fra BL-04.
2. `./gradlew verifyDesign` grøn **uden** at en eksisterende golden er ændret.
3. `./gradlew testDebugUnitTest` og `./gradlew assembleDebug`.
4. `./gradlew printTestCount`; `docs/baseline.md` får `+N` med det absolutte felt som `—`, jf. filens egen note.
5. **Kaldevejen skrevet ud i `implementation_log.md`** — fra composable til DAO. Det er rundens egen fejlform, og den skal lukkes med en søgning, ikke med en påstand.

## Ikke i denne runde

- PR-kortet med til- og fravalg og reelle PR'er.
- `comparePeriods.stagnationLevel` og de øvrige poster uden læsere. De hører i deres egen runde.

## Review history

Ingen. Version 1.
