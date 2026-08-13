# Review-evidens — Analytics

Ejet af reviewer. Builder må læse den, aldrig skrive den.

Gælder `docs/analytics/handoffs/analytics-handoff.md` v1.

Orchestrator tjekker at hver fil herunder findes **før** qa køres. Mangler en, hentes den først.
En runde der lukker med CANNOT VERIFY er ikke lukket.

## Før (findes allerede)

| Fil | Tilstand |
| --- | --- |
| `docs/analytics/screenshots/analytics-exercise-top-foer.png` | Exercise, top, lyst tema |
| `docs/analytics/screenshots/analytics-exercise-bund-foer.png` | Exercise, bund, lyst tema |
| `docs/analytics/screenshots/analytics-body-top-foer.png` | Whole Body, top, lyst tema |
| `docs/analytics/screenshots/analytics-body-bund-foer.png` | Whole Body, bund, lyst tema |

## Efter — krævede filer

`<fase>` er rundens navn, fx `fase1`.

| Fil | Hvad den skal fange | Lukker |
| --- | --- | --- |
| `analytics-exercise-top-efter-<fase>.png` | Coach's Corner komplet, lyst tema | A2, A5, A6, A13 |
| `analytics-exercise-top-moerk-efter-<fase>.png` | Samme, mørkt tema | A5 |
| `analytics-formgap-high-lys-efter-<fase>.png` | Form Gap-tile med `fatiguePercent` > 7, lyst tema | A1 |
| `analytics-formgap-notable-lys-efter-<fase>.png` | Form Gap-tile med `fatiguePercent` mellem 3 og 7, lyst tema | A1 |
| `analytics-formgap-high-moerk-efter-<fase>.png` | > 7-tilstanden i mørkt tema | A1 |
| `analytics-body-top-efter-<fase>.png` | Whole Body, top, første kort synligt fra toppen | A7, A8, A9 |
| `analytics-body-bund-efter-<fase>.png` | Recent PRs komplet | A3 |
| `analytics-pr-drilldown-efter-<fase>.png` | Skærmen man lander på efter tryk på en PR-række | A3 |
| `analytics-exercise-sessions-efter-<fase>.png` | Sessions-kortet — aldrig fanget i v1 | Udestående hul |
| `analytics-body-balance-top-efter-<fase>.png` | Balance-kortets øverste rækker — aldrig fanget i v1 | Udestående hul |

## Krav til de tre Form Gap-billeder

A1 er handoffens vigtigste ID og dets tilstand er **ikke naturligt til stede** i ejerens data: Crunches
står på 0,0 %. Et screenshot af den grønne tile beviser intet om A1.

Tre veje, i den rækkefølge:

1. Vælg en øvelse hvis Form Gap faktisk ligger over 3 % — findes den, er det den reneste evidens.
2. Ellers en Compose-preview eller et instrumenteret UI-billede af tilen i hver tilstand.
3. Ellers en kontrastmåling på de tokens tilen faktisk bruger, med `ui-measure`, og ID'et lukkes som
   `[UMÅLT PÅ SKÆRM]` med målingen vedlagt.

Vej 3 er acceptabel her, fordi pixel-proben i v1 viser at tokens rammer skærmen uændret. Den er ikke
acceptabel for A6 eller A7, som handler om layout.

## Fase 1 — hentet 2026-08-12, 22:14–22:20

Ny debug-build installeret over den kørende app (`installDebug`, ingen signaturkonflikt, data bevaret).
Skærmen ført tilbage til udgangspunktet bagefter: lyst tema, Exercise-fanen, Crunches, toppen — verificeret
i dump og pixel-probe.

