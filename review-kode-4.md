# IronLog — Teknisk Kodegennemgang (`review-kode-4.md`)

- **Startcommit:** `ad371b6d` (`redesign`)
- **Dato:** 2026-11-01
- **Omfang:** Hele `app/src/main/**` (186 Kotlin-filer + manifest/res/assets), `app/src/test/**` (131 testfiler), `app/build.gradle.kts` og `app/proguard-rules.pro`
- **Metode:** Uafhængig statisk kodegennemgang fra kilden uden støtte i tidligere reviews eller beslutningslogge. Alle fund er verificeret direkte mod produktionskode og testkode med præcis `fil:linje` og kaldsvej fra skærm/entry-point og ned.

---

## 1. Resumé

### 1.1 Helhedsdom
IronLog (`ad371b6d`) har en stærk domænekerne, høj testdækning og en konsekvent design- og formateringsdisciplin (`Locale.US`, skalerbare touch-targets med `heightIn(min = ...)`, eksplicitte Room-migrationer `6→16` uden destruktivt fallback og en eksemplarisk, selvreparerende backup/restore-pipeline).

Kerneudfordringen i kodebasen ligger i **mødet mellem asynkron tilstand, optimistiske in-memory caches og dublerede beregningsveje**:
1. **To `P0`-fejl i kerneflows (Log og Program Builder)** kan føre til direkte tab af brugerens arbejde eller proces-crash midt i et logget sæt.
2. **Flere `P1`-divergenser i domæne- og DAO-laget** gør, at samme nøgletal (opvarmningsfilter `isWarmup`, e1RM/PR, kropsvægt-interpolation, Hard Sets, RPE-compliance, rotationslængde og planlagte sæt ved blok-/ugeskift) beregnes forskelligt mellem Today, Progress, Volume Cockpit, Post-Session Summary og AI-rapporten.
3. **Cache-invalidering og optimistiske temp-ID'er i Today (`WorkoutSession*`)** har huller ved faneskift (`firstResume` i `WorkoutCalendarScreen`), ved hurtig redigering af netop tilføjede øvelser (`tempSetId < 0` uden `resolvedBackoffIds`), ved in-place øvelsesskift (`confirmSwapFromLibrary`/`undoSwap`) og ved kaskadesletning af auto-backoffs.
4. **En privat træningsdatabase på 2,31 MB (`fitnotes_import.sql`)** samt 4,65 MB ubrugte billed-/lydfiler ligger ufiltreret i `app/src/main/assets/` og `res/raw/` og pakkes ind i enhver bygget APK.

**Samlet fundoversigt:** **71 verificerede fund** fordelt på **2 `P0`**, **29 `P1`**, **27 `P2`** og **13 `P3`**.

---

### 1.2 De 5 alvorligste fund

1. **`DATA-01` (`P0`) — Auto-save race condition i Program Builder sletter brugerens seneste ændring ved Tilbage:**
   I `ProgramBuilderViewModel.kt:452-465, 710-726, 783-794` afvikles `performSave()` inde i `saveMutex.withLock` med to `withContext(NonCancellable)`-blokke (`:712`, `:718`). Hvis brugeren foretager ændring B, mens auto-save Job #1 skriver ændring A til Room, annulleres Job #1 (`autoSaveJob?.cancel()`), og `isDirty` sættes til `true`. Men fordi `withContext(NonCancellable)` ikke kaster `CancellationException` ved normal afslutning, og `saveMutex.withLock` ikke suspenderer ved unlock, fortsætter det annullerede Job #1 til linje 464 og sætter `_uiState.update { it.copy(isDirty = false) }` *efter* ændring B. Trykker brugeren Tilbage inden 1,5 sekund, er `BackHandler(enabled = uiState.isDirty)` deaktiveret, og `flushPendingSave()` returnerer straks på `:787` (`if (!_uiState.value.isDirty) return`). Ændring B går permanent tabt.
2. **`STATE-01` (`P0`) — Ufanget `ForegroundServiceStartNotAllowedException` i `toggleSetCompleted` dropper DB-skrivning af logget sæt og crasher appen:**
   I `WorkoutSessionToggle.kt:72-172` opdaterer `toggleSetCompleted` først `pageCache` optimistisk i RAM (`:83-161`), suspenderer derefter på `userPrefsRepository.getExerciseRestSeconds(it).first()` (`:164`) og kalder `startExerciseRestTimer(own)` / `startRestTimer(timerDuration)` (`:165`) **før** DB-skrivningen sendes til `toggleDbChannel.trySend` på `:172`. I `WorkoutSessionViewModel.kt:334` kaldes `context.startForegroundService(intent)` **uden `runCatching`** (i modsætning til `stopRestTimer()` på `WorkoutSessionToggle.kt:54`). Afviser Android 12–15 forgrundstjenesten (fx når brugeren låser skærmen idet sættet afkrydses), kaster coroutinen før linje 172: sættet gemmes aldrig i Room, og den ufangede exception crasher processen.
3. **`CACHE-01` (`P1`) — `var firstResume = true` i `WorkoutCalendarScreen.kt:121-125` sluger `ON_RESUME` ved tilbagevenden fra andre faner og skærme:**
   `WorkoutSessionViewModel` er scopet til `Screen.WorkoutUnified` og overlever på backstacken, mens `WorkoutCalendarScreen` forlader composition ved skift til Exercises, Program Builder, Volume Cockpit eller Backup/Restore. Når brugeren vender tilbage til Today, oprettes en ny lokal `var firstResume = true` i `DisposableEffect(lifecycleOwner)` (`:121`), som sluger det initiale `ON_RESUME`-event uden at kalde `viewModel.onResume()`. Kombineret med `preloadDates` (`WorkoutSessionPages.kt:79-80`), der springer datoer i `pageCache` over, bliver omdøbte øvelser, ændret udstyr/increment, programrettelser og gendannet backup hængende med forældede data i Today.
4. **`BUG-01` / `BUG-04` (`P1`) — Modstridende opvarmnings- (`isWarmup`), e1RM- og kropsvægt-beregninger på tværs af appen:**
   - Opvarmningsgrænsen (`weight < exMax * 0.4`) beregner `exMax` over **hele eksportvinduet / hele historikken** i `AiReportEngine.calculateGlobalMax` (`:765-772`), `ActualRepPrCalculator.calculate` (`:12-13`), `AiExportViewModel.generateCsvToFile` (`:300-307`) og `AnalyticsRepository.getMuscleVolume` (`:279-280`), men **pr. træningspas** i `AiExportDataLoader.kt:165` og `AiReportEngine.buildTrendFromWorkouts` (`:793`). En let deload-/genoptræningsdag (< 40 % af periodens topvægt) tæller derfor med som hard sets i `WEEKLY VOLUME`, men droppes som `"No working sets logged: warm-up sets only"` under `TRAINING LOG` i selvsamme rapport.
   - I `ProgressScreen` (`AnalyticsViewModel.kt:325-338, 473` og `RelativeStrength.kt:87-95`) bruges 3 forskellige kropsvægt-algoritmer: `setupKeyLiftPrFlow` falder ved hul > 21 dage igennem til `return before?.kg ?: after?.kg` (bruger månedgamle eller fremtidige vejninger!), `loadPrs` glemmer at sende `weighIns` til `PrCalculator.findPrs(bests)`, og `RelativeStrengthCalculator` har 0 dages carry-forward efter seneste vejning.
5. **`SEC-01` (`P1`) — 2,31 MB privat træningshistorik (`fitnotes_import.sql`) pakkes ufiltreret ind i enhver APK:**
   `app/src/main/assets/fitnotes_import.sql` (9.948 linjer, 6.740 loggede sæt med datoer og personlige noter i klartekst) samt 8 andre ubrugte billed-/lyd-/SQL-filer (i alt **6,96 MB**) ligger i `app/src/main/assets/` og `app/src/main/res/raw/` med 0 referencer i produktionskoden og distribueres i både debug- og release-APK'er.

---

### 1.3 De 3 stærkeste sider af koden

1. **Atomisk, størrelsesbegrænset og selvreparerende Backup & Restore (`BackupRepository.kt:32-255` + `ZeroIdNormalizer.kt:16-143`):**
   Importen håndhæver et skarpt 25 MB stream-loft (`readBounded`, `:101-114`), normaliserer legacy `id == 0`-rækker med fuld omskrivning af alle child-foreign-keys i én ren funktion (`ZeroIdNormalizer`), validerer samtlige fremmednøgler og enums in-memory *før* nogen transaktion åbnes (`validateSemantics`, `:153-184`), skriver en pre-restore sikkerhedskopi til disk (`writePreRestoreCopy`, `:186-202`), afvikler selve gendannelsen i én `db.withTransaction` (`:228-246`) og ruller automatisk tilbage til pre-restore-kopien, hvis transaktionen eller DataStore-importen fejler (`:149-151`).
2. **Funktionel tilstandskerne i Log (`WorkoutSessionLogic.kt`) og diff-baseret programopdatering (`ProgramDao.kt:190-268`):**
   Sæt-afkrydsning, auto-backoff-generering, fjernelse af utickede backoffs og PR-detektion er udskilt i den rene funktion `computeToggleMutationFor` (`WorkoutSessionLogic.kt:15-169`) uden sideeffekter, mens DB-skrivninger serialiseres gennem en FIFO-kanal (`toggleDbChannel`). I `ProgramDao.updateFullProgram` opdateres eksisterende `WorkoutDay`- og `ExerciseSlot`-rækker in-place via `updateWorkoutDay` / `updateExerciseSlot` i stedet for `REPLACE`, så fremmednøgler og historisk tilknytning fra `planned_workouts` bevares.
3. **Gennemført aritmetisk sporbarhed i `domain/volume/*` og dobbelt-urs-arkitektur i `TimerManager.kt`:**
   `EffectiveWeeklyTarget.kt:20-58` og `VolumeChainFactory.kt:12-38` udleder ugemål, afrunding og clamp-verdict fra én fælles multiplikationskæde, og `VolumeTolerance.kt:14-29` bruger eksakt heltalsaritmetik (`(target * 4) / 5` og `(target * 6 + 4) / 5`) for at undgå IEEE-754 float-afrundingsfejl. I `TimerManager.kt:23-182` er wall-clock (`wallClockMs()` til DataStore-persistens over procesdød) og monotonisk ur (`elapsedRealtimeMs()` til nedtælling) skarpt adskilt med atomisk lås omkring `finishIfStillAt(seenDeadline)`.

---

## 2. Fund pr. område (§4.1–§4.7)

### 4.1 Korrekthed og dataintegritet

#### `DATA-01` (`P0`) — Auto-save race condition i Program Builder nulstiller `isDirty = false` over brugerens nyeste ændring
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderViewModel.kt:448-468, 710-726, 783-794` og `ProgramBuilderSave.kt:24-119`.
- **Kaldsvej:** `ProgramBuilderScreen` (`onUpdateExercise` / `onProgramNameChange` / `onAddExercise`) → `ProgramBuilderViewModel.updateExerciseSlot:596` → `triggerAutoSave:448` (`isDirty = true`, `autoSaveJob?.cancel()`, `delay(1500)`, `performSave()`) + `ProgramBuilderScreen.kt:125, 170` → `flushPendingSave:783`.
- **Evidens:**
  ```kotlin
  // ProgramBuilderViewModel.kt:452-465
  autoSaveJob?.cancel()
  autoSaveJob = viewModelScope.launch {
      delay(1500)
      if (!_uiState.value.isDirty) return@launch
      if (_uiState.value.programName.isBlank()) return@launch
      performSave()
      val timeFormat = SimpleDateFormat("HH:mm", Locale.US)
      _uiState.update {
          it.copy(isDirty = false, lastSavedTime = timeFormat.format(Date()))
      }
  }
  ```
  I `performSave()` (`:710-725`) tages `val stateAtSave = uiState.value` ved starten af `saver.writeProgram()` (`ProgramBuilderSave.kt:27`) inde i `withContext(NonCancellable + ioDispatcher)` (`:712`), efterfulgt af `withContext(NonCancellable) { applySaveOutcome(outcome) }` (`:718`). Hvis brugeren foretager ændring B mens Job #1 er inde i `performSave()`, sætter ændring B `isDirty = true`, kalder `autoSaveJob?.cancel()` på Job #1 og starter Job #2 (med 1.500 ms delay). Da `withContext(NonCancellable)` ikke kaster `CancellationException` ved normal retur, og `saveMutex.withLock` ikke suspenderer ved unlock, støder Job #1 ikke på noget cancellable suspension point efter `:718`. Job #1 fortsætter derfor ind i `_uiState.update { it.copy(isDirty = false, ...) }` på `:463-465` og overskriver ændring B's `isDirty = true`!
  - Hvis brugeren navigerer Tilbage inden Job #2's 1.500 ms udløber, er `BackHandler(enabled = uiState.isDirty)` (`ProgramBuilderScreen.kt:124`) deaktiveret, og hvis `flushPendingSave()` kaldes fra TopBar-tilbageknappen (`:170`), annullerer `:784` Job #2 (`autoSaveJob?.cancel()`) og returnerer straks på `:787` (`if (!_uiState.value.isDirty) return`). Selv hvis brugeren bliver på skærmen, stopper Job #2 på `:455` (`if (!_uiState.value.isDirty) return@launch`). Ændring B gemmes aldrig i databasen.
- **Eksisterende test:** Ingen (`ProgramBuilderViewModelTest.kt:1387, 1816` tester ikke redigering *under* en igangværende `performSave()`).
- **Konkret rettelse:** Tilføj `ensureActive()` umiddelbart før `_uiState.update` i `triggerAutoSave()` (`:462`), eller indfør en monoton `editVersion: Long` på `ProgramBuilderUiState`, så `isDirty` kun sættes til `false` når `currentState.editVersion == stateAtSave.editVersion`.

#### `DATA-02` (`P1`) — Race condition i `addExercisesToWorkout`: nye sæt mangler i `resolvedBackoffIds`, så hurtig redigering/afkrydsning giver FK-crash eller duplikeret sæt 1
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionExercises.kt:120-230` → `WorkoutSessionSets.kt:83`, `WorkoutSessionToggle.kt:185-219`, `WorkoutSetUpdates.kt:128-160`.
- **Kaldsvej:** `WorkoutCalendarScreen` (Add Exercise) → `WorkoutSessionViewModel.addExercisesToWorkout:694` → `WorkoutSessionExercises.addExercisesToWorkout:120` → brugeren indtaster vægt (`onSetValueChange` → `SetUpdatePersistence.persist:156`) eller trykker flueben (`toggleSetCompleted:203`) eller `+ Add set` (`addSet:83`) før `insertExerciseBatch` (`:171`) er færdig.
- **Evidens:** `addExercisesToWorkout` opretter optimistisk `PlannedExercise(id = tempExId < 0)` og `tempSets` med `id = tempSetId < 0` i `pageCache` (`:120-166`) og kalder derefter `loggingRepository.insertExerciseBatch` direkte uden om `toggleDbChannel` og uden at registrere `tempSetId` i `resolvedBackoffIds`. Hvis brugeren straks interagerer med den nye øvelse:
  1. `addSet` (`WorkoutSessionSets.kt:83`) tjekker `if (plannedExerciseId < 0) return` og ignorerer trykket tavst.
  2. `SetUpdatePersistence.persist` (`WorkoutSetUpdates.kt:155-160`) og `toggleSetCompleted` (`WorkoutSessionToggle.kt:200-219`) ser `liveId < 0` uden entry i `resolvedBackoffIds`, antager at rækken er et ikke-persisteret preview-backoff og kalder `loggingRepository.addSetToExerciseAndReturnId(exWithSet.exercise.id, ...)`:
     - Er `exWithSet.exercise.id` stadig `tempExId < 0`, kaster Room `SQLiteConstraintException` (FOREIGN KEY constraint failed), som sætter `_dbSyncError` og genindlæser siden (`:228`).
     - Er `exercise.id` netop blevet patchet til `realExId > 0`, indsætter `addSetToExerciseAndReturnId` et **ekstra sæt 1** i databasen!
- **Eksisterende test:** `WorkoutSessionInPlaceSwapAndAddTest.kt:47` kører med synkron `UnconfinedTestDispatcher`, hvor `insertExerciseBatch` fuldfører i samme tick.
- **Konkret rettelse:** Opret en `CompletableDeferred<Long>()` i `resolvedBackoffIds` for hvert `tempSetId` før optimistisk cache-opdatering i `addExercisesToWorkout`, fuldfør deferreds når `insertExerciseBatch` returnerer `realSetIds`, og send `insertExerciseBatch` gennem `toggleDbChannel`.

#### `DATA-03` (`P1`) — In-place `confirmSwapFromLibrary` mister `targetDisplay`, `suggestedWeight` og preview-backoffs, og `undoSwap` sletter oprindelige `targetWeight` i DB
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionExercises.kt:360-512` og `app/src/main/java/com/example/mymenuapp/data/repository/LoggingRepository.kt:83-90`.
- **Kaldsvej:** `WorkoutCalendarScreen` (Swap Exercise) → `WorkoutSessionViewModel.confirmSwapFromLibrary:726` → `WorkoutSessionExercises.confirmSwapFromLibrary:360` → `undoSwap:473`.
- **Evidens:**
  1. Ved in-place swap (`swap.newPlannedExerciseId == null`, `:420-455`) bygges det nye `ExerciseWithSets` manuelt i RAM med `targetDisplay = null`, `suggestedWeight = null` og rå `1..targetSets` uden at køre `withPreviewBackoffs`, `buildTargetDisplay` eller `calculateLoadSuggestion`. Brugeren mister derfor mål-badge, vægtforslag og preview-backoffs, indtil cachen invalideres.
  2. `InPlaceSwapUndo` (`:457-464`) gemmer `oldTargetWeight`, `oldTargetReps` og `oldTargetRpe`, men i `undoSwap()` (`:488-491`) kaldes `loggingRepository.swapExerciseInWorkout(payload.originalPlannedExerciseId, inPlace.oldExerciseId)`, som i `LoggingRepository.kt:83-90` sætter `targetWeight = null, nextSessionTargetWeight = null, nextSessionTargetReps = null, nextSessionTargetRpe = null, consecutiveFailures = 0`. De gemte værdier i `InPlaceSwapUndo` skrives kun til RAM-cachen og går tabt i Room!
- **Eksisterende test:** `WorkoutSessionInPlaceSwapAndAddTest.kt:101` verificerer kun at `swapExerciseInWorkout` blev kaldt, ikke at `targetWeight` overlever i DB.
- **Konkret rettelse:** Gem hele den oprindelige `PlannedExercise` i `InPlaceSwapUndo`, kald `workoutDao.updatePlannedExercise(originalPlannedExercise)` ved `undoSwap`, og kald `pages.invalidateCache(date)` efter in-place swap.

#### `DATA-04` (`P1`) — `deleteExercise` opdaterer ikke `pageCache` optimistisk, og single-slot Undo taber første øvelse ved hurtig sletning af to øvelser
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionExercises.kt:514-562`, `WorkoutSessionViewModel.kt:707-714`, `LoggingRepository.kt:162-182` og `WorkoutCalendarScreen.kt:165-177`.
- **Kaldsvej:** `WorkoutCalendarScreen` → `WorkoutSessionViewModel.deleteExercise:707` → `WorkoutSessionExercises.deleteExercise:514` → `LoggingRepository.deleteExerciseFromWorkout:164`.
- **Evidens:** `deleteExercise` fjerner ikke øvelsen optimistisk fra `pageCache`, men venter på DB-sletning + fuld `invalidateCache(date)` (`:525-526`). Samtidig gemmes kun ét `deletedExerciseId: Long?` i `WorkoutSessionState` og ét enkelt `private var lastDeletedExercise: DeletedExerciseSnapshot?` i `LoggingRepository.kt:162`. Sletter brugeren to øvelser i træk, overskrives øvelse #1's snapshot i `LoggingRepository`, og når snackbar #1 lukker ved fremkomsten af snackbar #2, kalder `WorkoutCalendarScreen.kt:175` `dismissUndoSnackbar()`, som sætter `deletedExerciseId = null`.
- **Eksisterende test:** Ingen test dækker sletning af to øvelser i træk eller optimistisk fjernelse ved `deleteExercise`.
- **Konkret rettelse:** Fjern øvelsen optimistisk fra `pageCache` og returnér `DeletedExerciseSnapshot` direkte som payload i `exerciseDeletedEvent: Channel<DeletedExerciseSnapshot>` (identisk med `setDeletedEvent` / `SetUndoPayload`).

#### `DATA-05` (`P1`) — `onDeleteSet` efterlader falsk `isPrInSession`-badge, og `undoSetDelete` skaber huller i `setNumber` efter kaskade-slettede auto-backoffs
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionSets.kt:243-282, 284-402`.
- **Kaldsvej:** `WorkoutCalendarScreen` (swipe-delete på sæt) → `WorkoutSessionViewModel.deleteSetWithUndo:639` → `WorkoutSessionSets.onDeleteSet:284` → `undoSetDelete:253`.
- **Evidens:**
  1. I `onDeleteSet` (`:342`) opdateres `sets = updatedSets` og `totalVolume = newTotalVolume` på `ExerciseWithSets`, men `isPrInSession` genberegnes ikke. Slettes det sæt, der udløste dagens PR, bliver PR-badget stående på øvelseskortet.
  2. Når sæt 1 slettes og der findes uafsluttede auto-backoffs (`removedZombies`, `:318-336`), slettes både sæt 1 og `removedZombies` i Room (`:374-381`). Men `SetUndoPayload` (`:247-251`) gemmer kun `deletedSet` (sæt 1) og `originalOrder: List<Long>` (som stadig indeholder ID'erne på de nu slettede `removedZombies`). Når brugeren trykker Undo (`undoSetDelete:263-266`), genskabes kun `deletedSet`, og `originalOrder.forEachIndexed { index, id -> updateSetNumber(id, index + 1) }` giver det næste overlevende sæt nummer `3` eller `4` (hul i `setNumber`!).
- **Eksisterende test:** Ingen test i `WorkoutSessionPageTest.kt` sletter sæt 1 med auto-backoffs og kalder `undoSetDelete()`.
- **Konkret rettelse:** Genberegn `isPrInSession` i `onDeleteSet` (som i `WorkoutSessionLogic.kt:120-132`), og gem `removedZombies: List<SetInput>` i `SetUndoPayload`, så `undoSetDelete` genindsætter dem før renummerering.

#### `DATA-06` (`P1`) — Alle 14 seedede `EquipmentType.DUMBBELL`-øvelser i `ExerciseSeedData.kt` har `preferredIncrementKg = 2.5f` i stedet for `2.0f` på nyinstallationer
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/data/seed/ExerciseSeedData.kt:32, 40, 248, 288, 394, 404, 412, 420, 543, 551, 559, 593, 762, 778` vs. `Exercise.kt:60` og `AppDatabase.kt:272-279` (`MIGRATION_31_32`).
- **Kaldsvej:** `MyMenuApp.onCreate:20` → `DataSeeder.seedDatabaseIfEmpty` → `ExerciseRepository.seedExercises` → `ExerciseSeedData.getInitialExercises()`.
- **Evidens:** `EquipmentType.DUMBBELL.defaultIncrementKg()` returnerer `2.0f` (`Exercise.kt:60`), og `MIGRATION_31_32` rettede eksisterende databaser med `UPDATE exercises SET preferredIncrementKg = 2.0 WHERE equipment = 'DUMBBELL' AND isCustom = 0 AND preferredIncrementKg = 2.5`. Men på en frisk installation kører migrationer ikke — `DataSeeder` indsætter `ExerciseSeedData`, hvor samtlige 14 håndvægtsøvelser (Incline Dumbbell Press, Dumbbell Flyes, Dumbbell Row, Dumbbell Shoulder Press, Lateral Raise, Dumbbell Curl, Hammer Curl, Incline Dumbbell Curl, Concentration Curl, Overhead Tricep Extension, Dumbbell Kickback, Dumbbell RDL, Bulgarian Split Squat, Goblet Squat) stadig har `preferredIncrementKg = 2.5f`.
- **Eksisterende test:** `DataSeederTest.kt` tjekker ikke `preferredIncrementKg == equipment.defaultIncrementKg()`.
- **Konkret rettelse:** Ret de 14 forekomster i `ExerciseSeedData.kt` til `preferredIncrementKg = 2.0f` og tilføj en invariant-test i `DataSeederTest`.

