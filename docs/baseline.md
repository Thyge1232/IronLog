# Baseline (Testtal og Room-skema)

Kun aktuelle måltal (loft: **50 linjer**, maks. 5 nyeste rækker). Opdateres i **samme commit** som testtal eller Room-skema ændres (`AGENTS.md` §1). Fuld historik (`316 → 1051`) ligger i `docs/arkiv/2026-08-09/baseline-historik.md`.

## 1. Unit- og Screenshot-tests (`./gradlew printTestCount`)

- **Parallel-regel:** En subagent på en gren skriver kun sin delta (`+N` / `-N`); **Orkestratoren** måler og skriver det absolutte tal i hovedtræet efter merge og `./gradlew testDebugUnitTest printTestCount` (`results just now`).

| Dato | Antal | Suites | Kommando | Ændret af |
|---|---|---|---|---|
| 2026-10-28 (bølge 2) | **1446** | 152 | `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount --continue` + `recordRoborazziDebug` + `verifyRoborazziDebug` | Orkestratoren efter 33 grene (bølge 2; +142 mod 1304; `failures=0 errors=0 skipped=0`; 156 tavler optaget: 127 ændrede + 29 nye → 0 af 190; `designRules` 32 linjer mod baseline 66) |
| 2026-10-26 (bølge 6–7) | **1304** | 135 | `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount` + `recordRoborazziDebug` + `verifyRoborazziDebug printTestCount` | Orkestratoren efter 6 grene (bølge 6–7; +19 mod 1285; `failures=0 errors=0`; 35 tavler optaget: 27 ændrede + 8 nye → 0 af 161; `ScreenHeaderAdoptionTest` havde to forkerte stier og blev rettet). |
| 2026-10-26 (bølge 5) | **1285** | 128 | `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount` + `recordRoborazziDebug` + `verifyRoborazziDebug printTestCount` | Orkestratoren efter 6 grene (bølge 5; +14 mod 1271; `failures=0 errors=0 skipped=0`; 33 tavler optaget: 29 ændrede + 4 nye → 0 af 153; to compile-fejl fra `onNode`-import rettet før porten). |
| 2026-10-26 (bølge 4) | **1271** | 126 | `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount` + `recordRoborazziDebug` + `verifyRoborazziDebug printTestCount` | Orkestratoren efter 5 grene (bølge 4; +11 mod 1260; `failures=0 errors=0 skipped=0`; 26 goldens optaget → 0 af 149; fit-gaten har 106,8dp margin og er ikke længere ignoreret). |
| 2026-10-26 (bølge 3) | **1260** | 125 | `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount` + `recordRoborazziDebug` + `verifyRoborazziDebug printTestCount` | Orkestratoren efter 4 grene (bølge 3; +8 mod 1252; `failures=0 errors=0 skipped=2`; 57 goldens optaget: 51 ændrede + 6 nye → 0 af 149). |
| 2026-10-26 | **1252** | 123 | `./gradlew testDebugUnitTest assembleDebug verifyDesign verifyRoborazziDebug printTestCount --continue` | Orkestratoren efter 6 grene (bølge 1–2; +52 mod 1200; 0 unit-fejl; 19 goldens optaget #49 → 0). |
| 2026-10-25 | **1200** | 121 | `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount --continue` | Orkestratoren efter 16 polish-grene (+99 mod 1101; 0 unit-fejl, 107 røde goldens §3; compile, `assembleDebug`, `designRules` og `checkDesignSync` grønne). |
| 2026-10-23 | **1101** | 106 | `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount --continue` | Orkestratoren efter Fase 0 spor C, F (+13: `LoggingRepositoryTest` +7, `WorkoutSessionPageTest` +1, `BackupRepositoryTest` +3, `UserPreferencesRepositoryTest` +2; `failures=0`, 0 ændrede goldens, `results just now`). |

Historiske rækker: `docs/arkiv/2026-08-09/baseline-historik.md` (2026-10-17: 1051 / 105, frisk baseline).

## 2. Room-skema (`AppDatabase.kt`)

- **Aktuel version:** **`version = 41`** (`exportSchema = true`, skema-JSON i `app/schemas/`). Ingen `fallbackToDestructiveMigration`.

## 3. Kendte golden-afvigelser (redesign)

| Målt | Røde goldens | Kommando | Årsag | Re-record når |
|---|---|---|---|---|
| 2026-10-28 (bølge 2) | **0 / 190** | `./gradlew recordRoborazziDebug` + `verifyRoborazziDebug printTestCount` (`tests=1446 failures=0`) | Bølge 2 (#64–#72): 12 emner — datostribe-legende, kontrolroller, footer-kant, muskelbar 2×2, sæt-tilstande, numpad-fit, programresume, cockpit, historik-stats, AI-diff, backupalder, 14 nye 1,3-tavler | næste pixelrunde (telefon-test #36) |
| 2026-10-26 (bølge 6–7) | **0 / 161** | `./gradlew recordRoborazziDebug` + `verifyRoborazziDebug printTestCount` (`tests=1304 failures=0`) | Bølge 6–7 (#62/#63): fælles skærmheader med chevron + Settings-back, kort-/vælgerradier som tokens, "Copy prompt"/"Open in…", edge-to-edge-insets, fælles avancér-dialog, otte nye ark-tavler — 27 ændrede + 8 nye | næste pixelrunde (telefon-test) |
| 2026-10-26 (bølge 5) | **0 / 153** | `./gradlew recordRoborazziDebug` + `verifyRoborazziDebug printTestCount` (`tests=1285 failures=0`) | Bølge 5 (#53/#56/#59/#62): muskelarkets luft og note, fælles preset-mærke, filtreret cockpit-delta, bånd-kanter i `onPrimary`, pre-restore-bekræftelse, promptlængde uden "tokens", chip-fade bevist — 29 ændrede + 4 nye | næste pixelrunde (bølge 6) |
| 2026-10-26 (bølge 4) | **0 / 149** | `./gradlew recordRoborazziDebug` + `verifyRoborazziDebug printTestCount` (`tests=1271 failures=0`) | Bølge 4 (#53/#55/#56/#59): numpad fire rækker (288dp) + Cancel, programlistens "Activate" og menu, backup-ikoner byttet, cockpit Block Status med blok/uge/RPE, bibliotekets syv udstyrschips, titel før udstyrsmærke — 26 ændrede, 0 nye | næste pixelrunde (bølge 5) |
| 2026-10-26 (bølge 3) | **0 / 149** | `./gradlew recordRoborazziDebug` + `verifyRoborazziDebug printTestCount` (`tests=1260 failures=0 skipped=2`) | Bølge 3 (#51 + #55/#57): VolumeBar-kontrast og spor, chip-kant, `KG`→`kg` + sentence case, fælles e1RM-skala; 51 ændrede + 6 nye | næste pixelrunde (numpad-omdesignet, #55) |
| 2026-10-26 | **0 / 133** | `./gradlew recordRoborazziDebug` + `verifyRoborazziDebug printTestCount` (`tests=1252 failures=0`) | Bølge 1–2 (#49): 13 ændrede + 6 nye (AI-eksport uden sprogvælger, Progress Edit/Bodyweight, cockpit kun trænede muskler, Next session, pre-restore) | næste pixelrunde (3b/4) |
| 2026-10-25 | **107 / 127** | `verifyDesign` via `testDebugUnitTest` (`1200 tests, 107 failed`, alle screenshot) | 16 polish-grene: tokens/roller, kortflade + `contentColor`, selektionssprog, én talregel, næste-sæt-markør, `.base`-signal, goldens fra 13 spor | re-record efter ejerens gennemgang (`golden-godkendelse`) |
| 2026-10-22 | **0 / 70** | `./gradlew verifyRoborazziDebug` (`1061 tests, 0 failed`) | `recordRoborazziDebug` (test-JVM crashede efter skrivning af 68 PNG; verify grøn) | hver redesign-flade re-recordes, når dens runde er godkendt |

**Lukket måling:** `NumpadFitTest` 873dp-gaten kører igen efter #55: numpad top 449dp mod tredje sæt-rækkes bund 342,2dp = **106,8dp margin** (målt 2026-10-26).
