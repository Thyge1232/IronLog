# Implementation log — logging

Skrevet af `ui-builder`. Reviewer-ejede filer (handoff, review-evidence, screenshots, dumps) er
ikke rørt.

Handoff-fil for alle poster herunder: `docs/logging/handoffs/logging-handoff.md` (v1).
Build efter hver batch: `./gradlew testDebugUnitTest assembleDebug` — begge, hver gang.

---

## [2026-09-02] - Impeccable Audit Follow-up: P2 Accessibility (A-1, A-2, A-3)

- **Audit-kilde:** `docs/logging/impeccable-scan-2026-09-02.md`
- **Status:** `IMPLEMENTED`
- **Severity:** P2 (Minor / Accessibility)
- **Problem:**
  - `WorkoutSessionComponents.kt:429`: `RowTrailingIconButton` havde generisk `contentDescription = "More options"`, så TalkBack-brugere ikke kunne skelne hvilken øvelse menuen tilhørte.
  - `WorkoutSessionComponents.kt:534`: Sæt-tabel header-rækken (`SET`, `KG`, `REPS`, `RPE`, `✓`) manglede `heading()` semantik.
  - `WorkoutSessionScreen.kt:231`: Genordning af øvelser understøttede kun træk med finger via `longPressDraggableHandle()`, uden tilgængelige TalkBack-handlinger til at flytte øvelser op og ned.
- **Tilvalgt løsning:**
  - `WorkoutSessionComponents.kt`:
    - `contentDescription` på `RowTrailingIconButton` opdateret til `"More options for ${item.template?.name ?: "Exercise"}"`.
    - Sæt-tabel header-rækken tilføjet `Modifier.semantics { heading() }`.
    - `ExerciseGridCard` tilføjet `modifier: Modifier = Modifier`, som føres videre til dets rod-`Column`.
  - `WorkoutSessionScreen.kt`:
    - I `ReorderableItem` beregnes `exerciseIndex = exercises.indexOfFirst { it.clientId == item.clientId }`.
    - `ExerciseGridCard` modtager `Modifier.semantics` med `customActions`:
      - `if (exerciseIndex > 0)`: `CustomAccessibilityAction("Move ${item.template?.name ?: "exercise"} up") { exercises.add(exerciseIndex - 1, exercises.removeAt(exerciseIndex)); onReorder(exercises.toList()); true }`
      - `if (exerciseIndex != -1 && exerciseIndex < exercises.lastIndex)`: `CustomAccessibilityAction("Move ${item.template?.name ?: "exercise"} down") { exercises.add(exerciseIndex + 1, exercises.removeAt(exerciseIndex)); onReorder(exercises.toList()); true }`
- **Filer ændret:**
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionComponents.kt`
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionScreen.kt`
  - `app/src/test/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionSemanticsTest.kt` (ny test)
- **Verifikation:**
  - `WorkoutSessionSemanticsTest` PASS.
  - `./gradlew testDebugUnitTest --tests "*WorkoutSession*"` PASS.
  - `py tools/detect_antipatterns.py` PASS (100% clean).

---

## [2026-08-14] - Implementering: `logging` (#PR-01) — to fatigue-definitioner slettet

- **Handoff-fil:** INGEN. Fra `docs/product-review/2026-08-14-product-review.md`. Ejerens ord:
  *"slet hvis de ikke anvendes i appen."*
- **Status:** `IMPLEMENTED`
- **Severity:** Medium
- **Problem:** Appen havde **tre** implementeringer af de samme to tærskler, 3 % og 7 %. Kun én
  når frem til en skærm. `FormGapCalculator`s egen kommentar påstod at være SSOT — *"these were
  previously three separate literals... three chances for the screen to disagree with itself"* —
  mens to kopier stadig lå i død kode.
- **Tilvalgt løsning: slettet, ikke vist.** Fjernet i tre lag:
  - `AnalyticsCalculator.checkFatigue` + `FatigueStatus`, plus `ExerciseWithSets.fatigueStatus`
    og dens fem tildelingssteder.
  - `CalculateFatigueWarningUseCase` og `SuggestLoadUseCase` med deres tests (15 tests).
  - `WorkoutRepository.getPersonalRecordForExercise` / `getSessionCountForExerciseSince` /
    `getSessionMaxE1RM`, og i `WorkoutDao` de tre queries der dermed mistede deres sidste kalder —
    inkl. den **singulære** `getPersonalRecordForExercise`, hvis egen kommentar pegede på
    `Suggestloadusecase` som sin grund til at findes. Den **plurale**
    `getPersonalRecordsForExercises` er den levende og er urørt.
- **Hvorfor sletning frem for at koble den til UI'et:** `checkFatigue` målte dagens bedste sæt mod
  **all-time** bedste. Det er en PR-afstand, ikke fatigue. I en Accumulation-uge ligger topsættet
  naturligt mere end 7 % under rekorden, så feltet ville stå på `CRITICAL` permanent for ethvert
  løft der ikke testes den dag. At vise det ville sætte to modstridende fatigue-domme én skærm fra
  hinanden — regel 14, som dette repo allerede er brændt af tre gange.
- **Fravalgte alternativer:**
  - **Vise `fatigueStatus` på øvelsesrækken.** Det var rapportens FØRSTE anbefaling, og ejeren
    væltede den ved at spørge om Form Gap ikke allerede dækkede det. Den var ikke identisk, men
    indvendingen holdt: to definitioner er værre end ingen visning.
  - **Beholde use-casene med en KotlinDoc der forklarer hvorfor.** Det er undtagelsen `getActualPR`
    fik, og den blev givet fordi dens tests vogter mod en konkret regression. Her vogter testene
    intet — de tester kun at død kode virker.
  - **Kun slette use-casene og lade repository/DAO stå.** De koster ingenting at beholde, men to
    næsten enslydende PR-queries hvor kun den ene er rigtig er nøjagtig den fælde `WorkoutDao`s
    egen kommentar allerede beskriver.
- **Filer ændret:** `domain/AnalyticsCalculator.kt`, `data/repository/WorkoutRepository.kt`,
  `data/local/WorkoutDao.kt`, `ui/screens/training/log/WorkoutPageLoader.kt`,
  `ui/screens/training/log/WorkoutSessionViewModel.kt`, `docs/baseline.md`.
  **Slettet:** `domain/Calculatefatiguewarningusecase.kt`, `domain/Suggestloadusecase.kt`,
  `test/domain/CalculateFatigueWarningUseCaseTest.kt`, `test/domain/SuggestLoadUseCaseTest.kt`.
- **Verifikation:** `testDebugUnitTest` + `assembleDebug` PASS. **687 tests, 0 fejl** — tallet
  faldt fra 702 med vilje, og det er skrevet i `docs/baseline.md` som et fald, ikke som en fejl.
- **Resterende risiko:** vil du senere have et in-session-fatigue-signal, skal det bygges forfra —
  men det skulle det alligevel, for det skal afledes af `FormGapCalculator` frem for af en tredje
  formel. SQL'en for de tre queries ligger i git-historikken.
- **Opfølgning:** `FormGapCalculator`s SSOT-kommentar er nu sand for første gang. Ingen.

---

## [2026-08-12] - Implementering: `logging` (#L1)

