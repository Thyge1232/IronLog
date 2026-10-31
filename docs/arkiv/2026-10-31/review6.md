# Uafhængigt Ekspertpanel-Review — IronLog Redesign

- **Start-commit (`git rev-parse --short HEAD`):** `b7797549`
- **Dato:** 2026-10-29
- **Grundlag:** `PRODUCT.md`, `DESIGN.md`, produktionskode i `app/src/main/java/com/example/mymenuapp/`, Roborazzi-tests i `app/src/test/` og samtlige mørke goldens (`*-dark.png`, inkl. large-font `1.3f`/`2.0f` samt enkeltstående light-only goldens hvor `-dark.png` mangler) i `app/src/test/screenshots/`.
- **Måleværktøj:** `python tools/uimeasure.py contrast` og `python tools/uimeasure.py inspect` mod reelle tokens i `Theme.kt` og faktiske golden-PNG'er.

---

## 1. Executive Summary

### Helhedsdom
IronLog Redesign står på et solidt arkitektonisk og visuelt fundament med en konsekvent mørk *Industrial Precision*-identitet (`#0D0F12` canvas, `#15181D` kort, `#1C2026` kontroller, `tabular-nums` på alle tal, dedikeret `CustomNumpad` uden systemtastatur og et velstruktureret `ui/components/`-bibliotek). Under overfladen lider appen dog af **to kritiske P0-domænefejl**, **alvorlige brud i kerneflows for første brug og progression**, **et kollapset skærmbudget på `Today` under aktiv træning (ned til `5dp` ved `1.5x` og `-56dp` ved `2.0x`)**, samt **systematiske klipninger i large-font (`1.3f` / `2.0f`) og tværgående uoverensstemmelser i volumen-, PR- og e1RM-beregninger**. Appen fungerer godt for en eksisterende bruger ved `fontScale = 1.0f` på ` StraightSets`, men svigter ved blokskift til uger uden back-offs, ved `DoubleProgression`, under igangværende træningspas på `Today` og ved skaleret skrift.

### Top 5 Styrker
1. **Dedikeret, systemtastatur-fri sæt-indtastning (`CustomNumpad.kt` + `WorkoutSetRowComponents.kt`):** Lynhurtig indtastning af `kg`, `reps` og `RPE` med direkte +/- steppere (`2.5 kg` / `1 rep` / `0.5 RPE`), lodret drag-justering (`SheetFieldCell` i `ProgramBuilderGridAndSheets.kt:192-210`) og `tnum` (`tabular-nums`) på alle numeriske felter.
2. **Stærk mørk-tema overflade- og kantdisciplin (`Theme.kt:28-140`, `DESIGN.md`):** Skarp adskillelse mellem `DarkBackground` (`#0D0F12`), `DarkSurfaceContainer` (`#15181D`), `DarkSurfaceVariant` (`#1C2026`) og `DarkPrimary` (`#4C9AFF`), hvor kort i mørkt tema hviler på luminansløft uden støjende rammer, og grøn (`#2EA043`) er reserveret til gennemførte sæt og PR/on-band status.
3. **Centraliseret haptisk taksonomi (`Haptics.kt`, `TouchRole`):** Konsekvent brug af semantiske haptiske roller (`TICK`, `COMMIT`, `STEP`, `COMPLETE`, `GRAB`, `ALERT`, ` DESTRUCTIVE`) fremfor rå `HapticFeedbackType`-kald i UI-koden.
4. **Avanceret periodiserings- og volumenmodel (`EffectiveWeeklyTarget`, `RotationCalculator`, `VolumeCockpit`):** Skalerer muskelmål efter både aktiv blok-multiplikator (`ACC`, `INT`, `PEAK`, `DELOAD`) og rullende rotationslængde (`rotationDays / 7.0`), bakket op af uafhængige invariants i `Gate2Port.kt`.
5. **Atomar database- og backup-sikkerhed (`LoggingRepository.kt`, `BackupRepository.kt`):** Asynkron men ordnet `dbWriteChannel` til sæt-opdateringer under træning samt SHA-256 checksum-validering, schema-versionstjek og automatisk pre-restore sikkerhedskopi før gendannelse (`BackupRepository.kt:129-185`).

### Top 5 Kritiske Svagheder
1. **`BlockWeekSync` konverterer back-off sæt til 100%-vægt topsæt ved skift til uger med `backoffSets == 0` (`LOGIC-001`, P0):** Når et `BLOCK_DEFAULT`-slot skifter fra f.eks. `INT W2` (`1 top + 2 back-off @ 85%`) til `INT W3`, `PEAK W1–W3` eller `DELOAD W1` (`backoffSets = 0`), sætter `BlockWeekSync.targetsFor` (`BlockWeekSync.kt:31-39`) og `withSetsFromStrategy` (`ProgramBuilderModel.kt:245-253`) `sets = 1 + previous.backoffSetCount` (`3` sæt) ved 100% top-set vægt og RPE 9.5–10.0, i direkte modstrid med `PlannedVolumeCalculator.kt:106-111` og `BlockDefaultPreview.prescription` (`ProgramBuilderSheets.kt:331-337`), som projicerer `1` sæt.
2. **Dagens gennemførte sæt tæller `0` i `RotationVolumeBar` under selve træningen (`LOGIC-002`, P0):** På `Today` henter `RotationVolumeBar` (`"Today's muscles · this rotation"`) sine tal via `AnalyticsDao.getCompletedSetsForPeriod` (`AnalyticsDao.kt:12-36`), som kræver `pw.isCompleted = 1` for alle datoer `>= 2026-04-23`. Mens brugeren aktivt træner og krydser sæt af, er `pw.isCompleted == 0`, så muskel-baren står helt stille indtil passet afsluttes.
3. **Skærmbudgettet kollapser på `Today` fordi `Haze` (glasmorfisme) ikke bruges og op til 6 faste barer stables (`UX-001` / `DS-001` / `A11Y-001`, P1):** Modsat `DESIGN.md:280, 310` bruger `WorkoutLogTopBar`, `RestTimerBar` og `FinishWorkoutBar` opake baggrunde og blokerer listen med `navPadding = innerPadding` (`IronLogScaffold.kt:364`). Med `RestTimerBar` + `FinishWorkoutBar` + `CustomNumpad` åbent er der kun `100dp` tilbage ved `1.0x`, **`5dp` (`-11dp` efter clearance) ved `1.5x`**, og **`-56dp` ved `2.0x`**. Når alle kort er kollapsede under et aktivt pas, optager 6 samtidige barer **`538dp` ud af `640dp` (`84%` af skærmen)**.
4. **Brudt First-Use, Program-aktivering, `DoubleProgression` og `StraightSets`-regression (`LOGIC-003`, `LOGIC-004`, `LOGIC-005`, P1):** En ny bruger mødes på `Today` af `"Nothing planned / This is a rest day in your 7-day rotation."` uden aktivt program; knappen `"Continue"` på det aktive program i `ProgramList` skriver `"selected_program_id"` til `savedStateHandle` (`TrainingProgramNavHost.kt:84`), som **aldrig læses noget sted i appen**; `DoubleProgression` gemmer aldrig nye `targetReps` i `program_exercise_slots` (`LoggingRepository.kt:553-555`) og blokerer vægtøgning ved `rpe == null`; og `StraightSets` kræver at **samtlige** sæt fejler på både reps og RPE før `consecutiveFailures` tælles op (`ProgressionEngine.kt:321-334`).
5. **Tværgående domæne- og UI-selvmodsigelser på `Progress`, `Volume Cockpit`, `Exercises` og `AI Coach` (`LOGIC-008` til `LOGIC-014`, `UI-001` til `UI-008`, P1):** `ActualRepPrCalculator.kt:17-20` vælger laveste rep-tal (`minOf { it.reps }`) først, så et opvarmningssingle (`60 kg × 1`) overskriver `"top set"` på `Progress` og `E1RmBadge` i `ExerciseLibrary`; `VolumeCockpitScreen` viser gul advarsel `"⚠ 0 muscles in band"` i Deload-ugen; `VariantGroup`-øvelser mister deres `E1RmBadge`; og `1.3f`/`2.0f` goldens klipper kritisk information (`"set 2 · 85"` uden `%` i `workout-set-row-backoff-large-font-dark.png`, `"Apply strate"` i `program-builder-custom-progression-2x-dark.png`, `"Baseline 20 · this ..."` i `muscle-target-20-large-font-dark.png`).

### Strategiske Anbefalinger
1. **Ret de to P0-fejl og progressionsmotorens kernebugs først:** Fix `BlockWeekSync.targetsFor` (`sets = 1` når `backoffSets == 0`), medtag dagens igangværende gennemførte sæt i `RotationVolumeBar`, gem `targetReps` i `LoggingRepository.SlotUpdate` for `DoubleProgression`, og lad `StraightSets` evaluere regression ud fra flertallet af arbejdssæt eller sidste sæt.
2. **Genvind skærmbudgettet på `Today`:** Skjul `FinishWorkoutBar` mens `CustomNumpad` er åben (`+68dp`), kollaps `DateStrip` når et træningspas er aktivt eller ved scroll (`+70–126dp`), og behold `RestTimerBar` synlig på tværs af bundfaner.
3. **Foren beregningsmotorerne på tværs af skærme (SSOT):** Brug `OneRMCalculator.estimate1RM` som eneste rangering i `ActualRepPrCalculator`, send altid `rotationDays` med til `computeEffectiveTarget`, og ret `AiReportEngine` (`"assumes RPE8"` + blok-skaleret target pr. uge).
4. **Eliminér klipning i `1.3f`/`2.0f`:** Fix `IronLogPrimaryButton` `minFontSize`-skalering, udvid/ auto-size `UnifiedSetRow`-etiketten ved `1.3f`, læg `+ Add day` ind i den scrollbare `DayTabsRow`, og giv `MuscleTargetRow` `maxLines = 2`.

---

## 2. Bevar / Fjern / Forenkl (Strategisk oprydning)

### Bevar (Stærke mønstre der skal fastholdes og genbruges)
- **`CustomNumpad` + inline sæt-tabel (`CustomNumpad.kt:50-310`, `WorkoutSetRowComponents.kt:172-360`):** Nul systemtastatur under træning, direkte stepper-knapper og hurtigt skift mellem celler.
- **Mørk-tema farvearkitektur og semantiske signaler (`Theme.kt:28-140`, `SignalPalette`):** Klar adskillelse mellem primær blå (`#4C9AFF`), aktiv navigation (`#68ABFF`) og semantisk grøn/gul/rød.
- **`TouchRole` haptisk abstraktion (`Haptics.kt:15-92`):** Enkelt og vedligeholdelsesvenligt API til haptisk feedback.
- **`Gate2Port` domænekontrakter (`Gate2Port.kt:1-130`) og SHA-256 backup-verifikation (`BackupRepository.kt:129-185`):** Høj testbarhed og sikker datahåndtering.

### Fjern (Død kode, dubletter og unødig støj)
1. **Død navigations-state `"selected_program_id"` (`TrainingProgramNavHost.kt:82-84`):** Skrives ved klik på `"Continue"` i `TrainingProgramListScreen`, men læses aldrig i `composable<Screen.WorkoutUnified>` (`TrainingProgramNavHost.kt:46-71`) eller `WorkoutSessionViewModel`. Erstat med en reel handling der åbner/starter næste træningsdag i det aktive program.
2. **Obsolet `_selectedExercise` + `RelativeStrengthCalculator`-pipeline i `AnalyticsViewModel` (`AnalyticsViewModel.kt:161, 178-179, 188-219, 438-470`):** `ProgressScreen` viser kun `BodyweightCard(weighIns = state.weighIns)` og kalder aldrig `AnalyticsEvent.SelectExercise`. Alligevel kører `AnalyticsViewModel` på hvert eneste periodeskift DB-forespørgsler for `getExercisesUsedInPeriod`, `getSession1RMProgression` og `RelativeStrengthCalculator.compute` for en usynlig øvelsesgraf. Fjern den døde pipeline fra `AnalyticsViewModel`.
3. **Døde metoder i `EditExerciseViewModel` (`EditExerciseViewModel.kt:116-140`):** `setPrimaryMuscle(muscle)` og `toggleSecondaryMuscle(muscle)` kaldes aldrig fra UI'et (som kun kalder `toggleMuscle` på `linje 91`).
4. **Død parameter `multiSelect: Boolean = false` i `IronLogFilterChip` (`ChipColors.kt:66`):** Parameteren læses aldrig i funktionens krop (`linje 60-132`); chippen tegner altid `RoundedCornerShape(50)` og flueben.
5. **Redundant `MetricHelpSheet` (`MetricHelpSheet.kt:30-92`, `AiExportSections.kt:190-245`):** Bundsheetet (`metric-help-dark.png`) gentager ord-for-ord de eksakt samme 5 titler og beskrivelser, som allerede står synligt inline på `Include metrics`-kortet i `ai-coach-studio-export-dark.png`, og har desuden to luk-knapper (`X` i top + `"Close"` i bund). Fjern `?`-knappen og `MetricHelpSheet`.
6. **Dobbelt bekræftelse ved sletning af øvelse under træning (`ExerciseGridCard.kt:185-193` vs. `WorkoutCalendarScreen.kt:189-201`):** Sletning af en øvelse i et aktivt pas har allerede en 5-sekunders `"Exercise deleted — Undo"` snackbar (`WorkoutSessionViewModel.kt:1591-1635`), men viser alligevel først en modal `IronLogConfirmDialog("Delete exercise?")` i strid med `DESIGN.md:283` ("Ingen modale bekræftelsesdialoger under aktiv træning"). Fjern dialogen og behold Undo-snackbaren.
7. **Dobbelt `"Add day"`-knap på tom `ProgramBuilderScreen` (`ProgramBuilderScreen.kt:420-456`, `program-builder-empty-light.png`):** Når et program har 0 dage, vises både `+ Add day`-tabben i `DayTabsRow` og en primær `"Add day"`-knap i `EmptyStateCompact` midt på skærmen.
8. **Dobbelt `"Finish workout"` i topbarens overflow-menu under redigering af et allerede afsluttet pas (`WorkoutCalendarScreen.kt:132-135`, `log-editing-topbar-menu-dark.png`):** Når brugeren er i `"Editing"`-mode med en grøn `"Done"`-knap direkte i topbaren, viser `⋮`-menuen stadig `"Finish workout"`.
9. **Dobbelt ankertekst `"Maximal"` + `"Max effort"` under knap `10` i `PostWorkoutSurveySheet` (`PostWorkoutSurveySheet.kt:161-172, 266-315`, `post-session-survey-selected-dark.png`):** Når `Session RPE = 10` vælges, vises både den valgte værdis label (`"Maximal"`) og skalaens højre anker (`"Max effort"`) lige under hinanden.
10. **Dobbelt advarselsikon i `BackupScreen.RestoreCard` (`BackupScreen.kt:294-317`, `backup-dark.png`):** To identiske `TriangleAlert`-ikoner (ét i en rød `48dp` cirkel og ét i gult `16dp` længere nede) i samme kort.

### Forenkl (Komplekse flows og UI-mønstre der bør strømlines)
1. **Forenkl de 3 forskellige multi-select række-mønstre til én `IronLogSelectableRow`:**
   - `QuickExercisePickerSheet.kt:340-395` (`picker-dark.png`) bruger en venstrestillet rund `CircleShape` (ligner radioknap til enkeltvalg!).
   - `ExerciseLibraryList.kt:327-401` bruger en venstrestillet `20dp` `shapes.small` firkantet checkbox.
   - `AiExportExercisePickerSheet.kt:200-235` (`ai-coach-studio-picker-dark.png`) bruger `IronLogSelectableRow` med `16dp` kant og højrestillet flueben.
2. **Forenkl `ExerciseSlotEditSheet` i Program Builder (`ProgramBuilderExerciseCard.kt:360-520`, `program-builder-slot-edit-next-reps-dark.png`):** Sheetet viser op til 4 modstridende rep- og sæt-angivelser samtidig (`Sets: 1 × 6 + 2 back-off`, `Reps: 6`, `Top set: 1 × 8`, `Back-offs: 2 × 6` og `"Sets follow the block (the block)"`). Saml recept-forhåndsvisningen i én sandhedskilde.
3. **Forenkl `PostWorkoutSurveyDialog` (`PostWorkoutSurveySheet.kt:75-106`):** Tillad direkte lukning med `×`/scrim/Back uden `"Discard metrics?"`-dialog, når brugeren ikke har indtastet noget (`!isDirty`), og lad være med at autofokusere `"Bodyweight (kg)"`-tekstfeltet ved åbning (`linje 175-199`).

---

## 3. Evaluering af Designsystemet (`Theme.kt` & `ui/components/`)

### 3.1 Farvepalet, Typografi og Højde-tokens (`Theme.kt`)
- **Styrker:**
  - `Theme.kt:28-140` definerer en stram token-struktur (`DarkBackground = #0D0F12`, `DarkSurface = #15181D`, `DarkSurfaceVariant = #1C2026`, `DarkSurfaceBright = #252A32`, `SheetContainer` = `#1C2026` dark / `#FFFFFF` light).
  - Typografien (`Theme.kt:193-276`) sætter `fontFeatureSettings = "tnum"` globalt på numeriske tekststile og definerer højde-tokens (`PrimaryCtaHeight = 52.dp`, `SecondaryActionHeight = 48.dp`, `FilterChipHeight = 36.dp`, `SetRowHeight = 48.dp`).
- **Systemiske svagheder og afvigelser fra `DESIGN.md`:**
  1. **Ingen `Haze` (glasmorfisme) i hele appen (`DS-001`, P1):** `DESIGN.md:280, 310` foreskriver `Haze` (`backdrop-filter: blur(18dp)` med `rgba(13,15,18,0.82)` i mørkt tema) på sticky topbar, rest-timer bar og bundbar, så indholdet glider ind under barerne. En søgning i kodebasen (`grep -rn "Haze\|haze" app/src/main`) giver **0 resultater**; alle barer i `ScaffoldBars.kt:61, 100` og `IronLogScaffold.kt:320-364` er fuldt opake `Surface`s.
  2. **`SelectedOutline` og `IronLogFilterChip` bruger `primary` i stedet for `navigationBlue` (`DS-002`, P2):** `DESIGN.md:107, 203` specificerer `SelectedOutline = #68ABFF` (dark) / `#0F4FB2` (light) (`navigationBlue` i `Theme.kt:78-82`) til valgte kort- og chip-kanter, men `Theme.kt:355` (`SelectedOutline`) og `ChipColors.kt:113` bruger `MaterialTheme.colorScheme.primary` (`#4C9AFF` / `#1560D0`).
  3. **`IronLogFilterChip` ignorerer `DESIGN.md:290` form-differentiering (`DS-003`, P2):** `DESIGN.md:290` kræver `pill (20dp)` for enkeltvalg og `12dp med flueben` for flervalg. `ChipColors.kt:66, 70, 107` bruger altid `RoundedCornerShape(50)` og `showSelectedCheck = true`, og parameteren `multiSelect: Boolean` er død.
  4. **Rå `.sp`-værdier uden for `ui/theme/` (`DS-004`, P2):** Overtræder `AGENTS.md` §5 pkt. 1 i 4 filer (5 steder): `IronLogRows.kt:165, 299` (`fontSize = 12.sp`), `IronLogScaffold.kt:581` (`minFontSize = 8.sp`), `ProgressScreen.kt:785` (`minFontSize = 10.sp`) og `VolumeCockpitPanels.kt:328` (`minFontSize = 14.sp`).
  5. **`SkeletonBox` tegner `1dp CardBorder` i mørkt tema (`DS-005`, P3):** `Skeleton.kt:51-52, 62` tegner `1dp` kant rundt om alle skeleton-felter i både mørkt og lyst tema, i modstrid med `DESIGN.md:276` (kantløse flader i mørkt tema).
  6. **Forbudt `FontWeight(800)` på `E1RmBadge` (`DS-006`, P2):** `ExerciseLibraryList.kt:297` bruger `FontWeight(800)`, selvom `DESIGN.md:246` fastslår, at `FontWeight.ExtraBold (800)` aldrig bruges i appen (maks. `700`).

### 3.2 Målte Kontrastfejl i Fælles Komponenter (`tools/uimeasure.py contrast`)

