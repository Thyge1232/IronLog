# Individuel Fase 3 UI/UX-Audit — IronLog (`main` @ `6855ab1c`)
**Reviewer:** Hold 1, Reviewer 1 (`R1-01`..`R1-20`) · **Primært fokus:** Reviewområde A (Visuelt design & æstetik) samt tværgående fund og ambitiøse redesignforslag i Reviewområder B–H.

Alle 20 observationer nedenfor er dobbeltverificeret via visuel inspektion af 81 renderede Roborazzi-golden PNG-filer (dark, light og `1.3×`/`2.0×` font-scale) samt direkte verifikation i produktions- og testkildekoden.

---

## `R1-01` — Kritisk trunkering af kropsvægt-input (`"82.4"` vises som `"8 kg"`) og inkonsistente dialog-/ikonkomponenter i `LogBodyweightSheet`

1. **ID på observationen:** `R1-01` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [LogBodyweightSheet.kt:164](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/LogBodyweightSheet.kt#L164), [LogBodyweightSheet.kt:444-473](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/LogBodyweightSheet.kt#L444-L473), [LogBodyweightSheet.kt:515-545](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/LogBodyweightSheet.kt#L515-L545)
   - Tests: [ProgressScreenScreenshotTest.kt:220-229](file:///e:/Ironlog/app/src/test/java/com/example/mymenuapp/screenshots/ProgressScreenScreenshotTest.kt#L220-L229), [LogBodyweightSheetTest.kt:60-72](file:///e:/Ironlog/app/src/test/java/com/example/mymenuapp/ui/screens/analytics/LogBodyweightSheetTest.kt#L60-L72)
   - Goldens: [progress-bodyweight-sheet-dark.png](file:///e:/Ironlog/app/src/test/screenshots/progress-bodyweight-sheet-dark.png), [progress-bodyweight-sheet-light.png](file:///e:/Ironlog/app/src/test/screenshots/progress-bodyweight-sheet-light.png)
3. **Beskrivelse af det eksisterende problem:**
   I både `progress-bodyweight-sheet-dark.png` og `-light.png` sender screenshot-testen `entries = listOf(82.4)` ind i `LogBodyweightSheet`, hvilket initialiserer `inputText = "82.4"` (så knappen `Save` er aktiv og trendgrafen nedenunder viser `82.4 kg`). Men selve hovedtallet i inputboksen vises på skærmen som **`"8 kg"`** — de sidste tre tegn (`"2.4"`) er klippet helt væk! Årsagen findes i `CenteredBodyweightInput` (`LogBodyweightSheet.kt:524-540`), hvor `BasicTextField` kombinerer `singleLine = true` med `Modifier.width(IntrinsicSize.Min).widthIn(min = 24.dp)`. I Jetpack Compose rapporterer et `singleLine = true` `BasicTextField` en `minIntrinsicWidth` på `0` (fordi et single-line tekstfelt kan scrolle horisontalt), hvorefter `.widthIn(min = 24.dp)` låser tekstfeltets bredde til nøjagtig `24.dp` — kun nok til ét enkelt `28.sp` (`headlineLarge`)-ciffer! Derudover bruger arkets header `Lucide.Scale` (`⚖️` juridisk vægtskål med to skåle på en vippebom, linje 164) i stedet for et kropsvægt-/måleikon, og arkets `DatePickerDialog` (linje 444–473) bruger rå Material `TextButton("OK")` / `TextButton("Cancel")` i modsætning til `JumpToDateDialog` i [WorkoutCalendarContent.kt:417-448](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarContent.kt#L417-L448), der bruger `IronLogPrimaryButton` / `IronLogTertiaryButton`.
4. **Hvorfor det er et problem:**
   Brugeren ser bogstaveligt talt det forkerte tal (`"8 kg"` i stedet for `"82.4 kg"` og `"1 kg"` i stedet for `"102.5 kg"`) i det øjeblik kropsvægt indtastes eller justeres med `−1` / `−.1` / `+.1` / `+1`. Fordi Compose Semantics-træet stadig indeholder hele strengen `"82.4"`, består eksisterende semantiske unit-tests (`onNodeWithText("82.4")` i `LogBodyweightSheetTest.kt:67`) falsk positivt, mens brugeren i virkeligheden gemmer værdier i blinde eller tror, at indtastningen er defekt.
5. **Den anbefalede forbedring:**
   Fjern `Modifier.width(IntrinsicSize.Min)` på `BasicTextField` i `CenteredBodyweightInput`, mål enten tekstbredden eksplicit med `rememberTextMeasurer()` (med plads til mindst 5 tegn som `"100.0"`) eller lad `BasicTextField` fylde containeren med `TextAlign.Center` og `kg`-suffikset placeret via `VisualTransformation` eller målt bredde. Udskift samtidig jura-ikonet `Lucide.Scale` og ensret alle `DatePickerDialog`-knapper i appen.
6. **Konkret løsningsforslag:**
   - **Inputfelt (`CenteredBodyweightInput`):** Mål den aktuelle tekst (fallback `"00.0"`) med `rememberTextMeasurer()` i `headlineLarge.copy(fontFeatureSettings = "tnum")` + `4.dp` markørmargen, eller brug et centreret `BasicTextField(modifier = Modifier.widthIn(min = 76.dp, max = 140.dp))` med `VisualTransformation`, der tilføjer `" kg"` i `titleMedium` / `onSurfaceVariant` direkte efter sidste ciffer, så tal og enhed altid står optisk centreret uden afskæring op til `"999.9 kg"`.
   - **Ikon & Dato-dialog:** Erstat `Lucide.Scale` med et relevant sundheds-/kropsmålingsikon (fx `Lucide.Activity` eller `Lucide.Gauge`), og pak `DatePickerDialog` ind i en fælles `IronLogDatePickerDialog`-komponent med `DialogShape` (`28.dp`), `IronLogPrimaryButton("Confirm")` og `IronLogTertiaryButton("Cancel")` (bruges både i `LogBodyweightSheet`, `CustomDateRangeSheet` og `WorkoutCalendarContent`).
7. **Forventet effekt på brugeroplevelsen:**
   Eliminerer en direkte datavisnings- og indtastningsfejl på en kernefunktion (som også låser `×BW`-grafer op på Progress) og skaber fuld visuel sammenhæng i dato-flows.
8. **Prioritet:** `P0 – Kritisk`
9. **Eventuelle tekniske overvejelser:**
   Tilføj en Roborazzi-/layout-assertion i `LogBodyweightSheetTest`, der verificerer `onNodeWithTag("bodyweight-input").assertWidthIsAtLeast(64.dp)`, så `IntrinsicSize.Min`-fælden på `singleLine` `BasicTextField` aldrig kan genopstå.

---

## `R1-02` — Ombyttede horisontale/vertikale hjørneradier i `ProgramBuilderExerciseCard` giver D-formede skæve kort + vildtvoksende rest-radier (`20.dp`, `14.dp`, `6.dp`)

1. **ID på observationen:** `R1-02` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [ProgramBuilderExerciseCard.kt:359-364](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderExerciseCard.kt#L359-L364) vs. [GroupedCardItem.kt:41-46](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/GroupedCardItem.kt#L41-L46), [Theme.kt:292-317](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt#L292-L317), [LedgerRowView.kt:67-68](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/LedgerRowView.kt#L67-L68), [MuscleTargetEditorSheet.kt:432-450](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/MuscleTargetEditorSheet.kt#L432-L450), [PostWorkoutSurveySheet.kt:374-386](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/PostWorkoutSurveySheet.kt#L374-L386), [SettingsScreen.kt:309](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/settings/SettingsScreen.kt#L309)
   - Goldens: [program-builder-dark.png](file:///e:/Ironlog/app/src/test/screenshots/program-builder-dark.png), [program-builder-light.png](file:///e:/Ironlog/app/src/test/screenshots/program-builder-light.png), [volume-cockpit-dark.png](file:///e:/Ironlog/app/src/test/screenshots/volume-cockpit-dark.png), [configure-volume-footer-dark.png](file:///e:/Ironlog/app/src/test/screenshots/configure-volume-footer-dark.png)
3. **Beskrivelse af det eksisterende problem:**
   I `program-builder-dark.png` og `program-builder-light.png` har øvelseskortene i den **lodrette** liste synligt skæve, asymmetriske hjørner: det første kort (`1 Squat`) har store bløde `20.dp`-hjørner i **venstre** side, men skarpe `6.dp`-hjørner i **højre** side! Det sidste kort (`3 Romanian Deadlift`) har omvendt skarpe `6.dp`-hjørner i **venstre** side og store `20.dp`-hjørner i **højre** side!
   I `ProgramBuilderExerciseCard.kt:359-364` står:
   - `index == 0 -> RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 6.dp, bottomEnd = 6.dp)` (venstre/højre — beregnet til en vandret række!) i stedet for `topStart = Outer, topEnd = Outer, bottomStart = Inner, bottomEnd = Inner`!
   - `index == count - 1 -> RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp)` (højre side afrundet i stedet for bunden!).
   Samtidig definerer `Theme.kt:292-317` eksplicit en striks 5-trins radius-skala (`8, 12, 16, 28, 999 dp` — hvor linje 316 endda noterer *"20 og 6 udgår"*), men `GroupedCardItem` bruger `16.dp / 8.dp`, mens `ProgramBuilderExerciseCard`, `LedgerRowView`, `MuscleTargetEditorSheet` og `PostWorkoutSurveySheet` stadig hardcoder `20.dp / 6.dp`, og `SettingsScreen.kt:309` hardcoder `14.dp`.
4. **Hvorfor det er et problem:**
   De ombyttede `Start`/`End`- og `top`/`bottom`-hjørner får hele Program Builder til at se visuelt ødelagt og ufærdig ud (kortene ligner vandrette faneknapper lagt på højkant), og de 4–5 konkurrerende grupperings-radier på tværs af skærme nedbryder det stramme arkitektoniske formsprog.
5. **Den anbefalede forbedring:**
   Saml al logik for vertikalt grupperede kort i én delt helper `groupedVerticalItemShape(index: Int, count: Int)` i `ui/theme/Theme.kt` baseret på den gældende 5-trins skala (`outer = 16.dp`, `inner = 8.dp` — eller `4.dp` ved `2.dp` tæt gruppering), og genbrug den overalt.
6. **Konkret løsningsforslag:**
   - Opret `fun groupedVerticalItemShape(index: Int, count: Int): RoundedCornerShape` i `Theme.kt` med:
     - `count <= 1`: `CardShape` (`16.dp` alle 4 hjørner)
     - `index == 0`: `topStart = 16.dp, topEnd = 16.dp, bottomStart = 8.dp, bottomEnd = 8.dp`
     - `index == count - 1`: `topStart = 8.dp, topEnd = 8.dp, bottomStart = 16.dp, bottomEnd = 16.dp`
     - Midterkort: `SetCellShape` (`8.dp` alle 4 hjørner).
   - Erstat alle lokale kopier i `ProgramBuilderExerciseCard.kt`, `GroupedCardItem.kt`, `LedgerRowView.kt`, `MuscleTargetEditorSheet.kt` og `PostWorkoutSurveySheet.kt` med denne ene helper, og ret `SettingsScreen.kt:309` fra `14.dp` til `ControlShape` (`12.dp`).
7. **Forventet effekt på brugeroplevelsen:**
   Øjeblikkeligt renere og geometrisk korrekt kortstabling i Program Builder, Volume Cockpit, Post-Workout Survey og Exercise Library.
8. **Prioritet:** `P1 – Høj`
9. **Eventuelle tekniske overvejelser:**
   Udvid den statiske design-gate i `gradle/design-rules.gradle.kts` til at forbyde rå `RoundedCornerShape(\d+\.dp)` uden for `Theme.kt`.

---

## `R1-03` — Svævende "spøgelsesramme" 12.dp uden om `IronLogSnackbar`, 28.dp fejlindrykning og afvigende blå snackbar i `ProgramBuilderScreen`

1. **ID på observationen:** `R1-03` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [IronLogSnackbar.kt:26-40](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/IronLogSnackbar.kt#L26-L40), [ProgramBuilderScreen.kt:437-448](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt#L437-L448), [AiExportExercisePickerSheet.kt:177-182](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportExercisePickerSheet.kt#L177-L182)
   - Goldens: [undo-snackbar-dark.png](file:///e:/Ironlog/app/src/test/screenshots/undo-snackbar-dark.png), [undo-snackbar-light.png](file:///e:/Ironlog/app/src/test/screenshots/undo-snackbar-light.png)
3. **Beskrivelse af det eksisterende problem:**
   Ved visuel inspektion af `undo-snackbar-dark.png` ses en tydelig, tom `1.dp` grå rektangulær ramme (`outlineVariant`), der svæver i luften **12.dp uden om** hele den lyse snackbar-flade! Samtidig er selve snackbar-boksen i både `undo-snackbar-dark.png` og `undo-snackbar-light.png` rykket `28.dp` ind fra skærmkanterne i stedet for `16.dp`.
   Fejlen skyldes `IronLogSnackbar.kt:27-39`: den kalder Material 3's `Snackbar(snackbarData = data, modifier = modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp).border(border, SetCellShape))`. Men M3's `Snackbar(snackbarData)`-overload påfører internt *selv* `Modifier.padding(12.dp)` **efter** det indsendte `modifier` og før sin egen `Surface`! Derfor tegnes `.border(...)` rundt om den ydre `12.dp` luft-margin, og den samlede horisontale indrykning bliver `16.dp + 12.dp = 28.dp`.
   Derudover omgår `ProgramBuilderScreen.kt:437-448` `IronLogSnackbarHost` fuldstændigt og bygger sin egen `Snackbar` med `16.dp` hjørner og blå `primaryContainer`-baggrund (selv ved valideringsfejl), mens `AiExportExercisePickerSheet.kt:177` bruger en ustylet rå M3 `SnackbarHost`.
4. **Hvorfor det er et problem:**
   En svævende dobbeltramme i luften omkring hver eneste "Set removed / Exercise deleted · Undo"-besked ligner en klassisk Compose-renderingsfejl på den mest brugte skærm i appen, og `28.dp`-marginen bryder flugtningen mod skærmens `16.dp` kort- og bundbar-grid.
5. **Den anbefalede forbedring:**
   Byg `IronLogSnackbar` med en eksplicit `Surface` (eller M3's content-lambda `Snackbar` uden ydre `12.dp` wrapper-padding), så `border` ligger direkte på `Surface`, hjørneradius er `ControlShape` (`12.dp`), og ydre margin er præcis `16.dp` horisontalt. Brug `IronLogSnackbarHost` konsekvent på samtlige skærme og ark.
6. **Konkret løsningsforslag:**
   - Erstat kaldet til `Snackbar(snackbarData = data, ...)` i `IronLogSnackbar.kt` med en kontrolleret `Surface(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), shape = ControlShape, color = inverseSurface, contentColor = inverseOnSurface, border = SnackbarBorder, shadowElevation = 4.dp)` med en indre `Row(minHeight = 48.dp, padding = horizontal 16.dp)` for beskedtekst (`bodyMedium`), valgfri `"Undo"`-knap (`inversePrimary`, `labelLarge`, `48.dp` touch target) og valgfri luk-knap.
   - Udskift de særskilte `SnackbarHost`s i `ProgramBuilderScreen.kt:437` og `AiExportExercisePickerSheet.kt:177` med `IronLogSnackbarHost`.
7. **Forventet effekt på brugeroplevelsen:**
   Skarp, fejlfri snackbar der flugter præcist med `16.dp`-griddet og `RestTimerBar` i begge temaer og på tværs af alle ruter.
8. **Prioritet:** `P1 – Høj`
9. **Eventuelle tekniske overvejelser:**
   Re-record `undo-snackbar-dark.png` og `undo-snackbar-light.png` efter rettelsen.

---

## `R1-04` — Udfladet Light Mode-kortadskillelse (manglende `CardDefaultBorder` på `ExerciseGridCard` og `GroupedCardItem`) samt ikke-monoton `surfaceContainer`-rampe i `Theme.kt`

1. **ID på observationen:** `R1-04` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [ExerciseGridCard.kt:279-287](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/ExerciseGridCard.kt#L279-L287), [GroupedCardItem.kt:48-96](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/GroupedCardItem.kt#L48-L96), [IndustrialSectionCard.kt:52-60](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/IndustrialSectionCard.kt#L52-L60), [Theme.kt:116-127](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt#L116-L127), [Theme.kt:320-321](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt#L320-L321), [Theme.kt:393-399](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt#L393-L399)
   - Goldens: [workout-session-active-light.png](file:///e:/Ironlog/app/src/test/screenshots/workout-session-active-light.png), [log-completed-readonly-light.png](file:///e:/Ironlog/app/src/test/screenshots/log-completed-readonly-light.png), [exercise-library-light.png](file:///e:/Ironlog/app/src/test/screenshots/exercise-library-light.png), [post-session-report-light.png](file:///e:/Ironlog/app/src/test/screenshots/post-session-report-light.png), [tokens-light.png](file:///e:/Ironlog/app/src/test/screenshots/tokens-light.png)
3. **Beskrivelse af det eksisterende problem:**
   I Light Mode har `IndustrialSectionCard` (fx `post-session-report-light.png`, `settings-light.png`, `progress-screen-light.png`) en knivskarp `1.dp` kant (`CardDefaultBorder` = `1.dp` `#D8DDE6`), fordi `CardShadowElevation` er `0.dp` og hvide `#FFFFFF`-kort ellers kun har **1.07:1** luminanskontrast mod `#F4F6F9`-skærmbaggrunden. Men appens to mest brugte kortkomponenter — `ExerciseGridCard` på Today (`ExerciseGridCard.kt:279-287`, se `workout-session-active-light.png` og `log-completed-readonly-light.png`) og `GroupedCardItem` i Exercise Library (`GroupedCardItem.kt:81-85`, se `exercise-library-light.png`) — **glemmer begge at sætte `border = CardDefaultBorder`** (når `ExerciseGridCard` ikke er det aktive sæt-kort)! Resultatet er, at inaktive øvelseskort på Today og samtlige øvelsesrækker i Exercise Library flyder visuelt ud i den lyse baggrund i skarpt dagslys/træningscenter-belysning. (I `GroupedCardItem.kt:48-79` ligger tilmed 32 linjers død kode, der beregner en specialskåret `shadowShape` for `CardShadowElevation`, som er konstant `0.dp`!).
   Samtidig er Light Mode-overfladerampen i `Theme.kt:119-123` ikke-monoton: `surfaceContainerLowest = #FFFFFF` → `surfaceContainerLow = #F0F3F7` → `surfaceContainer = #FFFFFF` → `surfaceContainerHigh = #E8ECF2`. Fordi `SheetContainer` i Light Mode også er `#FFFFFF` (`Theme.kt:398`), har ethvert komponent der bruger `MaterialTheme.colorScheme.surfaceContainer` inde i et bottom sheet `0%` kontrast mod arkets baggrund.
4. **Hvorfor det er et problem:**
   I et kraftigt oplyst træningscenter mister Light Mode sin strukturelle kortafgrænsning netop på Today-loggen og i Øvelsesbiblioteket, mens den på alle øvrige skærme står skarpt med `1.dp` ramme. Den knækkede overfladerampe gør samtidig M3-tokens uforudsigelige i Light Mode.
5. **Den anbefalede forbedring:**
   Tilføj `CardDefaultBorder` som fallback-kant på `ExerciseGridCard` (når `!isActiveCard`) og på `GroupedCardItem`, fjern den døde `shadowShape`-kode i `GroupedCardItem`, og gør Light Mode `surfaceContainer`-rampen strengt monoton.
6. **Konkret løsningsforslag:**
   - **`ExerciseGridCard.kt:271-277`:** Ændr `cardBorder` fra `else -> null` til `else -> CardDefaultBorder` (`null` i Dark Mode, `1.dp outlineVariant` i Light Mode — præcis som `Theme.kt:393` allerede har designet `CardDefaultBorder` til!).
   - **`GroupedCardItem.kt:81-85`:** Tilføj `border = CardDefaultBorder` på `Card(...)` og slet linje 48–79 (`shadowShape`).
   - **`Theme.kt:118-124` (LightColorScheme):** Gør rampen monoton fra hvid kortflade ned gennem neutrale kølige trin:
     - `background = #F4F6F9`, `surface = #F4F6F9`
     - `surfaceContainerLowest = #FFFFFF` (hævede kort & sheets)
     - `surfaceContainerLow = #F7F9FC`
     - `surfaceContainer = #EEF2F6`
     - `surfaceContainerHigh = #E5EAF0`
     - `surfaceContainerHighest = #DCE2EA`.
7. **Forventet effekt på brugeroplevelsen:**
   Markant bedre læsbarhed og taktil præcision i Light Mode på tværs af Today, Exercise Library og bottom sheets — uden at ændre én pixel af Dark Modes rene kantløse kort.
8. **Prioritet:** `P1 – Høj`
9. **Eventuelle tekniske overvejelser:**
   Da `CardDefaultBorder` allerede returnerer `null` i Dark Mode (`Theme.kt:393-395`), påvirker kortramme-rettelsen udelukkende Light Mode-goldens.

---

## `R1-05` — Systemisk ikon-blanding mellem `icons-lucide` og rå Material `Icons.*` (selv på samme bundfane, samme topbar og samme menu)

1. **ID på observationen:** `R1-05` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [BottomNavDestination.kt:21-48](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/BottomNavDestination.kt#L21-L48), [IronLogScaffold.kt:797-912](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L797-L912), [ExerciseGridCard.kt:459-828](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/ExerciseGridCard.kt#L459-L828), [BrandPickerBottomSheet.kt:400-436](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/BrandPickerBottomSheet.kt#L400-L436), [CustomDateRangeSheet.kt:15-16](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/CustomDateRangeSheet.kt#L15-L16), [CustomDateRangeSheet.kt:98](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/CustomDateRangeSheet.kt#L98), [BackupScreen.kt:258-340](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/backup/BackupScreen.kt#L258-L340), [VolumeCockpitScreen.kt:176-839](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/VolumeCockpitScreen.kt#L176-L839)
   - Goldens: [nav-bottom-dark.png](file:///e:/Ironlog/app/src/test/screenshots/nav-bottom-dark.png), [nav-topbar-light.png](file:///e:/Ironlog/app/src/test/screenshots/nav-topbar-light.png), [log-editing-topbar-menu-dark.png](file:///e:/Ironlog/app/src/test/screenshots/log-editing-topbar-menu-dark.png), [custom-date-range-light.png](file:///e:/Ironlog/app/src/test/screenshots/custom-date-range-light.png), [backup-dark.png](file:///e:/Ironlog/app/src/test/screenshots/backup-dark.png), [brand-picker-dark.png](file:///e:/Ironlog/app/src/test/screenshots/brand-picker-dark.png)
3. **Beskrivelse af det eksisterende problem:**
   Appen blander to fundamentalt forskellige ikonfamilier — `com.composables:icons-lucide` (`2.0dp` ensartet afrundet streggeometri) og Googles ældre Material `Icons.Filled / Outlined / Default` (`24dp` kantede, massivt udfyldte former) — direkte side om side i de samme komponenter:
   - **Bundnavigation (`BottomNavDestination.kt:34-39`, `nav-bottom-dark.png`):** Fane 3 (`Exercises`) bruger `Lucide.Dumbbell` når den ikke er valgt, men skifter til **Material `Icons.Filled.FitnessCenter`** (en helt anden silhuet og vinkel!) når fanen vælges! De øvrige 3 faner bruger udelukkende Material-ikoner (`EventAvailable`, `ListAlt`, `Analytics`).
   - **Today Topbar & Overflow-menu (`nav-topbar-light.png`, `log-editing-topbar-menu-dark.png`):** I topbaren står Material `Icons.Default.MoreVert` (`⋮`) `4.dp` ved siden af `Lucide.Settings`. Åbnes `⋮`-menuen, har række 1 (`Configure volume`) Material `Icons.Default.Tune`, mens række 2, 3 og 4 lige nedenunder bruger `Lucide.Check`, `Lucide.Settings` og `Lucide.Trash2`!
   - **Samme række / samme sheet:** I `BrandPickerBottomSheet.kt` tegnes favorit-stjernen på rækken med Material `Icons.Default.Star` (linje 400), mens menuen på *samme række* bruger `Lucide.Star` / `Lucide.StarOff` (linje 436). I `CustomDateRangeSheet` (`custom-date-range-light.png`) bruger headeren `Lucide.CalendarRange` og `Lucide.X`, mens rækkerne 24dp længere nede bruger Material `Icons.Filled.CalendarMonth` og `Icons.Filled.Edit`. Og på `BackupScreen` (`backup-dark.png`) bruger kort 1 og 3 `Lucide.Upload` og `Lucide.SlidersHorizontal`, mens kort 2 i midten bruger Material `Icons.Default.History`.
4. **Hvorfor det er et problem:**
   Ikon-inkonsistens på dette niveau ødelægger den visuelle finish og får UI'et til at se sammenstykket ud af forskellige kodegenerationer — særligt når et bundnav-ikon ændrer designfamilie ved tap, og to nabo-ikoner i samme topbar/menu har forskellig stregtykkelse, hjørneradius og optisk vægt.
5. **Den anbefalede forbedring:**
   Standardisér 100% på **`Lucide`** på tværs af hele appen (da Lucides rene `2px` tekniske streg passer langt bedre til IronLogs industrielle formsprog end M2-ikonerne) og fjern `androidx.compose.material:material-icons-extended`-afhængigheden fra `app/build.gradle.kts`.
6. **Konkret løsningsforslag:**
   - **Bundnavigation (`BottomNavDestination.kt`):** Brug et sammenhængende Lucide-sæt på alle 4 faner (`Lucide.CalendarCheck` for Today, `Lucide.ClipboardList` for Programs, `Lucide.Dumbbell` for Exercises, `Lucide.TrendingUp` eller `Lucide.ChartLine` for Progress), hvor aktiv tilstand markeres af den eksisterende `secondaryContainer`-pille + `primary` ikonfarve (så silhuetten aldrig hopper ved faneskift).
   - **Globale udskiftninger:** `Icons.Default.MoreVert` → `Lucide.EllipsisVertical`; `Icons.Default.Tune` → `Lucide.SlidersHorizontal`; `Icons.Default.History` → `Lucide.History`; `Icons.Filled.CalendarMonth` → `Lucide.Calendar`; `Icons.Filled.Edit` → `Lucide.Pencil`; `Icons.Default.SwapHoriz` → `Lucide.ArrowLeftRight`; `Icons.Default.DragHandle` → `Lucide.GripHorizontal`; `Icons.Default.Star` → `Lucide.Star` (for udfyldt favorit-stjerne kan en enkelt custom vector med `fill = primary` på Lucides eksakte stjerne-sti bruges).
7. **Forventet effekt på brugeroplevelsen:**
   Et markant mere gennemført, roligt og sammenhængende visuelt udtryk på samtlige skærme — plus mindre APK-størrelse ved at droppe `material-icons-extended`.
8. **Prioritet:** `P1 – Høj`
9. **Eventuelle tekniske overvejelser:**
   Tilføj en regel i `gradle/design-rules.gradle.kts`, der forbyder import af `androidx.compose.material.icons.*`.

---

## `R1-06` — `RestTimerBar` progress-fill tegner en `16.dp` afrundet kapsel midt gennem knapperne og bryder visuelt sammen ved stor skrift (`≥ 1.5×`)

1. **ID på observationen:** `R1-06` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [ScaffoldBars.kt:248-291](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/ScaffoldBars.kt#L248-L291), [ScaffoldBars.kt:739-744](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/ScaffoldBars.kt#L739-L744)
   - Goldens: [shell-rest-bar-running-dark.png](file:///e:/Ironlog/app/src/test/screenshots/shell-rest-bar-running-dark.png), [k1-resttimer-light.png](file:///e:/Ironlog/app/src/test/screenshots/k1-resttimer-light.png), [shell-today-2x-dark.png](file:///e:/Ironlog/app/src/test/screenshots/shell-today-2x-dark.png)
3. **Beskrivelse af det eksisterende problem:**
   I `RestTimerRunningContent` (`ScaffoldBars.kt:248-291`) er den ydre container allerede klippet med `.clip(TimerBarShape)` (`RoundedCornerShape(28.dp)`). Men `RestTimerBackgroundFill` (linje 739–744) tegner den fremadskridende blå progress-baggrund med `drawRoundRect(..., cornerRadius = CornerRadius(16.dp.toPx()))`!
   - Ved `1.0×` skrift (`shell-rest-bar-running-dark.png`, `k1-resttimer-light.png`) giver det progress-fyldet en buet `16.dp` højrekant, som skærer skævt ind bag `3:00 ▾`- og `+30`-knappernes `12.dp` firkantede rammer (tre forskellige kurver oven i hinanden: `28.dp` yderskal, `16.dp` progress-bue og `12.dp` knapramme).
   - Ved `2.0×` skrift (`shell-today-2x-dark.png`) skifter `RestTimerRunningContent` til et to-rækkers `Column`-layout (nedtælling `1:42` øverst til venstre; knapperne `2:30 ▾`, `+30` og `Skip` på række 2). Her strækker den `16.dp`-afrundede progress-blok sig i fuld højde ned gennem venstre halvdel af begge rækker, efterlader et stort tomt blåtonet hul under `1:42` og skærer midt igennem teksten på `2:30 ▾`-knappen!
4. **Hvorfor det er et problem:**
   Hviletimeren er det mest synlige live-element under hele træningen. Sammenstødet mellem tre uforenelige radier ved normal skrift ser uroligt ud, og ved stor skrift (`≥ 1.5×`) ødelægger baggrundsfyldet både læsbarhed og visuel struktur i bundbaren.
5. **Den anbefalede forbedring:**
   Lad den ydre `TimerBarShape`-clip stå alene for de ydre hjørner og tegn progress-fyldet med en ren, skarp vertikal forkant (`drawRect` + en `1.5.dp` `primary.copy(alpha = 0.45f)` hårlinje ved forkanten) ved `1.0×` skrift — og skift ved `useStackedLayout` (`fontScale >= 1.5f`) til en dedikeret `4.dp` horisontal progress-skinne mellem række 1 og række 2 (eller i bunden af kortet).
6. **Konkret løsningsforslag:**
   - **Standard (`fontScale < 1.5f`):** Udskift `drawRoundRect` i `RestTimerBackgroundFill` med `drawRect(color = fillColor, size = Size(size.width * progress, size.height))` efterfulgt af en diskret `1.dp` vertikal mållinje ved `x = size.width * progress`. Fordi forældre-`Box`en har `.clip(TimerBarShape)`, følger venstre side automatisk den `28.dp` pilleform perfekt, mens forkanten er en skarp, præcis industriel måler uden falsk kapselbue.
   - **Stacked (`fontScale >= 1.5f`):** Gør kortbaggrunden ensartet `surfaceContainerHigh`, placer `1:42` + preset-knappen (`2:30 ▾`) sammen på række 1 (`SpaceBetween`), en fuldbredde `4.dp` `LinearProgressIndicator` i midten, og `+30s` + `Skip` som to lige brede knapper på række 2.
7. **Forventet effekt på brugeroplevelsen:**
   Hviletimeren føles som et præcist måleinstrument ved normal skrift og forbliver 100% velordnet og letlæselig for svagsynede brugere med stor skrift.
8. **Prioritet:** `P1 – Høj`
9. **Eventuelle tekniske overvejelser:**
   Ingen ændring af `WorkoutTimerService` eller state-flow; ren `Canvas`/layout-ændring i `ScaffoldBars.kt`.

---

## `R1-07` — Invers og sammenklappet typografiskala i `Theme.kt`, undertonet `IndustrialSectionCard`-titel og 3 konkurrerende topbar-titelstørrelser

1. **ID på observationen:** `R1-07` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [Theme.kt:174-260](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt#L174-L260), [IndustrialSectionCard.kt:33](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/IndustrialSectionCard.kt#L33), [IndustrialSectionCard.kt:72](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/IndustrialSectionCard.kt#L72), [IronLogRows.kt:40-44](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/IronLogRows.kt#L40-L44), [IronLogScreenHeader.kt:34-43](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/IronLogScreenHeader.kt#L34-L43), [VolumeCockpitScreen.kt:164](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/VolumeCockpitScreen.kt#L164), [EditExerciseScreen.kt:260-280](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt#L260-L280), [SettingsScreen.kt:84](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/settings/SettingsScreen.kt#L84), [BackupScreen.kt:239](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/backup/BackupScreen.kt#L239)
   - Goldens: [tokens-dark.png](file:///e:/Ironlog/app/src/test/screenshots/tokens-dark.png), [tokens-light.png](file:///e:/Ironlog/app/src/test/screenshots/tokens-light.png), [settings-dark.png](file:///e:/Ironlog/app/src/test/screenshots/settings-dark.png), [edit-exercise-dark.png](file:///e:/Ironlog/app/src/test/screenshots/edit-exercise-dark.png)
3. **Beskrivelse af det eksisterende problem:**
   Inspektion af `tokens-dark.png` og `Theme.kt:174-260` afslører tre strukturelle fejl i typografisystemet:
   1. **Invers `display`-skala:** `displayLarge = 34.sp`, **`displayMedium = 24.sp`**, **`displaySmall = 32.sp`**, `headlineLarge = 28.sp`! `displayMedium` er altså `8.sp` *mindre* end `displaySmall` og `4.sp` mindre end `headlineLarge`.
   2. **Sammenklappede duplikat-slots og manglende `14.sp` brødtekst:** `titleMedium` og `bodyLarge` er 100% identiske (`16.sp`, `w500`, `22.sp` linjehøjde); `titleSmall` og `labelLarge` er 100% identiske (`14.sp`, `w650`); `bodyMedium` og `bodySmall` er 100% identiske (`13.sp`, `w500`). Der findes intet `14.sp` almindeligt brødteksttrin (`w400`/`w500`) i hele temaet.
   3. **Omvendt hierarki i kort og topbars:** Fordi `titleMedium` kun har `FontWeight(500)`, bliver standard-sektionsoverskriften i `IndustrialSectionCard` (`titleMedium` + `onSurfaceVariant`, linje 33 & 72) visuelt *tyndere og svagere* end sine egne underrækker i `RowTitle` (`16.sp` + `w650` + `onSurface`), hvilket har tvunget `SettingsScreen` til at bruge UPPERCASE tracking-hacks (`"APPEARANCE"`, `"REST TIMER"`), mens andre skærme bruger Sentence case. Samtidig definerer `IronLogScreenHeader.kt:34` `titleLarge` (`18.sp`) som standard for underskærme, men `SettingsScreen`, `BackupScreen`, `AiExportScreen` og `VolumeCockpitScreen` overrider alle manuelt til `headlineMedium` (`22.sp`), mens `EditExerciseScreen.kt:260` helt dropper `IronLogScreenHeader` og bygger sin egen `Row`!
4. **Hvorfor det er et problem:**
   Når M3-typografitokens bryder monotonien (`Medium < Small`) og halvdelen af skalaen er dubletter, må udviklere konstant overstyre `fontWeight` og `titleStyle` lokalt, hvilket skaber uens overskrifter på tværs af appens skærme og dialoger (fx bruger slet-dialogen i `ProgramBuilderGridAndSheets.kt:80` `titleSmall` `14.sp` som dialogtitel!).
5. **Den anbefalede forbedring:**
   Ret `IronLogTypography` til en strengt monoton, distinkt skala med et reelt `14.sp` `bodyMedium`-trin, giv `titleMedium` vægt `600` (`SemiBold`), og ensret alle underskærmes topbars på én enkelt `IronLogScreenHeader`-standard (`20.sp`/`22.sp` `headlineMedium`).
6. **Konkret løsningsforslag:**
   - **Monoton `IronLogTypography` (`Theme.kt`):**
     - `displayLarge`: `34.sp / 40.sp / w700` (Top-level fane-titler)
     - `displayMedium`: `30.sp / 36.sp / w700` (Store KPI-/timer-tal)
     - `displaySmall`: `26.sp / 32.sp / w700`
     - `headlineLarge`: `24.sp / 30.sp / w700`
     - `headlineMedium`: `20.sp / 26.sp / w700` (Fast standard i `IronLogScreenHeader` på ALLE pushed underskærme, inkl. `EditExerciseScreen`)
     - `titleLarge`: `18.sp / 24.sp / w650` (Dialog- og Sheet-titler)
     - `titleMedium`: `16.sp / 22.sp / w600` (Kort- og rækketitler)
     - `titleSmall` / `labelLarge`: `14.sp / 20.sp / w600` (Knapper, tabs, kompakte undertitler)
     - `bodyLarge`: `16.sp / 22.sp / w450` · `bodyMedium`: `14.sp / 20.sp / w450` · `bodySmall`: `12.sp / 16.sp / w450`
     - `labelMedium`: `12.sp / 16.sp / w600` (Sektions-kickers) · `labelSmall`: `11.sp / 14.sp / w600`.
   - **Kort-sektionstitler (`IndustrialSectionCard`):** Brug én konsekvent stil på tværs af appen (enten `titleMedium` `16.sp w600 onSurface` for korttitler eller `labelMedium` `12.sp w600 uppercase letterSpacing = 0.8.sp onSurfaceVariant` for gruppe-kickers som i Settings).
7. **Forventet effekt på brugeroplevelsen:**
   Tydelig skelnen mellem sektionstitler, rækketitler, brødtekst og sekundære metadata samt fuld visuel ro ved navigation mellem hovedfaner og underskærme.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   Fordi ændring af `Theme.kt`-typografi rammer størstedelen af Roborazzi-goldens, bør dette gennemføres i én dedikeret, isoleret token-bølge med tilhørende golden-opdatering.

---

## `R1-08` — 5 uforenelige selection-idiomer og brudt komponentkonsistens på tværs af bottom sheets, dialoger og menuer

1. **ID på observationen:** `R1-08` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [IronLogBottomSheet.kt:192-265](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/IronLogBottomSheet.kt#L192-L265), [IronLogSheetHeader.kt:34](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/IronLogSheetHeader.kt#L34), [ProgramBuilderSheets.kt:217-245](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderSheets.kt#L217-L245), [BrandPickerBottomSheet.kt:413-419](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/BrandPickerBottomSheet.kt#L413-L419), [AiExportExercisePickerSheet.kt:161-228](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportExercisePickerSheet.kt#L161-L228), [ExerciseNotesSheet.kt:159-231](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/ExerciseNotesSheet.kt#L159-L231), [ExerciseNotesSheet.kt:470-505](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/ExerciseNotesSheet.kt#L470-L505), [SettingsScreen.kt:318-371](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/settings/SettingsScreen.kt#L318-L371), [SettingsScreen.kt:416-439](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/settings/SettingsScreen.kt#L416-L439), [ProgramBuilderGridAndSheets.kt:73-112](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderGridAndSheets.kt#L73-L112)
   - Goldens: [progress-keylift-picker-dark.png](file:///e:/Ironlog/app/src/test/screenshots/progress-keylift-picker-dark.png), [redesign-progression-sheet-light.png](file:///e:/Ironlog/app/src/test/screenshots/redesign-progression-sheet-light.png), [picker-dark.png](file:///e:/Ironlog/app/src/test/screenshots/picker-dark.png), [brand-picker-dark.png](file:///e:/Ironlog/app/src/test/screenshots/brand-picker-dark.png), [ai-coach-studio-picker-dark.png](file:///e:/Ironlog/app/src/test/screenshots/ai-coach-studio-picker-dark.png), [ai-coach-studio-import-diff-dark.png](file:///e:/Ironlog/app/src/test/screenshots/ai-coach-studio-import-diff-dark.png), [log-notes-history-light.png](file:///e:/Ironlog/app/src/test/screenshots/log-notes-history-light.png), [volume-supplier-set-editor-dark.png](file:///e:/Ironlog/app/src/test/screenshots/volume-supplier-set-editor-dark.png), [settings-light.png](file:///e:/Ironlog/app/src/test/screenshots/settings-light.png)
3. **Beskrivelse af det eksisterende problem:**
   Trods gode basiskomponenter (`IronLogBottomSheet`, `IronLogSheetHeader`, `IronLogConfirmDialog`, `IronLogOverflowMenu`, `IronLogSegmentedControl`) afviger enkeltflader i stort omfang med egne engangsvarianter:
   - **5 forskellige selection-rækker for nøjagtig samme opgave:**
     1. `KeyLiftPickerSheet` & `PeriodizationModelSheet` (`progress-keylift-picker-dark.png`): `IronLogSelectableRow` med blåt containerfyld + **nøgent højre flueben** (ingen cirkel i uvalgt tilstand).
     2. `ProgressionStrategySheet` (`redesign-progression-sheet-light.png`): Custom `32.dp` **venstre radiocirkel** (12dp prik inden i 22dp ring).
     3. `QuickExercisePickerSheet` & `BrandPickerBottomSheet` (`picker-dark.png`, `brand-picker-dark.png`): **Højre** `24.dp` ring / fyldt blå cirkel med hvidt flueben.
     4. `AiExportExercisePickerSheet` (`ai-coach-studio-picker-dark.png`): **Venstre** `24.dp` ring / fyldt blå cirkel med hvidt flueben (`PickerSelectionCircle`).
     5. `AiExportScreen` (`ai-coach-studio-export-dark.png`, `ai-coach-studio-import-diff-dark.png`): Rå Material 3 `RadioButton` og firkantet M3 `Checkbox`.
   - **Afvigende `ExerciseNotesSheet` (`log-notes-history-light.png`):** Bygger sin egen `ExerciseNotesHeader` uden `X`-luk-knap i top-højre (brugeren tvinges ned i en fuldbredde blå `IronLogPrimaryButton("Close")` i bunden blot for at lukke fanen History!), tinter sit header-badge-ikon med `primary` (mens `IronLogSheetHeader.kt:34` tinter med mat grå `onSurfaceVariant` på blå `primaryContainer`, se `volume-supplier-set-editor-dark.png`!), bruger en rå M3 `PrimaryTabRow` med bundstreg for `Notes | History` i stedet for `IronLogSegmentedControl`, og farver slet-knappen i sin discard-dialog via `scheme.copy(primary = scheme.error)` (som giver ferskrosa `#FFB4AB` med mørk tekst i Dark Mode i stedet for `DestructiveFill #EF5350` med hvid tekst!).
   - **Særkomponenter i `SettingsScreen` (`settings-light.png`) & rå input-dialoger:** `SettingsScreen` bygger sin egen outlined 3-segment `ThemeModeSelector` (linje 318) i stedet for `IronLogSegmentedControl` (som bruges på `BackupScreen` ét klik derfra!) og bruger en rå M3 `DropdownMenu` (linje 416) til hviletid i stedet for `IronLogOverflowMenu`. Endelig bruger 5 input-dialoger (bl.a. *Rename program*, *Rename day*, *Delete day* i `ProgramBuilderGridAndSheets.kt:73` med `14.sp` titel, *New brand* i `EditExerciseScreen.kt:530` og *Adjust all sets* i `VolumeCockpitPanels.kt:92`) rå M3 `AlertDialog` med varierende typografi og knapkomponenter.
4. **Hvorfor det er et problem:**
   Brugeren kan ikke opbygge muskelhukommelse for, om enkeltvalg vs. flervalg sidder til venstre eller højre, eller hvordan et ark lukkes. Desuden giver `onSurfaceVariant`-tint på `primaryContainer` i `IronLogSheetHeader` et dødt, gråt ikon i alle sheet-headere i Dark Mode.
5. **Den anbefalede forbedring:**
   Konsolidér alle valg-, ark-, menu- og dialogmønstre omkring ét sæt strenge standardkomponenter: én `IronLogSelectableRow` med tydelig forskel på single-select (radio) og multi-select (check-cirkel), én `IronLogInputDialog`, samt konsekvent brug af `IronLogSheetHeader`, `IronLogSegmentedControl` og `IronLogOverflowMenu`.
6. **Konkret løsningsforslag:**
   - **`IronLogSelectableRow`:** Standardisér indikatoren i højre side (`trailing`) på tværs af alle pickers:
     - `Role.RadioButton` (enkeltvalg): `22.dp` ydre ring (`outline`) → ved valg `primary` ring med `10.dp` indre prik.
     - `Role.Checkbox` (flervalg): `22.dp` afrundet firkant (`6.dp` radius) eller cirkel med `outline` kant → ved valg fyldt `primary` med `onPrimary` `Lucide.Check`.
   - **`IronLogSheetHeader.kt:34`:** Ret badge-ikonets standard-tint fra `onSurfaceVariant` til `onPrimaryContainer` (Dark Mode `#D1E4FF` / Light Mode `#00315F` — eller `primary`), så ikonet står klart mod `primaryContainer`-cirklen.
   - **`ExerciseNotesSheet`:** Skift til `IronLogSheetHeader` (med `X`-knap), `IronLogSegmentedControl` for `Notes | History`, skjul bund-footeren helt på den skrivebeskyttede `History`-fane (så `Save note` kun vises på `Notes`-fanen), og brug `IronLogConfirmDialog(destructive = true)` for `"Discard unsaved note?"`.
   - **`SettingsScreen` & Input-dialoger:** Skift `ThemeModeSelector` til `IronLogSegmentedControl`, hviletids-dropdown til `IronLogOverflowMenu`, og pak de 5 rå input-`AlertDialog`s i en fælles `IronLogInputDialog` (samme `DialogShape`, `titleLarge`-header og `IronLogPrimaryButton` / `IronLogTertiaryButton`-række som `IronLogConfirmDialog`).
7. **Forventet effekt på brugeroplevelsen:**
   Samtlige 18 bottom sheets, 28 dialoger og 16 menuer føles som ét helstøbt, professionelt produktsystem.
8. **Prioritet:** `P1 – Høj`
9. **Eventuelle tekniske overvejelser:**
   Bevar eksisterende `testTag`s (fx `AiPickerSelectionIndicatorTag`) inde i den konsoliderede `IronLogSelectableRow`, så eksisterende UI-tests består uændret.

---

## `R1-09` — Mudret Light Mode `WARNING`-tint i `SignalPalette` samt lavkontrast (`1.25:1`) `Missed`-prik og kryptisk `Partial`-halvbue i `DateStrip`

1. **ID på observationen:** `R1-09` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [Theme.kt:58-78](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt#L58-L78), [Theme.kt:478-497](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt#L478-L497), [DateStrip.kt:272-326](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/DateStrip.kt#L272-L326)
   - Goldens: [tokens-light.png](file:///e:/Ironlog/app/src/test/screenshots/tokens-light.png), [numpad-warning-light.png](file:///e:/Ironlog/app/src/test/screenshots/numpad-warning-light.png), [date-strip-markers-light.png](file:///e:/Ironlog/app/src/test/screenshots/date-strip-markers-light.png), [date-strip-markers-dark.png](file:///e:/Ironlog/app/src/test/screenshots/date-strip-markers-dark.png)
3. **Beskrivelse af det eksisterende problem:**
   1. **`SignalPalette(WARNING)` i Light Mode (`Theme.kt:484-489`, `tokens-light.png`):** `Theme.kt:62` definerer en klar, varm rav-gul containerfarve `WarningContainerLight = Color(0xFFFFE08A)` og mørkebrun tekstfarve `WarningLight = Color(0xFF8A5A00)` — men `WarningContainerLight` bruges **aldrig** noget sted i koden! I stedet beregner `signalPalette(SignalTone.WARNING)` containeren som `WarningLight.copy(alpha = 0.12f)` (`12%` mørkebrun `#8A5A00` oven på gråhvid `#F4F6F9`), hvilket i `tokens-light.png` resulterer i en snavset, mudret gråbrun flade uden tydelig advarselskulør. (Tilsvarende er `InfoContainerLight` og `InfoContainerDark` på linje 65 og 77 ubrugte).
   2. **Kalendermarkører i `DateStrip` (`date-strip-markers-light.png`, `-dark.png`):** Under datoerne (`13..19`) tegnes 4 statustilstande, som lider af både kontrastbrud og ulogisk ikonografi:
      - `isMissed` (dag `14`, `DateStrip.kt:290`): Tegnes som en `6.dp` udfyldt prik i `outlineVariant` (`#D8DDE6` på `#F4F6F9` i Light Mode = **1.25:1 kontrast**, langt under WCAG 1.4.11's `3.0:1`-krav for meningsbærende grafik — næsten usynlig i `date-strip-markers-light.png`!).
      - `isUpcomingScheduled` (dag `17`–`19`, `DateStrip.kt:296`): Tegnes som en hul `1.5.dp` ring i `outline` — altså *højere* kontrast end en misset dag, og med omvendt konvention af næsten alle kalender-apps (hvor fyldt prik = planlagt begivenhed).
      - `isPartial` (dag `15`, `DateStrip.kt:272-288`): Tegnes med `drawArc(startAngle = 180f, sweepAngle = 180f)` i grå `outline` — en lillebitte `7.dp` opadvendt bue (`◠`), der ligner en afskåret cirkel eller renderingsartefakt.
      - `CompletedDayMarker` (dag `13`, `DateStrip.kt:319-326`): Tegner fluebenet i neutral grå `onSurfaceVariant` i stedet for appens semantiske `tertiary`-grønne succesfarve.
4. **Hvorfor det er et problem:**
   Brugeren kan ikke aflæse sin træningsuge ved et hurtigt øjekast i `DateStrip` (særligt i Light Mode, hvor missede dage forsvinder, gennemførte dage mangler grøn bekræftelse, og delvise pas ligner en grafikfejl), og advarselsbannere i Light Mode mister deres semantiske signalværdi.
5. **Den anbefalede forbedring:**
   Brug de eksisterende dedikerede container-tokens i `signalPalette()` i Light Mode, og giv `DateStrip`'s 4 dag-markører mindst `3:1` kontrast samt selvforklarende, universel formgivning.
6. **Konkret løsningsforslag:**
   - **`signalPalette()` (`Theme.kt:478-497`):** I Light Mode skal `WARNING` bruge `container = WarningContainerLight.copy(alpha = 0.55f)` (`#FFF1C2`), `border = Color(0xFFE0A800)` og `accent = WarningLight` (`#7A4F00`), så advarsler får en ren, varm rav-tone med >7:1 tekstkontrast. Brug tilsvarende `TertiaryContainerLight` for `POSITIVE` og `InfoContainerLight` for `INFO`.
   - **`DateStrip` markører (`DateStrip.kt:252-326`, højde `10.dp`):**
     - **Completed:** `10.dp` `Lucide.Check` i `MaterialTheme.colorScheme.tertiary` (grøn) — på valgt dag `onPrimary`.
     - **Partial (i gang / delvist gennemført):** `8.dp` cirkel med `tertiary` venstre halvcirkel udfyldt + `tertiary` `1.5.dp` hel ydre ring (`◐` halvt fyldt målecirkel — tydeligt aflæselig som "delvist færdig").
     - **Upcoming scheduled:** `5.dp` udfyldt prik i `primary.copy(alpha = 0.65f)` (klassisk kalenderprik for planlagt pas).
     - **Missed:** `7.dp` lille vandret streg (`—`) eller kryds/ hul ring i `warning.accent` / `onSurfaceVariant` med `≥ 3.5:1` kontrast mod `background`.
7. **Forventet effekt på brugeroplevelsen:**
   Træningsugen aflæses på under et halvt sekund i både mørkt og lyst tema, og advarsler står rent og professionelt i Light Mode.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   Opdatér `date-strip-markers-dark.png`, `date-strip-markers-light.png` og `tokens-light.png`.

---

## `R1-10` — Manglende `Cancel`-handling på `CustomNumpad` i Program Builder, 7 vs. 3 vægt-inkrementer mellem Exercise Editor og Builder, samt afskåret `Max reps`-stepper

1. **ID på observationen:** `R1-10` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [ProgramBuilderScreen.kt:219](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt#L219), [ProgramBuilderScreen.kt:707-729](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt#L707-L729) vs. [WorkoutCalendarContent.kt:322-370](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarContent.kt#L322-L370), [EditExerciseScreen.kt:474](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt#L474) vs. [ProgramBuilderSheets.kt:338](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderSheets.kt#L338)
   - Goldens: [numpad-dark.png](file:///e:/Ironlog/app/src/test/screenshots/numpad-dark.png), [edit-exercise-dark.png](file:///e:/Ironlog/app/src/test/screenshots/edit-exercise-dark.png), [redesign-progression-sheet-light.png](file:///e:/Ironlog/app/src/test/screenshots/redesign-progression-sheet-light.png), [progression-pair-360-dark.png](file:///e:/Ironlog/app/src/test/screenshots/progression-pair-360-dark.png)
3. **Beskrivelse af det eksisterende problem:**
   Tre sammenhængende friktionspunkter rammer opsætningen af tal og progression i Program Builder:
   1. **Ingen `Cancel`-vej ud af `CustomNumpad` i Builder:** På Today (`WorkoutCalendarContent.kt:369`, `numpad-dark.png`) viser `NumpadEchoStrip` en tydelig `X` (`Cancel numpad`)-knap til højre, som ruller cellens oprindelige værdi tilbage. I `ProgramBuilderScreen.kt:707-729` udelades `onCancel` i `NumpadConfig`, og system-Back (`ProgramBuilderScreen.kt:219`) kalder `onNumpadDone()` (som *committer* den nye værdi!). Har brugeren ramt et tal ved en fejl i Builderens numpad, findes der ingen fortryd-knap.
   2. **Uforenelige vægt-inkrementer (`7 trin` vs. `3 trin`):** I `EditExerciseScreen.kt:474` (`edit-exercise-dark.png`) kan brugeren sætte en øvelses vægttrin til **`0.25`, `0.5`, `1`, `1.25`, `2`, `2.5` eller `5 kg`** (fx `0.5 kg` til mikro-plates på Lateral Raises eller `2.0 kg` til håndvægte). Men i `ProgressionStrategySheet` (`ProgramBuilderSheets.kt:338`, `redesign-progression-sheet-light.png`) tilbyder `"Weight increment"`-menuen kun **`1.25 kg`, `2.5 kg` og `5.0 kg`**!
   3. **Afskåret `Max reps`-stepper på `360dp` skærme (`progression-pair-360-dark.png`):** Når brugeren vælger `"Double progression"` i `ProgressionStrategySheet`, udvides arket med `Weight increment`, `Min reps` og `Max reps` — men uden automatisk scroll til de nyåbnede felter klippes `Max reps`-stepperen midt over af footer-kanten på en standard `360×800dp` skærm uden nogen synlig scroll-fade eller indikator.
4. **Hvorfor det er et problem:**
   Isolationsøvelser og håndvægts-/kabeløvelser kan ikke konfigureres med realistiske `0.5 / 1.0 / 2.0 kg` progressionstrin i Program Builder, fejltryk i Builderens numpad tvinger brugeren til at huske og genindtaste den gamle værdi manuelt, og `Max reps` skjules delvist på mindre telefoner.
5. **Den anbefalede forbedring:**
   Tilføj `snapshot + onCancel`-rollback til `ProgramBuilderScreen`'s `NumpadConfig` (identisk med Today), del én fælles `WeightIncrementOptions = listOf(0.25, 0.5, 1.0, 1.25, 2.0, 2.5, 5.0)`-konstant mellem `EditExerciseScreen` og `ProgressionStrategySheet`, og tilføj `scrollAwareFadeEdgesVertical` + `animateScrollToItem` ved ekspansion i `ProgressionStrategySheet`.
6. **Konkret løsningsforslag:**
   - **Builder Numpad Rollback:** Gem `originalValue` når et felt fokuseres i `ProgramBuilderScreen`, og send `onCancel = { restoreOriginalValue(); closeNumpad() }` til `NumpadConfig`.
   - **Fælles inkrement-vælger:** Erstat den 3-elements `DropdownMenu` i `ProgressionStrategySheet` med samme kompakte horisontale chip-række (`0.25 · 0.5 · 1 · 1.25 · 2 · 2.5 · 5 kg`) som i `EditExerciseScreen`, præ-udfyldt med øvelsens `preferredIncrementKg`.
   - **Kompakt `Rep range`-sektion i `ProgressionStrategySheet`:** Vis `Min reps` og `Max reps` med tydelig `scrollAwareFadeEdgesVertical` på arkets scroll-kolonne, og trig `LaunchedEffect(selectedMode)` til at scrolle de udfoldede parametre helt fri af footeren, når `"Double progression"` vælges.
7. **Forventet effekt på brugeroplevelsen:**
   Fuldstændig konsistens mellem øvelseskatalogets udstyrstrin og programbyggeren, tryg fejlretning i numpad og fuldt overblik på `360dp`-enheder.
8. **Prioritet:** `P1 – Høj`
9. **Eventuelle tekniske overvejelser:**
   Domænemodellen gemmer allerede inkrementet som `Double`, så alle 7 værdier understøttes direkte uden DB-migration.

---

## `R1-11` — `VolumeCockpit` skjuler `Under band`-advarsler i neutral grå, lækker intern algoritmejargon, mangler blok-adskillelse i `CycleStrip` og mangler `"Reset to defaults"` i `MuscleTargetEditorSheet`

1. **ID på observationen:** `R1-11` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [LedgerRowView.kt:144-169](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/LedgerRowView.kt#L144-L169), [VolumeCockpitScreen.kt:668](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/VolumeCockpitScreen.kt#L668), [VolumeCockpitScreen.kt:864-882](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/VolumeCockpitScreen.kt#L864-L882), [CycleStrip.kt:117-207](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/CycleStrip.kt#L117-L207), [MuscleTargetEditorSheet.kt:176-248](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/MuscleTargetEditorSheet.kt#L176-L248)
   - Goldens: [volume-cockpit-dark.png](file:///e:/Ironlog/app/src/test/screenshots/volume-cockpit-dark.png), [volume-cockpit-light.png](file:///e:/Ironlog/app/src/test/screenshots/volume-cockpit-light.png), [cycle-strip-13-dark.png](file:///e:/Ironlog/app/src/test/screenshots/cycle-strip-13-dark.png), [configure-volume-footer-dark.png](file:///e:/Ironlog/app/src/test/screenshots/configure-volume-footer-dark.png), [volume-target-calculation-light.png](file:///e:/Ironlog/app/src/test/screenshots/volume-target-calculation-light.png)
3. **Beskrivelse af det eksisterende problem:**
   Visuel gennemgang af `volume-cockpit-dark.png` og `-light.png` mod `LedgerRowView.kt` og `VolumeCockpitScreen.kt` afslører fire tydelige UX- og informationsfejl:
   1. **Asymmetrisk farvekodning skjuler undertrænede muskler:** I `volume-cockpit-dark.png` står `Chest` (`18 / 12 sets · Above band · +6 sets`) med rav-gul advarselsfarve og `▲`-ikon, `Shoulders` (`10 / 10 sets · On target`) står i `tertiary` grøn med `✓`, men **`Quads` (`6 / 12 sets · Under band · −6 sets`)** står i nøjagtig samme afdæmpede grå `onSurfaceVariant` uden ikon som **`Back` (`12 / 16 sets · In band · −4 sets`)**! Koden i `LedgerRowView.kt:144-169` tildeler nemlig kun semantisk farve/ikon til `planned == target` og `OVER`, mens både `IN_BAND` og `UNDER` falder igennem til neutral grå. Samtidig har progress-baren på alle rækker præcis samme blå `primary`-farve uanset om musklen er under, i eller over sit målbånd.
   2. **Uforståelig intern systemjargon på hovedskærmen:** I summary-kortet står `"2 muscles in band (±20%, rounded outward)"` (`VolumeCockpitScreen.kt:864`), og nederst i `"Edit weekly baselines"`-kortet står `"All programs · saved on Save all"` (`VolumeCockpitScreen.kt:668`) — selvom der slet ingen `"Save all"`-knap findes på Volume Cockpit (knappen bor først inde i det endnu uåbnede bottom sheet `MuscleTargetEditorSheet`)!
   3. **Ingen visuel blok-gruppering i `CycleStrip` (`cycle-strip-13-dark.png`):** Søjlerne for uge `1..10` står med identisk mellemrum, mens blok-etiketterne `ACC`, `INT`, `PEAK`, `DEL` svæver nedenunder uden nogen lodret skillelinje, bredere blok-mellemrum eller bund-bracket, der viser præcis hvor `ACC` slutter og `INT` starter.
   4. **Manglende `"Reset to defaults"` i `MuscleTargetEditorSheet` (`configure-volume-footer-dark.png`):** Arket har kun `"Undo changes"` (som tilmed åbner en rød `destructive = true` bekræftelsesdialog blot for at gendanne ugemte ændringer i det åbne ark!) — men når først brugeren har trykket `"Save all"`, findes der ingen knap til at nulstille muskelmålene til IronLogs anbefalede standardværdier.
4. **Hvorfor det er et problem:**
   Hele formålet med et Volume Cockpit er øjeblikkeligt at spotte både over- og under-doserede muskelgrupper. Når `Under band (−6 sets)` ligner `In band` på en prik, overser brugeren huller i sit program, og intern matematisk/UI-jargon svækker tilliden til skærmen.
5. **Den anbefalede forbedring:**
   Giv `Under band` tydelig visuel signalering (nedadgående indikator + farvet/stiplet målmarkør på progress-baren), rens skærmteksterne for intern jargon, tilføj visuel blok-indramning i `CycleStrip`, og giv `MuscleTargetEditorSheet` en `"Reset defaults"`-handling i headeren.
6. **Konkret løsningsforslag:**
   - **`LedgerRowView` status & gauge:**
     - `UNDER`: Vis `Lucide.ArrowDownRight` (`12.dp`) + tekst `"Under target · −6 sets"` i kølig blå/amber accent, og tegn målbåndets minimumstærskel (`targetMin`) som en tydelig lodret tick-streg på selve progress-sporet, så man visuelt kan se afstanden op til båndet.
     - `IN_BAND`: Brug `tertiary` grøn på progress-baren (da musklen *er* inden for målbåndet!) og teksten `"In target band"` (eller `"On target"` ved `planned == target`).
     - `OVER`: Brug `warning.accent` på både progress-barens overskydende segment og `▲ Above target · +6 sets`.
   - **Copy-oprydning:** Ændr `"2 muscles in band (±20%, rounded outward)"` til `"2 of 4 muscles on target"` (detaljen om `±20%` hører hjemme i `(i)`-infodialogen `volume-target-calculation-light.png`), og ændr `"All programs · saved on Save all"` til `"Applies across all programs · Tap to edit"`.
   - **`CycleStrip`:** Indsæt `6.dp` ekstra blok-gap (eller en `1.dp` `outlineVariant` separator) mellem blokskift (`ACC | INT | PEAK | DEL`) samt en tynd horisontal blok-linje under hver bloks uger med bloknavnet centreret under spændet.
   - **`MuscleTargetEditorSheet`:** Tilføj en diskret `"Reset"`-knap i headeren (der åbner en bekræftelsesdialog for at nulstille til standard-baselines), og fjern `destructive = true` på `"Discard unsaved edits?"`.
7. **Forventet effekt på brugeroplevelsen:**
   Volume Cockpit forvandles fra en teknisk tabel til et øjeblikkeligt aflæseligt styringsværktøj med krystalklar status på hver muskelgruppe og makrocyklus-blok.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   Båndstatus (`BandStatus.UNDER`, `IN_BAND`, `OVER`) udregnes allerede i domænelaget og sendes direkte ind i `LedgerRowView`.

---

## `R1-12` — Afdæmpet onboarding og tom-tilstande: `EmptyStateCompact` nedtoner primær CTA, viser `"Copy from history"` ved 0 pas og låser `"Quick start templates"` væk efter første program

1. **ID på observationen:** `R1-12` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [EmptyStates.kt:103-109](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/EmptyStates.kt#L103-L109), [WorkoutCalendarContent.kt:105-120](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarContent.kt#L105-L120), [WorkoutCalendarComponents.kt:133-199](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarComponents.kt#L133-L199), [TrainingProgramListScreen.kt:263](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/TrainingProgramListScreen.kt#L263), [TrainingProgramListScreen.kt:305-348](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/TrainingProgramListScreen.kt#L305-L348), [BottomNavDestination.kt:29](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/BottomNavDestination.kt#L29)
   - Goldens: [workout-calendar-no-program-dark.png](file:///e:/Ironlog/app/src/test/screenshots/workout-calendar-no-program-dark.png), [workout-calendar-no-program-light.png](file:///e:/Ironlog/app/src/test/screenshots/workout-calendar-no-program-light.png), [log-today-empty-dark.png](file:///e:/Ironlog/app/src/test/screenshots/log-today-empty-dark.png), [program-list-empty-dark.png](file:///e:/Ironlog/app/src/test/screenshots/program-list-empty-dark.png), [program-list-populated-dark.png](file:///e:/Ironlog/app/src/test/screenshots/program-list-populated-dark.png)
3. **Beskrivelse af det eksisterende problem:**
   1. **Primær førstegangs-CTA ligner en sekundær handling (`workout-calendar-no-program-dark.png`, `-light.png`):** Når en helt ny bruger åbner IronLog første gang på `Today`, er der intet aktivt program. `EmptyStateCompact` (`EmptyStates.kt:103`) renderer altid sin eneste handling med `IronLogSecondaryButton` (afdæmpet tonal gråblå baggrund) i stedet for `IronLogPrimaryButton` — og der findes ingen sekundær genvej `"Start empty workout"` for brugere, der bare vil logge et ad-hoc pas med det samme!
   2. **`"Copy from history"` vises til brugere med 0 historik (`log-today-empty-dark.png`):** På en tom træningsdag viser `EmptyDayActionsCard` en stor fremtrædende knap `"Copy from history"` selv når databasen indeholder 0 tidligere pas (trykkes der, åbnes blot et tomt ark `log-copy-history-empty-*`).
   3. **Starter-skabeloner forsvinder permanent efter første program (`program-list-populated-dark.png`):** `StarterSplitCard`-skabelonerne (*Upper / Lower*, *Push / Pull / Legs*, *Full Body*) vises kun i `if (programs.isEmpty())` (`TrainingProgramListScreen.kt:305`). Så snart brugeren har oprettet ét enkelt testprogram, er der ingen måde at oprette et nyt program ud fra en af skabelonerne uden at slette alle eksisterende programmer først! Desuden hedder fanen `"Program"` (ental) i bundnavigationen (`BottomNavDestination.kt:29`), men `"Programs"` (flertal) i skærmens topbar (`TrainingProgramListScreen.kt:263`).
4. **Hvorfor det er et problem:**
   De første 30 sekunder i en træningsapp afgør, om brugeren kommer i gang i træningscentret. En nedtonet CTA uden ad-hoc-mulighed skaber unødig friktion, en blindgyde-knap (`"Copy from history"` ved 0 pas) skuffer, og bortgemte skabeloner forringer programskift ved næste mesocyklus.
5. **Den anbefalede forbedring:**
   Giv førstegangs-Today et klart to-spors startkort (`"Choose a program"` som `IronLogPrimaryButton` + `"Log ad-hoc workout"` som `IronLogSecondaryButton`), skjul/deaktivér `"Copy from history"` når `hasWorkoutHistory == false`, gør starter-skabeloner permanent tilgængelige via `"+ New program"`-flowet på `Programs`-fanen, og ensret fanenavnet til `"Programs"`.
6. **Konkret løsningsforslag:**
   - **`EmptyStateCompact`:** Tilføj parameteren `primaryAction: Boolean = false` (så helskærms-onboarding som Today, Programs og Progress bruger `IronLogPrimaryButton`, mens små inline filter-resets forbliver `IronLogSecondaryButton`) samt valgfri `secondaryActionLabel`.
   - **Today uden program:** Vis `"Ready to train?"` med primær knap `"Pick or build a program"` og sekundær knap `"Add exercise for today"` (åbner `QuickExercisePickerSheet` direkte).
   - **`TrainingProgramListScreen`:** Når `programs.isNotEmpty()`, lad `"+ New"`-knappen i topbaren åbne et letvægts bottom sheet `"New program"` med valg mellem `"Blank custom program"` og de 3 `"Quick-start templates"` (*Upper/Lower*, *PPL*, *Full Body*), og ret `BottomNavDestination.PROGRAM.label` til `"Programs"`.
7. **Forventet effekt på brugeroplevelsen:**
   Hurtig, intuitiv opstart både for planlagte program-løftere og spontane gym-brugere, samt nem adgang til skabeloner i hele appens levetid.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   `hasHistory: Boolean` kan udledes billigt som en `SELECT EXISTS(SELECT 1 FROM workout_sessions LIMIT 1)`-Flow i `WorkoutLogViewModel`.

---

## `R1-13` — Uønsket initialt blå tekstfelt-fokus i `PostWorkoutSurveySheet` og forstyrrende `"Advance week early"`-CTA efter ugens første pas på `PostSessionFlashScreen`

1. **ID på observationen:** `R1-13` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [PostWorkoutSurveySheet.kt:180-191](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/PostWorkoutSurveySheet.kt#L180-L191), [PostWorkoutSurveySheet.kt:276-300](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/PostWorkoutSurveySheet.kt#L276-L300), [PostSessionFlashScreen.kt:487-508](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/PostSessionFlashScreen.kt#L487-L508), [PostSessionFlashScreen.kt:584-588](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/PostSessionFlashScreen.kt#L584-L588)
   - Goldens: [post-session-survey-empty-dark.png](file:///e:/Ironlog/app/src/test/screenshots/post-session-survey-empty-dark.png), [post-session-report-dark.png](file:///e:/Ironlog/app/src/test/screenshots/post-session-report-dark.png), [post-session-report-light.png](file:///e:/Ironlog/app/src/test/screenshots/post-session-report-light.png)
3. **Beskrivelse af det eksisterende problem:**
   1. **Utilsigtet fokusring på `Bodyweight (kg)` (`post-session-survey-empty-dark.png`):** Når brugeren afslutter sit træningspas og `PostWorkoutSurveySheet` glider op, er `Bodyweight (kg)`-tekstfeltet nederst i arket oplyst med en kraftig `2.dp` blå `primary` fokusramme og aktiv tekstmarkør — på trods af at koden i `PostWorkoutSurveySheet.kt:180-191` netop har et `LaunchedEffect(Unit) { focusManager.clearFocus(force = true) }` i et forsøg på at undgå dette! Fordi `ModalBottomSheet` opretter sit eget nye fokus-scope i dialogvinduet *efter* første frame, giver Androids default focus-traversal automatisk fokus til det første `OutlinedTextField` i arket.
   2. **For tidlig og visuelt tung `"Advance week early"`-knap (`post-session-report-dark.png`, `-light.png`):** På `PostSessionFlashScreen` vises et særskilt kort `"Block: Accumulation · Wk 3 — Session 1 of 5 this week"` med en fuldbredde `IronLogSecondaryButton("Advance week early")` allerede efter **1 af 5** pas i ugen! Knappen konkurrerer visuelt med rapportens egentlige indhold og frister til utilsigtet fremrykning af hele periodiseringsugen efter mandagens træning.
4. **Hvorfor det er et problem:**
   Den lysende blå fokusramme på det valgfrie kropsvægtfelt stjæler opmærksomheden fra arkets primære spørgsmål øverst (*Session Effort*, *Pump*, *Recovery*) og risikerer at trigge soft-keyboardet på fysiske enheder. Og `"Advance week early"` efter pas 1 ud af 5 skaber kognitiv støj midt i sejrsøjeblikket efter endt træning.
5. **Den anbefalede forbedring:**
   Forhindr initialt auto-fokus i `PostWorkoutSurveySheet` ved at placere `.focusProperties { canFocus = ... }` (eller en ikke-visuel initial focus-sink container på arkets rod før brugerinteraktion), og nedton `"Advance week early"` til en diskret teksthandling når færre end halvdelen af ugens pas er gennemført (mens den først fremhæves som sekundær knap på ugens *sidste* eller *næstsidste* planlagte pas).
6. **Konkret løsningsforslag:**
   - **`PostWorkoutSurveySheet`:** Sæt `Modifier.focusable()` på arkets header/rod-`Column` og kald `rootFocusRequester.requestFocus()` efter `withFrameNanos { }` (eller lås `canFocus = hasUserTapped` via `pointerInput` på tekstfelterne), så ingen `OutlinedTextField` lyser blåt ved åbning.
   - **`PostSessionFlashScreen`:** Vis en kompakt 5-segments uge-fremdriftsbjælke i periodiseringskortet (`Session 1 of 5 · ●○○○○`). Vis kun en fuld knap når `completedInWeek >= plannedInWeek - 1` (eller efter ugens sidste pas som `"Complete week & advance to Wk 4"`), og gem ellers tidlig ugefremrykning som et stille tekstlink `"End week early…"` med bekræftelsesdialog.
7. **Forventet effekt på brugeroplevelsen:**
   Et roligt, fokuseret post-workout check-in fra top til bund og en langt mere intelligent uge-progression uden fejltryk.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   Verificér med `post-session-survey-empty-dark.png` at den blå `2.dp` fokusramme omkring `Bodyweight (kg)` forsvinder ved initial rendering.

---

## `R1-14` — Aktiv hviletimer-notifikation mangler klik-handling (`contentIntent`) og `POST_NOTIFICATIONS` anmodes uden kontekst eller recovery-sti i `Settings`

1. **ID på observationen:** `R1-14` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [WorkoutTimerService.kt:445-465](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/services/WorkoutTimerService.kt#L445-L465), [IronLogScaffold.kt:230-248](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L230-L248), [SettingsScreen.kt:122-175](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/settings/SettingsScreen.kt#L122-L175)
   - Goldens: [settings-dark.png](file:///e:/Ironlog/app/src/test/screenshots/settings-dark.png), [settings-light.png](file:///e:/Ironlog/app/src/test/screenshots/settings-light.png)
3. **Beskrivelse af det eksisterende problem:**
   1. **Dødt tap på notifikationen under aktiv hvile (`WorkoutTimerService.kt:457-460`):** I `buildNotification(...)` sættes `builder.setContentIntent(pendingIntents.openSet)` **udelukkende inde i `if (!isResting)`-blokken** (altså kun i de 3 sekunder *efter* hviletimeren er udløbet!). I alle de 90–180 sekunder hvor hviletimeren tæller ned (`isResting == true`) og brugeren er skiftet over i Spotify, beskeder eller låseskærmen, har notifikationen **intet `contentIntent`** — når brugeren trykker på selve IronLog-notifikationen for at vende tilbage til træningspasset, sker der absolut ingenting! Desuden viser notifikationen under nedtælling kun den generiske tekst `"Rest"` uden information om, hvilket sæt/vægt der venter bagefter.
   2. **Kontekstløs `POST_NOTIFICATIONS`-prompt uden recovery (`IronLogScaffold.kt:230-248`, `SettingsScreen.kt:122-175`):** På Android 13+ affyres systemets rå tilladelsesdialog pludseligt midt i træningen i samme sekund brugeren vinger sit allerførste sæt af (`timerState.first { it.isRunning }`), og `askedNotificationPermission = true` gemmes permanent. Afviser brugeren dialogen i kampens hede, vises hviletimeren aldrig i statusbaren eller på låseskærmen — og under `Settings -> REST TIMER` (`settings-dark.png`) kan brugeren frit slå `Default rest time`, `Beep`, `Duck music` og `Vibrate` til uden nogen advarsel eller knap til at genaktivere notifikationer i systemindstillingerne!
4. **Hvorfor det er et problem:**
   At et tryk på en aktiv foreground-timer-notifikation ikke åbner appen bryder en grundlæggende Android-platformkonvention og frustrerer brugeren mellem hvert eneste sæt. Og en permanent tavs hviletimer efter ét afvist system-popup får appens timer til at fremstå upålidelig i baggrunden.
5. **Den anbefalede forbedring:**
   Sæt altid `builder.setContentIntent(pendingIntents.openSet)` på notifikationen (både når `isResting == true` og `false`), vis næste sæts kontekst direkte i nedtællingsnotifikationen, og tilføj en tydelig status-/genaktiveringsrække under `Settings -> REST TIMER`, når notifikationstilladelsen mangler på Android 13+.
6. **Konkret løsningsforslag:**
   - **`WorkoutTimerService.kt:445-465`:** Flyt `builder.setContentIntent(pendingIntents.openSet)` ud før `if (isResting)`-forgreningen, så et tap på notifikationen *altid* bringer brugeren direkte tilbage til det aktive træningspas. Udskift underteksten `"Rest"` under nedtælling med `"Next: <Exercise> · Set <N> (<kg> × <reps>)"` når næste-sæt-kontekst foreligger.
   - **`SettingsScreen` (`REST TIMER`-kortet):** Tjek `NotificationManagerCompat.from(context).areNotificationsEnabled()` ved `ON_RESUME`. Hvis `false`, vis et kompakt `WARNING`-banner øverst i `REST TIMER`-kortet: `"Background timer notifications are off"` med knappen `"Enable"` (åbner `Settings.ACTION_APP_NOTIFICATION_SETTINGS` for appens pakke).
7. **Forventet effekt på brugeroplevelsen:**
   1-tap retur fra Spotify/låseskærm til træningsloggen under hele hvilepausen og en transparent, selvhelende tilladelsesoplevelse.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   Tilføj en Robolectric unit-test for `WorkoutTimerService`, der verificerer `notification.contentIntent != null` i både `isResting = true` og `isResting = false`.

---

## `R1-15` — To uens `PR`-stjernebadges, uens udstyrs/brand-formatering mellem Today og Exercise Library, afskårne filterchips og skjult præstations-/favoritstatus i `ExerciseLibrary`

1. **ID på observationen:** `R1-15` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [ExerciseGridCard.kt:773-782](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/ExerciseGridCard.kt#L773-L782), [ExerciseGridCard.kt:851-906](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/ExerciseGridCard.kt#L851-L906) vs. [ProgressScreenComponents.kt:163-206](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/ProgressScreenComponents.kt#L163-L206), [ExerciseLibraryList.kt:175-230](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/ExerciseLibraryList.kt#L175-L230), [ExerciseLibraryScreen.kt:235-295](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/ExerciseLibraryScreen.kt#L235-L295)
   - Goldens: [progress-screen-dark.png](file:///e:/Ironlog/app/src/test/screenshots/progress-screen-dark.png), [exercise-library-dark.png](file:///e:/Ironlog/app/src/test/screenshots/exercise-library-dark.png), [exercise-library-light.png](file:///e:/Ironlog/app/src/test/screenshots/exercise-library-light.png), [picker-dark.png](file:///e:/Ironlog/app/src/test/screenshots/picker-dark.png)
3. **Beskrivelse af det eksisterende problem:**
   1. **To forskellige `PR`-badges:** På Today tegner `ExercisePrBadge` (`ExerciseGridCard.kt:851`) et `24.dp` **9-takket** badge (`DoneWavePolygon`), mens `RecordBadge` på Progress (`ProgressScreenComponents.kt:163`, `progress-screen-dark.png`) bygger sin egen lokale `28.dp` **12-takkede** `PrBurstShape`!
   2. **Uens udstyrs- og brand-etiketter på samme øvelse:** På Today (`ExerciseGridCard.kt:776-781`) udelades udstyrstypen, når en øvelse har et brand (en Technogym-maskine viser kun `"Technogym"`), mens `ExerciseLibraryList.kt:175-180`, `KeyLiftPickerSheet` og `BrandPickerBottomSheet` viser `"Machine · Technogym"`.
   3. **Hårdt afskårne filterchips i højre skærmkant (`exercise-library-dark.png`, `picker-dark.png`):** Den horisontale filterrække (`All equipment`, `All muscles`, `☆ Favorite` / `Recent`) klippes brat ved højre kant (i `exercise-library-dark.png` står der `"☆ Favor"` uden højre kantfade, så det ligner et layout-cut snarere end en scrollbar chip-strip).
   4. **Informationsfattige øvelsesrækker i `ExerciseLibrary` (`exercise-library-dark.png`):** Mens `BrandPickerBottomSheet` (`brand-picker-dark.png`) viser både favorit-stjerne og `"135 kg e1RM"` på sine rækker, viser selve hovedfanen `Exercises` kun navn + `"Barbell · Chest"` og en `⋮`-knap — uden synlig favorit-stjerne på kortet (og favorit-toggle kræver 2 klik inde i `⋮`-menuen!) og uden `e1RM` / sidst loggede vægt.
4. **Hvorfor det er et problem:**
   Øvelsesbiblioteket er en af appens 4 primære bundfaner, men giver brugeren mindre træningsrelevant overblik end sekundære picker-sheets, gør favorit-håndtering unødigt besværlig, og bryder den visuelle konsistens på tværs af PR-ikoner og udstyrsnavne.
5. **Den anbefalede forbedring:**
   Saml `PrBadge` i én fælles komponent i `ui/components/`, brug `equipmentBrandText(equipment, brand)` konsekvent på alle flader (inkl. Today), tilføj horisontal scroll-fade på filterchips, og berig rækkerne i `ExerciseLibrary` med synlig favorit-indikator og bedste `e1RM` (når logget).
6. **Konkret løsningsforslag:**
   - **Fælles `IronLogPrBadge(size = 24.dp | 28.dp)`:** Placer i `ui/components/` med én signaturform (12-takket blød `PrBurstShape` i `tertiaryContainer` med `onTertiaryContainer` `"PR"` i `labelSmall w700`), så `DoneWavePolygon` (9-takket) er reserveret eksklusivt til afsluttede sæt-flueben (`SetStatusShape`), mens `PrBurstShape` betyder *Personal Record* overalt i appen.
   - **Rækkeberigelse i `ExerciseLibraryList`:** Vis `"Barbell · Chest · 112 kg e1RM"` (når `e1Rm != null`) på underlinjen, og vis et direkte klikbart/synligt favorit-stjerneikon ved siden af `⋮` for favoritter.
   - **Filterchips:** Påfør `scrollAwareFadeEdgesHorizontal(color = background)` på `LazyRow`-filterbaren i både `ExerciseLibraryScreen` og `QuickExercisePickerSheet`.
7. **Forventet effekt på brugeroplevelsen:**
   Tydelig visuel adskillelse mellem "færdigt sæt" og "ny PR", hurtigere øvelsesscanning i biblioteket og et mere poleret filter-UI.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   `e1RmByExerciseId` indlæses allerede til `BrandPickerBottomSheet` i samme skærmtræ og kan genbruges direkte på hovedlisten i `ExerciseLibraryScreen`.

---

## `R1-16` — Visuel og sproglig friktion i `AI Coach Studio` & `BackupScreen`: tredobbelt duplikeret tekst, omvendt CTA-hierarki, knækket periodevælger og 3 umotiverede ikon-cirkelfarver

1. **ID på observationen:** `R1-16` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [AiExportScreen.kt:340-498](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportScreen.kt#L340-L498), [BackupScreen.kt:250-355](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/backup/BackupScreen.kt#L250-L355)
   - Goldens: [ai-coach-studio-export-dark.png](file:///e:/Ironlog/app/src/test/screenshots/ai-coach-studio-export-dark.png), [ai-coach-studio-export-large-font-dark.png](file:///e:/Ironlog/app/src/test/screenshots/ai-coach-studio-export-large-font-dark.png), [ai-coach-studio-import-empty-light.png](file:///e:/Ironlog/app/src/test/screenshots/ai-coach-studio-import-empty-light.png), [ai-coach-studio-import-diff-dark.png](file:///e:/Ironlog/app/src/test/screenshots/ai-coach-studio-import-diff-dark.png), [shell-ai-export-2x-light.png](file:///e:/Ironlog/app/src/test/screenshots/shell-ai-export-2x-light.png), [backup-dark.png](file:///e:/Ironlog/app/src/test/screenshots/backup-dark.png), [backup-light.png](file:///e:/Ironlog/app/src/test/screenshots/backup-light.png)
3. **Beskrivelse af det eksisterende problem:**
   1. **Tredobbelt gentagelse og omvendt knap-hierarki på AI Import-fanen (`ai-coach-studio-import-empty-light.png`):** Kortet gentager stort set samme sætning tre gange på 120dp: overskrift `"Paste AI Response"`, undertekst `"Paste the AI's full reply. IronLog finds the JSON block automatically."`, og placeholder `"Paste AI response..."`! Nedenunder er den mest brugbare handling — 1-kliks udklipsholder-knappen `"Paste & Analyze"` — degraderet til en usynlig rammeløs `IronLogTertiaryButton`, mens den store fremtrædende knap til højre (`"Analyze"`) står grå og deaktiveret.
   2. **Blandet Title Case vs. Sentence case i AI Coach (`ai-coach-studio-export-dark.png`, `ai-coach-studio-import-diff-dark.png`):** Resten af IronLog bruger konsekvent Sentence case, men `AiExportScreen` blander Title Case (`"Strength Trend"`, `"Paste AI Response"`, `"Recommended Adjustments"`, `"Apply Selected (3)"`, `"Paste & Analyze"`) med Sentence case (`"Workout log"`, `"Custom range"`, `"Full prompt"`).
   3. **Knækket `Period`-vælger og inkonsistens mod `ProgressScreen` (`ai-coach-studio-export-dark.png`, `shell-ai-export-2x-light.png`):** På `ProgressScreen` er periodevælgeren `4W | 12W | 6M | 1Y | All` på én række (uden `Custom`), mens `AI Coach` viser `4W | 12W | 6M | 1Y` som en 4-delt `SegmentedControl` med en fritstående fuldbredde `"Custom range"`-chip nedenunder (uden `All`) — og ved `2.0×` skrift (`shell-ai-export-2x-light.png`) knækker `"Custom range"` over på to linjer ved siden af en tom højre kolonne.
   4. **3 forskellige ikon-cirkelfarver på `BackupScreen` (`backup-dark.png`, `-light.png`):** De 3 sidestillede kort på `BackupScreen` har hver sit cirkel-badge (`40.dp`), men bruger tre forskellige container-tokens uden semantisk betydning: kort 1 (`Save a copy`) bruger `secondaryContainer`, kort 2 (`Restore from a copy`) bruger `surfaceContainerHigh` (plus Material-ikon!), og kort 3 (`Automatic backup`) bruger `primaryContainer`.
4. **Hvorfor det er et problem:**
   Overflødig tekststøj, inkonsistent casing og tilfældige badge-farver får `AI Coach Studio` og `Backup & Restore` til at føles mindre gennemarbejdede end kerne-træningsfladerne, og den nedtonede `"Paste & analyze"`-knap koster brugeren unødige long-press/paste-trin.
5. **Den anbefalede forbedring:**
   Gør `"Paste from clipboard & analyze"` til den tydelige primære/sekundære handling når tekstfeltet er tomt, skær den gentagne copy ned til én skarp linje i Sentence case, foren periodevælgeren på tværs af `Progress` og `AI Coach`, og brug ensartet badge-styling på `BackupScreen`.
6. **Konkret løsningsforslag:**
   - **AI Import-kort (tom tilstand):** Titel `"AI reply"` (Sentence case), én kort hjælpelinje `"IronLog extracts the JSON patch automatically from the full chat reply."`, placeholder `"Paste reply here…"`, og når `inputText.isBlank()`: vis én tydelig `IronLogPrimaryButton("Paste & analyze", leadingIcon = Lucide.ClipboardPaste, modifier = Modifier.fillMaxWidth())`! Så snart brugeren skriver/redigerer manuelt i feltet (`inputText.isNotBlank()`), skifter knappen til `"Analyze reply"` med en lille `"Clear"`-handling i tekstfeltets hjørne.
   - **Ensartet periodevælger:** Brug samme 5-chips eller segmented række (`4W · 12W · 6M · 1Y · All` + kalender-ikonchip for `Custom`) på både `ProgressScreen` og `AiExportScreen`.
   - **`BackupScreen` badges:** Brug `primaryContainer` + `onPrimaryContainer` + `Lucide`-ikoner (`Lucide.Download` / `Lucide.Upload`, `Lucide.RotateCcw`, `Lucide.FolderSync`) konsekvent på alle tre kort.
7. **Forventet effekt på brugeroplevelsen:**
   1-tap AI-import direkte fra ChatGPT/Gemini uden copy-støj og et stramt, ensartet visuelt sprog gennem hele Settings/AI/Backup-suiten.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   Ingen ændring af `AiReportEngine` eller JSON-patch-parseren; udelukkende UI-tilstand, knaphierarki og tokens i `AiExportScreen.kt` og `BackupScreen.kt`.

---

## `R1-17` — Redesign af Today's Live Workout Cockpit: Interaktive muskel-progress-chips, aktiv øvelses-elevation med 1-tap Notes/Timer og kontekstbevidst `RestTimerBar`

1. **ID på observationen:** `R1-17` · `[AMBITIØST FORBEDRINGS-/REDESIGNFORSLAG]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [IronLogScaffold.kt:744-963](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L744-L963), [WorkoutCalendarComponents.kt:375-432](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarComponents.kt#L375-L432), [ExerciseGridCard.kt:265-485](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/ExerciseGridCard.kt#L265-L485), [ScaffoldBars.kt:94-324](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/ScaffoldBars.kt#L94-L324)
   - Goldens: [workout-session-active-dark.png](file:///e:/Ironlog/app/src/test/screenshots/workout-session-active-dark.png), [workout-session-active-light.png](file:///e:/Ironlog/app/src/test/screenshots/workout-session-active-light.png), [k1-musclebar-dark.png](file:///e:/Ironlog/app/src/test/screenshots/k1-musclebar-dark.png), [shell-rest-bar-running-dark.png](file:///e:/Ironlog/app/src/test/screenshots/shell-rest-bar-running-dark.png)
3. **Beskrivelse af det eksisterende problem:**
   Under et aktivt træningspas (`workout-session-active-dark.png`, `k1-musclebar-dark.png`) har `Today` et stærkt fundament, men tre vigtige cockpit-elementer underpræsterer i forhold til moderne topklasse-træningsapps:
   - **`RotationVolumeBar` (`k1-musclebar-dark.png`)** er reduceret til en flad grå tekstlinje `"Chest 2/8 · Triceps 4/4"`, hvor man hverken visuelt kan se at `Triceps 4/4` har ramt målet, eller trykke på linjen for at åbne Volume Cockpit.
   - **Aktivt `ExerciseGridCard` (`workout-session-active-dark.png`)** adskiller sig kun med en ultra-diskret `1.dp` kant (`primary` med lav alpha), mens hyppige midt-i-sættet-handlinger som **Notes** (når ingen note endnu findes) og **øvelsesspecifik Rest Timer** er gemt væk nede i kortets `⋮`-overflowmenu.
   - **`RestTimerBar` (`shell-rest-bar-running-dark.png`)** viser kun nedtællingen `1:18`, men ikke *hvad brugeren skal løfte om lidt* (næste øvelse, sætnummer og mål-kg × reps — en kontekst som `WorkoutTimerService` faktisk allerede udregner til udløbsnotifikationen!).
4. **Hvorfor det er et problem:**
   Mellem tunge sæt med høj puls skal brugeren med ét blik kunne orientere sig i: *"Hvor i passet er jeg, hvilke muskler er i mål, har jeg en note/hviletid på denne øvelse, og hvilke skiver skal på stangen til næste sæt?"* uden at åbne `⋮`-menuer.
5. **Den anbefalede forbedring:**
   Løft Today under aktiv session til et stramt, taktilt **Live Workout Cockpit** med interaktive mikro-progress-piller for dagens muskler, tydelig visuel fokus-elevation + hurtigknapper på det aktive øvelseskort, og *Next Set*-forhåndsvisning direkte i `RestTimerBar`.
6. **Konkret løsningsforslag:**
   - **1. Interaktiv `RotationVolumeBar`:** Vis dagens aktive muskelgrupper som en horisontal række af kompakte `28.dp` kapselfelter (`ControlShape` / `PillShape`) med en subtil bund-/baggrunds-fyldgrad (`2/8` i dæmpet `primary`, `4/4` i `tertiaryContainer` med lille `tertiary` `✓`). Et tap på rækken navigerer direkte til `VolumeCockpitScreen` filtreret på det aktive program.
   - **2. Fokus-elevation & 1-tap Subheader på det aktive `ExerciseGridCard`:**
     - Giv det aktive øvelseskort en skarp `3.dp` `primary` venstre accent-bjælke (indlejret i kortets venstre kant) samt `surfaceContainer` løft, så øjet øjeblikkeligt låser på den aktuelle øvelse.
     - På det aktive kort vises i kortheaderen/subheaderen to slanke, direkte tilgængelige action-chips ved siden af udstyr/progression: en **Note-chip** (`Lucide.StickyNote` — viser preview på eksisterende fastgjort note eller `"Add note"` med 1 tap) og en **Rest-chip** (`Lucide.Timer` `2:30` — 1 tap åbner `RestTimerPresetDialog` for netop denne øvelse). Inaktive kort forbliver helt kompakte og rene.
   - **3. Kontekstbevidst `RestTimerBar`:**
     - Venstre blok: Monospace/tabular nedtælling (`1:18` i `headlineMedium w700`) + en komprimeret 2. linje (`labelSmall`, `onSurfaceVariant`): `"Next: Set 2 · 80 kg × 8"` (klik på venstre blok scroller `LazyColumn` direkte hen til næste aktive sæt!).
     - Højre blok: Kompakt preset-chip (`2:00 ▾`), `+30s` og `Skip` oven på det skarpe, kant-klippede progress-fyld fra `R1-06`.
7. **Forventet effekt på brugeroplevelsen:**
   Gør selve træningslogningen hurtigere, mere overskuelig under fysisk udmattelse og mærkbart mere eksklusiv i sit udtryk.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   Alle nødvendige data (`rotationMuscleSummaries`, næste ufærdige sæt til `RestTimerBar`, per-exercise rest preset og øvelsesnoter) er allerede tilgængelige i `WorkoutCalendarScreen` / `IronLogScaffold` uden nye DB-forespørgsler.

---

## `R1-18` — Redesign af `Progress / Analytics` til et fuldblods Hypertrophy & Strength Dashboard (2×2 KPI Bento-grid, *Muscle Volume Distribution* og semantisk trend-konsistens)

1. **ID på observationen:** `R1-18` · `[AMBITIØST FORBEDRINGS-/REDESIGNFORSLAG]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [ProgressScreen.kt:260-360](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/ProgressScreen.kt#L260-L360), [ProgressScreenComponents.kt:80-380](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/ProgressScreenComponents.kt#L80-L380), [ExerciseDetailSheet.kt:180-310](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/ExerciseDetailSheet.kt#L180-L310)
   - Goldens: [progress-screen-dark.png](file:///e:/Ironlog/app/src/test/screenshots/progress-screen-dark.png), [progress-screen-light.png](file:///e:/Ironlog/app/src/test/screenshots/progress-screen-light.png), [progress-exercise-detail-dark.png](file:///e:/Ironlog/app/src/test/screenshots/progress-exercise-detail-dark.png), [exercise-detail-interactive-light.png](file:///e:/Ironlog/app/src/test/screenshots/exercise-detail-interactive-light.png), [shell-progress-2x-light.png](file:///e:/Ironlog/app/src/test/screenshots/shell-progress-2x-light.png)
3. **Beskrivelse af det eksisterende problem:**
   `Progress`-fanen (`progress-screen-dark.png`, `-light.png`) er påfaldende tynd for en seriøs styrke- og hypertrofi-app med et avanceret Volume Cockpit i motorrummet:
   - **Inkonsistent trend-farvesprog:** På `KeyLiftsCard` farves positiv fremgang (`"+15 kg"`, `"+12.5 kg"`) og sparklines i neutral blå `TextBlue` / `primary`, men når brugeren klikker på præcis samme løft for at åbne `ExerciseDetailSheet` (`progress-exercise-detail-dark.png`), skifter positiv fremgang (`"+7.5 kg (+6%)"`) til **semantisk grøn (`tertiary`)**!
   - **Sammenklemt 3-kolonne KPI-række i bunden:** `Sessions`, `Hard sets` og `Bodyweight` presses ind i 3 smalle kolonner nederst på skærmen, hvor `"Bodyweight"` klippes eller står trangt allerede ved moderat skriftforstørrelse (`shell-progress-2x-light.png`) og ikke viser nogen trend-pil eller kontekst (fx sæt pr. uge).
   - **Nul muskel- eller konsistens-visualisering på selve Progress-fanen:** Selvom IronLog sporer hårde sæt pr. muskelgruppe og ugentlige mål, kan brugeren slet ikke se sin *faktisk gennemførte* muskelvolumen eller ugentlige træningskonsistens over de valgte `4W / 12W / 6M / 1Y` på Progress-fanen!
4. **Hvorfor det er et problem:**
   Progress-skærmen er dér, brugeren evaluerer, om træningen virker over tid. Uden overblik over træningskonsistens (ugentlig streak/frekvens) og faktisk udført volumen pr. muskelgruppe udnytter Analytics-fanen kun en brøkdel af de rige træningsdata, brugeren logger hver uge.
5. **Den anbefalede forbedring:**
   Opgradér `Progress` til et sammenhængende, datadrevet **Strength & Hypertrophy Dashboard** med konsistent semantisk trend-farvekodning, et luftigt 2×2 KPI Bento-grid med ugentlig konsistens-stribe, samt et nyt **Completed Muscle Volume**-kort.
6. **Konkret løsningsforslag:**
   - **1. Ensartet periodebar (`4W · 12W · 6M · 1Y · All · 📅 Custom`):** Giver adgang til `CustomDateRangeSheet` direkte på Progress (komponenten findes allerede i `ui/screens/analytics/CustomDateRangeSheet.kt`!).
   - **2. `KeyLiftsCard` med semantisk trend og area-sparkline:**
     - Brug `tertiary` (grøn) for positiv delta (`+15 kg · +14%`), `onSurfaceVariant` for flad udvikling (`±0 kg`) og `warning` for tilbagegang — fuldt afstemt med `ExerciseDetailSheet`.
     - Tilføj et subtilt vertikalt gradient-fill (`15% → 0% alpha`) under sparkline-kurven med tydelig slut-prik på seneste målepunkt, så kurvens retning aflæses hurtigere.
   - **3. 2×2 KPI Bento-Grid (erstatter den klemte 3-kolonne række):**
     - **Kort A — Consistency:** Antal pas i perioden (`16 sessions · 4.0/wk`) + en kompakt 12-ugers mini-konsistensstribe (små lodrette aktivitetsblokke pr. uge).
     - **Kort B — Hard Sets & Tonnage:** Samlede hårde sæt (`240 sets · 20/wk`) + gennemsnit pr. pas.
     - **Kort C — Bodyweight (`clickable` → `LogBodyweightSheet`):** Aktuel `7d avg` (`82.4 kg`), periodens delta (`+0.6 kg`) og en lille mini-sparkline direkt på kortet.
     - **Kort D — Period PRs:** Antal slåede All-time / Rep-PRs i perioden med hurtig-scroll/filter til `Best this period`-kortet.
   - **4. Nyt kort — *Volume by Muscle Group* (faktisk logget i perioden):**
     - Viser de 6–8 primære muskelgrupper med horisontale *gennemførte sæt/uge*-bjælker sammenholdt med brugerens ugentlige målbånd (stiplede markører) og en `"Open Volume Cockpit →"`-genvej til planjustering.
7. **Forventet effekt på brugeroplevelsen:**
   Løfter Progress-fanen fra en simpel nøgleløfts-liste til et komplet atletisk analyseværktøj på niveau med markedets stærkeste styrke-apps (MacroFactor Workouts / Hevy / Alpha Progression).
8. **Prioritet:** `P4 – Strategisk`
9. **Eventuelle tekniske overvejelser:**
   Aggregering af gennemførte hårde sæt pr. muskel i datointervallet kan beregnes i `AnalyticsRepository` via samme muskel-mapping, som `AiReportEngine` allerede anvender til AI-eksporten.

---

## `R1-19` — Redesign af `PostSessionFlashScreen` med visuelt delbart Workout Summary Card og klar PR-fejring

1. **ID på observationen:** `R1-19` · `[AMBITIØST FORBEDRINGS-/REDESIGNFORSLAG]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [PostSessionFlashScreen.kt:261-591](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/PostSessionFlashScreen.kt#L261-L591), [PostSessionFlashComponents.kt:74-342](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/PostSessionFlashComponents.kt#L74-L342)
   - Goldens: [post-session-report-dark.png](file:///e:/Ironlog/app/src/test/screenshots/post-session-report-dark.png), [post-session-report-light.png](file:///e:/Ironlog/app/src/test/screenshots/post-session-report-light.png), [post-session-next-dark.png](file:///e:/Ironlog/app/src/test/screenshots/post-session-next-dark.png)
3. **Beskrivelse af det eksisterende problem:**
   Når brugeren lige har færdiggjort et hårdt træningspas og lander på `PostSessionFlashScreen` (`post-session-report-dark.png`, `-light.png`), mødes man nederst af en sekundær knap med et `Share2`-ikon og teksten **`"Export CSV"`** (`PostSessionFlashScreen.kt:584`). Hvis en bruger vil dele sit pas eller sine nye PRs med en træningsmakker, coach eller på sociale medier, eksporteres en rå regnearksfil (eller uformateret tekst) i stedet for et skarpt, visuelt pas-kort! Samtidig står det vigtige `"ALL-TIME PRs"`-kort visuelt meget fladt (kun et lillebitte `11.sp` grønt tag i hjørnet og almindelig rækketekst uden fremhævet delta over tidligere rekord), og `"Done"`-knappen konkurrerer om pladsen med `"Export CSV"` og `"Advance week early"`.
4. **Hvorfor det er et problem:**
   Afslutningen af et træningspas er appens vigtigste følelsesmæssige belønningsøjeblik (*peak-end rule*). At reducere deling til `"Export CSV"` gør det umuligt at dele sit pas visuelt, og nedtonede PR-rækker forpasser muligheden for at give løfteren tydelig feedback på ny personlig rekord.
5. **Den anbefalede forbedring:**
   Adskil visuel pas-deling (`"Share summary"`) fra rå dataeksport (`"Export CSV"` i topbarens `⋮`/overflow eller sekundær handling), render et stilrent IronLog Summary Card til Android Sharesheet via Compose `GraphicsLayer` (`rememberGraphicsLayer().toImageBitmap()`), og giv PR-sektionen et markant mere motiverende visuelt løft.
6. **Konkret løsningsforslag:**
   - **1. Topbar & Bund-CTA-hierarki:**
     - Topbar til højre: Direkte `IconButton(Lucide.Share2, "Share workout")` ved siden af en diskret `Lucide.Download` (`Export CSV`).
     - Fast bund-footer: Én ren, uforstyrret primær knap `IronLogPrimaryButton("Done")` (så afslutningen af passet er et enkelt sikkert tommelfingertryk).
   - **2. Visuelt Share Card (offscreen/preview `GraphicsLayer` → PNG via `FileProvider`):**
     - Et knivskarpt `1080×1350px` (4:5) mørkt industrielt IronLog-kort med: Pasnavn & dato (`Upper A · Accumulation Wk 3`), 3 store tabular KPI-blokke (`58 min · 16 Hard Sets · 12,450 kg`), dagens øvelser med bedste topsæt (`Bench Press — 102.5 kg × 5 ★ PR`) og diskret IronLog-signatur i bunden — plus valgfri toggle `"Include bodyweight / RPE"` i share-preview-arket.
   - **3. Styrket PR-kort på selve skærmen:**
     - Giv `"Personal records"`-kortet en subtil `tertiary` (`1.dp`) accentkant og `IronLogPrBadge` ved hver PR-øvelse samt eksplicit sammenligning mod den hidtidige rekord: `102.5 kg × 5` · `+2.5 kg vs previous best`.
7. **Forventet effekt på brugeroplevelsen:**
   Giver en stærk, tilfredsstillende afslutning på hvert træningspas og gør det let at dele træningsresultater med coach og venner i et skarpt visuelt format.
8. **Prioritet:** `P3 – Lav`
9. **Eventuelle tekniske overvejelser:**
   Compose 1.7+ har indbygget `rememberGraphicsLayer()` + `layer.toImageBitmap()`, og projektet har allerede `FileProvider` sat op i `AndroidManifest.xml:36-45` til deling af eksporterede filer uden ekstra permissions.

---

## `R1-20` — Læsbarhedsrisiko under translucent `BottomNavBar` (`alpha = 0.85f`) uden hardware-blur på Android 9–11 samt tætliggende destruktiv `"Remove set"` tap-zone i `UnifiedSetRow`

1. **ID på observationen:** `R1-20` · `[SANDSYNLIG RISIKO]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [IronLogScaffold.kt:406-408](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L406-L408), [IronLogScaffold.kt:1008-1039](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L1008-L1039), [AndroidManifest.xml:15](file:///e:/Ironlog/app/src/main/AndroidManifest.xml#L15) (`minSdk = 28` i `app/build.gradle.kts`), [WorkoutSetRowComponents.kt:244-320](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSetRowComponents.kt#L244-L320)
   - Goldens: [shell-progress-2x-light.png](file:///e:/Ironlog/app/src/test/screenshots/shell-progress-2x-light.png), [workout-session-active-dark.png](file:///e:/Ironlog/app/src/test/screenshots/workout-session-active-dark.png)
3. **Beskrivelse af det eksisterende problem:**
   1. **Gennemskinnende tekst under `BottomNavBar` (`shell-progress-2x-light.png`):** På fanerne `Program`, `Exercises` og `Progress` sættes `navPadding` med `bottom = 0.dp` (`IronLogScaffold.kt:406-408`), så skærmindholdet scroller direkte ind under `BottomNavBar`, som tegnes med `BottomNavHazeOverlayAlpha = 0.85f` + `Haze`. På Android 9, 10 og 11 (API 28–30 — appen understøtter `minSdk = 28`, hvor Androids `RenderEffect` realtime blur ikke findes!) samt i low-power/reduceret-transparens-tilstand falder `Haze` tilbage til en ren `85%` semitransparent flade uden sløring. Som det ses direkte i `shell-progress-2x-light.png`, skinner mørk korttekst og tal tydeligt og forstyrrende igennem lige under bundfanernes ikoner og labels (`Today / Program / Exercises / Progress`).
   2. **Skjult destruktiv tap-zone klos op ad `KG`-swipe-cellen (`WorkoutSetRowComponents.kt:275-315`):** I `UnifiedSetRow` er sætnummer-cellen helt til venstre (`"1"`, `"2"`, `"3"`) gjort direkte klikbar til `"Remove set N"` (åbner en slet-popup ved et enkelt tap — uden long-press og uden visuel knap-affordance) umiddelbart til venstre for `SwipeAdjustCell(KG)`, hvor brugeren med svedige fingre tapper eller trækker vandret mod venstre for at sænke vægten!
4. **Hvorfor det er et problem:**
   Usløret tekst-gennemskin under fanelabels på API 28–30 skaber visuel uro og sænker tekstkontrasten på bundnavigationen, og en enkelt-taps slet-trigger lige til venstre for et vandret venstre-swipe på `KG` giver høj risiko for fejltryk midt under et træningspas.
5. **Den anbefalede forbedring:**
   Hæv `BottomNavBar`-baggrundens opacitet til `0.96f–1.0f` på API < 31 (hvor ægte `RenderEffect`-blur ikke er tilgængelig), og flyt sletning af et enkelt sæt væk fra enkelt-tap på sætnummeret (brug long-press på sætrækken eller swipe-to-delete med `Undo`-snackbar).
6. **Konkret løsningsforslag:**
   - **API-adaptiv `BottomNavBar`-opacitet (`IronLogScaffold.kt:1008-1039`):** Brug `val overlayAlpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.88f else 0.98f` kombineret med en `1.dp` `outlineVariant.copy(alpha = 0.5f)` top-hårlinje, så bundbaren aldrig viser læsbar dobbelttekst igennem sig på API 28–30.
   - **Sikker sæt-sletning i `UnifiedSetRow`:** Gør sætnummer-cellen (`1, 2, 3`) til en passiv indikator (eller sæt-type-badge som *Warmup `W` / Working `1` / Drop `D`*), og lad sletning af et sæt ske via long-press på rækken (eller horisontal række-action i kortets redigeringstilstand) med øjeblikkelig `IronLogSnackbar("Set 2 removed · Undo")`.
7. **Forventet effekt på brugeroplevelsen:**
   Ren, ulækker-fri bundnavigation på alle understøttede Android-versioner og markant færre utilsigtede slet-popups under vægtjustering.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   Bevar `Role.Button` / `customActions` i Compose Semantics (`SemanticsActions.CustomActions = listOf(CustomAccessibilityAction("Remove set") { ... })`), så TalkBack- og switch-access-brugere fortsat kan slette et sæt tilgængeligt uden fejltryk for touch-brugere.

---

## Dækningsoversigt (Inspicerede Skærmområder, Kildekode & 81 Roborazzi PNG-Goldens)

Samtlige 9 funktionelle skærmområder fra projektkortlægningen er gennemgået i både Kotlin/Compose-kildekode (`ui/theme/`, `ui/components/`, `nav/`, `services/`, `ui/screens/**` samt `AndroidManifest.xml`, `gradle/design-rules.gradle.kts` og screenshot-tests i `app/src/test/`) og ved direkte visuel inspektion af **81 repræsentative Roborazzi-golden PNG-skærmbilleder** i mørkt tema, lyst tema og `1.3×`/`2.0×` skriftstørrelse:

| # | Skærmområde | Kildekode-pakker verificeret | Visuelt inspicerede PNG-goldens (`app/src/test/screenshots/`) |
|---|---|---|---:|
| **1** | **Designsystem, Tokens & Skal/Navigation** | `ui/theme/`, `ui/components/`, `nav/` | **17 PNGs:** `tokens-dark`, `tokens-light`, `components-dark`, `components-light`, `numpad-dark`, `numpad-warning-light`, `nav-bottom-dark`, `nav-bottom-light`, `nav-topbar-light`, `set-status-dark`, `undo-snackbar-dark`, `undo-snackbar-light`, `shell-rest-bar-running-dark`, `shell-rest-bar-done-light`, `shell-today-2x-dark`, `shell-progress-2x-light`, `shell-ai-export-2x-light` |
| **2** | **Today / Kalender, Aktiv Session, Numpad & Ark** | `ui/screens/training/log/`, `services/` | **17 PNGs:** `workout-calendar-no-program-dark`, `workout-calendar-no-program-light`, `date-strip-markers-dark`, `date-strip-markers-light`, `k1-musclebar-dark`, `k1-resttimer-light`, `workout-session-active-dark`, `workout-session-active-light`, `log-card-delete-menu-dark`, `log-completed-readonly-light`, `log-editing-topbar-menu-dark`, `log-notes-history-light`, `log-today-empty-dark`, `log-rest-timer-presets-dark`, `picker-dark`, `picker-light`, `copy-history-dark` |
| **3** | **Post-Session Survey & Flash Rapport** | `ui/screens/training/log/PostSession*`, `PostWorkoutSurveySheet.kt` | **6 PNGs:** `post-session-finish-confirm-dark`, `post-session-finish-confirm-light`, `post-session-survey-empty-dark`, `post-session-report-dark`, `post-session-report-light`, `post-session-next-dark` |
| **4** | **Programliste & Program Builder** | `ui/screens/training/program/create/` | **11 PNGs:** `program-list-empty-dark`, `program-list-empty-light`, `program-list-populated-dark`, `skeleton-program-list-dark`, `program-builder-dark`, `program-builder-light`, `program-builder-edit-sheet-dark`, `program-builder-edit-sheet-light`, `redesign-periodization-sheet-dark`, `redesign-progression-sheet-light`, `progression-pair-360-dark` |
| **5** | **Volume Cockpit & Muskelmål** | `ui/screens/training/volume/` | **6 PNGs:** `volume-cockpit-dark`, `volume-cockpit-light`, `volume-supplier-set-editor-dark`, `volume-target-calculation-light`, `cycle-strip-13-dark`, `configure-volume-footer-dark` |
| **6** | **Øvelsesbibliotek, Brand-picker & Editor** | `ui/screens/training/exercises/library/` | **5 PNGs:** `exercise-library-dark`, `exercise-library-light`, `brand-picker-dark`, `create-exercise-light`, `edit-exercise-dark` |
| **7** | **Progress / Analytics & Detalje-ark** | `ui/screens/analytics/` (`Progress*`, `ExerciseDetail*`, `LogBodyweight*`, `KeyLift*`, `CustomDateRange*`) | **9 PNGs:** `progress-screen-dark`, `progress-screen-light`, `progress-screen-empty-dark`, `progress-exercise-detail-dark`, `exercise-detail-interactive-light`, `progress-bodyweight-sheet-dark`, `progress-bodyweight-sheet-light`, `progress-keylift-picker-dark`, `custom-date-range-light` |
| **8** | **AI Coach Studio & Full Prompt** | `ui/screens/analytics/AiExport*`, `FullPromptSheet.kt` | **8 PNGs:** `ai-coach-studio-export-dark`, `ai-coach-studio-export-light`, `ai-coach-studio-export-large-font-dark`, `ai-coach-studio-import-empty-light`, `ai-coach-studio-import-diff-dark`, `ai-coach-studio-picker-dark`, `ai-coach-studio-privacy-gate-light`, `full-prompt-dark` |
| **9** | **Settings & Backup/Restore** | `ui/screens/settings/`, `ui/screens/backup/` | **5 PNGs:** `settings-dark`, `settings-light`, `backup-dark`, `backup-light`, `restore-dialog-dark` |