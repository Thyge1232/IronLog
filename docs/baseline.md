# Baseline (Testtal og Room-skema)

Kun aktuelle måltal (loft: **50 linjer**, maks. 5 nyeste rækker). Opdateres i **samme commit** som testtal eller Room-skema ændres (`AGENTS.md` §1). Fuld historik (`316 → 1051`) ligger i `docs/arkiv/2026-08-09/baseline-historik.md`.

## 1. Unit- og Screenshot-tests (`./gradlew printTestCount`)

- **Parallel-regel:** En subagent på en gren skriver kun sin delta (`+N` / `-N`); **Orkestratoren** måler og skriver det absolutte tal på `main` efter merge og `./gradlew testDebugUnitTest printTestCount` (`results just now`).

| Dato | Antal | Suites | Kommando | Ændret af |
|---|---|---|---|---|
| 2026-10-25 | **1200** | 121 | `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount --continue` | Orkestratoren efter 16 polish-grene (+99 mod 1101 på `main`; 0 unit-fejl, 107 røde goldens §3; compile, `assembleDebug`, `designRules` og `checkDesignSync` grønne). |
| 2026-10-23 | **1101** | 106 | `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount --continue` | Orkestratoren efter Fase 0 spor C, F (+13: `LoggingRepositoryTest` +7, `WorkoutSessionPageTest` +1, `BackupRepositoryTest` +3, `UserPreferencesRepositoryTest` +2; `failures=0`, 0 ændrede goldens, `results just now`). |
| 2026-10-23 | **1088** | 106 | `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount --continue` | Orkestratoren efter Fase 0 spor A, B, D, E (+10: `WorkoutSessionPageTest` +3, `AnalyticsViewModelTest` +2, `AiExportViewModelTest` +4, `MuscleTargetEditorSheetTest` +1; `failures=0`, 0 ændrede goldens, `results just now`). |
| 2026-10-23 | **1078** | 106 | `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount` | Orkestratoren efter Fase 0 trin 0.2 (+17 karakteriseringstests: `BlockTypeTest` +1, `ProgressionEngineTest` +2, `LoggingRepositoryTest` +5, `WorkoutSessionPageTest` +9; `failures=0`, 0 ændrede goldens, `results just now`). |
| 2026-10-22 | **1061** | 106 | `./gradlew verifyRoborazziDebug printTestCount` | Orkestratoren efter re-record af 68 goldens (ejer 2026-10-22: baseline før redesign-fase 0; `failures=0`, `results just now`). |
| 2026-10-22 | **1061** | 106 | `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount --continue` | Orkestratoren efter SL runde 2 + MN-05 (+2 `MuscleTargetEditorSheetTest`; `failures=69` = 68 goldens §3 + 1 unit `QuickExercisePickerSheetTest` matcher → rettet, klassen grøn; `results just now`). |

Historiske rækker: `docs/arkiv/2026-08-09/baseline-historik.md` (2026-10-17: 1051 / 105, frisk baseline).

## 2. Room-skema (`AppDatabase.kt`)

- **Aktuel version:** **`version = 41`** (`exportSchema = true`, skema-JSON i `app/schemas/`). Ingen `fallbackToDestructiveMigration`.

## 3. Kendte golden-afvigelser (redesign)

| Målt | Røde goldens | Kommando | Årsag | Re-record når |
|---|---|---|---|---|
| 2026-10-26 | **0 / 127** | `./gradlew recordRoborazziDebug printTestCount` + `verifyRoborazziDebug printTestCount` (`tests=1200 failures=0`) | Ejerens "kør" 2026-10-26 (#38, `owner_decisions.md`): de 107 røde fra port 3 optaget — 97 ændrede + 10 nye (r3-fix, r4-cards, r4-session) | næste pixelrunde |
| 2026-10-25 | **107 / 127** | `verifyDesign` via `testDebugUnitTest` (`1200 tests, 107 failed`, alle screenshot) | 16 polish-grene: tokens/roller, kortflade + `contentColor`, selektionssprog, én talregel, næste-sæt-markør, `.base`-signal, goldens fra 13 spor | re-record efter ejerens gennemgang (`golden-godkendelse`) |
| 2026-10-22 | **0 / 70** | `./gradlew verifyRoborazziDebug` (`1061 tests, 0 failed`) | `recordRoborazziDebug` (test-JVM crashede efter skrivning af 68 PNG; verify grøn) | hver redesign-flade re-recordes, når dens runde er godkendt |
| 2026-10-22 | **68 / 70** | `verifyDesign` via `testDebugUnitTest` (`1061 tests, 69 failed`, heraf 68 screenshot) | + SL runde 2 (sheet-skal bund-inset, `IronLogSheetScreenshotTest` 2 nye røde) + MN-05 menuflade | ingen planlagt — runde 2-QA/re-record droppet (ejer 2026-10-22) |
| 2026-10-21 | **66 / 70** | `verifyDesign` via `testDebugUnitTest` (`1059 tests, 66 failed`; `sl-sheet-*` grønne) | UI-fase 1–4 + SL-løft fase A/B (sheet-/dialogskal på tværs af skærme) | slut-QA SL runde 2 (ejerbeslutning 2026-10-20/21) |
| 2026-10-20 | **60 / 66** | `./gradlew verifyRoborazziDebug` (`1051 tests, 60 failed`) | UI-fase 1–4 (2026-10-17) ændrede tokens/flader uden re-record; diffs tilsigtede (stikprøve `tokens-light`, `workout-session-active-dark`) | redesign-runderne er landet (ejerbeslutning 2026-10-20) |
