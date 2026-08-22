<!-- version: 2 -->
# HANDOFF: Program List
**Slug:** program-list
**Evidens:** `docs/program-list/review-evidence.md`
**Dato:** 2026-08-22

## 0. Input-status (Evidenskilde: Roborazzi / Code Inspection, tilstande)
- Kildekoden er inspiceret direkte på disk (`TrainingProgramListScreen.kt`).
- Eksisterende skærmbilleder og UI-dumps i `docs/program-list/` viser korrekt udbedring af tidligere LST-issues.
- Kontraster er verificeret ud fra `Theme.kt` tokens og overholder standarder.
- Touch targets overholder de krævede 48dp minimum.

## 1. Executive Summary & Score (1-5)
**Score: 4.5 / 5**
Skærmen er formidabelt bygget. Det er tydeligt, at tidligere handoffs har udbedret kritiske tilgængelighedsfejl, og skærmens hierarki mellem ACTIVE og INACTIVE (sorteret efter Recency) fungerer optimalt. Den eneste ridse i lakken er en ikon-kollision i Dropdown-menuen, hvor ikonerne for "Edit" og "Rename" arbejder semiotisk modsat af de standarder, som M3-designsystemet har sat. Empty State er derudover ubekræftet på en rigtig enhed (men logisk kodet).

## 2. Skærmen som helhed (De 4 spørgsmål)
1. **Viser to kort det samme tal?** Nej, data er unikt pr. række. Menuen gentager rækkens navn som en overskrift, men dette er en tilsigtet (og god) kontekstfastholdelse under destruktive handlinger.
2. **Burde flere kort slås sammen?** Nej. Rækkerne håndterer hvert deres selvstændige træningsprogram perfekt.
3. **Er der ét kort der bryder konventionen?** Det aktive program bryder bevidst konventionen ved at bruge Bold font (`RowTitle`) og en solid primary knap, hvilket skaber det ønskede "Hero"-element.
4. **Rækkefølgen:** Den nylige ændring fra alfabetisk til senest-trænet-først for inaktive programmer er ergonomisk i top.

## 3. Ordlyd & Anti-Slop
Alt microcopy er professionelt og stramt. 
- Rename-dialogen ("Rename Program", "CANCEL", "RENAME") er direkte og konstaterende uden at spørge om lov.
- Ingen unødvendige forklaringstekster (ingen "This chart shows...").

## 4. State-gaps (Empty, Loading, Error states)
- **Empty State:** `EmptyStateCompact` eksisterer med korrekt "No programs created", icon `FitnessCenter`, action "Create Program". `[UMÅLT]` i drift, da databasen indeholder data.
- **Loading / Error:** Kodet korrekt via state flows og SnackBar.

## 5. Prioriteret Action-tabel

| ID | Severity | Komponent | Problem | Specifikation | Success Metric |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **#UX-01** | Minor | `DropdownMenu` i `ProgramRow` | Semiotisk ikon-forvirring: "Rename"-punktet anvender `Icons.Default.Edit` (Blyanten), mens "Edit"-punktet (der åbner builderen) anvender `Icons.Default.Tune`. En bruger forventer at blyanten betyder "Edit". | Skift Rename-ikonet til f.eks. `Icons.Default.DriveFileRenameOutline` eller `Icons.Default.TextFields`, og brug blyanten (`Icons.Default.Edit`) til Edit (eller `Icons.Default.Build`/`Tune` hvis omdøbt til "Edit Program"). | Hvert ikon i menuen stemmer overens med den kognitive forventning for teksten uden kryds-forvirring. |
| **#UX-02** | Minor | `EmptyStateCompact` | Tilstanden er ukendt i praksis (first-run). | Generér et roborazzi preview af skærmen uden aktive programmer for at sikre at komponenten rendes centreret med det rigtige touch target på knappen. | Screenshot findes for tom skærm (first run). |

## 6. Hvad der virker (Styrker der skal bevares)
- **Norman Constraints i RenameDialog:** At Rename-knappen deaktiveres "stille" via `enabled = canConfirm` frem for at levere en voldelig error-besked ved submit, er utroligt elegant.
- **Hierarkiet for "Active":** Den lukkede menutilgang, kombineret med den store `Continue`-knap, er fremragende interaktionsdesign for "træt hjerne"-scenariet.

## 7. Åbne issues
| Status | ID | Beskrivelse |
| :--- | :--- | :--- |
| `[ÅBEN]` | #UX-01 | Ret ikoner for Edit og Rename i rækkemenuen. |
| `[ÅBEN]` | #UX-02 | Valider empty state (first run layout) med Roborazzi. |