- **Status:** `IMPLEMENTED` (visuelt uverificeret — se Opfølgning)
- **Severity:** High
- **Problem:** `Finish Workout` fandtes kun som `DropdownMenuItem` i top-bar-overflowet, målt med centrum i (389dp, 58dp) på en 393x873dp skærm, og delte menu med et rødt `Delete Workout` to rækker under.
- **Tilvalgt løsning:** Ny `FinishWorkoutBar` i `bottomBar`-kolonnen, mellem `RestTimerBar` og `NavigationBar`, vist på `logViewModel != null && scaffoldState.hasActiveWorkout`. `OutlinedButton` i fuld bredde, 48dp høj (`SecondaryActionHeight`), på `surfaceVariant` — samme flade `RestTimerBar` allerede bruger. Menupunktet i overflowet er bevaret.
- **Fravalgte alternativer:**
  - Knap nederst i øvelseslisten: skal scrolles frem, så "uden at åbne en menu" bliver "efter en swipe" på en session med seks øvelser. Ejeren fravalgte den.
  - Extended FAB: bedste tommelfinger-position, men en FAB er per konvention en fremhævet flade, og analytics-runden målte allerede én gang at en FAB blev skærmens tungeste element. Ejeren fravalgte den.
  - Fjerne menupunktet samtidig: en anden ændring der rider med på denne. Den kan tages, men skal tages for sig.
