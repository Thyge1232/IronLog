<!-- version: 3 -->

# HANDOFF — Analytics (begge faner)

- **Screen name:** Analytics
- **Slug:** `analytics`
- **Dato/tid:** v3 skrevet 2026-08-13 efter runde 3
- **Forrige versioner:** `handoffs/history/analytics-handoff-v1.md` (A1–A19),
  `handoffs/history/analytics-handoff-v2.md` (R1–R4, Q1–Q5). Denne fil er kun det der er ÅBENT.

## Hvad runde 3 lukkede

| ID | Resultat |
| --- | --- |
| R1 | **LUKKET, verificeret på enheden.** Vinduets længde udledes nu af vinduet i stedet for af `periodWeeks * 7`. Striben for Hip Abduction leder med `82.5 x 13 · e1RM 135.1` — 11. august er tilbage. Evidens: `screenshots/analytics-r1-efter-fase5.png` |
| Q1 | **LUKKET af ejeren.** `.base` → `.onTint`: 3,30:1 → 7,13:1 lyst, 5,28:1 → 9,99:1 mørkt. Ikke fotograferet; tilstanden var ikke fremkaldelig |
| Q2 | **LUKKET.** A16 og A17 står nu som `SUPERSEDED BY #A18` |
| Q4 | **LUKKET.** Begge manglende billeder hentet i runde 2 |
| R4 | **LUKKET af den anden agent.** De lagde `scrollAwareFadeEdges` om fra brøkdel til dp i deres egen runde. Samme funktion, samme defekt — verificér mod deres ændring frem for at bygge en til |
| R2 | **PARTIAL, efter ejerbeslutning.** Loftet gælder PR-tallet, ikke kurven. Se nedenfor og `implementation_log.md` |

## Prioriteret action-tabel

| ID | Severity | Screen/Component | Problem | Specification | Success metric |
| --- | --- | --- | --- | --- | --- |
| R5 | Major | Strength-kortet | Kurven kan plotte en prik OVER PR-linjen, og kortet skriver "At PR" imens | Se detaljeret spec | Prikken og linjen modsiger ikke hinanden i nogen tilstand |
| R3 | Minor | Sessions-striben, e1RM | 5,17:1 lyst / 4,73:1 mørkt ved 11sp | Ejerbeslutning først: tæller e1RM som kritisk tal? | Hvis ja: ≥ 7:1 i begge temaer |
| R6 | Minor | Hele skærmen | R2's virkning er aldrig set på enheden | Installér og fotografér | Se verifikationsplanen |

## Detailed specifications

### R5 — kurven kan stå over sin egen PR-linje

**Dette er ikke en fejl i implementeringen. Det er prisen ved den model ejeren valgte, og den skal
ses på skærmen før den accepteres.**

Efter R2 er loftet på 12 reps kun på den ene side af sammenligningen:

| Tal | Kilde | Rep-interval |
| --- | --- | --- |
| PR-linjen og "x kg from PR" | `getActualPR` | 1 (målt single) eller **2–12** |
| Prikkerne og "latest" | `toSession1RMPoints` | **alle** |

For Hip Abduction er 11. august repræsenteret af dagens bedste sæt, 82,5 × 13, med e1RM **135,1**.
`getActualPR` kan højst nå 11-reps-sættet, **123,8**. `gap = pr - latest` bliver dermed negativ,
og `atPr` er `gap <= 0.05f` — så kortet skriver **"At PR · 123.8 kg"** mens scatterens sidste prik
sidder synligt over den stiplede PR-linje.

En løfter der ser en prik over sin PR-linje og teksten "At PR" ved siden af, har fået at vide to
ting der ikke kan passe samtidig.

**Tre veje, og valget er ejerens:**

1. **Lad PR-linjen følge kurven.** `effectivePR` falder allerede tilbage på `scatterY.maxOrNull()`
   når `getActualPR` er null; det samme kunne gælde når kurven er højere. PR-linjen bliver da
   "det højeste du har plottet", hvilket er sandt for grafen — men "PR" kommer så til at betyde
   noget andet end på Recent PRs-kortet, og vi er tilbage ved to definitioner.
2. **Lad teksten sige hvad den sammenligner.** "At PR" bliver kun sandt når prikken og PR'en
   kommer fra samme rep-interval; ellers noget i retning af "above your best 2–12 rep set". Ærligt,
   og det gør uenigheden læsbar frem for skjult — men det er mere prosa på et kort der i forvejen
   har tre linjer.
