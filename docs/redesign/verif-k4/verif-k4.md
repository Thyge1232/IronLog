# Verifikationsregister — `review-kode-4.md` + `implementation_log.md` (`ad371b6d`, 2026-11-01)

Verificeret mod `ad371b6d` (`redesign`) af 4 uafhængige verifikatorer (`V1`–`V4`) + Orkestrator-stikprøver.

| ID | Dom | Fil:linje / Måling | Handling | Spor |
|---|---|---|---|---|
| `DATA-01` | sandt nu | `ProgramBuilderViewModel.kt:452-465, 710-726, 783-794` | `ensureActive()` + `editVersion`-tjek før `isDirty = false` | `k4-builder` |
| `STATE-01` | sandt nu | `WorkoutSessionToggle.kt:165, 172`, `WorkoutSessionViewModel.kt:334` | `runCatching` om `startForegroundService`, send til `toggleDbChannel` før timerstart | `k4-log-vm` |
| `CACHE-01` | sandt nu | `WorkoutCalendarScreen.kt:121-125`, `WorkoutSessionPages.kt:79-80` | `rememberSaveable` / VM-styret `firstResume`, kald `onResume()` ved re-entry | `k4-log-ui` |
| `DATA-02` | sandt nu | `WorkoutSessionExercises.kt:120-230`, `WorkoutSetUpdates.kt:156`, `WorkoutSessionToggle.kt:203` | `CompletableDeferred<Long>` i `resolvedBackoffIds` for `tempSets` + `toggleDbChannel` | `k4-log-vm` |
| `DATA-03` | sandt nu | `WorkoutSessionExercises.kt:360-512`, `LoggingRepository.kt:83-90` | Gem hel `PlannedExercise` i `InPlaceSwapUndo`, gendan i DB ved `undoSwap`, invalider cache | `k4-log-vm` |
| `DATA-04` | delvist sandt | `WorkoutSessionExercises.kt:514-562` | Optimistisk fjernelse fra `pageCache` + kanaldrevet `DeletedExerciseSnapshot` (`lastDeletedExercise` på repo findes ikke) | `k4-log-vm` |
| `DATA-05` | sandt nu | `WorkoutSessionSets.kt:243-402` | Genberegn `isPrInSession` i `onDeleteSet`, gem/gendan `removedZombies` i `SetUndoPayload` | `k4-log-vm` |
| `DATA-06` | [LUKKET 2026-11-01 — `cef214ed`; 14 DUMBBELL = 2.0f + DataSeederTest] | `ExerciseSeedData.kt:32, 40, 248, 288, 394, 404, 412, 420, 543, 551, 559, 593, 762, 778` | Ret 14 `DUMBBELL`-øvelser til `preferredIncrementKg = 2.0f` + test i `DataSeederTest` | `k4-library-seed` |
| `DATA-07` | sandt nu | `LoggingRepository.kt:383` vs. `728` | Slå `programDao.getActiveProgram()?.id ?: 0L` op i `createSessionFromScratch` | `k4-log-vm` |
| `DATA-08` | [LUKKET 2026-11-01 — `cef214ed`; isCustom bevaret i repo + VM] | `EditExerciseViewModel.kt:240-244, 299`, `ExerciseRepository.kt:41` | Bevar `isCustom = it.isCustom` i `insertOrUpdateExercise` + `created_exercise_id` i `SavedStateHandle` | `k4-library-seed` |
| `DATA-09` | sandt nu | `AiExportViewModel.kt:852, 978`, `AiExportDataLoader.kt:305, 479` | Håndtér `DoubleProgression` i `syncStrategyJson`, injicér `@Named("ironlog_json")`, match via slot-forekomstindeks | `k4-ai-backup` |
| `DATA-10` | falsk præmis | `LoggingRepository.kt:226-228, 238-239` | Udgår (`copyFullWorkout` læser allerede `nextSessionTargetReps` og `nextSessionTargetRpe`) | — |
| `BUG-01` | sandt nu | `AiReportEngine.kt:765-772`, `ActualRepPrCalculator.kt:12`, `AiExportViewModel.kt:300`, `AnalyticsRepository.kt:279` | Beregn `exMax` pr. træningspas (`(exerciseId, scheduledDate)` / `PlannedExercise`) alle 4 steder (#119) | `k4-domain-analytics` |
| `BUG-02` | delvist sandt | `AnalyticsRepository.kt:181-200`, `PrCalculator.kt:65`, `AnalyticsViewModel.kt:318`, `ExerciseDetail.kt:37` | Tilføj dags-baseret `!isWarmup` på e1RM/PR; behold kurve uden rep-loft iht. #R2 (#119) | `k4-domain-analytics` |
| `BUG-03` | sandt nu | `WorkoutDao.kt:473, 525, 549`, `WorkoutPageLoader.kt:157`, `WorkoutSessionLogic.kt:124`, `WorkoutSetUpdates.kt:79`, `AnalyticsCalculator.kt:110` | Genberegn e1RM i Kotlin med `OneRMCalculator.estimate1RM` og synk DB-kolonne (#119) | `k4-domain-analytics` + `k4-log-vm` |
| `BUG-04` | sandt nu | `AnalyticsViewModel.kt:325-338, 473`, `RelativeStrength.kt:87-95`, `PrCalculator.kt:100-133` | Slet lokal `findWeight`, send `weighIns` til `loadPrs`, brug `PrCalculator.resolveBodyweightOn` som SSOT (#119) | `k4-domain-analytics` |
| `BUG-05` | sandt nu | `AnalyticsDao.kt:129-151`, `AnalyticsViewModel.kt:251-265`, `AnalyticsCalculator.kt:97-107` | Filtrér opvarmningssæt fra med `!HardSetConstants.isWarmup` begge steder (#119) | `k4-domain-analytics` |
| `BUG-06` | sandt nu | `PlannedVolumeCalculator.kt:46-48, 108-112`, `BlockWeekSync.kt:31-39` | Ensret sættals-regel ved `backoffSets == 0` og gør uafhængig af besøgssti (#118) | `k4-builder` |
| `BUG-07` | sandt nu | `ProgressionEngine.kt:242-285`, `WorkoutSessionFinish.kt:252-263` | Kræv `working.size >= targetSets` og `!underPrescribed` før `+1 rep`, tillad vægthop ved `rpe == null`, `isOverTargetEffort`, clamp range (#118) | `k4-domain-analytics` |
| `BUG-08` | sandt nu | `ProgramBuilderViewModel.kt:210-222` | Brug `RotationCalculator.rotationLength` i `ProgramBuilderViewModel` | `k4-builder` |
| `BUG-09` | sandt nu | `WorkoutExerciseSetJoin.kt:6-44`, `AnalyticsDao.kt:218-339`, `AnalyticsRepository.kt:141` | Tilføj `pe.progression_preset AS peProgressionPreset` i DAO og map i `AnalyticsRepository` | `k4-domain-analytics` |
| `BUG-10` | sandt nu | `ProgramRepository.kt:32-58` vs. `88-134` | Synkronisér åbne `PlannedExercise`-rækker i `saveFullProgram` når programmet er aktivt | `k4-repo-dao` |
| `BUG-11` | sandt nu | `AiExportDataLoader.kt:327`, `AiReportEngine.kt:418` | Brug `ProgressionEngine.generatedSetCount(effectiveStrategy, slot.targetSets)` i `buildNextSession` | `k4-ai-backup` |
| `BUG-12` | sandt nu | `WorkoutSessionObservers.kt:259, 273`, `AiExportDataLoader.kt:411` | Filtrér dage med `slots.isEmpty()` fra ved beregning af `trainingDays` | `k4-log-ui` + `k4-ai-backup` |
| `BUG-13` | sandt nu | `CyclePlan.kt:39-41`, `VolumeCockpitViewModel.kt:263`, `WorkoutSessionObservers.kt:359` | Clamp `weekInBlock.coerceIn(1, block.maxWeeks)` i `CyclePlan.currentWeekIndex` | `k4-builder` |
| `BUG-14` | falsk præmis | `ExerciseRepository.kt:53-60` | Udgår (`deleteExerciseById` findes ikke; `softDeleteExercise` kaskadesletter ikke slots) | — |
| `BUG-15` | sandt nu | `AiPatchValidator.kt:71-73, 257-266` | Afvis eksplicit når `targetWeightKg == null && targetReps == null && targetRpe == null` | `k4-ai-backup` |
| `BUG-16` | sandt nu | `AnalyticsCalculator.kt:123-128, 180-187` | Spor `bestNonNegativeDelta` (`delta >= 0.0`) separat fra `prCount` (`delta > PR_EPSILON`) | `k4-domain-analytics` |
| `BUG-17` | sandt nu | `WorkoutSessionViewModel.kt:266`, `IronLogScaffold.kt:122-128, 331`, `ScaffoldBars.kt:127-129`, `TimerManager.kt:17` | Tilføj `totalSeconds` i `TimerState`, brug i `RestTimerBar`, saml preset-start i `ScaffoldTimerViewModel` | `k4-timer-scaffold` |
| `BUG-18` | sandt nu | `app/build.gradle.kts:46-58`, `app/proguard-rules.pro`, + 14 steder med rå ur-kald | Flyt `release` før `profile`, tilføj enum keep-regel, brug `TimeSource` alle 14 steder | `k4-build-assets` + spor |
| `STATE-02` | sandt nu | `VolumeCockpitViewModel.kt:137-155`, `VolumeCockpitScreen.kt:241` | Tilføj `retryBaselines()` med `retryTrigger.flatMapLatest` og kald fra `VolumeCockpitScreen` | `k4-builder` |
| `STATE-03` | sandt nu | `ProgramBuilderScreen.kt:486`, `ProgramBuilderExerciseCard.kt:99-118`, `ProgramBuilderModel.kt:147` | Tilføj stabil `uiKey: Long = id` på `ExerciseSlotDraft` til `LazyColumn` og `ReorderableItem` | `k4-builder` |
| `STATE-04` | sandt nu | `ProgramBuilderViewModel.kt:136-143`, `ProgramBuilderScreen.kt:128-137` | Gem `pending_add_exercise_day_id` i `SavedStateHandle` og ryd `"selected_exercises"` når `dayId == null` | `k4-builder` |
| `STATE-05` | sandt nu | `WorkoutSessionObservers.kt:247-280, 446`, `WorkoutCalendarScreen.kt:658` | Medtag `_reactiveToday` i `rotationWindow` og opdatér `currentPageDate`/`anchorDate` ved datoskift | `k4-log-ui` |
| `STATE-06` | sandt nu | `AnalyticsViewModel.kt:560-576, 597-631`, `EditExerciseViewModel.kt:82-118` | Tilføj `try/catch (e: CancellationException) { throw e } catch (e: Exception)` | `k4-domain-analytics` + `k4-library-seed` |
| `STATE-07` | sandt nu | `DateStrip.kt:123-125, 219, 257-260` | Initialisér `previouslyCompleted` fra om `dayLabels` var indlæst, så historiske dage ikke fejrings-animerer ved åbning | `k4-log-ui` |
| `STATE-08` | sandt nu | `CustomProgressionBottomSheet.kt:114-169` | Gem `initialStrategy` med `rememberSaveable` (JSON-streng) så dirty-guard overlever rotation | `k4-builder` |
| `STATE-09` | falsk præmis | `WorkoutSessionExercises.kt:360`, `WorkoutCalendarScreen.kt:315-326` | Udgår (`PendingSwap` og `loadExerciseForSwap` findes ikke) | — |
| `STATE-10` | falsk præmis | `VolumeCockpitScreen.kt:120`, `ExerciseLibraryViewmodel.kt:261` | Udgår (`focusedSlotId` findes ikke; `DeleteConfirmRequest` kobler allerede `id`, `name`, `count`) | — |
| `STATE-11` | sandt nu | `WorkoutTimerService.kt:106-132, 212-224`, `IronLogScaffold.kt:121`, `WorkoutSessionToggle.kt:54` | Kald altid `postForeground` først i `onStartCommand(ACTION_START)` og stop straks hvis `!isRunning` | `k4-timer-scaffold` |
| `STATE-12` | sandt nu | `WorkoutTimerService.kt:283-289`, `TimerManager.kt:81, 111, 129` | Fjern `stopTimer()` fra `onDestroy()` og brug ceiling-division `((remainingMs + 999L) / 1000L).toInt()` | `k4-timer-scaffold` |
| `CACHE-02` | sandt nu | `BackupRepository.kt:223-250`, `WorkoutSessionViewModel.kt:583-601`, `WorkoutSessionPages.kt:44-55` | Stop `timerManager` ved restore; ryd `dayLabels` og genlæs `sessionStartTime` i `onResume()` | `k4-ai-backup` + `k4-log-vm` |
| `CACHE-03` | sandt nu | `WorkoutSessionWorkout.kt:207`, `WorkoutSetUpdates.kt:67-93`, `WorkoutSessionLogic.kt:120-132` | Invalider øvrige cachede datoer i `pageCache` ved ny PR, `deleteWorkout`, `deleteExercise` og swap | `k4-log-vm` |
| `CACHE-04` | falsk præmis | `WorkoutSessionObservers.kt:259, 351` | Udgår (`getWorkoutDaysForProgram` er allerede en `Flow` og ikke filtreret af `:351`) | — |
| `CACHE-05` | sandt nu | `AnalyticsViewModel.kt:200-202, 418-442, 460-476` | Kobl `_allExercises` og `_prHistory` på reaktive Room-Flows (`exerciseRepository.allExercises` / `completedWorkoutDates`) | `k4-domain-analytics` |
| `CACHE-06` | sandt nu | `ExerciseLibraryViewmodel.kt:67-68, 170-195` | Send `created_exercise_id` retur via `SavedStateHandle` og slet `idsBeforeCreate` | `k4-library-seed` |
| `PERF-01` | sandt nu | `ScaffoldBars.kt:127-129, 146-149, 201, 363-379` | Returnér `State<Float>` fra `rememberFrameProgress` og læs kun i draw-fasen (`Modifier.drawBehind`) | `k4-timer-scaffold` |
| `PERF-02` | sandt nu | `WorkoutSetRowComponents.kt:172-186, 434-436` | Filtrér `activeInputFlow` pr. række/celle med `map { ... }.distinctUntilChanged()` | `k4-log-ui` |
| `PERF-03` | falsk præmis | `ExerciseGridCard.kt:246-265` | Udgår (`ExerciseCard.kt`, `cardHeightPx` og `onGloballyPositioned` findes ikke) | — |
| `PERF-04` | delvist sandt | `PlannedExercise.kt:17-20`, `AppDatabase.kt` | Tilføj sammensat `Index(value = ["workoutId", "order"])` på `PlannedExercise` (`MIGRATION_44_45`; `PlannedWorkout` har allerede `idx_pw_date_completed`) | `k4-schema-docs` |
| `PERF-05` | delvist sandt | `ProgramRepository.kt:103-132` | Batch-opdatering i `db.withTransaction` i `advanceProgramToWeek` (`saveWorkoutTemplate` findes ikke) | `k4-repo-dao` |
| `PERF-06` | rettet i kode | `ExerciseDao.kt:20-31` (`7c46be6d`) | Udgår (allerede omskrevet til ét `LEFT JOIN` med `si.isCompleted = 1`) | — |
| `PERF-07` | sandt nu | `BackupRepository.kt:145, 225`, `BackupScreen.kt:108-115, 202` | Fjern dublet `withZeroIdsNormalized()` på `:225`, og flyt `pickedFileName` til `ioDispatcher` i `BackupViewModel` | `k4-ai-backup` |
| `PERF-08` | sandt nu | `WorkoutSessionScreen.kt:236-280`, `ProgramBuilderScreen.kt:424-486` | Tilføj `contentType` på `item`/`items` i begge `LazyColumn`s | `k4-log-ui` + `k4-builder` |
| `PERF-09` | sandt nu | `IronLogScaffold.kt:176-190`, `UserPreferencesRepository.kt` | Persistér `askedNotificationPermission` i `UserPreferencesRepository` | `k4-timer-scaffold` |
| `SEC-01` | [LUKKET 2026-11-01 — `ee35db50`; 9 filer / 6,96 MB slettet] | `app/src/main/assets/*` (8 filer), `app/src/main/res/raw/timer_beep.wav` | Slet de 9 ubrugte filer (6,96 MB inkl. `fitnotes_import.sql`) | `k4-build-assets` |
| `SEC-02` | sandt nu | `AiExportViewModel.kt:237-244, 334, 354` | Begræns `writePromptToCache` til `BuildConfig.DEBUG` og ryd op i `onCleared()` | `k4-ai-backup` |
| `SEC-03` | sandt nu | `AiExportSections.kt:364-367`, `AndroidManifest.xml:17` | Sæt `android:allowBackup="false"` og markér `ClipDescription.EXTRA_IS_SENSITIVE` | `k4-ai-backup` + `k4-build-assets` |
| `HYG-01` | sandt nu | `TimerManager.kt:54-67`, `AiExportViewModel.kt:382`, `UserPreferencesRepository.kt:69, 78-89`, `AnalyticsRepository.kt:439` | Slet de 4 døde features og deres orphan-tests (#119) | `k4-timer-scaffold` + `k4-ai-backup` + `k4-domain-analytics` |
| `HYG-02` | sandt nu | `AxisScale.kt`, `ProgressionEngine.kt:30-34`, `ProgramDao.kt`, `WorkoutDao.kt` + UI-hjælpere | Slet de 22 ubrugte symboler og `AxisScale.kt` + `AxisScaleTest.kt` (#118/#119) | respektive spor |
| `HYG-03` | sandt nu | `BackupRepository.kt:42`, `AiExportViewModel.kt:978-979`, `AiExportDataLoader.kt:479` | Saml omkring `@Named("ironlog_json") Json` / `ProgressionStrategyParser.defaultJson` | `k4-ai-backup` |
| `HYG-04` | delvist sandt | `WorkoutSessionSets.kt:247`, `WorkoutSessionExercises.kt:457, 514` | Standardisér de 3 Undo-flows i `WorkoutSession*` til immutable Channel-payloads | `k4-log-vm` |
| `HYG-05` | sandt nu | `MyMenuApp.kt:19`, `ProgressScreen.kt` (1234L), `PostSessionFlashScreen.kt` (1083L), `AiExportViewModel.kt` (981L) | `SupervisorJob()` + `@IoDispatcher` i `MyMenuApp`, split `ProgressScreen.kt`, `PostSessionFlashScreen.kt` og `AiExportViewModel.kt` (< 800L hver) | `k4-build-assets` + `k4-log-ui` + `k4-ai-backup` |
| `HYG-06` | sandt nu | `docs/arkitektur/PROJEKTKORT.md:26, 29, 30` | Opdatér filstier og fjern 6 slettede klasser i `PROJEKTKORT.md` | `k4-schema-docs` |
| `TEST-01` | sandt nu | `WorkoutSessionPageTest.kt:2097-2112` | Tilføj test der kalder `vm.toggleSetCompleted` når `startForegroundService` kaster `IllegalStateException` | `k4-log-vm` |
| `TEST-02` | sandt nu | `AiReportEngineTest.kt:146-160, 266-341, 526-542` | Opdatér test-assertions i `AiReportEngineTest` sammen med `BUG-01` og `BUG-11` | `k4-domain-analytics` |
| `TEST-03` | sandt nu | `ProgressionEngineTest.kt:564-579, 660-667` | Tilføj test-cases med `reps = 10` (midt i `8..12`) for `underPrescribed` og `working.size < targetSets` | `k4-domain-analytics` |
| `TEST-04` | sandt nu | `ProgramBuilderViewModelTest.kt:1561-1590` | Test `muscleGroupTargets` med 4 træningsdage og `restDaysPerRotation = -1` | `k4-builder` |
| `TEST-05` | sandt nu | `PlannedVolumeCalculatorTest.kt:241-254`, `VolumeCockpitViewModelTest.kt:132-168` | Tilføj scrubbing-tests fra ACC uge 1 til INT uge 3, Peak uge 1 og Deload | `k4-builder` |
| `TEST-06` | sandt nu | `WorkoutTimerServiceLifecycleTest.kt`, `WorkoutTimerServiceNotificationTest.kt` | Tilføj tests for `onStartCommand(ACTION_START)` efter `skipTimer()` (`STATE-11`), `onDestroy()` (`STATE-12`), collector uden beep (`IMPL-04`) og `Go:`-intent-extras (`IMPL-10`) | `k4-timer-scaffold` |
| `TEST-07` | sandt nu | `AnalyticsViewModelTest.kt`, `AiExportViewModelTest.kt` | Tilføj kropsvægt-/fejltests i `AnalyticsViewModelTest` og slet 10 orphan-tests for `onSharePromptClicked` | `k4-domain-analytics` + `k4-ai-backup` |
| `IMPL-01` | sandt nu | `WorkoutCalendarScreen.kt:118-125` (`implementation_log.md:14`) | Maskine-startvægt efter "Update existing": løses af `CACHE-01` (`firstResume` i `rememberSaveable` → `onResume()` → `clearTemplates()`) | `k4-log-ui` |
| `IMPL-02` | sandt nu | `VolumeCockpitScreen.kt:277, 398` (`implementation_log.md:16`) | Gør `blockSyncSummary` og `hiddenMuscles` reaktive ved at udlede dem fra observeret state | `k4-builder` |
| `IMPL-03` | sandt nu | `LoggingRepository.kt:199-201, 434-435` (`implementation_log.md:18`) | Kræv `existing.dayType == "REST"` i `weighInOnly`, så en åben session med soft-slettede øvelser ikke behandles som vejningsdag | `k4-log-vm` |
| `IMPL-04` | sandt nu | `WorkoutTimerService.kt:105-110` (`implementation_log.md:19`) | Tilføj JUnit-test for collector-stien uden beep (2,5 s audio-ducking) | `k4-timer-scaffold` |
| `IMPL-05` | sandt nu | `VolumeCockpitScreen.kt:256-265` (`implementation_log.md:20`) | Guard supplier-sheet mod `state?.week == null` ved kun at åbne når `state?.week != null` | `k4-builder` |
| `IMPL-06` | sandt nu | `ProgramBuilderScreen.kt:125, 165`, `ProgramBuilderViewModel.kt:783` (`implementation_log.md:21`) | Undgå dobbelt DB-flush ved tilbage-navigation (`leaveScreen` + `onDispose`) via synkron `isDirty = false` / `savingVersion`-guard i `flushPendingSave` | `k4-builder` |
| `IMPL-07` | [LUKKET 2026-11-01 — `cef214ed`; dækket af DATA-08] | `EditExerciseViewModel.kt:288` (`implementation_log.md:22`) | Identisk med `DATA-08`: bevar `isCustom` på eksisterende øvelser ved `"Update existing"` | `k4-library-seed` |
| `IMPL-08` | sandt nu | `AiExportViewModel.kt:572-583` (`implementation_log.md:23`) | Batch eller deduplikér `latestPlannedByDay` i AI-patch-valideringen | `k4-ai-backup` |
| `IMPL-09` | sandt nu | `BackupRepository.kt:195-197` (`implementation_log.md:24`) | Skriv til ny unik temp-fil og brug `copyTo(target, overwrite = true)` som fallback før `target` mistes | `k4-ai-backup` |
| `IMPL-10` | sandt nu | `WorkoutSessionViewModel.kt:313-333` (`implementation_log.md:8`, #92d) | Verificér `Go:`-linjens intent-extras i JUnit med `mockkConstructor(Intent::class)` | `k4-log-vm` |
