# Baseline (Testtal og Room-skema)

Kun aktuelle måltal (loft: **50 linjer**, maks. 5 nyeste rækker). Opdateres i **samme commit** som testtal eller Room-skema ændres (`AGENTS.md` §1). Fuld historik (`316 → 2148`) ligger i `docs/arkiv/2026-08-09/baseline-historik.md`.

## 1. Unit- og Screenshot-tests (`./gradlew printTestCount`)

- **Parallel-regel:** En subagent på en gren skriver kun sin delta (`+N` / `-N`); **Orkestratoren** måler og skriver det absolutte tal i hovedtræet efter merge og `./gradlew testDebugUnitTest printTestCount` (`results just now`).

| Dato | Antal | Suites | Kommando | Ændret af |
|---|---|---|---|---|
| 2026-10-31 (R7+R8+K3 bølge 0–4 + state01 + kandidat #1/#11) | **2491** | 242 | `recordRoborazziDebug` → `testDebugUnitTest assembleDebug verifyDesign printTestCount` | Orkestratoren; `failures=0 errors=0 skipped=1`; alle 186 rækker + 2 ejerposter + kandidat #1/#11 lukket; Room 41→43; goldens 236 ændrede + 8 nye (manifest `docs/redesign/golden-manifest-2026-10-31-r78.json`) |
| 2026-10-29 (R5+R6 telefonfund) | **2283** | 224 | `recordRoborazziDebug` → `testDebugUnitTest assembleDebug verifyDesign verifyRoborazziDebug printTestCount` | Orkestratoren; `failures=0 errors=0 skipped=1`; T-01..T-06 fra telefontesten (#99), T-01 genmålt 24/24 på telefonen; + 2 full-prompt-tavler (overskrift); goldens 22 ændrede (manifest `docs/redesign/golden-manifest-2026-10-29-r56-tel.json`) |
| 2026-10-29 (R5+R6 bølge 4–5, afslutning) | **2275** | 221 | `recordRoborazziDebug` → `testDebugUnitTest assembleDebug verifyDesign verifyRoborazziDebug printTestCount` | Orkestratoren; `failures=0 errors=0 skipped=1`; alle fundregister-rækker lukket; 9 tests rettet til ny adfærd (`agents/r56-fix3` + 3 stubs); goldens 20 ændrede + 2 nye (manifest `docs/redesign/golden-manifest-2026-10-29-r56-b45.json`) |
| 2026-10-29 (R5+R6 bølge 3, 5 spor) | **2254** | 219 | `recordRoborazziDebug` → `testDebugUnitTest assembleDebug verifyDesign verifyRoborazziDebug printTestCount` | Orkestratoren; `failures=0 errors=0 skipped=1`; builders/reviewere på opencode (DeepSeek); 2 testrettelser (Lucide-imports, native grafik i kort-test); AI-rapport læst end-to-end; goldens 118 ændrede + 8 nye (manifest `docs/redesign/golden-manifest-2026-10-29-r56-b3.json`) |
| 2026-10-29 (R5+R6 bølge 2, 14 spor + fix) | **2206** | 213 | `recordRoborazziDebug` → `testDebugUnitTest assembleDebug verifyDesign verifyRoborazziDebug printTestCount` | Orkestratoren; `failures=0 errors=0 skipped=1`; 35+3 tests vendt til ny adfærd (`agents/r56-fix2` + 3 i hovedtræet); #96 e1RM fjernet fra biblioteket; goldens 54 ændrede (manifest `docs/redesign/golden-manifest-2026-10-29-r56-b2.json`) |

Historiske rækker: `docs/arkiv/2026-08-09/baseline-historik.md` (2026-10-17: 1051 / 105, frisk baseline).

## 2. Room-skema (`AppDatabase.kt`)

- **Aktuel version:** **`version = 43`** (`exportSchema = true`, skema-JSON i `app/schemas/`). Ingen `fallbackToDestructiveMigration`.

## 3. Kendte golden-afvigelser (redesign)

| Målt | Røde goldens | Kommando | Årsag | Re-record når |
|---|---|---|---|---|
| 2026-10-31 (R7+R8+K3) | **0 / 327** | `recordRoborazziDebug` + `testDebugUnitTest assembleDebug verifyDesign printTestCount` (`tests=2491 failures=0`) | R7+R8+K3 bølge 0–4 + state01: Today/sætrække/numpad, Program/bygger/chips, Progress (`kg \| ×BW`, arkoverskrifter, farver), Volume/Library/Settings, AI-eksport, + 8 nye screenshot-tavler (`T1`); `[AUTO-BESLUTTET — kræver ejer-review]` (#28/#71/#106) | ejerens telefon-test efter runden |
| 2026-10-29 (R5+R6 telefonfund) | **0 / 319** | `recordRoborazziDebug` + `verifyRoborazziDebug printTestCount` (`tests=2282 failures=0`) | datostribe-etiket fast højde, kort-undertitel, AI-eksportens Volume-tekst; `[AUTO-BESLUTTET — kræver ejer-review]` (#99) | — |
| 2026-10-29 (R5+R6 bølge 4–5) | **0 / 319** | `recordRoborazziDebug` + `verifyRoborazziDebug printTestCount` (`tests=2275 failures=0`) | stepper pill-form, Today-bar ikon 22dp, numpad-advarsel 640dp, completed-format, Progress 6M/1Y-captions; `[AUTO-BESLUTTET — kræver ejer-review]` (#28/#71/#92) | telefon-test (#99) |
| 2026-10-29 (R5+R6 bølge 3) | **0 / 317** | `recordRoborazziDebug` + `verifyRoborazziDebug printTestCount` (`tests=2254 failures=0`) | rod-header (Settings yderst), programkort centreret, Straight sets på forsiden (#97), knapper én pill-form, numpad-advarsel, Next time "100 → 102.5 kg", survey-fejl, hviletid i kortmenu, ét målformat; `[AUTO-BESLUTTET — kræver ejer-review]` (#28/#71/#92) | ejerens telefon-test efter runden |
| 2026-10-29 (R5+R6 bølge 2) | **0 / 309** | `recordRoborazziDebug` + `verifyRoborazziDebug printTestCount` (`tests=2206 failures=0`) | AI-eksport (undo-linje, PeriodChips), bibliotek uden e1RM (#96), timerknapper, picker/Custom-genveje, programbygger (Untitled, Make active), Progress (periodenavn, PeriodChips), muskelmål; `[AUTO-BESLUTTET — kræver ejer-review]` (#28/#71/#92) | ejerens telefon-test efter runden |

**Lukket måling:** `NumpadFitTest` 873dp-gaten kører igen efter #55: numpad top 449dp mod tredje sæt-rækkes bund 342,2dp = **106,8dp margin** (målt 2026-10-26).
