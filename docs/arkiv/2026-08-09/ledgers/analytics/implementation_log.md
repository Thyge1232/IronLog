# Implementation log

---

## [2026-09-02] - Intelligent kropsvægts-interpolering for PRs (#F-1-BW-INTERPOLATION)

- **Kilde:** Brugerens godkendte specifikation (Mulighed B) / Relative Strength Domain Integration
- **Status:** `IMPLEMENTED`
- **Severity:** Feature / Domain Logic
- **Problem:**
  - Historiske eller nylige PRs manglede ofte direkte `bodyweightKg` på selve `SetRow`, hvilket medførte at `bodyweightMultiple` var `null` i `RecentPrsCard` og analytics, selvom brugeren havde logget indvejninger omkring tidspunktet.
  - Manglende reaktiv kobling mellem nye indvejninger og PR-kalkulationen betød, at en ny indvejning via `+ LOG` eller survey ikke opdaterede PR-kortets relative styrke (`x.xx BW`) uden genstart af appen.
- **Tilvalgt løsning:**
  - `PrCalculator.kt`:
    - Udvidet `findPrs` med `weighIns: List<BodyweightReading> = emptyList()`, `maxGapDays: Long = 21L`, `carryForwardDays: Long = 7L`.
    - Implementeret `resolveBodyweightOn(date, sortedMeasured, maxGapDays, carryForwardDays)`:
      - Direkte `row.bodyweightKg` på `SetRow` har altid forrang.
      - Manglende kropsvægt interpoleres lineært mellem to vejninger hvis spændet er <= `maxGapDays` (21 dage). Huller > 21 dage afvises (returnerer `null`).
      - Seneste vejning føres frem (carry-forward) op til `carryForwardDays` (7 dage) for friske PRs; afvises efter 7 dage.
      - Efterfølgende ny indvejning opgraderer automatisk carry-forward til præcis lineær interpolation.
      - Målinger på selve dagen anvendes direkte; flere målinger samme dag midles.
  - `AnalyticsViewModel.kt`:
    - `loadPrs()` lytter nu reaktivt på `analyticsRepository.getBodyweightInRange(LocalDate.of(2000, 1, 1), LocalDate.now().plusDays(1))`.
    - Ved hver flow-emission hentes PR-kandidaterne og `_allPrs.value = withContext(defaultDispatcher) { PrCalculator.findPrs(bests, weighIns) }` opdateres, hvilket via `setupPrFlow()` øjeblikkeligt reflekterer de opdaterede kropsvægte og BW-multipler i UI.
  - `PrCalculatorTest.kt`:
    - Tilføjet 8 enhedstests der dækker forrang af SetRow-kropsvægt, lineær interpolation, afvisning ved huller > 21 dage, carry-forward inden for 7 dage, afvisning af carry-forward > 7 dage, opgradering fra carry-forward til lineær interpolation ved efterfølgende vejning, eksakt match og dags-gennemsnit.
  - `AnalyticsViewModelTest.kt`:
    - Tilføjet test `loadPrs reactively recalculates PRs with bodyweight when new weigh-in is emitted` der beviser den reaktive opdatering af `bodyweightMultiple` i `recentPrs`.
- **Filer ændret:**
  - `app/src/main/java/com/example/mymenuapp/domain/PrCalculator.kt`
  - `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsViewModel.kt`
  - `app/src/test/java/com/example/mymenuapp/domain/PrCalculatorTest.kt`
  - `app/src/test/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsViewModelTest.kt`
- **Verifikation:**
  - `./gradlew testDebugUnitTest --tests "*PrCalculatorTest*" --tests "*Analytics*"` PASS (107 tests).
  - `py tools/detect_antipatterns.py` PASS (100% clean).
  - `git status -- app/src/test/screenshots/` 0 ændrede goldens.

---

## [2026-09-02] - Fjernelse af Emoji/Trophy ikoner (#D-1-NO-EMOJI)

- **Kilde:** Ejerbeslutning / Impeccable Craft Floor & The Heavy Forge Console
- **Status:** `IMPLEMENTED`
- **Severity:** Minor / Visual Polish
- **Problem:**
  - `RecentPrsCard` i AnalyticsScreen viste `Icons.Default.EmojiEvents` foran hver PR-række, hvilket stred imod den rå, industrielle æstetik (The Heavy Forge Console / no-emoji design principle).
  - `StatTile` i `WorkoutSessionComponents.kt` viste `Icons.Default.EmojiEvents` ved `highlight = true` (PR opnået).
- **Tilvalgt løsning:**
  - `AnalyticsScreen.kt`: Fjernet `Icon(imageVector = Icons.Default.EmojiEvents, ...)` og efterfølgende `Spacer(Modifier.width(10.dp))` i `RecentPrsCard`, så rækken starter direkte og rent med `Column(Modifier.weight(1f))`. Fjernet ubrugt import `Icons.Default.EmojiEvents`.
  - `WorkoutSessionComponents.kt`: Fjernet `if (highlight) { Icon(imageVector = Icons.Default.EmojiEvents, ...) Spacer(...) }` fra `StatTile`, så stat-tile står rent med grøn fremhævet typografi uden unødvendige dekorationer. Fjernet ubrugt import `Icons.Default.EmojiEvents`.
- **Filer ændret:**
  - `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsScreen.kt`
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionComponents.kt`
- **Verifikation:**
  - `py tools/detect_antipatterns.py` PASS (0 anti-patterns, 100% clean).
  - `./gradlew testDebugUnitTest --tests "*Analytics*" --tests "*WorkoutSession*"` PASS.

---

## [2026-09-02] - Impeccable Audit Follow-up: P2 Accessibility & Touch Targets (#A-2)

- **Audit-kilde:** `docs/analytics/impeccable-scan-2026-09-02.md`
- **Status:** `IMPLEMENTED`
- **Severity:** P2 (Minor / Accessibility)
- **Problem:**
  - `RelativeStrengthCard` tom tilstand og med data brugte `IronLogTertiaryButton(height = 28.dp)` til `+ LOG` knappen uden udvidet touch container.
  - `LogBodyweightSheet` hurtig-steppere `[-1.0]`, `[-0.1]`, `[+0.1]`, `[+1.0]` var 36dp høje uden explicit 48dp touch-flade og manglede udtømmende skærmlæserbeskrivelse.
- **Tilvalgt løsning:**
  - `AnalyticsScreen.kt`: Både den tomme tilstands og den databærende `RelativeStrengthCard` `trailing` har fået `IronLogTertiaryButton` wrappet i `Box(modifier = Modifier.defaultMinSize(minWidth = SecondaryActionHeight, minHeight = SecondaryActionHeight), contentAlignment = Alignment.Center)`, så touch target er mindst 48×48dp (`SecondaryActionHeight`), mens den visuelle knaphøjde bevares på 28dp.
  - `LogBodyweightSheet.kt`: Stepper-rækken har fået `.heightIn(min = SecondaryActionHeight)` og hver knap er pakket i `Box(modifier = Modifier.weight(1f).heightIn(min = SecondaryActionHeight), contentAlignment = Alignment.Center)`. Derudover har hver stepper fået beriget `contentDescription` via `Modifier.semantics { contentDescription = "Increase/Decrease bodyweight by X.X kg" }`.
- **Filer ændret:**
  - `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsScreen.kt`
  - `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/LogBodyweightSheet.kt`
  - `app/src/test/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsAccessibilityTest.kt` (ny test)
- **Verifikation:**
  - `AnalyticsAccessibilityTest` PASS.
  - `./gradlew testDebugUnitTest --tests "*Analytics*"` PASS.
  - `py tools/detect_antipatterns.py` PASS (100% clean).

---

## [2026-08-13] - Runde 3, del 2: `analytics` (#R2) — ét loft, men kun på PR-tallet

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v2)
- **Status:** `PARTIAL` — bevidst, efter ejerbeslutning truffet midt i implementeringen
- **Severity:** Major

### Scopet blev ændret undervejs, og hvorfor

Planen var ét loft på 12 reps for alt estimeret: PR-tallet, kurven, striben, Form Gap og
stagnations-sammenligningen. Ejeren godkendte den plan.

Da koden var skrevet, regnede jeg konsekvensen efter på ejerens egne tal frem for at aflevere den
uset. **Crunches ville gå fra otte punkter på kurven til to** — løftet programmeres på 17–20 reps,
så næsten hver session ville forsvinde. Det samme ville ramme lægge og mavearbejde.

Da jeg oprindeligt beskrev bivirkningen, sagde jeg "et løft der **udelukkende** køres over 12 reps
mister sin kurve". Det var for snævert. Virkeligheden er at et løft der køres *overvejende* over
loftet mister det meste af sin historik. Forelagt det valgte ejeren: **loftet gælder kun
PR-tallet; kurven beholder alle sine punkter.**

### Tilvalgt løsning

**Med loft — PR-siden:**

- `getActualPR` trin 2 går fra `reps in 2..5` til `2..E1RM_RELIABLE_REP_CEILING`. Trin 1, den ægte
  single, er urørt: en single er en målt PR, ikke et estimat.
- Trin 3 er fjernet. Den faldt tilbage på `getMaxEstimated1RM` — den lagrede kolonne, uden loft og
  uden vindue — og det var den vej der gjorde et 13-reps-sæt til den "135,1 kg" kurven blev målt
  imod. Returnerer nu `null`; kaldstedet falder allerede tilbage på kurvens eget maksimum.
- **`getMaxEstimated1RM` er slettet.** Den havde ingen andre kaldere, og en garanti i typesystemet
  er bedre end en garanti i en test.

**Uden loft — men rettet på anden vis:**

- Dagens repræsentative sæt vælges nu i Kotlin med `OneRMCalculator`, ikke i SQL ved at rangordne
  på den lagrede `estimated1RM`. Det var to tal til ét formål: udvælgelsen brugte kolonnen, mens
  `toSession1RMPoints` én kaldstak væk indledte med at nægte at stole på den.
- `DailyRawSet` bærer ikke længere kolonnen. Den kan ikke læses på denne sti mere, heller ikke ved
  et uheld. Testhjælperens gamle fælde — `estimated1RM = 0.0`, så en regression ville kollapse
  hver stagnationstest — er dermed blevet strukturel.
- De to DAO-forespørgsler hedder nu `getCompletedSetsSince` og `getAllCompletedSets`, fordi de
  returnerer hvert sæt og ikke længere dagens ene topsæt. En funktion der hed `getDailyTopSets` og
  returnerede alt ville være en løgn.

### Konsekvens ejeren skal kende

Med loft på den ene side af subtraktionen og ikke på den anden **kan kurven nu plotte et punkt
over PR-linjen.** For Hip Abduction er dagens repræsentant den 11. august 13-reps-sættet (135,1),
mens `getActualPR` højst kan nå 11-reps-sættet (123,8). `atPr` er `gap <= 0.05`, så kortet vil
skrive "At PR" mens prikken sidder over den stiplede PR-linje.

Det er ikke en fejl i implementeringen; det er den valgte models pris. Det bør op som eget ID.

### Verifikation

`cleanTestDebugUnitTest` + `testDebugUnitTest` + `assembleDebug` — **662/662**, baseline opdateret.

Bygget i et **isoleret worktree**, ikke i arbejdstræet: den anden agent havde `AiExportScreen.kt`,
`AiExportViewModel.kt` og `ChipColors.kt` i gang, og deres redigering brød kompileringen med
`Unresolved reference 'SlateGray'` og `'LocalConfiguration'`. Ingen af de filer er mine. For at
kunne sige noget sandt om min egen ændring blev kun mine fire filers diff anvendt oven på HEAD i
et rent træ og bygget der.

### Fravalgte alternativer

- Loft på kurven med forklaret tom tilstand: ejerens oprindelige valg, omgjort da tallene forelå.
- Markere over-loft-punkter frem for at fjerne dem: efterlader et tal appen ikke tror på, på
  skærmen, og kræver at kortet forklarer to slags prikker.
- Kun rep-loft i SQL uden Kotlin-udvælgelsen: havde efterladt udvælgelsen på den lagrede kolonne.

### Resterende risiko

- "At PR" over PR-linjen, som beskrevet. Nyt ID.
- Stagnations-sammenligningen får den nye udvælgelse, men ikke loftet. Kommentaren i
  `detectStagnation` siger den deler grundlag med styrkegrafen — det passer stadig, netop fordi
  kurven ikke fik loft.
- Ikke set på enheden.

---

## [2026-08-13] - VERIFICERET på enheden: `analytics` (#R1, #Q1)

Bygget og installeret fra et **rent worktree** på `078e84a`, ikke fra arbejdstræet: den anden
agent havde ti kildefiler i gang, heriblandt `Theme.kt` og numpad'en, og en build herfra ville
have lagt deres halvfærdige arbejde på ejerens telefon. Appen på enheden er præcis den commit.

**R1: PASS.** Sessions-striben for Hip Abduction leder nu med `82.5 x 13 @8.0 · e1RM 135.1` —
sessionen fra 11. august, som slet ikke fandtes på skærmen før. Derefter `80 x 10 · 115.2`
(3. aug) og `75 x 10 · 108.0` (26. juli). Før rettelsen var de tre fliser 3. aug / 26. juli /
18. juli. Den tabte session er tilbage, og rækkefølgen bekræfter at det er den nyeste dag der
kom med — ikke en tilfældig ekstra.

- **Evidens:** `screenshots/analytics-r1-efter-fase5.png`, `dump-r1-efter.xml`

**Q1: lukket af ejeren.** Jeg nåede ikke at fotografere "At PR"-tilstanden — den burde være nåelig
nu, fordi latest og PR begge er 135,07 for netop dette løft, hvilket er en konsekvens af R1 — men
enheden blev taget i brug midt i kontrollen. Ejeren har efterfølgende erklæret Q1 done.
Kontrastmålingen står uændret: 3,30:1 → 7,13:1 i lyst tema, 5,28:1 → 9,99:1 i mørkt.

**Ikke fanget, og det skal siges:** den capture jeg tog i det øjeblik viste ejerens launcher og
ikke appen. Den er slettet frem for at ligge i evidensmappen under et navn der lover noget andet.

---

## [2026-08-13] - Runde 3: `analytics` (#R1, #Q1, #Q2)

### R1 — vinduets længde blev udledt to steder, og de var uenige

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v2)
- **Status:** `IMPLEMENTED` — ikke verificeret på enheden endnu
- **Severity:** Critical

**Diagnosen, med data.** Ejeren gav lov til en read-only kopi af databasen; den blev læst med
Pythons sqlite3 og slettet igen. Den 11. august har Hip Abduction tre completed sæt: 82,5 × 13,
× 10 og × 11. Appens egen `getDailyTopSets`-forespørgsel, kørt uændret mod kopien, returnerer
**fire** rækker for det 4-ugers vindue — inklusive 11. august. SQL'en og dataene var i orden.

Fejlen lå i `StrengthTrend.compute`. `startDate` kommer snappet tilbage til foregående mandag, så
"4 uger" er 28 dage kun når i dag er en mandag — den 13. august, en torsdag, er vinduet 31 dage.
Beregneren udledte sin egen grænse som `periodWeeks * 7` = 28, og guarden
`dayIndex !in 0f..periodDays` smed derfor alt efter dag 28 væk. 11. august er dag 29.

**Det var ikke ét løft.** Det var de sidste 0–6 dage af ethvert ikke-årligt vindue, for hver
eneste øvelse, med hullets bredde bestemt af ugedagen. På en mandag stemmer de to udtryk, og alt
ser rigtigt ud — derfor overlevede den.

Den forklarer også hele talgåden på skærmen: kurvens seneste punkt blev 3. august (115,2), mens
`getActualPR` — som hverken har vindue eller rep-loft, og faldt igennem til `getMaxEstimated1RM` —
hentede 135,07 fra 13-reps-sættet den 11. august. "19.8 kg from PR" var differencen mellem en
session skærmen udelukkede og en den beholdt.

- **Tilvalgt løsning:** grænsen udledes af vinduet: `ChronoUnit.DAYS.between(startDate, today)`.
  Rettet seks steder, fordi udtrykket var kopieret seks gange:
  `StrengthTrend`, `FormGapCalculator`, `ReadinessTrend`, og aksens `getMaxX` i Strength-,
  Fatigue- og Readiness-kortet.
- **Hvorfor også kortene:** rule 12. Havde jeg kun rettet beregnerne, ville de nye punkter ligge
  uden for aksens `(periodDays - 1)` og aldrig blive tegnet — fejlen ville være flyttet fra
  dataene til aksen uden at nogen kunne se det. `- 1` er også væk: serien og aksen bruger nu
  samme tal.
- **Fravalgte alternativer:** at rette `StrengthTrend` alene (havde efterladt Form Gap og
  Readiness med samme hul); at sende en `endDate` ind (beregnerne har allerede `today` som
  parameter, netop for at kunne testes uden kalenderen).
- **Volume-kortet er IKKE rørt.** Dets serie aggregeres pr. uge i SQL og har ingen dag-guard, så
  den fejler ikke. Dets akse beholder `periodWeeks * 7`, fordi de fire ugentlige søjler netop
  udfylder 28 dage; at udvide den ville efterlade en tom plads til den indeværende uge, som
  kortet bevidst ikke plotter.
- **Testændring:** tre tests fastholdt fejlen. `sessions past the end of the window are dropped`,
  `the session list covers the same window as the scatter` og readiness-pendanten kaldte alle
  `compute` uden `today` og antog i deres kommentarer at "4 weeks = 28 days" — altså præcis den
  antagelse der var forkert. De giver nu `today` eksplicit, hvilket også tager dem af kalenderen.
  Ny regressionstest: `a session in the window's Monday-snapped tail is plotted`.
  **Baseline 660 → 661.**
- **Acceptkriterier adresseret:** kurven og striben viser sessionen; udvælgelse og visning bruger
  samme vindue; regressionstest findes.
- **Filer ændret:** `StrengthTrend.kt`, `FormGapCalculator.kt`, `ReadinessTrend.kt`,
  `AnalyticsScreen.kt`, `OneRmTrendCalculatorTest.kt`, `ReadinessTrendCalculatorTest.kt`,
  `docs/baseline.md`
- **Verifikation:** `cleanTestDebugUnitTest` + `testDebugUnitTest` + `assembleDebug` — 661/661.
- **Resterende risiko:** kurven viser nu flere punkter end før i højre side. Det er hensigten, men
  det er en synlig ændring, og den skal ses på enheden før ID'et lukkes. Form Gap og Readiness
  får samme udvidelse uden at nogen har bedt om det for dem — det er samme defekt, men det er
  værd at kigge på begge kort i REVIEW.
- **Bemærkning til revieweren:** dette er A12's underliggende forhold. Runde 1 fandt at "4 weeks"
  dækker 31 dage, kaldte det en label-uoverensstemmelse, rettede topbjælken og skrev eksplicit i
  loggen at det underliggende ikke var rettet. Det var ikke kosmetik.

### Q1 — "At PR"-teksten

- **Status:** `IMPLEMENTED` — tilstanden er ikke fremkaldelig i ejerens data, se v2
- **Severity:** Major
- **Tilvalgt løsning:** `signalPalette(SUCCESS).onTint` i stedet for `.base` på
  `AnalyticsScreen.kt:765`. Målt: 3,30:1 → 7,13:1 i lyst tema, 5,28:1 → 9,99:1 i mørkt. Kravet er
  4,5:1, fordi `labelMedium` er 12sp og SemiBold ikke når WCAG's undtagelse for stor tekst.
- **Fravalgte alternativer:** at hæve tekststørrelsen til 14sp fed for at ramme undtagelsen —
  ville ændre kortets hierarki for at undgå en farverettelse på én linje.
- **Kontrolleret og bevidst urørt:** `:782` og `:830` bruger stadig `.base`. De farver et
  legende-mærke og en graflinje — mærker, ikke tekst — hvilket er hvad `base` er dokumenteret til.
  `LegendItem` farver ikke sin tekst og arver `onSurface`.
- **Filer ændret:** `AnalyticsScreen.kt`

### Q2 — A16 og A17 markeret som afløst

- **Status:** `IMPLEMENTED` (kun dokumentation)
- Begge poster har nu `SUPERSEDED BY #A18` med en linje om hvad der forsvandt. Posterne er
  bevaret: begrundelsen for den oprindelige beslutning er stadig den bedste forklaring på hvorfor
  problemet fandtes.

### Ikke rørt i denne runde

- **R2** (fire rep-populationer): holdt tilbage. Rep-loftet skal ind i `getDailyTopSets`, som også
  fodrer periodesammenligningen bag stagnations-detektionen i `AnalyticsRepository:475`. Det
  ændrer hvad appen fortæller løfteren og skal ikke ride med på en bugfix. En del af det R2 skulle
  rydde op i, viste sig desuden at være R1.
- **R4** (kant-fadet): den anden agent lægger `scrollAwareFadeEdges` om fra brøkdel til dp lige nu,
  med målinger fra log-skærmen. Samme funktion, samme defekt. Verificér mod deres ændring frem for
  at bygge en anden rettelse i samme fil.
- **R3**: afventer ejerens svar på om e1RM tæller som kritisk tal.

---

## [2026-08-12 22:43] - Fase 4: `analytics` (#A18) — Sessions bliver en vandret stribe

Dette **erstatter A16 og A17** fra fase 2. Læs denne post først; de to nedenfor beskriver et layout
der ikke findes længere.

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v1)
- **Status:** `IMPLEMENTED` + `VERIFIED` (ét screenshot; enheden blev derefter givet tilbage)
- **Ejerbeslutning:** vandret stribe, valgt frem for "Show all"-knap, rækker-som-lazy-items og egen skærm.
- **Baggrund:** ejeren spurgte om kortet ikke kunne scrolle. Lodret scroll inde i en lodret side blev frarådet — `verticalScroll` komponerer alle børn præcis som en `Column`, så kappet ville stå tilbage, og en fuldbreddes indre lodret scroller fanger sidens gesture. Vandret er den sikre indlejring: Compose deler gesten efter akse.
- **Tilvalgt løsning:** `LazyRow` af fliser à 104 dp (`SessionTileWidth`), fire linjer pr. flise — dato, topsæt, RPE, "e1RM 72.0" — med `scrollAwareFadeEdges` mod kortfladen.
- **Konsekvenser:**
  - **Kappet er fjernet helt.** `SESSION_LIST_LIMIT` er slettet som død kode. En `LazyRow` virtualiserer, så et år koster det samme som fire uger. Det lukker A18 uden en "vis flere"-knap.
  - **A16 rullet tilbage.** Kolonneoverskrifterne "RPE"/"e1RM" gav kun mening over en lodret tabel. Enheden er i stedet flyttet ind i flisens egen tekst, hvor den gentages pr. flise — det er prisen for at hver flise kan læses alene, og alternativet var at lade farven bære "estimat", altså kulør som eneste kanal.
  - **A19 vendt om.** Reglen er den samme — vis tallet kun når listen ikke selv kan vise det — men svaret blev det modsatte: striben viser tre fliser ad gangen uanset periode, så totalen er aldrig aflæselig af det synlige. Derfor står "8 sessions" nu altid.
  - **A17 overflødig.** Rækkehøjden findes ikke mere; `SessionRowHeight` er blevet til `SessionTileWidth`.
- **Verifikation:** build + 660/660 + `assembleDebug`. Installeret og fotograferet: `analytics-sessions-stribe-efter-fase4.png` viser 10 Aug / 8 Aug / 2 Aug, nyeste først, "8 sessions" i overskriften, og hele kortet plus Form Gap-kortet plus starten af Volume på én skærm.
- **Filer ændret:** `AnalyticsScreen.kt`
- **Resterende risiko / nyt fund:** kant-fadet (14 % af bredden) lander midt i tredje flises cifre — "47.5 x **17**" og "e1RM 77.**8**" toner ud. Det signalerer korrekt at der er mere, men det er et tal der falmer frem for et mellemrum. Ikke rettet; kræver enten smallere fade eller en flisebredde der lader tredje flise slutte før kanten.
- **Ikke verificeret:** striben er kun set med otte sessioner. Adfærden ved ~99 fliser på 1-års-perioden er læst, ikke set.

---

## [2026-08-12 22:20] - VERIFIED på enheden: `analytics` (fase 1)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v1)
- **Hvad der blev gjort:** Ny debug-build installeret over den kørende app (`installDebug` — ingen signaturkonflikt, data bevaret, ingen afinstallation). Otte efter-screenshots og fem UI-dumps hentet. Skærmen ført tilbage til udgangspunktet: lyst tema, Exercise-fanen, Crunches, toppen.
- **Status pr. ID:**

| ID | Resultat | Bevis |
| --- | --- | --- |
| A1 | `PASS [UMÅLT PÅ SKÆRM]` for 3–7 % og >7 % | SUCCESS-grenen fotograferet og probet (`#166534`). WARNING-grenen findes ikke i ejerens data — fire løft prøvet, alle under 3 %. Tokenet `#92400E` er probet på samme skærm i verdict-overskriften |
| A2 | `PASS` | "Tonnage ▲", 64 dp i en ~104 dp tile, ingen ellipsis |
| A3 | `PASS` | Klikbar node pr. PR-række, 328×48 dp; tryk lander på Hack Squat på Exercise-fanen |
| A4 | `PASS` (kildelæsning) | Ingen danske strenge tilbage i skærmens semantik |
| A5 | `PASS` | `#166534` 7,13:1 lys, `#4ADE80` 9,99:1 mørk, `#991B1B` 8,31:1 for DANGER |
| A8 | Ikke set | "Avg vs plan" viste ikke et nul-delta i denne kørsel |
| A9 | Ikke set | Samme kort; tilstanden kom ikke frem |
| A10 | `PASS` | Kortet er titel + én sætning + "Show chart" (86×48 dp) |
| A11 | `PASS` | Hip Abduction og Seated Calf Raise står én gang hver mod to før |
| A12 | `PASS` | Undertitlen er "Jul 13–Aug 12" |

- **Hul lukket undervejs:** Sessions-kortet, som aldrig blev fanget i før-runden, er nu fotograferet (`analytics-exercise-sessions-efter-fase1.png`).
- **Nyt fund, se A15 nedenfor.**
- **Ikke verificeret:** A8 og A9 kræver at RPE-afvigelsen er nul og at delta-tilen har data — ingen af delene var fremme. Begge er rene formateringsændringer verificeret ved læsning.

---

## [2026-08-12 22:27] - Fase 2: `analytics` (#A15, #A16, #A17)

Alle tre implementeret, installeret og verificeret på enheden. Skærmen stillet tilbage: lyst tema,
Exercise-fanen, Crunches, toppen.

### A15 — drill-down lander i toppen

