# Review-evidence — Exercise Library

Reviewer ejer denne fil. Builder må læse den, aldrig skrive den.

Handoff: `handoffs/exercise-library-handoff.md` (version 1).
Runde 1, sat 2026-08-13.

**Orchestrator: tjek at HVER fil nedenfor findes, før QA køres.** Mangler én, hentes den først —
en runde der lukker med CANNOT VERIFY er ikke lukket.

Alle stier er relative til `docs/exercise-library/`. Alle captures i `.png` — efter-billederne fra
adb (`exec-out screencap -p`), før-billederne konverteret fra telefonens eget galleri.

---

## Før-evidens (findes allerede)

| Fil | Tilstand |
| --- | --- |
| `screenshots/exercise-library-liste-top-moerk-foer.png` | Liste, top, mørk |
| `screenshots/exercise-library-liste-top-lys-foer.png` | Liste, top, lys |
| `screenshots/exercise-library-brandsheet-moerk-foer.png` | Brand-ark (45° Leg Press), mørk |
| `screenshots/exercise-library-brandsheet-lys-foer.png` | Brand-ark (Leg Extension), lys |
| `screenshots/exercise-library-raekkemenu-moerk-foer.png` | ⋮-menu, mørk |
| `screenshots/exercise-library-raekkemenu-lys-foer.png` | ⋮-menu, lys |
| `screenshots/exercise-library-muskelsheet-lys-foer.png` | Muskelfilter-ark, lys |
| `screenshots/exercise-library-filter-barbell-lys-foer.png` | Barbell-filter aktivt, lys |

Der findes **ingen** UI-dumps fra før. EL7 og EL9 kan derfor kun sammenlignes mod kilden, ikke mod
en tidligere dump.

---

## Krævet efter implementering

### Screenshots

| Fil | Tilstand | Lukker |
| --- | --- | --- |
| `screenshots/exercise-library-muskelsheet-lys-efter-r1.png` | Muskelark, ÅBNINGSTILSTAND (ikke scrollet), lys | EL1 AC1, AC2; EL5 AC1 |
| `screenshots/exercise-library-muskelsheet-moerk-efter-r1.png` | Samme, mørk — **mangler helt i før-sættet** | EL1 AC4; EL5 AC1 |
| `screenshots/exercise-library-muskelsheet-bund-efter-r1.png` | Muskelark scrollet til bunden, lys | EL1 AC3 (alle 12 valg nået) |
| `screenshots/exercise-library-chips-lys-efter-r1.png` | Chip-rækken i hvile, lys | EL2 AC1, AC3 |
| `screenshots/exercise-library-chips-moerk-efter-r1.png` | Chip-rækken i hvile, mørk | EL2 AC1, AC3 |
| `screenshots/exercise-library-udstyrsark-lys-efter-r1.png` | Kun ved løsning B: udstyrs-arket åbent | EL2 AC2 |
| `screenshots/exercise-library-liste-top-lys-efter-r1.png` | Liste ved toppen, lys — FAB udvidet | EL3 AC2; EL6 AC2 |
| `screenshots/exercise-library-liste-scrollet-lys-efter-r1.png` | Liste scrollet væk fra toppen, i HVILE (finger sluppet) | EL3 AC1 |
| `screenshots/exercise-library-liste-bund-lys-efter-r1.png` | Listens sidste række synlig | EL3 AC3 |
| `screenshots/exercise-library-snackbar-gemt-lys-efter-r1.png` | Umiddelbart efter at en øvelse er gemt | EL4 AC1, AC3 |
| `screenshots/exercise-library-snackbar-slettet-lys-efter-r1.png` | Umiddelbart efter en sletning, med Undo synlig | EL4 AC2 |
| `screenshots/exercise-library-slettet-fortrudt-lys-efter-r1.png` | Efter tryk på Undo — øvelsen tilbage i listen | EL4 AC2 |
| `screenshots/exercise-library-raekkemenu-lys-efter-r1.png` | ⋮-menu, lys | EL10 (kun hvis ejeren vælger ændring) |

**Ét screenshot pr. anker.** EL1 kræver både åbnings- og bundtilstand: åbningsbilledet beviser at
scroll-cue'et findes, bundbilledet at alle 12 valg kan nås. Ét billede har gentagne gange skjult
netop det symptom kriteriet var skrevet for at fange.

**EL2 kræver begge temaer.** Fade-fejlen er målt i mørkt og forudsagt i lyst; et fix der kun
verificeres i ét tema lukker ikke ID'et.

**EL3 AC1 kræver et billede taget i HVILE.** Det er hele pointen i fundet: FAB'en er kollapset mens
fingeren bevæger sig og folder sig ud igen når den slipper. Et capture midt i en scroll beviser
ingenting.

### UI-dumps

| Fil | Tilstand | Lukker |
| --- | --- | --- |
| `dump-liste-top.xml` | Liste ved toppen | EL7 (stjernens content-desc på begge rækketyper), EL9 (⋮-nodens bounds), EL6 AC3 |
| `dump-muskelsheet.xml` | Muskelark åbent | EL1 (at de skjulte rækker findes i træet), EL5 |

Husk at en `LazyColumn` kun komponerer det synlige: det der aldrig var på skærmen, er heller ikke i
dumpet. Et dump af muskelarket i åbningstilstand indeholder derfor IKKE Quads — og det er netop
evidensen for at rækken er utilgængelig, ikke et hul i dumpet.

### Målinger der ikke kan lukkes på et billede

| ID | Måles hvordan |
| --- | --- |
| EL2 AC1 | `ui-measure probe` på hver chip-labels glyf-pixels i begge efter-billeder, mod baggrunds-probe fra samme billede |
| EL5 AC1 | `ui-measure probe` på kantpixel og på arkets flade i begge temaer; kontrast beregnes på de MÅLTE værdier, ikke på tokens alene |
| EL9 | Kun dump. Builder må afvise ID'et med sin egen måling; reviewer retter da specen frem for at forsvare den |
| EL10 | `ui-measure contrast` på menuflade og tekst, målt i det lyse efter-billede |

---

## Tilstande der IKKE kan fotograferes i ejerens data

Disse skal lukkes på en måling mod tokens og på kildelæsning — ikke på et billede, og ikke ved at
lade som om de blev tjekket:

- `loadFailed` ("Could not load exercises") — kræver at repository kaster.
- "No exercises yet" — kræver et tomt bibliotek.
- "No favourites yet" (LB1-grenen) — kræver nul favoritter.
- Loading-skeletonet — findes kun i ~300ms og er ikke et acceptkriterie i denne runde.

"No matching exercises" KAN nås (skriv volapyk i søgefeltet) og er derfor ikke på denne liste — men
den er heller ikke krævet i runde 1.
