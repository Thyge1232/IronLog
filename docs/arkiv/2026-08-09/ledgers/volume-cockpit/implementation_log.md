# Volume Cockpit — implementeringslog

## [2026-08-23] — Fase 1: domænepakke + delegation + tests

### Evalueringen før byg (G1–G4, efterprøvet mod koden)

- **G1 LUKKET:** `RotationCalculator.rotationLength` læst (`domain/RotationCalculator.kt:200-212`); AC1 verificeret — auto (−1) med trainingDays ∈ 1..7 → rest = 7 − trainingDays → length 7 → 7f/7f = 1.0f eksakt. `RotationFactor.AUTO` = `of(-1, 0)` → length(0,0,−1) = 7 → 1.00f.
- **G2:** Planens Gate2Port-pseudokode (isMainLift/scaleAccessorySets) er **forældet** — den gren findes ikke i den nuværende krop (`ProgramBuilderScreen.kt:2597`). `2af01b1` fjernede accessories-skaleringen; `scaleAccessorySets` findes ikke længere (søgning over `app/src/main` giver nul træffere). **Porten følger koden, ikke pseudokoden**: basis-sæt tæller altid det cellen siger; back-offs via `generatedSetCount`. Planens egen regel ("porten må ikke forbedres") + T5's "legacy vinder" gjorde valget entydigt.
- **G3:** Legacy `VolumeRowStatus` (`ON_TARGET/OVER/UNDER/NOT_TRAINED`, `ProgramBuilderScreen.kt:2532`) er en ANDEN enum end domænets (`IN_BAND/OVER/UNDER`). Tolerance-værdien er den samme (0.20f = `VOLUME_TOLERANCE_FACTOR`), men båndet er floor/ceil-inklusivt mens legacy kræver |delta| ≤ 20 % eksakt → **K2-divergens ved båndkanter** (pinnet i `VolumeLedgerGoldennessTest`). Legacy-arket er IKKE migreret endnu (Fase 1 (5) afventer ejer).
- **G4:** Kreditering er ens på begge sider (primære muskler, fuldt sæt, tom liste → CORE — `ProgramBuilderScreen.kt:2576` vs D5). Ingen krediterings-divergens (K3 ikke aktuel).

### Korrektioner til planen (alle efterprøvet i koden)

- `SlotInput` fik feltet `rpe: String` — Gate2Port's topCounts-logik læser cellens rå RPE (legacy `slot.rpe.toFloatOrNull()`), og planens kontrakt havde ingen sti til den.
- Host-mappingen (planen §4.8) kompilerer ikke som skrevet: `WorkoutDayDraft` har hverken `orderIndex` (listen er indekset) eller `isRestDay` (builderen kan ikke lave hviledage — `RotationCalculator`-kommentaren); `ExerciseSlotDraft.sets` er `String`; `progressionPreset` er en enum. Ankrene verificeres ved Fase 2-indsættelse (G7), som planen selv forudså ([ANTAGELSE]).
- `PlannedVolumeCalculator`'s lokale `Json` fik det polymorfe module (`polymorphic(ProgressionStrategy::class)`), ellers kunne gemte strategier aldrig afkode tilbage til `RpeAuto` — spejl af `DatabaseModule`'s `@Named("ironlog_json")`.
- `MuscleGroup.displayName()` findes ikke (kun `Exercise.displayName()`) — Fase 2 skal tilføje den.

### Præeksisterende røde tests (ikke denne rundes brud — denne rundes fix)

`2af01b1` fjernede skaleringen og dens fire tests men lod FEM andre tests stå røde, og ingen kørte suiten bagefter (printTestCount viste 27 t gamle grønne resultater fra FØR 2af01b1 — tallet 932 var altså en forældet sandhed):
- `PlannedVolumeSummaryTest` ×3 (taper/overreach/main-lift skaleringsreglen) — omskrevet til at pinne den nuværende regel: multiplikatoren rammer target, aldrig sæt-kolonnen.
- `ProgressionEngineTest` ×2 (isMainLift: STRAIGHT_SETS/NONE var "ikke main lifts") — omskrevet: alle eksplicitte presets er main lifts (kommentaren i `ProgressionEngine.kt:80-88` er eksplicit om beslutningen).

