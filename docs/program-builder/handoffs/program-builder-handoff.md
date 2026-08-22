<!-- version: 3 -->
# HANDOFF: program-builder
**Slug:** program-builder
**Evidens:** `docs/program-builder/review-evidence.md` og eksisterende `window_dump` filer.
**Dato:** 2026-08-22

## 0. Input-status
- **Kode på disk:** Læst (`ProgramBuilderScreen.kt`, `ProgramBuilderViewModel.kt`, `CustomProgressionBottomSheet.kt`).
- **Skærmtilstande:** Gennemgået for tomme tilstande, fejl, loading, Command Center (indstillingsrækker), uge/dagskort og bottom sheets.
- **Evidenskilder:** Roborazzi screenshots (refereret via dumps og `.kt` filer) samt `DESIGN.md`.

## 1. Executive Summary & Score (4.5/5)
Program Builder-skærmen er i fremragende stand og efterlever langt hen ad vejen de industrielle Impeccable-principper. Skærmen har gennemgået iterationer, der har fjernet Cards-inside-Cards (Command Center er konsolideret), indført `EmptyStateCompact` for tomme tilstande og forbedret typografisk hierarki.

**Kritiske observationer:**
1. **Typografi:** `DataFontFamily` med `tnum` bliver konsekvent brugt på numpad, preview-kort og steppere, hvilket forhindrer layout-jank.
2. **Touch Targets:** Alle primære interaktionsobjekter (knapper, add-exercise) overholder 48dp minimum for Fitts' lov (f.eks. `DayHeader` har 48dp box, selvom den synlige cirkel er 32dp).
3. **Anti-slop:** Microcopy er kort og præcist uden overflødige manualtekster. Dog kan få dialogtekster gøres marginalt skarpere.
4. **Advarsel / Edge-case:** Kolonnebredder (`SetsColWidthBase` m.fl.) er låst pr. ejerbeslutning.

## 2. Skærmen som helhed (De 4 spørgsmål)
1. **Viser to kort det samme tal?**
   - Nej. `CustomProgressionBottomSheet` opsummerer bevidst de valgte inputs i et separat, tonet `PreviewRow` for visuel bekræftelse, hvilket er korrekt brug af et summary-kort (read-only for at skabe glanceability).
2. **Burde flere kort slås sammen til ét?**
   - Command Center (Periodization, Auto-sync, Rotation, Targets, Volume) er allerede samlet elegant under én `IndustrialSectionCard`. Dette reducerer visuel støj markant.
3. **Er der ét kort, der bryder skærmens egen konvention?**
   - Programnavn-inputtet er ryddet op til at matche create/edit-modes og falder nu naturligt ind i hierarkiet.
4. **Rækkefølgen: Leder det, der kan handles på?**
   - Ja. Træningsdage og deres indhold har højest visuel prioritering nedad på skærmen. Top-baren kommunikerer klart gem-status ("Saving...").

## 3. Ordlyd & Anti-Slop (Før ➔ Efter tabel)

| Hvor | Nu | Forslag (Impeccable Anti-Slop) | Begrundelse |
| :--- | :--- | :--- | :--- |
| **Save Confirm Dialog** | "Saves edits to active schedule. Logged sets are unchanged." | "Logged sets remain unchanged." | "Saves edits to active schedule" er overflødig fyld, da brugeren netop trykkede Save. Fokusér udelukkende på betryggelsen for data-historik. |
| **Delete Day Dialog** | "Permanently remove \"{name}\" and all its exercises?" | "Delete \"{name}\" and all exercises?" | "Permanently" er unødvendig forstærkning i en slet-dialog. Gør handlingen krystalklar og hurtig. |

## 4. State-gaps (Empty, Loading, Error states)
- **Empty State:** `EmptyStateCompact` håndterer elegant `uiState.days.isEmpty()` med tydeligt hero-icon og stram tekst.
- **Saving State:** Auto-save er visuelt integreret i topbaren ("Saving..."). Subtitle skifter gracefully uden overflødige toasts, indtil final save (som udløser haptic).
- **Fejltilstande (Invalid input):** Numpad afviser ugyldig input og fyrer `TouchRole.REJECT` haptic feedback, som mærkes frem for læses.

## 5. Prioriteret Action-tabel

| ID | Severity | Komponent | Problem | Specifikation | Success Metric |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **#UX-01** | Minor | `IronLogConfirmDialog` (Active Save) | Overflødig manualtekst fortæller at save gemmer programmet. | Ændr `body` til: `"Logged sets remain unchanged."` i stedet for `"Saves edits to active schedule. Logged sets are unchanged."` | Dialogen har ingen ord der gentager handlingens navn. |
| **#UX-02** | Minor | `IronLogConfirmDialog` (Delete Day) | Forstærkende tillægsord slører den reelle handling. | Ændr `body` til: `"Delete \"$deleteDayName\" and all exercises?"` | Dialogen er én linje lang, let læselig på < 1 sekund. |

## 6. Hvad der virker (Styrker der skal bevares)
- Konsekvent brug af `DataFontFamily` med `tnum` sikrer, at tallene på tværs af gridet og bottom sheets står fuldstændig urokkeligt, uanset hvad der indtastes.
- Touch-targets på 48dp i `DayHeader` (ved "+" knappen) lever op til Fitts' Lov, selv med en visuelt mindre knap.
- Haptisk feedback (via `TouchRole.COMMIT` og `TouchRole.REJECT`) bruges glimrende ved tastetryk, swipes og gem.
- Bottom sheet live previews (f.eks. for backoffs) sparer atleten for mental hovedregning med træt hjerne.

## 7. Åbne issues
| Status | Problembeskrivelse |
| :--- | :--- |
| `[ÅBEN]` | Numpad-skærmens reaktion ved split-screen multitasking eller pop-up view er endnu ikke 100% verificeret pga. manglende offline-test/kørsel i dette run. |
