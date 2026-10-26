# Baseline (Testtal og Room-skema)

Kun aktuelle måltal (loft: **50 linjer**, maks. 5 nyeste rækker). Opdateres i **samme commit** som testtal eller Room-skema ændres (`AGENTS.md` §1). Fuld historik (`316 → 1051`) ligger i `docs/arkiv/2026-08-09/baseline-historik.md`.

## 1. Unit- og Screenshot-tests (`./gradlew printTestCount`)

- **Parallel-regel:** En subagent på en gren skriver kun sin delta (`+N` / `-N`); **Orkestratoren** måler og skriver det absolutte tal på `main` efter merge og `./gradlew testDebugUnitTest printTestCount` (`results just now`).

| Dato | Antal | Suites | Kommando | Ændret af |
|---|---|---|---|---|
| 2026-10-26 (bølge 3) | **1260** | 125 | `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount` + `recordRoborazziDebug` + `verifyRoborazziDebug printTestCount` | Orkestratoren efter 4 grene (bølge 3; +8 mod 1252; `failures=0 errors=0 skipped=2`; 57 goldens optaget: 51 ændrede + 6 nye → 0 af 149; de 2 ignorerede er fit-gaten, se §3). |
| 2026-10-26 | **1252** | 123 | `./gradlew testDebugUnitTest assembleDebug verifyDesign verifyRoborazziDebug printTestCount --continue` | Orkestratoren efter 6 grene (bølge 1–2; +52 mod 1200; 0 unit-fejl; 19 goldens optaget #49 → 0; compile, `assembleDebug`, `designRules`, `checkDesignSync` og `verifyRoborazziDebug` grønne). |
| 2026-10-25 | **1200** | 121 | `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount --continue` | Orkestratoren efter 16 polish-grene (+99 mod 1101 på `main`; 0 unit-fejl, 107 røde goldens §3; compile, `assembleDebug`, `designRules` og `checkDesignSync` grønne). |
| 2026-10-23 | **1101** | 106 | `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount --continue` | Orkestratoren efter Fase 0 spor C, F (+13: `LoggingRepositoryTest` +7, `WorkoutSessionPageTest` +1, `BackupRepositoryTest` +3, `UserPreferencesRepositoryTest` +2; `failures=0`, 0 ændrede goldens, `results just now`). |
| 2026-10-23 | **1088** | 106 | `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount --continue` | Orkestratoren efter Fase 0 spor A, B, D, E (+10: `WorkoutSessionPageTest` +3, `AnalyticsViewModelTest` +2, `AiExportViewModelTest` +4, `MuscleTargetEditorSheetTest` +1; `failures=0`, 0 ændrede goldens, `results just now`). |
| 2026-10-23 | **1078** | 106 | `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount` | Orkestratoren efter Fase 0 trin 0.2 (+17 karakteriseringstests: `BlockTypeTest` +1, `ProgressionEngineTest` +2, `LoggingRepositoryTest` +5, `WorkoutSessionPageTest` +9; `failures=0`, 0 ændrede goldens, `results just now`). |

Historiske rækker: `docs/arkiv/2026-08-09/baseline-historik.md` (2026-10-17: 1051 / 105, frisk baseline).

## 2. Room-skema (`AppDatabase.kt`)

- **Aktuel version:** **`version = 41`** (`exportSchema = true`, skema-JSON i `app/schemas/`). Ingen `fallbackToDestructiveMigration`.

## 3. Kendte golden-afvigelser (redesign)

| Målt | Røde goldens | Kommando | Årsag | Re-record når |
|---|---|---|---|---|
| 2026-10-26 (bølge 3) | **0 / 149** | `./gradlew recordRoborazziDebug` + `verifyRoborazziDebug printTestCount` (`tests=1260 failures=0 skipped=2`) | Bølge 3 (#51 + #55/#57): VolumeBar-kontrast og spor, chip-kant, `KG`→`kg` + sentence case, fælles e1RM-skala; 51 ændrede + 6 nye (4 `numpad-fit-*`, 2 `progress-keylifts-large-font-*`) | næste pixelrunde (numpad-omdesignet, #55) |
| 2026-10-26 | **0 / 133** | `./gradlew recordRoborazziDebug` + `verifyRoborazziDebug printTestCount` (`tests=1252 failures=0`) | Bølge 1–2 (#49): 13 ændrede + 6 nye (AI-eksport uden sprogvælger, Progress Edit/Bodyweight, cockpit kun trænede muskler, Next session, pre-restore) | næste pixelrunde (3b/4) |
| 2026-10-25 | **107 / 127** | `verifyDesign` via `testDebugUnitTest` (`1200 tests, 107 failed`, alle screenshot) | 16 polish-grene: tokens/roller, kortflade + `contentColor`, selektionssprog, én talregel, næste-sæt-markør, `.base`-signal, goldens fra 13 spor | re-record efter ejerens gennemgang (`golden-godkendelse`) |
| 2026-10-22 | **0 / 70** | `./gradlew verifyRoborazziDebug` (`1061 tests, 0 failed`) | `recordRoborazziDebug` (test-JVM crashede efter skrivning af 68 PNG; verify grøn) | hver redesign-flade re-recordes, når dens runde er godkendt |

**Åben måling:** `NumpadFitTest` 873dp-gaten er `@Ignore` indtil #55: numpad top 332,7dp mod tredje sæt-rækkes bund 342,2dp = **9,5dp overlap** (målt 2026-10-26).
