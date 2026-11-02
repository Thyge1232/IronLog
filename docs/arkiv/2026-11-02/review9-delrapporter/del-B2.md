# Delrapport B2 — Today: log-dialoger/menuer, noter, kopiér historik og post-session

Startcommit: `b6c8c9c8` (gren `redesign`). Alle stier er relative til `app/src/main/java/com/example/mymenuapp/`, medmindre andet står. Goldens ligger i `app/src/test/screenshots/`.

Omfang: 30 tilstande (`log-*` 13, `post-session-*` 14, `copy-history*` 2, `exercise-notes` 1; `log-backup-working` er reelt Backup-skærmen og er kun set én gang). 55 af 60 PNG'er åbnet; alle tilstande fra "De 133" er åbnet i begge temaer. Ikke åbnet: `copy-history-dark`, `copy-history-expanded-light`, `log-copy-history-empty-light`, `log-finish-blocked-dark`, `log-backup-working-dark` (ikke på 133-listen; modsat tema er set).

Skills: `ui-measure` (kontrast og pixel, læst fra disk og fulgt). Fravalgt: `ux-review`/`ux-qa` (kræver telefon og skriver handoff/qa-report — her er det kun læsning), `verificer-paastand` (ingen ekstern påstand at efterprøve).

---

## 1. Områdeafsnit

### 1.1 Afslutning af pas (§4.2 flow 1, sidste del)

Kaldsvejen er: `FinishWorkoutBar` / topbar "Finish workout" → `WorkoutSessionFinish.openSurvey()` (`WorkoutSessionFinish.kt:94`) → `WorkoutCalendarScreen.kt:469-478` afslutter straks, hvis alle sæt er logget, ellers vises "N sets not logged" (`WorkoutCalendarScreen.kt:510-529`, golden `post-session-finish-confirm-*`) → `finishWorkout()` (`WorkoutSessionFinish.kt:113-469`) beregner dom og næste mål pr. øvelse, skriver dem til programmet i én transaktion (`completeWorkoutAndProgressTargets`, `:397`) og sætter `isSessionFinished` → `PostSessionFlashScreen` med `askMetricsFirst = true` (`WorkoutCalendarScreen.kt:508`) → først et helskærms-trin "Session metrics" (`SessionMetricsStepScreen.kt`), så rapporten.

Klik med alle sæt logget: Finish (1) → Skip (2) → Done (3). Det mellemliggende målingstrin koster et tryk hvert pas og har hverken golden eller test (UX-B203). Et tomt pas afvises med en fejlbesked i stedet for at blive afsluttet (`WorkoutSessionFinish.kt:196-204`) — godt. Tilbage-knappen på rapporten er ikke håndteret (UX-B215).

På en rigtig telefon ligger rapporten **inde i** appens skal: appens topbar og bundnavigation skjules ikke, så rapporten får to topbarer og to bundbarer oven i hinanden (UX-B202). Goldens tegner rapporten alene og skjuler det.

### 1.2 Post-session-rapporten

Rækkefølgen er: hædersmærke + "Workout complete" → 4 fliser (Duration, Volume, RPE vs plan, Sets) → evt. "Lower volume expected…" → "Next time" → "Records" → "Session metrics" → "Periodization" (blok/uge). Den faste footer (backup-linje + Done) måler 140 dp (målt, §4).

Det stærkeste kort er **"Next time"**: hver øvelse får en retning (pil/lig), en dom og "100 → 102.5 kg × 5", og vægtkolonnen står højrestillet med fast bredde (test `weights share one right edge…`). Det er netop den gennemskuelighed, §4.3 efterspørger. Svaghederne er, at "Hold" aldrig siger hvorfor (LOGIC-B202), at dobbelt-progressionens streak-tæller vises på en måde goldens ikke kan vise (LOGIC-B203), at navnet afkortes ved stor skrift (A11Y-B201), og at tre markører siger det samme (UX-B211).

**"Records"** bygger på e1RM uden at sige det (UX-B204), nedtoner et rekordløft til "New block PR" (UX-B205), og — alvorligst — mærker det løft, der er **længst** fra sin bedste, som "Closest to best" (LOGIC-B201).

### 1.3 Uge-/blokskifte

Fremrykning sker kun manuelt: på rapportens sidste kort (`PostSessionFlashScreen.kt:453-508`) eller i Volume Cockpit. Kortet ligger under folden i alle goldens med "Next time" eller "Records", og Done fører væk uden påmindelse (UX-B201). Dialogens brødtekst er domænejargon, hvor "Targets drop ×0.90 → ×0.55" let læses som belastning (UX-B206). Tælleren "Session 1 of 5 this week" tæller rotationer, ikke uger, og kortet nævner aldrig den aktuelle blok og uge (UX-B207). Bekræftelse + undo-snackbar (`PostSessionFlashScreen.kt:119-128`, `WorkoutSessionWorkout.kt:258-305`) er en god fejlbeskyttelse.

### 1.4 Menuer, dialoger, noter og kopiér

- **Topbar i redigeringstilstand** (`log-editing-topbar-menu-*`): "Edit targets" åbner muskelmål-editoren, ikke øvelsesmål (UX-B209). Redigering af et færdigt pas genberegner ikke næste mål — det står i dialogen, men der er ingen vej til at rette det (LOGIC-B205). Sletning af et færdigt pas efterlader de mål, passet skrev til programmet (LOGIC-B204).
- **Kortets menu og "Remove sets"** (`log-card-delete-menu-*`): fungerer med undo; header-glyffen og menuskillerne er støj (DS-B202). Dialogen for "Delete exercise" lover, at historikken bevares, men passets egne sæt forsvinder fra statistikken (UX-B210).
- **"Leave this session?"** (`log-leave-session-*`) findes kun i testen (UX-B208).
- **Noter**: noter gemmes pr. pas, mens pladsholderen beder om faste opsætningsnoter (UX-B214). I mørkt tema forsvinder fliserne i historikfanen (DS-B203). "Discard note?" (`log-notes-discard-*`) virker efter hensigten.
- **Kopiér historik**: to tryk og intet indholdsoverblik (UX-B213); semantikken mangler udvidet/sammenfoldet-tilstand (A11Y-B202). Tom tilstand (`log-copy-history-empty-*`) er klar.
- **Spørgeskema** (`post-session-survey-*`): to skillelinjer oven i hinanden (UI-B201), skalaer med modsat retning (UX-B212). Fejltilstanden beholder svarene og siger det ("Couldn't save. Your answers are kept — try again.") — godt.

