# Baseline (Testtal og Room-skema)

Kun aktuelle måltal (loft: **50 linjer**, maks. 5 nyeste rækker). Opdateres i **samme commit** som testtal eller Room-skema ændres (`AGENTS.md` §1). Fuld historik (`316 → 1051`) ligger i `docs/arkiv/2026-08-09/baseline-historik.md`.

## 1. Unit- og Screenshot-tests (`./gradlew printTestCount`)

- **Parallel-regel:** En subagent på en gren skriver kun sin delta (`+N` / `-N`); **Argon** måler og skriver det absolutte tal på `main` efter merge og `./gradlew testDebugUnitTest printTestCount` (`results just now`).

| Dato | Antal | Suites | Kommando | Ændret af |
|---|---|---|---|---|
| 2026-10-25 | **1112** | 110 | `./gradlew testDebugUnitTest assembleDebug verifyDesign verifyRoborazziDebug printTestCount --continue` (gren `redesign` @ `51e3649`), derefter samme port @ `19083f9` | Argon efter runde C2 + `t-afbrudt` (+5: 2 domæne/VM, 1 kort-tekst, 2 screenshot); `failures=19` = alle goldens, 0 efter re-record, `results just now` |
| 2026-10-25 | **1107** | 110 | `./gradlew testDebugUnitTest assembleDebug verifyDesign verifyRoborazziDebug printTestCount --continue` (gren `redesign` @ `5fd9245`), derefter samme port @ `7c6af6e` | Argon efter runde S2 (−1: cockpit −2, builder +1); `failures=26` = alle goldens, 0 efter re-record, `results just now` |
| 2026-10-25 | **1108** | 110 | `./gradlew testDebugUnitTest assembleDebug verifyDesign verifyRoborazziDebug printTestCount --continue` (gren `redesign` @ `8bda433`) | Argon efter runde S1 (+14: 12 screenshot, 2 semantik); før re-record `failures=36` = 34 goldens + 2 CopyHistory-test (rettet); `failures=0`, `results just now` |
| 2026-10-25 | **1094** | 109 | `./gradlew testDebugUnitTest assembleDebug verifyDesign verifyRoborazziDebug printTestCount --continue` (gren `redesign` @ `6142a46`) | Argon efter runde K1 (+10 screenshot); compile-fix `da76f34`, form-fix `a1e68cf`; 16 goldens optaget, `failures=0`, `results just now` |
| 2026-10-25 | **1084** | 107 | `./gradlew testDebugUnitTest assembleDebug verifyDesign verifyRoborazziDebug printTestCount --continue` (gren `redesign` @ `ef33df3`), derefter samme port @ `79f2874` | Argon efter runde S4 (+10 screenshot); `failures=15` = alle goldens, 0 efter re-record, `results just now` |

Historiske rækker: `docs/arkiv/2026-08-09/baseline-historik.md` (2026-10-17: 1051 / 105, frisk baseline).

## 2. Room-skema (`AppDatabase.kt`)

- **Aktuel version:** **`version = 41`** (`exportSchema = true`, skema-JSON i `app/schemas/`). Ingen `fallbackToDestructiveMigration`.

## 3. Kendte golden-afvigelser (redesign)

| Målt | Røde goldens | Kommando | Årsag | Re-record når |
|---|---|---|---|---|
| 2026-10-25 | **0 / 127** — [AUTO-BESLUTTET — kræver ejer-review] 17 ændrede + 2 nye optaget `19083f9` (#28) | fuld port på `redesign` @ `19083f9` | C2 (#35): udvidet kort uden ugestribe/bundbar, kompakt timer, SET-kolonne, dagfaner, back-off-tekst, bibliotek uden muskler | — |
| 2026-10-25 | **0 / 125** — [AUTO-BESLUTTET — kræver ejer-review] 24 ændrede + 2 nye optaget `7c6af6e` (#28) | fuld port på `redesign` @ `7c6af6e` | S2: programliste, builder, slot-ark, nyt program, progressions-/periodiseringsark, cockpit, muskelmål | — |
| 2026-10-25 | **0 / 123** — [AUTO-BESLUTTET — kræver ejer-review] 24 ændrede + 12 nye optaget `8bda433` (#28) | fuld port på `redesign` @ `8bda433` | S1: Today/Log, sæt-rækker/numpad, efter træning, survey, kopiér historik | — |
| 2026-10-25 | **0 / 111** — [AUTO-BESLUTTET — kræver ejer-review] 6 ændrede + 10 nye optaget `6142a46` (#28) | fuld port på `redesign` @ `6142a46` | K1: sæt-statusform, Undo-snackbar, ugestribe, timer-bar, muskelbar; Today/sæt-rækker | — |
| 2026-10-25 | **0 / 101** — [AUTO-BESLUTTET — kræver ejer-review] 5 ændrede + 10 nye optaget `79f2874` (#28) | fuld port på `redesign` @ `ef33df3` | S4: Progress, kropsvægt-/key-lift-ark, AI export, AI-picker, import-faner (segment-faner, headlineMedium) | — |
| 2026-10-25 | **0 / 91** — [AUTO-BESLUTTET — kræver ejer-review] 13 ændrede + 10 nye optaget `46039ee` (#28) | fuld port på `redesign` @ `cf0e8ce` | S3/S5: bibliotek, opret øvelse, brand, Picker, Settings, Backup, gendannelse; delt FAB/søgefelt (Programs, Builder, `sl-sheet`) | — |
| 2026-10-25 | **0 / 81** — [AUTO-BESLUTTET — kræver ejer-review] 9 ændrede + 6 nye optaget `9d06d42` (#28) | fuld port på `redesign` @ `fc51abc` | K2: chips `secondaryContainer`/outline, dialog-ikon 48dp, skelet/tom-flader | — |
| 2026-10-25 | **0 / 75** — [AUTO-BESLUTTET — kræver ejer-review] alle 75 re-recordet `0ef1e94` (#28) | fuld port på `redesign` @ `0ef1e94` | T1a C1-farver + T1b Roboto Flex/typeskala | — |
| 2026-10-24 | **75 / 75** | fuld port på `redesign` @ `5cacac6` | T1a: C1-farveroller og radier i `Theme.kt` (#26) | re-recordet 2026-10-25 (rækken over) |
| 2026-10-24 | **0 / 75** (runde 7: 2 nye per-side `56a501b`, AUTO-BESLUTTET) | fuld port på `redesign` @ `56a501b` | J: "Per side"-linjen dækket | — |
| 2026-10-24 | **0 / 73** (runde 6: progress-screen ×2 re-recordet `b38502d`, ejer-godkendt) | fuld port på `redesign` @ `b38502d` | G: Key lifts "Edit", Whole body "Log weight" | — |
| 2026-10-24 | **0 / 73** (runde 5: 12 slettede med `AnalyticsScreen.kt`, 4 re-recordet `08359e9`, ejer-godkendt) | fuld port på `redesign` @ `08359e9` | B2 progression-ark ×2 (ny række), D workout-session-active ×2 (sætkolonne 72dp) | — |
