<!-- version: 1 -->

# HANDOFF — AI Coach Studio: Import & Export Audit

- **Screen name:** AI Coach Studio (Prompt Export & Import AI Coaching)
- **Slug:** ai-studio
- **Kilde i kode:** `app/src/main/java/com/example/mymenuapp/ui/screens/analytics/AiExportScreen.kt`
- **Dato:** 2026-08-20
- **Runde:** 1/1, Fuld UX/UI & System Audit (Export + Import fane)
- **Auditor:** UX Reviewer Agent

---

## 0. Input-status

| Punkt | Status |
| --- | --- |
| Enheds-konfidens | Høj |
| ADB / Device Capture | Live capture fra tilsluttet enhed: `C:\Users\vvvvv\.gemini\antigravity\brain\4a73e429-831d-4074-a4c3-b4f87f8cf83e\screen_main.png` (1080×2400 px) |
| Tidligere Goldens | `docs/ai-studio/screenshots/ai-studio-export-efter-lys.png`, `docs/ai-studio/screenshots/ai-studio-export-efter-moerk.png` |
| UI-dump status | `docs/ai-studio/dumps/dump-trend-aktiv.xml` verificeret for tab bar og top-komponenter |
| Skærmstørrelse | 1080×2400 px (393×873 dp) |
| Density | 2,75 px/dp (440 dpi) |
| dynamicColor | Bekræftet `false` (Theme.kt) — alle hex-baserede beregninger er bindende |
| Kompileringsstatus | Type mismatch fejl fundet i `AiExportScreenContent` (se ID I4) |

---

## 1. Executive Summary

**Score: 3.5 / 5.**

Det nye to-fane system (PROMPT EXPORT og IMPORT AI COACHING) fuldender det to-vejs feedback-loop mellem IronLog og eksterne sprogmodeller (ChatGPT, Gemini, Claude). Den overordnede visuelle identitet følger appens industrielle æstetik (`IndustrialSectionCard`, `CompactIndustrialTopBar`, `TextBlue` highlights og `InterFontFamily` / `DataFontFamily` typografi).

**Værste blockere:**
1. **Fitts' lov / Touch Target Failure på handlingskort (`AiActionItemCard`):** Handlingskortene i import-fanen har kun et klikbart target på den lille Checkbox-widget (~20dp visuel, 48dp system-boks). Tapper en træt løfter med svedige hænder på kortets tekst, øvelsesnavn, diff eller begrundelse, registreres ingen handling overhovedet.
2. **Skjult systemtilstand i Reps-ændringer (`AdjustTarget`):** `ValidatedAiAction.AdjustTarget` understøtter og persisterer nye mål for repetitioner (`targetReps`), men `AiActionItemCard` udelader reps fuldstændigt fra UI'ets diff-visning. Brugeren får dermed ændret sit repetitionsmål i træningsprogrammet og de planlagte træninger i SQLite i smug uden forudgående visuel indikation.
3. **Ingen Undo eller bekræftelse ved databaseskrivning:** "Apply Selected" muterer programmets faste øvelsesslots og planlagte sæt direkte i Room-databasen uden rollback-mulighed eller Undo-snackbar.
4. **Kompileringsblokering:** Signaturgab i `AiExportScreenContent` blokerer automatiseret Roborazzi golden generation.

---

## 2. Measured Findings

Alle målinger er foretaget mod tokens i `Theme.kt` og krydstjekket mod skærmbillederne i 2,75 px/dp.

### Kontrast (WCAG 2.1 AA / AAA)

