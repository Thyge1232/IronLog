# Uafhængigt kode-review — IronLog redesign

**Startcommit:** `d2b2da04` (gren `redesign`, 2026-10-28)
**Nummer:** `review-kode-1` — første i kode-serien; `Review2.md`, `Review3.md` og `review4.md` er UX-serien.
**Grundlag:** produktionskoden i `app/src/main/java/com/example/mymenuapp/`, tests i `app/src/test/`, `app/src/androidTest/`, Room-skemaerne i `app/schemas/`, `AndroidManifest.xml`, `app/build.gradle.kts`. Måltal fra `docs/baseline.md` (1684 tests / 168 suiter, 0 fejl; 258 goldens, 0 røde) og `docs/arkitektur/PROJEKTKORT.md`.
**Afgrænsning:** Der er ikke læst `owner_decisions.md`, `fundregister-*.md`, `handoffs/`, `arkiv/` eller tidligere review-filer i roden. Design, copy og brugerrejser er ikke vurderet, medmindre koden viser et forkert tal eller en forkert tilstand.
**Metode:** Syv parallelle, læsende spor (Room/backup, tal/tid, state/coroutines, Compose, platform/sikkerhed, tests, AI/eksport). Alle P1-fund og de væsentligste P2-fund er efterlæst linje for linje af revieweren. Der er ikke kørt Gradle, tests eller app. Runtime-påstande er mærket `[UMÅLT]`, og påstande der bygger på et scenarie uden måling er mærket `[SKØN]`.

**Sti-forkortelser i registret:** `main/` = `app/src/main/java/com/example/mymenuapp/`, `test/` = `app/src/test/java/com/example/mymenuapp/`, `androidTest/` = `app/src/androidTest/java/com/example/mymenuapp/`.

---

## 1. Resumé

**Helhedsdom:** Kernen er bedre beskyttet, end gennemsnittet for en enkeltudvikler-app: afslutning af et pas er én transaktion, backup skrives og læses tilbage før den meldes god, og e1RM har én formel på tværs af log, PR, AI og trend. Risikoen ligger ikke i de store beregninger, men i **fejlveje og genopretning**: en fejlet sæt-skrivning fortier sig, en gendannelse kan crashe appen på en ugyldig dato, og backup-eksporten er ikke et konsistent snapshot. Der er **intet P0-fund** i normal logning; de alvorligste fund kræver en fejl, et programskift eller en fremmed/defekt backup for at blive udløst.

**De 5 alvorligste fund:**

1. **DATA-01 (P1)** — En gendannelse med en ugyldig `startDate` gemmes uden validering og kaster i `userPreferencesFlow` ved næste emission. Appen går i crash-loop, og skærmen har allerede sagt "Restore complete". `UserPreferencesRepository.kt:114`, `:155`, `MainActivity.kt:42`.
2. **STATE-01 (P1)** — Når DB-skrivningen for et sæt fejler, fanges fejlen i toggle-laget og **vises ikke**; den ydre fejlkanal, som alle andre skriveveje bruger, nås aldrig. Sættet kan stå logget i UI'et og mangle i databasen. `WorkoutSessionToggle.kt:307-309` mod `WorkoutSessionViewModel.kt:399-407`.
3. **DATA-02 (P2)** — Backup-eksporten læser otte tabeller uden en transaktion. En samtidig skrivning kan give en fil, hvor sæt peger på en `plannedExercise`, der ikke findes i filen — og UI'et siger alligevel "Backup complete". `BackupRepository.kt:52-64`, `BackupViewModel.kt:82`.
4. **STATE-03 (P2)** — Efter procesdød gendannes hviletimeren som `isRunning = true`, men hverken service-loopet eller et tick findes. Baren står stille, og "Rest over" kommer aldrig. `TimerManager.kt:64-72`, `WorkoutTimerService.kt:190-199`.
5. **DATA-05 (P2)** — Log-skærmens PR-badge og "sidste præstation" tæller sæt fra uafsluttede sessioner; Analytics og AI gør ikke. Samme løft kan have to forskellige "bedste nogensinde". `WorkoutDao.kt:577-590`, `AnalyticsDao.kt:193`.

**De 3 stærkeste sider af koden:**

- **Afslutning af et pas er atomisk og fejlmeldes.** `completeWorkoutAndProgressTargets` samler complet-flag, survey, næste-session-mål og slot-vægte i én `withTransaction` (`LoggingRepository.kt:647-676`), og `finishWorkout` viser en fejl i stedet for at lade passet se afsluttet ud (`WorkoutSessionFinish.kt:440-449`).
- **Backup-eksporten beviser sin egen skrivning.** `"wt"`-trunkering, read-back og decode før "Backup complete", med tests for afkortning og tavs skrivefejl (`BackupRepository.kt:44-78`, `BackupExportIntegrityTest.kt`).
- **Tid og e1RM er delt rigtigt op.** Wall-clock persisteres til deadline, `elapsedRealtime` tæller ned (`TimerManager.kt:57-72`), og alle e1RM-beregninger går gennem `OneRMCalculator.estimate1RM` med samme rep-loft (`SetMetricsCalculator.kt:6-7`, `AnalyticsRepository.kt:175`, `AiReportEngine.kt:362`). PR-læsningen bruger den lagrede kolonne, som skrives samme sted.

---

## 2. Fund pr. område

### 4.1 Korrekthed og dataintegritet

**Room og transaktioner.** `createSessionFromTemplate` sletter den eksisterende session i samme transaktion (`LoggingRepository.kt:338-346`), og `deleteWorkoutCascade` findes som den korrekte fler-trins-sletning (`WorkoutDao.kt:361-366`). Jeg fandt **ingen** orphan- eller cascade-fejl: Room slår faktisk foreign keys til i `onOpen` (genereret `AppDatabase_Impl.kt:95`), så `ON DELETE CASCADE` virker ved normale sletninger. De ældre kommentarer, der siger det modsatte (`Migration_36_37.kt:32`, `Migration_34_35.kt:126`), er derimod misvisende og bør rettes (HYG-02).

