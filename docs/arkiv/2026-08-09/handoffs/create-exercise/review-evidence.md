# Review Evidence for Create Exercise Screen

## 1. Målinger & Tærskler
- **Touch Targets**: `IronLogFilterChip` (muskel-chips) har typisk en standardhøjde på 32dp i Material 3. I et "træt hjerne"-miljø kræves ≥48x48dp. Dette er en [ANTAGELSE] baseret på Compose-standarder, som skal bekræftes, men som ofte fejler hvis ikke eksplicit sat til `minHeight = 48.dp`.
- **Kontraster**: 
  - "PRIMARY" badge bruger `onPrimary` mod `primary`. Sikker (>4.5:1).
  - "SEC" badge bruger `onSurfaceVariant` mod `surfaceVariant`. Sikker (>4.5:1).
- **Typografi**: Badges bruger `9.sp`. Dette er meget småt og kan være svært at afkode, specielt under træning. Bør hæves til min. `10.sp` eller `11.sp`.
- **Spacing**: `24.dp` mellem vertikale sektioner (`Arrangement.spacedBy(24.dp)`). `8.dp` mellem chips i `FlowRow`.

## 2. Impeccable Design & Anti-Slop
- **Cards-inside-Cards**: Undgået. Der bruges sektionskort (`IndustrialSectionCard`), og indholdet heri er primært input-felter og chips, ikke flere kort.
- **Visual Anchor**: Godt forankret med `CompactIndustrialTopBar` og `IronLogPrimaryButton` i bunden. `Surface` omkring bunden med shadow elevation sikrer adskillelse fra scroll-indhold.
- **Intentional Density**: Fin density med `FlowRow`, men `9.sp` font er for lille.
- **Microcopy**: Hjælpeteksten "1st tap sets Primary (required). Up to 2 additional taps set Secondary." er mekanisk og lidt lang. Foreslår: "Tap a muscle to set as Primary. Tap up to 2 more for Secondary." eller blot at lade interaktionen tale for sig selv, da badging ("PRIMARY" / "SEC") giver tydelig feedback.

## 3. Logik for Muskelvalg
- **Flow**: Allerede implementeret som én samlet kasse. `ViewModel` håndterer korrekt, at første tap sætter `Primary`, næste taps sætter `Secondary` (max 2). Hvis man afvælger `Primary`, promoveres første `Secondary` til `Primary`. Dette er et meget robust og intuitivt flow for brugeren.
