| Datostribens 3. statusrække (dash/⊘/ring) | 26 dp for fire glyffer på 12–14 dp, ingen `contentDescription`, og ✓ kolliderer med "valgt" | −26 dp + fjerner en dobbeltbetydning |
| "Rest days" i `Cycle & block`-kortet | Duplikat af "Rest days & baselines" nederst på samme skærm | −1 kolonne, kortere KPI-række |
| "Block Status"-kortet som selvstændigt kort | Indeholder 2 linjer i et kort, der tvinges til højden af naboens 4 (`VolumeCockpitPanels.kt:223-235`) | Slå sammen til én KPI-stribe |
| `CSV / Gemini / ChatGPT` som tre knapper | Tre brandnavne uden verbum; "Copy prompt" overlapper | Én "Åbn i…"-menu |
| "N exercises" efter tæller-badgen | Badge + ord siger det samme | −1 ord pr. gruppe |
| Dobbelt "on plan" i rapporten | `RPE vs plan +0.1 on plan` + `83% of sets on plan` | Én sandhed pr. metrik |
| Den anden "All-time — same lift / vs all-time best"-linje | To labels om samme tal, stablet | −1 linje |

### Forenkl
- **Numpad**: 7 rækker + echo = 488 dp. Skær step-rækken (findes også som `−2.5/+2.5` i cellen) og sænk tasten til 48 dp → ~300 dp, +190 dp indhold.
- **Volume-bar**: 5 visuelle lag (track, tolerancebånd, fill, over-fill, tick i 2 farver) pr. række. Behold fill + tick, drop båndet — tallet står allerede til højre.
- **Datostribe**: 3 rækker → 2 (uge + dato); gennemført markeres som en prik under tallet i stedet for en 14 dp-ikon.

---

## 3. EVALUERING AF DESIGNSSYSTEMET

### Farvepaletten — dom: stærk, men to blinde pletter
| Måling | Værdi | Krav | Dom |
|---|---|---|---|
| `onSurfaceVariant` / `surfaceContainer` (lys) | **5,45:1** | 4,5:1 | ✅ |
| `onSurfaceVariant` / `surfaceContainer` (mørk) | **6,99:1** | 4,5:1 | ✅ |
| `navigationBlue` lys / `background` | **6,86:1** | 4,5:1 | ✅ |
| `navigationBlue` mørk / `background` | **9,17:1** | 4,5:1 | ✅ |
| Placeholder 65 % over `surfaceContainerHighest` | **4,83:1** | 4,5:1 | ✅ |
| `outline` ring (uafsluttet sæt) / kort | **3,70:1** | 3:1 | ✅ |
| **Kortflade / baggrund (lys)** | **1,16:1** | 3:1* | ❌ |
| **Kortflade / baggrund (mørk)** | **1,13:1** | 3:1* | ❌ |
| **Kortkant (lys, `outlineVariant`)** | **1,61:1** | 3:1* | ❌ |

\* gælder de kort, der *er* interaktive (`Surface(onClick=…)`): `ExerciseSlotCard` (`ProgramBuilderExerciseCard.kt:133-146`), `VolumeRotationCard` (`ProgramBuilderVolumeCard.kt:44-55`), Bodyweight-`KpiTile` (`ProgressScreen.kt:606-630`). Her er kortfladen den eneste "du kan trykke her"-signal, og den måler 1,16:1/1,61:1.

**Positivt:** semantikken er ren og dokumenteret — `primary` = handling, `tertiary` = gennemført, `warning` = over mål, `error` = destruktivt, `navigationBlue` = navigation/valgt. Det er mere disciplineret end de fleste M3-apps. **Problemet er ikke farverne, men at `primary` bruges som *valgt* i grafen** (`CycleStrip`, `volume-cockpit-light`: uge 3 er fuldmættet blå) mens navigation bruger `navigationBlue` og datoer bruger `secondaryContainer` — tre valgt-farver.

### Typografi — dom: bedste del af systemet
Skalaen er funktionel og konsistent: 36/32/28/24/22/20/18/16/13/14/12/12. `bodyMedium` = 13 sp er lavt sat, men med `lineHeight` 18 sp og 500-vægt læses det fint (målt 5,45:1). `tnum` overalt er korrekt for en tal-app. `autoSize` på knapper (`IronLogButtons.kt:110-113`) og KPI-tal (`VolumeCockpitPanels.kt:294-297`) forhindrer de værste sammenbrud.

**Svaghed:** 13 sp bruges både som `bodyMedium` (metadata) og `bodySmall` (endnu mere metadata) — samme størrelse, to roller, kun farve adskiller. Det giver "grå mur" i `program-list`-kortene, hvor fire grå linjer står under hinanden i samme grad.

### Radius & spacing — dom: 60 % system, 40 % frihånd
`Theme.kt:297-313` definerer 16/12/8 + 28/999. Men i skærmene findes derudover **14 dp** (`TrainingProgramListScreen.kt:713`), **20 dp** (`:155`, `WorkoutCalendarComponents.kt:155`), **6 dp** (`LedgerRowView.kt:57-66`), **50** (`VolumeCockpitScreen.kt:656`), **24** (`ProgramBuilderExerciseCard.kt:326-331`). Ni forskellige radier for samme slags objekt (kort). Det er den mest mærkbare systemsvaghed efter ✓-kollisionen.

### Informationsdensitet — dom: for høj pr. kort, for lav pr. skærm
Programkortet bærer titel (2 linjer) + 3 metriklinjer + op til 6 dag-chips + 2–3 knapper = ~255 dp for ét program (`program-list-populated-light`). Samtidig er `Backup`-skærmen 2 kort og 60 % tom. Densiteten følger ikke indholdets vigtighed.