| Fil | Lukker | Målt på enheden |
| --- | --- | --- |
| `analytics-exercise-top-efter-fase1.png` | A2, A5, A12 | "Tonnage ▲" på én linje (176 px = 64 dp i en ~104 dp tile); undertitel "Jul 13–Aug 12"; grøn KPI `#166534` = **7,13:1** mod `#FFFFFF` |
| `analytics-exercise-top-moerk-efter-fase1.png` | A5 (mørkt) | kortflade `#1A1A1A`, grøn KPI `#4ADE80` = **9,99:1** |
| `analytics-kpi-negativ-lys-efter-fase1.png` | A5 (DANGER) | "-22.8%" = `#991B1B` = **8,31:1**; verdict-overskrift = `#92400E` |
| `analytics-formgap-flad-efter-fase1.png` | A10 | Kortet er titel + én sætning + "Show chart" (klikbar, 237×132 px = 86×48 dp) |
| `analytics-formgap-hacksquat-lys-efter-fase1.png` | A1 (SUCCESS-grenen) | Form Gap-tal `#166534` = 7,13:1 |
| `analytics-body-bund-efter-fase1.png` | A3, A11 | Hver PR-række har klikbar node 904×132 px = **328×48 dp**; Hip Abduction og Seated Calf Raise optræder én gang hver, hvor de før stod to gange |
| `analytics-pr-drilldown-efter-fase1.png` | A3 | Tryk på Hack Squat-rækken → `selected=true` på Exercise-fanen, vælgeren viser "Hack Squat" |
| `analytics-exercise-sessions-efter-fase1.png` | — | Lukker et hul fra v1: Sessions-kortet blev aldrig fanget i før-runden |

### A1's WARNING-gren: ikke fotograferet, og hvorfor

Fire løft prøvet — Crunches, Hack Squat, Bench Press, Deadlift — og alle fire har et Form Gap på
0,0–1,1 %, altså under NOTABLE-grænsen på 3 %. **Tilstanden findes ikke i ejerens data i det
nuværende vindue**, hvilket er i tråd med at ingen af de fire verdicts nævner træthed.

Vej 3 fra listen ovenfor er derfor taget, og den er stærkere end da den blev skrevet: nøjagtig det
token WARNING-grenen nu bruger — `SignalAmberOnTint` = `#92400E` — er probet på skærmen i
`analytics-kpi-negativ-lys-efter-fase1.png`, hvor verdict-overskriften bærer det. Tokenet når altså
skærmen uændret; det eneste ufotograferede er at det står i netop den ene tile.

A1 lukkes som **PASS [UMÅLT PÅ SKÆRM for 3–7 % og >7 %]**. Vil man have billedet, skal det komme fra en
Compose-preview eller fra data hvor gappet faktisk er der.

## Fase 4 / Runde 2 — hentet 2026-08-13, 07:2x

Bygget fra et rent arbejdstræ på `31b829d` og installeret. Hele listen hentet i én runde;
skærmen ført tilbage bagefter.

| Fil | Lukker | Målt |
| --- | --- | --- |
| `analytics-exercise-top-efter-fase4.png` | Genverifikation | Coach's Corner efter hele runden |
| `analytics-body-top-efter-fase4.png` | **Q4** | RPE Adherence viser nu "0.0", ikke "+0.0" — A8 verificeret på enheden for første gang |
| `analytics-body-balance-top-efter-fase4.png` | **Q4** | Balance-kortets øverste rækker set for første gang i nogen runde: header, undertitel "Day 7 of 8 · hard sets vs your 8-day target", kolonnerække, Quads 7/9, Back 11/14, Calves 5/6 |
| `analytics-body-bund-efter-fase4.png` | Genverifikation | Otte klikbare PR-rækker, 904×132 px = 328×48 dp |
| `analytics-sessions-stribe-lys-efter-fase4.png` | Genverifikation | Fliseafstand 88 → 418 → 748 px = **330 px = 120 dp** (104 dp flise + 16 dp mellemrum) |
| `analytics-sessions-stribe-moerk-efter-fase4.png` | **Q5, mørk halvdel** | Kortflade `#1A1A1A`, e1RM `#3B82F6` = **4,73:1** ved 11sp |
| `analytics-atpr-lys-efter-fase4.png` | **Q1, forsøgt** | Hip Abduction viser "19.8 kg from PR", ikke "At PR" — se nedenfor |

