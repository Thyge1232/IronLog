# UVILDIGT REVIEW — IRONLOG REDESIGN

**Metode:** 6 parallelle, read-only subagenter (skal/nav, Today, Program/volumen, Exercises/Progress/AI/backup, designsystem, domænelogik) + egen verifikation af alle P0/P1-påstande og stikprøver af P2. Kilder: 190 Roborazzi-goldens, `app/src/main/java/...`, `DESIGN.md`, `docs/arkitektur/PROJEKTKORT.md`. Kontrast og pixels er målt med `uimeasure.py`; ingen Gradle, tests eller app-kørsel. Stier er relative til `app/src/main/java/com/example/mymenuapp/` medmindre andet er nævnt.

---

## 1. Executive Summary

**Helhedsdom:** IronLog REDESIGN er en æstetisk og teknisk moden app med en sjældent god kerne — ét tryk logger et forudfyldt sæt, og skærmen er bygget til at blive læst på armlængde i et lyst gym. Men den er ikke færdig som produkt: den kan afslutte et pas uden sæt, tabe det tal man er ved at taste, og vise fire forskellige sandheder om volumen og PR. Det er ikke mere designpolish, der mangler. Det er en **datakontrakt**.

**De 5 største styrker**
1. **Ét-tryks logning.** Sæt-cirklen logger planens vægt/reps, starter hviletimeren og giver undo — `WorkoutSetRowComponents.kt:259-271`, `WorkoutSessionViewModel.kt:1986-2001`.
2. **Sammenhængende visuelt sprog.** Industriel typografi, `tnum` i alle 15 typografiske slots, rolig pallette og et mørkt tema, der er bedre end det lyse — `Theme.kt:174-281`.
3. **Ærlig post-session-rapport.** Den skelner "No sets recorded" fra "Workout complete", undertrykker deltaer uden baseline og forklarer en fastholdt progression — `PostSessionFlashScreen.kt:663-668`.
4. **Volume Cockpit taler ord, ikke kun farve.** "In band · On target", "Above band · +5 sets" og én beregningskilde — `VolumeCockpitPanels.kt`, `PlannedVolumeCalculator.kt`.
5. **Reel sikkerhed i backup og AI.** Read-back, pre-restore-kopi, transaktion, diff pr. handling og undo — `BackupRepository.kt:66-172`, `AiExportSections.kt:555-654`.

**De 5 mest kritiske svagheder**
1. **Et pas med 0 sæt kan afsluttes** og markeres som gennemført (LOGIC-001).
2. **Numpadten logger ikke.** "Done" lukker feltet, og et tryk på cirklen kaster det indtastede tal væk (UX-001, LOGIC-002).
3. **Definitionerne driver:** deload-uge = 0 volumen, PR har tre betydninger, uge-skift har to kodeveje, og cockpitets "actual" er på tværs af programmer (LOGIC-003/004/005/015).
4. **Today-skærmens pladsbudget er ubegrænset.** 11 seedede muskler kan spise hele skærmen; på 360×640 får øvelseslisten 0 dp (UX-003).
5. **Døde handlinger og løgnagtig copy:** tom dag = "hviledag", "Add (N)" gør intet, aktivt program kan "slettes", og "49/48" læses som completion (UX-002/004/007/010).

**Strategiske anbefalinger**
- **Indfør en datakontrakt** for `Completed`, `Hard set`, `Volume` og `PR`: én definition, ét filter, én label der navngiver vinduet og populationen.
- **Gør logning atomar og reversibel:** tastning er en transaktion, der er én primær "Log set", og enhver ændring kan fortrydes.
- **Behandl Today som et cockpit med fast budget:** cap krom, skjul det der ikke er dagens beslutning, og lad øvelseslisten eje skærmen.
- **Tilføj gates for 360 dp + fontScale 2,0**, og en regel om at en grøn golden skal vise en tilstand, appen faktisk kan nå.

---

## 2. Bevar / Fjern / Forensl

| Bevar | Fjern eller sammenlæg | Hvorfor |
|---|---|---|
| Sæt-cirklen og ét-tryks-logning | — | Appens stærkeste kort; rør ikke flowet |
| Post-session-rapportens ærlighed | Den faste "Periodization: session 1 of 5"-boks | Den gentager kalenderens kontekst uden at give en handling |
| Cockpitets statusord | "Block Status"-kortet | Duplikat af cyklus-headeren (uge, blok, RPE) |
| Undo-snackbarer på sæt og øvelse | Blokerende "Delete"-dialoger på øvelse/dag | Modsiger DESIGN regel 1: fortryd frem for bekræft |
| Backup-preview og pre-restore | "Week 1 target: 39 sets" og "+1 sets" | Tre tal uden fælles tidsbase; ét "Planned / target" og én delta |
| AI-diff og pr.-handling undo | "Prompt · long" og "All-time — same lift" | Labels uden enhed eller entydig betydning |
| Datostribens legende og stateDescription | 11-muskel-baren | Dagens 3-4 muskler er beslutningen; resten er target-editoren |
| `tnum` og den industrielle typografi | 12 døde tokens og 2 døde komponenter | Token-sheetet lover et system, produktet ikke har |

---

## 3. Evaluering af designsystemet

### 3.1 Farver og kontrast

| Par | Lys | Mørk | Krav | Vurdering |
|---|---:|---:|---:|---|
| onSurface / surface | 17,19 | 15,03 | 4,5 | ✓ |
| onSurfaceVariant / surface | 6,35 | 7,88 | 4,5 | ✓ |
| onSurfaceVariant / surfaceContainer | 5,45 | 6,99 | 4,5 | ✓ |
| Valgt chip-label (onSecondaryContainer) | 11,50 | 9,62 | 4,5 | ✓ |
| navigationBlue / surface | 6,86 | 9,17 | 4,5 | ✓ |
| Snackbar-action | 4,73 | 4,73 | 4,5 | ✓ |
| **Valgt dag** (secondaryContainer) | **1,30** | **1,50** | 3,0 | ✗ A11Y-001 |
| **Stepper-flade** (onSurfaceVariant @0,5) | **2,08** | **2,79** | 3,0 | ✗ A11Y-003 |
| **Dæmpet 12sp-label** (@0,7) | **2,98** | **4,15** | 4,5 | ✗ A11Y-006 |
| **Done-scallop** (tertiary @0,16) | **1,24** | **1,36** | 3,0 | ✗ A11Y-009 |

Kontrasten i grundpaletten er dokumenteret stærk. Problemet er **de valgte og dæmpede tilstande**: de er bygget på lave alfaer, og i lyst tema er de svagest. Den valgte dag er den vigtigste tilstand på Today, og den har ingen ikke-farvekanal ud over et vægttrin.

### 3.2 Typografi

- 15 slots giver kun **11 forskellige visuelle stilarter**: `titleMedium = bodyLarge` (16/24/500), `titleSmall = labelLarge` (14/20/650), `bodyMedium = bodySmall` (13/18/500), og `labelMedium ≈ labelSmall` (12/16/650, kun 0,04 em fra hinanden) — `Theme.kt:217-280`.
- **111 kaldesteder** bruger `Bold`/`ExtraBold` (97 + 14). Med familiens 500/650/800 betyder det, at næsten alt "fed" tekst renderer 800 — samme vægt som sætværdien og timeren. Vægthierarkiet findes derfor ikke i praksis (DS-002).
- Den loggede sætværdi er `titleLarge` 18/500 i `onSurfaceVariant`, mens den værdi man er ved at taste er `displayMedium` 24/800 i `onSurface` — appens vigtigste tal bliver mindst, når det er gemt (UI-001, `Theme.kt:217-222`, `WorkoutSetRowComponents.kt:515-527`).
- `tnum` overalt er en reel styrke; det gør kolonnerne rolige.

### 3.3 Komponenter

- **Syv opskrifter på "valgt"** (chip, sheet-chip, selectable row, datostribe, bundnav, tema-segment, sætcelle) med tre flader og tre kantbehandlinger — DS-004.
- **Fire header-systemer:** 18sp/56dp + subtitle + 2 ikoner (Today), 32sp/64dp + 1 ikon (Program/Progress/Exercises), 22sp/64dp + back (Settings) — DS-001.
- **Radier:** kort bruger 12, 16 og 20 dp; snackbaren bruger input-radien 8 dp — DS-005.
- **To ikonsprog:** 84 Material-brug mod 225 Lucide-brug; numpadens backspace er en Unicode-tekstglyf — DS-006.
- **12 døde tokens + 2 døde komponenter:** `activeCell`, `CardShapeWide` (findes ikke), `PureWhite`, `volumeRampColor`, `heatRampColor`, `CellHeight`, `DividerHairline`, `NeutralActionContainer`, `RestDayMarkerAlpha`, `DialogPadding`, `SheetFooterPadding`, `RowPaddingCompact`, `MetaBadges`, `IronLogSheetFilterChip` — DS-003.

