# Baseline

Tal som agenter skal kunne slå op frem for at huske. Opdateres af den agent
der ændrer tallet, i samme commit som ændringen.

Baggrund: gennem én arbejdsdag blev test-antallet videregivet mundtligt som
262, 282, 292 og 302 — alle forkerte på det tidspunkt de blev brugt. Tallet
levede i beskeder i stedet for i en fil, og hver agent arvede den forrige
agents forældede version. To agenter opdagede selv afvigelsen ved at tælle i
kilden; det er den adfærd der forventes.

## Unit-tests

| Dato | Antal | Kommando | Ændret af |
|---|---|---|---|
| 2026-08-07 | 316 | `./gradlew testDebugUnitTest` | UX-pipeline, Trin B (`61a828d`) — +5 i `TrainingProgramListViewModelTest` |
| 2026-08-08 | 370 | `./gradlew testDebugUnitTest` | Volumen-sessionen — back-off-optælling, blok-multiplikatorer, hovedløft-prædikat |
| 2026-08-09 | 375 | `./gradlew testDebugUnitTest` | Post-session-audit — RPE-population, back-off-RPE, varighed |
| 2026-08-09 | 379 | `./gradlew testDebugUnitTest` | Semantiske farveroller — SignalRole + signalRoleForDelta |
| 2026-08-09 | 380 | `./gradlew testDebugUnitTest` | Error states — retry-identitet i program builderen |
| 2026-08-10 | 392 | `./gradlew testDebugUnitTest` | Strategi-bevidst progression — styrende sæt, umålt RPE, foreskrevet vægt, én fejl-tærskel |
| 2026-08-10 | 402 | `./gradlew testDebugUnitTest` | `AxisScale` — y-akse-step udtrukket fra `AnalyticsScreen` så det kan testes |
| 2026-08-10 | 405 | `./gradlew testDebugUnitTest` | Autosave i program builderen — kladde-flaget, eksisterende program, fortryd der skriver |
| 2026-08-10 | 414 | `./gradlew testDebugUnitTest` | AI-export — brand i øvelsesnavnet, forældede øvelser ude af trends |
| 2026-08-10 | 419 | `./gradlew testDebugUnitTest` | AI-export audit A1-A5 — ét target-map, multiplier i blok-linjen, eksport-vindue, fire sessioner før en dom |
| 2026-08-10 | 420 | `./gradlew testDebugUnitTest` | Blok-multiplikatoren trykkes med to decimaler — 1,05 læste "1.0" i en rigtig udskrift |
| 2026-08-10 | 422 | `./gradlew testDebugUnitTest` | AI-exporten skæres på rotationer i stedet for kalenderuger |
| 2026-08-10 | 425 | `./gradlew testDebugUnitTest` | NEXT SESSION — exporten fik sin første fremadrettede sektion |
| 2026-08-10 | 427 | `./gradlew testDebugUnitTest` | En færdig session påstår ikke længere et back-off-antal sættene kan modsige |
| 2026-08-10 | 433 | `./gradlew testDebugUnitTest` | Preset'et slås op ét sted — den gemte kolonne før udledning, så det viste og det dømte target er samme tal |
| 2026-08-10 | 437 | `./gradlew testDebugUnitTest` | Post-session runde 2 — varighed mod forrige session på samme programdag; ingen sammenligning er ikke et nul |
| 2026-08-10 | 440 | `./gradlew testDebugUnitTest` | Et logget sæt får samme tidsstempel i hukommelsen som i rækken — R10, varigheden blev afkortet ved sidste sideindlæsning |
| 2026-08-10 | 445 | `./gradlew testDebugUnitTest` | En mislykket session kan ikke længere hæve målet til den vægt der blev fejlet på — HOLD og REGRESS ankrer begge i foreskrivningen |
| 2026-08-11 | 455 | `./gradlew testDebugUnitTest` | Coach's Corner dømmer af de tal den viser — ét reading, trigger-navngivet ordlyd, og et målt tegnbudget på statusstrimlen |
| 2026-08-11 | 457 | `./gradlew testDebugUnitTest` | Prosabudget på verdict-boksen: længste gren 172 → 99 tegn, spredningen 126 → 42 |
| 2026-08-11 | 464 | `./gradlew testDebugUnitTest` | LX1 — `firstIncompleteTarget`: markøren frøes nu ved sideindlæsning i stedet for kun efter en toggle |
| 2026-08-11 | 470 | `./gradlew testDebugUnitTest` | LX10 — `stillOpenOn`: frøet drives af gyldighed, så et af-tik ikke fjerner markøren for resten af sessionen |
| 2026-08-12 | 480 | `./gradlew testDebugUnitTest` | AC8 — `withZeroIdsNormalized`: én test per relation der kan bære en id-0-reference, plus de tre "lad være"-tilfælde |
| 2026-08-12 | 489 | `./gradlew testDebugUnitTest` | AC3/AC4 — `computeEffectiveTarget` udtrukket fra `WorkoutSessionViewModel` så Settings og loggen deler ét tal |
| 2026-08-12 | 491 | `./gradlew testDebugUnitTest` | AC9 — stangvægtens tests erstattet af hviletid (inkl. clamp) og timer-lydens skrivevej |
| 2026-08-12 | 507 | `./gradlew testDebugUnitTest` | AC6 — `PrCalculator`: rekord-udvælgelse, uafgjort er ikke en rekord, og én session sætter højst én |
| 2026-08-12 | 510 | `./gradlew testDebugUnitTest` | AC6 — kropsvægt: ingen aflæsning giver intet multiplum frem for 1,0 |
| 2026-08-12 | 586 | `./gradlew testDebugUnitTest` | AC5 — `WorkoutPageLoader` udskilt: 30 på sidebyggerne, 20 på cachene, 26 på sideindlæsning/sætlogning/afslut-workout |
| 2026-08-12 | 615 | `./gradlew testDebugUnitTest` | AC5 — `DefaultWorkoutPageLoader` selv: begge faser mod mockede repositories, inkl. legacy-strategirækker og preset over blok |
| 2026-08-12 | 617 | `./gradlew testDebugUnitTest` | B1 — kropsvægtens talsystem i AI-eksporten, målt under `Locale` da-DK så testen faktisk kan fejle |
| 2026-08-12 | 620 | `./gradlew testDebugUnitTest` | B7 — et udført back-off er et hard set; preview-rækken er stadig ikke |
| 2026-08-12 | 621 | `./gradlew testDebugUnitTest` | B4 — `saveMuscleGroupTargets` udsender nu på `_dbSyncError` i stedet for at fejle tavst |
| 2026-08-12 | 652 | `./gradlew testDebugUnitTest` | B9 — `TrainingFrequencyCalculator` (10), `RpeAdherenceCalculator` (13), sessionslisten bag styrkekurven (5), AI-eksportens RPE-population og back-off-target (3) |
| 2026-08-12 | 658 | `./gradlew testDebugUnitTest` | B5-3 — plateau-båndet skalerer med 1/√n og har et gulv; B5-2 — `plural()` |
| 2026-08-12 | 660 | `./gradlew testDebugUnitTest` | A11 — `PrCalculator.recent` viser gældende rekord pr. løft: to nye tests for dedupe og for at cap'en tæller løft, og `recent caps the list` skrevet om fordi den testede den nu forkerte adfærd |
| 2026-08-13 | 661 | `./gradlew testDebugUnitTest` | R1 — vinduets længde udledes af vinduet: ny regressionstest for at en session i mandags-snappets hale bliver plottet, og tre tests skrevet om fordi de fastholdt antagelsen "4 weeks = 28 days" som fejlen bestod i |
| 2026-08-13 | 662 | `./gradlew testDebugUnitTest` | R2 — ét rep-loft: et otte-reps-sæt tæller nu til PR'en, og intet sæt inden for loftet giver `null` frem for den lagrede kolonne, hvis forespørgsel er slettet med fallbacken |
| 2026-08-13 | 663 | `./gradlew testDebugUnitTest` | R5 — PR-linjen er det største af den rep-cappede PR og kurvens maksimum, så en prik ikke kan stå over linjen mens kortet skriver "At PR" |
| 2026-08-13 | 668 | `./gradlew testDebugUnitTest` | ai-studio A2 — ejerbeslutningerne pinnet: "Select Logged" udvider frem for at erstatte, og "Clear All"s undo bærer hele den tidligere mængde. Begge kunne rulles tilbage uden at noget blev rødt |
| 2026-08-13 | 669 | `./gradlew testDebugUnitTest` | R7 — PR-linjen er et MÅLT single eller ingenting: fire tests på `getMeasuredSingle`, og R5's tre tests skrevet om til fem fordi R7 vender deres forventning — linjen bliver stående under kurven, og aksen skal holde uden den. Talt mod `agents/analytics` |
| 2026-08-13 | 673 | `./gradlew testDebugUnitTest` | S5 — Copy from History's uge-inddeling udtrukket til `groupSessionsByRecency(sessions, today)`: fem tests på mandagsgrænsen fra begge sider, på at samme session flytter sektion når `today` gør, og på at rækkefølgen This Week → Last Week holder. Logikken kunne ikke testes før, fordi den læste `LocalDate.now()` inde i et `remember`. Talt mod `agents/modelsheet-loggings` |
| 2026-08-13 | 678 | `./gradlew testDebugUnitTest` | O2 — dagtype-etiketten under datoen cappes til syv tegn med et synligt afkortningstegn. Fem tests på `capDayTypeLabel`, inkl. LX18's "FULLBODY", som er præcis ét tegn over og derfor den sag der ville slippe igennem igen. Talt mod `agents/modelsheet-loggings` |
| 2026-08-13 | **684** | `./gradlew cleanTestDebugUnitTest testDebugUnitTest` | **Sammenfletningen.** `agents/modelsheet-loggings`, `agents/analytics`, `agents/program-builder`, `agents/settings` og `agents/modelsheet-program-builder` merget ind i `ux/fase-1`. Talt i `app/build/test-results/` EFTER hver merge på en tvungen kørsel |

