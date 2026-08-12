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

**Lukket 2026-08-12 uden ændring — målt frem for afgjort på smag.**

Der er ingen defekt at rette. Den neutrale FAB måler **4,08:1** mod baggrunden i lyst tema og
**3,96:1** i mørkt, og dens hvide label **4,83:1** mod sin egen flade. Alle tre er over
kravene. Knappen er *stille*, ikke usynlig, og det er præcis hvad tredje tier er til for.

Mellemvejen blev også målt: tonal `primaryContainer` med `primary`-kant giver 1,03:1 for
fladen alene og 3,37:1 for kanten. Den ville altså bestå — men den er ikke mærkbart mere
fremtrædende end en solid mørkegrå flade med hvid tekst, og den ville bringe appens
handlingsfarve ind på en skærm hvis dokumenterede regel er at CONTINUE er den eneste solide
primary.

Så: fundet var et spørgsmål, ikke en fejl, og svaret er nej. At flytte emfasen ville være en
smagsændring uden en måling bag sig, imod en beslutning der hænger sammen.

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

---

# Runde 10 — biblioteket, øvelses-editoren, og en brugerrapport

2026-08-12. De to sidste skærme uden egen audit, plus et fund ejeren rapporterede undervejs.

| # | Fund | Alvor |
|---|---|---|
| PB5 | Byggerens "+"-knap er appens eneste FYLDTE cirkel, og skriger højere end at gemme | **Rapporteret af ejeren** |
| LB1 | Biblioteket kender to slags tomhed, men ikke den tredje | Brugbarhed |
| LB2 | Favoritstjernen har ingen beskrivelse — den eneste markør for en ægte tilstand | Tilgængelighed |

## PB5. "Den ser ret off ud i forhold til resten af applikationen"

Ejerens ord, og målingen giver dem ret på to måder.

**Formen var lånt.** Knappen var `Surface(color = primary, shape = CircleShape, 28.dp)`.
Hver anden `CircleShape` i appen er en **tilstands-indikator**: radio-prikken i begge
øvelses-pickere, analytics' legende-prik, sæt-togglens uafkrydsede ring. Cirkler betød
"tilstand". Denne ene var en cirkel der var en *handling* — og samtidig en mini-FAB-silhuet
placeret inde i en listerække, hvor FAB'er ellers svæver.

**Vægten var vendt om.** Solid `primary` er appens kraftigste fyld, brugt her på en gentaget
række-handling — fem gange på skærmen — mens skærmens egentlige commit-handling er en **grå**
neutral FAB. At tilføje én øvelse råbte højere end at gemme programmet.

**Rettelse:** appens egen sekundær-tier i ikonform, med `IronLogSecondaryButton`s allerede
målte opskrift (tonal `primaryContainer` @0,35 + `primary`-kant @0,7 + `onPrimaryContainer`),
`shapes.medium`, 32 dp i et uændret 48 dp-mål.

Et rent tonalt fyld uden kant blev prøvet først og **forkastet på måling**: containeren mod
rækkefladen giver **1,11:1** i lyst og **1,32:1** i mørkt tema — grænsen ville være usynlig.
LX18 ramte nøjagtig det på numpad-tasterne og svarede med det samme middel: kanten bærer
kanten.

### PB5b. Beskyttelsen sad på den forkerte side

Samme række havde `spacedBy(16.dp)` mellem "+" og "⋮" med en dokumenteret begrundelse:
slip-risiko mellem en ufarlig og en potentielt destruktiv knap. Men `IronLogRow` lægger selv
**4 dp** ind før chevronen — så den destruktive knap havde 16 dp fri på den ene side og 4 dp
på den anden, og den trange side vendte mod **chevronen**, som er den kontrol man trykker på
oftest for at folde en dag ud.

**Rettelse:** 8 dp på begge sider. Den destruktive kontrol får lige stor afstand hele vejen
rundt, den mest trykkede nabo får dobbelt så meget luft som før, og de tre læses som én
klynge frem for to grupper.

## LB1. Den tredje slags tomhed

Biblioteket skelner allerede mellem to — `75cd482` hedder ligefrem *"Tell the library which
kind of empty it is, and offer the way out"*:

- **filteret er tomt** → "No matching exercises" + *Clear filters*
- **biblioteket er tomt** → "No exercises yet" + *Create exercise*

