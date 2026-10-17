# Owner decisions

Valg truffet af `ui-builder` som ikke entydigt fulgte af handoffen. Alle kræver ejer-review.

---

## [2026-08-14] STÅENDE REGEL — Coach's Corner er ren information

**Ejerens ord:** *"Coach corner er kun til info... Der skal ikke være noget trykbart."*

Kortet viser en dom og tre KPI-fliser. **Det må ikke få trykmål af nogen art** — ikke på
overskriften, ikke på fliserne, ikke som en skjult klikflade på kortet.

**Hvorfor dette står her og ikke kun i produktreviewet:** fundet PR-05 foreslog at gøre
"REGRESSING — deload recommended" til et trykmål der åbnede periodiseringsarket, med argumentet
at en dom uden en handling er halv støtte. Argumentet er ikke forkert — men det svarer ikke på om
DENNE flade skal bære handlingen, og det gør ejeren. Regel 16.

**Konsekvensen, accepteret:** vejen fra dommen til en deload er fortsat manuel — Programs → det
aktive program → periodiseringsarket → DELOAD → gem. Seks trin, tre skærme. Indtræffer det at en
deload bliver anbefalet og ikke taget, er det denne beslutning der skal genbesøges, ikke en fejl.

**Ikke omfattet:** post-session-arkets `Advance`-dialog
(`WorkoutSessionComponents.kt`), som allerede skifter blok og allerede bekræfter. Den er en anden
skærm og er ikke dækket af denne regel — se `docs/product-review/`s PR-05 for status.

---

## [2026-08-14] STÅENDE REGEL — ét løfts regression må ikke udløse en programbred deload

**Spurgt:** må `REGRESSING — deload recommended`, som er en dom om ÉN øvelse
(`AnalyticsViewModel` kalder `detectStagnation(exerciseId = …)`), åbne en handling der ændrer
blokken for hele programmet?

**Ejerens svar: NEJ.**

<!-- PR-07-planen står under denne post. Ryk den ikke op over PR-05, rækkefølgen er kronologisk. -->

**Hvad det afgør:** PR-05 er lukket som formuleret. Ingen flade — hverken Coach's Corner,
post-session-arket eller noget tredje — må tage springet fra én øvelses dom til en programbred
blokændring. Skalaerne passer ikke, og `volumeMultiplier` sidder på program-templaten, så der
findes ingen øvelses-scoped deload at tilbyde i stedet.

**Hvad det ikke afgør:** en dom på PROGRAM-niveau ville være et andet signal. Skulle PR-04's
aggregat ("N løft er REGRESSING i vinduet") nogensinde blive bygget, er deload-genvejen et
legitimt spørgsmål igen — men først da, og som et nyt spørgsmål.

### Følgen for ordlyden — **BESVARET 2026-08-14, se posten nederst i filen**

`ReadinessAdvisor.kt:164` siger "deload recommended" ud fra ét løft. Med denne beslutning
anbefaler den sætning en handling på en skala ejeren netop har sagt at signalet ikke rækker til.
Enten er ordlyden for bred — en øvelses-scoped formulering ville være "back this lift off" — eller
også er den fin, fordi en erfaren løfter selv oversætter. Det ændrer hvad appen fortæller brugeren,
og det er ejerens.

**Stillet og besvaret 2026-08-14:** ordlyden ER for bred. Ejeren har fastsat en stående regel —
konstatér stagnation på øvelsesniveau, anbefal ikke deload. Se `STÅENDE REGEL — dommen konstaterer,
den foreskriver ikke` nederst i denne fil. Denne sektions "ikke stillet" gælder ikke længere.

---

## [2026-08-14] PR-07 — GODKENDT PLAN: kropsvægt + relativ styrke, med interpolation

Skrevet FØR implementeringen, fordi planen ellers kun findes i en samtale. Status: godkendt af
ejeren, ikke bygget endnu.

**Ejerens valg:**

| Spørgsmål | Svar |
| --- | --- |
| Er kropsvægtsdataene ægte? | **Ja** |
| Grafform | **Dobbelt akse** — kg til venstre, × til højre |
| Må huller udfyldes? | **Ja, interpolation.** Ejeren indtaster ikke vægt ved hver træning |

**Tre grænser for interpolationen, som er det der gør den forenelig med appens doktrin.** Appen
nægter ellers konsekvent at opfinde datapunkter: `PrEvent.bodyweightMultiple` returnerer `null`
frem for 1,0 fordi et kort der printede 1,0× ville opfinde to års data, `FormGapCalculator`
undlader at plotte uden baseline fordi "an absent point is honest", og hele R7 handlede om at den
stiplede linje skal være et MÅLT single. Interpolation er ikke det samme som en default — den er
et afgrænset estimat mellem to målinger — men kun hvis:

1. **Kun mellem to vejninger. Aldrig ekstrapolation efter den sidste.** Efter sidste vejning er
   der ingen øvre grænse for drift, og kurven stopper.
2. **Loft på hullet: 21 dage.** Ejerens tal at ændre. Længere spring tegnes ikke.
3. **Målt og udfyldt skal kunne skelnes** — vejninger som prikker, interpolation som linje. Uden
   det påstår grafen 355 vejninger hvor der måske var tolv. Samme skel som Strength-kortet
   allerede bruger mellem scatter og trend.

**Grænsen interpolationen IKKE må krydse:** `bodyweightMultiple` på PR-rækken
(`AnalyticsScreen.kt:2406`) bruger fortsat kun samme dags MÅLTE vægt. Et enkeltstående tal som
"0,71× BW" må ikke hvile på et udfyldt punkt. Kun trenden interpolerer.

**Plan, fem trin:**

1. `getBodyweightInRange(start, end)` i `AnalyticsDao` + mapper i `AnalyticsRepository`.
   **Ikke** ved at udvide `getSessionReadinessInRange` — dens WHERE kræver at mindst ét
   wellness-felt er udfyldt, så at folde kropsvægt ind ville ændre hvilke sessioner
   readiness-grafen plotter.
2. `RelativeStrengthCalculator.compute(points, weighIns, startDate, periodWeeks, today,
   maxGapDays = 21)` → målte vejninger, interpoleret kropsvægt, og e1RM/BW. Samme x-rum som de
   tre andre grafer. Ren funktion med `today` som parameter, samme grund som
   `OneRmTrendCalculator` (regel 12).
3. Nyt kort på **Exercise**-fanen under Strength — relativ styrke kræver et løft og hører ikke
   på Body.
4. Tests: interpolation mellem to punkter, ingen ekstrapolation, hul over loftet, session uden
   vægt inden for gyldigt spænd, årsaggregering, x-akse-paritet med Strength. Goldens i begge
   temaer. Kontrast målt.
5. Urørt: `PrCalculator`, `bodyweightMultiple`, readiness-grafen.

**Kendt forbehold, skrevet ned før nogen ser grafen:** kropsvægtsserien opfører sig ikke som
vejninger — 116 skift i træk samme vej, middelændring 0,19 kg, 60 uændrede. Ejeren bekræfter at
dataene er ægte. 1-årsvisningen tegner den glatte kurve og ser derfor mere autoritativ ud end
sparsomme indtastninger ville. Måletallene står i `docs/product-review/2026-08-14-product-review.md`.

---

## [2026-08-12] - Ejerbeslutning for skærm: `analytics` (#A1)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md`
- **Konflikt/Tvetydighed:** Handoffen kræver at begge Form Gap-niveauer bliver læsbare, og foreslår at skelne dem "på tekst eller vægt i stedet" for på alpha. Den siger ikke hvordan. Rettes farven uden at der kommer et andet skel, har de to niveauer samme kulør.
- **Autonom Beslutning:** Begge niveauer bruger nu samme warning-kulør (`onTint`). Intet nyt skel er indført.
- **Fravalgte alternativer:**
  - Fed skrift ved HIGH: `KpiTile` sætter allerede `FontWeight.Bold` på alle værdier, så der er ingen vægt tilbage at bruge.
  - En tredje kulør til NOTABLE: ny farve mellem to eksisterende, præcis den drift `SignalRole` blev indført for at stoppe.
  - Suffiks på tallet ved HIGH: tilføjer tekst i en tile der har tre linjer i forvejen, imod CLAUDE.md regel 26.
- **Begrundelse:** De to niveauer er allerede skelnet tre steder: af selve tallet, af Form Gap-grafens 3 %- og 7 %-linjer umiddelbart nedenunder, og af verdict-stripen der først slår om til "HIGH FATIGUE (>7%) — recover" ved den øvre grænse. Et fjerde skel udelukkende i kulør var det der var ulæseligt.
- **Konsekvens:** En løfter der kigger på tilen ALENE, uden grafen og uden stripen, kan ikke længere se på farven om gappet er 4 % eller 9 %. Tallet står der.
- **Status:** `[LUKKET 2026-08-17 — lad det stå]`, se ejer-gennemsynet nederst i filen.
- **BEGRUNDELSEN ER DELVIST OVERHALET 2026-08-14 af #FGC-01.** Den hviler på tre skel, og
  det midterste — Form Gap-grafens 3 %- og 7 %-linjer — findes ikke mere. Grafen er fjernet.
  Tilbage står to: selve tallet og verdict-stripen. **Beslutningen står ved magt** (begge
  niveauer deler stadig `onTint`, og ingen af de tre fravalgte alternativer er blevet mere
  attraktive), men argumentet er svagere end da det blev skrevet. Rejses tile-farven igen i en
  senere audit, er det denne linje der skal læses først — ikke Begrundelse ovenfor.

---

## [2026-08-12] - Ejerbeslutning for skærm: `analytics` (#A2)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md`
- **Konflikt/Tvetydighed:** Handoffen kræver at tilen bærer sin enhed, "i labelen eller i sub-labelen", og siger eksplicit at ordlyden er ejerens valg.
- **Autonom Beslutning:** Labelen er "Tonnage ▲ / ▼ / Δ".
- **Fravalgte alternativer:** "Vol (t)", "Tonnage/uge", enheden i sub-labelen. Den første er kryptisk, den anden for lang til en 104dp tile, den tredje adskiller enheden fra metrikkens navn.
- **Begrundelse:** "Tonnage" er det ord Volume-kortet allerede bruger om samme størrelse ("Weekly tonnage"), så de to steder på skærmen taler nu samme sprog. Det er også det eneste ord der ikke kan forveksles med "Hard sets".
- **Konsekvens:** Ordet "Vol" forsvinder fra Coach's Corner. Er "Vol" ejerens foretrukne term, er det ét ord at ændre.
- **Status:** `[LUKKET 2026-08-17 — ratificeret ved brug]` (se oprydningsnoten nederst)

---

## [2026-08-12] - Ejerbeslutning for skærm: `analytics` (#A4)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md`
- **Konflikt/Tvetydighed:** Implementeringsstandarden i `ui-builder` foreskriver string resources til UI-tekst. De fire oversatte strenge er skrevet inline, som resten af skærmen.
- **Autonom Beslutning:** Beholdt inline. Kun sproget er ændret.
- **Fravalgte alternativer:** Flytte de fire til `strings.xml`.
- **Begrundelse:** Hele `AnalyticsScreen.kt` bygger sine strenge inline. At flytte én composables semantik ud ville efterlade to konventioner i samme fil, og handoffen beder om en oversættelse, ikke om en omlægning. Minimal ændring vejer tungere end perfekt refaktorering.
- **Konsekvens:** Skærmen er stadig ikke lokaliserbar. Det var den heller ikke før.
- **Status:** `[LUKKET 2026-08-17 — teknisk, ingen UX-konsekvens]` (se oprydningsnoten nederst)

---