### 3.4 DESIGN.md vs kode

| Påstand i DESIGN.md | Koden gør |
|---|---|
| Aktivt felt = `primary @10/16 %` + 2 dp kant | `activeCell` har 0 forbrugere; feltet er `surfaceContainerHighest` + 2 dp primary (`Theme.kt:84`, `WorkoutSetRowComponents.kt:507`) |
| `CardShapeWide` 24 dp | Findes ikke; kortet bruger `CardShape` 20 (`Theme.kt:317`) |
| Primærknap = 48 dp | `PrimaryActionHeight = 56.dp` (`Theme.kt:333`) |
| Valgt dag = flade + 16 dp checkmark | Flade alene, uden checkmark (`DateStrip.kt:105-126`) |
| Næste sæt = 3 dp accent + primary sætnummer | 6 dp prik + neutralt sætnummer (`WorkoutSetRowComponents.kt:74-94`) |
| Bars er flydende Haze | Bjælkerne er opaque `Surface` i en `Column`; de trækker layout (`IronLogScaffold.kt:384-425`) |
| `KpiTile`/`MetaBadge` er fælleskomponenter | `KpiTile` er private i Progress; `MetaBadges` har 0 kaldesteder |

---

## 4. Dybdegående gennemgang pr. område

### A. Global skal, navigation og pladsbudget

Skallen er logisk bygget: udvidet kort skjuler datostribe, muskelbar og bundnav, og topbaren overtager dato-konteksten (`IronLogScaffold.kt:142-147`). Fire faner er det rigtige antal, og bundnavens targets er 80 dp høje. Men skallen har fire forskellige headers (DS-001), bundnaven vises på Settings/Backup/AiExport uden en valgt fane (UX-005), og de faste bjælker er **ikke** flydende som DESIGN lover.

**Pladsbudget under aktiv træning** (målt/summeret):

| Element | Højde | Kilde | Samtidig? |
|---|---:|---|---|
| Statusbar-inset | 24 dp | `IronLogScaffold.kt:269` | altid |
| Topbar | 56 dp | `CompactIndustrialTopBar.kt:40` | altid |
| DateStrip | 98 dp | `DateStrip.kt:62,101` | nej ved udvidet kort |
| Muskelbar, 2 celler | 76 dp | `WorkoutCalendarComponents.kt:139-184` | ja |
| Muskelbar, 11 celler | ~364 dp | `WorkoutSessionViewModel.kt:588` + `MuscleGroupTargetSeed.kt:15-22` | ja |
| RestTimerBar | 56 dp | `ScaffoldBars.kt:73-107` | mens timer løber |
| FinishWorkoutBar | 68 dp | `ScaffoldBars.kt:51-68` | når passet er aktivt |
| Bundnav | 80 + 24 dp | `IronLogScaffold.kt:456` | ja |

På 393×873 giver det **383 dp** til øvelseslisten med to muskler, men **103 dp** med de 11 seedede. På 360×640 giver det 150 dp / **0 dp** (UX-003). Numpad-gaten måler kun topbar + finish og udelader hviletimeren og insets; dens grønne 640-test beviser derfor ikke den tilstand, brugeren logger i (LOGIC-023).

### B. Today — kalender, aktiv træning, sæt-editor, timere, post-session

Kerneflowet er stærkt: start en planlagt dag = 1 tryk, log et forudfyldt sæt = 1 tryk, og både sæt- og øvelsessletning har undo. Hviletimeren overlever baggrund via wall-clock-deadline, og finish stopper den korrekt med `ACTION_SKIP` (`WorkoutSessionViewModel.kt:2643-2647`, `WorkoutTimerService.kt:179-181`).

Men flowet har fire knæk:
- **Numpadten er en værdieditor, ikke et logværktøj.** Efter RPE går "Next" videre til næste sæts vægt uden at fuldføre noget; kun cirklen fuldfører (UX-001, `WorkoutSessionViewModel.kt:875-953`).
- **Åbent input er ikke en transaktion.** Et tryk på cirklen eller et andet felt kaster `_activeInput` væk; sættet gemmes med den gamle værdi (LOGIC-002).
- **Tomme dage lyver.** `wasPlanned = !isToday && !isFuture` betyder, at en planlagt træningsdag i dag og alle fremtidige dage viser "This is a rest day" (UX-002, `WorkoutCalendarComponents.kt:89-108`).
- **Post-session-arket er "optional" uden en skip-vej.** Kun Save eller Discard; Discard annullerer afslutningen og lader passet være aktivt (UX-022).

Datostriben er semantisk rig (`contentDescription`, `stateDescription`, `selected`), men den valgte dag måler 1,30:1/1,50:1 (A11Y-001), cellerne er 46,9 dp brede ved 360 dp (A11Y-004), og måned/dato findes ikke på skærmen (UX-006).

### C. Program — liste, builder, progression, Volume Cockpit

Programflowet har de bedste forklaringer i appen: progression-arket skelner "Follows the block" fra "Fixed scheme", periodiseringen viser Now/Next, og cockpit-infoen forklarer target = baseline × blok × rotation. Men:

- **Nye programmer autosaves som draft**, som listen filtrerer væk (`ProgramDao.kt:71`). "Save program" er tydelig, men forlader man builderen først, er arbejdet en orphan (LOGIC-010).
- **Falsk tom tilstand:** `isLoading` starter og forbliver `false`, så listen kan vise "No programs created" i en frame før Room emitter (LOGIC-011).
- **Aktivt program kan "slettes"** i menuen og fejler først efter bekræftelse (UX-007).
- **Dagfanerne er klippet allerede ved 1,0:** "Lower 1 — …" og "Upper 1 — …" (A11Y-002). Ved 1,3 klippes programtitlen og "Accumulation" til "ACC".
- **Progression og virkelighed kan divergere:** et RPE-tryk gør en Block sync-øvelse til Custom uden varsel (LOGIC-013), og preset-skift kan nulstille 3 sæt til 1 (UX-009).
- **Cockpittet begraver sin kerne:** to KPI-kort og en cyklus bruger ca. 75 % af en 360×640-skærm, før første muskelrække (UI-003). "49/48" og "+1 sets" er ikke til at aflæse (UX-010), target-editoren ændrer baseline men lover target (UX-011), og over-target-segmentet males i warning-farve (DS-008).
- **Deload-ugen er usynlig:** RPE 6,5 ligger under hard-set-gulvet, så både planlagt og faktisk volumen bliver 0 (LOGIC-003).

### D. Exercises — bibliotek, filtrering, opret/redigér

Biblioteket er funktionelt og har fire ærlige tilstande (skeleton, load-fejl, ingen match, first run). Søgning og chips er altid synlige. Men:

- **Long-press i browse-mode starter multi-select**, og "Add (N)" gør intet, fordi ruten ikke er i selection mode (LOGIC-008). Det er en synlig primær handling, der ikke virker.
- **Grupperækkefølgen er alfabetisk efter musklens første øvelse**, ikke anatomisk; goldenen viser fixturets rækkefølge (UX-014).
- **Søgning matcher ikke muskler**, og listen beholder scroll-positionen efter et filterskift (UX-015).
- **Brand ryddes stille**, når man trykker på den allerede valgte equipment-chip (LOGIC-024).
- **Ingen kvittering efter gem:** `savedExerciseName` sendes men læses aldrig (UX-016).

### E. Progress, AI Coach, Settings & Backup

Progress er den skærm, der ligner mest et dashboard og giver færrest beslutninger. Den beregner blokdom, relativ styrke og PR-gain — og viser ingen af dem (UX-020). Samtidig:

- **PR har tre definitioner** (LOGIC-004), og "change over 12 weeks" er første→sidste loggede dag i vinduet, ikke ændringen siden periodens start (UX-017).
- **En pinned key lift forsvinder**, hvis den ikke har 1–12-reps-sæt i perioden (UX-018).
- **En læsefejl bliver til "No progress yet"** med en CTA om at logge (UX-019).
- **AI-eksportens Copy-knap omgår privacy-gaten** (LOGIC-007), og i genereringsvinduet kopierer den den forrige periodes prompt (UX-021).
- **AI'ens scope er usynligt:** en `ADJUST_TARGET` uden `day` ændrer alle åbne sessioner og alle aktive program-slots, mens diffen viser én ændring (UX-004).
- **Backup/restore er teknisk solid**, men alderen har to definitioner, CRITICAL og OVERDUE bruger samme ord, og restore-dialogen kan ikke navngive filen (LOGIC-020). Samme "No backup" er rød i post-session og amber i Backup (UI-005).