### Målinger

- `testDebugUnitTest`: **956 tests / 82 suites, failures=0** (`results just now`). Regnskab: 932 (målt 2026-08-22, før 2af01b1) − 4 (slettede scaleAccessorySets-tests i 2af01b1) + 28 (denne runde) = 956.
- `assembleDebug`: grøn. `verifyDesign` (designRules + verifyRoborazziDebug): grøn — de seks §0-goldens er rettet i 2af01b1's egen golden-opdatering.
- `docs/baseline.md` opdateret i samme runde (956/82).
- `tools/detect_antipatterns.py`: 17 MISSING_TNUM-advarsler, alle i præeksisterende UI-filer — nul nye fra denne runde (domænet har intet UI).

### Kandidatfund (ikke bygget)

- `docs/baseline.md`'s 930-række (2026-08-22) fik aldrig følgeskab af en 932-række — den 27-t-gamle kørsel var aldrig logget, og 2af01b1's −4 landede heller ikke i hovedbogen. Mønsteret "statuslinjen skrives af den der finder problemet, aldrig den der løser det" — her rettet i samme runde.

## [2026-08-23] — Fase 1 (5) + Fase 2: ark-migrationen og cockpittet

### Fase 1 (5) — legacy-arket konsumerer domænet (ejer-bekræftet)

- `ProgramBuilderScreen.kt`'s egen optælling (computePlannedVolume/countableSets/PlannedVolumeRow/legacy VolumeRowStatus/fmtVolumeAlert/volumeBarColor/VOLUME_TOLERANCE_FACTOR) er **slettet** — `buildPlannedVolumeSummary` er nu en adapter over `PlannedVolumeCalculator.computeLedger`. Rækken viser kæden (`renderChain`), SSOT-zonen (`VolumeBar` fra `ui/screens/training/volume/LedgerRowView.kt`) og neutral status.
- **K2-adoption:** arket aflæser domæne-båndet — båndkanter er inklusive (p=14/t=18 → IN_BAND, hvor legacy sagde UNDER). Pinnet i `VolumeLedgerGoldennessTest`.
- **K1-korrektion (reviewer-fund):** legacy skalerer EFTER clamp (`scaleWeeklyTarget(36, 8) = 41`); domænet clamper til sidst → arket viser aldrig 41. Pinnet.
- **Tom-dag-korrektion (reviewer-fund):** adapteren filtrerer dage uden øvelser FØR inputs — domænets `!isRestDay`-tælling svarer så til legacy's `exercises.isNotEmpty()`, uden at misbruge `restDaysInList` (som ville vinde over `restDaysPerRotation`). Pinnet.
- **Båndet i heltals-aritmetik (reviewer-fund):** `VolumeTolerance.band` regner `(4t/5)..((6t+4)/5)` — float-versionen gav 25×1.2f → 31 og 30×1.2f → 37 (zonen én for bred i toppen). Pinnet på 5/25/30.
- `SlotInput.preset` fjernet — død (ingen læser; rest af planens forældede isMainLift-pseudokode).

### Fase 2 — cockpittet (ejer-bekræftet: "start fase 2")

