# FASE 3 – Individuel UI/UX & Jetpack Compose Arkitektur-Rapport (Hold 1, Reviewer 5)

**Git-stand:** `main` @ `6855ab1c`  
**Reviewer-rolle:** Senior Android UI/UX & Jetpack Compose Reviewer (Primært fokus: **Reviewområde D – Jetpack Compose & UI-arkitektur** og **Reviewområde H – Performance & oplevet hastighed**, med fuld tværgående dækning af Reviewområder A–H og alle 9 skærmområder).

---

## R5-01 — `[VERIFICERET FUND]` Usynlige stepper-knapflader i Light Mode (`#FFFFFF` uden kant på `#FFFFFF`)

1. **ID på observationen:** `R5-01` `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [IndustrialStepper.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/IndustrialStepper.kt#L147-L199), [Theme.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt#L118-L124), [VolumeCockpitScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/VolumeCockpitScreen.kt#L747-L778), [ScaffoldBars.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/ScaffoldBars.kt#L575-L599)
   - Inspicerede goldens: `volume-cockpit-light.png` vs. `volume-cockpit-dark.png` og `volume-supplier-set-editor-light.png`
3. **Beskrivelse af det eksisterende problem:**
   `IndustrialStepperButton` er bygget som en rammeløs cirkelknap (`border = null`), hvis baggrundsfarve i `industrialStepperContainerColor()` er sat til `MaterialTheme.colorScheme.surfaceBright`. I `LightColorScheme` ([Theme.kt:118-121](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt#L118-L121)) er både `surfaceBright`, `surfaceContainer` (`IndustrialSectionCard`) og `surfaceContainerLowest` (`SheetContainer` og `MenuDefaults`) defineret til nøjagtig samme hex-værdi: `Color(0xFFFFFFFF)`. Når `IndustrialStepperButton` bruges direkte på et `IndustrialSectionCard` — som i `RestDaysCard` nederst i `volume-cockpit-light.png` — forsvinder de to `48.dp` knapflader (`−` og `+`) 100 % i den hvide kortbaggrund (kontrastforhold `1.00:1`).
4. **Hvorfor det er et problem:**
   I mørkt tema (`volume-cockpit-dark.png`) har brugeren tydelige `48.dp` cirkulære trykflader (`#363C45` på `#1C2026`), men i lyst tema svæver kun et tyndt `−` og `+` ikon frit i luften uden synlig knapafgrænsning. Det svækker affordance (det ligner statisk typografi fremfor hold-to-repeat steppere), bryder WCAG 1.4.11 Non-text Contrast for interaktive kontrollers afgrænsning i skarpt dagslys i træningscenteret og skaber visuel ubalance mellem mørkt og lyst tema.
5. **Den anbefalede forbedring:**
   Giv `IndustrialStepperButton` en kontekst-sikker tonal hvileflade eller 1dp kontrolkant i Light Mode, så knapfladen altid har synlig separation uanset om den placeres i et `IndustrialStepperCard` (`surfaceVariant`), på et `IndustrialSectionCard` (`surfaceContainer`) eller i en `IronLogOverflowMenu`.
