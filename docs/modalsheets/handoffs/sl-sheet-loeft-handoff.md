# Handoff SL — løft af modal sheets og dialoger (2026-10-21)

Ejer 2026-10-21: frie tøjler ud over `DESIGN.md`, ikke komplet redesign, **informationstætheden bevares** (samme rækker, tal og handlinger; ingen ny forklarende tekst). Retning: blødere/moderne former, mindre versaler/støj, mere farve/karakter, mere luft og hierarki. Byg direkte.

**Målbillede (ejergodkendt 2026-10-21):** https://claude.ai/artifact/BXJLoS5e1JsHyqaSp4QTHx — acceptkriterium sammen med tabellerne. Evidens: `../review-evidence.md`.

## Fase A — fælles skal (én builder, `agents/sl-shell`)

| ID | Artefakt | Spec |
|---|---|---|
| SL-01 | `ui/theme/Theme.kt` | Nye tokens: `SheetShape` = top 28dp; `DialogShape` = 28dp; `PillShape` = `CircleShape`; `SheetGutter` = 20dp; `SheetSectionShape` = 16dp. `SheetContainer`: lyst `surfaceContainerLowest`, mørkt `surfaceContainerLow`. `SheetScrim`: sort 0,40 lyst / 0,60 mørkt. App-brede `Shapes` røres ikke. |
| SL-02 | ny `ui/components/IronLogBottomSheet.kt` | Wrapper om `ModalBottomSheet`: `onDismissRequest`, `modifier`, `sheetState` (default `skipPartiallyExpanded = true`), `header: (@Composable () -> Unit)?`, `footer: (@Composable RowScope.() -> Unit)?`, `content: ColumnScope`. Drag-handle 36×4dp pill `onSurfaceVariant` alpha 0,4, 10dp top-/8dp bund-luft. Indhold `SheetGutter` vandret. Footer sticky under scrollbart indhold, 12dp mellemrum, `navigationBarsPadding()`; `imePadding()` på indholdet. Ingen indre `Scaffold`. |
| SL-03 | `IronLogSheetHeader.kt` | Titel `titleLarge` SemiBold `onSurface` (ikke `primary`), sentence case. Valgfri `icon: ImageVector?` i 36dp cirkel `primaryContainer` med `primary`-tint (farve/karakter). Luk = Lucide `X` 20dp i 40dp cirkel `surfaceContainerHigh`, 48dp touch. Header-slot API uændret for kaldere, ny parameter har default. |
| SL-04 | ny `IronLogSheetSection` (i `IronLogBottomSheet.kt`) | `title: String?` `labelLarge` `onSurfaceVariant` sentence case + 8dp; indhold i `SheetSectionShape` med `surfaceContainer` (lyst `surfaceContainerLow` + `CardShadowElevation`). Rækker inde i sektionen adskilles uden 1dp-streger (tone/luft). 16dp mellem sektioner. |
| SL-05 | `IronLogButtons.kt` | Ny `IronLogSheetFooter(primary, secondary?)`-mønster: primær = `IronLogPrimaryButton` med `PillShape`, `weight(1f)`; sekundær/annullér = `IronLogTertiaryButton` med `PillShape`, uden kant, `surfaceContainerHigh`-fyld. Eksisterende defaults uændret (andre skærme rør ikke). |
| SL-06 | `IronLogConfirmDialog.kt` | `DialogShape`, container som `SheetContainer`, valgfri `icon` (Lucide) i 40dp cirkel (`errorContainer`/`onErrorContainer` ved `destructive`, ellers `primaryContainer`). Confirm = fyldt pill (`error`/`onError` ved destructive, ellers `primary`); dismiss = tekstknap. Haptik uændret. |
| SL-07 | `DESIGN.md` | Afsnit *Sheets & dialoger* med SL-01..06-tokens; `IronLogSheetHeader`-linjen rettes (ikke `primary`). Samme commit som `Theme.kt` (`checkDesignSync`). |

Kontrast (måles med `ui-measure`, ≥ 4,5:1 tekst / ≥ 3:1 ikoner/kontroller) i begge temaer for: sektionstitel på sheet, handle, luk-ikon på cirkel, pill-labels, dialog-ikon på cirkel.

## Fase A2 — tilpasning til målbilledet (samme gren)