| Komponent | Fil:Linje | Element & Token-sammensætning | Målt Kontrast (Dark) | Målt Kontrast (Light) | Krav (WCAG / `DESIGN.md`) | Dom |
|---|---|---|---|---|---|---|
| `IndustrialStepper` | `IndustrialStepper.kt:78, 177, 240` | +/- knap-baggrund (`onSurfaceVariant @ 0.50` over `surfaceVariant` `#1C2026` / `#E6E9EE`) mod container | **2.79:1** (`#60656E` på `#1C2026`) | **2.08:1** (`#9EA3AC` på `#E6E9EE`) | ≥ 3.0:1 (WCAG 1.4.11 UI-komponent) | **FEJL (`A11Y-002`)** |
| `IndustrialStepper` (Pressed) | `IndustrialStepper.kt:135-146, 240` | `+`/`−` ikon (`#E6E8EC`) på dobbelt `pressedStateTone()` (`#828892`) i `stepper-press-dark.png` | **2.91:1** (`#E6E8EC` på `#828892`) | **3.51:1** (`#111318` på `#797F8A`) | ≥ 3.0:1 (WCAG 1.4.11) | **FEJL i Dark (`A11Y-002`)** |
| `IndustrialStepper` (Disabled) | `IndustrialStepper.kt:194-200` | Deaktiveret `+`/`−` ikon (`onSurface @ 0.25`) mod knap-baggrund (`#60656E` / `#9EA3AC`) | **2.55:1** (`#4E535B` på `#1C2026`) | **2.46:1** (`#B0B4BC` på `#E6E9EE`) | Visuel skelnelighed mellem aktiv/inaktiv | **FEJL (`A11Y-002`)** |
| `IronLogBottomSheet` | `IronLogBottomSheet.kt:134` | `SheetDragHandle` (`onSurfaceVariant @ 0.40` over `SheetContainer` `#1C2026` / `#FFFFFF`) | **2.25:1** (`#52575F` på `#1C2026`) | **1.86:1** (`#BBBEC4` på `#FFFFFF`) | ≥ 3.0:1 (WCAG 1.4.11) | **FEJL (`A11Y-003`)** |
| `LedgerRowView` (`VolumeBar`) | `LedgerRowView.kt:149-153` | Nabokontrast mellem blå `fillColor` (`#4C9AFF` / `#1560D0`) og grå `bandColor` (`#A3AAB5` / `#555D6B`) uden mellemrum | **1.22:1** (`#4C9AFF` mod `#A3AAB5`) | **1.14:1** (`#1560D0` mod `#555D6B`) | ≥ 3.0:1 mellem tilstødende datasegmenter (WCAG 1.4.11) | **FEJL (`UI-005`)** |
| `UnifiedSetRow` | `WorkoutSetRowComponents.kt:600-602` | Placeholder / gennemført sæt-tal (`onSurface @ 0.65` over `#15181D` / `#FFFFFF`) | **5.39:1** (`#9B9FA6` på `#15181D`) | **4.83:1** (`#5D5F64` på `#FFFFFF`) | ≥ 7.0:1 (`DESIGN.md:285` AAA-krav for `kg/reps/RPE`) | **Under `DESIGN.md` AAA (`A11Y-006`)** |
| `AiActionItemCard` | `AiExportSections.kt:605-645` | Diff-badge tekst (`primary`/`tertiary` på `accent @ 0.14` over `#FFFFFF`) | **7.12:1** (OK) | **4.07:1 – 4.35:1** | ≥ 4.5:1 (WCAG 1.4.3 lille tekst) | **FEJL i Light (`UI-008`)** |

---

## 4. Dybdegående Gennemgang pr. Område (A–E)

### 4.1 Område A — App-skal, Navigation & Globale Sticky Bars (`nav/IronLogScaffold.kt`, `nav/ScaffoldBars.kt`)
- **Arkitektur & Klik-flow:**
  - `IronLogScaffold.kt:95-420` styrer bundnavigation (`Today`, `Program`, `Exercises`, `Progress` — 1 klik pr. faneskift), `WorkoutLogTopBar` (`56dp`), `RestTimerBar` (`56dp` ved `1.0x`, `140dp` ved `≥ 1.5x`), `FinishWorkoutBar` (`68dp`) og `CustomNumpad` (`344dp`).
- **Kritiske fund i Område A:**
  1. **Skærmbudget-kollaps og manglende `Haze` (`UX-001`, `DS-001`, `A11Y-001`):** På `Today` sætter `IronLogScaffold.kt:364` `navPadding = innerPadding`, så indhold aldrig kan scrolle bag top- eller bundbarer. Når `RestTimerBar` + `FinishWorkoutBar` + `CustomNumpad` er åbne samtidig (`IronLogScaffold.kt:320-359`), efterlades kun `100dp` ved `1.0x`, **`5dp` ved `1.5x`** og **`-56dp` ved `2.0x`**. Når alle øvelseskort er kollapsede (`WorkoutCalendarScreen.kt:505, 634, 644`), tager 6 samtidige barer `538dp` af `640dp`.
  2. **Hviletimer-baren forsvinder ved faneskift og udløser dobbelt haptisk alarm på `Today` (`LOGIC-006`):** `IronLogScaffold.kt:100-113, 167` sætter `workoutEntry = null` når `!isOnWorkoutGraph`. Skifter brugeren til `Program`, `Exercises` eller `Progress` under en 3-minutters hvilepause, forsvinder `RestTimerBar` helt. Omvendt lytter både `IronLogScaffold.kt:187-191` og `WorkoutCalendarScreen.kt:131-135` på `timerManager.onTimerFinished` og fyrer `haptic.perform(TouchRole.ALERT)` **to gange samtidig** på `Today`.
  3. **`IronLogPrimaryButton` klipper knaptekst ved `2.0f` (`A11Y-004`):** `IronLogButtons.kt:107-110` sætter `minFontSize = MaterialTheme.typography.labelMedium.fontSize` (`12.sp`), som ved `2.0f` skalerer til `24dp` og klipper `"Apply strategy"` til `"Apply strate"` (`program-builder-custom-progression-2x-dark.png`).
  4. **Touch-target og semantik i fælles komponenter (`A11Y-002`, `A11Y-003`, `A11Y-005`):** `RowTrailingIconButton` (`IronLogRows.kt:317-323`) krymper touch-target til `40×48dp` pga. `.size(48.dp).padding(start = 8.dp)`; `BottomNavBar` (`IronLogScaffold.kt:566, 571`) læser fanenavnet op to gange i TalkBack; `IndustrialStepper.kt:98-104` venstrejusterer overskriften over en centreret stepper.

### 4.2 Område B — Today: Kalender, Aktivt Træningspas, Sæt-editor, Numpad, Rest Timer & Post-Session (`ui/screens/training/log/`)
- **Klik-tælling for kerneflows:**
  - *Start dagens planlagte pas:* **1 klik** (hvis dagens pas allerede ligger på datoen) eller **3–4 klik** via `"Import template"` → vælg program/dag (`WorkoutCalendarComponents.kt:112, 237-315`) — fordi `"Start workout"` (`linje 104`) altid starter et tomt scratch-pas!
  - *Log et forudfyldt sæt:* **1 klik** på afkrydsningsfeltet (`UnifiedSetRow` i `WorkoutSetRowComponents.kt:310`).
  - *Rediger vægt + reps + RPE og log sæt:* **4–6 klik** (tryk `kg`-celle → tast/stepper → `Next` → tast `reps` → `Next` → tast `RPE` → tryk check).
  - *Tilføj ad-hoc øvelse under træning:* **3 klik** (`+ Add exercise` → vælg øvelse(r) i `QuickExercisePickerSheet` → `"Add N"`).
  - *Afslut træningspas og gem recovery-survey:* **2–3 klik** (`"Finish workout"` i `FinishWorkoutBar` → evt. `"Log session"` i dialog ved uafsluttede sæt → `"Save metrics"` eller `×` i `PostWorkoutSurveySheet` → `"Done"` / `"Advance to Week X"` på `PostSessionFlashScreen`).
- **Kritiske fund i Område B:**
  - **Domæne & Logik:** Dagens gennemførte sæt tæller `0` i `RotationVolumeBar` under aktiv træning (`LOGIC-002`, P0); brudt First-Use og `"Start workout"`-flow (`LOGIC-003`, P1); `StraightSets`-regression kræver fejl på *alle* sæt samtidig (`LOGIC-004`, P1); `DoubleProgression` gemmer aldrig `targetReps` i `program_exercise_slots`, viser ikke rep-progression på `PostSessionFlashScreen` og blokerer vægtøgning ved `rpe == null` (`LOGIC-005`, P1); `WorkoutTimerService` sletter hviletimerens deadline ved swipe fra Recents og ved `AUDIOFOCUS_LOSS` (`LOGIC-007`, P1); `calculateLoadSuggestion` bruger all-time PR (`maxOf(lastE1RM, historicalBest1RM)`) og rå `planned.targetRpe` (`LOGIC-008`, P1); numpad `+`/`−` ignorerer `suggestedWeight` når `set.weight == 0.0` og hopper fra `"80"` til `"2.5 kg"` (`LOGIC-009`, P1); `"Last <weight>×<reps>"` skjules når `targetRx == null` (`LOGIC-010`, P1); `RotationCalculator` mangler `!it.scheduledDate.isAfter(today)` og matcher `dayType` på navn fremfor `dayId` (`LOGIC-016`, P2); `ExerciseNotesSheet.kt:93-112, 265` gemmer også ved tryk på `X` og bruger `LocalDate.now()` (`LOGIC-019`, P2/P3).
  - **UX & UI:** 3 modale bekræftelsesdialoger under aktiv træning trods `DESIGN.md:283` (`UX-002`, P1); `PostWorkoutSurveyDialog` viser altid `"Discard metrics?"` selv når intet er indtastet, autofokuserer `"Bodyweight (kg)"` og dublerer `"Maximal"`/`"Max effort"` (`UX-003`, P1); `UnifiedSetRow` klipper `"set 2 · 85%"` til `"set 2 · 85"` ved `1.3f` og lader `NextSetMarkerDot` overlappe teksten (`UI-001`, P1); `NextSessionCard` på `PostSessionFlashScreen` trunkerer `"Triceps Pushdown"` til `"Triceps Push..."` og har ujævn bund-spacing (`UI-002`, P1); kollapset `ExerciseGridCard` klipper `@8.5` i `"100×8 ... · Straight sets"` (`UI-009`, P2); `"✓ Done"`-chip i sæt-slettetilstand bruger destruktiv rød `errorContainer` (`UI-010`, P2); `"Finish workout"` vises stadig i `⋮`-menuen under `"Editing"` på et afsluttet pas (`UX-006`, P2).

### 4.3 Område C — Program List, Program Builder, Progression & Volume Cockpit (`ui/screens/training/program/`, `ui/screens/training/volume/`)
- **Klik-tælling for kerneflows:**
  - *Åbn og rediger et eksisterende program:* **2 klik** (`⋮` på programkortet i `TrainingProgramListScreen.kt:564` → `"Edit program"`), fordi selve programkortet (`linje 489-611`) **ikke er klikbart** (`UX-007`, P2)!
  - *Aktivér første program og start træning:* **3 klik** (`"Activate"` → `"Switch"` i unødig advarselsdialog → `"Continue"`), hvorefter brugeren strander på `Today` med `"Nothing planned"` pga. død `"selected_program_id"` (`LOGIC-003`, P1).
  - *Rediger sæt/reps/kg/RPE på et slot i Program Builder:* **2–5 klik** (tryk på slot-række → tryk på felt i `ExerciseSlotEditSheet` → tast på `CustomNumpad` → `Next` / `Done`).
  - *Juster muskelmål i Volume Cockpit:* **3–4 klik** (`Edit targets` → `+`/`−` på muskel i `MuscleTargetEditorSheet` → `"Save targets"`).
- **Kritiske fund i Område C:**
  - **Domæne & Logik:** `BlockWeekSync.targetsFor` og `withSetsFromStrategy` konverterer back-off sæt til 100%-vægt topsæt i uger med `backoffSets == 0` (`LOGIC-001`, **P0**); `ProgramBuilderViewModel.onNumpadNext()` bruger rækkefølgen `SETS → WEIGHT → REPS → RPE` mod UI'ets `Sets → Reps → kg → RPE` og hopper ind i låste felter (`LOGIC-011`, P1); `ExerciseSlotEditSheet` viser selvmodsigende rep-tal og teksten `"Sets follow the block (the block)"` (`UX-004`, P1); `VolumeCockpitScreen` i Deload-uge melder `"⚠ 0 muscles in band"` / `"Under band · 0 sets"` på alle 11 muskler (`LOGIC-012`, P1); `SupplierSetEditorSheet` frakobler lydløst `BLOCK_DEFAULT`/`HIT_STANDARD` til `CUSTOM` og ødelægger `isBackoffSlot` ved `1` sæt (`LOGIC-013`, P1); 4 kald til `computeEffectiveTarget` glemmer `rotationDays` (`LOGIC-014`, P1); `MuscleTargetEditorSheet` gemmer `Switch` øjeblikkeligt uden om `"Cancel"` og låser `FOREARMS` (`seed = 0`) til `2..36` (`LOGIC-017`, P2); `CustomProgressionBottomSheet` tvinger `backoffSetCount >= 1` (`LOGIC-018`, P2).
  - **UI & Large-Font:** `CustomProgressionBottomSheet` klipper `"75%"`, `"Back-offs"` og `"Apply strate"` ved `2.0x` (`UI-003`, P1); `+ Create program` FAB dækker `"Activate"`-knappen og korttekst ved `1.3x`/`2.0x` (`UI-004`, P1); `VolumeBar` har kun `1.22:1` / `1.14:1` kontrast mellem `fillColor` og `bandColor` og bruger identisk farve til `bandColor` og `overFillColor` (`UI-005`, P1); `MuscleTargetEditorSheet` trunkerer `"Should..."` og `"Baseline 20 · this ..."` ved `1.3x` (`UI-006`, P1); `DayTabsRow` efterlader kun `~107dp` til dag-fanerne ved `2.0x` så `"✓ Upper A"` klippes (`UI-007`, P1); `CycleStrip` trunkerer `"Accumulation · Week 1/4 · Cycl..."` allerede ved `1.0x` (`UI-011`, P2); `BlockDefaultCard` trunkerer `"Week 2 of 4"` til `"Week ..."` på `360dp` (`UI-012`, P2).

### 4.4 Område D — Exercises: Øvelsesbibliotek, Søg/Filter, Opret/Rediger & Brand-varianter (`ui/screens/training/exercises/`)
- **Klik-tælling for kerneflows:**
  - *Find øvelse med filter:* **1–2 klik** (tryk muskel-/udstyrs-chip eller søgefelt).
  - *Se/rediger brand-variant i en `VariantGroup` (`Lat Pulldown`):* **2–3 klik** (tryk på gruppen eller `⋮` → `BrandPickerBottomSheet` → tryk `⋮` på variant → `"Edit"`).
  - *Opret ny øvelse:* **4–5 klik** (`+ Create exercise` FAB → indtast navn → vælg udstyr → vælg primær/sekundær muskel → `"Create exercise"`).
- **Kritiske fund i Område D:**
  - `ActualRepPrCalculator` overskriver `E1RmBadge` i `ExerciseLibraryViewModel.kt:132-139` med laveste rep-tal uanset vægt (`LOGIC-008`, P1).
  - Takket venstrekant (`50px` / `18.2dp` indrykning) på alle ikke-favoritøvelser i `ExerciseLibraryList.kt:269-286, 447-460`, fordi en tom `14.dp` stjerne-boks + `4.dp` spacer altid reserveres foran `RowTitle` men ikke foran undertitlen (`UI-008`, P1).
  - `VariantGroup`-øvelser (`2+` brands) mister deres `E1RmBadge` i både `FlatVariantGroupRow` (`ExerciseLibraryList.kt:119-130, 405-461`) og `BrandPickerBottomSheet` (`BrandPickerBottomSheet.kt:163-188`, `brand-picker-dark.png`) (`LOGIC-015`, P1).
  - Modstridende sletteregler og dialogtekster: `ExerciseLibraryList.kt:244-262` og `BrandPickerBottomSheet.kt:294-312` tillader sletning af **alle** øvelser (inkl. standardøvelser) med teksten `"Historical logs will be preserved"`, mens `EditExerciseScreen.kt:111, 153-165` kun tillader sletning af `originalIsCustom` og advarer `"This cannot be undone"` (`UX-005`, P1).
  - `MuscleGroupHeader` (`ExerciseLibraryList.kt:71-76`, `exercise-library-dark.png`) tæller underliggende brand-varianter (`Back · 3 exercises`), selvom kortet kun viser 2 rækker (`UX-008`, P2).
  - `FlatVariantGroupRow` bruger `Icons.Default.MoreVert` (`⋮`) med `contentDescription = "Options"` til at åbne `BrandPickerBottomSheet` i stedet for en chevron (`UX-008`, P2).
  - To konkurrerende primære blå CTA-knapper på fejl- og nul-resultat-skærme (`"Try again"` / `"Clear filters"` + `"+ Create exercise"` FAB i `exercise-library-load-failed-dark.png` og `exercise-library-no-match-dark.png`, `ExerciseLibraryScreen.kt:160-165, 295-303`) (`UX-009`, P2).
  - `EditExerciseViewModel.toggleMuscle` (`EditExerciseViewModel.kt:91-114`) tvangsforfremmer en sekundær muskel til primær ved fravalg af primær muskel (`UX-010`, P2).
  - `IronLogScaffold.kt:397-408` viser stadig bundnavigationen under modal batch-tilføjelse (`isBatchAddMode = true`) (`UX-011`, P2).

### 4.5 Område E — Progress, AI Coach Studio, Settings & Backup (`ui/screens/analytics/`, `ui/screens/settings/`, `ui/screens/backup/`)
- **Klik-tælling for kerneflows:**
  - *Skift analyseperiode på `Progress`:* **1 klik** (`4W`, `12W`, `6M`, `1Y`).
  - *Eksportér træningsdata til AI Coach fra `Progress`:* **2 klik** (`"Ask the coach about this period"` → `"Copy"` / `"Open in…"`).
  - *Importér AI-ændringer:* **3 klik** (skift til `"Import AI Coaching"` → `"Paste from clipboard"` → `"Apply N adjustments"`).
  - *Eksportér eller gendan backup:* **2–3 klik** (Settings/TopBar → `"Backup & Restore"` → `"Export backup"` eller `"Select backup file"` → bekræft i dialog).
- **Kritiske fund i Område E:**
  - **Progress (`ProgressScreen.kt`, `AnalyticsViewModel.kt`):**
    1. `ActualRepPrCalculator` viser et let single-sæt (`60 kg × 1`) som `"top set"` på `Key lifts` i modstrid med rækkens e1RM og sparkline (`LOGIC-008`, P1).
    2. To forskellige PR-definitioner på samme skærm (`KeyLiftRow.isPr` kræver historik *før* tidsvinduet, mens `PersonalRecordsCard` bruger `PrCalculator.findPrs`), og testfixturen i `ProgressScreenScreenshotTest.kt:191-200` (`progress-key-lift-pr-dark.png`) sætter `isPr = true` på `Bench Press` samtidig med `recentPrs = emptyList()` (`"No PRs recorded in period"`) (`LOGIC-014` / `TEST-001`, P1).
    3. `KeyLiftPickerSheet` (`AnalyticsViewModel.kt:370-372`, `KeyLiftPickerSheet.kt:85, 97`, `progress-keylift-picker-dark.png`) indlæser kun øvelser med loggede sæt (`getAllUsedExerciseIds()`), viser den falske tom-tekst `"No exercises in your library yet"` for nye brugere, og strækker et 4-rækkers sheet til fuld skærmhøjde (`55%` tomt) pga. `Modifier.weight(1f)` (`UX-005` / `UI-013`, P1).
    4. Ved `2.0x` (`shell-progress-2x-dark.png`) klippes `"Bodyweight"` til `"Bodyweig"`, `"e1RM · change over 12 weeks"` til `"e1RM · change over"`, og `"Ask the coach about this period"` til `"Ask the coach about th..."` (`UI-007`, P1).
  - **AI Coach Studio (`AiExportScreen.kt`, `AiExportViewModel.kt`, `AiReportEngine.kt`):**
    1. `AiReportEngine.kt:377, 390` skriver `"assumes RPE10"` på sæt uden RPE, selvom `OneRMCalculator.estimate1RM` (`OneRMCalculator.kt:16`) regner med `DEFAULT_RPE = 8f` (`LOGIC-010`, P1).
    2. `ProgressScreen.kt:272-276` sender `26` og `52` uger (`minusWeeks(26/52)`) til `AiExportViewModel`, mens `PeriodPresetsRow` tjekker `minusMonths(6)` / `minusYears(1)`, så `6M` og `1Y` fra `Progress` lander på `"Custom"` i `AI Coach Studio` med en anden startdato end `ProgressScreen` (`LOGIC-014`, P1).
    3. `AiExportViewModel.applySelectedActions` overskriver **alle** slots med samme `exerciseId` i programmet ved `AdjustTarget` (fordi `AdjustTarget` i `AiPatchDomain.kt` mangler `slotId`) (`LOGIC-015`, P1).
    4. `MetricHelpSheet` (`metric-help-dark.png`) duplikerer 1:1 teksten fra `Include metrics` (`UX-006`, P1).
    5. `StudioTabSelector` klipper `"Import AI Coaching"` mod rammen ved `1.3x` (`ai-coach-studio-export-large-font-dark.png`), `AiImportSection` indlejrer indrammede `AiActionItemCard`s i et `IndustrialSectionCard` mod `DESIGN.md:305, 313`, `AiActionItemCard` mangler `ToggleableState` i semantiktræet (`AiExportSections.kt:554`), og `"Clear all"` i `AiExportExercisePickerSheet` bruger rød `error`-farve + destruktiv dialog til en ikke-destruktiv filter-nulstilling (`UI-008`, `A11Y-005`, P1/P2).
  - **Settings & Backup (`SettingsScreen.kt`, `BackupScreen.kt`):**
    1. `"Beep when rest ends"` og `"Duck music when rest ends"` i `SettingsScreen.kt:146-201` mangler række-`onClick`/`toggleable`, så kun `Switch`-kontrollen kan rammes, og TalkBack læser titlen to gange (`A11Y-005`, P2).
    2. `IronLogSettingRow.kt:76` trunkerer `"Used when an exercise has no own rest"` ved `1.3x` (`settings-large-font-dark.png`), og `BackupScreen.kt:294-317` viser to `TriangleAlert`-ikoner i samme kort (`UI-014`, P2).

### 4.6 Tværgående Domænekonsistens (§4.3)