#### `DATA-07` (`P1`) — `LoggingRepository.createSessionFromScratch` sætter `programId = 0` i stedet for det aktive program
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/data/repository/LoggingRepository.kt:374-393` vs. `728-731`.
- **Kaldsvej:** `WorkoutCalendarScreen.kt:338` (Empty state -> Pick exercises) → `WorkoutSessionViewModel.buildSessionFromScratch:700` → `WorkoutSessionExercises.buildSessionFromScratch:318` → `LoggingRepository.createSessionFromScratch:374`.
- **Evidens:** Mens `createBlankSession(date)` (`:728-731`) slår `val activeProgramId = programDao.getActiveProgram()?.id ?: 0L` op, hardcoder `createSessionFromScratch` (`:383`) `programId = 0`. Når brugeren senere avancerer uge eller blok (`ProgramRepository.advanceProgramToWeek:124`), filtrerer `workoutDao.updateOpenPlannedExerciseForWeek` (`WorkoutDao.kt:692`) på `pw.programId = :programId`, så åbne pas oprettet via `createSessionFromScratch` aldrig får opdateret deres progressionsmål.
- **Eksisterende test:** `LoggingRepositoryTest.kt` tester ikke `programId` ved `createSessionFromScratch`.
- **Konkret rettelse:** Slå `val activeProgramId = programDao.getActiveProgram()?.id ?: 0L` op i `createSessionFromScratch` (`LoggingRepository.kt:380`).

#### `DATA-08` (`P1`) — `"Update existing"` ved dublet-navn i `EditExerciseViewModel` overskriver `isCustom = false` til `true` på seedede øvelser
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/exercises/EditExerciseViewModel.kt:240-244, 299` og `app/src/main/java/com/example/mymenuapp/data/repository/ExerciseRepository.kt:16, 38-45`.
- **Kaldsvej:** `EditExerciseScreen` (Opret ny øvelse -> indtast navn på eksisterende seedet øvelse -> tryk `"Update existing"` i dublet-dialog) → `EditExerciseViewModel.updateExistingDuplicate:240` → `startSave(targetId = dupId):246` → `ExerciseRepository.insertOrUpdateExercise:38`.
- **Evidens:** Når brugeren starter i "New exercise"-tilstand, er `state.originalIsCustom = true` (`EditExerciseViewModel.kt:29`). Når `updateExistingDuplicate()` kalder `startSave(targetId = dupId)`, er `val isNew = targetId == 0L` `false`, så `:299` sætter `isCustom = if (isNew) true else state.originalIsCustom` → **`true`**! Og i `ExerciseRepository.insertOrUpdateExercise` (`:41`) kopieres kun `notes` og `isDeleted` fra `stored`, men **ikke** `stored.isCustom`. Den indbyggede øvelse muteres permanent til `isCustom = true` (mister standard-beskyttelse og kan nu slettes). Desuden svigter auto-select i `ExerciseLibraryViewmodel.kt:187-193` (`val createdId = currentIds - before`), fordi `dupId` allerede var i `idsBeforeCreate`.
- **Eksisterende test:** `EditExerciseViewModelTest.kt:200` tester `updateExistingDuplicate` på en øvelse uden at tjekke at `isCustom == false` bevares.
- **Konkret rettelse:** Bevar `isCustom = it.isCustom` i `ExerciseRepository.insertOrUpdateExercise` (`:41`), og returnér det gemte/opdaterede `exerciseId` direkte via `SavedStateHandle["created_exercise_id"]` fra `EditExerciseScreen` i stedet for `idsBeforeCreate`-diffet i `ExerciseLibraryViewmodel`.

#### `DATA-09` (`P1`) — `AiExportViewModel.syncStrategyJson` ignorerer `DoubleProgression`, mangler `encodeDefaults = true` og overskriver dublet-slots på samme dag
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportViewModel.kt:574-583, 671-674, 691-702, 748-756, 773, 800, 838-860, 978` og `AiExportDataLoader.kt:305, 479`.
- **Kaldsvej:** `AiExportScreen` (Apply AI Patch) → `AiExportViewModel.applySelectedActions:687` → `syncStrategyJson:849` / `undoAppliedActions:763`.
- **Evidens:**
  1. `syncStrategyJson` (`:852`) laver `val rpeAuto = strategy as? ProgressionStrategy.RpeAuto ?: return json`. Hvis en øvelse bruger `ProgressionStrategy.DoubleProgression` og AI-patchen ændrer `targetRpe` eller `targetReps` (`ADJUST_TARGET`), opdateres kun `slot.targetRpe`/`slot.targetReps`, mens `slot.progressionStrategyJson` beholder de gamle værdier. Da Today (`WorkoutPageBuilders.kt:71, 91`), `PlannedVolumeCalculator.kt:85` og `AiReportEngine.kt:99` læser fra JSON'en først, slår AI-ændringen aldrig igennem!
  2. `AiExportViewModel.kt:978` opretter en lokal `strategyJson = Json { ignoreUnknownKeys = true; isLenient = true }` **uden** `encodeDefaults = true` (modsat `@Named("ironlog_json")` i `DatabaseModule.kt:71`), så felter i `RpeAuto` der rammer deres defaultværdi (`targetRpe = 8.0f`, `targetReps = 8`) udelades fra JSON-strengen.
  3. Ved `AdjustWeight` og `SwapExercise` kaldes `workoutDao.updateOpenPlannedExerciseWeightForDay(action.exerciseId, dayId, ...)` (`:701, 755, 799`), som opdaterer *alle* åbne `PlannedExercise` med samme `exerciseId` på dagen, selvom AI-patchen kun gjaldt ét specifikt `slotId`. Tilsvarende bruger `AiExportDataLoader.kt:305` (`associateBy { it.exerciseId }`) og `AiExportViewModel.kt:672, 841` (`firstOrNull { it.exerciseId == exerciseId }`) opslag uden forekomst-indeks.
- **Eksisterende test:** `AiExportViewModelTest.kt:1401-1451` tester kun `syncStrategyJson` på `RpeAuto` med ikke-default værdier.
- **Konkret rettelse:** Injicér `@Named("ironlog_json") private val json: Json` i `AiExportViewModel` og `AiExportDataLoader`, håndtér `ProgressionStrategy.DoubleProgression` i `syncStrategyJson`, og match åbne `PlannedExercise`-rækker via slot-forekomstindeks på dagen (som `WorkoutSessionFinish.kt:223-225`).

#### `DATA-10` (`P1`) — `LoggingRepository.copyFullWorkout` ignorerer `nextSessionTargetReps` og `nextSessionTargetRpe`
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/data/repository/LoggingRepository.kt:238-277` vs. `473-489`.
- **Kaldsvej:** `WorkoutCalendarScreen` (Copy workout to date) → `WorkoutSessionViewModel.copyWorkoutToDate` → `LoggingRepository.copyFullWorkout:204`.
- **Evidens:** I `createSessionFromTemplate` (`:473-489`) læses hele triplen `(nextSessionTargetWeight, nextSessionTargetReps, nextSessionTargetRpe)`, så en `DoubleProgression`-øvelse der rykkede fra 8 til 11 reps starter på 11 reps. I `copyFullWorkout` (`:238-246`) læses derimod **kun** `previousExercise?.nextSessionTargetWeight`, mens `baseReps` altid nulstilles til `strategy.minReps` (`:245`) og `baseRpe` til `strategy.targetRpe` (`:246`).
- **Eksisterende test:** `LoggingRepositoryTest.kt` tester ikke `copyFullWorkout` med `DoubleProgression` / `nextSessionTargetReps`.
- **Konkret rettelse:** Udtræk en fælles hjælpefunktion `resolvePersistedTargetTriple(previousExercise, strategy, fallbackSets)` i `LoggingRepository` og brug den i både `createSessionFromTemplate` og `copyFullWorkout`.

#### `BUG-01` (`P1`) — Opvarmningsgrænsen (`isWarmup`) beregner `exMax` over hele eksportvinduet / hele historikken i stedet for pr. træningspas
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/domain/ai/AiReportEngine.kt:765-772` (`isLoggedSet` l. 274, 319, 349, 699), `ActualRepPrCalculator.kt:12-13`, `AiExportViewModel.kt:300-307` og `AnalyticsRepository.kt:279-280`.
- **Kaldsvej:** `AiExportViewModel.generatePrompt` → `AiReportEngine.generatePrompt:169` → `calculateGlobalMax(workouts)` / `ProgressScreen` → `AnalyticsViewModel.setupKeyLiftPrFlow:315` → `ActualRepPrCalculator.calculateAll`.
- **Evidens:** I `AiExportDataLoader.kt:165` (`weeklyVolume`) og `AiReportEngine.buildTrendFromWorkouts` (`:793`) beregnes `exMax` **pr. øvelse i det enkelte pas**. Men i `calculateGlobalMax` (`AiReportEngine.kt:765-772`), `ActualRepPrCalculator.kt:12`, `AiExportViewModel.kt:300` og `AnalyticsRepository.getMuscleVolume` (`:279`) beregnes `exMax` over **hele perioden/historikken**. Logger en løfter 150 kg bænk i uge 1 og i en deload-/rehab-uge 3×8 @ 55 kg @ RPE 8 (`55 < 150 * 0.4 = 60`), tæller de 3 sæt med som 3 hard sets i `WEEKLY VOLUME`, men droppes under `TRAINING LOG` med `"No working sets logged: warm-up sets only"`, ekskluderes fra `DATA QUALITY` / CSV RPE-adherence, tæller som 0 hard sets i `getMuscleVolume` og droppes som 8RM-kandidat i `ActualRepPrCalculator`.
- **Eksisterende test:** `AiReportEngineTest.kt:266-341` sender et pas med 140 kg (14. juli) og et pas med 40/50 kg (21. juli) ind og **låser fejlen fast som forventet adfærd**.
- **Konkret rettelse:** Beregn `exMax` pr. træningspas (`PlannedExercise` / `(exerciseId, scheduledDate)`) på tværs af `AiReportEngine`, `ActualRepPrCalculator`, `AiExportViewModel.generateCsvToFile` og `AnalyticsRepository.getMuscleVolume` (tilføj `workoutId` eller `scheduledDate` til `SetForMuscleStats` i `AnalyticsDao.kt:19-46`).

#### `BUG-02` (`P1`) — Modstridende e1RM-filtre: `toSession1RMPoints` mangler 12-rep-loft og `!isWarmup`, og PR-kandidater mangler `!isWarmup`
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/data/repository/AnalyticsRepository.kt:181-200`, `PrCalculator.kt:65, 160`, `WorkoutDao.kt:470-486, 522-561`, `AnalyticsViewModel.kt:318-320, 340-350`, `ExerciseDetail.kt:37-44` og `ExerciseLibraryViewmodel.kt:180-185`.
- **Kaldsvej:** `ProgressScreen` → `AnalyticsViewModel.setupRelativeStrengthFlow:224` → `AnalyticsRepository.getSession1RMProgression` → `toSession1RMPoints:181`.
- **Evidens:**
  1. `toSession1RMPoints` filtrerer kun `it.weight > 0.0 && it.reps > 0` uden `OneRMCalculator.isReliableSet` (`reps in 1..12`) og uden `!HardSetConstants.isWarmup`. Et high-rep sæt på 100 kg × 20 reps får oppustet e1RM (`163,7 kg` pga. `coerceIn(1.0, 15.0)` i `OneRMCalculator.kt:19`) på Relative Strength-grafen, mens Key Lifts, ExerciseDetail, PRs og AI-rapporten afviser `reps > 12`.
  2. `PrCalculator`, `AnalyticsViewModel.setupKeyLiftPrFlow`, `ExerciseDetail` og `ExerciseLibraryViewmodel` filtrerer på `isReliableSet`, men ikke på dags-baseret `!HardSetConstants.isWarmup`, så en dag hvor brugeren kun logger lette opvarmningssæt (< 40 % af tidligere vægt) optræder som et brat dyk på e1RM-kurven i `ExerciseDetail` og `KeyLiftRow.trend`, mens `AnalyticsRepository.getExtended1RMTrendData` (`:354-355`) filtrerer dem fra.
- **Eksisterende test:** `StrengthTrendTest.kt:10-81` tester kun 3–5 reps og aldrig `reps > 12` eller opvarmningssæt.
- **Konkret rettelse:** Saml dags-filtreringen (`OneRMCalculator.isReliableSet` + dags-baseret `!HardSetConstants.isWarmup`) i én fælles hjælpefunktion på `OneRMCalculator` og brug den i alle e1RM- og PR-beregninger.

#### `BUG-03` (`P1`) — Lagret `set_inputs.estimated1RM` i DB læses stadig i Today/Log og Post-Session Summary trods formelskift
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/data/local/WorkoutDao.kt:473, 525, 549`, `WorkoutPageLoader.kt:157`, `WorkoutSessionLogic.kt:124`, `WorkoutSetUpdates.kt:79` og `AnalyticsCalculator.kt:110-112` vs. `AnalyticsDao.kt:186, 503`.
- **Kaldsvej:** `WorkoutPageLoader.loadWorkoutForDate:56, 60, 157` / `WorkoutSessionFinish.finishWorkout:372, 387` → `AnalyticsCalculator.calculateSessionSummary:110`.
- **Evidens:** `AnalyticsDao.kt:186, 503` fastslår: *"e1RM is recomputed in Kotlin, never read from the stored column"*, fordi ældre sæt med `rpe = null` blev gemt i `set_inputs.estimated1RM` med RPE 10 i stedet for nuværende default RPE 8 (`OneRMCalculatorTest.kt:39-48`). Men `WorkoutDao.getPersonalRecordsForExercises` (`MAX(s.estimated1RM)`), `WorkoutPageLoader`, `WorkoutSessionLogic`, `WorkoutSetUpdates` og `AnalyticsCalculator` læser stadig kolonnen `s.estimated1RM` direkte. Dermed kan Today/PostSessionFlash og Progress være uenige om en øvelses historiske PR og hvorvidt dagens løft er en ny PR.
- **Eksisterende test:** `WorkoutDaoTest.kt` og `AnalyticsCalculatorTest.kt` indsætter kun nye sæt beregnet med den aktuelle formel.
- **Konkret rettelse:** Genberegn e1RM med `OneRMCalculator.estimate1RM(set.weight, set.reps, set.rpe)` i `WorkoutPageLoader`, `WorkoutSessionLogic`, `WorkoutSetUpdates` og `AnalyticsCalculator`, og lad `WorkoutDao` hente rå `(exerciseId, weight, reps, rpe)`-rækker (eller kør en engangs-migration der genberegner `set_inputs.estimated1RM`).

#### `BUG-04` (`P1`) — Tre modstridende kropsvægt-algoritmer i `ProgressScreen`, ubegrænset ekstrapolation ved hul > 21 dage og glemt `weighIns`-argument i `loadPrs`
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsViewModel.kt:325-338, 473`, `RelativeStrength.kt:87-95` og `PrCalculator.kt:55-58, 100-133`.
- **Kaldsvej:** `ProgressScreen` → `AnalyticsViewModel.setupKeyLiftPrFlow:325`, `loadPrs:473`, `setupRelativeStrengthFlow:232`.
- **Evidens:**
  1. I `AnalyticsViewModel.setupKeyLiftPrFlow` (`:326-338`) fejler `if (span in 1L..RelativeStrengthCalculator.MAX_GAP_DAYS)` når der er > 21 dage mellem to vejninger (`before != null && after != null`), hvorefter funktionen **falder igennem til linje 337: `return before?.kg ?: after?.kg`**! Dermed bruges en vilkårligt gammel vejning uden tidsbegrænsning, og hvis `before == null` (løft før første vejning), ekstrapoleres **bagud i tiden** fra en fremtidig vejning (`after.kg`).
  2. I `AnalyticsViewModel.loadPrs()` (`:473`) kaldes `PrCalculator.findPrs(bests)` **uden `weighIns`-argumentet** (default `emptyList()`), så `PrCalculator.resolveBodyweightOn` (med 7 dages carry-forward og 21 dages interpolation) **aldrig eksekveres i produktion** på Recent PRs!
  3. I `RelativeStrengthCalculator.compute` (`RelativeStrength.kt:90`) returnerer `val after = sortedDates.firstOrNull { it.isAfter(date) } ?: return null` `null` for alle træningsdage efter seneste vejning (0 dages carry-forward). Vejer brugeren sig mandag og træner tirsdag–fredag, vises ugens træningspas slet ikke på Relative Strength-grafen før næste vejning.
- **Eksisterende test:** `PrCalculatorTest.kt` og `RelativeStrengthCalculatorTest.kt` tester deres klasser isoleret, men ingen test i `AnalyticsViewModelTest.kt` tester `findWeight` eller `weighIns` i `loadPrs`.
- **Konkret rettelse:** Slet den lokale `findWeight` i `AnalyticsViewModel.kt:326-338`, send `weighIns` med til `PrCalculator.findPrs(bests, weighIns)` i `loadPrs` (`:473`), og brug `PrCalculator.resolveBodyweightOn` som eneste SSOT i både `PrCalculator`, `AnalyticsViewModel` og `RelativeStrengthCalculator`.

#### `BUG-05` (`P1`) — Opvarmningssæt tæller med som Hard Sets på `ProgressScreen` og som RPE-afvigelser i `PostSessionFlashScreen`
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsViewModel.kt:251-265`, `AnalyticsDao.kt:129-151` og `AnalyticsCalculator.kt:97-107`.
- **Kaldsvej:** `ProgressScreen` → `AnalyticsViewModel.setupRpeAdherenceFlow:251` / `WorkoutSessionFinish.finishWorkout:387` → `AnalyticsCalculator.calculateSessionSummary:97`.
- **Evidens:**
  1. `AnalyticsDao.getRpeAdherenceRows` (`:134-150`) henter kun `(scheduledDate, setNumber, rpe, targetRpe, progressionStrategyJson)` uden `s.weight` og uden `isWarmup`-filter. Da `HardSetConstants.isHardSet(null) == true` (default RPE 8 ≥ 7), tæller ethvert opvarmningssæt uden indtastet RPE (fx 20 kg × 10) som et **Hard Set** i `uiState.hardSets` på Progress-skærmen!
  2. `AnalyticsCalculator.calculateSessionSummary` (`:97-107`) beregner `rpeCompliancePercent` og `avgSignedRpeDeviation` over alle `completedSets` uden at filtrere opvarmningssæt fra (`!HardSetConstants.isWarmup`). Logger brugeren et opvarmningssæt på 40 kg @ RPE 5 før arbejdssættet 120 kg @ RPE 8 (mål 8.0), tæller opvarmningssættet som et RPE-miss på `-3.0` og trækker sessionens compliance ned på 50 %, i modstrid med `AiReportEngine` (`:248-263`) og CSV-eksporten (`AiExportViewModel.kt:308`).
- **Eksisterende test:** `AnalyticsViewModelTest.kt:735-750` og `AnalyticsCalculatorTest.kt` tester ikke opvarmningssæt.
- **Konkret rettelse:** Filtrér opvarmningssæt fra med `!HardSetConstants.isWarmup(set.weight, exMax)` i `AnalyticsCalculator.calculateSessionSummary` og i `getRpeSamples` / `setupRpeAdherenceFlow`.

#### `BUG-06` (`P1`) — Volume Cockpit viser 1 sæt ved scrubbing til INT uge 3 / Peak / Deload, mens faktisk ugeskift sætter 2–4 sæt (og er sti-afhængigt)
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/domain/volume/PlannedVolumeCalculator.kt:46-48, 97-112` vs. `BlockWeekSync.kt:31-39` og `ProgramBuilderModel.kt:188-204`.
- **Kaldsvej:** `VolumeCockpitScreen` (klik på `I3`/`P1`/`P2`/`Deload` i `CycleStrip`) → `VolumeCockpitViewModel.selectWeek` → `PlannedVolumeCalculator.computeLedger:46` vs. `ProgramRepository.advanceProgramToWeek:116` → `BlockWeekSync.targetsFor:31`.
- **Evidens:** Et `BLOCK_DEFAULT`-slot i Accumulation uge 1 har `declaredSets = 1` og `backoffSetCount = 2` (i alt 3 sæt). Når brugeren i Volume Cockpit scrubber til INT uge 3, Peak uge 1–2 eller Deload (`backoffSets = 0`), kalder `PlannedVolumeCalculator.computeLedger` (`:47`) kun `it.applyWeekConfig(weekConfig)`. Da den nye strategi har `backoffSetCount = 0`, returnerer `countedSetsFor` (`:109-111`) `slot.declaredSets = 1` sæt! Men når programmet *faktisk* skifter til INT uge 3 eller Peak via `BlockWeekSync.targetsFor` eller `withSetsFromStrategy`, konverteres `1 top + N backoffs` til `1 + N` straight sets (`targetSets = 3`). Desuden er `BlockWeekSync.targetsFor` sti-afhængig: skiftes `ACC uge 4 (3 backoffs) -> Peak uge 1`, får slottet **4 sæt**; skiftes `ACC uge 4 -> INT uge 2 (1 backoff) -> Peak uge 1`, får slottet **2 sæt**!
- **Eksisterende test:** `PlannedVolumeCalculatorTest.kt:241-254` og `VolumeCockpitViewModelTest.kt:132-168` scrubber kun fra ACC uge 1 til ACC uge 3 (begge har `backoffSets > 0`).
- **Konkret rettelse:** Lad `PlannedVolumeCalculator.computeLedger` bruge samme sættals-regel som `BlockWeekSync.targetsFor` ved `weekConfig.backoffSets == 0`, og gør sættallet i `I3`/`Peak`/`Deload` deterministisk ud fra blokkens konfiguration i stedet for forrige uges tilfældige `backoffSetCount`.

