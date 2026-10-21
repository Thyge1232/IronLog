# HANDOFF — Runde 5: Volume-kort (VC-01) og Copy Workout-sheet (CW-01)

Ejer-go 2026-10-20 ("videre") efter sweep af Volume Cockpit og Copy-sheet. Én builder (gren `agents/r5-volume-copy`). Goldens re-recordes samlet efter redesign.

## VC-01 — `ui/screens/training/volume/VolumeCockpitScreen.kt`

| # | Ændring |
|---|---|
| a | De fire indre `Surface`'er med `border = BorderStroke(1.dp, CardHairline)` (`:822`, `:860`, `:876`, `:933`): fjern kanten; fyld `surfaceContainerHigh` (de står på et `surfaceContainer`-kort eller skærmbaggrund — tjek hvilken og vælg den tonale flade der kan skelnes: på `background` → `surfaceContainer`, inde i et kort → `surfaceContainerHigh`) |
| b | Ubrugt `CardHairline`/`BorderStroke`-import fjernes |
| c | Filen er > 1.000 linjer? (`wc -l`) — ændringen er < 30 linjer → ingen udtrækning |

## CW-01 — `ui/screens/training/log/CopyHistoryBottomSheet.kt`

| # | Ændring |
|---|---|
| a | Sheet-titel `:89` "COPY WORKOUT" → "Copy Workout" |
| b | Sektionsbånd ("This Week"/"Last Week"/"Older", `:143` `surfaceVariant`-fyld): fjern båndets fyld (som runde 3's `IronLogGroupHeader`); tekst/padding uændret |
| c | Dagtype-tag `:256`: ingen `.uppercase` ("Lower 2 - Hinge"); "CUSTOM" → "Custom" |

## FM-01 — `ui/components/Formatters.kt:103`

`MuscleGroup.displayName()`: `name.lowercase(Locale.ENGLISH)` (regel 28). Erstat derefter inline-kæden i `ExerciseLibraryScreen.kt` (~`:428-432`, muskelgruppe-header, og ~`:232-235` muscleLabel) med `displayName()`.

## Accept

1. `python tools/detect_antipatterns.py <ændrede filer>` → ingen nye fund; kommentarblokke > 3 linjer i berørte funktioner saneret.
2. Ingen `Color(0x…)`/rå `fontSize` uden for `ui/theme/`.