### Q1 kunne stadig ikke fremkaldes

Hip Abduction satte rekord 11. august ifølge Recent PRs, så den var det bedste bud på et løft der
står PÅ sin PR. Den viser "19.8 kg from PR · 135.1 kg". Årsagen er ikke tilfældig — se R2 i
runde 2's fund. `atPr` kræver at seneste plottede e1RM rammer den historiske PR inden for 0,05 kg,
og de to tal beregnes over hver sin rep-population, så de kan i praksis ikke mødes for et løft der
trænes over fem reps.

Q1 forbliver lukket på måling mod tokens: `#16A34A` på `#FFFFFF` = 3,30:1 ved 12sp SemiBold, hvor
kravet er 4,5:1.

### Nyt krav til næste runde

| Fil | Skal fange | Til |
| --- | --- | --- |
| `analytics-hipabduction-11aug-<fase>.png` | Hip Abduction over en periode der indeholder 11. august, med Sessions-striben synlig | R1 |
| `analytics-atpr-lys-<fase>.png` | Et løft hvis seneste session ER dets PR — findes måske kun for et 1–5-reps-løft | Q1 |

## Runde 4 — hvad der kræves

Runde 3 blev bygget og testet i et **isoleret worktree**, fordi arbejdstræet ikke kunne kompilere:
den anden agent havde `AiExportScreen`, `AiExportViewModel` og `ChipColors` i gang. Koden er
verificeret (662 tests, `assembleDebug`), men R2 er aldrig set på en skærm.

**En `installDebug` fra arbejdstræet lægger den anden agents halvfærdige ændringer på ejerens
telefon.** Byg fra et rent worktree på den commit der skal verificeres, eller vent til træet er
rent.

| Fil | Skal fange | Lukker |
| --- | --- | --- |
| `analytics-r5-lys-efter-<fase>.png` | Strength-kortet for **Hip Abduction**: scatterens sidste prik PÅ den stiplede PR-linje, med kortets tekst i samme billede. Teksten skal læse "At PR · 135.1 kg" | R6, punkt 1 |
| `analytics-pr-over-fem-reps-efter-<fase>.png` | "x kg from PR" for et løft der køres over 5 reps — tallet skal have ændret sig, fordi PR'en nu må komme fra 6–12-reps-sæt | R6, punkt 2 |
| `analytics-ingen-paalidelig-pr-efter-<fase>.png` | Et løft uden ét eneste sæt på 12 reps eller derunder: `getActualPR` returnerer `null`, og PR-linjen falder tilbage på kurvens maksimum. Tilstanden er aldrig set. Crunches (17–20 reps) er bedste bud | R6, punkt 3 |
| `analytics-stribe-lang-efter-<fase>.png` | Striben på 1-års-perioden for et løft med mange sessioner | R6, punkt 4 / Q5 |

### R5's billede kræver ÉT billede, ikke to

Prikken og teksten skal være i samme frame. Hele ID'et handler om at de to modsagde hinanden, så
et billede af grafen uden teksten — eller omvendt — lukker ingenting. Det er den fejl
"et acceptkriterium med flere ankre kræver ét screenshot per anker" er skrevet for at forhindre,
i sin omvendte form: her er de to ankre i ét kort og skal blive i ét billede.

### R5 og R3 er ikke længere ejerspørgsmål

Begge blev afgjort 2026-08-13. R5 gik til vej 1 og er implementeret i `2450cf0`; R3 blev lukket
uden ændring. Begge beslutninger med begrundelse står i `docs/analytics/owner_decisions.md`.
R3 lukkes ikke på et billede overhovedet — tallene var allerede målt, og svaret var domænemæssigt.

