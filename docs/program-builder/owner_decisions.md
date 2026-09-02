# Ejerbeslutninger — program-builder

Log, ikke spec. Hver linje peger på det sted beslutningen står skrevet ud; teksten
gentages ikke her, så de to ikke kan komme til at sige noget forskelligt.

| Dato | Beslutning | Står i |
| --- | --- | --- |
| 2026-08-12 | Kolonnebredder og skriftstørrelser i gridet er ejerens alene — de må ikke røres af en agent. Rammer BLD-05, hvor kun hitboks-inset er tilbage | `program-builder-handoff.md` afsnit 1b + BLD-05 |
| 2026-08-12 | BLD-05's veje (a) flyt en kolonne og (b) smallere navnekolonne er lukkede | `program-builder-handoff.md` BLD-05 |
| 2026-08-12 | BLD-01 løses ved at flytte drag-grebet op på selve rækken. Prisen — langt tryk hvor som helst på dagshovedet starter en omrokering — er accepteret. Synligt greb i højre klynge og 16dp-margen begge fravalgt | `implementation_log.md` #BLD-01 |
| 2026-08-12 | Build måtte køres oven på en anden agents ubyggede kode, med besked om at skille deres fejl fra mine. Begge kørsler blev grønne, så der var intet at skille | `implementation_log.md` #BLD-01 |
| 2026-08-12 | BLD-08: "*" fjernes fra "Program Name", ikke fra cellen. Feltet er skærmens eneste påkrævede, det står øverst, og gemmeknappen siger allerede "Name your program before saving" hvis det er tomt — stjernen fortæller intet man ikke får at vide alligevel. Derefter betyder "*" kun progressionsstyret. Fravalgt: en anden markør i cellen (fx †), som ingen etableret betydning har og stadig kun forstås ved at trykke | Denne fil |
| 2026-08-12 | BLD-09: dagsbåndets tone hæves IKKE. `surfaceVariant` bruges på hver skærm i appen, så en ny gråtone for builderen alene er en ny token at vedligeholde for et LOW-fund. Adskillelsen bæres af hairlinen (2,53:1 / 2,26:1) plus 3dp skygge på det udfoldede hoved | Denne fil |
| 2026-08-13 | BLD-11 forbliver `FORESLÅET` — ingen kode nu. Ikke et fravalg: fundet står med sin måling, og de tre veje (fuld navngivning, kun kolonne, luk det) er beskrevet. Grunden til at vente er at TalkBack aldrig er kørt på denne skærm, så påstanden hviler på `AccessibilityNodeInfo`-træet — og BLD-01 og BLD-05 viste begge at træet og adfærden kan sige forskellige ting | `program-builder-handoff.md` BLD-11 |
| 2026-08-13 | BLD-10: dagmenuen får en 1dp `SlateGray`-kant i MØRKT tema alene (4,02:1 mod grunden, 3,41:1 mod sin egen flade). Fravalgt: en lysere menuflade — den kan ikke nå 3:1 inden for paletten, der skal ~#5E5E5E til mod #2E2E2E som toppen af rampen, altså samme nye-token-pris som BLD-09 blev fravalgt for. Også fravalgt: `outline`-tokenet, som kun måler 1,89:1. Lyst tema får ingen kant, det er allerede 3,60:1 | `implementation_log.md` #BLD-10 |
| 2026-08-21 | BLD-10 forelagt ejeren igen og besvaret "1dp outline-kant". **Beslutningen var allerede truffet 2026-08-13 og implementeret samme dag** — samme retning, og den udførte version er strengere: `SlateGray` (4,02:1) frem for `outline` (1,89:1), som ikke lukker 3:1. Ingen kode ændret. Fravalgt igen: `ControlBorder` (7,66:1, ville også bestå) fordi den valgte token er enhedsverificeret, og kant i lyst tema fordi lys allerede er 3,60:1 | `implementation_log.md` [2026-08-21 kontrolrunde] |
| 2026-08-21 | Ejeren valgte "ret begge forbrugere" af `IronLogSettingRow`. **Manglen findes ikke i program builderen** — målt i dumpet: fire af fem rækker er klikbare i 904 px med labelen inde i den klikbare node, og den femte er en stepper med to navngivne knapper. Program builderen fik mønsteret i `082a2eb` 2026-08-12, dagen FØR settings-handoffens §6 påstod det modsatte. Ingen kode ændret. Fravalgt: at skrive AC5's manglende "hvorfor ikke klikbar"-kommentar på Rotation length-rækken — intet ID, og en anden agent redigerer filen | `implementation_log.md` [2026-08-21 kontrolrunde] |
| 2026-08-22 | Custom Numpad Echo Strip: `echoLabel` (KG/REPS/RPE/SETS), `echoValue` og `echoContext` ("$exerciseName · $dayName") aktiveret | Denne fil |
| 2026-08-22 | Numpad Reserve: `bottomPadding` reserverer præcist `NumpadHeight + NumpadEchoHeight + 16.dp` | Denne fil |
| 2026-08-22 | NEXT-tast navigation: SETS ➔ WEIGHT ➔ REPS ➔ RPE inden for øvelsen (matcher skærmens visuelle venstre-mod-højre rækkefølge); på RPE hoppes til SETS på næste øvelse på samme dag (eller `onDone` ved sidste) | Denne fil |
| 2026-08-22 | Dynamisk vægt placeholder: `"-"` frem for `"Auto"` ved tom vægt i `ExerciseGridRow` | Denne fil |
| 2026-08-22 | GridCell swipe & låste celler: Swipe på låst celle åbner `BackoffSetsInfoDialog`; `TouchRole.TICK` ved trin og `TouchRole.COMMIT` ved bekræftet sletning | Denne fil |
| 2026-09-02 | TalkBack Custom Actions for omrokering af øvelser/dage (#A-1-REORDER) og TableHeader heading() (#A-2) uden ændring af visuelle knapper | `implementation_log.md` #A-1-REORDER |

---

## [2026-08-14] Planned Volume-kortets formål — ejerens ord, skrevet ned fordi de manglede

**Ejerens definition:** *"Det viser summen af de sæt som er planlagt kontra targetsæt — begge
skaleret efter rotationstiden for programmet."* Kortet er **en konsekvens af det der er planlagt i
program builderen**, ikke en dom om hvad målet burde være. Formålet er ét klart billede af
**planlagt volumen pr. rotation**.

**Hvorfor det står her nu.** Det stod ingen steder. `docs/product-review/2026-08-14-product-review.md`
åbnede fundet PR-08 på en gættet definition — "denne uges plan mod denne uges blok-skalerede mål" —
og rettelsen blev skrevet, unit-testet og committet før spørgsmålet blev stillet. Ejeren afviste
præmissen; alt er rullet tilbage (`agents/volume-target-ssot` → `7d00abf`), intet nåede enheden.
CLAUDE.md regel 16.

**Til den næste agent, før du rører `buildPlannedVolumeSummary` eller `computeEffectiveTarget`:**

- Rotationslængden er skaleringen kortet handler om (`ProgramBuilderScreen.kt:2593`,
  `RotationCalculator.scaleWeeklyTarget`). Begge sider skal stå i rotationsenheder.
- At `computeEffectiveTarget` har tre kaldere der udleder samme tal er en **observation**, ikke en
  fejl. Behandl det ikke som oprydning.
- Blok-multiplieren optræder på begge sider i koden i dag — på målet for muskler med en gemt
  baseline (`ProgramBuilderViewModel.kt:222`) og på accessory-planen
  (`ProgramBuilderScreen.kt:2553`). Ejeren har **ikke** bedt om at det ændres. Alle 20+ tests i
  `PlannedVolumeSummaryTest` kører med `volumeMultiplier = 1.0f`, så adfærden er udokumenteret,
  ikke afgjort. **Spørg. Ret ikke.**

---

## [2026-08-17] PR-10 tilsidesætter 2026-08-14-noten om `computeEffectiveTarget` — skrevet ned fordi den gjorde

Noten ovenfor ("Til den næste agent, før du rører `buildPlannedVolumeSummary` eller
`computeEffectiveTarget`") siger to ting der peger den anden vej end denne runde:

> *"At `computeEffectiveTarget` har tre kaldere der udleder samme tal er en **observation**, ikke en
> fejl. Behandl det ikke som oprydning."*

> *"Blok-multiplieren optræder på begge sider i koden i dag — på målet for muskler med en gemt
> baseline (`ProgramBuilderViewModel.kt:222`) ... Ejeren har **ikke** bedt om at det ændres. ...
> **Spørg. Ret ikke.**"*

**Handoffen `program-builder-handoff-pr10.md` (2026-08-17) beder udtrykkeligt om netop den
konsolidering, og den er den nyere.** Husreglernes indledning: den nyere handoff vinder, men det
skal skrives i loggen at den gjorde. Det er denne post.

**Hvad noten beskyttede, og hvorfor det stadig står:**

- Noten handler om **hvor multiplieren lander** — på målet, på planen, eller begge — og om at
  `PlannedVolumeSummaryTest` kører alle sine tests med `volumeMultiplier = 1.0f`, så den halvdel af
  adfærden er udokumenteret snarere end afgjort. **Det er ikke rørt.** `buildPlannedVolumeSummary`,
  `RotationCalculator.scaleWeeklyTarget` og accessory-siden (`ProgramBuilderScreen.kt:2553`) er
  uændrede. Rotationsskaleringen er uændret.
- PR-08 blev rullet tilbage fordi den byggede på en gættet definition af kortets formål. Denne runde
  ændrer ikke kortets formål og ikke hvad de to sider betyder.

**Den ene adfærdsændring, sagt rent ud:** en muskel **uden** gemt baseline får nu blok-multiplieren
på sit default-target. Før faldt den ud i det uskalerede default. På ejerens egne data ændrer det
**ingenting** — backup'en af 2026-08-13 har alle elleve muskelgrupper gemt, så grenen er uopnåelig i
dag. Den er nåelig før første gemning, fordi `muscle_group_targets` ikke seedes.

**Fravalgt:** at seede tabellen. Det er en anden rettelse på et andet niveau, og handoffen kalder den
ejerens.

- **Status:** `[LUKKET 2026-08-17 — tilsidesættelsen godkendt]`. Ejeren har set posten og
  godkendt, at den nyere handoff gik forud for 2026-08-14-noten. Selve ændringen står.
- **Følgen for 2026-08-14-noten:** dens sætning *"Spørg. Ret ikke."* er nu overhalet for
  `computeEffectiveTarget`s vedkommende. Den skal skrives om eller slettes — en note der forbyder
  noget, der allerede er sket og godkendt, er værre end ingen note, fordi den næste agent enten
  adlyder den forgæves eller lærer at ignorere den slags. Se ejerbeslutningen nedenfor.

---

## [2026-08-17] `muscle_group_targets` seedes — ejerbeslutning, ikke en auto-beslutning

- **Kilde:** ejeren direkte, 2026-08-17, som svar på gennemsynet af `#PR-10` ovenfor.
- **Baggrund:** PR-10's ene adfærdsændring gav en muskel **uden** gemt baseline blok-multiplieren
  på sit default-target. Posten ovenfor konstaterede, at grenen er **uopnåelig på ejerens data** —
  backuppen af 2026-08-13 har alle elleve muskelgrupper gemt — men **nåelig før første gemning**,
  fordi `muscle_group_targets` ikke seedes. PR-10's handoff kaldte udtrykkeligt seedingen ejerens
  beslutning og fravalgte den for den runde.
- **Ejerens beslutning:** **seed tabellen.** Grenen skal ikke kunne nås af nogen.
- **Hvorfor det er det stærkere svar end at godkende grenen og lade den stå:** det fjerner
  spørgsmålet frem for at besvare det. En gren, der kun er uopnåelig fordi ejerens egne data
  tilfældigvis er komplette, er ikke lukket — den er udokumenteret, præcis som
  `PlannedVolumeSummaryTest`s `volumeMultiplier = 1.0f` gjorde den anden halvdel udokumenteret.
  Efter seeding findes tilstanden "muskel uden gemt baseline" ikke, og både grenen og dens
  testgæld bortfalder.
- **Status:** `[EJER-BESLUTTET]` for at det skal ske. **Implementeringen er IKKE udført** — den er
  en selvstændig opgave med mindst tre åbne spørgsmål, som ikke er ejerens at gætte:
  hvilke værdier der seedes, om eksisterende installationer får dem via en migration eller kun
  friske databaser via en Room-callback, og hvad der sker for en bruger med en delvist udfyldt
  tabel. **Det rører den levende database og skal specificeres i en handoff før det bygges** —
  jf. `CLAUDE.md` regel 3b og husreglernes afsnit 1 om hvad en uoverlagt migrationsverifikation
  har kostet her.

## [2026-08-17] AC3b: arket får multiplieren sendt ind, ikke `activeBlock` + uge

- **Handoff-fil:** `docs/program-builder/handoffs/program-builder-handoff-pr10.md`
- **Konflikt/Tvetydighed:** `MuscleTargetEditorSheet` skulle regne sit eget effektive tal, men dens
  signatur har `activeBlock: BlockType?` og ingen uge — og `weekConfig(week).volumeMultiplier`
  kræver begge.
- **Autonom beslutning:** `volumeMultiplier: Float?` sendes ind som parameter. Builderen sender
  `uiState.blockType.weekConfig(uiState.weekInBlock).volumeMultiplier` (samme værdi
  `buildPlannedVolumeSummary` allerede fik på linje 252, nu hejst til én navngiven `val` så udtrykket
  kun står ét sted i filen). Loggen sender
  `uiMeta.activeProgramPeriodization?.weekConfig?.volumeMultiplier` — `null` når intet program er
  aktivt, hvilket `computeEffectiveTarget` allerede håndterer som "baseline uskaleret".
- **Fravalgte alternativer:** at lade arket udlede multiplieren af `activeBlock` og en ny uge-parameter
  — det er præcis den udledning der ville blive definition nummer fem.
- **Konsekvens:** `activeBlock` er stadig i brug (blok-navnet i headeren og i rækkens `→`-linje) og
  blev liggende. Arket kender nu tallet, ikke reglen bag det.
- **Status:** teknisk valg, ikke en ændring af hvad appen fortæller brugeren. Loggens viste tal er
  uændret ved åbning — se `implementation_log.md` #PR-10, afsnittet "AC3b: loggens kaldsted, målt
  før og efter".

## [2026-08-17] SEED-01: seeding flytter AI-eksportens baseline-tal for en muskel uden gemt række

- **Handoff-fil:** `docs/program-builder/handoffs/program-builder-handoff-seed-targets.md`
- **Konflikt/Tvetydighed:** Ejerens beslutning ("seed tabellen") blev truffet på præmissen at
  seeding er numerisk neutral. Det er den overalt undtagen ét sted. `AiReportEngine.kt:320-321` er
  appens eneste linje der **skelner** mellem "ingen række" og "gemt værdi":
  `baselineTargets[it] ?: muscleTargets[it] ?: 0`. `baselineTargets` er råmappet fra databasen,
  `muscleTargets` er det blok-skalerede map over `MuscleGroup.entries`, så en muskel uden gemt række
  fik hidtil sit **skalerede** tal skrevet under overskriften
  `> Baseline weekly targets (before block scaling)`.
- **Autonom beslutning:** seede alligevel, og lade `AiReportEngine` være urørt. Målt på BACK
  (default 10), på en installation hvor targets aldrig er gemt: Accumulation uge 4 (×1,50) gik fra
  `BACK: 15 sets` til `BACK: 10 sets`; Peak uge 2 (×0,40) fra `BACK: 4 sets` til `BACK: 10 sets`.
  Ved ×1,00 er der ingen forskel. Samme tal fodrer hver ugelinjes `/ target N (X%)` og
  `secondaryOnly`-listen, så procenterne flytter sig med.
- **Fravalgte alternativer:** (a) at rette `AiReportEngine` i samme runde — husregel 5, og den
  linjes to felter er en bevidst skelnen der er en beslutning for sig; (b) at seede uden at nævne
  det, fordi ændringen går mod korrekthed — en ændring i hvad dokumentet siger er ejerens uanset
  retning.
- **Begrundelse:** overskriften i dokumentet siger allerede *before block scaling*, og efter seeding
  passer tallet til den. Kommentaren over `AiReportEngine.kt:312-319` beskriver præcis denne
  fejlform ("the document said BACK: 12 sets above a table that measured against 11") og lukkede
  kun den halvdel hvor en baseline var gemt.
- **Konsekvens:** eksportdokumentet — som læses af en sprogmodel som fakta — får et andet
  baseline-tal på en frisk installation med aktivt program i en uge ≠ ×1,00. På ejerens egne data
  ændrer intet sig: alle elleve rækker er gemt, så `baselineTargets` vinder både før og efter.
  Rulles tilbage ved at fjerne `.addCallback(...)` i `di/DatabaseModule.kt` — én linje.
- **Status:** `[LUKKET 2026-08-17 — delegeret, og bekymringen er siden bortfaldet]`
  Ejeren har udtrykkeligt delegeret afgoerelsen 2026-08-17: "VI FOELGER DINE ANVISNINGER VED ALLE PUNKTER". Det er **delegeret**, ikke auto-truffet — samme skelnen som `#BW-01`, hvor ejeren blev spurgt og gav den fra sig.
  **Posten er overhalet af sin egen aarsag.** Den bekymrede sig om at `AiReportEngine.kt:320` lod en useedet muskel faa sit *skalerede* tal under overskriften `before block scaling`. Den linje er rettet samme dag i `agents/wellness`: gennemfaldet gaar nu til `getDefaultTarget()`. Seeding og rettelse peger paa samme tal, saa de to kan ikke laengere vaere uenige. Seedingen staar.

---

## [2026-08-22] Grill-me Session: Ensretning af Interaktionsadfærd & Custom Numpad

De 5 bekræftede beslutninger efter Grill-me sessionen for Program Builderen:

1. **Custom Numpad Echo Strip:**
   - `echoLabel` ("KG", "REPS", "RPE", "SETS"), `echoValue` og `echoContext` ("$exerciseName · $dayName") aktiveres på `CustomNumpad`.
   - Giver brugeren øjeblikkelig bekræftelse på det tastede tal, måleenhed og hvilken øvelse og dag der redigeres over tastaturet.

2. **Numpad Scroll/Reserve Beregning:**
   - Bundreserve beregnes som `numpadReserve = NumpadHeight + NumpadEchoHeight + 16.dp`.
   - Sikrer at LazyColumn scroller præcist med tastaturet inklusive echo strip, så aktive felter ikke dækkes.

3. **NEXT-tast navigation:**
   - Navigation gennemløber `SETS ➔ REPS ➔ WEIGHT ➔ RPE` for den aktuelle øvelse.
   - Ved tryk på NEXT på RPE-feltet navigeres automatisk videre til `SETS` på den næste øvelse på samme dag.
   - Hvis den aktuelle øvelse er dagens sidste, afsluttes indtastningen via `onNumpadDone()`.

4. **Placeholder for dynamisk/tom vægt ("-" frem for "Auto"):**
   - Tom vægt i `ExerciseGridRow` vises med en dæmpet streg `"-"` (`slot.weight.ifEmpty { "-" }`) i stedet for `"Auto"`.
   - Matcher logskærmens designsprog for tomme felter og fjerner forvirrende "Auto"-angivelser i builder-griddet.

5. **GridCell Swipe & Låste celler / Haptisk feedback:**
   - Swipe på en låst celle (progression-styrede sæt) åbner `BackoffSetsInfoDialog`, så handlingen konsekvent forklarer værdien frem for at fejle tavst.
   - `TouchRole.TICK` anvendes ved trinvis justering (swipe-step) og `TouchRole.COMMIT` ved bekræftet sletning (`IronLogConfirmDialog`).

## [2026-08-29] - Ejerbeslutning for skærm: `program-builder` + `volume-cockpit` (#PB-AUD-02)

- **Handoff-fil:** `docs/program-builder/impeccable-scan-2026-08-29.md`
- **Konflikt/Tvetydighed:** Audit-dimensionen Adaptivity scorer 2/4 fordi skærmen er
  telefon-only med et fast 393dp-gitter — ingen tablet-, landskabs- eller size-class-tilpasning.
  Fundet anbefaler at dokumentere dette som en bevidst produktramme frem for et overset hul.
- **Autonom Beslutning:** "Telefon-portræt, ingen tablet/landskab/size-class-tilpasning" er en
  bevidst produktramme, ikke manglende arbejde. Ingen kodeændring.
- **Fravalgte alternativer:** At bygge adaptivitet (size-class-brud, landskabslayout,
  tablet-layout) — fravalgt fordi det modarbejder produktets formål og ikke er efterspurgt.
- **Begrundelse:** `PRODUCT.md` definerer IronLog som et gym-floor, én-hånds telefonværktøj
  (Operating Context: "single-hand phone operation"; Brand: "high-intensity lifting environments").
  Et gitter designet til 393dp er selve pointen, ikke en mangel.
- **Konsekvens:** Adaptivity-dimensionen forbliver 2/4 som en accepteret tradeoff. Findes igen i
  enhver fremtidig audit uden at skulle genbehandles.
- **Status:** `[AUTO-BESLUTTET — kræver ejer-review]`

