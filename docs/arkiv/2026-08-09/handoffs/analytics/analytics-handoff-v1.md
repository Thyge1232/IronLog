<!-- version: 1 -->

# HANDOFF — Analytics (begge faner)

- **Screen name:** Analytics
- **Slug:** `analytics`
- **Dato/tid:** 2026-08-12, 21:32–21:36 (enhedens ur)
- **Rolle:** UX-auditor. Diagnose og specifikation. Ingen kode.

## Device evidence

| Fil | Tilstand |
| --- | --- |
| `docs/analytics/screenshots/analytics-exercise-top-foer.png` | Exercise-fanen, top |
| `docs/analytics/screenshots/analytics-exercise-bund-foer.png` | Exercise-fanen, bund |
| `docs/analytics/screenshots/analytics-body-top-foer.png` | Whole Body-fanen, top |
| `docs/analytics/screenshots/analytics-body-bund-foer.png` | Whole Body-fanen, bund |
| `docs/analytics/dumps/dump-exercise-top.xml` | UI-træ, Exercise top |
| `docs/analytics/dumps/dump-exercise-bund.xml` | UI-træ, Exercise bund |
| `docs/analytics/dumps/dump-body-top.xml` | UI-træ, Whole Body top |
| `docs/analytics/dumps/dump-body-bund.xml` | UI-træ, Whole Body bund |

## 0. Input-status

- **Enheds-konfidens:** høj. Screenshot og UI-dump er taget parvis inden for samme sekund pr. tilstand, og skærmen blev efter sidste capture ført tilbage til udgangspunktet og verificeret pixel-identisk bortset fra uret.
- **ADB-status:** OK — én enhed (`mba6skkfrwgi4tqw`), `com.example.ironlog/MainActivity` i forgrunden.
- **Skærm:** 1080×2400 px, density 440 → **2,75 px/dp**. Alle dp-tal herunder er px/2,75.
- **Tema:** lyst. Font scale 1,0.
- **Kontekst i appen:** periode "4 weeks", valgt øvelse "Crunches".
- **Offline-test:** ikke udført. Ejeren skulle bruge telefonen igen, og netværksskift på en enhed med den rigtige træningshistorik er ikke noget en audit tager af sig selv.
- **Usikkerheder:**
  - **Sessions-kortets indhold (Exercise-fanen) blev aldrig fanget.** Tre swipes gik fra top til bund uden mellemstop, og en LazyColumn komponerer kun det synlige — kortet findes derfor hverken på et billede eller i et dump. Alt om dét kort er udeladt frem for gættet.
  - **Balance-kortets øverste rækker mangler af samme grund.** Kun Triceps, Shoulders og Biceps er set.
  - Mørkt tema, font scale 1,3, tomme/loading/offline-tilstande: ikke fanget. Se State-gaps.

## 1. Executive summary

**Score 4/5.** Det er en gennemarbejdet skærm. Kortene har hver ét job, teksterne er korte, tallene er låst til `Locale.US`, og kommentarerne i koden viser at de fleste oplagte fælder allerede er faldet i og lukket. Det der er tilbage, er ikke rod — det er tre ting der først bliver synlige når man måler eller når data rammer en bestemt tilstand.

**Værste blocker: A1.** Form Gap-tallet skifter til gult netop når det har noget at sige, og gult er på den hvide kortflade det svageste tegn på skærmen — **2,15:1 målt** mod et gulv på 3:1. Advarslen om at man er svagere end sit udgangspunkt er altså sværest at læse i den ene tilstand hvor den betyder noget, og kun i lyst tema.

Derefter A2: to volumen-tal på samme fane, med samme periodetekst, der siger +80 % og +13 %.

## 2. Measured findings

### Kontrast (alle mod tokens i `Theme.kt`, komposit i UI'ets egen stakorden, `dynamicColor = false`)

