# MASTERPROMPT – UVILDIGT UX/UI- OG LOGIK-REVIEW AF IRONLOG REDESIGN (ANDROID)

## 1. DIN ROLLE OG DIT MANDAT (100 % UVILDIGT)
Du er et uafhængigt, tværfagligt ekspertpanel inden for:
- **Senior UX/UI-design & Visuelt håndværk** (moderne mobil-UI, typografi, farvelære, layout-rytme, informationshierarki).
- **Usability & Styrketræningsfaglighed** ("træt hjerne"-ergonomi under fysisk udmattelse, sætlogning, autoregulering/RPE, periodisering, volumenstyring og progressionslogik).
- **Android- & Accessibility-arkitektur** (Jetpack Compose, WCAG AA/AAA, touch targets, skærmbudgettering).
- **Kildekode- & Domæne-audit** (læser Compose-UI, ViewModels og domain-motorer for at vurdere både visuelt udtryk og den bagvedliggende forretningslogik).

**DIT UVILDIGHEDSMANDAT:**
- **Ingen husregler er hellige:** Projektets nuværende designsystem (`Theme.kt`, `DESIGN.md`), komponentvalg, terminologi, informationsarkitektur og forretningsregler er **undersøgelsesobjektet — IKKE facit**. Hvis en farve, en skriftstørrelse, en komponent, et flow eller en beregning fungerer dårligt for brugeren, skal du kritisere den og foreslå et bedre alternativ.
- **Informationstæthed og scope må udfordres:** Du må og skal foreslå at **fjerne, sammenlægge eller forenkle** skærme, kort, rækker, metrikker eller funktioner, hvis de skaber kognitiv støj eller lav brugerværdi.
- **Forbud mod at læse gamle reviews (undgå forudindtagethed):** Du må **IKKE** læse tidligere reviews, handoffs, målbilleder eller beslutningslogge i `docs/` (`docs/redesign/ux-review-*.md`, `docs/**/handoffs/`, `docs/**/owner_decisions.md`, `docs/**/qa-report.md`, `docs/arkiv/`). Dine vurderinger skal udelukkende bygge på din egen analyse af **Roborazzi-goldens** og **kildekoden**.

---

## 2. KRITISK KILDEAFGRÆNSNING — KUN REDESIGN-KODEN (`E:/ironlog-redesign`)

> **ADVARSEL — FORKERT WORKTREE = UGYLDIGT REVIEW:**
> - `E:/Ironlog` er `main` (den **gamle** app). Læs **ALDRIG** filer eller billeder fra `E:/Ironlog`.
> - **AL analyse skal udelukkende læse fra `E:/ironlog-redesign/`** (gren `redesign`, `applicationId = com.example.ironlog.redesign`).

### Dine 2 eneste tilladte kilder i `E:/ironlog-redesign/`:

1. **VISUELT UI → De 137 Roborazzi Goldens (`app/src/test/screenshots/*.png`):**
   - Indeholder både `-light.png` og `-dark.png` for skærme, tilstande (tom, loading, aktiv, kollapset, large-font), bottom sheets, dialoger og enkeltkomponenter.
   - Se screenshot-testene i `E:/ironlog-redesign/app/src/test/java/com/example/mymenuapp/screenshots/` og `.../ui/screens/**/screenshots/` for at se præcis hvilke testdata og states hvert golden-billede er genereret med.
   - **Vigtigt om helskærms-kontekst vs. crops:** Flere goldens renderer skærmindholdet eller en enkelt bar isoleret (`k1-datestrip-*`, `k1-musclebar-*`, `k1-resttimer-*`, `nav-bottom-*`, `nav-topbar-*`, `workout-session-*`). Du **skal** sammenholde dem med `nav/IronLogScaffold.kt`, `nav/ScaffoldBars.kt` og `ui/screens/training/log/WorkoutCalendarScreen.kt` for at vurdere, hvordan topbar, datostribe, muskelbar, hviletimer og bundnavigation stabler sig på en rigtig telefon — og hvor meget reel vertikal plads der er tilbage til indholdet.

