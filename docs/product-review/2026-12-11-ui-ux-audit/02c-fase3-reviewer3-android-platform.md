# FASE 3 – Individuel UI/UX & Android-Platform Reviewrapport (Hold 1 · Reviewer 3)

**Projekt:** IronLog (`com.example.ironlog` / namespace `com.example.mymenuapp`)  
**Git-stand:** `main` @ `6855ab1c` (`minSdk = 28`, `targetSdk = 35`, `compileSdk = 35`, 100 % Jetpack Compose)  
**Reviewer-profil:** Senior Android UI/UX & Jetpack Compose Reviewer — **Hold 1, Reviewer 3 (`R3-01` .. `R3-20`)**  
**Primært ekspertfokus:** Reviewområde C (Android-native UX, Systemnavigation, Predictive Back, Edge-to-Edge/Insets, IME vs. `CustomNumpad`, Permissions, `WorkoutTimerService` & Notifikationer, Konfigurationsændringer/Process Death, Sharesheet, Backup/D2D og Android-platformmuligheder) samt bred dækning af Reviewområder A–H på tværs af alle 9 skærmområder.

---

## Samlet vurdering (Executive Summary)

IronLog har en stærk visuel kerneidentitet, gennemtænkt typografi (`Roboto Flex` med `tnum`), en velstruktureret 10-rolles haptisk motor (`TouchRole`) og høj disciplin omkring offline-first træningslogning. Når applikationen derimod bedømmes kompromisløst som en **moderne Android 15/16-applikation (`targetSdk = 35`)**, afslører gennemgangen af de renderede Roborazzi-goldens og Kotlin/Manifest-kildekoden en række alvorlige platform- og UX-brister:

1. **Kritisk svigt i `WorkoutTimerService` og låseskærms-oplevelsen (`R3-01`):** Under aktiv hvile mangler `setContentIntent` helt (tryk på notifikationen gør intet), `"Rest over"`-kanalen (`IMPORTANCE_HIGH`) afspiller telefonens standard-beskedlyd/-vibration *uanset* om bip/vibration er slået fra i IronLogs Settings, næste sæts mål forsvinder fra låseskærmen efter blot **3 sekunder**, og tryk på `"Open set"` opretter en **duplikeret `MainActivity`-instans** oven på den eksisterende pga. manglende `singleTop`.
2. **Edge-to-edge-, API 35- og inset-fejl (`R3-02`):** `Theme.kt` overskriver `enableEdgeToEdge` med den i API 35 ignorerede `window.statusBarColor`, koldstart i mørkt tema giver hvidt vindues-flash, `AiExportScreen` efterlader et synligt `24–48dp` hul under sin sticky bundbar, og `PostSessionFlashScreen` samt `ExerciseLibraryScreen` påfører dobbelte bund-insets.
3. **Hullet System Back / Predictive Back, Permission-blindgyde, IME/Numpad-friktion og Process Death-datatab (`R3-03` .. `R3-07`):** Predictive Back er ikke aktiveret i Manifestet; System Back fra `"Edit sets"` på en afsluttet dagens træning lukker hele appen til Home; afvises `POST_NOTIFICATIONS` ved første sæt, er der nul status eller genvej i Settings; og rotation/process death kasserer åbne ark, omdøbningsdialoger, `AnalyticsViewModel`-tilstand samt hele `PostSessionFlashScreen` (som aldrig kan genåbnes).

Nedenfor følger **20 konkrete, verificerede og handlingsorienterede observationer (`R3-01` .. `R3-20`)**.

---

## Detaljerede observationer (`R3-01` – `R3-20`)

---

### R3-01 — Kritisk svigt i `WorkoutTimerService`: Dødt notifikationstryk under hvile, uønsket OS-beskedlyd på `IMPORTANCE_HIGH`-kanal, 3-sekunders låseskærms-selvdestruktion og duplikeret `MainActivity`

