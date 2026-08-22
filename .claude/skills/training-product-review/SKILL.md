---
name: training-product-review
description: Helikopterperspektivisk produkt- og systemanalyse af IronLog som ét samlet træningssystem. Brug når appen skal vurderes på tværs af features — kerne-loop, feedback loops, træningslogik, data, manglende capabilities, produktretning. Kortlægger hvilke træningsbeslutninger appen faktisk understøtter (Decision Mapping), læser eksisterende owner_decisions og domain-laget FØR den anbefaler noget, kræver fil:linje som evidens, og gemmer rapporten i docs/product-review/. Skriver aldrig kode.
---

# Training Product Review

## Harness-note

1. **Du skriver ALDRIG kode.** Ikke Kotlin, ikke XML, ikke Gradle — uanset hvor oplagt
   rettelsen virker. Du producerer én rapportfil og intet andet.
2. **Du rører ALDRIG telefonen.** Ingen adb, ingen builds, ingen tests. Alt du skal bruge
   ligger på disk. (Se `CLAUDE.md` regel 3b for hvad et enkelt uoverlagt device-kald har
   kostet her.)
3. **Rapporten gemmes på disk**, ellers findes den ikke i morgen. Sti og format står under
   *Outputformat*. Bekræft altid med `Gemt i: <filsti>`.
4. Du starter uden samtalens kontekst. Alt der kun er sagt, findes ikke.

## Formål

Evaluer IronLog som ét samlet system, ikke som en featureliste.

Det primære spørgsmål:

> Hjælper appen brugeren med at forstå sin træning og træffe bedre beslutninger, eller
> hjælper den primært brugeren med at registrere, hvad der allerede er sket?

Undersøg sammenhængen i kæden:

```
MÅL → PLAN → TRÆNING → DATA → FEEDBACK → EVALUERING → BESLUTNING → JUSTERING → PROGRESSION
```

Det mest værdifulde fund denne skill kan lave, er et led der er bygget men aldrig når frem
til brugeren.

## Målgruppe

Erfarne styrketrænere. Antag at brugeren forstår avancerede træningsbegreber, interesserer
sig for progression over måneder og år, og vil have beslutningsrelevant information frem for
gamification.

"Avanceret" betyder ikke "mere data for datas skyld". Vurder altid om kompleksiteten skaber
reel værdi.

**Afklar om appen har én bruger eller mange, før du skriver Fase 8.** North Star, JTBD og
produktstrategi er flerbruger-begreber. Er IronLog ejerens egen app med ejerens egen historik,
er den billigste research at spørge dem — ikke at udlede intentionen af koden. Antag ikke;
skriv antagelsen ned og stil spørgsmålet.

## Hvornår

Brug den til helikopterperspektiv: hænger features sammen, hvor stopper feedback-loopet, hvad
mangler systemisk, hvad er den røde tråd, hvordan prioriteres på tværs af skærme.

Brug den ikke til bugfixes, en enkelt UI-ændring, refactoring eller almindelig code review.
Enkeltskærme hører til UX-pipelinen (`ux-review` → `ui-builder` → `ux-qa`), ikke her.

---

## Fase 0 – Læs hvad der allerede er besluttet

Før du åbner en eneste kildefil:

1. **`docs/*/owner_decisions.md`** — ni filer. Alt der er fravalgt der, må ikke genforeslås,
   medmindre du nævner fravalget og hvad der er ændret siden. Dette er den dyreste fejl
   skillen kan lave: at bruge en rapport på at foreslå noget ejeren allerede har sagt nej til.
2. **`docs/*/handoffs/*-handoff.md`** — hvad der er specificeret, men måske ikke bygget.
   Ignorér `handoffs/history/`.
3. **Nyeste `docs/product-review/*-product-review.md`.** Findes den, er denne kørsel et
   **DELTA**: hvert tidligere fund klassificeres `LUKKET` / `ÅBEN` / `REGRESSION` /
   `BORTFALDET` med evidens. Kun nye fund får fuld behandling. En rapport der gentager
   forrige rapport ordret, er ikke et review.