| 2026-08-14 | **702** | `./gradlew testDebugUnitTest` | PR-06 — `BackupAgeTest` (8) på backup-alderens fire trin, deres grænser og et tidsstempel i fremtiden, plus `BackupAgeLineScreenshotTest` (2) med goldens i begge temaer. Talt i `app/build/test-results/` på `ux/fase-1` |
| 2026-08-14 | **687** | `./gradlew testDebugUnitTest` | PR-01 — **tallet FALDT.** `CalculateFatigueWarningUseCaseTest` og `SuggestLoadUseCaseTest` slettet sammen med de to use-cases, som ingen af appens skærme kaldte. 15 tests der kun beviste at død kode virkede |
| 2026-08-14 | **707** | `./gradlew testDebugUnitTest` | **Efter merge af `agents/rest-beep` (som bar `agents/flow-events` med sig) ind i `ux/fase-1`.** Det ENESTE af dagens tal der er målt på integrationsgrenen selv. Rækkerne nedenfor på 687/688 er talt mod deres egne grene og er ingen af dem rigtige her — de skiltes før PR-06, PR-01 og PR-07 landede. Kør tallet efter hver merge; det er tredje gang samme fælde |
| 2026-08-14 | **688** | `./gradlew testDebugUnitTest` | Flow-gennemgang — `onTimerFinished` fra `Channel` til `SharedFlow`: ny test på at BEGGE collectors ser signalet (fan-out gav det til én), og "exactly once" skrevet om fordi `first()` aldrig kunne se en anden emission. Talt mod `agents/flow-events` |
| 2026-08-14 | **688** | `./gradlew testDebugUnitTest` | Bip ved endt hvile — `isTimerBeepEnabled` round-tripper og rører ikke ducking-flaget ved siden af. De to navne (`isTimerSoundEnabled` = ducking, `isTimerBeepEnabled` = lyd) er tætte nok til at kunne byttes om ved et uheld, og testen er der for netop det. Talt mod `agents/rest-beep` |
| 2026-08-14 | **687** | `./gradlew testDebugUnitTest` | Undo-payloaden flyttet fra ét felt på ViewModel'en ud på eventet. **Tallet faldt med én, og det er den rigtige retning:** to tests bevogtede `pendingSetUndo == null`, en tilstand der ikke længere kan opstå — `undoSetDelete(payload)` gør compileren til vagten. Den ene er erstattet af regressionstesten for fejlen de to aldrig fangede (snackbar A fortrød sæt B); den anden er slettet, fordi nabotesten allerede dækker det tomme kald. Talt mod `agents/flow-events` |
| 2026-08-14 | **706** | `./gradlew testDebugUnitTest` | Handoff v6 — `relative strength card with a single session` (golden). Beviser A2: ét ratio-punkt tegner ingen linje, så højreaksen og ratio-legenden forsvinder i stedet for at ramme en tom kurve ind |
| 2026-08-14 | **705** | `./gradlew testDebugUnitTest` | **Crash-rettelsen.** `hasData is false when only one of the two layers has a series` pinner den kontrakt de fire Vico-flows nu gater deres transaktion på. Appen døde to gange på enheden på `IllegalArgumentException: At least one series should be added` — se `docs/analytics/handoffs/analytics-handoff.md` #A1 |
| 2026-08-14 | **708** | `./gradlew cleanTestDebugUnitTest testDebugUnitTest` | PR-09 — `no branch returns ERROR, whatever the inputs` (+1) pinner reglen frem for den ene gren, efter `ReadinessTone.ERROR` → `WARN` på REGRESSING-`else`. Fire eksisterende ERROR-assertions rettet til WARN, ingen test slettet. Talt i `app/build/test-results/` på `agents/readiness-tone`, som er cuttet fra `ux/fase-1` @ `e21c7bd` (707) |
| 2026-08-14 | **704** | `./gradlew testDebugUnitTest` | PR-07 — `RelativeStrengthCalculatorTest` (15) på interpolationens tre grænser (kun mellem to vejninger, intet efter den sidste, intet over 21 dage), på at kg-linjen brækker over et for stort hul, på x-akse-paritet med `OneRmTrendCalculator` og på årsaggregeringen, plus `RelativeStrengthCardScreenshotTest` (2) med goldens i begge temaer. Talt i `app/build/test-results/` på `agents/relative-strength` |
| 2026-08-14 | **708** | `./gradlew testDebugUnitTest` | **Efter merge af `agents/training-product-review` og `agents/readiness-tone` ind i `ux/fase-1`** (`ce13a47`, `4818099`). Målt på integrationsgrenen selv, 47 XML-filer, `failures=0 errors=0 skipped=0`. Review-grenen bar kun dokumenter og `reach_sweep.py`, så hele stigningen fra 707 er PR-09's ene nye test — tallet er identisk med rækken ovenfor målt på `agents/readiness-tone`, hvilket er hvad man skal forvente når kun én af de to grene rører kode |
| 2026-08-14 | **708** | `./gradlew testDebugUnitTest` | **Efter merge af `agents/formgap-card` og `agents/readiness-corroboration` ind i `ux/fase-1`** (`a34f39e`, `3fca045`). **Tallet står stille, og det er pointen:** FGC-01 slettede 296 linjer UI uden at røre en eneste test. Ingen test rørte `FatigueCard`, `fatigueModelProducer` eller de tre state-felter — efterprøvet med en søgning over hele træet før sletningen. Et kort kunne altså fjernes uden at noget blev rødt, hvilket siger mere om kortets testdækning end om ændringen. Talt i `app/build/test-results/`, 47 XML-filer |
| 2026-08-14 | **725** | `./gradlew testDebugUnitTest` | **Efter merge af `agents/wellness-verdict` ind i `ux/fase-1`.** PR-03: `WellnessSignalTest` (11) og `ReadinessAdvisorTest` 25 → 31. Fire eksisterende tests skiftede forventning, ikke fordi adfærden blev forkert, men fordi de dømte på ÉN session — hvilket den nye pålidelighedsgate gør upålideligt. De bruger nu et minimumsvindue på fire ens sessioner, så de stadig måler skalaen og ikke gaten. Kravet er ikke sænket for at få dem til at bestå. Talt i `app/build/test-results/`, 48 XML-filer |
| 2026-08-15 | **752** | `./gradlew cleanTestDebugUnitTest testDebugUnitTest` | **Efter merge af `agents/block-outcome` ind i `ux/fase-1`.** PR-04. Målt på integrationsgrenen selv, 53 XML-filer, `failures=0 errors=0 skipped=0`. **738 + 4 + 10 = 752, og det er hele kontrollen:** begge grene var cuttet fra samme commit og målte 742 og 748 hver for sig, så et andet tal her ville betyde at en af dem havde overskrevet den andens tests frem for at lægge til |
| 2026-08-15 | **742** | `./gradlew cleanTestDebugUnitTest testDebugUnitTest` | **Efter merge af `agents/machine-brand` ind i `ux/fase-1`.** MB-01. Målt på integrationsgrenen selv, 51 XML-filer, `failures=0 errors=0 skipped=0`. Værd at bemærke om rækken ovenfor: **den ubrandede test ville på det bare ord have været grøn præcis når rækken ikke rendrede noget** — chippen alene ville have opfyldt den. En positiv assertion der kan opfyldes af en anden node end den man tester, måler ingenting |
| 2026-08-14 | **738** | `./gradlew cleanTestDebugUnitTest testDebugUnitTest` | **Efter merge af `agents/swap-path` ind i `ux/fase-1`** (`9c42e0a`). SWP-01. Målt på integrationsgrenen selv, 51 XML-filer, `failures=0 errors=0 skipped=0`. **Rækken ovenfor på 737 var grøn og alligevel forkert om virkeligheden:** PR-12's seks tests bestod alle, mens linjen de dækkede sad bag en gate ingen kunne åbne. Grønne tests beviser at en funktion regner rigtigt, ikke at nogen kalder den. Det er den eneste grund til at læse denne række |
| 2026-08-14 | **737** | `./gradlew cleanTestDebugUnitTest testDebugUnitTest` | **Efter merge af `agents/library-recency` ind i `ux/fase-1`** (`15dfbe8`). PR-12 + PR-11: `RecencyBucketTest` (6) og `LastPerformanceLabelTest` (6). Målt på integrationsgrenen selv, 50 XML-filer, `failures=0 errors=0 skipped=0` — identisk med tallet på agentgrenen, hvilket er hvad man skal forvente når ingen anden gren har rørt kode siden 725. **PR-11's sletning kostede nul tests**, fordi `TrainingProgramListViewModelTest`s fixture aldrig satte `weeklySets`/`estimatedTonnage` ved navn; to felter kunne altså fjernes uden at noget blev rødt — samme observation som FGC-01's række ovenfor |

