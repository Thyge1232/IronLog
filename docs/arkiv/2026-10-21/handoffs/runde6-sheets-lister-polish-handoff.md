# HANDOFF — Runde 6: sheets (SH-01), lister (LI-01), felter + Analytics (AF-01), Volume-ledger (VL-01)

Forberedt 2026-10-20 af Argon efter sweep (Backup, brand-picker, Volume, Copy-sheet). **Kræver ejer-go.** Fire parallelle Sonnet-builders, adskilte filer. Goldens re-recordes samlet efter redesign. TalkBack ikke et krav.

## SH-01 — sheet-titler og brand-picker (gren `agents/r6-sheets`)

| # | Ændring | Sted |
|---|---|---|
| a | Sheet-titler i Title Case: "Log Bodyweight", "Select Muscle Group", "Import Template", "Exercise Filter", "Progression Model" | `LogBodyweightSheet.kt:120`, `ExerciseLibraryScreen.kt:514`, `WorkoutCalendarComponents.kt:272`, `AiExportScreen.kt:969`, `CustomProgressionBottomSheet.kt:~198` |
| b | Brand-picker-titel uden `.uppercase` ("45° Leg Press") | `ExerciseLibraryScreen.kt:691` |
| c | Brand-rækker: kantløse tonale rækker (`surfaceContainerHigh`, `shapes.medium`) i stedet for bokse med kontur | brand-picker-sheetet i `ExerciseLibraryScreen.kt` (find via `:691`) |
| d | `"Undo changes".uppercase(...)` → "Undo Changes" | `MuscleTargetEditorSheet.kt:184` |
| e | `IronLogSheetHeader` (`ui/components/IronLogSheetHeader.kt`): hvis den uppercaser titlen, fjern det; tjek alle 12 kaldere for versal-literals | komponent + kaldere |

## LI-01 — lister som grupperede kort (gren `agents/r6-lister`)

| # | Ændring | Sted |
|---|---|---|
| a | Library: hver muskelgruppes rækker samles i ét afrundet kort (`shapes.large`, `surfaceContainer`, 16dp sidemargin), interne skillelinjer `outlineVariant` inset 16dp; ingen kant-til-kant-linjer | `ExerciseLibraryScreen.kt` liste (~`:428-` muskelgruppe + rækker) |
| b | Programs: inaktive programmer i ét grupperet kort på samme måde; aktivt program i sit eget kort (behold blå venstrekant som markør) | `TrainingProgramListScreen.kt` (`ProgramRow` + sektioner) |
| c | Fil > 1.000 linjer og > 30 linjer ændret → flyt-commit først (`AGENTS.md` §3) | |

## AF-01 — søgefelt, faner, Analytics-overskrift (gren `agents/r6-felter`)

| # | Ændring | Sted |
|---|---|---|
| a | `IronLogTextField(emphasizedBorder = true)` søgefelt: tonal udfyldt felt (`surfaceContainerHigh`, ingen kant i hvile, `primary`-kant kun ved fokus) | `ui/components/IronLogTextField.kt` (kun emphasized-varianten) |
| b | Fanerækker (Analytics Exercise/Whole Body, AI Studio): fjern hairline over/under; behold indikator | `AnalyticsScreen.kt` / `AiExportScreen.kt` tab-row (find `TabRow`/`PrimaryTabRow`) |
| c | Coach's Corner-overskrift ("MORE VOLUME — trend flat"): Title/Sentence case, hvis den uppercases i UI (ikke i domænetekst) | `AnalyticsHeaderAndKpiComponents.kt` |

## VL-01 — Volume-ledger (gren `agents/r6-ledger`)

| # | Ændring | Sted |
|---|---|---|
| a | Status-badges "ON TARGET"/"0 SETS" → "On target"/"0 sets", tonal tint uden kant (som `ExerciseSetCounterBadge`) | `ui/screens/training/volume/LedgerRowView.kt` (`:160` m.fl.) |
| b | Ledger-rækkernes fuldbredde-skillelinjer → inset `outlineVariant` 16dp | `LedgerRowView.kt` / `VolumeCockpitScreen.kt` ledger-liste |

## Fravalg

Data-tags i mono (muskel-chips "CHE 8/11", DateStrip-dagtyper, `MetaBadges` brand/udstyr, SET/KG/REPS), "Restore from File" (bevidst svag destruktiv tertiær), domænetekster fra `AiReportEngine`.

## Accept (alle)

1. `python tools/detect_antipatterns.py <ændrede filer>` → ingen nye fund.
2. Ingen `Color(0x…)`/rå `fontSize` uden for `ui/theme/`.
3. Builder kører `compileDebugKotlin` ÉN gang kun hvis Argon har givet Gradle-lås; ellers Argon efter fletning.
