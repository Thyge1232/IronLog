# IronLog — Samlet Uvildigt Redesign-Grundlag (Spor 1 + 2 + 3)

- **Dato & Stand:** 2026-10-22 · `main` @ `1a26148` · 72 skærmtilstande optaget i lyst + mørkt tema (144 PNG + 144 XML-dumps @ `1080×2400`, `2,75 px/dp`).
- **Delrapporter på disk (`scratchpad/redesign/`):**
  - **Spor 1 (Produkt & SFRA-træningslogik):** `spor1-produkt.md`
  - **Spor 2 (System, Navigation & Dataflow):** `spor2-system.md`
  - **Spor 3a (72 skærmoptagelser):** `screens/index.md`
  - **Spor 3b — Log:** `spor3-log.md`
  - **Spor 3b — Programs, Builder & Volume Cockpit:** `spor3-program.md`
  - **Spor 3b — Analytics & AI Coach Studio:** `spor3-analytics.md`
  - **Spor 3b — Library, Edit Exercise, Settings, Backup & Skal:** `spor3-library-shell.md`

---

## 1. Helhedsdom på tværs af de 3 spor

| Spor | Dom | Kernekonklusion |
|---|---|---|
| **1. Produkt & Træningsmotor** | **B** | Beregningsmotorerne i `domain/` (`ProgressionEngine`, `RotationCalculator`, `ReadinessAdvisor`, `PlannedVolumeCalculator`) er fagligt stærke, men feedback-kæden mellem sessioner er brudt 4 steder (`PR-01..04`), så motoren fodres med prefill-data og dens output bliver enten ignoreret eller overskrevet. |
| **2. System & Brugerrejser** | **C+** | Room-transaktioner og offline-persistens er solide, men navigationsmodellen og skallen svigter: system-back er kapret på Log (`SYS-01`), Volume Cockpit taber back-stacken (`SYS-02`), hviletimeren forsvinder ved faneskift (`SYS-03`), og 5 øvelsesvælgere løser samme opgave på 5 måder (`SYS-05`). |
| **3. UI, UX & Visuel Identitet** | **C** | Tre design-epoker (*Old Heavy Forge* med `4–8dp` + `Mono`, *Rå M3* med `1.00:1` dropdowns, og *SL Sheet Løft* med `28dp` pastel-cirkler) støder sammen. En modifier-fejl i `IronLogExtendedFab` har knust primære oprettelses-FABs til **0px højde** (`S3-01`), og Log-skærmen kollapser 3 bjælker (`84,7dp` hop) og sletter datoen ved kort-udfoldning (`L-01`). |

---

## 2. Verificerede P0 / Høj-blokkere (Direkte efterprøvet i kildekoden)