- **Status:** `IMPLEMENTED` + `VERIFIED`
- **Tilvalgt løsning:** `LazyListState` hejst pr. fane (to separate instanser) og `scrollToItem(0)` på Exercise-fanens state ved drill-down. Kun der — en almindelig swipe mellem faner beholder sin position, hvilket er korrekt: det er navigation, ikke en anmodning om et andet emne.
- **Fravalgte alternativer:** Én delt `LazyListState` for begge faner. Ville binde de to fanes scroll sammen, hvilket ingen af dem gør i dag.
- **Verifikation:** Exercise-fanen scrollet fire swipes ned, derefter tryk på Hack Squat-rækken → landede på Coach's Corner. Før landede samme tryk midt i Form Gap-kortet.
- **Evidens:** `analytics-pr-drilldown-efter-fase2.png`

### A16 — e1RM-kolonnen har et navn

- **Status:** `SUPERSEDED BY #A18` (var `IMPLEMENTED` + `VERIFIED`)
- **Q2:** kolonneoverskrifterne findes ikke længere. Fase 4 lagde kortet om til en vandret stribe, hvor en kolonneoverskrift ikke har noget at stå over; enheden ligger nu i flisens egen tekst. Posten bliver stående, fordi begrundelsen for at navngive e1RM stadig er den bedste forklaring på hvorfor problemet fandtes.
- **Problem:** "69.6" er `session.raw1RM` — den estimerede 1RM for sessionens topsæt, præcis det tal prikken i grafen ovenover er tegnet ud fra. Blå, uden label, og det eneste tal i rækken en læser ikke kunne udlede.
- **Tilvalgt løsning:** Én header-række for hele kortet med "RPE" og "e1RM" højrejusteret over deres kolonner. Dato og topsæt får ingen label.
- **Fravalgte alternativer:** Header over alle fire kolonner (tre labels der forklarer en dato, en vægt og et rep-tal for en styrkeløfter — rule 26); undertitel i stedet for header (læseren skal selv koble tekst til kolonne).
- **Verifikation:** "RPE" på `[706,679][827,719]` og "e1RM" på `[827,679][992,719]` — nøjagtig over `@8.0`- og værdikolonnen.
- **Evidens:** `analytics-exercise-sessions-efter-fase2.png`

### A17 — rækkehøjde 48 → 36 dp

- **Status:** `SUPERSEDED BY #A18` (var `IMPLEMENTED` + `VERIFIED`)
- **Q2:** der er ingen rækker mere. `SessionRowHeight` blev til `SessionTileWidth` da kortet blev en stribe.
- **Problem:** Rækkerne brugte `SecondaryActionHeight` (48 dp) — et touch target-token — på rækker der ikke kan trykkes på. Otte sessioner fyldte 384 dp af et indholdsområde på 565 dp.
- **Tilvalgt løsning:** Ny `SessionRowHeight = 36.dp` med en note om at den skal tilbage til `SecondaryActionHeight`, hvis rækkerne nogensinde gøres klikbare.
- **Verifikation:** Målt rækkeafstand på enheden: 753 → 852 → 951 → 1050 = **99 px = 36,0 dp**. Otte rækker gik fra 1056 til 792 px, altså 96 dp sparet — en fjerdedel, som forudsagt. Hele kortet er nu synligt på én skærm sammen med Form Gap-kortet under det.
- **Evidens:** `analytics-exercise-sessions-efter-fase2.png`

---

## [2026-08-12 22:27] - NYT: `analytics` (#A18)

- **Fundet under:** ejerens spørgsmål om 1-års-perioden.
- **Status:** `[LUKKET 2026-08-21 — A18 løst af den vandrette strimmel]`
- **Severity:** Low
- **Problem:** Sessionslisten er kappet ved 40 rækker, og overskriften siger "40 of 99". Der er ingen vej til de resterende 59. Kortets erklærede formål er "tallene bag grafen", men på et år plotter grafen hele året mens listen dækker de nyeste ~40 sessioner — for et løft trænet to gange om ugen er det de seneste fem måneder af tolv.
- **Hvorfor kappet findes:** kortet er ét `LazyColumn`-item, så hver række komponeres uanset om den er synlig. Kappet er en reel ydelsesgrænse, ikke et tilfælde — det skal ikke bare hæves.
- **Muligheder:** lade overskriften sige *hvilke* 40 og ikke kun hvor mange (fx den ældste viste dato), så man kan se hvor listen holder op i forhold til grafen; gøre kortet til sin egen skærm på lange perioder; gruppere pr. måned over et vist antal.
- **Anbefaling:** den billige og ærlige er den første. "40 of 99" siger hvor meget der mangler, ikke hvor snittet ligger.
- **Filer ændret:** Ingen.
- **Lukket 2026-08-21 — hverken anbefalingen eller nogen af de tre muligheder blev bygget. Kappet
  forsvandt i stedet, fordi kortet holdt op med at være en kolonne.** Statuslinjen stod `ÅBEN` i ni
  dage efter at problemet var væk — den fejlform CLAUDE.md § "Luk hovedbogen i SAMME commit"
  beskriver: posten skrives af den runde der FINDER problemet, aldrig af den der løser det.

  Søgningen, ikke konklusionen:

  - `grep -n "LazyRow" AnalyticsScreen.kt` → `:38` (import) og `:3337` (kaldet). Kortets rækker er
    nu `items(sessions.size)` på `:3350` inde i den `LazyRow`, med `SessionTileWidth = 104.dp`
    (`:3410`) pr. flise.
  - `grep -n "MaxSessions\|maxSessions\|\.take(\|dropLast\|coerceAtMost" AnalyticsScreen.kt` → ét
    hit, `:1589`, og det er en kommentar om årsaksens `coerceAtMost(11)` (regel 12), ikke om
    sessionslisten. **Der er intet kap tilbage at hæve.** De eneste forekomster af tallet 40 i
    filen er `:3289` og `:3322`, begge kommentarer der beskriver kappet i datid.
  - Koden siger det selv på `:3324`: *"A LazyRow fixes both. It virtualises — only the tiles on
    screen compose — so the cap is gone entirely and a year is as cheap as a month."*

  **Anbefalingen er dermed også afvist af noget stærkere end en beslutning:** den bad overskriften
  sige *hvilke* 40. `:3294-3296` vender det argument om — som strimmel viser kortet tre fliser ad
  gangen uanset periodens længde, så totalen kan aldrig udledes af det synlige, og tællingen vises
  derfor **altid**, ikke kun når der er kappet. Prisen står i kodens egen kommentar `:3334` og er
  ejerens valg: man kan ikke længere scanne en kolonne af e1RM-værdier ned ad siden.

  Se `#A17`, som er `SUPERSEDED BY #A18` af samme grund — `SessionRowHeight` blev `SessionTileWidth`.

---

## [2026-08-12 22:20] - NYT: `analytics` (#A15)

- **Fundet under:** verifikation af A3.
- **Status:** `LUKKET` — implementeret i fase 2, se ovenfor.
- **Severity:** Low
- **Problem:** Et tryk på en PR-række skifter til Exercise-fanen, men fanen beholder sin tidligere scroll-position. I testen landede trykket på Hack Squat midt i Form Gap-kortet — ikke ved Coach's Corner. Løfteren har lige valgt et nyt løft og ser først et kort langt nede i stakken for det løft.
- **Muligheder:** scrolle Exercise-fanen til toppen ved et drill-down (og kun der, så en almindelig swipe mellem faner beholder sin position); eller lade det være, fordi den bevarede position er korrekt for alle andre måder at skifte fane på.
- **Anbefaling:** scroll til toppen ved drill-down. Handlingen betyder "vis mig dette løft", og svaret på det begynder ved Coach's Corner.
- **Filer ændret:** Ingen.

Skrevet af `ui-builder`. Reviewer-ejede filer (handoffs, review-evidence, screenshots) er ikke rørt.

---

## [2026-08-12] - Implementering: `analytics` (#A1)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v1)
- **Status:** `IMPLEMENTED`
- **Severity:** High
- **Problem:** Form Gap-tallet brugte WARNING-rollens `base` direkte på den hvide kortflade. Målt 2,15:1 (>7 %) og 1,72:1 (3–7 %) mod et gulv på 3:1 for 18sp bold. Kun lyst tema.
- **Tilvalgt løsning:** Begge warning-niveauer bruger nu `signalPalette(WARNING).onTint`, og success-grenen `signalPalette(SUCCESS).onTint`. Den nedtonede 0,7-variant er fjernet, ikke rettet. `formGapReliable = false` beholder NEUTRAL `base` (= `onSurfaceVariant`, målt 10,31:1 lys / 6,86:1 mørk) — den var aldrig en del af fejlen.
- **Fravalgte alternativer:**
  - Beholde 0,7-varianten og hæve alphaen indtil den klarede 3:1: ville kræve ~0,95 og dermed være visuelt uskelnelig fra fuld styrke alligevel, men med et magisk tal i koden.
  - Give NOTABLE en helt tredje farve: en ny farve i skalaen for et niveau der ligger mellem to eksisterende er præcis den slags drift `SignalRole` blev indført for at stoppe.
  - Skifte hele `SignalPalette.base` til on-tint-tonen: `base` bruges 12 steder i appen, de fleste til ikoner og kanter hvor 3:1 er det rigtige krav og den rå kulør er det rigtige valg. Ændringen er holdt til de call sites hvor rollen bruges som **tekstfarve**.
- **Konsekvens for niveauskellet:** NOTABLE og HIGH har nu samme kulør. De skelnes stadig tre andre steder: af selve tallet, af grafens 3 %- og 7 %-linjer lige nedenunder, og af verdict-stripen der først slår om til "HIGH FATIGUE" ved den øvre grænse. Se `docs/owner_decisions.md`.
- **Acceptkriterier adresseret:** AC-A1a, AC-A1b, AC-A1c — målt mod tokens, ikke fotograferet.
- **Målt efter ændring:** amber onTint 7,09:1 (lys) / 10,43:1 (mørk); green onTint 7,13:1 / 9,99:1.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsScreen.kt`
- **Verifikation:** `:app:compileDebugKotlin` OK. `testDebugUnitTest` 658/658. `assembleDebug` OK.
- **Evidens:** Ingen ny. Tilstanden findes ikke i ejerens data (Crunches står på 0,0 %).
- **Resterende risiko:** Ingen test dækker farvevalget. Ændringen er verificeret ved måling på tokens plus handoffens pixel-probe, der viser at tokens rammer skærmen uændret.
- **Opfølgning:** REVIEW kan ikke lukke A1 på et screenshot af den grønne tilstand. Se `docs/analytics/review-evidence.md`, afsnittet om de tre Form Gap-billeder.

---

## [2026-08-12] - Implementering: `analytics` (#A2)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v1)
- **Status:** `IMPLEMENTED`
- **Severity:** High
- **Problem:** "+80.0 % · Vol ▲ · vs prev 4w" (ugentlig tonnage) mod "Hard sets +13 % vs prev 4w" tre kort nede (sæt). Samme periodetekst, ingen enhed på tilen.
- **Tilvalgt løsning:** Tilens label er "Tonnage ▲ / ▼ / Δ" i stedet for "Vol ▲ / ▼ / Δ". Ingen beregning rørt.
- **Fravalgte alternativer:**
  - Enheden i sub-labelen ("tonnage · vs prev 4w"): sub-labelen er 11sp i en ~104dp bred tile og bryder allerede til to linjer ved 20 tegn. Enheden hører desuden til metrikkens navn, ikke til sammenligningsvinduet.
  - Omdøbe Volume-kortets "Hard sets" i stedet: det er den af de to der allerede siger hvad den er.
- **Acceptkriterier adresseret:** AC-A2.
- **Længdekontrol:** "Tonnage ▲" er 9 tegn i `labelSmall` (11sp, DataFont) i en tile på ~104dp — under halvdelen af bredden. `maxLines = 1` med ellipsis er bevaret, så en større fontskala afkorter frem for at bryde layoutet.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsScreen.kt`
- **Verifikation:** Build og tests som ovenfor.
- **Resterende risiko:** Ved font_scale 1,3+ kan "Tonnage ▼" ellipsiseres til "Tonnag…". Ikke observeret; kræver et screenshot ved stor skrift.

---

## [2026-08-12] - Implementering: `analytics` (#A4)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v1)
- **Status:** `IMPLEMENTED`
- **Severity:** High
- **Problem:** `stateDescription` i `MuscleHeatmapRow` var dansk i en engelsk app. TalkBack læste "2 af 9 sæt, 3 færre end sidste uge".
- **Tilvalgt løsning:** Fire strenge oversat til engelsk: "N of M sets", ", N more than last week", ", N fewer than last week", ", unchanged from last week".
- **Fravalgte alternativer:** Flytte teksterne til string resources. Skillen foretrækker resources, men hele denne skærm bygger sine strenge inline, og at flytte én composables semantik ud i `strings.xml` uden at flytte resten ville efterlade to konventioner i samme fil. Logget som bevidst afvigelse fra implementeringsstandarden.
- **Acceptkriterier adresseret:** AC-A4.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsScreen.kt`
- **Verifikation:** Build og tests som ovenfor. Ingen test dækker `stateDescription`.
- **Resterende risiko:** Ingen. Ændringen er ren tekst i en semantics-blok uden visuel effekt.

---

## [2026-08-12] - Implementering: `analytics` (#A5)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v1)
- **Severity:** Medium
- **Status:** `IMPLEMENTED`
- **Problem:** Grønt KPI-tal målte 3,30:1 på kortfladen — WCAG's 3:1 for stor tekst er bestået, skærmens eget genskins-mål på 7:1 ikke.
- **Tilvalgt løsning:** `kpiDeltaColor` returnerer `signalPalette(role).onTint` i stedet for `.base`. Rammer Tonnage- og Trend-tilen i Coach's Corner. Samme greb anvendt på RPE Adherence-kortets delta-tile, som havde nøjagtig samme konstruktion.
- **Fravalgte alternativer:** Lade den være, fordi WCAG er bestået. Fravalgt fordi handoffen måler mod domænets krav, og fordi rettelsen er den samme linje som A1 alligevel kræver.
- **Acceptkriterier adresseret:** AC-A5.
- **Målt efter ændring:** 7,13:1 lys / 9,99:1 mørk (success), 8,31:1 / 6,29:1 (danger).
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsScreen.kt`
- **Verifikation:** Build og tests som ovenfor.
- **Resterende risiko:** Kuløren er mørkere i lyst tema. Handoffen har ikke et kriterium om at grøn skal være genkendelig på afstand; hvis ejeren synes signalet er blevet for dæmpet, er det en æstetisk afvejning mod 3,30 → 7,13.

---

## [2026-08-12] - Implementering: `analytics` (#A8)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v1)
- **Status:** `IMPLEMENTED`
- **Severity:** Low
- **Problem:** "Avg vs plan" viste "+0.0".
- **Diagnose ud over handoffen:** Fortegnet blev afgjort på den rå float (`value > 0f`), mens tallet blev afrundet til én decimal bagefter. En afvigelse på 0,04 blev derfor til "+0.0". Nul-tilfældet var altså aldrig forkert — fortegnet stammede fra en værdi der ikke var nul, men som blev printet som nul.
- **Tilvalgt løsning:** `formatSignedRpe` afrunder først og sætter fortegn ud fra det printede tal. Alt der vises som nul, vises nu som "0.0" i begge retninger. "—" for manglende data er urørt.
- **Fravalgte alternativer:** Vise flere decimaler så fortegnet fik noget at referere til. Fravalgt: to decimalers RPE-afvigelse er under målestøjen for en 0,5-trins skala.
- **Acceptkriterier adresseret:** Ingen eksplicit AC i handoffen.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsScreen.kt`
- **Verifikation:** Build og tests som ovenfor. **Ingen unit test dækker `formatSignedRpe`** — den er `private`. Se opfølgning.
- **Resterende risiko:** Lav. Funktionen har tre grene og kaldes ét sted.
- **Opfølgning:** Værd at overveje en test af formateringen, i samme ånd som `AiReportEngineTest`'s locale-test.

---

## [2026-08-12] - Implementering: `analytics` (#A9)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v1)
- **Status:** `IMPLEMENTED`
- **Severity:** Low
- **Problem:** "+4" på linje 1, "vs prev 4w" på linje 2, "pp" alene på linje 3.
- **Tilvalgt løsning:** Enheden er flyttet ind i værdien ("+4 pp"), og sub-labelen er `null` når der er data. "no baseline" er bevaret når der ikke er.
- **Fravalgte alternativer:** Flytte "pp" op i labelen ved siden af "vs prev 4w". Fravalgt: labelen beskriver sammenligningsvinduet, ikke størrelsen.
- **Acceptkriterier adresseret:** Ingen eksplicit AC.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsScreen.kt`
- **Verifikation:** Build og tests som ovenfor.
- **Resterende risiko:** Tilen har nu ingen sub-label mens dens to naboer har. Rækken bliver altså ujævn på den anden led. Vurderet som mindre end at have enheden to linjer fra sit tal, men det er en afvejning REVIEW bør se på et billede.

---

## [2026-08-12] - Implementering: `analytics` (#A13)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v1)
- **Status:** `SKIPPED`
- **Severity:** Low
- **Problem:** KPI-rækken er ujævn: "latest · vs baseline" bryder til to linjer (84 px) mod 40 px for de to andre.
- **Begrundelse for fravalg:** Alle veje til en jævn række koster mere end skævheden.
  - Forkorte til "vs baseline": "latest" bærer et faktum de to andre ikke har. Tonnage og Trend sammenligner **periode mod periode**; Form Gap sammenligner **seneste måling** mod et grundniveau. Uden "latest" læses den som de andre.
  - Give de to andre en lige så lang sub-label, så alle tre bryder: tilføjer tekst for at rette et layout, imod CLAUDE.md regel 26.
  - Reservere to linjers højde i alle tre: ændrer intet visuelt, da rækkehøjden allerede sættes af den højeste tile.
- **Konsekvens:** Rækken er fortsat ujævn i bunden. Ejeren kan overrule.
- **Filer ændret:** Ingen.
- **Opfølgning:** Reviewer bør enten acceptere fravalget eller omformulere kriteriet, jf. ux-flow: builder må afvise, reviewer retter specen frem for at forsvare den.

---

## [2026-08-12] - Implementering: `analytics` (#A14)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v1)
- **Status:** `SKIPPED`
- **Severity:** Low
- **Problem (påstand):** 4,0 dp mellem periode- og øvelsesvælgerens touch-områder, under 8 dp-anbefalingen.
- **Egen måling:** Målet er rigtigt, men det måler det forkerte. `AnalyticsFilterBar` sætter en `Spacer(4.dp)` mellem de to, og **hver af dem bærer 10 dp vandret padding indenfor sit eget klikområde**. Afstanden mellem det nærmeste *indhold* i de to kontroller er derfor 4 + 10 + 10 = 24 dp. De 4 dp er polstring mellem to allerede polstrede targets, ikke mellem to tekster.
- **Konsekvens af et fejltryk:** Begge kontroller åbner en vælger man kan lukke igen. Ingen destruktiv handling, intet datatab.
- **Begrundelse for fravalg:** At hæve mellemrummet til 8 dp ville skubbe øvelsesvælgeren 4 dp ind og bryde den justering mod kort-titlerne nedenunder, som den eksisterende kommentar i koden siger den bevidst holder.
- **Filer ændret:** Ingen.
- **Opfølgning:** Afvist med måling, jf. handoffens egen note om at builder må gøre det.

---

## [2026-08-12] - Implementering: `analytics` (#A3)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v1)
- **Status:** `IMPLEMENTED` — ejerbeslutning modtaget: kun PR-rækker, bliv på skærmen.
- **Severity:** High
- **Problem:** Nul clickable noder i hele indholdsområdet på begge faner.
- **Tilvalgt løsning:** PR-rækkerne er klikbare. Et tryk sender `SelectExercise(id)` og swiper til Exercise-fanen. `PrRow` bærer nu `exerciseId` — feltet fandtes i `PrEvent` hele vejen op og blev tabt i mappingen til UI-modellen. Rækken var allerede 48 dp høj (`SecondaryActionHeight`); den var bare ikke et target. Perioden røres ikke, så man lander i samme vindue.
- **Fravalgte alternativer:**
  - Sessionsrækker til loggen: kræver en nav-rute med dato-argument og en log-skærm der kan åbne på en given dato. Ejeren fravalgte det for denne omgang.
  - Muskelrækker: der er ikke noget oplagt at åbne.
  - Navigere til en ny skærm: hele Exercise-fanen er allerede downstream af netop denne ene værdi, så der er ingen ny skærm at bygge.
- **Acceptkriterier adresseret:** AC-A3a (48 dp klikbar node), AC-A3b (trykket lander på den øvelse).
- **Filer ændret:** `AnalyticsScreen.kt`, `AnalyticsViewModel.kt`
- **Verifikation:** `compileDebugKotlin`, `testDebugUnitTest` 660/660, `assembleDebug` — alle OK.
- **Resterende risiko:** Ingen test dækker fane-skiftet. Kræver `analytics-pr-drilldown-efter-<fase>.png`.

---

## [2026-08-12] - Implementering: `analytics` (#A10)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v1)
- **Status:** `SUPERSEDED BY #FGC-01` (2026-08-14) — var `IMPLEMENTED` på ejerbeslutningen "fold
  sammen ved flad nul". Kortet er siden fjernet helt, så `formGapAllZero` og "Show chart" findes
  ikke længere i koden. Begrundelsen nedenfor står, fordi den forklarer hvorfor problemet fandtes.
- **Severity:** Low
- **Problem:** Form Gap-kortet brugte ~600 px på en linje der lå konstant på 0 % gennem hele vinduet.
- **Tilvalgt løsning:** Nyt flag `formGapAllZero` i `AnalyticsUiState`, sat i ViewModel'en fra **samme `ys` som grafen plotter**, så den sammenfoldede tilstand og grafen ikke kan blive uenige. Er den sat, viser kortet én linje — "No gap in this window — at or above your 2–8 week baseline" — plus "Show chart", der folder grafen ud. Toggle'en er `rememberSaveable` nøglet på `selectedExerciseId`, så den lukker igen når man skifter løft.
- **Fravalgte alternativer:**
  - Skjule kortet helt: et kort der forsvinder er også et kort man ikke kan finde igen. Ejeren fravalgte det.
  - Udlede fladheden i composablen: to steder der beregner det samme, hvilket er rule 12's fælde.
  - Genbruge den udvidede undertitel: "flat = at or above baseline" forklarer hvordan man læser en linje, og der er ingen linje. Rule 26.
- **Acceptkriterier adresseret:** Handoffens success metric — den sammenfoldede tilstand er to tekstlinjer mod et 160 dp chart plus akse og legende.
- **Filer ændret:** `AnalyticsScreen.kt`, `AnalyticsViewModel.kt`
- **Verifikation:** Build og tests som ovenfor.
- **Resterende risiko:** `plotData.ys.all { it == 0f }` er en float-lighed. `FormGapCalculator` clamper eksplicit til 0, så nullerne er ægte. Skulle den nogensinde clampe til fx 1e-7, holder flaget op med at udløse og kortet ser ud som før — fejler i den sikre retning.

---

## [2026-08-12] - Implementering: `analytics` (#A11)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v1)
- **Status:** `IMPLEMENTED` — ejerbeslutning modtaget: gældende rekord pr. løft.
- **Severity:** Low
- **Problem:** Fire af otte rækker var rekorder som en række længere oppe i samme liste allerede havde slået.
- **Tilvalgt løsning:** `PrCalculator.recent` dedupikerer på `exerciseId`. Rækkefølgen er dato-faldende fra `findPrs`, og `findPrs` udsender kun en hændelse når det løbende maksimum overgås, så den første forekomst er både den nyeste og den bedste.
- **Fravalgte alternativer:** Dedupikere i kortet. Fravalgt fordi `limit` så ville blive brugt på rækker der bagefter forsvandt — et kort der beder om otte løft ville vise tre. Rækkefølgen er: filtrér, dedupikér, begræns.
- **Testændring:** `recent caps the list` testede før at ti PR'er for ÉT løft blev skåret til tre — nøjagtig den adfærd der nu er forkert. Omskrevet til ti forskellige løft, så den stadig tester cap'en og ikke dedupe. To nye tests dækker den nye regel: at rækken er den gældende rekord, og at cap'en tæller løft frem for overhalede rekorder. **Baseline 658 → 660.**
- **Filer ændret:** `PrCalculator.kt`, `PrCalculatorTest.kt`
- **Verifikation:** 660/660.
- **Resterende risiko:** Ingen. Reglen er pinned i tre tests.

---

## [2026-08-12] - Implementering: `analytics` (#A12)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v1)
- **Status:** `IMPLEMENTED` — ejerbeslutning modtaget: drop ugenumrene.
- **Severity:** Low
- **Problem:** "4 weeks" gav readout'et "W29–W33 · Jul 13–Aug 12" — fem ugenumre for en fire-ugers periode.
- **Tilvalgt løsning:** Undertitlen er datointervallet alene. `IsoFields` bruges stadig seks andre steder i filen til akselabels, så importen står.
- **Fravalgte alternativer:** Snære vinduet til hele ISO-uger. Det ville ændre hvilke data der indgår i hvert kort og hver KPI på skærmen — en domæneændring forklædt som en label-rettelse. Ejeren fravalgte det.
- **Underliggende forhold, IKKE rettet:** "4 weeks" dækker faktisk 31 dage, fordi `periodStart` snappes tilbage til foregående mandag. Frequency-kortet siger det højt: "19 in 31 days". Rettelsen fjerner modsigelsen i topbjælken, ikke i vinduet. Bør rejses som eget ID hvis de to skal stemme.
- **Filer ændret:** `AnalyticsScreen.kt`
- **Verifikation:** Build og tests som ovenfor.
- **Resterende risiko:** Ingen.

---

