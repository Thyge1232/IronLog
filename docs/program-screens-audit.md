# Programlisten og programbyggeren — UX-audit

2026-08-12. De to skærme selv, ikke deres ark: `docs/builder-sheets-audit.md` dækker
periodiserings-, progressions- og volumenarkene, og `docs/planned-volume-audit.md` det sidste
i dybden. Ingen af dem så på listeskærmen eller byggerens egen flade.

Målt og læst fra disk. **To kandidater døde undervejs** — de står nederst, fordi et fund der
ikke holdt er lige så meget værd at skrive ned som et der gjorde.

| # | Fund | Alvor |
|---|---|---|
| PB1 | Skærmen har to gemme-modeller, og knappen navngiver den der allerede kører | **Begrebsmæssig** |
| PB3 | Minus-tegnet betyder tre forskellige ting i appen | Konsistens |
| PB4 | `*` på en låst celle forklares kun ved at trykke på den | Mindre |
| PL1 | "Create Program" er det svageste element på en skærm der findes for at vælge og skabe | Designvalg — ejeren |

---

## PB1. To gemme-modeller på én skærm

Byggeren gemmer **automatisk**. `triggerAutoSave()` kører debounced ved hver ændring,
topbarens undertitel skriver "· Saving…" og derefter status, og `BackHandler` kalder
`flushPendingSave()` på vej ud. Kommentaren ved BackHandler siger det rent:

> *"Back no longer needs intercepting to protect unsaved work — there is none."*

Og alligevel bærer skærmen en permanent, ekstrafed FAB med teksten **SAVE PROGRAM**.

Hvad den faktisk gør, står i dens egen kommentar:

> *"With autosave the button is just 'write it now'."*

Det er ikke helt hele sandheden, og forskellen er pointen:

| Programmets tilstand | Hvad FAB'en udretter |
|---|---|
| **Nyt / aldrig committet** (`isDraft = true`) | **Alt.** Autosave gemmer det som kladde; kun `saveProgramFinal()` sætter `isDraft = false`. Uden trykket findes programmet ikke rigtigt |
| **Eksisterende program** (`isDraft` allerede `false`) | **Intet varigt.** Autosave skriver allerede med `isDraft = false`, og tilbage flusher. Knappen fremskynder en debounce på et par sekunder |

Så den samme knap, med den samme tekst og den samme vægt, er i det ene tilfælde det der gør
programmet virkeligt, og i det andet en manuel fremskyndelse af noget der sker af sig selv.
Samtidig fortæller undertitlen brugeren at der er gemt. En skærm der både siger "gemt" og
viser en knap der siger "gem" beder brugeren om at gætte hvilken af de to der lyver.

**Rettelse:** vis FAB'en når den har noget at udrette — mens programmet er kladde eller
snavset — og lad undertitlen bære tilstanden alene når der ikke er noget at gemme. Skærmen
skjuler den allerede betinget (numpad åben, dag udfoldet), så mekanismen findes.

## PB3. Ét glyf, tre betydninger

`ProgressionPreset.STRAIGHT_SETS` tegnes med `Icons.Default.Remove` — minus-tegnet. Samme
glyf er:

- **formindsk** på hver eneste stepper i appen (`IndustrialStepperButton`, rotationslængde,
  reps, backoffs, muskelmål)
- **slet sæt** på log-skærmen, siden LX14 flyttede ⊖ ind i afkrydsningskolonnen
- **straight sets** her

To af de tre er handlinger, den tredje er en kategori. Appens egen K12-regel siger at en farve
ikke må bære to betydninger; det samme gælder et glyf, og her er der tre.

**Rettelse:** `Icons.AutoMirrored.Filled.TrendingFlat` — en vandret pil, altså "uændret", som
er præcis hvad straight sets er. Ikonet bruges allerede i appen, så der kommer ikke et nyt
formsprog ind.

## PB4. Asterisken er sin egen forklaring

En række hvis sætantal ejes af en strategi viser `1*`. Asterisken er 10 sp hævet skrift, og
det eneste sted dens betydning står, er i den dialog man får ved at trykke på cellen — altså
skal man gætte at der er noget at trykke på, for at få at vide hvorfor.

Cellen er desuden `locked`, så den ikke svarer som de andre celler. En skærmlæser får ingen af
delene: der er ingen `contentDescription` på cellen.

**Rettelse:** giv den låste celle en beskrivelse der siger hvorfor den er låst, og hvad
trykket gør. Det er samme rettelse som P24 gav stepperne — den billige halvdel af problemet.

## PL1. Skabelsen er det svageste på skærmen — ejerens valg

Listeskærmen har to opgaver: vælg et program, og lav et nyt. Den første er en solid blå
56 dp-knap (CONTINUE). Den anden er en **grå** FAB.

Det er ikke en forglemmelse: `TrainingProgramListScreen:616` dokumenterer at CONTINUE skal
være *"skærmens eneste solide primary (north star)"*, og `IronLogNeutralExtendedFab` findes
netop for at holde skabelses-knappen neutral.

Men den beslutning stammer fra log-skærmens logik, hvor "fortsæt din træning" er hele
formålet. På **denne** skærm er CONTINUE en genvej til noget LOG-fanen allerede er indgangen
til, mens "lav et nyt program" kun findes her.

**Ikke rettet.** At flytte emfase mellem to knapper er et designvalg, ikke en fejl (regel 16).
Ført på `needs-owner-decision.md`.

---

## To kandidater der ikke holdt

- **Kolonnejusteringen i byggerens gitter.** Kg-kolonnen så forskudt ud i forhold til sin
  overskrift. Målt med `ui-measure columns` over overskriftsbåndet og to datarækker:
  spredningen er **0,55 dp** på Sets, og 0,18 dp på Reps, Kg og RPE. Justeringen er korrekt;
  indtrykket kom af at Kg-værdierne er højrestillede og forskellige i længde.
- **FAB'en dækker en dagsrække.** Den gør den — midt i en scroll, hvilket er hvad en FAB gør.
  Listen reserverer `contentPadding = PaddingValues(bottom = 104.dp)` netop så det sidste
  element kan scrolles fri. Ingen fejl.

## Efterprøvet og fundet i orden

- **Tallene stemmer på tværs af skærmene:** listen siger "5 days · 29 exercises", byggeren
  viser 6+6+6+5+6 = 29 over fem dage.
- **P-07's beslutning holder:** "Last trained" udelades helt for programmer uden dato frem for
  at rendere en pladsholder på fem rækker i træk.
- **Knap-hierarkiet på listen** er entydigt: én fyldt primary (CONTINUE, 56 dp), seks
  sekundære (Activate, 48 dp), én neutral FAB. Ingen konkurrence.
- **Den aktive række** bæres af tre kanaler på én gang — sektionsoverskrift, venstre
  accentbjælke og knaptype — ikke af farve alene.
