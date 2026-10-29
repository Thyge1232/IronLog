# Baseline (Testtal og Room-skema)

Kun aktuelle måltal (loft: **50 linjer**, maks. 5 nyeste rækker). Opdateres i **samme commit** som testtal eller Room-skema ændres (`AGENTS.md` §1). Fuld historik (`316 → 1051`) ligger i `docs/arkiv/2026-08-09/baseline-historik.md`.

## 1. Unit- og Screenshot-tests (`./gradlew printTestCount`)

- **Parallel-regel:** En subagent på en gren skriver kun sin delta (`+N` / `-N`); **Orkestratoren** måler og skriver det absolutte tal i hovedtræet efter merge og `./gradlew testDebugUnitTest printTestCount` (`results just now`).

| Dato | Antal | Suites | Kommando | Ændret af |
|---|---|---|---|---|
| 2026-10-29 (R5+R6 bølge 3, 5 spor) | **2254** | 219 | `recordRoborazziDebug` → `testDebugUnitTest assembleDebug verifyDesign verifyRoborazziDebug printTestCount` | Orkestratoren; `failures=0 errors=0 skipped=1`; builders/reviewere på opencode (DeepSeek); 2 testrettelser (Lucide-imports, native grafik i kort-test); AI-rapport læst end-to-end; goldens 118 ændrede + 8 nye (manifest `docs/redesign/golden-manifest-2026-10-29-r56-b3.json`) |
| 2026-10-29 (R5+R6 bølge 2, 14 spor + fix) | **2206** | 213 | `recordRoborazziDebug` → `testDebugUnitTest assembleDebug verifyDesign verifyRoborazziDebug printTestCount` | Orkestratoren; `failures=0 errors=0 skipped=1`; 35+3 tests vendt til ny adfærd (`agents/r56-fix2` + 3 i hovedtræet); #96 e1RM fjernet fra biblioteket; goldens 54 ændrede (manifest `docs/redesign/golden-manifest-2026-10-29-r56-b2.json`) |
| 2026-10-29 (R5+R6 bølge 1, 20 spor + fix) | **2148** | 206 | `recordRoborazziDebug` → `testDebugUnitTest assembleDebug verifyDesign verifyRoborazziDebug printTestCount` | Orkestratoren; `failures=0 errors=0 skipped=1`; 13 tests vendt til ny adfærd (`agents/r56-fix1`), 2 integrationsrettelser; goldens 226 ændrede + 22 nye + 4 slettede (manifest `docs/redesign/golden-manifest-2026-10-29-r56-b1.json`) |
| 2026-10-29 (R5+R6 bølge 0: VM-deling) | **2021** | 199 | `testDebugUnitTest assembleDebug verifyDesign verifyRoborazziDebug printTestCount` | Orkestratoren @ `faa960bc`; ren flyt af de to ViewModels; `failures=0 errors=0 skipped=1`; 0 / 295 røde goldens |
| 2026-10-29 (p4+p5, 13 grene) | **2021** | 199 | `testDebugUnitTest assembleDebug verifyDesign printTestCount` → `recordRoborazziDebug` → `assembleDebug verifyDesign printTestCount` | Orkestratoren; `failures=0` efter 2 testrettelser (BackupRoundTrip-sortering, volume-cockpit-ripple); 61 goldens (51 ændrede + 10 nye), manifest `docs/redesign/golden-manifest-2026-10-29-p4p5.json` |

Historiske rækker: `docs/arkiv/2026-08-09/baseline-historik.md` (2026-10-17: 1051 / 105, frisk baseline).

## 2. Room-skema (`AppDatabase.kt`)

- **Aktuel version:** **`version = 41`** (`exportSchema = true`, skema-JSON i `app/schemas/`). Ingen `fallbackToDestructiveMigration`.

## 3. Kendte golden-afvigelser (redesign)

| Målt | Røde goldens | Kommando | Årsag | Re-record når |
|---|---|---|---|---|
| 2026-10-29 (R5+R6 bølge 3) | **0 / 317** | `recordRoborazziDebug` + `verifyRoborazziDebug printTestCount` (`tests=2254 failures=0`) | rod-header (Settings yderst), programkort centreret, Straight sets på forsiden (#97), knapper én pill-form, numpad-advarsel, Next time "100 → 102.5 kg", survey-fejl, hviletid i kortmenu, ét målformat; `[AUTO-BESLUTTET — kræver ejer-review]` (#28/#71/#92) | ejerens telefon-test efter runden |
| 2026-10-29 (R5+R6 bølge 2) | **0 / 309** | `recordRoborazziDebug` + `verifyRoborazziDebug printTestCount` (`tests=2206 failures=0`) | AI-eksport (undo-linje, PeriodChips), bibliotek uden e1RM (#96), timerknapper, picker/Custom-genveje, programbygger (Untitled, Make active), Progress (periodenavn, PeriodChips), muskelmål; `[AUTO-BESLUTTET — kræver ejer-review]` (#28/#71/#92) | ejerens telefon-test efter runden |
| 2026-10-29 (R5+R6 bølge 1) | **0 / 311** | `recordRoborazziDebug` + `verifyRoborazziDebug printTestCount` (`tests=2148 failures=0`) | Today (muskellinje, datostribe uden legende, tom/next-up/partial), sætrække, post-session, Progress-ark, bibliotek, editor, volume (Block Status væk, bånd), knapper/stepper/kort; `[AUTO-BESLUTTET — kræver ejer-review]` (#28/#71/#92) | ejerens telefon-test efter runden |
| 2026-10-29 (p4+p5) | **0 / 295** | `recordRoborazziDebug` + `assembleDebug verifyDesign printTestCount` (1 rød: ustabil ripple → rettet, 2× `verifyRoborazziDebug --rerun-tasks` grøn) | 61 goldens: flueben 3dp, Next time/finish-bekræftelse, SlotEdit/Custom-preview, picker-undertekst, e1RM-mærke, PR inline, fast footer; `[AUTO-BESLUTTET — kræver ejer-review]` (#28/#71) | ejerens UI-review (`reviewprompt.md`) eller telefon-test |
| 2026-10-29 (fase 3 + kandidater) | **0 / 287** | `recordRoborazziDebug --rerun-tasks` + `verifyRoborazziDebug printTestCount` (`tests=1934 failures=0`) | 43 aendrede + 1 ny (`volume-cockpit-empty-dark`); de 12 no-op 650-fjernelser er pixel-identiske; aarsager: programkortets bloknavn, saet-raekkens `activeCell`, moerk tom-tilstand, deload-badge, progression-spring, no-op-vaegte; `[AUTO-BESLUTTET — kraever ejer-review]` (#28/#71) - **ejeren tester paa telefonen** | telefon-test (fase 3, trin 3) |

**Lukket måling:** `NumpadFitTest` 873dp-gaten kører igen efter #55: numpad top 449dp mod tredje sæt-rækkes bund 342,2dp = **106,8dp margin** (målt 2026-10-26).
