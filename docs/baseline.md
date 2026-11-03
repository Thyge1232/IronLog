# Baseline (Testtal og Room-skema)

Kun aktuelle måltal (loft: **50 linjer**, maks. 5 nyeste rækker). Opdateres i **samme commit** som testtal eller Room-skema ændres (`AGENTS.md` §1). Fuld historik (`316 → 2148`) ligger i `docs/arkiv/2026-08-09/baseline-historik.md`.

## 1. Unit- og Screenshot-tests (`./gradlew printTestCount`)

- **Parallel-regel:** En subagent på en gren skriver kun sin delta (`+N` / `-N`); **Orkestratoren** måler og skriver det absolutte tal i hovedtræet efter merge og `./gradlew testDebugUnitTest printTestCount` (`results just now`).

| Dato | Antal | Suites | Kommando | Ændret af |
|---|---|---|---|---|
| 2026-11-03 (#132 UI-rettelser: flueben, kopier-ark, 32 tekster, udstyr/mærke) | **2844** | 277 | `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` | Orkestratoren; `failures=0 errors=0 skipped=1`; 4 grene flettet (`33270c5a`…`ea4bfa42`) + `902752e5`; goldens 78 ændrede (`docs/redesign/golden-manifest-2026-11-03-132.json`, #132) |
| 2026-11-02 (bugfix: datostribe, cockpit-sættal, chipbredde) | **2839** | 277 | `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` | Orkestratoren; `failures=0 errors=0 skipped=1`; 3 grene flettet (`4e00ac6e`…`4bb4e162`); mutation 2/2 røde; goldens 12 ændrede (`docs/redesign/golden-manifest-2026-11-02-bugfix.json`, #130/#131) |
| 2026-11-02 (verif-r9 bølge 3b: 8 spor) | **2837** | 277 | `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` | Orkestratoren; `failures=0 errors=0 skipped=1`; 8 grene flettet (`599809b0`…`c2d8a733`); mutation 5/5 røde (9 fejl); goldens 111 ændrede (`docs/redesign/golden-manifest-2026-11-02-r9b3b.json`, #28/#71/#128/#129) |
| 2026-11-02 (verif-r9 bølge 3: 11 spor) | **2821** | 277 | `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` | Orkestratoren; `failures=0 errors=0 skipped=1`; 11 grene flettet (`ca22ea4e`…`e7876eb3`) + rettelser; mutation 5/5 røde; goldens 159 (16 nye, 143 ændrede; `docs/redesign/golden-manifest-2026-11-02-r9b3.json`, #28/#71) |
| 2026-11-02 (verif-r9 bølge 2: 17 spor, 113 ID) | **2735** | 269 | `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` | Orkestratoren; `failures=0 errors=0 skipped=1`; 17 grene flettet + rettelser (6 compile, 3 gitter, 8 tests); goldens 280 (12 nye, 268 ændrede; `docs/redesign/golden-manifest-2026-11-02-r9b2.json`, #126) |

Historiske rækker: `docs/arkiv/2026-08-09/baseline-historik.md` (2026-10-17: 1051 / 105, frisk baseline).

## 2. Room-skema (`AppDatabase.kt`)

- **Aktuel version:** **`version = 45`** (`exportSchema = true`, skema-JSON i `app/schemas/`). Ingen `fallbackToDestructiveMigration`.

## 3. Kendte golden-afvigelser (redesign)

| Målt | Røde goldens | Kommando | Årsag | Re-record når |
|---|---|---|---|---|
| 2026-11-03 (#132) | **0 / 347 filer** | `recordRoborazziDebug` + `assembleDebug verifyDesign printTestCount` (`tests=2844 failures=0`) | rød port 76 goldens i 15 klasser, 0 unit-fejl; flueben i 10 dp-boks, kopier-ark uden ikon/undertekst, 32 forkortede tekster, mærke erstatter "Machine" (78 PNG inkl. 2 skjulte mørke); `[AUTO-BESLUTTET — kræver ejer-review]` (#132) | ejerens telefon-godkendelse |
| 2026-11-02 (bugfix) | **0 / 347 filer** | `recordRoborazziDebug` + `assembleDebug verifyDesign printTestCount` (`tests=2839 failures=0`) | datostribe færdig dag = `tertiary` cirkel + flueben i stedet for PR-bølgen (#130.1, 6 PNG), EditExercise-chips uden reserveret flueben (#131, 6 PNG inkl. skjult mørk discard-golden); cockpit-sættal ændrede 0 PNG; `[AUTO-BESLUTTET — kræver ejer-review]` (#130) | ejerens telefon-godkendelse |
| 2026-11-02 (verif-r9 bølge 3b) | **0 / 349 filer** | `recordRoborazziDebug` + `assembleDebug verifyDesign printTestCount` (`tests=2837 failures=0`) | `surfaceVariant = surfaceContainerHigh` (#128.3), `ExerciseDetailSheet` trend-delta + `"Edit exercise"` (#128.4), `HoldReason` i post-session (LOGIC-011), `"Discard"` kun i topmenu (UX-010), `"3 x 20"` pladelinje (#129.1), kompakt `Rest days`-stepper (#129.2), kompakt aktivt `ProgramCard` (#129.3), centreret `ProgressionPresetTag` (#129.4); `[AUTO-BESLUTTET — kræver ejer-review]` (#28/#71) | ejerens telefon-godkendelse |
| 2026-11-02 (verif-r9 bølge 3) | **0 / 349 filer** | `recordRoborazziDebug` + `assembleDebug verifyDesign printTestCount` (`tests=2821 failures=0`) | datostribe 12 dp lavere (UX-002), Finish direkte til rapport (UX-012), post-session uden egen topbar (UX-011), bibliotek uden slette-dialog + historik-ark (DS-012/UX-022), cockpit rest-days fra dagsliste (LOGIC-015/DS-011), neutrale labels (DS-007), numpad-kanter (A11Y-010); `[AUTO-BESLUTTET — kræver ejer-review]` (#28/#71) | ejerens telefon-godkendelse |
| 2026-11-02 (verif-r9 bølge 2) | **0 / 335 filer** | `recordRoborazziDebug` + `assembleDebug verifyDesign printTestCount` (`tests=2735 failures=0`) | design-system (chips, ikoner, gitter), datofarver (#125.1), cockpit (blok-etiketter, procentlinje), skal (bundplads, tonal Finish), post-session, programliste, AI-eksport m.fl.; ejer godkendt (#126) | ejerens telefon-godkendelse |

**Lukket måling:** `NumpadFitTest` 873dp-gaten kører igen efter #55: numpad top 449dp mod tredje sæt-rækkes bund 342,2dp = **106,8dp margin** (målt 2026-10-26).