| ID | Artefakt | Spec |
|---|---|---|
| SL-01b | `Theme.kt` | `SheetContainer` mørkt = `surfaceContainer` (#1F1F1F), lyst = `surfaceContainerLowest`; `SheetSectionContainer` mørkt = `surfaceContainerHigh` (#262626), lyst = `surfaceContainer`; dialog-container mørkt = `surfaceContainerHigh`. Lyst sheet: skygge op (`CardShadowElevation`-niveau). |
| SL-03b | `IronLogSheetHeader.kt` | Ny valgfri `subtitle: String?` (13sp `bodySmall`-niveau, `onSurfaceVariant`) under titlen, fx "Bench Press", "Replacing Bench Press". |
| SL-08 | ny `IronLogSelectableRow` (i `IronLogBottomSheet.kt`) | Ét udvalgsidiom: række 16dp-hjørner, valgt = `primaryContainer`-fyld + `SelectionBlueOnTint`-tekst + Lucide `Check` 20dp til højre; ikke valgt = transparent (i sektion) eller sektionsfyld; ingen radio/checkbox/ramme. Slots: `title`, `supportingText` (String?), `leading` (valgfri). Min. højde 56dp. Bruges til single- og multiselect. |
| SL-09 | `IronLogBottomSheet.kt` | Søgefelt-mønster: `IronLogSheetSearchField` 48dp pill, sektionsfyld, Lucide `Search`. Filterchips: valgt = `primaryContainer`/`SelectionBlueOnTint` + check, ellers sektionsfyld, ingen kant, 36dp pill. |

## Fase B — migrering (4 parallelle builders efter A er flettet)

Pr. sheet/dialog (match målbilledet): titel + `subtitle` i stedet for egen kontekstlinje; alle valg → `IronLogSelectableRow`; søg/chips → SL-09; mono (`DataFontFamily`) kun på tal; `ModalBottomSheet` → `IronLogBottomSheet`; titelrække → `IronLogSheetHeader` (med passende Lucide-ikon); grupperede rækker → `IronLogSheetSection`; footer-knapper → `IronLogSheetFooter`; `AlertDialog` → `IronLogConfirmDialog` hvor indholdet passer, ellers `DialogShape` + samme knapmønster. Alle versaler → sentence case, undtagen koder (`RPE`, `KG`, `PR`, `CSV`, `YTD`, muskel-/udstyrskoder, kolonne-/enhedsetiketter `SET`/`REPS`/`MIN`/`SEC`). Ingen række, værdi eller handling fjernes.

| Gren | Filer |
|---|---|
| `agents/sl-log` | **HIGH først:** `ExerciseNotesSheet` footer 20dp under nav-bar (`review-evidence.md`) → `IronLogBottomSheet`-footer. `training/log/`: `WorkoutSessionComponents.kt`, `WorkoutCalendarComponents.kt`, `CopyHistoryBottomSheet.kt`, `QuickExercisePickerSheet.kt`, `WorkoutCalendarScreen.kt` (dialoger), `ExerciseGridCard.kt` (dialog), `WorkoutSessionScreen.kt` (dialog) |
| `agents/sl-program` | `training/program/create/`: `ProgramBuilderGridAndSheets.kt`, `CustomProgressionBottomSheet.kt`, `ProgramBuilderDayHeader.kt`, `ProgramBuilderScreen.kt` (dialoger, "SAVE PROGRAM", snackbar "RETRY"/"UNDO"), `TrainingProgramListScreen.kt` |
| `agents/sl-analytics` | `analytics/`: `AiExportScreen.kt`, `AnalyticsHeaderAndKpiComponents.kt`, `AnalyticsScreen.kt` (sheet + "HIGH"), `LogBodyweightSheet.kt` |
| `agents/sl-misc` | `exercises/library/`: `BrandPickerBottomSheet.kt`, `EditExerciseScreen.kt`, `ExerciseLibraryScreen.kt`; `volume/`: `MuscleTargetEditorSheet.kt`, `VolumeCockpitScreen.kt` (sheet, "RETRY"/"UNDO"/"EDIT MUSCLES"/"CLOSE"); `data/backup/BackupScreen.kt`; `nav/IronLogScaffold.kt` (dialog) |

Megafil-reglen (`AGENTS.md`): ændres > 30 linjer i en fil > 1.000 linjer, flyttes sheetet først til egen fil i samme pakke (ren flyt-commit), derefter løftet.

## Fravalg

- App-brede `Shapes`, kort og knapper uden for sheets/dialoger (næste runde efter ejerens dom).
- Haze på sheets: `ModalBottomSheet` er eget vindue og kan ikke sløre indholdet bag sig.
- `styles`-skill (Compose Styles API): kræver dependency-opgradering og fuld komponentmigrering.
- `ReadinessAdvisor`-verdikter og `AiReportEngine`-eksporttekst (ikke sheets).

## Goldens

Berørte Roborazzi-goldens bliver røde; ejer har besluttet løftet (owner_decisions SL). Re-record samlet ved rundens slut (`docs/baseline.md` §3).