### Konsistens på tværs af goldens
| Mønster | Status |
|---|---|
| Primær/handlings-knap | ✅ konsekvent (fuld blå, pill) |
| Kortflade + hairline | ⚠️ 1 dp kant i lys, ingen kant i mørk (`ProgramBuilderVolumeCard.kt:49-53` m.fl.) |
| Chip | ❌ 3 varianter: `primaryContainer` (stille), `surfaceContainerHighest` (aktiv), `secondaryContainer` (valg) |
| Topbar | ❌ 3 paradigm er (se DS-003) |
| ✓-glyf | ❌ 5 betydninger |
| Tom-tilstand | ⚠️ 2 ordforråd (se UX-005) |

---

## 4. DYB DEGÅENDE GENNEMGANG

### A. Global skal, navigation & vertikalt pladsbudget

**Målt stakning ved gennemsyn af en træningsdag (873 dp-skærm):**

| Element | Højde | Kilde |
|---|---|---|
| Topbar | 56 dp | `CompactIndustrialTopBar.kt:40` |
| Datostribe (3 rækker + luft) | 86 dp | `DateStrip.kt:88` + `:62` |
| Muskelbar-kort | 71 dp | `WorkoutCalendarComponents.kt:153-159`; målt 173 px/2,75 = 63 dp + 8 dp |
| Bundnavigation | 80 dp | `IronLogScaffold.kt:434` (M3 `NavigationBar`) |
| Finish-bar | 68 dp | `ScaffoldBars.kt:65-72` (52 + 2×8) |
| **Sum fast chrome** | **361 dp = 41 %** | |

Tilbage til øvelseslisten: ~470 dp inkl. system-insets. Det er funktionelt, men det er *før* brugeren åbner et kort.

**Under indtastning** (`workout-session-editing-light` + `numpad-light`):
- Datostribe og muskelbar animeres væk (`WorkoutCalendarScreen.kt:452`, `IronLogScaffold.kt:139-141`) — korrekt.
- Bundnavigationen forsvinder — korrekt.
- Men numpad reserverer `NumpadHeight` 416 dp (`CustomNumpad.kt:43`) + `NumpadEchoHeight` 56 dp (`:46-49`) + 16 dp (`WorkoutSessionScreen.kt:142-146`) = **488 dp = 56 % af skærmen**.
- Netto til øvelseslisten: ~229 dp. Et udvidet kort med 3 sæt er ~340 dp. **Kortet kan ikke være på skærmen samtidig med det sæt, der redigeres.**

**Fund A1 — UX-001 (P1):** 41 % fast chrome. Datostriben er den største synder: tre rækker for "uge/dato/status", hvor status er 12–14 dp glyffer uden semantik. *Forslag:* to rækker (uge + dato), gennemført som 3 dp prik under tallet; flyt "Rest days" ud; gør muskelbaren til en enkelt linje i dagshovedet ("Chest 2/8 · Triceps 4/4 ✓ · Cockpit ›").
**Fund A2 — UX-002 (P1):** 488 dp numpad. *Forslag:* 3×4 grid, 48 dp taster, step-rækken ud (den findes i cellen som swipe), Next/Done ind i echo-strippen → ~290 dp.
**Fund A3 — DS-003 (P2):** Tre header-paradigmer: (a) scaffold-topbar med titel + Settings + 3-dot, kun på Today (`IronLogScaffold.kt:216-361`); (b) 32 sp in-content-titel på Program/Exercises/Progress (`ProgressScreen.kt:243-255`); (c) `CompactIndustrialTopBar` med back på Settings/Backup/AI (`SettingsScreen.kt:75`). Samme hierarki, tre højder og tre handlingsplaceringer.
**Fund A4 — UI-008 (P3):** FAB overlapper sidste listeelement på Program og Exercises (`program-list-populated-light`, `exercise-library-light`). Listen mangler bund-padding svarende til FAB-højde + 16 dp.
**Fund A5 — A11Y-001 (P1) [RUNTIME kræves]:** `targetSdk = 35` (`app/build.gradle.kts:26`), ingen `enableEdgeToEdge()` og ingen `statusBarsPadding` nogen steder i `app/src/main`. `themes.xml:4` arver `android:Theme.Material.Light.NoActionBar` (ingen night-variant → hvid launch-flash i mørkt tema). `Theme.kt:527` sætter `window.statusBarColor`, som er no-op på API 35. `CompactIndustrialTopBar.kt:37-42` har ingen inset-padding. **Konsekvens på Android 15:** titel og Settings/3-dot tegnes under statuslinjen. Kan ikke ses i Roborazzi (SDK 34, ingen insets) — skal verificeres på fysisk enhed.

### B. Today — Kalender, aktiv træning, sæt-editor, timer, post-session