---

## 5. Træningsergonomi ("træt hjerne") & tilgængelighed

### 5.1 Kliktælling i kerneflowet

| Handling | Klik | Kilde |
|---|---:|---|
| Start dagens plan | 1 (3+ uden program) | `WorkoutCalendarComponents.kt:103-109` |
| Log forudfyldt sæt | **1** | `WorkoutSetRowComponents.kt:259-271` |
| Ret vægt og log | 4+n | `WorkoutCalendarScreen.kt:746-750` |
| Log udelukkende via numpad | **0 sæt logget** | `WorkoutSessionViewModel.kt:875-953` |
| Tilføj sæt | 2 | `ExerciseGridCard.kt:222-229` |
| Slet sæt | 4 (+1 undo) | `ExerciseGridCard.kt:397-409` |
| Tilføj øvelse | 3 | `WorkoutSessionScreen.kt:326-332` |
| Skift uge/dato | 0 synlige kontroller | `DateStrip.kt:82-86` |
| Afslut pas | 2 | `IronLogScaffold.kt:160` |
| Næste uge/blok | 2 | `PostSessionFlashScreen.kt:487-508` |

**Ét-tryks-logning er appens bedste ergonomiske beslutning.** Numpadten er til gengæld den største friktion: den fylder 338 dp, men kan ikke udføre den ene handling, der betyder noget.

### 5.2 Touch targets

| Element | Mål | Vurdering |
|---|---:|---|
| Primær handling | 56 dp | ✓ |
| Bundnav-item | 80×90 dp | ✓ |
| Sæt-række | 56 dp | ✓ |
| Chip (visuel) | 38 dp | ✓ via M3's 48 dp hit-target |
| Datocelle ved 360 dp | **46,9 dp** | ✗ A11Y-004 |
| Datocelle ved 393 dp | 51,4 dp | ✓ |

### 5.3 Large font

Alle 20 `*-large-font-*`-goldens kører **fontScale ≈ 1,3**, ikke 2,0 (A11Y-008). Allerede ved 1,3 klippes:

- "Lower 1 — …" / "Upper 1 — …" i builderens dagfaner (ved 1,0!),
- "Bodywe…" i Progress' KPI,
- "Used when an exercise has no…" i Settings,
- "Import AI" i AI-studio,
- "Upper/Lower Bench Specializ…" i programlisten.

Samtidig skrumper `TextAutoSize` labels ned til 8/11/14 sp i stedet for at ombryde (A11Y-007). Det er den modsatte adfærd af 200 %-kravet.

### 5.4 Fejlbeskyttelse

| Handling | Beskyttelse i dag | Vurdering |
|---|---|---|
| Slet sæt | Undo-snackbar | ✓ |
| Slet øvelse fra pas | Undo-snackbar | ✓ |
| Slet øvelse fra bibliotek | Blokerende confirm, soft delete | ✗ mod DESIGN regel 1 (DS-007) |
| Slet programdag | Ingen undo; sidste dag gemmes ikke | ✗ LOGIC-014 |
| Overskriv vejning | Ingen bekræftelse, default 80,0 | ✗ LOGIC-006 |
| Restore | Dobbeltbekræftelse + pre-restore | ✓ men filen navngives ikke (LOGIC-020) |
| AI-import | Diff + pr.-handling undo | ✓ men scope usynligt (UX-004) |

---

## 6. Samlet prioriteret problemregister

> Alle stier er under `app/src/main/java/com/example/mymenuapp/`; teststier under `app/src/test/java/com/example/mymenuapp/`. Goldens er `app/src/test/screenshots/<navn>.png` uden extension. `[SKØN]` = beregnet/sandsynligt, ikke målt; `[UMÅLT]` = kræver fysisk telefon.

### 6.1 P0 — kritisk

| ID | Prio | Kategori | Goldens | Fil:linje | Problem | Anbefaling | Omfang |
|---|---|---|---|---|---|---|---|
| **LOGIC-001** | P0 | Logik | `post-session-report-no-sets`, `k1-datestrip-light` | `WorkoutSessionViewModel.kt:2629-2641, 2674-2682`; `IronLogScaffold.kt:160`; `ScaffoldBars.kt:51-68` | Finish-knappen er synlig fra sessionens start. `finishWorkout` kalder `completeWorkoutAndProgressTargets` og skriver `DayLabel(isCompleted=true)` uden at tjekke antal gennemførte sæt. Et pas med 0 sæt får grønt ✓, tæller som session og rykker rotationen. | Kræv ≥1 gennemført sæt, eller send 0-sæt-afslutning til "Discard session" uden at markere dag/rotation. Skriv aldrig `isCompleted=true` ved 0 sæt; vis bekræftelse netop der. | Domæne |

### 6.2 P1 — høj

