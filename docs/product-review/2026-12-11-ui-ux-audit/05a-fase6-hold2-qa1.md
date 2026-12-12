# FASE 6 – Uafhængig QA-revisor `QA1` (Visuelt Design, Pladsbudget & Golden-dækning)

**Dato:** 2026-12-12  
**Rolle:** Hold 2 `QA1` — uafhængig kritisk revisor (uden deltagelse i Hold 1)  
**Grundlag:** Direkte kodelæsning i `app/src/main/java/com/example/mymenuapp/`, kontrastmålinger via `uimeasure.py`, design-grep på tværs af kodebasen samt direkte visuel inspektion af **49 Roborazzi-goldens** i `app/src/test/screenshots/*.png` mod Handlingsplan `v1` (`04-fase5-detaljeret-handlingsplan-v1.md`).

---

## Samlet vurdering af Handlingsplan `v1` (Visuelt & Pladsbudget)

Handlingsplan `v1` rammer rigtigt på de mest akutte enkeltfejl (`AP-01`, `AP-02`, `AP-06`, `AP-08`), men introducerer **flere alvorlige layout-, kontrast- og typografiregressioner**, fordi tre centrale forslag (`AP-04`, `AP-13`, `AP-14`, `AP-22`) ikke er regnet igennem mod IronLogs faktiske `360dp`-pladsbudget og token-forbrug i koden:
1. **`AP-13`** vil klemme `KG`/`REPS`/`RPE`-kolonnerne til `27–34dp` på `360dp` ved at indsætte en `PREV`-kolonne og lægger en `9`-tegns `"Log set ✓"`-knap + ekstra `"Done"`-knap ind i et `CustomNumpad`, der allerede er mættet ved `304–360dp`.
2. **`AP-04`** flytter Light `surfaceContainer` til `#EEF2F6` (`1.04:1` mod `#F4F6F9`), mens over 20 kort-komponenter i kodebasen stadig læser `MaterialTheme.colorScheme.surfaceContainer` direkte og kun `IndustrialSectionCard` nævnes i risikoafsnittet.
3. **`AP-22`** ændrer `displayLarge/displayMedium/displaySmall` og introducerer `FontWeight(400)/(600)` uden at tage højde for, at `robotoFlex()` kun loader vægtene `500/650/800`, og at `displayMedium` driver aktive sæt-celler (`SwipeAdjustCell`), `NumpadButton`-cifre og `KpiValueText`.
4. **`AP-14`** folder et helt redigeringskort ud inline over `CustomNumpad` i `ProgramBuilderScreen`, hvor fast top-chrome allerede optager `~310dp` (`640dp`-skærme får `0dp` synligt redigeringskort).
5. Derudover har de **355 goldens** oversete visuelle fejl på `Today` (`2.0×`/`640dp`), `RotationVolumeBar`, `ExerciseFilterBar`, `WholeBodyStats`, `AiExportScreen`, `ProgramList`, `DateStrip`, `Skeleton` og blinde viewport-huller (0 landscape/tablet-goldens).

---

## Oversigt over verificerede fund (`QA1-01` – `QA1-15`)

| ID | Kategori | Berørt (`AP-XX` / `NYT FUND`) | Kort konklusion | Anbefalet prioritet |
|---|---|---|---|---|
| **QA1-01** | `Ny UX/Layout-regression i v1` | `AP-13` | `PREV`-kolonne + `"Done"`/`"Log set ✓"` sprænger `360dp` og `304dp` side-dock | `P0` |
| **QA1-02** | `Ny UX/Layout-regression i v1` | `AP-04` | `#EEF2F6` `surfaceContainer` ødelægger 20+ kort; `WARNING`-tint måler `1.19:1` | `P0` |
| **QA1-03** | `Teknisk/Android-fejl i v1` | `AP-22` | `displayMedium -> 34.sp` knuser sætceller/numpad/KPI; `400/600` mangler i `robotoFlex` | `P1` |
| **QA1-04** | `Ny UX/Layout-regression i v1` | `AP-14` | Inline `ExerciseSlotCard` + `CustomNumpad` + `310dp` header efterlader `≤0dp` på `640dp` | `P1` |
| **QA1-05** | `Overset flade/fejl` | `NYT FUND` (`AP-03`/`AP-12`) | `Today` `2×`/`640dp`: dobbelt topbar-trunkering + kolonneheadere skubbes ud af viewport | `P1` |
| **QA1-06** | `Overset flade/fejl` | `AP-12` / `NYT FUND` | `k1-musclebar-360dp`: `"Quads 10/10"` klippes i højre kant trods fade | `P1` |
| **QA1-07** | `Overset flade/fejl` | `AP-03` / `AP-16` / `NYT FUND` | `ExerciseFilterBar` klipper `"Favorite"` på `360dp`; `2× FlowRow` æder `~43%` højde; flydende ★ | `P1` |
| **QA1-08** | `Overset flade/fejl` | `AP-19` / `AP-33` / `NYT FUND` | `WholeBodyStats` er 3 smalle kolonner (`104dp`), ikke 2×2; `Haze` grumser kort ved `2×` | `P2` |
| **QA1-09** | `Overset flade/fejl` | `AP-08` / `AP-24` / `NYT FUND` | `AiExport` `2×`: tekstkollision i statusrække, 4 tomme periodetabs og skåret `"Summary"`-tekst | `P1` |
| **QA1-10** | `Teknisk/Android-fejl i v1` | `AP-05` / `NYT FUND` | 11 oversete `RoundedCornerShape`-afvigelser (`24/12/4/2dp`, `50%`) vil knække ny design-gate | `P1` |
| **QA1-11** | `Bedre/enklere UI-koncept` | `AP-21` / `AP-27` / `NYT FUND` | `ProgramCard` inkonsistent ugeformat (`Week 1 of 4` vs `week 1/4`) og klemt `[Active]`-pille | `P2` |
| **QA1-12** | `Overset flade/fejl` | `AP-04` / `AP-21` / `NYT FUND` | `DateStrip` `isPartial` (`◠`) ligner brudt ikon; `isMissed` usynlig (`1.26:1`) i Light Mode | `P1` |
| **QA1-13** | `Overset flade/fejl` | `AP-07` / `AP-29` / `NYT FUND` | `SkeletonBox` wireframe-gitter i Dark; `2× RestTimerBar` løsrevet layout; `TopBarTimerPill < 48dp` | `P1` |
| **QA1-14** | `Prioriterings-/Rækkefølgefejl` | `AP-15` / `AP-26` / `AP-31` | `AP-15` fejllæser eksisterende `"Start empty workout"`; `PostSession` bundklip ved `2×` er P1 | `P1` |
| **QA1-15** | `Manglende acceptkriterier` | `AP-03` / `AP-04` / `AP-20` | 355 goldens mangler landscape/tablet, dialog-goldens og ægte `RestTimerDone 2×` | `P1` |