### Forventet bivirkning, så den ikke rapporteres som et fund

Efter R5 kan Strength-kortet og Recent PRs vise to forskellige tal for "PR" på samme løft, hvis
løftet trænes over tolv reps. Det er den accepterede pris ved vej 1. Bemærk det, men rapportér
det kun hvis forskellen optræder for et løft der trænes UNDER tolv reps — så er der noget andet
galt.

## Runde 4 / fase 6 — hentet 2026-08-13, 10:13–10:20

Bygget fra det rene worktree `C:\IronLog\analytics` på `247b3a1` og installeret 10:06 — altså
netop den commit R6 skulle verificere, og uden den anden agents `AiExportScreen`/`ChipColors`.
663 tests grønne. Lyst tema fremkaldt med `cmd uimode night no` og sat tilbage til `yes`
bagefter; appens egen tema-præference blev ikke rørt. Skærmen ført tilbage til Exercise-fanen,
4 weeks, Lat Pulldown, toppen.

| Fil | Lukker | Målt |
| --- | --- | --- |
| `analytics-r5-lys-efter-fase6.png` | **R6 pkt 1** | Hip Abduction læser "At PR · 135.1 kg". Stiplet linje centrum **y=1535,0** (probet x=500, grøn `#95D6AD`, y=1533–1537); sidste prik centrum **y=1535,0** (probet x=939, blå `#7CA1F3`, y=1529–1541). **Afstand 0 px.** Akse-kontrol: 140 kg y≈1507, 130 kg y≈1567 → 6 px/kg → y=1535 = 135,3 kg mod kortets 135,1 |
| `analytics-pr-over-fem-reps-efter-fase6.png` | **R6 pkt 2** | Lat Pulldown læser "11.7 kg from PR · 158.5 kg" |
| `analytics-ingen-paalidelig-pr-efter-fase6.png` | **Intet — se nedenfor** | Crunches læser "1.7 kg from PR · 80.0 kg". Filen er beholdt som dokumentation af at tilstanden IKKE blev fremkaldt |
| `analytics-stribe-lang-efter-fase6.png` | **R6 pkt 4 / Q5, delvist** | Bench Press, 1 år, **99 sessioner**. Flise: dato / `125 x 5` / `@8.5` / `e1RM 147.6`, uden overlap. Scroll ikke testet |

### Punkt 3 blev ikke fremkaldt, og buddet var forkert

v4 pegede på Crunches (17–20 reps) som løftet uden ét eneste sæt inden for rep-loftet. Striben
viser `50 x 12` og `47.5 x 14`. Tolv reps ligger inden i loftet på 2..12, så `getActualPR`
returnerer ikke `null` for Crunches, og kortets tal er et almindeligt PR-opslag.

Tilstanden er ikke jagtet videre, fordi ejeren samme dag besluttede R7, som fjerner selve den
fallback punktet skulle fotografere. Punktet er `SUPERSEDED BY #R7` i handoff v5.

### R5's billede dokumenterer adfærd der nu er besluttet om

`analytics-r5-lys-efter-fase6.png` viser R5's vej 1 virke efter hensigten. Ejerens R7-instruks,
givet efter billedet blev taget, ophæver vej 1 for linjens vedkommende. Billedet slettes ikke —
det er beviset for at R5 blev implementeret korrekt, og for hvad skærmen så ud som før R7. Et
efter-billede der bliver forældet af en senere beslutning, er stadig evidens for den runde det
tilhørte.

### Krav til runden efter R7

| Fil | Skal fange | Til |
| --- | --- | --- |
| `analytics-r7-ingen-linje-lys-efter-<fase>.png` | Et løft uden sæt på én rep: hverken stiplet linje, `Lifted PR`-mærke i legenden eller undertekst. Y-aksen skal stadig rumme kurven | R7 AC1, AC2, AC3, AC5 |
| `analytics-r7-maalt-single-lys-efter-<fase>.png` | Et løft MED et registreret single: linjen står på singlens vægt, underteksten regner mod samme tal | R7 AC4 |
| `analytics-stribe-scrollet-efter-<fase>.png` | Striben ved 99 fliser efter én vandret swipe, stadig på Analytics | Q5's rest |

