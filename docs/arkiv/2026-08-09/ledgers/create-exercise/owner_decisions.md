# Ejerbeslutninger — create-exercise

Log, ikke spec. Formatet følger de øvrige skærmes `owner_decisions.md`.

## [2026-08-22] — Scope for Create / Edit Exercise (P1-P3)

Handoff: `docs/create-exercise/handoffs/create-exercise-handoff.md`

### E1 — P3: Microcopy opdatering i "Target Muscles *" (IMPLEMENTERET)

- **Konflikt / Baggrund:** Den tidligere hjælpetekst ("1st tap sets Primary (required). Up to 2 additional taps set Secondary.") var for mekanisk og instruktionspræget.
- **Ejerens valg (2026-08-22):** Opdater hjælpeteksten til:
  `"Tap to select your primary muscle. Tap up to 2 more for secondary."`
- **Fravalgt:** At fjerne hjælpeteksten helt. Selvom badges ("PRIMARY" / "SEC") giver tydelig visuel feedback, bibeholdes den opdaterede hjælpetekst som en klar rettesnor for brugeren.
- **Konsekvens:** Teksten i `EditExerciseScreen.kt` er opdateret. Ingen logiske eller funktionelle ændringer i muskelvalget.

### E2 — P1: Forstørrelse af Touch Targets på muskelchips (DROPPET)

- **Konflikt / Baggrund:** Handoffen foreslog at tvinge `IronLogFilterChip` (muskel-chips) til en minimumshøjde på `48.dp` af hensyn til touch targets under træning.
- **Ejerens valg (2026-08-22):** **DROPPET.** Eksplicit droppet efter ejerbeslutning. Standard M3 chip-højde og eksisterende padding/layout bevares som de er.
- **Konsekvens:** Ingen kodeændringer udført for P1.

### E3 — P2: Typografisk spændvidde for badges (DROPPET)

- **Konflikt / Baggrund:** Handoffen foreslog at hæve fontstørrelsen på "PRIMARY" og "SEC" badges fra `9.sp` til `11.sp` for øget læsbarhed.
- **Ejerens valg (2026-08-22):** **DROPPET.** Eksplicit droppet efter ejerbeslutning. Den nuværende badgestørrelse på `9.sp` bevares som den er.
- **Konsekvens:** Ingen kodeændringer udført for P2.

### E4 — Target Muscles Farvedifferentiering (Mulighed A — IMPLEMENTERET)

- **Konflikt / Baggrund:** Muskel-chips havde ensartet visuel containeruanset om de var valgt som primær eller sekundær.
- **Ejerens valg (2026-08-22):** **Mulighed A:**
  - Primær muskelchip: Blå (`MaterialTheme.colorScheme.primaryContainer` / `onPrimaryContainer`) med PRIMARY badge i primær blå (`MaterialTheme.colorScheme.primary`).
  - Sekundære muskelchips: Grafit/Slate industrielt look (`MaterialTheme.colorScheme.secondaryContainer` / `onSecondaryContainer`) med SEC badge (`surfaceVariant` med outline).
- **Konsekvens:** Tydelig visuel differentiering mellem primær fokusmuskel og sekundære støttemuskler.

### E5 — Brand ModalBottomSheet halv højde ved start (Mulighed A — IMPLEMENTERET)

- **Konflikt / Baggrund:** Brand ModalBottomSheet åbnede i fuld skærmhøjde som default, hvilket føltes for dominerende til et simpelt brandvalg.
- **Ejerens valg (2026-08-22):** **Mulighed A:** Sæt `skipPartiallyExpanded = false` i `rememberModalBottomSheetState(skipPartiallyExpanded = false)` i `BrandSelector`.
- **Konsekvens:** Bundarket åbner i naturlig halv højde og kan expandes ved behov.

