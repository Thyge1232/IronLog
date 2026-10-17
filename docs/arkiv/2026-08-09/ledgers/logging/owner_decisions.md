# Owner decisions — logging

Valg truffet under implementeringen af `docs/logging/handoffs/logging-handoff.md` (v1) som ikke
entydigt fulgte af handoffen. De to første blev truffet AF ejeren undervejs; resten er tekniske
valg jeg tog selv og som kræver ejer-review.

---

## [2026-08-12] - Ejerbeslutning for skærm: `logging` (#L1-a)

- **Konflikt/Tvetydighed:** Handoffen kræver en vedvarende afslutte-handling i nederste tredjedel, men siger ikke hvilken form. Skærmen har allerede én solid primary-flade i `Log set`, så den nye må ikke også være solid blå.
- **Beslutning:** **Truffet af ejeren.** Vedvarende bar over bundnavigationen, samme sted som `RestTimerBar` allerede bor.
- **Fravalgte alternativer:** Knap nederst i øvelseslisten (skal scrolles frem — "uden at åbne en menu" bliver "efter en swipe"); extended FAB (bedste tommelfinger-position, men en FAB er en fremhævet flade, og analytics-runden målte allerede at en FAB blev skærmens tungeste element).
- **Konsekvens:** ~48dp permanent højde under en aktiv session. Baren vises også på en fremtidig planlagt dag, fordi `hasActiveWorkout` er sand dér — uændret fra menupunktet, men nu synligt.
- **Status:** `[EJER-VALGT]`

---

## [2026-08-12] - Ejerbeslutning for skærm: `logging` (#L2-a)

- **Konflikt/Tvetydighed:** AC-L2a siger "ingen glyf under 4,5:1 i NOGEN scroll-position". Det kan kun holdes hvis en chip aldrig er halvt synlig, altså med snap-scroll. En smallere fade fjerner det målte symptom, men ikke kriteriet som skrevet.
- **Beslutning:** **Truffet af ejeren.** Smal, absolut fade i dp. Snap-scroll fravalgt til denne runde.
- **Konsekvens:** AC-L2a er kun delvist opfyldt. En chip der er halvt scrollet ud har stadig svage glyffer i sine yderste 12dp. Revieweren skal enten løsne kriteriet eller åbne snap som eget ID.
- **Status:** `[EJER-VALGT — AC-L2a skal justeres]`

---

## [2026-08-12] - Ejerbeslutning for skærm: `logging` (#L1-b)

- **Konflikt/Tvetydighed:** Handoffen siger "outline- eller neutral flade", ikke hvilken farve teksten skal have. `primary` er det oplagte valg og måler 4,70:1 lys / **4,11:1 mørk** mod `surfaceVariant`.
- **Autonom Beslutning:** Kanten beholder `primary` (ikke-tekst-grænse, gulv 3:1). Labelen bruger `TextBlue`, målt 7,93:1 / 8,39:1.
- **Fravalgte alternativer:** Lade labelen være `primary` og læne sig på WCAG's large-text-undtagelse — 14sp bold rammer præcis 14pt-bold-grænsen. Det er den undtagelse repoet har taget fejl af før (`titleLarge` er 18sp, ikke 22), og den er ikke værd at bruge på det ene ord der navngiver handlingen.
- **Begrundelse:** To forskellige blå på samme knap ser umiddelbart forkert ud, men de har hver sin tærskel at klare, og `TextBlue` er appens eksisterende blå-tekst-token — ikke en ny farve.
- **Konsekvens:** Labelen er en anelse lysere end kanten i mørkt tema.
- **Status:** `[LUKKET 2026-08-17 — ratificeret ved brug]` (se oprydningsnoten nederst)

---

## [2026-08-12] - Ejerbeslutning for skærm: `logging` (#L2-b)