---

## Detaljerede QA-fund

### `QA1-01` — `Ny UX/Layout-regression i v1`
- **Berørt opgave-ID & Flade:** `AP-13` · `ExerciseGridCard`, `UnifiedSetRow`, `CustomNumpad` (`workout-session-active-dark.png`, `numpad-fit-640-dark.png`, `numpad-warning-light.png`) · `ExerciseGridCard.kt:612`, `WorkoutSetRowComponents.kt:85-92, 680-691`, `CustomNumpad.kt:154-185, 242-296, 320-364, 522`.
- **Kritisk analyse med pixel-/dp-/kodebevis:**
  1. **Pladsbudgettet i `UnifiedSetRow` på `360dp` bryder sammen med `PREV`-kolonne:** På en `360.dp` skærm trækker `WorkoutSessionScreen` `32.dp` skærmpadding fra (`328.dp` kortbredde), og `ExerciseGridCard.kt:612` trækker `16.dp + 8.dp = 24.dp` indre padding fra, hvilket efterlader `304.dp` rækkebredde. Faste kolonner (`SetLabelColumnWidth = 72.dp` + `CheckColumnWidth = 56.dp` + `4 × 8.dp` gaps = `160.dp`) efterlader i dag præcis **`144.dp`** til de tre redigerbare celler (`KG = 55.2.dp`, `REPS = 44.4.dp`, `RPE = 44.4.dp` — allerede med kun `47.2.dp` indre tekstbredde til `"102.5"` i `KG`!). Indsætter `AP-13` en 6. kolonne `PREV` (`≥ 48.dp` for Android touch target + `8.dp` ekstra gap = `56.dp`), falder den resterende bredde til **`88.dp`** fordelt på 3 celler: **`KG = 33.7.dp` (`25.7.dp` tekstplads!), `REPS = 27.1.dp`, `RPE = 27.1.dp`**. Det gør talfelter ulæselige og umulige at ramme med svedige fingre. Gøres `PREV` smallere (`36–40.dp`), overtræder 1-tap kopiering Androids `48dp` minimumsmål.
  2. **`NumpadEchoStrip` og 1/4-knapbredden i `CustomNumpad` kan ikke bære `AP-13`'s tekster:** I `numpad-fit-640-dark.png` og `numpad-warning-light.png` er `NumpadEchoStrip` (`328.dp` bred på `360dp`; kun `272.dp` bred i `AP-03`'s `304.dp` side-dock!) allerede fyldt af `[Cancel (min 48dp+16dp)] + [KG] + [150] + [Squat · Set 3 (min 72dp)]`. At tilføje endnu en `≥ 48dp` `"Done"`-knap ind i striben maser `echoValue` og `echoContext` sammen. Samtidig giver `NumpadKeyGrid` hver knap `(328 - 24) / 4 = 76.dp` på `360dp` (og kun `(272 - 24) / 4 = 62.dp` i `304dp` side-dock!). `"Save"` (4 tegn) passer, men `"Log set ✓"` (9 tegn, `maxLines = 1, softWrap = false`, `CustomNumpad.kt:522-523`) vil skrumpe ned til `14dp`-gulvet eller klippe på `62–76dp` bredde.
- **Konkret krav til revidering i Fase 7 (`v2`):**
  - Drop en separat `PREV`-kolonne i `UnifiedSetRow`. Vis i stedet forrige pas' sæt som en kompakt reference-chip/linje lige over det aktive sæt eller som tapbar undertitel under selve sæt-rækken ved aktivt kort (fuld bredde, `48dp` touch target via række-chip, `0dp` stjålet fra `KG/REPS/RPE`).
  - I `CustomNumpad` beholdes primærknappen på maks. 5 tegn (`"Log ✓"` i aktivt pas / `"Save"` i Builder), og sekventiel opdatering uden logning placeres som kompakt ikon+tekst-handling `"Apply"` kun ved redigering af et allerede logget/planlagt sæt — eller bevar den nuværende rene model med tydelig `"Log ✓"` primær og `"Next"` sekundær.
- **Anbefalet prioritet & effekt:** `P0 – Kritisk` · Forhindrer en direkte ubrugelig `360dp`-sættabel og knuste knapper i både portræt og `304dp` landscape-dock.

---

### `QA1-02` — `Ny UX/Layout-regression i v1`
- **Berørt opgave-ID & Flade:** `AP-04` · Alle Light Mode-skærme (`Theme.kt:118-123, 320-328, 481-497`, `IndustrialSectionCard.kt:28`, `IndustrialStepper.kt:148-200`, `ProgressScreenComponents.kt:286`, `ProgramBuilderExerciseCard.kt:173`, `ExerciseGridCard.kt:286`, `GroupedCardItem.kt:83`, `IronLogScaffold.kt:1002`).
- **Kritisk analyse med pixel-/dp-/kodebevis:**
  1. **Silent regression på 20+ kort i Light Mode:** `AP-04` ændrer Light Mode `surfaceContainer` fra `#FFFFFF` til `#EEF2F6`, men `AP-04` pkt. 11 advarer kun om `IndustrialSectionCard`. En fuld grep af `app/src/main/java` viser **over 20 direkte kaldsteder** af `MaterialTheme.colorScheme.surfaceContainer` til hovedkort og nav-bar (`KpiTile` `ProgressScreenComponents.kt:286`, `ExerciseSlotCard` `ProgramBuilderExerciseCard.kt:173`, `ExerciseGridCard.kt:286`, `GroupedCardItem.kt:83`, `ExportSection` `AiExportScreen.kt:527`, `VolumeRotationCard` `ProgramBuilderVolumeCard.kt:70`, `LedgerTile` `LedgerRowView.kt:87`, `SettingsCard` `SettingsScreen.kt:310`, `BackupScreen.kt:532`, `PostSessionFlashScreen.kt:472, 602`, `ProgressScreen.kt:379`, `BottomNavBar` `IronLogScaffold.kt:1002`). Målt med `uimeasure.py`: `#EEF2F6` mod `#F4F6F9` har **`1.04:1`** kontrast (lavere end `#FFFFFF` mod `#F4F6F9` = `1.08:1`), og `#D8DDE6` (`CardHairline`) mod `#F4F6F9` måler kun `1.26:1`. Alle disse kort vil blive matte lysegrå uden tydelig adskillelse, hvis ikke `CardContainer` indføres og rulles ud på alle 20+ steder samlet.
  2. **Manglende adskillelse i `IndustrialStepperButton`:** `IndustrialStepperButton` (`IndustrialStepper.kt:164-241`) har i dag ingen parameter for `standalone` vs. indlejret i `IndustrialStepperCard`. Desuden kaldes den inde i `IronLogOverflowMenu` (`ScaffoldBars.kt:575`) på `surfaceContainerHighest` (`#DCE2EA`) — hvis standalone bruger `#E5EAF0` (`surfaceContainerHigh`) inde i `#DCE2EA`, er fladekontrasten `1.07:1` (kun `ControlOutline` `#6F7787` redder den med `3.72:1`).
  3. **`SignalRole.WARNING` light-tint måler `1.19:1`:** Målt på `Theme.kt:485`: `#8A5A00` @ `0.12f` alpha oven på `#FFFFFF` bliver `#F1EBE0` (`1.19:1` mod `#FFFFFF` — direkte synligt som bleg beige i `tokens-light.png`). `AP-04` pkt. 4 nævner problemet, men pkt. 6 og 8 udelader den konkrete rettelse i `signalPalette(SignalRole.WARNING)`!
