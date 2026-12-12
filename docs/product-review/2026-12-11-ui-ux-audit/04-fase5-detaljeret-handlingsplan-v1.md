# FASE 5 – Detaljeret Handlingsplan (`v1` — Før uafhængigt Hold 2-review)

**Dato:** 2026-12-11  
**Kodebase-reference:** `main` @ `6855ab1c` (`com.example.ironlog` / namespace `com.example.mymenuapp`, Room v45, 355 Roborazzi-goldens)  
**Omfang:** Komplet, udviklerklar implementeringsspecifikation for **`AP-01` – `AP-36`** (dækkende 100 % af de 99 Hold 1-observationer). Hver opgave dokumenterer samtlige 12 krævede felter.

---

## P0 – Kritiske forbedringer (`AP-01` – `AP-04`)

### `AP-01` — Fix ciffer-trunkering (`"82.4" → "8 kg"`), fokus, tilgængelighed og hold-to-repeat i `LogBodyweightSheet`
- **1. Unikt opgave-ID:** `AP-01` *(Kilder: `R1-01`, `R2-01`, `R3-05`, `R4-01`, `R5-20`)*
- **2. Prioritet:** `P0 – Kritisk`
- **3. Berørt skærmbillede eller funktion:** `LogBodyweightSheet` (`Progress` → `Bodyweight +` / `×BW` unlock). Goldens: `progress-bodyweight-sheet-dark.png`, `progress-bodyweight-sheet-light.png`.
- **4. Eksisterende problem:** `CenteredBodyweightInput` påfører `.width(IntrinsicSize.Min).widthIn(min = 24.dp)` på en `singleLine = true` `BasicTextField` i `headlineMedium` (`22–28.sp`), hvilket låser tekstfeltets bredde til `24.dp` og klipper `"82.4"` visuelt til `"8 kg"`. Desuden mangler `ImeAction.Done` og `clearFocus()` ved klik på `±1.0`/`±0.1`-stepperne, stepperne mangler hold-to-repeat, headeren bruger jura-ikonet `Lucide.Scale`, og TalkBack mangler felt-/enhedssemantik.
- **5. Anbefalet ændring:** Fjern `IntrinsicSize.Min` på `BasicTextField`, mål tekstbredden deterministisk via skjult reference-`Text` i `decorationBox` (plads til `"300.00 kg"`), kobl `ImeAction.Done` + fokusrydning og `RepeatablePressBox` på stepperne, udskift ikonet til `Lucide.Gauge`, og sæt eksplicit skærmlæsersemantik.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Struktur & Visuelt hierarki:** Inde i `Surface(widthIn(min = 196.dp), heightIn(min = 60.dp), shape = InputShape, border = 1.dp ControlOutline / 2.dp primary ved fokus)` ligger en centreret `BasicTextField` med `decorationBox`, hvor en transparent måle-`Text(textInput.ifEmpty { "00.0" }, style = headlineMedium)` styrer den nøjagtige tekstbredde (`widthIn(min = 64.dp, max = 160.dp)`), efterfulgt af `6.dp` luft og `"kg"` i `titleMedium` (`onSurfaceVariant`).
  - **Interaktion & Tilstande:** Tap på boksen åbner decimal-IME med markøren sidst (eller markerer eksisterende tal) og `ImeAction.Done` lukker IME. Tap eller hold på `−1.0`, `−0.1`, `+0.1`, `+1.0` (`RepeatablePressBox`) rydder straks IME-fokus og tæller flydende med `TouchRole.TICK` / `TICK_REPEAT`. Ved ugyldigt spænd (`< 20` eller `> 300 kg`) vises inline hjælpelinje og `Save` deaktiveres.
  - **Enhedsskalering:** Ved `1.3×` og `2.0×` ombrydes de 4 stepper-piller i 2×2 `FlowRow` hvis bredden `< 340.dp`, og værdiboksen vokser frit i bredde og højde (`heightIn(min = 60.dp)`).
- **7. Ønsket slutresultat:** Brugeren ser altid hele det indtastede tal inkl. decimaler (`"82.4 kg"`, `"105.25 kg"`) i både mørkt, lyst og `2.0×` tema, og kropsvægt kan justeres lynhurtigt med både tastatur og hold-steppere.
- **8. Relevante Kotlin-filer & Composables:** `ui/screens/analytics/LogBodyweightSheet.kt:158-175, 315-355, 504-551` (`LogBodyweightSheet`, `CenteredBodyweightInput`).
- **9. Navigation / State management:** Ingen ruteændring; lokal `FocusManager`/`SoftwareKeyboardController` koordineres mellem `CenteredBodyweightInput` og stepper-rækken.
- **10. Tekniske afhængigheder:** Genbruger `RepeatablePressBox` i `ui/components/IndustrialStepper.kt:246` (gøres `internal`).
- **11. Risiko og kompleksitet:** Lav kompleksitet. Risiko: pas på ikke at miste cursor-position ved hurtige tastetryk (`TextFieldValue`-state bevares).
- **12. Acceptkriterier:**
  - `progress-bodyweight-sheet-dark.png` og `-light.png` viser tydeligt `"82.4 kg"` uden afskæring.
  - Compose UI-test asserter `unclippedBoundsInRoot.width >= 64.dp` på tekstfeltet ved `"82.4"` og `"124.85"`, samt `contentDescription == "Bodyweight in kilograms"`.
  - Tryk på `+0.1` rydder aktivt tekstfokus og opdaterer synlig tekst til `"82.5"`.

---

### `AP-02` — Pålidelig `WorkoutTimerService`, låseskærms-kontekst, lydløs v2-kanal, 3-minutters `"Rest over"` & `singleTop` sæt-routing
- **1. Unikt opgave-ID:** `AP-02` *(Kilder: `R1-14`, `R2-02`, `R3-01`, `R3-18`, `R4-12`, `R5-03`)*
- **2. Prioritet:** `P0 – Kritisk`
- **3. Berørt skærmbillede eller funktion:** Baggrunds- og låseskærmshviletimer (`WorkoutTimerService`, `WorkoutTimerActionReceiver`, `MainActivity`). Goldens: `shell-rest-bar-running-dark.png`, `shell-rest-bar-done-light.png`.
- **4. Eksisterende problem:** (1) `setContentIntent` sættes kun når `!isResting` (`WorkoutTimerService.kt:457`), så tryk på notifikationen under hvile gør intet; (2) `nextSet` filtreres aktivt væk under hvilen (`linje 433`); (3) `"Rest over"` fjernes fra låseskærmen efter blot `3_000L` (`FINISH_LINGER_MS`); (4) `DONE_CHANNEL_ID` (`IMPORTANCE_HIGH`) mangler `.setSound(null, null)` og `.enableVibration(false)`, så Android afspiller telefonens beskedlyd selv når bip/vibration er slået fra i Settings; (5) 1 Hz `notify()`-kald spammer Binder IPC; (6) manglende `launchMode="singleTop"` opretter en ny `MainActivity` ved `"Open set"` og åbner ikke `Today` hvis brugeren stod på en anden fane; (7) forældede `android.R.drawable.*`-ikoner.
- **5. Anbefalet ændring:** Gør notifikationen klikbar i alle tilstande via `singleTop` + `onNewIntent`-routing direkte til aktivt pas/sæt på `Today`, vis næste sæts mål under hele hvilen, roter til en lyd-/vibrationsfri `workout_timer_done_v2`-kanal, lad `"Rest over"` blive stående som overtids-notifikation i op til 180 s (ryddes ved app-fokus/næste sæt), fjern 1 Hz IPC-opdateringer, og brug egne 24dp vektor-drawables.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Under aktiv hvile (`isResting == true`, `CHANNEL_ID`):**
    - Titel: `"Resting · <Øvelse>"` (fallback `"Resting · IronLog"`).
    - Tekst: `"Up next: Set <N> · <kg> kg × <reps> @ <RPE>"` (inkl. top-set/back-off-etiket).
    - `ChronometerCountDown = true` med `when = restEndsAtWallClockMs` (SystemUI tæller selv ned uden 1 Hz `notify()`, opdateres kun ved start og `+30s`).
    - Klik på hele kortet: `pendingIntents.openSet`. Knapper: `[+30s]` og `[Skip rest]` med rene vektor-ikoner (`ic_notif_plus_30.xml`, `ic_notif_skip.xml`).
  - **Ved udløb (`Rest over`, `DONE_CHANNEL_ID_V2` = `"workout_timer_done_v2"`):**
    - Titel: `"Rest over — <Øvelse>"`, tekst: `"Go: Set <N> · <kg> kg × <reps> @ <RPE>"`.
    - `setUsesChronometer(true)` + `setChronometerCountDown(false)` + `setWhen(expiredWallClockMs)` (viser live overtid `0:14` på låseskærmen synkront med in-app `RestTimerDoneBar`!).
    - Efter lyd-ducking (`2.5s`) frigøres foreground-servicen (`stopForeground(STOP_FOREGROUND_DETACH)` + `stopSelf()`), mens selve notifikationen (`ID 143`) bliver stående med `setTimeoutAfter(180_000L)` og `setAutoCancel(true)`, og aflyses straks ved `MainActivity.onResume` (på Today), `+30s` eller næste logget sæt.
- **7. Ønsket slutresultat:** Løfteren ser næste sæts vægt på låseskærmen gennem hele hvilen og efter udløb, rammes aldrig af uønskede OS-beskedlyde, og lander med ét tryk direkte på det aktive sæt uden duplikerede Activities.
- **8. Relevante Kotlin-filer, Activities & XML:** `AndroidManifest.xml:26-37`, `MainActivity.kt:50-110`, `services/WorkoutTimerService.kt:65-165, 250-355, 382-500`, `services/FinishedRestNotification.kt`, `nav/IronLogScaffold.kt:465-498`, nye vektorer i `res/drawable/ic_notif_*.xml`.
- **9. Navigation / State management:** `MainActivity` (`android:launchMode="singleTop"`) registrerer `addOnNewIntentListener` og router `EXTRA_FOCUS_ACTIVE_WORKOUT = true` til `Screen.WorkoutUnified` (`popUpTo(findStartDestination)` + dato-scroll til aktivt pas).
- **10. Tekniske afhængigheder:** Ingen nye biblioteker. Slet gammel `"workout_timer_done_channel"` via `NotificationManager.deleteNotificationChannel` ved oprettelse af `"workout_timer_done_v2"`.
- **11. Risiko og kompleksitet:** Mellem kompleksitet. Risiko: På Android 14+ må `specialUse` FGS ikke hænge unødigt efter endt arbejde — `STOP_FOREGROUND_DETACH` + `setTimeoutAfter(180_000L)` løser både OS-krav og synlighed.
- **12. Acceptkriterier:**
  - Unit-tests i `WorkoutTimerServiceNotificationTest` verificerer: (a) `notification.contentIntent != null` når `seconds > 0` OG `seconds == 0`; (b) `nextSet`-tekst indgår i `EXTRA_TEXT` når `seconds > 0`; (c) kanal `"workout_timer_done_v2"` har `sound == null` og `shouldVibrate() == false`; (d) `openSet` intent har `FLAG_ACTIVITY_SINGLE_TOP or FLAG_ACTIVITY_CLEAR_TOP`.
  - Under en 120s hvile uden brugerinput kaldes `NotificationManager.notify` præcis 1 gang ved start og 1 gang ved udløb (0 per-sekund IPC-kald).

---

### `AP-03` — Højde-adaptivt layout i Landscape, Split-Screen og på kompakte skærme (`0dp` viewport-fix)
- **1. Unikt opgave-ID:** `AP-03` *(Kilder: `R3-14`, `R4-02`)*
- **2. Prioritet:** `P0 – Kritisk`
- **3. Berørt skærmbillede eller funktion:** `CustomNumpad` + `NumpadOverlay` på `Today` og `ProgramBuilderScreen`, `IronLogScaffold` i lav vindueshøjde, samt `ExerciseLibraryScreen` top-filterbar. Goldens: `numpad-fit-640-*.png`, `exercise-library-large-font-*.png`.
- **4. Eksisterende problem:** I landscape (`360–412dp` vindueshøjde) og 50/50 Android Split-Screen optager bund-docket `CustomNumpad` (`332–400dp`) + topbar hele skærmen, så `LazyColumn` klemmes til **`0dp`** og den aktive sæt-række forsvinder. Uden numpad optager fastlåst top- + bund-chrome på `Today` og `ExerciseLibraryScreen` (`250–440dp`) næsten hele højden.
- **5. Anbefalet ændring:** Indfør højde-adaptive breakpoints (`windowHeight < 480.dp` og kompakt portræt `< 700.dp`): side-dock `CustomNumpad` som et `304.dp` højre panel i landscape/bred lav højde, reducer tastehøjde fra `56.dp` til `44.dp` ved lav portræthøjde (`< 700.dp`), og gør sekundær filter-/kalender-chrome scroll-koblet.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Side-docket `CustomNumpad` (`windowHeight < 480.dp` og `windowWidth >= 560.dp`):**
    - Skærmen deles i en `Row`: Venstre `Modifier.weight(1f)` viser øvelseskortet og sæt-tabellen i fuld højde (`numpadReserve = 0.dp`) med automatisk centrering af den aktive række; Højre `Modifier.width(304.dp).fillMaxHeight()` viser `NumpadEchoStrip` øverst og 4 tasterækker med fleksibel højde (`weight(1f)`, min `40.dp`, maks `52.dp`) + `navigationBarsPadding()`.
  - **Kompakt portræt / Split-Screen (`windowHeight < 700.dp` og `windowWidth < 560.dp`):**
    - `CustomNumpad` skalerer tastehøjde til `44.dp` og vertikal padding til `8.dp` (`~232.dp` total højde, `+56dp` ekstra sæt-viewport!).
  - **Scroll-koblet sekundær chrome:**
    - I `ExerciseLibraryScreen`: Flyt `ExerciseFilterBar` fra den fastlåste `Scaffold.topBar` ind i `LazyColumn` (eller kollaps ved scroll ned), så hele listen kan bruge skærmhøjden når IME er åbent eller telefonen roteres.
    - På `Today` ved `windowHeight < 480.dp`: Kollaps `DateStrip` og `RotationVolumeBar` automatisk ved scroll i øvelseslisten.
- **7. Ønsket slutresultat:** Sætlogning, programbygning og øvelsessøgning er 100 % brugbare i både landscape, split-screen med fx YouTube-teknikvideo øverst og på `360×640dp` telefoner ved `1.3×`/`2.0×` skrift.
- **8. Relevante Kotlin-filer & Composables:** `ui/components/CustomNumpad.kt:60-145, 300-390`, `ui/screens/training/log/WorkoutCalendarContent.kt:285-380`, `ui/screens/training/log/WorkoutSessionScreen.kt:198-210, 270-278`, `ui/screens/training/program/create/ProgramBuilderScreen.kt:675-735`, `ui/screens/training/exercises/library/ExerciseLibraryScreen.kt:250-340`.
- **9. Navigation / State management:** Tilføj en letvægts `WindowLayoutMode` (`PortraitStandard`, `PortraitCompactHeight`, `LandscapeSideDock`) udledt af `LocalWindowInfo.current.containerSize` / `LocalConfiguration.current`.
- **10. Tekniske afhængigheder:** Kan bygges direkte på eksisterende Compose Foundation eller kombineres med `material3-adaptive` i `AP-34`.
- **11. Risiko og kompleksitet:** Mellem kompleksitet. Risiko: `NumpadFitTest` asserter `873dp` og `640dp` portrætmargener — standard portræt (`height >= 700.dp`) bevarer eksakt `56.dp` taster (`288.dp`), mens `640dp` får endnu bedre margin.
- **12. Acceptkriterier:**
  - Ny Roborazzi- og layout-test på `w873dp-h393dp-land` med åbent `CustomNumpad` verificerer, at den aktive `UnifiedSetRow` er fuldt synlig til venstre (`visibleHeight >= 56.dp`) samtidig med at alle 4 tasterækker i `CustomNumpad` er synlige til højre uden klipning.
  - På `w360dp-h640dp` i `ExerciseLibraryScreen` med åbent søgefelt er mindst 3 øvelsesrækker synlige under filterbaren.

---

### `AP-04` — Light Mode kontrast- og overfladeredning (`1.00:1` steppere, kortrammer, monoton overfladerampe & WCAG AA input-/kalendermarkører)
- **1. Unikt opgave-ID:** `AP-04` *(Kilder: `R1-04`, `R1-09`, `R3-08`, `R4-07`, `R5-01`, `R5-09`)*
- **2. Prioritet:** `P0 – Kritisk`
- **3. Berørt skærmbillede eller funktion:** `Theme.kt` Light Mode overflader & `signalPalette`, `IndustrialStepperButton`, `ExerciseGridCard`, `GroupedCardItem`, `SwipeAdjustCell` og `DateStrip`. Goldens: `volume-cockpit-light.png`, `workout-session-active-light.png`, `exercise-library-light.png`, `date-strip-markers-light.png`, `tokens-light.png`.
- **4. Eksisterende problem:** Målt med `uimeasure.py`:
  1. Standalone `IndustrialStepperButton` har `surfaceBright` (`#FFFFFF`) uden ramme på `#FFFFFF`-kort = **`1.00:1`** (usynlige `48.dp`-knapper i `volume-cockpit-light.png` og `RestTimerBar` Custom-menu).
  2. `ExerciseGridCard` og `GroupedCardItem` mangler `CardDefaultBorder` i Light Mode (`#FFFFFF` mod `#F4F6F9` = **`1.08:1`**), og `GroupedCardItem` har 30 linjers død `0.dp` shadow-clip-kode.
  3. Light Mode `surfaceContainer`-rampen i `Theme.kt:119-124` springer `#FFFFFF` → `#F0F3F7` → `#FFFFFF` → `#E8ECF2` (ikke-monoton).
  4. Åbne `SwipeAdjustCell`-inputfelter bruger `outlineVariant` (`1.36:1` Light / `1.57:1` Dark — under WCAG 1.4.11 `3.0:1`), `DateStrip` `isMissed`-prik bruger `outlineVariant` (`1.26:1` Light / `1.77:1` Dark), og `signalPalette(WARNING)` i Light Mode ignorerer `WarningContainerLight` til fordel for mudret 12 % brun alpha.
- **5. Anbefalet ændring:** Bevar kridhvide kort (`#FFFFFF`) med konsekvent `1.dp CardDefaultBorder` på *alle* kort inkl. `ExerciseGridCard` og `GroupedCardItem`, gør Light Mode `surfaceContainer`-rampen monoton, giv standalone `IndustrialStepperButton` tydelig overflade + `ControlOutline`-kant i Light Mode, opgradér åbne sæt-celler og `DateStrip`-markører til `≥ 3.5:1` kontrast med distinkte former, og brug `WarningContainerLight` i `signalPalette`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Monoton Light Mode overfladerampe (`Theme.kt`):**
    - Hævede kort & sheets (`CardSurface = surfaceContainerLowest`): `#FFFFFF` + `CardDefaultBorder` (`1.dp #D8DDE6`).
    - `background` / `surface`: `#F4F6F9`.
    - `surfaceContainerLow`: `#F7F9FC` · `surfaceContainer`: `#EEF2F6` · `surfaceContainerHigh`: `#E5EAF0` · `surfaceContainerHighest`: `#DCE2EA`.
  - **`IndustrialStepperButton` (`IndustrialStepper.kt`):** Standalone knapper bruger i Light Mode `surfaceContainerHigh` (`#E5EAF0`) med `1.dp` `ControlOutline` (`#6F7787`, kontrast `> 3.7:1` mod både `#FFFFFF` og `#E5EAF0`), mens knapper indlejret i `IndustrialStepperCard` beholder `#FFFFFF` pille mod kortets forsænkede `#E5EAF0`-spor + `1.dp CardHairline`.
  - **`ExerciseGridCard` & `GroupedCardItem`:** `ExerciseGridCard` sætter fallback `border = CardDefaultBorder`; `GroupedCardItem` sletter den døde `shadowShape`-kode og tegner en sammenhængende `1.dp CardHairline` langs gruppens ydre kontur i Light Mode.
  - **`SwipeAdjustCell` & `DateStrip`:** Åbne redigerbare sæt-celler (`!isCompleted && !isReadOnly && !isActive`) bruger `1.dp ControlOutline` (`4.50:1` Light / `4.68:1` Dark; aktiv celle har `2.dp primary`). I `DateStrip` tegnes `isMissed` som en `8×2.dp` vandret streg (`—`) i `outline` (`4.42:1` Light / `5.31:1` Dark), `isPartial` som en tydelig halvt udfyldt `8.dp` cirkel (`◐`), `isUpcoming` som `5.dp` prik, og `Completed` som `14.dp` flueben.
