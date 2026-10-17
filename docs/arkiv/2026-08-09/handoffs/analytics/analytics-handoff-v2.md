<!-- version: 2 -->

# HANDOFF — Analytics (begge faner)

- **Screen name:** Analytics
- **Slug:** `analytics`
- **Dato/tid:** v2 skrevet 2026-08-13 efter REVIEW runde 2
- **Forrige version:** `docs/analytics/handoffs/history/analytics-handoff-v1.md` — v1's ID'er A1–A19 er behandlet og lukket. Denne fil er kun det der er ÅBENT. Læs v1 for begrundelserne bag de lukkede ID'er.

## Device evidence

Runde 2, hentet 2026-08-13 fra et build af `31b829d` på et rent arbejdstræ. Skærmen ført tilbage
bagefter.

| Fil | Tilstand |
| --- | --- |
| `screenshots/analytics-exercise-top-efter-fase4.png` | Exercise, top, lyst |
| `screenshots/analytics-body-top-efter-fase4.png` | Whole Body, top, lyst |
| `screenshots/analytics-body-balance-top-efter-fase4.png` | Balance-kortets øverste rækker — første gang i nogen runde |
| `screenshots/analytics-body-bund-efter-fase4.png` | Recent PRs, lyst |
| `screenshots/analytics-sessions-stribe-lys-efter-fase4.png` | Sessions-striben, lyst |
| `screenshots/analytics-sessions-stribe-moerk-efter-fase4.png` | Sessions-striben, mørkt |
| `screenshots/analytics-atpr-lys-efter-fase4.png` | Hip Abduction efter drill-down — "19.8 kg from PR" |
| `dump-*-fase4.xml`, `dump-stribe-lys.xml`, `dump-stribe-moerk.xml`, `dump-atpr-lys.xml` | Tilhørende UI-træer |

Fuld liste og målinger: `docs/analytics/review-evidence.md`. QA'ens dom: `docs/analytics/qa-report.md`.

## Status siden v1

Alle nitten ID'er fra v1 er behandlet: femten implementeret, fire bevidst fravalgt med begrundelse.
QA runde 1 og REVIEW runde 2 har derefter fundet seks ting der stadig er åbne. To af dem er
større end noget i v1.

## Prioriteret action-tabel

| ID | Severity | Screen/Component | Problem | Specification | Success metric |
| --- | --- | --- | --- | --- | --- |
| R1 | **Critical** | Strength-kortet + Sessions-striben | En bekræftet, reel session mangler i både kurven og listen | Se detaljeret spec | Sessionen vises i striben og som punkt i kurven |
| R2 | **Major** | Hele skærmen | Fire forskellige rep-populationer bag ét ord: "PR" | Én definition: reps 1–12 overalt | De tre kort kan ikke modsige hinanden om hvad en rekord er |
| Q1 | Major | Strength-kortet, "At PR" | 3,30:1 ved 12sp SemiBold, hvor kravet er 4,5:1. Kun lyst tema | On-tint-tonen, som A1 og A5 | ≥ 4,5:1 lyst; kandidaten giver 7,13:1 |
| R4 | Minor | Sessions-striben | Kant-fadet falmer tredje flises cifre, i begge temaer | Smallere fade eller en flisebredde der lader tredje flise slutte før kanten | Intet ciffer er delvist transparent i nogen tilstand |
| R3 | Minor | Sessions-striben, e1RM | 5,17:1 lyst / 4,73:1 mørkt ved 11sp | Ejerbeslutning: er e1RM et kritisk tal? | Hvis ja: ≥ 7:1 |
| Q2 | Minor | `implementation_log.md` | A16 og A17 står som implementeret; koden er væk | Status `SUPERSEDED BY #A18` | Ingen post påstår et layout der ikke findes |

## Detailed specifications

### R1 — en reel session mangler i kurven og i listen

**Bekræftet af ejeren:** 11. august var en rigtig træningsdag, og Hip Abduction blev kørt
82,5 × 11.

Hvad skærmen viser i det 4-ugers vindue (Jul 13–Aug 13), samme løft, samme periode:

| Kort | Siger |
| --- | --- |
| Recent PRs (Whole Body) | Hip Abduction, **11 Aug**, 82,5 × 11, 0,71× BW |
| Sessions-striben (Exercise) | Nyeste session **3 Aug**, "3 sessions" — 3 Aug / 26 Jul / 18 Jul |
| Strength-kortet | "19.8 kg from PR · 135.1 kg", hvor latest = 115,2 = stribens 3. august-flise |

Sessionen findes. To af tre kort kan ikke se den. Konsekvensen er ikke kosmetisk: styrkekurvens
sidste punkt, "x kg from PR", trendberegningen og Form Gap-vinduet hviler alle på den serie.

