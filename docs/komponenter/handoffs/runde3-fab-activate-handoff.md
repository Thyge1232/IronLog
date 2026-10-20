# HANDOFF — Runde 3: FAB (FB-01) og Programs-listen (PL-01)

Ejer-go 2026-10-20 ("D+E færdige før refaktorering"). Én builder (samme filer). Goldens re-recordes samlet efter redesign (`docs/baseline.md` §3). TalkBack/semantics er ikke et krav; eksisterende semantics-kode bevares uændret.

## FB-01 — Extended FAB tonal blå (`ui/components/IronLogButtons.kt:221-250`)

| # | Ændring |
|---|---|
| a | `containerColor = colorScheme.primaryContainer`, `contentColor = SelectionBlueOnTint` (`Theme.kt:448-449`: 7,15:1 light / 8,10:1 dark på netop primaryContainer). `NeutralActionContainer`/`NeutralActionContent`-imports fjernes, hvis ubrugte |
| b | Omdøb `IronLogNeutralExtendedFab` → `IronLogExtendedFab` (navnet lyver ellers); 3 kaldere: `TrainingProgramListScreen.kt:228`, `ExerciseLibraryScreen.kt:313`, `ProgramBuilderScreen.kt:509` |
| c | KDoc over FAB'en (`:190-220`, 30 linjer) skæres til ≤ 3 linjer |

Bundpadding findes allerede (`TrainingProgramListScreen.kt:284` 96dp, `ExerciseLibraryScreen.kt:428` 108dp) og FAB'en kollapser ved scroll — ingen ændring.

## PL-01 — Programs-listen (`ui/screens/training/program/create/TrainingProgramListScreen.kt`)

```
FØR                                              EFTER
PPL/UL Hybrid            [ Activate ]  ⋮         PPL/UL Hybrid                       ⋮
5 days · 28 exercises                            5 days · 28 exercises
                                                 ⋮-menu: Activate · (eksisterende punkter)
```

| # | Ændring | Sted |
|---|---|---|
| a | `IronLogSecondaryButton("Activate")` fjernes fra `ProgramRow`; "Activate" bliver første `DropdownMenuItem` i rækkens ⋮-menu, kalder `onActivate()` med samme haptik (`TouchRole.TICK`) | `:490-620` |
| b | Aktiv-rækken (Continue-knap) uændret | `:490-560` |
| c | Sektionsbånd ("Active"/"Inactive", Library "Quads · 16 exercises"): fjern båndets fyldfarve (transparent på skærmbaggrund), behold tekst/farve/padding | sektionsheader-komponenten i `ui/components/IronLogRows.kt` (find kaldet fra `TrainingProgramListScreen.kt:292`) |

## Accept

1. `python tools/detect_antipatterns.py <ændrede filer>` → ingen nye fund; kommentarblokke > 3 linjer i berørte funktioner saneret.
2. Ingen `Color(0x…)`/rå `fontSize` uden for `ui/theme/`.
3. `TrainingProgramListScreen.kt` (> 1.000 linjer? tjek `wc -l`): ændres > 30 linjer i en fil > 1.000 linjer → flyt-commit først (`AGENTS.md` §3).
4. Argon: port + telefon begge temaer (Programs, Library, Program Builder).
