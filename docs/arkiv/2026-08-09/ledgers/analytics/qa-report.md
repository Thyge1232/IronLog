# QA-rapport — Analytics

Appendes pr. runde. Overskriv ikke.

---

## [2026-08-12] Runde 1/3 — QA ALL mod `3a551ff`

**Samlet: PARTIAL.** Alle handoffens ID'er holder. Fire fund, hvoraf ét er en reel
kontrastfejl som ingen af de to foregående roller så — fordi handoffen ikke bad om den.

**Build:** `cleanTestDebugUnitTest testDebugUnitTest assembleDebug` → SUCCESS, 660 tests,
0 failures, 0 errors. Tvunget kørsel, tællet i `app/build/test-results/`, ikke i konsollen.

*Forbehold:* arbejdstræet indeholder samtidig fem af den anden agents ændrede kildefiler
(`IronLogButtons`, `IronLogRows`, `ExerciseLibraryScreen`, `ProgramBuilderScreen`,
`TrainingProgramListScreen`). Et PASS er stadig konklusivt for den committede analytics-kode —
den indgår i det der blev kompileret. Kun et FAILURE ville have været flertydigt.

### Evidensport

| Krævet fil | Status |
| --- | --- |
| `analytics-exercise-top-efter-<fase>.png` | FINDES (fase1) |
| `analytics-exercise-top-moerk-efter-<fase>.png` | FINDES (fase1) |
| `analytics-body-bund-efter-<fase>.png` | FINDES (fase1) |
| `analytics-pr-drilldown-efter-<fase>.png` | FINDES (fase1, fase2) |
| `analytics-exercise-sessions-efter-<fase>.png` | FINDES (fase1, fase2, fase3) |
| `analytics-formgap-high-lys-efter-<fase>.png` | MANGLER — tilstanden findes ikke i ejerens data |
| `analytics-formgap-notable-lys-efter-<fase>.png` | MANGLER — samme |
| `analytics-formgap-high-moerk-efter-<fase>.png` | MANGLER — samme |
| `analytics-body-top-efter-<fase>.png` | **MANGLER — kan hentes** |
| `analytics-body-balance-top-efter-<fase>.png` | **MANGLER — kan hentes** |

De tre Form Gap-filer er dokumenteret uopnåelige i `review-evidence.md`, og vej 3 (måling mod
tokens plus pixel-probe) er taget. De to sidste er ikke dokumenteret som uopnåelige; de er bare
aldrig hentet. Se Q4.

### Dom pr. ID

| ID | Status | Evidens |
| --- | --- | --- |
| A1 | `PASS [UMÅLT PÅ SKÆRM]` | Begge warning-niveauer bruger `signalPalette(WARNING).onTint`. Målt 7,09:1 lys / 10,43:1 mørk. SUCCESS-grenen probet: `#166534` i `analytics-formgap-hacksquat-lys-efter-fase1.png`. Amber-tokenet `#92400E` probet på samme skærm i `analytics-kpi-negativ-lys-efter-fase1.png` |
| A2 | `PASS` | "Tonnage ▲/▼/Δ" i `AnalyticsScreen.kt`; dump `[143,1007][319,1047]` = 64 dp i en ~104 dp tile, én linje, ingen ellipsis |
| A3 | `PASS` | `onSelectPr` + `.clickable` på rækken; dump: 904×132 px = **328×48 dp** pr. PR-række. `scrollToItem(0)` verificeret i `analytics-pr-drilldown-efter-fase2.png` — landing på Coach's Corner efter fire swipes ned |
| A4 | `PASS` | Ingen danske strenge i skærmens semantik. Eneste træffer er en kommentar der citerer den gamle streng |
| A5 | `PASS` (i sit scope) | `#166534` 7,13:1 lys, `#4ADE80` 9,99:1 mørk, `#991B1B` 8,31:1 for DANGER — alle probet på enheden. **Men se Q1** |
| A6, A7 | `SKIPPED` | Lukket af ejeren uden ændring. Ingen kode rørt — bekræftet i diff'en |
| A8 | `PASS` (kildelæsning) | `formatSignedRpe` signerer efter afrunding. Tilstanden kom ikke frem på enheden |
| A9 | `PASS` (kildelæsning) | Enheden ligger i værdien, sub-label `null`. Samme forbehold |
| A10 | `PASS` | `formGapAllZero` sættes fra `plotData.ys` — samme serie grafen plotter, så de to kan ikke blive uenige. `analytics-formgap-flad-efter-fase1.png`: titel + én sætning + "Show chart" (86×48 dp) |
| A11 | `PASS` | `distinctBy { it.exerciseId }` FØR `take` i `PrCalculator.recent`. Tre tests pinner reglen. `analytics-body-bund-efter-fase1.png`: Hip Abduction og Seated Calf Raise står én gang hver |
| A12 | `PASS` | Undertitel er "Jul 13–Aug 12". `IsoFields` bruges stadig, men kun til akselabels |
| A13 | `SKIPPED` | Begrundelsen holder: `latest · vs baseline` bærer et faktum de to andre tiles ikke har. Rækken er fortsat ujævn, som deklareret |
| A14 | `SKIPPED` | Afvist med måling, og målingen holder: `Spacer(4.dp)` mellem to kontroller der hver bærer 10 dp indvendig padding = 24 dp mellem nærmeste indhold |
| A15 | `PASS` | To separate `LazyListState`; `scrollToItem(0)` kun ved drill-down |
| A16, A17 | `SUPERSEDED` af A18 | Koden er væk. **Men loggen siger det ikke — se Q2** |
| A18 | `PASS` (delvist fotograferet) | `LazyRow` + `SessionTileWidth`; kappet fjernet, `SESSION_LIST_LIMIT` og `SessionRowHeight` er væk uden efterladenskaber |
| A19 | `PASS` | Tællingen vises kun når listen ikke selv kan vise den |