Findes der intet løft med et registreret single i ejerens data, kan AC4 ikke fotograferes.
Det skal da skrives som `CANNOT VERIFY` — ikke lukkes på kildelæsning alene, og ikke lukkes
ved at kalde AC2's billede for bevis på begge dele.

## Runde 5 / fase 7 — hentet 2026-08-13, 10:56–11:06

R7 implementeret og installeret fra `C:\IronLog\analytics`. Lyst tema via `cmd uimode night no`,
sat tilbage til `yes`; skærmen ført tilbage til Exercise-fanen, 4 weeks, Lat Pulldown.

| Fil | Lukker | Målt |
| --- | --- | --- |
| `analytics-r7-maalt-single-lys-efter-fase7.png` | **R7 AC4** | Bench Press: "2.4 kg from PR · 150.0 kg". Stiplet grøn linje y=1714–1718, centrum **1716,0**. Gridlines 155 kg y≈1646, 150 kg y≈1717,5, 145 kg y≈1789,5 → 14,35 px/kg → linjen står på **150,1 kg** mod kortets 150,0. Før R7 stod samme kort på estimatet 163,7 |
| `analytics-r7-ingen-linje-lys-efter-fase7.png` | **R7 AC1, AC2, AC3, AC5** | Hip Abduction: **0 grønne pixels** i hele graf-området (y 1330–1800, x 190–1000) — ingen stiplet linje. Legenden har kun `Est. 1RM` og `EMA Trend`. Ingen undertekst; legenden er rykket fra y=1427 til y=1317, præcis undertekstens højde. Y-aksen 90–150 kg rummer kurven |
| `analytics-stribe-scrollet-efter-fase7.png` | **Q5's rest** | Bench Press, 1 år, 99 fliser. Swipe 820 → 320 px ved y=1310: fliserne gik fra "10 Aug / 7 Aug / 2 Aug" til "2 Aug / 30 Jul / 25 Jul", periodeoverskriften uændret — sidegesten ikke fanget |

### AC4 kunne fotograferes alligevel

`review-evidence.md` skrev at AC4 måske ikke kunne lukkes, fordi ejeren ingen singler havde. Den
antagelse kom fra de tre synlige fliser i Bench Press' stribe. `getMeasuredSingle` har intet vindue,
og der ligger et målt single på 150 kg længere tilbage i historikken. AC4 er derfor lukket på et
billede, ikke som `CANNOT VERIFY`.

### Det første fase 7-billede blev kasseret

`analytics-r7-ingen-linje-lys-efter-fase7.png` blev taget om. Den første version viste R7 virke, men
afslørede samtidig at x-aksen var faldet fra fem ugelabels til én — se R8 i handoff v5. Filen er
overskrevet med et billede fra den rettede build, fordi et efter-billede skal vise den kode der
faktisk skal leve videre. Fejlen selv er dokumenteret i handoffen og i `implementation_log.md`, så
den ikke går tabt med billedet.

## Hvad et efter-billede ikke kan lukke

- Kontrast-ID'er (A1, A5) kræver et **tal**, ikke et billede der ser fint ud.
- A4 lukkes ved kildelæsning. Ingen screenshot beviser hvad TalkBack siger.
- A3's dump-del (klikbar node ≥ 48 dp) lukkes i UI-dumpet, ikke på billedet.

## Enheden

Screenshots hentes kun når ejeren udtrykkeligt beder om det, og ejeren betjener telefonen.
Den holder rigtig træningshistorik. Kør aldrig `connectedAndroidTest` mod den.