| 2026-08-14 | **738** | `./gradlew cleanTestDebugUnitTest testDebugUnitTest` | SWP-01 — bibliotekets døde swap-mode begravet, PR-12's linje flyttet til `QuickExercisePickerSheet`. **Netto +1 dækker over −1 og +2.** Slettet: `swap mode always replaces the selection with a single id`, som bevogtede en gren kun bibliotekets `isSwapMode` kunne nå — og den kunne aldrig blive sand (`grep -rn "swapping_planned_id" app/src/` gav én læsning og to `remove`, ingen skriver). Nyt: `QuickExercisePickerSheetTest` (2), som rendrer den rigtige sheet i begge tilstande frem for at kalde en funktion — præcis den kontrol PR-12's seks grønne tests ikke var. `WorkoutSessionViewModelTest`s otte picker-assertions fulgte typeskiftet `Exercise` → `ExerciseWithMeta` uden at blive svækket. Talt i `app/build/test-results/`, 51 XML-filer, `failures=0 errors=0 skipped=0`, på `agents/swap-path` cuttet fra `ux/fase-1` @ `ce52a76` (737) |
| 2026-08-14 | **725** | `./gradlew cleanTestDebugUnitTest testDebugUnitTest` | PR-03, ejerens rettelse af gaten — `MIN_ANSWERED_SESSIONS = 4` oven i procentgaten. To nye tests (3 besvarede sessioner er for få, 4 er nok); fire eksisterende `WellnessSignalTest`-tilfælde skrevet om fordi de dømte på ÉN session og nu ville have været upålidelige. Ingen test slettet, minimumskravet ikke sænket. 48 XML-filer, `failures=0 errors=0 skipped=0` |
| 2026-08-14 | **723** | `./gradlew cleanTestDebugUnitTest testDebugUnitTest` | PR-03 — wellness ind i dommen. `WellnessSignalTest` (9) på gaten ved præcis 50 %, den inklusive 6,5-tærskel, det trailende 8-vindue og på at omregningen er MÅLT mod `ReadinessTrendCalculator`s egne plottede værdier frem for gentaget. `ReadinessAdvisorTest` 25 → 31 (+6) på de fire kombinationer af Form Gap og wellness, plus at wellness ikke kan nå andre grene end REGRESSING. Talt i `app/build/test-results/`, 48 XML-filer, `failures=0 errors=0 skipped=0`, på `agents/wellness-verdict` cuttet fra `ux/fase-1` efter FGC-01's merge |
| 2026-08-14 | **737** | `./gradlew testDebugUnitTest` | PR-12 — sidste præstation når frem til swap-beslutningen. `RecencyBucketTest` (6) på den udtrukne `formatRecencyBucket`, hvor 7- og 30-dages-grænserne nu bor alene og er asserteret fra begge sider (6/7 og 29/30), og `LastPerformanceLabelTest` (6) på bibliotekets linje: ingen historik giver ingen linje, én kolonne alene giver heller ingen, og `vægt×reps`-formen er den samme som logskærmens. PR-11 slettede to felter uden en eneste test — `TrainingProgramListViewModelTest`s fixture satte dem aldrig ved navn. Talt i `app/build/test-results/`, 50 XML-filer, `failures=0 errors=0 skipped=0`, på `agents/library-recency` cuttet fra `ux/fase-1` @ `648834e` (725) |
| 2026-08-15 | **742** | `./gradlew cleanTestDebugUnitTest testDebugUnitTest` | MB-01 — brandet erstatter ordet "Machine" i `QuickExercisePickerSheet`. **+4, ikke +3:** de tre fra udkastet plus én på **blank** brand, fordi gaten læser `isNullOrBlank` og et tomt felt på `!= null` alene ville fjerne ordet uden at sætte noget i stedet. Alle fire matcher rækkens **merged** node på navn + linje frem for på det bare ord: udstyrs-chippen over listen staver også "Machine", så et træbredt `onNodeWithText("Machine")` finder to noder og fejler uanset hvad rækken gør — begge retninger, både `assertExists` og `assertDoesNotExist`. Udkastets tre tests fejlede alle på præcis det i første kørsel. Talt i `app/build/test-results/`, 51 XML-filer, `failures=0 errors=0 skipped=0`, på `agents/machine-brand` cuttet fra `ux/fase-1` @ `517ac2c` (738) |
| 2026-08-15 | **748** | `./gradlew cleanTestDebugUnitTest testDebugUnitTest` | PR-04 — den program-brede udfaldsdom. `BlockOutcomeTest` (8) på optællingen og linjens ordlyd, inkl. at SLOWING tælles som "down" og ikke som "flat", og at et løft uden grundlag falder ud af BEGGE tal. `BlockOutcomeLineTest` (2) er selve MÅLINGEN af tegnbudgettet: linjen rendres i Coach's Corners rigtige bredde (327dp, 393dp/440dpi) og sammenlignes med en kendt enkeltlinje — de to andre budgetter på skærmen (35 og 115) er målt på enheds-captures, og begge blev overskredet usete én gang. Talt i `app/build/test-results/`, 53 XML-filer, `failures=0 errors=0 skipped=0`, på `agents/block-outcome` cuttet fra `ux/fase-1` @ `517ac2c` (738) |
| 2026-08-14 | **708** | `./gradlew cleanTestDebugUnitTest testDebugUnitTest` | FGC-01 — Form Gap-**grafen** fjernet fra analytics-skærmen. **Tallet står stille, og det er pointen:** `FatigueCard`, `fatigueModelProducer` og tre state-felter er væk, og ingen test rørte nogen af dem — hele beregningen ligger i `FormGapCalculator`, som er urørt. Talt i `app/build/test-results/`, 47 XML-filer, `failures=0 errors=0 skipped=0`, på `agents/formgap-card` cuttet fra `ux/fase-1` @ `d4534dd` (708) |
| 2026-08-17 | **756** | `./gradlew testDebugUnitTest` | BUG-006 — importens anchor. `LoggingRepositoryTest` +4 på `createSessionFromTemplate`, som indtil nu var HELT udækket: at `planned_exercises.targetWeight` er det samme tal som sætterne præudfyldes med, i alle tre grene af fallback-kæden (`nextSessionTargetWeight` / sidste top-sæt / Kg-cellen), plus at 0.0 lander som `null` og ikke som en prescription på nul. De to første var RØDE før ændringen — de er selve fejlen: cellen blev skrevet ind som anchor mens sætterne kom fra progressionen, så motoren dømte mod et tal skærmen aldrig viste. Talt i `app/build/test-results/`, 53 XML-filer, `failures=0 errors=0 skipped=0`, på `agents/import-anchor` cuttet fra `ux/fase-1` @ `17f485f` (752) |
| 2026-08-17 | **762** | `./gradlew testDebugUnitTest` | BUG-006 del 2 — anchor'en bliver synlig og cellen får forrang. `WorkoutPageBuildersTest` +5 på at `Plan:`-linjen bærer vægten når anchor'en er kendt, og at den er ordret uændret når den ikke er (null og 0.0 hver for sig, fordi 0.0 er "ukendt" og ikke en prescription på nul), samt at `→`-grenen på en færdig session ikke ændrer sig. `LoggingRepositoryTest` +1 netto: de to tests fra `import-anchor` der pinnede "progressionen slår cellen" er vendt om, fordi reglen er vendt om — cellen er ejerens instruktion og vinder, med en tom celle som opt-out så urørte slots progredierer videre selv. **Verificeret på enhed** for Plan-linjen (importeret session, alle seks rækker, ingen afkortning i `maxLines = 1`); celle-forrangen er dækket af unit tests, ikke af en enheds-kørsel. Talt i `app/build/test-results/`, 53 XML-filer, `failures=0 errors=0 skipped=0`, på `agents/plan-line` cuttet fra `ux/fase-1` @ `96a2345` (756) |
| 2026-08-17 | **765** | `./gradlew testDebugUnitTest` | BUG-006 del 3 — samme invariant i `copyFullWorkout`. `LoggingRepositoryTest` +3: kopien beholdt kildens `targetWeight` mens sætterne kom fra kildens progression, altså nøjagtig den divergens importen lige havde fået fjernet, én funktion længere henne. De syv eksisterende copy-tests asserterede reps og RPE og aldrig `targetWeight` — hullet var ikke at der manglede tests, men at ingen af dem pinnede forholdet MELLEM to felter. **Første forsøg var forkert og testen fangede det:** anchor blev udledt af `baseWeight`, men no-strategy-grenen kopierer de loggede sæt ordret og rører aldrig `baseWeight`, så en kopi ville have fået anchor 105 mod sæt på 110. Anchor læses nu af `preparedSets` — altså af det faktiske output frem for af en parallel beregning, hvilket også holder hvis nogen tilføjer en fjerde gren. Alle tre verificeret røde med fixet stashet. Talt i `app/build/test-results/`, 53 XML-filer, `failures=0 errors=0 skipped=0`, på `agents/copy-anchor` cuttet fra `ux/fase-1` @ `375ac22` (762) |
| 2026-08-17 | **769** | `./gradlew testDebugUnitTest` | Importens overskriv-sti — `createSessionFromTemplate`s eneste destruktive gren, hidtil udækket i BEGGE retninger. `LoggingRepositoryTest` +4: at en optaget dato returnerer `Conflict` og sletter INTET, at `forceOverwrite` sletter øvelser → session → indsætter (rækkefølgen asserteret, ikke bare kaldene), at en tom dato ikke sletter noget, og at en **færdiggjort** session slettes på lige fod — intet i datalaget ser på `isCompleted`, og ejerens eneste værn er REPLACE-dialogen. Karakteriserings-tests der passer med det samme er værdiløse hvis de ikke kan fejle, så guarden blev **muteret** (`if (!forceOverwrite)` → `if (false)`) og Conflict-testen fejlede som den skal. En code-review fangede desuden at COMPLETED-testen først var vakuøs: den stubbede en session som færdiggjort samtidig med at `getLastCompletedWorkoutByDayId` gav null, hvilket SQL'en ikke kan producere, så den nåede aldrig stien. Rettet, og pinner nu også at erstatningen seedes fra præcis de rækker kaldet sletter. Talt i `app/build/test-results/`, 53 XML-filer, `failures=0 errors=0 skipped=0`, på `agents/overwrite-tests` cuttet fra `ux/fase-1` @ `fb911ae` (765) |
| 2026-08-17 | **771** | `./gradlew testDebugUnitTest` | BUG-006 del 4 — tredje og sidste sted samme invariant var brudt. `swapExerciseInWorkout` nulstillede `nextSessionTarget*`, fejl-tælleren og strategien, men ikke `targetWeight`: efter et bytte pegede `exerciseId` på en anden øvelse mens anchor'en stadig var den forriges. Nåeligt gennem numpad'ens `baseValue`, der filtrerer swap'ets 0.0-sæt væk og falder gennem til `targetWeight`, så Kg-feltet tilbød bænkpres-vægten på en dumbbell press. `LoggingRepositoryTest` +2, og funktionen havde nul tests i forvejen. **Sweepet er nu komplet:** de fem steder der opretter eller muterer en `PlannedExercise` er importen, kopien, byttet (alle tre rettet), session-fra-bunden og tilføj-øvelse (begge satte allerede `null`). Talt i `app/build/test-results/`, 53 XML-filer, `failures=0 errors=0 skipped=0`, på `agents/swap-anchor` cuttet fra `ux/fase-1` @ `9577b27` (769) |
| 2026-08-17 | **777** | `./gradlew testDebugUnitTest` | PR-10 + AC3b — det fjerde sted der regner effektivt volumenmål slettet, og målredigerings-arket regner sit eget tal. `ProgramBuilderViewModelTest` +3 på det map ViewModel'en BYGGER (en manglende baseline skaleres nu i begge retninger, ×1,50 og ×0,55; en gemt baseline er uændret) — `PlannedVolumeSummaryTest`s 18 tests kunne ikke nå fejlen, fordi de tager `effectiveTargets` ind som parameter og fejlen sad i byggeren. `MuscleTargetEditorSheetTest` (3) rendrer det rigtige ark og trykker på stepperen: `12 → 18` bliver `13 → 20` UDEN en gemning, hvilket var ejerens fund. **Produktionskoden faldt med én linje** (+15/−16 over seks filer): tre kopier af aritmetikken erstattet af kald til `computeEffectiveTarget`. Første kørsel af arkets tre tests var RØD på tvetydighed frem for på adfærd — fire muskler har default 8, og `onNodeWithText` kræver præcis én node, så assertionen ramte tre rækker stepperen aldrig rørte; CHEST fik derfor baseline 12. Talt i `app/build/test-results/`, 54 XML-filer, `failures=0 errors=0 skipped=0`, på `agents/builder-target` cuttet fra `ux/fase-1` @ `87c028b` (771) |