| ID | Område | Eksakt `fil:linje` | Målt fejl (verificeret i kode + dump) | Konkret løsning |
|---|---|---|---|---|
| **S3-01** | Skal / Library / Programs / Builder | `ui/components/IronLogButtons.kt:281-289` | `.height(SecondaryActionHeight)` (`48.dp`) sættes **før** `.then(modifier)` (`padding(bottom = 80.dp)`). Padding trækkes fra inde i `48.dp`-boksen → **0px højde**. `+ Create Exercise`, `+ New Program` og `Save program` er 100 % usynlige på skærmen. | Anvend caller-`modifier` (margin/padding) **før** `.height(SecondaryActionHeight)` eller flyt bund-padding til `Scaffold`. |
| **AN-01** | Analytics (`VolumeCard`) | `data/local/AnalyticsDao.kt:57`, `ui/screens/analytics/AnalyticsViewModel.kt:788` | 1) SQLite `date(scheduledDate, 'weekday 1', '-7 days')` skubber alle mandagspas 7 dage tilbage til forrige uge. 2) `0 until period.weeks` fra mandags-snappet start **dropper indeværende uge (`W43`) helt** fra `VolumeCard`. | Brug `date(pw.scheduledDate, '-6 days', 'weekday 1')` og kør uge-løkken frem til `!monday.isAfter(today)` med faktisk `periodDays`. |
| **PR-01** (nedgraderet til Lav, se §5.3 2a) | Log → Motor | `data/repository/LoggingRepository.kt:441-449`, `ui/screens/training/log/WorkoutSessionViewModel.kt:2459-2470` | Nye sæt oprettes med `rpe = slot.targetRpe`, og `[✓]` gemmer `s.rpe` uændret. Motoren (`ProgressionEngine.kt:5-9`), `isHardSet`, e1RM og RPE-adherence kan ikke skelne uændret prefill fra logget RPE. | Lad RPE-feltet være `null` (med `targetRpe` som placeholder) indtil bekræftet, eller skeln eksplicit mellem prefill og indtastet RPE. |
| **PR-02** | Log → Motor | `data/repository/LoggingRepository.kt:418-429`, `ui/screens/training/log/WorkoutSessionViewModel.kt:3199` | Ny `PlannedExercise` får altid `consecutiveFailures = 0`. Da `ProgressionEngine.kt:298-299` kræver `failureStreak >= 1` for `REGRESS`, er automatisk vægtsænkning unåelig i praksis. | Arv `consecutiveFailures` fra `matchedLastExercise` ved sessionsoprettelse og opdatér ved afslut. |
| **PR-03** | Builder ↔ Log | `data/models/ProgramDomain.kt:24`, `data/repository/LoggingRepository.kt:385-411` | `autoSyncTargets` er default `false`, og ved ny session vinder `slot.targetWeight` over `ProgressionEngine`s `suggestedWeight`. Kortet lover `"Next: X kg"`, men næste pas bruger gammel slot-vægt. | Én sandhed for ordineret vægt: progression opdaterer slottets target; fjern skjult `Auto-update weights`-toggle. |
| **PR-04** | Log / AI-eksport | `ui/screens/training/log/WorkoutSessionViewModel.kt:774-791, 1363-1373`, `data/repository/LoggingRepository.kt:530-544` | Næste programdag bestemmes af to konkurrerende kilder: `nextWorkoutIndex` (skrives kun ved backup-import) og `getNextWorkoutDay` (mangler `ORDER BY` og hviledags-filter). | Slet `nextWorkoutIndex`; udled næste dag entydigt fra sidst gennemførte pas sorteret på `orderIndex` uden hviledage. |
| **PR-05 / AN-10** | AI-patch Import | `data/local/WorkoutDao.kt:685`, `ui/screens/analytics/AiExportViewModel.kt:936-965` | `AdjustTarget` overskriver `targetWeight` på **alle** `planned_exercises` (inkl. afsluttede historiske pas) og alle slots med samme `exerciseId` på tværs af alle dage/programmer uden transaktion og uden fortryd. | Begræns til valgt `slotId`/dag + fremtidige/åbne pas i aktivt program, pak i `db.withTransaction`, og tilføj `Undo`. |
| **SYS-01 / L-01** | Log Navigation & Krom | `ui/screens/training/log/WorkoutSessionScreen.kt:94`, `ui/screens/training/log/WorkoutCalendarScreen.kt:448-452`, `nav/IronLogScaffold.kt:229` | 1) Ubetinget `BackHandler(enabled = true)` pr. pager-side blokerer system-back på dagens side. 2) Udfoldning af ét kort kollapser `RotationVolumeBar`, `DateStrip` og `NavigationBar` (`84,7dp` hop), mens `:229` kasserer datoen på alle dage undtagen i dag → **0 dato på skærmen**. | Én `BackHandler` kun når `currentPage != today`; behold `DateStrip`/`NavigationBar` synlige ved kort-udfoldning, og vis altid dato i topbar når `date != today`. |
| **L-02** | Log (Fremtidig dag) | `nav/IronLogScaffold.kt:163`, `ui/screens/training/log/WorkoutCalendarScreen.kt:635` | Fremtidig planlagt dag (`Fri 23 Oct`) åbner som aktiv træning med fast `Finish workout`-bar og skarpladte `[✓]`-tjekbokse, fordi `hasActiveWorkout` kun tjekker `!workout.isCompleted`. | Gate aktiv session-logning og `FinishWorkoutBar` på `date <= today`; vis fremtidige dage i Plan/Preview-tilstand. |
| **L-05** | Log (`CustomNumpad`) | `ui/components/CustomNumpad.kt:187`, `ui/screens/training/log/WorkoutSessionViewModel.kt:1147, 1320` | `DONE` i numpad gemmer tallet men logger ikke sættet; `NEXT` på `RPE` hopper til næste sæts `KG` og efterlader det udfyldte sæt **ulogget og uden rest-timer**. Kræver 4–5 tryk og håndskift fra bund til top. | Tilføj direkte `LOG SET ✓` (og `LOG & NEXT` på sidste kolonne) i `CustomNumpad`. |
| **SYS-02 / S3-02** | Builder ↔ Volume Cockpit | `ui/screens/training/program/create/ProgramBuilderScreen.kt:181-199`, `ui/screens/training/volume/VolumeCockpitScreen.kt:116` | `VolumeCockpitScreen` returnerer tidligt før `BackHandler` og har ingen egen `BackHandler` → system-back popper hele Builder til `My Programs` og springer `flushPendingSave()` over. | Gør `VolumeCockpit` til egen rute eller registrér `BackHandler(onBack = onBack)` i `VolumeCockpitScreen`. |
| **S3-03** | Volume Targets | `ui/screens/training/volume/MuscleTargetEditorSheet.kt:224`, `ui/screens/training/volume/VolumeCockpitScreen.kt:644-652` | `MuscleTargetEditorSheet` kalder `computeEffectiveTarget` uden `rotationDays` (låst til 7 dage) og bruger gemt uge frem for valgt `CycleStrip`-uge → viser `Chest 8 → 10` ved 8-dages rotation, mens Log og Cockpit viser `11`. | Send faktisk `rotationDays` og valgt uges `volumeMultiplier` ind i `MuscleTargetEditorSheet`. |
| **S3-08 & S3-09** | Program Builder Grid | `ui/screens/training/program/create/ProgramBuilderGridAndSheets.kt:99-108, 288-303` | 1) `cols.menu` er en `Box`, så `EditNote` og `MoreVert` tegnes **direkte oven i hinanden**. 2) `Sets/Kg/Reps/RPE` (`30/50/30/34.dp` + `4.dp` inset) giver hit-targets på `36.0dp`/`40.7dp` med `0px` mellemrum, og `111.25` i `Kg` har `0px` padding. | Flyt note-indikator til venstre kolonne; drop `CellTouchInset = 4.dp` og giv cellerne reel bredde (to-linjers slot-kort eller bredere `Kg`). |
| **S3-12 & S3-14** | Edit Exercise & Cockpit A11y | `ui/screens/training/exercises/library/EditExerciseViewModel.kt:155-161`, `ui/screens/training/volume/CycleStrip.kt:88` | 1) Skift af `EquipmentType` til `BARBELL`/`DUMBBELL` sletter i stilhed `brand` (`""`), selvom UI og presets (`Eleiko`/`Rogue`) understøtter det. 2) `CycleStrip` har `mergeDescendants = true` på ydre `Column`, som sletter alle 14 klikbare blok/uge-targets fra tilgængelighedstræet. | 1) Bevar `brand` for alle `newType != BODYWEIGHT`. 2) Fjern `mergeDescendants = true` på `CycleStrip`-containeren. |

