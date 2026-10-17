# Dataflows, hotspots og observationer

Følgesvend til [PROJEKTKORT.md](PROJEKTKORT.md). Her står **hvordan data bevæger sig**, hvilke
komponenter der er dyre at røre, og hvad der blev observeret undervejs.

Kortlagt 2026-08-21 mod `ux/fase-1` @ `043d89b`. **Opdateret 2026-10-17** (`main` @ `78d3ce8`).
Afsnit 3 og 4 er observationer og forslag.

---

## 1. De fem flows

### A. Log et sæt — appens kerne-loop

Den vigtigste sti i projektet, og den med flest samtidige hensyn.

```
UnifiedSetRow (tryk)                      WorkoutSessionComponents.kt:688
  → WorkoutSessionViewModel.toggleSetCompleted(setId, isCompleted, date)   :2603
     │ toggleMutex.withLock { … }          serialiserer samtidige tryk
     │
     ├─ pageCache[date] ?: return@launch   ingen side ⇒ HELE trykket droppes
     ├─ computeToggleMutation(page, …)     ren funktion → ComputeToggleMutationTest
     ├─ _activeFocusTarget = …             FØR _state.update (rækkefølgen er bevidst)
     ├─ _state.update { pageCache.put(date, …) }        UI opdateres optimistisk
     │
     ├─ userPrefsRepository.saveSessionStart(...)       DataStore, kun ved første sæt
     ├─ startRestTimer() → TimerManager + Intent → WorkoutTimerService
     └─ toggleDbChannel.trySend { … }                   DB-skrivning ud af den kritiske vej
            → LoggingRepository.updateSetCompleted(realSetId, …)
               → WorkoutDao.updateCompleted / updateSetMetrics
```

**To ting er værd at kende, før du rører den:**
`return@launch` (ikke `return@withLock`) — en halv-udført toggle er usynlig, en droppet er ikke.
Og back-off-sæt har midlertidige negative id'er, indtil databasen svarer; `resolvedBackoffIds`
holder `CompletableDeferred<Long>` pr. `BackoffKey(date, tempId)`, så et tryk på et endnu ikke
persisteret sæt venter på det rigtige id i stedet for at skrive til `-3`.

### B. Skift dag — sideindlæsning

```
DateStrip / swipe → setCurrentPageDate(date)
  → pageCache[date]?  ⇒ vis med det samme
  → ellers: WorkoutPageLoader.load(date, periodization)
       ├─ FASE 1 (ioDispatcher)   DefaultWorkoutPageLoader.fetch()
       │    LoggingRepository.getWorkoutByDate / getExercisesWithSetsSync
       │    ExerciseRepository.getExercisesByIds        (kun cache-misses)
       │    LoggingRepository.getExercisesHistory / getPersonalRecordsForExercises
       │    WorkoutRepository.getBlockPRsForExercises
       │    ⇒ PageLoadDbResult
       └─ FASE 2 (defaultDispatcher)  build()
            Json → ProgressionStrategy   (cachet i PageSupportCaches)
            ProgressionEngine.calculateNextSessionTarget / calculatePreviewBackoffs
            OneRMCalculator, formatWeight/formatRpe
            ⇒ WorkoutPageState  (ImmutableList, @Immutable)
  → pageCache.put(date, …), evict ved > MAX_PAGE_CACHE_SIZE (30)
```

`periodization` gives **som parameter**, ikke læses fra state — hele siden skal bygges mod
én uge, ellers kan mål og rekorder være uenige om hvilken blok de tilhører.

### C. Afslut session

```
FinishWorkoutBar (IronLogScaffold.kt:437) → finishWorkout()          :3087
  → PostWorkoutSurveyDialog: søvn, stress, session-RPE, kropsvægt
  → ProgressionEngine.evaluateSession → SessionVerdict + NextSessionTarget (pr. øvelse)
  → LoggingRepository.completeWorkoutAndProgressTargets(...)          :629
       db.withTransaction {
         WorkoutDao.markWorkoutCompleteWithSurvey(...)   ← snapshot: varighed, blok, uge, starttid
         WorkoutDao.updateNextSessionTargets(...)        pr. planned_exercise
         ProgramDao.updateSlotWeightDirect(...)          KUN hvis auto_sync_targets = 1
       }
  → AnalyticsCalculator.SessionSummary → PostSessionFlashScreen
```