**Fund B1 — LOGIC/UX-001 (P0):** `ProgressionEngine.kt:209` — `if (governing.any { it.rpe == null }) return SessionVerdict.HOLD`. RPE er valgfrit og vises som `-` i cellen (`WorkoutSetRowComponents.kt:230`). En løfter, der aldrig rater RPE, får **aldrig** en ny target — og får ingen besked. Appen lover auto-progression og leverer et frossent tal. *Forslag:* (a) vis `no change — 2 sets had no RPE` i rapporten pr. øvelse, (b) markér RPE-cellens tomhed tydeligere end en bindestreg, (c) overvej en faldsikker regel: target-reps opfyldt på alle sæt + vægt ≥ foreskrevet ⇒ PROGRESS uanset RPE.
**Fund B2 — UX-003 (P1):** Ingen next-session-mål i post-session-rapporten. Rapporten viser Duration/Volume/RPE/Sets/e1RM/Periodization (`PostSessionFlashScreen.kt:275-310`), men intet om hvad der nu er skrevet til `planned_exercises` (`WorkoutSessionViewModel.kt:2538-2550`). *Forslag:* tilføj "Next session"-kort med `Øvelse: 100 → 102,5 kg` + årsag; vis også når svaret er "uændret".
**Fund B3 — DS-001 (P1):** ✓ betyder (1) valgt dato — 16 dp badge på datoen (`DateStrip.kt:115-129`), (2) gennemført pas — 14 dp i 3. række (`:143-148`), (3) sæt logget (`SetStatusShape.kt:148`), (4) filter/segment valgt (`IronLogFilterChip`, Settings-tema, AI-faner), (5) program aktiv (`TrainingProgramListScreen.kt:697-707`), (6) muskelmål nået (`WorkoutCalendarComponents.kt:259-266`). I `workout-calendar-empty-past-light` står ✓-badgen på den **valgte** dag 25, mens ⊘ og teksten siger "Nothing logged" — direkte modstrid i ét billede. *Forslag:* fjern ✓ fra dato-badgen (brug fladen alene), og brug ✓ udelukkende om gennemført.
**Fund B4 — A11Y-003 (P2):** Datostribens tilstand er ikke læsbar for TalkBack: glyfferne har `contentDescription = null` (`DateStrip.kt:144-159`), og forælderen sætter kun `selected` (`:83`). En skærmlæser kan ikke vide om en dag er gennemført, misset eller hviledag. *Forslag:* `contentDescription = "Tue 25, missed"` på `Surface`.
**Fund B5 — UX-008 (P2):** Numpad har ingen fortryd. `CustomNumpad` har kun Next/Done (`CustomNumpad.kt:153-174`), og system-Back **committer** (`WorkoutCalendarScreen.kt:233-235`). Et fejltryk på et ciffer kan ikke fortrydes uden at taste tilbage manuelt. *Forslag:* "Annullér" i echo-strippen, eller gendan oprindelig værdi ved dismiss uden Next/Done.
**Fund B6 — UX-005 (P2):** To ordforråd for de samme tre tom-dags-handlinger: `"Copy from history" / "Import template" / "Jump to today"` (`WorkoutCalendarComponents.kt:119-121`) vs. `"Copy from History" / "Import Template" / "Jump to Today"` (`WorkoutSessionScreen.kt:332-338`), plus `"Log it now"` for en **fortidig** dag (`WorkoutCalendarComponents.kt:113`).
**Fund B7 — UI-007 (P3):** "Chest Press · Machine · Hammer Stren…" — brand-udstyrskvæver titlen i samme række (`ExerciseGridCard.kt:240-252`). Brand er den mindst vigtige metadata og får mest plads. *Forslag:* drop brand fra titellinjen; vis kun "Machine".
**Fund B8 — A11Y-005 (P2):** Når `weight == 0` vises den *foreslåede* vægt i samme størrelse som en logget værdi, kun adskilt af 65 % alpha (`WorkoutSetRowComponents.kt:376-383`, `:497-499`). Målt 4,83:1 — godkendt kontrast, men ikke en læsbar forskel under træthed. *Forslag:* kræft-parentes eller "→" præfiks på forslag, eller lad cellen stå tom indtil første tryk.
**Fund B9 — LOGIC-008 (P3):** Swipe-justering committer også ved `onDragCancel` (`WorkoutSetRowComponents.kt:453-456`). En afbrudt gestus skriver til DB.
**Fund B10 — P3 (discoverability):** Hviletimerens preset-menu åbnes ved at trykke på selve tiden (`ScaffoldBars.kt:116-120`, `onClickLabel = "Change rest interval"`) — ingen visuel affordance. Samme mønster som swipe-cellerne (long-press + træk, `:429`): to skjulte interaktioner i kerneflowet.

### C. Program — liste, builder, periodisering, Volume Cockpit

**Fund C1 — UI-001 (P2):** Hængende separator ved linjeskift: `programMeta()` bygges som én streng med `" · "` (`TrainingProgramListScreen.kt:114-124`) og vises med `maxLines = 2` (`:507-512`), hvilket giver `7-day rotation · 4 training days ·` / `Accumulation week 1/4` i `program-list-populated-light`. *Forslag:* byg linjen som `Row` af labels med separator-composables, eller brug `·` som led i en `AnnotatedString` med `LineBreak`.
**Fund C2 — UI-004 (P2):** `Block Status`-kortet viser kun `RPE 7.5` (`VolumeCockpitPanels.kt:238-248`) men tvinges til naboens højde via `height(IntrinsicSize.Min)` + `fillMaxHeight` (`:223-235`). Resultat i `volume-cockpit-light`: ~60 % tom flade, og labelen "Block Status" dækker over et tal, der er *target* RPE, ikke status. *Forslag:* slå de to KPI'er sammen til én stribe: `RPE 7.5 · 28/126 sæt · −98`.
**Fund C3 — UI-005 (P2):** `role = if (diff in -1..1) SUCCESS else NEUTRAL` (`VolumeCockpitPanels.kt:317`) giver **neutral grå** til både −1 og −98 sæt. Samme neutralitet i ledger'en (`LedgerRowView.kt:113-120`: `−4 sets` i ren `onSurfaceVariant`). Dashboardet kan ikke svare "er jeg på sporet?". *Forslag:* brug `warning` ved > ±20 % afvigelse, `tertiary` ved 0, neutral inden for båndet.
**Fund C4 — UI-003 (P2):** `VolumeBar`'s målstreg ligger **fast på 80 %** af sporbredden, fordi skalaen er `target × 1.25` (`LedgerRowView.kt:159`, `:196`, `:199`). Det er korrekt matematik, men gør de 11 bjælker i `program-builder-light` indbyrdes usammenlignelige — og ticken redundant, da tallet står til højre. *Forslag:* vælg én af to: fælles skala på tværs af rækker (sammenlignelig) eller drop baren og behold tallet (ærlig).
**Fund C5 — LOGIC-003 (P2):** Volumen tæller **kun primære muskler** (`PlannedVolumeCalculator.kt:68-70`), hvilket betyder at bænkpres giver 0 triceps-sæt. Cockpittet siger det ikke; AI-rapporten gør (`AiReportEngine.kt:196-198`). En løfter der læser "0/4 · −4" for triceps mens hun bænkpresser 12 sæt, vil tro appen er i stykker. *Forslag:* én linje under "Volume ledger": "Kun primære muskler tælles. Sekundært arbejde vises ikke."
**Fund C6 — LOGIC-004/005 (P2):** `Block × 1.40` (`VolumeCockpitScreen.kt:340-344`) og "Total Targets 28/126" er uden enhed og uden forklaring i selve skærmen; formlen findes kun i en info-dialog (`VolumeCockpitPanels.kt:111-129`), og 126 er *per uge* mens 28 er *per rotation* (`RotationFactor.kt:8-10`). *Forslag:* `126 sæt/uge` og `28 planlagt/rotation` som eksplicit enhed; flyt formlen ud som undertekst.
**Fund C7 — DS-007 (P2):** "Sets follow the block" håndhæves over for brugeren (`setsLocked`, `ProgramBuilderExerciseCard.kt:226`, `:350`, `:400-403`) men **ikke** for AI-import, der skriver `newSets` direkte (`AiExportViewModel.kt:602-604`). Samme domæneregel, to håndhævelser.
**Fund C8 — DS-006 (P3):** Samme back-off-notion skrives `2 × 85%` (Block default) og `2 back-offs at −15%` (HIT Standard) i samme ark (`redesign-progression-sheet-light`).
**Fund C9 — DS-004 (P3):** `DayChip` (`TrainingProgramListScreen.kt:733-752`) er statisk, men har præcis samme fyldte, afrundede, fede udtryk som de klikbare dagfaner i builderen (`ProgramBuilderDayTabs`). Falsk affordance.