- **7. Ønsket slutresultat:** Knivskarp, sollys-sikker Light Mode og WCAG 1.4.11-kompatible kontroller i begge temaer uden usynlige knapper eller udflydende kort.
- **8. Relevante Kotlin-filer & Specs:** `ui/theme/Theme.kt:86-125, 320-328, 393-400, 478-497`, `DESIGN.md` (front-matter sync til `checkDesignSync`), `ui/components/IndustrialStepper.kt:73-200`, `ui/components/IndustrialSectionCard.kt:28-60`, `ui/components/GroupedCardItem.kt:31-95`, `ui/screens/training/log/ExerciseGridCard.kt:270-290`, `ui/screens/training/log/WorkoutSetRowComponents.kt:595-605, 718-735`, `ui/screens/training/log/DateStrip.kt:270-345`.
- **9. Navigation / State management:** Ingen.
- **10. Tekniske afhængigheder:** `DESIGN.md` front-matter opdateres i samme ændring så `checkDesignSync`-gaten forbliver grøn.
- **11. Risiko og kompleksitet:** Lav–Mellem kompleksitet. Risiko: Hvis `IndustrialSectionCard` læser `surfaceContainer` direkte, skal den i Light Mode pege på `CardContainer` (`#FFFFFF` / `surfaceContainerLowest`), så alle kort forbliver hvide på `#F4F6F9`.
- **12. Acceptkriterier:**
  - `uimeasure.py` bekræfter `≥ 3.0:1` grænsekontrast i både Light og Dark Mode for `IndustrialStepperButton`, åbne `SwipeAdjustCell`-felter og `DateStrip` `isMissed`.
  - `checkDesignSync`, `IndustrialCardContrastTest` og `ThemeTokensTest` er 100 % grønne.

---

## P1 – Højt prioriterede forbedringer (`AP-05` – `AP-21`)