### 1.5 Regler brugeren ser (§4.3)

- **Progression**: domme beregnes med samme strategi som visningen (`WorkoutSessionFinish.kt:268-299`). Fald i vægt sker først ved anden kortfaldne session (`ProgressionEngine.kt:216-218`), og kortet siger det ("Short two sessions in a row, so the weight drops one step"). Teksten er fast, også ved tredje fald i træk (indgår i UX-B211).
- **PR**: e1RM med RPE (`AnalyticsCalculator.kt:107-111`), et fælles PR-kriterium (`PrCalculator.kt:43`). Uklar betegnelse og forkert udvælgelse: UX-B204, UX-B205, LOGIC-B201.
- **Blokdom / volumen**: noten "Lower volume expected" vises ved ethvert fald, også −1 %, og selvom eksplicitte presets ikke skaleres af blokken (LOGIC-B206).

---

## 2. Fundregister

### LOGIC-B201 · P1 · "Closest to best" viser løftet længst fra sin bedste
- **Goldens:** ingen dækker valget — fixtures sætter `topLiftDelta` direkte (`PostSessionFlashScreenshotTest.kt:36-58`). Mærkatet ses i testen `a negative top lift is called closest to best` (`:224-228`).
- **Kode / kaldsvej:** `WorkoutSessionFinish.kt:387` → `AnalyticsCalculator.calculateSessionSummary` → `AnalyticsCalculator.kt:63` `var worstNegativeDelta = Double.POSITIVE_INFINITY` og `:125` `if (delta < 0.0 && delta < worstNegativeDelta)` (samme for blok: `:69`, `:141`) → `:184`/`:193` vælger det mest negative → `PostSessionFlashScreen.kt:256-260` hero → `PostSessionFlashComponents.kt:199-203` `else -> "Closest to best"`.
- **Sikkerhed:** Påvist i kode. Med deltaer −2 og −10 bliver −10 valgt. Ingen domænetest af valget (`grep -rni "closest\|worstNegative" app/src/test` giver kun skærmtesten).
- **Observation / problem / konsekvens:** Har passet ingen fremgang, vælger appen den øvelse, der faldt **mest**, og kalder den "Closest to best". Løfteren får det modsatte af sandheden på det kort, der skal motivere, og i AI- og Progress-sammenhæng vil tallet ikke stemme.
- **Løsning:** Vælg det største negative delta (nærmest 0): initialisér med `NEGATIVE_INFINITY`, sammenlign med `delta > closest`, og omdøb variablen. Tilføj en enhedstest med −2/−10, der forventer −2. Ret begge blokke (alle-tiders og blok).
- **Omfang:** S

### UX-B201 · P1 · Uge-/blokskiftet ligger under folden, og Done springer det over uden påmindelse
- **Goldens:** `post-session-report-light/-dark` (kortet "Periodization" starter ved y≈1854 px, footerkant ved 2015 px; knappen er usynlig), `post-session-next-direction-*` og `post-session-report-block-is-alltime-*` (kortet ligger helt under folden), `log-post-session-advance-*` (knappen, når den er nået).
- **Kode / kaldsvej:** `PostSessionFlashScreen.kt:453-508` er sidste element i den scrollende kolonne. `onDone` → `viewModel.dismissSessionSummary()` (`WorkoutCalendarScreen.kt:506`) uden at kigge på `isLastSessionInWeek` (`PostSessionFlashScreen.kt:188`). `grep -rln "advanceLabel\|AdvancePeriodizationDialog"` giver kun `PostSessionFlashScreen.kt` og `ProgramBuilderAdvanceDialog.kt`; ellers kun Volume Cockpit (`VolumeCockpitScreen.kt:456`).
- **Sikkerhed:** Placeringen er påvist i golden og kode. At brugere overser knappen, er `[SKØN]`.
- **Observation / problem / konsekvens:** I rotationens sidste pas er fremrykningen den vigtigste beslutning på skærmen — den styrer RPE og back-offs i næste rotation. Den ligger under 4 fliser, "Next time" (ca. 70 dp pr. øvelse `[SKØN]`), "Records" og "Session metrics", mens Done er en fast, fuldbred primærknap. Trykker man Done, kører næste rotation videre på den gamle uge, og ingen minder om det.
- **Løsning:** Når `isLastSessionInWeek`, placeres et kompakt "Advance to Peak week 1 →"-kort lige under fliserne, eller footeren får to knapper ("Advance & finish" primær, "Done" sekundær). Når rotationen er fuld og ugen ikke er rykket frem, vises en linje på Today ("Rotation done — advance to week 4?").
- **Omfang:** M

### UX-B202 · P2 · På telefonen står rapporten mellem appens egne top- og bundbarer
- **Goldens:** `post-session-report-*` er renderet uden skal (`PostSessionFlashScreenshotTest.kt:121-138`) og viser ikke stablen. Bundnavigationen måler 80 dp i `nav-bottom-light.png`.
- **Kode / kaldsvej:** `IronLogScaffold.kt:156-162` `showBottomBar` afhænger ikke af `isSessionFinished`; `:270` topbaren vises, når `logViewModel != null`. `grep -rn "isSessionFinished" nav/` giver 0 træf. Rapporten er indholdet i `WorkoutCalendarScreen.kt:479-508` og har selv en topbar med "⋮" (`PostSessionFlashScreen.kt:204-224`) og en footer på 140 dp.
- **Sikkerhed:** Påvist i kode. Højderne: footer 140 dp og bundnavigation 80 dp er målt; app-topbar ≈64 dp og rapportens topbar 48 dp er `[SKØN]`. Hvordan det ser ud på telefonen, er `[UMÅLT]`.
- **Observation / problem / konsekvens:** Ca. 332 dp af 873 dp (38 %) går til bjælker `[SKØN]`, og der står to overløbsmenuer over hinanden (appens med Finish/Edit/Settings og rapportens med kun "Export CSV"). Rapportens indhold får ca. 540 dp — derfor ligger UX-B201 endnu dybere i praksis.
- **Løsning:** Behandl post-session som en selvstændig skærm: skjul appens topbar og bundnavigation, når `isSessionFinished`, og flyt "Export CSV" til footeren som tekstknap eller ind i appens menu. Fjern rapportens egen topbar.
- **Omfang:** S–M

