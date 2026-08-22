# UX Heuristics & Performance Lifting Ergonomics

## Cognitive Load Models
1. **Miller's Law (7 ± 2 items):** Do not overwhelm a single viewport. Break deep statistics into coherent cards and tabs.
2. **Hick's Law:** Minimize decision time during training. Default to the most common action (e.g. pre-filling previous weights).
3. **Fitts's Law:** Touch targets must be ≥ 48×48 dp for interactive elements (buttons, picker tiles, delete toggles).
4. **Hoober's Thumb Zone:** Primary workout interactions belong in the lower two-thirds of the screen.

## Strength Training & Gym Context
- **Glanceability (< 2 seconds):** Lifters are fatigued and moving between heavy sets. Critical numbers (Kg, Reps, RPE, 1RM) must be instantly readable at a glance without parsing sentences.
- **Sweat & Glare Contrast (≥ 7:1):** While WCAG AA is 4.5:1, gym lighting and sweaty screens require ≥ 7:1 for key lifting metrics.
- **Anti-Slop Microcopy:** No chatty AI prose, cheerleading ("Good job!"), or explanatory manuals on screen. Use concise, professional lifting terminology in English.

## Impeccable Design Heuristics (Anti-AI-Slop)
1. **Cards-Inside-Cards Discipline:** Avoid nesting containers within containers. Divide content within a card using whitespace, rhythm, or a subtle hairline rather than nested sub-cards.
2. **Visual Anchor:** Every viewport must have one clear focal point. Avoid repeating identical cards with equal visual weight.
3. **Intentional Density:** Pack dense data where comparison is needed (set tables, volume rows), but allow 16–24dp breath between main cards.
4. **Typeset Contrast:** Create crisp typographical contrast between bold tabular data values (24–36sp) and muted labels (11–12sp).
5. **Harden (Robustness & Edge-Cases):** Verify that long exercise names, 4-digit weights (`1000 kg`), and system font scaling (`1.3f`) do not break or clip layouts. Always use `TextOverflow.Ellipsis` and `maxLines`.
6. **Distill & Quiet (Signal-to-Noise Ratio):** Eliminate visual noise. If a screen has too many competing badges or icons, strip decorative markers and let bold typography and whitespace carry the hierarchy.
7. **Shape (Pre-Code Architectural Alignment):** Define the visual anchor, container hierarchy, and empty/error states before writing production composables.