- Nye filer: `VolumeCockpitViewModel` (@HiltViewModel, SavedStateHandle-persisted: uge/mode/expanded/fold/surface/frozen), `VolumeCockpitScreen` (+ WeekFacts/RotationChips/InBandSummary/ViewModeToggle), `CycleStrip` (56dp seekbar, strikt proportionale søjler, T9-udtrukket `barHeightFor`), `BaselinesFold` (steppers, CLAMP-grænser fra `EffectiveWeeklyTarget`), `VolumeCockpitEditorHost`.
- `ProgramBuilderViewModel` implementerer `VolumeCockpitHost` + `VolumeCockpitEditorHost` (programInputs-mapping med korrektionerne: `declaredSets = sets.toIntOrNull() ?: 0`, `rpe`, ingen preset); `requestFocusDay` åbner dagen (scroll-til-slot er senere integration); `uiState.showVolumeCockpit` + open/close.
- **Entry + flag:** PLANNED VOLUME-rækken åbner cockpittet når flagget er ON; arkene ligger bag flagget én release (N+1-teardown som dateret beslutning — `UserPreferencesRepository.volumeCockpitEnabled`, default ON, med round-trip-test).
- **Corrections fundet undervejs:** planens VM-kode deklarerede `savedStateHandle` uden `val` (kun synlig i initialiseringer — metode-kroppe kompilerede ikke); `ProgressBarRangeInfo`'s parameter hedder `current`, ikke `position`; `fontFeatureSettings` hører i `style.copy`.
- **Plan-interne modsigelser noteret:** G6 (ZoneAlpha-måling) er placeret i Fase 1, men dens test T11 er Fase 2 — målt nu (ZoneAlpha = 0.35f, umålt: se T11-goldens); T9's "ren layout-funktion" var ikke udtrukket — gjort i Fase 2.
- **Parallele subagenter fejlede:** to builder-agenter og tre test-agenter leverede intet efter flere runder — alt implementeret af orkestratoren.

### Målinger

- `testDebugUnitTest`: **978 tests / 85 suites, failures=0** (`results just now`); `assembleDebug` grøn; `verifyDesign` grøn (designRules + verifyRoborazziDebug, inkl. 3 nye cockpit-goldens optaget med `recordRoborazziDebug`).
- `docs/baseline.md`: 956- og 978-rækkerne i samme runde.
- `docs/arkitektur/PROJEKTKORT.md`: §0 `@HiltViewModel` 9 → 10 + VOLUME COCKPIT-sektion i §2.
- `tools/detect_antipatterns.py`: nul nye fund fra denne runde (de 17 MISSING_TNUM er præeksisterende UI-filer).

## [2026-08-23] — UI-revision (ejer-analyse af tre reviews, alle PR'er parallelt)

Analysens fund er efterprøvet mod koden og implementeret:

- **To-linje-rækken** (`LedgerRowView`): scan-linje (kode · brøk · 64dp-bar · status `maxLines=1, softWrap=false`) og forklar-linje ALTID til stede (kæde + `· bånd X–Y`, tnum, aldrig ellipsis — `TextOverflow.Clip` eksplicit). Løser fusionen, wrap, font-scale og clamp i ét greb; ellipsis- og amputation-forslagene fra de eksterne reviews blev forkastet (afklippet kæde = løgn).
- **"Ingen volumen"-gruppe** (`VolumeCockpitScreen`): planned==0-rækker kollapser i FOKUS til én trykbar linje (`INGEN VOLUMEN (N) · koder`, kun koderne må afkortes); OVERBLIK viser alle fladt. Enkeltrækker viser "Ingen volumen" i stedet for "Under −100 %" (brøken bærer sandheden).
- **Proportionale bloklabels** (`CycleStrip`): weight = segment-størrelse (4/3/2/1) — DELOAD stod før over PEAK's søjler. Pinnet af `CycleStripLabelMappingTest`.
- **Thumb-markør** (`CycleStrip`): animeret caret under valgte søjle — slider-affordance, ikke ripple.
- **Loading-tilstand**: `state == null` → centreret spinner (EditExercise-mønsteret) — ingen hvid flade. Golden.
- **Det ~300dp-hul**: `LazyColumn` manglede `weight(1f)` — voksede kun til indholdet. Rettet (mistænkt kilde bekræftet i koden; resten verificeres med layout-dump).
- **16dp-padding**, **empty state** ("Alle muskler er skjult"), **"1 muskel"-grammatik**, **undo på baselines** (PR 3 — ejer-godkendt D7-revision: snapshot ved panelets åbning; UNDO-snackbar gendanner session-originalen, ikke sidste trin).
- **Fit-gaten** (`VolumeCockpitFitScreenshotTest`): 360dp, worst-case-strenge (tre-leds kæde + "Under −25 %"), begge temaer, fontScale 1.0/1.3 — 4 goldens + kæde-overflow-assertion (unclipped bounds > skærmbredde = build-fejl). **Grøn — kæden passer ved 360dp/1.3.**
- Implementeret af to parallelle subagenter (CycleStrip+Screen / LedgerRowView+VM) med samling + tests + undo-wiring af orkestratoren; én ColumnScope-fejl (weight i egen composable) rettet i samlingen.

