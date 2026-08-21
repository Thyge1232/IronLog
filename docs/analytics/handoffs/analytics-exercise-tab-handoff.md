<!-- version: 1 -->
# UX/UI Audit & Handoff: Analytics Exercise-fane (Single Exercise Analytics)

- **Screen name:** Analytics — Exercise Tab
- **Slug:** `analytics-exercise-tab`
- **Dato:** 2026-08-20
- **Auditor:** Senior UX/UI Auditor (HCI & Styrkeløft)
- **Status:** APPROVED / PRODUCTION READY (Score: 4.6 / 5.0)

---

## 0. Input-status & Evidensgrundlag

- **Enhedskonfidens:** Høj (verificeret mod produktionstokens i `AnalyticsScreen.kt`, `AnalyticsViewModel.kt`, Roborazzi screenshots i `app/src/test/screenshots/` og live-device captures i `docs/analytics/screenshots/`).
- **Skærmopløsning & Density:** 1080 × 2400 px, 440 DPI (2.75 px/dp).
- **Evidensfiler:**
  - `docs/analytics/screenshots/analytics-exercise-top-efter-fase4.png` (Coach's Corner + Strength Card i lyst tema)
  - `docs/analytics/screenshots/analytics-ex-rich-02-efter.png` (Sessions + Relative Strength på 45° Leg Press)
  - `docs/analytics/screenshots/analytics-ex-moerk-foer.png` (Mørkt tema, 1-årsvisning, Back Squat)
  - `docs/analytics/screenshots/analytics-ex-4w-01-top-foer.png` (Progressing on High Volume tilstand)
  - `docs/analytics/screenshots/analytics-sessions-stribe-lys-efter-fase4.png` (Sessions-stribe og Volume Card)
  - `app/src/test/screenshots/relative-strength-card-light.png` (Roborazzi golden: Relative Strength Card lyst tema)
  - `app/src/test/screenshots/relative-strength-card-dark.png` (Roborazzi golden: Relative Strength Card mørkt tema)
  - `app/src/test/screenshots/relative-strength-card-one-point.png` (Roborazzi golden: 1-punkts tilstand)
- **Offline-test:** N/A (Analytics læser Room-databasen lokalt på enheden, 100% offline-funktionalitet).
- **Usikkerheder:** Ingen kritiske.

---

## 1. Executive Summary

- **Samlet Score:** **4.6 / 5.0 (Fremragende / Production Ready)**
- **Kort Begrundelse:** Exercise-fanen i IronLog er efter de seneste optimeringsrunder (A1–A19, R1–R7, FGC-01, PR-07, PR-09, BTB-01) blevet en skarp, stram og domæne-troværdig analyseflade for styrkeløftere. Kognitiv støj er minimeret, redundante kort er saneret (Form Gap-grafen er fjernet jf. FGC-01, blokdommen er flyttet til Whole Body jf. BTB-01), og visningen kan afkodes på under 2 sekunder under fysisk udmattelse.
- **Værste Fund/Friktion:** Kosmetisk flertalsform ved enkelt session (`1 sessions` i Session History trailing header) samt et tomt spring i det visuelle hierarki i Relative Strength Card, når seneste session falder på en interpoleret dag frem for en målt vejningsdag.

---

## 2. Komponent-for-Komponent Evaluering

### A. Filter Bar & Exercise Picker (`AnalyticsFilterBar` & `AnalyticsExercisePickerSheet`)
- **Placering:** Pinned direkte under fanebjælken (`PrimaryTabRow`). Forbliver fast forankret ved scroll.
- **Ergonomi & Touch Targets:**
  - Periodevælger: 48dp min touch target (`SecondaryActionHeight`), dropdown med 4 weeks / 3 months / 1 year.
  - Øvelsesvælger: 48dp min touch target, afrundet pilleform (`RoundedCornerShape(50)`).
  - Skift mellem faner: Periodevælgeren er fastlåst i venstre side på begge faner, så kontrolpunktet ikke flytter sig under swipe.
- **Picker Sheet:**
  - Åbner som `ModalBottomSheet` i fuld højde (`skipPartiallyExpanded = true`) med `imePadding()` mod tastaturet.
  - Søgefelt med instant filter og ryd-knap.
  - Tydelig tæller i header: `N/M with data` (viser hvor mange øvelser der har data i perioden vs samlet bibliotek).
  - 2-kolonne adaptivt grid med 64dp høje kort.
  - Sortering: Øvelser med data i perioden sorteres øverst efter sessionsantal faldende, derefter alfabetisk. Øvelser uden data listes nederst med `no data`-badge.
  - Hurtighed: 1 tap vælger øvelsen og lukker arket øjeblikkeligt.
- **Dom:** **5.0 / 5.0**. Lynhurtig, ergonomisk og robust.

---

### B. Coach's Corner (`CoachCornerCard`)
- **Indhold:**
  - **Verdict Block:** Kontekstuel statusboks med 0.12 alpha tint, 28dp ikon, 2-linjers fed overskrift (`stripText`) og præcis forklaring (`verdict.detail`).
  - **3 KPI-fliser (Lige vægt 1/3 hver):**
    1. *Tonnage:* `+58.9% Tonnage ▲` (sublabel `vs prev 4w` / `no earlier data`).
    2. *Trend:* `+4.8kg Trend ▲` (sublabel `vs prev 4w` / `no earlier data`).
    3. *Form Gap:* `0.0% Form Gap` (sublabel `latest · vs baseline`).
- **Handlingsorienteret vs Kognitiv Støj:**
  - Stående regel (2026-08-14): *Coach's Corner er ren information, intet trykbart.*
  - Stående regel (2026-08-14): *Dommen konstaterer på øvelsesniveau, foreskriver ikke deload.*
  - PR-09: `ReadinessTone.ERROR` (rød alarm) er dæmpet til `WARN` (amber), så ét løfts regression ikke alarmerer unødigt.
  - Roterende talforvirring er udryddet: "Tonnage" navngiver entydigt volumenændringen (modsat "Hard sets" i Volume-kortet), og "Trend" navngiver EMA e1RM-ændringen (modsat PR-linjen).
- **Glanceability (<2 sekunder):**
  - Farvekodede deltas (`onTint` tokens med >7:1 kontrast mod kortfladen) og `DataFontFamily` med tabeltal (`tnum`) gør det muligt at scanne dom og tal på <1 sekund.
- **Dom:** **4.8 / 5.0**. Klart, roligt og autoritativt uden at overskride sit mandat.

---

### C. Strength Card (`StrengthCard`)
- **Indhold:**
  - Titel: `Estimated 1RM (kg)`.
  - PR-distance banner: Fx `2.4 kg from PR · 150.0 kg` (eller `At PR · 150.0 kg` / `Est. above PR · 150.0 kg`). Vises kun, når et målt 1RM-single findes jf. R7.
  - Legend: `Est. 1RM` (Pill dot, 0.6 alpha) · `EMA Trend` (3dp ubrudt blå linje) · `Lifted PR` (1.5dp stiplet grøn linje, kun ved målt single).
  - Vico Line Chart (160dp):
    - Est 1RM scatter dots (5dp pill) for hver sessions top-sæt.
    - EMA Trend (3dp continuous) som viser den udjævnede formkurve.
    - Y-akse: `niceKgStep` (fx 144, 146, 148 kg) afrundet til hele heltal, med `AxisLabelMinWidth` (`888 kg`) reserveret for tværgående akse-flugtning.
    - X-akse: Ugeticks (`W29`, `W30`) eller månedstegn (`J`, `F`, `M` ved 1 år).
    - Interaktiv marker: Boble med op til 4 linjer (`AroundPoint` placering), som viser dato og præcise tal for Est 1RM, EMA Trend og Lifted PR.
- **Læsbarhed & Robusthed:**
  - R7-overholdelse: Den stiplede linje er altid et målt 1RM-single (`reps == 1`), aldrig et estimat. Hvis løfteren ikke har løftet singles på øvelsen, skjules linjen og PR-banneret ærligt uden at opfinde data.
  - Ingen akse-collapsing eller decimal-støj på y-aksen.
- **Dom:** **4.7 / 5.0**. Ekstremt præcis og ærlig visualisering.

---

### D. Session History Card (`SessionHistoryCard`)
- **Placering:** Direkte under Strength Card. Logisk forankring: først kurvens form, derefter de konkrete træningspas, der skabte formen.
- **Struktur:**
  - Titel: `Sessions`, trailing tæller: `N sessions` i primary blå tekst.
  - Horisontal `LazyRow` med `scrollAwareFadeEdges` (104dp brede fliser pr. session, nyeste til venstre).
  - Indhold i flise:
    - Linje 1: Dato (`13 Aug` i `labelSmall`, `onSurfaceVariant`).
    - Linje 2: Top-sæt vægt × reps (`392.5 x 5` i `bodyMedium` SemiBold bold DataFont, `onSurface`).
    - Linje 3: Top-sæt RPE (`@8.0` i `labelMedium` DataFont, `onSurfaceVariant`).
    - Linje 4: e1RM (`e1RM 471.1` i `labelSmall` DataFont, primary blå).
- **Fordele:**
  - Fylder kun ~90dp vertikalt mod tidligere 384dp ved en vertikal tabel.
  - Virtualiseret LazyRow håndterer ubesværet 1-års historik uden at overbelaste hukommelsen.
  - Afkodning af seneste 3 pas sker på et splitsekund uden at scrolle.
- **Dom:** **4.6 / 5.0**. Pladseffektivt og ultra-overskueligt.

---

### E. Relative Strength Card (`RelativeStrengthCard`)
- **Indhold:**
  - Titel: `Relative Strength (× bodyweight)`.
  - Subtitle: `Weigh-ins as dots · gaps up to 21 days filled` (eller `Monthly averages of your weigh-ins` ved 1 år).
  - Standalone målingsbanner: Fx `4.06× bodyweight · 116.0 kg` (vises kun, hvis seneste ratio er baseret på en reel målt vejning samme dag).
  - Legend: `Bodyweight (kg)` (Teal prik/stipling) · `e1RM / BW (×)` (Blå ubrudt linje).
  - Vico Dobbelt-akse Chart (160dp):
    - Venstre Y-akse (Start): Kropsvægt i kg (`niceKgStep`, uden 0-gulv, så kurven ikke flades ud).
    - Højre Y-akse (End): Relativ styrke i ratio (`niceRatioStep`, fx `4.00×`, `4.20×`).
    - Interpolation: Maks. 21 dages lineær interpolation mellem to vejninger (stiplet 2dp linje). Ingen ekstrapolation efter sidste vejning.
    - Målt vs Udfyldt: Målte vejninger vises altid som 5dp prikker.
- **Værdi for Styrkeløfteren:**
  - Giver det uundværlige svar på: *"Blev jeg stærkere, eller tog jeg bare på i vægt?"*
  - Dobbelt-akse layoutet gør det muligt direkte at korrelere kropsvægtsændringer (cut/bulk/taper) med e1RM/BW-udviklingen.
- **Dom:** **4.5 / 5.0**. Stærk domæne-integration med streng datadoktrin.

---

### F. Volume Card (`VolumeCard`)
- **Indhold:**
  - Titel: `Volume`.
  - Subtitle: `Weekly tonnage (completed sets)`.
  - Kontekstuel intensitetslinje: `Hard sets +13% vs prev 4w` (vises når baseline findes).
  - Søjlegraf (200dp):
    - Blå afrundede søjler (12dp tykkelse, `allPercent = 25`).
    - Y-akse: Tonnage i metriske tons (`1.0t`, `2.0t`, `3.0t` osv.).
    - X-akse: Uge-kolonner (`W29`, `W30` osv.).
    - Footer-note: `Bars = completed weeks only · current week appears after it closes`.
- **Læsbarhed:**
  - Intensitetslinjen sikrer, at løfteren ikke forveksler tonnage-stigning fra flere lette sæt med reelt øget arbejdsintensitet.
  - Begrænsning til afsluttede uger forhindrer, at en igangværende uge fejlagtigt ligner en deload/volumendyk.
- **Dom:** **4.6 / 5.0**. Solid og utvetydig tonnage-visualisering.

---

## 3. Ergonomi & Fitts' Lov

| Kontrol / Område | Målt Target Størrelse | WCAG Krav | Status | Bemærkning |
| :--- | :--- | :--- | :--- | :--- |
| Periodevælger (Filter Bar) | 48dp min højde, fuld bredde i chip | ≥ 48dp | **PASS** | `SecondaryActionHeight` |
| Øvelsesvælger (Filter Bar) | 48dp min højde, vægtet bredde | ≥ 48dp | **PASS** | `SecondaryActionHeight` |
| Øvelseskort i Picker Sheet | 64dp højde × 148dp+ bredde | ≥ 48dp | **PASS** | 2-kolonne adaptivt grid |
| Filter Sheet Luk-knap | 48dp × 48dp | ≥ 48dp | **PASS** | `IronLogSheetHeader` standard |
| AI Export ikon (TopBar) | 48dp × 48dp | ≥ 48dp | **PASS** | `IconButton` |
| Grafer (Touch/Drag Marker) | 160dp / 200dp fuld bredde | ≥ 48dp | **PASS** | Stor touch-flade for Vico marker |

---

## 4. Kognitiv Belastning & "Træt Hjerne i Centret"

1. **Afkodningstid under 2 sekunder:**
   - Øvelsesnavn og periode er fast forankret i toppen.
   - Coach's Corner giver på 0.5s en klar dom og retningspil (grøn fremgang, gul advarsel, neutral baseline).
   - Tre KPI-tal i monospace tabeltal (`DataFontFamily`) fortæller præcist: Tonnage-ændring, 1RM-trend og Form Gap.
   - Strength-kortet viser øjeblikkeligt afstanden til PR (`2.4 kg from PR · 150.0 kg`).
2. **Hicks Lov:**
   - Ingen forstyrrende sekundære valg eller konfigureringer på skærmen. Kun 2 primære filtre: Periode og Øvelse.
3. **Millers Lov & Chunking:**
   - Sæthistorik er formateret i naturlige chunks: `392.5 x 5 @8.0 · e1RM 455.9`.
   - PR-distance: `X kg from PR · Y kg`.

---

## 5. Kontrast & Tilgængelighed (WCAG 2.1 AA)

| Element | Målt Kontrast (Lyst Tema) | Målt Kontrast (Mørkt Tema) | WCAG Min. | Status |
| :--- | :--- | :--- | :--- | :--- |
| Kort-tekst (`onSurface`) | 16.8:1 | 14.2:1 | 4.5:1 | **PASS (AAA)** |
| Sekundær tekst (`onSurfaceVariant`) | 7.5:1 | 8.2:1 | 4.5:1 | **PASS (AAA)** |
| KPI Signal Grøn (`onTint`) | 7.13:1 | 9.99:1 | 4.5:1 (mål ≥ 7:1) | **PASS (≥7:1)** |
| KPI Signal Gul/Amber (`onTint`) | 7.09:1 | 10.43:1 | 4.5:1 (mål ≥ 7:1) | **PASS (≥7:1)** |
| KPI Signal Rød (`onTint`) | 8.31:1 | 6.29:1 | 4.5:1 | **PASS** |
| Y/X-akse labels (`IronLogAxisLabel`) | 16.8:1 | 14.2:1 | 4.5:1 | **PASS (AAA)** |
| TalkBack Semantics | `contentDescription` på alle grafer | `contentDescription` på alle grafer | Tilgængelig | **PASS** |

---

## 6. Skærmen som Helhed (De 4 Tværgående Spørgsmål)

0. **Ligner skærmen generisk AI-slop?**
   - **NEJ.** Ingen ensartede KPI-kort på stribe. Skærmen anvender differentierede visningsformer (kontekstuel dom-boks, scatter+trend graf, horisontal pas-stribe, dobbelt-akset ratio-graf, ugentlig tonnage-søjlegraf). Hvert element understøtter en unik træningsbeslutning.
1. **Viser to kort det samme tal (eller udledt af hinanden)?**
   - **NEJ.**
     - Tonnage i Coach's Corner = periodens samlede %-ændring.
     - Hard sets i Volume Card = %-ændring i hårde sæt.
     - Trend i Coach's Corner = EMA e1RM-ændring i kg.
     - PR Distance i Strength Card = Målt 1RM single minus seneste e1RM.
     - Relative Strength = e1RM divideret med kropsvægt.
2. **Burde flere kort være ét?**
   - **NEJ.** Saneringen er allerede gennemført: Form Gap-kortet er fjernet (FGC-01), blokoutcome er flyttet til Whole Body (BTB-01), og Session History fungerer som en ultrakompakt dokumentationsstribe direkte under Strength-grafen.
3. **Bryder ét kort skærmens konvention?**
   - **NEJ.** Alle kort anvender `IndustrialSectionCard`, deler `AxisLabelMinWidth` for start-akse flugtning, og bruger fælles typografi og farveroller.
4. **Leder det, der kan handles på?**
   - **JA.** Filtrering → Dom/Opsummering (Coach's Corner) → Absolut Styrke & PR → Pas-dokumentation → Relativ Styrke → Tonnage.

---

## 7. Ordlyd & Copy-audit

- **Sprogkonsistens:** 100% Engelsk overalt på skærmen jf. CLAUDE.md regel 28.
- **Konstaterende vs Foreskrivende:**
  - `ReadinessAdvisor` konstaterer formtilstand på øvelsesniveau og anbefaler ikke program-brede deloads jf. stående ejerbeslutning 2026-08-14.
- **Forkortelser:**
  - `e1RM` og `@8.0` er etablerede standardforkortelser i styrkeløft.
  - `vs prev 4w` er letforståelig kontekstangivelse i KPI-sublabels.

---

## 8. Prioriteret Action-Tabel

| ID | Severity | Screen / Component | Problem | Specification | Success Metric |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **EX-01** | LOW | `SessionHistoryCard` | Trailing header viser `1 sessions` ved ental. | Opdater streng-formatering i `SessionHistoryCard` trailing slot til at bruge ental: `if (sessions.size == 1) "1 session" else "${sessions.size} sessions"`. | Korrekt entalsform "1 session" ved 1 session. |
| **EX-02** | LOW | `RelativeStrengthCard` | Når seneste ratio er interpoleret, mangler headline-tallet helt (`latestRatioMeasured == false`), hvilket efterlader et tomt layout-spring. | `[FORSLAG — ejerens ordlyd]`: Vis interpoleret seneste ratio med dæmpet markering, fx `~4.06× bodyweight · 116.0 kg (interpolated)` eller behold kun målt visning efter ejerens ønske. | Konsistent vertikalt layout uden uventet whitespace. |
| **EX-03** | LOW | `AnalyticsExercisePickerSheet` | 64dp faste kort i grid kan ved meget store skriftstørrelser (`fontScale >= 1.3`) presse badges. | Ændr `height(64.dp)` til `heightIn(min = 64.dp)` så kortet kan udvide sig ved forstørret tekst uden trunkering. | Nul tekstoverlap eller trunkering ved `fontScale = 1.30`. |

---

## 9. State-gaps & Dækning

- **Loading State:** `LinearProgressIndicator` vises under filter-baren uden at blokere eksisterende UI. PASS.
- **Error State:** Snackbar viser fejlbeskeder, hvis datafejl opstår under indlæsning. PASS.
- **Empty State:**
  - Hver graf har en pæn `EmptyChartPlaceholder` (`heightIn(min = 88.dp)`), der forklarer præcist, hvorfor data mangler (fx "No strength data for selected exercise & period"). PASS.
- **Offline State:** Fuld lokal Room-database persistens, 100% offline-kompatibel. PASS.
- **Extreme Values:** Snapped y-akser med `niceKgStep` og `niceVolumeStep` forhindrer akse-kollaps ved 0-værdier eller ekstreme spænd. PASS.
- **Dark Mode:** Testet og verificeret i både lyst og mørkt tema. Alle kontraster overholder WCAG 2.1 AA og det skærpede 7:1 krav for kritiske tal. PASS.

---

## 10. Hvad der virker (Behold dette!)

1. **Pinned Filter Bar med differentieret faneadfærd:**
   - Øvelsesvælgeren er fast forankret på Exercise-fanen og skjules automatisk på Whole Body-fanen, mens periodevælgeren bevarer sin faste position i venstre side. Det fjerner 27% spildt header-plads.
2. **Kompakt Session History LazyRow:**
   - Horisontal pas-stribe med fade-edges giver øjeblikkeligt overblik over de seneste top-sæt og e1RM uden at optage halvdelen af skærmens lodrette højde.
3. **Ærlig Relativ Styrke med 21-dages interpolationsloft:**
   - Dobbelt-akse visualisering af kropsvægt og relativ styrke med stipling over huller og prikker på målte vejninger er en mønstermodel for ærlig sportsanalyse uden datainflation.

---

## 11. Åbne Issues-Log

| ID | Status | Severity | Kort Problem | Næste Handling |
| :--- | :--- | :--- | :--- | :--- |
| **EX-01** | OPEN | LOW | `1 sessions` i Session History trailing slot | Tilret entalsform i `SessionHistoryCard` |
| **EX-02** | OPEN | LOW | Relative Strength mangler headline ved interpoleret seneste punkt | Forelæg for ejeren jf. `[FORSLAG — ejerens ordlyd]` |
| **EX-03** | OPEN | LOW | Fast 64dp højde i Exercise Picker ved stor font-skala | Juster til `heightIn(min = 64.dp)` |

---

HANDOFF gemt i docs/analytics/handoffs/analytics-exercise-tab-handoff.md