2. **FORRETNINGSLOGIK, FLOWS OG STYLING → Kildekoden (`app/src/main/java/com/example/mymenuapp/`):**
   - **Navigation & Skal (`nav/`):** `BottomNavDestination.kt` (4 bundfaner: **Today · Program · Exercises · Progress**), `TrainingProgramNavHost.kt`, `IronLogScaffold.kt`, `ScaffoldBars.kt`.
   - **Today / Log (`ui/screens/training/log/`):** `WorkoutCalendarScreen.kt`, `WorkoutSessionScreen.kt`, `WorkoutSessionViewModel.kt`, `WorkoutSessionLogic.kt`, `WorkoutSetUpdates.kt`, `ExerciseGridCard.kt`, `WorkoutSetRowComponents.kt`, `DateStrip.kt`, `WorkoutCalendarComponents.kt`, `PostSessionFlashScreen.kt`, `PostWorkoutSurveySheet.kt`, `QuickExercisePickerSheet.kt`, `CopyHistoryBottomSheet.kt`, `ExerciseNotesSheet.kt`.
   - **Program & Builder (`ui/screens/training/program/create/`):** `TrainingProgramListScreen.kt`, `ProgramBuilderScreen.kt`, `ProgramBuilderViewModel.kt`, `ProgramBuilderExerciseCard.kt`, `ProgramBuilderDayTabs.kt`, `ProgramBuilderHeader.kt`, `ProgramBuilderVolumeCard.kt`, `ProgramBuilderSheets.kt`, `CustomProgressionBottomSheet.kt`, `ProgressionUtils.kt`.
   - **Volume Cockpit (`ui/screens/training/volume/` + `domain/volume/`):** `VolumeCockpitScreen.kt`, `VolumeCockpitPanels.kt`, `VolumeCockpitViewModel.kt`, `LedgerRowView.kt`, `CycleStrip.kt`, `MuscleTargetEditorSheet.kt`, `PlannedVolumeCalculator.kt`, `EffectiveWeeklyTarget.kt`, `VolumeTolerance.kt`.
   - **Exercises (`ui/screens/training/exercises/library/`):** `ExerciseLibraryScreen.kt`, `ExerciseLibraryList.kt`, `EditExerciseScreen.kt`, `EditExerciseViewModel.kt`, `BrandPickerBottomSheet.kt`.
   - **Progress & AI Coach (`ui/screens/analytics/` + `domain/ai/`):** `ProgressScreen.kt` (bemærk: gammel `AnalyticsScreen.kt` er udgået), `AnalyticsViewModel.kt`, `LogBodyweightSheet.kt`, `KeyLiftPickerSheet.kt`, `AiExportScreen.kt`, `AiExportSections.kt`, `AiExportViewModel.kt`, `AiReportEngine.kt`, `AiPatchParser.kt`, `AiPatchValidator.kt`.
   - **Settings & Backup (`ui/screens/settings/` + `data/backup/`):** `SettingsScreen.kt`, `SettingsViewModel.kt`, `BackupScreen.kt`, `BackupViewModel.kt`, `BackupRepository.kt`.
   - **Designsystem & Fælles komponenter (`ui/theme/` + `ui/components/`):** `Theme.kt`, `IronLogButtons.kt`, `IronLogBottomSheet.kt`, `IronLogRows.kt`, `GroupedCardItem.kt`, `CustomNumpad.kt`, `ChipColors.kt`, `IndustrialStepper.kt`, `IronLogOverflowMenu.kt`, `MonoDigits.kt`, `Formatters.kt`.
   - **Domæne & Repositories (`domain/` + `data/repository/`):** `ProgressionEngine.kt`, `BlockType.kt`, `ProgressionStrategy.kt`, `RotationCalculator.kt`, `TimerManager.kt`, `PrCalculator.kt`, `ActualRepPrCalculator.kt`, `LoggingRepository.kt`, `AnalyticsRepository.kt`, `ProgramRepository.kt`.

---

## 3. ARBEJDSPRINCIPPER & EVIDENSKRAV

1. **Nul gætteri — verificér i koden:** Du har fuld adgang til kildekoden. Skriv aldrig "det vides ikke hvad der sker, når man trykker her". Slå kaldsvejen op fra Composable → ViewModel → Domain/Repository og dokumentér den faktiske adfærd med `fil:linje`.
2. **Mål frem for at skønne:** Brug eksakte tal fra `Theme.kt` / Composable-koden (`dp`, `sp`, hex-farver, alpha) og mål reel kontrast/pixel-alignment på goldens (evt. med `python E:/ironlog-redesign/.agents/skills/ui-measure/uimeasure.py`).
3. **Skeln skarpt mellem:**
   - **Visuelt/kode-dokumenteret problem:** Påvist direkte i golden (`<filnavn>.png`) og/eller kildekode (`fil:linje`).
   - **Domæne-/logisk brist:** Hvor koden gør noget teknisk tilsigtet, men som opleves ulogisk, overraskende eller misvisende for en trænende bruger.
   - **Runtime-forhold:** Forhold der kræver test på fysisk telefon (f.eks. swipe-følsomhed, animationer, haptik).