- **Konkret krav til revidering i Fase 7 (`v2`):**
  - Definér `val CardContainer: Color` (`surfaceContainerLowest` `#FFFFFF` i Light, `surfaceContainer` `#1C2026` i Dark) i `Theme.kt` og migrér **samtlige 20+ kortkomponenter** (inkl. `BottomNavBar`) i samme commit som `surfaceContainer`-rampen.
  - Tilføj eksplicit `standalone: Boolean = false` (eller `containerColor`/`border`) på `IndustrialStepperButton`, og overvej `ControlOutline` `#6F7787` på kortkanter i Light eller øget kontrast på `CardHairline` (`#C4C9D4` = `1.66:1` mod `#FFFFFF`).
  - Ret `Theme.kt:485` eksplicit i `AP-04` til at returnere `WarningContainerLight` (`#FFE08A`, målt `4.60:1` med `#8A5A00`) i Light Mode.
- **Anbefalet prioritet & effekt:** `P0 – Kritisk` · Undgår at hele Light Mode mister kortadskillelsen under implementeringen af `AP-04`.

---

### `QA1-03` — `Teknisk/Android-fejl i v1`
- **Berørt opgave-ID & Flade:** `AP-22` · `Theme.kt:44-56, 202-261`, `CustomNumpad.kt:68, 217, 228, 489`, `WorkoutSetRowComponents.kt:740`, `ProgressScreenComponents.kt:381, 385`, `PostSessionFlashScreen.kt:287, 627`, `IronLogScaffold.kt:776`, `IronLogScreenHeader.kt:43, 70, 95`.
- **Kritisk analyse med pixel-/dp-/kodebevis:**
  `AP-22` foreslår at "rette" typografien ved at sætte `displayLarge 44.sp → displayMedium 34.sp → displaySmall 28.sp → headlineLarge 24.sp → headlineMedium 20.sp → headlineSmall 18.sp → titleLarge 18.sp/600 → titleMedium 16.sp/600 → bodyLarge 15.sp/400 → bodyMedium 14.sp/400 → bodySmall 12.sp/400`. Kodeverifikation afslører **4 direkte tekniske fejl**:
  1. **`robotoFlex()` i `Theme.kt:45` har kun vægtene `500, 650, 800`:** `FontWeight(400)` og `FontWeight(600)` er slet ikke registreret i fontfamilien (jf. kommentar i `IronLogScreenHeader.kt:70`: *"Kun 500/650/800 findes i Roboto Flex; SemiBold (600) blev afrundet til 650 i stilhed"*). `bodyLarge`/`bodyMedium` i `400` vil enten falde tilbage til `500` eller kræve udvidelse af `robotoFlex()`.
  2. **`displayMedium` (`24.sp → 34.sp`) er appens aktive celle-/numpad-/KPI-token:** Grep viser alle kaldsteder: `WorkoutSetRowComponents.kt:740` (aktiv `SwipeAdjustCell`, kun `44–55dp` bred og `48dp` indre højde!), `CustomNumpad.kt:489` (alle taster `0–9`, `.` i `56dp` knapper — `44dp` i `AP-03`!), `ProgressScreenComponents.kt:385` (`KpiValueText` i `104dp` 1/3-kort) og `PostSessionFlashScreen.kt:627`. At sætte `displayMedium` op til `34.sp` (bredde `118`, vægt `800`) vil sprænge aktive sæt-celler og numpad-knapper ved `1.3×`/`2.0×`.
  3. **`displayLarge` (`36.sp → 44.sp`) forstørrer `NumpadEchoHeight` og `RestTimerBar`:** `CustomNumpad.kt:68` beregner stribens højde direkte fra `displayLarge.lineHeight`, og `ScaffoldBars.kt:354` bruger `displayLarge` til `1:42` i den `72dp`-høje `RestTimerBar`.
  4. **`displaySmall` (`32.sp → 28.sp`) krymper appens 4 rod-overskrifter** (`Today`, `Programs`, `Exercises`, `Progress` i `IronLogScaffold.kt:776` og `IronLogScreenHeader.kt:43, 95`), mens `headlineSmall` og `titleLarge` begge bliver `18.sp` (nul skelnen).
- **Konkret krav til revidering i Fase 7 (`v2`):**
  - Frigør først `SwipeAdjustCell`, `NumpadButton`, `KpiValueText`, `StatTile` og `TimerReadout` fra M3 `displayLarge/displayMedium` ved at flytte dem til eksplicitte semantiske tokens (`IronLogActiveCellValue = 24.sp`, `IronLogNumpadDigit = 24.sp`, `IronLogTimerValue = 36.sp`, `IronLogKpiValue = 24.sp`).
  - Behold derefter `displaySmall = 32.sp` til rod-skærme, og skab en ren monoton skala uden sammenfald (`displayLarge 40 → displayMedium 36 → displaySmall 32 → headlineLarge 28 → headlineMedium 22 → headlineSmall 20 → titleLarge 18 → titleMedium 16 → bodyLarge 15 → bodyMedium 14 → bodySmall 13`, hvor vægte matches til `500/650/800` eller udvidet `robotoFlex(listOf(400, 500, 650, 800))`).
- **Anbefalet prioritet & effekt:** `P1 – Høj` · Forhindrer knuste cifferceller, ødelagte numpad-taster og falske fontvægte.

---

