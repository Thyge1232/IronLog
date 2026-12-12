# Baseline (Testtal og Room-skema)

Kun aktuelle måltal (loft: **50 linjer**, maks. 5 nyeste rækker). Opdateres i **samme commit** som testtal eller Room-skema ændres (`AGENTS.md` §4). Fuld historik (`316 → 2148`) ligger i `docs/arkiv/2026-08-09/baseline-historik.md`.

## 1. Unit- og Screenshot-tests (`./gradlew printTestCount`)

- **Parallel-regel:** En subagent på en gren skriver kun sin delta (`+N` / `-N`); **Orkestratoren** måler og skriver det absolutte tal i hovedtræet efter merge og `./gradlew testDebugUnitTest printTestCount` (`results just now`).

| Dato | Antal | Suites | Kommando | Ændret af |
|---|---|---|---|---|
| 2026-12-12 (#145 Bølge 4C+4D foldable/tablet rail+2-pane, lockscreen set logging, offline widgets & API 36 ProgressStyle) | **3317** | 303 | `recordRoborazziDebug` → `testDebugUnitTest assembleDebug verifyDesign printTestCount` | Orkestratoren (swarm); `failures=0 errors=0 skipped=1`; `b4-lockglance` (`ce9797d9`) + `b4-adaptive` (`73703b5d`) + `VolumeCockpitScreen`/`AdaptiveLayoutTest`-fix; +17 tests; 2 nye goldens (`docs/redesign/golden-manifest-2026-12-12-b4cd.json`) |
| 2026-12-12 (#145 Bølge 4A+4B icon/dialog/grid sweep, Motion 0ms, a11y bounds & AP-39 Post-Peak −10%) | **3300** | 299 | `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` | Orkestratoren (swarm); `failures=0 errors=0 skipped=1`; `b4-postpeak` (`05a6adff`) + `b4-sweep` (`2e6358d2`) + `SettingsScreen` 4dp-fix; +15 tests; 48 ændrede goldens (`docs/redesign/golden-manifest-2026-12-12-b4ab.json`) |
| 2026-12-12 (#145 Bølge 3 skærme: Log, Builder, Exercises, Analytics/Settings) | **3285** | 297 | `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` | Orkestratoren (swarm); `failures=0 errors=0 skipped=1`; 4 grene flettet (`86e51436`, `bb2aca17`, `3b63c546`, `592416f4`) + wire-ups/ProgressScreen-fix; +87 tests; 254 ændrede + 15 nye goldens (`docs/redesign/golden-manifest-2026-12-12-b3.json`) |
| 2026-12-12 (#145 Bølge 2 app-skal, bundnav, timerbar, haze, transitions & deep links) | **3198** | 289 | `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` | Orkestratoren (swarm); `failures=0 errors=0 skipped=1`; `b2-nav` (`64be0de0`) + `RestTimerProgressTest`-fix; +15 tests; 24 ændrede + 5 nye − 2 forældede goldens (`docs/redesign/golden-manifest-2026-12-12-b2.json`) |
| 2026-12-12 (#145 Bølge 1 kropsvægt, service/splash/shortcuts, backup/D2D & data/timer) | **3183** | 289 | `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` | Orkestratoren (swarm); `failures=0 errors=0 skipped=1`; 4 grene flettet (`6f550c00`, `7b38ca7b`, `a4b9f300`, `d01df7c8`) + `TimerNextSetSnapshot`-kobling + `LocalFocusManager`/test-fixes; +47 tests; 18 ændrede + 3 nye goldens (`docs/redesign/golden-manifest-2026-12-12-b1.json`) |

Historiske rækker: `docs/arkiv/2026-08-09/baseline-historik.md` (2026-10-17: 1051 / 105, frisk baseline).

## 2. Room-skema (`AppDatabase.kt`)

- **Aktuel version:** **`version = 45`** (`exportSchema = true`, skema-JSON i `app/schemas/`). Ingen `fallbackToDestructiveMigration`.

## 3. Golden-status (`app/src/test/screenshots/`)

| Målt | Røde goldens | Kommando | Årsag | Re-record når |
|---|---|---|---|---|
| 2026-12-12 (#145 Bølge 4C+4D) | **0 / 378 filer** | `recordRoborazziDebug` → `testDebugUnitTest assembleDebug verifyDesign printTestCount` (`tests=3317 failures=0`) | 4C: `IronLogNavigationRail` (`>=600dp`), 2-pane `ProgramBuilder+VolumeCockpit` & `Progress` (`>=720dp`); 2 nye goldens (`foldable-840dp-dark`, `tablet-1280dp-dark`), 0 ændrede telefon-goldens (`docs/redesign/golden-manifest-2026-12-12-b4cd.json`); `[AUTO-BESLUTTET — kræver ejer-review]` (#28/#29/#71/#145) | ejerens telefon-godkendelse |
| 2026-12-12 (#145 Bølge 4A+4B) | **0 / 376 filer** | `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` (`tests=3300 failures=0`) | 4A: Lucide-ikoner i `IronLogTopBars`/`BackupScreen`, `IronLogChoiceDialog` på `EditExerciseScreen`, `IronLogSettingRow` `10->12dp`, `Skeleton` `20->24dp`; 4B: `Post-Peak Straight Sets drop` i `SettingsScreen`; 48 ændrede goldens (`docs/redesign/golden-manifest-2026-12-12-b4ab.json`); `[AUTO-BESLUTTET — kræver ejer-review]` (#28/#29/#71/#145) | ejerens telefon-godkendelse |
| 2026-12-12 (#145 Bølge 3) | **0 / 376 filer** | `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` (`tests=3285 failures=0`) | 4 screen-spor: Log (numpad landscape 304dp, warmup ramp, plate calc, calendar), Builder (inline slot cards, cockpit, starter preview), Exercises (edit/brand picker/detail), Analytics/Settings (lenses, SectionHeader stacked, share card, blocked notifications); 254 ændrede + 15 nye goldens (`docs/redesign/golden-manifest-2026-12-12-b3.json`); `[AUTO-BESLUTTET — kræver ejer-review]` (#28/#29/#71/#145) | ejerens telefon-godkendelse |
| 2026-12-12 (#145 Bølge 2) | **0 / 361 filer** | `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` (`tests=3198 failures=0`) | `nav/` skal: Lucide-bundnav (`BottomNavDestination`), `RestTimerBar` `drawRect` + stacked `4.dp` skinne + `[-15s][+15s]` menu, højde-adaptiv bundnav, `useHaze` (`API >= S`), `everySetLogged` FinishBar; 24 ændrede + 5 nye − 2 forældede goldens (`docs/redesign/golden-manifest-2026-12-12-b2.json`); `[AUTO-BESLUTTET — kræver ejer-review]` (#28/#29/#71/#145) | ejerens telefon-godkendelse |
| 2026-12-12 (#145 Bølge 1) | **0 / 358 filer** | `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` (`tests=3183 failures=0`) | `LogBodyweightSheet` (`124.85` 2x + `FlowRow` + `Lucide.Gauge`) & `BackupScreen` (topbar progress, reconnect-banner, automatisk backup flyttet op, `RestoreConfirmDialog` dato-/pas-delta); 18 ændrede + 3 nye goldens (`docs/redesign/golden-manifest-2026-12-12-b1.json`); `[AUTO-BESLUTTET — kræver ejer-review]` (#28/#29/#71/#145) | ejerens telefon-godkendelse |

**Lukket måling:** `NumpadFitTest` 873dp-gaten kører igen efter #55: numpad top 449dp mod tredje sæt-rækkes bund 342,2dp = **106,8dp margin** (målt 2026-10-26).