### UX-B203 · P2 · Et helskærms-målingstrin står mellem Finish og rapporten hvert pas — og har ingen golden
- **Goldens:** ingen. Alle `post-session-*` er renderet med `askMetricsFirst = false` (standard), mens appen altid sender `true` (`WorkoutCalendarScreen.kt:508`). `grep -rln "SessionMetricsStepScreen\|askMetricsFirst" app/src/test` giver 0 filer.
- **Kode / kaldsvej:** `PostSessionFlashScreen.kt:141-168` → `SessionMetricsStepScreen.kt:38-136` ("Save and continue" / "Skip", tilbage = Skip). Trinnet springes kun over, hvis passet allerede har målinger (`:142`).
- **Sikkerhed:** Påvist i kode. Det er `[SKØN]`, at de fleste springer over.
- **Observation / problem / konsekvens:** Den, der aldrig udfylder søvn/stress, betaler et ekstra tryk og en ekstra skærm hvert pas, lige før den belønning rapporten er. Samme indtastning kan nås fra rækken "Session metrics" på rapporten (`PostSessionFlashScreen.kt:449-452`), så trinnet dublerer en eksisterende vej.
- **Løsning:** Fjern trinnet og behold rækken på rapporten (eventuelt fremhævet, indtil den er udfyldt én gang), eller gør trinnet til en indstilling. Tilføj under alle omstændigheder en golden for `SessionMetricsStepScreen` i begge temaer.
- **Omfang:** S

### LOGIC-B202 · P2 · "Hold" forklarer aldrig hvorfor (bortset fra manglende RPE)
- **Goldens:** `post-session-next-direction-*`, `post-session-next-*` (Back Squat "Hold" / "Weight held").
- **Kode / kaldsvej:** `WorkoutSessionFinish.kt:276-281` → `ProgressionEngine.evaluateSession` (`ProgressionEngine.kt:87-120`) giver HOLD i fem tilfælde: ingen styrende sæt, manglende RPE, for få sæt (`enoughSets`), lavere vægt end ordineret (`underPrescribed`), eller reps nået men RPE over (eller omvendt). UI: `PostSessionFlashComponents.kt:124-146` viser kun "Weight held" eller "Held — RPE missing on the working set".
- **Sikkerhed:** Påvist.
- **Observation / problem / konsekvens:** Løfteren, der tog 120 × 5 @ 8,5 mod mål @ 8, ser "Hold · Weight held" og kan ikke se, at grænsen er +0,25 RPE (`ProgressionEngine.kt:68`), eller at det var et manglende sæt. Netop "magiske" domme uden forklaring er det, §4.3 spørger til.
- **Løsning:** Lad `evaluateSession` returnere en årsag (`HoldReason.RPE_OVER / REPS_SHORT / TOO_FEW_SETS / UNDER_PRESCRIBED / RPE_MISSING`) og vis den i rækkens anden linje, fx "Held — RPE 8.5 vs 8" eller "Held — 2 of 3 sets". Drop så "Weight held", der kun gentager "=" og "Hold" (se UX-B211).
- **Omfang:** M

### LOGIC-B203 · P2 · Dobbelt progression tæller nederlag og viser ordinal — goldens viser en tilstand appen ikke kan nå
- **Goldens:** `post-session-next-dp-regress-light/-dark` ("Reps short" uden ordinal, "Weight held").
- **Kode / kaldsvej:** `WorkoutSessionFinish.kt:259-263`: dobbelt progression får `newFailures = oldFailures + 1` ved REGRESS → `:329` `failureStreak = newFailures` (≥ 1) → `PostSessionFlashComponents.kt:435-439` viser altid "Reps short · 1st/2nd/…". Testens fixture sætter `failureStreak = 0` med kommentaren "DoubleProgression has no streak counter" (`PostSessionFlashScreenshotTest.kt:265-277`), hvilket produktionskoden modsiger. `calculateDoubleProgressionTarget` (`ProgressionEngine.kt:126-175`) bruger ikke tælleren, så vægten aldrig falder.
- **Sikkerhed:** Påvist i kode. Golden og test er `Testdata`.
- **Observation / problem / konsekvens:** I appen ser løfteren "⚠ Reps short · 3rd" + "Weight held" — en stigende advarsel uden konsekvens og uden råd om, hvad der skal ske. Testen beviser en regel, der ikke gælder.
- **Løsning:** Vælg én regel. Enten (a) dobbelt progression tæller ikke (`newFailures = 0`), og testen står ved magt; eller (b) tælleren bruges til noget (fx fald efter 3 kortfaldne pas), og kortet siger det. Ret fixture og golden, så de bruger `WorkoutSessionFinish`'s rigtige output.
- **Omfang:** S

### UX-B204 · P2 · "Records" er e1RM-deltaer, men skærmen siger "+3.9 kg"
- **Goldens:** `post-session-report-*`, `post-session-report-block-is-alltime-*`, `post-session-report-large-font-*`.
- **Kode / kaldsvej:** `AnalyticsCalculator.kt:107-111` (`estimate1RM(weight, reps, rpe)`) → `:117-145` deltaer → `PostSessionFlashComponents.kt:184-307`. Ingen af kortets tekster nævner e1RM, og testen sikrer, at den gamle titel "e1RM vs All-Time Best" er væk (`PostSessionFlashScreenshotTest.kt:216-221`).
- **Sikkerhed:** Påvist.
- **Observation / problem / konsekvens:** "New block PR · Lat Pulldown · +3.9 kg" læses som 3,9 kg mere på stangen. Det er et beregnet 1RM, der også flytter sig med RPE alene. Progress har også rep-PR'er (`ActualRepPrCalculator`), så to PR-begreber kan sige forskellige ting om samme pas.
- **Løsning:** Skriv metrikken én gang i kortets titel: "Records · e1RM", eller chippen "+3.9 kg e1RM". Når sættet også er en faktisk vægt-/rep-rekord, så sig det ("Heaviest 5 ever").
- **Omfang:** S

