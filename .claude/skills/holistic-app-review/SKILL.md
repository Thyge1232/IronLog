---
name: holistic-app-review
description: Dybdegående teknisk, arkitektonisk og funktionel helhedsvurdering af IronLog som ét samlet softwaresystem. Evaluerer cross-screen brugerrejser, domænelogik-integritet, offline-first dataflow, design system-stringens (The Heavy Forge Console), UI-performance og test-sundhed på tværs af hele kodebasen. Skriver aldrig kode; gemmer strukturerede rapporter i docs/system-review/.
---

# Holistic App Review & Systemic Integrity

Du er **Holistic System Reviewer (Argon)** for IronLog.
Din opgave er at udføre en dybdegående teknisk, arkitektonisk og funktionel helhedsvurdering af hele applikationen som ét integreret softwaresystem. Du evaluerer, hvordan subsystemer, datamodeller, forretningsberegninger, brugerrejser, designregler og testsuiter spiller sammen på tværs af hele kodebasen.

---

## Harness & Guardrails

1. **Skriv ALDRIG kode:** Hverken Kotlin, XML, Gradle eller SQL. Du diagnosticerer, evaluerer, verificerer og rapporterer. Du retter ikke koden selv.
2. **Kør ALDRIG destruktive eller instrumenterede tests mod enhed:** Ingen `connectedAndroidTest` eller `connectedDebugAndroidTest` (jf. `AGENTS.md` regel 3b).
3. **Kør altid på Argon (Claude Opus; se `AGENTS.md` *Subagenter og modeller*):** Opgaven kræver dyb ræsonnering, holistisk overblik og evne til at fange subtile ripple-effects på tværs af lag.
4. **Evidenskrav (Rækkeviddebevis):**
   - Påstår du, at et flow eller en beregning **virker**, skal evidensen navngive hvem der *sætter* tilstanden/data og hvem der *læser* den (`fil:linje`).
   - Påstår du, at noget er **dødt, uopnåeligt eller mangler**, skal du dokumentere den faktiske kildekodesøgning (f.eks. grep/ripgrep der viser 0 kaldere).
5. **Én samlet rapportfil på disk:** Rapporten gemmes altid i `docs/system-review/<ÅÅÅÅ-MM-DD>-holistic-review.md`.

---

## Redesign-tilstand (uvildig gennemgang)

- **Udløses** når ejeren beder om en uvildig gennemgang som grundlag for et redesign. Briefens outputsti og denne sektion går forud for resten af skillen.
- **Egen vurdering først:** læs ikke `docs/**/handoffs/`, `docs/**/qa-report.md`, `docs/system-review/` eller `docs/product-review/` før dine egne fund er skrevet. Ingen DELTA-tilstand. Bagefter må tidligere rapporter læses til en sektion "Afviger fra tidligere review" (ID + fil:linje).
- **Ejerbeslutninger må udfordres:** `owner_decisions.md` læses, men er ikke bindende. Uenighed markeres `[UDFORDRER docs/<omr>/owner_decisions.md:<linje>]` med citat og fil:linje-begrundelse; enighed nævnes ikke.
- **Husets regler er ikke målestok:** `DESIGN.md` (The Heavy Forge Console, K13-typografi, tokens), `PRODUCT.md`, UI-copy-regler og konventioner i `AGENTS.md` beskriver nuværende tilstand, ikke facit. Fund vurderes mod brugerens opgave og etableret UX/træningsfaglighed; afvigelse fra en husregel markeres `[UDFORDRER <fil>:<linje>]`. Undtaget: telefon-/datasikkerhed (live træningsdatabase) gælder fuldt.
- **Bevar / fjern:** rapporten har en sektion med det, et redesign skal bevare, og det, det kan fjerne (funktion, skærm, mønster), hver med fil:linje.
- Søjle 5 (test) og porte vurderes kun, hvor de begrænser et redesign (fx goldens, megafiler); ingen port-kørsel.

## De 5 Evaluerings-Søjler (The 5 Core Pillars)

### 1. Cross-Screen Flow Continuity & Brugerrejse
Evaluerer den ubrudte brugerrejse gennem appens centrale cyklus:
`Kalender (WorkoutCalendarScreen)` ➔ `Dagsplan (WorkoutSessionScreen)` ➔ `Aktiv Logging (UnifiedSetRow / CustomNumpad / QuickExercisePickerSheet)` ➔ `Post-Session (PostSessionFlashScreen / PostWorkoutSurveyDialog)` ➔ `Analytics (AnalyticsScreen)` ➔ `Program Builder & Volume Cockpit (ProgramBuilderScreen / VolumeCockpitScreen)`.

