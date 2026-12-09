# Baseline (Testtal og Room-skema)

Kun aktuelle måltal (loft: **50 linjer**, maks. 5 nyeste rækker). Opdateres i **samme commit** som testtal eller Room-skema ændres (`AGENTS.md` §4). Fuld historik (`316 → 2148`) ligger i `docs/arkiv/2026-08-09/baseline-historik.md`.

## 1. Unit- og Screenshot-tests (`./gradlew printTestCount`)

- **Parallel-regel:** En subagent på en gren skriver kun sin delta (`+N` / `-N`); **Orkestratoren** måler og skriver det absolutte tal i hovedtræet efter merge og `./gradlew testDebugUnitTest printTestCount` (`results just now`).

| Dato | Antal | Suites | Kommando | Ændret af |
|---|---|---|---|---|
| 2026-12-09 (#144 UI/UX v2 Fase A–D: palette, tokens, log/rest/numpad, post-session, cockpit, programs/pickers/AI/nav, analytics/starters/SAF) | **3104** | 283 | `recordRoborazziDebug` → `assembleDebug assembleProfile verifyDesign printTestCount --continue` | Orkestratoren (swarm); `failures=0 errors=0 skipped=1`; 4 bølger flettet (`30bd026d`…`698bfdd1`) + test-/kant-fixes (`b7ceefe2`, `171778b9`); +164 tests; 319 ændrede + 8 nye goldens (`docs/redesign/golden-manifest-2026-12-09-ux-v2.json`) |
| 2026-12-08 (#141 fuld kodebase-audit: bugs + Flow/Compose-optimeringer) | **2940** | 278 | `testDebugUnitTest assembleDebug verifyDesign printTestCount --continue` | Orkestratoren (swarm); `failures=0 errors=0 skipped=1`; 6 verified grene flettet (`206d6707`…`a84769df`) + cross-track wire-ups (`7b5078e4`) + integration fixes (`29441b53`); +84 tests; 0 golden diffs |
| 2026-11-03 (#140 AI-prompt uden støj + afkortet rotation pro-rates) | **2856** | 277 | `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` | Orkestratoren; `failures=0 errors=0 skipped=1`; 2 grene flettet (`d12fd79f`, `c0c4791c`) + review-fund (rotationslængde = længste række, DIRECTIVE uden "adherence") + compile-fix (`Map.mapIndexed`) + skærpet warm-up-assert; goldens 2 (`docs/redesign/golden-manifest-2026-11-03-140.json`) |
| 2026-11-03 (#135-#139: gråt flueben, "8RM 100 kg", rep-rekord-PR i Key lifts og Best this period, centreret "Add exercise") | **2848** | 277 | `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` | Orkestratoren; `failures=0 errors=0 skipped=1`; rød port 44 goldens, 0 unit; +4 tests (rep-PR); goldens 46 ændrede (`docs/redesign/golden-manifest-2026-11-03-135.json`) |
| 2026-11-03 (#133 golden-review-fund: Optional, AI-status 2 linjer, Key lifts-undertekst) | **2844** | 277 | `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` | Orkestratoren; `failures=0 errors=0 skipped=1`; rød port 34 goldens, 0 unit; goldens 34 ændrede (`docs/redesign/golden-manifest-2026-11-03-133.json`, #133) |

Historiske rækker: `docs/arkiv/2026-08-09/baseline-historik.md` (2026-10-17: 1051 / 105, frisk baseline).

## 2. Room-skema (`AppDatabase.kt`)

- **Aktuel version:** **`version = 45`** (`exportSchema = true`, skema-JSON i `app/schemas/`). Ingen `fallbackToDestructiveMigration`.

## 3. Golden-status (`app/src/test/screenshots/`)

| Målt | Røde goldens | Kommando | Årsag | Re-record når |
|---|---|---|---|---|
| 2026-12-09 (#144) | **0 / 355 filer** | `recordRoborazziDebug` → `assembleDebug assembleProfile verifyDesign printTestCount --continue` (`tests=3104 failures=0`) | UI/UX v2 Fase A–D: Slate-Surface palette/tokens, numpad/rest/post-session/cockpit/programs/pickers/AI/nav/analytics/starters/SAF; 319 ændrede + 8 nye goldens (`docs/redesign/golden-manifest-2026-12-09-ux-v2.json`); `[AUTO-BESLUTTET — kræver ejer-review]` (#28/#29/#71/#144) | ejerens telefon-godkendelse |
| 2026-12-08 (#141) | **0 / 347 filer** | `testDebugUnitTest assembleDebug verifyDesign printTestCount --continue` (`tests=2940 failures=0`) | Fuld kodebase-audit + bugfix-/optimeringsrunde (0 visuelle ændringer, 0 re-records) | — |
| 2026-11-03 (#140) | **0 / 347 filer** | `recordRoborazziDebug` + `assembleDebug verifyDesign printTestCount` (`tests=2856 failures=0`) | fuld AI-prompt-ark viser den kortere prompt (#140) | ejerens telefon-godkendelse |
| 2026-11-03 (#135-#139) | **0 / 347 filer** | `recordRoborazziDebug` + `assembleDebug verifyDesign printTestCount` (`tests=2848 failures=0`) | datostribens flueben gråt uden cirkel (#135), Key lifts `"8RM 100 kg"` (#136), PR-mærke = rep-rekord i Key lifts og Best this period (#137/#139), "Add exercise" centreret og grå (#138) | ejerens telefon-godkendelse |
| 2026-11-03 (#133) | **0 / 347 filer** | `recordRoborazziDebug` + `assembleDebug verifyDesign printTestCount` (`tests=2844 failures=0`) | "Optional" i Session metrics, AI-eksportens status på 2 linjer, Key lifts `"e1RM · 12 weeks"` (RPE 8-forklaring kun i øvelsesarket); ejerbeslutning #133 | ejerens telefon-godkendelse |

**Lukket måling:** `NumpadFitTest` 873dp-gaten kører igen efter #55: numpad top 449dp mod tredje sæt-rækkes bund 342,2dp = **106,8dp margin** (målt 2026-10-26).