---

## 3. Tværgående Redesign-Temaer (Arkitektur, UX & Visuelt System)

1. **Informationsarkitektur & Navigation (`PR-13`, `SYS-01..05`, `SYS-11..12`, `S3-02`, `S3-04`):**
   - 3 eller 4 bundfaner i stedet for 5 (`Settings` til topbar; `Library` enten under `Program` eller opgraderet til `Exercises`-hub med seneste præstation og PR-historik).
   - Bundbar vises kun på rod-faner og hopper aldrig ind/ud ved kort/dag-ekspansion.
   - Global `RestTimerBar` direkte fra `@Singleton TimerManager`.
2. **Forenkling af komponenter og flows (`SYS-05`, `SYS-13..15`, `L-04`, `S3-18`, `AN-09`):**
   - Én fælles `ExercisePickerSheet` i stedet for 5 forskellige implementeringer.
   - Inline `+`/`−`-steppere direkte i `LedgerRowView` i Volume Cockpit (fjern `SupplierBottomSheet`).
   - `Backup` direkte i `Settings`-kortet (med auto-sikkerhedskopi før restore, `SYS-07`).
   - `AI Coach Studio` arver periode + `Key Lifts` og samler 5 konfigurationskort i én kompakt linje over folden.
3. **Visuel Identitet & Kontrast (`L-03`, `AN-03`, `AN-07`, `S3-03`, `S3-13`, `S3-15..17`):**
   - `Inter` (`tnum`) på statiske rækker/chips/indstillinger; `JetBrains Mono` kun på live sæt-celler, aktiv timer og numpad.
   - Erstat rå M3 `DropdownMenu` (`1,00:1` i Dark) med `IronLogOverflowMenu` og rå `AlertDialog` med `IronLogDialog`.
   - Ret kontrastbrud på sæt-tal (`L-03`), muskel-chips (`S3-13`), Analytics KPI/grafer (`AN-03`, `AN-07`) og `CycleStrip`/`VolumeBar` (`S3-15`, `S3-16`).