**Backup/restore.** Gendannelsen har den rigtige rækkefølge — validering, pre-restore-kopi, derefter én transaktion (`BackupRepository.kt:104-112`, `:154-167`). Hullerne er: eksporten er ikke et snapshot (DATA-02), præferencer skrives uden for transaktionen (DATA-03), og ældre/fremmede payloads valideres ikke ud over `dbVersion` og "har indhold" (DATA-04). En gendannelse kan dermed efterlade en database, der teknisk set er hel, men hvor sæt ikke kan nås via joins.

Kaldsveje for de tre vigtigste datafund: **DATA-01** `BackupScreen.kt:151` → `BackupViewModel.onRestoreUri:97` → `BackupRepository.importBackup:84` → `importDecoded:111` → `restore:168` → `importSnapshot:155` → DataStore → `MainActivity.kt:42`. **DATA-02** `BackupViewModel.onBackupUri:75` → `exportBackup:42` → `buildPayload:52`. **DATA-05** log: `WorkoutCalendarScreen` → `WorkoutSessionViewModel` → `WorkoutPageLoader.kt:96-101` → `LoggingRepository.getPersonalRecordsForExercises` → `WorkoutDao.kt:577-590`; Analytics: `AnalyticsViewModel` → `AnalyticsRepository` → `AnalyticsDao.kt:186-194`.

**Optimistiske opdateringer.** Sæt-toggling opdaterer state før DB (`WorkoutSessionToggle.kt:87-100`) og køer DB-arbejdet gennem `toggleDbChannel`. Køen drænes korrekt ved finish og `onResume` (`WorkoutSessionToggle.kt:46-58`, `WorkoutSessionFinish.kt:121`), men den enkelte actions fejlvej er tavs (STATE-01).

**Faste mål i layout.** Der er fundet tre reelle tekstklip: det sammenklappede øvelseskort på 64dp (BUG-03), 28/32dp-pillerne (BUG-04) og den eksisterende 120dp-titel er allerede rettet. De øvrige faste højder er knapper, ikoner og sæt-rækker, hvor teksten ikke kan vokse ubegrænset.

**Samme tal, flere definitioner.** e1RM er konsistent. PR-populationen er det ikke (DATA-05), "hårdt sæt" og e1RM bruger forskellige null-RPE-defaults (DATA-06), og relativ styrke er den ene flade uden rep-loft (DATA-18). "4W" er 29-34 dage, ikke 28 (DATA-07).

**Tid.** `WorkoutSessionViewModel` har ingen `TimeSource` og bruger systemuret otte steder, bl.a. i 6-timers-genopretningen (`WorkoutSessionViewModel.kt:88-104`, `:529`). `AnalyticsCalculator.kt:180` bruger `System.currentTimeMillis()` som fallback. `_reactiveToday` er til gengæld reelt reaktiv og opdateres ved midnat og `ON_RESUME` (`WorkoutSessionViewModel.kt:720-728`, `:1260-1263`).

**Formatering.** `formatWeight` bruger `Locale.US` og er korrekt til DB-Double, men den bruges også som redigerbart input og som numpad-frø. Ved vægte ≥ 1.000 kg giver tusindseparatoren en tekst, `toDoubleOrNull()` ikke kan læse (DATA-09).

### 4.2 State og coroutines

Ud over STATE-01 er der tre mønstre, der kan give tavs tilstandsforskel:

- **Navigation dræber den flush, der skulle redde redigeringen.** `flushPendingSave` starter i `viewModelScope`, hvorefter `popBackStack` clearer ViewModel'en. `withContext(ioDispatcher)` i `performSave` suspenderes og kan kastes væk (STATE-02). Det er præcis den 1,5-sekunders debounce, flushen findes for at redde.
- **Timerens levetid er delt mellem tre ejere.** `TimerManager` gendanner state, `WorkoutTimerService` ticker, og `IronLogScaffold` viser baren. Skip i UI'et stopper kun den første (STATE-04), og efter procesdød starter servicen ikke igen (STATE-03).
- **Procesdød under logning.** `sessionStartTime` gendannes, men valgt dato og det aktive numpad-input lever kun i hukommelsen (STATE-06). Ved en tidligere dag mister brugeren både side og indtastning.

`stateIn(WhileSubscribed(5000))` på sidestreamene giver ikke nulstilling ved re-subscribe, og side-loads er generationsbeskyttet (`WorkoutSessionViewModel.kt:929-960`). Jeg fandt ingen tabte eller dobbelte events der.

Kaldsveje: **STATE-01** `WorkoutSessionScreen`/`ExerciseGridCard` → `WorkoutSessionViewModel.toggleSetCompleted` → `WorkoutSessionToggle.toggleSetCompleted` (`WorkoutSessionToggle.kt:60`) → `toggleDbChannel` → catch (`:307`). **STATE-03** `TimerManager.init` (`:64`) → `IronLogScaffold.timerBarVisible` (`:160`); det eneste `tick()`-kald i produktionen er service-loopet (`WorkoutTimerService.kt:192`). **STATE-04** `IronLogScaffold.onTimerSkip` (`:112`) → `TimerManager.skipTimer` (`:121`), mens servicen kun stopper på `ACTION_SKIP` (`WorkoutTimerService.kt:179-183`).

### 4.3 Caches

`PageSupportCaches` har fem caches. Fire af dem har en ejer, der rydder op: `personalRecords` og `fallbackStrategies` prunes sammen med de aktive sider (`PageSupportCaches.kt:141-151`), og `parsedStrategies`/`clientIds` har eksplicit eviction. **`templates` har ingen invalideringsvej** — kun `putTemplates`/`putTemplate` (`PageSupportCaches.kt:42,51-65`). `prune` beholder alt, der stadig er i brug, så en omdøbt øvelse bliver stående med det gamle navn på log-skærmen, indtil processen genstartes (CACHE-01). Det er en cache, Room-`Flow` eller en `invalidate(templateId)` fra `EditExerciseViewModel` kan erstatte.

### 4.4 Ydelse

