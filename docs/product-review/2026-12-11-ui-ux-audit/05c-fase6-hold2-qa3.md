# Hold 2 (`QA3`) — Uafhængig Kritisk Kvalitetsrevisionsrapport
**Fokusområde:** Android Platform API 28–36, FGS & Notifikationer, Manifest/Backup-sikkerhed, Tilgængelighed (TalkBack / Switch Access) & `2.0×` / `360dp` Adaptiv Skalering  
**Revideret grundlag:** `01-fase1-projektkortlaegning.md`, `03-fase4-samlet-analyse-og-prioritering.md` og `04-fase5-detaljeret-handlingsplan-v1.md` verificeret mod `main` @ `6855ab1c`, `docs/redesign/owner_decisions.md` og faktiske Roborazzi PNG-goldens.

---

## Samlet Dom & `verificer-paastand`-oversigt

Handlingsplan `v1` fanger mange reelle UI-fejl, men **indfører flere alvorlige Android OS-livscyklusfejl, datasikkerhedsrisici, direkte kollisioner mellem `AP`-opgaver, ikke-eksisterende kildefilstier, falske TalkBack-forudsætninger og 4 direkte brud på låste `owner_decisions.md`**. Disse **skal** rettes i Fase 7 (`v2`), før én eneste builder-gren må startes.

| QA-ID | Berørt `AP` | Fund-dom (`v1`) | Løsnings-dom (`v1`) | Primær `fil:linje` / Golden | Krav til `v2` / Bølge |
|---|---|---|---|---|---|
| **QA3-01** | `AP-02` | Sandt nu | **Forkert/farlig** | `WorkoutTimerService.kt:72,126,365,464` · `WorkoutTimerActionReceiver.kt:20` | Ret `onDestroy()`, genstart FGS ved `+30s` efter detach, fjern frossen `setProgress` (P0) |
| **QA3-02** | `AP-35` | Delvist sand | **Forkert/farlig** | `WorkoutTimerActionReceiver.kt:17` · `WorkoutSessionLogic.kt:139,165` · `WorkoutSessionToggle.kt:79` | Brug `goAsync()`, udtræk delt `LogSetUseCase` (placeholder-kg + back-offs + FGS-vindue) (P4) |
| **QA3-03** | `AP-17` | Delvist sand | **Forkert/farlig** | `AndroidManifest.xml:18` · `data_extraction_rules.xml:6-15` · `DatabaseModule.kt:32` · `UserPreferencesRepository.kt:90` | Luk alle 5 domæner i `<cloud-backup>`, ekskludér `.db-shm` + WAL-checkpoint, tjek SAF URI-grant efter D2D (P0/P1) |
| **QA3-04** | `AP-24` | Delvist sand + falske stier | **Forkert/farlig** | `AndroidManifest.xml:27` · `MainActivity.kt:61` · `AiExportSections.kt:379,488` | Fjern `ACTION_SEND` `text/plain` fra `MainActivity` (forurener Sharesheet & kaprer aktivt pas); brug `hasPrimaryClip()` / dedikeret `<activity-alias>` (P1/P2) |
| **QA3-05** | `AP-09`, `AP-17` | Sandt nu | **Justeres** | `BackupScreen.kt:240` · `BackupViewModel.kt:260` · `BackupRepository.kt:291-313` · `IronLogBottomSheet.kt:88` | Lås TopBar `←` + `NonCancellable` om DB+DataStore restore; brug `confirmValueChange` i `ModalBottomSheet` frem for konkurrerende `BackHandler`s (P1) |
| **QA3-06** | `AP-20` | Falsk præmis (delvist) | **Forkert/farlig** | `ExerciseNotesSheet.kt:217-236` · `IronLogBottomSheet.kt:192-255` | Bevar `"Current note"` / `"History (N)"`-fanerne (slet ikke note-historik!); genbrug eksisterende `IronLogSelectableRow` med `DESIGN.md`-tokens (P1) |
| **QA3-07** | `AP-21` × `AP-25` | Sandt nu | **Forkert (intern kollision)** | `WorkoutSetRowComponents.kt:212,250,358,415,608` · `log-completed-readonly-dark.png` | Saml låst `UnifiedSetRow` til én klikbar række-knude med `onClick("Unlock workout to edit")` (P1) |
| **QA3-08** | `AP-21` | Sandt nu | **Forkert/farlig** | `ExerciseDetailSheet.kt:407` · `LogBodyweightSheet.kt:554` · `CycleStrip.kt:146` | Tilføj obligatorisk `progressBarRangeInfo` + `stateDescription` sammen med `setProgress`, ellers virker TalkBack-scrubbing ikke på Android (P1) |
| **QA3-09** | `NYT FUND` (`AP-19`, `AP-12`, `AP-24`) | Overset i `v1` | **Justeres** | `IronLogScaffold.kt:1008,1108` · `shell-progress-2x-*.png` · `shell-today-2x-*.png` · `shell-ai-export-2x-dark.png` | Tilføj reel API `< 31` / no-blur opak fallback til `BottomNavBar` (`0.98f`), `FlowRow` i `Today`-statuslinje og `PromptStatusRow` ved `≥1.5×` (P1) |
| **QA3-10** | `AP-03` × `AP-11` × `AP-13` × `AP-21` × `AP-22` | Delvist sand + ejerkonflikt `#55` | **Forkert (5-vejs pladskollision)** | `WorkoutSetRowComponents.kt:346-408,740` · `Theme.kt:210` · `CustomNumpad.kt:63,154` · `ScaffoldBars.kt:293` · `numpad-fit-640-dark.png` | Forbyd `44.dp` taster (`<48dp`!); isolér `24.sp` `IronLogActiveCellStyle` før `displayMedium` hæves til `34.sp`; vis `PREV` som underlinje på `<380dp`; overfyld ikke `NumpadEchoStrip`/`RestTimerBar` (P0/P1) |
| **QA3-11** | `AP-19`, `AP-27`, `AP-30`, `AP-33` | **Ejerkonflikt `#25/#77`, `#96`, `#108/#144.7`** + falske præmisser | **Forkert/farlig** | `owner_decisions.md:28,37,49,85` · `MuscleTargetEditorSheet.kt:370` · `PostSessionFlashScreen.kt:310` · `exercise-library-large-font-dark.png` | Fjern rød `error`-sparkline, fjern `e1RM` på biblioteksrækker, fjern `0.5` sekundær muskelkredit, ret 3→2-kolonne præmis på `StatTile` (P0/P1) |
| **QA3-12** | `AP-01` | Sandt nu | **Justeres** | `LogBodyweightSheet.kt:504-551` · `progress-bodyweight-sheet-dark.png` | Fjern `max = 160.dp` (klipper ved `2.0×`!) og mål bredde via eksplicit `Layout` (+`6.dp` cursor-buffer) eller centreret `VisualTransformation` (P0) |
| **QA3-13** | `AP-08` | Sandt nu | **Justeres** | `IronLogScaffold.kt:407-413,426` · `PostSessionFlashScreen.kt:188` · `Theme.kt:528-536` · `themes.xml:4` | Undtag `isSessionFinished` fra `onLog` bundpadding i `IronLogScaffold`; tilføj `Theme.SplashScreen` + `postSplashScreenTheme`; fjern hele `Theme.kt`-`SideEffect` (P1) |
| **QA3-14** | `AP-18` | Sandt nu | **Justeres** | `DataSeeder.kt:17-31` · `MyMenuApp.kt:25` · `TimerManager.kt:74-101` · `WorkoutSessionViewModel.kt:367` | Gate kun tom-tilstand på `DataSeeder.isReady` (forsink aldrig koldstart for eksisterende DB); persistér `nextSet` i DataStore og genstart FGS i `ON_RESUME` (P1) |
| **QA3-15** | `AP-28` × `AP-34` | Delvist sand | **Bedre/enklere koncept** | `ProgramBuilderScreen.kt:173-187` · `IronLogScaffold.kt:204` | Drop separat `Screen.VolumeCockpit`-rute (bryder `programId = -1L`, live `VolumeCockpitHost` og `AP-34` 2-pane fold/unfold); hoist `LazyListState` på 4 linjer (P2/P4) |
| **QA3-16** | `AP-31`, `AP-36` | Delvist sand | **Justeres** | `res/xml/file_paths.xml:5` · `AiExportViewModel.kt:267,378` · `MuscleTargetEditorSheet.kt:275` | Overskriv ikke `exports/` i `file_paths.xml` (krakker AI CSV!); tilføj Android 14/15 Health Connect Manifest-kontrakter + `Locale.US`-gate før `locales_config.xml` (P3/P4) |

---

## Detaljerede Kritikpunkter (`QA3-01` – `QA3-16`)