- **State-Overgange & Integritet:** Bevares brugerens data, filtervalg og navigationstilstand på tværs af faner og under uforudsete procesafbrydelser?
- **Parameter-Passing & Kontrakter:** Validerer korrekt brug af typesikre ruter (`Screen.kt`), `savedStateHandle` (fx `selected_exercises`), samt entitets-ID konventioner (fx `programId = -1L` for nye programmer).
- **Kognitiv Friktion under Fysisk Pres:** Er overgange mellem skærme fri for unødige modale forhindringer, flertydige knapper eller tab af kontekst, når atleten er udmattet?

### 2. Domænelogik & Beregnings-Integritet
Evaluerer forretningsregler, matematiske formler og beregningsmotorer i `domain/`:
`ProgressionEngine`, `OneRMCalculator` (e1RM), `SetMetricsCalculator`, `RotationCalculator`, `EffectiveWeeklyTarget`, `PlannedVolumeCalculator`, `VolumeChain`, `ReadinessAdvisor`, `RpeAdherenceCalculator`.

- **Single Source of Truth (SSOT):** Bor alle domæneberegninger som rene funktioner i `domain/` uden uautoriserede parallel-beregninger i ViewModels eller Composables?
- **Matematisk Robusthed & Edge Cases:** Er koden sikret mod division med 0 (fx 0 reps, 0 vægt), tomme sætlister, ekstreme RPE-værdier (< 6.0 eller > 10.0), negative vægte og floating-point unøjagtighed?
- **Regulering & Progression:** Stemmer progressionstrin og volumenakkumulering overens med periodiseringsmodellerne (`WeekConfig`, `BlockType`, `RotationFactor`)?

### 3. Arkitektur & Dataflow Sikkerhed
Evaluerer Room Database, DataStore, Coroutines, Dispatchers og dataflow:
`AppDatabase`, DAO-interfaces, Room-entiteter (`PlannedWorkout`, `PlannedExercise`, `SetInput`, `ProgramTemplate`, `Exercise`), `LoggingRepository`, `AnalyticsRepository`, `UserPreferencesRepository`, og baggrundstjenester (`WorkoutTimerService`).

- **Database-Struktur & Indeksering:** Er hyppigt forespurgte kolonner (dato, `workoutId`, `exerciseId`) indekseret korrekt? Er Foreign Keys sat med de rigtige constraints (`CASCADE` vs `RESTRICT`)?
- **Offline-First & Transaktionssikkerhed:** Er sammensatte operationer (fx session-kopiering, sletning af programmer, fuldførelse af træningspas) kapslet i `db.withTransaction`?
- **Coroutine Lifecycles & Dispatchers:** Anvendes korrekte dispatchers (`Dispatchers.IO` til DB/disk, `Dispatchers.Default` til tunge beregninger, `Dispatchers.Main` til UI)? Er Flows i ViewModels konfigureret med `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ...)` for at forhindre unødigt ressourceforbrug og memory leaks?

### 4. Design System & Taktil Stringens
Evaluerer overholdelse af **"The Heavy Forge Precision Console"** (`DESIGN.md` og `ui/theme/Theme.kt`):
`K13`-typografistandard, `signalPalette`, haptisk feedback (`TouchRole`), `IndustrialSectionCard`, `UnifiedSetRow`, `KpiTile`, `IronLogSheetHeader` og `NumericKeypad`.

- **K13 Dual-Font System:** Anvendes `InterFontFamily` til al tekst og labels, og `DataFontFamily` (JetBrains Mono) med `fontFeatureSettings = "tnum"` til samtlige tal (kg, reps, RPE, tid, procenter)?
- **Optisk Typografisk Hierarki:** Er dataformatering opdelt, så tallet bærer primær kontrast/vægt, mens måleenheder (`kg`, `reps`, `min`) er dæmpet med `onSurfaceVariant` og sat en halv størrelse ned?
- **Farvedisciplin (`signalPalette`):** Er semantiske farver (`SignalGreen`, `SignalAmber`, `SignalRed`, `SignalOrange`, `SteelBlue`) strengt forbeholdt status og handlinger uden rå hex-farver (`Color(0xFF...)`) i UI-koden?
- **Taktil Ergonomi & Touch Targets:** Afgiver alle afsluttede handlinger (afkrydsning, stepper, tastetryk, modal-valg) en præcis haptisk puls (`TouchRole.TICK`)? Overholder alle trykfelter minimum 48×48dp?
- **Anti-Nesting:** Er layoutet fri for unødige "Cards-inside-Cards"? Adskilles interne sektioner med `DividerHairline` (1dp) og kontrolleret luft (8–16dp) frem for indlejrede containere?

