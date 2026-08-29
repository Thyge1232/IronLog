# Program Builder + Volume Cockpit — kombineret scan

**2026-08-29** · enhed `mba6skkfrwgi4tqw` · 1080×2400 · density 440 (2,75 px/dp) · font_scale 1,0

Kombinerer **impeccable native audit** (kode-niveau, 5 dimensioner, score 0–4) og **ux-auditor enhedsscan** (ADB screencap + uiautomator-dumps). Scope: Program Builder-skærmen og den Volume Cockpit-overlay den åbner.

## Metode-begrænsning

Scannet kørte på en model uden billed-input. Visuelle fund er derfor **målt** på UI-dumps (bounds, content-desc, tekst) + farve-tokens + kilde — ikke på pixel-øjemål. Screenshots er gemt som evidens til ejeren. Hvor en påstand ikke er målt, er den mærket.

## Evidensfiler

| Fil | Tilstand |
|---|---|
| `screenshots/01-builder-dark-expanded-foer.png` + `dumps/01-…-foer.xml` | Builder, mørk, dag "Upper 1 - Strength" udvidet |
| `screenshots/02-volume-cockpit-dark.png` + `dumps/02-…xml` | Volume Cockpit, mørk |
| `screenshots/03-periodization-sheet-dark.png` + `dumps/03-…xml` | Periodization-sheet, mørk |
| `screenshots/05-builder-light.png` | Builder, lys (uden dump — touch-targets er tema-uafhængige) |
| `screenshots/06-builder-dark-efter.png` | Mørk efter lys-tema-test (night gendannet) |
| `screenshots/07-builder-dark-restored.png` + `dumps/07-restore-verify.xml` | Endelig gendannelse — top = programnavn + Command Center, ingen Undo/numpad |

**Enheds-hændelse under scannet:** ADB-forbindelsen faldt ud flere gange (USB), hvilket gav forældede dumps midtvejs. Under navigationen opstod én utilsigtet celle-ændring, som blev rullet tilbage med appens egen Undo — alle 24 værdier i den udvidede dag er efterfølgende verificeret identiske mod "før", og `canUndo` er false. Ingen varig dataændring. Numpad og tom tilstand er derfor kun delvist dækket (se State-gaps).

---

## Audit Health Score (impeccable)

| # | Dimension | Score | Vigtigste fund |
|---|---|---|---|
| 1 | Accessibility | **3/4** | Celler 36–44dp brede (under 48dp); ellers fremragende labeling |
| 2 | Performance | **4/4** | LazyColumn, derivedStateOf/remember, debouncet autosave — kode-niveau |
| 3 | Appearance & Theming | **4/4** | Ingen rå hex uden for Theme.kt; begge skemaer førsteklasses |
| 4 | Platform Conformance | **4/4** | Ren Compose/M3; Back + insets håndteret; ingen web-port-tells |
| 5 | Adaptivity | **2/4** | Telefon-only; ingen tablet/landskab/size-class; font-scale håndteret |
| **Total** | | **17/20** | **Good — adressér de svage dimensioner** |

## Platform Conformance Verdict

**Bestået.** Skærmen læser som en native Compose/M3-app: Material-komponenter (Scaffold, ModalBottomSheet, AlertDialog, DropdownMenu, IconButton, én neutral ExtendedFAB, Snackbar), Material Icons konsekvent, `BackHandler` der blot flusher pending save og lader system-Back fortsætte (intet hijack), `Scaffold`-insets + `navigationBarsPadding` i arkene. De custom-komponenter (IronLogRow, GridCell, CustomNumpad, IndustrialSectionCard) er M3-temaede, ikke iOS-portede. Ingen fund.

---

## Executive Summary

- **impeccable: 17/20 (Good)** · **ux-auditor: 4,0/5,0** — en gennemarkedt skærm med én strukturel ergonomisk begrænsning.
- **Ingen P0.** Ét P1 (cellebredde, ejer-begrænset), resten P2/P3.
- **Værste fund:** de fire redigerbare celler i øvelses-tabellen er 48dp **høje** men 36–44dp **brede** — under Material's 48×48dp-minimum, på skærmens tættest-trykkede flade.
- **Stærkest:** contentDescription-disciplinen (unikke, kontekstuelle labels overalt) og det industrielle mørke tema med `tnum` på alle tal.