### `QA3-01` — `Teknisk/Android-fejl i v1`
- **Berørt opgave-ID & Flade / Golden / `fil:linje`:** `AP-02` · Baggrunds- og låseskærmstimer · `shell-rest-bar-running-dark.png`, `shell-rest-bar-done-light.png` · `services/WorkoutTimerService.kt:65-76, 119-145, 194-208, 306-311, 363-369, 462-467` & `services/WorkoutTimerActionReceiver.kt:17-23`.
- **Kritisk analyse af problemet i Handlingsplan `v1`:**
  `AP-02` specificerer, at servicen `2.5s` efter timer-udløb skal kalde `stopForeground(STOP_FOREGROUND_DETACH)` + `stopSelf()`, så notifikation `ID 143` (`"Rest over"`) bliver stående på låseskærmen i `180_000L` med handlingsknappen `[+30s]`, samt at `NotificationManager.notify` kun må kaldes 1 gang ved start og 1 gang ved udløb. Kodelæsning linje for linje i `WorkoutTimerService.kt` afslører **4 direkte fejl** i dette design:
  1. **`onDestroy()` fjerner den løsrevne notifikation og afbryder bip-coroutine:** `stopSelf()` udløser straks `WorkoutTimerService.onDestroy()` (`WorkoutTimerService.kt:363-369`), som ubetinget kalder **`stopForeground(STOP_FOREGROUND_REMOVE)`** (`linje 365`) og `serviceScope.cancel()` (`linje 366`). `STOP_FOREGROUND_REMOVE` i `onDestroy()` modarbejder `STOP_FOREGROUND_DETACH`, og hvis Bluetooth A2DP-vågning forsinker `ToneGenerator` i `playBeep()` (`linje 194-208`, `960ms` rå varighed + BT-latens), dræber `serviceScope.cancel()` ved `2.5s` det sidste bip.
  2. **`[+30s]` på låseskærmen bliver 100 % død mellem `t = 2.5s` og `t = 180s`:** `NotificationPendingIntents.add` (`linje 389-395`) er et `PendingIntent.getBroadcast` til `WorkoutTimerActionReceiver`, hvis `onReceive` (`WorkoutTimerActionReceiver.kt:20`) **kun** kalder `timerManager.addTime(ADD_30_SECONDS)` i RAM! I dag virker `+30s` efter udløb kun i de `3s`, hvor `WorkoutTimerService` endnu lever og observerer `timerManager.timerState` (`linje 121-127`). Når `AP-02` har dræbt servicen ved `2.5s`, vil et tryk på `[+30s]` på låseskærmen ved fx `t = 15s` **hverken fjerne `"Rest over"` (`ID 143`), vise ny nedtælling (`ID 142`) eller afspille lyd/vibration efter 30s** (og OS kan dræbe den cachede proces midt i de 30s).
  3. **Frossen `0 %` progress-bar i notifikationen:** `buildNotification` (`linje 463-465`) kalder `builder.setProgress(totalSeconds, totalSeconds - seconds, false)`. Når `AP-02` fjerner 1 Hz `notify()`-opdateringer, fryser notifikationens fremdriftslinje permanent på `0 %` under hele det 2–5 minutter lange `ChronometerCountDown`-ur!
  4. **Skjult 1 Hz collector i servicen:** `WorkoutTimerService.onCreate` (`linje 121-127`) kalder i dag `updateNotification(state.secondsRemaining)` på *hver eneste* 1-sekunds emission fra `TimerManager.tick()` (`TimerManager.kt:142`). Uden `distinctUntilChanged` på `(isRunning, deadline)` vil servicen fortsat spamme `notify()` hvert sekund og bryde `AP-02`'s eget acceptkriterium.
- **Konkret krav til revidering i Fase 7 (`v2`):**
  1. Fjern `stopForeground(STOP_FOREGROUND_REMOVE)` fra `WorkoutTimerService.onDestroy()` (lad hver stop-sti vælge eksplicit mellem `STOP_FOREGROUND_REMOVE` ved `Skip`/app-fokus og `STOP_FOREGROUND_DETACH` efter endt lyd/bip, og afvent `beepJob?.join()` før `stopSelf()`).
  2. I `WorkoutTimerActionReceiver` ved `ACTION_ADD_30S`: hvis `WorkoutTimerService` ikke allerede kører i forgrunden, start `WorkoutTimerService` via `ContextCompat.startForegroundService` (lovligt på Android 12–16 via `REASON_NOTIFICATION_ACTION`-undtagelsen fra notifikationsknappens `PendingIntent`, med persisteret `nextSet`-kontekst jf. `QA3-14`) og annullér `DONE_NOTIFICATION_ID` (`143`).
  3. Fjern `builder.setProgress(...)` på API 28–35 når 1 Hz `notify()` fjernes (så `ChronometerCountDown` står rent uden en frossen `0 %`-bjælke), og filtrér `timerManager.timerState` i `WorkoutTimerService` så `updateNotification` kun trigges ved start, deadline-ændring (`+30s`) og udløb.
- **Anbefalet prioritet & effekt:** **P0 – Kritisk.** Forhindrer ødelagt låseskærms-UX på Android 9–16.

---

### `QA3-02` — `Teknisk/Android-fejl i v1`
- **Berørt opgave-ID & Flade / Golden / `fil:linje`:** `AP-35` · Lock-Screen Workout Cockpit (`[✓ Log 100×5]`) · `services/WorkoutTimerActionReceiver.kt:12-28`, `services/WorkoutTimerService.kt:324-359`, `ui/screens/training/log/WorkoutSessionLogic.kt:115-223` & `ui/screens/training/log/WorkoutSessionToggle.kt:79-389`.
- **Kritisk analyse af problemet i Handlingsplan `v1`:**
  `AP-35` antager i pkt. 6 & 9, at `WorkoutTimerActionReceiver` blot kan *"skrive gennem præcis samme `LoggingRepository`-metode som UI'et, så `Room`-flows opdaterer `WorkoutSessionViewModel` øjeblikkeligt uden state-divergens"* og straks starte næste hviletimer. Den antagelse hviler på **to falske kodepræmisser og to Android 14–16 FGS-fælder**:
  1. **Falsk domænepræmis (logger `0.0 kg` og mister back-off-sæt!):** `LoggingRepository` indeholder *kun* rå CRUD-kald (`updateSetCompleted`, `updateSetAtomically`, `addSetToExerciseAndReturnId`). Hele forretningslogikken ved sætlogning ligger i `WorkoutSessionLogic.computeToggleMutationFor` (`WorkoutSessionLogic.kt:115-223`) og `WorkoutSessionToggle.toggleSetCompleted` (`WorkoutSessionToggle.kt:79-389`):
     - Et urørt planlagt sæt har i SQLite `set.weight == 0.0` (mens `100 kg` kommer fra `exercise.suggestedWeight`, `linje 139`). Logger receiveren direkte på `setId` i DB, gemmes sættet som **`0 kg × 5` (`volume = 0`, `e1RM = 0`)**!
     - Når Top Set #1 logges på en `Block sync` / `RpeAuto`-øvelse, genererer og persisterer `computeToggleMutationFor` (`linje 165-183`) automatisk back-off-sættene. En rå repository-write fra låseskærmen springer alle back-off-sæt over!
     - `WorkoutSessionViewModel.pageCache` er **ikke** et live Room-`Flow` pr. sæt, men en in-memory `PersistentMap`, der kun genindlæses ved `invalidateCache(date)` / `onResume()`.
  2. **Manglende `goAsync()` & Android 14–16 (`targetSdk = 35`) FGS-tidsvindue:** `BroadcastReceiver.onReceive` kører synkront på Main-tråden. Starter receiveren en coroutine til Room-transaktion uden `val pendingResult = goAsync()`, betragter Android broadcasten som afsluttet med det samme: OS kan dræbe baggrundsprocessen midt i SQLite-transaktionen, og den midlertidige ~10s FGS-start-undtagelse (`REASON_NOTIFICATION_ACTION` for `PendingIntent.getBroadcast`) kan udløbe eller fejle med `ForegroundServiceStartNotAllowedException`, hvis `startForegroundService(WorkoutTimerService)` først kaldes *efter* langsom disk-I/O!
- **Konkret krav til revidering i Fase 7 (`v2`):**
  1. Udtræk en ren, delt `@Singleton` domæne-service/use-case (`WorkoutSetCompletionCoordinator`), som både `WorkoutSessionToggle` og `WorkoutTimerActionReceiver` kalder, og som håndterer placeholder-vægt (`suggestedWeight`), `RpeAuto` back-off-generering, `SetMetricsCalculator`, `sessionStart`-persistering, bestemmelse af næste sæt + hviletid, samt emitterer en `SharedFlow<LocalDate>`-invalidering til `WorkoutSessionViewModel`.
  2. I `WorkoutTimerActionReceiver.onReceive`: brug `goAsync()` med `withTimeout(8_000L)` og `finally { pendingResult.finish() }`, eller start `WorkoutTimerService` *straks* synkront i `onReceive()` med `ACTION_LOG_AND_START_NEXT` (mens `REASON_NOTIFICATION_ACTION`-tilladelsen med garanti er aktiv!) og lad den kørende FGS udføre den atomare Room-transaktion før den opdaterer notifikationen til næste sæt.