#### Tabel A: Muskelvolumen på tværs af skærme
| Dimension | Today (`RotationVolumeBar`) | Program Builder (`VolumeRotationCard`) | Volume Cockpit (`CycleStrip` + `VolumeLedger`) | Progress (`Hard sets` KPI) | AI Coach (`AiExportDataLoader` + `AiReportEngine`) |
|---|---|---|---|---|---|
| **Kilde (`fil:linje`)** | `WorkoutSessionViewModel.kt:593-678`, `AnalyticsRepository.kt:269-305`, `AnalyticsDao.kt:12-36` | `ProgramBuilderVolumeSummary.kt:19-68`, `PlannedVolumeCalculator.kt:26-85` | `VolumeCockpitViewModel.kt:43-253`, `PlannedVolumeCalculator.kt:26-85`, `VolumeCockpitScreen.kt:223-225` | `AnalyticsViewModel.kt:223-237` | `AiExportDataLoader.kt:145-179, 251`, `AiReportEngine.kt:202-280` |
| **Primær vs. sekundær muskel** | Kun `primaryMuscles` (`1:1`). `secondaryMuscles` = `0`. | Kun `primaryMuscles` (`1:1`). `secondaryMuscles` = `0`. | Kun `primaryMuscles` (`1:1`). `secondaryMuscles` = `0`. | Tæller `1` pr. gennemført `SetInput`-række (uanset antal primære muskler). | `primaryMuscles` = `1.0`, `secondaryMuscles` = `0.5` (`+N.N sec` separat). |
| **Fler-muskel basisløft (`Squat` = `QUADS + GLUTES`)** | Viser pr. muskel. | **Dobbelt-tælling i total:** `totalPlanned = ledger.sumOf { it.planned }` (`3` sæt Squat = `6` i total). | **Dobbelt-tælling i KPI:** `totalPlanned = s.rows.sumOf { it.planned }` (`3` sæt Squat = `6` i `Planned / target`). | Tæller unikke sæt (`3` sæt Squat = `3` hard sets). | Viser pr. muskel. |
| **Fallback ved tom `primaryMuscles`** | **INKONSISTENT:** DB-query falder tilbage til `CORE`, men `musclesWithDayVolume` (`WorkoutSessionLogic.kt:41`) mangler `.ifEmpty { listOf(CORE) }`, så `CORE` filtreres væk! | `.ifEmpty { listOf(CORE) }` (`PlannedVolumeCalculator.kt:71`). | `.ifEmpty { listOf(CORE) }`. | N/A | **Mangler fallback:** `AiExportDataLoader.kt:169` giver `0` sæt ved tom `primaryMuscles`. |
| **Tomme træningsdage (`!isRestDay` uden øvelser)** | Tælles **med** i `trainingDays` (`WorkoutSessionViewModel.kt:609, 736`). | Filtreres **væk** via `.withoutEmptyDays()` (`ProgramBuilderVolumeSummary.kt:45`). | Filtreres **væk** via `.withoutEmptyDays()` (`VolumeCockpitViewModel.kt:65, 76, 248`). | N/A | Tælles **med** (`AiExportDataLoader.kt:375`). |
| **Rotations-skalering af mål (`rotationDays`)** | Skalerer med `window.lengthDays`, **men:** (1) ved `program == null` nulstilles `_rotationWindow` ikke (`linje 595`); (2) `WorkoutSessionLogic.kt:13-19` glemmer `rotationDays`! | **FEJL:** `ProgramBuilderViewModel.kt:154` kalder `computeEffectiveTarget` **uden** `rotationDays` (altid 7d), mens `ProgramBuilderVolumeSummary.kt:52` bruger `rotationDays`! | Skalerer korrekt med `rotationDays`. | N/A | **INKONSISTENT:** `AiReportEngine.kt:252` bruger `data.windowDays`, men `AiExportDataLoader.kt:251` glemmer `rotationDays`! |
| **Igangværende pas & Deload (`RPE < 7.0`)** | **P0-FEJL:** `AnalyticsDao.kt:29` kræver `pw.isCompleted = 1`, så igangværende sæt på `Today` tæller `0`! | Deload-slots (`RPE 6.5 < 7.0`) tæller `0` planlagte sæt mod et `0.50×`-skaleret mål. | **P1-FEJL:** Deload giver `0` planlagte sæt mod `0.50×` mål → `"⚠ 0 muscles in band"` (`volume-cockpit-deload-dark.png`). | Kun `pw.isCompleted = 1` og `(rpe ?: 8f) >= 7.0f`. | Kun `pw.isCompleted = 1` og `(rpe ?: 8f) >= 7.0f`. |

#### Tabel B: PR og e1RM på tværs af skærme
| Dimension | Today (Kort `PR`-badge & `PostSessionFlashScreen`) | Exercises (`ExerciseLibrary` `E1RmBadge`) | Progress (`Key lifts` & `New records`) | AI Coach (`AiReportEngine`) |
|---|---|---|---|---|
| **Kilde (`fil:linje`)** | `WorkoutSessionLogic.kt:116-147`, `WorkoutSessionFinish.kt:103-131`, `OneRMCalculator.kt:13-22` | `ExerciseLibraryViewModel.kt:132-139`, `ActualRepPrCalculator.kt:8-25`, `ExerciseLibraryList.kt:289-305` | `AnalyticsViewModel.kt:285-335, 400-435`, `ActualRepPrCalculator.kt:8-25`, `PrCalculator.kt:35-76` | `AiExportDataLoader.kt:238-280`, `AiReportEngine.kt:370-396` |
| **Formel & manglende RPE** | Brzycki med RIR (`OneRMCalculator.estimate1RM`): `effort = rpe ?: 8.0f` (+2 RIR). Men `OneRMCalculator.estimateLoad` (`linje 28`) antager **RPE 10** (0 RIR) når `targetRpe == null`! | **P1-FEJL:** `ExerciseLibraryViewModel.kt:132-139` bruger `ActualRepPrCalculator.calculate` (laveste reps først!) og beregner derefter `estimate1RM` kun på dette ene sæt! Og `VariantGroup`-rækker viser slet ingen `E1RmBadge`. | **3 forskellige regler på samme skærm:**<br>1. `Key lifts` e1RM + sparkline: `OneRMCalculator.estimate1RM` (`rpe ?: 8f`).<br>2. `Key lifts` `"top set X × Y"`: `ActualRepPrCalculator` (**laveste reps først!**).<br>3. `New records`: `PrCalculator.findPrs` (vægt-PR ved `<=` reps). | Bruger `OneRMCalculator.estimate1RM` (`rpe ?: 8f`), men **skriver i prompten `"assumes RPE10"`** (`AiReportEngine.kt:377, 390`) og skjuler e1RM for `reps in 1..4` når `rpe == null`! |
| **Krav om tidligere baseline før PR** | Kræver `historicalMax > 0.0` (`WorkoutSessionFinish.kt:116`) — første gang en øvelse trænes er ikke PR. | Viser altid badge når `> 0.0`. | **INKONSISTENT:** `KeyLiftRow.isPr` (`AnalyticsViewModel.kt:322`) kræver `bestBeforeWindow > 0.0`, mens `PrCalculator.findPrs` (`New records`) tæller første gang en øvelse trænes som PR! | `PrCalculator` i `PR HIGHLIGHTS`. |
| **Afrunding & typografi** | `formatComputedKg`: `%.1f` (`125.0 kg`). | `%.1f` (`120.0 e1RM`) med forbudt `FontWeight(800)` (`ExerciseLibraryList.kt:297`). | `Key lifts` hovedtal: **`%.0f` (`125 kg`)** med `FontWeight(650)`, mens delta bruger **`%.1f` (`+5.0 kg`)** (`ProgressScreen.kt:874-878`). | `formatComputedKg`: `%.1f` (`125.0 kg`). |

### 4.7 Første brug (tom database) & Afbrudt træning (Process Death / App-kill)
- **Første brug (`MyMenuApp.kt:19-21`, `DataSeeder.kt:14-24`, `WorkoutCalendarComponents.kt:75-115`):**
  1. `DataSeeder` seeder 7 programmer med `isActive = false`. På `Today` (`log-today-empty-dark.png`) mødes den nye bruger af måne-ikonet og `"Nothing planned / This is a rest day in your 7-day rotation."` — selvom intet program er aktivt.
  2. Trykker brugeren `"Activate"` på sit første program under `Program`, spørger dialogen `"Switch active program? / Future planned workouts from the previous program will be removed."` (`TrainingProgramListScreen.kt:202-204`).
  3. Trykker brugeren derefter `"Continue"` på det aktiverede programkort, sætter `TrainingProgramNavHost.kt:84` `"selected_program_id"` i `savedStateHandle` (som aldrig læses) og sender brugeren tilbage til `"Nothing planned / This is a rest day..."` på `Today`, hvor `"Start workout"` åbner et tomt scratch-pas i stedet for programmets Dag 1.
- **Afbrudt træning (`WorkoutSessionViewModel.kt`, `TimerManager.kt`, `WorkoutTimerService.kt`):**
  - *Overlever process death (Room + DataStore):* `PlannedWorkout`, `PlannedExercise`, gennemførte/bekræftede `SetInput`-rækker og `sessionStartTime`.
  - *Går tabt ved process death / swipe fra Recents:*
    1. **Hviletimer (`WorkoutTimerService.kt:235, 261-265`, `MyMenuApp.kt:25`):** Swipe fra Recents kalder `onTaskRemoved` → `timerManager.stopTimer()`, som **sletter `timer_deadline_ms` i DataStore** (`TimerManager.kt:150`). Ved system-kill (`START_NOT_STICKY`) fyrer `TimerManager.init` desuden `onTimerStart` *før* `MyMenuApp.onCreate` har sat sit callback, så foreground-servicen aldrig genstartes.
    2. **Post-Session Flash Screen & Recovery Survey (`WorkoutSessionFinish.kt:75-184`):** `pw.isCompleted = 1` skrives straks til Room, mens `isSessionFinished` og `sessionSummary` kun ligger i RAM. Dør processen på `PostSessionFlashScreen`, mister brugeren PR-skærmen, recovery-surveyen og `"Advance to Week X"`-knappen.
    3. **Åbent numpad-input (`_activeInput`), åbne øvelsesnoter (`ExerciseNotesSheet.kt:95` bruger `remember` i stedet for `rememberSaveable`), manuelt udfoldet øvelseskort (`WorkoutCalendarScreen.kt:151` bruger `remember`) og 5-sekunders Undo ved sletning af øvelse (`WorkoutSessionViewModel.kt:1599` skriver `isDeleted = 1` straks til Room).**

---

## 5. Træningsergonomi ("Træt hjerne") & Tilgængelighed (WCAG)

### 5.1 Enhåndsbetjening, Svedige Fingre & Touch Targets
- **Positive træningsergonomiske træk:** `CustomNumpad` ligger fast i bunden (`344dp`) i optimal tommelfingerzone; sæt-rækkens celler er `48dp` høje (`SetRowHeight = 48.dp`).
- **Ergonomiske brud under træning:**
  1. **Numpad `+`/`−` starter fra `0.0` på forudfyldte forslag (`LOGIC-009`, P1):** Når et sæt viser et gråt vægtforslag (f.eks. `"80"` fra `suggestedWeight` mens `set.weight == 0.0`), og en træt løfter trykker `+` på numpad'en for at øge til `82.5 kg`, læser `adjustActiveValueByStep` (`WorkoutSessionInput.kt:200-226`) `0.0` og sætter vægten til **`2.5 kg`**.
  2. **Under-minimum touch targets (< `48×48dp`):**
     - `RowTrailingIconButton` (`IronLogRows.kt:317-323`): `.size(48.dp).padding(start = 8.dp)` gør det klikbare areal **`40×48dp`**.
     - `ProgressionPresetTag` (`ProgressionPresetTag.kt:26-45`): kun **`24dp` høj** (`padding(vertical = 3.dp)` om `labelSmall`).
     - `SettingsScreen.kt:146-201`: Hele rækken for `"Beep when rest ends"` og `"Duck music when rest ends"` er ikke klikbar — brugeren skal ramme selve `Switch`-komponenten til højre.

### 5.2 Kognitiv Belastning ("Træt hjerne") & Skærmbudget
- Under et aktivt træningspas med ét udfoldet kort og åben `CustomNumpad` + `RestTimerBar` + `FinishWorkoutBar` er **`82%` af skærmen (`524dp` af `640dp`) dækket af faste barer** ved `1.0x`, og over **`99%` (`635dp` af `640dp`) ved `1.5x`**, fordi `FinishWorkoutBar` (`68dp`) ikke skjules mens numpad'en er åben (`IronLogScaffold.kt:320-359`).
- Brugeren mødes af **3 modale dialoger** under aktiv træning (`"Delete exercise?"`, `"Leave this session?"`, `"N sets not logged"`) i strid med `DESIGN.md:283`, samt en tvungen `"Discard metrics?"`-dialog på `PostWorkoutSurveySheet` selv når intet er indtastet (`PostWorkoutSurveySheet.kt:75-106`).

### 5.3 Tilgængelighed: Large-Font (`1.3f` / `2.0f`) & TalkBack Semantik
- **Systematisk tekstklipning ved `1.3f` og `2.0f`:**
  - Ved `1.3f`: `"set 2 · 85%"` klippes til `"set 2 · 85"` og overlapper den blå prik (`workout-set-row-backoff-large-font-dark.png`); `"Shoulders"` trunkeres til `"Should..."` og blok-målet forsvinder i `"Baseline 20 · this ..."` (`muscle-target-20-large-font-dark.png`); `+ Create program` FAB dækker `"Activate"`-knappen (`program-list-populated-large-font-dark.png`); `"Import AI Coaching"` støder ind i tab-rammen (`ai-coach-studio-export-large-font-dark.png`); `"Used when an exercise has no..."` trunkeres i Settings (`settings-large-font-dark.png`).
  - Ved `2.0f`: `"Apply strategy"` klippes til `"Apply strate"` og `"75%"` til `"5%"` (`program-builder-custom-progression-2x-dark.png`); `"Bodyweight"` klippes til `"Bodyweig"` og `"e1RM · change over 12 weeks"` til `"e1RM · change over"` (`shell-progress-2x-dark.png`); `"✓ Upper A"` klippes i `DayTabsRow` (`program-builder-header-large-font-dark.png`); `@8.5` forsvinder i `"100×8 ... · Straight sets"` (`workout-session-collapsed-2x-dark.png`).
- **TalkBack / Semantik-fejl (`A11Y-005`):**
  1. `BottomNavBar` (`IronLogScaffold.kt:566, 571`): sætter `contentDescription = destination.label` på både forældre-`Column` (`mergeDescendants = true`) og på den indre `Text`, så skærmlæseren læser `"Today, Today"`.
  2. `UnifiedSetRow` afkrydsningsfelt (`WorkoutSetRowComponents.kt:333-358`): sætter `contentDescription = "Log set"` på den klikbare `Box` og `contentDescription = cellValueLabel` på barnet `SetStatusShape`.
  3. `AiActionItemCard` (`AiExportSections.kt:554, 568-570`): bruger `.clickable(role = Role.Checkbox)` med `Checkbox(onCheckedChange = null)`, hvilket efterlader kortet helt uden `ToggleableState` (`Checked`/`Unchecked`).
  4. `SettingsScreen.kt:153-172, 181-200`: sætter duplikeret `contentDescription` på `Switch` uden `Modifier.toggleable` på rækken.
  5. `FlatVariantGroupRow` (`ExerciseLibraryList.kt:450`): favoritstjernen har `contentDescription = null` (modsat `"Favorite"` i `ExerciseLibraryRow` på `linje 274`).

---

## 6. Samlet Prioriteret Problemregister

### 6.1 Oversigtstabel (Alle verificerede fund sorteret efter P0 → P1 → P2 → P3)