- **Konflikt/Tvetydighed:** `scrollAwareFadeEdges` findes i to eksemplarer med forskellige defaults — `ui/components/FadeEdges.kt` (0.14) og `ProgramBuilderScreen.kt:200` (0.08). Den førstes kommentar påstår at den er den fælles, promoverede version. Fire kaldsteder peger stadig på den anden, heriblandt log-skærmen. Min første rettelse gik i den kopi der ikke bliver brugt.
- **Autonom Beslutning:** Log-skærmen flyttet til den delte kopi. Den screen-lokale kopi er **ikke** slettet, og de tre øvrige kaldsteder er ikke flyttet.
- **Fravalgte alternativer:** Slette duplikatet og flytte alle fire kaldsteder — den rigtige varige rettelse. Fravalgt fordi det er en anden skærms fil med tre andre kaldsteder, uden for denne handoffs scope, og filen var i brug af en anden agent samme dag (regel 18).
- **Begrundelse:** Adfærden er uændret for alle andre, fordi log-skærmen nu sætter en absolut bredde og dermed ikke rører nogen af de to fraktioner.
- **Konsekvens:** Duplikatet består. To implementationer af samme modifier med forskellige defaults er en fælde der allerede kostede denne runde et fejlslagent build — næste gang koster den måske en rettelse der ikke virker og ikke fejler. **Det bør åbnes som eget ID på program-builder-skærmen.**
- **Status:** `SUPERSEDED BY #X1` — duplikatet ER slettet 2026-08-13. Posten bliver stående, fordi begrundelsen for at UDSKYDE oprydningen (en anden agents fil, i brug samme dag) stadig er den rigtige beskrivelse af hvorfor den ikke skete med det samme.

---

## [2026-08-12] - Ejerbeslutning for skærm: `logging` (#L3-a)

- **Konflikt/Tvetydighed:** Den godkendte PLAN sagde at de 8dp skulle betales af vægt-kolonnen, som er den bredeste.
- **Autonom Beslutning:** De betales proportionalt af alle fire vægtede kolonner.
- **Fravalgte alternativer:** Følge PLANen bogstaveligt. Det ville brække spejlingen mellem gitterets header og dens værdirækker, som `COL_WEIGHT_SET`-kommentaren udtrykkeligt kalder en del af specen — headeren fordeler de samme fire vægte, så en ændring i én kolonne skal ske begge steder eller ikke nogen af dem.
- **Begrundelse:** Afvigelsen er teknisk og har samme UX-resultat: 8dp mellem RPE og `Log set`, ingen celle under 48dp.
- **Konsekvens:** KG går fra 105,4dp til 102,9dp, REPS fra 78,3 til 76,4, RPE fra 75,3 til 73,5. `SET` fra 42,1 til 41,2 — en label, ikke et target.
- **Status:** `[LUKKET 2026-08-17 — ratificeret ved brug]` (se oprydningsnoten nederst)

---

## [2026-08-12] - Ejerbeslutning for skærm: `logging` (#L10-a)

- **Konflikt/Tvetydighed:** AC-L10a kræver fem clickable nav-noder i dumpet.
- **Autonom Beslutning:** ID'et er `SKIPPED`, og kriteriet bør trækkes tilbage.
- **Begrundelse:** Verificeret mod M3's egen kilde, læst ud af Gradle-cachen: `NavigationBar.kt:246-253` sætter `selectable(..., role = Role.Tab)` ubetinget. Både appen og M3 leverer en click-handler for det valgte punkt; det er Compose' oversættelse til `AccessibilityNodeInfo` der udelader handlingen for en valgt fane. Noden er `focusable=true selected=true`, så en skærmlæser når den og får at vide at den er valgt.
- **Fravalgte alternativer:** Håndrulle `semantics { onClick(...) }` oven på `selectable` — det ville give TalkBack en handling der ikke gør noget, udelukkende for at få et flag i et dump til at se rigtigt ud.
- **Konsekvens:** Kriteriet kan ikke opfyldes uden at slås med M3, og der er intet en bruger mister.
- **Status:** `[LUKKET 2026-08-17 — ratificeret ved brug]` (se oprydningsnoten nederst)

---

## [2026-08-12] - Noteret afvigelse: hvad handoffen ikke sagde

Handoffens L2 beskrev symptomet præcist og målt, men ikke årsagen. **Årsagen — at komponenten
findes i to eksemplarer, og at log-skærmen bruger den kopi handoffen ikke omtaler — læste jeg i
koden, ikke i specen.** Compileren fangede at min første rettelse gik i den forkerte fil.

Det er noteret her frem for lukket i stilhed, jf. skillens regel om at et hul i specen skal
være synligt for revieweren. Handoffen er ikke forkert; den er skrevet uden at nogen havde
grebet duplikatet, og det er værd at vide til næste runde.

---