---

## Detailed Findings by Severity

### [P1] Redigerbare celler under 48dp i bredden

- **Location:** `ProgramBuilderScreen.kt` `GridCell` / `ExerciseGridRow` (kolonner Sets·Kg·Reps·RPE); `VolumeCockpitScreen` er ikke berørt.
- **Category:** Accessibility (touch targets).
- **Målt (01-dump, dark):** Sets 44dp · Kg 44,4dp · Reps 36dp · RPE 40,7dp bredt; alle 132px = 48dp høje.
- **Impact:** et tryk 2dp forkert rammer nabofeltet og skriver et forkert tal i programmet — opdages først på platformen.
- **Guideline:** Material 48×48dp-minimum (android.md "Touch targets").
- **Dokumenteret constraint:** `BLD-05` i koden forklarer at rækken er 393dp, navnet tager 174dp, og fem 48dp-mål kræver 240dp. Ejeren har samtidig frosset kolonnebredder og skriftstørrelser. Løsningen var 8dp separation via `CellTouchInset` — hvilket allerede afbøder det værste.
- **Recommendation:** Ikke en ny rettelse uden ejerbeslutning. Hvis den genåbnes: overvej at lade cellen fylde hele 48dp i højden og tage bredden fra menu-kolonnen, eller flyt RPE til en dialog. Ellers accepter den som dokumenteret tradeoff.
- **Suggested command:** `$impeccable adapt` (eller ejer-dialog først).

### [P2] Telefon-only, ingen adaptivitet

- **Location:** hele skærmen; fast bredde-gitter (`gridColumnWidths`).
- **Category:** Adaptivity.
- **Impact:** ingen tablet/size-class/landskab-håndtering; gitteret er designet til 393dp bredde.
- **Guideline:** android.md "Layout & structure" / "Adaptivity".
- **Note:** produktet er en gym-floor, én-hånds telefon-app (PRODUCT.md). Landskab/tablet er uden for scope — men dimensionen scorer 2/4 af den grund, og det skal stå som en bevidst beslutning, ikke et overset hul.
- **Recommended action:** ingen nu; dokumentér "telefon-portræt" som bevidst produktramme.

### [P3] Programnavn-feltet mangler eksplicit label-semantik

- **Location:** `ProgramBuilderScreen.kt` ~linje 645 (`BasicTextField`).
- **Impact:** TalkBack læser værdien ("Upper/Lower Bench") men ikke at det er programnavnet.
- **Recommendation:** tilføj `Modifier.semantics { contentDescription = "Program name" }` på feltet.

### [P3] Cockpit gentager uge-nummeret

- **Location:** `VolumeCockpitScreen.kt` Cycle Strip vs. Block Status-KPI.
- **Målt (02-dump):** "Peak · Week 1 of 2" (cycle strip) **og** "Week 1 of 2" + "Peak" (KPI) — samme oplysning to steder på én skærm.
- **Recommendation:** lad KPI'en vise noget det andet ikke gør (fx deload/taper-status eller resterende uger), eller drop den ene.

### [P3] Block Type-chips annoncerer ikke valgt-tilstand (uafklaret)

- **Location:** `ProgramPeriodizationSheet` → `IronLogFilterChip`.
- **Målt (03-dump):** chips vises som ren tekst ("Peak"), ingen `selected`-markør i dumpet. TalkBack-annoncering afhænger af `IronLogFilterChip`'s interne `selected`-semantik — **ikke verificeret** (lav konfidens; skal tjekkes i komponenten).
- **Recommendation:** verificér at valgt chip annoncerer "selected".

---

## Domain-evaluering (ux-auditor)

