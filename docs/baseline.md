# Baseline (Testtal og Room-skema)

Kun aktuelle måltal (loft: **50 linjer**, maks. 5 nyeste rækker). Opdateres i **samme commit** som testtal eller Room-skema ændres (`AGENTS.md` §1). Fuld historik (`316 → 1051`) ligger i `docs/arkiv/2026-08-09/baseline-historik.md`.

## 1. Unit- og Screenshot-tests (`./gradlew printTestCount`)

- **Parallel-regel:** En subagent på en gren skriver kun sin delta (`+N` / `-N`); **Argon** måler og skriver det absolutte tal på `main` efter merge og `./gradlew testDebugUnitTest printTestCount` (`results just now`).

| Dato | Antal | Suites | Kommando | Ændret af |
|---|---|---|---|---|
| 2026-10-24 | **1048** | 104 | `./gradlew testDebugUnitTest assembleDebug verifyDesign verifyRoborazziDebug printTestCount --continue` (gren `redesign` @ `b38502d`) | Argon efter runde 6 (−124 slettede med død Progress-state, +4 nye; −6 suites); `failures=0`, 0 røde goldens, `results just now`. |
| 2026-10-24 | **1168** | 110 | `./gradlew testDebugUnitTest assembleDebug verifyDesign verifyRoborazziDebug printTestCount --continue` (gren `redesign` @ `08359e9`) | Argon efter runde 5 (−29 slettede med `AnalyticsScreen.kt`, +29 nye; −4 suites); `failures=0`, 0 røde goldens, `results just now`. |
| 2026-10-24 | **1168** | 114 | `./gradlew testDebugUnitTest assembleDebug verifyDesign verifyRoborazziDebug printTestCount --continue` (gren `redesign` @ `cd27480`) | Argon efter runde 4 (+12 mod 1156); `failures=0`, 0 røde goldens, `results just now`. |
| 2026-10-24 | **1156** | 113 | `./gradlew recordRoborazziDebug` → `verifyRoborazziDebug printTestCount --continue` (gren `redesign` @ `dd69ff7`) | Argon: 12 goldens fra runde 3 re-recordet (beslutning 16); `failures=0`, `results just now`. |
| 2026-10-24 | **1156** | 113 | `./gradlew testDebugUnitTest assembleDebug verifyDesign verifyRoborazziDebug printTestCount --continue` (gren `redesign` @ `cb381d1`) | Argon efter runde 3 (+21 mod 1135); `failures=12` = goldens (§3); `results just now`. |

Historiske rækker: `docs/arkiv/2026-08-09/baseline-historik.md` (2026-10-17: 1051 / 105, frisk baseline).

## 2. Room-skema (`AppDatabase.kt`)

- **Aktuel version:** **`version = 41`** (`exportSchema = true`, skema-JSON i `app/schemas/`). Ingen `fallbackToDestructiveMigration`.

## 3. Kendte golden-afvigelser (redesign)

| Målt | Røde goldens | Kommando | Årsag | Re-record når |
|---|---|---|---|---|
| 2026-10-24 | **0 / 73** (runde 6: progress-screen ×2 re-recordet `b38502d`, AUTO-BESLUTTET) | fuld port på `redesign` @ `b38502d` | G: Key lifts "Edit", Whole body "Log weight" | — |
| 2026-10-24 | **0 / 73** (runde 5: 12 slettede med `AnalyticsScreen.kt`, 4 re-recordet `08359e9`, AUTO-BESLUTTET) | fuld port på `redesign` @ `08359e9` | B2 progression-ark ×2 (ny række), D workout-session-active ×2 (sætkolonne 72dp) | — |
| 2026-10-24 | **0 / 85** (runde 3: 12 re-recordet, beslutning 16) | `verifyRoborazziDebug printTestCount` (`1156 tests, 0 failed`) | `recordRoborazziDebug` (præcis de 12 fra rækken nedenfor) | næste redesign-runde |
| 2026-10-24 | **12 / 85** | fuld port på `redesign` @ `cb381d1` | runde 3 spor A (etiketter: program-builder ×2, program-builder-edit-sheet ×2, workout-session-active ×2, workout-session-collapsed ×2, workout-calendar ×2 — calendar målt rød på `rd3-a` alene) + C (progress-screen ×2: sparkline, Hard sets) | ejer godkender runde 3 |
| 2026-10-24 | **0 / 85** (runde 2: 11 re-recordet, beslutning 15) | `verifyRoborazziDebug` i fuld port (`1131 tests, 0 failed`) | `recordRoborazziDebug` (15 ændrede + 15 nye; JVM-exit 1 efter skrivning, verify grøn) | næste redesign-runde |
| 2026-10-24 | **30** (15 ændrede / 70 + 15 nye uden golden) | `verifyRoborazziDebug` via fuld port på `redesign` @ `c023fc8` | runde 1 målbillede v1. Ændrede: analytics, exercise-library, program-builder (3), program-list (4), workout-calendar, workout-session-active (hver ×2 tema). Nye: nav-bottom/topbar (5), program-builder-edit-sheet (2), redesign-progression/periodization (4), progress-screen (2), workout-session-collapsed (2) | ejer godkender runde 1 (RD-R5/beslutning 11) |
| 2026-10-22 | **0 / 70** | `./gradlew verifyRoborazziDebug` (`1061 tests, 0 failed`) | `recordRoborazziDebug` (test-JVM crashede efter skrivning af 68 PNG; verify grøn) | hver redesign-flade re-recordes, når dens runde er godkendt |
| 2026-10-22 | **68 / 70** | `verifyDesign` via `testDebugUnitTest` (`1061 tests, 69 failed`, heraf 68 screenshot) | + SL runde 2 (sheet-skal bund-inset, `IronLogSheetScreenshotTest` 2 nye røde) + MN-05 menuflade | ingen planlagt — runde 2-QA/re-record droppet (ejer 2026-10-22) |
| 2026-10-21 | **66 / 70** | `verifyDesign` via `testDebugUnitTest` (`1059 tests, 66 failed`; `sl-sheet-*` grønne) | UI-fase 1–4 + SL-løft fase A/B (sheet-/dialogskal på tværs af skærme) | slut-QA SL runde 2 (ejerbeslutning 2026-10-20/21) |
| 2026-10-20 | **60 / 66** | `./gradlew verifyRoborazziDebug` (`1051 tests, 60 failed`) | UI-fase 1–4 (2026-10-17) ændrede tokens/flader uden re-record; diffs tilsigtede (stikprøve `tokens-light`, `workout-session-active-dark`) | redesign-runderne er landet (ejerbeslutning 2026-10-20) |