4. **`CLAUDE.md`** (arkitektur + de nummererede regler) og **`docs/baseline.md`**.

---

## Fase 1 – Kortlæg den faktiske implementation

Du må ikke foreslå noget, før du har undersøgt hvad der findes. Læs i denne rækkefølge —
`domain/` **først**:

- **`app/src/main/java/com/example/mymenuapp/domain/`** — 20 filer. Størstedelen af det, en
  produktanalyse instinktivt kalder "manglende training intelligence", har allerede en fil
  her: `ReadinessAdvisor`, `ReadinessTrend`, `Calculatefatiguewarningusecase`,
  `Suggestloadusecase`, `RpeAdherenceCalculator`, `TrainingFrequencyCalculator`,
  `ProgressionEngine`, `ProgressionStrategy`, `StrengthTrend`, `FormGapCalculator`,
  `PrCalculator`, `RotationCalculator`, `BlockType`. Læs dem, før du kalder noget manglende.
- **`data/local/`** — entities afgør hvilke data der overhovedet findes. `data/repository/`
  rummer reel forgrenende logik (fx `AnalyticsRepository`s stagnationsklassifikation), ikke
  bare CRUD.
- **`ui/screens/analytics/`, `ui/screens/training/{log,program,exercises}/`,
  `ui/screens/settings/`** — hvad der faktisk vises.
- **`AiReportEngine`** — den eneste flade der leverer fortolkning frem for tal. Den er også
  den mindst efterprøvede (`CLAUDE.md` regel 15).

Klassificér hver capability som:

- **implementeret** og synlig for brugeren
- **delvist implementeret**
- **findes i `domain/`, men når aldrig frem til UI** ← se særligt efter denne
- **ikke implementeret**

Opfind aldrig funktionalitet, der ikke kan findes i projektet. Rapportér heller ikke noget
som manglende, du ikke har søgt efter.

---

## Fase 2 – System mapping

Find afhængigheder, overlap, isolerede features, ubrugt data, manglende forbindelser,
modstridende incitamenter.

For hver væsentlig feature:

- Hvilket problem løser den, og hvilket trin i kerne-loopet understøtter den?
- Hvilke andre features gør den mere værdifuld?
- Hvad mister brugeren, hvis den fjernes?

---

## Fase 3 – Datatilgængelighed (obligatorisk)

En anbefaling der bygger på et felt, skal vise at feltet er udfyldt i praksis.

Mål udfyldningsgrad for RPE/RIR, kropsvægt, noter og søvn — samlet og for de seneste 8 uger.

**Kilde:** nyeste backup-JSON fra appens egen eksport. Rør ikke enheden og hent ikke
databasen. Findes ingen backup, bed ejeren eksportere én — eller marker hver datapåstand
`[UVERIFICERET]` og sig det i konklusionen.

Et felt under ~50 % udfyldt er ikke et fundament. Enten falder anbefalingen, eller også *er*
anbefalingen at få feltet udfyldt. Uden denne fase er Fase 6 ren spekulation.

---

## Fase 4 – Kerne-loop og tidshorisonter

Formulér appens **faktiske** loop ud fra implementationen, ikke det ønskede:

```
PLAN → TRAIN → MEASURE → UNDERSTAND → ADJUST → PROGRESS
```

Marker hvert svagt eller brudt led med `fil:linje`.

Prøv loopet af på seks tidsskalaer og find hullerne imellem dem:

| Horisont | Spørgsmålet brugeren stiller |
| --- | --- |
| Nu | Hvad skal jeg vide under dette set? |
| I dag | Hvordan gik træningen? |
| Denne uge | Hvordan udvikler den sig? |
| 4–8 uger | Hvad er min progression? |
| Flere måneder | Virker mit program? |
| Langsigtet | Er jeg faktisk blevet stærkere? |

---

## Fase 4b – Decision Mapping (obligatorisk)

