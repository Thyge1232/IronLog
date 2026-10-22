# Logik-inventar — progression, periodisering, volumen, Finish (RD-R2, RD-R3)

Version 2 (Argon 2026-10-22, `main` @ `94a9aeb`): linjer i §7 efterprøvet, alle `[UMÅLT]` erstattet af test `fil:linje` eller `[UTESTET]` (trin 0.1). Trin 0.2 skriver karakteriseringstests for `[UTESTET]`. Teststier relative til `app/src/test/java/com/example/mymenuapp/`; kodestier relative til `app/src/main/java/com/example/mymenuapp/`.

## 1. Progressionsstrategi (pr. slot)

| Regel | fil:linje | Test |
|---|---|---|
| Én strategi: `RpeAuto(targetRpe=8, targetReps=8, backoffPercentage=0.85, backoffSetCount=2, smallestIncrementKg=2.5)` | `domain/ProgressionStrategy.kt` | `ProgressionEngineTest` |
| Preset pr. slot: `BLOCK_DEFAULT`, `HIT_STANDARD`, `STRAIGHT_SETS`, `NONE`, `CUSTOM`; gemmes og omskrives ikke ved ugeskift | `domain/ProgressionStrategy.kt` (`ProgressionPreset`) | `ProgressionPresetResolutionTest` |
| Back-offs findes kun når `backoffPercentage > 0` og `backoffSetCount > 0` | `domain/ProgressionEngine.kt:47-50` | `ProgressionEngineTest` |
| Back-off-vægt = topvægt × procent, rundet NED til vægtspring; antal = `backoffSetCount` (1…maxTotalSets−1) | `domain/ProgressionEngine.kt:237-263` | `ProgressionEngineTest` |
| Back-off-RPE = top-RPE − 2, dog mindst hård-sæt-grænsen 7 | `domain/ProgressionEngine.kt:110-111`, `domain/HardSetConstants.kt:8` | `ProgressionEngineTest` |
| Sæt 1 = topsæt; sæt 2..N = back-offs (positionsbestemt) | `domain/ProgressionEngine.kt:128-134` | `ProgressionEngineTest` |
| Back-off-rækker vises grå som preview og bliver rigtige sæt, når sæt 1 logges; fortryd sæt 1 fjerner dem | `ui/screens/training/log/WorkoutSessionViewModel.kt:323-325` (`backoffsToRemove`, `didUndoSet1`), `WorkoutPageBuilders.kt` (preview-id'er) | `ComputeToggleMutationTest:264-368` (generering, fortryd fjerner), `WorkoutPageBuildersTest:274-324` (preview-id'er) |

## 2. Vurdering efter træning (pr. øvelse)

| Regel | fil:linje | Test |
|---|---|---|
| Styrende sæt: med back-offs kun sæt 1 (gennemført); lige sæt = alle gennemførte, ikke auto-genererede | `domain/ProgressionEngine.kt:175-186` | `ProgressionEngineTest` |
| Ingen styrende sæt → HOLD; ét styrende sæt uden RPE → HOLD | `domain/ProgressionEngine.kt:207-209` | `ProgressionEngineTest` |
| PROGRESS: alle styrende rammer reps OG RPE ≤ mål OG ingen er lettere end ordineret vægt | `domain/ProgressionEngine.kt:210-224` | `ProgressionEngineTest` |
| REGRESS: alle styrende misser reps OG RPE > mål + 0,25 | `domain/ProgressionEngine.kt:155-157,210-224` | `ProgressionEngineTest` |
| Ellers HOLD (blandet resultat) | `domain/ProgressionEngine.kt:220-224` | `ProgressionEngineTest` |
| Næste vægt: PROGRESS = løftet vægt + spring; HOLD = ordineret vægt; REGRESS = ordineret vægt ved 1. fejl, −1 spring ved 2. fejl i træk; rundet ned til spring, mindst ét spring | `domain/ProgressionEngine.kt:265-315` | `ProgressionEngineTest` |
| Fejl-tæller: +1 ved REGRESS, ellers 0 | `ui/screens/training/log/WorkoutSessionViewModel.kt:3199-3200`, `domain/ProgressionEngine.kt:317-322` | `ProgressionEngineTest` (motor); **fejl PR-02: tælleren arves ikke til ny session** (`data/repository/LoggingRepository.kt:418-429`) → Fase 0 spor C |

## 3. Ny session fra program