---

## 4. Beslutninger til Ejeren (`[KRÆVER EJERBESLUTNING]`) før Faseplan

1. **Bundnavigation (`PR-13`, `S3-02`):** Model A (3 faner: `Today · Program · Progress`), Model B (4 faner: `Today · Programs · Exercises · Progress`), eller C (behold 5 faner)?
2. **RPE-logning og progressionskæde (`PR-01`, `PR-03`):** Skal sæt-RPE starte som placeholder (så uændret `[✓]` ikke forfalsker RPE-statistik/progression), og skal progression altid opdatere slottets vægt (fjern `Auto-update weights`-toggle)?
3. **Periodiseringens volumen-multiplier (`PR-06`):** Skal deload/intensification også skalere sæt-antallet i selve træningspasset, eller kun på `BLOCK_DEFAULT`-slots?
4. **Log-skærmens krom og bundknapper (`L-01`, `L-02`, `L-04`, `L-06`):** Behold `DateStrip`+`NavigationBar` synlige ved kort-udfoldning, gate fremtidige datoer til Preview-tilstand, flyt `Jump to Today` til kompakt top-chip, og fjern `SwipeToDismissBox` på sæt-rækker?
5. **Program Builder gemme-model & tabel-layout (`S3-09`, `S3-11`, `S3-12`):** Ren auto-save (fjern død `Save program`-FAB på aktive programmer), klikbar `RowProgressionTag`, og bredere `Sets/Kg/Reps/RPE`-targets?
6. **Volume Cockpit forenkling (`SYS-02`, `S3-05`, `S3-17`, `S3-18`):** Egen `BackHandler`/rute, inline `+`/`−`-steppere direkte i ekspanderet muskelrække (fjern `SupplierBottomSheet`), samlet kompakt top-statusrække, og synlig `Rest days` i Builder?
7. **Analytics & AI Coach Studio oprydning (`PR-10..12`, `AN-02..09`):** Fjern de 3 dublerede `KpiTile`s i `CoachCornerCard`, flyt kropsvægt til `Whole Body`-fanen, stram `Balance` (fast `0..125%`-skala uden 5-farve-legende eller fjern), og komprimér `AI Coach Studio`s 5 konfigurationskort til én linje over folden?
8. **Typografi & Skærm-konsolidering (`S3-03`, `S3-19`):** Brug `Inter` (`tnum`) til statisk UI (`Mono` kun på live sæt/timer/numpad), og indlejr `Backup` direkte i `SettingsScreen`?

---

## 5. Argon-review af grundlaget (2026-10-22, efter stikprøver i koden)

### 5.1 Stikprøver