| ID | Prio | Kategori | Goldens | Fil:linje | Problem | Anbefaling | Omfang |
|---|---|---|---|---|---|---|---|
| **LOGIC-002** | P1 | Logik | `workout-session-editing-light`, `numpad-light` | `WorkoutSessionViewModel.kt:1918-1944, 803-834, 974-987`; `CustomNumpad.kt:194-199` | `toggleSetCompleted` læser aldrig `_activeInput`; kun `commitActiveInput`/`onNextInputRequested` skriver. Et tryk på cirklen eller et andet felt kaster det indtastede tal væk, mens padden stadig viser det. Sættet gemmes med gammel vægt. | Commit aktivt felt før toggle og før feltskift, eller deaktivér cirklen mens padden er åben. | Lokal |
| **UX-001** | P1 | UX | `numpad-light`, `numpad-fit-640-light`, `post-session-survey-incomplete-light` | `WorkoutSessionViewModel.kt:875-953`; `CustomNumpad.kt:194-200`; `WorkoutSetRowComponents.kt:259-271` | "Done" betyder "luk feltet"; efter RPE fører "Next" videre til næste sæts vægt uden at fuldføre. Man kan taste hele passet og ende med 0 loggede sæt. Padden er 338 dp høj og kan ikke udføre den ene handling, der betyder noget. | Gør "Log set" til primær tast efter RPE; lad Done committe og fuldføre; degradér Next til navigation. Tilføj golden for RPE-tilstanden. | Lokal + DS |
| **UX-002** | P1 | UX | `workout-calendar-empty-past-light`, `workout-calendar-empty-future-light` (begge Testdata) | `WorkoutCalendarComponents.kt:89-108`; `WorkoutCalendarScreen.kt:662-691` | `wasPlanned = !isToday && !isFuture`: en planlagt træningsdag i dag og alle fremtidige dage viser "This is a rest day". `FUTURE_EMPTY` sender `plannedDayType = null`, og fortidens CTA bruger `nextDayTemplateId`, ikke den sprangte dags skabelon. | Udled planen af program + dato, ikke af eksisterende workouts. Vis "Planned", "Missed" og "Rest" som tre tilstande; brug dagens egen skabelon i CTA'en. | Domæne + UX |
| **LOGIC-003** | P1 | Logik | `volume-cockpit-light`, `post-session-report-light` | `BlockType.kt:71-73`; `HardSetConstants.kt:8`; `PlannedVolumeCalculator.kt:123-126` | Deload-ugen har `baseRpe = 6.5`, men hard-set-gulvet er 7,0. `topCounts` bliver false → planlagt 0; faktisk volumen bliver også 0. Cockpittet viser "0/4 · Under band" i en uge, hvor programmet beder om arbejde. Deload-e1RM kan samtidig slå en PR. | Sæt deload-RPE til ≥7,0, eller indfør en eksplicit deload-volumenregel. Gate PR-flaget på reps som `PrCalculator` gør. | Domæne |
| **LOGIC-004** | P1 | Logik | `progress-screen-light`, `post-session-report-light` | `WorkoutDao.kt:578-594`; `ActualRepPrCalculator.kt:9`; `PrCalculator.kt:107-143` | PR har tre definitioner: `MAX(estimated1RM)` uden rep-loft (WorkoutDao), 1–12 reps (ActualRepPr), og e1RM-hændelse ≤12 (PrCalculator). Ét 15-reps-sæt kan permanent hæve PR-baren, så en ægte 130×1 ikke tæller. RPE-retning opdaterer e1RM retroaktivt. | Én PR-eligibility (rep-loft) brugt af alle tre; mærk kortet "heaviest set at lowest reps" i stedet for bare "PR". | Domæne |
| **LOGIC-005** | P1 | Logik | `post-session-next-light`, `program-builder-light` | `WorkoutSessionViewModel.kt:1082-1101`; `ProgramBuilderViewModel.kt:609-657`; `WorkoutPageBuilders.kt:207-209` | Uge-skift har to kodeveje: post-session "Advance" opdaterer kun programrækken; builderens `applyPeriodization` genskriver slot-JSON. Næste pas præfyldes fra den gamle uge, mens planlinjen og cockpittet læser den nye. RPE og antal sæt kan derfor stå forskelligt på samme kort. `[SKØN]` for det præcise afvigelsesbeløb. | Lad begge veje kalde én fælles `PeriodizationApplier`, eller lad cockpit/AI læse `adjustStrategyForBlock` i stedet for rå JSON. | Domæne |
| **LOGIC-006** | P1 | Logik | `progress-bodyweight-sheet-light`, `progress-bodyweight-empty-light` | `LogBodyweightSheet.kt:56,70`; `AnalyticsRepository.kt:216-231` | Sheetet starter altid på 80,0 kg, også når den valgte dag allerede har en vejning. `logBodyweight` overskriver dagens `bodyweightKg` uden bekræftelse. Datoen kan flyttes ubegrænset frem. | Start tom eller med "same as last"-chip; forudfyld den valgte dags vægt; vis "overwrites 82.4 kg"; klamp fremtiden. | Lokal + domæne |
| **LOGIC-007** | P1 | Logik | `ai-coach-studio-export-light`, `full-prompt-light` | `AiExportScreen.kt:325-329, 207-209, 245-254`; `AiExportViewModel.kt:144-150` | "Copy prompt" og "View full prompt → Copy" kalder `copyPromptToClipboard` direkte. Privacy-gaten dækker kun "Open in ChatGPT/Gemini" og CSV. Træningsdata forlader appen via den primære CTA uden samtykke. | Send begge copy-veje gennem `guardPrivacy`, og formulér dialogen pr. destination. | Lokal |
| **LOGIC-008** | P1 | Logik | `exercise-library-light` | `ExerciseLibraryList.kt:104-108`; `ExerciseLibraryScreen.kt:172-193`; `TrainingProgramNavHost.kt:184-192` | Long-press i browse-mode starter multi-select. Topbaren viser "N selected" og "Add (N)", men `onBatchAdd` gør intet, fordi `route.isSelectionMode` er false; tilstanden lukkes bare. | Tillad kun selection når `isBatchAddMode`; skjul CTA'en ellers. Tilføj UI-test: browse-mode må ikke kunne åbne selection. | Lokal |
| **UX-003** | P1 | UX | `k1-musclebar-light`, `workout-calendar-light` (Testdata: 2 muskler) | `WorkoutSessionViewModel.kt:588`; `MuscleGroupTargetSeed.kt:15-22`; `MuscleGroup` i `Exercise.kt:39-43`; `WorkoutCalendarComponents.kt:139-184` | Baren bygges af `statsMap.keys + baselines.keys + dayMuscles`; alle 11 muskler seedes. En frisk installation viser derfor 11 celler (6 rækker, ~364 dp) — også på en hviledag. På 360×640 bliver øvelseslisten 0 dp; krom kan kun skjules ved at udvide et kort, som ikke er synligt. | Begræns baren til dagens 3-4 muskler + "Show all"; eller én vandret række chips. Ret datasættet til `dayMuscles + statsMap.keys.filter { dayMuscles.contains(it) }`. | Domæne + DS |
| **UX-004** | P1 | UX | `ai-coach-studio-import-diff-light` | `AiExportViewModel.kt:540-596`; `AiExportSections.kt:555-580` | `ADJUST_TARGET` uden `day`/`slot` rammer alle åbne planned exercises og alle aktive program-slots for øvelsen; diffen viser én before→after. `ADJUST_SETS` opdaterer kun slottet, ikke allerede genererede workouts. | Kræv `day` eller `scope: day\|program`; vis hver ramt slot; opdatér åbne planlagte sæt ved `ADJUST_SETS`; tilføj `thisWeek`-scope til deloads. | Domæne + lokal |
| **A11Y-001** | P1 | A11Y | `k1-datestrip-light/dark`, `workout-calendar-large-font-light` | `DateStrip.kt:105-126` | Den valgte dag er kun en `secondaryContainer`-flade: målt **1,30:1** lys / **1,50:1** mørk. Eneste anden kanal er vægt 650→800. Vælger man en anden dag end i dag, forsvinder den i sollys. | Genindfør DESIGN regel 8: 16 dp checkmark i `navigationBlue` (6,86:1) eller 2 dp `primary`-ring. | DS |
| **A11Y-002** | P1 | A11Y | `program-builder-day-tabs-large-font-light`, `progress-keylifts-large-font-light`, `settings-large-font-light`, `program-list-populated-large-font-light` | `ProgramBuilderDayTabs.kt:232-241`; `ProgressScreen.kt:704-711`; `IronLogSettingRow.kt:71-79`; `TrainingProgramListScreen.kt:503-509` | Fire faste bredder/linjelofter klipper indhold ved 1,3: "Lower 1…", "Upper 1…", "Bodywe… +", "Used when an exercise has no…", "Upper/Lower Bench Specializ…". Dagfanerne er klippet allerede ved 1,0. | Dagfaner: fjern 88 dp-loftet, brug `weight(1f)` + 2 linjer. KPI: 2 linjer. Settings: 3 linjer eller flyt forklaringen. Programtitel: 3 linjer. | Lokal + DS |
| **UI-001** | P1 | UI | `workout-set-row-light/dark`, `numpad-light` | `Theme.kt:217-222`; `WorkoutSetRowComponents.kt:515-527`; `Theme.kt:284-288` | Den loggede værdi er 18/500 i `onSurfaceVariant`; den værdi man taster er 24/800 i `onSurface`. Efter logning falder tallet 25 % i størrelse og to vægttrin og ser ud som metadata. `IronLogCellValue` er `titleLarge`, ikke hero. | Logget værdi → `IronLogHeroValue` 24/800 i `onSurface`; input 24/800 kun mens padden er åben; plan/target 18/500. Ret DESIGN's rolletabel. | DS |

### 6.3 P2 — middel

