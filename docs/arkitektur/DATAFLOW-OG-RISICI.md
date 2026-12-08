# Dataflow, Hotspots & Aktuelle Risici (IronLog)

Opdateret mod `main` @ `ea17c86f` (`#141`, Room v45, 2940 tests / 278 suites). Overblik over moduler/filer: `PROJEKTKORT.md`.

---

## 1. Kritiske dataflows

### Flow A: Logning & fuldførelse af et sæt
1. `UnifiedSetRow` (`WorkoutSetRowComponents.kt`) → `WorkoutSessionViewModel.toggleSetCompleted` → `WorkoutSessionToggle.toggleSetCompleted`.
2. `computeToggleMutationFor` (`WorkoutSessionLogic.kt`) beregner ny tilstand + evt. friske `nextTempId()` preview back-offs (uden at genbruge slettede negative ID'er) og opdaterer `pageCache` optimistisk.
3. DB-skrivningen sendes ind i `toggleDbChannel` (serialiseret på `ioDispatcher`), materialiserer evt. negativt `setId`, synker `resolvedBackoffIds` / `pendingBackoffDeletes`, og patcher `pageCache` + `activeInput` med det rigtige DB-ID.
4. Hviletimer starter i `TimerManager.startTimer()` (kun når `!allSetsLogged`, #92) → `WorkoutTimerService` (foreground-notifikation med `WorkoutTimerActionReceiver` `PendingIntent.getBroadcast` til `+30s`/Skip).

### Flow B: Afslutning af træningspas & progression
1. `FinishWorkoutBar` (`IronLogScaffold.kt`) → `WorkoutSessionViewModel.finishWorkout` → `WorkoutSessionFinish.finishWorkout` (RD-R2, #141).
2. Non-queuing CAS (`isFinishing.compareAndSet(false, true)`) blokerer dobbelt-finish; `drainToggleDbChannel()` venter på igangværende sæt-writes.
3. 4 uafhængige IO-læsninger kører parallelt → `ProgressionEngine.evaluateSession` + `calculateNextSessionTarget` / `calculateDoubleProgressionTarget` → `LoggingRepository.completeWorkoutAndProgressTargets` (én `db.withTransaction`).
4. Først *efter* DB-commit ryddes `userPrefsRepository.clearSessionStart()` og `state.update` opdaterer `pageCache` + `sessionSummary` atomart.

### Flow C: Program Builder, autosave & Volume Cockpit
1. Redigering i `ProgramBuilderScreen` → `ProgramBuilderViewModel` opdaterer draft + synker `progressionStrategyJson` for alle presets (`H22`) og debouncer autosave via `saveMutex` + `NonCancellable`.
2. Ved exit (`leaveScreen` / `onDispose`) kører `flushPendingSaveSuspend()` med detached IO-fallback (`B-K5`), så redigeringer ikke tabes på `saveMutex`.
3. `VolumeCockpitViewModel` binder til `VolumeCockpitEditorHost` i `DisposableEffect` (`unbind()` ved lukning), deler `week1Ledger`/`selectedLedger`/`actualByMuscle` pipelines og slår redigerede suppliers op via remap-stabil `slotUiKey` (`H23`).

### Flow D: Backup & Restore
1. `BackupViewModel` (`isWorking`-guard) → `BackupRepository` (`ioMutex` på eksport/import/pre-restore).
2. Eksport dropper orphan-rækker (#88); restore skriver først en pre-restore-snapshot, stopper aktiv timer, sætter `DATA_SEEDED_KEY = true` i DataStore, validerer referencer (`ZeroIdNormalizer` + `requireValidIdsAndReferences`), og kører atomart i `db.withTransaction` med `PRAGMA defer_foreign_keys = ON` + `foreign_key_check`.

---

## 2. Største hotspots & vedligeholdelsesrisici

| Fil / område | Størrelse / karakter | Risiko & opmærksomhedspunkt |
|---|---|---|
| `ProgramBuilderViewModel.kt` | ~1.187 l. (eneste prod-fil > 1.000 l. ud over seed) | Kandidat til opdeling før større builder-runder (`planlaegning` megafil-regel). |
| `LoggingRepository.kt` | ~942 l., 12 `db.withTransaction`-blokke | Delt `WorkoutDao` med `WorkoutRepository`; husk `unmockkStatic("androidx.room.RoomDatabaseKt")` i tests. |
| `WorkoutSessionViewModel.kt` + 12 split-filer | 814 l. hovedfil + split-filer (95–780 l.) | Deadlock-invarianter: aldrig DB-kald under `toggleMutex`; `invalidateCache` må aldrig kalde `drainToggleDbChannel()`. |
| `AiReportEngine.kt` | ~880 l. | Ændringer kræver end-to-end læsning af en genereret prompt. |
| `AnalyticsDao.kt` (`494 l.`) + `WorkoutDao.kt` (`733+ l.`) | Tunge SQL-joins med `IMPORT_CUTOFF = 2026-04-23` | Hold `si.isCompleted = 1` og `pe.isDeleted = 0` konsistente på tværs af alle queries. |
| `data/local/migrations/Migration_39_40.kt` | Samlefil for 6 migrationer (`39→45`) | Ingen `fallbackToDestructiveMigration()` — fejl ved opstart rammer live brugerdata. |

---

## 3. Kendte åbne strukturelle punkter

1. **Lagbrud i `AiExportViewModel.kt:65-66`:** Injicerer `WorkoutDao` og `ProgramDao` direkte (eneste VM med direkte DAO-injektion; øvrige 10 går gennem repositories).
2. **Eneste repository uden egen testklasse:** `TrainingProgramRepository` (tynd wrapper over `ProgramDao`; dækket indirekte gennem VM-tests).
3. **Redundant SQL-indeks (`O-M2-D`):** `index_planned_exercises_workoutId` (`PlannedExercise.kt:18`) er præfiks-dækket af `(workoutId, order)` — fjernes ved næste Room-migration (v46).
4. **Domain-afhængighed til data-model:** `AnalyticsCalculator.kt:3` importerer `ExerciseWithSets` fra `data.local`.
5. **Instrumenterede migrations-tests:** `app/src/androidTest/` har ingen Room `MigrationTest` (kun JVM- og SQLite-verifikation; kør aldrig `connectedAndroidTest` mod telefonen).