## [2026-08-12] - Ejerbeslutning for skærm: `analytics` (#A13)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md`
- **Konflikt/Tvetydighed:** Handoffen beder om at KPI-rækkens ujævne bund rettes sammen med A2. Alle tre mulige rettelser koster noget.
- **Autonom Beslutning:** Ikke rettet. Status `SKIPPED` med begrundelse i `docs/implementation_log.md`.
- **Fravalgte alternativer:** Forkorte "latest · vs baseline" (taber det faktum der adskiller tilen fra sine naboer), forlænge de to andre (tilføjer tekst for at rette et layout), reservere højde (ændrer intet visuelt).
- **Begrundelse:** Skævheden koster mindre end nogen af rettelserne. En builder der afviser et ID skal sige det højt frem for at implementere det dårligste af tre valg.
- **Konsekvens:** Rækken er fortsat ujævn i bunden.
- **Status:** `[LUKKET 2026-08-17 — ratificeret ved brug]` (se oprydningsnoten nederst)

---

## [2026-08-12] - Ejerbeslutninger truffet AF ejeren: `analytics` (#A3, #A10, #A11, #A12)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md`
- **Ikke auto-besluttet.** De fire blev forelagt med anbefaling og besvaret direkte. Skrevet ned her fordi en beslutning der kun er sagt, ikke findes for den næste agent.

| ID | Ejerens valg | Fravalgt |
| --- | --- | --- |
| A3 | Kun PR-rækker, drill-down uden at forlade skærmen | Sessionsrækker til loggen; helt at lukke A3 |
| A10 | Form Gap-kortet folder sammen ved flad nul, graf på tryk — **SUPERSEDED 2026-08-14 af FGC-01, se posten nederst** | Lade kortet stå i fuld højde; skjule det helt |
| A11 | Recent PRs viser gældende rekord pr. løft | Alle PR-hændelser i perioden |
| A12 | Ugenumrene ud af topbjælken, datoerne bliver | Snære vinduet til hele ISO-uger; lade det stå |

- **A6 og A7** blev anbefalet lukket uden ændring, og ejeren gjorde ikke indsigelse. Begrundelserne står i `docs/analytics/implementation_log.md`.
- **Konsekvens:** Ingen af de fire er auto-besluttet, så ejer-review af DEM er allerede sket. Det gælder ikke posterne herunder.

---

## [2026-08-12] - Ejerbeslutning for skærm: `analytics` (rollegrænse)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md`
- **Konflikt/Tvetydighed:** CLAUDE.md's UX-pipeline siger at builder ikke må se `docs/screenshots/`; `ux-review`-skillen tillader screenshots som read-only kontekst. Vigtigere: audit og implementering er kørt i **samme session**, så den visuelle kontekst fra auditten var allerede til stede da koden blev skrevet.
- **Autonom Beslutning:** Implementeret udelukkende ud fra handoffens tekst og fra kode læst fra disk. Ingen af ændringerne bygger på en detalje der kun findes på et billede.
- **Fravalgte alternativer:** At påstå at grænsen blev overholdt. Den er strukturelt brudt når begge roller kører i én session, og det skal stå skrevet frem for at blive antaget.
- **Begrundelse:** CLAUDE.md: "A builder report citing visual detail absent from the handoff means the rule was broken." Alternativet — en separat builder-session uden auditten i kontekst — er den rigtige struktur, hvis ejeren vil have grænsen håndhævet reelt.
- **Konsekvens:** QA bør læse diff'en mod handoffen og ikke tage denne note som garanti.
- **Status:** `[LUKKET 2026-08-17 — procesnote, ikke en produktbeslutning]` (se oprydningsnoten nederst)

---

## [2026-08-13] - Ejerbeslutninger truffet AF ejeren: `analytics` (#R5, #R3)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v3)
- **Ikke auto-besluttet.** Begge blev forelagt med anbefaling og besvaret direkte.

| ID | Ejerens valg | Fravalgt |
| --- | --- | --- |
| R5 | Vej 1 — PR-linjen følger kurven når kurven er højere | Vej 2 (teksten forklarer sammenligningen); vej 3 (skjul linjen) |
| R3 | e1RM i sessionsstriben er IKKE et kritisk tal; 5,17:1 / 4,73:1 accepteres | At hæve tokenet til 7:1-niveau |

- **Rettelse til specen, fremlagt før valget:** Handoff v3's vej 3 var skrevet som "ingen PR-linje
  når intet sæt er inden for loftet". Den løser ikke tilfældet den var skrevet til — Hip Abduction
  HAR et sæt inden for loftet (11 reps, 123,8), så linjen ville stadig blive tegnet og modsigelsen
  stå. Vej 3 dækker kun R6's null-tilfælde, som allerede har en fallback. Valget stod derfor reelt
  mellem vej 1 og vej 2, og det blev sagt højt før ejeren svarede.
- **Konsekvens af vej 1, accepteret:** For et løft der trænes over tolv reps viser Strength-kortet
  og Recent PRs to forskellige tal for "PR". Hip Abduction går fra "19.8 kg from PR · 123.8 kg" til
  "At PR · 135.1 kg". Hvert tal er rigtigt inden for sit eget kort; de mødes ikke længere i én
  sætning, hvilket var den egentlige fejl.
- **Konsekvens af R3:** Lukket som "målt, inden for WCAG, bevidst ikke hævet". Begrundelsen er
  domænemæssig og skal kunne genfindes: analytics læses mellem pas, ikke midt i et sæt — det er
  logskærmen der bærer tal under genskin. Ændrer den brug sig, ændrer svaret sig med.

---

## [2026-08-13] - Ejerinstruks midt i runde 4: `analytics` (#R7)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v5)
- **Ikke auto-besluttet.** Ejeren gav instruksen uopfordret, mens R6's billeder blev hentet, og
  besvarede selv det ene tvivlsspørgsmål den rejste.

**Instruksen, i to led:**

1. Den stiplede linje på Strength-kortet skal ALTID angive et **1RM-max**, aldrig et estimat.
2. Er der ikke taget et 1RM på løftet, skal der **ingen stiplet linje være**.

- **Hvad linjen henter i dag:** `getActualPR` har tre grene — (1) tungeste målte single, `reps == 1`,
  som er det eneste ægte 1RM; (2) bedste *estimerede* 1RM over 2..12 reps; (3) `null`. Oven på det
  lagde R5 `effectivePR = max(actualPR, kurvens maksimum)`, hvor kurvens maksimum selv er et e1RM.
  Linjen kan altså i dag tegnes af to forskellige estimater og har ingen måde at sige hvilket.
- **Dette ophæver R5's vej 1 for linjens vedkommende.** Vej 1 blev valgt samme dag og var et rigtigt
  svar på det spørgsmål der blev stillet ("hvad gør vi når prikken står over linjen"). Ejeren har nu
  besvaret et andet og mere grundlæggende spørgsmål: hvad linjen overhovedet må være. En linje der
  følger kurven kan ikke samtidig være et målt 1RM.
- **Legenden har hele tiden lovet det rigtige.** Mærket hedder `Lifted PR`. Et estimat er ikke løftet.
  Instruksen bringer adfærden i overensstemmelse med den etiket der allerede står på skærmen — samme
  slags modsigelse som R5 selv handlede om, ét lag dybere.
- **Konsekvens, målt på ejerens egne data 2026-08-13:** ingen af de løft der blev åbnet under runde 4
  har et sæt på én rep. Bench Press' tre nyeste topsæt er `125 x 5`, `135 x 3`, `125 x 5` over
  99 sessioner; Hip Abduction køres på 11 og 13 reps; Crunches på 12 og 14. **Den stiplede linje vil
  derfor forsvinde fra hvert eneste løft der er set indtil nu.** Det er ikke et argument imod
  instruksen — det er prisen, og den skal være set før implementeringen, ikke opdaget bagefter.
- **Konsekvens for R6:** punkt 3 (`getActualPR == null` → fallback til kurvens maksimum) er
  **overhalet**. Den fallback er præcis det R7 fjerner, så tilstanden er ikke længere værd at
  fotografere. Punkt 3 lukkes som SUPERSEDED BY #R7 frem for at stå åben i endnu en runde.
- **Følgespørgsmålet, stillet og besvaret samme dag:** Underteksten "x kg from PR · y kg" henter sine
  tal fra samme estimat som linjen. Tre veje blev forelagt — ingen undertekst; tungeste løftede vægt
  ("Best lifted · 135 kg × 3"); eller estimatet beholdt med etiket ("Est. best · 163.7 kg").
  **Ejeren valgte: ingen undertekst.** Er der intet målt 1RM, er der ingen PR at være "x kg fra".
  Fravalgt: begge de to andre, som hver især havde beholdt et referencepunkt på kortet.
- **Konsekvens, accepteret:** Strength-kortet står uden referencepunkt på de løft der ingen single
  har. Kurven og EMA-trenden bærer kortet alene.
- **Rettelse til denne posts egen konsekvensvurdering.** Den sagde først at linjen ville forsvinde
  fra HVERT løft, fordi Bench Press' tre synlige fliser var `125 x 5`, `135 x 3`, `125 x 5`. Målt på
  enheden efter implementering holder det ikke: `getMeasuredSingle` har intet vindue, og Bench Press
  har et målt single på **150 kg** længere tilbage. Bænk beholder sin linje — den flyttede fra
  estimatet 163,7 til 150,0. Hip Abduction og Lat Pulldown mister deres.
  Prisen er altså mindre end forudsagt, og forudsigelsen var bygget på det synlige udsnit frem for
  på det funktionen læser.
- **Status:** `[EJER-BESLUTTET]` — alle tre led. Specen står i handoff v5 under R7 med seks
  acceptkriterier.

---

## [2026-08-13] - Ejerbeslutning efter R7: `analytics` (#getActualPR)

- **Konflikt:** R7 tog `getActualPR`'s sidste produktionskalder. Repoets egen norm er at død kode
  ryger ud med det den tilhørte (`SESSION_LIST_LIMIT`, `SessionRowHeight`). Imod det står, at
  funktionens ni tests er den eneste vagt mod at R2's ubundne fallback kommer tilbage — én af dem
  er skrevet præcis som den fælde.
- **Ejerens valg: BEHOLD.** Fravalgt: at slette funktionen med sine tests og lade beslutningen leve
  i git-historikken.
- **Konsekvens, accepteret:** en funktion uden kalder står i repoet og kan blive fjernet i god tro
  af en senere oprydning.
- **Hvordan den risiko er dækket:** begrundelsen er skrevet i KotlinDoc'en på `getMeasuredSingle`,
  som peger direkte på `getActualPR` og på testene. En oprydning læser koden, ikke handoffen — så
  noten skal stå der hvor sletningen ville blive foretaget. Handoffen alene ville ikke have holdt.

---

## [2026-08-14] - Ejerbeslutning for skærm: `analytics` (#PR-07) — kropsvægtslinjen er stiplet

- **Handoff-fil:** ingen; den godkendte PR-07-plan står ovenfor under samme dato.
- **Konflikt/Tvetydighed:** Planen sagde "vejninger som prikker, interpolation som linje", men
  ikke hvilken linje. Teal og blå målte **1,06:1 mod hinanden i lyst tema** — de to serier er
  altså kun adskilt af kulør, hvilket er præcis det K12 advarer imod, og som falder fra hinanden
  ved deuteranopi. Prikkerne bærer skellet så længe vejningerne er tætte; en udfyldt strækning
  har ingen prikker og er så en teal linje ved siden af en blå med samme luminans.
- **Autonom Beslutning:** Kropsvægtslinjen er stiplet (2dp, 5/3). Ratio-linjen er fortsat
  ubrudt 3dp.
- **Fravalgte alternativer:**
  - **En tredje kulør til kropsvægten.** Præcis den palet-drift `SignalRole` blev indført for at
    standse, og teal er allerede appens anden dataserie-kulør.
  - **Mørkere teal i lyst tema.** Flytter kun luminansen i det ene tema og efterlader mørkt tema
    på 2,78:1.
  - **Lade det stå.** Prikkerne dækker i dag, fordi ejeren vejer sig ved hver session — men det
    er netop den antagelse kortet skal overleve at få brudt.
- **Begrundelse:** Appen har allerede svaret på blå-mod-teal ét sted: Readiness-kortets
  sleep-linje er stiplet, med kommentaren "dash bevares som kanal 2". Her falder den tekniske
  løsning oveni betydningen — det stiplede ER hvad strækningen mellem to vejninger er: en
  antagelse, ikke en måling. Prikker = målt, stiplet = udfyldt.
