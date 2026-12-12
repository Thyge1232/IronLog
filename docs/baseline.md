# Baseline (Testtal og Room-skema)

Kun aktuelle måltal (loft: **50 linjer**, maks. 5 nyeste rækker). Opdateres i **samme commit** som testtal eller Room-skema ændres (`AGENTS.md` §4). Fuld historik (`316 → 2148`) ligger i `docs/arkiv/2026-08-09/baseline-historik.md`.

## 1. Unit- og Screenshot-tests (`./gradlew printTestCount`)

- **Parallel-regel:** En subagent på en gren skriver kun sin delta (`+N` / `-N`); **Orkestratoren** måler og skriver det absolutte tal i hovedtræet efter merge og `./gradlew testDebugUnitTest printTestCount` (`results just now`).

| Dato | Antal | Suites | Kommando | Ændret af |
|---|---|---|---|---|
| 2026-12-12 (#145 Bølge 1 kropsvægt, service/splash/shortcuts, backup/D2D & data/timer) | **3183** | 289 | `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` | Orkestratoren (swarm); `failures=0 errors=0 skipped=1`; 4 grene flettet (`6f550c00`, `7b38ca7b`, `a4b9f300`, `d01df7c8`) + `TimerNextSetSnapshot`-kobling + `LocalFocusManager`/test-fixes; +47 tests; 18 ændrede + 3 nye goldens (`docs/redesign/golden-manifest-2026-12-12-b1.json`) |
| 2026-12-12 (#145 Bølge 0b designsystem, primitiver & CardContainer) | **3136** | 287 | `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` | Orkestratoren (swarm); `failures=0 errors=0 skipped=1`; 3 grene flettet (`b9144b09`, `e5f47e66`, `48be2383`) + dialog-/numpad-fix; +20 tests; 306 ændrede goldens (`docs/redesign/golden-manifest-2026-12-12-b0b.json`) |
| 2026-12-12 (#145 Bølge 0a megafil-split & coordinator-udtræk) | **3116** | 284 | `compileDebugUnitTestKotlin designRules` → `testDebugUnitTest assembleDebug verifyDesign printTestCount --continue` | Orkestratoren (swarm); `failures=0 errors=0 skipped=1`; 3 grene flettet (`cd4c16b2`, `55fbe0e6`, `7a9942c8`) + eksplicit typefix; +12 tests (`WorkoutSetCompletionCoordinatorTest`); 0 golden diffs |
| 2026-12-09 (#144 UI/UX v2 Fase A–D: palette, tokens, log/rest/numpad, post-session, cockpit, programs/pickers/AI/nav, analytics/starters/SAF) | **3104** | 283 | `recordRoborazziDebug` → `assembleDebug assembleProfile verifyDesign printTestCount --continue` | Orkestratoren (swarm); `failures=0 errors=0 skipped=1`; 4 bølger flettet (`30bd026d`…`698bfdd1`) + test-/kant-fixes (`b7ceefe2`, `171778b9`); +164 tests; 319 ændrede + 8 nye goldens (`docs/redesign/golden-manifest-2026-12-09-ux-v2.json`) |
| 2026-12-08 (#141 fuld kodebase-audit: bugs + Flow/Compose-optimeringer) | **2940** | 278 | `testDebugUnitTest assembleDebug verifyDesign printTestCount --continue` | Orkestratoren (swarm); `failures=0 errors=0 skipped=1`; 6 verified grene flettet (`206d6707`…`a84769df`) + cross-track wire-ups (`7b5078e4`) + integration fixes (`29441b53`); +84 tests; 0 golden diffs |

Historiske rækker: `docs/arkiv/2026-08-09/baseline-historik.md` (2026-10-17: 1051 / 105, frisk baseline).

## 2. Room-skema (`AppDatabase.kt`)

- **Aktuel version:** **`version = 45`** (`exportSchema = true`, skema-JSON i `app/schemas/`). Ingen `fallbackToDestructiveMigration`.

## 3. Golden-status (`app/src/test/screenshots/`)

| Målt | Røde goldens | Kommando | Årsag | Re-record når |
|---|---|---|---|---|
| 2026-12-12 (#145 Bølge 1) | **0 / 358 filer** | `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` (`tests=3183 failures=0`) | `LogBodyweightSheet` (`124.85` 2x + `FlowRow` + `Lucide.Gauge`) & `BackupScreen` (topbar progress, reconnect-banner, automatisk backup flyttet op, `RestoreConfirmDialog` dato-/pas-delta); 18 ændrede + 3 nye goldens (`docs/redesign/golden-manifest-2026-12-12-b1.json`); `[AUTO-BESLUTTET — kræver ejer-review]` (#28/#29/#71/#145) | ejerens telefon-godkendelse |
| 2026-12-12 (#145 Bølge 0b) | **0 / 355 filer** | `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` (`tests=3136 failures=0`) | Globalt designsystem & primitiver (`Theme.kt`, `CardContainer`, monoton Light-rampe, `IronLogTypography`, `IronLogDialogs`, `SkeletonBox` uden inner border); 306 ændrede goldens (`docs/redesign/golden-manifest-2026-12-12-b0b.json`); `[AUTO-BESLUTTET — kræver ejer-review]` (#28/#29/#71/#145) | ejerens telefon-godkendelse |
| 2026-12-12 (#145 Bølge 0a) | **0 / 355 filer** | `testDebugUnitTest assembleDebug verifyDesign printTestCount --continue` (`tests=3116 failures=0`) | Rent megafil-split & coordinator-udtræk (0 visuelle ændringer, 0 re-records) | — |
| 2026-12-09 (#144) | **0 / 355 filer** | `recordRoborazziDebug` → `assembleDebug assembleProfile verifyDesign printTestCount --continue` (`tests=3104 failures=0`) | UI/UX v2 Fase A–D: Slate-Surface palette/tokens, numpad/rest/post-session/cockpit/programs/pickers/AI/nav/analytics/starters/SAF; 319 ændrede + 8 nye goldens (`docs/redesign/golden-manifest-2026-12-09-ux-v2.json`); `[AUTO-BESLUTTET — kræver ejer-review]` (#28/#29/#71/#144) | ejerens telefon-godkendelse |
| 2026-12-08 (#141) | **0 / 347 filer** | `testDebugUnitTest assembleDebug verifyDesign printTestCount --continue` (`tests=2940 failures=0`) | Fuld kodebase-audit + bugfix-/optimeringsrunde (0 visuelle ændringer, 0 re-records) | — |

**Lukket måling:** `NumpadFitTest` 873dp-gaten kører igen efter #55: numpad top 449dp mod tredje sæt-rækkes bund 342,2dp = **106,8dp margin** (målt 2026-10-26).