De tre rækker med "talt mod" er hver især rigtige på deres egen gren og ingen af dem
rigtige på `ux/fase-1`.

**Rækken 684 var forældet, og det er værd at se hvordan.** Den blev skrevet efter fem merges, og
`agents/feedback-guardrails` blev merget ind BAGEFTER (`7d00abf`) uden at nogen rørte denne fil. En
kørsel 2026-08-14 gav 700 med otte nye tests, så tallet stod på 692 hele døgnet mens filen påstod
684. Splittet 8 + 8 er udledt; kun 700 er en kørsel. Det er anden gang samme fælde: **merger du en
gren ind, så kør tallet og skriv det her, også når du ikke selv har skrevet en test.**

**Regn det ikke efter på papir — det gav 679 og var forkert.** Fejlen er værd at kende, for det
er den denne fil findes for: `agents/analytics` var elleve commits bagud og havde derfor aldrig
ai-studios A2 (+5). Dens 669 voksede fra **663**, ikke fra 668, altså +6 og ikke +1. De to grene
voksede fra hver sit udgangspunkt, så "det største tal plus forskellen" rammer ved siden af. Kun
en kørsel efter merget ved hvad tallet er.

De tre sidste grene — `program-builder`, `settings` og `modelsheet-program-builder` — flyttede
**ikke** tallet. Tre fulde UX-runder med QA og nul nye unit-tests er ikke i sig selv forkert, når
fundene er visuelle, men det er værd at se: de er alle lukket på screenshots og målinger, ikke på
noget der kører i CI.

