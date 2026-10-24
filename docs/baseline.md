# Baseline (Testtal og Room-skema)

Kun aktuelle måltal (loft: **50 linjer**, maks. 5 nyeste rækker). Opdateres i **samme commit** som testtal eller Room-skema ændres (`AGENTS.md` §1). Fuld historik (`316 → 1051`) ligger i `docs/arkiv/2026-08-09/baseline-historik.md`.

## 1. Unit- og Screenshot-tests (`./gradlew printTestCount`)

- **Parallel-regel:** En subagent på en gren skriver kun sin delta (`+N` / `-N`); **Argon** måler og skriver det absolutte tal på `main` efter merge og `./gradlew testDebugUnitTest printTestCount` (`results just now`).

| Dato | Antal | Suites | Kommando | Ændret af |
|---|---|---|---|---|
| 2026-10-24 | **1057** | 104 | `./gradlew testDebugUnitTest assembleDebug verifyDesign verifyRoborazziDebug printTestCount --continue` (gren `redesign` @ `5cacac6`) | Argon efter runde T1a/R1a/R2/R3 (±0 tests); `failures=75` = alle 75 goldens (C1-farver), 0 logikfejl, `results just now` |
| 2026-10-24 | **1057** | 104 | `./gradlew testDebugUnitTest assembleDebug verifyDesign verifyRoborazziDebug printTestCount --continue` (gren `redesign` @ `f6ecb7d`) | Argon efter runde 8 (+3: K 2, L 1); `failures=0`, 0 røde goldens, `results just now`. |
| 2026-10-24 | **1054** | 104 | `./gradlew testDebugUnitTest assembleDebug verifyDesign verifyRoborazziDebug printTestCount --continue` (gren `redesign` @ `56a501b`) | Argon efter runde 7 (+6: H 2, I 2, J 2 screenshot); `failures=0`, 0 røde goldens, `results just now`. |
| 2026-10-24 | **1048** | 104 | `./gradlew testDebugUnitTest assembleDebug verifyDesign verifyRoborazziDebug printTestCount --continue` (gren `redesign` @ `b38502d`) | Argon efter runde 6 (−124 slettede med død Progress-state, +4 nye; −6 suites); `failures=0`, 0 røde goldens, `results just now`. |
| 2026-10-24 | **1168** | 110 | `./gradlew testDebugUnitTest assembleDebug verifyDesign verifyRoborazziDebug printTestCount --continue` (gren `redesign` @ `08359e9`) | Argon efter runde 5 (−29 slettede med `AnalyticsScreen.kt`, +29 nye; −4 suites); `failures=0`, 0 røde goldens, `results just now`. |

Historiske rækker: `docs/arkiv/2026-08-09/baseline-historik.md` (2026-10-17: 1051 / 105, frisk baseline).

## 2. Room-skema (`AppDatabase.kt`)

- **Aktuel version:** **`version = 41`** (`exportSchema = true`, skema-JSON i `app/schemas/`). Ingen `fallbackToDestructiveMigration`.

## 3. Kendte golden-afvigelser (redesign)

| Målt | Røde goldens | Kommando | Årsag | Re-record når |
|---|---|---|---|---|
| 2026-10-24 | **75 / 75** | fuld port på `redesign` @ `5cacac6` | T1a: C1-farveroller og radier i `Theme.kt` (#26) | samlet efter T1b (typografien ændrer alle igen), `AUTO-BESLUTTET` (#28) |
| 2026-10-24 | **0 / 75** (runde 7: 2 nye per-side `56a501b`, AUTO-BESLUTTET) | fuld port på `redesign` @ `56a501b` | J: "Per side"-linjen dækket | — |
| 2026-10-24 | **0 / 73** (runde 6: progress-screen ×2 re-recordet `b38502d`, ejer-godkendt) | fuld port på `redesign` @ `b38502d` | G: Key lifts "Edit", Whole body "Log weight" | — |
| 2026-10-24 | **0 / 73** (runde 5: 12 slettede med `AnalyticsScreen.kt`, 4 re-recordet `08359e9`, ejer-godkendt) | fuld port på `redesign` @ `08359e9` | B2 progression-ark ×2 (ny række), D workout-session-active ×2 (sætkolonne 72dp) | — |
| 2026-10-24 | **0 / 85** (runde 3: 12 re-recordet, beslutning 16) | `verifyRoborazziDebug printTestCount` (`1156 tests, 0 failed`) | `recordRoborazziDebug` (præcis de 12 fra rækken nedenfor) | næste redesign-runde |
| 2026-10-24 | **12 / 85** | fuld port på `redesign` @ `cb381d1` | runde 3 spor A (etiketter: program-builder ×2, program-builder-edit-sheet ×2, workout-session-active ×2, workout-session-collapsed ×2, workout-calendar ×2 — calendar målt rød på `rd3-a` alene) + C (progress-screen ×2: sparkline, Hard sets) | ejer godkender runde 3 |