| ID | Prio | Kategori | Goldens | Fil:Linje | Problem | Konkret anbefaling | Omfang |
|---|---|---|---|---|---|---|---|
| `LOGIC-001` | **P0** | `LOGIC` | Ingen (runtime/builder) | `BlockWeekSync.kt:31-39`, `ProgramBuilderModel.kt:245-253` | Konverterer tidligere back-off sæt til 100%-vægt topsæt (`1 + backoffSetCount`) når et `BLOCK_DEFAULT`-slot skifter til en uge med `backoffSets == 0` (`INT W3`, `PEAK W1–W3`, `DELOAD W1`), i modstrid med `PlannedVolumeCalculator.kt:106-111` (`1` sæt). | Sæt `sets = if (strategy is TopSetBackoff) 1 + strategy.backoffSetCount else 1` (eller lad `withSetsFromStrategy` returnere `1` når en `isBackoffSlot` skifter til `StraightSets` fra blokken). | S |
| `LOGIC-002` | **P0** | `LOGIC` | Ingen (live DB-flow) | `AnalyticsDao.kt:12-36`, `WorkoutSessionViewModel.kt:598-678` | `AnalyticsDao.getCompletedSetsForPeriod` kræver `pw.isCompleted = 1` for datoer `>= 2026-04-23`, så gennemførte sæt i et igangværende træningspas på `Today` tæller `0` i `RotationVolumeBar` indtil hele passet afsluttes. | Inkludér gennemførte sæt fra dagens åbne pas (`pw.scheduledDate = :today AND s.isCompleted = 1`) i `RotationVolumeBar`-beregningen. | S |
| `LOGIC-003` | **P1** | `LOGIC` / `UX` | `log-today-empty-dark.png`, `workout-calendar-empty-future-dark.png` | `WorkoutCalendarComponents.kt:75-115`, `TrainingProgramNavHost.kt:81-92`, `TrainingProgramListScreen.kt:202-204` | (1) `Today` viser `"Nothing planned / This is a rest day..."` selv uden aktivt program; (2) `"Activate"` på første program viser `"Switch active program?"`; (3) `"Continue"` skriver `"selected_program_id"` som aldrig læses; (4) `"Start workout"` starter altid et tomt scratch-pas. | Læs `"selected_program_id"` på `Today` (eller start næste programdag direkte), vis kun skift-dialog når et program allerede er aktivt, og tilpas `NoWorkoutContent` efter om `activeProgram == null` eller næste dag venter. | M |
| `LOGIC-004` | **P1** | `LOGIC` | Ingen | `ProgressionEngine.kt:182, 202-225, 300-344` | `StraightSets` (`backoffSetCount == 0`) kræver i `evaluateSession`, at **samtlige** gennemførte sæt fejler på *både* `reps < targetReps` og `rpe > targetRpe`. Rammer sæt 1 målet mens sæt 2–3 fejler, returneres `HOLD` og `consecutiveFailures` nulstilles til `0`. | Evaluér `StraightSets`-regression på sidste arbejdssæt eller når `>= 50%` af arbejdssættene fejler under `targetReps` ved høj RPE. | S |
| `LOGIC-005` | **P1** | `LOGIC` / `UX` | `post-session-next-hold-dark.png` | `ProgressionEngine.kt:237-270`, `LoggingRepository.kt:553-555`, `PostSessionFlashScreen.kt:644` | `DoubleProgression`: (1) blokerer vægtøgning ved `maxReps` når `rpe == null` uden at sætte `isRpeMissing = true`; (2) gemmer kun `targetWeight` (aldrig `targetReps`) i `program_exercise_slots`; (3) viser rep-stigning som `HOLD` uden rep-tal i `NextSessionCard`; (4) mangler regression under `minReps`. | Tilføj `targetReps: Int?` til `LoggingRepository.SlotUpdate`, tillad vægtøgning ved `maxReps` når `rpe == null`, vis `weight × reps` i `NextSessionCard`, og tilføj deload ved gentagne fejl `< minReps`. | M |
| `LOGIC-006` | **P1** | `LOGIC` / `UX` | Ingen | `IronLogScaffold.kt:100-113, 167, 187-191`, `WorkoutCalendarScreen.kt:131-135` | `RestTimerBar` forsvinder ved skift til `Program`, `Exercises` eller `Progress` fordi `logViewModel` gates på `isOnWorkoutGraph`; på `Today` lytter både `IronLogScaffold` og `WorkoutCalendarScreen` på `onTimerFinished` og fyrer dobbelt `TouchRole.ALERT`. | Observér `TimerManager` globalt i `IronLogScaffold` uafhængigt af aktiv bundfane, og fjern den duplikerede `onTimerFinished`-collector i `WorkoutCalendarScreen.kt:131-135`. | S |
| `LOGIC-007` | **P1** | `LOGIC` | Ingen | `WorkoutTimerService.kt:174-177, 235, 261-265`, `TimerManager.kt:73-89, 150`, `MyMenuApp.kt:25` | `WorkoutTimerService.onTaskRemoved` (swipe fra Recents) og `AUDIOFOCUS_LOSS` kalder `timerManager.stopTimer()`, som sletter `timer_deadline_ms` i DataStore; ved process-genstart fyrer `TimerManager.init` desuden `onTimerStart` før `MyMenuApp` registrerer sit callback. | Fjern `timerManager.stopTimer()` fra `onTaskRemoved` og `AUDIOFOCUS_LOSS` (stop kun selve bip-afspilningen), og tjek `timerState.value.isRunning` i `MyMenuApp.onCreate` efter registrering af `onTimerStart`. | S |
| `LOGIC-008` | **P1** | `LOGIC` | `progress-keylifts-large-font-dark.png`, `shell-progress-2x-dark.png`, `exercise-library-dark.png` | `ActualRepPrCalculator.kt:8-25`, `AnalyticsViewModel.kt:287, 311`, `ExerciseLibraryViewModel.kt:132-139` | `ActualRepPrCalculator.calculate` vælger ubetinget `minOf { it.reps }` først og derefter højeste vægt. Et let single (`60 kg × 1`) overskriver `"top set"` på `ProgressScreen` (`Key lifts`) og `E1RmBadge` i `ExerciseLibraryScreen` over et tungt arbejdssæt (`100 kg × 8`). | Vælg sættet med højeste `OneRMCalculator.estimate1RM(set.weight, set.reps, set.rpe)` (tie-break på højeste `weight` og nyeste dato). | S |
| `LOGIC-009` | **P1** | `LOGIC` / `UX` | Ingen | `WorkoutSessionInput.kt:200-226`, `WorkoutPageBuilders.kt:165-181`, `WorkoutSessionLogic.kt:95` | (1) Numpad `+`/`−` (`adjustActiveValueByStep`) bruger `0.0` i stedet for `exWithSets?.suggestedWeight` når `set.weight == 0.0`, så `+` på placeholder `"80"` hopper til `"2.5 kg"`; (2) `calculateLoadSuggestion` bruger `maxOf(lastE1RM, historicalBest1RM)` (all-time PR) og rå `planned.targetRpe`. | Brug `set.weight.takeIf { it > 0.0 } ?: exWithSets.suggestedWeight ?: 0.0` som base i `adjustActiveValueByStep`, og basér `calculateLoadSuggestion` på seneste sessions e1RM (`lastE1RM`) samt blok-justeret `targetRpe`. | S |
| `LOGIC-010` | **P1** | `LOGIC` / `UX` | Ingen | `ExerciseGridCard.kt:272-309`, `AiReportEngine.kt:374-391`, `OneRMCalculator.kt:16, 28` | (1) I `ExerciseGridCard.kt:307` ligger `lastLine?.let { RowMeta(it) }` inde i `targetRx?.let`, så `"Last <weight>×<reps>"` skjules når `targetRx == null`; (2) `AiReportEngine.kt:377, 390` skriver `"assumes RPE10"` selvom `estimate1RM` bruger `DEFAULT_RPE = 8f` (`OneRMCalculator.kt:16`), mens `estimateLoad` (`linje 28`) bruger RPE 10. | Flyt `lastLine?.let { RowMeta(it) }` ud af `targetRx?.let` i `ExerciseGridCard.kt:307`; ret `AiReportEngine.kt:377, 390` til `"assumes RPE8"` for `reps in 1..12` og synkronisér default RPE i `OneRMCalculator.estimateLoad`. | S |
| `LOGIC-011` | **P1** | `LOGIC` / `UX` | Ingen | `ProgramBuilderViewModel.kt:509-547`, `ProgramBuilderExerciseCard.kt:420-454` | `onNumpadNext()` i Program Builder går i rækkefølgen `SETS → WEIGHT → REPS → RPE` mod UI'ets visningsrækkefølge `Sets → Reps → kg → RPE`, hopper ind i låste `SETS`-felter på `nextSlot`, og åbner låst `RPE` uden at trigge `PendingRpeCustom`. | Ret `onNumpadNext()` til `SETS → REPS → WEIGHT → RPE` og spring låste felter (`isSetsLocked` / `isBlockSynced`) over. | S |
| `LOGIC-012` | **P1** | `LOGIC` / `UX` | `volume-cockpit-deload-dark.png` | `VolumeCockpitScreen.kt:569-611`, `VolumeCockpitPanels.kt:380-405`, `Gate2Port.kt:34` | I Deload-ugen (`RPE 6.5 < 7.0`) filtrerer `Gate2Port.countedSets` alle planlagte deload-sæt til `0`, mens målene skaleres med `0.50×`, så `VolumeCockpitScreen` viser gul advarsel `"⚠ 0 muscles in band"` og `"Under band · 0 sets"` på alle 11 muskler. | Når den valgte `CycleWeek` er `BlockType.DELOAD`, vis en neutral `"Deload week · recovery intensity"`-status i `VolumeLedger` og bund-banneret i stedet for `"⚠ 0 muscles in band"`. | S |
| `LOGIC-013` | **P1** | `LOGIC` / `UX` | `volume-supplier-set-editor-dark.png` | `ProgramBuilderViewModel.kt:1127-1174` | `SupplierSetEditorSheet` (`onAdjustSlotSetsFromVolume`) frakobler lydløst `BLOCK_DEFAULT` og `HIT_STANDARD` til `CUSTOM` ved første tryk på `+`/`−` uden advarsel, og ved nedjustering til `1` sæt sættes `backoffSetCount = 0`, hvilket permanent sletter `isBackoffSlot`. | Vis en tydelig badge/advarsel før frakobling fra `BLOCK_DEFAULT`, eller bevar `TopSetBackoff(backoffSetCount = 0)` så strategitypen ikke går tabt. | M |
| `LOGIC-014` | **P1** | `LOGIC` | `progress-key-lift-pr-dark.png` | `ProgramBuilderViewModel.kt:154`, `WorkoutSessionLogic.kt:13-19`, `AiExportDataLoader.kt:251`, `ProgressScreen.kt:272-276`, `AnalyticsViewModel.kt:154-158, 322, 415` | (1) 3 kald til `computeEffectiveTarget` glemmer `rotationDays`; (2) `ProgressScreen` sender `26`/`52` uger (`minusWeeks`) til `AiExportViewModel` i stedet for `minusMonths(6)`/`minusYears(1)`, så `6M`/`1Y` bliver `"Custom"` i AI Coach; (3) `KeyLiftRow.isPr` og `PersonalRecordsCard` bruger to forskellige PR-definitioner. | Send altid `rotationFactor` med til `computeEffectiveTarget`; overfør den eksakte `windowStart..today` (eller preset-enum) fra `ProgressScreen` til `AiExportViewModel`; og foren PR-kriteriet mellem `KeyLiftRow` og `PersonalRecordsCard`. | M |
| `LOGIC-015` | **P1** | `LOGIC` / `UX` | `exercise-library-dark.png`, `brand-picker-dark.png` | `ExerciseLibraryList.kt:119-130, 405-461`, `BrandPickerBottomSheet.kt:163-188`, `AiExportViewModel.kt:640-670`, `AiPatchDomain.kt:25-40` | (1) `VariantGroup`-øvelser (`2+` brands) mister deres `E1RmBadge` i både biblioteket og `BrandPickerBottomSheet`; (2) `AiExportViewModel.applySelectedActions` opdaterer alle slots med samme `exerciseId` i programmet ved `AdjustTarget`, fordi `AdjustTarget` mangler `slotId`. | Vis max `e1RM` på `FlatVariantGroupRow` og pr. brand i `BrandPickerBottomSheet`; knytt `AdjustTarget` til `(dayId, exerciseId)` eller `slotId`. | M |
| `UX-001` | **P1** | `UX` / `DS` / `A11Y` | `shell-today-2x-dark.png`, `workout-session-collapsed-large-font-dark.png` | `IronLogScaffold.kt:320-364`, `ScaffoldBars.kt:61, 97, 100, 113-140`, `CustomNumpad.kt:53-59`, `WorkoutCalendarScreen.kt:505, 634, 644` | Ingen `Haze` på barer (`navPadding = innerPadding`), og `FinishWorkoutBar` (`68dp`) forbliver synlig mens `CustomNumpad` (`344dp`) er åben. Ved `1.5x` er der kun **`5dp`** tilbage til sæt-listen (`-11dp` efter clearance), og ved `2.0x` **`-56dp`**. Med alle kort kollapsede tager 6 samtidige barer **`538dp` af `640dp` (`84%`)**. | Skjul `FinishWorkoutBar` mens `CustomNumpad` er åben (`+68dp`), kollaps `DateStrip` under aktivt træningspas eller ved scroll (`+70–126dp`), og lad listen scrolle under glasmorfiske (`Haze`) barer jf. `DESIGN.md:280, 310`. | M |
| `UX-002` | **P1** | `UX` / `DS` | `log-incomplete-sets-dialog-dark.png` | `ExerciseGridCard.kt:185-193`, `WorkoutSessionScreen.kt:112-114, 224-236`, `WorkoutCalendarScreen.kt:470-490` | 3 modale bekræftelsesdialoger under aktiv træning (`"Delete exercise?"` trods eksisterende Undo-snackbar, `"Leave this session?"` og `"$incompleteSetCount sets not logged"`), i direkte strid med `DESIGN.md:283`. | Fjern `"Delete exercise?"`-dialogen (Undo-snackbar findes allerede i `WorkoutCalendarScreen.kt:189-201`) og `"Leave this session?"` (alt gemmes løbende i Room). | S |
| `UX-003` | **P1** | `UX` / `LOGIC` | `post-session-survey-empty-dark.png`, `post-session-survey-selected-dark.png` | `PostWorkoutSurveySheet.kt:75-106, 161-199, 266-315` | `PostWorkoutSurveyDialog` viser altid `"Discard metrics?"` ved tryk på `×`/scrim/Back selvom brugeren intet har indtastet (`!isDirty`), autofokuserer `"Bodyweight (kg)"` ved åbning, og stabler både `"Maximal"` og `"Max effort"` under knap `10`. | Tjek `isDirty` før `"Discard metrics?"` vises, fjern autofokus på `"Bodyweight (kg)"`, og skjul skala-ankrene (`"Easy"` / `"Max effort"`) eller saml dem med den valgte værdis label. | S |
| `UX-004` | **P1** | `UX` / `LOGIC` | `program-builder-slot-edit-next-reps-dark.png` | `ProgramBuilderExerciseCard.kt:364, 432, 458-460, 480-491` | `ExerciseSlotEditSheet` viser modstridende rep-tal i samme sheet (`Sets: 1 × 6 + 2 back-off`, `Reps: 6`, `Top set: 1 × 8`, `Back-offs: 2 × 6`), skriver `"Sets follow the block (the block)"` når `blockLabel == null`, og tilskriver `HIT Standard`/`Custom` back-offs til `"the block"`. | Brug `displayReps` (`nextSessionTargetReps ?: slot.targetReps`) konsistent i alle linjer i `ExerciseSlotEditSheet`, og ret forklaringsteksten når `blockLabel == null` eller strategien ikke er `BLOCK_DEFAULT`. | S |
| `UX-005` | **P1** | `UX` / `LOGIC` | `edit-exercise-delete-dialog-dark.png`, `progress-keylift-picker-dark.png`, `metric-help-dark.png` | `ExerciseLibraryList.kt:244-262`, `EditExerciseScreen.kt:111, 153-165`, `AnalyticsViewModel.kt:370-372`, `MetricHelpSheet.kt:30-92` | (1) Biblioteket og `BrandPicker` tillader sletning af alle (også seedede) øvelser med `"Historical logs will be preserved"`, mens `EditExerciseScreen` kun tillader custom øvelser med `"This cannot be undone"`; (2) `KeyLiftPickerSheet` viser kun øvelser med loggede sæt og påstår `"No exercises in your library yet"`; (3) `MetricHelpSheet` gentager 1:1 teksten fra `Include metrics`. | Ensret slettereglen (`isCustom`) og dialogteksten; lad `KeyLiftPickerSheet` vise alle øvelser fra biblioteket (med loggede øverst); og fjern `MetricHelpSheet`. | M |
| `UI-001` | **P1** | `UI` / `A11Y` | `workout-set-row-backoff-large-font-dark.png`, `workout-set-row-backoff-2x-dark.png` | `WorkoutSetRowComponents.kt:76-83, 193-235` | Ved `1.3f` (`SetLabelColumnWidth = 72.dp`, `SetLabelWrapFontScale = 1.5f`) overlapper `NextSetMarkerDot` (`x = 60..76px`) venstre kant af `"Back-off"` / `"set 2 · 85 %"`, og `"%"` klippes helt væk (`"set 2 · 85"`), i strid med `PRODUCT.md:45`. Ved `2.0f` brydes etiketten over 5–6 linjer. | Giv `NextSetMarkerDot` dedikeret plads uden overlap, aktivér `autoSize` eller 2-linjers layout allerede ved `fontScale > 1.0f`, og forkort evt. undertitlen til `"85%"`. | S |
| `UI-002` | **P1** | `UI` / `UX` | `post-session-next-regress-dark.png`, `post-session-dark.png` | `PostSessionFlashScreen.kt:212-265, 607-653` | I `NextSessionCard` ligger øvelsesnavn, strategi-tag, målvægt og verdict-badge på én række, hvilket efterlader `~108dp` til navnet og trunkerer `"Triceps Pushdown"` til `"Triceps Push..."`. Desuden mangler `12dp` afstand mellem sektionerne under stat-gridden, og nederste kort klippes mod sticky-footeren. | Læg øvelsesnavn og verdict-badge på linje 1 og strategi-tag + ny målvægt på linje 2 i `NextSessionCard`, og brug `Arrangement.spacedBy(12.dp)` + korrekt bund-padding i `PostSessionFlashScreen`. | S |
| `UI-003` | **P1** | `UI` / `A11Y` | `program-builder-custom-progression-2x-dark.png` | `CustomProgressionBottomSheet.kt:145-148, 203-214, 272, 374-403`, `IronLogButtons.kt:107-110` | Ved `2.0f` klippes `"75%"`-chippen i venstre kant til `"5%"`, `"Back-offs"` knækkes til `"Back-o\nffs"` i en `80.dp` kolonne og klippes lodret af footeren, og `"Apply strategy"` klippes til `"Apply strate"` fordi `minFontSize = 12.sp` skalerer med `fontScale` til `24dp`. | Divider `minFontSize` med `fontScale` i `IronLogButtons.kt:108, 170` (eller stack footer-knapper ved `>= 1.7f`), skift `PreviewRow` til `Column` ved `>= 1.5f`, og brug `scrollAwareFadeEdges` på chip-rækken. | S |
| `UI-004` | **P1** | `UI` / `A11Y` | `program-list-populated-large-font-dark.png`, `program-list-status-pills-large-font-dark.png` | `TrainingProgramListScreen.kt:254-294, 305-315, 525-545` | På `Program`-fanen dækker den svævende `+ Create program` FAB `"Activate"`-knappen og kortteksten på nederste synlige kort ved `1.3f` og `2.0f`, og `"Last trained 3d ago"` klippes i højre kant til `"Last trained 3d"` ved `2.0f`. | Skift metadata-rækken (`linje 525`) til `FlowRow` (så `"Last trained 3d ago"` kan bryde på egen linje), og kollaps FAB eller placér handlingen i topbaren/bund-padding så kort aldrig dækkes. | S |
| `UI-005` | **P1** | `UI` / `A11Y` / `DS` | `volume-cockpit-fit-dark-large-font.png` | `LedgerRowView.kt:149-153` | I `VolumeBar` er nabokontrasten mellem blå `fillColor` (`#4C9AFF` / `#1560D0`) og grå `bandColor` (`#A3AAB5` / `#555D6B`) kun **`1.22:1` i dark** og **`1.14:1` i light** (< 3:1), og `bandColor` (ufyldt målbånd) bruger eksakt samme farve (`onSurfaceVariant`) som `overFillColor` (`signalPalette(NEUTRAL).base`, sæt over målbåndet). | Giv `bandColor` lavere opacitet/luminans (f.eks. `surfaceBright` / `onSurfaceVariant @ 0.28f`) eller en `2dp` kløft mellem segmenterne, og giv `overFillColor` en tydeligt adskilt tone (`Warning` eller `primaryContainer`). | S |
| `UI-006` | **P1** | `UI` / `A11Y` | `muscle-target-20-large-font-dark.png`, `muscle-target-20-large-font-light.png` | `MuscleTargetEditorSheet.kt:247-302` | I `MuscleTargetRow` ved `1.3f` har både muskelnavn og undertitel `maxLines = 1, overflow = TextOverflow.Ellipsis`, så `"Shoulders"` trunkeres til `"Should..."`, og **alle** rækker mister blok-målet i undertitlen (`"Baseline 20 · this ..."`). | Tillad `maxLines = 2` på både titel og undertitel i `MuscleTargetRow` (`MuscleTargetEditorSheet.kt:267, 276`). | S |
| `UI-007` | **P1** | `UI` / `A11Y` | `program-builder-header-large-font-dark.png`, `shell-progress-2x-dark.png` | `ProgramBuilderDayTabs.kt:110-199`, `ProgressScreen.kt:421-447, 713-750, 775-779, 837-862` | (1) I `DayTabsRow` ved `2.0f` (`w360dp`) optager fast `+ Add day` + `⋮` `~253dp`, så dag-fanernes scroll-viewport kun er `~107dp` og klipper `"✓ Upper A"` midt i `"A"`; (2) På `ProgressScreen` ved `2.0f` klippes `"Bodyweight"` til `"Bodyweig"`, `"e1RM · change over 12 weeks"` til `"e1RM · change over"` og `"Ask the coach about this period"` til `"Ask the coach about th..."`. | Læg `AddDayTab` ind som sidste element i den scrollbare `Row` i `ProgramBuilderDayTabs.kt:135-147`; stack KPI-fliserne (eller tilføj `autoSize`) ved `>= 1.5f` i `ProgressScreen.kt`, og giv `KeyLiftsCard`-undertitlen fuld bredde. | S |
| `UI-008` | **P1** | `UI` / `DS` / `A11Y` | `exercise-library-dark.png`, `ai-coach-studio-export-large-font-dark.png`, `ai-coach-studio-import-diff-dark.png` | `ExerciseLibraryList.kt:269-286, 447-460`, `AiExportScreen.kt:474-518`, `AiExportSections.kt:457-679` | (1) Takket venstrekant (`18.2dp` indrykning) mellem titel og undertitel på alle ikke-favoritter i `ExerciseLibraryList.kt` pga. fast tom `14.dp` stjerne-boks; (2) `StudioTabSelector` klipper `"Import AI Coaching"` mod rammen ved `1.3f`; (3) `AiImportSection` indlejrer indrammede `AiActionItemCard`s i et `IndustrialSectionCard` mod `DESIGN.md:305, 313`, og action-badges har `4.07:1` kontrast i light mode. | Vis kun stjerne-boksen når `isFavorite == true` (eller flyt stjernen efter titlen); giv `StudioTabSelector` `vertical = 6.dp, horizontal = 8.dp` padding; fjern ydre kortramme omkring `AiActionItemCard`s og øg badge-alpha i light mode. | S |
| `DS-001` | **P1** | `DS` | Alle `shell-*` og `workout-*` goldens | `IronLogScaffold.kt:320-364`, `ScaffoldBars.kt:61, 100` | `DESIGN.md:280, 310` kræver `Haze` (`blur(18dp)`) på topbar, rest-timer bar og bundbar, men koden har 0 `Haze`-anvendelser og bruger opake `Surface`s med blokerende `navPadding`. | Implementér `HazeState` / `hazeEffect` på sticky barer eller opdatér arkitekturen så indhold kan scrolle under barerne. | M |
| `A11Y-001` | **P1** | `A11Y` | `shell-today-2x-dark.png` | `IronLogScaffold.kt:320-359`, `ScaffoldBars.kt:113-140` | Ved `fontScale = 1.5f` og `2.0f` efterlader kombinationen af `WorkoutLogTopBar` + `RestTimerBar` (`140dp`) + `FinishWorkoutBar` (`68dp`) + `CustomNumpad` (`344dp`) hhv. **`5dp`** og **`-56dp`** til selve træningsindholdet på en `640dp` skærm. | Skjul `FinishWorkoutBar` når `CustomNumpad` er åben, og begræns `RestTimerBar`-højden når numpad er aktiv. | S |
| `A11Y-002` | **P2** | `A11Y` / `DS` | `stepper-press-dark.png` | `IndustrialStepper.kt:78, 98-104, 135-146, 177, 194-200, 240` | `IndustrialStepper` +/- knap-baggrund måler **2.79:1** (dark) / **2.08:1** (light) (< 3:1); ved tryk (`stepper-press-dark.png`) falder ikon-kontrasten til **2.91:1** pga. dobbelt `pressedStateTone()`; disabled ikon måler **2.55:1**; og overskriften (`linje 98`) er venstrejusteret over en centreret stepper. | Brug direkte token-farver (`surfaceBright` i hvile, `primaryContainer` ved tryk) så både knapflade og ikon holder ≥ 3:1 / ≥ 4.5:1, og centrér `label` med `Row`-indholdet. | S |
| `A11Y-003` | **P2** | `A11Y` / `DS` | Alle bundsheet-goldens | `IronLogBottomSheet.kt:134` | `SheetDragHandle` (`onSurfaceVariant @ 0.40` over `SheetContainer`) måler **2.25:1** i dark (`#52575F` på `#1C2026`) og **1.86:1** i light (`#BBBEC4` på `#FFFFFF`), under WCAG 1.4.11-kravet på 3.0:1. | Øg alpha på `SheetDragHandle` til `0.65f` (giver `3.67:1` i dark og `3.12:1` i light). | S |
| `A11Y-004` | **P2** | `A11Y` / `DS` | `program-builder-custom-progression-2x-dark.png` | `IronLogButtons.kt:107-110, 169-172`, `IronLogRows.kt:317-323`, `ProgressionPresetTag.kt:26-45` | (1) `IronLogPrimaryButton` og `IronLogTertiaryButton` sætter `minFontSize = labelMedium.fontSize` (`12.sp`), som skalerer med `fontScale` til `24dp` ved `2.0f` og forhindrer `autoSize` i at krympe teksten; (2) `RowTrailingIconButton` har touch-target `40×48dp`; (3) `ProgressionPresetTag` er kun `24dp` høj. | Brug et ikke-skaleret gulv (`(11f / LocalDensity.current.fontScale).sp`) i `IronLogButtons.kt`, flyt `.padding(start = 8.dp)` uden for `.size(48.dp)` i `RowTrailingIconButton`, og giv `ProgressionPresetTag` `heightIn(min = 36.dp)`. | S |
| `A11Y-005` | **P2** | `A11Y` | Ingen (TalkBack) | `IronLogScaffold.kt:566, 571`, `WorkoutSetRowComponents.kt:333-358`, `SettingsScreen.kt:146-201`, `AiExportSections.kt:554, 568-570`, `ExerciseLibraryList.kt:450` | (1) `BottomNavBar` og `SettingsScreen` Switch-rækker læser labels op to gange i TalkBack; (2) `SettingsScreen` Switch-rækker mangler række-`toggleable`; (3) `AiActionItemCard` bruger `.clickable(role = Role.Checkbox)` uden `ToggleableState`; (4) `UnifiedSetRow` fletter to `contentDescription`s på check-knappen; (5) `FlatVariantGroupRow` stjerne har `contentDescription = null`. | Brug `.toggleable` på Switch- og Checkbox-rækker, fjern duplikerede barn-`contentDescription`s i `BottomNavBar` og `UnifiedSetRow`, og giv stjernen i `FlatVariantGroupRow` `contentDescription = "Favorite"`. | S |
| `A11Y-006` | **P2** | `A11Y` / `DS` | `workout-session-active-dark.png` | `WorkoutSetRowComponents.kt:80, 104-106, 600-602` | (1) Placeholder- og gennemførte sæt-værdier bruger `onSurface.copy(alpha = 0.65f)`, som måler **5.39:1** (dark) / **4.83:1** (light) mod `DESIGN.md:285`'s krav om **≥ 7.0:1 (WCAG AAA)** for `kg/reps/RPE`; (2) `NextSetMarkerDot` er `6.dp` med `onSurfaceVariant` sætnummer i stedet for `3.dp` + `primary` (`DESIGN.md:286`). | Øg alpha på `setCellVisual` til `0.80f` (`7.35:1` dark / `7.10:1` light) og afstem `NextSetMarkerDot` med `DESIGN.md:286`. | S |
| `DS-002` | **P2** | `DS` | `picker-dark.png`, `ai-coach-studio-picker-dark.png` | `Theme.kt:355`, `ChipColors.kt:66, 70, 107, 113`, `QuickExercisePickerSheet.kt:340-395`, `ExerciseLibraryList.kt:327-401` | (1) `SelectedOutline` og `IronLogFilterChip` bruger `primary` i stedet for `navigationBlue` (`DESIGN.md:107, 203`); (2) `IronLogFilterChip` har død `multiSelect`-parameter og altid `RoundedCornerShape(50)` mod `DESIGN.md:290`; (3) 3 modstridende multi-select række-komponenter i appen (rund cirkel i `QuickExercisePickerSheet`, firkant i `ExerciseLibraryList`, `IronLogSelectableRow` i `AiExportExercisePickerSheet`). | Brug `navigationBlue` i `SelectedOutline`, kobl `multiSelect` til `12.dp` hjørner i `IronLogFilterChip`, og brug `IronLogSelectableRow` i alle multi-select lister. | M |
| `DS-004` | **P2** | `DS` | Ingen | `IronLogRows.kt:165, 299`, `IronLogScaffold.kt:581`, `ProgressScreen.kt:785`, `VolumeCockpitPanels.kt:328` | 5 forekomster af rå `.sp` uden for `ui/theme/` i strid med `AGENTS.md` §5 pkt. 1. | Flyt tekststørrelser og `minFontSize`-konstanter ind i `ui/theme/Theme.kt`. | S |
| `DS-005` | **P3** | `DS` | `volume-cockpit-loading-light.png`, `ExerciseLibraryList.kt:297` | `Skeleton.kt:51-52, 62`, `ExerciseLibraryList.kt:297` | (1) `SkeletonBox` tegner `1dp CardBorder` i mørkt tema mod `DESIGN.md:276`; (2) `E1RmBadge` bruger forbudt `FontWeight(800)` mod `DESIGN.md:246`. | Udelad `border` på `SkeletonBox` i mørkt tema (`if (!dark)`) og brug `FontWeight.Bold` (`700`) eller `FontWeight(650)` på `E1RmBadge`. | S |
| `LOGIC-016` | **P2** | `LOGIC` | Ingen | `RotationCalculator.kt:49-51`, `LoggingRepository.kt:395-404`, `WorkoutSessionViewModel.kt:595-599, 609, 736` | (1) `RotationCalculator.windowContaining` mangler `!it.scheduledDate.isAfter(today)` øvre grænse; (2) `getNextScheduledDayId` matcher seneste træningsdag på `dayType`-strengnavn i stedet for `dayId` (fejler ved duplikerede dagnavne); (3) `_rotationWindow` nulstilles ikke når `program == null`, og tomme træningsdage tælles med i `weekSessionsTotal`. | Tilføj `!it.scheduledDate.isAfter(date)` i `RotationCalculator.kt:50`, match på `lastCompleted.dayId` i `LoggingRepository.kt:399`, nulstil `_rotationWindow.value = null` når `program == null`, og brug `.withoutEmptyDays()` ved `weekSessionsTotal`. | S |
| `LOGIC-017` | **P2** | `LOGIC` / `UX` | `volume-cockpit-empty-dark.png` | `MuscleTargetEditorSheet.kt:242-255, 281, 289`, `MuscleGroupTarget.kt:39`, `ProgramBuilderExerciseCard.kt:573-575` | (1) `MuscleTargetEditorSheet` persisterer `Switch` (skjul/vis muskel) øjeblikkeligt til DB, så `"Cancel"` ikke fortryder ændringen; (2) `FOREARMS` seeder med target `0`, men stepperen tvinger `coerceIn(2, 36)` så den aldrig kan sættes tilbage til `0`; (3) `backoffPercentLine` skriver altid `", rounded down"` selv ved eksakt multiplum og ignorerer `smallestIncrementKg`. | Hold `hiddenMuscles`-ændringer i lokal draft-state i `MuscleTargetEditorSheet` indtil `"Save targets"` trykkes, tillad `0` for `FOREARMS`, og vis kun `", rounded down"` når afrunding faktisk ændrer vægten. | S |
| `LOGIC-018` | **P2** | `LOGIC` / `UX` | Ingen | `CustomProgressionBottomSheet.kt:123-125, 257-266`, `ProgramBuilderScreen.kt:635`, `AnalyticsViewModel.kt:161, 188-219, 438-470`, `AnalyticsRepository.kt:198, 237, 356` | (1) `CustomProgressionBottomSheet` tvinger `backoffSetCount >= 1`, så en bruger ikke kan lave en custom strategi med `0` back-off sæt (f.eks. custom `incrementKg` på straight sets); (2) `CustomNumpad` tillader `.` på heltalsfeltet `SETS` i Program Builder; (3) `AnalyticsViewModel` kører en død `_selectedExercise` / `RelativeStrengthCalculator`-pipeline, og `AnalyticsRepository` kalder `LocalDate.now()` direkte. | Tillad `backoffSetCount = 0` i `CustomProgressionBottomSheet`, sæt `allowDecimal = activeInput?.field == WEIGHT` i `ProgramBuilderScreen.kt:635`, fjern den døde pipeline i `AnalyticsViewModel`, og injicér `TimeSource`/`today` i `AnalyticsRepository`. | S |
| `LOGIC-019` | **P2** | `LOGIC` / `UX` | Ingen | `ExerciseNotesSheet.kt:93-112, 265`, `WorkoutCalendarScreen.kt:151`, `WorkoutCalendarComponents.kt:237-315` | (1) `ExerciseNotesSheet` kalder `commitIfChanged()` både ved `"Save"` og ved `X`/scrim-lukning (umuligt at annullere), bruger `remember` i stedet for `rememberSaveable` (`linje 95`), og kalder `LocalDate.now()` direkte (`linje 265`); (2) `expandedStates` i `WorkoutCalendarScreen.kt:151` bruger `remember`; (3) `TemplatePickerBottomSheet` mangler empty state. | Gem kun ved `"Save"` (eller autosave uden både `"Save"` og `X`), brug `rememberSaveable`, injicér `today: LocalDate`, og tilføj empty state i `TemplatePickerBottomSheet`. | S |
| `UI-009` | **P2** | `UI` / `A11Y` | `workout-session-collapsed-2x-dark.png`, `workout-session-collapsed-large-font-dark.png`, `shell-today-2x-dark.png` | `ExerciseGridCard.kt:244-266, 312-339` | I kollapset `ExerciseGridCard` ligger `Modifier.weight(1f, fill = false)` på `targetRx` (`"100×8 @8.5"`) i stedet for på `presetLabel` (`"Straight sets"`), så selve træningsmålet trunkeres til `"100×8 ... · Straight sets"`, og udstyr trunkeres til `"Ba..."` / `"Ma..."`. | Flyt `Modifier.weight(1f, fill = false)` til `presetLabel` så `targetRx` aldrig trunkeres først, og lad `equipmentTag` bryde ned på næste linje (`FlowRow`) ved `fontScale >= 1.3f`. | S |
| `UI-010` | **P2** | `UI` / `UX` | `log-card-delete-menu-dark.png`, `log-editing-topbar-menu-dark.png` | `ExerciseGridCard.kt:525-526`, `WorkoutCalendarScreen.kt:132-135` | (1) I sæt-slettetilstand bruger `"✓ Done"`-chippen (som afslutter slettetilstand) destruktiv rød `errorContainer`, og `⋮`-menuen viser stadig `"Remove sets"`; (2) I `"Editing"`-tilstand på et afsluttet pas viser `⋮`-menuen stadig `"Finish workout"` ved siden af topbarens `"Done"`-knap. | Brug neutral/primær chip-farve til `"✓ Done"`, skjul `"Remove sets"` i `⋮`-menuen mens `isDeletingSets == true`, og skjul `"Finish workout"` i overflow-menuen når `isEditingCompletedWorkout == true`. | S |
| `UI-011` | **P2** | `UI` / `UX` | `volume-cockpit-empty-dark.png`, `progression-pair-360-dark.png`, `program-builder-empty-light.png` | `CycleStrip.kt:65, 198-209`, `ProgramBuilderSheets.kt:522-538, 593-598`, `ProgramBuilderScreen.kt:420-456`, `TrainingProgramListScreen.kt:489-611` | (1) `CycleStrip` trunkerer `"Accumulation · Week 1/4 · Cycl..."` allerede ved `1.0x`; (2) `BlockDefaultCard` trunkerer `"Week 2 of 4"` til `"Week ..."` på `360dp`; (3) Tom `ProgramBuilderScreen` har to `"Add day"`-knapper; (4) Programkort på `TrainingProgramListScreen` er ikke klikbare (kræver `⋮` → `"Edit program"`). | Aktivér kompakt label / `autoSize` i `CycleStrip`, fjern `weight(1f)` på `"Week X of Y"` i `BlockDefaultCard`, skjul `+ Add day`-tabben når `days.isEmpty()`, og gør `ProgramCard` klikbar til `onEdit`. | S |
| `UI-012` | **P2** | `UI` / `UX` | `exercise-library-dark.png`, `exercise-library-load-failed-dark.png`, `exercise-library-no-match-dark.png` | `ExerciseLibraryList.kt:71-76, 274, 438-450`, `ExerciseLibraryScreen.kt:160-165, 295-303, 350-351`, `EditExerciseViewModel.kt:91-140`, `IronLogScaffold.kt:397-408` | (1) `MuscleGroupHeader` tæller brand-varianter (`Back · 3 exercises`) over et kort med 2 rækker; (2) `FlatVariantGroupRow` bruger `⋮` i stedet for chevron; (3) To primære CTA'er på fejl/tom-skærm i biblioteket; (4) `toggleMuscle` tvangsforfremmer sekundær muskel til primær; (5) Bundbar synlig under `isBatchAddMode`; (6) Blandet UK/US stavning (`"Favourite"` vs. `"Add favorite"`). | Vis antal synlige rækker (eller `"2 exercises · 3 variants"`), brug `ChevronRight` på `FlatVariantGroupRow`, skjul `+ Create exercise` FAB ved load-fejl, lad fravalg af primær muskel sætte `primaryMuscle = null`, skjul bundbar i `isBatchAddMode`, og ensret til US `"Favorite"`. | S |
| `UI-013` | **P2** | `UI` / `UX` | `progress-keylift-picker-dark.png`, `ai-coach-studio-picker-dark.png`, `picker-dark.png` | `KeyLiftPickerSheet.kt:85, 97`, `AiExportExercisePickerSheet.kt:115-126, 184-196`, `QuickExercisePickerSheet.kt:215-245` | (1) `KeyLiftPickerSheet` bruger `Modifier.weight(1f)` på en 4-rækkers `LazyColumn`, så bundsheetet strækkes til fuld skærmhøjde med `55%` tom flade; (2) `"Clear all"` i `AiExportExercisePickerSheet` bruger rød `error`-tekst og destruktiv dialog trods Undo-snackbar; (3) 5. udstyrs-chip i `QuickExercisePickerSheet` (`picker-dark.png`) klippes uden `scrollAwareFadeEdges`. | Fjern `weight(1f)` (brug `heightIn(max = ...)`), gør `"Clear all"` til en direkte sekundær handling med Undo-snackbar uden dialog, og tilføj `scrollAwareFadeEdges` på udstyrs-chips i `QuickExercisePickerSheet`. | S |
| `UI-014` | **P2** | `UI` / `A11Y` | `settings-large-font-dark.png`, `backup-dark.png`, `backup-2x-dark.png`, `volume-cockpit-fit-dark-large-font.png` | `IronLogSettingRow.kt:76`, `BackupScreen.kt:294-317, 433-472`, `VolumeCockpitPanels.kt:408` | (1) `IronLogSettingRow` trunkerer `"Used when an exercise has no..."` ved `1.3x` (`maxLines = 2`); (2) `BackupScreen.RestoreCard` har to `TriangleAlert`-ikoner i samme kort, og `"No backup\nyet"` knækker skævt i 2 kolonner ved `2.0x`; (3) `VolumeCockpitPanels.kt:408` knækker `"+9 sets vs week\n1"` pga. manglende `\u00A0`. | Øg `subtitle` til `maxLines = 3` i `IronLogSettingRow`, fjern det ekstra advarselsikon i `RestoreCard`, stack `BackupStatus`-kolonner ved `>= 1.7f`, og brug `"week\u00A01"` i `VolumeCockpitPanels.kt:408`. | S |
| `TEST-001` | **P2** | `Testdata` / `Test` | `progress-key-lift-pr-dark.png`, `workout-session-per-side-dark.png`, `workout-session-active-dark.png`, `numpad-dark.png` | `ProgressScreenScreenshotTest.kt:191-200`, `WorkoutSessionScreenshotTest.kt:85-160`, `CustomNumpadScreenshotTest.kt:30-55`, `WorkoutSetRowScreenshotTest.kt:140` | (1) `progress-key-lift-pr-dark.png` sætter `isPr = true` på `Bench Press` samtidig med `recentPrs = emptyList()` (`"No PRs recorded in period"`); (2) `workout-session-per-side-dark.png` sætter `isPerSide = false` (og UI viser aldrig `isPerSide`); (3) `workout-session-active-dark.png` sætter `activeFocusTarget = null`; (4) `numpad-dark.png` udelader `onCancel`; (5) `WorkoutSetRowScreenshotTest` tester kun `2.0f` for klipning og misser `1.3f`-fejlen. | Ret testfixtures så de afspejler reelle produktionstilstande, og tilføj `1.3f` no-clipping assertion i `WorkoutSetRowScreenshotTest`. | S |
| `TEST-002` | **P3** | `Test` / `Testdata` | `program-builder-empty-light.png`, `volume-cockpit-loading-light.png`, `volume-cockpit-light-large-font.png` | `CycleStripTest.kt:48-60`, `ProgramBuilderScreenshotTest.kt`, `VolumeCockpitScreenshotTest.kt` | (1) `CycleStripTest` renderer uden mørk `Surface`-baggrund i dark mode; (2) 3 light-goldens mangler `-dark.png` modstykker. | Wrap `CycleStripTest` i `Surface(color = MaterialTheme.colorScheme.background)` og tilføj dark-varianter for de 3 tests. | S |

