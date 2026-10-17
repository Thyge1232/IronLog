<!-- version: 4 -->

# HANDOFF — Analytics (begge faner)

- **Screen name:** Analytics
- **Slug:** `analytics`
- **Dato/tid:** v4 skrevet 2026-08-13 efter ejerens beslutninger om R5 og R3
- **Forrige versioner:** `handoffs/history/analytics-handoff-v1.md` (A1–A19),
  `-v2.md` (R1–R4, Q1–Q5), `-v3.md` (R5, R3, R6). Denne fil er kun det der er ÅBENT.

## Hvad der er lukket siden v3

| ID | Resultat |
| --- | --- |
| R5 | **LUKKET i kode, ikke på skærm.** Ejeren valgte vej 1: `effectivePR` er nu det største af den rep-cappede PR og kurvens maksimum, så `gap` ikke kan blive negativ. Commit `2450cf0`. Skal stadig ses på enheden — se R6 |
| R3 | **LUKKET af ejeren uden ændring.** e1RM i sessionsstriben er ikke et kritisk tal; 5,17:1 lyst og 4,73:1 mørkt accepteres som "målt, inden for WCAG, bevidst ikke hævet" |

**Rettelse til v3's egen spec, ført til protokols:** v3 tilbød tre veje ud af R5. Vej 3 —
"ingen PR-linje når intet sæt er inden for loftet" — løser ikke det tilfælde den var skrevet
til. Hip Abduction HAR et sæt inden for loftet (11 reps, 123,8); linjen ville stadig blive
tegnet og modsigelsen stå. Vej 3 dækkede kun R6's null-tilfælde, som allerede havde en
fallback. Valget stod reelt mellem to veje, og det blev sagt før ejeren svarede. En spec der
tilbyder en vej der ikke går nogen steder, er en spec der kan få et forkert valg til at se
informeret ud.

## Prioriteret action-tabel

| ID | Severity | Screen/Component | Problem | Specification | Success metric |
| --- | --- | --- | --- | --- | --- |
| R6 | Major | Strength-kortet, Recent PRs | R2's OG R5's virkning er aldrig set på en skærm | Byg fra rent træ, fotografér de fire tilstande | Alle fire billeder i `review-evidence.md` findes og viser det de lover |
| Q5 | Minor | Sessions-striben | Kun set med 3 og 8 fliser | Fotografér 1-års-perioden for et løft med mange sessioner | Striben er læsbar og scroller uden at fange sidegesten |

R6 er hævet fra Minor til Major i denne version. Den dækker nu to ændringer i stedet for én, og
begge ændrer et tal løfteren læser som fakta om sin egen træning.

## Detailed specifications

### R6 — hverken R2 eller R5 er set på enheden

Runde 3 og denne runde er begge bygget og testet i et **isoleret worktree**, fordi arbejdstræet
ikke kunne kompilere: den anden agent har `AiExportScreen`, `AiExportViewModel` og `ChipColors`
i gang. Koden er verificeret — 663 tests grønne, `assembleDebug` succesfuld — men ingen af de to
ændringer har været på en skærm.

**En `installDebug` fra arbejdstræet lægger den anden agents halvfærdige ændringer på ejerens
telefon.** Byg fra et rent worktree på den commit der skal verificeres.

Fire tilstande skal fanges:

1. **R5's rettelse på Hip Abduction.** Kortet skal nu læse "At PR · 135.1 kg", ikke
   "19.8 kg from PR · 123.8 kg", og scatterens sidste prik skal ligge PÅ den stiplede linje —
   ikke over den. Teksten og prikken skal være i samme billede; det er hele pointen med ID'et,
   og et billede af kun det ene lukker det ikke.
2. **R2's rettelse på et løft der køres over fem reps.** "x kg from PR" skal have ændret sig,
   fordi PR'en nu må komme fra 6–12-reps-sæt hvor den før var bundet til 2–5.
3. **Et løft uden ét eneste sæt på tolv reps eller derunder.** `getActualPR` returnerer `null`,
   og PR-linjen falder tilbage på kurvens maksimum. Tilstanden er aldrig set. Crunches (17–20
   reps) er det bedste bud i ejerens data.
4. **Q5's rest:** striben på 1-års-perioden for et løft med mange sessioner.

**Forventet bivirkning der IKKE er en fejl:** for et løft trænet over tolv reps viser
Strength-kortet og Recent PRs nu to forskellige tal for "PR". Det er prisen ejeren accepterede
ved vej 1. Se det, og lad være med at rapportere det som et nyt fund — men noter hvis forskellen
er større end forventet, eller hvis den optræder for et løft der trænes UNDER tolv reps, for så
er der noget andet galt.

## State-gaps

| Tilstand | Fanget | Note |
| --- | --- | --- |
| R1's rettelse | Ja | `analytics-r1-efter-fase5.png` |
| Balance-kortets top | Ja | Runde 2 |
| Striben, mørkt tema | Ja | Runde 2 |
| R2's virkning | **Nej** | R6, punkt 2 |
| R5's virkning | **Nej** | R6, punkt 1 |
| PR-linje uden rep-max-kandidat | **Nej** | R6, punkt 3. Aldrig set i nogen runde |
| Striben ved ~99 fliser | Nej | R6, punkt 4. Kun set med 3 og 8 |
| Form Gap 3–7 % og >7 % | Nej | Ikke i ejerens data; lukket på måling mod tokens |
| Loading, error, offline, first-run, font scale 1,3 | Nej | Uændret siden v1 |

## Verification plan

1. R6 kræver et build fra et rent træ og en telefon ejeren har sagt er fri. Begge dele skal
   være på plads FØR runden startes; en runde der begynder uden dem, ender i CANNOT VERIFY.
2. Punkt 1 og 3 er de vigtigste. Punkt 1 er det eneste bevis på at R5 virker; punkt 3 er en
   tilstand ingen har set i fire runder.
3. Kontrast-ID'er lukkes på et målt tal i begge temaer, ikke på et billede der ser rigtigt ud.
   Der er ingen åbne kontrast-ID'er tilbage på denne skærm.

## Åbne issues

| ID | Status | Severity | Kort problem | Næste handling |
| --- | --- | --- | --- | --- |
| R6 | ÅBEN | Major | R2 og R5 aldrig set på enheden | Reviewer, når træet er rent og telefonen er fri |
| Q5 | DELVIST | Minor | Striben kun set ved 3 og 8 fliser | Foldet ind i R6 som punkt 4 |
| R1, R2, R3, R4, R5, Q1, Q2, Q3, Q4 | LUKKET | — | Se tabellerne øverst og i v3 | Ingen |