Begge besvares ved at fortryde noget. Men **Favorites slået til uden nogensinde at have
favoritmarkeret** er ingen af delene: filteret virker, samlingen er bare ikke startet. Den
faldt i første kurv og fik "Clear filters", som kun fører løfteren tilbage hvor de kom fra,
uden at fortælle hvordan man laver en favorit — og stjernen bor i hver rækkes ⋮-menu, altså
netop det slags sted en første-gangs-tilstand skal sige højt.

**Rettelse:** "No favourites yet" + *"Open any exercise's ⋮ menu and choose Add Favorite."* +
udgangen *Show all exercises*. Verificeret på enheden.

## LB2. Stjernen der ikke siger noget

En favoritmarkeret øvelse kendes fra alle andre på præcis én ting: en 14 dp stjerne foran
navnet. Den var `contentDescription = null`. For en skærmlæser var en favorit og en
ikke-favorit altså identiske — og når Favorites-filteret er slået til, var der intet svar på
hvorfor netop de rækker blev tilbage. Samme klasse som P24: `null` er rigtigt for et
dekorativt ikon, og forkert for et der bærer tilstand.

---

## Fire kandidater der ikke holdt

Denne runde dræbte flere fund end den beholdt. Det er ikke spild — det er hvad "læs, tæl
ikke" koster og er værd.

1. **"Der er et Favorites-filter, men ingen favorit-markering på rækkerne."** Der er en
   stjerne; ingen af de synlige QUADS-øvelser var favoritter. Fundet krympede til LB2.
2. **"SAVE EXERCISE står i fuld primærfarve med begge påkrævede felter tomme."** Sandt, men
   bevidst: `saveExercise()` sætter `showValidationErrors`, skærmen ruller til toppen, og
   fejlen står ved feltet. Det følger appens dokumenterede filosofi fra byggerens FAB — hold
   knappen levende, forklar fejlen — frem for at deaktivere den.
3. **Kolonnejusteringen i byggerens gitter** — målt til 0,55 dp. Se runde 9.
4. **FAB'en dækker en dagsrække** — 104 dp er reserveret. Se runde 9.

---

# Runde 11 — det sidste åbne fund, og hvad det afslørede

Spørgsmålet var "er alt implementeret?". Svaret krævede en gennemgang af hvert
audit-dokument for fund markeret som ikke-rettede, ikke en hukommelsesbaseret ja.

Det fandt **ét** ægte åbent punkt — `ui-audit-2.md` **#7**, skrevet som *"Ikke implementeret.
Verificeret som et ægte problem"* og aldrig lukket. Det havde to halvdele:

| Halvdel | Status ved gennemgangen |
|---|---|
| `DateStripItem` klipper ved 1,3× | **Lukket** af LX17 (`dateStripCellSize()` ganger med `fontScale`) |
| Numpadens smalle kolonne: `DONE`/`NEXT`/trin-label uden `maxLines` eller autosize | **Stadig åben** |

## PB7. Numpadens højre kolonne

`weight(0.25f)` er cirka 74 dp brugbar bredde ved 360 dp. Kolonnen holder "DONE", "NEXT" og
en trin-label bygget som `"+$contextStep"` — altså "+1.25" ved et fint increment — i
`titleLarge` 22 sp fed, på en tast med **fast** højde. Det er nøjagtig den mekanik der klippede
"APPLY STRATEGY" (P35): en ombrydning gør ikke tasten højere, den koster den anden linje.

**Rettet** med samme opskrift, tredje gang: én linje, aldrig ombryd, krymp til 14 sp som gulv.
Verificeret på enheden ved 1,3× — "NEXT", "DONE", "+2" og "−2" står alle hele.

## PB6. Og verifikationen fandt noget værre lige ved siden af

For at se numpad'en ved 1,3× skulle en dag foldes ud, og dermed kom byggerens datagitter på
skærmen ved den skala for første gang:

- overskrifterne brækkede **midt i ordet** til "Set/s" og "Rep/s" — samme brud som
  `IndustrialStepper`s egen kommentar beskriver fra sin historie ("Rep / s", "Bac / kof / fs")
- og **"137.5" blev til "137." over "5"**

