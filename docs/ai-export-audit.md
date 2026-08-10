# AI-export — audit af en rigtig prompt

Dato: 2026-08-10. Kilde: fuld 4-ugers udskrift fra telefonen (Upper/Lower Bench,
Intensification Wk2), holdt op mod `AiReportEngine.kt` læst fra disk.

Dette er første gang exporten er læst end-to-end. CLAUDE.md regel 15 forudsagde
hvorfor det var værd at gøre; fire af de fem fund nedenfor kunne ikke ses i
unit-testene, fordi de handler om hvad dokumentet *påstår*, ikke om hvad de
enkelte funktioner returnerer.

**Status: alle fem rettet 2026-08-10**, plus brand-differentieringen og
forældelses-grænsen der kom fra brugerens egne indvendinger undervejs. Hvert fund
har nu en test der ville have fanget det. Beskrivelserne nedenfor står i datid og
er bevaret som begrundelse for hvorfor koden ser ud som den gør.

Verificeret mod en ny udskrift samme dag. Alle fem rettelser landede. Læsningen
af den nye udskrift fandt ét fund mere, som kun kunne ses i output:

## A6 — 1,05 blev trykt som "1.0" [BUG, fundet ved at læse rettelsen]

Blok-linjen fra A2 skrev `(volume ×1.0)` for Intensification uge 2, hvor
`weekConfig(2)` er `1.05f`. Prompten fortalte altså modellen at ugen var
uskaleret mens volumen var 5 % oppe.

`%.1f` var årsagen, og retningen var ikke indlysende: `1.05f` gemmes som
1.04999995, så den runder **ned** til 1.0 og ikke op til 1.1. Multiplikatorer
trykkes nu med to decimaler, og en test kræver at hver enkelt multiplikator i
hele cyklussen overlever formatering som en unik streng.

Dette er regel 15 i ren form: rettelsen havde tests, testene var grønne, og
fejlen var kun synlig i den færdige tekst.

---

## A1 — To forskellige tal hedder begge "target" [BUG]

Overskriften siger `BACK: 12 sets`. Hver eneste uge-linje under den siger
`BACK: ... / target 11`. Procenterne regnes med 11 (`10.0/11 = 91%`,
`13.0/11 = 118%`, `9.0/11 = 82%`).

Årsag, `AiReportEngine.kt`:

- linje 136 skriver `muscleTargets` — det **blok-skalerede** mål for den uge
  programmet står i lige nu
- linje 152 skriver `baselineTargets` — det **uskalerede** mål
- linje 130 lover eksplicit at procenter er "vs baseline weekly targets
  (before block scaling)"

Overskriften modsiger altså dokumentets egen erklærede konvention.

**Hvorfor kun BACK afslører det:** Intensification Wk2 har multiplier 1,05.
`round(11 × 1,05) = 12`, mens hver anden muskel runder tilbage til sig selv
(8→8, 6→6, 5→5). BACK er den eneste hvis afrunding krydser en grænse. I
Accumulation Wk4 (×1,50) ville *hver* række være uenig med overskriften.

**Den anden halvdel:** overskriften viser ét bestemt tal — den *nuværende* uges
skalerede mål — over en tabel med fire uger der hver havde sin egen multiplier
(Acc Wk3 1,40 · Acc Wk4 1,50 · Int Wk1 1,20 · Int Wk2 1,05). Ét skaleret tal kan
ikke være målet for fire uger.

## A2 — Prompten henviser til et tal den aldrig skriver [BUG]

Linje 130 slutter: *"See per-session Block context for the adjusted target."*

Per-session-konteksten i den faktiske udskrift er:

```
> Block: Intensification · Wk2
> Recovery: Sleep: 3/5, Stress: 2/5, Session RPE: 8.5/10
> RPE adherence: 91% on-target (11/12 rated sets) · avg −0.1 vs target
```

Der er intet justeret mål — hverken her eller andre steder i dokumentet. Modellen
bliver sendt efter information der ikke findes.

## A3 — Tre forskellige tidsvinduer i ét dokument [BUG]

| Sektion | Vindue |
|---|---|
| Executive Summary | W29–W32 (4 uger) |
| Data Quality | "Weeks with logged sessions: **4/5**" |
| Training Frequency | W26–W33, "Average over **9 weeks**" |

En model der spørges "træner jeg nok?" kan ikke vide hvilket vindue der er
emnet. Frekvens-sektionen ignorerer det valgte interval helt.

## A4 — REGRESS erklæret på ét sæt data mod ét sæt data [BUG]

`appendStrengthTrendSection`, linje 415:

