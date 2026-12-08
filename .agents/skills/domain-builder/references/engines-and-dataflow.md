# Nøglemotorer og Dataflow i IronLog

Teknisk opslagsværk for `domain/`, `data/` og `services/` (opdateret mod `main` @ `ea17c86f`, `#141`).

## 1. `ProgressionEngine` (`domain/ProgressionEngine.kt`) — `[RD-R2]`
- **`evaluateSession` / `evaluateSessionWithReason(strategy, sets, prescribedWeight, targetSets = 0)`:** Symmetrisk `all`-semantik (`#58`): *alle* styrende sæt (`governingSets`) skal klare reps + RPE + `!underPrescribed` (plus `enoughSets`) for `PROGRESS`, og *alle* skal misse reps og overstige target-RPE for `REGRESS`; ellers `HOLD` (med `HoldReason`). `prescribedTopRpe` gulver top-RPE ved `RPE_THRESHOLD = 7.0f` når strategien har back-offs (`#127`).
- **`calculateNextSessionTarget` / `calculateTargetWeight`:** `PROGRESS` øger fra løftet vægt; `HOLD`/`REGRESS` forankres i `anchor = prescribedWeight ?: base` (vægtdrop ved `failureStreak >= 1`). På kropsvægtsøvelse (`anchor <= 0.0`) returneres `0.0` ved `HOLD`/`REGRESS` (`#141`).
- **`calculateDoubleProgressionTarget` (`#118`, `#141`):** Kræver `working.size >= targetSets` og `!underPrescribed` før `+1 rep`; progressionsgrene forankres på faktisk løftet `base`, mens overshoot/`HOLD`/underPrescribed beholder `anchor`.
- **`calculatePreviewBackoffs` & `floorToIncrement`:** Afrunder ned via `floor((value + 1e-9) / inc) * inc`; back-off RPE via `backoffRpe(prescribedTopRpe(strategy, topRpe))` med gulv `7.0f`.
- **`ProgressionStrategyParser.parseOrNull` (`#104`):** Eneste SSOT til JSON-dekodning (dekoder direkte via `decodeFromJsonElement`, returnerer `null` ved ukendt/ugyldig JSON).

## 2. 1RM, PR, Relativ Styrke & Plader
- **`OneRMCalculator` (`#120`):** Brzycki med RPE (`effectiveReps = reps + (10 - rpe)`); dæmper `effectiveReps > 10.0` med faktor `0.5` op til loft `15.0`; `E1RM_RELIABLE_REP_CEILING = 12`; `.isFinite()`-guards.
- **`ActualRepPrCalculator` (`#137`):** Beregner periodens bedste løft (1–12 reps, dags-warmup-filtreret via `HardSetConstants.isWarmup`) og `isRepPr` (kræver forudgående historik + intet tidligere sæt med `>= reps` og `>= weight`).
- **`PrCalculator` (`#112/#119/#139`):** `findPrs`, `periodBests` (viser periodens bedste e1RM pr. øvelse, men PR-mærket følger `isRepRecord`) og `resolveBodyweightOn` (SSOT: `binarySearchBy` O(log W), 7d carry-forward / 21d interpolation).
- **`RelativeStrength` (`#119`, `#141`):** 7d carry-forward bevares i både `latestRatio`/`ratioRange` og sidste runs `ratioSegments` (uden at forlænge `bodyweightSegments`); årsvisning normaliserer `withDayOfMonth(1)`.
- **`PlateCalculator` (`#107d`, `#141`):** Skiver `listOf(20.0, 15.0, 10.0, 5.0, 2.5, 1.25)` (ingen 25 eller 0.5 kg), valgfri `baseWeightKg` (`startingWeightKg` på `MACHINE`), `.isFinite()` og `MAX_TOTAL_KG = 2000.0`.
- **Formatering (`Formatters.kt`):** `formatWeight` (`%,.3f` trimmet, kun DB-`Double`), `formatWeightInput` (redigerbare felter), `formatComputedKg` (beregnede kg), `formatRpe`, `fmtInc` — altid `Locale.US`.