6. **Konkret løsningsforslag:**
   - I [IndustrialStepper.kt:148](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/IndustrialStepper.kt#L148): Lad `IndustrialStepperButton` tage en eksplicit `containerColor` og `border`-politik, eller skift standalone `IndustrialStepperButton` i Light Mode til `surfaceContainerHigh` (`#E8ECF2`) med `1.dp` `CardHairline`-kant når den ikke ligger inde i `IndustrialStepperCard` (hvor `IndustrialStepperCard` eksplict kan sende `buttonContainerColor = MaterialTheme.colorScheme.surfaceBright` ind til sine to indlejrede knapper, som det ses velfungerende i `volume-supplier-set-editor-light.png`).
   - Tilføj desuden visuel `disabled`-afgrænsning eller dæmpet flade så en deaktiveret grænse (`canDecrease == false`) stadig læses som en låst knap og ikke blot et falmet symbol.
7. **Forventet effekt på brugeroplevelsen:**
   Tydelige, taktile `48.dp` trykflader i både lyst og mørkt tema på alle steppere i Volume Cockpit og hviletimerens custom-menu.
8. **Prioritet:** `P0 – Kritisk`
9. **Eventuelle tekniske overvejelser:**
   Opdatering af `IndustrialStepperButton` vil opdatere `volume-cockpit-light.png` (mens `volume-supplier-set-editor-light.png` bevarer sin nuværende hvide pille mod `surfaceVariant`, hvis `IndustrialStepperCard` passerer `surfaceBright`).

---

## R5-02 — `[VERIFICERET FUND]` Dobbelt ydre ramme på `IronLogSnackbar` i Dark Mode og fragmenteret Snackbar-håndtering (skjulte snackbars under bundnavigationen)

1. **ID på observationen:** `R5-02` `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [IronLogSnackbar.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/IronLogSnackbar.kt#L26-L40), [ProgressScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/ProgressScreen.kt#L168), [ProgramBuilderScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt#L436-L449), [ExerciseLibraryScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/ExerciseLibraryScreen.kt#L237-L248), [IronLogScaffold.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L319-L431)
   - Inspicerede goldens: `undo-snackbar-dark.png`, `undo-snackbar-light.png`, `nav-bottom-dark.png`
3. **Beskrivelse af det eksisterende problem:**
   Appens snackbar-arkitektur har tre sammenhængende fejl i kode og rendering:
   1. **Dobbelt svævende ramme i Dark Mode (`undo-snackbar-dark.png`):** I [IronLogSnackbar.kt:29-34](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/IronLogSnackbar.kt#L29-L34) kaldes Material 3's `Snackbar(snackbarData = data, modifier = modifier.padding(...).border(border, SetCellShape))`. Fordi M3's `Snackbar(snackbarData)`-overload internt påfører `.padding(12.dp)` *efter* kalderens `modifier` før sin `Surface`, tegnes `1.dp` `SnackbarBorder` som en stor, tom rektangulær ramme `12.dp` *uden om* selve snackbaren på alle fire sider (tydeligt synligt i `undo-snackbar-dark.png`), og den samlede horisontale margin bliver `16.dp + 12.dp = 28.dp`.
   2. **Skjulte snackbars og dobbelte insets:** `IronLogScaffold` har ingen central `snackbarHost`, men lader ikke-Log-faner tegne *under* `BottomNavBar` (`navPadding` har `0.dp` i bunden i [IronLogScaffold.kt:408](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L408)). Derfor forsøger hver skærm manuelt at kompensere — med vidt forskellige fejl:
      - [ProgressScreen.kt:168](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/ProgressScreen.kt#L168) glemmer `LocalBottomBarPadding.current`, så kropsvægt-snackbaren (`bodyweightConfirmation`) tegnes direkte *bag* `BottomNavBar` (og evt. `RestTimerBar`).
      - [ExerciseLibraryScreen.kt:244-245](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/ExerciseLibraryScreen.kt#L244-L245) påfører *både* `LocalBottomBarPadding.current` (som allerede inkluderer systemets `navigationBars`) *og* `.windowInsetsPadding(WindowInsets.navigationBars)` — dobbelt bundinset.
   3. **Visuel afvigelse i Program Builder:** [ProgramBuilderScreen.kt:437-449](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt#L437-L449) omgår `IronLogSnackbarHost` helt og renderer en rå M3 `Snackbar` i `primaryContainer` med `16.dp` hjørner i stedet for appens `SnackbarContainer` og `8.dp` `SetCellShape`.
4. **Hvorfor det er et problem:**
   Den svævende ydre ramme i `undo-snackbar-dark.png` ser ud som en åbenlys renderings-/layoutfejl på alle mørkt-tema Undo-beskeder. Samtidig mister brugeren visuel bekræftelse/Undo-mulighed på `ProgressScreen`, og en Undo-snackbar dræbes øjeblikkeligt ved faneskift, fordi hver skærm ejer sin egen isolerede `SnackbarHostState`.
5. **Den anbefalede forbedring:**
   Ret `IronLogSnackbar` så rammen tegnes på selve snackbar-overfladen (ikke uden om M3's 12dp wrapper-padding), ensret alle skærme til `IronLogSnackbarHost` (inkl. `ProgramBuilderScreen`), og løft app-niveau `SnackbarHostState` (via et app-scoped controller-objekt eller `CompositionLocal`) op i `IronLogScaffold` for hovedskærmene, mens kun modale bottom-sheets beholder egen sheet-lokal host.
6. **Konkret løsningsforslag:**
   - Byg `IronLogSnackbar` med en direkte `Surface(shape = SetCellShape, color = SnackbarContainer, contentColor = SnackbarContent, border = SnackbarBorder, shadowElevation = 6.dp, modifier = modifier.padding(horizontal = ScreenPadding, vertical = 12.dp))` (med tekst + `TextButton(actionLabel)` i `SnackbarAction`), så hverken dobbelt margin (`28.dp`) eller ydre spøgelsesramme opstår.
   - Placér en central `IronLogSnackbarHost` i `IronLogScaffold` over `WorkoutBottomChrome` / `BottomNavBar` (samt respektér `NumpadOverlay`-højden når numpad er åben), så ingen enkeltfane længere kan glemme `LocalBottomBarPadding` eller lægge `WindowInsets.navigationBars` på to gange.
7. **Forventet effekt på brugeroplevelsen:**
   Knivskarp, konsistent Undo-snackbar uden spøgelsesramme i Dark Mode, korrekt frihøjde over bundnavigation og hviletimer på alle skærme, samt Undo-beskeder der overlever hurtig navigation.
8. **Prioritet:** `P1 – Høj`
9. **Eventuelle tekniske overvejelser:**
   Brug samme `showReplacing`-hjælper ([WorkoutCalendarScreen.kt:81-88](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarScreen.kt#L81-L88)) på den fælles controller, så to hurtige sletninger på tværs af appen aldrig køer i 2 × 4 sekunder.

---

## R5-03 — `[VERIFICERET FUND]` Aktiv hviletimer-notifikation ignorerer tryk under nedtælling og opretter duplikerede `MainActivity`-instanser ved `"Open set"`

1. **ID på observationen:** `R5-03` `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [WorkoutTimerService.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/services/WorkoutTimerService.kt#L388-L412) & [linje 457-460](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/services/WorkoutTimerService.kt#L457-L460), [AndroidManifest.xml](file:///e:/Ironlog/app/src/main/AndroidManifest.xml#L26-L37), [IronLogScaffold.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L230-L248)
   - Inspicerede goldens: `shell-rest-bar-running-dark.png`, `shell-rest-bar-done-light.png`, `settings-dark.png`
3. **Beskrivelse af det eksisterende problem:**
   Notifikations- og permissionflowet omkring hviletimeren har tre konkrete fejl:
   1. **Dødt notifikationskort under hele hvilen:** I `buildNotification` ([WorkoutTimerService.kt:457-460](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/services/WorkoutTimerService.kt#L457-L460)) kaldes `builder.setContentIntent(pendingIntents.openSet)` *kun* inde i `if (!isResting)`. Under hele den aktive nedtælling (`seconds > 0`, typisk 1–5 minutter) har foreground-notifikationen slet ingen `contentIntent`. Trykker brugeren på `"IronLog · Rest"`-notifikationen fra låseskærmen eller fra Spotify for at hoppe tilbage i træningsloggen, sker der absolut intet.
   2. **Duplikeret `MainActivity` på back-stacken:** `NotificationPendingIntents.create` ([WorkoutTimerService.kt:405-410](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/services/WorkoutTimerService.kt#L405-L410)) bygger `Intent(context, MainActivity::class.java)` *uden* `Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP`, og `MainActivity` i [AndroidManifest.xml:26-31](file:///e:/Ironlog/app/src/main/AndroidManifest.xml#L26-L31) har standard `launchMode`. Når brugeren i det 3-sekunders `"Rest over"`-vindue trykker på notifikationen eller `"Open set"`, mens `MainActivity` allerede ligger i tasken (fx på `Settings` eller `Today`), instantierer Android en **ny `MainActivity`** med en ny `NavController` oven på den eksisterende.
   3. **Blind engangs-forespørgsel på `POST_NOTIFICATIONS`:** [IronLogScaffold.kt:237-248](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L237-L248) affyrer Android 13+ systemdialogen uvarslet i samme sekund brugeren logger sit allerførste sæt og sætter permanent `askedNotificationPermission = true`. Afvises dialogen i kampens hede midt i et sæt, findes der ingen statusindikator eller genvej i `SettingsScreen` (`REST TIMER`-sektionen) til at slå timer-notifikationer til igen.
4. **Hvorfor det er et problem:**
   Hviletimeren er den primære grund til at appen kører en foreground-service mellem sæt. En notifikation der ikke åbner appen ved tryk, og som ved udløb stabler ekstra Activity-instanser (hvilket giver dobbelt Tilbage-navigation og uafhængige UI-states), undergraver tilliden til hele træningsflowet.
5. **Den anbefalede forbedring:**
   Sæt altid `setContentIntent(pendingIntents.openSet)` (både under aktiv hvile og ved udløb), konfigurér `MainActivity` som `android:launchMode="singleTop"` med `FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP`, vis næste planlagte sæt allerede *under* nedtællingen i notifikationsteksten, og vis en handlingsrække under `REST TIMER` i `SettingsScreen` hvis `POST_NOTIFICATIONS` er afvist på Android 13+.
6. **Konkret løsningsforslag:**
   - I [AndroidManifest.xml:27](file:///e:/Ironlog/app/src/main/AndroidManifest.xml#L27): Tilføj `android:launchMode="singleTop"`.
   - I [WorkoutTimerService.kt:408](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/services/WorkoutTimerService.kt#L408): Tilføj `.apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP; putExtra(EXTRA_NAVIGATE_TO_LOG, true) }` og håndtér `addOnNewIntentListener` i `MainActivity` så appen også navigerer direkte til `Screen.WorkoutUnified`, hvis brugeren stod i `Settings` eller `Progress`.
   - Flyt `builder.setContentIntent(pendingIntents.openSet)` uden for `if (!isResting)` i [WorkoutTimerService.kt:458](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/services/WorkoutTimerService.kt#L458), og vis under aktiv hvile `nextSet` som `Up next: Squat · set 2 · 140 × 5` i stedet for blot det tomme ord `"Rest"`.
   - Tilføj i `SettingsScreen` under `REST TIMER` en advarselsrække (`"Timer notifications are turned off · Enable in system settings"`) med `Settings.ACTION_APP_NOTIFICATION_SETTINGS`-intent når `POST_NOTIFICATIONS` mangler på API 33+.
7. **Forventet effekt på brugeroplevelsen:**
   Ét tryk på notifikationen bringer altid brugeren øjeblikkeligt og fejlfrit tilbage til det aktive sæt uden duplikerede Activities, og låseskærmen viser hvad der skal løftes på næste sæt under hele pausen.
8. **Prioritet:** `P1 – Høj`
9. **Eventuelle tekniske overvejelser:**
   Ved brug af `ComponentActivity.addOnNewIntentListener` i `MainActivity` bør listeneren registreres i `DisposableEffect(navController)` så back-stacken bevares via samme `popUpTo(findStartDestination)`-semantik som bundfanerne.

---

## R5-04 — `[VERIFICERET FUND]` Visuel geometri-fejl i `RestTimerBar`s progress-fill (`16.dp` `drawRoundRect` inde i `28.dp` pille) og unødvendigt 60–120 fps `MutableFloatState`-loop

1. **ID på observationen:** `R5-04` `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [ScaffoldBars.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/ScaffoldBars.kt#L238-L262) & [linje 690-746](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/ScaffoldBars.kt#L690-L746), [Theme.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt#L307-L313)
   - Inspicerede goldens: `shell-today-2x-dark.png`, `shell-today-2x-light.png`, `shell-rest-bar-running-dark.png`, `log-rest-timer-presets-dark.png`
3. **Beskrivelse af det eksisterende problem:**
   `RestTimerBar` klipper sin container med `.clip(TimerBarShape)` (`RoundedCornerShape(28.dp)`), men inde i `RestTimerBackgroundFill` ([ScaffoldBars.kt:739-744](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/ScaffoldBars.kt#L739-L744)) tegnes fremdriftsfyldet med `drawRoundRect(..., size = Size(fillWidth, size.height), cornerRadius = CornerRadius(16.dp.toPx()))`.
   - Visuelt ses det tydeligt i både `shell-today-2x-light.png`, `shell-today-2x-dark.png` og `shell-rest-bar-running-dark.png`: fremdriftsfyldets højre kant (som markerer hvor langt tiden er nået) er ikke en skarp, præcis lodret progress-kant, men en buet `16.dp` pille-ende der skærer asymmetrisk ind under venstre del af `2:30 ▾` / `3:00 ▾`-knappen. Ved 2.0× skrift (`shell-today-2x-light.png`), hvor baren er to-rækket og høj, ligner progress-fyldet en fejlplaceret lyseblå boks bag `1:42`.
   - Arkitektonisk kører `rememberFrameProgress` ([ScaffoldBars.kt:690-711](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/ScaffoldBars.kt#L690-L711)) et uafbrudt `while (active) { withFrameMillis { ... } }` 60–120 Hz coroutine-loop i oppustede 3–5 minutter under hver eneste hvilepause, selv når skærmen blot ligger på gulvet ved bænken og ændrer bar-bredden med ~0,05 pixel pr. frame.
4. **Hvorfor det er et problem:**
   Den afrundede `16.dp` indre progress-kant får komponenten til at se visuelt defekt ud (især i Light Mode og ved stor skrift), mens et 120 Hz `withFrameMillis` snapshot-write-loop i op til 5 minutter pr. sæt holder UI-tråden, Choreographer og GPU-renderingen kunstigt vågen 120 gange i sekundet hele træningspasset igennem (væsentligt højere batteri- og varmeudvikling, især når `KeepScreenAwakeEffect` samtidig holder skærmen tændt).
5. **Den anbefalede forbedring:**
   Tegn progress-fyldet som en ren `drawRect` (så containerens `.clip(TimerBarShape)` giver eksakt `28.dp` venstre afrunding og en knivskarp lodret fremdriftslinje mod højre), og erstat det permanente `withFrameMillis`-loop med en enkelt hardware-drevet `Animatable` eller begræns opdateringsfrekvensen til synlige pixel-trin (~4–10 Hz).
6. **Konkret løsningsforslag:**
   - I [ScaffoldBars.kt:739-744](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/ScaffoldBars.kt#L739-L744): Erstat `drawRoundRect(..., cornerRadius = CornerRadius(16.dp.toPx()))` med:
     ```kotlin
     drawRect(
         color = fillColor.copy(alpha = alpha),
         topLeft = Offset.Zero,
         size = Size(fillWidth, size.height)
     )
     ```
   - I `rememberFrameProgress`: Enten brug `Animatable(initialElapsed)` der kører én `animateTo(1f, tween(remainingMs.toInt(), easing = LinearEasing))` når `totalDuration` / `remainingMs` starter eller ændres med `+30`, eller opdatér med `delay(100L)` (10 fps svarer til ~1 px på en `360dp` bar over 36 sekunder og reducerer frame-wakeups med >90 % på en 120 Hz skærm).
7. **Forventet effekt på brugeroplevelsen:**
   En visuelt præcis og rolig hviletimer-bar i alle skriftstørrelser og temaer samt markant lavere strømforbrug under 60–90 minutters træningspas med tændt skærm.
8. **Prioritet:** `P1 – Høj`
9. **Eventuelle tekniske overvejelser:**
   *(Bemærkning vedr. golden-verifikation)*: I `shell-today-2x-dark.png` og `shell-today-2x-light.png` ses både `RestTimerBar` og `FinishWorkoutBar` samtidig; verifikation i [IronLogScaffold.kt:623-628](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L623-L628) viser at dét specifikke dobbelt-bar-stack er et isoleret test-harness-artefakt, mens selve `drawRoundRect(16.dp)`-fejlen i `RestTimerBar` er 100 % produktionskode.

---

## R5-05 — `[VERIFICERET FUND]` Multiplikerede `collectAsStateWithLifecycle`-abonnementer pr. sæt-celle og 5 samtidigt komponerede `HorizontalPager`-sider på Today

1. **ID på observationen:** `R5-05` `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [WorkoutCalendarContent.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarContent.kt#L59) & [linje 155-159](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarContent.kt#L155-L159), [WorkoutSessionScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionScreen.kt#L142-L144) & [linje 306-310](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionScreen.kt#L306-L310), [ExerciseGridCard.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/ExerciseGridCard.kt#L172-L184), [WorkoutSetRowComponents.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSetRowComponents.kt#L201-L203) & [linje 526-542](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSetRowComponents.kt#L526-L542)
   - Inspicerede goldens: `workout-session-active-dark.png`, `workout-session-active-light.png`
3. **Beskrivelse af det eksisterende problem:**
   På appens mest benyttede skærm (`Today` / `WorkoutCalendarScreen`) sendes `activeInputFlow: StateFlow<ActiveInputTarget?>` hele vejen ned gennem composable-træet og collectes med `Flow.map { ... }.distinctUntilChanged().collectAsStateWithLifecycle()` inde i **hver enkelt blad-komponent**:
   - 1 gang i `WorkoutCalendarScreen` (`numpadOpen`)
   - 1 gang pr. side i `WorkoutSessionScreen` (`inputProjection`)
   - 1 gang i hvert udfoldet `ExerciseGridCard` (`activeSetFlow`)
   - 1 gang i hver `UnifiedSetRow` ([WorkoutSetRowComponents.kt:201-203](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSetRowComponents.kt#L201-L203))
   - **3 gange** i hver sæt-række — én i hver `SwipeAdjustCell` for hhv. KG, REPS og RPE ([WorkoutSetRowComponents.kt:526-536](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSetRowComponents.kt#L526-L536)).
   Ét enkelt udfoldet øvelseskort med 5 sæt opretter altså **21 separate `Flow`+coroutine+`LifecycleEventObserver`-instanser** alene til `activeInputFlow`. Samtidig sætter `HorizontalPager` i [WorkoutCalendarContent.kt:59,158](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarContent.kt#L59) `beyondViewportPageCount = 2`, hvilket tvinger Compose til at komponere og vedligeholde **5 komplette `WorkoutSessionScreen`-træer** (5 `LazyColumn`s, 5 `ReorderableLazyListState`s og op til 20+ side-effekter) i RAM samtidigt!
4. **Hvorfor det er et problem:**
   `collectAsStateWithLifecycle()` registrerer en Android `LifecycleEventObserver` og starter en coroutine pr. kald; at kalde det inde i listeelementer og tabeller er et dokumenteret Compose performance-antipattern, som giver dyr mount-tid når et øvelseskort foldes ud, og unødvendigt dispatch-arbejde på *hvert eneste tastetryk på `CustomNumpad`* (hvor `activeInputFlow` emitterer en ny værdi). Samtidig firdobler `beyondViewportPageCount = 2` offscreen-kompositionen, selvom `WorkoutSessionViewModel.preloadDates` allerede preloader `WorkoutPageState` i `pageCache` på IO/Default-tråde.
5. **Den anbefalede forbedring:**
   Hoist `activeInputFlow`-collection én eneste gang til `WorkoutCalendarScreen` / `ExerciseGridCard`, send primitive/immuteable parametre ned til den ene aktive række, og sænk `HorizontalPager`'s `beyondViewportPageCount` fra `2` til `1` (mens data-preloading i `pageCache` fortsat kan hente `±2` dage i baggrunden).
6. **Konkret løsningsforslag:**
   - Adskil data-preload-radius (`DATA_PRELOAD_DAYS = 2`) fra Compose UI-virtualisering (`beyondViewportPageCount = 1` eller `0`) i [WorkoutCalendarContent.kt:59,158](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarContent.kt#L158). Da `pageCache` allerede er varm i RAM, renderer nabosiden på <1 frame under swipe uden at holde 4 ekstra usynlige skærme komponeret permanent.
   - Collect `val activeInput by activeInputFlow.collectAsStateWithLifecycle()` én gang i det udfoldede `ExerciseGridCard` (eller skærmroden). Send kun `rowInput: ActiveInputTarget? = activeInput?.takeIf { it.setId == set.id }` ned til `UnifiedSetRow`! Dermed modtager alle *andre* rækker i kortet konstant `null` (0 ekstra recompositions ved numpad-tastetryk!), og kun den ene aktive række og dens aktive celle recomposer — med **0 flow-collectors og 0 `LifecycleObserver`s** i `UnifiedSetRow` og `SwipeAdjustCell`.
7. **Forventet effekt på brugeroplevelsen:**
   Øjeblikkelig, jank-fri udfoldning af øvelseskort med mange sæt, minimal frame-tid ved hurtige tastetryk på numpad og ~40 % lavere hukommelses- og kompositionsfodaftryk på Today-fanen.
8. **Prioritet:** `P1 – Høj`
9. **Eventuelle tekniske overvejelser:**
   Opdatér samtidig `contentType` på `WorkoutSessionScreen`'s `LazyColumn` (se `R5-17`), så udfoldede og kollapsede kort ikke genbruger hinandens composition-slots.

---

## R5-06 — `[VERIFICERET FUND]` Permanent `Modifier.hazeSource` på hele `TrainingProgramNavHost` optager offscreen GPU-lag selv når `BottomNavBar` er skjult eller ikke overlapper indhold

1. **ID på observationen:** `R5-06` `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [IronLogScaffold.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L301) & [linje 383-429](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L383-L429) & [linje 966-1039](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L966-L1039)
   - Inspicerede goldens: `nav-bottom-dark.png`, `nav-bottom-light.png`, `shell-progress-2x-dark.png`
3. **Beskrivelse af det eksisterende problem:**
   I [IronLogScaffold.kt:422-429](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L422-L429) er `.hazeSource(hazeState)` fast monteret på `TrainingProgramNavHost` i alle tilstande:
   - På `Today`-skærmen (`onLog == true`, [IronLogScaffold.kt:407-408](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L407-L408)) sættes `navPadding = innerPadding`, hvilket betyder at `TrainingProgramNavHost` klippes og stopper *over* `BottomNavBar`! Der tegnes 0 pixels indhold under `BottomNavBar` på `Today`, så `hazeEffect` slører intet underliggende indhold dér.
   - Endnu vigtigere er `showBottomBar == false` i langt størstedelen af de interaktions-tunge flows: når et øvelseskort er foldet ud på `Today` (inkl. under numpad-indtastning og `SetStatusShape`-animation), i hele `ProgramBuilder` når en dag er valgt, i `VolumeCockpit`, i `EditExercise`, i `ExerciseLibrary` selection-mode, på `PostSessionFlashScreen`, `AiExport`, `Settings` og `Backup`. Alligevel optager `.hazeSource(hazeState)` fortsat hele `NavHost` i et separat `GraphicsLayer` på hvert draw-pass.
   - Derudover bruger `BottomNavBar` ([IronLogScaffold.kt:972](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L972)) `BoxWithConstraints` (som fremtvinger `SubcomposeLayout`).
4. **Hvorfor det er et problem:**
   `Haze` omdirigerer hele kildetræets draw-pass gennem et offscreen `GraphicsLayer` (og laver blur-passes på API 31+ eller fallback på API 28–30). At betale offscreen GPU-layer-omkostningen for hele applikationen under aktiv træningslogning og graf-scrubbing, når bundbaren enten er helt skjult (`showBottomBar == false`) eller ikke har indhold under sig (`onLog == true`), koster GPU-fillrate og frame-budget uden nogen visuel gevinst.
5. **Den anbefalede forbedring:**
   Aktivér kun `hazeSource` / `hazeEffect` på de tre skærme og tilstande, hvor indhold faktisk ruller ind under en synlig `BottomNavBar` (`showBottomBar && !onLog`), og udskift `BoxWithConstraints` i `BottomNavBar` med vinduesbredde fra `LocalWindowInfo.current.containerSize.width` (eller `LocalConfiguration.current.screenWidthDp`).
6. **Konkret løsningsforslag:**
   - I [IronLogScaffold.kt:407-429](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L407-L429): Beregn `val useHaze = showBottomBar && !onLog`. Påhæft kun `.then(if (useHaze) Modifier.hazeSource(hazeState) else Modifier)` på `TrainingProgramNavHost`, og send `hazeState = hazeState.takeIf { useHaze }` til `BottomNavBar` (som allerede har en komplet, færdigkodet fallback-gren for `hazeState == null` på linje 1014 og 1037!).
   - I `BottomNavBar` ([IronLogScaffold.kt:972-999](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L972-L999)): Erstat `BoxWithConstraints` med `LocalWindowInfo.current.containerSize.width` så subcomposition elimineres helt i bundbaren.
7. **Forventet effekt på brugeroplevelsen:**
   Eliminerer et fuldskærms GPU-offscreen-layer under hele den aktive træningssession (`Today`), i `ProgramBuilder` og på alle underskærme, mens den elegante glas-effekt bevares 100 % når brugeren scroller lister under bundbaren på `Program`, `Exercises` og `Progress`.
8. **Prioritet:** `P1 – Høj`
9. **Eventuelle tekniske overvejelser:**
   Under `AnimatedVisibility`-udfadningen af `BottomNavBar` (~150–200 ms) skifter `BottomNavBar` pænt til `BottomNavOpaqueAlpha` (`0.96f`), eller `useHaze` kan bindes til `AnimatedVisibility`'s `transition.currentState || transition.targetState` så blur erstattes først når baren er helt ude af skærmen.

---

## R5-07 — `[VERIFICERET FUND]` Per-frame heap-allokeringer (`Path`, `Brush`, `Stroke`, `List<Offset>`) og `BoxWithConstraints` i `InteractiveExerciseChart` under 60–120 Hz touch-scrubbing

1. **ID på observationen:** `R5-07` `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [ExerciseDetailSheet.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/ExerciseDetailSheet.kt#L403-L558), [LogBodyweightSheet.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/LogBodyweightSheet.kt#L600-L720)
   - Inspicerede goldens: `exercise-detail-interactive-dark.png`
3. **Beskrivelse af det eksisterende problem:**
   I `InteractiveExerciseChart` ([ExerciseDetailSheet.kt:439-528](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/ExerciseDetailSheet.kt#L439-L528)) er hele linje- og areal-grafen kodet inde i en `Canvas { ... }`-blok omgivet af en `BoxWithConstraints`. Hver gang brugeren scrubber vandret med fingeren hen over grafen (`onHorizontalDrag` opdaterer `selectedIndex`), udløses både recomposition af `BoxWithConstraints`-subtræet og et nyt draw-pass hvor `Canvas`-blokken på **hver eneste frame** allokerer:
   - En ny `List<Offset>` (`fractions.mapIndexed`, linje 454)
   - To nye `Path()`-objekter (`fillPath` og `linePath` + `.drop(1)` sublister, linje 462 og 469)
   - Et nyt `Stroke(...)`-objekt (linje 473)
   - To nye `Brush.verticalGradient(...)` + `listOf(...)` (`lossBrush` og `upperBrush`, linje 479–492).
4. **Hvorfor det er et problem:**
   Selve grafkurven, punkterne og gradienterne ændrer sig **slet ikke** mens brugeren scrubber — det er kun den lodrette markørlinje, markørcirklen og tooltip-positionen (`selectedIndex`), der flytter sig! At genopbygge `Path`-buffere og `Shader`/`LinearGradient`-objekter på hver touch-frame skaber unødigt GC-pres og mikro-jank under fingeren på netop den interaktion i appen, der skal føles allermest responsiv.
5. **Den anbefalede forbedring:**
   Flyt al størrelses- og data-afhængig geometri (`chartOffsets`, `fillPath`, `linePath`, `Stroke`, `lossBrush`, `upperBrush`) ind i `Modifier.drawWithCache`, og udskift `BoxWithConstraints` med et custom `Layout` (eller `onSizeChanged` / `Modifier.layout`) til placering af scrub-tooltippen.
6. **Konkret løsningsforslag:**
   - Erstat `Canvas` med en `Spacer(Modifier.fillMaxSize().drawWithCache { ... })` (keyed via `remember(fractions, upperColor, neutralColor)` eller state-reads i cache-blokken): byg `chartOffsets`, `fillPath`, `linePath`, `stroke`, `lossBrush` og `upperBrush` én gang i `drawWithCache`-kroppen, og læs kun `val scrubIdx = selectedIndex` inde i `onDrawBehind { ... }`.
   - Erstat de to separate `.pointerInput(points)`-modifiers ([ExerciseDetailSheet.kt:410,418](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/ExerciseDetailSheet.kt#L410)) med én kombineret pointer-input eller hold begge uden `BoxWithConstraints`, og placér `Surface`-tooltippen via en 2-barns `Layout` der måler graf-boksen og placerer tooltippen direkte ved `chartOffsets[scrubIdx].x` i Layout-fasen.
7. **Forventet effekt på brugeroplevelsen:**
   0 heap-allokeringer pr. frame under graf-scrubbing og silkeblød 120 Hz respons med haptisk `TICK` fra punkt til punkt.
8. **Prioritet:** `P1 – Høj`
9. **Eventuelle tekniske overvejelser:**
   Samme `Modifier.drawWithCache`-mønster bør anvendes på sparklines (`ProgressScreenComponents.kt`) og kropsvægtens trendgraf i `LogBodyweightSheet.kt`, så alle custom grafer deler samme allokeringsfri tegnepipeline.

---

## R5-08 — `[VERIFICERET FUND]` To uforenelige Brand-picker sheets: `EditExerciseScreen` ignorerer brugerens egne brands fra databasen og påfører dobbelt `navigationBarsPadding`

1. **ID på observationen:** `R5-08` `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [BrandPickerBottomSheet.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/BrandPickerBottomSheet.kt#L100-L247), [EditExerciseScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt#L114-L118) & [linje 586-687](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt#L586-L687), [IronLogBottomSheet.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/IronLogBottomSheet.kt#L111-L116)
   - Inspicerede goldens: `brand-picker-dark.png`, `create-exercise-dark.png`
3. **Beskrivelse af det eksisterende problem:**
   Appen vedligeholder to helt forskellige brand-sheets med inkonsistent funktionalitet og datagrundlag:
   1. I Øvelsesbiblioteket viser `BrandPickerBottomSheet` (`brand-picker-dark.png`) søgefelt (`IronLogSheetSearchField`), databasedrevne varianter og en dedikeret `"+ Add brand"`-sektion.
   2. I `EditExerciseScreen` (`BrandSelector` -> `"Choose brand"`, [EditExerciseScreen.kt:628-686](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt#L628-L686)) vises derimod **kun** en statisk hardcodet liste på 10 `brandPresets` ([EditExerciseScreen.kt:114-118](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt#L114-L118): *Hammer Strength, Watson, Gym80, Technogym, Matrix, Eleiko, Nautilus, Life Fitness, Precor, Cybex*) samt et råt `IronLogTextField` (`"Custom brand name..."`) hvor hvert tastetryk muterer `selectedBrand` direkte uden søgefiltrering i listen! Brugerens **egne allerede oprettede brands i databasen** (fx *Panatta*, *Prime*, *Atlantis*, *Hoist*, *Rogue*) indlæses slet ikke i `"Choose brand"`.
   3. Desuden indsætter [EditExerciseScreen.kt:684](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt#L684) `Spacer(Modifier.navigationBarsPadding().height(8.dp))` *inde* i `IronLogBottomSheet`, som allerede i [IronLogBottomSheet.kt:114](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/IronLogBottomSheet.kt#L114) påfører `.navigationBarsPadding()` uden `.consumeWindowInsets(...)` — hvilket giver dobbelt system-bundinset.
4. **Hvorfor det er et problem:**
   Træner en løfter i et center med *Panatta*- eller *Prime*-maskiner, må de taste `"Panatta"` manuelt på hver eneste ny maskin-/kabeløvelse. Én enkelt stavefejl (`"Pannata"` vs. `"Panatta"`) splitter øvelser og historik i adskilte brand-rækker uden advarsel. Samtidig opleves to vidt forskellige interaktionsmodeller for "vælg brand" inden for samme domæne.
5. **Den anbefalede forbedring:**
   Udtræk en fælles, databasedrevet brand-kilde (`ExerciseRepository.observeDistinctBrands()` flettet med `brandPresets`, normaliseret via `brandDisplayName`) og saml brand-udvælgelse i ét konsistent sheet-mønster med søgefiltrering og ét-kliks `"Use \"<query>\""` til nye brands — og fjern det duplikerede `navigationBarsPadding()` (+ tilføj `consumeWindowInsets(WindowInsets.navigationBars)` i `IronLogBottomSheet`).
6. **Konkret løsningsforslag:**
   - Lad `EditExerciseViewModel` eksponere `availableBrands: ImmutableList<String>` = `(distinctDbBrands + brandPresets).distinctBy { brandDisplayName(it).lowercase() }.sorted()`.
   - Erstat den inline `Choose brand`-kode i `EditExerciseScreen` med en genbrugelig `BrandNamePickerSheet` (der deler søgefelt, liste-sektion og `"Add \"<query>\""`-række med `BrandPickerBottomSheet`): mens brugeren skriver `"Pan"` i `IronLogSheetSearchField`, filtreres listen straks til `"Panatta"`, og hvis intet eksisterende brand matcher eksakt, vises en klikbar række `+ Use "Panatta"` øverst.
   - I [IronLogBottomSheet.kt:114](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/IronLogBottomSheet.kt#L114): Tilføj `.consumeWindowInsets(WindowInsets.navigationBars)` efter `.navigationBarsPadding()`, og fjern `Modifier.navigationBarsPadding()` i [EditExerciseScreen.kt:684](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt#L684).
7. **Forventet effekt på brugeroplevelsen:**
   Brugerens egne maskinmærker huskes automatisk på tværs af hele appen, risikoen for stavefejls-dubletter forsvinder, og bundarket har korrekt højde og polstring.
8. **Prioritet:** `P1 – Høj`
9. **Eventuelle tekniske overvejelser:**
   Tilføj `contentType = { "brand_row" }` på begge brand-sheets' `LazyColumn`-items (se også `R5-17`).

---

## R5-09 — `[VERIFICERET FUND]` Manglende `CardDefaultBorder` på `ExerciseGridCard` og `GroupedCardItem` i Light Mode (samt død 24dp skygge-clip kode)

1. **ID på observationen:** `R5-09` `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [ExerciseGridCard.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/ExerciseGridCard.kt#L279-L287), [GroupedCardItem.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/GroupedCardItem.kt#L48-L86), [Theme.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt#L393-L400)
   - Inspicerede goldens: `workout-session-active-light.png`, `log-completed-readonly-light.png`, `exercise-library-light.png` vs. `program-list-populated-light.png`, `progress-screen-light.png`, `post-session-report-light.png`, `skeleton-workout-page-light.png`
3. **Beskrivelse af det eksisterende problem:**
   I [Theme.kt:393-400](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt#L393-L400) fastlægger designsystemet nul-skygge (`CardShadowElevation = 0.dp`) kombineret med `CardDefaultBorder` (`1.dp` `CardHairline` i Light Mode på hvide `#FFFFFF` kort mod den lysegrå `#F4F6F9` baggrund; `null` i Dark Mode). Denne regel følges af `IndustrialSectionCard`, `ProgressCard`, `StatTile`, `ExerciseSlotCard`, `BackupCard` og `WorkoutPageSkeleton`.
   Men to af appens allermest centrale kortkomponenter glemmer `CardDefaultBorder`:
   - `ExerciseGridCard` på Today ([ExerciseGridCard.kt:279-287](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/ExerciseGridCard.kt#L279-L287), tydeligt i `workout-session-active-light.png` og `log-completed-readonly-light.png`).
   - `GroupedCardItem` i Øvelsesbiblioteket ([GroupedCardItem.kt:81-85](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/GroupedCardItem.kt#L81-L85), tydeligt i `exercise-library-light.png`), som samtidig eksekverer 30 linjers custom `shadowShape` og `drawWithContent { clipRect(-24.dp...) }` på hver eneste række i biblioteket for at klippe en `CardShadowElevation` der altid er `0.dp`!
4. **Hvorfor det er et problem:**
   I Light Mode har `#FFFFFF` mod `#F4F6F9` et luminans-kontrastforhold på blot **`1.08:1`**! Uden `1.dp` `CardHairline` (`#D8DDE6`) flyder øvelseskortene på Today og i Øvelsesbiblioteket ud i baggrunden under lysstofrør i et træningscenter, og der opstår et synligt visuelt hop når `WorkoutPageSkeleton` (med `1.dp` kant i `skeleton-workout-page-light.png`) afløses af `ExerciseGridCard` (uden kant i `workout-session-active-light.png`). Samtidig betaler `GroupedCardItem` unødigt draw/shadow-overhead på hver række i `LazyColumn`.
5. **Den anbefalede forbedring:**
   Tilføj `border = CardDefaultBorder` på `ExerciseGridCard` og tegn en sammenhængende `1.dp` ydre `CardHairline`-kant i Light Mode på `GroupedCardItem` (kun top+sider på første række, sider på midterrækker, bund+sider på sidste række — præcis som `LedgerTile`), og fjern den døde `0.dp` skygge-klipningskode i `GroupedCardItem`.
6. **Konkret løsningsforslag:**
   - I [ExerciseGridCard.kt:282](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/ExerciseGridCard.kt#L282): Tilføj `border = CardDefaultBorder`.
   - I [GroupedCardItem.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/GroupedCardItem.kt): Fjern `shadowShape`, `.drawWithContent { clipRect(...) }` og `.shadow(CardShadowElevation, ...)`. Ved `!isDark` tegnes i en `Modifier.drawWithCache` en 1dp `CardHairline`-ramme langs gruppens ydre kontur (klippet ved rækkens top/bund på indre rækker, så gruppekortet fremstår som ét skarpt sammenhængende kort uden dobbelt-streger over `HorizontalDivider`).
7. **Forventet effekt på brugeroplevelsen:**
   100 % konsistent korthierarki i Light Mode på tværs af alle 4 bundfaner, langt bedre aflæselighed i stærkt omgivende lys og en slankere række-composable i Øvelsesbiblioteket.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   Opdaterer Light Mode-goldens for `workout-session-*`, `log-completed-readonly-light.png` og `exercise-library-*-light.png`; Dark Mode-pixels forbliver 100 % uændrede (`CardDefaultBorder == null` i Dark Mode).

---

## R5-10 — `[VERIFICERET FUND]` `"Working"`-indikator på `BackupScreen` renderes under folden i scroll-kolonnen og er usynlig under backup/restore

1. **ID på observationen:** `R5-10` `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [BackupScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/backup/BackupScreen.kt#L244-L384)
   - Inspicerede goldens: `log-backup-working-dark.png`, `restore-dialog-light.png`
3. **Beskrivelse af det eksisterende problem:**
   Når `uiState.isWorking == true` under backup-eksport, JSON-restore eller mappe-synkronisering, deaktiverer `BackupScreen` samtlige knapper på skærmen (`enabled = !uiState.isWorking`), og placerer `LoadingArea(modifier = Modifier.fillMaxWidth(), label = "Working")` som **sidste barn allernederst** i `Column(Modifier.verticalScroll(...))` efter alle tre store kort (*Back up*, *Restore*, *Automation*) i [BackupScreen.kt:380-382](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/backup/BackupScreen.kt#L380-L382). Som det ses direkte i `log-backup-working-dark.png`, rager kun **2 blå pixels** af toppen af spinneren op ved skærmens allernederste kant — resten af spinneren og teksten `"Working"` ligger offscreen under folden!
4. **Hvorfor det er et problem:**
   Brugeren har netop trykket `"Back up now"` (øverst på skærmen!) eller bekræftet `"Restore"` i dialogen (som erstatter al træningsdata på telefonen). Når dialogen lukker, ser brugeren kun tre grå, låste kort uden synlig fremdriftsindikator i viewporten, hvilket ved store historikker giver indtryk af, at appen er hængt, og øger risikoen for at brugeren tvangslukker appen midt i en database-gendannelse.
5. **Den anbefalede forbedring:**
   Flyt arbejdsindikatoren op i den altid synlige `topBar` (via samme icke-hoppende `AnimatedVisibility` + `LinearProgressIndicator` som på `ProgressScreen` og `AiExportScreen`) og/eller vis en inline spinner + aktiv statuslabel direkte inde i den knap/sektion der arbejder, kombineret med en `BackHandler(enabled = uiState.isWorking) {}`-spærring under aktiv restore.
6. **Konkret løsningsforslag:**
   - I [BackupScreen.kt:236-242](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/backup/BackupScreen.kt#L236-L242): Pak `CompactIndustrialTopBar` i en `Column` med `AnimatedVisibility(visible = uiState.isWorking) { LinearProgressIndicator(Modifier.fillMaxWidth()) }`, præcis som i [ProgressScreen.kt:176-190](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/ProgressScreen.kt#L176-L190).
   - Tilføj `BackHandler(enabled = uiState.isWorking) { /* Bloker utilsigtet exit midt i DB-restore */ }` samt en kort forklarende statuslinje i det aktive kort (`"Backing up…"` / `"Restoring database…"`), og fjern den skjulte bund-`LoadingArea` på linje 380–382.
7. **Forventet effekt på brugeroplevelsen:**
   Umiddelbar, tydelig visuel tryghed i øjenhøjde under kritiske dataoperationer og beskyttelse mod utilsigtet Tilbage-navigation midt i en gendannelse.
8. **Prioritet:** `P1 – Høj`
9. **Eventuelle tekniske overvejelser:**
   Hvis `BackupViewModel` skelner mellem `WorkingOperation.BACKUP` og `WorkingOperation.RESTORE` i `BackupUiState`, kan netop den berørte knap (`"Back up now"` vs. `"Restore from file"`) vise `CircularProgressIndicator(size = 20.dp)` på samme måde som `"Save exercise"` i [EditExerciseScreen.kt:357-363](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt#L357-L363).

---

## R5-11 — `[VERIFICERET FUND]` 5 rå `AlertDialog`s og 4 duplikerede `DatePickerDialog`s uden om designsystemet med Light-Mode farvefejl og inkonsistent tekstinput-adfærd

1. **ID på observationen:** `R5-11` `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [ProgramBuilderDayTabs.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderDayTabs.kt#L547-L604), [TrainingProgramListScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/TrainingProgramListScreen.kt#L412-L488), [EditExerciseScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt#L522-L582), [ProgramBuilderGridAndSheets.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderGridAndSheets.kt#L53-L129), [VolumeCockpitPanels.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/VolumeCockpitPanels.kt#L87-L204), [WorkoutCalendarContent.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarContent.kt#L388-L461), [LogBodyweightSheet.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/LogBodyweightSheet.kt#L414-L485), `CustomDateRangeSheet.kt:167,212`
   - Inspicerede goldens: `volume-target-calculation-dark.png`, `volume-target-calculation-light.png`, `restore-dialog-light.png`, `post-session-finish-confirm-dark.png`, `custom-date-range-dark.png`
3. **Beskrivelse af det eksisterende problem:**
   Mens 23 bekræftelsesdialoger bruger den fælles `IronLogConfirmDialog` (`height = SecondaryActionHeight`, `shape = PillShape`, `containerColor = DialogContainer`), er **5 rå `AlertDialog`s** og **4 rå `DatePickerDialog`s** håndkodet lokalt med direkte fejl og indbyrdes afvigelser:
   - **`RenameDayDialog` vs. `RenameProgramDialog` (duplikeret formular med 4 afvigelser):**
     1. `RenameDayDialog` ([ProgramBuilderDayTabs.kt:568](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderDayTabs.kt#L568)) hardcoder `containerColor = MaterialTheme.colorScheme.surfaceContainerHigh` (grå `#E8ECF2` i Light Mode!) i stedet for `DialogContainer` (hvid `#FFFFFF` i Light Mode).
     2. `RenameProgramDialog` starter med hele navnet markeret via `TextFieldValue(selection = TextRange(0, len))`, mens `RenameDayDialog` bruger rå `String`, så markøren placeres ved indeks `0` *foran* `"Day 1"`.
     3. `RenameProgramDialog` sætter `enabled = canConfirm` på `"Rename"`, mens `RenameDayDialog` lader `"Save"` stå visuelt aktiv ved tomt felt og blot svigter lydløst ved klik.
     4. Begge glemmer `height = SecondaryActionHeight, shape = PillShape` fra `IronLogConfirmDialog`, så deres knapper bliver `56.dp` høje med `12.dp` hjørner i stedet for `48.dp` piller (samme knap-højde/shape-afvigelse gælder `BackoffSetsInfoDialog` og `TargetCalculationInfoDialog`!).
   - **`BrandChangeDialog` ([EditExerciseScreen.kt:567](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt#L567)):** Bruger en rå M3 `TextButton("Cancel")` i blå primærfarve uden ramme i stedet for `IronLogTertiaryButton`.
   - **4 `DatePickerDialog`s:** Duplikerer hver ~25 linjer `Configuration(configuration).apply { setLocale(Locale.ENGLISH) }` + dobbelt `CompositionLocalProvider`, og styler knapperne uens (`IronLogPrimaryButton("Jump")` + tonal `IronLogTertiaryButton` i `WorkoutCalendarContent.kt` vs. rå M3 `TextButton("OK")` / `TextButton("Cancel")` i `LogBodyweightSheet.kt:444-473`).
4. **Hvorfor det er et problem:**
   Duplikeringen har allerede ført til konkrete UI-fejl (forkert dialogbaggrund i Light Mode, manglende disabled-tilstand, forkert cursor-placering, tre forskellige knapformer i dialoger) og gør vedligeholdelse unødigt dyr.
5. **Den anbefalede forbedring:**
   Udvid dialog-familien i `ui/components/` med tre små, stramt definerede byggeklodser ved siden af `IronLogConfirmDialog`: `IronLogTextInputDialog`, `IronLogInfoDialog` (med slot `content: @Composable ColumnScope.() -> Unit` og `DialogIcon`) og `IronLogDatePickerDialog`.
6. **Konkret løsningsforslag:**
   - **`IronLogTextInputDialog`:** Ejer `DialogShape`, `DialogContainer`, `FocusRequester`, `TextFieldValue` med initial fuld tekstmarkering, `enabled = value.text.isNotBlank()` på `IronLogPrimaryButton(height = SecondaryActionHeight, shape = PillShape)` og `IronLogTertiaryButton("Cancel")`. Erstatter både `RenameProgramDialog` og `RenameDayDialog`.
   - **`IronLogInfoDialog`:** Genbruger `DialogIcon` fra `IronLogConfirmDialog.kt` (som i dag er duplikeret linje-for-linje i [VolumeCockpitPanels.kt:106-119](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/VolumeCockpitPanels.kt#L106-L119)) og `SecondaryActionHeight` + `PillShape` på `"Got it"`. Erstatter `BackoffSetsInfoDialog` og `TargetCalculationInfoDialog`.
   - **`IronLogDatePickerDialog`:** Kapsler den dobbelte `CompositionLocalProvider` for `Locale.ENGLISH` og ensretter `DialogShape`, `DialogContainer` og knapperne på tværs af alle 4 datovælgere.
7. **Forventet effekt på brugeroplevelsen:**
   Ensartet visuel finish i både lyst og mørkt tema, hurtig et-grebs omdøbning med forudmarkeret tekst på både programmer og dage, og ~180 linjer mindre duplikeret UI-kode.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   `BrandChangeDialog` (3 vertikale handlingsvalg) kan enten bygges som en 3-knaps overload eller blot skifte sin nederste `TextButton` ud med `IronLogTertiaryButton` for visuel paritet.

---

## R5-12 — `[VERIFICERET FUND]` `SettingsScreen` afviger fra designsystemets komponenter og tokens (`14.dp` kort, ad-hoc `ThemeModeSelector`, rå `DropdownMenu` uden custom hvile, manglende `Scaffold` og fastlåst footer)

1. **ID på observationen:** `R5-12` `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [SettingsScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/settings/SettingsScreen.kt#L81-L246) & [linje 305-443](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/settings/SettingsScreen.kt#L305-L443), [Theme.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt#L292-L305)
   - Inspicerede goldens: `settings-light.png`, `settings-dark.png`
3. **Beskrivelse af det eksisterende problem:**
   `SettingsScreen` fremstår arkitektonisk som en isoleret ø, der genskaber sine egne varianter af komponenter, som resten af appen allerede har standardiseret:
   1. **Uautoriseret `14.dp` radius:** `SettingsCard` ([SettingsScreen.kt:309](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/settings/SettingsScreen.kt#L309)) bruger `RoundedCornerShape(14.dp)` uden om designsystemets 5 radietrin (`8, 12, 16, 28, 999` i [Theme.kt:292](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt#L292)).
   2. **Ad-hoc `ThemeModeSelector`:** [SettingsScreen.kt:318-387](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/settings/SettingsScreen.kt#L318-L387) bygger 3 separate kasser med `1.dp` `outline` og et indskudt flueben (som får labelteksten til at hoppe horisontalt ved valg, jf. `settings-light.png` vs. `settings-dark.png`), i stedet for appens fælles `IronLogSegmentedControl` (brugt på `ProgressScreen`, `AiExportScreen`, `BackupScreen` og `ExerciseDetailSheet`).
   3. **Rå M3 `DropdownMenu` uden Custom-mulighed:** `RestValuePicker` ([SettingsScreen.kt:416](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/settings/SettingsScreen.kt#L416)) bruger en rå Material 3 `DropdownMenu` i stedet for `IronLogOverflowMenu` (mangler dermed `SheetSectionShape`, `MenuBorder` i lyst tema og `surfaceContainerHighest` i mørkt tema), og tilbyder kun de 7 faste `RestTimePresets` — uden den `"Custom"`-stepper (`15s..600s`), som `RestTimerBar` har i [ScaffoldBars.kt:543-612](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/ScaffoldBars.kt#L543-L612)!
   4. **Manglende `Scaffold` og permanent fastlåst `"closed test"`-footer:** `SettingsScreen` er den eneste rute uden `Scaffold`, og placerer versionslinjen `"IronLog 1.0 (1) · closed test"` ([SettingsScreen.kt:231-245](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/settings/SettingsScreen.kt#L231-L245)) som en **sticky bundbar** uden for `.verticalScroll()`, så den permanent stjæler ~56dp skærmhøjde (endnu mere ved `2.0×` skrift).
4. **Hvorfor det er et problem:**
   Brugeren møder et andet formsprog i Settings end i resten af appen (inkl. i `BackupScreen` ét klik længere inde!), kan ikke indstille en brugerdefineret standard-hviletid (fx `3:30` eller `1:45`) i Settings, og mister værdifuld vertikal scrollplads til en statisk versionsfodnote.
5. **Den anbefalede forbedring:**
   Pak `SettingsScreen` i `Scaffold`, udskift `SettingsCard` med `CardShape` (`16.dp`) + `CardDefaultBorder`, erstat `ThemeModeSelector` med `IronLogSegmentedControl`, erstat den rå `DropdownMenu` med en delt `RestIntervalMenu` (baseret på `IronLogOverflowMenu` inkl. `Custom`-stepperen fra `ScaffoldBars.kt`), og flyt versionsfodnoten ind som sidste element *inde* i den scrollbare kolonne (uden `"· closed test"` i release-builds).
6. **Konkret løsningsforslag:**
   - Udtræk preset- + custom-stepper-indholdet fra `RestTimerActions` ([ScaffoldBars.kt:506-613](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/ScaffoldBars.kt#L506-L613)) til en genbrugelig `RestDurationOverflowMenu(expanded, selectedSeconds, onSelect, onDismiss)` i `ui/components/RestTimePresets.kt`, og brug den i både `RestTimerBar`, `SettingsScreen`, `ExerciseGridCard` og `ProgramBuilderExerciseCard`!
   - Udskift `ThemeModeSelector` med `IronLogSegmentedControl(items = ThemeMode.entries, selected = state.themeMode, onSelect = viewModel::setThemeMode, label = { it.label }, equalWidth = true)`.
   - Gør versionsfodnoten afhængig af `BuildConfig.DEBUG` (eller fjern `" · closed test"` i produktion) og læg den nederst inde i scroll-containeren.
7. **Forventet effekt på brugeroplevelsen:**
   Visuel helhed mellem Settings, Backup og resten af appen, mulighed for valgfri standard-hviletid i 15-sekunders trin overalt, og mere luft i scroll-området.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   Opdaterer `settings-dark.png` og `settings-light.png` goldens.

---

## R5-13 — `[VERIFICERET FUND]` `VolumeCockpitScreen` monteret via tidligt `return` i `ProgramBuilderScreen` nulstiller scroll-position, lækker `BottomNavBar` og blokerer navigationstransitions

1. **ID på observationen:** `R5-13` `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [ProgramBuilderScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt#L173-L187), [IronLogScaffold.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L203-L207) & [linje 552-568](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L552-L568), [TrainingProgramNavHost.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/TrainingProgramNavHost.kt#L40-L44)
   - Inspicerede goldens: `volume-cockpit-dark.png`, `volume-cockpit-light.png`, `program-builder-dark.png`
3. **Beskrivelse af det eksisterende problem:**
   `VolumeCockpitScreen` er en fuldskærmsside med tilbagepil (`< Volume cockpit`), men er ikke modelleret som en `@Serializable` rute i `Screen.kt` / `TrainingProgramNavHost.kt`. I stedet renderes den via et boolean-flag og et tidligt `return` midt i `ProgramBuilderScreen` ([ProgramBuilderScreen.kt:173-187](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt#L173-L187)). Dette skaber tre arkitektoniske og oplevelsesmæssige problemer:
   1. **Tab af scroll-state og UI-tilstand:** Når `uiState.showVolumeCockpit` bliver `true`, rammer funktionen `return` på linje 186, hvilket **afmonterer hele `ProgramBuilderContent`** (inkl. `val listState = rememberLazyListState()` på linje 361 og `snackbarEvent`-collectoren på linje 232). Når brugeren går tilbage fra Volume Cockpit, starter Program Builder altid oppe fra toppen.
   2. **Læk af `BottomNavBar`:** `IronLogScaffold` skjuler kun bundnavigationen på `ProgramOverview`, når `expandedDayId != null` ([IronLogScaffold.kt:204](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L204)). Hvis brugeren har kollapset den aktive dag (`toggleDayExpanded` sætter `expandedDayId = null`, [ProgramBuilderViewModel.kt:1083](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderViewModel.kt#L1083)) og åbner Volume Cockpit, tegnes `BottomNavBar` hen over Volume Cockpit!
   3. **Ingen skærm- eller Predictive Back-transitions:** Hverken skiftet til `VolumeCockpitScreen` (hårdt øjeblikkeligt klip) eller ruterne i `TrainingProgramNavHost` ([TrainingProgramNavHost.kt:40-44](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/TrainingProgramNavHost.kt#L40-L44), som bruger Navigation Composes standard 700ms crossfade uden retningsbestemt hierarki) har rumlige M3 shared-axis overgange mellom rod-faner og underskærme.
4. **Hvorfor det er et problem:**
   Når man finjusterer volumen i et program med 8–10 øvelser, hopper man ofte frem og tilbage mellem øvelseslisten og Volume Cockpit. At miste sin scrollposition hver gang og få øjeblikkelige klip uden rumlig retning bryder den mentale model af overordnet/underordnet skærm og afskærer Android 14/15's system-Predictive-Back-preview.
5. **Den anbefalede forbedring:**
   Gør `Screen.VolumeCockpit(programId: Long)` til en ægte destination i `TrainingProgramNavHost` (der deler `ProgramBuilderViewModel` scoped til `navController.getBackStackEntry<Screen.ProgramOverview>()`), tilføj den i `bottomNavHiddenScreens`, og definér retningsbestemte, hurtige M3 transitions (som respekterer `motionEnabled()`) på `TrainingProgramNavHost`.
6. **Konkret løsningsforslag:**
   - Tilføj `@Serializable data class VolumeCockpit(val programId: Long) : Screen()` i `Screen.kt` og tilføj `Screen.VolumeCockpit::class` til `bottomNavHiddenScreens` i `IronLogScaffold.kt:546`.
   - I `TrainingProgramNavHost`: Scope `ProgramBuilderViewModel` til `ProgramOverview`'s `NavBackStackEntry` på `composable<Screen.VolumeCockpit>`, så `ProgramBuilderContent` forbliver i `NavHost`'s back-stack med bevaret `LazyListState`!
   - Konfigurér `NavHost` med M3 transitions styret af `motionEnabled()`: hurtig `fadeIn(tween(150))` mellem de 4 bundfaner, og horisontal shared-axis (`slideIntoContainer(TowardsStart, SpatialFastSpring)` + `fadeIn` / modsat ved `popExitTransition`) for push-underskærme (`ProgramOverview`, `VolumeCockpit`, `EditExercise`, `AiExport`, `Settings`, `Backup`).
7. **Forventet effekt på brugeroplevelsen:**
   Bevaret scrollposition i Program Builder, konsistent fuldskærmsvisning i Volume Cockpit, understøttelse af Android Predictive Back-gestus og markant mere sammenhængende rumlig navigation i hele appen.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   Når `motionEnabled() == false` (inkl. i `LocalInspectionMode` og ved `ANIMATOR_DURATION_SCALE == 0f`), returnerer `NavHost` `EnterTransition.None` / `ExitTransition.None`, så eksisterende UI-tests kører uden animationsventetid.

---

## R5-14 — `[VERIFICERET FUND]` Fragil tvær-skærm resultatoverførsel via 8 utypede `SavedStateHandle`-strengnøgler, 3-sekunders `snapshotFlow`-polling og død `View.findNavController()`-kode

1. **ID på observationen:** `R5-14` `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [TrainingProgramNavHost.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/TrainingProgramNavHost.kt#L50-L71) & [linje 188-235](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/TrainingProgramNavHost.kt#L188-L235), [WorkoutCalendarScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarScreen.kt#L355-L370), [ProgramBuilderScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt#L143-L171), [ExerciseLibraryScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/ExerciseLibraryScreen.kt#L103-L134), [EditExerciseScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt#L141-L171), [AiExportViewModel.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportViewModel.kt#L125-L135)
   - Inspicerede goldens: `exercise-library-dark.png`, `create-exercise-dark.png`
3. **Beskrivelse af det eksisterende problem:**
   Selvom ruterne i `Screen.kt` bruger type-safe `@Serializable` navigation, kommunikerer skærmene returværdier via **8 spredte, rå `SavedStateHandle`-strengliteraler** (`"selected_exercises"`, `"selected_exercises_date"`, `"saved_exercise_name"`, `"created_exercise_id"`, `"deleted_exercise_id"`, `"deleted_exercise_name"`, `"autosaved_program_id"`, `"expanded_day_id"`), samt `savedStateHandle.get<LongArray>("keyLiftIds")` i [AiExportViewModel.kt:125](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportViewModel.kt#L125) i stedet for `savedStateHandle.toRoute<Screen.AiExport>()`.
   - På Today ([WorkoutCalendarScreen.kt:355-369](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarScreen.kt#L355-L369)) returnerer `EditExerciseScreen` kun *navnet* (`"saved_exercise_name"`) til `TrainingProgramNavHost`, hvorefter `WorkoutCalendarScreen` starter et `withTimeoutOrNull(3_000L) { snapshotFlow { exercisePickerState.results }.first { pickerIdForSavedName(it, name) != null } }` for at gætte den nyoprettede øvelses ID ud fra dens navn — til trods for at `EditExerciseScreen` på linje 154 *allerede har det eksakte `savedExerciseId: Long`*!
   - Både `ExerciseLibraryScreen` ([linje 104-110](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/ExerciseLibraryScreen.kt#L104-L110)) og `EditExerciseScreen` ([linje 142-148](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt#L142-L148)) sender `NavController` helt ind i skærm-composablen og har en `LocalView.current.findNavController()` fallback i `try/catch`, som altid kaster exception i en ren Compose `NavHost` (da `NavHost` ikke sætter en View-tag NavController på `AndroidComposeView`).
4. **Hvorfor det er et problem:**
   Navnebaseret matchning efter oprettelse er sårbar over for øvelser med samme navn men forskelligt udstyr/brand (fx `"Chest Press"` på *Hammer Strength* vs. *Technogym*), 3-sekunders timeout-polling i UI-laget er skrøbeligt ved langsom disk-I/O eller konfiguration-skift, og læk af `NavController` ind i skærm-composables kobler UI-fladerne stramt til navigationsgrafen (hvilket bryder ren state-hoisting jf. `compose-state-and-effects`).
5. **Den anbefalede forbedring:**
    Indfør en type-safe `NavResultKey<T>`-kontrakt i `nav/` (med `Parcelable`/`@Serializable` resultatobjekter som `CreatedExerciseResult(id: Long, name: String)` og `DeletedExerciseResult(id: Long, name: String)`), lad `TrainingProgramNavHost` eje al `SavedStateHandle`-læsning/skrivning, brug `savedStateHandle.toRoute<Screen.AiExport>()` i `AiExportViewModel`, og fjern `NavController`-parametrene samt `view.findNavController()` fra alle skærm-composables.
6. **Konkret løsningsforslag:**
   - Opret `nav/NavResults.kt` med typede hjælpefunktioner `NavBackStackEntry.setNavResult(key, value)` og `@Composable fun <T> ObserveNavResult(entry, key, onResult: (T) -> Unit)`, så ingen skærm kender strengnøgler eller `NavController`.
   - Returnér `CreatedExerciseResult(id = savedId, name = name)` fra `EditExerciseScreen`'s `onSaved: (id: Long, name: String) -> Unit`-callback i `TrainingProgramNavHost.kt:228`, så `WorkoutCalendarScreen` kan vælge `id` deterministisk uden `withTimeoutOrNull(3_000L)` navnesøgning.
   - I [AiExportViewModel.kt:125](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportViewModel.kt#L125): Brug `val route = savedStateHandle.toRoute<Screen.AiExport>()` direkte, så omdøbning af felter på `Screen.AiExport` fanges på kompileringstid i stedet for at fejle lydløst på runtime.
7. **Forventet effekt på brugeroplevelsen:**
   100 % deterministisk auto-valg af nyoprettede øvelser (også når flere udstyrsvarianter deler navn) uden risiko for 3-sekunders timeout-svigt.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   Ved fjernelse af `navController`-parameteren fra `ProgramBuilderScreen`, `ExerciseLibraryScreen` og `EditExerciseScreen` bliver alle tre skærme rent callback- og state-drevne og væsentligt lettere at teste i isolerede Compose/Roborazzi-tests.

---

## R5-15 — `[SANDSYNLIG RISIKO]` Uovervåget opstarts-seeding i `MyMenuApp.onCreate()` uden samlet transaktion eller readiness-signal kan give koldstarts-race på førstegangsbrug

1. **ID på observationen:** `R5-15` `[SANDSYNLIG RISIKO]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [MyMenuApp.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/MyMenuApp/MyMenuApp.kt#L25-L34), [DataSeeder.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/data/seed/DataSeeder.kt#L17-L31), [WorkoutCalendarScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarScreen.kt#L329-L331)
   - Inspicerede goldens: `workout-calendar-no-program-dark.png`, `program-list-empty-dark.png`
3. **Beskrivelse af det eksisterende problem:**
   I `MyMenuApp.onCreate()` ([MyMenuApp.kt:25-33](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/MyMenuApp/MyMenuApp.kt#L25-L33)) startes en fritstående, uovervåget `CoroutineScope(SupervisorJob() + ioDispatcher).launch { dataSeeder.get().seedDatabaseIfEmpty() }`, uden at nogen ViewModel eller UI-gate kender seedingens status. I `DataSeeder.seedDatabaseIfEmpty()` ([DataSeeder.kt:20-30](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/data/seed/DataSeeder.kt#L20-L30)):
   1. Seedes hele øvelseskataloget først.
   2. Derefter itereres `ProgramSeedData.allPreMadePrograms.forEach { (program, daysWithSlots) -> programRepository.saveFullProgram(program, daysWithSlots) }` sekventielt ét program ad gangen uden en omkransende `db.withTransaction { ... }`.
   3. Imens åbner `MainActivity` straks `WorkoutCalendarScreen` (og hvis brugeren straks trykker `"Pick a program"` eller `"Exercises"` på en mellemklasse-enhed under første koldstart), kan Room-flows nå at emittere en tom liste (`"No programs created"` / tom øvelsesliste) eller programmer der drypper ind ét efter ét — og fejler/dræbes processen midt i `forEach`-løkken før `prefs.markDataSeeded()`, er `allPrograms` ikke længere `isEmpty()` ved næste opstart ([DataSeeder.kt:25](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/data/seed/DataSeeder.kt#L25)), så de resterende starter-programmer **aldrig** bliver seedet!
4. **Hvorfor det er et problem:**
   Første opstart efter installation er brugerens vigtigste førstehåndsindtryk. Icke-atomar seeding kombineret med konkurrerende Room-læsninger ved koldstart risikerer visuelt flimmer (tom tilstand -> pludselige kort) eller et permanent halvt seedet programkatalog ved afbrudt koldstart.
5. **Den anbefalede forbedring:**
   Pak hele `seedDatabaseIfEmpty()` i én atomar Room `db.withTransaction { ... }` og eksponér en `StateFlow<SeedState>` (`Idle/Ready` for eksisterende brugere på <1 ms, `Seeding` -> `Ready` på frisk installation) på `DataSeeder`, som `TrainingProgramListViewModel`, `ExerciseLibraryViewModel` og `WorkoutSessionViewModel` afventer i deres `isLoading`-fase før tom-tilstand vises.
6. **Konkret løsningsforslag:**
   - Injicér `AppDatabase` (eller en `SeedTransactionRunner`) i `DataSeeder` og kør både `seedExercises` og alle `saveFullProgram`-kald i én enkelt `withTransaction`-blok: enten committes samtlige øvelser og alle præ-lavede programmer samlet (én enkelt Room invalidation-puls!), eller også rulles alt tilbage så næste opstart seeder rent.
   - Eksponér `val isReady: StateFlow<Boolean>` på `DataSeeder`; lad ViewModels holde `isLoading = true` (så skærmens skeleton vises roligt i de ~80–150 ms første gang) indtil `dataSeeder.isReady.first { it }`.
7. **Forventet effekt på brugeroplevelsen:**
   Fløjlsblød, flimmerfri førstegangsopstart uden falske `"No programs created"`-blink og med 100 % garanti mod halvt seedede databaser.
8. **Prioritet:** `P1 – Høj`
9. **Eventuelle tekniske overvejelser:**
   At samle `allPreMadePrograms` i én SQLite-transaktion reducerer samtidig disk-fsyncs ved første koldstart markant og gør dermed selve opstarten hurtigere.

---

## R5-16 — `[VERIFICERET FUND]` Statiske wireframe-skeletons med `1.dp` rammer på alle tekstbokse i Dark Mode giver "border-flash" og mangler oplevet fremdrift

1. **ID på observationen:** `R5-16` `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [Skeleton.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/Skeleton.kt#L56-L88) & [linje 117-561](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/Skeleton.kt#L117-L561), [ProgressScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/ProgressScreen.kt#L156-L209), [TrainingProgramListScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/TrainingProgramListScreen.kt#L286-L292), [ExerciseLibraryScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/ExerciseLibraryScreen.kt#L353-L355)
   - Inspicerede goldens: `skeleton-workout-page-dark.png`, `skeleton-workout-page-light.png`, `skeleton-program-list-dark.png`
3. **Beskrivelse af det eksisterende problem:**
   Alle 5 skærm-skeletons i [Skeleton.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/Skeleton.kt) har tre visuelle og oplevelsesmæssige svagheder:
   1. **Wireframe-rammer på indre tekstlinjer og i Dark Mode:** `SkeletonBox` ([linje 60-70](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/Skeleton.kt#L60-L70)) og `SkeletonCard` ([linje 73-88](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/Skeleton.kt#L73-L88)) påfører altid `.cardBorder(shape)` (`1.dp` `CardBorder`) på både ydre kort og **hver eneste indre tekstlinje, pille og cirkel** — også i Dark Mode, hvor de rigtige kort ikke har nogen ramme (`CardDefaultBorder == null`). I `skeleton-workout-page-dark.png` og `skeleton-program-list-dark.png` ser det ud som et teknisk wireframe-skema, og ved skift til rigtigt indhold blinker alle `1.dp`-rammer pludseligt væk.
   2. **100 % statisk uden puls/shimmer:** Selv når `motionEnabled() == true`, har skeletons ingen subtil alpha-puls, så en langsom DB-/beregningsindlæsning ligner en frosset skærm.
   3. **Inkonsistent indblænding og hårdt klip:** Kun `ProgressScreen` venter `300ms` før skeleton vises ([ProgressScreen.kt:159](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/ProgressScreen.kt#L159)), mens `TrainingProgramListScreen`, `ExerciseLibraryScreen` (endda under 300ms søge-debounce!) og `VolumeCockpitScreen` klipper direkte med `if (isLoading)` uden forsinkelsestærskel og uden `Crossfade` til indholdet (kun `WorkoutCalendarContent` har `AnimatedContent`).
4. **Hvorfor det er et problem:**
   Når en lokal SQLite-forespørgsel tager 25–60 ms, giver øjeblikkelig visning af et rammetungt skeleton uden `150ms` delay-tærskel et kort, forstyrrende flash, som får en lynhurtig offline-app til at *føles langsommere* end den faktisk er! Og når en tung beregning tager >300 ms, giver et helt dødt, statisk skeleton ingen indikation af aktivt arbejde.
5. **Den anbefalede forbedring:**
   Fjern `.cardBorder` fra alle indre `SkeletonBox`-elementer, brug `CardDefaultBorder` (kun kant i Light Mode!) på `SkeletonCard`, tilføj en fælles draw-fase alpha-puls (`graphicsLayer { alpha = pulseAlpha }`, styret af `motionEnabled()`), og indfør en fælles `DelayedSkeletonContent(isLoading, delayMs = 150L)`-wrapper med hurtig `150ms` fade-overgang på tværs af listerne (undtagen i søge-debounce i `ExerciseLibraryScreen`, hvor forrige liste bør blive stående dæmpet fremfor at blinke til skeleton ved hvert tastetryk!).
6. **Konkret løsningsforslag:**
   - I [Skeleton.kt:60-88](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/Skeleton.kt#L60-L88): Fjern `.cardBorder(shape)` fra `SkeletonBox`, og lad `SkeletonCard` bruge `CardDefaultBorder` så kortskelettets ydre kontur matcher `IndustrialSectionCard` 1:1 i begge temaer.
   - Hoist én enkelt `rememberSkeletonPulseAlpha(): State<Float>` (1.0f -> 0.55f over 900ms når `motionEnabled()`, ellers konstant `1f` — så Roborazzi-goldens med `LocalInspectionMode` / `motionEnabled == false` forbliver 100 % deterministiske!) på roden af hvert `*Skeleton`-composable via én enkelt `.graphicsLayer { alpha = pulse.value }` (0 recompositions under animationen!).
   - I `ExerciseLibraryScreen`: Behold de eksisterende grupperede rækker på skærmen under 300ms søge-debounce i stedet for at erstatte hele listen med `ExerciseListSkeleton` mellem hvert bogstav brugeren taster!
7. **Forventet effekt på brugeroplevelsen:**
   Markant højere oplevet hastighed (ingen skeleton-flash på <150 ms lokale læsninger og ingen flimrende liste mens man skriver i søgefeltet) samt en rolig, moderne overgang uden ramme-blink når indholdet vises.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   Fordi `motionEnabled()` returnerer `false` i previews/inspicering, er en `graphicsLayer`-baseret puls 100 % stabil i screenshot-tests.

---

## R5-17 — `[VERIFICERET FUND]` Systematiske huller i `LazyColumn`/`LazyRow` `key`- og `contentType`-disciplin samt unødvendig virtualisering af små formularer

1. **ID på observationen:** `R5-17` `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [WorkoutSessionScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionScreen.kt#L306-L310), [ProgressScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/ProgressScreen.kt#L260-L323), [AiExportScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportScreen.kt#L405-L498), [EditExerciseScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt#L385-L511) & [linje 648-683](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt#L648-L683), [ProgramBuilderDayTabs.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderDayTabs.kt#L163), [BrandPickerBottomSheet.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/BrandPickerBottomSheet.kt#L188-L220)
   - Inspicerede goldens: `workout-session-active-dark.png`, `progress-screen-dark.png`, `ai-coach-studio-export-dark.png`, `brand-picker-dark.png`, `create-exercise-dark.png`
3. **Beskrivelse af det eksisterende problem:**
   En systematisk gennemgang af samtlige virtualiserede lazy-containere mod Compose lazy-layout-reglerne afslører tre konkrete mønstre:
   1. **Forkert delt `contentType` på strukturelt forskellige kort på Today:** I [WorkoutSessionScreen.kt:309](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionScreen.kt#L309) har alle øvelseskort `contentType = { _, _ -> "exercise_card" }`, selvom et kollapset kort er en flad `64.dp` række og et udfoldet kort rummer et helt sæt-gitter med `UnifiedSetRow`, `SwipeAdjustCell` og `SetStatusShape`. Samme problem findes i `VolumeCockpitScreen.kt:264` (`expanded == row.muscle`).
   2. **Manglende `key` og/eller `contentType` i `LazyColumn` / `LazyRow`:**
      - [AiExportScreen.kt:417,441,454,467,481,489](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportScreen.kt#L441-L497): 6 `item { ... }`-blokke helt uden `key` og `contentType`.
      - [ProgressScreen.kt:271-321](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/ProgressScreen.kt#L271-L321): 5 heterogene `item(key = ...)` helt uden forskellige `contentType`s (alle ender på `null` og forsøges genbrugt mod hinanden!).
      - [BrandPickerBottomSheet.kt:188-220](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/BrandPickerBottomSheet.kt#L188-L220): både sektionstitler og `items(favorites)`/`items(others)` mangler `contentType` (så en `BrandSectionLabel` og en `BrandVariantRow` deler `contentType = null`!).
      - [ProgramBuilderDayTabs.kt:163](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderDayTabs.kt#L163): `LazyRow` mangler `contentType = { _, _ -> "day_tab" }`.
      - [EditExerciseScreen.kt:403-509,661-681](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt#L403-L509): alle `item`/`items` mangler `contentType`.
   3. **Unødvendig `LazyColumn` til små, faste formularer (5–7 felter):** `EditExerciseScreen` (5–7 formularsektioner) og `AiExportScreen` (5 faste kort på Export-fanen, 1 enkelt `item` på Import-fanen!) bruger `LazyColumn` i stedet for `Column(Modifier.verticalScroll(...))`.
4. **Hvorfor det er et problem:**
   Når heterogene items i en `LazyColumn` har `contentType = null` (som `BrandSectionLabel` + `BrandVariantRow`, eller de 5 vidt forskellige kort på `ProgressScreen`), forsøger Compose SubcomposeLayout at genbruge en kompositions-slot fra en tekstoverskrift til en kompleks interaktiv række med menuer, hvilket kasserer hele slot-strukturen og udløser dyr ny-allokering under scroll. Og for en formular på 5–7 felter (`EditExerciseScreen`) tilføjer `LazyColumn` subcomposition- og prefetch-overhead og afmonterer ovenikøbet `TextField`-fokus, hvis brugeren scroller tekstfeltet ud af viewporten mens tastaturet er åbent!
5. **Den anbefalede forbedring:**
   Tilføj præcise `contentType`s (inkl. kollapset vs. ekspanderet variant) på alle reelle virtualiserede lister, og konvertér små, faste formularer med 1–7 statiske sektioner (`EditExerciseScreen`, `AiExportScreen` Export/Import) til almindelig `Column(Modifier.verticalScroll(rememberScrollState()))`.
6. **Konkret løsningsforslag:**
   - I [WorkoutSessionScreen.kt:309](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionScreen.kt#L309): `contentType = { _, item -> if (expandedStates[item.clientId] == true) "exercise_expanded" else "exercise_collapsed" }`.
   - I [BrandPickerBottomSheet.kt:188-220](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/BrandPickerBottomSheet.kt#L188-L220): Sæt `contentType = "section_header"` på overskrifterne og `contentType = { "brand_variant" }` på `items(...)`.
   - I [ProgressScreen.kt:271-321](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/ProgressScreen.kt#L271-L321) og [ProgramBuilderDayTabs.kt:163](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderDayTabs.kt#L163): Giv hvert kort/element sit eget `contentType`.
   - I `EditExerciseScreen` og `AiExportScreen` (hvor Import-fanen bogstaveligt talt har en `LazyColumn` med **1** `item { AiImportSection(...) }`!): Udskift `LazyColumn` med `Column(Modifier.verticalScroll(scrollState))` så fokus i `Name *`, `Starting weight` og `Paste AI response` aldrig mistes ved scroll.
7. **Forventet effekt på brugeroplevelsen:**
   Bevaret tekstfelt-fokus ved scroll i formularer, nul spildt subcomposition på 1–5-elements sider og mere effektiv slot-genbrug i lange lister.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   Ved skift fra `LazyColumn` til `Column` + `verticalScroll` i `EditExerciseScreen` erstattes `listState.animateScrollToItem(0)` ([EditExerciseScreen.kt:350](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt#L350)) blot med `scrollState.animateScrollTo(0)`.

---

## R5-18 — `[VERIFICERET FUND]` Edge-to-Edge og Modifier-orden konflikter: `Theme.kt` maler statusbaren med deprecated `window.statusBarColor`, og `PostSessionFlashScreen` sætter `verticalScroll` før `Scaffold`-padding

1. **ID på observationen:** `R5-18` `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [Theme.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt#L528-L536), [MainActivity.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/MainActivity.kt#L63-L66) & [linje 94-102](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/MainActivity.kt#L94-L102), [PostSessionFlashScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/PostSessionFlashScreen.kt#L184-L209) & [linje 261-277](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/PostSessionFlashScreen.kt#L261-L277)
   - Inspicerede goldens: `post-session-report-dark.png`, `post-session-report-light.png`
3. **Beskrivelse af det eksisterende problem:**
   Tre konkrete Edge-to-Edge-, effekt- og Modifier-orden-fejl optræder på tværs af appens rod og fuldskærmsoverlay:
   1. **Konflikt med `enableEdgeToEdge` + deprecated SDK 35 API:** `MainActivity` aktiverer fuld transparent edge-to-edge med `enableEdgeToEdge(statusBarStyle = SystemBarStyle...(Color.TRANSPARENT))` ([MainActivity.kt:94-102](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/MainActivity.kt#L94-L102)), men bruger i øvrigt en `DisposableEffect(dark)` med tom `onDispose {}` til et synkront kald. Umiddelbart derefter overskriver `IronLogTheme` ([Theme.kt:532-534](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt#L532-L534)) dette i et `SideEffect` med `window.statusBarColor = colorScheme.surface.toArgb()`. `window.statusBarColor` er deprecated i `targetSdk = 35` (ignoreres på Android 15, men maler en uigennemsigtig statusbar på Android 9–14, som blokerer korrekt scrim-dækning når `ModalBottomSheet` eller dialoger er åbne).
   2. **Omvendt Modifier-orden på `PostSessionFlashScreen`:** I [PostSessionFlashScreen.kt:261-276](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/PostSessionFlashScreen.kt#L261-L276) er rækkefølgen:
      `.fillMaxSize() -> .scrollAwareFadeEdgesVertical(...) -> .verticalScroll(scrollState) -> .padding(paddingValues)`.
      Fordi `.padding(paddingValues)` ligger *efter* både `.scrollAwareFadeEdgesVertical` og `.verticalScroll`, spænder scroll-viewporten og fade-edgen bag om den uigennemsigtige sticky `"Done"`-`bottomBar`! Dermed tegnes den nederste `32.dp` fade-edge **usynligt nede bag `"Done"`-knappen** i stedet for ved overkanten af `"Done"`-baren (tydeligt i bunden af `post-session-report-dark.png` og `post-session-report-light.png`, hvor `"No backup yet"` klippes skarpt af footerens topstreg uden synlig fade!).
4. **Hvorfor det er et problem:**
   På Android 9–14 står en lys/mørk statusbar ud som et uigennemsigtigt bånd over dialog- og sheet-scrims, på Android 15 adskiller opførslen sig fra Android 14 pga. det deprecatede API, og på Post-Session-rapporten virker den kodede nederste scroll-fade slet ikke, fordi Modifier-rækkefølgen placerer den bag footeren.
5. **Den anbefalede forbedring:**
   Fjern `window.statusBarColor` fra `Theme.kt`, brug `SideEffect` (eller keyed `SideEffect` i stedet for `DisposableEffect` med tom `onDispose {}`) i `MainActivity` til `enableEdgeToEdge`, sæt `contentWindowInsets = WindowInsets(0, 0, 0, 0)` på indre `Scaffold`s der allerede bor inde i `IronLogScaffold`'s `consumeWindowInsets`, og sæt `.padding(paddingValues)` **før** `.scrollAwareFadeEdgesVertical` og `.verticalScroll` på `PostSessionFlashScreen`.
6. **Konkret løsningsforslag:**
   - I [Theme.kt:528-536](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/theme/Theme.kt#L528-L536): Slet `window.statusBarColor = ...`; lad `MainActivity`'s `enableEdgeToEdge` være eneste kilde til systembar-transparens og ikonkontrast (og udskift `DisposableEffect(dark) { ... onDispose {} }` i [MainActivity.kt:94](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/MainActivity.kt#L94) med et letvægts keyed check i `SideEffect`).
   - I [PostSessionFlashScreen.kt:261-276](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/PostSessionFlashScreen.kt#L261-L276): Ret Modifier-kæden til:
     ```kotlin
     Modifier
         .fillMaxSize()
         .padding(paddingValues)
         .consumeWindowInsets(paddingValues)
         .scrollAwareFadeEdgesVertical(
             color = MaterialTheme.colorScheme.background,
             canScrollUp = { scrollState.canScrollBackward },
             canScrollDown = { scrollState.canScrollForward }
         )
         .verticalScroll(scrollState)
         .padding(start = ScreenPadding, end = ScreenPadding, top = 4.dp, bottom = 24.dp)
     ```
7. **Forventet effekt på brugeroplevelsen:**
   Ægte, ensartet edge-to-edge under alle sheets og dialoger på Android 9–15, og en blød, synlig fade-overgang over sticky `"Done"`-knappen på Post-Session-rapporten.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   Gennemgå ved samme lejlighed indre `Scaffold`s (`TrainingProgramListScreen`, `ExerciseLibraryScreen`, `ProgressScreen`, `AiExportScreen`, `BackupScreen`, `ProgramBuilderScreen`), så alle eksplicit sætter `contentWindowInsets = WindowInsets(0, 0, 0, 0)` når de ligger inde i `IronLogScaffold`.

---

## R5-19 — `[VERIFICERET FUND]` Monolitiske UI-/ViewModel-filer (830–1.448 linjer), direkte DAO/`AppDatabase`-injektion i `AiExportViewModel`, UI-placeret domæneloader og 0 string resources

1. **ID på observationen:** `R5-19` `[VERIFICERET FUND]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [ProgramBuilderViewModel.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderViewModel.kt#L73-L116) (1.448 l.), [IronLogScaffold.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/nav/IronLogScaffold.kt#L1-L1112) (1.112 l.), [AiExportSections.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportSections.kt#L1-L958) (958 l.), [ExerciseGridCard.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/ExerciseGridCard.kt#L1-L907) (907 l.), [VolumeCockpitScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/volume/VolumeCockpitScreen.kt#L1-L885) (885 l.), [ProgramBuilderScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt#L1-L861) (861 l.), [EditExerciseScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt#L1-L857) (857 l.), [LogBodyweightSheet.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/LogBodyweightSheet.kt#L1-L838) (838 l.), [AiExportViewModel.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportViewModel.kt#L57-L115), [WorkoutPageLoader.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutPageLoader.kt#L1-L58), [strings.xml](file:///e:/Ironlog/app/src/main/res/values/strings.xml#L1-L4)
   - Inspicerede goldens: `ai-coach-studio-import-diff-dark.png`, `full-prompt-dark.png`, `shell-ai-export-2x-dark.png`
3. **Beskrivelse af det eksisterende problem:**
   Arkitekturen blander lag-ansvar og koncentrerer mange uafhængige ansvarsområder i meget store filer:
   1. **Brud på lagdeling (UI -> Data/Room):** `AiExportViewModel` ([AiExportViewModel.kt:57-103](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportViewModel.kt#L57-L103)) har 16 constructor-afhængigheder og injicerer både `ProgramDao`, `WorkoutDao`, selve `AppDatabase` og `@ApplicationContext Context` direkte ind i UI-lagets ViewModel for manuelt at `new`'e `AiExportPatchHandler` og `AiExportDataLoader` (og sletter desuden cache-filer i `onCleared()` på et uovervåget `CoroutineScope`!). Tilsvarende ligger `WorkoutPageLoader` / `DefaultWorkoutPageLoader` (ren DB-orchestrering + progressions- og PR-beregning) midt i UI-pakken `ui.screens.training.log` ([WorkoutPageLoader.kt:1](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutPageLoader.kt#L1)), og både `WorkoutSessionViewModel` (18 constructor-parametre!) og `ScaffoldTimerViewModel` bygger Android `Intent`s og starter `WorkoutTimerService` direkte med `@ApplicationContext`.
   2. **8+ kæmpefiler på 830–1.448 linjer:** `IronLogScaffold.kt` (1.112 l.) rummer samtidig route-resolution, permission-launcher, slet/redigér-dialoger, timer-overtids-state-maskine, `WorkoutLogTopBar` med 15s ur-loop og `BottomNavBar` med font-målingsalgoritme. `ProgramBuilderViewModel.kt` (1.448 l.) implementerer samtidig builder-state, autosave-mutex, ID-remapping, undo-stack *og* begge Volume Cockpit host-interfaces.
   3. **0 String Resources (`res/values/strings.xml` har kun `app_name`):** Samtlige ~600+ UI-tekster, fejlbeskeder, pluraliseringer (`if (count == 1) "1 workout" else "$count workouts"`) og `contentDescription`s er hardcoded på engelsk direkte i Kotlin-filer (endda ofte konstrueret nede i ViewModels som `BuilderSnackbar("Replaced with ${ex.name}")`).
4. **Hvorfor det er et problem:**
   Direkte DAO/`AppDatabase`- og `Context`-kobling i ViewModels omgår repository-kontrakterne, gør ViewModels tunge at instansiere og mocke, og forhindrer modularisering. Kæmpefilerne gør diffs risikable og vanskeliggør isolerede `@Preview`s. Hardcodede strenge i ViewModels kobler domæneevents til engelsk præsentationstekst og umuliggør lokalisering (fx dansk/tysk/spansk) samt Androids officielle `<plurals>`-grammatik.
5. **Den anbefalede forbedring:**
   Indkapsel AI-patch/export og `WorkoutPageLoader` som Hilt-injicerede domæne-services i `domain/`, udtræk en `TimerServiceController`-abstraktion så ingen ViewModel afhænger af `@ApplicationContext` eller `Intent`, opdel de 8 kæmpefiler langs naturlige komponentgrænser (<400 linjer pr. fil), og indfør som minimum typede UI-besked-modeller (`UiText` / string resources med `<plurals>`) for nye og ViewModel-emitterede brugertekster.
6. **Konkret løsningsforslag:**
   - Flyt `AiExportPatchHandler` og `AiExportDataLoader` til `domain/ai/` (eller `data/repository/AiCoachRepository`), så `AiExportViewModel` går fra 16 til 5 afhængigheder og har 0 referencer til `ProgramDao`, `WorkoutDao`, `AppDatabase` eller `Context`.
   - Udtræk `interface RestTimerPlatformController` (`startService(seconds, nextSet)`, `stopService()`) implementeret i `services/`, så `WorkoutSessionViewModel` og `ScaffoldTimerViewModel` bliver 100 % fri for Android `Context`/`Intent`.
   - Split `IronLogScaffold.kt` i: `IronLogScaffold.kt` (skal + padding), `WorkoutLogTopBar.kt` (topbar + `LiveSessionStatusLine`), `BottomNavBar.kt` (bundbar + `sharedNavLabelFontSize`) og `WorkoutBottomChrome.kt` (slot-orkestrering).
   - Indfør `sealed interface UiText` (`StringResource(@StringRes id, vararg args)`, `PluralResource(@PluralsRes id, count, vararg args)`) til alle snackbar- og fejlbeskeder fra ViewModels, og migrér skærmtekster trinvist til `res/values/strings.xml`.
7. **Forventet effekt på brugeroplevelsen:**
   Renere fejltekster og grammatisk korrekt pluralisering, langt hurtigere udviklingshastighed uden merge-konflikter i tusindlinjers-filer, samt fundament for fremtidig sprogunderstøttelse.
8. **Prioritet:** `P4 – Strategisk` *(lagseparations- og testbarhedsdelen kan med fordel tages som `P2 – Mellem`)*
9. **Eventuelle tekniske overvejelser:**
   Opdelingen af `IronLogScaffold.kt`, `ExerciseGridCard.kt` og `AiExportSections.kt` kan udføres som rene `internal`-filudtræk i samme pakke med 0 pixel-ændringer i Roborazzi-goldens.

---

## R5-20 — `[AMBITIØST FORBEDRINGS-/REDESIGNFORSLAG]` Mikro-UX og konsistensløft på kerneflader (duplikeret `"+ Add day"`, `32dp` drag-handle & hængende `" ·"`, `CustomNumpad` hold-to-repeat/Cancel, chip- og tab-harmonisering samt AI Import-feedback)

1. **ID på observationen:** `R5-20` `[AMBITIØST FORBEDRINGS-/REDESIGNFORSLAG]`
2. **Berørt skærmbillede eller funktion:**
   - Kode: [ProgramBuilderScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt#L495-L526) & [linje 707-730](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt#L707-L730), [ProgramBuilderDayTabs.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderDayTabs.kt#L135-L137), [ProgramBuilderExerciseCard.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderExerciseCard.kt#L187-L221), [CustomNumpad.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/CustomNumpad.kt#L349-L355) & [linje 494-508](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/components/CustomNumpad.kt#L494-L508), [ExerciseNotesSheet.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/ExerciseNotesSheet.kt#L213-L236), [ProgressScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/ProgressScreen.kt#L333-L342), [AiExportScreen.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportScreen.kt#L146-L157), [AiExportSections.kt](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportSections.kt#L413-L482)
   - Inspicerede goldens: `program-builder-empty-dark.png`, `program-builder-dark.png`, `exercise-notes-dark.png`, `exercise-detail-interactive-dark.png`, `create-exercise-dark.png`
3. **Beskrivelse af det eksisterende problem:**
   Ved krydsinspektion af alle 9 områders goldens og interaktionskode træder en række præcise mikro-UX-brister frem, der bremser flowet i daglig brug:
   1. **To konkurrerende `"+ Add day"`-knapper på tom Program Builder (`program-builder-empty-dark.png`):** Når `uiState.days.isEmpty()`, renderer skærmen *både* en stiplet ghost-chip `"+ Add day"` øverst ([ProgramBuilderDayTabs.kt:136](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderDayTabs.kt#L136)) *og* en fyldt primærknap `"+ Add first day"` midt på skærmen ([ProgramBuilderScreen.kt:754](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt#L754)) til eksakt samme handling.
   2. **`32.dp` drag-handle og hængende `" ·"` på `ExerciseSlotCard` (`program-builder-dark.png`):** Drag-grebet i [ProgramBuilderExerciseCard.kt:189](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderExerciseCard.kt#L189) er kun `32.dp × 32.dp` (under `48.dp`-minimumskravet), og titlen bygger `append(" · "); append(equipment)` med almindeligt mellemrum, så række 3 i `program-builder-dark.png` ombrydes til `"Romanian Deadlift ·"` med et forældreløst separatorpunkt på linje 1 og `"Dumbbell"` på linje 2!
   3. **Manglende `Cancel` i Builderens numpad og manglende hold-to-repeat på `⌫` og `±step` i `CustomNumpad`:** [ProgramBuilderScreen.kt:707-728](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt#L707-L728) udelader `onCancel` i `NumpadConfig`, så Cancel-knappen forsvinder i Builder (modsat Today). Og hverken `Backspace` eller `+2.5`/`−2.5` i `CustomNumpad` (eller `±1.0 / ±0.1` i `LogBodyweightSheet.kt:321`) bruger `RepeatablePressBox`, så man ikke kan holde `⌫` eller `+step` nede!
   4. **Enlig `PrimaryTabRow` i `ExerciseNotesSheet` (`exercise-notes-dark.png`) og manglende `"Edit exercise"` fra `ProgressScreen` (`exercise-detail-interactive-dark.png`):** `ExerciseNotesSheet` er den eneste flade i appen med M3 underline-tabs i stedet for `IronLogSegmentedControl`. Og `ProgressScreen.kt:334` sender ikke `onEditExercise` med til `ExerciseDetailSheet`, så genvejen til at rette øvelsen mangler fra Progress (modsat fra Biblioteket).
   5. **AI Coach Studio retur-snackbar og tavs validering:** `AiExportScreen.kt:149-156` kalder `snackbarHostState.showSnackbar("Prompt copied — opening ChatGPT")` *efter* `openExternalApp(...)`, så snackbaren vises når brugeren vender tilbage fra ChatGPT med AI-svaret i udklipsholderen. Og `AiImportSection` (`AiExportSections.kt:413`) blokerer `"Analyze"` lydløst via `.contains("\"actions\"")` uden specifik fejlbesked, når brugeren indsætter et tekstsvar uden JSON-actions.
4. **Hvorfor det er et problem:**
   Hver af disse detaljer skaber små daglige gnidninger: fejltryk på det smalle `32.dp` drag-håndtag (som i stedet åbner `ExerciseSlotEditSheet`!), manglende mulighed for at holde `⌫` nede for at rydde `"142.5"`, manglende fortrydelse i Builderens numpad og tvivl om udklipsholderen i AI Coach.
5. **Den anbefalede forbedring:**
   Foretag et målrettet polish-pas på disse 5 højfrekvente interaktioner med genbrug af komponenter, der allerede findes i `ui/components/`.
6. **Konkret løsningsforslag:**
   - **Builder Empty State & Slot Card:** Skjul `DayTabsRow` i [ProgramBuilderScreen.kt:495](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt#L495) når `uiState.days.isEmpty()`. Forøg drag-grebets boks i [ProgramBuilderExerciseCard.kt:189](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderExerciseCard.kt#L189) til `.size(48.dp)` (med justeret start-padding `0.dp`), og udskift `AnnotatedString`-separatoren med samme `alignByBaseline()`-`Row` som `ExerciseGridCard.kt:334-356` (eller `\u00A0· ` / separat linje ved wrap), så et hængende `" ·"` aldrig kan opstå.
   - **CustomNumpad & Steppers:** Brug `RepeatablePressBox` (fra `IndustrialStepper.kt`) på `NumpadKeyRole.BACKSPACE` og `NumpadKeyRole.STEP` i `CustomNumpad.kt` samt på kropsvægt-stepperne i `LogBodyweightSheet.kt:321`, og tilføj `onNumpadCancel` (gendanner værdien før felt-tap) i `ProgramBuilderNumpad` + `ProgramBuilderScreen.kt:727`.
   - **Sheet-konsistens:** Udskift `PrimaryTabRow` i [ExerciseNotesSheet.kt:213](file:///e:/Ironlog/app/src/main/java/com/example/mymenuapp/ui/screens/training/log/ExerciseNotesSheet.kt#L213) med `IronLogSegmentedControl`, og videresend `onEditExercise = { navController.navigate(Screen.EditExercise(it)) }` fra `TrainingProgramNavHost.kt:142` gennem `ProgressScreen` til `ExerciseDetailSheet`.
   - **AI Coach:** Drop den efterslæbende `showSnackbar` når `openExternalApp` lykkes (Android 13+ viser allerede systemets egen clipboard-toast inden app-skiftet), og vis i `AiImportSection` en eksplicit inline advarsel (`"No JSON action block found in pasted reply — ask the AI to include the JSON block from the prompt"`) når `importedRawText.isNotBlank() && !canAnalyze`.
7. **Forventet effekt på brugeroplevelsen:**
   Mærkbart mere poleret, tilgivende og sammenhængende håndværk på tværs af træningslog, programbygger, kropsvægtlogning, øvelsesnoter og AI Coach.
8. **Prioritet:** `P2 – Mellem`
9. **Eventuelle tekniske overvejelser:**
   Alle delelementer anvender eksisterende komponenter (`RepeatablePressBox`, `IronLogSegmentedControl`, `ExerciseDetailSheet.onEditExercise`) med minimal ny kode og høj direkte UX-værdi.

---

## Dækningsoversigt over inspicerede skærmområder og Roborazzi-goldens

Samtlige **9 funktionelle skærmområder** i kortlægningen er gennemgået i både Kotlin/Compose-kildekode (`app/src/main/java/com/example/mymenuapp/` + `AndroidManifest.xml` + `app/build.gradle.kts` + `gradle/design-rules.gradle.kts`) og ved direkte visuel inspektion af renderede Roborazzi-golden PNG-filer i Dark Mode, Light Mode og Large-Font (`1.3×` / `2.0×`):

| Skærmområde (jf. Fase 1-kortlægning) | Gennemgåede nøglefiler i kildekoden | Visuelt inspicerede PNG-goldens (`app/src/test/screenshots/`) |
|---|---|---|
| **1. Designsystem, Tokens & Skal/Navigation** | `MainActivity.kt`, `MyMenuApp.kt`, `Screen.kt`, `TrainingProgramNavHost.kt`, `IronLogScaffold.kt`, `ScaffoldBars.kt`, `ScaffoldTimerViewModel.kt`, `Theme.kt`, `Motion.kt`, `Haptics.kt`, `Skeleton.kt`, `EmptyStates.kt`, `IronLogConfirmDialog.kt`, `IronLogBottomSheet.kt`, `IronLogSnackbar.kt`, `IndustrialSectionCard.kt`, `GroupedCardItem.kt`, `CustomNumpad.kt`, `IndustrialStepper.kt`, `SetStatusShape.kt`, `IronLogScreenHeader.kt`, `IronLogOverflowMenu.kt`, `FadeEdges.kt`, `FlowChipGroup.kt` | `nav-bottom-dark.png`, `nav-bottom-light.png`, `nav-topbar-dark.png`, `shell-today-2x-dark.png`, `shell-today-2x-light.png`, `shell-rest-bar-running-dark.png`, `shell-rest-bar-done-light.png`, `shell-progress-2x-dark.png`, `shell-ai-export-2x-dark.png`, `set-status-dark.png`, `undo-snackbar-dark.png`, `undo-snackbar-light.png` |
| **2. Today / Kalender, Aktiv Session, Numpad & Ark** | `WorkoutCalendarScreen.kt`, `WorkoutCalendarContent.kt`, `WorkoutCalendarComponents.kt`, `WorkoutSessionScreen.kt`, `ExerciseGridCard.kt`, `WorkoutSetRowComponents.kt`, `WorkoutPageLoader.kt`, `WorkoutSessionViewModel.kt`, `ExerciseNotesSheet.kt`, `WorkoutTimerService.kt`, `DataSeeder.kt` | `skeleton-workout-page-dark.png`, `skeleton-workout-page-light.png`, `workout-calendar-no-program-dark.png`, `workout-session-active-dark.png`, `workout-session-active-light.png`, `log-completed-readonly-light.png`, `log-rest-timer-presets-dark.png`, `k1-musclebar-dark.png`, `exercise-notes-dark.png` |
| **3. Post-Session Survey & Flash Rapport** | `PostSessionFlashScreen.kt` | `post-session-report-dark.png`, `post-session-report-light.png`, `post-session-finish-confirm-dark.png` |
| **4. Programliste & Program Builder** | `TrainingProgramListScreen.kt`, `ProgramBuilderScreen.kt`, `ProgramBuilderViewModel.kt`, `ProgramBuilderDayTabs.kt`, `ProgramBuilderExerciseCard.kt`, `ProgramBuilderGridAndSheets.kt` | `skeleton-program-list-dark.png`, `program-list-empty-dark.png`, `program-list-populated-light.png`, `program-builder-empty-dark.png`, `program-builder-dark.png`, `redesign-progression-sheet-dark.png`, `redesign-periodization-sheet-light.png` |
| **5. Volume Cockpit & Muskelmål** | `VolumeCockpitScreen.kt`, `VolumeCockpitPanels.kt`, `MuscleTargetEditorSheet.kt` | `volume-cockpit-dark.png`, `volume-cockpit-light.png`, `volume-supplier-set-editor-light.png`, `volume-target-calculation-dark.png`, `volume-target-calculation-light.png`, `cycle-strip-13-dark.png` |
| **6. Øvelsesbibliotek, Brand-picker & Editor** | `ExerciseLibraryScreen.kt`, `ExerciseLibraryList.kt`, `BrandPickerBottomSheet.kt`, `EditExerciseScreen.kt` | `exercise-library-dark.png`, `exercise-library-light.png`, `brand-picker-dark.png`, `create-exercise-dark.png` |
| **7. Progress / Analytics & Detalje-ark** | `ProgressScreen.kt`, `LogBodyweightSheet.kt`, `ExerciseDetailSheet.kt` | `progress-screen-dark.png`, `progress-screen-light.png`, `progress-screen-empty-dark.png`, `progress-nothing-in-period-light.png`, `exercise-detail-interactive-dark.png`, `custom-date-range-dark.png` |
| **8. AI Coach Studio & Full Prompt** | `AiExportScreen.kt`, `AiExportSections.kt`, `AiExportViewModel.kt`, `FullPromptSheet.kt` | `ai-coach-studio-export-dark.png`, `ai-coach-studio-export-large-font-light.png`, `ai-coach-studio-import-diff-dark.png`, `ai-coach-studio-privacy-gate-dark.png`, `full-prompt-dark.png` |
| **9. Settings & Backup/Restore** | `SettingsScreen.kt`, `BackupScreen.kt`, `strings.xml` | `settings-dark.png`, `settings-light.png`, `log-backup-working-dark.png`, `restore-dialog-light.png` |

Skills: `jetpack-compose-performance`, `compose-component-design`, `compose-state-and-effects`, `edge-to-edge` · fravalgt: `ux-review` (forbud mod ADB og `DESIGN.md`), `ui-builder` (read-only review), `verificer-paastand` (læser `owner_decisions.md`, som er forbudt i dette uafhængige review)