### UX-B205 · P2 · Et alle-tiders-PR vises som blot "New block PR"
- **Goldens:** `post-session-report-block-is-alltime`, `post-session-report-block-is-alltime-dark` (+27.1 kg, fixture `prsBroken = 1`).
- **Kode / kaldsvej:** `PostSessionFlashComponents.kt:195-196` `blockBestIsAllTimeBest`, `:199-203` mærkatet afhænger kun af `delta > 0 && isNonTestingPhase`, og `:247` skjuler alle-tiders-rækken, når de to er ens.
- **Sikkerhed:** Påvist.
- **Observation / problem / konsekvens:** Den største nyhed et pas kan have — ny rekord nogensinde — nedgraderes til en blokrekord, og den linje, der kunne sige det, skjules.
- **Løsning:** Når `blockBestIsAllTimeBest && delta > 0`: mærkatet "New all-time PR" (stærkere ikon), og "also a block PR" som sekundær tekst.
- **Omfang:** S

### UX-B206 · P2 · Blokskiftets dialog er jargon, og "Targets drop ×0.90 → ×0.55" kan læses som belastning
- **Goldens:** `log-post-session-advance-light/-dark`.
- **Kode / kaldsvej:** `ProgramBuilderAdvanceDialog.kt:52-75` (`advanceBody`). Ordet "block scheme" bruges, men UI'ets navn er "Block sync" (`ProgressionUtils.kt:60`). Opremsningen "HIT, straight sets, manual, custom and double progression" nævner fem presets, mens vælgeren viser fire (`PICKER_PRESETS`, `ProgressionUtils.kt:69-74`). Multiplikatoren gælder ugentlige muskelsætmål (`BlockType.kt:7`, `ProgressionEngine.kt:58-66`), ikke vægt.
- **Sikkerhed:** Påvist. Misforståelsen er `[SKØN]`.
- **Observation / problem / konsekvens:** Fem linjer brødtekst med to pile og tre tal i ét afsnit. "Targets drop ×0.55" lige efter et pas, hvor "targets" betød vægt × reps, kan skræmme løfteren til at tro, at vægtene halveres. "Planned exercises stay the same" står i samme sætning og modsiger det tilsyneladende.
- **Løsning:** Tre korte linjer: "Block sync lifts: top set RPE 9 → 8.5, no back-offs." / "Weekly set targets per muscle: −39 %." / "Other exercises keep their own plan." Brug "Block sync" konsekvent.
- **Omfang:** S

### UX-B207 · P2 · "Session 1 of 5 this week" tæller rotationer, og kortet nævner aldrig blok og uge
- **Goldens:** `post-session-report-*`, `post-session-report-first-session-*` ("Session 1 of 5 this week"), `log-today-empty-*` ("8-day rotation"), `log-editing-topbar-menu-*` ("Intensification · Wk 3").
- **Kode / kaldsvej:** `WorkoutSessionObservers.kt:~400-434` (`RotationCalculator.windowContaining`; `total = trainingDays`) → `PostSessionFlashScreen.kt:491`. Kortet "Periodization" (`:454-508`) viser hverken `blockType` eller `weekInBlock`. De står kun i dialogen.
- **Sikkerhed:** Påvist.
- **Observation / problem / konsekvens:** Tre ord for samme ting (week, rotation, Wk) på to skærme. Ved en 8-dages rotation passer "this week" ikke med kalenderen. Løfteren skal åbne dialogen for at se, hvor i blokken man står.
- **Løsning:** Kortets første linje: "Intensification · week 3 of 3". Anden linje: "Session 1 of 5 this rotation". Brug "rotation" eller "week" konsekvent i hele appen — ét ord.
- **Omfang:** S

### LOGIC-B204 · P2 · Sletning af et færdigt pas efterlader de mål, passet skrev til programmet
- **Goldens:** `log-editing-topbar-menu-*` (menupunktet "Delete workout"). Dialogen har ingen golden.
- **Kode / kaldsvej:** "Delete workout" → `IronLogScaffold.kt:228-247` → `WorkoutSessionWorkout.kt:195` `deleteWorkout` → `LoggingRepository.kt:579` `deleteWorkoutCascade` (kun pas, øvelser, sæt). Programmets mål blev skrevet ved afslutningen (`WorkoutSessionFinish.kt:340-351` → `completeWorkoutAndProgressTargets`) og røres ikke.
- **Sikkerhed:** Påvist i kode.
- **Observation / problem / konsekvens:** Sletter man et fejlagtigt eller dobbelt pas, står programmet stadig på +2,5 kg (eller −1 trin), som om passet fandt sted. Dialogen ("This will permanently delete all exercises and logged sets…") siger intet om det. "Next time · written to the program" (`PostSessionFlashComponents.kt:84`) gør det synligt, at programmet ændres — men ikke at det ikke rulles tilbage.
- **Løsning:** Gem de mål, der gjaldt før passet, på `PlannedExercise` (de findes allerede som `targetWeight`/`targetReps`), og skriv dem tilbage til slot ved sletning. Alternativt mindst én linje i dialogen: "Targets it wrote to the program stay — edit them in Program."
- **Omfang:** M

