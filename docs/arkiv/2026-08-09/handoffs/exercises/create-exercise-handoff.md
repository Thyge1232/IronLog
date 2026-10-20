<!-- version: 1 -->
# HANDOFF: Create / Edit Exercise Screen
**Slug:** `create-exercise`
**Evidens:** `docs/exercises/screenshots/` og `app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt`
**Dato:** 2026-08-22

---

## 0. Input-status & Evidenskilde
- **Kildekode:**
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseScreen.kt` (653 linjer)
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/exercises/library/EditExerciseViewModel.kt`
  - `DESIGN.md` (K13 typografi, Impeccable arkitektur)
- **Live Evidens:**
  - `docs/exercise-library/screenshots/create-exercise-01-top.png`
  - `docs/exercise-library/screenshots/create-exercise-02-bottom.png`
  - `docs/exercise-library/screenshots/create-exercise-03-advanced.png`
  - `docs/exercise-library/screenshots/create-exercise-05-increment.png`
  - `docs/exercise-library/screenshots/create-exercise-06-brand-sheet.png`

---

## 1. Executive Summary & Samlet Score: 4.8 / 5
Create/Edit Exercise-skærmen er intuitiv, ergonomisk og følger det industrielle designsystem med `IndustrialSectionCard`, `IronLogFilterChip` og en fastforankret bundbjælke med `SAVE EXERCISE`.

### 🌟 Hovedstyrker:
1. **Industriel Form-Struktur:** Sektioner er klart opdelt i obligatoriske (`Name *`, `Primary Muscle *`) og valgfrie (`Secondary Muscles`, `Equipment`, `Brand & Increment`).
2. **Progressive Disclosure:** Udstyrsrelaterede detaljer (Brand & Increment) vises kun, når relevant udstyr vælges (skjult ved Bodyweight).
3. **Ergonomiske Chips:** Alle muskel- og udstyrs-chips overholder 48dp touch targets og har haptisk feedback.

---

## 2. De 4 Helhedsspørgsmål

1. **Viser to elementer samme information?**
   - *Nej.* Hver sektion håndterer ét velafgrænset aspekt af øvelseskonfigurationen.
2. **Burde flere elementer slås sammen?**
   - *Nej.* Den trinvise formular er let at overskue ved scrolling.
3. **Bryder skærmen egne konventioner?**
   - *Kun én lille detalje:* I `BrandSelector` ModalBottomSheet er headeren håndskrevet med `onSurface` farve frem for at bruge den standardiserede `IronLogSheetHeader` med `primary` accentfarve.
4. **Leder det, der kan handles på?**
   - *Ja.* `SAVE EXERCISE` knappen er fast forankret i bunden over tastaturet (`imePadding()`).

---

## 3. Prioriteret Action-Tabel

| ID | Alvorlighed | Placering | Problem | Anbefalet Løsning | Gevinst |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **#CE-01** | Minor | `EditExerciseScreen.kt` (linje 526-544) | `BrandSelector` ModalBottomSheet header bruger rå `Row` med `onSurface` farve i stedet for `IronLogSheetHeader`. | Opgradér til `IronLogSheetHeader(onClose = { sheetExpanded = false })` med `primary` titel. | 100% konsistens med alle andre bundskuffer i appen. |
| **#CE-02** | Polish | `EditExerciseScreen.kt` (linje 437) | `BrandSelector` textfield har redundant overlay-box. | Forenkl klik-håndteringen så klik på hele feltet åbner arket uden lag-støj. | Renere kode og hurtigere klikrespons. |

---

## 4. Konklusion
Skærmen er i fremragende stand og klar til produktion. #CE-01 er en mindre poleringsopgave til konsistens.
