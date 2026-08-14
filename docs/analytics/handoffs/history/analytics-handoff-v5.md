<!-- version: 5 -->

# HANDOFF — Analytics (begge faner)

- **Screen name:** Analytics
- **Slug:** `analytics`
- **Dato/tid:** v5 skrevet 2026-08-13 efter runde 4's captures og ejerens R7-instruks
- **Forrige versioner:** `handoffs/history/analytics-handoff-v1.md` (A1–A19), `-v2.md` (R1–R4,
  Q1–Q5), `-v3.md` (R5, R3, R6), `-v4.md` (R6, Q5). Denne fil er kun det der er ÅBENT.

## Runde 4 — hvad der blev set på enheden

Bygget fra det rene worktree `C:\IronLog\analytics` på `247b3a1`, installeret 2026-08-13 10:06.
663 unit-tests grønne, 0 fejl, talt i `app/build/test-results/`. Telefonens skemaversion (39) er
den samme som buildets, så Room åbnede databasen. Systemets night mode blev midlertidigt sat til
`no` for at fotografere i lyst tema og sat tilbage til `yes` bagefter; appens egen tema-præference
blev ikke rørt.

| ID | Resultat |
| --- | --- |
| R6 pkt 1 | **LUKKET PÅ SKÆRM.** Hip Abduction læser nu "At PR · 135.1 kg", og sidste prik ligger på den stiplede linje — målt, ikke vurderet: linjen har centrum y=1535,0 (x=500, uden prik), prikken centrum y=1535,0 (x=939). **Afstand 0 px.** Kontrol mod akserne: 140 kg-gridline y≈1507, 130 kg y≈1567 → 6 px/kg → y=1535 = 135,3 kg mod kortets 135,1. `analytics-r5-lys-efter-fase6.png` |
| R6 pkt 2 | **LUKKET PÅ SKÆRM.** Lat Pulldown læser "11.7 kg from PR · 158.5 kg". `analytics-pr-over-fem-reps-efter-fase6.png` |
| R6 pkt 3 | **SUPERSEDED BY #R7.** Se nedenfor — tilstanden er ikke længere værd at fotografere |
| R6 pkt 4 / Q5 | **DELVIST.** Striben er set ved **99 fliser** (Bench Press, 1 år) og er læsbar. Scroll-halvdelen af kriteriet er IKKE testet |

### Rettelse til v4's egen spec: Crunches er ikke null-tilfældet

v4 udpegede Crunches (17–20 reps) som bedste bud på et løft uden ét eneste sæt inden for
rep-loftet. Det holder ikke. Sessions-striben viser `50 x 12` og `47.5 x 14`, og 12 reps ligger
**inden i** `getActualPR`'s loft på 2..12. Kortets "1.7 kg from PR · 80.0 kg" er derfor et helt
almindeligt PR-opslag, ikke fallback-tilstanden.

Det er anden gang i træk at en "bedste bud"-tilstand i denne handoff ikke fandtes i dataene
(v3's vej 3, nu v4's punkt 3). Et bud på hvor en tilstand findes, er ikke evidens for at den
findes — skriv det som et bud, og lad runden have lov til at komme tilbage med "findes ikke".

## Prioriteret action-tabel

| ID | Severity | Screen/Component | Problem | Specification | Success metric |
| --- | --- | --- | --- | --- | --- |
| R7 | Major | Strength-kortet | Den stiplede linje tegnes af et estimat, mens legenden lover et løftet tal | Linjen er tungeste MÅLTE single, ellers ingen linje og ingen undertekst | Et løft uden single har hverken stiplet linje eller undertekst; et løft med single har begge, og linjen står på singlens vægt |
| Q5 | Minor | Sessions-striben | Scroll-adfærden ved 99 fliser er set stå stille, ikke scrolle | Scroll striben vandret ved 99 fliser og bekræft at sidegesten ikke fanges | Striben scroller, og appen forbliver på Analytics |

## Detailed specifications

### R7 — den stiplede linje skal være et målt 1RM, ellers ingen linje

Ejerens instruks, givet 2026-08-13 midt i runde 4, i to led:

1. Linjen skal ALTID angive et **1RM-max**, aldrig et estimat.
2. Er der ikke taget et 1RM på løftet, skal der **ingen stiplet linje være**.

Og på opfølgningen om underteksten: **ingen undertekst** når der ingen linje er.

**Hvad koden gør i dag.** `AnalyticsRepository.getActualPR` har tre grene: (1) tungeste sæt med
`reps == 1` — det eneste ægte 1RM, og allerede undtaget rep-loftet med begrundelsen "a single is a
MEASURED PR, not an estimate"; (2) bedste estimerede 1RM over 2..12 reps; (3) `null`. Oven på det
lægger `StrengthTrend` R5's `effectivePR = max(actualPR, scatterY.max)`, hvor kurvens maksimum selv
er et e1RM. Linjen kan altså tegnes af to forskellige estimater, og skærmen har ingen måde at sige
hvilket.

**Acceptkriterier:**

- **AC1.** Linjen tegnes udelukkende fra gren 1 — tungeste sæt med `reps == 1`. Gren 2 og R5's
  `max(...)` må ikke kunne nå linjen.