- **Glanceability:** kritisk data (sæt/kg/reps/RPE) i `DataFontFamily` med `tnum` — tal skifter ikke bredde, aflæses under 2 s. Godt.
- **Énhånds/tommel-zone:** FAB "SAVE PROGRAM" i bunden (prime-zone); numpad i bunden. Cellerne ligger midt — acceptabelt.
- **Fejltolerance:** sletninger er altid bag `IronLogConfirmDialog` (slet dag/øvelse navngiver objektet — `BLD-02`). Back flusher autosave. Godt.
- **Skærmen som helhed:**
  - To kort med samme tal: **kun** uge-nummeret (P3 ovenfor). Regnet efter: "45 sets · on target" (builder Volume-række) og "45/45" (cockpit) er **samme tal på tværs af to skærme** — en teaser og en detalje, ikke redundant.
  - Burde kort være ét: Cockpittets 2 KPI'er (Block Status, Total Targets) understøtter hver sin beslutning — behold.
  - Konventionsbrud: ingen; `TAPER`-badge følger appens pill-sprog.
  - Leder det handlingsbare: Command Center (periodization/autosync/volume) ligger over dagene; dagene følger umiddelbart. OK.
- **Ordlyd:** ingen gentagelser, ingen forklarende fyld, ingen forkortelser der kræver gæt. "Progression is set per exercise, in its row menu." er nødvendig kontekst (erstatter et misvisende kort), ikke støj. Ingen fund.

---

## State-gaps

| Tilstand | Dækket? | Kvalitet |
|---|---|---|
| Loading (cockpit `state == null`) | kilde | `CircularProgressIndicator` — markerer bare aktivitet; OK, ingen opfattet-ventetids-optimering |
| Error (cockpit `hasError`) | kilde | "Failed to load volume targets" + "Check storage and retry" — hjælper, men RETRY findes ikke i cockpittet (kun i builder-snackbaren) |
| Empty (builder, ingen dage) | kilde | "Program name required" + "Add at least one training day" — guider mod handling. Godt |
| Empty (cockpit, ingen muskler) | kilde | "No muscles visible" + "EDIT MUSCLES"-knap — guidende. Godt |
| Offline | — | appen er offline-first; ingen netafhængighed. Ikke relevant |
| Dark mode | **fanget live** | fanget (01/02/03) |
| Light mode | **fanget live** | fanget (05) — kontrast fra `LightColorScheme`-tokens |
| Numpad | **ikke rent fanget** | åbnedes transient under navigation (forældede dumps); `CustomNumpad` er delt komponent, dokumenteret (LX18/LX17) |

---

## Positive Findings

1. **contentDescription-disciplin.** Unikke, kontekstuelle labels overalt: "Add exercise to Upper 1 - Strength", "More options for Bench Press", "Collapse Upper 1 - Strength". Modellen for hvordan a11y skal gøres.
2. **Mergede KPI-semantik.** "45 of 45 sets" som ét annonceret tal (`mergeDescendants`), i stedet for løse "45", "45", "SETS".
3. **Haptik på hver interaktion.** `TouchRole.TICK/COMMIT/REJECT/GRAB` — bekræfter handlinger uden at kræve øjenkontakt, præcis hvad en træt hjerne under stangen har brug for.
4. **Industrielt mørkt tema** med begge skemaer defineret og `tnum`-tal — genskin- og sved-venligt.
5. **`BLD-05`'s 8dp-separation** mellem cellerne — et gennemtænkt tradeoff, ikke en patch.

---

## Recommended Actions

1. **[P1] Ejer-dialog om cellebredde** — `BLD-05` er besluttet og frosset; genåbn kun hvis ejeren vil. Mapping: `$impeccable adapt`.
2. **[P3] `$impeccable clarify`** — programnavn-label + bekræft chip-selected-annoncering.
3. **[P3] `$impeccable polish`** — cockpit uge-redundans.
4. Re-run `$impeccable audit` efter rettelser for at se scoren flytte sig.

---

## Åbne issues

| ID | Status | Severity | Kort problem | Næste handling |
|---|---|---|---|---|
| PB-AUD-01 | ÅBEN | P1 | Celler 36–44dp brede (under 48dp) | Ejer-dialog; `BLD-05` er gældende constraint |
| PB-AUD-02 | ÅBEN | P2 | Telefon-only, ingen adaptivitet | Dokumentér "telefon-portræt" som produktramme |
| PB-AUD-03 | ÅBEN | P3 | Programnavn-felt mangler label-semantik | Tilføj `contentDescription` |
| PB-AUD-04 | ÅBEN | P3 | Cockpit gentager uge-nummer | Drop eller differentiér KPI'en |
| PB-AUD-05 | ÅBEN | P3 | Chip-selected-annoncering uafklaret | Tjek `IronLogFilterChip`-semantik |