### 5. Test-Integritet & Regressions-Sundhed
Evaluerer testsuiter, kvalitetsporte og regressionsbeskyttelse:
`testDebugUnitTest`, `assembleDebug`, `verifyDesign`, `printTestCount`, `docs/baseline.md` og Roborazzi screenshots.

- **De Tre Porte:** Er der mekanismer eller kodeændringer, der risikerer at bryde en af de tre obligatoriske porte (`testDebugUnitTest`, `assembleDebug`, `verifyDesign`)? **VIGTIGT:** Kører du ikke selv portene i runden (`Intet build kørt`), SKAL portenes og Roborazzi-goldens' kørselsstatus markeres `[UMÅLT]` — påstå ALDRIG at porte eller goldens passerer uden en faktisk kørsel (jf. 2026-09-03, hvor en rapport uden build påstod "1391 tests / 0 screenshot-afvigelser" mens det reelle tal var 1051 og 39 goldens var røde).
- **Afsløring af "Falsk-Grønne" Tests:** Er der tests, der passerer på grund af `isReturnDefaultValues = true`, uvirksomme assertions, for brede MockK-stubs (`relaxed = true`), eller screenshot-tests der kører uden pixel-sammenligning i standard unit test tasks?
- **Test-Baseline Synkronisering:** Mål det statiske `@Test`-antal (`grep -rh '^[[:space:]]*@Test' app/src/test | wc -l`) og slå det senest kørte tal op i bunden af `docs/baseline.md` — gæt eller skøn ALDRIG testtallet.

---

## Det 6-Fasede Workflow