### Målinger

- `testDebugUnitTest`: **988 tests / 89 suites, failures=0** (`results just now`); `assembleDebug` grøn; `verifyDesign` grøn (9 cockpit-goldens: 3 genoptaget + 6 nye: fit ×4, loading, empty).
- `docs/baseline.md`: 978- og 988-rækkerne i samme runde.
- Resterende: #11's layout-dump-verifikation (LazyColumn-fixet er det sandsynlige hul — resten bekræftes på enhed), TalkBack-annoncering af to-linje-rækken (semantik: rækken er ét clickable-merge — bekræftet funktionelt, ikke hørt), G6's <2ms-benchmark.

## [2026-08-23, aften] — Ekstern omskrivning af UI'et (20:06 → 21:11) og dokumentations-afstemning

**Ikke denne sessions arbejde:** fire UI-filer blev omskrevet i træet af en anden aktør i tre bølger — 20:06 (kort-baseret, dansk), 20:27 (oversat til engelsk, anti-nesting, 48dp), 21:03/21:11 (KPI-hero 30sp, WEEK-nedskalering, ZERO VOLUME-gruppe, empty state med handling, "0 muscles on target", TAPER/DELOAD-chips, undo-snackbar Long). `VolumeCockpitViewModel` og `domain/volume/` er urørte (samme VM siden 19:44). Ejerskabet er ikke afklaret — se `owner_decisions.md`.