## [2026-08-13] - Ejerbeslutning for skærm: `logging` (#Q1)

- **Spørgsmål fra handoffen:** Skærmens største tekst er programnavnet, som er identisk hver dag. Dagens type står i 8sp. Skal de bytte vægt?
- **Delegeret af ejeren** 2026-08-13 med "tag dette".
- **Autonom Beslutning:** De bytter **ikke**. Dagtypen er tilføjet til top-barens dato-linje i stedet: "TODAY · Thu, Aug 13 · LOWER 2 - HINGE".
- **Fravalgte alternativer:**
  - Bytte titel og undertitel, så dagtypen blev den store tekst. Ejerens dagtyper fylder 15-16 tegn (`LOWER 2 - HINGE`, `UPPER 2 - VOLUME`), hvilket en top-bar-titel ville afkorte — og afkortning af netop den streng er hele grunden til at L5 fandtes.
  - Hæve dagtypens skriftstørrelse i datostrimlen. Forbudt af den stående regel; cellen har 3,3dp luft i alt.
  - Lade det være. Efter L5 er argumentet stærkere end da spørgsmålet blev stillet: dagtypen fandtes kun ét sted på skærmen, i 8sp, i den strimmel der forsvinder når et kort foldes ud.
- **Begrundelse:** Koden havde allerede svaret. Kommentaren på `ScaffoldUiState.currentPageDate` (LX3) siger at datoen ligger i top-baren fordi "expanding a card hides BOTH the muscle strip and the date strip, so the state the lifter actually logs in named no date anywhere". Præcis samme argument gælder dagtypen, og den er den eneste af de to der siger hvad man træner.
- **Konsekvens:** Top-barens anden undertekst-linje bliver længere. På smalle skærme eller ved forstørret tekst kan den afkortes — det er ikke målt ved font_scale > 1.0.
- **Status:** `[LUKKET 2026-08-17 — ratificeret ved brug]` (se oprydningsnoten nederst)

---

## [2026-08-13] - Ejerbeslutning for skærm: `logging` (#Q2)

- **Spørgsmål fra handoffen:** "No workout planned" i dag mod "No session planned" på andre dage. Bevidst eller drift?
- **Delegeret af ejeren** 2026-08-13.
- **Undersøgt:** Bevidst. `WorkoutCalendarComponents.kt:86` er en eksplicit `if (isToday)`-gren.
- **Autonom Beslutning:** Grenen bliver, ordet ensrettes. Begge tilstande siger nu "No workout planned".
- **Begrundelse:** "Workout" og "session" betyder det samme i denne app, så forskellen signalerede noget den ikke bar. Den skelnen der ER reel — i dag mod en anden dag — bæres allerede af underteksten og af den primære knap (`Start Next Workout` mod `Plan Workout`). "Workout" er det ord alt andet bruger.
- **Konsekvens:** Ordet "session" forsvinder fra denne overskrift. Det bruges stadig internt og i analytics.
- **Status:** `[LUKKET 2026-08-17 — ratificeret ved brug]` (se oprydningsnoten nederst)

---

## [2026-08-13] - Ejerbeslutning for skærm: `logging` (#Q3)

- **Spørgsmål fra handoffen:** L4's rettelse gør hviledags-markøren næsten lige så stærk som dagtype-labelen i mørkt tema. Acceptabelt, eller skal rangordningen bevares på bekostning af de 4,5:1?
- **Delegeret af ejeren** 2026-08-13.
- **Autonom Beslutning:** Accepteret som den er. Ingen kodeændring.
- **Målt på skærmen efter ændringen:** markøren 4,53:1, dagtype-labelen 5,96:1 i mørkt. I lyst er forskellen større: 4,83:1 mod 9,37:1.
- **Begrundelse:** Rangordningen var aldrig markørens eneste kanal. En "—" og et ord som `LOWER 2 - HINGE` skelnes af deres form længe før deres styrke, og styrkeforskellen er stadig til stede i begge temaer. At give den tilbage ville betyde at gå under 4,5:1 igen på 8sp tekst — altså at bytte et målt tilgængelighedsbrud for en æstetisk gradbøjning.
- **Konsekvens:** I mørkt tema er hviledage en anelse mere fremtrædende end før. Er det generende i praksis, er det ét tal i `RestDayMarkerAlpha`.
- **Status:** `[LUKKET 2026-08-17 — ratificeret ved brug]` (se oprydningsnoten nederst)