| Element | Farve | Baggrund | Målt | Krav | Status |
| --- | --- | --- | --- | --- | --- |
| Form Gap-tal, tilstand >7 % | `SignalAmber #F59E0B` | kortflade `#FFFFFF` | **2,15:1** | 3:1 (18sp bold) | FAIL |
| Form Gap-tal, tilstand 3–7 % | `#F59E0B` @0,7 → `#F8BB54` | `#FFFFFF` | **1,72:1** | 3:1 | FAIL |
| Samme to i mørkt tema | over `#1A1A1A` | | 10,13:1 / 4,57:1 | 3:1 | PASS |
| KPI-tal, grøn | `SignalGreen #16A34A` | `#FFFFFF` | **3,30:1** | 3:1 WCAG / 7:1 genskin | PASS / FAIL |
| Verdict-boksens flade | `#F59E0B` @0,12 → `#FEF3E2` | `#FFFFFF` | 1,10:1 | 3:1 (ikke-tekst) | Se A6-note |
| Verdict-overskrift | `SignalAmberOnTint #92400E` | `#FEF3E2` | 6,30:1 | 4,5:1 | PASS |
| Verdict-brødtekst | `onSurface #111827` | `#FEF3E2` | 15,76:1 | 4,5:1 | PASS |
| Sub-labels | `onSurfaceVariant #374151` | `#FFFFFF` | 10,31:1 | 4,5:1 | PASS |
| **Kandidat-toner til A1/A5** | `#92400E` / `#166534` | `#FFFFFF` | **7,09:1 / 7,13:1** | 7:1 | PASS |

Pixel-probe på `analytics-exercise-top-foer.png` bekræfter at det er de læste tokens der nåede skærmen: (160,975) = `#16A34A`, (960,700) = `#FEF3E1`, (600,900) = `#FFFFFF`. Koden og billedet er enige.

### Touch targets og geometri (fra dumps, px → dp ved 2,75)

| Element | Bounds | dp | Vurdering |
| --- | --- | --- | --- |
| Back | `[11,94][143,226]` | 48×48 | OK |
| AI data export | `[937,94][1069,226]` | 48×48 | OK |
| Fane "Whole Body" | `[540,229][1080,361]` | 196×48 | OK |
| Periode "4 weeks" | `[22,361][279,493]` | 93×48 | OK |
| Øvelse "Crunches" | `[290,361][1036,493]` | 271×48 | OK |
| Bundnavigation, pr. punkt | `[221,2050][420,2270]` | 72×80 | OK |
| Mellemrum periode↔øvelse | 11 px | **4,0 dp** | Under 8 dp-anbefalingen |

Ingen touch target på skærmen er under 48 dp. Ergonomien er ikke problemet her.

### Pladsfordeling

- Chrome over indholdet: 496 px = **180,4 dp** (topbar + faner + filterbjælke).
- Bundnavigation: 220 px = **80 dp**.
- Indholdsviewport: 1554 px = **565,1 dp** af skærmens 872,7 dp = **64,8 %**.
- Ved første visning ses Coach's Corner helt, 1RM-grafen helt og Sessions-overskriften: **2 af 5 kort**.
- Filterbjælken på Whole Body: 132 px høj, indhold kun i `[22,361][279,493]` → **74 % af rækkens bredde er tom**.

### Semantik

- Fanevalget eksponeres korrekt: `selected=true` på `[0,229][540,361]`. Samme for bundnavigationens ANALYTICS. **Ingen fejl her** — det blev kontrolleret, ikke antaget.
- **Nul clickable noder i hele indholdsområdet på begge faner.** Kontrolleret i alle fire dumps. De eneste klikbare elementer er back, AI-eksport, fanen, perioden, øvelsen og bundnavigationen.

## 3. Prioriteret action-tabel