| ID | Dom | Kontrol |
|---|---|---|
| S3-01 | BEKRÆFTET | `IronLogButtons.kt:281-289` `.height(48dp)` før `.then(padding(bottom=LocalBottomBarPadding))`; ingen FAB i `programs/program-list-1-light.png` (beskåret) eller dump. Kaldere: `ExerciseLibraryScreen.kt:294`, `TrainingProgramListScreen.kt:218`, `ProgramBuilderScreen.kt:476` |
| AN-01 | BEKRÆFTET | `AnalyticsDao.kt:57` `date(d,'weekday 1','-7 days')`: mandag bliver ved mandag og trækkes 7 dage tilbage; tirsdag til søndag bliver korrekte |
| L-02 | BEKRÆFTET | `WorkoutSessionViewModel.kt:498` `hasActiveWorkout` har intet datotjek |
| S3-12 | BEKRÆFTET | `EditExerciseViewModel.kt:156` brand bevares kun for MACHINE/CABLE; ingen ejerbeslutning om brand i `docs/` (grep `-i brand`) |
| PR-01, PR-02, SYS-01, SYS-07 | BEKRÆFTET | se §2; SYS-07 `BackupRepository.kt:123-129` |
| PR-03, PR-04, PR-05, PR-06, SYS-02, SYS-06, S3-03, S3-08, L-05, AN-04 | BEKRÆFTET (opencode/DeepSeek, PR-03 eftertjekket af Argon) | rettelser til citater: PR-04 funktionen hedder `getNextScheduledDayId` (`getNextWorkoutDay` findes ikke); S3-08 koden står på `ProgramBuilderGridAndSheets.kt:288-302` (99-108 er konstanter); SYS-06 ON_RESUME står på `WorkoutCalendarScreen.kt:146` |

### 5.2 Strukturelle rettelser til grundlaget

1. **Fejl venter ikke på redesign.** §2 blander objektive fejl og designvalg. S3-01 (der kan ikke oprettes programmer eller øvelser), AN-01, PR-02, PR-04, PR-05, SYS-01, SYS-02, SYS-07, L-02-gaten, S3-03 og AN-04 kræver ingen ejerbeslutning. De samles i **Fase 0: fejlrettelser på den nuværende UI**, som kan starte på "Go".
2. **Mangler i §2:** SYS-07 (gendannelse uden kopi først) og SYS-06 (Log-cachen er forældet efter ændringer på andre skærme) er Høj i spor 2, men står ikke i §2.
3. **Aktiv session er [UMÅLT PÅ SKÆRM].** Det er appens vigtigste flade. Log-redesignet kræver screenshots fra én rigtig træning (ejeren tager dem, eller agenten optager under en træning ejeren selv starter).
4. **Goldens:** 68 af 70 er røde, så porten måler intet. Re-record efter Fase 0 og før redesignet; ellers kan utilsigtede ændringer ikke ses.
5. **Kapabiliteter mangler som beslutning:** PR-07 (dobbelt progression), PR-09 (blokdom), PR-15 (opvarmning, skiveberegner, pause pr. øvelse). Tilføjet som beslutning 9.
6. **Målbillede før handoff** (`ux-review` §5): HTML-mockup af Log, Builder og Progress i begge temaer, når §4 er besluttet.

### 5.3 Anbefaling pr. beslutning