| ID | Prio | Kategori | Goldens | Fil:linje | Problem | Anbefaling | Omfang |
|---|---|---|---|---|---|---|---|
| **LOGIC-009** | P2 | Logik | `progress-screen-light`, `workout-calendar-light` | `AnalyticsDao.kt:12-34, 113-130, 166-193, 371-382, 401-422`; `AnalyticsDao.kt:90-100, 138-152` | Fem analyse-queries tæller sæt fra workouts uden `pw.isCompleted = 1`, mens "Sessions", heatmap og AI bruger workout-completion. Et aktivt pas kan give +10 "Hard sets" uden at tælle som session. `[SKØN]` på AI-paritet. | Tilføj `pw.isCompleted = 1`, eller indfør en eksplicit `includeOpenSessions`-parameter med UI-label. | Domæne |
| **LOGIC-010** | P2 | Logik | `program-builder-new-light` | `ProgramBuilderViewModel.kt:325-343, 832-871`; `ProgramDao.kt:71,111` | Nye programmer autosaves som `isDraft=true`; listen filtrerer drafts væk. "Save program" finaliserer, men forlader man builderen først, er arbejdet en orphan uden genåbningsvej. | Gem nye programmer som `isDraft=false, isActive=false`, når `canSave` er sand; eller tilføj en Drafts-sektion. Vis `lastSavedText` i headeren. | Domæne + UI |
| **LOGIC-011** | P2 | Logik | `program-list-empty-light`, `program-list-loading-light`, `skeleton-program-list-light` | `TrainingProgramListViewModel.kt:19-27,46-59`; `Skeleton.kt:143-167` | `isLoading` starter `false` og sættes kun til `false`. Ved kold åbning kan "No programs created" flashes, før Room emitter. Loading-goldenen er ikke en produktions-tilstand. | Start `isLoading=true`, sæt false ved første emission, vis skelet efter 300 ms, og ret skeletlayoutet til kortets rækkefølge. | Lokal |
| **LOGIC-012** | P2 | Logik | `redesign-progression-sheet-light` (kun Block sync valgt) | `ProgramBuilderSheets.kt:171-173`; `ProgramBuilderScreen.kt:637-643` | `blockPreview` vises uanset preset. Vælger man Double progression, står "This week · Top set 8 @7.5 · Back-offs 2×85 %" stadig over "Fixed scheme · ignores the block". | Vis kun blokmetrics når `currentPreset == BLOCK_DEFAULT`, eller omdøb stripen. | Lokal |
| **LOGIC-013** | P2 | Logik | `program-builder-edit-sheet-light` | `ProgramBuilderExerciseCard.kt:378-421`; `ProgramBuilderViewModel.kt:382-421, 488-493`; `ProgressionUtils.kt:52` | Et enkelt RPE-tryk gør en Block sync-øvelse til Custom uden varsel; JSON beholder back-offs, så Sets forbliver låst, og næste "Advance" springer øvelsen over. Legacy uden JSON vises som "HIT". | Lås RPE under Block sync, eller bekræft "Detach from block?" og opdatér tag/sets straks. Fald tilbage til Manual, ikke HIT. | Domæne + lokal |
| **LOGIC-014** | P2 | Logik | `program-builder-light`, `program-builder-empty-light` | `ProgramBuilderDayTabs.kt:317-331`; `ProgramBuilderViewModel.kt:266-274, 772-783, 953-966` | `removeDay` har hverken undo eller snackbar. Ved sidste dag bliver `canSave=false`, og både autosave og flush returnerer uden at gemme: UI viser "No days yet", disken beholder dagen. | Tillad gem med 0 dage eller blokér sletningen; giv dag-sletning samme undo som øvelser. | Domæne + lokal |
| **LOGIC-015** | P2 | Logik | `volume-cockpit-light` | `VolumeCockpitViewModel.kt:86-102, 115-136`; `AnalyticsRepository.kt:243-281` | "Last rotation" kalder `getMuscleVolume(start,end)` uden `programId`. Skifter man program, sammenlignes det valgte programs plan med et andet programs faktiske arbejde. Målet er den valgte uges target; actual er forrige rotation. | Giv `getMuscleVolume` en `programId`; vis actual med sin egen target/vindue. | Domæne |
| **LOGIC-016** | P2 | Logik | `ai-coach-studio-export-light` | `AiExportDataLoader.kt:252-303`; `AiReportEngine.kt:405-429`; `WorkoutPageBuilders.kt:107-120` | AI'ens "NEXT SESSION" læser slot-kolonner og rå JSON, men anvender ikke `adjustStrategyForBlock`. Den kan love en anden RPE og et andet antal back-offs end log-skærmen. | Byg næste pas gennem samme preset-resolution og blok-justering som `WorkoutPageLoader`. | Domæne |
| **LOGIC-017** | P2 | Logik | `ai-coach-studio-import-diff-light` | `AiExportViewModel.kt:567-591`; `WorkoutSessionViewModel.kt:2480-2542` | AI-import skriver slot-kolonnerne, men aldrig `progressionStrategyJson`. Motoren læser strategien og kan ignorere eller rulle AI'ens reps/RPE tilbage ved næste pas. | Skriv ændringen ind i strategi-JSON, eller gør slot-kolonnerne til eneste sandhed. | Domæne |
| **LOGIC-018** | P2 | Logik | `post-session-next-light`, `workout-calendar-light` | `RotationCalculator.kt:130-135`; `AnalyticsDao.kt:138-152`; `ProgramBuilderViewModel.kt:220-235`; `WorkoutSessionViewModel.kt:680-683` | Rotationen infereres fra `wdt.orderIndex` på det *nuværende* program. Bytter man to dage, læses historikken som korte rotationer; et ekstra pas samme dag starter en ny rotation. | Gem `orderIndex`/`dayId`-snapshot på `planned_workouts`, eller indfør `rotationId`; tæl distinkte programdage i "session x of y". | Domæne |
| **LOGIC-019** | P2 | Logik | `program-builder-light` | `ProgramDomain.kt:23-24`; `ProgramBuilderViewModel.kt:863`; `WorkoutSessionViewModel.kt:2458` | `autoSyncTargets` gemmes men læses aldrig; `isAutoSyncEnabled` er blot `activeProgram != null && dayId > 0`. Slot-vægten overskrives efter hvert pas, selv om flaget er false, og der findes ingen toggle. | Læs flaget og eksponér en toggle, eller fjern kolonnen og dokumentér always-on; vis ændringen i rapporten. | DS |
| **LOGIC-020** | P2 | Logik | `backup-light`, `backup-status-light`, `backup-age-line-light`, `restore-dialog-light` | `BackupScreen.kt:91-114, 325-334`; `WorkoutSessionComponents.kt:111-150`; `BackupStatus.kt:356-359` | Alder beregnes som kalenderdage i Backup og som 24h-elapsed i post-session; 14 kalenderdage kan give "14 days ago · OK" eller "Last backup today" ved midnat. CRITICAL og OVERDUE skriver begge "overdue". Restore-dialogen siger kun "the file". | Én aldersfunktion; egne ord for CRITICAL/NEVER; vis filnavn, exportedAt og rækkeantal i restore-dialogen. | Domæne + lokal |
| **LOGIC-021** | P2 | Logik | Ingen (swipe er usynlig) | `WorkoutSetRowComponents.kt:441-473` (især 469-472) | Langt tryk + lodret træk ændrer vægt/reps/RPE. `onDragCancel` committer sidste værdi, så scroll-overtagelse eller systemgestus kan skrive en ny vægt uden undo. | Ved cancel: rul tilbage og commit ikke. Commit kun ved normal afslutning. | Lokal |
| **LOGIC-023** | P2 | Logik | `numpad-fit-640-light/dark`, `numpad-fit-873-light/dark` | `NumpadFitTest.kt:64-65, 139-143, 245-259`; `IronLogScaffold.kt:386-434` | Gaten måler kun topbar 56 dp + finish 68 dp. Hviletimeren (56 dp) og systeminsets (24 dp) er udeladt — netop den tilstand, man logger i. Ved 640 dp er det frie bånd 178 dp i testen mod ~74 dp i virkeligheden. | Medtag `RestTimerBar` + insets i fixturen, og tilføj en 2,0-fontScale-variant. | Test + DS |
| **LOGIC-024** | P2 | Logik | `edit-exercise-light`, `brand-picker-light` | `EditExerciseViewModel.kt:150-169`; `EditExerciseScreen.kt:337-352`; `BrandPickerBottomSheet.kt:93-101` | Et tryk på den allerede valgte equipment-chip sætter equipment til null og rydder `brand` uden varsel. Brand-sheetet lover "sets the weight step", men browse-mode åbner varianten. | Bevar brand ved equipment-skift, eller advar; vis kun brand for relevant equipment; giv mode-specifik copy. | Lokal |
| **UX-005** | P2 | UX | `nav-bottom-none-light` (kun komponent) | `IronLogScaffold.kt:142-147, 213-227`; `DESIGN.md:298` | Settings, Backup og AiExport får `showBottomBar=true` og fire grå faner uden valgt fane. DESIGN siger, at globale skærme skjuler baren. | Udvid `showBottomBar` med `isOnGlobalScreen`; brug ét Settings-ikon i alle topbars. | DS/nav |
| **UX-006** | P2 | UX | `workout-calendar-light`, `k1-datestrip-light`, `workout-calendar-large-font-light` | `DateStrip.kt:54-96, 158-187`; `WorkoutCalendarScreen.kt:463-468` | Måned/dato findes ikke på skærmen; den eneste genvej til en fjern dato er at trykke *igen* på den valgte dag. Legenden står 7,6 dp under statusrækken og læses som en fjerde ugerække. "Today" erstatter ugedagen. | Vis "March 2026" + uge-pile; gør samme-dags-tap til en mærket kalender-knap; flyt legenden væk eller øg afstanden. | Lokal |
| **UX-007** | P2 | UX | `program-list-populated-light` | `TrainingProgramListScreen.kt:584-662`; `TrainingProgramListViewModel.kt:104-124` | "Delete" er synlig for det aktive program; først efter bekræftelse kommer "Cannot delete the active program". En handling, der altid fejler, står i menuen. | Skjul/disable Delete for aktivt program med inline forklaring, eller aktivér næste program automatisk. | Lokal |
| **UX-008** | P2 | UX | `redesign-progression-sheet-light`, `redesign-periodization-sheet-light` | `ProgramBuilderSheets.kt:285-332, 795-798`; `ProgressionUtils.kt:66-75` | Block sync siger "Weight goes up when the top set hits reps and RPE", men viser hverken næste vægt eller springet. Double siger "add weight at the top" uden kg. Kun Custom viser konkrete kg. | Vis "Next: 145 kg hvis 8 @7.5" eller "+2,5 kg" i de tre hyppigste presets, med `smallestIncrementKg`. | Lokal |
| **UX-009** | P2 | UX | `program-builder-edit-sheet-light` | `ProgramBuilderViewModel.kt:526-570`; `ProgramBuilderModel.kt:166-179` | Skifter man fra HIT/Block sync med back-offs til Straight sets, sættes `sets` til "1", fordi den gamle strategi gav back-offs. Ændringen autogemmes; den oprindelige 3-sæts-prescription er væk. | Bevar sætantallet, eller vis "sets will be reset to 1" + undo. | Lokal/DS |
| **UX-010** | P2 | UX | `volume-cockpit-light/dark`, `volume-cockpit-fit-light` | `VolumeCockpitPanels.kt:290-352`; `LedgerRowView.kt:287-293`; `VolumeCockpitViewModel.kt:172-177, 204-206` | "49 / 48" læses som completion; "+1 sets" er planned−target, ikke uge-til-uge; "Week 1 target" er en hypotetisk target med nutidens baselines. `setDelta` beregnes men bruges ikke. | Label "Planned / target" og "vs target +1"; vis uge-til-uge-deltaet eller fjern det; omdøb "Week 1 baseline target". | Lokal |
| **UX-011** | P2 | UX | `configure-volume-footer-light` | `MuscleTargetEditorSheet.kt:169-188, 229-258` | Det store redigerbare tal er baseline (12), mens underteksten lover target 14. Switchen gemmer straks, mens stepperne først gemmer ved "Save all"; "Undo" ruller ikke visibility tilbage. | Vis effektivt target som primært tal og baseline sekundært; buffer visibility sammen med targets, eller gør auto-gem eksplicit. | Lokal + domæne |
| **UX-012** | P2 | UX | `volume-cockpit-empty-light` | `VolumeCockpitPanels.kt:361-367`; `VolumeCockpitScreen.kt:453-483, 741` | Når alle muskler er skjult, siger KPI'en "muscles are added", ledgeren "Unhide muscles", og Baselines "0 muscles" — tre forklaringer på samme tilstand, og ingen af dem er sand. | Skeln "ingen muskler konfigureret" fra "alle skjult"; tæl baselines fra hele mappet; vis én "Show all"-handling. | Lokal |
| **UX-013** | P2 | UX | `volume-cockpit-light` | `VolumeCockpitPanels.kt:158-210`; `ProgramBuilderViewModel.kt:986-995`; `PlannedVolumeCalculator.kt:119-137` | Cockpittets sæt-stepper gør intet for back-off-slots: `countedSetsFor` ignorerer `declaredSets`, og næste builder-load tvinger `sets=1`. Brugeren tror, at sættet er ændret. | Deaktivér stepperen med "locked by the back-off strategy", eller lad den redigere `backoffSetCount`. | Lokal/DS |
| **UX-014** | P2 | UX | `exercise-library-light` (Testdata) | `ExerciseLibraryViewmodel.kt:212`; `ExerciseDao.kt:33`; `ExerciseLibraryList.kt:69` | Gruppenes rækkefølge er alfabetisk efter musklens første øvelse (QUADS → CORE → BICEPS …), ikke anatomisk. Goldenens Chest → Back → Quads → Core er fixturets `linkedMap`. | Fast anatomisk rækkefølge (`MuscleGroup.entries` eller upper/lower/core), og lad fixturen bruge samme orden. | Lokal |
| **UX-015** | P2 | UX | `exercise-library-light`, `exercise-library-chip-fade-light` | `ExerciseLibraryViewmodel.kt:201-206`; `ExerciseLibraryScreen.kt:112, 369-372` | Søgning matcher kun navn, brand og equipment — ikke muskler. Listen beholder first-visible-index efter query/filter, så resultatet kan åbne et tomt sted. | Inkludér primære/sekundære muskler i søgeprædikatet; `LaunchedEffect(query, filters) { scrollToItem(0) }`. | Lokal |
| **UX-016** | P2 | UX | `create-exercise-light` | `ExerciseLibraryScreen.kt:101-102`; `TrainingProgramNavHost.kt:162-176` | Efter Save poppes til biblioteket uden snackbar, scroll eller highlight. `savedExerciseName` sendes men læses aldrig. | Forbrug `savedExerciseName` til "Bench Press saved" + scroll/highlight i 2 s. | Lokal |
| **UX-017** | P2 | UX | `progress-screen-light`, `progress-keylifts-large-font-light` | `AnalyticsViewModel.kt:64-68, 284-300`; `ProgressScreen.kt:395` | "change over 12 weeks" er første→sidste loggede dag *inde i* vinduet. Starter træningen i uge 6, er deltaet kun 6 uger; med ét punkt bliver det "±0 kg". Trenden filtrerer ikke på `E1RM_RELIABLE_REP_CEILING`, mens PR-siden gør. | Baseline fra sæt før `windowStart`, eller skriv "since first session in period"; vis "—" ved <2 punkter; filtrér trenden på rep-loftet. | Domæne + VM |
| **UX-018** | P2 | UX | `progress-screen-light`, `progress-keylifts-large-font-light` | `AnalyticsViewModel.kt:288`; `ActualRepPrCalculator.kt:9`; `KeyLiftPickerSheet.kt:106-114` | `orderedPrs = targetIds.mapNotNull { prMap[it] }`: en pinned key lift uden 1–12-reps-sæt i perioden forsvinder helt, mens pickeren stadig viser den som valgt. | Render alle aktive id'er; vis "no 1–12 rep sets in this period" i stedet for at fjerne rækken. | Lokal + VM |
| **UX-019** | P2 | UX | `progress-screen-empty-light` | `AnalyticsViewModel.kt:76, 342-347`; `ProgressScreen.kt:136-143, 168-188` | En læsefejl giver en snackbar, men hovedindholdet viser first-run-empty-state med "Log a workout". Biblioteket gør det modsatte med "Try again". | Tilføj `loadFailed`/per-kort-fejl og "Try again"; vis ikke empty-CTA ved fejl. | Lokal + VM |
| **UX-020** | P2 | UX | `progress-screen-light` | `AnalyticsViewModel.kt:84, 307, 390-391`; `ProgressScreen.kt:230, 440-506, 562-593` | Blokdom, PR-gain og `bodyweightMultiple` beregnes, men vises ikke. Key lift- og PR-rækker er ikke klikbare, så der findes ingen drill-down. De tungeste beregninger kører forgæves. | Vis blokdommen som kort; tilføj "+6,5 kg" og "1,58× BW"; gør rækker klikbare til løftedetalje — eller slet de ubrugte beregninger. | Lokal + DS |
| **UX-021** | P2 | UX | `ai-coach-studio-export-light` | `AiExportScreen.kt:322-329`; `AiExportViewModel.kt:311-340` | Copy-knappen er kun bundet til `!isLoading`. I debounce/genereringsvinduet kopierer den den **forrige** periodes prompt; ved nul sessioner kopieres en tom streng, og appen siger stadig "Prompt copied". | Disabled Copy mens `isGenerating` eller prompten er tom; vis "No sessions in this period". | Lokal |
| **UX-022** | P2 | UX | `post-session-survey-empty-light`, `post-session-survey-selected-light`, `post-session-survey-incomplete-light` | `PostWorkoutSurveySheet.kt:89-99, 121-138`; `WorkoutSessionLogic.kt:154-164`; `WorkoutSessionViewModel.kt:1968` | Arket kalder sine tal "Optional", men der findes kun Save eller Discard; Discard annullerer afslutningen og lader passet være aktivt. Arket åbner automatisk, når sidste sæt krydses, samtidig med at hviletimeren starter. | Tilføj "Skip / Finish" der sender null; stop auto-åbningen; giv ufuldstændig-advarslen en "Review sets"-handling. | Lokal |
| **UI-002** | P2 | UI | `program-list-populated-light` | `TrainingProgramListScreen.kt:105-121` | Kortets meta bryder lige før `·`: "7-day rotation · 4 training days / · Accumulation week 1/4". NBSP binder separator til det *følgende* ord, ikke det foregående. "4 days · next Upper Heavy +3" er også kryptisk. | Bind `·` til det foregående ord, eller brug en grid/2-linjes meta; skriv "Next: Upper Heavy in 3 days". | Lokal |
| **UI-003** | P2 | UI | `volume-cockpit-fit-light/dark`, `volume-cockpit-fit-light-large-font` | `VolumeCockpitScreen.kt:209-252`; `VolumeCockpitPanels.kt:218-371` | Cyklus + to KPI-kort bruger ca. 75 % af en 360×640-skærm; første muskelrække ligger ved 546 dp. Store dele af KPI-kortene duplikerer cyklus-headeren. | Fold Block Status ind i headeren; fjern rest-days-statistikken (findes i settings-kortet); gør KPI-rækken til en kompakt stribe. | Lokal |
| **UI-004** | P2 | UI | `workout-set-row-light/dark`, `set-status-light/dark` | `WorkoutSetRowComponents.kt:74-94, 141-163`; `SetStatusShape.kt:45, 103-126` | Den eneste "næste sæt"-markering er en 6 dp prik i kortets kant; sætnummeret forbliver neutralt. `SetStatus.Active` findes i enum og DS-golden, men har ingen producent. | Implementér 3 dp accent over fuld højde + primary sætnummer, og brug `Active` for rækken med åbent numpad — eller fjern Active. | DS |
| **UI-005** | P2 | UI | `post-session-report-large-font`, `backup-light` | `WorkoutSessionComponents.kt:139-149`; `BackupScreen.kt:92, 245-252` | Samme faktum — ingen backup — er rød (`error`, 6,18:1) med rødt advarselstriangle i post-session og amber (`warning`, 5,67:1) i Backup. Rød betyder sletning/fejl alle andre steder. | Begge steder → `SignalRole.WARNING`; reserver `DANGER` til fejl og sletning. | Lokal + DS |
| **DS-001** | P2 | DS | `nav-topbar-light`, `program-list-populated-light`, `progress-screen-light`, `settings-light` | `CompactIndustrialTopBar.kt:32,40`; `IronLogScreenHeader.kt:28,35`; `SettingsScreen.kt:80-84` | Fire header-systemer: 18sp/56dp + subtitle + 2 ikoner; 32sp/64dp + 1 ikon; 22sp/64dp + back. Fanebytte føles som app-skift. `nav-topbar-*` er en komponent-golden, ikke den leverede Log-topbar. | Én shell-header med én titelrolle (fx 22sp) og fast action-plads; flyt Settings til samme ⋮-mønster. | DS |
| **DS-002** | P2 | DS | `tokens-light/dark`, `settings-large-font-light` | `Theme.kt:42-54, 224-280`; `IronLogRows.kt:198-211, 331-346` | 15 slots giver 11 stilarter; `titleMedium = bodyLarge`, `titleSmall = labelLarge`, `bodyMedium = bodySmall`, `labelMedium ≈ labelSmall`. 111 kaldesteder bruger `Bold`/`ExtraBold`, som renderer 800 — samme vægt som sætværdien. | Fjern `Bold`/`ExtraBold` fra UI-laget; brug eksplicitte 500/650/800. Giv RowStatus en 400-rolle eller en anden farve. Fjern duplikatparrene. | DS |
| **DS-003** | P2 | DS | `tokens-light/dark` | `Theme.kt:84, 335, 349, 355, 358, 360, 366, 404, 431, 445, 492, 507` | 12 døde tokens + 2 døde komponenter. `PureWhite` returnerer `onTertiary`, som i mørkt tema er næsten sort; `volumeRampColor`/`heatRampColor` maler rød→gul→grøn i modstrid med DESIGN's "neutral volumen". De optræder kun i tokens-golden. | Slet de 12 tokens og `MetaBadges`/`IronLogSheetFilterChip`; behold `CardHairline` som eneste hairline. Implementér ramps i skærmene, hvis de skal bruges. | DS |
| **DS-004** | P2 | DS | `sl-chips-light`, `picker-light`, `k1-datestrip-light`, `nav-bottom-light` | `ChipColors.kt:49,111-115`; `IronLogBottomSheet.kt:186-189`; `DateStrip.kt:117`; `IronLogScaffold.kt:490-491`; `WorkoutSetRowComponents.kt:419,507` | "Valgt" har syv opskrifter: chip = secondaryContainer + 1dp primary + check; sheet-chip = primaryContainer uden kant; selectable row = primaryContainer + kant + check; datostribe = secondaryContainer uden check; bundnav = primaryContainer-pill + navigationBlue; tema = secondaryContainer + check; sætcelle = surfaceContainerHighest + 2dp primary. | Én regel: valgt = `secondaryContainer` + 1dp `primary` + check. `primaryContainer` forbeholdes sekundære handlinger. Bundnav beholder navigationBlue som tekst. | DS |
| **DS-005** | P2 | DS | `progress-screen-light` | `ProgressScreen.kt:323,677`; `WorkoutCalendarComponents.kt:147`; `PostSessionFlashScreen.kt:684`; `IronLogSnackbar.kt:27` | Kort bruger 12, 16 og 20 dp; snackbaren bruger input-radien 8 dp. DESIGN hævder et 24 dp-trin, som ikke findes. KPI-fliserne ligner knapper ved siden af et kort. | Kort = én radie (16 eller 20), KPI = samme, snackbar = overlay-radie (28/999), chips = 38 overalt. | DS |
| **DS-006** | P2 | DS | `numpad-light`, `picker-light`, `settings-light` | `ChipColors.kt:79,181`; `IronLogBottomSheet.kt:224`; `IronLogSheetHeader.kt:92`; `IndustrialStepper.kt:95,108`; `DateStrip.kt:135,141` | To ikonsprog: 84 Material-brug mod 225 Lucide-brug. Check, ChevronRight, Warning og Close findes i begge familier med forskellig stregvægt. Numpadens backspace er Unicode `⌫` i `displayMedium`, ikke et ikon. | Vælg Lucide som eneste familie, tilføj de manglende glyffer, og erstat `⌫` med et 24 dp-ikon. | DS |
| **DS-007** | P2 | DS | `sl-confirm-dialog-light`, `edit-exercise-light`, `exercise-library-light` | `IronLogSheetScreenshotTest.kt:172-181`; `ExerciseLibraryViewmodel.kt:163-174`; `EditExerciseScreen.kt:148-161` | `sl-*` er DS-kataloget, ikke en app-skærm. Katalogets dialog-sample og de to exercise-deletes bruger blokerende confirm uden undo — netop det mønster DESIGN regel 1 forbyder uden for blokskifte/gendannelse. Samtidig findes `PreviewRow` og segmentkontrollen i to visuelle varianter. | Skift exercise-delete til undo-snackbar; skift katalog-sample til restore/blokskifte; saml segmentkontrol og `PreviewRow` i `ui/components/`. | DS + lokal |
| **DS-008** | P2 | DS | `volume-cockpit-fit-light/dark` | `LedgerRowView.kt:144,186-191`; `DESIGN.md:295` | Over-target-delen af baren males i `SignalRole.WARNING` (målt `#8A5A00` lys / `#F5B83D` mørk), mens row-teksten er neutral. Overskridelse fremstilles som fare, stik imod "data er neutral". | Brug `onSurfaceVariant`/`outlineVariant` til overshoot; behold warning til reel risiko. | DS |
| **DS-009** | P2 | DS | `program-list-populated-light`, `program-builder-light`, `redesign-progression-sheet-light`, `cycle-strip-13-light` | `TrainingProgramListScreen.kt:117-121`; `ProgramBuilderHeader.kt:225`; `ProgramBuilderSheets.kt:317,569-572`; `CycleStrip.kt:76-83,226-229` | Samme uge har seks navne ("Accumulation week 1/4", "ACC · week 1/4", "Accum. 2/4", "Week 3 of 4", "ACC…" ved 1,3, "cycle of 10 weeks"), og to uge-akser (cyklus 1–10 vs blok 1–4) står uden forklaring. `segments` er ubrugt, og TalkBack får `progressBarRangeInfo` i stedet for en tab-selector. | Én formatter: "Accumulation · uge 3/4 (cyklus 7/10)"; tegn bloksegmenter; brug `Role.Tab`. | DS + lokal |
| **A11Y-003** | P2 | A11Y | `stepper-rest-light/dark`, `stepper-press-light` | `IndustrialStepper.kt:118-125, 139-142` | Stepperknappens eneste afgrænsning er en grå flade på 50 % af onSurfaceVariant: **2,08:1** lys / **2,79:1** mørk, under 3:1. På appens mest brugte input under træning. | Tilføj 1 dp `ControlBorder` (outline 3,70/4,68), eller hæv alfaen til 0,75/0,55. | DS |
| **A11Y-004** | P2 | A11Y | `workout-calendar-large-font-light/dark` | `DateStrip.kt:62,91,101` | Syv celler deler (360−32) dp = **46,9 dp** ved 360 dp; den synlige cirkel er 40 dp. Under projektets eget 48 dp-krav. | Sæt horisontal padding til 8 dp under 400 dp → 49,1 dp, eller gør striben 48 dp-minimum med scroll. | Lokal |
| **A11Y-005** | P2 | A11Y | `numpad-light/dark` | `CustomNumpad.kt:109-124` | `liveRegion = Polite` sidder på den statiske label ("KG"); værdi-`Text` har hverken liveRegion eller contentDescription. TalkBack annoncerer "KG", men aldrig det indtastede tal. | Læg liveRegion + contentDescription ("Weight, 102.5") på værdien, eller gør echo-rækken til ét semantisk element. | DS/lokal |
| **A11Y-006** | P2 | A11Y | `volume-cockpit-fit-light-large-font`, `volume-cockpit-light` | `VolumeCockpitScreen.kt:599-603`; `MuscleTargetEditorSheet.kt:214` | 12sp-label dæmpes med 0,7 alfa på tekstfarven: **2,98:1** lys / **4,15:1** mørk. Det er den besked, der forklarer, hvorfor der ikke er nogen båndstatus. | Brug `onSurfaceVariant` uden alfa (5,45/6,99); fjern alfa-dæmpning af tekst generelt. | Lokal |
| **A11Y-007** | P2 | A11Y | `nav-bottom-light/dark`, `progress-keylifts-large-font-light` | `IronLogScaffold.kt:483-487`; `IronLogButtons.kt:110-113, 173-176`; `VolumeCockpitPanels.kt:309-312` | `TextAutoSize` skrumper labels til 8/11/14 sp i stedet for at ombryde. Bundnavens "Exercises" kan blive 8 sp — netop for de brugere, der bad om større tekst. | Fjern autoSize fra navigation og hero-tal; brug 2 linjer + `heightIn(min)` for knapper. Behold kun autoSize i numpad-taster. | DS |
| **A11Y-008** | P2 | A11Y | Alle 20 `*large-font*` | `NumpadFitTest.kt:54,245`; screenshot-tests | "Large-font"-suiten kører ~1,29×, ikke 2,0. Der findes ingen visuel evidens for 200 %, og allerede ved 1,3 klippes fire teksttyper. | Tilføj mindst fire 200 %-goldens (Log, Program, Progress, Settings). Behandl 1,3 som "medium". | Test/DS |