### `QA1-04` — `Ny UX/Layout-regression i v1`
- **Berørt opgave-ID & Flade:** `AP-14` · `ProgramBuilderScreen` (`program-builder-dark.png`, `program-builder-edit-sheet-dark.png`) · `ProgramBuilderScreen.kt:419-540, 680-732`, `ProgramBuilderHeader.kt:51-139`, `ProgramBuilderDayTabs.kt:128-180`, `ProgramBuilderVolumeCard.kt:61-120`, `ProgramBuilderExerciseCard.kt:169-236`.
- **Kritisk analyse med pixel-/dp-/kodebevis:**
  Målt i `program-builder-dark.png` og verificeret i koden bruger Builderens faste øvre chrome allerede **~310.dp** før den første øvelse:
  - `ProgramBuilderHeader` (`< Programs`, `Saved 07:24`, `Make active`, `Upper/Lower Strength`, `ProgramBuilderHeader.kt:60-139`): `~108.dp`
  - `DayTabsRow` + dag-header `"Lower 1 — Squat · 3 exercises ⋮"` (`ProgramBuilderDayTabs.kt:128-180`): `~136.dp`
  - `VolumeRotationCard` (`ProgramBuilderVolumeCard.kt:61-120`): `~56.dp` + padding `10.dp`
  Når `AP-14` vil folde `ExerciseSlotCard` ud **inline i listen** med `2×2` taktil kontrol-grid (`Sets`, `Reps`, `Target RPE`, `Start kg`, `Rest`), progressionsrække og `[Note][Swap][Remove]` (`~280–340.dp` højde) **samtidig** med at `CustomNumpad` er dokket i bunden (`NumpadHeight + NumpadEchoHeight + 16.dp ≈ 348.dp` i `ProgramBuilderScreen.kt:481`, plus navigation bar):
  - På en `640dp` telefon: `640 - 310 (top) - 348 (numpad) = -18.dp` -> **0dp synlig plads** til det udfoldede kort!
  - Selv på en `800dp` telefon: `800 - 310 - 348 = 142.dp` -> kun 1/3 af det udfoldede kort kan ses over numpaden, så brugeren må scrolle inde i det lille vindue mellem numpad og top-chrome, hver gang de trykker `Reps` -> `Start kg` -> `RPE`.
  Samtidig er `program-builder-dark.png` i dag meget roligere end `Today`: de kollapsede kort fylder kun ~`72dp`.
- **Konkret krav til revidering i Fase 7 (`v2`):**
  - Enten (A) **kollaps `ProgramBuilderHeader` (programnavn-input) og `VolumeRotationCard` væk** så snart `activeInput != null` (eller når et slot er i Quick-Edit), så kun en kompakt `56dp`-titelrække står over det aktive kort og `CustomNumpad` (`~240–390dp` fri plads), **eller endnu renere (B)** behold `ExerciseSlotEditSheet` som ét sammenhængende ark, men **integrér en kompakt inline-taltastatur-skuffe direkte inde i arket** (eller skift `Sets/Reps/kg/RPE` til hold-steppere/inline input i arket) så sheetet *aldrig* lukker og genåbner ved talfelt-tryk (`0` sheet-karrusel, `0dp` top-chrome-spild).
- **Anbefalet prioritet & effekt:** `P1 – Høj` · Sikrer at løsningen på sheet-karrusellen ikke skaber en ny klaustrofobisk scroll-fælde over numpaden.

---

### `QA1-05` — `Overset flade/fejl`
- **Berørt opgave-ID & Flade:** `NYT FUND` (supplerer `AP-03` & `AP-12`) · `Today` (`shell-today-2x-light.png`, `numpad-fit-640-dark.png`) · `IronLogScaffold.kt:744-777`, `ExerciseGridCard.kt:387-420, 640-647`, `WorkoutSessionScreen.kt:211, 256`.
- **Kritisk analyse med pixel-/dp-/kodebevis:**
  Direkte observation i `shell-today-2x-light.png` og `numpad-fit-640-dark.png` viser 3 konkrete skalerings- og scroll-fejl, som Hold 1 overså:
  1. **Dobbelt topbar-trunkering:** I `shell-today-2x-light.png` trunkeres både titlen (`"Upper/Lower ..."`) og subtitlen (`"Intensification · Wk 3 · Tod..."`), og i `numpad-fit-640-dark.png` klippes dag-typen (`"Intensification · Wk 3 · Today · LOW..."`). Når både programnavn og dag-type ender i `...`, mister brugeren orientering om hvilken træningsdag der er åben.
  2. **Kortets target+preset-linje klipper:** I `shell-today-2x-light.png` trunkeres `"140 kg × 5 @ 8 · Block..."` i `ExerciseGridCard.kt:387-420` midt i progressionsmærket, fordi linjen er låst til `maxLines = 1`.
  3. **Manglende kolonneheadere over `numpad-fit-640-dark.png`:** Når `WorkoutSessionScreen.kt:256` scroller til kortet og `BringIntoViewRequester` i `ExerciseGridCard.kt:645` bringer Sæt 3 i fokus på `640dp`, skubbes både `"Squat"`-kortets titel og **`SET KG REPS RPE`**-overskriftslinjen helt op over skærmkanten. Række 1 bliver halvt klippet mod topbaren, og løfteren ser kun `140 | 5 | 8` uden kolonneoverskrifter.
- **Konkret krav til revidering i Fase 7 (`v2`):**
  - I `WorkoutLogTopBar`: hold fast på `"Today"` (jf. `LogTopBarTitle` i `IronLogScaffold.kt:697`) eller vis ved `fontScale >= 1.3f` maks. 2 datapunkter i subtitlen (`"Lower · Wk 3"`, `maxLines = 2`).
  - I `ExerciseGridCard.kt:386-422`: brug `FlowRow` eller `maxLines = 2` ved `fontScale >= 1.3f` så preset-navn aldrig klippes til `"Block..."`.
  - På `640dp` / lav højde med åbent numpad: vis `SET / KG / REPS / RPE` eller aktivér kompakt `NumpadEchoStrip` med tydelig felt-kontekst (`"Squat · Set 3 · KG"`), og begræns `scrollOffset` så kolonneoverskriften så vidt muligt forbliver synlig.
- **Anbefalet prioritet & effekt:** `P1 – Høj` · Giver læsbar kontekst på `360×640dp` og ved `2.0×` tilgængelighedsskrift.

---

### `QA1-06` — `Overset flade/fejl`
- **Berørt opgave-ID & Flade:** `NYT FUND` (supplerer `AP-12` & `AP-30`) · `RotationVolumeBar` (`k1-musclebar-360dp-dark.png`) · `WorkoutCalendarComponents.kt:375-432`.
- **Kritisk analyse med pixel-/dp-/kodebevis:**
  I `k1-musclebar-360dp-dark.png` løber teksten `"Chest 2/8 · Triceps 4/4 · Back 6/12 · Quads 10/10"` helt ud til højre skærmkant, hvor `"10/10"` rammer `24.dp` fade-zonen (`WorkoutCalendarComponents.kt:392`) og bliver mørkere/halvt klippet ved kanten. Selv om `scrollAwareFadeEdgesHorizontal` virker teknisk, er resultatet på `360dp`, at højre kant ser afskåret ud i stedet for åben for scroll — og der er intet symbol (`✓`), kun grøn `tertiary`-farve for opfyldt mål (Hold 1 fangede farveblindhed i `AP-30`, men overså `360dp`-kantklipningen i `k1-musclebar-360dp-dark.png`).
