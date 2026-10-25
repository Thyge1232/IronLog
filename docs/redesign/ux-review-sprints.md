# Polish-runder efter UX/UI-review (53 fund)

Kilde: `docs/redesign/ux-review-register.md` (53 fund: ID 2, GEN 2, UI 21, UX 13, DS 12, A11Y 3) + ejerordre 2026-10-25 (`owner_decisions.md` #37). Fundene bygges nu; ingen af dem genåbner en lukket beslutning uden at det står i #37.

## 1. Status (målt i koden 2026-10-25 på `redesign` @ `2c41b44d`)

| Område | Status | fil:linje |
|---|---|---|
| FAB-overlap (UI-07) | **Falsk præmis** — bundpadding findes | `TrainingProgramListScreen.kt:293` (96dp), `ExerciseLibraryScreen.kt:381` (108dp) |
| onPrimary lys/mørk (DS-08) | **Bevidst token** | `Theme.kt:82` (hvid) vs `:121` (`#04203F`) |
| RPE-præcision (DS-03) | **Falsk præmis** — samme trimning, kun mellemrum varierer | `Formatters.kt:16`, `ProgramBuilderSheets.kt:700` |
| Add/Remove Sets (UI-01) | Delvist falsk — ulige tint, lige container | `ExerciseGridCard.kt:477,484`, `WorkoutSetRowComponents.kt:290-302` |
| Tomheds-CTA (UI-06) | Delvist falsk — `FilledTonalButton`, ikke "lys pill" | `EmptyStates.kt:95` |
| Gennemførte sæt (UI-02) | Koden dæmper allerede; fejlen er light-kontrast | `WorkoutSetRowComponents.kt:445,453` |
| Feltfamilier (DS-04/DS-10) | **Reel** — tre familier | `IronLogTextField.kt:73`, `ProgramBuilderHeader.kt:110,126` |
| Testhul | **Reelt** — `copy-history-expanded-*` er byte-identisk med `copy-history-*` | `app/src/test/screenshots/` |
| Testtal/goldens | Arvet fra `START-HER.md`: 1112/110 @ `19083f9`, 127 goldens — ikke målt af Orkestratoren i denne session | `docs/baseline.md` |

## 2. Spor

Fælles: hvert spor er eget worktree på `agents/<slug>` fra `redesign`, ≤ ~800 ændrede linjer, ingen Gradle, `refactor:`-commit før feature-commit, svar efter `SKABELONER.md` §2.

| # | Artefakt | Accept (kommando → forventet) | Afhængigheder | Risiko |
|---|---|---|---|---|
| 1 `polish-tokens` | `ui/theme/Theme.kt`, `DESIGN.md`, `EmptyStates.kt`, `SettingsScreen.kt` | `grep -c 'Color(0x'` uden for `ui/theme` = 0; kontrasttal citeret i commit → < 4.5:1 rettes, ellers 0 ændring | — | Rører alle 127 goldens |
| 2 `polish-selection` | `IronLogTextField.kt`, `DateStrip.kt`, `QuickExercisePickerSheet.kt`, `MuscleTargetEditorSheet.kt`, `BrandPickerBottomSheet.kt`, `EditExerciseScreen.kt`, `ProgramBuilderHeader.kt` | Valgt-tilstand har check + flade i alle enkeltvalg (`grep` pr. fil → 0 uden check) | — | Tavle-afvigelse i `DateStrip` (UI-14) |
| 3 `polish-data` | `Formatters.kt`, `AiExport*.kt`, `PostSessionFlashScreen.kt`, `VolumeCockpit*.kt` | `grep -c '@ '` i RPE-strenge = 0; ny formatter-test grøn | 1 (tokens) for kontrast | AI-rapport skal læses end-to-end (regel 15) |
| 4 `polish-states` | `TrainingProgramListScreen.kt`, `ProgressScreen.kt`, `Skeleton.kt` | Tom tilstand har 1 primær CTA (`grep 'Create program'` = 1 pr. skærm); skeleton-blokke = indlæst layout | 1 (tokens) | Skjuler FAB kan ramme `#33`-beslutningen |
| 5 `polish-session` | `ExerciseGridCard.kt`, `WorkoutSetRowComponents.kt`, `ScaffoldBars.kt`, `CustomNumpad.kt` | Navn afkortes ikke ved `Machine · Brand`; −30 og +30 har samme container | — | `#35`-beslutninger (SET-kolonne, kompakt timer) |
| 6 `polish-builder` | `ProgramBuilderScreen.kt`, `ProgramBuilderSheets.kt`, `ProgramBuilderDayTabs.kt`, `ProgramBuilderExerciseCard.kt` | "Advance" har bekræftelse + test; `grep 'Lower 1 —'` kontekstlinje = 0 | — | Blokskifte-tekst er `#36`-besluttet |
| 7 `polish-identity` | `ui/theme/**` (radius-/farveskala), typografiroller | Ny radius-skala dokumenteret i `DESIGN.md` + `checkDesignSync` grøn | **1 → 7** (samme tokenfil) | Bryder tavlerne; kræver #37-dækning |

Efter alle spor: flet sekventielt, mål diff pr. gren (`git diff --stat`), frisk reviewer pr. ≤ 800 linjer, derefter **ét** Gradle-kald: `testDebugUnitTest assembleDebug verifyDesign printTestCount`, røde goldens registreres i `baseline.md` §3 som `AUTO-BESLUTTET` (#28).

## 3. Fravalg

- Fletning `redesign` → `main` indgår ikke (kræver eget "Go", rammer live-appen).
- UI-07 bygges ikke: bundpadding findes; kun telefon-verifikation.
- DS-08 "rettes" ikke: bevidst token; dokumenteres i `DESIGN.md`.
- Sprint 7's radius-skala bygges først, når spor 1 har landet `Theme.kt`.

## 4. Næste handling

Spor 1–6 kører; når `polish-tokens` er reviewet, startes spor 7 som ny `opencode run`-session på `agents/polish-identity` fra `redesign`.