### D. Exercises — bibliotek, filtrering, opret/redigér

**Fund D1 — P2:** Filterchips klipper den fjerde chip midt i ordet ("Du…") uden fade eller scroll-indikator i `exercise-library-light`; samme mønster som dagfanerne i `program-builder-light` ("Upper 1 — Be…"). Sammenlign med muskelbaren, der *har* en 12 dp fade (`WorkoutCalendarComponents.kt:214-219`). **Fade-mønstret findes og virker — det bruges bare ikke her.**
**Fund D2 — P3:** "Lat Pulldown · Machine · 2 brands" — "2 brands" er metadata uden handling i listekontekst (`ExerciseLibraryList`). Enten væk eller gør den til en åbnbar variantvælger.
**Fund D3 — P3:** `★` foran favoritnavnet har ingen legend, og "Favorites"-chippen bruger en *omrids*-stjerne. Fyldt vs. omrids er en fin forskel, men uforklaret i listen.
**Fund D4 — P2 (konsistens):** Gruppetællingen vises som badge + ord: `[3] exercises` (`exercise-library-light`). Badge + ord siger det samme; fjern ordet ved 1+.

### E. Progress, AI Coach, Settings & Backup

**Fund E1 — UX-006 (P2):** Bodyweight-KPI'en renderes **kun** hvis der findes mindst ét vejninger (`ProgressScreen.kt:578-586`), og `LogBodyweightSheet` åbnes **kun** ved tryk på netop det kort (`:584`). En ny bruger kan derfor ikke logge kropsvægt fra Progress — eneste indgang er det valgfrie post-workout-skema (`PostWorkoutSurveySheet.kt:82`, `:127`). *Forslag:* vis altid kortet med `—` og "Log".
**Fund E2 — UX-007 (P2):** "Rediger key lifts" er skjult i et klik på en sektionsheader (`ProgressScreen.kt:349-357`) uden chevron, ikon eller "Edit"-tekst. Caption til højre ser ud som den klikbare del. *Forslag:* tilføj `Pencil`-ikon eller gør caption til "Edit".
**Fund E3 — UI-002 (P2):** Hver sparkline skaleres til sin egen min/max (`ProgressScreen.kt:445-457`), så et +2 kg-forløb ser lige så stejlt ud som +20 kg, og en flad linje er flad uanset niveau. Kun delta-tallet er sammenligneligt. *Forslag:* fælles skala på tværs af de tre rækker, eller tegn min/max-etiketter.
**Fund E4 — P2 (copy/semantik):** `Sets 18` med undertekst `83% of sets on plan` (`PostSessionFlashScreen.kt:301-304`) blander to metrikker: antal sæt og RPE-compliance. `RPE vs plan +0.1 on plan` (`:294`, `:219-227`) viser både et fortegnstal og en dom uden enhed. *Forslag:* `18 sets` / `RPE 7.6 vs plan 7.5 (on plan)` og `Compliance 83 %`.
**Fund E5 — LOGIC-001 (P1):** AI-patch skrives uvalideret: `newTargetWeight`/`newTargetRpe`/`newTargetReps` går direkte i `updateSlot*Direct` (`AiExportViewModel.kt:575-600`), og `targetSets ?: 3` (`AiPatchValidator.kt:112`) opfinder et tal, hvis modellen udelader det. Ingen øvre/nedre grænse. Der findes diff + undo (`:611-613`) — men et 0 kg- eller 500 kg-forslag bør afvises, ikke blot kunne fortrydes. *Forslag:* afvis handlinger uden for `0 < w ≤ 3 × nuværende e1RM`, `1 ≤ sæt ≤ 12`, `5 ≤ rpe ≤ 10`, og vis afvisningen i diffen.
**Fund E6 — LOGIC-002 (P2):** `calculateDoubleProgressionTarget` returnerer `weight = 0.0` når `working` er tom (`ProgressionEngine.kt:242-244`), og 0.0 skrives ubetinget (`LoggingRepository.kt:642-651`). Læsesiden maskerer det (`:150` `takeIf { it > 0.0 }`), så brugeren ser en historisk vægt i stedet for den planlagte — et lydløst reset af recepten. Samme hul i `RpeAuto`-grenen (`ProgressionEngine.kt:309`). *Forslag:* returnér `null` for "ingen dom", og skip `TargetUpdate` når vægten er 0.
**Fund E7 — P3 (AI-copy):** `CSV / Gemini / ChatGPT` er tre knapper med brandnavne som eneste label (`AiExportScreen.kt:620-628`); de kopierer prompten og åbner appen (`AiExportViewModel.kt:133-135`, `:351-353`). `Prompt · ≈ 3 400 tokens` (`:667`) er udvikler-sprog på en forbrugerflade.
**Fund E8 — P3 (Backup):** "Back up" bruger ned-i-tray-ikon, "Restore" bruger op-ud-af-tray (`backup-light`) — omvendt af betydningen (restore = import). Skærmen viser ingen "sidste backup"-dato, selvom Settings gør. 60 % tom flade.
**Fund E9 — P2 (enheder):** Appen er **kg-only**: ingen `UnitSystem`, ingen `lb`/`pounds` nogen steder i `app/src/main` (grep: 0 træf), og alle flader kalder `formatWeight`. For et styrkeløft-program er det en markedsbegrænsning, ikke en bug — men den bør være en bevidst beslutning, ikke en antagelse.

