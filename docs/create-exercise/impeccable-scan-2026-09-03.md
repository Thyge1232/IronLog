# Impeccable Native Audit — CREATE/EDIT EXERCISE SCREEN

- **Screen:** Create / Edit Exercise Screen (`com.example.mymenuapp.ui.screens.training.exercises.library.EditExerciseScreen`)
- **Date:** 2026-09-03
- **Method:** Code-level audit
- **Primary sources:**
  - Code: `EditExerciseScreen.kt` (703 l.)
- **Platform reference:** Android Material 3. Procedure: `reference/audit.native.md`.

---

## Audit Health Score

| # | Dimension | Score | Key Finding |
|---|-----------|-------|-------------|
| 1 | Accessibility | 3/4 | God brug af semantics og clickable overlays. `BrandSelector` mangler lidt struktur i TalkBack. |
| 2 | Performance | 4/4 | Ren `LazyColumn` virtualisering og `FlowRow` til muskelgrupper, håndterer recomposition godt. |
| 3 | Appearance & Theming | 4/4 | Heavy Forge Console tokens (tnum, industrial cards, IronLog-komponenter) overholdes præcist. |
| 4 | Platform Conformance | 4/4 | Fremragende brug af `BackHandler` til discard, og `imePadding`/`navigationBarsPadding` beskytter mod system-UI overlap. |
| 5 | Adaptivity | 4/4 | `FlowRow` skalerer naturligt ved `fontScale 1.3x`. |
| **Total** | | **19/20** | **Excellent (18-20)** |

---

## Platform Conformance Verdict

**Verdict: native — Fuld Material 3 overholdelse med industrielt særpræg.**
Skærmen benytter systemets overflader korrekt (ModalBottomSheet til brandvalg) og håndterer IMEs (tastatur) perfekt via `imePadding` på bundbaren, så "SAVE EXERCISE" altid er synlig uden at springe undervejs. `BackHandler` forhindrer tab af data, hvilket er et essentielt native mønster.

---

## Executive Summary

- **Audit Health Score: 19/20 (Excellent).**
- **Antal fund opdelt efter alvorlighed: P0 = 0, P1 = 0, P2 = 2, P3 = 1.**
- **Vigtigste fund (P2):**
  1. **Samlet beskrivelse af Target Muscles (Accessibility):** "PRIMARY" og "SEC" badges læses muligvis som adskilte fra musklens navn, hvilket gør det tungt for skærmlæsere.
  2. **BrandSelector klik-overlay (Accessibility):** Det gennemsigtige overlay fanger klik, men TalkBack-brugere kan finde både `TextField` og overlay'et.
- **Anbefalede næste skridt:** Kør `$impeccable harden` for at forbedre semantics på Target Muscles og BrandSelector.

---

## Detailed Findings by Severity

### P0 — Blocking
*Ingen.*

### P1 — Major
*Ingen.*

### P2 — Minor

**A-1. Muskel-chips kan være kluntede for TalkBack.**
- **Placering:** `EditExerciseScreen.kt:355` (`IronLogFilterChip` modifier semantics).
- **Kategori:** Accessibility.
- **Konsekvens:** TalkBack læser `stateDescription` ("Primary muscle"), men kan snuble over de visuelle badges inde i `label`, hvilket giver dobbelt-oplæsning.
- **Retningslinje:** WCAG 4.1.2 (Name, Role, Value).
- **Løsning:** Brug `clearAndSetSemantics` på label-indholdet inde i chippen for kun at stole på `stateDescription` + muskelnavn.
- **Foreslået kommando:** `$impeccable harden`.

**A-2. Dobbelt fokus i BrandSelector.**
- **Placering:** `EditExerciseScreen.kt:560` (Gennemsigtig `Box` overlay).
- **Kategori:** Accessibility.
- **Konsekvens:** Det usynlige overlay fanger klik (for at åbne bottom sheet), men selve `IronLogTextField` er også i Accessibility-træet, hvilket giver to fokus-punkter for samme handling.
- **Løsning:** Gør selve tekstfeltet udelukket fra accessibility (`clearAndSetSemantics`), og lad overlayet bære `contentDescription = "Brand picker, currently selected: $selectedBrand"`.
- **Foreslået kommando:** `$impeccable harden`.

### P3 — Polish

**A-3. LoadingArea mangler liveRegion.**
- **Placering:** `EditExerciseScreen.kt:272`.
- **Kategori:** Accessibility.
- **Konsekvens:** Når øvelsen loades, vises teksten "Loading exercise". TalkBack-brugere får ikke altid dette læst op med det samme.
- **Løsning:** Tilføj `Modifier.semantics { liveRegion = LiveRegionMode.Polite }` på LoadingArea.
- **Foreslået kommando:** `$impeccable polish`.

---

## Positive Findings

1. **Perfekt IME-Håndtering:** `imePadding()` på bundbaren sikrer at SAVE-knappen løftes organisk når tastaturet åbnes.
2. **Beskyttelse mod datatab:** `BackHandler` fanger exit-forsøg hvis der er ændringer, og giver en "Discard?" dialog.
3. **DataFontFamily konsekvens:** "PRIMARY" og "SEC" badges bruger korrekt `DataFontFamily` med `tnum` og bold weight for optimal optisk balance, præcis som `DESIGN.md` foreskriver.

---

## Recommended Actions

1. **[P2] `$impeccable harden`**: Forbedr TalkBack semantics på Target Muscle chips og BrandSelector klik-overlayet.
2. **[P3] `$impeccable polish`**: Tilføj `liveRegion` til `LoadingArea`.