### `AP-05` — Geometrisk kort- og radiesanering (`ProgramBuilderExerciseCard` D-form-fix)
- **1. Unikt opgave-ID:** `AP-05` *(Kilder: `R1-02`, `R5-12`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `ProgramBuilderScreen` øvelseskort (`slotCardShape`), `VolumeCockpitScreen` (`LedgerTile`), `MuscleTargetEditorSheet`, `PostWorkoutSurveySheet` og `SettingsScreen`. Goldens: `program-builder-dark.png`, `program-builder-light.png`.
- **4. Eksisterende problem:** `ProgramBuilderExerciseCard.kt:359-364` har byttet om på X- og Y-aksens hjørner i en vertikal liste (`index == 0` runder `topStart + bottomStart = 20.dp` i venstre side og `topEnd + bottomEnd = 6.dp` i højre side; sidste kort runder højre side!), hvilket skaber skæve D-formede kort. Samtidig overlever forældede radier (`20.dp`, `6.dp`, `14.dp`) ved siden af 5-trins-skalaen (`8, 12, 16, 28, 999 dp`).
- **5. Anbefalet ændring:** Saml vertikal kortgruppering i én funktion `groupedVerticalCardShape(index, count)` i `Theme.kt` (`outer = 16.dp`, `inner = 8.dp` — top-hjørner på første element, bund-hjørner på sidste element), og migrér alle 5 steder + ret `SettingsCard` fra `14.dp` til `CardShape` (`16.dp`).
- **6. Konkrete UI/UX-løsningsforslag:**
  - `count <= 1`: `16.dp` på alle 4 hjørner (`CardShape`).
  - `index == 0`: `topStart = 16.dp, topEnd = 16.dp, bottomStart = 8.dp, bottomEnd = 8.dp`.
  - `0 < index < count - 1`: `8.dp` på alle 4 hjørner (`InputShape`).
  - `index == count - 1`: `topStart = 8.dp, topEnd = 8.dp, bottomStart = 16.dp, bottomEnd = 16.dp`.
- **7. Ønsket slutresultat:** Alle vertikalt grupperede kortstakke i appen flugter symmetrisk med bløde `16.dp` yderender i top/bund og stramme `8.dp` indre led.
- **8. Relevante Kotlin-filer:** `ui/theme/Theme.kt:292-319`, `ui/components/GroupedCardItem.kt:41-46`, `ui/screens/training/program/create/ProgramBuilderExerciseCard.kt:359-364`, `ui/screens/training/volume/LedgerRowView.kt:65-75`, `ui/screens/training/volume/MuscleTargetEditorSheet.kt:432-455`, `ui/screens/training/log/PostWorkoutSurveySheet.kt:374-386`, `ui/screens/settings/SettingsScreen.kt:309`, `gradle/design-rules.gradle.kts`.
- **9. Navigation / State management:** Ingen.
- **10. Tekniske afhængigheder:** Ingen.
- **11. Risiko og kompleksitet:** Lav kompleksitet. Tjek `ShapeTokenUsageTest.kt`.
- **12. Acceptkriterier:**
  - `program-builder-dark.png` viser symmetriske top-afrundede øverste kort og bund-afrundede nederste kort.
  - Ny design-gate / unit-test i `ShapeTokenUsageTest` verificerer `0` forekomster af `RoundedCornerShape(20.dp)`, `RoundedCornerShape(14.dp)` og `RoundedCornerShape(6.dp)` i `ui/`.

---

### `AP-06` — Central Snackbar-arkitektur & eliminering af Dark Mode spøgelsesramme
- **1. Unikt opgave-ID:** `AP-06` *(Kilder: `R1-03`, `R3-13`, `R4-07`, `R5-02`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `IronLogSnackbar`, `IronLogScaffold`, `ProgressScreen`, `ProgramBuilderScreen`, `ExerciseLibraryScreen`, `AiExportExercisePickerSheet`. Golden: `undo-snackbar-dark.png`, `undo-snackbar-light.png`.
- **4. Eksisterende problem:** `IronLogSnackbar.kt:31-33` sætter `.border(border, SetCellShape)` på det `modifier`, der sendes ind i M3's `Snackbar(snackbarData)`, som internt tilføjer `12.dp` ydre padding før sin `Surface` — resultatet er en tom grå ramme `12.dp` ude i luften omkring snackbaren og `28.dp` horisontal indrykning. Desuden tegner `ProgressScreen.kt:168` sin snackbar *bag* `BottomNavBar`, `ExerciseLibraryScreen.kt:245` dobbelt-padder `navigationBars`, og `ProgramBuilderScreen.kt:441` bruger en egen blå snackbar med `3.81:1` knapkontrast.
- **5. Anbefalet ændring:** Byg `IronLogSnackbar` som en eksplicit `Surface` med `border = SnackbarBorder`, `shape = ActionShape` (`12.dp`) og præcis `16.dp` horisontal margin; udskift alle lokale snackbars med `IronLogSnackbarHost`; og placér en central app-snackbar-host i `IronLogScaffold` over bundnavigation/hviletimer/numpad.
- **6. Konkrete UI/UX-løsningsforslag:**
  - `IronLogSnackbar` renderer `Surface(modifier = modifier.fillMaxWidth().padding(horizontal = ScreenPadding, vertical = 8.dp), shape = ActionShape, color = SnackbarContainer, contentColor = SnackbarContent, border = SnackbarBorder, shadowElevation = 4.dp)` med `Row(minHeight = 48.dp)` for beskedtekst (`bodyMedium`, maks 2 linjer) og `TextButton` i `SnackbarAction` (`labelLarge`, min `48×48dp` target).
  - Hovedskærmene emitterer til en fælles `AppSnackbarController` (`showReplacing` så nye Undo-beskeder straks erstatter gamle) monteret i `IronLogScaffold` lige over `WorkoutBottomChrome` / `BottomNavBar` (så Undo overlever faneskift og aldrig dækkes af bundbaren). Modale bottom sheets beholder egen lokal `IronLogSnackbarHost` over arkets footer.
- **7. Ønsket slutresultat:** Ensartet, fejlfri snackbar på `16.dp`-griddet med `≥ 6.4:1` action-kontrast i begge temaer, altid synlig over bundnavigation og hviletimer.
- **8. Relevante Kotlin-filer:** `ui/components/IronLogSnackbar.kt`, `nav/IronLogScaffold.kt:319-432`, `ui/screens/analytics/ProgressScreen.kt:165-175`, `ui/screens/training/program/create/ProgramBuilderScreen.kt:436-450`, `ui/screens/training/exercises/library/ExerciseLibraryScreen.kt:237-249`, `ui/screens/analytics/AiExportExercisePickerSheet.kt:175-184`.
- **9. Navigation / State management:** Introducér en composition-scoped `LocalAppSnackbarHostState` fra `IronLogScaffold` med fallback til lokal `SnackbarHostState` i isolerede tests/previews.
- **10. Tekniske afhængigheder:** Ingen.
- **11. Risiko og kompleksitet:** Lav–Mellem kompleksitet. Risiko: isolerede skærm-unit-tests uden `IronLogScaffold` skal fortsat virke via fallback `remember { SnackbarHostState() }` hvis `LocalAppSnackbarHostState.current == null`.
- **12. Acceptkriterier:**
  - `undo-snackbar-dark.png` har 0 ydre spøgelsesramme, `1.dp` kant direkte på snackbar-fladen og `16.dp` afstand til skærmkant.
  - `uimeasure.py` kontrast på `"Undo"` er `≥ 6.4:1` i både Dark og Light Mode på alle skærme inkl. Program Builder.

---

### `AP-07` — `RestTimerBar` progress-geometri, `Animatable` batterioptimering, klikbar `TopBarTimerPill` & fælles `Custom` hvilemenu
- **1. Unikt opgave-ID:** `AP-07` *(Kilder: `R1-06`, `R2-17`, `R3-10`, `R4-12`, `R5-04`, `R5-12`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `RestTimerBar`, `TopBarTimerPill` (`ScaffoldBars.kt`), `SettingsScreen` (`Default rest`), `ExerciseGridCard` og `ProgramBuilderExerciseCard` hvilemenuer. Goldens: `shell-rest-bar-running-*.png`, `shell-today-2x-*.png`, `log-rest-timer-presets-*.png`, `settings-*.png`.
- **4. Eksisterende problem:** (1) `RestTimerBackgroundFill` tegner `drawRoundRect(16.dp)` inde i `.clip(TimerBarShape)` (`28.dp`), så den buede forkant skærer skævt ind gennem `2:30 ▾`-knappen (især grimt i to-rækkers `≥ 1.5×`-layout i `shell-today-2x-light.png`); (2) `rememberFrameProgress` kører et uafbrudt 60–120 Hz `withFrameMillis` snapshot-write-loop i op til 5 min pr. sæt; (3) `TopBarTimerPill` under åbent numpad er ikke klikbar og mangler skærmlæsertekst; (4) `Custom` hviletid (`15s..10m`) findes kun i den kørende `RestTimerBar`, ikke i `SettingsScreen` (som bruger rå `DropdownMenu`), `ExerciseGridCard` eller `ProgramBuilder`.
- **5. Anbefalet ændring:** Tegn progress-fyldet med ren `drawRect` (og en `4.dp` dedikeret progress-skinne når `stackActions == true` ved `fontScale >= 1.5f`), driv bevægelsen med én Compose `Animatable` (`LinearEasing`) i stedet for manuelle `withFrameMillis`-ticks, gør `TopBarTimerPill` klikbar (lukker numpad for at vise timerkontrollerne) med fuld semantik, og udtræk én delt `IronLogRestDurationMenu` (inkl. `Custom` og hurtig `−15s/+15s` på kørende timer) til alle 4 hvilevælgere.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Normalt 1-rækkers layout (`fontScale < 1.5f`):** Ydre `Box` med `.clip(TimerBarShape)` og `drawRect(size = Size(size.width * progress, size.height))` + `1.dp` vertikal målstreg ved forkanten.
  - **Stacked 2-rækkers layout (`fontScale >= 1.5f`):** Række 1 viser tiden `1:42` til venstre og `[2:30 ▾]` til højre; midten viser en ren `4.dp` horisontal fremdriftsskinne; Række 2 viser `[+30]` og `[Skip]` højrejusteret på en rolig ensartet `surfaceContainerHigh`-flade.
  - **Delt `IronLogRestDurationMenu`:** Bygget på `IronLogOverflowMenu` med presets `1:00..5:00`, valgfri hurtig-justeringsrække `[-15s] [+15s]` øverst når en timer kører aktivt, samt inline `Custom` (`IndustrialStepperButton` `−15s / +15s` + `"Set"`). Vises en øvelsesspecifik hviletid, tilføjes `"Use default (<tid>)"` nederst.
- **7. Ønsket slutresultat:** Visuelt præcis hviletimer i både `1.0×` og `2.0×`, markant lavere GPU/CPU-vågnetid under 90-minutters pas med tændt skærm, og fuld paritet for valgfri hviletid i hele appen.
- **8. Relevante Kotlin-filer:** `nav/ScaffoldBars.kt:153-189, 240-324, 474-747`, `ui/components/RestTimePresets.kt`, `ui/screens/settings/SettingsScreen.kt:390-443`, `ui/screens/training/log/ExerciseGridCard.kt:556-595`, `ui/screens/training/program/create/ProgramBuilderExerciseCard.kt:610-640`.
- **9. Navigation / State management:** `TopBarTimerPill` modtager `onClick = { logViewModel.commitAndCloseNumpad() }`.
- **10. Tekniske afhængigheder:** Afhænger af `AP-04` for synlige `IndustrialStepperButton`s i Light Mode inde i `Custom`-menuen.
- **11. Risiko og kompleksitet:** Mellem kompleksitet. Risiko: Når `motionEnabled() == false` (inkl. Roborazzi), skal `Animatable` eller fallback læse den eksakte `tickProgress` synkront så `RestTimerProgressTest` består deterministisk.
- **12. Acceptkriterier:**
  - `shell-today-2x-light.png` og `shell-rest-bar-running-dark.png` har 0 buet `16.dp`-søm gennem knapperne.
  - `SettingsScreen` → `Default rest` åbner `IronLogOverflowMenu` med fungerende `Custom` (`1:45` kan vælges og gemmes).
  - `TopBarTimerPill` har `minHeight = 48.dp` hit-target, `Role.Button` og `contentDescription = "Rest timer, 1 minute 42 seconds remaining. Tap to show timer controls"`.

---

### `AP-08` — Edge-to-Edge API 35 oprydning, mørk koldstarts-splash & bund-inset-harmonisering
- **1. Unikt opgave-ID:** `AP-08` *(Kilder: `R3-02`, `R4-13`, `R4-20`, `R5-08`, `R5-18`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `MainActivity`, `Theme.kt`, `themes.xml`, `IronLogScaffold`, `AiExportScreen`, `PostSessionFlashScreen`, `ExerciseLibraryScreen`, `IronLogBottomSheet`, `EditExerciseScreen`.
- **4. Eksisterende problem:** (1) `Theme.kt:532` maler statusbaren med deprecated `window.statusBarColor` i modstrid med `MainActivity.enableEdgeToEdge`; (2) `res/values-night/themes.xml` mangler, så Dark Mode giver hvidt vindues-flash ved koldstart; (3) `AiStudioBottomBarSurface` (`AiExportScreen.kt:587`) lægger `.padding(bottom = appBarPadding)` *uden på* `Surface`, hvilket efterlader et `24–48dp` gennemsigtigt hul under bundbaren; (4) `PostSessionFlashScreen`, `ExerciseLibraryScreen` og `EditExerciseScreen` brand-sheet påfører dobbelte `navigationBars`-insets; (5) `PostSessionFlashScreen.kt:262` har `.scrollAwareFadeEdgesVertical` *før* `.padding(paddingValues)`, så bund-faden tegnes usynligt *bag* `"Done"`-baren, og `AiExportScreen` mangler vertikal scroll-fade.
- **5. Anbefalet ændring:** Slet `window.statusBarColor` i `Theme.kt`, opret `values-night/themes.xml` (`#121418`) + `core-splashscreen` indtil DataStore har læst `ThemeMode`, flyt `navigationBarsPadding()` *ind* i sticky bund-`Surface`s (inkl. `CustomNumpad` og `AiStudioBottomBarSurface`), tilføj `consumeWindowInsets` i `IronLogBottomSheet`, og ret modifier-ordenen for `scrollAwareFadeEdgesVertical`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Koldstart:** OS-splash bruger `#F4F6F9` i `values/` og `#121418` i `values-night/`; `installSplashScreen().setKeepOnScreenCondition { themeLoaded == false }` forhindrer Light→Dark flimmer når app-tema overstyrer systemtema.
  - **Sticky bundflader (`AiStudioBottomBarSurface`, `CustomNumpad`, `PostSessionFlashScreen`):** Ydre `Surface` strækker sin farve helt ned til skærmens fysiske bundkant, mens den indre `Row`/`Column` anvender `.navigationBarsPadding()` én enkelt gang.
  - **Scroll-fades:** På `PostSessionFlashScreen` og `AiExportScreen` ligger `.padding(innerPadding)` altid *før* `.scrollAwareFadeEdgesVertical(...)`, så den `32.dp` bløde fade møder overkanten af sticky bundbaren præcist.
- **7. Ønsket slutresultat:** 100 % flimmerfri opstart, ægte Android 15 edge-to-edge uden gennemsigtige huller eller dobbelte bundmargener, og synlige scroll-fades over alle sticky handlingsbarer.
- **8. Relevante Filer:** `app/build.gradle.kts` (`androidx.core:core-splashscreen`), `res/values/themes.xml`, `res/values-night/themes.xml`, `MainActivity.kt:61-109`, `ui/theme/Theme.kt:528-536`, `nav/IronLogScaffold.kt:405-431`, `ui/components/CustomNumpad.kt:101-118`, `ui/components/IronLogBottomSheet.kt:111-116`, `ui/screens/analytics/AiExportScreen.kt:429-439, 586-605`, `ui/screens/training/log/PostSessionFlashScreen.kt:188-209, 261-277`, `ui/screens/training/exercises/library/ExerciseLibraryScreen.kt:238-248`, `ui/screens/training/exercises/library/EditExerciseScreen.kt:684`.
- **9. Navigation / State management:** `MainActivity` holder `themeMode: ThemeMode?` (`initial = null`) til første DataStore-emission.
- **10. Tekniske afhængigheder:** `androidx.core:core-splashscreen:1.0.1`.
- **11. Risiko og kompleksitet:** Mellem kompleksitet. Verificér `ShellInsetScreenshotTest` (`inset80`-goldens) grundigt!
- **12. Acceptkriterier:**
  - `ShellInsetScreenshotTest` og `IronLogBottomSheetInsetTest` passerer med eksakt 1× `navigationBarInset` (ingen 0× hul under `AiStudioBottomBarSurface` og ingen 2× `160dp` luft på `PostSessionFlashScreen`).
  - `post-session-report-large-font-dark.png` og `ai-coach-studio-export-large-font-dark.png` viser tydelig blød bund-fade ved overkanten af sticky footer.

---

### `AP-09` — Android 14/15 Predictive Back & komplet `BackHandler`-tilstandsstak
- **1. Unikt opgave-ID:** `AP-09` *(Kilder: `R3-03`, `R5-10`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `AndroidManifest.xml`, `WorkoutCalendarScreen` (`"Edit sets"`), `ExerciseGridCard` (`"Remove sets"`), `ExerciseLibraryScreen` (`selectionMode` / batch-add), `AiExportScreen` (analyseret patch) og `BackupScreen` (`isWorking`).
- **4. Eksisterende problem:** `android:enableOnBackInvokedCallback="true"` mangler i Manifestet (ingen Predictive Back-animation før exit til Home). Samtidig lukker System Back hele appen når `"Edit sets"` er aktiv på dagens pas, ignorerer `isDeleteMode` på `ExerciseGridCard`, efterlader `selectionMode` aktiv / kasserer batch-valg i `ExerciseLibraryScreen`, smider et analyseret AI-patch væk uden bekræftelse, og tillader exit midt i en aktiv database-restore på `BackupScreen`.
- **5. Anbefalet ændring:** Aktivér `enableOnBackInvokedCallback="true"` og luk alle 5 tilstandshuller med præcist prioriterede `BackHandler`s, så System Back altid matcher topbarens tilbage-/luk-handlinger.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Prioritetsorden på `Today`:** `isDeleteMode` på kort → `COMMIT_NUMPAD` → `CLOSE_CARD` → `EXIT_EDIT_SESSION` (`setEditCompletedSession(false)`) → `GO_TO_TODAY` → System Predictive Back-to-Home.
  - **`ExerciseLibraryScreen`:** Ved `!isBatchAddMode && selectionMode` rydder Back multivalg; ved `isBatchAddMode && selectedIds.isNotEmpty()` åbner Back `"Discard N selected exercises?"`.
  - **`AiExportScreen` & `BackupScreen`:** På `Import`-fanen med uplaget `parsedPatch != null` spørger Back `"Discard analyzed changes?"`; under aktiv `isWorking` på `BackupScreen` blokeres utilsigtet Back med en kort besked `"Please wait until backup/restore finishes"`.
- **7. Ønsket slutresultat:** Forudsigelig, tabsfri gesture-navigation med fuld Android 14/15 Predictive Back-forhåndsvisning.
- **8. Relevante Filer:** `AndroidManifest.xml:17`, `ui/screens/training/log/WorkoutCalendarScreen.kt:67-79, 284-298`, `ui/screens/training/log/ExerciseGridCard.kt:141, 518-531`, `ui/screens/training/exercises/library/ExerciseLibraryScreen.kt:250-260`, `ui/screens/analytics/AiExportScreen.kt:328-336`, `ui/screens/backup/BackupScreen.kt:235-245`.
- **9. Navigation / State management:** `WorkoutBackAction`-enum udvides med `EXIT_EDIT_SESSION`.
- **10. Tekniske afhængigheder:** Ingen (`activity-compose:1.9.3` og `navigation-compose:2.8.4` understøtter Predictive Back direkte).
- **11. Risiko og kompleksitet:** Lav kompleksitet. Husk at inderste `BackHandler` (sidst komponeret) vinder i Compose!
- **12. Acceptkriterier:**
  - `WorkoutBackActionTest` verificerer, at System Back under `isEditingCompletedSession == true` (både på dagens dato og fortidsdato, når kort er kollapset) afslutter redigeringstilstanden i stedet for at lukke appen eller skifte dato.
  - UI-tests verificerer `BackHandler` for `isDeleteMode`, `ExerciseLibrary` batch-valg, `AiExport` parsed patch og `BackupScreen` `isWorking`.

---

### `AP-10` — Android 13+ `POST_NOTIFICATIONS` UX med kontekst og Settings-selvbetjening
- **1. Unikt opgave-ID:** `AP-10` *(Kilder: `R1-14`, `R2-02`, `R3-04`, `R4-12`, `R5-03`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `IronLogScaffold` permission-flow og `SettingsScreen` (`REST TIMER`-sektionen). Golden: `settings-dark.png`, `settings-light.png`.
- **4. Eksisterende problem:** Ved allerførste hviletimer-start affyrer `IronLogScaffold.kt:237-248` systemets rå tilladelsesdialog midt i passet med tom `{ }`-callback og låser `askedNotificationPermission = true`. Afvises dialogen (eller slukkes kanalen i OS), viser `SettingsScreen` ingen advarsel og ingen genvej til at slå låseskærms-timeren til.
- **5. Anbefalet ændring:** Håndtér `shouldShowRequestPermissionRationale`, gem først `askedNotificationPermission` i launcher-callbacken, og vis en live `ON_RESUME`-opdateret status- og genaktiveringsrække øverst i `Settings -> REST TIMER` når notifikationer eller timer-kanaler er blokeret.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **I `Settings -> REST TIMER` (kun synlig når OS-notifikationer eller `CHANNEL_ID`/`DONE_CHANNEL_ID_V2` er slået fra):** Vis en fremhævet advarselsrække med `SignalRole.WARNING`-badge: *"Lock-screen timer notifications off"* · *"Countdown and next-set alerts won't appear when the screen is locked"* + knap `"Turn on"` (kalder runtime-prompt hvis endnu tilladt, ellers `Settings.ACTION_APP_NOTIFICATION_SETTINGS` / `ACTION_CHANNEL_NOTIFICATION_SETTINGS`).
- **7. Ønsket slutresultat:** Brugeren efterlades aldrig med en tavs baggrundstimer uden en tydelig 1-kliks vej til at aktivere notifikationer.
- **8. Relevante Kotlin-filer:** `nav/IronLogScaffold.kt:230-248`, `nav/ScaffoldTimerViewModel.kt:30-38`, `ui/screens/settings/SettingsScreen.kt:122-167`, `ui/screens/settings/SettingsViewModel.kt`.
- **9. Navigation / State management:** `LifecycleResumeEffect` i `SettingsScreen` opdaterer `areTimerNotificationsEnabled: Boolean`.
- **10. Tekniske afhængigheder:** Koordineres med det nye kanal-ID i `AP-02`.
- **11. Risiko og kompleksitet:** Lav kompleksitet. Default i eksisterende `SettingsScreenshotTest` sættes til `notificationsEnabled = true`, plus én ny golden for `settings-notifications-blocked`.
- **12. Acceptkriterier:**
  - `SettingsScreenTest` verificerer, at advarselsrækken `"Lock-screen timer notifications off"` vises når permission/kanal er blokeret, og sender korrekt `ACTION_APP_NOTIFICATION_SETTINGS`-intent ved klik på `"Turn on"`.

---

### `AP-11` — IME / Fokus-disciplin & `CustomNumpad` markering, `Cancel` og hold-to-repeat
- **1. Unikt opgave-ID:** `AP-11` *(Kilder: `R1-10`, `R3-05`, `R5-20`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `ProgramNameField` (`ProgramBuilderHeader`), `EditExerciseScreen`, `PostWorkoutSurveySheet`, `CustomNumpad` og `ProgramBuilderNumpad`. Goldens: `numpad-dark.png`, `program-builder-dark.png`, `edit-exercise-dark.png`.
- **4. Eksisterende problem:** (1) `ProgramNameField` mangler `singleLine = true` og `ImeAction.Done`, så Enter indsætter rå `\n`-linjeskift i programnavnet, og IME bliver hængende åbent bag sheets; (2) `EditExerciseScreen` og `PostWorkoutSurveySheet` beholder IME åbent når brugeren trykker på chips; (3) `NumpadEchoStrip` viser ikke visuelt, om eksisterende tal (`102.5`) er markeret til overskrivning (`isFirstKeystroke == true`) eller under redigering med caret; (4) `⌫` og `±step` på `CustomNumpad` mangler hold-to-repeat; (5) Program Builders numpad mangler `onCancel`-knap, nulstiller ikke `isFirstKeystroke` ved `±step`, og tillader `RPE 0.0` (modsat Log `1..10`).
- **5. Anbefalet ændring:** Håndhæv `singleLine = true` + `ImeAction.Done` + automatisk `clearFocus()`/IME-luk ved skift til chips/sheets/numpad, vis tydelig tekstmarkering vs. caret i `CustomNumpad`, kobl `RepeatablePressBox` på `⌫` og `±step`, og gør Builderens numpad 100 % paritetssikker med `onCancel`-rollback og `1.0..10.0` RPE.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **`NumpadEchoValueText`:** Når `isValueSelected == true` (`isFirstKeystroke`), indrammes `102.5` af en `primaryContainer`-pille (`4.dp` radius), så brugeren straks ser at første ciffer erstatter hele tallet. Efter første tast forsvinder markeringen og en `2.dp` `primary` caret vises til højre for sidste ciffer.
  - **Hold-to-repeat:** Hold på `⌫` sletter hurtigt ciffer for ciffer (`70ms` repeat); hold på `+2.5` / `−2.5` stepper værdien med `TouchRole.TICK_REPEAT`.
  - **Builder Numpad `Cancel`:** Gem `initialFieldSnapshot` ved fokus i Builder; tryk på `×` (`Cancel`) i `NumpadEchoStrip` gendanner startværdien og lukker numpad.
- **7. Ønsket slutresultat:** Nul uønskede `\n` i titler, nul hængende tastaturer over chips/ark og et taktilt, entydigt `CustomNumpad` på tværs af hele appen.
- **8. Relevante Kotlin-filer:** `ui/components/CustomNumpad.kt:144-245, 345-375, 476-508`, `ui/screens/training/program/create/ProgramBuilderHeader.kt:146-205`, `ui/screens/training/program/create/ProgramBuilderScreen.kt:705-732`, `ui/screens/training/program/create/ProgramBuilderNumpad.kt:190-260`, `ui/screens/training/exercises/library/EditExerciseScreen.kt:400-510`, `ui/screens/training/log/PostWorkoutSurveySheet.kt:275-305`.
- **9. Navigation / State management:** `NumpadConfig` udvides med `isValueSelected: Boolean = false`. `CustomNumpad` kalder `focusManager.clearFocus()` + `keyboardController?.hide()` i `LaunchedEffect(Unit)` ved åbning.
- **10. Tekniske afhængigheder:** Genbruger `RepeatablePressBox` (`IndustrialStepper.kt`).
- **11. Risiko og kompleksitet:** Mellem kompleksitet.
- **12. Acceptkriterier:**
  - `CustomNumpadTest` verificerer: (a) `isValueSelected == true` ved åbning og `false` efter første ciffer eller `±step`; (b) `Cancel` i `ProgramBuilder` ruller feltværdien tilbage; (c) `\n` strippes i `ProgramNameField`; (d) Builder RPE clampes til `1.0f..10.0f`.

---

### `AP-12` — Today Trænings-skal, `HorizontalPager`-låsning, højde-adaptiv `BottomNavBar` & synlig Kalender/Volumen-kontekst
- **1. Unikt opgave-ID:** `AP-12` *(Kilder: `R1-17`, `R2-03`, `R2-14`, `R4-19`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `Today` (`WorkoutCalendarScreen`, `WorkoutCalendarContent`, `DateStrip`, `RotationVolumeBar`, `IronLogScaffold`). Goldens: `workout-calendar-*.png`, `workout-session-active-*.png`, `k1-musclebar-*.png`.
- **4. Eksisterende problem:** (1) Auto-udfoldning af første øvelseskort skjuler `BottomNavBar`, `DateStrip` og `RotationVolumeBar` under 99 % af træningen, mens `HorizontalPager` forbliver aktiv — så et skråt tommelfinger-swipe med svedige hænder pludselig swiper brugeren over på i går/i morgen midt i et sæt; (2) for at kigge på `Progress` eller `Exercises` i hvilepausen må brugeren manuelt kollapse alle kort; (3) `DateStrip` mangler måned/år-kontekst og gemmer `JumpToDateDialog` bag et uforklaret dobbelt-tap på den allerede valgte dag.
- **5. Anbefalet ændring:** Lås `HorizontalPager(userScrollEnabled = false)` så snart mindst ét øvelseskort er udfoldet eller et aktivt pas har loggede uafsluttede sæt på dagens dato; bevar `BottomNavBar` synlig på standard/høje portrætskærme (`windowHeight >= 720.dp`) når `CustomNumpad` er lukket; vis en kompakt kontekst- og måned/år-række (`[📅 Dec 2026 ▾]` + `[↩ Today]` + sammenklappelig muskelvolumen-pille) med direkte kalender- og volumen-adgang.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Kalender-kontekstrække over `DateStrip`:** Venstre klikbar pille `Dec 2026 ▾` med `Lucide.Calendar` åbner `JumpToDateDialog` med tydelig affordance; højre side viser `↩ Today` når `selectedDate != today`.
  - **Aktiv Session Fokus-header (når et kort er udfoldet):** `HorizontalPager` låses mod side-swipe (`userScrollEnabled = false`). I topbarens kompakte statusrække ved siden af `"42 min · 9/14 sets"` vises en interaktiv volumen-chip `"Muscles: 2/4 on target ▾"`, der ved tap folder de interaktive muskel-progress-piller (`Chest 2/8`, `✓ Triceps 4/4`) ud inline uden at skulle kollapse øvelseskortet!
  - **Højde-adaptiv `BottomNavBar`:** På skærme med `windowHeight >= 720.dp` skjules `BottomNavBar` på `Today` **kun** når `isNumpadOpen == true` eller `isSessionFinished == true` (på kompakte skærme `< 720.dp` skjules den fortsat ved udfoldet kort for at beskytte sæt-viewporten).
- **7. Ønsket slutresultat:** Nul utilsigtede dag-swipes midt i træningen, 1-tryks faneskift til `Progress`/`Exercises` i hvilepausen på moderne telefoner, og synlig måned/år- og volumenkontekst.
- **8. Relevante Kotlin-filer:** `nav/IronLogScaffold.kt:220-229, 552-569, 916-963`, `ui/screens/training/log/WorkoutCalendarContent.kt:120-170`, `ui/screens/training/log/DateStrip.kt:83-215`, `ui/screens/training/log/WorkoutCalendarComponents.kt:375-435`.
- **9. Navigation / State management:** `bottomNavVisible(...)` modtager `isCompactHeight: Boolean` og `isNumpadOpen: Boolean`; `HorizontalPager` styres af `userScrollEnabled = !anyExpandedOnSettled`.
- **10. Tekniske afhængigheder:** Koordineres med `AP-03` (kompakt højde) og `AP-21` (`DateStrip` TalkBack fuld dato og fjernelse af `"Td"`).
- **11. Risiko og kompleksitet:** Mellem kompleksitet. Tjek `ShellChromeRulesTest` og `WorkoutSessionExpansionTest` og opdatér testforventninger til den højde-adaptive bundbar-regel.
- **12. Acceptkriterier:**
  - Når et øvelseskort er udfoldet på `Today`, har `HorizontalPager` `userScrollEnabled == false` (horisontalt swipe skifter ikke dato).
  - Klik på måned/år-pillen åbner `JumpToDateDialog`, og `DayCell` har eksplicit `onClickLabel`.
  - På en standard `873dp` skærm med udfoldet kort (uden numpad) er `BottomNavBar` synlig; når numpad åbner (eller på `640dp` skærm), skjules `BottomNavBar`.

---

### `AP-13` — Sætlogning & `CustomNumpad` ergonomi i træningscenteret (`PREV`-kolonne, 1-tryks `"Log set ✓"`, setup-note & sikker sæt-sletning)
- **1. Unikt opgave-ID:** `AP-13` *(Kilder: `R1-17`, `R1-20`, `R2-06`, `R3-12`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `ExerciseGridCard`, `UnifiedSetRow`, `SwipeAdjustCell`, `CustomNumpad` / `WorkoutSessionInput` og `RestTimerBar` næste-sæt-linje. Goldens: `workout-session-active-*.png`, `workout-session-collapsed-*.png`, `numpad-*.png`.
- **4. Eksisterende problem:** (1) Sæt-gitteret viser ikke sidste træningspas' tal ud for hvert enkelt sæt (`PREV`), kun én samlet headerlinje `"Last 140 × 5 (+2 sets)"`; (2) fastgjorte setup-noter (fx `"Seat 4, pin B"`) skjules på kollapsede kort; (3) på `CustomNumpad` lukker den store blå `"Save"`-knap kun numpad *uden* at logge sættet (brugeren må enten trykke grå `"Next"` 2–3 gange eller bagefter ramme `[◯]` på rækken); (4) under `SwipeAdjustCell`-scrubbing skygger tommelfingeren for cellens tal; (5) enkelt-tap på sætnummeret `1` klods op ad `KG`-cellen åbner `"Remove set 1"`, hvilket giver fejltryksrisiko; (6) `RestTimerBar` viser ikke næste sæts mål i selve appen.
- **5. Anbefalet ændring:** Vis per-sæt historik (`PREV`) med 1-tap kopiering, vis 1-linjes fastgjort setup-note på kollapsede kort + 1-tap Note/Rest-chips på aktivt udfoldet kort, tilføj direkte 1-tryks `"Log set ✓"`-primærhandling på `CustomNumpad` (fra enhver kolonne!), vis en flydende værdi-pille `48.dp` over fingeren under `SwipeAdjustCell`-drag, flyt sæt-sletning fra enkelt-tap til long-press på sætnummer/række (+ `⋮ -> Remove sets`), og vis `"Next: Set N · kg × reps"` i `RestTimerBar`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Per-sæt `PREV` i `UnifiedSetRow`:** Ved normal skrift (`fontScale < 1.3f`) vises en kompakt `PREV`-kolonne (`100×6` i `labelMedium` `onSurfaceVariant`, `tnum`); ved `fontScale >= 1.3f` vises `"Prev: 100 × 6 @ 8"` som en rolig mikro-undertitel under rækken så kolonnebredden aldrig klemmes! Tap på `PREV` kopierer vægt/reps ind i sættet (`TouchRole.TICK`).
  - **1-tryks `"Log set ✓"` på `CustomNumpad` (i aktivt pas på `Today`):**
    - Sekundær knap: `"Next →"` (cykler `KG → REPS → RPE → KG`).
    - I `NumpadEchoStrip`: `"Done"` (opdaterer kun cellen uden at logge sættet, fx til forberedelse under hvile) + `×` (`Cancel`).
    - Primær knap (`56.dp`, `primary`): **`"Log set ✓"`** — gemmer indtastningen, markerer sættet gennemført, lukker numpad og starter hviletimeren i **ét tryk**!
  - **Kort-kontekst & `RestTimerBar`:** Kollapsede kort med fastgjort note viser 1 linje (`"📌 Seat 4, pin B"`, `maxLines = 1`). Det aktive udfoldede kort har `3.dp` `primary` venstre accent-kant og hurtige `[Note]` / `[⏱ 2:30]`-chips i subheaderen. `RestTimerBar` viser en kompakt underlinje under uret: `"Next: Set 2 · 140 kg × 5"` (tap scroller til sættet).
- **7. Ønsket slutresultat:** 20–40 færre tryk pr. træningspas, øjeblikkeligt overblik over sidste sessions præstation på hvert eneste sæt og nul fejltryks-sletninger.
- **8. Relevante Kotlin-filer:** `ui/screens/training/log/ExerciseGridCard.kt:270-485, 719-805`, `ui/screens/training/log/WorkoutSetRowComponents.kt:184-465, 508-680`, `ui/screens/training/log/WorkoutSessionInput.kt:30-145`, `ui/screens/training/log/WorkoutPageBuilders.kt`, `ui/components/CustomNumpad.kt`, `nav/ScaffoldBars.kt:193-360`.
- **9. Navigation / State management:** `ExerciseWithSetsUi` udvides med `previousSetsByNumber: ImmutableMap<Int, PreviousSetUi>` (udledt fra eksisterende sidste-sessions-query i `DefaultWorkoutPageLoader`).
- **10. Tekniske afhængigheder:** Ingen Room-migration nødvendig.
- **11. Risiko og kompleksitet:** Mellem–Høj kompleksitet. Sørg for at `NumpadNextLabelTest` og `WeightCellTapTest` opdateres til den tydelige skelnen mellem `"Next →"`, `"Done"` og `"Log set ✓"`.
- **12. Acceptkriterier:**
  - `workout-session-active-dark.png` viser per-sæt `PREV`-værdier og `3.dp` aktiv kort-accent; `workout-session-collapsed-dark.png` viser 1-linjes fastgjort note.
  - Tryk på `"Log set ✓"` mens `KG`-cellen redigeres i `CustomNumpad` gemmer den nye vægt, logger sættet (`isCompleted == true`), lukker numpad og starter hviletimeren i ét enkelt klik.
  - Enkelt-tap på sætnummeret `1` åbner ikke længere slet-popup; long-press og `⋮ -> Remove sets` sletter med Undo-snackbar.

---

### `AP-14` — Eliminér "Sheet-karrusellen" i Program Builder: Inline ekspanderbar slot-redigering & samlet Progressions-ark
- **1. Unikt opgave-ID:** `AP-14` *(Kilder: `R1-10`, `R2-07`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `ProgramBuilderScreen`, `ProgramBuilderExerciseCard` (`ExerciseSlotCard` / `ExerciseSlotEditSheet`), `ProgressionStrategySheet` og `CustomProgressionBottomSheet`. Goldens: `program-builder-*.png`, `redesign-progression-sheet-*.png`, `progression-pair-360-*.png`.
- **4. Eksisterende problem:** Redigering af én øvelse i `ProgramBuilder` kræver åbning af Sheet #1 (`ExerciseSlotEditSheet`), som **lukker helt ned og genåbner med ny sheet-animation** ved hvert tryk på `Start kg`, `Reps` eller `RPE` (for at vise `CustomNumpad` på hovedskærmen), og hopper videre gennem Sheet #2 (`ProgressionStrategySheet`) → Sheet #3 (`CustomProgressionBottomSheet`) → tilbage til Sheet #1! Samtidig sidder den ubeskyttede røde slet-knap `🗑` `8.dp` fra luk-krydset `×`, kun 3 af 7 vægt-inkrementer tilbydes (`1.25/2.5/5.0` vs. `0.25..5.0 kg` i `EditExerciseScreen`), og `Max reps` klippes på `360dp` skærme.
- **5. Anbefalet ændring:** Erstat `ExerciseSlotEditSheet` (Sheet #1) med **inline ekspanderbare `ExerciseSlotCard`s direkte i `ProgramBuilderScreen`** (præcis som øvelseskortene på `Today`), så `Sets`, `Reps`, `Target RPE`, `Start kg` og `Rest` redigeres direkte på kortet med `CustomNumpad` dokket nederst uden ét eneste sheet-skift! Saml samtidig `ProgressionStrategySheet` og `CustomProgressionBottomSheet` i ét enkelt sammenhængende, scroll-fadet progressions-ark med alle 7 vægt-inkrementer (`0.25..5.0 kg`).
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Kollapset `ExerciseSlotCard`:** `48×48dp` drag-greb `⋮⋮` | Øvelsesnavn + udstyr/brand | Recept (`3 × 8–10 · RPE 8`) | `[ProgressionTag]` + udvid-chevron `▾`.
  - **Udfoldet `ExerciseSlotCard` (inline i listen, 0 modal-sheets):**
    - 2×2 taktil kontrol-grid: `Sets [− 3 +]` (eller låst preview ved back-off-regel) · `Reps [8]` · `Target RPE [8.0]` · `Start kg [60 kg]` · `Rest [2:30 ▾]`. Tap på et talfelt åbner `CustomNumpad` dokket i bunden og scroller automatisk kortet fri over numpad.
    - Progressionsrække: `Progression: [Double progression · 8–12 reps · +2.5 kg ›]` → åbner det ene samlede `ProgressionSheet`.
    - Nederste sekundærrække med sikker afstand: `[Note]`, `[⇄ Swap]` til venstre og `[🗑 Remove]` til højre (med Undo-snackbar).
  - **Samlet `ProgressionSheet`:** Øverst de 4 hovedvalg (`Block sync`, `Double progression`, `Straight sets`, `Manual`) med alle **7 vægt-inkrement-chips** (`0.25 · 0.5 · 1 · 1.25 · 2 · 2.5 · 5 kg`, forudvalgt fra øvelsens `preferredIncrementKg`); nedenunder en inline ekspanderbar `"Custom & Back-off rules"`-sektion i *samme* ark med `scrollAwareFadeEdgesVertical` og auto-scroll ved ekspansion på `360dp` skærme.
- **7. Ønsket slutresultat:** Opsætning af et 30-øvelsers program føles dobbelt så hurtig med 0 flimrende sheet↔numpad-hop, 1 enkelt progressions-ark, fuld `0.25..5.0 kg` udstyrsparitet og nul utilsigtede sletninger ved `×`.
- **8. Relevante Kotlin-filer:** `ui/screens/training/program/create/ProgramBuilderScreen.kt`, `ProgramBuilderExerciseCard.kt`, `ProgramBuilderSheets.kt`, `CustomProgressionBottomSheet.kt`, `ProgramBuilderGridAndSheets.kt`, `ProgramBuilderModel.kt`, `ProgramBuilderViewModel.kt`.
- **9. Navigation / State management:** `expandedSlotUiKey: String?` i `ProgramBuilderUiState` (`SavedStateHandle`-persisteret).
- **10. Tekniske afhængigheder:** *Megafil-regel (`planlaegning` trin 2):* `ProgramBuilderViewModel.kt` (1.353 linjer) opdeles først i et rent `refactor:`-flyt-spor uden adfærdsændring (fx udtræk `ProgramBuilderCockpitBridge.kt` og `ProgramBuilderUndo.kt`) før UI-ændringen!
- **11. Risiko og kompleksitet:** Høj værdi / Mellem–Høj kompleksitet. Bevar alle eksisterende `ProgressionEngine`-strategier (RD-R2 røres ikke!).
- **12. Acceptkriterier:**
  - Tap på et `ExerciseSlotCard` folder kortet ud inline; tap på `Reps` eller `Start kg` åbner `CustomNumpad` med **0 `ModalBottomSheet`-åbninger/lukninger**.
  - Alle 7 inkrementer (`0.25`–`5.0 kg`) kan vælges og gemmes i `ProgressionSheet`, og på `360×640dp` er `Max reps` + scroll-fade fuldt tilgængelige.

---

### `AP-15` — Kold-start Onboarding, `StarterSplitPreviewSheet` & direkte vej til første træningspas
- **1. Unikt opgave-ID:** `AP-15` *(Kilder: `R1-12`, `R2-04`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `Today` uden aktivt program, `TrainingProgramListScreen` (`StarterSplitCard` + `+ New`), `ProgramBuilderScreen` (`onNavigateToLog`). Goldens: `workout-calendar-no-program-*.png`, `log-today-empty-*.png`, `program-list-empty-*.png`, `program-list-populated-*.png`.
- **4. Eksisterende problem:** (1) På en ny installation bruger `Today`'s eneste CTA en nedtonet `IronLogSecondaryButton("Pick a program")` uden mulighed for hurtigt ad-hoc pas; (2) på en tom dag vises `"Copy from history"` selv når databasen har 0 tidligere pas; (3) klik på en `"Quick start template"` dumper brugeren ind i `ProgramBuilderScreen` med skjult bundbar, uforklaret `Block sync`-jargon, `0 kg` vægte og en **100 % død, ubrugt `onNavigateToLog`-parameter** (`ProgramBuilderScreen.kt:113`), så brugeren ikke har nogen `"Start Day 1"`-knap; (4) efter første oprettede program forsvinder starter-skabelonerne for altid; (5) bundfanen hedder `"Program"` (ental), men topbaren hedder `"Programs"` (flertal).
- **5. Anbefalet ændring:** Indfør et motiverende `StarterSplitPreviewSheet` med overblik over træningsdagene, valg mellem *Standard (Double Progression — anbefalet)* og *Periodiseret (4-ugers blokke)* samt en primær `"Start Day 1 on Today"`-CTA; forbind `onNavigateToLog` i `ProgramBuilderScreen`; opgradér førstegangs-Today med primær CTA + `"Start ad-hoc workout"`; skjul `"Copy from history"` ved `0` historikpas; gør skabeloner permanent tilgængelige via `"+ New program"`; og ensret fanenavnet til `"Programs"`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Today uden program:** `EmptyStateCompact(primaryAction = true)` med primær blå `"Choose a program"` + sekundær `"Start empty workout"` (åbner `QuickExercisePickerSheet` med det samme). På ensimmäinen sæt uden historik vises diskret hint `"Set working weight"` i stedet for forvirrende `0`.
  - **`StarterSplitPreviewSheet`:** Viser splittets dage og øvelser (fx *Upper A, Lower A, Upper B, Lower B*), et 2-valgs progressionskort (*Simple rep-range progression `3 × 8–12`* vs. *Block periodization `Top set + back-offs`*), primær CTA **`"Activate & go to Today"`** og sekundær `"Customize in builder"`.
  - **`ProgramList` med eksisterende programmer:** Topbarens `+`-knap åbner et hurtigt valg-ark: `"Blank custom program"` eller en af de 3 `"Starter templates"`.
  - **`ProgramBuilderHeader`:** Når programmet er aktivt (eller ved `"Make active"`), tilbydes direkte `"Open Today ›"` koblet til `onNavigateToLog`.
- **7. Ønsket slutresultat:** "Time to First Workout" falder til under 15 sekunder uden blindgyder, død kode eller låste skabeloner.
- **8. Relevante Kotlin-filer:** `ui/components/EmptyStates.kt:45-109`, `nav/BottomNavDestination.kt:29`, `nav/TrainingProgramNavHost.kt:128-136`, `domain/StarterSplits.kt`, `ui/screens/training/program/create/TrainingProgramListScreen.kt:255-360, 756-800`, `TrainingProgramListViewModel.kt:225-245`, `ProgramBuilderScreen.kt:113`, `ProgramBuilderHeader.kt`, `ui/screens/training/log/WorkoutCalendarComponents.kt:130-200`.
- **9. Navigation / State management:** `ProgramListUiEvent.NavigateToToday` router til `Screen.WorkoutUnified`; `WorkoutPageState` / `WorkoutSessionUiState` eksponerer `hasCompletedHistory: Boolean`.
- **10. Tekniske afhængigheder:** Ingen Room-migration.
- **11. Risiko og kompleksitet:** Mellem kompleksitet.
- **12. Acceptkriterier:**
  - Klik på `"Activate & go to Today"` i `StarterSplitPreviewSheet` opretter programmet, aktiverer det og lander brugeren direkte på `Today` med Dag 1 klar.
  - `onNavigateToLog` i `ProgramBuilderScreen` har 0 ubrugte advarsler og navigerer til `Screen.WorkoutUnified`.
  - Ved `0` historiske pas i DB vises `"Copy from history"` ikke på tom træningsdag.

---

### `AP-16` — Forenet Øvelsesvælger (`QuickExercisePickerSheet`) & Databasedrevet Brand-håndtering
- **1. Unikt opgave-ID:** `AP-16` *(Kilder: `R2-05`, `R2-16`, `R5-08`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `QuickExercisePickerSheet` (Today), `ExerciseLibraryScreen`, `BrandPickerBottomSheet` og `EditExerciseScreen` (`Choose brand`). Goldens: `picker-*.png`, `brand-picker-*.png`, `exercise-library-*.png`, `create-exercise-*.png`.
- **4. Eksisterende problem:** (1) `WorkoutCalendarScreen.kt:373` glemmer at sende `favoriteIds` til `QuickExercisePickerSheet`, så `★ Favorites`-filteret aldrig vises under træning; (2) `QuickExercisePickerSheet` forudvælger ikke muskelgruppe ved `Swap exercise`, tillader kun enkeltvalg ved `+ Add exercise`, og grupperer ikke maskin-brands; (3) i `ExerciseLibraryScreen` oprettes `VariantGroup` (med adgang til `BrandPickerBottomSheet` + `+ Add brand`) kun når `variants.size > 1` — har en maskine kun 1 brand, kan man ikke tilføje brand #2 via brand-arket; (4) `EditExerciseScreen`'s eget `"Choose brand"`-ark viser kun 10 hardcodede presets og **ignorerer brugerens egne oprettede brands i databasen** (fx *Panatta*, *Prime*) samt filtrerer ikke listen ved søgning.
- **5. Anbefalet ændring:** Foren øvelses- og brand-arkitekturen: send `favoriteIds` og forudvalgt `swapMuscleFilter` til `QuickExercisePickerSheet` (+ valgfri multi-select ved `+ Add exercise` og inline brand-chips), gør `"Add brand variant"` tilgængelig fra variant #1 på alle `MACHINE`/`CABLE`-øvelser, og erstat `EditExerciseScreen`s statiske brand-ark med en delt, databasedrevet `BrandNamePickerSheet` med live søgefiltrering og `+ Use "<query>"`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **`Swap exercise` på Today:** Åbner `QuickExercisePickerSheet` med den udskiftede øvelses primære muskelgruppe (fx `Chest`) aktiv som chip (med 1-tap `×` for at se alle muskler) og `★ Favorites` synlig øverst.
  - **`+ Add exercise` på Today:** Understøtter både direkte 1-tap tilføjelse og flervalg (`[Add N exercises]`-footer når ≥1 øvelse vinge-vælges).
  - **Delt `BrandNamePickerSheet`:** Fletter `ExerciseDao.observeDistinctBrands()` med de 10 standard-presets (case-insensitivt deduplikeret via `brandDisplayName`), filtrerer live via `IronLogSheetSearchField`, og tilbyder øverst `+ Use "<indtastet navn>"` når søgningen ikke har eksakt match.
- **7. Ønsket slutresultat:** Udskiftning af optaget maskine i træningscenteret tager 2 tryk, brugerens egne maskinmærker huskes overalt uden stavefejls-dubletter, og brand #2 oprettes lige så let som brand #3.
- **8. Relevante Kotlin-filer:** `data/local/ExerciseDao.kt`, `data/repository/ExerciseRepository.kt`, `ui/screens/training/log/WorkoutCalendarScreen.kt:373-431`, `ui/screens/training/log/QuickExercisePickerSheet.kt`, `ui/screens/training/exercises/library/BrandPickerBottomSheet.kt`, `ui/screens/training/exercises/library/EditExerciseScreen.kt:114-118, 586-687`, `EditExerciseViewModel.kt`, `ExerciseLibraryViewmodel.kt:455-475`, `ExerciseLibraryList.kt`.
- **9. Navigation / State management:** `WorkoutSessionViewModel` eksponerer `favoriteExerciseIds` og `swapTargetMuscle: MuscleGroup?`.
- **10. Tekniske afhængigheder:** Ingen Room-migration (kun en ny `SELECT DISTINCT brand FROM exercises WHERE brand IS NOT NULL AND isDeleted = 0`-query i `ExerciseDao`).
- **11. Risiko og kompleksitet:** Mellem kompleksitet.
- **12. Acceptkriterier:**
  - `QuickExercisePickerSheetTest` verificerer, at `★ Favorites`-chippen vises når brugeren har favoritter, og at `Swap exercise` på Bench Press åbner med `Chest` forudvalgt.
  - Et brugeroprettet brand `"Panatta"` i DB optræder automatisk og søgbart i `EditExerciseScreen` → `"Choose brand"`.
  - En `MACHINE`-øvelse med kun 1 brand har `"Add brand variant"` direkte tilgængelig i både `⋮`-menu og `ExerciseDetailSheet`.

---

### `AP-17` — Backup-synlighed, Android 12+ Telefonskift (`<device-transfer>`) & sikret Restore med dato-delta
- **1. Unikt opgave-ID:** `AP-17` *(Kilder: `R2-09`, `R3-07`, `R5-10`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `BackupScreen`, `RestoreConfirmDialog`, `BackupViewModel`, `AndroidManifest.xml` & `data_extraction_rules.xml`. Goldens: `log-backup-working-dark.png`, `backup-dark.png`, `restore-dialog-dark.png`.
- **4. Eksisterende problem:** (1) `LoadingArea("Working")` ligger allernederst under folden i `BackupScreen.kt:380` (kun 3 blå pixels anes på skærmkanten i `log-backup-working-dark.png`, mens alle knapper låses); (2) `AndroidManifest.xml:18` har `allowBackup="false"`, som modarbejder `<device-transfer>` i `data_extraction_rules.xml`; (3) *Automatic Backup* er gemt nederst under folden uden vejledning om at vælge en synkroniseret sky-mappe (Google Drive/Syncthing) mod mistet telefon; (4) `RestoreConfirmDialog` advarer ikke tydeligt, når backupfilen er *ældre* og har *færre* pas end telefonen; (5) efter restore vises `"restart recommended"`, fordi in-memory caches ikke invalideres automatisk.
- **5. Anbefalet ændring:** Vis arbejdsstatus øverst via `LinearProgressIndicator` under topbaren + inline spinner på den aktive knap; ryk *Automatic Backup* op som det anbefalede primærkort med sky-mappe-tip; aktivér sikker kabel/Wi-Fi `<device-transfer>` på Android 12+ via API-scoped `@bool/allow_backup` (mens `<cloud-backup>` holdes ekskluderet); udbyg `RestoreConfirmDialog` med seneste træningsdato + fremhævet advarsel ved ældre backup; og ryd alle in-memory caches reaktivt efter restore.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Synlig fremdrift på `BackupScreen`:** `AnimatedVisibility(uiState.isWorking)` viser `LinearProgressIndicator` direkte under `CompactIndustrialTopBar`, og den aktive knap viser `20.dp CircularProgressIndicator` + `"Backing up…"` / `"Restoring database…"`.
  - **Kort-rækkefølge:** Kort 1 = *Automatic backup (Recommended)* med grøn/amber statuspille og tip om at vælge Google Drive / synkroniseret mappe i systemvælgeren. Kort 2 = *Manual backup & Restore* (inkl. Pre-restore sikkerhedskopier).
  - **`RestoreConfirmDialog` før/efter-tabel:** Viser `Backup file: 142 workouts · 3 programs · Latest: 18 Oct 2026` mod `This phone: 148 workouts · 4 programs · Latest: 27 Oct 2026`. Hvis telefonen har nyere dato eller flere pas, vises et `SignalRole.WARNING`-banner: *"This backup is older than your current log (6 newer workouts will be replaced. A local safety copy is saved first)."*
- **7. Ønsket slutresultat:** Høj datasikkerhed for en offline-first app, tydelig feedback under fil-/DB-arbejde, fungerende telefonskift på Android 12–15 og ren in-app opdatering efter restore uden app-genstart.
- **8. Relevante Filer:** `AndroidManifest.xml:18`, `res/values/bools.xml` (`allow_backup = false`), `res/values-v31/bools.xml` (`allow_backup = true`), `res/xml/data_extraction_rules.xml`, `ui/screens/backup/BackupScreen.kt:205-256, 380-435`, `BackupViewModel.kt`, `data/repository/BackupRepository.kt`, `ui/screens/training/log/PageSupportCaches.kt`.
- **9. Navigation / State management:** `BackupRepository` eksponerer `onDatabaseRestored: SharedFlow<Unit>`, som `WorkoutSessionViewModel` (`invalidateCache`) og `PageSupportCaches` observerer.
- **10. Tekniske afhængigheder:** Koordineres med `BackHandler(enabled = uiState.isWorking)` i `AP-09`.
- **11. Risiko og kompleksitet:** Mellem kompleksitet. Verificér at `<cloud-backup>` i `data_extraction_rules.xml` ekskluderer alle domæner hvis lokal-kun privatliv ønskes bevaret, mens `<device-transfer>` inkluderer Room-DB og DataStore.
- **12. Acceptkriterier:**
  - `log-backup-working-dark.png` viser en tydelig `LinearProgressIndicator` øverst under topbaren og aktiv spinner/tekst i viewporten.
  - `RestoreConfirmDialog` viser advarselsbanner når backup har færre pas eller ældre seneste pas-dato end telefonen.
  - Efter restore viser `Today` straks de gendannede pas uden genstart, og teksten `"restart recommended"` udgår.

---

### `AP-18` — Livscyklus-, Rotation- & Process Death-sikring + atomar koldstarts-`DataSeeder`
- **1. Unikt opgave-ID:** `AP-18` *(Kilder: `R3-06`, `R5-15`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `VolumeCockpitScreen`, `RenameProgramDialog`, `RenameDayDialog`, `EditExerciseScreen`, `AnalyticsViewModel`, `WorkoutSessionViewModel` (`PostSessionFlashScreen`), `TimerManager` og `DataSeeder` (`MyMenuApp`).
- **4. Eksisterende problem:** (1) `VolumeCockpitScreen.kt:123-124` bruger `remember` til `showTargetEditor` og `editingSupplierKey` — rotation smider 10 ugemte muskelmål-ændringer væk; (2) `RenameProgramDialog` og `RenameDayDialog` mister indtastet tekst ved rotation; (3) `AnalyticsViewModel` mangler `SavedStateHandle` (mister valgt periode, `kg|×BW`, åbent kropsvægt-/detaljeark ved process death); (4) `PostSessionFlashScreen` forsvinder permanent ved process death (fx når brugeren åbner kameraet efter træning); (5) `TimerManager` mister oprindelig `totalSeconds` (nulstiller progress til `0 %`) og genstarter ikke `WorkoutTimerService` efter process death; (6) `DataSeeder` kører uovervåget i `MyMenuApp.onCreate()` uden samlet `db.withTransaction`, hvilket ved afbrudt første opstart kan efterlade et halvt seedet programkatalog eller give tom-liste-blink.
- **5. Anbefalet ændring:** Opgradér lokal UI-state til `rememberSaveable`, tilføj `SavedStateHandle`-persistering i `AnalyticsViewModel`, `ProgramBuilderViewModel` og `WorkoutSessionViewModel` (inkl. gendannelse af `PostSessionFlashScreen`), gem `timer_total_seconds` i DataStore + genstart `WorkoutTimerService` i `ON_START` når en aktiv timer gendannes, og pak hele `DataSeeder.seedDatabaseIfEmpty()` i én atomar `db.withTransaction` med en observerbar `isReady: StateFlow<Boolean>`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - Usynlig, men mærkbar stabilitet: Brugeren kan rotere skærmen, skifte tema eller hoppe ud i Kamera/Spotify under lav RAM og vende tilbage til præcis samme åbne ark, dialogtekst, valgte analyseperiode, afslutningsrapport og aktive hviletimer-alarm. Under allerførste app-opstart holdes skærmens rolige skeleton indtil `DataSeeder.isReady` er `true` (~100 ms), så `"No programs"` aldrig blinker falsk.
- **7. Ønsket slutresultat:** 100 % robust Android-livscyklus uden state-tab eller koldstarts-races.
- **8. Relevante Kotlin-filer:** `MyMenuApp/MyMenuApp.kt`, `data/seed/DataSeeder.kt`, `domain/TimerManager.kt:74-120`, `nav/IronLogScaffold.kt`, `ui/screens/analytics/AnalyticsViewModel.kt:173-200`, `ui/screens/training/log/WorkoutSessionViewModel.kt:150-175`, `ui/screens/training/volume/VolumeCockpitScreen.kt:120-130`, `ui/screens/training/program/create/TrainingProgramListScreen.kt:412-450`, `ProgramBuilderDayTabs.kt:547-595`, `ui/screens/training/exercises/library/EditExerciseScreen.kt:591`.
- **9. Navigation / State management:** `SavedStateHandle`-nøgler tilføjes i `AnalyticsViewModel`, `WorkoutSessionViewModel` (`ws_finished_report_epoch_day`) og `ProgramBuilderViewModel`.
- **10. Tekniske afhængigheder:** `WorkoutTimerService`-genstart må kun ske i forgrunds-`ON_START` (`LifecycleStartEffect`), aldrig fra `Application.onCreate` (Android 12+ FGS-regel).
- **11. Risiko og kompleksitet:** Mellem kompleksitet. Tjek `DataSeederTest`, `TimerManagerTest` og `*StateSurvivalTest`.
- **12. Acceptkriterier:**
  - Nye `StateSurvivalTest`s verificerer overlevelse over `StateRestorationTester` / ny ViewModel med samme `SavedStateHandle` for `VolumeCockpit` åbne ark, `RenameDayDialog`, `AnalyticsViewModel` (periode + `×BW` + åbent ark), `PostSessionFlashScreen` og `TimerManager.totalSeconds`.
  - `DataSeederTest` verificerer, at fejl midt i program-seeding ruller hele transaktionen tilbage, så næste opstart seeder fuldt og rent.


---

### `AP-19` — Compose Recomposition- & Rendering-optimering (`Today`, `Haze` & Grafer + `E1rmSparkline` farvesynk)
- **1. Unikt opgave-ID:** `AP-19` *(Kilder: `R1-18`, `R1-20`, `R5-05`, `R5-06`, `R5-07`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `Today` (`ExerciseWorkoutCard`, `UnifiedSetRow`, `HorizontalPager`), `IronLogScaffold` + `BottomNavBar` (`Haze`-blur), `ProgressScreen` (`E1rmSparkline`), `ExerciseDetailSheet` (`InteractiveExerciseChart`) og `LogBodyweightSheet` (`BodyweightTrendSection`). Goldens: `progress-screen-dark.png`, `workout-active-*.png`.
- **4. Eksisterende problem:**
  1. `ExerciseWorkoutCard` (`ExerciseWorkoutCard.kt:200`) og hver `UnifiedSetRow` abonnerer individuelt på `activeInputFlow` — ét udfoldet 5-sæts kort starter **21 aktive `collectAsStateWithLifecycle`-coroutines**, og `HorizontalPager` monterer 5 hele dage samtidig (`beyondViewportPageCount = 2`, `WorkoutCalendarScreen.kt:238`).
  2. `IronLogScaffold.kt:552` aktiverer ubetinget `Modifier.hazeSource(hazeState)` på hele `NavHost` (også når `BottomNavBar` er skjult eller på `Today`, hvor `hazeEffect` ikke engang bruges!), `BottomNavBar` bruger `BoxWithConstraints` (subcomposition), og API < 31 fallback bruger for lav alpha (`0.94f`).
  3. `InteractiveExerciseChart` (`ExerciseDetailSheet.kt:439`) og `BodyweightTrendSection` (`LogBodyweightSheet.kt:660`) genopbygger `Path` og `Brush.verticalGradient` på **hver eneste touch-scrub frame** i rå `Canvas`.
  4. `E1rmSparkline` (`ProgressScreenComponents.kt:559-566`) bruger allerede `drawWithCache`, men farver alligevel `Bench Press (+3 kg)` og `Back Squat (+7 kg)` fladt **grå** (`outline`) i `progress-screen-dark.png`, fordi `isFlat` styres af `E1rmTrendCalculator`'s halvdel-mod-halvdel støjbånd i stedet for det faktisk viste endpoint-delta (`last - first`).
- **5. Anbefalet ændring:** Hoist `activeInputFlow`-collectoren til toppen af `WorkoutSessionScreen` (én collector pr. dag i stedet for 21 pr. kort), sænk `beyondViewportPageCount` til `1`, aktivér kun `Modifier.hazeSource` når `showBottomBar && hazeActive`, fjern `BoxWithConstraints` i `BottomNavBar` (erstat med `Modifier.layout` / `onSizeChanged`), flyt `Path`/`Brush`-bygning i `InteractiveExerciseChart` og `BodyweightTrendSection` til `Modifier.drawWithCache`, og synkronisér `E1rmSparkline`-farven direkte med rækkens viste delta-fortegn (`deltaKg > 0 -> tertiary`, `deltaKg < 0 -> error`, `deltaKg == 0 -> outline`).
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Visuelt løft på `Progress`:** Enhver løfterække med positivt vist delta (`+3 kg`, `+7 kg`, `+0.5 kg`) tegner nu en sprød grøn (`tertiary`) sparkline med blød `tertiary.copy(alpha = 0.16f)` bundgradient, negativt delta bruger dæmpet `error`, og kun `0 kg` / `< 2 datapunkter` tegnes neutralt i `outline`.
  - **Oplevet 120 Hz glathed:** Touch-scrubbing hen over 50+ datapunkter i `ExerciseDetailSheet` og `LogBodyweightSheet` flytter kun den lodrette markørlinje og valgte prik i `onDrawBehind` (0 heap-allokeringer pr. frame). På ældre Android 9–11-telefoner (API 28–30) får `BottomNavBar` `surfaceContainer.copy(alpha = 0.98f)` med garanteret tekstkontrast.
- **7. Ønsket slutresultat:** Lavere CPU/GPU-forbrug under aktiv træning, nul GC-jank under graf-scrubbing og visuel overensstemmelse mellem `+X kg`-badge og sparkline-farve på `Progress`.
- **8. Relevante Kotlin-filer & Composables:** `ui/screens/training/log/WorkoutSessionScreen.kt`, `ui/screens/training/log/WorkoutCalendarScreen.kt:238`, `ui/screens/training/log/components/ExerciseWorkoutCard.kt:190-245`, `ui/screens/training/log/components/UnifiedSetRow.kt`, `nav/IronLogScaffold.kt:548-560`, `nav/ScaffoldBars.kt` (`BottomNavBar`), `ui/screens/analytics/ProgressScreenComponents.kt:540-595`, `ui/screens/analytics/ExerciseDetailSheet.kt:435-510`, `ui/screens/analytics/LogBodyweightSheet.kt:655-715`.
- **9. Navigation / State management:** `activeInput: ActiveCellInput?` sendes ned som værdi-prop (`activeSetId`, `activeField`) til det ene berørte kort/række via `@Immutable` sammenligning, så øvrige kort springer recomposition helt over.
- **10. Tekniske afhængigheder:** Ingen nye biblioteker.
- **11. Risiko og kompleksitet:** Mellem kompleksitet. Risiko: pas på at `beyondViewportPageCount = 1` stadig preloader i går/i morgen uden tom-frame ved hurtigt kalendertryk.
- **12. Acceptkriterier:**
  - Recomposition-tællertest i Compose UI-test bekræfter, at klik mellem `KG` og `REPS` i Kort A udløser **0 recompositions** i Kort B på samme skærm.
  - `progress-screen-dark.png` og `-light.png` viser grøn (`tertiary`) sparkline på rækker med `+3 kg` og `+7 kg`.
  - `InteractiveExerciseChart` og `BodyweightTrendSection` opretter 0 `Path()`/`Brush`-instanser inde i draw-lambdaen ved ændring af `scrubIndex`.

---

### `AP-20` — 100 % `Lucide`-ikonsystem & konsolidering af Dialoger, Bottom Sheets og Selection-rækker
- **1. Unikt opgave-ID:** `AP-20` *(Kilder: `R1-05`, `R1-08`, `R2-18`, `R3-13`, `R4-11`, `R5-11`, `R5-20`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `BottomNavDestination` (`Exercises`-fanen), 15+ skærme/komponenter med M2 `Icons.*`, 5 rå `AlertDialog`s (`RenameProgramDialog`, `RenameDayDialog`, `CustomDurationDialog`, `AiExport` info-dialoger), 4 duplikerede `DatePickerDialog`s, 18 bottom sheets (`IronLogSheetHeader`, `ExerciseNotesSheet`) og 5 forskellige picker-række-implementeringer. Goldens: `program-builder-rename-day-light.png`, `workout-notes-sheet-*.png`, `shell-nav-*.png`.
- **4. Eksisterende problem:**
  1. Appen blander `2.dp` afrundede `Lucide`-stregikoner med kantede M2 `Icons.Default.*`/`Icons.Outlined.*` — selv bundnavigationens `Exercises`-fane skifter ikonfamilie ved klik (`Lucide.Dumbbell` → `Icons.Filled.FitnessCenter` i `BottomNavDestination.kt:36-37`), og det tunge `compose-material-icons-extended`-artefakt trækkes ind.
  2. De 5 rå M3 `AlertDialog`s mangler `DialogShape`, `CardDefaultBorder` og hvid/mørk `DialogContainerColor` (`RenameDayDialog` bliver mudret grå i Light Mode og mangler auto-select, `singleLine` og disabled `Save` ved uændret navn).
  3. 4 identiske M3 `DatePickerDialog`-blokke er kopieret på tværs af appen.
  4. 5 forskellige picker-ark bruger hver sin kryds/radio/baggrunds-styling; `IronLogSheetHeader` bruger lilla-tonet `secondaryContainer` i stedet for neutral/primær ikonboks og mangler `semantics { heading() }`; `ExerciseNotesSheet` bruger `PrimaryTabRow` (eneste sted i appen) og mangler `×`-lukknap.
- **5. Anbefalet ændring:** Migrér samtlige resterende `Icons.*`-kald til `Lucide` (med tonal aktiv pille i `BottomNavBar` som udvalgt tilstandsmarkør) og fjern `material-icons-extended` fra `libs.versions.toml` / `app/build.gradle.kts`; indfør fælles `IronLogTextInputDialog`, `IronLogInfoDialog`, `IronLogDatePickerDialog` og `IronLogSelectableRow`; ret `IronLogSheetHeader`; og opgradér `ExerciseNotesSheet` til `IronLogSheetHeader` + `IronLogSegmentedControl`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Bundnavigation (`BottomNavBar`):** Alle 4 faner bruger konsekvent `Lucide` (`CalendarCheck`, `Dumbbell`, `TrendingUp`, `Layers`). Aktiv fane markeres af den tonale pille (`primaryContainer`), `primary`-ikonfarve og semibold label — aldrig et familieskift til M2 Filled.
  - **`IronLogTextInputDialog`:** Bygget på `IronLogDialogSurface` (`surfaceContainerLowest` i Light / `surfaceContainerHigh` i Dark + `1.dp CardDefaultBorder`, `20.dp` `DialogShape`), auto-fokus + `TextRange(0, text.length)` ved åbning, `singleLine = true`, `ImeAction.Done`, live karaktertæller ved behov og `Save` disabled når `trimmed.isEmpty() || trimmed == initialTrimmed`.
  - **`IronLogSelectableRow(selected, multiSelect, title, subtitle, badge, onClick)`:** Én taktil `52.dp` række i alle pickers — single-select viser `Role.RadioButton` med udfyldt `primary`-cirkel/check og `primary.copy(alpha = 0.08f)` række-tint; multi-select viser `Role.Checkbox` med afrundet `6.dp` checkboks.
  - **`ExerciseNotesSheet`:** Får standard `IronLogSheetHeader` med `×`-lukknap, `IronLogSegmentedControl` (`["Setup note (pinned)", "Session note"]`) i stedet for `PrimaryTabRow`, og `Save`-knap der gemmer kladden eksplicit (mens swipe-ned kasserer ugemte ændringer med bekræftelse hvis dirty).
- **7. Ønsket slutresultat:** Én sammenhængende visuel streg og komponentfamilie i hele appen + mindre APK-størrelse uden `material-icons-extended`.
- **8. Relevante Kotlin-filer & Gradle:** `gradle/libs.versions.toml`, `app/build.gradle.kts`, `nav/BottomNavDestination.kt:30-45`, `ui/components/IronLogModalDefaults.kt`, ny `ui/components/IronLogDialogs.kt`, ny `ui/components/IronLogSelectableRow.kt`, `ui/screens/training/log/components/ExerciseNotesSheet.kt`, `ui/screens/training/program/create/ProgramBuilderDayTabs.kt:547-595`, `TrainingProgramListScreen.kt:412-450`, `WorkoutCalendarScreen.kt`, `LogBodyweightSheet.kt`, `ProgressScreen.kt`.
- **9. Navigation / State management:** Ingen ruteændring.
- **10. Tekniske afhængigheder:** Tilføj `ICON-lucide-only` og `DIALOG-ironlog-only` i `gradle/design-rules.gradle.kts`.
- **11. Risiko og kompleksitet:** Mellem kompleksitet (mange små touchpoints, men lav logisk risiko).
- **12. Acceptkriterier:**
  - `androidx.compose.material:material-icons-extended` er fjernet fra `app/build.gradle.kts`, og `:app:checkDesignRules` fejler ved enhver import af `androidx.compose.material.icons`.
  - `program-builder-rename-day-light.png` viser hvid `DialogContainerColor` med `1.dp` kant og markeret tekst.
  - `workout-notes-sheet-dark.png` viser `IronLogSegmentedControl` og `×`-lukknap.

---

### `AP-21` — Tilgængelighed: TalkBack-scrubbing, Switch Access, `48dp` Touch Targets, IME-scroll i sheets & `1.3×`/`2.0×` Font-skalering
- **1. Unikt opgave-ID:** `AP-21` *(Kilder: `R2-14`, `R2-15`, `R4-03`, `R4-05`, `R4-06`, `R4-08`, `R4-09`, `R4-10`, `R4-11`, `R4-19`, `R5-20`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `Theme.kt` (`ironLogScaleIndependentFloor`), `IronLogSegmentedControl` (`"kg | ×BW"`), `DateStrip`, `InteractiveExerciseChart`, `BodyweightTrendSection`, `CycleStrip`, `UnifiedSetRow` (aktiv + historisk), 5 kort med indlejrede clickables og alle 18 `ModalBottomSheet`s. Goldens: `shell-progress-2x-dark.png`, `workout-calendar-*.png`.
- **4. Eksisterende problem:**
  1. `ironLogScaleIndependentFloor` krymper skaleret tekst tilbage ved `2.0×`, så `"kg"` og `"×BW"` i samme segmentkontrol får vildt forskellig størrelse (`28dp` vs. `11dp` i `shell-progress-2x-dark.png`), og `DateStrip` forkorter `"Today"` kryptisk til `"Td"`.
  2. `InteractiveExerciseChart` og `BodyweightTrendSection` er 100 % blinde for TalkBack (0 semantisk punkt-navigation).
  3. `CycleStrip` har `22.7dp` mål og tvinger Switch Access gennem **33 fokus-stops** for at nå dagens øvelser.
  4. Historiske/låste pas på `Today` udstiller **90 `"Button, disabled"`** fokus-stops i `UnifiedSetRow`, mens aktive `SwipeAdjustCell`s mangler semantiske `±step`-handlinger uden at åbne numpad.
  5. `IronLogSegmentedControl` (`36dp`), drag-handles (`32dp`) og filterchips (`32dp`) er under Androids `48×48dp` minimum, og 5 kort (`ProgramCard`, `ExerciseWorkoutCard`, `ExerciseSlotCard`, `BackupActionCard`, `ExerciseGridCard`) har indlejrede clickables uden `CustomAccessibilityAction`s.
  6. Flere `ModalBottomSheet`s mangler `verticalScroll` + `imePadding()`, så knapper skubbes ud af skærmen ved `2.0×` skrift + åbent tastatur.
- **5. Anbefalet ændring:** Fjern den baglæns krympning i `ironLogScaleIndependentFloor` og lås alle segmenter i `IronLogSegmentedControl` til samme fælles mål-fontstørrelse; erstat `"Td"` med centreret prik/ring + fuld `"Today"` i kontekst-headeren; tilføj `semantics { setProgress }` på begge grafer og på `CycleStrip`; hæv alle interaktive controls til `minimumInteractiveComponentSize()` (`48×48dp`); flet historiske `UnifiedSetRow`s til én læsbar række (`mergeDescendants = true`) og giv aktive celler `CustomAccessibilityAction`s (`+2.5 kg` / `−2.5 kg`, `+1 rep` / `−1 rep`); løft sekundære korthandlinger til `customActions`; og sikr `verticalScroll + imePadding` i alle sheets.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **TalkBack på Grafer & `CycleStrip`:** Fokus på `InteractiveExerciseChart` annoncerer `"Bench Press e1RM chart, Oct 1 to Dec 11, latest 107.5 kg (+7.5 kg). Swipe up or down to inspect sessions"`. Volume-taster / swipe op-ned flytter `scrubIndex` punkt for punkt og læser `"Nov 24: 105 kg (92.5 kg × 5)"`. `CycleStrip` samles til **én** `48dp`-høj `RangeInfo`-komponent (+ valgfri `"Expand weeks"`), hvilket reducerer 33 fokus-stops til **2**.
  - **Ensartet `IronLogSegmentedControl` ved `2.0×`:** Segmentrækken har `minHeight = 48.dp`. Hvis mindst ét segment ville overflowe på 1 linje ved `2.0×`, bruger *alle* segmenter i kontrollen samme nedskalerede trin (min `13.sp`) eller ombryder til fuldbredde stabling ved `fontScale >= 1.7f` og `> 2` segmenter.
  - **Historisk vs. aktiv `UnifiedSetRow`:** Når `!isEditable`, sættes `clearAndSetSemantics { contentDescription = "Set 1: 100 kilograms for 5 reps at RPE 8, completed" }` — 1 rent stop pr. sæt i stedet for 6 disabled knapper!
- **7. Ønsket slutresultat:** Fuld WCAG 2.1 AA og Android Accessibility Scanner-overholdelse uden `48dp`-advarsler, fokus-fælder eller skæve `2.0×`-labels.
- **8. Relevante Kotlin-filer & Composables:** `ui/theme/Theme.kt` (`ironLogScaleIndependentFloor`), `ui/components/IronLogSegmentedControl.kt`, `ui/components/IronLogModalDefaults.kt`, `ui/screens/training/log/components/DateStrip.kt`, `CycleStrip.kt`, `UnifiedSetRow.kt`, `SwipeAdjustCell.kt`, `ExerciseWorkoutCard.kt`, `ui/screens/analytics/ExerciseDetailSheet.kt`, `LogBodyweightSheet.kt`, `ui/screens/training/program/create/TrainingProgramListScreen.kt`, `ExerciseSlotCard.kt`.
- **9. Navigation / State management:** `scrubIndex` i graferne opdateres både af pointer-input og `SemanticsActions.SetProgress`.
- **10. Tekniske afhængigheder:** Ingen nye biblioteker.
- **11. Risiko og kompleksitet:** Mellem–Høj kompleksitet (kræver systematisk semantik-test på tværs af komponenter).
- **12. Acceptkriterier:**
  - Compose UI-semantiktest verificerer: (a) `performSemanticsAction(SemanticsActions.SetProgress)` flytter `scrubIndex` på `InteractiveExerciseChart` og `CycleStrip`; (b) låst `UnifiedSetRow` har præcis 1 semantisk knude med `0` disabled børn; (c) alle segmenter i `"kg | ×BW"` har identisk målt teksthøjde ved `fontScale = 2.0f`; (d) alle klikbare mål har touch bounds `>= 48.dp × 48.dp`.

---

## P2 – Mellem prioritet (`AP-22` – `AP-30`)

### `AP-22` — Monoton typografiskala i `Theme.kt` & ensrettede skærm-/sektion-headere
- **1. Unikt opgave-ID:** `AP-22` *(Kilder: `R1-07`)*
- **2. Prioritet:** `P2 – Mellem`
- **3. Berørt skærmbillede eller funktion:** `IronLogTypography` i `ui/theme/Theme.kt:203-265` og topbar/sektion-headere på tværs af skærme (bl.a. `EditExerciseScreen`, `SettingsScreen`, `BackupScreen`, `ProgressScreen`).
- **4. Eksisterende problem:** Typografiskalaen i `Theme.kt` er omvendt i toppen: `displayMedium` er `24.sp` — mindre end både `displaySmall` (`32.sp`) og `headlineLarge` (`28.sp`)! Desuden findes intet `14.sp` brødtekst-trin (`bodyLarge` er `15.sp`, mens `bodyMedium` hopper helt ned til `13.sp`), `titleMedium` (`16.sp` Medium `500`) adskiller sig for svagt fra `bodyLarge` (`15.sp` Normal `400`), og underskærme blander rå `TopAppBar` med `IronLogScreenHeader`.
- **5. Anbefalet ændring:** Ret `IronLogTypography` til en strengt faldende skala (`displayLarge 44.sp` → `displayMedium 34.sp` → `displaySmall 28.sp` → `headlineLarge 24.sp` → `headlineMedium 20.sp` → `headlineSmall 18.sp` → `titleLarge 18.sp/600` → `titleMedium 16.sp/600` → `titleSmall 14.sp/600` → `bodyLarge 15.sp/400` → `bodyMedium 14.sp/400` → `bodySmall 12.sp/400`), auditér de få `displayMedium`/`displaySmall`-kaldsteder så visuel intention bevares, og migrér `EditExerciseScreen` m.fl. til `IronLogScreenHeader`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Tydeligt 3-trins teksthierarki på kort:** Korttitel i `titleMedium` (`16.sp`, SemiBold `600`, `onSurface`), primær brødtekst/metadata i `bodyMedium` (`14.sp`, Regular `400`, `onSurfaceVariant`) og sekundære badges/tidsstempler i `labelSmall` (`11.sp`, Medium `500`, tabular nums på tal).
  - **Ensartet topbar:** Alle underskærme bruger `IronLogScreenHeader(title, subtitle, onBack, actions)` med `48dp` tilbageknap, `titleLarge` overskrift og konsistent `16.dp` horisontal margen.
- **7. Ønsket slutresultat:** Forudsigeligt, skarpt typografisk hierarki uden omvendte M3-tokens og med bedre læsbarhed i hjælpetekster og kortlister.
- **8. Relevante Kotlin-filer:** `ui/theme/Theme.kt:200-275`, `ui/components/IronLogScreenHeader.kt`, `ui/screens/training/exercises/library/EditExerciseScreen.kt`, samt kaldsteder for `displayMedium` / `displaySmall`.
- **9. Navigation / State management:** Ingen ændring.
- **10. Tekniske afhængigheder:** Skal koordineres med golden-opdatering, da `bodyMedium` (`13.sp → 14.sp`) og `titleMedium` (`500 → 600`) berører mange skærme positivt.
- **11. Risiko og kompleksitet:** Mellem kompleksitet. Risiko: tjek på `360dp` + `2.0×` at `14.sp` `bodyMedium` ikke klipper `maxLines = 1`-tekster uden `TextOverflow.Ellipsis`.
- **12. Acceptkriterier:**
  - Enhedstest på `IronLogTypography` asserter strengt `displayLarge.fontSize >= displayMedium.fontSize >= displaySmall.fontSize >= headlineLarge.fontSize >= headlineMedium.fontSize >= titleMedium.fontSize >= bodyLarge.fontSize >= bodyMedium.fontSize >= bodySmall.fontSize`.
  - `EditExerciseScreen` bruger `IronLogScreenHeader`.

---

### `AP-23` — Gennemskuelig Programstruktur, valgfri uperiodiseret visning & tydelige `Under band`-signaler i `VolumeCockpit`
- **1. Unikt opgave-ID:** `AP-23` *(Kilder: `R1-11`, `R2-08`)*
- **2. Prioritet:** `P2 – Mellem`
- **3. Berørt skærmbillede eller funktion:** `ProgramBuilderScreen` (programstruktur-overblik), `VolumeCockpitScreen`, `RotationVolumeBar` og `MuscleTargetEditorSheet`. Goldens: `volume-cockpit-dark.png`, `volume-cockpit-light.png`.
- **4. Eksisterende problem:**
  1. Nye og letøvede løftere forstår ikke sammenhængen mellem programmets `N` træningsdage, en fast 12-ugers blok-cyklus (`Accumulation -> Intensification -> Realization -> Deload`) og ugentligt muskelvolumen.
  2. I `VolumeCockpitScreen` bruger `Under band` (for få sæt, fx `Glutes 2.5 / target 4–12`) nøjagtig samme neutrale grå bjælkefarve som `In band` (optimalt volumen), så huller i programmet overses!
  3. Intern udvikler-jargon som `"saved on Save all"` og skiftende navne (`"Volume Cockpit"` vs. `"Muscle targets"` vs. `"Weekly sets"`) forvirrer brugeren, og `MuscleTargetEditorSheet` mangler `"Reset to defaults"`.
- **5. Anbefalet ændring:** Tilføj en kompakt program-strukturbjælke i `ProgramBuilderScreen` (`"4-day split · Weekly target: 4 sessions/wk · Periodization: Standard / Block-synced"`), giv `Under band` i `RotationVolumeBar` en tydelig hul/stiplet advarselsstil + `amber`/`secondary` underskuds-etiket (`"−1.5 sets"`), tilføj blok-skillelinjer i `CycleStrip`, rens intern tekstjargon, ensret terminologien til `"Weekly muscle volume"`, og tilføj `"Reset all to defaults"` i `MuscleTargetEditorSheet`. *(Bemærk: RD-R2-frosne domænefiler `BlockType.kt` og `ProgressionEngine.kt` røres **ikke** — uperiodiseret tilstand bruger eksisterende `DoubleProgression` uden `BlockSync`!).*
- **6. Konkrete UI/UX-løsningsforslag:**
  - **3 tydelige visuelle tilstande i `RotationVolumeBar` (farve + form + tekst):**
    - `Under target`: Dæmpet rav/sekundær fyldfarve + stiplet målområde-markør op til `minTarget` + badge `"2.5 / 4–12 (Low)"`.
    - `On target`: Rolig `primary` fyldfarve + lille `✓`-ikon ved målbåndet + `"10 / 8–16"`.
    - `Over target`: `error`/`tertiary`-advarsel over `maxTarget` + `"20 / 8–14 (+6 High)"`.
  - **`MuscleTargetEditorSheet`:** Klar forklaring øverst (`"Targets apply across all programs"`), menneskelige muskelnavne (`"Upper back"`, aldrig `"upper_back"`) og en sekundær `"Reset to defaults"`-knap med Undo.
- **7. Ønsket slutresultat:** Brugeren kan på 2 sekunder aflæse hvilke muskelgrupper der mangler sæt i programmet, og forstår programmets ugestruktur uden at ændre frossen progressionsmatematik.
- **8. Relevante Kotlin-filer:** `ui/screens/training/volume/VolumeCockpitScreen.kt`, `ui/screens/training/volume/RotationVolumeBar.kt`, `ui/screens/training/volume/MuscleTargetEditorSheet.kt`, `ui/screens/training/program/create/ProgramBuilderScreen.kt`, `ui/screens/training/log/components/CycleStrip.kt`.
- **9. Navigation / State management:** `MuscleTargetRepository.resetToDefaults()` eksponeres via `VolumeCockpitViewModel`.
- **10. Tekniske afhængigheder:** **0 ændringer i RD-R2-frosne filer** (`BlockType.kt`, `ProgressionEngine.kt`, `ProgressionStrategy.kt`).
- **11. Risiko og kompleksitet:** Mellem kompleksitet, lav domænerisiko.
- **12. Acceptkriterier:**
  - `volume-cockpit-dark.png` og `-light.png` skelner visuelt mellem `Under target`, `On target` (`✓`) og `Over target` både i farve, geometri og etiket.
  - `"Reset to defaults"` i `MuscleTargetEditorSheet` gendanner standardmål og bekræftes i ViewModel-test.

---

### `AP-24` — AI Coach Studio: 2-vejs Android-rundtur (`ACTION_SEND` + Sharesheet), modtagelse af delte svar & tydelig JSON-hjælp
- **1. Unikt opgave-ID:** `AP-24` *(Kilder: `R1-16`, `R2-11`, `R3-09`, `R3-11`, `R5-20`)*
- **2. Prioritet:** `P2 – Mellem`
- **3. Berørt skærmbillede eller funktion:** `AiExportScreen` (`Settings` → `AI Coach Studio`), `AiExportPlatformBridge` og `MainActivity`. Goldens: `ai-export-export-tab-*.png`, `ai-export-apply-tab-*.png`.
- **4. Eksisterende problem:**
  1. `"Open in ChatGPT"` og `"Open in Gemini"` sender kun en tom `ACTION_MAIN`-launcher-intent efter clipboard-kopiering (og forsøger at vise en in-app snackbar *efter* `startActivity`, hvor IronLog allerede er i baggrunden!), mens brugere af Claude, Perplexity eller Desktop-browser helt mangler en standard Android System Sharesheet-knap.
  2. På `Apply`-fanen er `"Analyze"` aktiv på et tomt tekstfelt og gør tilsyneladende intet, mens `"Paste & analyze"` er gemt som sekundær knap. Hvis AI'en svarer med ren prosa eller JSON uden `"actions"`, fejler parseren tavst eller med kryptisk syntaksfejl uden at tilbyde en opfølgningsprompt.
  3. `"Export CSV"` ligger malplaceret under en `"Open in…"`-sektion, og knapper/overskrifter blander Title Case og Sentence case.
- **5. Anbefalet ændring:** Skift AI-app-åbning til `Intent.ACTION_SEND` (`text/plain`, `EXTRA_TEXT = fullPrompt` + `ClipboardManager`-kopi som sikkerhedsnet), tilføj en primær `"Share prompt…"`-knap (`Intent.createChooser`), registrér et `ACTION_SEND` `text/plain` `<intent-filter>` på `MainActivity` (så brugeren kan dele svaret direkte *tilbage* fra ChatGPT/Claude/Gemini ind i IronLogs `Apply`-fane!), gør `"Paste from clipboard & analyze"` til primær CTA når feltet er tomt, og vis et hjælpsomt `"No program changes found"`-kort med 1-tryks `"Copy JSON format reminder"` når AI-svaret kun er tekst.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Trin 1 (`Export prompt`):**
    - Primær handling: `[Share to AI app…]` (åbner Android Sharesheet med prompt-preview) + direkte hurtig-chips `[ChatGPT]` `[Gemini]` `[Copy prompt]`.
    - Dataeksport flyttes til sin egen adskilte sektion nederst: `"Raw data export"` → `"Export workout log (.csv)"` via `FileProvider`.
  - **Trin 2 (`Apply AI response`):**
    - Når tekstfeltet er tomt: én tydelig primær knap `"Paste & analyze"` (+ mulighed for at dele tekst direkte fra AI-appen ind i IronLog).
    - Når JSON mangler `"actions"` / er ren tekst: gult vejledningskort `"The AI replied with text instead of an IronLog patch"` med knappen `"Copy follow-up prompt ('Output valid IronLog JSON')"`.
- **7. Ønsket slutresultat:** Friktionsfri 2-vejs rundtur mellem IronLog og enhver AI-assistent på Android uden tabte udklipsholder-trin eller tavse parserfejl.
- **8. Relevante Kotlin-filer & Manifest:** `AndroidManifest.xml`, `MainActivity.kt`, `ui/screens/aiexport/AiExportScreen.kt`, `ui/screens/aiexport/AiExportViewModel.kt`, `ui/screens/aiexport/AiExportPlatformBridge.kt`.
- **9. Navigation / State management:** `MainActivity` modtager indkommende `ACTION_SEND` (`text/plain`) hvis teksten ligner en AI-respons/JSON (eller åbner `Screen.AiExport(initialTab = APPLY, prefilledText = sharedText)`).
- **10. Tekniske afhængigheder:** Deler `FileProvider`-opsætning med `AP-31` for CSV-eksport.
- **11. Risiko og kompleksitet:** Mellem kompleksitet. Risiko: Begræns størrelsen på `EXTRA_TEXT` til `< 120 KB` (med automatisk fallback til clipboard + besked ved ekstremt store logs, så Binder `TransactionTooLargeException` aldrig kan opstå!).
- **12. Acceptkriterier:**
  - Enhedstest for `AiExportPlatformBridge` verificerer `ACTION_SEND` med `EXTRA_TEXT` samt automatisk clipboard-fallback når `prompt.encodeToByteArray().size > 120_000`.
  - Compose UI-test på `Apply`-fanen bekræfter, at `"Paste & analyze"` er primær CTA ved tomt felt, og at ren prosatekst viser `"Copy follow-up prompt"`.

---

### `AP-25` — Tydelig efterredigering af afsluttede pas & permanent genåbning af `PostSessionFlashScreen`
- **1. Unikt opgave-ID:** `AP-25` *(Kilder: `R2-12`, `R3-12`)*
- **2. Prioritet:** `P2 – Mellem`
- **3. Berørt skærmbillede eller funktion:** `Today` (`WorkoutCalendarScreen` / `WorkoutSessionScreen` på datoer med afsluttet træningspas) og `PostSessionFlashScreen`. Goldens: `workout-completed-*.png`, `post-session-flash-*.png`.
- **4. Eksisterende problem:**
  1. Når brugeren trykker `"Done"` på `PostSessionFlashScreen`, kan denne sessionsrapport (med PR-oversigt, volumen, varighed og CSV/delingskort) **aldrig åbnes igen**!
  2. På et afsluttet pas er sættene skrivebeskyttede, men tryk på en låst `KG`/`REPS`-celle giver **0 feedback**, og den eneste vej til redigering eller sessionsnoter er gemt bag et lille `⋮`-ikon i topbaren (som samtidig skubber `Settings`-tandhjulet frem og tilbage mellem datoer).
- **5. Anbefalet ændring:** Indsæt et fast, roligt `"Workout completed"`-resumékort øverst over øvelseslisten på afsluttede dage med direkte knapper til `[Summary]` (genåbner `PostSessionFlashScreen` for dette `workoutId`!) og `[Edit sets]`, vis en venlig `"Workout is locked"`-snackbar med `[Edit sets]`-handling hvis brugeren tapper på en låst sætcelle, og hold topbarens ikon-slots stabile på tværs af datoer.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Completed-kort øverst på færdig dag:** Kompakt `IndustrialSectionCard` med `Lucide.CircleCheck` (`tertiary`), `"Completed · 54m · 18 sets · 2 PRs"` samt to knapper: sekundær `[Edit]` og tonal `[View summary]`.
  - **Under aktiv efterredigering (`isEditingCompletedSession == true`):** Kortet skifter til tydelig redigeringsbjælke `"Editing completed workout"` med primær `[Done editing]`-knap (og `BackHandler` fra `AP-09`).
- **7. Ønsket slutresultat:** Brugeren kan altid gense eller dele sit træningsresumé fra i dag eller sidste måned og ved øjeblikkeligt hvordan et logget sæt rettes.
- **8. Relevante Kotlin-filer:** `ui/screens/training/log/WorkoutSessionScreen.kt`, `WorkoutSessionViewModel.kt`, `WorkoutCalendarScreen.kt`, `PostSessionFlashScreen.kt`, `data/repository/LoggingRepository.kt` (read-only genopbygning af `CompletedWorkoutReport` fra gemt `WorkoutLog`).
- **9. Navigation / State management:** `WorkoutSessionViewModel.openWorkoutSummary(workoutId)` indlæser rapportdata fra Room uden at genudløse progressions-writes (`RD-R2` `finishWorkout` kaldes **aldrig** ved genåbning!).
- **10. Tekniske afhængigheder:** **Vigtig RD-R2-grænse:** Genåbning af `PostSessionFlashScreen` må udelukkende læse eksisterende logdata — `WorkoutSessionFinish.finishWorkout` forbliver urørt.
- **11. Risiko og kompleksitet:** Lav–Mellem kompleksitet.
- **12. Acceptkriterier:**
  - Tap på `[View summary]` på et historisk afsluttet pas viser `PostSessionFlashScreen` med passets PR'er og sæt uden at mutere `ExerciseProgression` eller `ProgramProgress`.
  - Tap på en låst `KG`-celle viser snackbaren `"Workout completed — unlock to edit"` med fungerende `"Edit"`-handling.

---

### `AP-26` — `SettingsScreen` & `BackupScreen` visuel harmonisering, `Scaffold`-indpakning & dynamisk versionsfodnote
- **1. Unikt opgave-ID:** `AP-26` *(Kilder: `R1-16`, `R2-15`, `R4-13`, `R4-18`, `R5-12`)*
- **2. Prioritet:** `P2 – Mellem`
- **3. Berørt skærmbillede eller funktion:** `SettingsScreen` og `BackupScreen`. Goldens: `settings-screen-*.png`, `log-backup-*.png`.
- **4. Eksisterende problem:** `SettingsScreen` mangler `Scaffold`, bruger hardcoded `14.dp` hjørneradius (uden om `CardShape = 16.dp`), vælger tema med uens pills i stedet for `IronLogSegmentedControl`, og låser en fast `"IronLog v… · closed test"`-fodnote fast nederst uden for scroll-kolonnen (hvilket ved `1.3×`/`2.0×` stjæler skærmhøjde og skjuler `"AI Coach Studio"` under en umarkeret klippekant uden `scrollAwareFadeEdgesVertical`). På `BackupScreen` blandes badge-farver og ikoner mellem statuskortene.
- **5. Anbefalet ændring:** Pak `SettingsScreen` ind i `Scaffold` med `IronLogScreenHeader` og `scrollAwareFadeEdgesVertical`, skift alle kort til `IndustrialSectionCard` (`CardShape = 16.dp`), skift temavælgeren til `IronLogSegmentedControl` (`System | Light | Dark`), flyt versionsfodnoten ind som sidste element i scroll-kolonnen (med `BuildConfig.VERSION_NAME` og kun build-type-etiket i `debug`), og ensret ikon- og statusbadges på `BackupScreen`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Ren gruppering i `SettingsScreen`:** (1) *Appearance* (`IronLogSegmentedControl` for Theme), (2) *Rest Timer* (inkl. notifikationsstatus fra `AP-10`, `IronLogRestDurationMenu` fra `AP-07`, lyd/vibration-switches), (3) *Data & AI* (`Backup & Restore`-række med seneste backup-dato som undertitel + `AI Coach Studio`-række med chevron), (4) diskret centreret versionslinje i bunden af scroll-indholdet.
- **7. Ønsket slutresultat:** `Settings` og `Backup` matcher resten af IronLogs industrielle designsystem 100 % og klipper aldrig rækker ved stor skrift.
- **8. Relevante Kotlin-filer:** `ui/screens/settings/SettingsScreen.kt`, `ui/screens/backup/BackupScreen.kt`.
- **9. Navigation / State management:** `SettingsViewModel` kan vise seneste auto/manuel backup-tidsstempel som undertitel på `Backup & Restore`-rækken.
- **10. Tekniske afhængigheder:** Koordineres med `AP-05`, `AP-07`, `AP-10` og `AP-17`.
- **11. Risiko og kompleksitet:** Lav kompleksitet.
- **12. Acceptkriterier:**
  - `settings-screen-dark.png` og `-light.png` bruger `16.dp` `CardShape`, `IronLogSegmentedControl` og har ingen fastlåst bundfodnote uden for scroll-listen.
  - Ingen hardcoded `"closed test"`-tekst i release-builds.

---

### `AP-27` — `ProgramBuilder` header- & ny-program-polering + `EditExercise` & Biblioteks-detaljer (`e1RM`, favoritter & slettebeskyttelse)
- **1. Unikt opgave-ID:** `AP-27` *(Kilder: `R1-15`, `R2-13`, `R2-16`, `R5-20`)*
- **2. Prioritet:** `P2 – Mellem`
- **3. Berørt skærmbillede eller funktion:** `ProgramBuilderScreen` (header + tom tilstand), `TrainingProgramListScreen`, `ExerciseLibraryScreen` og `EditExerciseScreen`. Goldens: `program-builder-empty-*.png`, `exercise-library-*.png`, `edit-exercise-*.png`.
- **4. Eksisterende problem:**
  1. Oprettelse af nyt program starter med **0 dage** og viser to konkurrerende `+ Add day`-knapper samtidig (`program-builder-empty-dark.png`); programtitlen ligner statisk tekst uden redigerings-affordance; aktivt program mangler `Active`-badge og `⋮`-menu (`Duplicate` / `Delete`) inde i Builderen.
  2. Lange øvelsesnavne med brand efterlader et hængende `" ·"` ved linjeafkortning.
  3. `ExerciseLibraryScreen` viser ikke favorit-stjerne eller seneste `e1RM` på kortene, filter-rækken mangler horisontal scroll-fade, `EditExerciseScreen` bruger afvigende chip-/PR-badge-former, og sletning af en øvelse der indgår i aktive programmer eller har træningshistorik advarer ikke om konsekvensen (eller arkivering som sikkert alternativ).
- **5. Anbefalet ændring:** Opret automatisk `Day 1` ved `"+ Blank program"` (og vis kun én klar CTA hvis brugeren sletter sidste dag), tilføj `Lucide.Pencil`-affordance, `Active`-pille og `⋮`-handlingsmenu i Builderens header, sammensæt `"Øvelse · Brand"` som én samlet `AnnotatedString` med `Ellipsis` (ingen løs `" ·"`), vis `★` + seneste `e1RM` på bibliotekskort + `scrollAwareFadeEdgesHorizontal` på filterchips, ensret `EditExerciseScreen`-chips, og indfør en konsekvens-dialog (`Archive (keep history)` vs. `Remove from slots & delete`) ved sletning af brugte øvelser.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Bibliotekskort (`ExerciseGridCard` / listerække):** Viser øvelsesnavn, primær muskelchip, diskret `★`-ikon på favoritter (1-tap toggle eller via menu) samt `"e1RM 107.5 kg"` i højre kolonne for øvelser med historik.
  - **Sikker øvelsessletning:** Hvis øvelsen har `setCount > 0` eller `programSlotCount > 0`, viser `IronLogInfoDialog` det præcise antal (`"Used in 2 programs and 14 logged workouts"`) med anbefalet primær handling `"Hide / Archive exercise"` (bevarer al historik og grafer!) eller eksplicit sletning.
- **7. Ønsket slutresultat:** Hurtigere opstart af nye programmer, rigere overblik i øvelsesbiblioteket og nul utilsigtet ødelæggelse af historiske træningsdata.
- **8. Relevante Kotlin-filer:** `ui/screens/training/program/create/ProgramBuilderScreen.kt`, `ProgramBuilderViewModel.kt`, `ProgramBuilderExerciseCard.kt`, `ui/screens/training/exercises/library/ExerciseLibraryScreen.kt`, `ExerciseGridCard.kt`, `EditExerciseScreen.kt`, `data/repository/ExerciseRepository.kt`.
- **9. Navigation / State management:** Hvis brugeren bruger *Archive*, filtreres arkiverede øvelser ud af ny-udvælgelse, mens eksisterende historiske logs bevarer navnet intakt.
- **10. Tekniske afhængigheder:** Hvis `isArchived` tilføjes på `Exercise`-entiteten, laves én ren, testet Room-migration (`v45 -> v46` med `DEFAULT 0`).
- **11. Risiko og kompleksitet:** Mellem kompleksitet. Migration testes i `MigrationTest`.
- **12. Acceptkriterier:**
  - Nyt blankt program åbner direkte med `Day 1` klar til `+ Add exercise`.
  - Ingen kort viser et hængende `" ·"` ved lange navne.
  - Room `MigrationTest` verificerer evt. `isArchived`-kolonne uden datatab.

---

### `AP-28` — Ægte `@Serializable` NavHost-rute for `VolumeCockpit`, hurtige M3 Shared-Axis Transitions & typede `NavResults`
- **1. Unikt opgave-ID:** `AP-28` *(Kilder: `R5-13`, `R5-14`)*
- **2. Prioritet:** `P2 – Mellem`
- **3. Berørt skærmbillede eller funktion:** `IronLogNavHost`, `Screen`-ruter, `ProgramBuilderScreen` ↔ `VolumeCockpitScreen`, samt øvelsesoprettelse/retur mellem `ProgramBuilder` / `Today` og `EditExerciseScreen`.
- **4. Eksisterende problem:**
  1. `VolumeCockpitScreen` er ikke en NavHost-rute, men tegnes via et tidligt `if (showVolumeCockpit) { VolumeCockpitScreen(...); return }` inde i `ProgramBuilderScreen.kt:238`. Det afmonterer hele `ProgramBuilderScreen`s træ (så brugerens `LazyListState` scroll-position i et 8-øvelsers program nulstilles!) og skjuler ikke `BottomNavBar` konsistent via rutetabellen.
  2. `NavHost` har ingen definerede skærm-transitions (bruger Compose Navigations rå default crossfade), så hierarkiske push/pop-skift mangler rumlig retning.
  3. Returværdier mellem skærme bruger 8 rå strengnøgler i `SavedStateHandle`, `NavController` sendes direkte ind i skærm-composables, og nyoprettet øvelse fra Builderen matches via et skrøbeligt **3-sekunders `snapshotFlow`-navnegæt** (`withTimeoutOrNull(3_000L)`) i stedet for det oprettede `exerciseId: Long`!
- **5. Anbefalet ændring:** Udskil `Screen.VolumeCockpit(programId: Long)` som en ægte `@Serializable` destination i `IronLogNavHost` (med delt/scoped data eller repository-flow så Builderen bliver i backstacken med bevaret scroll), tilføj sprøde `180ms` M3 horisontale shared-axis push/pop-transitions på underskærme + fade-through på de 4 bundfaner (respekterende `motionEnabled()`), fjern direkte `NavController`-parametre fra skærme, og erstat det navnebaserede `snapshotFlow`-gæt med et typet `NavResult.CreatedExercise(val exerciseId: Long)`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Rumlig ro:** Skift mellem de 4 hovedfaner laver en `150ms` rolig fade-through; åbning af underskærme (`ProgramBuilder`, `VolumeCockpit`, `EditExercise`, `Backup`, `AiExport`) glider `24.dp` horisontalt ind med Predictive Back-understøttelse på vej ud — og er 0ms instant når OS *Remove animations* er slået til.
  - **Bevaret kontekst:** Når brugeren åbner `Volume Cockpit` fra bunden af `Day 3` og går tilbage, står `ProgramBuilderScreen` på præcis samme pixel-scrollposition.
- **7. Ønsket slutresultat:** Renere Compose Navigation-arkitektur, deterministisk ID-retur ved nyoprettede øvelser og naturlig Android-bevægelse mellem skærme.
- **8. Relevante Kotlin-filer:** `nav/Screen.kt`, `nav/IronLogNavHost.kt`, `nav/IronLogScaffold.kt`, ny `nav/NavResults.kt`, `ui/theme/Motion.kt`, `ui/screens/training/program/create/ProgramBuilderScreen.kt:235-260`, `ui/screens/training/exercises/library/EditExerciseScreen.kt`.
- **9. Navigation / State management:** `Screen.VolumeCockpit(programId: Long)` tilføjes i `routesWithoutBottomBar`. Hvis Builder har ugemte lokale slots, læser `VolumeCockpit` enten fra en parent-backstackEntry-scoped state-holder eller gemmer kladden forud.
- **10. Tekniske afhængigheder:** Koordineres med `AP-09` (Predictive Back) og `AP-14` (`ProgramBuilder` opdeling).
- **11. Risiko og kompleksitet:** Mellem kompleksitet. Pas på at ugemte slot-ændringer i Builderen stadig afspejles live i `VolumeCockpit` (løses ved at scope `ProgramDraftHolder` til `Screen.ProgramBuilder` backstack-entry!).
- **12. Acceptkriterier:**
  - Navigation-test bekræfter, at `ProgramBuilder` → `VolumeCockpit` → System Back bevarer både ugemte slot-ændringer OG `LazyListState.firstVisibleItemIndex`.
  - Oprettelse af ny øvelse fra Builderen returnerer eksakt `exerciseId: Long` uden `withTimeoutOrNull(3_000L)`-navnesøgning.

---

### `AP-29` — `LazyColumn` `key`/`contentType`-disciplin, fokus-sikre formularer & rolige Skeleton-overgange
- **1. Unikt opgave-ID:** `AP-29` *(Kilder: `R5-16`, `R5-17`)*
- **2. Prioritet:** `P2 – Mellem`
- **3. Berørt skærmbillede eller funktion:** `Today` (`WorkoutSessionScreen`), `ProgressScreen`, `BrandPicker`, `ProgramBuilderDayTabs`, `EditExerciseScreen`, `AiExportScreen`, `ExerciseLibraryScreen` (søgning) og `ui/components/Skeleton.kt`. Goldens: `*-loading-*.png`.
- **4. Eksisterende problem:**
  1. `WorkoutSessionScreen` giver både kollapsede (1-linjes) og fuldt udfoldede (5-sæts gitter) øvelseskort samme `contentType`, hvilket forringer `LazyColumn`s subcomposition-genbrug; flere andre lister mangler `contentType`.
  2. Korte formularskærme med tekstfelter (`EditExerciseScreen` og `AiExportScreen`) bruger `LazyColumn`, som kan afmontere et fokuseret `TextField` når brugeren scroller — hvilket øjeblikkeligt lukker Android-tastaturet og smider fokus!
  3. `SkeletonBox` tegner `1.dp` rammer på både ydre kort OG indre tekst-placeholders (støjende wireframe-look i Dark Mode), viser skeletons selv på `< 50ms` Room-opslag (blink), animerer alpha via recomposition i stedet for `graphicsLayer`, og `ExerciseLibraryScreen` skifter hele listen ud med skeletons under den `300ms` søge-debounce.
- **5. Anbefalet ændring:** Adskil `"exercise_expanded"` og `"exercise_collapsed"` `contentType` på `Today` og tilføj `contentType` på øvrige `LazyColumn`/`LazyRow`-items; konvertér de faste 4–7-sektions formularer i `EditExerciseScreen` og `AiExportScreen` fra `LazyColumn` til `Column(Modifier.verticalScroll(rememberScrollState()).imePadding())`; fjern `border` på indre tekst-`SkeletonBox`es, flyt puls-alpha til `Modifier.graphicsLayer { alpha = ... }`, indfør `150ms` visnings-delay på hurtige lokale loads, og behold eksisterende øvelsesliste synlig (med let dæmpning/søgeindikator) under `300ms` søge-debounce.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Rolig søgning i Biblioteket:** Når brugeren skriver `"ben"`, forbliver listen roligt stående i de `300ms` debouncen varer og opdaterer direkte til resultaterne med `animateItem()` — nul flimrende skeleton-skift ved hvert bogstav!
  - **Rolige skeletons ved reel ventetid (`> 150ms`):** Kun det ydre kort har `CardShape` + `CardDefaultBorder`; indre linjer er bløde tonale flader (`surfaceContainerHigh`) uden hårde `1.dp` boksrammer.
- **7. Ønsket slutresultat:** Hurtigere liste-genbrug, tastaturfokus der aldrig tabes under formularscroll, og en markant roligere visuel indlæsningsoplevelse.
- **8. Relevante Kotlin-filer:** `ui/components/Skeleton.kt`, `ui/screens/training/log/WorkoutSessionScreen.kt`, `ui/screens/training/exercises/library/EditExerciseScreen.kt`, `ExerciseLibraryScreen.kt`, `ui/screens/aiexport/AiExportScreen.kt`, `ui/screens/analytics/ProgressScreen.kt`, `ui/screens/training/program/create/ProgramBuilderDayTabs.kt`.
- **9. Navigation / State management:** `ExerciseLibraryViewModel` beholder `previousItems` under aktiv søge-debounce (`isFiltering = true`), så `items` kun er `null` ved allerførste DB-load.
- **10. Tekniske afhængigheder:** Ingen nye biblioteker.
- **11. Risiko og kompleksitet:** Lav–Mellem kompleksitet.
- **12. Acceptkriterier:**
  - Compose UI-test på `EditExerciseScreen` bekræfter, at fokus i `Exercise name`-feltet bevares når skærmen scrolles helt til bund og tilbage.
  - Indtastning i `ExerciseLibraryScreen` søgefelt viser 0 `SkeletonBox`-noder under `300ms` debounce når listen allerede er indlæst.

---

### `AP-30` — Semantisk finpudsning, farveblindheds-ikoner, `2.0×` `StatTile`-stabling & scrollbar tom-tilstand
- **1. Unikt opgave-ID:** `AP-30` *(Kilder: `R4-14`, `R4-15`, `R4-16`, `R4-17`, `R4-18`)*
- **2. Prioritet:** `P2 – Mellem`
- **3. Berørt skærmbillede eller funktion:** `MuscleTargetEditorSheet`, `RotationVolumeBar`, `ProgramBuilderDayTabs` (hviledage), `PostWorkoutSurveySheet`, `PostSessionFlashScreen` (`StatTile`-række) og `EmptyWorkoutContent` på `Today`. Goldens: `post-session-flash-*.png`, `workout-empty-*.png`.
- **4. Eksisterende problem:**
  1. I `MuscleTargetEditorSheet` er `Switch`-semantikken dobbelt-negativ (`"On, Hide chest"`) og læser rå enum-strenge som `"upper_back"`.
  2. Hviledage vs. træningsdage i `ProgramBuilderDayTabs` skelnes kun ved subtil tekstfarve og mangler tilgængelige `"Move day left / right"`-handlinger uden drag-and-drop.
  3. `PostWorkoutSurveySheet`s `1..5`-knapper annoncerer blot `"1"`..`"5"` uden skalaens poler (`"1 — Exhausted"` .. `"5 — Energized"`).
  4. På `PostSessionFlashScreen` klemmes 3 `StatTile`s på én række ved `≥ 1.5×` skrift og læses usammenhængende i TalkBack.
  5. `EmptyWorkoutContent` på `Today` mangler `verticalScroll`, så handlingsknapper klippes på lave skærme / `2.0×`.
- **5. Anbefalet ændring:** Ret `MuscleTargetEditorSheet`-switchen til positiv semantik (`"Show Upper back in Volume Cockpit"`, `checked = !isHidden`), tilføj `Lucide.Moon`-ikon på hviledags-tabs + `CustomAccessibilityAction`s (`"Move left"`, `"Move right"`), giv `1..5` survey-knapper fulde polaritets-labels, stabl `PostSessionFlashScreen` `StatTile`s vertikalt/2-kolonne ved `fontScale >= 1.5f` eller bredde `< 340.dp` med `semantics(mergeDescendants = true)`, og tilføj `verticalScroll(rememberScrollState())` på `EmptyWorkoutContent`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Hviledags-faner i Builderen:** Viser `Lucide.Moon` (`14.dp`) foran `"Rest"` / dagsnavnet, så farveblinde straks ser rytmen `Day 1 · Day 2 · ☾ Rest · Day 3`.
  - **`StatTile`s på `PostSessionFlashScreen`:** Ved standard skrift 3 kolonner; ved `fontScale >= 1.5f` stables kortene som fuldbredde nøglerækker (etiket til venstre, stor tabular værdi til højre), så `"12,450 kg"` aldrig tekst-ombrydes midt i tallet!
- **7. Ønsket slutresultat:** Tilgængelig skærmlæseroplevelse, farveuafhængig aflæsning og fejlfri tekstskalering på tom- og afslutningsskærme.
- **8. Relevante Kotlin-filer:** `ui/screens/training/volume/MuscleTargetEditorSheet.kt`, `ui/screens/training/program/create/ProgramBuilderDayTabs.kt`, `ui/screens/training/log/PostWorkoutSurveySheet.kt`, `PostSessionFlashScreen.kt`, `EmptyWorkoutContent.kt`.
- **9. Navigation / State management:** Ingen ruteændring.
- **10. Tekniske afhængigheder:** Koordineres med `AP-21` og `AP-23`.
- **11. Risiko og kompleksitet:** Lav–Mellem kompleksitet.
- **12. Acceptkriterier:**
  - Semantiktest bekræfter, at `MuscleTargetEditorSheet` aldrig eksponerer `_` i `contentDescription`, og at en synlig muskel annonceres som `"Show Upper back, On"`.
  - `PostSessionFlashScreen` ved `fontScale = 2.0f` har 0 tekst-ombrydninger inde i talværdier.

---

## P3 – Lav prioritet: Polering, delingskort & genveje (`AP-31` – `AP-32`)

### `AP-31` — Post-Session oplevelsesløft: Visuelt Shareable PR-kort, ægte `FileProvider` CSV, rolig ugefremrykning & hurtigt check-in
- **1. Unikt opgave-ID:** `AP-31` *(Kilder: `R1-13`, `R1-19`, `R2-19`, `R3-09`, `R3-20`)*
- **2. Prioritet:** `P3 – Lav`
- **3. Berørt skærmbillede eller funktion:** `PostSessionFlashScreen` og `PostWorkoutSurveySheet`. Goldens: `post-session-flash-*.png`, `post-workout-survey-*.png`.
- **4. Eksisterende problem:**
  1. `"Export CSV"` på `PostSessionFlashScreen` eksporterer slet ikke en `.csv`-fil, men deler blot en rå tekststreng uden filnavn eller `FileProvider`-URI! Samtidig mangler muligheden for at dele et visuelt trænings-/PR-kort til beskedapps eller sociale medier.
  2. Knappen `"Advance week early"` eksponeres lige efter ugens allerførste træningspas med for høj visuel vægt, hvilket frister brugere til uforvarende at springe resten af træningsugen over.
  3. `PostWorkoutSurveySheet` åbner med fokuseret blå kant på `Bodyweight`-feltet (selvom de fleste blot vil svare på 1–5-spørgsmålene eller springe over).
- **5. Anbefalet ændring:** Indfør en primær/sekundær `"Share workout card"`-knap, der renderer et skarpt `1080×1350` IronLog-resumékort (mørkt industrielt tema med dato, varighed, total sæt/tonnage og op til 4 PR-highlights; kropsvægt udeladt som standard for privatliv) via Compose `rememberGraphicsLayer().toImageBitmap()` til `cacheDir/shares/` og deler via `FileProvider` + `ClipData` thumbnail; ret `"Export CSV"` til en ægte `ironlog-workout-YYYY-MM-DD.csv` via samme `FileProvider`; vis kun `"Advance week early"` nedtonet (og med `"1 of 4 sessions completed this week"`-advarsel) når ugen er delvist gennemført; og fjern auto-fokus på `Bodyweight` ved åbning af `PostWorkoutSurveySheet`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Handlingsrække på `PostSessionFlashScreen`:** Primær `[Done]`, sekundær `[Share card]` (`Lucide.Share2`) og overflow/sekundær `[Export .csv]` + `[Log check-in]` (hvis survey blev sprunget over).
- **7. Ønsket slutresultat:** Delingsoplevelse på højde med moderne top-træningsapps, korrekt `.csv`-filhåndtering i Excel/Sheets og færre utilsigtede uge-spring.
- **8. Relevante Kotlin-filer & XML:** `AndroidManifest.xml` (`androidx.core.content.FileProvider`), ny `res/xml/file_paths.xml`, `ui/screens/training/log/PostSessionFlashScreen.kt`, ny `PostSessionShareCard.kt`, `PostWorkoutSurveySheet.kt`.
- **9. Navigation / State management:** Midlertidige filer i `cacheDir/shares/` ryddes op ved næste opstart/eksport.
- **10. Tekniske afhængigheder:** `FileProvider` er allerede en del af `androidx.core:core-ktx`.
- **11. Risiko og kompleksitet:** Mellem kompleksitet.
- **12. Acceptkriterier:**
  - Enhedstest verificerer at CSV-eksport opretter en `content://com.example.ironlog.fileprovider/shares/*.csv` URI med `FLAG_GRANT_READ_URI_PERMISSION` og `ClipData`.
  - Roborazzi-golden af `PostSessionShareCard` verificerer layout ved 0 PRs og 4 PRs uden personlig kropsvægt.

---

### `AP-32` — 100 % Reduced Motion-overholdelse & Android Launcher App Shortcuts
- **1. Unikt opgave-ID:** `AP-32` *(Kilder: `R3-16`, `R4-20`)*
- **2. Prioritet:** `P3 – Lav`
- **3. Berørt skærmbillede eller funktion:** `ui/theme/Motion.kt`, 12+ animerede komponenter (`RowChevron`, `CycleStrip`, `animateContentSize`, `AnimatedVisibility`, `SwipeAdjustCell`) og Android Hjemmeskærms long-press genveje (`res/xml/shortcuts.xml`).
- **4. Eksisterende problem:** Mens dele af appen tjekker `motionEnabled()`, kører 12+ steder (`RowChevron` rotation, `CycleStrip` puls/scroll, `animateContentSize` på kort og `AnimatedVisibility` på bannere) stadig fulde animationer selv når brugeren har aktiveret *Remove animations* (`ANIMATOR_DURATION_SCALE == 0f`) i Android Tilgængelighed. Desuden har app-ikonet på hjemmeskærmen ingen Android App Shortcuts til hurtig opstart i træningscenteret.
- **5. Anbefalet ændring:** Tilføj centraliserede hjælpere i `Motion.kt` (`ironLogAnimateFloatAsState`, `ironLogEnterTransition`, `ironLogExitTransition`, `Modifier.ironLogAnimateContentSize()`) der returnerer `snap()` / `EnterTransition.None` når `!motionEnabled()`, migrér de resterende 12+ kald, og tilføj `res/xml/shortcuts.xml` med 3 statiske launcher-genveje: **Today's Workout**, **Log Bodyweight** og **AI Coach Studio** (håndteret via `singleTop` deep-link extras i `MainActivity`).
- **6. Konkrete UI/UX-løsningsforslag:**
  - Long-press på IronLog-ikonet på Androids hjemmeskærm giver direkte 1-tryks adgang til `"Today's workout"`, `"Log bodyweight"` (åbner `Progress` med `LogBodyweightSheet` klar!) og `"AI Coach Studio"`.
- **7. Ønsket slutresultat:** Komplet respekt for bevægelsesfølsomme brugere og lynhurtig opstart direkte fra hjemmeskærmen.
- **8. Relevante Kotlin-filer & XML:** `ui/theme/Motion.kt`, `AndroidManifest.xml`, ny `res/xml/shortcuts.xml`, `MainActivity.kt`, samt de 12 animerede komponentfiler.
- **9. Navigation / State management:** `MainActivity` mapper `EXTRA_SHORTCUT_TARGET` (`"today"`, `"log_bodyweight"`, `"ai_coach"`) til `NavHost`.
- **10. Tekniske afhængigheder:** Bygger videre på `singleTop`-routingen i `AP-02`.
- **11. Risiko og kompleksitet:** Lav kompleksitet.
- **12. Acceptkriterier:**
  - Compose UI-test med `LocalMotionEnabled provides false` bekræfter `0ms` afvikling uden mellem-frames på kort-udfoldning og chevron-skift.
  - Intent-test på `MainActivity` verificerer routing for alle 3 app-shortcuts.

---

## P4 – Strategiske forbedringer & Nye UX-koncepter (`AP-33` – `AP-36`)

### `AP-33` — Fuldblods `Progress` Strength & Hypertrophy Dashboard (Volumen vs. Mål, Workload/Recovery & Session-links)
- **1. Unikt opgave-ID:** `AP-33` *(Kilder: `R1-18`, `R2-10`)*
- **2. Prioritet:** `P4 – Strategisk`
- **3. Berørt skærmbillede eller funktion:** `ProgressScreen` og `ExerciseDetailSheet`. Goldens: `progress-screen-*.png`, `progress-exercise-detail-*.png`.
- **4. Eksisterende problem:**
  1. `ProgressScreen` viser kun 3 små tal, kropsvægt og en flad liste af `e1RM`-rækker — der er **ingen opfølgning på muskelvolumen** (selvom brugeren sætter muskelmål i `Volume Cockpit`, kan man aldrig se sit *faktisk gennemførte* ugentlige sæt-volumen pr. muskelgruppe!).
  2. Data fra `PostWorkoutSurveySheet` (session-RPE, søvn, stress og ømhed) ender i et "sort hul" i databasen og vises ingen steder i brugergrænsefladen (kun i AI-eksporten!).
  3. Periodevælgeren mangler `Custom` datointerval, `ExerciseDetailSheet` mangler genvej til `Edit exercise`, og sessionshistorikken i detaljearket kan ikke klikkes for at hoppe til selve træningsdagen på `Today`.
- **5. Anbefalet ændring:** Udbyg `ProgressScreen` til et fokuseret, modulært træningsdashboard med: (1) Periodevælger inkl. `Custom` datointerval (`IronLogDateRangePickerSheet`), (2) 2×2 KPI Bento-grid (*Workouts*, *Hard Sets*, *Tonnage / PRs*, *Weekly Streak & Consistency strip*), (3) **Actual Weekly Muscle Volume vs. Target**-kort (sammenholder loggede hårde sæt pr. muskel i perioden med brugerens mål fra `MuscleTargetRepository`!), (4) **Recovery & Effort**-kort (når brugeren har logget check-ins: viser gennemsnitlig Session-RPE, Søvn og Restitution med advarsel ved faldende restitution + stigende RPE), samt (5) `Edit`-knap og klikbare `"Open session →"`-rækker i `ExerciseDetailSheet`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - ** Informationshierarki på `ProgressScreen`:**
    1. Header + Periodepiller (`4W | 12W | 6M | 1Y | All | Custom`).
    2. 2×2 KPI Bento-grid med kompakte uge-konsistens-prikker.
    3. *Strength Trends (e1RM)* med søg/muskelfilter, grøn/rød/neutral sparkline (`AP-19`) og `kg | ×BW`.
    4. *Muscle Volume (Logged vs. Target)* — top-muskler med komprimeret `RotationVolumeBar` + `"See all muscles"`.
    5. *Bodyweight & Check-in Recovery* (skjuler check-in-sektionen diskret indtil ≥1 survey er logget, så brugere der fravælger surveys aldrig ser et tomt kort).
- **7. Ønsket slutresultat:** Lukker feedback-sløjfen mellem planlagt volumen (`Volume Cockpit`), udført træning (`Today`), subjektiv restitution (`Survey`) og langsigtet styrkefremgang (`Progress`).
- **8. Relevante Kotlin-filer:** `ui/screens/analytics/ProgressScreen.kt`, `ProgressScreenComponents.kt`, `AnalyticsViewModel.kt`, `ExerciseDetailSheet.kt`, `domain/CompletedVolumeCalculator.kt` (ny ren domæneberegner der genbruger muskelvægtningen fra `VolumeCalculator`), `data/dao/WorkoutDao.kt`.
- **9. Navigation / State management:** Klik på en historisk session i `ExerciseDetailSheet` lukker arket og navigerer til `Screen.WorkoutUnified` med `selectedDate = sessionDate`.
- **10. Tekniske afhængigheder:** Genbruger samme primær/sekundær muskelkreditering som `VolumeCalculator` så planlagt vs. udført volumen bruger identisk matematik!
- **11. Risiko og kompleksitet:** Mellem–Høj kompleksitet. SQL/domæneaggregering køres på `ioDispatcher` med `distinctUntilChanged()`.
- **12. Acceptkriterier:**
  - Unit-tests for `CompletedVolumeCalculator` verificerer eksakt paritet med `VolumeCalculator` for primære (`1.0`) og sekundære (`0.5`) muskelbidrag på tværs af datointervaller.
  - Loggede `PostWorkoutSurvey`-svar vises i *Recovery & Effort*-kortet, og klik på en session i `ExerciseDetailSheet` åbner den pågældende dato på `Today`.

---

### `AP-34` — Foldable & Tablet Multi-Pane Arkitektur (`WindowSizeClass` & `NavigationRail`)
- **1. Unikt opgave-ID:** `AP-34` *(Kilder: `R3-14`, `R4-04`)*
- **2. Prioritet:** `P4 – Strategisk`
- **3. Berørt skærmbillede eller funktion:** `IronLogScaffold`, `BottomNavBar` / `NavigationRail` og de 5 primære skærme på foldables (fx Pixel Fold / Galaxy Z Fold ~`673–840dp` udfoldet) og Android-tablets (`≥ 840dp`).
- **4. Eksisterende problem:** IronLog har 0 `WindowSizeClass`- tilpasninger. På en udfoldet foldable eller tablet strækkes enkeltkolonnekort, knapper og `CustomNumpad` til hele `700–1280dp` bredde med enorme tomme flader, `BottomNavBar` bliver liggende i bunden (svær at nå med tommelfingrene på en bred enhed), og brugeren kan ikke se *Program Builder + Volume Cockpit* eller *Progress + Øvelsesgraf* side-om-side.
- **5. Anbefalet ændring:** Integrér `material3-adaptive` (`currentWindowAdaptiveInfo()`): skift automatisk `BottomNavBar` ud med en venstre `IronLogNavigationRail` ved `WindowWidthSizeClass.MEDIUM` / `EXPANDED` (`width >= 600.dp`), begræns enkeltkolonnesider (`Settings`, `Backup`, `EditExercise`) til en centreret `maxWidth = 640.dp` container, og aktiver 2-pane split-layouts på bred skærm (`>= 720.dp`).
- **6. Konkrete UI/UX-løsningsforslag:**
  - **4 højværdi 2-pane oplevelser på Foldable / Tablet (`width >= 720.dp`):**
    1. **`Today`:** Venstre pane (`55 %`) viser øvelseslisten og dato-striben; højre sticky pane (`45 %`, `maxWidth = 360.dp`) rummer aktiv `CustomNumpad`, hviletimer-detaljer og skiveberegner/øvelseshistorik — nul bund-sheet der dækker kortene!
    2. **`ProgramBuilder`:** Venstre pane (`58 %`) viser dag-tabs og `ExerciseSlotCard`s; højre pane (`42 %`) viser **live `VolumeCockpit`** der opdaterer muskelbjælkerne i realtid mens man tilføjer sæt!
    3. **`Progress` & `Exercises`:** Master-detail (`ListDetailPaneScaffold`), hvor klik på en øvelse åbner `ExerciseDetailPane` i højre kolonne i stedet for et modalt bottom sheet.
    4. **`AI Coach Studio`:** Venstre pane til *Prompt & Kontekst*, højre pane til *Paste, Diff & Apply*.
- **7. Ønsket slutresultat:** Førsteklasses storskærms- og foldable-oplevelse der opfylder Google Play Large Screen Tier 1-kvalitetskrav.
- **8. Relevante Kotlin-filer & Gradle:** `gradle/libs.versions.toml` (`androidx.compose.material3.adaptive`), `app/build.gradle.kts`, `nav/IronLogScaffold.kt`, ny `nav/IronLogNavigationRail.kt`, `ui/screens/training/log/WorkoutSessionScreen.kt`, `ui/screens/training/program/create/ProgramBuilderScreen.kt`, `ui/screens/analytics/ProgressScreen.kt`, `ui/screens/training/exercises/library/ExerciseLibraryScreen.kt`, `ui/screens/aiexport/AiExportScreen.kt`.
- **9. Navigation / State management:** `ExerciseDetailContent` og `VolumeCockpitContent` udskilles som pane-venlige composables, der både kan renderes i højre kolonne (`>= 720.dp`) og i `ModalBottomSheet` / egen rute på kompakt telefon (`< 720.dp`).
- **10. Tekniske afhængigheder:** Bygger oven på `AP-03` (landscape numpad) og `AP-28` (`VolumeCockpit`-rute).
- **11. Risiko og kompleksitet:** Høj kompleksitet. Udrulles inkrementelt: Trin 1 = `NavigationRail` + `maxWidth = 640.dp`; Trin 2 = 2-pane `Progress`/`Builder`/`Today`.
- **12. Acceptkriterier:**
  - Roborazzi-goldens på `width = 840dp, height = 900dp` (udfoldet foldable) og `1280×800dp` (tablet) viser `IronLogNavigationRail` til venstre, 0 fuldbredde-strukne formularer og 2-pane split på `ProgramBuilder` og `Progress`.

---

### `AP-35` — Interaktivt Lock-Screen Workout Cockpit (`"✓ Log Set"` fra låseskærm), Android 16 Live Updates & Glance Hjemmeskærms-widgets
- **1. Unikt opgave-ID:** `AP-35` *(Kilder: `R3-15`, `R3-17`)*
- **2. Prioritet:** `P4 – Strategisk`
- **3. Berørt skærmbillede eller funktion:** `WorkoutTimerService` / `WorkoutTimerActionReceiver` (låseskærmshandlinger) og 2 nye Jetpack Glance hjemmeskærms-widgets (`NextWorkoutWidget`, `BodyweightTrendWidget`).
- **4. Eksisterende problem:** Selv med en velfungerende hviletimer skal løfteren stadig låse telefonen op 20–25 gange pr. træning blot for at bekræfte et planlagt sæt (`100 kg × 5 @ 8`), der gik præcis som planlagt, og hjemmeskærmen tilbyder intet hurtigt blik på ugens træningsstatus eller morgenvægt.
- **5. Anbefalet ændring:** Tilføj en direkte `"✓ Log Set N (100×5)"`-handlingsknap på `"Rest over"`-notifikationen (og vis skiveopdeling pr. side, fx `"[20 + 15 + 2.5 kg/side]"`, i `BigTextStyle` under hvilen!), så brugeren kan logge et planlagt sæt direkte fra låseskærmen/headsettet og straks starte næste hviletimer uden at låse telefonen op! Forbered notifikationen til Android 16 `ProgressStyle` / Live Updates (`setRequestPromotedOngoing(true)` via versions-gate), og tilføj 2 lette offline Jetpack Glance widgets (*Next Workout & Weekly Sets* + *Bodyweight 7d Trend + `+`*).
- **6. Konkrete UI/UX-løsningsforslag:**
  - **0-oplåsnings sæt-flow på låseskærmen:**
    1. Sæt 1 logges i appen → 150s hvile starter. Låseskærmen viser `"Resting · Bench Press | Up next: Set 2 · 100 kg × 5 @ 8 [20+20 kg/side]"`.
    2. Ved `0:00` ringer/vibrerer `"Rest over — Bench Press"` med handlingerne: `[✓ Log 100×5]` · `[Adjust in app]` · `[+30s]`.
    3. Gik Sæt 2 som planlagt, trykker løfteren blot `[✓ Log 100×5]` på låseskærmen → `WorkoutTimerActionReceiver` gemmer sættet atomart via `LoggingRepository`, giver haptisk bekræftelse og starter straks hviletimeren for Sæt 3! Skal vægt/reps derimod ændres, åbner `[Adjust in app]` direkte `CustomNumpad` på Sæt 2.
  - **2 Glance Widgets:** Bruger IronLogs eget industrielle farveskema (med valgfri Material You dynamisk accent) og opdateres kun ved logget pas / logget kropsvægt (0 batteridræn i baggrunden).
- **7. Ønsket slutresultat:** Branchens hurtigste hands-free gym-flow på Android og daglig tilstedeværelse på hjemmeskærmen — fortsat 100 % offline og privat.
- **8. Relevante Kotlin-filer & Gradle:** `gradle/libs.versions.toml` (`androidx.glance:glance-appwidget`), `services/WorkoutTimerService.kt`, `services/WorkoutTimerActionReceiver.kt`, `domain/PlateCalculator.kt` (ren vægtskive-hjælper med indstillelig stangvægt `20 kg` / `15 kg` i Settings), ny pakke `ui/widgets/`.
- **9. Navigation / State management:** Lock-screen `"✓ Log Set"` skriver gennem præcis samme `LoggingRepository`-metode som UI'et, så `Room`-flows opdaterer `WorkoutSessionViewModel` øjeblikkeligt uden state-divergens.
- **10. Tekniske afhængigheder:** Bygger oven på `AP-02`. Kræver `android:exported="false"` på `BroadcastReceiver` + unikt `setId` + sæt-versionscheck så dobbelttryk er 100 % idempotent!
- **11. Risiko og kompleksitet:** Høj kompleksitet. Idempotens ved dobbeltklik på notifikationsknap skal sikres med `expectedSetState == UNLOGGED`-guard i Room-transaktionen.
- **12. Acceptkriterier:**
  - Integrationstest på `WorkoutTimerActionReceiver` verificerer, at `ACTION_LOG_PLANNED_SET` logger det planlagte sæt én gang (idempotent ved dobbeltkald) og starter næste sæts hviletimer (eller viser `"Exercise complete — open app"` efter sidste sæt).

---

### `AP-36` — Valgfri On-Device Health Connect-synkronisering & modulær UI/Domain/String-arkitektur
- **1. Unikt opgave-ID:** `AP-36` *(Kilder: `R3-13`, `R3-19`, `R5-19`)*
- **2. Prioritet:** `P4 – Strategisk`
- **3. Berørt skærmbillede eller funktion:** `SettingsScreen` / `LogBodyweightSheet` (valgfri Health Connect), ViewModel-/Repository-lagdeling, opdeling af megafiler (>800 linjer) og `res/values/strings.xml` + Android 13+ Per-App Language (`locales_config.xml`).
- **4. Eksisterende problem:**
  1. Løftere med smartvægt (Withings/Garmin) eller ur skal indtaste morgenvægt manuelt to steder for at holde `×BW`-grafer opdaterede, selvom Androids **Health Connect** gemmer disse data 100 % lokalt på telefonen uden internet-permission.
  2. Enkelte UI/ViewModel-klasser bryder lagdelingen ved at tage `Context` eller rå Room DAOs direkte (`AiExportViewModel`, `WorkoutPageLoader`, `RestTimerPlatformController`), og 8 filer overstiger 800–1.350 linjer (`ProgramBuilderViewModel.kt`, `WorkoutSessionScreen.kt`, `AiExportScreen.kt` m.fl.).
  3. Over 95 % af UI-teksterne er hardcodede engelske Kotlin-strenge uden `strings.xml` eller `UiText`-abstraktion, hvilket låser brugere ude fra Androids native Per-App Language-vælger.
- **5. Anbefalet ændring:**
  1. Tilføj et **100 % opt-in, lokalt Health Connect-modul** (`androidx.health.connect:connect-client` — fortsat **0 `INTERNET`-permission** i Manifestet!) med granulære toggles for *Import morning bodyweight*, *Import sleep duration (pre-fills check-in)* og *Write completed strength sessions*.
  2. Udskil `AiExportRepository` og `PlatformBridge`-interfaces så 0 ViewModels refererer til `android.content.Context` eller `data.dao.*`, og split de resterende >800-linjers UI/ViewModel-filer i fokuserede underfiler (<500 linjer).
  3. Ekstrahér brugervendte strenge til `res/values/strings.xml` + `UiText` i ViewModels og aktivér `android:localeConfig="@xml/locales_config"` (med Engelsk som baseline + forberedt til Dansk m.fl. — eksportformater som CSV-headere og AI JSON-skema holdes altid på `Locale.US` engelsk!).
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Health Connect i `Settings -> Data & AI`:** Tydelig privatlivs-etiket `"100% on-device via Android Health Connect · IronLog has no internet permission"`. Når slået til, importeres seneste morgenvægt automatisk ved app-åbning med en lille `"Synced from Health Connect"`-etiket i `LogBodyweightSheet`.
- **7. Ønsket slutresultat:** Automatisk kropsvægts- og søvn-kontekst uden sky-afhængighed, krystalren testbar MVVM-arkitektur og understøttelse af Androids systemsprog-indstillinger.
- **8. Relevante Kotlin-filer & XML:** `gradle/libs.versions.toml`, `AndroidManifest.xml`, `res/xml/locales_config.xml`, `res/values/strings.xml`, ny `data/health/HealthConnectSyncManager.kt`, `ui/screens/aiexport/AiExportViewModel.kt`, `ui/screens/training/log/WorkoutPageLoader.kt`, `ui/common/UiText.kt`.
- **9. Navigation / State management:** Health Connect permission-launcher håndteres kun ved aktivt bruger-tilvalg i `SettingsScreen`.
- **10. Tekniske afhængigheder:** **Privatlivsgaranti:** `AndroidManifest.xml` må fortsat **aldrig** tilføje `android.permission.INTERNET` — en CI/unit-test asserter at `INTERNET` ikke findes i merged manifest!
- **11. Risiko og kompleksitet:** Høj kompleksitet (bør opdeles i 3 uafhængige del-leverancer: Arkitektur/Fil-split → `UiText`/`strings.xml` → Health Connect).
- **12. Acceptkriterier:**
  - Arkitektur-gate asserter: (a) 0 imports af `android.content.Context` eller `com.example.mymenuapp.data.dao.*` i `*ViewModel.kt`; (b) 0 Kotlin-kildekodedokumenter `> 800` linjer; (c) 0 `android.permission.INTERNET` i `AndroidManifest.xml`.
  - Health Connect-enhedstest med fake `HealthConnectClient` verificerer korrekt deduplikering af kropsvægtsmålinger pr. kalenderdag.

---

## Tværgående sikring af ensartethed på tværs af hele applikationen

For at forhindre at forbedringer på én skærm skaber inkonsistens på en anden, håndhæves sammenhængen maskinelt gennem 4 fælles mekanismer:

1. **Én autoritativ komponent- og token-pakke (`ui/theme/` & `ui/components/`):**
   - **Overflader & kanter (`AP-04`, `AP-05`):** Monoton `surfaceContainer`-rampe i både Dark og Light Mode, `CardShape = 16.dp`, `groupedVerticalItemShape(index, count)` (`16.dp` ydre / `8.dp` indre) og obligatorisk `1.dp CardDefaultBorder` på alle kort og `ControlOutline` på alle åbne inputfelter.
   - **Dialoger, Sheets & Snackbars (`AP-06`, `AP-20`):** Kun `IronLogTextInputDialog`, `IronLogInfoDialog`, `IronLogDatePickerDialog`, `IronLogSheetHeader`, `IronLogSelectableRow` og `IronLogSnackbarHost` (løftet til `IronLogScaffold`).
   - **Typografi, Ikoner & Bevægelse (`AP-20`, `AP-22`, `AP-32`):** Monoton `IronLogTypography`-skala, 100 % `Lucide`-ikoner og `motionEnabled()`-styrede transitions i `Motion.kt`.
2. **Udvidelse af den kompileringsfaste `:app:checkDesignRules`-gate (`gradle/design-rules.gradle.kts`):**
   - Eksisterende regler (`K13-fontsize`, `K-color-literal`, `HAPTIC-role`, `GRID-4dp`) suppleres med 4 nye nul-tolerance-regler:
     - `ICON-lucide-only`: Forbyder `androidx.compose.material.icons` i hele `app/src/main/`.
     - `DIALOG-ironlog-only`: Forbyder rå `AlertDialog(` og `DatePickerDialog(` uden for `ui/components/IronLogDialogs.kt`.
     - `SNACKBAR-ironlog-only`: Forbyder rå `Snackbar(` og `SnackbarHost(` uden for `ui/components/IronLogSnackbar.kt`.
     - `SHAPE-tokens-only`: Forbyder hardcoded `RoundedCornerShape(\d+\.dp)` uden for `ui/theme/` (med ratchet-baseline under nedbringelse til `0`).
3. **Golden-matrix på tværs af tilstande, temaer, skriftstørrelser og formfaktorer:**
   - Hver kritisk og høj-prioritets UI-ændring dækkes af Roborazzi-goldens i både **Dark Mode** og **Light Mode**, ved **`1.0×` og `2.0×` fontScale**, samt nye adaptive viewport-goldens for **Landscape (`800×360dp`)**, **Kompakt (`360×640dp`)** og **Foldable/Tablet (`840×900dp`)**.
4. **Kontrast- og tilgængelighedskontrakt (`ui-measure` + Compose Semantics):**
   - Alle nye eller justerede tokenpar verificeres matematisk med `uimeasure.py` (`≥ 4.5:1` brødtekst, `≥ 3.0:1` interaktive grænser/ikoner), og fælles komponenter testes for `>= 48.dp × 48.dp` touch bounds samt fuld TalkBack/Switch Access-semantik.