---

### 6.2 Detaljerede Fundbeskrivelser (P0 & P1)

#### `LOGIC-001` — `BlockWeekSync` og `withSetsFromStrategy` konverterer back-off sæt til 100%-vægt topsæt i uger med `backoffSets == 0`
- **Prioritet:** **P0** · **Kategori:** `LOGIC` · **Omfang:** S
- **Berørte goldens:** Ingen (domæne-/builder-logik).
- **Eksakt `fil:linje` + kaldsvej:**
  - `BlockWeekSync.kt:31-39` (`BlockWeekSync.targetsFor`), kaldt fra `ProgramBuilderViewModel.kt:719-740` (`applyBlockWeekSync`) og `LoggingRepository.kt:590-615` (ved ugeskift):
    ```kotlin
    val sets = if (week.backoffSets > 0) {
        1 + week.backoffSets
    } else {
        1 + previous.backoffSetCount
    }
    ```
  - Samme fejl findes i `ProgramBuilderModel.kt:245-253` (`ExerciseSlotDraft.withSetsFromStrategy`):
    ```kotlin
    val newSets = when (strategy) {
        is ProgressionStrategy.TopSetBackoff -> 1 + strategy.backoffSetCount
        else -> sets.coerceAtLeast(1)
    }
    ```
  - Når et `BLOCK_DEFAULT`-slot (som er et `isBackoffSlot`, dvs. `TopSetBackoff` i uger med `backoffSets > 0` som `ACC W1–W4` eller `INT W1–W2` med `1 top + 2 back-off = 3 sets`) skifter til `INT W3`, `PEAK W1–W3` eller `DELOAD W1` (hvor `week.backoffSets == 0` og `BlockDefaultStrategy.forExercise` returnerer `StraightSets`), sætter `BlockWeekSync.targetsFor` `sets = 1 + previous.backoffSetCount` (`3` sæt) og `withSetsFromStrategy` beholder `sets = 3`!
  - Dermed får brugeren **3 lige sæt på 100% top-set vægt ved RPE 9.5–10.0** i Peak- og Intensification-ugerne, i direkte modstrid med `PlannedVolumeCalculator.projectSlotToWeek` (`PlannedVolumeCalculator.kt:106-111`) og `BlockDefaultPreview.prescription` (`ProgramBuilderSheets.kt:331-337`), som begge beregner **`1` sæt** (`if (week.backoffSets > 0) 1 + week.backoffSets else 1`).
- **Anbefaling:** Sæt `val sets = 1 + week.backoffSets` i `BlockWeekSync.kt:34`, og lad `ExerciseSlotDraft.withSetsFromStrategy` (`ProgramBuilderModel.kt:245`) sætte `newSets = 1` når en `isBackoffSlot` skifter til en strategi uden back-offs via blok-synkronisering.

#### `LOGIC-002` — Gennemførte sæt på `Today` tæller `0` i `RotationVolumeBar` under hele det aktive træningspas
- **Prioritet:** **P0** · **Kategori:** `LOGIC` · **Omfang:** S
- **Berørte goldens:** Ingen (live DB-flow under aktiv træning).
- **Eksakt `fil:linje` + kaldsvej:**
  - `WorkoutCalendarScreen.kt:645` (`RotationVolumeBar`) ← `WorkoutSessionViewModel.kt:598, 616` (`analyticsRepository.getMuscleVolume(window.start, window.end)`) ← `AnalyticsRepository.kt:273` (`analyticsDao.getCompletedSetsForPeriod`) ← `AnalyticsDao.kt:12-36`.
  - I `AnalyticsDao.kt:29` kræver SQL-forespørgslen:
    `AND (pw.scheduledDate < :legacyCutoff OR pw.isCompleted = 1)` (hvor `IMPORT_CUTOFF = 2026-04-23`).
  - Mens brugeren træner på `Today`, er `pw.isCompleted == 0` indtil brugeren trykker `"Finish workout"` (`WorkoutSessionFinish.kt:79`). Derfor ignoreres alle sæt, som brugeren krydser af under dagens træning, i `RotationVolumeBar` (`"Today's muscles · this rotation"`).
- **Anbefaling:** Medtag gennemførte hard sets fra dagens åbne træningspas (`pw.isCompleted = 0` på `currentPageDate`) ved at kombinere `pageCache[currentPageDate]`'s gennemførte hard sets ind i `_muscleVolumes` i `WorkoutSessionViewModel.kt:630-678` (eller tilpas DAO-queryen til også at tælle `s.isCompleted = 1` på åbne pas i rotationsvinduet).

#### `LOGIC-003` — Brudt First-Use, Program-aktivering, død `"selected_program_id"` ved `"Continue"` og `"Start workout"` der ignorerer aktivt program
- **Prioritet:** **P1** · **Kategori:** `LOGIC` / `UX` · **Omfang:** M
- **Berørte goldens:** `log-today-empty-dark.png`, `workout-calendar-empty-future-dark.png`
- **Eksakt `fil:linje` + kaldsvej:**
  1. `WorkoutCalendarComponents.kt:75-115` (`NoWorkoutContent`): Når `ps.workout == null` og `isToday == true`, vises ubetinget `Lucide.Moon`, `"Nothing planned"` og `"This is a rest day in your $rotationDays-day rotation."` (`linje 94, 100`) — også ved første app-start hvor `activeProgram == null`, og også lige efter at brugeren har aktiveret et program!
  2. `TrainingProgramListScreen.kt:202-204`: Trykker en ny bruger `"Activate"` på sit første program (hvor `programs.none { it.program.isActive }`), vises alligevel advarslen `"Switch active program? / Future planned workouts from the previous program will be removed."`.
  3. `TrainingProgramNavHost.kt:81-92`: Når brugeren trykker `"Continue"` på det aktive programkort, skrives `savedStateHandle.set("selected_program_id", programId)` (`linje 84`), men `composable<Screen.WorkoutUnified>` (`linje 46-71`) læser **aldrig** `"selected_program_id"`.
  4. `WorkoutCalendarScreen.kt:705` (`onStart = { onBuildScratch(pageDate) }`): Trykker brugeren på den primære blå CTA `"Start workout"` på `Today`, åbnes altid `QuickExercisePickerSheet` (et tomt ad-hoc pas) i stedet for det aktive programs næste træningsdag.
- **Anbefaling:**
  1. Læs `"selected_program_id"` i `TrainingProgramNavHost.kt:50` og kald `viewModel.startNextProgramDay(programId, date)`.
  2. Lad `"Start workout"` på `Today` starte næste planlagte dag i det aktive program (med sekundær handling `"Start empty workout"`), og vis `"Choose a program"` når `activeProgram == null`.
  3. Spring `"Switch active program?"`-dialogen over i `TrainingProgramListScreen.kt:202`, når intet program i forvejen er aktivt.