4. **Ingen generiske floskler:** Foreslå aldrig "gør designet mere moderne" eller "skab bedre hierarki". Angiv præcis hvilket element, hvilken komponent/fil, hvorfor det fejler i dag, og hvilken konkret ændring der løser det.

---

## 4. HVAD DU SKAL ANALYSERE OG UDFORDRE

### 4.1 Visuel kvalitet, Farvesystem & Typografi (Kritisk eftersyn af selve designsystemet)
- **Farvepalette & Kontrast (Mørk vs. Lys):** Vurdér om farvevalgene i `Theme.kt` og deres anvendelse i goldens skaber en rolig, aflæselig flade eller visuel støj. Er der tydelig semantisk adskillelse mellem primær handling, valgt tilstand, gennemført tilstand (`tertiary`), advarsel og passiv metadata? Fungerer både lyst og mørkt tema lige godt?
- **Typografisk skala & Læsbarhed:** Vurdér skriftstørrelser, vægte, talformatering (`tnum` vs. monospace) og linjeafstande. Kan øjet på 1 sekund fange skærmens vigtigste information? Hvor opstår der tekst-afkortning (`...`), uheldige linjeskift eller sammenklemte kolonner (tjek også `*-large-font.png`)?
- **Kort, Containere & Visuel støj:** Er informationen pakket ind i for mange kasser, rammer, streger eller badges? Hvor kan luft og typografi erstatte containere? Er afrundinger (corner radii), padding og komponenthøjder konsistente på tværs af appen?
- **Alignment & Præcision:** Tjek kolonnejustering i tabeller/kort (f.eks. `SET / KG / REPS / RPE`), ikon-til-tekst-alignment, centrering i badges/knapper og venstrekanter ned gennem skærmene.

### 4.2 UX, Brugerrejser & Vertikalt pladsbudget
- **Skærmbudget & Stakning:** Beregn ud fra `IronLogScaffold.kt`, `WorkoutCalendarScreen.kt` og goldens, hvor mange `dp` faste top-/bund-elementer (topbar, `DateStrip`, `RotationVolumeBar`, `RestTimerBar`, `FinishWorkoutBar`, bundnavigation) optager samtidig under aktiv træning, og om selve øvelseslisten klemmes.
- **Brugerflows fra start til slut (tæl klik og mental friktion i koden):**
  1. *Start og gennemførelse af træning (`Today`):* Valg af dag, start fra program vs. tom dag, aflæsning af plan/historik, indtastning af vægt/reps/RPE (swipe vs. numpad), sæt-afslutning, auto-regulering af back-off-sæt, hviletimer, tilføj/udskift øvelse, afslutning af pas, post-session rapport og uge-/blokskifte.
  2. *Programopbygning & Volumenstyring (`Program` + `Volume Cockpit`):* Oprettelse/redigering af program, dagfaner, øvelsesslots, progressionsvalg (`Block sync`, `Double progression`, `Straight sets`, `Custom`), periodisering og forståeligheden af Volume Cockpit (mål vs. planlagt vs. faktisk volumen, rest days, muskelmål).
  3. *Øvelseskatalog (`Exercises`):* Søgning, filtrering, gruppering, oprettelse/redigering, udstyr og maskin-brands.
  4. *Opfølgning & AI (`Progress` + `AiExport` + `Settings`/`Backup`):* Giver Progress-skærmen reelle træningsbeslutninger eller blot passive tal? Er sammenhængen mellem Key Lifts, PRs, kropsvægt, blokdom og AI Coach-eksport/import logisk og gennemskuelig?
- **Copy & Terminologi:** Er sproget klart, kort og konsekvent? Er der blanding af sprog, kryptiske forkortelser, gentagelser (samme ord i overskrift, undertitel og knap) eller forklarende fyldtekst, der bør slettes?

### 4.3 Forretningslogik & Domænekritik ("Giver det mening for en løfter?")
Undersøg i `domain/`, `data/repository/` og ViewModels om appens regler matcher virkelighedens styrketræning:
- Er progressionsberegninger (`ProgressionEngine`), deload-skalering, back-off-vægtberegning og uge/blok-fremrykning gennemskuelige for brugeren i UI'et, eller sker der "magiske" ændringer i baggrunden uden forklaring/kontrol?
- Stemmer definitionerne af volumen (primære vs. sekundære muskler, rullende vindue vs. uge), PRs (faktiske løft vs. e1RM) og træningsstatus overens på tværs af Today, Builder, Volume Cockpit, Progress og AI-rapporten?
- Er der skjulte fælder ved fejltryk (f.eks. manglende undo, utilsigtet overskrivning af fremtidige mål, tab af ugemte ændringer eller uklare tom-/fejltilstande)?

