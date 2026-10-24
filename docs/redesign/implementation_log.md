# Redesign — implementation_log

## Køreplan C1 (målbillede v3, fastlåst #26)

Én runde = 1–2 rækker; hver række kræver ejer-"Go" og lukkes i samme commit som fletningen (`levering-og-efterproevning`). Facit = tavlerne i `handoffs/maalbillede-v3/`; afvigelse = kandidatfund. Ingen ny logik (RD-R1/R2); mutation pr. S-række: ingen logik ændret.

| ID | Trin | Facit (tavler) | Artefakt | Accept | Afh. | Status |
|---|---|---|---|---|---|---|
| T1a | M3-farveroller (2 × 36), warning*/activeCell*, hjørneradier | `Fundament.dc.html` | `ui/theme/Theme.kt`, `DESIGN.md`, `app/build.gradle.kts` (`checkDesignSync`) | `verifyDesign` grøn bortset fra goldens; røde goldens talt i `baseline.md` §3 | — | [I GANG agents/t1a-farver] |
| T1b | Roboto Flex variabel (`res/font`, GRAD −25 mørkt, vægte 500/650/800, `tnum`) + motion-tokens | `Fundament.dc.html` (typeskala, bevægelse) | `Theme.kt`, `DESIGN.md`, `res/font/` | som T1a; `InterFontFamily`/`DataFontFamily` 0 kald | T1a | [ÅBEN] |
| T2 | 4dp-gitter som regel i `designRules` | `Fundament.dc.html` (4dp-gitter) | `gradle/design-rules.gradle.kts` | mutation: `10.dp` i en skærmfil → `designRules` rød | T1a | [ÅBEN] |
| K1 | Træningskomponenter: sæt-celle (cirkel → firkant → cookie-9), ugestribe, timer-bar, muskelbar, Undo-snackbar | `C1-Today-v4`, `C1-Today-End`, `Fundament` (træningssemantik) | `ui/components/*.kt` + Roborazzi mørk/lys | nye goldens godkendt af ejer; `detect_antipatterns.py` 0 | T1b | [ÅBEN] |
| K2 | Skeletter: ark, dialog, valg-chips, tom/indlæser | `C1-Sheet-*`, `C1-Dialog-*`, `C1-Log-Empty-*`, `C1-Log-Loading` | `ui/components/*.kt` + Roborazzi | som K1 | T1b | [ÅBEN] |
| S1 | Today/Log, sæt-editor, hvile + notifikation, efter træning | `C1-Today-*`, `C1-Log-*`, `C1-Set-*`, `C1-Rest-*`, `C1-Post-Session`, `C1-Sheet-Survey`, `C1-Copy-History` | `ui/screens/training/**` (Today/Log) | fuld port én gang; mutation: ingen logik ændret | K1, K2 | [ÅBEN] |
| S2 | Program: liste, Builder, redigér øvelse, Cockpit, ark, muskelmål, nyt program, blokskifte | `C1-Programs`, `C1-Builder`, `C1-SlotEdit`, `C1-Cockpit`, `C1-Sheet-Progression`, `C1-Sheet-Periodization`, `C1-Custom-Progression`, `C1-Muscle-Targets`, `C1-Create-Program`, `C1-Dialog-Advance-Block` | `ui/screens/training/**` (program) | som S1 | K1, K2 | [ÅBEN] |
| S3 | Exercises: bibliotek, opret, vælger, brand | `C1-Library`, `C1-Create-Exercise`, `C1-Picker`, `C1-Brand-Picker` | `ui/screens/training/**` (exercises) | som S1 | K2 | [ÅBEN] |
| S4 | Progress + AI export | `C1-Progress`, `C1-AI-Export`, `C1-AI-Export-Picker` | `ui/screens/analytics/**` | som S1 | K2 | [ÅBEN] |
| S5 | Settings, Backup, gendannelse | `C1-Settings`, `C1-Backup`, `C1-Dialog-Restore` | `ui/screens/settings/**` | som S1 | K2 | [ÅBEN] |