---

## [2026-08-13] - Ejerbeslutning på tværs af skærme (#X1)

- **Konflikt:** `scrollAwareFadeEdges` og `horizontalFadeEdges` fandtes i to eksemplarer — `ui/components/FadeEdges.kt` (default 0,14) og `ProgramBuilderScreen.kt:201` (default 0,08) — med fem kaldsteder fordelt efter hvilken import nogen tilfældigvis havde skrevet. `FadeEdges.kt`'s egen kommentar påstod at sammenlægningen allerede var sket.
- **Autonom Beslutning:** Den screen-lokale kopi er slettet. De tre kaldsteder der brugte den — `QuickExercisePickerSheet` (to) og `CustomProgressionBottomSheet` (ét) — importerer nu den delte og sender `fadeFraction = 0.08f` eksplicit.
- **Fravalgte alternativer:**
  - Lade begge stå og tilføje parameteren begge steder: cementerer duplikatet.
  - Slette kopien og lade kaldstederne arve 0,14: ville ændre tre skærmes udseende uden at nogen havde bedt om det, i en oprydning der skulle være usynlig.
  - Sænke den delte default til 0,08: ville ændre analytics og biblioteket, som bevidst fik 0,14.
- **Begrundelse:** `ProgramBuilderScreen.kt` kaldte aldrig selv sine egne funktioner, så filen mistede intet. Adfærden er uændret til pixelen for alle fem kaldsteder.
- **Konsekvens:** Én implementation tilbage. `fadeFraction` findes nu som eksplicit tal på tre kaldsteder frem for som en skjult default — mere støj, men støj der kan læses.
- **Status:** `[LUKKET 2026-08-17 — teknisk, ingen UX-konsekvens]` (se oprydningsnoten nederst)

---

## [2026-08-14] - Ejerbeslutning for skærm: `logging` (#L-SWP-01)

- **Handoff-fil:** `docs/exercise-library/handoffs/exercise-library-handoff-swap-path.md` (SWP-01,
  Del B)