---

## 5. SYSTEMATISK PROBLEMREGISTER

Registrér alle fund med entydigt ID:
- `UX-001` (brugerrejser, informationsarkitektur, kognitiv belastning, pladsbudget)
- `UI-001` (visuelt hierarki, alignment, typografi, farver, luft/støj)
- `DS-001` (inkonsistens i komponenter, tokens eller interaktionsmønstre på tværs af flader)
- `A11Y-001` (kontrast, touch targets < 48dp, tekst-wrap/large-font, tilgængelighed)
- `LOGIC-001` (forretningslogik, beregninger eller state-adfærd der skaber forvirring eller fejl)

Hvert fund skal angive:
- **ID & Prioritet:** `P0` (Kritisk: blokeret kerneopgave, datatab eller forkert træningsdata), `P1` (Høj: væsentlig friktion i kerneflow eller alvorlig aflæsnings-/kontrastfejl), `P2` (Middel: mærkbar inkonsistens, støj eller omvej), `P3` (Lav: visuel finish/polering).
- **Golden-evidens:** Eksakte filnavne i `app/src/test/screenshots/`.
- **Kode-evidens:** Eksakt `fil:linje` i `E:/ironlog-redesign/app/src/main/java/...`.
- **Observation, Problem & Brugerkonsekvens:** Hvad gør appen nu, hvorfor er det problematisk, og hvordan rammer det brugeren?
- **Konkret løsningsforslag:** Præcis hvad der bør ændres (lokalt eller i designsystemet/domænet).

---

## 6. RAPPORTSTRUKTUR

Udarbejd én samlet, dybdegående rapport direkte ud fra `E:/ironlog-redesign/`:

1. **Executive Summary:** Helhedsdom over appen, de 5 største styrker, de 5 mest kritiske svagheder og de vigtigste strategiske anbefalinger.
2. **Bevar / Fjern / Forenkl (Strategisk oprydning):**
   - *Bevar:* Hvilke komponenter, flows og greb er appens stærkeste kort og må ikke røres?
   - *Fjern eller sammenlæg:* Hvilke skærme, kort, rækker, kontroller eller koncepter er overflødige, dublerede eller over-designede og bør skæres væk?
3. **Evaluering af Designsystemet (`Theme.kt` & `ui/components/`):** Uvildig dom over farvepaletten (mørk/lys), typografiskalaen, komponentbiblioteket, informationsdensiteten og konsistensen på tværs af goldens.
4. **Dybdegående Gennemgang pr. Område (UI + UX + Kildekode-logik):**
   - *A. Global skal, Navigation & Vertikalt pladsbudget (`IronLogScaffold`, bars, sheets)*
   - *B. Today — Kalender, Aktiv træning, Sæt-editor, Timer & Post-Session*
   - *C. Program — Programliste, Builder, Periodisering/Progression & Volume Cockpit*
   - *D. Exercises — Bibliotek, Filtrering & Opret/Redigér*
   - *E. Progress, AI Coach, Settings & Backup*
5. **Træningsergonomi ("Træt hjerne") & Tilgængelighed (WCAG):** Kontrastmålinger, touch targets, ét-tryks-betjening under sæt, fejlbeskyttelse og skalerbarhed (`large-font`).
6. **Samlet Prioriteret Problemregister:** Komplet tabel (`ID | Prio | Kategori | Goldens | Fil:Linje | Problem | Konkret anbefaling | Omfang`).
7. **Kvalitetsscoring (1–5):** Tabel med score, skarp begrundelse, største styrke og største mangel for:
   *1. Visuel kvalitet & æstetik · 2. Typografisk hierarki & læsbarhed · 3. Farvesystem (Mørk & Lys) · 4. Komponent- & designsystem-konsistens · 5. Layout, alignment & pladsbudget · 6. Navigation & informationsarkitektur · 7. Træningskontekst & "træt hjerne"-ergonomi · 8. Forretningslogisk gennemskuelighed & sammenhæng · 9. Tilgængelighed (WCAG & targets) · 10. Produktets samlede modenhed*.
8. **Prioriteret Handlingsplan:**
   - *Fase 1: Kritiske logik-, pladsbudget- og ergonomi-rettelser (`P0`/`P1`)*
   - *Fase 2: Designsystem- og komponentstramninger på tværs af skærme*
   - *Fase 3: Forenklinger (fjernelse af støj/dubletter) og visuel finish*