- **AC2.** Findes intet sæt med `reps == 1`, tegnes ingen stiplet linje, og legendens `Lifted PR`-
  mærke vises ikke. Et mærke til en linje der ikke findes, er den samme løgn i mindre skrift.
- **AC3.** I samme tilfælde vises ingen undertekst — hverken "At PR · x kg" eller "x kg from PR · y kg".
- **AC4.** Findes et single, står linjen på **singlens vægt**, ikke på et e1RM af det. Underteksten
  regner mod samme tal.
- **AC5.** Y-aksen må ikke kollapse når linjen forsvinder. Linjen har hidtil kunnet være kurvens
  øvre anker; uden den skal aksen stadig rumme kurven med den margin den har i dag.
- **AC6.** `Recent PRs` og Coach's Corner er **uden for scope**. R7 handler om den stiplede linje.
  At de to kort kan vise forskellige tal for "PR" er en accepteret pris fra R5 og bliver ikke
  genåbnet her.

**Konsekvens — forudsagt forkert før implementeringen, rettet efter måling på enheden.** Denne
handoff påstod at linjen ville forsvinde fra HVERT eneste løft, ud fra at de tre nyeste fliser i
Bench Press' stribe var `125 x 5`, `135 x 3`, `125 x 5`. Det var en slutning fra tre synlige fliser
til hele historikken, og `getMeasuredSingle` har **intet vindue**. Bench Press har et målt single på
**150 kg** længere tilbage, og beholder derfor sin linje.

Målt på enheden 2026-08-13 efter implementering:

| Løft | Før R7 | Efter R7 |
| --- | --- | --- |
| Bench Press | "13.7 kg from PR · 163.7 kg" (estimat) | "2.4 kg from PR · **150.0 kg**" — linjen står på det målte single |
| Hip Abduction | "At PR · 135.1 kg" | ingen linje, intet legende-mærke, ingen undertekst |
| Lat Pulldown | "11.7 kg from PR · 158.5 kg" | ingen linje, ingen undertekst |

Lærdommen er den samme som v4's Crunches-bud: **en tre-flisers stribe er ikke historikken.** To gange
i træk er en påstand om ejerens data bygget på det synlige udsnit frem for på det funktionen faktisk
læser.

**Hvad R7 gør ved R5.** R5's vej 1 ophæves for linjens vedkommende. Vej 1 var et rigtigt svar på
"hvad gør vi når prikken står over linjen"; R7 besvarer et mere grundlæggende spørgsmål — hvad
linjen overhovedet må være. En linje der følger kurven kan ikke samtidig være et målt 1RM. R5's
billede fra runde 4 dokumenterer derfor adfærd der nu er besluttet om, og det er noteret i
`review-evidence.md` frem for at blive slettet.

**Bivirkning fundet under implementeringen: `getActualPR` står nu uden produktionskalder.** Strength-
kortet var dens sidste; Recent PRs bruger `PrCalculator.recent`, ikke den. Funktionen er bevidst
IKKE slettet, og det er en beslutning ejeren skal kende frem for at opdage:

- Dens ni tests er den eneste vagt mod at R2's ubundne fallback kommer tilbage. Én af dem er skrevet
  netop som en fælde — "if anyone reinstates the fallback, this test fails".
- Repoets egen norm er at død kode ryger ud med det den tilhørte (`SESSION_LIST_LIMIT`,
  `SessionRowHeight`). Den norm trækker mod at slette; vagten trækker mod at beholde.
- **Afgjort af ejeren 2026-08-13: BEHOLDES.** Vagten vejer tungere end normen mod død kode. Prisen
  er kendt og accepteret: en funktion uden kalder, som en fremtidig oprydning kan finde og fjerne i
  god tro. Derfor står begrundelsen i KotlinDoc'en på funktionen selv — det er der en oprydning
  kigger, ikke i en handoff.

**Hvad R7 gør ved R6 punkt 3.** Punktet skulle fotografere `getActualPR == null` og dens fallback
til kurvens maksimum. Den fallback er præcis det AC2 fjerner. Punktet lukkes som
`SUPERSEDED BY #R7` frem for at stå åbent i endnu en runde.

### Q5 — striben ved 99 fliser

Set og læsbar: dato, `vægt × reps`, `@RPE` og `e1RM` står i hver flise uden overlap ved 99 fliser
(Bench Press, 1-års-perioden). `e1RM 147.6` bekræfter samtidig at CLAUDE.md regel 29's afrunding
holder på skærmen — ikke float-udfoldningen.

Scroll-halvdelen stod som `[UTESTET]` indtil runde 5 og er nu **bestået**: én vandret swipe inde i
striben (820 → 320 px, y=1310, altså startet væk fra skærmkanten) flyttede fliserne fra
"10 Aug / 7 Aug / 2 Aug" til "2 Aug / 30 Jul / 25 Jul", og periodeoverskriften
"Aug 1, '25–Aug 13, '26" stod uændret bagefter — sidegesten blev ikke fanget.
`analytics-stribe-scrollet-efter-fase7.png`.