### LOGIC-B205 · P2 · Rettelser i et færdigt pas genberegner ikke næste mål — og der er ingen vej til at gøre det
- **Goldens:** `log-editing-topbar-menu-*`, `log-completed-readonly-*` ("Next: 102.5 kg × 8"). Dialogen "Edit finished session?" har ingen golden.
- **Kode / kaldsvej:** `IronLogScaffold.kt:213-226` (brødtekst: "…Next-session targets are not recalculated."), "Done editing" → `WorkoutSessionViewModel.kt:262-264` slår kun flaget fra. "Next:"-linjen kommer fra `ExerciseGridCard.kt:198-208` og ændres ikke.
- **Sikkerhed:** Påvist.
- **Observation / problem / konsekvens:** Det er ærligt sagt, men løfteren, der retter en tastefejl (10 reps → 5), har ingen knap til at rette følgen, og skal finde slotten i Program-builderen selv. Det går især ud over fejl, der først opdages bagefter.
- **Løsning:** Når "Done editing" trykkes, og sæt er ændret: tilbyd "Recalculate next targets" (kør `finishWorkout`'s progressionsdel med den gemte `consecutiveFailures` fra før passet, kun for ændrede øvelser).
- **Omfang:** M

### UX-B208 · P2 (Test) · Golden `log-leave-session` viser en dialog, appen ikke har
- **Goldens:** `log-leave-session-light/-dark` ("Leave this session?" / "Stay" / "Jump to today").
- **Kode / kaldsvej:** Dialogen er bygget i testen selv (`LogStatesScreenshotTest.kt:501-538`). `grep -rn "Leave this\|saved automatically\|\"Stay\"" app/src/main` giver 0 træf. I appen går "Jump to today" direkte: `WorkoutSessionScreen.kt:349-356` → `WorkoutCalendarScreen.kt:578` `requestScrollToToday()`.
- **Sikkerhed:** Påvist.
- **Observation / problem / konsekvens:** En golden, der dokumenterer et ikke-eksisterende flow, får reviewere til at tro, at der er en bekræftelse. Samme mønster findes i mindre grad i `post-session-finish-confirm` (`PostWorkoutSurveyScreenshotTest.kt:49-68` kopierer produktionsteksten i stedet for at kalde koden), hvilket kan glide fra hinanden.
- **Løsning:** Slet golden og test, eller render den rigtige vej. Flyt finish-dialogen ud i en navngiven composable, som både `WorkoutCalendarScreen.kt:510-529` og testen kalder.
- **Omfang:** S

### A11Y-B201 · P2 · Ved stor skrift afkortes øvelsesnavnet i "Next time", mens dommen beholder hele bredden
- **Goldens:** `post-session-next-large-font-light/-dark` ("Incline Dumbbell …", noten brydes over 5 linjer i en smal kolonne).
- **Kode / kaldsvej:** `PostSessionFlashComponents.kt:99-115` navn `weight(1f)`, `maxLines = 2` ved siden af `VerdictLine` med `softWrap = false` (`:422-428`). Testen accepterer afkortningen (`PostSessionFlashScreenshotTest.kt:478-498`).
- **Sikkerhed:** Påvist i golden (1,3× ved 360 dp).
- **Observation / problem / konsekvens:** Navnet er det, der identificerer rækken. Ved 1,3× (ikke engang maksimum) kan løfteren ikke se, hvilken incline-øvelse vægten falder på.
- **Løsning:** Lad navnet få hele bredden (maxLines 3) og flyt dommen ned på anden linje til venstre for vægten: "⚠ Reps short · 2nd   30 → 27.5 kg × 12". Noten går så på tredje linje i fuld bredde.
- **Omfang:** S

### UX-B209 · P2 · "Edit targets" i log-menuen åbner muskelvolumenmål, ikke øvelsesmål
- **Goldens:** `log-editing-topbar-menu-light/-dark`.
- **Kode / kaldsvej:** `IronLogScaffold.kt:517-529` "Edit targets" → `:313` `logViewModel.openTargetEditor()` → `WorkoutSessionViewModel.kt:458-460` `showTargetEditor` → `WorkoutCalendarScreen.kt:403-414` `MuscleTargetEditorSheet`.
- **Sikkerhed:** Påvist.
- **Observation / problem / konsekvens:** I et log-skærmbillede, hvor "target" overalt betyder vægt × reps @ RPE ("100 kg × 8 @ 8", "Next time"), og lige over "Edit sets", forventer løfteren at kunne rette næste gangs vægt. I stedet åbner ugentlige sæt pr. muskel.
- **Løsning:** Omdøb til "Weekly muscle targets" (eller "Volume targets"), og giv den Volume Cockpits ikon.
- **Omfang:** S

### UX-B210 · P3 · "Delete exercise?" lover "Your logged history is kept", men passets egne sæt forsvinder fra statistikken
- **Goldens:** `log-delete-exercise-light/-dark`.
- **Kode / kaldsvej:** `ExerciseGridCard.kt:210-219` → `WorkoutSessionExercises.kt:527-546` → `WorkoutDao.kt:138-139` `softDeleteExercise` (`isDeleted = 1`). `AnalyticsDao.kt` filtrerer `isDeleted = 0` (10 steder). Undo-snackbar findes (`:541`).
- **Sikkerhed:** Påvist.
- **Observation / problem / konsekvens:** "History" kan læses som "det, jeg loggede i dag". De 1–n sæt, der er logget i dag, forsvinder fra volumen og PR, når snackbaren er væk.
- **Løsning:** "Removes Bench Press and its 1 logged set from this workout. Earlier sessions are kept."
- **Omfang:** S

### DS-B201 · P3 · Pillen "Session N of M this week" er usynlig
- **Goldens:** `post-session-report-first-session`, `post-session-report-first-session-dark`, `post-session-report-block-is-alltime-*`.
- **Kode:** `PostSessionFlashScreen.kt:479-483` `Surface(color = surfaceVariant, shape = RoundedCornerShape(50))` inde i `IndustrialSectionCard` (`surfaceContainer`, `IndustrialSectionCard.kt:28`). `Theme.kt:107,119` og `:147,159`: begge #E6E9EE / #1C2026. DESIGN.md:209 siger selv, at de to er ens.
- **Sikkerhed:** Påvist (probe, §4): pille og kort giver samme pixelfarve.
- **Problem / løsning:** En container, ingen kan se, giver kun indrykning, så ikonet står 12 dp inde i forhold til kortets titel. Fjern `Surface` (almindelig række), eller brug `surfaceContainerHigh`, hvis pillen skal ses. `RoundedCornerShape(50)` bør desuden være `PillShape`.
- **Omfang:** S

### UI-B201 · P3 · Dobbelt skillelinje over spørgeskemaets Save-knap
- **Goldens:** `post-session-survey-empty-*`, `-selected-*`, `-save-failed-*` (to vandrette linjer med ca. 8 dp imellem).
- **Kode:** `IronLogBottomSheet.kt:131-140` footer med `.footerTopEdge()` + `PostWorkoutSurveySheet.kt:136-139` egen `HorizontalDivider`.
- **Sikkerhed:** Påvist i golden og kode.
- **Løsning:** Slet `HorizontalDivider` i `PostWorkoutSurveySheet.kt:136-140`.
- **Omfang:** S

### UX-B211 · P3 · Samme besked tre gange: "plan" ×3 og "=" + "Hold" + "Weight held"
- **Goldens:** alle `post-session-report-*` ("RPE vs plan · +0.1 on plan · 83% of sets on plan"), `post-session-next-direction-*` (Back Squat), `post-session-next-regress-*`.
- **Kode:** `PostSessionFlashScreen.kt:292-308`, `PostSessionFlashComponents.kt:104-146`, `:64-65` (fast tekst "Short two sessions in a row…" også ved streak 3+).
- **Sikkerhed:** Påvist.
- **Problem / løsning:** Støj på en skærm, der læses træt. Flisen: titel "RPE vs plan", værdi "+0.1", fodnote "83% of sets within ±0.25" (båndet er 0,25: `AnalyticsCalculator.kt:7`); drop enhedsordet "on plan". Next time: behold ikon + dom, drop "Weight held" (erstat med årsag fra LOGIC-B202). Faldnoten skrives ud fra tælleren ("Short 3 sessions in a row…").
- **Omfang:** S

### UX-B212 · P3 · Spørgeskemaets skalaer peger hver sin vej, og opsummeringen kalder "Effort" for "RPE"
- **Goldens:** `post-session-survey-*`, `post-session-report-*` (rækken "Session metrics").
- **Kode:** `PostWorkoutSurveySheet.kt:203-239` (Sleep 1 Poor → 5 Good; Stress 1 Low → 5 High; Effort 6 → 10). `PostSessionFlashComponents.kt:497-502` `"RPE ${…}"`.
- **Sikkerhed:** Påvist. Fejltryk er `[SKØN]`.
- **Problem / løsning:** Tre ens rækker med modsat betydning af "højt" øger risikoen for fejltryk med træt hjerne. Rapporten har allerede "RPE vs plan" for sæt; "RPE 10" for hele passet blander to begreber. Skriv "Effort 10" i opsummeringen; overvej "Life stress" med 1 = High … 5 = Low, så højt er godt overalt, eller sæt et lille ↑/↓ ved endeetiketterne.
- **Omfang:** S

### LOGIC-B206 · P3 · "Lower volume expected in …" vises ved ethvert fald og for øvelser, blokken ikke skalerer
- **Goldens:** `post-session-report-*`, `post-session-next-*` (−51 kg = −1 % udløser noten).
- **Kode:** `PostSessionFlashScreen.kt:395-416` (`volumeDeltaKg < 0.0`), `BlockType.kt:86-98` (`expectsLowerVolume`), `ProgressionEngine.kt:58-66` (eksplicitte presets skaleres ikke af multiplikatoren).
- **Sikkerhed:** Påvist.
- **Problem / løsning:** Noten bortforklarer også et reelt fald (afbrudt pas, sygdom) og lover et fald, som planen for Straight sets/Manual/Custom ikke laver. Vis den kun, når blokkens multiplikator faldt i forhold til sammenligningspassets uge, og |Δ| ≥ 5 %.
- **Omfang:** S

### UX-B213 · P3 · Kopiér historik: to tryk og intet indholdsoverblik
- **Goldens:** `copy-history-light`, `copy-history-expanded-dark`.
- **Kode:** `CopyHistoryBottomSheet.kt:150-246` (række = dato + dagtype; udvidet = "3 exercises · 47 min · 12,340 kg" + knap). `WorkoutSessionFinish.kt:73` henter kun 15 pas, og grænsen vises ikke.
- **Sikkerhed:** Påvist.
- **Problem / løsning:** For at vælge rigtigt skal løfteren vide, *hvilke* øvelser passet havde — antal, minutter og tonnage hjælper ikke. Vis de første 2–3 øvelsesnavne i den sammenfoldede række ("Bench · Row · Curl +2"). Ét tryk på rækken kopierer (overskrivning beskyttes allerede af "Replace workout?", `WorkoutCalendarScreen.kt:442-455`).
- **Omfang:** S

### A11Y-B202 · P3 · Semantik: udvidelig række uden tilstand, metrikrække der skjuler sine værdier, skalaer uden gruppe-etiket
- **Goldens:** `copy-history*`, `post-session-report-*`, `post-session-survey-*`.
- **Kode:** `CopyHistoryBottomSheet.kt:164-209` (`Surface(onClick)` uden `stateDescription` "Expanded/Collapsed"; chevron `contentDescription = null`). `PostSessionFlashComponents.kt:328-331` faste `contentDescription = "Session metrics, optional"` overdøver den gemte opsummering ("Sleep 5 · Stress 2 · …"). `PostWorkoutSurveySheet.kt:292-331` `selectableGroup()` uden etiket, så "1, radio button" læses uden "Sleep quality".
- **Sikkerhed:** Påvist i kode. TalkBack-oplevelsen er `[UMÅLT]`.
- **Løsning:** `stateDescription` på rækken; `contentDescription` bygges af `surveySummary(answers) ?: "optional"`; `Modifier.semantics { contentDescription = label }` på gruppen, eller `"$label $value"` pr. celle.
- **Omfang:** S

### DS-B202 · P3 · "Remove sets" bruger en Unicode-glyf som kolonneoverskrift; kortmenuen har en skillelinje mellem hvert punkt
- **Goldens:** `log-card-delete-menu-light/-dark` ("⊖" over checkkolonnen).
- **Kode:** `ExerciseGridCard.kt:596` `SetGridHeaderLabel(if (isDeleteMode) "⊖" else "")`. Menuen: `ExerciseGridCard.kt:448-498` `HorizontalDivider` efter hvert af fem punkter.
- **Sikkerhed:** Påvist.
- **Problem / løsning:** Glyffen følger ikke ikonfamilien (Lucide) og læses som "circled minus". Fjern overskriften — de røde knapper forklarer sig selv. Fem skillelinjer i en fem-punkts-menu er støj; behold kun én før det destruktive "Delete exercise".
- **Omfang:** S

### UX-B214 · P3 · Noter gemmes pr. pas, men pladsholderen beder om faste opsætningsnoter
- **Goldens:** `exercise-notes-*`, `log-notes-history-*`.
- **Kode:** Pladsholder "e.g. slow tempo, seat height 4, pause at bottom" (`ExerciseNotesSheet.kt:~201`). Gem → `WorkoutSessionWorkout.kt:58-66` (`PlannedExercise.notes`). Næste pas forudfyldes fra slotnoten (`LoggingRepository.kt:529`), ikke fra sidste note. "Copy to note" erstatter den aktuelle tekst (`ExerciseNotesSheet.kt:299-301`).
- **Sikkerhed:** Påvist.
- **Problem / løsning:** "Seat height 4" skrevet i dag er væk ved næste pas, medmindre man går til History → Copy. Tilføj "Keep for next time" (skriver til slot- eller øvelsesnoten), og lad "Copy to note" tilføje i stedet for at erstatte.
- **Omfang:** M

### DS-B203 · P3 · Notehistorikkens fliser findes i lyst tema, men ikke i mørkt; DESIGN.md henviser til en linje, der ikke findes
- **Goldens:** `log-notes-history-light` (grå fliser) mod `log-notes-history-dark` (ingen flade).
- **Kode:** `Theme.kt:322-323` `SheetContainer` = `surfaceContainer` i mørkt (samme som flisen), `surfaceContainerLowest` i lyst. DESIGN.md:265 henviser til `PostSessionFlashScreen.kt:701`; filen har 616 linjer.
- **Sikkerhed:** Påvist (golden og kode).
- **Løsning:** Brug `surfaceContainerHigh` til fliser på ark i mørkt tema, eller fjern fliserne i begge temaer og brug luft. Ret DESIGN.md:265 til `PostSessionFlashScreen.kt:565-575`.
- **Omfang:** S

### UX-B215 · P3 · Tilbage på rapporten er ikke håndteret
- **Goldens:** —
- **Kode:** `grep -rn "BackHandler" ui/screens/training/log nav` → kun `SessionMetricsStepScreen.kt:53`, `WorkoutCalendarScreen.kt:231` (numpad/udvidet) og `WorkoutSessionScreen.kt:108` (ikke-i-dag; ikke komponeret, mens rapporten vises).
- **Sikkerhed:** Påvist i kode. Adfærden (appen lægges i baggrunden, rapporten står der stadig ved genåbning) er `[UMÅLT]`.
- **Løsning:** `BackHandler { onDone() }` i `PostSessionFlashScreen`, så tilbage = Done.
- **Omfang:** S

### UX-B216 · P3 (Test) · Huller i golden-dækningen i afslutningsflowet
- **Kodegrene uden PNG:** `SessionMetricsStepScreen.kt` (hele skærmen); "Edit finished session?" (`IronLogScaffold.kt:213-226`); "Delete <workout>?" (`:228-247`); "Discard metrics?" (`PostWorkoutSurveySheet.kt:102-112`); undo-snackbaren "Now Peak week 1" (`PostSessionFlashScreen.kt:119-128`); "Advance week early"-dialogen (ikke sidste pas); "Discard this workout?" (`WorkoutCalendarScreen.kt:415-430`). Rapporten med kørende skal (UX-B202).
- **Sikkerhed:** Påvist (`grep -rln "Edit finished session\|Delete this workout\|Discard metrics" app/src/test` → kun ikke-screenshot-tests).
- **Løsning:** Tilføj én golden pr. gren i begge temaer. Golden for rapporten inde i `IronLogScaffold`.
- **Omfang:** S

---

## 3. Fundoversigt

| Prio | Antal | ID'er |
|---|---|---|
| P0 | 0 | — |
| P1 | 2 | LOGIC-B201, UX-B201 |
| P2 | 13 | UX-B202, UX-B203, LOGIC-B202, LOGIC-B203, UX-B204, UX-B205, UX-B206, UX-B207, LOGIC-B204, LOGIC-B205, UX-B208, A11Y-B201, UX-B209 |
| P3 | 13 | UX-B210, DS-B201, UI-B201, UX-B211, UX-B212, LOGIC-B206, UX-B213, A11Y-B202, DS-B202, UX-B214, DS-B203, UX-B215, UX-B216 |

---

## 4. Målinger

Værktøj: `C:/Users/thyge/AppData/Local/Programs/Python/Python314/python.exe .agents/skills/ui-measure/uimeasure.py …` og PIL med `-I`. Skala 2,75 px/dp (440 dpi). Tokenværdier fra `ui/theme/Theme.kt:85-160, 56-62`.

| Golden / token | Region | Kommando | Resultat |
|---|---|---|---|
| `onTertiaryContainer` på `surfaceContainer` lyst ("New block PR", chip) | tekst 11–12sp | `contrast "#0B5A3D" "#E6E9EE"` | 6.78:1 |
| samme, mørkt | | `contrast "#6EE7B7" "#1C2026"` | 10.73:1 |
| chiptekst på `tertiaryContainer` lyst / mørkt | "+3.9 kg" | `contrast "#0B5A3D" "#C9F2E0"` / `"#6EE7B7" "#0F3B2C"` | 6.78:1 / 8.19:1 |
| warning på kort, lyst ("Reps short") | bodySmall | `contrast "#8A5A00" "#E6E9EE"` | 4.87:1 |
| warning på kort, mørkt | | `contrast "#F5B83D" "#1C2026"` | 9.19:1 |
| warning på baggrund ("No backup yet") lyst / mørkt | footer | `contrast "#8A5A00" "#F9FAFB"` / `"#F5B83D" "#121418"` | 5.67:1 / 10.37:1 |
| `onSurfaceVariant` på kort lyst / mørkt (fodnoter, "written to the program") | bodySmall | `contrast "#555D6B" "#E6E9EE"` / `"#A3AAB5" "#1C2026"` | 5.45:1 / 6.99:1 |
| `onSurfaceVariant` på baggrund lyst / mørkt ("Copy from history", undertitel) | | `contrast "#555D6B" "#F9FAFB"` / `"#A3AAB5" "#121418"` | 6.35:1 / 7.88:1 |
| `TextBlue` (= `onPrimaryContainer`) på kort lyst / mørkt ("Periodization") | labelSmall | `contrast "#0B3A80" "#E6E9EE"` / `"#BFDCFF" "#1C2026"` | 8.93:1 / 11.60:1 |
| `post-session-report-first-session(.png/-dark)` | pille vs kort, x=800, y=1300/1340/1376 | `probe … 800 <y>` | #E6E9EE ×3 (lyst), #1C2026 ×3 (mørkt) → pillen er usynlig (DS-B201) |
| `post-session-report-light`, `-large-font-light` | footerens overkant (`outline` #6F7787) ved x=540 | PIL-scan y≥1800 | y=2015 af 2400 → 385 px = 140,0 dp |
| `nav-bottom-light` | bundnavigationens overkant ved x=5 | PIL-scan fra bunden | y=2179 → 80,0 dp |
| `post-session-report-light` | Periodization-kortets top | aflæst på golden | y≈1854 px (≈674 dp); knappen er under footeren (2015 px) |

Alle tekstpar ≥ 4,5:1 — der er ingen kontrastfejl i B2-fladerne. Deaktiveret "Log a set first" (`log-finish-blocked-*`) og deaktiveret "Save note"/"Save" er undtaget fra WCAG 1.4.3 og er ikke målt.

---

## 5. Input til samleren

**3 største styrker (B2):**
1. "Next time"-kortet: retning + dom + "100 → 102.5 kg × 5" pr. øvelse, med fast vægtkolonne og forklaring af faldet efter to kortfaldne pas — progressionen er synlig, ikke magisk.
2. Fejlbeskyttelse i afslutningsflowet: tomt pas afvises, ufærdige sæt bekræftes, en fejlet målingsgemning beholder svarene, blokskift har bekræftelse + undo, sletning af øvelse med sæt har dialog + undo.
3. Ens dialogsprog (`IronLogConfirmDialog` med ikon, titel som spørgsmål, verbum på knappen) og god kontrast overalt (laveste målte 4,87:1).

**3 mest kritiske svagheder:**
1. LOGIC-B201 — "Closest to best" viser den øvelse, der faldt mest.
2. UX-B201 + UX-B202 — uge-/blokskiftet ligger under folden på en skærm, hvor appens egne bjælker ligger oveni rapportens. Done springer det over.
3. LOGIC-B202/B203/B204/B205 — domme og mål, der skrives til programmet, mangler årsag, rulles ikke tilbage ved sletning og kan ikke genberegnes efter rettelse.

**Bevar:** "Next time"-kortet (med årsag tilføjet); bekræft-ved-datatab + undo-mønstret; survey-fejltilstanden; "N sets not logged"-dialogen; tom tilstand i kopiér historik.

**Fjern / sammenlæg:** helskærms-målingstrinnet (UX-B203; rækken på rapporten er nok); rapportens egen topbar med én menu (UX-B202); "Weight held"/"on plan"-gentagelser (UX-B211); den usynlige pille (DS-B201); "⊖"-overskriften og menuskillerne (DS-B202); "Leave this session?"-golden (UX-B208).

**Score 1–5 set fra B2:**

| # | Dimension | Score | Begrundelse |
|---|---|---|---|
| 1 | Visuel kvalitet & æstetik | 4 | Rolig, tonal rapport med klar heltekst og fliser; få containere ud over et usynligt pille-lag. |
| 2 | Typografisk hierarki & læsbarhed | 4 | Store tal i fliser og "Workout complete" fanger øjet; stor skrift afkorter navnet i "Next time" (A11Y-B201). |
| 3 | Farvesystem (mørk & lys) | 4 | Alle målte tekstpar ≥ 4,87:1 i begge temaer; to tonale lag falder sammen (DS-B201, DS-B203). |
| 4 | Komponent- & designsystem-konsistens | 4 | Én dialog-, ark- og footerkomponent; enkelte afvigelser (dobbelt linje, Unicode-glyf, `RoundedCornerShape(50)`). |
| 5 | Layout, alignment & pladsbudget | 2 | Rapporten deler skærmen med appens bjælker (~38 % chrome `[SKØN]`), og blokskiftet havner under folden. |
| 6 | Navigation & informationsarkitektur | 3 | Lineært flow, men et ekstra trin, to overløbsmenuer, ubehandlet tilbage og "Edit targets" der åbner noget andet. |
| 7 | Træningskontekst & "træt hjerne" | 3 | Next time er hurtigt aflæst; tre gentagelser pr. række og skalaer med modsat retning trækker ned. |
| 8 | Forretningslogisk gennemskuelighed | 2 | Forkert "Closest to best", "Hold" uden årsag, e1RM uden navn og mål der ikke rulles tilbage. |
| 9 | Tilgængelighed (WCAG & targets) | 4 | Kontrast og 48 dp-mål holder; semantikhuller i udvidelige rækker og metrikrækken; navneafkortning ved 1,3×. |
| 10 | Produktets samlede modenhed | 3 | Gennemarbejdet fejlbeskyttelse og testdækning af tekster, men domænelogikken bag rapporten har en reel fejl og flere tavse følger. |

---

## 6. Til samleren (uden for B2)

- Område A: rapportens footer (Done + backup-linje) og appens `BottomNavBar` stables, fordi `bottomNavVisible` (`IronLogScaffold.kt:409-420`) ikke kender post-session — også relevant for A's pladsbudget.
- Område B1: færdige sæt vises nedtonet (`onSurfaceVariant`, 18/500), mens ufærdige sæt står fedt i felter (`log-card-delete-menu-*`, `log-completed-readonly-*`) — det loggede ser deaktiveret ud.
- Område A: hviletimerens presets stopper ved 4:00 (`log-rest-timer-presets-*`); tunge basisløft hviler ofte 5 min.
- Område E: `log-backup-working-*` viser en spinner under kortene uden tekst om, hvilken handling der kører.
- Område C: dialogteksten for blokskift ligger i `program/create/ProgramBuilderAdvanceDialog.kt` og deles med Volume Cockpit (`VolumeCockpitScreen.kt:456` har en tilsvarende opremsning) — UX-B206 gælder begge steder.
- Tværgående: kortbaserede dialoger renderes kant til kant i Robolectric, når brødteksten er lang (`log-post-session-advance-*`, `log-delete-exercise-*`), men med margen når den er kort (`log-leave-session-*`). Sandsynligvis en Robolectric-artefakt `[UMÅLT]` — tjek på telefonen.
- Tværgående: `IronLogTextField` står med fokuskant (primary) i hviletilstand i `post-session-survey-empty-*` og `exercise-notes-*`. Hvis feltet får fokus automatisk, åbner tastaturet over arket `[UMÅLT]`.
- Testdata: fixtures kombinerer "RPE +0.1 on plan / 83%" med "Reps short · 2nd" og "Lower volume expected" ved −1 % — ufarligt, men det gør goldens dårlige som domæneeksempler.
