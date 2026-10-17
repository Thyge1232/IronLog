# Baseline (Testtal, Room-skema og Golden-status)

Kun aktuelle måltal. Opdateres i **samme commit** som testtal eller Room-skema ændres (`AGENTS.md` §1). Fuld historik (`316 → 1051`) ligger i `docs/arkiv/2026-08-09/baseline-historik.md`.

## 1. Unit- og Screenshot-tests (`./gradlew printTestCount`)

- **Parallel-regel:** En subagent på en gren skriver kun sin delta (`+N` / `-N`); **Argon** måler og skriver det absolutte tal på `main` efter merge og `./gradlew testDebugUnitTest printTestCount` (`results just now`).
- **Arkiveringsregel:** Hold kun de **5 nyeste rækker** her (loft: **50 linjer**). Ældre rækker flyttes til `docs/arkiv/`.

| Dato | Antal | Suites | Kommando | Ændret af |
|---|---|---|---|---|
| 2026-08-26 | **1037** (±0) | 97 | `./gradlew testDebugUnitTest printTestCount` | FUS-2: `RestDaysSheet` erstattet af inline `RestDaysStepperTest` (5); BAND-linje fjernet i `LedgerRowView`. |
| 2026-08-29 | **1056** (+19) | 104 | `./gradlew testDebugUnitTest printTestCount` | 5D audit-runde (`a2a4c3e`): 5 nye screenshot-testklasser + `AnalyticsViewModelTest` (+1) + `OverallCardScreenshotTest` (+2). |
| 2026-10-17 | **1051** (−5) | 105 | `./gradlew testDebugUnitTest printTestCount` | Status på `main` (`78d3ce8`..`6f49527`): `BlockOutcome`-oprydning (−27) + a11y/PR-tests (+16) + `EffectiveTargetRotationHarmonizationTest` (+6). Alle 1051 tests grønne (`failures=0 errors=0`). |

## 2. Room-skema (`AppDatabase.kt`)

- **Aktuel version:** **`version = 41`** (`exportSchema = true`, skema-JSON i `app/schemas/`).
- **Seneste migrationer:** `MIGRATION_37_38` (drop `deload_modifiers`), `MIGRATION_38_39` (`planned_workouts.bodyweightKg` nullable), `MIGRATION_39_40` / `MIGRATION_40_41` (PR-17: fjernelse af udgåede kolonner). Ingen `fallbackToDestructiveMigration`.

## 3. Kendte Roborazzi Golden-afvigelser (`./gradlew verifyDesign`)

- **`[ÅBEN 2026-10-17]` 39 Roborazzi-goldens fejler i `verifyRoborazziDebug` efter UI-poleringsrunderne (`5eaa1a3`..`1577d18`):**
  Wave 1–5 modal sheets og Wave 1–3 dialogs (48dp touch targets, fade edges og spacing) ændrede rendering i 15 screenshot-testklasser uden at genoptage goldens. Jf. `AGENTS.md` §3 genoptages goldens kun efter selvstændig ejerbeslutning.