Fravalg: opvarmningssæt (beslutning 9); uden for C1: statistik pr. øvelse i Progress, Import AI-fanen, første kørsel uden program, restore-fejl.

## Åbne kandidater fra Fase 0–runde 4

Runderne er arkiveret i `docs/arkiv/2026-10-24/redesign-implementation_log-fase0-runde4.md`.

- [ÅBEN] KANDIDAT 2026-10-23: S3-01 er ikke dækket af en golden — `LocalBottomBarPadding` er 0dp i tests (`ui/components/LocalBottomBarPadding.kt:8`), så FAB-fejlen kunne ikke ses; screenshot med 80dp mangler.
- [LUKKET 2026-10-24 — rettet: `AdjustTarget.slotId` (`AiPatchDomain.kt:38`, `AiPatchValidator.kt:67`)] KANDIDAT 2026-10-23: PR-05 `AdjustTarget` har intet `slotId` (`domain/ai/AiPatchDomain.kt:36-47`); patchen rammer alle slots med øvelsen i det aktive program.
- [ÅBEN] KANDIDAT 2026-10-24: S — titler og `isBottomNavVisible` rettet i runde 2 (D2, A3); M3 `NavigationBar` 80dp ≠ målbilledets 64dp (se D3-posten nedenfor).
- [ÅBEN] KANDIDAT 2026-10-24: "Progress"-titel hardkodet (`ProgressScreen.kt`); `AnalyticsScreen()` uden kaldere (strukturpunkt). (`formatSignedKg` rettet i runde 2 C2.) Delvist lukket 2026-10-24: `AnalyticsScreen.kt` slettet i runde 5 E (`003b1ed`, `0a558fc`); titlen står åben.
- [LUKKET 2026-10-24 — fokuskant runde 7 J (`3e1c935`); hviledag runde 5 A] KANDIDAT 2026-10-24: B "Hviledag dæmpet" ikke bygget (`WorkoutDayDraft` uden `isRestDay`, `ProgramBuilderViewModel.kt:124-128`); ingen fokusmarkering på kortet under numpad-redigering; træk i dagfaner fjernet (kun Move left/right). (`ExerciseGridRow`/`TableHeader` slettet i runde 2 B4.) Delvist lukket 2026-10-24: hviledag i kladden + dæmpet fane i runde 5 A (`a19ab3d`); fokusmarkering står åben.
- [ÅBEN] KANDIDAT 2026-10-24: D3 bundbar 64dp rullet tilbage — `ShortNavigationBar` renderede kun "Today" i `ShellBarsScreenshotTest` (Robolectric; årsag umålt — `autoSize` på label er mistænkt). Kræver måling på telefon før nyt forsøg (RD-R5).
- [LUKKET 2026-10-24 — rettet: opslag pr. dag `latestPlannedByDay` (`AiPatchValidator.kt:58-62`)] KANDIDAT 2026-10-24: D — preview-"før"-værdi for `ADJUST_TARGET` med `day` slås op på `exerciseId` alene (`AiPatchValidator.kt:~58-66`) → kan vise en anden dags værdi; skrivning/undo korrekte.
- [ÅBEN] KANDIDAT 2026-10-24: A — Plan-linjen viser ikke længere back-offs (`WorkoutPageBuilders.kt` `buildTargetDisplay`, `197ace6`); kun target-suffix på udfoldet kort. "set N · P %" måler 67,7dp mod `SetLabelColumnWidth` 64dp (`WorkoutSetRowComponents.kt:72`), løst med `softWrap=false`/`overflow=Visible`; ingen golden tegner back-off-etiketter. Delvist lukket 2026-10-24: etiketbredde: `SetLabelColumnWidth` 72dp i runde 5 D (`8a54ff2`); Plan-linjen uden back-offs står åben.
- [LUKKET 2026-10-24 — runde 7 J: golden `workout-session-per-side` ×2 (`56a501b`)] KANDIDAT 2026-10-24: B — ingen golden tegner "Per side"-linjen efter `e273a05` (fixturens Target-vægt opfylder ikke reps+RPE-betingelsen, `ExerciseGridCard.kt:134-147`).
- [ÅBEN] KANDIDAT 2026-10-24: B2 — de to stepper-kort i progressionsarket side om side (`ProgramBuilderSheets.kt:386-411`) er ikke målt på 360dp (telefon, RD-R5).