## 3. Volume Cockpit (`domain/volume/`)
- **`PlannedVolumeCalculator` (`#25/#77/#130`):** Tæller **kun primær muskel**; `Gate2Port.countedSets` tæller hårde sæt (`RPE >= 7.0f`, `followsWeekConfig`-konvertering, `declaredSets == 1` uden back-offs = 1 sæt).
- **`EffectiveWeeklyTarget` & `VolumeChain`:** Mål-kæde `baseline × blockFactor × rotationFactor` clampet til `2..36` sæt/uge.
- **`VolumeTolerance`:** `statusFor` giver `UNDER` / `IN_BAND` / `OVER` ud fra båndet `(target * 4) / 5 .. ((target * 6) + 4) / 5`.
- **`VolumeLedger`:** Bærer `slotUiKey: Long = slotId` gennem `SlotInput → Supplier` så `SupplierSetEditorSheet` overlever autosave-ID-remap (`#141`).
- **`RotationCalculator`:** Sorterer på `(date, orderIndex)`, deduplikérer samme-dags-grænser og filtrerer fremtidsdaterede sessioner (`#141`).

## 4. AI Report Engine & Coaching Patches (`domain/ai/`)
- **Pipeline:** `AiExportDataLoader` (offloadet til `defaultDispatcher`/`ioDispatcher`) → `AiReportEngine.generatePrompt(...)` → Clipboard/Intent (0 API-kald) → bruger indsætter svar → `AiPatchParser.parse(raw)` (matcher `json:ironlog-patch`/`ironlog-patch`/`json`, depth-baseret top-level JSON-udtræk) → `AiPatchValidator.validate(...)` (`Regex("[^\\p{L}\\p{Nd}]")` bevarer `æ/ø/å`) → `ValidatedAiPatch` (`data class` med `List<ValidatedAiAction>`, som er `sealed interface`) → `AiExportPatchHandler` (rammer præcis `occurrenceIndex` pr. åbent pas).
- **Krav:** Al formatering bruger `Locale.US`; `isRpeLoggedForExerciseOnDate` filtrerer warm-ups fra (`isLoggedSet`); `DATA QUALITY` filtrerer på `dateRange` + `hasCompletedWork`.

## 5. `BackupRepository` (`data/repository/BackupRepository.kt`)
- **Concurrency & grænser:** `ioMutex = Mutex()` på eksport/import/pre-restore; `MAX_BACKUP_BYTES = 25 MB`; `BackupTooNewException`; mode `"wt"` (write-truncate).
- **Eksport:** Dropper orphan-rækker (#88); `BackupViewModel.onBackupUri` kalder `setLastBackupAt()` efter bekræftet succes.
- **Import:** Skriver pre-restore snapshot (`writePreRestoreCopy()` / `listPreRestoreCopies()` / `importPreRestoreCopy()`), stopper aktiv timer (`timerManager?.stopTimer()`), sætter `DATA_SEEDED_KEY = true` i `UserPreferencesRepository.importSnapshot`, kører `ZeroIdNormalizer` (freder frie pas med `dayId == 0L && dayType == null`) + `requireValidIdsAndReferences()`, og persisterer atomart i `db.withTransaction` med `PRAGMA defer_foreign_keys = ON` + `foreign_key_check`.

## 6. Logging Concurrency & Hviletimer (`WorkoutSessionToggle.kt`, `TimerManager.kt`, `WorkoutTimerService.kt`)
- **Sæt-toggle (`WorkoutSessionToggle.kt`):** Serialiseret i `toggleMutex` (aldrig DB-kald under lås!) → `computeToggleMutationFor` (friske `nextTempId()` til nye back-offs) → `activeFocusTarget` + optimistisk `pageCache` → `toggleDbChannel` på `ioDispatcher` (`updateSetAtomically` + `updateSetCompleted`, `resolvedBackoffIds` / `pendingBackoffDeletes` keyed på `BackoffKey(date, setId)`, patcher `pageCache` + `activeInput` ved materialisering). `invalidateCache` bruger `staleKeys`-snapshot i `toggleDbChannel` (aldrig `drainToggleDbChannel()` → deadlock).
- **Hviletimer (`TimerManager.kt` + `WorkoutTimerService.kt` + `WorkoutTimerActionReceiver.kt`):** `stateLock` + `timerGeneration` (beskytter `init`-restore mod race); `stopTimer()` nulstiller `deadlineElapsedMs`; DataStore-skrivninger serialiseret via conflated `Channel<Long?>`; notifikationshandlinger (`+30s`/Skip) går via `PendingIntent.getBroadcast` → `WorkoutTimerActionReceiver` (aldrig `getForegroundService` på Skip); `by lazy` `PendingIntent`s og `ToneGenerator` på `Dispatchers.IO`.