#### `BUG-07` (`P1`) — 4 logiske fejl i `ProgressionEngine.calculateDoubleProgressionTarget`: rep-progression ved ufuldstændige pas/under-vægt og fastlåsning uden RPE
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/domain/ProgressionEngine.kt:242-285` og `WorkoutSessionFinish.kt:252-263`.
- **Kaldsvej:** `WorkoutSessionFinish.finishWorkout:252` → `ProgressionEngine.calculateDoubleProgressionTarget:242`.
- **Evidens:**
  1. **Rep-øgning på ufuldstændige pas og under-vægt (`:261-280`):** `working.size >= targetSets` og `!underPrescribed` tjekkes kun i `if (atTopOfRange && !underPrescribed)` (`:268`), men **ikke** før `val reps = (working.minOf { it.reps } + 1).coerceIn(...)` på `:279`! Er brugeren ordineret 3×10 @ 50 kg, men gennemfører kun **1 sæt på 30 kg × 10**, øges næste pas' mål til **50 kg × 11 reps**, og `WorkoutSessionFinish.kt:257` sætter `verdict = SessionVerdict.PROGRESS` og nulstiller `consecutiveFailures = 0`.
  2. **Fastlåsning på `maxReps` når brugeren logger uden RPE (`:263` vs. `:279`):** Logger brugeren uden RPE (`rpe = null`), øger `:279` reps hvert pas op til `maxReps` (fx 8 → 12), men ved 12 reps kræver `atTopOfRange` (`:263`) `it.rpe != null && it.rpe <= strategy.targetRpe`, så vægten aldrig kan stige.
  3. **Manglende `RPE_TOLERANCE` (`:253, 263`):** `RpeAuto` bruger `isOverTargetEffort` med `RPE_TOLERANCE = 0.25f` (`:155-157`), mens `DoubleProgression` bruger skarp ulighed `it.rpe > strategy.targetRpe`.
  4. **`coerceIn` kaster `IllegalArgumentException` (`:257, 279`):** Hvis importeret/legacy JSON har `minReps > maxReps`, crasher `.coerceIn(strategy.minReps, strategy.maxReps)`.
- **Eksisterende test:** `ProgressionEngineTest.kt:564-579, 660-667` tester kun `underPrescribed` og `targetSets` ved `reps = 12` (`== maxReps`), hvor `(12 + 1).coerceIn(8, 12) == 12` skjuler at `:279` lagde `+1` til!
- **Konkret rettelse:** Kræv `working.size >= targetSets.coerceAtLeast(1)` og `!underPrescribed` (samt `working.all { it.reps >= currentTargetReps }`) før `reps` øges med `+1` på `:279`, brug `isOverTargetEffort` konsistent, og normalisér `minOf`/`maxOf` på `minReps`/`maxReps`.

#### `BUG-08` (`P1`) — `ProgramBuilderViewModel` beregner `rotationDays` uden `RotationCalculator.rotationLength`
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderViewModel.kt:210-222`.
- **Kaldsvej:** `ProgramBuilderViewModel.init:208` → `uiState.muscleGroupTargets`.
- **Evidens:** På `:216-218` beregnes:
  ```kotlin
  val restDays = if (restDaysPerRotation >= 0) restDaysPerRotation else 0
  val totalDays = daysCount + restDays
  val rotationDays = if (totalDays > 0) totalDays else 7
  ```
  Ved `restDaysPerRotation == -1` ("Auto" = 7-dages uge) og fx 4 træningsdage bliver `rotationDays = 4` i stedet for `7`, så alle muskelmål i `uiState.muscleGroupTargets` skaleres med `4/7` (`0.57f`) i stedet for `1.00f`. Og hvis `days` indeholder hviledage (`isRestDay == true`) samtidig med `restDaysPerRotation >= 0`, tælles hviledagene dobbelt.
- **Eksisterende test:** `ProgramBuilderViewModelTest.kt:1561-1590` tester på en ViewModel med **0 dage** (`daysCount = 0`), hvor `totalDays = 0` falder tilbage til `7`!
- **Konkret rettelse:** Brug `RotationCalculator.rotationLength` — eller slet `muscleGroupTargets` helt fra `ProgramBuilderUiState` (`ProgramBuilderModel.kt:131`), da UI'et nu læser `VolumeCockpitViewModel.state`.

#### `BUG-09` (`P1`) — `AnalyticsDao` og `WorkoutExerciseSetJoin` udelader `pe.progression_preset`, så alle `PlannedExercise` i `AggregatedWorkout` får `progressionPreset = null`
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/data/local/WorkoutExerciseSetJoin.kt:6-44`, `AnalyticsDao.kt:218-339` og `AnalyticsRepository.kt:127-142`.
- **Kaldsvej:** `AiExportDataLoader.loadExportData:89` / `AnalyticsViewModel.loadHistoryData:287` → `AnalyticsRepository.getWorkoutsInRangeWithDetails:382` → `aggregateWorkouts:111`.
- **Evidens:** `PlannedExercise` har kolonnen `progression_preset` (tilføjet i `MIGRATION_12_13`), men `WorkoutExerciseSetJoin` og de 3 SQL-queries i `AnalyticsDao.kt:218-339` udvælger ikke `pe.progression_preset`, og `AnalyticsRepository.kt:127-142` konstruerer `PlannedExercise` uden `progressionPreset` (så default `null` bruges).
- **Eksisterende test:** Ingen test i `AnalyticsRepositoryTest.kt` tjekker `progressionPreset` på aggregerede workouts.
- **Konkret rettelse:** Tilføj `val peProgressionPreset: String?` til `WorkoutExerciseSetJoin`, `pe.progression_preset AS peProgressionPreset` til de 3 queries i `AnalyticsDao.kt`, og map `progressionPreset = firstRow.peProgressionPreset` i `AnalyticsRepository.kt:141`.

#### `BUG-10` (`P1`) — `ProgramRepository.saveFullProgram` opdaterer ikke åbne `PlannedExercise`-rækker i Today ved blok-/ugeskift fra Program Builder eller Volume Cockpit
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/data/repository/ProgramRepository.kt:32-58` vs. `88-134` (`advanceProgramToWeek`).
- **Kaldsvej:** `VolumeCockpitScreen` / `ProgramBuilderScreen` (`onUpdatePeriodization`) → `ProgramBuilderViewModel.updatePeriodization:249` → `ProgramBuilderPresets.updatePeriodization:117` → `ProgramBuilderSave.writeProgram:61` → `ProgramRepository.saveFullProgram:32`.
- **Evidens:** Når brugeren avancerer uge fra Today-banneret, kaldes `ProgramRepository.advanceProgramToWeek` (`:88-134`), som opdaterer åbne `PlannedExercise`-rækker i ikke-afsluttede pas via `workoutDao.updateOpenPlannedExerciseForWeek` (`:124`). Men når brugeren skifter blok eller uge i Program Builder eller via `"Apply week"` i Volume Cockpit, går gemningen gennem `ProgramBuilderSave.writeProgram` → `ProgramRepository.saveFullProgram`, som kun opdaterer `ProgramTemplate` og `ExerciseSlot` — et allerede åbnet pas på Today beholder den gamle uges sættal, RPE og strategi-JSON.
- **Eksisterende test:** `ProgramRepositoryTest.kt` tester kun åbne pas under `advanceProgramToWeek`, ikke under `saveFullProgram`.
- **Konkret rettelse:** Kald den samme synkronisering af åbne `PlannedExercise`-rækker i `ProgramRepository.saveFullProgram` (eller i `ProgramDao.updateFullProgram`), når det gemte program er aktivt.

#### `BUG-11` (`P2`) — `NEXT SESSION` i AI-rapporten skriver `"1 set"` for øvelser med back-offs
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportDataLoader.kt:322-330` og `app/src/main/java/com/example/mymenuapp/domain/ai/AiReportEngine.kt:412-421`.
- **Kaldsvej:** `AiExportViewModel.generatePrompt` → `AiExportDataLoader.buildNextSession:327` → `AiReportEngine.appendProgramContextSection:418`.
- **Evidens:** For en `BLOCK_DEFAULT`- eller `HIT_STANDARD`-øvelse med back-offs er `slot.targetSets == 1` (1 top-sæt + N back-offs i strategien). `AiExportDataLoader.kt:327` sætter `sets = slot.targetSets` (`1`), så `AiReportEngine.kt:418` udskriver: `- Bench Press [main lift · top set then 2 back-offs at 85% / RPE 7]: 1 set · → 137.5 kg × 3 @ 8.5`.
- **Eksisterende test:** `AiReportEngineTest.kt:146-160, 526-542` asserter direkte på `"1 set"`.
- **Konkret rettelse:** Brug `ProgressionEngine.generatedSetCount(effectiveStrategy, slot.targetSets)` i `AiExportDataLoader.kt:327` (eller skriv `"1 top set + 2 back-offs"` i `AiReportEngine.kt:418`).

#### `BUG-12` (`P2`) — Uens optælling af `trainingDays` i `RotationCalculator` når et program har en tom dag (0 øvelser)
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionObservers.kt:259, 273` og `AiExportDataLoader.kt:129, 369` vs. `VolumeCockpitViewModel.kt:253` og `ProgramVolumeInputs.kt:25-30` (`withoutEmptyDays`).
- **Kaldsvej:** `WorkoutSessionObservers.startObserving:245` / `AiExportDataLoader.loadExportData:129` → `RotationCalculator.resolve`.
- **Evidens:** `VolumeCockpitViewModel` og `PlannedVolumeCalculator` filtrerer tomme træningsdage fra via `withoutEmptyDays()`, før `RotationCalculator` kaldes. Men `WorkoutSessionObservers` og `AiExportDataLoader` kalder `getWorkoutDaysForProgram(program.id)` (uden slots) og tæller `days.count { !it.isRestDay }` inkl. tomme dage.
- **Eksisterende test:** `VolumeCockpitViewModelTest.kt:433-449` pinner at tomme dage ikke tæller, men `WorkoutSessionObserversTest.kt` tester ikke tomme dage.
- **Konkret rettelse:** Brug `getDaysWithSlotsForProgram` og filtrér dage med `slots.isEmpty()` fra i `WorkoutSessionObservers` og `AiExportDataLoader`.

#### `BUG-13` (`P2`) — `CyclePlan.currentWeekIndex` returnerer `null` ved `weekInBlock > block.maxWeeks` og skjuler alt faktisk volumen i Volume Cockpit
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/domain/volume/CyclePlan.kt:39-41` og `VolumeCockpitViewModel.kt:263`.
- **Kaldsvej:** `VolumeCockpitViewModel.selectedWeekRange:263` → `CyclePlan.currentWeekIndex`.
- **Evidens:** Mens `BlockType.weekConfig(week)` (`BlockType.kt:27-74`) håndterer `week > maxWeeks` med en `else`-gren, returnerer `CyclePlan.currentWeekIndex` `null` hvis `weekInBlock !in 1..block.maxWeeks`, hvorefter `selectedWeekRange` returnerer `null` og skjuler alt faktisk volumen (`actualByMuscle = null`) i Volume Cockpit.
- **Eksisterende test:** `CyclePlanTest.kt:61-65` tester at `null` returneres, men ikke konsekvensen i `VolumeCockpitViewModel`.
- **Konkret rettelse:** Clamp `weekInBlock.coerceIn(1, block.maxWeeks)` ved konstruktion af `ProgramVolumeInputs` (`ProgramBuilderViewModel.kt:129`) og `ProgramPeriodization` (`WorkoutSessionObservers.kt:359`).

#### `BUG-14` (`P2`) — `ExerciseRepository.deleteExerciseById` og `LoggingRepository.deleteExerciseFromWorkout` ikke-atomisk og inkonsistent ved program-slots vs. historik
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/data/repository/ExerciseRepository.kt:55-68` og `LoggingRepository.kt:164-182`.
- **Kaldsvej:** `ExerciseLibraryViewmodel.deleteExercise:278` → `ExerciseRepository.deleteExerciseById:55`.
- **Evidens:** I `ExerciseRepository.deleteExerciseById` tjekkes kun `exerciseDao.getWorkoutUsageCount(id) > 0` (`planned_exercises`), men ikke `programDao.getSlotUsageCount(id)` (`exercise_slots`, som har `onDelete = ForeignKey.CASCADE` i `ExerciseSlot.kt:22`). Hvis en brugeroprettet øvelse ligger i en programskabelon men endnu ikke er logget i et pas, er `usageCount == 0`: `exerciseDao.deleteExerciseById(id)` kører en **hard delete**, som via `CASCADE` sletter øvelsens slots fra brugerens program, og ved `undoDelete()` (`ExerciseLibraryViewmodel.kt:300`) genskabes selve `Exercise`-rækken, men program-slottene er permanent væk! Desuden kører `LoggingRepository.deleteExerciseFromWorkout` (`:165-181`) read-snapshot + delete uden `db.withTransaction`.
- **Eksisterende test:** `ExerciseRepositoryTest.kt` tester kun `workoutUsageCount`, ikke `slotUsageCount`.
- **Konkret rettelse:** Brug `softDeleteExercise(id)` i `ExerciseRepository.deleteExerciseById` når `workoutUsageCount > 0 || slotUsageCount > 0`, og pak `deleteExerciseFromWorkout` + `undoDeleteExercise` i `LoggingRepository.kt:164-198` ind i `db.withTransaction`.

#### `BUG-15` (`P3`) — `AiPatchValidator.changesNothing` giver misvisende fejlbesked når alle målfelter i `ADJUST_TARGET` er `null`
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/domain/ai/AiPatchValidator.kt:71-73, 257-266`.
- **Kaldsvej:** `AiPatchValidator.validate` → `validateAdjustTarget` → `changesNothing`.
- **Evidens:** Når `targetWeightKg == null && targetReps == null && targetRpe == null`, evaluerer `sameWeight && sameReps && sameRpe` til `true` og returnerer `"changes nothing: the values already match Today's target"` i stedet for at fortælle, at mindst ét målfelt skal angives.
- **Eksisterende test:** `AiPatchValidatorTest.kt:693-711` tester kun når alle 3 felter er sat.
- **Konkret rettelse:** Tjek først `if (rawAction.targetWeightKg == null && rawAction.targetReps == null && rawAction.targetRpe == null)` i `validateAdjustTarget`.

#### `BUG-16` (`P3`) — `AnalyticsCalculator.calculateSessionSummary` vælger et negativt delta som `topLiftName` når eneste positive løft har `0.0 < delta <= 0.05`
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/domain/AnalyticsCalculator.kt:123-128, 180-187`.
- **Kaldsvej:** `WorkoutSessionFinish.finishWorkout:387` → `AnalyticsCalculator.calculateSessionSummary`.
- **Evidens:** `bestPositiveDelta` opdateres kun når `PrCalculator.isNewPr` (`delta > 0.05`) er sand. Hvis Øvelse A har `delta = +0.03 kg` og Øvelse B har `delta = -2.0 kg`, forbliver `bestPositiveDelta == Double.NEGATIVE_INFINITY`, og `:185` vælger `worstNegativeDelta` (`-2.0 kg`) som `topLiftName`.
- **Eksisterende test:** `AnalyticsCalculatorTest.kt` tester ikke deltas i `(0.0, 0.05]`.
- **Konkret rettelse:** Spor `bestNonNegativeDelta` (`delta >= 0.0`) separat fra `prCount` (`delta > PR_EPSILON`).

---

### 4.2 State og coroutines

#### `STATE-01` (`P0`) — Ufanget `ForegroundServiceStartNotAllowedException` i `toggleSetCompleted` afbryder coroutinen før DB-skrivning og crasher appen
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionToggle.kt:72-172` og `WorkoutSessionViewModel.kt:266, 293-335`.
- **Kaldsvej:** `WorkoutCalendarScreen` (tryk på flueben på sæt) → `WorkoutSessionViewModel.toggleSetCompleted:611` → `WorkoutSessionToggle.toggleSetCompleted:72` → `startExerciseRestTimer:266` / `startRestTimer:293` → `startRestTimerService:298` → `context.startForegroundService(intent):334`.
- **Evidens:**
  1. I `WorkoutSessionToggle.kt:83-161` opdateres `_state` og `pageCache` først optimistisk i RAM.
  2. På linje 162–166 — **før** `toggleDbChannel.trySend` på linje 172 — suspenderer coroutinen på `userPrefsRepository.getExerciseRestSeconds(it).first()` (`:164`) og kalder `startExerciseRestTimer(own)` eller `startRestTimer(timerDuration)` (`:165`).
  3. I `WorkoutSessionViewModel.kt:334` kaldes `context.startForegroundService(intent)` **uden `runCatching`** (hvorimod `stopRestTimer()` i `WorkoutSessionToggle.kt:54` har `runCatching`). Hvis Android 12–15 kaster `ForegroundServiceStartNotAllowedException` (en subklasse af `IllegalStateException`, fx når skærmen låses eller brugeren swipper hjem i samme øjeblik sættet afkrydses), kaster `viewModelScope`-coroutinen på `:165`: `toggleDbChannel.trySend` på `:172` nås aldrig (det loggede sæt tabes fra Room), og den ufangede exception crasher processen.
- **Eksisterende test:** `WorkoutSessionPageTest.kt:2097-2112` (`finishing still succeeds when the timer service refuses to stop`) mocker `every { context.startForegroundService(any()) } throws IllegalStateException("not allowed")`, men testen kalder kun `vm.finishWorkout()`, som kun kalder `stopRestTimer()`!
- **Konkret rettelse:** Pak `context.startForegroundService(intent)` i `WorkoutSessionViewModel.kt:334` ind i `runCatching { ... }.onFailure { Log.w(TAG, "Starting the timer service failed", it) }`, og flyt `toggleDbChannel.trySend(...)` i `WorkoutSessionToggle.kt:172` op *før* det suspenderende `userPrefsRepository`-kald og timer-starten på `:162-166`.

#### `STATE-02` (`P1`) — `"Retry"`-knappen i Volume Cockpit ved `baselinesError` er 100 % død
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/VolumeCockpitViewModel.kt:137-139, 146-155` og `VolumeCockpitScreen.kt:241, 544-553`.
- **Kaldsvej:** `VolumeCockpitScreen` (Tryk `"Retry"` i `BaselinesErrorState`) → `programViewModel.retryLoad()` (`ProgramBuilderViewModel.kt:231`) → genindlæser kun programmet, aldrig `VolumeCockpitViewModel.rawBaselines`.
- **Evidens:** I `VolumeCockpitViewModel.kt:137-139` er `baselinesError = MutableStateFlow(false)`, og `rawBaselines` (`:146-155`) er en `stateIn(viewModelScope, SharingStarted.Eagerly, ...)` uden retry-trigger:
  ```kotlin
  private val rawBaselines: StateFlow<Map<MuscleGroup, Int>?> =
      targetRepository.getAllTargetsFlow()
          .map<Map<MuscleGroup, Int>, Map<MuscleGroup, Int>?> { it }
          .catch { e ->
              Log.e(TAG, "Target baselines flow failed", e)
              baselinesError.value = true
              emit(emptyMap())
          }
          .stateIn(viewModelScope, SharingStarted.Eagerly, null)
  ```
  Når `getAllTargetsFlow()` fejler én gang, sættes `baselinesError.value = true` permanent, og den opstrøms Flow afsluttes efter `emit(emptyMap())`. På `VolumeCockpitScreen.kt:241` er `onRetry = { programViewModel.retryLoad() }`, som overhovedet ikke kalder `VolumeCockpitViewModel`! Brugeren er permanent låst fast på fejlskærmen, indtil `VolumeCockpitViewModel` genskabes.
- **Eksisterende test:** `VolumeCockpitViewModelTest.kt:525-545` tester at `baselinesError` bliver `true`, men tester aldrig retry!
- **Konkret rettelse:** Tilføj `private val retryTrigger = MutableStateFlow(0)` og `fun retryBaselines()` på `VolumeCockpitViewModel`, brug `retryTrigger.flatMapLatest { baselinesError.value = false; targetRepository.getAllTargetsFlow()... }` i `rawBaselines`, og kald både `programViewModel.retryLoad()` og `cockpitViewModel.retryBaselines()` fra `VolumeCockpitScreen.kt:241`.

#### `STATE-03` (`P1`) — Auto-save ID-remap fra negativt temp-ID til positivt DB-ID disposer `ExerciseSlotCard` i `LazyColumn` og lukker åbne redigerings-sheets brat
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt:486`, `ProgramBuilderExerciseCard.kt:99-118`, `ProgramBuilderViewModel.kt:409, 728-737` og `VolumeCockpitScreen.kt:120, 251-271`.
- **Kaldsvej:** `ProgramBuilderScreen` (`onAddExercise` → opretter `ExerciseSlot(id = -1)` → brugeren åbner straks `CustomProgressionBottomSheet` eller `TextField` på det nye kort → 1,5s senere kører auto-save `applySaveOutcome:728` og udskifter `slot.id` fra `-1` til `+42`).
- **Evidens:** I `ProgramBuilderScreen.kt:486` bruger `LazyColumn` `items(items = dayWithSlots.slots, key = { it.id })`. Og inde i hvert `ExerciseSlotCard` (`ProgramBuilderExerciseCard.kt:99-118`) ligger `showPresetSheet`, `showStrategySheet`, `showMuscleDialog`, `setsText`, `repsText`, `rpeText` som lokale `remember(slot.id)` / `rememberSaveable(slot.id)`. Når auto-save efter 1,5 sekund ændrer `slot.id` fra `-1L` til DB'ens auto-genererede ID `+42L`, ser Compose det som at nøgle `-1L` er slettet og nøgle `+42L` er indsat: hele `ExerciseSlotCard` disposes midt i brugerens indtastning, og åbne bottom sheets (`showPresetSheet` / `showStrategySheet`) eller muskel-dialogen lukker brat ned uden at gemme! Tilsvarende bliver `focusedSlotId` i `VolumeCockpitScreen.kt:120` hængende på det gamle negative `slotId`.
- **Eksisterende test:** Ingen.
- **Konkret rettelse:** Giv `ExerciseSlot` en stabil `clientKey: Long = if (id != 0L) id else nextTempId()` (eller bevar en `stableKeyMap: Map<Long, Long>` fra DB-ID til oprindeligt `tempId` i sessionens levetid) og brug den som `LazyColumn`-`key` og `rememberSaveable`-nøgle.

#### `STATE-04` (`P1`) — `_pendingAddExerciseDayId` tabes ved procesdød under øvelsesvalg til Program Builder og efterlader `"selected_exercises"` som frossen bombe i `SavedStateHandle`
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderViewModel.kt:136-143`, `ProgramBuilderScreen.kt:128-137` og `TrainingProgramNavHost.kt:216-223`.
- **Kaldsvej:** `ProgramBuilderScreen` (tryk `"Add Exercise"` på Dag 1 → `viewModel.setPendingAddExerciseDayId(dayId)` → navigér til `ExerciseLibraryScreen(selectionMode = true)` → Android dræber processen i baggrunden → brugeren vælger øvelser og trykker Done → `previousBackStackEntry.savedStateHandle["selected_exercises"] = ids`).
- **Evidens:** `_pendingAddExerciseDayId` (`ProgramBuilderViewModel.kt:136`) holdes kun i et in-memory `MutableStateFlow<Long?>(null)` og ikke i `SavedStateHandle`. Efter procesdød er `pendingDayId == null`. I `ProgramBuilderScreen.kt:128-137`:
  ```kotlin
  LaunchedEffect(selectedExercises, pendingDayId) {
      val ids = selectedExercises
      val dayId = pendingDayId
      if (!ids.isNullOrEmpty() && dayId != null) {
          viewModel.addExercisesToDay(dayId, ids)
          savedStateHandle?.remove<List<Long>>("selected_exercises")
          viewModel.setPendingAddExerciseDayId(null)
      }
  }
  ```
  Fordi `dayId` er `null`, tilføjes de valgte øvelser **ikke** til dagen, **og** `"selected_exercises"` fjernes **ikke** fra `savedStateHandle`! Når brugeren senere trykker `"Add Exercise"` på en vilkårlig anden dag (fx Dag 3), bliver `pendingDayId` non-null, hvorefter `LaunchedEffect` øjeblikkeligt fyrer med de gamle `selectedExercises` og indsætter dem på Dag 3, før brugeren overhovedet har valgt noget i biblioteket!
