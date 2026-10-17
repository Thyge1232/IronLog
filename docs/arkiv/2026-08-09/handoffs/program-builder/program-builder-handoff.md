<!-- version: 4 -->
# HANDOFF: Program Builder Screen
**Slug:** `program-builder`
**Evidens:** `docs/program-builder/` og `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt`
**Dato:** 2026-08-22

---

## 0. Input-status & Evidenskilde
- **Kildekode:**
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/ProgramBuilderScreen.kt` (2.886 linjer)
  - `app/src/main/java/com/example/mymenuapp/ui/screens/training/program/create/CustomProgressionBottomSheet.kt`
  - `app/src/main/java/com/example/mymenuapp/ui/components/IronLogRows.kt`
  - `DESIGN.md` (K13 typografi, Impeccable discipliner)
- **Status:** Alle porte grønne (924 enhedstests, assembleDebug, verifyRoborazziDebug).

---

## 1. Executive Summary & Samlet Score: 4.8 / 5
Program Builder-skærmen er appens mest avancerede og gennemarbejdede flade. Den kombinerer et robust tabulært grid (`Sets · Kg · Reps · RPE`) med fleksibel drag-and-drop sortering, indlejrede progressioner og live volumenberegning.

### 🌟 Hovedstyrker:
1. **Tabulær Typografi (`tnum`):** Alle numeriske celler i `GridCell`, numpad og `PreviewRow` anvender nu `fontFeatureSettings = "tnum"`, hvilket eliminerer enhver form for layout-jank under redigering.
2. **Standardiserede Badges:** `RowProgressionTag` anvender `MetaBadge`-arkitektur med 4dp afrundede hjørner og dæmpet `primaryContainer` baggrund.
3. **Ergonomiske Hitboxe (Fitts' Lov):** `CellTouchInset` (4dp per side) sikrer 8dp separation mellem naboceller, selvom de tegnede kolonner står tæt.

---

## 2. De 4 Helhedsspørgsmål & Impeccable Design Critique

1. **Viser to elementer samme information?**
   - *Nej.* Command Center konsoliderer Block Type, Auto-sync, Rotation, Targets og Planned Volume under én samlet sektion (`IndustrialSectionCard`).
2. **Burde flere elementer slås sammen?**
   - *Nej.* Dags-headeren og tabellen er bundet sammen i en `stickyHeader`, så kolonneoverskrifterne (`Exercise · Sets · Kg · Reps · RPE`) forbliver synlige under scroll.
3. **Bryder skærmen egne konventioner?**
   - *Nej.* Alle dialoger og bundskuffer anvender `IronLogSheetHeader` og `IronLogConfirmDialog`.
4. **Leder det, der kan handles på?**
   - *Ja.* Handlingsknapper (Add Exercise, Save FAB, Numpad) er tydeligt vægtede i det visuelle hierarki.

---

## 3. Ordlyd & Anti-Slop (Nuværende Tilstand)

| Placering | Nuværende Tekst | Status |
| :--- | :--- | :--- |
| **Save Confirm Dialog** | `"Logged sets remain unchanged."` | ✅ Krystalklar, ingen overflødig manualtekst. |
| **Delete Day Dialog** | `"Delete \"$deleteDayName\" and all exercises?"` | ✅ Direkte og handlingsorienteret. |
| **Progression Badge** | `BLOCK SYNC`, `HIT STANDARD`, `STRAIGHT SETS`, `CUSTOM` | ✅ Stram K13 versal-typografi. |
| **Volumen Teaser** | `On Target (18 sets)` / `Warning: 4 sets below target` | ✅ Hurtig aflæsning (<2s). |

---

## 4. State-Gaps
- **Empty State:** `EmptyStateCompact` håndterer tomme programmer (`uiState.days.isEmpty()`) med `FitnessCenter` ikon og "Add Day" knap.
- **Saving State:** Auto-save kommunikeres elegant i topbaren ("Saving...").
- **Fejl-feedback:** Numpad afviser ugyldige værdier med haptisk `TouchRole.REJECT` (mærkes frem for at forstyrre med dialoger).

---

## 5. Konklusion & Status
Skærmen er i **produktionsklar stand**. Ingen åbne blockers eller regressionsrisici.
