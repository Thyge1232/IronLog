<!-- version: 1 -->
# HANDOFF: Program Builder Screen
**Slug:** `program-builder`
**Dokumentation:** `docs/program-builder/handoffs/program-builder-handoff.md`
**Dato:** 2026-08-22

---

## 0. Input-status & Evidenskilde
- **Kildekode:**
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt` (2.450 linjer)
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/CustomProgressionBottomSheet.kt`
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderViewModel.kt`
  - `DESIGN.md` (K13 typografi, Impeccable discipliner)
- **Visuel evidens:** `docs/program-builder/` eksisterende handoffs og Roborazzi-tests.

---

## 1. Executive Summary & Samlet Score: 4.0 / 5
`ProgramBuilderScreen` er et teknisk mesterværk med avanceret drag-and-drop, inline-progressioner, mesocycle-håndtering og ugetildeling. Den har dog et par **Impeccable anti-patterns** og **styrkeløft-ergonomiske svagheder**:
1. **Cards-inside-Cards i Dags- og Øvelsessektioner:** Øvelser ligger inde i dagskort, som igen indeholder indlejrede container-fliser for sæt, reps og progressioner.
2. **Manglende Optisk Typografisk Adskillelse i Øvelses-Headeren:** Sæt- og rep-angivelser (`3 sets × 8-10 reps`) står i én uformateret tekststreng i stedet for fremhævet `DataFontFamily` tal med dæmpede enheder (`sets`, `reps`).
3. **Flere uafhængige progression-etiketter:** Knapperne til valg af progression (`Double Progression`, `Wave Loading`) bruger undertiden forskellige outline- og container-stile.

---

## 2. De 4 Helhedsspørgsmål & Impeccable Design Critique

1. **Viser to elementer samme information?**
   - Ja: Både den øverste dags-oversigt og selve dagskortet gentager antallet af øvelser og volumen. Det øverste panel bør være en ren kompakt navigationsbjælke.
2. **Burde flere elementer slås sammen?**
   - Øvelseskortets indvendige steppere (Sæt, Min Reps, Max Reps, RPE) kan med fordel struktureres med rene `DividerHairline` opdelinger frem for bokse-i-bokse.
3. **Bryder skærmen egne konventioner?**
   - De fleste bundskuffer er opgraderet med `IronLogSheetHeader`, men enkelte interne dialoger bruger ældre Material-stil.
4. **Leder det, der kan handles på?**
   - Ja: Dagens aktive øvelsesliste og "Add Exercise" er let tilgængelige.

---

## 3. Ordlyd & Anti-Slop (Før ➔ Efter)

| Placering | Før (Gammel tekst) | Efter (Impeccable forslag) | Begrundelse |
| :--- | :--- | :--- | :--- |
| **Progression Badge** | `Custom Progression Model` | `CUSTOM PROGRESSION` | Stram K13 typografi. |
| **Volume Summary** | `Total estimated volume: 12,400 kg` | `EST. VOL · 12,400 KG` (`DataFontFamily` tnum) | Øjeblikkelig aflæsning (<2s). |
| **Empty Day State** | `No exercises added to this day yet` | `NO EXERCISES IN THIS SESSION` | Rå, direkte stil. |

---

## 4. Prioriteret Action-Tabel

| ID | Severity | Komponent | Problem | Specifikation | Målbar Succes |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **#PB-01** | **Major** | `ExerciseCard` i `ProgramBuilderScreen.kt` | Manglende optisk adskillelse på sæt/reps i øvelses-overskriften. | Formatér sæt og reps med `DataFontFamily` (tnum, fed), og dæmp `SETS` og `REPS` med `onSurfaceVariant`. | Krystalklar aflæsning på under 2 sekunder. |
| **#PB-02** | **Minor** | `ProgramBuilderScreen.kt` (Progression Badges) | Inkonsekvent badge-styling på valgte progressionsmodeller. | Standardisér alle progressionsmærkater til `MetaBadge` med `RoundedCornerShape(4.dp)` og `primaryContainer` farve. | 100% konsistens på tværs af programbyggeren. |
| **#PB-03** | **Minor** | `ProgramBuilderScreen.kt` (Anti-Nesting) | Flere indlejrede bokse i øvelseskortet skaber unødig visuel støj. | Erstat indvendige bokse med 8dp spacing og 1dp `DividerHairline`. | Renere layout jf. Cards-inside-Cards reglen. |