- **Anbefalet prioritet & effekt:** **P4 (arkitektonisk forudsætning for `AP-35`).** Forhindrer korrupte `0 kg`-sæt, manglende back-offs og `ForegroundServiceStartNotAllowedException` på Android 14–16.

---

### `QA3-03` — `Teknisk/Android-fejl i v1`
- **Berørt opgave-ID & Flade / Golden / `fil:linje`:** `AP-17` · Android Auto Backup / D2D `<device-transfer>` / SAF Auto-Backup · `AndroidManifest.xml:18-20`, `res/xml/data_extraction_rules.xml:6-15`, `res/xml/backup_rules.xml:5-8`, `di/DatabaseModule.kt:29-42` & `data/repository/UserPreferencesRepository.kt:90-92, 145-162`.
- **Kritisk analyse af problemet i Handlingsplan `v1`:**
  `AP-17` foreslår at sætte `android:allowBackup="@bool/allow_backup"` til `true` i `res/values-v31/bools.xml` for at aktivere `<device-transfer>` på Android 12+, mens lokal-kun privatliv (0 Google Cloud-upload) loves bevaret. Inspektion af XML- og DB-koden afslører **3 kritiske sikkerheds- og dataintegritetsfejl**:
  1. **Utilsigtet Google Cloud Backup-lækage i `data_extraction_rules.xml:6-10`:**
     I dag står der kun:
     ```xml
     <cloud-backup>
         <exclude domain="database" path="." />
         <exclude domain="file" path="datastore/" />
         <exclude domain="file" path="pre-restore/" />
     </cloud-backup>
     ```
     I Androids Backup-kontrakt gælder: når `<cloud-backup>` ikke har nogen `<include>`-tags, **inkluderer OS automatisk samtlige øvrige domæner** (`sharedpref`, `root`, `external`, `device_*` og alle øvrige mapper i `filesDir` — herunder fremtidige Glance-widget DataStores fra `AP-35` eller nye filer)! Hidtil var dette skjult af `allowBackup="false"`. Sættes `allowBackup="true"` på API 31+ uden at lukke `<cloud-backup>` helt, tændes Google Cloud Backup for ikke-ekskluderede domæner.
  2. **Room WAL (`.db-wal` / `.db-shm`) korruptionsrisiko under `<device-transfer>`:**
     `DatabaseModule.kt:32-41` bruger Rooms default `JournalMode.AUTOMATIC` (= `WRITE_AHEAD_LOGGING`). Under D2D-overførsel kopierer systemet `databases/` råt på filniveau (`ironlog_database.db`, `-wal`, `-shm`). Kopieres en arkitektur-/RAM-bundet `.db-shm`-fil eller en u-checkpointet `.db-wal` asymmetrisk i forhold til `.db`, risikeres `SQLiteDatabaseCorruptException` eller tab af de nyeste træningspas ved første opstart på den nye telefon.
  3. **Falsk`"Auto-backup: ON"` på ny telefon (`SecurityException` på SAF URI):**
     `<device-transfer>` kopierer `datastore/user_prefs.preferences_pb` (`data_extraction_rules.xml:13`), som indeholder `auto_backup_folder_uri` og `auto_backup_after_workout = true` (`UserPreferencesRepository.kt:90-92`). Men **Android overfører ALDRIG SAF `persistedUriPermissions`-grants til en ny telefon**! På den nye telefon viser `BackupScreen` at mappe-backup er aktiv, mens hver eneste automatiske backup fejler med `SecurityException`!
- **Konkret krav til revidering i Fase 7 (`v2`):**
  1. I `res/xml/data_extraction_rules.xml` under `<cloud-backup>` (og tilsvarende i `res/xml/backup_rules.xml`): ekskludér eksplicit **alle** domæner (`domain="root" path="."`, `domain="file" path="."`, `domain="database" path="."`, `domain="sharedpref" path="."`, `domain="external" path="."`).
  2. Under `<device-transfer>`: tilføj `<exclude domain="database" path="ironlog_database.db-shm" />` (SQLite genopbygger sikkert `-shm` fra `-wal`), og kør en best-effort `PRAGMA wal_checkpoint(PASSIVE)` på `ioDispatcher` når appen går i baggrunden efter afsluttet pas.
  3. Ved opstart / `BackupViewModel.refreshNow()`: verificér `context.contentResolver.persistedUriPermissions.any { it.uri == folderUri && it.isWritePermission }`. Mangler tilladelsen (fx efter telefonskift), vises en tydelig `SignalRole.WARNING`-status på `BackupScreen` (*"Reconnect backup folder on this phone"*) indtil brugeren vælger mappen igen.
- **Anbefalet prioritet & effekt:** **P0/P1 – Kritisk datasikkerhed.** Forhindrer uønsket sky-upload, WAL-korruption ved telefonskift og tavst svigtende auto-backups.

---

### `QA3-04` — `Ny UX/Layout-regression i v1` & `Bedre/enklere UI-koncept`
- **Berørt opgave-ID & Flade / Golden / `fil:linje`:** `AP-24` · AI Coach Studio & System Sharesheet · `ai-coach-studio-import-empty-dark.png` · `AndroidManifest.xml:26-37`, `MainActivity.kt:50-110`, `ui/screens/analytics/AiExportScreen.kt:84, 145-160` & `ui/screens/analytics/AiExportSections.kt:379-399, 483-506`.
- **Kritisk analyse af problemet i Handlingsplan `v1`:**
  `AP-24` foreslår at registrere `<intent-filter>` for `Intent.ACTION_SEND` med `mimeType="text/plain"` direkte på `MainActivity`, så brugeren kan dele AI-svar ind i IronLog. Dette skaber **3 alvorlige Android- og UX-regressioner** (samt henviser til ikke-eksisterende kildefiler):
  1. **Global Sharesheet-forurening på brugerens telefon:** Android resolver `<intent-filter>` statisk i `PackageManager`. Med `ACTION_SEND` + `text/plain` på `MainActivity` dukker IronLog op som delingsmål **hver eneste gang brugeren deler et link i Chrome, en YouTube-video, en adresse i Maps eller en SMS**!
  2. **Kapring af aktivt træningspas (`onNewIntent` + `singleTop`):** Når `AP-02` sætter `launchMode="singleTop"` på `MainActivity`, vil et indkommende `ACTION_SEND` midt i et aktivt træningspas (med udfoldet kort og åbent `CustomNumpad`) ramme den eksisterende `MainActivity` og tvinge `NavController` væk fra træningsloggen over på `Screen.AiExport` (og *uden* `singleTop` starter Android en *anden* `MainActivity`-instans inde i ChatGPT/Chromes task-stak!).
  3. **ChatGPTs `"Share"` deler URLs — ikke rå JSON:** I ChatGPTs Android-app deler `"Share"` typisk et `https://chatgpt.com/share/...`-link frem for beskedens rå JSON-tekst (mens `"Copy"`-ikonet under svaret kopierer den rå tekst med 1 tryk). Da IronLog har **0 `INTERNET`-permission**, er delte links ubrugelige.
  4. **Forkerte filstier og fanenavne i `v1`:** `AP-24` angiver `ui/screens/aiexport/AiExportScreen.kt`, `AiExportViewModel.kt` og `AiExportPlatformBridge.kt` samt fanen `"Apply"`. Ingen af disse stier findes — koden bor i `ui/screens/analytics/AiExportScreen.kt`, `AiExportViewModel.kt` og `AiExportSections.kt:379-399`, og fanen hedder `"Import"` (`AiExportScreen.kt:84`).
- **Konkret krav til revidering i Fase 7 (`v2`):**
  1. **Registrér IKKE `ACTION_SEND` `text/plain` på `MainActivity`!**
  2. Gør i stedet 1-tryks `"Paste & analyze"` på `Import`-fanen (`AiExportSections.kt:483-506`) til den primære, intelligente indgang: Tjek i `LifecycleResumeEffect` på `Import`-fanen `clipboardManager.hasPrimaryClip()` og `clipboardManager.primaryClipDescription?.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) == true` (**OBS:** læs *aldrig* `primaryClip` automatisk i `ON_RESUME`, da Android 12+ viser system-toasten *"IronLog pasted from your clipboard"*; læs kun `primaryClip` i `onClick` på `"Paste & analyze"`!).
  3. Ønskes sekundær Sharesheet-modtagelse bevaret, skal den isoleres til en separat `<activity-alias android:name=".AiPatchShareTarget" android:label="Import AI Patch">` (kun for `application/json` eller med bekæftelses-sheet før navigation hvis et træningspas er aktivt). Ret samtidig alle filstier i `AP-24` til `ui/screens/analytics/AiExport*.kt`.
- **Anbefalet prioritet & effekt:** **P2 (forhindrer P1 system-regression).** Ren Android-borger uden Sharesheet-spam eller afbrudte træningspas.

---