### 6.4 P3 — lav

| ID | Prio | Kategori | Goldens | Fil:linje | Problem | Anbefaling | Omfang |
|---|---|---|---|---|---|---|---|
| **A11Y-009** | P3 | A11Y | `set-status-light/dark` | `SetStatusShape.kt:52,120-126` | Done-scallopens fill er 16 % grønt: **1,24:1** / **1,36:1**. Fluebenet alene er 5,12:1, så tilstanden er stadig læsbar, men den tredje formkanal forsvinder. | Hæv fill til tertiary @0,28 og tegn en 1 dp ring — eller brug `tertiaryContainer`. | DS |
| **UX-023** | P3 | UX | `workout-session-per-side-light` | `Formatters.kt:32-41`; `WorkoutPageBuilders.kt:45-76`; `PostSessionFlashScreen.kt:614-618`; `WorkoutCalendarScreen.kt:763-771` | Samme mængde skrives på tre måder: "102.5×5 @7", "102.5 kg × 5 @ 7", "Wk 2"; minus er både `-2.5` og `−30`; "1:05 h" læses som 1,05 timer men betyder 1 t 05 min. "1 top + 2 B" forkortes uden legend. | Én formatter pr. begreb; U+2212 overalt; "65 min"/"1 t 5 min"; skriv "back-offs" eller tilføj legend. | DS/copy |
| **DS-010** | P3 | DS | `tokens-light`, `post-session-report-large-font`, `undo-snackbar-light` | `Theme.kt:273-280`; `IronLogRows.kt:387-395`; `PostSessionFlashScreen.kt:386,485,502,541,564,596` | `labelSmall` (12/16/650 + 0,04 em) bruges 59 steder, mest som metadata. Der findes ingen "stille" 11–12sp-rolle, og 9 steder sætter rå `letterSpacing` uden for theme. | Metadata → `bodySmall` 13/18/500 i `onSurfaceVariant`; reserver `labelSmall` til kolonnehoveder; tilføj `IronLogOverline`. | DS |