- **Konkret krav til revidering i Fase 7 (`v2`):**
  - Tilføj `Spacer(Modifier.width(12.dp))` / tilstrækkelig end-padding efter sidste muskel i `Row`, og render hver muskel som en kompakt tonal chip (`"Chest 2/8"`, `"✓ Triceps 4/4"`) med `6.dp` mellemrum i stedet for en sammensat punktsepareret tekstlinje. Så fader hele højre næstkommende chip rent ind i baggrunden frem for et enkelt afklippet tal.
- **Anbefalet prioritet & effekt:** `P1 – Høj` · Fjerner visuel tekstklipning på `360dp` og gør horisontal scroll opdagelig.

---

### `QA1-07` — `Overset flade/fejl`
- **Berørt opgave-ID & Flade:** `NYT FUND` (supplerer `AP-03` & `AP-16`) · `ExerciseLibraryScreen` (`exercise-library-dark.png`, `exercise-library-large-font-light.png`) · `ExerciseFilterBar.kt:70-131`, `ExerciseLibraryScreen.kt:283-309`, `ExerciseLibraryList.kt:341-361`.
- **Kritisk analyse med pixel-/dp-/kodebevis:**
  Direkte inspektion af `exercise-library-dark.png` og `exercise-library-large-font-light.png` afslører 3 uregistrerede fejl:
  1. **Klippet `"☆ Favorite"` på `360dp` (`exercise-library-dark.png`):** I `1.0×` bruger `ExerciseFilterBar.kt:105` en `LazyRow` med `"All muscles ▾"`, `"All equipment ▾"`, `"☆ Favorites"`, `"Recent"`. De to dropdowns + `"☆ Favorites"` slutter præcis ved højre skærmkant, hvor `24.dp` fade udvisker bogstavet `"s"` — så der visuelt står **`"☆ Favorite"`** (stavefejl/trunkering) og `"Recent"`-chippen er 100 % skjult!
  2. **`43 %` fastlåst filter-chrome ved `>= 1.3×` (`exercise-library-large-font-light.png`):** Ved `fontScale >= 1.3f` skifter `ExerciseFilterBar.kt:70` til en 2-rækket `FlowRow` inde i `Scaffold.topBar` (`ExerciseLibraryScreen.kt:284-308`), som sammen med topbar + søgefelt sluger næsten halvdelen af hele skærmhøjden, før første øvelse vises.
  3. **Løsrevet ★-stjerne ved 2-linjers titel (`exercise-library-large-font-light.png`):** I `ExerciseLibraryList.kt:346-360` bruger `ExerciseTitleWithFavorite` `Row { RowTitle(modifier = Modifier.weight(1f, fill = false)); Spacer(8.dp); Icon(Star) }`. Når titlen ombryder over 2 linjer (`"Incline Dumbbell / Bench Press"`), måles `RowTitle`s bredde til hele boks-bredden af linje 1, så den blå ★ flyder frit i tomt rum midt mellem teksten og `⋮`!
- **Konkret krav til revidering i Fase 7 (`v2`):**
  - Forkort standardlabels på dropdowns til `"Muscle ▾"` og `"Equipment ▾"` (uden `"All "`-støj) så alle 4 filtre passer rent på én `360dp`-række i `1.0×` — og flyt hele filter- + søgerækken ind som scrollbare `item`s øverst i `LazyColumn` (udvidelse af `AP-03`).
  - Erstat `Row` i `ExerciseTitleWithFavorite` med `buildAnnotatedString` + `appendInlineContent("fav")` så ★ altid sidder præcis `4.dp` efter titlens sidste ord, også ved 2-linjers ombrydning.
- **Anbefalet prioritet & effekt:** `P1 – Høj` · Gør `"Favorites"` og `"Recent"` fuldt synlige, frigør viewport ved stor skrift og retter stjerne-justeringen.

---

### `QA1-08` — `Overset flade/fejl` & `Bedre/enklere UI-koncept`
- **Berørt opgave-ID & Flade:** `NYT FUND` (udvider `AP-19` & `AP-33`) · `ProgressScreen` (`progress-screen-dark.png`, `progress-screen-light.png`, `shell-progress-2x-dark.png`) · `ProgressScreenComponents.kt:210-395`, `IronLogScaffold.kt:1032-1039`.
- **Kritisk analyse med pixel-/dp-/kodebevis:**
  1. **3-kolonne `WholeBodyStats` er for trang på `360dp`:** I modsætning til `01-fase1`s beskrivelse (`"2×2 KPI-fliser"`) renderer `ProgressScreenComponents.kt:257-265` **3 fliser side om side** (`Sessions`, `Hard sets`, `Bodyweight`). På `360dp` har hver flise kun `(360 - 32 - 16) / 3 = 104.dp` bredde (`80.dp` indre bredde efter `12.dp` padding). Det tvinger `"RPE ≥ 7 or unrated"` over 2 linjer og klemmer `"82.4 kg"` i `Bodyweight`, mens `+`-knappen kun er `20.dp` stor inde i et kort, der visuelt ligner de to statiske nabokort.
  2. **`Haze` ved `2.0×` forringer bundnavigationens kontrast (`shell-progress-2x-dark.png`):** I `shell-progress-2x-dark.png` ses `"Hard sets / 412"` tydeligt som en mørk rektangel-skygge gennem `BottomNavBar` bag `"Today"`-fanen (`BottomNavHazeOverlayAlpha = 0.85f` i `IronLogScaffold.kt:1108`), hvilket skaber visuel støj bag både ikoner og nedskalerede labels.
  3. **Utydelig kobling mellem `Key lifts` og `Best this period` (`progress-screen-dark.png`):** Begge kort viser `Bench Press` og `Back Squat` lige under hinanden, men `Key lifts` viser `125 kg` (`e1RM`) med `8RM 100 kg` under, mens `Best this period` viser `100 kg × 8` (`PR`) — uden visuel adskillelse af beregnet `e1RM` vs. faktisk løftet vægt for nye brugere.
- **Konkret krav til revidering i Fase 7 (`v2`):**
  - Ændr `WholeBodyStats` til et **2×2 grid** ved `1.0×` (`Sessions`, `Hard sets`, `Bodyweight +`, og 4. flise fx `Avg RPE` eller `Streak` fra `AP-33` — eller `Bodyweight` som bred halvkort-række nederst), så hver flise har `160dp` bredde og `Bodyweight` får tydelig klik-affordance (`> 24dp` badge / chevron).
  - Hæv `BottomNavHazeOverlayAlpha` fra `0.85f` til `0.94f` (eller slå `Haze` fra på `Progress` når indholdskort ligger tæt på bunden) så `"Today / Program"` altid står knivskarpt.