1. **ID på observationen:** `R3-01` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kildekode: [WorkoutTimerService.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/services/WorkoutTimerService.kt#L65-L90), [WorkoutTimerService.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/services/WorkoutTimerService.kt#L119-L145), [WorkoutTimerService.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/services/WorkoutTimerService.kt#L405-L499), [AndroidManifest.xml](file:///e:/Ironlog/app/src/main/AndroidManifest.xml#L26-L45), [SettingsScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/settings/SettingsScreen.kt#L149-L165), [ScaffoldBars.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/ScaffoldBars.kt#L140).
   - Inspicerede goldens: `shell-rest-bar-running-dark.png`, `shell-rest-bar-done-light.png`, `settings-dark.png`, `settings-light.png`.
3. **Beskrivelse af det eksisterende problem:**
   Hviletimerens foreground-service og notifikationsarkitektur har fem sammenhængende fejl:
   - **Intet `contentIntent` under aktiv hvile:** I `buildNotification` (`WorkoutTimerService.kt:457-460`) kaldes `builder.setContentIntent(pendingIntents.openSet)` **kun når `!isResting` (`seconds == 0`)**. I hele hvileperioden (typisk 1–5 minutter) har den igangværende notifikation (`ID 142`) ingen `contentIntent`.
   - **Skjult næste-sæt-kontekst under hvile & 3-sekunders selvdestruktion ved udløb:** Selvom `nextSet` sendes med `ACTION_START` (`WorkoutTimerService.kt:254`), tvinger linje 433 `val go = if (isResting) null else nextSet?.let(::goText)` og viser kun `"IronLog"` / `"Rest"`. Når uret rammer `0:00`, vises `"Rest over"` + `"Go: <Øvelse> · set N · kg × reps"`, men `FinishedRestNotification` (`WorkoutTimerService.kt:68, 85, 132-134`) kalder `stopForeground(STOP_FOREGROUND_REMOVE)` og `stopSelf()` efter blot **`FINISH_LINGER_MS = 3_000L` (3 sekunder)** — mens appens interne `RestTimerDoneBar` bliver stående i **180 sekunder** (`RestDoneWindowSeconds = 180`, `ScaffoldBars.kt:140`).
   - **Dobbelt/uønsket OS-lyd og vibration:** `DONE_CHANNEL_ID` oprettes med `NotificationManager.IMPORTANCE_HIGH` uden `.setSound(null, null)` eller `.enableVibration(false)` (`WorkoutTimerService.kt:492-498`). Fordi `ID 143` annulleres ved hver ny hvile (`manager.cancel(staleId)`, linje 345), postes `ID 143` som en ny `IMPORTANCE_HIGH`-notifikation ved hvert udløb. Android afspiller derfor telefonens standard-notifikationslyd og standardvibration — *også når brugeren har slået `"Beep when rest ends"` (standard `false`) og `"Vibrate when rest ends"` fra i `SettingsScreen`*, og oven i `ToneGenerator`-bippene når bip er slået til.
   - **Duplikeret `MainActivity` ved tryk på `"Open set"`:** `MainActivity` har standard `launchMode="standard"` i `AndroidManifest.xml:26-31`, og `NotificationPendingIntents.openSet` (`WorkoutTimerService.kt:405-410`) opretter `Intent(context, MainActivity::class.java)` uden `FLAG_ACTIVITY_SINGLE_TOP` / `FLAG_ACTIVITY_CLEAR_TOP`. Tryk på `"Open set"` starter derfor en **ny `MainActivity`-instans** oven på den eksisterende task-stack.
   - **1 Hz Binder-opdateringer & forældede Android 2.x-ikoner:** `timerManager.timerState.collect` (`WorkoutTimerService.kt:121-126`) kalder `NotificationManager.notify(142, ...)` hvert eneste sekund (180 IPC-kald på 3 min), selvom `.setUsesChronometer(true).setChronometerCountDown(true)` tæller ned native i SystemUI. Action-knapperne bruger desuden forældede `android.R.drawable.ic_menu_edit`, `ic_input_add` og `ic_media_next` (linje 459–466).
4. **Hvorfor det er et problem:**
   Under styrketræning låser brugeren konstant telefonen eller skifter til Spotify/YouTube mellem sæt. Når brugeren under hvilen trykker på notifikationen for at vende tilbage til IronLog, sker der ingenting. Når hvilen udløber med telefonen på bænken eller i lommen, forsvinder beskeden med hvilke skiver/vægt der skal på stangen efter 3 sekunder, før brugeren når at kigge på låseskærmen. Og når brugeren når at ramme `"Open set"`, duplikeres hele appens Activity-stak, så System Back bagefter hopper tilbage til en gammel kopi af appen. Samtidig brydes brugerens lyd-/vibrationsvalg i Settings af OS-kanalens standardlyd.
5. **Den anbefalede forbedring:**
   Gør notifikationen klikbar i *alle* tilstande med `singleTop`-routing, vis næste sæts mål under hele hvilen, lad `"Rest over"` blive stående på låseskærmen i samme 3-minutters vindue som `RestTimerDoneBar` (indtil brugeren åbner appen, logger næste sæt eller starter ny hvile), gør `DONE_CHANNEL_ID` lyd-/vibrationsløs på kanalniveau så appens egne Settings-switches styrer alarmen 100 %, og fjern 1-sekunds `notify()`-spam.
6. **Konkret løsningsforslag:**
   - Sæt `android:launchMode="singleTop"` på `.MainActivity` i `AndroidManifest.xml` og tilføj `Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP` på `openSet`-`Intent`.
   - Sæt **altid** `.setContentIntent(pendingIntents.openSet)` på `NotificationCompat.Builder` — både når `isResting == true` og `!isResting`.
   - Vis næste sæt under selve hvilen: `contentTitle = "Resting · ${nextSet?.exerciseName ?: "Workout"}"`, `contentText = nextSet?.let { "Up next: Set ${it.setNumber} · ${formatWeight(it.weightKg)} kg × ${it.reps}" } ?: "Tap to return to workout"`.
   - Post igangværende notifikation én gang ved start og kun igen ved `+30s` / preset-skift (fjern `.setProgress(...)` som tvinger 1 Hz IPC, og lad `ChronometerCountDown` eje nedtællingen i SystemUI).
   - Opret en ny versions-id for færdig-kanalen (`workout_timer_done_silent_v2`, slet den gamle `workout_timer_done_channel` via `deleteNotificationChannel`, da Android låser eksisterende kanalers lyd): sæt `.setSound(null, null)` og `.enableVibration(false)` på kanalen, så `WorkoutTimerService`'s egne `playBeep()`, `requestAudioFocus()` og `vibrateRestEnd()` respekterer Settings-toggles præcist.
   - Ved udløb (`0:00`): nedton foreground-servicen (`stopForeground(STOP_FOREGROUND_DETACH)` + `stopSelf()` efter at lyd-ducking på `2.5s` er færdig), men **lad selve `"Rest over"`-notifikationen (`ID 143`) blive stående med `.setTimeoutAfter(180_000L)` og `.setAutoCancel(true)`**, og annullér `ID 143` automatisk fra `TimerManager` / `WorkoutSessionToggle` så snart næste sæt logges eller appen kommer i forgrunden. Udskift `android.R.drawable.*` med egne 24dp vektor-drawables i `res/drawable/`.
7. **Forventet effekt på brugeroplevelsen:**
   Låseskærmen og notifikationsgardinet fungerer pålideligt i fitnesscenteret: ét tryk bringer altid brugeren direkte tilbage til det aktive pas uden Activity-dubletter, næste sæts vægt/reps kan aflæses på låseskærmen under hele hvilen og efter udløb, og lyd/vibration følger Settings uden uventede besked-pling.
8. **Prioritet:** `P0 – Kritisk`
9. **Eventuelle tekniske overvejelser:**
   Android tillader ikke at ændre lyd/vibration programmatisk på en allerede oprettet `NotificationChannel`; derfor *skal* kanal-ID'et roteres til fx `workout_timer_done_v2` samtidig med `manager.deleteNotificationChannel("workout_timer_done_channel")`.

---

### R3-02 — Edge-to-Edge, API 35 `statusBarColor`-konflikt, hvidt koldstarts-flash i Dark Mode og afskårne/dobbelte system-bar insets

1. **ID på observationen:** `R3-02` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kildekode: [MainActivity.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/MainActivity.kt#L63-L103), [Theme.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt#L528-L537), [themes.xml](file:///e:/Ironlog/app/src/main/res/values/themes.xml#L1-L5), [IronLogScaffold.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L405-L431), [AiExportScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportScreen.kt#L585-L605), [PostSessionFlashScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/PostSessionFlashScreen.kt#L188-L208), [ExerciseLibraryScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/ExerciseLibraryScreen.kt#L238-L247), [CustomNumpad.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/CustomNumpad.kt#L101-L115).
   - Inspicerede goldens: `ai-coach-studio-export-dark.png`, `ai-coach-studio-import-diff-light.png`, `post-session-report-dark.png`, `numpad-dark.png`, `shell-progress-2x-dark.png`, `exercise-library-dark.png`.
3. **Beskrivelse af det eksisterende problem:**
   Appens vindues- og inset-arkitektur har fire konkrete fejl ved `targetSdk = 35` (Android 15):
   - **Modstridende `enableEdgeToEdge` vs. `window.statusBarColor`:** `MainActivity.kt:63-66, 95-102` konfigurerer korrekt `enableEdgeToEdge` med `Color.TRANSPARENT` til både status- og navigationsbar. Umiddelbart efter overskriver `IronLogTheme` (`Theme.kt:532`) dette i en `SideEffect` med `window.statusBarColor = colorScheme.surface.toArgb()`. På API 35 er `window.statusBarColor` deprecieret og en **no-op** (statusbaren forbliver tvungent transparent), mens API 28–34 får en opak statusbar.
   - **Hvidt koldstarts-flash i Dark Mode:** `res/values/themes.xml:4` definerer `Theme.IronLog` som `android:Theme.Material.Light.NoActionBar` (hvid `windowBackground`), og der findes **ingen `res/values-night/themes.xml`** og intet `androidx.core:core-splashscreen`. Desuden initialiseres `mode` i `MainActivity.kt:83` til `ThemeMode.SYSTEM`, mens DataStore læser asynkront — så en bruger med OS i Light Mode og IronLog sat til `Dark` oplever et ekstra Light→Dark tema-blink på første Compose-frame.
   - **Hul under sticky footer i `AiExportScreen`:** `AiStudioBottomBarSurface` (`AiExportScreen.kt:587-600`) placerer `.padding(bottom = appBarPadding)` **uden på** `Surface(...)` i stedet for *inde i* `Surface`. Fordi `Screen.AiExport` skjuler bundnavigationen, sætter `IronLogScaffold.kt:580` `LocalBottomBarPadding.current = navigationBarInset` (`24dp` ved gesture-nav / `48dp` ved 3-knaps-nav). På fysisk enhed svæver `AiStudioBottomBarSurface` derfor `24–48dp` over skærmbunden, mens scrollende kort i `LazyColumn` titter frem *under* bundbaren bag systemets transparente gesture-handle!
   - **Dobbelt bund-inset på `PostSessionFlashScreen` og `ExerciseLibraryScreen` + afskåret `CustomNumpad`:**
     - Når `onLog == true` og `showBottomBar == false`, afskærer `IronLogScaffold.kt:410-413, 426-428` hele `TrainingProgramNavHost` over systemets navigationsbar via `.padding(bottom = navInsetFloor)` *uden* at consume `WindowInsets.navigationBars`, når `innerPadding.bottom == 0.dp`. Derefter kalder `PostSessionFlashScreen.kt:195` `.navigationBarsPadding()` **endnu en gang** (dobbelt bund-afstand på op til `96dp` på 3-knaps-navigation!), og `CustomNumpad` (`WorkoutCalendarScreen.kt:725-732`) efterlader en mørk `background`-stribe under tastaturets `surfaceContainerHigh`-flade bag gesture-baren.
     - På `ExerciseLibraryScreen.kt:244-245` lægges `.windowInsetsPadding(WindowInsets.navigationBars)` oven i `LocalBottomBarPadding.current`, som *allerede* inkluderer både `BottomNavBar` og systemets navigationsbar.
4. **Hvorfor det er et problem:**
   Visuelle huller under sticky footers, afskårne overflader over den transparente gesture-bar og blændende hvide opstarts-glimt i et mørkt træningscenter bryder oplevelsen af en native, poleret Android 15-app og koster unødig vertikal skærmplads.
5. **Den anbefalede forbedring:**
   Fjern `window.statusBarColor` fra `Theme.kt`, tilføj `values-night/themes.xml` + AndroidX `SplashScreen` (som holder splash-skærmen de ~15–30 ms indtil DataStore har leveret `ThemeMode`), og ensret bund-insets så sticky overflader (`CustomNumpad`, `PostSessionFlashScreen`, `AiStudioBottomBarSurface`) tegner deres baggrund helt til skærmens fysiske underkant med `.navigationBarsPadding()` *indvendigt*.
6. **Konkret løsningsforslag:**
   - Slet `SideEffect`-blokken med `window.statusBarColor` i `Theme.kt:529-536` (`MainActivity.kt:95-102` håndterer allerede både `statusBarStyle` og `navigationBarStyle` reaktivt på `dark`).
   - Opret `app/src/main/res/values-night/themes.xml` med `parent="android:Theme.Material.NoActionBar"` og `android:windowBackground="@color/dark_background"` (`#121418`), samt integrér `installSplashScreen().setKeepOnScreenCondition { themeMode == null }` i `MainActivity.onCreate` (`initial = null` på `themeModeFlow`).
   - I `AiExportScreen.kt:586-605`: Fjern `.padding(bottom = appBarPadding)` fra ydre `Surface`, og brug altid `.navigationBarsPadding()` på den indre `Box` inde i `Surface` (præcis som `EditExerciseScreen.kt:325-336` og `ExerciseLibraryScreen.kt:320-330`).
   - I `IronLogScaffold.kt:407-429`: Lad aldrig `TrainingProgramNavHost` blive klippet med en rå `.padding(bottom = navInsetFloor)` over systemets navigationsbar; lad i stedet `CustomNumpad` tilføje `.navigationBarsPadding()` *inde* i sin egen `Surface` (`CustomNumpad.kt:110-114`), så både `CustomNumpad` og `PostSessionFlashScreen` flugter helt til skærmens bund uden dobbelt inset.
   - I `ExerciseLibraryScreen.kt:245`: Fjern det redundante `.windowInsetsPadding(WindowInsets.navigationBars)`.
7. **Forventet effekt på brugeroplevelsen:**
   100 % flimmerfri mørk koldstart, ægte kant-til-kant bundflader bag Androids gesture-handle uden gennemsigtige huller og korrekt vertikal pladsudnyttelse på alle Android 9–15 enheder.
8. **Prioritet:** `P1 – Høj`
9. **Eventuelle tekniske overvejelser:**
   Ved fjernelse af `navInsetFloor` på `onLog` skal `WorkoutSessionScreen`'s `LazyColumn` `contentPadding` og `NoWorkoutContent` læse `WindowInsets.navigationBars` (eller `LocalBottomBarPadding`), når både bundnav, hvilebar, finishbar og numpad er skjulte, så nederste `"Add exercise"`-knap aldrig hviler under gesture-baren.

---

### R3-03 — Manglende Android 14/15 Predictive Back (`enableOnBackInvokedCallback`) samt huller i `BackHandler`-prioriteter ved Redigering, Sæt-sletning, Multivalg og AI-Import

1. **ID på observationen:** `R3-03` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kildekode: [AndroidManifest.xml](file:///e:/Ironlog/app/src/main/AndroidManifest.xml#L14-L37), [WorkoutCalendarScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarScreen.kt#L68-L78), [WorkoutCalendarScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarScreen.kt#L284-L297), [ExerciseGridCard.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/ExerciseGridCard.kt#L141), [ExerciseGridCard.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/ExerciseGridCard.kt#L518-L530), [ExerciseLibraryScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/ExerciseLibraryScreen.kt#L251-L258), [AiExportScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportScreen.kt#L329-L332).
   - Inspicerede goldens: `log-editing-topbar-menu-light.png`, `exercise-library-dark.png`, `ai-coach-studio-import-diff-light.png`.
3. **Beskrivelse af det eksisterende problem:**
   - **Predictive Back er slået fra:** Ved `targetSdk = 35` er standardværdien for `android:enableOnBackInvokedCallback` på Android 13–15 stadig `false`, og attributten mangler i `AndroidManifest.xml`. Brugeren får derfor hverken Androids predictive back-to-home-forhåndsvisning (så man kan se, hvornår et kantswipe lukker hele appen!), skærm-til-skærm overgangspreview i `navigation-compose:2.8.4` eller M3 `ModalBottomSheet`s elastiske kantswipe-nedskalering.
   - **System Back lukker hele appen under `"Edit sets"` på dagens afsluttede pas:** Når brugeren låser et afsluttet træningspas op via `"Edit sets"` (`isEditingCompletedSession = true`, vist med blå `"Done"`-knap og `"Editing"`-undertitel i `log-editing-topbar-menu-light.png`), kender `workoutBackAction` (`WorkoutCalendarScreen.kt:69-78`) kun `COMMIT_NUMPAD`, `CLOSE_CARD` og `GO_TO_TODAY`. Når kortene er klappet sammen på dagens dato (`settledIsToday == true`), returnerer `workoutBackAction` `null` — så et System Back-swipe **lukker hele appen til Androids startskærm** i stedet for at afslutte redigeringstilstanden (`setEditCompletedSession(false)` og genberegne progression/PRs!). Er brugeren på en tidligere dato (`!settledIsToday`), swiper System Back pageren væk til i dag i stedet for først at afslutte redigering på den valgte dag.
   - **System Back ignorerer `"Remove sets"` (`isDeleteMode`) på `ExerciseGridCard`:** Når brugeren vælger `⋮ -> Remove sets` (`ExerciseGridCard.kt:529`, hvor alle sæt-flueben skifter til røde minus-ikoner), findes der ingen `BackHandler(enabled = isDeleteMode) { isDeleteMode = false }`. Et tilbage-swipe lukker i stedet hele øvelseskortet brat i `WorkoutCalendarScreen`.
   - **System Back ignorerer `selectionMode` i `ExerciseLibraryScreen`:** I `ExerciseLibraryScreen.kt:251-258` afslutter topbarens venstrepil `selectionMode` (`viewModel.toggleSelectionMode(false)`), når `!isBatchAddMode`, men der findes **ingen `BackHandler`** i skærmen. Et System Back-swipe forlader derfor øvelsesfanen med `selectionMode` efterladt aktiv i ViewModel'en; og i `isBatchAddMode` (`isSelectionMode = true` fra Builder/Today) kasserer et uforvarende kantswipe fx 6 udvalgte øvelser øjeblikkeligt uden bekræftelse.
   - **Ubeskyttet Back på analyseret AI-patch i `AiExportScreen`:** På fanen `Import` med et færdiganalyseret patch (`ai-coach-studio-import-diff-light.png`) popper System Back hele `AiExportScreen` og smider den indsatte tekst og de udvalgte ændringer væk uden først at spørge eller skifte tilbage.
4. **Hvorfor det er et problem:**
   På moderne Android navigerer >85 % af brugerne med kantswipe (Gesture Navigation). Når kantswipe bryder det forventede tilstandshierarki (lukker appen midt i en låst redigeringstilstand eller kasserer multivalg, hvor topbarens tilbagepil gør noget andet end System Back), opleves navigationen uforudsigelig og straffende — især uden Predictive Back-forhåndsvisning af, hvornår swipet forlader appen.
5. **Den anbefalede forbedring:**
   Aktivér `android:enableOnBackInvokedCallback="true"` på `<application>` i `AndroidManifest.xml`, og gør tilstandsstakken komplet så System Back altid afvikler inderste midlertidige tilstand før ydre navigation.
6. **Konkret løsningsforslag:**
   - Tilføj `android:enableOnBackInvokedCallback="true"` på `<application>` i `AndroidManifest.xml:17`.
   - Indsæt i `ExerciseGridCard.kt` (når `isExpanded && isDeleteMode`): `BackHandler(enabled = isDeleteMode) { isDeleteMode = false }` (Compose giver inderste/sidst komponerede `BackHandler` højeste prioritet over `WorkoutCalendarScreen`s ydre `BackHandler`).
   - Udvid `WorkoutBackAction` i `WorkoutCalendarScreen.kt:67-78` med `EXIT_EDIT_SESSION`:
     `numpadOpen -> COMMIT_NUMPAD` → `cardExpanded -> CLOSE_CARD` → `isEditingCompletedSession -> EXIT_EDIT_SESSION` (`viewModel.setEditCompletedSession(false)`) → `!settledIsToday -> GO_TO_TODAY` → `null` (system predictive back-to-home).
   - Tilføj i `ExerciseLibraryScreen.kt`:
     - Når `!isBatchAddMode && selectionMode`: `BackHandler { viewModel.toggleSelectionMode(false) }`.
     - Når `isBatchAddMode && selectedIds.isNotEmpty()`: vis `IronLogConfirmDialog("Discard selected exercises?", ...)` ved Back (både topbar-tilbage og `BackHandler`).
   - Tilføj i `AiExportScreenContent` (`AiExportScreen.kt:333`): `BackHandler(enabled = selectedStudioTab == 1 && uiState.parsedPatch != null)` som viser en let `"Discard analyzed AI changes?"`-dialog (ligesom `EditExerciseScreen.kt:202`).
7. **Forventet effekt på brugeroplevelsen:**
   Fuldt native Android 15 Predictive Back med visuel advarsel før exit til Home, og 100 % konsistens mellem topbarens tilbage-/luk-knapper og System Back-gestus i samtlige redigerings- og multivalgstilstande.
8. **Prioritet:** `P1 – Høj`
9. **Eventuelle tekniske overvejelser:**
   Alle eksisterende tilbage-aflytninger i IronLog bruger allerede AndroidX Compose `BackHandler` (0 legacy `Activity.onBackPressed()` eller `KeyEvent.KEYCODE_BACK`), og Material 3 `ModalBottomSheet` (Compose BOM `2026.01.00`) samt `navigation-compose:2.8.4` understøtter Predictive Back out-of-the-box, så aktivering af `enableOnBackInvokedCallback="true"` kræver ingen arkitekturomskrivning.

---

### R3-04 — Android 13+ `POST_NOTIFICATIONS`-oplevelse: Uvarslet OS-prompt midt i første sæt og permanent blindgyde ved afvisning

1. **ID på observationen:** `R3-04` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kildekode: [IronLogScaffold.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L230-L248), [ScaffoldTimerViewModel.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/ScaffoldTimerViewModel.kt#L30-L36), [SettingsScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/settings/SettingsScreen.kt#L122-L167).
   - Inspicerede goldens: `settings-dark.png`, `settings-light.png`, `shell-rest-bar-running-dark.png`.
3. **Beskrivelse af det eksisterende problem:**
   I `IronLogScaffold.kt:230-248` venter en `LaunchedEffect` på `timerManager.timerState.first { it.isRunning }`, sætter straks `scaffoldTimerViewModel.setAskedNotificationPermission(true)` permanent i DataStore, og affyrer `notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)` med en **helt tom callback `{ }`**:
   - Der vises ingen forudgående kontekstforklaring (rationale), selv hvis `ActivityCompat.shouldShowRequestPermissionRationale(...)` er `true`.
   - OS-dialogen dukker brat op i samme sekund løfteren har trykket flueben på sit allerførste sæt i appen (ofte forpustet og på vej til at lægge telefonen).
   - Hvis brugeren trykker `"Don't allow"` eller affejer dialogen ved et uheld, ignoreres svaret i `{ }`, `askedNotificationPermission` er låst til `true`, og **hverken `SettingsScreen` (`REST TIMER`-kortet i `settings-dark.png`) eller `RestTimerBar` viser nogensinde, at notifikationer er blokeret af systemet**.
4. **Hvorfor det er et problem:**
   På Android 13–15 betyder manglende `POST_NOTIFICATIONS`, at brugeren slet ikke ser hviletimerens nedtælling på låseskærmen eller `"Rest over"`-notifikationen med næste sæts mål, når skærmen slukkes. Brugeren kan åbne `Settings -> REST TIMER`, se aktive switches for hviletimeren og tro, at alt virker, uden nogen synlig vej til at genaktivere tilladelsen i Androids systemindstillinger.
5. **Den anbefalede forbedring:**
   Håndtér afvisning eksplicit, respekter `shouldShowRequestPermissionRationale`, og tilføj en live-opdateret tilladelsesstatusrække med direkte deep-link til Androids `ACTION_APP_NOTIFICATION_SETTINGS` direkte i `Settings -> REST TIMER` (samt en diskret 1-gangs engangs-chip over `RestTimerBar`, hvis tilladelsen blev afvist).
6. **Konkret løsningsforslag:**
   - Læs den faktiske OS-status ved `ON_RESUME` (`LifecycleResumeEffect`) via `ContextCompat.checkSelfPermission(context, POST_NOTIFICATIONS) == PERMISSION_GRANTED` kombineret med `NotificationManagerCompat.from(context).areNotificationsEnabled()`.
   - I `SettingsScreen.kt` øverst i `REST TIMER`-kortet: Når notifikationer er blokeret på Android 13+ (eller globalt slået fra for appen), vis en tydelig advarselsrække med `SignalRole.WARNING`-ikon:
     - Titel: `"Lock-screen timer notifications off"`
     - Undertitel: `"Countdown and next-set alerts won't show while your phone is locked"`
     - Handling (`IronLogSecondaryButton` / klik på rækken): `"Turn on"` → hvis `shouldShowRequestPermissionRationale` er sand (brugeren har kun afvist én gang), kald `RequestPermission()` direkte; hvis permanent afvist, åbn `Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)`.
   - Ved første hviletimer-start i `IronLogScaffold`: Vis ved `shouldShowRequestPermissionRationale == true` et kort in-app rationale før systemprompten, og gem først `askedNotificationPermission = true` i `RequestPermission`-callbacken sammen med svaret.
7. **Forventet effekt på brugeroplevelsen:**
   Højere opt-in-rate ved første træningspas og nul forvirring, hvis tilladelsen blev afvist: ét tryk i `Settings -> REST TIMER` fører brugeren direkte til Androids notifikations-switch for IronLog.
8. **Prioritet:** `P1 – Høj`
9. **Eventuelle tekniske overvejelser:**
   Husk også at tjekke `NotificationChannel.importance == IMPORTANCE_NONE` for `CHANNEL_ID` og `DONE_CHANNEL_ID` i `SettingsScreen`, så en bruger, der har slukket én af kanalerne i OS-indstillingerne, kan sendes direkte til `Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS`.

---

### R3-05 — Soft Keyboard (IME) vs. `CustomNumpad`: Dobbelt numerisk input-paradigme, rå `\n`-linjeskift i Programtitel, hængende IME over chips og manglende fokus-/redigeringsaffordance på Numpad

1. **ID på observationen:** `R3-05` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kildekode: [ProgramBuilderHeader.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderHeader.kt#L177-L203), [ProgramBuilderScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt#L707-L730), [ProgramBuilderNumpad.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderNumpad.kt#L206-L207), [ProgramBuilderNumpad.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderNumpad.kt#L250-L252), [ProgramBuilderExerciseCard.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderExerciseCard.kt#L170), [CustomNumpad.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/CustomNumpad.kt#L213-L238), [CustomNumpad.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/CustomNumpad.kt#L349-L355), [EditExerciseScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt#L404-L509), [PostWorkoutSurveySheet.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/PostWorkoutSurveySheet.kt#L276-L300), [LogBodyweightSheet.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/LogBodyweightSheet.kt#L321-L348), [LogBodyweightSheet.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/LogBodyweightSheet.kt#L524-L540).
   - Inspicerede goldens: `numpad-dark.png`, `program-builder-dark.png`, `create-exercise-light.png`, `edit-exercise-dark.png`.
3. **Beskrivelse af det eksisterende problem:**
   - **Enter indsætter rå `\n`-linjeskift i Programtitel + hængende IME bag bottom sheet:** `ProgramNameField` (`ProgramBuilderHeader.kt:177-190`) bruger en rå `BasicTextField` uden `singleLine = true`, uden `KeyboardCapitalization.Words`, uden `ImeAction.Done` og uden `KeyboardActions`. Tryk på Enter på Android-tastaturet indsætter et linjeskift midt i programnavnet i stedet for at afslutte redigeringen! Hvis brugeren derefter trykker på et `ExerciseSlotCard` (`ProgramBuilderExerciseCard.kt:170`, `onClick = { showEditSheet = true }`), kaldes `focusManager.clearFocus()` *ikke*, så systemtastaturet bliver hængende åbent bag `ExerciseSlotEditSheet`.
   - **Hængende Soft Keyboard og manglende `ImeAction.Done` i formularer og vægt-ark:**
     - I `EditExerciseScreen.kt:404-411` (`Name *`) og `450-456` (`Starting weight`) mangler `imeAction = ImeAction.Done` og `KeyboardActions(onDone = { focusManager.clearFocus() })`. Når brugeren har tastet øvelsens navn og trykker på `Equipment`-chips (linje 421–427) eller `Primary muscles *`-chips (linje 495–501), ryddes fokus ikke — så soft keyboardet bliver stående og dækker halvdelen af skærmen, mens brugeren forsøger at vælge muskelgrupper.
     - Samme fejl rammer de to kropsvægt-felter i `PostWorkoutSurveySheet.kt:276-300` og `LogBodyweightSheet.kt:524-540`: begge bruger systemets `KeyboardType.Decimal` uden `ImeAction.Done`, og tryk på `±0.1 / ±1.0`-stepperne lige under tekstfeltet (`LogBodyweightSheet.kt:321-329`) lukker ikke det åbne soft keyboard.
   - **Manglende visuel select-all / cursor, manglende Cancel og manglende hold-to-backspace på `CustomNumpad`:**
     - Når `CustomNumpad` åbner på en celle med `102.5` (`numpad-dark.png`), er `isFirstKeystroke = true` (første ciffer *erstatter* hele `102.5`, mens `⌫` kun sletter `.5`). Men `NumpadEchoValueText` (`CustomNumpad.kt:224-237`) viser `102.5` som helt statisk tekst uden markering/highlight ved `isFirstKeystroke == true` og uden cursor/caret efter første tast.
     - `Backspace`-tasten (`CustomNumpad.kt:349-355`) bruger almindeligt enkeltklik i stedet for `RepeatablePressBox`, så man ikke kan holde `⌫` nede for hurtigt at rydde `102.5`.
     - I `ProgramBuilderScreen.kt:707-728` sendes `onCancel` slet ikke med til `NumpadConfig` (modsat `Today`), så brugeren har **nul mulighed for at annullere** en påbegyndt indtastning i Program Builderens numpad.
     - I `ProgramBuilderNumpad.kt:206-207` nulstiller `+step`/`-step` ikke `isFirstKeystroke`, og linje 250 tillader `RPE 0.0` (`coerceIn(0f, 10f)`), hvor træningsloggen (`WorkoutSessionInput.kt:18, 303`) kræver `1.0..10.0`.
4. **Hvorfor det er et problem:**
   Tastatur- og fokusfriktion er den hurtigste kilde til irritation på mobil: et soft keyboard der nægter at lukke når man trykker på chips/steppere, en Enter-tast der laver linjeskift i en overskrift, og et numpad hvor man ikke visuelt kan se om næste tast overskriver eller tilføjer et ciffer (og ikke kan trykke `Cancel` i Builder), fører direkte til tastefejl.
5. **Den anbefalede forbedring:**
   Standardisér `ImeAction` + automatisk `clearFocus()`/IME-lukning ved skift til ikke-tekst-kontroller, vis tydelig "markeret værdi"-chip vs. caret i `CustomNumpad`, tilføj hold-to-repeat på `⌫`, og gør `CustomNumpad`-adfærden 100 % ens mellem `Today` og `ProgramBuilder`.
6. **Konkret løsningsforslag:**
   - I `ProgramNameField` (`ProgramBuilderHeader.kt:177`): Sæt `singleLine = true`, strip `\n`/`\r` i `onValueChange`, tilføj `KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done)` og `KeyboardActions(onDone = { focusManager.clearFocus() })`. Kald desuden `focusManager.clearFocus()` + `keyboardController?.hide()` når `ExerciseSlotEditSheet`, `VolumeCockpit` eller `CustomNumpad` åbnes.
   - I `EditExerciseScreen`, `LogBodyweightSheet` og `PostWorkoutSurveySheet`: Tilføj `imeAction = ImeAction.Done` + `KeyboardActions(onDone = { focusManager.clearFocus() })` på alle enkeltlinjes-/decimalfelter, og kald `focusManager.clearFocus()` ved tryk på udstyrs-/muskel-chips og vægt-steppere.
   - I `CustomNumpad.kt`:
     - Tilføj `isValueSelected: Boolean = false` på `NumpadConfig` (koblet til `isFirstKeystroke && !echoValue.isNullOrEmpty()`). Når `isValueSelected == true`, tegnes en tydelig `primaryContainer`-markering omkring `echoValue` (som markeret tekst i Android); når `isValueSelected == false`, vises en diskret vertikal `2.dp` primærfarvet caret efter sidste ciffer.
     - Brug `RepeatablePressBox` på `BACKSPACE`-tasten (`initialDelayMs = 350L`, `repeatDelayMs = 70L`, eller ryd hele feltet ved long-press).
   - I `ProgramBuilderScreen.kt:708` + `ProgramBuilderNumpad.kt`: Tilføj `onCancel = actions.onNumpadCancel` (gendanner værdien fra før numpad-åbning via den allerede pushed undo-snapshot), sæt `isFirstKeystroke = false` ved `applyStep`, og ensret RPE-intervallet til `1.0f..10.0f`.
7. **Forventet effekt på brugeroplevelsen:**
   Øjeblikkelig, fejlfri indtastning i både formularer og numpad uden hængende tastaturer, uønskede linjeskift eller tvivl om, hvad næste ciffertast gør.
8. **Prioritet:** `P1 – Høj`
9. **Eventuelle tekniske overvejelser:**
   Ved overgang fra et fokuseret `TextField` til `CustomNumpad` bør `CustomNumpad` i en `LaunchedEffect(Unit)` altid kalde `LocalFocusManager.current.clearFocus(force = true)` og `LocalSoftwareKeyboardController.current?.hide()`, så begge tastaturer aldrig kan være synlige samtidig på tværs af vinduer.

---

### R3-06 — Tab af brugerdata og UI-tilstand ved Skærmrotation (`remember`) og Process Death (manglende `SavedStateHandle` & ufuldstændig Timer-gendannelse)

1. **ID på observationen:** `R3-06` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kildekode: [TrainingProgramListScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/TrainingProgramListScreen.kt#L420-L427), [ProgramBuilderDayTabs.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderDayTabs.kt#L552-L593), [VolumeCockpitScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/VolumeCockpitScreen.kt#L123-L124), [EditExerciseScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt#L591), [ExerciseGridCard.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/ExerciseGridCard.kt#L141), [AnalyticsViewModel.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsViewModel.kt#L174-L187), [WorkoutSessionViewModel.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionViewModel.kt#L156-L160), [TimerManager.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/domain/TimerManager.kt#L74-L101).
   - Inspicerede goldens: `volume-cockpit-dark.png`, `post-session-report-dark.png`, `progress-screen-dark.png`, `edit-exercise-dark.png`.
3. **Beskrivelse af det eksisterende problem:**
   - **Tab ved simpel skærmrotation / tema-skift (`remember` i stedet for `rememberSaveable`):**
     1. `VolumeCockpitScreen.kt:123-124`: Både `showTargetEditor` (der styrer `MuscleTargetEditorSheet`) og `editingSupplierKey` (der styrer `SupplierSetEditorSheet`) bruger rå `remember`. Hvis brugeren åbner `Baselines` inde fra Volume Cockpit, justerer 10 muskelgruppers mål/synlighed (som buffres indtil `"Save all"`) og roterer telefonen, forsvinder hele arket og alle 10 ændringer øjeblikkeligt!
     2. `RenameProgramDialog` (`TrainingProgramListScreen.kt:420`) og `RenameDayDialog` (`ProgramBuilderDayTabs.kt:552`) bruger `remember(currentName)` / `remember(name)` — indtastet tekst nulstilles ved rotation (og i `RenameDayDialog:590-593` er `"Save"`-knappen desuden ikke disabled ved tomt navn, og teksten forhåndsmarkeres ikke ved åbning).
     3. `BrandSelector` i `EditExerciseScreen.kt:591` (`sheetExpanded`) og `ExerciseGridCard.kt:141` (`isDeleteMode`) bruger ligeledes `remember` og nulstilles ved rotation.
   - **Tab ved Android Process Death (når brugeren skifter til Spotify/Kamera/Browser under træning og OS frigør RAM):**
     1. `AnalyticsViewModel.kt:174-183` injicerer **slet ikke `SavedStateHandle`**: valgt periode (`4W / 12W / 6M / 1Y / All`), `kg | ×BW`-toggle, åbent `LogBodyweightSheet` (inkl. valgt dato) og åbent `ExerciseDetailSheet` går tabt.
     2. `WorkoutSessionViewModel.kt:156-160` gemmer kun `ws_page_date` i `SavedStateHandle`: Hvis brugeren afslutter sit pas, står på `PostSessionFlashScreen` (`post-session-report-dark.png`), skifter til Kamera/Instagram for at tage et billede før tryk på `"Session metrics"` eller `"Advance week"`, og Android dræber processen i baggrunden, **forsvinder `PostSessionFlashScreen` for evigt** ved tilbagevenden til appen!
     3. `ProgramBuilderViewModel` persisterer ikke `showVolumeCockpit` eller `expandedDayId` i `SavedStateHandle`.
     4. `TimerManager.kt:77-94` genopretter ved process death hviletimerens deadline med `totalSeconds = remainingSeconds` (så fremdriftsbaren nulstilles til `0 %` uanset hvor langt man var i hvilen) og **genstarter ikke `WorkoutTimerService`** (som returnerer `START_NOT_STICKY`, `WorkoutTimerService.kt:288`), så låseskærms-notifikation, musik-dæmpning, bip og vibration helt udebliver, hvis skærmen låses igen!
4. **Hvorfor det er et problem:**
   I et træningscenter roterer telefonen let, når den lægges på gulvet/bænken, og Android 14/15 dræber aggressivt baggrundsprocesser, så snart kameraet eller tunge sociale/medie-apps åbnes mellem sæt. Tab af ugemte muskelmål, en forsvundet afslutningsrapport eller en tavs hviletimer underminerer tilliden til appen.
5. **Den anbefalede forbedring:**
   Udskift `remember` med `rememberSaveable` på alle brugeråbnede ark/dialoger/tekstfelter, injicér `SavedStateHandle` i `AnalyticsViewModel`, persister `finishedSessionWorkoutId` / `showVolumeCockpit` / `expandedDayId`, og gem `timerTotalSeconds` + genstart `WorkoutTimerService` ved aktiv gendannet deadline.
6. **Konkret løsningsforslag:**
   - Skift til `rememberSaveable` i `VolumeCockpitScreen.kt:123-124` (med en lille `listSaver` på `EditingSupplierKey`), `EditExerciseScreen.kt:591`, `ExerciseGridCard.kt:141`, samt `rememberSaveable(currentName, stateSaver = TextFieldValue.Saver)` i *både* `RenameProgramDialog` og `RenameDayDialog` (så `RenameDayDialog` også får auto-select og `enabled = fieldValue.text.isNotBlank()`).
   - Injicér `SavedStateHandle` i `AnalyticsViewModel` og gem `selected_period`, `is_relative_strength`, `open_exercise_detail_id` og `bodyweight_sheet_epoch_day`.
   - Gem `finished_report_date_epoch` i `WorkoutSessionViewModel.savedStateHandle` (ryddes først ved `dismissSessionSummary()`), så `PostSessionFlashScreen` kan genberegnes fra den gemte `PlannedWorkout` efter process death.
   - Gem både `timer_deadline_wall_ms` og `timer_total_seconds` i DataStore (`TimerManager.kt:104`), og lad `MainActivity`/`IronLogScaffold` sikre, at `WorkoutTimerService` genstartes, når `timerState.isRunning == true` ved proces-genopstart i forgrunden.
7. **Forventet effekt på brugeroplevelsen:**
   Sømløs Android-livscyklus: uanset skærmrotation, tema-skift eller kamera-/app-skift i baggrunden vender brugeren altid tilbage til nøjagtig samme skærm, ark, dialogtekst og aktive hviletimer med intakt alarm.
8. **Prioritet:** `P1 – Høj`
9. **Eventuelle tekniske overvejelser:**
   Genstart af `WorkoutTimerService` (`startForegroundService`) må på Android 12+ (`API 31+`) kun kaldes fra en synlig forgrunds-kontekst (fx en `LifecycleEffect(ON_START)` i `MainActivity` / `IronLogScaffold`, aldrig blindt fra `Application.onCreate` eller en baggrunds-singleton).

---

### R3-07 — Datasikkerhed ved Telefonskift & Backup: `allowBackup="false"` vs. `data_extraction_rules.xml`, skjult risiko for 100 % datatab, afskåret `LoadingArea("Working")` og `"restart recommended"`

1. **ID på observationen:** `R3-07` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kildekode: [AndroidManifest.xml](file:///e:/Ironlog/app/src/main/AndroidManifest.xml#L18-L20), [data_extraction_rules.xml](file:///e:/Ironlog/app/src/main/res/xml/data_extraction_rules.xml#L1-L16), [backup_rules.xml](file:///e:/Ironlog/app/src/main/res/xml/backup_rules.xml#L1-L9), [BackupScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/backup/BackupScreen.kt#L244-L256), [BackupScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/backup/BackupScreen.kt#L380-L383), [BackupViewModel.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/backup/BackupViewModel.kt#L283-L290).
   - Inspicerede goldens: `log-backup-working-dark.png`, `restore-dialog-dark.png`, `settings-dark.png`.
3. **Beskrivelse af det eksisterende problem:**
   - **Modstridende Manifest-konfiguration for Telefonskift (D2D) & tavs frakobling af Android Auto Backup:** `data_extraction_rules.xml:11-15` deklarerer eksplicit `<device-transfer><include domain="database" .../></device-transfer>`, men `AndroidManifest.xml:18` sætter `android:allowBackup="false"`. På Android 9–11 (`minSdk = 28..30`) blokerer `allowBackup="false"` **enhver** backup og enhedsoverførsel totalt, og på Android 12+ dokumenterer Google eksplicit `android:allowBackup="true"` sammen med `android:dataExtractionRules` for garanteret `<device-transfer>` på tværs af OEM'er (mens `<cloud-backup>` kan holdes ekskluderet). Samtidig oplyser `BackupScreen` intet sted brugeren om, at Androids automatiske Google-skybackup er slået fra: mister brugeren sin telefon uden manuelt at have eksporteret en fil til skyen, er **alle træningsdata permanent tabt** ved gendannelse af en ny Android-telefon.
   - **Usynlig arbejdsindikator (`LoadingArea("Working")`) under folden:** Som direkte synligt i **`log-backup-working-dark.png`** (hvor samtlige knapper er grå/låste under `isWorking == true`, og **kun 3 blå pixels** af toppen af spinneren kan anes helt nede på sidste pixelrække af skærmen!), placerer `BackupScreen.kt:380-382` `if (uiState.isWorking) { LoadingArea(..., label = "Working") }` allernederst i den scrollbare `Column` *efter* `BackupAutomationCard`. Når brugeren står øverst og trykker `"Back up now"` eller `"Restore from file"`, fryser hele UI'et uden nogen synlig fremdriftsindikator på skærmen!
   - **Manuel genstarts-opfordring efter Restore:** Efter endt import viser `BackupViewModel.kt:287` snackbaren `"Restore complete — restart recommended"`, fordi singleton-/ViewModel-caches (fx `WorkoutSessionViewModel.pageCache`, `PageSupportCaches`) kan ligge med gamle rækker i hukommelsen, hvis skærmene allerede ligger på backstacken.
4. **Hvorfor det er et problem:**
   For en 100 % lokal træningsapp uden brugerkonto er backup og telefonskift livsnerven for brugerens årelange træningshistorik. En usynlig loading-spinner ved store JSON-operationer får brugeren til at tro, at appen er frosset, og `"restart recommended"` overlader teknisk cache-oprydning til brugeren.
5. **Den anbefalede forbedring:**
   Ret Manifest/backup-regler så kabel-/Wi-Fi-telefonskift (`<device-transfer>`) fungerer pålideligt, kommuniker ærligt på `BackupScreen` at data kun gemmes lokalt (ikke i Android Cloud Backup), flyt arbejdsindikatoren op i topbaren/knappen så den altid ses, og udfør en ren in-app cache-invalidering eller ét-kliks Activity-genstart efter restore.
6. **Konkret løsningsforslag:**
   - I `AndroidManifest.xml:18`: Hvis sky-eksklusion ønskes bevaret på Android 12+, sæt `android:allowBackup="true"` med `<cloud-backup><exclude domain="root" .../><exclude domain="database" path="."/><exclude domain="file" path="."/><exclude domain="sharedpref" path="."/></cloud-backup>` i `data_extraction_rules.xml` (eller giv brugeren klar besked på `BackupScreen`: *"Local-only privacy: IronLog does not upload to Google Cloud Backup. Connect a synced folder below (e.g. Google Drive / Syncthing) to protect against phone loss."*).
   - I `BackupScreen.kt`: Fjern den afskårne `LoadingArea` nederst på linje 380–382. Vis i stedet en `LinearProgressIndicator(modifier = Modifier.fillMaxWidth())` direkte under `CompactIndustrialTopBar` (præcis som `ProgressScreen.kt:188` og `AiExportScreen.kt:359` allerede gør!), og vis inline `CircularProgressIndicator(20.dp)` + konteksttekst (`"Backing up…"` / `"Restoring…"`) på den aktive knap.
   - Efter vellykket `restore()` i `BackupRepository`: Eksponér en `SharedFlow<Unit> onDatabaseRestored` som nulstiller `PageSupportCaches`, eller giv snackbaren/dialogen efter restore en direkte handling (`Intent.makeRestartActivityTask(ComponentName(context, MainActivity::class.java))`), der genindlæser hele appen rent på <200 ms på `Today`-skærmen uden at bede brugeren genstarte manuelt.
7. **Forventet effekt på brugeroplevelsen:**
   Tydelig visuel respons under backup/restore, ingen efterladte stale data efter gendannelse, og fuld gennemsigtighed samt tryghed ved skift til ny Android-telefon.
8. **Prioritet:** `P1 – Høj`
9. **Eventuelle tekniske overvejelser:**
   Bemærk at på API 28–30 skelner `fullBackupContent` ikke mellem skybackup og kabeloverførsel (`allowBackup="true"` aktiverer begge medmindre `backup_rules.xml` ekskluderer dem); hvis API 28–30 også skal holdes ude af Google Cloud, kan `allowBackup` styres via en API 31+ resource-boolean (`@bool/allow_backup`: `false` i `values/`, `true` i `values-v31/`), hvilket giver **både** 0 skybackup på alle API-niveauer **og** 100 % fungerende `<device-transfer>` på Android 12–15!

---

### R3-08 — Usynlige `IndustrialStepperButton`-trykflader i Light Mode (`1.00:1` kontrast: `#FFFFFF` på `#FFFFFF`) samt manglende `CardDefaultBorder` på `ExerciseGridCard` i Light Mode

1. **ID på observationen:** `R3-08` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kildekode: [IndustrialStepper.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/IndustrialStepper.kt#L148-L175), [Theme.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt#L118-L124), [Theme.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt#L394-L395), [VolumeCockpitScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/VolumeCockpitScreen.kt#L751-L777), [ScaffoldBars.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/ScaffoldBars.kt#L576-L599), [ExerciseGridCard.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/ExerciseGridCard.kt#L279-L287).
   - Inspicerede goldens: `volume-cockpit-light.png` vs. `volume-cockpit-dark.png` & `volume-supplier-set-editor-light.png`; `workout-session-active-light.png` vs. `program-builder-light.png`.
3. **Beskrivelse af det eksisterende problem:**
   To markante Light Mode-kontrastfejl ses direkte i de renderede goldens:
   - **`1.00:1` usynlige stepper-knapper på hvide kort og menuer:** `industrialStepperContainerColor()` (`IndustrialStepper.kt:148`) returnerer `MaterialTheme.colorScheme.surfaceBright` uden nogen kant (`border`). I `LightColorScheme` (`Theme.kt:118, 121`) er **både `surfaceBright` og `surfaceContainer` defineret til nøjagtig `Color(0xFFFFFFFF)`**. Når `IndustrialStepperButton` bruges inde i `IndustrialStepperCard` (`volume-supplier-set-editor-light.png`), ligger der en grå `surfaceVariant` (`#E8ECF2`) imellem, så knappen ses. Men når `IndustrialStepperButton` bruges direkte på et `IndustrialSectionCard` — som `"Rest days"` i `VolumeCockpitScreen.kt:751, 770` — eller inde i `IronLogOverflowMenu` (`Custom` hviletids-stepper i `ScaffoldBars.kt:576, 591`), ligger `#FFFFFF` direkte oven på `#FFFFFF`! I **`volume-cockpit-light.png`** er de runde `48.dp` `−` og `+`-knapper **100 % usynlige** — kun selve plus-/minus-stregerne svæver frit i luften uden synlig knapflade (modsat `volume-cockpit-dark.png`, hvor `surfaceBright = #363C45` træder skarpt frem mod `surfaceContainer = #1C2026`).
   - **Manglende `CardDefaultBorder` på `ExerciseGridCard` i Light Mode:** I `Theme.kt:394-395` og på samtlige kort på `ProgramBuilder` (`program-builder-light.png`), `Progress`, `Settings`, `Backup`, `VolumeCockpit` og `PostSessionFlashScreen` har hvide kort (`#FFFFFF`, `0.dp` skygge) en `1.dp` `CardHairline`-kant (`#D8DDE6`) mod den lysegrå skærmbaggrund (`#F4F6F9`). Men `ExerciseGridCard.kt:279-287` — appens vigtigste kort på `Today`! — mangler `border = CardDefaultBorder`, hvilket ses tydeligt i **`workout-session-active-light.png`**, hvor kortene mangler den skarpe kantafgrænsning.
4. **Hvorfor det er et problem:**
   I skarpt dagslys eller loftsbelysning i et træningscenter mister løfteren den visuelle trykflade-affordance (`≥ 3:1` UI-komponentkontrast jf. WCAG 1.4.11) på stepper-knapperne i Light Mode, og appens primære træningskort afviger visuelt fra resten af designsystemet.
5. **Den anbefalede forbedring:**
   Giv `IndustrialStepperButton` en synlig tonal containerfarve/kant i Light Mode, der adskiller sig fra både `surfaceContainer` (`#FFFFFF`) og `surfaceVariant` (`#E8ECF2`), og tilføj `border = CardDefaultBorder` på `ExerciseGridCard`.
6. **Konkret løsningsforslag:**
   - I `IndustrialStepper.kt:148-154`: I Dark Mode beholdes `surfaceBright` (`#363C45`); i Light Mode bruges `surfaceContainerHigh` (`#E8ECF2`) kombineret med en `1.dp` kant i `ControlOutline` (`#6F7787`, som giver `> 3.5:1` grænsekontrast både på `#FFFFFF`-kort og på `#E8ECF2`-stepperkort!).
   - I `ExerciseGridCard.kt:280`: Tilføj `border = if (isDragging) BorderStroke(1.5.dp, SelectedOutline) else CardDefaultBorder` på kortets rod-`Surface`.
7. **Forventet effekt på brugeroplevelsen:**
   Tydelige, taktile `48.dp`-stepperknapper overalt i Light Mode og fuld visuel ensartethed mellem `Today`-træningskortene og resten af appens kortsystem.
8. **Prioritet:** `P1 – Høj`
9. **Eventuelle tekniske overvejelser:**
   Ændringen berører Light Mode-goldens for `VolumeCockpit`, `Stepper`-komponenttests og `WorkoutSession`, som skal re-recordes efter visuel kontrol.

---

### R3-09 — Android Sharesheet (`ACTION_SEND`) & Ekstern AI-integration: Vildledende `"Export CSV"` på Post-Session-rapporten, manglende `ClipData`-preview og låst ChatGPT/Gemini-menu uden System Sharesheet

1. **ID på observationen:** `R3-09` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kildekode: [PostSessionFlashScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/PostSessionFlashScreen.kt#L487-L508), [WorkoutSessionWorkout.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionWorkout.kt#L387-L414), [AiExportViewModel.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportViewModel.kt#L443-L474), [AiExportScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportScreen.kt#L644-L672), [AiExportSections.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportSections.kt#L379-L399), [AndroidManifest.xml](file:///e:/Ironlog/app/src/main/AndroidManifest.xml#L9-L12).
   - Inspicerede goldens: `post-session-report-dark.png`, `ai-coach-studio-export-dark.png`, `ai-coach-studio-privacy-gate-dark.png`.
3. **Beskrivelse af det eksisterende problem:**
   Appens tre delingsveje ud i Android-økosystemet lider af tydelige platformbrister:
   - **`"Export CSV"` på `PostSessionFlashScreen` deler slet ikke en CSV-fil:** Knappen nederst på `post-session-report-dark.png` hedder `"Export CSV"` med et `Share2`-ikon (`PostSessionFlashScreen.kt:496-507`), men `exportSessionData` (`WorkoutSessionWorkout.kt:400-407`) sender **rå tekst (`type = "text/plain"`, `EXTRA_TEXT`)** uden `FileProvider`-fil! Dermed tilbyder Android Sharesheet ikke regnearks-/fil-apps som CSV-modtagere, og vælger brugeren en beskedapp for at dele sit pas med en træningsmakker, indsættes en rå kommasepareret databasetekst (`Date,Exercise,Set,Weight...`).
   - **Manglende `ClipData` og generisk filnavn i `AiExportViewModel.onShareCsvClicked`:** Her eksporteres faktisk en `FileProvider`-fil (`type = "text/csv"`, `EXTRA_STREAM`, `AiExportViewModel.kt:449-462`), men `shareIntent.clipData` sættes ikke, og `EXTRA_TITLE`/`EXTRA_SUBJECT` mangler. På Android 10–15 kræver `Intent.createChooser` `clipData = ClipData.newRawUri(..., uri)` for at give systemets Sharesheet læseadgang til fil-previewet i toppen af arket. Desuden hedder filen altid `ironlog_export_latest.csv` uden datointerval.
   - **Låst `"Open in…"`-menu i `AI Coach Studio` uden System Sharesheet og tom `ACTION_MAIN`-launch:** Menuen i `AiExportScreen.kt:644-671` tilbyder kun `ChatGPT` (`com.openai.chatgpt`), `Gemini` (`com.google.android.apps.bard`) og `Export CSV`. Brugeren kan **ikke** åbne Androids native Sharesheet for prompten (så brugere af **Claude, Perplexity, DeepSeek, Copilot, Notion, Quick Share til laptop eller Telegram/Email** tvinges gennem manuel Copy/Paste). Og selv for ChatGPT og Gemini kalder `openExternalApp` (`AiExportSections.kt:389-399`) blot `getLaunchIntentForPackage` (`ACTION_MAIN`), så brugeren lander på en tom startskærm og selv skal indsætte fra udklipsholderen — hvor `EXTRA_IS_SENSITIVE = true` (linje 383) desuden får Android 13+'s system-clipboard-overlay til at vise `•••••••` (som et kodeord) *samtidig* med appens egen `"Prompt copied"`-snackbar.
4. **Hvorfor det er et problem:**
   AI-landskabet på Android udvikler sig hurtigt, og Androids System Sharesheet (`ACTION_SEND`) understøtter direkte forudfyldning af prompt-tekst i både ChatGPT, Gemini, Claude og Perplexity *uden* manuelt udklipsholder-trin, samt Direct Share og Quick Share til desktop. At mangle Sharesheet for prompten — og at have to uforenelige `"Export CSV"`-implementeringer — skaber unødig friktion.
5. **Den anbefalede forbedring:**
   Brug én fælles, korrekt `FileProvider` CSV-eksport med `ClipData` og datostemplet filnavn begge steder, tilføj `"Share prompt…"` (`ACTION_SEND` `text/plain`) i `AI Coach Studio` (og send `ACTION_SEND` med `EXTRA_TEXT` målrettet til ChatGPT/Gemini med fallback til `ACTION_MAIN`), og lad IronLog modtage delte AI-svar direkte tilbage via Sharesheet.
6. **Konkret løsningsforslag:**
   - **Fælles CSV-delingshelper:** Skriv CSV til `cacheDir/exports/ironlog-workouts-<from>-to-<to>.csv` (eller `ironlog-session-<yyyy-MM-dd>.csv` på `PostSessionFlashScreen`), opret `uri` via `FileProvider`, og byg `Intent(Intent.ACTION_SEND)` med `type = "text/csv"`, `putExtra(Intent.EXTRA_STREAM, uri)`, `putExtra(Intent.EXTRA_TITLE, fileName)`, `clipData = ClipData.newRawUri(fileName, uri)` og `addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)`.
   - **Forbedret `"Share / Open in…"` i `AI Coach Studio`:**
     - Tilføj `"Share prompt…"` øverst i `"Open in…"`-menuen (`Intent.createChooser(Intent(ACTION_SEND).setType("text/plain").putExtra(EXTRA_TEXT, prompt).putExtra(EXTRA_TITLE, "IronLog AI Coaching Prompt"), "Share AI prompt")`).
     - Ved tryk på `"ChatGPT"` eller `"Gemini"`: Forsøg først `Intent(Intent.ACTION_SEND).setType("text/plain").setPackage(packageName).putExtra(Intent.EXTRA_TEXT, prompt)` (kopiér fortsat til clipboard som sikkerhedsnet) og fald tilbage til `getLaunchIntentForPackage` → web-URL, hvis pakken ikke håndterer `ACTION_SEND`.
     - Undlad `IronLogSnackbar("Prompt copied")` på Android 13+ (`SDK_INT >= 33`), når brugeren kun trykker `"Copy prompt"`, eller fjern `EXTRA_IS_SENSITIVE` (træningsvægte er ikke adgangskoder, og brugeren har netop accepteret eksport-dialogen), så Android 13+'s indbyggede clipboard-editor giver rent, naturligt feedback uden dobbelt notifikation.
   - **Tovejs Sharesheet til `AI Coach Studio -> Import`:** Registrér et `<intent-filter>` på `MainActivity` (med `singleTop`) for `ACTION_SEND` + `mimeType="text/plain"`, der kun aktiverer import-flowet når den delte tekst indeholder `"\"actions\""` (eller tilbyder `"Open in AI Coach Import"`), så brugeren inde i ChatGPT/Claude/Gemini kan trykke **Share → IronLog** og lande direkte i færdiganalyseret `Recommended Adjustments`-diff (`ai-coach-studio-import-diff-light.png`) med **nul copy-paste**!
7. **Forventet effekt på brugeroplevelsen:**
   Fra et kantet 4-trins copy-paste-flow låst til to apps til et gnidningsfrit, tovejs Android-native workflow, der virker med enhver AI-app, laptop (Quick Share) og regnearksapp.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   Når `startActivity(chooser)` kaldes fra Composable-laget (`LocalContext.current`, som er `Activity`), behøves `FLAG_ACTIVITY_NEW_TASK` ikke, så Sharesheet åbner i samme task med korrekt predictive back tilbage til IronLog.

---

### R3-10 — Geometrisk hjørne-kollision i `RestTimerBackgroundFill` (`16.dp` inde i `28.dp` pille) samt inkonsistent Standard-hviletidsmenu i `Settings`

1. **ID på observationen:** `R3-10` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kildekode: [ScaffoldBars.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/ScaffoldBars.kt#L246-L263), [ScaffoldBars.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/ScaffoldBars.kt#L714-L746), [Theme.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt#L307-L313), [SettingsScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/settings/SettingsScreen.kt#L390-L443).
   - Inspicerede goldens: `shell-rest-bar-running-dark.png`, `shell-today-2x-dark.png`, `log-rest-timer-presets-dark.png`, `settings-dark.png`.
3. **Beskrivelse af det eksisterende problem:**
   - **Visuel kurve-kollision i `RestTimerBar`:** Ydre `RestTimerBar` klippes til `TimerBarShape = RoundedCornerShape(28.dp)` (`Theme.kt:307, 313`), men indeni tegner `RestTimerBackgroundFill` (`ScaffoldBars.kt:739-744`) `drawRoundRect(..., size = Size(fillWidth, size.height), cornerRadius = CornerRadius(16.dp.toPx()))`. Som det tydeligt ses i **`shell-rest-bar-running-dark.png`**, **`log-rest-timer-presets-dark.png`** og især **`shell-today-2x-dark.png`**, skaber den afrundede højre kant (`16.dp` radius) på den blå fremdriftsfyldning en skæv bue midt ind gennem `3:00 ▾` / `2:30 ▾`-knappen, og i venstre side ved `2.0×` skrift (`shell-today-2x-dark.png`, hvor barens højde vokser til 2 rækker) matcher `16.dp`-hjørnet heller ikke den ydre `28.dp`-pille.
   - **Inkonsistent `"Default rest"`-vælger i `SettingsScreen`:** I `RestTimerBar` (`ScaffoldBars.kt:506-613`, `log-rest-timer-presets-dark.png`) bruger tidsmenuen `IronLogOverflowMenu` og har et `"Custom"`-punkt (`15s`–`10:00` i `15s`-trin). I `SettingsScreen.kt:416-441` bruger `"Default rest"` derimod en rå M3 `DropdownMenu` (uden `IronLogOverflowMenu`s ramme/container-styling) og mangler helt `"Custom"`-muligheden (samme mangel findes på øvelseskortets `Rest time`-undermenu i `ExerciseGridCard.kt:556-592` og `ProgramBuilderExerciseCard.kt:610-638`).
4. **Hvorfor det er et problem:**
   Fremdriftsindikatorens buede højre kant ser ud som en utilsigtet baggrundsknap bag `3:00 ▾` i stedet for en skarp tids-vandstand, og en løfter, der foretrækker fx `1:45` eller `3:30` som fast standardhvile, kan kun vælge det midlertidigt på en kørende timer — aldrig som standard i Settings eller pr. øvelse.
5. **Den anbefalede forbedring:**
   Tegn `RestTimerBackgroundFill` som en flad vertikal fremdriftskant (`drawRect` med `Size(fillWidth, size.height)`), da forældre-`Box`en på linje 256 *allerede* har `.clip(TimerBarShape)`, og udtræk hviletids-menuen (inkl. `Custom`-stepperen) til én delt komponent brugt i både `RestTimerBar`, `ExerciseGridCard`, `ProgramBuilder` og `SettingsScreen`.
6. **Konkret løsningsforslag:**
   - I `ScaffoldBars.kt:739-744`: Erstat `drawRoundRect(..., cornerRadius = CornerRadius(16.dp.toPx()))` med `drawRect(color = fillColor.copy(alpha = alpha), topLeft = Offset.Zero, size = Size(fillWidth, size.height))`. Fordi den omsluttende `Box` (`ScaffoldBars.kt:253-256`) har `.clip(TimerBarShape)`, følger venstre ende perfekt den `28.dp` ydre pille i enhver højde, mens højre fremdriftskant står knivskarpt og lodret fra top til bund!
   - Udtræk `IronLogRestDurationMenu(selectedSeconds, expanded, onDismiss, onSelect)` i `ui/components/RestTimePresets.kt` baseret på `IronLogOverflowMenu` + `RestTimePresets` + `Custom` (`±15s` + `"Set"`), og brug den alle 4 steder (`RestTimerBar`, `SettingsScreen`, `ExerciseGridCard` og `ExerciseSlotEditSheet`).
7. **Forventet effekt på brugeroplevelsen:**
   Ren, industriel fremdriftsgrafik i hvilebaren uden form-kollisioner ved hverken `1.0×` eller `2.0×` skrift, samt ensartet valgfri hviletid på tværs af hele appen.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   `DataStore` gemmer allerede `restTimerSeconds` og pr.-øvelse hviletid som rå `Int` (sekunder), så domæne- og datalaget understøtter allerede enhver `15s`-værdi uden skemaændring.

---

### R3-11 — Stum fejlhåndtering i `AI Coach Studio -> Import`: `"Paste & Analyze"` og deaktiveret `"Analyze"` fejler uden forklaring

1. **ID på observationen:** `R3-11` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kildekode: [AiExportSections.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportSections.kt#L412-L414), [AiExportSections.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportSections.kt#L483-L506).
   - Inspicerede goldens: `ai-coach-studio-import-empty-dark.png`, `ai-coach-studio-import-diff-light.png`.
3. **Beskrivelse af det eksisterende problem:**
   På `Import`-fanen i `AI Coach Studio` (`ai-coach-studio-import-empty-dark.png`) opstår to stumme blindgyder:
   - **Tom/ikke-tekst udklipsholder ved `"Paste & Analyze"`:** I `AiExportSections.kt:486-499` udføres `haptic.perform(TouchRole.COMMIT)` *ubetinget* som første linje. Hvis udklipsholderen er tom (eller indeholder et skærmbillede uden tekst), evaluerer `if (!clip.isNullOrBlank())` til `false` og gør **absolut ingenting** — ingen snackbar, ingen fejltekst og forkert bekræftelses-haptik (`COMMIT` i stedet for `REJECT`).
   - **Stumt deaktiveret `"Analyze"`-knap ved manglende `"actions"`-nøgle:** Linje 413 sætter `val canAnalyze = uiState.importedRawText.contains("\"actions\"")`. Hvis AI-chatten (ChatGPT/Gemini/Claude) har svaret med almindelig coaching-prosa eller punktopstilling uden JSON-blokken — og brugeren indsætter teksten manuelt i tekstfeltet — forbliver `"Analyze"` grå og låst uden nogen fejlbesked om *hvorfor* knappen ikke kan trykkes (og hvis brugeren bruger `"Paste & Analyze"` på samme tekst, kaldes `onParseClick()`, men efter sammenklapning/fejl forstår brugeren ikke forskellen mellem de to knapper).
4. **Hvorfor det er et problem:**
   LLM-modeller udelader jævnligt JSON-blokken eller ændrer formatering, hvis samtalen fortsætter over flere beskeder. En låst knap uden valideringsforklaring efter indsættelse af 2.000 tegn efterlader brugeren uden handlingsanvisning.
5. **Den anbefalede forbedring:**
   Giv eksplicit, venlig fejlfeedback ved tom udklipsholder (`TouchRole.REJECT` + snackbar) og vis en konkret inline-hjælpetekst under tekstfeltet, når `importedRawText.isNotBlank() && !contains("\"actions\"")`.
6. **Konkret løsningsforslag:**
   - I `onPasteAndAnalyze` (`AiExportSections.kt:486-499`): Tjek `clip.isNullOrBlank()` *før* haptik. Er den tom, kald `haptic.perform(TouchRole.REJECT)` og vis snackbar `"Clipboard is empty — copy the AI's reply first"`.
   - Under `IronLogTextField` (`AiExportSections.kt:450`): Skeln mellem to tilstande når `!canAnalyze`:
     - `uiState.importedRawText.isBlank()`: Vis den eksisterende rolige hjælpetekst `"Paste the AI's full reply — we automatically extract the program changes"`.
     - `uiState.importedRawText.isNotBlank()`: Vis en tydelig `SignalRole.WARNING`-besked med en 1-kliks `"Copy JSON reminder"`-knap: `"No IronLog JSON block (\"actions\") found in this reply. Ask your AI coach to output the recommended changes in the IronLog JSON format."` (knappen kopierer en kort opfølgningsprompt til udklipsholderen: *"Please output those program adjustments using the IronLog JSON patch format from my first message."*).
7. **Forventet effekt på brugeroplevelsen:**
   Selv når en ekstern AI glemmer JSON-formatet, guides brugeren på 2 sekunder videre med en færdig opfølgningsprompt i stedet for at sidde fast med en død `"Analyze"`-knap.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   Ingen ændringer i `AiPatchParser` nødvendige; kun præcis UI-tilstandsfeedback og clipboard-check i `AiImportSection`.

---

### R3-12 — Skjult og konfliktende `SwipeAdjustCell`-gestus på sæt-celler samt manglende mulighed for at genåbne `PostSessionFlashScreen` på afsluttede pas

1. **ID på observationen:** `R3-12` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kildekode: [WorkoutSetRowComponents.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSetRowComponents.kt#L623-L668), [WorkoutSessionViewModel.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionViewModel.kt#L635-L643), [IronLogScaffold.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L803-L909).
   - Inspicerede goldens: `workout-session-active-dark.png`, `post-session-report-dark.png`, `log-editing-topbar-menu-light.png`.
3. **Beskrivelse af det eksisterende problem:**
   - **Usynlig og akse-konfliktende celle-scrubbing:** `SwipeAdjustCell` (`WorkoutSetRowComponents.kt:626-640`) implementerer hurtig-justering via **`detectDragGesturesAfterLongPress` + vertikalt træk (`totalDrag += dragAmount.y`, 35dp pr. trin)**. Der er nul visuel opdagelighed, ingen visuel scrubber-pil/tooltip mens fingeren trækker (fingeren dækker ofte selve cellens tal under trækket!), og gestussen bruger *samme vertikale akse og samme long-press-trigger* som listens vertikale scroll og øvelseskortenes long-press-drag-reorder.
   - **`PostSessionFlashScreen` kan aldrig genåbnes efter `"Done"`:** Når et træningspas afsluttes, vises den rige `PostSessionFlashScreen` (`post-session-report-dark.png`) med varighed, tonnage-sammenligning, RPE-adherence, PR-overblik, `Session metrics` (søvn/stress/RPE/kropsvægt) og CSV-eksport. Så snart brugeren trykker `"Done"` (eller Back), nulstiller `dismissSessionSummary()` (`WorkoutSessionViewModel.kt:635-643`) `isSessionFinished = false` og `sessionSummary = null`. På det færdige pas i kalenderen (`Today` / tidligere datoer) findes der **ingen knap eller `⋮`-menupunkt til at gense pas-rapporten eller efterregistrere `Session metrics`**!
4. **Hvorfor det er et problem:**
   Brugeren trykker ofte hurtigt `"Done"` i omklædningsrummet og vil senere hjemme se sin pas-rapport, efterudfylde søvn/stress/session-RPE eller dele sine PRs — men skærmen er utilgængelig for altid. Og på sæt-cellerne skjuler brugerens tommelfinger den skalerede værdi under vertikal long-press-scrubbing.
5. **Den anbefalede forbedring:**
   Tilføj en permanent `"Session summary"`-indgang (kort-chip / topbar-handling) på alle afsluttede træningsdage i kalenderen, og vis en flydende værdi-pille over tommelfingeren under `SwipeAdjustCell`-scrubbing.
6. **Konkret løsningsforslag:**
   - **Genåbning af pas-rapport:** På en afsluttet træningsdag (`workout.isCompleted == true`) i `WorkoutCalendarContent` / `WorkoutLogTopBar`:
     - Vis en kompakt `"View summary"`-chip i topbarens statuslinje (ved siden af dato/dagtype, hvor `"42 min · 9/14 sets"` står under aktivt pas) samt `"Session summary"` i topbarens `⋮`-menu.
     - Tryk kalder `viewModel.reopenSessionSummary(date)`, som beregner `AnalyticsCalculator.SessionSummary` for det gemte pas og åbner `PostSessionFlashScreen` (inkl. redigering af `Session metrics`).
   - **Visuel feedback på `SwipeAdjustCell`:** Når `isDragging == true` efter long-press på en KG/REPS/RPE-celle, vis en lille hævet `Popup`-pille `48.dp` *over* cellen med `▲ 105 kg ▼` (`+2.5 kg` delta fra startværdien), så tommelfingeren aldrig skygger for det tal, der justeres.
7. **Forventet effekt på brugeroplevelsen:**
   Afsluttede træningspas bevarer deres fulde analytiske rapport og mulighed for efterregistrering af restitution/RPE til enhver tid, og hurtig-scrubbing på celler bliver aflæselig under tommelfingeren.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   Når `PostSessionFlashScreen` genåbnes for et tidligere afsluttet pas, bør `PeriodizationCard` (`"Advance to Week X"`) kun tilbyde fremrykning, hvis passet er det seneste i aktiv uge (`isToday` håndterer allerede fortidsdage pænt på linje 448–468).

---

### R3-13 — Designsystem- og Platform-afvigelser: Afvigende `Snackbar` i `ProgramBuilder`, 5 rå `AlertDialog`s med token-drift og 0 `strings.xml` / Android 13+ Per-App Language-support

1. **ID på observationen:** `R3-13` · `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kildekode: [ProgramBuilderScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt#L436-L449), [ProgramBuilderDayTabs.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderDayTabs.kt#L562-L604), [TrainingProgramListScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/TrainingProgramListScreen.kt#L433-L488), [EditExerciseScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt#L530-L582), [VolumeCockpitPanels.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/VolumeCockpitPanels.kt#L92-L105), [strings.xml](file:///e:/Ironlog/app/src/main/res/values/strings.xml).
   - Inspicerede goldens: `restore-dialog-dark.png`, `post-session-finish-confirm-dark.png`, `program-builder-dark.png`, `program-builder-light.png`.
3. **Beskrivelse af det eksisterende problem:**
   - **Afvigende Snackbar i `ProgramBuilderScreen`:** Alle andre skærme bruger `IronLogSnackbarHost` (`SnackbarContainer` = mørk kontrastflade i lyst tema, hævet neutral flade med `SnackbarBorder` i mørkt tema). `ProgramBuilderScreen.kt:437-448` bygger sin egen rå `SnackbarHost` med `containerColor = MaterialTheme.colorScheme.primaryContainer` og `shape = MaterialTheme.shapes.large`. Endnu mere inkonsistent: når brugeren åbner `VolumeCockpitScreen` (som deler *samme* `snackbarHostState` med `ProgramBuilderScreen`, linje 183!), vises beskederne pludselig i `IronLogSnackbarHost` (`VolumeCockpitScreen.kt:156`)!
   - **5 rå `AlertDialog`s med token- og knap-drift:** Mens 23 dialoger bruger `IronLogConfirmDialog` (`DialogContainer` = `#FFFFFF` i lyst tema / `surfaceContainerHigh` i mørkt tema, samt `SecondaryActionHeight = 48.dp` med `PillShape` på knapperne, jf. `restore-dialog-dark.png` og `post-session-finish-confirm-dark.png`), bruger `RenameDayDialog` (`ProgramBuilderDayTabs.kt:568`) hardcoded `containerColor = MaterialTheme.colorScheme.surfaceContainerHigh` (som gør dialogen **grå `#E8ECF2` i stedet for hvid `#FFFFFF` i Light Mode**!), og `RenameProgramDialog`, `RenameDayDialog` og `TargetCalculationInfoDialog` bruger `56.dp` standardknaphøjde/`ActionShape` i stedet for dialogernes `48.dp` `PillShape`.
   - **0 Android String-ressourcer / Per-App Language:** `res/values/strings.xml` indeholder kun `<string name="app_name">IronLog</string>`. Samtlige ~1.000 UI-tekster og `contentDescription`s er hardcoded på engelsk direkte i Kotlin, og `android:localeConfig` (Android 13+ Per-App Language Preferences) mangler.
4. **Hvorfor det er et problem:**
   Visuel drift på centrale overflader (grå dialog i lyst tema, blå snackbar på én enkelt skærm) svækker helhedsindtrykket af designsystemet, og fraværet af string-ressourcer låser appen mod fremtidig lokalisering (fx dansk/tysk/spansk) og Android 13+'s indbyggede sprogvælger pr. app.
5. **Den anbefalede forbedring:**
   Udskift den rå `SnackbarHost` i `ProgramBuilderScreen` med `IronLogSnackbarHost`, byg en fleksibel `IronLogDialog`-basekomponent (med `content: @Composable () -> Unit`) til input- og infodialoger så alle 28 dialoger deler `DialogContainer`, `DialogShape` og `48.dp` `PillShape`-knapper, og deklarér `android:localeConfig` (i første omgang `<locale android:name="en"/>` med gradvis migrering af nøgleflader til `stringResource`).
6. **Konkret løsningsforslag:**
   - Erstat `SnackbarHost` i `ProgramBuilderScreen.kt:437-448` direkte med `IronLogSnackbarHost(hostState = snackbarHostState, modifier = Modifier.padding(bottom = LocalBottomBarPadding.current + 16.dp))`.
   - Tilføj en overload `IronLogCustomDialog(title, icon, confirmButton, dismissButton, content)` i `IronLogConfirmDialog.kt`, der tvinger `shape = DialogShape` og `containerColor = DialogContainer`, og migrér de 5 rå `AlertDialog`s til denne.
   - Tilføj `res/xml/locales_config.xml` (`<locale-config><locale android:name="en"/></locale-config>`) og `android:localeConfig="@xml/locales_config"` på `<application>`, så Android 13–15 registrerer appens understøttede sprog korrekt i System Settings.
7. **Forventet effekt på brugeroplevelsen:**
   100 % ensartet dialog- og snackbar-finish i både mørkt og lyst tema på tværs af alle 9 skærmområder.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   Udskiftning af `SnackbarHost` i `ProgramBuilderScreen` er en 3-linjers ændring uden påvirkning af forretningslogik.

---

### R3-14 — Adaptivt Layout-kollaps i Landskabsvisning (Rotation), Split-Screen og på Foldables: `CustomNumpad` (~336dp) dækker 85–95 % af skærmhøjden

1. **ID på observationen:** `R3-14` · `[SANDSYNLIG RISIKO]`
2. **Berørt skærmbillede eller funktion:**
   - Kildekode: [AndroidManifest.xml](file:///e:/Ironlog/app/src/main/AndroidManifest.xml#L26-L31), [CustomNumpad.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/CustomNumpad.kt#L63-L69), [WorkoutSessionScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionScreen.kt#L198-L206), [WorkoutSessionScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionScreen.kt#L271-L275), [IronLogScaffold.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L966-L1079), [MuscleTargetEditorSheet.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/MuscleTargetEditorSheet.kt#L251-L256).
   - Inspicerede goldens: `numpad-dark.png`, `shell-today-2x-dark.png`, `workout-session-active-dark.png`.
3. **Beskrivelse af det eksisterende problem:**
   `MainActivity` tillader korrekt fri skærmrotation og multi-window/split-screen (`AndroidManifest.xml:26-31` har ingen `screenOrientation="portrait"`, hvilket også er et krav i Android 15/16 på store skærme og foldables). Men UI-komponenterne tilpasser sig ikke lav vindueshøjde (`WindowHeightSizeClass.Compact`, `~360–412dp` højde i landskab på en almindelig telefon eller i 50/50 split-screen med YouTube/træningsvideo øverst!):
   - `NumpadHeight` er fast `4 × 56.dp + 4 × 8.dp + 32.dp = 288.dp` (`CustomNumpad.kt:63`) + `NumpadEchoHeight ~44.dp` = **`~332.dp`** (og med `numpadClearance = 24.dp` reserverer `WorkoutSessionScreen.kt:206, 274` **`356.dp`–`400.dp`** via `.padding(bottom = numpadReserve)`!).
   - I landskab (`360–412dp` total skærmhøjde minus statusbar og `WorkoutLogTopBar` på `~80dp`) efterlades **`0dp`** til `LazyColumn`, mens `CustomNumpad` optager hele vinduet fra bund til topbar!
   - Samtidig bruger `IronLogScaffold` stadig en fuldbredde `80.dp` `NavigationBar` i bunden i landskab/tablet i stedet for en `NavigationRail`, og `MuscleTargetEditorSheet.kt:255` har fast `.heightIn(max = 450.dp)` uden fleksibel vægt mod sheet-footeren i lav højde.
4. **Hvorfor det er et problem:**
   Mange løftere kører **Split-Screen på Android** (fx en teknikvideo i YouTube eller et coach-regneark i øverste halvdel og IronLog i nederste halvdel) eller bruger en foldable telefon (Pixel Fold / Galaxy Z Fold). I disse tilstande gør en fast `332dp` bund-numpad det umuligt at se sæt-tabellen over tastaturet.
5. **Den anbefalede forbedring:**
   Indfør responsiv numpad- og skal-tilpasning baseret på vinduets aktuelle dimensioner (`BoxWithConstraints` / `WindowSizeClass`): side-docked `CustomNumpad` (højre kolonne) i landskab/bredt vindue og kompakt tastehøjde (`40–44.dp`) i split-screen med lav højde, samt `NavigationRail` ved bredde `≥ 600.dp`.
6. **Konkret løsningsforslag:**
   - **Adaptiv `CustomNumpad`:**
     - Når vinduesbredde `≥ 600.dp` *eller* `maxWidth > maxHeight` (landskab): Placér `CustomNumpad` som et **side-docket panel (`width = 320.dp`) i højre side** ved siden af sæt-listen (`Row { WorkoutCalendarContent(Modifier.weight(1f)); CustomNumpad(Modifier.width(320.dp)) }`), så hele øvelseskortet er 100 % synligt til venstre!
     - Når vindueshøjde `< 560.dp` i smal bredde (vertikal split-screen): Skaler `CustomNumpad`s rækkehøjde ned fra `56.dp` til `42.dp` (`NumpadKeyGap = 4.dp`, `bottomPadding = 8.dp`), hvilket sparer `~88.dp` og holder den aktive sæt-række synlig over numpaden.
   - **Adaptiv Navigation (`NavigationSuiteScaffold` / `NavigationRail`):** Ved `maxWidth >= 600.dp` skiftes `BottomNavBar` til en venstrestillet `NavigationRail`, hvilket frigør `80.dp` kritisk vertikal højde i landskab og på foldables/tablets.
7. **Forventet effekt på brugeroplevelsen:**
   IronLog fungerer førsteklasses i Android Split-Screen (fx sammen med træningsvideoer), i landskab og på foldables — i tråd med Googles Tier-1 Large Screen & Adaptive-kvalitetskrav til Android 15/16.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   `NumpadEchoStrip` viser allerede `"KG 102.5 · Bench Press · Set 2"`, hvilket gør kompakt split-screen-tilstand sikker at taste i, selv med minimal liste-viewport.

---

### R3-15 — Android 16 Live Updates (`Notification.ProgressStyle`) & Interaktiv Lock-Screen Trænings-Cockpit (”✓ Log Set” direkte fra Låseskærmen)

1. **ID på observationen:** `R3-15` · `[AMBITIØST FORBEDRINGS-/REDESIGNFORSLAG]`
2. **Berørt skærmbillede eller funktion:**
   - Kildekode: [WorkoutTimerService.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/services/WorkoutTimerService.kt#L382-L481), [WorkoutTimerActionReceiver.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/services/WorkoutTimerActionReceiver.kt#L11-L29), [WorkoutSessionViewModel.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionViewModel.kt#L355-L389).
   - Inspicerede goldens: `shell-rest-bar-running-dark.png`, `shell-rest-bar-done-light.png`, `workout-session-active-dark.png`.
3. **Beskrivelse af det eksisterende problem:**
   Selv efter fejlrettelserne i `R3-01` tvinges løfteren ved hvert eneste sæt (ofte 18–25 gange pr. træning!) til at samle telefonen op med svedige/kridtede hænder, låse skærmen op med fingeraftryk/PIN og trykke på sæt-cirklen — også på de ~80 % af arbejdssættene (`3 × 8 @ 80 kg`), hvor vægt og gentagelser præcis følger planen.
4. **Hvorfor det er et problem:**
   Det bedste trænings-UI under et tungt pas er det, der kræver **nul skærmoplåsninger**, når løfteren rammer sine planlagte reps, men stadig giver øjeblikkelig feedback og starter næste hviletimer automatisk.
5. **Den anbefalede forbedring:**
   Opgradér `WorkoutTimerService` til et interaktivt **Lock-Screen Workout Cockpit** (med understøttelse af Android 16 Live Updates / `requestPromotedOngoing` på statusbar-chip og Always-On Display): Når hviletimeren udløber (eller under hvilen), vises næste planlagte sæt med en direkte **`"✓ Log Set 3 (100×8)"`**-knap i selve notifikationen!
6. **Konkret løsningsforslag:**
   - Send `EXTRA_WORKOUT_DATE_EPOCH`, `EXTRA_PLANNED_EXERCISE_ID` og `EXTRA_SET_ID` med `ACTION_START` til `WorkoutTimerService`.
   - **Tilstand 1 — Aktiv hvile (`isResting == true`):**
     - Titel: `"Rest · Squat (Set 3 of 4 next)"` (med `ChronometerCountDown` og statusbar-pille på Android 16).
     - Brødtekst: `"Up next: 140 kg × 5 @8 · 60 kg/side (3×20)"` (inkl. skive-udregning direkte på låseskærmen, så løfteren kan læsse stangen uden at låse telefonen op!).
     - Handlinger: `["+30s"]` · `["Skip rest"]`.
   - **Tilstand 2 — Klar til løft (`Rest over`, vises i op til 10 min med opadgående overtids-chronometer `+0:12` på låseskærmen):**
     - Titel: `"Ready · Squat — Set 3"`
     - Brødtekst: `"Target: 140 kg × 5 @8"`
     - Handlinger i notifikationen:
       1. **`"✓ Log 140×5"`** (`WorkoutTimerActionReceiver.ACTION_LOG_NEXT_SET` — logger sættet med dets foreslåede vægt/reps/RPE direkte i Room på IO, afspiller kort bekræftelses-vibration, avancerer til Set 4 og starter automatisk næste hviletimer uden at låse skærmen op!).
       2. **`"Edit / Open"`** (åbner `MainActivity` direkte på det pågældende sæt med `CustomNumpad` klar, hvis løfteren tog en anden vægt/rep/RPE).
       3. **`"+30s"`**.
7. **Forventet effekt på brugeroplevelsen:**
   En game-changer i fitnesscenteret: Hele straight-sets og back-off-serier (inkl. skive-matematik på låseskærmen og automatisk start af næste hviletimer) kan gennemføres direkte fra låseskærmen eller et par våde/kridtede fingre uden én eneste PIN/biometri-oplåsning.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   `ACTION_LOG_NEXT_SET` i `WorkoutTimerActionReceiver` bør kalde `goAsync()` og eksekvere gennem samme repository-/transaktionsvej som `LoggingRepository`, så både `WorkoutSessionViewModel` (hvis den lever i hukommelsen) og databasen forbliver 100 % synkrone.

---

### R3-16 — Android App Shortcuts (Statiske & Dynamiske Launcher-genveje ved langt tryk på app-ikonet)

1. **ID på observationen:** `R3-16` · `[AMBITIØST FORBEDRINGS-/REDESIGNFORSLAG]`
2. **Berørt skærmbillede eller funktion:**
   - Kildekode: [AndroidManifest.xml](file:///e:/Ironlog/app/src/main/AndroidManifest.xml#L26-L37), [MainActivity.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/MainActivity.kt#L50-L110), `app/src/main/res/xml/` (ingen `shortcuts.xml` eksisterer i dag).
   - Inspicerede goldens: `workout-calendar-no-program-dark.png`, `progress-screen-dark.png`, `ai-coach-studio-export-dark.png`.
3. **Beskrivelse af det eksisterende problem:**
   IronLog eksponerer ingen statiske eller dynamiske Android App Shortcuts. Et langt tryk på IronLog-ikonet på Androids hjemmeskærm viser kun systemets generiske `"App info"`-menu.
4. **Hvorfor det er et problem:**
   Styrketræningsapps åbnes til 3 højt gentagne mikro-opgaver: (1) starte dagens næste træningspas, (2) hurtigt logge morgenvægten på badeværelset (som i dag kræver: åbn app → skift til `Progress`-fanen → scroll helt ned til `Bodyweight`-flisen → tryk `+`!), og (3) hoppe til AI Coach / Øvelsesbibliotek.
5. **Den anbefalede forbedring:**
   Tilføj statiske genveje via `res/xml/shortcuts.xml` og opdatér dynamiske genveje via `ShortcutManagerCompat` ud fra brugerens aktive programrotation.
6. **Konkret løsningsforslag:**
   - **Dynamisk top-genvej (`ShortcutManagerCompat.pushDynamicShortcut`):**
     - Hvis et pas allerede er aktivt i dag: `"Resume today's workout"` (`9/14 sets`) → åbner `Today` direkte på aktivt sæt.
     - Ellers hvis brugeren har et aktivt program: `"Start <NextUpDayName>"` (fx `"Start Lower 1 — Squat"`) → åbner `Today` og opretter/åbner dagens næste programpas med ét tryk (og lader brugeren pinne genvejen som ikon på hjemmeskærmen).
   - **Statiske genveje i `res/xml/shortcuts.xml`:**
     1. `"Log bodyweight"` (med vægt-ikon) → åbner direkte `Progress` med `LogBodyweightSheet` foldet op og klar til dagens vejning!
     2. `"AI Coach Studio"` → åbner direkte `Screen.AiExport`.
7. **Forventet effekt på brugeroplevelsen:**
   Morgenvægt logges på 2 sekunder direkte fra hjemmeskærmen (reducerer klikvejen fra 4 trin til 1), og dagens planlagte pas kan ses og startes direkte fra launcher-ikonet.
8. **Prioritet:** `P3 – Lav`
9. **Eventuelle tekniske overvejelser:**
   `ShortcutManagerCompat` fra `androidx.core:core-ktx` (som allerede er installeret i `app/build.gradle.kts:105`) kræver ingen nye afhængigheder eller tilladelser.

---

### R3-17 — Native Material You Hjemmeskærms-Widgets med Jetpack Glance (”Next Up & Weekly Volume” + ”Quick Weigh-In”)

1. **ID på observationen:** `R3-17` · `[AMBITIØST FORBEDRINGS-/REDESIGNFORSLAG]`
2. **Berørt skærmbillede eller funktion:**
   - Kildekode: [AndroidManifest.xml](file:///e:/Ironlog/app/src/main/AndroidManifest.xml) (0 `<receiver>` med `APPWIDGET_UPDATE`), [WorkoutCalendarComponents.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarComponents.kt#L211-L306) (`NextUpPreviewCard`, `RotationVolumeBar`), [LogBodyweightSheet.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/LogBodyweightSheet.kt#L554-L606).
   - Inspicerede goldens: `progress-screen-dark.png`, `volume-cockpit-dark.png`.
3. **Beskrivelse af det eksisterende problem:**
   Appen har ingen Android Home Screen Widgets, selvom appens kerne-data (`NextUpPreviewCard`, ugentlig muskelvolumen vs. mål, træningsfrekvens og 7-dages kropsvægtstrend) egner sig ideelt til hurtigt overblik på hjemmeskærmen.
4. **Hvorfor det er et problem:**
   Fastholdelse og konsistens i styrketræning og daglig morgenvægt drives af passiv synlighed på telefonens startskærm. Uden widgets mister IronLog den mest værdifulde platformfordel på Android frem for webapps.
5. **Den anbefalede forbedring:**
   Tilføj to rene, industrielle Jetpack Glance-widgets (`androidx.glance:glance-appwidget` + `glance-material3`), der respekterer både IronLogs tokens og Android 12+ Dynamic Color / Dark Mode.
6. **Konkret løsningsforslag:**
   - **Widget 1 — ”Next Workout & Volume” (`4×2`, skalerbar fra `3×2` til `4×3`):**
     - Venstre kolonne: `"NEXT UP"` · `"Upper 1 — Bench"` · `"Accumulation · Wk 3/4"` · `"2/4 sessions this week"` + primær `"Start"`-pilleknap.
     - Højre kolonne: Top-4 fokusmuskler fra `RotationVolumeBar` med kompakte fremdriftsstreger (`Chest 12/16`, `Back 14/16`, `Quads 8/12`).
   - **Widget 2 — ”Bodyweight 7d Trend” (`2×2`):**
     - Viser aktuel 7-dages trendvægt (`82.4 kg`), uge-delta (`−0.4 kg`) og en stor `"+ Log"`-knap, der deep-linker direkte til `LogBodyweightSheet`.
   - Opdatér begge widgets øjeblikkeligt via `GlanceAppWidget.updateAll(context)` når et pas afsluttes, program skiftes, eller en kropsvægt gemmes.
7. **Forventet effekt på brugeroplevelsen:**
   Giver løfteren øjeblikkeligt overblik over næste træningsdag, manglende ugevolumen og vægttrend direkte på Android-hjemmeskærmen uden at åbne appen.
8. **Prioritet:** `P4 – Strategisk`
9. **Eventuelle tekniske overvejelser:**
   Kræver tilføjelse af `androidx.glance:glance-appwidget` og `androidx.glance:glance-material3` i `app/build.gradle.kts` samt R8 keep-regler (følger automatisk med Glance consumer-proguard).

---

### R3-18 — Type-sikre Deep Links & `onNewIntent`-routing fra Notifikationer, Genveje og Widgets direkte til Aktivt Sæt / Ark

1. **ID på observationen:** `R3-18` · `[AMBITIØST FORBEDRINGS-/REDESIGNFORSLAG]`
2. **Berørt skærmbillede eller funktion:**
   - Kildekode: [Screen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/Screen.kt#L7-L49), [TrainingProgramNavHost.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/TrainingProgramNavHost.kt#L36-L238), [MainActivity.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/MainActivity.kt#L50-L110), [WorkoutTimerService.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/services/WorkoutTimerService.kt#L405-L411).
   - Inspicerede goldens: `workout-session-active-dark.png`, `progress-screen-dark.png`, `ai-coach-studio-import-diff-light.png`.
3. **Beskrivelse af det eksisterende problem:**
   `TrainingProgramNavHost` har ingen `deepLinks` registreret på ruterne i `Screen.kt`, og `MainActivity` overstyrer ikke `onNewIntent(intent)`. Når brugeren i dag står på fx `Settings`, `Backup` eller `Progress`-fanen mens hviletimeren løber ud, og trykker `"Open set"` i notifikationen, sender `Intent(context, MainActivity::class.java)` slet ikke brugeren hen til `Today`-fanen eller det pågældende sæt!
4. **Hvorfor det er et problem:**
   Knappen i notifikationen hedder bogstaveligt **`"Open set"`** (`WorkoutTimerService.kt:459`), men åbner ikke sættet, hvis brugeren sidst kiggede på en anden fane eller en anden dato i `HorizontalPager`! Samtidig er interne deep-links fundamentet for både App Shortcuts (`R3-16`), Glance Widgets (`R3-17`) og Sharesheet AI-import (`R3-09`).
5. **Den anbefalede forbedring:**
   Indfør interne `ironlog://`-deep-links i `TrainingProgramNavHost` kombineret med `addOnNewIntentListener` i `MainActivity` (`launchMode="singleTop"`), så `"Open set"` altid navigerer til `Today`, hopper til passets dato, folder det aktive øvelseskort ud og scroller til næste sæt.
6. **Konkret løsningsforslag:**
   - I `MainActivity.kt` (med `android:launchMode="singleTop"`): Registrér en `DisposableEffect(navController)` med `addOnNewIntentListener { intent -> navController.handleDeepLink(intent) }` (eller videresend custom intent-extras til et `DeepLinkChannel`).
   - Definér interne deep-link URI'er (kun eksponeret internt eller med ikke-browsable scheme/extras):
     - `ironlog://workout/focus?date={isoDate}&exerciseId={id}&setNumber={n}` → brugt af `WorkoutTimerService`'s `contentIntent` og `"Open set"`-knap: vælger `Today`-fanen, ruller `HorizontalPager` til `date`, folder øvelseskortet ud og fremhæver sættet!
     - `ironlog://workout/start-next` → brugt af App Shortcut / Widget.
     - `ironlog://progress/bodyweight` → åbner `ProgressScreen` med `openBodyweightSheet()`.
     - `ironlog://ai-coach/import` → åbner `AiExportScreen` på `Import`-fanen.
7. **Forventet effekt på brugeroplevelsen:**
   `"Open set"` i hviletimer-notifikationen holder hvad knappen lover — uanset hvilken skærm eller dato brugeren sidst stod på i appen.
8. **Prioritet:** `P3 – Lav`
9. **Eventuelle tekniske overvejelser:**
   Brug kun eksplicitte `ComponentName(context, MainActivity::class.java)` på interne `PendingIntent`s (uden eksponeret `<data android:scheme="ironlog"/>` i offentlige browsable `<intent-filter>`s), så eksterne apps/websider ikke kan udløse uautoriserede handlinger i appen.

---

### R3-19 — On-Device Android Health Connect Integration (Automatisk Morgenvægt til `×BW`, Søvndata til Restitutions-survey og Træningspas-eksport)

1. **ID på observationen:** `R3-19` · `[AMBITIØST FORBEDRINGS-/REDESIGNFORSLAG]`
2. **Berørt skærmbillede eller funktion:**
   - Kildekode: [SettingsScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/settings/SettingsScreen.kt#L180-L202), [LogBodyweightSheet.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/LogBodyweightSheet.kt#L116-L188), [PostWorkoutSurveySheet.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/PostWorkoutSurveySheet.kt#L212-L265).
   - Inspicerede goldens: `settings-dark.png`, `progress-screen-dark.png`, `post-session-report-dark.png`.
3. **Beskrivelse af det eksisterende problem:**
   IronLog bruger kropsvægt aktivt til relativ styrke (`×BW` på `ProgressScreen` og i `ExerciseDetailSheet`), 7-dages glidende kropsvægtstrend og `AI Coach`-rapporter, samt søvnkvalitet i `PostWorkoutSurveyDialog` — men kræver 100 % manuel dobbeltindtastning, selv når brugeren allerede har en smart-vægt (Withings, Garmin, Fitbit, Xiaomi, Renpho) eller et smartwatch (Pixel Watch, Galaxy Watch, Garmin, Oura), der skriver til Androids indbyggede **Health Connect** (en fast del af selve Android-operativsystemet fra Android 14/15!).
4. **Hvorfor det er et problem:**
   Dobbeltindtastning af daglig kropsvægt gør, at mange brugere stopper med at logge vægt i deres træningsapp, hvormed IronLogs ellers fremragende `×BW` relativ-styrke-analyse og AI Coach-restitutionskontekst mister sit datagrundlag.
5. **Den anbefalede forbedring:**
   Tilbyd en 100 % valgfri, **100 % lokal on-device Health Connect-integration** (`androidx.health.connect:connect-client` — kræver **nul internet-permissions** og **nul sky-servere**, så IronLogs offline-first privatlivsmodel bevares intakt!).
6. **Konkret løsningsforslag:**
   - Tilføj en ny række under `DATA` i `SettingsScreen.kt`: `"Health Connect"` (`"Off · Optional local sync for bodyweight & workouts"`).
   - Når brugeren aktivt slår integrationen til i et dedikeret konfigurationsark med granulære switches:
     1. **Read Bodyweight (`WeightRecord`):** Synkronisér nye vejninger fra Health Connect ved åbning af `ProgressScreen` / `LogBodyweightSheet` (med lille `"Synced from Health Connect"`-badge på vejningen).
     2. **Suggest Sleep (`SleepSessionRecord`, valgfri):** Vis nattens målte søvnvarighed som kontekst-hint over `Sleep quality (1–5)` i `PostWorkoutSurveyDialog` (fx `"Last night: 7h 42m"`).
     3. **Write Workouts (`ExerciseSessionRecord`, valgfri):** Skriv afsluttede styrketræningspas (`EXERCISE_TYPE_STRENGTH_TRAINING`, starttid, sluttid, titel og volumen-resumé) til Health Connect, så passet tæller med i brugerens daglige aktivitetsringe/sundhedsoversigt.
7. **Forventet effekt på brugeroplevelsen:**
   `×BW`-grafer, 7-dages vægttrend og AI Coach-rapporter holdes automatisk ajour hver morgen uden ét eneste manuelt tastetryk, mens IronLog forbliver 100 % offline og privat.
8. **Prioritet:** `P4 – Strategisk`
9. **Eventuelle tekniske overvejelser:**
   Health Connect kræver en lokal privatlivs-forklaringsrute (`ACTION_SHOW_PERMISSIONS_RATIONALE` på `MainActivity`) samt `android.permission.health.READ_WEIGHT` / `WRITE_EXERCISE`, som kun efterspørges når brugeren selv aktiverer funktionen under Settings.

---

### R3-20 — Visuelt Shareable Workout PR-Kort (`Compose GraphicsLayer -> PNG -> Android Sharesheet`) på `PostSessionFlashScreen`

1. **ID på observationen:** `R3-20` · `[AMBITIØST FORBEDRINGS-/REDESIGNFORSLAG]`
2. **Berørt skærmbillede eller funktion:**
   - Kildekode: [PostSessionFlashScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/PostSessionFlashScreen.kt#L486-L509), [WorkoutSessionWorkout.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionWorkout.kt#L387-L414).
   - Inspicerede goldens: `post-session-report-dark.png`.
3. **Beskrivelse af det eksisterende problem:**
   `PostSessionFlashScreen` (`post-session-report-dark.png`) er visuelt en af appens stærkeste flader (med det grønne 9-takkede `SetStatus.Done`-emblem, 2×2 nøgletalskort for `Duration`, `Volume`, `RPE vs plan` og `Sets`, samt `Records`-kortet med `+3.9 kg e1RM` PR-badges). Alligevel er den eneste delingshandling på hele skærmen en rå `"Export CSV"`-tekstknap nederst.
4. **Hvorfor det er et problem:**
   Når en løfter sætter en ny PR eller gennemfører en tung uge, ønsker de enten at dele et visuelt skarpt resumé-kort med deres coach/træningsgruppe på WhatsApp/Discord/Instagram/Messages *eller* eksportere en CSV-fil til regneark. I dag opfylder `"Export CSV"` ingen af delene ordentligt (`jf. R3-09`).
5. **Den anbefalede forbedring:**
   Adskil social/coach-deling fra data-eksport på `PostSessionFlashScreen`: Tilføj en dedikeret `"Share workout"`-handling, der renderer et skarpt `1080×1350` (4:5) IronLog-resumékort offscreen via Compose `rememberGraphicsLayer().toImageBitmap()`, viser et hurtigt preview-ark med privatlivs-toggles (fx *"Show weights"*, *"Show RPE"*), og åbner Android Sharesheet med rigt billede-preview.
6. **Konkret løsningsforslag:**
   - Placér en `Share`-ikonknap i øverste højre hjørne af `PostSessionFlashScreen` (eller en tydelig sekundær knap `"Share summary"` ved siden af `"Export CSV"`).
   - Åbn et kompakt `ShareWorkoutSheet` med:
     - Live preview af selve delingskortet (IronLog Dark/Light-tema, passets titel + dato, 4 KPI-fliser, top-3 øvelser og evt. grønne PR-badges).
     - To hurtige filter-chips: `✓ Include weights` · `✓ Include PR deltas` (så brugeren også kan dele konsistens/varighed/sæt uden kg-tal, hvis ønsket).
     - Primær CTA: **`"Share image"`** → gemmer `Bitmap.compress(PNG)` til `cacheDir/exports/ironlog-workout-card.png`, sætter `ClipData.newUri(...)` på `Intent(ACTION_SEND).setType("image/png")` (som giver det store, flotte billede-preview øverst i Android 10–15 Sharesheet!) + sekundær tekstknap **`"Copy as text"`** (formateret, menneskelæsbart træningsresumé til hurtig chat-besked).
7. **Forventet effekt på brugeroplevelsen:**
   Forvandler afslutningen på hvert træningspas til et fejringsøjeblik, der er en fornøjelse at dele med en coach eller træningsmakker, og driver samtidig organisk word-of-mouth for IronLog.
8. **Prioritet:** `P3 – Lav`
9. **Eventuelle tekniske overvejelser:**
   Jetpack Compose 1.7+ (`composeBom = 2026.01.00` i projektet) har indbygget `rememberGraphicsLayer()` + `Modifier.drawWithContent { graphicsLayer.record { this@drawWithContent.drawContent() } }` og `graphicsLayer.toImageBitmap()`, så løsningen kræver 0 eksterne biblioteker og 0 klassiske Android `View`-wrappers.

---

## Dækningsoversigt over inspicerede skærmområder, kildekode og PNG-goldens

Samtlige **9 skærmområder** fra Fase 1-kortlægningen er gennemgået i både kildekode (`AndroidManifest.xml`, `res/*`, `MainActivity.kt`, `ui/theme/*`, `nav/*`, `services/*`, `domain/TimerManager.kt`, `data/repository/BackupRepository.kt`, `ui/components/*` og `ui/screens/*`) samt visuel inspektion af Roborazzi-golden PNG'er i både mørkt tema, lyst tema og `2.0×` large-font varianter:

| Skærmområde (jf. Fase 1) | Gennemgåede nøglefiler (Kotlin / XML) | Visuelt inspicerede Roborazzi-golden PNG-filer (`app/src/test/screenshots/`) | Relaterede observationer |
|---|---|---|---|
| **1. Designsystem, Tokens, Manifest & Skal/Navigation** | `AndroidManifest.xml`, `themes.xml`, `strings.xml`, `MainActivity.kt`, `MyMenuApp.kt`, `Theme.kt`, `Motion.kt`, `Haptics.kt`, `Screen.kt`, `BottomNavDestination.kt`, `TrainingProgramNavHost.kt`, `IronLogScaffold.kt`, `ScaffoldBars.kt`, `ScaffoldTimerViewModel.kt`, `IndustrialStepper.kt`, `IronLogBottomSheet.kt`, `IronLogConfirmDialog.kt`, `IronLogTextField.kt`, `IronLogOverflowMenu.kt`, `CompactIndustrialTopBar.kt`, `IronLogScreenHeader.kt` | `nav-bottom-dark.png`, `nav-bottom-light.png`, `shell-rest-bar-running-dark.png`, `shell-rest-bar-done-light.png`, `shell-today-2x-dark.png`, `shell-progress-2x-dark.png`, `shell-ai-export-2x-dark.png`, `s15b-footer-font2-dark.png` | `R3-01`, `R3-02`, `R3-03`, `R3-04`, `R3-08`, `R3-10`, `R3-13`, `R3-14`, `R3-16`, `R3-17`, `R3-18` |
| **2. Today / Kalender, Aktiv Session, `CustomNumpad`, Hviletimer-service & Ark** | `WorkoutCalendarScreen.kt`, `WorkoutCalendarContent.kt`, `WorkoutCalendarComponents.kt`, `WorkoutSessionScreen.kt`, `ExerciseGridCard.kt`, `WorkoutSetRowComponents.kt`, `ExerciseNotesSheet.kt`, `WorkoutSessionViewModel.kt`, `WorkoutSessionInput.kt`, `WorkoutSessionWorkout.kt`, `CustomNumpad.kt`, `TimerManager.kt`, `WorkoutTimerService.kt`, `WorkoutTimerActionReceiver.kt`, `FinishedRestNotification.kt` | `workout-calendar-no-program-dark.png`, `workout-session-active-dark.png`, `workout-session-active-light.png`, `numpad-dark.png`, `log-editing-topbar-menu-light.png`, `log-rest-timer-presets-dark.png`, `log-notes-history-dark.png`, `copy-history-dark.png` | `R3-01`, `R3-02`, `R3-03`, `R3-04`, `R3-05`, `R3-06`, `R3-08`, `R3-10`, `R3-12`, `R3-14`, `R3-15` |
| **3. Post-Session Survey & Flash Rapport** | `PostSessionFlashScreen.kt`, `PostWorkoutSurveySheet.kt` | `post-session-report-dark.png`, `post-session-finish-confirm-dark.png` | `R3-02`, `R3-05`, `R3-06`, `R3-09`, `R3-12`, `R3-19`, `R3-20` |
| **4. Programliste & Program Builder** | `TrainingProgramListScreen.kt`, `ProgramBuilderScreen.kt`, `ProgramBuilderHeader.kt`, `ProgramBuilderDayTabs.kt`, `ProgramBuilderExerciseCard.kt`, `ProgramBuilderViewModel.kt`, `ProgramBuilderNumpad.kt` | `program-list-empty-dark.png`, `program-builder-dark.png`, `program-builder-light.png`, `redesign-progression-sheet-dark.png` | `R3-05`, `R3-06`, `R3-10`, `R3-13` |
| **5. Volume Cockpit & Muskelmål** | `VolumeCockpitScreen.kt`, `VolumeCockpitPanels.kt`, `MuscleTargetEditorSheet.kt` | `volume-cockpit-dark.png`, `volume-cockpit-light.png`, `volume-supplier-set-editor-light.png` | `R3-06`, `R3-08`, `R3-13`, `R3-14` |
| **6. Øvelsesbibliotek, Brand-picker & Editor** | `ExerciseLibraryScreen.kt`, `ExerciseLibraryViewModel.kt`, `EditExerciseScreen.kt`, `EditExerciseViewModel.kt` | `exercise-library-dark.png`, `create-exercise-light.png`, `edit-exercise-dark.png`, `brand-picker-dark.png` | `R3-02`, `R3-03`, `R3-05`, `R3-06`, `R3-13` |
| **7. Progress / Analytics & Detalje-ark** | `ProgressScreen.kt`, `AnalyticsViewModel.kt`, `LogBodyweightSheet.kt`, `ExerciseDetailSheet.kt` | `progress-screen-dark.png`, `progress-keylift-picker-dark.png`, `progress-exercise-detail-light.png`, `exercise-detail-interactive-dark.png`, `custom-date-range-dark.png` | `R3-05`, `R3-06`, `R3-16`, `R3-17`, `R3-18`, `R3-19` |
| **8. AI Coach Studio & Full Prompt** | `AiExportScreen.kt`, `AiExportSections.kt`, `AiExportViewModel.kt`, `FullPromptSheet.kt` | `ai-coach-studio-export-dark.png`, `ai-coach-studio-import-empty-dark.png`, `ai-coach-studio-import-diff-light.png`, `ai-coach-studio-privacy-gate-dark.png`, `full-prompt-dark.png` | `R3-02`, `R3-03`, `R3-09`, `R3-11`, `R3-16`, `R3-18` |
| **9. Settings & Backup/Restore** | `SettingsScreen.kt`, `SettingsViewModel.kt`, `BackupScreen.kt`, `BackupViewModel.kt`, `BackupRepository.kt`, `backup_rules.xml`, `data_extraction_rules.xml` | `settings-dark.png`, `settings-light.png`, `log-backup-working-dark.png`, `restore-dialog-dark.png` | `R3-01`, `R3-04`, `R3-07`, `R3-10`, `R3-19` |