Det andet er ikke en afkortning. Et vægttal brudt over to linjer er et **andet tal**, og 137
er en fuldt plausibel vægt. På den skærm hvor programmets tal defineres.

Årsagen var fem flade dp-konstanter (`SetsColWidth` 30, `RepsColWidth` 30, `KgColWidth` 50,
`RpeColWidth` 34, `TrailingMenuWidth` 38) delt mellem overskriftsrækken og datarækkerne.
**Rettet** som LX17 rettede datostriben: gang med `fontScale`, med den oprindelige værdi som
gulv så en mindre skriftstørrelse aldrig smalner kolonnerne.

**Byttet er bevidst og er den rigtige vej rundt.** Ved 1,3× ellipsiserer øvelsesnavnene nu
("Bench Pr…"), fordi navnekolonnen har `weight(1f)` og afgiver pladsen. Et afkortet navn kan
udledes af rækkefølgen og resten af rækken; et afkortet tal kan ikke. Det er den samme
prioritering LX16 traf for muskelstriben — dataene taber aldrig til etiketten.

---

# Runde 12 — kommandokortet og programnavnet (ejer-rapporteret)

Ejeren: *"kortet hvor indstillingerne sættes … står meget rodet"* og *"måden hvorpå
programnavnet præsenteres virker lidt tilfældig"*. To rapporter om samme skærmregion, og de
viste sig at have samme rod: **noget der er skrevet fem gange driver fem steder.**

## PB8. Kortets fem rækker havde ingen fælles grammatik

Rækkerne var skrevet ud én ad gangen og var drevet fra hinanden på hver akse der ikke var
tvunget:

| Akse | Hvad der drev |
|---|---|
| **Struktur** | Fire rækker var `ikon + etiket (+ undertekst) + kontrol`. Periodiseringsrækken var `ikon + værdi + ikon + værdi + ikon` — to rækkers indhold på én linje, og **den eneste række uden etiket overhovedet** |
| **Underteksternes font** | "5 training + 3 rest" var `labelSmall` (JetBrains Mono); "All programs · saved immediately" var `bodySmall` (Inter). Ét slot, to skrifter, på nabo-rækker |
| **Højrekant** | Målt på telefonen: 34,9 / 44,0 / 50,2 / 39,3 / 60,7 dp fra kortkanten — **25,8 dp spredning** |

Værst var den manglende etiket: rækken viste "INT · Wk 2" og overlod til læseren at vide at
*dét* var periodiseringsindstillingen — på den række der bærer kortets mest konsekvensrige
kontrol.

**Rettelse:** én `SettingRow`, brugt fem gange. Etiket på alle fem, blokken skrevet helt ud
("Intensification" frem for "INT" — forkortelsen var tvunget af den gamle plads), og K13's
regel læst begge veje: **underteksten er en sætning om en indstilling → Inter; værdien er en
aflæsning → mono.**

Efter: **15,6 dp spredning.** Rækkerne 4 og 5 endte 21 dp fra hinanden før og er nu ens. Det
der er tilbage er ikke justering men **glyf-bæring**: ON-pillens tekst har 10 dp intern
polstring, og stepperens "+" centrerer en 20 dp glyf i et 48 dp trykmål. Containerne flugter;
at jage det sidste blæk ville koste et ægte 48 dp tommelmål for et optisk.

## PB9. Navnet blev tegnet på to måder, og den forkerte var den man ser

Feltet havde to præsentationer:

| Tilstand | Hvad man fik |
|---|---|
| **Opret** program | Kort med titlen "Program Name *" og et `IronLogTextField` med pladsholder |
| **Rediger** program | **Titelløst** kort om et råt `BasicTextField` i `headlineMedium` |

Redigering er den vej man går på næsten hvert besøg, og det var den uden etiket, uden
pladsholder, uden kant og uden markør før man rørte den: **en overskrift der tilfældigvis kunne
skrives i.** Præcis det ejeren kaldte "tilfældigt".

Det var også appens **eneste håndrullede tekstinput**. Runde 4 ledte efter rå
`OutlinedTextField` og fandt nul — dette er et `BasicTextField` og lå dermed lige uden for det
sweep. Fjerde gang en greps afgrænsning skjulte noget.

**Rettelse:** opret-tilstandens behandling i begge tilstande. Appen havde allerede det rigtige
mønster og forlod det.