**Bemærkning om kilder:** Goldens med `-large-font` er testdata; `workout-calendar-empty-past/future` viser en plan-tekst, appen ikke kan producere (UX-002), og `nav-topbar-*` er en komponent-golden, ikke den leverede Log-topbar (DS-001). Fund, der kun rammer fixturet, er ikke registreret som app-fejl.

---

## 7. Kvalitetsscoring (1–5)

| # | Kategori | Score | Skarp begrundelse | Største styrke | Største mangel |
|---|---|---:|---|---|---|
| 1 | Visuel kvalitet & æstetik | **4** | Rolig, genkendelig industri-æstetik; ingen AI-generisk flade. Træk for flade kort-på-kort og svage valgte tilstande. | Sæt-grid og post-session | For mange lige vægtige containere |
| 2 | Typografisk hierarki & læsbarhed | **3** | `tnum` og en reel skala, men 11 stilarter, 800-overbrug og 1,3×-klip. | Talformat og kolonner | Logget værdi gøres mindst (UI-001) |
| 3 | Farvesystem (mørk & lys) | **4** | Grundpaletten måler 5,8–17:1; mørk er bedst. | Kontrast i tekst og PR-badges | Valgt dag 1,3:1 og warning-misbrug (A11Y-001, DS-008) |
| 4 | Komponent- & designsystem-konsistens | **3** | Mange gode primitives, men 7 valgt-opskrifter, 4 headers, 2 ikonsprog, 12 døde tokens. | Genbrugelige sheets/rows | Ingen enkelt "valgt"-regel (DS-004) |
| 5 | Layout, alignment & pladsbudget | **3** | Grid og alignment er præcis; pladsbudgettet er ikke styret. | Sæt-grid og kortpadding | 11-muskel-bar + cockpit-fold (UX-003, UI-003) |
| 6 | Navigation & informationsarkitektur | **3** | Fire faner er rigtigt, men Today er både kalender og session, og globale skærme viser bundnav. | Faneantal og ikoner | Skjulte dato-/sletningsgestusser (UX-005/006) |
| 7 | Træningskontekst & "træt hjerne"-ergonomi | **3** | Ét tryk er fremragende; numpad, 4-tryks sletning og tvungen survey er friktion. | Forudfyldt sæt + undo | Numpadten logger ikke (UX-001) |
| 8 | Forretningslogisk gennemskuelighed | **2** | Deload 0, PR tre betydninger, to uge-kilder, cross-program volumen, usynligt AI-scope. | Progressionsmotorens symmetri | Brugeren kan ikke afstemme tallene |
| 9 | Tilgængelighed (WCAG & targets) | **3** | De fleste tekstpar og targets består; valgt dag, stepper, 1,3× og auto-shrink fejler. | Semantik på sæt og dato | 200 % er ikke testet (A11Y-008) |
| 10 | Produktets samlede modenhed | **3** | Stærk testkultur og backup-sikkerhed, men orphan drafts, døde CTAs og golden-artefakter. | Backup/AI-sikkerhed | Skærmen lover mere, end koden gør |