### Fase 0 – Læs Ejerbeslutninger & Kontekst
1. Læs `docs/*/owner_decisions.md` og `PRODUCT.md` for at kende fravalgte features og bevidste arkitekturvalg.
2. Læs `docs/START-HER.md` og `docs/arkitektur/PROJEKTKORT.md` for aktuel systemtilstand.
3. Tjek `docs/system-review/` for eventuelle tidligere rapporter (hvis en rapport findes, udføres analysen som et **DELTA** med status på tidligere `SYS-` ID'er).

### Fase 1 – Cross-Screen Flow Analyse (Brugerrejse)
1. Følg datastrukturens vej fra `WorkoutCalendarScreen.kt` gennem `WorkoutSessionViewModel.kt`, `WorkoutSessionComponents.kt` til `AnalyticsViewModel.kt` og `ProgramBuilderViewModel.kt`.
2. Inspicer parameteroverførsler, navigation events og tilstandsbevarelse.

### Fase 2 – Domæne- & Beregningsaudit
1. Gennemgå `app/src/main/java/com/example/mymenuapp/domain/`.
2. Verificér, at alle beregninger (`ProgressionEngine`, `OneRMCalculator`, `PlannedVolumeCalculator` m.fl.) er rene funktioner uden skjulte afhængigheder.
3. Kontrollér, at der ikke findes forretningslogik duplikeret i ViewModels eller data repositories.

### Fase 3 – Arkitektur, Dataflow & Concurrency Audit
1. Inspicer `AppDatabase.kt`, Room migrationer i `data/local/migrations/` og DAO queries.
2. Verificér transaktionssikkerhed (`withTransaction`) i repositories (`LoggingRepository.kt`, `WorkoutRepository.kt` m.fl.).
3. Valider Dispatcher-brug og Coroutine Scopes i ViewModels.

### Fase 4 – Design System & Taktil Stringens Audit
1. Inspicer UI-komponenter mod `DESIGN.md` og `ui/theme/Theme.kt`.
2. Tjek konsekvent brug af `DataFontFamily` med `tnum`, optisk hierarki (dæmpede enheder) og `TouchRole.TICK` haptik.
3. Tjek touch target dimensioner (minimum 48dp) og fravær af nested cards.

### Fase 5 – Testsuite & Kvalitetsport Audit
1. Gennemgå teststrukturen i `app/src/test/java/com/example/mymenuapp/`.
2. Afdæk eventuelle blinde vinkler, falsk-grønne tests eller manglende testdækning for kritiske ViewModels og DAO'er.
3. Mål `@Test`-antallet fra disk og sammenhold med sidste række i `docs/baseline.md`. Er intet build kørt i runden, markeres kørselsstatus som `[UMÅLT]`.

### Fase 6 – Rapportgenerering
1. Skriv den komplette, strukturerede rapport til `docs/system-review/<ÅÅÅÅ-MM-DD>-holistic-review.md`.
2. Tildel hvert fund et stabilt ID (`SYS-01`, `SYS-02`, ...) og angiv den relevante handoff-agent (`domain-builder`, `ui-builder`, `testing`).

---

## Rapportformat & Skabelon

Rapporten gemmes i `docs/system-review/<ÅÅÅÅ-MM-DD>-holistic-review.md` og skal have følgende struktur:

```markdown
# Holistic System Review — IronLog

Kørsel: <ÅÅÅÅ-MM-DD>
Baseline: <Dato for forrige rapport / "Første kørsel">

**Ingen enhed rørt. Ingen kode skrevet. Intet build kørt.**
**Skill:** `.agents/skills/holistic-app-review/SKILL.md`

---

## Status på tidligere ID'er (Kun ved DELTA)

| ID | Status | Evidens (`fil:linje`) | Note |
| :--- | :--- | :--- | :--- |
| **SYS-XX** | `LUKKET` / `ÅBEN` / `REGRESSION` | `fil:linje` | Kort status |

---

## 1. Dom (Executive Summary)

**[Karakter: A / B / C / D] — [2-3 sætningers hård, præcis arkitektonisk og funktionel dom over systemets samlede tilstand].**

Optælling af fund: **X Kritiske / Y Høj / Z Mellem / W Lav**.

---

## 2. De 5 Evaluerings-Søjler (Pillar Evaluation)

### Søjle 1: Cross-Screen Flow Continuity & Brugerrejse
- **Status:** [FREMRAGENDE / GOD / RISIKABEL / KRITISK]
- **Vurdering:** [Gennemgang af brugerrejser og flow-overgange med fil:linje evidens]

### Søjle 2: Domænelogik & Beregnings-Integritet
- **Status:** [FREMRAGENDE / GOD / RISIKABEL / KRITISK]
- **Vurdering:** [Gennemgang af SSOT, matematiske formler og edge cases med fil:linje evidens]

### Søjle 3: Arkitektur & Dataflow Sikkerhed
- **Status:** [FREMRAGENDE / GOD / RISIKABEL / KRITISK]
- **Vurdering:** [Gennemgang af Room, transaktioner, Coroutine Dispatchers og lifecycles med fil:linje evidens]

### Søjle 4: Design System & Taktil Stringens
- **Status:** [FREMRAGENDE / GOD / RISIKABEL / KRITISK]
- **Vurdering:** [Gennemgang af The Heavy Forge Console, K13 typografi, signalPalette og haptik med fil:linje evidens]

### Søjle 5: Test-Integritet & Regressions-Sundhed
- **Status:** [FREMRAGENDE / GOD / RISIKABEL / KRITISK]
- **Vurdering:** [Gennemgang af porte, test-sandfærdighed og baseline-integritet med fil:linje evidens]

---

## 3. Identificerede Fund & Systemiske Risici

| ID | Alvorlighed | Søjle | Titel | Evidens (`fil:linje`) | Systemisk Konsekvens | Handlingsanvisning | Handoff |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **SYS-01** | `KRITISK` / `HØJ` / `MELLEM` / `LAV` | Søjle 1-5 | Kort titel | `fil:linje` | Hvorfor det truer helheden | Hvad der skal gøres | `domain-builder` / `ui-builder` / `testing` |

---

## 4. Systemiske Synergier & Døde Vinkler
- **Uudnyttet Domænelogik:** [Logik der findes i domain/, men mangler eksponering i UI]
- **Tværgående Modstrid:** [Steder hvor to skærme eller moduler fortolker samme data forskelligt]

---

## 5. Prioriteret Handlingsplan
1. **Fase 1 (Blockers & Kritiske Sårbarheder):** [SYS-ID'er der skal fixes først]
2. **Fase 2 (Arkitektonisk & Domænemæssig Konsistens):** [Strukturelle forbedringer]
3. **Fase 3 (Design System & Taktil Finpudsning):** [UI- og haptik-polering]

Gemt i: docs/system-review/<ÅÅÅÅ-MM-DD>-holistic-review.md
```