```kotlin
val edge = minOf(ENDPOINT_SESSIONS, daily.size / 2).coerceAtLeast(1)
```

Ved 3 sessioner er `3 / 2 = 1` → `edge = 1`, altså første session mod sidste
session. Kommentaren tre linjer over siger at netop det blev fjernet:

> *"First-vs-last made the whole verdict turn on two data points … one bad
> session at either end flipped PROG to REGRESS"*

Vinduet træder først i kraft ved 4 sessioner. Både Deadlift og 45° Leg Press har
præcis 3 i denne udskrift, og begge blev stemplet `↓ REGRESS`.

**Og datagrundlaget bærer det ikke.** Deadlift i loggen:

| Dato | Sæt | e1RM |
|---|---|---|
| 07-18 | 205,0 × 5 @8 | 246,0 |
| 07-26 | 207,5 × 5 @8 | 249,0 |
| 08-03 | 210,0 × 3 @8 | 236,3 |

Vægten gik **op** 5 kg. e1RM faldt fordi reps gik fra 5 til 3 — hvilket er
præcis hvad en Intensification-blok er til for. Modellen får at vide at løfteren
regredierer, fordi løfteren følger planen. Samme mønster på 45° Leg Press
(390×5 → 390×6 → 392,5×4).

## A5 — FOREARMS 0 % i tre af fire uger [DESIGNVALG, ikke bug]

`FOREARMS: 0.0 sets / target 6 (0%) +1.5 sec` i W30, W31 og W32.

Løfteren laver ikke direkte underarmsarbejde — kun sekundær involvering. At
række en model "0 % af målet, tre uger i træk" inviterer til en anbefaling om at
tilføje underarmstræning. Samme form som `0/8`-fundet i regel 17.

Bemærk at `getDefaultTarget` giver FOREARMS **4**, mens udskriften siger 6 —
altså findes der en gemt række der overskriver defaulten. Det er forventet
(regel 20), men det betyder at baseline-justeringen fra 08-08 ikke nåede dette
mål.

---

---

## Hvad rettelserne gjorde

| Fund | Rettelse |
|---|---|
| A1 | Ét `effectiveTargets`-map fodrer både overskriften og uge-linjerne, så de ikke kan blive uenige. Overskriften hedder nu "Baseline weekly targets (before block scaling)". |
| A2 | Blok-linjen skriver multiplikatoren: `> Block: Intensification · Wk2 (volume ×1.1)`. Henvisningen peger nu på et tal der findes. |
| A3 | `- Export window: 2026-07-13 – 2026-08-10` står én gang øverst, og frekvens-sektionen erklærer at den bevidst er bredere. |
| A4 | `MIN_ENDPOINT_SESSIONS = 2` — en retning kræver fire sessioner. Under det skrives værdierne uden dom: *"3 sessions — too few to call a trend; needs 4+"*. |
| A5 | Muskler der aldrig er primære i vinduet nævnes samlet, med at det er et programmeringsvalg og ikke et hul i loggen. |

## A7 — linjeskiftet i frekvens-sektionen [IKKE en fejl i appen]

Tre udskrifter i træk havde et linjeskift midt i ordet "sessions" i W30-linjen —
altid samme sektion, aldrig samme tegn, og rykket tidligere hver gang dokumentet
voksede foran det. Mønsteret passede på en fast tegn-grænse.

Afgjort ved at lade exporten skrive prompten til `cacheDir/ironlog_prompt_latest.txt`
og læse bytes direkte fra enheden:

```
310:- W30 2026: 5 sessions (Mon, Wed, Thu, Sat, Sun) – 2 rest days$
```

Én ren linje. Ingen linje i hele filen starter midt i et ord. **Appens output er
fejlfrit**; bruddet opstår i kopi-vejen — udklipsholder, browser eller
indsætningen — og kan ikke rettes i koden.

Filen bliver liggende. Den er den eneste måde at læse exporten uden at sende den
gennem tre lag der hver kan ændre den, og næste gang noget ser forkert ud i en
indsat prompt tager den ét minut at afvise eller bekræfte:

```
adb exec-out run-as com.example.ironlog cat cache/ironlog_prompt_latest.txt
```

## Uverificeret

Executive Summary påstår: *"This is the same count the app's own weekly heatmap
shows."* Log-skærmens bjælke viser `BCK 4/14` — et **tredje** BACK-tal ved siden
af exportens 12 og 11. Log-bjælken er rotations-vinduet, ikke uge-vinduet, så
det er sandsynligvis en anden normalisering og ikke nødvendigvis en fejl. Ikke
efterprøvet. Påstanden om at tallene "agree" er heller ikke efterprøvet efter
RPE-7- og back-off-ændringerne.