| ID | Severity | Screen/Component | Problem | Specification | Success metric |
| --- | --- | --- | --- | --- | --- |
| A1 | Høj | Coach's Corner · Form Gap-tile | Tallet bruger WARNING-rollens `base`-tone direkte på kortfladen. Målt 2,15:1 (>7 %) og 1,72:1 (3–7 %) i lyst tema. `SignalPalette`'s egen dokumentation siger at `base` er til kanter, ikon og fuldstyrkemærker — ikke til tekst. | Tal på ren kortflade skal bruge rollens on-tint-tone, ikke `base`. Gælder begge Form Gap-niveauer. Den nedtonede 0,7-variant til "notable" skal udgå: et signal der er svagere at læse fordi det er mindre alvorligt, er stadig et tal man skal kunne læse. Skel niveauerne på tekst eller vægt i stedet. | ≥ 7:1 i lyst tema for begge niveauer (kandidaten måler 7,09:1), ≥ 4,5:1 i mørkt. Verificeres med et screenshot pr. niveau. |
| A2 | Høj | Coach's Corner "Vol" ↔ Volume-kortet | "+80.0 % · Vol ▲ · vs prev 4w" er ugentlig **tonnage**; "Hard sets +13 % vs prev 4w" tre kort nede er **sæt**. Samme periodetekst, ingen enhed på tilen. To tal der ser ud som ét tal der modsiger sig selv. | Tilen skal bære sin enhed, sådan som Volume-kortet gør ("Weekly tonnage"). Enten i labelen eller i sub-labelen. Ordlyden er ejerens valg — pointen er at de to tal ikke må kunne læses som samme størrelse. | En læser kan ud fra tilen alene sige hvilken af de to størrelser den viser, uden at scrolle. |
| A3 | Høj | Begge faner, alt indhold | Nul clickable noder i indholdet. Otte PR-rækker, ti muskelrækker og en sessionsliste, og ingen af dem fører nogen steder hen. "Hip Abduction 82.5 × 11" er et endestation-tal. | Mindst PR-rækkerne og sessionslisten skal føre videre — PR til den øvelses egen Exercise-fane med øvelsen valgt, session til dagen i loggen. Perioden bæres med. | Hver PR-række og hver sessionsrække har en klikbar node ≥ 48 dp høj i dumpet, og et tryk lander det rigtige sted. |
| A4 | Høj | Balance · MuscleHeatmapRow | `stateDescription` er dansk i en engelsk app: "2 af 9 sæt, 3 færre end sidste uge". TalkBack læser dansk op midt i en engelsk skærm. Fire strenge, `AnalyticsScreen.kt` 2610–2615. | Oversæt til engelsk som resten af skærmen. Samme klasse som CLAUDE.md regel 28: sproget skal være appens, ikke det der lå nærmest da linjen blev skrevet. | Ingen danske strenge tilbage i skærmens semantik. Verificeres ved læsning, ikke ved TalkBack-optagelse. |
| A5 | Middel | Coach's Corner · KPI-tal | Grøn måler 3,30:1 på hvid. WCAG's 3:1 for stor tekst er bestået, men skærmens egen målgruppe læser tallet med sved i øjnene under haltag, og auditspecen sætter 7:1 for kritiske tal. | Samme greb som A1: on-tint-tonen på ren flade. Målt 7,13:1. | ≥ 7:1 i lyst tema. Samme tile må ikke tabe læsbarhed i mørkt. |
| A6 | Middel | Hele skærmen · pladsfordeling | 180,4 dp chrome over indholdet plus 80 dp under. Ved første visning er 2 af 5 kort synlige, og det første kort alene fylder ~233 dp. | Ingen ny beskæring af chrome — den er allerede skåret én gang og landede rigtigt. Spørgsmålet er om Coach's Corner skal være så høj: verdict-boksen og KPI-rækken er to komplette udsagn i samme kort. Ejerens valg om det er ét kort eller to. | Mindst tre kort-overskrifter synlige uden scroll ved font scale 1,0, uden at chrome vokser. |
| A7 | Middel | AnalyticsFilterBar, Whole Body | Rækken beholder fuld 48 dp højde med kun periodechippen. 74 % af bredden er tom. Perioden skal blive på venstre side — det er afgjort og rigtigt — men den tomme halvdel er ubetalt plads på en skærm hvor A6 mangler plads. | Enten skal højre halvdel bære noget der gælder hele kroppen på den fane, eller rækken skal være lavere når den kun holder ét element. | Whole Body-fanens første kort begynder mindst 24 dp højere end i dag. |
| A8 | Lav | RPE Adherence · midtertile | "+0.0" med fortegn. Coach's Corner løser allerede præcis dette med "—" når der ikke er noget at sammenligne med; her står et fortegn foran et nul. | Samme behandling som Coach's Corner: et nul-delta og et fravær er to forskellige fakta og skal se forskellige ud. | "+0.0" optræder ikke når afvigelsen er nul. |
| A9 | Lav | RPE Adherence · højre tile | "+4" på linje 1, "vs prev 4w" på linje 2, "pp" alene på linje 3. Enheden er skilt fra tallet af en hel linje. Bounds: `[820,649][878,714]` og `[829,754][869,794]`. | "pp" hører til tallet. Sammenskriv dem, eller drop enheden hvis den ikke bærer noget. | Tal og enhed står på samme linje i dumpet. |
| A10 | Lav | Form Gap-kortet | Kortet bruger ~600 px lodret på en linje der ligger konstant på 0 % gennem hele perioden, med to grænselinjer og en legende. Tilstanden er korrekt og forklaret i undertitlen — den fylder bare som om der var noget at se. | Lad kortet trække sig sammen når serien er flad på nul gennem hele vinduet: undertitlen siger allerede alt grafen viser. Grafen kan folde ud på tryk. | Ved en flad nul-serie fylder kortet under en tredjedel af sin nuværende højde. |