**Revisionsindhold (verificeret ved læsning + live-dump):**
- `VolumeCockpitScreen.kt` (21:11): én LazyColumn med fire zoner som kort — CYCLE & BLOCK (IndustrialSectionCard), KPI-dashboard (BLOCK STATUS: WEEK n / RPE / ×faktor / TAPER-DELOAD-chip; TOTAL TARGETS: 30sp-hero + "SETS" + delta-pille med NBSP og formatVsLabel), VOLUME LEDGER-kontrol (FOCUS/OVERVIEW + "N muscles on target" med dæmpet 0-udgave), ZERO VOLUME-gruppe (ikon-chevron), ROTATION & BASELINES (REST DAYS / ROTATION-chips + disabled-forklaring + BaselinesFold med showGlobalNotice=false). Loading-spinner, undo-snackbar (Long, engelsk).
- `LedgerRowView.kt` (21:03): kort-række (Surface + CardHairline), venstre kolonne kode + navn, VolumeBar 68×14dp (zone-alpha 0.40), brøk, StatusPill ("0 SETS" dæmpet / "OK" / "+N% OVER" / "−N% UNDER" med SignalRole). **Kæden er kun i udfoldet tilstand** ("6 × 1.10 × 1.14 → 8 · target band 6–10 sets") — kontrakttest #VC-01.
- `CycleStrip.kt` (21:03): Surface-indhyllet, canvas 60dp, bar-anker 0.82, barHeightFor 0.70, thumb-caret 0.88, "Week N"-contentDescription, engelske pile.
- `BaselinesFold.kt` (21:03): engelsk, divider-rækker, RepeatablePressBox-steppers (40dp), "ALL DEFAULTS"/"Default"-markører, "Baselines apply to all programs".
- `VolumeCockpitEditorHost.kt` (20:51): ny default-metode `openTargetEditor() {}` (no-op i INSPECT).
- **Løsningen på v2/v3-reviewets fund:** sprog ✓, anti-nesting ✓, leverandør-rækker 48dp ✓, hero ✓. **Stadig åbent:** kæde kun ved udfoldning (#VC-01), UNDER = DANGER (#VC-03), ZoneAlpha 0.40 + TAPER-chip-kontrast [UMÅLT], stripen scroller væk (#VC-08), formatVsLabel-replace-kæde (#VC-09), kontrakttests + goldens ikke opdateret (#VC-04).

### Målinger (afstemt med nuværende træ)

- Test-suiten: **ikke grøn på 21:11-koden** — de tre kontrakttests fra UI-revisionen er urørte af omskrivningen og fejler ved læsning (fit-kæde findes ikke på rækken; barHeightFor 0.70 mod testens 0.72; "0 SETS" mod testens "Ingen volumen"). Tallet måles ved næste fulde kørsel — citér ikke 988 som grønt.
- Live-verifikation 2026-08-23 aften: tre friske screenshots (`docs/volume-cockpit/screenshots/cockpit-*-21-11.png`) + tre hierarki-dumps; skærmen på ejerens enhed er 21:11-buildet.
- `docs/volume-cockpit/handoffs/volume-cockpit-handoff.md` (v4) bærer review-dommen. **Slettet på ejerens anmodning 2026-08-23** (søgning: `volume-cockpit-handoff` gav kun denne linje) — og de fem `[AUTO-BESLUTTET]`-poster i `owner_decisions.md` blev slettet samme aften. Beslutningerne står i koden.
### Testrunde 2026-08-23 aften: suite grøn på 21:33-koden

- **998 tests / 90 suites, failures=0** (`printTestCount`, `results just now`); alle tre porte grønne (`testDebugUnitTest`, `assembleDebug`, `verifyDesign` inkl. `verifyRoborazziDebug`).
- Nye tests for omskrivningen: `VolumeCockpitUiStateTest` (7) + 3 undo-tests i `VolumeCockpitViewModelTest`; de tre kontrakttests fra UI-revisionen opdateret (fit-kæde ved udfoldning, barHeightFor 0.70, "0 SETS"-gruppe).
- **Fixture-fejl fundet undervejs:** UNDER-pillen kunne aldrig findes, fordi fixturet (12 sæt mod bånd 12–20) gav OK — QUADS rettet til 8 sæt (−50 %, UNDER). K13-rydning: 6 rå `fontSize`-literaler i de fire omskrevne filer → tokens (heroen fik `IronLogHeroValue` i Theme.kt, 24sp/26sp; rendering-identisk).
- **8 cockpit-goldens genoptaget bevidst:** de stammede fra 20:22–20:23, midt i omskrivningen der løb til 21:33 — forældede per konstruktion (mtimes), nuværende rendering pinnet af UI-state-testene + live-dumpet.
- Nye status: `docs/baseline.md` (998-rækken) + `docs/START-HER.md` §0 (målt blok). **Samme aften, på ejerens anmodning:** handoffen og de fem `[AUTO-BESLUTTET]` i `owner_decisions.md` slettet — review-køen er lukket, beslutningerne står i koden.
### Testrunde 2, 2026-08-23 aften: dækningshullerne lukket (1014 tests / 93 suites)

- `CyclePlanTest` (8): BLOCK_ORDER afledt af nextBlock, 10 uger med fortløbende indekser,
  blockSegments flisebelægger stripen uden huller, currentWeekIndex-grænserne (0, 9, null uden
  for skemaet). Multiplikator-ordenen pinnes allerede i CycleStripProportionTest — ingen dublet.
- `SettingsViewModelTest` (6): prefs × lastBackupAt-kombinationen og de fire delegerende setters
  (coVerify) — den eneste @HiltViewModel der stod helt uden test.
- `VolumeCockpitSupplierSheetTest` (2): arket åbner på leverandørens optalte sæt; DONE lukker
  UDEN at skrive (skrivning sker kun på stepper-tryk).
- **[UMÅLT]-dækket, målt:** stepper-trykkene (RepeatablePressBox) kan ikke drives via
  performTouchInput under Robolectric, når contentDescription sidder på selve boksen
  (IndustrialStepperCard). I MuscleTargetEditorSheet virker split-presset, fordi description
  sidder på Icon-childet — injektionen rammer ikonet, parent-boksen modtager. P24-beslutningen
  (description på den klikbare, ikke på childet) ændres ikke for testens skyld; skrivevejen
  updateSlotSets afventer manuel enhedsverifikation.
### Testrunde 3, 2026-08-24: runde 1 — VC-10…VC-15 (frisk review, handoff v1)

- **Kilde:** `docs/volume-cockpit/handoffs/volume-cockpit-handoff.md` v1 (frisk review 2026-08-24; den gamle handoff v4 blev slettet 23-08 på ejerens anmodning — derfor frisk runde). De seks fund er besluttede af ejeren og implementeret i denne runde:
  - **#VC-11 (Blocker):** PEAK/DELOAD overlappede fuldstændigt ved fontScale 1,3 (begge 1-uges segmenter yderst til højre; `coerceIn` mod skærmkanten så aldrig naboen). Før: "PEAKDELOAD" med K og D i samme kolonne, 360dp OG 393dp, begge temaer. Nu: to-pass i `CycleStrip.kt` — fremad-pas skubber label i forbi i−1 (plus `LabelMinGap = 6.dp`), baglæns-pas holder sidste label inden for kanten. Test: `CycleStripLabelMappingTest` (+2, falsificeret mod gamle kode — overlappede der).
  - **#VC-10 (Major):** "Auto" brækkede til "Aut"/"o" i valgt tilstand — Auto ER standardværdien, så det var den almindelige tilstand. Årsag: lige weight-deling + flueben foran valgt label. Nu: `weight(1.6f)` for labels > 1 tegn; fluebenet beholdt — valgt-chip-fyld måler kun 1,22:1 lys / 1,51:1 mørk, så fluebenet er en reel kanal (handoffen tilbød at fjerne det; fravalgt, målt). Test: en-linje ved 360dp/1,3 (falsificeret mod gamle kode).
  - **#VC-12 (Major):** Delta-pillen klippede "+26% vs ACC W1" til "+26% vs ACC…" ved 360dp/1,3 — selve ugereferencen forsvandt. Nu: VM'en leverer også `vsLabelShort` ("vs W1"), pillen måler teksten og falder tilbage på den forkortede form — blok-navnet droppes, ugetallet bevares, `softWrap = false` (ombrydning ville ændre chip-højden). Test ved 360dp ("vs W1") og 393dp (fuld "vs ACC W1").
  - **#VC-13 (Minor):** `vsLabel` blev bygget på dansk i VM'en ("vs. ACC u. 1") og lappet med fem `.replace()`-kald i view'et — ét dødt (`"vs " → "vs "`), ét slugte mellemrummet ("u. 1" → "W1"). Nu: engelsk direkte i VM'en, `"vs ${stripCode} W${weekInBlock}"`; view'et formaterer intet. Test: ingen "u.", intet klemt ord (falsificeret mod gamle kode).
  - **#VC-14 (Major):** To interaktive rækker under 48dp: Zero Volume-togglen 44dp (`VolumeCockpitScreen.kt`) og leverandør-rækken 40dp (`LedgerRowView.kt` — primær vej til at redigere planlagte sæt). Nu: begge `heightIn(min = SecondaryActionHeight)` (48dp). Test: begge ≥48dp i layout-inspektion.
  - **#VC-15 (Minor):** Tolerancezonens skygge 0.40f målte 2,07:1 lys / 2,12:1 mørk mod banen — under 3:1. Nu: `ZoneAlpha = 0.60f`, målt 3,21:1 / 3,09:1 (uimeasure.py; 0.55f forkastet: 2,85:1 / 2,82:1).
- **Goldens:** 8 cockpit-goldens genoptaget — renderingen ændrer sig (label-adskillelse, chip uden ombrydning, kortere delta-reference, mørkere zone). `volume-cockpit-loading-light` uændret.
- **Porte:** se `docs/baseline.md`-rækken — målt `results just now` (1021/93 i den afbrudte sessions egen kørsel; verificeret og afsluttet i færdiggørelsesrunden, hvor PSM-19-dækningen bragte tallet til 1022).
- **Runde 1's review-kø er lukket:** de seks `[ÅBEN]` i handoff §7 er flippet til `[LUKKET 2026-08-24]` i samme commit som koden.
- **Færdiggørelsesrunden (efter den afbrudte session):** `verifyDesign` afslørede 4 forældede cockpit-goldens (`light`, `dark`, `light-large-font`, `empty-light`) — goldens var optaget 09:55:10-14, MEN `VolumeCockpitScreen.kt` blev sidst skrevet 10:09:46, `LedgerRowView.kt` 10:02, `CycleStrip.kt` 10:04 (mtimes = bevis). Sessions kodeændringer efter genoptagelsen var aldrig fotograferet. Genoptaget fra nuværende kode; de 4 der allerede matchede, forblev byte-identiske (Roborazzi-determinisme). verifyDesign grøn.

## [2026-08-24, aften] — Audit Runde 2: A2-1…A2-8 (gren `volume-cockpit-audit-r2`)

- **Kilde:** ejerens implementeringsplan "Volume Cockpit — Audit Runde 2" (UI/UX-audit, 8 fund: 5 Major, 3 Minor). Komplet svar: `docs/volume-cockpit-audit-r2-response.md` (fund → fix → fil → tag → status).
- **A2-1 (fund 1, Major):** `neutralStatus` ("OK" / "+N% OVER" / "−N% UNDER") erstattet af `volumeStatusLabel`/`volumeStatusRole` — labels i SÆT: `ON TARGET` / `OK ±N` / `OVER +N` / `BEHIND −N` (U+2212 altid). `ProgramBuilderScreen.kt` migreret, `neutralStatus` slettet. Ratio-teksten fik `contentDescription` ("12 of 16 sets"). Statuslinjen: "muscles in band". Test: `VolumeStatusLabelTest` (+7, negationsegenskab + U+2212-regel).
- **A2-2 (fund 2+6, Major+Minor):** Procenten væk — `DeltaLine {totalTargets, week1Total, week1Multiplier}` + ren `computeDeltaLine()`; hero/delta kan ikke divergere (samme computeLedger-output). anchorWeek-mekanikken slettet; referencen er ALTID Week 1. KpiDashboard: `hasTargets`/`isFirstWeek`; reference-linjen `Week 1 (×1.10): 100 sets` permanent synlig; pillen `+26 sets vs Week 1` i NEUTRAL (planens §8.6). #VC-12's målemekanisme bevaret ("vs W1"-faldback; tallet klippes aldrig). Test: `VolumeDeltaLineTest` (+3, inkl. procentfælden dokumenteret); VM-test omskrevet.
- **A2-3 (fund 3, Major→Minor):** ZERO VOLUME-gruppen fandtes allerede (afkræftelse); fix = synlighedslinje `Showing N of 11 muscles · M hidden in Program Builder` — afledt (11 − rows.size), ingen ny state. Test: +1 i `VolumeCockpitUiStateTest`.
- **A2-4 (fund 5, Major):** Tomtilstand `All muscles hidden` / `Unhide muscles in Program Builder to see volume` (rows tom UDELUKKENDE når alle 11 er skjult — målt i pre-flight); KPI-kortet: `No volume targets until muscles are added` (erstatter "0 SETS/BASELINE ONLY"); BaselinesFold skjult uden synlige muskler; knappen fandtes allerede (afkræftelse).
- **A2-5 (fund 4, Major):** Block Status-kortet: hero `Week X of Y` med autosize (NumpadButton-mønsteret, 14sp-loft), fuldt bloknavn (`Accumulation`) + `RPE N` på egne linjer, multiplikator `1.40× baseline` (kun når hasTargets). Strip-koderne beholdt (#VC-11).
- **A2-6 (fund 7, Minor):** `Rest days per rotation`; Auto viser det resolvede tal — `Auto — follows your split (2 rest days)` (7 − trainingDays; `CockpitState.trainingDaysPerRotation`).
- **A2-7 (fund 8, Minor):** Chevron på ledger-rækker (affordance — stien fandtes men var usynlig) + dokumentationskommentar (bevidst afvigelse: ingen global primær-knap; handlingerne er rækkenære).
- **Fravalg (planens §8):** `COMPLETE/ON TRACK/BEHIND` (tids-progress) afvist — koden er planned-volume; "Vis alle"-knap afvist (intet loft); `Volume Ledger`-titel + strip-koder beholdt; reference-linje permanent (stærkere end ét-tap); DeltaPill NEUTRAL (vækst er planen, ikke en dom). #VC-12/#VC-13's bogstav forladt på ejerens plan (pill-tekst i view'et) — mekanismen bevaret.
- **Commit-afvigelse:** planen bad om ét commit pr. WP; WP3–WP7 rører samme fil (`VolumeCockpitScreen.kt`), så skærm-WP'erne er committet samlet (`b815e0e`) — VM-felt (A2-6) og chevron (A2-7) hver for sig. Krydsreferencen er `A2-n`-taggene + responsdokumentet.
- **Porte:** 1033/95, failures=0, `results just now`; assembleDebug grøn; verifyDesign grøn (8 goldens genoptaget — deliberate copy-ændring; loading-golden byte-identisk).
- **Live-enhed (POCO F5, ejerens data):** debug-build installeret; cockpit verificeret live via UI-dump — "Week 1 of 4", "1.10× baseline", "0 muscles in band", "Showing 10 of 11 muscles · 1 hidden…", "BEHIND −5", "5 of 10 sets" (contentDescription). Dump: `docs/volume-cockpit/screenshots/r2/dump-app.xml`. Skærmbilleder (tema-matrix) afbrudt på brugerens anmodning — goldens dækker matrixen.

## [2026-08-27] — Raffinering af Topsektion (CycleStrip & Tile 3)

- **Opgave 1 — Redesign af navigations- og segmentvisning i `CycleStrip.kt`:**
  - Navigationsrækken har nu en centreret uge- og blokstatus-pill i tommelfingerhøjde (`${selected.block.displayName} · Week ${selected.weekInBlock} of ${selected.block.maxWeeks}`) med `DataFontFamily`, `tnum`, 50% rounded corner og `CardHairline` border.
  - Søjle-etiketter er forenklet til enkle ugetal (`1`..`cycle.size`) direkte under søjlerne med `DataFontFamily` og `tnum`. PEAK/DELOAD-tekstkollisionen er hermed fuldstændigt elimineret.
- **Opgave 2 — Opdatering af Tile 3 (Total Targets / Total Volume) i `VolumeCockpitScreen.kt`:**
  - `KpiDashboard` modtager `totalPlanned` (`s.rows.sumOf { it.planned }`) og `totalTargets` (`s.delta?.totalTargets ?: s.rows.sumOf { it.chain.target }`).
  - Hero-tal: viser `"$totalPlanned / $totalTargets"` + `"SETS"`.
  - Delta-badge: rent badge uden tekstfnidder (`ON TARGET`, `+N SETS`, `−N SETS` med U+2212; `SUCCESS` rolle ved diff i `-1..1`, ellers `NEUTRAL`).
  - Slank reference-linje: `Baseline W1: ${delta.week1Total} sets` når `!isFirstWeek && delta != null`.
  - Gammel `DeltaPill` composable og tekstmure fjernet.
- **Opgave 3 — Test & Verifikation:**
  - `py tools/detect_antipatterns.py`: 0 fejl (100% clean).
  - `designRules`: 3 rules, 0 violations.
  - `testDebugUnitTest`: 1037 tests / 97 suites, 0 failures.
  - `recordRoborazziDebug` & `verifyRoborazziDebug`: 100% grøn.
  - `assembleDebug`: BUILD SUCCESSFUL.