- **Konsekvens:** Kortet har to stiplede konventioner i appen nu (sleep-debt og denne), begge
  betydende "kanal 2", ikke "estimat". Skal stipling nogensinde reserveres til én betydning, er
  dette stedet at kigge.
- **Status:** `[LUKKET 2026-08-17 — stiplingen står]`. Ejerens svar: godkendt uden forbehold.
  Ingen kode ændres. Det åbne punkt herover står ved magt og er ikke lukket med denne post:
  appen har nu to stiplede konventioner (sleep-debt og kropsvægt), begge betydende "kanal 2".
  Skal stipling nogensinde reserveres til én betydning, er det stadig her, det skal afgøres.

---

## [2026-08-14] - Måling der ændrer forudsætningen for PR-07 (til ejeren)

Kørt mod enhedens database FØR koden blev skrevet, fordi planen hviler på en antagelse om
ejerens egne vaner:

- 355 vejningsdage, 2025-02-01 .. 2026-08-11.
- Største hul mellem to vejninger: **5 dage**. Ingen huller over 21 dage overhovedet.
- **Nul** sessioner uden vægt inde i vejningsspændet. De 98 sessioner uden vægt ligger alle før
  2025-02-01, hvor der ikke findes en tidligere vejning at interpolere fra.

Ejeren sagde "jeg kommer ikke til at indtaste vægt til hver træning". Historikken siger at de
gør — vægten hænger på sessionen, og den er udfyldt hver gang siden februar 2025.

**Interpolationen er derfor bygget og fyrer ikke på nogen nuværende datapunkt.** Grafen ser
identisk ud med og uden den. Den er beholdt fordi reglen er den rigtige den dag en periode ikke
bliver logget — uden den ville kurven stille tegne en ret linje hen over hullet — men den er
ikke det, der får kortet til at virke. Skulle ejeren hellere have et kort uden udfyldning
overhovedet, er det ~40 linjer at fjerne og ingen anden konsekvens.

---

## [2026-08-14] - Ejerbeslutninger for skærm: `analytics` (handoff v6)

Fire spørgsmål stillet før implementeringen, fordi alle fire ændrer hvad appen FORTÆLLER brugeren.
Ejerens svar, ordret i konsekvens:

### #A4 — RPE Adherence: **kun omformulér labelen**

- **Spørgsmålet:** 86% er ikke et dækningstal. Det er hvor ofte ejeren rammer sit RPE-mål *blandt
  de sæt der er vurderet* (`onTarget / rated`). At kun ~12% af sæt overhovedet bærer RPE står ikke
  nogen steder, og fire cm længere nede advarer Form Gap om 37%.
- **Valgt:** sub-labelen bliver "238 of 276 **rated sets**". Ét ord.
- **Fravalgt:** at vise dækningen som en tredje figur (min anbefaling), og at lade det stå.
- **Konsekvens, som ejeren har accepteret:** dækningen er stadig ikke på skærmen. En læser kan nu
  se at nævneren er *vurderede* sæt, men ikke hvor stor en del af træningen det er.

### #A6 — kropsvægtslinjen på årsvisningen: **ubrudt**

- **Spørgsmålet:** stiplet betyder "udfyldt" ifølge kortets egen undertekst. På årsvisningen
  forbinder stiplingen månedsmiddelværdier af MÅLTE tal, og et månedsspring (~30 dage) bryder
  kortets eget 21-dages loft.
- **Valgt:** ubrudt linje på årsvisningen. Stiplet optræder kun hvor noget faktisk er interpoleret.
- **Fravalgt:** behold stiplingen og omformulér underteksten — det ville give én streg to
  betydninger.
- **Følge:** underteksten skifter til "Monthly averages of your weigh-ins" på årsvisningen.

### #A7 — Readiness: **skeln i underteksten**

- **Spørgsmålet:** "Higher = worse" er sandt for søvn og livsstress og falsk for session-RPE, hvor
  8 er programmets mål og ikke det værste punkt på grafen.
- **Valgt:** "Sleep + stress 1–5 doubled, lower = better · RPE target 8".
- **Fravalgt:** at fjerne session-RPE fra grafen. Det er hele grunden til at kortet findes — at se
  RPE mod søvn og stress i samme vindue.

### #A10 — TalkBack: **overskrift + nyeste værdi**

- **Valgt:** fx "Relative strength, latest 4.06 times bodyweight". Fem korte strenge.
- **Fravalgt:** den lange form med retning og vindue, og at springe det over.
- **Note:** `FatigueCard` fik `kpiData` som ny parameter for at kunne sige sit eget tal. Samme
  mønster som `VolumeCard` allerede bruger. Ingen anden adfærd ændret.

---

## [2026-08-14] - Fund uden for Analytics: **din benpres-historik er delt i to**

Ikke en ejerbeslutning, men det hører her, fordi det forklarer et fund der ellers ser ud som en
fejl i grafen.

Databasen har **fire** øvelser hvis navn indeholder "Leg Press", og to af dem hedder præcis
"45° Leg Press":

| exerciseId | Sessioner | Periode |
| --- | --- | --- |
| 12 | 0 | — |
| 74 | 0 | — |
| **119** | **44** | 2025-08-03 → **2026-05-17** |
| **132** | **10** | **2026-05-25** → 2026-08-11 |

Løftet blev tilsyneladende oprettet på ny 25. maj 2026. Analytics behandler dem som to forskellige
løft, hvilket er korrekt — men det betyder at **ingen graf nogensinde viser mere end halvdelen af
din benpres-historik**, og at øvelsesvælgeren viser samme navn to gange.

Det er biblioteket der skal ryddes, ikke Analytics. Skal de to slås sammen, er det en
datamigrering på ejerens egen træningshistorik — CLAUDE.md regel 20 gælder: sig hvilken af de tre
veje der bruges, før noget røres.

---

## [2026-08-14 14:20] - Tre ejerbeslutninger: maskinvarianter, hvilende løft, TalkBack

### Maskinvarianter — **lad det stå**

Rettelse til det der først blev rapporteret som en "dublet": det er det ikke. Tre forskellige
maskiner, oprettet med vilje:

| id | Brand | Custom | Gennemførte sæt | Sessionsdage |
| --- | --- | --- | --- | --- |
| 12 | Precor | nej | 12 | 1 |
| 119 | Matrix | nej | **228** | **107** |
| 132 | Gym80 | **ja** | 21 | 10 |

Og det er systematisk: **18 øvelsesnavne går igen på tværs af brands** — Lateral Raise ×5,
Seated Leg Curl ×4, Leg Extension ×4, Incline Chest Press ×4. `exercises.parentId` findes i
skemaet til at gruppere varianter og er **ubrugt i alle 152 rækker**.

**Ejerens svar: lad det stå.** En anden maskine ER et andet løft — det er derfor de blev oprettet
hver for sig. At 1RM-kurven, Form Gap og relativ styrke starter forfra ved maskinskift er så det
rigtige svar, ikke et problem. 400 kg på Gym80 er ikke 400 kg på Matrix, og en samlet kurve ville
vise spring der ikke er styrke.

**Konsekvens, skrevet ned så den ikke skal genopdages:** ingen graf viser mere end ét brands
historik. Det er tilsigtet. Rejses spørgsmålet igen, er `parentId` stedet at kigge.

### Hvilende løft — **lad det stå**

Når et løft holder op, stopper ratio-kurven dér mens kropsvægten kører videre, fordi vægten er
helkrop og løftet ikke er. Sessions-kortet lige ovenfor viser datoerne, så en erfaren løfter kan
selv se hvornår løftet stoppede. **Fravalgt:** en "Last lifted"-linje, og at klippe kropsvægten
ved løftets sidste session (det sidste ville skjule målte data for at få grafen til at se pæn ud).

### TalkBack — målt, delvist

Ejeren godkendte at TalkBack blev tændt for at måle A10. Resultatet er blandet og skal stå som
det er:

- **Bekræftet:** `contentDescription` findes i accessibility-træet på enheden. Readiness-grafens
  streng blev læst direkte ud af et UI-dump med TalkBack aktiv.
- **Ikke bekræftet:** om TalkBacks swipe-navigation faktisk lander på graferne.
  Gestus-navigation over adb er upålidelig — swipene forlod appen og endte på launcheren, og
  TalkBack åbnede sin egen introduktion oveni. Graf-noden rapporterer `focusable="false"`, hvilket
  ikke er afgørende, men heller ikke lovende.
- **Ejeren bruger ikke TalkBack.** Videre måling er ikke besværet værd på deres telefon, og A10
  står som `IMPLEMENTED, delvist verificeret`.

**Enheden blev koblet fra USB midt i oprydningen.** TalkBack blev slået fra og
`enabled_accessibility_services` slettet, men det kunne ikke verificeres bagefter. Skal tjekkes
ved næste tilslutning — det samme gælder systemets nattilstand, som blev slået til under auditten
og sat tilbage to gange.

---

## [2026-08-14] STÅENDE REGEL — dommen konstaterer, den foreskriver ikke

**Ejerens ord:** *"Man skal bare på øvelsesniveau konstatere at man stagnerer og ikke direkte
anbefale deload."* Og om den nuværende adfærd: *"det er jo aggressivt at vurdere på baggrund af en
enkelt øvelse."*

**Reglen:** `ReadinessAdvisor` konstaterer stagnation på det løft dommen handler om. Den anbefaler
ikke deload. Den følger af — og strammer — reglen ovenfor om at ét løfts regression ikke må udløse
en programbred deload: når signalet ikke rækker til programskalaen, må ordlyden heller ikke gøre det.

**Dette er stillet og besvaret af ejeren.** Selve ordlyden nedenfor er derimod et *forslag* fra
produktreviewet og er hverken godkendt eller bygget.

### Tre steder nævner deload, ikke ét

| Sted | Ordlyd i dag |
| --- | --- |
| `ReadinessAdvisor.kt:111` | PLATEAU + høj volumen: "…despite $vol volume. **Consider a deload.**" |
| `ReadinessAdvisor.kt:160` | REGRESSING i volumenblok: "Transient dip — **a deload should restore it.**" |
| `ReadinessAdvisor.kt:164-165` | REGRESSING ellers: overskrift "**deload recommended**" + "**Deload recommended.**" |

### Hvad der gør den aggressiv — og hvad der ikke gør

**Ikke uklarhed om hvilket løft.** Øvelsesvælgeren er pinned i `AnalyticsFilterBar`
(`AnalyticsScreen.kt:420-423`) netop på ejerens eget ønske, så navnet står på skærmen. En
"this lift:"-præfiks i prosaen ville være redundant med en kontrol ejeren bevidst har placeret.

**To ting gør den aggressiv:**

1. **Tonen.** Linje 163 er den eneste `ReadinessTone.ERROR` i hele filen. De tretten andre grene er
   `WARN`, `GOOD` eller `NEUTRAL`. Ét løfts trend udløser appens eneste røde tilstand.
2. **Ordlyden.** En per-løft-dom navngiver en programbred handling.

### Foreslået ordlyd — IKKE godkendt, IKKE bygget

| # | Ændring |
| --- | --- |
| A | `ReadinessTone.ERROR` → `WARN` på `:163`. Én linje, rører ingen copy, og bringer grenen på linje med de tolv andre |
| B | `:111` slutter ved `"…despite $vol volume."` · `:160` → `"…${fatiguePhrase}. Transient dip in a volume block."` · `:165` → `"1RM trend $kg over ${weeks}w${fatiguePhrase}."` |
| C | Overskrift `:164` → `"REGRESSING — trend down"` (23 tegn). Den nuværende navngiver handlingen |

### To fælder enhver ny streng skal igennem