| # | Grundlagets forslag | Argon-anbefaling | Ændret? |
|---|---|---|---|
| 1 | A / B / C | **B, 4 faner: Today · Program · Exercises · Progress.** Exercises samler biblioteket og Analytics' Exercise-fane (PR-historik, e1RM pr. øvelse), så øvelsesdata ét sted i stedet for to. Progress = Whole Body + AI. Settings (inkl. Backup) bag tandhjul i topbaren | skærpet |
| 2a | RPE tom med `targetRpe` som placeholder | **Behold prefill (ejer 2026-10-22: justerer RPE på hvert sæt; prefill = blokkens `baseRpe` for synkede slots, ellers 8).** Prefill er en genvej, ikke falsk data, i ejerens brug. Ingen ændring af logning; PR-01 nedgraderet til Lav (risiko kun ved glemt justering). Valgfrit senere: visuel markering af ikke-rørt RPE | **omgjort (ejer-input)** |
| 2b | Progression skriver ind i slottets vægt; toggle fjernes | **Auto-sync altid til, toggle fjernes** (ejer har den slået til). `ProgramDomain.kt:24` default `false` betyder, at et nyt program ikke får progression, før toggle slås til. Kg-cellen er løfterens instruktion (`LoggingRepository.kt:402-407`); auto-sync skriver kun slots for den gennemførte dag (`WorkoutSessionViewModel.kt:3141-3145`) | enig |
| 3 | Skalér sæt i sessionen eller kun `BLOCK_DEFAULT` | **Behold modellen; ejeren bruger den aktivt.** Sætantal skaleres bevidst ikke (`LoggingRepository.kt:398`, `ProgressionEngine.kt:139-141`); hovedløft får alligevel mindre volumen via back-offs → 0 i INT uge 3, Peak og Deload (`BlockType.kt`). Argons "kosmetisk"-påstand trukket tilbage. Åbent spørgsmål: skal assistance-øvelser (ingen back-offs) følge deload? | **omgjort tilbage** |
| 4 | Behold krom, fremtid = preview, Jump-chip, fjern swipe | **Enig.** Tilføj L-05 (`LOG SET ✓` i numpad) til samme fase; det er det trin, der rammer flest tryk pr. sæt | enig + L-05 |
| 5 | Auto-save + bredere grid-celler | **Auto-save: enig. Grid: erstat 4-kolonne-tabellen med slot-kort** (`3 × 8 @ 8 · 100 kg`, tryk åbner editor-ark). 36–40dp mål ved 30–50dp kolonner kan ikke rettes ved telefonbredde | **omgjort** |
| 6 | BackHandler/rute, inline steppere, statusrække, rest days | **Cockpit som egen rute** (ikke kun BackHandler). Inline steppere: enig. **Én volumensandhed:** Cockpit (plan) + Log-baren (i dag); Analytics' `Balance` fjernes (PR-11, AN-05) | skærpet |
| 7 | Fjern dublet-KPI'er, flyt kropsvægt, stram Balance, komprimér AI | **Enig, men Balance fjernes** (se 6). Tilføj **ét tidsvindue pr. skærm** (AN-02) og **én PR-definition** (AN-04) | skærpet |
| 8 | Inter (tnum) + Mono kun på live tal; Backup i Settings | **Enig.** Backup i Settings med automatisk kopi før gendannelse (SYS-07) | enig |
| 9 | (mangler) | Nye kapabiliteter i redesignets scope: dobbelt progression (PR-07), opvarmning + skiveberegner (PR-15), blokdom (PR-09). **Anbefaling: dobbelt progression + skiveberegner ind; blokdom senere** | ny |
| 10 | (mangler) | S3-12: skal brand gælde for barbell/dumbbell (presets Eleiko/Rogue findes)? **Anbefaling: ja, bevar brand for alle undtagen bodyweight** | ny |

### 5.4 Ufravigelige rammer (ejer 2026-10-22)

- **Al træningsdata og alle programmer bevares** gennem redesignet: ingen migration eller fjernet funktion må slette data; fjernelse af en flade (fx `Balance`) er kun UI.
- Status: alle træningsdata, programmer og periodiseringstilstand ligger i Room (8 tabeller, `AppDatabase.kt:50-59`, v41) og er i backuppen. **Ikke i backuppen** (DataStore): `pinned_key_lift_ids`, `rest_timer_seconds`, `ai_selected_exercises`, `timer_beep_enabled`, `theme_mode`, `volume_cockpit_enabled` (`UserPreferencesRepository.kt:77-117` mod `BackupPayload.kt` `PreferencesSnapshot`) → Fase 0-kandidat.

### 5.5 Faserækkefølge (forslag)

| Fase | Indhold | Kræver |
|---|---|---|
| 0 | Fejlrettelser på nuværende UI (§5.2 pkt. 1 + SYS-06) | "Go" |
| 1 | Re-record goldens; optag aktiv session | Fase 0 landet |
| 2 | Målbillede (mockups) af Log, Builder, Progress | beslutning 1–10 |
| 3+ | Redesign pr. flade efter godkendt målbillede | målbillede godkendt |

### 5.6 Progression og periodisering — bevares (ejer bruger dem aktivt)