- **Anbefalet prioritet & effekt:** `P2 – Mellem` · Renere læsbarhed på `Progress`-dashboardet og bedre plads til kommende `AP-33` KPI-udvidelse.

---

### `QA1-09` — `Overset flade/fejl`
- **Berørt opgave-ID & Flade:** `NYT FUND` (udvider `AP-08` & `AP-24`) · `AiExportScreen` (`shell-ai-export-2x-light.png`, `ai-coach-studio-export-dark.png`, `ai-coach-studio-import-diff-light.png`) · `AiExportScreen.kt:429-497, 552-605`, `AiExportSections.kt:325-375`.
- **Kritisk analyse med pixel-/dp-/kodebevis:**
  Direkte inspektion af `shell-ai-export-2x-light.png` viser 3 konkrete UI-/layoutfejl på `AI Coach Studio` ved stor skrift og tom periode:
  1. **Kollision i `PromptStatusRow` (`AiExportScreen.kt:552-583`):** `"No sessions / in this period"` ombryder til 2 linjer med næsten `0dp` mellemrum op til `"View full prompt >"`, som ikke har ikon/chip-afgrænsning og smelter sammen med statusteksten.
  2. **4 uvalgte periodesegmenter (`AiExportSections.kt:339-364`):** Når `isCustom` er aktiv (eller datointerval ikke matcher præcist `today.minusWeeks(...)`), vises `4W | 12W | 6M | 1Y` som én helt tom pille uden aktiv markør, mens `"Custom range"`-chippen nedenunder i Light Mode ligner en almindelig neutral knap (`#FFFFFF` + grå kant).
  3. **Hårdt skåret `"Working sets per session"` mod sticky bundbar:** I `shell-ai-export-2x-light.png` bliver `"Summary"`-valgets undertekst skåret horisontalt over af `AiStudioBottomBarSurface` (`AiExportScreen.kt:430-439` mangler vertikal scroll-fade, og `contentPadding(bottom = 16.dp)` er for lille til at markere scroll-afslutning).
- **Konkret krav til revidering i Fase 7 (`v2`):**
  - Tilføj `Arrangement.spacedBy(12.dp)` i `PromptStatusRow` og giv `"Full prompt"` en tydelig kompakt `Outlined`/tonal pille ved `fontScale >= 1.5f`.
  - Integrér `"Custom"` direkte som det 5. segment i `PeriodChips` (`4W | 12W | 6M | 1Y | Custom`) eller markér `"Custom range"` med tydelig `secondaryContainer` + `primary`-kant når aktiv, så periodevalget aldrig fremstår helt blankt.
  - Indarbejd `scrollAwareFadeEdgesVertical` på `AiExportScreen`'s `LazyColumn` (allerede nævnt i `AP-08`, mangler blot håndfast acceptkriterium for `shell-ai-export-2x-light.png`).
- **Anbefalet prioritet & effekt:** `P1 – Høj` · Fjerner visuel forvirring og tekstskæring i `AI Coach Studio`.

---

### `QA1-10` — `Teknisk/Android-fejl i v1`
- **Berørt opgave-ID & Flade:** `AP-05` & Section 4 (`SHAPE-tokens-only`) · Hele `ui/` · `ProgramBuilderDayTabs.kt:397`, `MuscleTargetEditorSheet.kt:432, 450`, `PostWorkoutSurveySheet.kt:374-386`, `LedgerRowView.kt:69, 334`, `Skeleton.kt:44-46, 480-550`, `DateStrip.kt:203`, `PostSessionFlashScreen.kt:561`, `TrainingProgramListScreen.kt:808`, `ScaffoldBars.kt:668`.
- **Kritisk analyse med pixel-/dp-/kodebevis:**
  En komplet grep for `RoundedCornerShape\(` i `app/src/main/java` afslører **over 20 rå instanser uden for `Theme.kt`**, hvoraf `AP-05` (linje 120–134) kun nævner og tester `20.dp`, `14.dp` og `6.dp`. Oversete radieafvigelser i produktionskoden inkluderer:
  - `ProgramBuilderDayTabs.kt:397`: `DayChipShape = RoundedCornerShape(24.dp)`
  - `MuscleTargetEditorSheet.kt:432, 450`: `24.dp` ydre / `6.dp` indre hjørner på `-` / `+` piller
  - `PostWorkoutSurveySheet.kt:374, 380, 386`: `24.dp` ydre / `6.dp` indre hjørner på `1..5`-skalaer
  - `Skeleton.kt:44-46, 480, 518, 531, 550`: `SkeletonPillRadius = 14.dp`, samt hardcoded `RoundedCornerShape(2.dp)` og `RoundedCornerShape(4.dp)`
  - `DateStrip.kt:203`: `RoundedCornerShape(12.dp)` (burde være `ActionShape`)
  - `PostSessionFlashScreen.kt:561` & `TrainingProgramListScreen.kt:808`: `RoundedCornerShape(50)` / `RoundedCornerShape(percent = 50)` (burde være `PillShape`)
  Hvis `04-fase5` Section 4's nye `SHAPE-tokens-only` gate aktiveres uden at `AP-05` udvides til at dække disse 11 steder, fejler `:app:checkDesignRules`.
- **Konkret krav til revidering i Fase 7 (`v2`):**
  - Udvid `AP-05` eksplicit til at migrere `DayChipShape` (`24.dp -> PillShape`), `MuscleTargetEditorSheet` & `PostWorkoutSurveySheet` (`24/6.dp -> groupedHorizontalItemShape(outer = 16.dp, inner = 8.dp)` eller `PillShape`/`InputShape`), `Skeleton.kt` (`14/4/2.dp -> InputShape`/`ActionShape`/`PillShape`), `DateStrip.kt` (`ActionShape`), og `50%`-former (`PillShape`).
  - Udvid acceptkriteriet i `AP-05` til også at forbyde `24.dp`, `12.dp`, `4.dp`, `2.dp` og `50` i `ShapeTokenUsageTest`.
- **Anbefalet prioritet & effekt:** `P1 – Høj` · Sikrer at `AP-05` og `SHAPE-tokens-only`-gaten faktisk stemmer overens.

---