### `QA3-05` — `Teknisk/Android-fejl i v1`
- **Berørt opgave-ID & Flade / Golden / `fil:linje`:** `AP-09` & `AP-17` · Android 13–16 Predictive Back, `BackupScreen` Restore & `ModalBottomSheet` · `AndroidManifest.xml:17`, `ui/screens/backup/BackupScreen.kt:237-242`, `ui/screens/backup/BackupViewModel.kt:256-281`, `data/repository/BackupRepository.kt:291-314` & `ui/components/IronLogBottomSheet.kt:88-97`.
- **Kritisk analyse af problemet i Handlingsplan `v1`:**
  1. **Halv-afbrudt database-restore via TopBar `←` og manglende `NonCancellable`:** `AP-09` tilføjer `BackHandler(enabled = uiState.isWorking)` på `BackupScreen`, men glemmer at `CompactIndustrialTopBar` (`BackupScreen.kt:240`) stadig har en aktiv `onBack`-knap (`←`), og at `BackupViewModel.onRestoreUri` (`BackupViewModel.kt:260`) kører på `viewModelScope`! Endnu værre: i `BackupRepository.restore()` (`BackupRepository.kt:291-314`) kaldes `userPrefsRepository.importSnapshot(p.preferences)` på linje 312 *inde i* `db.withTransaction` lige før Room committer. Annulleres `viewModelScope` i præcis dette vindue, ruller Room SQLite-transaktionen tilbage, mens DataStore allerede har skrevet de nye præferencer — så telefonen efterlades med **blandet DataStore og gammel Room-DB**!
  2. **M3 `ModalBottomSheet` har sit eget `DialogWindow` og egen `PredictiveBackHandler`:** I `composeBom = 2026.01.00` opretter `ModalBottomSheet` (`IronLogBottomSheet.kt:88`) et separat Android-vindue med sin egen `OnBackInvokedDispatcher` og indbyggede predictive-back skalering, som kalder `onDismissRequest`. En `BackHandler` i hovedskærmen fanger *aldrig* Back mens et sheet er åbent, og en `BackHandler` *inde* i sheetets `content` konkurrerer med M3's egen `PredictiveBackHandler`.
  3. **IME-lukning vs. `BackHandler`-dialoger på API 33–36:** Når `enableOnBackInvokedCallback="true"` aktiveres, bør `BackHandler`s der åbner `"Discard changes?"`-dialoger (`AiExportScreen`, `EditExerciseScreen`) verificeres med åbent tastatur (`WindowInsets.isImeVisible`), så første Back på alle OEM-implementeringer lukker IME rent uden utilsigtet discard-prompt.
- **Konkret krav til revidering i Fase 7 (`v2`):**
  1. Pak `BackupRepository.restore()` (`BackupRepository.kt:287-314`) ind i `withContext(NonCancellable)` efter validering, og deaktiver/guard også TopBar `←` (`onBack`) på `BackupScreen` når `uiState.isWorking == true`.
  2. Specificér i `AP-09` & `AP-20`, at dirty-state interception på `IronLogBottomSheet` (`ExerciseNotesSheet`, `MuscleTargetEditorSheet` m.fl.) altid håndteres via `onDismissRequest` + `rememberModalBottomSheetState(confirmValueChange = ...)`, aldrig via konkurrerende `BackHandler`s mod `ModalBottomSheet`.
- **Anbefalet prioritet & effekt:** **P1 – Høj.** Sikrer atomar DB+DataStore-restore og ægte Android 14–16 Predictive Back-animationer på både skærme og sheets.

---