#### `LOGIC-004` — `ProgressionEngine.evaluateSession` gør regression næsten umulig på `StraightSets`
- **Prioritet:** **P1** · **Kategori:** `LOGIC` · **Omfang:** S
- **Berørte goldens:** Ingen.
- **Eksakt `fil:linje` + kaldsvej:**
  - `ProgressionEngine.kt:182, 202-225, 300-344` ← `WorkoutSessionFinish.kt:254-348`.
  - For `StraightSets` (`backoffSetCount == 0`) returnerer `governingSets` (`linje 206`) **alle** gennemførte sæt.
  - I `evaluateSession` (`linje 321-334`) kræves `governing.all { it.reps < strategy.targetReps } && governing.all { isOverTargetEffort(it.rpe!!, strategy.targetRpe) }` for at tælle en fejl (`consecutiveFailures + 1`). Hvis en løfter på `3 × 8 @ 8.0` rammer `8 reps @ 9.5` i sæt 1 og derefter kollapser med `6 reps @ 10` og `5 reps @ 10` i sæt 2 og 3, er `governing.all { it.reps < 8 }` `false`, så motoren returnerer `HOLD` og nulstiller `consecutiveFailures = 0`!
- **Anbefaling:** Lad `StraightSets` udløse fejl/regression når enten sidste arbejdssæt eller mindst halvdelen af arbejdssættene fejler under `targetReps` ved over-target RPE (eller når total reps på tværs af arbejdssæt falder under målet ved høj RPE).

#### `LOGIC-005` — `DoubleProgression` gemmer aldrig nye `targetReps`, blokerer vægtøgning ved `rpe == null` og mangler regression
- **Prioritet:** **P1** · **Kategori:** `LOGIC` / `UX` · **Omfang:** M
- **Berørte goldens:** `post-session-next-hold-dark.png`
- **Eksakt `fil:linje` + kaldsvej:**
  - `ProgressionEngine.kt:237-270`, `WorkoutSessionFinish.kt:254-275, 344-348`, `LoggingRepository.kt:553-555`, `PostSessionFlashScreen.kt:644`:
    1. På `ProgressionEngine.kt:247` kræves `completedSets.all { it.reps >= strategy.maxReps && it.rpe != null && it.rpe <= strategy.targetRpe }`. Hvis brugeren rammer `maxReps` på alle sæt men udelader RPE (`rpe == null`), blokeres vægtøgningen uden at `isRpeMissing` sættes til `true` (fordi `WorkoutSessionFinish.kt:258` kun tjekker `TopSetBackoff` og `StraightSets`).
    2. Når reps øges inden for `[minReps, maxReps]` (f.eks. `8 → 9 reps`), returneres `SessionVerdict.HOLD`, og `NextSessionCard` (`PostSessionFlashScreen.kt:644`) viser kun `formatWeightWithUnit(target.weight)` uden det nye rep-mål.
    3. `LoggingRepository.SlotUpdate` (`LoggingRepository.kt:553-555`) skriver kun `targetWeight` tilbage til `program_exercise_slots` — **aldrig `targetReps`**.
    4. Der er ingen regressions-/deload-gren når brugeren gentagne gange fejler under `minReps`.
- **Anbefaling:** Tilføj `targetReps` til `LoggingRepository.SlotUpdate`, vis `weight × reps` på `NextSessionCard` når reps ændres, håndtér `rpe == null` konsistent med `StraightSets`, og tilføj regression ved gentagne fejl `< minReps`.

#### `LOGIC-006` — `RestTimerBar` forsvinder ved faneskift og fyrer dobbelt haptisk alarm på `Today`
- **Prioritet:** **P1** · **Kategori:** `LOGIC` / `UX` · **Omfang:** S
- **Berørte goldens:** Ingen.
- **Eksakt `fil:linje` + kaldsvej:**
  - `IronLogScaffold.kt:100-113, 167`: `val workoutEntry = remember(currentBackStackEntry, isOnWorkoutGraph) { if (!isOnWorkoutGraph) return@remember null ... }`. Når brugeren under en hvilepause skifter til `Program`, `Exercises` eller `Progress`, bliver `logViewModel = null` og `RestTimerBar` forsvinder.
  - Samtidig abonnerer både `IronLogScaffold.kt:187-191` og `WorkoutCalendarScreen.kt:131-135` på `timerManager.onTimerFinished` og kalder `haptic.perform(TouchRole.ALERT)` to gange, når brugeren står på `Today`.
- **Anbefaling:** Fjern `if (!isOnWorkoutGraph) return@remember null` i `IronLogScaffold.kt:102` (så `WorkoutUnified`-entryen på backstacken bevares på tværs af bundfaner), og fjern den duplikerede `onTimerFinished`-collector i `WorkoutCalendarScreen.kt:131-135`.

#### `LOGIC-007` — `WorkoutTimerService` dræber hviletimeren og sletter DataStore-deadline ved swipe fra Recents og ved `AUDIOFOCUS_LOSS`
- **Prioritet:** **P1** · **Kategori:** `LOGIC` · **Omfang:** S
- **Berørte goldens:** Ingen.
- **Eksakt `fil:linje` + kaldsvej:**
  - `WorkoutTimerService.kt:174-177` (`AudioManager.AUDIOFOCUS_LOSS`) og `261-265` (`onTaskRemoved`) kalder begge `timerManager.stopTimer()`, som i `TimerManager.kt:150` kalder `clearPersistedDeadline()`. Dermed slettes den gemte deadline i DataStore, hvis brugeren swiper appen væk fra Recents eller mister audio-fokus under bip-lyden.
  - Desuden kalder `TimerManager.init` (`TimerManager.kt:73-89`) `onTimerStart?.invoke(remaining)` i `init`-blokken *før* `MyMenuApp.onCreate` (`MyMenuApp.kt:25`) har sat `timerManager.onTimerStart`, så `WorkoutTimerService` (`START_NOT_STICKY`) aldrig genstartes efter process death.
- **Anbefaling:** Lad kun brugerens eksplicitte `"Skip"`-tryk kalde `timerManager.stopTimer()`; i `AUDIOFOCUS_LOSS` stoppes kun `ToneGenerator`/lydafspilningen, og i `MyMenuApp.onCreate` startes servicen hvis `timerManager.timerState.value.isRunning` allerede er `true`.

#### `LOGIC-008` — `ActualRepPrCalculator` vælger laveste rep-tal (`minOf { it.reps }`) uanset vægt og korrumperer både `ProgressScreen` og `ExerciseLibraryScreen`
- **Prioritet:** **P1** · **Kategori:** `LOGIC` · **Omfang:** S
- **Berørte goldens:** `progress-keylifts-large-font-dark.png`, `shell-progress-2x-dark.png`, `exercise-library-dark.png`
- **Eksakt `fil:linje` + kaldsvej:**
  - `ActualRepPrCalculator.kt:8-25` ← `AnalyticsViewModel.kt:287, 311` (`Key lifts` `"top set"` på `ProgressScreen.kt:497`) og `ExerciseLibraryViewModel.kt:132-139` (`E1RmBadge` i `ExerciseLibraryList.kt:289-305`).
  - `ActualRepPrCalculator.calculate` gør:
    `val minReps = validSets.minOf { it.reps }` og vælger derefter højeste vægt blandt sæt med `reps == minReps`.
  - Dermed vinder et let 1-rep eller 2-rep sæt (f.eks. `60 kg × 1`, e1RM `60 kg`) over et tungt arbejdssæt (`100 kg × 8`, e1RM `124 kg`), så `ProgressScreen` viser `"top set 60 × 1"` ved siden af `124 kg`, og `ExerciseLibraryScreen` nedskriver øvelsens `E1RmBadge` til `60.0 e1RM`!
- **Anbefaling:** Vælg det sæt i `validSets`, der maksimerer `OneRMCalculator.estimate1RM(it.weight, it.reps, it.rpe)` (med tie-break på højeste `weight` og nyeste dato).

#### `LOGIC-009` — Numpad `+`/`−` ignorerer `suggestedWeight` når `set.weight == 0.0`, og `calculateLoadSuggestion` bruger all-time PR
- **Prioritet:** **P1** · **Kategori:** `LOGIC` / `UX` · **Omfang:** S
- **Berørte goldens:** Ingen.
- **Eksakt `fil:linje` + kaldsvej:**
  1. `WorkoutSessionInput.kt:200-226` (`adjustActiveValueByStep`): Når et uafsluttet sæt har `set.weight == 0.0` og viser `suggestedWeight` (f.eks. `"80"`) som placeholder, falder `adjustActiveValueByStep` tilbage til `0.0` i stedet for `exWithSets?.suggestedWeight`. Trykker brugeren `+` (`+2.5 kg`), sættes vægten til **`2.5 kg`** i stedet for **`82.5 kg`**.
  2. `WorkoutPageBuilders.kt:165-181` (`calculateLoadSuggestion`) og `WorkoutSessionLogic.kt:95`: Bruger `val base1RM = maxOf(lastE1RM ?: 0.0, historicalBest1RM ?: 0.0)` og rå `planned.targetRpe`, så vægtforslag (og auto-loggede vægte ved direkte afkrydsning) regnes ud fra all-time PR selv efter en pause eller deload.
- **Anbefaling:** Brug `exWithSets?.suggestedWeight` som fallback i `adjustActiveValueByStep` når `set.weight == 0.0` og inputbufferen er tom; og brug `lastE1RM ?: historicalBest1RM` samt effektiv blok-RPE i `calculateLoadSuggestion`.

#### `LOGIC-010` — `"Last <weight>×<reps>"` skjules når `targetRx == null`, og `AiReportEngine` påstår `"assumes RPE10"` for en RPE 8-beregning
- **Prioritet:** **P1** · **Kategori:** `LOGIC` / `UX` · **Omfang:** S
- **Berørte goldens:** Ingen.
- **Eksakt `fil:linje` + kaldsvej:**
  1. `ExerciseGridCard.kt:272-309`: `lastLine?.let { RowMeta(it) }` (`linje 307`) er placeret *inde i* `targetRx?.let { rx -> ... }` (`linje 272`). Når en øvelse ikke har `targetRx` (ad-hoc øvelse, `Manual` uden målvægt, eller efter `swapExerciseInWorkout`), skjules `"Last 80×8"` fuldstændigt, selvom `exercise.lastSessionPerformance` findes.
  2. `AiReportEngine.kt:374-391`: Skriver `" (e1RM: ${formatComputedKg(e1rm)} assumes RPE10)"` når `rpe == null`, selvom `OneRMCalculator.estimate1RM` (`OneRMCalculator.kt:16`) bruger `HardSetConstants.DEFAULT_RPE = 8f` (+2 RIR), mens `OneRMCalculator.estimateLoad` (`linje 28`) bruger `0.0` RIR (RPE 10).
- **Anbefaling:** Flyt `lastLine?.let { RowMeta(it) }` ud efter `targetRx?.let`-blokken i `ExerciseGridCard.kt:309`; ret `AiReportEngine.kt:377, 390` til `"assumes RPE8"` for alle `reps in 1..12`, og brug `HardSetConstants.DEFAULT_RPE` som fallback i `OneRMCalculator.estimateLoad`.

#### `LOGIC-011` — `ProgramBuilderViewModel.onNumpadNext()` følger forkert feltrækkefølge og hopper ind i låste felter
- **Prioritet:** **P1** · **Kategori:** `LOGIC` / `UX` · **Omfang:** S
- **Berørte goldens:** Ingen.
- **Eksakt `fil:linje` + kaldsvej:**
  - `ProgramBuilderViewModel.kt:509-547` (`onNumpadNext`) vs. `ProgramBuilderExerciseCard.kt:420-454` (`ExerciseSlotEditSheet`).
  - UI'et viser felterne i rækkefølgen **`Sets → Reps → kg → RPE`**, men `onNumpadNext()` går **`SETS → WEIGHT → REPS → RPE`**, hopper videre til `nextSlot, SETS` selv når `isSetsLocked == true`, og åbner `RPE` på `isBlockSynced`-slots uden at trigge `PendingRpeCustom`.
- **Anbefaling:** Ret rækkefølgen i `onNumpadNext()` til `SETS → REPS → WEIGHT → RPE` og filtrér låste felter fra.

#### `LOGIC-012` — `VolumeCockpitScreen` i Deload-uge viser falsk gul advarsel `"⚠ 0 muscles in band"`
- **Prioritet:** **P1** · **Kategori:** `LOGIC` / `UX` · **Omfang:** S
- **Berørte goldens:** `volume-cockpit-deload-dark.png`
- **Eksakt `fil:linje` + kaldsvej:**
  - `VolumeCockpitScreen.kt:569-611`, `VolumeCockpitPanels.kt:380-405`, `Gate2Port.kt:34`, `PlannedVolumeCalculator.kt:62`.
  - I Deload-ugen er `week.baseRpe = 6.5f < 7.0f` (`HARD_SET_MIN_RPE`), så `countedSets` bliver `0` for alle standard-slots, mens `EffectiveWeeklyTarget` skalerer muskelmålene med `0.50×` (til `4–7` sæt). Resultatet i `volume-cockpit-deload-dark.png` er, at samtlige 11 muskler vises som `"Under band · 0 sets"` og bund-pillen advarer med gult `"⚠ 0 muscles in band"`.
- **Anbefaling:** Behandl `BlockType.DELOAD` som en planlagt restitutionsuge i `VolumeCockpitScreen` (vis `"Deload week · recovery sets below RPE 7"` i stedet for `"⚠ 0 muscles in band"`).

#### `LOGIC-013` — `SupplierSetEditorSheet` frakobler lydløst `BLOCK_DEFAULT`/`HIT_STANDARD` til `CUSTOM` og sletter `isBackoffSlot`
- **Prioritet:** **P1** · **Kategori:** `LOGIC` / `UX` · **Omfang:** M
- **Berørte goldens:** `volume-supplier-set-editor-dark.png`
- **Eksakt `fil:linje` + kaldsvej:**
  - `ProgramBuilderViewModel.kt:1127-1174` (`onAdjustSlotSetsFromVolume`) ← `VolumeSupplierSheets.kt:150-240`.
  - Ét tryk på `+` eller `−` i `SupplierSetEditorSheet` ændrer uden varsel `progressionPreset` fra `BLOCK_DEFAULT` eller `HIT_STANDARD` til `CUSTOM`, og ved nedjustering til `1` sæt sættes `backoffSetCount = 0`, hvilket gør `isBackoffSlot == false` permanent.
- **Anbefaling:** Vis tydeligt i `SupplierSetEditorSheet`, at justering af sæt skifter øvelsen til `Custom`, og bevar `TopSetBackoff`-strategien ved `1` sæt.

#### `LOGIC-014` — Manglende `rotationDays` i 3 `computeEffectiveTarget`-kald, dato-mismatch mellem `Progress` og `AI Coach`, og modstridende PR-regler
- **Prioritet:** **P1** · **Kategori:** `LOGIC` · **Omfang:** M
- **Berørte goldens:** `progress-key-lift-pr-dark.png`
- **Eksakt `fil:linje` + kaldsvej:**
  1. `ProgramBuilderViewModel.kt:154`, `WorkoutSessionLogic.kt:13-19` (kaldt fra `WorkoutSessionViewModel.kt:563`) og `AiExportDataLoader.kt:251` kalder `computeEffectiveTarget` uden `rotationDays` / `rotationFactor`, så et 8- eller 9-dages program får 7-dages muskelmål dér, men rotationsskalerede mål i `VolumeCockpit` og `RotationVolumeBar`.
  2. `ProgressScreen.kt:272-276` sender `selectedPeriod.weeks` (`26` for `6M`, `52` for `1Y`) til `AiExportViewModel`, som bruger `today.minusWeeks(26/52)` i stedet for `today.minusMonths(6)` / `today.minusYears(1)`, så `AI Coach Studio` vælger `"Custom"` i stedet for `"6M"`/`"1Y"`.
  3. På `ProgressScreen` kræver `KeyLiftRow.isPr` (`AnalyticsViewModel.kt:322`) tidligere historik *før* perioden (`bestBeforeWindow > 0.0`), mens `PersonalRecordsCard` (`PrCalculator.kt:35-76`) tæller første gang en øvelse trænes som PR.
- **Anbefaling:** Send `rotationFactor` med til alle `computeEffectiveTarget`-kald, del periodedatoerne direkte mellem `ProgressScreen` og `AiExportViewModel`, og ensret PR-kravet.

#### `LOGIC-015` — `VariantGroup`-øvelser mister deres `E1RmBadge`, og `AiExportViewModel` overskriver alle slots med samme `exerciseId`
- **Prioritet:** **P1** · **Kategori:** `LOGIC` / `UX` · **Omfang:** M
- **Berørte goldens:** `exercise-library-dark.png`, `brand-picker-dark.png`
- **Eksakt `fil:linje` + kaldsvej:**
  1. `ExerciseLibraryList.kt:119-130, 405-461` (`FlatVariantGroupRow`) og `BrandPickerBottomSheet.kt:163-188`: Når en øvelse har `2+` brands (f.eks. `Lat Pulldown`), vises `e1rmMap` hverken på gruppen eller på de enkelte brands i `BrandPickerBottomSheet`.
  2. `AiExportViewModel.kt:640-670` (`applySelectedActions`) og `AiPatchDomain.kt:25-40`: `ValidatedAiAction.AdjustTarget` indeholder kun `exerciseId` (intet `slotId` eller `dayId` ved skrivning til `programDao`), så hvis samme øvelse indgår på to dage (f.eks. tung dag vs. volumen-dag), overskrives begge slots med samme målvægt/reps/RPE.
- **Anbefaling:** Send `e1rmMap` ind i `FlatVariantGroupRow` (vis højeste e1RM på tværs af varianter) og `BrandPickerBottomSheet` (vis pr. variant); og knytt `AdjustTarget` til det specifikke `slotId`/`dayId`.

#### `UX-001` / `DS-001` / `A11Y-001` — Ingen `Haze` og kritisk skærmbudget-kollaps på `Today` (`5dp` ved `1.5x`, `-56dp` ved `2.0x`, `538dp` barer i kollapset tilstand)
- **Prioritet:** **P1** · **Kategori:** `UX` / `DS` / `A11Y` · **Omfang:** M
- **Berørte goldens:** `shell-today-2x-dark.png`, `workout-session-collapsed-large-font-dark.png`
- **Eksakt `fil:linje` + kaldsvej:**
  - `IronLogScaffold.kt:320-364`, `ScaffoldBars.kt:61, 97, 100, 113-140`, `CustomNumpad.kt:53-59`, `WorkoutCalendarScreen.kt:505, 634, 644`.
  - Målte faste højder på en `640dp` skærm under aktiv træning:
    - Med numpad åben ved `1.0x`: `TopBar (56dp) + RestTimerBar (56dp) + FinishWorkoutBar (68dp) + CustomNumpad (344dp) = 524dp` fast chrome (`100dp` tilbage efter `16dp` clearance).
    - Med numpad åben ved `1.5x`: `RestTimerBar` skifter til 2-linjers `RestTimerBarStacked` (`140dp`, `ScaffoldBars.kt:97`), så faste barer + numpad tager **`608dp`** (eller **`635dp`** med skaleret topbar), hvilket efterlader **`5dp` (`-11dp` efter clearance)**! Ved `2.0x` tager barerne **`696dp > 640dp` (`-56dp`)**.
    - Når alle øvelseskort er kollapsede (`anyExpandedOnSettled == false`, `WorkoutCalendarScreen.kt:505, 634, 644`): `TopBar (56) + DateStrip (126) + RotationVolumeBar (152) + RestTimerBar (56) + FinishWorkoutBar (68) + BottomNavBar (80) = 538dp` samtidig chrome ved `1.0x` (`102dp` tilbage til øvelseslisten).
- **Anbefaling:** Skjul `FinishWorkoutBar` når `CustomNumpad` er åben (`!showNumpad` i `IronLogScaffold.kt:340`), kollaps `DateStrip` når et træningspas er i gang, og implementér `Haze` på top- og bundbarer jf. `DESIGN.md:280, 310`.

#### `UX-002` — 3 modale bekræftelsesdialoger under aktiv træning i strid med `DESIGN.md:283`
- **Prioritet:** **P1** · **Kategori:** `UX` / `DS` · **Omfang:** S
- **Berørte goldens:** `log-incomplete-sets-dialog-dark.png`
- **Eksakt `fil:linje` + kaldsvej:**
  1. `ExerciseGridCard.kt:185-193`: Viser `IronLogConfirmDialog("Delete exercise?")`, selvom `WorkoutCalendarScreen.kt:189-201` allerede viser en 5-sekunders `"Exercise deleted — Undo"` snackbar!
  2. `WorkoutSessionScreen.kt:112-114, 224-236`: Viser `"Leave this session?"` ved Back-navigation, selvom alle sæt gemmes løbende i Room.
  3. `WorkoutCalendarScreen.kt:470-490`: Viser `"$incompleteSetCount sets not logged"` ved `"Finish workout"`.
- **Anbefaling:** Fjern `"Delete exercise?"`-dialogen (behold Undo-snackbaren) og `"Leave this session?"`-dialogen.

#### `UX-003` — `PostWorkoutSurveyDialog` tvinger `"Discard metrics?"` ved tom formular, autofokuserer `"Bodyweight (kg)"` og dublerer `"Maximal"`/`"Max effort"`
- **Prioritet:** **P1** · **Kategori:** `UX` / `LOGIC` · **Omfang:** S
- **Berørte goldens:** `post-session-survey-empty-dark.png`, `post-session-survey-selected-dark.png`
- **Eksakt `fil:linje` + kaldsvej:**
  - `PostWorkoutSurveySheet.kt:75-106, 161-199, 266-315`.
  - Tryk på `×`, scrim eller system-Back sætter ubetinget `showCancelDialog = true` (`"Discard metrics?"`), selv når `sleep == null && stress == null && rpe == null && bodyweightText.isBlank()`.
  - Ved åbning (`post-session-survey-empty-dark.png`) får `"Bodyweight (kg)"`-tekstfeltet automatisk fokus (`2dp` blå ramme), og ved valg af `Session RPE = 10` (`post-session-survey-selected-dark.png`) tegnes både `"Maximal"` og `"Max effort"` lige under knap `10`.