**Samlet snit: 3,1 / 5.** Appen er designmæssigt over middel og teknisk ambitiøs, men produktmodenheden hæmmes af få, dybe dataintegritetsfejl og mange små løgne i UI'et.

---

## 8. Prioriteret handlingsplan

### Fase 1 — kritiske logik-, plads- og ergonomi-rettelser (P0/P1)

1. **LOGIC-001** 0-sæt-afslutning: stop markeringen, og gør 0 sæt til "Discard".
2. **LOGIC-002 + UX-001** gør logning atomar: commit før toggle/feltskift, og indfør "Log set" som primær tast.
3. **UX-002** udled planen af program + dato; skeln Planned/Missed/Rest.
4. **LOGIC-003/004/005/015** datakontrakt for volumen og PR: deload-regel, ét rep-loft, én uge-applier, programfilter på actual.
5. **UX-003 + A11Y-001 + A11Y-002** cap muskelbaren, giv valgt dag en checkmark/ring, og fjern de fire large-font-klip.
6. **LOGIC-006/007/008 + UX-004** fjern de mest skadelige blinde vinkler: vejning, privacy, død CTA og AI-scope.
7. **UI-001** gør den loggede værdi til hero igen.

### Fase 2 — designsystem- og komponentstramninger

1. **DS-001..009**: én header, én valgt-regel, én radie, ét ikonsprog, én uge-formatter; slet døde tokens.
2. **A11Y-003..008**: stepper-kant, datoceller ≥48 dp, numpad-annoncering, 0,7-alfa væk, autoSize væk fra navigation, 200 %-goldens.
3. **UX-005..013 + UI-002..005**: bundnav på globale skærme, datonavigation, aktiv sletning, preset-preview, cockpit-labels, target-editor, backup-farve.
4. **LOGIC-009..020**: completion-filter, draft-genåbning, loading, stale preview, RPE-detach, dag-sletning, AI-strategi, rotation-snapshot, backup-alder.

### Fase 3 — forenklinger og finish (P3)

1. Fjern eller sammenlæg: Block Status-kortet, "Week 1 target", "+1 sets", "Prompt · long", "All-time — same lift", "4 days · next X +3".
2. Ryd copy og formatering (UX-023), `labelSmall`-metadata (DS-010) og Done-scallop (A11Y-009).
3. Tilføj en golden-regel: en golden skal vise en **nåbar** tilstand; testdata, der ikke kan opstå, må ikke være det eneste bevis for en skærm.