Bemærk hvordan 2026-08-08 gik: tallet blev opdateret syv gange i CLAUDE.md's
overskrift i løbet af dagen og nul gange her, så denne fil stod på 316 mens
sandheden var 370. Dubletten er nu fjernet fra CLAUDE.md — tallet står kun her.

Filen blev slettet i `6989c40` sammen med resten af `docs/`-træet og gendannet
2026-08-12 fra `6989c40^`. Det var ikke oprydningen der var forkert, men at
CLAUDE.md og begge UX-skills stadig peger hertil for tallet: en regel der
henviser til en fil der ikke findes, er en regel der bliver ignoreret. Slettes
den igen, skal henvisningerne fjernes i samme commit.

Tallet tælles i `app/build/test-results/testDebugUnitTest/*.xml`, ikke i
Gradles konsol-output — en UP-TO-DATE kørsel udskriver intet og beviser
ingenting. Tving en reel kørsel med `--rerun` eller `cleanTestDebugUnitTest`
hvis du skal bruge tallet som evidens.

## Skema

| | |
|---|---|
| Room-version i `AppDatabase` | **39** |
| Telefonens `user_version` pr. 2026-08-07 | **36** |

`MIGRATION_36_37` (AC1) dropper `note`, `painLevel` og `painLocation` fra `set_inputs` ved
at bygge tabellen om. `MIGRATION_37_38` (AC2) dropper `rpe_trend`, `deload_suggestions` og
`deload_modifiers` helt. `MIGRATION_38_39` (AC6) tilføjer `planned_workouts.bodyweightKg` —
nullable uden default, så to års tavshed ikke bliver til to år hvor du vejede nul.

Installerer du en build hvis skema er ÆLDRE end telefonens, nægter Room at
åbne databasen og appen crasher ved start. Der er ingen
`fallbackToDestructiveMigration` i projektet, så data går ikke tabt — men
appen starter ikke. Læs telefonens version med:

```
adb shell run-as com.example.ironlog od -A d -t u1 -j 60 -N 4 \
  databases/ironlog_database.db
```