### `QA1-11` — `Bedre/enklere UI-koncept`
- **Berørt opgave-ID & Flade:** `AP-21` / `AP-27` / `NYT FUND` · `TrainingProgramListScreen` (`program-list-populated-dark.png`) · `TrainingProgramListScreen.kt:506-637`.
- **Kritisk analyse med pixel-/dp-/kodebevis:**
  Direkte inspektion af `program-list-populated-dark.png` og `TrainingProgramListScreen.kt:506-616` afslører:
  1. **Inkonsistent uge-formatering mellem aktivt og inaktivt kort:** Det aktive kort (`activeProgramWeekLabel`) viser `"Accumulation · Week 1 of 4 · Trained today"`, mens inaktive kort (`programWeekLabel`) viser `"Accumulation week 1/4 · Last trained 3d ago"` og `"Accumulation week 1/4"` — forskellige versaler, forskellige brøker (`Week 1 of 4` vs `week 1/4`) og forskellig interpunktion.
  2. **Klemt titel og for tung `Activate`-knap inde i klikbart kort:** På det aktive kort presser `[✓ Active]` + `⋮` titlen `"Upper/Lower Bench / Specialization"` over 2 linjer, mens de inaktive kort har en stor `48dp` `[Activate]`-knap nederst inde i det i forvejen klikbare `Column` (`TrainingProgramListScreen.kt:531`, nested clickables som nævnt i `AP-21`). Samtidig er den `4dp` blå progress-linje svær at afkode uden label.