**Hvad jeg har udelukket ved læsning fra disk.** Begge forespørgsler henter datoen fra
`pw.scheduledDate`, joiner `planned_exercises` og `planned_workouts` ens, og kræver begge
`s.isCompleted = 1`, `pe.isDeleted = 0`, `s.weight > 0`. PR-listen capper reps ved
`E1RM_RELIABLE_REP_CEILING` = 12, og 11 reps passerer. `toSession1RMPoints` smider kun punkter
væk hvis den genberegnede e1RM er ≤ 0, og `estimate1RM(82,5, 11, RPE 8)` giver ~123,8. Ingen af
delene forklarer udeladelsen.

**Det eneste asymmetriske punkt — start her.** PR-forespørgslen grupperer og returnerer én række
pr. (dato, øvelse, reps, rpe). Stribens forespørgsel reducerer hver dag til ÉT sæt gennem
`s.id = (SELECT s2.id … ORDER BY s2.estimated1RM DESC, s2.setNumber DESC LIMIT 1)`.

Den udvælgelse rangordner på den **lagrede** `estimated1RM`-kolonne. Den næste transformation i
kæden, `toSession1RMPoints`, indleder med "P0: ALWAYS recompute e1RM from weight/reps/rpe — never
trust the stored". Værdien bliver altså genberegnet fordi kolonnen ikke er til at stole på, mens
valget af hvilket sæt der repræsenterer dagen stadig træffes af netop den kolonne. Er den null
eller forældet for 11. august-sættene, vælges dagens repræsentant af et tal appen selv erklærer
upålideligt.

Det er en hypotese om HVOR, ikke en påstand om hvad. Næste skridt er at læse rækkerne for
11. august direkte, ikke at læse mere kode.

**Acceptkriterier**

- Hip Abduction i et vindue der indeholder 11. august viser en 11. august-flise i striben, og
  et punkt samme dag i Estimated 1RM-kurven.
- Stribens tælling stiger tilsvarende.
- Udvælgelsen af dagens topsæt bruger samme e1RM-beregning som visningen af den. Ét tal, ét sted.
- En regressionstest med et sæt hvis lagrede `estimated1RM` er null eller forkert, hvor dagen
  stadig kommer med og med det rigtige sæt.

### R2 — fire rep-populationer bag ét ord

**Ejerbeslutning truffet 2026-08-13: én definition, reps 1–12 overalt.**

| Hvad | Kilde | Reps i dag |
| --- | --- | --- |
| Recent PRs | `getExtended1RMCandidates` | 1–12 |
| Strength-kortets PR-tal | `getActualPR` | 1 (ren vægt) eller 2–5 |
| Strength-kortets "latest", kurven og striben | `getAllDailyTopSets` | alle |
| `E1RM_RELIABLE_REP_CEILING` | `OneRMCalculator` | 12 |

Konstantens egen dokumentation siger at "anything comparing peaks across periods should filter on
this first". `getActualPR`'s 2–5 er en fjerde, udokumenteret regel, og topsæt-forespørgslen uden
loft er direkte imod advarslen i samme kommentar — den nævner et 20-reps topsæt der engang gav en
"-63,9 KG" ændring.

Effekten på skærmen: "19,8 kg from PR" trækker et 2–5-reps-bedste fra et alle-reps-seneste. For et
løft der køres på 10–11 reps er gappet derfor overvejende et rep-interval-artefakt, ikke en
udtalelse om styrke. Det er også derfor Recent PRs kan vise en rekord som Strength-kortets
PR-begreb ikke kan rumme, og derfor "At PR" i praksis er uopnåelig for den slags løft.

**Måltilstand:** `E1RM_RELIABLE_REP_CEILING` er den ene grænse. Den gælder for PR-tallet, for
kurvens punkter og for stribens sessioner. Den rene 1-reps-vej i `getActualPR` må gerne blive —
en ægte single er en målt PR, ikke et estimat — men alt estimeret skal ligge inden for samme loft.

**Skyggerisici der skal med i planen.** Et loft på kurven fjerner punkter der vises i dag: et
løft der udelukkende køres over 12 reps får en tom kurve hvor der nu er en. Det er formentlig
rigtigere end en kurve bygget på estimater appen ikke tror på, men det er en synlig ændring for
accessories, og den tomme tilstand skal se ud som en forklaring frem for en fejl. Afklar med
ejeren hvad kurven siger i det tilfælde.

**Acceptkriterier**

- Ét sted i koden definerer hvilke reps der tæller til et e1RM-baseret PR, og alle tre kort
  læser det.
