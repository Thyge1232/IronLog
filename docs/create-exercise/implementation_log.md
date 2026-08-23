# Implementeringslog — create-exercise

## [2026-08-22] — Implementering: `create-exercise` (#P3 Microcopy)

- **Handoff-fil:** `docs/create-exercise/handoffs/create-exercise-handoff.md`
- **Ejerbeslutning:** `docs/create-exercise/owner_decisions.md`
- **Status:** `IMPLEMENTED`
- **Severity:** Low (Microcopy forbedring)
- **Problem:** Hjælpeteksten under sektionen "Target Muscles *" var for mekanisk ("1st tap sets Primary (required). Up to 2 additional taps set Secondary.").
- **Tilvalgt løsning:**
  - Opdateret hjælpeteksten i `EditExerciseScreen.kt` linje 296 til:
    `"Tap to select your primary muscle. Tap up to 2 more for secondary."`
- **Fravalgte ændringer (Droppet af ejer):**
  - **P1 (Touch Targets for muskel-chips):** Droppet efter eksplicit ejerbeslutning. Standard M3 chip-højde og padding bevares uændret.
  - **P2 (Badge Læsbarhed / Fontstørrelse):** Droppet efter eksplicit ejerbeslutning. Badge-tekststørrelse på `9.sp` bevares uændret med `design-rules:allow K13-fontsize` kommentar.
- **Acceptkriterier adresseret:** P3 opfyldt ordret.
- **Filer ændret:**
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt`
  - `docs/create-exercise/owner_decisions.md` (ny fil)
  - `docs/create-exercise/implementation_log.md` (ny fil)
- **Verifikation:**
  - `python tools/detect_antipatterns.py` — KØRT: 0 fund i `EditExerciseScreen.kt`.
  - `./gradlew designRules` — BUILD SUCCESSFUL (0 violations).
  - `./gradlew testDebugUnitTest` — BUILD SUCCESSFUL (927 tests, 0 fejl, 0 skipped).
  - `./gradlew assembleDebug` — BUILD SUCCESSFUL.
  - `./gradlew verifyDesign` — BUILD SUCCESSFUL.
- **Resterende risiko:** Ingen. Ændringen er isoleret til en statisk hjælpetekst-streng i UI.

---

## [2026-08-22] — Implementering: `create-exercise` (Target Muscles Differentiering & Brand Half-Height Sheet)

- **Handoff-fil:** Grill-me beslutninger (Mulighed A, Mulighed A).
- **Ejerbeslutning:** `docs/create-exercise/owner_decisions.md` (E4, E5)
- **Status:** `IMPLEMENTED`
- **Severity:** Medium
- **Tilvalgte løsninger:**
  1. **Target Muscles Farvedifferentiering (E4):**
     - Primær muskelchip: Blå (`primaryContainer`/`onPrimaryContainer`) med PRIMARY badge i primær blå (`primary`/`onPrimary`).
     - Sekundære muskelchips: Industrielt grafit/slate look (`secondaryContainer`/`onSecondaryContainer`) med SEC badge (`surfaceVariant` med outline).
     - `IronLogFilterChip` udvidet med valgfri `colors: SelectableChipColors` parameter og `ironLogSecondaryChipColors()` hjælpefunktion i `ChipColors.kt`.
  2. **Brand ModalBottomSheet halv højde ved start (E5):**
     - Sæt `skipPartiallyExpanded = false` i `rememberModalBottomSheetState(skipPartiallyExpanded = false)` i `BrandSelector` (`EditExerciseScreen.kt`).
- **Filer ændret:**
  - `app/src/main/java/com/example/mymenuapp/ui/components/ChipColors.kt`
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt`
  - `docs/create-exercise/owner_decisions.md`
  - `docs/create-exercise/implementation_log.md`
- **Verifikation:**
  - `python tools/detect_antipatterns.py` — PASS
  - `./gradlew testDebugUnitTest` — PASS
  - `./gradlew assembleDebug` — PASS
- **Resterende risiko:** Ingen.