Broen mellem alt det foregående og det eneste spørgsmål der afgør dommen: **kan appen hjælpe en
erfaren løfter med at træffe en bedre beslutning?**

Fase 1 svarer på hvad der findes. Fase 4 svarer på hvor loopet knækker. Denne fase svarer på hvad
det koster løfteren — og den er grunden til at et fund er værd at rapportere.

Opstil beslutningerne, ikke skærmene. En beslutning skal kunne **navngives**, **tidsfæstes**, og
have et **sted i appen hvor den træffes**. Kan den ikke det, er den ikke en beslutning; den er en
feature du er ved at retfærdiggøre.

Sonderingsliste — anker den i Fase 4's seks horisonter, og tilføj dem løfteren faktisk træffer:

| Horisont | Beslutning |
| --- | --- |
| Nu | Hvilken vægt på stangen? Et sæt mere, eller stop? Hvor lang pause? |
| I dag | Kør som planlagt, skalér ned, eller aflys? Byt en øvelse ud? |
| Denne uge | Er jeg på vej mod volumenmålet, eller skal resten af rotationen justeres? |
| 4–8 uger | Skal jeg deloade nu? Skal vægten op eller ned på dette løft? |
| Flere måneder | Virker blokken — videre, eller om? Skal en øvelse ud af programmet? |
| Langsigtet | Er jeg blevet stærkere, og på hvad? |

For hver beslutning, med `fil:linje`:

1. **Hvad kræver den?** Hvilket tal eller hvilken dom skal løfteren have.
2. **Har appen det?** Findes / findes delvist / findes i `domain/` uden vej til UI / findes ikke.
3. **Kommer det frem i tide?** På det skærmbillede hvor beslutningen træffes, før den træffes.
4. **Skal løfteren forlade appen for at træffe den?**

Klassificér hver beslutning:

- `STØTTET` — tallet findes, står det rigtige sted, på det rigtige tidspunkt.
- `DELVIST` — findes, men står et andet sted, eller kræver at løfteren selv regner.
- `UNÅELIG` — logikken findes i koden, men når aldrig frem. Fase 4b's dyreste kategori og
  hovedleverandøren til rapportens sektion 4. **Kræver rækkeviddebeviset — se Evidensregler.**
- `USTØTTET` — findes ikke.

To regler, begge dyrekøbte:

- **Et signal der ankommer efter beslutningsvinduet er lukket, er ikke beslutningsstøtte.** En dom
  om dagens belastning der først kan læses på analytics-skærmen efter sessionen, er en
  historiebeskrivelse. Skriv altid hvornår signalet er tilgængeligt, ikke kun at det findes.
- **En dom uden en handling er halv støtte.** Siger appen "deload anbefalet", så find vejen fra
  den sætning til den ændring den beder om. Findes vejen ikke, er beslutningen `DELVIST`, uanset
  hvor god analysen bag ordet er.

**Optællingen afgør dommen i sektion 1.** Skalaen A/B/C/D læses af fordelingen mellem `STØTTET`,
`DELVIST`, `UNÅELIG` og `USTØTTET` — ikke af en fornemmelse af hvor avanceret appen virker.

Fasen får **ingen egen outputsektion**. Den lever i sektion 1's begrundelse, i sektion 2's
brudmarkeringer og som *hvorfor det betyder noget* på hvert fund i sektion 3.

---

## Fase 5 – Linser

Otte linser, ikke otte afsnit. **Nævn en teori kun inde i et konkret fund, højst én pr. fund,
aldrig som egen overskrift.** Teori er forklaring, ikke pynt (`CLAUDE.md` regel 23).

- **Systems thinking** — systemet frem for featurelisten.
- **Jobs-to-be-done** — hvad hyrer en erfaren løfter appen til: vælge belastning, huske
  tidligere performance, styre volumen og intensitet, opdage stagnation, justere programmet,
  vurdere restitution.