- **Anbefaling:** Kald `onDismiss()` direkte når `!isDirty`, fjern initial fokus fra `"Bodyweight (kg)"`, og skjul skala-ankrene når en værdi er valgt.

#### `UX-004` — `ExerciseSlotEditSheet` viser modstridende rep-tal og `"Sets follow the block (the block)"`
- **Prioritet:** **P1** · **Kategori:** `UX` / `LOGIC` · **Omfang:** S
- **Berørte goldens:** `program-builder-slot-edit-next-reps-dark.png`
- **Eksakt `fil:linje` + kaldsvej:**
  - `ProgramBuilderExerciseCard.kt:364, 432, 458-460, 480-491`.
  - Når `nextSessionTargetReps` (`8`) afviger fra `slot.targetReps` (`6`), viser `ExerciseSlotEditSheet` samtidig `Sets: 1 × 6 + 2 back-off`, `Reps: 6`, `Next session: 8 reps`, `Top set: 1 × 8` og `Back-offs: 2 × 6`. Desuden udskriver `setsLockedExplanation` (`linje 485`) `"Sets follow the block (the block): 2 back-offs."` når `blockLabel == null`.
- **Anbefaling:** Brug `displayReps` konsistent på tværs af alle rækker i `ExerciseSlotEditSheet`, og udelad parentesen når `blockLabel == null`.

#### `UX-005` — Modstridende sletteregler på øvelser, falsk empty state i `KeyLiftPickerSheet` og redundant `MetricHelpSheet`
- **Prioritet:** **P1** · **Kategori:** `UX` / `LOGIC` · **Omfang:** M
- **Berørte goldens:** `edit-exercise-delete-dialog-dark.png`, `progress-keylift-picker-dark.png`, `metric-help-dark.png`
- **Eksakt `fil:linje` + kaldsvej:**
  1. `ExerciseLibraryList.kt:244-262` og `BrandPickerBottomSheet.kt:294-312` tillader sletning af **enhver** øvelse (inkl. seedede standardøvelser) med dialogen `"Historical logs will be preserved"`, mens `EditExerciseScreen.kt:111, 153-165` kun viser slet-knappen når `uiState.originalIsCustom == true` med dialogen `"This cannot be undone"`.
  2. `AnalyticsViewModel.kt:370-372` indlæser kun `getAllUsedExerciseIds()` til `KeyLiftPickerSheet`, så ubrugte øvelser ikke kan vælges og nye brugere får den falske besked `"No exercises in your library yet"` (`KeyLiftPickerSheet.kt:97`).
  3. `MetricHelpSheet.kt:30-92` (`metric-help-dark.png`) viser nøjagtig samme 5 titler og beskrivelser som `Include metrics`-kortet (`ai-coach-studio-export-dark.png`).
- **Anbefaling:** Ensret slettereglen og dialogteksten i biblioteket, `BrandPicker` og `EditExerciseScreen`; lad `KeyLiftPickerSheet` hente alle øvelser fra biblioteket; og fjern `MetricHelpSheet`.

#### `UI-001` — `UnifiedSetRow` klipper `"%"` væk ved `1.3f` (`"set 2 · 85"`) og lader `NextSetMarkerDot` overlappe teksten
- **Prioritet:** **P1** · **Kategori:** `UI` / `A11Y` · **Omfang:** S
- **Berørte goldens:** `workout-set-row-backoff-large-font-dark.png`, `workout-set-row-backoff-large-font-light.png`, `workout-set-row-backoff-2x-dark.png`
- **Eksakt `fil:linje` + kaldsvej:**
  - `WorkoutSetRowComponents.kt:76-83, 193-235` (`SetLabelColumnWidth = 72.dp`, `SetLabelWrapFontScale = 1.5f`).
  - Målt med `uimeasure.py inspect` på `workout-set-row-backoff-large-font-dark.png` (`1.3f`): den blå `NextSetMarkerDot` ligger på `x = 60..76px` og teksten `"Back-off"` / `"set 2 · 85"` starter i samme `x = 60px` oven i prikken, mens højre kant af `"set 2 · 85 %"` klippes ved `x = 236px`, så **`" %"` forsvinder 100%** i strid med `PRODUCT.md:45`.
- **Anbefaling:** Læg `NextSetMarkerDot` og tekstkolonnen i en `Row` med fast mellemrum (så prikken aldrig overlapper tekst), aktivér `labelAutoSize` allerede ved `fontScale > 1.0f`, og forkort evt. undertitlen til `"85%"`.

#### `UI-002` — `PostSessionFlashScreen` trunkerer øvelsesnavne i `NextSessionCard` og mangler konsistent spacing
- **Prioritet:** **P1** · **Kategori:** `UI` / `UX` · **Omfang:** S
- **Berørte goldens:** `post-session-next-regress-dark.png`, `post-session-dark.png`
- **Eksakt `fil:linje` + kaldsvej:**
  - `PostSessionFlashScreen.kt:212-265, 607-653`.
  - I `NextSessionCard` (`linje 607-653`) pakkes øvelsesnavn, `ProgressionPresetTag`, målvægt og verdict-badge ind på én vandret række, hvilket kun efterlader `~108dp` til øvelsesnavnet og trunkerer `"Triceps Pushdown"` til `"Triceps Push..."`. Under stat-gridden (`linje 212-265`) mangler desuden konsistent `12dp` mellemrum mellem kortene.
- **Anbefaling:** Giv `NextSessionCard` et 2-linjers layout pr. række (linje 1: fuldt øvelsesnavn + verdict-badge; linje 2: strategi-tag + ny målvægt), og brug `Arrangement.spacedBy(12.dp)` i hovedkolonnen.

#### `UI-003` — `CustomProgressionBottomSheet` klipper `"75%"`, `"Back-offs"` og `"Apply strategy"` (`"Apply strate"`) ved `2.0f`
- **Prioritet:** **P1** · **Kategori:** `UI` / `A11Y` · **Omfang:** S
- **Berørte goldens:** `program-builder-custom-progression-2x-dark.png`
- **Eksakt `fil:linje` + kaldsvej:**
  - `CustomProgressionBottomSheet.kt:145-148, 203-214, 272, 374-403`, `IronLogButtons.kt:107-110`.
  - I `IronLogPrimaryButton` (`IronLogButtons.kt:108`) er `minFontSize = MaterialTheme.typography.labelMedium.fontSize` (`12.sp`), som ved `2.0f` skalerer til `24dp` og klipper `"Apply strategy"` til `"Apply strate"`. I `PreviewRow` (`linje 387`) tvinger `Modifier.width(80.dp)` `"Back-offs"` til at knække som `"Back-o\nffs"`, mens `.horizontalFadeEdges` (`linje 272`) klipper `"75%"` til `"5%"`.
- **Anbefaling:** Sæt et ikke-skalerende gulv i `IronLogButtons.kt:108, 170`, skift `PreviewRow` til `Column` ved `fontScale >= 1.5f`, og brug `scrollAwareFadeEdges` på procent-chiprækken.

#### `UI-004` — `+ Create program` FAB dækker `"Activate"`-knappen og korttekst ved `1.3f`/`2.0f`
- **Prioritet:** **P1** · **Kategori:** `UI` / `A11Y` · **Omfang:** S
- **Berørte goldens:** `program-list-populated-large-font-dark.png`, `program-list-status-pills-large-font-dark.png`
- **Eksakt `fil:linje` + kaldsvej:**
  - `TrainingProgramListScreen.kt:254-294, 305-315, 525-545`.
  - Den svævende `ExtendedFloatingActionButton` (`"+ Create program"`) dækker direkte over `"Activate"`-knappen og `⋮`-menuen på det nederste synlige programkort i både `1.3f` og `2.0f`, og på det aktive kort ved `2.0f` klippes `"Last trained 3d ago"` til `"Last trained 3d"`.
- **Anbefaling:** Skift metadata-rækken (`linje 525`) til `FlowRow` og flyt `"+ Create program"` op i topbaren eller ind som fast bund/header-handling, så en svævende FAB aldrig dækker `"Activate"`-knapperne.

#### `UI-005` — `VolumeBar` i `LedgerRowView` har `1.22:1` / `1.14:1` nabokontrast og bruger identisk farve til `bandColor` og `overFillColor`
- **Prioritet:** **P1** · **Kategori:** `UI` / `A11Y` / `DS` · **Omfang:** S
- **Berørte goldens:** `volume-cockpit-fit-dark-large-font.png`
- **Eksakt `fil:linje` + kaldsvej:**
  - `LedgerRowView.kt:149-153`.
  - `fillColor` (`primary`: `#4C9AFF` dark / `#1560D0` light) støder direkte op mod `bandColor` (`onSurfaceVariant`: `#A3AAB5` dark / `#555D6B` light) med en målt kontrast på **1.22:1 i dark** og **1.14:1 i light**. Samtidig er `overFillColor` sat til `signalPalette(SignalTone.NEUTRAL).base`, som *også* er `onSurfaceVariant` — så ufyldt målbånd og overskydende sæt over målbåndet har eksakt samme farve!
- **Anbefaling:** Dæmp `bandColor` til `onSurfaceVariant.copy(alpha = 0.25f)` (eller `surfaceBright`) med en `2dp` kløft, og brug `Warning`- eller `primary`-tone til `overFillColor`.

#### `UI-006` — `MuscleTargetEditorSheet` trunkerer `"Should..."` og skærer blok-målet væk (`"Baseline 20 · this ..."`) ved `1.3f`
- **Prioritet:** **P1** · **Kategori:** `UI` / `A11Y` · **Omfang:** S
- **Berørte goldens:** `muscle-target-20-large-font-dark.png`, `muscle-target-20-large-font-light.png`
- **Eksakt `fil:linje` + kaldsvej:**
  - `MuscleTargetEditorSheet.kt:247-302` (`MuscleTargetRow`).
  - Ved `1.3f` har både titel (`linje 267`) og undertitel (`linje 276`) `maxLines = 1, overflow = TextOverflow.Ellipsis`, så `"Shoulders"` trunkeres til `"Should..."` og samtlige rækker mister blok-målet (`"Baseline 20 · this ..."`).
- **Anbefaling:** Sæt `maxLines = 2` på både muskelnavn og undertitel i `MuscleTargetRow`.

#### `UI-007` — `DayTabsRow` klipper første dag-fane ved `2.0f`, og `ProgressScreen` klipper 3 tekster ved `2.0f`
- **Prioritet:** **P1** · **Kategori:** `UI` / `A11Y` · **Omfang:** S
- **Berørte goldens:** `program-builder-header-large-font-dark.png`, `shell-progress-2x-dark.png`
- **Eksakt `fil:linje` + kaldsvej:**
  1. `ProgramBuilderDayTabs.kt:110-199`: Den fastlåste `AddDayTab` (`"+ Add day"`) + `⋮`-knap uden for scroll-containeren æder `~253dp` på `w360dp` ved `2.0f`, så dag-fanernes scroll-viewport kun bliver `~107dp` bred og klipper `"✓ Upper A"` midt i `"A"`.
  2. `ProgressScreen.kt:428, 713, 775, 859` (`shell-progress-2x-dark.png`): `"Bodyweight"` klippes til `"Bodyweig"`, `"e1RM · change over 12 weeks"` til `"e1RM · change over"`, og `"Ask the coach about this period"` til `"Ask the coach about th..."`.
- **Anbefaling:** Flyt `AddDayTab` ind i den scrollbare `Row` i `ProgramBuilderDayTabs.kt:135-147`; stack KPI-kortene (eller tilføj `autoSize`) ved `>= 1.5f` i `ProgressScreen.kt`, og giv `KeyLiftsCard`-undertitlen fuld bredde.

#### `UI-008` — Takket venstrekant på ikke-favoritter i `ExerciseLibraryList`, klippet tab i `AiExportScreen` og dobbelte kortrammer i `AiImportSection`
- **Prioritet:** **P1** · **Kategori:** `UI` / `DS` / `A11Y` · **Omfang:** S
- **Berørte goldens:** `exercise-library-dark.png`, `ai-coach-studio-export-large-font-dark.png`, `ai-coach-studio-import-diff-dark.png`
- **Eksakt `fil:linje` + kaldsvej:**
  1. `ExerciseLibraryList.kt:269-286, 447-460`: En fast `Box(Modifier.size(14.dp))` + `Spacer(4.dp)` rykker `RowTitle` `18.2dp` (`50px`) ind til højre i forhold til `RowSubtitle` på alle øvelser hvor `isFavorite == false`.
  2. `AiExportScreen.kt:474-518`: `StudioTabSelector` har `0.dp` vertikal padding og `4.dp` horisontal padding, så `"Import AI Coaching"` ved `1.3f` støder direkte ind i rammen.
  3. `AiExportSections.kt:457-679`: `AiImportSection` indlejrer indrammede `AiActionItemCard`s (`1dp` border) inde i et `IndustrialSectionCard` i strid med `DESIGN.md:305, 313`, og diff-badges (`accentColor.copy(alpha = 0.14f)`) måler `4.07:1` i light mode.
- **Anbefaling:** Render kun stjerne-boksen når `isFavorite == true` i `ExerciseLibraryList.kt`, giv `StudioTabSelector` `vertical = 6.dp, horizontal = 8.dp` padding, fjern ydre kort-indpakning omkring `AiActionItemCard`s, og øg badge-kontrasten i light mode.

---

### 6.3 Detaljerede Fundbeskrivelser (P2, P3, Test & Testdata)

#### `A11Y-002` — `IndustrialStepper` fejler 3:1 kontrast i hvile, ved tryk og i disabled tilstand, og venstrejusterer sin label over en centreret stepper
- **Prioritet:** **P2** · **Kategori:** `A11Y` / `DS` · **Omfang:** S
- **Berørte goldens:** `stepper-press-dark.png`
- **Eksakt `fil:linje`:** `IndustrialStepper.kt:78, 98-104, 135-146, 177, 194-200, 240`.
- **Måling (`uimeasure.py contrast`):** +/- knap-baggrund (`pressedStateTone()`) mod `surfaceVariant` måler **2.79:1** i dark og **2.08:1** i light (< 3:1). Når knappen holdes nede (`stepper-press-dark.png`), lægger `RepeatablePressBox` endnu en `pressedStateTone()` ovenpå (`#828892`), hvilket sænker kontrasten til `+`/`−`-ikonet (`#E6E8EC`) til **2.91:1** (< 3:1). Disabled ikon måler **2.55:1** (dark) / **2.46:1** (light). Desuden bruger `Text(label)` på `linje 98` `fillMaxWidth()` (venstrejusteret), mens stepper-rækken på `linje 100-104` bruger `Arrangement.Center`.
- **Anbefaling:** Brug dedikerede, højkontrast overflade-tokens til hvile og tryk, og centrér `label` over stepperen.

#### `A11Y-003` — `SheetDragHandle` har kun `2.25:1` (dark) / `1.86:1` (light) kontrast
- **Prioritet:** **P2** · **Kategori:** `A11Y` / `DS` · **Omfang:** S
- **Berørte goldens:** Alle bundsheet-goldens (`picker-dark.png`, `brand-picker-dark.png` m.fl.).
- **Eksakt `fil:linje`:** `IronLogBottomSheet.kt:134` (`onSurfaceVariant.copy(alpha = 0.40f)`).
- **Anbefaling:** Øg alpha til `0.65f` (`3.67:1` i dark, `3.12:1` i light).

#### `A11Y-004` — Skalerende `minFontSize` i `IronLogButtons` samt under-minimum touch targets i `RowTrailingIconButton` (`40×48dp`) og `ProgressionPresetTag` (`24dp`)
- **Prioritet:** **P2** · **Kategori:** `A11Y` / `DS` · **Omfang:** S
- **Berørte goldens:** `program-builder-custom-progression-2x-dark.png`
- **Eksakt `fil:linje`:** `IronLogButtons.kt:107-110, 169-172`, `IronLogRows.kt:317-323`, `ProgressionPresetTag.kt:26-45`.
- **Anbefaling:** Brug ikke-skaleret `minFontSize` i `IronLogButtons`, flyt `.padding(start = 8.dp)` foran `.size(48.dp)` i `RowTrailingIconButton`, og giv klikbare `ProgressionPresetTag`s `48dp` touch-target via `minimumInteractiveComponentSize()`.

#### `A11Y-005` — Semantik- og TalkBack-fejl i `BottomNavBar`, `UnifiedSetRow`, `SettingsScreen`, `AiActionItemCard` og `FlatVariantGroupRow`
- **Prioritet:** **P2** · **Kategori:** `A11Y` · **Omfang:** S
- **Berørte goldens:** Ingen (TalkBack semantiktræ).
- **Eksakt `fil:linje`:** `IronLogScaffold.kt:566, 571`, `WorkoutSetRowComponents.kt:333-358`, `SettingsScreen.kt:146-201`, `AiExportSections.kt:554, 568-570`, `ExerciseLibraryList.kt:450`.
- **Anbefaling:** Brug `.toggleable(value = ..., role = Role.Switch / Role.Checkbox, onValueChange = ...)` på `SettingsScreen`-rækker og `AiActionItemCard`, fjern duplikerede barn-`contentDescription`s i `BottomNavBar` og `UnifiedSetRow`, og sæt `contentDescription = "Favorite"` på stjernen i `FlatVariantGroupRow`.

#### `A11Y-006` — Sæt-værdier (`5.39:1` / `4.83:1`) ligger under `DESIGN.md:285`'s `7:1` AAA-krav, og `NextSetMarkerDot` afviger fra `DESIGN.md:286`
- **Prioritet:** **P2** · **Kategori:** `A11Y` / `DS` · **Omfang:** S
- **Berørte goldens:** `workout-session-active-dark.png`
- **Eksakt `fil:linje`:** `WorkoutSetRowComponents.kt:80, 104-106, 600-602`.
- **Anbefaling:** Øg alpha i `setCellVisual` fra `0.65f` til `0.80f` (`≥ 7.1:1` i begge temaer), og afstem `NextSetMarkerDot` med `DESIGN.md:286`.

#### `DS-002` / `DS-003` — `SelectedOutline` og `IronLogFilterChip` afviger fra `DESIGN.md:107, 203, 290`, og appen har 3 forskellige multi-select række-mønstre
- **Prioritet:** **P2** · **Kategori:** `DS` · **Omfang:** M
- **Berørte goldens:** `picker-dark.png`, `ai-coach-studio-picker-dark.png`, `exercise-library-dark.png`
- **Eksakt `fil:linje`:** `Theme.kt:355`, `ChipColors.kt:66, 70, 107, 113`, `QuickExercisePickerSheet.kt:340-395`, `ExerciseLibraryList.kt:327-401`, `AiExportExercisePickerSheet.kt:200-235`.
- **Anbefaling:** Brug `navigationBlue` til `SelectedOutline`, lad `multiSelect = true` give `12.dp` hjørner i `IronLogFilterChip`, og standardisér alle multi-select lister på `IronLogSelectableRow`.

#### `DS-004` — 5 forekomster af rå `.sp` uden for `ui/theme/` (`AGENTS.md` §5 pkt. 1)
- **Prioritet:** **P2** · **Kategori:** `DS` · **Omfang:** S
- **Eksakt `fil:linje`:** `IronLogRows.kt:165, 299` (`12.sp`), `IronLogScaffold.kt:581` (`8.sp`), `ProgressScreen.kt:785` (`10.sp`), `VolumeCockpitPanels.kt:328` (`14.sp`).
- **Anbefaling:** Flyt disse værdier ind som navngivne tokens i `ui/theme/Theme.kt`.

#### `DS-005` / `DS-006` — `SkeletonBox` tegner `1dp` kant i mørkt tema, og `E1RmBadge` bruger forbudt `FontWeight(800)`
- **Prioritet:** **P3** · **Kategori:** `DS` · **Omfang:** S
- **Eksakt `fil:linje`:** `Skeleton.kt:51-52, 62`, `ExerciseLibraryList.kt:297`.
- **Anbefaling:** Fjern `border` på `SkeletonBox` når `dark == true` (`DESIGN.md:276`), og brug `FontWeight.Bold` (`700`) eller `FontWeight(650)` på `E1RmBadge` (`DESIGN.md:246`).

#### `LOGIC-016` — `RotationCalculator` mangler øvre datogrænse, `getNextScheduledDayId` matcher på strengnavn, og `_rotationWindow` nulstilles ikke ved `program == null`
- **Prioritet:** **P2** · **Kategori:** `LOGIC` · **Omfang:** S
- **Eksakt `fil:linje`:** `RotationCalculator.kt:49-51`, `LoggingRepository.kt:395-404`, `WorkoutSessionViewModel.kt:595-599, 609, 736`.
- **Anbefaling:** Tilføj `!it.scheduledDate.isAfter(date)` i `RotationCalculator.kt:50`, match på `lastCompleted.dayId` i `LoggingRepository.kt:399`, sæt `_rotationWindow.value = null` når `program == null`, og filtrér tomme træningsdage fra i `weekSessionsTotal`.