### Fund

**Q1 — Major. `"At PR · x kg"` i Strength-kortet bruger den farve A1 og A5 lige har fjernet.**

`AnalyticsScreen.kt:765` sætter `color = signalPalette(SignalRole.SUCCESS).base` på en tekst
der ligger på den rene kortflade. Stilen er `labelMedium` = **12sp**, SemiBold.

12sp SemiBold er ikke stor tekst efter WCAG — grænsen er 18sp, eller 14sp fed. Kravet er derfor
**4,5:1**, ikke 3:1. Målt:

| | Lys `#FFFFFF` | Mørk `#1A1A1A` |
| --- | --- | --- |
| `SignalGreen #16A34A` (nu) | **3,30:1** | 5,28:1 |
| on-tint (`#166534` / `#4ADE80`) | 7,13:1 | 9,99:1 |

Det er nøjagtig samme fejl som A1 og A5, i samme fil, med samme form — kun lyst tema fejler — og
ved en **strengere** grænse end de tiles der blev rettet, fordi teksten er mindre.

Builderen er ikke ude af spec: handoffens A5 skrev "Coach's Corner · KPI-tal", og de blev rettet.
Hullet er handoffens, altså reviewerens. A5 blev formuleret som et sted frem for som et mønster,
og mønstret findes fem steder i filen.

To andre `.base`-brug i samme kort er kontrolleret og er i orden: `:782` og `:830` farver et
legende-mærke og en graflinje, hvilket er præcis hvad `base` er til ifølge palettens egen
dokumentation. `LegendItem` farver ikke sin tekst og arver `onSurface`.

Tilstanden er kun synlig når løfteren ER på sin PR. Den er ikke fotograferet; målingen er mod
tokens, med samme begrundelse som A1.

**Q2 — Minor, logærlighed. A16 og A17 står stadig som `IMPLEMENTED` + `VERIFIED`.**

Fase 4 fjernede begge: kolonneoverskrifterne findes ikke, og rækkehøjden findes ikke. Fase-4-posten
skriver "erstatter A16 og A17" øverst, men de to poster selv er urørte. Læser man dem alene —
hvilket er hvad man gør når man slår ét ID op — får man at vide at et layout eksisterer som ikke
gør. Statussen skal være `SUPERSEDED BY #A18`.

**Q3 — Minor. Testtallet og `docs/baseline.md` blev opdateret i hver sin commit.**

658 → 660 skete i `3a551ff`; `docs/baseline.md` blev opdateret i `6769c6e`. Reglen er samme
commit. I praksis kunne det ikke lade sig gøre — filen var slettet i `6989c40` og fandtes ikke
på det tidspunkt — men effekten er at `3a551ff` shippede et uregistreret tal.

**Q4 — Minor. To krævede efter-billeder er aldrig hentet, og de kan hentes.**

`analytics-body-top-efter-<fase>.png` og `analytics-body-balance-top-efter-<fase>.png`.
Balance-kortets øverste rækker har aldrig været fanget i nogen runde, hverken før eller efter —
det stod som et hul i handoffens Input-status og står der endnu.

### Regressioner og scope creep

Ingen. Diff'en i `3a551ff` rører `AnalyticsScreen.kt`, `AnalyticsViewModel.kt`, `PrCalculator.kt`,
`PrCalculatorTest.kt` og `docs/analytics/`. Intet uden for skærmens scope.

- Monospace-datasproget intakt; ingen nye hex uden for paletten.
- Ingen ny netværksafhængighed; intet rører logningsvejen.
- Locale: hvert nyt formateret tal går gennem `formatOneDecimal` (Locale.US) eller
  `String.format(Locale.US, …)`.