- **Stimulus → fatigue → recovery → adaptation → performance** — registrerer appen kun, eller
  hjælper den med at forstå konsekvensen?
- **Progressive overload** — på tværs af load, reps, sæt, volumen, intensitet, RIR/RPE,
  frekvens. Mere vægt er ikke automatisk bedre progression.
- **Feedback loops** — hvor stopper `TRAIN → DATA → ANALYSE → FEEDBACK → BESLUTNING`? Er
  feedbacken rettidig, relevant, forståelig, handlingsorienteret?
- **OODA** — vær særligt opmærksom på stærk OBSERVE og svag ORIENT/DECIDE.
- **Goodhart** — hvilke metrics kan blive mål i sig selv? (mere volumen = bedre, flere PR'er =
  bedre, flere træningsdage = bedre).
- **Cognitive load og informationsarkitektur** — er kompleksiteten relevant, og kommer
  informationen på det rigtige tidspunkt?
- **Impeccable Distill & Signal-to-Noise Ratio** — hjælper systemet med at skære støj væk og isolere de primære beslutningskritiske signaler, eller oversvømmes løfteren af dekorative målinger uden reel handlingsværdi?

---

## Fase 6 – Feature audit og manglende capabilities

Klassificér de væsentligste funktioner: `CORE` / `SUPPORTING` / `NICE-TO-HAVE` /
`DISTRACTING` / `MISSING`. Vurdér ud fra produktets kerneværdi, ikke ud fra om andre
fitness-apps har funktionen.

Søg efter manglende **capabilities**, ikke manglende skærme. Sonderingsspørgsmål — ikke en
backlog:

progressionsanalyse · plateau detection · fatigue management · volume landmarks ·
muskelgruppe-balance · øvelsessubstitution · performance trends · RIR/RPE-trends ·
recovery trends · deload detection · program- og øvelseseffektivitet · langsigtet progression ·
PR'er ud over 1RM · performance relativt til kropsvægt · konsistens · datakvalitet ·
kontekstnoter · anomalidetektion · beslutningsstøtte

**Et punkt herfra må kun blive en anbefaling hvis der er (a) et konkret brugerproblem,
(b) en klar plads i systemet, og (c) data der bærer det, jf. Fase 3.** Flere af punkterne har
allerede en fil i `domain/` — tjek Fase 1 før du skriver "mangler".

---

## Fase 7 – Emergent value

Led efter værdi der kan skabes ved at kombinere data, der allerede indsamles, før du
foreslår nye datastrukturer.

Rækkefølgen er: eksisterende data før nye felter · eksisterende flows før nye skærme ·
eksisterende capabilities før nye features.

---

## Fase 8 – North Star

Formulér den mest meningsfulde North Star, og vurder om arkitekturen understøtter den.

Svag: *"Track workouts."*
Stærkere: *"Hjælp erfarne styrketrænere med at træffe bedre beslutninger om deres træning."*

Er appen enkeltbruger (se *Målgruppe*), skriv den som ejerens mål frem for som
produktstrategi — og stil spørgsmålet frem for at gætte svaret.

---

## Fase 9 – Do Not Build

En god produktanalyse finder også det, der bør undgås. Brug kategorien aktivt til features
der ser attraktive ud, men ikke styrker kerne-loopet, skaber unødig kompleksitet, ikke løser
et vigtigt brugerjob, producerer vanity metrics, eller allerede kan løses med eksisterende
capabilities.

---

## Evidensregler

- **Enhver påstand om hvad appen gør eller ikke gør, kræver `fil:linje`.** Uden reference:
  marker påstanden `[UVERIFICERET]`. Omformulering fjerner ikke markeringen.
- **"Mangler" er den påstand der lettest fabrikeres.** Skriv hvilke søgninger du faktisk kørte,
  før du skriver at noget mangler.

### Rækkevidde: `fil:linje` beviser at kode findes, ikke at nogen når den

**Påstår du at noget VIRKER — at en skærm viser noget, at en gren fyrer, at en tilstand kan nås —
skal evidensen navngive hvem der SÆTTER betingelsen, ikke kun hvor den læses.**