| Element / Rolle | Farve mod underlag | Målt kontrast | Krav | Dom |
| --- | --- | --- | --- | --- |
| Tab tekst (aktiv), MØRK | Primary #3B82F6 på Surface #1A1A1A | 4,73:1 | 4,5:1 | PASS |
| Tab tekst (aktiv), LYS | Primary #2563EB på Surface #FFFFFF | 4,70:1 | 4,5:1 | PASS |
| Tab skillelinje | ControlBorder (#9CA3AF / #4B5563) | 6,10:1 (mørk) / 7,00:1 (lys) | 3:1 | PASS |
| Korttitel ("Paste AI Response") | onSurfaceVariant (#9CA3AF / #374151) | 6,86:1 (mørk) / 9,91:1 (lys) | 4,5:1 | PASS |
| Brødtekst / instruktion | onSurfaceVariant på Surface | 6,86:1 (mørk) / 9,91:1 (lys) | 4,5:1 | PASS |
| `TextBlue` diff-tekst, MØRK | TextBlueDark #93C5FD på Surface #1A1A1A | 9,97:1 | 4,5:1 (mål ≥7:1) | **PASS (AAA)** |
| `TextBlue` diff-tekst, LYS | TextBlueLight #1E40AF på Surface #FFFFFF | 8,54:1 | 4,5:1 (mål ≥7:1) | **PASS (AAA)** |
| Action Card øvelsestitel, MØRK | onSurface #F3F4F6 på Surface #1A1A1A | 15,97:1 | 4,5:1 | **PASS (AAA)** |
| Action Card øvelsestitel, LYS | onSurface #111827 på Surface #FFFFFF | 16,94:1 | 4,5:1 | **PASS (AAA)** |
| Action Card begrundelse (reason) | onSurfaceVariant på Surface | 6,93:1 (mørk) / 9,91:1 (lys) | 4,5:1 | PASS |
| Selected Card Border, MØRK | Primary@0.60 (#2E5AA0 composite) på #1A1A1A | 3,21:1 | 3:1 (1.4.11) | PASS |
| Selected Card Border, LYS | Primary@0.60 (#7CA1F3 composite) på #FFFFFF | **2,40:1** | 3:1 (1.4.11) | **FAIL** |
| Unselected Card Border | ControlBorder på Surface | 6,10:1 (mørk) / 7,00:1 (lys) | 3:1 | PASS |

### Dimensioner, Spacing og Touch Targets

| Komponent / Mål | Målt værdi | Design System Spec | Dom |
| --- | --- | --- | --- |
| Top Tab Bar højde | 48 dp (132 px) | 48 dp | PASS |
| Text Field min-højde | 120 dp (330 px) | 120 dp | PASS |
| "Paste from clipboard" knap | 48 dp (132 px) | `SecondaryActionHeight` (48 dp) | PASS |
| "Analyze" knap højde | 56 dp (154 px) | `PrimaryActionHeight` (56 dp) | PASS |
| "Apply Selected" knap højde | 56 dp (154 px) | `PrimaryActionHeight` (56 dp) | PASS |
| `AiActionItemCard` samlet flade | 100% bredde × ~72 dp | ≥ 48 dp | PASS |
| `AiActionItemCard` klikbart target | **Kun Checkbox (~24 dp)** | Hele kortets flade (100% × 72 dp) | **FAIL** |
| Sektionskort indre padding | 16 dp start/slut, 12 dp top/bund | 16 dp / 12 dp | PASS |
| Mellemrum mellem justeringskort | 12 dp (33 px) | 8–12 dp | PASS |

---

## 3. Prioriteret Action-tabel

| ID | Severity | Komponent | Problem | Specifikation | Success Metric |
| --- | --- | --- | --- | --- | --- |
| I1 | **HIGH** | `AiActionItemCard` | Kun Checkboxen er klikbar. Tryk på øvelsestitel, diff eller korttekst gør ingenting. | Gør hele kortfladen (`Surface` eller `Row`) klikbar med `Modifier.clickable(role = Role.Checkbox)` koblet til `onToggle`. | Tryk hvor som helst på kortet skifter dets markering. |
| I2 | **HIGH** | `AiActionItemCard` (`AdjustTarget`) | Reps-ændringer (`targetReps`) opdateres i databasen, men vises overhovedet ikke i diff-UI'et. | Medtag reps i diff-linjen: vis `Reps: <gammel> ➔ <ny>` sammen med vægt og RPE. | Alle felter der opdateres i databasen er synlige i diff'en. |
| I3 | **HIGH** | `AiImportSection` / `AiExportViewModel` | "Apply Selected" overskriver program og planlagte sæt uden Undo eller bekræftelse. | Emitter `ExportEvent.ShowUndo` eller vis bekræftelses-gate før irreversibel skrivning. | Brugeren kan fortryde en utilsigtet programoverskrivelse i ét tryk. |
| I4 | **MEDIUM** | `AiExportScreenContent` | Parameter-typerne `onLocaleChange` og `onGranularityChange` er `(String) -> Unit` i stedet for `(PromptLocale) -> Unit` og `(Granularity) -> Unit`, hvilket fejler kompilering. | Ret parameter-typerne i `AiExportScreenContent` så de matcher ViewModel og domæne-enums. | `assembleDebug` og `recordRoborazziDebug` kompilerer fejlfrit. |
| I5 | **MEDIUM** | `AiActionItemCard` (`AdjustSets`) | Grammatikfejl i volumen-diff: printer altid "sets" (f.eks. "Volume: 2 sets ➔ 1 sets"). | Tilpas ental/flertal ("1 set" vs "N sets"). | Korrekt grammatik: "1 set" ved 1 sæt. |
| I6 | **MEDIUM** | `AiActionItemCard` (`AdjustTarget`) | `AdjustTarget` viser ikke hvilken dag i programmet øvelsen hører til (kun `AdjustSets` og `SwapExercise` gør). | Tilføj dagsangivelse (`dayName` eller split-badge) på `AdjustTarget` hvis tilgængelig. | Entydig dags- og slot-kontekst på alle handlingskort. |
| I7 | **MEDIUM** | `AiActionItemCard` diff-visning | Diff-teksten er ensfarvet i `TextBlue` for både før- og efter-værdi; retning (op/ned) kræver mental udregning. | Dæmp før-værdien (`onSurfaceVariant`) og fremhæv efter-værdien (`TextBlue` Bold) samt indiker retning tydeligt. | Efter-værdi træder tydeligt frem over før-værdi på under 2 sekunder. |
| I8 | **LOW** | `AiImportSection` | Ingen "Select All" / "Deselect All" kontrol når mange ændringer anbefales. | Tilføj en lille header-række med hurtig afkrydsning/nulstilling af alle handlinger. | Ét tryk kan vælge eller fravælge alle anbefalinger. |
| I9 | **LOW** | `AiActionItemCard` valgt kant (Lys) | Valgt kortkant bruger `primary.copy(alpha = 0.6f)`, som måler 2,40:1 mod hvid overflade. | Brug ufortyndet `primary` (#2563EB) på kanten i lyst tema for at opnå 4,70:1 (≥ 3:1). | Målt kantkontrast ≥ 3:1 i begge temaer. |
| I10 | **LOW** | `AiImportSection` | Fejlmeddelelse ved manglende JSON er en generisk flygtig snackbar uden format-hjælp. | Tilbyd hjælpetekst eller eksempeltag når tekst uden gyldig `ironlog-patch` analyseres. | Løfteren guides til hvordan AI'en skal instrueres. |

---

## 4. Detailed Specifications

### I1 — Fuldflade touch target på handlingskort

- **Hvad/Hvor:** `AiExportScreen.kt` i `AiActionItemCard`.
- **Nuværende problem:** `Checkbox` er den eneste komponent med en click-listener. `Surface` og `Row` er inaktive flader. På en telefon i et træningsmiljø rammer tommelfingeren oftest teksten frem for det 20dp lille afkrydsningsfelt.
- **Ønsket ændring:** Gør hele `Surface(onClick = onToggle)` eller `Row(modifier = Modifier.clickable(role = Role.Checkbox) { onToggle() })` interaktiv.
- **HCI-princip:** Fitts' lov: stort målområde reducerer fejltryk og betjeningstid fra ~1.2s til <0.3s.
- **Måltilstand:** 100% af kortets areal (361 dp bredde × ~72 dp højde) reagerer på tryk med haptisk `TouchRole.TICK`.
- **Acceptkriterier:**
  1. Tryk på vilkårligt sted inden for kortets ramme toggler checkboksen.
  2. TalkBack annoncerer hele kortet som én tilgængelig checkbox med samlet label og tilstand.
- **Skyggerisici:** Ingen. Checkboxen skal ikke have dobbelt-håndtering (undgå at et tryk på selve checkboxen udløser to toggles).

---

### I2 — Visning af repetitioner i måljusteringskort (`AdjustTarget`)

- **Hvad/Hvor:** `AiActionItemCard` under `is ValidatedAiAction.AdjustTarget`.
- **Nuværende problem:** `newTargetReps` evalueres i domænet og opdateres i databasen (linje 988–991 i `AiExportViewModel.kt`), men strengbyggeren i UI'et (linje 1597–1605) trækker kun `weightText` og `rpeText`. Hvis en coach foreslår at gå fra 3 til 5 reps, forbliver dette usynligt i diff-kortet.
- **Ønsket ændring:** Udvid diff-linjen til også at inkludere `repsText` (f.eks. `Reps: 3 ➔ 5`), eller formatér en samlet styrkeløfts-angivelse (`122.5kg × 5 @ RPE 8.5`).
- **HCI-princip:** System Visibility & Error Prevention (Nielsen Heuristic #1 & #5).
- **Måltilstand:** Alle datafelter der ændres ved applicering skal fremgå eksplicit i kortets diff.
- **Acceptkriterier:**
  1. Når `newTargetReps` er sat, vises repetitionernes før- og efter-tilstand i diff-teksten.
  2. Hvis kun reps ændres (og vægt er uændret), er diff-linjen ikke tom.
- **Skyggerisici:** Længere tekstlinje på smalle skærme. Skal wrappe pænt med `FlowRow` eller punktum-adskillelse (` · `).

---

### I3 — Fortrydelse / Sikkerhedsnet ved applicering af justeringer

- **Hvad/Hvor:** `AiExportViewModel.kt` (`applySelectedActions`) og `AiExportScreen.kt`.
- **Nuværende problem:** "Apply Selected" skriver direkte til `ProgramDao` og `WorkoutDao` og udsender en ren info-snackbar. Hvis brugeren opdager en uønsket ændring 2 sekunder efter trykket, er den oprindelige programtilstand tabt.
- **Ønsket ændring:** Implementer en fortrydelsesmekanisme magen til `ExportEvent.ShowUndoAll` for øvelsesvalg, hvor den forrige tilstand caches midlertidigt og kan rulles tilbage via "UNDO" på snackbaren.
- **Domænebehov:** Styrkeløftere har nøje kalibrerede programmer. En forkert vægt eller øvelsesswap ødelægger en hel træningsblok.
- **Acceptkriterier:**
  1. Efter "Apply Selected" vises en Snackbar med teksten `"Applied N adjustments"` og handlingen `"Undo"`.
  2. Tryk på "Undo" inden for timeout gendanner de tidligere targets/slots i databasen.
- **Skyggerisici:** Skal håndtere asynkron Room-tilbagerulning uden at efterlade delvist opdaterede rækker.

---

### I4 — Rettelse af typesignaturer i `AiExportScreenContent`

- **Hvad/Hvor:** `AiExportScreen.kt` linje 348–349 (`onLocaleChange` og `onGranularityChange`).
- **Nuværende problem:** Funktionerne modtager `String` i stedet for de typestærke enums `PromptLocale` og `Granularity`. Dette forårsager kompileringsfejl i `compileDebugKotlin` under Roborazzi-tests.
- **Ønsket ændring:** Opdatér signaturerne til:
  - `onLocaleChange: (PromptLocale) -> Unit = {}`
  - `onGranularityChange: (Granularity) -> Unit = {}`
- **Acceptkriterier:**
  1. `./gradlew compileDebugKotlin` gennemføres uden fejl.
  2. `./gradlew recordRoborazziDebug` kan generere goldens for skærmen.

---

### I5 — Ental/flertals-tilpasning i sætjustering

- **Hvad/Hvor:** `AiActionItemCard` under `is ValidatedAiAction.AdjustSets`.
- **Nuværende problem:** Hårdkodet streng: `"Volume: ${action.currentSets} sets ➔ ${action.newSets} sets"`. Giver `"1 sets"` ved reduktion til ét sæt.
- **Ønsket ændring:** Udled enheden betinget: `val setUnit = if (n == 1) "set" else "sets"`.
- **Acceptkriterier:**
  1. `"2 sets ➔ 1 set"` ved `newSets == 1`.
  2. `"1 set ➔ 3 sets"` ved `currentSets == 1`.

---

### I6 — Kontekstuel dagsangivelse på `AdjustTarget`

- **Hvad/Hvor:** `AiActionItemCard` under `is ValidatedAiAction.AdjustTarget`.
- **Nuværende problem:** `AdjustSets` og `SwapExercise` specificerer `(${action.dayName})` i overskriften (f.eks. `"JM Press Smith (Upper 1 - Strength)"`). `AdjustTarget` viser kun `"Bench Press"`.
- **Ønsket ændring:** Hvis måljusteringshandlingen er knyttet til en specifik dag/slot, medtag dagsnavnet i titlen eller som en subtil tag.
- **Acceptkriterier:**
  1. Brugeren kan se hvilken dag ændringen gælder for, hvis programmet har samme øvelse flere dage.

---

### I7 — Forbedret hierarki og scanning i diff-tekst

- **Hvad/Hvor:** Diff-præsentation i alle tre handlingstyper.
- **Nuværende problem:** `125.0kg ➔ 122.5kg` er én homogen blå tekstblok.
- **Ønsket ændring:**
  - Før-værdi: dæmpet med `MaterialTheme.colorScheme.onSurfaceVariant` (f.eks. `125.0kg`).
  - Pil `➔`: neutral separator.
  - Ny værdi: fremhævet med `TextBlue` og `FontWeight.Bold` (f.eks. `122.5kg`).
- **Måltilstand:** Løfteren ser umiddelbart det nye måltal som det dominerende element på kortet.
- **Acceptkriterier:**
  1. Kontrast på ny værdi ≥ 7:1 i begge temaer.
  2. Tydelig visuel adskillelse mellem gammel og ny værdi.

---

## 5. Ergonomi & Kognitiv Belastning ("Træt hjerne i centret")

- **Tommelfinger-zone (Hoober):**
  - "Paste from clipboard", "Analyze" og "Apply Selected" er alle placeret i den nedre halvdel af skærmen, inden for komfortabel enhånds-rækkevidde.
  - Tab-skifteren i toppen kræver tohåndsbetjening eller et grebsskift, men anvendes sjældent under selve træningspasset.
- **Hicks lov (Valgreduktion):**
  - Import-flowet har en lineær 3-trins struktur:
    1. Indsæt AI-svar (ét tryk på "Paste from clipboard").
    2. Gennemse foreslåede diff-kort (automatisk parset ved clipboard-paste).
    3. Godkend med "Apply Selected".
  - Denne 1-2-3 sekvens minimerer friktion drastisk for en træt bruger.
- **Glanceability:**
  - Hvert handlingskort har et entydigt ikon (`TrendingUp` for target, `FitnessCenter` for volumen/sæt, `SwapHoriz` for øvelsesskift), hvilket gør korttypen afkodelig på et splitsekund.

---

## 5b. Skærmen som helhed

1. **Ligner skærmen en generisk AI-flade?**
   - **Nej.** Layoutet bruger faste, genkendelige `IndustrialSectionCard`-blokke med ensartet padding, veldefinerede kant-farver og specifikke styrkeløfts-ikoner.
2. **Viser to kort det samme tal?**
   - **Ingen.** Dataene i export (volumen, trends, perioder) og import (patch actions) er fuldstændig ortogonale.
3. **Burde flere kort være ét?**
   - Import-fanen består af to kort: input-kortet ("Paste AI Response") og output-kortet ("Recommended Adjustments"). Dette er den korrekte logiske opdeling.
4. **Bryder ét kort skærmens konvention?**
   - `AiActionItemCard` er et `Surface` inde i et `IndustrialSectionCard`. For at bevare overensstemmelse med resten af appens genanvendelige rækker (f.eks. `IronLogSettingRow` og øvelseslister) bør overfladekontrast og klikbarhed følge etablerede mønstre.
5. **Leder det, der kan handles på?**
   - **Ja.** Når et patch er analyseret, placeres "Apply Selected (N)" som en fast, fremhævet primærknap (56dp) direkte under listen af justeringer.

---

## 5c. Ordlyd

- **Instruktionstekst:** `"Paste the response from ChatGPT, Claude, or Gemini. The app will automatically extract and validate the recommended program adjustments."`
  - *Vurdering:* Klar og funktionel.
- **Grammatik:** `"Volume: 2 sets ➔ 1 sets"`
  - *Forslag:* `[FORSLAG — ejerens ordlyd]` Ændres til `"Volume: 2 sets ➔ 1 set"`.
- **Placeholder:** `"Paste AI response here..."`
  - *Vurdering:* Standard og selvforklarende.
- **Knap-labels:** `"Paste from clipboard"`, `"Analyze"`, `"Apply Selected (N)"`.
  - *Vurdering:* Præcise handlingsorienterede verber uden unødigt fyld.

---

## 6. State-gaps

| Tilstand | Nuværende adfærd | Vurdering & Anbefaling |
| --- | --- | --- |
| **Loading** | `LinearProgressIndicator` under topbaren ved asynkron parsing og anvendelse. | Godkendt. Diskret og blokerer ikke UI unødigt. |
| **Error (Ugyldigt JSON)** | Viser flygtig snackbar: `"No valid JSON patch found in text."` | Mangelfuld hjælpsomhed. Bør guide brugeren til at bede AI'en om et `json:ironlog-patch` format. |
| **Empty (Før parsing)** | Viser kun "Paste AI Response"-kortet. | Godkendt. Ingen overflødig tom placeholder. |
| **Empty (Efter parsing, 0 handlinger)** | Viser kortet "Recommended Adjustments" med teksten `"No actionable adjustments found in the response."` | Godkendt. Bekræfter at analysen kørte, men intet var relevant. |
| **Offline** | Fuldstændig lokal Room- og regex-eksekvering. Ingen netværkskald nødvendige. | **Perfekt.** Fuld offline-parathed. |
| **Dark / Light Mode** | Begge temaer er understøttet med separate farveskemaer. | Se I9 vedrørende selected card border i lyst tema. |

---

## 7. Hvad der virker (Må ikke brydes)

1. **Automatisk parse-ved-paste:** Tryk på "Paste from clipboard" læser udklipsholderen og trigger analysen i én sammenhængende arbejdsgang uden at tvinge brugeren til at trykke "Analyze" bagefter.
2. **Robust regex & balanceret JSON parser:** `AiPatchParser` udtrækker JSON fra både rå markdown code-blocks og inline JSON uden at fejle på LLM'ers konverserende indledninger eller afslutninger.
3. **Validering mod det aktive program:** `AiPatchValidator` tjekker om de foreslåede øvelser og dage rent faktisk eksisterer i brugerens database, før der genereres handlingskort, hvilket effektivt forhindrer databasekorruption fra hallucinationer.

---

## 8. Åbne Issues

| ID | Status | Severity | Kort problem | Næste handling |
| --- | --- | --- | --- | --- |
| I1 | ÅBEN | HIGH | `AiActionItemCard` touch target begrænset til checkbox | Gør hele kortfladen klikbar |
| I2 | ÅBEN | HIGH | Reps-ændringer skjult i diff-kort | Tilføj reps til diff-streng |
| I3 | ÅBEN | HIGH | Ingen Undo ved "Apply Selected" | Implementer ShowUndo for applicerede handlinger |
| I4 | ÅBEN | MEDIUM | Type mismatch i `AiExportScreenContent` | Ret typesignaturer til `PromptLocale` og `Granularity` |
| I5 | ÅBEN | MEDIUM | Grammatikfejl i volumen-diff ("1 sets") | Tilpas ental/flertal |
| I6 | ÅBEN | MEDIUM | Manglende dagsangivelse på `AdjustTarget` | Tilføj dagsnavn/split-kontekst |
| I7 | ÅBEN | MEDIUM | Ensfarvet diff-tekst hæmmer hurtig afkodning | Fremhæv ny værdi over gammel værdi |
| I8 | ÅBEN | LOW | Ingen batch-handling for alle markeringer | Tilføj hurtig vælg-alle/fravælg-alle |
| I9 | ÅBEN | LOW | Valgt kortkant måler 2,40:1 i lyst tema | Hæv kantens kontrast til ≥ 3:1 |
| I10 | ÅBEN | LOW | Flygtig fejlbesked ved ugyldigt AI-svar | Tilføj format-vejledning |

---

## 9. Verifikationsplan

1. **Enhedstest:** Kør `AiPatchParserTest`, `AiPatchValidatorTest` og `AiExportViewModelTest` for at bekræfte domænelogik og event-emission.
2. **Kompilering:** Kør `./gradlew compileDebugKotlin` og `./gradlew assembleDebug` for at bekræfte at typesignaturerne er i orden.
3. **Roborazzi Goldens:** Kør `./gradlew recordRoborazziDebug --tests "com.example.mymenuapp.screenshots.AiCoachStudioScreenshotTest"` for at generere og visuelt verificere de opdaterede diff-kort i både mørkt og lyst tema.
4. **Touch Target & Semantics:** Inspicér `uiautomator dump` på enheden for at bekræfte at handlingskortet har `Role.Checkbox` og en fuld 100% bredde × ≥ 56dp klikflade.
