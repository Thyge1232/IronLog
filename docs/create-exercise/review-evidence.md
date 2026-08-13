# Review evidence — Create Exercise

Reviewer ejer denne fil. Builder må læse den, aldrig skrive den.

Orchestrator tjekker at HVER fil nedenfor findes, før qa køres. Mangler en, hentes den først —
en runde der lukker med CANNOT VERIFY er ikke lukket.

## Runde 1 — før-tilstand (findes)

| Fil | Tilstand |
| --- | --- |
| `screenshots/create-exercise-top-lys-foer.png` | Lyst tema, toppen: Name (tom), Primary Muscle (Shoulders valgt), Secondary Muscles udfoldet (Biceps valgt) |
| `screenshots/create-exercise-advanced-lys-foer.png` | Lyst tema, bunden: Equipment (Cable valgt), Brand & Increment udfoldet (Gym80, 2,5 kg), SAVE-bar |
| `screenshots/create-exercise-brandsheet-lys-foer.png` | Lyst tema, brand-arket åbent over scrimmet side |
| `screenshots/create-exercise-top-moerk-foer.png` | Mørkt tema, toppen: samme primærmuskel som lys, men Hamstrings valgt som sekundær |
| `screenshots/create-exercise-advanced-moerk-foer.png` | Mørkt tema, bunden: Equipment (Dumbbell valgt), Brand & Increment udfoldet (Gym80, 2 kg) |
| `screenshots/create-exercise-brandsheet-moerk-foer.png` | Mørkt tema, brand-arket åbent |

**Ingen UI-dump i runde 1.** Telefonen måtte ikke bruges. Al geometri er målt i pixels på
billederne ovenfor og mod tokens i `Theme.kt` / M3 1.4.0-kilden.

De to `brandsheet`-billeder er taget FØR brandvalget og `advanced`-billederne EFTER. Fluebenet
ved den valgte brand inde i arket er derfor ikke fotograferet i runde 1.

## Runde 2 — efter implementering (kræves)

Ét billede pr. anker. Ét billede har gentagne gange skjult netop det symptom kriteriet var
skrevet for at fange, så en delmængde lukker ikke runden.

### Kræver enhed

| Fil | Tilstand | Lukker |
| --- | --- | --- |
| `screenshots/create-exercise-primary-tom-lys-efter-r2.png` | Lyst, Primary Muscle-kortet med **ingen** chip valgt | AC-C1, AC-P2 |
| `screenshots/create-exercise-primary-valgt-lys-efter-r2.png` | Lyst, samme kort med **Shoulders** valgt — samme scrollposition | AC-C1, AC-P2 |
| `screenshots/create-exercise-name-hvile-lys-efter-r2.png` | Lyst, Name-feltet tomt og ude af fokus | AC-P1 |
| `screenshots/create-exercise-name-hvile-moerk-efter-r2.png` | Mørkt, Name-feltet tomt og ude af fokus | AC-P1 (begge temaer) |
| `screenshots/create-exercise-name-fejl-lys-efter-r2.png` | Lyst, SAVE trykket med tomt navn — "Name is required" synlig | AC-P1 (fejl ≠ hvile), state-gap |
| `screenshots/create-exercise-brandsheet-lys-efter-r2.png` | Lyst, brand-arket åbent, underkant med i billedet | AC-P3 |
| `screenshots/create-exercise-advanced-dumbbell-urort-efter-r2.png` | Dumbbell valgt, increment urørt, Brand & Increment **sammenfoldet** | AC-P4 |
| `screenshots/create-exercise-advanced-dumbbell-2komma5-efter-r2.png` | Dumbbell valgt, 2,5 kg valgt, header viser "· 2.5 kg" | AC-P4 |
| `screenshots/create-exercise-bodyweight-efter-r2.png` | BODYWEIGHT valgt — Brand & Increment-kortet væk | AC-C2, state-gap |
| `dump-primary-valgt-efter-r2.xml` | UI-dump for samme tilstand som `primary-valgt` | AC-C1, AC-P7 (bounds + content-desc) |

### Lukkes UDEN billede

| ID | Metode |
| --- | --- |
| AC-C2 | End-to-end på en gemt øvelse: åbn den i biblioteket og læs navnet. Ikke kodelæsning. |
| AC-P1 | `ui-measure contrast` på pixel-probe af kanten i de to `name-hvile`-billeder. Ikke på tokenet alene. |
| AC-P2 | `ui-measure rhythm` på `primary-tom`-billedet. |
| AC-P5 | To gem-fejl i træk. Kræver en fremprovokeret DB-fejl; hvis den ikke kan fremkaldes, luk på kodelæsning og **skriv at det er kodelæsning**. |
| AC-P6 | Kræver en øvelse med ikke-preset increment i basen. Findes ingen, marker ID'et `[UMÅLT]` frem for at kalde det bestået. |
| AC-P7 | TalkBack-udskrift. |
| AC-P9 | `./gradlew assembleDebug` + `testDebugUnitTest`. |

### Må IKKE køres

`connectedAndroidTest` / `connectedDebugAndroidTest` mod ejerens telefon. Den afinstallerer
appen bagefter og sletter træningshistorikken (CLAUDE.md regel 3b).