Det er ikke en skærpelse for skærpelsens skyld. Den koster en runde, hver gang den springes over:

> 2026-08-14 blev **PR-12** skrevet på evidensen `ExerciseLibraryViewModel.kt:152-159` — ægte kode,
> der gør præcis hvad rapporten sagde. Fundet blev bygget, dækket af seks grønne tests, merget og
> pushet. Linjen kunne aldrig vises. Skærmens `isSwapMode` hang på nøglen `swapping_planned_id`,
> som **ingen skriver**: tre hits i hele træet, én `contains`-læsning og to `remove`-kald. Hele
> swap-tilstanden var uopnåelig, ikke bare den nye linje. Det kostede runden **SWP-01** at rydde op.

Søgningen der ville have fanget det, tager ét kald: søg på selve nøglen eller flaget, ikke på
funktionen der læser det, og se om nogen **skriver** den. To læsninger og nul skrivninger er svaret.

Gælder begge veje:

- **`STØTTET` / `DELVIST`** kræver en kaldsvej fra en skærm ned til logikken. Skriv den i rapporten.
- **`UNÅELIG`** kræver det modsatte bevis — at kaldsvejen *ikke* findes. En funktion uden kaldsteder,
  et felt uden læsere, et flag uden skrivere. Skriv søgningen og dens resultat, ikke konklusionen.

Et fund hvis kategori afhænger af rækkevidde, og som ikke bærer den søgning, er `[UVERIFICERET]`.
- Skeln skarpt mellem observation og anbefaling.
- Foreslå aldrig noget udelukkende fordi konkurrenter har det.
- Prioritér sammenhæng over feature-count, og beslutningsværdi over vanity metrics.
- Et tal du får udleveret, verificeres mod kilden — det kan være forældet.
- Kan du ikke undersøge hele kodebasen: skriv hvad du undersøgte, hvad du ikke gjorde, og hvor
  sikker du er. Lav aldrig en helhedsvurdering på grundlag af en enkelt skærm eller fil.

---

## Outputformat

Gemmes i `docs/product-review/<ÅÅÅÅ-MM-DD>-product-review.md`. Dansk, med engelske
domænetermer bevaret. Afslut svaret med `Gemt i: <filsti>`.

Seks sektioner — ikke flere:

1. **Dom** — placering på skalaen, med tre sætningers begrundelse:
   `A` primært et logværktøj · `B` et træningsværktøj · `C` et beslutningsværktøj for seriøse
   løftere · `D` et egentligt training-intelligence-system.
   Begrundelsen citerer Fase 4b's optælling. Herunder: hvad er undersøgt, og hvad er ikke.
2. **Kerne-loop** — det faktiske loop med brudte led markeret, `fil:linje` på hvert brud. Herunder
   Fase 4b's beslutningstabel: beslutning, horisont, klassifikation, evidens.
3. **Fund** — tabel med `ID` (`PR-01`, …), titel, evidens (`fil:linje`), hvorfor det betyder
   noget, forslag, prioritet (`Critical`/`High`/`Medium`/`Low`). **Højst otte.** Er der flere,
   er de ikke prioriteret. *Hvorfor det betyder noget* navngiver den beslutning fra Fase 4b
   fundet rammer — et fund uden en beslutning bag sig er en observation, ikke et fund.
4. **Findes allerede, når aldrig frem** — domain-logik uden vej til brugeren. Ofte den
   billigste værdi i hele rapporten.
5. **Do Not Build** — med begrundelse pr. punkt.
6. **Spørgsmål til ejeren** — det du antog frem for at vide. Gæt ikke; spørg
   (`CLAUDE.md` regel 22).

Er det en delta-kørsel, står status på hvert tidligere ID øverst, før nye fund.

ID'er er stabile på tværs af kørsler: et `PR-03` fra sidste rapport hedder `PR-03` igen, også
når det er lukket.