- **Eksisterende test:** Ingen.
- **Konkret rettelse:** Gem `pending_add_exercise_day_id` i `SavedStateHandle` på `ProgramBuilderViewModel` (`savedStateHandle.getStateFlow<Long?>("pending_add_exercise_day_id", null)`), og ryd altid `"selected_exercises"` hvis `dayId == null`.

#### `STATE-05` (`P1`) — Midnats-rul (`startMidnightTicker` / `refreshToday`) opdaterer ikke `currentPageDate`, `rememberAnchorDate` eller `rotationWindow`
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionObservers.kt:264-268, 438-448`, `WorkoutSessionViewModel.kt:576-581` og `WorkoutCalendarScreen.kt:142, 657-660`.
- **Kaldsvej:** `WorkoutSessionObservers.startMidnightTicker:438` / `WorkoutSessionViewModel.refreshToday:576` → `_today.value = now`.
- **Evidens:** Når klokken passerer midnat (eller brugeren åbner appen næste morgen mens `WorkoutSessionViewModel` stadig lever i RAM):
  1. `startMidnightTicker` og `refreshToday()` opdaterer `_today.value = now`, men hverken `state.currentPageDate` (`WorkoutSessionState.kt:158`) eller `rememberAnchorDate` (`WorkoutCalendarScreen.kt:657`, som kun bruger `rememberSaveable { viewModel.today() }` uden afhængighed af `today`-StateFlowet) opdateres! Dermed peger `HorizontalPager`s midterste side (` INITIAL_PAGE_OFFSET`) fortsat på *gårsdagens* dato, og `currentPageDate` bliver stående på gårsdagen.
  2. I `WorkoutSessionObservers.kt:264-268` kombinerer `rotationWindow`-flowet kun `(activeProgram, workoutDays, completedDates)` uden at observere `_today`. Dermed genberegnes `RotationCalculator.resolve(..., today = today())` (`:275`) ikke ved midnat.
- **Eksisterende test:** `WorkoutSessionObserversTest.kt` tester ikke midnats-rul mod `currentPageDate` eller `rotationWindow`.
- **Konkret rettelse:** Medtag `_today` i `combine`-flowet for `rotationWindow` (`WorkoutSessionObservers.kt:264`), opdatér `currentPageDate` til den nye `today` hvis brugeren stod på den hidtidige `today` uden uafsluttet redigering, og lad `WorkoutCalendarScreen` reagere på ændringer i `today`-StateFlowet.

#### `STATE-06` (`P1`) — Ufangne DB/DataStore-exceptions i `AnalyticsViewModel` (`resolveBodyweight`, `logBodyweight`, `toggleKeyLiftPinned`) og `EditExerciseViewModel.loadExercise`
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsViewModel.kt:560-576, 597-631` og `app/src/main/java/com/example/mymenuapp/ui/screens/exercises/EditExerciseViewModel.kt:82-118`.
- **Kaldsvej:** `ProgressScreen` → `AnalyticsViewModel.init:213` → `resolveBodyweight:597` / `logBodyweight:610` / `toggleKeyLiftPinned:560`, samt `EditExerciseScreen` → `EditExerciseViewModel.init:66` → `loadExercise:82`.
- **Evidens:**
  1. I `AnalyticsViewModel.resolveBodyweight()` (`:597-608`), `logBodyweight()` (`:610-631`) og `toggleKeyLiftPinned()` (`:560-576`) kaldes `analyticsRepository.getLatestBodyweight()`, `analyticsRepository.logBodyweight(...)` og `userPreferencesRepository.setPinnedKeyLiftIds(...)` direkte i `viewModelScope.launch` **uden `try/catch`**. I `toggleKeyLiftPinned` er der et `try { ... } finally { pendingKeyLiftSaves-- }` *uden `catch`*, så en `IOException` fra DataStore eller `SQLiteException` fra Room propagerer direkte til `viewModelScope`s `UncaughtExceptionHandler` og crasher appen (selvom `AnalyticsViewModelTest.kt` eksplicit tester fejlhåndtering på de *øvrige* flows!).
  2. I `EditExerciseViewModel.loadExercise()` (`:82-118`) kaldes `exerciseRepository.getExerciseById(id)` i `viewModelScope.launch` uden `try/catch` (mens `startSave` på `:324` *har* `try/catch`).
- **Eksisterende test:** `AnalyticsViewModelTest.kt` tester DB-fejl på flows, men ikke på `resolveBodyweight`, `logBodyweight` eller `toggleKeyLiftPinned`.
- **Konkret rettelse:** Pak `resolveBodyweight`, `logBodyweight`, `toggleKeyLiftPinned` og `EditExerciseViewModel.loadExercise` ind i `try/catch (e: CancellationException) { throw e } catch (e: Exception) { ... }`.

#### `STATE-07` (`P1`) — `DateStrip.kt:125` låser `firstSeenCompleted = false` på frame 1 før Room emitter `dayLabels`, så alle tidligere afsluttede dage afspiller fejrings-animation ved åbning/ugeskift
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/components/DateStrip.kt:123-125, 219, 257-260`.
- **Kaldsvej:** `WorkoutCalendarScreen.kt:521` → `DateStrip` → `DayCell:210`.
- **Evidens:**
  ```kotlin
  // DateStrip.kt:123-125
  val firstSeenCompleted = remember(date) { isCompleted }
  var previouslyCompleted by remember(date) { mutableStateOf(isCompleted) }
  ```
  Når `WorkoutCalendarScreen` åbnes (eller brugeren bladrer til en ny uge), renderes frame 1 *før* `refreshCalendarDates` (`WorkoutSessionPages.kt:44`) har afsluttet sit asynkrone Room-kald til `dayLabels`. På frame 1 er `dayLabels[date]` derfor `null` → `isCompleted == false`, hvilket låser `val firstSeenCompleted = false` fast for datoen! På frame 2 (få millisekunder senere), når Room emitter `WorkoutDayLabel.Completed`, ser `DayCell` overgangen `previouslyCompleted == false -> isCompleted == true` med `!firstSeenCompleted == true`:
  - `checkScale` (`:219`) animerer spring-pop fra `0f` til `1f` på **samtlige tidligere gennemførte træningsdage i ugen**, og `LaunchedEffect(isCompleted)` (`:257-260`) affyrer `completionPulse` på dem alle!
- **Eksisterende test:** Ingen.
- **Konkret rettelse:** Lad kun fejrings-animationen i `DateStrip` køre, når dagens træning netop afsluttes (`isSessionFinished`-overgang), eller vent med at initialisere `firstSeenCompleted` til `dayLabels` faktisk er indlæst for ugen.

#### `STATE-08` (`P1`) — `CustomProgressionBottomSheet.kt:153` bruger `remember { strategy }` fra en `rememberSaveable`-variabel, så `"Discard changes?"`-vagten forsvinder efter skærmrotation
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/CustomProgressionBottomSheet.kt:114-169`.
- **Kaldsvej:** `ProgramBuilderExerciseCard` → `CustomProgressionBottomSheet:84`.
- **Evidens:** På `:114-142` gemmes den redigerede strategi i `var strategy by rememberSaveable(...) { mutableStateOf(...) }`. Men på `:153` gemmes udgangspunktet for dirty-checket i en almindelig, ikke-saveable `remember`:
  ```kotlin
  val initialStrategy = remember { strategy }
  val isDirty = strategy != initialStrategy || (onPresetSelected != null && selectedPreset != currentPreset)
  ```
  Hvis brugeren åbner sheetet, ændrer RPE/reps/backoffs, og roterer skærmen (eller oplever proces-recreation), gendannes `strategy` fra `rememberSaveable` med de *redigerede* værdier, hvorefter `val initialStrategy = remember { strategy }` initialiseres til den *redigerede* `strategy`! Dermed evaluerer `strategy != initialStrategy` til `false`, og både `BackHandler(enabled = isDirty && !showDiscardConfirm)` (`:160`) og swipe-dismiss-vagten (`confirmValueChange`, `:169`) er slået fra — brugeren mister sine ændringer uden advarsel.
- **Eksisterende test:** Ingen.
- **Konkret rettelse:** Brug `rememberSaveable(stateSaver = ...)` til `initialStrategy` (eller udled `initialStrategy` direkte fra de indkommende props `currentStrategy` / `defaultStrategy` uden `remember { strategy }`).

#### `STATE-09` (`P2`) — Asynkront `loadExerciseForSwap` kan åbne `SwapConfirmationSheet` på den forkerte dato, hvis brugeren swipper dag i mellemtiden
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionExercises.kt:350-385` og `WorkoutSessionState.kt:190, 224-230`.
- **Kaldsvej:** `WorkoutCalendarScreen` → `WorkoutSessionViewModel.loadExerciseForSwap:716` → `WorkoutSessionExercises.loadExerciseForSwap:350`.
- **Evidens:** `PendingSwap` (`WorkoutSessionState.kt:224-230`) gemmer kun `exerciseIndex` og `newPlannedExerciseId`, ikke `date: LocalDate`. Hvis brugeren starter et swap på mandag og når at swipe til tirsdag mens `exerciseRepository.getExerciseById(newExerciseId)` suspenderer, anvendes `confirmSwapFromLibrary()` (`:387`) på `state.value.currentPageDate` (tirsdag) på `exerciseIndex`!
- **Eksisterende test:** Ingen.
- **Konkret rettelse:** Gem `val date: LocalDate` i `PendingSwap` ved start af `loadExerciseForSwap`, og brug `swap.date` i `confirmSwapFromLibrary()`.

#### `STATE-10` (`P2`) — `VolumeCockpitViewModel.setFilter` og `selectMuscle` nulstiller ikke `focusedSlotId`, og `ExerciseLibraryViewmodel.getUsageCount` bruger delt `MutableStateFlow`
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/VolumeCockpitViewModel.kt:200-222`, `VolumeCockpitScreen.kt:120, 286-297` og `app/src/main/java/com/example/mymenuapp/ui/screens/exercises/ExerciseLibraryViewmodel.kt:64-65, 274-276`.
- **Kaldsvej:** `VolumeCockpitScreen` → `setFilter` / `selectMuscle` / `ExerciseLibraryScreen` → `getUsageCount`.
- **Evidens:**
  1. I `VolumeCockpitScreen.kt:120` er `focusedSlotId` lokal UI-state, som kun nulstilles ved klik på uge i `CycleStrip` (`:289`), men ikke ved `setFilter`, `selectMuscle` eller når slottet slettes/flyttes under den valgte muskel.
  2. I `ExerciseLibraryViewmodel.kt:64-65, 274-276` skriver `getUsageCount(id)` til ét delt `_selectedExerciseUsageCount = MutableStateFlow(0)` uden `exerciseId`-kobling, så hurtige tryk på slet på to øvelser kan vise øvelse A's `usageCount` i øvelse B's slet-dialog.
- **Eksisterende test:** Ingen.
- **Konkret rettelse:** Nulstil `focusedSlotId` når `selectedMuscle` skifter eller det fokuserede slot ikke længere er synligt, og kobl `usageCount` til `(exerciseId, count)` i `ExerciseLibraryViewmodel`.

---

### 4.3 Caches