- **Overskriften må ikke påstå fatigue.** Gren 3 nås når fatigue er høj **eller upålidelig** —
  `fatigueContradicted` kræver `fatigueReliable`. Derfor er `fatiguePhrase` betinget. KDoc'en på
  `:26-34` beskriver præcis den fejl fra dengang appen påstod høj fatigue tre linjer over sin egen
  aflæsning på 1 %. En overskrift som "trend down, fatigue up" ville genindføre den.
- **Budgetterne er testhåndhævede:** 35 tegn overskrift, 115 tegn detalje, målt på rigtige
  captures (`:43-54`). To strenge har allerede truncated usete. Mål mod testene, ikke mod hvordan
  strengen læser i en samtale — det gælder også de tre forslag ovenfor, som er talt i hånden.

### Den ændring der IKKE er foreslået

Det egentlige svar på "ét løft er for tyndt" er at hæve beviskravet — kræve at flere løft er enige,
før den kraftigste dom falder. Det kræver den programbrede udfaldsdom PR-04 konstaterer ikke findes
(`detectStagnation` er per-øvelse, ingen flade aggregerer). Det er en bygning, ikke en
omformulering, og A-C står på egne ben uden den.

### Ejerens valg 2026-08-14: **A alene**

| # | Valg | Begrundelse |
| --- | --- | --- |
| **A** | **VALGT** — `ReadinessTone.ERROR` → `WARN` på `:163` | Rammer indvendingen ("aggressivt at vurdere på baggrund af en enkelt øvelse") uden at røre et eneste ord copy. Det er den røde tone, ikke ordlyden, der får en per-løft-dom til at læse som en dom om løfteren |
| **B** | Ikke valgt nu | De tre deload-sætninger (`:111`, `:160`, `:165`) står uændret |
| **C** | Ikke valgt nu | Overskriften `:164` siger fortsat "deload recommended" |

**Konsekvens, som skal være set:** den stående regel ovenfor siger at dommen ikke må anbefale
deload. **Med A alene er reglen ikke fuldt indfriet** — ordene står der stadig, kun farven er
dæmpet. Det er ejerens valg og en accepteret uoverensstemmelse, ikke et overset punkt. Rejses den
igen i en senere audit, er B og C allerede formuleret her.

**Status:** `[EJER-BESLUTTET]` for reglen og for valget af A · B og C `[FRAVALGT FOR NU]`.

**A er siden bygget.** Denne sektion blev skrevet af produktreviewet, før implementeringen fandtes,
og sætningen "intet er endnu ændret i koden" gjaldt da den blev skrevet. Implementeringen kom i
`agents/readiness-tone` og er merget her — se builderens post umiddelbart nedenfor for hvad den
faktisk ændrede, og for den ene afvigelse fra handoffen. B og C er fortsat fravalgte.

---

## [2026-08-14 21:40] - Ejerbeslutning for skærm: `analytics` (#PR-09)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff-pr09.md`
- **Konflikt/Tvetydighed:** Handoffen navngav ÉN test der skulle omdøbes og flyttes til `WARN`.
  Fire tests asserterede i praksis `ReadinessTone.ERROR`, alle fire på den samme `else`-gren:
  den navngivne, plus `a corroborated gap keeps the deload recommendation and quotes the number`,
  `an unreliable gap neither claims fatigue nor rules it out` og
  `a strength-driven regression is still a regression`. AC4 kræver grøn testkørsel, så de tre
  kunne ikke blive stående.
- **Autonom Beslutning:** De tre er rettet `ERROR` → `WARN` og intet andet — navne, kommentarer og
  alle øvrige assertions (herunder "high fatigue", "Deload recommended", overskriftstjek) er
  urørte. Kun den ene navngivne test er omdøbt.
- **Fravalgte alternativer:** at slette de tre (de dækker fatigue-kanalen og trigger-ordlyden, ikke
  tonen); at omdøbe dem også (kun én af dem bar en påstand beslutningen ophæver — de tre andres
  navne handler ikke om ERROR).
- **Begrundelse:** Teknisk følgeændring af AC1, ikke et selvstændigt valg. Kan skrives som "jeg
  valgte A frem for B, begge opfylder acceptkriteriet".
- **Konsekvens:** Ingen på UX. `ReadinessTone.ERROR` har nu nul producenter og nul assertions i
  hele repoet; det er den nye test `no branch returns ERROR, whatever the inputs` der holder den
  tilstand fast.
- **Status:** `[LUKKET 2026-08-17 — teknisk, ingen UX-konsekvens]` (se oprydningsnoten nederst)

### Den stående regel er kun halvt indfriet — med vilje

**Skrevet ned så en senere audit ikke rapporterer det som et overset punkt.** Reglen fra
2026-08-14 er at dommen skal konstatere stagnation på øvelsesniveau og **ikke** anbefale deload.
Med forslag A alene er kun farven dæmpet: overskriften "REGRESSING — deload recommended" og
prosaen "Deload recommended." står uændret, og det samme gør "Consider a deload" i PLATEAU-grenen
og "a deload should restore it" i volumenblok-grenen. Forslag B (fjern de tre deload-sætninger) og
C (omskriv overskriften) er **fravalgt for nu af ejeren**, ikke glemt og ikke overset af builderen.
Testen `regressing outside a volume block warns rather than alarms` asserterer stadig
`detail.contains("Deload recommended")` netop for at gøre B synlig hvis nogen implementerer den
uden en beslutning.

---

## [2026-08-14] - Ejerbeslutning truffet AF ejeren: `analytics` (#FGC-01) — A10 er SUPERSEDED

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff-formgap-card.md`
- **Ikke auto-besluttet.** Ejeren fjerner Form Gap-**grafen**, ikke beregningen. Ejerens ord:
  *"Jeg har aldrig set kurven over 3 %… jeg synes ikke jeg bruger den til så meget."*
- **A10 (2026-08-12) er hermed SUPERSEDED.** A10 besluttede at kortet folder sammen ved flad nul
  med graf på tryk, og fravalgte udtrykkeligt *"skjule det helt"*. Sammenfoldningen var det rigtige
  svar på spørgsmålet dengang — hvor meget plads må et fladt kort tage. Ejeren har nu besvaret et
  mere grundlæggende spørgsmål: om kortet skal findes. Det gør det ikke. A10-implementeringen
  (`formGapAllZero` og "Show chart"-toggle) er fjernet sammen med kortet; posten bliver stående,
  fordi begrundelsen for den er den bedste forklaring på hvorfor problemet fandtes.
- **Konsekvens:** Intet tal og ingen dom ændrer sig. `FormGapCalculator` regner videre, og
  `_kpiData.fatiguePercent`/`formGapReliable` går uændret til `verdictFor`. Kun grafen er væk.

## [2026-08-14] - Ejerbeslutning for skærm: `analytics` (#FGC-01, tekniske valg)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff-formgap-card.md`
- **Konflikt/Tvetydighed:** Handoffen navngiver seks ting der skal væk, men ikke hvad der sker med
  de symboler der kun fandtes for kortet, og ikke hvad `setupFatigueChartFlow` skal hedde når den
  ikke længere fodrer en graf.
- **Autonom Beslutning:**
  - `private const val FORM_GAP_SERIES_LABEL` og de to `FatigueThreshold3/7`-imports i
    `AnalyticsScreen.kt` er fjernet — begge havde nul brugere efter kortet. KPI-flisens etiket i
    Coach's Corner er sin egen literal `"Form Gap"` og er urørt.
  - `setupFatigueChartFlow` → `setupFormGapFlow`, med to linjers KDoc om hvorfor flowet bliver
    stående uden graf.
  - KDoc'en på `rpeAdherence` er skåret ned: halvdelen var en afgrænsning mod
    `formGapRpeCompliance`, som ikke findes mere.
- **Fravalgte alternativer:**
  - **Slette `FatigueThreshold3/7` i `Theme.kt`.** Fravalgt: uden for handoffens liste, og tokens
    er delt overflade. De har nu nul brugere i produktionskoden — noteret som resterende risiko
    frem for ryddet op i smug.
  - **Rette kommentaren i `FormGapCalculator.kt:170`**, der stadig refererer til *"the screen's
    FatigueCard axis"*. Fravalgt: handoffen kræver filen URØRT, og det krav vejer tungere end en
    forældet kommentar.
  - **Beholde navnet `setupFatigueChartFlow`.** Fravalgt: samme fejl som kommentaren i fælde 4 —
    et navn der lyver om hvad koden gør.
- **Begrundelse:** Alle tre kan skrives som "jeg valgte A frem for B, begge opfylder
  acceptkriteriet". Ingen af dem ændrer hvad appen fortæller brugeren.
- **Konsekvens:** Ingen på UX.
- **Status:** `[LUKKET 2026-08-17 — teknisk, ingen UX-konsekvens]` (se oprydningsnoten nederst)

## [2026-08-14] - Ejerbeslutning for skærm: `analytics` (#PR-03, tekniske valg)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff-pr03.md`
- **Konflikt/Tvetydighed:** Handoffen afgør D1-D4 (hvad signalet siger, tærskel, virkning, gate),
  men ikke fem tekniske detaljer: hvordan normaliseringen deles, hvor wellness-tilstanden bor i
  ViewModel'en, hvad `today`-parameteren laver, hvor de nye parametre placeres i signaturen, og
  hvad nævneren i pålidelighedsgaten er.
- **Autonom Beslutning:**
  - **Normaliseringen delt som to funktioner, ikke som en `internal` konstant.**
    `ReadinessTrendCalculator.stressOnScale()` og `.sleepDebtOnScale()` er `internal`;
    `FIVE_POINT_TO_TEN` forbliver `private`. `WellnessSignal` kalder dem, og
    `ReadinessTrendCalculator.compute` er skrevet om til at kalde sine egne.
  - **`_wellness` er en privat `MutableStateFlow<WellnessReading>` på ViewModel'en**, ikke et felt
    på `_kpiData`. Intet på skærmen viser de to flag; de findes kun for at nå `verdictFor`.
  - **`today` filtrerer sessioner der ligger efter dagen i dag fra**, før de seneste 8 tages. Uden
    en anvendelse ville parameteren fra AC1's signatur være død.
  - **De to nye parametre står EFTER `trigger`**, ikke ved siden af `fatigueReliable` som
    handoffens uddrag antyder. `ReadinessAdvisorTest`s hjælper kalder `verdictFor` POSITIONELT;
    en indsættelse i midten ville have byttet om på `trigger` og en boolean uden en compilerfejl.
  - **Gatens nævner er de sessioner der faktisk blev givet, ikke et fast 8** — samme form som
    `FormGapCalculator`s compliance.