| Regel | fil:linje | Test |
|---|---|---|
| Startvægt: Kg-cellen i slottet vinder; ellers progressionens næste vægt; ellers seneste topsæt; ellers 0 | `data/repository/LoggingRepository.kt:401-411` | `LoggingRepositoryTest:414-461` (5 cases: celle, mål, topsæt, ingen historik, intet) |
| Sæt prefyldes med samme vægt/reps/RPE-mål (ejer justerer RPE pr. sæt, beslutning 2a) | `data/repository/LoggingRepository.kt:436-452` | [UTESTET] (`LoggingRepositoryTest` asserter kun vægt) |
| Med back-offs oprettes 1 sæt (topsæt); ellers `slot.targetSets` | `data/repository/LoggingRepository.kt:399` | [UTESTET] (`LoggingRepositoryTest:300` dækker kun kopi-vejen) |
| `volumeMultiplier` er parameter men ubrugt — sætantal skaleres ikke af blokken (ejer beslutning 3: behold) | `data/repository/LoggingRepository.kt:331,398-399` | [UTESTET] |
| Næste programdag: to kilder (`nextWorkoutIndex` skrives kun ved backup-import; `getNextScheduledDayId` uden sortering/hviledagsfilter) — **fejl PR-04/LA-06** → Fase 0 spor C | `data/repository/UserPreferencesRepository.kt:184`, `data/local/ProgramDao.kt:187`, `WorkoutSessionViewModel.kt:1363-1373` | `LoggingRepositoryTest:85-127` (rotation, wrap); sortering/hviledage [UTESTET] |

## 4. Auto-sync

| Regel | fil:linje | Test |
|---|---|---|
| Slået til: ved Finish skrives næste vægt i Kg-cellen på slots for den gennemførte dag (`workout.dayId`) i det aktive program | `ui/screens/training/log/WorkoutSessionViewModel.kt:3141-3148,3221-3233` | [UTESTET] (`WorkoutSessionPageTest:707-713` verificerer `slotUpdates = any()`) |
| Samme øvelse flere gange på dagen: 1. forekomst ↔ 1. slot (sorteret på `orderIndex`), 2. ↔ 2. | `WorkoutSessionViewModel.kt:3150-3151,3221-3226` | [UTESTET] |
| Default for nye programmer: `false` (ejer beslutning 2b: altid til, toggle fjernes i redesign) | `data/models/ProgramDomain.kt:24` | — |

## 5. Periodisering (blokke)

| Regel | fil:linje | Test |
|---|---|---|
| Cyklus: Accumulation 4 uger → Intensification 3 → Peak 2 → Deload 1 → Accumulation | `domain/BlockType.kt:25-102` | `BlockTypeTest` |
| Ugekonfiguration (multiplier, base-RPE, back-off %, back-offs): ACC 1:1,10/7,0/85%/2 · 2:1,25/7,5/85%/2 · 3:1,40/7,5/85%/3 · 4:1,50/8,0/85%/3; INT 1:1,20/8,0/85%/2 · 2:1,05/8,5/85%/1 · 3:0,90/9,0/0/0; PEAK 1:0,55/8,5/0/0 · 2:0,40/9,0/0/0; DELOAD 0,50/6,5/0/0 | `domain/BlockType.kt:25-73` | `BlockTypeTest` (sum 9,85 over 10 uger låst) |
| Blokken styrer KUN slots med preset `BLOCK_DEFAULT`: sætter `targetRpe`, `backoffSetCount`, `backoffPercentage` fra ugen; `CUSTOM` og navngivne presets røres ikke | `ui/screens/training/log/WorkoutPageBuilders.kt:140-152` | `WorkoutPageBuildersTest` |
| Alle eksplicitte presets = hovedløft; sætantal skaleres ikke af multiplier | `domain/ProgressionEngine.kt:136-144` | `ProgressionEngineTest:445-467` |
| Ugeskift er manuelt: "Advance to Week" ved sidste pas i ugen, med bekræftelse; ruller blok ved sidste uge; skriver `blockType`, `weekInBlock`, `currentWeek` på programmet (Room) | `WorkoutSessionViewModel.kt:1570-1589`, `domain/BlockType.kt:94-99` | `BlockTypeTest:88` (`nextBlock`); `advanceToNextWeek` [UTESTET] |
| `expectsLowerVolume`: alle blokke undtagen Accumulation (styrer tekst på opsummering) | `domain/BlockType.kt:90-91` | [UTESTET] (0 hits i `app/src/test`) |

## 6. Volumen pr. muskel (Cockpit, Log-bar)