Ingen målbare N+1- eller indeksproblemer i de varme forespørgsler: `planned_exercises(workoutId|exerciseId)`, `set_inputs(plannedExerciseId,isCompleted,createdAt)`, `workout_day_templates(programId)` og `exercise_slots(workoutDayId)` dækker WHERE/JOIN. `createSessionFromTemplate` læser slots pr. slot inde i transaktionen, men med ≤ ~10 slots er det ikke et problem.

**Opstart og første skærm.** `MyMenuApp` seeder kun tomme tabeller på `Dispatchers.IO` (`main/MyMenuApp/MyMenuApp.kt:20-21`). `WorkoutPageLoader.load` henter workout + øvelser/sæt på IO og derefter templates, PR og historik i parallelle `async`-blokke (`WorkoutPageLoader.kt:74-101`), så Today ikke venter på sekventielle DB-kald. Der er ingen målt startup-forsinkelse, og der læses ikke hele historikken for at vise Today.

Det eneste kandidat-fund er Compose: hver sæt-celle abonnerer på samme `activeInputFlow` (`WorkoutSetRowComponents.kt:398,146`, `ExerciseGridCard.kt:132`), så et tastetryk kan recomponere ~96 celler. Det er **`[UMÅLT]`** — mål frame-tid, før der refaktoreres. Lazy-listerne har stabile keys, og der er ingen tunge beregninger i composition.

### 4.5 Platform, livscyklus og sikkerhed

- **Cloud-backup omfatter hele databasen og DataStore.** `allowBackup="true"` og begge rules-filer inkluderer `database` og `file/datastore/` (`AndroidManifest.xml:12`, `data_extraction_rules.xml:3-9`, `backup_rules.xml:3-4`). Det er træningshistorik, `sleepQuality`, `lifeStress` og `bodyweightKg` (`PlannedWorkout.kt:24-36`), som dermed kan ligge i Googles backup og gendannes uden appens egen validering eller pre-restore-kopi (SEC-01). Det er et bevidst eller ubevidst fravalg, som ejeren bør tage stilling til.
- **`POST_NOTIFICATIONS` erklæres, men der spørges aldrig.** Manifestet har tilladelsen (`AndroidManifest.xml:6`), men `grep` i `app/src/main` giver nul `RequestPermission`. På Android 13+ er rest-notifikationen dermed væk som standard, og med `isTimerBeepEnabled = false` som default er pausen tavs med låst skærm (STATE-05).
- **`firebase-ai` er ubrugt, men ændrer manifestet.** Afhængigheden står i `build.gradle.kts:102`, har nul referencer i `app/src`, og den merged manifest indeholder `INTERNET` og `FirebaseInitProvider` (`app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml:18,101`). Det strider mod præmissen om en lokal app uden netværk (SEC-02).
- **FileProvider deler for meget, men er ikke eksporteret.** `files/`, `cache/` og eksternt lager er åbne i `file_paths.xml:4-9`; kun CSV'en i `cacheDir` bruges (`AiExportViewModel.kt:350-353`). Da `exported="false"` og der kun gives eksplicitte grants, er det en hærdning, ikke en lækage i dag (SEC-03).
- **Release er usigneret og uformindsket.** `isMinifyEnabled = false` (`build.gradle.kts:42`) og ingen `signingConfig`. Det er fint til ejerens debug-installation, men bør stå som et bevidst valg (HYG-03).
- **Versionsaudit `[UMÅLT]`.** Der er ikke slået CVE'er eller kendte fejl op i de anvendte versioner (Room 2.7.2, Compose BOM, Hilt, Vico 2.1.3, reorderable 3.0.0, kotlinx-collections-immutable 0.3.5). `firebase-ai` er den eneste ubrugte afhængighed og den eneste, der ændrer manifestet (SEC-02); en egentlig afhængighedsrevision bør køres separat.

### 4.6 Kodehygiejne

To døde PR-API'er bærer ~8 grønne tests: `getActualPR` (`AnalyticsRepository.kt:417`) og `getBlockPRForExercise` (`WorkoutDao.kt:662`) har ingen produktionskald. `getActualPR` er eksplicit beholdt for testenes skyld (`AnalyticsRepository.kt:415-416`), men testnavnet påstår stadig et 2-5-reps-vindue, mens koden bruger 2-12 (`AnalyticsRepositoryTest.kt:111`). Det er en fælde for den næste, der genbruger dem som en fjerde PR-definition (HYG-01).