| Regel | Kontrol |
|---|---|
| Motoren er frosset under redesign: `domain/ProgressionEngine.kt`, `domain/BlockType.kt`, `domain/ProgressionStrategy.kt`, `adjustStrategyForBlock` (`WorkoutPageBuilders.kt:140`) | `git diff main --stat -- <filerne>` = 0 linjer i hver redesign-gren (frisk reviewer) |
| Adfærd låst af tests | `ProgressionEngineTest`, `BlockTypeTest`, `ProgressionPresetResolutionTest`, `LoggingRepositoryTest` grønne efter hver runde |
| Fase 0 retter kun forbindelser: PR-02 (fejl-tæller arves), PR-04 (én kilde til næste dag), backup af 6 DataStore-nøgler | hver rettelse har en test, der bliver rød uden rettelsen |
| Kræver ejer før ændring: RPE-chip på topsæt (2a), auto-sync altid til (2b), assistance i deload (3) | `[KRÆVER EJERBESLUTNING]` |
| Redesign gør synligt: blok/uge altid i Log, vurdering med begrundelse efter træning, hvilke slots der følger blokken | UI-runde, samme ViewModel-state |
| Forfinelser kun med ja: dobbelt progression som ny `ProgressionStrategy`-variant (RpeAuto uændret), forslag om ugeskift | `[KRÆVER EJERBESLUTNING]` |

### 5.7 Tillæg aktiv træning (`docs/arkiv/2026-10-24/redesign-spor/spor3-log.md` §Tillæg, 15 fund LA-01…LA-15)

| ID | Argon-dom |
|---|---|
| LA-01 (RPE-prefill logges ved ✓) | Dækket af ejerbeslutning 2a (ejer justerer hvert sæt) — ingen ændring; valgfri senere nedtoning af ikke-rørt RPE |
| LA-06 (Start Workout på hviledag = dag 1) | Samme rod som PR-04 → Fase 0 spor C |
| LA-02, LA-03, LA-04 (tommelfingerzone, 8dp mellem DONE/Skip/Finish, numpad skjuler rækker) | Redesign Log-runde (beslutning 4); bevar swipe-justering på celler |
| LA-05, LA-10, LA-11 (back-off-række uden etiket, "Next:" dobbeltbetydning, periodisering kun som mærkat) | Redesign Log-runde; understøtter RD-R2-synlighed (blok/uge, vurdering) |
| LA-07, LA-08, LA-09 (muskelbar uden dagens plan, noter skjult, én global hviletid) | Kandidater til målbillede; pause pr. øvelse kræver ejerbeslutning |

## 6. Status pr. ID (Argon 2026-10-24, `redesign` @ `fb78e5a`; frisk Opus-stikprøve)

- [LUKKET 2026-10-24 — løst i kode] S3-01, AN-01, PR-02, PR-03/2b, PR-04/LA-06, PR-05/AN-10, SYS-01, L-01, L-02, SYS-02/S3-02 (back), SYS-06, SYS-07, §5.4 (6 nøgler), S3-08/S3-09 (kort, beslutning 5), S3-14, AN-04 (14), beslutning 4, 7, 9, 10b, 19 (runde 7 H), LA-05, LA-07, LA-08, LA-10.
- [LUKKET 2026-10-24 — fravalgt ved ejerbeslutning] PR-01/LA-01 (2a), PR-06 (3), S3-12 (10), L-05 og LA-04 (4: numpad sjælden).
- [LUKKET 2026-10-24 — S3-03 Log-del: `log/WorkoutCalendarScreen.kt:357` sender `rotationDays` (runde 8)]
- [LUKKET 2026-10-24 — `drainToggleDbChannel` testet: `WorkoutSessionPageTest` finish + onResume, mutation rød (runde 8 K)]
- [ÅBEN] Delvist: beslutning 1 (Exercises-hub, udskudt af ejer), 5 (Save-FAB ved nyt/`isDirty`, bevidst `4432f14`), 6 (Cockpit ikke egen rute), 8 (mono på ord, fravalgt runde 5), LA-11 (delta-chip, Wk N/M `[UMÅLT]`).
- [ÅBEN] Telefon/ejer: LA-02, LA-03 (tommelfingerzone, 48dp ✓, `nav/ScaffoldBars.kt:53,90`, `[UMÅLT PÅ SKÆRM]`); LA-09 (hvile pr. øvelse kræver ejerbeslutning).
