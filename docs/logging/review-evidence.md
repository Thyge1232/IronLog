# Review Evidence for Logging

## Træt hjerne (Glaceability <2s)
- Måling: Set-tabeller i `UnifiedSetRow` har dedikeret touch targets (`SetRowHeight`) med 8dp `CheckColumnGutter`.
- Måling: "Add Set" og "Remove Sets" handlinger er grupperet sammen for at minimere rækkevidde og anstrengelse.

## Visual Anchor & Impeccable Design
- Headeren i `ExerciseGridCard` tjener som det visuelle anker med tyngde.
- Anti-Slop (Cards-inside-Cards): Undgået ved at lade sæt være rækker, ikke kort.
- Intentional Density: Sæt-tabeller fordeler bredden med præcise vægte (`COL_WEIGHT_KG = 0.35f`, `COL_WEIGHT_REPS = 0.26f` osv.) og bevarer alignment mellem header og rækker.
- Typografisk Spændvidde: Brug af små, fede labels til kolonneoverskrifter (fx "SET", "KG").

## Tokens & Touch Targets
- Touch targets i `QuickExercisePickerSheet.kt` (`heightIn(min = 56.dp)`) og for `CheckColumnWidth` (56dp) overholder ≥48x48dp.
- Margin på mindst 8dp mellem numeriske inputfelter i tabeller reducerer fejltast under "træt hjerne".

## Konklusioner
Koden lever i høj grad op til målet om "træt hjerne"-tilgængelighed. Der er konsekvent brug af 48dp+ touch targets, tydelige Empty States ("Workout is empty"), og fornuftig datatæthed uden at forveksle UI-komponenter (piller vs knapper).