Snapshot-felterne på `planned_workouts` (`durationMinutes`, `blockType`, `weekInBlock`,
`sessionStartedAt`) skrives **atomisk med `isCompleted`**, så en historisk rapport overlever at
programmet siden rykker videre. Alle er nullable = "ukendt" for gamle rækker.

### D. AI-eksport — ud og ind igen

```
UD:  AiExportScreen → AiExportViewModel.generatePrompt()
       AnalyticsRepository (volumen, RPE, 1RM) + ProgramDao/WorkoutDao (direkte)
       + RotationCalculator / EffectiveWeeklyTarget (rotationsvinduer og effektive mål)
       → AiReportEngine.build…() → tekst + tokentælling
       → ExportEvent.CopyAndOpenChatGpt/Gemini → clipboard + Intent   ⇒ FORLADER APPEN

IND: bruger indsætter svaret → AiPatchParser.parse(raw)      domain/ai/
       → AiPatchValidator.validate(...) → ValidatedAiPatch (sealed ValidatedAiAction)
       → bruger vælger handlinger → ProgramDao/WorkoutDao skriver
```

**Appen kalder ingen AI-tjeneste.** `firebase-ai` er i `build.gradle.kts`, men refereres ikke
fra kode ([§ 3](#3-observationer)).

### E. Backup

```
EKSPORT: BackupScreen → SAF (ACTION_CREATE_DOCUMENT) → BackupViewModel.onBackupUri(uri)
   → BackupRepository.exportBackup(uri)
        BackupDao.getAll*() × 8 tabeller → BackupPayload (@Serializable)
        → prettyPrint Json → OutputStream i mode "wt"   ← AFKORTER; "w" efterlod hale
        → UserPreferencesRepository.setLastBackupAt()  KUN hvis filen kan læses tilbage

IMPORT: → BackupRepository.importBackup(uri)
        Json.decodeFromString (ignoreUnknownKeys ⇒ ældre formater dekoder)
        → ZeroIdNormalizer   ← giver id=0-rækker rigtige id'er og omskriver referencerne
        → BackupDao.clear*() + insert i FK-orden, i én transaktion
```

`BackupPayload` bruger **entiteterne direkte som DTO'er**. Fjernes en kolonne fra en entitet,
kan ældre backupfiler stadig læses (`ignoreUnknownKeys`), men det felt er tabt ved næste eksport.

**Timer/procesdød:** `TimerManager` holder deadline i `UserPreferencesRepository` (DataStore), så
en dræbt proces kan genskabe både hviletimer og sessionens starttidspunkt.

---

## 2. Hotspots — hvad der er dyrt at røre

| Komponent | Hvorfor det er centralt |
|---|---|
| `WorkoutSessionViewModel.kt` (3.438 l., **15 afhængigheder**, 59 offentlige funktioner) | Ejer hele LOG-skærmen: sidecache, aktivt input, numpad, timer, survey, undo, reorder, kopiering. Rører du dens konstruktør, brækker `WorkoutSessionViewModelTest`, `WorkoutSessionPageTest` og `IronLogScaffold.kt:103` |
| `AnalyticsScreen.kt` (3.765 l.) | Projektets største fil. `AnalyticsViewModel` (1.243 l., 8 afhængigheder) dækkes af `AnalyticsViewModelTest` |
| `LoggingRepository` (694 l.) | Alle skrivninger til en session. Seks `db.withTransaction`-blokke. Brugt af 2 VM'er + loaderen |
| `AnalyticsRepository` (920 l.) + `AnalyticsDao` (780 l.) | Alle tal på Whole Body OG i AI-eksporten. `IMPORT_CUTOFF = 2026-04-23` gælder hver forespørgsel der kræver `isCompleted` |
| `di/DatabaseModule.kt` | Databasen, 6 DAO'er og `@Named("ironlog_json") Json`. `Json`-konfigurationen bestemmer, om `progressionStrategyJson` overhovedet kan afkodes |
| `UserPreferencesRepository` (310 l.) | 12 forbrugere, inkl. `MainActivity` (tema) og servicen. Alt kortlivet UI-tilstand ender her |
| `ui/theme/Theme.kt` (917 l.) | Eneste lovlige kilde til farve og typeskala. En token-ændring rammer Roborazzi-goldens og `checkDesignSync` |
| `Migration_39_40.kt` | Indeholder **to** migrationer. Uden `fallbackToDestructiveMigration` bricker en fejl her appen ved opgradering |
| `PageSupportCaches` | Deles mellem loader og VM med vilje. To instanser ⇒ loaderen varmer en cache, ingen læser |
| `ProgressionEngine` | Beslutter hver eneste vægt appen foreslår. 14 offentlige funktioner, alle rene, alle testet |

---

## 3. Observationer

Adskilt i **fakta** (målt) og **inferens** (min tolkning).

### Fakta — verificeret med søgning

**Lagbrud: `domain/` importerer opad.**
`domain/AnalyticsCalculator.kt:3` importerer `ui.screens.training.log.ExerciseWithSets` — en
UI-model. Da `WorkoutSessionViewModel` samtidig bruger `AnalyticsCalculator`, er der en ægte
tovejsafhængighed mellem de to filer. Tilsvarende importerer `domain/ReadinessAdvisor.kt:3`
`StagnationStatus`/`StagnationTrigger`/`StagnationReading`, der er erklæret i
`data/repository/AnalyticsRepository.kt` (`domain/BlockOutcome.kt` blev reduceret til `NBSP` i `f8dfec5`). Kotlin tillader det inden for ét modul —
det ville brække med det samme, hvis `domain` blev et selvstændigt Gradle-modul.

**ViewModel springer repository-laget over.**
`AiExportViewModel.kt:151-152` injicerer `ProgramDao` og `WorkoutDao` direkte. Det er den eneste
ViewModel der gør det; de ni andre går gennem repositories.

**`MockDataRepository` og `MockDataDao` er ubrugte.**
`grep -rn "MockDataRepository"` giver ét træf: en kommentar i `di/Domainmodule.kt:10`.
`MockDataDao` refereres kun fra `AppDatabase` og `DatabaseModule` — ingen forbruger.

**`MainActivity.db` er ubrugt.** `@Inject lateinit var db: AppDatabase` (linje 23) optræder på
netop én linje i filen — sin egen erklæring.

**`LoggingRepository.exerciseDao` er ubrugt.** Ét træf i filen (erklæringen). Efterladt
forældreløs, da `migrateLegacyBackoffs()` blev fjernet. At droppe den kræver en samtidig rettelse
i `LoggingRepositoryTest.kt:64`, hvor repositoryet konstrueres positionelt.

**`firebase-ai:17.14.0` er deklareret uden brug.** `grep -rin firebase app/src/` giver nul træffere.

**To repositories over samme DAO.** `ProgramRepository` og `TrainingProgramRepository` deler begge
`ProgramDao`; `LoggingRepository` og `WorkoutRepository` deler `WorkoutDao`. Ingen af parrene har
en dokumenteret arbejdsdeling.

**Pakke ≠ mappe tre steder.** `data/backup/BackupScreen.kt` og `BackupViewModel.kt` erklærer
`ui.screens.backup`; `data/models/MuscleGroupTargetRepository.kt` erklærer `data.repository`;
`MyMenuApp/MyMenuApp.kt` erklærer rodpakken.

**DAO-projektioner bruges som UI-modeller.** `ExerciseDao.ExerciseWithMeta` optræder i
`ExerciseLibraryScreen.kt:860`, `QuickExercisePickerSheet.kt` og `ui/components/Formatters.kt`;
`ProgramDao.ProgramSummary` i `TrainingProgramListScreen.kt:74`. **Ingen composable kalder en DAO** —
det er typerne, ikke kaldene, der er lækket.

**Krydsafhængighed mellem features.** `resolveProgressionPreset` bor i
`ui/screens/training/program/create/ProgressionUtils.kt` og bruges fra log-pakken
(`WorkoutPageLoader.kt:15`, `WorkoutSessionViewModel.kt:45`). `WorkoutCalendarScreen.kt:79`
importerer `ExportEvent` fra analytics-pakken.

**Testhuller.** Uden direkte testklasse: `ExerciseRepository`, `TrainingProgramRepository`,
`WorkoutRepository`, `MuscleGroupTargetRepository` (`AnalyticsViewModel` og `SettingsViewModel` har fået egne testklasser siden kortlægningen).

**`MigrationTest` køres aldrig.** Ni tests, instrumenterede, og `connectedAndroidTest` er forbudt
i dette projekt (reglen kom af, at en kørsel slettede ejerens 7.799 sæt 2026-08-12). De kompileres
ved hver `assembleDebug`, men beviser intet, før nogen kører dem mod en enhed uden data.
**Det er projektets største enkeltstående risiko**, netop fordi der ingen
`fallbackToDestructiveMigration` er.

### Inferens — min tolkning, ikke målt

*God object.* `WorkoutSessionViewModel` med 15 afhængigheder og 59 offentlige funktioner ligner
en klasse, der har absorberet flere ansvarsområder (sidecache, inputtilstand, timerstyring,
sessionslivscyklus). `WorkoutPageLoader`-udtrækningen er allerede ét skridt væk fra det, og filens
egen kommentar begrunder hvad der bevidst **ikke** flyttede med. Jeg vil ikke kalde det en fejl —
kun bemærke at næste udtrækning har et fortilfælde at følge.

*To programrepositories.* Ligner historisk lagdeling frem for en beslutning, men jeg fandt ingen
post i beslutningslogfilerne der siger det. Uafklaret.

*`isReturnDefaultValues = true`.* Kommentaren i `app/build.gradle.kts` beskriver selv prisen: en
ikke-mocket Android-kald returnerer 0/null/false i stedet for at fejle højlydt. Det er accepteret
bevidst, ikke overset.

---

## 4. Anbefalinger — dokumenteret, ikke udført

Rangeret efter forholdet mellem risiko og indsats. **Ingen af dem er en byggeopgave, før ejeren siger til.**

1. **Kør `MigrationTest` én gang mod en telefon uden data** (eller en emulator). Det er den eneste
   af disse punkter der beskytter mod noget, der ikke kan repareres bagefter. Kræver en beslutning
   om *hvordan*, eftersom `connectedAndroidTest` er forbudt af gode grunde.
2. **Fjern `MockDataRepository` + `MockDataDao`** og `mockDataDao()` fra `AppDatabase`/`DatabaseModule`.
   Nul forbrugere. Bemærk: at fjerne DAO'en fra `AppDatabase` ændrer ikke skemaet — men verificér
   det med `verifyRoborazziDebug`-uafhængig `assembleDebug`, ikke ved skøn.
3. **Fjern `MainActivity.db` og `LoggingRepository.exerciseDao`.** Sidstnævnte kræver en samtidig
   rettelse i `LoggingRepositoryTest.kt:64`.
4. **Beslut om `firebase-ai` skal blive.** Enten er den planlagt (skriv det ned), eller også er
   den en ubrugt afhængighed i APK'en.
5. ~~**Giv `AnalyticsViewModel` en testklasse.**~~ *(Udført: `AnalyticsViewModelTest.kt` tilføjet i `a2a4c3e`/`bc5110f`).*
6. **Flyt `StagnationStatus`/`StagnationTrigger`/`StagnationReading` til `domain/`** — så peger
   `domain` ikke længere ind i `data.repository`. Rent flyt af erklæringer.
7. **Flyt de tre fejlplacerede filer** så pakke og mappe stemmer. Kosmetisk, men det er den
   faldgrube der koster mest tid for en agent der søger på sti.

Punkt 6 og 7 er rene flytninger uden adfærdsændring; 2–4 er sletninger af verificeret død kode.
Ingen af dem hører hjemme i samme commit som en funktionel ændring.