#### `LOGIC-017` — `MuscleTargetEditorSheet` gemmer `Switch` uden om `"Cancel"` og låser `FOREARMS` (`0`) til `2..36`, og `backoffPercentLine` skriver altid `", rounded down"`
- **Prioritet:** **P2** · **Kategori:** `LOGIC` / `UX` · **Omfang:** S
- **Eksakt `fil:linje`:** `MuscleTargetEditorSheet.kt:242-255, 281, 289`, `MuscleGroupTarget.kt:39`, `ProgramBuilderExerciseCard.kt:573-575`.
- **Anbefaling:** Hold `Switch`-ændringer i lokal draft-state indtil `"Save targets"`, tillad `0` på `FOREARMS`, og vis kun `", rounded down"` i `backoffPercentLine` når `rounded != raw`.

#### `LOGIC-018` — `CustomProgressionBottomSheet` tvinger `backoffSetCount >= 1`, `CustomNumpad` tillader `.` på `SETS`, og `AnalyticsViewModel`/`AnalyticsRepository` har død pipeline og rå `LocalDate.now()`
- **Prioritet:** **P2** · **Kategori:** `LOGIC` / `UX` · **Omfang:** S
- **Eksakt `fil:linje`:** `CustomProgressionBottomSheet.kt:123-125, 257-266`, `ProgramBuilderScreen.kt:635`, `AnalyticsViewModel.kt:161, 188-219, 438-470`, `AnalyticsRepository.kt:198, 237, 356`.
- **Anbefaling:** Tillad `backoffSetCount = 0` i `CustomProgressionBottomSheet`, deaktivér `.` på `SETS` i `ProgramBuilderScreen.kt:635`, fjern den ubrugte `_selectedExercise`-pipeline i `AnalyticsViewModel`, og injicér `today` i `AnalyticsRepository`.

#### `LOGIC-019` — `ExerciseNotesSheet` gemmer også ved `X`/luk, bruger `remember` og `LocalDate.now()`, og `TemplatePickerBottomSheet` mangler empty state
- **Prioritet:** **P2** · **Kategori:** `LOGIC` / `UX` · **Omfang:** S
- **Eksakt `fil:linje`:** `ExerciseNotesSheet.kt:93-112, 265`, `WorkoutCalendarScreen.kt:151`, `WorkoutCalendarComponents.kt:237-315`.
- **Anbefaling:** Gem kun ved `"Save"` i `ExerciseNotesSheet`, skift `remember` til `rememberSaveable` i `ExerciseNotesSheet.kt:95` og `WorkoutCalendarScreen.kt:151`, send `today: LocalDate` ind i `ExerciseNotesSheet`, og vis en empty state i `TemplatePickerBottomSheet` når `availableTemplatesByProgram.isEmpty()`.

#### `UI-009` — Kollapset `ExerciseGridCard` klipper `@8.5` i `"100×8 ... · Straight sets"` og trunkerer udstyr til `"Ba..."` / `"Ma..."`
- **Prioritet:** **P2** · **Kategori:** `UI` / `A11Y` · **Omfang:** S
- **Berørte goldens:** `workout-session-collapsed-2x-dark.png`, `workout-session-collapsed-large-font-dark.png`, `shell-today-2x-dark.png`
- **Eksakt `fil:linje`:** `ExerciseGridCard.kt:244-266, 312-339`.
- **Anbefaling:** Giv `Modifier.weight(1f, fill = false)` til `presetLabel` i stedet for `targetRx` (`linje 320-335`), så `targetRx` (`"100×8 @8.5"`) aldrig trunkeres før strateginavnet, og lad `equipmentTag` bryde ned på næste linje ved `fontScale >= 1.3f`.

#### `UI-010` — Destruktiv rød `"✓ Done"`-chip i sæt-slettetilstand og overflødig `"Finish workout"` i `"Editing"`-overflowmenu
- **Prioritet:** **P2** · **Kategori:** `UI` / `UX` · **Omfang:** S
- **Berørte goldens:** `log-card-delete-menu-dark.png`, `log-editing-topbar-menu-dark.png`
- **Eksakt `fil:linje`:** `ExerciseGridCard.kt:525-526`, `WorkoutCalendarScreen.kt:132-135`.
- **Anbefaling:** Brug neutral/primær farve på `"✓ Done"`-chippen, skjul `"Remove sets"` i `⋮`-menuen mens sæt-slettetilstand er aktiv, og skjul `"Finish workout"` i `⋮`-menuen under `"Editing"` af et afsluttet pas.

#### `UI-011` — `CycleStrip` trunkerer ved `1.0x`, `BlockDefaultCard` trunkerer `"Week ..."` på `360dp`, duplikeret `"Add day"` på tom Builder, og ikke-klikbare programkort
- **Prioritet:** **P2** · **Kategori:** `UI` / `UX` · **Omfang:** S
- **Berørte goldens:** `volume-cockpit-empty-dark.png`, `progression-pair-360-dark.png`, `program-builder-empty-light.png`
- **Eksakt `fil:linje`:** `CycleStrip.kt:65, 198-209`, `ProgramBuilderSheets.kt:522-538, 593-598`, `ProgramBuilderScreen.kt:420-456`, `TrainingProgramListScreen.kt:489-611`.
- **Anbefaling:** Brug `autoSize` eller kompakt tekst i `CycleStrip`, fjern `weight(1f)` fra `"Week X of Y"` i `BlockDefaultCard`, skjul `+ Add day`-tabben når `days.isEmpty()`, og tilføj `.clickable(onClick = onEdit)` på `ProgramCard`.

#### `UI-012` — Variant-tælling i `MuscleGroupHeader`, `⋮` på `FlatVariantGroupRow`, 2 primære CTA'er på fejlskærm, tvangsforfremmelse i `toggleMuscle`, synlig bundbar i `isBatchAddMode` og UK/US stavning
- **Prioritet:** **P2** · **Kategori:** `UI` / `UX` · **Omfang:** S
- **Berørte goldens:** `exercise-library-dark.png`, `exercise-library-load-failed-dark.png`, `exercise-library-no-match-dark.png`
- **Eksakt `fil:linje`:** `ExerciseLibraryList.kt:71-76, 274, 438-450`, `ExerciseLibraryScreen.kt:160-165, 295-303, 350-351`, `EditExerciseViewModel.kt:91-140`, `IronLogScaffold.kt:397-408`.
- **Anbefaling:** Tæl grupperede rækker i `MuscleGroupHeader`, brug `ChevronRight` på `FlatVariantGroupRow`, skjul `+ Create exercise` FAB ved load-fejl, lad fravalg af primær muskel sætte `primaryMuscle = null`, skjul `BottomNavBar` under `isBatchAddMode`, og ensret til US `"Favorite"`.

#### `UI-013` — `KeyLiftPickerSheet` strækkes til fuld skærmhøjde (`55%` tom), `"Clear all"` bruger destruktiv rød + dialog, og 5. udstyrs-chip klippes i `QuickExercisePickerSheet`
- **Prioritet:** **P2** · **Kategori:** `UI` / `UX` · **Omfang:** S
- **Berørte goldens:** `progress-keylift-picker-dark.png`, `ai-coach-studio-picker-dark.png`, `picker-dark.png`
- **Eksakt `fil:linje`:** `KeyLiftPickerSheet.kt:85, 97`, `AiExportExercisePickerSheet.kt:115-126, 184-196`, `QuickExercisePickerSheet.kt:215-245`.
- **Anbefaling:** Fjern `Modifier.weight(1f)` på `LazyColumn` i `KeyLiftPickerSheet`, fjern `error`-farven og bekræftelsesdialogen på `"Clear all"` i `AiExportExercisePickerSheet`, og tilføj `scrollAwareFadeEdges` på udstyrs-chiprækken i `QuickExercisePickerSheet`.

#### `UI-014` — Trunkering i `IronLogSettingRow` ved `1.3x`, dobbelt advarselsikon og skævt `2.0x`-layout i `BackupScreen`, samt orphan `"1"` i `VolumeCockpitPanels`
- **Prioritet:** **P2** · **Kategori:** `UI` / `A11Y` · **Omfang:** S
- **Berørte goldens:** `settings-large-font-dark.png`, `backup-dark.png`, `backup-2x-dark.png`, `volume-cockpit-fit-dark-large-font.png`
- **Eksakt `fil:linje`:** `IronLogSettingRow.kt:76`, `BackupScreen.kt:294-317, 433-472`, `VolumeCockpitPanels.kt:408`.
- **Anbefaling:** Sæt `maxLines = 3` på `subtitle` i `IronLogSettingRow`, fjern det ekstra `TriangleAlert`-ikon i `BackupScreen.RestoreCard`, stack `BackupStatus`-kolonner ved `>= 1.7f`, og brug `"week\u00A01"` i `VolumeCockpitPanels.kt:408`.

#### `TEST-001` & `TEST-002` — Selvmodsigende testfixtures og manglende dark/1.3f test-assertions (`Testdata` / `Test`)
- **Prioritet:** **P2 / P3** · **Kategori:** `Testdata` / `Test` · **Omfang:** S
- **Berørte goldens:** `progress-key-lift-pr-dark.png`, `workout-session-per-side-dark.png`, `workout-session-active-dark.png`, `numpad-dark.png`, `program-builder-empty-light.png`, `volume-cockpit-loading-light.png`, `volume-cockpit-light-large-font.png`
- **Eksakt `fil:linje`:** `ProgressScreenScreenshotTest.kt:191-200`, `WorkoutSessionScreenshotTest.kt:85-160`, `CustomNumpadScreenshotTest.kt:30-55`, `WorkoutSetRowScreenshotTest.kt:140`, `CycleStripTest.kt:48-60`.
- **Anbefaling:** Ret `progress-key-lift-pr-dark.png`-fixturen så `recentPrs` matcher `isPr = true`; sæt `isPerSide = true` (og vis det i UI) i `workout-session-per-side-dark.png`; send et reelt `activeFocusTarget` og `onCancel` i `workout-session-active-dark.png` og `numpad-dark.png`; tilføj `1.3f` no-clipping assertion i `WorkoutSetRowScreenshotTest`; wrap `CycleStripTest` i mørk `Surface`; og generér `-dark.png` for de 3 light-only goldens.

---

## 7. Kvalitetsscoring (1–5)

| # | Dimension | Score (1–5) | Konkret begrundelse |
|---|---|---|---|
| 1 | **Visuelt hierarki & Læsbarhed** | **3.5 / 5** | Stærk typografisk skala (`tnum` overalt) og god kontrast på primære tal ved `1.0x`, men trækkes ned af takket venstrekant i `ExerciseLibraryList` (`UI-008`), svag kontrast på `VolumeBar` (`1.22:1`, `UI-005`) og trunkering i `NextSessionCard`, `CycleStrip` og `MuscleTargetEditorSheet`. |
| 2 | **Layout, Spacing & Alignment** | **3.0 / 5** | God `16dp`/`12dp` grundrytme på kort ved `1.0x`, men alvorlig sammenpresning på `Today` hvor op til 6 faste barer tager `538dp` af `640dp` (`UX-001`), overfyldt `KeyLiftPickerSheet` med `55%` tom plads (`UI-013`), og skæv label-justering i `IndustrialStepper` (`A11Y-002`). |
| 3 | **Designsystem-konsistens & Komponentgenbrug** | **3.5 / 5** | Veludbygget `ui/components/`-lag og nul rå hex-farver i skærmene, men `Haze` mangler helt trods `DESIGN.md:280, 310` (`DS-001`), 3 forskellige multi-select række-mønstre bruges på tværs af sheets (`DS-002`), og 5 rå `.sp`-værdier ligger uden for `ui/theme/` (`DS-004`). |
| 4 | **Farve- & Kontrastkvalitet (Mørkt/Lyst tema)** | **3.5 / 5** | Mørkt tema (`#0D0F12` / `#15181D` / `#1C2026`) står skarpt og roligt, men `IndustrialStepper` (`2.79:1` / `2.08:1`), `SheetDragHandle` (`2.25:1` / `1.86:1`), `VolumeBar` (`1.22:1` / `1.14:1`) og `AiActionItemCard`-badges i light mode (`4.07:1`) fejler WCAG-kravene. |
| 5 | **Interaktionsdesign & Flow-effektivitet** | **3.0 / 5** | Sæt-logning på `Today` er hurtig ved `1.0x`, men first-use/program-aktiveringsflowet er brudt (`"Continue"` har død `"selected_program_id"`, `LOGIC-003`), programkort kan ikke klikkes direkte (`UI-011`), `onNumpadNext()` hopper i forkert rækkefølge i Builder (`LOGIC-011`), og `RestTimerBar` forsvinder ved faneskift (`LOGIC-006`). |
| 6 | **Træningsergonomi ("Træt hjerne" / 1-hånds brug)** | **2.5 / 5** | Numpad og sæt-rækker er gode ved `1.0x`, men `+`/`−` på numpad'en hopper fra placeholder `"80"` til `"2.5 kg"` (`LOGIC-009`), 3 modale dialoger afbryder aktiv træning (`UX-002`), `PostWorkoutSurveyDialog` tvinger `"Discard metrics?"` ved tom formular (`UX-003`), og skærmbudgettet kollapser med numpad + timer åben (`UX-001`). |
| 7 | **Informationsarkitektur & Copywriting** | **3.0 / 5** | Klar terminologi i hovedkomponenterne, men `Today` kalder en tom DB uden program for `"This is a rest day in your 7-day rotation"` (`LOGIC-003`), `VolumeCockpit` viser `"⚠ 0 muscles in band"` i Deload-ugen (`LOGIC-012`), `ExerciseSlotEditSheet` viser modstridende rep-tal og `"the block (the block)"` (`UX-004`), og `AiReportEngine` skriver `"assumes RPE10"` for RPE 8 (`LOGIC-010`). |
| 8 | **Domænelogisk Konsistens & Korrekthed** | **2.0 / 5** | To P0-fejl (`BlockWeekSync` konverterer back-offs til 100%-vægt topsæt i `LOGIC-001`; igangværende sæt tæller `0` i `RotationVolumeBar` i `LOGIC-002`), brudt `DoubleProgression` og `StraightSets`-regression (`LOGIC-004`, `LOGIC-005`), `ActualRepPrCalculator` der vælger laveste reps først (`LOGIC-008`), og hviletimer der sletter sin egen deadline ved swipe fra Recents (`LOGIC-007`). |
| 9 | **Tilgængelighed (WCAG, Touch Targets, Large-Font `1.3f`/`2.0f`)** | **2.5 / 5** | Omfattende klipning ved `1.3f` og `2.0f` (`"set 2 · 85"` uden `%`, `"Apply strate"`, `"Baseline 20 · this ..."`, `"Bodyweig"`, FAB-overlap på `ProgramList`, `5dp`/`-56dp` skærmbudget på `Today`), `40×48dp` touch-target i `RowTrailingIconButton`, og TalkBack-fejl på bundbar, Switch-rækker og `AiActionItemCard`. |
| 10 | **Samlet Produktmodenhed** | **3.0 / 5** | Visuelt og teknisk tæt på et højprofessionelt løfteværktøj ved `1.0x`, men de kritiske logikfejl i periodisering/progression, skærmbudget-kollapset på `Today` og large-font klipningerne skal rettes før produktionsfrigivelse. |

---

## 8. Prioriteret Handlingsplan

### Fase 1: Quick Wins (Høj effekt, lav kompleksitet — `S`-opgaver med P0/P1-prioritet)
1. **Fix `BlockWeekSync` & `withSetsFromStrategy` (`LOGIC-001`, P0):** Sæt `sets = 1` når et `BLOCK_DEFAULT` back-off slot skifter til en uge med `backoffSets == 0` (`BlockWeekSync.kt:34`, `ProgramBuilderModel.kt:245`).
2. **Medtag dagens igangværende gennemførte sæt i `RotationVolumeBar` (`LOGIC-002`, P0):** Kombinér gennemførte hard sets fra det åbne pas på `Today` ind i `_muscleVolumes` (`WorkoutSessionViewModel.kt:630-678`).
3. **Ret `ActualRepPrCalculator` til at vælge højeste e1RM fremfor laveste rep-tal (`LOGIC-008`, P1):** Ret `ActualRepPrCalculator.kt:17-20` så både `ProgressScreen` (`Key lifts`) og `ExerciseLibraryScreen` (`E1RmBadge`) viser det reelle topsæt.
4. **Frigør skærmbudget under numpad og bevar `RestTimerBar` på tværs af faner (`UX-001`, `A11Y-001`, `LOGIC-006`, P1):** Skjul `FinishWorkoutBar` når `CustomNumpad` er åben (`!showNumpad` i `IronLogScaffold.kt:340`), bevar `workoutEntry` på tværs af bundfaner (`IronLogScaffold.kt:102`), og fjern den duplikerede `onTimerFinished`-collector i `WorkoutCalendarScreen.kt:131-135`.
5. **Bevar hviletimerens deadline ved Recents-swipe og `AUDIOFOCUS_LOSS` (`LOGIC-007`, P1):** Fjern `timerManager.stopTimer()` fra `WorkoutTimerService.kt:175, 263` og tjek `isRunning` i `MyMenuApp.onCreate`.
6. **Ret Numpad `+`/`−` fallback på `suggestedWeight`, `"Last X×Y"`-synlighed og `AiReportEngine` RPE-tekst (`LOGIC-009`, `LOGIC-010`, P1):** Brug `exWithSets?.suggestedWeight` i `WorkoutSessionInput.kt:205`, flyt `lastLine` ud af `targetRx?.let` i `ExerciseGridCard.kt:307`, og ret `"assumes RPE10"` til `"assumes RPE8"` i `AiReportEngine.kt:377, 390`.
7. **Fjern unødige dialoger og selvmodsigelser i `PostWorkoutSurveySheet` og `VolumeCockpit` Deload (`UX-002`, `UX-003`, `LOGIC-012`, P1):** Fjern `"Delete exercise?"`- og `"Leave this session?"`-dialogerne under træning, tjek `isDirty` før `"Discard metrics?"`, og vis neutral Deload-status i `VolumeCockpitScreen`.
8. **Fix de vigtigste `1.3f`/`2.0f` klipninger (`UI-001`, `UI-003`, `UI-006`, `UI-007`, `UI-008`, P1):** Ret `UnifiedSetRow`-etiket og prik-overlap (`WorkoutSetRowComponents.kt:193-235`), fix `minFontSize` i `IronLogButtons.kt:108`, giv `MuscleTargetRow` `maxLines = 2`, flyt `AddDayTab` ind i scroll-rækken i `ProgramBuilderDayTabs.kt:135`, og fjern den tomme stjerne-boks for ikke-favoritter i `ExerciseLibraryList.kt:271, 449`.

### Fase 2: Strukturelle Forbedringer (Kerneflows, progressionsmotor, skærmbudget & SSOT — `M`-opgaver)
1. **Reparér First-Use, Program-aktivering og `"Continue"`/`"Start workout"`-flowet (`LOGIC-003`, P1):** Kobl `"Continue"` i `TrainingProgramListScreen` og `"Start workout"` på `Today` direkte til næste planlagte programdag, og skeln i `NoWorkoutContent` mellem *intet aktivt program*, *klar til næste programdag* og *reel hviledag*.
2. **Færdiggør `DoubleProgression` og `StraightSets`-regression (`LOGIC-004`, `LOGIC-005`, P1):** Persistér `targetReps` i `LoggingRepository.SlotUpdate`, vis `weight × reps` på `NextSessionCard`, håndtér `rpe == null` konsistent, og lad `StraightSets` evaluere regression når sidste sæt eller `>= 50%` af arbejdssættene fejler.
3. **Foren volumen-, mål- og PR-beregninger på tværs af skærme (`LOGIC-011` til `LOGIC-015`, P1):** Send `rotationFactor` med til alle `computeEffectiveTarget`-kald, del periodedatoer eksakt mellem `ProgressScreen` og `AiExportViewModel`, vis `E1RmBadge` på `VariantGroup`-rækker og i `BrandPickerBottomSheet`, og knytt AI `AdjustTarget` til `slotId`/`dayId`.
4. **Kollaps `DateStrip` under aktivt træningspas og indfør `Haze` på barer (`UX-001`, `DS-001`, P1):** Reducér den faste chrome på `Today` fra `538dp` til under `260dp`, så øvelseslisten har luft i både kollapset og udvidet tilstand.
5. **Ensret sletteregler på øvelser, `KeyLiftPickerSheet` og multi-select rækker (`UX-005`, `DS-002`, P1/P2):** Tillad kun sletning af custom øvelser (eller arkivér standardøvelser konsistent), indlæs hele øvelsesbiblioteket i `KeyLiftPickerSheet`, fjern `MetricHelpSheet`, og brug `IronLogSelectableRow` overalt.

### Fase 3: Polish, Kontrast, Semantik & Test-hygiejne (`P2` / `P3`)
1. **Løft komponent-kontraster og touch targets (`A11Y-002` til `A11Y-006`, `UI-005`):** Ret kontrast i `IndustrialStepper`, `SheetDragHandle`, `VolumeBar` og `AiActionItemCard`-badges, øg `setCellVisual` til `0.80f` (`≥ 7:1` AAA), og ret `RowTrailingIconButton` til `48×48dp`.
2. **Ryd op i TalkBack-semantik, rå `.sp`-tokens og død ViewModel-kode (`A11Y-005`, `DS-004`, `DS-005`, `LOGIC-016` til `LOGIC-019`):** Brug `.toggleable` på Switch/Checkbox-rækker, flyt de 5 rå `.sp`-værdier ind i `Theme.kt`, fjern den døde `_selectedExercise`-pipeline i `AnalyticsViewModel`, og brug `rememberSaveable` + injiceret `today: LocalDate`.
3. **Opdatér selvmodsigende Roborazzi-fixtures og tilføj `1.3f`-klipningstest (`TEST-001`, `TEST-002`):** Ret `progress-key-lift-pr-dark.png`, `workout-session-per-side-dark.png`, `workout-session-active-dark.png`, `numpad-dark.png`, `CycleStripTest` samt `1.3f`-assertionen i `WorkoutSetRowScreenshotTest`.