## 4. Detailed specifications

### A1 — den vigtigste

Tre tilstande, én tile:

| `fatiguePercent` | Nuværende farve | Målt lys | Målt mørk |
| --- | --- | --- | --- |
| upålidelig | `onSurfaceVariant` | 10,31:1 | 6,86:1 |
| ≤ 3 % | `SignalGreen` | 3,30:1 | 5,28:1 |
| 3–7 % | `SignalAmber` @0,7 | **1,72:1** | 4,57:1 |
| > 7 % | `SignalAmber` | **2,15:1** | 10,13:1 |

Bemærk formen på fejlen: den er værst i den alvorligste tilstand, og den findes kun i lyst tema. En dark-mode-gennemgang ville have erklæret hele tilen i orden. CLAUDE.md's egen note om at kontrast skal verificeres i begge temaer er skrevet efter præcis dette mønster.

Tilstanden er **ikke fanget på screenshot** — Crunches står på 0,0 % og tilen er grøn. Målingen er derfor mod tokens plus en pixel-probe der beviser at tokens er det der rammer skærmen. Builder må gerne afvise ID'et med en modmåling; se `docs/analytics/review-evidence.md` for hvad der skal fanges.

### A2 — de to volumener

- `AnalyticsRepository.kt:499` — `volumeChangePercent` = ugentlig tonnage, nu mod forrige vindue.
- `AnalyticsScreen.kt:1412` — `intensityChangePercent` = hårde sæt, samme to vinduer.

Begge er rigtige. Begge er mærket "vs prev 4w". Kun det ene bærer sin enhed, og det er det der står længst nede. Verdict-teksten øverst gentager tonnage-tallet ("on high volume (+80%)"), så en læser der scroller ned til "+13 %" har allerede fået +80 % at vide to gange.

Det er ikke en beregningsfejl og skal ikke rettes som en. Det er et mærkat der mangler.

### A3 — hvad drill-down er værd her

Recent PRs viser samme løft flere gange: Hip Abduction 11. aug (82,5×11) og 3. aug (80×10); Seated Calf Raise 11. aug (152,5×8) og 3. aug (150×8). Fire af otte rækker er rekorder der siden er slået. Det er defensibelt som "hændelser i perioden" — men uden drill-down kan man ikke engang trykke sig frem til hvad der så gælder nu. De to problemer forstærker hinanden, og A3 er det billigste sted at bryde dem.

## 5. Acceptance criteria

| ID | Kriterie | Verificeres med |
| --- | --- | --- |
| AC-A1a | Form Gap-tal ved > 7 % måler ≥ 7:1 mod kortfladen i lyst tema | `analytics-formgap-high-lys-efter-<fase>.png` + kontrastmåling |
| AC-A1b | Samme ved 3–7 % | `analytics-formgap-notable-lys-efter-<fase>.png` |
| AC-A1c | Begge niveauer ≥ 4,5:1 i mørkt tema | `analytics-formgap-high-moerk-efter-<fase>.png` |
| AC-A2 | Volume-tilen bærer sin enhed; læses uden at scrolle | `analytics-exercise-top-efter-<fase>.png` |
| AC-A3a | Hver PR-række har klikbar node ≥ 48 dp | UI-dump, Whole Body bund |
| AC-A3b | Tryk på en PR-række lander på den øvelse | `analytics-pr-drilldown-efter-<fase>.png` |
| AC-A4 | Ingen danske strenge i skærmens semantik | Kildelæsning |
| AC-A5 | Grønt KPI-tal ≥ 7:1 i lyst tema | `analytics-exercise-top-efter-<fase>.png` |
| AC-A6 | Tre kort-overskrifter synlige uden scroll, chrome ikke vokset | `analytics-exercise-top-efter-<fase>.png` + dp-måling |
| AC-A7 | Whole Body-fanens første kort begynder ≥ 24 dp højere | `analytics-body-top-efter-<fase>.png` |