- Dispatchers: ingen nye hårdkodede.
- Død kode: `SESSION_LIST_LIMIT` og `SessionRowHeight` blev begge fjernet med det layout de tilhørte.
- Farve som eneste kanal: heatmappen har målstreg og fed x/y-tekst ved siden af rampen.

### Commit-hygiejne

`3a551ff` indeholder 37 filer, alle analytics-kode eller `docs/analytics/`. Ingen fremmede filer,
selv om den anden agent havde arbejde i gang i træet. Beskeden undskylder ikke for arbejdet: den
navngiver de to ting der ikke er verificeret, hvilket er den rigtige form.

### Nummereret forskelsliste — til builder og reviewer

1. **FIX [Q1]** — `AnalyticsScreen.kt:765`: tekstfarven skal være on-tint-tonen som i A1 og A5.
   Mål: ≥ 4,5:1 i lyst tema for 12sp SemiBold; kandidaten giver 7,13:1.
2. **REVIEWER [Q1]** — A5 skal omformuleres fra et sted til et mønster: rollens `base` er ikke en
   tekstfarve på kortfladen, uanset hvilket kort teksten står i.
3. **FIX [Q2]** — A16 og A17's poster får status `SUPERSEDED BY #A18`.
4. **REVIEWER [Q4]** — hent `analytics-body-top-efter-<fase>.png` og
   `analytics-body-balance-top-efter-<fase>.png`.
5. **Åbent, ikke tildelt** — striben er kun set med otte fliser og kun i lyst tema. Adfærden ved
   ~99 fliser og i mørkt tema er læst, ikke set. Dertil står kant-fadets sammenfald med tredje
   flises cifre i builderens log som en kendt, uafklaret risiko.

**Runde 1/3 — 5 forskelle tilbage.**

| ID | QA-status | Severity | Problem | Næste handling |
| --- | --- | --- | --- | --- |
| Q1 | FAIL | Major | `"At PR"` 3,30:1 mod et 4,5:1-krav, kun lyst tema | Builder: on-tint. Reviewer: udvid A5 |
| Q2 | FAIL | Minor | A16/A17 står som implementeret; koden er væk | Builder: `SUPERSEDED BY #A18` |
| Q3 | FAIL | Minor | Testtal og baseline i hver sin commit | Noteret; filen fandtes ikke dengang |
| Q4 | CANNOT VERIFY | Minor | To efter-billeder aldrig hentet | Reviewer henter |
| Q5 | RISK | Minor | Striben kun set ved 8 fliser, kun lyst tema | Reviewer, næste capture-runde |
| A1–A19 | Se tabel | — | Alle handoff-ID'er holder | Ingen |

---

## Genkontrol af de fem forskelle — 2026-08-19

Tabellen ovenfor er fra runde 1/3 og er ikke rettet bagud, jf. filens konvention. Her er
tilstanden i koden i dag, målt frem for læst.

| ID | Dom 1/3 | I dag | Evidens |
| --- | --- | --- | --- |
| Q1 | FAIL Major | **LUKKET** | `AnalyticsScreen.kt` bruger `signalPalette(SignalRole.SUCCESS).onTint`, ikke `.base`. Målt med `ui-measure` mod tokens: `#166534` på `#FFFFFF` = **7,13:1**, `#4ADE80` på `#1A1A1A` = **9,99:1**, mod kravet 4,5:1 |
| Q2 | FAIL Minor | **LUKKET** | `implementation_log.md:267` og `:277` bærer begge `SUPERSEDED BY #A18` (var `IMPLEMENTED` + `VERIFIED`), og `:188` noterer hvad der forsvandt |
| Q3 | FAIL Minor | **LUKKET som noteret** | Historisk: `docs/baseline.md` fandtes ikke da forskellen opstod. Intet at rette |
| Q4 | CANNOT VERIFY | `[LUKKET 2026-08-24 — ejerens beslutning: efter-billederne udgår; enhedsoptagelse er afsluttet]` | To efter-billeder er aldrig hentet. Krævede enheden |
| Q5 | RISK | `[LUKKET 2026-08-24 — ejerens beslutning: efter-billederne udgår; enhedsoptagelse er afsluttet]` | Striben er kun set ved 8 fliser i lyst tema. Krævede enheden |

**Alt der kunne lukkes uden telefonen, var allerede lukket.** De to der stod tilbage var begge
capture-afhængige — og capture-vejen er lukket af ejeren 2026-08-24 (enhedsoptagelse afsluttet),
så begge er domt som de står.

### Mønsteret er vigtigere end de to fund