- **Ejerbeslutning:** placeringen blev valgt af ejeren, se `owner_decisions.md` (#L1-a). Farvevalget er teknisk, se (#L1-b).
- **Acceptkriterier adresseret:** AC-L1a, AC-L1b, AC-L1c.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt`
- **Verifikation:** `testDebugUnitTest` + `assembleDebug` OK. Kontrast målt på tokens: label `TextBlue` 7,93:1 lys / 8,39:1 mørk; kant `primary` 4,70:1 / 4,11:1 mod et 3:1-gulv for en ikke-tekst-grænse.
- **Evidens:** `docs/logging/screenshots/logging-list-top-foer.png` og `-topbar-menu-foer.png` som før-tilstand. Ingen efter-evidens.
- **Resterende risiko:** Baren koster ~48dp permanent højde under en aktiv session. `hasActiveWorkout` er sand for enhver planlagt, ikke-afsluttet dag — også en fremtidig — så baren vises også dér. Det er uændret adfærd fra menupunktet, men den er nu synlig frem for skjult, og det kan opleves som en ændring.
- **Opfølgning:** AC-L1a til AC-L1c kan kun lukkes på et screenshot af en session med mindst ét logget sæt. Det skal ejeren tage. `CANNOT VERIFY` indtil da.

---

## [2026-08-12] - Implementering: `logging` (#L2)

- **Status:** `IMPLEMENTED` (visuelt uverificeret)
- **Severity:** High
- **Problem:** Rulle-gradienten på muskelstriben faldt hen over den sidste chips tal. Målt 3,00:1 → 1,47:1 (lys) og 4,28:1 → 1,71:1 (mørk) hen over de yderste 30px.
- **Tilvalgt løsning:** `scrollAwareFadeEdges` har fået `fadeWidth: Dp? = null`, som vinder over `fadeFraction` når den er sat. `RotationVolumeBar` sætter 12dp. `null` bevarer den hidtidige adfærd for alle andre kaldsteder.
- **Rodårsag, som ikke stod i handoffen:** komponenten findes **to gange** — `ui/components/FadeEdges.kt` (default 0.14) og en screen-lokal kopi i `ProgramBuilderScreen.kt:200` (default 0.08). FadeEdges' egen kommentar siger den blev "promoveret hertil ... så builder + library deler én implementation"; den promovering blev aldrig gjort færdig. Log-skærmen importerede 0,08-kopien. Min første rettelse gik i den døde kopi og blev fanget af compileren, ikke af læsning.
- **Fravalgte alternativer:**
  - Snap-scroll, så en chip aldrig står halvt afklippet: det er den eneste løsning der opfylder AC-L2a bogstaveligt. Ejeren fravalgte den til denne runde, se `owner_decisions.md` (#L2-a).
  - Sænke `fadeFraction` på den delte komponent: ville flytte builderens og bibliotekets fade uden at nogen havde bedt om det.
  - Slette den screen-lokale kopi og flytte alle fire kaldsteder: den rigtige varige rettelse, men det er en anden skærms fil med tre andre kaldsteder, og filen var i brug af en anden agent samme dag. Se `owner_decisions.md` (#L2-b).
- **Acceptkriterier adresseret:** AC-L2b fuldt. **AC-L2a delvist** — en chip der er halvt scrollet ud vil stadig have svage glyffer i sine yderste 12dp.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/components/FadeEdges.kt`, `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarComponents.kt`
- **Verifikation:** `testDebugUnitTest` + `assembleDebug` OK. Geometrien er regnet, ikke fotograferet: "BCK 11/14" måler ca. 55dp i et item på mindst 72dp, så 12dp fade lander i de ~17dp tomme i højre side.
- **Evidens:** `docs/logging/screenshots/logging-list-top-foer.png` og `-moerk-foer.png`; kolonneprofilen i handoffens afsnit 6.
- **Resterende risiko:** 12dp er en beregning på ét items bredde ved fontScale 1.0. `minItemWidth` skalerer med `fontScale`, labelen også — forholdet burde holde, men det er ikke målt ved forstørret tekst.
- **Opfølgning:** kræver fire screenshots (to scroll-yderpositioner × to temaer), jf. `review-evidence.md`.

---

## [2026-08-12] - Implementering: `logging` (#L3)

- **Status:** `IMPLEMENTED`
- **Severity:** Medium
- **Problem:** De fire targets i en sætrække stødte op med 3px = 1,1dp. Det fjerde skriver sættet til databasen.
- **Tilvalgt løsning:** Nyt `CheckColumnGutter = 8.dp` erstatter `ColumnDividerWidth` i mellemrummet før check-kolonnen — **begge steder**, både i headeren og i værdirækken, fordi headeren spejler rækkens struktur og ellers ville stå forskudt.
- **Fravalgte alternativer:** Tage pladsen fra KG-kolonnen alene (som PLANen sagde). Det ville brække header/række-spejlingen, som `COL_WEIGHT_SET`-kommentaren udtrykkeligt beskriver som en del af specen. **Afvigelse fra den godkendte PLAN**, se `owner_decisions.md` (#L3-a).
- **Acceptkriterier adresseret:** AC-L3a, AC-L3b.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionComponents.kt`
- **Verifikation:** `testDebugUnitTest` + `assembleDebug` OK. Beregnet efter ændringen: KG 102,9dp, REPS 76,4dp, RPE 73,5dp, check 56dp — alle over 48dp. `SET` falder til 41,2dp og er en label, ikke et target.
- **Evidens:** bounds i `docs/logging/dumps/dump-oevelse-udvidet.xml` som før-tilstand.
- **Resterende risiko:** tallene er regnet ud fra vægtene, ikke aflæst på et nyt dump.
- **Opfølgning:** AC-L3a og AC-L3b lukkes på `dumps/dump-oevelse-udvidet-efter.xml`.

---

## [2026-08-12] - Implementering: `logging` (#L4)

- **Status:** `IMPLEMENTED`
- **Severity:** Medium
- **Problem:** Hviledags-markøren "—" var `onSurfaceVariant` @0,45 = 2,30:1 lys / 2,33:1 mørk ved 8sp.
- **Tilvalgt løsning:** Nyt tema-aware token `RestDayMarkerAlpha` i `Theme.kt` — 0,75 lys, 0,85 mørk.
- **Fravalgte alternativer:**
  - Hæve `IronLogLabelMicro` fra 8sp: forbudt af ejerens stående regel, og cellen har 3,3dp luft i alt.
  - Én alpha til begge temaer: `onSurfaceVariant` er mørkegrå i lyst og lysegrå i mørkt, så samme brøk flytter den modsat vej i forhold til sin egen flade. Ingen enkelt værdi klarer 4,5:1 begge steder.
- **Acceptkriterier adresseret:** AC-L4a, AC-L4b.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt`, `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/DateStrip.kt`
- **Verifikation:** `testDebugUnitTest` + `assembleDebug` OK. Målt efter ændringen: `#666E7A` på `#F3F4F6` = **4,68:1**; `#8A909A` på `#262626` = **4,71:1**.
- **Resterende risiko:** i mørkt tema er markøren nu næsten lige så stærk som dagtype-labelen ved siden af (4,71 mod 5,96). Rangordningen "ingenting her" under "der er en session her" er dermed næsten flad i mørkt. Det er handoffens Q3 og ejerens valg.

---

## [2026-08-12] - Implementering: `logging` (#L5)

- **Status:** `IMPLEMENTED`
- **Severity:** Medium
- **Problem:** `dayTypeLabel.take(5)` afkortede hårdt, og `overflow = Ellipsis` kunne aldrig udløses fordi strengen allerede var klippet til fem tegn — og fem tegn passer altid.
- **Tilvalgt løsning:** `take(5)` fjernet. `maxLines = 1` + `Ellipsis` gør nu arbejdet.
- **Fravalgte alternativer:** Beholde en grænse og gøre ellipsen synlig: to mekanismer hvor én er nok, og grænsen ville stadig være et gæt på cellebredden frem for en måling af den.
- **Acceptkriterier adresseret:** AC-L5a.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/DateStrip.kt`
- **Verifikation:** `testDebugUnitTest` + `assembleDebug` OK.
- **Resterende risiko:** Ingen dagtype i ejerens nuværende program er længere end fem tegn (UPPER, LOWER), så ændringen er inert i deres data. Den kan ikke ses uden et program med et længere dagnavn.
- **Opfølgning:** AC-L5a kan ikke lukkes på ejerens data. Kræver et fremkaldt tilfælde, ellers står ID'et `CANNOT VERIFY`.

---

## [2026-08-12] - Implementering: `logging` (#L7)

- **Status:** `IMPLEMENTED`
- **Severity:** Medium
- **Problem:** Delvist synlige datoceller målte 9,8dp brede og var fuldt klikbare. Et fejltryk skifter hele skærmens dato.
- **Tilvalgt løsning:** `DateStrip` beregner via `derivedStateOf` hvilke celler der viser mindre end 48dp inde i viewportet, og sender `enabled = false` til deres `Surface`. Cellen bliver stående visuelt — den er stadig hintet om at striben fortsætter — men har ingen clickable node.
- **Fravalgte alternativer:**
  - `rememberSnapFlingBehavior`: løser venstre kant og ikke højre, fordi viewportet ikke er et helt multiplum af cellebredden. Ville desuden slås med den `animateScrollToItem(index, -targetOffset)` der centrerer den valgte dag.
  - Læse `layoutInfo` direkte i `items { }`: rekomponerer hver synlig celle hver scroll-frame. `derivedStateOf` skifter kun når en celle krydser grænsen.
- **Acceptkriterier adresseret:** AC-L7a.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/DateStrip.kt`
- **Verifikation:** `testDebugUnitTest` + `assembleDebug` OK.
- **Resterende risiko:** grænsen er 48dp af en 72dp celle, altså to tredjedele. En celle der er 60% synlig kan ikke længere trykkes, hvilket er strengere end før. Det er hvad AC-L7a beder om, men det er en adfærdsændring en bruger kan mærke.
- **Opfølgning:** lukkes på `dumps/dump-list-top-efter.xml`.

---

## [2026-08-12] - Implementering: `logging` (#L8)

- **Status:** `IMPLEMENTED` (visuelt uverificeret)
- **Severity:** Low-Medium
- **Problem:** Numpadden fylder 371dp af 873dp, og cellen den skriver i står 232dp over dens overkant, uden gentagelse tæt på tasterne.
- **Tilvalgt løsning:** En 36dp echo-stribe øverst i `CustomNumpad`, vist når `echoLabel` er sat: feltets navn (`KG` / `REPS` / `RPE`) med samme ord som gitterets header, værdien som den tastes i `IronLogCellValue`, og højrestillet konteksten "Bench Press (Speed) · Set 2". `NumpadEchoHeight` er eksporteret, og `WorkoutSessionScreen` lægger den til sin reservation — samme kontrakt som `NumpadHeight` allerede havde.
- **Fravalgte alternativer:**
  - Kun felt og værdi, uden øvelse og sætnummer: ville opfylde AC-L8a men ikke handoffens specifikation, som udtrykkeligt siger "med øvelse og sætnummer".
  - Lægge striben i `NumpadOverlay` uden om `CustomNumpad`: ville efterlade `NumpadHeight`-kontrakten usand, som er præcis den fælde LX6-kommentaren beskriver.
- **Acceptkriterier adresseret:** AC-L8a.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/components/CustomNumpad.kt`, `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarScreen.kt`, `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionScreen.kt`
- **Verifikation:** `testDebugUnitTest` + `assembleDebug` OK.
- **Resterende risiko:** Striben tager 36dp fra listen mens numpadden er oppe. Sætnummeret er rækkens position i øvelsen, ikke dens database-id — hvis siden skifter mens numpadden er åben, falder konteksten tilbage til `null` frem for at vise et forkert tal.
- **Opfølgning:** kræver `logging-numpad-vaegt-efter-1.png` fra en rigtig session.

---

## [2026-08-12] - Implementering: `logging` (#L9)

- **Status:** `IMPLEMENTED`
- **Severity:** Low
- **Problem:** `Backup & Restore` var eneste app-handling i en menu der ellers kun handler om dagens session.
- **Tilvalgt løsning:** Punktet og dets divider fjernet fra top-bar-overflowet. Handlingen findes uændret i Settings under "Data", hvor den også bærer linjen om hvornår der sidst blev taget backup — som genvejen ikke gjorde.
- **Fravalgte alternativer:** Flytte punktet ned under en tydeligere adskillelse i samme menu: ville beholde blandingen af app- og session-handlinger, bare pænere.
- **Acceptkriterier adresseret:** AC-L9a.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt`
- **Verifikation:** `testDebugUnitTest` + `assembleDebug` OK. Destinationen er stadig nåelig: `SettingsScreen.kt:132`.
- **Resterende risiko:** En bruger der havde lært genvejen, skal nu to skærme længere væk. Backup er det eneste sted i appen hvor en ekstra klik-afstand har en reel pris — historikken gik tabt én gang og blev reddet af en manuel backup ni minutter før.

---

## [2026-08-12] - Implementering: `logging` (#L10)

- **Status:** `SKIPPED`
- **Severity:** Low
- **Problem:** Den valgte `LOG`-fane har ingen clickable node i semantik-træet; de fire andre har.
- **Hvorfor ikke implementeret:** Det er framework-adfærd, ikke appens. Verificeret ved at læse M3's egen kilde ud af Gradle-cachen: `NavigationBar.kt:246-253` sætter `Modifier.selectable(selected = selected, onClick = onClick, enabled = enabled, role = Role.Tab)` **ubetinget**, med `enabled` fra kaldstedet, og appen sætter aldrig `enabled`. Både appen og M3 leverer altså en click-handler for det valgte punkt; det er Compose' oversættelse af `Role.Tab` + `selected = true` til `AccessibilityNodeInfo` der udelader click-handlingen, fordi det at genvælge den fane man står på ikke gør noget.
- **Målt i `dumps/dump-list-top.xml`:** noden `[221,2050][420,2270]` er `focusable=true selected=true clickable=false`; de fire andre er `clickable=true selected=false`. En skærmlæser når altså noden og får at vide at den er valgt.
- **Fravalgte alternativer:** Håndrulle `semantics { onClick(...) }` oven på `selectable`: ville give TalkBack en handling der ikke gør noget, for at få et flag i et dump til at se rigtigt ud.
- **Acceptkriterier adresseret:** ingen. AC-L10a bør trækkes tilbage af revieweren.
- **Filer ændret:** ingen.

---

## [2026-08-12] - Implementering: `logging` (#L11)

- **Status:** `IMPLEMENTED`
- **Severity:** Low
- **Problem:** Vægt-, reps- og RPE-cellerne var `long-clickable=true` (9 noder målt), men `onLongPress` blev aldrig sendt fra noget kaldsted. Et langt tryk gav haptisk kvittering og gjorde intet.
- **Tilvalgt løsning:** Parameteren `onLongPress` og dens `rememberUpdatedState` er fjernet, og `combinedClickable` er erstattet af `clickable`. Det lange tryk når nu ned til den `pointerInput` under, der ejer træk-for-at-steppe-gestussen.
- **Fravalgte alternativer:**
  - `combinedClickable(onLongClick = null)`: ville virke, men efterlader en parameter der stadig kan sendes ved en fejl.
  - Give gestussen en handling: ville være en ny funktion, ikke en rettelse, og handoffen specificerer ingen.
- **Acceptkriterier adresseret:** AC-L11a.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionComponents.kt`
- **Verifikation:** `testDebugUnitTest` + `assembleDebug` OK.
- **Resterende risiko:** Hvis nogen havde opdaget det lange tryk og brugt det til at aktivere træk-gestussen hurtigere, ændrer timingen sig nu. Ingen kode afhang af det.

---

## [2026-08-12] - Ikke behandlet: `logging` (#L6)

- **Status:** `[LUKKET 2026-08-21 — præmissen modsiges af kilden; se efterprøvningen nederst]`
- **Severity:** Low
- **Problem:** Handoffen rapporterer at et tryk midt i øvelsesrækken ikke foldede den ud, men at chevronen gjorde.
- **Hvorfor blokeret:** Kræver enheden, og den var i brug af ejeren. Kilden siger entydigt at hele headeren skal folde ud — `IronLogRows.kt:265-279` lægger `combinedClickable` på en `Row` med `.fillMaxWidth()`, og `WorkoutSessionComponents.kt:363` sender `onClick = { onToggleExpand(!isExpanded) }`. Handoffen har selv nedgraderet ID'et til en verifikation og siger "ret ikke noget før dette er reproduceret". Der er ikke rettet noget.
- **Filer ændret:** ingen.
- **Opfølgning:** to dumps før og efter ét tryk midt i rækken, jf. `review-evidence.md`.

---

## [2026-08-13] - Implementering: `logging` (#Q1)

- **Status:** `IMPLEMENTED` (visuelt uverificeret)
- **Problem:** Skærmens største tekst er programnavnet, som er identisk hver dag. Dagtypen — det eneste der siger hvad man træner — fandtes kun i datostrimlen i 8sp, og strimlen er en af de to ting der forsvinder når et kort foldes ud.
- **Tilvalgt løsning:** `ScaffoldUiState` har fået `currentPageDayType`, slået op i `completedDayTypes` for den viste dato. Top-barens dato-linje viser den efter datoen: "TODAY · Thu, Aug 13 · LOWER 2 - HINGE".
- **Fravalgte alternativer:** Se `owner_decisions.md` (#Q1). Kort: ikke bytte titel og undertitel, og ikke hæve nogen skriftstørrelse.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionViewModel.kt`, `app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt`
- **Verifikation:** `testDebugUnitTest` + `assembleDebug` OK.
- **RETTET 2026-08-13 efter enhedstest — første forsøg gjorde ingenting.** Feltet blev slået op i `completedDayTypes`, hvis kilde er `getCompletedDayTypesInRange`, og den SQL ender i `AND isCompleted = 1`, fordi datostrimlen bruger den til at mærke dage man HAR gennemført. Dagens session er per definition ikke en af dem, så top-baren var tavs på præcis den dag ændringen var skrevet til. Risikoen stod i denne post fra starten — "på en dag uden dagtype falder feltet til null" — men jeg tjekkede ikke om det gjaldt i dag, og compileren kan ikke se den slags. Fanget på enheden, ikke i review.
- **Rettelsen:** `page?.workout?.dayType`. `PlannedWorkout.dayType` er udfyldt uanset om dagen er gennemført, og siden holder allerede rækken — så ingen ny query og ingen ny flow. Den ekstra `combine`-arm er fjernet igen.
- **Verificeret på enheden:** top-baren viser `TODAY · Thu, Aug 13 · UPPER 3 - SPEED`. På 14. aug, uden planlagt session, står der `Fri, Aug 14` uden dagtype — null-stien virker.
- **Bifund:** dagtypen i dag er `UPPER 3 - SPEED`, altså en TREDJE distinkt upper-dag ud over `UPPER 2 - VOLUME`. `take(5)` viste dem alle som "UPPER". L5's fund var større end først beskrevet.
- **Resterende risiko:** Linjen bliver længere. Ved font_scale > 1.0 eller på en smallere skærm kan den afkortes — stadig ikke målt.
- **Evidens:** `screenshots/logging-topbar-dagtype-efter-2.png`, `dumps/dump-topbar-dagtype-efter.xml`.

---

## [2026-08-13] - Implementering: `logging` (#Q2)

- **Status:** `IMPLEMENTED`
- **Problem:** "No workout planned" i dag mod "No session planned" på andre dage — to ord for samme ting, brugt til at signalere en forskel de ikke bar.
- **Tilvalgt løsning:** Begge siger nu "No workout planned". `isToday`-grenen bevares for undertekst og primær knap, hvor forskellen er reel.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarComponents.kt`
- **Verifikation:** `testDebugUnitTest` + `assembleDebug` OK.
- **Resterende risiko:** Ingen. Begge tilstande er fotograferet i `foer`-evidensen, så forskellen kan ses.

---

## [2026-08-13] - Behandlet uden kodeændring: `logging` (#Q3)

- **Status:** `SKIPPED — accepteret som den er`
- **Begrundelse og målinger:** se `owner_decisions.md` (#Q3). Markøren måler 4,53:1 mod dagtype-labelens 5,96:1 i mørkt; i lyst 4,83:1 mod 9,37:1.

---

## [2026-08-13] - Implementering på tværs af skærme (#X1)

- **Status:** `IMPLEMENTED`
- **Severity:** Medium (vedligehold)
- **Problem:** `scrollAwareFadeEdges` og `horizontalFadeEdges` fandtes i to eksemplarer med forskellige defaults (0,08 i `ProgramBuilderScreen.kt`, 0,14 i `ui/components/FadeEdges.kt`), og fem kaldsteder var fordelt mellem dem efter hvilken import nogen tilfældigvis havde skrevet. Det kostede denne runde ét fejlslagent build, fordi en rettelse blev skrevet i den kopi log-skærmen ikke brugte.
- **Tilvalgt løsning:** Den screen-lokale kopi er slettet. `QuickExercisePickerSheet` (to kaldsteder) og `CustomProgressionBottomSheet` (ét) importerer nu den delte og sender `fadeFraction = 0.08f` eksplicit.
- **Fravalgte alternativer:** Se `owner_decisions.md` (#X1). Kort: hverken at lade kaldstederne arve 0,14 eller at sænke den delte default, da begge ville ændre skærme ingen havde bedt om at ændre.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt`, `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/CustomProgressionBottomSheet.kt`, `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/QuickExercisePickerSheet.kt`
- **Verifikation:** `testDebugUnitTest` + `assembleDebug` OK. `ProgramBuilderScreen.kt` kaldte aldrig selv sine egne funktioner, så filen mistede ingen adfærd. To imports (`Brush`, `drawWithContent`) blev ubrugte og er fjernet.
- **Resterende risiko:** Ingen pixelændring er tilsigtet, men den er ikke fotograferet. Tre skærme berøres visuelt hvis en af de tre `0.08f` er skrevet forkert: øvelsesvælgeren i loggen, og progressions-arket i builderen.
- **Opfølgning:** hører til `program-builder`-skærmens evidens, ikke loggens. Nævnt her fordi ændringen udgik herfra.

---

## [2026-08-14] - Implementering: `logging` (#SWP-01, Del B — flytningen)

- **Handoff-fil:** `docs/exercise-library/handoffs/exercise-library-handoff-swap-path.md`
- **Status:** `IMPLEMENTED`
- **Severity:** High (PR-12 leverede intet før denne halvdel)
- **Problem:** swap-arket i loggen viser to øvelser man skal vælge imellem, uden at sige hvad man
  sidst løftede på nogen af dem. Tallet lå i databasen og blev hentet af en query ingen læste.
- **Tilvalgt løsning:**
  - `WorkoutSessionViewModel.loadExercisesForPicker` (`:2096`) og `filterExercisePicker` (`:2299`)
    henter nu `exerciseRepository.getAllExercisesWithPerformance()`.
    `exercisePickerResults` skifter type til
    `ImmutableMap<MuscleGroup, ImmutableList<ExerciseDao.ExerciseWithMeta>>` begge steder den
    deklareres (`:236` i `UiMetaSnapshot`, `:267` i `WorkoutSessionState`).
  - **Hvorfor skiftet er sikkert (AC5):** `getAllExercisesWithPerformance()` er `suspend` og ét-shot,
    hvor `allExercises` er en `Flow`. Begge kaldsteder tog i forvejen `.first()` på den flow, så de
    har aldrig observeret mere end første emission. Der mistes ingen reaktivitet.
  - `QuickExercisePickerSheet.exercises` skifter elementtype tilsvarende; udstyrsfilter og
    gruppering læser `it.exercise.…`. `ExercisePickerRow` får en `lastPerformanceLabel: String?` —
    færdig tekst, ikke en mode — rendret som en fjerde `labelSmall`-linje med sheetens egne farver.
- **Placeringen af `lastPerformanceLabel` (AC4), og begrundelsen handoffen bad om:** flyttet fra
  `ExerciseLibraryScreen.kt:986` til `ui/components/Formatters.kt:46`.
  - *Hører en DAO-type hjemme dér?* Filen importerer i forvejen `data.models.MuscleGroup`, så den
    krydser allerede laggrænsen. `ExerciseWithMeta` er en `@Embedded`-projektion — en read-model, ikke
    et Room-internt — og funktionen kalder to naboer i samme fil, `formatWeight` og
    `formatRecencyBucket`. At lade de tre bo hver sit sted er den drift regel 14 handler om.
  - *Fravalgt: lade den blive i biblioteket.* Det ville give log-skærmen en import fra en skærm den
    ikke har noget med at gøre — netop den afhængighed AC4 forbyder.
  - *Fravalgt: kopiere den ind i pickeren.* To definitioner af én tekst; handoffens fælde 3.
  - *Fravalgt: ændre signaturen til fire skalarer* for at undgå DAO-typen. Bredere ændring, og de
    seks eksisterende tests ville skulle skrives om — AC8 siger ret dem, svæk dem ikke.
  - `LastPerformanceLabelTest` er flyttet med til `ui/components/` (kun `package`-linjen ændret, alle
    seks assertions ordret uændrede) og ligger nu ved siden af `RecencyBucketTest`. Begge kører.
- **Ny dækning (AC8):** `QuickExercisePickerSheetTest` — to tests der rendrer den rigtige sheet
  gennem Robolectric: linjen findes i `isSwapMode = true`, findes ikke i `false`, og øvelsesnavnet
  findes i begge så den negative test ikke kan bestå tomt. `lastPerformedAt = null` med vilje, så
  teksten er `"Last: 100×5"` uden recency og assertionen ikke afhænger af kalenderen.
  `assertExists` frem for `assertIsDisplayed`: sheeten rendrer i sit eget dialog-vindue, som
  Robolectric ikke giver layout-bounds — også øvelsesnavnet læses som "ikke vist" dér. Målt, ikke
  antaget: første kørsel fejlede på præcis den assertion.
- **Rettede tests, ingen slettet:** `WorkoutSessionViewModelTest` — `stubPickerLibrary` stubber nu
  `coEvery { getAllExercisesWithPerformance() }` frem for `every { allExercises }`, og otte
  assertions er fulgt med typeskiftet (`it.name` → `it.exercise.name`) på `:333`, `:345`, `:348`,
  `:351`. Kravet er ikke sænket: samme øvelser, samme forventede navne, samme grupperinger.
  `exercises with no primary muscle are grouped under CORE` bruger nu samme helper som de øvrige i
  stedet for sin egen `every`-stub.
- **Acceptkriterier adresseret:** AC4 (modtagersiden), AC5, AC6, AC8, AC9.
- **Filer ændret:**
  - `app/src/main/java/com/example/mymenuapp/ui/components/Formatters.kt`
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/QuickExercisePickerSheet.kt`
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionViewModel.kt`
  - `app/src/test/java/com/example/mymenuapp/ui/components/LastPerformanceLabelTest.kt` (flyttet)
  - `app/src/test/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionViewModelTest.kt`
  - `app/src/test/java/com/example/mymenuapp/ui/screens/training/log/QuickExercisePickerSheetTest.kt` (ny)
- **Verifikation:** `./gradlew testDebugUnitTest` og `./gradlew assembleDebug` hver for sig, begge
  grønne. 51 XML-filer, **738** tests, `failures=0 errors=0 skipped=0`, talt ved at parse
  `testsuite`-attributterne i `app/build/test-results/testDebugUnitTest/`. `docs/baseline.md`
  opdateret. Telefonen er ikke rørt: ingen adb, ingen `installDebug`, ingen `connectedAndroidTest`.
- **Evidens:** ingen nye screenshots. Linjen er verificeret i en rendret sheet i unit-testen, ikke
  på enheden — den visuelle placering i rækken (fjerde linje, under brand) er ikke fotograferet.
- **Resterende risiko:**
  1. En række med udstyr + brand + linje er nu fire tekstlinjer høj i et ark med begrænset højde.
     Rækkens `heightIn(min = 56.dp)` er et minimum, ikke et loft, så den vokser — ikke målt på
     pixels. **Kandidat til REVIEW.**
  2. `getAllExercisesWithPerformance()` er et JOIN over hele øvelsestabellen frem for et simpelt
     `SELECT`. Kaldes hver gang arket åbnes og ved hver søgning. Ikke målt.
  3. `AC7` er efterprøvet, ikke rørt: `confirmSwapFromLibrary`, program-builderens batch-add,
     `variantOf`, logskærmens `"Last: …"` og programlistens fem recency-tekster er alle uændrede.
- **Opfølgning:** REVIEW på swap-arket med en øvelse der har både brand og historik.

---

## [2026-08-15] - Implementering: `logging` (#MB-01)

- **Handoff-fil:** ingen. Ejerbeslutning direkte fra ejeren 2026-08-15, logget i
  `docs/logging/owner_decisions.md` (#MB-01).
- **Status:** `VERIFIED`
- **Severity:** Medium (læsbarhed på et ark man bruger midt i en session)
- **Problem:** `ExercisePickerRow` kunne rende fire tekstlinjer høj — navn, udstyr, brand og
  SWP-01's `"Last: …"`. Det er den risiko SWP-01's egen post noterede som **Resterende risiko 1**.
- **Tilvalgt løsning:** `QuickExercisePickerSheet.kt:420-426` — udstyrs-`Text`'en gates på
  `equipment?.takeUnless { it == MACHINE && !brand.isNullOrBlank() }`. Er begge dele sande, står
  brandet alene. Alt andet er urørt: brand-`Text`'en, `lastPerformanceLabel`, farveroller,
  `heightIn(min = 56.dp)`.
- **Fravalgte alternativer:** se ejerbeslutningen — reglen for alle udstyrstyper, og at fjerne
  udstyrslinjen helt. Begge fravalgt der, ikke her.

### Hvad jeg rettede i udkastet

1. **De tre nye tests var alle røde, og de fejlede af samme grund.** Udstyrs-filterchippen over
   listen bygger sin label af samme `displayLabel()`, så ordet "Machine" står to steder i træet når
   øvelsen er en maskine. `onNodeWithText("Machine")` kræver **præcis én** node: den negative
   assertion fandt chippen, og de to positive fandt to noder og fejlede — også barbell-testen på
   "Barbell". Værst var `an unbranded machine still says Machine`: den ville have bestået på
   chippen alene, altså uden at rækken viste noget som helst.
   Rettet til at matche rækkens **merged** node på navn + linje:
   `onNode(hasText("Chest Press") and hasText("Machine"))`. Chippen bærer kun ét af de to ord og
   kan derfor ikke matche, i nogen af retningerne.
2. **Ny test: `a machine with a blank brand still says Machine`.** Gaten læser `isNullOrBlank`, ikke
   `!= null`. Uden testen kunne den ændres til `!= null` og en tom brand-kolonne ville så fjerne
   ordet uden at sætte noget i stedet — en række helt uden udstyrslinje. Den gren fandtes i koden og
   ikke i testene.
3. **Kommentaren skåret fra seks linjer til tre** (regel 26). Begrundelsen og fravalget er der
   stadig; argumentet er ikke gentaget.
4. **`equipmentLabel` → `shownEquipment`.** Variablen holder en `EquipmentType?`, ikke en label.

- **Efterprøvet og fundet i orden:** tom streng og whitespace er dækket af `isNullOrBlank`, og
  brand-`Text`'en bruger `isNotBlank()` — de to kan ikke komme i utakt. `ExercisePickerRow` er
  `private` og har ét kaldsted (`:349`); sheeten har ét kaldsted
  (`WorkoutCalendarScreen.kt:275`), så rækken rendres ikke uden for sheeten.
- **Acceptkriterier adresseret:** brandet erstatter ordet på brandet MACHINE; ubrandet MACHINE siger
  stadig "Machine"; alle andre udstyrstyper beholder begge linjer.
- **Filer ændret:**
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/QuickExercisePickerSheet.kt` (420-426)
  - `app/src/test/java/com/example/mymenuapp/ui/screens/training/log/QuickExercisePickerSheetTest.kt` (3, 33, 101-159)
  - `docs/baseline.md`
- **Verifikation:** `./gradlew cleanTestDebugUnitTest testDebugUnitTest` og `./gradlew assembleDebug`
  hver for sig, begge grønne. **738 → 742**, talt ved at parse `testsuite`-attributterne i
  `app/build/test-results/testDebugUnitTest/` — 51 XML-filer, `failures=0 errors=0 skipped=0` — ikke
  fra Gradles output. Telefonen er ikke rørt: ingen adb, ingen `installDebug`, ingen
  `connectedAndroidTest`.
- **Evidens:** ingen nye screenshots. Ændringen er verificeret i en rendret sheet under Robolectric,
  ikke på enheden; at rækken faktisk står tre linjer høj er **ikke målt i pixels**.

### KANDIDATFUND 1 — tre konventioner for udstyr og brand, ingen af dem forkert alene

Appen har nu tre måder at skrive den samme oplysning på. Ingen af dem er rørt i denne runde:

| Sted | Regel | Kode |
|---|---|---|
| Pickeren i loggen | brand **erstatter** udstyr, kun `MACHINE`; ellers begge linjer | `QuickExercisePickerSheet.kt:423-426` |
| Logskærmens række | brand **erstatter** udstyr, for **alle** typer (`?:`-fallback) | `WorkoutSessionComponents.kt:481-484` |
| Biblioteksrækken | udstyr **og** brand sammen: `"Machine · Hammer Strength"` | `ExerciseLibraryScreen.kt:832-841` |

Man kan altså se den samme maskine skrevet på tre måder på tre skærme i samme session. Det er ikke
en fejl i MB-01 — logskærmens regel er ældre, og bibliotekets række har plads fordi den ikke bærer
en fjerde linje — men det er en beslutning ejeren ikke har truffet i ét stykke. **Skal de samles,
er logskærmens regel den bredeste og bibliotekets den smalleste; MB-01 ligger imellem.** Ikke bygget
om, jf. opgavens ordlyd. Til ejerens stillingtagen.

### KANDIDATFUND 2 — brandet vises råt, og efter MB-01 er det den eneste linje

`ExerciseSeedData` seeder 53 øvelser med brand, og de er alle skrevet som konstanter:
`"MATRIX"` (23), `"TECHNOGYM"` (10), `"HAMMER_STRENGTH"` (10), `"PRECOR"` (8), `"WATSON"`,
`"CYBEX"`. `EditExerciseScreen.brandPresets` skriver derimod titelkasse: `"Hammer Strength"`,
`"Technogym"`, `"Matrix"`. Rækken printer strengen som den står (`:443`), så en seedet maskine
læser **`HAMMER_STRENGTH`** og en brugerredigeret læser **`Hammer Strength`**.

Det er ældre end MB-01 — brand-linjen har altid printet råt — men MB-01 gør linjen til den eneste
tilbage på netop de rækker, så understregningen og versalerne står nu alene der hvor "Machine" stod.
`MetaBadges.kt:27` gør det modsatte og versaliserer bevidst, så der er ikke ét husforhold at følge.
Ikke rettet: at bestemme hvad et brand hedder på skærmen er ejerens, ikke en teknisk oprydning.

- **Resterende risiko:** rækkehøjden er ikke målt på enheden; at fire linjer blev til tre er udledt
  af koden, ikke fotograferet. **Kandidat til REVIEW** — samme øvelse som SWP-01's opfølgning bad om
  (en øvelse med både brand og historik), nu med maskine og vægtstang side om side.
- **Opfølgning:** REVIEW på swap-arket. Kandidatfund 1 og 2 venter på ejeren.

---

## [2026-08-21] — Efterprøvning af `#L6`

Ikke en ny runde. `L6` stod som `BLOCKED` i ni dage med begrundelsen *"kræver enheden, og den var
i brug af ejeren"*. Posten havde selv læst kilden rigtigt i 2026-08-12 og nedgraderet ID'et til en
verifikation; den verifikation er nu lavet i koden frem for på enheden, fordi kilden er entydig.

**Påstanden:** et tryk midt i øvelsesrækken foldede den ikke ud, men chevronen gjorde.

**Søgningen, ikke konklusionen** — linjenumrene i den oprindelige post er flyttet siden, så de er
målt forfra:

- `IronLogRows.kt:258-273`: `combinedClickable` ligger på selve `Row`'en, som bærer
  `.fillMaxWidth()` på `:260`. Den er gated på `isClickable = onClick != null || onLongClick != null`
  (`:256`) og på intet andet — ingen bredde, ingen zone, intet barn.
- `WorkoutSessionComponents.kt:405`: `onClick = { onToggleExpand(!isExpanded) }` sendes ind, så
  `onClick != null` holder for øvelsesrækken.

**Der findes altså ingen kodesti hvor kun chevronen folder ud.** Hele rækkens bredde bærer
klikket, og ripplen er `bounded = true` over samme flade.

**Hvad denne efterprøvning IKKE beviser:** at et tryk på enheden opfører sig som koden siger. Et
`fil:linje` viser at koden findes, ikke at den når frem — et overliggende element der opsluger
gestussen ville ikke være synligt her. Men den oprindelige påstand var at *chevronen virkede og
resten ikke*, og den form for fejl kan kilden udelukke: chevronen har ingen egen `clickable`, så
det tryk der virkede, gik gennem præcis den samme `combinedClickable` som resten af rækken.

Skal den lukkes helt, er det ét tryk midt i rækken på enheden. Den er ikke længere en kandidat til
en runde.

---

## [2026-08-22] - Implementering: `logging` (#LOG-AUTOSCROLL) — auto-scroll ved numpad-aktivering

- **Handoff-fil:** INGEN. Opgave: Auto-scroll ved numpad-aktivering på Logging-skærmen.
- **Status:** `IMPLEMENTED`
- **Severity:** Medium
- **Problem:** Når numpad åbnes ved tap på en celle i en øvelse (særligt i sessioner med flere øvelser eller øvelser tæt på bunden), reserverer numpadden ~320dp i bunden af skærmen, hvilket kunne skjule den aktive celle/øvelse bag tastaturet eller kræve manuel scrolling.
- **Tilvalgt løsning:** Tilføjet `LaunchedEffect(activeInput?.exerciseId, activeInput?.setId)` i `WorkoutSessionScreen.kt`:
  - Finder `targetClientId` for den aktive øvelse og sikrer at kortet udfoldes (`expandedStates[targetClientId] = true`), mens øvrige kort foldes sammen jf. accordion-mønsteret.
  - Finder indekset for øvelsen via `snapshotFlow { exercises.indexOfFirst { it.exercise.id == input.exerciseId } }` og scroller animeret til øvelsen via `lazyListState.animateScrollToItem(index)`.
- **Fravalgte alternativer:**
  - *Key på hele `activeInput`:* Ville genudløse scrollanimationen ved hvert enkelt tastetryk (da `currentValue` opdateres for hvert siffer).
  - *Manuel scrolling fra brugeren:* Efterlader celler utilgængelige bag tastaturet uden brugerindgriben.
- **Ejerbeslutning:** Se `owner_decisions.md` (#LOG-AUTOSCROLL).
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionScreen.kt`
- **Verifikation:** `tools/detect_antipatterns.py` PASS, `WorkoutSessionPageTest` unit test.
- **Resterende risiko:** Ingen kendte.

---

## [2026-08-22] - Implementering: `logging` (#LOG-RPE-PRESERVE & #LOG-CELL-HIGHLIGHT)

- **Handoff-fil:** Grill-me beslutninger (Mulighed A).
- **Status:** `IMPLEMENTED`
- **Severity:** Medium
- **Tilvalgte løsninger:**
  1. **RPE Bevarelse ved NEXT / Done (#LOG-RPE-PRESERVE):** I `WorkoutSessionViewModel.kt` opdateret `commitActiveInput()` og `onNextInputRequested()` til at bruge `input.currentValue.toFloatOrNull() ?: currentSet.rpe` / `current.currentValue.toFloatOrNull() ?: currentSet.rpe`. Hvis bufferen er tom/urørt overskrives eksisterende RPE ikke med null.
  2. **Harmonisering af celle-highlight (#LOG-CELL-HIGHLIGHT):** I `SwipeAdjustCell` (`WorkoutSessionComponents.kt`) opdateret baggrund til at bruge `MaterialTheme.shapes.small` med `MaterialTheme.colorScheme.primary.copy(alpha = HighlightAlpha)` og 2dp bundindikator, matchende `GridCell` i Program Builder.
- **Filer ændret:**
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionViewModel.kt`
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionComponents.kt`
  - `app/src/test/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionPageTest.kt`
  - `docs/logging/owner_decisions.md`
  - `docs/logging/implementation_log.md`
- **Verifikation:** `WorkoutSessionPageTest` unit tests (grønne), `tools/detect_antipatterns.py` (grøn), `./gradlew testDebugUnitTest` & `./gradlew assembleDebug`.
- **Resterende risiko:** Ingen.

---

## [2026-08-29] - Implementering: `logging` (#P2-SEARCH-DEBOUNCE)

- **Handoff-fil:** `docs/logging/impeccable-scan-2026-08-29.md` [P2] "Picker-søgning re-henter hele
  øvelsesbiblioteket pr. tastetryk".
- **Status:** `IMPLEMENTED` (uverificeret — orkestratoren kører portene centralt)
- **Severity:** Minor (performance)
- **Problem:** Hver tast i "Search exercises..." kaldte `filterExercisePicker` →
  `getAllExercisesWithPerformance()` — et JOIN over hele øvelsestabellen — forfra, uden debounce og
  uden at afbryde den forrige forespørgsel.
- **Ærlig vurdering før ændring:** Søgningen er **ikke** et rent in-memory filter. Den re-henter
  kilden pr. tast, så "ikke nødvendig (in-memory filter)" gælder ikke — debounce er berettiget.
- **Tilvalgt løsning:** `WorkoutSessionViewModel.filterExercisePicker` debouncer 250ms på den
  **injicerede** `ioDispatcher` (regel 1 — ingen hardcoded `Dispatchers.*`) og holder et
  `pickerSearchJob: Job?`, som `cancel()`es før hver ny søgning. Kun den sidste søgning rammer
  DB'en, og en in-flight forespørgsel afbrydes når brugeren skriver videre.
- **Fravalgte alternativer:**
  - *Cache den ufiltrerede liste i VM* (scannets anden anbefaling). Fravalgt: bredere ændring
    (cache-livscyklus + invalidering ved øvelsesredigering), og debounce alene løser det målte
    symptom. Kan tages som eget ID.
  - *Debounce i sheeten (`QuickExercisePickerSheet`).* Fravalgt: debounce hører til den der ejer
    den dyre kilde (VM'en); sheeten forbliver en dum renderer.
- **Filer ændret:**
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionViewModel.kt`
  - `app/src/test/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionViewModelTest.kt`
- **Verifikation:** Ikke bygget (ingen Gradle i denne runde — orkestratoren kører portene).
  Tests opdateret: `settleSearch()` = `advanceTimeBy(250)` + `runCurrent()` på den delte
  test-scheduler efter hvert `filterExercisePicker`-kald i de seks picker-tests — bevidst
  `advanceTimeBy`, ikke `advanceUntilIdle` (regel 27: midnats-loopet). **Central testkørsel skal
  bekræfte** `WorkoutSessionViewModelTest` (seks picker-tests) + at intet andet rører
  `filterExercisePicker` (kalder: kun `WorkoutCalendarScreen.kt:280`).
- **Resterende risiko:** 250ms er konservativt; med et meget stort bibliotek kører ét JOIN pr.
  indtastnings-pause. `exercisePickerQuery` opdateres nu først efter debounce (sammen med
  resultaterne), så "No matches"-tomtilstanden viser den debouncede forespørgsel — konsistent, men
  med 250ms forsinkelse på selve tomtilstands-teksten. Tekstfeltet er upåvirket (det læser
  `localQuery`, ikke `searchQuery`).

---

## [2026-08-29] - Implementering: `logging` (#P3-SETACTIONPILL-KOMMENTAR)

- **Handoff-fil:** `docs/logging/impeccable-scan-2026-08-29.md` [P3] "Stale kommentar: SetActionPill
  påstår 36dp, koden giver 48dp".
- **Status:** `IMPLEMENTED`
- **Severity:** Low (dokumentationsdrift)
- **Problem:** Kommentaren over `SetActionPill` (`WorkoutSessionComponents.kt:1313-1317`) påstod
  "36dp, not the 48dp action height … still 36dp tall", mens koden sætter
  `defaultMinSize(minHeight = 48.dp)` (`:1339`).
- **Tilvalgt løsning:** Ren kommentarrettelse. Kommentaren siger nu at pillen har 48dp
  minimumshøjde (standard touch target), og den forældede "36dp frem for 48dp"-begrundelse er
  fjernet. Ingen adfærdsændring — `defaultMinSize(minHeight = 48.dp)` er urørt.
- **Filer ændret:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionComponents.kt`
- **Verifikation:** Kommentarrettelse; koden (`:1339`) er læst og matcher nu teksten. Ingen build
  nødvendig.

---

## [2026-08-29] - Behandlet uden kodeændring: `logging` (#P2-BACKHANDLER)

- **Handoff-fil:** `docs/logging/impeccable-scan-2026-08-29.md` [P2] "Ubetinget BackHandler på aktiv
  session hijacker system-Back".
- **Status:** `SKIPPED — beholdt som den er (ejerbeslutning)`
- **Beslutning:** `WorkoutSessionScreen.kt:91-93` ændres **ikke**.
- **Begrundelse:** Guarden er bevidst: Back på en aktiv session advarer ved uloggede sæt
  (`if (hasIncompleteSets) showJumpConfirm = true else onGoToToday()`). Det matcher appens egen
  regel om ikke at miste input ved Back — samme beskyttelse som numpad-Back committer pending input
  (`WorkoutCalendarScreen.kt:243-246`). Scannets indvending (at Back på en tom-i-dag-tilstand gør
  ingenting) er reel, men at afgrænse den ville ændre adfærden på et sted der bevidst vægter
  data-sikkerhed over "system Back always works".
- **Filer ændret:** ingen.

---

## [2026-08-29] - Behandlet uden kodeændring: `logging` (#P2-8SP)

- **Handoff-fil:** `docs/logging/impeccable-scan-2026-08-29.md` [P2] "8sp dag-type-label i
  datostriben er under læsbarhedsgulvet".
- **Status:** `SKIPPED — beholdt som bevidst undtagelse`
- **Begrundelse:** se `owner_decisions.md` (#P2-8SP). Kort: 8sp er dag-type-tier, ikke en
  akse-label; "12sp er minimum"-kommentaren gælder `IronLogAxisLabel`; ejerens stående regel er at
  beholde 8sp.
- **Filer ændret:** ingen.

---

## [2026-08-29] - Behandlet uden kodeændring: `logging` (#P3-DYNCOLOR)

- **Handoff-fil:** `docs/logging/impeccable-scan-2026-08-29.md` [P3] "Dynamic Color er implementeret
  men aldrig aktiveret".
- **Status:** `SKIPPED — bevidst fravalg, nu dokumenteret`
- **Begrundelse:** se `owner_decisions.md` (#P3-DYNCOLOR). Kort: statisk industrielt skema +
  `signalPalette` overlever ikke wallpaper-tinting; fravalget er brand- og signal-begrundet. Ingen
  kodeændring (scannets anbefaling var netop at *dokumentere*).
- **Filer ændret:** ingen.

---

## [2026-08-29] - Ikke behandlet: `logging` (#P3-REDUCE-MOTION)

- **Handoff-fil:** `docs/logging/impeccable-scan-2026-08-29.md` [P3] "Reduce Motion respekteres
  ikke".
- **Status:** `DEFERRED`
- **Problem:** `WorkoutCalendarScreen.kt:448-449` (`expandVertically()` + `fadeIn(tween(150))`) og
  `:724-725` (`slideInVertically`/`slideOutVertically` på numpad) ignorerer systemets
  "fjern animationer"; ingen `LocalMotionDurationScale`/`reduceMotion` i `main/`.
- **Hvorfor DEFERRED:** En korrekt løsning kræver at gate hver animation på
  `LocalMotionDurationScale` (eller `context.settings` animation scale) med crossfade/instant
  fallback — en bred ændring over flere komposabler i LOG-pakken, uden for denne rundes to
  navngivne kodeændringer. Ikke bygget; markeret til en selvstændig runde (`$impeccable animate`).
- **Filer ændret:** ingen.

---

## [2026-08-29] - Ikke behandlet: `logging` (#P3-NOTIF-DRAWABLES)

- **Handoff-fil:** `docs/logging/impeccable-scan-2026-08-29.md` [P3] "Notifikationen bruger
  platform-drawables, ikke Material-ikoner".
- **Status:** `DEFERRED`
- **Problem:** `WorkoutTimerService.kt:251,254-255` bruger `android.R.drawable.ic_menu_today`,
  `ic_input_add`, `ic_media_next` — det eneste sted i LOG-flowet uden for Material-symbolikken.
- **Hvorfor DEFERRED:** Off-screen og minor (ikon-drift i notifikationen). At skifte kræver egne
  Material-vektorer eller app-drawables i `WorkoutTimerService` — en ændring der rører
  `NotificationCompat.Builder` og skal verificeres på enheden (som ikke er i brug denne runde).
  Markeret som polish-følge (`$impeccable polish`).
- **Filer ændret:** ingen.