Kriterier med flere temaer eller niveauer kræver **ét screenshot pr. tilstand**. Ét billede har før skjult netop det symptom kriteriet var skrevet for at fange.

## 6. State-gaps

| Tilstand | Fanget | Note |
| --- | --- | --- |
| Loading | Nej | `LinearProgressIndicator` under filterbjælken; skubber den indholdet? |
| Error | Nej | Snackbar; ikke set |
| Empty | Nej | `EmptyChartPlaceholder` og "No new records in this period" findes i koden |
| Offline | Nej | Ikke testet, bevidst |
| Ekstremværdier | Delvist | Form Gap på 0 er set; høje niveauer ikke |
| Mørkt tema | Nej | A1 og A5 er beregnet for begge, ikke fotograferet |
| Font scale 1,3 | Nej | Kortenes egne kommentarer viser at 1,3 tidligere brød KPI-rækken; ikke efterprøvet nu |
| TalkBack | Nej | A4 fundet ved læsning |
| First-run | Nej | Ingen øvelser, ingen sessioner |
| Sessions-kortet | **Nej** | Aldrig fanget — se Input-status |
| Balance-kortets øverste rækker | **Nej** | Kun Triceps, Shoulders, Biceps set |

## 7. Verification plan

1. Builder planlægger mod dette dokument. Ingen kode før ejeren har godkendt planen.
2. Efter implementering hentes de screenshots `docs/analytics/review-evidence.md` kræver — ikke færre.
3. QA kører på diff plus før/efter, og bygger reelt (`testDebugUnitTest` og `assembleDebug`).
4. Reviewer måler om igen. Kontrast-ID'er er ikke lukket på et skærmbillede alene; tallet skal måles.

## 8. Åbne issues

| ID | Status | Severity | Kort problem | Næste handling |
| --- | --- | --- | --- | --- |
| A1 | ÅBEN | Høj | Form Gap-tal 2,15:1 / 1,72:1 i lyst tema | Builder: on-tint-tone begge niveauer |
| A2 | ÅBEN | Høj | +80 % tonnage vs +13 % sæt, begge "vs prev 4w" | Builder: enhed på tilen |
| A3 | ÅBEN | Høj | Nul drill-down i hele indholdet | Ejeren: er PR og session de to der skal åbnes? |
| A4 | ÅBEN | Høj | Dansk TalkBack-tekst i engelsk app | Builder: oversæt fire strenge |
| A5 | ÅBEN | Middel | Grøn KPI 3,30:1 mod 7:1-målet | Builder: sammen med A1 |
| A6 | ÅBEN | Middel | 2 af 5 kort synlige ved første visning | Ejeren: ét kort eller to i Coach's Corner? |
| A7 | ÅBEN | Middel | Tom filterbjælke-halvdel på Whole Body | Ejeren: fyld eller formindsk? |
| A8 | ÅBEN | Lav | "+0.0" hvor "—" allerede er mønsteret | Builder |
| A9 | ÅBEN | Lav | "pp" adskilt fra sit tal af en linje | Builder |
| A10 | ÅBEN | Lav | Fladt Form Gap-kort fylder ~600 px | Ejeren: må kortet folde sammen? |
| A11 | ÅBEN | Lav | Recent PRs viser overhalede rekorder (4 af 8 rækker) | Ejeren: hændelser eller gældende rekorder? |
| A12 | ÅBEN | Lav | "4 weeks" udløser readout'et "W29–W33" — fem ugenumre | Ejeren: er det den rigtige aflæsning? |
| A13 | ÅBEN | Lav | KPI-rækken ragged: "latest · vs baseline" bryder til to linjer (84 px mod 40 px) | Builder: sammen med A2 |
| A14 | SPØRGSMÅL | Lav | 4,0 dp mellem periode- og øvelsesvælger, under 8 dp | Builder må afvise med egen måling |

Ingen af disse er observeret at ødelægge data. A1 og A4 er de to der rammer nogen der ikke kan læse sig uden om dem.