- **Konkret krav til revidering i Fase 7 (`v2`):**
  - Foren både aktive og inaktive kort til samme rene datastreng: `"Accumulation · Week 1 of 4"` (med valgfri `"· Trained today"` / `"· 3d ago"`).
  - Flyt `"ACTIVE"` til en kompakt overline-chip *over* programtitlen på det aktive kort (så titlen får fuld bredde på 1 linje), og erstat den tunge indre `[Activate]`-knap med en ren højrestillet eller bottom-action række adskilt fra kortets `"Edit program"`-trykflade (løser samtidig `AP-21`'s nested clickable uden at skjule aktivering i `⋮`).
- **Anbefalet prioritet & effekt:** `P2 – Mellem` · Gør programlisten mere scanningvenlig, ensartet og TalkBack-ren.

---

### `QA1-12` — `Overset flade/fejl`
- **Berørt opgave-ID & Flade:** `NYT FUND` (supplerer `AP-04` & `AP-21`) · `DateStrip` (`date-strip-markers-light.png`, `workout-calendar-large-font-dark.png`) · `DateStrip.kt:272-304`.
- **Kritisk analyse med pixel-/dp-/kodebevis:**
  I `date-strip-markers-light.png` (under datoerne `2, 3, 4, 5, 6`) er to af de fire tilstandssymboler visuelt uklare i koden (`DateStrip.kt:281-298`):
  1. **`isPartial` (Tue `3`):** Tegnes som en `10.dp` øvre halvcirkel-bue (`startAngle = 180f, sweepAngle = 180f`, linje 284-292), der visuelt ser ud som et halvt/brudt ikon (`◠`) snarere end "påbegyndt træning".
  2. **`isMissed` (Wed `4`):** Tegnes som en `6.dp` cirkel i `scheme.outlineVariant` (`#D8DDE6` på `#F4F6F9` = målt `1.26:1`), som knap kan skelnes fra baggrunden i dagslys (også fanget i `AP-04`).
  3. **Manglende dato- og månedskontekst (`workout-calendar-large-font-dark.png`):** `"Td"` forstår ingen ny bruger intuitivt (fanget i `AP-21`), og selve dato-striben mangler enhver indikation af måned (`"Dec 2026"`).
- **Konkret krav til revidering i Fase 7 (`v2`):**
  - Erstat `isPartial`'s øvre bue `◠` med en genkendelig **halvfyldt cirkel / udfyldt `6dp`-prik inde i `10dp` ring**, og giv `isMissed` `8×2.dp` vandret streg (`—`) i `outline` (`4.42:1` Light / `5.31:1` Dark).
- **Anbefalet prioritet & effekt:** `P1 – Høj` · Tydelig skelnen mellem fuldført, påbegyndt, misset og planlagt pas i både Light og Dark Mode.

---

### `QA1-13` — `Overset flade/fejl`
- **Berørt opgave-ID & Flade:** `NYT FUND` (udvider `AP-07` & `AP-29`) · `Skeleton.kt`, `ScaffoldBars.kt` (`skeleton-workout-page-dark.png`, `shell-today-2x-light.png`, `shell-rest-bar-running-2x-dark.png`) · `Skeleton.kt:56-88`, `ScaffoldBars.kt:154-188, 264-292, 714-746`.
- **Kritisk analyse med pixel-/dp-/kodebevis:**
  1. **Wireframe-støj i Dark Mode (`skeleton-workout-page-dark.png`):** `Skeleton.kt:58, 68, 83` sætter `.cardBorder(shape)` (`1.dp` `CardBorder`, `#3A404A` i Dark) på **både `SkeletonCard` og hver eneste indre `SkeletonBox`**. Resultatet i `skeleton-workout-page-dark.png` er et hårdt "blueprint-gitter" af ~30 kasser med skarpe streger (Hold 1 nævnte Dark Mode-rammer i `AP-29`, men overså at `Skeleton.kt:44-46` også bruger `14dp/4dp/2dp`-radier, og at selve `SkeletonCard` i Dark heller ikke bør have `1dp` kant jf. `CardDefaultBorder = null` i Dark!).
  2. **Løsrevet stacked `RestTimerBar` (`shell-today-2x-light.png` & `shell-rest-bar-running-2x-dark.png`):** I `ScaffoldBars.kt:264-291` (`fontScale >= 1.5f`) står `TimerReadout` (`1:42`) i top-venstre hjørne af en stor `28dp`-afrundet kasse, mens `[2:30 ▾] [+30] [Skip]` sidder bund-højrejusteret. I begge `2.0×`-goldens ser det skævt og ubalanceret ud, samtidig med at `RestTimerBackgroundFill` skærer en `16.dp`-kurve midt gennem rækken.
  3. **`TopBarTimerPill` (`ScaffoldBars.kt:172-187`) under `48dp`:** Når numpad er åben, er timer-pillen i topbaren kun en statisk `Surface(padding = 8dp/4dp)` (~`24dp` høj), uden klikbar `48×48dp` flade.
- **Konkret krav til revidering i Fase 7 (`v2`):**
  - Fjern `.cardBorder` fuldstændigt fra `SkeletonBox`, og brug `CardDefaultBorder` (kun `1.dp` i Light, `null` i Dark) på `SkeletonCard`.
  - I `RestTimerBar` stacked mode (`>= 1.5×`): læg `1:42` + `[2:30 ▾]` på Række 1 (`SpaceBetween`), en dedikeret `4.dp` progresslinje på tværs, og `[+30]` + `[Skip]` på Række 2 — og drop `drawRoundRect` bag baggrunden i stacked mode.
  - Udvid `AP-07` så `TopBarTimerPill` får `minHeight = 48.dp, minWidth = 48.dp` touch target (med `Role.Button`) i `ScaffoldBars.kt:172`.
- **Anbefalet prioritet & effekt:** `P1 – Høj` · Roligere loading-overgang og læsbar `2.0×` timer.

---

### `QA1-14` — `Prioriterings-/Rækkefølgefejl`
- **Berørt opgave-ID & Flade:** `AP-15` · `AP-08` · `AP-26` · `AP-31` · `workout-calendar-no-program-light.png`, `post-session-report-dark.png`, `post-session-report-large-font-light.png`, `settings-large-font-dark.png` · `WorkoutCalendarComponents.kt:130-200`, `PostSessionFlashScreen.kt:228-277`, `SettingsScreen.kt`.
- **Kritisk analyse med pixel-/dp-/kodebevis:**
  1. **Delvis falsk præmis i `AP-15`:** `AP-15` pkt. 4 hævder, at Today uden program er *"uden mulighed for hurtigt ad-hoc pas"*. Inspektion af `workout-calendar-no-program-light.png` modbeviser dette direkte: skærmen har allerede **både** `"+ Start empty workout"` og `"Copy from history"` lige under `"Pick a program"`. Den reelle fejl er, at `"Pick a program"` kun er en dæmpet tonal knap, og at `"Copy from history"` vises ved `0` tidligere pas.
  2. **Undervurderet bundklip i `post-session-report-large-font-light.png`:** I `PostSessionFlashScreen.kt:264-270` ligger `.scrollAwareFadeEdgesVertical` *før* `.padding(paddingValues)`, så teksten `"Session 1 of 5 this week"` i `post-session-report-large-font-light.png` skæres lige midt igennem af `"Done"`-knappen uden blød fade.
  3. **Widow-ombrydning og dominerende `"Advance week early"` (`post-session-report-dark.png`):** I 2×2 `StatTile`-gitteret ombryder `"vs same workout · +3 / min"` så det enlige ord `"min"` hænger alene på linje 2, mens `"Advance week early"` fylder en kæmpe `48dp` outlined pille nederst trods `"Session 1 of 5 this week"`.
  4. **Manglende AI Coach-genvej og `"closed test"` i `settings-large-font-dark.png`:** Ved `1.3×` i `SettingsScreen` ses kun `Backup & Restore` og bunden `"IronLog 1.0 (1) · closed test"` — uden scroll-plads/indgang til `AI Coach Studio` som i `AP-26`.
- **Konkret krav til revidering i Fase 7 (`v2`):**
  - Ret `AP-15`s problembeskrivelse til fakta (`+ Start empty workout` findes allerede, men `Pick a program` skal være primær og `Copy from history` skjules ved 0 pas).
  - Sørg for at `PostSessionFlashScreen` scroll-fade-rettelsen (`AP-08`) og `StatTile`-tekstforkortelsen (`"+3 min vs last"` i stedet for `"vs same workout · +3 min"`) lander i `P1`, så widow-ombrydning og skåret tekst ved `2.0×` forsvinder.
- **Anbefalet prioritet & effekt:** `P1 – Høj` · Præcis arbejdsordre i `v2` og ren `2.0×`-afslutningsrapport.

---

### `QA1-15` — `Manglende acceptkriterier` & `Ambitionsløft`
- **Berørt opgave-ID & Flade:** `AP-03` · `AP-04` · `AP-20` · `AP-21` · `AP-34` · Roborazzi Golden Suite (`app/src/test/screenshots/`) & `ShellInsetScreenshotTest`.
- **Kritisk analyse med pixel-/dp-/kodebevis:**
  Gennemgangen af alle 355 PNG-filer i `app/src/test/screenshots/` viser 4 systematiske huller i visual regression-dækningen, som `v1` kun delvist adresserer:
  1. **`shell-today-2x-light.png` tester en umulig produktionstilstand:** Den renderer `RestTimerBar` og `FinishWorkoutBar` stablet oven på hinanden (hvilket `IronLogScaffold.kt:623-628` forbyder i produktion), mens den *rigtige* aktive `Today`-skal med `BottomNavBar` + udfoldet kort ved `1.0×` (`AP-12`) og `RestTimerDoneBar` ved `2.0×` helt mangler goldens!
  2. **0 landscape- eller tablet-goldens (0 / 355):** `0dp`-viewport-kollapset ved landscape (`360–412dp` højde) og `304dp` side-dock i `AP-03` kan ikke verificeres visuelt uden eksplicitte `w800dp-h360dp-land` goldens for både `Today` + `CustomNumpad` og `ProgramBuilder`.
  3. **0 goldens for de 5 rå `AlertDialog`s (`BrandChangeDialog`, `RenameProgramDialog`, `RenameDayDialog`, `BackoffSetsInfoDialog`, `TargetCalculationInfoDialog`):** Netop derfor opdagede ingen før nu, at `RenameDayDialog` blev mudret grå i Light Mode (`AP-20`).
  4. **0 golden for `RestTimerBar` Custom-stepper-menu i Light Mode (`1.00:1`-fejlen):** `log-rest-timer-presets-light.png` dækker kun lukket preset-menu, ikke den udvidede `Custom`-række med `IndustrialStepperButton`s (`ScaffoldBars.kt:570-611`).
- **Konkret krav til revidering i Fase 7 (`v2`):**
  - Tilføj i Fase 7's tværgående Golden Matrix mindst 8 nye faste Roborazzi-goldens som obligatorisk leverance:
    1. `shell-today-active-nav-dark/light.png` (`Today` med udfoldet kort + synlig `BottomNavBar` på `873dp` jf. `AP-12`).
    2. `shell-rest-bar-done-2x-dark/light.png` (`RestTimerDoneBar` ved `2.0×`).
    3. `log-rest-timer-custom-light.png` (åben `Custom` hvile-stepper i Light Mode — verificerer `>= 3.0:1` mod `surfaceContainerHighest`).
    4. `numpad-landscape-304dp-dark/light.png` (`800×360dp` side-dock `CustomNumpad` + aktiv sætrække).
    5. `dialog-text-input-light/dark.png` & `dialog-info-light/dark.png` (de konsoliderede `IronLogDialogs`).
  - Fjern samtidig den misvisende `RestTimerBar + FinishWorkoutBar`-samtidighed i `shell-today-2x-*`-testopstillingen, så goldens afspejler reel `WorkoutBottomSlot`-adfærd.
- **Anbefalet prioritet & effekt:** `P1 – Høj` · Lukker blinde pletter i `verifyDesign`, så fremtidige `1.00:1`- eller `0dp`-regressioner fanges automatisk.