Det er tredje gang på én dag at et dokument påstod noget åbent som koden for længst havde
lukket: `PR-10` stod som rundens sidste fund og var rettet i `a1d1423`; `PR-04`s placering stod
som `[AUTO-BESLUTTET]` og var omgjort 2026-08-17; og nu Q1 og Q2.

Fælles form: **statuslinjen blev skrevet af den runde der fandt problemet, og aldrig af den der
løste det.** Rettelsen lander i koden, commit-beskeden beskriver den, og opgørelsen står tilbage
med sin gamle dom. Den næste agent læser opgørelsen — den er billigere at læse end koden — og
arbejder videre på et problem der ikke findes.

Modgiften er ikke at rette dokumenterne oftere, men at **efterprøve en påstået åben post i koden
før den rapporteres videre**. Det koster ét `grep` pr. ID og fangede tre i dag.

---

## [2026-08-20] Analytics OverallCard Nøgleløft & PR-oversigt — QA ALL

**Samlet: PASS.** Alle acceptkriterier er opfyldt.

**Build:**
- `cleanTestDebugUnitTest testDebugUnitTest --tests "com.example.mymenuapp.domain.ActualRepPrCalculatorTest" --tests "com.example.mymenuapp.data.repository.UserPreferencesRepositoryTest"` -> SUCCESS, 25 tests (8 i `ActualRepPrCalculatorTest`, 17 i `UserPreferencesRepositoryTest`), 0 failures, 0 errors.
- `assembleDebug` -> SUCCESS.

### Acceptkriterier og dom pr. ID

| ID | Status | Evidens |
| --- | --- | --- |
| AC1: Specificitets-hierarki | `PASS` | `ActualRepPrCalculator.kt:16-34`: `minOf { it.reps }` prioriterer laveste reps først (1 > 2 > 3 > 4+), derefter tungeste vægt og nyeste dato ved pointlighed. Filtrerer ugyldige sæt (vægt <= 0, reps <= 0). Dækket af 8 unit tests i `ActualRepPrCalculatorTest.kt:16-138` (alle grønne). |
| AC2: Nøgleløft PR-oversigt i OverallCard | `PASS` | `AnalyticsScreen.kt:2123-2207`: `KeyLiftsSection` placeret øverst i `OverallCard`. Tabular data-typografi med `DataFontFamily`, `fontFeatureSettings = "tnum"`, `FontWeight.Bold`, `TextBlue`. Eksplicit `KEY_LIFT_DATE_FORMAT` med `Locale.ENGLISH`. Klikbar række (`onSelectLift`) med direkte navigation til øvelsesfanen. |
| AC3: KeyLiftPickerSheet bundark | `PASS` | `AnalyticsScreen.kt:2886-3010`: `ModalBottomSheet` med `IronLogSheetHeader` ("Key Lifts", antal valgte), søgefelt via `IronLogTextField` (med ryd-knap), filtrering, tomtilstande, og valg/fravalg med `primaryContainer`-highlight og `Checkbox`. Persistering i `UserPreferencesRepository.kt:227-235` (dækket af 17 unit tests i `UserPreferencesRepositoryTest.kt`, alle grønne). |
| AC4: Nederste halvdel af OverallCard bevaret | `PASS` | `AnalyticsScreen.kt:2227-2344`: `TrainedRow`, `RpeOnTargetRow` og `DurationRow` er 100% bevaret med uændret formattering, dæknings-tærskel og håndtering af tomme tilstande. |
| AC5: 100% Engelsk UI | `PASS` | `AnalyticsScreen.kt`: Alle labels, placeholders, tom-tekster ("Key Lifts", "No key lifts selected", "Search exercises...", "Trained", "RPE on target", "Duration") og dato-formatering (`Locale.ENGLISH`) er 100% engelske. |

### Regressioner og forretningslogik
- Dispatcher-injektion overholdt (`AnalyticsViewModel` anvender injiceret `ioDispatcher` via `flowOn` og `viewModelScope`).
- Ingen hardcoded locale; eksplicit `Locale.ENGLISH` på datoformatteren (`DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)`).
- Monospace/tabular datafont konsekvent anvendt til tal og vægte (`DataFontFamily`, `tnum`, `Bold`).
- Ingen utilsigtede sideeffekter på Whole Body- eller Exercise-fanerne.

### Nummereret forskelsliste
Ingen forskelle. Runden er komplet.

### Afsluttende tabel

| ID | QA-status | Severity | Problem | Næste handling |
| --- | --- | --- | --- | --- |
| AC1 | PASS | — | Ingen | Ingen |
| AC2 | PASS | — | Ingen | Ingen |
| AC3 | PASS | — | Ingen | Ingen |
| AC4 | PASS | — | Ingen | Ingen |
| AC5 | PASS | — | Ingen | Ingen |