## [2026-08-12] - Lukket uden ændring: `analytics` (#A6, #A7)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v1)
- **Status:** `SKIPPED` — anbefalet lukket, ejeren gjorde ikke indsigelse.
- **A6 (Coach's Corner fylder for meget):** At dele kortet i to gør stakken højere, ikke lavere — der kommer en kort-afstand og en kort-titel mere. Den billigste plads ligger i `ReadinessAdvisor.kt:99`, hvor verdict-sætningen gentager begge tal fra tilerne nedenunder. Det er domænekopi, ikke layout, og er ikke rørt.
- **A7 (tom filterbjælke-halvdel på Whole Body):** Den eksisterende designbegrundelse slår fundet. En bjælke der skifter højde når man swiper, er værre end en der er halvt tom — samme argument som koden allerede fører om at perioden ikke må flytte sig. Der er intet oplagt at fylde i som kun gælder Whole Body.
- **Filer ændret:** Ingen.

---

## [2026-08-12] - HISTORIK: oprindeligt BLOCKED (#A3, #A6, #A7, #A10, #A11, #A12)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v1)
- **Status:** `[LUKKET 2026-08-21 — alle seks afgjort, fire af ejeren og to uden indsigelse; posten er historik]`
- **Årsag:** Alle seks er markeret "Ejeren:" i handoffens issue-tabel, og hver af dem afgør hvad appen fortæller løfteren — ikke hvordan den gør det. CLAUDE.md regel 16: et bredt "ret det hele" er ikke godkendelse af designvalgene indeni.
  - **A3** (drill-down): ny navigation, ikke en UI-rettelse. Kræver beslutning om hvilke rækker der åbner hvad, og hvad der sker med den valgte periode.
  - **A6** (Coach's Corner fylder for meget): forslaget er at dele kortet i to. Det ændrer skærmens struktur.
  - **A7** (tom filterbjælke-halvdel): "fyld eller formindsk" er to forskellige skærme.
  - **A10** (fladt Form Gap-kort folder sammen): ændrer hvornår en graf er synlig.
  - **A11** (Recent PRs viser overhalede rekorder): "hændelser i perioden" eller "gældende rekorder" er et domænevalg.
  - **A12** ("4 weeks" → "W29–W33"): kræver at ejeren siger hvad readout'et skal betyde.
- **Filer ændret:** Ingen.
- **Opfølgning:** Ingen. **Alle seks er afgjort — posten er ren historik.** Den stod `BLOCKED` i ni
  dage efter at den sidste af dem blev besvaret; det er fejlformen fra CLAUDE.md § "Luk hovedbogen
  i SAMME commit": statuslinjen skrives af den runde der FINDER problemet, aldrig af den der løser
  det. Årsagsteksten ovenfor er ikke rørt — den beskrev korrekt hvorfor de var blokeret **dengang**.

  Søgningen, ikke konklusionen. `grep -n "^## .*analytics.*(#A3)\|(#A10)\|(#A11)\|(#A12)\|(#A6, #A7)"
  docs/analytics/implementation_log.md` og `grep -n "A3\|A6\|A7\|A10\|A11\|A12"
  docs/analytics/owner_decisions.md` giver for hver af de seks:

  | ID | Afgjort hvor | Status i dag |
  | --- | --- | --- |
  | A3 | `owner_decisions.md:181` (ejeren: kun PR-rækker, drill-down uden at forlade skærmen) | `implementation_log.md:470` → `IMPLEMENTED` |
  | A6 | `owner_decisions.md:186` (anbefalet lukket, ingen indsigelse) | `implementation_log.md:538` → `SKIPPED` |
  | A7 | `owner_decisions.md:186` (samme) | `implementation_log.md:538` → `SKIPPED` |
  | A10 | `owner_decisions.md:182` (ejeren: folder sammen ved flad nul) | `implementation_log.md:488` → `SUPERSEDED BY #FGC-01`, var `IMPLEMENTED` |
  | A11 | `owner_decisions.md:183` (ejeren: gældende rekord pr. løft) | `implementation_log.md:508` → `IMPLEMENTED` |
  | A12 | `owner_decisions.md:184` (ejeren: ugenumrene ud, datoerne bliver) | `implementation_log.md:523` → `IMPLEMENTED` |

  **Ingen af de seks er auto-besluttet** — det var sandt da posten blev skrevet og er stadig sandt.
  Fire blev forelagt ejeren og besvaret direkte (`owner_decisions.md:174-184`, som selv siger *"Ikke
  auto-besluttet. De fire blev forelagt med anbefaling og besvaret direkte"*); to blev anbefalet
  lukket uden ændring, og ejeren gjorde ikke indsigelse (`:186`). Ejer-review af alle seks er
  dermed sket.

  **Faldgrube for den næste læser:** `owner_decisions.md:360`, `:370` og `:378` bærer også
  `#A6`, `#A7` og `#A10`, men det er en **anden ID-serie fra en senere handoff** — kropsvægtslinjen
  på årsvisningen, Readiness-underteksten og TalkBack. De har intet med de seks her at gøre.
  A10 optræder desuden i en tredje betydning på `:581-589`, hvor FGC-01 supersederer den.

---

## [2026-08-13] - Implementering: `analytics` (#R5)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v3)
- **Status:** `IMPLEMENTED` — ejerbeslutning modtaget: vej 1.
- **Severity:** Major
- **Problem:** Kurven kunne plotte en prik OVER PR-linjen, mens kortet skrev "At PR". Rep-loftet
  gælder kun den ene side af sammenligningen: `getActualPR` tager en målt single eller et
  2..12-reps-sæt, mens scatteren plotter hver sessions bedste uanset reps. For Hip Abduction er
  11. august repræsenteret af 82,5 × 13 med e1RM 135,1, mens PR'en højst når 123,8 — så
  `gap = pr - latest` blev negativ og `atPr` (`gap <= 0.05f`) sand.
- **Tilvalgt løsning:** `effectivePR` er nu det STØRSTE af `actualPR` og kurvens maksimum, ikke
  `actualPR ?: maksimum`. `gap` kan dermed ikke blive negativ, og "At PR" bliver sandt præcis når
  seneste session er den bedste i vinduet — en tilstand der kan nås og som betyder noget.
  Fallbacken ved `actualPR == null` er uændret og er nu det degenererede tilfælde af samme regel.
- **Fravalgte alternativer:** Vej 2 (teksten siger hvad den sammenligner) — mere prosa på et kort
  der har tre linjer, mod CLAUDE.md regel 26. Vej 3 (skjul linjen) løste ikke tilfældet; se
  `owner_decisions.md`, hvor rettelsen til specen står.
- **Acceptkriterier adresseret:** Ingen tilstand hvor scatterens maksimum ligger over PR-linjen.
  "At PR" optræder kun når det er sandt inden for kortets egen definition.
  Det tredje — verificeres på Hip Abduction på enheden — er IKKE lukket; se R6.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/domain/StrengthTrend.kt`,
  `app/src/test/java/com/example/mymenuapp/domain/OneRmTrendCalculatorTest.kt`, `docs/baseline.md`
- **Verifikation:** `testDebugUnitTest` 663/663, 0 failures (talt i
  `app/build/test-results/testDebugUnitTest/*.xml`, ikke i konsoloutputtet) og `assembleDebug`
  BUILD SUCCESSFUL — begge fra et isoleret worktree på `a65317c` med kun disse to kildefiler
  ændret. Arbejdstræet har fortsat den anden agents `AiExportScreen`, `AiExportViewModel` og
  `ChipColors` i gang og kan ikke bygges.
- **Kontrolleret for sideeffekter:** `historicalPR` har præcis tre aftagere, alle læst fra disk —
  PR-linjens serie (`AnalyticsViewModel.kt:411-415`), "x kg from PR" (`AnalyticsScreen.kt:758-765`)
  og y-aksens span (`AnalyticsViewModel.kt:431-436`). Spanet er uændret, fordi dets `hi` allerede
  var maksimum af scatter, trend og PR.
- **Resterende risiko:** Kortets PR-tal og Recent PRs' PR-tal kan nu vise forskellige tal for samme
  løft. Det er den accepterede pris, ikke en fejl — men det er værd at kende hvis nogen senere
  rapporterer det som en uoverensstemmelse.
- **Opfølgning:** Aldrig set på en skærm. R6 dækker det.

---

## [2026-08-13] - Lukket uden ændring: `analytics` (#R3)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v3)
- **Status:** `SKIPPED` — ejerbeslutning: e1RM er ikke et kritisk tal.
- **Severity:** Minor
- **Problem:** e1RM i sessionsstriben er `primary` ved `labelSmall` = 11sp. Målt `#2563EB` på
  `#FFFFFF` = 5,17:1 og `#3B82F6` på `#1A1A1A` = 4,73:1 — over WCAG's 4,5:1, under skærmens eget
  mål på 7:1 for kritiske tal ved genskin.
- **Begrundelse:** Spørgsmålet var domænemæssigt, ikke måleteknisk. Analytics læses mellem pas;
  logskærmen bærer tallene der aflæses under et sæt. Begge målinger står, og begge er inden for
  WCAG.
- **Filer ændret:** Ingen.

---

## [2026-08-13] - Implementeret: `analytics` (#R7)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v5)
- **Status:** `IMPLEMENTED` — ikke set på en skærm endnu.
- **Severity:** Major
- **Problem:** Den stiplede linje hed `Lifted PR` og blev tegnet af et estimat — enten
  `getActualPR`'s 2..12-reps-gren eller R5's `max(...)` med kurvens maksimum.
- **Ejerbeslutning:** Linjen skal ALTID være et målt 1RM; findes intet, ingen linje og ingen
  undertekst. Står i `owner_decisions.md` med de fravalgte veje.

**Ændringen var lille, fordi skærmen allerede var bygget rigtigt.** Linjens serie, legendens
`Lifted PR`-mærke, underteksten og y-aksens span var alle i forvejen betinget af at `historicalPR`
ikke er null. AC2, AC3 og AC5 krævede derfor ingen UI-ændring — kun at `historicalPR` ikke længere
kan komme fra et estimat.

| Fil | Ændring |
| --- | --- |
| `AnalyticsRepository.kt` | Ny `getMeasuredSingle` + privat `heaviestSingle` delt med `getActualPR`, så de to ikke kan drifte på hvad "et single" er |
| `StrengthTrend.kt` | `effectivePR` er `measuredSingle?.takeIf { it > 0.0 }`. R5's `max(...)` væk; parameteren omdøbt `actualPR` → `measuredSingle` |
| `AnalyticsViewModel.kt` | Kalder `getMeasuredSingle` |
| `AnalyticsScreen.kt` | Underteksten har tre tilstande i stedet for to — se nedenfor |

- **Autonom beslutning der kræver ejer-review:** R7 genåbner den negative gap som R5 lukkede ved
  konstruktion. Med linjen tilbage på et målt single kan et estimat passere den, og `gap <= 0.05`
  alene ville da skrive "At PR" — præcis den sætning R5 fandtes for at stoppe. Jeg har indført en
  tredje tilstand, **"Est. above PR · x kg"**, frem for at klemme gap'et til nul, som ville skjule
  et sandt forhold om træningen. **Ejer-review afsluttet 2026-08-13: godkendt som formuleret**, så
  statussen er ikke længere auto-besluttet.
  Tilstanden er stadig ikke fotograferet: den kræver at det plottede estimat passerer et målt
  single, hvilket kun kan ske på Bench Press i de nuværende data. Godkendelsen gælder ordlyden,
  ikke et billede — leder nogen senere efter evidens for tilstanden, findes der ingen.
- **Kontrolleret for sideeffekter:** `historicalPR`'s tre aftagere er læst fra disk igen og er
  uændrede. `markerFormatter`'s `seriesNames` har tre navne, men indeks 2 nås kun når PR-serien
  findes.
- **Fund:** `getActualPR` mistede sin sidste produktionskalder ved dette skift. Ikke slettet —
  begrundelse og åbent spørgsmål står i handoff v5.
- **Verifikation:** 669 unit-tests grønne, 0 fejl, talt i `app/build/test-results/`.
  `assembleDebug` SUCCESS. `docs/baseline.md` opdateret i samme ombæring.
- **Opfølgning:** Verificeret på enheden i runde 5 — se posten nedenfor.

---

## [2026-08-13] - Rettet under verifikation: `analytics` (#R8)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v5)
- **Status:** `IMPLEMENTED` + verificeret på enheden.
- **Severity:** Major
- **Problem:** Da R7 fjernede PR-serien, faldt Strength-kortets x-akse fra fem ugelabels til én for
  Hip Abduction. Fanget på et efter-billede, ikke af en test.
- **Årsag, læst i Vico's kilder (`core-2.1.3-sources.jar`), ikke gættet:** `rememberCartesianChart`
  defaulter `getXStep` til `getXDeltaGcd()`, og `AlignedHorizontalAxisItemPlacer` placerer en label
  hver `spacing * xStep`. Hip Abductions fire sessioner ligger syv dage fra hinanden → GCD 7 → label
  hver 49. dag → én label i et 28-dages vindue. PR-serien havde et punkt ved x=0, som trak GCD'en
  ned til 1.
- **Fejlen er ældre end R7.** Ethvert løft med regelmæssig kadence og uden PR-linje ville have ramt
  den. R7 fjernede tilfældigheden der skjulte den.
- **Rettelse:** `getXStep = { 1.0 }` på Strength-kortet. x er dage på de korte perioder og et
  månedsindeks på 1-års-visningen; 1.0 er det naturlige skridt for begge.
- **Fravalgt:** at genindføre en usynlig serie fra x=0 for at holde GCD'en nede. Det ville lade
  aksen blive ved med at afhænge af data den ikke burde afhænge af.
- **Ikke dækket af en unit-test.** Det er Compose- og Vico-opsætning, ikke logik der kan kaldes fra
  JVM'en. Verificeret på enheden i begge retninger i stedet: W29–W33 tilbage for Hip Abduction uden
  linje, og Bench Press' akse uændret med linje. Sagt højt frem for at lade testtallet antyde
  dækning der ikke findes.
- **Verifikation:** 669 tests grønne, `installDebug` + `testDebugUnitTest` SUCCESS.

Gemt i: `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsScreen.kt`

Gemt i: `app/src/main/java/com/example/mymenuapp/data/repository/AnalyticsRepository.kt`
Gemt i: `app/src/main/java/com/example/mymenuapp/domain/StrengthTrend.kt`
Gemt i: `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsViewModel.kt`
Gemt i: `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsScreen.kt`
Gemt i: `app/src/test/java/com/example/mymenuapp/domain/OneRmTrendCalculatorTest.kt`
Gemt i: `app/src/test/java/com/example/mymenuapp/data/repository/AnalyticsRepositoryTest.kt`
Gemt i: `docs/baseline.md`

---

## [2026-08-14] - Implementering: `analytics` (#PR-07) — kropsvægt bliver til en trend

- **Handoff-fil:** ingen. Fundet kommer fra `docs/product-review/2026-08-14-product-review.md`;
  den godkendte plan står i `docs/analytics/owner_decisions.md` under samme dato.
- **Status:** `IMPLEMENTED` — verificeret med build, tests og goldens. **Ikke set på enheden.**
- **Severity:** Medium
- **Problem:** `bodyweightKg` blev skrevet ved hver session og læst af præcis ét sted —
  `PrEvent.bodyweightMultiple`, ét tal på én PR-række. 355 målinger over 18 måneder uden en kurve.

### Tilvalgt løsning

Nyt kort på Exercise-fanen: kropsvægt i kg mod e1RM/kropsvægt, to y-akser, samme x-rum som de tre
andre grafer. Vejninger som prikker, den udfyldte strækning som stiplet linje.

Interpolationen følger ejerens tre grænser: kun mellem to vejninger, aldrig efter den sidste,
og aldrig over 21 dage. Et hul over loftet brækker BEGGE serier — ratio-punkterne grupperes efter
hvilket kg-segment de ligger i, så de to kurver ikke kan være uenige om hvor data holder op.

### Målingen der ændrer hvad interpolationen er værd

Kørt mod enhedens database før koden blev skrevet:

| | |
| --- | --- |
| Vejningsdage | 355, 2025-02-01 .. 2026-08-11 |
| Største hul mellem to vejninger | **5 dage** (171 huller på 1 dag, 167 på 2, 14 på 3) |
| Huller over 21 dage | **0** |
| Sessioner uden vægt inde i vejningsspændet | **0** |
| Sessioner uden vægt i alt | 98, alle FØR 2025-02-01 |

**Interpolationen fyrer ikke på de nuværende data.** Hver eneste gennemførte session siden
2025-02-01 bærer en målt kropsvægt, og de 98 uden ligger alle før den første vejning, hvor
regel 1 (ingen ekstrapolation) alligevel siger nej. Ejerens præmis — "jeg indtaster ikke vægt
til hver træning" — passer ikke på deres egen historik; vægten hænger på sessionen, og de
udfylder den hver gang.

Koden er bygget alligevel, fordi reglen er den rigtige den dag en periode ikke bliver logget, og
fordi den er billig. Men den er ikke det, der får kortet til at virke i dag. Det er skrevet her
frem for at lade næste læser tro at kurven hviler på udfyldte punkter.

### Fravalgte alternativer

- **Ingen interpolation, kun målte punkter.** Ville give præcis samme graf i dag. Fravalgt fordi
  ejeren har godkendt reglen, og fordi den dag et hul opstår, er det uden den kode at grafen
  stille tegner en ret linje hen over det.
- **EMA på ratio-kurven**, som Strength-kortet har. Fravalgt: planen sagde e1RM/BW, og en
  udglatning oveni er et nyt valg om hvad tallet betyder. Rå ratio pr. session.
- **Kortet direkte under Strength.** Fravalgt: `SessionHistoryCard` ligger dér, fordi kurven og
  dens egne sæt er én tanke (B6). Kortet ligger under listen i stedet.
- **Kropsvægt foldet ind i `getSessionReadinessInRange`.** Fravalgt af den grund planen allerede
  gav: den forespørgsels WHERE kræver et udfyldt wellness-felt, så det ville ændre hvilke
  sessioner readiness-grafen plotter.
- **En tredje kulør til kropsvægten.** Fravalgt — teal er allerede appens anden dataserie-kulør.
  Se ejerbeslutningen om stiplingen nedenfor.

### Acceptkriterier adresseret

- Kropsvægt vises som en trend, ikke som ét tal. ✔
- Relativ styrke (e1RM/BW) findes som kurve. ✔
- Målt og udfyldt kan skelnes. ✔ Prikker mod stiplet linje.
- `bodyweightMultiple` på PR-rækken er urørt og bruger fortsat kun samme dags MÅLTE vægt. ✔
- Overskriftstallet vises kun når den seneste ratio hviler på en målt vægt
  (`latestRatioMeasured`). ✔

### Filer ændret

- `app/src/main/java/com/example/mymenuapp/domain/RelativeStrength.kt` (ny)
- `app/src/main/java/com/example/mymenuapp/domain/AxisScale.kt` (`niceRatioStep`)
- `app/src/main/java/com/example/mymenuapp/data/local/AnalyticsDao.kt`
- `app/src/main/java/com/example/mymenuapp/data/repository/AnalyticsRepository.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsViewModel.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsScreen.kt`
- `app/src/test/java/com/example/mymenuapp/domain/RelativeStrengthCalculatorTest.kt` (ny, 15)
- `app/src/test/java/com/example/mymenuapp/screenshots/RelativeStrengthCardScreenshotTest.kt` (ny, 2)
- `app/src/test/screenshots/relative-strength-card-{light,dark}.png` (nye goldens)
- `docs/baseline.md` (687 → 704)

### Verifikation

- `./gradlew testDebugUnitTest` og `./gradlew assembleDebug`: begge grønne. 704 tests.
- Goldens optaget med `recordRoborazziDebug` i begge temaer, på en pinnet dato.
- Kontrast målt med `ui-measure`, ikke skønnet:

| | lys | mørk |
| --- | --- | --- |
| Teal (kropsvægt) mod kortfladen | 5,47:1 | 9,35:1 |
| Blå (ratio) mod kortfladen | 5,17:1 | 3,37:1 |
| Teal mod blå — de to serier mod hinanden | **1,06:1** | 2,78:1 |

  Begge serier klarer 3:1 mod fladen i begge temaer. Den tredje række er den, der ændrede
  designet — se ejerbeslutningen.
- Prikkerne i den optagne golden er samplet og er de faktiske tokens (`#0F766E`, `#2563EB`), så
  farverne er målt på det renderede billede og ikke kun på deres definition.

### Evidens

De to nye goldens. **Ingen enheds-screenshot** — kortet er ikke set på telefonen endnu.

### Resterende risiko

- **Markørens rækkefølge er en antagelse.** Boblen læser kg fra layer 0 og ratio fra layer 1,
  og Vicos rækkefølge på `targets` er ikke dokumenteret. Kommer den omvendt, står der "78,4×".
  Synligt ved første tryk på kurven på enheden.
- **Golden'en viser en form ejerens data ikke har.** Testdataene indeholder et hul på fire uger,
  netop fordi den rigtige historik ikke gør. Kortet er derfor bevist på det brud, ingen har set,
  og endnu ikke på den tætte daglige serie, alle kommer til at se.
- **1-årsvisningen er ikke set.** Månedsaggregeringen er testet, ikke fotograferet.

### Opfølgning

`kør indstallation`, så kortet kan ses på Exercise-fanen med rigtige data — herunder om
kg-aksen med ~4 kg spænd får et læsbart step, og om markøren siger det rigtige.

---

## [2026-08-14] - Implementering: `analytics` (handoff v6, #A1–#A10)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v6)
- **Status:** 7 × `IMPLEMENTED`, 1 × `VERIFIED` (A1), 2 × `SKIPPED — ikke en fejl` (A3, A8)
- **Evidens:** enhedsserien fra 2026-08-14 12:37–13:02 samt tre nye goldens

### Status pr. ID

| ID | Severity | Status | Hvad der blev gjort |
| --- | --- | --- | --- |
| A1 | Critical | `VERIFIED` | Tom Vico-partial fjernet fire steder. 0 FATAL efter repro |
| A2 | High | `IMPLEMENTED` | <2 ratio-punkter: intet ratio-lag, ingen højreakse, ingen ratio-legende |
| A3 | High | **`SKIPPED`** | Ikke en fejl. Se måling nedenfor |
| A4 | High | `SUPERSEDED BY #A4b` | Sub-label "rated" → "rated sets". Fjernet igen samme dag |
| A5 | Medium | `IMPLEMENTED` | Legenden bærer enhed: "Bodyweight (kg)", "e1RM / BW (×)" |
| A6 | Medium | `IMPLEMENTED` | Ubrudt linje + egen undertekst på årsvisningen |
| A7 | Medium | `IMPLEMENTED` | Readiness-underteksten skelner de tre kanaler |
| A8 | Medium | **`SKIPPED`** | Ikke en fejl. Kortet dokumenterer selv adfærden |
| A9 | Low | `IMPLEMENTED` | `EmptyChartPlaceholder` 220dp → `heightIn(min = 88.dp)` |
| A10 | Low | `IMPLEMENTED` | `contentDescription` på alle fem grafer |

### To fund fra handoff'en overlevede ikke kildekoden

**A3 — "ratio-serien slutter 3 måneder før kropsvægten".** Målingen var rigtig, diagnosen forkert.
Der findes **to øvelsesrækker med samme navn, "45° Leg Press"**:

| exerciseId | Sessioner | Periode |
| --- | --- | --- |
| 119 | 44 | 2025-08-03 → **2026-05-17** |
| 132 | 10 | **2026-05-25** → 2026-08-11 |

1-årsvisningen viste id 119, hvis sidste session er 17. maj — nøjagtig de tre måneder. Ratio-serien
stopper korrekt, når løftet holder op. Kropsvægten fortsætter, fordi den er HELKROP og ikke
øvelsesbundet. Begge serier har ret; de har bare forskellig scope, og kortet er det eneste sted i
appen hvor en helkropsserie og en øvelsesserie deler plot.

Dubletten er et selvstændigt fund mod øvelsesbiblioteket, ikke mod Analytics. Ejeren er
underrettet. **Ingen kode ændret.**

**A8 — "Volume slutter W31, linjegraferne W33".** Målingen var rigtig, og adfærden er tilsigtet:
Volume-kortets egen undertekst siger *"Bars = completed weeks only · current week appears after it
closes"*. Søjlerne er hele uger; linjerne løber til i dag. At rette aksen ville bryde en
dokumenteret regel for at opnå en kosmetisk justering. **Ingen kode ændret.**

### Regression fanget af en golden, ikke af testene

A2 blev først bygget som ét `rememberCartesianChart(*listOfNotNull(kgLayer, ratioLayer).toTypedArray(), …)`.
Det **kompilerer, kører, kaster ingenting — og renderer et tomt plot.** `testDebugUnitTest` og
`assembleDebug` var begge grønne over en blank graf; kun goldenen viste det.

Rettet til to eksplicitte grene med positionelle lag-argumenter. Kommentaren står i koden, fordi
det er en fælde man går i igen.

**Det er anden gang på én dag at Vicos API fejler tavst** — første gang var A1's tomme serie, der
kastede i en coroutine uden handler. Begge gange var det enheden eller et billede der afslørede
det, aldrig en test.

### Ordlyd

Ejeren skærpede midtvejs: **kort tekst i appen, ingen unødvendig prosa.** Det styrede A4, A5 og A7.

| Sted | Før | Efter |
| --- | --- | --- |
| RPE Adherence | "238 of 276 rated" | "238 of 276 rated **sets**" |
| Relative Strength, legende | "Bodyweight" / "e1RM / BW" | "Bodyweight **(kg)**" / "e1RM / BW **(×)**" |
| Relative Strength, undertekst (år) | "gaps up to 21 days filled" | "Monthly averages of your weigh-ins" |
| Readiness | "Higher = worse · sleep and stress are 1–5, shown doubled" | "Sleep + stress 1–5 doubled, lower = better · RPE target 8" |

A5 løser aksetilknytningen uden en eneste ekstra sætning: enheden i legenden er den samme enhed
aksen printer, så de to peger på hinanden.

### Fravalgte alternativer

- **A4, vis dækningstallet ved siden af 86%.** Var min anbefaling; ejeren valgte kun at omformulere.
  Konsekvensen står: at ~12% af sæt bærer RPE er stadig ikke oplyst på skærmen.
- **A6, behold stiplingen og ret kun underteksten.** Fravalgt af ejeren: én streg med to
  betydninger.
- **A7, tag session-RPE af grafen.** Fravalgt: det er hele pointen med et readiness-kort at se
  RPE mod søvn og stress i samme vindue.
- **A10, lang oplæsning med retning og vindue.** Fravalgt af ejeren til fordel for overskrift +
  nyeste værdi.
- **A2, tegn ratio-punktet som en prik i stedet for at fjerne laget.** Fravalgt: kortets skel er
  allerede at prikker betyder kropsvægt. En blå prik ville indføre en tredje betydning.

### Filer ændret

- `app/src/main/java/com/example/mymenuapp/domain/RelativeStrength.kt` (`hasRatioLine`)
- `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsViewModel.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsScreen.kt`
- `app/src/test/java/com/example/mymenuapp/screenshots/RelativeStrengthCardScreenshotTest.kt`
- `app/src/test/screenshots/relative-strength-card-{light,dark,one-point}.png`
- `docs/baseline.md` (705 → 706)

### Verifikation

- `./gradlew testDebugUnitTest` og `assembleDebug`: grønne. **706 tests.**
- Tre goldens optaget; `relative-strength-card-one-point.png` er A2's acceptbevis og viser
  hverken højreakse eller ratio-legende.
- **`installDebug` fejlede: "No connected devices!"** Telefonen blev koblet fra USB under
  auditten. Ændringerne er IKKE set på enheden.

### Resterende risiko

- **Intet af dette er set på telefonen.** A6's ubrudte årslinje, A7's nye undertekst og A9's
  lavere tomme kort er kun verificeret i kode og på goldens.
- **A10 er uafprøvet med rigtig TalkBack.** `contentDescription` på en `CartesianChartHost` gør
  noden fokuserbar i teorien; om Vicos interne touch-håndtering spænder ben er ikke målt.
- **A9 ændrer alle tomme kort på skærmen**, ikke kun Form Gap. Ét sted rettet, fem steder
  påvirket — det er `EmptyChartPlaceholder`s natur og var hensigten, men det er ikke fotograferet.

### Opfølgning

`REVIEW` når telefonen er tilsluttet igen. Filnavnene står i `docs/analytics/review-evidence.md`.
Kør `./gradlew installDebug` først.

---

## [2026-08-14 13:50] - Verifikation på enheden: `analytics` (handoff v6)

Build installeret og hele evidensserien hentet. Telefonen stillet tilbage til Exercise → 1 år →
45° Leg Press og sluppet. **0 FATAL i `logcat -b crash` gennem hele sweepet.**

| ID | Kriterie | Resultat | Evidens |
| --- | --- | --- | --- |
| A1 | 0 FATAL efter periodeskift, løftskift, vælger | **PASS** | `logcat -b crash`, 0 |
| A2 | Ingen højreakse, ingen ratio-legende ved <2 punkter | **PASS** | `dump-ex-sparse-02-efter.xml`: hverken "e1RM / BW" eller ×-labels |
| A4 | "rated sets" i sub-labelen | **PASS** | `dump-body-4w-01-top-efter.xml` |
| A5 | Legenden bærer enhed | **PASS** | "Bodyweight (kg)", "e1RM / BW (×)" |
| A6 | Årsvisning: ny undertekst, ubrudt linje | **PASS** | `dump-ex-1y-02-efter.xml` + `analytics-ex-moerk-foer.png` |
| A6 | 4 uger: gaps-teksten bevaret | **PASS** | `dump-ex-4w-02-efter.xml` |
| A7 | Ny undertekst, gammel ordlyd borte | **PASS** | "RPE target 8" til stede, "Higher = worse" væk |
| A9 | Tomt kort ≤96dp | **PASS** | Målt **84dp** på `analytics-ex-sparse-03-efter.png` (var 220dp) |
| A10 | `content-desc` med overskrift og nyeste værdi | **PASS** | Fem strenge, se nedenfor |

### A10, som den faktisk lyder på enheden

- "Estimated 1RM, latest 471.1 kilos"
- "Relative strength, latest 4.06 times bodyweight"
- "Form gap, latest 4.0 percent"
- "Weekly tonnage, latest 3.1 tonnes"
- "Reported readiness: sleep, life stress and session RPE"

### Huller fra `review-evidence.md` lukket i samme runde

- Whole Body på 3 måneder og 1 år: `analytics-body-3m-01-top-foer.png`,
  `analytics-body-1y-01-top-foer.png`. RPE-adherence falder 86% → 80% → 78% med vinduet.
- **Mørkt tema, begge faner:** `analytics-ex-moerk-foer.png`, `analytics-body-moerk-foer.png`.
  Systemets nattilstand blev slået til og **stillet tilbage til `no`** bagefter.
- Løft uden data i vinduet: `analytics-ex-tom-01-foer.png`, `-02`. Ab Wheel Rollout har 18
  sessioner på et år men ingen i de sidste måneder.

### Observation fra ex-tom, ikke et handoff-ID

Ab Wheel Rollout viser samme form som A3: ratio-kurven stopper i januar hvor løftet stopper,
mens kropsvægten fortsætter til august. Det gælder **hvert løft ejeren er holdt op med** — det er
ikke en fejl, men det er kortets mest almindelige udseende for et hvilende løft, og det er ikke
forklaret nogen steder på skærmen. Kandidat til næste runde.

### Resterende risiko efter verifikation

- **A10 er ikke afprøvet med TalkBack tændt.** `content-desc` findes i træet; om oplæsningen
  faktisk når frem gennem Vicos touch-håndtering er umålt.
- **A9 ramte alle tomme kort**, som tilsigtet. Kun Form Gap er fotograferet i tom tilstand.
- **Markørboblens rækkefølge er stadig uprøvet** — der er ikke trykket på en kurve.

---

## [2026-08-14 13:57] - Implementering: `analytics` (#A4b)

**Erstatter #A4.**

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff.md` (v6), ID A4
- **Status:** `VERIFIED`
- **Severity:** High
- **Problem:** A4 tilføjede ordet "sets" til sub-labelen "238 of 276 rated". Ejeren så det på
  enheden og bad om at få hele linjen væk.
- **Tilvalgt løsning:** `sublabel` fjernet fra "On target"-tilen. Tilen viser nu kun 86% og sin
  label.
- **Fravalgte alternativer:** at beholde tællingen i kortere form ("276 rated"). Ejeren bad om at
  fjerne teksten om hvor mange sæt der har RPE, ikke at forkorte den.
- **Hvad der IKKE ændrede sig:** `RpeAdherence.onTarget` og `.rated` beregnes stadig og er stadig
  procentens tæller og nævner. Kun det trykte forsvandt.
- **Konsekvens:** A4's oprindelige problem — at 86% læses som dækning — er nu løst ved at fjerne
  nævneren i stedet for at forklare den. Fire cm længere nede advarer Form Gap fortsat om 37%, og
  de to tal har stadig intet der forbinder dem. **Det er ejerens valg, truffet på et billede af
  skærmen.**
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsScreen.kt`
- **Verifikation:** `testDebugUnitTest` + `assembleDebug` grønne, 706 tests. Installeret og
  bekræftet på enheden: `dump-body-4w-01-top-efter.xml` indeholder ikke længere "rated sets", og
  kortets tekster er nu 86% / On target / 0.0 / Avg vs plan / RPE points / +4 pp / vs prev 4w.
  0 FATAL.
- **Evidens:** `docs/analytics/screenshots/analytics-body-4w-01-top-efter.png` (genoptaget)
- **Resterende risiko:** ingen ny. Regel 17 i praksis — kortet blev rettet da det stod på skærmen.

---

## [2026-08-14 21:40] - Implementering: `analytics` (#PR-09)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff-pr09.md`
- **Status:** `IMPLEMENTED`
- **Severity:** Medium
- **Problem:** REGRESSING uden for en volumenblok fyrede appens eneste røde tilstand på ét løfts
  trend. Ejerbeslutning 2026-08-14: forslag A alene — tonen dæmpes, ordlyden bliver stående.
- **Tilvalgt løsning:**
  - `ReadinessAdvisor.kt` REGRESSING-`else`: `ReadinessTone.ERROR` → `WARN`, med en to-linjers
    kommentar over grenen om hvorfor, og at B og C er fravalgt.
  - KDoc på `enum class ReadinessTone`: `ERROR` har ingen producent, beholdes fordi skalaen den var
    reserveret til (dom på tværs af løft) ikke findes endnu — `detectStagnation` er per-øvelse,
    intet aggregerer (PR-04) — dokumenteret undtagelse på samme fod som `getActualPR`.
  - Testen `regressing outside a volume block is the only ERROR verdict` omdøbt til
    `regressing outside a volume block warns rather than alarms` og asserterer `WARN`.
    `TREND_DOWN` og `detail.contains("Deload recommended")` beholdt — den sidste er nu vagten mod
    at nogen implementerer B i smug.
  - Ny test `no branch returns ERROR, whatever the inputs`: alle `StagnationStatus.entries` ×
    `StagnationTrigger.entries` × `inHighVolumeBlock` × `NOTABLE_GAP_PERCENT ∓ 1f`, så både
    `fatigueCorroborated` og `fatigueContradicted` rammes.
- **Fravalgte alternativer:** forslag B (fjern deload-sætningerne) og C (omskriv overskriften) —
  udtrykkeligt fravalgt af ejeren. Ingen streng er rørt. At slette `ERROR` fra enummet: fravalgt,
  AC2 kræver det modsatte.
- **Ikke i handoffen, men nødvendigt:** tre yderligere tests asserterede `ERROR` på samme gren
  (`a corroborated gap keeps the deload recommendation and quotes the number`, `an unreliable gap
  neither claims fatigue nor rules it out`, `a strength-driven regression is still a regression`).
  Handoffen navngav kun én. De tre er rettet til `WARN` og intet andet — se `owner_decisions.md`.
- **Acceptkriterier adresseret:** AC1, AC2, AC3, AC4, AC5, AC6.
- **Filer ændret:**
  - `app/src/main/java/com/example/mymenuapp/domain/ReadinessAdvisor.kt`
  - `app/src/test/java/com/example/mymenuapp/domain/ReadinessAdvisorTest.kt`
  - `docs/baseline.md`
- **Verifikation:** `./gradlew cleanTestDebugUnitTest testDebugUnitTest` → `BUILD SUCCESSFUL in
  3m 28s`. `./gradlew assembleDebug` → `BUILD SUCCESSFUL in 41s`. Kørt én ad gangen.
  **708 tests, 0 failures, 0 errors, 0 skipped**, talt i `app/build/test-results/testDebugUnitTest/`
  (47 filer). Baseline 707 på `ux/fase-1` + den ene nye test. Tegnbudgetterne (35/115) er stadig
  grønne, som forventet når ingen streng er rørt.
- **Evidens:** ingen. Ingen enhed rørt, intet screenshot taget. Tonen er en farve på skærmen og er
  **ikke** verificeret visuelt — `WARN` → `SignalRole.WARNING` er læst i `Theme.kt:781-785`, ikke
  set.
- **Resterende risiko:** den stående regel er kun halvt indfriet. "REGRESSING — deload recommended"
  og "Deload recommended." står stadig på skærmen; kun farven er dæmpet. Det er ejerens valg, ikke
  et overset punkt — se `owner_decisions.md`.
- **Opfølgning:** REVIEW på et efter-screenshot af Coach's Corner i REGRESSING-tilstand, når nogen
  alligevel har enheden fremme. Ikke blokerende.

---

## [2026-08-14] - Implementering: `analytics` (#FGC-01)

**Erstatter #A10.** A10 gav det flade Form Gap-kort en sammenfoldet tilstand med "Show chart".
Ejeren har nu fjernet kortet, så A10's implementering findes ikke mere — se `owner_decisions.md`.
A10's egen post nedenfor er markeret `SUPERSEDED BY #FGC-01` frem for slettet.

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff-formgap-card.md`
- **Status:** `IMPLEMENTED`
- **Severity:** Medium
- **Problem:** Form Gap-grafen bruger et fuldt kort på at vise fravær af et problem. Signalets
  opløsning (én rep ≈ 3 % af e1RM) er lig tærsklen, så de 2,8 % ejeren ser er opløsning, ikke
  fatigue. Grafen fjernes; beregningen bliver, fordi den forhindrer et forkert deload-råd.
- **Tilvalgt løsning:** `FatigueCard` (kald + composable, 222 linjer) fjernet fra
  `AnalyticsScreen.kt`, og `fatigueModelProducer` plus de tre state-felter der kun fandtes for
  kortet fjernet fra `AnalyticsViewModel.kt`. Flowet bliver stående: `FormGapCalculator.compute`
  kører uændret, og `_kpiData.update` med `fatiguePercent` og `formGapReliable` står uændret i
  **begge** grene. Kun `runTransaction`-delen, `maxX` og `comp` er væk.
- **Søgningen der beviser at felterne var uden andre brugere** (handoffen kræver den skrevet ned):

  ```
  grep -rn "fatigueModelProducer\|formGapAllZero\|hasFatigueData\|formGapRpeCompliance\|FatigueCard" \
    --include=*.kt --include=*.xml --include=*.md .
  ```

  Kørt fra `C:\IronLog\formgap-card` FØR sletningen, over hele træet — ikke kun `app/src/main`, og
  ikke kun Kotlin. Alle produktions-hits lå i `AnalyticsScreen.kt` (`:468`, `:470`, `:1250`,
  `:1252`, `:1258`, `:1276`, `:1406`, `:1456`) og `AnalyticsViewModel.kt` (`:126`, `:131`, `:141`,
  `:291`, `:543`, `:563`, `:564`, `:567`, `:576`, `:577`, `:578`). Nul hits i `app/src/test` —
  ingen test rørte nogen af de fire. Resten var dokumenter. Efter sletningen giver samme søgning
  kun to hits, begge kommentarer: `FormGapCalculator.kt:170` (må ikke røres) og `Theme.kt`'s
  `FatigueThreshold*`-tokens.
- **Fravalgte alternativer:**
  - **Slette hele fatigue-flowet.** Fælde 1, og handoffens vigtigste afsnit. Flowet ser ud til kun
    at fodre grafen; det fodrer også `_kpiData` → `verdictFor`. Uden det falder REGRESSING gennem
    til `else`, og rådet skifter fra *"Missing peaking, not fatigue — try a heavier single"* til
    *"Deload recommended"*. Modsat råd.
  - **Rette `FormGapCalculator.kt:170`'s kommentar om *"the screen's FatigueCard axis"*.**
    Fravalgt: filen skal være urørt. Kommentaren er nu forældet — se resterende risiko.
  - **Rydde `FatigueThreshold3/7` ud af `Theme.kt`.** Uden for scope, se `owner_decisions.md`.
- **Acceptkriterier adresseret:** AC1, AC2, AC3, AC4, AC5, AC6, AC7.
- **Filer ændret:**
  - `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsScreen.kt`
  - `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsViewModel.kt`
  - `docs/baseline.md`
  - `docs/analytics/owner_decisions.md`, `docs/analytics/implementation_log.md`
- **Fælde 4, kommentaren:** `AnalyticsScreen.kt`'s ReadinessCard sagde *"the same tick cadence as
  FatigueCard directly above"* og målte W21 *"her, 175 på Form Gap og 218 på Strength"*. Hele
  kommentarblokken er rettet til at nævne de kort der findes; kun kommentaren, ikke koden.
- **Verifikation:** `./gradlew cleanTestDebugUnitTest testDebugUnitTest` → `BUILD SUCCESSFUL in
  1m 37s`. `./gradlew assembleDebug` → `BUILD SUCCESSFUL in 21s`. Kørt én ad gangen, aldrig to
  samtidig. **708 tests, 0 failures, 0 errors, 0 skipped**, talt ved at parse `tests`/`failures`/
  `errors`/`skipped` i de 47 XML-filer i `app/build/test-results/testDebugUnitTest/`, ikke i
  Gradles output. Uændret fra baseline 708 — ingen test rørte de fjernede felter.
- **Fælde 3, screenshot-goldens: de ændrede sig IKKE, og det er værd at vide hvorfor.** Handoffen
  forudsatte at de ville. Der findes syv goldens i `app/src/test/screenshots/`, og ingen af dem
  renderer analytics-skærmens kortliste: de tre screenshot-tests tegner token-ark, numpad, stepper,
  backup-alderslinjen og `RelativeStrengthCard` — hver for sig, aldrig `AnalyticsScreen`.
  Efterprøvet med en reel kørsel frem for ved læsning: `./gradlew verifyRoborazziDebug` →
  `BUILD SUCCESSFUL in 27s` mod de **uændrede** golden-filer, og `git status` viser nul ændrede
  `.png`. Ingen golden er fornyet, fordi ingen skulle det. At forny dem blindt ville have
  overskrevet syv billeder der ikke har noget med kortet at gøre.
- **Én flaky kørsel, noteret fordi den ligner en regression:** første `verifyRoborazziDebug`
  fejlede på `relative-strength-card-light` — `actual` var et **helt tomt** plotområde (49.771
  afvigende pixels, bbox x99-989 y331-752), mens `-dark` og `-one-point` fra samme klasse passede.
  Et race i Vicos asynkrone model-collection under Robolectric, ikke et indholdsskift; anden
  kørsel var grøn på alle tre uden nogen kodeændring imellem. `RelativeStrengthCard` er ikke rørt
  af denne runde.
- **Evidens:** ingen enhed rørt, intet screenshot taget, ingen adb. Kortet er fjernet i koden og
  **ikke** set forsvinde på en skærm — det er `[UMÅLT]` indtil nogen tager et efter-billede.
- **Resterende risiko:**
  - `FormGapCalculator.kt:170` refererer stadig til *"the screen's FatigueCard axis"*. Bevidst
    stående: filen skal være urørt. Rettes af den næste runde der har lov at røre filen.
  - `FatigueThreshold3`/`FatigueThreshold7` i `Theme.kt` har nul brugere i produktionskoden nu.
  - Ingen unit-test dækker `AnalyticsViewModel`, så at `_kpiData` stadig fodres korrekt er
    verificeret ved læsning af diffen, ikke af en kørsel. `ReadinessAdvisorTest` beviser at
    `verdictFor` opfører sig rigtigt PÅ de tal den får, ikke at ViewModel'en giver den dem.
- **Opfølgning:** REVIEW på et efter-screenshot af Exercise-fanen, så det kan ses at kortlisten
  lukker sig pænt omkring hullet mellem Relative Strength og Volume.

## [2026-08-14] - Implementering: `analytics` (#PR-03)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff-pr03.md`
- **Status:** `IMPLEMENTED`
- **Severity:** High
- **Problem:** De tre målte wellness-kanaler gemmes, beregnes og tegnes, men når aldrig dommen.
  `verdictFor` afgjorde alt om fatigue ud fra Form Gap alene — og efter FGC-01 er Form Gap et
  internt sikkerhedsnet, ikke appens fatigue-signal.
- **Tilvalgt løsning:**
  - Ny ren funktion `domain/WellnessSignal.kt`: `compute(sessions, today) -> WellnessReading`
    (`elevated`, `reliable`). Seneste 8 sessioner, middel af de BESVAREDE kanaler pr. session,
    derefter middel over sessionerne, `elevated = mean >= 6.5f`. Tærsklen står som et gæt i
    KDoc'en, ikke som et fund (D2).
  - Normaliseringen er GENBRUGT: `ReadinessTrendCalculator.stressOnScale()` og
    `.sleepDebtOnScale()` er nu `internal`, og `ReadinessTrendCalculator.compute` kalder sine egne.
    Ingen omregning er skrevet af.
  - Ledningen: `setupReadinessFlow` regner nu BÅDE grafens trend og wellness ud af det SAMME
    `getSessionReadiness`-kald og skriver signalet til en privat `_wellness`-StateFlow, som er
    fjerde ben i `setupInsightsFlow`s combine. Ingen ny forespørgsel.
  - `verdictFor` har to nye parametre med default (`wellnessElevated`, `wellnessReliable`).
    `fatigueContradicted` er nu `formGapLow && !wellnessBlocks`; `fatigueCorroborated` er urørt.
  - Ny gren FØR `inHighVolumeBlock`: `wellnessBlocks && formGapLow` →
    `"REGRESSING — recovery reported low"` / `"1RM trend $kg over ${weeks}w, Form Gap only $gap.
    Your own sleep and stress disagree."` Den konstaterer, foreskriver ikke, og bruger ikke
    `fatiguePhrase`.
  - Fælde 1: vinduernes uenighed (10/42 dage mod de seneste 8 sessioner) står i `verdictFor`s
    KDoc, dér hvor sammenligningen sker.
- **Fravalgte alternativer:** se `owner_decisions.md`, samme dato — fem tekniske valg med
  begrundelse. Kort: delte funktioner frem for en `internal` konstant, privat StateFlow frem for
  et felt på `_kpiData`, nye parametre EFTER `trigger` (testens kald er positionelt).
- **Acceptkriterier adresseret:** AC1, AC2, AC3, AC4, AC5, AC6, AC7 — alle syv.
- **Filer ændret:**
  - `app/src/main/java/com/example/mymenuapp/domain/WellnessSignal.kt` (ny)
  - `app/src/main/java/com/example/mymenuapp/domain/ReadinessTrend.kt`
  - `app/src/main/java/com/example/mymenuapp/domain/ReadinessAdvisor.kt`
  - `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsViewModel.kt`
  - `app/src/test/java/com/example/mymenuapp/domain/WellnessSignalTest.kt` (ny)
  - `app/src/test/java/com/example/mymenuapp/domain/ReadinessAdvisorTest.kt`
  - `docs/baseline.md`, `docs/analytics/owner_decisions.md`, `docs/analytics/implementation_log.md`
- **Verifikation:** `./gradlew cleanTestDebugUnitTest testDebugUnitTest` → `BUILD SUCCESSFUL in
  1m 14s`. `./gradlew assembleDebug` → `BUILD SUCCESSFUL in 16s`. Én ad gangen; daemonernes
  CPU-tid blev tjekket flad først, så ingen anden build kørte (regel 9). **723 tests, 0 failures,
  0 errors, 0 skipped**, talt ved at parse XML-attributterne i de 48 filer i
  `app/build/test-results/testDebugUnitTest/`. Baseline 708 + 15: `WellnessSignalTest` 9,
  `ReadinessAdvisorTest` 25 → 31.
- **Ordlyden er MÅLT, ikke skønnet:** headline 34 tegn mod budgettets 35, detail 82 mod 115
  (længste render: `weeks = 12`, `kg = -8.1kg`). Den nye gren er tilføjet til alle tre
  budget-tests — headline, detail og spredning — så tallene håndhæves frem for at stå her.
- **Evidens:** ingen. Telefonen er ikke rørt, ingen adb, intet screenshot. Ændringen er kun synlig
  i én datatilstand (REGRESSING + lav Form Gap + rapporteret dårlig restitution), som ikke kan
  fremkaldes på enheden uden at skrive i ejerens data. `[UMÅLT]` på skærmen.
- **Resterende risiko:**
  - **Gaten bider næsten aldrig som ViewModel'en kalder den.** DAO'ens WHERE filtrerer allerede
    sessioner uden svar fra, så andelen er 100 % og D4 betyder i praksis "mindst én besvaret
    session i perioden". Én dårlig aften i en tom periode kan alene blokere `fatigueContradicted`.
    Skrevet ud i `owner_decisions.md` — det er ejerens tal, ikke mit at ændre.
  - Wellness-vinduet følger den valgte PERIODE: på 4 uger kan der være færre end 8 sessioner at
    tage de seneste 8 af, så dommen kan skifte når periode-chippen skifter. Konsekvens af AC2's
    krav om at dele sessionerne frem for at hente igen.
  - Ingen unit-test dækker `AnalyticsViewModel`, så at `_wellness` faktisk når `verdictFor` er
    verificeret ved læsning af diffen og af at det hele kompilerer, ikke af en kørsel.
- **Opfølgning:** REVIEW kan ikke lukke dette på et screenshot. Vil ejeren se grenen virke, skal
  det være på en konstrueret database, ikke på deres egen.

## [2026-08-14] - Implementering: `analytics` (#PR-03, rettelse af gaten)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff-pr03.md` (ejer-rettelse efter posten
  ovenfor, ikke et nyt ID)
- **Status:** `IMPLEMENTED`
- **Severity:** High
- **Problem:** Pålidelighedsgaten var inert. `AnalyticsDao.getSessionReadinessInRange` (`:642-644`)
  filtrerer allerede rækker uden svar fra, så procentandelen `WellnessSignal` ser altid er 100 % —
  én besvaret session med en dårlig score kunne alene blokere `fatigueContradicted`.
- **Tilvalgt løsning:** `WellnessSignal.MIN_ANSWERED_SESSIONS = 4` som en ANDEN betingelse oven i
  procentgaten; `reliable` kræver nu begge. Hele begrundelsen — DAO'ens WHERE, hvorfor procenten
  alene er inert, og at 4 = 50 % af de 8 trailende så de to falder sammen i dag — står i KDoc'en på
  konstanten, så procentgaten ikke ser overflødig ud for den næste læser.
- **Fravalgte alternativer:** at tælle mod alle gennemførte sessioner i vinduet. Kræver en ny
  forespørgsel, og `getSessionReadinessInRange`s WHERE afgør hvad readiness-grafen plotter.
- **Fire eksisterende tests skiftede forventning, og minimumskravet blev IKKE sænket for at få dem
  igennem:** `each channel is read on the same scale the chart plots it`,
  `the elevated threshold includes its own value`, `an unanswered channel is silence, not a good
  score` og `all three channels are averaged together within a session` dømte alle på ÉN session og
  ville nu være upålidelige. De er skrevet om til at bruge en `minimumWindow`-hjælper, der gentager
  samme svar over fire dage — identiske sessioner, så middelværdien er uændret og testen bliver ved
  med at handle om SKALAEN frem for om gaten. `the mean is taken across the sessions` fik en
  eksplicit `reliable`-assertion, så den ikke kan bestå af den forkerte grund.
- **Acceptkriterier adresseret:** AC1 (pålidelighed), AC5, AC6, AC7.
- **Filer ændret:**
  - `app/src/main/java/com/example/mymenuapp/domain/WellnessSignal.kt`
  - `app/src/test/java/com/example/mymenuapp/domain/WellnessSignalTest.kt`
  - `docs/baseline.md`, `docs/analytics/owner_decisions.md`, `docs/analytics/implementation_log.md`
- **Verifikation:** `./gradlew cleanTestDebugUnitTest testDebugUnitTest` → `BUILD SUCCESSFUL in
  34s`. `./gradlew assembleDebug` → `BUILD SUCCESSFUL in 2s`. Én ad gangen. **725 tests, 0
  failures, 0 errors, 0 skipped**, talt i de 48 XML-filer. 723 + 2 nye:
  `three answered sessions are too few even when they are all there is` og
  `four answered sessions clear the minimum`. `WellnessSignalTest` 9 → 11.
- **Evidens:** ingen enhed rørt.
- **Resterende risiko:** procentgaten kan i dag ikke fejle alene — 4 ER 50 % af 8. De to
  betingelser er ikke uafhængige før `TRAILING_SESSIONS` ændres. Det er skrevet i KDoc'en frem for
  skjult, netop så nogen ikke fjerner den ene som død kode.
- **Opfølgning:** ingen. Ejerens rettelse er implementeret som beskrevet.

## [2026-08-15] - Implementering: `analytics` (#PR-04)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff-pr04.md`
- **Status:** `IMPLEMENTED`
- **Severity:** High
- **Problem:** Appen dømmer udfaldet pr. øvelse (`detectStagnation`) og planen program-bredt
  (`PlannedVolumeSummary`), men aldrig udfaldet program-bredt. Løfteren skal bladre gennem hvert
  løft og integrere dommene i hovedet.
- **Tilvalgt løsning:** `domain/BlockOutcome.kt` — en ren funktion der tager en liste af
  `StagnationReading` ind og giver `BlockOutcomeTally` + én linje ud. `AnalyticsViewModel`s
  `blockOutcomeLine(...)` henter det aktive programs distinkte `exerciseId`'er og kører
  `detectStagnation` over dem med **skærmens egne to argumenter** (`period.weeks` fra vælgeren,
  `expectVolumeDrop` fra `_activeBlockType`). `CoachCornerCard` viser resultatet som en selvstændig
  linje under dommen. Ingen ny definition af stagnation, ingen deload-anbefaling, ingen ny skærm,
  intet databasefelt.

### Måling 1 — tegnbudgettet (AC3)

Ikke skønnet. `BlockOutcomeLineTest` rendrer linjen i Coach's Corners rigtige bredde — **327dp**
(393dp skærm − 2×16dp `ScreenPadding` − 2×16dp `IndustrialSectionCard` − 2×1dp ramme), `bodySmall`,
`w393dp-h873dp-440dpi`, Robolectric i NATIVE-grafiktilstand — og sammenligner højden med en kendt
enkeltlinje.

| Streng | Tegn | Målt |
| --- | --- | --- |
| `Block: 4 of 6 lifts progressing, 1 flat, 1 down` (ejerens form) | 47 | 40px = **1 linje** |
| `Block: 33 of 99 lifts progressing, 33 flat, 33 down` (formatterens værste) | 51 | 40px = **1 linje** |
| Første tegnantal der brækker til to linjer | **64** | 40px → 80px |

`BlockOutcome.LINE_BUDGET = 60` er dét tal med tre tegns luft. Budgettet er testhåndhævet som de
øvrige domme (`BlockOutcomeTest`), men til forskel fra de 35 og 115 er det målt uden en enhed —
begge dem er målt på captures, og begge blev overskredet usete én gang.

**Kontrasten er også målt** (`ui-measure`, mod de faktiske tokens): `onSurfaceVariant` er
**10,31:1** i lyst tema (`#374151` på `#FFFFFF`) og **6,86:1** i mørkt (`#9CA3AF` på `#1A1A1A`).

### Måling 2 — prisen ved N × 3 forespørgsler (AC5)

Telefonen er ikke rørt. Målt i to halvdele, begge på realistiske tal:

**Databasehalvdelen** — rigtig SQLite, med de to `@Query`-strenge læst UD AF `AnalyticsDao.kt` og
skemaet ud af `app/schemas/.../39.json`, så det er de shippede sætninger og de shippede indices der
kører. Datasæt efter ejerens egen historik (7.799 sæt / 463 sessioner tilbage til 2024; her 9.260
sæt over 463 sessioner, 20 løft i programmet):

| Vindue | Forespørgsler | Tid | Sætrækker læst |
| --- | --- | --- | --- |
| 4 uger | 60 | **7,6 ms** | 752 |
| 3 måneder | 60 | **9,5 ms** | 2.144 |
| 1 år | 60 | **18,8 ms** (median af 5) | 7.344 |

Bredde ved 1-årsvinduet: 6 løft 9,2 ms · 10 løft 11,5 ms · 20 løft 19,8 ms · 40 løft 25,5 ms.
Skaleringen er under lineær, fordi det i vid udstrækning er de samme sider der læses igen.

**Kotlin-halvdelen** — `detectStagnation` × 20 mod en DAO uden omkostning (MockK, 370 rækker pr.
løft), så kun `toSession1RMPoints` + klassificeringen tælles: **14,6 ms** (median af 5, efter
JIT-opvarmning). Målingen var en midlertidig test, kørt og slettet igen; tallet står her.

**Sum ≈ 34 ms på det værste vindue, på IO-dispatcheren, ved hvert periodeskift.** Forbeholdene skal
med: desktop-NVMe er ikke telefonens flash, og hverken Room, JDBC eller coroutine-overhead er med i
de 19 ms. Selv med en faktor 5-10 på databasehalvdelen lander det under et par hundrede ms uden for
hovedtråden.

**Konklusion: målt, og ladt stå.** Løkken er sekventiel. `coroutineScope { map { async { … } } }`
ville hente tiden hjem og er fravalgt — målingen kalder ikke på det, og en anden concurrency-vej
gennem `detectStagnation` er en pris i sig selv. **Den optimering der ville hjælpe, hvis tallet
nogensinde bider, er én batch-forespørgsel frem for N × 3** (`getCompletedSetsSince` for en LISTE af
`exerciseId`, med grupperingen i Kotlin). Den er ikke bygget her: den ville røre præcis den funktion
`detectStagnation` er omhyggeligt bygget til at holde konsistent med styrkekurven, og hører til i
sin egen runde.

### Kaldsvejen — beviset for at linjen kan nås

SWP-01 var seks grønne tests over en gren ingen kunne nå. Vejen her, fra skærmen og ned:

1. `AnalyticsScreen.kt:401` `HorizontalPager` → `AnalyticsTab.Exercise` er **entry 0**, altså den
   fane skærmen åbner på, og `CoachCornerCard` er dens **første** `item`.
2. `AnalyticsScreen.kt:424` sender `blockOutcome = uiState.blockOutcome` ind.
3. `AnalyticsScreen.kt:1978` rendrer linjen når den ikke er null. Ingen flag, ingen
   `BuildConfig`-gate, ingen anden betingelse.
4. `AnalyticsViewModel.kt:1057` skriver feltet i `loadInsights`, som `setupInsightsFlow`
   (`:365`, kaldt fra `init`) kører ved hver emission.
5. `AnalyticsViewModel.kt:1084` `blockOutcomeLine(...)` → `getDaysWithSlotsForProgram(...).first()`
   → `detectStagnation` pr. løft → `BlockOutcome.line(BlockOutcome.tally(...))`.

**Den ene fælde undervejs, og hvorfor den er lukket:** `_activeProgramId` blev først sat af
`init`-kollektoren og læst med `.value` inde i `loadInsights`, præcis som `_activeBlockType` gør i
dag. Det ville have virket i en test og ikke ved koldstart: `setupInsightsFlow` starter FØR den
kollektor emitterer, så første kørsel havde læst `null` og linjen havde været væk indtil løfteren
tilfældigvis skiftede en chip. Programmets id er derfor en **INPUT** til `combine`-kæden
(`:940-946`) og ikke en `.value`-læsning. `_activeBlockType` er urørt.

- **Fravalgte alternativer:**
  - **At koble `comparePeriods.stagnationLevel` til.** Se den åbne post nedenfor.
  - **At filtrere på `ProgressionEngine.isMainLift`.** Det prædikat findes for progressionsmekanik —
    hvem der får back-off-sæt — ikke for hvad der udgør programmet. Et accessory der falder i tre
    uger er stadig et signal om blokken.
  - **At lade løft uden grundlag tælle med i nævneren.** De falder ud af BEGGE tal, så nævneren er
    *"løft der kunne bedømmes"*. Derfor bærer linjen nævneren: "4 af 6" må ikke kunne læses som
    "4 af programmets 6 løft" når programmet har ni.
  - **En handlingsanvisning i linjen** ("deload anbefalet", "overvej en pause"). Stående ejerregel
    2026-08-14: dommen konstaterer, den foreskriver ikke. En optælling adlyder reglen præcist.
  - **`async` over løftene.** Se måling 2.
  - **SLOWING som "flat", og et fjerde kategoriord.** Begge i `owner_decisions.md` under samme dato.
- **Acceptkriterier adresseret:** AC1, AC2, AC3, AC4, AC5, AC6, AC7.
- **Filer ændret:**
  - `app/src/main/java/com/example/mymenuapp/domain/BlockOutcome.kt` (ny, 80 linjer)
  - `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsViewModel.kt`
    (`:16`, `:52`, `:128-134`, `:320-325`, `:400-404`, `:940-946`, `:960-961`, `:1053-1058`,
    `:1069-1107`)
  - `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsScreen.kt`
    (`:424`, `:1847-1870`, `:1974-1981`)
  - `app/src/test/java/com/example/mymenuapp/domain/BlockOutcomeTest.kt` (ny, 8 tests)
  - `app/src/test/java/com/example/mymenuapp/ui/screens/analytics/BlockOutcomeLineTest.kt` (ny, 2 tests)
  - `docs/baseline.md`, `docs/analytics/owner_decisions.md`, `docs/analytics/implementation_log.md`
- **Verifikation:** `./gradlew cleanTestDebugUnitTest testDebugUnitTest` → `BUILD SUCCESSFUL in
  1m 6s`. `./gradlew assembleDebug` → `BUILD SUCCESSFUL in 29s`. Hver for sig, aldrig samtidig.
  **748 tests, `failures=0 errors=0 skipped=0`**, talt ved at parse `tests`/`failures`/`errors`/
  `skipped`-attributterne i de 53 XML-filer i `app/build/test-results/testDebugUnitTest/`, ikke fra
  Gradles output. 738 → 748 er +10 og ingen slettede. Dertil `./gradlew designRules` →
  `3 rules, no violations` (ikke krævet af AC7; kørt fordi ændringen tilføjer en composable med
  farve).
- **Evidens:** **Ingen enhed rørt.** Ingen adb, ingen `installDebug`, aldrig `connectedAndroidTest`.
  Ingen screenshots hentet eller ændret. De to målinger er derfor lavet uden telefon — det er
  grunden til at tegnbudgettet er en render-test frem for en capture.
- **Resterende risiko:**
  1. **Linjen er aldrig set på en rigtig skærm.** Højde og ombrydning er målt i Robolectric ved
     font_scale 1,0; ved 1,3 kan de 47 tegn brække til to linjer. `[UMÅLT]` indtil en REVIEW tager
     et efter-screenshot.
  2. **Kortet har nu tre bånd** (dom, blok-linje, KPI-række) mod to. Ingen anden komponent er
     flyttet, men vertikal rytme er en visuel dom, ikke en måling — hører til i REVIEW.
  3. Prisen skal genmåles hvis programmet vokser væsentligt forbi 20 løft, eller hvis linjen
     flyttes til en flade der genindlæser oftere end periodeskiftet.
- **Opfølgning:** REVIEW anmodet — der findes intet efter-screenshot, og AC4's placering er
  ejer-review-markeret ved specifikation.

## [2026-08-15] - ÅBEN POST: `comparePeriods.stagnationLevel` er stadig ubrugt

**Ikke rørt i denne runde, med vilje — handoffen kræver det udtrykkeligt.** Skrevet her så den kan
afgøres for sig i stedet for at blive glemt igen.

`AnalyticsRepository.comparePeriods` (`:559-599`) beregner et program-bredt `stagnationLevel`.
**PR-04 bruger det ikke,** og grunden er ikke smag: dens 1RM-halvdel er
`peak1RMInRange(..., exerciseId = null)` (`:576-577`) — den højeste e1RM på tværs af ALLE løft.
Sammenlignet mellem to perioder svarer det til at spørge *"flyttede mit tungeste løft sig"*, så er
dødløft det tungeste, svarer dødløft for hele programmet. Volumenhalvdelen er ærlig;
udfaldshalvdelen er det ikke. Feltet har fortsat **nul læsere i produktionskoden** og ti assertions
bag sig i `AnalyticsRepositoryTest`.

Tre veje, ingen af dem taget her: (1) lade det stå som i dag, (2) slette feltet med sine ti tests,
(3) rette 1RM-halvdelen til noget program-bredt der ikke er et maks. **Vej 3 ville i praksis være
PR-04's optælling én gang til, et lag længere nede** — hvilket er argumentet for at vej 1 eller 2 er
det rigtige svar, og for at det er ejerens valg. Samme mønster som `getActualPR`
(ejerbeslutning 2026-08-13): en funktion uden kalder, beholdt fordi dens tests bevogter en fejl.

## [2026-08-17] - Implementering: `analytics` (#GO-01) — de to goldens holder uanset testrækkefølge

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff-golden-order.md`
- **Status:** `DONE`
- **Ændret:** kun testkode —
  `app/src/test/java/com/example/mymenuapp/screenshots/RelativeStrengthCardScreenshotTest.kt:122-147`.
  Dertil den nu forældede "kendt fejl"-note i `docs/handoff-husregler.md` (afsnit 2).
- **Goldens:** uændrede. `git status --short app/src/test/screenshots/` er tom efter to fulde
  verify-kørsler, og alle tretten SHA-256-summer er identiske med udgangspunktets.

### Bisektionen (AC1) — delmængderne og hvad de gav

Hver linje er én kørsel af
`./gradlew cleanTestDebugUnitTest testDebugUnitTest <filtre> -Proborazzi.test.verify=true`.
`RS` = `--tests "*RelativeStrengthCardScreenshotTest*"`.

| # | Delmængde | Resultat |
| --- | --- | --- |
| A | hele suiten | RØD — `relative strength card light`; 771 tests, 1 fejlet |
| B1 | RS alene | GRØN |
| B2 | `DesignSystemScreenshotTest` + RS | **RØD** |
| B3 | `BackupAgeLineScreenshotTest` + RS | GRØN |
| B4 | alle tre `screenshots.*` | RØD |
| C1 | `DesignSystemScreenshotTest.tokenSheet_light` + `.tokenSheet_dark` + RS | **RØD** |
| C2 | `…numpad_light` + `.numpad_dark` + RS | **RØD** |
| C3 | `…stepper_resting_light` + `.stepper_resting_dark` + RS | GRØN |
| C4 | `…stepper_pressed_light` + `.stepper_pressed_dark` + RS | GRØN |

Den skyldige er `DesignSystemScreenshotTest`, og kun dens to store optagelser. Det er altid
klassens **første** test der falder; `dark` "består" udelukkende fordi den er nummer tre i JUnits
hash-orden (`light` → `with a single session` → `dark`).

**Det er et kapløb, ikke en tilstandslækage.** Tre målinger siger det: handoffens kørsel gav to
fejl og min gav én på samme tree; `stepper_pressed_light` kørte i 9,2 s uden at udløse noget, så
"den forrige test var langsom" forklarer det ikke; og rettelsen fjerner kun ventetid, ingen
tilstand — hvorefter alle otte kombinationer ovenfor er grønne.

### Årsagen (AC2), præcist

`CartesianChartModelProducer.getDispatcher()` — vico-core 2.1.3,
`com/patrykandpatrick/vico/core/cartesian/data/CartesianChartModelProducer.kt:192-195` — returnerer
`Dispatchers.Default`, og både `registerForUpdates` (`:110`) og `transform` (`:89`) hopper derover.
`transform` er den der til sidst kalder `onUpdate` → `CartesianChartDataState.set`. Modellen
ankommer altså på en **rigtig baggrundstråd**.

Testen gjorde `setContent` og derefter `captureRoboImage` uden noget imellem —
`RelativeStrengthCardScreenshotTest.kt:126-127` før ændringen. Compose-testens `waitForIdle` venter
på recomposition, testklokken og Robolectrics looper; den kan ikke se en tråd i
`Dispatchers.Default`. Vinder capture'en, tegner `CartesianChartHost` sin `placeholder()`
(vico-compose `CartesianChartHost.kt:90-104`) — kortet med overskrift, tal og legende omkring et
tomt felt, præcis som diff-billedet viste.

`DesignSystemScreenshotTest` flytter kapløbets startposition: dens to store optagelser
klasseindlæser Compose- og grafikstakken, så testtråden er varm når RS begynder, mens Vicos egne
klasser stadig skal indlæses på Default-tråden. Kortet er uskadt hele vejen igennem.

### Rettelsen (AC2) — og hvorfor netop dér

`capture()` renderer nu under `CompositionLocalProvider(LocalInspectionMode provides true)`. Det er
Vicos egen synkrone vej, den `@Preview` bruger: `collectAsState` skifter til
`Dispatchers.Unconfined + PreviewContext`, `LaunchRegistration` kører `runBlocking` frem for
`LaunchedEffect`, og diff-animationen springes over — modellen er sat **under composition**, før
`captureRoboImage` overhovedet kaldes. Ingen tråd, ingen klokke, intet at vente på.

Rettelsen ligger i testen, fordi det er testen der er forkert: produktionskoden må gerne levere
asynkront. `RelativeStrengthCard` og `relativeStrengthSeries` er urørte (handoffens fælde 2).
Pixelbeviset for at inspection mode ikke ændrer billedet er at de tre goldens matcher uændret.

**Fravalgt:**

- **Fornyet golden** — billedet uden diagram ville blive den nye sandhed.
- **`forkEvery = 1`** — skjuler kapløbet, gør suiten markant langsommere, og lader det ramme det
  næste kort med en model producer i stedet.
- **`Thread.sleep` før capture** — stadig et kapløb, bare et langsommere.
- **`animateIn = false` / `animationSpec = null` på `CartesianChartHost`** — ville virke og er
  produktionskode ændret for et billedes skyld.
- **AC5's "vent på modellen"** — der er intet observerbart at vente på: akselabels tegnes på
  canvas og har ingen semantik, og `isRegistered(key)` kræver `chart.id`, som er internal.
  Inspection mode gør ventetiden overflødig frem for at gætte den.

### Verifikation (AC3)

- `./gradlew cleanTestDebugUnitTest verifyDesign` → BUILD SUCCESSFUL (58 s)
- `./gradlew printTestCount` → `tests=771 failures=0 errors=0 skipped=0 suites=53`, `results just now`
- `./gradlew cleanTestDebugUnitTest verifyDesign` → BUILD SUCCESSFUL (kørsel 2)
- `./gradlew printTestCount` → `tests=771 failures=0 errors=0 skipped=0 suites=53`
- `./gradlew assembleDebug` → BUILD SUCCESSFUL

Testtallet er uændret 771 / 53 suites; intet er slettet eller `@Ignore`-markeret, så
`docs/baseline.md` er ikke rørt.

### Til CLAUDE.md regel 10 (AC4) — forslag, ikke skrevet ind

Regel 10 dækker exceptions der undslipper `viewModelScope` og rapporteres mod den næste test. Det
her er samme familie — en fejl der lander på den forkerte test — men en anden mekanisme:

> **En Compose-test kan kun vente på det, testklokken styrer.** `waitForIdle` og Roborazzi ser
> hverken `Dispatchers.Default` eller nogen anden rigtig tråd. Leverer et bibliotek sin model
> derfra — Vicos `CartesianChartModelProducer` gør — kan `captureRoboImage` nå at fotografere
> tomheden, og resultatet er ikke en fejl men et *tomt* billede. Rækkefølgeafhængigt, fordi den
> forrige testklasse afgør hvad der allerede er klasseindlæst. `LocalInspectionMode` er Vicos
> synkrone vej ud.

`CLAUDE.md` er ejerens fil og er ikke rørt.

### Kandidatfund — ikke bygget (husregel 5)

1. **De to andre Robolectric-klasser er ikke undersøgt.** `BlockOutcomeLineTest` og
   `QuickExercisePickerSheetTest` kører *efter* screenshot-klasserne i den alfabetiske orden og kan
   ikke have påvirket dem. De renderer selv Compose og læser semantik umiddelbart efter
   `setContent`; samme kapløbsform kan findes der uden at nogen har set efter.
2. **De øvrige tre kort på Analytics har samme konstruktion** — `VolumeCard`, `ReadinessCard` og
   `StrengthCard` får alle deres model fra en `CartesianChartModelProducer`. Ingen af dem har en
   golden. Får de én, skal den skrives med inspection mode fra dag ét.
3. **Husreglerne blev rettet, ikke kun loggen.** Afsnit 2's "kendt fejl — den er IKKE din" pegede
   på netop de to tests og bad agenter gå videre ved rødt. Efterladt som den var, ville den lære
   den næste at ignorere en ægte regression. Nu står den som rettet, med et link hertil.

---

## [2026-08-17] - Implementering: `analytics` (#BTB-01)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff-block-to-body.md`
- **Status:** `VERIFIED`
- **Severity:** Medium
- **Problem:** Blokdommen er programbred og sad på Exercise-fanen, hvor alt er scoped til ét løft.
  `Block:`-præfikset kompenserede for det. Dertil sænker ejeren `MIN_ANSWERED_SESSIONS` 4 → 3.
- **Erstatter #PR-04's ordlyd og placering.** Den posts status er sat til
  `[OMGJORT 2026-08-17 af #BTB-01]`; resten af den — nul-kategorier, ental på nævneren,
  `bodySmall`/`onSurfaceVariant` — står ved magt og er implementeret uændret.

### Tilvalgt løsning

- `BlockOutcome.line` bygger strengen uden `Block: `. `tally` er ikke rørt (handoffens fælde 1).
- Ny `internal fun BlockOutcomeCard` i `AnalyticsScreen.kt` — `AnalyticsCard` **uden titel**, med
  `BlockOutcomeLine` som eneste indhold. Placeret som Whole Body-fanens første `item`, bag
  `uiState.blockOutcome?.let`, så et fravær ikke efterlader et tomt kort.
- Fjernet fra `CoachCornerCard`: `blockOutcome`-parameteren, kaldet på Exercise-fanen,
  render-blokken og kommentaren om den tonede boks. Kortet kender ikke længere blokdommen.
- `MIN_ANSWERED_SESSIONS = 3`, KDoc'en skrevet om til at sige at det er ejerens tal og ikke en
  måling.

### Kaldsvejen, skrevet ud (husregel 4)

`AnalyticsViewModel.init` → `setupInsightsFlow()` → `combine(...).flatMapLatest { loadInsights }` →
`blockOutcomeLine(programId, period, inDeload)` → `_uiState.blockOutcome` → `AnalyticsScreen`
Body-branchen → `BlockOutcomeCard`. **Fanen gater intet:** `setupInsightsFlow` kører fra `init` på
`viewModelScope`, og de to faner er sider i én `HorizontalPager` på ét `uiState`. Efterprøvet i
kilden, ikke antaget — det er AC1's krav.

### Budgettet, målt på ny (AC3)

Handoffen bad om ikke at antage at Coach's Corners 327dp holder. Den gør den heller ikke, og
**fejlen var ikke det nye kort — den var i selve de 327.**

`BlockOutcomeLineTest` måler nu bredden af det rendrede layout frem for at udlede den: den rendrer
det rigtige `BlockOutcomeCard` med listens egen `ScreenPadding` og læser tekstens venstre indryk.
Ved symmetrisk padding er indholdsbredden `skærm − 2 × indryk`.

| | Udledt (PR-04) | Målt (BTB-01) |
|---|---|---|
| Indryk pr. side | 33dp (16 + 16 + 1 ramme) | **32dp** |
| Indholdsbredde | 327dp | **328,7dp** (904px af 1080) |

`Surface`s `BorderStroke` tegnes **inde i** dens egne grænser og rykker ikke indholdet, så de to
1dp-rammer var trukket fra uden at findes. Skærmen er desuden 392,7dp og ikke 393: kvalifikatoren
runder til 1080px ved 2,75x.

Kassen er altså 1,7dp **bredere** end budgettet blev sat mod, hvilket er den eneste grund til at
korrektionen ikke flytter et eneste andet tal. `LINE_BUDGET` bliver stående på **60**.

Gevinsten er målt et andet sted: uden præfikset er formatterens værste tilfælde — tre tocifrede
tal — **44 tegn mod 51**, og det renderer nu på ÉN linje hvor to var tilladt. Assertionen er
strammet fra `longest <= single * 2` til `longest == single`. De syv tegn er hovedrum, ikke plads.

### Goldenen, og hvad der står på den (AC4)

`BlockOutcomeCardScreenshotTest` → `block-outcome-card-light.png` / `-dark.png`.

Goldenen viser **kortet OG `RpeAdherenceCard` under det**, på `background` med fanens egen
`ScreenPadding` og 12dp mellemrum. Ét kort alene kan ikke besvare handoffens eget spørgsmål
("læses den som noget andet end kortene under?"). Det kostede `RpeAdherenceCard` at gå fra
`private` til `internal` — ét nøgleord, ingen adfærdsændring.

`LocalInspectionMode` er **ikke** brugt. Den findes for Vicos asynkrone modelleverance (GO-01), og
ingen af de to kort tegner et diagram. Tjekket, ikke kopieret som vane.

Intet på kortene er en dato eller en klokke, så der er intet at pinne. Efterprøvet ved at køre
`cleanTestDebugUnitTest verifyDesign` to gange: begge grønne, begge mod samme golden.

**Hvad billedet viser — og det er ikke udelukkende godt:**

- Linjen **skiller sig ud som objekt.** Kortet er ~44dp højt mod RPE-kortets ~125dp, uden titel og
  uden tal, så det læses tydeligt som en anden slags ting end kortene under. Kortrammen alene gør
  arbejdet; der er ingen tvivl om hvor det ene ender og det andet begynder.
- Den læses **hverken som en dom eller som en overskrift — den læses som en billedtekst.** Den står
  i `bodySmall`/`onSurfaceVariant`, altså i skærmens *mindste* teksttrin, øverst på fanen, over en
  `titleMedium`-korttitel der er både større og tungere. Squint-testen taber den til "RPE
  Adherence" under den, og helt til `62%` og `+4 pp`.
- Det er hierarkiet vendt om: den bredeste påstand på skærmen er sat mindst. I Coach's Corner var
  det rigtigt — den var med vilje dæmpet UNDER dommen den hørte til. Alene på toppen af en fane har
  den ikke længere noget at være dæmpet under.
- Det titelløse kort er den anden halvdel: hvert andet kort på fanen er "titel + indhold", og dette
  er indhold alene. På et hurtigt blik kan det ligne et kort hvis titel ikke blev rendret.
- Begge temaer opfører sig ens. I mørkt er afstanden til `62%` (ren hvid) større end i lyst, så
  effekten er marginalt kraftigere der.

**Ikke rettet, med vilje.** At hæve linjen til `bodyMedium`/`onSurface` eller give kortet en titel
ændrer hvad appen fremhæver for løfteren — ejerens beslutning, ikke en teknisk. Handoffen siger
desuden "flyt linjen, byg den ikke om", og de syv frigivne tegn må ikke bruges på ny tekst.
Typografien er derfor båret uændret over fra PR-04. Se kandidatfund 1.

### Fravalgte alternativer

- **Kort med titel (`"Block"`).** Fravalgt: det er præcis det ord AC2 fjerner, sat tilbage ét trin
  større. Havde løst hierarkiet og genindført problemet.
- **`onSurface` frem for `onSurfaceVariant`.** Fravalgt af samme grund — det er ejerens valg.
- **`BlockOutcomeLine` inlinet i kortet.** Fravalgt: `BlockOutcomeLineTest` bruger den til at måle
  en kendt enkeltlinjes højde, og den måling er hele budgettets grundlag.
- **Golden af kortet alene.** Fravalgt: kan ikke besvare AC4's eget spørgsmål.
- **Stand-in-kort i testen frem for `RpeAdherenceCard`.** `IndustrialSectionCard` er allerede
  `internal` og kunne have været brugt, men et opdigtet nabokort beviser kun noget om kortrammen.
- **`LINE_BUDGET` sænket til 50.** Fravalgt: budgettet er bredden, ikke den aktuelle streng. At
  spænde det om ordlyden ville gøre næste ordlydsændring til en testrettelse frem for en måling.

### Assertions rettet (ikke slettet)

- `BlockOutcomeTest` — fire strenge mistede `Block: `. Kommentaren på budgettesten siger nu 44 tegn.
- `BlockOutcomeLineTest` — `the longest block line wraps to at most two lines` → `… fits on one
  line`, med `==` frem for `<= 2×`. Ny test på den målte bredde (+1).
- `WellnessSignalTest` — `three answered sessions are too few` → `two answered sessions are too
  few` (`days(3)` → `days(2)`), og `four answered sessions clear the minimum` → `three …`
  (`assertEquals(4, …)` → `3`). Grænsen måles fra begge sider som før, bare om det nye tal.
  `minimumWindow` (`:33`) bygger sit fixture ud af konstanten og er **efterprøvet urørt** — den
  følger automatisk med til tre, og de fem tests der bruger den måler skalaen, ikke gaten.
- `the share gate passes at exactly half the sessions and fails just below` består uændret, men
  betyder mere nu: `justUnder` (3 af 8) klarer gulvet og fejler på andelen ALENE. Ved gulv fire
  fejlede den på begge og kunne ikke skelne dem. Kommentaren siger det.

### Acceptkriterier adresseret

AC1 (flyttet, kaldsvejen efterprøvet), AC2 (præfikset væk, i `line()` og ikke på kaldstedet),
AC3 (bredden målt, ikke antaget), AC4 (golden i begge temaer, åbnet og beskrevet), AC5 (4 → 3,
KDoc, tests fra begge sider), AC6 (tre poster lukket + gaten dokumenteret), AC7 (grønt).

### Filer ændret

- `app/src/main/java/com/example/mymenuapp/domain/BlockOutcome.kt`
- `app/src/main/java/com/example/mymenuapp/domain/WellnessSignal.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsScreen.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsViewModel.kt` (KDoc)
- `app/src/test/java/com/example/mymenuapp/domain/BlockOutcomeTest.kt`
- `app/src/test/java/com/example/mymenuapp/domain/WellnessSignalTest.kt`
- `app/src/test/java/com/example/mymenuapp/ui/screens/analytics/BlockOutcomeLineTest.kt`
- `app/src/test/java/com/example/mymenuapp/screenshots/BlockOutcomeCardScreenshotTest.kt` (ny)
- `app/src/test/screenshots/block-outcome-card-light.png`, `-dark.png` (nye)
- `docs/baseline.md`, `docs/analytics/owner_decisions.md`, dette dokument

### Verifikation

- `./gradlew cleanTestDebugUnitTest testDebugUnitTest` → BUILD SUCCESSFUL
- `./gradlew printTestCount` → `tests=774 failures=0 errors=0 skipped=0 suites=54`, `results just now`
- `./gradlew assembleDebug` → BUILD SUCCESSFUL
- `./gradlew verifyDesign` → BUILD SUCCESSFUL
- `./gradlew cleanTestDebugUnitTest verifyDesign` → BUILD SUCCESSFUL (kørsel 2, samme goldens)
- `./gradlew designRules --rerun-tasks` → `3 rules, no violations`
- Telefonen er ikke rørt. Ingen adb, intet `connectedAndroidTest`.

### Evidens

Egne goldens, åbnet og læst: `app/src/test/screenshots/block-outcome-card-light.png` og `-dark.png`.
Ingen enheds-captures hentet eller brugt.

**Handoffen sagde ikke om kortet skulle have en titel.** Hullet er lukket med AC2's eget argument
(fanen siger scope) frem for med noget aflæst — men det ER et hul, og hierarkiet i kandidatfund 1
er det der kommer ud af det.

### Resterende risiko

- **Kortet er ikke set på enheden.** En golden af en composable kaldt fra en test beviser ikke at
  skærmen kan nås. Kaldsvejen er læst i kilden (ovenfor), ikke kørt.
- **Hierarkiet.** Se kandidatfund 1. Synlig på goldenen, venter på ejeren.

### Opfølgning

REVIEW anmodes: et efter-screenshot af Whole Body-fanens top fra enheden, og ejerens svar på
kandidatfund 1.

### Kandidatfund — ikke bygget (husregel 5)

1. **Linjen er sat mindst og står øverst.** `bodySmall`/`onSurfaceVariant` var rigtigt under en
   dom; alene på toppen af en fane taber den squint-testen til korttitlen under sig. To knapper at
   dreje på — teksttrin og korttitel — og begge ændrer hvad appen fremhæver. Ejerens.
2. **`blockOutcome` genberegnes når den valgte øvelse skifter, uden at kunne ændre sig.**
   `setupInsightsFlow` har `_selectedExercise` i sin `combine`, og `blockOutcomeLine` bruger kun
   `programId` og `period`. Hvert øvelsesskift koster N × 3 forespørgsler (målt til 19 ms ved 20
   løft i PR-04) for et resultat der er identisk. Nu hvor linjen ikke engang vises på den fane der
   ejer øvelsesvalget, er koblingen kun en pris.
3. **Coach's Corner har stadig ingen golden.** Kortet er skærmens tætteste, det har lige mistet en
   linje, og intet billede vogter det.
4. **327dp-fejlformen kan findes flere steder.** At trække en `BorderStroke` fra som var den
   padding er let at gentage. `ReadinessAdvisor`s budgetter på 35 og 115 er målt på
   enheds-captures og er derfor ikke ramt af netop denne — men de er heller ikke målt i en test.

---

## [2026-08-17] - Implementering: `analytics` (#FSW-01, #FSW-02)

- **Handoff-fil:** ingen. Runden kom som to målte fund fra ejeren, ikke fra en `ux-review`-handoff.
  Der er derfor ingen autoritativ måltilstand at holde implementeringen op mod ud over fundene
  selv, og acceptkriterierne nedenfor er formuleret her frem for arvet. Det er værd at vide når
  denne post læses som evidens.
- **Skill:** `ui-builder`, **læst fra disk** (`.claude/skills/ui-builder/SKILL.md`) og fulgt
  derfra. Ikke kaldt gennem skill-mekanismen — husreglernes punkt 0 beskriver præcis dette
  fallback, og det skrives her så det ikke forveksles med at skillen kørte af sig selv.
  Fravalgt: `ux-review` og `ux-qa` (begge kræver enheden, som er forbudt i denne runde),
  `ui-measure` (dens pixelkommandoer måler på en enheds-capture; her måles der på et rendret
  layout i stedet), `run-ironlog` (telefonen), `training-product-review` (skriver aldrig kode).
- **Status:** `IMPLEMENTED`
- **Severity:** Medium — ingen af de to kort trunkerer, så intet er utilgængeligt. Det der tabes er
  læsbarheden af en parring.

### Problem

Ved `font_scale` 1.3 brækker to steder på Whole Body-fanen, begge med samme fejlform: **en værdi
bliver skilt fra det ord der siger hvad den er.**

Reproduceret i test, ikke på enheden, og fejlmeddelelserne citeres ordret fordi de ER målingen:

```
"6 down" was split across the wrap.
  Rendered lines: [15 of 22 lifts progressing, 1 flat, 6 , down]

"Sleep debt" wrapped inside itself: [Sleep , debt]
```

Begge er læst af den rendrede `TextLayoutResult` — altså hvor linjen faktisk brækkede — og ikke af
en PNG eller af en beregnet bredde.

### Tilvalgt løsning

**#FSW-01, blokdommen:** et no-break-mellemrum mellem hvert tal og dets kategori i
`BlockOutcome.line`, altså i `1 flat` og `6 down`. Ombrydningen falder dermed tilbage på den
nærmeste tilladte mulighed — efter `1 flat,` — og begge par overlever. Ordlyden er uændret,
tegn for tegn; længden er uændret, så `LINE_BUDGET = 60` er urørt.

Den ledende sætning `15 of 22 lifts progressing` er **med vilje ikke bundet.** `Text` klipper
frem for at flyde over, så en streng uden en eneste brudmulighed ville bytte denne rundes
ombrydning ud med en afkortning — og fundet siger udtrykkeligt at kortet i dag vokser og forbliver
læsbart. Sætningen er desuden den halvdel hvor et brud er til at læse: `15 of 22 lifts` beholder
sit navneord.

Konstanten er skrevet som kodepunkt (`Char(0x00A0)`), ikke som et indsat U+00A0. Et no-break-
mellemrum ser i kilden ud som et almindeligt, og indsat direkte ville beslutningen være usynlig for
enhver læser og kunne fjernes af en reformatering uden at nogen så det.

**#FSW-02, readiness-legenden:** `Row` til `FlowRow`, udtrukket til `ReadinessLegend`. En `Row`
giver sit sidste barn den plads der er tilovers, så tredje post blev klemt og dens etiket brækkede
indeni sig selv; `debt` landede under `Sleep` uden nøgle ved siden af. `FlowRow` flytter den post
der ikke kan være der ned som en HELHED, nøglen med.

Udtrækket er også det der gør fundet måleligt uden enhed: legenden kan rendres uden Vico-diagrammet
under den, som leverer sin model over `Dispatchers.Default` og er grunden til at andre goldens
skal bruge `LocalInspectionMode`. Farverne gives med som parametre frem for at slås op igen — et
andet opslag ville være en anden definition af hvilken kanal der ejer hvilken farve (husregel 6).

### Fravalgte alternativer

- **Samme mekanisme begge steder.** Var ønsket, og den holder ikke. I blokdommen lever parret
  inde i EN streng, hvor mellemrummet er det der brækker, så det er nok at binde mellemrummet. I
  legenden er parret to composables — et `Canvas` og en `Text` — uden noget tegn imellem sig at
  binde. Et no-break-mellemrum inde i etiketten `Sleep debt` ville gøre den ubrydelig i en `Row`
  der stadig klemmer den, altså bytte ombrydningen ud med en **afkortet** etiket. Det er en
  dårligere legende, ikke en repareret. Beholdt er princippet, ikke koden: bind parret på det
  niveau det lever på.
- **`FlowRow` også om blokdommen** (linjen som tre `Text`-stykker der ombryder hver for sig).
  Ville give den samme mekanisme begge steder, men splitter én sætning op i tre semantik-noder,
  bryder `BlockOutcomeLineTest`s måling af den rendrede bredde og indfører ny struktur omkring et
  kort der er på vej ind i en sammenlægning. Fravalgt på alle tre.
- **`LineBreak.Balanced` / `Heading` på `Text`.** Jævner linjerne ud, men **garanterer** ingenting
  om hvor bruddet lander. Et fund der er tilbage næste gang strengen bliver ét tegn længere.
- **`maxLines = 1` / `softWrap = false`** på legendens etiket. Samme afkortning som ovenfor.
- **At forkorte ordlyden**, hverken i dommen eller i legenden. Ejerbesluttet, se citaterne nedenfor.
- **At sætte typografien ned ved høj fontskala.** Ville modarbejde den indstilling brugeren har
  slået til.

### Ejerbeslutninger runden rører ved — citeret, ikke omskrevet

- **`#BW-01`** (`owner_decisions.md`, 2026-08-17): blokkortet er `bodyLarge` på `onSurface`, med
  ramme og **uden titel** — *"Fravalgt: en titel på kortet. Den ville hedde noget i retning af
  'Block' og dermed gentage det fanen allerede siger."* Urørt. Ombrydningen er rettet i strengen,
  ikke i kortet, så hverken teksttrin, farverolle, ramme eller den manglende titel flytter sig.
- **`#PR-04, kategorierne`** (`[LUKKET 2026-08-17 — behold tre ord]`): tre ord, SLOWING under
  "down". `tally` er urørt.
- **`#PR-04, ordlyd og placering`** (`[OMGJORT 2026-08-17 af #BTB-01]`): *"nul-kategorier udelades
  stadig, nævneren er stadig i ental ved ét løft"*, intet `Block:`-præfiks. Alle fire regler står
  uændret i `line()`; det eneste der er ændret er hvilke af mellemrummene der må brække.
- **`#PR-07`** (2026-08-14, kropsvægtslinjen): *"dash bevares som kanal 2"*. Legendens stiplede
  `Sleep debt`-nøgle er urørt — `LegendStyle.DashedLine`, samme `Canvas`, samme 4/3-interval.
  Kun containeren omkring de tre poster er skiftet.

**Ingen af de to ændringer er markeret `[AUTO-BESLUTTET]`,** og det er en påstand der skal kunne
efterprøves: `owner_decisions.md` er ikke skrevet i denne runde, fordi ingen af ændringerne ændrer
hvad appen SIGER. Den rendrede sætning er tegn for tegn den samme, legendens tre etiketter og deres
rækkefølge er de samme, og det eneste der flytter sig er hvor en linje må brække.

### Acceptkriterier adresseret

1. Intet tal skilles fra sin kategori i blokdommen ved 1.3 — målt på `TextLayoutResult`.
2. Ingen legende-etiket ombryder inde i sig selv ved 1.3 — målt på `TextLayoutResult`.
3. Ingen af de to må erstatte ombrydning med afkortning. Blokdommen beholder brudmuligheder i den
   ledende sætning; legendens poster får fuld bredde på en ny række.
4. Ordlyd, stipling, teksttrin, farveroller og den manglende korttitel er uændrede.

### Filer ændret

- `app/src/main/java/com/example/mymenuapp/domain/BlockOutcome.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsScreen.kt`
- `app/src/test/java/com/example/mymenuapp/domain/BlockOutcomeTest.kt`
- `app/src/test/java/com/example/mymenuapp/screenshots/LargeFontWrapScreenshotTest.kt` (ny)
- `app/src/test/java/com/example/mymenuapp/screenshots/ReadinessLegendScreenshotTest.kt` (ny)
- `app/src/test/screenshots/block-outcome-card-large-font.png` (ny golden)
- `app/src/test/screenshots/readiness-legend-large-font.png` (ny golden)
- `app/src/test/screenshots/readiness-legend.png` (ny golden)
- `docs/baseline.md`

**Hvorfor der er en golden ved NORMAL fontskala og ikke kun ved 1.3.** Rettelsen af legenden
skiftede dens container, og et containerskift der kun fotograferes i sin ombrudte tilstand beviser
intet om den tilstand løfteren faktisk ser. `ReadinessLegendScreenshotTest` viser at `FlowRow`
lægger de tre poster ud præcis som `Row` gjorde da intet behøvede at ombryde — alle tre på én
linje. Den lukker samtidig en påstand der ellers kun var læst i koden: `Row`s
`verticalAlignment = CenterVertically` fulgte ikke med over i `FlowRow`, og argumentet for at det
er ligegyldigt (alle tre poster er én linje `labelSmall` og dermed lige høje) er nu målt frem for
ræsonneret.

### Verifikation

- **Rød først.** Begge tests blev kørt mod uændret produktionskode og fejlede med de meddelelser
  der er citeret ovenfor. En screenshot-test der aldrig er set fejle beviser ingenting.
- `./gradlew testDebugUnitTest` — BUILD SUCCESSFUL.
- `./gradlew assembleDebug` — BUILD SUCCESSFUL.
- `./gradlew verifyDesign` (= `designRules` + `verifyRoborazziDebug`) — BUILD SUCCESSFUL.
  **Ingen eksisterende golden er rørt.** `git status` viser to tilføjede PNG-filer og nul ændrede;
  `git diff --stat -- app/src/test/screenshots/` er tom. De to 1.0-goldens af blokkortet matcher
  altså stadig, hvilket samtidig er beviset for at no-break-mellemrummet ikke ændrer noget ved
  normal fontskala.
- `./gradlew printTestCount` — `tests=808 failures=0 errors=0 skipped=0 suites=58`, `results just
  now`. 58 suites, altså ikke en `--tests`-filtreret kørsel. `docs/baseline.md` opdateret.
- **Goldens er åbnet og set på**, ikke kun optaget. Blokkortet brækker nu efter `1 flat,` med
  `6 down` samlet på anden linje; legenden sætter den stiplede `Sleep debt` som en hel post på
  anden række med nøglen ved siden af etiketten.

### Evidens

Ingen screenshots eller UI-dumps fra `docs/analytics/` er brugt. Runden rørte ikke telefonen, og
al UI-evidens er de to nye goldens, optaget her.

### Resterende risiko

- **Ingen af de to kort er set på enheden efter ændringen.** En golden af en composable kaldt
  direkte fra en test beviser ikke at skærmen kan nås. Kaldsvejene er læst i kilden:
  `AnalyticsScreen.kt:485-493` rendrer `BlockOutcomeCard` fra `uiState.blockOutcome`, som sættes i
  `AnalyticsViewModel.kt:1056` via `blockOutcomeLine` til `BlockOutcome.line`; legenden kaldes fra
  `ReadinessCard` under `AnalyticsTab.Body`. Læst, ikke kørt.
- **Kun 1.3 er målt.** Fundet var ved 1.3 og rettelsen er efterprøvet ved 1.3. Ved væsentligt
  højere skalaer er blokdommens ledende sætning stadig den der brækker først — med vilje — og
  legendens poster kan i princippet blive bredere end kortet, hvorefter en etiket igen ville
  ombryde inde i sig selv. Ikke målt, og bevidst ikke bygget forbi: husregel 5.
- **`ReadinessLegend` er nu `internal` frem for indlejret.** Én ny udtrukket composable i en fil
  der i forvejen har mange; ingen adfærdsændring ved 1.0.
- **Blokkortet skal efter planen slås sammen** med `RpeAdherenceCard` og `FrequencyCard` i en
  senere runde. Rettelsen er valgt så den falder billigt: den ligger i formatteren, ikke i
  layoutet, så strengen tager sin ombrydningsregel med sig ind i hvilket kort den end havner i.

### Opfølgning

REVIEW anmodes: et efter-screenshot af Whole Body-fanens top fra enheden ved `font_scale` 1.3,
som denne runde ikke måtte tage.

### Kandidatfund — ikke bygget (husregel 5)

1. **`FrequencyCard` viser seks tal hvoraf flere er afledte.** `TrainingFrequencyCalculator.kt:66`
   regner `restDays = daysElapsed - trainingDays`, og kortet trykker `29` to gange (`18 in 29
   days` og `11 in 29 days`). **Men "11 er bare 29 minus 18" holder kun i den capture:**
   `restDays` regnes af `trainingDays` (distinkte dage), mens sublabel'en ved siden af viser
   `sessions` (`:74-75`). Træner man to gange samme dag, er `sessions > trainingDays`, og de to
   rater summer ikke til 7. Kortet har allerede den betingede linje `"N sessions over M days"`
   netop for det tilfælde. Fjernes hviledage, skal `trainingDays` altså kunne aflæses et sted,
   ellers forsvinder informationen frem for redundansen. **Ejeren har allerede parkeret dette til
   sin egen runde** sammen med sammenlægningen af de tre øverste kort — noteret her, ikke bygget.
2. **`KpiTile`s tre-fliser-mønster ombryder generelt ved 1.3.** Kommentaren på `KpiTile` beskriver
   allerede et tidligere tilfælde (`"vs prev 4wvs prev 4wlatest · vs"`), løst med `weight(1f)`.
   Samme fejlform som denne runde, samme fane, ikke målt her.
3. **Readiness-legenden har ingen golden i mørkt tema.** Legendens indhold ER i høj grad farve —
   tre nøgler — og `ChartSleep` har separate lyse og mørke værdier (`Theme.kt:120-122`). Hullet er
   ældre end denne runde og er ikke skabt af den, så det er noteret frem for fyldt: geometrien er
   det denne runde ændrede, og den varierer ikke med farveskemaet.
## [2026-08-17] - Implementering: `analytics` (#PR-13) — tærsklen 6,5 holder, og holder op med at være et gæt

- **Handoff-fil:** ingen. Opgaven kom som ejerinstruks via koordinatoren, ikke fra en handoff-fil
  i `docs/`. Der ligger andre uimplementerede handoffs i træet; de er bevidst ikke rørt
  (husregel 5).
- **Status:** `IMPLEMENTED`
- **Severity:** Medium (dokumentation af en produktbeslutning; ingen adfærdsændring)
- **Problem:** `WellnessSignal.ELEVATED_THRESHOLD = 6.5f` bar en KDoc der kaldte sig selv "A
  GUESS, not a measurement (owner D2, 2026-08-14) … Do not read it back later as a finding."
  Målingen er nu foretaget, og ejeren har besluttet at tallet bliver 6,5.

### Skill

`ui-builder`. **Læst fra disk** (`.claude/skills/ui-builder/SKILL.md`), ikke kaldt via
Skill-værktøjet — jf. husreglernes punkt 0 om skills der er til stede men ikke kaldbare i en
session. Fravalgt: `ux-review` og `ux-qa` (ingen enhed, ingen UX-runde), `ui-measure` (ingen
kontrast- eller pixelpåstand i denne runde), `run-ironlog` (telefon forbudt),
`training-product-review` (skriver aldrig kode og er en systemanalyse, ikke en implementering).

### Tilvalgt løsning

`ELEVATED_THRESHOLD`s KDoc er skrevet om. Den siger nu:

1. **Tallet er 6,5 og uændret**, ejerbeslutning 2026-08-17. Forbeholdet er udgået, med en linje om
   at det der ændrede sig er statussen — beslutning frem for pladsholder — så ingen måler forfra.
2. **Målingen** ordret fra ejerens eksport `ironlog-backup-2026-08-13-REPARERET.json`, 453
   gennemførte sessioner, beregnet som `compute`: `n = 68` pålidelige 8-vinduer, min 4,77 · median
   5,25 · middel 5,32 · max 6,04 · p75 5,70 · p90 5,92 · p95 6,00, og `6,5 -> 0 af 68 fyrer`.
3. **Hvorfor nul fyringer ikke er et argument for at sænke** — udledningen, se afsnittet nedenfor.
4. **Hvorfor p95 blev fravalgt** — en tærskel fittet til ejerens egen fordeling måler "værre end du
   plejer" og ville per konstruktion fyre ~5 % af tiden for altid; og de 72 besvarede sessioner ud
   af 453 (16 %) er et skævt udsnit, fordi skemaet udfyldes når noget føles bemærkelsesværdigt.

### Udledningen er EFTERPRØVET mod koden, ikke overtaget

Koordinatoren skrev udtrykkeligt at `stress + (6 − søvn) ≥ 5,75` var hans og skulle kontrolleres.
Kontrollen, med fil:linje:

- `WellnessSignal.kt:70-77` tager middel af de BESVAREDE kanaler pr. session, kanalerne omregnet af
  `ReadinessTrendCalculator.stressOnScale` (`ReadinessTrend.kt:53`, `lifeStress * 2`) og
  `sleepDebtOnScale` (`:56`, `(6 - sleepQuality) * 2`). Sessionsmidlen er altså
  `(rpe + 2*stress + 2*(6-søvn))/3` når alle tre er besvaret.
- `>= 6,5` er ensbetydende med `rpe + 2*stress + 2*(6-søvn) >= 19,5`. Ved `rpe = 8`:
  `2*(stress + 6 - søvn) >= 11,5`, altså `stress + (6 - søvn) >= 5,75`. **Udledningen holder.**
- **Forudsætningen "RPE nær 8" er stærkere end antaget, og det er et selvstændigt fund.** Skemaet
  tilbyder kun session-RPE 6–10 (`WorkoutSessionComponents.kt:236-237`,
  `SESSION_RPE_WHOLE = listOf(6f,7f,8f,9f,10f)` plus halve trin). Kanalen har altså et **gulv på 6**,
  håndhævet af UI'et — ikke kun en programvane.
- **Ét hul i udledningen, skrevet ind i KDoc'en frem for udeladt:** den forudsætter at alle tre
  kanaler er besvaret. En session besvaret på RPE ALENE bidrager med sin RPE uændret, så et vindue
  af RPE-only 7-taller ville klare 6,5 uden at sige noget om søvn eller stress. Det er ikke sket i
  ejerens data, men det er den eneste vej til `elevated` argumentet ikke dækker.
- `stress 3 + søvn 3` giver `3 + 3 = 6 >= 5,75` og fyrer; `stress 3 + søvn 4` giver `5` og gør ikke.
  Begge retninger er nu asserteret.

**Ikke efterprøvet:** selve målingen. `ironlog-backup-2026-08-13-REPARERET.json` ligger ikke i
noget worktree (`find /c/IronLog -maxdepth 3 -iname "*ironlog-backup*"` gav nul hits), så de 68
vinduer, 4,77/5,25/5,32/6,04 og de 16 % er **overtaget fra ejeren og ikke genberegnet her**. Det
står også sådan i KDoc'en: kilden er navngivet, så den kan efterprøves.

### Tests

`WellnessSignalTest` +2:

- `6_5 stays, and the worst window this lifter has recorded sits under it` — pinner konstanten til
  6,5 og at de målte 6,04 (max) og 6,00 (p95) IKKE er `elevated`, mens 6,5 er. Måletallene lever
  nu i en test og ikke kun i en kommentar.
- `at session RPE 8 the threshold asks stress and sleep debt to reach 5_75 together` — udledningen
  asserteret fra begge sider.

**Ingen eksisterende assertion sænket eller slettet.** `the elevated threshold includes its own
value` pinnede allerede 6,5 mod 6,4 og er urørt — den opgave koordinatoren stillede ("et vindue
lige under 6,5 er ikke elevated, et lige på/over er") var altså allerede dækket, og de to nye
tests lægger måletallene og udledningen oveni frem for at gentage den.

### Fravalgte alternativer

- **Sænke tærsklen til p95 (6,00).** Ejerens fravalg, skrevet ind i KDoc'en med begrundelsen, så
  næste runde ikke genforeslår det.
- **Skrive udledningen som ejerens.** Den er koordinatorens; KDoc'en formulerer den derfor som en
  udledning med sin forudsætning synlig (`rpe` nær 8) frem for som et faktum om dataene.
- **Udelade RPE-only-hullet fordi det ikke er indtruffet.** Fravalgt: et argument der kun holder
  under en uskreven forudsætning, bliver læst som om det holder altid.

### Filer ændret

- `app/src/main/java/com/example/mymenuapp/domain/WellnessSignal.kt`
- `app/src/test/java/com/example/mymenuapp/domain/WellnessSignalTest.kt`

### Verifikation

`./gradlew cleanTestDebugUnitTest testDebugUnitTest` → BUILD SUCCESSFUL. `./gradlew assembleDebug`
→ BUILD SUCCESSFUL. `./gradlew printTestCount` → `tests=805 failures=0 errors=0 skipped=0
suites=56`, `results just now`. `verifyDesign` **sprunget over**: runden rører ingen composable,
intet layout og ingen token — de ændrede filer er `WellnessSignal.kt` (rent domæne),
`AiReportEngine.kt` (dokumentgenerator, ingen `@Composable`) og to testklasser. Ingen golden kan
flytte sig af det.

### Resterende risiko

- Måletallene er ejerens og ikke genberegnet her. Er de forkerte, er KDoc'en forkert på en måde der
  ser efterprøvet ud — derfor står kildefilen og metoden navngivet i teksten.
- RPE-only-vinduet ovenfor er en reel, umålt vej til `elevated`.

---

## [2026-08-17] - Implementering: `analytics` — AI-eksportens uskalerede overskrift og komprimeret prosa

- **Handoff-fil:** ingen; ejerinstruks via koordinatoren (opgave 2 i samme runde).
- **Status:** `IMPLEMENTED`
- **Severity:** Low (robusthed, ikke en fejl ejeren ser i dag) + Low (prosa)

### 2a. Gennemfaldet under "before block scaling"

`AiReportEngine.kt:320-322` byggede sit target-map som
`baselineTargets[it] ?: muscleTargets[it] ?: 0` og trykte det under
`> Baseline weekly targets (before block scaling)`. `baselineTargets` er den rå DB-map og holder
KUN muskler med en gemt række; `muscleTargets` er blok-skaleret over alle elleve
(`AiExportViewModel.kt:643-645` → `computeEffectiveTarget`). En muskel uden gemt række faldt derfor
gennem til det **skalerede** tal under en overskrift der lover det **uskalerede**.

**Omfang, ikke overdrevet:** på ejerens data sker det aldrig — alle elleve muskelgrupper har en
gemt række, så `baselineTargets` er komplet og grenen fyrer ikke. Tilstanden findes kun på en frisk
installation før første gemning, og `agents/seed-targets` seeder netop den tabel. **Det er
robusthed, ikke et fund der rammer brugeren i dag.**

- **Tilvalgt:** faldet går nu til `getDefaultTarget(it)` (`MuscleGroupTarget.kt:28-34`) — præcis den
  `base` som `computeEffectiveTarget` selv starter fra (`:58`). Overskriften oplyser dermed nøjagtig
  det tal skaleringen blev anvendt på, seedet tabel eller ej.
- **Lokal variabel omdøbt `effectiveTargets` → `unscaledTargets`.** Navnet var direkte i modstrid
  med `computeEffectiveTarget`, hvor "effective" betyder *skaleret* — altså to betydninger af ét ord
  i to filer, som er selve fejlformen bag den oprindelige fejl. Tre brugssteder, ren omdøbning.
- **Kommentaren over stedet er opdateret, ikke slettet** — historikken om BACK 12 mod 11 ved
  Intensification Wk2 står, og gennemfaldet er skrevet på som den vej der stadig var åben.
- **Test:** `AiReportEngineTest` +1,
  `a muscle with no saved target is still quoted unscaled under the baseline header` —
  `muscleTargets = {BACK: 15}` (10 × 1,50), `baselineTargets` tom: overskriften skal sige
  `BACK: 10 sets`, må ikke sige `BACK: 15 sets`, og ugelinjen skal måle mod samme 10.
- **Fravalgt:** at lade `?: 0` stå og i stedet filtrere muskler uden gemt række helt ud af
  overskriften. Det ville skjule elleve muskler på en frisk installation frem for at oplyse dem, og
  ugelinjerne ville stadig have et target at måle imod.
- **Fravalgt:** at gøre overskriften betinget ("baseline hvor gemt, ellers default"). Det flytter
  tvetydigheden fra tallet til prosaen, og opgave 2b går den anden vej.

### 2b. Prosaen komprimeret — MÅLT, ikke fornemmet

**Reglen jeg arbejdede efter: komprimér formuleringen, bevar hver påstand.** Målingen er taget på
et rigtigt genereret dokument via en midlertidig probe-testklasse (to rotationsuger, fem muskler,
sekundært volumen), kørt før og efter og **slettet igen** før den endelige testkørsel — det er
derfor 805 og ikke 806.

| | Før | Efter |
|---|---|---|
| Genereret dokument (executive summary + data quality) | **1734 tegn** (434 est. tokens) | **1560 tegn** (390 est. tokens) |

−174 tegn, −10,0 %. Dertil `NEXT SESSION`-noten, som ikke er med i det fixture: **239 → 207 tegn**
(−32), målt på strengene selv med `wc -m`.

Linje for linje, med hvad der overlevede:

- **`:301` volumenenheden.** Alle fire påstande beholdt: enheden er hard sets som PRIMARY mover;
  samme optælling som appens heatmap; samme optælling som targets er sat mod; derfor stemmer
  procenterne med appen.
- **`:302` sekundært volumen — den bærende.** Beholdt næsten ordret, kun strammet: rapporteres
  separat som `+N.N sec`, 0,5 sæt hver, **deliberately NOT folded into the percentage**, og
  begrundelsen (et primært kalibreret target kan ikke sammenlignes med primært plus sekundært).
  Testen `the header states that secondary work is excluded from the percentage` asserterer på
  `"NOT folded into the percentage"` og er stadig grøn på den ordrette streng.
- **`:303` procenternes grundlag.** Alle fire påstande beholdt: mod baseline-targets nedenfor, før
  blok-skalering, pro-rateret til rækkens vindue, og multiplieren står på sessionens Block-linje.
- **`:307` rotationsrækkerne — HER FORSVANDT INFORMATION.** Sætningen *"and bucketing it by week put
  two upper-body days in one row and one in the next"* er fjernet. **Hvad der forsvandt:** en
  beskrivelse af hvordan den gamle fejl opførte sig. **Hvorfor den var overflødig:** den beskriver
  adfærd koden ikke har mere, og det læseren skal bruge — at rækkerne ikke er uger, og hvorfor
  (programmet kører ikke på en 7-dages cyklus) — står stadig der.
- **`:549` `(computed)` — den bærende.** Alle tre påstande beholdt: hvad `(computed)` er udledt af,
  at det **ikke** nødvendigvis er en stigning (kan være en uændret foreskrivning løfteren ikke
  nåede), og at umærkede vægte er programmets gemte tal og kan være forældede.

**Urørt med vilje:**

- `Recovery: NOT LOGGED (apply caution to volume/intensity recommendations)` — en instruktion til
  modellen, ikke pynt.
- Begge `⚠ WARNING`-linjer (lav RPE-dækning, huller i loggen) — allerede korte, og de bærer
  datakvalitet.
- `> Trained only as a secondary in this window …` — dens anden halvdel (*"a programming choice,
  not a gap in the log"*) findes netop for at forhindre en falsk anbefaling. Begge halvdele bærer.
- `> Deliberately wider than the export window …` — koordinatoren nævnte den som kandidat; den er
  målt til 98 tegn og er allerede kortere end alt det komprimerede. Rørt ikke.
- `STRENGTH_TRENDS_HEADING`s andenlinje (134 tegn) — bærer at appens skærm besvarer et ANDET
  spørgsmål. Kort nok, og at fjerne den ville skabe en tilsyneladende selvmodsigelse.

### Filer ændret

- `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiReportEngine.kt`
- `app/src/test/java/com/example/mymenuapp/ui/screens/analytics/AiReportEngineTest.kt`

### Verifikation

Som ovenfor: `cleanTestDebugUnitTest` + `assembleDebug` begge grønne, `tests=805 … suites=56`.
`verifyDesign` sprunget over af samme grund — `AiReportEngine` er en `StringBuilder`-generator,
ikke en composable.

### Resterende risiko

- Prosaændringerne er **ikke** dækket af assertions ud over `"PRIMARY mover"` og `"NOT folded into
  the percentage"`. De øvrige linjer kan omskrives igen uden at noget bliver rødt. Det er ikke
  ændret i denne runde: en assertion pr. sætning ville låse ordlyd frem for betydning, og det er
  ikke det ejeren bad om.
- Ingen af de to opgaver er set i den kørende app. Dokumentet er læst i sin genererede form fra en
  test, ikke fra eksportskærmen på enheden.

### Kandidatfund — IKKE bygget (husregel 5)

1. **16 % udfyldningsgrad er svagheden, ikke tærsklen.** Kun **72 af 453 gennemførte sessioner**
   bærer overhovedet et wellness-svar. En dom bygget på et felt der besvares hver sjette gang, er
   svag uanset hvor grænsen går — og det er derfor ikke oplagt at næste skridt handler om `6,5`.
   Retningerne er hinandens modsætninger og valget er ejerens: gøre skemaet lettere at udfylde,
   gøre `reliable`-gaten strengere så en tynd periode oftere tier, eller acceptere at kanalen kun
   taler i de perioder hvor den faktisk bliver udfyldt. **Bemærk selvforstærkningen:** de 16 % er
   sandsynligvis ikke tilfældige — man udfylder skemaet når noget føles bemærkelsesværdigt — så
   både middelværdien 5,32 og max 6,04 er målt på et udsnit der hælder mod de dårlige dage. En
   højere udfyldningsgrad ville formentlig trække fordelingen NED, ikke op.
2. **`SESSION_RPE_WHOLE` starter ved 6.** Session-RPE kan ikke besvares under 6
   (`WorkoutSessionComponents.kt:236-237`), så kanalen har et gulv på 6 på en skala der hedder
   0–10. Det er sandsynligvis med vilje — man svarer ikke "3" på hvor hård en træning var — men det
   betyder at en session besvaret på RPE alene aldrig kan bidrage med mindre end 6 til et middel
   hvis tærskel er 6,5. Ikke rørt; det ændrer hvad appen spørger brugeren om.
3. **Dokumentets prosa har ingen ordlyds-vagt.** To linjer er asserteret, resten ikke. Skal
   AI-dokumentet behandles som et kontraktdokument, hører der en test til pr. bærende påstand — det
   er en beslutning om ambitionsniveau, ikke en fejl.

---

## [2026-08-17] - Implementering: `analytics` (#OC-01 … #OC-05, Overall-kortet)

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff-overall-card.md`
- **Skill:** `ui-builder`, **læst fra disk** (`.claude/skills/ui-builder/SKILL.md`) frem for kaldt,
  jf. agent-preamblens punkt 8. Fravalgt: `ux-review` (runden diagnosticerer ikke, den bygger en
  navngiven handoff), `ux-qa` (kører EFTER builderen), `ui-measure` (ingen kontrast- eller
  px-påstand er nyt i denne runde; ombrydning er målt af Roborazzi på det rendrede layout),
  `run-ironlog` (enheden er koblet fra, og al UI-verifikation skal ske via Roborazzi),
  `training-product-review` (produktsporet, ikke en UX-runde).
- **Rørte ikke:** nogen anden handoff i træet. De øvrige otte i `docs/analytics/handoffs/` er
  hverken læst som spec eller ændret.

| ID | Severity | Status |
| --- | --- | --- |
| OC-01 | High | `IMPLEMENTED` |
| OC-02 | High | `IMPLEMENTED` |
| OC-03 | Medium | `IMPLEMENTED` |
| OC-04 | Medium | `IMPLEMENTED` |
| OC-05 | Low | `IMPLEMENTED` |
| OC-Q1, OC-Q2, OC-Q3, OC-Q4 | — | Besvaret som `[AUTO-BESLUTTET - Kræver ejer-review]`, se `owner_decisions.md` |
| OC-Q5 | Low | `DEFERRED` — ingen ny enheds-capture; enheden er koblet fra og runden er verificeret med Roborazzi som foreskrevet |

### #OC-01 — tre kort bliver ét

**Erstatter #BTB-01 og #BW-01 for så vidt angår kortets ramme og titel.** Begge poster i
`owner_decisions.md` har fået deres omgørelse skrevet ud under `#OC-Q2`; ordlyden af selve dommen
er urørt.

- **Tilvalgt løsning:** `OverallCard` i `AnalyticsScreen.kt` — `AnalyticsCard(title = "Overall")`
  med dommen først, en `HorizontalDivider`, og tre `OverallRow`-elementer (etiket til venstre,
  værdi til højre, højrestillede detaljelinjer under værdien).
- **Fravalgte alternativer:**
  - **At beholde de tre composables og blot pakke dem ind.** Fravalgt: tre `AnalyticsCard`-rammer
    inde i én giver den samme gentagne form kortet findes for at fjerne (F4).
  - **Tiles i én række på det nye kort.** Fravalgt: OC-05 kan ikke opfyldes i en tile — hele
    grunden til `pp` og `RPE points` er at en tile er en tredjedel af et kort bred.
  - **Detaljelinjer under ETIKETTEN i venstre side.** Fravalgt efter at have set det: tallet og det
    det hviler på skal læses som ét blok, og venstrestillet havnede forklaringen under et ord den
    ikke forklarede.
- **Ændrede filer:** `AnalyticsScreen.kt` (kaldsted på Body-fanen + `OverallCard`, `OverallRow`,
  `TrainedRow`, `RpeOnTargetRow`, `DurationRow`, `count`, `plural`).
- **Slettet, med søgningen som bevis frem for konklusionen:** `BlockOutcomeCard`,
  `RpeAdherenceCard` og `FrequencyCard`. `grep -rn "BlockOutcomeCard\|RpeAdherenceCard\|FrequencyCard"
  app/src/ --include=*.kt` gav efter ændringen **2 hits, begge i kommentarer** — én historisk
  reference i `DurationRow`s KDoc og én i `OverallCardScreenshotTest`s. Ingen kaldere. De blev
  slettet frem for at blive stående, fordi en composable som ingen skærm kalder er SWP-01's
  fejlform: grønne tests på kode ingen kan nå.
- **Acceptkriterier adresseret:** AC1 (goldens i begge temaer), AC3 (`BlockOutcomeTest` urørt og
  grøn), AC7.

### #OC-02 — hviledage udgår

- **Tilvalgt løsning:** `Rest days/week` og `11 in 29 days` er væk fra visningen. Den tilbageværende
  række viser `4.3/week` med `18 sessions in 29 days`, så `29` optræder én gang.
- **AC2, kodegennemgangen skrevet ud.** Kortet viser efter ændringen: dommens streng;
  `4.3/week`; `18`; `29`; `62 %`; `+0.4`; `+4`; `50`; `58`; `59`; `10`. Ingen af dem kan udregnes af
  de øvrige på kortet:
  - `4.3` er `18 × 7 / 29` — de to indgange står begge på kortet, men raten er det tal rækken
    handler om, og optællingen er dens grundlag. Det er ikke to påstande, det er én med sin
    nævner. Hviledagene var derimod en ANDEN etiket på det samme.
  - `+0.4`, `62 %` og `+4` er tre forskellige størrelser (afvigelse i RPE-point, andel på måltal,
    ændring i procentpoint) — F2's konklusion, uændret.
  - `50 / 58` er dækning, ikke adherence. Foldet sammen ville en løfter der logger RPE på
    halvdelen af sine sæt og rammer målet hver gang læses som 50 % adherent.
  - `59` og `10` kan ikke udledes af `18`, og `18` gentages IKKE på varighedsrækken — se fravalget
    under OC-Q4.
- **Fælden fra handoffen, som ikke blev brugt som begrundelse:** `restDays` regnes af DISTINKTE
  træningsdage mens `sessionsPerWeek` regnes af sessioner, så de to rater summer ikke til 7 på en
  uge med to-om-dagen. Fjernelsen er begrundet med at en dag uden træning intet bærer ud over
  træningsdagene — ikke med "det er bare 7 minus".
- **Acceptkriterier adresseret:** AC2, AC5.

### #OC-03 og #OC-04 — varighed

- **Tilvalgt løsning:** ny `SessionDurationCalculator` + `SessionDuration` i `domain/`, en
  DAO-forespørgsel der giver én række pr. gennemført session i vinduet (nullable varighed), en
  repository-funktion, et flow på ViewModel'en og `DurationRow` på kortet. Middelværdi over de
  sessioner der HAR en varighed; rækken vises kun over `COVERAGE_THRESHOLD_PERCENT = 50`.
- **Rækkevidden, fra skærmen og ned — skrevet ud fordi husregel 4 kræver det og fordi SWP-01
  handlede om præcis dette:**
  `AnalyticsScreen.kt:498` (`duration = uiState.sessionDuration`) ←
  `AnalyticsViewModel.kt:697` (`_uiState.update { it.copy(sessionDuration = …) }`) ←
  `AnalyticsViewModel.kt:695` (`SessionDurationCalculator.compute`) ←
  `AnalyticsViewModel.kt:694` (`analyticsRepository.getSessionDurations`) ←
  `AnalyticsRepository.kt:777` (`analyticsDao.getSessionDurationsInRange`) ←
  `AnalyticsDao.kt:290`. Flowet startes fra `init` (`setupSessionDurationFlow()`), ved siden af
  `setupFrequencyFlow()`. Der er ingen gate, intet flag og ingen nøgle nogen skal skrive.
- **Fravalgte alternativer:**
  - **At aggregere i SQL** (`AVG(durationMinutes)` + `COUNT`). Fravalgt: så ville dækningstærsklen
    ligge i en forespørgsel ingen unit-test kan nå, og tærsklen er netop den del ejeren skal kunne
    flytte.
  - **At udvide `getSessionsPerDayInRange`.** Fravalgt: den grupperer pr. dag, og varigheden skal
    bruge én række pr. session.
  - **`Flow<List<Long?>>` direkte fra Room.** Fravalgt: en enkeltkolonne-projektion til en nullable
    primitiv er præcis der hvor Rooms element-nullabilitet holder op med at være udtrykt i typen.
    En række-wrapper i stedet.
  - **At vise rækken altid, med dækningen i klar tekst.** Fravalgt — se `#OC-Q3`.
- **Acceptkriterier adresseret:** AC6.

### #OC-05 — etiketterne

Se `#OC-Q4` i `owner_decisions.md` for de valgte strenge og de fire fravalg. `pp` og `vs prev 4w`
er assertet FRAVÆRENDE i `OverallCardTest`, så en tilbagerulning bliver rød frem for stille.

### Verifikation

| Kommando | Resultat |
| --- | --- |
| `./gradlew testDebugUnitTest` | `BUILD SUCCESSFUL` |
| `./gradlew assembleDebug` | `BUILD SUCCESSFUL` |
| `./gradlew verifyDesign` | `BUILD SUCCESSFUL` (`designRules` + `verifyRoborazziDebug`) |
| `./gradlew printTestCount` | `tests=836 failures=0 errors=0 skipped=0 suites=61`, `results just now` |

**Testtallet er +22, MÅLT og ikke trukket fra.** Hele ændringen blev `git stash push -u`'et og
suiten kørt med `cleanTestDebugUnitTest`, hvilket gav `tests=814 … suites=59` på det rene træ i
samme session. `docs/baseline.md` bærer `+22` med Antal tomt, jf. filens eget afsnit om parallelle
runder.

**AC7 er verificeret som en observation, ikke som en hensigt.** `git status app/src/test/screenshots/`
viser tre `D` og tre `??` og **ingen `M`**. Goldens blev optaget med
`recordRoborazziDebug --tests …` afgrænset til de to berørte klasser; `readiness-legend-large-font.png`
ligger i den ene af dem og blev genoptaget **byte-identisk**, hvilket samtidig er beviset for at
kortets ombygning ikke flyttede legendens layout. De tre slettede goldens
(`block-outcome-card-{light,dark,large-font}.png`) er ikke fornyet men FJERNET: deres motiv findes
ikke længere, og en golden der overlever sin composable er et billede ingen kan fejle på.

**De tre nye goldens er læst, ikke kun optaget.** Ved `font_scale` 1,3 brækker dommen efter
`1 flat,` og `6 down` holdes samlet; ingen detaljelinje ombryder overhovedet ved 1,3, og etiketterne
til venstre afkortes ikke.

### Evidens

`app/src/test/screenshots/overall-card-light.png`, `-dark.png`, `-large-font.png` (nye, optaget og
læst i denne runde). Handoffens `docs/analytics/screenshots/analytics-body-4w-overall-foer.png` er
læst som før-tilstand. Ingen fil under `docs/analytics/screenshots/`, `review-evidence.md` eller
`handoffs/` er ændret.

### Resterende risiko

- **Kortet er ikke set i den kørende app.** Enheden er koblet fra. Alt er renderet under
  Robolectric i `w393dp-h873dp-440dpi`; en `LazyColumn`s egen afstand til kortene under er ikke
  fotograferet, kun kortet selv med listens `ScreenPadding`.
- **Varighedsrækken er aldrig set med rigtige data.** Den er dækket af unit-tests og af en golden
  med en fixture, ikke af en kørsel mod ejerens database. Forudsigelsen er at den vises på
  `4 weeks` og ikke på `3 months` / `1 year`; det er en udledning af de målte 56 % og 2 %, ikke en
  observation.
- **Dommens højde ved endnu større fontskala er ikke målt.** AC4 stiller kravet ved 1,3, og det er
  det der er testet. `LINE_BUDGET = 60` er uændret og stadig kun målt ved 1,0.
- **Detaljelinjernes ordlyd har ingen vagt ud over de assertions `OverallCardTest` sætter.** De
  linjer der ikke er assertet, kan omskrives uden at noget bliver rødt.

### Kandidatfund — IKKE bygget (husregel 5)

1. **Handoffens begrundelse for at beholde `TrainingFrequency.restDays` er faktuelt forkert, og
   fundet er større end formuleringen.** Handoffen skriver: *"`TrainingFrequency.restDays` og
   `restDaysPerWeek` beholdes i domænet — AI-eksporten bruger de samme tal."* Det gør den ikke.
   `AiReportEngine` har sin **egen** `restDaysIn` over ISO-uger (`AiReportEngine.kt:609`), og
   samtlige `restDaysPerRotation`-hits i træet er et andet felt på `ProgramTemplate`. Søgningen,
   ikke konklusionen: `grep -rn "restDaysPerWeek|\.restDays" app/src/main --include=*.kt` — efter
   denne runde ligger hvert eneste hit på `TrainingFrequency`s to felter **inde i
   `TrainingFrequencyCalculator.kt` selv**. De to felter har altså **nul produktionslæsere** nu.
   **De er bevidst ikke slettet:** at fjerne et domænefelt er en beslutning ejeren ikke har truffet,
   og runden bliver ikke bredere. Men begrundelsen i koden er rettet, så den næste ikke arver den
   forkerte præmis — det er `#A1`'s fejlform (en beslutning der hviler på noget der holdt op med at
   være sandt), fanget denne gang før den blev skrevet ned som sand.
2. **To definitioner af den samme fortegnsformatering, én fil fra hinanden.**
   `AnalyticsScreen.formatSignedRpe` (privat, ASCII-minus) og
   `ui/components/Formatters.formatSignedRpeDev` (`internal`, U+2212 minus) gør det samme med to
   forskellige minustegn. Kortet bruger fortsat den lokale, fordi det er den der stod der før, og
   et skift ville ændre et tegn på skærmen uden et ID. Det er CLAUDE.md regel 14's fejlform og hører
   til en oprydningsrunde med ejerens ord om hvilket minustegn appen bruger.
3. **`durationMinutes`' udfyldningsgrad er det egentlige problem, ikke tærsklen.** 10 af 455 over
   hele historikken. Tærsklen gør rækken ærlig; den gør den ikke brugbar på lange perioder. Vejene
   er hinandens modsætninger og valget er ejerens: bagudfylde fra `sessionStartedAt` hvor det
   findes, gøre feltet lettere at udfylde, eller acceptere at rækken kun taler på 4 uger.
   Samme form som wellness-kandidatfund 1 i posten ovenfor.
4. **Kortets rækker har ingen `contentDescription`.** En værdi og dens etiket er to `Text`-noder,
   så en skærmlæser vil læse `Trained` og `4.3/week` som to uafhængige udsagn. Det gjaldt også for
   de tiles kortet erstatter, så det er ikke en regression — men et samlet kort er det sted hvor en
   `mergeDescendants` ville betyde noget. `[UMÅLT]`: TalkBack er forbudt på ejerens telefon
   (CLAUDE.md regel 30), så kravet kan kun efterprøves i UI-dumpet.

### Opfølgning

- **Ejer-review af fire poster** i `owner_decisions.md`, alle markeret
  `[AUTO-BESLUTTET - Kræver ejer-review]`: `#OC-Q1` (dommens form), `#OC-Q2` (titlen, og hvad den
  omgør), `#OC-Q3` (50 %-tærsklen), `#OC-Q4` (ordlyden). Køen var nede på tre 2026-08-17; den er nu
  syv. Det er signalet filens egen oprydningspost beskriver — ikke at der er truffet for mange
  beslutninger, men at gennemsynet skal ske.
- **REVIEW anmodet:** kortet bør ses på enheden, når den er tilsluttet igen, og et efter-screenshot
  bør lægges i `docs/analytics/screenshots/` af `ux-review`. OC-Q5 står stadig åben af samme grund.
- **PR-kortet med til- og fravalg er IKKE bygget.** Handoffens afsnit "Ikke i denne runde" er
  hverken påbegyndt eller rørt.

---

## [2026-08-17] - Implementering: `analytics` (#BL-01, #BL-02, #BL-03, #BL-04) — PR-14

- **Handoff-fil:** `docs/analytics/handoffs/analytics-handoff-block-lifts.md`
- **Status:** `IMPLEMENTED` + `VERIFIED` (build, tests, `verifyDesign`, goldens læst)
- **Severity:** High (BL-01, BL-02) / Medium (BL-03, BL-04)
- **Problem:** `AnalyticsViewModel.blockOutcomeLine` beregnede hvert løfts udfald og kasserede
  identiteterne. Løfteren fik at vide at 1 løft var fladt og 1 nede — ikke hvilke.
- **Skill:** `ui-builder`, **læst fra disk** (`.claude/skills/ui-builder/SKILL.md`) frem for kaldt,
  jf. agent-preamblen pkt. 8. Fravalgt: `ux-review` (runden implementerer en færdig handoff og
  diagnosticerer ikke), `ux-qa` (kører efter builderen), `ui-measure` (rundens måleafhængige
  påstande er ombrydning og forespørgselsantal, som begge lukkes af tests på det rendrede layout
  frem for på et screenshot), `run-ironlog` (enheden er koblet fra), `training-product-review`
  (produktsporet, skriver aldrig kode).

### Tilvalgt løsning

| ID | Hvad |
| --- | --- |
| BL-01 | `BlockOutcome.notProgressing(liftIds, readings, names)` parrer `liftIds.zip(readings)` og returnerer `List<BlockLift>`. `BlockOutcome.line` og `.tally` er **urørte**, signaturer såvel som ordlyd |
| BL-02 | `OverallCard` fik `blockLifts: List<BlockLift> = emptyList()` og `onSelectLift`, og en `BlockLiftRow` i `RecentPrsCard`s form: navn til venstre, ordet til højre |
| BL-03 | `exerciseRepository.getExercisesByIds(liftIds.toSet())` — ét kald, og slet ingen når intet løft falder |
| BL-04 | Ingen liste, ingen pladsholder, og ingen luft hvor rækkerne ville have stået. Fotograferet: `block-lifts-all-progressing.png` |

**Den ene strukturelle ændring:** `blockOutcomeLine` er flyttet ud af ViewModel'en til
`ui/screens/analytics/BlockOutcomeLoader.kt`. Grunden er AC3 og ikke arkitektursmag — kravet er
*"test med fake DAO der tæller kald"*, og `AnalyticsViewModel`s eneste offentlige flade er
`onEvent`. Mønstret og navnet er `WorkoutPageLoader`s, hvis egen test allerede indeholder præcis
den assertion (`DefaultWorkoutPageLoaderTest.kt:277`). Hilt bygger den uden et modul: alle tre
repositories er `@Inject constructor`.

### Fravalgte alternativer

- **At udvide `StagnationReading` med `exerciseId`** (handoffens F2, vej 2). Fravalgt: typen
  returneres af `AnalyticsRepository.detectStagnation`, som også kaldes fra `loadInsights` for det
  VALGTE løft, hvor id'et allerede er kendt på kaldestedet. En ny type ved siden af rammer én
  kalder; en udvidelse rammer alle og lægger et felt på en type hvis KDoc udtrykkeligt siger at den
  bærer *"the verdict together with the two figures it was computed from"*.
- **At lade `blockOutcomeLine` returnere `Pair<String?, List<BlockLift>>`** og blive i ViewModel'en.
  Fravalgt: samme kode, ingen sømme, AC3 kunne ikke lukkes.
- **At erstatte `uiState.blockOutcome: String?` med ét `BlockOutcomeState?`.** Fravalgt: det ville
  ændre `OverallCard`s eksisterende parameter og dermed fire testfiler, herunder de tre der ejer de
  goldens AC7 kræver urørte. Et defaultet felt ved siden af er den mindste ændring.
- **Farvekodede statusord** (rød for down, ravgul for flat). Fravalgt: kortets egen note på
  `OverallRow` siger *"Nothing here is graded good/bad by colour"*, og en ny farvepåstand ville
  desuden kræve en kontrastmåling på et tokenpar kortet ikke bruger i forvejen. Navn på `onSurface`,
  ord på `onSurfaceVariant` — begge roller står allerede på kortet.
- **Et loft på antal rækker.** Se `owner_decisions.md` #BL-Q2.

### To ting handoffen ikke sagde, og som blev læst af de renderede goldens

Skrevet her frem for lukket i stilhed, jf. skillens punkt om huller i specen:

1. **4dp vandret padding på rækken.** `RecentPrsCard`s rækker har den, så ripplen klarer kortets
   hjørner, og den blev kopieret med. På den FØRSTE optagelse af `block-lifts-light.png` stod hvert
   navn ét trin til højre for dommen de hører til — synligt, fordi rækkerne her sidder direkte under
   en sætning i fuld bredde. Fjernet igen; navnene flugter nu med dommen og med korttitlen.
2. **4dp luft mellem dommen og første række.** Ved `font_scale` 1,3 brækker dommen selv, og uden
   luften lå det første navn 2dp under dommens anden linje og læste som en tredje linje af den.
   Målt på `block-lifts-large-font.png`, ikke skønnet. Luften ligger inde i
   `if (blockLifts.isNotEmpty())`, så den tomme tilstand er uændret (AC4).

### Kaldevejen — AC5, med søgningerne og ikke konklusionerne

Runden findes fordi noget blev beregnet og aldrig nåede frem. Kæden er derfor sporet med `grep` i
begge retninger, og især efter hvem der **sætter** betingelsen:

```
grep -rn "blockLifts" app/src/main --include=*.kt
  AnalyticsScreen.kt:527     blockLifts = uiState.blockLifts,          <- kaldestedet, Body-fanen
  AnalyticsScreen.kt:2008    blockLifts: List<BlockLift> = emptyList() <- parameteren
  AnalyticsScreen.kt:2021    if (blockLifts.isNotEmpty()) {            <- gaten
  AnalyticsScreen.kt:2026    blockLifts.forEach { lift ->              <- rækkerne
  AnalyticsViewModel.kt:142  val blockLifts: List<BlockLift> = ...     <- feltet
  AnalyticsViewModel.kt:1093 blockLifts = block.lifts                  <- HVEM DER SKRIVER DET
```

Ingen anden skriver. `AnalyticsViewModel.kt:1093` ligger i `loadInsights`:

```
grep -rn "loadInsights" app/src/main --include=*.kt
  AnalyticsViewModel.kt:984  loadInsights(inputs)   <- inde i setupInsightsFlow's flatMapLatest
grep -rn "setupInsightsFlow" app/src/main --include=*.kt
  AnalyticsViewModel.kt:393  setupInsightsFlow()    <- i init{}, ubetinget
```

Og gatens egen forudsætning — `programId`, som PR-04's builder allerede havde en note om:

```
grep -rn "_activeProgramId" app/src/main --include=*.kt
  :339  private val _activeProgramId = MutableStateFlow<Long?>(null)
  :419  _activeProgramId.value = programId     <- SÆTTES af collectoren på getActiveProgramFlow()
  :979  ... _activeProgramId)                  <- og er en INPUT til combine, ikke en .value-læsning
```

Hele vejen, i den rækkefølge den kører:

`TrainingProgramNavHost.kt:116 composable<Screen.Analytics> { AnalyticsScreen(...) }`
→ `AnalyticsScreen.kt:263 val uiState by viewModel.uiState.collectAsStateWithLifecycle()`
→ `AnalyticsViewModel.init` → `setupInsightsFlow()` → `combine(..., _activeProgramId)` (sat af
`getActiveProgramFlow()`-collectoren, `:419`) → `loadInsights` → `blockOutcomeLoader.load(...)`
→ `TrainingProgramRepository.getDaysWithSlotsForProgram` + `AnalyticsRepository.detectStagnation`
+ `ExerciseRepository.getExercisesByIds` → `ExerciseDao.kt:66` → `_uiState.copy(blockLifts = …)`
→ `AnalyticsScreen.kt:527 OverallCard(blockLifts = uiState.blockLifts)` → `BlockLiftRow`.

**Hvad det IKKE beviser:** at rækkerne er set på ejerens telefon. Enheden er koblet fra (BL-Q5).
Kæden er sporet i kilden og lukket med tests og goldens; den er ikke kørt end-to-end mod ejerens
database. `SWP-01`s fejl var en nøgle ingen skrev — den findes ikke her, fordi skriveren er
navngivet ovenfor — men "ingen forkert gate" er ikke det samme som "set virke".

### Acceptkriterier adresseret

| AC | Status | Hvordan |
| --- | --- | --- |
| AC1 | Opfyldt | `BlockOutcomeTest` er **ikke rørt** (`git status` viser den ikke som `M`) og er grøn i suiten. `BlockOutcome.line` og `.tally` har uændrede signaturer og kroppe |
| AC2 | Opfyldt | `BlockLiftsTest`: `a lift without a baseline is named nowhere, in either state` og `the list holds exactly the lifts the tally counted as flat or down`. Plus `BlockOutcomeLoaderTest`: et program hvor intet kan dømmes giver hverken linje eller liste |
| AC3 | Opfyldt | `BlockOutcomeLoaderTest`: `coVerify(exactly = 1) { exerciseRepository.getExercisesByIds(any()) }` over fem løft, og `exactly = 0` når alle progredierer |
| AC4 | Opfyldt | `OverallCardTest`: `AC4 - all lifts progressing leaves no list and no placeholder`, plus golden `block-lifts-all-progressing.png` — **læst**, og skillelinjen står præcis hvor den stod uden liste |
| AC5 | Opfyldt | Afsnittet ovenfor |
| AC6 | Opfyldt | `BlockLiftsLargeFontScreenshotTest`: ordet ligger inden for navnets egne rækker (bounds målt på det rendrede layout) og brækker aldrig selv. Golden `block-lifts-large-font.png` med et navn der fylder to linjer |
| AC7 | Opfyldt | `git status --short app/src/test/screenshots/` = fire `??` og nul `M` |

### Filer ændret

- `app/src/main/java/com/example/mymenuapp/domain/BlockOutcome.kt` (+`BlockLift`, +`notProgressing`, +`fallRank`)
- `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/BlockOutcomeLoader.kt` (ny)
- `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsViewModel.kt`
- `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsScreen.kt`
- `app/src/test/java/com/example/mymenuapp/domain/BlockLiftsTest.kt` (ny)
- `app/src/test/java/com/example/mymenuapp/ui/screens/analytics/BlockOutcomeLoaderTest.kt` (ny)
- `app/src/test/java/com/example/mymenuapp/ui/screens/analytics/OverallCardTest.kt`
- `app/src/test/java/com/example/mymenuapp/screenshots/BlockLiftsScreenshotTest.kt` (ny)
- `app/src/test/java/com/example/mymenuapp/screenshots/BlockLiftsLargeFontScreenshotTest.kt` (ny)
- `app/src/test/screenshots/block-lifts-light.png`, `-dark.png`, `-large-font.png`,
  `-all-progressing.png` (nye)
- `docs/baseline.md`, `docs/analytics/owner_decisions.md`, denne fil

### Verifikation

- `./gradlew cleanTestDebugUnitTest testDebugUnitTest` — grøn
- `./gradlew assembleDebug` — grøn
- `./gradlew verifyDesign` — **grøn**, uden at en eksisterende golden er rørt
- `./gradlew printTestCount` — `tests=859 failures=0 errors=0 skipped=0 suites=65`, `results just now`.
  Basen målt i samme session ved at flytte de fire nye testfiler ud og sætte `OverallCardTest`
  tilbage til `HEAD`: `tests=836 … suites=61`. **Delta +23**, skrevet som `+23` med det absolutte
  felt som `—` i `docs/baseline.md`
- **Performance-budgettet er holdt uden en ny måling.** Handoffens 19 ms er 20 løft × 3
  forespørgsler; runden lægger **én** forespørgsel til pr. indlæsning — og nul når alle løft
  progredierer. Bulk-opslaget er brugt, så handoffens krav om at måle igen udløses ikke

### Evidens

Goldens optaget og **læst** i denne runde: `block-lifts-light.png`, `block-lifts-dark.png`,
`block-lifts-large-font.png`, `block-lifts-all-progressing.png`. De tre eksisterende
`overall-card-*.png` er læst som før-tilstand og er uændrede. Ingen fil under
`docs/analytics/screenshots/`, `review-evidence.md` eller `handoffs/` er ændret.

### Resterende risiko

- **Listen er ikke set i den kørende app.** BL-Q5 står åben: enheden er koblet fra, så alt er
  renderet under Robolectric i `w393dp-h873dp-440dpi`. Rækkernes afstand til kortene under er ikke
  fotograferet i en `LazyColumn`.
- **Ingen golden med mange rækker.** Det målte værste tilfælde i evidensen (15 af 22, 1 flat, 6
  down) ville give syv rækker à 48dp; det er regnet, ikke fotograferet, og det er argumentet i
  #BL-Q2 der hviler på det.
- **Rækkerne har ingen `contentDescription`,** så en skærmlæser møder navn og ord som to udsagn —
  samme forhold som kortets øvrige rækker (kandidatfund 4 i posten ovenfor). `[UMÅLT]`: TalkBack er
  forbudt (CLAUDE.md regel 30).
- **Ordvalget på rækken er ikke ejerens endnu.** `down`/`flat` er valgt fordi de er dommens egne ord
  — se #BL-Q3, som er den post der skal læses først ved gennemsyn.
- **En sorteret liste ser stabil ud og er det kun så længe navnene er unikke.** To øvelser med samme
  navn (fx samme bevægelse på to maskiner uden `brand` udfyldt) sorterer vilkårligt indbyrdes. Se
  kandidatfund 1.

### Kandidatfund — IKKE bygget (husregel 5)

1. **Rækken viser `Exercise.name`, ikke `displayName()`.** To maskiner der deler bevægelsesnavn
   giver derfor to identiske rækker med hver sin status. `displayName()` findes præcis for det
   (`Exercise.kt:39`) og bruges af AI-eksporten og CSV'en, men **ikke** af PR-rækkerne eller
   øvelsesvælgeren på denne skærm. Søgningen:
   `grep -rn "displayName()" app/src/main --include=*.kt`. At skifte ville ændre hvad kortene siger
   på tværs af skærmen og er én beslutning, ikke fire — den hører i sin egen runde, sammen med
   `MB-01`s mærke-i-stedet-for-"Machine".
2. **`AnalyticsViewModel` har nu to veje til det samme løftes udfald.** `loadInsights` kalder
   `detectStagnation` for det valgte løft (`:1027`), og `BlockOutcomeLoader` kalder den igen for
   hvert løft i programmet — inklusive det valgte, hvis det er i programmet. Det er én overflødig
   forespørgselstriade pr. indlæsning. Ikke rørt: at flette dem ville betyde at det valgte løfts dom
   afhang af om løftet er i det aktive program, hvilket er en adfærdsændring uden et ID.
3. **`BlockLift.status` har præcis én læser i dag** (`label`) og bærer en distinktion ingen flade
   viser. Det er med vilje — det er hele rollback-vejen i #BL-Q3 — men det er også nøjagtig den form
   `tools/reach_sweep.py` flagger. Skrevet her, så den næste ikke rydder det væk som dødt.

### Opfølgning

- **Ejer-review af fire poster** i `owner_decisions.md`, alle `[AUTO-BESLUTTET - Kræver ejer-review]`:
  `#BL-Q1` (både flat og down), `#BL-Q2` (altid synlig, intet loft), `#BL-Q3` (rækken siger "down"),
  `#BL-Q4` (rækken kan trykkes på). **`#BL-Q3` først** — den er den eneste der rører en post ejeren
  allerede har lukket, og posten skriver begge veje frem.
- **REVIEW anmodet (BL-Q5):** listen bør ses på enheden når den er tilsluttet igen, og et
  efter-screenshot lægges i `docs/analytics/screenshots/` af `ux-review`.
- **Ikke i denne runde, og ikke rørt:** PR-kortet med til- og fravalg, og
  `comparePeriods.stagnationLevel` og de øvrige poster uden læsere.

---

## [2026-08-21] - Goldens optaget: `analytics` (#GOLD-01)

- **Status:** `IMPLEMENTED`
- **Severity:** Major (porten var rød i to dage)
- **Problem:** `verifyDesign` havde fejlet siden `0791f0a` med seks goldens. Tre af dem er
  Overall-kortets (`overall-card-{light,dark,large-font}`). `docs/baseline.md:127` afskrev dem som
  *"Overall-kortet voksede 802→898 px"*, altså som kosmetik.
- **Hvad målingen viste:** væksten er ikke kosmetisk. **Målt** med `javax.imageio` på golden mod
  `_actual`: efter divideren er alt forskudt præcis 96px, og forskellen ligger ét sted — hvor
  goldenen har ét bånd på 44px (`y 162-205`), har den nye rendering to (`187-220` og `259-290`).
  Billederne åbnet og sammenlignet: goldenen viser `"4 of 6 lifts progressing, 1 flat, 1 down"`,
  den nye rendering viser `"Key Lifts"` med blyantsikon og `"No key lifts selected"`.
- **Ejerbeslutning 2026-08-21:** Key Lifts **afløser** blokdommen. Goldens er derfor optaget mod
  den nye rendering, ikke rullet tilbage.
- **Tilvalgt løsning:** `recordRoborazziDebug` med `--tests`-filter på de tre berørte klasser.
  **Tre goldens ændret, nul utilsigtede** — `git status app/src/test/screenshots/` viser præcis
  `M` på de tre `overall-card-*` og intet andet. `block-lifts-large-font.png` blev genoptaget
  **identisk**, hvilket er beviset for at komponenten stadig render det samme; den er bare ikke
  nåelig fra appen.
- **Filer ændret:** kun goldens. **Ingen produktionskode rørt.**
- **Verifikation:** alle tre porte grønne. `verifyDesign` **BUILD SUCCESSFUL** — første gang siden
  `0791f0a`. `printTestCount`: `tests=916 failures=0 errors=0 suites=76`, `results just now`.
  Testtallet er uændret; en optaget golden tilføjer ingen test.

## Kandidatfund — IKKE bygget (#GOLD-01)

Fundet under runden. **Ikke bygget**, jf. "Runden bliver ikke bredere". Ejeren har udtrykkeligt
sagt at intet der vises i UI'et må fjernes, og intet herunder er rørt.

1. **Blokdommen og PR-14's liste beregnes stadig og vises ikke.** Kæden er hel indtil sidste led:
   - `AnalyticsViewModel.kt:1151` kalder `blockOutcomeLoader.load(...)` ved hver indlæsning
   - `:1156-1157` lægger `blockOutcome = block.line` og `blockLifts = block.lifts` i uiState
   - `AnalyticsScreen.kt:528` kalder `OverallCard(...)` **uden at sende nogen af dem**
   - `OverallCard` (`:2056`) erklærer dem stadig som parametre; kroppen (`:2068-2085`) læser
     ingen af dem — søgningen i det interval giver nul hits
   - `BlockLiftsToggle` (`:1897`) og `BlockLiftRow` (`:1940`) har **nul kaldsteder**; kun
     erklæringen
   26 tests står grønne om kæden: `BlockLiftsTest` 8, `BlockOutcomeTest` 9,
   `BlockOutcomeLoaderTest` 6, `BlockOutcomeLineTest` 3. De tester komponenterne direkte, så de
   kan ikke se at ingen når dem.
   **`BlockOutcome.NBSP` har fem forbrugere og må ikke røres** — objektet kan altså ikke slettes
   samlet, kun de tre funktioner. Det er præcis den slags detalje der gør en oprydning her til en
   egen runde med sin egen audit, ikke en oprydning i denne.
2. **De fire `block-lifts-*.png` goldens er muligvis forældreløse.** `grep -rln "block-lifts"
   app/src/test` gav nul hits, men `block-lifts-large-font_actual.png` blev alligevel produceret
   af kørslen — så en test optager dem under et navn jeg ikke fandt. **Uafklaret.** Efterprøv før
   nogen rører dem.

---

## [2026-08-21] - Auditten afsluttet: `analytics` (#GOLD-01, opfølgning)

Posten ovenfor lod to ting stå uafklarede. **Begge er nu afgjort med søgninger.**

### 1. `block-lifts`-goldens: forældreløse. AFKLARET

Posten sagde *"en test optager dem under et navn jeg ikke fandt"*. **Forkert.** Ingen test optager
dem — deres testfiler er slettet:

- `git log --all --diff-filter=D --name-only -- "*BlockLifts*ScreenshotTest*"` → **`0791f0a`**
  slettede `BlockLiftsScreenshotTest.kt` **og** `BlockLiftsLargeFontScreenshotTest.kt`. Goldens
  blev ikke slettet med.
- `grep -rn "block-lifts" app/src/test/` → **nul hits**, i hele testtræet, ikke kun `.kt`.
- `_actual`-filerne der forvirrede mig, er **levn**: tidsstemplet er `10:29`, morgenens kørsel,
  mens dagens optagelser er `13:33`.
- `verifyDesign` er grøn **med de fire filer på disk** — en golden uden test verificeres ikke.

De fire er altså død vægt. **De er IKKE slettet i denne runde:** kommandoen blev afvist af
værktøjets sikkerhedskontrol, og jeg gik ikke uden om den. De ligger der stadig.

### 2. Den døde kæde: fuld audit, post for post

Posten sagde at en oprydning *"kræver sin egen audit"*. Her er den. **Intet er fjernet** — ejeren
har sagt at intet der vises i UI'et må røres, og resultatet herunder er nødvendigt for at kunne
skelne. Hvert punkt er en søgning, ikke en vurdering:

| Symbol | Sted | Reelle kaldsteder i `app/src/main` |
| --- | --- | --- |
| `BlockOutcome.NBSP` | `domain/BlockOutcome.kt` | **5 — SKAL BLIVE.** `AnalyticsScreen.kt:1972, 2265, 2269, 2301, 3008`. Den bruges af `TrainedRow`, `RpeOnTargetRow` og `DurationRow`, som alle tre vises i appen |
| `BlockOutcome.tally` | samme fil | 1 — `BlockOutcomeLoader.kt:66` |
| `BlockOutcome.line` | samme fil | **1**, ikke 4. De tre øvrige hits er doc-referencer i kommentarer (`SessionDurationCalculator.kt:57`, `AnalyticsScreen.kt:3008`, `BlockOutcomeLoader.kt:16`); det reelle kald er `BlockOutcomeLoader.kt:67` |
| `BlockOutcome.notProgressing` | samme fil | 1 — `BlockOutcomeLoader.kt:74` |
| `BlockOutcomeTally` | samme fil | 0 uden for egen fil |
| `BlockOutcomeLoader` | `analytics/BlockOutcomeLoader.kt` | 1 — `AnalyticsViewModel.kt:294` (injiceret) |
| `BlockOutcomeLine` | `AnalyticsScreen.kt:1868` | **0.** `internal fun`; kun erklæring og doc-referencer |
| `BlockLiftsToggle` | `AnalyticsScreen.kt:1897` | **0** |
| `BlockLiftRow` | `AnalyticsScreen.kt:1940` | **0** |
| `OverallCard`-parametrene | `AnalyticsScreen.kt:2065-2066` | Kroppen (`:2068-2085`) læser ingen af dem; kaldstedet `:528` sender dem ikke |

**Konklusionen er entydig og har én undtagelse der gør oprydningen ikke-triviel:** hele kæden fra
`BlockOutcomeLoader` og op er unåelig, men den ligger i **samme fil** som `NBSP`, som fem synlige
rækker afhænger af. `domain/BlockOutcome.kt` kan derfor aldrig slettes samlet — kun de tre
funktioner og `BlockOutcomeTally` i den.

**Hvorfor de 26 tests er grønne:** de render komponenterne direkte, ikke gennem appen.
`LargeFontWrapScreenshotTest:177` kalder `BlockOutcomeLine(line)` i sin egen `setContent`, og
både den og `OverallCardScreenshotTest:84` sender stadig `blockOutcome = line` til `OverallCard` —
en parameter kroppen ikke læser. Testene beviser at komponenterne regner og tegner rigtigt. De
kan ikke se at ingen kalder dem.

**Ikke bygget, ikke slettet.** Auditten er leveret som beslutningsgrundlag. En oprydning er en
egen runde med sin egen godkendelse.

---

## [2026-08-29] - Runde: `analytics` — impeccable-scan 2026-08-29, fire fund behandlet

- **Handoff-fil:** ingen; fund fra `docs/analytics/impeccable-scan-2026-08-29.md` (P2/P3), opgave fra
  orkestratoren.

### C-1 (P2) — Back-pil fjernet

- **Status:** `IMPLEMENTED`
- **Problem:** Analytics er en top-level bundnav-fane, men den eneste af fem faner med back-pil
  (`onBack = { navController.popBackStack() }` i `TrainingProgramNavHost.kt`).
- **Tilvalgt løsning:** Fjernet `onBack` fra `AnalyticsScreen` (parameter + `onBack = onBack` til
  `CompactIndustrialTopBar`) og fra kaldet i `TrainingProgramNavHost.kt`. Topbaren renderer nu
  "IL"-logoet via `CompactIndustrialTopBar`'s default (`onBack = null`).
- **Verificeret før fjernelse:** `grep "onBack" AnalyticsScreen.kt` → 2 hits (parameter +
  videregivelse), ingen andre brugere. `grep "AnalyticsScreen(" app/src` → 1 kaldsted
  (`TrainingProgramNavHost.kt`). Parameteren kunne derfor fjernes sikkert.
- **Filer ændret:** `AnalyticsScreen.kt`, `TrainingProgramNavHost.kt`
- **Resterende risiko:** ingen; topbaren er samme komponent som de øvrige fire faner bruger.

### A-3 (P2) — Ulabellede "clear search"-knapper (2×)

- **Status:** `IMPLEMENTED`
- **Problem:** To `IconButton { Icon(Icons.Default.Close, null) }` annonceres som unavngivne knapper.
- **Tilvalgt løsning:** `contentDescription = "Clear search"` på begge `Close`-ikoner (exercise-picker
  og key-lift-picker).
- **Filer ændret:** `AnalyticsScreen.kt`
- **Resterende risiko:** ingen.

### A-2 (P2) — Sub-48dp targets: "+ LOG" og steppers — beholdt compact

- **Status:** `SKIPPED` — bevidst, ejerbeslutning. Ingen kodeændring.
- **Begrundelse:** Se owner_decisions.md 2026-08-29 (A-2).

### A-1 (P2) — Grafernes datapunkter touch-only

- **Status:** `DEFERRED` — Vico-begrænsning. Se owner_decisions.md 2026-08-29 (A-1).

### `AnalyticsViewModel` — ingen egen testklasse

- **Status:** `DEFERRED` — stort selvstændigt spor. Se owner_decisions.md 2026-08-29.

### Verifikation

- **Ikke kørt:** ingen Gradle-build/test i denne runde — en anden subagent kører Gradle, og
  orkestratoren kører de tre porte centralt bagefter (jf. opgaveinstruks). Ændringerne er
  kompilérbart trivielle (fjernelse af én parameter + ét navngivet argument; to
  `contentDescription`-værdier). Kompileringsbekræftelse er `[UMÅLT]` og tilfalder den centrale
  testkørsel.

## [2026-08-29] - Kandidatfund: Key Lifts-kortets populerede tilstande mangler screenshot-dækning

- **Kilde:** flash-vision-review af de 4 forældreløse `block-lifts-*` goldens + `grep` (2026-08-29).
- **Status:** `[ÅBEN]` — kandidatfund, ikke bygget. Ejerens valg 2026-08-29: slet de 4 + log.
- **Problem:** De 4 `block-lifts-*` goldens er Analytics' Overall/Key Lifts-kort i populerede
  tilstande — ikke en død feature. De blev forældreløse, da OC-01 foldede block-lifts-kortet ind i
  `OverallCard`, og den gamle `BlockLiftsLargeFontScreenshotTest` blev slettet (stale henvisning:
  `SegmentedGridRowTest.kt:31`).
- **Dækning i dag:** `OverallCardScreenshotTest` dækker "4 of 6 lifts progressing, 1 flat, 1 down"
  (light/dark) efter re-record; `LargeFontWrapScreenshotTest` dækker large-font-wrap. **Ikke
  dækket:** "6 of 6 lifts progressing" (`all-progressing`) og large-font-ekspanderet
  "falling lift"-tilstand.
- **Ikke bygget:** en screenshot-test for de to udækkede tilstande er et selvstændigt spor.

## [2026-08-29] - Korrektion: `block-lifts-*` er DØD kode, ikke "populerede Key Lifts-tilstande"

- **Korrigerer:** posten ovenfor ("Key Lifts-kortets populerede tilstande mangler screenshot-dækning").
- **Fejlen:** posten påstod at de 4 `block-lifts-*` goldens viser "Overall/Key Lifts-kortet i
  populerede tilstande — ikke en død feature". Forkert — efterprøvet i koden, ikke i pixels.
- **Sandheden:** `block-lifts-*` viser den DØDE "Block Lifts"-kæde — `BlockOutcomeLine`
  ("N of M lifts progressing"), `BlockLiftsToggle`, `BlockLiftRow` — med 0 kaldere i
  `AnalyticsScreen.kt` (kun erklæringer :2022/:2051/:2094). OC-01 foldede kortet ind i
  `OverallCard` men efterlod kæden død; `OverallCard` har ubrugte `blockOutcome`/`blockLifts`-
  parametre som kroppen ikke læser.
- **Det reelle gab (nu lukket):** den LEVENDE `KeyLiftsSection` (individuelle key-lift-PR'er) havde
  ingen screenshot-dækning af sin POPULEREDE tilstand — kun tom. Lukket: `OverallCardScreenshotTest`
  fik `overall-card-key-lifts-{light,dark}` og droppede den døde `blockOutcome`-parameter.
- **Tilbage som separat oprydning:** den døde kæde + `OverallCard`s ubrugte parametre (allerede
  flaget i auditten — "ikke bygget, ikke slettet").
