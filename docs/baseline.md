# Baseline (Testtal og Room-skema)

Kun aktuelle måltal (loft: **50 linjer**, maks. 5 nyeste rækker). Opdateres i **samme commit** som testtal eller Room-skema ændres (`AGENTS.md` §1). Fuld historik (`316 → 1051`) ligger i `docs/arkiv/2026-08-09/baseline-historik.md`.

## 1. Unit- og Screenshot-tests (`./gradlew printTestCount`)

- **Parallel-regel:** En subagent på en gren skriver kun sin delta (`+N` / `-N`); **Orkestratoren** måler og skriver det absolutte tal i hovedtræet efter merge og `./gradlew testDebugUnitTest printTestCount` (`results just now`).

| Dato | Antal | Suites | Kommando | Ændret af |
|---|---|---|---|---|
| 2026-10-28 (fase 2b dækning) | **1684** | 168 | `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount --continue` → `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` | Orkestratoren efter g-log, g-program, g-data (+41 tests, 3 suiter; `failures=0 errors=0 skipped=0`; `verifyDesign` grøn; 1 kodefejl rettet: kopi-arkets tomme visning) |
| 2026-10-28 (s-type + s-selection) | **1643** | 165 | `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount --continue` → `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` | Orkestratoren @ `233e69be` (`failures=50`, alle Roborazzi, 0 unit-fejl → efter optagelse `failures=0 errors=0 skipped=0`; `verifyDesign` grøn) |
| 2026-10-28 (s-weights) | **1643** | 165 | `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount --continue` → `recordRoborazziDebug` → `verifyRoborazziDebug printTestCount` + `assembleDebug verifyDesign` | Orkestratoren @ `491fe542` (`failures=167`, alle Roborazzi, 0 unit-fejl → efter optagelse `failures=0 errors=0 skipped=0`; `verifyDesign` grøn) |
| 2026-10-28 (fase 1b) | **1643** | 165 | `./gradlew testDebugUnitTest assembleDebug verifyDesign printTestCount --continue` | Orkestratoren @ `378eb410` efter k-cleanup, k-ai, k-builder, k-session (#78; −11 med død kode, +10 nye; `failures=0 errors=0 skipped=0`; 0 ændrede goldens) |
| 2026-10-28 (fase 1 optaget) | **1644** | 166 | `./gradlew recordRoborazziDebug` + `testDebugUnitTest assembleDebug verifyDesign printTestCount --continue` | Orkestratoren @ `1980903b` efter fix-golden-wraps (`failures=0 errors=0 skipped=0`; 141 tavler optaget: 131 ændrede + 10 nye → 0 af 200; `verifyDesign` grøn) |

Historiske rækker: `docs/arkiv/2026-08-09/baseline-historik.md` (2026-10-17: 1051 / 105, frisk baseline).

## 2. Room-skema (`AppDatabase.kt`)

- **Aktuel version:** **`version = 41`** (`exportSchema = true`, skema-JSON i `app/schemas/`). Ingen `fallbackToDestructiveMigration`.

## 3. Kendte golden-afvigelser (redesign)

| Målt | Røde goldens | Kommando | Årsag | Re-record når |
|---|---|---|---|---|
| 2026-10-28 (fase 2b dækning) | **0 / 258** | `./gradlew recordRoborazziDebug` + `assembleDebug verifyDesign printTestCount` (`tests=1684 failures=0`) | 58 nye (29 tilstande × lys/mørk), alle set; titlen i kopi-arkets tomme visning var klippet (fast 120dp) → rettet før optagelse; manifest `docs/redesign/golden-manifest-2026-10-28-coverage.json`; #82 | telefon-test (fase 3) |
| 2026-10-28 (s-type + s-selection) | **0 / 200** | `./gradlew recordRoborazziDebug` + `assembleDebug verifyDesign printTestCount` (`tests=1643 failures=0`) | Fase 2 `s-type` (R4:DS-010b/002a) + `s-selection` (R4:DS-004): 50 ændrede i 13 klasser, 0 nye, alle 50 set før/efter; valgt-fladen er nu `secondaryContainer` (mørk: grå i stedet for marineblå; kant + ✓ bærer valget); `[AUTO-BESLUTTET — kræver ejer-review]` (#71); manifest `docs/redesign/golden-manifest-2026-10-28-s-type-selection.json` | telefon-test (fase 3) |
| 2026-10-28 (s-weights) | **0 / 200** | `./gradlew recordRoborazziDebug` + `verifyRoborazziDebug printTestCount` (`tests=1643 failures=0`) | Fase 2 `s-weights` (R4:DS-002b, L61): fed tekst → 650; 167 ændrede, 0 nye, 0 størrelsesændringer; største 8,2 % (`volume-cockpit-light-large-font`: båndlinjen passer på én række); `[AUTO-BESLUTTET — kræver ejer-review]` (#71); manifest `docs/redesign/golden-manifest-2026-10-28-s-weights.json` | næste sweep (`s-type`) |
| 2026-10-28 (fase 1) | **0 / 200** | `./gradlew recordRoborazziDebug` + `verifyRoborazziDebug printTestCount` (`tests=1644 failures=0`) | Fase 1 (14 grene) + fix-comp + #77 + 8-dages cockpit; 141 set beskåret, 3 kodefejl rettet før optagelse; manifest `docs/redesign/golden-manifest-2026-10-28.json` | næste pixelrunde (fase 1b/2) |
| 2026-10-28 (bølge 2) | **0 / 190** | `./gradlew recordRoborazziDebug` + `verifyRoborazziDebug printTestCount` (`tests=1446 failures=0`) | Bølge 2 (#64–#72): 12 emner — datostribe-legende, kontrolroller, footer-kant, muskelbar 2×2, sæt-tilstande, numpad-fit, programresume, cockpit, historik-stats, AI-diff, backupalder, 14 nye 1,3-tavler | næste pixelrunde (telefon-test #36) |
| 2026-10-26 (bølge 6–7) | **0 / 161** | `./gradlew recordRoborazziDebug` + `verifyRoborazziDebug printTestCount` (`tests=1304 failures=0`) | Bølge 6–7 (#62/#63): fælles skærmheader med chevron + Settings-back, kort-/vælgerradier som tokens, "Copy prompt"/"Open in…", edge-to-edge-insets, fælles avancér-dialog, otte nye ark-tavler — 27 ændrede + 8 nye | næste pixelrunde (telefon-test) |

**Lukket måling:** `NumpadFitTest` 873dp-gaten kører igen efter #55: numpad top 449dp mod tredje sæt-rækkes bund 342,2dp = **106,8dp margin** (målt 2026-10-26).