- **Konflikt/Tvetydighed:** PR-12's "Last: 100×5 · 12d ago" blev bygget i biblioteket bag en
  swap-mode der ikke kunne nås. Ejeren har begravet den tilstand (`docs/exercise-library/owner_decisions.md`
  #E4) og bedt linjen flytte til det sted byttet faktisk sker.
- **Beslutning:** linjen rendres i `QuickExercisePickerSheet`, **kun når `isSwapMode`**
  (`QuickExercisePickerSheet.kt:355`, sat af `WorkoutCalendarScreen.kt:279`). E1's indhold er
  uændret: man vælger mellem to øvelser i swap, man tilføjer i add-mode.
  `buildSessionFromScratch`-vejen får ingen linje.
- **Fravalgte alternativer:**
  - *Linjen altid i pickeren.* Add-mode er en anden beslutning; det ville lægge en fjerde tekstlinje
    på hver række i det ark man bruger til at fylde en dag.
  - *En ny rækketype til swap.* Sheeten har allerede tre `labelSmall`-metalinjer (udstyr, brand);
    linjen er den fjerde med samme style og samme farverolle. Ingen ny komponent.
  - *At skrive teksten om.* Funktionen er genbrugt ordret fra PR-12, så loggens
    `"Last: …"` (`WorkoutSessionComponents.kt:496`) og pickerens er samme konvention.
- **Konsekvens:** `exercisePickerResults` bærer nu `ExerciseDao.ExerciseWithMeta` frem for
  `Exercise`. Begge indlæsningsveje (`loadExercisesForPicker`, `filterExercisePicker`) er skiftet;
  skifter kun den ene, viser en søgning andre data end en tom søgning.
- **Status:** `[LUKKET 2026-08-17 — placeringen står]`. Ejerens svar: `lastPerformanceLabel`
  bliver i `ui/components/Formatters.kt`. Ingen kode ændres.
- **Rækkevidde, efterprøvet ved lukningen** — netop fordi PR-12 blev bygget bag et flag ingen
  skrev, og det kostede runden SWP-01. Søgningen, ikke konklusionen:
  `swappingPlannedExerciseId = plannedExId` skrives på `WorkoutCalendarScreen.kt:669`, læses til
  `isSwapMode` på `:279`. Den døde nøgle `swapping_planned_id` har **nul hits** i hele træet.
  Swap-tilstanden er nåelig, så linjen kan faktisk vises. SWP-01's fejlform er ikke gentaget.

---

## [2026-08-15] - Ejerbeslutning for skærm: `logging` (#MB-01)

- **Kilde:** ejeren direkte, 2026-08-15: *"hvis equipment er machine så skal kun brandnavnet vises
  og ikke 'Machine'"*. Ingen handoff-fil; beslutningen er ejerens egen, ikke en auto-beslutning.
- **Baggrund:** SWP-01 lagde en fjerde tekstlinje (`"Last: …"`) på rækken i
  `QuickExercisePickerSheet`, oven i navn, udstyr og brand. Den risiko står skrevet i
  implementeringsloggen for SWP-01 som **Resterende risiko 1** og var markeret kandidat til REVIEW.
- **Beslutning:** er `equipment == MACHINE` og brandet ikke blankt, vises **kun** brandet. Rækken
  falder fra fire linjer til tre på præcis de rækker der blev højest.
  `QuickExercisePickerSheet.kt:420-428`.
- **Reglen gælder kun MACHINE.** På en maskine er mærket den identificerende oplysning — "Hammer
  Strength" siger hvilken station man skal hen til, "Machine" siger intet navnet ikke allerede
  siger. En vægtstangs mærke er en præference, ikke en identitet: "Barbell" bærer stadig
  information, og begge linjer bliver stående.
- **Fravalgte alternativer:**
  - *Lade reglen gælde alle udstyrstyper.* Ville fjerne "Barbell", "Dumbbell", "Cable" fra rækker
    hvor ordet er den eneste oplysning om hvordan øvelsen udføres, for at spare en linje på rækker
    der ikke er høje. Ejerens formulering er en `if`, ikke en generalisering — den lyder
    "hvis equipment er machine", og det er den grænse der er implementeret. Fastholdt af en test
    (`a branded barbell keeps both lines`), så den ikke kan generalisere i stilhed senere.
  - *Fjerne udstyrslinjen helt.* Sparer samme linje på alle rækker og er en større ændring end den
    der blev bedt om. Uden brand er ordet det eneste der står om udstyret, og det er netop den sag
    ejeren undtager ("er der ingen brand, står 'Machine' som før").
- **Konsekvens:** ordet "Machine" forsvinder fra de brandede maskinrækker, men ikke fra skærmen —
  udstyrs-filterchippen over listen staver det stadig, så oplysningen er tilgængelig ét tap væk.
  Det er også grunden til at testene ikke kan matche på det bare ord.
- **Status:** `[EJERBESLUTNING - implementeret som skrevet]`

---

## [2026-08-15] - Ejerbeslutning for skærm: `logging` (BUG-006)

- **Konflikt/Tvetydighed:** `planned_exercises.targetWeight` og `nextSessionTargetWeight` er begge
  "den planlagte vægt" for samme række, skrevet ad hver sin vej og aldrig afstemt. Motoren dømmer
  mod den første (`ProgressionEngine.evaluateSession`s `underPrescribed`, og `anchor` på HOLD og
  REGRESS); skærmen viser kun den anden. Ejeren rettede Kg-cellen til 105 før import, sessionen
  kom ind med 107.5 som anchor, og en session løftet på de viste 105 blev dømt `underPrescribed`
  → HOLD → næste mål 107.5. På skærmen ser det ud som om appen hæver vægten efter en session hvor
  målet ikke blev nået. Den gør det modsatte: den holder fast i en prescription ejeren aldrig så.

- **Beslutning:** **Truffet af ejeren, gentaget tre gange i samme session.** Kg-cellen er ejerens
  instruktion og bestemmer altid. `slot.targetWeight` kommer først i importens fallback-kæde, foran
  `nextSessionTargetWeight`. Anchor'en sættes til det samme tal sætterne præudfyldes med, så de to
  ikke kan divergere ved import. Plan-linjen viser tallet.

- **Én regel, ingen betingelse — og det er pointen.** Auto-sync skriver cellen ved hver finish, så
  en urørt celle *er* det progressionen beregnede: resultatet er identisk med den gamle adfærd.
  En celle ejeren har rettet er et andet tal, og vinder. Tom celle er opt-out, så slots der aldrig
  er rørt progredierer videre af sig selv.

- **Fravalgte alternativer:**
  - *Gate på `auto_sync_targets`.* Mere korrekt for en bruger med auto-sync slået fra — dér er
    cellen frossen, og lader man den vinde, stopper progressionen. Fravalgt fordi en skjult kontakt
    der afgør hvilket tal der styrer er præcis den fejlklasse hele arbejdet fjerner. Med Plan-linjen
    er en frossen celle nu synlig frem for tavs.
  - *Propagere celle-redigeringer til allerede importerede sessioner* (`UPDATE planned_exercises`
    ved program-save, plus cache-invalidering i `WorkoutSessionViewModel`). Det var det oprindelige
    forslag. Fravalgt: det afbøder divergensen frem for at fjerne den, og kræver en ny skrivevej,
    en Room-flow-observer der også fyrer på appens egne auto-sync-skrivninger til `exercise_slots`,
    og et match på `dayId`/`dayType` + `order` som in-session reorder bryder.
  - *Lade progressionen bestemme og gøre cellen til et rent startpunkt.* Blev bygget først, efter
    min anbefaling. Ejeren så adfærden på enheden og afviste den: cellen kan da ikke ændre noget
    for nogen øvelse der har været trænet én gang, hvilket er alle.

- **Konsekvens:** en celle-redigering slår igennem ved **næste import**, ikke på en session der
  allerede er oprettet — anchor skrives ved import. Vil ejeren rette en session der allerede ligger,
  skal den importeres igen (overskriv-dialogen gør det). Sessioner oprettet før 2026-08-15 beholder
  deres gamle, skæve anchor.

- **Status:** `[EJERBESLUTNING - implementeret som skrevet]` — `96a2345`, `205dd02`, `2f8878f`.
  Plan-linjen er verificeret på enhed; celle-forrangen er dækket af unit tests, ikke af en
  enheds-kørsel.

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

## [2026-08-22] - Ejerbeslutning for skærm: `logging` (#LOG-AUTOSCROLL)

- **Konflikt/Tvetydighed:** Når `CustomNumpad` aktiveres ved tryk på en sætcelle (vægt, reps, RPE), risikerer det aktive øvelseskort og dets rækker at blive dækket af numpad-overlayet og bundnavigationen.
- **Autonom Beslutning:** Tilføjet `LaunchedEffect(activeInput?.exerciseId, activeInput?.setId)` i `WorkoutSessionScreen.kt`, som automatisk sikrer at målkortet er udfoldet (`expandedStates[targetClientId] = true`) og scroller animeret til øvelsens indeks i `lazyListState`.
- **Fravalgte alternativer:**
  - *Scrolle på hvert enkelt tastetryk (`LaunchedEffect(activeInput)`):* Ville genudløse scrollanimation under indtastning hver gang `currentValue` ændres, hvilket giver urolig UI.
  - *Manuel scrolling fra brugeren:* Celler i bunden af listen forbliver delvist dækket af numpad-reservationen uden auto-scroll.
- **Begrundelse:** Sikrer at det aktive øvelseskort og dets sæt altid bringes frem i det synlige område over tastaturet uden unødig scrolling ved efterfølgende tastetryk.
- **Konsekvens:** Skærmen scroller det aktive kort til synligt område i viewportet, når numpad åbnes eller skifter sæt/øvelse.
- **Status:** `[LUKKET 2026-08-27 — godkendt af ejer: numpad auto-scroll bekræftet]`

---

## [2026-08-22] - Ejerbeslutning for skærm: `logging` (#LOG-RPE-PRESERVE)

- **Konflikt/Tvetydighed:** Ved tryk på NEXT eller Done i active input på en RPE-celle, hvis buffer var tom / urørt (`""`), nulstillede koden tidligere RPE til `null` i stedet for at bevare sættets eksisterende værdi.
- **Beslutning:** **Mulighed A (Godkendt af ejer jf. Grill-me):** Hvis bufferen er tom eller urørt, faldes tilbage til sættets eksisterende RPE: `input.currentValue.toFloatOrNull() ?: currentSet.rpe` i både `commitActiveInput` og `onNextInputRequested`. RPE ryddes kun hvis brugeren eksplicit overskriver værdien.
- **Fravalgte alternativer:** At tillade at et tomt NEXT-klik overskriver med `null`.
- **Konsekvens:** Eksisterende/forudindlæst RPE på sættet overlever navigation via NEXT eller lukning via Done.
- **Status:** `[EJER-VALGT — Grill-me Mulighed A]`

---

## [2026-08-22] - Ejerbeslutning for skærm: `logging` (#LOG-CELL-HIGHLIGHT)

- **Konflikt/Tvetydighed:** Aktiv cellemarkering varierede i form mellem `SwipeAdjustCell` (rektangulær) og `GridCell` (`MaterialTheme.shapes.small`).
- **Beslutning:** **Mulighed A (Godkendt af ejer jf. Grill-me):** Gør `SwipeAdjustCell` baggrunden afrundet med `MaterialTheme.shapes.small` og `HighlightAlpha`, samt 2dp bundindikator (`MaterialTheme.colorScheme.primary`, `RoundedCornerShape(1.dp)`), så den visuelle highlight matcher `GridCell` i stil og afrunding.
- **Konsekvens:** 100% konsistent visuelt udtryk for aktiv numpad/swipe-celle på tværs af Program Builder og Logging-skærmen.
- **Status:** `[EJER-VALGT — Grill-me Mulighed A]`

---

## [2026-08-29] - Ejerbeslutning for skærm: `logging` (#P2-8SP)

- **Kilde:** `docs/logging/impeccable-scan-2026-08-29.md` [P2] "8sp dag-type-label i datostriben er
  under læsbarhedsgulvet".
- **Konflikt/Tvetydighed:** Scannet påpeger at `IronLogLabelMicro` (`8.sp`, `Theme.kt:306`) i
  datostriben (`DateStrip.kt:290`) ligger under appens egen "12sp er minimum"-kommentar
  (`Theme.kt:315-317`). Den kommentar beskriver dog `IronLogAxisLabel` — en akse-tier, ikke
  dag-type-tier i datostriblen.
- **Beslutning:** **Behold 8sp.** Ingen kodeændring. Det er en bevidst undtagelse, ikke en fejl.
- **Begrundelse:** Dag-type-labelen er med vilje skærmens mindste tekst og underordnet alt andet.
  Ejeren har markeret størrelsen som "standing rule for this screen" — #L4 og #Q1 ovenfor afviser
  begge at hæve den, og #Q1's begrundelse (3,3dp luft i cellen i alt) gælder stadig. Kontrasten er
  allerede løst på tokens (#L4, `RestDayMarkerAlpha`), så teksten er lille, ikke ulæselig.
- **Konsekvens:** Scannets P2 står åbent som en bevidst afvigelse fra 12sp-kommentaren, der kun
  gælder `IronLogAxisLabel`. En fremtidig hævning rører datostriblens cellegeometri
  (`DateStrip.kt:84-88`), som i dag ikke har plads til den.
- **Status:** `[LUKKET 2026-08-29 — bevidst undtagelse, ejerens stående regel]`

---

## [2026-08-29] - Ejerbeslutning for skærm: `logging` (#P3-DYNCOLOR)

- **Kilde:** `docs/logging/impeccable-scan-2026-08-29.md` [P3] "Dynamic Color er implementeret men
  aldrig aktiveret".
- **Konflikt/Tvetydighed:** M3 anbefaler Dynamic Color "hvor det passer". Appen har grenen bygget
  (`Theme.kt:885-897`, `dynamicColor = false`; `MainActivity.kt` sender den ikke), men fravalget
  stod ikke skrevet nogen steder.
- **Beslutning:** **Bevidst fravalgt — behold statisk industrielt skema.** Ingen kodeændring.
- **Begrundelse:** Appen har et statisk industrielt skema med et separat `signalPalette`
  (rød/grøn/grå signalering til progression) og målte kontrastforhold pr. tema. Wallpaper-tinting
  ville farve `primary`/`onSurface` efter tapetet og dermed bryde signal-palettens kalibrering og
  den industrielle identitet. Et statisk skema er desuden forudsigeligt for en "træt
  hjerne"-bruger — samme farve betyder det samme hver dag.
- **Konsekvens:** Ingen brugerpåvirkning (statisk fallback findes). Scannets anbefaling om at
  *dokumentere* fravalget er opfyldt her.
- **Status:** `[LUKKET 2026-08-29 — bevidst fravalg, brand- og signal-begrundet]`


