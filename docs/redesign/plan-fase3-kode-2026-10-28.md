# Fase 3 — kode og data (2026-10-28)

Målt 2026-10-28 på `HEAD 33a2a904` (+ Orkestratorens ucommittede port-fix). Kilder: `fundregister-2026-10-28.md:63-109`, `plan-fase2-2026-10-28.md:44-80`, `owner_decisions.md:95-101`. Telefonposter: `plan-fase3-telefon-2026-10-28.md`. Alle `fil:linje` nedenfor er slået op i denne session, ikke kopieret.

## 1. Status (målt med grep)

| Post | Status nu | Bevis |
|---|---|---|
| P3-bunken (26 rækker, `review-kode-verifikation-2026-10-28.md`) | **6 rettet i fase 2**, 14 stadig sande, 4 ejerdefinition, 1 `[UMÅLT]`, 1 beholdt | rækkerne nedenfor |
| DATA-09/15/19, BUG-04, TEST-08/12 | rettet | `ui/components/Formatters.kt:21-22`; `AiReportEngine.kt:715-722`; `Migration_39_40.kt:242-245`; `TrainingProgramListScreen.kt:692,705`; `TrainingProgramListViewModelTest.kt:160-181`; `TimerManagerTest.kt:183` |
| DATA-16 uge-padding | sand | data fra `AiExportDataLoader.kt:81,85`, spand pad'es fra mandag `:208` |
| DATA-17 patch-preview | sand | `AiPatchValidator.kt:90` (`planned/slot`) mod Today `ExerciseGridCard.kt:145` (`nextSessionTargetWeight`) |
| DATA-08 RPE-loft i log | sand | `WorkoutSessionInput.kt:65-71` (ingen clamp); kun UI-loft `WorkoutSetRowComponents.kt:457` |
| DATA-20 + STATE-06 | sand | `WorkoutSessionViewModel.kt:88,529` (ingen `TimeSource`/`SavedStateHandle`) |
| STATE-09 restore-dialog | sand | `data/backup/BackupScreen.kt:159-160` (`remember`) |
| STATE-11 seed-rækkefølge | sand | `WorkoutSessionScreen.kt:121-125` |
| BUG-05 share-fejl | sand | `AiExportScreen.kt:163` (`runCatching` uden fejl-gren) |
| HYG-02 FK-kommentar | `[UMÅLT]` | `Migration_36_37.kt:32` mod Room-genereret open-delegate |
| HYG-03 release | sand | `app/build.gradle.kts:45`; 0 `signingConfig` |
| HYG-04 Mock* | sand | `DatabaseModule.kt:57`, `MockDao.kt:12`; 0 kaldere |
| TEST-09/10/11 | sand | `WorkoutDao.kt:142`; `ExerciseDao.kt:50`; `AnalyticsDao.kt:153,158`; 0 testkald |
| HYG-01/05 + DATA-10/18 | ejerbeslutning | `AnalyticsRepository.kt:174-175,426-428`; 1679 linjer (#78) |
| `autoSyncTargets` | parkeret | `ProgramDomain.kt:23-24`; `ProgramDao.kt:315-316` (0 kaldere) |
| GRID | 2 huller | `gradle/design-rules.gradle.kts:145` (kun `src/main`), `:101` mangler i `verifyDesign` (`app/build.gradle.kts:141`) |
| `DESIGN.md` | 3 linjer peger forkert | `:203` (indikator findes: `IronLogScaffold.kt:587-589`), `:247` (`CustomNumpad` bruger ikke `IronLogCellValue`; reelt `WorkoutSetRowComponents.kt:594-595`), `:210` (`Theme.kt:428-455`) |
| 650-no-op | 12 af 31 | `Theme.kt:195,256-257` (labelSmall/labelMedium/displaySmall er 650) |
| 90-dages lookback | sand | `VolumeCockpitViewModel.kt:217` |
| Næste-pas-række | sand | `AiExportDataLoader.kt:290-294` (vinduesafgrænset `history`) |
| Notice-snackbar | sand i kode | `EditExerciseScreen.kt:128-133` (consume først efter `showSnackbar` vender tilbage) |
| RPE adherence + opvarmning | **falsk præmis** | 0 hits på `isWarmup` i `app/src`; sæt har ingen opvarmningsmarkering |
| LedgerRow over-mål | rettet | `LedgerRowView.kt:149` (`signalPalette`) |

## 2. Bølger og trin (efter afhængigheder)

### Bølge 0 — måleinstrumentet

**T1 — GRID-gaten måler også tests og kører sin egen self-test**
**Artefakt:** `gradle/design-rules.gradle.kts` (test-rod + `verifyDesign`), `app/build.gradle.kts:141`, `gradle/design-rules-grid-baseline.txt`.
**Accept:** `13.dp` indsat i en fil under `app/src/test/**/screenshots/` → `./gradlew designRules` fejler med fil:linje; fjernet → grøn; `./gradlew verifyDesign --dry-run` lister `designRulesRatchetSelfTest`; 0 eksisterende loft hævet.
**Afhængigheder:** ingen — første spor; T5 og T8 måles af den.
**Risiko:** nye testfiler har loft 0 → rød gate uden kodefejl; hits optælles og baselines i samme commit med `[AUTO-BESLUTTET — kræver ejer-review]`.

### Bølge 1 — fire parallelle spor (disjunkte filer)

**T2 — eksportens tal skal matche Today (DATA-16, DATA-17, næste-pas)**
**Artefakt:** `AiExportDataLoader.kt`, `AiPatchValidator.kt`, `AiExportDataLoaderTest.kt`, `AiPatchValidatorTest.kt`.
**Accept:** vindue der starter onsdag → første ugespand = 7 dage (i dag 5); `nextSessionTargetWeight ≠ slot.targetWeight` → preview viser Today-tallet; sidste planlagte pas 200 dage tilbage → næste-pas-rækken findes; mutation i hver gren giver præcis 1 rød.
**Afhængigheder:** ingen; parallelt med T3-T6.
**Risiko:** ændrede tal i AI-rapporten; `AiReportEngineTest`-fixtures kan låse de gamle spand-tal.

**T3 — loggens RPE-loft og auto-udvidelse (DATA-08, STATE-11)**
**Artefakt:** `WorkoutSessionInput.kt`, `WorkoutSessionScreen.kt` + tests.
**Accept:** RPE over 10 afvises/clampes før `updateSetAtomically` → DB-rækken står ≤ 10, og uden guard er testen rød; forudfyldt `expandedStates` + ny dato → præcis én auto-udvidelse.
**Afhængigheder:** ingen; T7 venter på T3 (samme VM-filer).
**Risiko:** guarden må kun ramme skrivestien, ikke ændre allerede gemte rækker; flyttet `seededDate` kan give dobbelt-udvidelse.

**T4 — skærmtilstand overlever genskabelse (STATE-09, BUG-05, snackbar)**
**Artefakt:** `data/backup/BackupScreen.kt`, `AiExportScreen.kt`, `EditExerciseScreen.kt` + tests.
**Accept:** recreate-test beholder restore-dialogen; fejlende `startActivity` giver synlig fejl (stub-context); recreate under notice-snackbar viser den én gang.
**Afhængigheder:** ingen; tre filer uden fælles fil med T2/T5/T6.
**Risiko:** recreate-test i Robolectric kan ikke genskabe snackbar-tilstand → posten bliver `[UMÅLT]` og flyttes til telefon-planen.

**T5 — taltavlens no-ops og for kort vindue (650-no-op, lookback)**
**Artefakt:** de 12 call-sites (`VolumeCockpitScreen.kt:370,531,586,600`; `VolumeCockpitPanels.kt:235,353`; `LedgerRowView.kt:127`; `CycleStrip.kt:214`; `ExerciseGridCard.kt:612`; `ProgramBuilderGridAndSheets.kt:282`; `LogBodyweightSheet.kt:147,185`), `VolumeCockpitViewModel.kt:217` + tests.
**Accept:** `grep -c 'copy(fontWeight = FontWeight(650))'` = 31 → 19 og **0 ændrede goldens** (beviser no-op); lookback-test med 14-dages rotation og 100 dages data er rød ved 90 og grøn ved 126.
**Afhængigheder:** T1 (målingen); parallelt med T2/T3/T4/T6.
**Risiko:** 126 dages vindue ændrer cockpit-tal → `volume-*`-goldens kan ændre sig; det er adfærd og kræver #28-post før optagelse.

**T6 — datalaget får de tre manglende tests (TEST-09/10/11)**
**Artefakt:** `WorkoutDaoTest.kt`, `ExerciseDaoTest.kt` (ny), `AnalyticsDaoTest.kt`.
**Accept:** mutation i `renumberSetsForExercise` (`WorkoutDao.kt:142`), `getAllExercisesWithLastPerformance` (`ExerciseDao.kt:50`) og `pw.programId`-filtret (`AnalyticsDao.kt:153`) giver præcis 1 rød test hver; uændret kode = grøn.
**Afhængigheder:** ingen; testfiler disjunkte fra T2-T5.
**Risiko:** in-memory Room + FK-rækkefølge; programfiltret kræver seed med to programmer, ellers tester den intet.

### Bølge 2 — efter log-sporet

**T7 — tiden injiceres i log-VM'en (DATA-20)**
**Artefakt:** `WorkoutSessionViewModel.kt`, `di/`-modul, `WorkoutSessionViewModelTest.kt`.
**Accept:** fake `TimeSource` der krydser midnat → 6-timers-check og varighed bruger injiceret tid; uden injektion er testen rød.
**Afhængigheder:** efter T3 (samme VM-filer).
**Risiko:** 15-params-constructoren rammer alle log-tests; en default-parameter skjuler manglende produktion-injektion.

### Bølge 3 — dokumentation og oprydning

**T8 — `DESIGN.md` peger på koden (3 linjer)**
**Artefakt:** `DESIGN.md:203,210,247`.
**Accept:** `:203`-sætningen er væk (indikator findes `IronLogScaffold.kt:587-589`); `:247` nævner kun `WorkoutSetRowComponents.kt:594-595`; `:210` peger på `Theme.kt:428-455`; hver reference er grep-verificeret mod sit symbol.
**Afhængigheder:** efter T5 (samme tema).
**Risiko:** `checkDesignSync` i `verifyDesign` kan afvise redigerede linjer; kør den før commit.

**T9 — de gamle kandidater får en dom (#73)**
**Artefakt:** `docs/redesign/implementation_log.md`, `docs/redesign/fundregister-2026-10-28.md`, `docs/*/implementation_log.md`.
**Accept:** alle 80 `KANDIDAT`-linjer har en dom; `Select-String '\[ÅBEN'` (50 i dag) giver 0 linjer uden reference til T1-T10, telefon-planen eller en ejerbeslutning.
**Afhængigheder:** sidst i sin bølge, efter T1-T8 har afgjort deres poster.
**Risiko:** en linje lukkes på forkert grundlag; hver `[LUKKET]` skal citere commit eller måling.

**T10 — død kode og parkeret kolonne (HYG-02, HYG-04)**
**Artefakt:** `MockDao.kt`, `MockRepository.kt`, `DatabaseModule.kt:57`, `AppDatabase.kt:68`, `ProgramDao.kt:315-316`, `Migration_36_37.kt:32`.
**Accept:** `grep -rn 'MockDataRepository|MockDataDao|updateAutoSyncToggleDirect' app/src` = 0 og Hilt-grafen bygger; FK-kommentaren er rettet efter målt `foreign_keys = ON` i `app/build/generated`, eller posten er lukket som falsk.
**Afhængigheder:** efter T9 (dokumenterer lukningerne).
**Risiko:** kolonne, VM-felt og `autoSyncTargets`-tests bliver stående (parkeret) — kun den kaldefri DAO-metode fjernes, ellers rører vi skemaet.

## 3. Fravalg

- `autoSyncTargets`: kolonne, VM-felt, tests og migration står urørt til migrationsvinduet (ejerbeslutning 2026-10-28: ingen migration nu). Kun den kaldefri DAO-metode fjernes i T10.
- HYG-05 (1679-linjers VM, 15 parametre): deles ikke i denne runde — #78 forbyder ViewModel-deling som sidegevinst.
- HYG-03 release-signering: kræver ejerens keystore, ikke en app-fejl.
- HYG-01 `getActualPR`: beholdt for sine tests (dokumenteret 2026-08-13, `AnalyticsRepository.kt:426-428`).
- DATA-10/DATA-18: produktdefinition (min-reps-PR; relativ styrke uden reps-loft, "owner's call").
- Telefonposter: rigtig AI-rapport, dobbelt bund-inset, timer-bredde, R4:DS-009b/B7-18 → `plan-fase3-telefon-2026-10-28.md`.
- RPE adherence/opvarmning: falsk præmis — skemaet har ingen opvarmningsmarkering.
- `labelSmall` på PostSessionFlash: `DESIGN.md:243` tillader både `labelMedium` og `labelSmall`; ingen ændring.

## 4. Status 2026-10-28 (Orkestratoren)

- [LUKKET 2026-10-28 — `885f1917`] T1 GRID-gaten scanner nu `app/src/test/**/screenshots/` og `designRulesRatchetSelfTest` er wired i `verifyDesign`.
- [LUKKET 2026-10-28 — `d7f136a3`, `0416188d`] T2 eksportens tal (7-dages spand, Today-tal i preview, næste-pas uden 120-dages loft).
- [LUKKET 2026-10-28 — `905a33fa`] T3 RPE-loft på skrivestien + én auto-udvidelse.
- [LUKKET 2026-10-28 — `f2327ede`] T4 recreate beholder dialoger, synlig share-fejl, notice én gang.
- [LUKKET 2026-10-28 — `10c53451`] T6 tre DAO-tests med mutationsbevis.
- [LUKKET 2026-10-29 — `e2f9140f`] T5 12 no-op 650 fjernet (31 -> 19) + lookback 126 dage.
- [LUKKET 2026-10-29 — `c6e7f164`] T7 `TimeSource` i log-VM'en (midnat krydses deterministisk).
- [LUKKET 2026-10-29 — `ade4bae1`] T8 `DESIGN.md` peger på koden (3 linjer) + `PROJEKTKORT` verifyDesign.
- [LUKKET 2026-10-29 — `aea7e954`] T10 død Mock-kode + `updateAutoSyncToggleDirect` fjernet; FK-kommentar rettet.
- [LUKKET 2026-10-29 — `0d05126b`] Kandidat-lukning: CSV-adherence-filter, "no working sets", 8.-dags-afvisning, gemt samtykke-handling, `DESIGN.md:241`.
- [LUKKET 2026-10-29 — `0c7700af`] Eksportens og kopi-arkets dato beregnes ved brug (ejerbeslutning).
- [LUKKET 2026-10-29 — `70741e8a`] #38: edit-handler er krævet parameter; nav-handleren deles med testen.
- [LUKKET 2026-10-29 — `fd3a4140`] Firebase fjernet (deps + version); INTERNET forsvinder med AAR-manifestet.
- [LUKKET 2026-10-29 — `7e31c96d` + `0bd8167b`] Log-skærmens dato overlever process death og rulles ikke tilbage ved første settle.
- [LUKKET 2026-10-29 — `a3aa7ae2`] Progress PR-mærke som 12-takket burst; caption forbliver sand.
- [LUKKET 2026-10-29 — `cbe4a97a`] Ark/vælger: flueben 12dp (DESIGN.md:290 + #24); valgt flade var korrekt.
- [ÅBEN 2026-10-29] L57 (session metrics, timer "Open set", numpad-feltvælger), L62 ("Rest"-label + bundbar), L56 (inline PR-mærke; kræver PR-flag) — ikke startet.
- [LUKKET 2026-10-29 — OOM var én test, ikke suitens størrelse] `AiExportViewModelTest` kaldte rigtig `FileProvider.getUriForFile` på relaxed `Context`-mock; XML-løkken nåede aldrig END_DOCUMENT. Stubbet; port 1943/0.

## 5. Næste handling

Opret `bash tools/new-worktree.sh p3-grid` (gren `agents/p3-grid` fra `redesign`), brief til Flash efter `SKABELONER.md` §1 med T1's fire felter, og start T2-T6 som fem parallelle worktrees, når T1 er grøn.