---

## 5. TRÆNINGSERGONOMI ("TRÆT HJERNE") & TILGÆNGELIGHED

| Krav | Status | Evidens |
|---|---|---|
| Ét-tryks sætlogning | ✅ 56×56 dp cirkel, 56 dp rækkehøjde | `WorkoutSetRowComponents.kt:250`, `:140` |
| Touch targets ≥ 48 dp | ✅ knapper 48/56, ikonknapper 48 | `Theme.kt:329-334`, `IronLogScaffold.kt:257`, `ScaffoldBars.kt:213` |
| Touch targets < 48 dp | ⚠️ `DayChip` 28 dp og `ProgramStatusPill` 28 dp — **ikke-interaktive**, så OK; men `RestTimerActionButton` er 56 dp ✅ | `TrainingProgramListScreen.kt:692`, `:737` |
| Kontrast tekst | ✅ alt målt ≥ 4,83:1 | se §3 |
| Kontrast flader | ❌ kort 1,13–1,16:1; interaktiv kortkant 1,61:1 | se §3 |
| Ikke-farve-only tilstand | ✅ sæt-status har form + ✓; ⚠️ datostribe er glyf-only uden label | `SetStatusShape.kt:85-126`; `DateStrip.kt:132-161` |
| Fejlbeskyttelse | ✅ bekræftelsesdialoge før sletning/overskrivning (`IronLogScaffold.kt:168-195`, `WorkoutCalendarScreen.kt:368-392`), undo-snackbars (`:178-211`) | |
| Fejlbeskyttelse ved indtastning | ❌ ingen cancel i numpad | `CustomNumpad.kt:153-174` |
| Large-font | ⚠️ kun Volume Cockpit har fontScale-goldens (1,3) og et fit-gate (`VolumeCockpitFitScreenshotTest.kt:108-114`). Progress/Program/Library/Settings har **ingen**. `KeyLiftRow` er `height(56.dp)` med to tekstlinjer (16/24 + 13/18 = 42 dp ved 1,0; **54,6 dp ved 1,3**; > 56 dp ved ~1,5) → klipning | `ProgressScreen.kt:372`, `:495` |
| Skærmlæser | ⚠️ sæt-celler har gode `contentDescription`s (`WorkoutSetRowComponents.kt:419-426`, `:274-284`); datostribe-status mangler | |
| RPE som valgfrit felt | ❌ semantisk fælde: valgfrit i UI, afgørende i domænet | `WorkoutSetRowComponents.kt:230` vs `ProgressionEngine.kt:209` |

**Den største ergonomiske fejl er ikke en farve eller en størrelse — den er kognitiv:** efter et pas ved brugeren ikke, om hendes program blev sværere. Det er præcis det spørgsmål, en løfter stiller sig selv i bilen på vej hjem.

---

## 6. SAMLET PRIORITERET PROBLEMREGISTER