| Regel | fil:linje | Test |
|---|---|---|
| Mål = round(baseline × ugens multiplier × rotationsfaktor), klemt til 2…36 | `domain/volume/EffectiveWeeklyTarget.kt:15-37` | `EffectiveTargetRotationHarmonizationTest`, `VolumeChainTest` |
| Baseline = brugerens ugentlige arbejdssæt pr. muskel, ellers muskelens default | `data/models/MuscleGroupTarget.kt:61-84` | `MuscleGroupTargetTest` |
| Rotationsfaktor = rotationsdage / 7 (2 decimaler); rotationsdage = træningsdage + hviledage (hviledage i listen > `restDaysPerRotation` > 7 − træningsdage) | `domain/volume/RotationFactor.kt`, `domain/RotationCalculator.kt:200-212` | `RotationFactorTest`, `RotationCalculatorTest` |
| Eksempel: baseline 14, 8-dages rotation, ACC uge 4 → 14 × 1,50 × 1,14 = 24 sæt pr. rotation | — | — |
| Cockpit: plan = erklærede sæt på slots hvor musklen er primær og RPE ≥ hård-sæt-grænsen | `domain/volume/VolumeLedger.kt`, `PlannedVolumeCalculator.kt` | `PlannedVolumeCalculatorTest:133-176` (hviledag, back-offs, hård-sæt-grænse), `VolumeChainTest` |
| **Fejl S3-03:** redigeringsarket regner med 7 dage, ikke rotationens længde | `ui/screens/training/volume/MuscleTargetEditorSheet.kt:224` | → Fase 0 spor E |

## 7. Finish workout (`WorkoutSessionViewModel.finishWorkout`, `:3062-3350`)

| Trin | fil:linje | Test |
|---|---|---|
| 1. Tøm ventende sæt-gem (`drainToggleDbChannel`), nulstil sessionsstart | `:3070-3072` | [UTESTET] |
| 2. Pr. øvelse med gennemførte sæt: strategi + preset + blokuge → `adjustStrategyForBlock` → vurdering, fejl-tæller, næste mål | `:3157-3218` | [UTESTET] (`WorkoutSessionPageTest:707-713` verificerer `targetUpdates = any()`; motoren dækket af `ProgressionEngineTest`) |
| 3. Auto-sync-slot-opdateringer (se §4) | `:3219-3236` | [UTESTET] |
| 4. Opsummering: varighed, tonnage mod forrige pas på samme dag, RPE-præcision, PR'er, blok-PR'er (samme bloktype), ændring pr. løft | `:3240-3268`, `domain/AnalyticsCalculator.kt:56` | `AnalyticsCalculatorTest` |
| 5. Én transaktion: workout afsluttet + søvn, stress, træthed, kropsvægt, varighed, blok, uge, sessionsstart + mål- og slot-opdateringer | `:3269-3281`, `data/repository/LoggingRepository.kt:629` | `WorkoutSessionPageTest:698-765` (survey, kropsvægt når kaldet); transaktionen i repo [UTESTET] |
| 6. Timer stoppes (`ACTION_SKIP`), sidecache markeres afsluttet med næste mål, opsummeringsskærm vises | `:3282-3340` | `WorkoutSessionPageTest:565-698` (afsluttet, opsummering); `ACTION_SKIP` [UTESTET] |
| Survey (søvn/stress) udløses af sæt-toggle-mutationen (`shouldTriggerSurvey`) | `WorkoutSessionViewModel.kt:325,2649` | `ComputeToggleMutationTest:386-408` |

## 8. Data

| Regel | fil:linje |
|---|---|
| Room v41, 8 tabeller: workouts, planned_exercises, sets, exercises, programs, days, slots, muscle_targets; periodiseringstilstand ligger på programmet | `data/local/AppDatabase.kt:50-60` |
| Backup indeholder alle 8 tabeller + `PreferencesSnapshot` (6 felter); mangler 6 DataStore-nøgler → Fase 0 spor F | `data/backup/BackupPayload.kt`, `data/repository/UserPreferencesRepository.kt:77-117` |
| Gendannelse tømmer og genindsætter alle tabeller i én transaktion uden kopi først (SYS-07) → Fase 0 spor F | `data/repository/BackupRepository.kt:114-129` |

Testantal i kernefilerne: `ProgressionEngineTest` 31, `BlockTypeTest` 11, `ProgressionPresetResolutionTest` 6, `LoggingRepositoryTest` 26, `RotationCalculatorTest` 16, `RotationFactorTest` 6, `AnalyticsCalculatorTest` 30 (grep `@Test`, 2026-10-22). Tidligere nævnt "ca. 387" var alle `@Test` i filer, der refererer til motoren, ikke kernefilerne.
