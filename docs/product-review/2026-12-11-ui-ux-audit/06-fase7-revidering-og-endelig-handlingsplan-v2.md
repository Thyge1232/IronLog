# FASE 7 – Revidering af Handlingsplan (`v2` efter Uafhængigt Hold 2-Review)

**Dato:** 2026-12-12  
**Kodebase-reference:** `main` @ `6855ab1c` (`com.example.ironlog` / namespace `com.example.mymenuapp`, Room v45, 355 Roborazzi-goldens)  
**Revideringsgrundlag:** Samtlige **63 uafhængige Hold 2-fund** (`QA1-01..15`, `QA2-01..16`, `QA3-01..16`, `QA4-01..16`) verificeret mod [03-fase4-samlet-analyse-og-prioritering.md](file:///e:/Ironlog/docs/product-review/2026-12-11-ui-ux-audit/03-fase4-samlet-analyse-og-prioritering.md), [04-fase5-detaljeret-handlingsplan-v1.md](file:///e:/Ironlog/docs/product-review/2026-12-11-ui-ux-audit/04-fase5-detaljeret-handlingsplan-v1.md), [owner_decisions.md](file:///e:/Ironlog/docs/redesign/owner_decisions.md), [START-HER.md](file:///e:/Ironlog/docs/START-HER.md) og [PROJEKTKORT.md](file:///e:/Ironlog/docs/arkitektur/PROJEKTKORT.md).  
**Omfang:** 100 % sporbarhed for alle **63/63** Hold 2-fund + komplet revideret specifikation **`AP-01` – `AP-39`** (40 delopgaver inkl. `AP-35a`/`AP-35b`, alle med 12 felter udfyldt, **`🟢 [Fri bane]`** / **`🟠 [Udfordrer #XX / RD-R2]`** og eksekveringsbølge pr. opgave).  
**Ejer-Interview-Status (`2026-12-12`, [owner_decisions.md](file:///e:/Ironlog/docs/redesign/owner_decisions.md) `#145`):** Samtlige 9 `🟠`-interviewpunkter er afgjort af ejer — **8** anbefalede valg godkendt (`AP-03, 07, 12×2, 13, 14, 19, 38` Alt A), mens **`AP-39`** (oprindeligt supersets/pause-retur) efter ejerens ønske er **erstattet af automatisk post-Peak vægt-reset (`−10 %` justerbar) for `STRAIGHT_SETS`** (`P2`, `Bølge 4B`), med **0 åbne `RD-R2`-undtagelser**.

---

## 1. Komplet Behandlingsmatrix for alle 63 Hold 2-fund (`QA1`–`QA4`)

Hvert eneste Hold 2-fund har sin egen række. Ved uenighed mellem QA-reviewere er den teknisk sikreste løsning, der bevarer eksisterende datakontrakter (`RD-R1`/`RD-R2`), `owner_decisions.md` og `360dp`/`2.0×`-pladsbudgettet, valgt og begrundet eksplicit.

### Hold 2 — `QA1` (Visuelt Design, Pladsbudget & Golden-dækning: `QA1-01` – `QA1-15`)

| QA-ID | Berørt AP/Emne | Dom | Mål-ID i v2 | Konkret begrundelse og ændring |
|---|---|---|---|---|
| **QA1-01** | `AP-13` (`PREV`-kolonne & `"Log set ✓"`/`"Done"` på `360dp`) | **ÆNDRET** | `AP-13` | `PREV`-kolonne som 6. kolonne på `360dp` klemmer `KG/REPS/RPE` til `25–34dp` (`<48dp`). Droppet på telefoner `<600.dp`; erstattes af 1-tap kopierbar mikro-linje/chip under ulogget sætrække. `"Log set ✓"` (9 tegn) forkortes til `"Log ✓"` (maks 5 tegn), og ekstra `"Done"` i `NumpadEchoStrip` udgår (samme linje som `QA2-10`, `QA3-10`, `QA4-03`). |
| **QA1-02** | `AP-04` (`surfaceContainer` på 20+ kort, `IndustrialStepperButton`, `WARNING`-tint) | **INDARBEJDET** | `AP-04`, `Bølge 0b` | `CardContainer` (`#FFFFFF` Light / `#1C2026` Dark) defineres i [Theme.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt) og udrulles på alle 20+ kort inkl. `BottomNavBar` i samme commit som `#EEF2F6` `surfaceContainer`. `IndustrialStepperButton` får `standalone: Boolean = false`, og `Theme.kt:485` returnerer `WarningContainerLight` (`#FFE08A`, `4.60:1`). |
| **QA1-03** | `AP-22` (`displayMedium` `34.sp`, `robotoFlex` `400/600`) | **INDARBEJDET** | `AP-22`, `Bølge 0b` | `IronLogActiveCellValue` (`24.sp`), `IronLogNumpadDigit` (`24.sp`), `IronLogHeroValue` (`24.sp`) og `IronLogTimerValue` (`36.sp`) frikobles fra M3 `displayLarge/displayMedium` *før* skalaen gøres monoton (`36/32/28/24/22/20/18/16/15/14/12.sp`). `robotoFlex()` beholder vægte `500/650/800` (eller registrerer eksplicit `400` hvis `bodyLarge/Medium` sænkes — vælger `500/650/800` for fuld [DESIGN.md](file:///e:/Ironlog/DESIGN.md)-trofasthed, jf. `QA2-09`). |
| **QA1-04** | `AP-14` (Inline `ExerciseSlotCard` + `310dp` top-chrome på `640dp`) | **ÆNDRET** | `AP-14` | Uenighed/spænding mellem `QA1-04` (kollaps header/volume eller inline keypad i sheet) og `QA4-04`/`QA2-13` (inline-kort uden sheet-karrusel): Valgt **kombination af `QA1-04` A + `QA4-04` + `QA2-13`**: ved inline redigering i Builder (`expandedSlotUiKey != null && activeInput != null`) kollapses `ProgramBuilderHeader` (navnefelt) og `VolumeRotationCard` automatisk til kompakt `56dp`-titelrække + hver inputcelle har `BringIntoViewRequester`, hvilket frigør `~250–390dp` over `CustomNumpad` også på `640dp`-telefoner! (Alternativet med integreret keypad i `ExerciseSlotEditSheet` bevares som interview-option under `#5/76`). |
| **QA1-05** | `AP-03` / `AP-12` (`Today` `2×`/`640dp` topbar-trunkering & kolonneheadere) | **INDARBEJDET** | `AP-03`, `AP-12` | `WorkoutLogTopBar` holder `"Today"`-titlen og viser ved `fontScale >= 1.3f` maks 2 punkter (`"Lower · Wk 3"`, `maxLines = 2`). Kortets target+preset-linje får `FlowRow`/`maxLines = 2` ved `>= 1.3f`. På `640dp` begrænses `BringIntoView`-scroll så `SET / KG / REPS / RPE`-headeren forbliver synlig over sæt 1–3. |
| **QA1-06** | `AP-12` / `AP-30` (`k1-musclebar-360dp` højre kantklipning) | **INDARBEJDET** | `AP-12`, `AP-30` | `RotationVolumeBar` (`WorkoutCalendarComponents.kt:375-432`) ændres fra punktsepareret tekstlinje til kompakte tonale chips (`"Chest 2/8"`, `"✓ Triceps 4/4"`) med `6.dp` mellemrum og `12.dp` end-padding efter sidste chip, så intet tal klippes i højre `24.dp` fade-zone. |
| **QA1-07** | `AP-03` / `AP-16` (`ExerciseFilterBar` klip, `43%` `FlowRow` & flydende ★) | **INDARBEJDET** | `AP-03`, `AP-16`, `AP-27` | Dropdown-labels forkortes til `"Muscle ▾"` og `"Equipment ▾"` (så `"Favorites"` + `"Recent"` ikke klippes på `360dp`). `ExerciseFilterBar` + søgefelt flyttes ind som scrollbare `item`s øverst i `LazyColumn` (`43%`-tabet ved `>=1.3×` fjernes). `ExerciseTitleWithFavorite` omskrives med `buildAnnotatedString` + `appendInlineContent("fav")` så ★ altid følger sidste ord ved 2-linjers ombrydning. |
| **QA1-08** | `AP-19` / `AP-33` (3-kolonne `WholeBodyStats` & `Haze` grumser `2×`) | **INDARBEJDET** | `AP-19`, `AP-33` | `WholeBodyStats` ændres til **2×2 grid** (`Sessions`, `Hard sets`, `Bodyweight +`, 4. flise `Avg RPE` / `Streak` fra `AP-33` med `>= 24dp` affordance). `BottomNavHazeOverlayAlpha` hæves til `0.94f` (og `0.98f` opak når `!useHaze`). |
| **QA1-09** | `AP-08` / `AP-24` (`AiExport` `2×` statuskollision, tomme chips & bundklip) | **INDARBEJDET** | `AP-08`, `AP-24` | `PromptStatusRow` får `Arrangement.spacedBy(12.dp)` (og vertikalt skift / skjult `"View full prompt >"` ved tom prompt jf. `QA3-09`). `Custom` markeres tydeligt (eller som 5. segment/aktiv pille så `4W | 12W | 6M | 1Y` aldrig står helt tomme), og `scrollAwareFadeEdgesVertical` + bundpadding påføres `AiExportScreen`s `LazyColumn`. |
| **QA1-10** | `AP-05` (11 oversete `RoundedCornerShape`-steder) | **INDARBEJDET** | `AP-05`, `Bølge 0b` | `AP-05` opprioriteres til **`P0`** (`QA4-12`) og udvides til at migrere samtlige 11+ oversete steder (`DayChipShape 24.dp -> PillShape`, `MuscleTargetEditorSheet`/`PostWorkoutSurveySheet 24/6.dp -> 16/8.dp`, `Skeleton 14/4/2.dp -> InputShape/ActionShape/PillShape`, `DateStrip 12.dp -> ActionShape`, `50% -> PillShape`). `SHAPE-tokens-only` forbyder alle disse i `ShapeTokenUsageTest`. |
| **QA1-11** | `AP-21` / `AP-27` (`ProgramCard` ugestreng & klemt `Active`-chip) | **INDARBEJDET** | `AP-27` | Aktive og inaktive programkort ensrettes til `"Accumulation · Week 1 of 4"` (+ valgfri `"· Trained today"` / `"· 3d ago"`). `"ACTIVE"` flyttes til overline-chip over programtitlen (fuld bredde på 1 linje), og `[Activate]` skilles fra kortets klikflade (løser også nested clickables i `AP-21`). |
| **QA1-12** | `AP-04` / `AP-21` (`DateStrip` `isPartial` `◠` & `isMissed` `1.26:1`) | **INDARBEJDET** | `AP-04` | `DateStrip.kt:272-304` erstatter `isPartial`s øvre bue `◠` med en genkendelig **halvfyldt cirkel / udfyldt `6dp`-prik i `10dp` ring**, og `isMissed` ændres til **`8×2.dp` vandret streg (`—`) i `outline`** (`4.42:1` Light / `5.31:1` Dark). |
| **QA1-13** | `AP-07` / `AP-29` (`SkeletonBox` gitter, `2× RestTimerBar` & `TopBarTimerPill`) | **INDARBEJDET** | `AP-04`, `AP-07`, `AP-29` | `.cardBorder` fjernes fra indre `SkeletonBox`es (mens `SkeletonCard` beholder `CardDefaultBorder` — `1.dp` i Light, diskret kant i Dark jf. `#74/#144.1`, se `QA2-03`). Stacked `RestTimerBar` (`>= 1.5×`) får Række 1 (`1:42` + `[2:30 ▾]`), `4.dp` progress-skinne, Række 2 (`[+30]` + `[Skip]`) uden skæv `drawRoundRect`. `TopBarTimerPill` får `minWidth = 48.dp, minHeight = 48.dp` + `Role.Button`. |
| **QA1-14** | `AP-15` / `AP-26` / `AP-31` (`Start empty workout` præmis & `PostSession` `2×` klip) | **INDARBEJDET** | `AP-08`, `AP-15`, `AP-31` | `AP-15` rettes til fakta (`"+ Start empty workout"` findes allerede; `"Pick a program"` gøres primær og `"Copy from history"` skjules ved `0` pas). `PostSessionFlashScreen` bund-fade (`AP-08`) og `StatTile`-tekstforkortelsen (`"+3 min vs last"`, løftes til `P1`/`P2` i `AP-31` delt med `AP-08`/`AP-30`) fjerner widow-ombrydning og `2.0×`-klipning. |
| **QA1-15** | Tværgående Golden Matrix (8+ nye goldens & fjernet umulig `shell-today-2x`) | **INDARBEJDET** | Golden Matrix `v2` | Samtlige 8+ nye goldens tilføjes i Golden Matrix `v2` (inkl. `shell-today-active-nav-*`, `shell-rest-bar-done-2x-*`, `log-rest-timer-custom-light`, `numpad-landscape-304dp-*`, `dialog-text-input-*`, `dialog-info-*`), og den umulige `RestTimerBar + FinishWorkoutBar`-samtidighed i `shell-today-2x-*` fjernes. |

### Hold 2 — `QA2` (Compose, State, Navigation, Room & Kotlin-arkitektur: `QA2-01` – `QA2-16`)

| QA-ID | Berørt AP/Emne | Dom | Mål-ID i v2 | Konkret begrundelse og ændring |
|---|---|---|---|---|
| **QA2-01** | `AP-06`, `AP-23` (Snackbar z-order i `DialogWindow`, VM-leak & M3 slot-`Snackbar`) | **INDARBEJDET** | `AP-06` | Indfører 2-lags regel: (1) `ModalBottomSheet`s (`DialogWindow`) værtsætter egen lokal `IronLogSnackbarHost` over sheet-footeren; (2) hovedskærmenes `IronLogScaffold`-host bruger en `@Singleton UndoActionDispatcher` (rene ID'er, eget `SupervisorJob`-scope — nul ViewModel-closures!) eller afvikler `dismiss()`/`NonCancellable` oprydning ved faneskift. `IronLogSnackbar` bruger M3 slot-`Snackbar(...)` uden ydre `12.dp` padding, hvilket bevarer `LiveRegionMode.Polite` og `2.0×` stabling. |
| **QA2-02** | `AP-28`, `AP-34` (`VolumeCockpit` VM-deling, filnavn `TrainingProgramNavHost`, `3_000L`) | **ÆNDRET** | `AP-28` | Uenighed mellem `QA2-02` (ny `Screen.VolumeCockpit`-rute med `hiltViewModel(builderEntry)`) og `QA3-15` (behold in-place via hoisted `rememberLazyListState()` + `IronLogScaffold`-flag): **Vælger `QA3-15`**, fordi en separat rute bryder `AP-34` live fold/unfold på foldables (`NavController` bliver låst på `Screen.VolumeCockpit` når telefonen foldes ud!). Alle øvrige punkter fra `QA2-02` **indarbejdes fuldt**: filnavn rettet til `TrainingProgramNavHost.kt`, ren `VolumeCockpitPane` udskilles til `AP-34`, og `withTimeoutOrNull(3_000L)`-fixet flyttes til `TrainingProgramNavHost.kt:63-71` + `WorkoutCalendarScreen.kt:355-370` (`"created_exercise_id"`). |
| **QA2-03** | `AP-29` (`AiExport` Import-virtualisering, dobbelt `imePadding`, `Skeleton` `#74`) | **INDARBEJDET** | `AP-29` | `AiExportScreen` beholder `LazyColumn` og virtualiserer `patch.actions` som `items(..., contentType = { "patch_action" })` (kun `EditExerciseScreen` skifter til `Column + verticalScroll` + `.consumeWindowInsets(innerPadding)` uden dobbelt `imePadding`, inkl. `scrollState.animateScrollTo(0)`). Alle stier rettes til `ui/screens/analytics/`. `Skeleton*`-composables forbliver rene/synkrone uden internt `delay(150)` og bevarer diskret kant i Dark Mode jf. `#74`/`#144.1`. |
| **QA2-04** | `AP-18`, `AP-15` (`DataSeeder.isReady`-gate vs. tests, DataStore uden for transaktion, 7 seedede programmer) | **INDARBEJDET** | `AP-18`, `AP-15` | `DataSeeder` pakker kun SQLite-writes i `db.withTransaction` (`prefs.isDataSeeded`/`markDataSeeded` udenfor); eksponerer `isSeedingInProgress: StateFlow<Boolean>` (`initial = false`, sættes tilbage i `finally`) så 0 JVM-/Roborazzi-tests blokeres og tom-tilstand kun gates under faktisk seeding. `AP-15` afstemmes mod de 7 programmer i `ProgramSeedData.kt` så starter-skabeloner altid kan nås via `"+ New program"`. |
| **QA2-05** | `AP-19`, `AP-33` (`error`-sparkline, `currentValue`-hoisting, `hazeState`, `LocalWindowInfo`, `drawWithCache`) | **INDARBEJDET** | `AP-19`, `AP-33` | Rød `error`-sparkline forbydes (`#108/#110/#144.7`). `SessionInputProjection` bevares i `WorkoutSessionScreen` og kun `isEditingRow` sendes ned (1 collector i aktiv række, 0 recompositions i øvrige kort). `hazeState = hazeState.takeIf { useHaze }` sendes til `BottomNavBar` (`useHaze = showBottomBar && !onLog && Build.VERSION.SDK_INT >= S`). `BoxWithConstraints` erstattes af `LocalWindowInfo.current.containerSize.width`. `selectedIndex` i `drawWithCache` læses kun inde i `onDrawBehind`. |
| **QA2-06** | `AP-02`, `AP-35` (`setProgress`, `onDestroy`, `+30s` genstart af FGS, `goAsync()`) | **INDARBEJDET** | `AP-02`, `AP-35` | `builder.setProgress(...)` fjernes ved 1 Hz-fjernelse; `stopForeground(STOP_FOREGROUND_REMOVE)` fjernes fra `onDestroy()`; `ACTION_ADD_30S` genstarter `WorkoutTimerService` med `ACTION_START` når servicen er stoppet (`NextSetInfo` persisteret); `AP-35` kræver `goAsync()` + `withTimeout(8_000L)` + `finally { pendingResult.finish() }`. |
| **QA2-07** | `AP-07` (`Animatable` vs. `remainingMs()` + `delay(100L)`) | **INDARBEJDET** | `AP-07` | `Animatable` afvises (kører stadig 120 Hz + drifter mod `ANIMATOR_DURATION_SCALE`). `rememberFrameProgress` beholder `timerManager::remainingMs` med `delay(100L)` (10 Hz) og opdaterer kun ved `abs(next - current) >= 0.001f` (~92 % lavere GPU-arbejde, 0 drift, 100 % deterministisk i tests). |
| **QA2-08** | `AP-21` (`ironLogScaleIndependentFloor` vs. `Modifier.width(116.dp)` på `"kg \| ×BW"`) | **INDARBEJDET** | `AP-21` | Divisionen `/ fontScale` i `ironLogScaleIndependentFloor` bevares intakt! I stedet fjernes den faste `Modifier.width(116.dp)` på `KeyLiftUnitToggle` (`ProgressScreen.kt:551`) til `widthIn(min = 116.dp)` med skalerbar/ombygningsvenlig bredde, og `IronLogSegmentedControl` (`ChipColors.kt`) bruger fælles `sharedSegmentFontSize` via `rememberTextMeasurer()`. |
| **QA2-09** | `AP-04`, `AP-22` (`CardContainer` på 25+ kort, `36/32.sp` ankre & `Roboto Flex` vægte) | **INDARBEJDET** | `AP-04`, `AP-22` | Se `QA1-02` og `QA1-03`. Alle ~25 kort + `BottomNavBar` migreres til `CardContainer` samtidig med monoton Light `surfaceContainer`-rampe og synkron `DESIGN.md`-opdatering for `checkDesignSync`. |
| **QA2-10** | `AP-13`, `AP-12` (`360dp`-kolonner, `#2a/76` `Next`, `80dp` slot, bundnav-højde) | **INDARBEJDET** | `AP-12`, `AP-13` | 6. kolonne droppes på `<600.dp`; `#2a/76` `Next`-log på RPE bevares; `NumpadEchoStrip` holdes fri for ekstra `"Done"`-knap og primærknap max 5 tegn (`"Log ✓"` / `"Update"`); `RestTimerBar` bevarer `80.dp` `WorkoutBottomSlotHeight` ved `1.0×` (og evt. next-set underlinje integreres kompakt indenfor eller i stacked mode); bundnav-gate skærpes med `fontScale`-bevidst højde (`QA4-01`). |
| **QA2-11** | `AP-27` (`★` & fade allerede i kode, `#96/#141` `e1RM`, v46 `isArchived`, `"\u00B7\u00A0"`) | **INDARBEJDET** | `AP-27` | Fjerner allerede byggede krav (`★`, filter-fade, fluebensfri single-select chips), dropper `e1RM` på biblioteksrækker (`#96/#141`), dropper v46 `isArchived`-migration (`Exercise.isDeleted` + `softDeleteExercise` bevares jf. `RD-R1`/`#88`/`#125.3`, så næste v46 holdes ren til `START-HER.md:13`), og retter hængende `" ·"` med `append(" \u00B7\u00A0")`. |
| **QA2-12** | `AP-33`, `AP-23` (`#25/#77` kun `1.0` primær muskel, `AnalyticsRepository.getMuscleVolume`, `LedgerRowView`) | **INDARBEJDET** | `AP-23`, `AP-33` | Sletter ny `0.5`-baseret `CompletedVolumeCalculator`; `AP-33` genbruger direkte `AnalyticsRepository.getMuscleVolume` (udelukkende `Int` primær muskel `1.0`, `0.0` sekundær). `AP-23` rettes til korrekt fil `LedgerRowView.kt` (`DeltaLabel` & `VolumeBar`), bruger kun heltal og bevarer `#144.8` `OVER`-styling. |
| **QA2-13** | `AP-14` (`#97` progressions-ark, `BringIntoViewRequester`, `LaunchedEffect` & `contentType`) | **INDARBEJDET** | `AP-14` | `#97` overholdes i samlet `ProgressionSheet` (`Block sync, Straight sets, Manual, Custom` — hvor `Custom` udfolder `Double progression`, `HIT` og back-offs inline i samme ark med 7 inkrementer). Hver inline-celle får `BringIntoViewRequester`, `LaunchedEffect(slot.id, isExpanded)` gates på `isExpanded`, og `LazyColumn` får adskilte `contentType`s. |
| **QA2-14** | `AP-08`, `AP-24`, `AP-31` (`250ms` splash-timeout, `ACTION_SEND` på `MainActivity`, `file_paths.xml`) | **INDARBEJDET** | `AP-08`, `AP-24`, `AP-31` | `AP-08` får `withTimeoutOrNull(250L)` på splash DataStore-read. `AP-24` fjerner rå `ACTION_SEND` fra `MainActivity` (se `QA3-04`/`QA4-11`). `AP-31` udvider eksisterende `res/xml/file_paths.xml` med `shares/` uden at overskrive `exports/`. |
| **QA2-15** | `AP-20`, `AP-25`, Gates (`:app:designRules`, regex-gates, historisk `PostSessionFlashScreen`) | **INDARBEJDET** | `AP-25`, `Design-gates` | Tasknavn rettes til `:app:designRules` / `:app:verifyDesign`; regex rettes til `\bAlertDialog\s*\(` (`exemptPaths` inkl. `IronLogConfirmDialog.kt`) og `\bSnackbar(?:Host)?\s*\(`. Ved historisk genåbning af `PostSessionFlashScreen` skjules `PeriodizationCard` (`onAdvanceWeek = null`), og PR-beregning filtrerer strengt `scheduledDate < workout.scheduledDate` uden at røre `RD-R2` `finishWorkout`. |
| **QA2-16** | Tværgående (`Bølge 0` megafil-split, `Theme.kt`-sekvens, `UnconfinedTestDispatcher` & `onAllNodes`) | **INDARBEJDET** | `Bølge 0–4`, Testkontrakt | Indfører strengt fil-disjunkte `Bølge 0`–`Bølge 4` (megafil-split af `ProgramBuilderViewModel.kt` 1.448 l. og `IronLogScaffold.kt` 1.112 l. + `Theme.kt` først), og indskriver `UnconfinedTestDispatcher` + `runCurrent()` samt `composeTestRule.onAllNodes` i alle relevante acceptkriterier. |

### Hold 2 — `QA3` (Android Platform, Sikkerhed, A11Y & Skalering: `QA3-01` – `QA3-16`)

| QA-ID | Berørt AP/Emne | Dom | Mål-ID i v2 | Konkret begrundelse og ændring |
|---|---|---|---|---|
| **QA3-01** | `AP-02` (`onDestroy`, `+30s` FGS-genstart, `setProgress`, `distinctUntilChanged`) | **INDARBEJDET** | `AP-02` | Samme som `QA2-06` + `beepJob?.join()` før `stopSelf()` så Bluetooth A2DP-bip ikke klippes, og `distinctUntilChanged` på `(isRunning, deadline)` i `WorkoutTimerService` for reel 0-IPC mellem start og udløb. |
| **QA3-02** | `AP-35` (`goAsync()`, delt `WorkoutSetCompletionCoordinator`, FGS-vindue) | **INDARBEJDET** | `AP-35` (`P2`-split) | Udtrækker delt `@Singleton WorkoutSetCompletionCoordinator` (håndterer `suggestedWeight`, `RpeAuto` back-offs, `SetMetricsCalculator`, `sessionStart`, `!allSetsLogged` og `SharedFlow<LocalDate>`-invalidering), og kræver `goAsync()` med `withTimeout(8_000L)` (eller synkron `startForegroundService(ACTION_LOG_AND_START_NEXT)` inden for `REASON_NOTIFICATION_ACTION`-vinduet). |
| **QA3-03** | `AP-17` (5 domæner i `<cloud-backup>`, `.db-shm`, `wal_checkpoint`, `persistedUriPermissions`) | **INDARBEJDET** | `AP-17` | Lukker eksplicit alle 5 domæner (`root`, `file`, `database`, `sharedpref`, `external`) i `<cloud-backup>` og `backup_rules.xml`; ekskluderer `ironlog_database.db-shm` i `<device-transfer>` + kører best-effort `PRAGMA wal_checkpoint(PASSIVE)` efter pas; verificerer `persistedUriPermissions` på `BackupScreen` ved opstart/D2D-overførsel med advarsel `"Reconnect backup folder on this phone"`. |
| **QA3-04** | `AP-24` (Fjern `ACTION_SEND` fra `MainActivity`, `hasPrimaryClip()`, stier til `analytics/`) | **INDARBEJDET** | `AP-24` | Registrerer IKKE `ACTION_SEND` `text/plain` på `MainActivity`. Bruger `hasPrimaryClip()` i `ON_RESUME` (læser først clipboard ved brugerklik på primær `"Paste & analyze"` for at undgå Android 12+ toast-spam), samt evt. isoleret `<activity-alias>` med pas-sikker snackbar (`QA4-11`). Alle stier rettet til `ui/screens/analytics/AiExport*.kt`. |
| **QA3-05** | `AP-09`, `AP-17` (`NonCancellable` restore, TopBar `←` låst, `confirmValueChange` i sheets) | **INDARBEJDET** | `AP-09`, `AP-17`, `AP-20` | `BackupRepository.restore()` køres i `withContext(NonCancellable)` efter validering, og `CompactIndustrialTopBar` `←` deaktiveres under `isWorking == true`. Dirty-interception i `IronLogBottomSheet` bruger `confirmValueChange` + `onDismissRequest` frem for konkurrerende `BackHandler`s mod `ModalBottomSheet`s eget `DialogWindow`. |
| **QA3-06** | `AP-20` (Bevar `["Current note", "History (N)"]` & eksisterende `IronLogSelectableRow`) | **INDARBEJDET** | `AP-20` | `ExerciseNotesSheet` bevarer begge faner `["Current note", "History (N)"]` i `IronLogSegmentedControl`. Eksisterende `IronLogSelectableRow` i `IronLogBottomSheet.kt:192` genbruges og udbygges med `DESIGN.md`-tokens (`secondaryContainer` + `SelectedOutline`) uden ny fil eller `primary.copy(alpha = 0.08f)`. |
| **QA3-07** | `AP-21` × `AP-25` (Intern kollision på låst `UnifiedSetRow`) | **INDARBEJDET** | `AP-21`, `AP-25` | Låste sæt (`isReadOnly == true`) slår `.clickable` fra på alle 5 børneceller (0 disabled knapper) og placerer én samlet `.clickable(onClickLabel = "Unlock workout to edit")` + `.clearAndSetSemantics { contentDescription = ...; role = Role.Button; onClick("Unlock workout to edit") { ...; true } }` på hele `UnifiedSetRow`. |
| **QA3-08** | `AP-21` (Obligatorisk `progressBarRangeInfo` + `stateDescription` på grafer & `CycleStrip`) | **INDARBEJDET** | `AP-21` | `InteractiveExerciseChart`, `BodyweightTrendSection` og `CycleStrip` skal sætte både `progressBarRangeInfo`, `stateDescription` og `setProgress` (plus `clearAndSetSemantics {}` på dekorative aksetekster i `CycleStrip`), og semantiktests asserter alle tre egenskaber. |
| **QA3-09** | `AP-19`, `AP-12`, `AP-24` (API `<31` `BottomNavBar` opak fallback, `FlowRow` i `Today`-status, `PromptStatusRow`) | **INDARBEJDET** | `AP-12`, `AP-19`, `AP-24` | `useHaze` kræver `Build.VERSION.SDK_INT >= S`, ellers bruger `BottomNavBar` `navSurface.copy(alpha = 0.98f)` uden `hazeEffect`. `LiveSessionStatusLine` gøres til `FlowRow` (sammen med `maxLines = 2` på undertitel ved `>=1.5×`). `PromptStatusRow` skjuler `"View full prompt >"` når `generatedPrompt.isBlank()` og ombrydes ved `>=1.5×`. |
| **QA3-10** | `AP-03` × `AP-11` × `AP-13` × `AP-21` × `AP-22` (5-vejs plads-/touch-target-kollision) | **INDARBEJDET** | `AP-03`, `AP-13`, `AP-22` | Forbyder `44.dp` taster (`min 48.dp` i kompakt portræt; standard `>= 700.dp` beholder `56.dp` `#55`). Frikobler `24.sp` `IronLogActiveCellValue` før `displayMedium` ændres. Dropper 6. `PREV`-kolonne på `<400dp`. Holder `NumpadEchoStrip` fri for ekstra `"Done"`-knap og `RestTimerBar` på `80.dp` ved `1.0×`. |
| **QA3-11** | `AP-19`, `AP-27`, `AP-30`, `AP-33` (Ejerkonflikter `#25/#77`, `#96`, `#108/#144.7` & falske præmisser) | **INDARBEJDET** | `AP-19`, `AP-27`, `AP-30`, `AP-33` | Fjerner rød `error`-sparkline, fjerner `e1RM` i biblioteket, fjerner `0.5` sekundær muskelkredit, retter `PostSessionFlashScreen` `StatTile` præmis fra `3 → 1` til `2×2 → 1` ved `>= 1.7×`, og bruger eksisterende `CustomDateRangeSheet` / `Edit exercise` i `AP-33`. |
| **QA3-12** | `AP-01` (`max = 160.dp` klipper `"124.85"` ved `2.0×` & `TextAlign.End`/cursor-klip) | **INDARBEJDET** | `AP-01` | Fjerner `max = 160.dp`-loftet (begrænser kun til kortets indre bredde minus `"kg"`). Bruger enten centreret `BasicTextField` + `VisualTransformation(" kg")` eller `rememberTextMeasurer()` med `+8.dp` cursor-margin. Tilføjer `fontScale = 2.0f` med `"124.85"` til acceptkriterierne. |
| **QA3-13** | `AP-08` (`padBottomInScaffold`, `Theme.IronLog.Starting`, fjern hele `Theme.kt`-`SideEffect`) | **INDARBEJDET** | `AP-08` | Sætter `val padBottomInScaffold = onLog && !scaffoldState.isSessionFinished` i `IronLogScaffold.kt:407-408`; tilføjer `Theme.IronLog.Starting` (`parent="Theme.SplashScreen"`, `postSplashScreenTheme="@style/Theme.IronLog"`); fjerner hele `SideEffect`-blokken i `Theme.kt:528-536` (`MainActivity.enableEdgeToEdge` styrer begge systembarer). |
| **QA3-14** | `AP-18` (Tom-liste-only `DataSeeder`-gate, persisteret `TimerNextSetSnapshot`, `ON_RESUME`) | **INDARBEJDET** | `AP-18` | `DataSeeder` blokerer aldrig eksisterende Room-data (bruger kun `isSeedingInProgress` til at skjule *Empty State* under igangværende seeding). `TimerNextSetSnapshot` persisteres i DataStore sammen med `timer_deadline_ms` og `timer_total_seconds`, og `WorkoutTimerService` genstartes fra `LifecycleResumeEffect` (`ON_RESUME`) med `runCatching` mod `ForegroundServiceStartNotAllowedException`. |
| **QA3-15** | `AP-28` × `AP-34` (Behold `ProgramBuilderViewModel` in-place via hoisted `LazyListState` + scaffold-flag) | **INDARBEJDET** | `AP-28`, `AP-34` | Valgt som den teknisk sikreste løsning over `QA2-02`s separate rute: hoist `rememberLazyListState()` over `if (uiState.showVolumeCockpit)` i `ProgramBuilderScreen.kt:173`, sæt `builderNavHiddenFlow` til `it.expandedDayId != null || it.showVolumeCockpit` i `IronLogScaffold.kt:204`, og udskil ren `VolumeCockpitPane` så `AP-34` kan skifte 1-pane/2-pane uden backstack-desynk og uden at bryde `programId = -1L`. |
| **QA3-16** | `AP-31`, `AP-36` (`file_paths.xml` + 24h TTL, Android 14/15 Health Connect Manifest, `LOCALE-explicit`) | **INDARBEJDET** | `AP-31`, `AP-36` | Bevarer `exports/` i `res/xml/file_paths.xml` og tilføjer `shares/` + 24h TTL-oprydning (erstatter `onCleared`-sletning af `exports/`). Tilføjer Android 14/15 `ACTION_SHOW_PERMISSIONS_RATIONALE` og `VIEW_PERMISSION_USAGE` (`HEALTH_PERMISSIONS`) samt `:app:designRules`-reglen `LOCALE-explicit` før `locales_config.xml`. |

### Hold 2 — `QA4` (Brugerflows, Tværgående Konflikter, Prioritering & Produktstrategi: `QA4-01` – `QA4-16`)

| QA-ID | Berørt AP/Emne | Dom | Mål-ID i v2 | Konkret begrundelse og ændring |
|---|---|---|---|---|
| **QA4-01** | `AP-12` + `AP-07` + `AP-13` + `AP-06` + `AP-19` (`184–280dp` bundstak & `Haze`-ghosting) | **INDARBEJDET** | `AP-12`, `AP-19` | `FinishWorkoutBar` vises kun når `everySetLogged == true` (`🟠 [Udfordrer #92e]`); bundnav-gate kræver `effectiveViewportHeight = windowHeight / fontScale.coerceAtLeast(1f) >= 620.dp` (skjules ved `1.5×–2.0×`); og `hazeState = hazeState.takeIf { useHaze }` sendes til `BottomNavBar` for 0 spøgelses-blur fra `Progress` på `Today`. |
| **QA4-02** | `AP-12` (Calendar Lock-in ved auto-udfoldet kort på 0 sæt / fremtidig dag) | **INDARBEJDET** | `AP-12` | `HorizontalPager` låses kun når `isSwipeLocked = numpadOpen || (settledIsToday && hasActiveWorkout && loggedSetCount > 0 && anyExpandedOnSettled)` — aldrig ved `0` loggede sæt eller på fremtidige/historiske dage. Desuden tilføjes klikbar `📅 <Dato / Måned> ▾`-chip i kompakt statuslinje når `DateStrip` er skjult. |
| **QA4-03** | `AP-13` vs. `AP-21` & `#144.3` (Tilstandsbevidst numpad-CTA & long-press slet) | **INDARBEJDET** | `AP-13` | Numpad-hjørneknappen gøres tilstandsbevidst (`"Log ✓"` på ulogget sæt på aktuel dag; `"Update"`/`"Apply"` når `set.isCompleted || pageIsFuture`, så forberedelse i hvilepausen aldrig fejl-logger eller starter timeren). Bevarer `#2a/76` `Next`-log på RPE. Skiftet fra enkelt-tap til long-press + `⋮ -> Remove sets` mærkes eksplicit `🟠 [Udfordrer #144.3]`. |
| **QA4-04** | `AP-14` + `AP-05` + `AP-28` (FAB vs. `[Remove]`, drag-hop, autosave-støj, detach `16.dp`, Scaffold VM) | **INDARBEJDET** | `AP-14`, `AP-28` | Svævende FAB i `ProgramBuilderScreen` fjernes (`+ Add exercise` i topbar + bund af dagliste). Auto-commit numpad + `expandedSlotUiKey = null` ved `onDragStarted` og dagskift. Udfoldet kort detacher til `16.dp` `CardShape` med `8.dp` ekstra margin. `"Program saved"`-snackbar fjernes (`"Saving… / Saved HH:MM"` består). `Screen.ProgramOverview` flyttes til `bottomNavHiddenScreens` så `IronLogScaffold` slipper den tunge `builderViewModel`-observation (undtagen evt. let `showVolumeCockpit`-state eller via `Screen.ProgramOverview` i `bottomNavHiddenScreens`, da `Day 1` auto-oprettelse gør `expandedDayId != null` altid sand!). |
| **QA4-05** | `AP-33` vs. `#25/#77` (`AnalyticsRepository.getMuscleVolume` & rigtige survey-felter) | **INDARBEJDET** | `AP-33` | Genbruger `AnalyticsRepository.getMuscleVolume` (`1.0` primær muskel, `0.0` sekundær) og sletter `CompletedVolumeCalculator`. Retter check-in-felter til `sleepQuality`, `lifeStress` og `sessionFatigueRating` (fjerner opfundet soreness-felt). |
| **QA4-06** | `AP-33` (3-linsers `ProgressScreen`, bevar `Best this period`, ikon/scroll for `Custom`) | **INDARBEJDET** | `AP-33` | `ProgressScreen` struktureres i 3 kompakte linser (`Overview · Volume · Body & Recovery`) uden `2.200dp` scroll-væg og bevarer `PersonalRecordsCard` (*Best this period* `#112/#139`). `PeriodChips` holdes på 5 korte etiketter (`4W | 12W | 6M | 1Y | All`) + `48×48dp` `Lucide.CalendarRange`-knap til `CustomDateRangeSheet`. |
| **QA4-07** | `AP-19` vs. `#108/#110/#144.7` (Graf + tekst synkroniseret, aldrig rød `error`) | **INDARBEJDET** | `AP-19` | Rød `error` forbydes (`#108/#110/#144.7`). Begge dele (`E1rmSparkline` og `deltaSignalRole`) styres synkront af det viste afrundede endpoint-delta (`roundedDelta > 0 -> tertiary`, `<= 0 -> onSurfaceVariant`), mærket `🟠 [Udfordrer #144.7]` så ejer kan godkende støjbåndets justering på tekst+graf samlet. |
| **QA4-08** | `AP-35` (Delt coordinator + `SharedFlow<LocalDate>` cache-invalidering) | **INDARBEJDET** | `AP-35` (`P2`-del) | Samme løsning som `QA3-02`: `WorkoutSetCompletionCoordinator` + `SharedFlow<LocalDate>` til `WorkoutSessionViewModel.pageCache`, da `pageCache` ikke observerer et live Room-Flow. |
| **QA4-09** | `AP-22` (Frikobl `IronLogHeroValue` `24.sp`, flyt til Bølge 0 før goldens) | **INDARBEJDET** | `AP-22`, `Bølge 0b` | `AP-22` flyttes til **Bølge 0b** (`Theme.kt` / `DESIGN.md`) og frikobler `IronLogHeroValue` / aktive celler / numpad (`24.sp`) samt timer (`36.sp`) før M3-skalaen ensrettes. |
| **QA4-10** | `AP-15`, `AP-27`, `AP-31` (4 falske præmisser & drop v46 `isArchived`) | **INDARBEJDET** | `AP-15`, `AP-27`, `AP-31` | Renser falske præmisser (`+ Start empty workout`, `★`, `PostWorkoutSurveySheet` fokusrydning), dropper v46 `isArchived`-dublet (`Exercise.isDeleted` består) og `e1RM` i biblioteket (`#96/#141`), og udvider eksisterende `file_paths.xml` i `AP-31`. |
| **QA4-11** | `AP-24` (`<activity-alias>` for JSON/share + pas-sikker snackbar på `Today`) | **INDARBEJDET** | `AP-24` | Kombineres med `QA3-04`: primær vej er intelligent `"Paste & analyze"` via `hasPrimaryClip()`; hvis ekstern OS-deling ønskes, isoleres den til `<activity-alias android:name=".AiCoachImportAlias" android:label="Import in IronLog AI Coach">` (aldrig på `MainActivity`!), og under aktivt pas gemmes teksten blot med snackbaren `"AI response saved to AI Coach · Open"` uden at afbryde træningen. |
| **QA4-12** | `AP-05`, `AP-33`, `AP-35` (Prioritetsjustering `P0`/`P1`/`P2`/`P4`) | **INDARBEJDET** | `AP-05`, `AP-33`, `AP-35` | `AP-05` opprioriteres til **`P0`**; `AP-33` kerne (*Muscle Volume + Check-in Recovery + klikbare sessioner*) løftes til **`P1`/`P2`**; `AP-35` splittes i **`P2` (`AP-35a` Lock-Screen `"✓ Log Set"` + skiveopdeling)** og **`P4` (`AP-35b` Glance Widgets & Android 16 `ProgressStyle`)**. |
| **QA4-13** | Tværgående Bølge-DAG (`Bølge 0` megafil-split → `Bølge 1–4` disjunkte spor) | **INDARBEJDET** | Fase 8 (`07`) | Indfører 5 strengt fil-disjunkte bølger (`Bølge 0a/0b` → `Bølge 1` → `Bølge 2` → `Bølge 3` → `Bølge 4`) dokumenteret i `07-fase8` og koblet direkte til hver opgave i `06-fase7`. |
| **QA4-14** | `NYT FUND` (Fjern `targetRx`-gate på `plateLine`, `startingWeightKg` på `BARBELL`, `PlateCalculatorSheet`) | **INDARBEJDET** | `AP-37` (`P1/P2`) | Ny opgave **`AP-37`**: fjerner `targetRx?.let`-gaten i `ExerciseGridCard.kt:424`, eksponerer eksisterende `Exercise.startingWeightKg` på `BARBELL` (`10/12/15/20/25 kg`) + skive-toggles (`25 kg`, `1.25 kg`) i Settings, og gør `plateLine` klikbar til kompakt `PlateCalculatorSheet`. |
| **QA4-15** | `NYT FUND` (Opvarmningssæt & `WarmupRampSheet` / evt. `"W"`-sæt) | **INDARBEJDET** | `AP-38` (`P2`) | Ny opgave **`AP-38`**: RD-R2-sikker **`WarmupRampSheet`** / inline opvarmningsguide på `ExerciseGridCard` (ingen DB-forurening af `40%`-regel eller `Top set`-logik), med eksplicit valgmulighed for `"W"` (`isWarmup`) rækker på `SetInput` på ejer-interview-listen. |
| **QA4-16** | `NYT FUND` (`A1/A2` Superset-parring & `"Ease in −10%"` retur efter ≥10d pause) | **INDARBEJDET** | `AP-39` (`P3`) | Ny opgave **`AP-39`**: letvægts `A1/A2` superset-kobling mellem nabokort (begrænset til `P3` sammen med `"Ease in −10%"`-returbanner på `Today` ved pause `≥ 10` dage). |

---

## 2. Revideret Prioritetstabel (`v2`: `AP-01` – `AP-39`)

Ændringer i prioritering fra `v1`:
- **`AP-05`** flyttet fra `P1` → **`P0`** (`QA1-10`, `QA4-12`).
- **`AP-22`** flyttet fra `P2` → **`P1` (Bølge 0b)** (`QA1-03`, `QA2-16`, `QA4-09`).
- **`AP-33`** løftet fra `P4` → **`P2`** for kerne-Volume/Recovery (og `P4` kun hvis yderligere eksport/ekstra-widget ønskes — her samlet som **`P2`**, `QA4-12`).
- **`AP-35`** splittet i **`AP-35a` (`P2`: Lock-Screen `"✓ Log Set"` + skivetekst)** og **`AP-35b` (`P4`: Jetpack Glance Widgets & Android 16 `ProgressStyle`)** (`QA4-12`).
- Nye opgaver fra Hold 2: **`AP-37` (`P1`)**, **`AP-38` (`P2`)**, **`AP-39` (`P3`)**.

| ID | Prioritet | Status / Ejer-tag | Bølge | Kort Titel |
|---|---|---|---|---|
| `AP-01` | `P0` | `🟢 [Fri bane]` | `Bølge 1A` | Fix `LogBodyweightSheet` ciffer-trunkering (ingen `max = 160.dp`, `2.0×`-test) |
| `AP-02` | `P0` | `🟢 [Fri bane]` | `Bølge 1B` | Pålidelig `WorkoutTimerService` (`onDestroy`, `+30s` FGS-genstart, v2-kanal, `singleTop`) |
| `AP-03` | `P0` | `🟠 [Udfordrer #55]` | `Bølge 3A/3C` | Højde-adaptivt layout (`304dp` landscape-dock, `48dp` kompakt portræt, scrollbart `ExerciseFilterBar`) |
| `AP-04` | `P0` | `🟢 [Fri bane]` | `Bølge 0b` + `3A/3B` | Light Mode kontrast & `CardContainer` på 25+ kort + `WarningContainerLight` + `DateStrip` `◐`/`—` |
| `AP-05` | `P0` | `🟢 [Fri bane]` | `Bølge 0b` + `3B` | Geometrisk kort- og radiesanering (`ProgramBuilder` D-form + alle 11+ oversete radier) |
| `AP-06` | `P1` | `🟢 [Fri bane]` | `Bølge 0b` + `Bølge 2` | 2-lags `IronLogSnackbar` (M3 slot-overload, egen sheet-host & `UndoActionDispatcher`) |
| `AP-07` | `P1` | `🟠 [Udfordrer #144.5]` | `Bølge 0b` + `Bølge 2` | `RestTimerBar` `drawRect`, `100ms` `remainingMs()`, stacked `4dp` skinne, `48dp` `TopBarTimerPill` & `Custom` menu |
| `AP-08` | `P1` | `🟢 [Fri bane]` | `Bølge 0b` + `1B` + `2` + `3D` | Edge-to-Edge API 35, `Theme.IronLog.Starting`, fjern `Theme.kt`-`SideEffect`, `padBottomInScaffold` & fades |
| `AP-09` | `P1` | `🟢 [Fri bane]` | `Bølge 1B/1C` + `3A/3D` | Predictive Back, `BackHandler`-stak (`EXIT_EDIT_SESSION`, `isDeleteMode`), `confirmValueChange` & restore-lås |
| `AP-10` | `P1` | `🟢 [Fri bane]` | `Bølge 2` + `3D` | Android 13+ `POST_NOTIFICATIONS` rationale & `Settings -> REST TIMER` live genaktivering |
| `AP-11` | `P1` | `🟢 [Fri bane]` | `Bølge 3A/3B` | `singleLine` `ProgramNameField`, IME-rydning, `CustomNumpad` markering, `Cancel` & hold-to-repeat |
| `AP-12` | `P1` | `🟠 [Udfordrer #4/35, #92e]` | `Bølge 2` + `3A` | `Today` skal: `FinishWorkoutBar` kun ved `everySetLogged`, `effectiveViewportHeight`, `isSwipeLocked` & `FlowRow` |
| `AP-13` | `P1` | `🟠 [Udfordrer #144.3]` | `Bølge 3A` | Sætlogning: `PREV`-mikrolinje (`0` 6. kolonne), tilstandsbevidst `"Log ✓"`/`"Update"`, long-press slet |
| `AP-14` | `P1` | `🟠 [Udfordrer #5/76]` | `Bølge 0a` + `3B` | Program Builder uden sheet-karrusel, ingen FAB, kollaps top-chrome under edit, `#97`-tro `ProgressionSheet` |
| `AP-15` | `P1` | `🟢 [Fri bane]` | `Bølge 3A/3B` | Onboarding: primær `"Pick a program"`, skjul `"Copy from history"` ved 0 pas, `StarterSplitPreviewSheet` (tilgængelig trods 7 seed-programmer) & `onNavigateToLog` |
| `AP-16` | `P1` | `🟢 [Fri bane]` | `Bølge 3A/3C` | `QuickExercisePickerSheet` (`favoriteIds`, swap-filter, multi-select) & `BrandNamePickerSheet` |
| `AP-17` | `P1` | `🟢 [Fri bane]` | `Bølge 1C` | Backup: topbar-progress, 5-domæne `<cloud-backup>`-lås, `.db-shm` + WAL-checkpoint, SAF-grant-tjek & `RestoreConfirmDialog` |
| `AP-18` | `P1` | `🟢 [Fri bane]` | `Bølge 1D` + `3A/3B/3D` | `rememberSaveable`, `SavedStateHandle`, `PostSession` replay, persisteret `TimerNextSetSnapshot` & tom-liste-only `DataSeeder` |
| `AP-19` | `P1` | `🟠 [Udfordrer #144.7]` | `Bølge 2` + `3A/3D` | `isEditingRow` (1 collector), `useHaze` (`API >= S`), `LocalWindowInfo`, `drawWithCache` & synkron grøn/neutral sparkline (`0` rød!) |
| `AP-20` | `P1` | `🟢 [Fri bane]` | `Bølge 0b` + `3A/3B` + `4A` | 100 % `Lucide`, `IronLogDialogs`, genbrug `IronLogSelectableRow`, `ExerciseNotesSheet` (`Current`/`History`) |
| `AP-21` | `P1` | `🟢 [Fri bane]` | `Bølge 0b` + `3A/3B/3D` + `4A` | TalkBack (`progressBarRangeInfo` + `stateDescription`), én låst `UnifiedSetRow`-knude, `48dp` targets & skalerbar `KeyLiftUnitToggle` |
| `AP-22` | `P1` | `🟢 [Fri bane]` | `Bølge 0b` + `3C` | Frikoblede ciffertokens (`24.sp`/`36.sp`) + monoton `IronLogTypography` (`500/650/800`) + `IronLogScreenHeader` |
| `AP-37` | `P1` | `🟢 [Fri bane]` | `Bølge 3A/3C` | In-app Skiveberegner uden `targetRx`-gate, valgfri stangvægt (`startingWeightKg` på `BARBELL`) & `PlateCalculatorSheet` |
| `AP-23` | `P2` | `🟢 [Fri bane]` | `Bølge 3B` | `VolumeCockpit` & `LedgerRowView` (`Under band`-signal i `Int`, struktur-info & `"Reset to defaults"`) |
| `AP-24` | `P2` | `🟢 [Fri bane]` | `Bølge 1B` + `3D` | AI Coach: `hasPrimaryClip()` `"Paste & analyze"`, `<activity-alias>` m. pas-beskyttelse, `PromptStatusRow` & `PeriodChips` |
| `AP-25` | `P2` | `🟢 [Fri bane]` | `Bølge 3A` | Efterredigering & sikker historisk genåbning af `PostSessionFlashScreen` (`PeriodizationCard` skjult, PRs `< sessionDate`) |
| `AP-26` | `P2` | `🟢 [Fri bane]` | `Bølge 3D` | `SettingsScreen` (`Scaffold`, `CardContainer`, `IronLogSegmentedControl`, versionslinje i scroll) & `BackupScreen`-badges |
| `AP-27` | `P2` | `🟢 [Fri bane]` | `Bølge 3B/3C` | Builder `Day 1`, overline `ACTIVE`, ens ugestreng `Week 1 of 4`, `"\u00B7\u00A0"` & slettebeskyttelse (bevar `isDeleted`, drop `e1RM` i liste) |
| `AP-28` | `P2` | `🟢 [Fri bane]` | `Bølge 2` + `3A/3B` | Hoisted `rememberLazyListState` + `showVolumeCockpit` i `builderNavHiddenFlow`, M3 transitions & `"created_exercise_id"` |
| `AP-29` | `P2` | `🟢 [Fri bane]` | `Bølge 3A/3C/3D` | `LazyColumn` `contentType` (inkl. virtualiseret `AiImportSection`), `EditExercise` `Column` u. dobbelt `imePadding` & pure `Skeleton` |
| `AP-30` | `P2` | `🟢 [Fri bane]` | `Bølge 3A/3B` | `MuscleTargetEditorSheet` (`"Show ..."`), `Lucide.Moon` på hviledage, survey-polaritet, `2×2 -> 1` `StatTile`s & scroll-tom tilstand |
| `AP-33` | `P2` | `🟢 [Fri bane]` | `Bølge 3D` | `Progress` 3-linsers dashboard (`Overview · Volume · Body & Recovery`), `getMuscleVolume` (`1.0` primær), `2×2` KPI & `Best this period` |
| `AP-35a` | `P2` | `🟢 [Fri bane]` | `Bølge 0a` + `4D` | Lock-Screen `"✓ Log Set"` via `WorkoutSetCompletionCoordinator` + `goAsync()` + skiveopdeling |
| `AP-38` | `P2` | `🟠 [Udfordrer RD-R2 ved Alt B]` | `Bølge 3A` | Opvarmningssæt: RD-R2-fri `WarmupRampSheet` (Alt A) vs. eksplicit `"W"`-sættype på `SetInput` (Alt B) |
| `AP-31` | `P3` | `🟢 [Fri bane]` | `Bølge 3A` | Shareable `1080×1350` PR-kort, udvidet `file_paths.xml` (`shares/` + `exports/` + 24h TTL), `StatTile` forkortelse & rolig ugefremrykning |
| `AP-32` | `P3` | `🟢 [Fri bane]` | `Bølge 1B` + `4A` | 100 % Reduced Motion-hjælpere i `Motion.kt` & 3 statiske Android Launcher App Shortcuts |
| `AP-39` | `P2` | ✅ **[Låst `#145.9` — 0 `RD-R2`]** | `Bølge 4B` | Automatisk post-Peak vægt-drop (`−10 %`, justerbar `Off / 5% / 10% / 15%`) udelukkende for `STRAIGHT_SETS` ved overgang ud af `PEAK` (1× ved `PEAK → DELOAD` eller `PEAK → ACCUMULATION`, aldrig `−10 % × 2`, m. fuld `Undo`) |
| `AP-34` | `P4` | `🟢 [Fri bane]` | `Bølge 4C` | Foldable & Tablet Multi-Pane (`NavigationRail` `>=600dp`, 2-pane `VolumeCockpitPane` / `Today` / `Progress` / `AiExport` `>=720dp`) |
| `AP-35b` | `P4` | `🟢 [Fri bane]` | `Bølge 4D` | 2 Jetpack Glance Hjemmeskærms-widgets + Android 16 `ProgressStyle` / Live Updates |
| `AP-36` | `P4` | `🟢 [Fri bane]` | `Bølge 4E` | Lokal Health Connect (`ACTION_SHOW_PERMISSIONS_RATIONALE` + `VIEW_PERMISSION_USAGE`), `LOCALE-explicit` gate, `UiText`/`strings.xml` & sidste fil-split |

---

## 3. Revideret Detaljeret Handlingsplan (`v2`: `AP-01` – `AP-39`)

### `AP-01` — Fix ciffer-trunkering (`"82.4" → "8 kg"`), fokus, `2.0×`-skalering og hold-to-repeat i `LogBodyweightSheet`
- **1. Unikt opgave-ID:** `AP-01` · **`🟢 [Fri bane]`** · **Bølge `1A`** *(Kilder: `R1-01`, `R2-01`, `R3-05`, `R4-01`, `R5-20`, `QA3-12`)*
- **2. Prioritet:** `P0 – Kritisk`
- **3. Berørt skærmbillede eller funktion:** `LogBodyweightSheet` (`Progress` → `Bodyweight +` / `×BW` unlock). Goldens: `progress-bodyweight-sheet-dark.png`, `progress-bodyweight-sheet-light.png`, ny `progress-bodyweight-sheet-2x-dark.png`.
- **4. Eksisterende problem:** `CenteredBodyweightInput` ([LogBodyweightSheet.kt:535-537](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/LogBodyweightSheet.kt#L535-L537)) påfører `.width(IntrinsicSize.Min).widthIn(min = 24.dp)` på en `singleLine = true` `BasicTextField` i `headlineMedium`, hvilket låser feltet til ét ciffer (`"8 kg"`). Desuden ville `v1`s foreslåede `max = 160.dp`-loft genindføre klipning af `"124.85"` ved `fontScale = 2.0f` (~175–185 dp), og `decorationBox`-søskendetekst med `TextAlign.End` giver cursor-afskæring. Dertil mangler `ImeAction.Done`, `clearFocus()` ved stepper-tryk, `RepeatablePressBox`, passende ikon (`Lucide.Gauge`) og TalkBack-semantik.
- **5. Anbefalet ændring:** Fjern både `IntrinsicSize.Min` og ethvert `max = 160.dp`-loft. Brug enten centreret `BasicTextField(modifier = Modifier.fillMaxWidth())` med `TextAlign.Center` + `VisualTransformation` der tilføjer `" kg"` i `onSurfaceVariant`, **eller** `rememberTextMeasurer()` der måler `textInput.ifEmpty { "00.0" }` med **`+8.dp` cursor-margin** kun begrænset af kortets indre bredde minus `"kg"`. Kobl `ImeAction.Done` + `clearFocus()` + `RepeatablePressBox` + `Lucide.Gauge`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Struktur:** `Surface(widthIn(min = 196.dp), fillMaxWidth()-cap, heightIn(min = 60.dp), shape = InputShape, border = 1.dp ControlOutline / 2.dp primary ved fokus)`. Inde i boksen vises hele `"82.4 kg"` eller `"124.85 kg"` centreret uden cursor-klipning.
  - **Interaktion & Skalering:** `ImeAction.Done` lukker IME; tap/hold på `−1.0`, `−0.1`, `+0.1`, `+1.0` (`RepeatablePressBox`) kalder `focusManager.clearFocus()` og stepper med `TouchRole.TICK` / `TICK_REPEAT`. Ved `fontScale >= 1.5f` eller bredde `< 340.dp` ombrydes de 4 stepper-piller i `2×2` `FlowRow`.
- **7. Ønsket slutresultat:** Alle tal fra `"20.0"` til `"300.00 kg"` vises fuldt læsbare og centrerede ved både `1.0×` og `2.0×` fontScale i Light og Dark Mode.
- **8. Relevante Kotlin-filer & Composables:** `ui/screens/analytics/LogBodyweightSheet.kt:158-175, 315-355, 504-551` (`LogBodyweightSheet`, `CenteredBodyweightInput`), `ui/components/IndustrialStepper.kt:246` (`internal RepeatablePressBox`).
- **9. Navigation / State management:** Ingen ruteændring; `TextFieldValue` + `FocusManager`/`SoftwareKeyboardController` koordineres lokalt.
- **10. Tekniske afhængigheder:** Ingen eksterne. Genbruger `RepeatablePressBox`.
- **11. Risiko og kompleksitet:** Lav kompleksitet. Bevar `TextFieldValue` cursor-position ved hurtige tastetryk.
- **12. Acceptkriterier:**
  - `progress-bodyweight-sheet-dark.png`, `-light.png` og `progress-bodyweight-sheet-2x-dark.png` viser `"82.4 kg"` / `"124.85 kg"` uden afskæring eller overløb.
  - Compose UI-test asserter ved både `fontScale = 1.0f` og `fontScale = 2.0f`, at tekstfeltets `unclippedBoundsInRoot` rummer `"124.85"` fuldt ud uden `max = 160.dp`-klipning samt har `contentDescription == "Bodyweight in kilograms"`.
  - Tryk på `+0.1` rydder aktivt IME-fokus og opdaterer værdien til `"82.5"`.

---

### `AP-02` — Pålidelig `WorkoutTimerService`, `onDestroy`-sikring, `+30s` FGS-genstart, lydløs v2-kanal & `singleTop` sæt-routing
- **1. Unikt opgave-ID:** `AP-02` · **`🟢 [Fri bane]`** · **Bølge `1B`** *(Kilder: `R1-14`, `R2-02`, `R3-01`, `R3-18`, `R4-12`, `R5-03`, `QA2-06`, `QA3-01`)*
- **2. Prioritet:** `P0 – Kritisk`
- **3. Berørt skærmbillede eller funktion:** Baggrunds- og låseskærmshviletimer (`WorkoutTimerService`, `WorkoutTimerActionReceiver`, `MainActivity`). Goldens: `shell-rest-bar-running-dark.png`, `shell-rest-bar-done-light.png`.
- **4. Eksisterende problem:** (1) `setContentIntent` sættes kun når `!isResting` (`WorkoutTimerService.kt:457`); (2) `nextSet` filtreres væk under hvile (`:433`); (3) `"Rest over"` fjernes efter `3_000L` (`:85`); (4) `DONE_CHANNEL_ID` afspiller OS-ringetone trods Settings; (5) 1 Hz `notify()`-spam (`:121-127`) og frossen `builder.setProgress(...)` (`:463-465`); (6) `onDestroy()` kalder ubetinget `stopForeground(STOP_FOREGROUND_REMOVE)` (`:365`), som sletter den detachede `"Rest over"`-notifikation og afbryder BT-bip; (7) efter `stopSelf()` gør `[+30s]` i `WorkoutTimerActionReceiver.kt:20` kun et RAM-kald uden at genstarte `WorkoutTimerService`; (8) manglende `singleTop` + forældede `android.R.drawable.*`-ikoner.
- **5. Anbefalet ændring:** Gør notifikationen klikbar i alle tilstande (`singleTop` + `onNewIntent`), vis næste sæt i begge faser, skift til lyd-/vibrationsfri `workout_timer_done_v2`, fjern `builder.setProgress(...)`, brug `distinctUntilChanged` på `(isRunning, deadline)` for maks 1 `notify()` ved start/ændring/udløb, fjern `STOP_FOREGROUND_REMOVE` fra `onDestroy()` og afvent `beepJob?.join()`, genstart FGS med `ACTION_START` ved `+30s` efter detach, og brug 24dp vektor-drawables.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Under aktiv hvile (`isResting == true`, `CHANNEL_ID`):** Titel `"Resting · <Øvelse>"`, tekst `"Up next: Set <N> · <kg> kg × <reps> @ <RPE>"`, `ChronometerCountDown = true` (`when = restEndsAtWallClockMs`), klikbar `contentIntent` (`openSet`), handlinger `[+30s]` og `[Skip rest]` med `ic_notif_plus_30.xml` / `ic_notif_skip.xml`, og **ingen** frossen `setProgress`.
  - **Ved udløb (`Rest over`, `DONE_CHANNEL_ID_V2 = "workout_timer_done_v2"`, ID `143`):** Titel `"Rest over — <Øvelse>"`, tekst `"Go: Set <N> · <kg> kg × <reps> @ <RPE>"`, overtids-chronometer (`setChronometerCountDown(false)`). Når `beepJob?.join()` er færdig efter lyd-ducking (`~2.5s`), kaldes `stopForeground(STOP_FOREGROUND_DETACH)` + `stopSelf()`, og notifikationen har `setTimeoutAfter(180_000L)` + `setAutoCancel(true)`.
  - **`+30s` efter detach:** `WorkoutTimerActionReceiver` tjekker om timeren genstartes fra stoppet/udløbet tilstand, annullerer `ID 143` og kalder `ContextCompat.startForegroundService(context, Intent(...).setAction(ACTION_START))` (lovligt på Android 12–16 via `REASON_NOTIFICATION_ACTION`-exemption og læser persisteret `NextSetInfo`).
- **7. Ønsket slutresultat:** Løfteren ser næste sæt på låseskærmen hele hvilen, `[+30s]` vækker timeren pålideligt selv 60s efter udløb, 0 uønsket OS-ringetone, og 1 tap lander på aktivt sæt.
- **8. Relevante Kotlin-filer, Activities & XML:** `AndroidManifest.xml:26-37`, `MainActivity.kt:50-110`, `services/WorkoutTimerService.kt:65-165, 194-208, 250-370, 382-500`, `services/WorkoutTimerActionReceiver.kt:17-28`, `services/FinishedRestNotification.kt`, `domain/TimerManager.kt` (`NextSetInfo`), `res/drawable/ic_notif_*.xml`.
- **9. Navigation / State management:** `MainActivity` (`android:launchMode="singleTop"`) eksponerer `PendingDeepLink` (`EXTRA_FOCUS_ACTIVE_WORKOUT`) for `NavHost` via `StateFlow` (konsumeret én gang efter montering).
- **10. Tekniske afhængigheder:** Koordineres med `TimerNextSetSnapshot`-persistens i `AP-18`. Slet gammel `"workout_timer_done_channel"` ved init.
- **11. Risiko og kompleksitet:** Mellem kompleksitet. `onDestroy()` må aldrig kalde `STOP_FOREGROUND_REMOVE` — kun `Skip` og app-fokus må slette notifikationen.
- **12. Acceptkriterier:**
  - `WorkoutTimerServiceNotificationTest`: (a) `contentIntent != null` ved `seconds > 0` og `== 0`; (b) `nextSet` indgår i `EXTRA_TEXT` under hvile; (c) ingen `builder.setProgress` ved nedtælling; (d) `workout_timer_done_v2` har `sound == null` og `shouldVibrate() == false`; (e) `openSet` bruger `SINGLE_TOP or CLEAR_TOP`.
  - `WorkoutTimerServiceLifecycleTest`: Efter `STOP_FOREGROUND_DETACH` + `stopSelf()` bevares `ID 143` (0 `STOP_FOREGROUND_REMOVE` i `onDestroy`), og `ACTION_ADD_30S` kalder `startForegroundService(ACTION_START)` og fjerner `ID 143`.
  - Under 120s hvile kaldes `notify()` præcis 1 gang ved start og 1 gang ved udløb.

---

### `AP-03` — Højde-adaptivt layout i Landscape, Split-Screen og kompakte skærme (`min 48.dp` numpad, scrollbart `ExerciseFilterBar` & `640dp` headere)
- **1. Unikt opgave-ID:** `AP-03` · **`🟠 [Udfordrer #55]`** *(#55 fastsætter 56dp tastehøjde; på kompakte portrætskærme `< 700.dp` og landscape side-dock reduceres til `48.dp` / fleksibel min `48.dp` for at undgå `0dp` viewport og bevare WCAG `48dp` target)* · **Bølge `3A` + `3C`** *(Kilder: `R3-14`, `R4-02`, `QA1-05`, `QA1-07`, `QA3-10`)*
- **2. Prioritet:** `P0 – Kritisk`
- **3. Berørt skærmbillede eller funktion:** `CustomNumpad`, `WorkoutSessionScreen`, `WorkoutCalendarContent`, `ProgramBuilderScreen`, `ExerciseLibraryScreen` (`ExerciseFilterBar`). Goldens: `numpad-fit-640-*.png`, `exercise-library-large-font-*.png`, ny `numpad-landscape-304dp-*.png`.
- **4. Eksisterende problem:** (1) I landscape (`360–412dp` højde) efterlader bund-docket `CustomNumpad` `0dp` til sætlisten; (2) `v1`s foreslåede `44.dp` taster bryder `48dp` Android touch-target-minimum; (3) på `ExerciseLibraryScreen` klipper `"All muscles ▾"` + `"All equipment ▾"` `"☆ Favorites"` til `"☆ Favorite"` på `360dp`, og ved `>=1.3×` æder `2× FlowRow` `43 %` fast højde i `Scaffold.topBar`; (4) på `640dp` med åbent numpad skubbes `SET / KG / REPS / RPE`-kolonneheadere ud af viewport (`QA1-05`).
- **5. Anbefalet ændring:** Indfør `WindowLayoutMode` (`PortraitStandard >= 700.dp`, `PortraitCompactHeight < 700.dp`, `LandscapeSideDock` når `height < 480.dp && width >= 560.dp`). Side-dock `CustomNumpad` (`304.dp` højre kolonne) i landscape; brug **`48.dp`** tastehøjde (aldrig `44.dp`!) i `PortraitCompactHeight` (standard `>= 700.dp` beholder `56.dp` `#55`); forkort filterlabels til `"Muscle ▾"`/`"Equipment ▾"` og flyt `ExerciseFilterBar` + søgefelt ind i `LazyColumn` på `ExerciseLibraryScreen`; bevar `SET / KG / REPS / RPE`-headeren over fokuserede sæt på `640dp`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Landscape (`LandscapeSideDock`):** `Row` med venstre `Modifier.weight(1f)` (fuld listehøjde, `numpadReserve = 0.dp`) og højre `Modifier.width(304.dp).fillMaxHeight()` med kompakt `NumpadEchoStrip` (uden ekstra `"Done"`-knap!) og 4 tasterækker (`weight(1f)`, min `48.dp` med vertikal fallback-scroll ved ekstrem `< 320dp` højde).
  - **Kompakt portræt (`< 700.dp`):** Tastehøjde `48.dp` + `8.dp` ydre vertikal padding (sparer `32.dp` mod `56.dp`, opfylder `48dp` a11y). `BringIntoView` i `ExerciseGridCard` + `WorkoutSessionScreen` prioriterer at holde `SET / KG / REPS / RPE`-kolonneheaderen synlig når kortet åbnes på `640dp`.
  - **`ExerciseFilterBar` & `ExerciseLibraryScreen`:** Labels `"Muscle ▾"` og `"Equipment ▾"` giver fuld plads til `"★ Favorites"` og `"Recent"` på `360dp`. Hele søge- og filterbaren placeres som første `item(key = "filter_bar")` i `LazyColumn` (scrolles væk når brugeren bladrer eller skriver).
- **7. Ønsket slutresultat:** `0dp`-viewports elimineres i landscape og på `360×640dp` uden at gå under Androids `48dp` minimumsmål.
- **8. Relevante Kotlin-filer:** `ui/components/CustomNumpad.kt:60-145, 300-390`, `ui/components/ExerciseFilterBar.kt:70-131`, `ui/screens/training/exercises/library/ExerciseLibraryScreen.kt:250-340`, `ui/screens/training/log/WorkoutSessionScreen.kt:198-278`, `WorkoutCalendarContent.kt:285-380`, `ExerciseGridCard.kt:640-647`, `ui/screens/training/program/create/ProgramBuilderScreen.kt:675-735`.
- **9. Navigation / State management:** `WindowLayoutMode` beregnes via `LocalWindowInfo.current.containerSize` (uden `BoxWithConstraints`).
- **10. Tekniske afhængigheder:** Koordineres med `AP-13`/`AP-21`/`AP-22`.
- **11. Risiko og kompleksitet:** Mellem kompleksitet. Tjek `NumpadFitTest` ved `640dp` og `873dp`.
- **12. Acceptkriterier:**
  - `numpad-landscape-304dp-dark/light.png` (`800×360dp`) viser aktiv `UnifiedSetRow` til venstre (`visibleHeight >= 56.dp`) og fuldt `CustomNumpad` til højre uden klipning.
  - Alle numpad-taster i `PortraitCompactHeight` har `height >= 48.dp`.
  - `exercise-library-dark.png` viser `"★ Favorites"` og `"Recent"` uklippet på `360dp`, og `exercise-library-large-font-light.png` viser mindst 4 øvelsesrækker efter scroll / med `ExerciseFilterBar` i `LazyColumn`.

---

### `AP-04` — Light Mode kontrast- & overfladeredning (`CardContainer` på 25+ kort, `standalone` stepper, `WarningContainerLight` & `DateStrip` `◐`/`—`)
- **1. Unikt opgave-ID:** `AP-04` · **`🟢 [Fri bane]`** · **Bølge `0b` (`Theme.kt`/primitiver) + `Bølge 3A/3B` (skærme)** *(Kilder: `R1-04`, `R1-09`, `R3-08`, `R4-07`, `R5-01`, `R5-09`, `QA1-02`, `QA1-12`, `QA1-13`, `QA2-09`)*
- **2. Prioritet:** `P0 – Kritisk`
- **3. Berørt skærmbillede eller funktion:** `Theme.kt`, `DESIGN.md`, alle 25+ kortflader inkl. `BottomNavBar`, `IndustrialStepperButton`, `ExerciseGridCard`, `GroupedCardItem`, `SwipeAdjustCell`, `SkeletonCard` og `DateStrip`. Goldens: `volume-cockpit-light.png`, `workout-session-active-light.png`, `date-strip-markers-light.png`, `log-rest-timer-custom-light.png`, `tokens-light.png`.
- **4. Eksisterende problem:** (1) `IndustrialStepperButton` (`#FFFFFF` uden kant på `#FFFFFF`) = `1.00:1`; (2) ændring af Light `surfaceContainer` fra `#FFFFFF` til `#EEF2F6` i `v1` giver `1.04:1` matte grå kort på 20+ steder, der læser `MaterialTheme.colorScheme.surfaceContainer` direkte; (3) `Theme.kt:485` `SignalRole.WARNING` giver `1.19:1` bleg tint i Light Mode; (4) `SwipeAdjustCell` og `DateStrip` `isMissed` bruger `outlineVariant` (`1.36:1` / `1.26:1`); (5) `DateStrip` `isPartial` `◠` ser brudt ud.
- **5. Anbefalet ændring:** Definér `val CardContainer: Color` (`surfaceContainerLowest` `#FFFFFF` i Light, `surfaceContainer` `#1C2026` i Dark) i `Theme.kt` og migrér **samtlige 25+ kort og `BottomNavBar`** i `Bølge 0b` før `LightColorScheme.surfaceContainer` gøres monoton (`#EEF2F6`); tilføj `standalone: Boolean = false` på `IndustrialStepperButton`; sæt `WarningContainerLight = #FFE08A` i `Theme.kt:485`; opgradér åbne `SwipeAdjustCell` til `ControlOutline` (`>= 4.5:1`); og giv `DateStrip` halvfyldt `isPartial` + `8×2.dp` `outline` `isMissed`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **`Theme.kt` & `DESIGN.md`:** `CardContainer` (`#FFFFFF` Light / `#1C2026` Dark) + monoton Light-rampe (`#F4F6F9` bg, `#F7F9FC` Low, `#EEF2F6` Container, `#E5EAF0` High, `#DCE2EA` Highest). Alle front-matter-blokke i `DESIGN.md` opdateres synkront.
  - **25+ migrerede flader:** `IndustrialSectionCard`, `GroupedCardItem` (slet død 30-linjers `shadowShape` og tilføj ydre `1.dp CardHairline`), `ExerciseGridCard`, `BottomNavBar` (`IronLogScaffold.kt:1002`), `KpiTile`, `ExerciseSlotCard`, `VolumeRotationCard`, `LedgerTile`, `SettingsCard`, `BackupScreen`, `PostSessionFlashScreen`, `ProgressScreen`, `AiExportScreen`, `AiExportSections`, `EditExerciseScreen`, `SkeletonCard`.
  - **`IndustrialStepperButton(standalone: Boolean = false)`:** `standalone = true` bruger i Light Mode `surfaceContainerHigh` (`#E5EAF0`) + `1.dp ControlOutline` (`#6F7787`, `> 3.7:1` også på `#DCE2EA` i `IronLogOverflowMenu`).
  - **`Theme.kt:485`:** `SignalRole.WARNING` i Light Mode returnerer `WarningContainerLight` (`#FFE08A`, `4.60:1` med `#8A5A00`).
  - **`DateStrip` & `SwipeAdjustCell`:** `isPartial` tegnes som **halvfyldt `8.dp` cirkel / `6dp` udfyldt prik i `10dp` ring** (`outline`), `isMissed` som **`8×2.dp` vandret streg (`—`) i `outline`** (`4.42:1` Light / `5.31:1` Dark); åben `SwipeAdjustCell` får `1.dp ControlOutline`.
- **7. Ønsket slutresultat:** Alle kort i Light Mode står kridhvide mod kølig grå baggrund med skarp kontrast på steppere, badges, inputfelter og kalendermarkører.
- **8. Relevante Kotlin-filer:** `ui/theme/Theme.kt:86-125, 320-328, 393-400, 478-497`, `DESIGN.md`, `ui/components/IndustrialStepper.kt:73-200`, `IndustrialSectionCard.kt:28-60`, `GroupedCardItem.kt:31-95`, `Skeleton.kt:56-88`, `nav/IronLogScaffold.kt:1002`, `ui/screens/training/log/ExerciseGridCard.kt`, `WorkoutSetRowComponents.kt`, `DateStrip.kt:272-345` + øvrige kort-kaldsteder af `surfaceContainer`.
- **9. Navigation / State management:** Ingen.
- **10. Tekniske afhængigheder:** Skal lande i `Bølge 0b` før Bølge 1–4 for at undgå gentagne golden-sweeps (`QA2-16`).
- **11. Risiko og kompleksitet:** Mellem kompleksitet (bred udrulning af `CardContainer`, verificeres med grep efter `surfaceContainer`).
- **12. Acceptkriterier:**
  - `grep "MaterialTheme.colorScheme.surfaceContainer\b"` på kort-composables giver `0` umigrerede hovedkort.
  - `uimeasure.py` måler `>= 3.0:1` på `IndustrialStepperButton(standalone=true)`, åben `SwipeAdjustCell`, `DateStrip` `isMissed`, og `>= 4.5:1` på `WarningContainerLight` (`#8A5A00` på `#FFE08A`).
  - `:app:checkDesignSync` og `IndustrialCardContrastTest` er 100 % grønne.

---

### `AP-05` — Geometrisk kort- og radiesanering (`ProgramBuilderExerciseCard` D-form + alle 11+ oversete radier)
- **1. Unikt opgave-ID:** `AP-05` · **`🟢 [Fri bane]`** · **Bølge `0b` (`Theme.kt`/primitiver) + `Bølge 3B` (`Builder`/`Cockpit`)** *(Kilder: `R1-02`, `R5-12`, `QA1-10`, `QA4-12`)*
- **2. Prioritet:** `P0 – Kritisk` *(opprioriteret fra `P1` jf. `QA4-12`)*
- **3. Berørt skærmbillede eller funktion:** `ProgramBuilderExerciseCard`, `ProgramBuilderDayTabs`, `LedgerRowView`, `MuscleTargetEditorSheet`, `PostWorkoutSurveySheet`, `Skeleton`, `DateStrip`, `PostSessionFlashScreen`, `TrainingProgramListScreen`, `ScaffoldBars`, `SettingsScreen`. Goldens: `program-builder-dark.png`, `program-builder-light.png`.
- **4. Eksisterende problem:** `ProgramBuilderExerciseCard.kt:359-364` har ombyttede X/Y-hjørneradier (D-formede skæve kort). Derudover afslørede `QA1-10` 11 oversete `RoundedCornerShape`-steder ud over `20/14/6dp` (`DayChipShape 24.dp`, `MuscleTargetEditorSheet`/`PostWorkoutSurveySheet` `24/6.dp`, `Skeleton` `14/4/2.dp`, `DateStrip` `12.dp`, `50%`).
- **5. Anbefalet ændring:** Saml vertikal kortgruppering i `groupedVerticalCardShape(index, count)` (`16.dp` ydre top/bund, `8.dp` indre) + horisontal gruppering `groupedHorizontalItemShape(index, count)` (`16.dp` ydre / `8.dp` indre) i `Theme.kt`, og migrér **samtlige** ikke-token-radier i `ui/`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - `groupedVerticalCardShape`: `count <= 1 -> CardShape (16.dp)`, `0 -> 16/16/8/8`, midt -> `InputShape (8.dp)`, sidste -> `8/8/16/16`.
  - Oversete radier migreres: `DayChipShape` (`24.dp -> PillShape`), `MuscleTargetEditorSheet.kt:432,450` & `PostWorkoutSurveySheet.kt:374-386` (`24/6.dp -> groupedHorizontalItemShape(16.dp/8.dp)`), `Skeleton.kt:44-46,480-550` (`14/4/2.dp -> InputShape`/`ActionShape`/`PillShape`), `DateStrip.kt:203` (`12.dp -> ActionShape`), `PostSessionFlashScreen.kt:561` & `TrainingProgramListScreen.kt:808` (`50% -> PillShape`), `SettingsScreen.kt:309` (`14.dp -> CardShape`), `LedgerRowView.kt:69,334` (`groupedVerticalCardShape`).
- **7. Ønsket slutresultat:** Symmetriske kortstakke og 100 % overholdelse af 5-trins radieskalaen (`8, 12, 16, 28, PillShape`).
- **8. Relevante Kotlin-filer:** `ui/theme/Theme.kt:292-319`, `ui/components/GroupedCardItem.kt`, `Skeleton.kt`, `ui/screens/training/program/create/ProgramBuilderExerciseCard.kt:359-364`, `ProgramBuilderDayTabs.kt:397`, `ui/screens/training/volume/LedgerRowView.kt:65-75, 334`, `MuscleTargetEditorSheet.kt:432-455`, `ui/screens/training/log/PostWorkoutSurveySheet.kt:374-386`, `DateStrip.kt:203`, `PostSessionFlashScreen.kt:561`, `TrainingProgramListScreen.kt:808`, `SettingsScreen.kt:309`, `nav/ScaffoldBars.kt:668`, `gradle/design-rules.gradle.kts`.
- **9. Navigation / State management:** Ingen.
- **10. Tekniske afhængigheder:** Landet samlet i `Bølge 0b` + `3B` med `SHAPE-tokens-only` i `:app:designRules`.
- **11. Risiko og kompleksitet:** Lav kompleksitet.
- **12. Acceptkriterier:**
  - `program-builder-dark.png` og `-light.png` viser symmetriske top-/bundafrundede kort (0 D-form).
  - `:app:designRules` (`SHAPE-tokens-only`) og `ShapeTokenUsageTest` viser **0** forekomster af rå `RoundedCornerShape(24/20/14/12/6/4/2.dp)` eller `50` uden for `ui/theme/`.

---

### `AP-06` — 2-lags Snackbar-arkitektur (M3 slot-`Snackbar`, Sheet-host i `DialogWindow` & `UndoActionDispatcher`)
- **1. Unikt opgave-ID:** `AP-06` · **`🟢 [Fri bane]`** · **Bølge `0b` (`IronLogSnackbar`) + `Bølge 2` (`IronLogScaffold`)** *(Kilder: `R1-03`, `R3-13`, `R4-07`, `R5-02`, `QA2-01`, `QA4-01`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `IronLogSnackbar`, `IronLogScaffold`, alle `ModalBottomSheet`s med feedback/Undo (`AiExportExercisePickerSheet`, `MuscleTargetEditorSheet`, `LogBodyweightSheet`, `SupplierSetEditorSheet`), `ProgressScreen`, `ProgramBuilderScreen`, `ExerciseLibraryScreen`. Goldens: `undo-snackbar-dark.png`, `undo-snackbar-light.png`.
- **4. Eksisterende problem:** (1) `IronLogSnackbar.kt:31-33` lægger `.border()` uden på M3 `Snackbar(snackbarData)` (indbygget `12.dp` margin → spøgelsesramme); (2) `ProgramBuilderScreen.kt:441` bruger blå custom snackbar (`3.81:1`); (3) `v1`s rå `Surface`-snackbar mister M3 `LiveRegionMode.Polite` og `2.0×` action-stabling, og at route sheet-snackbars til `IronLogScaffold` gemmer dem bag `DialogWindow`-scrimmet samt lækker/annullerer `viewModelScope`-closures ved faneskift (`QA2-01`).
- **5. Anbefalet ændring:** Byg `IronLogSnackbar` på M3's slot-baserede `Snackbar(...)` overload (ingen ydre `12.dp` margin, bevarer a11y + `2.0×`-stabling); indfør streng **2-lags regel** (sheet-lokal `IronLogSnackbarHost` i eget `DialogWindow` + scaffold-host med `@Singleton UndoActionDispatcher` og `NonCancellable` dismiss-oprydning ved faneskift).
- **6. Konkrete UI/UX-løsningsforslag:**
  - **`IronLogSnackbar`:** Kalder M3 `Snackbar(modifier = modifier.padding(start = ScreenPadding, end = ScreenPadding, bottom = 12.dp).border(SnackbarBorder, ActionShape), shape = ActionShape, containerColor = SnackbarContainer, contentColor = SnackbarContent, actionContentColor = SnackbarAction, action = ...)` — 0 spøgelsesramme, `16.dp` skærmmargin.
  - **2-lags host:** Alle modale sheets med feedback beholder deres egen `IronLogSnackbarHost` over sheet-footeren. Hovedskærmene emitterer til `IronLogScaffold`s centrale `IronLogSnackbarHost` (over `WorkoutBottomChrome`/`BottomNavBar`). Tværfane-Undo (fx slet øvelse/program) eksekveres via `@Singleton UndoActionDispatcher` med eget `SupervisorJob`-scope og rene ID-parametre (aldrig ViewModel-referencer), mens skærmbundne snackbars ryddes rent med `NonCancellable` `onDismissed` ved faneskift.
- **7. Ønsket slutresultat:** Ensartet, fejlfri snackbar på `16.dp`-griddet med `>= 6.4:1` action-kontrast, synlig over scrim i sheets og uden coroutine-/memory-leaks ved faneskift.
- **8. Relevante Kotlin-filer:** `ui/components/IronLogSnackbar.kt`, ny `domain/UndoActionDispatcher.kt`, `nav/IronLogScaffold.kt:319-432`, `ui/screens/analytics/ProgressScreen.kt:165-175`, `ProgramBuilderScreen.kt:436-450`, `ExerciseLibraryScreen.kt:212-249`, `AiExportExercisePickerSheet.kt:175-184`, `MuscleTargetEditorSheet.kt`, `LogBodyweightSheet.kt`, `VolumeCockpitPanels.kt` (`SupplierSetEditorSheet`).
- **9. Navigation / State management:** `LocalAppSnackbarHostState` har lokal fallback i isolerede UI-tests/previews.
- **10. Tekniske afhængigheder:** Afhænger af `AP-04` (`SnackbarContainer`/`CardContainer`).
- **11. Risiko og kompleksitet:** Mellem kompleksitet. `UndoActionDispatcher` fjerner risiko for døde `viewModelScope`-kald.
- **12. Acceptkriterier:**
  - `undo-snackbar-dark.png` og `-light.png` har 0 ydre spøgelsesramme, `1.dp` kant på snackbaren og `>= 6.4:1` action-kontrast.
  - Test af faneskift mens `"Exercise deleted · Undo"` vises bekræfter, at klik på `"Undo"` efter faneskift stadig gendanner øvelsen i `ExerciseRepository` uden død `viewModelScope`.
  - Snackbar trigget inde i `MuscleTargetEditorSheet` / `AiExportExercisePickerSheet` renderes synligt foran sheetets scrim.

---

### `AP-07` — `RestTimerBar` `drawRect`-geometri, `100ms` `remainingMs()`, stacked `4dp` skinne, `48dp` `TopBarTimerPill` & fælles `Custom` hvilemenu
- **1. Unikt opgave-ID:** `AP-07` · **`🟠 [Udfordrer #144.5]`** *(#144.5 fjerner `−15` fra den kørende timerbar; vi bevarer den rene 3-knaps kørende bar, men tilføjer `[-15s] [+15s]` hurtigjustering øverst i tap-menuen — afstemmes i Ejer-Interview)* · **Bølge `0b` (`IronLogRestDurationMenu`) + `Bølge 2` (`ScaffoldBars`)** *(Kilder: `R1-06`, `R2-17`, `R3-10`, `R4-12`, `R5-04`, `R5-12`, `QA1-13`, `QA2-07`, `QA3-10`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `RestTimerBar`, `TopBarTimerPill` (`ScaffoldBars.kt`), `SettingsScreen`, `ExerciseGridCard` & `ProgramBuilderExerciseCard` hvilemenuer. Goldens: `shell-rest-bar-running-*.png`, `shell-rest-bar-done-2x-*.png`, `log-rest-timer-custom-light.png`.
- **4. Eksisterende problem:** (1) `drawRoundRect(16.dp)` inde i `28.dp` `TimerBarShape` skærer en buet søm gennem `[2:30 ▾]`; (2) `rememberFrameProgress` kører 120 Hz `withFrameMillis` — `v1`s `Animatable` ville også køre 120 Hz OG drifte mod `ANIMATOR_DURATION_SCALE` (`QA2-07`!); (3) ved `>= 1.5×` i `shell-today-2x-light.png` har stacked `RestTimerBar` løsrevet layout (`QA1-13`); (4) `TopBarTimerPill` mangler klikbar `48×48dp` flade og TalkBack-label; (5) `Custom` hviletid mangler i `Settings`, `ExerciseGridCard` og `ProgramBuilder`.
- **5. Anbefalet ændring:** Udskift `drawRoundRect(16.dp)` med ren `drawRect` i 1-rækkers layout, og brug ren `4.dp` progress-skinne i stacked `>= 1.5×` layout; **behold `timerManager::remainingMs`** men throttle loopet med `delay(100L)` (10 Hz) + `>= 0.001f` delta-filter (~92 % lavere GPU-arbejde, 0 `ANIMATOR_DURATION_SCALE`-drift!); giv `TopBarTimerPill` `48×48dp` target + `onClick`; og byg delt `IronLogRestDurationMenu`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **1-rækkers (`fontScale < 1.5f`):** `80.dp` `WorkoutBottomSlotHeight`, `.clip(TimerBarShape)` + `drawRect` + `1.dp` målstreg. `[Preset ▾]` `[+30]` `[Skip]`.
  - **Stacked (`fontScale >= 1.5f`):** Række 1 (`1:42` + `[2:30 ▾]`, `SpaceBetween`), `4.dp` horisontal progress-skinne på tværs, Række 2 (`[+30]` + `[Skip]`) på ensartet `surfaceContainerHigh`. Ingen skæv `drawRoundRect`!
  - **`TopBarTimerPill` (`ScaffoldBars.kt:172`):** `minWidth = 48.dp, minHeight = 48.dp`, `Role.Button`, `contentDescription = "Rest timer, 1 minute 42 seconds remaining. Tap to show timer controls"`, klik lukker aktiv numpad.
  - **Delt `IronLogRestDurationMenu`:** Presets `1:00..5:00`, hurtigjustering `[-15s] [+15s]` øverst kun når timer kører, samt inline `Custom` (`IndustrialStepperButton(standalone = true)` `−15s/+15s` + `"Set"`).
- **7. Ønsket slutresultat:** Præcis, batterivenlig timer i `1.0×` og `2.0×`, `48dp` klikbar top-pille og fuld `Custom`-hviletid i alle 4 menuer.
- **8. Relevante Kotlin-filer:** `nav/ScaffoldBars.kt:153-189, 238-324, 474-747`, `ui/components/RestTimePresets.kt`, `ui/screens/settings/SettingsScreen.kt:390-443`, `ExerciseGridCard.kt:556-595`, `ProgramBuilderExerciseCard.kt:610-640`.
- **9. Navigation / State management:** `TopBarTimerPill` kalder `logViewModel.commitAndCloseNumpad()`.
- **10. Tekniske afhængigheder:** Afhænger af `AP-04` (`IndustrialStepperButton(standalone=true)`).
- **11. Risiko og kompleksitet:** Mellem kompleksitet. `remainingMs()` + `delay(100L)` er deterministisk i Roborazzi når `!motionEnabled()`.
- **12. Acceptkriterier:**
  - `shell-rest-bar-running-dark.png`, `shell-rest-bar-done-2x-light.png` og `log-rest-timer-custom-light.png` har 0 `16.dp`-søm, rent stacked `2.0×`-layout og `>= 3.0:1` stepper-kontrast.
  - `rememberFrameProgress` læser fortsat `remainingMs()` (0 brug af `Animatable`) og throttles til `100ms` / `>= 0.001f`.
  - `TopBarTimerPill` har `bounds >= 48.dp × 48.dp` og `Role.Button`.

---

### `AP-08` — Edge-to-Edge API 35 oprydning, `Theme.IronLog.Starting` (`250ms` timeout) & bund-inset-harmonisering
- **1. Unikt opgave-ID:** `AP-08` · **`🟢 [Fri bane]`** · **Bølge `0b` (`Theme.kt`) + `1B` (`MainActivity`/XML) + `2` (`Scaffold`) + `3D` (`AiExport`)** *(Kilder: `R3-02`, `R4-13`, `R4-20`, `R5-08`, `R5-18`, `QA1-09`, `QA1-14`, `QA2-14`, `QA3-13`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `MainActivity`, `Theme.kt`, `themes.xml`, `IronLogScaffold`, `AiExportScreen`, `PostSessionFlashScreen`, `ExerciseLibraryScreen`, `IronLogBottomSheet`, `EditExerciseScreen`. Goldens: `post-session-report-large-font-dark.png`, `ai-coach-studio-export-large-font-dark.png`, `shell-ai-export-2x-light.png`.
- **4. Eksisterende problem:** (1) `Theme.kt:528-536` `SideEffect` kalder deprecated `window.statusBarColor` og overskriver kun statusbaren (halvt mod `MainActivity.enableEdgeToEdge`); (2) `values-night/themes.xml` og `Theme.SplashScreen` (`postSplashScreenTheme`) mangler; (3) `ThemeMode`-splash kan hænge hvis DataStore blokerer i tests (`QA2-14`); (4) `AiStudioBottomBarSurface` har `24–48dp` transparent hul pga. padding *uden på* `Surface`; (5) `IronLogScaffold.kt:407-408` giver `PostSessionFlashScreen` dobbelt/klippet `navigationBars`-padding fordi `padBottomInScaffold` ikke tjekker `!isSessionFinished` (`QA3-13`); (6) `PostSessionFlashScreen.kt:262` har `scrollAwareFadeEdgesVertical` *før* `.padding(paddingValues)`, og `AiExportScreen` mangler helt vertikal fade (`QA1-09`).
- **5. Anbefalet ændring:** Slet **hele `SideEffect`-blokken** i `Theme.kt:528-536`; opret `Theme.IronLog.Starting` (`parent="Theme.SplashScreen"`, `postSplashScreenTheme="@style/Theme.IronLog"`) i `values/` og `values-night/` + `withTimeoutOrNull(250L)` i `MainActivity.onCreate`; sæt `val padBottomInScaffold = onLog && !scaffoldState.isSessionFinished` i `IronLogScaffold.kt`; flyt `navigationBarsPadding()` ind i sticky bund-`Surface`s; og sæt `.padding(innerPadding)` *før* `scrollAwareFadeEdgesVertical` på både `PostSessionFlashScreen` og `AiExportScreen`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Splash & Systembarer:** `Theme.IronLog.Starting` (`#F4F6F9` Light / `#121418` Dark), `installSplashScreen().setKeepOnScreenCondition` frigives senest efter `250ms`. `MainActivity.enableEdgeToEdge(...)` styrer begge systembarer uden `Theme.kt` `SideEffect`.
  - **`IronLogScaffold` & Sticky Bundflader:** `padBottomInScaffold = onLog && !scaffoldState.isSessionFinished`. `AiStudioBottomBarSurface`, `CustomNumpad` og `PostSessionFlashScreen` bund-`Surface` strækker sig til fysisk bundkant med én `navigationBarsPadding()` indeni.
  - **Scroll-fades:** Både `PostSessionFlashScreen` og `AiExportScreen` lægger `.padding(innerPadding)` **før** `.scrollAwareFadeEdgesVertical(...)`.
- **7. Ønsket slutresultat:** Flimmerfri opstart på API 28–36, 0 bundhuller eller dobbelte insets, og blød fade ved overkanten af sticky footer på `PostSession` og `AI Coach`.
- **8. Relevante Kotlin-filer & XML:** `app/build.gradle.kts` (`androidx.core:core-splashscreen:1.0.1`), `res/values/themes.xml`, `res/values-night/themes.xml`, `AndroidManifest.xml`, `MainActivity.kt:61-109`, `ui/theme/Theme.kt:528-536`, `nav/IronLogScaffold.kt:405-431`, `CustomNumpad.kt:101-118`, `IronLogBottomSheet.kt:111-116`, `ui/screens/analytics/AiExportScreen.kt:429-439, 586-605`, `PostSessionFlashScreen.kt:188-209, 261-277`, `ExerciseLibraryScreen.kt:238-248`, `EditExerciseScreen.kt:684`.
- **9. Navigation / State management:** `MainActivity` læser `ThemeMode` i `lifecycleScope.launch` med `withTimeoutOrNull(250L)` → `ThemeMode.SYSTEM`.
- **10. Tekniske afhængigheder:** `androidx.core:core-splashscreen:1.0.1`.
- **11. Risiko og kompleksitet:** Mellem kompleksitet. Tjek `ShellInsetScreenshotTest` (`inset80`).
- **12. Acceptkriterier:**
  - `ShellInsetScreenshotTest` og `IronLogBottomSheetInsetTest` passerer med eksakt `1× navigationBarInset` (0 hul under `AiStudioBottomBarSurface` og `PostSessionFlashScreen`).
  - `post-session-report-large-font-light.png` og `shell-ai-export-2x-light.png` viser ren bund-fade over sticky footer uden halvt skåret tekst.
  - `MainActivity` koldstarts-splash blokerer aldrig over `250ms` ved langsom/mocket DataStore.

---

### `AP-09` — Android 14/15 Predictive Back, komplet `BackHandler`-stak & `ModalBottomSheet` `confirmValueChange`
- **1. Unikt opgave-ID:** `AP-09` · **`🟢 [Fri bane]`** · **Bølge `1B` (`Manifest`) + `1C` (`Backup`) + `3A/3D` (`Log`/`AiExport`)** *(Kilder: `R3-03`, `R5-10`, `QA3-05`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `AndroidManifest.xml`, `WorkoutCalendarScreen` (`"Edit sets"`), `ExerciseGridCard` (`"Remove sets"`), `ExerciseLibraryScreen` (`selectionMode` / batch-add), `AiExportScreen` (analyseret patch), `BackupScreen` (`isWorking` inkl. TopBar `←`) og `IronLogBottomSheet`s.
- **4. Eksisterende problem:** (1) `enableOnBackInvokedCallback="true"` mangler; (2) Back under `"Edit sets"` på dagens pas lukker appen, ignorerer `isDeleteMode`, kasserer `ExerciseLibrary`-batchvalg og uplaget AI-patch; (3) `BackupScreen`s TopBar `←` forbliver aktiv under `isWorking`, og en afbrudt restore kan halvere DB vs. DataStore (`QA3-05`); (4) en indre `BackHandler` i `ModalBottomSheet` konkurrerer med sheetets eget `DialogWindow`s `PredictiveBackHandler`.
- **5. Anbefalet ændring:** Aktivér `android:enableOnBackInvokedCallback="true"`, luk alle `BackHandler`-huller med korrekt prioritering (testet med åbent tastatur), lås TopBar `←` under `BackupScreen.isWorking`, og brug `rememberModalBottomSheetState(confirmValueChange = ...)` + `onDismissRequest` til dirty-state i `IronLogBottomSheet`s.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **`Today`:** `isDeleteMode` → `COMMIT_NUMPAD` → `CLOSE_CARD` → `EXIT_EDIT_SESSION` → `GO_TO_TODAY` → Predictive Back.
  - **`ExerciseLibraryScreen` & `AiExportScreen`:** Rydder `selectionMode` / spørger `"Discard N selected?"` eller `"Discard analyzed changes?"` (første Back lukker altid åben IME først!).
  - **`BackupScreen` & `IronLogBottomSheet`:** Under `isWorking == true` er både `BackHandler` og `CompactIndustrialTopBar`s `onBack` låst (`"Please wait until backup/restore finishes"`). Modale sheets bruger `confirmValueChange`.
- **7. Ønsket slutresultat:** Tabsfri Android 14–16 Predictive Back-navigation på både skærme og sheets, og 0 afbrudte restore-flows.
- **8. Relevante Kotlin-filer:** `AndroidManifest.xml:17`, `ui/components/IronLogBottomSheet.kt:88-97`, `WorkoutCalendarScreen.kt:67-79, 284-298`, `ExerciseGridCard.kt:141, 518-531`, `ExerciseLibraryScreen.kt:250-260`, `AiExportScreen.kt:328-336`, `BackupScreen.kt:235-245`.
- **9. Navigation / State management:** `WorkoutBackAction` udvides med `EXIT_EDIT_SESSION` og `DISMISS_DELETE_MODE`.
- **10. Tekniske afhængigheder:** Koordineres med `NonCancellable` restore i `AP-17`.
- **11. Risiko og kompleksitet:** Lav kompleksitet.
- **12. Acceptkriterier:**
  - `WorkoutBackActionTest` (med `UnconfinedTestDispatcher` + `runCurrent()`) verificerer, at Back under `isEditingCompletedSession` afslutter redigeringstilstand på både dagens dato og fortidsdato.
  - Under `BackupScreen.isWorking == true` forlader hverken System Back eller klik på TopBar `←` skærmen.
  - `ExerciseNotesSheet` dirty-guard bruger `confirmValueChange` / `onDismissRequest` uden konkurrerende `BackHandler`.

---

### `AP-10` — Android 13+ `POST_NOTIFICATIONS` UX med rationale & Settings-selvbetjening
- **1. Unikt opgave-ID:** `AP-10` · **`🟢 [Fri bane]`** · **Bølge `2` (`IronLogScaffold`) + `3D` (`Settings`)** *(Kilder: `R1-14`, `R2-02`, `R3-04`, `R4-12`, `R5-03`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `IronLogScaffold` permission-flow og `SettingsScreen` (`REST TIMER`). Goldens: `settings-dark.png`, `settings-light.png`, ny `settings-notifications-blocked-dark.png`.
- **4. Eksisterende problem:** `IronLogScaffold.kt:237-248` affyrer rå `POST_NOTIFICATIONS`-prompt uden rationale med tom `{ }` callback, og efter afvisning (eller OS-deaktiveret kanal) har `SettingsScreen` ingen synlig advarsel eller 1-kliks genaktivering.
- **5. Anbefalet ændring:** Håndtér `shouldShowRequestPermissionRationale`, gem først `askedNotificationPermission` i launcher-callbacken, og vis en `ON_RESUME`-opdateret statusrække øverst i `Settings -> REST TIMER` når OS-notifikationer eller timer-kanalerne (`CHANNEL_ID`/`DONE_CHANNEL_ID_V2`) er slået fra.
- **6. Konkrete UI/UX-løsningsforslag:**
  - I `Settings -> REST TIMER`: advarselsrække med `SignalRole.WARNING` (bruger nu `WarningContainerLight` fra `AP-04`): *"Lock-screen timer notifications off"* · *"Countdown and next-set alerts won't appear when the screen is locked"* + `[Turn on]`-knap til runtime-prompt eller `ACTION_APP_NOTIFICATION_SETTINGS` / `ACTION_CHANNEL_NOTIFICATION_SETTINGS`.
- **7. Ønsket slutresultat:** Brugeren opdager straks deaktiverede timernotifikationer og kan genaktivere dem med ét tryk.
- **8. Relevante Kotlin-filer:** `nav/IronLogScaffold.kt:230-248`, `nav/ScaffoldTimerViewModel.kt:30-38`, `ui/screens/settings/SettingsScreen.kt:122-167`, `SettingsViewModel.kt`.
- **9. Navigation / State management:** `LifecycleResumeEffect` i `SettingsScreen` opdaterer `areTimerNotificationsEnabled: Boolean`.
- **10. Tekniske afhængigheder:** Matcher kanal-ID `"workout_timer_done_v2"` i `AP-02`.
- **11. Risiko og kompleksitet:** Lav kompleksitet.
- **12. Acceptkriterier:**
  - `SettingsScreenTest` og `settings-notifications-blocked-dark.png` verificerer, at advarselsrækken vises når tilladelse/kanal er blokeret, og sender korrekt OS-intent ved `"Turn on"`.

---

### `AP-11` — IME / Fokus-disciplin & `CustomNumpad` markering, `Cancel` og hold-to-repeat
- **1. Unikt opgave-ID:** `AP-11` · **`🟢 [Fri bane]`** · **Bølge `3A` (`Log`/`Numpad`) + `3B` (`Builder`)** *(Kilder: `R1-10`, `R3-05`, `R5-20`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `ProgramNameField` (`ProgramBuilderHeader`), `EditExerciseScreen`, `PostWorkoutSurveySheet`, `CustomNumpad` og `ProgramBuilderNumpad`. Goldens: `numpad-dark.png`, `program-builder-dark.png`, `edit-exercise-dark.png`.
- **4. Eksisterende problem:** (1) `ProgramNameField` mangler `singleLine = true` + `ImeAction.Done` (indsætter `\n` i programtitler); (2) IME hænger åbent ved chip-/stepper-klik i `EditExerciseScreen` og `PostWorkoutSurveySheet`; (3) `NumpadEchoStrip` viser ikke visuelt om `isFirstKeystroke == true` (overskrivning) eller caret; (4) `⌫` og `±step` mangler `RepeatablePressBox`; (5) Builder-numpad mangler `onCancel`-rollback, nulstiller ikke `isFirstKeystroke` ved `±step`, og tillader `RPE 0.0`.
- **5. Anbefalet ændring:** Håndhæv `singleLine = true` + `ImeAction.Done` + automatisk `clearFocus()` ved skift til chips/numpad, vis `primaryContainer`-markering ved `isFirstKeystroke` vs. caret i `NumpadEchoValueText`, kobl `RepeatablePressBox` på `⌫`/`±step`, og tilføj `onCancel`-rollback + `1.0..10.0` RPE-clamp i Builder-numpad.
- **6. Konkrete UI/UX-løsningsforslag:**
  - `NumpadEchoValueText`: `isValueSelected == true` indrammer tallet i `primaryContainer` (`4.dp` radius); efter første tast eller `±step` skifter den til `2.dp` `primary` caret.
  - Hold-to-repeat på `⌫` (`70ms`) og `±step` (`TouchRole.TICK_REPEAT`). `×` (`Cancel`) i Builderens `NumpadEchoStrip` ruller `initialFieldSnapshot` tilbage.
- **7. Ønsket slutresultat:** Nul `\n` i navne, nul hængende IME over chips, og identisk forudsigeligt numpad i både Log og Builder.
- **8. Relevante Kotlin-filer:** `ui/components/CustomNumpad.kt:144-245, 345-375, 476-508`, `ui/screens/training/program/create/ProgramBuilderHeader.kt:146-205`, `ProgramBuilderScreen.kt:705-732`, `ProgramBuilderNumpad.kt:190-260`, `EditExerciseScreen.kt:400-510`, `PostWorkoutSurveySheet.kt:275-305`.
- **9. Navigation / State management:** `NumpadConfig` får `isValueSelected: Boolean = false`. `CustomNumpad` kalder `focusManager.clearFocus()` + `keyboardController?.hide()` ved åbning.
- **10. Tekniske afhængigheder:** Genbruger `RepeatablePressBox` (`IndustrialStepper.kt`).
- **11. Risiko og kompleksitet:** Mellem kompleksitet.
- **12. Acceptkriterier:**
  - `CustomNumpadTest` verificerer: `isValueSelected` før/efter første tast og `±step`, Builder `Cancel`-rollback, stripping af `\n` i `ProgramNameField` og `1.0f..10.0f` RPE-clamp.

---

### `AP-12` — `Today` Trænings-skal, Calendar Lock-in fix, `everySetLogged` Finish-bar & `FlowRow`-statuslinje
- **1. Unikt opgave-ID:** `AP-12` · **`🟠 [Udfordrer #4/35 og #92e]`** *(#4/35 skjuler bundnav ved udfoldet øvelseskort; i `v2` bevares bundnav på høje skærme når `effectiveViewportHeight >= 620.dp && !isNumpadOpen`. #92e viser `FinishWorkoutBar` efter første loggede sæt; i `v2` vises den kun ved `everySetLogged == true`, mens tidlig afslutning ligger i topbar `⋮` og `PartialDayBanner` for at eliminere permanent 184–280dp bundstak)* · **Bølge `2` (`Scaffold`) + `3A` (`Log`)** *(Kilder: `R1-17`, `R2-03`, `R2-14`, `R4-19`, `QA1-05`, `QA1-06`, `QA2-10`, `QA3-09`, `QA4-01`, `QA4-02`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `Today` (`IronLogScaffold`, `WorkoutCalendarScreen`, `WorkoutCalendarContent`, `DateStrip`, `RotationVolumeBar`). Goldens: `shell-today-active-nav-*.png`, `shell-today-2x-*.png`, `k1-musclebar-360dp-dark.png`.
- **4. Eksisterende problem:** (1) `v1`s `userScrollEnabled = !anyExpandedOnSettled` låser kalenderen ("Calendar Lock-in", `QA4-02`), fordi kort #1 auto-udfoldes ved `0` loggede sæt og skjuler `DateStrip`; (2) `FinishWorkoutBar` + `BottomNavBar` + `RestTimerBar` + `Snackbar` skaber en `184–320dp` bundstak (`QA4-01`); (3) `LiveSessionStatusLine` (`Row`) sprænger `360dp` ved `2.0×` hvis volumen-chip tilføjes (`QA3-09`), og `WorkoutLogTopBar` dobbelt-trunkerer title+subtitle (`QA1-05`); (4) `RotationVolumeBar` klipper `"Quads 10/10"` i højre fade-kant (`QA1-06`).
- **5. Anbefalet ændring:** Vis `FinishWorkoutBar` **kun når `everySetLogged == true`**; brug skaleringsbevidst bundnav-gate **`effectiveViewportHeight = windowHeight / fontScale.coerceAtLeast(1f) >= 620.dp`** (og `!isNumpadOpen && !isSessionFinished`); lås `HorizontalPager` **kun** når `isSwipeLocked = numpadOpen || (settledIsToday && hasActiveWorkout && loggedSetCount > 0 && anyExpandedOnSettled)` og vis klikbar `📅 <Dato / Måned> ▾`-chip i kompakt statuslinje; brug `FlowRow` i `LiveSessionStatusLine` + tonal chips med `12.dp` end-padding i `RotationVolumeBar`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Kalender & Dato-escape:** Over `DateStrip` vises `[📅 Dec 2026 ▾]` + `[↩ Today]`. Når `DateStrip` er skjult under aktiv træning, viser `LiveSessionStatusLine` (`FlowRow`) `"42 min · 9/14 sets"` · `"Muscles: 2/4 ▾"` · `"📅 Today ▾"` (enkelt-tap toggler `DateStrip` synlig inline!).
  - **`WorkoutLogTopBar` ved `>= 1.3×`:** Beholder `"Today"` som titel og maks 2 datapunkter i subtitlen (`"Lower · Wk 3"`, `maxLines = 2`).
  - **`RotationVolumeBar`:** Tonale chips (`"Chest 2/8"`, `"✓ Triceps 4/4"`) med `6.dp` mellemrum og `12.dp` slut-padding, så ingen chip klippes midt i et tal på `360dp`.
- **7. Ønsket slutresultat:** Nul Calendar Lock-in, nul dobbelt/tredobbelt bundstak, 0 utilsigtede swipes under aktive sæt, og læsbar status/muskelbar på `360dp` og `2.0×`.
- **8. Relevante Kotlin-filer:** `nav/IronLogScaffold.kt:220-229, 552-586, 744-777, 916-963`, `ui/screens/training/log/WorkoutCalendarScreen.kt:258-266, 628`, `WorkoutCalendarContent.kt:120-170`, `WorkoutCalendarComponents.kt:375-435`, `DateStrip.kt:83-215`.
- **9. Navigation / State management:** `bottomNavVisible(...)` beregner `effectiveViewportHeight = windowHeight / fontScale.coerceAtLeast(1f)`. `finishBarVisible = hasActiveWorkout && everySetLogged && !numpadOpen`.
- **10. Tekniske afhængigheder:** Koordineres med `AP-03` og `AP-19` (`useHaze`).
- **11. Risiko og kompleksitet:** Mellem kompleksitet. Opdatér `ShellChromeRulesTest` og `WorkoutSessionExpansionTest`.
- **12. Acceptkriterier:**
  - `HorizontalPager` har `userScrollEnabled == true` ved `0` loggede sæt og på fremtidige/afsluttede dage, men `false` når `loggedSetCount > 0` på dagens udfoldede pas eller når numpad er åbent.
  - `FinishWorkoutBar` vises kun når `everySetLogged == true`.
  - På `873dp` ved `fontScale = 1.0f` er `BottomNavBar` synlig med udfoldet kort og lukket numpad (`shell-today-active-nav-dark/light.png`); ved `fontScale = 2.0f` skjules `BottomNavBar` når et kort er udfoldet.
  - `k1-musclebar-360dp-dark.png` viser chips uden afklippet `"10/10"`.

---

### `AP-13` — Sætlogning & `CustomNumpad` ergonomi (`PREV`-mikrolinje uden 6. kolonne, tilstandsbevidst `"Log ✓"`/`"Update"`, long-press sæt-slet)
- **1. Unikt opgave-ID:** `AP-13` · **`🟠 [Udfordrer #144.3]`** *(#144.3 beslutter hurtig slet via enkelt-tap på sætnummeret; flyttes til long-press på sætnummer/række + `⋮ -> Remove sets` + TalkBack `CustomAccessibilityAction` pga. fejltryk mod `KG`-cellen; bevarer `#2a/76` `Next`-log på RPE)* · **Bølge `3A`** *(Kilder: `R1-17`, `R1-20`, `R2-06`, `R3-12`, `QA1-01`, `QA2-10`, `QA3-10`, `QA4-03`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `ExerciseGridCard`, `UnifiedSetRow`, `SwipeAdjustCell`, `CustomNumpad`, `WorkoutSessionInput`. Goldens: `workout-session-active-*.png`, `workout-session-collapsed-*.png`, `numpad-*.png`.
- **4. Eksisterende problem:** (1) `v1`s 6. `PREV`-kolonne ville krympe `KG/REPS/RPE` til `25–34dp` på `360dp` (`QA1-01`, `QA2-10`, `QA3-10`, `QA4-03`); (2) `v1`s `"Log set ✓"` (9 tegn) bryder `62–76dp` knapbredde, ekstra `"Done"` i `NumpadEchoStrip` overfylder striben, og ubetinget logning på primærknappen fejl-logger ved forberedelse i hvilepausen eller rettelse af afsluttede/fremtidige sæt (`QA4-03`); (3) enkelt-tap på sætnummer `1` ligger for tæt på `KG`-cellen; (4) `v1`s `RestTimerBar` underlinje sprænger `80dp` `WorkoutBottomSlotHeight` ved `1.0×` (`QA2-10`/`QA3-10`).
- **5. Anbefalet ændring:** Bevar det 5-kolonners sæt-grid (`0` ekstra kolonne på `<600dp`) og vis per-sæt historik som 1-tap kopierbar mikro-linje/chip under ulogget række (samt i `NumpadEchoStrip`); gør `CustomNumpad`s primære hjørneknap tilstandsbevidst og maks 5 tegn (**`"Log ✓"`** på ulogget aktuelt sæt, **`"Update"`** når `set.isCompleted || pageIsFuture`), bevar `#2a/76` `Next`-log på RPE og brug tap uden for numpad / Back til at gemme uden logning (0 ekstra `"Done"`-knap i `NumpadEchoStrip`); skift sæt-sletning til long-press + `⋮ -> Remove sets`; og bevar `80.dp` `RestTimerBar` (næste sæt vises i locked-screen notifikation fra `AP-02` og kun valgfrit i stacked/2-pane).
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Per-sæt `PREV`:** Under uloggede sætrækker vises en rolig klikbar mikro-linje/chip (`"Prev: 140 × 5 @ 8 ↵"`, `48dp` touch target via række-padding, `0dp` stjålet fra `KG/REPS/RPE`).
  - **Tilstandsbevidst `CustomNumpad`:**
    - `!set.isCompleted && !pageIsFuture`: Række 3 kol. 4 = `"Next →"` (cykler `KG → REPS → RPE` og logger på `RPE` jf. `#2a/76`), Række 4 kol. 4 = **`"Log ✓"`** (gemmer, logger sættet og starter hviletimeren i ét tryk).
    - `set.isCompleted || pageIsFuture`: Række 3 kol. 4 = `"Next →"` (skifter felt uden at logge), Række 4 kol. 4 = **`"Update"`** (gemmer værdien uden at genstarte hviletimer).
  - **Sæt-detaljer & `SwipeAdjustCell`:** Kollapsede kort med fastgjort note viser 1 linje (`"📌 Seat 4, pin B"`), aktivt kort har `3.dp` `primary` venstre kant og `[Note]`/`[⏱ 2:30]`-chips. `SwipeAdjustCell` viser flydende pille `48.dp` over fingeren under scrub. Long-press på sætnummer/række + `⋮ -> Remove sets` sletter med Undo.
- **7. Ønsket slutresultat:** `48dp`-sikre sætceller på `360dp`, 1-tryks sætlogning uden fejl-logning under pauser, per-sæt historik og 0 utilsigtede sletninger.
- **8. Relevante Kotlin-filer:** `ui/screens/training/log/ExerciseGridCard.kt:270-485, 719-805`, `WorkoutSetRowComponents.kt:85-93, 184-465, 508-680`, `WorkoutSessionInput.kt:30-145`, `WorkoutPageBuilders.kt` *(kun non-frozen `previousSetsByNumber`-mapping — rør aldrig `RD-R2`-frosne `adjustStrategyForBlock` på linje `127`!)*, `ui/components/CustomNumpad.kt:144-297, 320-366, 522`.
- **9. Navigation / State management:** `ExerciseWithSetsUi` får `previousSetsByNumber: ImmutableMap<Int, PreviousSetUi>`; `CustomNumpad` læser `canQuickLog = !set.isCompleted && !pageIsFuture`.
- **10. Tekniske afhængigheder:** Koordineres med `AP-03` (`48dp` kompakt højde) og `AP-21` (låst `UnifiedSetRow`).
- **11. Risiko og kompleksitet:** Mellem–Høj kompleksitet. Opdatér `NumpadNextLabelTest` og `WeightCellTapTest`.
- **12. Acceptkriterier:**
  - På `360dp` bevarer `KG`, `REPS`, `RPE` fuld bredde (`0` 6. kolonne); mikro-linje `"Prev: 140 × 5 @ 8 ↵"` kan tappes til udfyldning.
  - Tryk på `"Log ✓"` på `KG` logger ulogget sæt og starter hviletimer; tryk på `"Update"` på logget/fremtidigt sæt gemmer uden at starte hviletimer.
  - Enkelt-tap på sætnummer `1` åbner ikke slet-popup; long-press + `⋮ -> Remove sets` sletter med Undo.

---

### `AP-14` — Eliminér "Sheet-karrusellen" i Program Builder (kollapset top-chrome, `BringIntoView`, 0 FAB & `#97`-tro `ProgressionSheet`)
- **1. Unikt opgave-ID:** `AP-14` · **`🟠 [Udfordrer #5/76]`** *(#5/76 bruger redigeringsark ved tryk på kort i Builder; erstattes af inline-udfoldeligt kort med kollapset top-chrome for at fjerne luk-og-genåbn-flimren mod numpad — valgmulighed mod integreret sheet-keypad stilles i Ejer-Interview)* · **Bølge `0a` (VM-split) + `Bølge 3B` (`Builder`)** *(Kilder: `R1-10`, `R2-07`, `QA1-04`, `QA2-13`, `QA4-04`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `ProgramBuilderScreen`, `ProgramBuilderHeader`, `ProgramBuilderVolumeCard`, `ProgramBuilderExerciseCard`, `ProgramBuilderSheets` (`ProgressionStrategySheet`), `CustomProgressionBottomSheet`. Goldens: `program-builder-*.png`, `redesign-progression-sheet-*.png`, `progression-pair-360-*.png`.
- **4. Eksisterende problem:** (1) `ExerciseSlotEditSheet` lukker og genåbner ved hvert talfelt for at vise `CustomNumpad` + hopper gennem 3 sekventielle sheets; (2) `v1`s inline-kort kolliderer med `~310dp` fast top-chrome (`0dp` plads på `640dp`, `QA1-04`), svævende `IronLogExtendedFab` dækker `[Remove]` (`QA4-04`), træk af åbent kort i `ReorderableItem` får listen til at hoppe, og `"Program saved"` snackbar spammer under autosave; (3) `v1` erstattede `Custom` i progressions-arket i strid med `#97`.
- **5. Anbefalet ændring:** Fjern den svævende FAB (`+ Add exercise` i topbar + bund af dagliste); gør `ExerciseSlotCard` inline-ekspanderbart (med detach til `16.dp` `CardShape` + `8.dp` ekstra margin, `BringIntoViewRequester` pr. celle, `LaunchedEffect(slot.id, isExpanded)`-gate og særskilt `contentType`); **kollaps `ProgramBuilderHeader` (navnefelt) og `VolumeRotationCard`** til én `56dp`-titelrække så snart inline redigering med numpad er aktiv (`QA1-04`!); auto-commit numpad og auto-kollaps ved `onDragStarted` og dagskift; behold kun `"Saving… / Saved HH:MM"` som autosave-indikator; og saml `ProgressionStrategySheet` + `CustomProgressionBottomSheet` i ét ark der bevarer `#97` (`Block sync, Straight sets, Manual, Custom`) med alle 7 vægt-inkrementer (`0.25..5.0 kg`).
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Inline redigering uden klaustrofobi:** Når `expandedSlotUiKey != null && activeInput != null`, skifter toppen automatisk til en rolig `56dp` kontekstrække (`"← Lower 1 · Editing Squat"`), så det udfoldede kort har `240–390dp` luft over `CustomNumpad` selv på `640dp`-skærme. Ved drag (`ReorderableItem` `onDragStarted`) eller dagskift (`onToggleDayExpanded`) committes aktivt felt straks og `expandedSlotUiKey` sættes til `null`.
  - **Samlet `ProgressionSheet` (`#97`-tro):** Toppen viser de 4 faste valg: **`Block sync`**, **`Straight sets`**, **`Manual`**, **`Custom`** + alle 7 inkrement-chips (`0.25..5.0 kg`). Valg af **`Custom`** folder genvejene (`Double progression`, `HIT`) og back-off-reglerne ud *inline i samme ark* med `scrollAwareFadeEdgesVertical`.
  - **Alternativ for Ejer-Interview (`QA1-04` B):** Hvis ejeren foretrækker `#5/76`s modal-ark frem for inline-kort, kan `ExerciseSlotEditSheet` bevares med et indbygget kompakt taltastatur/hold-steppere inde i selve arket (`0` sheet-lukning).
- **7. Ønsket slutresultat:** 0 sheet↔numpad-flimmer, 0 FAB-overlaps eller drag-hop, god arbejdsplads selv på `640dp` og fuld `#97`-overholdelse.
- **8. Relevante Kotlin-filer:** `ui/screens/training/program/create/ProgramBuilderScreen.kt`, `ProgramBuilderHeader.kt`, `ProgramBuilderVolumeCard.kt`, `ProgramBuilderExerciseCard.kt`, `ProgramBuilderSheets.kt`, `CustomProgressionBottomSheet.kt`, `ProgramBuilderGridAndSheets.kt`, `ProgramBuilderModel.kt`, samt udskilte VM-filer fra `Bølge 0a`.
- **9. Navigation / State management:** `expandedSlotUiKey: String?` i `ProgramBuilderUiState` (`SavedStateHandle`); `Screen.ProgramOverview` flyttes ind i `bottomNavHiddenScreens` (`IronLogScaffold` fjerner den tunge `builderViewModel`-observation, `QA4-04`).
- **10. Tekniske afhængigheder:** Afhænger af `Bølge 0a` (split af `ProgramBuilderViewModel.kt` 1.448 l.) og `AP-05`. `RD-R2`-filer røres ikke!
- **11. Risiko og kompleksitet:** Høj værdi / Mellem–Høj kompleksitet.
- **12. Acceptkriterier:**
  - Tap på slot folder kortet ud inline; tap på `Reps`/`Start kg` åbner `CustomNumpad` med **0 `ModalBottomSheet`-skift**, og `ProgramBuilderHeader`/`VolumeRotationCard` kollapses så redigeringscellen har `BringIntoView` synlig på `360×640dp`.
  - Drag af et åbent slot eller klik på anden dag-tab auto-committer og kollapser kortet rent.
  - `ProgressionSheet` viser `#97`s 4 hovedvalg (`Block sync, Straight sets, Manual, Custom`) og alle 7 inkrementer (`0.25..5.0 kg`).

---

### `AP-15` — Kold-start Onboarding, `StarterSplitPreviewSheet` (tilgængelig trods 7 seed-programmer) & `onNavigateToLog`
- **1. Unikt opgave-ID:** `AP-15` · **`🟢 [Fri bane]`** · **Bølge `3A` (`Today`) + `3B` (`Program`)** *(Kilder: `R1-12`, `R2-04`, `QA1-14`, `QA2-04`, `QA4-10`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `Today` uden aktivt program, `TrainingProgramListScreen`, `ProgramBuilderScreen` (`onNavigateToLog`). Goldens: `workout-calendar-no-program-*.png`, `program-list-populated-*.png`, ny `starter-split-preview-*.png`.
- **4. Eksisterende problem:** (1) `v1` påstod fejlagtigt at Today mangler ad-hoc pas (`"+ Start empty workout"` findes allerede, `QA1-14`/`QA4-10`) — det reelle problem er, at `"Pick a program"` kun er en dæmpet sekundær knap, mens `"Copy from history"` vises ved `0` historiske pas; (2) `DataSeeder` seeder **7 præ-byggede programmer** (`ProgramSeedData.kt:574-582`), så nye brugere ser aldrig `StarterSplitCard`s, der kun vises når `programs.isEmpty()` (`QA2-04`); (3) `onNavigateToLog` i `ProgramBuilderScreen.kt:113` er 100 % død/ubrugt; (4) bundfanen beholdes som `"Program"` jf. `#1` og `126.3` (72dp labelbudget).
- **5. Anbefalet ændring:** Opgradér `"Pick a program"` på `Today` uden aktivt program til primær CTA (`EmptyStateCompact(primaryAction = true)` over sekundær `"+ Start empty workout"`); skjul `"Copy from history"` når `hasCompletedHistory == false`; tilføj `StarterSplitPreviewSheet` med progressionsvalg (*Double Progression* vs. *Block sync*) og `"Activate & go to Today"`, tilgængelig **både** ved tom liste OG via `"+ New program"`-arket på `TrainingProgramListScreen` (selvom de 7 seed-programmer findes); og forbind `onNavigateToLog` i `ProgramBuilderHeader` (`"Open Today ›"` når programmet er aktivt).
- **6. Konkrete UI/UX-løsningsforslag:**
  - `Today` uden program: Primær blå `"Pick a program"` → `Program`-fane; sekundær `"+ Start empty workout"` → åbner straks `QuickExercisePickerSheet`. Ved første sæt uden historik vises hint `"Set kg"`.
  - `"+ New program"`-ark på `TrainingProgramListScreen`: Viser `"Blank custom program"` + de 3 hurtige `"Starter templates"` (åbner `StarterSplitPreviewSheet`).
- **7. Ønsket slutresultat:** Klar vej fra koldstart eller nyt program til første aktive træningspas på `Today` uden død `onNavigateToLog`-kode.
- **8. Relevante Kotlin-filer:** `ui/components/EmptyStates.kt:45-109`, `domain/StarterSplits.kt`, `ui/screens/training/program/create/TrainingProgramListScreen.kt:255-360, 756-800`, `TrainingProgramListViewModel.kt:225-245`, `ProgramBuilderScreen.kt:113`, `ProgramBuilderHeader.kt`, `WorkoutCalendarComponents.kt:130-200`.
- **9. Navigation / State management:** `ProgramListUiEvent.NavigateToToday` router til `Screen.WorkoutUnified`; `WorkoutSessionUiState` eksponerer `hasCompletedHistory: Boolean`.
- **10. Tekniske afhængigheder:** Ingen Room-migration. Afstemt med `DataSeeder` (`AP-18`).
- **11. Risiko og kompleksitet:** Lav–Mellem kompleksitet.
- **12. Acceptkriterier:**
  - `StarterSplitPreviewSheet` kan åbnes både fra `"+ New program"` (når de 7 seed-programmer er i DB) og fra tom liste; `"Activate & go to Today"` aktiverer og lander på `Screen.WorkoutUnified`.
  - `onNavigateToLog` i `ProgramBuilderScreen` har 0 ubrugte advarsler og navigerer til `Today`.
  - Ved `0` afsluttede/historiske pas vises `"Copy from history"` ikke.

---

### `AP-16` — Forenet Øvelsesvælger (`QuickExercisePickerSheet`) & Databasedrevet `BrandNamePickerSheet`
- **1. Unikt opgave-ID:** `AP-16` · **`🟢 [Fri bane]`** · **Bølge `3A` (`Log` picker) + `3C` (`Library`/`EditExercise`)** *(Kilder: `R2-05`, `R2-16`, `R5-08`, `QA1-07`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `QuickExercisePickerSheet` (Today), `ExerciseLibraryScreen`, `BrandPickerBottomSheet` og `EditExerciseScreen` (`Choose brand`). Goldens: `picker-*.png`, `brand-picker-*.png`, `exercise-library-*.png`, `create-exercise-*.png`.
- **4. Eksisterende problem:** (1) `WorkoutCalendarScreen.kt:373` sender ikke `favoriteIds` ind i `QuickExercisePickerSheet`; (2) `Swap exercise` forudvælger ikke muskelgruppe, og `+ Add exercise` mangler multi-select; (3) `VariantGroup` viser kun `BrandPickerBottomSheet` / `+ Add brand variant` når `variants.size > 1`; (4) `EditExerciseScreen`s `"Choose brand"`-ark bruger kun 10 statiske presets og ignorerer brugeroprettede brands i SQLite; (5) `ExerciseFilterBar` i `QuickExercisePickerSheet` og `ExerciseLibrary` bør bruge korte labels (`"Muscle ▾"`, `"Equipment ▾"` fra `QA1-07`).
- **5. Anbefalet ændring:** Send `favoriteExerciseIds` + `swapTargetMuscle` ind i `QuickExercisePickerSheet` + tilføj multi-select ved `+ Add exercise`; gør `Add brand variant` tilgængelig på alle `MACHINE`/`CABLE`-øvelser fra variant #1; og erstat `EditExerciseScreen`s statiske brand-ark med en delt, databasedrevet `BrandNamePickerSheet` (`observeDistinctBrands()` + presets + live søgning + `+ Use "<query>"`).
- **6. Konkrete UI/UX-løsningsforslag:**
  - `Swap exercise`: Åbner med øvelsens primære muskel valgt som chip (1-tap `×` fjerner filter) og `★ Favorites` synlig.
  - `+ Add exercise`: 1-tap eller check af flere + `[Add N exercises]`-footer.
  - `BrandNamePickerSheet`: Case-insensitiv deduplikeret liste af DB-brands + 10 standard-presets.
- **7. Ønsket slutresultat:** 2-tryks maskinbytte i træningscenteret og fuld brand-konsistens fra variant #1.
- **8. Relevante Kotlin-filer:** `data/local/ExerciseDao.kt`, `data/repository/ExerciseRepository.kt`, `ui/screens/training/log/WorkoutCalendarScreen.kt:373-431`, `QuickExercisePickerSheet.kt`, `ui/screens/training/exercises/library/BrandPickerBottomSheet.kt`, `EditExerciseScreen.kt:114-118, 586-687`, `EditExerciseViewModel.kt`, `ExerciseLibraryViewmodel.kt:455-475`, `ExerciseLibraryList.kt`.
- **9. Navigation / State management:** `WorkoutSessionViewModel` eksponerer `favoriteExerciseIds` og `swapTargetMuscle`.
- **10. Tekniske afhængigheder:** Ingen Room-migration (kun `SELECT DISTINCT brand` i `ExerciseDao`).
- **11. Risiko og kompleksitet:** Mellem kompleksitet.
- **12. Acceptkriterier:**
  - `QuickExercisePickerSheetTest` bekræfter `★ Favorites` og forudvalgt `Chest` ved swap på Bench Press.
  - Brugeroprettet brand `"Panatta"` optræder søgbart i `EditExerciseScreen -> Choose brand`.
  - En `MACHINE`-øvelse med kun 1 brand har `"Add brand variant"` i menu og detaljeark.

---

### `AP-17` — Backup-synlighed, sikkert Android 12+ `<device-transfer>` (5-domæne cloud-lås + WAL + SAF-tjek) & `RestoreConfirmDialog`
- **1. Unikt opgave-ID:** `AP-17` · **`🟢 [Fri bane]`** · **Bølge `0b-1` (`bools.xml` default) + `1B` (`Manifest`) + `1C` (`Backup`)** *(Kilder: `R2-09`, `R3-07`, `R5-10`, `QA3-03`, `QA3-05`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `BackupScreen`, `RestoreConfirmDialog`, `BackupViewModel`, `BackupRepository`, `AndroidManifest.xml`, `data_extraction_rules.xml`, `backup_rules.xml`. Goldens: `log-backup-working-dark.png`, `backup-dark.png`, `restore-dialog-dark.png`.
- **4. Eksisterende problem:** (1) `LoadingArea("Working")` ligger under folden i `BackupScreen.kt:380`; (2) `allowBackup="false"` blokerer `<device-transfer>`, men aktiveres `@bool/allow_backup = true` på API 31+ uden at ekskludere alle 5 domæner i `<cloud-backup>`, lækker `sharedpref`/`root`/Glance-DataStores til Google Cloud (`QA3-03`!); (3) rå kopiering af `.db-shm` og u-checkpointet `.db-wal` risikerer korruption ved telefonskift; (4) `persistedUriPermissions` overføres aldrig ved D2D, så `Auto-backup: ON` fejler med `SecurityException` på ny telefon (`QA3-03`); (5) `RestoreConfirmDialog` mangler advarsel ved ældre backup; (6) `BackupRepository.restore()` mangler `NonCancellable` om DB+DataStore, og in-memory caches kræver `"restart recommended"`.
- **5. Anbefalet ændring:** Vis `LinearProgressIndicator` øverst under topbaren + aktiv spinner på knap; ryk *Automatic backup* op med sky-mappe-tip; aktivér `@bool/allow_backup = true` (API 31+) med **alle 5 domæner eksplicit ekskluderet i `<cloud-backup>`**, ekskludér `.db-shm` i `<device-transfer>`, kør `PRAGMA wal_checkpoint(PASSIVE)` efter afsluttet pas, og tjek `persistedUriPermissions` ved opstart; pak `BackupRepository.restore()` i `withContext(NonCancellable)`; vis dato- og pas-delta i `RestoreConfirmDialog`; og udsend `onDatabaseRestored: SharedFlow<Unit>`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - `res/xml/data_extraction_rules.xml` `<cloud-backup>`: eksplicit `<exclude>` på `root`, `file`, `database`, `sharedpref`, `external` (`path="."`). `<device-transfer>`: inkluderer Room-DB + DataStore, men `<exclude domain="database" path="ironlog_database.db-shm" />`.
  - `BackupViewModel`: tjekker `contentResolver.persistedUriPermissions`; mangler skrivetilladelsen på ny telefon, vises `SignalRole.WARNING` *"Reconnect backup folder on this phone"*.
  - `RestoreConfirmDialog`: før/efter-sammenligning + `SignalRole.WARNING`-banner når backup er ældre/har færre pas end telefonen.
- **7. Ønsket slutresultat:** 100 % cloud-fri privatlivsgaranti, sikkert telefonskift på Android 12+, og atomar restore uden app-genstart.
- **8. Relevante Kotlin-filer & XML:** `AndroidManifest.xml:18`, `res/values/bools.xml`, `res/values-v31/bools.xml`, `res/xml/data_extraction_rules.xml`, `res/xml/backup_rules.xml`, `ui/screens/backup/BackupScreen.kt:205-256, 380-435`, `BackupViewModel.kt:256-281`, `data/repository/BackupRepository.kt:287-314`, `ui/screens/training/log/PageSupportCaches.kt`.
- **9. Navigation / State management:** `BackupRepository.onDatabaseRestored: SharedFlow<Unit>` observeres af `WorkoutSessionViewModel` og `PageSupportCaches`.
- **10. Tekniske afhængigheder:** Koordineres med `AP-09` (`isWorking` lås på Back og TopBar `←`).
- **11. Risiko og kompleksitet:** Mellem–Høj kompleksitet (sikkerhedskritisk XML- og DB-kontrakt).
- **12. Acceptkriterier:**
  - XML-test/inspektion verificerer at alle 5 domæner (`root, file, database, sharedpref, external`) er ekskluderet i `<cloud-backup>`, og at `ironlog_database.db-shm` er ekskluderet i `<device-transfer>`.
  - `BackupRepositoryTest` verificerer at `restore()` gennemfører både Room-DB og DataStore under coroutine-cancellation af kalder-scope (`NonCancellable`), og at manglende `persistedUriPermissions` viser reconnect-advarsel.
  - `log-backup-working-dark.png` viser topbar-`LinearProgressIndicator`; `"restart recommended"` udgår.

---

### `AP-18` — Livscyklus, Process Death-sikring, persisteret `TimerNextSetSnapshot` & ikke-blokerende `DataSeeder`
- **1. Unikt opgave-ID:** `AP-18` · **`🟢 [Fri bane]`** · **Bølge `1D` (`DataSeeder`/`TimerManager`) + `3A/3B/3D` (UI state)** *(Kilder: `R3-06`, `R5-15`, `QA2-04`, `QA3-14`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `DataSeeder`, `MyMenuApp`, `TimerManager`, `UserPreferencesRepository`, `VolumeCockpitScreen`, `RenameProgramDialog`, `RenameDayDialog`, `EditExerciseScreen`, `AnalyticsViewModel`, `WorkoutSessionViewModel` (`PostSessionFlashScreen`).
- **4. Eksisterende problem:** (1) `remember` i stedet for `rememberSaveable` på åbne ark/dialoger; (2) `AnalyticsViewModel` og `PostSessionFlashScreen` taber state ved process death; (3) `TimerManager` mister `totalSeconds` og **`nextSet`-konteksten** (`QA3-14`) ved process death, og `ON_START` kan fejle bag keyguard; (4) `v1`s foreslåede blokerende `DataSeeder.isReady`-gate i `IronLogScaffold` bryder alle 285 JVM-/Roborazzi-tests (`QA2-04`), forsinker koldstart på eksisterende DB (`QA3-14`) og risikerer deadlock uden `finally` samt holder SQLite write-lock over DataStore I/O.
- **5. Anbefalet ændring:** Pak **kun** SQLite-writes i `DataSeeder` i `db.withTransaction` (`prefs.isDataSeeded`/`markDataSeeded` udenfor!) med `isSeedingInProgress: StateFlow<Boolean>` (`initial = false`, nulstillet i `finally`, bruges **kun** til at skjule *Empty State* mens `items.isEmpty()`); persistér `TimerNextSetSnapshot` + `timer_total_seconds` i DataStore og genstart FGS fra `LifecycleResumeEffect` (`ON_RESUME`) med `runCatching`; og tilføj `rememberSaveable` + `SavedStateHandle` på skærme/VM'er.
- **6. Konkrete UI/UX-løsningsforslag:**
  - Koldstart på eksisterende DB tager fortsat `~0.8s` uden skeleton-forsinkelse; 0 Roborazzi-tests påvirkes (`isSeedingInProgress` starter `false`).
  - Efter process death under aktiv hvile genskabes både progress, nedtælling og `"Up next: Set N · kg × reps"` i `WorkoutTimerService`.
- **7. Ønsket slutresultat:** Fuld rotation- og process death-stabilitet uden koldstartsforsinkelse eller test-deadlocks.
- **8. Relevante Kotlin-filer:** `MyMenuApp/MyMenuApp.kt:19-34`, `data/seed/DataSeeder.kt:10-32`, `data/repository/UserPreferencesRepository.kt`, `domain/TimerManager.kt:73-120`, `nav/IronLogScaffold.kt`, `AnalyticsViewModel.kt:173-200`, `WorkoutSessionViewModel.kt:150-175, 355-389`, `VolumeCockpitScreen.kt:120-130`, `TrainingProgramListScreen.kt:412-450`, `ProgramBuilderDayTabs.kt:547-595`, `EditExerciseScreen.kt:591`.
- **9. Navigation / State management:** `SavedStateHandle`-nøgler i `AnalyticsViewModel`, `WorkoutSessionViewModel` (`ws_finished_report_epoch_day`) og `ProgramBuilderViewModel`.
- **10. Tekniske afhængigheder:** `LifecycleResumeEffect` (`ON_RESUME`) sikrer lovlig FGS-start på Android 12–16.
- **11. Risiko og kompleksitet:** Mellem kompleksitet.
- **12. Acceptkriterier:**
  - `StateSurvivalTest` (med `UnconfinedTestDispatcher` + `runCurrent()` for `WorkoutSessionViewModel`) verificerer overlevelse for `VolumeCockpit`-ark, `RenameDayDialog`, `AnalyticsViewModel`, `PostSessionFlashScreen` og `TimerManager` (`totalSeconds` + `TimerNextSetSnapshot`).
  - `DataSeederTest` verificerer atomar SQLite-rollback uden DataStore I/O inde i transaktionen, og at `isSeedingInProgress` altid vender tilbage til `false` i `finally`.

---

### `AP-19` — Compose Recomposition (`isEditingRow`), `Haze`-kontrakt (`API >= S`), `LocalWindowInfo`, `drawWithCache` & Sparkline-farvesynk
- **1. Unikt opgave-ID:** `AP-19` · **`🟠 [Udfordrer #144.7]`** *(#108, #110 og #144.7 forbyder rød `error`-farve på styrkegrafer — overholdes 100 %! Vi udfordrer kun `#144.7`s halvdel-mod-halvdel-støjbånd, så både `E1rmSparkline` og `deltaSignalRole` følger det viste afrundede endpoint-delta `roundedDelta > 0 -> tertiary`, `<= 0 -> onSurfaceVariant`)* · **Bølge `2` (`Scaffold`) + `3A` (`Log`) + `3D` (`Analytics`)** *(Kilder: `R1-18`, `R1-20`, `R5-05`, `R5-06`, `R5-07`, `QA1-08`, `QA2-05`, `QA3-09`, `QA3-11`, `QA4-01`, `QA4-07`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `WorkoutSessionScreen`, `ExerciseGridCard`, `UnifiedSetRow`, `HorizontalPager`, `IronLogScaffold` + `BottomNavBar` (`Haze`), `ProgressScreen` (`E1rmSparkline`, `deltaSignalRole`), `ExerciseDetailSheet` (`InteractiveExerciseChart`), `LogBodyweightSheet` (`BodyweightTrendSection`). Goldens: `progress-screen-dark.png`, `shell-progress-2x-dark.png`, `workout-active-*.png`.
- **4. Eksisterende problem:** (1) 21 aktive `activeInputFlow`-collectors pr. udfoldet 5-sæts kort + `beyondViewportPageCount = 2` (`v1`s forslag om at hoiste `currentValue` til `WorkoutSessionScreen` ville udløse recomposition på hvert ciffertryk, `QA2-05`!); (2) `hazeSource` tændes ubetinget, også på Android 9–11 (`minSdk = 28`, hvor `RenderEffect` mangler og teksten bløder igennem i `shell-progress-2x-dark.png`) og på `Today`, hvilket giver spøgelses-blur hvis `BottomNavBar` stadig får `hazeState` (`QA4-01`), og `BoxWithConstraints` kan ikke erstattes af `Modifier.layout` (`QA2-05`); (3) `InteractiveExerciseChart` & `BodyweightTrendSection` allokerer `Path`/`Brush` pr. frame; (4) `v1` foreslog ulovlig rød `error`-sparkline (`QA2-05`, `QA3-11`, `QA4-07`).
- **5. Anbefalet ændring:** Behold `SessionInputProjection` i `WorkoutSessionScreen` og send kun `isEditingRow = (activeSetId == set.id)` ned til `UnifiedSetRow` (kun den ene aktive række collector `activeInputFlow`, **0 recompositions i andre rækker/kort**); sænk `beyondViewportPageCount = 1`; sæt `val useHaze = showBottomBar && !onLog && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S` og send **`hazeState = hazeState.takeIf { useHaze }`** til `BottomNavBar` (med `0.94f` haze-alpha / `0.98f` opak fallback); erstat `BoxWithConstraints` med `LocalWindowInfo.current.containerSize.width`; flyt `Path`/`Brush` til `drawWithCache` hvor `selectedIndex` **kun** læses i `onDrawBehind`; og synkronisér både `E1rmSparkline` (beholder `#110` split-fill!) og `deltaSignalRole` med `roundedDelta > 0 -> tertiary`, `<= 0 -> onSurfaceVariant` (**aldrig `error`**).
- **6. Konkrete UI/UX-løsningsforslag:**
  - `E1rmSparkline` + `deltaSignalRole`: `+3 kg` / `+7 kg` vises grøn (`tertiary`) i både graf og tekst; `0 kg` / `-5 kg` vises neutralt i `onSurfaceVariant`/`outline` (overholder `#108` og `#110`).
  - `BottomNavBar`: På Android 9–11 (`< API 31`) og på `Today` bruges ren opak `navSurface.copy(alpha = 0.98f)` uden `hazeEffect`; på `Progress` (`API >= 31`) bruges `0.94f` alpha så tekst ikke bløder igennem.
- **7. Ønsket slutresultat:** 0 recomposition-spild under numpad-tastning, skarp bundnavigation på alle API-niveauer (28–36), 120 Hz graf-scrubbing og konsistent graf+delta-farve.
- **8. Relevante Kotlin-filer:** `ui/screens/training/log/WorkoutSessionScreen.kt:142-144`, `WorkoutCalendarScreen.kt:238`, `ExerciseGridCard.kt:172-184`, `WorkoutSetRowComponents.kt:201-225`, `nav/IronLogScaffold.kt:301, 400, 425, 972-1039, 1108`, `ui/screens/analytics/ProgressScreenComponents.kt:463-466, 553-678`, `ProgressScreen.kt:678-688`, `ExerciseDetailSheet.kt:435-528`, `LogBodyweightSheet.kt:655-715`.
- **9. Navigation / State management:** `SessionInputProjection` (`distinctUntilChanged()`) styrer `isEditingRow: Boolean`.
- **10. Tekniske afhængigheder:** Koordineres med `AP-12` (bundnav-synlighed) og `AP-33` (Progress-kort).
- **11. Risiko og kompleksitet:** Mellem kompleksitet.
- **12. Acceptkriterier:**
  - Recomposition-tællertest bekræfter **0 recompositions** i Kort B og i ikke-aktive rækker når brugeren taster cifre i Kort A.
  - `progress-screen-dark.png` og `-light.png` viser grøn (`tertiary`) sparkline + grøn `+3 kg`/`+7 kg`-tekst, og **0** forekomst af `error`-rød på negativt delta (verificeret i `SparklineColorTest`).
  - `InteractiveExerciseChart` & `BodyweightTrendSection` allokerer 0 `Path`/`Brush` i `onDrawBehind` når `selectedIndex` ændres.
  - `BottomNavBar` modtager `hazeState == null` når `onLog == true` eller `API < 31`.

---

### `AP-20` — 100 % `Lucide`-ikoner & konsolidering af Dialoger, Sheets og `IronLogSelectableRow`
- **1. Unikt opgave-ID:** `AP-20` · **`🟢 [Fri bane]`** · **Bølge `0b` (`IronLogDialogs`, `IronLogSelectableRow`) + `3A/3B` (`Sheets`/`Dialoger`) + `4A` (`Icons.*` rest-sweep & gate)** *(Kilder: `R1-05`, `R1-08`, `R2-18`, `R3-13`, `R4-11`, `R5-11`, `R5-20`, `QA2-15`, `QA3-05`, `QA3-06`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `BottomNavDestination`, 15+ skærme med M2 `Icons.*`, 5 rå `AlertDialog`s, 4 `DatePickerDialog`s, `IronLogSheetHeader`, `IronLogSelectableRow` (`IronLogBottomSheet.kt:192`) og `ExerciseNotesSheet`. Goldens: `program-builder-rename-day-light.png`, `workout-notes-sheet-*.png`, `dialog-text-input-*.png`, `dialog-info-*.png`.
- **4. Eksisterende problem:** (1) Ikonblanding mellem `Lucide` og M2 `Icons.*` (inkl. `BottomNavDestination.kt:36-37`); (2) 5 rå `AlertDialog`s + 4 duplikerede `DatePickerDialog`s; (3) `v1` ville oprette ny `IronLogSelectableRow.kt` med `primary.copy(alpha = 0.08f)` selvom `IronLogSelectableRow` allerede findes i `IronLogBottomSheet.kt:192` med `secondaryContainer` + `SelectedOutline` (`QA3-06`!); (4) `v1` ville ændre `ExerciseNotesSheet`s faner til `["Setup note", "Session note"]` og derved slette hele `"History (N)"`-fanen (`QA3-06`!).
- **5. Anbefalet ændring:** Migrér alle `Icons.*` til `Lucide` og fjern `material-icons-extended`; indfør `IronLogTextInputDialog`, `IronLogInfoDialog`, `IronLogDatePickerDialog` (håndhævet af `:app:designRules` med `\bAlertDialog\s*\(` + `exemptPaths`); genbrug og udbyg eksisterende `IronLogSelectableRow` (`IronLogBottomSheet.kt:192`) med `DESIGN.md`-tokens (`secondaryContainer` + `SelectedOutline`); giv `IronLogSheetHeader` `semantics { heading() }`; og opgradér `ExerciseNotesSheet` med `IronLogSheetHeader` (`×`) + `IronLogSegmentedControl` der **bevarer `["Current note", "History (N)"]`** + `confirmValueChange` dirty-guard.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **`ExerciseNotesSheet`:** Faner **`["Current note", "History (N)"]`** i `IronLogSegmentedControl`. `"Current note"` beholder session-note + `"Pin to exercise"`; `"History (N)"` bevarer al historik. Dirty-lukning via `confirmValueChange` (`AP-09`).
  - **`IronLogSelectableRow` (i `IronLogBottomSheet.kt:192`):** Enkelt-select bruger `Role.RadioButton`, multi-select `Role.Checkbox` (`6.dp`-tilpasset eller standard `InputShape` `8.dp`), `52.dp` min-højde, `secondaryContainer` + `1.dp SelectedOutline`.
  - **`IronLogDialogs.kt`:** `IronLogTextInputDialog` med auto-fokus, `TextRange(0, len)`, `singleLine = true`, `ImeAction.Done`, disabled `Save` når `trimmed.isEmpty() || trimmed == initialTrimmed`.
- **7. Ønsket slutresultat:** Ensartet 100 % `Lucide`-ikonsystem, fejlfrie hvide/mørke dialoger og bevaret notehistorik.
- **8. Relevante Kotlin-filer & Gradle:** `gradle/libs.versions.toml`, `app/build.gradle.kts`, `gradle/design-rules.gradle.kts`, `nav/BottomNavDestination.kt:30-45`, `ui/components/IronLogBottomSheet.kt:192-255`, `IronLogSheetHeader.kt`, ny `ui/components/IronLogDialogs.kt`, `ui/screens/training/log/ExerciseNotesSheet.kt:213-285`, `ProgramBuilderDayTabs.kt:547-595`, `TrainingProgramListScreen.kt:412-450`, `WorkoutCalendarScreen.kt`, `LogBodyweightSheet.kt`, `CustomDateRangeSheet.kt`.
- **9. Navigation / State management:** Ingen ruteændring.
- **10. Tekniske afhængigheder:** `:app:designRules` reglerne `ICON-lucide-only` og `DIALOG-ironlog-only` (med `exemptPaths = listOf("ui/components/IronLogConfirmDialog.kt", "ui/components/IronLogDialogs.kt")`, `QA2-15`).
- **11. Risiko og kompleksitet:** Mellem kompleksitet.
- **12. Acceptkriterier:**
  - `material-icons-extended` er fjernet, og `:app:designRules` fejler ved import af `androidx.compose.material.icons` eller rå `\bAlertDialog\s*\(` uden for exempt-filer.
  - `workout-notes-sheet-dark.png` viser `IronLogSegmentedControl` med `"Current note"` og `"History (N)"` samt `×`-knap.
  - `dialog-text-input-light/dark.png` og `dialog-info-light/dark.png` passerer.

---

### `AP-21` — Tilgængelighed: TalkBack-scrubbing (`progressBarRangeInfo` + `stateDescription`), låst `UnifiedSetRow`-knude, `48dp` targets & skalerbar `KeyLiftUnitToggle`
- **1. Unikt opgave-ID:** `AP-21` · **`🟢 [Fri bane]`** · **Bølge `0b` (`Theme.kt`/`ChipColors`) + `3A/3B/3D` + `4A` (A11Y-sweep)** *(Kilder: `R2-14`, `R2-15`, `R4-03`, `R4-05`, `R4-06`, `R4-08`, `R4-09`, `R4-10`, `R4-11`, `R4-19`, `R5-20`, `QA1-11`, `QA2-08`, `QA3-07`, `QA3-08`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `Theme.kt` (`ironLogScaleIndependentFloor`), `ProgressScreen.kt` (`KeyLiftUnitToggle`), `ChipColors.kt` (`IronLogSegmentedControl`), `DateStrip.kt`, `ExerciseDetailSheet.kt`, `LogBodyweightSheet.kt`, `CycleStrip.kt`, `UnifiedSetRow`, `SwipeAdjustCell`, 5 kort med nested clickables, alle 18 sheets. Golden: `shell-progress-2x-dark.png`, `cycle-strip-13-dark.png`.
- **4. Eksisterende problem:** (1) `v1` ville fjerne `/ fontScale` fra `ironLogScaleIndependentFloor`, hvilket bryder `TextAutoSize`-gulvene ved `2.0×` — den reelle fejl i `"kg | ×BW"` er fast `Modifier.width(116.dp)` i `ProgressScreen.kt:551` og manglende `sharedSegmentFontSize` i `ChipColors.kt` (`QA2-08`!); (2) `v1` manglede `progressBarRangeInfo` + `stateDescription` sammen med `setProgress` på grafer og `CycleStrip` (`QA3-08`!); (3) `AP-21` + `AP-25` kolliderede om låst `UnifiedSetRow` (`QA3-07`!); (4) `DateStrip` `"Td"`, `CycleStrip` 33 stops, `<48dp` targets og indlejrede clickables.
- **5. Anbefalet ændring:** **Behold `/ fontScale`** i `ironLogScaleIndependentFloor`; fjern fast `116.dp` på `KeyLiftUnitToggle` (`widthIn(min = 116.dp)`) og tilføj `sharedSegmentFontSize` via `rememberTextMeasurer()` i `IronLogSegmentedControl`; sæt **både `progressBarRangeInfo`, `stateDescription` og `setProgress`** på grafer og `CycleStrip`; foren låst `UnifiedSetRow` til én klikbar `Role.Button`-knude med `"Unlock workout to edit"` (0 disabled børn!); hæv touch targets til `48×48dp` (jf. `AP-03`/`AP-07`); fjern `"Td"` (kontekst `"Today"` i header + `onClickLabel`); løft sekundære kortknapper til `CustomAccessibilityAction`s (inkl. `ProgramCard` fra `QA1-11`); og sikr `verticalScroll` + `imePadding` i alle sheets.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Låst `UnifiedSetRow` (`isReadOnly == true`):** Børneceller har `.clickable` slået fra; selve rækken har `.clickable(onClickLabel = "Unlock workout to edit") { onLockedRowTap() }` + `.clearAndSetSemantics { contentDescription = "Set 1: 100 kilograms for 5 reps at RPE 8, completed"; role = Role.Button; onClick(label = "Unlock workout to edit") { onLockedRowTap(); true } }`.
  - **TalkBack-scrubbing (`InteractiveExerciseChart`, `BodyweightTrendSection`, `CycleStrip`):** Sætter alle tre egenskaber (`ProgressBarRangeInfo`, `stateDescription`, `setProgress`), og `CycleStrip`s dekorative akse-`Text` får `clearAndSetSemantics {}`.
- **7. Ønsket slutresultat:** Ægte TalkBack- og Switch Access-kompatibilitet på fysisk Android, ens `"kg | ×BW"` ved `2.0×`, og 0 nested clickables eller `<48dp` kontroller.
- **8. Relevante Kotlin-filer:** `ui/theme/Theme.kt:276-290`, `ui/components/ChipColors.kt:222-294`, `ui/screens/analytics/ProgressScreen.kt:534-555`, `ExerciseDetailSheet.kt:403-439`, `LogBodyweightSheet.kt:554-600`, `ui/screens/training/volume/CycleStrip.kt:84-207`, `ui/screens/training/log/DateStrip.kt`, `WorkoutSetRowComponents.kt:212-462`, `TrainingProgramListScreen.kt:531`, `BackupScreen.kt`, `ui/components/IronLogBottomSheet.kt`.
- **9. Navigation / State management:** `scrubIndex` opdateres ens af touch og `SemanticsActions.SetProgress`.
- **10. Tekniske afhængigheder:** Koordineres med `AP-25` (låst række) og `AP-03` (`48dp` taster).
- **11. Risiko og kompleksitet:** Mellem–Høj kompleksitet.
- **12. Acceptkriterier:**
  - Semantiktest asserter `ProgressBarRangeInfo`, `StateDescription` og `SemanticsActions.SetProgress` på `InteractiveExerciseChart`, `BodyweightTrendSection` og `CycleStrip`.
  - Låst `UnifiedSetRow` har 1 semantisk knude (`Role.Button`), 0 disabled børn og udløser `"Unlock workout to edit"` ved både tap og `performClick()`.
  - I `shell-progress-2x-dark.png` har `"kg"` og `"×BW"` eksakt identisk målt teksthøjde, og `ironLogScaleIndependentFloor` beholder `/ fontScale`.
  - Alle interaktive touch bounds måler `>= 48.dp × 48.dp`.

---

### `AP-22` — Frikoblede ciffertokens + Monoton Typografiskala i `Theme.kt` (`Bølge 0b`) & `IronLogScreenHeader`
- **1. Unikt opgave-ID:** `AP-22` · **`🟢 [Fri bane]`** · **Bølge `0b` (`Theme.kt`) + `3C` (`EditExerciseScreen`)** *(Kilder: `R1-07`, `QA1-03`, `QA2-09`, `QA3-10`, `QA4-09`)*
- **2. Prioritet:** `P1 – Høj` *(flyttet til Bølge 0b før alle golden-optagelser)*
- **3. Berørt skærmbillede eller funktion:** `IronLogTypography` og semantiske ciffertokens i `Theme.kt:44-56, 202-265`, `DESIGN.md`, `CustomNumpad`, `WorkoutSetRowComponents`, `ScaffoldBars`, `ProgressScreenComponents`, `PostSessionFlashScreen`, `IronLogScaffold`, `IronLogScreenHeader`, `EditExerciseScreen`.
- **4. Eksisterende problem:** `displayMedium` (`24.sp`) er mindre end `displaySmall` (`32.sp`) og `headlineLarge` (`28.sp`), og `14.sp` brødtekst mangler. `v1` ville hæve `displayLarge` til `44.sp` og `displayMedium` til `34.sp` og bruge vægtene `400/600` — hvilket ville sprænge aktive sæt-celler (`24.sp`), numpad-taster, KPI-fliser og `RestTimerBar` (`36.sp`), krympe rodtitler (`32.sp`) og bruge vægte der ikke findes i `robotoFlex()` (`500/650/800`, `QA1-03`, `QA2-09`, `QA4-09`).
- **5. Anbefalet ændring:** Frikobl først alle specielle tal- og timertokens (`IronLogTimerValue = 36.sp`, `IronLogActiveCellValue = 24.sp`, `IronLogNumpadDigit = 24.sp`, `IronLogHeroValue = 24.sp` med `FontWeight(800)` og `tnum`). Gør derefter `IronLogTypography` strengt monoton med eksisterende `robotoFlex()`-vægte (`500/650/800`) og bevaret `32.sp` rodtitel (`displayMedium = 32.sp` efter migrering af `IronLogScaffold`/`IronLogScreenHeader` fra `displaySmall` til `displayMedium`), og migrér `EditExerciseScreen` til `IronLogScreenHeader`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Frikoblede tal-tokens (`Theme.kt`):** `IronLogTimerValue` (`36.sp / 800`), `IronLogNumpadEchoValue` (`36.sp / 800`), `IronLogActiveCellValue` (`24.sp / 800`), `IronLogNumpadDigit` (`24.sp / 650`), `IronLogHeroValue` (`24.sp / 800`).
  - **Monoton M3-skala (`500/650/800` synkroniseret med `DESIGN.md`):** `displayLarge = 36.sp / 800` → `displayMedium = 32.sp / 650` (rodtitler) → `displaySmall = 28.sp / 650` → `headlineLarge = 24.sp / 650` → `headlineMedium = 22.sp / 650` → `headlineSmall = 20.sp / 650` → `titleLarge = 18.sp / 650` → `titleMedium = 16.sp / 650` → `titleSmall = 14.sp / 650` → `bodyLarge = 15.sp / 500` → `bodyMedium = 14.sp / 500` → `bodySmall = 12.sp / 500`.
- **7. Ønsket slutresultat:** Strengt monoton typografiskala med et ægte `14.sp` trin, `0` ødelagte talceller/KPI-kort og 100 % `DESIGN.md`-paritet i Bølge 0.
- **8. Relevante Kotlin-filer:** `ui/theme/Theme.kt:44-56, 202-265`, `DESIGN.md`, `ui/components/CustomNumpad.kt:68, 217, 228, 489`, `WorkoutSetRowComponents.kt:740`, `ProgressScreenComponents.kt:381-386`, `PostSessionFlashScreen.kt:287, 627`, `nav/ScaffoldBars.kt:354`, `nav/IronLogScaffold.kt:775-776`, `ui/components/IronLogScreenHeader.kt`, `EditExerciseScreen.kt`.
- **9. Navigation / State management:** Ingen.
- **10. Tekniske afhængigheder:** Kører i `Bølge 0b` før al skærmudvikling og golden-optagelse.
- **11. Risiko og kompleksitet:** Mellem kompleksitet. Tjek `NumpadFitTest` (uændret `36.sp` `NumpadEchoHeight`).
- **12. Acceptkriterier:**
  - Enhedstest på `IronLogTypography` asserter strengt faldende `fontSize` hele vejen fra `displayLarge` (`36.sp`) til `bodySmall` (`12.sp`) og kun vægte i `{500, 650, 800}`.
  - `SwipeAdjustCell`, `CustomNumpad`, `KpiValueText` og `StatTile` forbliver på `24.sp` / `36.sp` og passerer `NumpadFitTest`.
  - `EditExerciseScreen` bruger `IronLogScreenHeader`, og `:app:checkDesignSync` er grøn.

---

### `AP-23` — Gennemskuelig Programstruktur & `VolumeCockpit` (`LedgerRowView` `Under band` i heltal, blok-skillelinjer & `"Reset to defaults"`)
- **1. Unikt opgave-ID:** `AP-23` · **`🟢 [Fri bane]`** · **Bølge `3B`** *(Kilder: `R1-11`, `R2-08`, `QA2-01`, `QA2-12`)*
- **2. Prioritet:** `P2 – Mellem`
- **3. Berørt skærmbillede eller funktion:** `ProgramBuilderScreen`, `VolumeCockpitScreen`, `LedgerRowView` (`DeltaLabel` og `VolumeBar`), `CycleStrip`, `MuscleTargetEditorSheet`. Goldens: `volume-cockpit-dark.png`, `volume-cockpit-light.png`.
- **4. Eksisterende problem:** (1) Nybegyndere savner sammenhæng mellem splitdage, blok-cyklus og ugentligt volumen; (2) i `LedgerRowView.kt:137-170, 199-299` ligner `VolumeRowStatus.UNDER` stadig neutral `IN_BAND` (mens `OVER` allerede har amber + `Lucide.TriangleAlert` fra `#144.8`); (3) `v1` forvekslede `LedgerRowView` med `RotationVolumeBar` og brugte ulovlige `0.5`-decimaltal (`"2.5 / 4–12"`, `"−1.5 sets"`) i strid med `#25/#77` (`QA2-12`); (4) intern jargon (`"saved on Save all"`) og manglende `"Reset to defaults"` i `MuscleTargetEditorSheet` (hvor Undo skal bo i sheetets egen `IronLogSnackbarHost`, `QA2-01`).
- **5. Anbefalet ændring:** Tilføj kompakt program-strukturlinje i Builder (`"4-day split · Weekly target: 4 sessions/wk · Block-synced"`); giv `VolumeRowStatus.UNDER` i `LedgerRowView.kt` tydelig visuel markering (hul/stiplet underskudsmarkør + `secondary`/amber `DeltaLabel` som `"−2 sets"` — udelukkende `Int` heltalssæt!); bevar `#144.8` `OVER`-styling uændret; tilføj blok-skillelinjer i `CycleStrip`; rens intern jargon og ensret `"Weekly muscle targets"`; og tilføj `"Reset to defaults"` i `MuscleTargetEditorSheet` med Undo i sheetets egen `IronLogSnackbarHost`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - `LedgerRowView` (`Int`-tal pr. `#25/#77`):
    - `UNDER`: Hul/stiplet mållinje op til `minTarget` + badge `"2 / 4–12 (−2)"`.
    - `IN_BAND`: Rolig `primary` fyld + `✓` + `"10 / 8–16"`.
    - `OVER`: Eksisterende `#144.8` amber/danger + `Lucide.TriangleAlert`.
- **7. Ønsket slutresultat:** Umiddelbar visuel skelnen mellem `Under band`, `In band` og `Over band` i 100 % heltalssæt uden `RD-R2`-ændringer.
- **8. Relevante Kotlin-filer:** `ui/screens/training/volume/VolumeCockpitScreen.kt`, `LedgerRowView.kt:126-299`, `CycleStrip.kt`, `MuscleTargetEditorSheet.kt`, `ProgramBuilderScreen.kt`.
- **9. Navigation / State management:** `MuscleTargetRepository.resetToDefaults()` via `ProgramBuilderViewModel`/`VolumeCockpitViewModel`; Undo-snackbar i `MuscleTargetEditorSheet`s eget `DialogWindow`.
- **10. Tekniske afhængigheder:** **0 ændringer i `RD-R2`-filer.** Afhænger af `AP-06`s sheet-snackbar.
- **11. Risiko og kompleksitet:** Lav–Mellem kompleksitet.
- **12. Acceptkriterier:**
  - `volume-cockpit-dark.png` og `-light.png` skelner tydeligt `UNDER` (hul/stiplet + `−N`), `IN_BAND` (`✓`) og `OVER` (`TriangleAlert`), udelukkende med heltalssæt (`Int`).
  - `"Reset to defaults"` gendanner standardmål og Undo fungerer synligt i `MuscleTargetEditorSheet`.

---

### `AP-24` — AI Coach Studio: Intelligent `"Paste & analyze"` (`hasPrimaryClip()`), `<activity-alias>` med pas-beskyttelse, `PromptStatusRow` & `PeriodChips`
- **1. Unikt opgave-ID:** `AP-24` · **`🟢 [Fri bane]`** · **Bølge `1B` (`Manifest`/`MainActivity`) + `3D` (`ui/screens/analytics/`)** *(Kilder: `R1-16`, `R2-11`, `R3-09`, `R3-11`, `R5-20`, `QA1-09`, `QA2-14`, `QA3-04`, `QA3-09`, `QA4-11`)*
- **2. Prioritet:** `P2 – Mellem`
- **3. Berørt skærmbillede eller funktion:** `AiExportScreen`, `AiExportSections`, `AiExportViewModel`, `AndroidManifest.xml`, `MainActivity`. Goldens: `ai-coach-studio-export-*.png`, `ai-coach-studio-import-*.png`, `shell-ai-export-2x-light.png`, `shell-ai-export-2x-dark.png`.
- **4. Eksisterende problem:** (1) `Open in ChatGPT/Gemini` sender tom `ACTION_MAIN` + snackbar efter app-skift og mangler System Sharesheet (`ACTION_SEND` med `<120 KB`-fallback); (2) `v1`s generiske `ACTION_SEND` på `MainActivity` ville forurene OS Sharesheet overalt, skabe duplikeret Activity i ChatGPTs task og rive løfteren ud af aktiv træning — plus `v1` brugte forkerte filstier `ui/screens/aiexport/` og `"Apply"` (`QA2-14`, `QA3-04`, `QA4-11`); (3) på `Import`-fanen er `"Analyze"` aktiv ved tomt felt, og manglende `"actions"` giver uklar fejl; (4) i `shell-ai-export-2x-*.png` kolliderer `PromptStatusRow` ved tom prompt (`QA1-09`, `QA3-09`), og `PeriodChips` står helt tomme ved `Custom` (`QA1-09`); (5) `"Export CSV"` ligger under `"Open in…"`.
- **5. Anbefalet ændring:** Registrér **aldrig** generisk `ACTION_SEND` på `MainActivity`! Gør `"Paste & analyze"` på `Import`-fanen til primær CTA (tjek `hasPrimaryClip()` i `ON_RESUME` — læs først `primaryClip` ved klik for at undgå Android 12+ toast-spam!), kombineret med en isoleret `<activity-alias android:name=".AiCoachImportAlias" android:label="Import in IronLog AI Coach">` der **ved aktivt pas på `Today` kun gemmer teksten i kladden og viser snackbar `"AI response saved to AI Coach · Open"`** (aldrig kaprer passet!); tilføj System Sharesheet + `<120 KB`-fallback og opfølgningsprompt ved ren tekst; flyt `"Export CSV"` til egen sektion; ret `PromptStatusRow` (skjul `"View full prompt >"` ved blank prompt, `12.dp` afstand / vertikal ved `>=1.5×`) og vis `"Custom"` tydeligt i `PeriodChips`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Export-fane:** Primær `[Share prompt…]` (`Intent.createChooser` med `ACTION_SEND` + `EXTRA_TEXT` når `<120 KB`), hurtig-chips `[ChatGPT] [Gemini] [Copy]`. Nederst adskilt `"Raw data export"` → `"Export workout log (.csv)"`.
  - **Import-fane:** Ved tomt felt er `"Paste & analyze"` primær CTA (fremhævet når `hasPrimaryClip()` er `true`); ved JSON uden `"actions"` vises vejledningskort + `"Copy follow-up prompt"`.
- **7. Ønsket slutresultat:** Hurtig 2-vejs arbejdsgang med AI-assistenter uden Sharesheet-forurening, kaprede pas eller `2.0×`-tekstklipning.
- **8. Relevante Kotlin-filer:** `AndroidManifest.xml`, `MainActivity.kt`, `ui/screens/analytics/AiExportScreen.kt:84, 552-583`, `ui/screens/analytics/AiExportSections.kt:325-399, 483-506`, `ui/screens/analytics/AiExportViewModel.kt`.
- **9. Navigation / State management:** `MainActivity` konsumerer evt. alias-tekst via `PendingDeepLink`; hvis `Today` har `hasActiveWorkout && loggedSetCount > 0`, gemmes kun i `AiExport` draft + snackbar.
- **10. Tekniske afhængigheder:** Deler `FileProvider` (`exports/`) med `AP-31`.
- **11. Risiko og kompleksitet:** Mellem kompleksitet.
- **12. Acceptkriterier:**
  - `MainActivity` har intet `ACTION_SEND` `<intent-filter>` direkte; `<activity-alias>` gemmer til kladde uden at navigere væk under aktivt pas.
  - `LifecycleResumeEffect` kalder kun `hasPrimaryClip()` (ikke `getPrimaryClip()`) før klik på `"Paste & analyze"`.
  - `shell-ai-export-2x-light.png` og `-dark.png` har ingen `PromptStatusRow`-kollision og tydelig markering når `Custom` periode er aktiv.

---

### `AP-25` — Efterredigering af afsluttede pas & sikker historisk genåbning af `PostSessionFlashScreen`
- **1. Unikt opgave-ID:** `AP-25` · **`🟢 [Fri bane]`** · **Bølge `3A` (`Log`)** *(Kilder: `R2-12`, `R3-12`, `QA2-15`, `QA3-07`)*
- **2. Prioritet:** `P2 – Mellem`
- **3. Berørt skærmbillede eller funktion:** `Today` (`WorkoutCalendarScreen`, `WorkoutSessionScreen`, `UnifiedSetRow`), `PostSessionFlashScreen`, `LoggingRepository`. Goldens: `log-completed-readonly-dark.png`, `post-session-flash-*.png`.
- **4. Eksisterende problem:** (1) Efter `"Done"` kan `PostSessionFlashScreen` aldrig genåbnes; (2) tap på låste sætceller giver 0 feedback (og `v1` kolliderede med `AP-21`s `clearAndSetSemantics`, `QA3-07`); (3) åbnes `PostSessionFlashScreen` på en historisk dato, ville nutidens `PeriodizationCard` tillade ugefremrykning fra fortiden, og en PR-opsummering mod hele DB inkl. *nyere* pas ville slette datidens PR-badges (`QA2-15`!).
- **5. Anbefalet ændring:** Vis fast `"Workout completed"`-kort øverst på færdige dage med `[Edit]` og `[View summary]`; giv hele låste `UnifiedSetRow` én klikbar `Role.Button`-knude med `"Unlock workout to edit"` (fra `QA3-07`); og ved historisk genåbning af `PostSessionFlashScreen` skjules `PeriodizationCard` (`onAdvanceWeek = null`), mens PR-evalueringen strengt filtrerer baselinen til **`scheduledDate < workout.scheduledDate`**.
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Completed-kort:** `IndustrialSectionCard` med `Lucide.CircleCheck` (`tertiary`), `"Completed · 54m · 18 sets"`, `[Edit]` og `[View summary]`. Under efterredigering vises `"Editing completed workout"` + `[Done editing]`.
  - **Historisk `PostSessionFlashScreen` (`isHistoricalReplay = true`):** `activePeriodization = null` (`PeriodizationCard` og `"Advance week early"` skjules helt), `RecordsCard` beregnes med `scheduledDate < workout.scheduledDate` som historik-baseline, og `NextSessionCard` skjules/markeres som historisk hvis nyere pas findes. **`WorkoutSessionFinish.finishWorkout` (`RD-R2`) røres aldrig!**
- **7. Ønsket slutresultat:** Alle tidligere træningsrapporter kan altid genses/deles sikkert uden at korrumpere programuge eller PR-historik.
- **8. Relevante Kotlin-filer:** `ui/screens/training/log/WorkoutSessionScreen.kt`, `WorkoutSessionViewModel.kt`, `WorkoutCalendarScreen.kt`, `WorkoutSetRowComponents.kt:238-261`, `PostSessionFlashScreen.kt:99-183`, `data/repository/LoggingRepository.kt`.
- **9. Navigation / State management:** `WorkoutSessionViewModel.openWorkoutSummary(workoutId)` indlæser read-only `CompletedWorkoutReport`.
- **10. Tekniske afhængigheder:** **0 mutation af `RD-R2` `finishWorkout`.** Samkørt med `AP-21` (`QA3-07`).
- **11. Risiko og kompleksitet:** Lav–Mellem kompleksitet.
- **12. Acceptkriterier:**
  - Genåbning af et 3 uger gammelt pas i `PostSessionFlashScreen` skjuler `PeriodizationCard` (`onAdvanceWeek` kan ikke kaldes) og beregner PRs udelukkende mod sæt med `scheduledDate < workout.scheduledDate`.
  - Tap (og TalkBack `performClick`) på låst `UnifiedSetRow` viser snackbar `"Workout completed — unlock to edit"` med `"Edit"`-handling.

---

### `AP-26` — `SettingsScreen` & `BackupScreen` visuel harmonisering, `Scaffold` & versionsfodnote i scroll
- **1. Unikt opgave-ID:** `AP-26` · **`🟢 [Fri bane]`** · **Bølge `3D` (`Settings`/`Backup` UI)** *(Kilder: `R1-16`, `R2-15`, `R4-13`, `R4-18`, `R5-12`, `QA1-14`)*
- **2. Prioritet:** `P2 – Mellem`
- **3. Berørt skærmbillede eller funktion:** `SettingsScreen` og `BackupScreen`. Goldens: `settings-dark.png`, `settings-light.png`, `settings-large-font-dark.png`.
- **4. Eksisterende problem:** `SettingsScreen` mangler `Scaffold`, bruger `14.dp`-kort og ujævne temaknapper i stedet for `IronLogSegmentedControl`, og låser `"IronLog 1.0 (1) · closed test"` fast i bunden uden for scroll — så `"AI Coach Studio"` forsvinder bag klippekanten i `settings-large-font-dark.png` (`QA1-14`).
- **5. Anbefalet ændring:** Pak `SettingsScreen` i `Scaffold` med `IronLogScreenHeader` og `scrollAwareFadeEdgesVertical`, skift kort til `CardContainer`/`CardShape` (`16.dp`), skift tema til `IronLogSegmentedControl`, flyt versionslinjen (med `BuildConfig.VERSION_NAME`, uden `"closed test"` i release) ind i bunden af scroll-kolonnen, og ensret badges på `BackupScreen`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - Gruppering: *Appearance* (`System | Light | Dark`) → *Rest Timer* (inkl. `AP-10`-status & `AP-07` `Custom`-menu) → *Workout* → *Data & AI* (`Backup & Restore` m. dato-undertitel + `AI Coach Studio`) → centreret versionslinje i scroll-enden.
- **7. Ønsket slutresultat:** `SettingsScreen` følger designsystemet og eksponerer alle rækker inkl. `AI Coach Studio` ved `2.0×` skrift.
- **8. Relevante Kotlin-filer:** `ui/screens/settings/SettingsScreen.kt`, `ui/screens/backup/BackupScreen.kt`.
- **9. Navigation / State management:** `SettingsViewModel` eksponerer seneste backup-tidsstempel.
- **10. Tekniske afhængigheder:** Koordineres med `AP-04`, `AP-05`, `AP-07`, `AP-10`, `AP-17`.
- **11. Risiko og kompleksitet:** Lav kompleksitet.
- **12. Acceptkriterier:**
  - `settings-large-font-dark.png` viser både `"Backup & Restore"` og `"AI Coach Studio"` scrollbar med `scrollAwareFadeEdgesVertical`, uden fastlåst bundfodnote og uden `"closed test"` i release.

---

### `AP-27` — `ProgramBuilder` `Day 1`, overline `ACTIVE`, ens ugestreng, `"\u00B7\u00A0"` & sikker øvelsessletning
- **1. Unikt opgave-ID:** `AP-27` · **`🟢 [Fri bane]`** · **Bølge `3B` (`Builder`/`ProgramList`) + `3C` (`Library`/`EditExercise`)** *(Kilder: `R1-15`, `R2-13`, `R2-16`, `R5-20`, `QA1-11`, `QA2-11`, `QA3-11`, `QA4-10`)*
- **2. Prioritet:** `P2 – Mellem`
- **3. Berørt skærmbillede eller funktion:** `ProgramBuilderScreen`, `TrainingProgramListScreen`, `ExerciseLibraryScreen`, `EditExerciseScreen`. Goldens: `program-list-populated-dark.png`, `program-builder-dark.png`.
- **4. Eksisterende problem:** (1) Nyt blankt program starter med 0 dage og viser to `+ Add day`-knapper; (2) på `TrainingProgramListScreen` bruger aktive/inaktive kort forskellige ugeformater (`"Week 1 of 4"` vs `"week 1/4"`), `[Active]` + `⋮` klemmer titlen over 2 linjer, og inaktive kort har nested clickable `[Activate]` (`QA1-11`); (3) i `ProgramBuilderExerciseCard` efterlader almindeligt mellemrum efter `"·"` en hængende prik (`"Romanian Deadlift ·"`, `QA2-11`); (4) `v1`s krav om `★`, chip-fade og single-select chips er allerede bygget, mens `v1`s forslag om `e1RM` i biblioteket bryder `#96/#141` og ny `isArchived` v46-migration dublerer eksisterende `Exercise.isDeleted` (`QA2-11`, `QA4-10`).
- **5. Anbefalet ændring:** Auto-opret `Day 1` ved `"+ Blank program"`; ensret alle programkort til `"Accumulation · Week 1 of 4"`, flyt `"ACTIVE"` til overline-chip over titlen og adskil `[Activate]` fra kortets redigerings-clickable; brug `append(" \u00B7\u00A0")` mod hængende prik; **drop `e1RM` i biblioteket (`#96/#141`) og drop `isArchived`-migrationen (`Exercise.isDeleted` + `softDeleteExercise` består jf. `RD-R1`/`#88`)**; og vis brugsantal fra eksisterende `getExerciseUsageCount` i `EditExerciseScreen`s bekræftelsesdialog (forklarer at historik bevares via blød sletning/skjulning).
- **6. Konkrete UI/UX-løsningsforslag:**
  - `ProgramCard`: Overline-chip `ACTIVE` over titlen (fuld bredde på 1 linje), ensartet subtitle `"Accumulation · Week 1 of 4 · Trained today"` / `"· 3d ago"`, og separat højrestillet/bund-action `[Activate]` uden nested clickable.
  - `ProgramBuilderExerciseCard.kt:211` (og delte `equipmentBrandText`-hjælpere): `append(" \u00B7\u00A0")` så prikken aldrig hænger alene sidst på linje 1.
- **7. Ønsket slutresultat:** Renere programliste, 0 hængende prikker, 0 unødig skema-migration og 100 % respekt for `#96`/`#141` og `RD-R1`.
- **8. Relevante Kotlin-filer:** `ui/screens/training/program/create/ProgramBuilderScreen.kt`, `ProgramBuilderViewModel.kt`, `ProgramBuilderExerciseCard.kt:207-220`, `TrainingProgramListScreen.kt:506-637`, `ui/screens/training/exercises/library/EditExerciseScreen.kt`, `data/repository/ExerciseRepository.kt:59-72`.
- **9. Navigation / State management:** Eksisterende `softDeleteExercise` + `#125.3` Undo bevares uændret.
- **10. Tekniske afhængigheder:** **0 Room-migration** (næste v46 reserveres til `START-HER.md:13`).
- **11. Risiko og kompleksitet:** Lav–Mellem kompleksitet.
- **12. Acceptkriterier:**
  - Nyt blankt program starter direkte med `Day 1`.
  - `program-list-populated-dark.png` viser identisk ugeformat (`"Week 1 of 4"`) på aktive og inaktive kort samt 1-linjes programtitel under `ACTIVE`-overline.
  - `program-builder-dark.png` har 0 hængende `" ·"` ved linjeombrydning (`" \u00B7\u00A0"`).
  - `ExerciseLibraryScreen` indlæser fortsat 0 `e1RM`-queries for hovedlisten (`#96/#141`), og `Exercise.kt` har ingen ny `isArchived`-kolonne.

---

### `AP-28` — In-place `VolumeCockpitPane` (hoisted `LazyListState` + scaffold-flag), M3 Transitions & `"created_exercise_id"`
- **1. Unikt opgave-ID:** `AP-28` · **`🟢 [Fri bane]`** · **Bølge `2` (`NavHost`/`Scaffold`) + `3A/3B` (`Calendar`/`Builder`)** *(Kilder: `R5-13`, `R5-14`, `QA2-02`, `QA3-15`, `QA4-04`)*
- **2. Prioritet:** `P2 – Mellem`
- **3. Berørt skærmbillede eller funktion:** `TrainingProgramNavHost`, `IronLogScaffold`, `ProgramBuilderScreen`, `VolumeCockpitScreen`, `WorkoutCalendarScreen`, `Motion.kt`.
- **4. Eksisterende problem:** (1) `ProgramBuilderScreen.kt:173-187` kalder `rememberLazyListState()` *efter* `if (showVolumeCockpit) { ...; return }`, så Builderens scroll-position nulstilles, og `IronLogScaffold.kt:204` skjuler ikke bundnav for `showVolumeCockpit`; (2) `v1`s forslag om en separat `Screen.VolumeCockpit(programId)`-rute ville bryde nye ugemte programmer (`programId == -1L`), `VolumeCockpitEditorHost` og `AP-34` live fold/unfold på foldables (`QA3-15`!); (3) `v1` henviste til ikke-eksisterende `IronLogNavHost.kt` og troede at `3_000L`-navnegættet lå i Builder, mens det i koden ligger i `TrainingProgramNavHost.kt:63-71` + `WorkoutCalendarScreen.kt:355-370` (`QA2-02`!).
- **5. Anbefalet ændring:** **Drop separat `Screen.VolumeCockpit`-rute!** Hoist `rememberLazyListState()` *over* `if (uiState.showVolumeCockpit)` i `ProgramBuilderScreen.kt`, opdatér `IronLogScaffold` (flyt `Screen.ProgramOverview` ind i `bottomNavHiddenScreens` jf. `QA4-04`, eller opdatér `showVolumeCockpit` i `builderNavHiddenFlow`), udskil ren `VolumeCockpitPane` til `AP-34`, tilføj hurtige `motionEnabled()`-styrede M3 transitions i `TrainingProgramNavHost`, fjern `NavController`-læk i skærme via typede callbacks / `NavResults`, og erstat `withTimeoutOrNull(3_000L)`-navnegættet på `Today` med det allerede eksisterende `"created_exercise_id": Long` fra `EditExerciseScreen.kt:154`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - `ProgramBuilderScreen`: `AnimatedContent(targetState = uiState.showVolumeCockpit)` (respekterer `motionEnabled()`) bevarer `listState` og `ProgramBuilderViewModel`-instansen 100 % in-place for både `programId = -1L` og eksisterende programmer.
  - `TrainingProgramNavHost`: `150ms` fade-through på bundfaner; `180ms` shared-axis push/pop på underskærme (`0ms` når `!motionEnabled()`).
- **7. Ønsket slutresultat:** Bevaret Builder-scroll, pane-klar `VolumeCockpitPane` til foldables, deterministisk ID-retur på `Today` og rene M3-overgange.
- **8. Relevante Kotlin-filer:** `nav/Screen.kt`, `nav/TrainingProgramNavHost.kt:46-71, 110-139, 222-237`, `nav/IronLogScaffold.kt:201-228, 546`, ny `nav/NavResults.kt`, `ui/theme/Motion.kt`, `ui/screens/training/program/create/ProgramBuilderScreen.kt:173-188`, `ui/screens/training/volume/VolumeCockpitScreen.kt`, `ui/screens/training/log/WorkoutCalendarScreen.kt:355-370`, `EditExerciseScreen.kt:154`.
- **9. Navigation / State management:** `WorkoutCalendarScreen` læser `savedStateHandle.get<Long>("created_exercise_id")` direkte uden `snapshotFlow`-timeout.
- **10. Tekniske afhængigheder:** Forbereder `VolumeCockpitPane` til `AP-34` (`Bølge 4C`).
- **11. Risiko og kompleksitet:** Mellem kompleksitet.
- **12. Acceptkriterier:**
  - `ProgramBuilderScreen` → `VolumeCockpit` → Back bevarer `LazyListState.firstVisibleItemIndex` og ugemte slots for både `programId == -1L` og gemte programmer.
  - Oprettelse af øvelse fra `Today` returnerer og indsætter eksakt `created_exercise_id` med **0** `withTimeoutOrNull(3_000L)` eller navnesøgning.
  - `Screen.ProgramOverview` skjuler altid `BottomNavBar` konsistent.

---

### `AP-29` — `LazyColumn` `contentType` (inkl. virtualiseret `AiImportSection`), `EditExercise` fokus-scroll & rene `Skeleton`s (`#74`/`#144.1`)
- **1. Unikt opgave-ID:** `AP-29` · **`🟢 [Fri bane]`** · **Bølge `3A/3C/3D`** *(Kilder: `R5-16`, `R5-17`, `QA1-13`, `QA2-03`)*
- **2. Prioritet:** `P2 – Mellem`
- **3. Berørt skærmbillede eller funktion:** `WorkoutSessionScreen`, `AiExportScreen` / `AiExportSections`, `EditExerciseScreen`, `ExerciseLibraryScreen`, `ProgressScreen`, `ProgramBuilderDayTabs`, `Skeleton.kt`. Goldens: `skeleton-workout-page-dark.png`, `skeleton-program-list-dark.png`.
- **4. Eksisterende problem:** (1) `WorkoutSessionScreen` mangler adskilt `contentType` for åbne/lukkede kort; (2) `v1` ville skifte `AiExportScreen` til `Column + verticalScroll` (hvilket fjerner virtualization på 25–60 AI-diffkort!), pålægge dobbelt `imePadding()` i `EditExerciseScreen`, og angav forkert sti `ui/screens/aiexport/` (`QA2-03`!); (3) `Skeleton.kt` har `1.dp` wireframe-gitter på indre `SkeletonBox`es (`QA1-13`), men `v1`s påståede animationer findes ikke, at fjerne kant på *hele* Dark `SkeletonCard` bryder `#74/#144.1`, og `150ms` delay inde i `Skeleton*` ville gøre Roborazzi-tests blanke (`QA2-03`!).
- **5. Anbefalet ændring:** Adskil `"exercise_expanded"`/`"exercise_collapsed"` `contentType` + manglende `contentType`s; **behold `LazyColumn` på `AiExportScreen`** og virtualisér `AiImportSection` med `items(patch.actions, key = { it.id }, contentType = { "patch_action" })`; skift kun `EditExerciseScreen` til `Column + verticalScroll(scrollState) + .padding(innerPadding).consumeWindowInsets(innerPadding)` (uden dobbelt `imePadding`, opdatér `animateScrollTo(0)`); fjern `.cardBorder` fra indre `SkeletonBox`es mens `SkeletonCard` bevarer diskret `#74/#144.1`-kant i Dark Mode og `1.dp CardDefaultBorder` i Light Mode (0 `delay(150)` inde i `Skeleton*` — evt. delay holdes kun i ViewModel/Screen-wrapper); og behold listen synlig under `300ms` søge-debounce i `ExerciseLibraryScreen`.
- **6. Konkrete UI/UX-løsningsforslag:**
  - `Skeleton.kt`: `SkeletonBox` er bløde tonale flader uden `border`; `SkeletonCard` beholder `CardDefaultBorder` i Light og diskret `1.dp` kant i Dark (`#74/#144.1`) med 5-trins radier fra `AP-05`.
  - `AiExportScreen` Import-fane: `LazyListScope.aiImportItems(...)` giver øjeblikkelig scroll gennem store programpatches uden eagerness-jank.
- **7. Ønsket slutresultat:** Bedre Compose-genbrug, bevaret IME-fokus i `EditExerciseScreen`, renere skeletons uden wireframe-støj og hurtig AI-diff rendering.
- **8. Relevante Kotlin-filer:** `ui/components/Skeleton.kt:44-88`, `ui/screens/training/log/WorkoutSessionScreen.kt`, `ui/screens/training/exercises/library/EditExerciseScreen.kt:329-402`, `ExerciseLibraryScreen.kt`, `ui/screens/analytics/AiExportScreen.kt:405-427`, `AiExportSections.kt:402-544`, `ProgressScreen.kt`, `ProgramBuilderDayTabs.kt`.
- **9. Navigation / State management:** `ExerciseLibraryViewModel` beholder `previousItems` under `isFiltering`.
- **10. Tekniske afhængigheder:** Koordineres med `AP-05` (`Skeleton` radier).
- **11. Risiko og kompleksitet:** Lav–Mellem kompleksitet.
- **12. Acceptkriterier:**
  - `skeleton-workout-page-dark.png` viser 0 `cardBorder` på indre `SkeletonBox`es og bevaret kant på ydre `SkeletonCard` (`#74/#144.1`); `SkeletonScreenshotTest` fanger ikke blank skærm (`0ms` intern delay).
  - `EditExerciseScreen` beholder IME-fokus ved scroll til bund/top uden dobbelt `imePadding`-hul over `"Save exercise"`.
  - `AiExportScreen` Import bruger `LazyColumn` med `items(patch.actions, key = ..., contentType = ...)`.

---

### `AP-30` — Semantisk finpudsning, farveblindheds-ikoner, `2×2 → 1` `StatTile`-stabling & scrollbar tom-tilstand
- **1. Unikt opgave-ID:** `AP-30` · **`🟢 [Fri bane]`** · **Bølge `3A` (`Log`) + `3B` (`Volume`/`Builder`)** *(Kilder: `R4-14`, `R4-15`, `R4-16`, `R4-17`, `R4-18`, `QA1-06`, `QA3-11`)*
- **2. Prioritet:** `P2 – Mellem`
- **3. Berørt skærmbillede eller funktion:** `MuscleTargetEditorSheet`, `RotationVolumeBar`, `ProgramBuilderDayTabs`, `PostWorkoutSurveySheet`, `PostSessionFlashScreen` (`StatTile`), `EmptyWorkoutContent`. Goldens: `post-session-report-large-font-*.png`, `workout-empty-*.png`.
- **4. Eksisterende problem:** (1) `MuscleTargetEditorSheet` siger `"On, Hide chest"` og `"upper_back"`; (2) hviledags-tabs mangler ikke-farvebaseret ikon og `"Move left/right"`-handlinger; (3) `PostWorkoutSurveySheet` `1..5` mangler pol-labels; (4) `PostSessionFlashScreen` er et `2×2` grid (ikke 3 kolonner som `v1` skrev, `QA3-11`), som bør stable til `1` kolonne ved `fontScale >= 1.7f` med `mergeDescendants`; (5) `EmptyWorkoutContent` mangler `verticalScroll`.
- **5. Anbefalet ændring:** Ret `MuscleTargetEditorSheet` til positiv semantik (`"Show Upper back in Volume Cockpit"`) uden `_`; tilføj `Lucide.Moon` + `CustomAccessibilityAction`s på hviledage; giv `1..5` fulde pol-labels; stabl `PostSessionFlashScreen`s `2×2` `StatTile`s til 1 kolonne ved `fontScale >= 1.7f` (eller bredde `< 340.dp`) med `mergeDescendants = true`; og tilføj `verticalScroll(rememberScrollState())` på `EmptyWorkoutContent`.
- **6. Konkrete UI/UX-løsningsforslag:** Se `v1` justeret for `2×2 -> 1` kolonne (og `RotationVolumeBar` `✓`-ikoner koordineres direkte med `AP-12`/`QA1-06`).
- **7. Ønsket slutresultat:** Tilgængelig skærmlæsning uden rå enum-navne og fejlfri `2.0×`-stabling på afslutnings- og tom-skærme.
- **8. Relevante Kotlin-filer:** `ui/screens/training/volume/MuscleTargetEditorSheet.kt:275`, `ui/screens/training/program/create/ProgramBuilderDayTabs.kt`, `ui/screens/training/log/PostWorkoutSurveySheet.kt`, `PostSessionFlashScreen.kt:310-345`, `WorkoutSessionComponents.kt` (`EmptyWorkoutContent`).
- **9. Navigation / State management:** Ingen.
- **10. Tekniske afhængigheder:** Koordineres med `AP-21` og `AP-31`.
- **11. Risiko og kompleksitet:** Lav kompleksitet.
- **12. Acceptkriterier:**
  - `MuscleTargetEditorSheet` eksponerer 0 `_` og annoncerer `"Show Upper back, On"`.
  - `PostSessionFlashScreen` ved `fontScale = 2.0f` stabler 1 kolonne uden tal-ombrydning.

---

### `AP-31` — Post-Session oplevelsesløft: `1080×1350` Shareable PR-kort, udvidet `file_paths.xml` (`shares/` + `exports/` + 24h TTL) & tekstforkortelse
- **1. Unikt opgave-ID:** `AP-31` · **`🟢 [Fri bane]`** · **Bølge `3A` (`Log`)** *(Kilder: `R1-13`, `R1-19`, `R2-19`, `R3-09`, `R3-20`, `QA1-14`, `QA2-14`, `QA3-16`, `QA4-10`)*
- **2. Prioritet:** `P3 – Lav` *(med `StatTile`-tekstforkortelsen mod widow-ombrydning taget sammen med `AP-08`/`AP-30` allerede i `Bølge 3A`!)*
- **3. Berørt skærmbillede eller funktion:** `PostSessionFlashScreen`, `PostSessionShareCard`, `PostWorkoutSurveySheet`, `res/xml/file_paths.xml`, `AiExportViewModel.kt`. Goldens: `post-session-flash-*.png`, `post-session-report-dark.png`, ny `post-session-share-card-dark.png`.
- **4. Eksisterende problem:** (1) `"Export CSV"` sender rå tekst i stedet for `.csv`-fil, og et visuelt delingskort mangler; (2) `v1` ville oprette ny `file_paths.xml` med `shares/` — hvilket ville slette `exports/` og crashe `AiExportViewModel.onShareCsvClicked()` (`QA2-14`, `QA3-16`, `QA4-10`), og `AiExportViewModel.onCleared()` sletter `exports/` for tidligt mens modtager-appen læser URI'en (`QA3-16`); (3) `"vs same workout · +3 / min"` har widow-ombrydning i `post-session-report-dark.png` (`QA1-14`), og `"Advance week early"` fylder for meget efter Session 1; (4) `PostWorkoutSurveySheet` rydder allerede initialt fokus (`QA4-10`).
- **5. Anbefalet ændring:** **Udvid** eksisterende `res/xml/file_paths.xml` med `<cache-path name="workout_shares" path="shares" />` ved siden af `csv_exports` (`exports/`); erstat `AiExportViewModel.onCleared()`-sletning med **24h TTL-oprydning** ved opstart/eksport i både `exports/` og `shares/`; indfør `1080×1350` `PostSessionShareCard` (via `GraphicsLayer -> PNG`) og rigtig `FileProvider` `.csv`-eksport med `ClipData`; forkort `StatTile`-sammenligning til `"+3 min vs last"`; og nedton `"Advance week early"` når ugen er tidlig.
- **6. Konkrete UI/UX-løsningsforslag:**
  - `PostSessionFlashScreen`: Primær `[Done]`, sekundær `[Share card]`, overflow `[Export .csv]` / `[Log check-in]`.
  - `PostSessionShareCard`: Dato, varighed, sæt/tonnage, op til 4 PRs, ingen kropsvægt som standard.
- **7. Ønsket slutresultat:** Professionelt delingskort og `.csv`-fil uden `FileProvider`-crashes eller for tidligt slettede cachefiler.
- **8. Relevante Kotlin-filer & XML:** `res/xml/file_paths.xml:1-6`, `ui/screens/training/log/PostSessionFlashScreen.kt:228-277`, ny `PostSessionShareCard.kt`, `ui/screens/analytics/AiExportViewModel.kt:261-270, 378`.
- **9. Navigation / State management:** TTL-oprydning (`age > 24h`) ved init/ny eksport.
- **10. Tekniske afhængigheder:** Genbruger eksisterende `FileProvider` i `AndroidManifest.xml:46-54`.
- **11. Risiko og kompleksitet:** Mellem kompleksitet.
- **12. Acceptkriterier:**
  - `res/xml/file_paths.xml` indeholder både `csv_exports` (`exports`) og `workout_shares` (`shares`); `AiExportViewModel.onShareCsvClicked()` og `PostSessionShareCard` virker begge, og filer <24h slettes ikke ved `onCleared()`.
  - `post-session-report-dark.png` viser `"+3 min vs last"` uden widow-`"min"`.
  - `post-session-share-card-dark.png` verificerer layout ved 0 PRs og 4 PRs uden kropsvægt.

---

### `AP-32` — 100 % Reduced Motion-overholdelse & Android Launcher App Shortcuts
- **1. Unikt opgave-ID:** `AP-32` · **`🟢 [Fri bane]`** · **Bølge `1B` (`shortcuts.xml`/`MainActivity`) + `4A` (`Motion.kt` sweep)** *(Kilder: `R3-16`, `R4-20`)*
- **2. Prioritet:** `P3 – Lav`
- **3. Berørt skærmbillede eller funktion:** `ui/theme/Motion.kt`, 12+ animerede komponenter (`RowChevron`, `CycleStrip`, `animateContentSize`, `AnimatedVisibility`, `SwipeAdjustCell`), `res/xml/shortcuts.xml`, `MainActivity`.
- **4. Eksisterende problem:** 12+ animationer omgår `motionEnabled()`, og launcher-ikonet mangler Android App Shortcuts.
- **5. Anbefalet ændring:** Indfør `ironLogAnimateFloatAsState`, `ironLogEnterTransition`, `ironLogExitTransition` og `Modifier.ironLogAnimateContentSize()` (`snap()`/`None` når `!motionEnabled()`), migrér de resterende kald, og tilføj 3 statiske shortcuts (*Today's Workout*, *Log Bodyweight*, *AI Coach*) via `PendingDeepLink` i `MainActivity`.
- **6. Konkrete UI/UX-løsningsforslag:** Uændret fra `v1`, integreret med `MainActivity`s `PendingDeepLink`-stateflow fra `AP-02`.
- **7. Ønsket slutresultat:** 0 animerede frames når *Remove animations* er slået til, og 1-tryks adgang fra hjemmeskærmen.
- **8. Relevante Kotlin-filer & XML:** `ui/theme/Motion.kt`, `AndroidManifest.xml`, ny `res/xml/shortcuts.xml`, `MainActivity.kt` samt berørte komponentfiler.
- **9. Navigation / State management:** `EXTRA_SHORTCUT_TARGET` (`"today"`, `"log_bodyweight"`, `"ai_coach"`) routes efter `NavHost` er klar.
- **10. Tekniske afhængigheder:** Genbruger `singleTop` + `PendingDeepLink` fra `AP-02`.
- **11. Risiko og kompleksitet:** Lav kompleksitet.
- **12. Acceptkriterier:**
  - Compose UI-test med `LocalMotionEnabled provides false` bekræfter `0ms` overgange på kort-udfoldning og `RowChevron`.
  - `MainActivity` intent-test verificerer alle 3 launcher-shortcuts.

---

### `AP-33` — Fuldblods `Progress` 3-linsers Dashboard (`Overview · Volume · Body & Recovery`, `getMuscleVolume` `1.0` primær & `Best this period`)
- **1. Unikt opgave-ID:** `AP-33` · **`🟢 [Fri bane]`** · **Bølge `3D` (`Analytics`)** *(Kilder: `R1-18`, `R2-10`, `QA1-08`, `QA2-05`, `QA2-12`, `QA3-11`, `QA4-05`, `QA4-06`, `QA4-12`)*
- **2. Prioritet:** `P2 – Mellem` *(kerne-Volume/Recovery løftet fra `P4` til `P2` jf. `QA4-12`)*
- **3. Berørt skærmbillede eller funktion:** `ProgressScreen`, `ProgressScreenComponents`, `AnalyticsViewModel`, `ExerciseDetailSheet`. Goldens: `progress-screen-*.png`, `progress-exercise-detail-*.png`, nye `progress-volume-lens-*.png`, `progress-recovery-lens-*.png`.
- **4. Eksisterende problem:** (1) `ProgressScreen` mangler opfølgning på faktisk udført muskelvolumen vs. mål samt check-in-data (`sleepQuality`, `lifeStress`, `sessionFatigueRating`) og klikbare sessionslinks i `ExerciseDetailSheet`; (2) `v1` opfandt en duplikeret `CompletedVolumeCalculator` med ulovlig `0.5` sekundær vægtning (brud på `#25/#77` og duplikering af eksisterende `AnalyticsRepository.getMuscleVolume`, `QA2-12`, `QA3-11`, `QA4-05`!), opfandt et ikke-eksisterende `"ømhed"`-felt (`QA4-05`), overså at `CustomDateRangeSheet` + `Edit exercise` allerede findes (`QA3-11`), fjernede `PersonalRecordsCard` (*Best this period* `#112/#139`) i en `2.200dp` scroll-væg (`QA4-06`), beholdt 3 smalle KPI-kolonner (`104dp`, `QA1-08`) og tillod rød sparkline (`QA2-05`).
- **5. Anbefalet ændring:** Strukturér `ProgressScreen` med **3 kompakte linser (`Overview · Volume · Body & Recovery`)** under den 5-punkts `PeriodChips` (`4W | 12W | 6M | 1Y | All`) + `48×48dp` `Lucide.CalendarRange`-knap til eksisterende `CustomDateRangeSheet`; brug **2×2 `WholeBodyStats`** (`Sessions`, `Hard sets`, `Bodyweight +`, `Avg RPE / Streak`); **behold `PersonalRecordsCard` (*Best this period*)**; **genbrug direkte `AnalyticsRepository.getMuscleVolume(fromDate, toDate)`** (**kun primær muskel `1.0`, `0.0` sekundær** jf. `#25/#77`) sammen med `MuscleGroupTargetRepository`/`EffectiveWeeklyTarget`; vis de faktiske 3 survey-felter (`sleepQuality 1–5`, `lifeStress 1–5`, `sessionFatigueRating RPE ≤6–10`) i `Body & Recovery`; og gør sessionsrækker i `ExerciseDetailSheet` klikbare til den pågældende dato på `Today` (sparklines følger `AP-19`, aldrig rød!).
- **6. Konkrete UI/UX-løsningsforslag:**
  - **Linse 1 (`Overview`):** 2×2 `WholeBodyStats` + *Key lifts* (`e1RM` / `×BW`) + *Best this period* (`PersonalRecordsCard` `#112/#139`) + 1-linjes *Volume on-target* statuskort (tap skifter til `Volume`) + *Ask the coach*.
  - **Linse 2 (`Volume`):** Alle ikke-skjulte muskelgrupper med *Logged sets/wk vs. Target* (`Int` heltal via `AnalyticsRepository.getMuscleVolume` + `EffectiveWeeklyTarget`).
  - **Linse 3 (`Body & Recovery`):** *Bodyweight* 7d-trendgraf (`LogBodyweightSheet` adgang) + *Sleep / Stress / Session effort* check-in-trends (skjult hvis 0 surveys er logget).
- **7. Ønsket slutresultat:** Lukker feedback-sløjfen mellem `Volume Cockpit`, `Today`, `Survey` og `Progress` uden scroll-væg, uden duplikeret domænekode og med 100 % `#25/#77`-paritet.
- **8. Relevante Kotlin-filer:** `ui/screens/analytics/ProgressScreen.kt`, `ProgressScreenComponents.kt:257-265`, `AnalyticsViewModel.kt`, `ExerciseDetailSheet.kt`, `data/repository/AnalyticsRepository.kt:288-320` (`getMuscleVolume`), `data/models/MuscleGroupTargetRepository.kt`.
- **9. Navigation / State management:** Klik på historisk session i `ExerciseDetailSheet` lukker arket og navigerer til `Screen.WorkoutUnified` med `selectedDate = sessionDate`.
- **10. Tekniske afhængigheder:** Afhænger af `AP-19` (`E1rmSparkline` / `deltaSignalRole`) og `AP-21` (`KeyLiftUnitToggle`).
- **11. Risiko og kompleksitet:** Mellem kompleksitet.
- **12. Acceptkriterier:**
  - `AnalyticsViewModelTest` verificerer, at `Volume`-linsen kalder `AnalyticsRepository.getMuscleVolume` med **100 % primær-muskel paritet (`1.0`, `0.0` sekundær)** mod `Today` og `VolumeCockpit`.
  - `Overview` viser `2×2` `WholeBodyStats` samt både *Key lifts* og *Best this period*.
  - `Body & Recovery` viser `sleepQuality`, `lifeStress` og `sessionFatigueRating` når surveys findes; klik på session i `ExerciseDetailSheet` åbner dato på `Today`.

---

### `AP-34` — Foldable & Tablet Multi-Pane Arkitektur (`WindowSizeClass`, `NavigationRail` & genbrug af `VolumeCockpitPane`)
- **1. Unikt opgave-ID:** `AP-34` · **`🟢 [Fri bane]`** · **Bølge `4C`** *(Kilder: `R3-14`, `R4-04`, `QA2-02`, `QA3-15`)*
- **2. Prioritet:** `P4 – Strategisk`
- **3. Berørt skærmbillede eller funktion:** `IronLogScaffold`, `IronLogNavigationRail`, `Today`, `ProgramBuilder` + `VolumeCockpitPane`, `Progress`/`Exercises` + `ExerciseDetailPane`, `AiExport`. Goldens: `foldable-840dp-*.png`, `tablet-1280dp-*.png`.
- **4. Eksisterende problem:** 0 `WindowSizeClass`-, `NavigationRail`- eller 2-pane-tilpasning på foldables/tablets.
- **5. Anbefalet ændring:** Integrér `material3-adaptive` (`currentWindowAdaptiveInfo()`): `IronLogNavigationRail` ved `width >= 600.dp`, `maxWidth = 640.dp` på formularer/settings, og 2-pane layouts ved `width >= 720.dp` hvor `ProgramBuilder` genbruger den rene `VolumeCockpitPane` fra `AP-28` i højre kolonne (så live fold/unfold bevarer både `programId = -1L`-kladder og scroll uden `NavController`-kollision!).
- **6. Konkrete UI/UX-løsningsforslag:** Uændret 4 højværdi 2-pane oplevelser (`Today`, `ProgramBuilder + VolumeCockpitPane`, `Progress/Exercises`, `AI Coach Studio`), drevet af delt state i samme VM.
- **7. Ønsket slutresultat:** Google Play Large Screen-kvalitet uden backstack-desynk ved fold/unfold på foldables.
- **8. Relevante Kotlin-filer & Gradle:** `gradle/libs.versions.toml` (`androidx.compose.material3.adaptive`), `app/build.gradle.kts`, `nav/IronLogScaffold.kt`, ny `nav/IronLogNavigationRail.kt`, `WorkoutSessionScreen.kt`, `ProgramBuilderScreen.kt`, `ui/screens/training/volume/VolumeCockpitScreen.kt` (`VolumeCockpitPane`), `ProgressScreen.kt`, `ExerciseLibraryScreen.kt`, `ui/screens/analytics/AiExportScreen.kt`.
- **9. Navigation / State management:** Fold/unfold skifter rent mellem single-pane `AnimatedContent` og 2-pane `Row` inden for `Screen.ProgramOverview`.
- **10. Tekniske afhængigheder:** Afhænger af `AP-03` (landscape numpad) og `AP-28` (`VolumeCockpitPane`).
- **11. Risiko og kompleksitet:** Høj kompleksitet (uforstyrret i egen Bølge `4C`).
- **12. Acceptkriterier:**
  - `foldable-840dp-dark.png` og `tablet-1280dp-dark.png` viser `IronLogNavigationRail` og 2-pane `ProgramBuilder + VolumeCockpitPane` samt `Progress` `ListDetailPaneScaffold`.
  - Fold/unfold-test bevarer ugemte `programId = -1L` slots ved skift mellem `380dp` og `840dp`.

---

### `AP-35a` — Lock-Screen `"✓ Log Set"` (`WorkoutSetCompletionCoordinator` + `goAsync()` + skiveopdeling)
- **1. Unikt opgave-ID:** `AP-35a` · **`🟢 [Fri bane]`** · **Bølge `0a-3` (`Coordinator`-forberedelse) + `4D`** *(Kilder: `R3-15`, `QA2-06`, `QA3-02`, `QA4-08`, `QA4-12`)*
- **2. Prioritet:** `P2 – Mellem` *(splittet fra `AP-35` jf. `QA4-12`)*
- **3. Berørt skærmbillede eller funktion:** `WorkoutTimerService`, `WorkoutTimerActionReceiver`, `WorkoutSetCompletionCoordinator`, `WorkoutSessionToggle`, `WorkoutSessionViewModel`.
- **4. Eksisterende problem:** (1) `v1` antog fejlagtigt, at `LoggingRepository` udløser live Room-flows til `WorkoutSessionViewModel.pageCache`, og overså at placeholder-vægt (`suggestedWeight`), `RpeAuto` back-offs og `!allSetsLogged`-check bor i UI-lagets `WorkoutSessionLogic.kt` / `WorkoutSessionToggle.kt` (`QA3-02`, `QA4-08`!); (2) `BroadcastReceiver` uden `goAsync()` dræbes før SQLite-commit og kan miste `REASON_NOTIFICATION_ACTION` FGS-vinduet (`QA2-06`, `QA3-02`!).
- **5. Anbefalet ændring:** Udtræk en delt `@Singleton WorkoutSetCompletionCoordinator` i `domain/`, som **både** `WorkoutSessionToggle` og `WorkoutTimerActionReceiver` kalder (håndterer `suggestedWeight`, `RpeAuto` back-offs, `SetMetricsCalculator`, `sessionStartTime`, `!allSetsLogged`, næste-sæt-opslag og emitterer `SharedFlow<LocalDate>` så `WorkoutSessionViewModel.pageCache` invalideres uden state-divergens; rører **ikke** `RD-R2` `finishWorkout`!). I `WorkoutTimerActionReceiver`: brug `val pendingResult = goAsync()` med `withTimeout(8_000L)` + `finally { pendingResult.finish() }` (eller start `WorkoutTimerService` synkront i `onReceive()` med `ACTION_LOG_AND_START_NEXT` mens `REASON_NOTIFICATION_ACTION`-vinduet er aktivt). Vis skiveopdeling fra `PlateCalculator` (`AP-37`) i `BigTextStyle` under hvilen.
- **6. Konkrete UI/UX-løsningsforslag:** Se `v1` for 0-oplåsnings gym-flowet (`[✓ Log 100×5]` · `[Adjust in app]` · `[+30s]`), med idempotent `expectedSetState == UNLOGGED`-guard inde i `WorkoutSetCompletionCoordinator`.
- **7. Ønsket slutresultat:** Hands-free gym-logning med 0 oplåsninger, korrekte back-offs/vægte, 0 FGS-crashes og ren cache-synkronisering med `Today`.
- **8. Relevante Kotlin-filer:** Ny `domain/WorkoutSetCompletionCoordinator.kt`, `ui/screens/training/log/WorkoutSessionToggle.kt:79-150`, `WorkoutSessionLogic.kt:115-223`, `WorkoutSessionViewModel.kt`, `services/WorkoutTimerService.kt`, `services/WorkoutTimerActionReceiver.kt:11-28`, `domain/PlateCalculator.kt`.
- **9. Navigation / State management:** `WorkoutSetCompletionCoordinator.completedWorkoutDates: SharedFlow<LocalDate>` invaliderer `WorkoutSessionViewModel.pageCache`.
- **10. Tekniske afhængigheder:** Afhænger af `AP-02` (FGS-stabilitet) og `AP-37` (stangvægt). `android:exported="false"` på receiver.
- **11. Risiko og kompleksitet:** Mellem–Høj kompleksitet (isoleret fra Glance i egen fase).
- **12. Acceptkriterier:**
  - Integrationstest på `WorkoutSetCompletionCoordinator` + `WorkoutTimerActionReceiver` verificerer: (a) urørt sæt med `weight == 0.0` og `suggestedWeight = 100.0` logges som `100.0 kg` (aldrig `0.0 kg`); (b) `Block sync` Top Set #1 genererer back-offs; (c) dobbeltkald er idempotent; (d) `goAsync()` `finish()` kaldes altid i `finally`; (e) `SharedFlow<LocalDate>` invaliderer `WorkoutSessionViewModel` (`UnconfinedTestDispatcher` + `runCurrent()`).

---

### `AP-35b` — Jetpack Glance Hjemmeskærms-widgets & Android 16 `ProgressStyle` Live Updates
- **1. Unikt opgave-ID:** `AP-35b` · **`🟢 [Fri bane]`** · **Bølge `4D`** *(Kilder: `R3-17`, `QA4-12`)*
- **2. Prioritet:** `P4 – Strategisk` *(splittet fra `AP-35` jf. `QA4-12`)*
- **3. Berørt skærmbillede eller funktion:** 2 nye Jetpack Glance hjemmeskærms-widgets (`NextWorkoutWidget`, `BodyweightTrendWidget`) samt Android 16 `ProgressStyle` på `WorkoutTimerService`.
- **4. Eksisterende problem:** Hjemmeskærmen mangler hurtigt overblik over næste træningspas/ugens sæt og 7-dages morgenvægt-trend, og `WorkoutTimerService` mangler API 36 Live Update-forberedelse.
- **5. Anbefalet ændring:** Tilføj 2 lette offline Jetpack Glance widgets (*Next Workout & Weekly Sets* + *Bodyweight 7d Trend + `+`*) med IronLogs industrielle farver og event-baseret opdatering, samt versions-gated `ProgressStyle` / `setRequestPromotedOngoing(true)` for Android 16+.
- **6. Konkrete UI/UX-løsningsforslag:** Se `v1` (`AP-35` pkt. 6): widget-opdatering udløses kun ved logget pas eller logget kropsvægt (0 baggrundspolling).
- **7. Ønsket slutresultat:** Daglig tilstedeværelse på hjemmeskærmen (100 % offline, 0 batteridræn) og moderne OS-integration på Android 16+.
- **8. Relevante Kotlin-filer & Gradle:** `gradle/libs.versions.toml` (`androidx.glance:glance-appwidget`), `app/build.gradle.kts`, ny pakke `ui/widgets/` (`NextWorkoutWidget.kt`, `BodyweightTrendWidget.kt`), `services/WorkoutTimerService.kt`.
- **9. Navigation / State management:** Klik på `+` i `BodyweightTrendWidget` router via `PendingDeepLink` til `Progress` + `LogBodyweightSheet`.
- **10. Tekniske afhængigheder:** Afhænger af `AP-02` og `AP-35a`. Alle nye DataStore-stier til widgets forbliver dækket af 5-domæne `<cloud-backup>`-ekskluderingen fra `AP-17` (`QA3-03`).
- **11. Risiko og kompleksitet:** Mellem–Høj kompleksitet (nyt Glance-framework).
- **12. Acceptkriterier:**
  - Unit-tests for `NextWorkoutWidget` og `BodyweightTrendWidget` verificerer korrekt rendering med 0 programmer, aktivt program og tom kropsvægtshistorik, samt opdatering ved pas-/vægtlogning.
  - `:app:testDebugUnitTest` og `:app:assembleDebug` er grønne.

---

### `AP-36` — Lokal Health Connect (Android 14/15 Manifest-kontrakter), `LOCALE-explicit` gate, `UiText`/`strings.xml` & sidste fil-split
- **1. Unikt opgave-ID:** `AP-36` · **`🟢 [Fri bane]`** · **Bølge `0a` (megafil-split af `ProgramBuilderViewModel` 1.448 l. & `IronLogScaffold` 1.112 l.) + `4E` (`Health Connect` + `UiText` + resterende split)** *(Kilder: `R3-13`, `R3-19`, `R5-19`, `QA2-16`, `QA3-16`, `QA4-13`)*
- **2. Prioritet:** `P4 – Strategisk` *(megafil-split af `ProgramBuilderViewModel` & `IronLogScaffold` fremrykket til `Bølge 0a`!)*
- **3. Berørt skærmbillede eller funktion:** `AndroidManifest.xml`, `gradle/design-rules.gradle.kts`, `res/xml/locales_config.xml`, `res/values/strings.xml`, `HealthConnectSyncManager`, `UiText`, arkitektur-refaktorering af `AiExportViewModel`/`WorkoutPageLoader`.
- **4. Eksisterende problem:** (1) Manglende Android 14/15 (`targetSdk = 35`) Health Connect Manifest-deklarationer (`VIEW_PERMISSION_USAGE` + `HEALTH_PERMISSIONS` `<activity-alias>` og `ACTION_SHOW_PERMISSIONS_RATIONALE`) får OS til tavst at afvise tilladelsesdialogen (`QA3-16`); (2) aktivering af `locales_config.xml` (fx Dansk) vil skifte `Locale.getDefault()` til `da_DK` og korrumpere `String.format` / `.lowercase()` uden en statisk `LOCALE-explicit`-gate (`QA3-16`, `AGENTS.md` §4 *Domæne*); (3) ViewModels koblet direkte til `Context`/DAO og filer >800 linjer.
- **5. Anbefalet ændring:** Tilføj obligatorisk `ACTION_SHOW_PERMISSIONS_RATIONALE` + API 34+ `VIEW_PERMISSION_USAGE` (`HEALTH_PERMISSIONS`) `<activity-alias>` i `AndroidManifest.xml`; indfør `:app:designRules` `LOCALE-explicit` (forbyder `String.format(` og `.lowercase()/.uppercase()` uden eksplicit `Locale.US`/`Locale.ENGLISH`) **før** `locales_config.xml`; og fuldfør udskillelse af `AiExportRepository`, `UiText` og resterende filer >800 linjer (efter `ProgramBuilderViewModel` og `IronLogScaffold` allerede er splittet i `Bølge 0a`). **Fortsat 0 `android.permission.INTERNET`!**
- **6. Konkrete UI/UX-løsningsforslag:** Se `v1` for *Settings -> Data & AI* Health Connect-række med 100 % offline-etiket.
- **7. Ønsket slutresultat:** Android 14/15-kompatibel lokal Health Connect, locale-sikker formatering på tværs af sprog og ren modulær arkitektur under 800 linjer pr. fil.
- **8. Relevante Kotlin-filer & XML:** `gradle/libs.versions.toml`, `gradle/design-rules.gradle.kts` (`LOCALE-explicit`), `AndroidManifest.xml`, `res/xml/locales_config.xml`, `res/values/strings.xml`, ny `data/health/HealthConnectSyncManager.kt`, `ui/screens/analytics/AiExportViewModel.kt`, `ui/screens/training/log/WorkoutPageLoader.kt`, `ui/common/UiText.kt`.
- **9. Navigation / State management:** Health Connect permission-launcher kun ved bruger-tilvalg i `SettingsScreen`.
- **10. Tekniske afhængigheder:** `LOCALE-explicit` gate skal være grøn før `locales_config.xml` aktiveres.
- **11. Risiko og kompleksitet:** Høj kompleksitet (3 del-leverancer i `Bølge 4E`).
- **12. Acceptkriterier:**
  - `:app:designRules` (`LOCALE-explicit`) har `0` uspecificerede `String.format`/`.lowercase()`/`.uppercase()` i `app/src/main/`.
  - `AndroidManifest.xml` indeholder `ACTION_SHOW_PERMISSIONS_RATIONALE`, API 34+ `VIEW_PERMISSION_USAGE` (`HEALTH_PERMISSIONS`) og **0** `android.permission.INTERNET`.
  - `0` Kotlin-filer `> 800` linjer og `0` imports af `Context`/`data.dao.*` i `*ViewModel.kt`.

---

### `AP-37` — *[NY fra QA4-14]* In-app Skiveberegner uden `targetRx`-gate, valgfri stangvægt (`startingWeightKg` på `BARBELL`) & `PlateCalculatorSheet`
- **1. Unikt opgave-ID:** `AP-37` · **`🟢 [Fri bane]`** *(udvider eksisterende `#107d` `startingWeightKg` til `BARBELL` uden skema-migration)* · **Bølge `1D` (`UserPreferencesRepository`-nøgler) + `3A` (`ExerciseGridCard`/`Sheet`) + `3C` (`EditExerciseScreen`) + `3D` (`SettingsScreen`)** *(Kilde: `QA4-14`)*
- **2. Prioritet:** `P1 – Høj`
- **3. Berørt skærmbillede eller funktion:** `ExerciseGridCard` (`plateLine`), `PlateCalculator`, `EditExerciseScreen` (`startingWeightKg`), `SettingsScreen` (tilgængelige skiver), nyt `PlateCalculatorSheet`. Goldens: `workout-session-active-*.png`, ny `plate-calculator-sheet-*.png`.
- **4. Eksisterende problem:** (1) `ExerciseGridCard.kt:424-434` pakker `plateLine?.let` ind i `targetRx?.let`, så skiveberegningen er 100 % skjult på ad-hoc pas (`"+ Start empty workout"`) og på øvelser tilføjet med `"+ Add exercise"` midt i et pas; (2) `PlateCalculator.kt:9-12` hardcoder `20.0 kg` stang og faste skiver `[20, 15, 10, 5, 2.5, 1.25]`, så `15 kg`-stænger, `10/12 kg` EZ-stænger, `25 kg` Trap/SSB-stænger og `25 kg`-skiver giver forkerte tal.
- **5. Anbefalet ændring:** Fjern `targetRx?.let`-omslaget omkring `plateLine` i `ExerciseGridCard.kt:424`; eksponér det allerede eksisterende `Exercise.startingWeightKg`-felt i `EditExerciseScreen` for `EquipmentType.BARBELL` (*"Bar weight"*, default `20 kg`, chips `10 · 12 · 15 · 20 · 25 kg` — **0 Room-migration**!); tilføj valgfri `25 kg` / `1.25 kg` skive-toggles i `SettingsScreen` (lagret i DataStore); og gør `plateLine` på kortet klikbar for at åbne et kompakt `PlateCalculatorSheet` (visuel skivestak pr. side + opvarmningshop eller hurtig totalvægt-opslag).
- **6. Konkrete UI/UX-løsningsforslag:**
  - `ExerciseGridCard`: Viser altid `plateLine` når `plateLine != null` (fx `"Plates: 2 × 20 + 5 /side (15 kg bar)"`), som en diskret `48dp`-høj klikbar tonal linje under subheaderen.
  - `EditExerciseScreen`: Når `equipment == EquipmentType.BARBELL`, vises `"Bar weight (kg)"` med hurtig-chips `10 · 12 · 15 · 20 · 25` + valgfrit talfelt (gemmes i `Exercise.startingWeightKg`, default `20.0`).
- **7. Ønsket slutresultat:** Korrekt, klikbar skivevejledning på *alle* stang- og maskinøvelser — også på ad-hoc pas og ikke-standard stænger — med 0 DB-migrationer.
- **8. Relevante Kotlin-filer:** `domain/PlateCalculator.kt:9-35`, `ui/screens/training/log/ExerciseGridCard.kt:424-434, 739-765`, ny `ui/screens/training/log/PlateCalculatorSheet.kt`, `ui/screens/training/exercises/library/EditExerciseScreen.kt`, `ui/screens/settings/SettingsScreen.kt`, `data/repository/UserPreferencesRepository.kt`.
- **9. Navigation / State management:** `PlateCalculator.calculate(totalKg, barWeightKg, availablePlates)` modtager `exercise.startingWeightKg` (default `20.0` ved `0.0` på `BARBELL`) + brugerens skivepræferencer.
- **10. Tekniske afhængigheder:** **0 Room-migration.** Leverer også stangvægt-støtte til `AP-35a`'s låseskærms-skiveberegning!
- **11. Risiko og kompleksitet:** Lav kompleksitet.
- **12. Acceptkriterier:**
  - `PlateCalculatorTest` verificerer korrekt opdeling ved `barWeightKg = 10.0, 15.0, 20.0, 25.0` samt med/uden `25 kg`- og `1.25 kg`-skiver.
  - Compose UI-test på `ExerciseGridCard` med `targetRx = null` (ad-hoc pas) bekræfter at `plateLine` er synlig og åbner `PlateCalculatorSheet` ved klik.

---

### `AP-38` — *[NY fra QA4-15]* Opvarmningssæt & `WarmupRampSheet` (RD-R2-sikker ramp-up vs. `"W"`-sæt til Ejer-Interview)
- **1. Unikt opgave-ID:** `AP-38` · **`🟠 [Udfordrer #119 og RD-R2 hvis Alt B vælges; 🟢 Fri bane ved Alt A]`** · **Bølge `3A` (`Log`)** *(Kilde: `QA4-15`)*
- **2. Prioritet:** `P2 – Mellem`
- **3. Berørt skærmbillede eller funktion:** `ExerciseGridCard`, nyt `WarmupRampSheet` (Alt A) / `SetInput` + `HardSetConstants` + `WorkoutSessionLogic` (Alt B). Goldens: ny `warmup-ramp-sheet-*.png`.
- **4. Eksisterende problem:** IronLog har ingen opvarmningssæt-flow ud over `HardSetConstants.isWarmup` (`weight < exerciseMaxKg * 0.4`, `#119`). Logges reelle opvarmningssæt på `50 % / 70 % / 85 %` af dagens topvægt ind som almindelige `SetInput`-rækker, tælles de med i hårde arbejdssæt (fordi `> 40 %` og `DEFAULT_RPE = 8`), starter 3-minutters arbejdstimer og ødelægger `setNumber == 1` `Top set` back-off-logik!
- **5. Anbefalet ændring:**
  - **Anbefalet standard (Alt A — 100 % `RD-R2`-sikker, 0 DB-migration):** Tilføj en `[Warm-up]`-chip / integreret tab i `PlateCalculatorSheet` (**`WarmupRampSheet`**) på `ExerciseGridCard`s subheader. Ud fra dagens mål-/topvægt (`targetRx?.weightKg ?: firstWorkingSetKg`) og stangvægten (`AP-37`) beregnes automatisk 3–4 ramp-up-trin (`bar × 10`, `50 % × 5`, `70 % × 3`, `85 % × 1–2`) med afkrydsningsbokse pr. opvarmningstrin, valgfri kort `45s`-timer og skivevisning pr. trin — **uden at forurene `set_inputs`, `HardSetConstants` `40%`-reglen eller `RD-R2` `ProgressionEngine`**!
  - **Alternativ til Ejer-Interview (Alt B — kræver ejerbeslutning mod `#119` & `RD-R2`):** Tilføj `isWarmup: Boolean = false` på `SetInput` (`"W"`-badge på sætrækken via Room v46-migration), og filtrér `!set.isWarmup` fra *før* volumenberegning (`HardSetConstants`/`AnalyticsDao`), hviletimer-trigger og `WorkoutSessionLogic` / `ProgressionEngine` (`RD-R2`).
- **6. Konkrete UI/UX-løsningsforslag (Alt A):**
  - På udfoldet `ExerciseGridCard` på `BARBELL`/`DUMBBELL`/`MACHINE`: subheader-chip `[Warm-up]` åbner `WarmupRampSheet` med 4 tjekkbare trin (`20 kg × 10`, `70 kg × 5 [25/side]`, `100 kg × 3 [40/side]`, `120 kg × 1 [50/side]`), hvor `barWeightKg` fra `AP-37` bruges direkte og state huskes in-memory pr. session/øvelse.
- **7. Ønsket slutresultat:** Løfteren får en hurtig, skive-beregnet opvarmningsrampe direkte på kortet uden at ødelægge muskelvolumen eller `Top set`-progression.
- **8. Relevante Kotlin-filer:** `ui/screens/training/log/ExerciseGridCard.kt`, ny `ui/screens/training/log/WarmupRampSheet.kt`, ny `domain/WarmupRampCalculator.kt` (samt evt. `SetInput.kt` / `HardSetConstants.kt` / `WorkoutSessionLogic.kt` kun hvis ejer vælger Alt B).
- **9. Navigation / State management:** In-memory `checkedWarmupStepsByExercise: Map<Long, Set<Int>>` i `WorkoutSessionUiState` (`SavedStateHandle`) for Alt A.
- **10. Tekniske afhængigheder:** Genbruger `PlateCalculator` og `startingWeightKg` fra `AP-37`.
- **11. Risiko og kompleksitet:** Lav kompleksitet (Alt A); Høj domænerisiko (`RD-R2`) ved Alt B.
- **12. Acceptkriterier:**
  - `WarmupRampCalculatorTest` verificerer korrekte afrundede ramp-trin for `targetKg = 140.0` med `barWeightKg = 20.0` (og `15.0`), inkl. `0` påvirkning på `PlannedVolumeCalculator`, `HardSetConstants` og `ProgressionEngine`.
  - `warmup-ramp-sheet-dark.png` viser trin, skiveopdeling og afkrydsningsstate.

---

### `AP-39` — Automatisk Post-Peak Vægt-Drop (`−10 %`, justerbar) for `STRAIGHT_SETS` (`0` `RD-R2` / `0` Room v46)
- **1. Unikt opgave-ID:** `AP-39` · **`✅ [Ejer-beslutning #145.9 — 0 RD-R2 / 0 Room v46]`** *(Erstatter det fravalgte superset-/pause-forslag fra `QA4-16` med ejerens konkrete behov fra 2026-12-12)* · **Bølge `4B`** *(Kilde: `Ejer #145.9`)*
- **2. Prioritet:** `P2 – Mellem`
- **3. Berørt skærmbillede eller funktion:** Blokskift ud af `BlockType.PEAK` (`ProgramRepository.advanceProgramToWeek`, `WorkoutSessionWorkout`, `ProgramBuilderPresets`, `VolumeCockpitViewModel`), `SettingsScreen` (`Off / 5% / 10% / 15%`) og ugeskifts-snackbar på `Today`.
- **4. Eksisterende problem:** Når løfteren afslutter `PEAK` (fx tæt på 8 reps) og går videre til `DELOAD` eller springer direkte til `ACCUMULATION` (12 reps), overtager `ProgressionPreset.STRAIGHT_SETS`-øvelser stadig deres tunge `PEAK`-vægt (`nextSessionTargetWeight` / slot-startvægt), så brugeren manuelt må sænke vægten på samtlige `STRAIGHT_SETS`-øvelser. Samtidig må et eventuelt skift gennem `PEAK → DELOAD → ACCUMULATION` **aldrig** trække `10 %` fra to gange (`−19 %`), når `DELOAD` afsluttes.
- **5. Anbefalet ændring:** Tilføj en ren, RD-R2-fri blokovergangsregel (ny lille domænehjælper `domain/PostPeakStraightSetReset.kt`), som **udelukkende** aktiveres når **`previousBlock == BlockType.PEAK && newBlock in setOf(BlockType.DELOAD, BlockType.ACCUMULATION)`**:
  - Find alle `ExerciseSlot`s på programmet med `ProgressionPreset.fromStored(slot.progressionPreset) == ProgressionPreset.STRAIGHT_SETS` og aktiv målvægt `w > 0.0`.
  - Beregn ny vægt = `ProgressionEngine.floorToIncrement(w * (1.0 - resetPercent), increment)` (bruger kun den frosne `floorToIncrement`-hjælper læsende uden at røre `ProgressionEngine.kt`!).
  - Opdatér både slottets målvægt (`nextSessionTargetWeight` / draft-vægt) og eventuelle endnu ikke påbegyndte/uloggende `PlannedExercise`-rækker i samme `db.withTransaction`.
  - Fordi `DELOAD → ACCUMULATION` har `previousBlock == DELOAD != PEAK`, udløses resettet **højst én gang pr. cyklus** (`0` risiko for `−10 % × 2`), uanset om brugeren tager `DELOAD` eller hopper direkte `PEAK → ACCUMULATION`!
  - Gør procentsatsen justerbar i `Settings` via `UserPreferencesRepository` (`Off`, `5%`, `10%` [standard], `15%`).
- **6. Konkrete UI/UX-løsningsforslag:**
  - **`Settings -> WORKOUT` (eller under `PROGRESSION`):** Én kompakt række `"Post-Peak Straight Sets drop"` med `IronLogSegmentedControl` (`Off | 5% | 10% | 15%`, standard `10%`) og 1-linjes hjælpetekst: `"Resets Straight Sets once when leaving Peak for Deload or Accumulation."`
  - **Snackbar ved blokskift (`Today` / `PostSession`):** Når `STRAIGHT_SETS`-vægte faktisk sænkes ved blokskiftet, vises `"Accumulation Week 1 · Straight sets −10% · Undo"` (`Undo` via `WeekAdvanceUndoPayload` gendanner både uge/blok OG samtlige tidligere `STRAIGHT_SETS`-vægte atomart).
- **7. Ønsket slutresultat:** Problemfri overgang fra tung `PEAK` til høj-rep `ACCUMULATION` (med eller uden `DELOAD`), fuld kontrol over procentsatsen og 100 % sikkerhed mod dobbelt vægt-drop.
- **8. Relevante Kotlin-filer:** Ny `domain/PostPeakStraightSetReset.kt`, [ProgramRepository.kt:144-189](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/data/repository/ProgramRepository.kt#L144-L189) (`advanceProgramToWeek`), [WorkoutSessionWorkout.kt:416-474](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionWorkout.kt#L416-L474) (`WeekAdvanceUndoPayload` / `undoAdvanceWeek`), [ProgramBuilderPresets.kt:98-145](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderPresets.kt#L98-L145) (direkte blokskift i Builder), [VolumeCockpitViewModel.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/VolumeCockpitViewModel.kt), [UserPreferencesRepository.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/data/repository/UserPreferencesRepository.kt), [SettingsScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/settings/SettingsScreen.kt) + `SettingsViewModel.kt`.
- **9. Navigation / State management:** `WeekAdvanceUndoPayload` udvides med `previousStraightSetWeights: Map<Long, Double?>` så fortrydelse genskaber eksakte tidligere slot-vægte i samme transaktion.
- **10. Tekniske afhængigheder:** **`0` ændringer i frosne `RD-R2`-filer** (`BlockType.kt`, `ProgressionStrategy.kt`, `ProgressionEngine.kt`, `WorkoutSessionFinish.kt`) og **`0` Room-migration** (genbruger eksisterende slot-/prefs-felter). Kræver `Bølge 3B` og `3D` landet før `Settings`-delen merges (eller placerer DataStore-nøglen sammen med `1D` og UI i `4B`).
- **11. Risiko og kompleksitet:** Lav–Mellem kompleksitet. Edge-cases: `weight <= 0.0` eller `Off` (`0%`) rører ingen slots; direkte valg i `Builder` gemmer sig gennem `ProgramBuilder`s `pushUndo()`.
- **12. Acceptkriterier:**
  - `PostPeakStraightSetResetTest` verificerer: (a) `PEAK → ACCUMULATION` (`10%`) sænker kun `STRAIGHT_SETS` (`100.0 -> 90.0`, `82.5 -> 72.5` m. `2.5` increment) og efterlader `BLOCK_DEFAULT`, `DOUBLE_PROGRESSION`, `CUSTOM`, `HIT_STANDARD` samt `weight <= 0.0` 100 % urørt; (b) `PEAK → DELOAD` (`−10%`) efterfulgt af `DELOAD → ACCUMULATION` sænker **kun én gang** (`0` dobbelt-drop); (c) indstillingen `Off / 5% / 10% / 15%` respekteres deterministisk.
  - `WorkoutSessionViewModelTest` (med `UnconfinedTestDispatcher` + `runCurrent()`) verificerer, at `undoAdvanceWeek` gendanner præcis de oprindelige `STRAIGHT_SETS`-vægte.


---

## 4. Tværgående ensartethed, `:app:designRules` & Golden-Matrix (`v2`)

### A. Autoritativ komponent- og token-arkitektur (`Bølge 0b`)
1. **Overflader & kanter (`AP-04`, `AP-05`):**
   - `CardContainer` (`#FFFFFF` Light / `#1C2026` Dark) anvendt på alle ~25 kort og `BottomNavBar`; monoton Light `surfaceContainer`-rampe (`#F4F6F9` bg, `#F7F9FC` Low, `#EEF2F6` Container, `#E5EAF0` High, `#DCE2EA` Highest); `WarningContainerLight = #FFE08A`.
   - 5-trins radieskala (`8, 12, 16, 28, PillShape`) + `groupedVerticalCardShape` / `groupedHorizontalItemShape` (`16.dp` ydre / `8.dp` indre). Alle 11+ oversete radier (`DayChipShape 24dp`, `MuscleTargetEditorSheet`/`PostWorkoutSurveySheet 24/6dp`, `Skeleton 14/4/2dp`, `DateStrip 12dp`, `50%`) migreres.
2. **Dialoger, Sheets & 2-lags Snackbars (`AP-06`, `AP-20`):**
   - Kun `IronLogTextInputDialog`, `IronLogInfoDialog`, `IronLogDatePickerDialog`, `IronLogConfirmDialog`, `IronLogSheetHeader` (`heading()`), eksisterende `IronLogSelectableRow` (`IronLogBottomSheet.kt:192` med `secondaryContainer` + `SelectedOutline`) og M3 slot-`IronLogSnackbar` (uden ydre `12.dp` padding).
   - 2-lags snackbar: lokal `IronLogSnackbarHost` i modale `DialogWindow`-sheets + `IronLogScaffold`-host med `@Singleton UndoActionDispatcher` (rene ID'er, `SupervisorJob`-scope).
3. **Typografi, Ikoner & Bevægelse (`AP-20`, `AP-22`, `AP-32`):**
   - Frikoblede tal-tokens (`IronLogTimerValue = 36.sp`, `IronLogActiveCellValue = 24.sp`, `IronLogNumpadDigit = 24.sp`, `IronLogHeroValue = 24.sp`) + strengt monoton `IronLogTypography` med registrerede `Roboto Flex`-vægte (`500`, `650`, `800`).
   - 100 % `Lucide`-ikonsystem (`material-icons-extended` fjernet); `motionEnabled()`-hjælpere i [Motion.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/theme/Motion.kt).

### B. Opdaterede Gradle Design-Gates (`:app:designRules` i [design-rules.gradle.kts](file:///e:/Ironlog/gradle/design-rules.gradle.kts))
Bemærk det korrekte Gradle-tasknavn **`:app:designRules`** (aggregeret i **`:app:verifyDesign`** sammen med `:app:verifyRoborazziDebug`, `:app:checkAgentRulesSync`, `:app:checkDesignSync` og `:app:designRulesRatchetSelfTest` — aldrig `:app:checkDesignRules`, jf. `QA2-15`).

| Regel-ID | Regex / Kontrol | `exemptPaths` | Indført i |
|---|---|---|---|
| `ICON-lucide-only` | Forbyder `androidx\.compose\.material\.icons` i `app/src/main/` | `—` (ratchet til `0` i `Bølge 4A`) | `Bølge 4A` (`AP-20`) |
| `DIALOG-ironlog-only` | `\bAlertDialog\s*\(` og `\bDatePickerDialog\s*\(` | `ui/components/IronLogConfirmDialog.kt`, `ui/components/IronLogDialogs.kt` | `Bølge 0b`/`4A` (`AP-20`) |
| `SNACKBAR-ironlog-only` | `\bSnackbar(?:Host)?\s*\(` | `ui/components/IronLogSnackbar.kt`, `test/screenshots/` | `Bølge 0b`/`2` (`AP-06`) |
| `SHAPE-tokens-only` | `\bRoundedCornerShape\s*\(\s*(\d+\.dp\|percent\s*=)` | `ui/theme/` (dækker også `24/12/4/2dp` og `50%`) | `Bølge 0b`/`4A` (`AP-05`, `QA1-10`) |
| `LOCALE-explicit` | `String\.format\(` og `\.(?:lowercase\|uppercase)\(\s*\)` uden eksplicit `Locale` | `test/` | `Bølge 4E` (`AP-36`, `QA3-16`) |

### C. Opdateret Golden-Matrix (`v2`) — Kontrakt & Nye Roborazzi-Goldens (`QA1-15`)
1. **Fjernelse af umulig produktionstilstand (`QA1-15`):** `shell-today-2x-light/dark.png` opdateres så testopstillingen aldrig viser `RestTimerBar` og `FinishWorkoutBar` samtidig (afspejler `IronLogScaffold.kt:623-628` og `AP-12` `everySetLogged`).
2. **Obligatoriske nye Roborazzi-goldens (samlet 14+ nye PNG'er optaget én gang efter Bølge 0b / Bølge 3–4 med manifest i `docs/baseline.md` §3):**
   - `shell-today-active-nav-dark.png` & `-light.png` (`873dp` med udfoldet øvelseskort + synlig `BottomNavBar`, `AP-12`).
   - `shell-rest-bar-done-2x-dark.png` & `-light.png` (ægte `RestTimerDoneBar` ved `2.0×`, `AP-07`, `QA1-15`).
   - `log-rest-timer-custom-light.png` (åben `Custom`-hvile-stepper i `IronLogOverflowMenu` i Light Mode, verificerer `>= 3.0:1`, `AP-04`/`AP-07`, `QA1-15`).
   - `numpad-landscape-304dp-dark.png` & `-light.png` (`800×360dp` side-docket `CustomNumpad` + aktiv `UnifiedSetRow`, `AP-03`, `QA1-15`).
   - `dialog-text-input-light.png` & `-dark.png` samt `dialog-info-light.png` & `-dark.png` (`IronLogDialogs`, `AP-20`, `QA1-15`).
   - `progress-bodyweight-sheet-2x-dark.png` (`"124.85 kg"` ved `fontScale = 2.0f`, `AP-01`, `QA3-12`).
   - `settings-notifications-blocked-dark.png` (`Settings -> REST TIMER` advarselsrække, `AP-10`).
   - `post-session-share-card-dark.png` (`1080×1350` delingskort med 0/4 PRs uden kropsvægt, `AP-31`).
   - `progress-volume-lens-dark.png` & `progress-recovery-lens-dark.png` (`AP-33` 3-linsers dashboard).
   - `foldable-840dp-dark.png` & `tablet-1280dp-dark.png` (`NavigationRail` + 2-pane `ProgramBuilder + VolumeCockpitPane`, `AP-34`).
3. **Tværgående testkontrakt (`START-HER.md:19-22`, `QA2-16`):**
   - Alle tests der instantierer `WorkoutSessionViewModel` SKAL bruge `@Test` + `UnconfinedTestDispatcher` + `runCurrent()` (aldrig `runTest` / `advanceUntilIdle()`).
   - Alle Compose UI-tests bruger medlemsfunktionen `composeTestRule.onAllNodes(...)` (aldrig top-level import).
   - Kontrastpar verificeres med `uimeasure.py` (`>= 4.5:1` brødtekst, `>= 3.0:1` interaktive grænser/ikoner).

---

Skills: `planlaegning`, `verificer-paastand`, `compose-component-design`, `compose-state-and-effects`, `compose-ui-testing-patterns`, `edge-to-edge`, `adaptive` · fravalgt: `ui-builder` / `domain-builder` / `ux-review` / `run-ironlog` (planlægnings-/revideringsfase uden kodeændring, ADB eller Gradle).