| ID | Prio | Kategori | Goldens | Fil:Linje | Problem | Konkret anbefaling | Omfang |
|---|---|---|---|---|---|---|---|
| UX-001 | **P0** | Logik/UX | `post-session-report-light`, `workout-session-active-light` | `ProgressionEngine.kt:209`; `WorkoutSetRowComponents.kt:230` | Manglende RPE ⇒ permanent HOLD, uden signal | Vis "no change — RPE missing"; overvej faldsikker regel | Domæne + UI |
| UX-002 | P1 | Plads | `numpad-light`, `workout-session-editing-light` | `CustomNumpad.kt:43-49`; `WorkoutSessionScreen.kt:142-146` | 488 dp numpad = 56 % af skærmen | 3×4, 48 dp taster, step-række ud, Next/Done i echo | Komponent |
| UX-003 | P1 | Rejse | `post-session-report-light` | `PostSessionFlashScreen.kt:275-310`; `WorkoutSessionViewModel.kt:2538-2550` | Ingen "næste session"-mål efter pas | Next-session-kort pr. øvelse med årsag | Skærm |
| UX-004 | P1 | Plads | `workout-calendar-light`, `nav-bottom-light`, `nav-topbar-light` | `CompactIndustrialTopBar.kt:40`; `DateStrip.kt:88`; `WorkoutCalendarComponents.kt:159`; `ScaffoldBars.kt:65` | 361 dp fast chrome = 41 % | Datostribe 2 rækker, muskelbar 1 linje, Finish i topbar | Systemisk |
| DS-001 | P1 | System | `workout-calendar-empty-past-light`, `k1-datestrip-light` | `DateStrip.kt:115-129` vs `:143-148` | ✓ = både "valgt" og "gennemført" i samme widget | ✓ kun for gennemført; valgt = flade | Komponent |
| A11Y-001 | P1 | Edge-to-edge | — (kræver API 35) | `themes.xml:4`; `Theme.kt:527`; `CompactIndustrialTopBar.kt:37-42` | Topbar under statuslinje på Android 15; hvid launch-flash i mørkt tema | `enableEdgeToEdge()` + `statusBarsPadding()` + night-theme | Systemisk |
| LOGIC-001 | P1 | Domæne | `ai-coach-studio-import-diff-light` | `AiExportViewModel.kt:575-604`; `AiPatchValidator.kt:112` | AI-værdier uden grænser; `sets ?: 3` opfinder tal | Afvis uden for rimelige intervaller, vis afvisning | Domæne |
| UI-004 | P2 | Visuel | `volume-cockpit-light` | `VolumeCockpitPanels.kt:223-248` | "Block Status" 60 % tom, label ≠ indhold | Slå KPI'er sammen; omdøb til "Target RPE" | Skærm |
| UI-005 | P2 | Semantik | `volume-cockpit-light` | `VolumeCockpitPanels.kt:311-329`; `LedgerRowView.kt:113-120` | −98 sæt vises neutralt som −1 | Warning ved > bånd, tertiary ved 0 | Komponent |
| UI-003 | P2 | Dataviz | `program-builder-light` | `LedgerRowView.kt:159`, `:196`, `:199` | Målstreg fast på 80 %; bjælker usammenlignelige | Fælles skala eller drop bar | Komponent |
| LOGIC-003 | P2 | Domæne | `volume-cockpit-light`, `program-builder-light` | `PlannedVolumeCalculator.kt:68-70` | Kun primære muskler tælles — usagt i UI | Én forklarende linje under ledger | Skærm |
| LOGIC-004 | P2 | Domæne | `volume-cockpit-light` | `VolumeCockpitScreen.kt:340-344`; `VolumeCockpitPanels.kt:111-129` | `Block × 1.40` og 126 uden enhed/forklaring | Enheder i labels; formel som undertekst | Skærm |
| LOGIC-002 | P2 | Domæne | — | `ProgressionEngine.kt:242-244`, `:309`; `LoggingRepository.kt:642-651`, `:150` | 0.0 som "ingen dom" skrives som target | Returnér null; skip TargetUpdate ved 0 | Domæne |
| LOGIC-005 | P2 | Domæne | `program-list-populated-light` | `ProgressionEngine.kt:211-224` | Alle styrende sæt skal klare målet for PROGRESS | Dokumentér i progressionsarket | Domæne/UI |
| DS-002 | P2 | System | `workout-session-active-light`, `program-builder-light` | `ExerciseGridCard.kt:513-525` vs `ProgramBuilderExerciseCard.kt:184-197` | Samme preset-chip: to farver, to affordances | Én komponent, én farve | Komponent |
| DS-003 | P2 | System | `progress-screen-light`, `program-list-populated-light`, `nav-topbar-light` | `IronLogScaffold.kt:216`; `ProgressScreen.kt:243-255`; `TrainingProgramListScreen.kt:80` | Tre header-paradigmer | Én header-komponent med varianter | Systemisk |
| DS-006 | P2 | System | `redesign-progression-sheet-light` | `ProgressionStrategySheet` | `2 × 85 %` vs `−15 %` for samme regel | Vælg én notation | Skærm |
| DS-007 | P2 | System | `ai-coach-studio-import-diff-light` | `ProgramBuilderExerciseCard.kt:400-403` vs `AiExportViewModel.kt:602-604` | "Sets follow the block" håndhæves ikke for AI | Validér i patch-laget | Domæne |
| DS-005 | P3 | System | alle kort | `Theme.kt:297-313` + `TrainingProgramListScreen.kt:713`, `:155`, `VolumeCockpitScreen.kt:656` | 9 radier for samme objekttype | 3 radier + 1 pill | Systemisk |
| UI-001 | P2 | Typografi | `program-list-populated-light` | `TrainingProgramListScreen.kt:114-124`, `:507-512` | Hængende `·` ved linjeskift | Row af labels med separator | Komponent |
| UX-005 | P2 | Copy | `workout-calendar-empty-past-light` | `WorkoutCalendarComponents.kt:113-121`; `WorkoutSessionScreen.kt:330-338` | To ordforråd + forkert tid ("Log it now" i fortid) | Én streng pr. handling | Skærm |
| UX-006 | P2 | Rejse | `progress-screen-light` | `ProgressScreen.kt:578-586` | Bodyweight-kort skjult ⇒ sheet utilgængelig | Vis altid med `—`/Log | Skærm |
| UX-007 | P2 | Rejse | `progress-screen-light` | `ProgressScreen.kt:349-357` | "Rediger key lifts" skjult i header-tryk | Synligt rediger-ikon | Skærm |
| UX-008 | P2 | Ergonomi | `numpad-light` | `CustomNumpad.kt:153-174`; `WorkoutCalendarScreen.kt:233-235` | Ingen cancel; Back committer | Cancel / gendan ved dismiss | Komponent |
| UI-002 | P2 | Dataviz | `progress-screen-light` | `ProgressScreen.kt:445-457` | Sparklines med egen skala pr. række | Fælles skala / min-max labels | Komponent |
| E4 | P2 | Copy | `post-session-report-light` | `PostSessionFlashScreen.kt:294-304` | "Sets 18" + "83 % on plan" = to metrikker | Split i to felter med enhed | Skærm |
| A11Y-002 | P2 | Large font | — (ingen goldens) | `ProgressScreen.kt:372`, `:495`; `VolumeCockpitFitScreenshotTest.kt:108-114` | Faste højder klipper ved fontScale ≥ ~1,5; kun Volume er testet | `heightIn` + large-font-goldens for 4 skærme | Systemisk |
| A11Y-003 | P2 | Skærmlæser | `k1-datestrip-light` | `DateStrip.kt:83`, `:144-159` | Dagstatus ulæselig uden syn | `contentDescription` pr. dag | Komponent |
| A11Y-005 | P2 | Ergonomi | `workout-session-active-light` | `WorkoutSetRowComponents.kt:376-383`, `:497-499` | Forslag vs. logget værdi kun via alpha | `→`-præfiks eller tom celle | Komponent |
| UI-009 | P3 | Kontrast | alle kort | `Theme.kt:108`, `:122`; `CardHairline` | Kort 1,16:1 / kant 1,61:1 | 1 dp kant i begge temaer + stærkere `surfaceContainer` | Systemisk |
| UI-006 | P3 | Copy | `post-session-report-light` | `Formatters.kt:79` vs `ProgressScreen.kt:416` | `KG` vs `kg` | Én konstant | Systemisk |
| UI-007 | P3 | Typografi | `workout-session-active-light` | `ExerciseGridCard.kt:240-252` | Brand kvæler titel | Brand ud af titellinjen | Komponent |
| UI-008 | P3 | Layout | `program-list-populated-light`, `exercise-library-light` | `TrainingProgramListScreen.kt` (FAB) | FAB dækker sidste kort | Bund-padding = FAB + 16 dp | Skærm |
| DS-004 | P3 | System | `program-list-populated-light` | `TrainingProgramListScreen.kt:733-752` | Statisk chip ligner klikbar fane | Anden visuel vægt | Komponent |
| UX-009 | P3 | Rejse | `program-list-populated-light` | `TrainingProgramListScreen.kt:541-579` | 3 handlinger + bar 3-dot; "Activate" svag for stærk handling | 2 handlinger + overflow-menu | Skærm |
| UX-010 | P3 | Copy | `ai-coach-studio-export-light` | `AiExportScreen.kt:620-628`, `:667` | Brandnavne uden verbum; token-jargon | "Åbn i…"-menu; "≈ 3 400 tokens" → "stor prompt" | Skærm |
| E8 | P3 | Ikoner | `backup-light` | `BackupScreen.kt` | Restore-ikon peger op/ud = eksport | Byttet ikon eller rotér-ikon | Skærm |
| E9 | P2 | Produkt | alle | grep: 0 træf på `lb`/`UnitSystem` | kg-only uden valg | Bevidst beslutning + evt. enhedslag | Systemisk |
| D1 | P2 | Layout | `exercise-library-light`, `program-builder-light` | `ExerciseLibraryScreen.kt` (chips); `ProgramBuilderScreen.kt` (day tabs) | Klippet chip uden fade | Genbrug `scrollAwareFadeEdges` (`FadeEdges.kt:25`) | Komponent |

