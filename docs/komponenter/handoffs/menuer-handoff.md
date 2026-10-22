# HANDOFF — MN: ⋮-menuer og Swap Exercise-sheet

Score 2.5/5 (2 HIGH). Målt: mørkt (6 menuer), lyst (Programs) på enhed 440 dpi; Swap-sheet og lyse varianter af øvrige menuer på tokens + kode (`[UMÅLT PÅ SKÆRM]`). Læst: FIX-P02-A/BLD-07/BLD-10 (`docs/arkiv/2026-08-09/ledgers/program-builder/implementation_log.md:119,206`), `Theme.kt:379-382`, `IronLogRows.kt:100-122,332-345`.

## Bevar dette

- Programs-menuen: overskrift med programnavn (`RowMenuHeader`), destruktiv handling sidst efter skillelinje, ankerrækken markeret med tint.
- 48dp min-højde på menupunkter og `TouchRole.TICK` ved åbning.
- `MenuBorder` (SlateGray 1dp, mørkt) — 3,41:1 mod menufladen.

## Action-tabel

| ID | Sev | Fil:Linje | Målt problem | Måltilstand | Acceptkriterium |
|---|---|---|---|---|---|
| MN-01 | HIGH | `ExerciseLibraryList.kt:198`, `BrandPickerBottomSheet.kt:182`, `ExerciseGridCard.kt:216`, `IronLogScaffold.kt:242`, `ScaffoldBars.kt:126`, `TrainingProgramListScreen.kt:543` | Mørkt: menuflade `#1F1F1F` (M3 standard `surfaceContainer`) mod kort `#1F1F1F` = **1,00:1**; ingen kant (6 af 8 menuer). Screenshot `menu-library-dark-foer.png`, `menu-log-card-dark-foer.png` | Én fælles `IronLogOverflowMenu` i `ui/components/` med `MenuBorder` i mørkt og M3-skygge i lyst; alle 8 menuer bruger den | Menukant mod omgivelse ≥ 3:1 i mørkt i alle 8 menuer (`uimeasure contrast`); 0 direkte `DropdownMenu(` for ⋮-menuer uden for komponenten (`grep`) |
| MN-02 | HIGH | `ProgramBuilderGridAndSheets.kt:328`, `ExerciseLibraryList.kt:198`, `ExerciseGridCard.kt:216`, `BrandPickerBottomSheet.kt:182` | Menuen siger ikke hvad den gælder: ingen overskrift, intet ankermarkering. Builder-rækkens menu åbner over ankeret og dækker rækken ovenfor (`menu-builder-row-dark-foer.png`: menu for Hack Squat dækker Seated Leg Curl) | Komponenten tager målnavnet → `RowMenuHeader` øverst i alle række-menuer; ankerrækken får samme tint som Programs | Alle række-menuer viser målnavnet som første linje; ankerrækken er visuelt markeret i begge temaer |
| MN-03 | MED | `IronLogRows.kt:105-122` (`menuScrim`), `TrainingProgramListScreen.kt`, `ProgramBuilderDayHeader.kt:121` | Dæmpning kun på 2 af 8 menuer og kun pr. element: top-bar, bundbar og FAB udæmpede, sektionsbånd bliver grå blokke (`menu-programs-light-foer.png`). `MenuScrimOverlay.kt:21` har 0 kaldere | Ingen dæmpning (ejer 2026-10-20, valg b): slet `menuScrim` (`IronLogRows.kt:100-122`), `MenuScrimOverlay.kt` og kaldene i `ProgramBuilderScreen.kt:739,865`, `TrainingProgramListScreen.kt:247,288,341,509` | Samme dæmpning (eller ingen) i alle 8 menuer |
| MN-04 | LOW | alle 8 | Material-ikoner (`Icons.Default.*`); `DESIGN.md` foreskriver `icons-lucide` 2px | Lucide-ækvivalenter i den fælles komponents kaldere | 0 `Icons.Default` i menupunkter |
| SW-01 | HIGH | `QuickExercisePickerSheet.kt:95-125` | Swap åbner på første muskelfane alfabetisk, ikke den udskiftede øvelses muskel; sheetet viser ikke hvilken øvelse der erstattes `[UMÅLT PÅ SKÆRM]` | Swap-tilstand starter på den udskiftede øvelses muskelfane; under titlen: `[FORSLAG — ejerens ordlyd]` "Replacing Deadlift" | Åbnet fra Deadlift → første synlige fane = Back/Hamstrings (øvelsens muskel); erstattet navn synligt |
| SW-02 | LOW | `QuickExercisePickerSheet.kt:155-156` | Titel `FontWeight.Black`; øvrige sheet-titler `Bold` | `Bold` som øvrige sheets | Ens vægt i alle sheet-titler |
| SW-03 | LOW | `QuickExercisePickerSheet.kt:108` | `LocalDate.now()` hardkodet (AGENTS.md regel 11) | `today` injiceres som parameter | 0 `LocalDate.now()` i filen |

## Ejerbeslutning MN-03 — `[LUKKET 2026-10-20 — ejer valgte (b) ingen dæmpning; ophæver FIX-P02-A; go til MN-01..04 + SW-01..03]`

FIX-P02-A (arkiv) valgte sort dæmpning 0,50 pr. element, fordi menufladen i lyst tema havde 1,00:1 mod rækkerne. Med MN-01 (kant + skygge + overskrift + ankermarkering) løses adskillelsen i menuen selv. Valg: (a) behold dæmpning og udvid til alle 8 som fuldskærm bag menuen; (b) fjern dæmpning helt (M3-standard for menuer) og slet `menuScrim` + `MenuScrimOverlay`.

## Fravalg

- Menuernes indhold og rækkefølge af punkter (ingen nye handlinger).
- Swap-sheetets filterrækker (søg + muskel + udstyr) beholdes.

## Ejerbeslutning MN-05 — `[LUKKET 2026-10-22 — implementeret i agents/menu-lift]` løftet menuflade (ejer 2026-10-22)

Ejer valgte "løftet flade" frem for "afrundet + kant" og "pille-rækker". Ophæver MN-01's kantkrav (≥ 3:1) i mørkt.
- `IronLogOverflowMenu`: 16dp hjørner (`SheetSectionShape`); mørkt: flade `surfaceContainerHighest` `#2E2E2E`, ingen kant, M3-skygge; lyst: flade, `MenuBorder` og skygge uændret.
- Målt: `#2E2E2E` mod kort `#1F1F1F` = 1,21:1, mod baggrund `#0F0F0F`/`#121212` ≈ 1,38:1 — adskillelse bæres af flade + skygge + overskrift, ikke kontrast (ejerens valg).
- Accept: 0 `DropdownMenu(` for ⋮-menuer uden for komponenten (uændret); `DESIGN.md:127` og `Theme.kt:410-411` opdateret; Roborazzi-afvigelser kun i menu-goldens.