3. **Skjul PR-linjen for løft hvor den ikke kan følge med.** Er der intet sæt inden for loftet i
   det plottede vindue, tegnes ingen PR-linje. Færrest ord, men kortet mister en reference for
   netop de accessories hvor den måske var mest nyttig.

**Acceptkriterier**

- Der findes ingen tilstand hvor scatterens maksimum ligger over PR-linjen, uden at kortets tekst
  siger hvorfor.
- "At PR" optræder kun når det er sandt inden for den definition kortet selv bruger.
- Verificeres på Hip Abduction, som i dag udløser tilstanden.

### R3 — e1RM-tallet i striben

`primary` ved `labelSmall` = 11sp. Målt: `#2563EB` på `#FFFFFF` = **5,17:1**, `#3B82F6` på
`#1A1A1A` = **4,73:1**. Begge over WCAG's 4,5:1 for normal tekst, begge under skærmens eget mål på
7:1 for kritiske tal ved genskin.

Spørgsmålet er ikke måleteknisk, det er domænemæssigt: er den estimerede 1RM et tal en løfter
læser under et pas, eller er det efterarbejde? Svarer ejeren ja, er kravet 7:1 og tokenet skal
skiftes; svarer de nej, lukkes ID'et som "målt, inden for WCAG, bevidst ikke hævet".

### R6 — R2 er ikke set på enheden

Runde 3 blev bygget og testet i et isoleret worktree, fordi arbejdstræet ikke kunne kompilere —
den anden agent havde `AiExportScreen`, `AiExportViewModel` og `ChipColors` i gang. Koden er
verificeret (662 tests, `assembleDebug`), men PR-tallets nye rep-interval er aldrig set på en
skærm.

Det der skal ses:

- Strength-kortets "x kg from PR" for et løft der køres over 5 reps. Tallet skal have ændret sig,
  fordi PR'en nu må komme fra 6–12-reps-sæt.
- Et løft uden noget sæt inden for loftet: `getActualPR` returnerer nu `null`, og PR-linjen falder
  tilbage på kurvens maksimum. Den tilstand er aldrig set.

## State-gaps

| Tilstand | Fanget | Note |
| --- | --- | --- |
| R1's rettelse | **Ja** | `analytics-r1-efter-fase5.png` |
| Balance-kortets top | Ja | Runde 2 |
| Striben, mørkt tema | Ja | Runde 2 |
| R2's virkning | **Nej** | R6 |
| R5's tilstand | **Nej** | Udløses af Hip Abduction i dag |
| "At PR" | Nej | Var uopnåelig før R1; udløses nu — men som R5, ikke som det tiltænkte |
| Form Gap 3–7 % og >7 % | Nej | Ikke i ejerens data; lukket på måling mod tokens |
| Striben ved ~99 fliser | Nej | Kun set med 3 og 8 |
| Loading, error, offline, first-run, font scale 1,3 | Nej | Uændret siden v1 |

## Verification plan

1. R5 er en ejerbeslutning før den er en opgave. Vælg vej 1, 2 eller 3.
2. R6 kræver et build fra et rent træ. Arbejdstræet har igennem hele runde 3 haft en anden agents
   arbejde i gang; en `installDebug` herfra lægger deres halvfærdige ændringer på ejerens telefon.
3. Kontrast-ID'er lukkes på et målt tal i begge temaer, ikke på et billede der ser rigtigt ud.

## Åbne issues

| ID | Status | Severity | Kort problem | Næste handling |
| --- | --- | --- | --- | --- |
| R5 | ÅBEN | Major | Prik over PR-linjen, mens kortet skriver "At PR" | Ejeren: vælg vej 1, 2 eller 3 |
| R6 | ÅBEN | Minor | R2 aldrig set på enheden | Reviewer, når træet er rent |
| R3 | SPØRGSMÅL | Minor | e1RM 5,17:1 / 4,73:1 mod 7:1-målet | Ejeren: kritisk tal? |
| Q5 | DELVIST | Minor | Striben kun set ved 3 og 8 fliser | Reviewer, næste capture-runde |
| R1, R2, R4, Q1, Q2, Q3, Q4 | LUKKET | — | Se tabellen øverst | Ingen |