`MockDataRepository`/`MockDataDao` har ingen forbrugere (kun DI-registrering og DAO'en selv). Det kan fjernes sammen med den tomme mock-tabel (Forenklinger). Søgning: `grep -rn "MockDataRepository" app/src` → kun `MockRepository.kt` og `Domainmodule.kt`; `grep -rn "getActualPR" app/src` → kun deklaration og `AnalyticsRepositoryTest`; `grep -rn "getBlockPRForExercise" app/src` → kun deklaration og `WorkoutDaoTest`.

`MIGRATION_40_41` kalder hele 39→40-migrationen (`Migration_39_40.kt:220-223`). I dag er det en no-op, fordi `hasColumn`-guardene returnerer, og 40/41 har identisk skema-hash; men hvis 39→40 ændres, kører den også som 40→41 (DATA-19). Det bør være en tom migration med en kommentar.

`WorkoutSessionViewModel.kt` er 1.648 linjer med 15 injicerede afhængigheder (`WorkoutSessionViewModel.kt:88-104`) og blander sideindlæsning, input, toggle, finish og eksport. Det er ikke et stilproblem: STATE-01 viser, at fejlvejen mellem toggle-laget og ViewModel'ens fælles fejlkanal er let at overse. Del klassen efter en køreplan, før næste ændring i log-flowet, så fejlkanalen har én ejer.

### 4.7 Tests

Testtallet er højt, men dækningen er skæv: **beregningerne er godt dækket, og grænsefladerne mod DB'en er det ikke.** De vigtigste huller:

- **Migrationer har ingen kørende test.** `MigrationTest` ligger i `androidTest` og køres ikke i porten. Dens 39→41-case seeder kun `exercises`, selv om migrationen også genopbygger `planned_exercises` og `set_inputs`. Og dens `sqlite_sequence`-assertion (158) kan ikke holde: efter `DROP TABLE` + `RENAME` er sekvensen 7 — målt i SQLite 3.49.1 i denne session. Testen er altså både uden for porten og forkert (TEST-01).
- **Progressionens back-off-vægt og -RPE er aldrig assertet mod literaler.** `WorkoutSessionPageTest.kt:362-367` bruger `calculatePreviewBackoffs` som oracle, så en mutation i `ProgressionEngine.kt:289` ændrer begge sider. RPE sammenlignes slet ikke (TEST-02).
- **PR-udelukkelsen af den aktuelle session er utestet.** `WorkoutDaoTest.kt:102` kalder med `NO_WORKOUT`, hvilket gør `pe.workoutId != :excludeWorkoutId` til en no-op (TEST-03).
- **Hårde sæt, forrige sessions volumen/varighed, session-start-genopretning og transaktionsgrænser** er alle stubbet væk i ViewModel-testene (TEST-04..07).

Goldens beviser kun pixels; jeg fandt ingen logikregel, hvor en golden var den eneste vagt. Det er en styrke.

---

## 3. Samlet register

| ID | Prio | Fil:linje | Scenarie | Test | Rettelse | Sikkerhed |
|---|---|---|---|---|---|---|
| DATA-01 | P1 | `main/data/repository/UserPreferencesRepository.kt:114` (også `:176`), `main/data/repository/BackupRepository.kt:155`, `main/MainActivity.kt:42` | Gendan fil med `"startDate":"2026-13-01"` → `LocalDate.parse` kaster i `userPreferencesFlow` → crash-loop efter "Restore complete" | ingen | `runCatching { LocalDate.parse(it) }.getOrNull()`; validér datoen i `importDecoded` før skrivning | Påvist |
| DATA-02 | P2 | `main/data/repository/BackupRepository.kt:52-64`, `main/data/backup/BackupViewModel.kt:82` | Otte DAO-læsninger uden transaktion; samtidig skrivning kan give sæt uden forælder i filen, som alligevel meldes "Backup complete" | ingen | `db.withTransaction { buildPayload() }` | Påvist (kode); hyppighed `[SKØN]` |
| DATA-03 | P2 | `main/data/repository/BackupRepository.kt:168`, `main/data/backup/BackupViewModel.kt:115-119` | DataStore-fejl efter DB-transaktionen → databasen er udskiftet, men brugeren får "Restore failed" og tror intet skete | `test/data/repository/BackupRepositoryTest.kt:164-176` (kun kald) | Flyt præferencer før transaktionen, eller rapportér "data gendannet, indstillinger ikke" | Påvist |
| DATA-04 | P2 | `main/data/repository/BackupRepository.kt:105,152,159-166`, `main/data/backup/ZeroIdNormalizer.kt:34-51` | Ældre/fremmed payload med `plannedExerciseId: 999` eller `id: -1` accepteres; hvis FK er slået fra på transaktionens forbindelse, indsættes sæt, ingen join kan nå, og en negativ id duplikeres ved første tryk — ellers fejler gendannelsen først midt i transaktionen | `test/data/repository/BackupRepositoryTest.kt:302` (kun tom/fremmed) | Validér nedre `dbVersion`, referencer og `id > 0`; brug `defer_foreign_keys` i transaktionen | Påvist (kode); konsekvens `[SKØN]` |
| DATA-05 | P2 | `main/data/local/WorkoutDao.kt:577-590` og `:499-521`, `main/data/local/AnalyticsDao.kt:193` | Uafsluttet session fra i går tæller som PR og "sidste præstation" i log, men ikke i Analytics/AI | `test/data/local/WorkoutDaoTest.kt:102` (`NO_WORKOUT`) | Tilføj `AND pw.isCompleted = 1` med samme legacy-undtagelse som Analytics | Påvist |
| DATA-06 | P2 | `main/domain/HardSetConstants.kt:42`, `main/domain/OneRMCalculator.kt:17` | 100 kg × 5 uden RPE: hårdt sæt (default 8,0), men e1RM beregnet som @10 → 112,5 kg mod 120,0 kg ved @8 | `test/domain/OneRMCalculatorTest`, `test/ui/screens/analytics/AnalyticsViewModelTest.kt:413` | Vælg én default (fx 8,0) eller dokumentér de to spørgsmål som bevidst forskellige | Påvist |
| DATA-07 | P3 | `main/ui/screens/analytics/AnalyticsViewModel.kt:150-154,218` | "4W" = `today-4 uger` → nærmeste mandag, dvs. 29-34 dage; hard sets/PR tæller op til 21 % for meget | `test/ui/screens/analytics/AnalyticsViewModelTest.kt:252-257` (kun mandagssnap) | Snap til mandag før fratrekket, eller mærk chippen "4W+" | Påvist |
| DATA-08 | P3 | `main/ui/screens/training/log/WorkoutSessionInput.kt:69`, `main/domain/OneRMCalculator.kt:17` | RPE 12 gemmes og vises, men e1RM beregnes som 10; adherence viser 4,0 ved siden af target | ingen | Clamp `coerceIn(1f, 10f)` i commit-stien | Påvist |
| DATA-09 | P3 | `main/ui/components/Formatters.kt:17`, `main/ui/screens/training/log/WorkoutSessionInput.kt:214`, `main/ui/screens/training/log/WorkoutSetRowComponents.kt:106` | 1.000 kg bliver "1,000" i det redigerbare felt; `toDoubleOrNull` = null → step/commit gør intet | ingen | Brug `formatWeightInput` i input og numpad-frø | Påvist (kræver ≥1.000 kg) |
| DATA-10 | P3 | `main/domain/ActualRepPrCalculator.kt:12-15`, `main/ui/screens/analytics/ProgressScreen.kt:482,502` | "top set 140 × 1" står ved siden af e1RM 180,0 fra 160 × 5; en let single kan blive periodens "top set" | `test/domain/ActualRepPrCalculatorTest.kt:17-21` (låser reglen) | Omdøb linjen, eller vælg top-set på e1RM som trenden | Påvist |
| DATA-11 | P2 | `main/ui/screens/analytics/AiExportDataLoader.kt:191-194`, `main/domain/ai/AiReportEngine.kt:138` | 1-uges eksport trækker 4 ugers trend, men overskriften siger "this window" → en flad uge kan læses som fremgang | ingen | Filtrér trendpunkter til `>= range.first`, eller omdøb vinduet | Påvist |
| DATA-12 | P2 | `main/ui/screens/analytics/AiExportDataLoader.kt:74`, `main/domain/ai/AiReportEngine.kt:244-254` | 4W-eksport starter midt i en 8-dages rotation → første række har 4/8 dages sæt mod et fuldt target; appen viser ~100 % samme sted | ingen | Hent volumen fra rotationens start, eller skalér target til de dækkede dage | Påvist (aritmetik); hyppighed `[SKØN]` |
| DATA-13 | P2 | `main/ui/screens/analytics/AiExportViewModel.kt:577-579,602-607` | AI-patch "3 → 5 sæt" eller swap skriver kun `exercise_slots`; en åben session viser stadig 3 sæt / gammel øvelse | `test/ui/screens/analytics/AiExportViewModelTest.kt:796,847` (kun slot) | Day-scoped opdatering af `planned_exercises` for åbne rækker | Påvist |
| DATA-14 | P3 | `main/ui/screens/analytics/AiExportViewModel.kt:300-308`, `main/domain/ai/AiReportEngine.kt:172` | Eksport lige efter midnat bruger systemets dato, ikke `state.today` → forkert "in progress"-uge | `test/domain/ai/AiReportEngineTest.kt:956` | Send `today = state.today` | Påvist |
| DATA-15 | P3 | `main/domain/ai/AiReportEngine.kt:715-722` | 8-dages rotation over 29 dage kan give "5/4" rotationer med sessioner | `test/domain/ai/AiReportEngineTest.kt:921,938` | Udled nævneren af samme `RotationSlicer` som rækkerne | Påvist |
| DATA-16 | P3 | `main/ui/screens/analytics/AiExportDataLoader.kt:79,83,206` | Frekvensens første uge pad'es fra mandag, men data hentes fra `frequencyStart` (fx onsdag) → 1-2 færre sessioner og flere hviledage | ingen | Forespørg fra samme mandag som padningen | Påvist |
| DATA-17 | P3 | `main/domain/ai/AiPatchValidator.kt:90`, `main/ui/screens/analytics/AiExportViewModel.kt:590-596` | Preview viser "90 → 95", men Today skifter 100 → 95, fordi `nextSessionTarget` har forrang og ikke indgår i "før" | `test/domain/ai/AiPatchValidatorTest.kt:99,149` | Tag next-target-felterne med i `ValidationContext` | Påvist (feltvalg) |
| DATA-18 | P3 | `main/data/repository/AnalyticsRepository.kt:169-175`, `main/data/local/AnalyticsDao.kt:389` | 100 × 15 giver e1RM 163,7 i relativ-styrke-grafen, men kasseres af de andre flader (loft 12) | ingen | Filtrér med `isReliableSet`, eller dokumentér afvigelsen | Påvist; kommentaren siger "owner's call" |
| DATA-19 | P3 | `main/data/local/migrations/Migration_39_40.kt:220-223` | 40→41 genkører 39→40; i dag no-op pga. guards, men farlig hvis 39→40 ændres | `androidTest/data/local/MigrationTest.kt:44-48` | Tom `migrate` med kommentar om versionsløft | Påvist |
| DATA-20 | P3 | `main/ui/screens/training/log/WorkoutSessionViewModel.kt:88-104,529`, `main/domain/AnalyticsCalculator.kt:180` | ViewModel og domæne bruger systemuret i stedet for `TimeSource`; 6-timers-genopretning og sessionslængde kan ikke styres i test | `test/ui/screens/training/log/WorkoutSessionPageTest.kt:103` stuber datoer | Injicér `TimeSource` og send `today`/`now` som parametre | Påvist |
| STATE-01 | P1 | `main/ui/screens/training/log/WorkoutSessionToggle.kt:307-309`, `main/ui/screens/training/log/WorkoutSessionViewModel.kt:399-407` (kanalen vises `:199`) | DB-skrivning fejler → sættet står logget i state, fejlen sluges; ved reload forsvinder fluebenet uden besked, og finish kan gemme færre sæt | ingen (`dbSyncError` findes ikke i tests) | `_dbSyncError.trySend("Set not saved — try again")` og lad fejlen boble | Påvist (kode); reload-forløb `[SKØN]` |
| STATE-02 | P2 | `main/ui/screens/training/program/create/ProgramBuilderViewModel.kt:1019-1022`, `ProgramBuilderScreen.kt:119-122,183`, `main/nav/TrainingProgramNavHost.kt:103` | Ret reps og tryk tilbage inden 1,5 s: `flushPendingSave` starter i `viewModelScope`, `popBackStack` clearer VM'en, `withContext(io)` kastes væk | ingen | `NonCancellable`/app-scope, og vis fejl hvis flushen fejler | `[SKØN]` (mekanisme Påvist, timing ej) |
| STATE-03 | P2 | `main/domain/TimerManager.kt:64-72`, `main/services/WorkoutTimerService.kt:190-199`, `main/ui/screens/training/log/WorkoutSessionViewModel.kt:338-343` | Procesdræbt under hvil → `isRunning=true` gendannes, men intet ticker; baren står stille, intet bip, ingen "Rest over" | `test/domain/TimerManagerTest.kt:89-102` (kun state) | Genstart `WorkoutTimerService`, når en gyldig deadline gendannes, eller drev tick fra UI'et | Påvist (kode); runtime `[UMÅLT]` |
| STATE-04 | P2 | `main/nav/IronLogScaffold.kt:112-114`, `main/services/WorkoutTimerService.kt:179-183,174-178` | Skip stopper nedtællingen, men ikke servicen → notifikationen bliver; "+30s" på den kan genstarte et aflyst hvil | ingen | Send `ACTION_SKIP` fra UI'et, som finish-vejen gør | Påvist (kode); notifikation `[UMÅLT]` |
| STATE-05 | P2 | `app/src/main/AndroidManifest.xml:6`; grep: 0 `RequestPermission` i `app/src/main` | Android 13+: notifikationstilladelse er nægtet som standard; rest-notifikationen vises ikke, og bip er default fra | ingen | Bed om tilladelsen ved første `startRestTimer`, med forklaring ved afvisning | Påvist at der ikke spørges; effekt `[SKØN]` |
| STATE-06 | P3 | `main/ui/screens/training/log/WorkoutSessionState.kt:177,224-231`, `WorkoutSessionViewModel.kt:88-104` | Procesdød under logning af en tidligere dag eller et tastet tal → app åbner på i dag uden input | ingen | `SavedStateHandle` for `currentPageDate` og `activeInput` | Påvist (kode); procesdød `[UMÅLT]` |
| STATE-07 | P3 | `main/ui/screens/analytics/AiExportViewModel.kt:291-296,319-321` | Periodeskift: den annullerede jobs `finally` slår `isGenerating` fra → del-knappen er aktiv med forrige periodes prompt | ingen | Sæt kun flaget fra den aktuelle job | `[SKØN]` |
| STATE-08 | P3 | `main/ui/screens/training/log/WorkoutSessionViewModel.kt:1584-1586`, `WorkoutSessionToggle.kt:156-157,192` | `invalidateCache` rydder deferred backoff-map, mens køede toggles stadig bruger den → tabt target eller usynligt indsat sæt | ingen | Dræn køen før rydning, eller afvis rydning mens deferreds findes | `[SKØN]` |
| STATE-09 | P3 | `main/data/backup/BackupScreen.kt:130-131` | Valgt restore-fil fortabes ved rotation; dialogen forsvinder uden besked | ingen | `rememberSaveable` eller læg valget i ViewModel'en | Påvist |
| STATE-10 | P2 | `main/ui/screens/training/log/WorkoutCalendarScreen.kt:262-269,291,313-316` | Øvelsesark åbent i "add"-mode, rotation → mode/mål er nul; "Add" rammer `NEW_SESSION` med `exercisePickerTargetDate = null` og gør intet | `test/ui/screens/training/log/WorkoutCalendarPickerWriteTest.kt:11-28` (kun ren funktion) | Gør mode/mål saveable, eller luk arket ved genskabelse | Påvist |
| STATE-11 | P3 | `main/ui/screens/training/log/WorkoutSessionScreen.kt:122-126`, `WorkoutCalendarScreen.kt:245` | Nabo-side brænder sit seed af, mens `expandedStates` ikke er tømt → efter settle står siden med alle kort lukket | `test/ui/screens/training/log/WorkoutSessionExpansionTest.kt:46` | Seed efter `expandedStates.clear()`, eller markér kun seed når den faktisk udføres | `[SKØN]` (pager-timing) |
| CACHE-01 | P2 | `main/ui/screens/training/log/PageSupportCaches.kt:42,51-65`, `WorkoutPageLoader.kt:79-88`, `main/ui/screens/training/exercises/library/EditExerciseViewModel.kt:257` | Omdøb "Bænkpres" → log-skærmen viser det gamle navn på sæt-rækker indtil procesdød | ingen | `invalidateTemplate(id)` ved gem, eller TTL/version | Påvist |
| BUG-01 | P2 | `main/ui/screens/training/log/WorkoutSetRowComponents.kt:471-473,490-492`, `main/ui/screens/training/log/WorkoutSessionSets.kt:57-67` | Langt tryk uden træk på KG/REPS/RPE committer placeholder-værdien og gør et auto-sæt manuelt | `test/ui/components/CustomNumpadTest.kt:523,562` (kun cancel/complete) | Commit kun når `lastStep != 0` | Påvist (kodevej); DB-effekt ikke kørt |
| BUG-02 | P2 | `main/ui/screens/training/volume/CycleStrip.kt:92-100`, `main/ui/screens/training/volume/VolumeCockpitScreen.kt:202,209` | Lodret scroll, der starter på strippen, bliver consumed → listen scroller ikke, og ugen skifter | 4 CycleStrip-tests, ingen lodret drag | `detectHorizontalDragGestures`/`awaitHorizontalTouchSlopOrCancellation` | Påvist (kodevej); enhed `[UMÅLT]` |
| BUG-03 | P2 | `main/ui/screens/training/log/ExerciseGridCard.kt:222`, `main/ui/theme/Theme.kt:312,238-239,181-182` | fontScale ≥ ~1,4 klipper target-linjen i det 64dp høje kort; ved 2,0 er næsten hele linjen væk | goldens kører 1,0/1,3 | `heightIn(min = …)` eller skjul linjen over 1,3 | Påvist (lineHeight-regning) |
| BUG-04 | P3 | `main/ui/screens/training/program/create/TrainingProgramListScreen.kt:692,718`, `ProgramBuilderHeader.kt:234` | fontScale 2,0 klipper "Active"/"Inactive" og "ACC · week" i 28/32dp-piller | goldens 1,3 | `heightIn(min = …)` | Påvist |
| BUG-05 | P3 | `main/ui/screens/analytics/AiExportScreen.kt:157-164` | Meget stor prompt → `startActivity` fejler, `runCatching` sluger fejlen; intet deles og intet siges | ingen | Del som fil via FileProvider, og rapportér fejlen | `[SKØN]`/`[UMÅLT]` størrelse |
| PERF-01 | P3 | `main/ui/screens/training/log/WorkoutSetRowComponents.kt:398,146`, `ExerciseGridCard.kt:132` | ~4 collectors pr. sæt → ~96 recompositions pr. tastetryk | ingen måling | Collect én gang pr. kort og send `isActive`/værdi ned | `[UMÅLT]` |
| SEC-01 | P2 | `app/src/main/AndroidManifest.xml:12`, `app/src/main/res/xml/data_extraction_rules.xml:3-9`, `backup_rules.xml:3-4` | Cloud-backup/device-transfer omfatter Room-DB og DataStore med `sleepQuality`, `lifeStress`, `bodyweightKg`; gendannes uden appens validering eller pre-restore-kopi | ingen | `allowBackup="false"`, eller ekskludér `database` og behold kun det ønskede | Påvist (reglerne); upload `[SKØN]` |
| SEC-02 | P2 | `app/build.gradle.kts:102`, `gradle/libs.versions.toml:41,92` | Ubrugt `firebase-ai` tilføjer `INTERNET` og `FirebaseInitProvider` ved hver opstart | 0 referencer i `app/src` | Fjern afhængigheden og bekræft i merged manifest | Påvist |
| SEC-03 | P3 | `app/src/main/res/xml/file_paths.xml:4-9` | FileProvider deler hele `files/` (inkl. DataStore og pre-restore) og `cache/`; kun CSV'en i cache bruges | ingen | Begræns til `cache/exports/`, fjern `external-*` | `[SKØN]` |
| HYG-01 | P3 | `main/data/repository/AnalyticsRepository.kt:415-417`, `main/data/local/WorkoutDao.kt:662`, `test/data/repository/AnalyticsRepositoryTest.kt:59-144`, `test/data/local/WorkoutDaoTest.kt:123` | Test-only PR-API'er; `getActualPR` er beholdt for testene, men testnavnet påstår 2-5 reps, koden bruger 2-12, og API'et er en fjerde PR-definition, hvis det genbruges | som anført | Omdøb testen, markér API'erne test-only, eller fjern dem hvis ejeren ikke vil beholde dem | Påvist |
| HYG-02 | P3 | `main/data/local/migrations/Migration_36_37.kt:32`, `Migration_34_35.kt:126`, genereret `app/build/generated/ksp/debug/kotlin/com/example/mymenuapp/data/local/AppDatabase_Impl.kt:95` | Kommentarerne siger, at Room aldrig slår FK til; `onOpen` gør det. Om den er slået til under selve migrationen afhænger af åbningsrækkefølgen, men kommentarens begrundelse er forkert og kan snyde næste migration | ingen | Ret kommentarerne, og tilføj en test der viser FK-state under migration | Påvist |
| HYG-03 | P3 | `app/build.gradle.kts:42` | Release er usigneret og uden R8/shrink | ingen | Beslut og dokumentér: kun debug til ejeren, eller signing + minify | Påvist |
| HYG-04 | P3 | `main/data/repository/MockRepository.kt`, `main/data/local/MockDao.kt`, `main/di/DatabaseModule.kt:57` | `MockDataRepository` har ingen forbrugere | ingen | Slet repository, DAO og mock-tabel | Påvist |
| HYG-05 | P3 | `main/ui/screens/training/log/WorkoutSessionViewModel.kt:88-104` | 1.648 linjer og 15 afhængigheder blander sideindlæsning, input, toggle, finish og eksport; STATE-01 viser, hvor let fejlkanalen overses | ingen | Del efter køreplan, før næste ændring i log-flowet | Påvist (filstørrelse/constructor) |
| TEST-01 | P1 | `androidTest/data/local/MigrationTest.kt:22,238-274`, `app/build.gradle.kts:119` | Eneste migrationstest er instrumenteret (kører ikke) og seeder kun `exercises`; 39→41-assertion på `sqlite_sequence = 158` kan ikke holde — målt til 7 efter DROP+RENAME i SQLite 3.49.1 | er testen | Flyt til JVM/Robolectric, seed workout + planned_exercise + sæt, ret/erstat seq-assertion | Påvist (kode+SQLite); kørsel `[UMÅLT]` |
| TEST-02 | P2 | `test/ui/screens/training/log/WorkoutSessionPageTest.kt:362-367`, `main/domain/ProgressionEngine.kt:289`, `main/ui/screens/training/log/WorkoutPageBuilders.kt:155` | Testen bruger `calculatePreviewBackoffs` som oracle → en mutation i engine ændrer begge sider; RPE sammenlignes ikke | er testen | Assert literaler (fx 92,5 kg / 7f), og sammenlign både vægt og RPE | Påvist |
| TEST-03 | P2 | `test/data/local/WorkoutDaoTest.kt:102`, `main/data/local/WorkoutDao.kt:588` | `NO_WORKOUT` gør exclude-filteret til en no-op → mutation i `pe.workoutId != :excludeWorkoutId` forbliver grøn | er testen | To-workout-test: gammel 130 kg, aktuel 140 kg, assert 130 | Påvist |
| TEST-04 | P2 | `main/data/repository/AnalyticsRepository.kt:274-279`, `test/ui/screens/training/volume/VolumeCockpitViewModelTest.kt:220` | `getMuscleVolume`s hard-set-optælling er aldrig kørt mod RPE 6,5/8/null; ViewModel-testene stuber den | stub | Repository-test med tre sæt og CORE-fallback | Påvist |
| TEST-05 | P2 | `main/data/local/WorkoutDao.kt:85,609`; ingen `WorkoutRepositoryTest` | `getPreviousCompletedVolumeForDay`/`Duration` er utestet; mutation i `isCompleted = 1` eller `IS NOT NULL` er usynlig | ingen | DAO-test med gennemført, planlagt og gennemført session | Påvist |
| TEST-06 | P2 | `main/ui/screens/training/log/WorkoutSessionViewModel.kt:527-535`, `test/ui/screens/training/log/WorkoutSessionPageTest.kt:103` | Alle tre VM-tests stuber `getSessionStart()` til `flowOf(null)`; 6-timers/genopretningsblokken er død i test | stub | Test med `now - 1h`, `now - 7h` og gammel dato | Påvist |
| TEST-07 | P2 | `test/data/repository/ProgramRepositoryTest.kt:38-40`, `test/data/repository/LoggingRepositoryTest.kt:51-55` | `withTransaction` stubbes til at kalde blokken → fjernelse af transaktionen er usynlig | stub | In-memory DB med fejl efter første insert, eller `writesOutside`-mønster | Påvist |
| TEST-08 | P3 | `main/ui/screens/training/program/create/TrainingProgramListViewModel.kt:112-115` | Slet-aktiv-program-guarden og fejlvejen er utestet | ingen | To tests: aktiv → `ShowError` + 0 sletninger; fejl → `ShowError` | Påvist |
| TEST-09 | P3 | `main/data/local/WorkoutDao.kt:404-418` | Sæt-renumbering efter sletning er utestet | ingen | DAO-test: sæt 1-3, slet 1, assert `[1,2]` | Påvist |
| TEST-10 | P3 | `main/data/local/ExerciseDao.kt:25,29` | "Sidste præstation" (`MAX(createdAt)`, `pe.isDeleted = 0`) er kun testet som formatering | `test/ui/components/LastPerformanceLabelTest.kt:31` | DAO-test med omvendt rækkefølge og slettet øvelse | Påvist |
| TEST-11 | P3 | `main/data/local/AnalyticsDao.kt:153` | Rotationens programfilter er utestet; ViewModel-testen stuber listen | `test/ui/screens/training/volume/VolumeCockpitViewModelTest.kt:218` | DAO-test med to programmer og samme dag | Påvist |
| TEST-12 | P3 | `test/domain/TimerManagerTest.kt:89-102` | Gendannelsen asserterer state/deadline, ikke at nedtællingen faktisk fortsætter | er testen | Service- eller tick-test efter gendannelse | Påvist |

---

## 4. Forenklinger

1. **Ryd op i de test-only PR-API'er.** `getActualPR`, `getActualPRWithFallback` og `getBlockPRForExercise` har ingen produktionskald; `getActualPR` er eksplicit beholdt for testene. Omdøb testen (2-5 → 2-12), markér API'erne som test-only, eller fjern dem hvis ejeren ikke længere vil have dem. Det fjerner en fjerde PR-definition fra næste ændring (HYG-01).
2. **Fjern `MockDataRepository`/`MockDataDao`.** Ingen forbrugere; kun DI-registrering og en tabel, der alligevel ikke vises. Det er den eneste “lag”-forenkling, der er sikkert bevist død (HYG-04).
3. **Erstat `templates`-cachen med en invalideringsvej.** Cachen duplikerer Room og har ingen ejer, der rydder den. Enten `invalidateTemplate(id)` fra `EditExerciseViewModel`, eller en `Flow`-baseret opslagning. De øvrige fire caches har en fungerende eviction og bør blive.
4. **Fjern `firebase-ai`.** Den er ubrugt og ændrer manifestet. Det er en one-line forenkling med sikkerhedsgevinst (SEC-02).
5. **Behold `WorkoutPageLoader`-interfacet.** Det er den eneste test-søm i projektet og gør log-skærmen testbar; at flette det ind i ViewModel'en ville gøre testene dyrere, ikke enklere.

---

## 5. Handlingsplan

**P1 — før næste runde:**

1. **DATA-01:** Guard `LocalDate.parse` i `UserPreferencesRepository.kt:114` og `:176`, og validér `startDate` i `importDecoded` før `writePreRestoreCopy`/`restore`. Tilføj en test med `"2026-02-30"` og assert at databasen er urørt.
2. **STATE-01:** Send fejlen videre fra `WorkoutSessionToggle.kt:307-309` til `_dbSyncError`, så den samme snackbar som de øvrige skriveveje vises. Test: `dbSyncError` skal have en emission ved fejl.
3. **TEST-01:** Flyt migrationstesten til `app/src/test` (Robolectric), seed workout + planned_exercise + sæt, og ret `sqlite_sequence`-assertionen. Kør 33→41 og 39→41 i porten.

**P2 — næste bølge (korrekthed og data):**

4. **DATA-02:** Wrap `buildPayload()` i `db.withTransaction`, så backup er ét snapshot.
5. **DATA-03:** Flyt præference-importen før DB-transaktionen, eller rapportér delvis succes.
6. **DATA-04:** Validér `dbVersion`-nedre grænse, referencer og negative id'er; brug `defer_foreign_keys` i stedet for at slå FK fra på forbindelsen.
7. **DATA-05:** Giv log-badge, historik og Analytics samme session-population (`pw.isCompleted = 1` med legacy-undtagelse).
8. **STATE-03/04/05:** Genstart servicen ved gendannet deadline; send `ACTION_SKIP` fra UI'et; bed om `POST_NOTIFICATIONS` ved første timer.
9. **CACHE-01:** Invalidér `templates` ved øvelsesredigering.
10. **BUG-01/02/03:** Commit kun ved faktisk træk; brug horisontal drag i `CycleStrip`; `heightIn` på det sammenklappede kort.
11. **DATA-11/12/13:** Trendvindue, rotationens første række og AI-patch mod åbne sessioner.

**Derefter test-huller:**

12. **TEST-02:** Literal-assertions for back-off-vægt og -RPE.
13. **TEST-03/04/05:** DAO/repository-tests for PR-udelukkelse, hard sets og forrige session.
14. **TEST-06/07:** Session-start-genopretning og transaktionsgrænser.
15. **TEST-08..11:** Guard-, renumbering-, last-performance- og rotationsfilter-tests.

**Til sidst ydelse og hygiejne:**

16. **PERF-01:** Mål frame-tid ved tastetryk, før collector-refaktoren.
17. **SEC-01:** Beslut `allowBackup` (og dokumentér hvorfor).
18. **SEC-02:** Fjern `firebase-ai`.
19. **HYG-01/02/03/04:** Ryd op i de test-only PR-API'er, slet mock-laget, ret FK-kommentarerne, og beslut release-konfigurationen.
20. **DATA-06..10, DATA-14..20:** Default-RPE, 4W-vinduet, RPE-clamp, tusindseparator, top-set-label, AI-detaljer og `TimeSource`.

---

*Reviewet er læsende. Ingen filer, tests eller app-tilstande er ændret ud over denne rapport.*