## State-gaps

| Tilstand | Fanget | Note |
| --- | --- | --- |
| R5's virkning | Ja | `analytics-r5-lys-efter-fase6.png`, målt til 0 px |
| R2's virkning | Ja | `analytics-pr-over-fem-reps-efter-fase6.png` |
| Striben ved 99 fliser | Ja | `analytics-stribe-lang-efter-fase6.png` |
| Striben scrollet ved 99 fliser | **Nej** | Q5's rest |
| R7 uden linje og uden undertekst | **Nej** | Findes ikke før R7 er implementeret |
| PR-linje uden rep-max-kandidat | Bortfaldet | R6 pkt 3, superseded af R7 |
| Form Gap 3–7 % og >7 % | Nyt spor | Se nedenfor |
| Loading, error, offline, first-run, font scale 1,3 | Nej | Uændret siden v1 |

### Nyt spor til A1: 3 %-tilstanden findes måske alligevel

A1's WARNING-gren blev i fase 1 lukket som `[UMÅLT PÅ SKÆRM]`, fordi fire løft alle lå på
0,0–1,1 % Form Gap i 4-ugers-vinduet. På **1-års-perioden** for Bench Press rører Form Gap-kurven
3 %-linjen omkring februar–marts. Tilen viser stadig kun `latest`, så det lukker ikke A1 i sig
selv — men en periode hvor tallet faktisk er ≥3 % er første gang tilstanden er set overhovedet, og
den er værd at gå efter frem for en Compose-preview. Ikke et åbent ID endnu; noteret så det ikke
går tabt.

## Verification plan

1. R7 er en kodeændring, ikke en capture-runde. Den kræver builder-PLAN og ejerens godkendelse før
   der skrives kode, jf. CLAUDE.md's UX-pipeline.
2. Efter implementering kræves to billeder, og de kan tages i samme runde: ét løft **uden** single
   (hvilket som helst af ejerens — alle kendte kvalificerer) og ét **med**. Har ejeren ingen løft
   med et registreret single, kan AC4 ikke fotograferes på hans data; sig det som `CANNOT VERIFY`
   frem for at lukke det på kildelæsning alene.
3. Q5's rest kræver ingen build — kun telefonen og én swipe.

### R8 — x-aksen hang på hvilke serier der tilfældigvis fandtes (fundet og rettet i samme runde)

Da R7 fjernede PR-serien for Hip Abduction, faldt x-aksens ugelabels fra **fem til én**. Samme løft,
samme periode, samme tema — `analytics-r5-lys-efter-fase6.png` viser W29–W33, det første forsøg på
`analytics-r7-ingen-linje-lys-efter-fase7.png` viste kun W29.

Årsagen lå ikke i R7. Vico's `rememberCartesianChart` defaulter `getXStep` til `getXDeltaGcd()`, og
`HorizontalAxis.ItemPlacer.aligned` placerer en label hver `spacing * xStep`. Hip Abductions fire
sessioner ligger præcis syv dage fra hinanden → GCD = 7 → label hver 7×7 = 49. dag, altså én i et
28-dages vindue. PR-serien havde et punkt ved x=0, som trak GCD'en ned til 1 og skjulte fejlen.

**Fejlen er dermed ældre end R7** — ethvert løft med regelmæssig kadence og uden PR-linje ville have
ramt den. Rettet ved at pinne `getXStep = { 1.0 }` på Strength-kortet, så aksen ikke længere afhænger
af hvilke serier der findes eller af hvordan brugerens sessioner tilfældigvis falder. Kilden er læst
i `core-2.1.3-sources.jar` fra Gradle-cachen, ikke gættet.

Verificeret på enheden: W29–W33 tilbage for Hip Abduction uden PR-linje, og Bench Press' akse
uændret med linje.

## Åbne issues

| ID | Status | Severity | Kort problem | Næste handling |
| --- | --- | --- | --- | --- |
| R7 | **LUKKET PÅ SKÆRM** | Major | Linjen er nu et målt single eller intet | Ingen. AC1–AC5 set på enheden |
| R8 | **LUKKET PÅ SKÆRM** | Major | x-aksens labels afhang af seriernes GCD | Ingen |
| R7's "Est. above PR" | **LUKKET** | Minor | Ny tredje undertekst-tilstand | Ejeren godkendte ordlyden 2026-08-13. Aldrig fotograferet — kræver at estimatet passerer et målt single |
| `getActualPR` | **LUKKET** | Minor | Uden produktionskalder efter R7 | Ejeren valgte: behold som vagt mod R2's fallback |
| Q5 | **LUKKET** | Minor | Striben ved 99 fliser scroller, sidegesten fanges ikke | Ingen |
| A1 | LUKKET, nyt spor | — | 3–7 %-tilstanden set på 1-års-perioden | Reviewer, hvis A1 nogensinde genåbnes |
| R6 | LUKKET | — | Pkt 1, 2 og 4 set; pkt 3 superseded af R7 | Ingen |
| R1–R5, Q1–Q4, A1–A19 | LUKKET | — | Se v3, v4 og tabellerne øverst | Ingen |
