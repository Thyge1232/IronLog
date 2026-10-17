# Handoff Specifikation: Logging (Pro-modellen)

## Diagnostik & Status
Logging-skærmene (`WorkoutSessionScreen`, `WorkoutSessionComponents`, `QuickExercisePickerSheet`) understøtter i høj grad "træt hjerne" tilstand og de principper, der dikteres i Impeccable Design:
- **Touch Targets:** Minimumshøjde er respekteret (fx `56.dp` i Picker-rækker, `56.dp` Check-kolonne).
- **Glaceability:** Skærmen har et tydeligt visuelt anker. Tabellerne i sæt-logningen flugter (vægtet 0.35/0.26/0.25).
- **Fejl-fri zoner:** Gutteren (8dp) før `Check`-kolonnen adskiller læsning/editering fra commit.

## 4 Helhedsspørgsmål
1. **Har hver skærm et entydigt Visuelt Anker?** Ja. `ExerciseGridCard` header.
2. **Er intentional density bevaret?** Ja, layout med vægtfordeling er præcist udført uden at det bliver "Cards-inside-Cards" slop.
3. **Er hierarkiet tydeligt ved hurtig skanning?** Ja.
4. **Er Empty States meningsfulde?** Ja. `EmptyWorkoutContent` tilbyder "Add Exercise", "Copy from History" eller "Import Template" frem for en passiv besked.

## Specifikke Forbedringer / Handoff
Ingen alarmerende mangler fundet ved gennemgangen, men løbende fokus på:
- **Kontraster:** Fasthold `onPrimaryContainer` / `onSurfaceVariant` (≥7:1 for kritiske data, ≥4.5:1 for labels). Det overholdes for nuværende i PickerSheet og GridCard.
- **Microcopy:** Behold præcise, direkte handlingsnavne. "Swap Exercise", "Jump to Today" er fremragende og "no-nonsense".
- ALDRIG implementer produktionskode fra disse findings, men brug dokumentet som baseline til fremtidige justeringer og regresstionstests.

## Action Items (Prioriteret)
1. **Regressionstest:** Opsæt Roborazzi-tests (hvis mangler) der bevarer den strukturelle 0.14/0.35/0.26/0.25 kolonnevægtning.
2. **Numpad Flow:** Tjek at `numpadReserve` holder skærmen scrollbar, og input-fokus er indenfor tommelfingerrækkevidde. (Beregning i Screen-fil er korrekt opsat).
