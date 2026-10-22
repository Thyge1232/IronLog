# Status ved sessionsskifte (`overlevering`)

Kun aktuel tilstand og åbne punkter (loft: **40 linjer**). Hovedsessionen er Argon (Claude Opus); Flash = DeepSeek via opencode v1 `--attach` (`AGENTS.md`). Alle faste regler og stier står i `AGENTS.md`.

## 0. Status ved sessionsskifte, 2026-10-22 (aften)

- **Stand & Worktrees:** `main` @ `c25957f` (+ denne commit), 80 commits foran `origin/main` (ikke pushet). `git worktree list`: kun `E:/Ironlog`. Mapperester at slette manuelt: `E:/ironlog-sl-shell`, `E:/ironlog-datestrip`, `E:/sl-misc-review-tmp.txt`.
- **Testtal & Porte:** fuld port 2026-10-22 på `76a0d87`: **1061 tests / 106 suites**, `assembleDebug` + `designRules` + `checkDesignSync` grønne, **68 / 70 goldens røde** (`docs/baseline.md` §3, re-record ikke planlagt). 1 unit-fejl (`QuickExercisePickerSheetTest`) rettet i `dbee42e`; kun klassen genkørt — hele suiten efter rettelsen **[UMÅLT]**.
- **Udført:**
  - SL runde 2 flettet: analytics `0120807`, library `6b85e4c`, log `b815f1a`, scaffold `675a3db`, program-volume + R2-PV2 `5b855aa`.
  - MN-05 løftet ⋮-menuflade (16dp, `#2E2E2E` mørkt uden kant): `9c48ccb` (ejer) → `76a0d87`.
  - Forældede SL runde 1-poster lukket `9c31ba2`; runde 2-QA/re-record droppet (ejer) `7930b84`.
  - Regler: skill-kald ved hvert faseskift `6005763`; token-disciplin `5816502`; kommentarer kun til agenter (0 som udgangspunkt) `386aca9`; compile i worktree før review + AGENTS.md 151 → 128 linjer `c2de59e`; løbende refaktorering `df58b53`; `merge=union` på `implementation_log.md` `59098bd`; overlevering skriver til andre sessioner `4b0e841`.

## Åbent / Næste handling

1. **Title Case-tekstrunde (ejer: næste session)** — `planlaegning`, én Flash-gren pr. filgruppe:
   - Program builder: "Delete Day", "Progression Strategy…", chips "Straight Sets"/"Block Sync" (`ProgramBuilderGridAndSheets.kt:232,234`, enum-`displayName`? bruges i `AiReportEngine.kt:280`), "Delete Exercise?" (`:390`), "6 Exercises", "Program Builder"/"Editing Active Program".
   - Log-kort: "Add Notes"/"Edit Notes"/"Delete Exercise" (`ExerciseGridCard.kt:230,264`).
   - Library: "Keep Editing" (`EditExerciseScreen.kt:152`), "Choose Brand" (`:543`), "Exercise Library"/"Create Exercise" (`ExerciseLibraryScreen.kt:169,299,311`).
2. **Ejer-review venter** (`docs/modalsheets/owner_decisions.md:8,9,15`): SL-A footer-API, SL-A2 `BasicTextField`-søgefelt, SL-B-AN `DatePickerDialog`.
3. **Struktur (ét punkt pr. runde, kun uden åbne `agents/`-grene, AGENTS.md "Løbende refaktorering"):** `AiReportEngine` → `domain/` · migrationsnavne · mappe≠package (liste [UMÅLT]).
4. Kandidatfund (`docs/modalsheets/implementation_log.md` [ÅBEN]): mono på ord i cockpit (`VolumeCockpitScreen.kt:536-600`), `SheetState` i signatur, `WorkoutSessionViewModel.kt:433` `LocalDate.now()`, Haze-kontrast 4,41:1, `Spacer(navigationBarsPadding().height(8.dp))` oven i skallens 16dp (`BrandPickerBottomSheet.kt:243`, `EditExerciseScreen.kt:669`, `ExerciseLibraryScreen.kt:524`), valgt ikon primary/primaryContainer mørkt 3,13:1.

## Nye fælder

- Sonnet-fallback-leverancer kompilerede ikke 3/3 (runde 2, 22:29–22:30, samtidig med 429-grænsen) → kompilér i worktree før review (`laeg-agentarbejde-ind` §0, ~1 min).
- `merge=union` kan efterlade `[ÅBEN]` + `[LUKKET]` om samme post og dublerede linjer → grep efter dubletter efter hver fletning.
- `hasText()` matcher hele teksten; rækker med samlet `supportingText` ("Barbell\nEleiko") kræver `substring = true`.