- [ÅBEN] KANDIDAT 2026-10-24 (fra grundlaget §6, arkiveret): beslutning 5 (Save-FAB ved nyt/`isDirty`) og 6 (Cockpit som egen rute) → S2; LA-02/LA-03 (tommelzone, `nav/ScaffoldBars.kt:53,90`) og LA-11 (delta-chip, Wk N/M) → S1, måles på telefon efter S1. Afgjort af C1: beslutning 1 (#25), 8 (#20), LA-09 (hvile pr. øvelse, standard i Settings; canvas-note `e1`).

Runde 5–6 er arkiveret i `docs/arkiv/2026-10-24/redesign-implementation_log-runde5-6.md`.

## Runde 7 — B1-spærre, Progress-dato (Argon 2026-10-24, beslutning 19; ejer: "du tager beslutninger")

H, I og J parallelt (ingen fælles filer; J tilføjet efter ejerens "skulle det ikke fixes?"); flet → fuld port + mutationer i ét kald.

| Spor | Trin | Filer (eneste skrivbare) | Accept (kommando → forventet; kontrafaktisk) | Risiko |
|---|---|---|---|---|
| H | `calculateDoubleProgressionTarget` (`ProgressionEngine.kt:237-266`): et arbejdssæt < `prescribedWeight` (> 0) → intet spring, men reps-grenen (samme logik som `underPrescribed` `:216-218`) | `domain/ProgressionEngine.kt` + `ProgressionEngineTest`-filen for DoubleProgression | test: 3×12 @ RPE 8 på 97,5 kg mod foreskrevet 100 → 100 kg, reps-grenen (rød uden spærre); 3×12 på 100 → 102,5 kg uændret | RD-R2: kun additivt i frosne filer; RpeAuto-tests uændrede |
| I | I1 `_today`/`uiState.today` genberegnes ved skærm-resume (`AnalyticsViewModel.kt:134,151`; `ProgressScreen.kt` resume-effekt); I2 `LogBodyweightSheet` får dato fra `uiState.today` (ingen `LocalDate.now()` `:59,111`); I3 relativ-styrke-Flow uden valgt øvelse giver kropsvægts-weigh-ins (`AnalyticsViewModel.kt:172-185`, `points = emptyList()`) | `analytics/{AnalyticsViewModel,ProgressScreen,LogBodyweightSheet}.kt` + tests | test: `TimeSource` flyttet én dag + `refreshToday()` → `uiState.today` ny dag (rød uden); ingen øvelse + 2 weigh-ins → `weighInY.size == 2` (rød med `RelativeStrengthTrend()`); `grep LocalDate.now() analytics/` → 0 | Vico kaster på tom serie (`RelativeStrength.kt:20`); golden progress-screen må ikke ændres uden ny post |
| J | J1 `ExerciseSlotCard` får `isActive` (= `uiState.activeInput?.slotId == slot.id`, `ProgramBuilderScreen.kt:680-700`, `ProgramBuilderModel.kt:10`); aktivt kort får 2dp `primary`-kant (`ProgramBuilderExerciseCard.kt:123`); J2 ny golden `workout-session-per-side` ×2 med fixture, der opfylder `ExerciseGridCard.kt:135-147` (barbell, `nextSessionTarget*` sat) | `program/create/{ProgramBuilderScreen,ProgramBuilderExerciseCard}.kt`, `screenshots/WorkoutSessionScreenshotTest.kt` | grep `isActive` i kald + kort; ny golden viser "Per side"; eksisterende goldens uændrede (builder-goldens har `activeInput = null`) | ny golden = AUTO-BESLUTTET under ejerens mandat |

Fravalg runde 7: "Progress"-titel hardkodet (ingen synlig effekt); "Key lifts"-titel ved fontskala 1.3 (telefon).
Spor H, I, J [LUKKET 2026-10-24 — opencode-go DeepSeek + 1 frisk Opus-reviewer (PASS; `34b9aec` I: `_today` driver også relativ styrke, RPE, PR, key lifts); fletninger `d528a8a`, `caefd3e`, `fb78e5a`; ny golden per-side ×2 `56a501b` (AUTO-BESLUTTET — kræver ejer-review); mutation H, I1, I3 røde; fuld port 1054/104, 0 fejl]
- [ÅBEN] KANDIDAT 2026-10-24: I — `setupExerciseFilterFlow` bruger `today()` uden `_today` (`AnalyticsViewModel.kt:~395`, kun frekvenssortering); `LocalDate.now()` i `AiExportScreen.kt:241,801`, `CustomDateRangeSheet.kt:69`.
- [ÅBEN] KANDIDAT 2026-10-24: J — `isActive` står efter callbacks (`ProgramBuilderExerciseCard.kt:86`), ikke projektets parameterrækkefølge.

## Runde 8 — åbne fejl fra grundlagets status (Argon 2026-10-24; `docs/arkiv/2026-10-24/redesign-grundlag.md` §6)

Argon-enkeltrettelse: S3-03 Log-kalder sender `rotationDays` (`log/WorkoutCalendarScreen.kt:357`, værdi fra `:123`). K og L parallelt (ingen fælles filer).

| Spor | Trin | Filer (eneste skrivbare) | Accept (kommando → forventet; kontrafaktisk) | Risiko |
|---|---|---|---|---|
| K | Test: ventende sæt-toggle i `toggleDbChannel` er skrevet før `finishWorkout`s transaktion (`WorkoutSessionViewModel.kt:2939-2941`, `:2454-2466`) og før `onResume`-genindlæsning (`:2181-2190`) | `WorkoutSessionPageTest.kt` (eller ny testfil i `log/`) | mutation: fjern `drainToggleDbChannel()` `:2941` → rød; `:2185` → rød | regel 4–6, 27: `scheduler.runCurrent()`, ingen `runTest`/`advanceUntilIdle` |
| L | Dato fra tidskilde: `setupExerciseFilterFlow` læser `_today`; `AiExportScreen.kt:241,801`, `CustomDateRangeSheet.kt:69` får `today` fra VM (ingen `LocalDate.now()`) | `analytics/{AnalyticsViewModel,AiExportScreen,AiExportViewModel,CustomDateRangeSheet}.kt` + tests | `grep -rn "LocalDate.now()" ui/screens/analytics/` → 0; test: fast `TimeSource` → arkets `today` = tidskildens dag | goldens AI-eksport/date-range må ikke ændres |

Fravalg runde 8: `isActive`-parameterrækkefølge (ingen effekt); øvrige `LocalDate.now()` uden for analytics (default-parametre i `domain/`); LA-02/LA-03 (telefon); LA-09 (ejerbeslutning).
Spor K, L [LUKKET 2026-10-24 — opencode-go DeepSeek + 1 frisk Opus-reviewer (PASS, ingen rettelser); S3-03 Argon `4b2ad36`; fletninger `3ce56ca`, `f6ecb7d`; mutation K `:2185`/`:2941` røde (2/2); fuld port 1057/104, 0 fejl, 0 ændrede goldens]
- [ÅBEN] KANDIDAT 2026-10-24: L — `AiExportUiState.today` sættes ved VM-start og følger ikke midnat (`AiExportViewModel.kt:141`; `AnalyticsViewModel.refreshToday` `:472` som mønster).
- [ÅBEN] KANDIDAT 2026-10-24 (telefon, `com.example.ironlog.redesign` efter gendannelse): Progress 6M viser "No PRs recorded in period", mens Hip Thrust e1RM +186.7 kg i samme periode (`ProgressScreen.kt` `PersonalRecordsCard`, `PrCalculator.recent`) `[UMÅLT årsag]`.
