# Baseline (Testtal og Room-skema)

Kun aktuelle måltal (loft: **50 linjer**, maks. 5 nyeste rækker). Opdateres i **samme commit** som testtal eller Room-skema ændres (`AGENTS.md` §1). Fuld historik (`316 → 2148`) ligger i `docs/arkiv/2026-08-09/baseline-historik.md`.

## 1. Unit- og Screenshot-tests (`./gradlew printTestCount`)

- **Parallel-regel:** En subagent på en gren skriver kun sin delta (`+N` / `-N`); **Orkestratoren** måler og skriver det absolutte tal i hovedtræet efter merge og `./gradlew testDebugUnitTest printTestCount` (`results just now`).

| Dato | Antal | Suites | Kommando | Ændret af |
|---|---|---|---|---|
| 2026-11-02 (verif-r9 bølge 2: 17 spor, 113 ID) | **2735** | 269 | `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` | Orkestratoren; `failures=0 errors=0 skipped=1`; 17 grene flettet + rettelser (6 compile, 3 gitter, 8 tests); goldens 280 (12 nye, 268 ændrede; `docs/redesign/golden-manifest-2026-11-02-r9b2.json`, #126) |
| 2026-11-02 (verif-r9 bølge 1: LOGIC-001/002/003, UX-001, A11Y-001) | **2553** | 245 | `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` | Orkestratoren; `failures=0 errors=0 skipped=1`; 4 grene flettet, +8 tests; mutation af 3 regler gav 5 røde; goldens 8 ændrede (`docs/redesign/golden-manifest-2026-11-02-r9b1.json`) |
| 2026-11-01 (K4 + IMPL + #120 high-rep dæmpning) | **2545** | 244 | `testDebugUnitTest assembleDebug verifyDesign printTestCount` | Orkestratoren; `failures=0 errors=0 skipped=1`; alle 81 rækker fra `review-kode-4.md` + `implementation_log.md` (10 spor flettet) + high-rep dæmpning `> 10` effektive reps i `OneRMCalculator`; Room 44→45; 0 røde goldens |
| 2026-11-01 (#116 peri-slim) | **2516** | 246 | `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` | Orkestratoren; `failures=0 errors=0 skipped=1`; merge `5372048a`; periodisering som én linje + Set as current, builder-chip fjernet; goldens 31 ændrede (`docs/redesign/golden-manifest-2026-11-01-peri-slim.json`) |
| 2026-11-01 (peri-cockpit: periodisering inline i cockpit) | **2519** | 246 | `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` | Orkestratoren; `failures=0 errors=0 skipped=1`; merge `83b66a0e`, KpiDashboard fjernet, PeriodizationPanel inline; goldens 21 ændrede (`docs/redesign/golden-manifest-2026-11-01-peri.json`) |

Historiske rækker: `docs/arkiv/2026-08-09/baseline-historik.md` (2026-10-17: 1051 / 105, frisk baseline).

## 2. Room-skema (`AppDatabase.kt`)

- **Aktuel version:** **`version = 45`** (`exportSchema = true`, skema-JSON i `app/schemas/`). Ingen `fallbackToDestructiveMigration`.

## 3. Kendte golden-afvigelser (redesign)

| Målt | Røde goldens | Kommando | Årsag | Re-record når |
|---|---|---|---|---|
| 2026-11-02 (verif-r9 bølge 2) | **0 / 335 filer** | `recordRoborazziDebug` + `assembleDebug verifyDesign printTestCount` (`tests=2735 failures=0`) | design-system (chips, ikoner, gitter), datofarver (#125.1), cockpit (blok-etiketter, procentlinje), skal (bundplads, tonal Finish), post-session, programliste, AI-eksport m.fl.; ejer godkendt (#126) | ejerens telefon-godkendelse |
| 2026-11-02 (verif-r9 bølge 1) | **0 / 327** | `recordRoborazziDebug` + `assembleDebug verifyDesign printTestCount` (`tests=2553 failures=0`) | timerknapper `primaryContainer`/`onPrimaryContainer` uden kant (A11Y-001, 6 PNG); fremrykning over NextSessionCard i sidste pas (UX-001, 2 PNG); `[AUTO-BESLUTTET — kræver ejer-review]` (#28/#71) | ejerens telefon-godkendelse |
| 2026-11-01 (#116 peri-slim) | **0 / 327** | `recordRoborazziDebug` + `assembleDebug verifyDesign printTestCount` (`tests=2516 failures=0`) | cockpit: én linje `×vol · RPE[ · back-offs]` + Set as current; builder uden periodiserings-chip; `[AUTO-BESLUTTET — kræver ejer-review]` (#28/#71/#116) | ejerens telefon-godkendelse |
| 2026-11-01 (peri-cockpit) | **0 / 327** | `recordRoborazziDebug` + `assembleDebug verifyDesign printTestCount` (`tests=2519 failures=0`) | Planned/target-kort fjernet, periodiseringspanel inline i Cycle & block, bundark → kort-wrapper (mørk wrapper rettet til fuld skærm); `[AUTO-BESLUTTET — kræver ejer-review]` (#28/#71) | ejerens telefon-godkendelse |
| 2026-10-31 (#107/#109–#114) | **0 / 327** | `recordRoborazziDebug` + `assembleDebug verifyDesign printTestCount` (`tests=2518 failures=0`) | timer-pille 72dp (#107), periodiseringsark (#109), sparkline (#110), dagvælger (#111), Best this period (#112), cookie i datostribe (#114); `[AUTO-BESLUTTET — kræver ejer-review]`, ejeren bad om optagelse | ejerens telefon-godkendelse |
| 2026-10-29 (R5+R6 telefonfund) | **0 / 319** | `recordRoborazziDebug` + `verifyRoborazziDebug printTestCount` (`tests=2282 failures=0`) | datostribe-etiket fast højde, kort-undertitel, AI-eksportens Volume-tekst; `[AUTO-BESLUTTET — kræver ejer-review]` (#99) | — |

**Lukket måling:** `NumpadFitTest` 873dp-gaten kører igen efter #55: numpad top 449dp mod tredje sæt-rækkes bund 342,2dp = **106,8dp margin** (målt 2026-10-26).