---

## 7. KVALITETSS CORING (1–5)

| # | Område | Score | Skarp begrundelse | Største styrke | Største mangel |
|---|---|---|---|---|---|
| 1 | Visuel kvalitet & æstetik | **4** | Rolig, fagligt præget flade; kort og typografi bærer hierarkiet uden pynt. Trækker ned: 9 radier, FAB-overlap, tomme kort | Sæt-status-morfologien | Kortflader uden kant i mørkt tema |
| 2 | Typografisk hierarki & læsbarhed | **4** | `tnum`, Roboto Flex, 36→12-sp-skala, `autoSize` på lange labels. Trækker ned: 13 sp i to roller, hængende separator | Talkolonner og `formatWeight`-disciplin | `bodyMedium` = `bodySmall` = 13 sp |
| 3 | Farvesystem (mørk & lys) | **4** | Alle tekstpar ≥ 4,83:1; semantikken er dokumenteret og disciplineret. Trækker ned: tre valgt-farver, fladlighed på 1,13:1 | Kontrastmålingerne holder i begge temaer | `primary` som både handling og graf-valg |
| 4 | Komponent- & designsystem-konsistens | **3** | `GroupShape/ActionShape/InputShape` er gode, men omgås; ✓-kollisionen er systemisk; chip varianterer | `SetStatusShape`, `IronLogButtons`, `FadeEdges` | Ingen håndhævet token-disiplin i skærmene |
| 5 | Layout, alignment & pladsbudget | **2** | 41 % fast chrome, 56 % numpad, FAB-overlap, tomt KPI-kort. Målt, ikke skønnet | Datostribens 7-kolonne-grid er præcist | Kerneflowet kan ikke vise ét kort + dets sæt samtidig |
| 6 | Navigation & informationsarkitektur | **4** | 4 faner, Settings i overflow på alle flader, "Open cockpit" begge steder. Trækker ned: 3 header-paradigmer, skjulte rediger-indgange | Fanemodellen er enkel og rigtig | To skjulte indgange (key lifts, hviletimer) |
| 7 | Træningskontekst & "træt hjerne"-ergonomi | **3** | 56 dp sæt-celle, ét tryk, undo, bekræftelser. Trækker ned: 488 dp pad, skjulte gestus, ingen cancel, RPE-fælden | Ét-tryks logning + morfologisk bekræftelse | Brugeren kan ikke se sættet og pad'en samtidig |
| 8 | Forretningslogisk gennemskuelighed | **2** | Motoren er korrekt og veldokumenteret *i koden* — men næsten intet af det når UI'et. Ingen next-target, intet "where did the change come from", cockpit uden enheder | En-kilde-matematikken (RotationFactor/VolumeTolerance) | Progression er en sort box for brugeren |
| 9 | Tilgængelighed (WCAG & targets) | **3** | Targets og tekstkontrast er reelt gode; store huller: kortkontrast, manglende large-font-dækning, ulæselig dagstatus for TalkBack, API 35-insets | 48/56 dp overalt | Kun 1 af 5 skærme har fontScale-bevis |
| 10 | Produktets samlede modenhed | **3** | Dette er tæt på udgivelse i håndværk, men ikke i forklaring. En løfter kan bruge den — og vil ikke vide, om den virker | Ambitionsniveauet i AI- og post-session-lagene | Kernefeaturens værdi er usynlig |