- For et løft trænet på 10–11 reps peger Recent PRs og Strength-kortet på samme session som
  seneste rekord.
- "x kg from PR" sammenligner to tal fra samme population.
- Et løft der kun er kørt over loftet viser en forklaret tom tilstand, ikke en tom graf uden tekst.

### Q1 — "At PR"-teksten

`AnalyticsScreen.kt:765`. `signalPalette(SUCCESS).base` som tekst på ren kortflade, `labelMedium`
= 12sp SemiBold. Ikke stor tekst efter WCAG, så gulvet er 4,5:1.

| | Lys | Mørk |
| --- | --- | --- |
| Nu, `#16A34A` | **3,30:1** | 5,28:1 |
| On-tint, `#166534` / `#4ADE80` | 7,13:1 | 9,99:1 |

Samme fejl som A1 og A5, samme lys-kun-form, strengere grænse fordi teksten er mindre. A5 blev i
v1 skrevet som ét sted; den skulle have været skrevet som et mønster. **Reglen er: rollens `base`
er ikke en tekstfarve på kortfladen — uanset hvilket kort teksten står i.** Legende-mærker og
graflinjer beholder `base`; det er hvad den er til.

Tilstanden kræver at seneste plottede e1RM rammer den historiske PR inden for 0,05 kg. Den kunne
ikke fremkaldes i ejerens data i to forsøg, og R2 forklarer hvorfor. Lukkes på måling mod tokens,
mærket `[UMÅLT PÅ SKÆRM]`.

### R3 og R4 — striben

**R3:** e1RM-tallet er `primary` ved 11sp: `#2563EB` på `#FFFFFF` = 5,17:1, `#3B82F6` på
`#1A1A1A` = 4,73:1. Begge over WCAG's 4,5:1, begge under skærmens eget 7:1 for kritiske tal.
Ejerbeslutning: tæller e1RM som kritisk tal? Hvis ja, er kravet 7:1.

**R4:** `scrollAwareFadeEdges` bruger 14 % af bredden. Med 104 dp fliser og 16 dp mellemrum lander
fadet midt i tredje flises cifre — "72.5 x 1**0**" og "e1RM 104.**4**" — i begge temaer. Fadet gør
sit arbejde, men det er et tal der falmer frem for et mellemrum.

## State-gaps

| Tilstand | Fanget | Note |
| --- | --- | --- |
| Balance-kortets top | **Ja, runde 2** | Hullet fra v1 er lukket |
| Sessions-striben, mørkt | **Ja, runde 2** | |
| "At PR" | Nej | Ikke fremkaldelig; se R2 |
| Form Gap 3–7 % og >7 % | Nej | Ikke i ejerens data; lukket på måling |
| Striben ved ~99 fliser | Nej | Kun set med 3 og 8 |
| Loading, error, offline, first-run | Nej | Uændret siden v1 |
| Font scale 1,3 | Nej | Uændret siden v1 |

## Verification plan

1. R1 afklares på data, ikke på mere kodelæsning: læs rækkerne for 11. august for Hip Abduction.
2. R2 er en spec-ændring med en synlig bivirkning. PLAN skal godkendes af ejeren før kode.
3. Q1, R4 og Q2 kan implementeres uden yderligere afklaring.
4. Efter implementering: de filnavne `review-evidence.md` kræver, ikke færre. Kontrast-ID'er
   lukkes på et målt tal i begge temaer, ikke på et billede der ser rigtigt ud.

## Åbne issues

| ID | Status | Severity | Kort problem | Næste handling |
| --- | --- | --- | --- | --- |
| R1 | ÅBEN | Critical | Bekræftet session 11. aug mangler i kurve og stribe | Læs dataene for den dag |
| R2 | ÅBEN | Major | Fire rep-populationer bag ét "PR" | Builder: PLAN på ét loft = 12 |
| Q1 | ÅBEN | Major | "At PR" 3,30:1 mod 4,5:1 | Builder: on-tint |
| R4 | ÅBEN | Minor | Kant-fadet falmer cifre, begge temaer | Builder |
| R3 | SPØRGSMÅL | Minor | e1RM 5,17:1 / 4,73:1 mod 7:1-målet | Ejeren: kritisk tal? |
| Q2 | ÅBEN | Minor | A16/A17 står som implementeret | Builder: `SUPERSEDED BY #A18` |
| Q3 | LUKKET | Minor | Testtal og baseline i hver sin commit | Filen fandtes ikke dengang |
| Q4 | LUKKET | Minor | To efter-billeder manglede | Hentet i runde 2 |
| Q5 | DELVIST | Minor | Striben kun set ved 3 og 8 fliser | Mørkt tema lukket; ~99 udestår |