- **Fravalgte alternativer:**
  - **Gøre `FIVE_POINT_TO_TEN` `internal` og gentage `× 2` / `(6 − v) × 2` i `WellnessSignal`.**
    Fravalgt: det deler tallet, ikke omregningen, og `(6 − v)`-flippet ville stadig stå to steder.
    Det er præcis regel 14's fejlform.
  - **Wellness i `AnalyticsKpiData`.** Fravalgt: et nyt felt på en tilstand skærmen læser, for data
    ingen komponent viser.
  - **Tælle mod alle gennemførte sessioner i vinduet** frem for mod dem der bærer et svar.
    Fravalgt: det kræver en ny forespørgsel, og `getSessionReadinessInRange`s WHERE-klausul afgør
    hvad readiness-GRAFEN plotter — den må ikke udvides (jf. PR-07's plan).
- **Begrundelse:** Alle fem kan skrives som "jeg valgte A frem for B, begge opfylder
  acceptkriteriet". Ingen af dem ændrer hvad appen fortæller brugeren.
- **Rettet af ejeren før merge:** den første version af gaten var **inert**.
  `AnalyticsDao.getSessionReadinessInRange` (`:642-644`) filtrerer allerede rækker uden ét eneste
  svar fra, så de sessioner `WellnessSignal` ser, bærer per definition et svar — andelen er altid
  100 %, og gaten bestod dermed på én besvaret session. Én dårlig aften i en tom periode kunne
  alene blokere `fatigueContradicted` og skifte dommen. **Gaten kræver nu BEGGE dele:** mindst
  50 % af de trailende sessioner (D4's ordlyd, uændret) OG mindst
  `MIN_ANSWERED_SESSIONS = 4` besvarede sessioner i vinduet. Fire er 50 % af de otte trailende, så
  de to betingelser falder sammen ved den nuværende vinduesstørrelse; procenten bliver stående
  fordi den er det D4 faktisk siger, og den begynder at bide igen hvis vinduet ændres. Begrundelsen
  står i KDoc'en på konstanten, ikke kun her — ellers ser procentgaten overflødig ud for den næste
  læser og bliver ryddet væk.
- **Konsekvens:** Dommen kan ikke længere skifte på ét enkelt besvaret spørgeskema. Prisen er at
  wellness intet siger i en periode med under fire besvarede sessioner — hvilket er den rigtige
  retning: fravær af bevis er ikke bevis på friskhed, og det er heller ikke bevis på fatigue.
- **Status:** `[LUKKET 2026-08-17 — teknisk, ingen UX-konsekvens]`. **Tallet er 3 siden
  2026-08-17**, ikke 4, og de to betingelser falder ikke længere sammen — se
  `#BTB-01, wellness-gaten` nederst i filen. Alt andet i posten er uændret gældende.
- **Lukkegrunden, præcist:** posten havde to halvdele. Den UX-bærende — selve gaten — afgjorde
  ejeren selv 2026-08-17 (`MIN_ANSWERED_SESSIONS = 3`, verificeret i `WellnessSignal.kt:50`).
  Tilbage stod de fem tekniske valg, hvis egen begrundelseslinje siger *"ingen af dem ændrer hvad
  appen fortæller brugeren"* — ordret oprydningens lukkegrund.
- **Ét af de fem er en fælde og ikke en smagssag, og det overlever lukningen:** de to nye
  parametre står **efter** `trigger`. `ReadinessAdvisorTest` kalder `verdictFor` **positionelt**,
  så en indsættelse i midten ville bytte om på `trigger` og en boolean **uden en compilerfejl**.

---

## [2026-08-15] - Ejerbeslutning for skærm: `analytics` (#PR-04, kategorierne)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff-pr04.md`
- **Konflikt/Tvetydighed:** Ejerens form har TRE ord ("progressing, flat, down"). `StagnationStatus`
  har fire udfaldsværdier — PROGRESSING, PLATEAU, SLOWING, REGRESSING — plus to uden grundlag.
  Handoffens AC3 lægger sammenlægningen hos builderen: *"Er der flere end tre meningsfulde
  tilstande, så afgør om de skal slås sammen i teksten, og skriv valget ned."*
- **Autonom Beslutning:** SLOWING tælles sammen med REGRESSING under **"down"**. PLATEAU alene er
  "flat".
- **Fravalgte alternativer:**
  - **SLOWING som "flat".** SLOWING udløses af et tal der ER gået ned forbi en tærskel
    (`evaluateStagnationStatus`: volumen under −5 % eller 1RM under −2,5 %). At kalde det fladt ville
    rapportere et fald som stabilitet — den ene læsning af linjen der ville være direkte falsk.
  - **Et fjerde ord ("1 slowing").** Fravalgt: det deler en forskel op som løfteren ikke kan handle
    på ved program-niveau, og det er det niveau linjen taler på. Tegnbudgettet var IKKE grunden,
    men det er tæt på: linjen brækker ved 64 tegn (målt), og fire kategorier med tocifrede tal er
    63 — ét tegn under. Tre kategorier er 51.
- **Begrundelse:** Kan skrives som "jeg valgte A frem for B, begge opfylder acceptkriteriet" — men
  det er tæt på grænsen, fordi det afgør hvad ordet "down" dækker. Derfor står det her og ikke kun i
  implementeringsloggen.
- **Konsekvens:** Et løft der er faldet 3 % og et der er faldet 12 % tælles i samme tal. Vil ejeren
  se de to adskilt, er det ét ord og én linje i `BlockOutcome.tally` at ændre.
- **Status:** `[LUKKET 2026-08-17 — behold tre ord]`, se ejer-gennemsynet nederst i filen.

---

## [2026-08-15] - Ejerbeslutning for skærm: `analytics` (#PR-04, ordlyd og placering)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff-pr04.md`
- **Konflikt/Tvetydighed:** AC3 giver et forslag til linjen, ikke en endelig streng. AC4's placering
  i Coach's Corner er markeret `[AUTO-BESLUTTET - Kræver ejer-review]` og skal kunne rulles tilbage.
- **Autonom Beslutning:**
  - Ordlyden er `Block: 4 of 6 lifts progressing, 1 flat, 1 down`, præcis som foreslået.
  - **Nul-kategorier udelades:** seks løft der alle går frem giver `Block: 6 of 6 lifts progressing`,
    ikke `…, 0 flat, 0 down`. Nævneren står altid, så de udeladte nuller siger intet nyt.
  - **Ental på nævneren:** `Block: 0 of 1 lift progressing, 1 down`.
  - Linjen ligger **uden for** verdict-boksen, over skillelinjen, i `bodySmall` /
    `onSurfaceVariant` (målt 10,31:1 lyst, 6,86:1 mørkt).
- **Fravalgte alternativer:**
  - **Inden i den tonede boks.** Boksens kulør er den VALGTE øvelses dom; en program-bred sætning i
    den kulør er præcis AC4's scope-forveksling, bare i farve i stedet for i ord.
  - **En overskrift over linjen.** AC4 siger udtrykkeligt at scope skal løses i ordlyden.
  - **`onSurface` frem for `onSurfaceVariant`.** Ville stille linjen på niveau med selve dommen.
- **Begrundelse:** Tekniske valg inden for en ordlyd ejeren allerede har fastlagt.
- **Konsekvens:** Linjen står som en dæmpet konstatering under dommen. Rulles AC4 tilbage, er det
  én `if`-blok i `CoachCornerCard` og én parameter.
- **Status:** `[OMGJORT 2026-08-17 af #BTB-01]`. Præfikset og placeringen i Coach's Corner er væk;
  resten af posten står ved magt. Se ejer-gennemsynet nederst i filen — tilbagerulningen kostede
  præcis den ene `if`-blok og den ene parameter, linjen ovenfor lovede.

---

## [2026-08-17] - Oprydning i `[AUTO-BESLUTTET]`-køen

**Konflikt/Tvetydighed:** Konventionen var "byggeren beslutter, ejeren kan omgøre billigt".
Første halvdel virkede. Anden halvdel skete aldrig: **22 poster** stod som
`Kræver ejer-review` på tværs af fire filer, den ældste fem dage gammel. En markering der aldrig
behandles, er reelt en beslutning uden gennemsyn — og køen gjorde det umuligt at se, hvilke af
dem der stadig betød noget.

**Ejerens valg (2026-08-17):** luk de trivielle samlet, så kun de poster der stadig ændrer
noget, kommer til gennemsyn. 15 lukket, 6 tilbage.

**De to lukkegrunde, og forskellen mellem dem:**

- **`ratificeret ved brug`** — kosmetiske valg der er skibet og har kørt uimodsagt i tre til fem
  dage på ejerens egen telefon. Alpha-værdier, labelbredder, `"Vol"` → `"Tonnage"`, at ordet
  "session" forsvandt fra én overskrift, en ujævn tilerække. Ejeren har set skærmene dagligt.
  **Det er en ratifikation, ikke en forældelse:** vises et af dem at være forkert, genåbnes
  posten frem for at der skrives en ny.
- **`teknisk, ingen UX-konsekvens`** — poster hvis egen konsekvenslinje siger "ingen på UX".
  De havde aldrig noget at gennemse; markeringen var for forsigtig fra starten.

**Hvad der IKKE blev lukket, og hvorfor det er de rigtige seks:** hver af dem ændrer stadig hvad
appen fortæller løfteren — `#A1`, `#PR-07`, `#PR-03`s gate, og `#PR-04`s kategorier, ordlyd og
placering. Dertil `#L-SWP-01` om hvor `lastPerformanceLabel` endte.

**Ét fund kom ud af selve triagen, og det er grunden til at den var værd at lave.**
`#A1` begrundede 2026-08-12, at Form Gaps to niveauer må dele kulør, med at de allerede er
skelnet **tre** steder — heraf "Form Gap-grafens 3 %- og 7 %-linjer umiddelbart nedenunder".
**FGC-01 fjernede den graf 2026-08-14.** Benet findes ikke længere, og ingen bemærkede det, heller
ikke i FGC-01's egen handoff, som ellers gennemgik hvad der falder med grafen. A1's egen
konsekvenslinje forudså tilfældet præcist — *"en løfter der kigger på tilen ALENE, uden grafen og
uden stripen"* — og det er nu standardtilfældet frem for undtagelsen.

Det er SWP-01's fejlform flyttet fra kode til begrundelser: **en beslutning truffet på en præmis,
der siden holdt op med at være sand.** Værd at kigge efter, næste gang noget fjernes: hvilke
beslutninger hvilede på det?

**Konsekvens:** Køen kan bruges igen. Bliver den lang næste gang, er det signalet om at
gennemsynet er sakket bagud — ikke om at der er truffet for mange beslutninger.

---

## [2026-08-17] Ejer-gennemsyn: tre poster lukket, og køen fangede noget (BTB-01)

**Handoff-fil:** `docs/analytics/handoffs/analytics-handoff-block-to-body.md`

Oprydningen ovenfor efterlod seks åbne. Ejeren har gennemset tre af dem. Samme to lukkegrunde som
der, plus en tredje der ikke fandtes før: **omgjort**.

### `#A1` — Form Gaps to niveauer deler kulør: **lad det stå**

- **Ejerens svar 2026-08-17:** tallet er nok. Verdict-stripen fanger stadig 7 %-enden, og
  NOTABLE-grænsen vises ikke længere nogen steder. Det er accepteret, ikke overset.
- **Konsekvens:** posten er lukket som `ratificeret ved brug` med et forbehold, der er værd at
  kende: den blev IKKE ratificeret på sin egen begrundelse. Halvdelen af den — Form Gap-grafens
  3 %- og 7 %-linjer — forsvandt med FGC-01, hvilket linjen fra 2026-08-14 i posten allerede
  noterer. Ejeren har set tilen dagligt siden og siger tallet bærer alene.
- **Status:** `[LUKKET 2026-08-17 — lad det stå]`

### `#PR-04, kategorierne` — SLOWING under "down": **behold tre ord**

- **Ejerens svar 2026-08-17:** tre ord, og SLOWING tælles fortsat som "down".
- **Konsekvens:** `BlockOutcome.tally` er urørt af BTB-01. Ingen af de to fravalgte alternativer
  genåbnes — hverken SLOWING som "flat" eller et fjerde ord. Skulle de to faldretninger nogensinde
  skulle skilles, er det stadig én linje i `tally`.
- **Status:** `[LUKKET 2026-08-17 — behold tre ord]`

### `#PR-04, ordlyd og placering` — **OMGJORT**

- **Ejerens svar 2026-08-17:** linjen hører til Whole Body-fanen. Den flytter derhen som sit eget
  kort øverst, og `Block:`-præfikset udgår.
- **Hvad der blev omgjort, præcist:** placeringen i Coach's Corner (`AnalyticsScreen.kt`, hele
  `blockOutcome`-parameteren, kaldet og render-blokken) og præfikset i `BlockOutcome.line`.
  Alt andet i posten står ved magt: nul-kategorier udelades stadig, nævneren er stadig i ental ved
  ét løft, og linjen er stadig `bodySmall` / `onSurfaceVariant`.
- **Hvorfor markeringen virkede:** posten var `[AUTO-BESLUTTET - Kræver ejer-review]` netop fordi
  placeringen ændrer hvad appen siger, og den kunne rulles tilbage billigt — den kostede én
  `if`-blok og én parameter, præcis som posten forudsagde. **Det er første gang køen fangede
  noget.** Konventionens anden halvdel — at ejeren gennemser — havde indtil 2026-08-17 aldrig
  fundet sted; nu har den, og den fandt en fejl på første forsøg. Det er argumentet for at
  gennemsynet skal blive ved med at ske, ikke for at der blev truffet for mange beslutninger.
- **Præfikset var symptomet, ikke fejlen.** Scope-forvekslingen var bygget ind — en programbred
  sætning på den fane der er scoped til ét løft — og lappet med et ord. PR-04's egen builder
  arbejdede allerede uden om den: linjen lå uden for den tonede boks, så den ikke skulle bære det
  valgte løfts dom-kulør. Den kommentar er væk med denne runde.
- **Status:** `[LUKKET 2026-08-17 — omgjort af BTB-01]`

**Tilbage i køen: tre.** `#PR-07`, `#PR-03`s gate (ændret nedenfor) og `#L-SWP-01`.

---

## [2026-08-17] - Ejerbeslutning for skærm: `analytics` (#BTB-01, wellness-gaten)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff-block-to-body.md`
- **Konflikt/Tvetydighed:** Ingen. `WellnessSignal.MIN_ANSWERED_SESSIONS` går fra 4 til 3 på
  ejerens ord. Posten står her, fordi den **ændrer #PR-03's gate**, som stadig lå i køen og hvis
  begrundelse ellers ville modsige koden.
- **Ejerens beslutning:** `MIN_ANSWERED_SESSIONS = 3`. 50 %-betingelsen er uændret.
- **Fravalgte alternativer:** ingen overvejet — det er ejerens tal, ikke et valg mellem to
  tekniske veje.
- **Begrundelse:** Tærsklen er **ikke målt mod data, hverken før eller nu.** Fire var lige så meget
  et skøn som tre er. KDoc'en på konstanten siger det nu ligeud, så tallet ikke læses tilbage som
  et fund — samme forbehold `ELEVATED_THRESHOLD` allerede bærer (D2).
- **Konsekvens, og den er ikke kun "en lavere tærskel":** fire var 50 % af de otte trailende
  sessioner, så de to betingelser faldt sammen og procentgaten kunne ikke fejle alene. **Ved tre
  skilles de.** Tre besvarede sessioner ud af otte klarer nu gulvet og fejler på andelen. Gaten er
  altså to reelle betingelser for første gang, og `WellnessSignalTest`s andels-test måler den
  alene frem for begge på én gang.
- **Følgen for #PR-03:** posten fra 2026-08-14 siger `MIN_ANSWERED_SESSIONS = 4` og at "de to
  betingelser falder sammen ved den nuværende vinduesstørrelse". Begge sætninger er overhalet af
  denne. Posten står — begrundelsen for at gaten overhovedet findes er uændret rigtig — men
  tallet skal læses herfra.
- **Status:** `[LUKKET 2026-08-17 — ejerens tal]`

---

## [2026-08-17] - BW-01: blokdommens vægt, delegeret til builderen

- **Konflikt:** BTB-01's golden viste at linjen læses som en billedtekst. `bodySmall` på
  `onSurfaceVariant` er skærmens mindste teksttrin, og den stod øverst over en `titleMedium`
  korttitel der er både større og tungere — den bredeste påstand på skærmen sat mindst.
- **Ejerens svar (2026-08-17):** *"Det styrer du."* Beslutningen er altså **delegeret**, ikke
  auto-truffet. Det er en vigtigere status end `[AUTO-BESLUTTET]`: ejeren blev spurgt og gav den
  fra sig, frem for ikke at være blevet spurgt.
- **Valgt:** `bodyLarge` på `onSurface`, to trin op. Kortet beholder sin ramme og forbliver uden
  titel.
- **Hvorfor begge tiers kunne flyttes:** de var arvet fra Coach's Corner, og begge havde en
  grund dér som ikke overlevede flytningen. Den dæmpede kulør fandtes for at linjen ikke skulle
  bære det VALGTE løfts verdict-tint — på denne fane er der intet tint at undgå. Det lille
  teksttrin fandtes fordi linjen stod UNDER en dom den var underordnet — alene øverst på en fane
  har den intet at være underordnet.
- **Fravalgt: en titel på kortet.** Den ville hedde noget i retning af "Block" og dermed gentage
  det fanen allerede siger. Kodebasen har afvist netop det én gang før i samme fane, da
  "Whole-Body Balance" blev til "Balance": *"kortets eget job er balancen mellem muskler; fanen
  siger hvis krop."* Prisen er at kortet fortsat er det eneste titelløse på fanen.
- **Fravalgt: et titel-teksttrin** (`titleSmall`/`titleMedium`). Linjen er fanens udsagn, ikke en
  overskrift for noget andet. På et titeltrin ville den konkurrere med korttitlerne under sig i
  stedet for at læses før dem.
- **Efterprøvet, ikke antaget:** budgettesten måler rendret højde mod en enkeltlinje-reference og
  er dermed typografi-agnostisk — den ville have fanget en ombrydning ved det større trin. Den er
  grøn, så `LINE_BUDGET = 60` holder også på `bodyLarge`. Goldens fornyet i begge temaer og
  **læst**: rækkefølgen er nu sammenfatning → sektioner. `onSurface` er per definition højere
  kontrast end `onSurfaceVariant`, så de målte 10,31:1 lyst / 6,86:1 mørkt kan kun være forbedret.
- **Konsekvens:** linjen er nu det første man læser på fanen. Skal den dæmpes igen, er det to
  tokens i `BlockOutcomeLine`.

---

## [2026-08-17] - PR-13: `ELEVATED_THRESHOLD` bliver 6,5 — nu som beslutning, ikke som pladsholder

- **Handoff-fil:** ingen; ejerinstruks via koordinatoren.
- **Status:** `[LUKKET 2026-08-17 — ejerens tal]`. Dette er **ikke** `[AUTO-BESLUTTET]`: ejeren har
  truffet valget, og runden skriver det ned.
- **Tidligere tilstand:** `WellnessSignal.ELEVATED_THRESHOLD = 6.5f` bar siden 2026-08-14 (owner D2)
  forbeholdet *"A GUESS, not a measurement … Do not read it back later as a finding."*
- **Ejerens beslutning:** tallet **bliver 6,5**, uændret. Målingen er foretaget og skrevet ind i
  KDoc'en, så forbeholdet kan udgå og den næste ikke måler forfra.
- **Målingen (ejerens, ikke genberegnet her):** `ironlog-backup-2026-08-13-REPARERET.json`, 453
  gennemførte sessioner, beregnet som `WellnessSignal.compute`. **68 pålidelige 8-vinduer.**
  min 4,77 · median 5,25 · middel 5,32 · max 6,04 · p75 5,70 · p90 5,92 · p95 6,00.
  Ved 6,5 fyrer **0 af 68**.
- **Fravalgt: p95 (6,00).** To grunde, begge skrevet ind i koden så de ikke skal genopdages. (1) En
  tærskel fittet til ejerens egen fordeling måler "værre end du plejer" frem for belastning, og
  ville per konstruktion fyre ~5 % af tiden for altid. (2) Udsnittet er skævt: kun 72 af 453
  sessioner bærer et wellness-svar, og man udfylder skemaet når noget føles bemærkelsesværdigt.
- **Hvorfor nul fyringer ikke er et argument for at sænke:** ved session-RPE nær 8 kræver 6,5 at
  `stress + (6 − søvn) ≥ 5,75`, altså stress 3 OG søvn 3 samtidig, vedvarende over otte sessioner.
  Ejerens vindues-maksima er ca. 2,5 og 3,5 og falder ikke sammen; værste vindue nåede 6,04.
  **Tilstanden er ikke indtruffet — det er ikke det samme som at grænsen er sat for højt.**
- **Efterprøvet af runden, ikke overtaget:** udledningen er kontrolleret mod `WellnessSignal.kt:70-77`
  og `ReadinessTrend.kt:53,56` og holder. Forudsætningen viste sig stærkere end formuleret: skemaet
  tilbyder kun session-RPE 6–10 (`WorkoutSessionComponents.kt:236-237`), så kanalen har et
  UI-håndhævet gulv på 6. Til gengæld har udledningen ét hul, som nu står i KDoc'en: den forudsætter
  at alle tre kanaler er besvaret, og et vindue besvaret på RPE alene kunne klare 6,5 uden at sige
  noget om søvn eller stress.
- **Konsekvens:** `elevated` kan fortsat blokere `fatigueContradicted` i `ReadinessAdvisor`, og
  gør det stadig aldrig på ejerens historik. Skal det ændres, er det udfyldningsgraden der skal
  ændres — se kandidatfund 1 i `implementation_log.md` — ikke tærsklen.

---

## [2026-08-17] - AI-eksportens "before block scaling"-overskrift: default frem for skaleret

- **Handoff-fil:** ingen; ejerinstruks via koordinatoren (opgave 2a).
- **Status:** `[LUKKET 2026-08-17 — delegeret]` — valget af **hvilket** tal der er det
  aerlige uskalerede for en muskel uden gemt raekke var mit, ikke ejerens.
  Ejeren har udtrykkeligt delegeret afgoerelsen 2026-08-17: "VI FOELGER DINE ANVISNINGER VED ALLE PUNKTER". Det er **delegeret**, ikke auto-truffet — samme skelnen som `#BW-01`, hvor ejeren blev spurgt og gav den fra sig.
  `getDefaultTarget(muskel)` er det rigtige tal. Overskriften lover *before block scaling*, og `computeEffectiveTarget` starter selv fra netop den vaerdi — dokumentet oplyser dermed praecis det tal, skaleringen blev anvendt paa. Alternativet, nul eller en udeladelse, ville have gjort en manglende raekke til en paastand om at musklen ingen maal har.
- **Tvetydighed:** `AiReportEngine`s target-map faldt fra `baselineTargets` (kun gemte rækker) til
  `muscleTargets` (blok-skaleret over alle elleve) og trykte resultatet under en overskrift der
  lover *"before block scaling"*. Instruksen sagde "ret gennemfaldet", ikke hvad der skulle stå i
  stedet.
- **Valgt:** `getDefaultTarget(muskel)` — den samme `base` som `computeEffectiveTarget` selv
  starter fra. Overskriften oplyser dermed nøjagtig det tal skaleringen blev anvendt på.
- **Fravalgt: `?: 0` og filtrering.** Ville skjule alle elleve muskler på en frisk installation,
  mens ugelinjerne stadig målte mod noget.
- **Fravalgt: en betinget overskrift** ("baseline hvor gemt, ellers default"). Flytter
  tvetydigheden fra tallet til prosaen, hvilket er den modsatte vej af opgave 2b.
- **Omfang, med vilje ikke overdrevet:** på ejerens data fyrer grenen aldrig — alle elleve
  muskelgrupper har en gemt række, talt i eksporten 2026-08-17 — og `agents/seed-targets` fjerner
  tilstanden helt. **Robusthed, ikke en fejl ejeren ser i dag.**
- **Konsekvens:** dokumentet der fodres til sprogmodellen kan ikke længere trykke et blok-skaleret
  tal under en overskrift der lover det uskalerede. Dækket af en test.

---

## [2026-08-17] - Ejerbeslutning for skærm: `analytics` (#OC-Q2, kortet får titlen `Overall`)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff-overall-card.md`
- **Status:** `[LUKKET 2026-08-17 — omgoerelsen var ejerens egen instruks]`
  Denne post er ikke et valg builderen traf. Ejeren bad udtrykkeligt om at de tre kort blev slaaet sammen og fik en overskrift — *"Skal vaere en overskrift 'Overall' eller saadan noget"*. At det omgoer `#BW-01`s "ramme, ingen titel" og `#PR-04`s "eget kort oeverst" er en **foelge** af instruksen, ikke en afvigelse fra den. De to omgjorte poster boer laeses med denne ved siden af.
- **Tvetydighed:** Ingen om selve titlen — ejeren har bedt om ét kort med titlen `Overall`. Posten
  står her, fordi den **omgør to beslutninger truffet samme dag**, og en omgørelse der ikke er
  skrevet ned, læses næste gang som en fejl der skal rettes tilbage.

**Hvad der omgøres, præcist — to poster, begge fra 2026-08-17:**

| Post | Hvad den afgjorde | Hvad der sker nu |
| --- | --- | --- |
| `#BW-01` | Blokkortet beholder sin ramme og forbliver **uden titel**. En titel ville hedde "Block" og gentage det fanen allerede siger — samme argument som da "Whole-Body Balance" blev til "Balance" | Kortet har nu titlen `Overall`. **BW-01's argument står stadig, og det er derfor titlen ikke hedder "Block":** `Overall` navngiver ikke blokken, den navngiver kortet, som nu også bærer frekvens, RPE og varighed |
| `#PR-04, ordlyd og placering` (allerede omgjort én gang, af `#BTB-01`) | Dommen flytter til Whole Body **som sit eget kort øverst** | Kortet er ikke længere dommens eget. Dommen er første element **inde i** `Overall`, over en skillelinje |

**Hvad der IKKE omgøres, og som ingen del af denne runde rører:**

- **Ordlyden er tre ord** — `progressing` / `flat` / `down`. `#PR-04, kategorierne` er lukket
  2026-08-17 med "behold tre ord".
- **SLOWING tælles som "down"**, ikke som "flat".
- **Nul-kategorier udelades:** `6 of 6 lifts progressing`, ikke `…, 0 flat, 0 down`.
- **Nævneren er i ental ved ét løft:** `0 of 1 lift progressing`.
- **Intet `Block:`-præfiks.**
- `BlockOutcome.line` og `BlockOutcome.tally` er **urørte** i denne runde, og `BlockOutcomeTest`s
  assertions ligeså — AC3, verificeret grøn. Det eneste der ændrede sig i filen er at `NBSP` gik
  fra `private` til `internal`, så kortets rækker kan binde deres egne tal-og-kategori-par til
  samme tegn frem for at definere et nyt.

- **Konsekvens:** Whole Body åbner nu med ét kort frem for tre. Skal det rulles tilbage, er det
  `OverallCard` delt i tre igen; de tre gamle composables (`BlockOutcomeCard`, `RpeAdherenceCard`,
  `FrequencyCard`) er **slettet** og ligger i git-historikken frem for at blive stående som død
  kode — se implementeringsloggen for søgningen bag sletningen.

---

## [2026-08-17] - Ejerbeslutning for skærm: `analytics` (#OC-Q1, dommens form i et kort med titel)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff-overall-card.md`
- **Status:** `[LUKKET 2026-08-17 — delegeret]`
  Ejeren har udtrykkeligt delegeret afgoerelsen 2026-08-17: "VI FOELGER DINE ANVISNINGER VED ALLE PUNKTER". Det er **delegeret**, ikke auto-truffet — samme skelnen som `#BW-01`, hvor ejeren blev spurgt og gav den fra sig.
  Formen staar. Efterproevet paa goldenen `overall-card-light.png`: dommen laeser som en dom og ikke som en undertitel til `Overall`, hvilket var hele risikoen. Skillelinjen baerer det, og den er eet kald — billigste tilbagerulningspunkt, praecis som posten selv skriver.
- **Konflikt/Tvetydighed:** Ejerens egne ord: *"ved ikke lige hvordan dette kan formateres pænt"*.
  Handoffen lod OC-Q1 stå åben. Ejeren bad om et forslag, ikke om at runden ventede.
- **Autonom Beslutning:** Dommen står **først inde i kortet, i fuld bredde, uden egen etiket**,
  adskilt fra rækkerne under den af en `HorizontalDivider` i `outlineVariant`. Typografien er
  uændret fra BW-01: `bodyLarge` på `onSurface`.
- **Fravalgte alternativer:**
  - **Dommen som en mærket række** (`Block  |  4 of 6 lifts progressing …`). Fravalgt af to
    grunde: dommen er en sætning og ikke et tal, og den navngiver allerede sin egen enhed
    ("lifts") — en etiket ville genindføre præcis det ord `#BW-01` fjernede og `#PR-04`s
    omgørelse tog præfikset for.
  - **Uden skillelinje.** Fravalgt: uden den læses dommen som en underoverskrift til ordet
    `Overall` — billedteksts-effekten `#BW-01` netop rettede, bare med korttitlen i rollen som
    det der står over. Linjen er ét kald og er dermed det billigste sted at rulle valget tilbage.
  - **Nederst, under rækkerne.** Fravalgt: handoffens rækkefølge er udtrykkelig og begrundet —
    dommen er den eneste påstand der dækker hele blokken, resten er enkelttal.
  - **Et større teksttrin end rækkernes værdier.** Fravalgt: `#BW-01` afviste allerede et
    titel-trin, fordi linjen er fanens udsagn og ikke en overskrift for noget andet.
- **Begrundelse:** Det er ikke et teknisk valg — det ændrer hvordan appens bredeste påstand
  præsenteres — men det kan rulles tilbage for én linje kode, hvilket er hele grunden til at
  markeringen findes.
- **Konsekvens:** Læserækkefølgen på fanen er `Overall` → dommen → tre tal. Fotograferet i begge
  temaer (`overall-card-light.png`, `overall-card-dark.png`) og ved `font_scale` 1,3
  (`overall-card-large-font.png`) og **læst**, ikke kun optaget.

---

## [2026-08-17] - Ejerbeslutning for skærm: `analytics` (#OC-Q3, dækningstærsklen for varighed)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff-overall-card.md`
- **Status:** `[LUKKET 2026-08-17 — delegeret]`
  Ejeren har udtrykkeligt delegeret afgoerelsen 2026-08-17: "VI FOELGER DINE ANVISNINGER VED ALLE PUNKTER". Det er **delegeret**, ikke auto-truffet — samme skelnen som `#BW-01`, hvor ejeren blev spurgt og gav den fra sig.
  50 % staar, og som **egen** konstant. At den ikke deles med `WellnessSignal.RELIABLE_THRESHOLD_PERCENT` er det rigtige kald: samme tal, forskellige populationer, og en delt konstant ville flytte begge usynligt. KDoc'en kalder tallet et gaet og maaler i stedet dets virkning — 56 % ved 4 uger klarer den, 2 % over hele historikken goer ikke. Det er den aerlige form.
- **Konflikt/Tvetydighed:** Handoffen skriver at tærsklens værdi er **ejerens**, ikke builderens,
  og foreslår 50 %. Den lader desuden valget mellem "skjul rækken" og "vis rækken med sin dækning
  i klar tekst" stå åbent.
- **Autonom Beslutning:** **Begge, og de er ikke to svar på samme spørgsmål.**
  `SessionDurationCalculator.COVERAGE_THRESHOLD_PERCENT = 50`; under den vises rækken **ikke**, og
  når den vises, bærer den altid `average of N timed sessions`. Det andet er ikke et alternativ til
  det første — OC-03's egen success metric kræver at rækken siger hvor mange sessioner den hviler
  på, uanset hvor tærsklen ligger.
- **Fravalgte alternativer:**
  - **Kun at vise dækningen, uden tærskel.** Fravalgt: `average of 10 timed sessions` under et
    1-års-vindue med 455 sessioner er stadig et periodetal sat i samme type som en måling, med en
    fodnote der ikke ændrer hvad tallet påstår. Det er `tooShortToRate`s fejlform én række nede.
  - **At genbruge `WellnessSignal.RELIABLE_THRESHOLD_PERCENT`**, som holder samme tal. Fravalgt, og
    det er den eneste af beslutningerne her der kunne læses som et brud på husregel 6: de to svarer
    på forskellige spørgsmål over forskellige populationer ("nok sessioner er timet" mod "nok
    sessioner har et wellness-svar"), og en delt konstant ville binde dem, så en flytning af den
    ene flyttede den anden usynligt. Begrundelsen står i KDoc'en på konstanten, så den ikke skal
    genopdages.
  - **En dækningstærskel udtrykt i ANTAL sessioner** frem for i andel. Fravalgt: et gulv på fx 5
    ville tillade 5 af 455.
- **Begrundelse:** 50 er **et skøn og ikke en måling**, og KDoc'en siger det ligeud — samme
  forbehold `ELEVATED_THRESHOLD` bar indtil ejeren målte den. Det MÅLTE er hvad tallet gør ved
  ejerens egne data: 10 af 18 de seneste fire uger (56 %) klarer den, 10 af 455 (2 %) gør ikke. Det
  er samtidig præcis den fordeling der gør en tærskel nødvendig — rækken er ærlig ved 4 uger og
  ville være en ekstrapolation ved 3 måneder og 1 år, og skærmen har en periodevælger.
- **Konsekvens:** Varighedsrækken vil i praksis kun ses på `4 weeks` indtil udfyldningsgraden
  stiger. Det er ikke en fejl at rette; det er feltets alder, og det ændrer sig af sig selv.
  Tærsklen flyttes ved at ændre ét tal, og `SessionDurationCalculatorTest` pinner grænsen fra
  begge sider.

---

## [2026-08-17] - Ejerbeslutning for skærm: `analytics` (#OC-Q4, etiketternes ordlyd)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff-overall-card.md`
- **Status:** `[LUKKET 2026-08-17 — delegeret]`
  Ejeren har udtrykkeligt delegeret afgoerelsen 2026-08-17: "VI FOELGER DINE ANVISNINGER VED ALLE PUNKTER". Det er **delegeret**, ikke auto-truffet — samme skelnen som `#BW-01`, hvor ejeren blev spurgt og gav den fra sig.
  Ordlyden staar. `pp` → `percentage points` og `vs prev 4w` → `vs previous 4 weeks` fjerner forkortelser, der kun fandtes fordi en KPI-flise var smal — en raekke har ikke det problem, og det var hele begrundelsen for formskiftet. At `vs` blev beholdt er rigtigt: kravet var at ingen forkortelse skal kraeve **forklaring**, og `vs` goer ikke.
- **Konflikt/Tvetydighed:** OC-05 markerer alle strenge `[FORSLAG — ejerens ordlyd]` og siger de
  skal godkendes, ikke bygges som givet.
- **Autonom Beslutning:** Bygget som nedenfor. Alt er engelsk som resten af appen.

| Række | Etiket | Værdi | Detaljelinjer |
| --- | --- | --- | --- |
| Frekvens | `Trained` | `4.3/week` | `18 sessions in 29 days`, og kun når de er forskellige: `on 17 training days` |
| Frekvens, under 7 dage | `Trained` | `2 sessions` | `in 3 days` |
| RPE | `RPE on target` | `62%` | `+0.4 RPE points vs plan` · `+4 percentage points vs previous 4 weeks` · `50 of 58 sets carried an RPE` |
| Varighed | `Duration` | `59 min` | `average of 10 timed sessions` |

- **Hvad der konkret blev skrevet ud:** `pp` → `percentage points`; `vs prev 4w` →
  `vs previous 4 weeks`; `Avg vs plan` med sublabel `RPE points` → `+0.4 RPE points vs plan` i én
  sætning; `no baseline` → `no previous 4 weeks to compare`.
- **Bevarede ordret, fordi de er tidligere afgjorte tilstande og ikke ny ordlyd:**
  `No sessions in this period`, `No sets logged in this period`,
  `No RPE logged on this period's N sets`, `N of M sets carried an RPE`.
- **Fravalgte alternativer:**
  - **`Average session` frem for `Duration`.** Fravalgt: `Duration` er handoffens eget navn på
    rækken, og `average` står allerede i detaljelinjen — etiketten ville sige det to gange.
  - **At samle RPE-rækkens tre tal på én detaljelinje.** Fravalgt: den blev 66 tegn og brød ved
    `font_scale` 1,3. Tre korte linjer, hver en hel kendsgerning, er den form AC4 kan holdes på.
  - **At skrive `10 of 18 timed sessions` på varighedsrækken.** Fravalgt, og det er den vigtigste
    af fravalgene: `18` står allerede i rækken ovenfor, så det ville genindføre OC-02's egen fejl —
    samme tal to steder på ét kort — én række under det sted den lige blev fjernet.
  - **`vs` skrevet ud til `versus` / `compared with`.** Fravalgt: OC-05's krav er at ingen
    forkortelse skal kræve **forklaring**, og `vs` gør ikke. `compared with the previous 4 weeks`
    koster ni tegn og bryder linjen ved forhøjet fontskala.
- **Begrundelse:** Ændrer hvad appen SIGER, og er derfor ejerens — derfor markeringen. Ingen af
  strengene ændrer hvad et tal BETYDER; alle fire tal er de samme værdier som før.
- **Konsekvens:** `OverallCardTest` asserterer at `pp` og `prev 4w` ikke findes på kortet, så en
  tilbagerulning til de korte former gør en test rød frem for at ske i stilhed.

---

## [2026-08-17] - Ejerbeslutning for skærm: `analytics` (#BL-Q1, hvilke løft der får en række)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff-block-lifts.md`
- **Status:** `[LUKKET 2026-08-19 — ejerens valg: KUN DOWN, implementeret]`. Et flat løft får ingen række; `tally` tæller det stadig. Listen er dermed en delmængde af dommen frem for hele dens ikke-progredierende halvdel — den siger hvad der falder, ikke hvad der ikke steg. Rettet i `BlockOutcome.fallRank`. **Bemærk at den tidligere status her sagde "beholdt som bygget"; det var min fejllæsning af et "LAD STÅ", som ejeren derefter omgjorde.**
- **Tvetydighed:** Kun `down`, eller også `flat`? Dommen nævner begge.
- **Autonom Beslutning:** **Begge.** Listen er præcis de løft dommen tæller som flat eller down.
- **Fravalgte alternativer:** **Kun `down`.** Fravalgt fordi det efterlader PR-14's egen fejl på den
  anden halvdel af sætningen: løfteren læser "1 flat", finder intet navn, og skal stadig til
  Exercise-fanen. Et plateau er desuden det sted en løfter ændrer noget — det er ikke et mildere
  problem, det er et andet.
- **Begrundelse:** Ændrer hvad kortet siger, og er derfor markeret. Invarianten er skrevet ind i
  koden frem for kun her: `BlockOutcomeLoader` springer navneopslaget over når `flat + down == 0`,
  så listen ikke kan komme til at rumme andet end det dommen talte.
- **Konsekvens:** Kortet bliver længere når noget er galt og præcis lige så langt som før når intet
  er (AC4). Skal det snævres til `down`, er det den ene betingelse og `fallRank`'s PLATEAU-gren.

---

## [2026-08-17] - Ejerbeslutning for skærm: `analytics` (#BL-Q2, altid synlig frem for foldet)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff-block-lifts.md`
- **Status:** `[LUKKET 2026-08-19 — ejerens valg: FOLDET, implementeret]`. Listen ligger bag en 48dp-række der siger "N lifts falling" med en chevron; foldet som udgangspunkt. Tallet svarer på "hvor mange" uden et tryk, så trykket kun handler om "hvilke". **Samme rettelse som ovenfor: den tidligere status sagde "beholdt som bygget" og var forkert.**
- **Tvetydighed:** Altid synlig eller sammenfoldet? Kortet har netop fået fire rækker, og en
  permanent liste kan gøre det langt.
- **Autonom Beslutning:** **Altid synlig, uden loft på antallet, sorteret værst først.**
- **Fravalgte alternativer:**
  - **Sammenfoldet bag et tryk.** Fravalgt: PR-14 er en runde om at svaret findes og ikke når frem.
    Et tryk er billigere end en tur til Exercise-fanen, men det er stadig den samme form for svar.
  - **Et loft på fx fem rækker med "+N more".** Fravalgt, og det er det tætteste opkald her: et
    loft gør præcis kortet kortere i det tilfælde hvor der er mest at sige, og "+9 more" sender
    løfteren tilbage til fanen listen skulle spare ham for. Handoffen kræver at et loft begrundes;
    dette er begrundelsen for ikke at sætte et.
- **Begrundelse:** Listen findes kun når noget ikke progredierer, så dens længde ER antallet af ting
  der skal handles på. Rækkerne er 48dp (`SecondaryActionHeight`), så ejerens eget program med to
  ikke-progredierende løft koster 96dp; det målte værste tilfælde i evidensen (15 af 22, 1 flat, 6
  down) ville koste syv rækker.
- **Konsekvens:** Whole Body-fanen åbner længere i en dårlig blok end i en god. Vil ejeren have det
  foldet, er det en `expanded`-state omkring `blockLifts.forEach` og intet andet.

---

## [2026-08-17] - Ejerbeslutning for skærm: `analytics` (#BL-Q3, SLOWING og REGRESSING i listen)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff-block-lifts.md`
- **Status:** `[LUKKET 2026-08-19 — ejer-review, beholdt som bygget]` — rundens vigtigste. Ejeren beholdt ét ord: rækken siger `down`, samme tre ord som linjen.
- **Tvetydighed:** Dommen slår `SLOWING` og `REGRESSING` sammen under "down". Skal rækkerne skille
  dem, når de taler om ét løft ad gangen?

**Den lukkede post dækker den ikke, og det er hele spørgsmålet.** `#PR-04, kategorierne` er
`[LUKKET 2026-08-17 — behold tre ord]`, og dens egen begrundelse for at forkaste et fjerde ord er
scoped: *"det deler en forskel op som løfteren ikke kan handle på ved program-niveau, og det er det
niveau linjen taler på."* En liste taler på løft-niveau. Argumentet transporterer altså ikke af sig
selv — men beslutningen er stadig ejerens, ikke builderens, fordi den afgør hvad appen fortæller om
et løft.

- **Autonom Beslutning:** **Rækken siger `down`, samme tre ord som linjen.** `BlockLift.status`
  bærer stadig `SLOWING` og `REGRESSING` hver for sig; det er kun etiketten der slår dem sammen.
- **Argumentet FOR at skille dem** (skrevet frem, jf. handoffens krav om begge veje): forskellen er
  målbar og ikke kosmetisk — `SLOWING` er volumen under −5 % eller 1RM under −2,5 %, `REGRESSING`
  er −10 % / −5 % (`AnalyticsRepository.kt:149-154`). På løft-niveau er det forskellen på "bremser
  op" og "går baglæns", og en løfter der skal vælge hvilket af tre løft han ændrer først, kan bruge
  den. Rækkefølgen bruger den allerede: regressioner står øverst.
- **Argumentet IMOD, og det der vandt:** listen er dommens udfoldning, ikke en anden dom. Siger
  linjen "1 down" og rækken "slowing", skal løfteren selv oversætte mellem to ordforråd på ét kort —
  og et fjerde ord under en linje ejeren netop har lukket med "behold tre ord" ville omgøre den
  lukning uden at nogen havde besluttet det.
- **Begrundelse:** Ordene er nu defineret ÉT sted (`BlockLift.label`, ved siden af `tally`s egen
  optælling), så de to ikke kan drive fra hinanden — husregel 6.
- **Konsekvens, og hvad omgørelsen koster:** rækkefølgen er allerede den ejeren ville få, og
  dataene er der. At skille dem er `BlockLift.label`'s `when` — én linje — plus at rette
  `BlockLiftsTest`s assertion om at de deler ord. **Ingen ny beregning, ingen ny forespørgsel, og
  `BlockOutcome.line`/`tally` rører det ikke.**

---

## [2026-08-17] - Ejerbeslutning for skærm: `analytics` (#BL-Q4, rækken kan trykkes på)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff-block-lifts.md`
- **Status:** `[LUKKET 2026-08-19 — ejer-review, beholdt som bygget]`. Trykket bliver: rækken vælger løftet og skifter til Exercise-fanen.
- **Tvetydighed:** Skal et navn kunne trykkes på? Handoffen kalder det den fulde version og
  tillader at det udskydes som kandidatfund.
- **Autonom Beslutning:** **Ja.** Rækken vælger løftet og swiper til Exercise-fanen — samme gestus,
  samme kode som `RecentPrsCard`s rækker på samme fane (A3 + A15).
- **Er det i strid med en truffet beslutning? Nej, og det er efterprøvet frem for antaget.** Den
  stående regel *"Coach corner er kun til info… Der skal ikke være noget trykbart"* er scoped til
  Coach's Corner på Exercise-fanen. `RecentPrsCard` ligger på Whole Body og har været trykbar siden
  A3. Den anden stående regel — at ét løfts regression ikke må udløse en programbred deload —
  handler om en blok-ændrende handling; her går bevægelsen den modsatte vej, fra det programbrede
  til det enkelte løft, og ændrer intet.
- **Fravalgte alternativer:**
  - **Ikke-trykbare rækker.** Fravalgt: navnet uden vejen dertil er et halvt svar, og vejen findes
    allerede to kort længere nede på samme fane.
  - **En egen navigation frem for tabskiftet.** Fravalgt: hvert kort på Exercise-fanen er allerede
    downstream af `_selectedExercise`, så der er ikke noget andet at route til.
- **Konsekvens:** Lambdaen er nu defineret ét sted i `AnalyticsScreen` og bruges af begge kort;
  to kopier ville være husregel 6's fælde. Rullet tilbage er det `onSelectLift = {}` og
  `clickable` af rækken — og så skal 48dp-højden genovervejes, for den er der som trykmål.

---

## [2026-08-29] - Ejerbeslutninger for skærm: `analytics` (impeccable-scan 2026-08-29)

Kilde: `docs/analytics/impeccable-scan-2026-08-29.md`. Fire fund behandlet; resten af scannet
(C-2, AD-1, A-4, C-3, T-1) er uden for denne rundes scope og urørt.

### C-1 — Back-pilen fjernes (P2)

- **Ejerens beslutning:** Analytics er en top-level bundnav-fane (`rootDestination`). De øvrige fire
  faner har ingen back-pil; Analytics må heller ikke have en. Pilen fjernes.
- **Hvad der ændres:** `onBack`-parameteren fjernes fra `AnalyticsScreen`, og
  `onBack = { navController.popBackStack() }` fjernes i `TrainingProgramNavHost.kt`. Topbaren falder
  tilbage på `CompactIndustrialTopBar`'s default (`onBack = null`), som renderer "IL"-logoet — samme
  udseende som de øvrige fire faner.
- **Fravalgt:** at beholde pilen som "back to Log". Bunden når allerede Log på ét tryk, og en
  top-level destination der reklamerer med "Back" er off-spec.
- **Status:** `[EJER-BESLUTTET]`

### A-2 — "+ LOG" (28dp) og kropsvægt-steppers (36dp) beholdes compact (P2)

- **Ejerens beslutning:** `+ LOG` (`AnalyticsScreen.kt`, `height = 28.dp`) og kropsvægt-steppers i
  `LogBodyweightSheet.kt:236` (`height = 36.dp`) beholdes compact. Bevidst undtagelse fra
  48dp-touch-target-standarden, samme kategori som gitter-cellerne i Program Builder.
- **Ingen kodeændring.** Posten findes for at en senere runde ikke "retter" dem op til 48dp uden at
  have set denne beslutning.
- **Status:** `[LUKKET 2026-08-29 — bevidst undtagelse, ejerens valg]`

### A-1 — Vico-grafernes datapunkter: touch-only for skærmlæsere (P2) — DEFERRED

- **Begrænsning:** De fire grafer bærer hver en `contentDescription`-summary, men de enkelte
  datapunkter nås ikke af en skærmlæser — Vico håndterer touch selv, og markøren er touch-only.
- **Beslutning:** `DEFERRED`. En løsning kræver en `semantics`-ledsager eller et per-punkt-API som
  Vico ikke leverer — et selvstændigt spor, ikke en del af denne runde.
- **Status:** `DEFERRED`

### `AnalyticsViewModel` — ingen egen testklasse — DEFERRED

- **Beslutning:** `DEFERRED`. 1245 linjer, 9 konstruktørafhængigheder, ~16 eager flows. At dække
  `combine`/`flatMapLatest`/`debounce`-pipelinen er et stort selvstændigt spor (testinfrastruktur,
  fixtures), uden for scope.
- **Status:** `DEFERRED`