**Vægtet helhedsindtryk: 3,2/5.** Håndværket er 4'eren værd; forklaringen og pladsbudgettet holder det på 3.

---

## 8. PRIORITERET HANDLINGSPLAN

### Fase 1 — Kritiske logik-, plads- og ergonomi-rettelser (P0/P1)
| # | Handling | Fil(er) | Accept |
|---|---|---|---|
| 1.1 | Next-session-mål i post-session-rapporten + "no change"-årsag | `PostSessionFlashScreen.kt`, `WorkoutSessionViewModel.kt:2538` | Hver øvelse viser `før → efter` eller `uændret — grund` |
| 1.2 | RPE-fælden: markér ufuldstændig rating i rapport og ved target | `ProgressionEngine.kt:209`, rapport | En session uden RPE giver en synlig, forklaret HOLD |
| 1.3 | Numpad 488 → ~290 dp | `CustomNumpad.kt`, `WorkoutSessionScreen.kt:142` | Et 3-sæts-kort + pad er synligt samtidig på 873 dp |
| 1.4 | Datostribe 3 → 2 rækker; ✓ væk fra dato | `DateStrip.kt:115-159` | −26 dp; én betydning pr. glyf |
| 1.5 | Edge-to-edge + status-bar-inset + night-theme | `themes.xml`, `Theme.kt:527`, `CompactIndustrialTopBar.kt` | Topbar fri af statuslinje på API 35 |
| 1.6 | AI-patch-grænser + `sets ?: 3` væk | `AiPatchValidator.kt:112`, `AiExportViewModel.kt:575-604` | Uden for interval = afvist med begrundelse i diff |
| 1.7 | KPI-semantik i cockpit (warning ved afvigelse) | `VolumeCockpitPanels.kt:311-329` | −98 ≠ −1 visuelt |

### Fase 2 — Designsystem- og komponentstramninger
| # | Handling | Fil(er) | Accept |
|---|---|---|---|
| 2.1 | ✓-vokabular: én betydning; valgt = flade | `DateStrip`, `IronLogFilterChip`, `TrainingProgramListScreen.kt:697` | Grep: ✓ kun i gennemført-kontekster |
| 2.2 | Én preset-chip-komponent | `ExerciseGridCard.kt:513`, `ProgramBuilderExerciseCard.kt:184` | Samme farve + affordance begge steder |
| 2.3 | Én header-komponent (3 varianter) | `IronLogScaffold.kt`, `ProgressScreen.kt:243` | Samme højde og handlingsplacering |
| 2.4 | Radier: 3 + pill; fjern 14/20/24/50 | `Theme.kt:297-313` + 5 skærme | Kun `GroupShape/ActionShape/InputShape/PillShape` |
| 2.5 | Kortkant i begge temaer (≥ 3:1 mod baggrund) | `Theme.kt:116`, `CardHairline` | Målt ≥ 3:1 |
| 2.6 | `scrollAwareFadeEdges` på alle vandrette chiprækker | `ExerciseLibraryScreen.kt`, `ProgramBuilderScreen.kt` | Ingen hårdklippet chip |
| 2.7 | Large-font-goldens for Progress/Program/Library/Settings + `heightIn` | `ProgressScreen.kt:372`, `:495` | Fit-gate som `VolumeCockpitFitScreenshotTest` |

### Fase 3 — Forenklinger og finish
| # | Handling | Accept |
|---|---|---|
| 3.1 | Fjern "Rest days" fra `Cycle & block`; slå KPI-kort sammen | −1 kolonne, intet tomt kort |
| 3.2 | Én "Åbn i…"-menu i AI-footeren; drop token-jargon | 2 handlinger i stedet for 5 |
| 3.3 | Split `Sets`/`RPE vs plan` i rapporten; tilføj enheder | Ingen dobbelt "on plan" |
| 3.4 | Programkort: 2 handlinger + overflow; ret hængende `·` | Ingen separator ved linjeskift |
| 3.5 | Bodyweight-kort altid synligt; synlig key-lift-redigering | 0 skjulte indgange |
| 3.6 | Enhed `kg`/`KG` ens; Backup-ikonretning; FAB-bundpadding | Målt 0 afvigelser |

---

**Én sætning til ejeren:** Appen er bygget som et præcisionsværktøj og føles som et — men den ene ting, en løfter vil vide efter et pas ("blev jeg stærkere, og hvad gør jeg nu?"), står ikke på skærmen. Ret den, og resten er finish.

Skills: `ui-measure` (brugt til kontrast- og pixelmåling) · fravalgt: `ux-review` (skriver handoff til `docs/`, som opgaven forbyder adgang til), `ux-qa` (kræver implementeret runde + `qa-report.md`), `verificer-paastand` (ingen ekstern påstand at efterprøve), `planlaegning` (levering er en rapport, ikke en arbejdsordre), `run-ironlog` (ingen enhedstest påkrævet; A11Y-001 er markeret `[RUNTIME kræves]`).