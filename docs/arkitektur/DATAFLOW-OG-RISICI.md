# Dataflow, Hotspots & Aktuelle Risici (IronLog)

Opdateret mod `main` efter UI/UX `v2` Bølge `0a`–`4E` & `#146` (Room v45, **3329 tests / 305 suites**, **378 PNG-goldens**). Overblik over moduler/filer: `PROJEKTKORT.md`.

---

## 1. Kritiske dataflows

### Flow A: Logning, låseskærms-fuldførelse & hviletimer
1. **UI-sti:** `UnifiedSetRow` (`WorkoutSetRowComponents.kt`) → `WorkoutSessionViewModel.toggleSetCompleted` → `WorkoutSessionToggle` → `@Singleton WorkoutSetCompletionCoordinator` (`computeToggleMutationFor`, friske `nextTempId()` preview back-offs, optimistisk `pageCache` + serialiseret DB-write i `toggleDbChannel` på `ioDispatcher`).
2. **Låseskærms-sti (`AP-35a`):** udløbet hvile-notifikation (`FinishedRestNotification` på lydløs HIGH `workout_timer_done_v2` m. `PlateCalculator` `BigTextStyle`) → `"✓ Log Set"` → `WorkoutTimerActionReceiver` (`ACTION_LOG_SET`, `goAsync()`) → `WorkoutSetCompletionCoordinator.completeNextUncompletedSetFromNotification(...)` (idempotent; emitter `cacheInvalidations: SharedFlow<LocalDate>` så aktiv `WorkoutSessionViewModel` genindlæser siden og opdaterer `NextWorkoutWidget`).
3. **Hviletimer:** `TimerManager.startTimer()` (kun når `!allSetsLogged`, #92; persisterer `TimerNextSetSnapshot` + `timer_total_seconds` i DataStore) → `WorkoutTimerService` (`specialUse` FGS m. API 36 `ProgressStyle`, 0 `setProgress`-spam og `ACTION_ADD_30S` FGS-genstart).

### Flow B: Afslutning af træningspas, progression & Post-Peak vægtdrop
1. `FinishWorkoutBar` (`IronLogScaffold.kt`, vises kun når `everySetLogged == true`, #145.2; tidlig afslutning via topbar `⋮` / `PartialDayBanner`) → `WorkoutSessionViewModel.finishWorkout` → `WorkoutSessionFinish.finishWorkout` (RD-R2, #141).
2. Non-queuing CAS (`isFinishing.compareAndSet(false, true)`) blokerer dobbelt-finish; `drainToggleDbChannel()` tømmer igangværende sæt-writes.
3. 4 uafhængige IO-læsninger kører parallelt → `ProgressionEngine.evaluateSession` + `calculateNextSessionTarget` / `calculateDoubleProgressionTarget` → `LoggingRepository.completeWorkoutAndProgressTargets` (én `db.withTransaction`).
4. Først *efter* DB-commit ryddes `userPrefsRepository.clearSessionStart()`, `pageCache` + `sessionSummary` opdateres atomart, og `NextWorkoutWidget` opdateres (kropsvægt-logning opdaterer `BodyweightTrendWidget`).
5. **Post-Peak `STRAIGHT_SETS` vægt-drop (`#145.9`):** når blok skifter ud af `PEAK` (`PEAK → DELOAD` eller direkte `PEAK → ACCUMULATION`, men aldrig `DELOAD → ACCUMULATION`), beregner `PostPeakStraightSetReset` engangs-drop (`Off / 5% / 10% / 15%`, nedrundet via `floorToIncrement`) og persisterer atomart via `ProgramRepository.advanceProgramToWeekWithReset` med fuld `WeekAdvanceUndoPayload`.

### Flow C: Program Builder, autosave & Volume Cockpit (inkl. 2-pane)
1. Inline redigering i `ProgramBuilderExerciseCard` (#145.4) → `ProgramBuilderViewModel` (`366 l.` + 6 split-filer) opdaterer draft, synker `progressionStrategyJson` (`H22`) og debouncer autosave under `saveMutex` + `NonCancellable`.
2. Ved exit (`leaveScreen` / `onDispose`) kører `flushPendingSaveSuspend()` med detached IO-fallback (`B-K5`), så redigeringer aldrig tabes på `saveMutex`.
3. `VolumeCockpitScreen` kører som fuldt overlay på telefon og som indlejret 2-pane (`embedded = true`) ved `>= 720.dp` (`AP-34`); `VolumeCockpitViewModel` binder til `VolumeCockpitEditorHost` i `DisposableEffect` (`unbind()` ved lukning) og bevarer `programId = -1L`-kladder på tværs af fold/unfold.

### Flow D: Backup, D2D & Health Connect
1. `BackupViewModel` (`isWorking`-lås på `BackHandler` og TopBar `←`) → `BackupRepository` (`ioMutex`, `wal_checkpoint`, `persistedUriPermissions`-tjek).
2. Eksport dropper orphan-rækker (#88); restore kører under `withContext(NonCancellable)`, skriver pre-restore snapshot, stopper aktiv timer, sætter `DATA_SEEDED_KEY = true`, validerer referencer (`ZeroIdNormalizer` + `requireValidIdsAndReferences`) og committer atomart med `PRAGMA defer_foreign_keys = ON` + `foreign_key_check`.
3. `data_extraction_rules.xml` blokerer alle 5 domæner i `<cloud-backup>`, mens API ≥ 31 tillader lokal kabel-D2D (`res/values-v31/bools.xml`, ekskl. `.db-shm`). `HealthConnectSyncManager` synkroniserer lokalt mod OS Health Connect uden `INTERNET`.

---

## 2. Største hotspots & vedligeholdelsesrisici

| Fil / område | Målt størrelse | Risiko & opmærksomhedspunkt |
|---|---|---|
| `ProgressScreenComponents.kt` (`1.171 l.`) & `AnalyticsViewModel.kt` (`1.123 l.`) | 3-linsers analytics + `drawWithCache`-grafer | Hold `E1rmSparkline` og `deltaSignalRole` synkrone på vist afrundet delta (#145.5); 0 rød farve. |
| `AiExportSections.kt` (`1.112 l.`) & `AiReportEngine.kt` (`874 l.`) | AI Coach UI + promptgenerator | Ændringer i `AiReportEngine` kræver end-to-end gennemlæsning af en genereret rapport. |
| `LoggingRepository.kt` (`1.085 l.`) | 12 `db.withTransaction`-blokke; `completeWorkoutAndProgressTargets` er **RD-R2-frosset** | Delt `WorkoutDao` med `WorkoutRepository` og `AiExportRepository`; husk `unmockkStatic("androidx.room.RoomDatabaseKt")` i tests. |
| `BackupScreen.kt` (`1.077 l.`) | SAF restore, delta-dialog & auto-backup UI | Bevar `isWorking`-lås på både TopBar og system-Back under aktiv restore. |
| `ExerciseGridCard.kt` (`1.068 l.`) & `WorkoutSessionViewModel.kt` (`1.050 l.` + 12 split-filer) | Kerne-logskærm | Deadlock-invarianter: aldrig DB-kald under `toggleMutex`; tests må aldrig bruge `runTest`/`advanceUntilIdle()` (brug `UnconfinedTestDispatcher` + `runCurrent()`). |
| `WorkoutDao.kt` (`857 l.`) & `AnalyticsDao.kt` (`497 l.`) | Tunge SQL-joins (`IMPORT_CUTOFF = 2026-04-23`) | Hold `si.isCompleted = 1` og `pe.isDeleted = 0` konsistente på tværs af alle queries. |
| `Migration_39_40.kt` (`39→45`) | Samlefil for 6 Room-migrationer | Ingen `fallbackToDestructiveMigration()` — fejl ved opstart blokerer live brugerdata. |

---

## 3. Kendte åbne strukturelle punkter

1. **Ubrugt `PreviousSetUi`-rørledning i `log/` (`#146`-opfølgning):** Efter fjernelsen af `"Prev: ... ↵"`-rækken i `UnifiedSetRow` (`f9348365`) bærer 8 filer i `ui/screens/training/log/` stadig `PreviousSetUi` / `previousSetsByNumber` / `copyPreviousSetToRow` rundt uden nogen UI-læser (`docs/redesign/implementation_log.md:17`).
2. **Eneste repository uden egen testklasse:** `TrainingProgramRepository` (tynd wrapper over `ProgramDao`; dækket indirekte gennem VM-tests — alle 9 øvrige repositories inkl. `AiExportRepository` har dedikeret testklasse, og 0 ViewModels injicerer DAO'er direkte).
3. **Redundant SQL-indeks (`O-M2-D`):** `index_planned_exercises_workoutId` (`PlannedExercise.kt:18`) er præfiks-dækket af `(workoutId, order)` — fjernes ved næste Room-migration (v46).
4. **DAO-projektioner på tværs af lag:** `AnalyticsCalculator.kt:3` importerer `ExerciseWithSets` fra `data.local`, og `ExerciseWithMeta` / `ProgramSummary` læses direkte i UI.
5. **Instrumenterede migrations-tests:** `app/src/androidTest/` har ingen Room `MigrationTest` (kun JVM- og SQLite-verifikation; kør aldrig `connectedAndroidTest` mod telefonen).