### `QA3-06` — `Ny UX/Layout-regression i v1`
- **Berørt opgave-ID & Flade / Golden / `fil:linje`:** `AP-20` · `ExerciseNotesSheet` & `IronLogSelectableRow` · `log-notes-history-dark.png`, `exercise-notes-dark.png` · `ui/screens/training/log/ExerciseNotesSheet.kt:213-285` & `ui/components/IronLogBottomSheet.kt:192-255`.
- **Kritisk analyse af problemet i Handlingsplan `v1`:**
  1. **`AP-20` sletter ved en fejl hele Note-historikken i `ExerciseNotesSheet`:** I `AP-20` (pkt. 6, linje 457) står: *"`ExerciseNotesSheet`: Får standard `IronLogSheetHeader` med `×`-lukknap, `IronLogSegmentedControl` (`["Setup note (pinned)", "Session note"]`) i stedet for `PrimaryTabRow`"*. Men kodelæsning i `ExerciseNotesSheet.kt:217-236` viser, at de to faner i dag er **`"Current note"`** (som allerede håndterer både session-note og `"Pin to exercise"`) og **`"History (${historicalNotes.size})"`** (liste over tidligere træningspas' noter)! Hvis en builder udskifter `PrimaryTabRow` med `["Setup note (pinned)", "Session note"]`, slettes hele `"History"`-fanen!
  2. **Duplikering af `IronLogSelectableRow` og token-brud:** `AP-20` (pkt. 6 & 8, linje 456, 459) beder om at oprette **`ny ui/components/IronLogSelectableRow.kt`** med `primary.copy(alpha = 0.08f)` række-tint. Men `IronLogSelectableRow` **eksisterer allerede** i `ui/components/IronLogBottomSheet.kt:192-255` med den låste designregel fra `DESIGN.md` §Grundregler 8 (`secondaryContainer` + `1.dp SelectedOutline`)! At oprette en ny `IronLogSelectableRow` i samme pakke `com.example.mymenuapp.ui.components` giver kompileringsfejl (`Conflicting overloads`) og bryder `DESIGN.md`!
- **Konkret krav til revidering i Fase 7 (`v2`):**
  1. Ret `AP-20` på `ExerciseNotesSheet` til at bevare de eksisterende to faner **`["Current note", "History (N)"]`** i `IronLogSegmentedControl`.
  2. Fjern `"ny ui/components/IronLogSelectableRow.kt"` fra `AP-20`; genbrug og udbyg i stedet den eksisterende `IronLogSelectableRow` i `IronLogBottomSheet.kt:192` med dens eksisterende `secondaryContainer` + `SelectedOutline`-tokens (tilføj kun visuel radio-ring vs. afrundet multi-select check-indikator i `leading`/`trailing`).
- **Anbefalet prioritet & effekt:** **P1 – Høj.** Forhindrer funktionstab af note-historik, kompileringskonflikt og design-drift.

---

### `QA3-07` — `Ny UX/Layout-regression i v1`
- **Berørt opgave-ID & Flade / Golden / `fil:linje`:** `AP-21` × `AP-25` · Låste/afsluttede `UnifiedSetRow`s på `Today` · `log-completed-readonly-dark.png` · `ui/screens/training/log/WorkoutSetRowComponents.kt:212, 238-261, 346-447, 608-622`.
- **Kritisk analyse af problemet i Handlingsplan `v1`:**
  `AP-21` og `AP-25` giver **direkte modstridende instrukser** for nøjagtig samme komponent (`UnifiedSetRow` når `isReadOnly == true`):
  - **`AP-21` (linje 485 & 492):** Kræver `clearAndSetSemantics { contentDescription = "Set 1: 100 kilograms for 5 reps at RPE 8, completed" }` på `UnifiedSetRow`, med acceptkriteriet *"låst `UnifiedSetRow` har præcis 1 semantisk knude med `0` disabled børn"*.
  - **`AP-25` (linje 578 & 589):** Kræver på samme låste sæt, at *"Tap på en låst `KG`-celle viser snackbaren `'Workout completed — unlock to edit'` med fungerende `'Edit'`-handling"*.
  - **Konsekvens hvis begge bygges som skrevet:** For at fange tap i `AP-25` må cellerne (eller rækken) være klikbare. Sættes `.clickable` på `SwipeAdjustCell`, mens `UnifiedSetRow` har `clearAndSetSemantics` *uden* `onClick`, fjerner `clearAndSetSemantics` alle børns klikhandlinger fra `AccessibilityNodeInfo`: seende brugere kan tappe for at låse op, mens **TalkBack- og Switch Access-brugere er 100 % afskåret fra `"Unlock to edit"` på sætrækkerne** — og en Compose UI-test med `onNodeWithText("100").performClick()` fejler, fordi teksten `"100"` er ryddet af `clearAndSetSemantics`!
- **Konkret krav til revidering i Fase 7 (`v2`):**
  Foren `AP-21` og `AP-25` i `UnifiedSetRow` (`WorkoutSetRowComponents.kt:238`): Når `isReadOnly == true`, slå `.clickable` helt fra på de 5 børneceller (ingen `enabled = false`-knapper!), og sæt `.clickable(onClickLabel = "Unlock workout to edit") { onLockedRowTap() }` + `.clearAndSetSemantics { contentDescription = "Set ..."; role = Role.Button; onClick(label = "Unlock workout to edit") { onLockedRowTap(); true } }` på selve `UnifiedSetRow`. Det giver **1 ren semantisk knude pr. række, 0 disabled børn og 100 % interaktionsparitet** mellem touch, TalkBack og Switch Access.
- **Anbefalet prioritet & effekt:** **P1 – Høj (Tilgængelighed & Testbarhed).** Løser direkte opgavekollision mellem `AP-21` og `AP-25`.

---

### `QA3-08` — `Teknisk/Android-fejl i v1`
- **Berørt opgave-ID & Flade / Golden / `fil:linje`:** `AP-21` · TalkBack-grafscrubbing på `Canvas` · `cycle-strip-13-dark.png` · `ui/screens/analytics/ExerciseDetailSheet.kt:403-439`, `ui/screens/analytics/LogBodyweightSheet.kt:554-600` & `ui/screens/training/volume/CycleStrip.kt:84-190`.
- **Kritisk analyse af problemet i Handlingsplan `v1`:**
  `AP-21` (linje 481, 483, 492) specificerer `semantics { setProgress }` på `InteractiveExerciseChart`, `BodyweightTrendSection` og `CycleStrip`, og tester det kun med `performSemanticsAction(SemanticsActions.SetProgress)`.
  **Dette virker IKKE i ægte Android TalkBack!** I Jetpack Composes `AndroidComposeViewAccessibilityDelegateCompat` oversættes en node kun til en justerbar Android-slider (`className = "android.widget.SeekBar"`, `RangeInfo` samt `AccessibilityNodeInfo.ACTION_SCROLL_FORWARD` / `ACTION_SCROLL_BACKWARD` — som er de handlinger TalkBack faktisk sender ved swipe op/ned og lydstyrketaster!), **når `progressBarRangeInfo = ProgressBarRangeInfo(...)` OGSÅ er sat på noden!**
  Sætter man kun `setProgress { ... }` uden `progressBarRangeInfo`, består en syntetisk `performSemanticsAction(SemanticsActions.SetProgress)`-enhedstest på JVM, men TalkBack på en fysisk Android-telefon behandler `Canvas`'et som et statisk billede uden slider-kontroller! Derudover vil TalkBack med `progressBarRangeInfo` automatisk læse `"<X> percent"` op i stedet for træningsdata, medmindre `stateDescription` eksplicit sættes til datapunktets tekst (fx `"Session 4 of 12, Nov 24: 105 kg e1RM"`). I `CycleStrip.kt:171-207` skal de dekorative akse-`Text`-rækker (`1..10` og `ACC/INT/PEAK/DEL`) samtidig skjules for unmerged semantik (`clearAndSetSemantics {}`), så de ikke fortsat skaber 14 overflødige læsestops.
- **Konkret krav til revidering i Fase 7 (`v2`):**
  Kræv i `AP-21` (og i acceptkriterierne!), at alle 3 komponenter sætter **alle tre** semantik-egenskaber samlet:
  1. `progressBarRangeInfo = ProgressBarRangeInfo(current = activeIndex.toFloat(), range = 0f..(points.lastIndex).toFloat(), steps = (points.size - 2).coerceAtLeast(0))` (når `points.size >= 2`),
  2. `stateDescription = "<Dato>: <værdi> (<sæt-detalje>)"` (overstyrer rå procentoplæsning i TalkBack),
  3. `setProgress { targetValue -> ...; true }`,
  samt at UI-testen asserter `SemanticsProperties.ProgressBarRangeInfo` *og* `SemanticsProperties.StateDescription` ud over `SemanticsActions.SetProgress`.
- **Anbefalet prioritet & effekt:** **P1 – Høj (Tilgængelighed).** Forskellen på reel TalkBack-funktionalitet på Android og en falsk grøn enhedstest.

---

### `QA3-09` — `Overset flade/fejl`
- **Berørt opgave-ID & Flade / Golden / `fil:linje`:** `NYT FUND` (berører `AP-19`, `AP-12`, `AP-21`, `AP-24`) · Visuel pixel-inspektion af `2.0×`-goldens & API 28–30 `Haze`-fallback · `shell-progress-2x-dark.png`, `shell-progress-2x-light.png`, `shell-today-2x-dark.png`, `shell-ai-export-2x-dark.png` · `nav/IronLogScaffold.kt:880-963, 1006-1039, 1107-1108` & `ui/screens/analytics/AiExportScreen.kt:552-583`.
- **Kritisk analyse af problemet i Handlingsplan `v1`:**
  Direkte pixel-inspektion af `*-2x-*.png`-goldens afslører **3 konkrete fejl**, som `v1` enten fejl diagnosticerer eller helt overser:
  1. **Ingen API `< 31` / no-blur fallback i `BottomNavBar` (`shell-progress-2x-dark.png` & `-light.png`):** I bunden af `shell-progress-2x-dark.png` bløder kortteksten `"Hard sets"` og `"412"` direkte igennem bag `Today`-ikonet i `BottomNavBar` uden blur! `AP-19` (linje 424) antager fejlagtigt at *"API < 31 fallback bruger for lav alpha (`0.94f`)"*, men kodelæsning i `IronLogScaffold.kt:1006-1039, 1107-1108` viser, at **der slet ikke findes nogen `Build.VERSION.SDK_INT < 31`-kontrol**! `hazeState` er altid non-null, så `BottomNavBar` bruger `BottomNavHazeOverlayAlpha = 0.85f` på Android 9–11 (`minSdk = 28`, hvor `RenderEffect`-blur ikke eksisterer i Android!) og i Robolectric.
  2. **TopBar- og statuslinje-kollision ved `2.0×` på `Today` (`shell-today-2x-dark.png`):** I `shell-today-2x-dark.png` klippes både titlen (`"Upper/Lower ..."`) og undertitlen (`"Intensification · Wk 3 · Tod..."` — selve ordet `"Today"` og dagtypen klippes væk!). Når `AP-12` (linje 268) yderligere vil placere en `"Muscles: 2/4 on target ▾"`-chip *ved siden af* `"42 min · 9/14 sets"` i `LiveSessionStatusLine` (`IronLogScaffold.kt:942`, som i dag er en enkelt `Row`), sprænges bredden på `360dp` ved `≥ 1.3×` skrift.
  3. **`PromptStatusRow` klemmer tom-status ved `2.0×` (`shell-ai-export-2x-dark.png`):** I `shell-ai-export-2x-dark.png` ligger `"No sessions in this period"` klemt på 2 smalle linjer til venstre for en deaktiveret `"View full prompt >"` i én vandret `Row` (`AiExportScreen.kt:558`).
- **Konkret krav til revidering i Fase 7 (`v2`):**
  1. I `AP-19` (`IronLogScaffold.kt:301, 1008, 1034`): Deaktivér både `Modifier.hazeSource` og `Modifier.hazeEffect` når `Build.VERSION.SDK_INT < Build.VERSION_CODES.S` (API < 31), og brug næsten-opak `navSurface.copy(alpha = 0.98f)` så underliggende tekst aldrig bløder ulæseligt igennem på Android 9–11.
  2. I `AP-12`: Gør `LiveSessionStatusLine` (`"42 min · 9/14 sets"` + `"Muscles: 2/4 on target ▾"`) til en `FlowRow`, og tillad `WorkoutLogTopBar`s undertitel `maxLines = 2` ved `fontScale >= 1.5f`.
  3. I `AP-24`: Skjul `"View full prompt >"` i `PromptStatusRow` når `generatedPrompt.isBlank()` (0 sessions), og ombryd `PromptStatusRow` vertikalt ved `fontScale >= 1.5f`.
- **Anbefalet prioritet & effekt:** **P1 – Høj.** Løser verificerede pixel- og læsbarhedsfejl ved `2.0×` og på Android 9–11.

---

### `QA3-10` — `Ny UX/Layout-regression i v1`
- **Berørt opgave-ID & Flade / Golden / `fil:linje`:** `AP-03` × `AP-11` × `AP-13` × `AP-21` × `AP-22` · Pladsbudget- og touch-target-kollision på `360dp` bredde og `640dp` højde · `workout-session-active-dark.png`, `shell-today-2x-dark.png`, `numpad-fit-640-dark.png`, `shell-rest-bar-running-dark.png` · `ui/screens/training/log/WorkoutSetRowComponents.kt:238-462, 740`, `ui/theme/Theme.kt:210-216`, `ui/components/CustomNumpad.kt:63, 144-210` & `nav/ScaffoldBars.kt:293-320`.
- **Kritisk analyse af problemet i Handlingsplan `v1`:**
  Når ændringerne i `AP-03`, `AP-11`, `AP-13`, `AP-21` og `AP-22` kombineres på en standard `360dp`-telefon, opstår **4 hårde geometriske kollisioner**:
  1. **5-kolonne `UnifiedSetRow` (`AP-13` + `AP-21`) × `34.sp` `displayMedium` (`AP-22`) sprænger `KG`-cellen:** På `360dp` skærmbredde er den indre rækkebredde i `ExerciseGridCard` `~296dp`, hvoraf faste kolonner (`SET` + `✓` + gaps) tager `~116dp` (`~180dp` tilbage til `KG`, `REPS`, `RPE`, dvs. `~72dp` til `KG`). `AP-13` indsætter en 5. klikbar `PREV`-kolonne (som ifølge `AP-21` *skal* have `>= 48.dp` touch-bredde + `6.dp` gap = `54.dp`), hvilket krymper `KG`-cellen til **`~50dp`**! Samtidig ændrer **`AP-22` (linje 503)** `MaterialTheme.typography.displayMedium` fra **`24.sp` til `34.sp`** — men i `WorkoutSetRowComponents.kt:740` (`isEditing -> MaterialTheme.typography.displayMedium`) og `PostSessionFlashScreen.kt:627` (`StatTile`) bruges `displayMedium` direkte til sætcellens og stat-kortets tal! `"102.5"` i `34.sp` inde i en `50dp` celle kollapser totalt!
  2. **`AP-03` krymper `CustomNumpad`-taster til `44.dp` — bryder `AP-21` (`>= 48.dp`) og `#55`/`#144.4`:** `AP-03` (linje 65, 70) sætter tastehøjden på portrætskærme `< 700.dp` til **`44.dp`**. Det bryder direkte Androids `48dp` tilgængelighedskrav, bryder `AP-21`'s eget acceptkriterium (*"alle klikbare mål har touch bounds >= 48.dp × 48.dp"*), bryder `owner_decisions.md` `#55` (`56.dp`) og øger fejltryk med svedige fingre!
  3. **`NumpadEchoStrip` overfyldes på `360dp` og `304dp` side-dock (`AP-03` + `AP-11` + `AP-13`):** `numpad-fit-640-dark.png` viser, at `[Cancel] KG 150 Squat · Set 3` allerede udfylder 100 % af `328dp`. `AP-13` (linje 292) vil tilføje endnu en `"Done"`-knap i selvsamme `NumpadEchoStrip` (+ `AP-11` selection-pille/caret), som endda kun er `272dp` indvendigt i `AP-03`s `304dp` landscape-panel!
  4. **`RestTimerBar` underlinje i `AP-13` uafstemt med `AP-07`:** `AP-13` (linje 294) tilføjer en klikbar underlinje `"Next: Set 2 · 140 kg × 5"` under `1:42` i `RestTimerBar`. I `shell-rest-bar-running-dark.png` optager `[3:00 ▾] [+30] [Skip]` ~65 % af bredden til højre, så venstre kolonne kun har `~105dp` — alt for smalt til `"Next: Set 2 · 140 kg × 5"`, og et klik på teksten kolliderer med `TimerReadout`s eksisterende `onClick` (`"Change rest interval"`, `ScaffoldBars.kt:308`).
- **Konkret krav til revidering i Fase 7 (`v2`):**
  1. **`AP-22`:** Før `displayMedium` ændres til `34.sp`, opret et dedikeret token `IronLogActiveCellValue` (`24.sp`, weight `800`, `activeCellFamily`) til `SwipeAdjustCell` og `IronLogHeroValue` (`24.sp`) til `StatTile`, så sæt-gitteret og rapportkortene *aldrig* blæses op til `34.sp`!
  2. **`AP-13`:** Tilføj **ikke** en 5. vertikal kolonne på `< 400.dp` portrætskærme; vis i stedet forrige pas' sæt som en kompakt, klikbar kontekst-chip/mikrolinje under de åbne celler (eller kun som 5. kolonne når `cardWidth >= 400.dp && fontScale == 1.0f`).
  3. **`AP-03`:** Hold altid numpad-taster `>= 48.dp` i kompakt portræt (`48.dp` i stedet for `44.dp` sparer stadig `32.dp` uden at bryde WCAG/Android `48dp`-kravet; standard `>= 700.dp` beholder `56.dp` `#55`).
  4. **`AP-13` & `AP-07`:** Hold `NumpadEchoStrip` fri for ekstra `"Done"`-knap (brug et rent `×` `48dp` ikon for Cancel, så `"Save"`/`"Next →"`/`"Log ✓"` deles rent i handlingskolonnen), og placer eventuel `"Next: Set 2 · 140 kg × 5"` som en top-strip over knapperækken i `RestTimerBar` koordineret med `AP-07`.
- **Anbefalet prioritet & effekt:** **P0/P1 – Kritisk layoutsikring.** Forhindrer at 5 gode enkeltopgaver smadrer `Today`-skærmen på `360dp`-telefoner.

---

### `QA3-11` — `Teknisk/Android-fejl i v1` (Ejerkonflikter & Falske Kodepræmisser)
- **Berørt opgave-ID & Flade / Golden / `fil:linje`:** `AP-19`, `AP-27`, `AP-30`, `AP-33` · `docs/redesign/owner_decisions.md` `#25/#77`, `#96`, `#108`, `#110`, `#141`, `#144.7` · `exercise-library-large-font-dark.png`, `post-session-report-large-font-dark.png` · `ui/screens/training/volume/MuscleTargetEditorSheet.kt:370` & `ui/screens/training/log/PostSessionFlashScreen.kt:310-345`.
- **Kritisk analyse af problemet i Handlingsplan `v1`:**
  Jf. `AGENTS.md` §4 *Præmisser* og `verificer-paastand` indeholder `v1` **3 direkte brud på gældende ejerbeslutninger** (heraf én låst for blot 2 dage siden i `#144`!) samt **2 falske kodepræmisser**:
  1. **`[EJERKONFLIKT #108, #110 & #144.7]` i `AP-19` (linje 427, 429) og `AP-33` (linje 765):** `v1` kræver at negativt delta i `E1rmSparkline` farves **rødt (`deltaKg < 0 -> error`)**. Ejerbeslutning `#108` og `#144.7` (2026-12-09) fastslår eksplicit: *"`tertiary` ved fremgang, `onSurfaceVariant` ved tilbagegang, aldrig rødt (`DESIGN.md:205` består)"*! (Synkroniseringen mellem positivt vist `+3 kg`/`+7 kg` endpoint-delta og grøn `tertiary` er derimod 100 % rigtig).
  2. **`[EJERKONFLIKT #96 & #141]` + falsk præmis i `AP-27` (linje 619–622):** `AP-27` påstår at `ExerciseLibraryScreen` mangler favoritstjerne `★` og kræver `"e1RM 107.5 kg"` vist på alle rækker i biblioteket. Men `exercise-library-large-font-dark.png` viser, at **favoritstjernen `★` allerede vises på rækkerne**, og `#96` fastslår eksplicit *"Øvelsesbibliotekets rækker viser ikke e1RM"* (i `#141` blev e1RM netop optimeret til on-demand load kun ved `openBrandPicker`, `PROJEKTKORT.md:28`)!
  3. **`[EJERKONFLIKT #25/#77 & #124]` + opfundet klassenavn i `AP-33` (linje 771, 774):** `AP-33` kræver at `CompletedVolumeCalculator` tæller sekundære muskler med vægt `0.5` for at matche `VolumeCalculator`. Men `VolumeCalculator` findes ikke (`PlannedVolumeCalculator.kt` bruges), og både `#25/#77` og UI-teksten i `MuscleTargetEditorSheet.kt:370` fastslår: **`"Only primary muscles count."`** (`1.0` primær, `0.0` sekundær)! Hvis `Progress` tæller `0.5` sekundær volumen, vil tallene aldrig stemme med `Today` eller `Volume Cockpit`!
  4. **Falsk 3-kolonne-præmis i `AP-30` (linje 690, 695) & allerede bygget feature i `AP-33` (linje 759):** `AP-30` skriver at `PostSessionFlashScreen` klemmer 3 `StatTile`s på én række — men `PostSessionFlashScreen.kt:310-345` og `post-session-report-large-font-dark.png` er allerede et **2×2 grid** (2 kolonner). Og `AP-33` påstår at periodevælgeren mangler `Custom` datointerval og at `ExerciseDetailSheet` mangler `Edit exercise`-genvej — begge dele blev allerede bygget i `#128.4` (`PROJEKTKORT.md:29` `CustomDateRangeSheet.kt`!).
- **Konkret krav til revidering i Fase 7 (`v2`):**
  1. I `AP-19` & `AP-33`: Farv `deltaKg > 0` med `tertiary` (grøn) og `deltaKg <= 0` med `onSurfaceVariant` / `outline` (**aldrig `error`/rød**, overholder `#108`/`#144.7`).
  2. I `AP-27`: Fjern `e1RM` på biblioteksrækker (`#96`/`#141` står) og fjern den falske påstand om manglende `★`.
  3. I `AP-33`: `CompletedVolumeCalculator` **skal** tælle kun primære muskler (`1.0`, `0.0` sekundære) i 100 % paritet med `PlannedVolumeCalculator` og `#25/#77`, og genbruge eksisterende `CustomDateRangeSheet` / `Edit exercise`.
  4. I `AP-30`: Ret beskrivelsen af `PostSessionFlashScreen` `StatTile`s fra `3 → 1` til `2×2 → 1 kolonne` ved `fontScale >= 1.7f`.
- **Anbefalet prioritet & effekt:** **P0/P1 – Kritisk kontraktsikring.** Forhindrer direkte brud på ejerbeslutninger og domæneinkonsistens i volumenberegningen.

---

### `QA3-12` — `Teknisk/Android-fejl i v1`
- **Berørt opgave-ID & Flade / Golden / `fil:linje`:** `AP-01` · `LogBodyweightSheet` (`CenteredBodyweightInput`) · `progress-bodyweight-sheet-dark.png` · `ui/screens/analytics/LogBodyweightSheet.kt:488-551`.
- **Kritisk analyse af problemet i Handlingsplan `v1`:**
  `AP-01` fjerner korrekt `.width(IntrinsicSize.Min)`, men foreslår i pkt. 6 (linje 18) at lægge en transparent måle-`Text` ind i `BasicTextField`s `decorationBox` sammen med `widthIn(min = 64.dp, max = 160.dp)`. Det har **to tekniske Compose-fejl**:
  1. I Compose `BasicTextField` måles `CoreTextField` (`innerTextField`) *før* `decorationBox` med `BasicTextField`s egne `Constraints` (`min = 64.dp, max = 160.dp`). En søskende-`Text` inde i `decorationBox` indsnævrer *ikke* `innerTextField`s bredde til `160.dp`, så med `TextAlign.End` (`LogBodyweightSheet.kt:531`) skubbes tallet og `"kg"` skævt mod højre, eller også klippes første ciffer med `2.dp` når tekst-cursoren tændes hvis bredden låses eksakt til tekstbredden uden cursor-buffer!
  2. **Ny `2.0×` skaleringsregression:** Ved `fontScale = 2.0f` er `headlineMedium` (`22.sp`) `44.dp` høj, og 6 tegn (`"124.85"`) fylder **`~175–185.dp`** — så `AP-01`s hardcodede loft `max = 160.dp` **genindfører ciffer-trunkering ved `2.0×` fontScale**!
- **Konkret krav til revidering i Fase 7 (`v2`):**
  Fjern loftet `max = 160.dp` på `BasicTextField`! Brug enten:
  - En centreret `BasicTextField(modifier = Modifier.fillMaxWidth())` med `TextAlign.Center` og en ren `VisualTransformation` der tilføjer `" kg"` i `onSurfaceVariant` (0 manuel breddemåling, 0 cursor-klip, perfekt centrering på både `1.0×` og `2.0×`), **eller**
  - `rememberTextMeasurer()` der måler `textInput.ifEmpty { "00.0" }` + **`8.dp` cursor-margin** uden øvre `160.dp`-loft (kun begrænset af kortets indre bredde minus `"kg"`). Tilføj `fontScale = 2.0f` med `"124.85"` til `AP-01`s acceptkriterier!
- **Anbefalet prioritet & effekt:** **P0 – Kritisk.** Sikrer at P0-rettelsen virker fejlfrit ved både `1.0×` og `2.0×`.

---

### `QA3-13` — `Teknisk/Android-fejl i v1`
- **Berørt opgave-ID & Flade / Golden / `fil:linje`:** `AP-08` · Android 15 Edge-to-Edge, `core-splashscreen` & `PostSessionFlashScreen` bund-insets · `post-session-report-large-font-dark.png`, `shell-ai-export-2x-dark.png` · `nav/IronLogScaffold.kt:406-431`, `ui/screens/training/log/PostSessionFlashScreen.kt:184-209`, `ui/theme/Theme.kt:528-536`, `MainActivity.kt:61-103` & `res/values/themes.xml:1-5`.
- **Kritisk analyse af problemet i Handlingsplan `v1`:**
  1. **Overset rodårsag i `IronLogScaffold.kt:407-408` for `PostSessionFlashScreen`:** `AP-08` vil fjerne dobbelt `navigationBarsPadding` i `PostSessionFlashScreen.kt:195`, men overser *hvorfor* dobbelt-paddingen opstår: Når et pas afsluttes (`isSessionFinished == true`), står brugeren stadig på `Screen.WorkoutUnified` (`onLog == true` i `IronLogScaffold.kt:407`). Fordi `IronLogScaffold` skjuler både sin `topBar` og `bottomBar` under `isSessionFinished`, indeholder `IronLogScaffold`s `innerPadding` rå `WindowInsets.systemBars` (inkl. bundens `navigationBars`), som `.padding(navPadding)` (`linje 426`) påfører *rundt om hele `TrainingProgramNavHost`*! Dermed afskæres `PostSessionFlashScreen`s bund-`Surface` fra skærmens fysiske bundkant på nøjagtig samme måde som `AiStudioBottomBarSurface`!
  2. **Ufuldstændig `core-splashscreen`-opsætning:** `AP-08` nævner `installSplashScreen()` og `values-night/themes.xml`, men i `androidx.core:core-splashscreen:1.0.1` *skal* opstarts-temaet arve fra `Theme.SplashScreen` med `<item name="postSplashScreenTheme">@style/Theme.IronLog</item>` (ellers skifter Activityen aldrig tilbage til `Theme.IronLog` eller fejler på API 28–30!).
  3. **Halv oprydning i `Theme.kt:528-536`:** `AP-08` sletter kun linje 532 (`window.statusBarColor`), men lader `SideEffect`en i `Theme.kt:533-534` stå og mutere `isAppearanceLightStatusBars` uden `isAppearanceLightNavigationBars` — selvom `MainActivity.kt:94-102` allerede håndterer *både* status- og navigationsbar-ikoner rent via `ComponentActivity.enableEdgeToEdge`.
- **Konkret krav til revidering i Fase 7 (`v2`):**
  1. I `IronLogScaffold.kt:407-408`: Sæt `val padBottomInScaffold = onLog && !scaffoldState.isSessionFinished`, så `PostSessionFlashScreen` (ligesom `AiExportScreen`) får `PaddingValues(top = ...)` når den selv tegner fuldskærm, eller lad `PostSessionFlashScreen` strække sin bund-`Surface` til fysisk bund med 1× `navigationBarsPadding()`.
  2. Specificér `Theme.IronLog.Starting` (`parent="Theme.SplashScreen"`, `windowSplashScreenBackground`, `windowSplashScreenAnimatedIcon`, `postSplashScreenTheme="@style/Theme.IronLog"`) i både `values/themes.xml` og `values-night/themes.xml` samt på `MainActivity` i `AndroidManifest.xml`.
  3. Fjern hele `SideEffect`-blokken i `Theme.kt:528-536` (behold ren `enableEdgeToEdge` i `MainActivity.kt`).
- **Anbefalet prioritet & effekt:** **P1 – Høj.** Sikrer ægte edge-to-edge uden bundhuller og fejlfri splash-opstart på API 28–36.

---

### `QA3-14` — `Teknisk/Android-fejl i v1`
- **Berørt opgave-ID & Flade / Golden / `fil:linje`:** `AP-18` · Koldstarts-`DataSeeder` & FGS-gendannelse efter Process Death · `MyMenuApp/MyMenuApp.kt:22-34`, `data/seed/DataSeeder.kt:11-31`, `domain/TimerManager.kt:73-110` & `ui/screens/training/log/WorkoutSessionViewModel.kt:355-389`.
- **Kritisk analyse af problemet i Handlingsplan `v1`:**
  1. **`DataSeeder.isReady`-gate straffer 99,9 % af alle koldstarter:** `AP-18` (linje 405) vil holde skærmenes skeleton tændt ved opstart indtil `DataSeeder.isReady` bliver `true`. Men `DataSeeder.seedDatabaseIfEmpty()` (`DataSeeder.kt:18`) starter med et asynkront DataStore-diskread (`prefs.isDataSeeded()`). For eksisterende brugere (alle starter efter dag 1!) vil en global `isReady == false`-gate forsinke første indholdsvisning (TTID) og tvinge et unødigt skeleton-frame ind, selv når Room allerede har data klar! Desuden må `prefs.markDataSeeded()` (DataStore I/O) ikke kaldes *inde i* `db.withTransaction`, hvor den holder SQLite write-locken.
  2. **Tabt `nextSet`-kontekst og FGS-exception ved gendannelse efter Process Death:** `AP-18` (linje 403, 409) gemmer `timer_total_seconds` i DataStore og genstarter `WorkoutTimerService` i `ON_START`. Men:
     - `nextSet` (`EXTRA_EXERCISE`, `EXTRA_SET_NUMBER`, `EXTRA_WEIGHT_KG`, `EXTRA_REPS`, `EXTRA_RPE`) sendes i dag *kun* som `Intent`-extras fra `WorkoutSessionViewModel.startRestTimerService()` (`WorkoutSessionViewModel.kt:367-386`) og persisteres ingen steder! Efter process death vågner `WorkoutTimerService` derfor med `nextSet = null`, hvilket bryder både `AP-02`s låseskærmstekst og `AP-35`s `"✓ Log Set"`-handling!
     - På Android 12+ kan en Activity ramme `ON_START` mens telefonens skærm endnu er låst (bag keyguard), hvor OS stadig klassificerer appen som baggrund og kan kaste `ForegroundServiceStartNotAllowedException`.
- **Konkret krav til revidering i Fase 7 (`v2`):**
  1. Lad `DataSeeder` injicere `AppDatabase`, kør kun selve `seedExercises` + `saveFullProgram` i `db.withTransaction`, kald `prefs.markDataSeeded()` *efter* commit, og brug **kun** `!dataSeeder.isReady` til at undertrykke *Empty State* når en Room-liste er tom (`items.isEmpty() && !isSeederReady`) — blokér aldrig visning af eksisterende Room-data!
  2. Persistér aktiv `TimerNextSetSnapshot` sammen med `timer_deadline_ms` og `timer_total_seconds` i `UserPreferencesRepository` (ryddes ved `clearTimerDeadline()`), og genstart `WorkoutTimerService` fra `LifecycleResumeEffect` (`ON_RESUME`) med defensiv `runCatching` mod `ForegroundServiceStartNotAllowedException`.
- **Anbefalet prioritet & effekt:** **P1 – Høj.** Hurtig koldstart (~0,8s bevares) og komplet timer-gendannelse efter process death.

---

### `QA3-15` — `Bedre/enklere UI-koncept` & `Prioriterings-/Rækkefølgefejl`
- **Berørt opgave-ID & Flade / Golden / `fil:linje`:** `AP-28` × `AP-34` · `ProgramBuilderScreen` ↔ `VolumeCockpitScreen` Navigation & Foldable 2-Pane · `ui/screens/training/program/create/ProgramBuilderScreen.kt:173-188` & `nav/IronLogScaffold.kt:201-228`.
- **Kritisk analyse af problemet i Handlingsplan `v1`:**
  `AP-28` foreslår at trække `VolumeCockpitScreen` ud som en selvstændig `@Serializable` `NavHost`-destination `Screen.VolumeCockpit(programId: Long)` for at løse to små problemer: (1) `ProgramBuilderScreen` mister `LazyListState` scroll-position pga. tidligt `return` på linje 186, og (2) `BottomNavBar` skjules ikke konsistent.
  Men kodelæsning i `ProgramBuilderScreen.kt:173-187` viser, at `AP-28`s løsning er **overkompliceret og skaber 3 nye arkitekturbrud**:
  1. `ProgramBuilderViewModel` implementerer selv `VolumeCockpitHost` og `VolumeCockpitEditorHost` (`ProgramBuilderScreen.kt:181-182`) og holder ugemte lokale kladder — herunder helt nye programmer med **`programId = -1L`**, som endnu ikke findes i Room! En separat rute `Screen.VolumeCockpit(programId)` tvinger planen ud i en skrøbelig cross-backstack `ProgramDraftHolder`.
  2. **Direkte kollision med `AP-34` (Foldables):** På en Galaxy Z Fold / Pixel Fold (`AP-34` pkt. 6.2) vises `ProgramBuilder` (venstre) og `VolumeCockpit` (højre) side-om-side ved `width >= 720.dp`. Hvis brugeren på foldet yderskærm (`380dp`) har pushet `Screen.VolumeCockpit` på `NavHost`-backstacken og derefter **folder telefonen ud**, står `NavController` låst på `Screen.VolumeCockpit`-ruten i stedet for 2-pane `Screen.ProgramOverview`!
  3. Hele scroll- og bundbar-problemet skyldes *udelukkende*, at `rememberLazyListState()` kaldes *under* `if (uiState.showVolumeCockpit) { ...; return }` i `ProgramBuilderScreen.kt:186`, og at `builderNavHiddenFlow` i `IronLogScaffold.kt:204` kun tjekker `it.expandedDayId != null`!
- **Konkret krav til revidering i Fase 7 (`v2`):**
  Erstat rute-udskillelsen i `AP-28` med den rene, pane-kompatible 4-linjers løsning:
  1. Hoist `val listState = rememberLazyListState()` op *før* `if (uiState.showVolumeCockpit)` i `ProgramBuilderScreen.kt:173` (bevarer 100 % pixel-scrollposition!) og opdatér `IronLogScaffold.kt:204` til `it.expandedDayId != null || it.showVolumeCockpit` (skjuler altid `BottomNavBar`).
  2. Udskil `VolumeCockpitPane` som ren composable i samme `ProgramBuilderViewModel`-scope, så `AP-34` blot skifter mellem `if (isTwoPane) Row { BuilderPane(listState); VolumeCockpitPane() }` og single-pane toggle med `AnimatedContent` (styret af `motionEnabled()`) — understøtter både `programId = -1L` og live fold/unfold uden backstack-desynk! Behold resten af `AP-28` (M3 transitions + typede `NavResults` med `exerciseId: Long`).
- **Anbefalet prioritet & effekt:** **P2 (eliminerer høj risiko og sparer >300 linjers boilerplate før `AP-34`).**

---

### `QA3-16` — `Teknisk/Android-fejl i v1` & `Manglende acceptkriterier`
- **Berørt opgave-ID & Flade / Golden / `fil:linje`:** `AP-31` & `AP-36` · `FileProvider` XML, Android 14/15 Health Connect Manifest & Per-App Language (`Locale.US`-kontrakt) · `res/xml/file_paths.xml:1-6`, `ui/screens/analytics/AiExportViewModel.kt:261-270, 378-388, 449-455`, `AndroidManifest.xml:4-55` & `ui/screens/training/volume/MuscleTargetEditorSheet.kt:275`.
- **Kritisk analyse af problemet i Handlingsplan `v1`:**
  1. **`AP-31` overskriver eksisterende `res/xml/file_paths.xml` og krakker AI CSV-eksport:** `AP-31` (linje 721, 726) specificerer *"ny `res/xml/file_paths.xml`"* med sti `cacheDir/shares/`. Men `res/xml/file_paths.xml` **eksisterer allerede** og eksponerer `<cache-path name="csv_exports" path="exports" />` for `AiExportViewModel.onShareCsvClicked()` (`AiExportViewModel.kt:378, 450`)! Overskrives `file_paths.xml` med `shares/`, crasher `AiExportViewModel.onShareCsvClicked()` øjeblikkeligt med `IllegalArgumentException`! Bemærk samtidig en eksisterende livscyklus-bug i `AiExportViewModel.onCleared()` (`linje 267`): den sletter `cacheDir/exports` rekursivt det sekund brugeren navigerer tilbage, hvilket kan slette CSV-filen *før* modtager-appen fra Android Sharesheet har færdiglæst `content://`-streamen!
  2. **`AP-36` mangler obligatoriske Android 14/15 (`targetSdk = 35`) Health Connect Manifest-deklarationer:** På Android 14+ er Health Connect et OS-framework-modul. Uden (a) `android.permission.health.READ_WEIGHT` / `READ_SLEEP` / `WRITE_EXERCISE` i Manifestet, (b) en Activity med `androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE`, **og** (c) et `<activity-alias>` på API 34+ for `android.intent.action.VIEW_PERMISSION_USAGE` + kategori `android.intent.category.HEALTH_PERMISSIONS`, **afviser Android 14/15 tavst at vise Health Connect-tilladelsesdialogen**!
  3. **`AP-36` `locales_config.xml` uden `Locale.US`-gate:** Aktiveres Android 13+ Per-App Language (fx Dansk) på `MainActivity` (`ComponentActivity`), skifter `Locale.getDefault()` til `da_DK` (komma-decimaler `82,5` og lokale `lowercase()`-regler — se fx `MuscleTargetEditorSheet.kt:275` `muscle.name.lowercase()` uden `Locale.ENGLISH`!). Uden en statisk `:app:designRules`-gate for `Locale.US`/`Locale.ENGLISH` på al tal-/DB-formatering bryder lokaliseret UI `AGENTS.md` §4 *Domæne*.
- **Konkret krav til revidering i Fase 7 (`v2`):**
  1. I `AP-31`: **Udvid** (overskriv aldrig!) `res/xml/file_paths.xml` med `<cache-path name="workout_shares" path="shares" />` ved siden af `<cache-path name="csv_exports" path="exports" />`, og udskift sletningen i `AiExportViewModel.onCleared()` med TTL-oprydning (`> 24 timer`) ved opstart/ny eksport.
  2. I `AP-36`: Tilføj de eksakte Android 14/15 Health Connect Manifest-krav (`ACTION_SHOW_PERMISSIONS_RATIONALE` + API 34+ `VIEW_PERMISSION_USAGE` / `HEALTH_PERMISSIONS` `<activity-alias>`) samt en statisk `LOCALE-explicit`-regel i `gradle/design-rules.gradle.kts` (forbyder `String.format(` og `.lowercase()/.uppercase()` uden eksplicit `Locale` i `app/src/main/`).
- **Anbefalet prioritet & effekt:** **P3 / P4.** Forhindrer `FileProvider`-crash, tavse Health Connect-fejl på Android 14–16 og locale-korruption.

---

Skills: verificer-paastand, ux-qa, ui-measure, edge-to-edge, adaptive · fravalgt: ux-review (ingen ADB/telefon tilladt), ui-builder/domain-builder (read-only QA-runde)