#### `CACHE-01` (`P1`) — `var firstResume = true` i `WorkoutCalendarScreen.kt:121-125` sluger `ON_RESUME` ved tilbagevenden fra andre faner og skærme
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutCalendarScreen.kt:114-139`, `TrainingProgramNavHost.kt:47-92, 103-109` og `WorkoutSessionPages.kt:79-80`.
- **Kaldsvej:** `TrainingProgramNavHost` (skift fra Today til Exercises / Program Builder / Volume Cockpit / Settings -> Backup og tilbage til Today) → `WorkoutCalendarScreen` re-entries composition → `DisposableEffect(lifecycleOwner)`.
- **Evidens:**
  ```kotlin
  // WorkoutCalendarScreen.kt:114-128
  DisposableEffect(lifecycleOwner) {
      timerManager?.setScreenMounted(true)
      val currentState = lifecycleOwner.lifecycle.currentState
      timerManager?.setActivityVisible(currentState.isAtLeast(Lifecycle.State.STARTED))

      // The first ON_RESUME fires right after init; reloading then duplicates the cold-start load.
      var firstResume = true
      val observer = LifecycleEventObserver { _, event ->
          when (event) {
              Lifecycle.Event.ON_RESUME -> {
                  timerManager?.setActivityVisible(true)
                  if (firstResume) firstResume = false else viewModel.onResume()
              }
  ```
  `WorkoutSessionViewModel` er scopet til `Screen.WorkoutUnified` (navigationsgrafens `startDestination`), så den overlever på backstacken, mens `WorkoutCalendarScreen` forlader composition hver gang brugeren navigerer til en anden fane eller underskærm. Når brugeren vender tilbage til Today, kører `WorkoutCalendarScreen` en frisk `DisposableEffect(lifecycleOwner)` med `var firstResume = true`. Da `lifecycleOwner` allerede er i `RESUMED`-tilstand, sender `lifecycle.addObserver(observer)` ét `ON_RESUME`-event ved registreringen — og det sluges af `if (firstResume) firstResume = false`! Dermed kaldes `viewModel.onResume()` **aldrig** ved tilbagevenden fra andre faner/skærme!
  Og da `preloadDates` (`WorkoutSessionPages.kt:79-80`) har `val missing = dates.filter { it !in state.value.pageCache && it !in loadingDates }`, genindlæses dagens side heller ikke af `LaunchedEffect(anchorDate)` (`WorkoutCalendarScreen.kt:142`). Konsekvens:
  - Omdøber brugeren en øvelse eller ændrer dens udstyr/increment i `EditExerciseScreen` og går tilbage til Today, viser Today stadig det gamle navn og increment.
  - Ændrer brugeren sæt/reps/RPE/øvelser i Program Builder (uden at skifte programnavn eller uge) og går tilbage til Today, viser Today stadig den gamle cachede side.
  - Gendanner brugeren en backup i `BackupScreen` og går tilbage til Today, viser Today stadig de gamle træningspas fra før restore!
- **Eksisterende test:** Ingen (`WorkoutSessionPageTest.kt:2309` og `WorkoutCalendarRestoreTest.kt` kalder `viewModel.onResume()` direkte i testen og går uden om `WorkoutCalendarScreen`s `DisposableEffect`).
- **Konkret rettelse:** Flyt `private var hasHandledInitialMount = false` ind på `WorkoutSessionViewModel` (fx via `fun onScreenMounted()`), så kun det allerførste mount i ViewModel'ens levetid springer reload over, mens enhver efterfølgende tilbagevenden til `WorkoutCalendarScreen` kalder `onResume()` og `refreshToday()`.

#### `CACHE-02` (`P1`) — `BackupRepository.restore` efterlader forældede `dayLabels`, `sessionStartTime` og kørende `TimerManager` i `WorkoutSessionViewModel`
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/data/repository/BackupRepository.kt:223-250`, `UserPreferencesRepository.kt:199-203`, `WorkoutSessionViewModel.kt:583-601`, `WorkoutSessionPages.kt:44-55, 68-73` og `WorkoutSessionObservers.kt:231-243`.
- **Kaldsvej:** `BackupScreen` (Restore backup) → `BackupViewModel.confirmImport` → `BackupRepository.importBackup:94` → `restore:223` → brugeren går tilbage til Today.
- **Evidens:**
  1. `WorkoutSessionPages.refreshCalendarDates` (`:52`) og `invalidateCache` (`:71`) muterer `dayLabels` med `(current.dayLabels as PersistentMap).putAll(newLabels)` og `remove(date)`. Selv når `onResume()` kaldes efter en backup-restore, genindlæses kun `current - 1 .. current + 1` (`WorkoutSessionViewModel.kt:593`). Alle øvrige datoer i ugen/måneden, som fandtes før restore men ikke findes i den gendannede backup, beholder deres gamle `WorkoutDayLabel.Completed`/`Planned`-prikker i `DateStrip` og månedskalenderen!
  2. `UserPreferencesRepository.importSnapshot` (`:200-202`) sletter `TIMER_DEADLINE_KEY` og `SESSION_START_TIME_KEY` i DataStore, men `TimerManager` læser kun `TIMER_DEADLINE_KEY` én gang i `init {}` (`TimerManager.kt:78`), og `WorkoutSessionObservers` læser kun `getSessionStart().first()` én gang i `init {}` (`:233`). En kørende hviletimer (`TimerManager` + `WorkoutTimerService`) og `_state.value.sessionStartTime` kører derfor uforstyrret videre efter restore!
- **Eksisterende test:** `WorkoutCalendarRestoreTest.kt` tester ikke `TimerManager`, `sessionStartTime` eller `dayLabels` uden for `current ± 1`.
- **Konkret rettelse:** Lad `BackupRepository.restore` kalde `timerManager.stopTimer()`, og lad `WorkoutSessionViewModel.onResume()` rydde `dayLabels = persistentMapOf()` før `refreshCalendarDates` samt genlæse `sessionStartTime` fra `userPrefsRepository.getSessionStart().first()`.

#### `CACHE-03` (`P2`) — Stale `prMap` og `blockPrMap` ved offline/optimistisk sæt-opdatering i `WorkoutSetUpdates` og `WorkoutSessionToggle`
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSetUpdates.kt:67-93`, `WorkoutSessionLogic.kt:120-132` og `WorkoutPageLoader.kt:55-65`.
- **Kaldsvej:** `WorkoutSessionViewModel.onSetValueChange:617` / `toggleSetCompleted:611` → `withOptimisticSetUpdate:25` / `computeToggleMutationFor:15`.
- **Evidens:** `historicalBest1RM` på `ExerciseWithSets` indlæses én gang, når datoen hentes i `WorkoutPageLoader.loadWorkoutForDate` (`:56`). Hvis brugeren har begge dage (fx mandag og onsdag) i `pageCache` (op til 30 sider, `MAX_PAGE_CACHE_SIZE = 30`), og sætter en ny PR i bænkpres på mandag uden at kalde `finishWorkout()`, invalideres onsdagens cachede `historicalBest1RM` ikke. Og hvis brugeren sletter et tidligere pas på en anden dato (`deleteWorkout`), genindlæses kun `date` (`WorkoutSessionWorkout.kt:94`), mens øvrige cachede dages `historicalBest1RM` ikke opdateres.
- **Eksisterende test:** Ingen test dækker `historicalBest1RM` på tværs af to cachede datoer.
- **Konkret rettelse:** Invalider øvrige cachede datoer (undtagen `currentPageDate`) når et pas slettes (`deleteWorkout`) eller når en øvelse slettes/swappes.

#### `CACHE-04` (`P2`) — `WorkoutSessionObservers` observerer ikke ændringer i `ProgramTemplate.restDaysPerRotation` eller `WorkoutDay`-strukturen
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionObservers.kt:245-280, 348-370`.
- **Kaldsvej:** `ProgramBuilderScreen` (tilføj/slet dag eller skift `restDaysPerRotation`) → `ProgramBuilderSave.writeProgram` → brugeren skifter til Today (`RotationVolumeBar`).
- **Evidens:**
  1. I `WorkoutSessionObservers.kt:247-279` bruger Observer #9 (`rotationWindow`) `trainingProgramRepository.getActiveProgramFlow()` kombineret med `completedWorkoutDates`, men inde i `combine`-blokken kaldes `val days = trainingProgramRepository.getWorkoutDaysForProgram(program.id)` som et engangs-suspend-kald (`:259`), ikke som en Flow! Tilføjer eller sletter brugeren en træningsdag i Program Builder (uden at `ProgramTemplate`-rækken ændrer sig), opdateres `rotationWindow` i Today aldrig.
  2. På `:351-353` har `getActiveProgramFlow()` en `.distinctUntilChanged { old, new -> old?.name == new?.name && old?.blockType == new?.blockType && old?.currentWeek == new?.currentWeek && old?.weekInBlock == new?.weekInBlock }`, som ignorerer `restDaysPerRotation`.
- **Eksisterende test:** Ingen.
- **Konkret rettelse:** Brug `trainingProgramRepository.getDaysWithSlotsForProgram(program.id)` (som er en Room `Flow`) via `flatMapLatest` i `WorkoutSessionObservers.kt:247-263`.

#### `CACHE-05` (`P2`) — `AnalyticsViewModel._allExercises` og `_prHistory` er engangs-snapshots i `init {}` og opdateres ikke, når øvelser oprettes/omdøbes/slettes eller nye PRs logges
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsViewModel.kt:211-214, 418-442, 460-476`.
- **Kaldsvej:** `ProgressScreen` (`AnalyticsViewModel.init` → `loadAvailableExercises()` og `loadPrs()`).
- **Evidens:** Mens `setupVolumeFlow`, `setupFrequencyFlow` og `setupRpeAdherenceFlow` abonnerer på reaktive Room-Flows, kaldes `loadAvailableExercises()` og `loadPrs()` kun én gang i `init {}` (og ved manuel `retryLoad()`). Hvis `AnalyticsViewModel` lever på backstacken, mens brugeren logger en ny PR på Today-skærmen eller omdøber/sletter en øvelse i `Exercises`, opdateres hverken `_prHistory` (Recent PRs) eller `_allExercises` (øvelsesnavne og picker-listen på Progress-skærmen).
- **Eksisterende test:** Ingen.
- **Konkret rettelse:** Lad `_allExercises` og `_prHistory` være drevet af Room-Flows (eller udløs refresh når `completedWorkoutDates` / `exerciseDao.getAllExercisesFlow()` emitter).

#### `CACHE-06` (`P2`) — `ExerciseLibraryViewmodel.idsBeforeCreate` er en skrøbelig in-memory diff-cache ved øvelsesoprettelse
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/exercises/ExerciseLibraryViewmodel.kt:67-68, 170-195`.
- **Kaldsvej:** `ExerciseLibraryScreen` (`onCreateExercise` → `viewModel.markCreatingExerciseForSelection()` → `EditExerciseScreen` → tilbage til `ExerciseLibraryScreen`).
- **Evidens:** `idsBeforeCreate: Set<Long>?` gemmes i RAM i `ExerciseLibraryViewmodel` før navigation til `EditExerciseScreen`. Ud over at fejle ved `"Update existing"` (`DATA-08`), tabes `idsBeforeCreate` ved procesdød mens brugeren er på `EditExerciseScreen`, så den nyoprettede øvelse ikke bliver auto-valgt ved tilbagevenden.
- **Eksisterende test:** `ExerciseLibraryViewModelTest.kt` tester kun normal oprettelse uden procesdød og uden `"Update existing"`.
- **Konkret rettelse:** Lad `EditExerciseScreen` skrive det gemte `exerciseId: Long` direkte til `navController.previousBackStackEntry?.savedStateHandle?.set("created_exercise_id", savedId)` og slet `idsBeforeCreate`.


---

### 4.4 Ydelse

#### `PERF-01` (`P1`) — `RestTimerBar` tvinger 60–120 Hz fuld recomposition under hele hviletimeren via `rememberFrameProgress`
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/components/ScaffoldBars.kt:127-129, 146-149, 201, 363-379`.
- **Kaldsvej:** `IronLogScaffold` → `RestTimerBar:107` → `rememberFrameProgress:363` (`while (true) { withFrameNanos { ... } }`).
- **Evidens:**
  ```kotlin
  // ScaffoldBars.kt:363-379
  @Composable
  internal fun rememberFrameProgress(
      isRunning: Boolean,
      totalSeconds: Int,
      remainingMs: Long,
      timeSource: TimeSource?
  ): Float {
      var progress by remember { mutableFloatStateOf(...) }
      if (!isRunning || timeSource == null) return ...
      LaunchedEffect(isRunning, remainingMs, totalSeconds) {
          val anchorRealtime = timeSource.elapsedRealtimeMs()
          while (true) {
              withFrameNanos {
                  val elapsedSinceTick = (timeSource.elapsedRealtimeMs() - anchorRealtime).coerceAtLeast(0L)
                  val liveRemaining = (remainingMs - elapsedSinceTick).coerceAtLeast(0L)
                  progress = smoothElapsed(totalSeconds, liveRemaining)
              }
          }
      }
      return progress
  }
  ```
  `rememberFrameProgress` opdaterer `var progress by remember { mutableFloatStateOf(...) }` på **hver eneste skærm-frame (60–120 Hz)** i de 2–5 minutter en hviletimer løber, og `RestTimerBar` læser `progress` direkte i composition-skopet (`val progress = ...`, `:127`, hvorefter `:146` sender `Modifier.fillMaxWidth(progress)` ind i en `Box`). Dermed recomponeres **hele `RestTimerBar`** (inkl. `Surface`, `Row`, `Icon`, 3× `Text` og preset-knapper) 60–120 gange i sekundet under hver eneste pause!
- **Eksisterende test:** `RestTimerBarSmoothProgressTest` tester kun den matematiske hjælpefunktion `smoothElapsed`, ikke recomposition-frekvensen.
- **Konkret rettelse:** Returnér `State<Float>` fra `rememberFrameProgress` og tegn fremdriftsbjælken i draw-fasen via `Modifier.drawBehind { drawRect(color = fillColor, size = size.copy(width = size.width * progressState.value)) }`, så 0 composables recomponeres pr. frame.

#### `PERF-02` (`P1`) — Hver `UnifiedSetRow` og hver `SwipeAdjustCell` abonnerer ufiltreret på `activeInputFlow.collectAsStateWithLifecycle()` og recomponerer hele træningssiden ved hvert numpad-tastetryk
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSetRowComponents.kt:172-186, 434-436`.
- **Kaldsvej:** `WorkoutCalendarScreen` → `ExerciseCard` → `UnifiedSetRow:146` (1 abonnement) + 3× `SwipeAdjustCell:409` pr. række (vægt, reps, RPE = 3 abonnementer pr. række).
- **Evidens:** I `UnifiedSetRow` (`:172`):
  `val activeInputState by activeInputFlow.collectAsStateWithLifecycle()`
  Og i `SwipeAdjustCell` (`:434`):
  `val activeInputState = activeInputFlow?.collectAsStateWithLifecycle()?.value`
  Ved et normalt træningspas med 6 øvelser á 4 sæt (24 rækker) oprettes **96 separate `StateFlow`-collectors** på `activeInputFlow`. Hver gang brugeren trykker på et ciffer på numpad'en (`ExerciseCardNumpad`), muteres `ActiveInputState.currentBuffer` (`WorkoutSessionNumpad.kt:109`). Fordi alle 96 collectors læser `.value` på det globale `ActiveInputState`-objekt før de tjekker `activeInputState?.setId == set.id`, **recomponeres samtlige 24 `UnifiedSetRow` og samtlige 72 `SwipeAdjustCell` ved hvert eneste tastetryk på numpad'en**!
- **Eksisterende test:** Ingen.
- **Konkret rettelse:** Udled en per-række/per-celle `remember(activeInputFlow, set.id, field) { activeInputFlow.map { state -> state?.takeIf { it.setId == set.id && it.field == field } }.distinctUntilChanged() }` (eller løft `collectAsStateWithLifecycle()` op én gang pr. `ExerciseCard` og send kun den relevante tekst/fokus-boolean ned til det aktive sæt).

#### `PERF-03` (`P2`) — `IronLogScaffold` læser `hazeState` og `snackbarHostState` samt bruger `AnimatedContent` om bundbaren, og `ExerciseCard` måler højde med `onGloballyPositioned` under scroll
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/components/IronLogScaffold.kt:193-260` og `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/ExerciseCard.kt:238-252`.
- **Kaldsvej:** `IronLogScaffold` (ydre app-ramme) og `WorkoutCalendarScreen` → `ExerciseCard:238`.
- **Evidens:** I `ExerciseCard.kt:241-244` sidder `Modifier.onGloballyPositioned { coordinates -> cardHeightPx = coordinates.size.height }` på hvert eneste øvelseskort i `LazyColumn`. Under expand/collapse af kort eller tastatur/numpad-animation skriver `onGloballyPositioned` til `var cardHeightPx by remember { mutableIntStateOf(0) }`, hvilket udløser et ekstra layout/recomposition-pass pr. frame.
- **Eksisterende test:** Ingen.
- **Konkret rettelse:** Erstat `onGloballyPositioned` + `cardHeightPx`-state i `ExerciseCard.kt:241` med `Modifier.onSizeChanged` eller tegn venstre accent-kant direkte i `Modifier.drawWithContent` (hvor `size.height` allerede er kendt i draw-fasen uden state-write!).

#### `PERF-04` (`P2`) — Manglende SQLite-indekser på `planned_workouts(isCompleted, scheduledDate)` og `planned_exercises(workoutId, orderIndex)`
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/data/models/PlannedWorkout.kt:9-13` og `PlannedExercise.kt:16-33` vs. `AnalyticsDao.kt:134-540` og `WorkoutDao.kt:116-695`.
- **Kaldsvej:** Alle historik-, volumen-, PR- og AI-eksport-queries i `AnalyticsDao` og `WorkoutDao`.
- **Evidens:** `planned_workouts` har kun enkeltkolonne-indekser på `programId`, `scheduledDate` og `workoutDayId`. Næsten samtlige tunge queries i `AnalyticsDao` (`getMuscleVolumeSets`, `getRpeAdherenceRows`, `getSessionsPerDay`, `getWorkoutsInRangeWithDetails`, `getRawPrSetsForExercises`, `getSetRowsForPrs`) filtrerer på `WHERE pw.isCompleted = 1 AND pw.scheduledDate BETWEEN :start AND :end`. Og `planned_exercises` har indeks på `workoutId`, men ikke sammensat på `(workoutId, orderIndex)`.
- **Eksisterende test:** Ingen query-plan-test.
- **Konkret rettelse:** Tilføj sammensat `Index(value = ["isCompleted", "scheduledDate"])` på `PlannedWorkout` og `Index(value = ["workoutId", "orderIndex"])` på `PlannedExercise` i næste Room-migration.

#### `PERF-05` (`P2`) — N+1 sekventielle DB-opslag i `LoggingRepository.saveWorkoutTemplate` og `ProgramRepository.advanceProgramToWeek`
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/data/repository/LoggingRepository.kt:101-130` og `ProgramRepository.kt:95-128`.
- **Kaldsvej:** `WorkoutSessionWorkout.saveCurrentWorkoutAsTemplate:47` → `LoggingRepository.saveWorkoutTemplate:92` og `WorkoutSessionWorkout.advanceProgramBlockOrWeek:161` → `ProgramRepository.advanceProgramToWeek:88`.
- **Evidens:**
  1. I `LoggingRepository.saveWorkoutTemplate` (`:101-125`) kaldes `workoutDao.getSetsForPlannedExercise(plannedEx.id)` inde i en `for ((index, plannedEx) in plannedExercises.withIndex())`-løkke i stedet for ét samlet `workoutDao.getSetsForExercises(plannedExercises.map { it.id })`.
  2. I `ProgramRepository.advanceProgramToWeek` (`:95-128`) hentes `programDao.getDaysWithSlotsForProgramSnapshot(programId)` (eller løbes `days` igennem), hvorefter `programDao.updateExerciseSlot(updated)` og `workoutDao.updateOpenPlannedExerciseForWeek(...)` kaldes enkeltvis i en indlejret løkke for hvert slot på hver dag.
- **Eksisterende test:** Ingen performance-test.
- **Konkret rettelse:** Brug `workoutDao.getSetsForExercises(...)` i `saveWorkoutTemplate`, og pak ugeskiftet i `ProgramRepository.advanceProgramToWeek` ind i én `db.withTransaction` med batch-`@Update`.

#### `PERF-06` (`P2`) — `ExerciseDao.getAllExercisesWithPerformance` udfører 2 korrelerede subqueries pr. øvelse uden `isCompleted = 1`-filter på `planned_workouts`
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/data/local/ExerciseDao.kt:17-37`.
- **Kaldsvej:** `ExerciseLibraryViewmodel` / `AnalyticsViewModel.loadAvailableExercises:425` → `ExerciseRepository.getAllExercisesWithPerformance:23`.
- **Evidens:** Queryen kører to korrelerede subqueries (`MAX(s.weight)` og `MAX(pw.scheduledDate)`) for hver række i `exercises`. Den anden subquery (`SELECT MAX(pw.scheduledDate) FROM planned_workouts pw INNER JOIN planned_exercises pe ... WHERE pe.exerciseId = e.id`) tjekker ikke `pw.isCompleted = 1` eller `EXISTS (SELECT 1 FROM set_inputs s WHERE s.plannedExerciseId = pe.id AND s.isCompleted = 1)`, så et fremtidigt eller uafsluttet åbent pas tæller som `lastPerformedDate`!
- **Eksisterende test:** `ExerciseDaoTest` tester ikke uafsluttede pas i `getAllExercisesWithPerformance`.
- **Konkret rettelse:** Omskriv `getAllExercisesWithPerformance` til ét `LEFT JOIN` på en aggregeret subquery over gennemførte sæt (`s.isCompleted = 1 AND pw.isCompleted = 1`).

#### `PERF-07` (`P2`) — `BackupRepository` holder 4–5 fulde kopier af databasen i RAM under import/export, og `BackupScreen` laver synkront `ContentResolver.query` på Main-tråden
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/data/repository/BackupRepository.kt:53-61, 81-92, 94-114, 145-148, 186-202, 225` og `app/src/main/java/com/example/mymenuapp/ui/screens/backup/BackupScreen.kt:108-115, 202`.
- **Kaldsvej:** `BackupScreen` (vælg fil) → `pickedFileName(context, uri):202` (Main thread) → `BackupViewModel.confirmImport` → `BackupRepository.importBackup:94`.
- **Evidens:**
  1. I `BackupRepository.importBackup` holdes `raw: String`, `payload: BackupPayload`, `normalized: BackupPayload` (`:145`) samtidig på heapen, mens `writePreRestoreCopy()` (`:147`) læser hele den nuværende DB ind i et nyt `BackupPayload` og serialiserer til en `prettyPrint = true`-streng, hvorefter `restore(normalized)` kalder `payload.withZeroIdsNormalized()` **endnu en gang** på `:225` (ren dublet af `:145`). Under `exportBackup` læser `verifyWritten` (`:86`) hele filen ubegrænset ind igen med `bufferedReader().readText()`.
  2. I `BackupScreen.kt:202` kaldes `pickedFileName(context, uri)` (`:108-115` → `context.contentResolver.query(...)`) synkront på Main-tråden i `rememberLauncherForActivityResult`-callbacket.
- **Eksisterende test:** Ingen.
- **Konkret rettelse:** Fjern dublet-kaldet `payload.withZeroIdsNormalized()` i `BackupRepository.kt:225`, brug `Json.encodeToStream`/`decodeFromStream`, og flyt `pickedFileName` over på `ioDispatcher` i `BackupViewModel.onImportFilePicked`.

---

### 4.5 Platform, livscyklus og sikkerhed

#### `SEC-01` (`P1`) — 2,31 MB privat træningshistorik i klartekst (`fitnotes_import.sql`) + 4,65 MB ubrugte billeder/lydfiler pakkes ind i enhver APK
- **Fil:linje:** `app/src/main/assets/fitnotes_import.sql` (2.308.211 bytes, 9.948 linjer), `app/src/main/assets/ChatGPT Image 24. apr. 2026, 18.34.30.png` (2,08 MB), `app/src/main/assets/123.png` (1,87 MB), `app/src/main/assets/Icon2.png` (218 KB), `app/src/main/assets/Icon1.png` (193 KB), `app/src/main/res/raw/timer_beep.wav` (182 KB), `app/src/main/assets/5775c268-0a2f-427b-8ce1-bed1aed1120a.jpg` (73 KB), `app/src/main/assets/Icon3.png` (23 KB), `app/src/main/assets/normalize_exercises.sql` (5,7 KB).
- **Kaldsvej:** Pakkes automatisk af AGP ind i enhver bygget debug/release APK.
- **Evidens:** `git grep -n -E "fitnotes_import|normalize_exercises|R\.raw|assets\.open|123\.png|5775c268|ChatGPT Image|Icon1|Icon2|timer_beep" app/src/` giver **0 hits** i produktionskoden (`WorkoutTimerService.playBeep()` bruger `ToneGenerator`, ikke `R.raw.timer_beep`). `fitnotes_import.sql` indeholder ejerens komplette, ufiltrerede træningslog fra 2022–2026 (6.740 sæt på tværs af 384 datoer med personlige noter).
- **Eksisterende test:** Ingen.
- **Konkret rettelse:** Slet de 8 ubrugte filer i `app/src/main/assets/` samt `app/src/main/res/raw/timer_beep.wav`.

#### `STATE-11` (`P1`) — `WorkoutTimerService` efterlader zombie-notifikation ved hurtig Skip før `onCreate()` og risikerer `ForegroundServiceDidNotStartInTimeException` ved hurtig un-tick
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/service/WorkoutTimerService.kt:106-132, 210-240`, `IronLogScaffold.kt:121` og `WorkoutSessionToggle.kt:51-56`.
- **Kaldsvej:** `WorkoutSessionViewModel.startRestTimerService:298` (`timerManager.startTimer(seconds)` + `context.startForegroundService(intent)`) → brugeren trykker straks `Skip` i `RestTimerBar` (`IronLogScaffold.kt:121` → `timerManager.skipTimer()`) eller fjerner fluebenet (`stopRestTimer:51` → `context.stopService`).
- **Evidens:**
  1. **Zombie-notifikation ved hurtig Skip:** `onTimerSkip` i `IronLogScaffold.kt:121` kalder kun `timerManager.skipTimer()` uden at stoppe `WorkoutTimerService`. Hvis brugeren trykker `Skip` inden `WorkoutTimerService.onCreate()` når at køre, er `timerManager.timerState.value.isRunning` allerede `false` når `onCreate()` starter sin `collect`-coroutine (`:106-132`), så `wasRunning` bliver aldrig `true`. Derefter kører `onStartCommand(ACTION_START)` (`:212-224`) og kalder `postForeground(NOTIFICATION_ID, notification)` uden at tjekke `timerManager.timerState.value.isRunning`! Resultat: servicen og nedtællings-notifikationen bliver hængende forevigt i forgrunden.
  2. **Crash-risiko ved hurtig un-tick:** Hvis brugeren klikker og straks af-klikker fluebenet på et sæt, kalder `stopRestTimer()` (`WorkoutSessionToggle.kt:54`) `context.stopService(Intent(context, WorkoutTimerService::class.java))` mens `startForegroundService` stadig er in-flight før `startForeground()` er kaldt — hvilket på Android 12–15 udløser `ForegroundServiceDidNotStartInTimeException`.
- **Eksisterende test:** `WorkoutTimerServiceLifecycleTest` og `WorkoutTimerServiceNotificationTest` tester kun `internal`-hjælpefunktioner og kalder aldrig `onCreate()` eller `onStartCommand()`.
- **Konkret rettelse:** I `WorkoutTimerService.onStartCommand(ACTION_START)` (`:212-224`): kald altid `postForeground(...)` først (for at opfylde Androids `startForegroundService`-kontrakt), og tjek umiddelbart bagefter `if (!timerManager.timerState.value.isRunning) { stopForeground(STOP_FOREGROUND_REMOVE); stopSelf(); return START_NOT_STICKY }`.

#### `BUG-17` (`P1`) — `RestTimerBar` viser forkert tid og 50 % forskudt progress-bar ved øvelsesspecifik hviletid, og preset-skift på fane 2–4 opdaterer hverken DataStore eller `WorkoutTimerService`
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionToggle.kt:164-165` → `WorkoutSessionViewModel.kt:266` (`startExerciseRestTimer`) vs. `IronLogScaffold.kt:122-128, 204-210, 329-339` og `ScaffoldBars.kt:120-129, 201, 351-355`.
- **Kaldsvej:** Brugeren har global hviletid 180s og øvelsesspecifik hviletid 90s → logger sæt → `startExerciseRestTimer(90)` → `RestTimerBar`.
- **Evidens:**
  1. `startExerciseRestTimer(90)` starter `TimerManager` og `WorkoutTimerService` på 90s uden at ændre den globale `restTimerDuration` (180s). Men `IronLogScaffold.kt:205-210, 331` sender `selectedDuration = restTimerDuration` (180s) ind i `RestTimerBar`. Dermed viser preset-knappen `"3:00 ▾"` i stedet for `"1:30 ▾"`, og progress-baren (`smoothElapsed(total = 180, remainingMs = 90_000)` i `ScaffoldBars.kt:127-129`) **starter på 50 % fremdrift ved sekund 0**!
  2. På fane 2–4 (Program, Exercises, Progress) er `logViewModel == null` (`IronLogScaffold.kt:108, 114`). Vælger brugeren et nyt preset i `RestTimerBar` (`:122-128`), kaldes kun `timerManager.startTimer(seconds)`: `userPrefsRepository.setRestTimerSeconds` opdateres ikke, og `WorkoutTimerService` får ikke `ACTION_START` (notifikationens chronometer opdateres ikke).
- **Eksisterende test:** Ingen test dækker `RestTimerBar` med øvelsesspecifik hviletid eller preset-skift når `logViewModel == null`.
- **Konkret rettelse:** Tilføj `val totalSeconds: Int = 0` til `TimerState` (`TimerManager.kt:17-20`), brug `timerState.totalSeconds.takeIf { it > 0 } ?: selectedDuration` i `RestTimerBar`, og flyt `startRestTimer(seconds)` (inkl. DataStore-skrivning og service-start) ind i `ScaffoldTimerViewModel`.

#### `SEC-02` (`P2`) — `AiExportViewModel` skriver hele brugerens træningshistorik ukrypteret til `cacheDir/ironlog_prompt_latest.txt` ved hver åbning af skærmen uden oprydning
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportViewModel.kt:237-244, 334, 354, 471, 525`.
- **Kaldsvej:** `AiExportScreen` → `AiExportViewModel.init` / filter-ændring → `scheduleGeneration:354` → `writePromptToCache:237`.
- **Evidens:** Så snart `hasSeenAiDisclaimer == true`, skriver `scheduleGeneration()` hele AI-rapporten til `File(context.cacheDir, "ironlog_prompt_latest.txt")` ved hver åbning og filterændring — selv hvis brugeren aldrig eksporterer. Kommentaren på `:235` angiver, at det er en test-/inspektions-bagdør (`// Cache copy of the prompt, so the transport can be inspected without the clipboard`). Filen og `cacheDir/exports/ironlog_export_latest.csv` (`:334`) slettes aldrig.
- **Eksisterende test:** `AiExportViewModelTest.kt:419, 1608` asserter på cache-filen.
- **Konkret rettelse:** Begræns `writePromptToCache` til `if (BuildConfig.DEBUG)` og ryd `cacheDir/exports/` op ved app-start eller i `onCleared()`.

#### `STATE-12` (`P2`) — `WorkoutTimerService.onDestroy()` kalder ubetinget `timerManager.stopTimer()`, og `TimerManager` bruger heltalsdivision der viser `0:00` med `isRunning = true`
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/service/WorkoutTimerService.kt:283-289` og `app/src/main/java/com/example/mymenuapp/domain/TimerManager.kt:74-91, 111, 129`.
- **Kaldsvej:** `FinishedRestNotification.onRestFinished:62` (`delay(3000); stopSelf()`) → `WorkoutTimerService.onDestroy:283` → `timerManager.stopTimer()`.
- **Evidens:**
  1. Når en hvile udløber, venter `FinishedRestNotification` 3 sekunder og kalder `stopSelf()`. Hvis brugeren inden for disse 3 sekunder (eller netop som `stopSelf()` eksekveres) starter en ny hviletimer, eller hvis OS genstarter servicen under hukommelsespres, kalder `onDestroy()` ubetinget `timerManager.stopTimer()`, som dræber den nyopstartede timer og sletter DataStore-deadlinen!
  2. I `TimerManager.init` (`:81`) og `tick()` (`:111, 129`) beregnes `remainingSeconds = (remainingMs / 1000L).toInt()` (trunkering mod 0). Når `remainingMs` er `1..999` ms, er `secondsRemaining == 0` mens `isRunning == true` i op til et helt sekund.
- **Eksisterende test:** `TimerManagerTest` træder kun frem i hele sekunder (`advanceTimeBy(1000)`), og `WorkoutTimerServiceLifecycleTest` kalder aldrig `onDestroy()`.
- **Konkret rettelse:** Fjern `timerManager.stopTimer()` fra `WorkoutTimerService.onDestroy()`, og brug ceiling-division `((remainingMs + 999L) / 1000L).toInt()` i `TimerManager.kt:81, 111, 129`.

#### `BUG-18` (`P2`) — Build-, ProGuard/R8- og `TimeSource`-huller (`profile` arver u-konfigureret `release`, ubeskyttede enums ved `valueOf`, og 14 steder der omgår `TimeSource`)
- **Fil:linje:**
  1. `app/build.gradle.kts:24, 46-58` (`create("profile") { initWith(getByName("release")) }` står *før* `release { isMinifyEnabled = true; proguardFiles(...) }`).
  2. `app/proguard-rules.pro:8-39` vs. `UserPreferencesRepository.kt:33, 126` (`ThemeMode.valueOf`), `BlockType.kt:24`, `ProgressionStrategy.kt:31, 42` (`ProgressionPreset.entries`).
  3. `ProgramBuilderViewModel.kt:261, 463, 771, 792`, `MuscleGroupTargetRepository.kt:29`, `BackupScreen.kt:290`, `WorkoutPageLoader.kt:217`, `WorkoutTimerService.kt:259, 261`, `WorkoutDao.kt:55, 323, 341, 357, 680`, `LoggingRepository.kt:47, 535, 761`, `ProgramRepository.kt:51, 124`, `TrainingProgramNavHost.kt:175` → `SettingsScreen.kt:77`, `RelativeStrength.kt:59`, `RotationCalculator.kt:77, 166`, `AiReportEngine.kt:152, 166`.
- **Evidens:**
  1. I `app/build.gradle.kts:46-58` kaldes `initWith(getByName("release"))` før `release` er konfigureret, så `profile`-buildtypen får `isMinifyEnabled = false` og tomme `proguardFiles`.
  2. `ThemeMode`, `BlockType` og `ProgressionPreset` har ikke `@Serializable`, men slås op via `.valueOf` / `.entries` på rå enum-navne i DataStore/Room uden `-keepclassmembers enum`-regel i `proguard-rules.pro`.
  3. 14 steder i produktionskoden kalder `System.currentTimeMillis()`, `Date()`, `LocalDateTime.now()` eller `LocalDate.now()` direkte — selv i klasser (`ProgramBuilderViewModel`, `WorkoutPageLoader`, `LoggingRepository`, `ProgramRepository`, `BackupScreen`), der **allerede har `TimeSource` injiceret**!
- **Eksisterende test:** Ingen R8-test; `FakeTimeSource` i unit-tests omgås lydløst af de direkte systemkald.
- **Konkret rettelse:** Flyt `release`-blokken op før `profile` i `app/build.gradle.kts`, tilføj `-keepclassmembers enum com.example.mymenuapp.** { *; }` i `app/proguard-rules.pro`, og erstat de 14 direkte ur-kald med den injicerede `timeSource` (+ `Locale.US` i `AiReportEngine.kt:152`).

#### `SEC-03` (`P3`) — Manglende `EXTRA_IS_SENSITIVE` ved kopiering af AI-rapport til clipboard og `android:allowBackup="true"` med sortliste i `AndroidManifest.xml`
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportSections.kt:364-367` og `app/src/main/AndroidManifest.xml:17-19` (`res/xml/backup_rules.xml`, `res/xml/data_extraction_rules.xml`).
- **Evidens:** `CopyPromptToClipboard` (`:365`) sætter ikke `ClipDescription.EXTRA_IS_SENSITIVE`, og `AndroidManifest.xml:17` har `android:allowBackup="true"` med `<exclude>`-lister, så nye filer uden for de ekskluderede mapper automatisk sikkerhedskopieres til skyen.
- **Konkret rettelse:** Sæt `android:allowBackup="false"` i `AndroidManifest.xml` (da appen har sin egen eksplicitte SAF-backup) og markér `ClipData.description.extras` ved behov.

---

### 4.6 Kodehygiejne

#### `HYG-01` (`P3`) — 4 døde features i produktionskoden, som kun holdes kunstigt i live af deres egne unit-tests (0 kald/læsere i `app/src/main/`)
- **Fil:linje (verificeret med `git grep` i hele `app/src/`):**
  1. `TimerManager.appInForeground`, `setScreenMounted`, `setActivityVisible` (`TimerManager.kt:54-67` + observer-kaldene i `WorkoutCalendarScreen.kt:115-118, 124, 129-130, 137`) — `appInForeground` har **0 læsere i `app/src/main/`** (kun `TimerManagerTest.kt:384-395`).
  2. `AiExportViewModel.onSharePromptClicked()` (`AiExportViewModel.kt:382-386`) + `ExportEvent.SharePrompt` (`AiExportUiState.kt:18`, `AiExportScreen.kt:156-169`) — **0 UI-kald i `app/src/main/`**, men holdes i live af 10 tests i `AiExportViewModelTest.kt` og `AiExportShareFailureTest.kt`.
  3. `UserPreferencesRepository.lastExportDestination` + `saveLastExportDestination` (`UserPreferencesRepository.kt:78-89`) og `volumeCockpitEnabled` + `setVolumeCockpitEnabled` (`:69, 148, 188-192, 350-356`) — **0 læsere i UI/VMs**, kun egne tests.
  4. `AnalyticsRepository.getActualPR` (`AnalyticsRepository.kt:439-457`) + `AnalyticsDao.getActualPRWithFallback` (`AnalyticsDao.kt:364`) + `AnalyticsDao.getRepMaxCandidates` (`:395`) — **0 kald i `app/src/main/`**, kun `AnalyticsRepositoryTest.kt:104-190`.
- **Konkret rettelse:** Slet de 4 døde features og deres tilhørende orphan-tests.

#### `HYG-02` (`P3`) — 22 ubrugte DAO-metoder, domæneklasser og UI-hjælpere med 0 kald i hele `app/src/`
- **Fil:linje (verificeret med `git grep`):**
  - **Domain:** `AxisScale.kt:1-98` (hel fil, kun `AxisScaleTest.kt`), `BackoffSet` (`ProgressionEngine.kt:30-34` + efterladte KDoc-blokke `:78-101`), `RotationCalculator.scaleWeeklyTarget` (`RotationCalculator.kt:230-235`).
  - **DAO (`ProgramDao.kt` & `WorkoutDao.kt`):** `updateWeekInBlock` (`ProgramDao.kt:30`), `updateProgramBlockType` (`:33`), `insertWorkoutDays` (`:39`), `ProgramWithCount` + `getAllProgramsWithCount` (`:137-150`), `deleteDaysForProgram` (`:156`), `updateActiveProgramSlotWeightByExerciseId` (`:271`), `updateActiveProgramSlotRpeByExerciseId` (`:282`), `updateActiveProgramSlotRepsByExerciseId` (`:293`), `getActiveProgramSlotsForExercise` (`:304`), `deleteDaysByProgramId` (`:328`), `WorkoutDao.getBlockPRForExercise` (`WorkoutDao.kt:562`), `WorkoutDao.updateOpenPlannedExerciseWeight` (`:575`).
  - **ViewModel / State / UI:** `WorkoutSessionState.muscleGroupTargets` (`WorkoutSessionState.kt:177, 205` + `WorkoutSessionObservers.kt:212-228, 384-392` — skrives i et flow men læses aldrig), `ExerciseLibraryViewmodel.undoLastDelete` (`:307`), `AiExportDataLoader.parseRpeAuto` (`:472`), `ProgramBuilderGridAndSheets.kt:239, 256` (`stackRoundWarning`, `StackRoundChip`), `ChipColors.kt:125, 196` (`ironLogAssistChipColors`, `ironLogAssistChipOutlineColors`), `FadeEdges.kt:85` (`Modifier.horizontalFadeEdges`), `IronLogRows.kt:422` (`RowProgressionTag`), `Theme.kt:436` (`blockAccent`).
- **Konkret rettelse:** Fjern de ubrugte funktioner og DAO-metoder.

#### `HYG-03` (`P3`) — 6 separate `Json`-instanser med inkonsistente flags på tværs af kodebasen
- **Fil:linje:** `DatabaseModule.kt:68-81` (`@Named("ironlog_json")`), `BackupRepository.kt:42`, `AiExportViewModel.kt:978, 979`, `AiExportDataLoader.kt:479` og `ProgressionStrategyParser.kt:12`.
- **Evidens:** 6 steder konfigurerer deres egen `Json { ... }`, hvoraf `AiExportViewModel.kt:978` og `AiExportDataLoader.kt:479` mangler `encodeDefaults = true` (`DATA-09`).
- **Konkret rettelse:** Brug den injicerede `@Named("ironlog_json") Json` (og `ProgressionStrategyParser.defaultJson`) som eneste SSOT.

#### `HYG-04` (`P3`) — 3 forskellige Undo-arkitekturer i samme skærm (`WorkoutSessionViewModel`)
- **Fil:linje:** `WorkoutSessionSets.kt:247-282` (`setDeletedEvent: Channel<SetUndoPayload>`), `WorkoutSessionExercises.kt:457-512` (`lastSwapUndo: InPlaceSwapUndo?` + `swapUndoEvent: Channel<SwapUndoPayload>`) og `WorkoutSessionExercises.kt:514-562` + `LoggingRepository.kt:162` (`state.deletedExerciseId` + mutable `lastDeletedExercise` på singleton-repository).
- **Evidens:** Sæt-sletning sender et fuldt, selvstændigt `SetUndoPayload` gennem en `Channel`. Øvelsesskift blander en `Channel<SwapUndoPayload>` med en lokal `var lastSwapUndo: InPlaceSwapUndo?` i `WorkoutSessionExercises`. Øvelsessletning muterer en `var lastDeletedExercise` direkte på det singleton-scopede `LoggingRepository` (`DATA-04`).
- **Konkret rettelse:** Standardisér alle 3 Undo-flows i Log til selvstændige, immutable Undo-payloads sendt gennem `Channel`, uden mutable state på `LoggingRepository`.

#### `HYG-05` (`P3`) — `MyMenuApp.onCreate` opretter u-supervised `CoroutineScope(Dispatchers.IO)`, og 19 produktionsfiler overstiger 600 linjer
- **Fil:linje:** `app/src/main/java/com/example/mymenuapp/MyMenuApp.kt:19` samt `ProgressScreen.kt` (1.236L), `PostSessionFlashScreen.kt` (1.117L), `AiExportViewModel.kt` (982L), `ProgramBuilderViewModel.kt` (870L), `AiExportSections.kt` (844L), `VolumeCockpitScreen.kt` (835L), `ExerciseGridCard.kt` (829L), `LoggingRepository.kt` (799L).
- **Konkret rettelse:** Injicér `@IoDispatcher` + `SupervisorJob()` i `MyMenuApp`, og udskil AI-patch-import/apply/undo (`AiExportViewModel.kt:552-975`, ~420 linjer) i en dedikeret hjælpeklasse.

#### `HYG-06` (`P3`) — Forældede klassenavne og filstier i `docs/arkitektur/PROJEKTKORT.md`
- **Fil:linje:** `docs/arkitektur/PROJEKTKORT.md:26, 29, 30`.
- **Evidens:** Linje 29 oplister 6 slettede klasser (`OneRmTrendCalculator`, `ReadinessAdvisor`, `ReadinessTrend`, `WellnessSignal`, `FormGapCalculator`, `SessionDurationCalculator`), linje 26 peger på `ui/screens/training/program/ProgressionUtils.kt` (faktisk sti: `.../program/create/ProgressionUtils.kt`), og linje 30 peger på `ui/screens/training/ai/AiExportScreen.kt` (faktisk sti: `ui/screens/analytics/AiExportScreen.kt`).
- **Konkret rettelse:** Opdatér `docs/arkitektur/PROJEKTKORT.md:26, 29, 30`.

---

### 4.7 Tests

#### Styrker i den eksisterende test-suite
- **Høj determinisme i domain-tests:** `ProgressionEngineRpeToleranceTest.kt:33-84`, `VolumeToleranceTest.kt:14-55`, `EffectiveTargetRotationHarmonizationTest.kt:23-146` og `TimerManagerTest.kt` (med `FakeTimeSource` og `BlockingTimeSource` + `CountDownLatch`) er eksemplarisk konstrueret til at fange grænseværdier og tråd-races uden `Thread.sleep`.

#### Konkrete test-fejl, grønne løgne og mutationshuller (`TEST-01`..`TEST-07`)

1. **`TEST-01` (`P1`) — `WorkoutSessionPageTest.kt:2097-2112` tester den forkerte metode for `startForegroundService`-exception ("grøn løgn"):**
   - **Fil:linje:** `app/src/test/java/com/example/mymenuapp/ui/screens/training/log/WorkoutSessionPageTest.kt:2097-2112`.
   - **Evidens:** Testen `finishing still succeeds when the timer service refuses to stop` konfigurerer på linje 2102:
     `every { context.startForegroundService(any()) } throws IllegalStateException("not allowed")`
     og kalder derefter `vm.finishWorkout()`, som kun kalder `stopRestTimer()` (`context.stopService`), **aldrig** `startForegroundService()`! Hvis man sletter linje 2102, er testen stadig grøn — og hvis man i stedet kalder `vm.toggleSetCompleted(0, 0, true)`, **crasher testen med ufanget `IllegalStateException` og taber DB-skrivningen** (`STATE-01`).
2. **`TEST-02` (`P1`) — `AiReportEngineTest.kt:266-341` låser en domænefejl (`BUG-01`) fast som forventet adfærd:**
   - **Fil:linje:** `app/src/test/java/com/example/mymenuapp/domain/AiReportEngineTest.kt:266-341` og `146-160, 526-542`.
   - **Evidens:** Testene `a session with only warm-up sets gets no adherence line` og `a session of warm-ups alone states that it has no working sets` opretter et pas den 14. juli med **140 kg** og et nyt pas en uge senere (21. juli) med **40 kg og 50 kg**, og asserter at hele passet den 21. juli droppes som `"warm-up sets only"`, fordi `50 < 140 * 0.4`. Tilsvarende asserter linje 146–160 og 526–542 på `"1 set"` samtidig med `"top set then 2 back-offs"` (`BUG-11`).
3. **`TEST-03` (`P1`) — `ProgressionEngineTest.kt:564-579, 660-667` skjuler rep-progressionsfejlen (`BUG-07`) ved at teste ved `reps = 12 == maxReps`:**
   - **Fil:linje:** `app/src/test/java/com/example/mymenuapp/domain/ProgressionEngineTest.kt:564-579, 660-667`.
   - **Evidens (mutationsbevis):** Begge tests skal bevise, at under-ordineret vægt eller manglende sæt forhindrer progression i `DoubleProgression`. Men begge tests sender `reps = 12` ind på en `8..12`-strategi. I `ProgressionEngine.kt:279` beregnes `(working.minOf { it.reps } + 1).coerceIn(8, 12)` → `(12 + 1).coerceIn(8, 12) = 12`! Hvis man muterer testens input fra `reps = 12` til `reps = 10`, returnerer `calculateDoubleProgressionTarget` `11 reps` (progression!) på trods af kun 1 gennemført sæt og 20 kg under ordineret vægt.
4. **`TEST-04` (`P1`) — `ProgramBuilderViewModelTest.kt:1561-1590` skjuler rotationsfejlen (`BUG-08`) ved at teste med 0 træningsdage:**
   - **Fil:linje:** `app/src/test/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderViewModelTest.kt:1561-1590`.
   - **Evidens (mutationsbevis):** Testen verificerer `muscleGroupTargets` på en nyoprettet ViewModel uden tilføjede dage (`daysCount = 0`). I `ProgramBuilderViewModel.kt:218` falder `if (totalDays > 0) totalDays else 7` tilbage til `7` kun når `totalDays == 0`! Så snart testen tilføjer 4 træningsdage med `restDaysPerRotation = -1` (Auto), fejler beregningen med `rotationDays = 4` i stedet for `7`.
5. **`TEST-05` (`P2`) — `PlannedVolumeCalculatorTest.kt:241-254` og `VolumeCockpitViewModelTest.kt:132-168` scrubber kun mellem uger med `backoffSets > 0`:**
   - **Fil:linje:** `app/src/test/java/com/example/mymenuapp/domain/volume/PlannedVolumeCalculatorTest.kt:241-254` og `VolumeCockpitViewModelTest.kt:132-168`.
   - **Evidens:** Begge tests scrubber fra Accumulation uge 1 (2 back-offs) til Accumulation uge 3 (3 back-offs). Ingen test scrubber til Intensification uge 3, Peak uge 1–2 eller Deload (`backoffSets = 0`), hvor planlagt volumen på `BLOCK_DEFAULT`-øvelser falder til `1` sæt (`BUG-06`).
6. **`TEST-06` (`P2`) — `WorkoutTimerServiceLifecycleTest` og `WorkoutTimerServiceNotificationTest` tester kun hjælpefunktioner og aldrig `Service.onCreate` / `onStartCommand` / `onDestroy`:**
   - **Fil:linje:** `app/src/test/java/com/example/mymenuapp/service/WorkoutTimerServiceLifecycleTest.kt:1-120` og `WorkoutTimerServiceNotificationTest.kt:1-130`.
   - **Evidens:** Begge testklasser instantierer `WorkoutTimerService()` direkte og kalder `internal`-metoder (`buildCountdownNotification`, `onRestFinished`), men kalder aldrig `onCreate()`, `onStartCommand()` eller `onDestroy()`. Derfor fanges hverken `STATE-11` (zombie-notifikation ved hurtig Skip) eller `STATE-12` (`onDestroy` dræber aktiv `TimerManager`).
7. **`TEST-07` (`P2`) — `AnalyticsViewModelTest` mangler tests for `setupKeyLiftPrFlow`-kropsvægt, `loadPrs`-`weighIns`, `resolveBodyweight`/`logBodyweight`-fejl og `AiExportViewModelTest` har 10 orphan-tests på død kode:**
   - **Fil:linje:** `app/src/test/java/com/example/mymenuapp/ui/screens/analytics/AnalyticsViewModelTest.kt` og `AiExportViewModelTest.kt` / `AiExportShareFailureTest.kt`.
   - **Evidens:** `AnalyticsViewModelTest` opdager ikke, at `loadPrs()` glemmer at sende `weighIns` til `PrCalculator.findPrs` (`BUG-04`), eller at `findWeight` i `setupKeyLiftPrFlow` bruger 100 dage gamle vejninger (`BUG-04`). Omvendt bruger `AiExportViewModelTest` og `AiExportShareFailureTest` 10 tests på at teste `onSharePromptClicked()`, som har 0 kald i produktions-UI'et (`HYG-01`).

---

## 3. Samlet register

| ID | Prio | Fil:linje | Scenarie | Test | Rettelse | Sikkerhed |
|---|---|---|---|---|---|---|
| `DATA-01` | **P0** | `ProgramBuilderViewModel.kt:452-465, 710-726, 783-794` | Brugeren redigerer program (ændring B) mens auto-save Job #1 skriver ændring A i `withContext(NonCancellable)`. Det annullerede Job #1 sætter `isDirty = false` på `:464`. Ved Tilbage inden 1,5s springer `flushPendingSave()` over på `:787`, og ændring B tabes permanent. | Ingen test redigerer under aktiv `performSave()`. | Tilføj `ensureActive()` før `_uiState.update` i `triggerAutoSave:462` og sammenlign `editVersion` mod `stateAtSave.editVersion`. | **Påvist** |
| `STATE-01` | **P0** | `WorkoutSessionToggle.kt:72-172` → `WorkoutSessionViewModel.kt:266, 293-335` | Brugeren afkrydser et sæt mens skærmen låses / appen baggrundes på Android 12–15. `startForegroundService` (`:334`) kaldes uden `runCatching` *før* `toggleDbChannel.trySend` (`:172`). Kaster OS `ForegroundServiceStartNotAllowedException`, tabes sættet fra DB og appen crasher. | `WorkoutSessionPageTest.kt:2097` mocker `startForegroundService`, men kalder kun `finishWorkout()` (`TEST-01`). | Pak `startForegroundService` ind i `runCatching` (`:334`), og flyt `toggleDbChannel.trySend` (`:172`) op før `userPrefsRepository`-kaldet og timer-starten (`:162-166`). | **Påvist** |
| `CACHE-01` | **P1** | `WorkoutCalendarScreen.kt:121-125`, `WorkoutSessionPages.kt:79-80` | `WorkoutCalendarScreen` forlader composition ved skift til Exercises, Program Builder, Volume Cockpit eller Backup. Ved tilbagevenden oprettes ny `var firstResume = true` (`:121`), som sluger `ON_RESUME` uden at kalde `viewModel.onResume()`, så Today viser forældet cache. | Ingen (`WorkoutSessionPageTest:2309` kalder `onResume()` direkte). | Flyt `hasCompletedInitialResume` ind på `WorkoutSessionViewModel` og kald `onResume()` + `refreshToday()` ved re-entry. | **Påvist** |
| `DATA-02` | **P1** | `WorkoutSessionExercises.kt:120-230` → `WorkoutSessionSets.kt:83`, `WorkoutSessionToggle.kt:203`, `WorkoutSetUpdates.kt:156` | `addExercisesToWorkout` indsætter `tempSetId < 0` i `pageCache` uden `resolvedBackoffIds` og uden om `toggleDbChannel`. Hurtig vægtindtastning eller afkrydsning udløser `addSetToExerciseAndReturnId` (FK-fejl eller duplikeret sæt 1), og `addSet` (`:83`) dropper tryk tavst. | `WorkoutSessionInPlaceSwapAndAddTest:47` bruger kun synkron `UnconfinedTestDispatcher`. | Registrér `CompletableDeferred<Long>` i `resolvedBackoffIds` for hvert `tempSet` i `addExercisesToWorkout` og send `insertExerciseBatch` gennem `toggleDbChannel`. | **Påvist** |
| `DATA-03` | **P1** | `WorkoutSessionExercises.kt:360-512`, `LoggingRepository.kt:83-90` | In-place `confirmSwapFromLibrary` sætter `targetDisplay = null`, `suggestedWeight = null` og udelader preview-backoffs. Ved `undoSwap` kaldes `swapExerciseInWorkout`, som sletter `targetWeight`/`nextSessionTarget*` i DB trods gemt `InPlaceSwapUndo`. | `WorkoutSessionInPlaceSwapAndAddTest:101` tjekker ikke DB-felter efter undo. | Gem hele den oprindelige `PlannedExercise` i `InPlaceSwapUndo`, gendan den i DB ved `undoSwap`, og kald `invalidateCache(date)` ved swap. | **Påvist** |
| `DATA-04` | **P1** | `WorkoutSessionExercises.kt:514-562`, `LoggingRepository.kt:162` | `deleteExercise` opdaterer ikke `pageCache` optimistisk, og single-slot `deletedExerciseId` + mutable `LoggingRepository.lastDeletedExercise` overskriver øvelse #1 ved hurtig sletning af 2 øvelser. | Ingen. | Fjern øvelsen optimistisk fra `pageCache` og send `DeletedExerciseSnapshot` i `exerciseDeletedEvent`-kanalen. | **Påvist** |
| `DATA-05` | **P1** | `WorkoutSessionSets.kt:243-282, 284-402` | `onDeleteSet` genberegner ikke `isPrInSession` (efterlader falsk PR-badge), og `undoSetDelete` efter kaskadeslettede auto-backoffs (`removedZombies`) giver huller i `setNumber` (`1, 3, 4`). | Ingen test sletter sæt 1 med auto-backoffs og kalder `undoSetDelete`. | Genberegn `isPrInSession` i `onDeleteSet`, og gem `removedZombies` i `SetUndoPayload` så `undoSetDelete` genskaber dem før renummerering. | **Påvist** |
| `DATA-06` | **P1** | `ExerciseSeedData.kt:32, 40, 248, 288, 394, 404, 412, 420, 543, 551, 559, 593, 762, 778` | Alle 14 seedede `EquipmentType.DUMBBELL`-øvelser har `preferredIncrementKg = 2.5f` i stedet for `2.0f` (`MIGRATION_31_32` rettede kun eksisterende DB'er, ikke nyinstallationer). | `DataSeederTest` tjekker ikke `preferredIncrementKg`. | Ret de 14 håndvægtsøvelser i `ExerciseSeedData.kt` til `2.0f` og tilføj test i `DataSeederTest`. | **Påvist** |
| `DATA-07` | **P1** | `LoggingRepository.kt:374-393` | `createSessionFromScratch` sætter `programId = 0` i stedet for det aktive program (modsat `createBlankSession:728`), så åbne pas ikke opdateres ved ugeskift. | Ingen. | Slå `programDao.getActiveProgram()?.id ?: 0L` op i `createSessionFromScratch:380`. | **Påvist** |
| `DATA-08` | **P1** | `EditExerciseViewModel.kt:240-244, 299`, `ExerciseRepository.kt:38-45`, `ExerciseLibraryViewmodel.kt:187-193` | `"Update existing"` fra "New exercise" sender `originalIsCustom = true` til `insertOrUpdateExercise`, som overskriver `isCustom = false` til `true` på seedede øvelser og svigter i `idsBeforeCreate`-auto-select. | `EditExerciseViewModelTest:200` tjekker ikke `isCustom == false`. | Bevar `isCustom = it.isCustom` i `ExerciseRepository.insertOrUpdateExercise:41` og returnér `created_exercise_id` i `SavedStateHandle`. | **Påvist** |
| `DATA-09` | **P1** | `AiExportViewModel.kt:574-583, 671-674, 691-702, 748-756, 838-860, 978` | `syncStrategyJson` ignorerer `DoubleProgression` (`as? RpeAuto ?: return json`), bruger lokal `Json` uden `encodeDefaults = true`, og `applySelectedActions` overskriver alle dublet-slots med samme `exerciseId` på dagen. | `AiExportViewModelTest:1401` tester kun `RpeAuto` uden defaults. | Injicér `@Named("ironlog_json")`, håndtér `DoubleProgression` i `syncStrategyJson`, og match åbne `PlannedExercise` via slot-forekomstindeks. | **Påvist** |
| `DATA-10` | **P1** | `LoggingRepository.kt:238-277` | `copyFullWorkout` læser kun `nextSessionTargetWeight` og ignorerer `nextSessionTargetReps` og `nextSessionTargetRpe` (modsat `createSessionFromTemplate:473`), så `DoubleProgression`-reps nulstilles til `minReps`. | Ingen test for `copyFullWorkout` med `nextSessionTargetReps`. | Brug samme triple-opslag `(nextWeight, nextReps, nextRpe)` i `copyFullWorkout` som i `createSessionFromTemplate`. | **Påvist** |
| `BUG-01` | **P1** | `AiReportEngine.kt:765-772`, `ActualRepPrCalculator.kt:12-13`, `AiExportViewModel.kt:300-307`, `AnalyticsRepository.kt:279-280` | `isWarmup` (`weight < exMax * 0.4`) beregner `exMax` over hele eksportvinduet/historikken i stedet for pr. træningspas. Et let/deload-pas (< 40 % af tidligere max) droppes som `"warm-up sets only"` i `TRAINING LOG`, men tæller med i `WEEKLY VOLUME`. | `AiReportEngineTest:266-341` låser fejlen fast (`TEST-02`). | Beregn `exMax` pr. træningspas (`PlannedExercise` / `(exerciseId, scheduledDate)`) alle 4 steder. | **Påvist** |
| `BUG-02` | **P1** | `AnalyticsRepository.kt:181-200`, `PrCalculator.kt:65`, `AnalyticsViewModel.kt:318-320`, `ExerciseDetail.kt:37-44` | `toSession1RMPoints` (Relative Strength) mangler både `isReliableSet` (1..12 reps) og `!isWarmup`; PR/KeyLift/ExerciseDetail mangler dags-baseret `!isWarmup`. | `StrengthTrendTest` tester kun 3–5 reps. | Saml `isReliableSet` + dags-baseret `!isWarmup` i én fælles filterfunktion på `OneRMCalculator`. | **Påvist** |
| `BUG-03` | **P1** | `WorkoutDao.kt:473, 525, 549`, `WorkoutPageLoader.kt:157`, `WorkoutSessionLogic.kt:124`, `WorkoutSetUpdates.kt:79`, `AnalyticsCalculator.kt:110` | Today/Log og `AnalyticsCalculator` læser lagret `set_inputs.estimated1RM` (gemt med gammel formel for `rpe = null`), mens `AnalyticsDao` genberegner e1RM i Kotlin. | Tests opretter kun nye sæt med aktuel formel. | Genberegn e1RM med `OneRMCalculator.estimate1RM` i Kotlin og/eller migrér `set_inputs.estimated1RM`. | **Påvist** |
| `BUG-04` | **P1** | `AnalyticsViewModel.kt:325-338, 473`, `RelativeStrength.kt:87-95`, `PrCalculator.kt:100-133` | 3 modstridende kropsvægt-algoritmer i `ProgressScreen`: `findWeight` (`:337`) bruger > 21 dage gamle eller fremtidige vejninger; `loadPrs` (`:473`) glemmer `weighIns`-argumentet til `PrCalculator.findPrs`; `RelativeStrengthCalculator` har 0 dages carry-forward. | Ingen test i `AnalyticsViewModelTest` dækker `findWeight` eller `loadPrs` med `weighIns`. | Slet lokal `findWeight`, send `weighIns` til `PrCalculator.findPrs`, og brug `PrCalculator.resolveBodyweightOn` som fælles SSOT. | **Påvist** |
| `BUG-05` | **P1** | `AnalyticsViewModel.kt:251-265`, `AnalyticsDao.kt:129-151`, `AnalyticsCalculator.kt:97-107` | Opvarmningssæt uden RPE tæller som Hard Sets på `ProgressScreen` (`isHardSet(null) == true`), og opvarmningssæt med lav RPE tæller som RPE-misses i `PostSessionFlashScreen`. | Ingen test med opvarmningssæt i `AnalyticsCalculatorTest` / `AnalyticsViewModelTest`. | Filtrér opvarmningssæt fra med `!HardSetConstants.isWarmup(set.weight, exMax)` begge steder. | **Påvist** |
| `BUG-06` | **P1** | `PlannedVolumeCalculator.kt:46-48, 97-112` vs. `BlockWeekSync.kt:31-39`, `ProgramBuilderModel.kt:188-204` | Scrubbing i Volume Cockpit til INT uge 3, Peak eller Deload (`backoffSets = 0`) viser `1` sæt på `BLOCK_DEFAULT`-slots, mens faktisk ugeskift konverterer til `1 + N` sæt (og er sti-afhængigt af forrige uge). | Tests scrubber kun mellem ACC uge 1 og ACC uge 3 (`TEST-05`). | Brug samme sættals-konvertering i `PlannedVolumeCalculator` som ved ugeskift, og gør den uafhængig af besøgsrækkefølge. | **Påvist** |
| `BUG-07` | **P1** | `ProgressionEngine.kt:242-285`, `WorkoutSessionFinish.kt:252-263` | `calculateDoubleProgressionTarget` øger `reps` med `+1` på ufuldstændige pas (`working.size < targetSets`) og ved under-ordineret vægt (`underPrescribed`), låser fast ved `maxReps` når `rpe == null`, mangler `RPE_TOLERANCE` og kaster ved `minReps > maxReps`. | `ProgressionEngineTest:564, 660` tester kun ved `reps = 12 == maxReps` (`TEST-03`). | Kræv `working.size >= targetSets` og `!underPrescribed` før `+1 rep`, tillad vægt-hop ved `rpe == null` eller brug default RPE, og brug `isOverTargetEffort`. | **Påvist** |
| `BUG-08` | **P1** | `ProgramBuilderViewModel.kt:210-222` | `ProgramBuilderViewModel` beregner `rotationDays = daysCount + restDays` uden `RotationCalculator.rotationLength`: ved `restDaysPerRotation = -1` (Auto) og 4 dage skaleres muskelmål med `4/7` i stedet for `1.0`. | `ProgramBuilderViewModelTest:1561` tester med `0` dage (`TEST-04`). | Brug `RotationCalculator.rotationLength` eller slet det ubrugte `ProgramBuilderUiState.muscleGroupTargets`. | **Påvist** |
| `BUG-09` | **P1** | `WorkoutExerciseSetJoin.kt:6-44`, `AnalyticsDao.kt:218-339`, `AnalyticsRepository.kt:127-142` | `WorkoutExerciseSetJoin` og `AnalyticsDao` henter ikke `pe.progression_preset`, så alle `PlannedExercise` i `AggregatedWorkout` får `progressionPreset = null`. | Ingen. | Tilføj `pe.progression_preset AS peProgressionPreset` i `AnalyticsDao` og map feltet i `AnalyticsRepository.kt:141`. | **Påvist** |
| `BUG-10` | **P1** | `ProgramRepository.kt:32-58` vs. `88-134` | Blok-/ugeskift i Program Builder eller Volume Cockpit (`saveFullProgram`) opdaterer ikke åbne `PlannedExercise`-rækker i Today (modsat `advanceProgramToWeek`). | Ingen. | Synkronisér åbne `PlannedExercise`-rækker i `saveFullProgram` når programmet er aktivt. | **Påvist** |
| `STATE-02` | **P1** | `VolumeCockpitViewModel.kt:137-139, 146-155`, `VolumeCockpitScreen.kt:241` | `"Retry"`-knappen i Volume Cockpit ved `baselinesError` kalder kun `programViewModel.retryLoad()`, og `VolumeCockpitViewModel.rawBaselines` har ingen retry-mekanisme (`baselinesError` forbliver `true` forevigt). | `VolumeCockpitViewModelTest:525` tester kun fejl, ikke retry. | Tilføj `retryBaselines()` med `retryTrigger.flatMapLatest` i `VolumeCockpitViewModel` og kald den fra `VolumeCockpitScreen.kt:241`. | **Påvist** |
| `STATE-03` | **P1** | `ProgramBuilderScreen.kt:486`, `ProgramBuilderExerciseCard.kt:99-118`, `ProgramBuilderViewModel.kt:728-737` | Auto-save udskifter nye slots' `id` fra negativt temp-ID til positivt DB-ID efter 1,5s. Da `LazyColumn` og `rememberSaveable` bruger `slot.id` som nøgle, disposes kortet og åbne bottom sheets lukker brat. | Ingen. | Tilføj en stabil `clientKey: Long` på `ExerciseSlot` (eller map DB-ID til oprindeligt temp-ID i VM) til UI-keys. | **Påvist** |
| `STATE-04` | **P1** | `ProgramBuilderViewModel.kt:136-143`, `ProgramBuilderScreen.kt:128-137` | `_pendingAddExerciseDayId` ligger ikke i `SavedStateHandle`. Ved procesdød under øvelsesvalg tabes dag-ID'et, og `"selected_exercises"` bliver liggende i `SavedStateHandle` og indsættes på den næste dag brugeren klikker `"Add Exercise"` på. | Ingen. | Gem `pending_add_exercise_day_id` i `SavedStateHandle` og ryd `"selected_exercises"` når `dayId == null`. | **Påvist** |
| `STATE-05` | **P1** | `WorkoutSessionObservers.kt:264-268, 438-448`, `WorkoutSessionViewModel.kt:576-581`, `WorkoutCalendarScreen.kt:657` | Midnats-rul (`startMidnightTicker` / `refreshToday`) opdaterer `_today`, men hverken `currentPageDate`, `rememberAnchorDate` eller `rotationWindow`-flowet opdateres. | Ingen. | Medtag `_today` i `rotationWindow`-flowet og opdatér `currentPageDate`/`anchorDate` ved datoskift. | **Påvist** |
| `STATE-06` | **P1** | `AnalyticsViewModel.kt:560-576, 597-631`, `EditExerciseViewModel.kt:82-118` | `resolveBodyweight`, `logBodyweight`, `toggleKeyLiftPinned` og `EditExerciseViewModel.loadExercise` mangler `try/catch`, så en DB/DataStore-fejl crasher appen. | Ingen test for fejl i disse 4 metoder. | Tilføj `try/catch (e: CancellationException) { throw e } catch (e: Exception)` omkring kaldene. | **Påvist** |
| `STATE-07` | **P1** | `DateStrip.kt:123-125, 219, 257-260` | `firstSeenCompleted = remember(date) { isCompleted }` låses til `false` på frame 1 før Room emitter `dayLabels`, så alle tidligere afsluttede dage i ugen afspiller fejrings-animation ved åbning/ugeskift. | Ingen. | Afspil kun fejrings-animationen ved faktisk afslutning af et pas (`isSessionFinished`), eller initialisér først når `dayLabels` er indlæst. | **Påvist** |
| `STATE-08` | **P1** | `CustomProgressionBottomSheet.kt:114-169` | `val initialStrategy = remember { strategy }` initialiseres fra den `rememberSaveable`-gemte `strategy`, så efter skærmrotation er `isDirty == false` og `"Discard changes?"`-vagten er slået fra. | Ingen. | Gem `initialStrategy` med `rememberSaveable` eller udled den direkte fra de uændrede input-parametre. | **Påvist** |
| `CACHE-02` | **P1** | `BackupRepository.kt:223-250`, `WorkoutSessionViewModel.kt:583-601`, `WorkoutSessionPages.kt:44-55` | Efter Backup Restore kører `TimerManager`, `WorkoutTimerService` og `sessionStartTime` videre i RAM, og `dayLabels` beholder slettede dages prikker pga. `putAll`. | `WorkoutCalendarRestoreTest` tester ikke timer, `sessionStartTime` eller `dayLabels` uden for `current ± 1`. | Stop `timerManager` ved restore, og ryd `dayLabels` + genlæs `sessionStartTime` i `onResume()`. | **Påvist** |
| `PERF-01` | **P1** | `ScaffoldBars.kt:127-129, 146-149, 363-379` | `rememberFrameProgress` opdaterer `mutableFloatStateOf` i `withFrameNanos`, som læses direkte i `RestTimerBar`s composition-scope og tvinger 60–120 Hz fuld recomposition i hele hvileperioden. | Ingen recomposition-test. | Returnér `State<Float>` og læs kun fremdriften inde i `Modifier.drawBehind` (draw-fasen). | **Påvist** |
| `PERF-02` | **P1** | `WorkoutSetRowComponents.kt:172-186, 434-436` | Hver `UnifiedSetRow` og hver `SwipeAdjustCell` kalder `activeInputFlow.collectAsStateWithLifecycle()`, så hvert eneste numpad-tastetryk recomponerer samtlige rækker og celler på hele træningssiden. | Ingen. | Filtrér med `map { ... }.distinctUntilChanged()` pr. række/celle eller løft `collectAsStateWithLifecycle` op i `ExerciseCard`. | **Påvist** |
| `SEC-01` | **P1** | `app/src/main/assets/fitnotes_import.sql` + 8 andre filer i `assets/` og `res/raw/` | 6,96 MB ubrugte filer — herunder 2,31 MB privat træningshistorik (`fitnotes_import.sql`, 9.948 linjer) — pakkes ind i enhver APK med 0 referencer i produktionskoden. | Ingen. | Slet de 8 ubrugte filer i `app/src/main/assets/` og `app/src/main/res/raw/timer_beep.wav`. | **Påvist** |
| `STATE-11` | **P1** | `WorkoutTimerService.kt:106-132, 210-240`, `IronLogScaffold.kt:121`, `WorkoutSessionToggle.kt:51-56` | Hurtigt tryk på `Skip` før `WorkoutTimerService.onCreate()` efterlader en permanent zombie-notifikation i forgrunden, og `stopService` under in-flight `startForegroundService` risikerer `ForegroundServiceDidNotStartInTimeException`. | Service-tests kalder aldrig `onCreate`/`onStartCommand` (`TEST-06`). | Kald altid `postForeground` først i `onStartCommand(ACTION_START)` og stop straks servicen hvis `!timerManager.timerState.value.isRunning`. | **Påvist** |
| `BUG-17` | **P1** | `WorkoutSessionViewModel.kt:266`, `IronLogScaffold.kt:122-128, 205-210, 331`, `ScaffoldBars.kt:127-129, 201` | Ved øvelsesspecifik hviletid (fx 90s vs. 180s global) bruger `RestTimerBar` stadig global `restTimerDuration` (180s), så progress-baren starter på 50 % og knappen viser `"3:00 ▾"`. Og preset-skift på fane 2–4 opdaterer hverken DataStore eller `WorkoutTimerService`. | Ingen. | Gem `totalSeconds` i `TimerState`, brug den i `RestTimerBar`, og flyt `startRestTimer` ind i `ScaffoldTimerViewModel`. | **Påvist** |
| `TEST-01` | **P1** | `WorkoutSessionPageTest.kt:2097-2112` | Testen mocker `startForegroundService` til at kaste `IllegalStateException`, men kalder kun `finishWorkout()` (som kalder `stopService`), så fejlen i `toggleSetCompleted` (`STATE-01`) skjules bag en grøn test. | Selve testen er defekt. | Tilføj en test der kalder `vm.toggleSetCompleted(0, 0, true)` når `startForegroundService` kaster `IllegalStateException`. | **Påvist** |
| `TEST-02` | **P1** | `AiReportEngineTest.kt:146-160, 266-341, 526-542` | Eksisterende tests låser `BUG-01` (40/50 kg pas droppes pga. 140 kg i tidligere pas) og `BUG-11` (`"1 set"` med 2 back-offs) fast som grønne assertions. | Selve testene pinner fejl. | Opdatér test-assertions i `AiReportEngineTest` sammen med rettelsen af `BUG-01` og `BUG-11`. | **Påvist** |
| `TEST-03` | **P1** | `ProgressionEngineTest.kt:564-579, 660-667` | Begge `DoubleProgression`-tests for `underPrescribed` og `targetSets` bruger `reps = 12 == maxReps`, hvilket skjuler at `ProgressionEngine.kt:279` lægger `+1` rep til (`BUG-07`). | Selve testene maskerer mutationen. | Tilføj assertions med `reps = 10` (midt i `8..12`-intervallet) for både `underPrescribed` og `working.size < targetSets`. | **Påvist** |
| `TEST-04` | **P1** | `ProgramBuilderViewModelTest.kt:1561-1590` | Testen for `muscleGroupTargets` kører med `0` træningsdage (`daysCount = 0`), hvilket skjuler at `daysCount = 4` med `restDaysPerRotation = -1` giver `rotationDays = 4` i stedet for `7` (`BUG-08`). | Selve testen bruger degenereret fixture. | Tilføj 4 træningsdage i testen (eller slet `ProgramBuilderUiState.muscleGroupTargets`). | **Påvist** |
| `BUG-11` | **P2** | `AiExportDataLoader.kt:322-330`, `AiReportEngine.kt:412-421` | `NEXT SESSION` i AI-rapporten udskriver `"1 set"` for hovedløft med `1 top set + N back-offs`. | `AiReportEngineTest:146, 526` (`TEST-02`). | Brug `ProgressionEngine.generatedSetCount` eller skriv `"1 top set"` i `AiReportEngine.kt:418`. | **Påvist** |
| `BUG-12` | **P2** | `WorkoutSessionObservers.kt:259, 273`, `AiExportDataLoader.kt:129, 369` | `WorkoutSessionObservers` og `AiExportDataLoader` tæller tomme træningsdage (0 slots) med i `trainingDays`, modsat `VolumeCockpitViewModel` (`withoutEmptyDays()`). | Ingen test med tomme dage i `WorkoutSessionObserversTest`. | Filtrér dage med `slots.isEmpty()` fra ved beregning af `trainingDays`. | **Påvist** |
| `BUG-13` | **P2** | `CyclePlan.kt:39-41`, `VolumeCockpitViewModel.kt:263` | `CyclePlan.currentWeekIndex` returnerer `null` hvis `weekInBlock > block.maxWeeks`, hvilket skjuler alt faktisk volumen (`actualByMuscle = null`) i Volume Cockpit. | Ingen. | Clamp `weekInBlock.coerceIn(1, block.maxWeeks)`. | **Påvist** |
| `BUG-14` | **P2** | `ExerciseRepository.kt:55-68`, `LoggingRepository.kt:164-182` | `ExerciseRepository.deleteExerciseById` tjekker kun `workoutUsageCount`, ikke `slotUsageCount`: sletning af en ubrugt custom-øvelse kaskadesletter dens `ExerciseSlot`s i brugerens program permanent, så `undoDelete` ikke kan genskabe dem. | Ingen test med `slotUsageCount > 0`. | Brug `softDeleteExercise` når `workoutUsageCount > 0 || slotUsageCount > 0`, og pak `deleteExerciseFromWorkout` i `db.withTransaction`. | **Påvist** |
| `STATE-09` | **P2** | `WorkoutSessionExercises.kt:350-385`, `WorkoutSessionState.kt:224-230` | `PendingSwap` gemmer ikke `date: LocalDate`; swipper brugeren dag mens `loadExerciseForSwap` suspenderer, swappes øvelsen på den nye dato. | Ingen. | Gem `val date: LocalDate` i `PendingSwap` og brug `swap.date` i `confirmSwapFromLibrary`. | **Påvist** |
| `STATE-10` | **P2** | `VolumeCockpitScreen.kt:120, 286-297`, `ExerciseLibraryViewmodel.kt:64-65, 274-276` | `focusedSlotId` i `VolumeCockpitScreen` nulstilles ikke ved filter-/muskelskift, og `_selectedExerciseUsageCount` i `ExerciseLibraryViewmodel` er ikke koblet til `exerciseId`. | Ingen. | Nulstil `focusedSlotId` når `selectedMuscle`/`filter` skifter, og gem `(exerciseId, count)` sammen. | **Påvist** |
| `CACHE-03` | **P2** | `WorkoutSetUpdates.kt:67-93`, `WorkoutSessionLogic.kt:120-132`, `WorkoutSessionWorkout.kt:94` | `historicalBest1RM` på andre cachede datoer i `pageCache` (op til 30 dage) opdateres ikke ved ny PR eller ved `deleteWorkout(date)`. | Ingen. | Invalider andre cachede datoer i `pageCache` ved `deleteWorkout`, `deleteExercise` og `confirmSwapFromLibrary`. | **Påvist** |
| `CACHE-04` | **P2** | `WorkoutSessionObservers.kt:245-280, 348-370` | `rotationWindow` henter `getWorkoutDaysForProgram` som engangs-suspend-kald i stedet for Flow, og `distinctUntilChanged` på `:351` ignorerer `restDaysPerRotation`. | Ingen. | Kombinér med `getDaysWithSlotsForProgram(program.id)` som Flow og medtag `restDaysPerRotation`. | **Påvist** |
| `CACHE-05` | **P2** | `AnalyticsViewModel.kt:211-214, 418-442, 460-476` | `_allExercises` og `_prHistory` indlæses kun én gang i `init {}` og opdateres ikke, når øvelser oprettes/omdøbes/slettes eller nye PRs logges mens `AnalyticsViewModel` lever på backstacken. | Ingen. | Kobl `_allExercises` og `_prHistory` på reaktive Room-Flows. | **Påvist** |
| `CACHE-06` | **P2** | `ExerciseLibraryViewmodel.kt:67-68, 170-195` | `idsBeforeCreate` er en in-memory diff-cache, der går tabt ved procesdød under `EditExerciseScreen` og fejler ved `"Update existing"`. | Ingen test for procesdød. | Send `created_exercise_id` retur via `SavedStateHandle` fra `EditExerciseScreen` og slet `idsBeforeCreate`. | **Påvist** |
| `PERF-03` | **P2** | `ExerciseCard.kt:238-252`, `IronLogScaffold.kt:193-260` | `ExerciseCard` måler højde via `Modifier.onGloballyPositioned { cardHeightPx = ... }`, hvilket udløser ekstra recomposition/layout-pass under expand/collapse og scroll. | Ingen. | Tegn venstre accent-kant direkte i `Modifier.drawWithContent` uden `cardHeightPx`-state. | **Påvist** |
| `PERF-04` | **P2** | `PlannedWorkout.kt:9-13`, `PlannedExercise.kt:16-33` | Manglende sammensatte SQLite-indekser på `planned_workouts(isCompleted, scheduledDate)` og `planned_exercises(workoutId, orderIndex)` til historik- og volumen-queries. | Ingen. | Tilføj de to sammensatte indekser i næste Room-migration. | **Påvist** |
| `PERF-05` | **P2** | `LoggingRepository.kt:101-130`, `ProgramRepository.kt:95-128` | N+1 sekventielle DB-kald i `saveWorkoutTemplate` (`getSetsForPlannedExercise` i løkke) og i `advanceProgramToWeek`. | Ingen. | Brug batch-query `getSetsForExercises` og `@Update`-lister i `db.withTransaction`. | **Påvist** |
| `PERF-06` | **P2** | `ExerciseDao.kt:17-37` | `getAllExercisesWithPerformance` kører 2 korrelerede subqueries pr. øvelse og mangler `pw.isCompleted = 1` på `lastPerformedDate`. | Ingen. | Omskriv til ét `LEFT JOIN` på aggregeret subquery over gennemførte sæt (`s.isCompleted = 1 AND pw.isCompleted = 1`). | **Påvist** |
| `PERF-07` | **P2** | `BackupRepository.kt:53-61, 81-92, 145-148, 225`, `BackupScreen.kt:108-115, 202` | `importBackup` holder 4–5 fulde kopier af DB i RAM og kalder `withZeroIdsNormalized()` to gange (`:145, :225`), `verifyWritten` læser hele eksportfilen ind i RAM, og `pickedFileName` laver synkront `ContentResolver.query` på Main-tråden. | Ingen. | Fjern dublet-kaldet på `:225`, brug stream-serialisering, og flyt `pickedFileName` til `ioDispatcher`. | **Påvist** (kode) / **[UMÅLT]** (heap) |
| `PERF-08` | **P2** | `WorkoutCalendarScreen.kt:717-755`, `ProgramBuilderScreen.kt:475-525` | `LazyColumn`-items i `WorkoutCalendarScreen` og `ProgramBuilderScreen` mangler `contentType`, så Compose ikke kan genbruge slot-kompositioner mellem headers, øvelseskort og footers. | Ingen. | Tilføj `contentType = "exercise_card"` osv. på alle `item`/`items`-blokke i de to `LazyColumn`s. | **Påvist** |
| `PERF-09` | **P2** | `IronLogScaffold.kt:176-190` | `POST_NOTIFICATIONS`-permission-dialogen affyres først *efter* første sæt er logget og `startForegroundService` allerede er kaldt, og `askedForNotificationPermission` gemmes kun i `rememberSaveable` (spørger igen efter næste app-start hvis afvist). | Ingen. | Gem `askedNotificationPermission` i `UserPreferencesRepository` og spørg før første hviletimer. | **Påvist** |
| `SEC-02` | **P2** | `AiExportViewModel.kt:237-244, 334, 354` | `writePromptToCache` skriver hele brugerens træningsrapport ukrypteret til `cacheDir/ironlog_prompt_latest.txt` ved hver åbning af AI Export-skærmen og sletter aldrig filen eller `ironlog_export_latest.csv`. | `AiExportViewModelTest:419, 1608`. | Begræns `writePromptToCache` til `if (BuildConfig.DEBUG)` og slet eksportfiler i `onCleared()`. | **Påvist** |
| `STATE-12` | **P2** | `WorkoutTimerService.kt:283-289`, `TimerManager.kt:81, 111, 129` | `WorkoutTimerService.onDestroy()` kalder ubetinget `timerManager.stopTimer()` (dræber en nyopstartet timer når den gamle 3s-notifikation lukker ned), og `remainingMs / 1000L` viser `0:00` med `isRunning = true` i det sidste sekund. | Ingen. | Fjern `timerManager.stopTimer()` fra `onDestroy()`, og brug ceiling-division `((remainingMs + 999L) / 1000L).toInt()`. | **Påvist** |
| `BUG-18` | **P2** | `app/build.gradle.kts:46-58`, `app/proguard-rules.pro`, + 14 filer med direkte `System.currentTimeMillis()` / `LocalDate.now()` | `profile`-buildtypen kopierer `release` før `isMinifyEnabled = true` sættes; `ThemeMode`/`BlockType`/`ProgressionPreset` mangler `@Serializable`/keep-regel; 14 steder i `app/src/main/` omgår `TimeSource`. | Ingen. | Flyt `release` før `profile` i `build.gradle.kts`, tilføj enum keep-regel i `proguard-rules.pro`, og brug `timeSource` alle 14 steder. | **Påvist** (statisk) / **[UMÅLT]** (R8) |
| `TEST-05` | **P2** | `PlannedVolumeCalculatorTest.kt:241-254`, `VolumeCockpitViewModelTest.kt:132-168` | Ingen test scrubber fra en backoff-uge til INT uge 3, Peak eller Deload (`backoffSets = 0`), hvilket lader `BUG-06` passere uopdaget. | Hul i eksisterende test. | Tilføj scrubbing-tests fra ACC uge 1 til INT uge 3, Peak uge 1 og Deload. | **Påvist** |
| `TEST-06` | **P2** | `WorkoutTimerServiceLifecycleTest.kt`, `WorkoutTimerServiceNotificationTest.kt` | Service-tests kalder kun `internal`-hjælpere og tester aldrig `onCreate()`, `onStartCommand()` eller `onDestroy()`. | Hul i eksisterende test. | Test `onStartCommand(ACTION_START)` efter `skipTimer()` (`STATE-11`) og `onDestroy()` under ny aktiv timer (`STATE-12`). | **Påvist** |
| `TEST-07` | **P2** | `AnalyticsViewModelTest.kt`, `AiExportViewModelTest.kt` | `AnalyticsViewModelTest` mangler tests for `setupKeyLiftPrFlow`-kropsvægt, `loadPrs` med `weighIns` og DB-fejl i `resolveBodyweight`/`logBodyweight`, mens `AiExport*Test` har 10 tests på den døde `onSharePromptClicked`. | Hul + orphan-tests. | Tilføj de manglende `AnalyticsViewModel`-tests og fjern de 10 orphan-tests når `onSharePromptClicked` slettes. | **Påvist** |
| `BUG-15` | **P3** | `AiPatchValidator.kt:71-73, 257-266` | `ADJUST_TARGET` med alle 3 målfelter `null` afvises med `"changes nothing: the values already match Today's target"`. | Ingen test med alle 3 felter `null`. | Afvis eksplicit når `targetWeightKg == null && targetReps == null && targetRpe == null`. | **Påvist** |
| `BUG-16` | **P3** | `AnalyticsCalculator.kt:123-128, 180-187` | Når bedste løft har `0.0 < delta <= 0.05` og et andet løft har `delta < 0`, vælges det negative løft som `topLiftName`. | Ingen test for `delta in 0.0..0.05`. | Adskil `prCount` (`delta > PR_EPSILON`) fra valg af `bestPositiveDelta` (`delta >= 0.0`). | **Påvist** |
| `SEC-03` | **P3** | `AiExportSections.kt:364-367`, `AndroidManifest.xml:17-19` | `CopyPromptToClipboard` sætter ikke `EXTRA_IS_SENSITIVE`, og `AndroidManifest.xml` har `android:allowBackup="true"` med sortliste. | Ingen. | Sæt `android:allowBackup="false"` i `AndroidManifest.xml`. | **Påvist** |
| `HYG-01` | **P3** | `TimerManager.kt:54-67`, `AiExportViewModel.kt:382`, `UserPreferencesRepository.kt:69, 78-89`, `AnalyticsRepository.kt:439` | 4 døde features (`appInForeground`, `onSharePromptClicked`, `lastExportDestination`/`volumeCockpitEnabled`, `getActualPR`) har 0 læsere i `app/src/main/` og holdes kun i live af egne tests. | 20+ orphan-tests. | Slet de 4 døde features og deres tilhørende orphan-tests. | **Påvist** |
| `HYG-02` | **P3** | `AxisScale.kt`, `ProgressionEngine.kt:30-34, 78-101`, `ProgramDao.kt`, `WorkoutDao.kt` + 8 UI-filer | 22 ubrugte klasser, DAO-queries og UI-funktioner med 0 kald i hele `app/src/`. | `AxisScaleTest.kt`. | Slet de 22 ubrugte symboler og `AxisScale.kt` + `AxisScaleTest.kt`. | **Påvist** |
| `HYG-03` | **P3** | `DatabaseModule.kt:68-81`, `BackupRepository.kt:42`, `AiExportViewModel.kt:978-979`, `AiExportDataLoader.kt:479`, `ProgressionStrategyParser.kt:12` | 6 separate `Json`-instanser med uens konfiguration (`encodeDefaults` mangler 2 steder). | Ingen. | Saml omkring `@Named("ironlog_json") Json`. | **Påvist** |
| `HYG-04` | **P3** | `WorkoutSessionSets.kt:247`, `WorkoutSessionExercises.kt:457, 514`, `LoggingRepository.kt:162` | 3 forskellige Undo-mekanismer i samme skærm (Channel-payload vs. lokal `var` vs. mutable singleton-felt i `LoggingRepository`). | Ingen. | Standardisér alle 3 Undo-flows til immutable payloads i `Channel`. | **Påvist** |
| `HYG-05` | **P3** | `MyMenuApp.kt:19` + 19 filer > 600 linjer (`AiExportViewModel.kt` 982L m.fl.) | `MyMenuApp.onCreate` bruger u-supervised `CoroutineScope(Dispatchers.IO)`, og `AiExportViewModel` blander 4 ansvarsområder på 982 linjer. | Ingen. | Injicér `@IoDispatcher` + `SupervisorJob()` i `MyMenuApp`, og udskil AI-patch-import/undo fra `AiExportViewModel`. | **Påvist** |
| `HYG-06` | **P3** | `docs/arkitektur/PROJEKTKORT.md:26, 29, 30` | `PROJEKTKORT.md` oplister 6 slettede `domain/`-klasser og 2 gamle filstier (`ProgressionUtils.kt`, `AiExportScreen.kt`). | Ingen. | Opdatér `docs/arkitektur/PROJEKTKORT.md:26, 29, 30`. | **Påvist** |

---

## 4. Forenklinger

Konkrete lag, klasser, repositories og caches, der kan fjernes eller slås sammen — og hvad der erstatter dem:

1. **Slå `ProgramRepository` og `TrainingProgramRepository` sammen til én `ProgramRepository`:**
   - **I dag:** `ProgramRepository.kt` (135 linjer) og `TrainingProgramRepository.kt` (92 linjer) pakker præcis samme `ProgramDao` og `WorkoutDao` ind. `WorkoutSessionViewModel`, `WorkoutSessionObservers`, `ProgramBuilderViewModel` og `AiExportViewModel` injicerer **begge** repositories samtidig for at læse/skrive de samme tabeller.
   - **Erstattes af:** Én samlet `ProgramRepository` med én synkroniseringssti for åbne `PlannedExercise`-rækker ved uge-/blokskift (eliminerer `BUG-10`).
2. **Fjern den tynde `WorkoutRepository`-wrapper (`WorkoutRepository.kt`, 62 linjer):**
   - **I dag:** `WorkoutRepository` er en 1:1 gennemstillings-wrapper til `WorkoutDao` og `ProgramDao`, mens al reel træningslogik ligger i `LoggingRepository`. `WorkoutSessionViewModel` injicerer både `LoggingRepository` og `WorkoutRepository`.
   - **Erstattes af:** Lad `LoggingRepository` eje de 4 læse-flows fra `WorkoutRepository`, og slet `WorkoutRepository.kt`.
3. **Saml de 3 kropsvægt-interpolatorer til én SSOT (`PrCalculator.resolveBodyweightOn`):**
   - **I dag:** Kropsvægt-opslag er implementeret 3 gange med modstridende regler i `PrCalculator.resolveBodyweightOn` (`PrCalculator.kt:100-133`), `RelativeStrengthCalculator.compute` (`RelativeStrength.kt:87-95`) og `AnalyticsViewModel.setupKeyLiftPrFlow` (`AnalyticsViewModel.kt:325-338`).
   - **Erstattes af:** Én fælles `BodyweightResolver.resolveOn(date, sortedWeighIns)` i `domain/`, som lukker `BUG-04` og fjerner ~45 linjer duplikeret kode.
4. **Saml e1RM- og opvarmningsfiltrering (`isWarmup` + `isReliableSet`) i én domæne-funktion:**
   - **I dag:** Opvarmnings- og rep-lofts-filtrering håndrulles 8 steder (`AiReportEngine.calculateGlobalMax`, `AiReportEngine.buildTrendFromWorkouts`, `AiExportDataLoader`, `AiExportViewModel.generateCsvToFile`, `ActualRepPrCalculator`, `AnalyticsRepository.getMuscleVolume`, `AnalyticsRepository.toSession1RMPoints`, `AnalyticsRepository.getExtended1RMTrendData`, `AnalyticsCalculator.calculateSessionSummary`), hvilket er hovedårsagen til `BUG-01`, `BUG-02` og `BUG-05`.
   - **Erstattes af:** Én funktion på `HardSetConstants` / `OneRMCalculator` der beregner `sessionMaxWeight` pr. træningspas (`PlannedExercise`) og filtrerer arbejdssæt ensartet overalt.
5. **Slet de 2 duplikerede `muscleGroupTargets`-pipelines i `WorkoutSessionObservers` og `ProgramBuilderViewModel`:**
   - **I dag:** `WorkoutSessionObservers.kt:207-229, 384-392` beregner `WorkoutSessionState.muscleGroupTargets` (som har **0 læsere** i hele kodebasen!), og `ProgramBuilderViewModel.kt:208-229` beregner `ProgramBuilderUiState.muscleGroupTargets` med en fejlbehæftet manuel formel (`BUG-08`), mens UI'et bruger `VolumeCockpitViewModel.state` og `WorkoutSessionViewModel.muscleVolumes`.
   - **Erstattes af:** Slet begge ubrugte flows og tilstandsfelter; `EffectiveWeeklyTarget` + `data/models/MuscleGroupTarget.kt:computeEffectiveTarget` er allerede SSOT.
6. **Fjern `TimerManager.appInForeground` og lifecycle-observeren i `WorkoutCalendarScreen` + flyt timer-start til `ScaffoldTimerViewModel`:**
   - **I dag:** `TimerManager.appInForeground` (`TimerManager.kt:54-67`) har 0 læsere i produktion, og `IronLogScaffold.kt:121-128` forgrener mellem `logViewModel != null` og `timerManager`.
   - **Erstattes af:** Slet `appInForeground`/`setScreenMounted`/`setActivityVisible`, og lad `ScaffoldTimerViewModel` eje `startRestTimer(seconds)` og `skipRestTimer()` på tværs af alle 4 faner (løser `BUG-17` og `STATE-11`).
7. **Slet de 9 ubrugte asset-/raw-filer (`6,96 MB`), de 4 døde features (`HYG-01`), de 22 døde funktioner/DAO-queries (`HYG-02`) og de 5 ekstra `Json`-instanser (`HYG-03`).**

---

## 5. Handlingsplan

### Fase 1 — Stop datatab, proces-crashes og privatlivslækage (`P0` + kritiske `P1` sikkerhed/state)
1. **Program Builder auto-save race (`DATA-01`):** Tilføj `ensureActive()` og revisions-tjek (`editVersion`) før `isDirty = false` i `ProgramBuilderViewModel.kt:462-465, 783-794`.
2. **Hviletimer-service crash og datatab ved sæt-afkrydsning (`STATE-01`, `STATE-11`, `STATE-12`, `BUG-17`):**
   - Pak `context.startForegroundService(intent)` ind i `runCatching` i `WorkoutSessionViewModel.kt:334`.
   - Flyt `toggleDbChannel.trySend` i `WorkoutSessionToggle.kt:172` op *før* `userPrefsRepository.getExerciseRestSeconds` og timer-starten (`:162-166`).
   - Sikr `WorkoutTimerService.onStartCommand(ACTION_START)` mod `skipTimer()`-race (`postForeground` → tjek `isRunning`), fjern `timerManager.stopTimer()` fra `onDestroy()`, brug ceiling-division i `TimerManager`, og tilføj `totalSeconds` til `TimerState` / `ScaffoldTimerViewModel`.
3. **Fjern privat træningshistorik og døde binære assets fra APK (`SEC-01`, `SEC-02`, `SEC-03`):**
   - Slet `app/src/main/assets/fitnotes_import.sql` og de 8 øvrige ubrugte filer i `assets/` og `res/raw/` (frigør 6,96 MB).
   - Begræns `writePromptToCache` til `BuildConfig.DEBUG` og sæt `android:allowBackup="false"`.

### Fase 2 — Cache-invalidering, optimistiske ID'er og livscyklus i Today & Program Builder (`P1`)
4. **Today-skærmens livscyklus, midnats-rul og backup-restore (`CACHE-01`, `CACHE-02`, `STATE-05`):**
   - Erstat lokal `var firstResume = true` i `WorkoutCalendarScreen.kt:121` med ViewModel-styret mount-tracking, ryd `dayLabels` og stop `TimerManager` ved backup-restore, og kobl `_today` på `rotationWindow` og `currentPageDate`.
5. **Optimistiske sæt-ID'er, swap og slet/undo i Today (`DATA-02`, `DATA-03`, `DATA-04`, `DATA-05`):**
   - Registrér `CompletableDeferred<Long>` i `resolvedBackoffIds` i `addExercisesToWorkout` og send `insertExerciseBatch` gennem `toggleDbChannel`.
   - Bevar hele `PlannedExercise` ved `undoSwap`, genberegn `isPrInSession` i `onDeleteSet`, og medtag `removedZombies` i `SetUndoPayload`.
6. **UI-state, procesdød og fejlhåndtering i ViewModels (`STATE-02`, `STATE-03`, `STATE-04`, `STATE-06`, `STATE-07`, `STATE-08`):**
   - Gør `"Retry"`-knappen i Volume Cockpit funktionel (`retryBaselines()`).
   - Giv `ExerciseSlot` en stabil UI-nøgle på tværs af auto-save ID-remap.
   - Flyt `_pendingAddExerciseDayId` i `SavedStateHandle`, gem `initialStrategy` med `rememberSaveable` i `CustomProgressionBottomSheet`, ret `firstSeenCompleted` i `DateStrip`, og tilføj `try/catch` i `AnalyticsViewModel` / `EditExerciseViewModel`.

### Fase 3 — Foren domæneberegninger, data-skrivninger og AI-patch-flow (`P1`)
7. **Ensret opvarmningsfilter (`BUG-01`, `BUG-05`), e1RM (`BUG-02`, `BUG-03`) og kropsvægt (`BUG-04`):**
   - Beregn `exMax` pr. træningspas i `AiReportEngine`, `ActualRepPrCalculator`, `AiExportViewModel` og `AnalyticsRepository.getMuscleVolume`.
   - Filtrér opvarmningssæt fra i `AnalyticsCalculator.calculateSessionSummary` og `getRpeSamples`.
   - Brug `OneRMCalculator.isReliableSet` + dags-baseret `!isWarmup` i `toSession1RMPoints`, og genberegn e1RM i Kotlin fremfor at læse `set_inputs.estimated1RM`.
   - Saml kropsvægt-opslag i `PrCalculator.resolveBodyweightOn` og send `weighIns` med i `AnalyticsViewModel.loadPrs()`.
8. **Progression, Volume Cockpit og Data/Repository-korrekthed (`BUG-06`, `BUG-07`, `BUG-08`, `BUG-09`, `BUG-10`, `DATA-06`, `DATA-07`, `DATA-08`, `DATA-09`, `DATA-10`):**
   - Ret `calculateDoubleProgressionTarget` (`ProgressionEngine.kt:261-284`), `PlannedVolumeCalculator` ved `backoffSets = 0`, `ExerciseSeedData.kt` (`2.0f` på `DUMBBELL`), `createSessionFromScratch` (`programId`), `insertOrUpdateExercise` (`isCustom`), `copyFullWorkout` (`nextSessionTargetReps`/`Rpe`), `AnalyticsDao` (`pe.progression_preset`), `saveFullProgram` (synkronisér åbne pas) og `AiExportViewModel.syncStrategyJson` (`DoubleProgression` + `@Named("ironlog_json")`).

### Fase 4 — Luk test-huller og ret tests der låser fejl fast (`TEST-01`..`TEST-07`)
9. Ret `WorkoutSessionPageTest.kt:2097` til faktisk at kalde `toggleSetCompleted` (`TEST-01`), opdatér `AiReportEngineTest` (`TEST-02`), tilføj midt-interval-tests (`reps = 10`) i `ProgressionEngineTest` (`TEST-03`), test `ProgramBuilderViewModel` med > 0 dage (`TEST-04`), tilføj Peak/INT3-scrubbing i `PlannedVolumeCalculatorTest` (`TEST-05`), og tilføj livscyklus-tests for `WorkoutTimerService` (`TEST-06`) og `AnalyticsViewModel` (`TEST-07`).

### Fase 5 — Ydelse, build/ProGuard og oprydning af død kode (`P2` & `P3`)
10. **Compose- og Room-ydelse (`PERF-01`..`PERF-08`):** Flyt `RestTimerBar`s fremdrift til draw-fasen (`Modifier.drawBehind`), filtrér `activeInputFlow` pr. række/celle i `WorkoutSetRowComponents`, fjern `onGloballyPositioned` i `ExerciseCard`, tilføj sammensatte indekser på `PlannedWorkout`/`PlannedExercise`, og fjern N+1-queries i `LoggingRepository`/`ProgramRepository`/`ExerciseDao`.
11. **Build, `TimeSource` og kodehygiejne (`BUG-18`, `HYG-01`..`HYG-06`):** Ret rækkefølgen af `release`/`profile` i `app/build.gradle.kts`, tilføj enum-regler i `app/proguard-rules.pro`, erstat de 14 direkte ur-kald med `TimeSource`, og slet de 4 døde features, de 22 ubrugte funktioner/DAO-queries samt de 5 dublerede `Json`-instanser.
